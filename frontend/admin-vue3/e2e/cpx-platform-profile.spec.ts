import { expect, test } from '@playwright/test'
import type { Page, Route } from '@playwright/test'

const ok = (data: unknown) => ({ code: 200, data, msg: '' })

const MOCK_VENDOR_GUIDES = [
  {
    vendorCode: 'zhetaoke',
    vendorName: '折淘客',
    vendorType: 'aggregator',
    category: '全平台聚合 API',
    tagline: '一站式聚合淘宝、京东、拼多多、抖音、美团与淘宝闪购，支持高佣转链与活动取链',
    recommendedScene: '新手全电商快速上线（首选）',
    estimatedTime: '约 15-30 分钟',
    pitfallTips: ['淘宝转链必须先完成淘宝客授权获取 sid', '折淘客以主动调用为主，无需配置复杂事件回调地址'],
    defaultSelectedPlatforms: ['taobao', 'eleme'],
    requiresOutboundIpWhitelist: true,
    requiresCallback: false,
    requiresOauthDomain: false,
    requiresImportTemplate: false,
    applicationCopyTemplates: [
      {
        key: 'tpl_vendor_apply_zhetaoke',
        title: '折淘客 · 接口权限申请说明模板',
        scene: '提交供应商审核时直接复制',
        platformCode: null,
        content: '【接入供应商】折淘客\n【主营场景】正规导购与会员返利'
      }
    ],
    pidGuides: [
      {
        platformCode: 'taobao',
        platformName: '淘宝联盟',
        obtainPath: '淘宝联盟后台 -> 推广管理 -> 推广位管理',
        formatExample: 'mm_12345678_23456789_34567890',
        filingRequirement: '需先完成淘宝客授权获取 sid',
        testHint: '前往平台配置中心填入并点击连接测试',
        officialPortalUrl: 'https://pub.alimama.com/'
      }
    ],
    credentialFieldGuides: [
      {
        fieldName: 'appKey',
        label: 'AppKey / 应用标识',
        obtainPath: '折淘客后台 -> 开发者中心',
        exampleValue: '示例：2891xxxx',
        required: true,
        sensitive: true,
        note: '敏感密钥直接去平台配置中心加密录入'
      }
    ],
    whitelistSubmitTemplate: '【供应商】折淘客\n【我方服务端公网出口 IP】203.0.113.10',
    opsIpRequestTemplate: '【协助申请】请提供固定公网出口 IP 并配置 qiji.cps.cpx.outbound-ips',
    recommendedMethods: 'CPS,CPA',
    defaultApiBaseUrl: 'https://api.zhetaoke.com:10001',
    recommendedCallbackPath: '/openapi/cpx/events/callback/zhetaoke',
    defaultImportTemplate: 'CSV：order_id,platform_code,item_id,sid,pid,pay_amount,commission_amount',
    officialPortalName: '折淘客开放平台',
    officialPortalUrl: 'https://www.zhetaoke.com/',
    whitelistGuide: '请在折淘客后台配置服务端出口 IP 白名单并完成淘宝授权（sid）。',
    defaultSignAlgorithm: 'MD5',
    defaultSignHeader: 'X-Signature',
    systemOutboundIps: ['203.0.113.10'],
    systemCallbackBaseUrl: 'https://cps.example.com',
    capabilities: ['商品搜索', '高效转链', '订单同步', '活动取链'],
    supportedPlatforms: [
      {
        platformCode: 'taobao',
        platformName: '淘宝联盟',
        capabilities: ['商品搜索', '高效转链', '订单同步'],
        configFields: [
          { name: 'appKey', label: 'AppKey / 应用标识', required: true, sensitive: true },
          { name: 'sid', label: '淘宝授权 SID', required: true, sensitive: false }
        ],
        runtimeStatus: {
          platformCode: 'taobao',
          platformName: '淘宝联盟',
          vendorCode: 'zhetaoke',
          vendorRegisteredInPlatform: false,
          credentialsConfigured: false,
          missingCredentialFields: ['appKey', 'sid'],
          adzoneConfigured: false,
          rebateConfigured: false,
          connectionStatus: 'UNTESTED',
          runtimeEnabled: false,
          completionPercent: 0,
          onboardingRoute:
            '/cps-config/platform-onboarding?mode=edit&platformCode=taobao&vendorCode=zhetaoke&step=vendor'
        }
      },
      {
        platformCode: 'eleme',
        platformName: '淘宝闪购',
        capabilities: ['活动取链', '订单同步'],
        configFields: [{ name: 'appKey', label: 'AppKey / 应用标识', required: true, sensitive: true }],
        runtimeStatus: {
          platformCode: 'eleme',
          platformName: '淘宝闪购',
          vendorCode: 'zhetaoke',
          vendorRegisteredInPlatform: true,
          credentialsConfigured: true,
          missingCredentialFields: [],
          adzoneConfigured: true,
          rebateConfigured: true,
          connectionStatus: 'CONNECTED',
          runtimeEnabled: true,
          completionPercent: 100,
          onboardingRoute:
            '/cps-config/platform-onboarding?mode=edit&platformCode=eleme&vendorCode=zhetaoke&step=review'
        }
      }
    ],
    eligibilityItems: [
      {
        key: 'ztk_account',
        title: '折淘客开发者账号与套餐权限',
        category: '供应商资质',
        configScope: 'EXTERNAL_VENDOR',
        platformCode: null,
        description: '已注册折淘客开放平台账号并开通 API 套餐。',
        required: true,
        status: 'PENDING',
        custom: false
      },
      {
        key: 'alliance_taobao_auth',
        title: '淘宝联盟账号认证与高佣/渠道授权',
        category: '下游联盟授权',
        configScope: 'EXTERNAL_ALLIANCE',
        platformCode: 'taobao',
        description: '已完成淘宝联盟授权并获取有效 sid。',
        required: true,
        status: 'PENDING',
        custom: false
      }
    ],
    materialItems: [
      {
        key: 'ztk_appkey_sid',
        title: '折淘客 AppKey 与淘宝授权 SID',
        configScope: 'EXTERNAL_VENDOR',
        platformCode: null,
        description: '从折淘客后台获取 appkey 与 sid。',
        obtainPath: '折淘客后台 -> 开发者中心',
        required: true,
        sensitive: true,
        status: 'NOT_READY',
        custom: false
      },
      {
        key: 'platform_side_credentials_zhetaoke',
        title: '【平台侧配置】录入供应商加密凭证（AppKey / 淘宝授权 SID）',
        configScope: 'PLATFORM_ONBOARDING',
        platformCode: 'taobao',
        description: '请点击右侧按钮前往平台配置中心加密保存凭证。',
        obtainPath: '本系统 -> 平台配置中心 -> API供应商步骤',
        required: true,
        sensitive: true,
        status: 'NOT_READY',
        configEntryRoute: '/cps-config/platform-onboarding',
        configEntryStep: 'vendor',
        configEntryLabel: '前往平台配置中心录入凭证',
        fieldKey: 'credentials',
        custom: false
      }
    ],
    existingProfileId: null,
    existingReadinessPercent: null,
    existingOnboardingStage: null,
    existingOnboardingStageLabel: null,
    existingStatus: null,
    externalPendingCount: 2,
    platformSidePendingCount: 1
  },
  {
    vendorCode: 'official',
    vendorName: '官方直连 API',
    vendorType: 'official',
    category: '联盟官方直连',
    tagline: '直接对接淘宝、京东、拼多多、抖音、美团、淘宝闪购等官方开放平台',
    recommendedScene: '零中间费官方直连',
    estimatedTime: '约 1-5 个工作日',
    pitfallTips: ['需准备企业营业执照及已备案推广载体'],
    defaultSelectedPlatforms: ['taobao'],
    requiresOutboundIpWhitelist: true,
    requiresCallback: true,
    requiresOauthDomain: true,
    requiresImportTemplate: false,
    applicationCopyTemplates: [],
    pidGuides: [],
    credentialFieldGuides: [],
    whitelistSubmitTemplate: '【供应商】官方直连\n【我方服务端公网出口 IP】203.0.113.10',
    opsIpRequestTemplate: '【协助申请】请提供固定公网出口 IP',
    recommendedMethods: 'CPS,CPA',
    defaultApiBaseUrl: 'https://eco.taobao.com/router/rest',
    recommendedCallbackPath: '/openapi/cpx/events/callback/official',
    defaultImportTemplate: 'CSV：order_id,platform_code,item_id',
    officialPortalName: '各大联盟官方开放平台',
    officialPortalUrl: 'https://open.taobao.com/',
    whitelistGuide: '在各官方开放平台配置出口 IP 与回调域名。',
    defaultSignAlgorithm: 'HMAC_SHA256',
    defaultSignHeader: 'X-Signature',
    systemOutboundIps: ['203.0.113.10'],
    systemCallbackBaseUrl: 'https://cps.example.com',
    capabilities: ['商品搜索', '高效转链', '订单同步'],
    supportedPlatforms: [
      {
        platformCode: 'taobao',
        platformName: '淘宝联盟',
        capabilities: ['商品搜索', '高效转链'],
        configFields: [
          { name: 'appKey', label: 'AppKey / 应用标识', required: true, sensitive: true },
          { name: 'appSecret', label: 'AppSecret / 应用密钥', required: true, sensitive: true }
        ],
        runtimeStatus: {
          platformCode: 'taobao',
          platformName: '淘宝联盟',
          vendorCode: 'official',
          vendorRegisteredInPlatform: false,
          credentialsConfigured: false,
          missingCredentialFields: ['appKey', 'appSecret'],
          adzoneConfigured: false,
          rebateConfigured: false,
          connectionStatus: 'UNTESTED',
          runtimeEnabled: false,
          completionPercent: 0,
          onboardingRoute:
            '/cps-config/platform-onboarding?mode=edit&platformCode=taobao&vendorCode=official&step=vendor'
        }
      }
    ],
    eligibilityItems: [
      {
        key: 'official_entity',
        title: '企业营业执照与对公结算账户认证',
        category: '主体资质',
        configScope: 'EXTERNAL_VENDOR',
        platformCode: null,
        required: true,
        status: 'PENDING',
        custom: false
      }
    ],
    materialItems: [
      {
        key: 'official_app_keys',
        title: '官方开放平台 AppKey / AppSecret',
        configScope: 'EXTERNAL_VENDOR',
        platformCode: null,
        required: true,
        sensitive: true,
        status: 'NOT_READY',
        custom: false
      }
    ],
    existingProfileId: null,
    existingReadinessPercent: null,
    existingOnboardingStage: null,
    existingOnboardingStageLabel: null,
    existingStatus: null,
    externalPendingCount: 1,
    platformSidePendingCount: 1
  }
]

function evaluateMockPreflight(body: any) {
  const guide = body?.onboardingGuide || {}
  const elig: any[] = guide.eligibilityItems || []
  const reqElig = elig.filter((item) => item.required !== false)
  const doneElig = reqElig.filter((item) => item.status === 'SATISFIED' || item.status === 'NOT_APPLICABLE').length
  const mats: any[] = guide.materialItems || []
  const reqMats = mats.filter((item) => item.required !== false)
  const doneMats = reqMats.filter((item) => item.status === 'READY' || item.status === 'VERIFIED').length
  const wl = guide.whitelistConfig || {}
  const outboundIps: string[] = wl.serverOutboundIps || []
  const whitelistConfirmed = Boolean(wl.whitelistConfirmed)

  const items: any[] = []
  const missingItems: string[] = []

  if (doneElig === reqElig.length) {
    items.push({
      code: 'ELIGIBILITY_READY',
      category: '接入资格',
      configScope: 'EXTERNAL_VENDOR',
      stepIndex: 1,
      title: '必填接入资格已全部满足',
      level: 'PASS',
      message: `已完成 ${doneElig}/${reqElig.length} 项必填资格自查。`
    })
  } else {
    missingItems.push('尚有必填接入资格未满足')
    items.push({
      code: 'ELIGIBILITY_INCOMPLETE',
      category: '接入资格',
      configScope: 'EXTERNAL_VENDOR',
      stepIndex: 1,
      title: '必填接入资格未全部满足',
      level: 'BLOCK',
      message: '请完成全部必填资格自查。',
      actionLabel: '去完成资格检查',
      actionType: 'WIZARD_STEP'
    })
  }

  if (doneMats === reqMats.length) {
    items.push({
      code: 'MATERIALS_READY',
      category: '凭证与 PID 准备',
      configScope: 'EXTERNAL_VENDOR',
      stepIndex: 1,
      title: '必填凭证与 PID 材料已全部就绪',
      level: 'PASS',
      message: `已完成 ${doneMats}/${reqMats.length} 项必填材料准备。`
    })
  } else {
    missingItems.push('尚有必填接入材料未备齐')
    items.push({
      code: 'MATERIALS_INCOMPLETE',
      category: '凭证与 PID 准备',
      configScope: 'EXTERNAL_VENDOR',
      stepIndex: 1,
      title: '必填凭证与 PID 材料未备齐',
      level: 'BLOCK',
      message: '请备齐全部必填材料。',
      actionLabel: '去完成材料与 PID 准备',
      actionType: 'WIZARD_STEP'
    })
  }

  if (outboundIps.length === 0) {
    missingItems.push('录入我方服务端出口 IP 白名单')
    items.push({
      code: 'WHITELIST_OUTBOUND_MISSING',
      category: 'API 白名单与回调',
      configScope: 'EXTERNAL_VENDOR',
      stepIndex: 1,
      title: '未录入服务端出口 IP 白名单',
      level: 'BLOCK',
      message: '请至少录入一个我方出口 IP。',
      actionLabel: '去配置 IP 白名单',
      actionType: 'WIZARD_STEP'
    })
  } else if (!whitelistConfirmed) {
    missingItems.push('确认已在第三方平台后台提交白名单')
    items.push({
      code: 'WHITELIST_NOT_CONFIRMED',
      category: 'API 白名单与回调',
      configScope: 'EXTERNAL_VENDOR',
      stepIndex: 1,
      title: '尚未确认供应商侧白名单已生效',
      level: 'BLOCK',
      message: '请确认已在第三方供应商后台提交并生效白名单。',
      actionLabel: '去确认白名单',
      actionType: 'WIZARD_STEP'
    })
  } else {
    items.push({
      code: 'WHITELIST_OK',
      category: 'API 白名单与回调',
      configScope: 'EXTERNAL_VENDOR',
      stepIndex: 1,
      title: 'API 出口 IP 白名单已配置确认',
      level: 'PASS',
      message: `已配置 ${outboundIps.length} 个出口 IP 且已确认。`
    })
  }

  const vendorCode = guide.vendorCode || 'zhetaoke'
  const platformSideItems = [
    {
      code: 'PLATFORM_VENDOR_CRED_MISSING_taobao',
      category: '平台配置中心',
      configScope: 'PLATFORM_ONBOARDING',
      stepIndex: 2,
      title: '淘宝联盟 · 供应商加密凭证待配置',
      level: 'WARN',
      message: '待补齐字段：appKey, sid。请前往平台配置中心加密录入。',
      actionLabel: '去平台配置中心录入凭证',
      actionType: 'PLATFORM_CONFIG_ROUTE',
      actionRoute: `/cps-config/platform-onboarding?mode=edit&platformCode=taobao&vendorCode=${vendorCode}&step=vendor`,
      actionPlatformCode: 'taobao',
      actionVendorCode: vendorCode,
      actionStep: 'vendor'
    }
  ]

  const blockingCount = items.filter((item) => item.level === 'BLOCK').length
  const passed = blockingCount === 0
  const readinessPercent = passed ? 100 : 75
  const onboardingStage = passed ? (body.status === 1 ? 'ENABLED' : 'READY') : 'WHITELIST_PENDING'
  const onboardingStageLabel =
    onboardingStage === 'ENABLED' ? '已启用' : onboardingStage === 'READY' ? '已就绪' : '待配白名单'

  return {
    passed,
    readinessPercent,
    onboardingStage,
    onboardingStageLabel,
    blockingCount,
    warningCount: 0,
    passedCount: items.filter((item) => item.level === 'PASS').length,
    checkedAt: '2026-12-06 00:18:00',
    summary: passed
      ? '对接档案预检已通过；本系统平台配置中心尚有 1 项运行期配置待落地。'
      : `发现 ${blockingCount} 项阻断问题待修复。`,
    vendorCode,
    vendorName: guide.vendorName || '折淘客',
    vendorType: guide.vendorType || 'aggregator',
    targetPlatformCodes: guide.targetPlatformCodes || ['taobao', 'eleme'],
    eligibilityDoneCount: doneElig,
    eligibilityTotalCount: reqElig.length,
    materialDoneCount: doneMats,
    materialTotalCount: reqMats.length,
    whitelistConfigured: outboundIps.length > 0 && whitelistConfirmed,
    callbackConfigured: Boolean(body.callbackUrl),
    externalPendingCount: blockingCount,
    platformSidePendingCount: platformSideItems.length,
    missingItems,
    items,
    platformConfigStatuses: MOCK_VENDOR_GUIDES[0].supportedPlatforms.map((s) => s.runtimeStatus),
    platformSideItems
  }
}

async function mockAdminAndApis(page: Page) {
  const store: any[] = []
  let nextId = 201

  await page.addInitScript(() => {
    const expires = Date.now() + 60 * 60 * 1000
    const put = (key: string, value: unknown) =>
      localStorage.setItem(key, JSON.stringify({ c: Date.now(), e: expires, v: JSON.stringify(value) }))
    put('ACCESS_TOKEN', 'e2e-token')
    put('REFRESH_TOKEN', 'e2e-refresh')
    put('tenantId', 1)
  })

  await page.route('**/admin-api/system/dict-data/simple-list', (route) =>
    route.fulfill({ contentType: 'application/json', body: JSON.stringify(ok([])) })
  )
  await page.route('**/admin-api/system/notify-message/get-unread-count', (route) =>
    route.fulfill({ contentType: 'application/json', body: JSON.stringify(ok(0)) })
  )
  await page.route('**/admin-api/system/auth/get-permission-info', (route) =>
    route.fulfill({
      contentType: 'application/json',
      body: JSON.stringify(
        ok({
          user: { id: 1, nickname: 'E2E管理员', avatar: '', deptId: 1 },
          roles: ['admin'],
          permissions: [
            'cpx:platform:query',
            'cpx:platform:create',
            'cpx:platform:update',
            'cps:platform-onboarding:query',
            'cps:platform-onboarding:create',
            'cps:platform-onboarding:update',
            'cps:platform-onboarding:test',
            'cps:platform-onboarding:publish'
          ],
          menus: [
            {
              id: 6287,
              name: '联盟配置',
              type: 1,
              path: '/cps-config',
              component: null,
              children: [
                {
                  id: 6297,
                  name: '平台配置中心',
                  type: 2,
                  path: 'platform-onboarding',
                  component: 'cps/platformOnboarding/index',
                  componentName: 'CpsPlatformOnboarding',
                  permission: 'cps:platform-onboarding:query',
                  visible: true,
                  keepAlive: true,
                  alwaysShow: true
                },
                {
                  id: 6277,
                  name: '平台对接中心',
                  type: 2,
                  path: 'cpx/platform-profile',
                  component: 'cpx/platformProfile/index',
                  componentName: 'CpxPlatformProfile',
                  permission: 'cpx:platform:query',
                  visible: true,
                  keepAlive: true,
                  alwaysShow: true
                }
              ]
            }
          ]
        })
      )
    })
  )
  await page.route('**/admin-api/system/auth/refresh-token**', (route) =>
    route.fulfill({
      contentType: 'application/json',
      body: JSON.stringify(ok({ accessToken: 'e2e-token', refreshToken: 'e2e-refresh' }))
    })
  )

  await page.route('**/admin-api/cpx/platform-profile/**', async (route: Route) => {
    const url = new URL(route.request().url())
    const pathname = url.pathname
    if (pathname.endsWith('/vendor-guides')) {
      const guides = MOCK_VENDOR_GUIDES.map((vg) => {
        const matched = store.find((item) => item.vendorCode === vg.vendorCode || item.platformCode === vg.vendorCode)
        return matched
          ? {
              ...vg,
              existingProfileId: matched.id,
              existingReadinessPercent: matched.readinessPercent,
              existingOnboardingStage: matched.onboardingStage,
              existingOnboardingStageLabel: matched.onboardingStageLabel,
              existingStatus: matched.status
            }
          : vg
      })
      await route.fulfill({ contentType: 'application/json', body: JSON.stringify(ok(guides)) })
      return
    }
    if (pathname.endsWith('/list')) {
      await route.fulfill({ contentType: 'application/json', body: JSON.stringify(ok(store)) })
      return
    }
    if (pathname.endsWith('/preflight')) {
      const body = route.request().postDataJSON()
      await route.fulfill({
        contentType: 'application/json',
        body: JSON.stringify(ok(evaluateMockPreflight(body)))
      })
      return
    }
    if (pathname.endsWith('/create')) {
      const body = route.request().postDataJSON()
      const preflight = evaluateMockPreflight(body)
      const created = {
        ...body,
        id: nextId++,
        ...preflight,
        preflightPassed: preflight.passed
      }
      store.unshift(created)
      await route.fulfill({ contentType: 'application/json', body: JSON.stringify(ok(created.id)) })
      return
    }
    if (pathname.endsWith('/update')) {
      const body = route.request().postDataJSON()
      const preflight = evaluateMockPreflight(body)
      const idx = store.findIndex((item) => item.id === body.id)
      if (idx >= 0) {
        store[idx] = { ...store[idx], ...body, ...preflight, preflightPassed: preflight.passed }
      }
      await route.fulfill({ contentType: 'application/json', body: JSON.stringify(ok(true)) })
      return
    }
    await route.continue()
  })

  // Mock platform-onboarding endpoints for deep-link verification
  await page.route('**/admin-api/cps/platform-onboarding/**', async (route: Route) => {
    const url = new URL(route.request().url())
    if (url.pathname.endsWith('/get')) {
      await route.fulfill({
        contentType: 'application/json',
        body: JSON.stringify(
          ok({
            platformCode: 'taobao',
            mode: 'RECONFIGURE',
            draftVersion: 1,
            status: 'DRAFT',
            payload: {
              platform: { platformCode: 'taobao', platformName: '淘宝联盟', status: 0 },
              primaryVendorCode: '',
              runtimeDefaultAdzoneId: '',
              vendors: [],
              adzones: [],
              rebateRules: []
            }
          })
        )
      })
      return
    }
    if (url.pathname.endsWith('/vendor-descriptors')) {
      await route.fulfill({
        contentType: 'application/json',
        body: JSON.stringify(
          ok([
            {
              vendorCode: 'zhetaoke',
              platformCode: 'taobao',
              vendorType: 'aggregator',
              capabilities: ['SEARCH_GOODS', 'CONVERT_LINK'],
              configSchema: {
                fields: [
                  { name: 'appKey', required: true, sensitive: true },
                  { name: 'sid', required: true, sensitive: false }
                ]
              }
            }
          ])
        )
      })
      return
    }
    await route.fulfill({ contentType: 'application/json', body: JSON.stringify(ok({ list: [], total: 0 })) })
  })
}

test('平台对接中心：按 API 供应商维度引导、白名单校验、预检修复并支持直达平台配置中心定位', async ({
  page
}) => {
  await mockAdminAndApis(page)

  await page.goto('/cps-config/cpx/platform-profile')

  // 1. 展示极简 3 步引导、场景模板与按 API 供应商分组的引导矩阵
  await expect(page.getByTestId('onboarding-guide-banner')).toBeVisible()
  await expect(page.getByTestId('quick-start-scenarios')).toBeVisible()
  await expect(page.getByTestId('vendor-guide-matrix')).toBeVisible()
  await expect(page.getByTestId('vendor-card-zhetaoke')).toBeVisible()
  await expect(page.getByTestId('vendor-card-official')).toBeVisible()

  // 筛选仅查看官方直连 API
  await page.getByTestId('vendor-type-tabs').getByText('官方直连 API').click()
  await expect(page.getByTestId('vendor-card-official')).toBeVisible()
  await expect(page.getByTestId('vendor-card-zhetaoke')).toBeHidden()

  // 切回聚合 API 供应商并启动折淘客极简接入引导
  await page.getByTestId('vendor-type-tabs').getByText('聚合 API 供应商').click()
  await expect(page.getByTestId('vendor-card-zhetaoke')).toBeVisible()
  await page.getByTestId('btn-start-vendor-zhetaoke').click()

  // Step 0：折淘客自动套用预设模板（零手填摘要卡）+ 下游平台勾选
  await expect(page.getByTestId('wizard-step-0')).toBeVisible()
  await expect(page.getByTestId('preset-template-summary')).toBeVisible()
  await expect(page.getByTestId('preset-template-summary')).toContainText('zhetaoke')
  await expect(page.getByTestId('target-platform-taobao')).toBeVisible()
  await expect(page.getByTestId('target-platform-eleme')).toBeVisible()

  // Step 1：外部准备实操指引（申请模板 + PID 指南 + 白名单格式校验）
  await page.getByTestId('btn-next-step').click()
  await expect(page.getByTestId('wizard-step-1')).toBeVisible()
  await expect(page.getByTestId('copy-templates-panel')).toBeVisible()
  await expect(page.getByTestId('pid-guides-panel')).toBeVisible()
  await expect(page.getByTestId('btn-copy-whitelist-template')).toBeVisible()
  await page.getByTestId('btn-mark-all-prep-done').click()

  // 白名单非法 IP 拦截 + 合法 CIDR 录入
  await page.getByTestId('input-outbound-ip').fill('999.1.1.1')
  await page.getByTestId('btn-add-outbound-ip').click()
  await expect(page.getByTestId('error-outbound-ip')).toContainText('999.1.1.1')

  await page.getByTestId('input-outbound-ip').fill('198.51.100.0/24')
  await page.getByTestId('btn-add-outbound-ip').click()
  await expect(page.getByTestId('error-outbound-ip')).toBeHidden()

  // Step 2：平台配置中心直达看板 & 验收结果
  await page.getByTestId('btn-next-step').click()
  await expect(page.getByTestId('wizard-step-2')).toBeVisible()
  await expect(page.getByTestId('platform-side-config-entries')).toBeVisible()
  await expect(page.getByTestId('btn-goto-platform-vendor-taobao')).toBeVisible()
  await expect(page.getByTestId('preflight-item-WHITELIST_NOT_CONFIRMED')).toBeVisible()
  await expect(page.getByTestId('preflight-platform-side-section')).toBeVisible()
  await expect(page.getByTestId('btn-platform-action-PLATFORM_VENDOR_CRED_MISSING_taobao')).toBeVisible()
  await expect(page.getByTestId('btn-save-enable')).toBeDisabled()

  // 点击「去确认白名单」直跳 Step 1 勾选生效并启用保存
  await page.getByTestId('btn-fix-WHITELIST_NOT_CONFIRMED').click()
  await expect(page.getByTestId('wizard-step-1')).toBeVisible()
  await page.getByTestId('checkbox-whitelist-confirmed').click()

  await page.getByTestId('btn-next-step').click()
  await expect(page.getByTestId('btn-save-enable')).toBeEnabled()
  await page.getByTestId('btn-save-enable').click()

  // 切换到「已建对接档案」验证档案落库并回显
  await page.getByTestId('vendor-type-tabs').getByText('已建对接档案').click()
  const card = page.getByTestId('profile-card-zhetaoke')
  await expect(card).toBeVisible()
  await expect(card).toContainText('已启用')
  await expect(card).toContainText('100%')

  // 切回聚合商视图，点击折淘客卡片上的「淘宝联盟」平台侧配置入口，验证精准跳转并定位到 API 供应商步骤
  await page.getByTestId('vendor-type-tabs').getByText('聚合 API 供应商').click()
  await page.getByTestId('vendor-zhetaoke-platform-taobao').click()

  await expect(page).toHaveURL(/\/cps-config\/platform-onboarding\?.*platformCode=taobao.*vendorCode=zhetaoke.*step=vendor/)
  await expect(page.getByTestId('vendor-focus-banner')).toBeVisible()
  await expect(page.getByTestId('vendor-focus-banner')).toContainText('zhetaoke')
})
