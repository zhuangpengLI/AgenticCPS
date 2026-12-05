import { expect, test } from '@playwright/test'
import type { Page, Route } from '@playwright/test'

const ok = (data: unknown) => ({ code: 200, data, msg: '' })

const MOCK_TEMPLATES = [
  {
    templateCode: 'taobao',
    platformCode: 'taobao',
    platformName: '淘宝联盟 / 聚合渠道',
    category: '综合电商',
    tagline: '支持官方淘宝联盟与聚合通道，适配 CPS 与高佣渠道归因',
    recommendedMethods: 'CPS,CPA',
    defaultApiBaseUrl: 'https://openapi.dataoke.com',
    recommendedCallbackPath: '/openapi/cpx/events/callback/taobao',
    defaultImportTemplate: 'CSV：order_id,item_id,adzone_id,pay_amount,commission_amount',
    officialPortalName: '淘宝联盟开放平台',
    officialPortalUrl: 'https://pub.alimama.com/',
    whitelistGuide: '请将固定出口 IP 提交至第三方后台白名单并配置 HTTPS 回调地址。',
    defaultSignAlgorithm: 'HMAC_SHA256',
    defaultSignHeader: 'X-Signature',
    systemOutboundIps: ['203.0.113.10'],
    systemCallbackBaseUrl: 'https://cps.example.com',
    eligibilityItems: [
      {
        key: 'entity_license',
        title: '企业主体与结算账户认证',
        category: '主体资质',
        description: '完成营业执照与对公账户绑定。',
        required: true,
        status: 'PENDING',
        custom: false
      },
      {
        key: 'high_commission_perm',
        title: '高佣转链与订单同步权限',
        category: 'API 权限',
        description: '已开通高效转链与订单查询权限。',
        required: true,
        status: 'PENDING',
        custom: false
      }
    ],
    materialItems: [
      {
        key: 'app_key_secret',
        title: 'AppKey / AppSecret 或聚合 API Key',
        description: '敏感凭证在平台配置中心托管。',
        obtainPath: '开放平台 -> 应用管理',
        required: true,
        sensitive: true,
        status: 'NOT_READY',
        custom: false
      },
      {
        key: 'pid_adzone',
        title: '默认推广位 PID / AdzoneId 清单',
        description: '至少准备 1 个默认通用推广位。',
        obtainPath: '淘宝联盟 -> 推广位管理',
        required: true,
        sensitive: false,
        status: 'NOT_READY',
        custom: false
      }
    ]
  },
  {
    templateCode: 'jd',
    platformCode: 'jd',
    platformName: '京东联盟',
    category: '综合电商',
    tagline: '适用于京东商品选品、推广转链与订单归因',
    recommendedMethods: 'CPS,CPA',
    defaultApiBaseUrl: 'https://api.jd.com/routerjson',
    recommendedCallbackPath: '/openapi/cpx/events/callback/jd',
    defaultImportTemplate: 'CSV：order_id,sku_id,position_id',
    officialPortalName: '京东联盟',
    officialPortalUrl: 'https://union.jd.com/',
    whitelistGuide: '提交出口 IP 白名单并配置签名校验。',
    defaultSignAlgorithm: 'MD5',
    defaultSignHeader: 'X-Signature',
    systemOutboundIps: ['203.0.113.10'],
    systemCallbackBaseUrl: 'https://cps.example.com',
    eligibilityItems: [
      {
        key: 'jd_entity',
        title: '企业实名认证',
        category: '主体资质',
        required: true,
        status: 'PENDING',
        custom: false
      }
    ],
    materialItems: [
      {
        key: 'jd_union_id',
        title: 'UnionId 与默认推广位',
        required: true,
        sensitive: false,
        status: 'NOT_READY',
        custom: false
      }
    ]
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
      stepIndex: 1,
      title: '必填接入资格未全部满足',
      level: 'BLOCK',
      message: '请完成全部必填资格自查。',
      actionLabel: '去完成资格检查'
    })
  }

  if (doneMats === reqMats.length) {
    items.push({
      code: 'MATERIALS_READY',
      category: '接入材料',
      stepIndex: 2,
      title: '必填接入材料已全部备齐',
      level: 'PASS',
      message: `已完成 ${doneMats}/${reqMats.length} 项必填材料准备。`
    })
  } else {
    missingItems.push('尚有必填接入材料未备齐')
    items.push({
      code: 'MATERIALS_INCOMPLETE',
      category: '接入材料',
      stepIndex: 2,
      title: '必填接入材料未备齐',
      level: 'BLOCK',
      message: '请备齐全部必填材料。',
      actionLabel: '去准备接入材料'
    })
  }

  if (outboundIps.length === 0) {
    missingItems.push('录入我方服务端出口 IP 白名单')
    items.push({
      code: 'WHITELIST_OUTBOUND_MISSING',
      category: '白名单与回调',
      stepIndex: 3,
      title: '未录入服务端出口 IP 白名单',
      level: 'BLOCK',
      message: '请至少录入一个我方出口 IP。',
      actionLabel: '去配置 IP 白名单'
    })
  } else if (!whitelistConfirmed) {
    missingItems.push('确认已在第三方平台后台提交白名单')
    items.push({
      code: 'WHITELIST_NOT_CONFIRMED',
      category: '白名单与回调',
      stepIndex: 3,
      title: '尚未确认平台侧白名单已生效',
      level: 'BLOCK',
      message: '请确认已在第三方平台后台提交并生效白名单。',
      actionLabel: '去确认白名单'
    })
  } else {
    items.push({
      code: 'WHITELIST_OK',
      category: '白名单与回调',
      stepIndex: 3,
      title: 'IP 与域名白名单已配置确认',
      level: 'PASS',
      message: `已配置 ${outboundIps.length} 个出口 IP 且已确认。`
    })
  }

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
    checkedAt: '2026-12-05 22:58:00',
    summary: passed ? '所有必填接入资格、材料与白名单校验均已通过，可立即启用。' : `发现 ${blockingCount} 项阻断问题待修复。`,
    eligibilityDoneCount: doneElig,
    eligibilityTotalCount: reqElig.length,
    materialDoneCount: doneMats,
    materialTotalCount: reqMats.length,
    whitelistConfigured: outboundIps.length > 0 && whitelistConfirmed,
    callbackConfigured: Boolean(body.callbackUrl),
    missingItems,
    items
  }
}

async function mockAdminAndCpxApi(page: Page) {
  const store: any[] = []
  let nextId = 101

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
          permissions: ['cpx:platform:query', 'cpx:platform:create', 'cpx:platform:update'],
          menus: [
            {
              id: 6287,
              name: '联盟配置',
              type: 1,
              path: '/cps-config',
              component: null,
              children: [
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
    if (pathname.endsWith('/templates')) {
      await route.fulfill({ contentType: 'application/json', body: JSON.stringify(ok(MOCK_TEMPLATES)) })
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
}

test('平台对接中心：空态模板引导、资格与材料核验、非法 IP 拦截、预检阻断修复并启用回显', async ({
  page
}) => {
  await mockAdminAndCpxApi(page)

  await page.goto('/cps-config/cpx/platform-profile')

  // 1. 空态展示 5 步指引和模板画廊
  await expect(page.getByTestId('onboarding-guide-banner')).toBeVisible()
  await expect(page.getByTestId('empty-template-gallery')).toBeVisible()
  await expect(page.getByTestId('template-card-taobao')).toBeVisible()
  await expect(page.getByTestId('template-card-jd')).toBeVisible()

  // 2. 点击淘宝模板一键初始化向导
  await page.getByTestId('btn-start-template-taobao').click()
  await expect(page.getByTestId('wizard-step-0')).toBeVisible()
  await expect(page.getByTestId('input-platform-code')).toHaveValue('taobao')

  // 进入 Step 1：接入资格检查
  await page.getByTestId('btn-next-step').click()
  await expect(page.getByTestId('wizard-step-1')).toBeVisible()
  await page.getByRole('button', { name: '一键标记全部已满足' }).click()

  // 进入 Step 2：接入材料准备
  await page.getByTestId('btn-next-step').click()
  await expect(page.getByTestId('wizard-step-2')).toBeVisible()
  await page.getByRole('button', { name: '一键标记全部已备齐' }).click()

  // 进入 Step 3：白名单与回调配置 — 验证非法 IP 拦截
  await page.getByTestId('btn-next-step').click()
  await expect(page.getByTestId('wizard-step-3')).toBeVisible()

  await page.getByTestId('input-outbound-ip').fill('999.1.1.1')
  await page.getByTestId('btn-add-outbound-ip').click()
  await expect(page.getByTestId('error-outbound-ip')).toContainText('999.1.1.1')

  // 录入合法出口 IP 与 OAuth 域名，但暂不勾选白名单确认，验证预检阻断
  await page.getByTestId('input-outbound-ip').fill('198.51.100.0/24')
  await page.getByTestId('btn-add-outbound-ip').click()
  await expect(page.getByTestId('error-outbound-ip')).toBeHidden()

  // 进入 Step 4：预检阻断提示
  await page.getByTestId('btn-next-step').click()
  await expect(page.getByTestId('wizard-step-4')).toBeVisible()
  await expect(page.getByTestId('preflight-item-WHITELIST_NOT_CONFIRMED')).toBeVisible()
  await expect(page.getByTestId('btn-save-enable')).toBeDisabled()

  // 点击「去确认白名单」直跳 Step 3 修复
  await page.getByTestId('btn-fix-WHITELIST_NOT_CONFIRMED').click()
  await expect(page.getByTestId('wizard-step-3')).toBeVisible()
  await page.getByTestId('checkbox-whitelist-confirmed').click()

  // 回到 Step 4，预检通过并保存启用
  await page.getByTestId('btn-next-step').click()
  await expect(page.getByTestId('wizard-step-4')).toBeVisible()
  await expect(page.getByText('接入预检已通过')).toBeVisible()
  await expect(page.getByTestId('btn-save-enable')).toBeEnabled()

  await page.getByTestId('btn-save-enable').click()

  // 列表刷新并展示已启用的平台卡片
  const card = page.getByTestId('profile-card-taobao')
  await expect(card).toBeVisible()
  await expect(card).toContainText('已启用')
  await expect(card).toContainText('白名单 已确认')
  await expect(card).toContainText('100%')

  // 刷新页面验证持久回显
  await page.reload()
  await expect(page.getByTestId('profile-card-taobao')).toBeVisible()
  await expect(page.getByTestId('profile-card-taobao')).toContainText('白名单 已确认')
})
