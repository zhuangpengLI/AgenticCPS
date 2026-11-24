import { expect, test } from '@playwright/test'
import { readFileSync } from 'node:fs'
import path from 'node:path'
import ts from 'typescript'

const root = path.resolve(__dirname, '..')

// Execute the real module/setup logic with its network and Vue host replaced.
const execute = (file: string, bindings: Record<string, unknown>, returned = '') => {
  const source = readFileSync(path.join(root, file), 'utf8')
  const script = file.endsWith('.vue')
    ? source.match(/<script[^>]*>([\s\S]*?)<\/script>/)![1]
    : source
  const parsed = ts.createSourceFile(file + '.ts', script, ts.ScriptTarget.Latest, true)
  const withoutImports = ts.factory.updateSourceFile(
    parsed,
    parsed.statements.filter((statement) => !ts.isImportDeclaration(statement))
  )
  const output = ts.transpileModule(ts.createPrinter().printFile(withoutImports), {
    compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022 }
  }).outputText
  const exports = {}
  return new Function(...Object.keys(bindings), 'exports', output + '\n' + returned)(
    ...Object.values(bindings),
    exports
  ) ?? exports
}

const skuSetup = (items: any[], rules: any[] = []) => {
  const warnings: string[] = []
  const result = execute(
    'src/views/mall/promotion/components/SpuAndSkuList.vue',
    {
      defineOptions: () => {},
      defineExpose: () => {},
      defineEmits: () => () => {},
      defineProps: () => ({ spuList: [], spuPropertyListP: items, ruleConfig: rules }),
      ref: (value?: unknown) => ({ value }),
      watch: (read: () => unknown, callback: (value: unknown) => void) => callback(read()),
      setTimeout: () => {},
      useMessage: () => ({ warning: (value: string) => warnings.push(value) }),
      get: (object: any, key: string) => key.split('.').reduce((value, part) => value?.[part], object),
      isEmpty: (value: any) => value == null || value.length === 0
    },
    'return { getSkuConfigs }'
  )
  return { ...result, warnings }
}

test('collapsed SKU rows are validated without mounted table refs', () => {
  const items = [
    { spuId: 1, propertyList: [], spuDetail: { skus: [{ productConfig: { price: 10 } }] } },
    { spuId: 2, propertyList: [], spuDetail: { skus: [{ productConfig: { price: 0 } }] } }
  ]
  const result = skuSetup(items, [
    { name: 'productConfig.price', rule: (value: number) => value > 0, message: '价格必须大于零' }
  ])
  expect(() => result.getSkuConfigs('productConfig')).toThrow('价格必须大于零')
  items[1].spuDetail.skus[0].productConfig.price = 20
  expect(result.getSkuConfigs('productConfig')).toEqual([{ price: 10 }, { price: 20 }])
})

test('empty activity products and missing property values are rejected', () => {
  expect(() => skuSetup([]).getSkuConfigs('productConfig')).toThrow('请选择商品')
  const invalid = [{ propertyList: [{ values: [] }], spuDetail: { skus: [] } }]
  expect(() => skuSetup(invalid).getSkuConfigs('productConfig')).toThrow('属性值为空')
})

test('member selection batches at 100 IDs and preserves requested order and large IDs', async () => {
  const calls: any[] = []
  const api = execute('src/api/member/user/index.ts', {
    request: {
      get: async (options: any) => {
        calls.push(options)
        return options.params.ids.split(',').reverse().map((id: string) => ({ id, nickname: id }))
      }
    }
  })
  const ids = [...Array.from({ length: 104 }, (_, index) => String(index + 1)), '9223372036854775806']
  const rows = await api.getUserSelectList(ids)
  expect(calls).toHaveLength(2)
  expect(calls.every((call) => call.url === '/member/user/list-by-ids')).toBe(true)
  expect(calls[0].params.ids.split(',')).toHaveLength(100)
  expect(rows.map((row: any) => row.id)).toEqual(ids)
  expect(await api.getUserSelectList([])).toEqual([])
  expect(calls).toHaveLength(2)
})

const vueHost = {
  defineOptions: () => {},
  defineExpose: () => {},
  defineEmits: () => () => {},
  ref: (value?: unknown) => ({ value }),
  reactive: (value: unknown) => value,
  nextTick: async () => {},
  onMounted: () => {},
  required: { required: true },
  cloneDeep: (value: unknown) => structuredClone(value),
  debounce: (callback: unknown) => callback,
  useI18n: () => ({ t: (value: string) => value }),
  useMessage: () => ({ warning: () => {}, success: () => {} })
}

test('editing a member retains tags/group and never resubmits a returned password', async () => {
  const updates: any[] = []
  const form = execute(
    'src/views/member/user/UserForm.vue',
    {
      ...vueHost,
      UserApi: {
        getUser: async () => ({ id: 7, tagIds: [3, 5], groupId: 9, password: 'not-for-editing' }),
        updateUser: async (data: any) => updates.push(data)
      },
      AreaApi: { getAreaTree: async () => [] }
    },
    'return { open, formRef, formData, submitForm }'
  )
  form.formRef.value = { resetFields: () => {}, validate: async () => true }
  await form.open('update', 7)
  expect(form.formData.value).toMatchObject({ tagIds: [3, 5], groupId: 9 })
  expect(form.formData.value.password).toBeUndefined()
  await form.submitForm()
  expect(updates).toHaveLength(1)
  expect(updates[0]).toMatchObject({ id: 7, tagIds: [3, 5], groupId: 9 })
})

for (const [directory, file] of [
  ['bargain/activity', 'BargainActivityForm'],
  ['combination/activity', 'CombinationActivityForm'],
  ['point/activity', 'PointActivityForm'],
  ['seckill/activity', 'SeckillActivityForm'],
  ['discountActivity', 'DiscountActivityForm']
]) {
  test(`${file} isolates reset state and stops submission when closed during validation`, async () => {
    const form = execute(
      `src/views/mall/promotion/${directory}/${file}.vue`,
      vueHost,
      'return { submitForm, formRef, formLoading, dialogVisible, formData, resetForm }'
    )
    let finishValidation: (valid: boolean) => void = () => {}
    let validationCount = 0
    form.formRef.value = {
      resetFields: () => {},
      validate: () => {
        validationCount++
        return new Promise<boolean>((resolve) => { finishValidation = resolve })
      }
    }
    form.formData.value.id = 99
    await form.resetForm()
    expect(form.formData.value.id).toBeUndefined()
    form.dialogVisible.value = true
    const submitting = form.submitForm()
    expect(form.formLoading.value).toBe(true)
    await form.submitForm()
    expect(validationCount).toBe(1)
    form.dialogVisible.value = false
    finishValidation(true)
    await submitting
    expect(form.formLoading.value).toBe(false)
  })
}
