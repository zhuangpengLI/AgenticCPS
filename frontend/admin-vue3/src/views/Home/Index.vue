<template>
  <div class="cps-home">
    <el-card shadow="never" class="welcome-card">
      <div class="welcome-content">
        <div class="welcome-copy">
          <el-avatar :src="avatar" :size="56"><img src="@/assets/imgs/avatar.gif" alt="" /></el-avatar>
          <div><div class="welcome-title">{{ t('workplace.welcome') }} {{ username }}，欢迎回到 CPS 工作台</div><div class="welcome-subtitle">实时掌握订单、佣金与返利表现，今天也要高效运营。</div></div>
        </div><div class="welcome-date">数据更新时间：{{ updateTime }}</div>
      </div>
    </el-card>

    <!-- 商业合作与广告赞助动态展位 -->
    <el-card shadow="never" class="ad-card">
      <template #header>
        <div class="ad-card-header">
          <div class="ad-header-left">
            <span class="ad-badge-live"><span class="live-dot"></span>HOT</span>
            <span class="ad-header-title">商业合作与广告展位</span>
            <span class="ad-header-desc">支持资源互换 · 广告位合作 · 黄金付费展位</span>
          </div>
          <div class="ad-header-right">
            <el-button type="primary" size="small" plain @click="handleAdClick(adSlots[0])">
              <Icon icon="ep:service" class="mr-1" /> 洽谈合作
            </el-button>
          </div>
        </div>
      </template>

      <el-row :gutter="12" class="ad-row">
        <el-col v-for="ad in adSlots" :key="ad.id" :xl="8" :lg="8" :md="12" :sm="24" :xs="24" class="ad-col">
          <div class="ad-item-box" :title="ad.title" @click="handleAdClick(ad)">
            <img :src="ad.image" :alt="ad.title" class="ad-dynamic-img" />
          </div>
        </el-col>
      </el-row>
    </el-card>

        <!-- 首页主视图 Tabs 导航切换 -->
    <div class="home-tabs-container">
      <el-tabs v-model="activeHomeTab" class="home-main-tabs" @tab-change="handleTabChange">
        <el-tab-pane name="dashboard">
          <template #label>
            <div class="home-tab-label">
              <Icon icon="ep:data-analysis" class="tab-label-icon" />
              <span>数据统计与运营看板</span>
            </div>
          </template>
<el-card shadow="never" class="range-card">
      <div class="range-toolbar">
        <span class="range-title">数据统计</span>
        <el-button-group>
          <el-button v-for="item in rangeOptions" :key="item.key" :type="selectedRange === item.key ? 'primary' : ''" @click="selectRange(item.key)">
            {{ item.label }}
          </el-button>
        </el-button-group>
      </div>
    </el-card>

    <el-row :gutter="12" class="metric-row">
      <el-col v-for="item in metrics" :key="item.key" :xl="5" :lg="8" :md="12" :sm="12" :xs="24">
        <el-card shadow="never" class="metric-card" :class="`metric-${item.tone}`">
          <div class="metric-icon"><Icon :icon="item.icon" :size="21" /></div><div><div class="metric-label">{{ displayMetricLabel(item.label) }}</div><CountTo class="metric-value" :start-val="0" :end-val="item.value" :duration="900" :decimals="item.decimals" /><div class="metric-foot">{{ selectedRange === 'day' ? '较昨日' : '区间累计' }} <span :class="item.change >= 0 ? 'up' : 'down'">{{ item.changeText }}</span></div></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="12" class="main-row">
      <el-col :xl="16" :lg="16" :md="24" :sm="24" :xs="24">
        <el-card shadow="never" class="panel-card trend-card">
          <template #header><div class="panel-header"><div><div class="panel-title">经营趋势</div><div class="panel-caption">{{ selectedRangeLabel }} CPS 订单与佣金变化</div></div></div></template>
          <Echart :options="trendChartOptions" height="300px" />
        </el-card>
        <el-row :gutter="12">
          <el-col :span="12" :xs="24"><el-card shadow="never" class="panel-card">
            <template #header><div class="panel-header"><span class="panel-title">平台佣金分布</span><span class="panel-caption">{{ selectedRangeLabel }}</span></div></template>
            <div v-if="platforms.length" class="platform-list"><div v-for="platform in platforms" :key="platform.name" class="platform-item"><div class="platform-name"><span class="platform-dot" :style="{ background: platform.color }"></span>{{ platform.name }} <span class="platform-value">¥ {{ platform.value.toFixed(2) }}</span></div><el-progress :percentage="platform.percent" :show-text="false" :stroke-width="6" :color="platform.color" /></div></div><el-empty v-else description="暂无平台数据" :image-size="60" />
          </el-card></el-col>
          <el-col :span="12" :xs="24"><el-card shadow="never" class="panel-card">
            <template #header><div class="panel-header"><span class="panel-title">运营提醒</span><el-tag type="success" effect="plain" size="small">{{ pendingCount }} 条待处理</el-tag></div></template>
            <div class="activity-list"><div v-for="item in activities" :key="item.title" class="activity-item"><div class="activity-mark" :class="`mark-${item.type}`"><Icon :icon="item.icon" :size="15" /></div><div><div class="activity-title">{{ item.title }}</div><div class="activity-time">{{ item.time }}</div></div></div></div>
          </el-card></el-col>
        </el-row>
      </el-col>

      <el-col :xl="8" :lg="8" :md="24" :sm="24" :xs="24">
        <el-card shadow="never" class="panel-card mobile-panel">
          <template #header><div class="panel-header"><div><div class="panel-title">移动端 H5 演示</div><div class="panel-caption">预览 CPS 会员端核心页面</div></div><el-button link type="primary" @click="openMobile">打开移动端</el-button></div></template>
          <div class="phone-stage">
            <div class="phone-shell">
              <div class="phone-notch"></div>
              <div class="phone-screen">
                <iframe
                  class="mobile-preview-frame"
                  :src="mobilePreviewUrl"
                  title="CPS 会员端移动页面"
                  @load="mobilePreviewReady = true"
                  @error="mobilePreviewError = true"
                ></iframe>
                <div v-if="!mobilePreviewReady && !mobilePreviewError" class="mobile-preview-state">
                  <Icon icon="ep:loading" :size="18" class="is-loading" />
                  <span>正在加载真实移动端页面…</span>
                </div>
                <div v-else-if="mobilePreviewError" class="mobile-preview-state mobile-preview-error">
                  <Icon icon="ep:warning-filled" :size="18" />
                  <span>移动端页面暂时无法加载</span>
                </div>
              </div>
            </div>
            <div class="phone-tip">实时预览商城 H5 会员端，点击“打开移动端”可在新窗口操作</div>
          </div>
        </el-card>
        <el-card shadow="never" class="panel-card shortcut-card"><template #header><div class="panel-header"><span class="panel-title">常用功能</span></div></template><div class="shortcut-grid"><div v-for="item in shortcuts" :key="item.name" class="shortcut-item" @click="router.push(item.url)"><span class="shortcut-icon" :style="{ color: item.color, background: `${item.color}15` }"><Icon :icon="item.icon" /></span><span>{{ item.name }}</span></div></div></el-card>
      </el-col>
    </el-row>
        </el-tab-pane>

        <el-tab-pane name="ai-demo">
          <template #label>
            <div class="home-tab-label home-tab-label--ai">
              <span class="ai-live-badge-dot"></span>
              <Icon icon="ep:chat-dot-round" class="tab-label-icon" />
              <span>AI 智能导购与对话演示</span>
              <span class="ai-feature-pill">✨ 核心功能</span>
            </div>
          </template>

          <AiChatDemoTab />
        </el-tab-pane>
      </el-tabs>
    </div>


    <!-- 广告合作咨询弹窗 -->
    <el-dialog v-model="adModalVisible" title="商业合作与广告赞助咨询" width="460px" append-to-body center>
      <div class="ad-dialog-content">
        <div v-if="selectedAd" class="ad-dialog-target">
          <el-tag size="small" :type="selectedAd.badgeType" class="mr-2">{{ selectedAd.tag }}</el-tag>
          <span class="ad-dialog-title">{{ selectedAd.title }}</span>
        </div>
        <p class="ad-dialog-intro">
          感谢您对 AgenticCPS 的关注！本项目面向一人公司、淘客 CPS 运营与 AI Agent 创业团队，具有高粘性的精准受众群体。欢迎优质服务商、工具平台、云厂商与技术博主洽谈合作。
        </p>
        <div class="ad-dialog-qr-wrap">
          <img :src="contactWechat" alt="微信联系方式" class="ad-dialog-qr" />
          <div class="ad-dialog-tip">扫码添加群主微信沟通合作</div>
          <div class="ad-dialog-note">添加时请备注：<el-tag size="small" type="danger">广告合作</el-tag> 或 <el-tag size="small" type="success">资源互换</el-tag></div>
        </div>
      </div>
      <template #footer>
        <el-button type="primary" @click="adModalVisible = false">我知道了</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script lang="ts" setup>
import { EChartsOption } from 'echarts'
import dayjs from 'dayjs'
import { CpsStatisticsApi, type CpsDashboardVO, type CpsPlatformSummaryVO, type CpsTrendVO } from '@/api/cps/statistics'
import { useUserStore } from '@/store/modules/user'
import { Echart } from '@/components/Echart'
import { useRoute, useRouter } from 'vue-router'
import AiChatDemoTab from './components/AiChatDemoTab.vue'
import { getTenantId, getVisitTenantId } from '@/utils/auth'
import adSlotPaid from '@/assets/imgs/ads/ad-slot-paid.gif'
import adSlotExchange from '@/assets/imgs/ads/ad-slot-exchange.gif'
import adSlotCoop from '@/assets/imgs/ads/ad-slot-coop.gif'
import contactWechat from '@/assets/imgs/ads/contact-wechat.png'

defineOptions({ name: 'Index' })
const { t } = useI18n(); const router = useRouter(); const route = useRoute();
const activeHomeTab = ref<'dashboard' | 'ai-demo'>(route.query.tab === 'ai-demo' ? 'ai-demo' : 'dashboard')
function handleTabChange(tab: any) {
  if (tab === 'dashboard') {
    nextTick(() => {
      window.dispatchEvent(new Event('resize'))
    })
  }
} const userStore = useUserStore(); const avatar = userStore.getUser.avatar; const username = userStore.getUser.nickname
const updateTime = ref(dayjs().format('MM月DD日 HH:mm')); const pendingCount = ref(3)

const adModalVisible = ref(false)
const selectedAd = ref<{ id: string; tag: string; badgeType: string; title: string; desc: string; statusText: string; image: string; cta: string } | null>(null)
const adSlots = [
  {
    id: 'paid',
    tag: '付费广告位',
    badgeType: 'warning',
    title: '🥇 黄金展位 · 虚位以待',
    desc: '全站首屏黄金展位，适合云厂商、大模型 API、出海工具与电商 SaaS 等高权重曝光',
    statusText: '招募中 · 支持按月/季',
    image: adSlotPaid,
    cta: '立即洽谈'
  },
  {
    id: 'exchange',
    tag: '资源互换',
    badgeType: 'success',
    title: '🤝 开源生态 · 流量互推',
    desc: '欢迎优质开源项目、AI 开发者社区与技术博客互换友情链接与生态互荐，流量共赢',
    statusText: '开放中 · 免费互荐',
    image: adSlotExchange,
    cta: '申请互换'
  },
  {
    id: 'coop',
    tag: '广告位合作',
    badgeType: 'primary',
    title: '💼 商业合作 · 解决方案',
    desc: 'CPS 联盟平台、选品平台、供应链货源与电商服务商深度定制与联合推广',
    statusText: '洽谈中 · 深度定制',
    image: adSlotCoop,
    cta: '联系合作'
  }
]

function handleAdClick(ad: any) {
  selectedAd.value = ad
  adModalVisible.value = true
}
const rangeOptions = [{ key: 'day', label: '当天' }, { key: 'week', label: '本周' }, { key: '30d', label: '近30天' }] as const
const selectedRange = ref<'day' | 'week' | '30d'>('day')
const selectedRangeLabel = computed(() => rangeOptions.find((item) => item.key === selectedRange.value)?.label || '当天')
const displayMetricLabel = (label: string) => selectedRange.value === 'day' ? label : label.replace('今日', selectedRangeLabel.value)
const mobilePreviewReady = ref(false); const mobilePreviewError = ref(false)
type Metric = { key: string; label: string; value: number; decimals: number; change: number; changeText: string; icon: string; tone: string }
const metrics = ref<Metric[]>([
  { key: 'orders', label: '今日订单数', value: 0, decimals: 0, change: 0, changeText: '—', icon: 'ep:shopping-cart', tone: 'blue' }, { key: 'commission', label: '今日佣金（元）', value: 0, decimals: 2, change: 0, changeText: '—', icon: 'ep:money', tone: 'orange' }, { key: 'rebate', label: '今日返利（元）', value: 0, decimals: 2, change: 0, changeText: '—', icon: 'ep:wallet', tone: 'green' }, { key: 'profit', label: '今日利润（元）', value: 0, decimals: 2, change: 0, changeText: '—', icon: 'ep:trend-charts', tone: 'purple' }, { key: 'members', label: '累计活跃会员数', value: 0, decimals: 0, change: 0, changeText: '有下单记录', icon: 'ep:user', tone: 'cyan' }
])
const trendOptions = ref<EChartsOption>({ tooltip: { trigger: 'axis' }, legend: { data: ['订单数', '佣金（元）'], right: 0 }, grid: { left: 8, right: 12, top: 35, bottom: 8, containLabel: true }, xAxis: { type: 'category', boundaryGap: false, data: [] }, yAxis: [{ type: 'value', name: '金额（元）' }, { type: 'value', name: '订单', splitLine: { show: false } }], series: [] })
const trendChartOptions = computed(() => trendOptions.value as EChartsOption)
const platforms = ref<{ name: string; value: number; percent: number; color: string }[]>([]); const colors = ['#2563eb', '#f97316', '#22c55e', '#8b5cf6', '#06b6d4']
const activities = [{ title: '有 3 笔订单待确认收货', time: '建议及时跟进订单状态', type: 'warning', icon: 'ep:bell' }, { title: '本月返利结算进度 86%', time: '最后同步：刚刚', type: 'success', icon: 'ep:circle-check' }, { title: '平台连接状态正常', time: '淘宝联盟 · 京东 · 多多', type: 'info', icon: 'ep:connection' }]
const shortcuts = [{ name: '订单管理', icon: 'ep:list', url: '/cps/order', color: '#2563eb' }, { name: '商品选品', icon: 'ep:goods', url: '/cps/goods-square', color: '#f97316' }, { name: '推广链接', icon: 'ep:link', url: '/cps/toolbox', color: '#22c55e' }, { name: '返利结算', icon: 'ep:wallet', url: '/cps/settlement', color: '#8b5cf6' }]
const mobilePreviewUrl = computed(() => {
  const configuredDomain = String(import.meta.env.VITE_MALL_H5_DOMAIN || '').trim()
  const base = /^https?:\/\//i.test(configuredDomain)
    ? configuredDomain
    : new URL(configuredDomain || '/h5/', window.location.origin).toString()
  const normalizedBase = base.endsWith('/') ? base : `${base}/`
  const url = new URL('pages/cps/index', normalizedBase)
  const currentTenantId = getVisitTenantId() || getTenantId() || 1
  if (currentTenantId) {
    url.searchParams.set('tenantId', String(currentTenantId))
  }
  return url.toString()
})
const money = (value: unknown) => Number(value || 0); const changeText = (today: number, yesterday: number) => !yesterday ? (today ? '新增' : '—') : `${today >= yesterday ? '+' : ''}${(((today - yesterday) / yesterday) * 100).toFixed(1)}%`
function getRangeDates(): [string, string] {
  const end = dayjs().format('YYYY-MM-DD')
  if (selectedRange.value === 'day') return [end, end]
  if (selectedRange.value === '30d') return [dayjs().subtract(29, 'day').format('YYYY-MM-DD'), end]
  const day = dayjs().day()
  const monday = dayjs().subtract(day === 0 ? 6 : day - 1, 'day')
  return [monday.format('YYYY-MM-DD'), end]
}
function applyMetrics(values: number[], previous: number[]) {
  metrics.value = metrics.value.map((item, index) => ({ ...item, value: values[index] || 0, change: (values[index] || 0) - (previous[index] || 0), changeText: index === 4 ? '有下单记录' : changeText(values[index] || 0, previous[index] || 0) }))
}
async function loadDashboard() {
  try {
    const data = (await CpsStatisticsApi.getDashboard()) as unknown as CpsDashboardVO
    if (selectedRange.value === 'day') {
      const values = [data.todayOrderCount, money(data.todayCommission), money(data.todayRebate), money(data.todayProfit), data.activeMemberCount]
      const previous = [data.yesterdayOrderCount, money(data.yesterdayCommission), money(data.yesterdayRebate), money(data.yesterdayProfit), 0]
      applyMetrics(values, previous)
      return
    }
    const [startDate, endDate] = getRangeDates()
    const trend = (await CpsStatisticsApi.getTrend({ startDate, endDate, platformCode: 'total' })) as unknown as CpsTrendVO
    const hasToday = (trend.dates || []).includes(endDate)
    const todayValues = hasToday ? [0, 0, 0, 0] : [data.todayOrderCount, money(data.todayCommission), money(data.todayRebate), money(data.todayProfit)]
    const values = [
      (trend.orderCounts || []).reduce((sum, value) => sum + money(value), todayValues[0]),
      (trend.commissions || []).reduce((sum, value) => sum + money(value), todayValues[1]),
      (trend.rebates || []).reduce((sum, value) => sum + money(value), todayValues[2]),
      (trend.profits || []).reduce((sum, value) => sum + money(value), todayValues[3]),
      data.activeMemberCount || 0
    ]
    applyMetrics(values, [0, 0, 0, 0, 0])
  } catch { /* 空态 */ }
}
async function loadTrend() { try { const [startDate, endDate] = getRangeDates(); let data: CpsTrendVO; if (selectedRange.value === 'day') { const dashboard = (await CpsStatisticsApi.getDashboard()) as unknown as CpsDashboardVO; data = { dates: [endDate], orderCounts: [dashboard.todayOrderCount], commissions: [money(dashboard.todayCommission)], rebates: [money(dashboard.todayRebate)], profits: [money(dashboard.todayProfit)] } } else { data = (await CpsStatisticsApi.getTrend({ startDate, endDate, platformCode: 'total' })) as unknown as CpsTrendVO } trendOptions.value = { ...trendOptions.value, xAxis: { type: 'category', boundaryGap: false, data: data.dates || [] }, series: [{ name: '订单数', type: 'line', smooth: true, yAxisIndex: 1, data: data.orderCounts || [], areaStyle: { opacity: 0.08 }, itemStyle: { color: '#2563eb' } }, { name: '佣金（元）', type: 'line', smooth: true, data: data.commissions || [], itemStyle: { color: '#f97316' } }] } as EChartsOption } catch { /* 空图表 */ } }
async function loadPlatforms() { try { const [startDate, endDate] = getRangeDates(); const data = (await CpsStatisticsApi.getPlatformSummary({ startDate, endDate })) as unknown as CpsPlatformSummaryVO[]; const total = data.reduce((sum, item) => sum + money(item.commissionAmount), 0); platforms.value = data.slice(0, 5).map((item, index) => ({ name: item.platformName || item.platformCode, value: money(item.commissionAmount), percent: total ? Math.round((money(item.commissionAmount) / total) * 100) : 0, color: colors[index] })) } catch { platforms.value = [] } }
async function selectRange(range: 'day' | 'week' | '30d') { if (selectedRange.value === range) return; selectedRange.value = range; await Promise.all([loadDashboard(), loadTrend(), loadPlatforms()]); updateTime.value = dayjs().format('MM月DD日 HH:mm') }
function openMobile() { window.open(mobilePreviewUrl.value, '_blank', 'noopener,noreferrer') }
onMounted(async () => { await Promise.all([loadDashboard(), loadTrend(), loadPlatforms()]); updateTime.value = dayjs().format('MM月DD日 HH:mm') })
</script>

<style scoped>
.cps-home { min-height: 100%; padding-bottom: 16px; }
/* 首页主视图 Tabs 导航栏样式 */
.home-tabs-container {
  margin-top: 12px;
}
.home-main-tabs :deep(.el-tabs__header) {
  margin: 0 0 12px 0;
  border-bottom: none;
}
.home-main-tabs :deep(.el-tabs__nav-wrap::after) {
  display: none;
}
.home-main-tabs :deep(.el-tabs__nav) {
  display: flex;
  gap: 8px;
  border: none;
}
.home-main-tabs :deep(.el-tabs__active-bar) {
  display: none;
}
.home-main-tabs :deep(.el-tabs__item) {
  height: 42px;
  line-height: 42px;
  padding: 0 18px !important;
  border-radius: 10px;
  background: #ffffff;
  border: 1px solid var(--el-border-color-light);
  font-weight: 500;
  color: #64748b;
  transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
}
.home-main-tabs :deep(.el-tabs__item:hover) {
  color: #2563eb;
  border-color: #bfdbfe;
  background: #f8fafc;
}
.home-main-tabs :deep(.el-tabs__item.is-active) {
  color: #2563eb;
  font-weight: 650;
  background: #eff6ff;
  border-color: #93c5fd;
  box-shadow: 0 2px 8px rgba(37, 99, 235, 0.08);
}
.home-tab-label {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
}
.tab-label-icon {
  font-size: 16px;
}
.ai-live-badge-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #2563eb;
  box-shadow: 0 0 0 2px rgba(37, 99, 235, 0.25);
  animation: tab-pulse 1.6s infinite;
}
@keyframes tab-pulse {
  0% { transform: scale(0.9); opacity: 0.8; }
  50% { transform: scale(1.3); opacity: 1; }
  100% { transform: scale(0.9); opacity: 0.8; }
}
.ai-feature-pill {
  font-size: 11px;
  font-weight: 700;
  padding: 1px 7px;
  border-radius: 10px;
  background: #dbeafe;
  color: #1d4ed8;
  margin-left: 2px;
}
.welcome-card, .panel-card, .metric-card { border: 1px solid var(--el-border-color-light); border-radius: 10px; }.welcome-card { background: linear-gradient(115deg, #eff6ff, #fff 62%); }.welcome-content, .welcome-copy, .panel-header { display: flex; align-items: center; justify-content: space-between; }.welcome-copy { justify-content: flex-start; gap: 14px; }.welcome-title { color: #172554; font-size: 19px; font-weight: 600; }.welcome-subtitle, .welcome-date, .panel-caption { color: #64748b; font-size: 12px; }.welcome-subtitle { margin-top: 7px; }.welcome-date { align-self: flex-start; margin-top: 4px; }.metric-row, .main-row { margin-top: 12px; }.metric-card { display: flex; align-items: center; min-height: 105px; padding: 18px; }.metric-icon { display: grid; place-items: center; width: 42px; height: 42px; margin-right: 12px; border-radius: 12px; }.metric-blue .metric-icon { color: #2563eb; background: #dbeafe; }.metric-orange .metric-icon { color: #f97316; background: #ffedd5; }.metric-green .metric-icon { color: #16a34a; background: #dcfce7; }.metric-purple .metric-icon { color: #7c3aed; background: #ede9fe; }.metric-cyan .metric-icon { color: #0891b2; background: #cffafe; }.metric-label { color: #64748b; font-size: 13px; }.metric-value { display: block; margin-top: 4px; color: #0f172a; font-size: 24px; font-weight: 650; }.metric-foot { margin-top: 3px; color: #94a3b8; font-size: 11px; }.up { color: #16a34a; }.down { color: #ef4444; }.panel-card { margin-bottom: 12px; }.panel-card :deep(.el-card__header) { padding: 15px 18px; }.panel-card :deep(.el-card__body) { padding: 16px 18px; }.panel-title { color: #1e293b; font-size: 15px; font-weight: 600; }.trend-card :deep(.el-card__body) { padding-top: 4px; }.platform-item + .platform-item { margin-top: 13px; }.platform-name { color: #475569; font-size: 13px; }.platform-dot { display: inline-block; width: 8px; height: 8px; margin-right: 7px; border-radius: 50%; }.platform-value { float: right; color: #334155; font-size: 12px; }.platform-item :deep(.el-progress) { clear: both; padding-top: 5px; }.activity-item { display: flex; gap: 10px; padding: 4px 0 14px; }.activity-item + .activity-item { padding-top: 14px; border-top: 1px solid #f1f5f9; }.activity-mark { display: grid; flex: 0 0 28px; place-items: center; height: 28px; border-radius: 8px; }.mark-warning { color: #d97706; background: #fef3c7; }.mark-success { color: #16a34a; background: #dcfce7; }.mark-info { color: #2563eb; background: #dbeafe; }.activity-title { color: #334155; font-size: 13px; }.activity-time { margin-top: 4px; color: #94a3b8; font-size: 11px; }.mobile-panel :deep(.el-card__body) { padding: 12px; }.phone-stage { display: flex; flex-direction: column; align-items: center; }.phone-shell { width: 238px; padding: 7px; border: 3px solid #1e293b; border-radius: 30px; background: #1e293b; box-shadow: 0 10px 24px rgb(15 23 42 / 16%); }.phone-notch { width: 74px; height: 14px; margin: -1px auto 2px; border-radius: 0 0 10px 10px; background: #1e293b; }.phone-screen { position: relative; overflow: hidden; min-height: 405px; border-radius: 21px; background: #f8fafc; }.phone-topbar { display: flex; justify-content: space-between; padding: 15px 13px 10px; color: #fff; font-size: 12px; background: linear-gradient(135deg, #2563eb, #60a5fa); }.phone-banner { margin: 9px; padding: 14px; border-radius: 12px; color: #fff; background: linear-gradient(135deg, #2563eb, #38bdf8); }.banner-title { font-size: 11px; opacity: .9; }.banner-amount { margin-top: 5px; font-size: 25px; font-weight: 700; }.banner-tip { margin-top: 3px; font-size: 10px; opacity: .8; }.phone-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 4px; padding: 3px 9px 8px; }.phone-action { display: flex; flex-direction: column; align-items: center; gap: 4px; color: #475569; font-size: 10px; }.phone-section-title { display: flex; justify-content: space-between; padding: 8px 11px 5px; color: #334155; font-size: 12px; font-weight: 600; }.phone-section-title span { color: #94a3b8; font-size: 10px; font-weight: 400; }.phone-goods { display: grid; grid-template-columns: repeat(2, 1fr); gap: 7px; padding: 0 9px; }.phone-good { overflow: hidden; border-radius: 8px; background: #fff; }.good-image { display: grid; height: 66px; place-items: center; color: #1e3a8a; font-size: 12px; font-weight: 600; }.good-title { overflow: hidden; padding: 5px 6px 1px; color: #475569; font-size: 10px; text-overflow: ellipsis; white-space: nowrap; }.good-price { padding: 1px 6px 7px; color: #ef4444; font-size: 10px; }.phone-tabs { position: absolute; right: 0; bottom: 0; left: 0; display: grid; grid-template-columns: repeat(4, 1fr); padding: 8px 5px 6px; background: rgb(255 255 255 / 95%); border-top: 1px solid #e2e8f0; }.phone-tab { display: flex; flex-direction: column; align-items: center; gap: 2px; color: #94a3b8; font-size: 9px; cursor: pointer; }.phone-tab.active { color: #2563eb; }.phone-tip { margin-top: 9px; color: #94a3b8; font-size: 11px; }.shortcut-card { margin-top: 12px; }.shortcut-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px 6px; }.shortcut-item { display: flex; flex-direction: column; align-items: center; gap: 6px; color: #475569; font-size: 12px; cursor: pointer; }.shortcut-icon { display: grid; place-items: center; width: 34px; height: 34px; border-radius: 10px; font-size: 17px; }
.range-card { margin-top: 12px; border: 1px solid var(--el-border-color-light); border-radius: 10px; }.range-card :deep(.el-card__body) { padding: 12px 16px; }.range-toolbar { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 8px; }.range-title { color: #1e293b; font-size: 15px; font-weight: 600; }
@media (max-width: 768px) { .welcome-content { display: block; }.welcome-date { margin-top: 12px; }.welcome-title { font-size: 16px; }.metric-card { margin-bottom: 12px; }.phone-shell { width: 260px; } }

/* 首页采用紧凑栅格，避免指标卡片在宽屏下意外换行并产生大片空白 */
.metric-row { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 12px; margin-right: 0 !important; margin-left: 0 !important; }
.metric-row > .el-col { width: auto !important; max-width: none !important; padding-right: 0 !important; padding-left: 0 !important; }
.metric-card { min-height: 92px; padding: 13px 16px; }
.metric-value { font-size: 22px; }
.main-row { margin-top: 12px; }
.trend-card :deep(.el-card__body) { min-height: 250px; }
.mobile-panel { margin-bottom: 8px; }
.mobile-panel :deep(.el-card__body) { padding-top: 8px; padding-bottom: 9px; }
.phone-tip { margin-top: 5px; }
.shortcut-card { margin-top: 8px; }
.shortcut-card :deep(.el-card__body) { padding-top: 12px; padding-bottom: 12px; }
@media (max-width: 1200px) { .metric-row { grid-template-columns: repeat(3, minmax(0, 1fr)); } }
@media (max-width: 768px) { .metric-row { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px; } .metric-card { margin-bottom: 0; } }
@media (max-width: 480px) { .metric-row { grid-template-columns: 1fr; } }

/* 宽屏下让左右两列的底部对齐，避免右侧快捷入口悬空 */
@media (min-width: 1201px) {
  .main-row { align-items: stretch; }
  .main-row > .el-col { display: flex; flex-direction: column; }
  .main-row > .el-col:first-child > .el-row { flex: 1; align-items: stretch; }
  .main-row > .el-col:first-child > .el-row > .el-col { display: flex; }
  .main-row > .el-col:first-child > .el-row > .el-col > .panel-card { width: 100%; }
  .main-row > .el-col:last-child > .shortcut-card { display: flex; flex: 1; flex-direction: column; margin-top: 12px; }
  .main-row > .el-col:last-child > .shortcut-card :deep(.el-card__body) { display: flex; flex: 1; align-items: center; }
}

/* 预览窗口直接加载商城 H5，保持手机外框但不再复制一份静态页面。 */
.phone-screen { height: 405px; min-height: 0; }
.mobile-preview-frame { display: block; width: 100%; height: 100%; border: 0; background: #f8fafc; }
.mobile-preview-state { position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 8px; color: #64748b; background: #f8fafc; font-size: 11px; }
.mobile-preview-error { color: #dc2626; }
.is-loading { animation: mobile-preview-spin 1s linear infinite; }
@keyframes mobile-preview-spin { to { transform: rotate(360deg); } }

/* 商业合作与广告展位样式 */
.ad-card {
  margin-top: 12px;
  border: 1px solid var(--el-border-color-light);
  border-radius: 10px;
  background: #fff;
}
.ad-card :deep(.el-card__header) {
  padding: 10px 16px;
  border-bottom: 1px solid #f1f5f9;
}
.ad-card :deep(.el-card__body) {
  padding: 12px 16px;
}
.ad-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.ad-header-left {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.ad-badge-live {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 7px;
  border-radius: 10px;
  background: #fef2f2;
  color: #ef4444;
  font-size: 11px;
  font-weight: 700;
  border: 1px solid #fee2e2;
}
.live-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #ef4444;
  animation: live-pulse 1.4s infinite;
}
@keyframes live-pulse {
  0% { transform: scale(0.9); opacity: 0.8; }
  50% { transform: scale(1.3); opacity: 1; }
  100% { transform: scale(0.9); opacity: 0.8; }
}
.ad-header-title {
  color: #1e293b;
  font-size: 15px;
  font-weight: 600;
}
.ad-header-desc {
  color: #64748b;
  font-size: 12px;
}
.ad-row {
  margin-right: 0 !important;
  margin-left: 0 !important;
}
.ad-col {
  margin-bottom: 8px;
}
@media (min-width: 992px) {
  .ad-col {
    margin-bottom: 0;
  }
}
.ad-item-box {
  border-radius: 10px;
  overflow: hidden;
  background: #18181b;
  cursor: pointer;
  transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}
.ad-item-box:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.16);
}
.ad-dynamic-img {
  width: 100%;
  height: auto;
  aspect-ratio: 760 / 170;
  object-fit: cover;
  display: block;
}
.ad-dialog-content {
  text-align: center;
  padding: 6px 12px;
}
.ad-dialog-target {
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.ad-dialog-title {
  font-size: 15px;
  font-weight: 600;
  color: #1e293b;
}
.ad-dialog-intro {
  color: #64748b;
  font-size: 13px;
  line-height: 1.6;
  margin-bottom: 16px;
  text-align: left;
}
.ad-dialog-qr-wrap {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 16px;
  background: #f8fafc;
  border-radius: 12px;
  border: 1px solid #e2e8f0;
}
.ad-dialog-qr {
  width: 170px;
  height: 170px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}
.ad-dialog-tip {
  margin-top: 10px;
  font-size: 13px;
  font-weight: 500;
  color: #1e293b;
}
.ad-dialog-note {
  margin-top: 6px;
  font-size: 12px;
  color: #64748b;
}
</style>
