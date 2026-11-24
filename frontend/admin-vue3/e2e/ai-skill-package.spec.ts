import { expect, test, type Page } from '@playwright/test'

test.setTimeout(120_000)

async function bootstrap(page: Page) {
  await page.addInitScript(() => {
    for (const [key, value] of Object.entries({
      ACCESS_TOKEN: 'skill-package-e2e',
      REFRESH_TOKEN: 'refresh',
      tenantId: 1
    })) {
      localStorage.setItem(
        key,
        JSON.stringify({ c: Date.now(), e: Date.now() + 3600000, v: JSON.stringify(value) })
      )
    }
  })
  await page.route('**/admin-api/**', async (route) => {
    const path = new URL(route.request().url()).pathname
    const data = path.endsWith('/get-permission-info')
      ? {
          user: { id: 1, nickname: '测试运营', avatar: '', deptId: 1 },
          roles: ['admin'],
          permissions: ['*:*:*'],
          menus: [
            {
              id: 9900,
              name: 'AI 测试',
              type: 1,
              path: '/skill-test',
              visible: true,
              children: [
                {
                  id: 9901,
                  name: '角色',
                  type: 2,
                  path: 'roles',
                  component: 'ai/model/chatRole/index',
                  componentName: 'AiChatRole',
                  visible: true
                },
                {
                  id: 9902,
                  name: 'Skills 管理',
                  type: 2,
                  path: 'skills',
                  component: 'ai/skill/index',
                  componentName: 'AiSkillFromCachedMenu',
                  visible: true
                }
              ]
            }
          ]
        }
      : path.endsWith('/page')
        ? { list: [], total: 0 }
        : []
    await route.fulfill({ json: { code: 200, data, msg: '' } })
  })
}

for (const entry of ['/ai/skill', '/skill-test/skills', '/ai/skill-package']) {
  test(`${entry} 使用新版 Skills 管理并编辑 SKILL.md，固定节点不能重命名或删除`, async ({
    page
  }) => {
    await bootstrap(page)
    let saved: unknown
    const skill = {
      id: 12,
      name: 'order-analysis',
      description: '分析订单',
      version: '1.0.0',
      status: 0,
      fileCount: 1
    }
    const file = {
      id: 31,
      skillId: 12,
      parentId: 0,
      name: 'SKILL.md',
      type: 2,
      fileType: 'md',
      locked: true,
      sort: 0,
      content: '# 分析订单'
    }
    await page.route('**/admin-api/ai/skill-package/**', async (route) => {
      const data = new URL(route.request().url()).pathname.endsWith('/page')
        ? { list: [skill], total: 1 }
        : skill
      await route.fulfill({ json: { code: 200, data, msg: '' } })
    })
    await page.route('**/admin-api/ai/skill-package-file/**', async (route) => {
      const path = new URL(route.request().url()).pathname
      if (path.endsWith('/update-content')) saved = route.request().postDataJSON()
      const data = path.endsWith('/list') ? [file] : path.endsWith('/get') ? file : true
      await route.fulfill({ json: { code: 200, data, msg: '' } })
    })
    await page.goto(entry, { waitUntil: 'domcontentloaded' })
    await expect(page.getByRole('columnheader', { name: '文件数', exact: true })).toBeVisible()
    await expect(page.getByRole('button', { name: '版本与发布', exact: true })).toHaveCount(0)
    await expect(page.getByRole('cell', { name: 'order-analysis', exact: true })).toBeVisible()
    await page.getByRole('button', { name: '文件管理', exact: true }).click()
    await expect(page).toHaveURL(/\/ai\/skill-package\/file\/12$/, { timeout: 60_000 })
    await page.getByRole('treeitem').filter({ hasText: 'SKILL.md' }).click()
    await expect(page.getByRole('textbox')).toHaveValue('# 分析订单')
    await expect(page.getByTestId('skill-package-rename')).toBeDisabled()
    await expect(page.getByTestId('skill-package-delete')).toBeDisabled()
    await page.getByRole('textbox').fill('# 订单分析流程')
    await page.getByRole('button', { name: '保存内容', exact: true }).click()
    await expect.poll(() => saved).toEqual({ id: 31, content: '# 订单分析流程' })
    await page.locator('.el-page-header__back').click()
    await expect(page).toHaveURL(/\/ai\/skill$/)
  })
}

test('角色单独绑定文件型 Skills，保留原业务 Skills 和不可用的历史绑定', async ({ page }) => {
  await bootstrap(page)
  let saved: any
  const role = {
    id: 21,
    name: '订单助手',
    avatar: 'https://example.com/avatar.png',
    category: '运营助手',
    sort: 1,
    description: '订单分析助手',
    systemMessage: '分析订单',
    publicStatus: true,
    memberEnabled: false,
    status: 0,
    skillIds: [7],
    packageSkillIds: [99],
    knowledgeIds: [],
    toolIds: [],
    mcpClientNames: [],
    riskLevel: 'READ_ONLY',
    allowMutation: false
  }
  await page.route('**/admin-api/ai/**', async (route) => {
    const path = new URL(route.request().url()).pathname
    let data: unknown = []
    if (path.endsWith('/chat-role/page')) data = { list: [role], total: 1 }
    if (path.endsWith('/chat-role/get')) data = role
    if (path.endsWith('/skill/page'))
      data = { list: [{ id: 7, name: '业务选品', currentVersion: 1 }], total: 1 }
    if (path.endsWith('/skill-package/simple-list'))
      data = [
        { id: 12, name: 'order-analysis', description: '订单分析', version: '1.0.0', status: 0 }
      ]
    if (path.endsWith('/mcp/policy/page')) data = { list: [], total: 0 }
    if (path.endsWith('/chat-role/update')) {
      saved = route.request().postDataJSON()
      data = true
    }
    await route.fulfill({ json: { code: 200, data, msg: '' } })
  })
  await page.goto('/skill-test/roles', { waitUntil: 'domcontentloaded' })
  await page.getByRole('button', { name: '编辑', exact: true }).click()
  const dialog = page.getByRole('dialog')
  await dialog.getByRole('tab', { name: /能力/ }).click()
  await dialog.getByTestId('role-package-skills').locator('.el-select__wrapper').click()
  await page.getByRole('option', { name: /order-analysis/ }).click()
  await page.keyboard.press('Escape')
  await dialog.getByRole('button', { name: '确 定', exact: true }).click()
  await expect.poll(() => saved).toMatchObject({ skillIds: [7], packageSkillIds: [99, 12] })
})
