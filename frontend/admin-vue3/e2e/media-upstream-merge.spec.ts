import { expect, test } from '@playwright/test'

const pages = [
  ['ocr', 'ocr/index/index', 'AiOcr', 'AI 图片识别'],
  ['asr', 'asr/index/index', 'AiAsr', 'AI 语音识别'],
  ['speech', 'speech/index/index', 'AiSpeech', '我的语音'],
  ['ppt', 'ppt/index/index', 'AiPpt', '我的 PPT'],
  ['video', 'video/index/index', 'AiVideo', '公开作品'],
  ['drama', 'drama/project/index', 'AiDrama', '我的项目'],
  ['image', 'image/index/index', 'AiImage', 'AI 图片生成'],
  ['music', 'music/index/index', 'AiMusic', '音乐广场']
]

test('approved media workbenches render and short-drama creation keeps its hidden route', async ({ page }) => {
  test.setTimeout(180_000)
  const errors: string[] = []
  page.on('pageerror', (error) => errors.push(error.message))
  await page.addInitScript(() => {
    const put = (key: string, value: unknown) => localStorage.setItem(key, JSON.stringify({
      c: Date.now(), e: Date.now() + 3_600_000, v: JSON.stringify(value)
    }))
    put('ACCESS_TOKEN', 'merge-test-token')
    put('REFRESH_TOKEN', 'merge-test-refresh')
    put('tenantId', 1)
  })
  await page.route('**/admin-api/**', (route) => {
    const pathname = new URL(route.request().url()).pathname
    let data: unknown = /page/i.test(pathname) ? { list: [], total: 0 } : []
    if (pathname.endsWith('/system/auth/get-permission-info')) {
      data = {
        user: { id: 1, nickname: '合并验收', avatar: '', deptId: 1 }, roles: ['super_admin'],
        permissions: ['*:*:*', 'ai:skill:query'],
        menus: [{ id: 2758, name: 'AI', path: '/ai', visible: true, type: 1, children:
          pages.map(([path, component, componentName], index) => ({
            id: 9000 + index, name: componentName, path, component: 'ai/' + component,
            componentName, visible: true, type: 2, keepAlive: false
          }))
        }, { id: 6287, name: '联盟配置', path: '/cps-config', visible: true, type: 1, children: [{
          id: 6297, name: '平台配置中心', path: 'platform-onboarding',
          component: 'cps/platformOnboarding/index', componentName: 'CpsPlatformOnboarding',
          visible: true, type: 2, keepAlive: false
        }] }]
      }
    }
    return route.fulfill({ contentType: 'application/json', body: JSON.stringify({ code: 200, data, msg: '' }) })
  })
  for (const [path, , , text] of pages) {
    await page.goto('/ai/' + path)
    await expect(page.getByText(text, { exact: true }).first()).toBeVisible({ timeout: 30_000 })
    await expect(page).toHaveURL(new RegExp('/ai/' + path + '$'))
  }
  await page.goto('/ai/drama')
  await page.getByRole('button', { name: '新建项目' }).click()
  await expect(page).toHaveURL(/\/ai\/drama\/project\/create$/, { timeout: 60_000 })
  await expect(page.getByText('故事想法', { exact: true }).first()).toBeVisible()
  await page.goto('/cps-config/platform-onboarding')
  await expect(page.getByText('平台配置中心', { exact: true }).first()).toBeVisible()
  expect(errors).toEqual([])
})
