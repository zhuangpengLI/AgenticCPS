<template>
  <div class="goods-card">
    <button type="button" class="goods-image detail-entry" @click="emit('open-detail', item)">
      <el-image v-if="item.mainPic" :src="item.mainPic" fit="cover" lazy />
      <div v-else class="goods-image-placeholder">{{ platformLabel(item.platformCode) }}</div>
      <div class="image-tags">
        <el-tag size="small" type="danger" effect="dark">{{ platformLabel(item.platformCode) }}</el-tag>
        <el-tag v-if="item.rankTag" size="small" type="warning" effect="dark">{{ item.rankTag }}</el-tag>
      </div>
    </button>

    <div class="goods-body">
      <div class="goods-title" :title="item.title" @click="emit('open-detail', item)">
        {{ item.title || '-' }}
      </div>
      <div v-if="item.sellingPoint" class="selling-point" :title="item.sellingPoint">
        {{ item.sellingPoint }}
      </div>

      <div class="tag-row">
        <el-tag v-if="item.activityTag" size="small" type="success" effect="plain">
          {{ item.activityTag }}
        </el-tag>
        <el-tag v-if="item.categoryName" size="small" effect="plain">{{ item.categoryName }}</el-tag>
        <el-tag v-if="item.source" size="small" effect="plain" type="info">{{ item.source }}</el-tag>
      </div>

      <div class="price-row">
        <div>
          <div class="meta-label">券后价</div>
          <div class="price-main">{{ formatMoney(item.actualPrice) }}</div>
        </div>
        <div class="text-right">
          <div class="meta-label">预估佣金</div>
          <div class="commission-main">{{ formatMoney(item.commissionAmount) }}</div>
        </div>
      </div>

      <div class="metrics-grid">
        <div>
          <span>券</span>
          <b>{{ formatMoney(item.couponPrice) }}</b>
        </div>
        <div>
          <span>佣金率</span>
          <b>{{ formatPercent(item.commissionRate) }}</b>
        </div>
        <div>
          <span>销量</span>
          <b>{{ formatCount(item.monthSales) }}</b>
        </div>
        <div>
          <span>供应商</span>
          <b>{{ vendorLabel(effectiveVendorCode) }}</b>
        </div>
      </div>

      <div class="shop-line" :title="item.shopName || item.brandName || '未知店铺'">
        <Icon icon="ep:shop" />
        <span>{{ item.shopName || item.brandName || '未知店铺' }}</span>
      </div>
      <div v-if="item.couponEndTime" class="coupon-time">券有效期至 {{ item.couponEndTime }}</div>

      <div class="card-actions">
        <el-tooltip content="打开原始链接" placement="top">
          <el-button size="small" :disabled="!item.itemLink" @click="emit('open-origin', item.itemLink)">
            <Icon icon="ep:link" />
          </el-button>
        </el-tooltip>
        <el-tooltip
          :content="canGenerateLink ? '生成推广链接' : '当前指定供应商不支持直接转链，请切回自动路由或更换供应商'"
          placement="top"
        >
          <el-button
            size="small"
            type="primary"
            class="flex-1"
            :disabled="!canGenerateLink"
            @click="emit('open-link', item)"
          >
            <Icon icon="ep:connection" class="mr-4px" /> 转链
          </el-button>
        </el-tooltip>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { CpsGoodsSquareGoodsVO } from '@/api/cps/goodsSquare'

defineProps<{
  item: CpsGoodsSquareGoodsVO
  effectiveVendorCode?: string
  canGenerateLink: boolean
  platformLabel: (code?: string) => string
  vendorLabel: (code?: string) => string
}>()

const emit = defineEmits<{
  (e: 'open-detail', item: CpsGoodsSquareGoodsVO): void
  (e: 'open-origin', url?: string): void
  (e: 'open-link', item: CpsGoodsSquareGoodsVO): void
}>()

const formatMoney = (value?: number) => {
  if (value === undefined || value === null || Number.isNaN(Number(value))) return '-'
  return `¥${Number(value).toFixed(2)}`
}

const formatPercent = (value?: number) => {
  if (value === undefined || value === null || Number.isNaN(Number(value))) return '-'
  return `${Number(value).toFixed(1)}%`
}

const formatCount = (value?: number) => {
  if (value === undefined || value === null || Number.isNaN(Number(value))) return '-'
  const num = Number(value)
  return num >= 10000 ? `${(num / 10000).toFixed(1)}万` : String(num)
}
</script>

<style scoped lang="scss">
.goods-card {
  display: flex;
  flex-direction: column;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 10px;
  overflow: hidden;
  background: var(--el-bg-color);
  transition: transform 0.16s ease, box-shadow 0.16s ease, border-color 0.16s ease;

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 8px 20px rgba(15, 23, 42, 0.08);
    border-color: var(--el-color-primary-light-7);
  }
}

.goods-image {
  position: relative;
  width: 100%;
  aspect-ratio: 1 / 1;
  padding: 0;
  border: none;
  background: var(--el-fill-color-light);
  cursor: pointer;
  overflow: hidden;

  :deep(.el-image) {
    width: 100%;
    height: 100%;
  }
}

.goods-image-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--el-text-color-placeholder);
  font-size: 13px;
}

.image-tags {
  position: absolute;
  top: 8px;
  left: 8px;
  display: flex;
  gap: 4px;
}

.goods-body {
  padding: 10px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  flex: 1;
}

.goods-title {
  font-size: 13px;
  font-weight: 600;
  line-height: 1.4;
  color: var(--el-text-color-primary);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 36px;
  cursor: pointer;

  &:hover {
    color: var(--el-color-primary);
  }
}

.selling-point {
  font-size: 11px;
  color: var(--el-text-color-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  min-height: 22px;
}

.price-row {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  padding-top: 2px;
}

.meta-label {
  font-size: 11px;
  color: var(--el-text-color-placeholder);
}

.price-main {
  font-size: 17px;
  font-weight: 700;
  color: var(--el-color-danger);
  line-height: 1.2;
}

.commission-main {
  font-size: 14px;
  font-weight: 700;
  color: var(--el-color-success-dark-2);
  line-height: 1.2;
}

.metrics-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 4px 8px;
  padding: 6px 8px;
  border-radius: 6px;
  background: var(--el-fill-color-lighter);
  font-size: 11px;

  > div {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 4px;
  }

  span {
    color: var(--el-text-color-secondary);
  }

  b {
    color: var(--el-text-color-primary);
    font-weight: 600;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.shop-line {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  color: var(--el-text-color-secondary);

  span {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.coupon-time {
  font-size: 11px;
  color: var(--el-text-color-placeholder);
}

.card-actions {
  margin-top: auto;
  padding-top: 6px;
  display: flex;
  align-items: center;
  gap: 6px;
}
</style>
