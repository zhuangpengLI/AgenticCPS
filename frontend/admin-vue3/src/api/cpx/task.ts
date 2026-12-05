import request from '@/config/axios'

export type CpxPromotionMethod = 'CPS' | 'CPA' | 'CPL' | 'CPM' | 'CPC' | 'OCPA' | 'OCPC' | 'MIXED'

export const CPX_PROMOTION_METHOD_OPTIONS = [
  { label: 'CPS 成交返利', value: 'CPS' },
  { label: 'CPA 有效动作', value: 'CPA' },
  { label: 'CPL 有效线索', value: 'CPL' },
  { label: 'CPM 有效曝光', value: 'CPM' },
  { label: 'CPC 有效点击', value: 'CPC' },
  { label: 'oCPA 优化转化', value: 'OCPA' },
  { label: 'oCPC 优化点击', value: 'OCPC' },
  { label: 'MIXED 混合展示', value: 'MIXED' }
]

export type CpxEligibilityStatus = 'PENDING' | 'APPLYING' | 'SATISFIED' | 'NOT_APPLICABLE'
export type CpxMaterialStatus = 'NOT_READY' | 'READY' | 'VERIFIED'
export type CpxPreflightLevel = 'PASS' | 'WARN' | 'BLOCK'

export interface CpxPlatformEligibilityItem {
  key: string
  title: string
  category: string
  description?: string
  officialGuideUrl?: string
  required: boolean
  status: CpxEligibilityStatus
  remark?: string
  custom?: boolean
}

export interface CpxPlatformMaterialItem {
  key: string
  title: string
  description?: string
  obtainPath?: string
  required: boolean
  sensitive?: boolean
  status: CpxMaterialStatus
  referenceHint?: string
  remark?: string
  custom?: boolean
}

export interface CpxPlatformWhitelistConfig {
  serverOutboundIps: string[]
  platformCallbackIps: string[]
  oauthRedirectDomains: string[]
  safeDomains: string[]
  callbackSignAlgorithm?: string
  callbackSignHeader?: string
  whitelistConfirmed: boolean
  remark?: string
}

export interface CpxPlatformLastPreflight {
  checkedAt?: string
  passed?: boolean
  readinessPercent?: number
  blockingCount?: number
  warningCount?: number
  summary?: string
}

export interface CpxPlatformOnboardingGuide {
  schemaVersion?: number
  templateCode?: string
  eligibilityItems: CpxPlatformEligibilityItem[]
  materialItems: CpxPlatformMaterialItem[]
  whitelistConfig: CpxPlatformWhitelistConfig
  lastPreflight?: CpxPlatformLastPreflight
}

export interface CpxPlatformTemplateVO {
  templateCode: string
  platformCode: string
  platformName: string
  category: string
  tagline: string
  recommendedMethods: string
  defaultApiBaseUrl: string
  recommendedCallbackPath: string
  defaultImportTemplate: string
  officialPortalName?: string
  officialPortalUrl?: string
  whitelistGuide?: string
  defaultSignAlgorithm?: string
  defaultSignHeader?: string
  systemOutboundIps: string[]
  systemCallbackBaseUrl?: string
  eligibilityItems: CpxPlatformEligibilityItem[]
  materialItems: CpxPlatformMaterialItem[]
}

export interface CpxPlatformPreflightCheckItem {
  code: string
  category: string
  stepIndex: number
  title: string
  level: CpxPreflightLevel
  message: string
  actionLabel?: string
}

export interface CpxPlatformPreflightRespVO {
  passed: boolean
  readinessPercent: number
  onboardingStage: string
  onboardingStageLabel: string
  blockingCount: number
  warningCount: number
  passedCount: number
  checkedAt: string
  summary: string
  eligibilityDoneCount: number
  eligibilityTotalCount: number
  materialDoneCount: number
  materialTotalCount: number
  whitelistConfigured: boolean
  callbackConfigured: boolean
  missingItems: string[]
  items: CpxPlatformPreflightCheckItem[]
}

export interface CpxTaskVO {
  id: number
  taskNo: string
  taskName: string
  platformCode: string
  promotionMethod: CpxPromotionMethod
  taskType?: string
  offerType?: string
  title?: string
  shortDesc?: string
  rewardDesc?: string
  budgetAmount?: number
  dailyBudgetAmount?: number
  rewardAmount?: number
  rewardRate?: number
  memberRewardEnabled?: boolean
  dedupeWindowSeconds?: number
  frequencyLimit?: number
  startTime?: Date | string
  endTime?: Date | string
  status: number
  priority?: number
  tags?: string
  materialJson?: string
  ruleJson?: string
  landingUrl?: string
  remark?: string
}

export interface CpxTaskSaveVO extends Partial<CpxTaskVO> {
  taskName: string
  platformCode: string
  promotionMethod: CpxPromotionMethod
}

export interface CpxArticleSaveVO {
  id?: number
  title: string
  category?: string
  summary?: string
  coverUrl?: string
  content?: string
  platformCode?: string
  promotionMethod?: CpxPromotionMethod
  relatedTaskId?: number
  tags?: string
  status?: number
  publishTime?: Date | string
}

export interface CpxPlatformProfileSaveVO {
  id?: number
  platformCode: string
  platformName: string
  platformLogo?: string
  supportedMethods?: string
  apiBaseUrl?: string
  callbackUrl?: string
  importTemplate?: string
  healthStatus?: string
  status?: number
  remark?: string
  extraConfig?: string
  onboardingGuide?: CpxPlatformOnboardingGuide
}

export interface CpxPlatformProfileRespVO extends CpxPlatformProfileSaveVO {
  id: number
  createTime?: string
  updateTime?: string
  onboardingGuide: CpxPlatformOnboardingGuide
  onboardingStage: string
  onboardingStageLabel: string
  readinessPercent: number
  blockingCount: number
  warningCount: number
  eligibilityDoneCount: number
  eligibilityTotalCount: number
  materialDoneCount: number
  materialTotalCount: number
  whitelistConfigured: boolean
  callbackConfigured: boolean
  preflightPassed: boolean
  missingItems: string[]
}

export interface CpxDashboardRespVO {
  taskCount: number
  onlineTaskCount: number
  taskCountByMethod: Partial<Record<CpxPromotionMethod, number>>
  impressionCount: number
  clickCount: number
  leadCount: number
  actionCount: number
  conversionCount: number
  settlementCount: number
  settlementAmount: number
  rewardAmount: number
}

export const CpxTaskApi = {
  getDashboardSummary: () => request.get<CpxDashboardRespVO>({ url: '/cpx/dashboard/summary' }),
  createTask: (data: CpxTaskSaveVO) => request.post({ url: '/cpx/task/create', data }),
  updateTask: (data: CpxTaskSaveVO) => request.put({ url: '/cpx/task/update', data }),
  getTask: (id: number) => request.get<CpxTaskVO>({ url: '/cpx/task/get', params: { id } }),
  listTasks: (params?: { keyword?: string; promotionMethod?: CpxPromotionMethod; limit?: number }) =>
    request.get<CpxTaskVO[]>({ url: '/cpx/task/list', params }),
  createArticle: (data: CpxArticleSaveVO) => request.post({ url: '/cpx/article/create', data }),
  updateArticle: (data: CpxArticleSaveVO) => request.put({ url: '/cpx/article/update', data }),
  getArticle: (id: number) => request.get({ url: '/cpx/article/get', params: { id } }),
  listArticles: (params?: {
    keyword?: string
    category?: string
    promotionMethod?: CpxPromotionMethod
    limit?: number
  }) => request.get({ url: '/cpx/article/list', params }),
  createPlatformProfile: (data: CpxPlatformProfileSaveVO) =>
    request.post<number>({ url: '/cpx/platform-profile/create', data }),
  updatePlatformProfile: (data: CpxPlatformProfileSaveVO) =>
    request.put<boolean>({ url: '/cpx/platform-profile/update', data }),
  getPlatformProfile: (id: number) =>
    request.get<CpxPlatformProfileRespVO>({ url: '/cpx/platform-profile/get', params: { id } }),
  listPlatformProfiles: () =>
    request.get<CpxPlatformProfileRespVO[]>({ url: '/cpx/platform-profile/list' }),
  listEnabledPlatformProfiles: () =>
    request.get<CpxPlatformProfileRespVO[]>({ url: '/cpx/platform-profile/list-enabled' }),
  listPlatformTemplates: () =>
    request.get<CpxPlatformTemplateVO[]>({ url: '/cpx/platform-profile/templates' }),
  preflightPlatformProfile: (data: Partial<CpxPlatformProfileSaveVO>) =>
    request.post<CpxPlatformPreflightRespVO>({ url: '/cpx/platform-profile/preflight', data })
}
