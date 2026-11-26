import { expect, test } from '@playwright/test'
import { readFileSync } from 'node:fs'
import { createRequire } from 'node:module'
import { resolve } from 'node:path'
import { runInNewContext } from 'node:vm'
import ts from 'typescript'

const nodeRequire = createRequire(resolve('package.json'))
const vue = nodeRequire('vue')
const { parse, compileScript } = nodeRequire('vue/compiler-sfc')
const { renderToString } = nodeRequire('vue/server-renderer')
const source = readFileSync(resolve('src/views/cps/order/sync-monitor/index.vue'), 'utf8')

async function renderMonitor() {
  const metrics = {
    runningBatches: 2, pendingWindows: 3, retryWindows: 4, deadWindows: 5, successRate: 0.75,
    maxDelayMinutes: 120,
    streams: ['jd', 'vip', 'douyin', 'meituan'].map((platformCode, index) => ({
      platformCode, vendorCode: platformCode === 'douyin' ? 'csj' : 'official', enabled: 1,
      lastSuccessTime: '2026-11-26 10:00:00', dataWatermark: '2026-11-26 09:55:00',
      pendingWindows: 7, retryWindows: 8, deadWindows: 9, fetchedCount: 101, newCount: 11,
      updateCount: 12, skipCount: 78, attributionRate: 0.5, pendingAttributionCount: 13,
      conflictCount: 14, refundedCount: 15, refundReviewCount: 16,
      failureReason: `${platformCode} 授权待核验`, alerts: index === 1 ? ['REFUND_QUARANTINE', 'DATA_LAG'] : []
    }))
  }
  const { descriptor } = parse(source)
  const compiled = compileScript(descriptor, { id: 'sync-monitor-contract', inlineTemplate: true, templateOptions: { ssr: true } })
  const result = { exports: {} as { default?: unknown } }
  const output = ts.transpileModule(compiled.content, {
    compilerOptions: { module: ts.ModuleKind.CommonJS, esModuleInterop: true, target: ts.ScriptTarget.ES2022 }
  }).outputText
  runInNewContext(output, {
    module: result, exports: result.exports,
    require: (id: string) => id === 'vue-router' ? { useRouter: () => ({ push: () => {} }) }
      : id.startsWith('@/') ? {} : nodeRequire(id),
    ref: (value: any) => vue.ref(value && typeof value === 'object' && 'runningBatches' in value ? metrics : value),
    reactive: vue.reactive, computed: vue.computed, onMounted: () => {},
    useMessage: () => ({ success: () => {}, warning: () => {} })
  })
  const app = vue.createSSRApp(result.exports.default)
  app.directive('loading', { getSSRProps: () => ({}) })
  for (const name of ['ContentWrap', 'ElButton', 'ElTag']) {
    app.component(name, { setup: (_p: any, { slots }: any) => () => vue.h('section', slots.default?.()) })
  }
  for (const name of ['Icon', 'ElDialog', 'ElForm', 'ElFormItem', 'ElSelect', 'ElOption',
    'ElDatePicker', 'ElEmpty', 'ElPopover', 'ElPagination']) {
    app.component(name, { setup: () => () => null })
  }
  app.component('ElAlert', {
    props: { title: String }, setup: (props: any) => () => vue.h('aside', { role: 'alert' }, props.title)
  })
  app.component('ElTable', {
    props: { data: Array }, setup: (props: any, { slots }: any) => () => vue.h('table', props.data.map((row: any) =>
      vue.h('tr', slots.default().map((column: any) => vue.cloneVNode(column, { testRow: row })))) )
  })
  app.component('ElTableColumn', {
    props: { prop: String, testRow: Object, label: String }, setup: (props: any, { slots }: any) => () =>
      vue.h('td', { 'data-label': props.label }, slots.default?.({ row: props.testRow }) ?? props.testRow?.[props.prop])
  })
  return renderToString(app)
}

test('renders four platform streams, business alerts, attribution and refund counts', async () => {
  const html = await renderMonitor()
  for (const label of ['京东', '唯品会', '抖音', '美团']) expect(html).toContain(label)
  expect(html).toContain('退款待核验')
  expect(html).toContain('数据延迟')
  expect(html).toContain('75.0%')
  expect(html).toContain('120分钟')
  expect(html).toContain('101 / 11 / 12 / 78')
  expect(html).toContain('50.0% / 13 / 14')
  expect(html).toContain('15 / 16')
  expect(html).toContain('jd 授权待核验')
})

test('monitor reads metrics and batch pages through independent GET endpoints', async () => {
  const calls: any[] = []
  const result = { exports: {} as Record<string, any> }
  const output = ts.transpileModule(readFileSync(resolve('src/api/cps/order.ts'), 'utf8'), {
    compilerOptions: { module: ts.ModuleKind.CommonJS, esModuleInterop: true }
  }).outputText
  runInNewContext(output, {
    module: result, exports: result.exports,
    require: () => ({ get: (request: any) => { calls.push(request); return Promise.resolve({}) } })
  })
  await result.exports.getOrderSyncMetrics()
  await result.exports.getOrderSyncBatchPage({ pageNo: 1, pageSize: 10 })
  expect(calls.map((request) => request.url)).toEqual(['/cps/order/sync/metrics', '/cps/order/sync/batches'])
})
