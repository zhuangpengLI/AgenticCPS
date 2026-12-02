<template>
  <el-dialog
    v-model="visible"
    title="商品图片 AI 详情优化"
    width="980px"
    destroy-on-close
    append-to-body
    class="goods-image-ai-dialog"
    @closed="handleClosed"
  >
    <div class="optimize-layout">
      <!-- 左侧：原图 vs AI 优化图对比预览 -->
      <div class="preview-pane">
        <div class="compare-grid">
          <div class="compare-card">
            <div class="compare-head">
              <span class="badge origin">原图</span>
              <span class="sub-label">{{ sourceLabel || '当前商品图' }}</span>
            </div>
            <div class="compare-image-box">
              <el-image
                v-if="sourceUrl"
                :src="sourceUrl"
                :preview-src-list="previewImageList"
                fit="contain"
                class="compare-img"
              />
              <el-empty v-else description="暂无源图" :image-size="60" />
            </div>
          </div>

          <div class="compare-card">
            <div class="compare-head">
              <span class="badge ai">AI 优化图</span>
              <span class="sub-label">{{ currentPreset.label }}</span>
            </div>
            <div class="compare-image-box">
              <template v-if="resultUrl">
                <el-image
                  :src="resultUrl"
                  :preview-src-list="previewImageList"
                  :initial-index="1"
                  fit="contain"
                  class="compare-img"
                />
              </template>
              <div v-else-if="polling || submitting" class="generating-state">
                <el-progress
                  type="circle"
                  :percentage="Math.min(99, Math.max(8, progress || 15))"
                  :width="84"
                />
                <div class="gen-title">{{ statusText }}</div>
                <div class="gen-tip">通过站内 AI 绘图服务（AiModelFactory）异步生成中…</div>
              </div>
              <div v-else class="empty-result-state">
                <Icon icon="ep:magic-stick" class="text-32px text-[var(--el-color-primary)]" />
                <div class="gen-title">选择优化预设并点击「开始 AI 优化」</div>
                <div class="gen-tip">支持原图 vs 优化图对比、替换当前模板配图及保存到素材池</div>
              </div>
            </div>
          </div>
        </div>

        <el-alert
          v-if="errorText"
          type="error"
          :title="errorText"
          show-icon
          :closable="false"
          class="mt-12px"
        />

        <!-- 生成完成后的快捷操作栏 -->
        <div v-if="resultUrl" class="result-actions">
          <el-button type="primary" @click="handleReplaceCurrent">
            <Icon icon="ep:refresh" class="mr-4px" /> 一键替换当前模板配图
          </el-button>
          <el-button type="success" plain @click="handleSaveToMaterials">
            <Icon icon="ep:folder-add" class="mr-4px" /> 保存到商品推广素材
          </el-button>
          <el-button plain @click="handleDownloadResult">
            <Icon icon="ep:download" class="mr-4px" /> 下载优化图
          </el-button>
        </div>
      </div>

      <!-- 右侧：电商优化预设 & 参数配置 -->
      <div class="config-pane">
        <div class="pane-block">
          <div class="block-title">1. 选择电商优化预设</div>
          <div class="preset-grid">
            <button
              v-for="preset in IMAGE_OPTIMIZE_PRESETS"
              :key="preset.code"
              type="button"
              class="preset-card"
              :class="{ active: selectedPresetCode === preset.code }"
              @click="selectPreset(preset.code)"
            >
              <div class="preset-top">
                <b>{{ preset.label }}</b>
                <el-tag size="small" effect="plain">{{ preset.badge }}</el-tag>
              </div>
              <p>{{ preset.desc }}</p>
            </button>
          </div>
        </div>

        <div class="pane-block">
          <div class="block-title">2. 选择站内绘图模型</div>
          <el-select
            v-model="selectedModelId"
            placeholder="请选择已启用的绘图模型"
            filterable
            class="w-full"
            :loading="modelsLoading"
          >
            <el-option
              v-for="item in modelItems"
              :key="item.model.id"
              :label="item.model.name"
              :value="item.model.id"
              :disabled="Boolean(item.disabledReason)"
            >
              <div class="flex items-center justify-between gap-8px">
                <span class="truncate">{{ item.model.name }}</span>
                <span class="flex items-center gap-4px">
                  <el-tag v-if="item.supportsReference" size="small" type="success" effect="plain">
                    支持参考图
                  </el-tag>
                  <el-tag v-else size="small" type="warning" effect="plain">文生图</el-tag>
                </span>
              </div>
            </el-option>
          </el-select>
          <div v-if="selectedModelItem && !selectedModelItem.supportsReference" class="model-hint warning">
            当前模型未声明参考图能力，将基于提示词重新绘制；建议优先选择带「支持参考图」标签的模型以保持商品外观一致。
          </div>
          <div v-else-if="!modelsLoading && usableModels.length === 0" class="model-hint warning">
            暂未检测到可用的绘图模型，请先在「AI 模型配置」启用绘图模型。
          </div>
        </div>

        <div class="pane-block">
          <div class="block-title-row">
            <span class="block-title">3. 优化提示词（可补充场景/色调/卖点）</span>
            <el-button
              link
              type="primary"
              size="small"
              :loading="optimizingPrompt"
              @click="handleOptimizePrompt"
            >
              <Icon icon="ep:magic-stick" class="mr-3px" /> AI 润色提示词
            </el-button>
          </div>
          <el-input
            v-model="promptText"
            type="textarea"
            :rows="4"
            maxlength="1200"
            show-word-limit
            placeholder="描述期望的背景、光影、材质质感或卖点氛围..."
          />
          <el-input
            v-model="extraRequirement"
            class="mt-8px"
            placeholder="可选补充要求，例如：暖米色家居桌面、突出轻薄透气质感、底部留白"
          />
        </div>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button plain @click="handleJumpToAiImageStudio">
          <Icon icon="ep:top-right" class="mr-4px" /> 前往 AI 绘图工作台精修
        </el-button>
        <div class="footer-right">
          <el-button @click="visible = false">关闭</el-button>
          <el-button
            type="primary"
            :loading="submitting || polling"
            :disabled="!selectedModelId || !promptText.trim()"
            @click="handleStartOptimize"
          >
            <Icon icon="ep:magic-stick" class="mr-4px" />
            {{ submitting || polling ? 'AI 优化生成中...' : '开始 AI 优化' }}
          </el-button>
        </div>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import type { CpsGoodsSquareGoodsVO } from '@/api/cps/goodsSquare'
import { ImageApi, type ImageDrawReqVO, type ImageVO } from '@/api/ai/image'
import { ModelApi, type ModelVO } from '@/api/ai/model/model'
import { normalizeAiPlatform } from '@/api/ai/platform'
import { AiImageStatusEnum, AiModelTypeEnum } from '@/views/ai/utils/constants'
import {
  AiImageModeEnum,
  AiImagePlatformEnum,
  getImageModelCapability,
  isImagePlatform,
  parseSize,
  type ImageModelCapability
} from '@/views/ai/image/constants/imageCapabilities'
import { saveAiHandoffDraft } from '@/utils/aiHandoffDraft'
import { IMAGE_OPTIMIZE_PRESETS } from './promoTemplates'

defineOptions({ name: 'GoodsImageAiOptimizeDialog' })

interface OptimizeModelItem {
  model: ModelVO
  capability: ImageModelCapability | null
  isMidjourney: boolean
  supportsReference: boolean
  disabledReason?: string
}

const props = defineProps<{
  goods?: CpsGoodsSquareGoodsVO
}>()

const emit = defineEmits<{
  replace: [payload: { sourceUrl: string; resultUrl: string; presetLabel: string }]
  'save-material': [payload: { resultUrl: string; presetLabel: string }]
}>()

const message = useMessage()
const router = useRouter()

const visible = ref(false)
const sourceUrl = ref('')
const sourceLabel = ref('')
const selectedPresetCode = ref(IMAGE_OPTIMIZE_PRESETS[0].code)
const promptText = ref('')
const extraRequirement = ref('')
const negativePrompt = ref(IMAGE_OPTIMIZE_PRESETS[0].negativePrompt)

const modelsLoading = ref(false)
const modelItems = ref<OptimizeModelItem[]>([])
const selectedModelId = ref<number>()

const submitting = ref(false)
const polling = ref(false)
const optimizingPrompt = ref(false)
const progress = ref(0)
const statusText = ref('正在提交任务...')
const errorText = ref('')
const resultUrl = ref('')

let pollTimer: ReturnType<typeof setTimeout> | undefined
let pollAttempts = 0
const MAX_POLL_ATTEMPTS = 80

const currentPreset = computed(
  () =>
    IMAGE_OPTIMIZE_PRESETS.find((item) => item.code === selectedPresetCode.value) ||
    IMAGE_OPTIMIZE_PRESETS[0]
)

const usableModels = computed(() => modelItems.value.filter((item) => !item.disabledReason))
const selectedModelItem = computed(() =>
  modelItems.value.find((item) => item.model.id === selectedModelId.value)
)

const previewImageList = computed(() => [sourceUrl.value, resultUrl.value].filter(Boolean))

const clearPollTimer = () => {
  if (pollTimer) {
    clearTimeout(pollTimer)
    pollTimer = undefined
  }
}

const selectPreset = (code: string) => {
  selectedPresetCode.value = code
  const preset =
    IMAGE_OPTIMIZE_PRESETS.find((item) => item.code === code) || IMAGE_OPTIMIZE_PRESETS[0]
  promptText.value = preset.buildPrompt(props.goods)
  negativePrompt.value = preset.negativePrompt
}

const loadModels = async () => {
  modelsLoading.value = true
  try {
    const list: ModelVO[] = await ModelApi.getModelSimpleList(AiModelTypeEnum.IMAGE)
    modelItems.value = list
      .filter((model) => isImagePlatform(model.platform))
      .map((raw) => {
        const normalized = { ...raw, platform: normalizeAiPlatform(raw.platform) }
        if (normalized.platform === AiImagePlatformEnum.MIDJOURNEY) {
          return {
            model: normalized,
            capability: null,
            isMidjourney: true,
            supportsReference: true
          }
        }
        const capability = getImageModelCapability(normalized.platform, normalized.model)
        if (!capability) {
          return {
            model: normalized,
            capability: null,
            isMidjourney: false,
            supportsReference: false,
            disabledReason: '当前模型未登记绘图能力'
          }
        }
        return {
          model: normalized,
          capability,
          isMidjourney: false,
          supportsReference: capability.reference.max > 0,
          disabledReason: capability.status?.blocked
        }
      })

    if (!modelItems.value.some((item) => item.model.id === selectedModelId.value && !item.disabledReason)) {
      const preferred =
        modelItems.value.find((item) => !item.disabledReason && item.supportsReference && !item.isMidjourney) ||
        modelItems.value.find((item) => !item.disabledReason && item.supportsReference) ||
        modelItems.value.find((item) => !item.disabledReason)
      selectedModelId.value = preferred?.model.id
    }
  } catch {
    modelItems.value = []
  } finally {
    modelsLoading.value = false
  }
}

const open = async (url: string, label = '商品主图', presetCode?: string) => {
  sourceUrl.value = url
  sourceLabel.value = label
  resultUrl.value = ''
  errorText.value = ''
  extraRequirement.value = ''
  progress.value = 0
  clearPollTimer()
  polling.value = false
  submitting.value = false
  selectPreset(presetCode || IMAGE_OPTIMIZE_PRESETS[0].code)
  visible.value = true
  if (modelItems.value.length === 0) {
    await loadModels()
  }
}

const buildEffectivePrompt = () => {
  const base = promptText.value.trim()
  const extra = extraRequirement.value.trim()
  return extra ? `${base}\n补充要求：${extra}` : base
}

const handleOptimizePrompt = async () => {
  const raw = buildEffectivePrompt()
  if (!raw) {
    message.warning('请先填写优化提示词')
    return
  }
  optimizingPrompt.value = true
  try {
    const optimized: string = await ImageApi.optimizePrompt(raw)
    if (optimized) {
      promptText.value = optimized
      extraRequirement.value = ''
      message.success('提示词已润色')
    }
  } finally {
    optimizingPrompt.value = false
  }
}

const pollImageResult = async (imageId: number) => {
  pollAttempts += 1
  try {
    const record: ImageVO | null = await ImageApi.getImageMy(imageId)
    if (!visible.value) {
      polling.value = false
      return
    }
    if (!record) {
      errorText.value = '未查询到生图任务记录'
      polling.value = false
      return
    }
    if (typeof record.progress === 'number' && record.progress > 0) {
      progress.value = record.progress
    } else {
      progress.value = Math.min(92, progress.value + 7)
    }

    if (record.status === AiImageStatusEnum.SUCCESS && record.picUrl) {
      resultUrl.value = record.picUrl
      progress.value = 100
      statusText.value = '优化完成'
      polling.value = false
      message.success('AI 商品图优化完成')
      return
    }
    if (record.status === AiImageStatusEnum.FAIL) {
      errorText.value = record.errorMessage || 'AI 绘图任务执行失败，请调整提示词或切换模型重试'
      polling.value = false
      return
    }
    if (pollAttempts >= MAX_POLL_ATTEMPTS) {
      errorText.value = '生成等待超时，可前往「AI 图片生成」我的作品中查看结果'
      polling.value = false
      return
    }
    statusText.value = 'AI 正在渲染优化图...'
    pollTimer = setTimeout(() => {
      pollImageResult(imageId)
    }, 2500)
  } catch {
    errorText.value = '查询生图状态失败，请稍后重试'
    polling.value = false
  }
}

const handleStartOptimize = async () => {
  const item = selectedModelItem.value
  if (!item || item.disabledReason) {
    message.warning('请先选择可用的绘图模型')
    return
  }
  const finalPrompt = buildEffectivePrompt()
  if (!finalPrompt) {
    message.warning('请输入优化提示词')
    return
  }

  clearPollTimer()
  errorText.value = ''
  resultUrl.value = ''
  progress.value = 12
  statusText.value = '正在提交 AI 绘图任务...'
  submitting.value = true

  try {
    let imageId: number
    if (item.isMidjourney) {
      imageId = await ImageApi.midjourneyImagine({
        modelId: item.model.id,
        mode: sourceUrl.value ? AiImageModeEnum.MIDJOURNEY_IMAGE : AiImageModeEnum.MIDJOURNEY_IMAGINE,
        prompt: finalPrompt,
        negativePrompt: negativePrompt.value || undefined,
        version: '--v 7',
        aspectRatio: '1:1',
        referenceImageUrls: sourceUrl.value ? [sourceUrl.value] : undefined,
        imageWeight: 1.5
      })
    } else {
      const cap = item.capability!
      const isTier = cap.sizeMode === 'tier'
      const firstSize = cap.sizes?.[0]
      const parsedSize = firstSize ? parseSize(firstSize) : { width: 1024, height: 1024 }
      const reqVO: ImageDrawReqVO = {
        modelId: item.model.id,
        prompt: finalPrompt.slice(0, cap.promptMax),
        negativePrompt: cap.negativePrompt ? negativePrompt.value || undefined : undefined,
        referenceImageUrls:
          cap.reference.max > 0 && sourceUrl.value ? [sourceUrl.value] : undefined,
        width: isTier ? undefined : parsedSize.width,
        height: isTier ? undefined : parsedSize.height,
        sizeLevel: isTier ? cap.tiers?.[0] : undefined,
        aspectRatio: isTier ? undefined : '1:1',
        quality: cap.qualities?.[0]
      }
      imageId = await ImageApi.drawImage(reqVO)
    }

    submitting.value = false
    polling.value = true
    pollAttempts = 0
    statusText.value = '任务已提交，正在生成优化图...'
    await pollImageResult(imageId)
  } catch (err: any) {
    submitting.value = false
    polling.value = false
    errorText.value = err?.message || '提交 AI 绘图任务失败'
  }
}

const handleReplaceCurrent = () => {
  if (!resultUrl.value) return
  emit('replace', {
    sourceUrl: sourceUrl.value,
    resultUrl: resultUrl.value,
    presetLabel: currentPreset.value.label
  })
  message.success('已替换当前推广模板配图')
}

const handleSaveToMaterials = () => {
  if (!resultUrl.value) return
  emit('save-material', {
    resultUrl: resultUrl.value,
    presetLabel: currentPreset.value.label
  })
  message.success('已保存到当前商品推广素材列表')
}

const handleDownloadResult = async () => {
  if (!resultUrl.value) return
  try {
    const resp = await fetch(resultUrl.value)
    const blob = await resp.blob()
    const objectUrl = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = objectUrl
    a.download = `cps-ai-optimized-${Date.now()}.png`
    a.click()
    URL.revokeObjectURL(objectUrl)
  } catch {
    window.open(resultUrl.value, '_blank')
  }
}

const handleJumpToAiImageStudio = () => {
  const draftKey = saveAiHandoffDraft({
    target: 'image',
    scene: 'cps_image_optimize',
    prompt: buildEffectivePrompt(),
    negativePrompt: negativePrompt.value,
    referenceImageUrls: sourceUrl.value ? [sourceUrl.value] : [],
    presetCode: currentPreset.value.code,
    presetLabel: currentPreset.value.label,
    goodsTitle: props.goods?.title
  })
  visible.value = false
  router.push({
    path: '/ai/image',
    query: { draftKey, scene: 'cps_image_optimize' }
  })
}

const handleClosed = () => {
  clearPollTimer()
  polling.value = false
  submitting.value = false
}

onBeforeUnmount(clearPollTimer)

defineExpose({ open })
</script>

<style scoped>
.optimize-layout {
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(320px, 0.95fr);
  gap: 18px;
}

.compare-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.compare-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: #f8fafc;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 10px;
}

.compare-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 8px 10px;
  background: #fff;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.badge {
  padding: 2px 8px;
  font-size: 11px;
  font-weight: 700;
  border-radius: 999px;
}

.badge.origin {
  color: #475569;
  background: #e2e8f0;
}

.badge.ai {
  color: #fff;
  background: linear-gradient(135deg, #2563eb, #7c3aed);
}

.sub-label {
  overflow: hidden;
  color: var(--el-text-color-secondary);
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.compare-image-box {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 290px;
  padding: 10px;
}

.compare-img {
  width: 100%;
  height: 270px;
  border-radius: 6px;
}

.generating-state,
.empty-result-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 16px;
  text-align: center;
}

.gen-title {
  color: #1e293b;
  font-size: 13px;
  font-weight: 600;
}

.gen-tip {
  color: var(--el-text-color-secondary);
  font-size: 12px;
  line-height: 18px;
}

.result-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
  padding: 12px;
  background: #f0f9ff;
  border: 1px solid #bae6fd;
  border-radius: 8px;
}

.config-pane {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.block-title {
  margin-bottom: 8px;
  color: #1f2a44;
  font-size: 13px;
  font-weight: 700;
}

.block-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.block-title-row .block-title {
  margin-bottom: 0;
}

.preset-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.preset-card {
  padding: 10px;
  text-align: left;
  cursor: pointer;
  background: #fff;
  border: 1px solid var(--el-border-color);
  border-radius: 8px;
  transition: all 0.16s ease;
}

.preset-card:hover {
  border-color: var(--el-color-primary);
}

.preset-card.active {
  background: #eff6ff;
  border-color: var(--el-color-primary);
  box-shadow: 0 0 0 1px rgb(37 99 235 / 12%);
}

.preset-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
}

.preset-top b {
  color: #1f2a44;
  font-size: 13px;
}

.preset-card p {
  margin: 6px 0 0;
  color: #64748b;
  font-size: 11px;
  line-height: 16px;
}

.model-hint {
  margin-top: 6px;
  font-size: 12px;
  line-height: 18px;
}

.model-hint.warning {
  color: #b45309;
}

.dialog-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.footer-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

@media (max-width: 900px) {
  .optimize-layout {
    grid-template-columns: 1fr;
  }
}
</style>
