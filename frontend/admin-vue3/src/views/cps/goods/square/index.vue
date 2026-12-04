<template>
  <ContentWrap class="sq-shell">
    <!-- L1: 平台切换 + 供应商路由胶囊 + 智能搜索框 + 聚焦下拉面板 -->
    <SquareSearchHeader
      v-model:keyword="keywordModel"
      :platform-code="queryParams.platformCode || 'taobao'"
      :vendor-code="queryParams.vendorCode"
      :effective-field="effectiveSearchField"
      :platform-options="platformOptions"
      :vendor-options="vendorOptions"
      :vendor-loading="vendorLoading"
      :meta-info="metaInfo"
      :loading="loading"
      :image-search-loading="imageSearchLoading"
      :supports-image-search="supportsImageSearch"
      :search-history="searchHistory"
      :ai-keywords="aiRecommendation?.recommendedKeywords || []"
      :hot-keywords="visibleHotKeywords"
      :suggestions="searchSuggestionOptions"
      :suggestion-loading="suggestionLoading"
      :platform-label="platformLabel"
      :vendor-label="vendorLabel"
      @update:platform-code="handlePlatformChange"
      @update:vendor-code="handleVendorChange"
      @override-field="handleOverrideSearchField"
      @input-change="handleKeywordInput"
      @search="handleSubmitSearch"
      @clear-keyword="handleClearKeyword"
      @image-search="handleImageFileChange"
      @delete-history="handleDeleteHistory"
      @clear-history="handleClearHistory"
      @rotate-hot="rotateHotKeywords"
    />

    <!-- L2: AI 智能推荐条（轻量、非侵入、异步非阻塞、可折叠、支持撤销） -->
    <SquareAiRecommendBar
      class="mt-8px"
      :recommendation="aiRecommendation"
      :loading="aiLoading"
      :can-undo="Boolean(previousFilterSnapshot)"
      @apply-keyword="handleApplyAiKeyword"
      @apply-preset="handleApplyAiPreset"
      @undo-preset="handleUndoAiPreset"
    />

    <!-- L3: 清晰的分层筛选区（货源视图 + 单行分类 + 高频排序/有券/价格 + 已选 Chips） -->
    <SquareFilterBar
      class="mt-8px"
      :has-active-keyword="hasActiveKeyword"
      :feed-view="feedView"
      :selected-theme-code="selectedThemeCode"
      :selected-channel-code="selectedChannelCode"
      :theme-options="goodsSquareThemeOptions"
      :vendor-feed-items="vendorFeedItems"
      :supports-vendor-ranking="supportsVendorRanking"
      :categories="categoryOptions"
      :category-id="queryParams.categoryId"
      :sub-category-id="queryParams.subCategoryId"
      :sort-options="supportedSortOptions"
      :sort-type="queryParams.sortType"
      :has-coupon="queryParams.hasCoupon"
      :price-lower-limit="queryParams.priceLowerLimit"
      :price-upper-limit="queryParams.priceUpperLimit"
      :can-use-filter="canUseFilter"
      :has-any-price-filter="hasAnyPriceFilter"
      :has-any-advanced-filter="hasAnyAdvancedFilter"
      :show-advanced="showAdvancedFilter"
      :advanced-active-count="advancedActiveCount"
      :active-chips="activeFilterChips"
      @change-feed-view="handleFeedViewChange"
      @select-theme="handleSelectTheme"
      @select-channel="handleSelectChannel"
      @select-category="handleSelectCategory"
      @select-sub-category="handleSelectSubCategory"
      @change-sort="handleSortChange"
      @toggle-coupon="handleCouponToggle"
      @update:price-lower-limit="(val) => (queryParams.priceLowerLimit = val)"
      @update:price-upper-limit="(val) => (queryParams.priceUpperLimit = val)"
      @apply-quick="triggerReload()"
      @toggle-advanced="showAdvancedFilter = !showAdvancedFilter"
      @remove-chip="handleRemoveChip"
      @reset="handleResetAll"
    />

    <!-- 折叠分组高级筛选面板（完全受能力矩阵驱动） -->
    <SquareAdvancedFilter
      :visible="showAdvancedFilter && hasAnyAdvancedFilter"
      :params="queryParams"
      :can-use-filter="canUseFilter"
      :is-page-local-filter="isPageLocalFilter"
      :available-property-tags="availablePropertyTags"
      @apply="triggerReload()"
      @clear-advanced="handleClearAdvancedFilters"
    />

    <!-- L4: 结果工具栏与来源透明徽标 -->
    <SquareSourceToolbar
      class="mt-8px"
      :source-type="lastSearchMeta?.sourceType"
      :source-label="resolvedSourceLabel"
      :source-detail="lastSearchMeta?.sourceDetail"
      :total="total"
      :loaded-count="goodsList.length"
      :route-summary-text="routeExecutionSummaryText"
      :fallback-used="lastSearchMeta?.fallbackUsed"
      :fallback-reason="lastSearchMeta?.fallbackReason"
      :page-local-applied-filters="lastSearchMeta?.pageLocalAppliedFilters"
      :supports-super-search="supportsSuperSearch"
      :has-active-keyword="hasActiveKeyword"
      :is-super-search="queryParams.searchMode === 'dataoke_super'"
      :loading="loading"
      @toggle-super-search="handleToggleSuperSearch"
      @refresh="triggerReload()"
    />

    <!-- L5: 分级空态引导 或 商品网格 -->
    <div v-if="!loading && goodsList.length === 0" class="sq-empty-box" data-testid="goods-square-empty">
      <el-empty :description="emptyStateTitle">
        <div v-if="emptyStateDesc" class="sq-empty-desc">{{ emptyStateDesc }}</div>
        <div class="sq-empty-actions">
          <template v-if="emptyReasonCode === 'VENDOR_NOT_CONFIGURED' || emptyReasonCode === 'PERMISSION_DENIED'">
            <el-button v-if="queryParams.vendorCode" type="primary" size="small" @click="handleVendorChange(undefined)">
              切回自动路由
            </el-button>
            <el-button v-if="goodsSquareThemeOptions.length > 0" size="small" @click="handleSwitchToSelectionTheme">
              查看本地选品库主题
            </el-button>
          </template>
          <template v-else-if="emptyReasonCode === 'UPSTREAM_ERROR'">
            <el-button type="primary" size="small" @click="triggerReload()">重新尝试</el-button>
            <el-button v-if="goodsSquareThemeOptions.length > 0" size="small" @click="handleSwitchToSelectionTheme">
              查看选品库主题
            </el-button>
          </template>
          <template v-else>
            <el-button v-if="advancedActiveCount > 0" type="primary" size="small" @click="handleClearAdvancedFilters">
              清除高级筛选
            </el-button>
            <el-button
              v-if="hasStrictPriceOrCommission"
              size="small"
              @click="handleRelaxPriceAndCommission"
            >
              放宽价格与佣金条件
            </el-button>
            <el-button
              v-if="supportsSuperSearch && hasActiveKeyword && queryParams.searchMode !== 'dataoke_super'"
              type="warning"
              size="small"
              @click="handleToggleSuperSearch"
            >
              切换至大淘客超级搜索
            </el-button>
            <el-button v-if="hasActiveKeyword" size="small" @click="handleClearKeyword">
              返回默认精选推荐
            </el-button>
          </template>
        </div>
      </el-empty>
    </div>

    <div v-else v-loading="loading" class="goods-grid">
      <SquareGoodsCard
        v-for="item in goodsList"
        :key="`${item.platformCode}:${item.goodsId}`"
        :item="item"
        :effective-vendor-code="effectiveVendorCode(item)"
        :can-generate-link="canGenerateLinkForCard"
        :platform-label="platformLabel"
        :vendor-label="vendorLabel"
        @open-detail="openGoodsDetail"
        @open-origin="openOriginalLink"
        @open-link="openLinkDialog"
      />
    </div>

    <!-- 无限滚动加载条 -->
    <div
      v-if="goodsList.length > 0"
      ref="loadMoreTriggerRef"
      class="load-more-bar"
      data-testid="goods-square-load-more"
    >
      <template v-if="loadingMore">
        <Icon icon="ep:loading" class="is-loading mr-6px" />
        <span>正在加载下一页商品...</span>
      </template>
      <template v-else-if="loadMoreError">
        <span class="load-more-error">加载下一页失败</span>
        <el-button link type="primary" @click="loadNextPage">点击重试</el-button>
      </template>
      <template v-else-if="hasMore">
        <span>下拉自动加载下一页</span>
        <el-button link type="primary" @click="loadNextPage">加载更多</el-button>
      </template>
      <template v-else-if="!loading">
        <span>已加载全部 {{ goodsList.length }} 个商品</span>
      </template>
    </div>
  </ContentWrap>

  <!-- 推广转链弹窗 -->
  <el-dialog v-model="linkVisible" title="生成推广内容" width="720px">
    <DefaultAttributionMemberBanner compact />
    <el-form ref="linkFormRef" :model="linkForm" label-width="100px">
      <el-form-item label="商品">
        <div class="min-w-0">
          <div class="font-600">{{ selectedGoods?.title || '-' }}</div>
          <div class="mt-4px text-12px text-gray-500">
            {{ platformLabel(selectedGoods?.platformCode) }} · {{ selectedGoods?.goodsId }} ·
            {{ vendorLabel(linkForm.vendorCode) }}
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
      class="mt-16px"
      :type="linkResult.linkStatus === 'SUCCESS' ? 'success' : 'warning'"
      :title="linkResultSummaryText"
      show-icon
      :closable="false"
    />
    <el-table v-if="linkResult?.linkStatus === 'SUCCESS'" :data="linkRows" class="mt-16px" border>
      <el-table-column label="类型" prop="label" width="110" />
      <el-table-column label="内容" min-width="300">
        <template #default="{ row }">
          <el-input v-model="row.value" readonly />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="88" align="center">
        <template #default="{ row }">
          <el-tooltip content="复制" placement="top">
            <el-button :disabled="!row.value" @click="handleCopy(row.value)">
              <Icon icon="ep:copy-document" />
            </el-button>
          </el-tooltip>
        </template>
      </el-table-column>
    </el-table>
    <template #footer>
      <el-button @click="linkVisible = false">关闭</el-button>
      <el-button v-if="linkResult?.promotionContent" @click="handleCopy(linkResult.promotionContent)">
        <Icon icon="ep:copy-document" class="mr-5px" /> 复制推广文案
      </el-button>
      <el-button type="primary" :loading="linkLoading" @click="handleGenerateLink">生成链接</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { useClipboard } from '@vueuse/core'
import type { FormInstance, UploadFile } from 'element-plus'
import { CpsAdzoneApi, type CpsAdzoneVO } from '@/api/cps/adzone'
import { CpsApiVendorApi, VENDOR_CODE_OPTIONS, type CpsApiVendorVO } from '@/api/cps/apiVendor'
import { CpsPlatformApi, type CpsPlatformVO } from '@/api/cps/platform'
import {
  CpsGoodsSquareApi,
  type AiRecommendedFilterPreset,
  type CpsGoodsSearchHistoryRespVO,
  type CpsGoodsSquareAiRecommendRespVO,
  type CpsGoodsSquareGoodsVO,
  type CpsGoodsSquareLinkReqVO,
  type CpsGoodsSquareLinkRespVO,
  type CpsGoodsSquareMetaItemVO,
  type CpsGoodsSquareMetaRespVO,
  type CpsGoodsSquareSearchReqVO,
  type CpsGoodsSquareSearchRespVO
} from '@/api/cps/goodsSquare'
import { CpsSelectionThemeApi } from '@/api/cps/selectionTheme'
import DefaultAttributionMemberBanner from '@/views/cps/components/DefaultAttributionMemberBanner.vue'
import SquareSearchHeader from './components/SquareSearchHeader.vue'
import SquareAiRecommendBar from './components/SquareAiRecommendBar.vue'
import SquareFilterBar, { type ActiveFilterChip } from './components/SquareFilterBar.vue'
import SquareAdvancedFilter from './components/SquareAdvancedFilter.vue'
import SquareSourceToolbar from './components/SquareSourceToolbar.vue'
import SquareGoodsCard from './components/SquareGoodsCard.vue'
import { detectSearchInput, useSquareCapabilities } from './composables/useSquareCapabilities'

defineOptions({ name: 'CpsGoodsSquare' })

const message = useMessage()
const { copy } = useClipboard()
const route = useRoute()
const router = useRouter()
const goodsSquareDetailCacheKey = 'cps:goods-square:detail'
const SEARCHABLE_PLATFORM_CODES = new Set(['taobao', 'jd', 'pdd', 'douyin', 'vip'])

const fallbackPlatformOptions: CpsPlatformVO[] = [
  { id: 1, platformCode: 'taobao', platformName: '淘宝', status: 1 },
  { id: 2, platformCode: 'jd', platformName: '京东', status: 1 },
  { id: 3, platformCode: 'pdd', platformName: '拼多多', status: 1 },
  { id: 4, platformCode: 'douyin', platformName: '抖音', status: 1 },
  { id: 5, platformCode: 'vip', platformName: '唯品会', status: 1 }
] as unknown as CpsPlatformVO[]

const routeText = (value: unknown) => {
  if (Array.isArray(value)) return value[0] as string | undefined
  return value as string | undefined
}

const initialPlatformCode = routeText(route.query.platformCode)
const queryParams = reactive<CpsGoodsSquareSearchReqVO>({
  keyword: routeText(route.query.keyword) || '',
  platformCode:
    initialPlatformCode && SEARCHABLE_PLATFORM_CODES.has(initialPlatformCode)
      ? initialPlatformCode
      : 'taobao',
  vendorCode: undefined,
  pageNo: 1,
  pageSize: 20,
  sortType: 0,
  searchField: 'title',
  searchMode: undefined,
  hasCoupon: undefined,
  categoryId: '0',
  channelCode: routeText(route.query.activityTag),
  activityTag: routeText(route.query.activityTag)
})

const keywordModel = computed({
  get: () => queryParams.keyword || '',
  set: (val: string) => {
    queryParams.keyword = val
  }
})

const effectiveSearchField = computed<'title' | 'goods_id' | 'link'>(() => {
  if (queryParams.searchField === 'goods_id' || queryParams.searchField === 'link') {
    return queryParams.searchField
  }
  return 'title'
})

const hasActiveKeyword = computed(() => Boolean((queryParams.keyword || '').trim()))

// ==================== 状态定义 ====================
const loading = ref(false)
const loadingMore = ref(false)
const hasMore = ref(false)
const loadMoreError = ref(false)
const nextPageId = ref<string | undefined>(undefined)
const loadMoreTriggerRef = ref<HTMLElement | null>(null)
const vendorLoading = ref(false)
const adzoneLoading = ref(false)
const imageSearchLoading = ref(false)
const suggestionLoading = ref(false)
const aiLoading = ref(false)
const showAdvancedFilter = ref(false)

const feedView = ref<'AUTO' | 'SELECTION_THEME' | 'VENDOR_FEED'>('AUTO')
const selectedThemeCode = ref<string | undefined>(routeText(route.query.activityTag))
const selectedChannelCode = ref<string | undefined>(undefined)

const goodsList = ref<CpsGoodsSquareGoodsVO[]>([])
const total = ref(0)
const metaInfo = ref<CpsGoodsSquareMetaRespVO>()
const platformOptions = ref<CpsPlatformVO[]>([])
const vendorOptions = ref<CpsApiVendorVO[]>([])
const adzoneOptions = ref<CpsAdzoneVO[]>([])
const hotKeywordOptions = ref<CpsGoodsSquareMetaItemVO[]>([])
const searchSuggestionOptions = ref<CpsGoodsSquareMetaItemVO[]>([])
const goodsSquareThemeOptions = ref<CpsGoodsSquareMetaItemVO[]>([])
const searchHistory = ref<CpsGoodsSearchHistoryRespVO[]>([])
const aiRecommendation = ref<CpsGoodsSquareAiRecommendRespVO>()
const previousFilterSnapshot = ref<Partial<CpsGoodsSquareSearchReqVO> | null>(null)
const hotKeywordPage = ref(0)

const lastSearchMeta = ref<{
  platformCode?: string
  requestedVendorCode?: string
  actualVendorCode?: string
  routeMode?: string
  fallbackUsed?: boolean
  fallbackReason?: string
  sourceType?: string
  sourceLabel?: string
  sourceDetail?: string
  emptyReasonCode?: string
  pageLocalAppliedFilters?: string[]
}>()

let requestSeq = 0
let suggestionSeq = 0
let aiSeq = 0
let suggestionTimer: ReturnType<typeof setTimeout> | undefined

// ==================== 能力矩阵 ====================
const {
  canUseFilter,
  isPageLocalFilter,
  supportedSortOptions,
  supportsImageSearch,
  supportsSuperSearch,
  supportsVendorRanking,
  supportsPromotionLink,
  hasAnyPriceFilter,
  availablePropertyTags,
  hasAnyAdvancedFilter,
  pruneUnsupportedFilters
} = useSquareCapabilities(metaInfo)

const categoryOptions = computed(() => metaInfo.value?.categories || [])

const vendorFeedItems = computed(() => {
  const fromMeta = metaInfo.value?.activities || []
  if (supportsVendorRanking.value || (metaInfo.value?.initialFeedStrategies || []).some((s) => s.value === 'VENDOR_FEED')) {
    return fromMeta
  }
  return []
})

const displayHotKeywords = computed(() => {
  if (hotKeywordOptions.value.length > 0) return hotKeywordOptions.value
  return metaInfo.value?.hotKeywords || []
})

const visibleHotKeywords = computed(() => {
  const all = displayHotKeywords.value
  if (all.length <= 12) return all
  const start = (hotKeywordPage.value * 12) % all.length
  const end = start + 12
  return end <= all.length ? all.slice(start, end) : [...all.slice(start), ...all.slice(0, end - all.length)]
})

const rotateHotKeywords = () => {
  if (displayHotKeywords.value.length > 12) {
    hotKeywordPage.value++
  } else {
    void loadHotKeywords()
  }
}

const canGenerateLinkForCard = computed(() => {
  if (!queryParams.vendorCode) return true
  return supportsPromotionLink.value
})

const advancedActiveCount = computed(() => {
  let count = 0
  if (queryParams.couponAmountMin !== undefined) count++
  if (queryParams.couponPriceUpperLimit !== undefined) count++
  if (queryParams.couponExpireDays !== undefined) count++
  if (queryParams.minCommissionRate !== undefined) count++
  if (queryParams.minCommissionAmount !== undefined) count++
  if (queryParams.minMonthSales !== undefined) count++
  if (queryParams.hotRankMin !== undefined) count++
  if (queryParams.shopType) count++
  if (queryParams.goodsPerformance) count++
  for (const def of availablePropertyTags.value) {
    if ((queryParams as Record<string, any>)[def.key]) count++
  }
  return count
})

const activeFilterChips = computed<ActiveFilterChip[]>(() => {
  const chips: ActiveFilterChip[] = []
  if (hasActiveKeyword.value) {
    chips.push({ key: 'keyword', label: `搜索: ${(queryParams.keyword || '').trim()}` })
  }
  if (queryParams.categoryId && queryParams.categoryId !== '0') {
    const cat = categoryOptions.value.find((c) => String(c.value) === String(queryParams.categoryId))
    const subCat = queryParams.subCategoryId
      ? cat?.children?.find((sub) => String(sub.value) === String(queryParams.subCategoryId))
      : undefined
    const labelText = subCat
      ? `${cat?.label || queryParams.categoryId} / ${subCat.label}`
      : queryParams.subCategoryId
        ? `${cat?.label || queryParams.categoryId} / ${queryParams.categoryName || queryParams.subCategoryId}`
        : `${cat?.label || queryParams.categoryName || queryParams.categoryId}`
    chips.push({ key: 'categoryId', label: `分类: ${labelText}` })
  }
  if (queryParams.hasCoupon === 1) {
    chips.push({ key: 'hasCoupon', label: '仅看有券', pageLocal: isPageLocalFilter('hasCoupon') })
  }
  if (queryParams.priceLowerLimit !== undefined || queryParams.priceUpperLimit !== undefined) {
    const min = queryParams.priceLowerLimit ?? '0'
    const max = queryParams.priceUpperLimit ?? '不限'
    chips.push({
      key: 'priceRange',
      label: `价格: ¥${min}-${max}`,
      pageLocal: isPageLocalFilter('priceLowerLimit')
    })
  }
  if (queryParams.minCommissionRate !== undefined) {
    chips.push({
      key: 'minCommissionRate',
      label: `佣金≥${queryParams.minCommissionRate}%`,
      pageLocal: isPageLocalFilter('minCommissionRate')
    })
  }
  if (queryParams.minCommissionAmount !== undefined) {
    chips.push({
      key: 'minCommissionAmount',
      label: `预估佣金≥¥${queryParams.minCommissionAmount}`,
      pageLocal: isPageLocalFilter('minCommissionAmount')
    })
  }
  if (queryParams.minMonthSales !== undefined) {
    chips.push({ key: 'minMonthSales', label: `月销≥${queryParams.minMonthSales}` })
  }
  if (queryParams.couponAmountMin !== undefined || queryParams.couponPriceUpperLimit !== undefined) {
    chips.push({
      key: 'couponRange',
      label: `券额: ¥${queryParams.couponAmountMin ?? 0}-${queryParams.couponPriceUpperLimit ?? '不限'}`
    })
  }
  if (queryParams.shopType) {
    chips.push({ key: 'shopType', label: `店铺: ${queryParams.shopType}` })
  }
  if (queryParams.goodsPerformance) {
    chips.push({ key: 'goodsPerformance', label: `表现: ${queryParams.goodsPerformance}` })
  }
  for (const def of availablePropertyTags.value) {
    if ((queryParams as Record<string, any>)[def.key]) {
      chips.push({ key: String(def.key), label: def.label, pageLocal: isPageLocalFilter(String(def.key)) })
    }
  }
  return chips
})

const resolvedSourceLabel = computed(() => {
  if (lastSearchMeta.value?.sourceLabel) return lastSearchMeta.value.sourceLabel
  if (hasActiveKeyword.value) {
    return `${platformLabel(queryParams.platformCode)}搜索 · ${vendorLabel(lastSearchMeta.value?.actualVendorCode || metaInfo.value?.vendorCode)}`
  }
  return `${platformLabel(queryParams.platformCode)}精选推荐`
})

const routeExecutionSummaryText = computed(() => {
  const actual = lastSearchMeta.value?.actualVendorCode || metaInfo.value?.vendorCode
  const mode = lastSearchMeta.value?.routeMode
  if (mode === 'LOCAL_THEME') return '本地选品主题快照'
  if (!actual) return ''
  const modeText = mode === 'STRICT' ? '指定供应商' : '自动路由'
  return `实际供应商：${vendorLabel(actual)}（${modeText}）`
})

const emptyReasonCode = computed(() => lastSearchMeta.value?.emptyReasonCode || 'NO_MATCH')
const hasStrictPriceOrCommission = computed(
  () =>
    queryParams.priceLowerLimit !== undefined ||
    queryParams.priceUpperLimit !== undefined ||
    queryParams.minCommissionRate !== undefined ||
    queryParams.minCommissionAmount !== undefined
)

const emptyStateTitle = computed(() => {
  switch (emptyReasonCode.value) {
    case 'VENDOR_NOT_CONFIGURED':
      return '当前平台/供应商尚未配置可用凭证'
    case 'PERMISSION_DENIED':
      return '当前供应商账号缺少该接口权限'
    case 'UPSTREAM_ERROR':
      return '上游接口暂时异常，未能返回商品'
    default:
      return hasActiveKeyword.value ? `未找到与「${queryParams.keyword}」匹配的商品` : '当前筛选条件下暂无商品'
  }
})

const emptyStateDesc = computed(() => {
  if (lastSearchMeta.value?.fallbackReason) return lastSearchMeta.value.fallbackReason
  if (lastSearchMeta.value?.sourceDetail) return lastSearchMeta.value.sourceDetail
  return ''
})

// ==================== 核心数据加载 ====================
const dedupeGoods = (items: CpsGoodsSquareGoodsVO[]) => {
  const seen = new Set<string>()
  const result: CpsGoodsSquareGoodsVO[] = []
  for (const item of items) {
    const key = `${item.platformCode || ''}:${item.goodsId || ''}`
    if (!seen.has(key)) {
      seen.add(key)
      result.push(item)
    }
  }
  return result
}

const fetchCurrentPage = async (append: boolean) => {
  const seq = append ? requestSeq : ++requestSeq
  if (append) {
    loadingMore.value = true
    loadMoreError.value = false
  } else {
    loading.value = true
    loadMoreError.value = false
    queryParams.pageNo = 1
    nextPageId.value = undefined
  }

  try {
    let resp: CpsGoodsSquareSearchRespVO
    if (hasActiveKeyword.value || queryParams.searchMode === 'dataoke_image') {
      resp = await CpsGoodsSquareApi.searchGoods({
        ...queryParams,
        pageId: append ? nextPageId.value : undefined
      })
    } else {
      resp = await CpsGoodsSquareApi.getInitialFeed({
        platformCode: queryParams.platformCode,
        vendorCode: queryParams.vendorCode,
        feedStrategy: feedView.value,
        themeCode: feedView.value === 'SELECTION_THEME' ? selectedThemeCode.value : undefined,
        channelCode: feedView.value === 'VENDOR_FEED' ? selectedChannelCode.value : undefined,
        categoryId: queryParams.categoryId,
        subCategoryId: queryParams.subCategoryId,
        categoryName: queryParams.categoryName,
        sortType: queryParams.sortType,
        pageNo: queryParams.pageNo,
        pageId: append ? nextPageId.value : undefined,
        pageSize: queryParams.pageSize,
        priceLowerLimit: queryParams.priceLowerLimit,
        priceUpperLimit: queryParams.priceUpperLimit,
        hasCoupon: queryParams.hasCoupon,
        minCommissionRate: queryParams.minCommissionRate,
        minCommissionAmount: queryParams.minCommissionAmount,
        minMonthSales: queryParams.minMonthSales,
        couponAmountMin: queryParams.couponAmountMin,
        couponPriceUpperLimit: queryParams.couponPriceUpperLimit,
        tmallOnly: queryParams.tmallOnly,
        brandOnly: queryParams.brandOnly,
        shopType: queryParams.shopType,
        goodsPerformance: queryParams.goodsPerformance
      })
    }

    if (seq !== requestSeq) return
    const incoming = resp?.list || []
    const effectivePageSize =
      resp?.pageSize && resp.pageSize > 0 ? resp.pageSize : queryParams.pageSize || 20
    const hasKnownTotal = typeof resp?.total === 'number' && resp.total >= 0
    if (append) {
      if (incoming.length === 0) {
        hasMore.value = false
        return
      }
      const prevCount = goodsList.value.length
      goodsList.value = dedupeGoods([...goodsList.value, ...incoming])
      const addedCount = goodsList.value.length - prevCount
      total.value = hasKnownTotal ? Math.max(resp.total, goodsList.value.length) : -1
      nextPageId.value = resp.nextPageId
      hasMore.value =
        addedCount > 0 &&
        (Boolean(resp.nextPageId) ||
          (incoming.length >= effectivePageSize &&
            (!hasKnownTotal || goodsList.value.length < resp.total)))
    } else {
      goodsList.value = dedupeGoods(incoming)
      total.value = hasKnownTotal ? resp.total : (resp?.total ?? goodsList.value.length)
      nextPageId.value = resp?.nextPageId
      lastSearchMeta.value = {
        platformCode: queryParams.platformCode,
        requestedVendorCode: resp?.requestedVendorCode,
        actualVendorCode: resp?.actualVendorCode,
        routeMode: resp?.routeMode,
        fallbackUsed: resp?.fallbackUsed,
        fallbackReason: resp?.fallbackReason,
        sourceType: resp?.sourceType,
        sourceLabel: resp?.sourceLabel,
        sourceDetail: resp?.sourceDetail,
        emptyReasonCode: resp?.emptyReasonCode,
        pageLocalAppliedFilters: resp?.pageLocalAppliedFilters
      }
      hasMore.value =
        goodsList.value.length > 0 &&
        (Boolean(resp?.nextPageId) ||
          (incoming.length >= effectivePageSize &&
            (!hasKnownTotal || goodsList.value.length < resp.total)))
    }
  } catch (err: any) {
    if (seq !== requestSeq) return
    if (append) {
      loadMoreError.value = true
    } else {
      goodsList.value = []
      total.value = 0
      hasMore.value = false
      lastSearchMeta.value = {
        platformCode: queryParams.platformCode,
        emptyReasonCode: 'UPSTREAM_ERROR',
        fallbackReason: err?.message || '请求失败'
      }
    }
  } finally {
    if (seq === requestSeq) {
      loading.value = false
      loadingMore.value = false
    }
  }
}

const triggerReload = () => {
  void fetchCurrentPage(false)
}

const loadNextPage = async () => {
  if (loading.value || loadingMore.value || !hasMore.value) return
  queryParams.pageNo = (queryParams.pageNo || 1) + 1
  await fetchCurrentPage(true)
}

const loadMeta = async (seq?: number) => {
  try {
    const data = await CpsGoodsSquareApi.getMeta({
      platformCode: queryParams.platformCode,
      vendorCode: queryParams.vendorCode
    })
    if (seq !== undefined && seq !== requestSeq) return
    metaInfo.value = data
    pruneUnsupportedFilters(queryParams)
  } catch {
    // 保持页面可用
  }
}

const loadHotKeywords = async (seq?: number) => {
  try {
    const list = await CpsGoodsSquareApi.getHotKeywords({
      platformCode: queryParams.platformCode,
      vendorCode: queryParams.vendorCode
    })
    if (seq !== undefined && seq !== requestSeq) return
    hotKeywordOptions.value = list || []
  } catch {
    hotKeywordOptions.value = []
  }
}

const loadGoodsSquareThemes = async (seq?: number) => {
  try {
    const res = await CpsSelectionThemeApi.getThemePage({
      pageNo: 1,
      pageSize: 30,
      status: 'PUBLISHED',
      goodsSquareVisible: 1,
      platformCode: queryParams.platformCode
    })
    if (seq !== undefined && seq !== requestSeq) return
    goodsSquareThemeOptions.value = (res?.list || []).map((t: any) => ({
      value: t.themeCode,
      label: t.themeName || t.themeCode
    }))
  } catch {
    goodsSquareThemeOptions.value = []
  }
}

const loadSearchHistory = async () => {
  try {
    const list = await CpsGoodsSquareApi.listSearchHistory({
      platformCode: queryParams.platformCode,
      limit: 12
    })
    searchHistory.value = list || []
  } catch {
    searchHistory.value = []
  }
}

const loadAiRecommendations = async () => {
  const seq = ++aiSeq
  aiLoading.value = true
  try {
    const data = await CpsGoodsSquareApi.getAiRecommendations({
      platformCode: queryParams.platformCode,
      vendorCode: queryParams.vendorCode
    })
    if (seq !== aiSeq) return
    aiRecommendation.value = data
  } catch {
    if (seq === aiSeq) {
      aiRecommendation.value = undefined
    }
  } finally {
    if (seq === aiSeq) {
      aiLoading.value = false
    }
  }
}

// ==================== 交互事件处理 ====================
const handlePlatformChange = async (platformCode: string) => {
  if (queryParams.platformCode === platformCode) return
  const seq = ++requestSeq
  queryParams.platformCode = platformCode
  queryParams.vendorCode = undefined
  queryParams.categoryId = '0'
  queryParams.subCategoryId = undefined
  queryParams.categoryName = undefined
  queryParams.searchMode = undefined
  feedView.value = 'AUTO'
  selectedThemeCode.value = undefined
  selectedChannelCode.value = undefined
  previousFilterSnapshot.value = null
  searchSuggestionOptions.value = []

  await Promise.all([
    loadVendorOptions(platformCode, seq),
    loadMeta(seq),
    loadGoodsSquareThemes(seq)
  ])
  if (seq !== requestSeq) return
  void fetchCurrentPage(false)
  void loadHotKeywords(seq)
  void loadSearchHistory()
  void loadAiRecommendations()
}

const resolveDefaultVendorChannelCode = (item?: CpsGoodsSquareMetaItemVO) => {
  if (!item) return undefined
  return item.children?.length ? item.children[0].value : item.value
}

const handleVendorChange = async (vendorCode?: string) => {
  const seq = ++requestSeq
  queryParams.vendorCode = vendorCode
  queryParams.categoryId = '0'
  queryParams.subCategoryId = undefined
  queryParams.categoryName = undefined
  queryParams.searchMode = undefined
  selectedChannelCode.value = undefined
  previousFilterSnapshot.value = null
  await loadMeta(seq)
  if (seq !== requestSeq) return
  if (feedView.value === 'VENDOR_FEED') {
    if (vendorFeedItems.value.length > 0) {
      selectedChannelCode.value = resolveDefaultVendorChannelCode(vendorFeedItems.value[0])
    } else {
      feedView.value = 'AUTO'
    }
  }
  void fetchCurrentPage(false)
  void loadHotKeywords(seq)
  void loadAiRecommendations()
}

const handleOverrideSearchField = (field: 'title' | 'goods_id' | 'link') => {
  queryParams.searchField = field
}

const handleKeywordInput = (val: string) => {
  if (suggestionTimer) clearTimeout(suggestionTimer)
  const trimmed = (val || '').trim()
  if (!trimmed) {
    searchSuggestionOptions.value = []
    suggestionLoading.value = false
    return
  }
  const currentSeq = ++suggestionSeq
  suggestionLoading.value = true
  suggestionTimer = setTimeout(async () => {
    try {
      const list = await CpsGoodsSquareApi.suggestKeywords({
        platformCode: queryParams.platformCode,
        vendorCode: queryParams.vendorCode,
        keyword: trimmed
      })
      if (currentSeq !== suggestionSeq) return
      searchSuggestionOptions.value = list || []
    } catch {
      if (currentSeq === suggestionSeq) searchSuggestionOptions.value = []
    } finally {
      if (currentSeq === suggestionSeq) suggestionLoading.value = false
    }
  }, 300)
}

const handleSubmitSearch = async (overrideKeyword?: string) => {
  if (overrideKeyword !== undefined) {
    queryParams.keyword = overrideKeyword
  }
  const trimmed = (queryParams.keyword || '').trim()
  if (trimmed) {
    const detected = detectSearchInput(trimmed)
    if (!queryParams.searchField) {
      queryParams.searchField = detected.searchField
    }
  } else {
    queryParams.searchMode = undefined
  }
  await fetchCurrentPage(false)
  if (trimmed) {
    void loadSearchHistory()
  }
}

const handleClearKeyword = () => {
  queryParams.keyword = ''
  queryParams.searchField = 'title'
  queryParams.searchMode = undefined
  searchSuggestionOptions.value = []
  void fetchCurrentPage(false)
}

const handleImageFileChange = async (uploadFile: UploadFile) => {
  const raw = uploadFile.raw
  if (!raw) return
  imageSearchLoading.value = true
  try {
    const base64 = await new Promise<string>((resolve, reject) => {
      const reader = new FileReader()
      reader.onload = () => resolve(String(reader.result || ''))
      reader.onerror = () => reject(new Error('读取图片失败'))
      reader.readAsDataURL(raw)
    })
    const resp = await CpsGoodsSquareApi.searchByImage({
      ...queryParams,
      platformCode: 'taobao',
      searchMode: 'dataoke_image',
      imageBase64: base64,
      pageNo: 1
    })
    goodsList.value = dedupeGoods(resp?.list || [])
    total.value = resp?.total ?? goodsList.value.length
    hasMore.value = false
    lastSearchMeta.value = {
      platformCode: 'taobao',
      actualVendorCode: resp?.actualVendorCode,
      routeMode: resp?.routeMode,
      sourceType: resp?.sourceType || 'IMAGE_SEARCH',
      sourceLabel: resp?.sourceLabel || '淘宝以图搜商品 · 大淘客',
      emptyReasonCode: resp?.emptyReasonCode
    }
  } catch {
    message.warning('以图搜商品失败，请重试')
  } finally {
    imageSearchLoading.value = false
  }
}

const handleDeleteHistory = async (id: number) => {
  searchHistory.value = searchHistory.value.filter((item) => item.id !== id)
  try {
    await CpsGoodsSquareApi.deleteSearchHistory(id)
  } catch {
    // ignore
  }
}

const handleClearHistory = async () => {
  searchHistory.value = []
  try {
    await CpsGoodsSquareApi.clearSearchHistory({ platformCode: queryParams.platformCode })
  } catch {
    // ignore
  }
}

const handleApplyAiKeyword = (keyword: string) => {
  queryParams.keyword = keyword
  queryParams.searchField = detectSearchInput(keyword).searchField
  queryParams.searchMode = undefined
  void handleSubmitSearch(keyword)
}

const handleApplyAiPreset = (preset: AiRecommendedFilterPreset) => {
  // 保存套用前快照以支持一键撤销，严禁改动用户已输入的关键词
  previousFilterSnapshot.value = {
    priceLowerLimit: queryParams.priceLowerLimit,
    priceUpperLimit: queryParams.priceUpperLimit,
    hasCoupon: queryParams.hasCoupon,
    minCommissionRate: queryParams.minCommissionRate,
    minCommissionAmount: queryParams.minCommissionAmount,
    minMonthSales: queryParams.minMonthSales,
    tmallOnly: queryParams.tmallOnly,
    brandOnly: queryParams.brandOnly,
    sortType: queryParams.sortType
  }
  const filters = preset.filters || {}
  if (filters.priceLowerLimit !== undefined && canUseFilter('priceLowerLimit')) {
    queryParams.priceLowerLimit = Number(filters.priceLowerLimit)
  }
  if (filters.priceUpperLimit !== undefined && canUseFilter('priceUpperLimit')) {
    queryParams.priceUpperLimit = Number(filters.priceUpperLimit)
  }
  if (filters.hasCoupon !== undefined && canUseFilter('hasCoupon')) {
    queryParams.hasCoupon = Number(filters.hasCoupon) === 1 ? 1 : undefined
  }
  if (filters.minCommissionRate !== undefined && canUseFilter('minCommissionRate')) {
    queryParams.minCommissionRate = Number(filters.minCommissionRate)
  }
  if (filters.minMonthSales !== undefined && canUseFilter('minMonthSales')) {
    queryParams.minMonthSales = Number(filters.minMonthSales)
  }
  if (filters.tmallOnly !== undefined && canUseFilter('tmallOnly')) {
    queryParams.tmallOnly = Boolean(filters.tmallOnly)
  }
  if (filters.brandOnly !== undefined && canUseFilter('brandOnly')) {
    queryParams.brandOnly = Boolean(filters.brandOnly)
  }
  if (filters.sortType !== undefined) {
    const valid = supportedSortOptions.value.some((s) => s.value === Number(filters.sortType))
    if (valid) queryParams.sortType = Number(filters.sortType)
  }
  message.success(`已套用筛选配方：${preset.title}`)
  void fetchCurrentPage(false)
}

const handleUndoAiPreset = () => {
  if (!previousFilterSnapshot.value) return
  Object.assign(queryParams, previousFilterSnapshot.value)
  previousFilterSnapshot.value = null
  void fetchCurrentPage(false)
}

const handleFeedViewChange = (view: 'AUTO' | 'SELECTION_THEME' | 'VENDOR_FEED') => {
  feedView.value = view
  if (view === 'SELECTION_THEME' && !selectedThemeCode.value && goodsSquareThemeOptions.value.length > 0) {
    selectedThemeCode.value = goodsSquareThemeOptions.value[0].value
  }
  if (view === 'VENDOR_FEED' && !selectedChannelCode.value && vendorFeedItems.value.length > 0) {
    selectedChannelCode.value = resolveDefaultVendorChannelCode(vendorFeedItems.value[0])
  }
  void fetchCurrentPage(false)
}

const handleSelectTheme = (code?: string) => {
  selectedThemeCode.value = code || undefined
  feedView.value = code ? 'SELECTION_THEME' : 'AUTO'
  void fetchCurrentPage(false)
}

const handleSelectChannel = (code: string) => {
  selectedChannelCode.value = code
  feedView.value = 'VENDOR_FEED'
  void fetchCurrentPage(false)
}

const handleSelectCategory = (id: string) => {
  queryParams.categoryId = id
  queryParams.subCategoryId = undefined
  if (!id || id === '0') {
    queryParams.categoryName = undefined
  } else {
    const matched = categoryOptions.value.find((item) => String(item.value) === String(id))
    queryParams.categoryName = matched?.label && matched.label !== '全部' ? matched.label : undefined
  }
  void fetchCurrentPage(false)
}

const handleSelectSubCategory = (subId?: string, subLabel?: string) => {
  queryParams.subCategoryId = subId || undefined
  if (subId && subLabel) {
    queryParams.categoryName = subLabel
  } else if (queryParams.categoryId && queryParams.categoryId !== '0') {
    const matched = categoryOptions.value.find(
      (item) => String(item.value) === String(queryParams.categoryId)
    )
    queryParams.categoryName = matched?.label && matched.label !== '全部' ? matched.label : undefined
  } else {
    queryParams.categoryName = undefined
  }
  void fetchCurrentPage(false)
}

const handleSortChange = (sortType: number) => {
  queryParams.sortType = sortType
  void fetchCurrentPage(false)
}

const handleCouponToggle = (checked: boolean) => {
  queryParams.hasCoupon = checked ? 1 : undefined
  void fetchCurrentPage(false)
}

const handleToggleSuperSearch = () => {
  queryParams.searchMode = queryParams.searchMode === 'dataoke_super' ? undefined : 'dataoke_super'
  void fetchCurrentPage(false)
}

const handleSwitchToSelectionTheme = () => {
  queryParams.keyword = ''
  feedView.value = 'SELECTION_THEME'
  if (!selectedThemeCode.value && goodsSquareThemeOptions.value.length > 0) {
    selectedThemeCode.value = goodsSquareThemeOptions.value[0].value
  }
  void fetchCurrentPage(false)
}

const handleRelaxPriceAndCommission = () => {
  queryParams.priceLowerLimit = undefined
  queryParams.priceUpperLimit = undefined
  queryParams.minCommissionRate = undefined
  queryParams.minCommissionAmount = undefined
  void fetchCurrentPage(false)
}

const handleClearAdvancedFilters = () => {
  queryParams.couponAmountMin = undefined
  queryParams.couponPriceUpperLimit = undefined
  queryParams.couponExpireDays = undefined
  queryParams.minCommissionRate = undefined
  queryParams.minCommissionAmount = undefined
  queryParams.minMonthSales = undefined
  queryParams.hotRankMin = undefined
  queryParams.shopType = undefined
  queryParams.goodsPerformance = undefined
  for (const def of availablePropertyTags.value) {
    ;(queryParams as Record<string, any>)[def.key] = undefined
  }
  void fetchCurrentPage(false)
}

const handleRemoveChip = (key: string) => {
  if (key === 'keyword') {
    queryParams.keyword = ''
    queryParams.searchField = 'title'
    queryParams.searchMode = undefined
  } else if (key === 'categoryId') {
    queryParams.categoryId = '0'
    queryParams.subCategoryId = undefined
    queryParams.categoryName = undefined
  } else if (key === 'priceRange') {
    queryParams.priceLowerLimit = undefined
    queryParams.priceUpperLimit = undefined
  } else if (key === 'couponRange') {
    queryParams.couponAmountMin = undefined
    queryParams.couponPriceUpperLimit = undefined
  } else {
    ;(queryParams as Record<string, any>)[key] = undefined
  }
  void fetchCurrentPage(false)
}

const handleResetAll = () => {
  queryParams.keyword = ''
  queryParams.searchField = 'title'
  queryParams.searchMode = undefined
  queryParams.categoryId = '0'
  queryParams.subCategoryId = undefined
  queryParams.categoryName = undefined
  queryParams.sortType = 0
  queryParams.hasCoupon = undefined
  queryParams.priceLowerLimit = undefined
  queryParams.priceUpperLimit = undefined
  previousFilterSnapshot.value = null
  handleClearAdvancedFilters()
}

// ==================== 详情与转链 ====================
const linkVisible = ref(false)
const linkLoading = ref(false)
const linkFormRef = ref<FormInstance>()
const selectedGoods = ref<CpsGoodsSquareGoodsVO>()
const linkResult = ref<CpsGoodsSquareLinkRespVO>()
const linkForm = reactive<CpsGoodsSquareLinkReqVO>({
  platformCode: 'taobao',
  goodsId: '',
  goodsSign: undefined,
  adzoneId: undefined,
  vendorCode: undefined,
  title: undefined,
  originalContent: undefined
})

const linkResultSummaryText = computed(() => {
  if (!linkResult.value) return ''
  const parts = [linkResult.value.linkMessage || (linkResult.value.linkStatus === 'SUCCESS' ? '转链成功' : '转链失败')]
  if (linkResult.value.actualVendorCode) {
    parts.push(`供应商：${vendorLabel(linkResult.value.actualVendorCode)}`)
  }
  if (linkResult.value.attributedMemberNickname) {
    parts.push(`归因会员：${linkResult.value.attributedMemberNickname}`)
  }
  return parts.join(' · ')
})

const linkRows = computed(() => {
  if (!linkResult.value) return []
  return [
    { label: '短链接', value: linkResult.value.shortUrl },
    { label: '推广长链', value: linkResult.value.longUrl },
    { label: '移动端链接', value: linkResult.value.mobileUrl },
    { label: '淘口令', value: linkResult.value.tpwd },
    { label: '优惠券信息', value: linkResult.value.couponInfo }
  ].filter((row) => Boolean(row.value))
})

const openLinkDialog = async (item: CpsGoodsSquareGoodsVO) => {
  selectedGoods.value = item
  linkResult.value = undefined
  linkForm.platformCode = item.platformCode || queryParams.platformCode || 'taobao'
  linkForm.goodsId = item.goodsId
  linkForm.goodsSign = item.goodsSign
  linkForm.vendorCode = effectiveVendorCode(item)
  linkForm.title = item.title
  linkForm.originalContent = item.itemLink
  linkForm.adzoneId = undefined
  linkVisible.value = true
  await loadAdzoneOptions(linkForm.platformCode)
}

const handleGenerateLink = async () => {
  await linkFormRef.value?.validate()
  linkLoading.value = true
  try {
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

const openGoodsDetail = (item: CpsGoodsSquareGoodsVO) => {
  sessionStorage.setItem(
    goodsSquareDetailCacheKey,
    JSON.stringify({
      ...item,
      vendorCode: effectiveVendorCode(item),
      _cachedAt: Date.now()
    })
  )
  router.push({
    name: 'CpsGoodsSquareDetail',
    query: {
      platformCode: item.platformCode,
      vendorCode: effectiveVendorCode(item),
      goodsId: item.goodsId,
      goodsSign: item.goodsSign
    }
  })
}

const openOriginalLink = (url?: string) => {
  if (url) window.open(url, '_blank')
}

const handleCopy = async (text?: string) => {
  if (!text) return
  await copy(text)
  message.success('复制成功')
}

// ==================== 辅助方法与基础选项 ====================
const loadPlatformOptions = async () => {
  try {
    const data = await CpsPlatformApi.getEnabledPlatformList()
    const filtered = (data || []).filter((item) => SEARCHABLE_PLATFORM_CODES.has(item.platformCode))
    platformOptions.value = filtered.length ? filtered : fallbackPlatformOptions
  } catch {
    platformOptions.value = fallbackPlatformOptions
  }
  if (!platformOptions.value.some((item) => item.platformCode === queryParams.platformCode)) {
    queryParams.platformCode = platformOptions.value[0]?.platformCode || 'taobao'
  }
}

const loadVendorOptions = async (platformCode: string, seq?: number) => {
  vendorLoading.value = true
  try {
    const data = await CpsApiVendorApi.getVendorListByPlatform(platformCode)
    if (seq !== undefined && seq !== requestSeq) return
    vendorOptions.value = data || []
  } catch {
    if (seq === undefined || seq === requestSeq) vendorOptions.value = []
  } finally {
    if (seq === undefined || seq === requestSeq) vendorLoading.value = false
  }
}

const loadAdzoneOptions = async (platformCode: string) => {
  adzoneLoading.value = true
  try {
    adzoneOptions.value = await CpsAdzoneApi.getAdzoneListByPlatform(platformCode)
  } catch {
    adzoneOptions.value = []
  } finally {
    adzoneLoading.value = false
  }
}

const effectiveVendorCode = (item: CpsGoodsSquareGoodsVO) => {
  return item.vendorCode || queryParams.vendorCode || metaInfo.value?.vendorCode
}

const platformLabel = (platformCode?: string) => {
  const option = platformOptions.value.find((item) => item.platformCode === platformCode)
  if (option?.platformName) return option.platformName
  const map: Record<string, string> = {
    taobao: '淘宝',
    jd: '京东',
    pdd: '拼多多',
    douyin: '抖音',
    vip: '唯品会'
  }
  return platformCode ? map[platformCode] || platformCode : '-'
}

const vendorLabel = (vendorCode?: string) => {
  if (!vendorCode) return '自动路由'
  return VENDOR_CODE_OPTIONS.find((item) => item.value === vendorCode)?.label || vendorCode
}

const formatAdzoneLabel = (item: CpsAdzoneVO) => {
  return `${item.adzoneName || item.adzoneId}${item.isDefault === 1 ? ' · 默认' : ''}`
}

// ==================== 无限滚动 ====================
let loadMoreObserver: IntersectionObserver | undefined
let scrollContainerEl: HTMLElement | Window | null = null
let scrollCheckRaf: number | undefined

const findScrollContainer = (el: HTMLElement | null): HTMLElement | null => {
  let current = el?.parentElement || null
  while (current && current !== document.body && current !== document.documentElement) {
    const style = window.getComputedStyle(current)
    if (
      /(auto|scroll|overlay)/.test(style.overflowY) &&
      (current.classList.contains('el-scrollbar__wrap') || current.scrollHeight > current.clientHeight + 1)
    ) {
      return current
    }
    current = current.parentElement
  }
  return null
}

const maybeTriggerLoadMoreByPosition = () => {
  if (loading.value || loadingMore.value || !hasMore.value || loadMoreError.value || goodsList.value.length === 0) {
    return
  }
  const triggerEl = loadMoreTriggerRef.value
  if (!triggerEl) return
  const triggerRect = triggerEl.getBoundingClientRect()
  const containerBottom =
    scrollContainerEl instanceof HTMLElement
      ? scrollContainerEl.getBoundingClientRect().bottom
      : window.innerHeight
  if (triggerRect.top <= containerBottom + 240) {
    void loadNextPage()
  }
}

const handleScrollCheck = () => {
  if (scrollCheckRaf !== undefined) return
  scrollCheckRaf = window.requestAnimationFrame(() => {
    scrollCheckRaf = undefined
    maybeTriggerLoadMoreByPosition()
  })
}

const teardownLoadMoreObserver = () => {
  if (loadMoreObserver) {
    loadMoreObserver.disconnect()
    loadMoreObserver = undefined
  }
  if (scrollContainerEl) {
    scrollContainerEl.removeEventListener('scroll', handleScrollCheck)
    scrollContainerEl = null
  }
  if (scrollCheckRaf !== undefined) {
    window.cancelAnimationFrame(scrollCheckRaf)
    scrollCheckRaf = undefined
  }
}

const setupLoadMoreObserver = () => {
  teardownLoadMoreObserver()
  const triggerEl = loadMoreTriggerRef.value
  if (!triggerEl) return
  const container = findScrollContainer(triggerEl)
  scrollContainerEl = container || window
  scrollContainerEl.addEventListener('scroll', handleScrollCheck, { passive: true })
  if (typeof IntersectionObserver !== 'undefined') {
    loadMoreObserver = new IntersectionObserver(
      (entries) => {
        if (entries.some((entry) => entry.isIntersecting) && !loadMoreError.value) {
          void loadNextPage()
        }
      },
      { root: container, rootMargin: '0px 0px 240px 0px', threshold: 0 }
    )
    loadMoreObserver.observe(triggerEl)
  }
}

watch(loadMoreTriggerRef, (el) => {
  if (el) setupLoadMoreObserver()
  else teardownLoadMoreObserver()
})

onBeforeUnmount(() => {
  teardownLoadMoreObserver()
  if (suggestionTimer) clearTimeout(suggestionTimer)
})

onMounted(async () => {
  await loadPlatformOptions()
  const pCode = queryParams.platformCode || 'taobao'
  await Promise.all([loadVendorOptions(pCode), loadMeta(), loadGoodsSquareThemes()])
  if (selectedThemeCode.value && !hasActiveKeyword.value) {
    feedView.value = 'SELECTION_THEME'
  }
  // 首屏商品列表立即加载，热词/历史/AI 推荐异步并行不阻塞首屏渲染
  void fetchCurrentPage(false)
  void loadHotKeywords()
  void loadSearchHistory()
  void loadAiRecommendations()
})
</script>

<style scoped lang="scss">
.sq-shell {
  :deep(.el-card__body) {
    padding: 14px 16px;
  }
}

.goods-grid {
  margin-top: 8px;
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 12px;

  @media (max-width: 1520px) {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }

  @media (max-width: 1120px) {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  @media (max-width: 760px) {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

.sq-empty-box {
  padding: 24px 16px;
  border-radius: 10px;
  border: 1px dashed var(--el-border-color-light);
  margin-top: 8px;
}

.sq-empty-desc {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  margin-bottom: 12px;
}

.sq-empty-actions {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  flex-wrap: wrap;
}

.load-more-bar {
  margin-top: 16px;
  padding: 10px 0;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.load-more-error {
  color: var(--el-color-danger);
}
</style>
