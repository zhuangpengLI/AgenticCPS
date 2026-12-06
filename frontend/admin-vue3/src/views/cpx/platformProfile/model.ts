import type {
  CpxConfigScope,
  CpxEligibilityStatus,
  CpxMaterialStatus,
  CpxPlatformOnboardingGuide,
  CpxPlatformProfileRespVO,
  CpxPlatformProfileSaveVO,
  CpxPlatformRuntimeEntryVO,
  CpxVendorGuideRespVO
} from '@/api/cpx/task'

export const ONBOARDING_ROADMAP_STEPS = [
  {
    index: 0,
    title: '选供应商与目标平台',
    shortDesc: '选定聚合商或官方直连通道，勾选拟开通平台，自动套用预设模板零手填'
  },
  {
    index: 1,
    title: '外部准备与白名单指引',
    shortDesc: '按指引完成账号资料、接口权限、官方授权、PID 申请与 API 白名单，一键复制模板'
  },
  {
    index: 2,
    title: '平台配置中心录入与验收',
    shortDesc: '直达平台配置中心加密录入凭证与 PID 测试连通性，自动同步进度并启用'
  }
] as const

export interface QuickStartScenario {
  key: string
  title: string
  badge: string
  badgeType: 'success' | 'primary' | 'warning' | 'info'
  desc: string
  vendorCode: string
  platformCodes: string[]
}

export const QUICK_START_SCENARIOS: QuickStartScenario[] = [
  {
    key: 'ecommerce_fast',
    title: '新手全电商快速上线',
    badge: '首选 · 约15-30分钟',
    badgeType: 'success',
    desc: '通过折淘客一站式接入淘宝、京东、拼多多与淘宝闪购，无需逐家折腾官方资质',
    vendorCode: 'zhetaoke',
    platformCodes: ['taobao', 'jd', 'pdd', 'eleme']
  },
  {
    key: 'search_high_commission',
    title: '高佣选品与超级搜索',
    badge: '选品推荐',
    badgeType: 'primary',
    desc: '通过大淘客快速获得全网爆品选品库、超级搜索与淘宝高佣转链能力',
    vendorCode: 'dataoke',
    platformCodes: ['taobao', 'jd', 'pdd']
  },
  {
    key: 'local_life',
    title: '本地生活高转化接入',
    badge: '免繁琐资质',
    badgeType: 'warning',
    desc: '通过聚推客快速开通美团外卖/到店、滴滴打车与淘宝闪购活动取链',
    vendorCode: 'jutuike',
    platformCodes: ['meituan', 'didi', 'eleme']
  },
  {
    key: 'official_direct',
    title: '官方联盟直连方案',
    badge: '零中间费',
    badgeType: 'info',
    desc: '具备企业主体与已备案载体时，直接对接淘宝/京东/拼多多等官方开放平台',
    vendorCode: 'official',
    platformCodes: ['taobao', 'jd', 'pdd']
  }
]

export const VENDOR_TYPE_META: Record<
  string,
  { label: string; tagType: 'primary' | 'success' | 'warning' | 'info' }
> = {
  aggregator: { label: '聚合 API 供应商', tagType: 'primary' },
  official: { label: '官方直连 API', tagType: 'success' },
  custom: { label: '自定义 CPX 平台', tagType: 'warning' }
}

export const CONFIG_SCOPE_META: Record<
  CpxConfigScope,
  { label: string; shortLabel: string; tagType: 'warning' | 'primary' | 'success' | 'info' }
> = {
  EXTERNAL_VENDOR: { label: '第三方供应商后台配置', shortLabel: '供应商后台', tagType: 'warning' },
  EXTERNAL_ALLIANCE: { label: '下游联盟官方后台配置', shortLabel: '联盟后台', tagType: 'info' },
  PLATFORM_INTEGRATION: { label: '本系统 · 平台对接中心配置', shortLabel: '对接中心配置', tagType: 'primary' },
  PLATFORM_ONBOARDING: { label: '本系统 · 平台配置中心配置', shortLabel: '平台侧配置', tagType: 'success' }
}

export const ELIGIBILITY_STATUS_OPTIONS: Array<{
  label: string
  value: CpxEligibilityStatus
  tagType: 'success' | 'warning' | 'info' | 'danger'
}> = [
  { label: '已满足', value: 'SATISFIED', tagType: 'success' },
  { label: '申请中', value: 'APPLYING', tagType: 'warning' },
  { label: '待核验', value: 'PENDING', tagType: 'danger' },
  { label: '不适用', value: 'NOT_APPLICABLE', tagType: 'info' }
]

export const MATERIAL_STATUS_OPTIONS: Array<{
  label: string
  value: CpxMaterialStatus
  tagType: 'success' | 'warning' | 'info'
}> = [
  { label: '未准备', value: 'NOT_READY', tagType: 'info' },
  { label: '已备齐', value: 'READY', tagType: 'warning' },
  { label: '已核验', value: 'VERIFIED', tagType: 'success' }
]

export const SIGN_ALGORITHM_OPTIONS = [
  { label: 'HMAC-SHA256（推荐）', value: 'HMAC_SHA256' },
  { label: 'MD5 签名', value: 'MD5' },
  { label: 'RSA2 非对称验签', value: 'RSA2' },
  { label: 'SHA1 签名', value: 'SHA1' },
  { label: '无签名（仅限测试）', value: 'NONE' }
]

export const ONBOARDING_STAGE_OPTIONS = [
  { label: '全部阶段', value: '' },
  { label: '待准备', value: 'DRAFT' },
  { label: '资格核验中', value: 'ELIGIBILITY_CHECK' },
  { label: '材料准备中', value: 'MATERIALS_PENDING' },
  { label: '待配白名单', value: 'WHITELIST_PENDING' },
  { label: '待预检', value: 'NEEDS_PREFLIGHT' },
  { label: '已就绪', value: 'READY' },
  { label: '已启用', value: 'ENABLED' }
]

export function stageTagType(stage?: string): 'success' | 'warning' | 'info' | 'primary' | 'danger' {
  switch (stage) {
    case 'ENABLED':
      return 'success'
    case 'READY':
      return 'primary'
    case 'WHITELIST_PENDING':
    case 'NEEDS_PREFLIGHT':
      return 'warning'
    case 'ELIGIBILITY_CHECK':
    case 'MATERIALS_PENDING':
      return 'danger'
    default:
      return 'info'
  }
}

export function healthTagType(status?: string): 'success' | 'warning' | 'danger' | 'info' {
  const normalized = (status || '').toLowerCase()
  if (normalized === 'healthy') return 'success'
  if (normalized === 'degraded') return 'warning'
  if (normalized === 'offline') return 'danger'
  return 'info'
}

export function healthLabel(status?: string): string {
  const normalized = (status || '').toLowerCase()
  if (normalized === 'healthy') return '健康'
  if (normalized === 'degraded') return '降级'
  if (normalized === 'offline') return '离线'
  return '待检测'
}

export function runtimeEntryMeta(entry?: CpxPlatformRuntimeEntryVO): {
  label: string
  tagType: 'success' | 'warning' | 'danger' | 'info' | 'primary'
} {
  if (!entry) return { label: '未配置', tagType: 'info' }
  if (entry.runtimeEnabled && entry.connectionStatus === 'CONNECTED') {
    return { label: '已启用', tagType: 'success' }
  }
  if (entry.credentialsConfigured && entry.adzoneConfigured) {
    return { label: '待测试发布', tagType: 'primary' }
  }
  if (entry.credentialsConfigured) {
    return { label: '待配推广位', tagType: 'warning' }
  }
  if (entry.vendorRegisteredInPlatform) {
    return { label: '待补凭证', tagType: 'danger' }
  }
  return { label: '待平台配置', tagType: 'info' }
}

export function buildPlatformOnboardingQuery(
  platformCode?: string,
  vendorCode?: string,
  step?: string
): Record<string, string> {
  const query: Record<string, string> = {}
  if (platformCode) {
    query.mode = 'edit'
    query.platformCode = platformCode === 'taobao_flash' ? 'eleme' : platformCode
  }
  if (vendorCode && vendorCode !== 'custom') {
    query.vendorCode = vendorCode
  }
  if (step) {
    query.step = step
  }
  return query
}

const IPV4_CIDR_REGEX = /^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})(?:\/(\d{1,2}))?$/
const DOMAIN_REGEX = /^(?:\*\.)?(?:[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?\.)+[a-zA-Z]{2,63}$/

export function isValidIpOrCidr(value: string): boolean {
  const trimmed = value.trim()
  const match = IPV4_CIDR_REGEX.exec(trimmed)
  if (!match) return false
  for (let i = 1; i <= 4; i++) {
    const octet = Number(match[i])
    if (octet < 0 || octet > 255) return false
  }
  if (match[5] !== undefined) {
    const prefix = Number(match[5])
    return prefix >= 0 && prefix <= 32
  }
  return true
}

export function isValidDomain(value: string): boolean {
  return DOMAIN_REGEX.test(value.trim())
}

export function isSafePublicHttpUrl(rawUrl?: string): boolean {
  if (!rawUrl || !rawUrl.trim()) return false
  try {
    const parsed = new URL(rawUrl.trim())
    if (parsed.protocol !== 'https:' && parsed.protocol !== 'http:') return false
    const host = parsed.hostname.toLowerCase()
    if (
      host === 'localhost' ||
      host.endsWith('.localhost') ||
      host.endsWith('.local') ||
      host.endsWith('.internal') ||
      host.endsWith('.lan')
    ) {
      return false
    }
    const ipv4 = /^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$/.exec(host)
    if (ipv4) {
      const a = Number(ipv4[1])
      const b = Number(ipv4[2])
      if (a > 255 || b > 255 || Number(ipv4[3]) > 255 || Number(ipv4[4]) > 255) return false
      if (a === 0 || a === 10 || a === 127) return false
      if (a === 100 && b >= 64 && b <= 127) return false
      if (a === 169 && b === 254) return false
      if (a === 172 && b >= 16 && b <= 31) return false
      if (a === 192 && b === 168) return false
      if (a >= 224) return false
      return true
    }
    if (host.includes(':')) return false
    return DOMAIN_REGEX.test(host) && !host.startsWith('*.')
  } catch {
    return false
  }
}

export function splitBatchEntries(raw: string): string[] {
  return raw
    .split(/[\s,;，；\n\r]+/)
    .map((item) => item.trim())
    .filter(Boolean)
}

export function createEmptyGuide(vendorCode = 'custom'): CpxPlatformOnboardingGuide {
  return {
    schemaVersion: 2,
    templateCode: vendorCode,
    vendorCode,
    vendorName: vendorCode === 'custom' ? '自定义 CPX 平台' : vendorCode,
    vendorType: vendorCode === 'custom' ? 'custom' : 'aggregator',
    targetPlatformCodes: [],
    eligibilityItems: [],
    materialItems: [],
    whitelistConfig: {
      serverOutboundIps: [],
      platformCallbackIps: [],
      oauthRedirectDomains: [],
      safeDomains: [],
      callbackSignAlgorithm: 'HMAC_SHA256',
      callbackSignHeader: 'X-Signature',
      whitelistConfirmed: false,
      remark: ''
    }
  }
}

export function cloneGuide(guide?: CpxPlatformOnboardingGuide): CpxPlatformOnboardingGuide {
  if (!guide) return createEmptyGuide()
  return {
    schemaVersion: guide.schemaVersion ?? 2,
    templateCode: guide.templateCode ?? guide.vendorCode ?? 'custom',
    vendorCode: guide.vendorCode ?? guide.templateCode ?? 'custom',
    vendorName: guide.vendorName ?? '',
    vendorType: guide.vendorType ?? 'aggregator',
    targetPlatformCodes: [...(guide.targetPlatformCodes || [])],
    eligibilityItems: (guide.eligibilityItems || []).map((item) => ({ ...item })),
    materialItems: (guide.materialItems || []).map((item) => ({ ...item })),
    whitelistConfig: {
      serverOutboundIps: [...(guide.whitelistConfig?.serverOutboundIps || [])],
      platformCallbackIps: [...(guide.whitelistConfig?.platformCallbackIps || [])],
      oauthRedirectDomains: [...(guide.whitelistConfig?.oauthRedirectDomains || [])],
      safeDomains: [...(guide.whitelistConfig?.safeDomains || [])],
      callbackSignAlgorithm: guide.whitelistConfig?.callbackSignAlgorithm || 'HMAC_SHA256',
      callbackSignHeader: guide.whitelistConfig?.callbackSignHeader || 'X-Signature',
      whitelistConfirmed: Boolean(guide.whitelistConfig?.whitelistConfirmed),
      remark: guide.whitelistConfig?.remark || ''
    },
    lastPreflight: guide.lastPreflight ? { ...guide.lastPreflight } : undefined
  }
}

export function buildSaveModelFromVendorGuide(
  vendor?: CpxVendorGuideRespVO,
  overrideTargetPlatforms?: string[]
): CpxPlatformProfileSaveVO {
  const requiresCallback = vendor?.requiresCallback === true || vendor?.vendorCode === 'custom'
  const baseCallback =
    vendor?.systemCallbackBaseUrl?.replace(/\/+$/, '') || 'https://your-domain.example.com'
  const callbackPath = vendor?.recommendedCallbackPath || '/openapi/cpx/events/callback/custom'
  const allSupported = (vendor?.supportedPlatforms || []).map((sp) => sp.platformCode)
  const defaultSelected =
    vendor?.defaultSelectedPlatforms && vendor.defaultSelectedPlatforms.length > 0
      ? vendor.defaultSelectedPlatforms.filter((code) => allSupported.includes(code))
      : allSupported
  const targetPlatformCodes =
    overrideTargetPlatforms && overrideTargetPlatforms.length > 0
      ? overrideTargetPlatforms.filter((code) => allSupported.length === 0 || allSupported.includes(code))
      : defaultSelected
  return {
    id: undefined,
    platformCode: vendor?.vendorCode === 'custom' ? '' : vendor?.vendorCode || '',
    platformName: vendor?.vendorName || '',
    platformLogo: '',
    supportedMethods: vendor?.recommendedMethods || 'CPS,CPA',
    apiBaseUrl: vendor?.defaultApiBaseUrl || '',
    callbackUrl: requiresCallback ? `${baseCallback}${callbackPath}` : '',
    importTemplate: vendor?.defaultImportTemplate || '',
    healthStatus: 'unknown',
    status: 0,
    remark: vendor?.tagline || '',
    extraConfig: '',
    onboardingGuide: {
      schemaVersion: 2,
      templateCode: vendor?.vendorCode || 'custom',
      vendorCode: vendor?.vendorCode || 'custom',
      vendorName: vendor?.vendorName || '自定义 CPX 平台',
      vendorType: vendor?.vendorType || 'custom',
      targetPlatformCodes,
      eligibilityItems: (vendor?.eligibilityItems || []).map((item) => ({ ...item })),
      materialItems: (vendor?.materialItems || []).map((item) => ({ ...item })),
      whitelistConfig: {
        serverOutboundIps: [...(vendor?.systemOutboundIps || [])],
        platformCallbackIps: [],
        oauthRedirectDomains: [],
        safeDomains: [],
        callbackSignAlgorithm: vendor?.defaultSignAlgorithm || 'HMAC_SHA256',
        callbackSignHeader: vendor?.defaultSignHeader || 'X-Signature',
        whitelistConfirmed: false,
        remark: ''
      }
    }
  }
}

export function buildSaveModelFromProfile(row: CpxPlatformProfileRespVO): CpxPlatformProfileSaveVO {
  return {
    id: row.id,
    platformCode: row.platformCode,
    platformName: row.platformName,
    platformLogo: row.platformLogo || '',
    supportedMethods: row.supportedMethods || 'CPS',
    apiBaseUrl: row.apiBaseUrl || '',
    callbackUrl: row.callbackUrl || '',
    importTemplate: row.importTemplate || '',
    healthStatus: row.healthStatus || 'unknown',
    status: row.status ?? 0,
    remark: row.remark || '',
    extraConfig: row.extraConfig || '',
    onboardingGuide: cloneGuide(row.onboardingGuide)
  }
}
