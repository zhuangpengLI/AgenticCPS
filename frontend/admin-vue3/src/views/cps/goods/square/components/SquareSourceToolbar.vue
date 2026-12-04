<template>
  <div class="sq-toolbar" data-testid="goods-square-source-toolbar">
    <div class="sq-source-left">
      <span class="sq-source-badge" :class="sourceBadgeClass" data-testid="source-badge">
        <Icon icon="ep:collection" class="mr-4px text-13px" />
        来源：{{ sourceLabel }}
      </span>
      <span class="sq-count-text">
        <template v-if="total >= 0">共 <b>{{ total }}</b> 件</template>
        <template v-else>已加载 <b>{{ loadedCount ?? 0 }}</b> 件</template>
      </span>
      <span v-if="routeSummaryText" class="sq-route-text">{{ routeSummaryText }}</span>
      <el-tag
        v-if="fallbackUsed"
        size="small"
        type="warning"
        effect="plain"
        :title="fallbackReason || '已自动回退到可用供应商'"
      >
        已自动降级{{ fallbackReason ? `：${fallbackReason}` : '' }}
      </el-tag>
      <el-tag
        v-if="pageLocalAppliedFilters && pageLocalAppliedFilters.length > 0"
        size="small"
        type="warning"
        effect="plain"
      >
        含当前页过滤
      </el-tag>
    </div>

    <div class="sq-source-right">
      <el-tooltip
        v-if="supportsSuperSearch && hasActiveKeyword"
        content="开启大淘客超级搜索（大淘客库 + 淘宝联盟全网广度召回）"
        placement="top"
      >
        <el-button
          size="small"
          :type="isSuperSearch ? 'warning' : 'default'"
          plain
          data-testid="super-search-toggle"
          @click="emit('toggle-super-search')"
        >
          <Icon icon="ep:aim" class="mr-3px" />
          {{ isSuperSearch ? '已启用超级搜索' : '超级搜索扩召回' }}
        </el-button>
      </el-tooltip>

      <el-button size="small" text type="primary" :loading="loading" @click="emit('refresh')">
        <Icon icon="ep:refresh" class="mr-3px" /> 刷新
      </el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{
  sourceType?: string
  sourceLabel: string
  sourceDetail?: string
  total: number
  loadedCount?: number
  routeSummaryText?: string
  fallbackUsed?: boolean
  fallbackReason?: string
  pageLocalAppliedFilters?: string[]
  supportsSuperSearch: boolean
  hasActiveKeyword: boolean
  isSuperSearch: boolean
  loading: boolean
}>()

const emit = defineEmits<{
  (e: 'toggle-super-search'): void
  (e: 'refresh'): void
}>()

const sourceBadgeClass = computed(() => {
  switch (props.sourceType) {
    case 'SELECTION_THEME':
      return 'is-theme'
    case 'VENDOR_RANKING':
    case 'VENDOR_CHANNEL':
      return 'is-vendor'
    case 'PLATFORM_DEFAULT_CONFIG':
    case 'PRESET_FALLBACK':
      return 'is-config'
    case 'SUPER_SEARCH':
      return 'is-super'
    default:
      return 'is-search'
  }
})
</script>

<style scoped lang="scss">
.sq-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
  padding: 6px 2px;
}

.sq-source-left {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.sq-source-badge {
  display: inline-flex;
  align-items: center;
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
  background: var(--el-color-primary-light-9);
  color: var(--el-color-primary);

  &.is-theme {
    background: var(--el-color-danger-light-9);
    color: var(--el-color-danger);
  }

  &.is-vendor {
    background: var(--el-color-success-light-9);
    color: var(--el-color-success-dark-2);
  }

  &.is-config {
    background: var(--el-color-info-light-9);
    color: var(--el-text-color-regular);
  }

  &.is-super {
    background: var(--el-color-warning-light-9);
    color: var(--el-color-warning-dark-2);
  }
}

.sq-count-text {
  font-size: 12px;
  color: var(--el-text-color-regular);

  b {
    color: var(--el-text-color-primary);
  }
}

.sq-route-text {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.sq-source-right {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
</style>
