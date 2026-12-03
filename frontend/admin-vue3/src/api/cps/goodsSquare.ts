import request from '@/config/axios'
import type { CpsGoodsPriceTrendVO } from './selectionTheme'

export interface CpsGoodsSquareSearchReqVO {
  keyword?: string
  searchMode?: string
  searchField?: string
  imageBase64?: string
  goodsSign?: string
  platformCode?: string
  vendorCode?: string
  pageNo: number
  pageId?: string
  pageSize: number
  priceLowerLimit?: number
  priceUpperLimit?: number
  sortType?: number
  hasCoupon?: number
  channelCode?: string
  categoryId?: string
  subCategoryId?: string
  categoryName?: string
  minCommissionRate?: number
  minCommissionAmount?: number
  minMonthSales?: number
  couponAmountMin?: number
  couponPriceUpperLimit?: number
  hotRankMin?: number
  couponExpireDays?: number
  tmallOnly?: boolean
  brandOnly?: boolean
  haitaoOnly?: boolean
  goldSellerOnly?: boolean
  tchaoshiOnly?: boolean
  juhuasuanOnly?: boolean
  taoqianggouOnly?: boolean
  inspectedGoodsOnly?: boolean
  freeshipRemoteDistrict?: boolean
  shopType?: string
  goodsPerformance?: string
  commercialOnly?: boolean
  preSaleOnly?: boolean
  activityTag?: string
}

export interface CpsGoodsSquareGoodsVO {
  goodsId: string
  platformCode: string
  vendorCode?: string
  title: string
  mainPic?: string
  originalPrice?: number
  actualPrice?: number
  couponPrice?: number
  couponConditions?: number
  couponTotalNum?: number
  couponRemainNum?: number
  couponReceiveNum?: number
  commissionRate?: number
  commissionAmount?: number
  monthSales?: number
  shopName?: string
  itemLink?: string
  brandName?: string
  goodsSign?: string
  source?: string
  activityTag?: string
  categoryName?: string
  couponStartTime?: string
  couponEndTime?: string
  rankTag?: string
  sellingPoint?: string
}

export interface CpsGoodsSquareSearchRespVO {
  list: CpsGoodsSquareGoodsVO[]
  total: number
  nextPageId?: string
  pageNo: number
  pageSize: number
  requestedVendorCode?: string
  actualVendorCode?: string
  routeMode?: 'STRICT' | 'AUTO' | 'LOCAL_THEME' | string
  fallbackUsed?: boolean
  fallbackReason?: string
  sourceType?: string
  sourceLabel?: string
  sourceDetail?: string
  emptyReasonCode?: 'NO_MATCH' | 'VENDOR_NOT_CONFIGURED' | 'PERMISSION_DENIED' | 'UPSTREAM_ERROR' | 'KEYWORD_REQUIRED' | string
  appliedFilters?: string[]
  ignoredFilters?: string[]
  pageLocalAppliedFilters?: string[]
}

export interface CpsGoodsSquareInitialFeedReqVO {
  platformCode?: string
  vendorCode?: string
  feedStrategy?: 'AUTO' | 'SELECTION_THEME' | 'VENDOR_FEED' | 'SEED_KEYWORD' | string
  themeCode?: string
  channelCode?: string
  categoryId?: string
  subCategoryId?: string
  categoryName?: string
  sortType?: number
  pageNo: number
  pageId?: string
  pageSize: number
  priceLowerLimit?: number
  priceUpperLimit?: number
  hasCoupon?: number
  minCommissionRate?: number
  minCommissionAmount?: number
  minMonthSales?: number
  couponAmountMin?: number
  couponPriceUpperLimit?: number
  tmallOnly?: boolean
  brandOnly?: boolean
  shopType?: string
  goodsPerformance?: string
}

export interface CpsGoodsSearchHistoryRespVO {
  id: number
  platformCode: string
  vendorCode?: string
  keyword: string
  searchMode?: string
  searchField?: string
  resultCount?: number
  searchCount?: number
  hasClickOrTransfer?: boolean
  lastSearchTime?: string
}

export interface CpsPlatformSearchConfigVO {
  platformCode: string
  defaultInitialStrategy?: string
  defaultThemeCode?: string
  defaultVendorChannel?: string
  defaultSeedKeywords?: string[]
  defaultHotKeywords?: string[]
  defaultCategories?: CpsGoodsSquareMetaItemVO[]
  status?: number
}

export interface AiRecommendedKeyword {
  keyword: string
  reasonTag?: string
  reasonDesc?: string
  confidence?: number
}

export interface AiRecommendedFilterPreset {
  title: string
  reasonDesc?: string
  filters: Record<string, any>
  summaryTags?: string[]
}

export interface CpsGoodsSquareAiRecommendRespVO {
  platformCode: string
  vendorCode?: string
  source: 'ai' | 'rule_fallback' | string
  degradedReason?: string
  generatedAt?: string
  recommendedKeywords: AiRecommendedKeyword[]
  recommendedFilterPresets: AiRecommendedFilterPreset[]
}

export interface CpsGoodsSquareLinkReqVO {
  platformCode: string
  goodsId: string
  goodsSign?: string
  adzoneId?: string
  vendorCode?: string
  title?: string
  originalContent?: string
}

export interface CpsGoodsSquareLinkRespVO {
  linkStatus: 'SUCCESS' | 'FAILED'
  linkMessage?: string
  transferRecordId?: number
  adzoneId?: string
  shortUrl?: string
  longUrl?: string
  tpwd?: string
  mobileUrl?: string
  actualPrice?: number
  commissionRate?: number
  commissionAmount?: number
  couponInfo?: string
  promotionContent?: string
  requestedVendorCode?: string
  actualVendorCode?: string
  routeMode?: string
  fallbackUsed?: boolean
  fallbackReason?: string
  attributedMemberId?: number
  attributedMemberNickname?: string
}

export interface CpsGoodsSquareMetaItemVO {
  value: string
  label: string
  tag?: string
  imageUrl?: string
  description?: string
  parentId?: string
  level?: number
  queryType?: 'cid' | 'subcid' | 'keyword' | string
  groupName?: string
  children?: CpsGoodsSquareMetaItemVO[]
}

export interface CpsGoodsSquareMetaRespVO {
  platformCode: string
  vendorCode: string
  metaSource: string
  usingVendorMeta: boolean
  taobaoSelectionSupported: boolean
  supportsPromotionLink?: boolean
  supportsImageSearch?: boolean
  supportsVendorRanking?: boolean
  supportsSuggestions?: boolean
  supportsHotKeywords?: boolean
  supportsSuperSearch?: boolean
  hotKeywordsSource?: string
  categoriesSource?: string
  suggestionsSource?: string
  rankingSource?: string
  usingDefaultHotKeywords?: boolean
  usingDefaultCategories?: boolean
  capabilityDesc?: string
  supportedSearchModes?: string[]
  supportedFilterKeys?: string[]
  pageLocalFilterKeys?: string[]
  initialFeedStrategies?: CpsGoodsSquareMetaItemVO[]
  defaultInitialStrategy?: string
  activities: CpsGoodsSquareMetaItemVO[]
  hotKeywords: CpsGoodsSquareMetaItemVO[]
  categories: CpsGoodsSquareMetaItemVO[]
  sortOptions: CpsGoodsSquareMetaItemVO[]
  filterOptions: CpsGoodsSquareMetaItemVO[]
}

export interface CpsGoodsExternalHistoryTrendPointVO {
  date: string
  dailySales?: number
  commissionRate?: number
  actualPrice?: number
  couponPrice?: number
}

export interface CpsGoodsExternalHistoryBestStatVO {
  title: string
  day?: string
  actualPrice?: number
  couponPrice?: number
  commissionRate?: number
  dailySales?: string
  sourceCount?: number
  tag?: string
}

export interface CpsGoodsExternalHistoryPromotionVO {
  date?: string
  week?: string
  actualPrice?: number
  couponPrice?: number
  commissionRate?: number
  commissionAmount?: number
  dailySales?: number
  monthSales?: number
  content?: string
  channelCounts?: Record<string, number>
}

export interface CpsGoodsExternalHistoryRespVO {
  enabled: boolean
  supported: boolean
  available: boolean
  providerCode?: string
  providerName?: string
  platformCode?: string
  goodsId?: string
  fromCache?: boolean
  cachedAt?: string
  degradedMessage?: string
  trendList: CpsGoodsExternalHistoryTrendPointVO[]
  bestStatList: CpsGoodsExternalHistoryBestStatVO[]
  promotionList: CpsGoodsExternalHistoryPromotionVO[]
}

export const GOODS_SORT_TYPE_OPTIONS = [
  { label: '综合', value: 0 },
  { label: '月热销', value: 1 },
  { label: '券后价升序', value: 2 },
  { label: '券后价降序', value: 3 },
  { label: '佣金比例', value: 4 },
  { label: '领券量', value: 5 },
  { label: '最新上架', value: 6 }
]

export const CpsGoodsSquareApi = {
  getMeta: (params: { platformCode?: string; vendorCode?: string }) =>
    request.get<CpsGoodsSquareMetaRespVO>({ url: '/cps/goods-square/meta', params }),

  getInitialFeed: (params: CpsGoodsSquareInitialFeedReqVO) =>
    request.get<CpsGoodsSquareSearchRespVO>({ url: '/cps/goods-square/initial-feed', params }),

  getHotKeywords: (params: { platformCode?: string; vendorCode?: string; type?: number }) =>
    request.get<CpsGoodsSquareMetaItemVO[]>({ url: '/cps/goods-square/hot-keywords', params }),

  listSearchHistory: (params?: { platformCode?: string; limit?: number }) =>
    request.get<CpsGoodsSearchHistoryRespVO[]>({ url: '/cps/goods-square/search-history', params }),

  deleteSearchHistory: (id: number) =>
    request.delete<boolean>({ url: `/cps/goods-square/search-history/${id}` }),

  clearSearchHistory: (params?: { platformCode?: string }) =>
    request.delete<boolean>({ url: '/cps/goods-square/search-history/clear', params }),

  getAiRecommendations: (params: { platformCode?: string; vendorCode?: string }) =>
    request.get<CpsGoodsSquareAiRecommendRespVO>({
      url: '/cps/goods-square/ai-recommendations',
      params
    }),

  getPlatformSearchConfig: (platformCode: string) =>
    request.get<CpsPlatformSearchConfigVO>({
      url: '/cps/goods-square/platform-search-config',
      params: { platformCode }
    }),

  savePlatformSearchConfig: (data: CpsPlatformSearchConfigVO) =>
    request.put<CpsPlatformSearchConfigVO>({
      url: '/cps/goods-square/platform-search-config',
      data
    }),

  suggestKeywords: (params: {
    platformCode?: string
    vendorCode?: string
    keyword: string
    type?: number
  }) => request.get<CpsGoodsSquareMetaItemVO[]>({ url: '/cps/goods-square/suggestions', params }),

  getVendorGoods: (params: {
    sourceCode: string
    platformCode?: string
    vendorCode?: string
    pageSize?: number
  }) => request.get<CpsGoodsSquareSearchRespVO>({ url: '/cps/goods-square/vendor-goods', params }),

  getSelectionThemeGoods: (
    params: { themeCode: string; pageNo: number; pageSize: number } & Partial<CpsGoodsSquareSearchReqVO>
  ) =>
    request.get<CpsGoodsSquareSearchRespVO>({
      url: '/cps/goods-square/selection-theme-goods',
      params
    }),

  searchGoods: (params: CpsGoodsSquareSearchReqVO) =>
    request.get<CpsGoodsSquareSearchRespVO>({ url: '/cps/goods-square/search', params }),

  searchByImage: (data: CpsGoodsSquareSearchReqVO) =>
    request.post<CpsGoodsSquareSearchRespVO>({ url: '/cps/goods-square/search-by-image', data }),

  generateLink: (data: CpsGoodsSquareLinkReqVO) =>
    request.post<CpsGoodsSquareLinkRespVO>({
      url: '/cps/goods-square/link',
      data: {
        platformCode: data.platformCode,
        goodsId: data.goodsId,
        goodsSign: data.goodsSign,
        adzoneId: data.adzoneId,
        vendorCode: data.vendorCode,
        title: data.title,
        originalContent: data.originalContent
      }
    }),

  getPriceTrend: (params: { selectionItemId?: number; platformCode?: string; goodsId?: string }) =>
    request.get<CpsGoodsPriceTrendVO>({ url: '/cps/goods-square/price-trend', params }),

  getExternalHistory: (params: { platformCode: string; goodsId: string; forceRefresh?: boolean }) =>
    request.get<CpsGoodsExternalHistoryRespVO>({ url: '/cps/goods-square/external-history', params })
}
