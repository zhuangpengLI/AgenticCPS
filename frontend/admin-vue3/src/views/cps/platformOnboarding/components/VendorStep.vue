<template>
  <!-- eslint-disable vue/no-mutating-props -->
  <div>
    <div
      v-if="props.focusVendorCode"
      data-testid="vendor-focus-banner"
      class="mb-12px flex flex-wrap items-center justify-between gap-8px rounded-6px border border-blue-200 bg-blue-50 px-12px py-10px text-13px text-blue-900"
    >
      <span>
        来自「平台对接中心」快捷定位：目标 API 供应商 <strong>{{ props.focusVendorCode }}</strong>
        {{ focusedVendorIndex >= 0 ? '已存在于当前平台配置中' : '尚未添加到当前平台' }}
      </span>
      <el-button
        size="small"
        type="primary"
        @click="openFocusedVendor"
      >
        {{ focusedVendorIndex >= 0 ? '编辑该供应商凭证' : '添加该供应商' }}
      </el-button>
    </div>
    <el-alert title="主供应商用于运行时请求；备用供应商仅保存为候选配置，当前不自动故障切换" type="info" show-icon class="mb-12px" />
    <el-button type="primary" @click="openEditor()">添加供应商</el-button>
    <el-table :data="draft.vendors" class="mt-12px" border>
      <el-table-column prop="vendorName" label="供应商" />
      <el-table-column prop="vendorCode" label="编码" />
      <el-table-column label="角色"><template #default="{ row }">{{ row.vendorCode === draft.primaryVendorCode ? '主供应商' : '备用供应商' }}</template></el-table-column>
      <el-table-column label="状态"><template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '已启用' : '未启用' }}</el-tag></template></el-table-column>
      <el-table-column label="凭证"><template #default="{ row }">{{ credentialsConfigured(row) ? '已配置（已脱敏）' : '未配置' }}</template></el-table-column>
      <el-table-column label="操作" min-width="260"><template #default="{ row, $index }"><el-button link @click="openEditor(row, $index)">编辑</el-button><el-button link type="danger" @click="remove($index)">移除</el-button><el-button link :loading="testingVendorCode === row.vendorCode" @click="emit('test-vendor', row)">测试</el-button><el-button v-if="row.vendorCode !== draft.primaryVendorCode" link type="primary" title="切换主供应商" @click="setPrimaryVendor(row)">设为主供应商</el-button></template></el-table-column>
    </el-table>
    <el-form-item label="主供应商" class="mt-16px" required><el-select v-model="draft.primaryVendorCode"><el-option v-for="row in draft.vendors" :key="row.vendorCode" :label="`${row.vendorName || row.vendorCode}${row.status === 1 ? '' : '（未启用）'}`" :value="row.vendorCode" /></el-select></el-form-item>
    <CheckResultPanel :result="testResult" />
    <VendorEditorDialog v-model="dialogVisible" :vendor="editingVendor" :descriptor="editingDescriptor" :descriptors="availableDescriptors" :platform-code="draft.platform.platformCode || draft.platformCode" @save="saveVendor" />
  </div>
</template>
<script lang="ts" setup>
 
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { PlatformOnboardingDraft, VendorDescriptor, VendorForm, OnboardingCheckResult } from '@/api/cps/platformOnboarding'
import CheckResultPanel from './CheckResultPanel.vue'
import VendorEditorDialog from './VendorEditorDialog.vue'

const props = defineProps<{ draft: PlatformOnboardingDraft; descriptors?: VendorDescriptor[]; testResult?: OnboardingCheckResult; testingVendorCode?: string; focusVendorCode?: string }>()
const emit = defineEmits<{ 'test-vendor': [VendorForm] }>()
const availableDescriptors = computed(() => props.descriptors?.filter((item) => !props.draft.platform.platformCode || item.platformCode === props.draft.platform.platformCode) || [])
const focusedVendorIndex = computed(() => {
  if (!props.focusVendorCode) return -1
  const code = props.focusVendorCode.toLowerCase()
  return props.draft.vendors.findIndex((vendor) => (vendor.vendorCode || '').toLowerCase() === code)
})
const openFocusedVendor = () => {
  if (!props.focusVendorCode) return
  if (focusedVendorIndex.value >= 0) {
    openEditor(props.draft.vendors[focusedVendorIndex.value], focusedVendorIndex.value)
    return
  }
  const code = props.focusVendorCode
  const desc = availableDescriptors.value.find((item) => item.vendorCode === code)
  const resolvedType: 'official' | 'aggregator' =
    desc?.vendorType === 'official' || code === 'official' ? 'official' : 'aggregator'
  openEditor({
    vendorCode: code,
    vendorName: code,
    vendorType: resolvedType,
    platformCode: props.draft.platform.platformCode || props.draft.platformCode,
    appKeyConfigured: false,
    apiKeyConfigured: false,
    appSecretConfigured: false,
    authTokenConfigured: false,
    apiBaseUrlConfigured: false,
    extraConfigConfigured: false,
    configuredFields: [],
    priority: props.draft.vendors.length + 1,
    status: 1
  }, -1)
}
const dialogVisible = ref(false)
const editingVendor = ref<VendorForm>()
const editingIndex = ref(-1)
const editingDescriptor = ref<VendorDescriptor>()
const fieldConfigured = (vendor: VendorForm, fieldName: string) => {
  if (vendor.configuredFields?.includes(fieldName)) return true
  if (fieldName === 'appKey') return Boolean(vendor.appKeyConfigured || vendor.apiKeyConfigured || vendor.appKey || vendor.apiKey)
  if (fieldName === 'appSecret') return Boolean(vendor.appSecretConfigured || vendor.appSecret)
  if (fieldName === 'authToken') return Boolean(vendor.authTokenConfigured || vendor.authToken)
  if (fieldName === 'apiBaseUrl') return Boolean(vendor.apiBaseUrlConfigured || vendor.apiBaseUrl)
  return false
}
const credentialsConfigured = (vendor: VendorForm) => {
  const descriptor = availableDescriptors.value.find((item) => item.vendorCode === vendor.vendorCode)
  if (!descriptor) {
    return Boolean(vendor.appKeyConfigured || vendor.apiKeyConfigured || vendor.appSecretConfigured || vendor.authTokenConfigured || vendor.appKey || vendor.apiKey || vendor.appSecret || vendor.authToken)
  }
  return descriptor.configSchema.fields
    .filter((field) => field.required && field.sensitive)
    .every((field) => fieldConfigured(vendor, field.name))
}
const openEditor = (vendor?: VendorForm, index = -1) => { editingVendor.value = vendor; editingIndex.value = index; editingDescriptor.value = availableDescriptors.value.find((item) => item.vendorCode === vendor?.vendorCode); dialogVisible.value = true }
const saveVendor = (vendor: VendorForm) => { if (editingIndex.value >= 0) props.draft.vendors.splice(editingIndex.value, 1, vendor); else props.draft.vendors.push(vendor); if (!props.draft.primaryVendorCode) props.draft.primaryVendorCode = vendor.vendorCode }
const remove = (index: number) => { const removed = props.draft.vendors.splice(index, 1)[0]; if (removed?.vendorCode === props.draft.primaryVendorCode) props.draft.primaryVendorCode = props.draft.vendors[0]?.vendorCode || '' }
const setPrimaryVendor = (vendor: VendorForm) => { props.draft.primaryVendorCode = vendor.vendorCode; ElMessage.success(`已切换主供应商为：${vendor.vendorName || vendor.vendorCode}`) }
const validate = async () => {
  const codes = props.draft.vendors.map((vendor) => vendor.vendorCode.trim())
  const primary = props.draft.vendors.find((vendor) => vendor.vendorCode === props.draft.primaryVendorCode)
  const unique = new Set(codes).size === codes.length
  const supported = !availableDescriptors.value.length || props.draft.vendors.every((vendor) => availableDescriptors.value.some((item) => item.vendorCode === vendor.vendorCode))
  return Boolean(props.draft.primaryVendorCode && primary?.status === 1 && props.draft.vendors.length >= 1 && unique && supported)
}
defineExpose({ validate })
</script>
