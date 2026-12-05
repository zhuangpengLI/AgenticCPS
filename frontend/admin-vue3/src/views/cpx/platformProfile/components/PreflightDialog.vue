<template>
  <el-dialog
    v-model="visible"
    :title="`接入就绪度预检 · ${currentProfile?.platformName || currentProfile?.platformCode || ''}`"
    width="760px"
    destroy-on-close
  >
    <div v-loading="loading">
      <div
        v-if="result"
        class="mb-14px flex flex-wrap items-center justify-between gap-12px rounded-8px border border-gray-200 bg-gray-50 p-14px"
      >
        <div class="flex items-center gap-14px">
          <el-progress
            type="circle"
            :width="64"
            :percentage="result.readinessPercent"
            :status="result.passed ? 'success' : 'exception'"
          />
          <div>
            <div class="flex items-center gap-8px">
              <span class="text-15px font-600 text-gray-900">
                {{ result.passed ? '预检通过，已满足上线条件' : '预检未通过，存在阻断项' }}
              </span>
              <el-tag :type="stageTagType(result.onboardingStage)" size="small">
                {{ result.onboardingStageLabel }}
              </el-tag>
            </div>
            <div class="mt-4px text-12px text-gray-600">{{ result.summary }}</div>
            <div class="mt-4px flex gap-12px text-12px">
              <span class="text-red-600">阻断：{{ result.blockingCount }}</span>
              <span class="text-amber-600">建议：{{ result.warningCount }}</span>
              <span class="text-emerald-600">通过：{{ result.passedCount }}</span>
            </div>
          </div>
        </div>
        <el-button size="small" @click="reload">重新检测</el-button>
      </div>

      <div class="max-h-380px space-y-8px overflow-y-auto pr-4px">
        <div
          v-for="item in result?.items || []"
          :key="item.code"
          class="flex flex-wrap items-center justify-between gap-10px rounded-8px border px-12px py-10px"
          :class="
            item.level === 'BLOCK'
              ? 'border-red-200 bg-red-50/60'
              : item.level === 'WARN'
                ? 'border-amber-200 bg-amber-50/60'
                : 'border-emerald-200 bg-emerald-50/40'
          "
        >
          <div class="min-w-0 flex-1">
            <div class="flex items-center gap-6px">
              <el-tag
                size="small"
                :type="item.level === 'BLOCK' ? 'danger' : item.level === 'WARN' ? 'warning' : 'success'"
              >
                {{ item.level === 'BLOCK' ? '阻断' : item.level === 'WARN' ? '建议' : '通过' }}
              </el-tag>
              <span class="font-600 text-gray-800">{{ item.title }}</span>
            </div>
            <div class="mt-4px text-12px text-gray-600">{{ item.message }}</div>
          </div>
          <el-button
            v-if="item.level !== 'PASS' && currentProfile"
            size="small"
            :type="item.level === 'BLOCK' ? 'danger' : 'warning'"
            plain
            @click="handleFix(item.stepIndex)"
          >
            {{ item.actionLabel || '去修复' }}
          </el-button>
        </div>
      </div>
    </div>

    <template #footer>
      <el-button @click="visible = false">关闭</el-button>
      <el-button
        v-if="currentProfile"
        type="primary"
        @click="handleFix(result?.passed ? 4 : firstIssueStep)"
      >
        打开接入向导
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import {
  CpxTaskApi,
  type CpxPlatformPreflightRespVO,
  type CpxPlatformProfileRespVO
} from '@/api/cpx/task'
import { buildSaveModelFromProfile, stageTagType } from '../model'

defineOptions({ name: 'CpxPreflightDialog' })

const emit = defineEmits<{
  (e: 'fix', profile: CpxPlatformProfileRespVO, stepIndex: number): void
}>()

const visible = ref(false)
const loading = ref(false)
const currentProfile = ref<CpxPlatformProfileRespVO | null>(null)
const result = ref<CpxPlatformPreflightRespVO | null>(null)

const firstIssueStep = computed(() => {
  const first = result.value?.items.find((item) => item.level === 'BLOCK')
  return first ? first.stepIndex : 0
})

const reload = async () => {
  if (!currentProfile.value) return
  loading.value = true
  try {
    result.value = await CpxTaskApi.preflightPlatformProfile(
      buildSaveModelFromProfile(currentProfile.value)
    )
  } finally {
    loading.value = false
  }
}

const open = (profile: CpxPlatformProfileRespVO) => {
  currentProfile.value = profile
  result.value = null
  visible.value = true
  void reload()
}

const handleFix = (stepIndex: number) => {
  if (!currentProfile.value) return
  const profile = currentProfile.value
  visible.value = false
  emit('fix', profile, stepIndex)
}

defineExpose({ open })
</script>
