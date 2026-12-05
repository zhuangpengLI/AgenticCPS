<template>
  <el-dialog v-model="visible" :title="editing ? '编辑供应商' : '添加供应商'" width="640px" destroy-on-close>
    <el-form :model="form" label-width="130px">
      <el-form-item label="供应商编码" required>
        <el-select v-if="descriptors?.length" v-model="form.vendorCode" filterable @change="applyDescriptor" :disabled="editing">
          <el-option v-for="item in vendorOptions" :key="item.value" :label="`${item.label}（${item.value}）`" :value="item.value" />
        </el-select>
        <el-input v-else v-model="form.vendorCode" />
      </el-form-item>
      <el-form-item label="供应商名称" required>
        <el-select v-if="descriptors?.length" v-model="form.vendorName" filterable @change="applyVendorName" :disabled="editing">
          <el-option v-for="item in vendorNameOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-input v-else v-model="form.vendorName" />
      </el-form-item>
      <el-form-item label="供应商类型">
        <el-select v-model="form.vendorType">
          <el-option v-for="item in VENDOR_TYPE_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item v-for="field in fields" :key="field.name" :label="fieldLabel(field.name)" :required="field.required">
        <el-input v-if="field.sensitive" v-model="secretValues[field.name]" type="password" show-password :placeholder="configured(field.name) ? '已配置（留空则保持不变）' : '请输入凭证'" autocomplete="new-password" />
        <el-input v-else v-model="form[field.name]" :placeholder="fieldPlaceholder(field.name)" />
      </el-form-item>
      <el-form-item label="优先级"><el-input-number v-model="form.priority" :min="0" /></el-form-item>
      <el-form-item label="启用"><el-switch v-model="enabled" /></el-form-item>
    </el-form>
    <template #footer><el-button @click="visible = false">取消</el-button><el-button type="primary" @click="submit">确定</el-button></template>
  </el-dialog>
</template>
<script lang="ts" setup>
import { computed, reactive, ref, watch } from 'vue'
import type { VendorConfigField, VendorDescriptor, VendorForm } from '@/api/cps/platformOnboarding'
import { getPlatformLabel, VENDOR_CODE_OPTIONS, VENDOR_TYPE_OPTIONS } from '@/api/cps/apiVendor'

const props = defineProps<{ modelValue: boolean; vendor?: VendorForm; descriptor?: VendorDescriptor; descriptors?: VendorDescriptor[]; platformCode: string }>()
const emit = defineEmits<{ 'update:modelValue': [boolean]; save: [VendorForm] }>()
const visible = computed({ get: () => props.modelValue, set: (value) => emit('update:modelValue', value) })
const editing = computed(() => Boolean(props.vendor))
const activeDescriptor = computed(() => props.descriptors?.find((item) => item.vendorCode === form.vendorCode)
  || (props.descriptor?.vendorCode === form.vendorCode ? props.descriptor : undefined))
const fields = computed<VendorConfigField[]>(() => activeDescriptor.value?.configSchema?.fields || [])
const FIELD_LABELS: Record<string, string> = {
  appKey: '应用标识',
  appSecret: '应用密钥',
  apiKey: '应用标识',
  apiBaseUrl: '接口基础地址',
  authToken: '授权令牌',
  defaultAdzoneId: '备用推广位',
  timeoutMs: '请求超时（毫秒）',
  rateLimitPerMinute: '每分钟请求上限',
  retryMaxAttempts: '最大重试次数',
  promotionMode: '推广模式',
  includeBonusOrders: '包含奖励订单',
  unionId: '联盟ID',
  platform: '业务平台',
  bizLine: '业务线',
  businessLine: '业务线',
  cityId: '城市ID',
  linkType: '链接类型',
  tradeType: '交易类型',
  cookie: 'Cookie凭证',
  jdBonusOptType: '奖励订单时间类型',
  customToken: '自定义Token',
  zjkApiBaseUrl: '折京客接口地址',
  jdAppKey: '京东应用Key',
  jdAppSecret: '京东应用密钥',
  jdOrderKey: '京东订单授权Key',
  pddAppKey: '拼多多应用Key',
  pddAppSecret: '拼多多应用密钥',
  chainType: '转链类型',
  enableXianbao: '启用实时线报同步',
  xianbaoGroupIds: '线报群号列表'
}
const FIELD_PLACEHOLDERS: Record<string, string> = {
  promotionMode: '例如：common(普通) / social(社交) / tool(工具商)',
  includeBonusOrders: '是否包含奖励订单，例如：true 或 false',
  unionId: '请输入联盟ID',
  apiBaseUrl: '请输入接口基础地址',
  defaultAdzoneId: '请输入备用推广位ID',
  timeoutMs: '请求超时时间，单位毫秒',
  zjkApiBaseUrl: '默认 http://api.zhetaoke.com:20000',
  chainType: '1-长链 / 2-短链 / 3-长短链（默认3）',
  enableXianbao: 'true 或 false（默认 false）',
  xianbaoGroupIds: '多个群号用英文逗号分隔'
}
const fieldPlaceholder = (name: string) => FIELD_PLACEHOLDERS[name] || `请输入${fieldLabel(name)}`
const fieldLabel = (name: string) => FIELD_LABELS[name] || name
const emptyForm = () => ({ vendorCode: '', vendorName: '', vendorType: 'aggregator', platformCode: props.platformCode, priority: 0, status: 1 })
const form = reactive<any>(emptyForm())
const secretValues = reactive<Record<string, string>>({})
const enabled = computed({ get: () => form.status === 1, set: (v: boolean) => (form.status = v ? 1 : 0) })
const vendorOptions = computed(() => (props.descriptors || []).map((descriptor) => {
  const label = VENDOR_CODE_OPTIONS.find((item) => item.value === descriptor.vendorCode)?.label || descriptor.vendorCode
  const platformName = getPlatformLabel(descriptor.platformCode || props.platformCode).replace(/联盟$/, '')
  return { descriptor, value: descriptor.vendorCode, label, name: `${label}-${platformName}` }
}))
const vendorNameOptions = computed(() => {
  const options = vendorOptions.value.map((item) => ({
    label: item.name,
    value: item.name,
    vendorCode: item.value
  }))
  if (form.vendorName && !options.some((item) => item.value === form.vendorName)) {
    options.unshift({ label: form.vendorName, value: form.vendorName, vendorCode: form.vendorCode })
  }
  return options
})
const applyDescriptor = (vendorCode: string) => {
  const option = vendorOptions.value.find((item) => item.value === vendorCode)
  if (option) {
    form.vendorType = option.descriptor.vendorType
    form.platformCode = option.descriptor.platformCode || props.platformCode
    form.vendorName = option.name
  }
}
const applyVendorName = (vendorName: string) => {
  const option = vendorOptions.value.find((item) => item.name === vendorName)
  if (option) {
    form.vendorCode = option.value
    applyDescriptor(option.value)
  }
}
const configured = (name: string) => Boolean(props.vendor?.configuredFields?.includes(name) || (props.vendor as any)?.[`${name}Configured`])
watch(() => props.vendor, (value) => {
  Object.assign(form, emptyForm(), value || {})
  if (value?.extraConfig) {
    try {
      const extra = typeof value.extraConfig === 'string' ? JSON.parse(value.extraConfig) : value.extraConfig
      if (extra && typeof extra === 'object') {
        Object.entries(extra).forEach(([k, v]) => {
          if (form[k] === undefined || form[k] === '') {
            form[k] = v
          }
        })
      }
    } catch {}
  }
  Object.keys(secretValues).forEach((key) => delete secretValues[key])
}, { immediate: true })
const submit = () => {
  const next = { ...form }
  fields.value.filter((field) => field.sensitive).forEach((field) => {
    if (secretValues[field.name]) next[field.name] = secretValues[field.name]
  })
  const builtIn = new Set(['vendorCode', 'vendorName', 'vendorType', 'platformCode', 'appKey', 'appSecret', 'authToken', 'apiKey', 'apiBaseUrl', 'defaultAdzoneId', 'priority', 'status', 'remark', 'extraConfig'])
  const schemaExtras = fields.value
    .filter((field) => !builtIn.has(field.name) && !field.sensitive && form[field.name] !== undefined && form[field.name] !== '')
    .reduce<Record<string, unknown>>((result, field) => ({ ...result, [field.name]: form[field.name] }), {})
  if (Object.keys(schemaExtras).length) {
    let existing: Record<string, unknown> = {}
    try { existing = form.extraConfig ? JSON.parse(form.extraConfig) : {} } catch { existing = {} }
    next.extraConfig = JSON.stringify({ ...existing, ...schemaExtras })
  }
  emit('save', next as VendorForm)
  visible.value = false
}
</script>
