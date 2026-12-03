<template>
  <div class="sq-header" ref="headerRef">
    <div class="sq-top-row">
      <div class="sq-platform-tabs" role="tablist" aria-label="电商平台切换">
        <button
          v-for="item in platformOptions"
          :key="item.platformCode"
          type="button"
          class="sq-platform-tab"
          :class="{ 'is-active': platformCode === item.platformCode }"
          :data-testid="`platform-tab-${item.platformCode}`"
          @click="emit('update:platformCode', item.platformCode)"
        >
          {{ platformLabel(item.platformCode) }}
        </button>
      </div>

      <el-popover placement="bottom-end" :width="320" trigger="click">
        <template #reference>
          <button
            type="button"
            class="sq-vendor-capsule"
            data-testid="vendor-route-capsule"
            :title="metaInfo?.capabilityDesc || '点击切换供应商路由'"
          >
            <Icon icon="ep:connection" class="text-13px" />
            <span>{{ vendorCapsuleLabel }}</span>
            <Icon icon="ep:arrow-down" class="text-12px opacity-70" />
          </button>
        </template>
        <div class="sq-vendor-popover">
          <div class="sq-vendor-popover-title">供应商路由策略</div>
          <el-select
            :model-value="vendorCode || ''"
            class="w-full"
            size="small"
            clearable
            :loading="vendorLoading"
            placeholder="自动路由（平台默认）"
            @change="(val: string) => emit('update:vendorCode', val || undefined)"
          >
            <el-option label="自动路由（平台默认）" value="" />
            <el-option
              v-for="item in vendorOptions"
              :key="item.vendorCode"
              :label="item.vendorName || vendorLabel(item.vendorCode)"
              :value="item.vendorCode"
            />
          </el-select>
          <div v-if="metaInfo" class="sq-vendor-cap-box">
            <div class="sq-vendor-cap-desc">{{ metaInfo.capabilityDesc }}</div>
            <div class="sq-vendor-cap-tags">
              <el-tag size="small" effect="plain" type="info">
                热词: {{ sourceBadgeText(metaInfo.hotKeywordsSource) }}
              </el-tag>
              <el-tag size="small" effect="plain" type="info">
                联想: {{ sourceBadgeText(metaInfo.suggestionsSource) }}
              </el-tag>
              <el-tag size="small" effect="plain" type="info">
                类目: {{ sourceBadgeText(metaInfo.categoriesSource) }}
              </el-tag>
              <el-tag v-if="metaInfo.supportsSuperSearch" size="small" effect="plain" type="success">
                支持超级搜索
              </el-tag>
              <el-tag v-if="metaInfo.supportsImageSearch" size="small" effect="plain" type="success">
                支持以图搜图
              </el-tag>
            </div>
          </div>
        </div>
      </el-popover>
    </div>

    <div class="sq-search-wrap">
      <div class="sq-search-box" :class="{ 'is-focused': popoverVisible }">
        <el-dropdown
          v-if="keyword.trim().length > 0"
          trigger="click"
          @command="(cmd: string) => emit('override-field', cmd as 'title' | 'goods_id' | 'link')"
        >
          <span
            class="sq-detect-badge"
            :class="`is-${effectiveField}`"
            data-testid="smart-detect-badge"
            title="系统已自动识别输入类型，点击可手动纠正"
          >
            {{ detectedBadgeLabel }}
            <Icon icon="ep:arrow-down" class="ml-2px text-11px" />
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="title">按关键词搜索</el-dropdown-item>
              <el-dropdown-item command="goods_id">按商品 ID 搜索</el-dropdown-item>
              <el-dropdown-item command="link">按商品链接/口令解析</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>

        <input
          ref="inputRef"
          type="text"
          class="sq-search-input"
          :value="keyword"
          :placeholder="searchPlaceholder"
          data-testid="goods-square-search-input"
          @focus="openPopover"
          @input="handleRawInput"
          @keyup.enter="handleSubmit"
        />

        <button
          v-if="keyword"
          type="button"
          class="sq-clear-btn"
          aria-label="清空输入"
          @click="handleClearInput"
        >
          <Icon icon="ep:circle-close" />
        </button>

        <el-upload
          v-if="supportsImageSearch"
          class="sq-image-upload"
          :show-file-list="false"
          :auto-upload="false"
          :on-change="(file: UploadFile) => emit('image-search', file)"
          accept="image/png,image/jpeg,image/webp"
        >
          <el-tooltip content="以图搜商品" placement="top">
            <button
              type="button"
              class="sq-icon-btn"
              :disabled="imageSearchLoading"
              data-testid="image-search-btn"
            >
              <Icon :icon="imageSearchLoading ? 'ep:loading' : 'ep:camera'" :class="{ 'is-loading': imageSearchLoading }" />
            </button>
          </el-tooltip>
        </el-upload>

        <button
          type="button"
          class="sq-submit-btn"
          :disabled="loading"
          data-testid="goods-square-search-btn"
          @click="handleSubmit"
        >
          <Icon icon="ep:search" class="mr-4px" />
          搜索
        </button>
      </div>

      <!-- 搜索框聚焦下拉面板 -->
      <div
        v-if="popoverVisible"
        class="sq-search-popover"
        data-testid="search-popover"
        @mousedown.prevent
      >
        <!-- 输入态：防抖联想词 -->
        <template v-if="keyword.trim().length > 0">
          <div class="sq-pop-section">
            <div class="sq-pop-header">
              <span>搜索联想</span>
              <span class="sq-pop-hint">
                {{ metaInfo?.suggestionsSource === 'vendor_api' ? '实时联想词' : '基于历史与平台热词匹配' }}
              </span>
            </div>
            <div v-if="suggestionLoading" class="sq-pop-empty">正在匹配联想词...</div>
            <div v-else-if="suggestions.length > 0" class="sq-suggestion-list">
              <button
                v-for="item in suggestions"
                :key="`${item.value}-${item.label}`"
                type="button"
                class="sq-suggestion-item"
                @click="pickKeyword(item.label)"
              >
                <span class="sq-suggestion-main">
                  <Icon icon="ep:search" class="text-12px opacity-50 mr-6px" />
                  <span>{{ item.label }}</span>
                </span>
                <span class="sq-suggestion-meta">
                  <el-tag v-if="item.tag" size="small" effect="plain" type="info">{{ item.tag }}</el-tag>
                  <span v-if="item.description" class="sq-suggestion-desc">{{ item.description }}</span>
                </span>
              </button>
            </div>
            <div v-else class="sq-pop-empty">按回车直接精准搜索「{{ keyword.trim() }}」</div>
          </div>
        </template>

        <!-- 空态：最近搜索 + AI 猜你想搜 + 平台热搜榜 -->
        <template v-else>
          <div v-if="searchHistory.length > 0" class="sq-pop-section">
            <div class="sq-pop-header">
              <span>最近搜索</span>
              <el-button link size="small" type="info" @click="emit('clear-history')">清空</el-button>
            </div>
            <div class="sq-chip-wrap">
              <span
                v-for="item in searchHistory"
                :key="item.id"
                class="sq-history-chip"
                @click="pickKeyword(item.keyword)"
              >
                <span>{{ item.keyword }}</span>
                <button
                  type="button"
                  class="sq-chip-del"
                  aria-label="删除搜索历史"
                  @click.stop="emit('delete-history', item.id)"
                >
                  ×
                </button>
              </span>
            </div>
          </div>

          <div v-if="aiKeywords.length > 0" class="sq-pop-section">
            <div class="sq-pop-header">
              <span>AI 猜你想搜</span>
              <span class="sq-pop-hint">结合近期搜索与成交偏好</span>
            </div>
            <div class="sq-chip-wrap">
              <button
                v-for="item in aiKeywords.slice(0, 6)"
                :key="item.keyword"
                type="button"
                class="sq-ai-chip"
                :title="item.reasonDesc || item.reasonTag"
                @click="pickKeyword(item.keyword)"
              >
                <span>{{ item.keyword }}</span>
                <span v-if="item.reasonTag" class="sq-ai-chip-tag">{{ item.reasonTag }}</span>
              </button>
            </div>
          </div>

          <div v-if="hotKeywords.length > 0" class="sq-pop-section">
            <div class="sq-pop-header">
              <span>{{ platformLabel(platformCode) }}热搜榜</span>
              <el-button link size="small" type="primary" @click="emit('rotate-hot')">
                <Icon icon="ep:refresh" class="mr-2px" /> 换一批
              </el-button>
            </div>
            <div class="sq-chip-wrap">
              <button
                v-for="(item, idx) in hotKeywords"
                :key="`${item.value}-${idx}`"
                type="button"
                class="sq-hot-chip"
                @click="pickKeyword(item.label)"
              >
                <span class="sq-hot-rank" :class="{ 'is-top': idx < 3 }">{{ idx + 1 }}</span>
                <span>{{ item.label }}</span>
              </button>
            </div>
          </div>
        </template>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import type { UploadFile } from 'element-plus'
import type { CpsPlatformVO } from '@/api/cps/platform'
import type { CpsApiVendorVO } from '@/api/cps/apiVendor'
import type {
  AiRecommendedKeyword,
  CpsGoodsSearchHistoryRespVO,
  CpsGoodsSquareMetaItemVO,
  CpsGoodsSquareMetaRespVO
} from '@/api/cps/goodsSquare'
import { detectSearchInput } from '../composables/useSquareCapabilities'

const props = defineProps<{
  keyword: string
  platformCode: string
  vendorCode?: string
  effectiveField: 'title' | 'goods_id' | 'link'
  platformOptions: CpsPlatformVO[]
  vendorOptions: CpsApiVendorVO[]
  vendorLoading: boolean
  metaInfo?: CpsGoodsSquareMetaRespVO
  loading: boolean
  imageSearchLoading: boolean
  supportsImageSearch: boolean
  searchHistory: CpsGoodsSearchHistoryRespVO[]
  aiKeywords: AiRecommendedKeyword[]
  hotKeywords: CpsGoodsSquareMetaItemVO[]
  suggestions: CpsGoodsSquareMetaItemVO[]
  suggestionLoading: boolean
  platformLabel: (code?: string) => string
  vendorLabel: (code?: string) => string
}>()

const emit = defineEmits<{
  (e: 'update:keyword', val: string): void
  (e: 'update:platformCode', val: string): void
  (e: 'update:vendorCode', val?: string): void
  (e: 'override-field', val: 'title' | 'goods_id' | 'link'): void
  (e: 'search', keyword?: string): void
  (e: 'clear-keyword'): void
  (e: 'image-search', file: UploadFile): void
  (e: 'delete-history', id: number): void
  (e: 'clear-history'): void
  (e: 'rotate-hot'): void
  (e: 'input-change', val: string): void
}>()

const headerRef = ref<HTMLElement | null>(null)
const inputRef = ref<HTMLInputElement | null>(null)
const popoverVisible = ref(false)

const vendorCapsuleLabel = computed(() => {
  if (props.vendorCode) {
    return `指定：${props.vendorLabel(props.vendorCode)}`
  }
  const active = props.metaInfo?.vendorCode
  return active ? `自动路由 · ${props.vendorLabel(active)}` : '自动路由'
})

const detectedBadgeLabel = computed(() => {
  if (props.effectiveField === 'goods_id') return '商品ID'
  if (props.effectiveField === 'link') return '链接口令'
  return '关键词'
})

const searchPlaceholder = computed(
  () => `搜${props.platformLabel(props.platformCode)}商品：支持输入关键词、商品ID 或直接粘贴链接/口令`
)

const sourceBadgeText = (source?: string) => {
  if (!source || source === 'default' || source === 'preset' || source === 'vip-preset') return '平台预设'
  if (source === 'platform_config') return '平台配置'
  if (source === 'local_derived') return '本地适配'
  if (source === 'vendor_api') return '供应商API'
  return props.vendorLabel(source)
}

const openPopover = () => {
  popoverVisible.value = true
}

const handleRawInput = (event: Event) => {
  const val = (event.target as HTMLInputElement).value
  emit('update:keyword', val)
  emit('input-change', val)
  const detected = detectSearchInput(val)
  emit('override-field', detected.searchField)
  popoverVisible.value = true
}

const handleSubmit = () => {
  popoverVisible.value = false
  emit('search')
}

const handleClearInput = () => {
  emit('update:keyword', '')
  emit('clear-keyword')
  inputRef.value?.focus()
}

const pickKeyword = (kw: string) => {
  popoverVisible.value = false
  emit('update:keyword', kw)
  const detected = detectSearchInput(kw)
  emit('override-field', detected.searchField)
  emit('search', kw)
}

const handleOutsideClick = (event: MouseEvent) => {
  if (!headerRef.value) return
  if (!headerRef.value.contains(event.target as Node)) {
    popoverVisible.value = false
  }
}

onMounted(() => {
  document.addEventListener('mousedown', handleOutsideClick)
})

onBeforeUnmount(() => {
  document.removeEventListener('mousedown', handleOutsideClick)
})
</script>

<style scoped lang="scss">
.sq-header {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.sq-top-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.sq-platform-tabs {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-wrap: wrap;
}

.sq-platform-tab {
  border: 1px solid transparent;
  background: transparent;
  color: var(--el-text-color-regular);
  padding: 5px 14px;
  border-radius: 999px;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.16s ease;

  &:hover {
    background: var(--el-fill-color-light);
    color: var(--el-color-primary);
  }

  &.is-active {
    background: var(--el-color-primary);
    color: #fff;
    font-weight: 600;
  }
}

.sq-vendor-capsule {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 28px;
  padding: 0 11px;
  border-radius: 999px;
  border: 1px solid var(--el-border-color);
  background: var(--el-bg-color);
  color: var(--el-text-color-regular);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.16s ease;

  &:hover {
    border-color: var(--el-color-primary-light-5);
    color: var(--el-color-primary);
  }
}

.sq-vendor-popover-title {
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 8px;
  color: var(--el-text-color-primary);
}

.sq-vendor-cap-box {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px solid var(--el-border-color-lighter);
}

.sq-vendor-cap-desc {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.5;
  margin-bottom: 8px;
}

.sq-vendor-cap-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.sq-search-wrap {
  position: relative;
}

.sq-search-box {
  display: flex;
  align-items: center;
  height: 42px;
  padding: 0 4px 0 12px;
  border-radius: 10px;
  border: 1.5px solid var(--el-border-color);
  background: var(--el-bg-color);
  transition: border-color 0.18s ease, box-shadow 0.18s ease;

  &.is-focused {
    border-color: var(--el-color-primary);
    box-shadow: 0 0 0 3px var(--el-color-primary-light-9);
  }
}

.sq-detect-badge {
  display: inline-flex;
  align-items: center;
  height: 24px;
  padding: 0 8px;
  margin-right: 8px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  white-space: nowrap;
  background: var(--el-color-primary-light-9);
  color: var(--el-color-primary);

  &.is-goods_id {
    background: var(--el-color-warning-light-9);
    color: var(--el-color-warning-dark-2);
  }

  &.is-link {
    background: var(--el-color-success-light-9);
    color: var(--el-color-success-dark-2);
  }
}

.sq-search-input {
  flex: 1;
  min-width: 0;
  height: 100%;
  border: none;
  outline: none;
  background: transparent;
  font-size: 14px;
  color: var(--el-text-color-primary);

  &::placeholder {
    color: var(--el-text-color-placeholder);
  }
}

.sq-clear-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border: none;
  background: transparent;
  color: var(--el-text-color-placeholder);
  cursor: pointer;

  &:hover {
    color: var(--el-text-color-regular);
  }
}

.sq-image-upload {
  display: inline-flex;
  align-items: center;
}

.sq-icon-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 32px;
  border: none;
  border-radius: 7px;
  background: transparent;
  color: var(--el-text-color-regular);
  cursor: pointer;
  margin-right: 4px;

  &:hover {
    background: var(--el-fill-color-light);
    color: var(--el-color-primary);
  }
}

.sq-submit-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 34px;
  padding: 0 18px;
  border: none;
  border-radius: 7px;
  background: var(--el-color-primary);
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: opacity 0.16s ease;

  &:hover {
    opacity: 0.92;
  }

  &:disabled {
    opacity: 0.6;
    cursor: not-allowed;
  }
}

.sq-search-popover {
  position: absolute;
  top: calc(100% + 6px);
  left: 0;
  right: 0;
  z-index: 40;
  background: var(--el-bg-color-overlay);
  border: 1px solid var(--el-border-color-light);
  border-radius: 10px;
  box-shadow: 0 10px 30px rgba(15, 23, 42, 0.12);
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.sq-pop-section {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.sq-pop-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  font-weight: 600;
  color: var(--el-text-color-secondary);
}

.sq-pop-hint {
  font-weight: 400;
  color: var(--el-text-color-placeholder);
}

.sq-chip-wrap {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.sq-history-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  border-radius: 999px;
  background: var(--el-fill-color-light);
  font-size: 12px;
  color: var(--el-text-color-primary);
  cursor: pointer;

  &:hover {
    background: var(--el-color-primary-light-9);
    color: var(--el-color-primary);
  }
}

.sq-chip-del {
  border: none;
  background: transparent;
  color: var(--el-text-color-placeholder);
  font-size: 13px;
  line-height: 1;
  padding: 0 2px;
  cursor: pointer;

  &:hover {
    color: var(--el-color-danger);
  }
}

.sq-ai-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 10px;
  border-radius: 999px;
  border: 1px solid var(--el-color-primary-light-7);
  background: var(--el-color-primary-light-9);
  color: var(--el-color-primary);
  font-size: 12px;
  cursor: pointer;

  &:hover {
    border-color: var(--el-color-primary);
  }
}

.sq-ai-chip-tag {
  font-size: 11px;
  padding: 0 5px;
  border-radius: 4px;
  background: rgba(64, 158, 255, 0.14);
}

.sq-hot-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 10px;
  border-radius: 999px;
  border: 1px solid var(--el-border-color-lighter);
  background: var(--el-bg-color);
  color: var(--el-text-color-primary);
  font-size: 12px;
  cursor: pointer;

  &:hover {
    border-color: var(--el-color-primary-light-5);
    color: var(--el-color-primary);
  }
}

.sq-hot-rank {
  font-size: 11px;
  font-weight: 700;
  color: var(--el-text-color-placeholder);

  &.is-top {
    color: var(--el-color-danger);
  }
}

.sq-suggestion-list {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.sq-suggestion-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 7px 10px;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: var(--el-text-color-primary);
  font-size: 13px;
  cursor: pointer;
  text-align: left;

  &:hover {
    background: var(--el-fill-color-light);
    color: var(--el-color-primary);
  }
}

.sq-suggestion-main,
.sq-suggestion-meta {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.sq-suggestion-desc {
  font-size: 11px;
  color: var(--el-text-color-placeholder);
}

.sq-pop-empty {
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  padding: 4px 2px;
}
</style>
