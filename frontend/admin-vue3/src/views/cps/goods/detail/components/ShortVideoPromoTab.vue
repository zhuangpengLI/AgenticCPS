<template>
  <div class="short-video-workbench">
    <!-- 左栏：结构化短视频脚本 & AI 视频生成提示词 -->
    <div class="left-pane">
      <!-- 风格 + 时长选择 -->
      <div class="config-card">
        <div class="config-row">
          <span class="config-label">带货风格</span>
          <div class="style-pills">
            <button
              v-for="item in SHORT_VIDEO_STYLE_OPTIONS"
              :key="item.value"
              type="button"
              class="style-pill"
              :class="{ active: selectedStyle === item.value }"
              @click="handleSelectStyle(item.value)"
            >
              <span>{{ item.label }}</span>
              <small>{{ item.badge }}</small>
            </button>
          </div>
        </div>

        <div class="config-row mt-10px">
          <span class="config-label">时长规格</span>
          <div class="duration-bar">
            <el-radio-group v-model="selectedDuration" size="small" @change="regenerateLocalDraft">
              <el-radio-button v-for="sec in SHORT_VIDEO_DURATIONS" :key="sec" :value="sec">
                {{ sec }} 秒
              </el-radio-button>
            </el-radio-group>
            <el-tag type="info" effect="plain" size="small">9:16 竖屏短视频</el-tag>
            <el-button
              type="primary"
              size="small"
              :loading="aiWriter.generating.value"
              @click="handleAiEnhanceAll"
            >
              <Icon icon="ep:magic-stick" class="mr-4px" /> AI 深度生成脚本与 Prompt
            </el-button>
            <el-button v-if="aiWriter.generating.value" size="small" type="danger" plain @click="aiWriter.stop()">
              停止
            </el-button>
            <el-button size="small" plain @click="regenerateLocalDraft">恢复结构化初稿</el-button>
          </div>
        </div>
        <div class="style-desc">{{ currentStyleOption.desc }}</div>
      </div>

      <!-- 产出 1：带货口播与分镜脚本 -->
      <div class="output-card">
        <div class="output-head">
          <div>
            <span class="output-badge script">产出 1</span>
            <b>带货口播与分镜脚本</b>
            <span class="output-hint">黄金 3 秒钩子 · 卖点展示 · 价格对比 · CTA 引导</span>
          </div>
          <div class="flex items-center gap-6px">
            <el-button size="small" plain @click="copyText(oralScript, '带货脚本')">
              <Icon icon="ep:document-copy" class="mr-3px" /> 复制脚本
            </el-button>
          </div>
        </div>
        <el-input
          v-model="oralScript"
          type="textarea"
          :rows="9"
          placeholder="结构化带货口播与分镜脚本..."
        />
      </div>

      <!-- 产出 2：AI 视频生成提示词（中/英双语，可直接用于文生/图生视频） -->
      <div class="output-card prompt-card">
        <div class="output-head">
          <div>
            <span class="output-badge prompt">产出 2</span>
            <b>AI 视频生成提示词（Prompt）</b>
            <span class="output-hint">中/英画面描述 · 主体一致性 · 运镜指令 · 光影质感</span>
          </div>
          <div class="flex items-center gap-6px">
            <el-button size="small" plain @click="copyText(videoPrompt, 'AI 视频提示词')">
              <Icon icon="ep:document-copy" class="mr-3px" /> 复制 Prompt
            </el-button>
          </div>
        </div>
        <el-input
          v-model="videoPrompt"
          type="textarea"
          :rows="7"
          placeholder="可直接用于站内 AI 视频创作页（图生视频/参考生视频/文生视频）的提示词..."
        />
      </div>
    </div>

    <!-- 右栏：商品参考图 + 双联动跳转 + 分镜参考流 -->
    <div class="right-pane">
      <!-- 双联动跳转主面板 -->
      <div class="handoff-panel">
        <div class="handoff-title">一站式 AI 短视频创作联动</div>
        <div class="handoff-desc">
          一键携带当前商品信息、分镜脚本、视频 Prompt 与商品参考图直达站内 AI 模块，无需手动复制粘贴
        </div>

        <div class="ref-image-box">
          <div class="ref-image-head">
            <span>视频首帧 / 主体参考图</span>
            <el-button
              v-if="selectedRefImage"
              link
              type="primary"
              size="small"
              @click="emit('optimize-image', { url: selectedRefImage, label: '短视频参考图' })"
            >
              <Icon icon="ep:magic-stick" class="mr-3px" /> 先 AI 优化参考图
            </el-button>
          </div>
          <div class="ref-image-row">
            <el-image
              v-if="selectedRefImage"
              :src="selectedRefImage"
              :preview-src-list="materialImages.map((i) => i.url)"
              fit="cover"
              class="ref-main-img"
            />
            <div class="ref-thumbs">
              <button
                v-for="img in materialImages"
                :key="img.id"
                type="button"
                class="ref-thumb"
                :class="{ active: selectedRefImage === img.url }"
                @click="selectedRefImage = img.url"
              >
                <el-image :src="img.url" fit="cover" class="w-full h-full" />
                <span v-if="img.source === 'ai'" class="ai-dot">AI</span>
              </button>
            </div>
          </div>
        </div>

        <div class="handoff-buttons">
          <el-button type="primary" size="large" class="w-full" @click="handleJumpToAiVideo">
            <Icon icon="ep:video-camera" class="mr-5px" /> 携带提示词生成短视频（AI 视频创作页）
          </el-button>
          <el-button type="success" plain size="large" class="w-full !ml-0" @click="handleJumpToAiChat">
            <Icon icon="ep:chat-line-round" class="mr-5px" /> 跳转 AI 会话打磨脚本与分镜
          </el-button>
          <el-button plain class="w-full !ml-0" @click="handleJumpToAiDrama">
            <Icon icon="ep:film" class="mr-5px" /> 导入 AI 短剧制作多镜头分镜（9:16）
          </el-button>
        </div>
      </div>

      <!-- 短视频分镜拆解参考流 -->
      <div class="storyboard-ref-card">
        <div class="sb-head">
          <span class="sb-title">高转化带货分镜结构参考</span>
          <el-tag size="small" effect="plain">{{ selectedDuration }}s · 9:16</el-tag>
        </div>
        <div class="sb-list">
          <div v-for="shot in storyboardGuides" :key="shot.phase" class="sb-item">
            <div class="sb-phase">{{ shot.phase }}</div>
            <div class="sb-body">
              <b>{{ shot.title }}</b>
              <p>{{ shot.tip }}</p>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useClipboard } from '@vueuse/core'
import type { CpsGoodsSquareGoodsVO } from '@/api/cps/goodsSquare'
import { AiWriteTypeEnum } from '@/views/ai/utils/constants'
import { saveAiHandoffDraft } from '@/utils/aiHandoffDraft'
import {
  buildGoodsSummaryText,
  buildShortVideoDraftBundle,
  getShortGoodsTitle,
  SHORT_VIDEO_DURATIONS,
  SHORT_VIDEO_STYLE_OPTIONS,
  type PromoMaterialImage,
  type ShortVideoDuration,
  type ShortVideoStyleCode
} from './promoTemplates'
import { usePromoAiWriter } from './usePromoAiWriter'

defineOptions({ name: 'ShortVideoPromoTab' })

const props = defineProps<{
  goods?: CpsGoodsSquareGoodsVO
  materialImages: PromoMaterialImage[]
}>()

const emit = defineEmits<{
  'optimize-image': [payload: { url: string; label: string }]
  'jump-chat': [payload: { scene: 'cps_short_video'; sceneLabel: string; prompt: string }]
}>()

const message = useMessage()
const router = useRouter()
const { copy } = useClipboard()
const aiWriter = usePromoAiWriter()

const selectedStyle = ref<ShortVideoStyleCode>('oral_sell')
const selectedDuration = ref<ShortVideoDuration>(30)
const oralScript = ref('')
const videoPrompt = ref('')
const dramaIdea = ref('')
const selectedRefImage = ref('')

const currentStyleOption = computed(
  () =>
    SHORT_VIDEO_STYLE_OPTIONS.find((item) => item.value === selectedStyle.value) ||
    SHORT_VIDEO_STYLE_OPTIONS[0]
)

const storyboardGuides = computed(() => [
  {
    phase: '0-3s',
    title: '黄金前 3 秒强钩子',
    tip: '首帧直接给商品近景或痛点反差，字幕叠加券后价差制造停留'
  },
  {
    phase: '3-15s',
    title: '卖点可视化验证',
    tip: '围绕材质/细节/使用效果做 2-3 组快速切换特写，强化真实可信度'
  },
  {
    phase: '15-25s',
    title: '价格锚点与销量背书',
    tip: '原价对比券后价，配合店铺口碑与月销量数据打消下单顾虑'
  },
  {
    phase: '末尾 5s',
    title: '明确 CTA 转化收口',
    tip: '引导点击左下角/评论区领券锁单，营造限时优惠紧迫感'
  }
])

const regenerateLocalDraft = () => {
  const bundle = buildShortVideoDraftBundle(props.goods, selectedStyle.value, selectedDuration.value)
  oralScript.value = bundle.oralScript
  videoPrompt.value = bundle.videoPrompt
  dramaIdea.value = bundle.dramaIdea
}

const handleSelectStyle = (style: ShortVideoStyleCode) => {
  selectedStyle.value = style
  regenerateLocalDraft()
}

watch(
  () => props.goods?.goodsId,
  () => {
    regenerateLocalDraft()
  },
  { immediate: true }
)

watch(
  () => props.materialImages,
  (list) => {
    if (!selectedRefImage.value || !list.some((item) => item.url === selectedRefImage.value)) {
      selectedRefImage.value = list[0]?.url || ''
    }
  },
  { immediate: true, deep: true }
)

const replaceImageUrl = (oldUrl: string, newUrl: string) => {
  if (!selectedRefImage.value || selectedRefImage.value === oldUrl) {
    selectedRefImage.value = newUrl
  }
}

const copyText = async (text: string, label: string) => {
  if (!text?.trim()) return
  await copy(text)
  message.success(`${label}已复制`)
}

const handleAiEnhanceAll = async () => {
  if (!props.goods) return
  const prompt = [
    `请作为资深短视频带货编导与 AI 视频提示词专家，为以下商品创作「${currentStyleOption.value.label}」风格的 ${selectedDuration.value} 秒 9:16 竖屏短视频方案：`,
    buildGoodsSummaryText(props.goods),
    '',
    '请严格按以下两个标记分段输出，便于系统自动拆分填充：',
    '===SCRIPT===',
    '（带货口播与分镜脚本：包含时间轴、画面景别、口播台词、花字建议、价格对比与 CTA 引导）',
    '===VIDEO_PROMPT===',
    '（可直接用于 AI 图生视频/文生视频的专业提示词，包含中文画面描述与 English Prompt，突出参考图商品主体一致性、运镜指令、光影质感与 9:16 竖屏商业广告节奏）'
  ].join('\n')

  try {
    const result = await aiWriter.run({
      type: AiWriteTypeEnum.GENERAL,
      prompt,
      onDelta: (_delta, full) => {
        const parts = full.split('===VIDEO_PROMPT===')
        const scriptPart = parts[0].replace('===SCRIPT===', '').trim()
        if (scriptPart) oralScript.value = scriptPart
        if (parts[1]?.trim()) videoPrompt.value = parts[1].trim()
      }
    })
    if (result) {
      const parts = result.split('===VIDEO_PROMPT===')
      const scriptPart = parts[0].replace('===SCRIPT===', '').trim()
      if (scriptPart) oralScript.value = scriptPart
      if (parts[1]?.trim()) videoPrompt.value = parts[1].trim()
      message.success('AI 短视频脚本与视频提示词已生成')
    }
  } catch {
    // already notified
  }
}

const handleJumpToAiChat = () => {
  const prompt = [
    `请作为短视频带货总编导，帮我多轮打磨以下商品的 ${selectedDuration.value} 秒「${currentStyleOption.value.label}」9:16 竖屏短视频脚本与分镜：`,
    '',
    buildGoodsSummaryText(props.goods),
    '',
    '【当前口播与分镜脚本初稿】',
    oralScript.value,
    '',
    '【当前 AI 视频生成 Prompt】',
    videoPrompt.value,
    '',
    '请先点评前 3 秒钩子强度与转化漏洞，然后给出优化后的分镜表（镜号/时长/画面/运镜/口播/花字）和更适合图生视频的英文 Prompt。'
  ].join('\n')
  emit('jump-chat', {
    scene: 'cps_short_video',
    sceneLabel: `短视频脚本打磨（${currentStyleOption.value.label}）`,
    prompt
  })
}

const handleJumpToAiVideo = () => {
  const finalPrompt = videoPrompt.value.trim() || oralScript.value.trim()
  if (!finalPrompt) {
    message.warning('请先生成或填写 AI 视频提示词')
    return
  }
  const draftKey = saveAiHandoffDraft({
    target: 'video',
    scene: 'cps_short_video',
    prompt: finalPrompt.slice(0, 1950),
    referenceImageUrl: selectedRefImage.value || props.goods?.mainPic,
    ratio: '9:16',
    duration: selectedDuration.value <= 15 ? 5 : 10,
    preferredMode: selectedRefImage.value || props.goods?.mainPic ? 'image' : 'text',
    goodsTitle: props.goods?.title
  })
  router.push({
    path: '/ai/video',
    query: { draftKey, scene: 'cps_short_video' }
  })
}

const handleJumpToAiDrama = () => {
  const title = getShortGoodsTitle(props.goods?.title, 22)
  const draftKey = saveAiHandoffDraft({
    target: 'drama',
    scene: 'cps_short_video',
    name: `${title}-${currentStyleOption.value.label}`.slice(0, 60),
    description: `CPS 商品 ${props.goods?.goodsId || ''} 的 ${selectedDuration.value}s 竖屏带货分镜项目`,
    idea: `${dramaIdea.value}\n\n【口播与分镜脚本】\n${oralScript.value}\n\n【画面风格 Prompt】\n${videoPrompt.value}`.slice(0, 4800),
    composeAspectRatio: '9:16',
    goodsTitle: props.goods?.title
  })
  router.push({
    name: 'AiDramaProjectCreate',
    query: { draftKey, scene: 'cps_short_video' }
  })
}

defineExpose({ replaceImageUrl })
</script>

<style scoped>
.short-video-workbench {
  display: grid;
  grid-template-columns: minmax(0, 1.25fr) minmax(320px, 0.85fr);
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

.config-card,
.output-card,
.storyboard-ref-card {
  padding: 14px;
  background: #f8fafc;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 10px;
}

.config-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.config-label {
  flex-shrink: 0;
  color: #1f2a44;
  font-size: 13px;
  font-weight: 700;
}

.style-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.style-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 11px;
  color: #334155;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  background: #fff;
  border: 1px solid var(--el-border-color);
  border-radius: 999px;
}

.style-pill small {
  color: #64748b;
  font-size: 11px;
  font-weight: 500;
}

.style-pill.active {
  color: var(--el-color-primary);
  background: #eff6ff;
  border-color: var(--el-color-primary);
}

.duration-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.style-desc {
  margin-top: 8px;
  color: #64748b;
  font-size: 12px;
}

.output-card {
  background: #fff;
}

.prompt-card {
  background: #faf5ff;
  border-color: #e9d5ff;
}

.output-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 10px;
}

.output-badge {
  display: inline-block;
  margin-right: 6px;
  padding: 2px 7px;
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  border-radius: 999px;
}

.output-badge.script {
  background: #2563eb;
}

.output-badge.prompt {
  background: #7c3aed;
}

.output-hint {
  margin-left: 8px;
  color: #64748b;
  font-size: 12px;
}

.handoff-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 16px;
  background: linear-gradient(135deg, #eef2ff 0%, #f5f3ff 52%, #ecfeff 100%);
  border: 1px solid #c7d2fe;
  border-radius: 12px;
}

.handoff-title {
  color: #1e1b4b;
  font-size: 15px;
  font-weight: 800;
}

.handoff-desc {
  color: #475569;
  font-size: 12px;
  line-height: 18px;
}

.ref-image-box {
  padding: 10px;
  background: rgb(255 255 255 / 85%);
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.ref-image-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
  color: #334155;
  font-size: 12px;
  font-weight: 600;
}

.ref-image-row {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}

.ref-main-img {
  flex-shrink: 0;
  width: 84px;
  height: 84px;
  border-radius: 8px;
}

.ref-thumbs {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.ref-thumb {
  position: relative;
  width: 44px;
  height: 44px;
  padding: 0;
  overflow: hidden;
  cursor: pointer;
  border: 2px solid transparent;
  border-radius: 6px;
}

.ref-thumb.active {
  border-color: #7c3aed;
}

.ai-dot {
  position: absolute;
  right: 2px;
  bottom: 2px;
  padding: 0 3px;
  color: #fff;
  font-size: 9px;
  background: rgb(124 58 237 / 88%);
  border-radius: 3px;
}

.handoff-buttons {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.sb-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.sb-title {
  color: #1f2a44;
  font-size: 14px;
  font-weight: 700;
}

.sb-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.sb-item {
  display: flex;
  gap: 10px;
  padding: 10px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.sb-phase {
  flex-shrink: 0;
  min-width: 54px;
  height: fit-content;
  padding: 3px 6px;
  color: #2563eb;
  font-size: 11px;
  font-weight: 700;
  text-align: center;
  background: #eff6ff;
  border-radius: 6px;
}

.sb-body b {
  color: #1f2a44;
  font-size: 13px;
}

.sb-body p {
  margin: 4px 0 0;
  color: #64748b;
  font-size: 12px;
  line-height: 18px;
}

@media (max-width: 1120px) {
  .short-video-workbench {
    grid-template-columns: 1fr;
  }
}
</style>
