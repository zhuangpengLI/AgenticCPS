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
export type CpxConfigScope =
  | 'EXTERNAL_VENDOR'
  | 'EXTERNAL_ALLIANCE'
  | 'PLATFORM_INTEGRATION'
  | 'PLATFORM_ONBOARDING'
export type CpxVendorType = 'aggregator' | 'official' | 'custom'

export interface CpxPlatformEligibilityItem {
  key: string
  title: string
  category: string
  configScope?: CpxConfigScope
  platformCode?: string | null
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
  configScope?: CpxConfigScope
  platformCode?: string | null
  description?: string
  obtainPath?: string
  required: boolean
  sensitive?: boolean
  status: CpxMaterialStatus
  referenceHint?: string
  remark?: string
  custom?: boolean
  configEntryRoute?: string
  configEntryStep?: string
  configEntryLabel?: string
  fieldKey?: string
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
  vendorCode?: string
  vendorName?: string
  vendorType?: CpxVendorType | string
  targetPlatformCodes: string[]
  eligibilityItems: CpxPlatformEligibilityItem[]
  materialItems: CpxPlatformMaterialItem[]
  whitelistConfig: CpxPlatformWhitelistConfig
  lastPreflight?: CpxPlatformLastPreflight
}

export interface CpxPlatformRuntimeEntryVO {
  platformCode: string
  platformName: string
  vendorCode?: string
  vendorRegisteredInPlatform: boolean
  credentialsConfigured: boolean
  missingCredentialFields: string[]
  adzoneConfigured: boolean
  rebateConfigured: boolean
  connectionStatus: 'CONNECTED' | 'FAILED' | 'UNTESTED' | string
  runtimeEnabled: boolean
  completionPercent: number
  onboardingRoute: string
}

export interface CpxVendorConfigFieldMeta {
  name: string
  label: string
  required: boolean
  sensitive: boolean
}

export interface CpxVendorCopyTemplate {
  key: string
  title: string
  scene?: string
  platformCode?: string | null
  content: string
}

export interface CpxVendorPidGuide {
  platformCode: string
  platformName: string
  obtainPath: string
  formatExample: string
  filingRequirement: string
  testHint: string
  officialPortalUrl?: string
}

export interface CpxVendorCredentialFieldGuide {
  fieldName: string
  label: string
  obtainPath: string
  exampleValue: string
  required: boolean
  sensitive: boolean
  note?: string
}

export interface CpxVendorSupportedPlatform {
  platformCode: string
  platformName: string
  capabilities: string[]
  configFields: CpxVendorConfigFieldMeta[]
  runtimeStatus: CpxPlatformRuntimeEntryVO
}

export interface CpxVendorGuideRespVO {
  vendorCode: string
  vendorName: string
  vendorType: CpxVendorType | string
  category: string
  tagline: string
  recommendedScene?: string
  estimatedTime?: string
  pitfallTips?: string[]
  defaultSelectedPlatforms?: string[]
  requiresOutboundIpWhitelist?: boolean
  requiresCallback?: boolean
  requiresOauthDomain?: boolean
  requiresImportTemplate?: boolean
  applicationCopyTemplates?: CpxVendorCopyTemplate[]
  pidGuides?: CpxVendorPidGuide[]
  credentialFieldGuides?: CpxVendorCredentialFieldGuide[]
  whitelistSubmitTemplate?: string
  opsIpRequestTemplate?: string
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
  capabilities: string[]
  supportedPlatforms: CpxVendorSupportedPlatform[]
  eligibilityItems: CpxPlatformEligibilityItem[]
  materialItems: CpxPlatformMaterialItem[]
  existingProfileId?: number | null
  existingReadinessPercent?: number | null
  existingOnboardingStage?: string | null
  existingOnboardingStageLabel?: string | null
  existingStatus?: number | null
  externalPendingCount?: number
  platformSidePendingCount?: number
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
  configScope?: CpxConfigScope
  stepIndex: number
  title: string
  level: CpxPreflightLevel
  message: string
  actionLabel?: string
  actionType?: 'WIZARD_STEP' | 'PLATFORM_CONFIG_ROUTE' | 'EXTERNAL_LINK' | null
  actionRoute?: string
  actionPlatformCode?: string
  actionVendorCode?: string
  actionStep?: string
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
  vendorCode?: string
  vendorName?: string
  vendorType?: string
  targetPlatformCodes: string[]
  eligibilityDoneCount: number
  eligibilityTotalCount: number
  materialDoneCount: number
  materialTotalCount: number
  whitelistConfigured: boolean
  callbackConfigured: boolean
  externalPendingCount: number
  platformSidePendingCount: number
  missingItems: string[]
  items: CpxPlatformPreflightCheckItem[]
  platformConfigStatuses: CpxPlatformRuntimeEntryVO[]
  platformSideItems: CpxPlatformPreflightCheckItem[]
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
  vendorCode?: string
  vendorName?: string
  vendorType?: string
  targetPlatformCodes: string[]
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
  externalPendingCount: number
  platformSidePendingCount: number
  missingItems: string[]
  platformConfigStatuses: CpxPlatformRuntimeEntryVO[]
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
  listVendorGuides: () =>
    request.get<CpxVendorGuideRespVO[]>({ url: '/cpx/platform-profile/vendor-guides' }),
  preflightPlatformProfile: (data: Partial<CpxPlatformProfileSaveVO>) =>
    request.post<CpxPlatformPreflightRespVO>({ url: '/cpx/platform-profile/preflight', data })
}
