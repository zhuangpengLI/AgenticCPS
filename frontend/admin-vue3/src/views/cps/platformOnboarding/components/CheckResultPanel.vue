<template>
  <el-card v-if="result" shadow="never" class="mt-12px">
    <template #header>检查结果</template>
    <el-alert :type="alertType" :title="alertTitle" show-icon />
    <el-table v-if="result.items?.length" :data="result.items" class="mt-12px" size="small">
      <el-table-column prop="section" label="供应商 / 检测能力" min-width="160" />
      <el-table-column label="成功或失败" min-width="110"><template #default="{ row }">{{ isItemPassed(row.code) ? '成功' : '失败' }}</template></el-table-column>
      <el-table-column prop="message" label="结果" min-width="240" />
      <el-table-column label="耗时" min-width="90"><template #default>—</template></el-table-column>
      <el-table-column label="脱敏原因" min-width="160"><template #default="{ row }">{{ row.code?.includes('SECRET') ? '凭证字段已脱敏' : '不展示请求 payload' }}</template></el-table-column>
      <el-table-column label="建议" min-width="180">
        <template #default="{ row }">{{ suggestionText(row.code) }}</template>
      </el-table-column>
    </el-table>
  </el-card>
</template>
<script lang="ts" setup>
import { computed } from 'vue'
import type { OnboardingCheckResult } from '@/api/cps/platformOnboarding'

const props = defineProps<{ result?: OnboardingCheckResult }>()

const isItemPassed = (code?: string) => code === 'VENDOR_CONNECTION_OK'

const isPartialSuccess = computed(() => {
  if (props.result?.success !== true || !props.result.items?.length) {
    return false
  }
  const hasPassed = props.result.items.some((item) => isItemPassed(item.code))
  const hasFailed = props.result.items.some((item) => !isItemPassed(item.code))
  return hasPassed && hasFailed
})

const alertType = computed(() => {
  if (!props.result?.success) {
    return 'error'
  }
  return isPartialSuccess.value ? 'warning' : 'success'
})

const alertTitle = computed(() => {
  if (!props.result?.success) {
    return '检查失败'
  }
  return isPartialSuccess.value ? '部分供应商连接成功，可继续发布并启用' : '检查成功'
})

const suggestionText = (code?: string) => {
  if (props.result?.success === true && isItemPassed(code)) {
    return '已通过，可继续发布'
  }
  if (isItemPassed(code)) {
    return '当前项已通过，其余项请修正后重新检查'
  }
  return '请修正后重新检查'
}
</script>
