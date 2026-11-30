import { expect, test } from '@playwright/test'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { runInNewContext } from 'node:vm'
import ts from 'typescript'

for (const [filename, exportName, method] of [
  ['goodsTool.ts', 'CpsGoodsToolApi', 'queryRebate'],
  ['goodsSquare.ts', 'CpsGoodsSquareApi', 'generateLink'],
  ['rebateToolbox.ts', 'CpsRebateToolboxApi', 'batchTransfer']
]) {
  test(`${method} only sends operational fields without request supplied identity`, async () => {
    const calls: Array<{ data: Record<string, unknown> }> = []
    const source = readFileSync(resolve('src/api/cps', filename), 'utf8')
    const output = ts.transpileModule(source, {
      compilerOptions: { module: ts.ModuleKind.CommonJS, esModuleInterop: true }
    }).outputText
    const result = { exports: {} as Record<string, any> }
    runInNewContext(output, {
      module: result,
      exports: result.exports,
      require: () => ({ post: (request: any) => { calls.push(request); return Promise.resolve({}) } })
    })
    await result.exports[exportName][method]({
      platformCode: 'jd', goodsId: 'sku1', originalContent: 'sku1', originalContents: ['sku1'],
      memberId: 123, tenantId: 456, userId: 789, vendorCode: 'official'
    })
    expect(calls).toHaveLength(1)
    expect(calls[0].data).not.toHaveProperty('memberId')
    expect(calls[0].data).not.toHaveProperty('tenantId')
    expect(calls[0].data).not.toHaveProperty('userId')
    expect(calls[0].data.platformCode).toBe('jd')
    expect(calls[0].data.vendorCode).toBe('official')
  })
}

for (const filename of [
  'goods/rebate-query/index.vue', 'goods/square/index.vue', 'goods/detail/index.vue',
  'selection/theme/index.vue', 'toolbox/components/UniversalTransferPanel.vue'
]) {
  test(`${filename} does not require operations to choose a member for promotion`, () => {
    const source = readFileSync(resolve('src/views/cps', filename), 'utf8')
    expect(/v-model="(?:formData|linkForm)\.memberId"/.test(source)).toBe(false)
    expect(source.includes('cps_toolbox_last_member_id')).toBe(false)
  })
}

test('selection/theme/index.vue preserves theme vendorCode fallback and supports operational link generation', () => {
  const selectionSource = readFileSync(resolve('src/views/cps/selection/theme/index.vue'), 'utf8')
  expect(selectionSource).toContain('CpsGoodsSquareApi.generateLink')
  expect(selectionSource).toContain('selectedTheme.value?.vendorCode')
  expect(selectionSource).toContain('运营推广链接不绑定会员')

  const detailSource = readFileSync(resolve('src/views/cps/goods/detail/index.vue'), 'utf8')
  expect(detailSource).toContain("linkResult?.linkStatus === 'SUCCESS'")
  expect(detailSource).toContain("name: 'CpsSelectionTheme'")
})
