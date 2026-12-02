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

const makeGoods = (start: number, count: number, prefix = 'TB') =>
  Array.from({ length: count }, (_, idx) => {
    const num = start + idx
    return {
      goodsId: `${prefix}-${num}`,
      platformCode: 'taobao',
      vendorCode: 'haodanku',
      title: `测试返利商品 ${prefix}-${num}`,
      originalPrice: 99,
      actualPrice: 59.9,
      couponPrice: 10,
      commissionRate: 12.5,
      commissionAmount: 7.49,
      monthSales: 1000 + num,
      shopName: `测试店铺 ${num}`
    }
  })

async function mockAdminBootstrap(page: Page) {
  await page.addInitScript(() => {
    const expires = Date.now() + 60 * 60 * 1000
    const put = (key: string, value: unknown) =>
      localStorage.setItem(
        key,
        JSON.stringify({ c: Date.now(), e: expires, v: JSON.stringify(value) })
      )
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
          user: { id: 1, nickname: 'E2E管理员', avatar: '', deptId: 1 },
          roles: ['admin'],
          permissions: ['cps:goods-square:query'],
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
        ok([{ id: 1, platformCode: 'taobao', platformName: '淘宝', status: 1 }])
      )
    })
  )

  await page.route('**/admin-api/cps/api-vendor/**', (route) =>
    route.fulfill({ contentType: 'application/json', body: JSON.stringify(ok([])) })
  )

  await page.route('**/admin-api/cps/selection-theme/**', (route) =>
    route.fulfill({
      contentType: 'application/json',
      body: JSON.stringify(ok({ list: [], total: 0 }))
    })
  )
}

test.describe('CPS Goods Square infinite scroll', () => {
  test('dynamically loads next page on scroll to bottom, deduplicates, and stops at end', async ({
    page
  }) => {
    await mockAdminBootstrap(page)

    const searchRequests: Array<{ pageNo: string | null; pageId: string | null; keyword: string | null }> = []

    await page.route('**/admin-api/cps/goods-square/**', (route) => {
      const url = new URL(route.request().url())
      const path = url.pathname
      if (path.endsWith('/meta')) {
        return route.fulfill({
          contentType: 'application/json',
          body: JSON.stringify(
            ok({
              platformCode: 'taobao',
              vendorCode: 'haodanku',
              metaSource: 'haodanku',
              usingVendorMeta: true,
              taobaoSelectionSupported: true,
              activities: [],
              hotKeywords: [{ value: '洗衣液', label: '洗衣液' }],
              categories: [
                { value: '0', label: '全部' },
                { value: '10', label: '居家日用' }
              ],
              sortOptions: [],
              filterOptions: []
            })
          )
        })
      }
      if (path.endsWith('/hot-keywords')) {
        return route.fulfill({
          contentType: 'application/json',
          body: JSON.stringify(ok([{ value: '洗衣液', label: '洗衣液' }]))
        })
      }
      if (path.endsWith('/search')) {
        const pageNo = url.searchParams.get('pageNo')
        const pageId = url.searchParams.get('pageId')
        const keyword = url.searchParams.get('keyword')
        searchRequests.push({ pageNo, pageId, keyword })

        if (keyword === '洗衣液') {
          return route.fulfill({
            contentType: 'application/json',
            body: JSON.stringify(
              ok({
                list: makeGoods(1, 4, 'XY'),
                total: 4,
                pageNo: 1,
                pageSize: 20,
                actualVendorCode: 'haodanku',
                routeMode: 'AUTO'
              })
            )
          })
        }

        if (pageNo === '1') {
          return route.fulfill({
            contentType: 'application/json',
            body: JSON.stringify(
              ok({
                // Simulates Haodanku returning total == pageSize (20) with cursor min_id=21
                list: makeGoods(1, 20),
                total: 20,
                nextPageId: '21',
                pageNo: 1,
                pageSize: 20,
                requestedVendorCode: 'official',
                actualVendorCode: 'haodanku',
                routeMode: 'AUTO',
                fallbackUsed: true
              })
            )
          })
        }

        if (pageNo === '2') {
          // Includes one duplicate item (TB-20) + 5 new items, fewer than pageSize => end of list
          return route.fulfill({
            contentType: 'application/json',
            body: JSON.stringify(
              ok({
                list: [...makeGoods(20, 1), ...makeGoods(21, 5)],
                total: 6,
                pageNo: 2,
                pageSize: 20,
                requestedVendorCode: 'official',
                actualVendorCode: 'haodanku',
                routeMode: 'AUTO',
                fallbackUsed: true
              })
            )
          })
        }

        return route.fulfill({
          contentType: 'application/json',
          body: JSON.stringify(ok({ list: [], total: 0, pageNo: Number(pageNo), pageSize: 20 }))
        })
      }

      return route.fulfill({ contentType: 'application/json', body: JSON.stringify(ok([])) })
    })

    await page.setViewportSize({ width: 1280, height: 760 })
    await page.goto('/cps-ops/goods/square')

    const cards = page.locator('.goods-card')
    await expect(cards).toHaveCount(20)
    await expect(page.getByTestId('goods-square-load-more')).toContainText('下拉自动加载下一页')

    // Scroll layout scrollbar container to bottom to trigger dynamic next-page load
    await page.evaluate(() => {
      const wrap = document.querySelector('.v-layout-content-scrollbar .el-scrollbar__wrap')
      if (wrap) {
        wrap.scrollTop = wrap.scrollHeight
        wrap.dispatchEvent(new Event('scroll'))
      } else {
        window.scrollTo(0, document.body.scrollHeight)
      }
    })

    await expect(cards).toHaveCount(25)
    await expect(page.getByTestId('goods-square-load-more')).toContainText('已加载全部 25 个商品')
    expect(searchRequests).toEqual([
      { pageNo: '1', pageId: null, keyword: '今日精选' },
      { pageNo: '2', pageId: '21', keyword: '今日精选' }
    ])

    // Switching keyword should reset pagination cleanly to page 1 without stale pageId
    await page.getByText('洗衣液', { exact: true }).click()
    await expect(cards).toHaveCount(4)
    await expect(page.getByTestId('goods-square-load-more')).toContainText('已加载全部 4 个商品')
    expect(searchRequests[2]).toEqual({ pageNo: '1', pageId: null, keyword: '洗衣液' })
  })

  test('preserves previous page vendor route summary when append page returns empty list', async ({
    page
  }) => {
    await mockAdminBootstrap(page)

    await page.route('**/admin-api/cps/goods-square/**', (route) => {
      const url = new URL(route.request().url())
      const path = url.pathname
      if (path.endsWith('/meta')) {
        return route.fulfill({
          contentType: 'application/json',
          body: JSON.stringify(
            ok({
              platformCode: 'taobao',
              vendorCode: 'official',
              metaSource: 'default',
              usingVendorMeta: false,
              taobaoSelectionSupported: false,
              activities: [],
              hotKeywords: [],
              categories: [
                { value: '0', label: '全部' },
                { value: '4', label: '美妆' }
              ],
              sortOptions: [],
              filterOptions: []
            })
          )
        })
      }
      if (path.endsWith('/hot-keywords')) {
        return route.fulfill({
          contentType: 'application/json',
          body: JSON.stringify(ok([]))
        })
      }
      if (path.endsWith('/search')) {
        const pageNo = url.searchParams.get('pageNo')
        if (pageNo === '1') {
          return route.fulfill({
            contentType: 'application/json',
            body: JSON.stringify(
              ok({
                list: makeGoods(1, 19, 'MZ'),
                total: 19,
                nextPageId: '20',
                pageNo: 1,
                pageSize: 20,
                requestedVendorCode: 'official',
                actualVendorCode: 'haodanku',
                routeMode: 'AUTO',
                fallbackUsed: true
              })
            )
          })
        }
        return route.fulfill({
          contentType: 'application/json',
          body: JSON.stringify(
            ok({
              list: [],
              total: 0,
              pageNo: Number(pageNo),
              pageSize: 20,
              requestedVendorCode: 'official',
              actualVendorCode: 'official',
              routeMode: 'AUTO',
              fallbackUsed: false
            })
          )
        })
      }
      return route.fulfill({ contentType: 'application/json', body: JSON.stringify(ok([])) })
    })

    await page.setViewportSize({ width: 1280, height: 760 })
    await page.goto('/cps-ops/goods/square')

    const cards = page.locator('.goods-card')
    await expect(cards).toHaveCount(19)
    await expect(page.locator('.result-summary')).toContainText('实际执行：好单库（自动回退）')

    await page.evaluate(() => {
      const wrap = document.querySelector('.v-layout-content-scrollbar .el-scrollbar__wrap')
      if (wrap) {
        wrap.scrollTop = wrap.scrollHeight
        wrap.dispatchEvent(new Event('scroll'))
      } else {
        window.scrollTo(0, document.body.scrollHeight)
      }
    })

    await expect(page.getByTestId('goods-square-load-more')).toContainText('已加载全部 19 个商品')
    await expect(page.locator('.result-summary')).toContainText('实际执行：好单库（自动回退）')
  })
})
