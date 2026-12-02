<template>
  <section class="price-trend-panel">
    <div class="panel-header">
      <div class="header-left">
        <div class="section-title">历史走势与跟踪</div>
        <el-radio-group v-model="activeSourceTab" size="small" @change="handleSourceTabChange">
          <el-radio-button value="own">自有跟踪走势</el-radio-button>
          <el-radio-button v-if="isTaobaoPlatform" value="external">
            外部历史参考（好单库）
          </el-radio-button>
        </el-radio-group>
        <span class="header-tip">
          {{
            activeSourceTab === 'own'
              ? '开启后系统将定期抓取最新券后价与佣金，全平台沉淀自有历史走势'
              : '仅用于淘宝/天猫运营选品参考，带缓存与熔断降级，不参与返利结算'
          }}
        </span>
      </div>

      <div v-if="activeSourceTab === 'own'" class="header-actions">
        <el-switch
          :model-value="priceTrackSwitch"
          :active-value="1"
          :inactive-value="0"
          :loading="priceTrackLoading"
          active-text="价格跟踪开启"
          inactive-text="未开启"
          @change="(val) => emit('toggle-track', val)"
        />
        <el-button
          size="small"
          type="primary"
          plain
          :loading="pricePulling"
          :disabled="priceTrackSwitch !== 1"
          @click="emit('pull-price')"
        >
          <Icon icon="ep:refresh" class="mr-4px" /> 立即抓取最新价格
        </el-button>
      </div>

      <div v-else class="header-actions">
        <el-tag v-if="externalHistory?.fromCache" size="small" type="info" effect="plain">
          缓存命中
        </el-tag>
        <span v-if="externalHistory?.cachedAt" class="last-time">
          更新：{{ formatDateTime(externalHistory.cachedAt) }}
        </span>
        <el-button
          size="small"
          type="primary"
          plain
          :loading="externalLoading"
          @click="loadExternalHistory(true)"
        >
          <Icon icon="ep:refresh" class="mr-4px" /> 刷新参考数据
        </el-button>
      </div>
    </div>

    <!-- 轨道一：自有跟踪走势（全平台） -->
    <div v-show="activeSourceTab === 'own'">
      <div v-if="priceTrend" class="trend-metrics-grid">
        <div class="metric-card">
          <div class="metric-label">当前券后价</div>
          <div class="metric-value current">{{ formatMoney(priceTrend.currentPrice) }}</div>
        </div>
        <div class="metric-card">
          <div class="metric-label">历史最低券后价</div>
          <div class="metric-value low">{{ formatMoney(priceTrend.minPrice) }}</div>
          <div v-if="priceTrend.minPriceTime" class="metric-sub">
            {{ formatShortDate(priceTrend.minPriceTime) }}
          </div>
        </div>
        <div class="metric-card">
          <div class="metric-label">历史最高券后价</div>
          <div class="metric-value high">{{ formatMoney(priceTrend.maxPrice) }}</div>
          <div v-if="priceTrend.maxPriceTime" class="metric-sub">
            {{ formatShortDate(priceTrend.maxPriceTime) }}
          </div>
        </div>
        <div class="metric-card">
          <div class="metric-label">历史平均券后价</div>
          <div class="metric-value avg">{{ formatMoney(priceTrend.avgPrice) }}</div>
        </div>
        <div class="metric-card">
          <div class="metric-label">价格波动</div>
          <div class="metric-value change" :class="priceChangeClass">
            {{ priceChangeText }}
          </div>
        </div>
      </div>

      <!-- 自有历史最佳汇总条 -->
      <div v-if="hasOwnBestStats" class="own-best-strip">
        <span class="best-badge">历史最佳</span>
        <span v-if="priceTrend?.minPrice !== undefined" class="best-item">
          最低券后价 <b class="text-green-600">{{ formatMoney(priceTrend.minPrice) }}</b>
          <em v-if="priceTrend.minPriceTime">({{ formatShortDate(priceTrend.minPriceTime) }})</em>
        </span>
        <span v-if="priceTrend?.maxCommissionRate !== undefined" class="best-item">
          最高佣金率 <b class="text-red-500">{{ formatPercent(priceTrend.maxCommissionRate) }}</b>
          <em v-if="priceTrend.maxCommissionRateTime">
            ({{ formatShortDate(priceTrend.maxCommissionRateTime) }})
          </em>
        </span>
        <span v-if="priceTrend?.maxCouponPrice !== undefined" class="best-item">
          最大优惠券 <b class="text-orange-500">{{ formatMoney(priceTrend.maxCouponPrice) }}</b>
          <em v-if="priceTrend.maxCouponPriceTime">
            ({{ formatShortDate(priceTrend.maxCouponPriceTime) }})
          </em>
        </span>
        <span v-if="priceTrend?.maxMonthSales !== undefined" class="best-item">
          最高月销量 <b>{{ formatCount(priceTrend.maxMonthSales) }}</b>
          <em v-if="priceTrend.maxMonthSalesTime">
            ({{ formatShortDate(priceTrend.maxMonthSalesTime) }})
          </em>
        </span>
      </div>

      <!-- 4 维度切换折线图与明细 -->
      <div v-if="priceTrend && priceTrend.historyList && priceTrend.historyList.length > 0" class="trend-body">
        <div class="chart-toolbar">
          <span class="toolbar-label">指标类型：</span>
          <el-radio-group v-model="ownMetricType" size="small">
            <el-radio-button value="price">券后价</el-radio-button>
            <el-radio-button value="commission">佣金比例</el-radio-button>
            <el-radio-button value="coupon">优惠券</el-radio-button>
            <el-radio-button value="sales">月销量</el-radio-button>
          </el-radio-group>
        </div>

        <div class="chart-wrapper">
          <Echart :options="ownChartOptions" height="300px" />
        </div>

        <div class="history-table-wrapper">
          <div class="history-header">
            <span class="history-title">
              历史价格变动明细（共 {{ priceTrend.historyList.length }} 个采样区间）
            </span>
            <span v-if="priceTrend.lastTrackTime" class="last-time">
              最近抓取：{{ formatDateTime(priceTrend.lastTrackTime) }}
            </span>
          </div>
          <el-table :data="priceTrend.historyList" size="small" border stripe max-height="220">
            <el-table-column label="价格维持时间段" min-width="200">
              <template #default="{ row }">
                <span>{{ formatDateTime(row.snapshotTime) }}</span>
                <span v-if="row.endTime && row.endTime !== row.snapshotTime" class="text-gray-400">
                  ~ {{ formatDateTime(row.endTime) }}
                </span>
              </template>
            </el-table-column>
            <el-table-column label="券后价" width="110">
              <template #default="{ row }">
                <span class="text-red-500 font-bold">{{ formatMoney(row.actualPrice) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="原价" width="100">
              <template #default="{ row }">
                {{ formatMoney(row.originalPrice) }}
              </template>
            </el-table-column>
            <el-table-column label="优惠券" width="100">
              <template #default="{ row }">
                {{ formatMoney(row.couponPrice) }}
              </template>
            </el-table-column>
            <el-table-column label="佣金率" width="100">
              <template #default="{ row }">
                {{ formatPercent(row.commissionRate) }}
              </template>
            </el-table-column>
            <el-table-column label="月销量" prop="monthSales" width="90" />
          </el-table>
        </div>
      </div>

      <div v-else class="trend-empty">
        <el-empty
          :description="
            priceTrackSwitch === 1
              ? '已开启价格跟踪，正在等待首次定时拉取或点击上方立即抓取'
              : '尚未开启价格趋势跟踪。开启后系统定时任务将定期抓取商品价格，沉淀走势图表。'
          "
          :image-size="80"
        >
          <div class="empty-actions">
            <el-button
              v-if="priceTrackSwitch !== 1"
              type="primary"
              size="small"
              @click="emit('toggle-track', 1)"
            >
              立即开启价格趋势跟踪
            </el-button>
            <el-button
              v-if="isTaobaoPlatform"
              size="small"
              plain
              @click="switchToExternalTab"
            >
              查看好单库历史参考
            </el-button>
          </div>
        </el-empty>
      </div>
    </div>

    <!-- 轨道二：外部历史参考（好单库·仅淘宝/天猫，保守懒加载） -->
    <div v-show="activeSourceTab === 'external'" v-loading="externalLoading" class="external-panel">
      <template v-if="!externalLoading && externalHistory && !externalHistory.available">
        <el-empty
          :description="externalHistory.degradedMessage || '暂无外部历史参考数据'"
          :image-size="76"
        >
          <el-button size="small" plain @click="loadExternalHistory(true)">重试获取</el-button>
        </el-empty>
      </template>

      <template v-else-if="externalHistory?.available">
        <el-tabs v-model="externalSubTab" class="external-sub-tabs">
          <el-tab-pane label="历史数据走势" name="trend">
            <div v-if="externalHistory.trendList?.length" class="trend-body">
              <div class="chart-toolbar">
                <span class="toolbar-label">类型：</span>
                <el-radio-group v-model="externalMetricType" size="small">
                  <el-radio-button value="dailySales">日销量</el-radio-button>
                  <el-radio-button value="commissionRate">佣金比例</el-radio-button>
                  <el-radio-button value="actualPrice">券后价</el-radio-button>
                  <el-radio-button value="couponPrice">券额</el-radio-button>
                </el-radio-group>
              </div>
              <div class="chart-wrapper">
                <Echart :options="externalChartOptions" height="280px" />
              </div>
            </div>
            <el-empty v-else description="暂无历史数据走势" :image-size="64" />
          </el-tab-pane>

          <el-tab-pane label="历史推广最佳" name="best">
            <el-table
              v-if="externalHistory.bestStatList?.length"
              :data="externalHistory.bestStatList"
              size="small"
              border
              stripe
            >
              <el-table-column prop="title" label="历史极值" width="140" align="center" />
              <el-table-column prop="day" label="时间" width="120" align="center" />
              <el-table-column label="券后价" width="110" align="center">
                <template #default="{ row }">
                  <span :class="row.tag === 'min_final_price' ? 'text-green-600 font-bold' : 'text-red-500 font-bold'">
                    {{ formatMoney(row.actualPrice) }}
                  </span>
                </template>
              </el-table-column>
              <el-table-column label="券额" width="100" align="center">
                <template #default="{ row }">{{ formatMoney(row.couponPrice) }}</template>
              </el-table-column>
              <el-table-column label="佣金比例" width="100" align="center">
                <template #default="{ row }">{{ formatPercent(row.commissionRate) }}</template>
              </el-table-column>
              <el-table-column prop="dailySales" label="当日销量" width="100" align="center" />
              <el-table-column prop="sourceCount" label="传播渠道数" width="100" align="center" />
            </el-table>
            <el-empty v-else description="暂无历史推广最佳统计" :image-size="64" />
          </el-tab-pane>

          <el-tab-pane label="历史推广方案" name="promotion">
            <el-table
              v-if="externalHistory.promotionList?.length"
              :data="externalHistory.promotionList"
              size="small"
              border
              stripe
              max-height="300"
            >
              <el-table-column label="日期" width="130" align="center">
                <template #default="{ row }">
                  <div>{{ row.date || '-' }}</div>
                  <div v-if="row.week" class="text-11px text-gray-400">{{ row.week }}</div>
                </template>
              </el-table-column>
              <el-table-column label="推广方案" min-width="230">
                <template #default="{ row }">
                  <div class="plan-line">
                    <span>券后 <b class="text-red-500">{{ formatMoney(row.actualPrice) }}</b></span>
                    <span>券 {{ formatMoney(row.couponPrice) }}</span>
                    <span>
                      佣金 <b>{{ formatPercent(row.commissionRate) }}</b>
                      <template v-if="row.commissionAmount !== undefined">
                        ({{ formatMoney(row.commissionAmount) }})
                      </template>
                    </span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="月销 / 日销" width="120" align="center">
                <template #default="{ row }">
                  {{ formatCount(row.monthSales) }} / {{ formatCount(row.dailySales) }}
                </template>
              </el-table-column>
              <el-table-column label="传播渠道" min-width="160">
                <template #default="{ row }">
                  <div class="channel-tags">
                    <el-tag
                      v-for="(cnt, key) in row.channelCounts || {}"
                      :key="key"
                      size="small"
                      effect="plain"
                    >
                      {{ channelLabel(String(key)) }} {{ cnt }}
                    </el-tag>
                    <span
                      v-if="!row.channelCounts || Object.keys(row.channelCounts).length === 0"
                      class="text-gray-400"
                    >
                      -
                    </span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="文案" width="90" align="center">
                <template #default="{ row }">
                  <el-button
                    v-if="row.content"
                    link
                    type="primary"
                    size="small"
                    @click="copyPromotionContent(row.content)"
                  >
                    复制文案
                  </el-button>
                  <span v-else class="text-gray-400">-</span>
                </template>
              </el-table-column>
            </el-table>
            <el-empty v-else description="暂无历史推广方案记录" :image-size="64" />
          </el-tab-pane>
        </el-tabs>

        <div class="external-disclaimer">
          * 以上历史趋势与方案由后端代理自「{{ externalHistory.providerName || '好单库' }}」并缓存，仅作运营选品参考，不代表平台实时成交价，也不参与任何返利结算。
        </div>
      </template>
    </div>
  </section>
</template>

<script setup lang="ts">
import { useClipboard } from '@vueuse/core'
import { Echart } from '@/components/Echart'
import type { EChartsOption } from 'echarts'
import {
  CpsGoodsSquareApi,
  type CpsGoodsExternalHistoryRespVO
} from '@/api/cps/goodsSquare'
import type { CpsGoodsPricePointVO, CpsGoodsPriceTrendVO } from '@/api/cps/selectionTheme'

type DateTimeValue = string | number | Date | [number, number, number, number?, number?, number?]

const props = defineProps<{
  platformCode?: string
  goodsId?: string
  priceTrend: CpsGoodsPriceTrendVO | null
  priceTrackSwitch: number
  priceTrackLoading: boolean
  pricePulling: boolean
}>()

const emit = defineEmits<{
  (e: 'toggle-track', val?: unknown): void
  (e: 'pull-price'): void
}>()

const message = useMessage()
const { copy } = useClipboard()

const activeSourceTab = ref<'own' | 'external'>('own')
const ownMetricType = ref<'price' | 'commission' | 'coupon' | 'sales'>('price')
const externalSubTab = ref<'trend' | 'best' | 'promotion'>('trend')
const externalMetricType = ref<'dailySales' | 'commissionRate' | 'actualPrice' | 'couponPrice'>('dailySales')
const externalLoading = ref(false)
const externalHistory = ref<CpsGoodsExternalHistoryRespVO | null>(null)
const externalLoadedKey = ref('')

const isTaobaoPlatform = computed(() => {
  const code = (props.platformCode || '').trim().toLowerCase()
  return code === 'taobao' || code === 'tmall'
})

const currentIdentityKey = computed(() => `${props.platformCode || ''}:${props.goodsId || ''}`)

watch(currentIdentityKey, (nextKey, prevKey) => {
  if (prevKey !== undefined && nextKey !== prevKey) {
    activeSourceTab.value = 'own'
    externalHistory.value = null
    externalLoadedKey.value = ''
  }
})

const padDatePart = (value: number) => String(value).padStart(2, '0')

const formatDateTime = (value?: DateTimeValue) => {
  if (value == null || value === '') return '-'
  if (Array.isArray(value)) {
    const [year, month, day, hour = 0, minute = 0] = value
    if (!year || !month || !day) return '-'
    return `${year}-${padDatePart(month)}-${padDatePart(day)} ${padDatePart(hour)}:${padDatePart(minute)}`
  }
  if (value instanceof Date) {
    if (Number.isNaN(value.getTime())) return '-'
    return `${value.getFullYear()}-${padDatePart(value.getMonth() + 1)}-${padDatePart(value.getDate())} ${padDatePart(value.getHours())}:${padDatePart(value.getMinutes())}`
  }
  if (typeof value === 'number') {
    const date = new Date(value)
    return Number.isNaN(date.getTime()) ? '-' : formatDateTime(date)
  }
  return String(value).replace('T', ' ').slice(0, 16)
}

const formatShortDate = (value?: DateTimeValue) => {
  const full = formatDateTime(value)
  return full === '-' ? '-' : full.slice(5, 10)
}

const formatMoney = (value?: number | null) => {
  if (value === undefined || value === null) return '-'
  return `¥${Number(value).toFixed(2)}`
}

const formatPercent = (value?: number | null) => {
  if (value === undefined || value === null) return '-'
  return `${Number(value).toFixed(2)}%`
}

const formatCount = (value?: number | null) => {
  if (value === undefined || value === null) return '0'
  return value >= 10000 ? `${(value / 10000).toFixed(1)}万` : `${value}`
}

const channelLabel = (code: string) => {
  const map: Record<string, string> = {
    qq: 'QQ群',
    wechat: '微信群',
    hdk: '好单库',
    dtk: '大淘客',
    sina: '微博'
  }
  return map[code] || code
}

const priceChangeText = computed(() => {
  const change = Number(props.priceTrend?.priceChange || 0)
  if (change < 0) return `降 ¥${Math.abs(change).toFixed(2)}`
  if (change > 0) return `涨 ¥${change.toFixed(2)}`
  return '持平'
})

const priceChangeClass = computed(() => {
  const change = Number(props.priceTrend?.priceChange || 0)
  if (change < 0) return 'text-green-600'
  if (change > 0) return 'text-red-500'
  return 'text-gray-500'
})

const hasOwnBestStats = computed(() => {
  const t = props.priceTrend
  if (!t || !t.historyList || t.historyList.length === 0) return false
  return (
    t.minPrice !== undefined ||
    t.maxCommissionRate !== undefined ||
    t.maxCouponPrice !== undefined ||
    t.maxMonthSales !== undefined
  )
})

const loadExternalHistory = async (forceRefresh = false) => {
  if (!props.platformCode || !props.goodsId || !isTaobaoPlatform.value) return
  const identity = currentIdentityKey.value
  if (!forceRefresh && externalLoadedKey.value === identity && externalHistory.value) {
    return
  }
  externalLoading.value = true
  try {
    const data = await CpsGoodsSquareApi.getExternalHistory({
      platformCode: props.platformCode,
      goodsId: props.goodsId,
      forceRefresh
    })
    if (identity !== currentIdentityKey.value) return
    externalHistory.value = data
    externalLoadedKey.value = identity
  } catch {
    if (identity !== currentIdentityKey.value) return
    externalHistory.value = {
      enabled: true,
      supported: true,
      available: false,
      degradedMessage: '外部历史服务请求失败，已自动降级',
      trendList: [],
      bestStatList: [],
      promotionList: []
    }
  } finally {
    externalLoading.value = false
  }
}

const handleSourceTabChange = (val: unknown) => {
  if (val === 'external') {
    loadExternalHistory(false)
  }
}

const switchToExternalTab = () => {
  activeSourceTab.value = 'external'
  loadExternalHistory(false)
}

const copyPromotionContent = async (content: string) => {
  if (!content) return
  await copy(content)
  message.success('历史推广文案已复制')
}

const ownChartOptions = computed<EChartsOption>(() => {
  if (!props.priceTrend || !props.priceTrend.historyList || props.priceTrend.historyList.length === 0) {
    return {}
  }
  const chartPoints: Array<{ time: string; point: CpsGoodsPricePointVO }> = []
  props.priceTrend.historyList.forEach((h) => {
    chartPoints.push({ time: formatDateTime(h.snapshotTime), point: h })
    if (h.endTime && h.endTime !== h.snapshotTime) {
      chartPoints.push({ time: formatDateTime(h.endTime), point: h })
    }
  })
  const dates = chartPoints.map((p) => p.time)
  const metric = ownMetricType.value

  if (metric === 'price') {
    return {
      tooltip: {
        trigger: 'axis',
        formatter: (params: any) => {
          if (!Array.isArray(params) || params.length === 0) return ''
          const item = chartPoints[params[0].dataIndex]?.point
          const header =
            item?.endTime && item.endTime !== item.snapshotTime
              ? `价格维持区间: ${formatDateTime(item.snapshotTime)} ~ ${formatDateTime(item.endTime)}`
              : params[0].name
          let html = `<div style="font-weight: 600; margin-bottom: 4px;">${header}</div>`
          params.forEach((p: any) => {
            html += `<div>${p.marker} ${p.seriesName}: ¥${p.value}</div>`
          })
          if (item?.couponPrice) html += `<div style="color: #f56c6c;">优惠券: ¥${item.couponPrice}</div>`
          if (item?.commissionRate !== undefined) html += `<div style="color: #4d75ff;">佣金率: ${item.commissionRate}%</div>`
          if (item?.monthSales) html += `<div style="color: #909399;">月销: ${item.monthSales}</div>`
          return html
        }
      },
      legend: { data: ['券后价', '原价'] },
      grid: { left: 16, right: 24, top: 36, bottom: 20, containLabel: true },
      xAxis: { type: 'category', boundaryGap: false, data: dates },
      yAxis: { type: 'value', axisLabel: { formatter: '¥{value}' } },
      series: [
        {
          name: '券后价',
          type: 'line',
          smooth: true,
          data: chartPoints.map((p) => p.point.actualPrice),
          itemStyle: { color: '#ff4d4f' },
          areaStyle: {
            color: {
              type: 'linear',
              x: 0,
              y: 0,
              x2: 0,
              y2: 1,
              colorStops: [
                { offset: 0, color: 'rgba(255, 77, 79, 0.32)' },
                { offset: 1, color: 'rgba(255, 77, 79, 0.02)' }
              ]
            }
          }
        },
        {
          name: '原价',
          type: 'line',
          smooth: true,
          data: chartPoints.map((p) => p.point.originalPrice || p.point.actualPrice),
          itemStyle: { color: '#909399' },
          lineStyle: { type: 'dashed' }
        }
      ]
    }
  }

  const metricMetaMap = {
    commission: {
      name: '佣金比例',
      color: '#4d75ff',
      areaTop: 'rgba(77, 117, 255, 0.30)',
      axisFmt: '{value}%',
      valFmt: (v: number) => `${v}%`,
      values: chartPoints.map((p) => Number(p.point.commissionRate ?? 0))
    },
    coupon: {
      name: '优惠券',
      color: '#ff8a00',
      areaTop: 'rgba(255, 138, 0, 0.28)',
      axisFmt: '¥{value}',
      valFmt: (v: number) => `¥${v}`,
      values: chartPoints.map((p) => Number(p.point.couponPrice ?? 0))
    },
    sales: {
      name: '月销量',
      color: '#10b981',
      areaTop: 'rgba(16, 185, 129, 0.28)',
      axisFmt: '{value}',
      valFmt: (v: number) => `${v}`,
      values: chartPoints.map((p) => Number(p.point.monthSales ?? 0))
    }
  }
  const meta = metricMetaMap[metric]

  return {
    tooltip: {
      trigger: 'axis',
      formatter: (params: any) => {
        if (!Array.isArray(params) || params.length === 0) return ''
        const p = params[0]
        return `<div style="font-weight: 600; margin-bottom: 4px;">${p.name}</div><div>${p.marker} ${meta.name}: ${meta.valFmt(p.value)}</div>`
      }
    },
    grid: { left: 16, right: 24, top: 28, bottom: 20, containLabel: true },
    xAxis: { type: 'category', boundaryGap: false, data: dates },
    yAxis: { type: 'value', axisLabel: { formatter: meta.axisFmt } },
    series: [
      {
        name: meta.name,
        type: 'line',
        smooth: true,
        data: meta.values,
        itemStyle: { color: meta.color },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: meta.areaTop },
              { offset: 1, color: 'rgba(255, 255, 255, 0.02)' }
            ]
          }
        }
      }
    ]
  }
})

const externalChartOptions = computed<EChartsOption>(() => {
  const list = externalHistory.value?.trendList || []
  if (!list.length) return {}
  const dates = list.map((item) => (item.date && item.date.length >= 10 ? item.date.slice(5) : item.date))
  const metaMap = {
    dailySales: {
      name: '日销量',
      axisFmt: '{value}',
      valFmt: (v: number) => `${v} 件`,
      values: list.map((item) => Number(item.dailySales ?? 0))
    },
    commissionRate: {
      name: '佣金比例',
      axisFmt: '{value}%',
      valFmt: (v: number) => `${v}%`,
      values: list.map((item) => Number(item.commissionRate ?? 0))
    },
    actualPrice: {
      name: '券后价',
      axisFmt: '¥{value}',
      valFmt: (v: number) => `¥${v}`,
      values: list.map((item) => Number(item.actualPrice ?? 0))
    },
    couponPrice: {
      name: '券额',
      axisFmt: '¥{value}',
      valFmt: (v: number) => `¥${v}`,
      values: list.map((item) => Number(item.couponPrice ?? 0))
    }
  }
  const meta = metaMap[externalMetricType.value]
  return {
    tooltip: {
      trigger: 'axis',
      formatter: (params: any) => {
        if (!Array.isArray(params) || params.length === 0) return ''
        const idx = params[0].dataIndex
        const row = list[idx]
        return [
          `<div style="font-weight: 600; margin-bottom: 4px;">${row?.date || params[0].name}</div>`,
          `<div>${params[0].marker} ${meta.name}: ${meta.valFmt(params[0].value)}</div>`,
          row?.actualPrice !== undefined ? `<div style="color:#666;">券后价: ¥${row.actualPrice}</div>` : '',
          row?.couponPrice !== undefined ? `<div style="color:#666;">券额: ¥${row.couponPrice}</div>` : '',
          row?.commissionRate !== undefined ? `<div style="color:#666;">佣金率: ${row.commissionRate}%</div>` : ''
        ].join('')
      }
    },
    grid: { left: 16, right: 24, top: 28, bottom: 20, containLabel: true },
    xAxis: { type: 'category', boundaryGap: false, data: dates },
    yAxis: { type: 'value', axisLabel: { formatter: meta.axisFmt } },
    series: [
      {
        name: meta.name,
        type: 'line',
        smooth: false,
        data: meta.values,
        itemStyle: { color: '#4d75ff' },
        label: { show: list.length <= 15, position: 'top', color: '#4d75ff', fontSize: 11 },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(77, 117, 255, 0.36)' },
              { offset: 1, color: 'rgba(77, 117, 255, 0.03)' }
            ]
          }
        }
      }
    ]
  }
})
</script>

<style scoped>
.price-trend-panel {
  padding: 18px 20px;
  background: rgb(255 255 255 / 92%);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
}

.panel-header {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.header-left {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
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

.header-tip {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.trend-metrics-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 12px;
  margin-top: 14px;
}

.metric-card {
  padding: 12px 14px;
  background: #f8fafc;
  border: 1px solid #edf2f7;
  border-radius: 8px;
  text-align: center;
}

.metric-label {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.metric-value {
  margin-top: 4px;
  font-size: 20px;
  font-weight: 700;
}

.metric-value.current {
  color: #ff4d39;
}

.metric-value.low {
  color: #10b981;
}

.metric-value.high,
.metric-value.avg {
  color: #1f2a44;
}

.metric-sub {
  margin-top: 2px;
  color: var(--el-text-color-secondary);
  font-size: 11px;
}

.own-best-strip {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px;
  margin-top: 12px;
  padding: 10px 14px;
  background: #f4f7ff;
  border: 1px solid #e1ebff;
  border-radius: 8px;
  font-size: 12px;
  color: #475569;
}

.best-badge {
  padding: 2px 8px;
  background: #1d6dff;
  color: #fff;
  border-radius: 4px;
  font-weight: 600;
}

.best-item em {
  margin-left: 3px;
  font-style: normal;
  color: #94a3b8;
}

.trend-body {
  margin-top: 14px;
}

.chart-toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.toolbar-label {
  color: #64748b;
  font-size: 13px;
}

.chart-wrapper {
  padding: 10px 6px;
  background: #fafcff;
  border: 1px solid #edf2f7;
  border-radius: 8px;
}

.history-table-wrapper {
  margin-top: 14px;
}

.history-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.history-title {
  color: #475569;
  font-size: 13px;
  font-weight: 600;
}

.last-time {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.trend-empty {
  padding: 24px 0 16px;
}

.empty-actions {
  display: flex;
  justify-content: center;
  gap: 10px;
}

.external-panel {
  min-height: 180px;
  padding-top: 10px;
}

.plan-line {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.channel-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.external-disclaimer {
  margin-top: 12px;
  color: #94a3b8;
  font-size: 12px;
}
</style>
