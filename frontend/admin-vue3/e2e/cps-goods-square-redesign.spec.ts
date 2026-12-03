import { expect, test, type Page } from '@playwright/test'

const ok = <T>(data: T) => ({ code: 0, msg: '', data })

const goodsSquareMenu = {
  id: 6218,
  name: '返利商品广场',
  type: 2,
  path: 'goods/square',
  component: 'cps/goods/square/index',
  componentName: 'CpsGoodsSquare',
  permission: 'cps:goods-square:query',
  visible: true,
  keepAlive: true,
  alwaysShow: true
}

async function mockBootstrap(page: Page) {
  await page.addInitScript(() => {
    const expires = Date.now() + 60 * 60 * 1000
    const put = (key: string, value: unknown) =>
      localStorage.setItem(key, JSON.stringify({ c: Date.now(), e: expires, v: JSON.stringify(value) }))
    put('ACCESS_TOKEN', 'e2e-token')
    put('REFRESH_TOKEN', 'e2e-refresh')
    put('tenantId', 1)
  })

  await page.route('**/admin-api/**', (route) =>
    route.fulfill({ contentType: 'application/json', body: JSON.stringify(ok(null)) })
  )

  await page.route('**/admin-api/system/auth/get-permission-info', (route) =>
    route.fulfill({
      contentType: 'application/json',
      body: JSON.stringify(
        ok({
          user: { id: 1, nickname: '运营管理员', avatar: '', deptId: 1 },
          roles: ['admin'],
          permissions: ['cps:goods-square:query', 'cps:goods-square:link'],
          menus: [
            {
              id: 6200,
              name: '联盟运营',
              type: 1,
              path: '/cps-ops',
              component: null,
              visible: true,
              keepAlive: true,
              alwaysShow: true,
              children: [goodsSquareMenu]
            }
          ]
        })
      )
    })
  )

  await page.route('**/admin-api/system/auth/refresh-token**', (route) =>
    route.fulfill({ contentType: 'application/json', body: JSON.stringify(ok('e2e-token')) })
  )

  await page.route('**/admin-api/system/menu/**', (route) =>
    route.fulfill({ contentType: 'application/json', body: JSON.stringify(ok([goodsSquareMenu])) })
  )

  await page.route('**/admin-api/cps/platform/list-enabled**', (route) =>
    route.fulfill({
      contentType: 'application/json',
      body: JSON.stringify(
        ok([
          { id: 1, platformCode: 'taobao', platformName: '淘宝', status: 1 },
          { id: 3, platformCode: 'pdd', platformName: '拼多多', status: 1 }
        ])
      )
    })
  )

  await page.route('**/admin-api/cps/api-vendor/**', (route) => {
    const url = new URL(route.request().url())
    const platform = url.searchParams.get('platformCode') || 'taobao'
    const vendors =
      platform === 'pdd'
        ? [{ vendorCode: 'official', vendorName: '拼多多官方联盟' }]
        : [
            { vendorCode: 'dataoke', vendorName: '大淘客' },
            { vendorCode: 'haodanku', vendorName: '好单库' }
          ]
    return route.fulfill({ contentType: 'application/json', body: JSON.stringify(ok(vendors)) })
  })

  await page.route('**/admin-api/cps/selection-theme/**', (route) =>
    route.fulfill({
      contentType: 'application/json',
      body: JSON.stringify(
        ok({
          list: [{ id: 101, themeCode: 'HIGH_COMM_DAILY', themeName: '高佣日百' }],
          total: 1
        })
      )
    })
  )
}

test.describe('CPS Goods Square redesign', () => {
  test('transparent initial feed, smart input detection, debounced suggestions, AI preset + undo, and multi-platform capability adaptation', async ({
    page
  }) => {
    await mockBootstrap(page)

    const searchQueries: Array<{ path: string; keyword: string | null; searchField: string | null; priceLower: string | null }> = []

    await page.route('**/admin-api/cps/goods-square/**', (route) => {
      const url = new URL(route.request().url())
      const path = url.pathname

      if (path.endsWith('/meta')) {
        const platform = url.searchParams.get('platformCode') || 'taobao'
        if (platform === 'pdd') {
          return route.fulfill({
            contentType: 'application/json',
            body: JSON.stringify(
              ok({
                platformCode: 'pdd',
                vendorCode: 'official',
                metaSource: 'default',
                usingVendorMeta: false,
                taobaoSelectionSupported: false,
                supportsPromotionLink: true,
                supportsImageSearch: false,
                supportsVendorRanking: false,
                supportsSuggestions: true,
                supportsSuperSearch: false,
                hotKeywordsSource: 'preset',
                suggestionsSource: 'local_derived',
                categoriesSource: 'preset',
                supportedSearchModes: ['keyword'],
                supportedFilterKeys: [],
                pageLocalFilterKeys: ['minCommissionAmount'],
                initialFeedStrategies: [{ value: 'AUTO', label: '精选推荐' }],
                activities: [],
                hotKeywords: [{ value: '抽纸', label: '抽纸' }],
                categories: [
                  { value: '0', label: '全部' },
                  { value: '10', label: '居家日用' }
                ],
                sortOptions: [{ value: '0', label: '综合' }],
                filterOptions: []
              })
            )
          })
        }
        return route.fulfill({
          contentType: 'application/json',
          body: JSON.stringify(
            ok({
              platformCode: 'taobao',
              vendorCode: 'dataoke',
              metaSource: 'dataoke',
              usingVendorMeta: true,
              taobaoSelectionSupported: true,
              supportsPromotionLink: true,
              supportsImageSearch: true,
              supportsVendorRanking: true,
              supportsSuggestions: true,
              supportsSuperSearch: true,
              hotKeywordsSource: 'dataoke',
              suggestionsSource: 'vendor_api',
              categoriesSource: 'dataoke',
              supportedSearchModes: ['keyword', 'goods_id', 'link_parse', 'dataoke_super', 'dataoke_image'],
              supportedFilterKeys: [
                'priceLowerLimit',
                'priceUpperLimit',
                'hasCoupon',
                'categoryId',
                'minCommissionRate',
                'minMonthSales',
                'tmallOnly',
                'brandOnly'
              ],
              pageLocalFilterKeys: ['minCommissionAmount'],
              initialFeedStrategies: [
                { value: 'AUTO', label: '精选推荐' },
                { value: 'SELECTION_THEME', label: '选品库主题' },
                { value: 'VENDOR_FEED', label: '官方/供应商榜单' }
              ],
              activities: [{ value: 'DAILY_EXPLOSIVE', label: '大淘客爆品清单' }],
              hotKeywords: [
                { value: '洗衣液', label: '洗衣液' },
                { value: '防晒霜', label: '防晒霜' }
              ],
              categories: [
                { value: '0', label: '全部' },
                { value: '10', label: '居家日用' },
                { value: '4', label: '美妆' }
              ],
              sortOptions: [
                { value: '0', label: '综合' },
                { value: '1', label: '月热销' },
                { value: '4', label: '佣金比例' }
              ],
              filterOptions: []
            })
          )
        })
      }

      if (path.endsWith('/search-history')) {
        return route.fulfill({
          contentType: 'application/json',
          body: JSON.stringify(ok([{ id: 1, platformCode: 'taobao', keyword: '防晒喷雾', searchCount: 3 }]))
        })
      }

      if (path.endsWith('/ai-recommendations')) {
        return route.fulfill({
          contentType: 'application/json',
          body: JSON.stringify(
            ok({
              platformCode: url.searchParams.get('platformCode') || 'taobao',
              vendorCode: 'dataoke',
              source: 'ai',
              recommendedKeywords: [{ keyword: '浓缩洗衣液', reasonTag: '常搜', reasonDesc: '近期高频选品词' }],
              recommendedFilterPresets: [
                {
                  title: '历史常买价位 · ¥19-69 + 有券',
                  reasonDesc: '基于近30天历史成交价格分布',
                  filters: { priceLowerLimit: 19, priceUpperLimit: 69, hasCoupon: 1 }
                }
              ]
            })
          )
        })
      }

      if (path.endsWith('/suggestions')) {
        return route.fulfill({
          contentType: 'application/json',
          body: JSON.stringify(
            ok([{ value: '防晒霜清爽', label: '防晒霜清爽', tag: '热搜', description: '320 个商品' }])
          )
        })
      }

      if (path.endsWith('/initial-feed')) {
        const platform = url.searchParams.get('platformCode') || 'taobao'
        searchQueries.push({
          path: '/initial-feed',
          keyword: null,
          searchField: null,
          priceLower: url.searchParams.get('priceLowerLimit')
        })
        if (platform === 'pdd') {
          return route.fulfill({
            contentType: 'application/json',
            body: JSON.stringify(
              ok({
                list: [
                  {
                    goodsId: 'PDD-1',
                    platformCode: 'pdd',
                    vendorCode: 'official',
                    title: '拼多多精选抽纸',
                    actualPrice: 15.9,
                    commissionRate: 14,
                    commissionAmount: 2.22,
                    monthSales: 5000
                  }
                ],
                total: 1,
                pageNo: 1,
                pageSize: 20,
                actualVendorCode: 'official',
                routeMode: 'AUTO',
                sourceType: 'PLATFORM_DEFAULT_CONFIG',
                sourceLabel: '拼多多 · 默认推荐配置'
              })
            )
          })
        }
        return route.fulfill({
          contentType: 'application/json',
          body: JSON.stringify(
            ok({
              list: [
                {
                  goodsId: 'TB-101',
                  platformCode: 'taobao',
                  vendorCode: 'dataoke',
                  title: '高佣浓缩洗衣液',
                  actualPrice: 29.9,
                  commissionRate: 22,
                  commissionAmount: 6.58,
                  monthSales: 3200
                }
              ],
              total: 1,
              pageNo: 1,
              pageSize: 20,
              actualVendorCode: 'dataoke',
              routeMode: 'LOCAL_THEME',
              sourceType: 'SELECTION_THEME',
              sourceLabel: '选品库主题「高佣日百」'
            })
          )
        })
      }

      if (path.endsWith('/search')) {
        const kw = url.searchParams.get('keyword')
        searchQueries.push({
          path: '/search',
          keyword: kw,
          searchField: url.searchParams.get('searchField'),
          priceLower: url.searchParams.get('priceLowerLimit')
        })
        return route.fulfill({
          contentType: 'application/json',
          body: JSON.stringify(
            ok({
              list: kw === '不存在的冷门词xyz'
                ? []
                : [
                    {
                      goodsId: 'TB-202',
                      platformCode: 'taobao',
                      vendorCode: 'dataoke',
                      title: `搜索结果 ${kw}`,
                      actualPrice: 39.9,
                      commissionRate: 18,
                      commissionAmount: 7.18,
                      monthSales: 1200
                    }
                  ],
              total: kw === '不存在的冷门词xyz' ? 0 : 1,
              pageNo: 1,
              pageSize: 20,
              actualVendorCode: 'dataoke',
              routeMode: 'AUTO',
              sourceType: 'ACTIVE_SEARCH',
              sourceLabel: '淘宝搜索 · 大淘客（自动路由）',
              emptyReasonCode: kw === '不存在的冷门词xyz' ? 'NO_MATCH' : undefined
            })
          )
        })
      }

      return route.fulfill({ contentType: 'application/json', body: JSON.stringify(ok([])) })
    })

    await page.setViewportSize({ width: 1440, height: 900 })
    await page.goto('/cps-ops/goods/square')

    // 1. 初始加载来源明确透明，无“今日精选”伪关键词，且首屏可见商品卡片
    await expect(page.getByTestId('source-badge')).toContainText('来源：选品库主题「高佣日百」')
    await expect(page.getByTestId('goods-square-search-input')).toHaveValue('')
    await expect(page.getByTestId('active-filter-chips')).toHaveCount(0)
    await expect(page.locator('.goods-card')).toHaveCount(1)
    await expect(page.getByTestId('image-search-btn')).toBeVisible()

    // 2. 点击 AI 筛选配方一键套用并支持一键撤销
    await expect(page.getByTestId('ai-recommend-bar')).toBeVisible()
    await page.getByTestId('ai-preset-pill').first().click()
    await expect(page.getByTestId('active-filter-chips')).toContainText('价格: ¥19-69')
    await expect(page.getByTestId('ai-undo-btn')).toBeVisible()
    await page.getByTestId('ai-undo-btn').click()
    await expect(page.getByTestId('active-filter-chips')).toHaveCount(0)

    // 3. 智能识别商品 ID 与防抖联想词
    const searchInput = page.getByTestId('goods-square-search-input')
    await searchInput.fill('681234567890')
    await expect(page.getByTestId('smart-detect-badge')).toContainText('商品ID')
    await searchInput.fill('防晒霜')
    await expect(page.getByTestId('smart-detect-badge')).toContainText('关键词')
    await expect(page.getByTestId('search-popover')).toContainText('防晒霜清爽')
    await page.getByTestId('search-popover').getByText('防晒霜清爽').click()
    await expect(page.getByTestId('source-badge')).toContainText('淘宝搜索 · 大淘客（自动路由）')

    // 4. 空态引导按钮（支持切换超级搜索 / 返回精选推荐）
    await searchInput.fill('不存在的冷门词xyz')
    await page.getByTestId('goods-square-search-btn').click()
    await expect(page.getByTestId('goods-square-empty')).toBeVisible()
    await expect(page.getByTestId('goods-square-empty')).toContainText('切换至大淘客超级搜索')

    // 5. 切换至拼多多官方：动态隐藏不支持的搜图/天猫筛选并展示默认推荐配置来源
    await page.getByTestId('goods-square-empty').getByText('返回默认精选推荐').click()
    await page.getByTestId('platform-tab-pdd').click()
    await expect(page.getByTestId('source-badge')).toContainText('来源：拼多多 · 默认推荐配置')
    await expect(page.getByTestId('image-search-btn')).toHaveCount(0)
    await page.getByTestId('advanced-filter-toggle').click()
    await expect(page.getByTestId('prop-tag-tmallOnly')).toHaveCount(0)
  })
})
