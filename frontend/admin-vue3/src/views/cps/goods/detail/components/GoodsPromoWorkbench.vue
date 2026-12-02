<template>
  <section class="promo-workbench-shell">
    <div class="workbench-header">
      <div class="header-left">
        <div class="section-title">一站式推广工作台</div>
        <el-tag type="primary" effect="light" size="small">多渠道模板 · AI 联动 · 商品图优化</el-tag>
      </div>
      <div class="header-right">
        <el-tag v-if="linkResult?.attributedMemberId" type="success" effect="plain" size="small">
          归因会员：{{ linkResult.attributedMemberNickname || `ID:${linkResult.attributedMemberId}` }}
        </el-tag>
        <el-button size="small" plain @click="emit('open-link-dialog')">
          <Icon icon="ep:link" class="mr-4px" /> 查看完整转链结果
        </el-button>
      </div>
    </div>

    <el-tabs v-model="activeTab" class="workbench-tabs">
      <el-tab-pane name="community">
        <template #label>
          <span class="tab-label">
            <Icon icon="ep:chat-dot-round" class="mr-5px" /> 社群推广
          </span>
        </template>
        <CommunityPromoTab
          ref="communityRef"
          :goods="goods"
          :material-images="materialImages"
          :external-promotions="externalPromotions"
          :adzone-options="adzoneOptions"
          :adzone-loading="adzoneLoading"
          :selected-adzone-id="selectedAdzoneId"
          :link-result="linkResult"
          :link-loading="linkLoading"
          @update:selected-adzone-id="emit('update:selectedAdzoneId', $event)"
          @request-link="emit('request-link', $event)"
          @optimize-image="openImageOptimizeDialog"
          @add-material="emit('add-material', $event)"
          @jump-chat="handleJumpToAiChat"
        />
      </el-tab-pane>

      <el-tab-pane name="moments">
        <template #label>
          <span class="tab-label">
            <Icon icon="ep:picture-rounded" class="mr-5px" /> 朋友圈推广
          </span>
        </template>
        <MomentsPromoTab
          ref="momentsRef"
          :goods="goods"
          :material-images="materialImages"
          :adzone-options="adzoneOptions"
          :adzone-loading="adzoneLoading"
          :selected-adzone-id="selectedAdzoneId"
          :link-result="linkResult"
          :link-loading="linkLoading"
          @update:selected-adzone-id="emit('update:selectedAdzoneId', $event)"
          @request-link="emit('request-link', $event)"
          @optimize-image="openImageOptimizeDialog"
          @add-material="emit('add-material', $event)"
          @jump-chat="handleJumpToAiChat"
        />
      </el-tab-pane>

      <el-tab-pane name="poster">
        <template #label>
          <span class="tab-label">
            <Icon icon="ep:postcard" class="mr-5px" /> 海报推广
          </span>
        </template>
        <PosterPromoTab
          ref="posterRef"
          :goods="goods"
          :material-images="materialImages"
          :adzone-options="adzoneOptions"
          :adzone-loading="adzoneLoading"
          :selected-adzone-id="selectedAdzoneId"
          :link-result="linkResult"
          :link-loading="linkLoading"
          @update:selected-adzone-id="emit('update:selectedAdzoneId', $event)"
          @request-link="emit('request-link', $event)"
          @optimize-image="openImageOptimizeDialog"
          @add-material="emit('add-material', $event)"
          @jump-chat="handleJumpToAiChat"
        />
      </el-tab-pane>

      <el-tab-pane name="short_video">
        <template #label>
          <span class="tab-label">
            <Icon icon="ep:video-camera" class="mr-5px" /> 短视频推广
            <el-tag size="small" type="danger" effect="dark" class="ml-6px">AI</el-tag>
          </span>
        </template>
        <ShortVideoPromoTab
          ref="shortVideoRef"
          :goods="goods"
          :material-images="materialImages"
          @optimize-image="openImageOptimizeDialog"
          @jump-chat="handleJumpToAiChat"
        />
      </el-tab-pane>
    </el-tabs>

    <GoodsImageAiOptimizeDialog
      ref="optimizeDialogRef"
      :goods="goods"
      @replace="handleImageReplaced"
      @save-material="handleSaveAiMaterial"
    />
  </section>
</template>

<script setup lang="ts">
import type { CpsAdzoneVO } from '@/api/cps/adzone'
import type {
  CpsGoodsExternalHistoryPromotionVO,
  CpsGoodsSquareGoodsVO,
  CpsGoodsSquareLinkRespVO
} from '@/api/cps/goodsSquare'
import { saveAiHandoffDraft, type AiHandoffScene } from '@/utils/aiHandoffDraft'
import CommunityPromoTab from './CommunityPromoTab.vue'
import MomentsPromoTab from './MomentsPromoTab.vue'
import PosterPromoTab from './PosterPromoTab.vue'
import ShortVideoPromoTab from './ShortVideoPromoTab.vue'
import GoodsImageAiOptimizeDialog from './GoodsImageAiOptimizeDialog.vue'
import type { PromoMaterialImage } from './promoTemplates'

defineOptions({ name: 'GoodsPromoWorkbench' })

const props = defineProps<{
  goods?: CpsGoodsSquareGoodsVO
  materialImages: PromoMaterialImage[]
  externalPromotions: CpsGoodsExternalHistoryPromotionVO[]
  adzoneOptions: CpsAdzoneVO[]
  adzoneLoading: boolean
  selectedAdzoneId?: string
  linkResult?: CpsGoodsSquareLinkRespVO
  linkLoading: boolean
}>()

const emit = defineEmits<{
  'update:selectedAdzoneId': [value: string | undefined]
  'request-link': [callback?: (result?: CpsGoodsSquareLinkRespVO) => void]
  'open-link-dialog': []
  'add-material': [payload: { url: string; label: string; source: 'ai' | 'upload'; presetLabel?: string }]
}>()

const router = useRouter()
const activeTab = ref<'community' | 'moments' | 'poster' | 'short_video'>('community')

const communityRef = ref<InstanceType<typeof CommunityPromoTab>>()
const momentsRef = ref<InstanceType<typeof MomentsPromoTab>>()
const posterRef = ref<InstanceType<typeof PosterPromoTab>>()
const shortVideoRef = ref<InstanceType<typeof ShortVideoPromoTab>>()
const optimizeDialogRef = ref<InstanceType<typeof GoodsImageAiOptimizeDialog>>()

const openImageOptimizeDialog = (payload: { url: string; label: string; presetCode?: string }) => {
  optimizeDialogRef.value?.open(payload.url, payload.label, payload.presetCode)
}

const handleSaveAiMaterial = (payload: { resultUrl: string; presetLabel: string }) => {
  emit('add-material', {
    url: payload.resultUrl,
    label: `AI·${payload.presetLabel}`,
    source: 'ai',
    presetLabel: payload.presetLabel
  })
}

const handleImageReplaced = (payload: {
  sourceUrl: string
  resultUrl: string
  presetLabel: string
}) => {
  handleSaveAiMaterial({ resultUrl: payload.resultUrl, presetLabel: payload.presetLabel })
  if (activeTab.value === 'community') {
    communityRef.value?.replaceImageUrl(payload.sourceUrl, payload.resultUrl)
  } else if (activeTab.value === 'moments') {
    momentsRef.value?.replaceImageUrl(payload.sourceUrl, payload.resultUrl)
  } else if (activeTab.value === 'poster') {
    posterRef.value?.replaceImageUrl(payload.sourceUrl, payload.resultUrl)
  } else {
    shortVideoRef.value?.replaceImageUrl(payload.sourceUrl, payload.resultUrl)
  }
}

const handleJumpToAiChat = (payload: {
  scene: AiHandoffScene
  sceneLabel: string
  prompt: string
}) => {
  const g = props.goods
  const draftKey = saveAiHandoffDraft({
    target: 'chat',
    scene: payload.scene,
    sceneLabel: payload.sceneLabel,
    prompt: payload.prompt,
    goodsSummary: g
      ? {
          goodsId: g.goodsId,
          platformCode: g.platformCode,
          vendorCode: g.vendorCode,
          title: g.title,
          actualPrice: g.actualPrice,
          originalPrice: g.originalPrice,
          couponPrice: g.couponPrice,
          commissionRate: g.commissionRate,
          commissionAmount: g.commissionAmount,
          monthSales: g.monthSales,
          shopName: g.shopName,
          sellingPoint: g.sellingPoint,
          mainPic: g.mainPic
        }
      : undefined
  })
  router.push({
    path: '/ai/chat',
    query: { draftKey, scene: payload.scene }
  })
}

defineExpose({ openImageOptimizeDialog })
</script>

<style scoped>
.promo-workbench-shell {
  padding: 18px;
  background: rgb(255 255 255 / 95%);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 10px;
}

.workbench-header {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 10px;
}

.header-left,
.header-right {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.section-title {
  color: #1f2a44;
  font-size: 16px;
  font-weight: 800;
}

.tab-label {
  display: inline-flex;
  align-items: center;
  font-weight: 600;
}

.workbench-tabs :deep(.el-tabs__header) {
  margin-bottom: 16px;
}
</style>
