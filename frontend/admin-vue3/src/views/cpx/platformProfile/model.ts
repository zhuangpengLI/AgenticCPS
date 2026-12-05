import type {
  CpxEligibilityStatus,
  CpxMaterialStatus,
  CpxPlatformOnboardingGuide,
  CpxPlatformProfileRespVO,
  CpxPlatformProfileSaveVO,
  CpxPlatformTemplateVO
} from '@/api/cpx/task'

export const ONBOARDING_ROADMAP_STEPS = [
  {
    index: 0,
    title: '选择平台与计费模式',
    shortDesc: '套用平台模板，明确编码、API 地址与 CPS/CPA/CPL 计费模型'
  },
  {
    index: 1,
    title: '接入资格自查',
    shortDesc: '核对主体营业执照、媒体备案、高佣/API 权限是否获批'
  },
  {
    index: 2,
    title: '准备接入材料',
    shortDesc: '对照清单备齐凭证、推广位与对账导入模板（密钥在配置中心托管）'
  },
  {
    index: 3,
    title: '白名单与回调配置',
    shortDesc: '互换服务端出口 IP、配置回调来源 IP、安全域名与验签方式'
  },
  {
    index: 4,
    title: '预检验收与启用',
    shortDesc: '执行就绪度预检并修复阻断项，启用后衔接平台配置中心'
  }
] as const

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

export function createEmptyGuide(templateCode = 'custom'): CpxPlatformOnboardingGuide {
  return {
    schemaVersion: 1,
    templateCode,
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
    schemaVersion: guide.schemaVersion ?? 1,
    templateCode: guide.templateCode ?? 'custom',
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

export function buildSaveModelFromTemplate(template?: CpxPlatformTemplateVO): CpxPlatformProfileSaveVO {
  const baseCallback = template?.systemCallbackBaseUrl?.replace(/\/+$/, '') || 'https://your-domain.example.com'
  const callbackPath = template?.recommendedCallbackPath || '/openapi/cpx/events/callback/custom'
  return {
    id: undefined,
    platformCode: template?.platformCode || '',
    platformName: template?.platformName || '',
    platformLogo: '',
    supportedMethods: template?.recommendedMethods || 'CPS,CPA',
    apiBaseUrl: template?.defaultApiBaseUrl || '',
    callbackUrl: `${baseCallback}${callbackPath}`,
    importTemplate: template?.defaultImportTemplate || '',
    healthStatus: 'unknown',
    status: 0,
    remark: template?.tagline || '',
    extraConfig: '',
    onboardingGuide: {
      schemaVersion: 1,
      templateCode: template?.templateCode || 'custom',
      eligibilityItems: (template?.eligibilityItems || []).map((item) => ({ ...item })),
      materialItems: (template?.materialItems || []).map((item) => ({ ...item })),
      whitelistConfig: {
        serverOutboundIps: [...(template?.systemOutboundIps || [])],
        platformCallbackIps: [],
        oauthRedirectDomains: [],
        safeDomains: [],
        callbackSignAlgorithm: template?.defaultSignAlgorithm || 'HMAC_SHA256',
        callbackSignHeader: template?.defaultSignHeader || 'X-Signature',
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
