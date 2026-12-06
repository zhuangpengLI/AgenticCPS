<template>
  <ContentWrap>
    <div class="flex flex-wrap items-start justify-between gap-12px">
      <div>
        <div class="flex flex-wrap items-center gap-10px">
          <span class="text-18px font-600 text-gray-900">平台对接中心</span>
          <el-tag size="small" type="primary" effect="plain">接入指引 · 申请模板 · 快速上手</el-tag>
        </div>
        <div class="mt-4px text-12px text-gray-500">
          引导准备平台对接账号资料、申请接口权限、完成官方授权、PID 申请与测试及 API 白名单，直达「平台配置中心」快速接入对应 API 供应商
        </div>
      </div>
      <div class="flex flex-wrap items-center gap-8px">
        <el-button plain @click="toggleGuide">
          {{ guideExpanded ? '收起接入指引' : '展开接入指引' }}
        </el-button>
        <el-button plain @click="openPlatformOnboarding()">前往平台配置中心</el-button>
        <el-button type="primary" data-testid="btn-new-profile" @click="openWizardCreate()">
          <Icon icon="ep:plus" class="mr-5px" /> 新建接入档案
        </el-button>
      </div>
    </div>

    <!-- 极简 3 步指引 + 场景化快速接入模板 -->
    <div
      v-if="guideExpanded"
      data-testid="onboarding-guide-banner"
      class="mt-16px space-y-12px rounded-10px border border-blue-100 bg-gradient-to-r from-blue-50/80 via-indigo-50/50 to-slate-50 p-16px"
    >
      <div class="flex flex-wrap items-center justify-between gap-8px">
        <div class="text-14px font-600 text-gray-800">极简 3 步完成平台对接（零手填模板引导）</div>
        <div class="text-12px text-gray-500">
          外部账号/权限/授权/PID/白名单按模板照着办；加密密钥、推广位与连通测试直达「平台配置中心」落地
        </div>
      </div>
      <div class="grid gap-10px md:grid-cols-3">
        <div
          v-for="step in ONBOARDING_ROADMAP_STEPS"
          :key="step.index"
          class="rounded-8px border border-white/80 bg-white/90 p-12px shadow-2xs"
        >
          <div class="flex items-center gap-6px">
            <span
              class="inline-flex h-20px w-20px items-center justify-center rounded-full bg-blue-600 text-11px font-600 text-white"
            >
              {{ step.index + 1 }}
            </span>
            <span class="text-13px font-600 text-gray-800">{{ step.title }}</span>
          </div>
          <div class="mt-6px text-12px leading-5 text-gray-500">{{ step.shortDesc }}</div>
        </div>
      </div>

      <!-- 一键套用场景模板 -->
      <div data-testid="quick-start-scenarios" class="pt-4px">
        <div class="mb-8px text-12px font-600 text-gray-700">推荐快速接入方案（不知道选哪家？点下方一键套用模板）</div>
        <div class="grid gap-10px sm:grid-cols-2 xl:grid-cols-4">
          <button
            v-for="scene in QUICK_START_SCENARIOS"
            :key="scene.key"
            type="button"
            :data-testid="`quick-scenario-${scene.key}`"
            class="flex cursor-pointer flex-col justify-between rounded-8px border border-white bg-white/95 p-12px text-left transition hover:border-blue-400 hover:shadow-xs"
            @click="applyQuickScenario(scene)"
          >
            <div>
              <div class="flex flex-wrap items-center justify-between gap-4px">
                <span class="text-13px font-600 text-gray-900">{{ scene.title }}</span>
                <el-tag :type="scene.badgeType" size="small" effect="light">{{ scene.badge }}</el-tag>
              </div>
              <div class="mt-6px text-12px leading-5 text-gray-500">{{ scene.desc }}</div>
            </div>
            <div class="mt-8px text-12px font-500 text-blue-600">一键套用并开始引导 →</div>
          </button>
        </div>
      </div>
    </div>
  </ContentWrap>

  <!-- API 供应商维度引导矩阵（主视图） -->
  <ContentWrap data-testid="vendor-guide-matrix">
    <div class="mb-14px flex flex-wrap items-center justify-between gap-12px">
      <el-radio-group v-model="activeVendorTab" size="default" data-testid="vendor-type-tabs">
        <el-radio-button value="all">全部供应商 ({{ vendorGuides.length }})</el-radio-button>
        <el-radio-button value="aggregator">聚合 API 供应商 ({{ vendorCounts.aggregator }})</el-radio-button>
        <el-radio-button value="official">官方直连 API ({{ vendorCounts.official }})</el-radio-button>
        <el-radio-button value="custom">自定义 CPX 平台 ({{ vendorCounts.custom }})</el-radio-button>
        <el-radio-button value="profiles">已建对接档案 ({{ list.length }})</el-radio-button>
      </el-radio-group>

      <div class="flex flex-wrap items-center gap-8px">
        <el-input
          v-model="vendorKeyword"
          clearable
          placeholder="搜索供应商、编码或下游平台"
          class="!w-220px"
        />
        <el-button @click="refreshAll">刷新状态</el-button>
      </div>
    </div>

    <!-- 视图 A：按 API 供应商卡片矩阵 -->
    <div v-if="activeVendorTab !== 'profiles'" v-loading="guidesLoading">
      <el-alert
        v-if="guidesLoadError"
        type="warning"
        show-icon
        :closable="false"
        class="mb-12px"
        title="加载 API 供应商引导清单失败，请检查后端服务状态或点击右侧刷新重试"
      >
        <template #default>
          <el-button size="small" type="primary" plain class="mt-6px" @click="refreshAll">
            重新加载供应商引导
          </el-button>
        </template>
      </el-alert>
      <el-empty v-if="filteredVendorGuides.length === 0" description="暂无匹配的 API 供应商引导" />
      <div v-else class="grid gap-14px md:grid-cols-2 xl:grid-cols-3">
        <div
          v-for="vg in filteredVendorGuides"
          :key="vg.vendorCode"
          :data-testid="`vendor-card-${vg.vendorCode}`"
          class="flex flex-col justify-between rounded-10px border border-gray-200 bg-white p-16px transition hover:border-blue-400 hover:shadow-sm"
        >
          <div>
            <!-- 头部：供应商名称 + 类型 + 接入状态 -->
            <div class="flex items-start justify-between gap-8px">
              <div class="flex min-w-0 items-center gap-10px">
                <el-avatar
                  shape="square"
                  :size="38"
                  class="shrink-0 font-600"
                  :class="
                    vg.vendorType === 'official'
                      ? '!bg-emerald-50 !text-emerald-600'
                      : vg.vendorType === 'custom'
                        ? '!bg-amber-50 !text-amber-600'
                        : '!bg-blue-50 !text-blue-600'
                  "
                >
                  {{ vg.vendorName.slice(0, 1) }}
                </el-avatar>
                <div class="min-w-0">
                  <div class="flex items-center gap-6px">
                    <span class="truncate font-600 text-gray-900">{{ vg.vendorName }}</span>
                    <el-tag
                      :type="(VENDOR_TYPE_META[vg.vendorType] || VENDOR_TYPE_META.aggregator).tagType"
                      size="small"
                      effect="plain"
                    >
                      {{ vg.vendorType === 'aggregator' ? '聚合商' : vg.vendorType === 'official' ? '官方API' : '自定义' }}
                    </el-tag>
                  </div>
                  <div class="mt-2px text-12px text-gray-400">
                    {{ vg.vendorCode }} · {{ vg.category }}
                  </div>
                </div>
              </div>
              <el-tag
                v-if="vg.existingOnboardingStage"
                :type="stageTagType(vg.existingOnboardingStage)"
                size="small"
              >
                {{ vg.existingOnboardingStageLabel }}
              </el-tag>
              <el-tag v-else type="info" size="small" effect="plain">未建档</el-tag>
            </div>

            <div class="mt-10px text-12px leading-5 text-gray-600">{{ vg.tagline }}</div>

            <!-- 推荐场景 + 预计耗时 -->
            <div v-if="vg.recommendedScene || vg.estimatedTime" class="mt-8px flex flex-wrap items-center gap-6px">
              <el-tag v-if="vg.recommendedScene" size="small" type="success" effect="light">
                {{ vg.recommendedScene }}
              </el-tag>
              <el-tag v-if="vg.estimatedTime" size="small" type="info" effect="plain">
                预计 {{ vg.estimatedTime }}
              </el-tag>
              <el-tag v-if="vg.requiresCallback === false" size="small" type="info" effect="plain">
                免回调配置
              </el-tag>
            </div>

            <!-- 接口能力标签 -->
            <div v-if="vg.capabilities.length > 0" class="mt-10px flex flex-wrap gap-5px">
              <el-tag
                v-for="cap in vg.capabilities.slice(0, 5)"
                :key="cap"
                size="small"
                type="info"
                effect="light"
              >
                {{ cap }}
              </el-tag>
            </div>

            <!-- 覆盖下游平台与平台侧运行状态矩阵（点击直达平台配置中心） -->
            <div
              v-if="vg.supportedPlatforms.length > 0"
              class="mt-12px rounded-8px border border-gray-100 bg-gray-50/80 p-10px"
            >
              <div class="mb-6px flex items-center justify-between text-11px text-gray-500">
                <span>覆盖下游平台（点击直达平台侧配置）</span>
                <span>{{ vg.supportedPlatforms.length }} 个平台</span>
              </div>
              <div class="flex flex-wrap gap-6px">
                <el-tooltip
                  v-for="sp in vg.supportedPlatforms"
                  :key="sp.platformCode"
                  placement="top"
                  :content="formatPlatformTooltip(sp.platformName, sp.runtimeStatus)"
                >
                  <button
                    type="button"
                    :data-testid="`vendor-${vg.vendorCode}-platform-${sp.platformCode}`"
                    class="inline-flex cursor-pointer items-center gap-4px rounded-6px border px-8px py-3px text-12px transition hover:shadow-2xs"
                    :class="platformPillClass(sp.runtimeStatus)"
                    @click="openPlatformOnboarding(sp.platformCode, vg.vendorCode, suggestPlatformStep(sp.runtimeStatus))"
                  >
                    <span>{{ sp.platformName }}</span>
                    <span class="text-10px opacity-80">
                      {{ runtimeEntryMeta(sp.runtimeStatus).label }}
                    </span>
                  </button>
                </el-tooltip>
              </div>
            </div>

            <!-- 准备度与双维度待办摘要 -->
            <div class="mt-12px flex flex-wrap items-center justify-between gap-8px text-12px">
              <div class="flex flex-wrap gap-6px">
                <el-tag size="small" type="warning" effect="plain">
                  外部资格/材料 {{ vg.eligibilityItems.length }} 项
                </el-tag>
                <el-tag
                  v-if="vg.supportedPlatforms.length > 0"
                  size="small"
                  :type="(vg.platformSidePendingCount ?? 0) > 0 ? 'primary' : 'success'"
                  effect="plain"
                >
                  平台侧待配 {{ vg.platformSidePendingCount ?? 0 }} 个平台
                </el-tag>
              </div>
              <span v-if="vg.existingReadinessPercent != null" class="font-600 text-gray-700">
                准备度 {{ vg.existingReadinessPercent }}%
              </span>
            </div>
          </div>

          <!-- 底部操作栏 -->
          <div class="mt-14px flex flex-wrap items-center justify-between gap-6px border-t border-gray-100 pt-10px">
            <div class="flex items-center gap-6px">
              <el-button
                type="primary"
                size="small"
                :data-testid="`btn-start-vendor-${vg.vendorCode}`"
                @click="openVendorOnboarding(vg)"
              >
                {{ vg.existingProfileId ? '继续接入引导' : '按此供应商接入' }}
              </el-button>
              <el-button
                v-if="vg.existingProfileId"
                size="small"
                plain
                @click="openPreflightById(vg.existingProfileId)"
              >
                预检
              </el-button>
            </div>
            <el-button
              v-if="vg.vendorCode !== 'custom' && vg.supportedPlatforms.length > 0"
              link
              type="primary"
              size="small"
              :data-testid="`btn-vendor-platform-config-${vg.vendorCode}`"
              @click="
                openPlatformOnboarding(
                  vg.supportedPlatforms[0].platformCode,
                  vg.vendorCode,
                  'vendor'
                )
              "
            >
              平台侧配凭证 →
            </el-button>
            <el-link
              v-else-if="vg.officialPortalUrl"
              :href="vg.officialPortalUrl"
              target="_blank"
              type="primary"
              class="text-12px"
            >
              开放平台 ↗
            </el-link>
          </div>
        </div>
      </div>
    </div>

    <!-- 视图 B：已建对接档案列表（支持阶段筛选、快速启停与预检） -->
    <div v-else>
      <div class="mb-14px flex flex-wrap items-center justify-between gap-10px">
        <div class="flex flex-wrap items-center gap-8px">
          <el-tag type="info" effect="plain">共 {{ list.length }} 个档案</el-tag>
          <el-tag type="success" effect="plain">已启用 {{ stats.enabled }}</el-tag>
          <el-tag type="primary" effect="plain">已就绪待启用 {{ stats.ready }}</el-tag>
          <el-tag v-if="stats.inProgress > 0" type="warning" effect="plain">
            待完善 {{ stats.inProgress }}
          </el-tag>
        </div>
        <div class="flex flex-wrap items-center gap-8px">
          <el-select v-model="filters.stage" clearable placeholder="接入阶段" class="!w-140px">
            <el-option
              v-for="opt in ONBOARDING_STAGE_OPTIONS"
              :key="opt.value"
              :label="opt.label"
              :value="opt.value"
            />
          </el-select>
          <el-select v-model="filters.status" clearable placeholder="运行状态" class="!w-120px">
            <el-option label="已启用" :value="1" />
            <el-option label="未启用" :value="0" />
          </el-select>
          <el-button @click="resetFilters">重置</el-button>
        </div>
      </div>

      <div v-loading="loading">
        <el-empty v-if="filteredList.length === 0" description="暂无已创建的平台对接档案，请在供应商视图选择一家供应商开始接入" />
        <div v-else class="grid gap-14px sm:grid-cols-2 xl:grid-cols-3">
          <div
            v-for="item in filteredList"
            :key="item.id"
            :data-testid="`profile-card-${item.platformCode}`"
            class="flex flex-col justify-between rounded-10px border border-gray-200 bg-white p-16px transition hover:border-blue-300 hover:shadow-sm"
          >
            <div>
              <div class="flex items-start justify-between gap-8px">
                <div class="flex min-w-0 items-center gap-10px">
                  <el-avatar :src="item.platformLogo" shape="square" :size="36">
                    {{ item.platformName?.slice(0, 1) }}
                  </el-avatar>
                  <div class="min-w-0">
                    <div class="truncate font-600 text-gray-900">{{ item.platformName }}</div>
                    <div class="flex items-center gap-6px text-12px text-gray-500">
                      <span>{{ item.platformCode }}</span>
                      <el-button
                        link
                        type="primary"
                        size="small"
                        class="!h-auto !p-0 text-11px"
                        @click="copyText(item.platformCode, '已复制档案编码')"
                      >
                        复制
                      </el-button>
                    </div>
                  </div>
                </div>
                <div class="flex shrink-0 items-center gap-6px">
                  <el-tag :type="stageTagType(item.onboardingStage)" size="small">
                    {{ item.onboardingStageLabel || '待准备' }}
                  </el-tag>
                  <el-tag :type="item.status === 1 ? 'success' : 'info'" size="small" effect="plain">
                    {{ item.status === 1 ? '启用' : '禁用' }}
                  </el-tag>
                </div>
              </div>

              <div class="mt-12px">
                <el-tooltip
                  placement="top"
                  :content="
                    item.missingItems?.length
                      ? `待完善：${item.missingItems.join('；')}`
                      : '所有必填对接检查项已就绪'
                  "
                >
                  <div>
                    <div class="mb-4px flex items-center justify-between text-12px">
                      <span class="text-gray-500">对接准备度</span>
                      <span class="font-600 text-gray-800">{{ item.readinessPercent ?? 0 }}%</span>
                    </div>
                    <el-progress
                      :percentage="item.readinessPercent ?? 0"
                      :stroke-width="6"
                      :show-text="false"
                      :status="item.preflightPassed ? 'success' : undefined"
                    />
                  </div>
                </el-tooltip>
              </div>

              <div class="mt-12px flex flex-wrap gap-6px">
                <el-tag
                  size="small"
                  :type="
                    item.eligibilityTotalCount > 0 &&
                    item.eligibilityDoneCount === item.eligibilityTotalCount
                      ? 'success'
                      : 'warning'
                  "
                  effect="light"
                >
                  资格 {{ item.eligibilityDoneCount ?? 0 }}/{{ item.eligibilityTotalCount ?? 0 }}
                </el-tag>
                <el-tag
                  size="small"
                  :type="
                    item.materialTotalCount > 0 && item.materialDoneCount === item.materialTotalCount
                      ? 'success'
                      : 'warning'
                  "
                  effect="light"
                >
                  材料 {{ item.materialDoneCount ?? 0 }}/{{ item.materialTotalCount ?? 0 }}
                </el-tag>
                <el-tag size="small" :type="item.whitelistConfigured ? 'success' : 'danger'" effect="light">
                  白名单 {{ item.whitelistConfigured ? '已确认' : '待配置' }}
                </el-tag>
                <el-tag size="small" :type="healthTagType(item.healthStatus)" effect="plain">
                  {{ healthLabel(item.healthStatus) }}
                </el-tag>
              </div>

              <div class="mt-12px space-y-4px text-12px text-gray-600">
                <div class="truncate">
                  API 供应商：{{ item.vendorName || item.vendorCode || '-' }}
                </div>
                <div class="truncate">支持模型：{{ item.supportedMethods || '未配置' }}</div>
                <div class="flex items-center justify-between gap-6px">
                  <span class="truncate">回调：{{ item.callbackUrl || '未配置' }}</span>
                  <el-button
                    v-if="item.callbackUrl"
                    link
                    type="primary"
                    size="small"
                    class="shrink-0 !p-0 text-11px"
                    @click="copyText(item.callbackUrl, '已复制回调地址')"
                  >
                    复制
                  </el-button>
                </div>
              </div>
            </div>

            <div class="mt-14px flex flex-wrap items-center justify-between gap-6px border-t border-gray-100 pt-10px">
              <div class="flex items-center gap-4px">
                <el-button
                  link
                  type="primary"
                  :data-testid="`btn-continue-${item.platformCode}`"
                  @click="openWizardEdit(item, suggestNextStep(item))"
                >
                  继续配置
                </el-button>
                <el-button
                  link
                  type="primary"
                  :data-testid="`btn-preflight-${item.platformCode}`"
                  @click="openPreflight(item)"
                >
                  预检
                </el-button>
                <el-button
                  link
                  :type="item.status === 1 ? 'warning' : 'success'"
                  @click="handleToggleStatus(item)"
                >
                  {{ item.status === 1 ? '禁用' : '启用' }}
                </el-button>
              </div>
              <el-button
                link
                type="primary"
                @click="openPlatformOnboarding(item.targetPlatformCodes?.[0] || item.platformCode, item.vendorCode, 'vendor')"
              >
                平台配置中心 →
              </el-button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </ContentWrap>

  <OnboardingWizardDrawer
    ref="wizardRef"
    :vendor-guides="vendorGuides"
    @saved="handleSaved"
    @refresh-guides="loadVendorGuides"
    @open-platform-onboarding="openPlatformOnboarding"
  />

  <PreflightDialog
    ref="preflightDialogRef"
    @fix="openWizardEdit"
    @open-platform-onboarding="openPlatformOnboarding"
  />
</template>

<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRouter } from 'vue-router'
import {
  CpxTaskApi,
  type CpxPlatformProfileRespVO,
  type CpxPlatformRuntimeEntryVO,
  type CpxVendorGuideRespVO
} from '@/api/cpx/task'
import OnboardingWizardDrawer from './components/OnboardingWizardDrawer.vue'
import PreflightDialog from './components/PreflightDialog.vue'
import {
  ONBOARDING_ROADMAP_STEPS,
  ONBOARDING_STAGE_OPTIONS,
  QUICK_START_SCENARIOS,
  VENDOR_TYPE_META,
  type QuickStartScenario,
  buildPlatformOnboardingQuery,
  buildSaveModelFromProfile,
  healthLabel,
  healthTagType,
  runtimeEntryMeta,
  stageTagType
} from './model'

defineOptions({ name: 'CpxPlatformProfileIndex' })

const router = useRouter()
const loading = ref(false)
const guidesLoading = ref(false)
const guidesLoadError = ref(false)
const list = ref<CpxPlatformProfileRespVO[]>([])
const vendorGuides = ref<CpxVendorGuideRespVO[]>([])
const activeVendorTab = ref<'all' | 'aggregator' | 'official' | 'custom' | 'profiles'>('all')
const vendorKeyword = ref('')
const guideExpanded = ref(true)
const userToggledGuide = ref(false)

const wizardRef = ref<InstanceType<typeof OnboardingWizardDrawer>>()
const preflightDialogRef = ref<InstanceType<typeof PreflightDialog>>()

const filters = reactive<{
  stage: string
  status: number | undefined
}>({
  stage: '',
  status: undefined
})

const toggleGuide = () => {
  userToggledGuide.value = true
  guideExpanded.value = !guideExpanded.value
}

const vendorCounts = computed(() => {
  let aggregator = 0
  let official = 0
  let custom = 0
  vendorGuides.value.forEach((vg) => {
    if (vg.vendorType === 'aggregator') aggregator++
    else if (vg.vendorType === 'official') official++
    else custom++
  })
  return { aggregator, official, custom }
})

const filteredVendorGuides = computed(() => {
  const kw = vendorKeyword.value.trim().toLowerCase()
  return vendorGuides.value.filter((vg) => {
    if (activeVendorTab.value !== 'all' && activeVendorTab.value !== 'profiles') {
      if (vg.vendorType !== activeVendorTab.value) return false
    }
    if (kw) {
      const hitSelf =
        vg.vendorName.toLowerCase().includes(kw) ||
        vg.vendorCode.toLowerCase().includes(kw) ||
        (vg.category || '').toLowerCase().includes(kw)
      const hitPlatform = vg.supportedPlatforms.some(
        (sp) =>
          sp.platformName.toLowerCase().includes(kw) || sp.platformCode.toLowerCase().includes(kw)
      )
      if (!hitSelf && !hitPlatform) return false
    }
    return true
  })
})

const stats = computed(() => {
  let enabled = 0
  let ready = 0
  let inProgress = 0
  list.value.forEach((item) => {
    if (item.status === 1) enabled++
    else if (item.preflightPassed) ready++
    else inProgress++
  })
  return { enabled, ready, inProgress }
})

const filteredList = computed(() => {
  const kw = vendorKeyword.value.trim().toLowerCase()
  return list.value.filter((item) => {
    if (kw) {
      const match =
        (item.platformName || '').toLowerCase().includes(kw) ||
        (item.platformCode || '').toLowerCase().includes(kw) ||
        (item.vendorName || '').toLowerCase().includes(kw)
      if (!match) return false
    }
    if (filters.stage && item.onboardingStage !== filters.stage) {
      return false
    }
    if (filters.status !== undefined && item.status !== filters.status) {
      return false
    }
    return true
  })
})

const getList = async () => {
  loading.value = true
  try {
    const data = await CpxTaskApi.listPlatformProfiles()
    list.value = data || []
    if (list.value.length > 0 && !userToggledGuide.value) {
      guideExpanded.value = false
    }
  } finally {
    loading.value = false
  }
}

const loadVendorGuides = async () => {
  guidesLoading.value = true
  guidesLoadError.value = false
  try {
    const data = await CpxTaskApi.listVendorGuides()
    vendorGuides.value = data || []
  } catch {
    vendorGuides.value = []
    guidesLoadError.value = true
  } finally {
    guidesLoading.value = false
  }
}

const refreshAll = async () => {
  await Promise.all([getList(), loadVendorGuides()])
}

const resetFilters = () => {
  vendorKeyword.value = ''
  filters.stage = ''
  filters.status = undefined
}

const openWizardCreate = (vendorGuide?: CpxVendorGuideRespVO, overridePlatforms?: string[]) => {
  wizardRef.value?.openCreate(vendorGuide, 0, overridePlatforms)
}

const applyQuickScenario = (scene: QuickStartScenario) => {
  const matchedGuide = vendorGuides.value.find((vg) => vg.vendorCode === scene.vendorCode)
  if (!matchedGuide) {
    ElMessage.warning('正在加载供应商引导模板，请稍后重试')
    void loadVendorGuides()
    return
  }
  if (matchedGuide.existingProfileId) {
    const existing = list.value.find((item) => item.id === matchedGuide.existingProfileId)
    if (existing) {
      openWizardEdit(existing, suggestNextStep(existing))
      return
    }
  }
  openWizardCreate(matchedGuide, scene.platformCodes)
}

const openWizardEdit = (profile: CpxPlatformProfileRespVO, stepIndex = 0) => {
  wizardRef.value?.openEdit(profile, stepIndex)
}

const openVendorOnboarding = (vg: CpxVendorGuideRespVO) => {
  if (vg.existingProfileId) {
    const existing = list.value.find((item) => item.id === vg.existingProfileId)
    if (existing) {
      openWizardEdit(existing, suggestNextStep(existing))
      return
    }
  }
  openWizardCreate(vg)
}

const openPreflight = (profile: CpxPlatformProfileRespVO) => {
  preflightDialogRef.value?.open(profile)
}

const openPreflightById = (profileId: number) => {
  const found = list.value.find((item) => item.id === profileId)
  if (found) openPreflight(found)
}

const suggestNextStep = (profile: CpxPlatformProfileRespVO): number => {
  switch (profile.onboardingStage) {
    case 'ELIGIBILITY_CHECK':
    case 'MATERIALS_PENDING':
    case 'WHITELIST_PENDING':
      return 1
    case 'NEEDS_PREFLIGHT':
    case 'READY':
    case 'ENABLED':
      return 2
    default:
      return 0
  }
}

const suggestPlatformStep = (rt?: CpxPlatformRuntimeEntryVO): string => {
  if (!rt || !rt.credentialsConfigured) return 'vendor'
  if (!rt.adzoneConfigured) return 'adzone'
  if (!rt.rebateConfigured) return 'rebate'
  return 'review'
}

const platformPillClass = (rt?: CpxPlatformRuntimeEntryVO) => {
  const meta = runtimeEntryMeta(rt)
  switch (meta.tagType) {
    case 'success':
      return 'border-emerald-200 bg-emerald-50 text-emerald-700'
    case 'primary':
      return 'border-blue-200 bg-blue-50 text-blue-700'
    case 'warning':
      return 'border-amber-200 bg-amber-50 text-amber-700'
    case 'danger':
      return 'border-red-200 bg-red-50 text-red-700'
    default:
      return 'border-gray-200 bg-white text-gray-600'
  }
}

const formatPlatformTooltip = (name: string, rt?: CpxPlatformRuntimeEntryVO) => {
  if (!rt) return `${name}：点击前往平台配置中心配置`
  const parts = [
    `${name}`,
    `凭证：${rt.credentialsConfigured ? '已配置' : '待配置'}`,
    `推广位：${rt.adzoneConfigured ? '已配置' : '待配置'}`,
    `返利：${rt.rebateConfigured ? '已配置' : '待配置'}`,
    `点击直达平台配置中心`
  ]
  return parts.join(' ｜ ')
}

const handleToggleStatus = async (item: CpxPlatformProfileRespVO) => {
  if (item.status === 1) {
    await ElMessageBox.confirm(`确定禁用对接档案「${item.platformName}」吗？`, '请确认', {
      type: 'warning'
    })
    const payload = buildSaveModelFromProfile(item)
    payload.status = 0
    await CpxTaskApi.updatePlatformProfile(payload)
    ElMessage.success('对接档案已禁用')
    await refreshAll()
    return
  }

  if (!item.preflightPassed) {
    ElMessage.warning('该档案尚未通过接入预检，请先在预检面板修复阻断项后再启用')
    openPreflight(item)
    return
  }
  const payload = buildSaveModelFromProfile(item)
  payload.status = 1
  await CpxTaskApi.updatePlatformProfile(payload)
  ElMessage.success('对接档案已启用')
  await refreshAll()
}

const handleSaved = () => {
  void refreshAll()
}

const openPlatformOnboarding = (platformCode?: string, vendorCode?: string, step?: string) => {
  const query = buildPlatformOnboardingQuery(platformCode, vendorCode, step)
  void router.push({ path: '/cps-config/platform-onboarding', query })
}

const copyText = async (value?: string, successMsg = '已复制') => {
  if (!value) return
  try {
    await navigator.clipboard.writeText(value)
    ElMessage.success(successMsg)
  } catch {
    ElMessage.info(value)
  }
}

onMounted(() => {
  void refreshAll()
})
</script>
