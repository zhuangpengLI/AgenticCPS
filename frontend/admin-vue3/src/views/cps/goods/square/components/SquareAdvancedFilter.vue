<template>
  <el-collapse-transition>
    <div v-show="visible" class="sq-adv-panel" data-testid="advanced-filter-panel">
      <div class="sq-adv-grid">
        <!-- 分组 1：价格与优惠券 -->
        <div v-if="hasPriceOrCouponGroup" class="sq-adv-group">
          <div class="sq-adv-group-title">价格与优惠券</div>
          <div class="sq-adv-fields">
            <div v-if="canUseFilter('priceLowerLimit') || canUseFilter('priceUpperLimit')" class="sq-adv-field">
              <label>
                券后价 (¥)
                <span v-if="isPageLocalFilter('priceLowerLimit')" class="sq-local-tag">当前页</span>
              </label>
              <div class="sq-range-pair">
                <el-input-number
                  v-model="params.priceLowerLimit"
                  :min="0"
                  :precision="2"
                  :controls="false"
                  size="small"
                  placeholder="最低"
                />
                <span>-</span>
                <el-input-number
                  v-model="params.priceUpperLimit"
                  :min="0"
                  :precision="2"
                  :controls="false"
                  size="small"
                  placeholder="最高"
                />
              </div>
            </div>
            <div v-if="canUseFilter('couponAmountMin') || canUseFilter('couponPriceUpperLimit')" class="sq-adv-field">
              <label>券面额 (¥)</label>
              <div class="sq-range-pair">
                <el-input-number
                  v-if="canUseFilter('couponAmountMin')"
                  v-model="params.couponAmountMin"
                  :min="0"
                  :precision="2"
                  :controls="false"
                  size="small"
                  placeholder="最低券额"
                />
                <span v-if="canUseFilter('couponAmountMin') && canUseFilter('couponPriceUpperLimit')">-</span>
                <el-input-number
                  v-if="canUseFilter('couponPriceUpperLimit')"
                  v-model="params.couponPriceUpperLimit"
                  :min="0"
                  :precision="2"
                  :controls="false"
                  size="small"
                  placeholder="最高券额"
                />
              </div>
            </div>
            <div v-if="canUseFilter('couponExpireDays')" class="sq-adv-field">
              <label>券到期天数 ≤</label>
              <el-input-number
                v-model="params.couponExpireDays"
                :min="1"
                :precision="0"
                :controls="false"
                size="small"
                placeholder="天数"
                class="w-full"
              />
            </div>
          </div>
        </div>

        <!-- 分组 2：佣金与销量 -->
        <div v-if="hasCommissionGroup" class="sq-adv-group">
          <div class="sq-adv-group-title">佣金与销量</div>
          <div class="sq-adv-fields">
            <div v-if="canUseFilter('minCommissionRate')" class="sq-adv-field">
              <label>
                最低佣金率 (%)
                <span v-if="isPageLocalFilter('minCommissionRate')" class="sq-local-tag">当前页过滤</span>
              </label>
              <el-input-number
                v-model="params.minCommissionRate"
                :min="0"
                :max="90"
                :precision="1"
                :controls="false"
                size="small"
                placeholder="如 15"
                class="w-full"
              />
            </div>
            <div v-if="canUseFilter('minCommissionAmount')" class="sq-adv-field">
              <label>
                最低预估佣金 (¥)
                <span v-if="isPageLocalFilter('minCommissionAmount')" class="sq-local-tag">当前页过滤</span>
              </label>
              <el-input-number
                v-model="params.minCommissionAmount"
                :min="0"
                :precision="2"
                :controls="false"
                size="small"
                placeholder="如 5"
                class="w-full"
              />
            </div>
            <div v-if="canUseFilter('minMonthSales')" class="sq-adv-field">
              <label>最低月销</label>
              <el-input-number
                v-model="params.minMonthSales"
                :min="0"
                :precision="0"
                :controls="false"
                size="small"
                placeholder="如 1000"
                class="w-full"
              />
            </div>
            <div v-if="canUseFilter('hotRankMin')" class="sq-adv-field">
              <label>热销排名 ≥</label>
              <el-input-number
                v-model="params.hotRankMin"
                :min="1"
                :precision="0"
                :controls="false"
                size="small"
                placeholder="排名阈值"
                class="w-full"
              />
            </div>
          </div>
        </div>

        <!-- 分组 3：店铺与商品属性（标签多选替代杂乱 switch 墙） -->
        <div v-if="canUseFilter('shopType') || availablePropertyTags.length > 0" class="sq-adv-group sq-adv-wide">
          <div class="sq-adv-group-title">店铺与商品属性</div>
          <div class="sq-adv-prop-body">
            <el-select
              v-if="canUseFilter('shopType')"
              v-model="params.shopType"
              clearable
              size="small"
              placeholder="店铺类型"
              class="sq-shop-select"
              @change="emit('apply')"
            >
              <el-option label="淘宝店铺" value="taobao" />
              <el-option label="天猫店铺" value="tmall" />
              <el-option label="天猫超市" value="tchaoshi" />
              <el-option label="金牌卖家" value="gold" />
            </el-select>

            <div v-if="availablePropertyTags.length > 0" class="sq-prop-tags">
              <button
                v-for="tag in availablePropertyTags"
                :key="String(tag.key)"
                type="button"
                class="sq-prop-pill"
                :class="{ 'is-active': Boolean((params as Record<string, any>)[tag.key]) }"
                :data-testid="`prop-tag-${String(tag.key)}`"
                @click="togglePropTag(tag.key)"
              >
                {{ tag.label }}
              </button>
            </div>
          </div>
        </div>

        <!-- 分组 4：商品表现 -->
        <div v-if="canUseFilter('goodsPerformance')" class="sq-adv-group">
          <div class="sq-adv-group-title">商品表现</div>
          <div class="sq-prop-tags">
            <button
              v-for="item in PERFORMANCE_OPTIONS"
              :key="item.value"
              type="button"
              class="sq-prop-pill"
              :class="{ 'is-active': params.goodsPerformance === item.value }"
              @click="togglePerformance(item.value)"
            >
              {{ item.label }}
            </button>
          </div>
        </div>
      </div>

      <div class="sq-adv-footer">
        <span class="sq-adv-note">
          仅展示当前平台与供应商真实支持的筛选条件；标注「当前页过滤」的字段仅对当前返回页生效。
        </span>
        <div class="sq-adv-footer-actions">
          <el-button size="small" @click="emit('clear-advanced')">清空高级条件</el-button>
          <el-button size="small" type="primary" @click="emit('apply')">应用筛选</el-button>
        </div>
      </div>
    </div>
  </el-collapse-transition>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { CpsGoodsSquareSearchReqVO } from '@/api/cps/goodsSquare'

const props = defineProps<{
  visible: boolean
  params: CpsGoodsSquareSearchReqVO
  canUseFilter: (key: string) => boolean
  isPageLocalFilter: (key: string) => boolean
  availablePropertyTags: Array<{ key: keyof CpsGoodsSquareSearchReqVO; label: string }>
}>()

const emit = defineEmits<{
  (e: 'apply'): void
  (e: 'clear-advanced'): void
}>()

const PERFORMANCE_OPTIONS = [
  { value: 'daily', label: '今日热销' },
  { value: 'two_hours', label: '近2小时热销' },
  { value: 'coupon', label: '高领券量' },
  { value: 'new', label: '最新上架' }
]

const hasPriceOrCouponGroup = computed(
  () =>
    props.canUseFilter('priceLowerLimit') ||
    props.canUseFilter('priceUpperLimit') ||
    props.canUseFilter('couponAmountMin') ||
    props.canUseFilter('couponPriceUpperLimit') ||
    props.canUseFilter('couponExpireDays')
)

const hasCommissionGroup = computed(
  () =>
    props.canUseFilter('minCommissionRate') ||
    props.canUseFilter('minCommissionAmount') ||
    props.canUseFilter('minMonthSales') ||
    props.canUseFilter('hotRankMin')
)

const togglePropTag = (key: keyof CpsGoodsSquareSearchReqVO) => {
  const target = props.params as Record<string, any>
  target[key] = target[key] ? undefined : true
  emit('apply')
}

const togglePerformance = (value: string) => {
  props.params.goodsPerformance = props.params.goodsPerformance === value ? undefined : value
  emit('apply')
}
</script>

<style scoped lang="scss">
.sq-adv-panel {
  margin-top: 8px;
  padding: 12px 14px;
  border-radius: 8px;
  border: 1px solid var(--el-border-color-light);
  background: var(--el-fill-color-blank);
  box-shadow: 0 4px 14px rgba(15, 23, 42, 0.04);
}

.sq-adv-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 12px 16px;
}

.sq-adv-wide {
  grid-column: span 2;

  @media (max-width: 960px) {
    grid-column: span 1;
  }
}

.sq-adv-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.sq-adv-group-title {
  font-size: 12px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.sq-adv-fields {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.sq-adv-field {
  display: flex;
  flex-direction: column;
  gap: 4px;

  label {
    font-size: 11px;
    color: var(--el-text-color-secondary);
    display: inline-flex;
    align-items: center;
    gap: 4px;
  }
}

.sq-local-tag {
  font-size: 10px;
  padding: 0 4px;
  border-radius: 3px;
  background: var(--el-color-warning-light-9);
  color: var(--el-color-warning-dark-2);
}

.sq-range-pair {
  display: flex;
  align-items: center;
  gap: 4px;

  :deep(.el-input-number) {
    flex: 1;
    width: auto;
  }
}

.sq-adv-prop-body {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  flex-wrap: wrap;
}

.sq-shop-select {
  width: 120px;
  flex-shrink: 0;
}

.sq-prop-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.sq-prop-pill {
  border: 1px solid var(--el-border-color);
  background: var(--el-bg-color);
  color: var(--el-text-color-regular);
  font-size: 12px;
  padding: 3px 10px;
  border-radius: 999px;
  cursor: pointer;
  transition: all 0.14s ease;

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

.sq-adv-footer {
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px solid var(--el-border-color-extra-light);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
}

.sq-adv-note {
  font-size: 11px;
  color: var(--el-text-color-placeholder);
}

.sq-adv-footer-actions {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}
</style>
