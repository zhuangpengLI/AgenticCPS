<template>
  <div class="dual-workbench">
    <!-- 左栏：推广模板与聊天气泡实时预览区 -->
    <div class="left-pane">
      <div class="pane-header">
        <div class="channel-tabs">
          <button
            v-for="tpl in allTemplates"
            :key="tpl.id"
            type="button"
            class="channel-pill"
            :class="{ active: activeTemplateId === tpl.id }"
            @click="selectTemplate(tpl.id)"
          >
            <span>{{ tpl.name }}</span>
            <el-tag
              v-if="!tpl.isSystem"
              size="small"
              type="warning"
              effect="plain"
              class="ml-4px"
            >
              自定义
            </el-tag>
          </button>
          <el-button size="small" plain type="primary" @click="openCreateTemplateDialog">
            <Icon icon="ep:plus" class="mr-3px" /> 新建自定义模板
          </el-button>
        </div>
        <div class="template-meta-actions">
          <el-button
            v-if="currentTemplate && !currentTemplate.isSystem"
            link
            type="danger"
            size="small"
            @click="handleDeleteCustomTemplate"
          >
            删除模板
          </el-button>
          <el-button link type="primary" size="small" @click="editingSource = !editingSource">
            <Icon icon="ep:edit" class="mr-3px" /> {{ editingSource ? '收起变量编辑' : '编辑模板占位符' }}
          </el-button>
          <el-button link size="small" @click="resetCurrentCopy">重置当前</el-button>
        </div>
      </div>

      <!-- 仿微信/社群聊天气泡式图文预览 -->
      <div class="chat-preview-stage" :class="currentTemplate?.channel || 'wechat'">
        <div class="stage-bar">
          <span class="stage-title">
            <Icon icon="ep:chat-dot-round" class="mr-4px" />
            {{ currentTemplate?.channel === 'qq' ? 'QQ 社群线报预览' : '微信社群气泡预览' }}
          </span>
          <span class="stage-tip">占位符将在转链后自动替换为真实口令/短链</span>
        </div>

        <div class="chat-bubble-row">
          <div class="chat-avatar">推</div>
          <div class="chat-bubble-stack">
            <!-- 上方图片消息气泡 -->
            <div class="bubble-card image-bubble">
              <div class="image-bubble-head">
                <span>配图预览（{{ selectedImages.length }} 张）</span>
                <div class="image-head-actions">
                  <el-button
                    v-if="activePreviewImage"
                    link
                    type="primary"
                    size="small"
                    @click="emit('optimize-image', { url: activePreviewImage, label: '社群推广配图' })"
                  >
                    <Icon icon="ep:magic-stick" class="mr-3px" /> AI 优化此图
                  </el-button>
                  <el-button
                    v-if="activePreviewImage"
                    link
                    size="small"
                    @click="copyImageToClipboard(activePreviewImage)"
                  >
                    <Icon icon="ep:document-copy" class="mr-3px" /> 复制图片
                  </el-button>
                  <el-button link size="small" @click="triggerLocalUpload">
                    <Icon icon="ep:upload" class="mr-3px" /> 添加图片
                  </el-button>
                </div>
              </div>

              <div class="image-stage">
                <el-image
                  v-if="activePreviewImage"
                  :src="activePreviewImage"
                  :preview-src-list="selectedImages"
                  fit="cover"
                  class="active-image"
                />
                <div v-else class="empty-image">请从下方选择或添加配图</div>

                <div class="thumb-strip">
                  <div
                    v-for="img in materialImages"
                    :key="img.id"
                    class="thumb-chip"
                    :class="{
                      selected: selectedImages.includes(img.url),
                      focused: activePreviewImage === img.url
                    }"
                    @click="toggleOrFocusImage(img.url)"
                  >
                    <el-image :src="img.url" fit="cover" class="thumb-img" />
                    <span v-if="img.source === 'ai'" class="ai-dot">AI</span>
                    <button
                      v-if="selectedImages.includes(img.url) && selectedImages.length > 1"
                      type="button"
                      class="remove-dot"
                      title="移出本条配图"
                      @click.stop="removeSelectedImage(img.url)"
                    >
                      ×
                    </button>
                  </div>
                </div>
              </div>
            </div>

            <!-- 下方文案消息气泡 -->
            <div class="bubble-card text-bubble">
              <div class="bubble-text">{{ renderedPreviewText }}</div>
              <div class="bubble-toolbar">
                <el-button size="small" plain @click="copyRenderedText">
                  <Icon icon="ep:document-copy" class="mr-4px" /> 复制文案
                </el-button>
                <el-button
                  size="small"
                  plain
                  type="primary"
                  :loading="aiWriter.generating.value"
                  @click="handleAiRewrite('compact')"
                >
                  <Icon icon="ep:refresh" class="mr-4px" /> AI 重写此段
                </el-button>
                <el-button
                  v-if="currentTemplate && !currentTemplate.isSystem"
                  size="small"
                  plain
                  @click="saveCurrentCustomTemplate"
                >
                  保存模板改动
                </el-button>
              </div>
            </div>
          </div>
        </div>

        <!-- 模板源码与占位符编辑器（可展开） -->
        <div v-if="editingSource" class="source-editor-box">
          <div class="token-bar">
            <span class="token-label">点击插入变量：</span>
            <button
              v-for="item in PLACEHOLDER_TOKENS"
              :key="item.token"
              type="button"
              class="token-chip"
              @click="insertPlaceholder(item.token)"
            >
              {{ item.token }}
            </button>
          </div>
          <el-input
            v-model="draftTemplateText"
            type="textarea"
            :rows="6"
            placeholder="编辑模板文案，支持使用 {商品标题}、{券后价}、{淘口令}、{短链} 等变量"
          />
        </div>
      </div>

      <!-- 底部常驻操作栏 -->
      <div class="sticky-action-bar">
        <div class="adzone-picker">
          <span class="picker-label">推广位(PID)</span>
          <el-select
            :model-value="selectedAdzoneId"
            placeholder="默认推广位"
            clearable
            filterable
            size="default"
            class="adzone-select"
            :loading="adzoneLoading"
            @update:model-value="emit('update:selectedAdzoneId', $event)"
          >
            <el-option
              v-for="item in adzoneOptions"
              :key="item.adzoneId"
              :label="formatAdzoneLabel(item)"
              :value="item.adzoneId"
            />
          </el-select>
        </div>

        <div class="action-buttons">
          <el-tag v-if="linkResult?.linkStatus === 'SUCCESS'" type="success" effect="plain">
            已转链{{ linkResult.tpwd ? ' · 含口令' : '' }}
          </el-tag>
          <el-button
            type="primary"
            size="large"
            class="primary-cta"
            :loading="linkLoading"
            @click="handleTransferAndCopy"
          >
            <Icon icon="ep:connection" class="mr-5px" /> 一键转链并复制
          </el-button>
        </div>
      </div>
    </div>

    <!-- 右栏：社群精选参考素材流 & AI 联动区 -->
    <div class="right-pane">
      <div class="ai-linkage-card">
        <div class="linkage-head">
          <div>
            <div class="linkage-title">AI 社群文案助手</div>
            <div class="linkage-desc">支持流式改写社群线报，或携带完整商品上下文前往 AI 会话精调</div>
          </div>
        </div>
        <div class="linkage-actions">
          <el-button
            type="primary"
            :loading="aiWriter.generating.value"
            @click="handleAiRewrite('urgent')"
          >
            <Icon icon="ep:magic-stick" class="mr-4px" /> AI 一键改写社群文案
          </el-button>
          <el-button v-if="aiWriter.generating.value" type="danger" plain @click="aiWriter.stop()">
            停止生成
          </el-button>
          <el-button type="success" plain @click="handleJumpToAiChat">
            <Icon icon="ep:chat-line-round" class="mr-4px" /> 跳转 AI 会话精调
          </el-button>
        </div>
      </div>

      <div class="reference-panel">
        <div class="reference-head">
          <span class="ref-title">
            精选社群参考素材
            <el-tag size="small" effect="plain" class="ml-6px">{{ referenceList.length }} 条</el-tag>
          </span>
          <span class="ref-sub">点击「一键套用」直接载入左侧气泡</span>
        </div>

        <div class="reference-feed">
          <div v-for="item in referenceList" :key="item.id" class="ref-card">
            <div class="ref-card-top">
              <div class="ref-meta">
                <el-tag size="small" :type="item.fromExternal ? 'warning' : 'primary'" effect="plain">
                  {{ item.tag }}
                </el-tag>
                <span class="ref-name">{{ item.title }}</span>
              </div>
              <div class="ref-ops">
                <el-button link type="primary" size="small" @click="applyReference(item.content)">
                  一键套用
                </el-button>
                <el-button link size="small" @click="copyReference(item.content)">复制</el-button>
              </div>
            </div>
            <div class="ref-content">{{ renderReferencePreview(item.content) }}</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 新建自定义模板弹窗 -->
    <el-dialog v-model="createDialogVisible" title="新建自定义社群模板" width="560px" append-to-body>
      <el-form label-position="top">
        <el-form-item label="模板名称">
          <el-input v-model="newTemplateName" maxlength="20" placeholder="例如：高转化福利群模板" />
        </el-form-item>
        <el-form-item label="模板正文（支持 {商品标题}、{券后价}、{淘口令}、{短链} 等变量）">
          <el-input v-model="newTemplateContent" type="textarea" :rows="7" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmCreateTemplate">保存模板</el-button>
      </template>
    </el-dialog>

    <input
      ref="uploadInputRef"
      type="file"
      accept="image/*"
      class="hidden"
      @change="handleLocalImageUpload"
    />
  </div>
</template>

<script setup lang="ts">
import { useClipboard } from '@vueuse/core'
import type { CpsAdzoneVO } from '@/api/cps/adzone'
import type {
  CpsGoodsExternalHistoryPromotionVO,
  CpsGoodsSquareGoodsVO,
  CpsGoodsSquareLinkRespVO
} from '@/api/cps/goodsSquare'
import { AiWriteTypeEnum } from '@/views/ai/utils/constants'
import {
  buildCommunityReferenceSamples,
  buildGoodsSummaryText,
  loadCustomCommunityTemplates,
  PLACEHOLDER_TOKENS,
  renderPromoTemplate,
  saveCustomCommunityTemplates,
  SYSTEM_COMMUNITY_TEMPLATES,
  type CommunityTemplateItem,
  type PromoMaterialImage
} from './promoTemplates'
import { usePromoAiWriter } from './usePromoAiWriter'

defineOptions({ name: 'CommunityPromoTab' })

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
  'optimize-image': [payload: { url: string; label: string }]
  'add-material': [payload: { url: string; label: string; source: 'upload' }]
  'jump-chat': [payload: { scene: 'cps_community'; sceneLabel: string; prompt: string }]
}>()

const message = useMessage()
const { copy } = useClipboard()
const aiWriter = usePromoAiWriter()

const customTemplates = ref<CommunityTemplateItem[]>(loadCustomCommunityTemplates())
const allTemplates = computed(() => [...SYSTEM_COMMUNITY_TEMPLATES, ...customTemplates.value])
const activeTemplateId = ref(SYSTEM_COMMUNITY_TEMPLATES[0].id)
const editingSource = ref(false)
const draftTemplateText = ref(SYSTEM_COMMUNITY_TEMPLATES[0].template)

const selectedImages = ref<string[]>([])
const activePreviewImage = ref('')
const uploadInputRef = ref<HTMLInputElement>()

const createDialogVisible = ref(false)
const newTemplateName = ref('')
const newTemplateContent = ref('')

const currentTemplate = computed(() =>
  allTemplates.value.find((item) => item.id === activeTemplateId.value)
)

const renderedPreviewText = computed(() =>
  renderPromoTemplate(draftTemplateText.value, props.goods, props.linkResult)
)

const referenceList = computed(() => {
  const fromExternal = (props.externalPromotions || [])
    .filter((item) => Boolean(item.content?.trim()))
    .slice(0, 6)
    .map((item, idx) => ({
      id: `ext_${idx}_${item.date || idx}`,
      tag: '好单库历史线报',
      title: `${item.date || '近期实发'} · 券后 ${item.actualPrice ? `¥${item.actualPrice}` : '-'}`,
      content: `${item.content!.trim()}\n🔑 口令：{淘口令}\n🔗 直达：{短链}`,
      fromExternal: true
    }))

  const builtIn = buildCommunityReferenceSamples(props.goods).map((item) => ({
    ...item,
    fromExternal: false
  }))

  return [...fromExternal, ...builtIn]
})

watch(
  () => props.materialImages,
  (list) => {
    const urls = list.map((item) => item.url)
    selectedImages.value = selectedImages.value.filter((url) => urls.includes(url))
    if (selectedImages.value.length === 0 && urls.length > 0) {
      selectedImages.value = [urls[0]]
    }
    if (!activePreviewImage.value || !selectedImages.value.includes(activePreviewImage.value)) {
      activePreviewImage.value = selectedImages.value[0] || urls[0] || ''
    }
  },
  { immediate: true, deep: true }
)

const selectTemplate = (id: string) => {
  activeTemplateId.value = id
  const found = allTemplates.value.find((item) => item.id === id)
  if (found) {
    draftTemplateText.value = found.template
  }
}

const resetCurrentCopy = () => {
  if (currentTemplate.value) {
    draftTemplateText.value = currentTemplate.value.template
    message.success('已重置为当前模板原文')
  }
}

const insertPlaceholder = (token: string) => {
  draftTemplateText.value = `${draftTemplateText.value}${draftTemplateText.value.endsWith('\n') || !draftTemplateText.value ? '' : ' '}${token}`
}

const toggleOrFocusImage = (url: string) => {
  if (!selectedImages.value.includes(url)) {
    selectedImages.value = [...selectedImages.value, url]
  }
  activePreviewImage.value = url
}

const removeSelectedImage = (url: string) => {
  selectedImages.value = selectedImages.value.filter((item) => item !== url)
  if (activePreviewImage.value === url) {
    activePreviewImage.value = selectedImages.value[0] || ''
  }
}

const replaceImageUrl = (oldUrl: string, newUrl: string) => {
  selectedImages.value = selectedImages.value.map((url) => (url === oldUrl ? newUrl : url))
  if (!selectedImages.value.includes(newUrl)) {
    selectedImages.value = [newUrl, ...selectedImages.value]
  }
  activePreviewImage.value = newUrl
}

const triggerLocalUpload = () => {
  uploadInputRef.value?.click()
}

const handleLocalImageUpload = (event: Event) => {
  const file = (event.target as HTMLInputElement).files?.[0]
  if (!file) return
  const reader = new FileReader()
  reader.onload = () => {
    const dataUrl = String(reader.result || '')
    if (!dataUrl) return
    emit('add-material', { url: dataUrl, label: `本地上传 ${file.name.slice(0, 10)}`, source: 'upload' })
    selectedImages.value = [...selectedImages.value, dataUrl]
    activePreviewImage.value = dataUrl
  }
  reader.readAsDataURL(file)
  ;(event.target as HTMLInputElement).value = ''
}

const copyImageToClipboard = async (url: string) => {
  try {
    const clipboard = navigator.clipboard as Clipboard & {
      write?: (items: ClipboardItem[]) => Promise<void>
    }
    if (clipboard?.write && window.ClipboardItem) {
      const blob = await (await fetch(url)).blob()
      const pngBlob = blob.type === 'image/png' ? blob : blob
      await clipboard.write([new ClipboardItem({ [pngBlob.type]: pngBlob })])
      message.success('图片已复制到剪贴板')
      return
    }
  } catch {
    // fallback to copying URL
  }
  await copy(url)
  message.success('浏览器限制直接写图，已复制图片链接')
}

const copyRenderedText = async () => {
  if (!renderedPreviewText.value) return
  await copy(renderedPreviewText.value)
  message.success('社群推广文案已复制')
}

const handleTransferAndCopy = () => {
  emit('request-link', async (result) => {
    const finalText = renderPromoTemplate(draftTemplateText.value, props.goods, result || props.linkResult)
    await copy(finalText)
    if (result?.linkStatus === 'SUCCESS') {
      message.success('已按当前推广位转链并复制最终社群文案')
    } else {
      message.warning('未获取到新转链结果，已复制当前预览文案')
    }
  })
}

const openCreateTemplateDialog = () => {
  newTemplateName.value = ''
  newTemplateContent.value = draftTemplateText.value
  createDialogVisible.value = true
}

const confirmCreateTemplate = () => {
  const name = newTemplateName.value.trim()
  const content = newTemplateContent.value.trim()
  if (!name || !content) {
    message.warning('请填写模板名称与正文')
    return
  }
  const item: CommunityTemplateItem = {
    id: `custom_${Date.now()}`,
    name,
    channel: 'custom',
    template: content,
    isSystem: false
  }
  customTemplates.value = [...customTemplates.value, item]
  saveCustomCommunityTemplates(customTemplates.value)
  activeTemplateId.value = item.id
  draftTemplateText.value = item.template
  createDialogVisible.value = false
  message.success('自定义社群模板已保存')
}

const saveCurrentCustomTemplate = () => {
  if (!currentTemplate.value || currentTemplate.value.isSystem) return
  customTemplates.value = customTemplates.value.map((item) =>
    item.id === currentTemplate.value!.id ? { ...item, template: draftTemplateText.value } : item
  )
  saveCustomCommunityTemplates(customTemplates.value)
  message.success('自定义模板已更新')
}

const handleDeleteCustomTemplate = () => {
  if (!currentTemplate.value || currentTemplate.value.isSystem) return
  customTemplates.value = customTemplates.value.filter((item) => item.id !== currentTemplate.value!.id)
  saveCustomCommunityTemplates(customTemplates.value)
  selectTemplate(SYSTEM_COMMUNITY_TEMPLATES[0].id)
  message.success('已删除自定义模板')
}

const renderReferencePreview = (content: string) =>
  renderPromoTemplate(content, props.goods, props.linkResult)

const applyReference = (content: string) => {
  draftTemplateText.value = content
  message.success('已套用到左侧预览模板')
}

const copyReference = async (content: string) => {
  await copy(renderReferencePreview(content))
  message.success('参考素材已复制')
}

const handleAiRewrite = async (mode: 'urgent' | 'compact') => {
  if (!props.goods) return
  const styleHint =
    mode === 'urgent'
      ? '适合微信/QQ 购物福利群的高转化线报口吻，突出价格差、优惠券紧迫感与实用卖点，段落清晰带适量 emoji'
      : '精简利落的群主亲测推荐口吻，3-5 行直击痛点与优惠力度'
  const prompt = [
    `请根据以下电商商品信息，改写一段社群推广文案：`,
    buildGoodsSummaryText(props.goods),
    `要求：`,
    `1. ${styleHint}；`,
    `2. 必须在文末原样保留占位符 {淘口令} 与 {短链}，方便系统自动替换为真实推广链接；`,
    `3. 直接输出最终可发送的社群文案，不要输出解释性前后缀。`
  ].join('\n')

  try {
    let streamed = ''
    await aiWriter.run({
      type: AiWriteTypeEnum.REWRITE,
      prompt,
      originalContent: draftTemplateText.value,
      sceneParams: { mode: '改写' },
      onDelta: (_delta, full) => {
        streamed = full
        draftTemplateText.value = full
      }
    })
    if (streamed) {
      if (!streamed.includes('{淘口令}') && !streamed.includes('{短链}')) {
        draftTemplateText.value = `${streamed}\n🔑 复制口令：{淘口令}\n🔗 领券直达：{短链}`
      }
      message.success('AI 社群文案改写完成')
    }
  } catch {
    // error already notified
  }
}

const handleJumpToAiChat = () => {
  const chatPrompt = [
    '请作为资深电商 CPS 社群运营专家，帮我进一步打磨以下商品的微信/QQ 社群推广文案：',
    '',
    buildGoodsSummaryText(props.goods),
    '',
    '当前草稿文案：',
    draftTemplateText.value,
    '',
    '请提供 3 个不同角度的版本（① 破价紧迫线报版 ② 群主真实测评种草版 ③ 深夜/午间轻打扰极简版），并在每个版本末尾保留 {淘口令} 与 {短链} 占位符。'
  ].join('\n')
  emit('jump-chat', {
    scene: 'cps_community',
    sceneLabel: '社群推广文案精调',
    prompt: chatPrompt
  })
}

const formatAdzoneLabel = (item: CpsAdzoneVO) =>
  `${item.adzoneName || item.adzoneId}${item.isDefault === 1 ? ' · 默认' : ''}`

defineExpose({ replaceImageUrl })
</script>

<style scoped>
.dual-workbench {
  display: grid;
  grid-template-columns: minmax(0, 1.18fr) minmax(340px, 0.92fr);
  gap: 18px;
  align-items: start;
}

.left-pane,
.right-pane {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-width: 0;
}

.pane-header {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.channel-tabs {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.channel-pill {
  display: inline-flex;
  align-items: center;
  padding: 6px 12px;
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  cursor: pointer;
  background: #f8fafc;
  border: 1px solid var(--el-border-color);
  border-radius: 999px;
  transition: all 0.16s ease;
}

.channel-pill.active {
  color: var(--el-color-primary);
  background: #eff6ff;
  border-color: var(--el-color-primary);
}

.template-meta-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.chat-preview-stage {
  padding: 14px;
  background: #f3f5f8;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
}

.chat-preview-stage.qq {
  background: #eff6ff;
  border-color: #dbeafe;
}

.stage-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 12px;
  font-size: 12px;
}

.stage-title {
  display: inline-flex;
  align-items: center;
  color: #1f2a44;
  font-weight: 700;
}

.stage-tip {
  color: #64748b;
}

.chat-bubble-row {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.chat-avatar {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  color: #fff;
  font-size: 14px;
  font-weight: 700;
  background: linear-gradient(135deg, #16a34a, #22c55e);
  border-radius: 8px;
}

.chat-preview-stage.qq .chat-avatar {
  background: linear-gradient(135deg, #2563eb, #38bdf8);
}

.chat-bubble-stack {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 10px;
  min-width: 0;
}

.bubble-card {
  padding: 12px 14px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 10px;
  box-shadow: 0 2px 6px rgb(15 23 42 / 4%);
}

.image-bubble-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 10px;
  color: #475569;
  font-size: 12px;
  font-weight: 600;
}

.image-head-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
}

.image-stage {
  display: flex;
  gap: 12px;
  align-items: flex-start;
}

.active-image,
.empty-image {
  flex-shrink: 0;
  width: 148px;
  height: 148px;
  overflow: hidden;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.empty-image {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 12px;
  color: #94a3b8;
  font-size: 12px;
  text-align: center;
}

.thumb-strip {
  display: flex;
  flex: 1;
  flex-wrap: wrap;
  gap: 8px;
}

.thumb-chip {
  position: relative;
  width: 60px;
  height: 60px;
  overflow: hidden;
  cursor: pointer;
  border: 2px solid transparent;
  border-radius: 6px;
  opacity: 0.72;
  transition: all 0.16s ease;
}

.thumb-chip.selected {
  opacity: 1;
  border-color: #93c5fd;
}

.thumb-chip.focused {
  opacity: 1;
  border-color: var(--el-color-primary);
}

.thumb-img {
  width: 100%;
  height: 100%;
}

.ai-dot {
  position: absolute;
  bottom: 2px;
  left: 2px;
  padding: 0 4px;
  color: #fff;
  font-size: 10px;
  font-weight: 700;
  line-height: 14px;
  background: rgb(124 58 237 / 88%);
  border-radius: 4px;
}

.remove-dot {
  position: absolute;
  top: 2px;
  right: 2px;
  width: 16px;
  height: 16px;
  padding: 0;
  color: #fff;
  font-size: 12px;
  line-height: 14px;
  cursor: pointer;
  background: rgb(15 23 42 / 72%);
  border: 0;
  border-radius: 999px;
}

.bubble-text {
  color: #1e293b;
  font-size: 13.5px;
  line-height: 23px;
  white-space: pre-wrap;
  word-break: break-word;
}

.bubble-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px dashed #e2e8f0;
}

.source-editor-box {
  margin-top: 12px;
  padding: 12px;
  background: #fff;
  border: 1px solid #dbeafe;
  border-radius: 8px;
}

.token-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin-bottom: 8px;
}

.token-label {
  color: #64748b;
  font-size: 12px;
}

.token-chip {
  padding: 2px 8px;
  color: #2563eb;
  font-size: 11px;
  cursor: pointer;
  background: #eff6ff;
  border: 1px solid #bfdbfe;
  border-radius: 999px;
}

.token-chip:hover {
  background: #dbeafe;
}

.sticky-action-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 14px;
  background: linear-gradient(90deg, #fff7ed 0%, #fff 55%, #eff6ff 100%);
  border: 1px solid #fed7aa;
  border-radius: 10px;
}

.adzone-picker {
  display: flex;
  flex: 1;
  align-items: center;
  gap: 8px;
  min-width: 220px;
}

.picker-label {
  flex-shrink: 0;
  color: #475569;
  font-size: 12px;
  font-weight: 700;
}

.adzone-select {
  width: 100%;
  max-width: 280px;
}

.action-buttons {
  display: flex;
  align-items: center;
  gap: 10px;
}

.primary-cta {
  font-weight: 700;
  box-shadow: 0 6px 14px rgb(37 99 235 / 18%);
}

.ai-linkage-card {
  padding: 14px;
  background: linear-gradient(135deg, #eef2ff 0%, #f0f9ff 100%);
  border: 1px solid #c7d2fe;
  border-radius: 10px;
}

.linkage-title {
  color: #1e3a8a;
  font-size: 14px;
  font-weight: 700;
}

.linkage-desc {
  margin-top: 3px;
  color: #475569;
  font-size: 12px;
  line-height: 18px;
}

.linkage-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
}

.reference-panel {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 14px;
  background: #f8fafc;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 10px;
}

.reference-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.ref-title {
  color: #1f2a44;
  font-size: 14px;
  font-weight: 700;
}

.ref-sub {
  color: #64748b;
  font-size: 12px;
}

.reference-feed {
  display: flex;
  flex-direction: column;
  gap: 10px;
  max-height: 520px;
  overflow-y: auto;
  padding-right: 2px;
}

.ref-card {
  padding: 12px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.ref-card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 8px;
}

.ref-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}

.ref-name {
  overflow: hidden;
  color: #334155;
  font-size: 12px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ref-ops {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  gap: 4px;
}

.ref-content {
  color: #475569;
  font-size: 12.5px;
  line-height: 20px;
  white-space: pre-wrap;
  word-break: break-word;
}

@media (max-width: 1120px) {
  .dual-workbench {
    grid-template-columns: 1fr;
  }
}
</style>
