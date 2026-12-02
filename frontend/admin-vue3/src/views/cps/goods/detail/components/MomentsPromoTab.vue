<template>
  <div class="dual-workbench">
    <!-- 左栏：朋友圈三段式（配图九宫格 + 正文 + 评论区防折叠） -->
    <div class="left-pane">
      <div class="preset-bar">
        <div class="preset-pills">
          <button
            v-for="preset in MOMENTS_PRESETS"
            :key="preset.id"
            type="button"
            class="preset-pill"
            :class="{ active: activePresetId === preset.id }"
            @click="applyPreset(preset)"
          >
            {{ preset.name }}
            <el-tag size="small" effect="plain" class="ml-4px">{{ preset.tag }}</el-tag>
          </button>
        </div>
        <el-button link size="small" @click="handleBatchSaveImages">
          <Icon icon="ep:download" class="mr-3px" /> 批量保存配图（{{ selectedImages.length }}）
        </el-button>
      </div>

      <div class="moments-card">
        <!-- 1. 配图区（支持多图 / 九宫格选择） -->
        <div class="section-box">
          <div class="box-head">
            <span class="box-title">① 朋友圈配图区（最多 9 张，点击勾选/排序）</span>
            <div class="box-actions">
              <el-button link type="primary" size="small" @click="triggerUpload">
                <Icon icon="ep:upload" class="mr-3px" /> 上传实拍图
              </el-button>
              <el-button link size="small" @click="selectAllImages">全选素材</el-button>
            </div>
          </div>

          <div class="nine-grid">
            <div v-for="(url, idx) in selectedImages" :key="`${url}_${idx}`" class="grid-cell">
              <el-image
                :src="url"
                :preview-src-list="selectedImages"
                :initial-index="idx"
                fit="cover"
                class="cell-img"
              />
              <span class="cell-index">{{ idx + 1 }}</span>
              <div class="cell-hover-bar">
                <button
                  type="button"
                  title="AI 优化此图"
                  @click.stop="emit('optimize-image', { url, label: `朋友圈配图 ${idx + 1}` })"
                >
                  AI修图
                </button>
                <button
                  v-if="selectedImages.length > 1"
                  type="button"
                  title="移出"
                  @click.stop="removeImage(url)"
                >
                  移除
                </button>
              </div>
            </div>
          </div>

          <!-- 可选商品/AI 素材池 -->
          <div v-if="materialImages.length > 0" class="pool-row">
            <span class="pool-label">素材池点选：</span>
            <div class="pool-thumbs">
              <button
                v-for="img in materialImages"
                :key="img.id"
                type="button"
                class="pool-thumb"
                :class="{ active: selectedImages.includes(img.url) }"
                @click="toggleImage(img.url)"
              >
                <el-image :src="img.url" fit="cover" class="w-full h-full" />
                <span v-if="img.source === 'ai'" class="ai-tag">AI</span>
              </button>
            </div>
          </div>
        </div>

        <!-- 2. 朋友圈正文 -->
        <div class="section-box">
          <div class="box-head">
            <span class="box-title">② 朋友圈正文（避免放硬链接，防折叠更自然）</span>
            <el-button size="small" plain type="primary" @click="copyBody">
              <Icon icon="ep:document-copy" class="mr-4px" /> 一键复制正文
            </el-button>
          </div>
          <el-input
            v-model="bodyDraft"
            type="textarea"
            :rows="5"
            placeholder="编辑朋友圈正文，支持 {短标题}、{券后价}、{原价}、{优惠券}、{卖点} 等变量"
          />
          <div class="rendered-preview">
            <div class="preview-label">实时效果预览：</div>
            <div class="preview-body">{{ renderedBody }}</div>
          </div>
        </div>

        <!-- 3. 评论区跟评文案 -->
        <div class="section-box comment-box">
          <div class="box-head">
            <span class="box-title">③ 评论区跟评文案（放置口令 / 领券短链防折叠）</span>
            <el-button size="small" plain type="success" @click="copyComment">
              <Icon icon="ep:document-copy" class="mr-4px" /> 一键复制评论区
            </el-button>
          </div>
          <el-input
            v-model="commentDraft"
            type="textarea"
            :rows="3"
            placeholder="首条评论跟评文案，建议使用 {淘口令} 与 {短链}"
          />
          <div class="comment-bubble">
            <span class="comment-author">我（首评置顶）：</span>
            <span>{{ renderedComment }}</span>
          </div>
        </div>
      </div>

      <!-- 底部常驻操作栏 -->
      <div class="sticky-action-bar">
        <div class="adzone-picker">
          <span class="picker-label">推广位(PID)</span>
          <el-select
            :model-value="selectedAdzoneId"
            placeholder="默认推广位"
            clearable
            filterable
            class="adzone-select"
            :loading="adzoneLoading"
            @update:model-value="emit('update:selectedAdzoneId', $event)"
          >
            <el-option
              v-for="item in adzoneOptions"
              :key="item.adzoneId"
              :label="formatAdzoneLabel(item)"
              :value="item.adzoneId"
            />
          </el-select>
        </div>
        <div class="bar-actions">
          <el-button plain @click="handleBatchSaveImages">
            <Icon icon="ep:download" class="mr-4px" /> 批量保存配图
          </el-button>
          <el-button type="primary" :loading="linkLoading" @click="handleTransferAndCopyComment">
            <Icon icon="ep:connection" class="mr-4px" /> 一键转链并复制评论区
          </el-button>
        </div>
      </div>
    </div>

    <!-- 右栏：朋友圈种草范例 & AI 联动 -->
    <div class="right-pane">
      <div class="ai-linkage-card">
        <div class="linkage-title">AI 朋友圈种草文案</div>
        <div class="linkage-desc">
          自动生成「真实体验感正文 + 防折叠评论区口令」两段式文案，或进入 AI 会话多轮精调
        </div>
        <div class="linkage-actions">
          <el-button
            type="primary"
            :loading="aiWriter.generating.value"
            @click="handleAiGenerateMoments"
          >
            <Icon icon="ep:magic-stick" class="mr-4px" /> AI 生成种草/真实体验风文案
          </el-button>
          <el-button v-if="aiWriter.generating.value" type="danger" plain @click="aiWriter.stop()">
            停止
          </el-button>
          <el-button type="success" plain @click="handleJumpToAiChat">
            <Icon icon="ep:chat-line-round" class="mr-4px" /> 跳转 AI 会话精调
          </el-button>
        </div>
      </div>

      <div class="reference-panel">
        <div class="ref-head">
          <span class="ref-title">朋友圈精选种草范例</span>
          <span class="ref-tip">防折叠结构 · 一键套用</span>
        </div>
        <div class="ref-list">
          <div v-for="preset in MOMENTS_PRESETS" :key="preset.id" class="ref-item">
            <div class="ref-item-top">
              <div class="flex items-center gap-6px">
                <el-tag size="small" effect="plain" type="success">{{ preset.tag }}</el-tag>
                <b>{{ preset.name }}</b>
              </div>
              <div class="flex items-center gap-4px">
                <el-button link type="primary" size="small" @click="applyPreset(preset)">
                  一键套用
                </el-button>
                <el-button link size="small" @click="copyPresetBody(preset)">复制正文</el-button>
              </div>
            </div>
            <div class="ref-body">{{ renderPromoTemplate(preset.bodyTemplate, goods, linkResult) }}</div>
            <div class="ref-comment">
              评论区：{{ renderPromoTemplate(preset.commentTemplate, goods, linkResult) }}
            </div>
          </div>
        </div>
      </div>
    </div>

    <input
      ref="uploadRef"
      type="file"
      accept="image/*"
      multiple
      class="hidden"
      @change="handleUploadChange"
    />
  </div>
</template>

<script setup lang="ts">
import { useClipboard } from '@vueuse/core'
import type { CpsAdzoneVO } from '@/api/cps/adzone'
import type { CpsGoodsSquareGoodsVO, CpsGoodsSquareLinkRespVO } from '@/api/cps/goodsSquare'
import { AiWriteTypeEnum } from '@/views/ai/utils/constants'
import {
  buildGoodsSummaryText,
  MOMENTS_PRESETS,
  renderPromoTemplate,
  type MomentsPresetItem,
  type PromoMaterialImage
} from './promoTemplates'
import { usePromoAiWriter } from './usePromoAiWriter'

defineOptions({ name: 'MomentsPromoTab' })

const props = defineProps<{
  goods?: CpsGoodsSquareGoodsVO
  materialImages: PromoMaterialImage[]
  adzoneOptions: CpsAdzoneVO[]
  adzoneLoading: boolean
  selectedAdzoneId?: string
  linkResult?: CpsGoodsSquareLinkRespVO
  linkLoading: boolean
}>()

const emit = defineEmits<{
  'update:selectedAdzoneId': [value: string | undefined]
  'request-link': [callback?: (result?: CpsGoodsSquareLinkRespVO) => void]
  'optimize-image': [payload: { url: string; label: string }]
  'add-material': [payload: { url: string; label: string; source: 'upload' }]
  'jump-chat': [payload: { scene: 'cps_moments'; sceneLabel: string; prompt: string }]
}>()

const message = useMessage()
const { copy } = useClipboard()
const aiWriter = usePromoAiWriter()

const activePresetId = ref(MOMENTS_PRESETS[0].id)
const bodyDraft = ref(MOMENTS_PRESETS[0].bodyTemplate)
const commentDraft = ref(MOMENTS_PRESETS[0].commentTemplate)
const selectedImages = ref<string[]>([])
const uploadRef = ref<HTMLInputElement>()

const renderedBody = computed(() =>
  renderPromoTemplate(bodyDraft.value, props.goods, props.linkResult)
)
const renderedComment = computed(() =>
  renderPromoTemplate(commentDraft.value, props.goods, props.linkResult)
)

watch(
  () => props.materialImages,
  (list) => {
    const urls = list.map((item) => item.url)
    selectedImages.value = selectedImages.value.filter((url) => urls.includes(url))
    if (selectedImages.value.length === 0 && urls.length > 0) {
      selectedImages.value = urls.slice(0, 4)
    }
  },
  { immediate: true, deep: true }
)

const applyPreset = (preset: MomentsPresetItem) => {
  activePresetId.value = preset.id
  bodyDraft.value = preset.bodyTemplate
  commentDraft.value = preset.commentTemplate
}

const toggleImage = (url: string) => {
  if (selectedImages.value.includes(url)) {
    if (selectedImages.value.length === 1) {
      message.warning('至少保留 1 张配图')
      return
    }
    selectedImages.value = selectedImages.value.filter((item) => item !== url)
    return
  }
  if (selectedImages.value.length >= 9) {
    message.warning('朋友圈最多选择 9 张配图')
    return
  }
  selectedImages.value = [...selectedImages.value, url]
}

const removeImage = (url: string) => {
  selectedImages.value = selectedImages.value.filter((item) => item !== url)
}

const selectAllImages = () => {
  selectedImages.value = props.materialImages.map((item) => item.url).slice(0, 9)
}

const replaceImageUrl = (oldUrl: string, newUrl: string) => {
  if (selectedImages.value.includes(oldUrl)) {
    selectedImages.value = selectedImages.value.map((url) => (url === oldUrl ? newUrl : url))
  } else if (selectedImages.value.length < 9) {
    selectedImages.value = [newUrl, ...selectedImages.value]
  } else {
    selectedImages.value = [newUrl, ...selectedImages.value.slice(1)]
  }
}

const triggerUpload = () => {
  uploadRef.value?.click()
}

const handleUploadChange = (event: Event) => {
  const files = Array.from((event.target as HTMLInputElement).files || [])
  files.slice(0, Math.max(0, 9 - selectedImages.value.length)).forEach((file) => {
    const reader = new FileReader()
    reader.onload = () => {
      const dataUrl = String(reader.result || '')
      if (!dataUrl) return
      emit('add-material', { url: dataUrl, label: `实拍图 ${file.name.slice(0, 8)}`, source: 'upload' })
      if (selectedImages.value.length < 9) {
        selectedImages.value = [...selectedImages.value, dataUrl]
      }
    }
    reader.readAsDataURL(file)
  })
  ;(event.target as HTMLInputElement).value = ''
}

const copyBody = async () => {
  if (!renderedBody.value) return
  await copy(renderedBody.value)
  message.success('朋友圈正文已复制')
}

const copyComment = async () => {
  if (!renderedComment.value) return
  await copy(renderedComment.value)
  message.success('评论区跟评文案已复制')
}

const copyPresetBody = async (preset: MomentsPresetItem) => {
  await copy(renderPromoTemplate(preset.bodyTemplate, props.goods, props.linkResult))
  message.success('范例正文已复制')
}

const handleTransferAndCopyComment = () => {
  emit('request-link', async (result) => {
    const commentText = renderPromoTemplate(commentDraft.value, props.goods, result || props.linkResult)
    await copy(commentText)
    if (result?.linkStatus === 'SUCCESS') {
      message.success('转链完成，已复制最新评论区口令/短链文案')
    } else {
      message.warning('未获取到新转链结果，已复制当前评论区文案')
    }
  })
}

const handleBatchSaveImages = async () => {
  if (selectedImages.value.length === 0) {
    message.warning('当前没有可保存的配图')
    return
  }
  let downloaded = 0
  for (let i = 0; i < selectedImages.value.length; i++) {
    const url = selectedImages.value[i]
    try {
      const resp = await fetch(url)
      const blob = await resp.blob()
      const objectUrl = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = objectUrl
      link.download = `moments-${props.goods?.goodsId || 'goods'}-${i + 1}.png`
      link.click()
      URL.revokeObjectURL(objectUrl)
      downloaded++
    } catch {
      window.open(url, '_blank')
    }
  }
  message.success(`已触发 ${downloaded || selectedImages.value.length} 张配图保存`)
}

const handleAiGenerateMoments = async () => {
  if (!props.goods) return
  const prompt = [
    '请为以下商品撰写一条高真实感、防折叠的微信朋友圈带货文案：',
    buildGoodsSummaryText(props.goods),
    '要求严格按以下分隔格式输出两部分内容：',
    '【朋友圈正文】',
    '（真实体验种草口吻，3-5 行，自然口语化，不放链接与口令，可提及优惠价并引导看评论区）',
    '【评论区跟评】',
    '（简洁领券指引，必须原样包含占位符 {淘口令} 与 {短链}）'
  ].join('\n')

  try {
    const result = await aiWriter.run({
      type: AiWriteTypeEnum.XIAOHONGSHU,
      prompt,
      sceneParams: {
        audience: '微信朋友圈好友与私域客户',
        style: '种草',
        emoji: true,
        tagCount: 0
      },
      onDelta: (_delta, full) => {
        const parts = full.split(/【评论区跟评】/)
        bodyDraft.value = parts[0].replace(/【朋友圈正文】/g, '').trim()
        if (parts[1]) {
          commentDraft.value = parts[1].trim()
        }
      }
    })
    if (result) {
      const parts = result.split(/【评论区跟评】/)
      bodyDraft.value = parts[0].replace(/【朋友圈正文】/g, '').trim()
      if (parts[1]?.trim()) {
        commentDraft.value = parts[1].trim()
      }
      if (!commentDraft.value.includes('{淘口令}') && !commentDraft.value.includes('{短链}')) {
        commentDraft.value = `${commentDraft.value}\n口令：{淘口令}\n直达：{短链}`
      }
      message.success('AI 朋友圈种草文案已生成')
    }
  } catch {
    // error already notified
  }
}

const handleJumpToAiChat = () => {
  const prompt = [
    '请作为私域朋友圈种草文案专家，帮我优化以下商品的朋友圈发布内容（正文防折叠 + 评论区跟评）：',
    '',
    buildGoodsSummaryText(props.goods),
    '',
    '当前正文草稿：',
    bodyDraft.value,
    '',
    '当前评论区草稿：',
    commentDraft.value,
    '',
    '请输出 3 套不同人设版本（自用好物分享 / 闺蜜安利 / 限时捡漏汇报），每套分别给出【朋友圈正文】与【评论区跟评（保留 {淘口令} 和 {短链}）】。'
  ].join('\n')
  emit('jump-chat', {
    scene: 'cps_moments',
    sceneLabel: '朋友圈种草文案精调',
    prompt
  })
}

const formatAdzoneLabel = (item: CpsAdzoneVO) =>
  `${item.adzoneName || item.adzoneId}${item.isDefault === 1 ? ' · 默认' : ''}`

defineExpose({ replaceImageUrl })
</script>

<style scoped>
.dual-workbench {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(330px, 0.9fr);
  gap: 18px;
  align-items: start;
}

.left-pane,
.right-pane {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-width: 0;
}

.preset-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.preset-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.preset-pill {
  display: inline-flex;
  align-items: center;
  padding: 6px 12px;
  color: #334155;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  background: #f8fafc;
  border: 1px solid var(--el-border-color);
  border-radius: 999px;
}

.preset-pill.active {
  color: var(--el-color-primary);
  background: #eff6ff;
  border-color: var(--el-color-primary);
}

.moments-card {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 14px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
}

.section-box {
  padding: 12px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 10px;
}

.comment-box {
  background: #f0fdf4;
  border-color: #bbf7d0;
}

.box-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 10px;
}

.box-title {
  color: #1f2a44;
  font-size: 13px;
  font-weight: 700;
}

.box-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.nine-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 120px));
  gap: 8px;
}

.grid-cell {
  position: relative;
  aspect-ratio: 1 / 1;
  overflow: hidden;
  background: #f1f5f9;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.cell-img {
  width: 100%;
  height: 100%;
}

.cell-index {
  position: absolute;
  top: 4px;
  left: 4px;
  width: 18px;
  height: 18px;
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  line-height: 18px;
  text-align: center;
  background: rgb(15 23 42 / 68%);
  border-radius: 999px;
}

.cell-hover-bar {
  position: absolute;
  right: 0;
  bottom: 0;
  left: 0;
  display: flex;
  justify-content: space-around;
  padding: 4px 2px;
  background: rgb(15 23 42 / 72%);
}

.cell-hover-bar button {
  padding: 0 4px;
  color: #fff;
  font-size: 11px;
  cursor: pointer;
  background: transparent;
  border: 0;
}

.cell-hover-bar button:hover {
  color: #93c5fd;
}

.pool-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed #e2e8f0;
}

.pool-label {
  flex-shrink: 0;
  color: #64748b;
  font-size: 12px;
}

.pool-thumbs {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.pool-thumb {
  position: relative;
  width: 44px;
  height: 44px;
  padding: 0;
  overflow: hidden;
  cursor: pointer;
  border: 2px solid transparent;
  border-radius: 6px;
  opacity: 0.65;
}

.pool-thumb.active {
  border-color: var(--el-color-primary);
  opacity: 1;
}

.ai-tag {
  position: absolute;
  right: 2px;
  bottom: 2px;
  padding: 0 3px;
  color: #fff;
  font-size: 9px;
  background: rgb(124 58 237 / 88%);
  border-radius: 3px;
}

.rendered-preview {
  margin-top: 10px;
  padding: 10px 12px;
  background: #f8fafc;
  border-radius: 8px;
}

.preview-label {
  margin-bottom: 4px;
  color: #64748b;
  font-size: 11px;
}

.preview-body {
  color: #1e293b;
  font-size: 13px;
  line-height: 21px;
  white-space: pre-wrap;
  word-break: break-word;
}

.comment-bubble {
  margin-top: 8px;
  padding: 8px 10px;
  color: #14532d;
  font-size: 12.5px;
  line-height: 20px;
  white-space: pre-wrap;
  word-break: break-word;
  background: #dcfce7;
  border-radius: 6px;
}

.comment-author {
  font-weight: 700;
}

.sticky-action-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 12px 14px;
  background: linear-gradient(90deg, #f0fdf4 0%, #fff 55%, #eff6ff 100%);
  border: 1px solid #bbf7d0;
  border-radius: 10px;
}

.adzone-picker {
  display: flex;
  flex: 1;
  align-items: center;
  gap: 8px;
  min-width: 210px;
}

.picker-label {
  flex-shrink: 0;
  color: #475569;
  font-size: 12px;
  font-weight: 700;
}

.adzone-select {
  width: 100%;
  max-width: 260px;
}

.bar-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.ai-linkage-card {
  padding: 14px;
  background: linear-gradient(135deg, #ecfdf5 0%, #eff6ff 100%);
  border: 1px solid #a7f3d0;
  border-radius: 10px;
}

.linkage-title {
  color: #065f46;
  font-size: 14px;
  font-weight: 700;
}

.linkage-desc {
  margin-top: 4px;
  color: #475569;
  font-size: 12px;
  line-height: 18px;
}

.linkage-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
}

.reference-panel {
  padding: 14px;
  background: #f8fafc;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 10px;
}

.ref-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.ref-title {
  color: #1f2a44;
  font-size: 14px;
  font-weight: 700;
}

.ref-tip {
  color: #64748b;
  font-size: 12px;
}

.ref-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.ref-item {
  padding: 12px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.ref-item-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
  font-size: 13px;
}

.ref-body {
  color: #334155;
  font-size: 12.5px;
  line-height: 20px;
  white-space: pre-wrap;
}

.ref-comment {
  margin-top: 8px;
  padding: 6px 8px;
  color: #15803d;
  font-size: 12px;
  white-space: pre-wrap;
  background: #f0fdf4;
  border-radius: 6px;
}

@media (max-width: 1120px) {
  .dual-workbench {
    grid-template-columns: 1fr;
  }
}
</style>
