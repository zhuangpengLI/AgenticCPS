import { expect, test } from '@playwright/test'
import { createMemoryHistory, createRouter } from 'vue-router'
import { readFileSync } from 'node:fs'
import path from 'node:path'
import ts from 'typescript'
import { aiMediaRoutes } from '../src/router/modules/aiMedia'

const routes = () => {
  const source = readFileSync(path.resolve(__dirname, '../src/router/modules/remaining.ts'), 'utf8')
  const parsed = ts.createSourceFile('remaining.ts', source, ts.ScriptTarget.Latest, true)
  const tree = ts.factory.updateSourceFile(parsed, parsed.statements.filter((s) => !ts.isImportDeclaration(s)))
  const js = ts.transpileModule(ts.createPrinter().printFile(tree), {
    compilerOptions: { module: ts.ModuleKind.CommonJS }
  }).outputText
  const exports = {} as { default: any[] }
  new Function('exports', 'Layout', 'useI18n', 'aiMediaRoutes', js)(
    exports, {}, () => ({ t: (key: string) => key }), aiMediaRoutes
  )
  return exports.default
}

test('Vue Router accepts all existing CPS routes and new short-drama editors', () => {
  const router = createRouter({ history: createMemoryHistory(), routes: routes() })
  expect(router.resolve({ name: 'AiDramaProjectCreate' }).path).toBe('/ai/drama/project/create')
  expect(router.resolve({ name: 'AiDramaProject', params: { id: '9223372036854775807' } }).path)
    .toBe('/ai/drama/project/9223372036854775807')
  expect(router.resolve('/cps/goods/detail').matched).not.toHaveLength(0)
  expect(router.hasRoute('AiMcpCenter')).toBe(true)
  expect(router.hasRoute('AiSkillCenter')).toBe(true)
  expect(router.resolve({ name: 'AiSkillCenter' }).path).toBe('/ai/skill')
  expect(router.resolve({ name: 'AiSkillLegacy' }).path).toBe('/ai/skill-legacy')
  // Database navigation uses the name Ai; it must not remove hidden CPS/AI routes.
  router.addRoute({ path: '/ai', name: 'Ai', component: {}, children: [
    { path: 'drama', name: 'AiDrama', component: {} }
  ] })
  expect(router.hasRoute('AiDramaProjectCreate')).toBe(true)
  expect(router.hasRoute('AiMcpCenter')).toBe(true)
})
