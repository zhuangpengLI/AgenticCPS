import { expect, test } from '@playwright/test'
import { readFileSync } from 'node:fs'
import { createRequire } from 'node:module'
import { resolve } from 'node:path'
import { runInNewContext } from 'node:vm'
import ts from 'typescript'
import type { OnboardingCheckResult } from '../src/api/cps/platformOnboarding'

const nodeRequire = createRequire(resolve(process.cwd(), 'package.json'))
const { parse, compileScript } = nodeRequire('vue/compiler-sfc')
const { createSSRApp, h, cloneVNode } = nodeRequire('vue')
const { renderToString } = nodeRequire('vue/server-renderer')
const filename = resolve(
  process.cwd(),
  'src/views/cps/platformOnboarding/components/CheckResultPanel.vue'
)
const { descriptor } = parse(readFileSync(filename, 'utf8'), { filename })
const compiled = compileScript(descriptor, {
  id: 'check-result-contract',
  inlineTemplate: true,
  templateOptions: { ssr: true }
})
const output = ts.transpileModule(compiled.content, {
  compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022 }
}).outputText
const componentModule = { exports: {} as { default?: unknown } }
runInNewContext(output, {
  module: componentModule,
  exports: componentModule.exports,
  require: nodeRequire
})

// Render the real SFC; only Element Plus containers are replaced with semantic HTML.
async function renderResult(result: OnboardingCheckResult) {
  const app = createSSRApp(componentModule.exports.default, { result })
  app.component('ElCard', {
    setup: (_props: unknown, { slots }: any) => () => h('section', slots.default?.())
  })
  app.component('ElAlert', {
    props: { title: String, type: String },
    setup: (props: any) => () => h('div', { role: 'alert', 'data-type': props.type }, props.title)
  })
  app.component('ElTable', {
    props: { data: Array },
    setup: (props: any, { slots }: any) => () =>
      h('table', props.data.map((row: unknown) =>
        h('tr', slots.default().map((column: any) => cloneVNode(column, { testRow: row })))
      ))
  })
  app.component('ElTableColumn', {
    props: { prop: String, testRow: Object },
    setup: (props: any, { slots }: any) => () =>
      h('td', slots.default?.({ row: props.testRow }) ?? props.testRow[props.prop])
  })
  return renderToString(app)
}

for (const code of [
  'VENDOR_CAPABILITY_NOT_READY',
  'VENDOR_CONFIG_INVALID',
  'VENDOR_CONNECTION_FAILED',
  'UNKNOWN',
  ''
]) {
  test(`does not approve ${code || 'a missing code'}, even with success=true`, async () => {
    const html = await renderResult({
      success: true,
      items: [{ code, section: '官方供应商', message: '需要修正' }]
    })
    expect(html).not.toContain('已通过，可继续发布')
    expect(html).toContain('请修正后重新检查')
    expect(html).toContain('>失败<')
  })
}

test('an overall failed result never recommends publishing, including an OK item', async () => {
  const html = await renderResult({
    success: false,
    items: [{ code: 'VENDOR_CONNECTION_OK', message: '单项已连接' }]
  })
  expect(html).toContain('检查失败')
  expect(html).toContain('>成功<')
  expect(html).not.toContain('已通过，可继续发布')
  expect(html).toContain('请修正后重新检查')
})

test('a mixed failed result distinguishes passing and failing vendor rows without recommending publishing', async () => {
  const html = await renderResult({
    success: false,
    items: [
      { code: 'VENDOR_CONNECTION_FAILED', section: '好单库-京东（主供应商，haodanku）', message: '连接失败' },
      { code: 'VENDOR_CONNECTION_OK', section: '官方API-京东（备用供应商，official）', message: '供应商连接检测通过' }
    ]
  })
  expect(html).toContain('检查失败')
  expect(html).toContain('>失败<')
  expect(html).toContain('>成功<')
  expect(html).not.toContain('已通过，可继续发布')
  expect(html).toContain('请修正后重新检查')
})

test('a successful response and explicit connection OK code recommend publishing', async () => {
  const html = await renderResult({
    success: true,
    items: [{ code: 'VENDOR_CONNECTION_OK', message: '连接正常' }]
  })
  expect(html).toContain('检查成功')
  expect(html).toContain('data-type="success"')
  expect(html).toContain('已通过，可继续发布')
  expect(html).toContain('>成功<')
  expect(html).not.toContain('请修正后重新检查')
})

test('a partial success response highlights publishability while keeping failed rows actionable', async () => {
  const html = await renderResult({
    success: true,
    items: [
      { code: 'VENDOR_CONNECTION_FAILED', section: '淘宝联盟官方（主供应商，official）', message: 'IP 白名单拦截' },
      { code: 'VENDOR_CONNECTION_OK', section: '大淘客-淘宝（备用供应商，dataoke）', message: '供应商连接检测通过' }
    ]
  })
  expect(html).toContain('部分供应商连接成功，可继续发布并启用')
  expect(html).toContain('data-type="warning"')
  expect(html).toContain('已通过，可继续发布')
  expect(html).toContain('请修正后重新检查')
  expect(html).toContain('>成功<')
  expect(html).toContain('>失败<')
})
