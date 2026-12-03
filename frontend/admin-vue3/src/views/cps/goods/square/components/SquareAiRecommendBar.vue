<template>
  <div
    v-if="hasRecommendations || loading"
    class="sq-ai-bar"
    :class="{ 'is-collapsed': collapsed }"
    data-testid="ai-recommend-bar"
  >
    <div class="sq-ai-bar-head">
      <span class="sq-ai-badge">
        <Icon icon="ep:magic-stick" class="mr-4px" />
        {{ recommendation?.source === 'ai' ? 'AI 选品建议' : '智能选品建议' }}
      </span>

      <div v-if="loading && !hasRecommendations" class="sq-ai-loading">
        正在分析近期选品偏好...
      </div>

      <div v-else-if="!collapsed" class="sq-ai-items">
        <el-tooltip
          v-for="item in recommendation?.recommendedKeywords || []"
          :key="item.keyword"
          :content="item.reasonDesc || '点击一键发起搜索'"
          placement="top"
        >
          <button
            type="button"
            class="sq-ai-pill is-keyword"
            data-testid="ai-keyword-pill"
            @click="emit('apply-keyword', item.keyword)"
          >
            <span>{{ item.keyword }}</span>
            <span v-if="item.reasonTag" class="sq-pill-tag">{{ item.reasonTag }}</span>
          </button>
        </el-tooltip>

        <span
          v-if="(recommendation?.recommendedKeywords?.length || 0) > 0 && (recommendation?.recommendedFilterPresets?.length || 0) > 0"
          class="sq-ai-divider"
        ></span>

        <el-tooltip
          v-for="(preset, idx) in recommendation?.recommendedFilterPresets || []"
          :key="`${preset.title}-${idx}`"
          :content="preset.reasonDesc || '点击一键套用筛选配方'"
          placement="top"
        >
          <button
            type="button"
            class="sq-ai-pill is-preset"
            data-testid="ai-preset-pill"
            @click="emit('apply-preset', preset)"
          >
            <Icon icon="ep:filter" class="text-11px mr-3px" />
            <span>{{ preset.title }}</span>
          </button>
        </el-tooltip>
      </div>

      <div class="sq-ai-actions">
        <el-button
          v-if="canUndo"
          link
          size="small"
          type="warning"
          data-testid="ai-undo-btn"
          @click="emit('undo-preset')"
        >
          <Icon icon="ep:refresh-left" class="mr-2px" /> 撤销套用
        </el-button>
        <el-button link size="small" type="info" @click="collapsed = !collapsed">
          {{ collapsed ? '展开建议' : '收起' }}
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import type {
  AiRecommendedFilterPreset,
  CpsGoodsSquareAiRecommendRespVO
} from '@/api/cps/goodsSquare'

const props = defineProps<{
  recommendation?: CpsGoodsSquareAiRecommendRespVO
  loading: boolean
  canUndo: boolean
}>()

const emit = defineEmits<{
  (e: 'apply-keyword', keyword: string): void
  (e: 'apply-preset', preset: AiRecommendedFilterPreset): void
  (e: 'undo-preset'): void
}>()

const collapsed = ref(false)

const hasRecommendations = computed(() => {
  const kwCount = props.recommendation?.recommendedKeywords?.length || 0
  const presetCount = props.recommendation?.recommendedFilterPresets?.length || 0
  return kwCount > 0 || presetCount > 0
})
</script>

<style scoped lang="scss">
.sq-ai-bar {
  padding: 6px 10px;
  border-radius: 8px;
  background: linear-gradient(90deg, rgba(64, 158, 255, 0.06) 0%, rgba(103, 194, 58, 0.05) 100%);
  border: 1px solid var(--el-color-primary-light-8);
}

.sq-ai-bar-head {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 26px;
}

.sq-ai-badge {
  display: inline-flex;
  align-items: center;
  font-size: 12px;
  font-weight: 600;
  color: var(--el-color-primary);
  white-space: nowrap;
}

.sq-ai-loading {
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  flex: 1;
}

.sq-ai-items {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 6px;
  overflow-x: auto;
  scrollbar-width: none;

  &::-webkit-scrollbar {
    display: none;
  }
}

.sq-ai-pill {
  display: inline-flex;
  align-items: center;
  height: 25px;
  padding: 0 9px;
  border-radius: 999px;
  font-size: 12px;
  white-space: nowrap;
  cursor: pointer;
  transition: all 0.15s ease;

  &.is-keyword {
    border: 1px solid var(--el-color-primary-light-7);
    background: var(--el-bg-color);
    color: var(--el-text-color-primary);

    &:hover {
      border-color: var(--el-color-primary);
      color: var(--el-color-primary);
    }
  }

  &.is-preset {
    border: 1px solid var(--el-color-success-light-5);
    background: var(--el-color-success-light-9);
    color: var(--el-color-success-dark-2);

    &:hover {
      border-color: var(--el-color-success);
    }
  }
}

.sq-pill-tag {
  margin-left: 4px;
  font-size: 11px;
  color: var(--el-color-primary);
  opacity: 0.85;
}

.sq-ai-divider {
  width: 1px;
  height: 14px;
  background: var(--el-border-color);
  flex-shrink: 0;
}

.sq-ai-actions {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
  margin-left: auto;
}
</style>
