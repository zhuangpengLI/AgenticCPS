import { expect, test } from '@playwright/test'
import { readFileSync } from 'node:fs'
import { createRequire } from 'node:module'
import { dirname, resolve } from 'node:path'
import { runInNewContext } from 'node:vm'
import ts from 'typescript'

// Execute pure TypeScript helpers without loading the browser application or its stores.
const frontend = process.cwd()
const nodeRequire = createRequire(resolve(frontend, 'package.json'))
const loadModule = (
  relativePath: string,
  mocks: Record<string, unknown> = {},
  globals: Record<string, unknown> = {}
): any => {
  const filename = resolve(frontend, relativePath)
  const source = readFileSync(filename, 'utf8').replace(
    'import.meta.env.VITE_APP_TENANT_ENABLE',
    "'true'"
  )
  const output = ts.transpileModule(source, {
    compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022 }
  }).outputText
  const module = { exports: {} }
  const require = (id: string) => {
    if (id in mocks) {
      const mock = mocks[id]
      return mock && typeof mock === 'object' && 'default' in mock
        ? { __esModule: true, ...mock }
        : mock
    }
    if (id.startsWith('.')) return loadModule(resolve(dirname(filename), `${id}.ts`), mocks)
    return nodeRequire(id)
  }
  runInNewContext(output, { module, exports: module.exports, require, AbortController, Promise, ...globals })
  return module.exports
}

test('route IDs retain decimal precision and reject invalid values', () => {
  const { parseId, compareId, isPositiveId } = loadModule('src/utils/id.ts')
  expect(parseId('9223372036854775807')).toBe('9223372036854775807')
  expect(parseId(['42', '43'])).toBe(42)
  expect(parseId('01')).toBeUndefined()
  expect(parseId(Number.MAX_SAFE_INTEGER + 1)).toBeUndefined()
  expect(isPositiveId('0')).toBe(false)
  expect(isPositiveId('9223372036854775807')).toBe(true)
  expect(compareId('9223372036854775806', '9223372036854775807')).toBeLessThan(0)
})

test('money controls use numeric yuan while submitted amounts remain cents', () => {
  const { fenToYuan, fenToYuanNumber, yuanToFen } = loadModule('src/utils/index.ts')
  expect(fenToYuan(199)).toBe('1.99')
  expect(fenToYuanNumber(199)).toBe(1.99)
  expect(fenToYuanNumber('0')).toBe(0)
  expect(yuanToFen('1.99')).toBe(199)
  expect(yuanToFen('-1.01')).toBe(-101)
})

test('canceling a key aborts concurrent requests and leaves other keys running', async () => {
  const { runCancellableRequest, cancelRequest, cancelAllRequest } = loadModule(
    'src/config/axios/requestCancellation.ts'
  )
  const signals: AbortSignal[] = []
  const pending = (key: string) => runCancellableRequest(key, (signal: AbortSignal) => {
    signals.push(signal)
    return new Promise(() => {})
  })
  const first = pending('orders')
  const second = pending('orders')
  const other = pending('balance')
  const results = Promise.allSettled([first, second, other])
  cancelRequest('orders')
  expect(signals.map((signal) => signal.aborted)).toEqual([true, true, false])
  cancelAllRequest()
  for (const result of await results) {
    expect(result.status).toBe('rejected')
    if (result.status === 'rejected') expect(nodeRequire('axios').isCancel(result.reason)).toBe(true)
  }
})

test('user selection resolves IDs through existing simple-list instead of an absent list API', async () => {
  const calls: string[] = []
  const users = [{ id: 1, nickname: 'one' }, { id: 2, nickname: 'two' }]
  const api = loadModule('src/api/system/user/index.ts', {
    '@/config/axios': { default: { get: async ({ url }: { url: string }) => {
      calls.push(url)
      return users
    } } }
  })
  expect(await api.getUserList([2])).toEqual([users[1]])
  expect(calls).toEqual(['/system/user/simple-list'])
  expect(await api.getUserList([])).toEqual([])
  expect(calls).toHaveLength(1)
})

test('request errors honor silent mode and authentication headers honor opt-outs', async () => {
  const axios = nodeRequire('axios')
  let beforeRequest: (config: any) => any = () => {}
  let onResponse: (response: any) => any = () => {}
  let onError: (error: any) => any = () => {}
  const messages: unknown[] = []
  const api = loadModule('src/config/axios/service.ts', {
    axios: { ...axios, default: { ...axios, create: () => ({
      interceptors: {
        request: { use: (handler: typeof beforeRequest) => { beforeRequest = handler } },
        response: { use: (handler: typeof onResponse, errorHandler: typeof onError) => {
          onResponse = handler
          onError = errorHandler
        } }
      }
    }) } },
    'element-plus': {
      ElMessage: { error: (message: unknown) => messages.push(message) },
      ElNotification: { error: (message: unknown) => messages.push(message) }
    },
    '@/config/axios/config': { config: { result_code: 200, base_url: '/admin-api', request_timeout: 1000 } },
    '@/utils/auth': {
      getAccessToken: () => 'session-token',
      getTenantId: () => 1,
      getVisitTenantId: () => 2
    },
    '@/router': { resetRouter: () => {} },
    '@/hooks/web/useCache': { deleteUserCache: () => {} },
    '@/utils/encrypt': { ApiEncrypt: { getEncryptHeader: () => 'encrypt' } }
  }, { useI18n: () => ({ t: (key: string) => key }) })
  expect(api.service).toBeDefined()
  // The real backend CommonResult uses 0; legacy integrations still return 200.
  for (const code of [0, 200, undefined]) {
    const response = { code, data: { total: 276, cards: [{ id: 101 }] }, msg: '' }
    expect(await onResponse({ data: response, headers: {}, config: {} })).toEqual(response)
  }
  expect(messages).toHaveLength(0)
  const authenticated = beforeRequest({ url: '/cps/order/page', method: 'get', headers: new axios.AxiosHeaders() })
  expect(authenticated.headers.Authorization).toBe('Bearer session-token')
  expect(authenticated.headers['tenant-id']).toBe(1)
  expect(authenticated.headers['visit-tenant-id']).toBe(2)
  const anonymous = beforeRequest({ url: '/system/auth/login', headers: new axios.AxiosHeaders() })
  expect(anonymous.headers.Authorization).toBeUndefined()
  const optedOut = beforeRequest({ url: '/cps/order/page', headers: new axios.AxiosHeaders({ isToken: false, isVisitTenant: false }) })
  expect(optedOut.headers.Authorization).toBeUndefined()
  expect(optedOut.headers['visit-tenant-id']).toBeUndefined()
  const failure = (showErrorMessage: boolean) => onResponse({
    data: { code: 500, msg: 'connection failed' }, headers: {}, config: { showErrorMessage }
  })
  expect((await failure(false).catch((error: Error) => error)).message).toBe('connection failed')
  expect(messages).toHaveLength(0)
  expect((await failure(true).catch((error: Error) => error)).message).toBe('connection failed')
  expect(messages).toEqual(['connection failed'])
  expect(await onError(new axios.CanceledError()).catch((error: Error) => error)).toBeInstanceOf(axios.CanceledError)
  expect(messages).toHaveLength(1)
})
