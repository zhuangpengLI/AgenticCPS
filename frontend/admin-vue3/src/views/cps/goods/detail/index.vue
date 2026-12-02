<template>
  <ContentWrap class="detail-shell">
    <div class="detail-toolbar">
      <el-button @click="goBack">
        <Icon icon="ep:arrow-left" class="mr-5px" /> {{ isFromSelectionTheme ? '返回选品库' : '返回广场' }}
      </el-button>
      <div class="toolbar-actions">
        <el-button :disabled="!goods?.itemLink" @click="openOriginalLink(goods?.itemLink)">
          <Icon icon="ep:link" class="mr-5px" /> 原始链接
        </el-button>
        <el-button type="primary" :disabled="!goods" @click="openLinkDialog">
          <Icon icon="ep:connection" class="mr-5px" /> 推广赚{{ formatMoney(goods?.commissionAmount) }}
        </el-button>
      </div>
    </div>

    <el-empty v-if="!loading && !goods" description="未找到商品详情" />

    <div v-else v-loading="loading" class="detail-layout">
      <section class="overview-panel">
        <div class="media-column">
          <el-image v-if="goods?.mainPic" class="main-image" :src="goods.mainPic" fit="cover" />
          <div v-else class="main-image image-placeholder">{{ platformLabel(goods?.platformCode) }}</div>

          <div class="shop-strip">
            <span>{{ goods?.shopName || goods?.brandName || '未知店铺' }}</span>
            <el-tag size="small" effect="plain">{{ platformLabel(goods?.platformCode) }}</el-tag>
          </div>
        </div>

        <div class="info-column">
          <div class="title-row">
            <el-tag type="warning" effect="dark">{{ vendorLabel(effectiveVendorCode) }}</el-tag>
            <h1>{{ goods?.title || '商品详情' }}</h1>
          </div>

          <div v-if="goods?.sellingPoint" class="selling-point">{{ goods.sellingPoint }}</div>

          <div class="tag-row">
            <el-tag v-if="goods?.activityTag" type="success" effect="plain">{{ goods.activityTag }}</el-tag>
            <el-tag v-if="goods?.rankTag" type="danger" effect="plain">{{ goods.rankTag }}</el-tag>
            <el-tag v-if="goods?.categoryName" effect="plain">{{ goods.categoryName }}</el-tag>
            <el-tag v-if="goods?.source" effect="plain">{{ goods.source }}</el-tag>
          </div>

          <div class="price-matrix">
            <div>
              <span>券后价</span>
              <b class="danger">{{ formatMoney(goods?.actualPrice) }}</b>
            </div>
            <div>
              <span>单价</span>
              <b>{{ formatMoney(goods?.originalPrice) }}</b>
            </div>
            <div>
              <span>佣金率</span>
              <b class="danger">{{ formatPercent(goods?.commissionRate) }}</b>
            </div>
            <div>
              <span>预估佣金</span>
              <b class="warning">{{ formatMoney(goods?.commissionAmount) }}</b>
            </div>
            <div>
              <span>优惠券</span>
              <b class="coupon">{{ formatMoney(goods?.couponPrice) }}</b>
            </div>
            <div>
              <span>月销量</span>
              <b>{{ formatCount(goods?.monthSales) }}</b>
            </div>
          </div>

          <div class="coupon-line">
            <Icon icon="ep:ticket" />
            <span>{{ couponText }}</span>
          </div>

          <div class="trend-panel">
            <div class="section-title">热卖趋势</div>
            <div class="trend-grid">
              <div v-for="item in trendItems" :key="item.label" class="trend-item">
                <span>{{ item.label }}</span>
                <b>{{ item.value }}</b>
                <div class="trend-bar"><i :style="{ width: item.percent }"></i></div>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- 价格走势与外部历史参考面板 -->
      <GoodsHistoryTrendPanel
        :platform-code="goods?.platformCode || routePlatformCode"
        :goods-id="goods?.goodsId || routeGoodsId"
        :price-trend="priceTrend"
        :price-track-switch="priceTrackSwitch"
        :price-track-loading="priceTrackLoading"
        :price-pulling="pricePulling"
        @toggle-track="handleTogglePriceTrack"
        @pull-price="handleManualPullPrice"
      />

      <GoodsPromoWorkbench
        ref="promoWorkbenchRef"
        :goods="goods"
        :material-images="materialImages"
        :external-promotions="externalPromotions"
        :adzone-options="adzoneOptions"
        :adzone-loading="adzoneLoading"
        v-model:selected-adzone-id="selectedAdzoneId"
        :link-result="linkResult"
        :link-loading="linkLoading"
        @request-link="handleWorkbenchRequestLink"
        @open-link-dialog="openLinkDialog"
        @add-material="handleAddMaterialImage"
      />

      <section class="content-grid">
        <div class="material-panel">
          <div class="material-panel-head">
            <div class="section-title">图片素材（支持 AI 详情优化）</div>
            <el-button
              v-if="goods?.mainPic"
              size="small"
              type="primary"
              plain
              @click="openMaterialAiOptimize(goods.mainPic, '商品主图')"
            >
              <Icon icon="ep:magic-stick" class="mr-4px" /> AI 优化主图
            </el-button>
          </div>
          <div class="material-grid">
            <div v-for="item in materialImages" :key="item.id" class="material-card">
              <div class="material-thumb-wrap" @click="previewImage(item.url)">
                <el-image v-if="item.url" :src="item.url" fit="cover" class="material-thumb-img" />
                <span class="material-source-badge" :class="item.source">
                  {{ item.source === 'ai' ? 'AI 优化' : item.source === 'upload' ? '本地上传' : '商品原图' }}
                </span>
              </div>
              <div class="material-card-body">
                <div class="material-label" :title="item.label">{{ item.label }}</div>
                <div class="material-card-actions">
                  <el-button
                    link
                    type="primary"
                    size="small"
                    @click="openMaterialAiOptimize(item.url, item.label)"
                  >
                    AI 优化此图
                  </el-button>
                  <el-button
                    link
                    type="warning"
                    size="small"
                    @click="jumpMaterialToAiImage(item.url, item.label)"
                  >
                    工作台精修
                  </el-button>
                  <el-button
                    v-if="item.source !== 'goods'"
                    link
                    type="danger"
                    size="small"
                    @click="removeMaterialImage(item.id)"
                  >
                    移除
                  </el-button>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="similar-panel">
          <div class="section-title">相似推荐</div>
          <el-empty v-if="!similarLoading && similarGoods.length === 0" description="暂无相似商品" />
          <div v-else v-loading="similarLoading" class="similar-list">
            <button
              v-for="item in similarGoods"
              :key="`${item.platformCode}:${item.goodsId}`"
              type="button"
              class="similar-item"
              @click="switchGoods(item)"
            >
              <el-image v-if="item.mainPic" :src="item.mainPic" fit="cover" />
              <div>
                <b>{{ item.title }}</b>
                <span>{{ formatMoney(item.actualPrice) }} · 佣金 {{ formatPercent(item.commissionRate) }}</span>
              </div>
            </button>
          </div>
        </div>
      </section>
    </div>
  </ContentWrap>

  <el-dialog v-model="linkVisible" title="生成推广内容" width="720px">
    <DefaultAttributionMemberBanner compact />
    <el-form ref="linkFormRef" :model="linkForm" label-width="100px">
      <el-form-item label="商品">
        <div class="min-w-0">
          <div class="font-600">{{ goods?.title || '-' }}</div>
          <div class="mt-4px text-12px text-gray-500">
            {{ platformLabel(goods?.platformCode) }} · {{ goods?.goodsId }} · {{ vendorLabel(linkForm.vendorCode) }}
          </div>
        </div>
      </el-form-item>
      <el-form-item label="推广位">
        <el-select
          v-model="linkForm.adzoneId"
          placeholder="默认推广位"
          clearable
          filterable
          class="w-full"
          :loading="adzoneLoading"
        >
          <el-option
            v-for="item in adzoneOptions"
            :key="item.adzoneId"
            :label="formatAdzoneLabel(item)"
            :value="item.adzoneId"
          />
        </el-select>
      </el-form-item>
    </el-form>

    <el-alert
      v-if="linkResult"
      class="mb-12px"
      :type="linkResult.linkStatus === 'SUCCESS' ? 'success' : 'warning'"
      :title="
        linkResult.attributedMemberId
          ? `${linkResult.linkMessage || '已生成'}（归因会员：${linkResult.attributedMemberNickname || `ID:${linkResult.attributedMemberId}`}）`
          : linkResult.linkMessage || '已生成'
      "
      show-icon
      :closable="false"
    />
    <div v-if="linkResult?.linkStatus === 'SUCCESS'" class="link-result-list">
      <div v-for="row in linkRows" :key="row.label" class="link-result-row">
        <span>{{ row.label }}</span>
        <el-input :model-value="row.value" readonly>
          <template #append>
            <el-button :disabled="!row.value" @click="handleCopy(row.value)">复制</el-button>
          </template>
        </el-input>
      </div>
    </div>

    <template #footer>
      <el-button @click="linkVisible = false">关闭</el-button>
      <el-button type="primary" :loading="linkLoading" @click="handleGenerateLink">生成</el-button>
    </template>
  </el-dialog>

  <el-image-viewer
    v-if="previewVisible && previewUrl"
    :url-list="[previewUrl]"
    @close="previewVisible = false"
  />
</template>

<script setup lang="ts">
import { useClipboard } from '@vueuse/core'
import type { FormInstance } from 'element-plus'
import { CpsAdzoneApi, type CpsAdzoneVO } from '@/api/cps/adzone'
import DefaultAttributionMemberBanner from '@/views/cps/components/DefaultAttributionMemberBanner.vue'
import { VENDOR_CODE_OPTIONS } from '@/api/cps/apiVendor'
import {
  CpsGoodsSquareApi,
  type CpsGoodsExternalHistoryPromotionVO,
  type CpsGoodsSquareGoodsVO,
  type CpsGoodsSquareLinkReqVO,
  type CpsGoodsSquareLinkRespVO
} from '@/api/cps/goodsSquare'
import { CpsPlatformApi, type CpsPlatformVO } from '@/api/cps/platform'
import { CpsSelectionThemeApi, type CpsGoodsPriceTrendVO } from '@/api/cps/selectionTheme'
import { saveAiHandoffDraft } from '@/utils/aiHandoffDraft'
import GoodsHistoryTrendPanel from './components/GoodsHistoryTrendPanel.vue'
import GoodsPromoWorkbench from './components/GoodsPromoWorkbench.vue'
import {
  IMAGE_OPTIMIZE_PRESETS,
  loadGoodsAiMaterialImages,
  saveGoodsAiMaterialImages,
  type PromoMaterialImage
} from './components/promoTemplates'

defineOptions({ name: 'CpsGoodsSquareDetail' })

const message = useMessage()
const route = useRoute()
const router = useRouter()
const { copy } = useClipboard()
const goodsSquareDetailCacheKey = 'cps:goods-square:detail'

const loading = ref(false)
const similarLoading = ref(false)
const adzoneLoading = ref(false)
const linkVisible = ref(false)
const linkLoading = ref(false)
const previewVisible = ref(false)
const previewUrl = ref('')
const promoWorkbenchRef = ref<InstanceType<typeof GoodsPromoWorkbench>>()
const goods = ref<CpsGoodsSquareGoodsVO>()
const similarGoods = ref<CpsGoodsSquareGoodsVO[]>([])
const platformOptions = ref<CpsPlatformVO[]>([])
const adzoneOptions = ref<CpsAdzoneVO[]>([])
const selectedAdzoneId = ref<string>()
const externalPromotions = ref<CpsGoodsExternalHistoryPromotionVO[]>([])
const customMaterialImages = ref<PromoMaterialImage[]>([])
const linkResult = ref<CpsGoodsSquareLinkRespVO>()
const priceTrend = ref<CpsGoodsPriceTrendVO | null>(null)
const priceTrackSwitch = ref(0)
const priceTrackLoading = ref(false)
const pricePulling = ref(false)
const routeSelectionItemId = computed(() => {
  const raw = routeText(route.query.selectionItemId)
  return raw ? Number(raw) : undefined
})
const isFromSelectionTheme = computed(() =>
  Boolean(routeSelectionItemId.value || routeText(route.query.themeId))
)

const loadPriceTrend = async () => {
  const goodsId = routeGoodsId.value || goods.value?.goodsId
  if (!goodsId) return
  try {
    const data = await CpsSelectionThemeApi.getPriceTrend({
      selectionItemId: routeSelectionItemId.value || priceTrend.value?.selectionItemId,
      platformCode: goods.value?.platformCode || routePlatformCode.value,
      goodsId
    })
    priceTrend.value = data
    priceTrackSwitch.value = data?.trackStatus || 0
  } catch {
    // ignore
  }
}

const handleTogglePriceTrack = async (val?: unknown) => {
  const targetStatus = typeof val === 'number' ? val : priceTrackSwitch.value
  priceTrackLoading.value = true
  try {
    await CpsSelectionThemeApi.updateItemPriceTrackStatus({
      id: routeSelectionItemId.value || priceTrend.value?.selectionItemId,
      platformCode: goods.value?.platformCode || routePlatformCode.value,
      goodsId: goods.value?.goodsId || routeGoodsId.value,
      vendorCode: effectiveVendorCode.value,
      title: goods.value?.title,
      mainPic: goods.value?.mainPic,
      actualPrice: goods.value?.actualPrice,
      originalPrice: goods.value?.originalPrice,
      couponPrice: goods.value?.couponPrice,
      priceTrackStatus: targetStatus
    })
    priceTrackSwitch.value = targetStatus
    message.success(targetStatus === 1 ? '已开启价格趋势跟踪' : '已关闭价格趋势跟踪')
    await loadPriceTrend()
  } catch {
    priceTrackSwitch.value = targetStatus === 1 ? 0 : 1
  } finally {
    priceTrackLoading.value = false
  }
}

const handleManualPullPrice = async () => {
  const itemId = routeSelectionItemId.value || priceTrend.value?.selectionItemId
  if (!itemId) {
    message.warning('请先开启价格跟踪')
    return
  }
  pricePulling.value = true
  try {
    await CpsSelectionThemeApi.pullItemPrice(itemId)
    message.success('已抓取最新价格并记录快照')
    await loadPriceTrend()
    if (priceTrend.value?.currentPrice !== undefined && goods.value) {
      goods.value.actualPrice = priceTrend.value.currentPrice
    }
  } finally {
    pricePulling.value = false
  }
}

const linkFormRef = ref<FormInstance>()
const linkForm = reactive<CpsGoodsSquareLinkReqVO>({
  platformCode: '',
  goodsId: '',
  goodsSign: undefined,
  adzoneId: undefined,
  vendorCode: undefined,
  title: '',
  originalContent: ''
})

const routeText = (value: unknown) => {
  if (Array.isArray(value)) {
    return value[0] as string | undefined
  }
  return value as string | undefined
}

const routeGoodsId = computed(() => routeText(route.query.goodsId))
const routePlatformCode = computed(() => routeText(route.query.platformCode) || 'taobao')
const routeVendorCode = computed(() => routeText(route.query.vendorCode))
const routeGoodsSign = computed(() => routeText(route.query.goodsSign))
const effectiveVendorCode = computed(() => goods.value?.vendorCode || routeVendorCode.value)
const couponText = computed(() => {
  if (!goods.value?.couponPrice) return '当前商品暂无可展示优惠券'
  const time = goods.value.couponEndTime ? `，有效期至 ${goods.value.couponEndTime}` : ''
  return `优惠券 ${formatMoney(goods.value.couponPrice)}${time}`
})
const trendItems = computed(() => {
  const sales = Number(goods.value?.monthSales || 0)
  const commission = Number(goods.value?.commissionRate || 0)
  const coupon = Number(goods.value?.couponPrice || 0)
  return [
    { label: '热销量级', value: formatCount(sales), percent: `${Math.min(100, Math.max(8, sales / 1000))}%` },
    { label: '佣金吸引力', value: formatPercent(commission), percent: `${Math.min(100, Math.max(8, commission * 4))}%` },
    { label: '券额力度', value: formatMoney(coupon), percent: `${Math.min(100, Math.max(8, coupon * 4))}%` }
  ]
})
const materialImages = computed<PromoMaterialImage[]>(() => {
  const base: PromoMaterialImage[] = []
  if (goods.value?.mainPic) {
    base.push({
      id: `goods_main_${goods.value.goodsId}`,
      label: '商品主图',
      url: goods.value.mainPic,
      source: 'goods'
    })
  }
  const seen = new Set(base.map((item) => item.url))
  const extras = customMaterialImages.value.filter((item) => {
    if (!item.url || seen.has(item.url)) return false
    seen.add(item.url)
    return true
  })
  return [...base, ...extras]
})
const linkRows = computed(() => [
  { label: '短链', value: linkResult.value?.shortUrl || '' },
  { label: '长链', value: linkResult.value?.longUrl || '' },
  { label: '口令', value: linkResult.value?.tpwd || '' },
  { label: '移动端链接', value: linkResult.value?.mobileUrl || '' },
  { label: '推广文案', value: linkResult.value?.promotionContent || '' }
])

const DETAIL_CACHE_TTL_MS = 5 * 60 * 1000
let detailLoadSeq = 0

const loadGoodsFromCache = () => {
  const raw = sessionStorage.getItem(goodsSquareDetailCacheKey)
  if (!raw) return false
  try {
    const cached = JSON.parse(raw) as CpsGoodsSquareGoodsVO & { _cachedAt?: number }
    const sameGoods = cached.goodsId && cached.goodsId === routeGoodsId.value
    const samePlatform = !routePlatformCode.value || cached.platformCode === routePlatformCode.value
    const sameVendor = !routeVendorCode.value || cached.vendorCode === routeVendorCode.value
    const sameSign = !routeGoodsSign.value || !cached.goodsSign || cached.goodsSign === routeGoodsSign.value
    const isFresh = typeof cached._cachedAt === 'number' && Date.now() - cached._cachedAt <= DETAIL_CACHE_TTL_MS
    if (sameGoods && samePlatform && sameVendor && sameSign && isFresh) {
      goods.value = cached
      return true
    }
  } catch {
    sessionStorage.removeItem(goodsSquareDetailCacheKey)
  }
  return false
}

const loadGoods = async (seq: number) => {
  if (loadGoodsFromCache()) return
  if (!routeGoodsId.value) return
  loading.value = true
  try {
    const data = await CpsGoodsSquareApi.searchGoods({
      keyword: routeGoodsId.value,
      searchField: 'goods_id',
      platformCode: routePlatformCode.value,
      vendorCode: routeVendorCode.value,
      pageNo: 1,
      pageSize: 5,
      goodsSign: routeGoodsSign.value
    })
    if (seq !== detailLoadSeq) return
    const items = data.list || []
    goods.value =
      items.find(
        (item) =>
          item.goodsId === routeGoodsId.value &&
          (!routePlatformCode.value || item.platformCode === routePlatformCode.value)
      ) || items[0]
  } finally {
    if (seq === detailLoadSeq) {
      loading.value = false
    }
  }
}

const loadSimilarGoods = async (seq?: number) => {
  if (!goods.value) return
  similarLoading.value = true
  try {
    const keyword = goods.value.categoryName || goods.value.title?.slice(0, 12) || '今日精选'
    const data = await CpsGoodsSquareApi.searchGoods({
      keyword,
      platformCode: goods.value.platformCode,
      vendorCode: effectiveVendorCode.value,
      pageNo: 1,
      pageSize: 6,
      sortType: 0
    })
    if (seq !== undefined && seq !== detailLoadSeq) return
    similarGoods.value = (data.list || []).filter((item) => item.goodsId !== goods.value?.goodsId).slice(0, 5)
  } finally {
    if (seq === undefined || seq === detailLoadSeq) {
      similarLoading.value = false
    }
  }
}

const switchGoods = async (item: CpsGoodsSquareGoodsVO) => {
  const nextVendor = item.vendorCode || effectiveVendorCode.value
  sessionStorage.setItem(
    goodsSquareDetailCacheKey,
    JSON.stringify({ ...item, vendorCode: nextVendor, _cachedAt: Date.now() })
  )
  goods.value = item
  linkResult.value = undefined
  await router.replace({
    name: 'CpsGoodsSquareDetail',
    query: {
      platformCode: item.platformCode,
      vendorCode: nextVendor,
      goodsId: item.goodsId,
      goodsSign: item.goodsSign
    }
  })
}

const openLinkDialog = async () => {
  if (!goods.value) return
  Object.assign(linkForm, {
    platformCode: goods.value.platformCode,
    goodsId: goods.value.goodsId,
    goodsSign: goods.value.goodsSign,
    adzoneId: selectedAdzoneId.value,
    vendorCode: effectiveVendorCode.value,
    title: goods.value.title,
    originalContent: goods.value.itemLink || goods.value.goodsId
  })
  linkVisible.value = true
  if (adzoneOptions.value.length === 0) {
    await loadAdzoneOptions(goods.value.platformCode)
  }
  nextTick(() => linkFormRef.value?.clearValidate())
}

const handleGenerateLink = async () => {
  await linkFormRef.value?.validate()
  linkLoading.value = true
  try {
    selectedAdzoneId.value = linkForm.adzoneId
    linkResult.value = await CpsGoodsSquareApi.generateLink(linkForm)
    if (linkResult.value.linkStatus === 'SUCCESS') {
      message.success('转链成功')
    } else {
      message.warning(linkResult.value.linkMessage || '转链失败')
    }
  } finally {
    linkLoading.value = false
  }
}

const handleWorkbenchRequestLink = async (callback?: (result?: CpsGoodsSquareLinkRespVO) => void) => {
  if (!goods.value) return
  linkLoading.value = true
  try {
    const req: CpsGoodsSquareLinkReqVO = {
      platformCode: goods.value.platformCode,
      goodsId: goods.value.goodsId,
      goodsSign: goods.value.goodsSign,
      adzoneId: selectedAdzoneId.value,
      vendorCode: effectiveVendorCode.value,
      title: goods.value.title,
      originalContent: goods.value.itemLink || goods.value.goodsId
    }
    linkResult.value = await CpsGoodsSquareApi.generateLink(req)
    callback?.(linkResult.value)
  } catch {
    callback?.(linkResult.value)
  } finally {
    linkLoading.value = false
  }
}

const loadPlatformOptions = async () => {
  try {
    platformOptions.value = await CpsPlatformApi.getEnabledPlatformList()
  } catch {
    platformOptions.value = []
  }
}

const loadAdzoneOptions = async (platformCode: string) => {
  if (!platformCode) return
  adzoneLoading.value = true
  try {
    adzoneOptions.value = await CpsAdzoneApi.getAdzoneListByPlatform(platformCode)
    if (!selectedAdzoneId.value) {
      const def = adzoneOptions.value.find((item) => item.isDefault === 1) || adzoneOptions.value[0]
      selectedAdzoneId.value = def?.adzoneId
    }
  } catch {
    adzoneOptions.value = []
  } finally {
    adzoneLoading.value = false
  }
}

const loadExternalPromotions = async (seq: number) => {
  const platform = goods.value?.platformCode || routePlatformCode.value
  const goodsId = goods.value?.goodsId || routeGoodsId.value
  if (!goodsId || !platform || !['taobao', 'tmall'].includes(platform.toLowerCase())) {
    externalPromotions.value = []
    return
  }
  try {
    const resp = await CpsGoodsSquareApi.getExternalHistory({
      platformCode: platform,
      goodsId
    })
    if (seq !== detailLoadSeq) return
    externalPromotions.value = resp?.promotionList || []
  } catch {
    if (seq === detailLoadSeq) {
      externalPromotions.value = []
    }
  }
}

const handleAddMaterialImage = (payload: {
  url: string
  label: string
  source: 'ai' | 'upload'
  presetLabel?: string
}) => {
  if (!payload.url) return
  if (customMaterialImages.value.some((item) => item.url === payload.url)) return
  const next: PromoMaterialImage = {
    id: `${payload.source}_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
    label: payload.label,
    url: payload.url,
    source: payload.source,
    presetLabel: payload.presetLabel,
    createdAt: Date.now()
  }
  customMaterialImages.value = [next, ...customMaterialImages.value]
  saveGoodsAiMaterialImages(
    goods.value?.platformCode || routePlatformCode.value,
    goods.value?.goodsId || routeGoodsId.value,
    customMaterialImages.value
  )
}

const removeMaterialImage = (id: string) => {
  customMaterialImages.value = customMaterialImages.value.filter((item) => item.id !== id)
  saveGoodsAiMaterialImages(
    goods.value?.platformCode || routePlatformCode.value,
    goods.value?.goodsId || routeGoodsId.value,
    customMaterialImages.value
  )
}

const openMaterialAiOptimize = (url: string, label: string) => {
  promoWorkbenchRef.value?.openImageOptimizeDialog({ url, label })
}

const jumpMaterialToAiImage = (url: string, label: string) => {
  const defaultPreset = IMAGE_OPTIMIZE_PRESETS[0]
  const draftKey = saveAiHandoffDraft({
    target: 'image',
    scene: 'cps_image_optimize',
    prompt: defaultPreset.buildPrompt(goods.value),
    negativePrompt: defaultPreset.negativePrompt,
    referenceImageUrls: url ? [url] : [],
    presetCode: defaultPreset.code,
    presetLabel: `${label} · ${defaultPreset.label}`,
    goodsTitle: goods.value?.title
  })
  router.push({
    path: '/ai/image',
    query: { draftKey, scene: 'cps_image_optimize' }
  })
}

const handleCopy = async (text?: string) => {
  if (!text) return
  await copy(text)
  message.success('复制成功')
}

const previewImage = (url?: string) => {
  if (!url) return
  previewUrl.value = url
  previewVisible.value = true
}

const openOriginalLink = (url?: string) => {
  if (url) window.open(url, '_blank')
}

const goBack = () => {
  if (isFromSelectionTheme.value) {
    router.push({ name: 'CpsSelectionTheme' })
    return
  }
  router.push({ name: 'CpsGoodsSquare' })
}

const platformLabel = (platformCode?: string) => {
  const option = platformOptions.value.find((item) => item.platformCode === platformCode)
  if (option?.platformName) return option.platformName
  const map: Record<string, string> = {
    taobao: '淘宝',
    jd: '京东',
    pdd: '拼多多',
    douyin: '抖音',
    vip: '唯品会',
    meituan: '美团'
  }
  return platformCode ? map[platformCode] || platformCode : '-'
}

const vendorLabel = (vendorCode?: string) => {
  if (!vendorCode) return '默认'
  return VENDOR_CODE_OPTIONS.find((item) => item.value === vendorCode)?.label || vendorCode
}

const formatAdzoneLabel = (item: CpsAdzoneVO) => {
  return `${item.adzoneName || item.adzoneId}${item.isDefault === 1 ? ' · 默认' : ''}`
}


const formatMoney = (value?: number) => {
  if (value === undefined || value === null) return '-'
  return `¥${Number(value).toFixed(2)}`
}

const formatPercent = (value?: number) => {
  if (value === undefined || value === null) return '-'
  return `${Number(value).toFixed(2)}%`
}

const formatCount = (value?: number) => {
  if (!value) return '0'
  return value >= 10000 ? `${(value / 10000).toFixed(1)}万` : `${value}`
}

const routeIdentityKey = computed(() =>
  [routePlatformCode.value || '', routeVendorCode.value || '', routeGoodsId.value || '', routeGoodsSign.value || ''].join('|')
)

const reloadDetailPage = async () => {
  const seq = ++detailLoadSeq
  linkResult.value = undefined
  linkVisible.value = false
  selectedAdzoneId.value = undefined
  externalPromotions.value = []
  similarGoods.value = []
  await loadGoods(seq)
  if (seq !== detailLoadSeq) return
  customMaterialImages.value = loadGoodsAiMaterialImages(
    goods.value?.platformCode || routePlatformCode.value,
    goods.value?.goodsId || routeGoodsId.value
  )
  await Promise.allSettled([
    loadSimilarGoods(seq),
    loadPriceTrend(),
    loadAdzoneOptions(goods.value?.platformCode || routePlatformCode.value),
    loadExternalPromotions(seq)
  ])
}

watch(routeIdentityKey, (nextKey, prevKey) => {
  if (prevKey !== undefined && nextKey !== prevKey) {
    reloadDetailPage()
  }
})

onMounted(async () => {
  await loadPlatformOptions()
  await reloadDetailPage()
})
</script>

<style scoped>
.detail-shell {
  padding: 22px 26px 30px;
  background: linear-gradient(135deg, #effaff 0%, #f3f7ff 52%, #eef3ff 100%);
}

.detail-toolbar,
.detail-layout {
  max-width: 1480px;
  margin-right: auto;
  margin-left: auto;
}

.detail-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.toolbar-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 8px;
}

.detail-layout {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.overview-panel,
.promotion-panel,
.material-panel,
.similar-panel {
  background: rgb(255 255 255 / 92%);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
}

.overview-panel {
  display: grid;
  grid-template-columns: minmax(320px, 420px) minmax(0, 1fr);
  gap: 22px;
  padding: 18px;
}

.main-image {
  width: 100%;
  aspect-ratio: 1 / 1;
  overflow: hidden;
  background: #f5f7fa;
  border-radius: 8px;
}

.image-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--el-text-color-secondary);
  font-size: 22px;
  font-weight: 700;
}

.shop-strip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 10px;
  padding: 10px 12px;
  background: var(--el-fill-color-lighter);
  border-radius: 6px;
  color: var(--el-text-color-regular);
  font-size: 13px;
}

.info-column {
  min-width: 0;
}

.title-row {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.title-row h1 {
  margin: 0;
  color: #1f2a44;
  font-size: 22px;
  font-weight: 800;
  line-height: 31px;
}

.selling-point {
  margin-top: 10px;
  color: #64748b;
  line-height: 22px;
}

.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.price-matrix {
  display: grid;
  grid-template-columns: repeat(3, minmax(120px, 1fr));
  gap: 12px;
  margin-top: 18px;
}

.price-matrix div {
  min-width: 0;
  padding: 12px 14px;
  background: #f7f9fc;
  border-radius: 8px;
}

.price-matrix span {
  display: block;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.price-matrix b {
  display: block;
  margin-top: 4px;
  color: #1f2a44;
  font-size: 22px;
  line-height: 28px;
}

.price-matrix .danger {
  color: #ff4d39;
}

.price-matrix .warning,
.price-matrix .coupon {
  color: #ff8a00;
}

.coupon-line {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 14px;
  color: #667085;
}

.trend-panel {
  margin-top: 18px;
  padding: 14px;
  background: #f7f9ff;
  border-radius: 8px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #1f2a44;
  font-size: 16px;
  font-weight: 800;
}

.section-title::before {
  width: 4px;
  height: 18px;
  background: #1d6dff;
  border-radius: 4px;
  content: '';
}

.trend-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-top: 12px;
}

.trend-item {
  min-width: 0;
}

.trend-item span {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.trend-item b {
  display: block;
  margin-top: 3px;
  color: #1f2a44;
  font-size: 17px;
}

.trend-bar {
  height: 6px;
  margin-top: 7px;
  overflow: hidden;
  background: #e7ecf5;
  border-radius: 999px;
}

.trend-bar i {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #1d6dff 0%, #ff8a00 100%);
  border-radius: inherit;
}

.promotion-panel {
  padding: 16px 18px;
}

.template-box {
  min-height: 96px;
  padding: 14px;
  background: #f8fafc;
  border: 1px solid #edf2f7;
  border-radius: 8px;
  color: #334155;
  line-height: 24px;
  white-space: pre-wrap;
}

.template-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 12px;
}

.content-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(320px, 0.8fr);
  gap: 16px;
}

.material-panel,
.similar-panel {
  padding: 16px 18px;
}

.material-panel-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.material-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(168px, 1fr));
  gap: 12px;
  margin-top: 14px;
}

.similar-item,
.detail-entry {
  cursor: pointer;
}

.material-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: #fff;
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
}

.material-thumb-wrap {
  position: relative;
  cursor: pointer;
}

.material-thumb-img {
  display: block;
  width: 100%;
  aspect-ratio: 1 / 1;
}

.material-source-badge {
  position: absolute;
  top: 6px;
  left: 6px;
  padding: 2px 7px;
  color: #fff;
  font-size: 10px;
  font-weight: 700;
  background: rgb(15 23 42 / 72%);
  border-radius: 999px;
}

.material-source-badge.ai {
  background: linear-gradient(135deg, #2563eb, #7c3aed);
}

.material-source-badge.upload {
  background: #0d9488;
}

.material-card-body {
  padding: 8px 10px;
}

.material-label {
  overflow: hidden;
  color: #334155;
  font-size: 12px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.material-card-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px;
  margin-top: 6px;
}

.similar-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 14px;
}

.similar-item {
  display: grid;
  grid-template-columns: 72px minmax(0, 1fr);
  gap: 10px;
  width: 100%;
  padding: 8px;
  background: #fff;
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  text-align: left;
}

.similar-item :deep(.el-image) {
  width: 72px;
  height: 72px;
  border-radius: 6px;
}

.similar-item b {
  display: -webkit-box;
  overflow: hidden;
  color: #1f2a44;
  font-size: 13px;
  line-height: 19px;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.similar-item span {
  display: block;
  margin-top: 7px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.link-result-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.link-result-row {
  display: grid;
  grid-template-columns: 80px minmax(0, 1fr);
  align-items: center;
  gap: 10px;
}

.link-result-row span {
  color: var(--el-text-color-secondary);
}

@media (width <= 960px) {
  .overview-panel,
  .content-grid {
    grid-template-columns: 1fr;
  }

  .price-matrix,
  .trend-grid,
  .trend-metrics-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (width <= 640px) {
  .detail-shell {
    padding: 14px;
  }

  .detail-toolbar,
  .toolbar-actions,
  .template-actions {
    align-items: stretch;
    flex-direction: column;
  }

  .price-matrix,
  .trend-grid,
  .trend-metrics-grid {
    grid-template-columns: 1fr;
  }
}
</style>
