import { expect, test } from '@playwright/test'
import { existsSync, readFileSync } from 'node:fs'
import { resolve } from 'node:path'

// Use the actual tree exported by sync_ai_feature_menus.py, including legacy URLs.
const fixture = resolve(
  process.env.AI_MENU_FIXTURE || '../../.omx/tmp/ai-feature-menu-preview.json'
)
type Menu = {
  name: string
  path: string
  componentName?: string
  children?: Menu[]
}
const menus: Menu[] = existsSync(fixture) ? JSON.parse(readFileSync(fixture, 'utf8')) : []
const pages = new Map<string, { path: string; title: string }>()
const collect = (items: Menu[], parent = '') => {
  for (const item of items) {
    const path = item.path.startsWith('/') ? item.path : `${parent}/${item.path}`
    if (item.componentName) pages.set(item.componentName, { path, title: item.name })
    if (item.children) collect(item.children, path)
  }
}
collect(menus)

test('database AI menus resolve to all workbenches and management pages', async ({ page }) => {
  test.skip(!menus.length, 'Export the database menu preview using script/sync_ai_feature_menus.py')
  test.setTimeout(300_000)
  const errors: string[] = []
  page.on('pageerror', (error) => errors.push(error.message))
  await page.addInitScript(() => {
    const put = (key: string, value: unknown) =>
      localStorage.setItem(
        key,
        JSON.stringify({ c: Date.now(), e: Date.now() + 3_600_000, v: JSON.stringify(value) })
      )
    put('ACCESS_TOKEN', 'ai-menu-verification')
    put('REFRESH_TOKEN', 'ai-menu-verification-refresh')
    put('tenantId', 1)
  })
  await page.route('**/admin-api/**', (route) => {
    const path = new URL(route.request().url()).pathname
    let data: unknown = /page$/i.test(path) ? { list: [], total: 0 } : []
    if (path.endsWith('/system/auth/get-permission-info')) {
      data = {
        user: { id: 1, nickname: '菜单验收', avatar: '', deptId: 1 },
        roles: ['super_admin'],
        permissions: ['*:*:*'],
        menus
      }
    } else if (path.endsWith('/ai/request-log/statistics')) {
      data = {
        requestCount: 0,
        inputTokens: 0,
        outputTokens: 0,
        totalTokens: 0,
        knownUsageCount: 0,
        unknownUsageCount: 0
      }
    }
    return route.fulfill({ json: { code: 0, data, msg: '' } })
  })

  const workbenches = [
    ['AiImage', 'AI 图片生成'],
    ['AiMusic', '音乐广场'],
    ['AiWrite', 'AI 写作翻译'],
    ['AiMindMap', '思维导图创作中心'],
    ['AiOcr', 'AI 图片识别'],
    ['AiAsr', 'AI 语音识别'],
    ['AiSpeech', '我的语音'],
    ['AiPpt', '我的 PPT'],
    ['AiVideo', '公开作品'],
    ['AiDrama', '我的项目']
  ]
  for (const [name, label] of workbenches) {
    const target = pages.get(name)
    expect(target, name).toBeDefined()
    await page.goto(target!.path)
    await expect(page.getByText(label, { exact: true }).first()).toBeVisible({ timeout: 45_000 })
    await expect(page).toHaveURL(new RegExp(`${target!.path}$`))
    await expect(
      page.locator('.el-menu-item.is-active').filter({ hasText: target!.title }).first()
    ).toBeVisible()
  }
  for (const name of [...workbenches.map(([name]) => name + 'Manager'), 'AiRequestLog']) {
    const target = pages.get(name)
    expect(target, name).toBeDefined()
    await page.goto(target!.path)
    await expect(page.locator('.el-table').first()).toBeVisible({ timeout: 45_000 })
    await expect(page.getByRole('button', { name: '搜索', exact: true }).first()).toBeVisible()
    await expect(page).toHaveURL(new RegExp(`${target!.path}$`))
    await expect(
      page.locator('.el-menu-item.is-active').filter({ hasText: target!.title }).first()
    ).toBeVisible()
  }
  // Verify a sidebar navigation and the existing short-drama editor entry.
  await page
    .locator('.el-menu-item')
    .filter({ hasText: /^AI 短剧制作$/ })
    .click()
  await page.getByRole('button', { name: '新建项目', exact: true }).click()
  await expect(page).toHaveURL(/\/ai\/drama\/project\/create$/)
  await expect(page.getByText('故事想法', { exact: true }).first()).toBeVisible()
  expect(errors).toEqual([])
})
