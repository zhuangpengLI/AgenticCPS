<template>
  <ContentWrap>
    <div class="flex flex-wrap items-start justify-between gap-12px">
      <div>
        <div class="flex items-center gap-10px">
          <span class="text-18px font-600 text-gray-900">平台对接中心</span>
          <el-tag size="small" type="primary" effect="plain">接入准备与白名单治理</el-tag>
        </div>
        <div class="mt-4px text-12px text-gray-500">
          引导完成平台接入资格核验、接入材料准备、IP/域名白名单及回调验签配置，供任务、资讯与平台配置中心复用
        </div>
      </div>
      <div class="flex flex-wrap items-center gap-8px">
        <el-button plain @click="toggleGuide">
          {{ guideExpanded ? '收起接入指引' : '展开接入指引' }}
        </el-button>
        <el-button plain @click="openPlatformOnboarding()">前往平台配置中心</el-button>
        <el-button type="primary" data-testid="btn-new-profile" @click="openWizardCreate()">
          <Icon icon="ep:plus" class="mr-5px" /> 新建平台档案
        </el-button>
      </div>
    </div>

    <!-- 5 步标准接入指引横幅 -->
    <div
      v-if="guideExpanded"
      data-testid="onboarding-guide-banner"
      class="mt-16px rounded-10px border border-blue-100 bg-gradient-to-r from-blue-50/80 via-indigo-50/50 to-slate-50 p-16px"
    >
      <div class="mb-12px flex flex-wrap items-center justify-between gap-8px">
        <div class="text-14px font-600 text-gray-800">平台标准接入 5 步走</div>
        <div class="text-12px text-gray-500">
          提示：本页聚焦接入前准备与白名单/回调配置；真实 AppSecret / Token 密钥请在「平台配置中心」加密录入
        </div>
      </div>
      <div class="grid gap-10px md:grid-cols-5">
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
    </div>
  </ContentWrap>

  <!-- 空态：从平台预设模板快速开始 -->
  <ContentWrap v-if="!loading && list.length === 0" data-testid="empty-template-gallery">
    <div class="mb-16px flex flex-wrap items-center justify-between gap-10px">
      <div>
        <div class="text-16px font-600 text-gray-900">还没有平台对接档案？选择一个平台模板快速开始</div>
        <div class="mt-4px text-12px text-gray-500">
          模板已内置各平台主体资质要求、接入材料清单、白名单配置要点与推荐回调路径，可一键带入并按需调整
        </div>
      </div>
      <el-button type="primary" plain @click="openWizardCreate()">从空白自定义创建</el-button>
    </div>

    <div v-loading="templatesLoading" class="grid gap-14px sm:grid-cols-2 xl:grid-cols-3">
      <div
        v-for="tpl in templates"
        :key="tpl.templateCode"
        :data-testid="`template-card-${tpl.templateCode}`"
        class="flex flex-col justify-between rounded-10px border border-gray-200 bg-white p-16px transition hover:border-blue-400 hover:shadow-sm"
      >
        <div>
          <div class="flex items-center justify-between gap-8px">
            <div class="flex items-center gap-10px">
              <el-avatar shape="square" :size="36" class="!bg-blue-50 !text-blue-600 font-600">
                {{ tpl.platformName.slice(0, 1) }}
              </el-avatar>
              <div>
                <div class="font-600 text-gray-900">{{ tpl.platformName }}</div>
                <div class="text-12px text-gray-400">{{ tpl.platformCode || 'custom' }}</div>
              </div>
            </div>
            <el-tag size="small" effect="plain">{{ tpl.category }}</el-tag>
          </div>
          <div class="mt-10px text-12px leading-5 text-gray-600">{{ tpl.tagline }}</div>
          <div class="mt-12px flex flex-wrap gap-6px">
            <el-tag size="small" type="info" effect="light">
              计费：{{ tpl.recommendedMethods }}
            </el-tag>
            <el-tag size="small" type="primary" effect="light">
              资格核验 {{ tpl.eligibilityItems.length }} 项
            </el-tag>
            <el-tag size="small" type="success" effect="light">
              材料清单 {{ tpl.materialItems.length }} 项
            </el-tag>
          </div>
        </div>
        <div class="mt-14px flex items-center justify-between border-t border-gray-100 pt-12px">
          <span class="truncate text-12px text-gray-400">
            {{ tpl.officialPortalName || '支持白名单与回调预检' }}
          </span>
          <el-button
            type="primary"
            size="small"
            :data-testid="`btn-start-template-${tpl.templateCode}`"
            @click="openWizardCreate(tpl)"
          >
            按此模板接入
          </el-button>
        </div>
      </div>
    </div>
  </ContentWrap>

  <!-- 已有平台档案列表 -->
  <ContentWrap v-else>
    <!-- 汇总与筛选 -->
    <div class="mb-16px flex flex-wrap items-center justify-between gap-12px">
      <div class="flex flex-wrap items-center gap-8px">
        <el-tag type="info" effect="plain">共 {{ list.length }} 个平台</el-tag>
        <el-tag type="success" effect="plain">已启用 {{ stats.enabled }}</el-tag>
        <el-tag type="primary" effect="plain">已就绪待启用 {{ stats.ready }}</el-tag>
        <el-tag v-if="stats.inProgress > 0" type="warning" effect="plain">
          待完善 {{ stats.inProgress }}
        </el-tag>
      </div>
      <div class="flex flex-wrap items-center gap-8px">
        <el-input
          v-model="filters.keyword"
          clearable
          placeholder="搜索平台名称或编码"
          class="!w-200px"
        />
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
        <el-button @click="getList">刷新</el-button>
      </div>
    </div>

    <div v-loading="loading">
      <el-empty v-if="filteredList.length === 0" description="没有匹配筛选条件的平台档案" />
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
                      @click="copyText(item.platformCode, '已复制平台编码')"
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

            <!-- 准备度进度条与缺失项提示 -->
            <div class="mt-14px">
              <el-tooltip
                placement="top"
                :content="
                  item.missingItems?.length
                    ? `待完善：${item.missingItems.join('；')}`
                    : '所有必填接入检查项已就绪'
                "
              >
                <div>
                  <div class="mb-4px flex items-center justify-between text-12px">
                    <span class="text-gray-500">接入准备度</span>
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

            <!-- 关键步骤状态摘要 -->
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

            <!-- 关键连接信息 -->
            <div class="mt-12px space-y-4px text-12px text-gray-600">
              <div class="truncate">支持模型：{{ item.supportedMethods || '未配置' }}</div>
              <div class="truncate">API：{{ item.apiBaseUrl || '-' }}</div>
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
              <div class="truncate text-gray-400">
                出口 IP 白名单：{{
                  item.onboardingGuide?.whitelistConfig?.serverOutboundIps?.length
                    ? `${item.onboardingGuide.whitelistConfig.serverOutboundIps.length} 个已登记`
                    : '尚未登记'
                }}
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
                接入预检
              </el-button>
              <el-button
                link
                :type="item.status === 1 ? 'warning' : 'success'"
                @click="handleToggleStatus(item)"
              >
                {{ item.status === 1 ? '禁用' : '启用' }}
              </el-button>
            </div>
            <el-button link type="info" @click="openPlatformOnboarding(item.platformCode)">
              配置中心 →
            </el-button>
          </div>
        </div>
      </div>
    </div>
  </ContentWrap>

  <OnboardingWizardDrawer
    ref="wizardRef"
    :templates="templates"
    @saved="handleSaved"
    @open-platform-onboarding="openPlatformOnboarding"
  />

  <PreflightDialog ref="preflightDialogRef" @fix="openWizardEdit" />
</template>

<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRouter } from 'vue-router'
import {
  CpxTaskApi,
  type CpxPlatformProfileRespVO,
  type CpxPlatformTemplateVO
} from '@/api/cpx/task'
import OnboardingWizardDrawer from './components/OnboardingWizardDrawer.vue'
import PreflightDialog from './components/PreflightDialog.vue'
import {
  ONBOARDING_ROADMAP_STEPS,
  ONBOARDING_STAGE_OPTIONS,
  buildSaveModelFromProfile,
  healthLabel,
  healthTagType,
  stageTagType
} from './model'

defineOptions({ name: 'CpxPlatformProfileIndex' })

const router = useRouter()
const loading = ref(false)
const templatesLoading = ref(false)
const list = ref<CpxPlatformProfileRespVO[]>([])
const templates = ref<CpxPlatformTemplateVO[]>([])
const guideExpanded = ref(true)
const userToggledGuide = ref(false)

const toggleGuide = () => {
  userToggledGuide.value = true
  guideExpanded.value = !guideExpanded.value
}

const wizardRef = ref<InstanceType<typeof OnboardingWizardDrawer>>()
const preflightDialogRef = ref<InstanceType<typeof PreflightDialog>>()

const filters = reactive<{
  keyword: string
  stage: string
  status: number | undefined
}>({
  keyword: '',
  stage: '',
  status: undefined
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
  const kw = filters.keyword.trim().toLowerCase()
  return list.value.filter((item) => {
    if (kw) {
      const nameMatch = (item.platformName || '').toLowerCase().includes(kw)
      const codeMatch = (item.platformCode || '').toLowerCase().includes(kw)
      if (!nameMatch && !codeMatch) return false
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

const loadTemplates = async () => {
  templatesLoading.value = true
  try {
    const data = await CpxTaskApi.listPlatformTemplates()
    templates.value = data || []
  } catch {
    templates.value = []
  } finally {
    templatesLoading.value = false
  }
}

const resetFilters = () => {
  filters.keyword = ''
  filters.stage = ''
  filters.status = undefined
}

const openWizardCreate = (template?: CpxPlatformTemplateVO) => {
  wizardRef.value?.openCreate(template, 0)
}

const openWizardEdit = (profile: CpxPlatformProfileRespVO, stepIndex = 0) => {
  wizardRef.value?.openEdit(profile, stepIndex)
}

const openPreflight = (profile: CpxPlatformProfileRespVO) => {
  preflightDialogRef.value?.open(profile)
}

const suggestNextStep = (profile: CpxPlatformProfileRespVO): number => {
  switch (profile.onboardingStage) {
    case 'ELIGIBILITY_CHECK':
      return 1
    case 'MATERIALS_PENDING':
      return 2
    case 'WHITELIST_PENDING':
      return 3
    case 'NEEDS_PREFLIGHT':
    case 'READY':
      return 4
    default:
      return 0
  }
}

const handleToggleStatus = async (item: CpxPlatformProfileRespVO) => {
  if (item.status === 1) {
    await ElMessageBox.confirm(`确定禁用平台档案「${item.platformName}」吗？`, '请确认', {
      type: 'warning'
    })
    const payload = buildSaveModelFromProfile(item)
    payload.status = 0
    await CpxTaskApi.updatePlatformProfile(payload)
    ElMessage.success('平台档案已禁用')
    await getList()
    return
  }

  if (!item.preflightPassed) {
    ElMessage.warning('该平台尚未通过接入预检，请先在预检面板修复阻断项后再启用')
    openPreflight(item)
    return
  }
  const payload = buildSaveModelFromProfile(item)
  payload.status = 1
  await CpxTaskApi.updatePlatformProfile(payload)
  ElMessage.success('平台档案已启用')
  await getList()
}

const handleSaved = () => {
  void getList()
}

const openPlatformOnboarding = (platformCode?: string) => {
  const query = platformCode ? { mode: 'edit', platformCode } : {}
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
  void Promise.all([getList(), loadTemplates()])
})
</script>
