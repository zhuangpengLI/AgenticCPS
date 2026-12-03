import { computed, type Ref } from 'vue'
import {
  GOODS_SORT_TYPE_OPTIONS,
  type CpsGoodsSquareMetaRespVO,
  type CpsGoodsSquareSearchReqVO
} from '@/api/cps/goodsSquare'

export type DetectedInputType = 'keyword' | 'goods_id' | 'link_parse'

export interface DetectedInputInfo {
  type: DetectedInputType
  label: string
  searchField: 'title' | 'goods_id' | 'link'
}

const URL_OR_TPWD_PATTERN =
  /(https?:\/\/|taobao\.com|tmall\.com|jd\.com|yangkeduo\.com|pinduoduo\.com|vip\.com|douyin\.com|￥[A-Za-z0-9]{6,}￥|\$[A-Za-z0-9]{6,}\$|《[A-Za-z0-9]{6,}》|【.+】.*https?:\/\/)/i
const PURE_ID_PATTERN = /^\d{6,24}$/
const GOODS_SIGN_PATTERN = /^[A-Za-z0-9_-]{16,64}$/

/**
 * 智能识别搜索框输入内容（纯数字商品ID / 商品链接与淘口令 / 普通关键词）.
 */
export function detectSearchInput(raw: string): DetectedInputInfo {
  const text = (raw || '').trim()
  if (!text) {
    return { type: 'keyword', label: '关键词', searchField: 'title' }
  }
  if (URL_OR_TPWD_PATTERN.test(text)) {
    return { type: 'link_parse', label: '链接口令', searchField: 'link' }
  }
  if (PURE_ID_PATTERN.test(text) || (GOODS_SIGN_PATTERN.test(text) && /\d/.test(text) && /[A-Za-z]/.test(text))) {
    return { type: 'goods_id', label: '商品ID', searchField: 'goods_id' }
  }
  return { type: 'keyword', label: '关键词', searchField: 'title' }
}

/**
 * 能力矩阵驱动工具：集中控制某筛选/排序项在当前平台×供应商下是否真实支持、或属于当前页二次过滤.
 */
export function useSquareCapabilities(metaInfo: Ref<CpsGoodsSquareMetaRespVO | undefined>) {
  const supportedFilterSet = computed(() => {
    const keys = metaInfo.value?.supportedFilterKeys
    if (keys && keys.length > 0) {
      return new Set(keys)
    }
    // 当 meta 尚未加载完成时仅开放通用基础筛选，避免误暴露无效开关
    return new Set<string>(metaInfo.value ? [] : ['priceLowerLimit', 'priceUpperLimit', 'hasCoupon', 'categoryId'])
  })

  const pageLocalFilterSet = computed(() => {
    const keys = metaInfo.value?.pageLocalFilterKeys
    return new Set(keys || ['minCommissionAmount'])
  })

  const canUseFilter = (key: string): boolean => {
    return supportedFilterSet.value.has(key) || pageLocalFilterSet.value.has(key)
  }

  const isPageLocalFilter = (key: string): boolean => {
    return !supportedFilterSet.value.has(key) && pageLocalFilterSet.value.has(key)
  }

  const supportedSortOptions = computed(() => {
    const list = metaInfo.value?.sortOptions
    if (list && list.length > 0) {
      return list.map((item) => ({
        label: item.label,
        value: Number(item.value)
      }))
    }
    return GOODS_SORT_TYPE_OPTIONS.slice(0, 5)
  })

  const supportsImageSearch = computed(() => Boolean(metaInfo.value?.supportsImageSearch))
  const supportsSuperSearch = computed(() => Boolean(metaInfo.value?.supportsSuperSearch))
  const supportsVendorRanking = computed(() => Boolean(metaInfo.value?.supportsVendorRanking))
  const supportsPromotionLink = computed(() => metaInfo.value?.supportsPromotionLink !== false)

  const hasAnyPriceFilter = computed(
    () => canUseFilter('priceLowerLimit') || canUseFilter('priceUpperLimit')
  )
  const hasAnyCouponFilter = computed(
    () =>
      canUseFilter('hasCoupon') ||
      canUseFilter('couponAmountMin') ||
      canUseFilter('couponPriceUpperLimit') ||
      canUseFilter('couponExpireDays')
  )
  const hasAnyCommissionOrSalesFilter = computed(
    () =>
      canUseFilter('minCommissionRate') ||
      canUseFilter('minCommissionAmount') ||
      canUseFilter('minMonthSales') ||
      canUseFilter('hotRankMin')
  )

  const PROPERTY_TAG_DEFS: Array<{ key: keyof CpsGoodsSquareSearchReqVO; label: string }> = [
    { key: 'tmallOnly', label: '天猫' },
    { key: 'brandOnly', label: '品牌' },
    { key: 'haitaoOnly', label: '海淘' },
    { key: 'goldSellerOnly', label: '金牌卖家' },
    { key: 'tchaoshiOnly', label: '天猫超市' },
    { key: 'juhuasuanOnly', label: '聚划算' },
    { key: 'taoqianggouOnly', label: '淘抢购' },
    { key: 'inspectedGoodsOnly', label: '验货商品' },
    { key: 'freeshipRemoteDistrict', label: '偏远包邮' },
    { key: 'commercialOnly', label: '商单' },
    { key: 'preSaleOnly', label: '预告单' }
  ]

  const availablePropertyTags = computed(() =>
    PROPERTY_TAG_DEFS.filter((def) => canUseFilter(String(def.key)))
  )

  const hasAnyAdvancedFilter = computed(
    () =>
      hasAnyCouponFilter.value ||
      hasAnyCommissionOrSalesFilter.value ||
      canUseFilter('shopType') ||
      canUseFilter('goodsPerformance') ||
      availablePropertyTags.value.length > 0
  )

  /**
   * 切换平台/供应商后，自动清理当前能力矩阵不再支持的筛选字段，防止无效参数残留.
   */
  const pruneUnsupportedFilters = (params: CpsGoodsSquareSearchReqVO) => {
    const check = (key: string) => canUseFilter(key)
    if (!check('priceLowerLimit')) params.priceLowerLimit = undefined
    if (!check('priceUpperLimit')) params.priceUpperLimit = undefined
    if (!check('hasCoupon')) params.hasCoupon = undefined
    if (!check('minCommissionRate')) params.minCommissionRate = undefined
    if (!check('minCommissionAmount')) params.minCommissionAmount = undefined
    if (!check('minMonthSales')) params.minMonthSales = undefined
    if (!check('couponAmountMin')) params.couponAmountMin = undefined
    if (!check('couponPriceUpperLimit')) params.couponPriceUpperLimit = undefined
    if (!check('hotRankMin')) params.hotRankMin = undefined
    if (!check('couponExpireDays')) params.couponExpireDays = undefined
    if (!check('shopType')) params.shopType = undefined
    if (!check('goodsPerformance')) params.goodsPerformance = undefined
    for (const def of PROPERTY_TAG_DEFS) {
      if (!check(String(def.key))) {
        ;(params as Record<string, any>)[def.key] = undefined
      }
    }
    const validSorts = new Set(supportedSortOptions.value.map((s) => s.value))
    if (params.sortType !== undefined && !validSorts.has(params.sortType)) {
      params.sortType = 0
    }
  }

  return {
    supportedFilterSet,
    pageLocalFilterSet,
    canUseFilter,
    isPageLocalFilter,
    supportedSortOptions,
    supportsImageSearch,
    supportsSuperSearch,
    supportsVendorRanking,
    supportsPromotionLink,
    hasAnyPriceFilter,
    hasAnyCouponFilter,
    hasAnyCommissionOrSalesFilter,
    availablePropertyTags,
    hasAnyAdvancedFilter,
    pruneUnsupportedFilters
  }
}
