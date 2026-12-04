<template>
  <div class="sq-filter-zone">
    <!-- 初始浏览态货源视图切换（仅无主动关键词时出现） -->
    <div v-if="!hasActiveKeyword" class="sq-feed-row" data-testid="initial-feed-bar">
      <div class="sq-feed-tabs">
        <button
          type="button"
          class="sq-feed-tab"
          :class="{ 'is-active': feedView === 'AUTO' }"
          data-testid="feed-tab-AUTO"
          @click="emit('change-feed-view', 'AUTO')"
        >
          精选推荐
        </button>
        <button
          type="button"
          class="sq-feed-tab"
          :class="{ 'is-active': feedView === 'SELECTION_THEME' }"
          data-testid="feed-tab-SELECTION_THEME"
          @click="emit('change-feed-view', 'SELECTION_THEME')"
        >
          选品库主题
          <span v-if="themeOptions.length > 0" class="sq-feed-count">{{ themeOptions.length }}</span>
        </button>
        <button
          v-if="vendorFeedItems.length > 0"
          type="button"
          class="sq-feed-tab"
          :class="{ 'is-active': feedView === 'VENDOR_FEED' }"
          data-testid="feed-tab-VENDOR_FEED"
          @click="emit('change-feed-view', 'VENDOR_FEED')"
        >
          {{ supportsVendorRanking ? '官方/供应商榜单' : '供应商精选频道' }}
        </button>
      </div>

      <!-- 选品库主题紧凑横向胶囊 + 更多下拉 -->
      <div v-if="feedView === 'SELECTION_THEME'" class="sq-sub-pills">
        <button
          v-for="item in themeOptions.slice(0, 6)"
          :key="item.value"
          type="button"
          class="sq-mini-pill"
          :class="{ 'is-active': selectedThemeCode === item.value }"
          @click="emit('select-theme', item.value)"
        >
          {{ item.label }}
        </button>
        <el-select
          v-if="themeOptions.length > 6"
          :model-value="selectedThemeCode"
          size="small"
          clearable
          filterable
          placeholder="更多主题"
          class="sq-more-select"
          @change="(val: string) => emit('select-theme', val)"
        >
          <el-option
            v-for="item in themeOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
        <span v-if="themeOptions.length === 0" class="sq-sub-empty">当前平台暂无已发布广场主题</span>
      </div>

      <!-- 供应商榜单/频道紧凑胶囊 -->
      <div v-else-if="feedView === 'VENDOR_FEED' && vendorFeedItems.length > 0" class="sq-sub-pills">
        <button
          v-for="item in vendorFeedItems"
          :key="item.value"
          type="button"
          class="sq-mini-pill"
          :class="{ 'is-active': activeVendorFeedParent?.value === item.value }"
          :title="item.description || item.label"
          @click="handleVendorParentClick(item)"
        >
          {{ item.label }}
        </button>
      </div>
    </div>

    <!-- 供应商子榜/爆品场景行（如大淘客各大榜单 10 个子榜、爆品商品列表动态场景） -->
    <div
      v-if="!hasActiveKeyword && feedView === 'VENDOR_FEED' && activeVendorSubChannels.length > 0"
      class="sq-cat-row sq-subcat-row"
      data-testid="vendor-sub-channel-bar"
    >
      <span class="sq-row-label">{{ vendorSubChannelLabel }}</span>
      <div class="sq-cat-list" :class="{ 'is-expanded': vendorSubExpanded }">
        <button
          v-for="sub in activeVendorSubChannels"
          :key="sub.value"
          type="button"
          class="sq-cat-pill sq-subcat-pill"
          :class="{ 'is-active': selectedChannelCode === sub.value }"
          :title="sub.description || sub.label"
          @click="emit('select-channel', sub.value)"
        >
          {{ sub.label }}
        </button>
      </div>
      <el-button
        v-if="activeVendorSubChannels.length > 12"
        link
        size="small"
        type="info"
        @click="vendorSubExpanded = !vendorSubExpanded"
      >
        {{ vendorSubExpanded ? '收起' : '更多' }}
      </el-button>
    </div>

    <!-- 常驻精简筛选行：热门分类（单行可展开） -->
    <div v-if="categories.length > 0" class="sq-cat-row">
      <span class="sq-row-label">分类</span>
      <div class="sq-cat-list" :class="{ 'is-expanded': catExpanded }">
        <button
          v-for="item in categories"
          :key="item.value"
          type="button"
          class="sq-cat-pill"
          :class="{ 'is-active': (categoryId || '0') === String(item.value) }"
          @click="emit('select-category', String(item.value))"
        >
          {{ item.label }}
        </button>
      </div>
      <el-button
        v-if="categories.length > 10"
        link
        size="small"
        type="info"
        @click="catExpanded = !catExpanded"
      >
        {{ catExpanded ? '收起' : '更多' }}
      </el-button>
    </div>

    <!-- 轻量二级分类行：仅当前选中一级分类存在子分类时展开 -->
    <div v-if="activeSubCategories.length > 0" class="sq-cat-row sq-subcat-row" data-testid="sub-category-bar">
      <span class="sq-row-label">子类</span>
      <div class="sq-cat-list" :class="{ 'is-expanded': subCatExpanded }">
        <button
          type="button"
          class="sq-cat-pill sq-subcat-pill"
          :class="{ 'is-active': !subCategoryId }"
          @click="emit('select-sub-category', undefined, undefined)"
        >
          全部子类
        </button>
        <button
          v-for="sub in activeSubCategories"
          :key="`${sub.parentId || categoryId}:${sub.value}`"
          type="button"
          class="sq-cat-pill sq-subcat-pill"
          :class="{ 'is-active': String(subCategoryId || '') === String(sub.value) }"
          :title="sub.groupName ? `${sub.groupName} · ${sub.label}` : sub.label"
          @click="emit('select-sub-category', String(sub.value), sub.label)"
        >
          {{ sub.label }}
        </button>
      </div>
      <el-button
        v-if="activeSubCategories.length > 12"
        link
        size="small"
        type="info"
        @click="subCatExpanded = !subCatExpanded"
      >
        {{ subCatExpanded ? '收起' : '更多' }}
      </el-button>
    </div>

    <!-- 常驻核心高频行：排序 + 仅看有券 + 紧凑价格区间 + 高级筛选 + 重置 -->
    <div class="sq-core-row">
      <div class="sq-sort-group" data-testid="sort-group">
        <button
          v-for="opt in sortOptions"
          :key="opt.value"
          type="button"
          class="sq-sort-btn"
          :class="{ 'is-active': (sortType ?? 0) === opt.value }"
          @click="emit('change-sort', opt.value)"
        >
          {{ opt.label }}
        </button>
      </div>

      <div class="sq-quick-controls">
        <el-checkbox
          v-if="canUseFilter('hasCoupon')"
          :model-value="hasCoupon === 1"
          size="small"
          @change="(val: boolean) => emit('toggle-coupon', Boolean(val))"
        >
          仅看有券
        </el-checkbox>

        <div v-if="hasAnyPriceFilter" class="sq-price-inline">
          <span class="sq-price-prefix">¥</span>
          <el-input-number
            :model-value="priceLowerLimit"
            :min="0"
            :controls="false"
            size="small"
            placeholder="最低价"
            class="sq-price-input"
            @update:model-value="(val: number | undefined) => emit('update:priceLowerLimit', val)"
            @change="emit('apply-quick')"
          />
          <span class="sq-price-sep">-</span>
          <el-input-number
            :model-value="priceUpperLimit"
            :min="0"
            :controls="false"
            size="small"
            placeholder="最高价"
            class="sq-price-input"
            @update:model-value="(val: number | undefined) => emit('update:priceUpperLimit', val)"
            @change="emit('apply-quick')"
          />
        </div>

        <el-button
          v-if="hasAnyAdvancedFilter"
          size="small"
          :type="advancedActiveCount > 0 ? 'primary' : 'default'"
          plain
          data-testid="advanced-filter-toggle"
          @click="emit('toggle-advanced')"
        >
          <Icon :icon="showAdvanced ? 'ep:arrow-up' : 'ep:arrow-down'" class="mr-4px" />
          高级筛选
          <span v-if="advancedActiveCount > 0" class="ml-3px">({{ advancedActiveCount }})</span>
        </el-button>

        <el-button v-if="activeChips.length > 0" size="small" text type="info" @click="emit('reset')">
          <Icon icon="ep:refresh" class="mr-2px" /> 重置
        </el-button>
      </div>
    </div>

    <!-- 已选条件栏：仅存在主动输入关键词或勾选筛选项时出现，绝不出现伪词 -->
    <div v-if="activeChips.length > 0" class="sq-chips-row" data-testid="active-filter-chips">
      <span class="sq-row-label">已选</span>
      <el-tag
        v-for="chip in activeChips"
        :key="chip.key"
        size="small"
        closable
        effect="plain"
        :type="chip.pageLocal ? 'warning' : 'primary'"
        @close="emit('remove-chip', chip.key)"
      >
        {{ chip.label }}
        <span v-if="chip.pageLocal" class="ml-2px opacity-75">(当前页)</span>
      </el-tag>
      <el-button link size="small" type="danger" @click="emit('reset')">清空全部</el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import type { CpsGoodsSquareMetaItemVO } from '@/api/cps/goodsSquare'

export interface ActiveFilterChip {
  key: string
  label: string
  pageLocal?: boolean
}

const props = defineProps<{
  hasActiveKeyword: boolean
  feedView: 'AUTO' | 'SELECTION_THEME' | 'VENDOR_FEED'
  selectedThemeCode?: string
  selectedChannelCode?: string
  themeOptions: CpsGoodsSquareMetaItemVO[]
  vendorFeedItems: CpsGoodsSquareMetaItemVO[]
  supportsVendorRanking: boolean
  categories: CpsGoodsSquareMetaItemVO[]
  categoryId?: string
  subCategoryId?: string
  sortOptions: Array<{ label: string; value: number }>
  sortType?: number
  hasCoupon?: number
  priceLowerLimit?: number
  priceUpperLimit?: number
  canUseFilter: (key: string) => boolean
  hasAnyPriceFilter: boolean
  hasAnyAdvancedFilter: boolean
  showAdvanced: boolean
  advancedActiveCount: number
  activeChips: ActiveFilterChip[]
}>()

const emit = defineEmits<{
  (e: 'change-feed-view', view: 'AUTO' | 'SELECTION_THEME' | 'VENDOR_FEED'): void
  (e: 'select-theme', code?: string): void
  (e: 'select-channel', code: string): void
  (e: 'select-category', id: string): void
  (e: 'select-sub-category', id?: string, label?: string): void
  (e: 'change-sort', sortType: number): void
  (e: 'toggle-coupon', checked: boolean): void
  (e: 'update:priceLowerLimit', val?: number): void
  (e: 'update:priceUpperLimit', val?: number): void
  (e: 'apply-quick'): void
  (e: 'toggle-advanced'): void
  (e: 'remove-chip', key: string): void
  (e: 'reset'): void
}>()

const catExpanded = ref(false)
const subCatExpanded = ref(false)
const vendorSubExpanded = ref(false)

const activeVendorFeedParent = computed<CpsGoodsSquareMetaItemVO | undefined>(() => {
  const code = props.selectedChannelCode
  if (!code) {
    return props.vendorFeedItems[0]
  }
  return props.vendorFeedItems.find(
    (item) => item.value === code || Boolean(item.children?.some((child) => child.value === code))
  )
})

const activeVendorSubChannels = computed<CpsGoodsSquareMetaItemVO[]>(() => {
  const parent = activeVendorFeedParent.value
  return parent?.children?.length ? parent.children : []
})

const vendorSubChannelLabel = computed(() => {
  if (activeVendorFeedParent.value?.value === 'SCENE_PALLET') {
    return '场景'
  }
  return '子榜'
})

const handleVendorParentClick = (item: CpsGoodsSquareMetaItemVO) => {
  if (item.children?.length) {
    const alreadyInGroup = item.children.some((child) => child.value === props.selectedChannelCode)
    emit('select-channel', alreadyInGroup && props.selectedChannelCode ? props.selectedChannelCode : item.children[0].value)
    return
  }
  emit('select-channel', item.value)
}

const activeSubCategories = computed<CpsGoodsSquareMetaItemVO[]>(() => {
  if (!props.categoryId || props.categoryId === '0') {
    return []
  }
  const matched = props.categories.find((item) => String(item.value) === String(props.categoryId))
  return matched?.children?.length ? matched.children : []
})

watch(
  () => props.categoryId,
  () => {
    subCatExpanded.value = false
  }
)

watch(
  () => activeVendorFeedParent.value?.value,
  () => {
    vendorSubExpanded.value = false
  }
)
</script>

<style scoped lang="scss">
.sq-filter-zone {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 10px 12px;
  border-radius: 8px;
  border: 1px solid var(--el-border-color-lighter);
  background: var(--el-bg-color);
}

.sq-feed-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--el-border-color-extra-light);
}

.sq-feed-tabs {
  display: inline-flex;
  align-items: center;
  padding: 2px;
  border-radius: 7px;
  background: var(--el-fill-color-light);
  gap: 2px;
}

.sq-feed-tab {
  border: none;
  background: transparent;
  color: var(--el-text-color-regular);
  font-size: 12px;
  font-weight: 500;
  padding: 4px 11px;
  border-radius: 5px;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 4px;

  &.is-active {
    background: var(--el-bg-color);
    color: var(--el-color-primary);
    font-weight: 600;
    box-shadow: 0 1px 3px rgba(0, 0, 0, 0.08);
  }
}

.sq-feed-count {
  font-size: 11px;
  padding: 0 5px;
  border-radius: 999px;
  background: var(--el-color-primary-light-9);
  color: var(--el-color-primary);
}

.sq-sub-pills {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
  flex: 1;
}

.sq-mini-pill {
  border: 1px solid var(--el-border-color-lighter);
  background: var(--el-bg-color);
  color: var(--el-text-color-regular);
  font-size: 12px;
  padding: 3px 10px;
  border-radius: 999px;
  cursor: pointer;

  &:hover {
    border-color: var(--el-color-primary-light-5);
    color: var(--el-color-primary);
  }

  &.is-active {
    border-color: var(--el-color-primary);
    background: var(--el-color-primary-light-9);
    color: var(--el-color-primary);
    font-weight: 600;
  }
}

.sq-more-select {
  width: 140px;
}

.sq-sub-empty {
  font-size: 12px;
  color: var(--el-text-color-placeholder);
}

.sq-cat-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
}

.sq-row-label {
  font-size: 12px;
  font-weight: 600;
  color: var(--el-text-color-secondary);
  line-height: 24px;
  white-space: nowrap;
}

.sq-cat-list {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 4px;
  flex-wrap: nowrap;
  overflow: hidden;

  &.is-expanded {
    flex-wrap: wrap;
  }
}

.sq-cat-pill {
  border: none;
  background: transparent;
  color: var(--el-text-color-regular);
  font-size: 12px;
  padding: 3px 10px;
  border-radius: 6px;
  cursor: pointer;
  white-space: nowrap;

  &:hover {
    background: var(--el-fill-color-light);
    color: var(--el-color-primary);
  }

  &.is-active {
    background: var(--el-color-primary-light-9);
    color: var(--el-color-primary);
    font-weight: 600;
  }
}

.sq-subcat-row {
  padding-top: 2px;
  border-top: 1px dashed var(--el-border-color-lighter);
}

.sq-subcat-pill {
  font-size: 12px;
  padding: 2px 8px;
}

.sq-core-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
}

.sq-sort-group {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  flex-wrap: wrap;
}

.sq-sort-btn {
  border: 1px solid var(--el-border-color-lighter);
  background: var(--el-bg-color);
  color: var(--el-text-color-regular);
  font-size: 12px;
  padding: 4px 10px;
  border-radius: 6px;
  cursor: pointer;

  &:hover {
    color: var(--el-color-primary);
  }

  &.is-active {
    border-color: var(--el-color-primary);
    background: var(--el-color-primary-light-9);
    color: var(--el-color-primary);
    font-weight: 600;
  }
}

.sq-quick-controls {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.sq-price-inline {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.sq-price-prefix,
.sq-price-sep {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.sq-price-input {
  width: 72px;
}

.sq-chips-row {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
  padding-top: 6px;
  border-top: 1px dashed var(--el-border-color-lighter);
}
</style>
