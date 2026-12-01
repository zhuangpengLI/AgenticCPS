<template>
  <div class="default-attribution-banner" :class="{ 'is-compact': compact }">
    <el-alert
      :type="memberInfo?.configured ? 'success' : 'info'"
      :closable="false"
      show-icon
    >
      <template #title>
        <div class="banner-row">
          <span class="banner-text">
            <template v-if="memberInfo?.configured">
              默认归因会员：<b>{{ memberInfo.nickname }}</b>（ID: {{ memberInfo.memberId }}<template v-if="memberInfo.mobile"> · {{ memberInfo.mobile }}</template>），管理端转链将自动归因到该会员；会员端仍按登录会员归因。
            </template>
            <template v-else>
              未设置默认归因会员：当前管理端转链不绑定会员；会员端按登录会员归因。
            </template>
          </span>
          <el-button
            v-if="editable"
            v-hasPermi="['cps:rebate-config:update', 'cps:rebate-asset-policy:update']"
            link
            type="primary"
            size="small"
            class="banner-action"
            @click="openDialog"
          >
            {{ memberInfo?.configured ? '更换默认会员' : '设置默认归因会员' }}
          </el-button>
        </div>
      </template>
    </el-alert>

    <el-dialog
      v-model="dialogVisible"
      title="设置管理端默认归因会员"
      width="500px"
      append-to-body
    >
      <el-alert
        class="mb-14px"
        type="info"
        :closable="false"
        title="设置后，管理后台选品库、返利商品广场、商品详情、返利工具箱、商品返利查询及活动中心转链将默认归因到该会员；会员端始终按登录会员归因。"
      />
      <el-form label-width="110px">
        <el-form-item label="默认归因会员">
          <el-select
            v-model="selectedMemberId"
            filterable
            remote
            reserve-keyword
            clearable
            class="w-full"
            placeholder="输入会员昵称或手机号搜索（清空即取消绑定）"
            :remote-method="searchMembers"
            :loading="memberLoading"
            @visible-change="handleDropdownVisible"
          >
            <el-option
              v-for="item in memberOptions"
              :key="item.id"
              :label="formatMemberLabel(item)"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button v-if="memberInfo?.configured" :loading="saving" @click="handleClear">
          清除默认会员
        </el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import {
  getDefaultAttributionMember,
  saveDefaultAttributionMember,
  type CpsDefaultAttributionMemberVO
} from '@/api/cps/rebate'
import { getUserPage, type UserVO } from '@/api/member/user/index'

const props = withDefaults(
  defineProps<{
    compact?: boolean
    editable?: boolean
  }>(),
  {
    compact: false,
    editable: true
  }
)

const emit = defineEmits<{
  loaded: [value: CpsDefaultAttributionMemberVO]
  updated: [value: CpsDefaultAttributionMemberVO]
}>()

const message = useMessage()
const memberInfo = ref<CpsDefaultAttributionMemberVO>({ configured: false })
const dialogVisible = ref(false)
const saving = ref(false)
const memberLoading = ref(false)
type MemberOption = UserVO & { id: number }
const memberOptions = ref<MemberOption[]>([])
const selectedMemberId = ref<number | undefined>(undefined)

const formatMemberLabel = (item: UserVO) => {
  const parts = [`ID:${item.id}`]
  if (item.nickname) parts.push(item.nickname)
  if (item.mobile) parts.push(item.mobile)
  return parts.join(' / ')
}

const loadDefaultMember = async () => {
  try {
    const data = await getDefaultAttributionMember()
    memberInfo.value = data || { configured: false }
    emit('loaded', memberInfo.value)
  } catch {
    memberInfo.value = { configured: false }
  }
}

const searchMembers = async (keyword = '') => {
  memberLoading.value = true
  try {
    const queryText = keyword.trim()
    const data = await getUserPage({
      pageNo: 1,
      pageSize: 20,
      mobile: /^\d+$/.test(queryText) ? queryText : undefined,
      nickname: queryText && !/^\d+$/.test(queryText) ? queryText : undefined
    })
    memberOptions.value = ((data?.list || []) as UserVO[]).filter(
      (item): item is MemberOption => typeof item.id === 'number'
    )
  } finally {
    memberLoading.value = false
  }
}

const handleDropdownVisible = (visible: boolean) => {
  if (visible && memberOptions.value.length === 0) {
    searchMembers()
  }
}

const openDialog = async () => {
  selectedMemberId.value = memberInfo.value?.memberId
  dialogVisible.value = true
  await searchMembers()
  if (
    memberInfo.value?.configured &&
    memberInfo.value.memberId &&
    !memberOptions.value.some((item) => item.id === memberInfo.value.memberId)
  ) {
    memberOptions.value.unshift({
      id: memberInfo.value.memberId,
      nickname: memberInfo.value.nickname,
      mobile: memberInfo.value.mobile
    })
  }
}

const handleSave = async () => {
  saving.value = true
  try {
    const updated = await saveDefaultAttributionMember(selectedMemberId.value ?? null)
    memberInfo.value = updated || { configured: false }
    emit('updated', memberInfo.value)
    dialogVisible.value = false
    message.success(
      memberInfo.value.configured
        ? `已设置默认归因会员：${memberInfo.value.nickname}`
        : '已清除默认归因会员'
    )
  } finally {
    saving.value = false
  }
}

const handleClear = async () => {
  selectedMemberId.value = undefined
  await handleSave()
}

defineExpose({
  refresh: loadDefaultMember,
  memberInfo
})

onMounted(() => {
  loadDefaultMember()
})
</script>

<style scoped>
.default-attribution-banner {
  margin-bottom: 14px;
}

.default-attribution-banner.is-compact {
  margin-bottom: 12px;
}

.banner-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.banner-text {
  font-size: 13px;
  line-height: 1.5;
}

.banner-action {
  padding: 0;
  font-weight: 600;
}
</style>
