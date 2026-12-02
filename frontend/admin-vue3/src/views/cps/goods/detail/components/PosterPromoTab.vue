<template>
  <div class="poster-workbench">
    <!-- 左栏：海报实时预览与下载 -->
    <div class="preview-column">
      <div class="pane-head">
        <span class="pane-title">海报实时预览</span>
        <div class="flex items-center gap-6px">
          <el-tag size="small" effect="plain">{{ currentTemplateLabel }}</el-tag>
          <el-tag v-if="showQr" size="small" type="success" effect="plain">
            {{ linkResult?.shortUrl || linkResult?.mobileUrl ? '已含推广码' : '商品码预览' }}
          </el-tag>
        </div>
      </div>

      <div class="poster-stage">
        <img v-if="posterDataUrl" :src="posterDataUrl" alt="推广海报预览" class="poster-image" />
        <div v-else class="poster-loading">正在渲染海报预览...</div>
        <canvas ref="canvasRef" class="hidden" width="600" height="900"></canvas>
      </div>

      <div class="preview-actions">
        <el-button type="primary" :loading="rendering" @click="handleDownload">
          <Icon icon="ep:download" class="mr-4px" /> 一键下载海报
        </el-button>
        <el-button plain @click="handleCopyPosterImage">
          <Icon icon="ep:document-copy" class="mr-4px" /> 复制海报图
        </el-button>
        <el-button
          v-if="slotImages[0]"
          plain
          type="primary"
          @click="emit('optimize-image', { url: slotImages[0], label: '海报主图' })"
        >
          <Icon icon="ep:magic-stick" class="mr-4px" /> AI 优化海报主图
        </el-button>
      </div>
    </div>

    <!-- 右栏：版式/标签编辑 + AI 标题与 AI 绘图联动 -->
    <div class="editor-column">
      <div class="ai-linkage-card">
        <div class="linkage-title">AI 海报创意与绘图联动</div>
        <div class="linkage-desc">
          一键生成吸睛海报主/副标题，或直接携带当前商品主图前往 AI 绘图生成定制营销海报
        </div>
        <div class="linkage-actions">
          <el-button
            type="primary"
            :loading="aiWriter.generating.value"
            @click="handleAiGenerateHeadlines"
          >
            <Icon icon="ep:magic-stick" class="mr-4px" /> AI 生成海报主/副标题
          </el-button>
          <el-button type="warning" plain @click="handleJumpToAiImagePoster">
            <Icon icon="ep:picture" class="mr-4px" /> 跳转 AI 绘图生成定制海报
          </el-button>
          <el-button type="success" plain @click="handleJumpToAiChat">
            <Icon icon="ep:chat-line-round" class="mr-4px" /> AI 会话精调
          </el-button>
        </div>
      </div>

      <div class="editor-card">
        <div class="editor-section">
          <div class="editor-label">1. 海报/拼图版式</div>
          <div class="layout-picker">
            <button
              v-for="item in layoutOptions"
              :key="item.value"
              type="button"
              class="layout-btn"
              :class="{ active: layoutCode === item.value }"
              @click="layoutCode = item.value"
            >
              <span class="layout-icon" :class="item.value">
                <i v-for="n in item.blocks" :key="n"></i>
              </span>
              <b>{{ item.label }}</b>
              <small>{{ item.desc }}</small>
            </button>
          </div>
        </div>

        <div class="editor-section">
          <div class="editor-label">2. 价格标签样式</div>
          <el-radio-group v-model="labelStyle" size="small">
            <el-radio-button value="bar">大促长条</el-radio-button>
            <el-radio-button value="circle">爆款徽章</el-radio-button>
            <el-radio-button value="notice">限时预告</el-radio-button>
            <el-radio-button value="jhs">聚划算风</el-radio-button>
            <el-radio-button value="tqg">淘抢购风</el-radio-button>
            <el-radio-button value="brand">品牌质感</el-radio-button>
          </el-radio-group>
        </div>

        <div class="editor-section">
          <div class="editor-label">3. 海报文案与价格标签</div>
          <div class="text-grid">
            <el-input v-model="posterCopy.headline" placeholder="吸睛主标题">
              <template #prepend>主标题</template>
            </el-input>
            <el-input v-model="posterCopy.subline" placeholder="核心卖点/副标题">
              <template #prepend>副标题</template>
            </el-input>
            <el-input v-model="posterCopy.priceLabel" placeholder="如：券后仅">
              <template #prepend>价格前缀</template>
            </el-input>
            <el-input v-model="posterCopy.priceValue" placeholder="如：¥29.9">
              <template #prepend>券后价</template>
            </el-input>
            <el-input v-model="posterCopy.couponBadge" placeholder="如：立省¥20">
              <template #prepend>券额标签</template>
            </el-input>
            <el-input v-model="posterCopy.originText" placeholder="如：原价 ¥49.9">
              <template #prepend>原价/背书</template>
            </el-input>
          </div>
        </div>

        <div class="editor-section">
          <div class="slot-head">
            <span class="editor-label mb-0">4. 拼图配图槽位（可点选素材或本地上传）</span>
            <el-checkbox v-model="showQr">展示推广二维码</el-checkbox>
          </div>
          <div class="slot-row">
            <div v-for="slotIdx in activeSlotCount" :key="slotIdx" class="slot-item">
              <div class="slot-thumb" @click="triggerUpload(slotIdx - 1)">
                <el-image
                  v-if="slotImages[slotIdx - 1]"
                  :src="slotImages[slotIdx - 1]"
                  fit="cover"
                  class="w-full h-full"
                />
                <span v-else class="slot-placeholder">+ 上传图 {{ slotIdx }}</span>
              </div>
              <div class="slot-ops">
                <el-button link size="small" @click="triggerUpload(slotIdx - 1)">替换</el-button>
                <el-button
                  v-if="slotImages[slotIdx - 1]"
                  link
                  type="primary"
                  size="small"
                  @click="emit('optimize-image', { url: slotImages[slotIdx - 1], label: `海报配图 ${slotIdx}` })"
                >
                  AI优化
                </el-button>
              </div>
            </div>
          </div>

          <div v-if="materialImages.length > 0" class="material-quick-strip">
            <span class="quick-label">快速填主图：</span>
            <button
              v-for="img in materialImages"
              :key="img.id"
              type="button"
              class="quick-thumb"
              :class="{ active: slotImages[0] === img.url }"
              @click="applyMaterialToMainSlot(img.url)"
            >
              <el-image :src="img.url" fit="cover" class="w-full h-full" />
            </button>
          </div>
        </div>

        <!-- 推广位与刷新推广码 -->
        <div class="sticky-qr-bar">
          <el-select
            :model-value="selectedAdzoneId"
            placeholder="默认推广位"
            clearable
            filterable
            class="flex-1"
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
          <el-button type="primary" plain :loading="linkLoading" @click="handleRefreshPromoQr">
            <Icon icon="ep:connection" class="mr-4px" /> 转链并更新海报二维码
          </el-button>
        </div>
      </div>
    </div>

    <input
      ref="fileInputRef"
      type="file"
      accept="image/*"
      class="hidden"
      @change="handleSlotFileChange"
    />
  </div>
</template>

<script setup lang="ts">
import QRCode from 'qrcode'
import { useClipboard } from '@vueuse/core'
import type { CpsAdzoneVO } from '@/api/cps/adzone'
import type { CpsGoodsSquareGoodsVO, CpsGoodsSquareLinkRespVO } from '@/api/cps/goodsSquare'
import { AiWriteTypeEnum } from '@/views/ai/utils/constants'
import { saveAiHandoffDraft } from '@/utils/aiHandoffDraft'
import {
  buildGoodsSummaryText,
  formatPromoMoney,
  getShortGoodsTitle,
  type PromoMaterialImage
} from './promoTemplates'
import { usePromoAiWriter } from './usePromoAiWriter'

defineOptions({ name: 'PosterPromoTab' })

type PosterLayoutCode = 'single' | 'three' | 'stack'
type PosterLabelStyle = 'bar' | 'circle' | 'notice' | 'jhs' | 'tqg' | 'brand'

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
  'jump-chat': [payload: { scene: 'cps_poster'; sceneLabel: string; prompt: string }]
}>()

const message = useMessage()
const router = useRouter()
const { copy } = useClipboard()
const aiWriter = usePromoAiWriter()

const canvasRef = ref<HTMLCanvasElement>()
const fileInputRef = ref<HTMLInputElement>()
const uploadSlotIndex = ref(0)
const rendering = ref(false)
const posterDataUrl = ref('')

const layoutCode = ref<PosterLayoutCode>('single')
const labelStyle = ref<PosterLabelStyle>('bar')
const showQr = ref(true)
const slotImages = reactive<string[]>(['', '', ''])

const posterCopy = reactive({
  headline: '',
  subline: '',
  priceLabel: '券后到手',
  priceValue: '¥0.00',
  couponBadge: '限时特惠',
  originText: ''
})

const layoutOptions: Array<{
  value: PosterLayoutCode
  label: string
  desc: string
  blocks: number
}> = [
  { value: 'single', label: '主图大海报', desc: '单图聚焦+底栏码', blocks: 1 },
  { value: 'three', label: '三图拼图海报', desc: '1 主图 + 2 细节图', blocks: 3 },
  { value: 'stack', label: '双图对比海报', desc: '上下双图+价签条', blocks: 2 }
]

const labelPalettes: Record<PosterLabelStyle, { primary: string; accent: string; bg: string }> = {
  bar: { primary: '#e11d48', accent: '#fb923c', bg: '#fff1f2' },
  circle: { primary: '#dc2626', accent: '#f59e0b', bg: '#fef2f2' },
  notice: { primary: '#7c3aed', accent: '#ec4899', bg: '#f5f3ff' },
  jhs: { primary: '#ea580c', accent: '#facc15', bg: '#fff7ed' },
  tqg: { primary: '#be123c', accent: '#fb7185', bg: '#fff1f2' },
  brand: { primary: '#0f172a', accent: '#d97706', bg: '#f8fafc' }
}

const activeSlotCount = computed(() =>
  layoutCode.value === 'three' ? 3 : layoutCode.value === 'stack' ? 2 : 1
)
const currentTemplateLabel = computed(
  () => layoutOptions.find((item) => item.value === layoutCode.value)?.label || '海报'
)

const syncFromGoods = () => {
  const g = props.goods
  if (!g) return
  posterCopy.headline = getShortGoodsTitle(g.title, 20)
  posterCopy.subline = g.sellingPoint?.trim() || `${g.shopName || '品牌精选'} · 好评热卖`
  posterCopy.priceValue = formatPromoMoney(g.actualPrice)
  posterCopy.couponBadge = g.couponPrice ? `领券省 ${formatPromoMoney(g.couponPrice)}` : '限时特惠'
  posterCopy.originText = g.originalPrice ? `日常价 ${formatPromoMoney(g.originalPrice)}` : ''
}

watch(
  () => props.goods,
  () => {
    syncFromGoods()
  },
  { immediate: true }
)

watch(
  () => props.materialImages,
  (list) => {
    const urls = list.map((item) => item.url)
    if (!slotImages[0] && urls[0]) slotImages[0] = urls[0]
    if (!slotImages[1] && (urls[1] || urls[0])) slotImages[1] = urls[1] || urls[0]
    if (!slotImages[2] && (urls[2] || urls[0])) slotImages[2] = urls[2] || urls[0]
  },
  { immediate: true, deep: true }
)

const loadImageElement = (url: string) =>
  new Promise<HTMLImageElement | null>((resolve) => {
    if (!url) {
      resolve(null)
      return
    }
    const img = new Image()
    img.crossOrigin = 'anonymous'
    img.onload = () => resolve(img)
    img.onerror = () => resolve(null)
    img.src = url
  })

const drawCoverImage = async (
  ctx: CanvasRenderingContext2D,
  url: string,
  x: number,
  y: number,
  w: number,
  h: number,
  radius = 16
) => {
  ctx.save()
  ctx.beginPath()
  ctx.roundRect(x, y, w, h, radius)
  ctx.clip()
  const image = await loadImageElement(url)
  if (image) {
    const ratio = Math.max(w / image.width, h / image.height)
    const dw = image.width * ratio
    const dh = image.height * ratio
    ctx.drawImage(image, x + (w - dw) / 2, y + (h - dh) / 2, dw, dh)
  } else {
    ctx.fillStyle = '#f1f5f9'
    ctx.fillRect(x, y, w, h)
    ctx.fillStyle = '#94a3b8'
    ctx.font = '600 22px sans-serif'
    ctx.textAlign = 'center'
    ctx.fillText('待填充商品图（跨域图将由下载时直出）', x + w / 2, y + h / 2)
    ctx.textAlign = 'left'
  }
  ctx.restore()
}

const drawWrappedText = (
  ctx: CanvasRenderingContext2D,
  text: string,
  x: number,
  y: number,
  maxWidth: number,
  lineHeight: number,
  maxLines = 2
) => {
  const chars = Array.from(text || '')
  let line = ''
  let lineIndex = 0
  for (let i = 0; i < chars.length; i++) {
    const candidate = line + chars[i]
    if (ctx.measureText(candidate).width > maxWidth && line) {
      if (lineIndex + 1 >= maxLines) {
        ctx.fillText(`${line.slice(0, Math.max(0, line.length - 1))}…`, x, y + lineIndex * lineHeight)
        return
      }
      ctx.fillText(line, x, y + lineIndex * lineHeight)
      line = chars[i]
      lineIndex++
    } else {
      line = candidate
    }
  }
  if (line) {
    ctx.fillText(line, x, y + lineIndex * lineHeight)
  }
}

const renderPoster = async () => {
  const canvas = canvasRef.value
  const ctx = canvas?.getContext('2d')
  if (!canvas || !ctx) return

  rendering.value = true
  try {
    const palette = labelPalettes[labelStyle.value]
    canvas.width = 600
    canvas.height = 900

    // 背景
    ctx.fillStyle = palette.bg
    ctx.fillRect(0, 0, 600, 900)

    // 顶部海报标题区
    ctx.fillStyle = '#ffffff'
    ctx.beginPath()
    ctx.roundRect(22, 20, 556, 840, 22)
    ctx.fill()

    // 根据版式绘制图片区
    if (layoutCode.value === 'single') {
      await drawCoverImage(ctx, slotImages[0], 40, 38, 520, 490, 16)
    } else if (layoutCode.value === 'three') {
      await drawCoverImage(ctx, slotImages[0], 40, 38, 520, 326, 16)
      await drawCoverImage(ctx, slotImages[1] || slotImages[0], 40, 378, 254, 150, 12)
      await drawCoverImage(ctx, slotImages[2] || slotImages[0], 306, 378, 254, 150, 12)
    } else {
      await drawCoverImage(ctx, slotImages[0], 40, 38, 520, 240, 14)
      await drawCoverImage(ctx, slotImages[1] || slotImages[0], 40, 290, 520, 238, 14)
    }

    // 价格标签带
    const bandY = 544
    if (labelStyle.value === 'circle') {
      ctx.fillStyle = palette.primary
      ctx.beginPath()
      ctx.roundRect(40, bandY, 520, 82, 41)
      ctx.fill()
    } else {
      const grad = ctx.createLinearGradient(40, bandY, 560, bandY + 82)
      grad.addColorStop(0, palette.primary)
      grad.addColorStop(1, palette.accent)
      ctx.fillStyle = grad
      ctx.beginPath()
      ctx.roundRect(40, bandY, 520, 82, 14)
      ctx.fill()
    }

    ctx.fillStyle = '#ffffff'
    ctx.font = '600 18px sans-serif'
    ctx.fillText(posterCopy.priceLabel || '券后到手', 62, bandY + 30)
    ctx.font = '800 38px sans-serif'
    ctx.fillText(posterCopy.priceValue || '¥0.00', 60, bandY + 70)

    // 右侧优惠券徽章
    ctx.fillStyle = 'rgba(255,255,255,0.22)'
    ctx.beginPath()
    ctx.roundRect(336, bandY + 14, 204, 54, 12)
    ctx.fill()
    ctx.fillStyle = '#fef08a'
    ctx.font = '700 22px sans-serif'
    ctx.textAlign = 'center'
    ctx.fillText(posterCopy.couponBadge || '限时立减', 438, bandY + 40)
    ctx.fillStyle = '#ffffff'
    ctx.font = '500 15px sans-serif'
    ctx.fillText(posterCopy.originText || '精选好价', 438, bandY + 62)
    ctx.textAlign = 'left'

    // 主标题 & 副标题
    const textMaxWidth = showQr.value ? 360 : 510
    ctx.fillStyle = '#0f172a'
    ctx.font = '800 26px sans-serif'
    drawWrappedText(ctx, posterCopy.headline || props.goods?.title || '精选爆款推荐', 42, 672, textMaxWidth, 34, 2)

    ctx.fillStyle = '#475569'
    ctx.font = '500 18px sans-serif'
    drawWrappedText(ctx, posterCopy.subline || '品质严选 · 限时好价', 42, 748, textMaxWidth, 26, 2)

    // 底部提示
    ctx.fillStyle = '#94a3b8'
    ctx.font = '500 15px sans-serif'
    ctx.fillText(
      props.linkResult?.tpwd ? `口令：${props.linkResult.tpwd.slice(0, 26)}` : '长按识别右侧二维码立即领券下单',
      42,
      826
    )

    // 推广二维码
    if (showQr.value) {
      const qrTarget =
        props.linkResult?.shortUrl ||
        props.linkResult?.mobileUrl ||
        props.linkResult?.longUrl ||
        props.goods?.itemLink ||
        props.goods?.title ||
        'AgenticCPS'
      const qrUrl = await QRCode.toDataURL(qrTarget, { width: 136, margin: 1 })
      const qrImg = await loadImageElement(qrUrl)
      if (qrImg) {
        ctx.fillStyle = '#ffffff'
        ctx.strokeStyle = '#e2e8f0'
        ctx.lineWidth = 2
        ctx.beginPath()
        ctx.roundRect(422, 646, 138, 166, 12)
        ctx.fill()
        ctx.stroke()
        ctx.drawImage(qrImg, 431, 654, 120, 120)
        ctx.fillStyle = '#475569'
        ctx.font = '600 14px sans-serif'
        ctx.textAlign = 'center'
        ctx.fillText('扫码领券购买', 491, 798)
        ctx.textAlign = 'left'
      }
    }

    posterDataUrl.value = canvas.toDataURL('image/png')
  } catch {
    // fallback if tainted canvas from third-party image without CORS
  } finally {
    rendering.value = false
  }
}

watch(
  [layoutCode, labelStyle, showQr, posterCopy, slotImages, () => props.linkResult?.shortUrl, () => props.linkResult?.tpwd],
  () => {
    renderPoster()
  },
  { deep: true }
)

onMounted(renderPoster)

const triggerUpload = (slotIdx: number) => {
  uploadSlotIndex.value = slotIdx
  fileInputRef.value?.click()
}

const handleSlotFileChange = (event: Event) => {
  const file = (event.target as HTMLInputElement).files?.[0]
  if (!file) return
  const reader = new FileReader()
  reader.onload = () => {
    const dataUrl = String(reader.result || '')
    if (!dataUrl) return
    slotImages[uploadSlotIndex.value] = dataUrl
    emit('add-material', { url: dataUrl, label: `海报图 ${file.name.slice(0, 8)}`, source: 'upload' })
  }
  reader.readAsDataURL(file)
  ;(event.target as HTMLInputElement).value = ''
}

const applyMaterialToMainSlot = (url: string) => {
  slotImages[0] = url
}

const replaceImageUrl = (oldUrl: string, newUrl: string) => {
  let replaced = false
  for (let i = 0; i < slotImages.length; i++) {
    if (slotImages[i] === oldUrl) {
      slotImages[i] = newUrl
      replaced = true
    }
  }
  if (!replaced) {
    slotImages[0] = newUrl
  }
}

const handleRefreshPromoQr = () => {
  emit('request-link', (result) => {
    if (result?.linkStatus === 'SUCCESS') {
      showQr.value = true
      nextTick(renderPoster)
      message.success('已转链并更新海报推广二维码')
    }
  })
}

const handleDownload = async () => {
  if (!posterDataUrl.value) await renderPoster()
  if (!posterDataUrl.value) {
    message.warning('当前图片受跨域限制无法导出，请先使用「AI 优化海报主图」或上传本地图后再导出')
    return
  }
  const link = document.createElement('a')
  link.href = posterDataUrl.value
  link.download = `cps-poster-${props.goods?.goodsId || Date.now()}.png`
  link.click()
  message.success('海报已开始下载')
}

const handleCopyPosterImage = async () => {
  if (!posterDataUrl.value) await renderPoster()
  if (!posterDataUrl.value) return
  try {
    const clipboard = navigator.clipboard as Clipboard & {
      write?: (items: ClipboardItem[]) => Promise<void>
    }
    if (clipboard?.write && window.ClipboardItem) {
      const blob = await (await fetch(posterDataUrl.value)).blob()
      await clipboard.write([new ClipboardItem({ [blob.type]: blob })])
      message.success('海报图片已复制到剪贴板')
      return
    }
  } catch {
    // ignore
  }
  await copy(posterDataUrl.value)
  message.success('已复制海报 DataURL')
}

const handleAiGenerateHeadlines = async () => {
  if (!props.goods) return
  const prompt = [
    '请为以下电商商品生成 1 组高点击率海报主标题和副标题：',
    buildGoodsSummaryText(props.goods),
    '严格按如下两行格式输出（不要多余解释）：',
    '主标题：不超过16字，直击痛点或核心卖点，吸睛有冲击力',
    '副标题：不超过24字，补充使用场景或价格利益点'
  ].join('\n')

  try {
    const result = await aiWriter.run({
      type: AiWriteTypeEnum.GENERAL,
      prompt
    })
    if (result) {
      const mainMatch = result.match(/主标题[：:]\s*(.+)/)
      const subMatch = result.match(/副标题[：:]\s*(.+)/)
      if (mainMatch?.[1]) posterCopy.headline = mainMatch[1].trim()
      if (subMatch?.[1]) posterCopy.subline = subMatch[1].trim()
      if (!mainMatch && !subMatch) {
        const lines = result
          .split('\n')
          .map((l) => l.trim())
          .filter(Boolean)
        if (lines[0]) posterCopy.headline = lines[0].slice(0, 22)
        if (lines[1]) posterCopy.subline = lines[1].slice(0, 32)
      }
      message.success('AI 海报主/副标题已填充')
    }
  } catch {
    // already notified
  }
}

const handleJumpToAiImagePoster = () => {
  const prompt = [
    `电商高转化营销推广海报背景与主体融合设计：完整保留参考图商品「${props.goods?.title || '核心商品'}」的外观、材质与结构一致性。`,
    `海报氛围围绕卖点「${posterCopy.subline || props.goods?.sellingPoint || '爆款好价'}」，采用高级商业广告布光、立体几何展台、高质感构图，顶部与底部留出干净文字排版空间，不直接生成乱码文字。`
  ].join('\n')
  const draftKey = saveAiHandoffDraft({
    target: 'image',
    scene: 'cps_poster',
    prompt,
    negativePrompt: '乱码文字, 水印, 商品变形, 杂乱背景, 低清晰度',
    referenceImageUrls: slotImages[0] ? [slotImages[0]] : [],
    presetCode: 'promo_background',
    presetLabel: '定制营销海报',
    goodsTitle: props.goods?.title
  })
  router.push({
    path: '/ai/image',
    query: { draftKey, scene: 'cps_poster' }
  })
}

const handleJumpToAiChat = () => {
  const prompt = [
    '请作为资深电商海报策划，为以下商品提供 5 组吸睛海报主标题、副标题及利益角标建议：',
    '',
    buildGoodsSummaryText(props.goods),
    '',
    `当前海报主标题：${posterCopy.headline}`,
    `当前海报副标题：${posterCopy.subline}`
  ].join('\n')
  emit('jump-chat', {
    scene: 'cps_poster',
    sceneLabel: '海报文案策划精调',
    prompt
  })
}

const formatAdzoneLabel = (item: CpsAdzoneVO) =>
  `${item.adzoneName || item.adzoneId}${item.isDefault === 1 ? ' · 默认' : ''}`

defineExpose({ replaceImageUrl })
</script>

<style scoped>
.poster-workbench {
  display: grid;
  grid-template-columns: minmax(300px, 370px) minmax(0, 1fr);
  gap: 20px;
  align-items: start;
}

.preview-column,
.editor-column {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-width: 0;
}

.pane-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.pane-title {
  color: #1f2a44;
  font-size: 14px;
  font-weight: 700;
}

.poster-stage {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 12px;
  background: #f1f5f9;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
}

.poster-image {
  width: 100%;
  max-width: 340px;
  border-radius: 10px;
  box-shadow: 0 12px 24px rgb(15 23 42 / 12%);
}

.poster-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 480px;
  color: #64748b;
  font-size: 13px;
}

.preview-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.ai-linkage-card {
  padding: 14px;
  background: linear-gradient(135deg, #fff7ed 0%, #eff6ff 100%);
  border: 1px solid #fed7aa;
  border-radius: 10px;
}

.linkage-title {
  color: #9a3412;
  font-size: 14px;
  font-weight: 700;
}

.linkage-desc {
  margin-top: 3px;
  color: #475569;
  font-size: 12px;
}

.linkage-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
}

.editor-card {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 16px;
  background: #f8fafc;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 10px;
}

.editor-label {
  margin-bottom: 8px;
  color: #1f2a44;
  font-size: 13px;
  font-weight: 700;
}

.layout-picker {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.layout-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 10px 8px;
  cursor: pointer;
  background: #fff;
  border: 1px solid var(--el-border-color);
  border-radius: 8px;
}

.layout-btn.active {
  background: #eff6ff;
  border-color: var(--el-color-primary);
}

.layout-btn b {
  color: #1f2a44;
  font-size: 12.5px;
}

.layout-btn small {
  color: #64748b;
  font-size: 11px;
}

.layout-icon {
  display: grid;
  gap: 3px;
  width: 40px;
  height: 44px;
  padding: 4px;
  background: #e2e8f0;
  border-radius: 4px;
}

.layout-icon i {
  display: block;
  background: #94a3b8;
  border-radius: 2px;
}

.layout-btn.active .layout-icon i {
  background: var(--el-color-primary);
}

.layout-icon.three {
  grid-template-columns: repeat(2, 1fr);
  grid-template-rows: 1.5fr 1fr;
}

.layout-icon.three i:first-child {
  grid-column: span 2;
}

.layout-icon.stack {
  grid-template-rows: repeat(2, 1fr);
}

.text-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.slot-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.slot-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.slot-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.slot-thumb {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 82px;
  height: 82px;
  overflow: hidden;
  cursor: pointer;
  background: #fff;
  border: 1px dashed #cbd5e1;
  border-radius: 8px;
}

.slot-placeholder {
  color: #94a3b8;
  font-size: 11px;
}

.slot-ops {
  display: flex;
  gap: 6px;
}

.material-quick-strip {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed #cbd5e1;
}

.quick-label {
  color: #64748b;
  font-size: 12px;
}

.quick-thumb {
  width: 40px;
  height: 40px;
  padding: 0;
  overflow: hidden;
  cursor: pointer;
  border: 2px solid transparent;
  border-radius: 6px;
}

.quick-thumb.active {
  border-color: var(--el-color-primary);
}

.sticky-qr-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  padding-top: 10px;
  border-top: 1px solid #e2e8f0;
}

@media (max-width: 1040px) {
  .poster-workbench {
    grid-template-columns: 1fr;
  }

  .text-grid {
    grid-template-columns: 1fr;
  }
}
</style>
