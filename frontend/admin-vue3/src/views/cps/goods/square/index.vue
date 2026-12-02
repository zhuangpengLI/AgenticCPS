<template>
  <ContentWrap class="qlist-shell">
    <div class="qlist-hero">
      <div class="brand-line">
        <span class="brand-main">返利商品广场</span>
        <span class="brand-sub">精选货源 · 主题选品 · 一键转链</span>
      </div>
      <div class="qlist-search">
        <el-input
          v-model="queryParams.keyword"
          size="large"
          :placeholder="searchPlaceholder"
          clearable
          @input="handleKeywordInput"
          @keyup.enter="handleSearch"
        >
          <template #append>
            <div class="search-actions">
              <el-upload
                class="image-search-upload"
                :show-file-list="false"
                :auto-upload="false"
                :disabled="!canImageSearch"
                :on-change="handleImageFileChange"
                accept="image/png,image/jpeg,image/webp"
              >
                <el-tooltip
                  :content="canImageSearch ? '图片搜商品' : '当前平台/供应商不支持图片搜商品（仅淘宝大淘客支持）'"
                  placement="top"
                >
                  <el-button
                    class="search-action-btn"
                    :disabled="!canImageSearch"
                    :loading="imageSearchLoading"
                  >
                    <Icon icon="ep:picture" />
                  </el-button>
                </el-tooltip>
              </el-upload>
              <span class="search-action-divider"></span>
              <el-tooltip content="搜索" placement="top">
                <el-button
                  class="search-action-btn search-submit-btn"
                  :loading="loading"
                  @click="handleSearch"
                >
                  <Icon icon="ep:search" />
                </el-button>
              </el-tooltip>
            </div>
          </template>
        </el-input>
      </div>
    </div>

    <div class="search-platform-bar">
      <el-radio-group
        v-model="queryParams.platformCode"
        class="search-platform-tabs"
        @change="handlePlatformChange"
      >
        <el-radio-button
          v-for="item in platformOptions"
          :key="item.platformCode"
          :label="item.platformCode"
        >
          {{ platformLabel(item.platformCode) }}
        </el-radio-button>
      </el-radio-group>
      <div class="search-mode-group">
        <el-radio-group v-model="queryParams.searchField" @change="handleSearchModeChange">
          <el-radio-button
            v-for="item in SEARCH_FIELD_OPTIONS"
            :key="item.value"
            :label="item.value"
          >
            {{ item.label }}
          </el-radio-button>
        </el-radio-group>
        <el-select
          v-model="queryParams.vendorCode"
          class="vendor-select"
          clearable
          filterable
          :loading="vendorLoading"
          placeholder="自动路由（平台默认）"
          @change="handleVendorChange"
        >
          <el-option label="自动路由（平台默认）" value="" />
          <el-option
            v-for="item in vendorOptions"
            :key="item.vendorCode"
            :label="item.vendorName || vendorLabel(item.vendorCode)"
            :value="item.vendorCode"
          />
        </el-select>
      </div>
    </div>

    <div v-if="searchSuggestionOptions.length > 0" class="suggestion-row">
      <span class="suggestion-label">联想词</span>
      <el-tag
        v-for="item in searchSuggestionOptions"
        :key="item.value"
        class="clickable-tag"
        effect="plain"
        @click="selectKeyword(item.label)"
      >
        {{ item.label }}
        <span v-if="item.description" class="suggestion-desc">{{ item.description }}</span>
      </el-tag>
    </div>

    <div v-if="activeFilterChips.length > 0" class="active-filter-row">
      <span class="active-filter-label">当前条件</span>
      <el-tag
        v-for="item in activeFilterChips"
        :key="item.key"
        closable
        effect="plain"
        @close="clearFilterChip(item.key)"
      >
        {{ item.label }}
      </el-tag>
    </div>

    <div class="selection-panel" v-loading="metaLoading">
      <div class="selection-card topic-card">
        <span class="selection-label">
          <Icon icon="ep:collection-tag" />
          选品库主题
        </span>
        <el-select
          v-model="selectedThemeCode"
          class="topic-select"
          placeholder="选择主题进行筛选"
          clearable
          filterable
          @change="handleThemeSelect"
        >
          <el-option
            v-for="item in goodsSquareThemeOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
        <div v-if="goodsSquareThemeOptions.length > 0" class="topic-chips">
          <el-tag
            class="clickable-tag"
            :type="!queryParams.activityTag ? 'primary' : 'info'"
            :effect="!queryParams.activityTag ? 'dark' : 'plain'"
            @click="clearThemeSelect"
          >
            全部
          </el-tag>
          <el-tag
            v-for="item in visibleThemeOptions"
            :key="item.value"
            class="clickable-tag"
            :type="queryParams.activityTag === item.value ? 'danger' : 'info'"
            :effect="queryParams.activityTag === item.value ? 'dark' : 'plain'"
            @click="selectTopic(item.value, item.label)"
          >
            {{ item.label }}
          </el-tag>
        </div>
        <el-button
          v-if="queryParams.activityTag && isSelectionThemeCode(queryParams.activityTag)"
          size="small"
          text
          type="danger"
          class="clear-theme-btn"
          @click="clearThemeSelect"
        >
          <Icon icon="ep:circle-close" class="mr-3px" />
          清除主题
        </el-button>
      </div>
      <div class="selection-card category-card">
        <span class="selection-label">热门分类</span>
        <el-button
          v-for="item in categorySegmentOptions"
          :key="item.value"
          :type="queryParams.categoryId === item.value ? 'primary' : 'default'"
          size="small"
          plain
          @click="selectCategory(String(item.value))"
        >
          {{ item.label }}
        </el-button>
      </div>
      <div class="selection-card ranking-card">
        <span class="selection-label">{{ metaInfo?.supportsVendorRanking ? '榜单与筛选' : '快捷筛选' }}</span>
        <el-tag
          v-for="item in visibleRankingOptions"
          :key="item.value"
          class="clickable-tag"
          :type="queryParams.activityTag === item.value || queryParams.activityTag === item.sourceCode ? 'warning' : 'info'"
          effect="plain"
          @click="selectRanking(item)"
        >
          {{ item.label }}
        </el-tag>
      </div>
      <div v-if="displayHotKeywords.length > 0" class="selection-card keyword-card">
        <span class="selection-label">热词</span>
        <div class="keyword-tags">
          <el-tag
            v-for="item in visibleHotKeywords"
            :key="item.value"
            class="clickable-tag"
            :type="queryParams.keyword === item.label ? 'success' : 'info'"
            effect="plain"
            @click="selectKeyword(item.label)"
          >
            {{ item.label }}
          </el-tag>
        </div>
        <el-button text size="small" type="primary" class="rotate-hot-btn" @click="rotateHotKeywords">
          <Icon icon="ep:refresh" class="mr-3px" />
          换一批
        </el-button>
      </div>
      <div class="selection-card sort-card">
        <span class="selection-label">排序</span>
        <el-radio-group v-model="queryParams.sortType" @change="handleSearch">
          <el-radio-button
            v-for="item in GOODS_SORT_TYPE_OPTIONS"
            :key="item.value"
            :label="item.value"
          >
            {{ item.label }}
          </el-radio-button>
        </el-radio-group>
      </div>
    </div>

    <div class="advanced-toggle-row">
      <el-button text type="primary" @click="showAdvancedFilter = !showAdvancedFilter">
        <Icon :icon="showAdvancedFilter ? 'ep:arrow-up' : 'ep:arrow-down'" class="mr-5px" />
        {{ showAdvancedFilter ? '收起筛选' : '高级筛选' }}
      </el-button>
      <span class="advanced-toggle-hint">价格区间、佣金比例、销量与多维条件组合筛选</span>
    </div>

    <el-collapse-transition>
      <div v-show="showAdvancedFilter" class="advanced-filter">
        <el-form :model="queryParams" label-width="96px">
          <el-row :gutter="12">
            <el-col :xs="24" :sm="12" :lg="4">
              <el-form-item label="最低价">
                <el-input-number v-model="queryParams.priceLowerLimit" :min="0" :precision="2" class="w-full" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12" :lg="4">
              <el-form-item label="最高价">
                <el-input-number v-model="queryParams.priceUpperLimit" :min="0" :precision="2" class="w-full" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12" :lg="4">
              <el-form-item label="最低佣金率">
                <el-input-number v-model="queryParams.minCommissionRate" :min="0" :precision="2" class="w-full" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12" :lg="4">
              <el-form-item label="最低销量">
                <el-input-number v-model="queryParams.minMonthSales" :min="0" :precision="0" class="w-full" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12" :lg="4">
              <el-form-item label="最低券额">
                <el-input-number v-model="queryParams.couponAmountMin" :min="0" :precision="2" class="w-full" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12" :lg="4">
              <el-form-item label="最高券额">
                <el-input-number v-model="queryParams.couponPriceUpperLimit" :min="0" :precision="2" class="w-full" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12" :lg="4">
              <el-form-item label="热销排名≥">
                <el-input-number v-model="queryParams.hotRankMin" :min="0" :precision="0" class="w-full" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12" :lg="4">
              <el-form-item label="券到期≤">
                <el-input-number v-model="queryParams.couponExpireDays" :min="0" :precision="0" class="w-full" />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12" :lg="4">
              <el-form-item label="店铺类型">
                <el-select v-model="queryParams.shopType" clearable class="w-full" @change="handleShopTypeChange">
                  <el-option label="淘宝" value="taobao" />
                  <el-option label="天猫" value="tmall" />
                  <el-option label="天猫超市" value="tchaoshi" />
                  <el-option label="金牌卖家" value="gold" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12" :lg="4">
              <el-form-item label="商品表现">
                <el-select
                  v-model="queryParams.goodsPerformance"
                  clearable
                  class="w-full"
                  @change="handleGoodsPerformanceChange"
                >
                  <el-option label="今日热销" value="daily" />
                  <el-option label="近2小时热销" value="two_hours" />
                  <el-option label="推广人数" value="promoter" />
                  <el-option label="推广社群数" value="community" />
                  <el-option label="领券量" value="coupon" />
                  <el-option label="最新上架" value="new" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="24" :lg="24" class="property-filter-col">
              <el-form-item label="商品属性">
                <div class="switch-group property-switch-group">
                  <el-switch v-model="queryParams.commercialOnly" active-text="商单" @change="handleSearch" />
                  <el-switch v-model="queryParams.preSaleOnly" active-text="预告" @change="handleSearch" />
                  <el-switch v-model="queryParams.tmallOnly" active-text="天猫" @change="handleSearch" />
                  <el-switch v-model="queryParams.brandOnly" active-text="品牌" @change="handleSearch" />
                  <el-switch v-model="queryParams.haitaoOnly" active-text="海淘" @change="handleSearch" />
                  <el-switch v-model="queryParams.goldSellerOnly" active-text="金牌" @change="handleSearch" />
                  <el-switch v-model="queryParams.tchaoshiOnly" active-text="天猫超市" @change="handleSearch" />
                  <el-switch v-model="queryParams.juhuasuanOnly" active-text="聚划算" @change="handleSearch" />
                  <el-switch v-model="queryParams.taoqianggouOnly" active-text="淘抢购" @change="handleSearch" />
                  <el-switch v-model="queryParams.inspectedGoodsOnly" active-text="验货" @change="handleSearch" />
                  <el-switch
                    v-model="queryParams.freeshipRemoteDistrict"
                    active-text="偏远包邮"
                    @change="handleSearch"
                  />
                </div>
              </el-form-item>
            </el-col>
          </el-row>
          <div class="quick-filter-row">
            <el-checkbox :model-value="queryParams.hasCoupon === 1" @change="handleCouponOnlyChange">
              只看有券
            </el-checkbox>
            <el-button @click="loadTopKeywords">
              <Icon icon="ep:refresh-right" class="mr-5px" /> 热搜
            </el-button>
            <el-button @click="handleReset">
              <Icon icon="ep:refresh" class="mr-5px" /> 重置
            </el-button>
          </div>
        </el-form>
      </div>
    </el-collapse-transition>

    <div class="results-toolbar">
      <div class="result-summary">
        <b>{{ resultSummaryText }}</b>
        <span>{{ routeExecutionSummaryText }}</span>
      </div>
      <div class="result-actions">
        <el-button @click="loadTopKeywords">
          <Icon icon="ep:refresh-right" class="mr-5px" /> 换一批热搜
        </el-button>
        <el-button @click="handleReset">
          <Icon icon="ep:refresh" class="mr-5px" /> 重置
        </el-button>
      </div>
    </div>

    <el-alert
      v-if="!loading && goodsList.length === 0 && emptyReasonText"
      class="mb-12px"
      type="warning"
      :title="`上游接口未返回商品：${emptyReasonText}`"
      show-icon
      :closable="false"
    />
    <el-empty
      v-if="!loading && goodsList.length === 0"
      :description="emptyReasonText ? `暂无商品（${emptyReasonText}）` : '暂无商品'"
    />
    <div v-else v-loading="loading" class="goods-grid">
      <div v-for="item in goodsList" :key="`${item.platformCode}:${item.goodsId}`" class="goods-card">
        <button
          type="button"
          class="goods-image detail-entry"
          @click="openGoodsDetail(item)"
        >
          <el-image v-if="item.mainPic" :src="item.mainPic" fit="cover" lazy />
          <div v-else class="goods-image-placeholder">{{ platformLabel(item.platformCode) }}</div>
          <div class="image-tags">
            <el-tag size="small" type="danger" effect="dark">{{ platformLabel(item.platformCode) }}</el-tag>
            <el-tag v-if="item.rankTag" size="small" type="warning" effect="dark">{{ item.rankTag }}</el-tag>
          </div>
        </button>
        <div class="goods-body">
          <div class="goods-title">{{ item.title || '-' }}</div>
          <div v-if="item.sellingPoint" class="selling-point">{{ item.sellingPoint }}</div>
          <div class="tag-row">
            <el-tag v-if="item.activityTag" size="small" type="success" effect="plain">
              {{ item.activityTag }}
            </el-tag>
            <el-tag v-if="item.categoryName" size="small" effect="plain">{{ item.categoryName }}</el-tag>
            <el-tag v-if="item.source" size="small" effect="plain">{{ item.source }}</el-tag>
          </div>
          <div class="price-row">
            <div>
              <div class="meta-label">券后价</div>
              <div class="price-main">{{ formatMoney(item.actualPrice) }}</div>
            </div>
            <div>
              <div class="meta-label">预估佣金</div>
              <div class="commission-main">{{ formatMoney(item.commissionAmount) }}</div>
            </div>
          </div>
          <div class="metrics-grid">
            <div>
              <span>券</span>
              <b>{{ formatMoney(item.couponPrice) }}</b>
            </div>
            <div>
              <span>佣金率</span>
              <b>{{ formatPercent(item.commissionRate) }}</b>
            </div>
            <div>
              <span>销量</span>
              <b>{{ formatCount(item.monthSales) }}</b>
            </div>
            <div>
              <span>供应商</span>
              <b>{{ vendorLabel(effectiveVendorCode(item)) }}</b>
            </div>
          </div>
          <div class="shop-line">
            <Icon icon="ep:shop" />
            <span>{{ item.shopName || item.brandName || '未知店铺' }}</span>
          </div>
          <div v-if="item.couponEndTime" class="coupon-time">券有效期至 {{ item.couponEndTime }}</div>
          <div class="card-actions">
            <el-tooltip content="打开原始链接" placement="top">
              <el-button :disabled="!item.itemLink" @click="openOriginalLink(item.itemLink)">
                <Icon icon="ep:link" />
              </el-button>
            </el-tooltip>
            <el-tooltip
              :content="canGenerateLinkForCard ? '生成推广链接' : '当前指定供应商不支持直接转链，请切回自动路由或更换供应商'"
              placement="top"
            >
              <el-button
                type="primary"
                :disabled="!canGenerateLinkForCard"
                @click="openLinkDialog(item)"
              >
                <Icon icon="ep:connection" class="mr-5px" /> 转链
              </el-button>
            </el-tooltip>
          </div>
        </div>
      </div>
    </div>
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
  GOODS_SORT_TYPE_OPTIONS,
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

defineOptions({ name: 'CpsGoodsSquare' })

const message = useMessage()
const { copy } = useClipboard()
const route = useRoute()
const router = useRouter()
const goodsSquareDetailCacheKey = 'cps:goods-square:detail'

const loading = ref(false)
const loadingMore = ref(false)
const hasMore = ref(false)
const loadMoreError = ref(false)
const nextPageId = ref<string | undefined>(undefined)
const pagingMode = ref<'search' | 'theme' | 'vendor_goods' | 'image'>('search')
const loadMoreTriggerRef = ref<HTMLElement | null>(null)
const metaLoading = ref(false)
const vendorLoading = ref(false)
const adzoneLoading = ref(false)
const imageSearchLoading = ref(false)
const showAdvancedFilter = ref(false)
const goodsList = ref<CpsGoodsSquareGoodsVO[]>([])
const total = ref(0)
const metaInfo = ref<CpsGoodsSquareMetaRespVO>()
const platformOptions = ref<CpsPlatformVO[]>([])
const vendorOptions = ref<CpsApiVendorVO[]>([])
const adzoneOptions = ref<CpsAdzoneVO[]>([])
const hotKeywordOptions = ref<CpsGoodsSquareMetaItemVO[]>([])
const searchSuggestionOptions = ref<CpsGoodsSquareMetaItemVO[]>([])
const goodsSquareThemeOptions = ref<CpsGoodsSquareMetaItemVO[]>([])
const selectedThemeCode = ref('')
const visibleThemeOptions = computed(() => goodsSquareThemeOptions.value.slice(0, 8))
const hotKeywordPage = ref(0)
const lastSearchMeta = ref<{
  platformCode?: string
  requestedVendorCode?: string
  actualVendorCode?: string
  routeMode?: string
  fallbackUsed?: boolean
  fallbackReason?: string
}>()
let requestSeq = 0
let suggestionSeq = 0
const visibleHotKeywords = computed(() => {
  const all = displayHotKeywords.value
  if (!all.length) return []
  const pageSize = 12
  if (all.length <= pageSize) {
    return all
  }
  const start = (hotKeywordPage.value * pageSize) % all.length
  const end = start + pageSize
  if (end <= all.length) {
    return all.slice(start, end)
  }
  return [...all.slice(start), ...all.slice(0, end - all.length)]
})
const rotateHotKeywords = () => {
  if (displayHotKeywords.value.length <= 12) return
  hotKeywordPage.value++
}
let suggestionTimer: ReturnType<typeof setTimeout> | undefined

const routeText = (value: unknown) => {
  if (Array.isArray(value)) {
    return value[0] as string | undefined
  }
  return value as string | undefined
}

const SEARCHABLE_PLATFORM_CODES = new Set(['taobao', 'jd', 'pdd', 'douyin', 'vip'])

const initialPlatformCode = routeText(route.query.platformCode)
const queryParams = reactive<CpsGoodsSquareSearchReqVO>({
  keyword: routeText(route.query.keyword) || '今日精选',
  platformCode:
    initialPlatformCode && SEARCHABLE_PLATFORM_CODES.has(initialPlatformCode)
      ? initialPlatformCode
      : 'taobao',
  vendorCode: undefined,
  pageNo: 1,
  pageSize: 20,
  sortType: 0,
  searchField: 'title',
  hasCoupon: undefined,
  categoryId: '0',
  channelCode: routeText(route.query.activityTag),
  activityTag: routeText(route.query.activityTag)
})

const headlineKeywords = [
  { label: '高佣肉单精选集', icon: 'ep:money', tone: 'danger' },
  { label: '佣金补贴', icon: 'ep:coin', tone: 'warning' },
  { label: '爆款早餐', icon: 'ep:hot-water', tone: 'danger' },
  { label: '社群热推风扇', icon: 'ep:promotion', tone: 'default' },
  { label: '夏季清凉内裤', icon: 'ep:sunny', tone: 'success' }
]

const SEARCH_FIELD_OPTIONS = [
  { label: '标题搜索', value: 'title', placeholder: '输入商品名、宝贝标题或运营关键词' },
  { label: '商品ID', value: 'goods_id', placeholder: '输入商品 ID / 加密 ID / goodsSign' },
  { label: '链接口令', value: 'link', placeholder: '粘贴商品链接、淘口令或活动链接' }
]

const rankingOptions = [
  { value: 'top', label: '爆品榜单', sortType: 0, keyword: '爆款', sourceCode: 'RANKING', vendorOnly: true },
  { value: 'two-hour-hot', label: '实时热销榜', sortType: 1, keyword: '热销', sourceCode: 'HOT_SALE_RANK', vendorOnly: true },
  { value: 'must-promote', label: '高佣优选', sortType: 4, keyword: '高佣', vendorOnly: false },
  { value: 'day-hot', label: '销量优选', sortType: 1, keyword: '销量', vendorOnly: false },
  { value: 'new-potential', label: '新品优选', sortType: 6, keyword: '新品', vendorOnly: false },
  { value: 'hot-push', label: '领券优选', sortType: 5, keyword: '领券', vendorOnly: false }
]

const visibleRankingOptions = computed(() => {
  if (metaInfo.value?.supportsVendorRanking) {
    return rankingOptions
  }
  return rankingOptions.filter((item) => !item.vendorOnly)
})

const canImageSearch = computed(() => {
  if (metaInfo.value && metaInfo.value.supportsImageSearch !== undefined) {
    return Boolean(metaInfo.value.supportsImageSearch)
  }
  return queryParams.platformCode === 'taobao' && (!queryParams.vendorCode || queryParams.vendorCode === 'dataoke')
})

const canGenerateLinkForCard = computed(() => {
  if (!queryParams.vendorCode) {
    return true
  }
  if (metaInfo.value && metaInfo.value.supportsPromotionLink === false) {
    return false
  }
  return true
})

const linkVisible = ref(false)
const linkLoading = ref(false)
const selectedGoods = ref<CpsGoodsSquareGoodsVO>()
const linkResult = ref<CpsGoodsSquareLinkRespVO>()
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

const fallbackPlatformOptions: CpsPlatformVO[] = [
  { id: 0, platformCode: 'taobao', platformName: '淘宝', status: 1, createTime: new Date() },
  { id: 0, platformCode: 'jd', platformName: '京东', status: 1, createTime: new Date() },
  { id: 0, platformCode: 'pdd', platformName: '拼多多', status: 1, createTime: new Date() },
  { id: 0, platformCode: 'douyin', platformName: '抖音', status: 1, createTime: new Date() },
  { id: 0, platformCode: 'vip', platformName: '唯品会', status: 1, createTime: new Date() }
]

const searchPlaceholder = computed(() => {
  return (
    SEARCH_FIELD_OPTIONS.find((item) => item.value === queryParams.searchField)?.placeholder ||
    '请输入关键词/商品加密ID/商品链接'
  )
})
const defaultCategories = [
  { value: '0', label: '全部' },
  { value: '美食', label: '美食' },
  { value: '居家日用', label: '居家日用' },
  { value: '女装', label: '女装' },
  { value: '美妆', label: '美妆' },
  { value: '数码家电', label: '数码家电' },
  { value: '鞋品', label: '鞋品' },
  { value: '男装', label: '男装' },
  { value: '内衣', label: '内衣' },
  { value: '母婴', label: '母婴' },
  { value: '配饰', label: '配饰' },
  { value: '箱包', label: '箱包' },
  { value: '户外运动', label: '户外运动' }
]

const categorySegmentOptions = computed(() => {
  if (metaInfo.value?.categories && metaInfo.value.categories.length > 0) {
    return metaInfo.value.categories.map((item) => ({ label: item.label, value: item.value }))
  }
  return defaultCategories
})
const displayHotKeywords = computed(() => {
  const source = hotKeywordOptions.value.length > 0 ? hotKeywordOptions.value : metaInfo.value?.hotKeywords || []
  const seen = new Set<string>()
  return source.filter((item) => {
    const key = (item.label || item.value || '').trim()
    if (!key || seen.has(key)) return false
    seen.add(key)
    return true
  })
})
const linkRows = computed(() => [
  { label: '短链', value: linkResult.value?.shortUrl || '' },
  { label: '长链', value: linkResult.value?.longUrl || '' },
  { label: '口令', value: linkResult.value?.tpwd || '' },
  { label: '移动端链接', value: linkResult.value?.mobileUrl || '' },
  { label: '推广文案', value: linkResult.value?.promotionContent || '' }
])
const resultSummaryText = computed(() => {
  if (loading.value && goodsList.value.length === 0) return '正在搜索商品'
  if (goodsList.value.length > 0) {
    if (total.value > goodsList.value.length) {
      return `找到 ${total.value} 个商品（已加载 ${goodsList.value.length} 个）`
    }
    return hasMore.value
      ? `已加载 ${goodsList.value.length} 个商品`
      : `共 ${goodsList.value.length} 个商品`
  }
  if (total.value > 0) return `找到 ${total.value} 个商品`
  return '暂无商品结果'
})
const emptyReasonText = computed(() => {
  const reason = lastSearchMeta.value?.fallbackReason?.trim()
  if (!reason) return ''
  const reasonMap: Record<string, string> = {
    VENDOR_UNAVAILABLE: '当前平台暂无可用的供应商配置，请前往联盟配置检查',
    VENDOR_RANKING_UNSUPPORTED: '当前平台或供应商不支持榜单接口，请切换为关键词搜索',
    PRIMARY_CAPABILITY_UNSUPPORTED: '当前供应商未开通商品搜索能力',
    PRIMARY_SEARCH_ERROR: '主供应商商品搜索调用异常',
    PRIMARY_EMPTY_RECALL: '上游接口返回空结果'
  }
  return reasonMap[reason] || reason
})
const routeExecutionSummaryText = computed(() => {
  const platform = platformLabel(lastSearchMeta.value?.platformCode || queryParams.platformCode)
  const routeMode = lastSearchMeta.value?.routeMode
  if (routeMode === 'LOCAL_THEME') {
    const vendorFilter = lastSearchMeta.value?.requestedVendorCode
      ? ` · 按来源筛选：${vendorLabel(lastSearchMeta.value.requestedVendorCode)}`
      : ''
    return `${platform} · 本地选品库快照${vendorFilter}`
  }
  const actual = vendorLabel(lastSearchMeta.value?.actualVendorCode || queryParams.vendorCode || metaInfo.value?.vendorCode)
  if (lastSearchMeta.value?.fallbackUsed) {
    const requested = vendorLabel(lastSearchMeta.value.requestedVendorCode || queryParams.vendorCode)
    return `${platform} · 请求：${requested} · 实际执行：${actual}（自动回退）`
  }
  if (routeMode === 'STRICT' || queryParams.vendorCode) {
    return `${platform} · 严格指定：${actual}`
  }
  return `${platform} · 自动路由（实际：${actual}）`
})
const linkResultSummaryText = computed(() => {
  if (!linkResult.value) return ''
  const base = linkResult.value.linkMessage || linkResult.value.linkStatus
  if (linkResult.value.linkStatus !== 'SUCCESS') return base
  const parts = [base]
  if (linkResult.value.actualVendorCode) {
    const fallback = linkResult.value.fallbackUsed
      ? `（请求 ${vendorLabel(linkResult.value.requestedVendorCode)} 回退）`
      : ''
    parts.push(`实际执行：${vendorLabel(linkResult.value.actualVendorCode)}${fallback}`)
  }
  if (linkResult.value.attributedMemberId) {
    parts.push(
      `归因会员：${linkResult.value.attributedMemberNickname || linkResult.value.attributedMemberId} (ID: ${linkResult.value.attributedMemberId})`
    )
  }
  return parts.join(' · ')
})
const isSelectionThemeCode = (value?: string) =>
  Boolean(value && goodsSquareThemeOptions.value.some((item) => item.value === value))
const activeFilterChips = computed(() => {
  const chips: Array<{ key: string; label: string }> = []
  if (queryParams.keyword) {
    chips.push({ key: 'keyword', label: `关键词：${queryParams.keyword}` })
  }
  if (queryParams.categoryId && queryParams.categoryId !== '0') {
    const category = categorySegmentOptions.value.find((item) => item.value === queryParams.categoryId)
    chips.push({ key: 'categoryId', label: `分类：${category?.label || queryParams.categoryId}` })
  }
  if (queryParams.hasCoupon === 1) {
    chips.push({ key: 'hasCoupon', label: '只看有券' })
  }
  if (queryParams.priceLowerLimit !== undefined || queryParams.priceUpperLimit !== undefined) {
    chips.push({
      key: 'price',
      label: `价格：${queryParams.priceLowerLimit ?? 0}-${queryParams.priceUpperLimit ?? '不限'}`
    })
  }
  if (queryParams.minCommissionRate !== undefined) {
    chips.push({ key: 'minCommissionRate', label: `佣金率≥${queryParams.minCommissionRate}%` })
  }
  if (queryParams.minMonthSales !== undefined) {
    chips.push({ key: 'minMonthSales', label: `销量≥${queryParams.minMonthSales}` })
  }
  if (queryParams.couponAmountMin !== undefined || queryParams.couponPriceUpperLimit !== undefined) {
    chips.push({
      key: 'coupon',
      label: `券额：${queryParams.couponAmountMin ?? 0}-${queryParams.couponPriceUpperLimit ?? '不限'}`
    })
  }
  if (queryParams.activityTag) {
    const theme = goodsSquareThemeOptions.value.find((item) => item.value === queryParams.activityTag)
    chips.push({ key: 'activityTag', label: `主题：${theme?.label || queryParams.activityTag}` })
  }
  if (queryParams.shopType) {
    chips.push({ key: 'shopType', label: `店铺：${queryParams.shopType}` })
  }
  if (queryParams.goodsPerformance) {
    chips.push({ key: 'goodsPerformance', label: `表现：${queryParams.goodsPerformance}` })
  }
  const booleanLabels: Array<[keyof CpsGoodsSquareSearchReqVO, string]> = [
    ['commercialOnly', '商单'],
    ['preSaleOnly', '预告'],
    ['tmallOnly', '天猫'],
    ['brandOnly', '品牌'],
    ['haitaoOnly', '海淘'],
    ['goldSellerOnly', '金牌卖家'],
    ['tchaoshiOnly', '天猫超市'],
    ['juhuasuanOnly', '聚划算'],
    ['taoqianggouOnly', '淘抢购'],
    ['inspectedGoodsOnly', '验货'],
    ['freeshipRemoteDistrict', '偏远包邮']
  ]
  booleanLabels.forEach(([key, label]) => {
    if (queryParams[key] === true) {
      chips.push({ key: String(key), label })
    }
  })
  return chips
})

const clearPendingSuggestions = () => {
  if (suggestionTimer) {
    clearTimeout(suggestionTimer)
    suggestionTimer = undefined
  }
  suggestionSeq++
  searchSuggestionOptions.value = []
}

const closeLinkDialogAndReset = () => {
  linkVisible.value = false
  selectedGoods.value = undefined
  linkResult.value = undefined
}

const clearTaobaoOnlyFilters = () => {
  queryParams.hotRankMin = undefined
  queryParams.couponExpireDays = undefined
  queryParams.tmallOnly = undefined
  queryParams.haitaoOnly = undefined
  queryParams.goldSellerOnly = undefined
  queryParams.tchaoshiOnly = undefined
  queryParams.juhuasuanOnly = undefined
  queryParams.taoqianggouOnly = undefined
  queryParams.inspectedGoodsOnly = undefined
  queryParams.freeshipRemoteDistrict = undefined
  queryParams.shopType = undefined
  queryParams.goodsPerformance = undefined
  queryParams.commercialOnly = undefined
  queryParams.preSaleOnly = undefined
}

const goodsItemKey = (item: CpsGoodsSquareGoodsVO) => `${item.platformCode}:${item.goodsId}`

const normalizeNextPageId = (value?: string) => {
  const trimmed = value?.trim()
  if (!trimmed || trimmed === '0') {
    return undefined
  }
  return trimmed
}

const resetPagingState = (mode: 'search' | 'theme' | 'vendor_goods' | 'image' = 'search') => {
  pagingMode.value = mode
  hasMore.value = false
  loadingMore.value = false
  loadMoreError.value = false
  nextPageId.value = undefined
}

const computeHasMore = (
  data: CpsGoodsSquareSearchRespVO,
  incomingCount: number,
  appendedCount: number,
  loadedCount: number,
  pageSize: number,
  useTheme: boolean,
  previousCursor?: string
) => {
  if (incomingCount === 0 || appendedCount === 0) {
    return false
  }
  if (useTheme || data.routeMode === 'LOCAL_THEME') {
    return loadedCount < (data.total || 0)
  }
  const totalCount = data.total ?? -1
  const nextCursor = normalizeNextPageId(data.nextPageId)
  const hasDistinctCursor = Boolean(nextCursor && nextCursor !== previousCursor)
  if (totalCount > incomingCount) {
    return loadedCount < totalCount
  }
  if (hasDistinctCursor) {
    return true
  }
  if (totalCount > 0 && totalCount < pageSize) {
    return false
  }
  return incomingCount >= pageSize
}

const getGoodsList = async (seqOverride?: number, options?: { append?: boolean }) => {
  const append = Boolean(options?.append)
  const useTheme = isSelectionThemeCode(queryParams.activityTag)
  const seq = append ? (seqOverride ?? requestSeq) : (seqOverride ?? ++requestSeq)
  const targetPageNo = append ? queryParams.pageNo + 1 : 1
  const previousCursor = append ? nextPageId.value : undefined
  const snapshot: CpsGoodsSquareSearchReqVO = {
    ...queryParams,
    pageNo: targetPageNo,
    pageId: append ? previousCursor : undefined,
    vendorCode: queryParams.vendorCode || undefined
  }

  if (append) {
    loadingMore.value = true
    loadMoreError.value = false
  } else {
    queryParams.pageNo = 1
    resetPagingState(useTheme ? 'theme' : 'search')
    loading.value = true
  }

  try {
    const data = useTheme
      ? await CpsGoodsSquareApi.getSelectionThemeGoods({
          ...snapshot,
          themeCode: snapshot.activityTag!
        })
      : await CpsGoodsSquareApi.searchGoods(snapshot)
    if (seq !== requestSeq) return

    const incoming = data.list || []
    const existingKeys = append ? new Set(goodsList.value.map(goodsItemKey)) : new Set<string>()
    const uniqueIncoming: CpsGoodsSquareGoodsVO[] = []
    for (const item of incoming) {
      const key = goodsItemKey(item)
      if (!existingKeys.has(key)) {
        existingKeys.add(key)
        uniqueIncoming.push(item)
      }
    }

    if (append) {
      if (uniqueIncoming.length > 0) {
        goodsList.value = [...goodsList.value, ...uniqueIncoming]
      }
      queryParams.pageNo = targetPageNo
      if (data.total && data.total > total.value) {
        total.value = data.total
      }
    } else {
      goodsList.value = uniqueIncoming
      total.value = data.total || 0
    }

    hasMore.value = computeHasMore(
      data,
      incoming.length,
      uniqueIncoming.length,
      goodsList.value.length,
      snapshot.pageSize,
      useTheme,
      previousCursor
    )
    nextPageId.value = hasMore.value ? normalizeNextPageId(data.nextPageId) : undefined
    if (!append || incoming.length > 0) {
      lastSearchMeta.value = {
        platformCode: snapshot.platformCode,
        requestedVendorCode: data.requestedVendorCode ?? snapshot.vendorCode,
        actualVendorCode: data.actualVendorCode,
        routeMode: data.routeMode || (useTheme ? 'LOCAL_THEME' : snapshot.vendorCode ? 'STRICT' : 'AUTO'),
        fallbackUsed: data.fallbackUsed,
        fallbackReason: data.fallbackReason
      }
    }
  } catch (error) {
    if (append) {
      if (seq === requestSeq) {
        loadMoreError.value = true
      }
      return
    }
    throw error
  } finally {
    if (seq === requestSeq) {
      if (append) {
        loadingMore.value = false
      } else {
        loading.value = false
      }
    }
  }
}

const loadNextPage = async () => {
  if (
    loading.value ||
    loadingMore.value ||
    !hasMore.value ||
    goodsList.value.length === 0 ||
    (pagingMode.value !== 'search' && pagingMode.value !== 'theme')
  ) {
    return
  }
  await getGoodsList(requestSeq, { append: true })
}

const loadMeta = async (seq?: number, platformCode?: string, vendorCode?: string) => {
  metaLoading.value = true
  try {
    const data = await CpsGoodsSquareApi.getMeta({
      platformCode: platformCode ?? queryParams.platformCode,
      vendorCode: (vendorCode !== undefined ? vendorCode : queryParams.vendorCode) || undefined
    })
    if (seq !== undefined && seq !== requestSeq) return
    metaInfo.value = data
  } catch {
    // 辅助元数据加载失败不阻塞主搜索
  } finally {
    if (seq === undefined || seq === requestSeq) {
      metaLoading.value = false
    }
  }
}

const loadGoodsSquareThemes = async (seq?: number) => {
  try {
    const data = await CpsSelectionThemeApi.getThemePage({
      pageNo: 1,
      pageSize: 100,
      status: 'PUBLISHED',
      goodsSquareVisible: 1
    })
    if (seq !== undefined && seq !== requestSeq) return
    goodsSquareThemeOptions.value = (data.list || [])
      .filter((item) => item.themeCode && item.themeName)
      .map((item) => ({
        value: item.themeCode,
        label: item.themeName
      }))
    if (queryParams.activityTag && goodsSquareThemeOptions.value.some((t) => t.value === queryParams.activityTag)) {
      selectedThemeCode.value = queryParams.activityTag
    }
  } catch {
    if (seq === undefined || seq === requestSeq) {
      goodsSquareThemeOptions.value = []
    }
  }
}

const handleSearch = () => {
  queryParams.pageNo = 1
  getGoodsList()
}

const handlePlatformChange = async () => {
  const seq = ++requestSeq
  const targetPlatform = queryParams.platformCode || 'taobao'
  queryParams.vendorCode = undefined
  queryParams.pageNo = 1
  queryParams.categoryId = '0'
  queryParams.channelCode = undefined
  if (!isSelectionThemeCode(queryParams.activityTag)) {
    queryParams.activityTag = undefined
  }
  if (targetPlatform !== 'taobao') {
    clearTaobaoOnlyFilters()
  }
  clearPendingSuggestions()
  closeLinkDialogAndReset()
  goodsList.value = []
  total.value = 0
  resetPagingState('search')
  hotKeywordPage.value = 0
  loading.value = true

  await Promise.allSettled([
    loadVendorOptions(targetPlatform, seq),
    loadMeta(seq, targetPlatform, ''),
    loadGoodsSquareThemes(seq),
    loadHotKeywords(seq, targetPlatform, '')
  ])
  if (seq !== requestSeq) return
  await getGoodsList(seq)
}

const handleVendorChange = async () => {
  const seq = ++requestSeq
  if (!queryParams.vendorCode) {
    queryParams.vendorCode = undefined
  }
  const targetPlatform = queryParams.platformCode || 'taobao'
  const targetVendor = queryParams.vendorCode || ''
  queryParams.pageNo = 1
  queryParams.categoryId = '0'
  queryParams.channelCode = undefined
  if (targetVendor && isSelectionThemeCode(queryParams.activityTag)) {
    queryParams.activityTag = undefined
    selectedThemeCode.value = ''
    message.info(`已退出本地选品主题，切换至 ${vendorLabel(targetVendor)} 实时搜索`)
  } else if (!isSelectionThemeCode(queryParams.activityTag)) {
    queryParams.activityTag = undefined
  }
  clearPendingSuggestions()
  closeLinkDialogAndReset()
  goodsList.value = []
  total.value = 0
  resetPagingState('search')
  hotKeywordPage.value = 0
  loading.value = true

  await Promise.allSettled([
    loadMeta(seq, targetPlatform, targetVendor),
    loadGoodsSquareThemes(seq),
    loadHotKeywords(seq, targetPlatform, targetVendor)
  ])
  if (seq !== requestSeq) return
  await getGoodsList(seq)
}

const handleSearchModeChange = () => {
  clearPendingSuggestions()
  if (queryParams.searchField === 'goods_id') {
    queryParams.sortType = 0
  }
  handleSearch()
}

const loadTopKeywords = () => {
  const first = displayHotKeywords.value?.[0]?.label || headlineKeywords[0].label
  queryParams.keyword = first
  handleSearch()
}

const loadVendorGoods = async (sourceCode: string, label: string) => {
  const seq = ++requestSeq
  const snapshotPlatform = queryParams.platformCode || 'taobao'
  const snapshotVendor = queryParams.vendorCode || undefined
  loading.value = true
  resetPagingState('vendor_goods')
  goodsList.value = []
  total.value = 0
  try {
    const data = await CpsGoodsSquareApi.getVendorGoods({
      sourceCode,
      platformCode: snapshotPlatform,
      vendorCode: snapshotVendor,
      pageSize: queryParams.pageSize
    })
    if (seq !== requestSeq) return
    queryParams.keyword = label
    queryParams.activityTag = sourceCode
    queryParams.channelCode = sourceCode
    queryParams.pageNo = 1
    goodsList.value = data.list || []
    total.value = data.total || 0
    lastSearchMeta.value = {
      platformCode: snapshotPlatform,
      requestedVendorCode: data.requestedVendorCode ?? snapshotVendor,
      actualVendorCode: data.actualVendorCode,
      routeMode: data.routeMode || (snapshotVendor ? 'STRICT' : 'AUTO'),
      fallbackUsed: data.fallbackUsed,
      fallbackReason: data.fallbackReason
    }
  } finally {
    if (seq === requestSeq) {
      loading.value = false
    }
  }
}

const selectVendorSource = (sourceCode: string, label: string) => {
  loadVendorGoods(sourceCode, label)
}

const loadHotKeywords = async (seq?: number, platformCode?: string, vendorCode?: string) => {
  try {
    const data = await CpsGoodsSquareApi.getHotKeywords({
      platformCode: platformCode ?? queryParams.platformCode,
      vendorCode: (vendorCode !== undefined ? vendorCode : queryParams.vendorCode) || undefined,
      type: 1
    })
    if (seq !== undefined && seq !== requestSeq) return
    hotKeywordOptions.value = data || []
  } catch {
    if (seq === undefined || seq === requestSeq) {
      hotKeywordOptions.value = []
    }
  }
}

const handleKeywordInput = () => {
  if (suggestionTimer) {
    clearTimeout(suggestionTimer)
  }
  suggestionTimer = setTimeout(loadSuggestions, 250)
}

const loadSuggestions = async () => {
  const keyword = queryParams.keyword?.trim()
  if (!keyword || keyword.length < 2 || queryParams.searchField === 'goods_id') {
    searchSuggestionOptions.value = []
    return
  }
  const currentSuggestionSeq = ++suggestionSeq
  const snapshotPlatform = queryParams.platformCode
  const snapshotVendor = queryParams.vendorCode || undefined
  try {
    const data = await CpsGoodsSquareApi.suggestKeywords({
      platformCode: snapshotPlatform,
      vendorCode: snapshotVendor,
      keyword,
      type: 1
    })
    if (currentSuggestionSeq !== suggestionSeq) return
    searchSuggestionOptions.value = data || []
  } catch {
    if (currentSuggestionSeq === suggestionSeq) {
      searchSuggestionOptions.value = []
    }
  }
}

const handleReset = async () => {
  selectedThemeCode.value = ''
  Object.assign(queryParams, {
    keyword: '今日精选',
    platformCode: 'taobao',
    vendorCode: undefined,
    pageNo: 1,
    pageSize: 20,
    sortType: 0,
    searchField: 'title',
    hasCoupon: undefined,
    priceLowerLimit: undefined,
    priceUpperLimit: undefined,
    channelCode: undefined,
    categoryId: '0',
    minCommissionRate: undefined,
    minCommissionAmount: undefined,
    minMonthSales: undefined,
    couponAmountMin: undefined,
    couponPriceUpperLimit: undefined,
    hotRankMin: undefined,
    couponExpireDays: undefined,
    tmallOnly: undefined,
    brandOnly: undefined,
    haitaoOnly: undefined,
    goldSellerOnly: undefined,
    tchaoshiOnly: undefined,
    juhuasuanOnly: undefined,
    taoqianggouOnly: undefined,
    inspectedGoodsOnly: undefined,
    freeshipRemoteDistrict: undefined,
    shopType: undefined,
    goodsPerformance: undefined,
    commercialOnly: undefined,
    preSaleOnly: undefined,
    activityTag: undefined
  })
  await loadVendorOptions('taobao')
  await loadMeta()
  await loadGoodsSquareThemes()
  await loadHotKeywords()
  await getGoodsList()
}

const clearFilterChip = (key: string) => {
  switch (key) {
    case 'keyword':
      queryParams.keyword = ''
      searchSuggestionOptions.value = []
      break
    case 'categoryId':
      queryParams.categoryId = '0'
      break
    case 'hasCoupon':
      queryParams.hasCoupon = undefined
      break
    case 'price':
      queryParams.priceLowerLimit = undefined
      queryParams.priceUpperLimit = undefined
      break
    case 'minCommissionRate':
      queryParams.minCommissionRate = undefined
      break
    case 'minMonthSales':
      queryParams.minMonthSales = undefined
      break
    case 'coupon':
      queryParams.couponAmountMin = undefined
      queryParams.couponPriceUpperLimit = undefined
      break
    case 'activityTag':
      clearThemeSelect()
      return
    case 'shopType':
      queryParams.shopType = undefined
      queryParams.tmallOnly = undefined
      queryParams.tchaoshiOnly = undefined
      queryParams.goldSellerOnly = undefined
      break
    case 'goodsPerformance':
      queryParams.goodsPerformance = undefined
      break
    default:
      if (key in queryParams) {
        ;(queryParams as Record<string, unknown>)[key] = undefined
      }
      break
  }
  handleSearch()
}

const handleCouponOnlyChange = (checked: string | number | boolean) => {
  queryParams.hasCoupon = checked ? 1 : undefined
  handleSearch()
}

const selectKeyword = (keyword: string) => {
  queryParams.keyword = keyword
  handleSearch()
}

const selectTopic = (value: string, _label?: string) => {
  const selecting = queryParams.activityTag !== value
  queryParams.activityTag = selecting ? value : undefined
  selectedThemeCode.value = queryParams.activityTag || ''
  queryParams.channelCode = undefined
  queryParams.pageNo = 1
  getGoodsList()
}

const handleThemeSelect = (val?: string) => {
  if (val) {
    const theme = goodsSquareThemeOptions.value.find((t) => t.value === val)
    selectTopic(val, theme?.label || val)
  } else {
    clearThemeSelect()
  }
}

const clearThemeSelect = () => {
  queryParams.activityTag = undefined
  selectedThemeCode.value = ''
  queryParams.channelCode = undefined
  queryParams.pageNo = 1
  getGoodsList()
}

const selectRanking = (item: {
  value: string
  label: string
  sortType: number
  keyword: string
  sourceCode?: string
}) => {
  if (item.sourceCode && queryParams.platformCode === 'taobao') {
    selectVendorSource(item.sourceCode, item.label)
    return
  }
  queryParams.activityTag = queryParams.activityTag === item.value ? undefined : item.value
  queryParams.channelCode = queryParams.activityTag
  queryParams.sortType = item.sortType
  queryParams.keyword = item.keyword
  handleSearch()
}

const selectCategory = (value: string) => {
  queryParams.categoryId = value
  handleSearch()
}

const handleShopTypeChange = () => {
  queryParams.tmallOnly = queryParams.shopType === 'tmall' ? true : queryParams.tmallOnly
  queryParams.tchaoshiOnly = queryParams.shopType === 'tchaoshi' ? true : queryParams.tchaoshiOnly
  queryParams.goldSellerOnly = queryParams.shopType === 'gold' ? true : queryParams.goldSellerOnly
  if (queryParams.shopType === 'taobao') {
    queryParams.tmallOnly = undefined
    queryParams.tchaoshiOnly = undefined
  }
  handleSearch()
}

const handleGoodsPerformanceChange = () => {
  const performanceSortMap: Record<string, number> = {
    daily: 1,
    two_hours: 1,
    promoter: 0,
    community: 0,
    coupon: 5,
    new: 6
  }
  if (queryParams.goodsPerformance && performanceSortMap[queryParams.goodsPerformance] !== undefined) {
    queryParams.sortType = performanceSortMap[queryParams.goodsPerformance]
  }
  handleSearch()
}

const handleImageFileChange = async (uploadFile: UploadFile) => {
  if (!canImageSearch.value) {
    message.warning('当前平台或供应商不支持图片搜商品')
    return
  }
  const raw = uploadFile.raw
  if (!raw) return
  if (raw.size > 1024 * 1024) {
    message.warning('图片不能超过 1MB')
    return
  }
  const seq = ++requestSeq
  const snapshotVendor = queryParams.vendorCode || undefined
  resetPagingState('image')
  imageSearchLoading.value = true
  try {
    const imageBase64 = await readFileAsDataUrl(raw)
    const data = await CpsGoodsSquareApi.searchByImage({
      ...queryParams,
      platformCode: 'taobao',
      vendorCode: snapshotVendor,
      searchMode: 'dataoke_image',
      imageBase64,
      pageNo: 1,
      pageSize: queryParams.pageSize
    })
    if (seq !== requestSeq) return
    queryParams.keyword = '图片搜商品'
    queryParams.pageNo = 1
    goodsList.value = data.list || []
    total.value = data.total || 0
    lastSearchMeta.value = {
      platformCode: 'taobao',
      requestedVendorCode: data.requestedVendorCode ?? snapshotVendor,
      actualVendorCode: data.actualVendorCode,
      routeMode: data.routeMode || (snapshotVendor ? 'STRICT' : 'AUTO'),
      fallbackUsed: data.fallbackUsed,
      fallbackReason: data.fallbackReason
    }
    message.success(`图片搜商品完成，找到 ${total.value} 个结果`)
  } finally {
    imageSearchLoading.value = false
  }
}

const readFileAsDataUrl = (file: File) =>
  new Promise<string>((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(String(reader.result || ''))
    reader.onerror = () => reject(reader.error)
    reader.readAsDataURL(file)
  })

const openLinkDialog = async (item: CpsGoodsSquareGoodsVO) => {
  selectedGoods.value = item
  linkResult.value = undefined
  Object.assign(linkForm, {
    platformCode: item.platformCode,
    goodsId: item.goodsId,
    goodsSign: item.goodsSign,
    adzoneId: undefined,
    vendorCode: effectiveVendorCode(item),
    title: item.title,
    originalContent: item.itemLink || item.goodsId
  })
  linkVisible.value = true
  await loadAdzoneOptions(item.platformCode)
  nextTick(() => linkFormRef.value?.clearValidate())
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
  } finally {
    if (seq === undefined || seq === requestSeq) {
      vendorLoading.value = false
    }
  }
}

const loadAdzoneOptions = async (platformCode: string) => {
  adzoneLoading.value = true
  try {
    adzoneOptions.value = await CpsAdzoneApi.getAdzoneListByPlatform(platformCode)
  } finally {
    adzoneLoading.value = false
  }
}

const openOriginalLink = (url?: string) => {
  if (url) {
    window.open(url, '_blank')
  }
}

const handleCopy = async (text?: string) => {
  if (!text) return
  await copy(text)
  message.success('复制成功')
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

let loadMoreObserver: IntersectionObserver | undefined
let scrollContainerEl: HTMLElement | Window | null = null
let scrollCheckRaf: number | undefined

const findScrollContainer = (el: HTMLElement | null): HTMLElement | null => {
  let current = el?.parentElement || null
  while (current && current !== document.body && current !== document.documentElement) {
    const style = window.getComputedStyle(current)
    if (
      /(auto|scroll|overlay)/.test(style.overflowY) &&
      (current.classList.contains('el-scrollbar__wrap') ||
        current.scrollHeight > current.clientHeight + 1)
    ) {
      return current
    }
    current = current.parentElement
  }
  return null
}

const maybeTriggerLoadMoreByPosition = () => {
  if (
    loading.value ||
    loadingMore.value ||
    !hasMore.value ||
    loadMoreError.value ||
    goodsList.value.length === 0
  ) {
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
      {
        root: container,
        rootMargin: '0px 0px 240px 0px',
        threshold: 0
      }
    )
    loadMoreObserver.observe(triggerEl)
  }
}

watch(loadMoreTriggerRef, (el) => {
  if (el) {
    setupLoadMoreObserver()
  } else {
    teardownLoadMoreObserver()
  }
})

onMounted(async () => {
  await loadPlatformOptions()
  await loadVendorOptions(queryParams.platformCode || 'taobao')
  await loadMeta()
  await loadGoodsSquareThemes()
  if (queryParams.activityTag) {
    selectedThemeCode.value = queryParams.activityTag
  }
  await loadHotKeywords()
  await getGoodsList()
})

onActivated(() => {
  if (loadMoreTriggerRef.value) {
    setupLoadMoreObserver()
  }
})

onDeactivated(() => {
  teardownLoadMoreObserver()
})

onBeforeUnmount(() => {
  teardownLoadMoreObserver()
  clearPendingSuggestions()
})
</script>

<style scoped>
.qlist-shell {
  padding: 24px 28px 30px;
  background:
    radial-gradient(circle at 28% 0%, rgb(255 255 255 / 90%) 0, rgb(255 255 255 / 0%) 320px),
    linear-gradient(135deg, #eefaff 0%, #edf4ff 52%, #e7f0ff 100%);
}

.qlist-hero {
  display: flex;
  gap: 32px;
  align-items: center;
  max-width: 1500px;
  margin: 0 auto;
}

.brand-line {
  display: flex;
  flex-direction: column;
  gap: 4px;
  white-space: nowrap;
}

.brand-main {
  font-size: 26px;
  font-weight: 800;
  line-height: 1.2;
  color: #1d6dff;
}

.brand-sub {
  font-size: 13px;
  font-weight: 500;
  color: #8a93a3;
}

.qlist-search {
  flex: 1 1 auto;
  min-width: 0;
}

.qlist-search :deep(.el-input__wrapper) {
  height: 48px;
  padding-left: 20px;
  border-radius: 999px 0 0 999px;
  box-shadow: 0 0 0 2px #2f7dff inset;
}

.qlist-search :deep(.el-input-group__append) {
  padding: 0;
  overflow: hidden;
  background: #fff;
  border-radius: 0 999px 999px 0;
  box-shadow: 0 0 0 2px #2f7dff inset;
}

.search-actions {
  display: inline-flex;
  height: 48px;
  align-items: center;
}

.image-search-upload,
.image-search-upload :deep(.el-upload) {
  display: inline-flex;
  height: 48px;
  align-items: center;
}

.qlist-search :deep(.el-input-group__append .search-action-btn) {
  width: 48px;
  height: 48px;
  min-width: 48px;
  padding: 0;
  margin: 0 !important;
  font-size: 20px;
  color: #8a93a3;
  background: transparent;
  border: 0;
  border-radius: 0;
}

.qlist-search :deep(.el-input-group__append .search-action-btn:hover) {
  color: #2f7dff;
  background: #f4f8ff;
}

.search-action-divider {
  display: block;
  width: 1px;
  height: 26px;
  flex: 0 0 1px;
  background: #2f7dff;
}


.suggestion-row,
.search-platform-bar,
.active-filter-row,
.selection-panel,
.advanced-toggle-row,
.advanced-filter,
.results-toolbar,
.goods-grid,
.load-more-bar {
  max-width: 1500px;
  margin-right: auto;
  margin-left: auto;
}

.load-more-bar {
  display: flex;
  min-height: 52px;
  margin-top: 20px;
  font-size: 13px;
  color: var(--el-text-color-secondary);
  background: rgb(255 255 255 / 72%);
  border-radius: 10px;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.load-more-error {
  color: var(--el-color-danger);
}

.search-platform-bar {
  display: flex;
  padding: 12px 16px;
  margin-top: 18px;
  background: rgb(255 255 255 / 86%);
  border-radius: 8px;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.search-platform-tabs,
.search-mode-group {
  display: flex;
  min-width: 0;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.search-platform-tabs :deep(.el-radio-button__inner),
.search-mode-group :deep(.el-radio-button__inner) {
  min-width: 72px;
}

.vendor-select {
  width: 168px;
}

.suggestion-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-top: 12px;
}

.suggestion-label {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.suggestion-desc {
  margin-left: 4px;
  color: var(--el-text-color-placeholder);
}

.active-filter-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-top: 10px;
}

.active-filter-label {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.selection-panel {
  margin-top: 18px;
}

.selection-card {
  display: flex;
  min-height: 52px;
  padding: 13px 24px;
  background: rgb(255 255 255 / 82%);
  border-radius: 12px;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.selection-card + .selection-card {
  margin-top: 12px;
}

.topic-card {
  align-items: center;
}

.topic-select {
  width: 220px;
}

.topic-chips {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  flex: 1 1 auto;
}

.clear-theme-btn {
  margin-left: auto;
}

.keyword-tags {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  flex: 1 1 auto;
}

.rotate-hot-btn {
  margin-left: auto;
}

.selection-label {
  display: inline-flex;
  min-width: 80px;
  font-size: 14px;
  font-weight: 600;
  color: #5a6474;
  flex: 0 0 auto;
  align-items: center;
  gap: 4px;
}

.activity-banner {
  height: 42px;
  min-width: 136px;
  padding: 0 14px;
  font-size: 15px;
  font-weight: 700;
  color: #fff;
  cursor: pointer;
  background: linear-gradient(135deg, #ff3f4c 0%, #ff8a2a 100%);
  border: 0;
  border-radius: 6px;
}

.activity-banner:nth-of-type(2n) {
  background: linear-gradient(135deg, #ff6aa2 0%, #ffb12a 100%);
}

.activity-banner.active {
  box-shadow: 0 0 0 3px rgb(35 120 255 / 22%);
}

.activity-tag {
  display: inline-flex;
  height: 18px;
  min-width: 18px;
  margin-right: 4px;
  font-size: 12px;
  color: #fff;
  background: rgb(255 255 255 / 22%);
  border-radius: 4px;
  align-items: center;
  justify-content: center;
}

.hot-label {
  width: auto;
  margin-left: 8px;
  color: #606266;
}

.hot-label:first-child {
  margin-left: 0;
  color: #ff4d6d;
}

.more-link {
  margin-left: auto;
  color: #2378ff;
  cursor: pointer;
  background: transparent;
  border: 0;
}

.clickable-tag {
  cursor: pointer;
}

.advanced-toggle-row {
  display: flex;
  padding: 8px 16px;
  margin-top: 12px;
  background: rgb(255 255 255 / 70%);
  border-radius: 8px;
  align-items: center;
  gap: 8px;
}

.advanced-toggle-hint {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.advanced-filter {
  padding: 18px 24px 14px;
  margin-top: 12px;
  background: rgb(255 255 255 / 82%);
  border-radius: 12px;
}

.quick-filter-row,
.switch-group {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
}

.quick-filter-row {
  margin-top: 4px;
}

.property-filter-col {
  flex-basis: 100%;
}

.property-switch-group {
  display: grid;
  width: 100%;
  grid-template-columns: repeat(auto-fill, minmax(112px, 1fr));
  gap: 12px 20px;
}

.property-switch-group :deep(.el-switch) {
  min-width: 0;
  margin-right: 0;
  justify-content: flex-start;
}

.property-switch-group :deep(.el-switch__label) {
  overflow: hidden;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.results-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 18px;
}

.result-summary {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 2px;
}

.result-summary b {
  font-size: 16px;
  color: var(--el-text-color-primary);
}

.result-summary span {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.result-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 8px;
}

.goods-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 14px;
  margin-top: 18px;
}

.goods-card {
  overflow: hidden;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  transition: border-color 0.16s ease, box-shadow 0.16s ease;
}

.goods-card:hover {
  border-color: var(--el-color-primary-light-5);
  box-shadow: 0 8px 22px rgb(31 45 61 / 10%);
}

.goods-image {
  position: relative;
  display: block;
  width: 100%;
  height: 176px;
  padding: 0;
  overflow: hidden;
  background: #f5f7fa;
  border: 0;
  text-align: left;
}

.detail-entry {
  cursor: pointer;
}

.goods-image :deep(.el-image) {
  width: 100%;
  height: 100%;
}

.goods-image-placeholder {
  display: flex;
  height: 100%;
  font-size: 18px;
  font-weight: 600;
  color: #606266;
  align-items: center;
  justify-content: center;
}

.image-tags {
  position: absolute;
  top: 8px;
  left: 8px;
  display: flex;
  gap: 6px;
}

.goods-body {
  padding: 12px;
}

.goods-title {
  display: -webkit-box;
  height: 42px;
  overflow: hidden;
  font-size: 14px;
  font-weight: 600;
  line-height: 21px;
  color: var(--el-text-color-primary);
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.selling-point {
  height: 18px;
  margin-top: 6px;
  overflow: hidden;
  font-size: 12px;
  line-height: 18px;
  color: var(--el-text-color-secondary);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.tag-row {
  display: flex;
  height: 26px;
  flex-wrap: nowrap;
  gap: 6px;
  margin-top: 8px;
  overflow: hidden;
}

.price-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  margin-top: 10px;
}

.meta-label {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.price-main,
.commission-main {
  margin-top: 2px;
  font-size: 19px;
  font-weight: 700;
  line-height: 24px;
}

.price-main {
  color: var(--el-color-danger);
}

.commission-main {
  color: var(--el-color-warning);
}

.metrics-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  margin-top: 10px;
  font-size: 12px;
}

.metrics-grid div {
  display: flex;
  min-width: 0;
  padding: 6px 8px;
  background: var(--el-fill-color-lighter);
  border-radius: 6px;
  justify-content: space-between;
  gap: 8px;
}

.metrics-grid span {
  color: var(--el-text-color-secondary);
}

.metrics-grid b {
  overflow: hidden;
  font-weight: 600;
  color: var(--el-text-color-primary);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.shop-line,
.coupon-time {
  display: flex;
  height: 20px;
  margin-top: 8px;
  overflow: hidden;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  text-overflow: ellipsis;
  white-space: nowrap;
  align-items: center;
  gap: 5px;
}

.card-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 12px;
}

@media (width <= 768px) {
  .qlist-shell {
    padding: 16px;
  }

  .qlist-hero {
    gap: 14px;
    align-items: stretch;
    flex-direction: column;
  }

  .brand-main {
    font-size: 28px;
  }

  .selection-label {
    width: 100%;
  }

  .search-platform-bar,
  .results-toolbar {
    align-items: stretch;
    flex-direction: column;
  }

  .search-mode-group,
  .result-actions,
  .vendor-select {
    width: 100%;
  }

  .search-platform-tabs :deep(.el-radio-button__inner),
  .search-mode-group :deep(.el-radio-button__inner) {
    min-width: auto;
  }
}
</style>
