<template>
  <div class="p-20px">
    <div class="flex items-center justify-between mb-16px"><h2 class="text-18px">平台接入工作台</h2><el-button @click="close">关闭</el-button></div>
    <el-steps :active="currentStep" finish-status="success" class="mb-20px"><el-step v-for="(item, index) in steps" :key="item.title" :title="item.title" @click="goToStep(index)" /></el-steps>
    <WorkspaceSummary :runtime-payload="runtimePayload" :draft-payload="draftPayload" />
    <el-card class="mt-12px" shadow="never">
      <PlatformStep v-if="currentStep === 0" ref="platformRef" :draft="draft" :mode="draft.mode" />
      <VendorStep v-else-if="currentStep === 1" ref="vendorRef" :draft="draft" :descriptors="descriptors" :test-result="vendorTestResult" :testing-vendor-code="testingVendorCode" :focus-vendor-code="props.focusVendorCode" @test-vendor="runVendorTest" />
      <AdzoneStep v-else-if="currentStep === 2" ref="adzoneRef" :draft="draft" />
      <RebateStep v-else-if="currentStep === 3" ref="rebateRef" :draft="draft" />
      <ReviewStep v-else ref="reviewRef" :draft="draft" />
    </el-card>
    <CheckResultPanel :result="draft.checkResult" />
    <div class="flex justify-between mt-16px">
      <el-button :disabled="currentStep === 0" @click="currentStep--">上一步</el-button>
      <div class="flex gap-8px"><el-button @click="saveDraft" :loading="saving">保存草稿</el-button><el-button v-if="currentStep === 4" type="warning" :loading="testing" @click="runTest">连接测试</el-button><el-button v-if="currentStep < 4" type="primary" @click="next">下一步</el-button><template v-else><el-button type="primary" :loading="publishing" :disabled="!canPublish" @click="publish(false)">发布但保持禁用</el-button><el-button type="success" :loading="publishing" :disabled="!canPublish" @click="publish(true)">发布并启用</el-button></template></div>
    </div>
  </div>
</template>
<script lang="ts" setup>
import { computed, onMounted, ref, shallowRef } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { onBeforeRouteLeave } from 'vue-router'
import type { OnboardingCheckResult, PlatformOnboardingDraft, PlatformOnboardingPayload, VendorDescriptor, VendorForm } from '@/api/cps/platformOnboarding'
import { PlatformOnboardingApi } from '@/api/cps/platformOnboarding'
import { createEmptyDraft, isDirty, maskConfiguredSecrets, normalizeDraftForSave } from './model'
import PlatformStep from './components/PlatformStep.vue'
import VendorStep from './components/VendorStep.vue'
import AdzoneStep from './components/AdzoneStep.vue'
import RebateStep from './components/RebateStep.vue'
import ReviewStep from './components/ReviewStep.vue'
import CheckResultPanel from './components/CheckResultPanel.vue'
import WorkspaceSummary from './components/WorkspaceSummary.vue'

const props = withDefaults(defineProps<{ platformCode?: string; mode?: 'create' | 'edit'; initialStep?: string; focusVendorCode?: string }>(), { mode: 'create' })
const emit = defineEmits<{ close: []; published: [PlatformOnboardingDraft] }>()
const steps = [{ title: '平台信息' }, { title: 'API供应商' }, { title: '推广位' }, { title: '返利配置' }, { title: '检测与启用' }]
const resolveInitialStep = (step?: string) => {
  const key = (step || '').toLowerCase()
  if (key === 'vendor' || key === '1') return 1
  if (key === 'adzone' || key === '2') return 2
  if (key === 'rebate' || key === '3') return 3
  if (key === 'review' || key === '4') return 4
  return 0
}
const currentStep = ref(resolveInitialStep(props.initialStep))
const originalDraft = shallowRef<PlatformOnboardingDraft>()
const draft = ref<PlatformOnboardingDraft>(createEmptyDraft(props.platformCode || ''))
const runtimePayload = shallowRef<PlatformOnboardingPayload>()
const draftPayload = shallowRef<PlatformOnboardingPayload>()
const descriptors = ref<VendorDescriptor[]>([])
const vendorTestResult = ref<OnboardingCheckResult>()
const testingVendorCode = ref<string>()
const saving = ref(false); const testing = ref(false); const publishing = ref(false)
const platformRef = ref(); const vendorRef = ref(); const adzoneRef = ref(); const rebateRef = ref(); const reviewRef = ref()
const dirty = computed(() => isDirty(originalDraft.value, draft.value))
const canPublish = computed(() => !dirty.value && draft.value.status === 'READY' && Boolean(draft.value.draftVersion && draft.value.configFingerprint && draft.value.validatedFingerprint && draft.value.configFingerprint === draft.value.validatedFingerprint))
const payloadFromDetail = (detail: any): PlatformOnboardingDraft => {
  const payload = detail?.draftPayload || detail?.payload || detail?.runtimePayload || {}
  return maskConfiguredSecrets({
    ...createEmptyDraft(detail?.platformCode || props.platformCode || ''),
    ...detail,
    ...payload,
    platformCode: detail?.platformCode || payload.platform?.platformCode || props.platformCode || '',
    primaryVendorCode: payload.primaryVendorCode ?? '',
    runtimeDefaultAdzoneId: payload.runtimeDefaultAdzoneId ?? '',
    mode: detail?.mode || (props.mode === 'edit' ? 'RECONFIGURE' : 'CREATE'),
    status: detail?.status || 'DRAFT',
    checkResult: detail?.checkResult
  })
}
const load = async () => { if (props.platformCode) { const detail = await PlatformOnboardingApi.getDetail(props.platformCode); runtimePayload.value = detail.runtimePayload; draftPayload.value = detail.draftPayload; draft.value = payloadFromDetail(detail); originalDraft.value = JSON.parse(JSON.stringify(draft.value)); descriptors.value = await PlatformOnboardingApi.getVendorDescriptors(props.platformCode) } else { descriptors.value = await PlatformOnboardingApi.getVendorDescriptors() } }
const saveDraft = async () => { saving.value = true; try { const response = await PlatformOnboardingApi.saveDraft(normalizeDraftForSave(draft.value)); const next = payloadFromDetail(response); draft.value = { ...draft.value, ...next, status: next.status || 'DRAFT', checkResult: undefined, validatedFingerprint: undefined }; originalDraft.value = JSON.parse(JSON.stringify(draft.value)); ElMessage.success('草稿已保存') } catch (error: any) { if (error?.response?.status === 409) ElMessage.error(error.response.data?.msg || '草稿版本冲突'); throw error } finally { saving.value = false } }
const validateStep = async (index: number) => { const target = [platformRef, vendorRef, adzoneRef, rebateRef, reviewRef][index].value; return !target?.validate || await target.validate() }
const next = async () => { if (props.mode === 'create' && !(await validateStep(currentStep.value))) { ElMessage.warning('请先完成当前步骤'); return }; if (currentStep.value < 4) currentStep.value++ }
const goToStep = async (index: number) => {
  if (props.mode === 'edit' || index <= currentStep.value) {
    currentStep.value = Math.max(0, Math.min(4, index))
    return
  }
  if (index === currentStep.value + 1 && (await validateStep(currentStep.value))) currentStep.value = index
}
const runVendorTest = async (vendor: VendorForm) => {
  const vendorCode = vendor.vendorCode
  if (dirty.value || !draft.value.draftVersion) await saveDraft()
  if (!draft.value.draftVersion) return
  testingVendorCode.value = vendorCode
  try {
    const result = await PlatformOnboardingApi.testVendor(draft.value.platformCode, draft.value.draftVersion, vendorCode)
    vendorTestResult.value = result
    if (result.success) ElMessage.success(`${vendor.vendorName || vendorCode}连接测试通过`)
    else ElMessage.error(`${vendor.vendorName || vendorCode}连接测试失败`)
  } finally {
    testingVendorCode.value = undefined
  }
}
const enablePrimaryVendorForTest = () => {
  const primary = draft.value.vendors.find(
    (vendor) => vendor.vendorCode === draft.value.primaryVendorCode
  )
  if (!primary || primary.status === 1) return false
  primary.status = 1
  ElMessage.info(`${primary.vendorName || primary.vendorCode}已在草稿中启用`)
  return true
}
const runTest = async () => {
  const primaryVendorEnabled = enablePrimaryVendorForTest()
  if (primaryVendorEnabled || dirty.value || !draft.value.draftVersion) await saveDraft()
  if (!draft.value.draftVersion) return
  testing.value = true
  try {
    const result = await PlatformOnboardingApi.test(
      draft.value.platformCode,
      draft.value.draftVersion
    )
    draft.value.checkResult = result
    draft.value.status = result.success ? 'READY' : 'FAILED'
    draft.value.validatedFingerprint = result.success ? draft.value.configFingerprint : undefined
    if (result.success) {
      const hasFailed = Boolean(result.items?.some((item) => item.code !== 'VENDOR_CONNECTION_OK'))
      ElMessage.success(hasFailed ? '已有供应商连接测试通过，可发布并启用' : '连接测试通过')
    } else {
      ElMessage.error('连接测试失败')
    }
  } finally {
    testing.value = false
  }
}
const publish = async (enableAfterPublish: boolean) => { publishing.value = true; try { const response = await PlatformOnboardingApi.publish({ platformCode: draft.value.platformCode, draftVersion: draft.value.draftVersion!, configFingerprint: draft.value.configFingerprint!, enableAfterPublish }); runtimePayload.value = response.runtimePayload; draftPayload.value = response.draftPayload; const nextDraft = payloadFromDetail(response); draft.value = nextDraft; originalDraft.value = JSON.parse(JSON.stringify(nextDraft)); emit('published', nextDraft); ElMessage.success(enableAfterPublish ? '已发布并启用' : '已发布但保持禁用') } finally { publishing.value = false } }
const close = async () => { if (dirty.value && !(await ElMessageBox.confirm('草稿尚未保存，确定离开吗？', '提示', { type: 'warning' }).catch(() => false))) return; emit('close') }
onBeforeRouteLeave(async () => { if (!dirty.value) return true; try { await ElMessageBox.confirm('草稿尚未保存，确定离开吗？', '提示', { type: 'warning' }); return true } catch { return false } })
onMounted(load)
</script>
