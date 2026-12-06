<template>
  <el-drawer
    v-model="visible"
    :size="'min(1080px, 96vw)'"
    destroy-on-close
    :close-on-click-modal="false"
    class="cpx-onboarding-drawer"
  >
    <template #header>
      <div class="flex flex-wrap items-center justify-between gap-12px pr-12px">
        <div class="min-w-0">
          <div class="flex flex-wrap items-center gap-8px">
            <span class="text-17px font-600 text-gray-900">
              {{
                formData.id
                  ? `API 供应商接入引导 · ${formData.platformName || formData.platformCode}`
                  : `新建接入引导 · ${guide.vendorName || '选择 API 供应商'}`
              }}
            </span>
            <el-tag v-if="guide.vendorType" :type="vendorTypeMeta.tagType" size="small">
              {{ vendorTypeMeta.label }}
            </el-tag>
            <el-tag v-if="activeVendorGuide?.estimatedTime" size="small" type="info" effect="plain">
              预计 {{ activeVendorGuide.estimatedTime }}
            </el-tag>
            <el-tag :type="formData.status === 1 ? 'success' : 'info'" size="small" effect="plain">
              {{ formData.status === 1 ? '已启用' : '引导中 / 草稿' }}
            </el-tag>
          </div>
          <div class="mt-4px text-12px text-gray-500">
            按指引完成账号资料、权限申请、官方授权、PID 申请与 API 白名单，直达「平台配置中心」快速录入测试
          </div>
        </div>
        <div class="flex items-center gap-12px">
          <div class="w-145px">
            <div class="mb-2px flex justify-between text-12px text-gray-500">
              <span>准备进度</span>
              <span class="font-600 text-gray-800">{{ liveReadinessPercent }}%</span>
            </div>
            <el-progress
              :percentage="liveReadinessPercent"
              :stroke-width="6"
              :show-text="false"
              :status="liveReadinessPercent === 100 ? 'success' : undefined"
            />
          </div>
          <el-button :loading="savingDraft" @click="handleSave(false)">保存进度</el-button>
        </div>
      </div>
    </template>

    <!-- 极简 3 步导航 -->
    <div class="mb-18px rounded-8px border border-gray-200 bg-gray-50 px-16px py-12px">
      <el-steps :active="activeStep" align-center finish-status="success">
        <el-step
          v-for="step in ONBOARDING_ROADMAP_STEPS"
          :key="step.index"
          :title="step.title"
          class="cursor-pointer"
          @click="goToStep(step.index)"
        />
      </el-steps>
    </div>

    <!-- Step 0: 选定 API 供应商与目标下游平台（预设模板零手填） -->
    <div v-show="activeStep === 0" data-testid="wizard-step-0" class="space-y-16px">
      <div v-if="vendorGuides.length > 0">
        <div class="mb-8px flex flex-wrap items-center justify-between gap-8px">
          <span class="text-13px font-600 text-gray-800">1. 选择要接入的 API 供应商</span>
          <span class="text-12px text-gray-400">
            切换供应商会自动套用对应接入模板、资料清单、PID 指引与白名单规范
          </span>
        </div>
        <div class="flex flex-wrap gap-8px">
          <el-button
            v-for="vg in vendorGuides"
            :key="vg.vendorCode"
            size="small"
            :data-testid="`wizard-pick-vendor-${vg.vendorCode}`"
            :type="guide.vendorCode === vg.vendorCode ? 'primary' : 'default'"
            :plain="guide.vendorCode !== vg.vendorCode"
            @click="applyVendorGuide(vg)"
          >
            {{ vg.vendorName }}
            <span class="ml-4px opacity-75">
              ({{ vg.vendorType === 'aggregator' ? '聚合' : vg.vendorType === 'official' ? '官方' : '自定义' }})
            </span>
          </el-button>
        </div>
      </div>

      <!-- 目标下游平台勾选 -->
      <div
        v-if="activeVendorGuide && activeVendorGuide.supportedPlatforms.length > 0"
        class="rounded-8px border border-blue-100 bg-blue-50/50 p-14px"
      >
        <div class="mb-8px flex flex-wrap items-center justify-between gap-8px">
          <div>
            <span class="text-13px font-600 text-gray-800">2. 勾选本次计划开通的下游平台</span>
            <span class="ml-8px text-12px text-gray-500">
              后续授权指引、备案文案与 PID 申请教程将按所选平台自动精简
            </span>
          </div>
          <div class="flex flex-wrap gap-4px">
            <el-tag v-for="cap in activeVendorGuide.capabilities" :key="cap" size="small" effect="plain">
              {{ cap }}
            </el-tag>
          </div>
        </div>
        <el-checkbox-group
          v-model="guide.targetPlatformCodes"
          class="flex flex-wrap gap-8px"
          data-testid="target-platforms-group"
        >
          <el-checkbox
            v-for="sp in activeVendorGuide.supportedPlatforms"
            :key="sp.platformCode"
            :value="sp.platformCode"
            :data-testid="`target-platform-${sp.platformCode}`"
            border
            size="small"
          >
            <span>{{ sp.platformName }}</span>
            <el-tag
              :type="runtimeEntryMeta(sp.runtimeStatus).tagType"
              size="small"
              effect="light"
              class="ml-6px"
            >
              {{ runtimeEntryMeta(sp.runtimeStatus).label }}
            </el-tag>
          </el-checkbox>
        </el-checkbox-group>
      </div>

      <!-- 内置供应商：零手填预设模板摘要卡 + 避坑提示 -->
      <div
        v-if="!isCustomVendor && activeVendorGuide"
        data-testid="preset-template-summary"
        class="rounded-10px border border-emerald-200 bg-emerald-50/40 p-16px"
      >
        <div class="flex flex-wrap items-start justify-between gap-10px">
          <div>
            <div class="flex flex-wrap items-center gap-8px">
              <el-tag type="success" size="small">已自动套用默认接入模板 · 无需手填</el-tag>
              <span v-if="activeVendorGuide.recommendedScene" class="text-13px font-600 text-gray-900">
                {{ activeVendorGuide.recommendedScene }}
              </span>
            </div>
            <div class="mt-6px text-12px leading-5 text-gray-600">
              {{ activeVendorGuide.tagline }}
            </div>
          </div>
          <el-link
            v-if="activeVendorGuide.officialPortalUrl"
            :href="activeVendorGuide.officialPortalUrl"
            target="_blank"
            type="primary"
            underline="never"
            class="shrink-0 text-12px"
          >
            打开{{ activeVendorGuide.officialPortalName || '供应商后台' }} ↗
          </el-link>
        </div>

        <div class="mt-12px grid gap-10px text-12px md:grid-cols-3">
          <div class="rounded-6px border border-white bg-white/90 px-10px py-8px">
            <div class="text-gray-400">档案标识 / 计费模式</div>
            <div class="mt-2px font-600 text-gray-800">
              {{ formData.platformCode }} · {{ formData.supportedMethods }}
            </div>
          </div>
          <div class="rounded-6px border border-white bg-white/90 px-10px py-8px">
            <div class="text-gray-400">默认 API 接口地址</div>
            <div class="mt-2px truncate font-600 text-gray-800" :title="formData.apiBaseUrl">
              {{ formData.apiBaseUrl || '-' }}
            </div>
          </div>
          <div class="rounded-6px border border-white bg-white/90 px-10px py-8px">
            <div class="text-gray-400">白名单与回调要求</div>
            <div class="mt-2px font-600 text-gray-800">
              {{
                requiresCallback
                  ? '需加白出口 IP + 配置回调地址'
                  : '仅需加白出口 IP（无需回调地址）'
              }}
            </div>
          </div>
        </div>

        <div
          v-if="activeVendorGuide.pitfallTips && activeVendorGuide.pitfallTips.length > 0"
          class="mt-12px rounded-8px border border-amber-200 bg-amber-50/80 px-12px py-10px"
        >
          <div class="mb-4px text-12px font-600 text-amber-800">接入前避坑提醒</div>
          <ul class="m-0 list-disc space-y-3px pl-16px text-12px leading-5 text-amber-900">
            <li v-for="(tip, idx) in activeVendorGuide.pitfallTips" :key="idx">{{ tip }}</li>
          </ul>
        </div>
      </div>

      <!-- 自定义平台直接展开基础信息表单；内置供应商折叠进“高级参数微调” -->
      <div v-if="isCustomVendor" class="rounded-10px border border-gray-200 bg-white p-16px">
        <div class="mb-12px flex flex-wrap items-center justify-between gap-8px">
          <span class="text-13px font-600 text-gray-800">自定义 CPX 平台基础信息</span>
          <el-button size="small" type="primary" plain @click="fillCustomDemoTemplate">
            一键填充标准自定义示例
          </el-button>
        </div>
        <el-form ref="baseFormRef" :model="formData" :rules="baseFormRules" label-width="110px">
          <el-row :gutter="16">
            <el-col :xs="24" :sm="12">
              <el-form-item label="档案编码" prop="platformCode">
                <el-input
                  v-model="formData.platformCode"
                  data-testid="input-platform-code"
                  placeholder="如 partner_cpa_01"
                />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :sm="12">
              <el-form-item label="档案名称" prop="platformName">
                <el-input
                  v-model="formData.platformName"
                  data-testid="input-platform-name"
                  placeholder="输入合作方名称"
                />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="支持计费方式" prop="supportedMethods">
                <el-checkbox-group v-model="selectedMethods" class="flex flex-wrap gap-8px">
                  <el-checkbox
                    v-for="opt in CPX_PROMOTION_METHOD_OPTIONS"
                    :key="opt.value"
                    :value="opt.value"
                    border
                    size="small"
                  >
                    {{ opt.label }}
                  </el-checkbox>
                </el-checkbox-group>
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="API 基础地址" prop="apiBaseUrl">
                <el-input
                  v-model="formData.apiBaseUrl"
                  data-testid="input-api-base-url"
                  placeholder="https://openapi.partner.example.com"
                />
                <div
                  v-if="formData.apiBaseUrl && !isSafePublicHttpUrl(formData.apiBaseUrl)"
                  class="mt-4px text-12px text-red-500"
                >
                  请输入公网可访问的 HTTP/HTTPS 域名地址（禁止内网 IP、localhost 或云元数据地址）
                </div>
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="离线对账模板">
                <div class="w-full space-y-6px">
                  <el-input
                    v-model="formData.importTemplate"
                    type="textarea"
                    :rows="2"
                    placeholder="CSV / JSON 离线对账或任务导入字段说明"
                  />
                  <div class="flex gap-8px">
                    <el-button
                      size="small"
                      plain
                      @click="copyText(customCsvSample, '已复制标准 CSV 对账表头与样例')"
                    >
                      一键复制 CSV 表头样例
                    </el-button>
                  </div>
                </div>
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="对接备注">
                <el-input
                  v-model="formData.remark"
                  type="textarea"
                  :rows="2"
                  placeholder="记录商务对接人、结算周期等（切勿填写明文密钥）"
                />
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
      </div>

      <el-collapse v-else v-model="advancedBasePanels">
        <el-collapse-item title="高级参数微调（默认已按供应商模板预填，一般无需修改）" name="base">
          <el-form ref="baseFormRef" :model="formData" :rules="baseFormRules" label-width="110px">
            <el-row :gutter="16">
              <el-col :xs="24" :sm="12">
                <el-form-item label="档案编码" prop="platformCode">
                  <el-input v-model="formData.platformCode" data-testid="input-platform-code" />
                </el-form-item>
              </el-col>
              <el-col :xs="24" :sm="12">
                <el-form-item label="档案名称" prop="platformName">
                  <el-input v-model="formData.platformName" data-testid="input-platform-name" />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="API 基础地址" prop="apiBaseUrl">
                  <el-input v-model="formData.apiBaseUrl" data-testid="input-api-base-url" />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="计费方式">
                  <el-checkbox-group v-model="selectedMethods" class="flex flex-wrap gap-8px">
                    <el-checkbox
                      v-for="opt in CPX_PROMOTION_METHOD_OPTIONS"
                      :key="opt.value"
                      :value="opt.value"
                      border
                      size="small"
                    >
                      {{ opt.label }}
                    </el-checkbox>
                  </el-checkbox-group>
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="运营备注">
                  <el-input
                    v-model="formData.remark"
                    type="textarea"
                    :rows="2"
                    placeholder="记录商务对接人或特殊注意事项（严禁填明文密钥）"
                  />
                </el-form-item>
              </el-col>
            </el-row>
          </el-form>
        </el-collapse-item>
      </el-collapse>
    </div>

    <!-- Step 1: 外部准备实操指引（账号资料 / 权限与官方授权 / PID 申请与测试 / API 白名单） -->
    <div v-show="activeStep === 1" data-testid="wizard-step-1" class="space-y-16px">
      <!-- 顶部操作条 -->
      <div class="flex flex-wrap items-center justify-between gap-10px rounded-8px border border-blue-100 bg-blue-50/70 px-14px py-10px">
        <div>
          <div class="text-14px font-600 text-gray-900">
            外部办理实操清单（账号权限 {{ eligibilitySummary.done }}/{{ eligibilitySummary.total }} · 外部凭证 {{ externalMaterialSummary.done }}/{{ externalMaterialSummary.total }}）
          </div>
          <div class="mt-2px text-12px text-gray-600">
            照着指引去外部后台办理并直接复制现成模板，每办完一项打勾即可；无需手工填表。
          </div>
        </div>
        <div class="flex flex-wrap items-center gap-8px">
          <el-button
            size="small"
            plain
            type="success"
            data-testid="btn-mark-all-prep-done"
            @click="markAllExternalPrepDone"
          >
            一键标为全部已办妥
          </el-button>
          <el-link
            v-if="activeVendorGuide?.officialPortalUrl"
            :href="activeVendorGuide.officialPortalUrl"
            target="_blank"
            type="primary"
            underline="never"
          >
            打开{{ activeVendorGuide.officialPortalName || '供应商后台' }} ↗
          </el-link>
        </div>
      </div>

      <!-- 模块 1：账号资料、接口权限与官方平台授权 -->
      <div class="rounded-10px border border-gray-200 bg-white p-14px">
        <div class="mb-10px flex flex-wrap items-center justify-between gap-8px">
          <div class="flex items-center gap-8px">
            <span class="inline-flex h-20px w-20px items-center justify-center rounded-full bg-blue-600 text-11px font-600 text-white">
              1
            </span>
            <span class="text-14px font-600 text-gray-900">账号资料准备、接口权限申请与官方平台授权</span>
          </div>
          <el-button
            v-if="filteredCopyTemplates.length > 0"
            size="small"
            type="primary"
            plain
            data-testid="btn-toggle-copy-templates"
            @click="showCopyTemplates = !showCopyTemplates"
          >
            {{ showCopyTemplates ? '收起申请/备案文案模板' : `查看申请/备案文案模板 (${filteredCopyTemplates.length})` }}
          </el-button>
        </div>

        <!-- 简洁勾选清单（无常驻4态单选与备注框） -->
        <div class="space-y-8px">
          <div
            v-for="item in activeEligibilityItems"
            :key="item.key"
            class="rounded-8px border border-gray-100 bg-gray-50/70 px-12px py-10px transition hover:border-blue-200"
          >
            <div class="flex flex-wrap items-start justify-between gap-10px">
              <div class="flex min-w-0 flex-1 items-start gap-10px">
                <el-checkbox
                  :model-value="item.status === 'SATISFIED' || item.status === 'NOT_APPLICABLE'"
                  class="mt-1px"
                  @change="(val) => toggleEligibilityItem(item, Boolean(val))"
                />
                <div class="min-w-0 flex-1">
                  <div class="flex flex-wrap items-center gap-6px">
                    <el-tag
                      size="small"
                      :type="item.configScope === 'EXTERNAL_ALLIANCE' ? 'primary' : 'warning'"
                      effect="plain"
                    >
                      {{ item.configScope === 'EXTERNAL_ALLIANCE' ? (item.platformCode ? platformDisplayName(item.platformCode) : '官方联盟') : 'API 供应商后台' }}
                    </el-tag>
                    <el-tag :type="item.required ? 'danger' : 'info'" size="small" effect="light">
                      {{ item.required ? '必办' : '可选' }}
                    </el-tag>
                    <span
                      class="text-13px font-600"
                      :class="
                        item.status === 'SATISFIED' || item.status === 'NOT_APPLICABLE'
                          ? 'text-gray-400 line-through'
                          : 'text-gray-900'
                      "
                    >
                      {{ item.title }}
                    </span>
                  </div>
                  <div v-if="item.description" class="mt-4px text-12px leading-5 text-gray-600">
                    {{ item.description }}
                  </div>
                </div>
              </div>
              <div class="flex shrink-0 items-center gap-8px">
                <el-link
                  v-if="item.officialGuideUrl"
                  :href="item.officialGuideUrl"
                  target="_blank"
                  type="primary"
                  class="text-12px"
                >
                  去办理 ↗
                </el-link>
                <el-button link size="small" type="info" @click="toggleRemarkOpen(item.key)">
                  {{ openRemarkKeys[item.key] ? '收起备注' : item.remark ? '查看备注' : '备注' }}
                </el-button>
                <el-button
                  v-if="item.custom"
                  link
                  type="danger"
                  size="small"
                  @click="removeEligibility(item.key)"
                >
                  移除
                </el-button>
              </div>
            </div>
            <div v-if="openRemarkKeys[item.key]" class="mt-8px pl-26px">
              <el-input
                v-model="item.remark"
                size="small"
                placeholder="可选：记录审核工单号或授权到期日期"
              />
            </div>
          </div>
        </div>

        <!-- 现成申请/备案文案模板（一键复制） -->
        <div
          v-if="showCopyTemplates && filteredCopyTemplates.length > 0"
          data-testid="copy-templates-panel"
          class="mt-12px rounded-8px border border-indigo-100 bg-indigo-50/50 p-12px"
        >
          <div class="mb-8px flex items-center justify-between">
            <span class="text-12px font-600 text-indigo-900">
              现成申请与媒体备案文案模板（点击一键复制，改下产品名即可粘贴提交）
            </span>
          </div>
          <div class="grid gap-10px md:grid-cols-2">
            <div
              v-for="tpl in filteredCopyTemplates"
              :key="tpl.key"
              class="flex flex-col justify-between rounded-8px border border-white bg-white p-10px shadow-2xs"
            >
              <div>
                <div class="flex items-center justify-between gap-6px">
                  <span class="text-12px font-600 text-gray-900">{{ tpl.title }}</span>
                  <el-button
                    size="small"
                    type="primary"
                    link
                    :data-testid="`btn-copy-tpl-${tpl.key}`"
                    @click="copyText(tpl.content, `已复制「${tpl.title}」`)"
                  >
                    一键复制
                  </el-button>
                </div>
                <div v-if="tpl.scene" class="mt-2px text-11px text-gray-400">{{ tpl.scene }}</div>
                <pre class="mt-6px max-h-110px overflow-y-auto whitespace-pre-wrap rounded-6px bg-gray-50 p-8px text-11px leading-5 text-gray-700">{{ tpl.content }}</pre>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 模块 2：PID / 推广位申请、凭证获取与测试指引 -->
      <div class="rounded-10px border border-gray-200 bg-white p-14px">
        <div class="mb-10px flex flex-wrap items-center justify-between gap-8px">
          <div class="flex items-center gap-8px">
            <span class="inline-flex h-20px w-20px items-center justify-center rounded-full bg-emerald-600 text-11px font-600 text-white">
              2
            </span>
            <span class="text-14px font-600 text-gray-900">PID / 推广位申请与凭证获取指引</span>
          </div>
          <el-button
            v-if="primaryTargetPlatformCode && !isCustomVendor"
            size="small"
            type="success"
            plain
            @click="openPlatformConfigEntry(primaryTargetPlatformCode, guide.vendorCode, 'adzone')"
          >
            已拿到 PID？去平台配置中心录入测试 →
          </el-button>
        </div>

        <!-- 外部获取凭证勾选 -->
        <div v-if="externalMaterialItems.length > 0" class="mb-12px space-y-8px">
          <div
            v-for="item in externalMaterialItems"
            :key="item.key"
            class="flex flex-wrap items-start justify-between gap-10px rounded-8px border border-gray-100 bg-gray-50/70 px-12px py-10px"
          >
            <div class="flex min-w-0 flex-1 items-start gap-10px">
              <el-checkbox
                :model-value="item.status === 'READY' || item.status === 'VERIFIED'"
                class="mt-1px"
                @change="(val) => toggleMaterialItem(item, Boolean(val))"
              />
              <div class="min-w-0 flex-1">
                <div class="flex flex-wrap items-center gap-6px">
                  <el-tag :type="item.required ? 'danger' : 'info'" size="small" effect="light">
                    {{ item.required ? '必取' : '可选' }}
                  </el-tag>
                  <el-tag v-if="item.sensitive" type="warning" size="small" effect="plain">
                    密钥直接去配置中心加密录入
                  </el-tag>
                  <span
                    class="text-13px font-600"
                    :class="
                      item.status === 'READY' || item.status === 'VERIFIED'
                        ? 'text-gray-400 line-through'
                        : 'text-gray-900'
                    "
                  >
                    {{ item.title }}
                  </span>
                </div>
                <div v-if="item.obtainPath" class="mt-4px text-12px text-blue-600">
                  获取位置：{{ item.obtainPath }}
                </div>
                <div v-if="item.description" class="mt-2px text-12px text-gray-600">
                  {{ item.description }}
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 按所选平台展示 PID 申请路径、格式示例、备案避坑与测试要点 -->
        <div v-if="filteredPidGuides.length > 0" data-testid="pid-guides-panel" class="mb-12px">
          <div class="mb-8px text-12px font-600 text-gray-700">
            已选下游平台 · PID / 推广位申请与测试手册
          </div>
          <div class="grid gap-10px md:grid-cols-2">
            <div
              v-for="pg in filteredPidGuides"
              :key="pg.platformCode"
              class="rounded-8px border border-emerald-100 bg-emerald-50/30 p-12px text-12px"
            >
              <div class="flex items-center justify-between gap-8px">
                <span class="font-600 text-gray-900">{{ pg.platformName }} · PID 指南</span>
                <div class="flex items-center gap-8px">
                  <el-link
                    v-if="pg.officialPortalUrl"
                    :href="pg.officialPortalUrl"
                    target="_blank"
                    type="primary"
                    class="text-12px"
                  >
                    去创建 PID ↗
                  </el-link>
                  <el-button
                    v-if="!isCustomVendor"
                    link
                    type="success"
                    size="small"
                    @click="openPlatformConfigEntry(pg.platformCode, guide.vendorCode, 'adzone')"
                  >
                    去配置并测试 →
                  </el-button>
                </div>
              </div>
              <div class="mt-6px space-y-4px leading-5 text-gray-600">
                <div><span class="font-600 text-gray-700">创建路径：</span>{{ pg.obtainPath }}</div>
                <div>
                  <span class="font-600 text-gray-700">格式示例：</span>
                  <code class="rounded bg-white px-4px py-1px text-11px text-emerald-700">{{ pg.formatExample }}</code>
                </div>
                <div><span class="font-600 text-gray-700">备案/授权提醒：</span>{{ pg.filingRequirement }}</div>
                <div><span class="font-600 text-gray-700">测试验证：</span>{{ pg.testHint }}</div>
              </div>
            </div>
          </div>
        </div>

        <!-- 凭证字段格式速查（折叠，避免占屏） -->
        <el-collapse v-if="credentialFieldGuides.length > 0">
          <el-collapse-item :title="`查看需准备的凭证字段对照与格式示例 (${credentialFieldGuides.length} 个字段)`" name="fields">
            <el-table :data="credentialFieldGuides" size="small" border>
              <el-table-column label="字段" prop="label" min-width="140">
                <template #default="{ row }">
                  <span class="font-600">{{ row.label }}</span>
                  <span class="ml-4px text-11px text-gray-400">({{ row.fieldName }})</span>
                </template>
              </el-table-column>
              <el-table-column label="获取路径" prop="obtainPath" min-width="200" />
              <el-table-column label="脱敏格式示例" prop="exampleValue" min-width="200" />
              <el-table-column label="安全说明" prop="note" min-width="200" />
            </el-table>
          </el-collapse-item>
        </el-collapse>
      </div>

      <!-- 模块 3：API 接口白名单配置（以一键复制模板为主，极简录入） -->
      <div class="rounded-10px border border-gray-200 bg-white p-14px" data-testid="whitelist-section">
        <div class="mb-10px flex flex-wrap items-center justify-between gap-8px">
          <div class="flex items-center gap-8px">
            <span class="inline-flex h-20px w-20px items-center justify-center rounded-full bg-indigo-600 text-11px font-600 text-white">
              3
            </span>
            <span class="text-14px font-600 text-gray-900">API 接口白名单配置</span>
            <el-tag v-if="!requiresCallback" size="small" type="success" effect="plain">
              该供应商无需配置回调地址
            </el-tag>
          </div>
          <el-button
            v-if="activeVendorGuide?.whitelistSubmitTemplate"
            size="small"
            type="primary"
            plain
            data-testid="btn-copy-whitelist-template"
            @click="copyText(resolvedWhitelistSubmitTemplate, '已复制白名单提交模板，可直接发给供应商或粘贴到后台')"
          >
            一键复制白名单提交模板
          </el-button>
        </div>

        <div
          v-if="activeVendorGuide?.whitelistGuide"
          class="mb-12px rounded-8px border border-indigo-100 bg-indigo-50/60 px-12px py-8px text-12px leading-5 text-indigo-900"
        >
          <span class="font-600">加白位置指引：</span>{{ activeVendorGuide.whitelistGuide }}
        </div>

        <!-- 系统出口 IP 快捷卡片 -->
        <div class="mb-12px rounded-8px border border-gray-200 bg-gray-50 p-12px">
          <div class="flex flex-wrap items-center justify-between gap-10px">
            <div>
              <div class="text-13px font-600 text-gray-800">我方服务端公网出口 IP</div>
              <div class="mt-2px text-12px text-gray-500">
                <template v-if="systemOutboundIps.length > 0">
                  已从系统环境自动读取固定出口 IP，点击一键复制后粘贴到供应商后台「IP 白名单」即可。
                </template>
                <template v-else>
                  当前环境暂未预设 <code>qiji.cps.cpx.outbound-ips</code>；可点击右侧复制求助模板发给运维，不影响先继续完成其它准备。
                </template>
              </div>
            </div>
            <div class="flex flex-wrap items-center gap-8px">
              <template v-if="systemOutboundIps.length > 0">
                <el-tag v-for="ip in systemOutboundIps" :key="ip" type="primary" effect="plain">{{ ip }}</el-tag>
                <el-button size="small" @click="copyText(systemOutboundIps.join('\n'), '已复制我方出口 IP')">
                  复制 IP
                </el-button>
                <el-button size="small" type="primary" plain @click="fillSystemOutboundIps">
                  一键填入登记
                </el-button>
              </template>
              <template v-else>
                <el-button
                  size="small"
                  type="warning"
                  plain
                  data-testid="btn-copy-ops-ip-template"
                  @click="copyText(opsIpTemplateText, '已复制给运维的固定出口 IP 申请模板')"
                >
                  一键复制给运维的 IP 申请模板
                </el-button>
              </template>
            </div>
          </div>
        </div>

        <!-- 极简出口 IP 登记 + 确认勾选 -->
        <el-form label-width="126px" class="mt-8px">
          <el-form-item label="已登记出口 IP">
            <div class="w-full">
              <div class="mb-6px flex flex-wrap gap-6px">
                <el-tag
                  v-for="ip in guide.whitelistConfig.serverOutboundIps"
                  :key="ip"
                  closable
                  :type="isValidIpOrCidr(ip) ? 'primary' : 'danger'"
                  @close="removeListItem(guide.whitelistConfig.serverOutboundIps, ip)"
                >
                  {{ ip }}
                </el-tag>
                <span v-if="guide.whitelistConfig.serverOutboundIps.length === 0" class="text-12px text-gray-400">
                  暂无已登记出口 IP（可点上方“一键填入”，或手动粘贴 IPv4 / CIDR）
                </span>
              </div>
              <div class="flex gap-8px">
                <el-input
                  v-model="outboundIpInput"
                  size="small"
                  data-testid="input-outbound-ip"
                  placeholder="补充/粘贴 IPv4 或 CIDR（如 203.0.113.10、198.51.100.0/24）"
                  @keyup.enter="addOutboundIps"
                />
                <el-button size="small" data-testid="btn-add-outbound-ip" type="primary" plain @click="addOutboundIps">
                  添加
                </el-button>
              </div>
              <div v-if="outboundIpError" data-testid="error-outbound-ip" class="mt-4px text-12px text-red-500">
                {{ outboundIpError }}
              </div>
            </div>
          </el-form-item>

          <!-- 仅需要回调的供应商（如聚推客、穿山甲、官方直连、自定义）主显回调地址 -->
          <el-form-item v-if="requiresCallback" label="事件回调地址" required>
            <div class="w-full">
              <div class="flex flex-wrap gap-8px">
                <el-input
                  v-model="formData.callbackUrl"
                  size="small"
                  data-testid="input-callback-url"
                  class="flex-1"
                  placeholder="https://cps.example.com/openapi/cpx/events/callback/..."
                />
                <el-button size="small" plain @click="fillRecommendedCallbackUrl">生成推荐地址</el-button>
                <el-button size="small" plain @click="copyText(formData.callbackUrl || '', '已复制回调地址')">
                  复制
                </el-button>
              </div>
              <div
                v-if="formData.callbackUrl && !isSafePublicHttpUrl(formData.callbackUrl)"
                class="mt-4px text-12px text-red-500"
              >
                回调地址必须为公网可访问的 HTTPS/HTTP 地址，禁止 localhost 或内网 IP。
              </div>
            </div>
          </el-form-item>

          <el-form-item label="加白生效确认">
            <el-checkbox
              v-model="guide.whitelistConfig.whitelistConfirmed"
              data-testid="checkbox-whitelist-confirmed"
            >
              我已将出口 IP{{ requiresCallback ? '与回调地址' : '' }}提交至第三方供应商后台并确认生效
            </el-checkbox>
          </el-form-item>
        </el-form>

        <!-- 高级安全配置与自定义检查项统一折叠，减少 80% 表单干扰 -->
        <el-collapse class="mt-8px">
          <el-collapse-item
            title="高级安全配置、回调参数与自定义项（默认无需填写，研发/特殊合作按需展开）"
            name="advanced-security"
          >
            <el-form label-width="130px" size="small">
              <el-form-item v-if="!requiresCallback" label="可选回调地址">
                <div class="flex w-full gap-8px">
                  <el-input
                    v-model="formData.callbackUrl"
                    placeholder="当前供应商为主动调用模式，通常无需填写"
                  />
                  <el-button plain @click="fillRecommendedCallbackUrl">生成推荐</el-button>
                </div>
              </el-form-item>
              <el-form-item label="平台回调来源 IP">
                <div class="w-full">
                  <div v-if="guide.whitelistConfig.platformCallbackIps.length > 0" class="mb-6px flex flex-wrap gap-6px">
                    <el-tag
                      v-for="ip in guide.whitelistConfig.platformCallbackIps"
                      :key="ip"
                      closable
                      :type="isValidIpOrCidr(ip) ? 'success' : 'danger'"
                      @close="removeListItem(guide.whitelistConfig.platformCallbackIps, ip)"
                    >
                      {{ ip }}
                    </el-tag>
                  </div>
                  <div class="flex gap-8px">
                    <el-input
                      v-model="callbackIpInput"
                      data-testid="input-callback-ip"
                      placeholder="可选：录入第三方回调来源 IPv4 / CIDR"
                      @keyup.enter="addCallbackIps"
                    />
                    <el-button plain @click="addCallbackIps">添加</el-button>
                  </div>
                  <div v-if="callbackIpError" class="mt-4px text-12px text-red-500">{{ callbackIpError }}</div>
                </div>
              </el-form-item>

              <el-row :gutter="16">
                <el-col :xs="24" :sm="12">
                  <el-form-item label="回调验签算法">
                    <el-select v-model="guide.whitelistConfig.callbackSignAlgorithm" class="w-full">
                      <el-option
                        v-for="opt in SIGN_ALGORITHM_OPTIONS"
                        :key="opt.value"
                        :label="opt.label"
                        :value="opt.value"
                      />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :xs="24" :sm="12">
                  <el-form-item label="签名 Header / 字段">
                    <el-input
                      v-model="guide.whitelistConfig.callbackSignHeader"
                      placeholder="例如：X-Signature"
                    />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-form-item label="OAuth 授权域名">
                <div class="w-full">
                  <div v-if="guide.whitelistConfig.oauthRedirectDomains.length > 0" class="mb-6px flex flex-wrap gap-6px">
                    <el-tag
                      v-for="domain in guide.whitelistConfig.oauthRedirectDomains"
                      :key="domain"
                      closable
                      :type="isValidDomain(domain) ? 'info' : 'danger'"
                      @close="removeListItem(guide.whitelistConfig.oauthRedirectDomains, domain)"
                    >
                      {{ domain }}
                    </el-tag>
                  </div>
                  <div class="flex gap-8px">
                    <el-input
                      v-model="oauthDomainInput"
                      data-testid="input-oauth-domain"
                      placeholder="例如：cps.example.com 或 *.example.com"
                      @keyup.enter="addOauthDomains"
                    />
                    <el-button plain @click="addOauthDomains">添加</el-button>
                  </div>
                  <div v-if="oauthDomainError" class="mt-4px text-12px text-red-500">{{ oauthDomainError }}</div>
                </div>
              </el-form-item>

              <el-form-item label="安全 / Referer 域名">
                <div class="w-full">
                  <div v-if="guide.whitelistConfig.safeDomains.length > 0" class="mb-6px flex flex-wrap gap-6px">
                    <el-tag
                      v-for="domain in guide.whitelistConfig.safeDomains"
                      :key="domain"
                      closable
                      :type="isValidDomain(domain) ? 'info' : 'danger'"
                      @close="removeListItem(guide.whitelistConfig.safeDomains, domain)"
                    >
                      {{ domain }}
                    </el-tag>
                  </div>
                  <div class="flex gap-8px">
                    <el-input
                      v-model="safeDomainInput"
                      placeholder="例如：m.example.com 或 *.example.com"
                      @keyup.enter="addSafeDomains"
                    />
                    <el-button plain @click="addSafeDomains">添加</el-button>
                  </div>
                  <div v-if="safeDomainError" class="mt-4px text-12px text-red-500">{{ safeDomainError }}</div>
                </div>
              </el-form-item>

              <el-form-item label="补充自定义检查项">
                <div class="flex flex-wrap items-center gap-8px">
                  <el-input
                    v-model="newEligibility.title"
                    class="!w-240px"
                    placeholder="例如：特殊类目推广报备"
                  />
                  <el-checkbox v-model="newEligibility.required">必办</el-checkbox>
                  <el-button type="primary" plain @click="addCustomEligibility">添加检查项</el-button>
                </div>
              </el-form-item>
            </el-form>
          </el-collapse-item>
        </el-collapse>
      </div>
    </div>

    <!-- Step 2: 平台配置中心落地（录入凭证/PID/测试）与验收启用 -->
    <div v-show="activeStep === 2" data-testid="wizard-step-2" class="space-y-16px">
      <!-- 区块 A：直达平台配置中心实时状态看板 -->
      <div
        v-if="!isCustomVendor && selectedPlatformRuntimeList.length > 0"
        data-testid="platform-side-config-entries"
        class="rounded-10px border border-emerald-200 bg-emerald-50/40 p-14px"
      >
        <div class="mb-10px flex flex-wrap items-center justify-between gap-8px">
          <div>
            <div class="flex items-center gap-6px text-14px font-600 text-gray-900">
              <el-tag type="success" size="small">实时自动联动</el-tag>
              <span>去「平台配置中心」录入加密凭证、绑定 PID 并测试连通性</span>
            </div>
            <div class="mt-2px text-12px text-gray-600">
              在平台配置中心保存凭证、推广位或测试通过后，点击「刷新最新状态」会自动同步到此处，无需重复勾选。
            </div>
          </div>
          <el-button size="small" plain :loading="refreshingRuntime" @click="refreshRuntimeStatuses">
            刷新最新状态
          </el-button>
        </div>

        <div class="space-y-8px">
          <div
            v-for="rt in selectedPlatformRuntimeList"
            :key="rt.platformCode"
            :data-testid="`platform-entry-row-${rt.platformCode}`"
            class="flex flex-wrap items-center justify-between gap-10px rounded-8px border border-white bg-white p-12px shadow-2xs"
          >
            <div class="min-w-0 flex-1">
              <div class="flex flex-wrap items-center gap-6px">
                <span class="font-600 text-gray-900">{{ rt.platformName }}</span>
                <el-tag size="small" type="info">{{ rt.platformCode }}</el-tag>
                <el-tag :type="runtimeEntryMeta(rt).tagType" size="small">
                  {{ runtimeEntryMeta(rt).label }}
                </el-tag>
              </div>
              <div class="mt-6px flex flex-wrap gap-6px text-12px">
                <el-tag :type="rt.credentialsConfigured ? 'success' : 'danger'" size="small" effect="plain">
                  凭证：{{
                    rt.credentialsConfigured
                      ? '已加密配置'
                      : `待补 ${rt.missingCredentialFields.join('/') || '密钥'}`
                  }}
                </el-tag>
                <el-tag :type="rt.adzoneConfigured ? 'success' : 'warning'" size="small" effect="plain">
                  PID / 推广位：{{ rt.adzoneConfigured ? '已配置' : '待配置' }}
                </el-tag>
                <el-tag :type="rt.rebateConfigured ? 'success' : 'info'" size="small" effect="plain">
                  返利规则：{{ rt.rebateConfigured ? '已配置' : '待配置' }}
                </el-tag>
                <el-tag
                  :type="rt.connectionStatus === 'CONNECTED' ? 'success' : rt.connectionStatus === 'FAILED' ? 'danger' : 'info'"
                  size="small"
                  effect="plain"
                >
                  连通测试：{{ rt.connectionStatus === 'CONNECTED' ? '已通过' : rt.connectionStatus === 'FAILED' ? '失败' : '未测试' }}
                </el-tag>
              </div>
            </div>
            <div class="flex flex-wrap items-center gap-6px">
              <el-button
                size="small"
                type="primary"
                plain
                :data-testid="`btn-goto-platform-vendor-${rt.platformCode}`"
                @click="openPlatformConfigEntry(rt.platformCode, guide.vendorCode, 'vendor')"
              >
                去填凭证 →
              </el-button>
              <el-button
                size="small"
                plain
                :data-testid="`btn-goto-platform-adzone-${rt.platformCode}`"
                @click="openPlatformConfigEntry(rt.platformCode, guide.vendorCode, 'adzone')"
              >
                去配 PID
              </el-button>
              <el-button
                size="small"
                type="success"
                plain
                @click="openPlatformConfigEntry(rt.platformCode, guide.vendorCode, 'review')"
              >
                去测连通性
              </el-button>
            </div>
          </div>
        </div>
      </div>

      <!-- 区块 B：接入验收摘要 -->
      <div class="flex flex-wrap items-center justify-between gap-12px rounded-8px border border-gray-200 bg-gray-50 p-14px">
        <div class="flex items-center gap-14px">
          <el-progress
            type="circle"
            :width="64"
            :percentage="preflightResult?.readinessPercent ?? liveReadinessPercent"
            :status="preflightResult?.passed ? 'success' : preflightResult ? 'exception' : undefined"
          />
          <div>
            <div class="flex flex-wrap items-center gap-8px">
              <span class="text-15px font-600 text-gray-900">
                {{ preflightResult?.passed ? '接入准备已达标，可启用档案' : '尚有待完成准备项' }}
              </span>
              <el-tag v-if="preflightResult" :type="stageTagType(preflightResult.onboardingStage)" size="small">
                {{ preflightResult.onboardingStageLabel }}
              </el-tag>
            </div>
            <div class="mt-4px text-12px text-gray-600">
              {{ preflightResult?.summary || '点击右侧按钮刷新最新验收结果。' }}
            </div>
            <div v-if="preflightResult" class="mt-4px flex flex-wrap gap-10px text-12px">
              <span class="text-red-600">待解决阻断：{{ preflightResult.blockingCount }}</span>
              <span class="text-amber-600">提醒：{{ preflightResult.warningCount }}</span>
              <span class="text-emerald-600">已通过：{{ preflightResult.passedCount }}</span>
              <span class="text-blue-600">平台配置待补：{{ preflightResult.platformSidePendingCount ?? 0 }}</span>
            </div>
          </div>
        </div>
        <el-button type="primary" plain :loading="preflightLoading" @click="runPreflight">
          重新检测
        </el-button>
      </div>

      <!-- 待处理项（优先置顶） -->
      <div v-if="pendingPreflightItems.length > 0" v-loading="preflightLoading" class="space-y-8px">
        <div class="text-13px font-600 text-gray-800">还需处理的事项（点击右侧一键跳转）</div>
        <div
          v-for="item in pendingPreflightItems"
          :key="item.code"
          :data-testid="`preflight-item-${item.code}`"
          class="flex flex-wrap items-center justify-between gap-10px rounded-8px border px-14px py-10px"
          :class="item.level === 'BLOCK' ? 'border-red-200 bg-red-50/60' : 'border-amber-200 bg-amber-50/60'"
        >
          <div class="min-w-0 flex-1">
            <div class="flex flex-wrap items-center gap-6px">
              <el-tag size="small" :type="item.level === 'BLOCK' ? 'danger' : 'warning'">
                {{ item.level === 'BLOCK' ? '需先处理' : '提醒' }}
              </el-tag>
              <span class="font-600 text-gray-800">{{ item.title }}</span>
            </div>
            <div class="mt-4px text-12px text-gray-600">{{ item.message }}</div>
          </div>
          <el-button
            size="small"
            :type="item.level === 'BLOCK' ? 'danger' : 'warning'"
            plain
            :data-testid="`btn-fix-${item.code}`"
            @click="goToStep(item.stepIndex)"
          >
            {{ item.actionLabel || '去处理' }}
          </el-button>
        </div>
      </div>

      <!-- 平台侧待配置项（直达平台配置中心） -->
      <div
        v-if="pendingPlatformSideItems.length > 0"
        data-testid="preflight-platform-side-section"
        class="space-y-8px"
      >
        <div class="text-13px font-600 text-gray-800">平台配置中心待落地项（去录入凭证 / PID / 测通）</div>
        <div
          v-for="item in pendingPlatformSideItems"
          :key="item.code"
          :data-testid="`platform-side-check-${item.code}`"
          class="flex flex-wrap items-center justify-between gap-10px rounded-8px border border-blue-200 bg-blue-50/50 px-14px py-10px"
        >
          <div class="min-w-0 flex-1">
            <div class="flex flex-wrap items-center gap-6px">
              <el-tag size="small" type="primary">去平台配置中心</el-tag>
              <span class="font-600 text-gray-800">{{ item.title }}</span>
            </div>
            <div class="mt-4px text-12px text-gray-600">{{ item.message }}</div>
          </div>
          <el-button
            size="small"
            type="primary"
            plain
            :data-testid="`btn-platform-action-${item.code}`"
            @click="openPlatformConfigEntry(item.actionPlatformCode, item.actionVendorCode, item.actionStep)"
          >
            {{ item.actionLabel || '前往平台配置中心' }} →
          </el-button>
        </div>
      </div>

      <!-- 已通过校验项默认折叠 -->
      <el-collapse v-if="passedPreflightItems.length > 0">
        <el-collapse-item :title="`已通过的检查项 (${passedPreflightItems.length} 项)`" name="passed">
          <div class="space-y-6px">
            <div
              v-for="item in passedPreflightItems"
              :key="item.code"
              class="flex items-center justify-between gap-8px rounded-6px border border-emerald-100 bg-emerald-50/40 px-12px py-8px text-12px"
            >
              <div class="flex items-center gap-6px">
                <el-tag size="small" type="success">通过</el-tag>
                <span class="font-600 text-gray-800">{{ item.title }}</span>
                <span class="text-gray-500">{{ item.message }}</span>
              </div>
            </div>
          </div>
        </el-collapse-item>
      </el-collapse>
    </div>

    <template #footer>
      <div class="flex flex-wrap items-center justify-between gap-8px">
        <div>
          <el-button v-if="activeStep > 0" @click="goToStep(activeStep - 1)">上一步</el-button>
        </div>
        <div class="flex items-center gap-8px">
          <el-button @click="visible = false">取消</el-button>
          <el-button v-if="activeStep < 2" type="primary" data-testid="btn-next-step" @click="handleNextStep">
            下一步
          </el-button>
          <template v-else>
            <el-button :loading="savingDraft" @click="handleSave(false)">保存为草稿</el-button>
            <el-button
              type="primary"
              data-testid="btn-save-enable"
              :loading="submitting"
              :disabled="Boolean(preflightResult && !preflightResult.passed)"
              @click="handleSave(true)"
            >
              保存并启用档案
            </el-button>
          </template>
        </div>
      </div>
    </template>
  </el-drawer>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import {
  CPX_PROMOTION_METHOD_OPTIONS,
  CpxTaskApi,
  type CpxPlatformEligibilityItem,
  type CpxPlatformMaterialItem,
  type CpxPlatformOnboardingGuide,
  type CpxPlatformPreflightRespVO,
  type CpxPlatformProfileRespVO,
  type CpxPlatformProfileSaveVO,
  type CpxPlatformRuntimeEntryVO,
  type CpxVendorGuideRespVO
} from '@/api/cpx/task'
import {
  ONBOARDING_ROADMAP_STEPS,
  SIGN_ALGORITHM_OPTIONS,
  VENDOR_TYPE_META,
  buildSaveModelFromProfile,
  buildSaveModelFromVendorGuide,
  cloneGuide,
  createEmptyGuide,
  isSafePublicHttpUrl,
  isValidDomain,
  isValidIpOrCidr,
  runtimeEntryMeta,
  splitBatchEntries,
  stageTagType
} from '../model'

defineOptions({ name: 'CpxOnboardingWizardDrawer' })

const props = defineProps<{
  vendorGuides: CpxVendorGuideRespVO[]
}>()

const emit = defineEmits<{
  (e: 'saved'): void
  (e: 'refresh-guides'): void
  (e: 'open-platform-onboarding', platformCode?: string, vendorCode?: string, step?: string): void
}>()

const visible = ref(false)
const activeStep = ref(0)
const submitting = ref(false)
const savingDraft = ref(false)
const preflightLoading = ref(false)
const refreshingRuntime = ref(false)
const showCopyTemplates = ref(true)
const advancedBasePanels = ref<string[]>([])
const openRemarkKeys = reactive<Record<string, boolean>>({})
const baseFormRef = ref()
const preflightResult = ref<CpxPlatformPreflightRespVO | null>(null)

const formData = reactive<CpxPlatformProfileSaveVO>({
  id: undefined,
  platformCode: '',
  platformName: '',
  platformLogo: '',
  supportedMethods: 'CPS,CPA',
  apiBaseUrl: '',
  callbackUrl: '',
  importTemplate: '',
  healthStatus: 'unknown',
  status: 0,
  remark: '',
  extraConfig: '',
  onboardingGuide: createEmptyGuide()
})

const guide = computed<CpxPlatformOnboardingGuide>(() => {
  if (!formData.onboardingGuide) {
    formData.onboardingGuide = createEmptyGuide()
  }
  return formData.onboardingGuide
})

const selectedMethods = computed<string[]>({
  get: () =>
    (formData.supportedMethods || '')
      .split(',')
      .map((item) => item.trim())
      .filter(Boolean),
  set: (vals) => {
    formData.supportedMethods = vals.join(',')
  }
})

const baseFormRules = {
  platformCode: [{ required: true, message: '请输入档案编码', trigger: 'blur' }],
  platformName: [{ required: true, message: '请输入档案名称', trigger: 'blur' }]
}

const activeVendorGuide = computed(() =>
  props.vendorGuides.find(
    (vg) =>
      vg.vendorCode === guide.value.vendorCode ||
      (formData.platformCode && vg.vendorCode === formData.platformCode)
  )
)

const isCustomVendor = computed(
  () => guide.value.vendorCode === 'custom' || guide.value.vendorType === 'custom'
)

const requiresCallback = computed(
  () => activeVendorGuide.value?.requiresCallback === true || isCustomVendor.value
)

const vendorTypeMeta = computed(
  () => VENDOR_TYPE_META[guide.value.vendorType || 'aggregator'] || VENDOR_TYPE_META.aggregator
)

const primaryTargetPlatformCode = computed(
  () => guide.value.targetPlatformCodes?.[0] || activeVendorGuide.value?.supportedPlatforms?.[0]?.platformCode
)

const systemOutboundIps = computed(() => {
  const fromMatched = activeVendorGuide.value?.systemOutboundIps || []
  if (fromMatched.length > 0) return fromMatched
  return props.vendorGuides[0]?.systemOutboundIps || []
})

const isPlatformApplicable = (platformCode?: string | null) => {
  if (!platformCode) return true
  const selected = guide.value.targetPlatformCodes || []
  if (selected.length === 0) return true
  return selected.includes(platformCode === 'taobao_flash' ? 'eleme' : platformCode)
}

const activeEligibilityItems = computed(() =>
  guide.value.eligibilityItems.filter((item) => isPlatformApplicable(item.platformCode))
)

const externalMaterialItems = computed(() =>
  guide.value.materialItems.filter(
    (item) => item.configScope !== 'PLATFORM_ONBOARDING' && isPlatformApplicable(item.platformCode)
  )
)

const platformSideMaterialItems = computed(() =>
  guide.value.materialItems.filter(
    (item) => item.configScope === 'PLATFORM_ONBOARDING' && isPlatformApplicable(item.platformCode)
  )
)

const filteredCopyTemplates = computed(() =>
  (activeVendorGuide.value?.applicationCopyTemplates || []).filter((tpl) =>
    isPlatformApplicable(tpl.platformCode)
  )
)

const filteredPidGuides = computed(() =>
  (activeVendorGuide.value?.pidGuides || []).filter((pg) => isPlatformApplicable(pg.platformCode))
)

const credentialFieldGuides = computed(() => activeVendorGuide.value?.credentialFieldGuides || [])

const selectedPlatformRuntimeList = computed<CpxPlatformRuntimeEntryVO[]>(() => {
  if (!activeVendorGuide.value) return []
  const selected = guide.value.targetPlatformCodes || []
  return activeVendorGuide.value.supportedPlatforms
    .filter((sp) => selected.length === 0 || selected.includes(sp.platformCode))
    .map((sp) => sp.runtimeStatus)
    .filter(Boolean)
})

const isPlatformMaterialSatisfied = (item: CpxPlatformMaterialItem) => {
  if (item.status === 'READY' || item.status === 'VERIFIED') return true
  const runtimes = selectedPlatformRuntimeList.value
  if (item.configScope === 'PLATFORM_ONBOARDING' && runtimes.length > 0) {
    if (item.fieldKey === 'credentials') return runtimes.every((rt) => rt.credentialsConfigured)
    if (item.fieldKey === 'adzone') return runtimes.every((rt) => rt.adzoneConfigured)
    if (item.fieldKey === 'rebate') return runtimes.every((rt) => rt.rebateConfigured)
  }
  return false
}

const eligibilitySummary = computed(() => {
  const required = activeEligibilityItems.value.filter((item) => item.required !== false)
  const done = required.filter(
    (item) => item.status === 'SATISFIED' || item.status === 'NOT_APPLICABLE'
  ).length
  return { done, total: required.length }
})

const externalMaterialSummary = computed(() => {
  const required = externalMaterialItems.value.filter((item) => item.required !== false)
  const done = required.filter((item) => item.status === 'READY' || item.status === 'VERIFIED').length
  return { done, total: required.length }
})

const allMaterialSummary = computed(() => {
  const all = [...externalMaterialItems.value, ...platformSideMaterialItems.value].filter(
    (item) => item.required !== false
  )
  const done = all.filter((item) => isPlatformMaterialSatisfied(item)).length
  return { done, total: all.length }
})

const resolvedWhitelistSubmitTemplate = computed(() => {
  const raw = activeVendorGuide.value?.whitelistSubmitTemplate || ''
  const registeredIps = guide.value.whitelistConfig.serverOutboundIps
  if (registeredIps.length > 0 && raw.includes('{请向运维获取我方固定公网出口 IP 后替换此处}')) {
    return raw.replace('{请向运维获取我方固定公网出口 IP 后替换此处}', registeredIps.join('、'))
  }
  return raw
})

const opsIpTemplateText = computed(
  () =>
    activeVendorGuide.value?.opsIpRequestTemplate ||
    `【协助申请】正在对接「${formData.platformName || guide.value.vendorName}」API，请提供我方服务端访问公网的固定出口 IP，并建议同步配置到环境变量 qiji.cps.cpx.outbound-ips。`
)

const customCsvSample =
  'source_event_id,tracking_id,event_type,conversion_amount,occur_time,status\n' +
  'evt_20261206_001,trk_889900,CPA_REGISTER,15.00,2026-12-06 10:30:00,SETTLED'

const liveReadinessPercent = computed(() => {
  let basePassed = 0
  if (formData.platformCode?.trim() && formData.platformName?.trim()) basePassed++
  if (formData.supportedMethods?.trim()) basePassed++
  if (isSafePublicHttpUrl(formData.apiBaseUrl)) basePassed++
  const baseScore = (basePassed * 20) / 3

  const eligScore =
    eligibilitySummary.value.total === 0
      ? 30
      : (eligibilitySummary.value.done * 30) / eligibilitySummary.value.total
  const matScore =
    allMaterialSummary.value.total === 0
      ? 25
      : (allMaterialSummary.value.done * 25) / allMaterialSummary.value.total

  const wl = guide.value.whitelistConfig
  let wlScore = 0
  if (!requiresCallback.value || isSafePublicHttpUrl(formData.callbackUrl)) wlScore += 10
  const outboundValid =
    wl.serverOutboundIps.length > 0 && wl.serverOutboundIps.every((ip) => isValidIpOrCidr(ip))
  if (outboundValid || systemOutboundIps.value.length === 0) wlScore += 8
  const allWlValid =
    (outboundValid || systemOutboundIps.value.length === 0) &&
    wl.platformCallbackIps.every((ip) => isValidIpOrCidr(ip)) &&
    wl.oauthRedirectDomains.every((d) => isValidDomain(d)) &&
    wl.safeDomains.every((d) => isValidDomain(d))
  if ((wl.whitelistConfirmed || (wl.serverOutboundIps.length === 0 && systemOutboundIps.value.length === 0)) && allWlValid) {
    wlScore += 7
  }

  return Math.min(100, Math.round(baseScore + eligScore + matScore + wlScore))
})

const pendingPreflightItems = computed(() =>
  (preflightResult.value?.items || []).filter((item) => item.level !== 'PASS')
)

const passedPreflightItems = computed(() =>
  (preflightResult.value?.items || []).filter((item) => item.level === 'PASS')
)

const pendingPlatformSideItems = computed(() =>
  (preflightResult.value?.platformSideItems || []).filter((item) => item.level !== 'PASS')
)

const platformDisplayName = (code: string) => {
  const map: Record<string, string> = {
    taobao: '淘宝联盟',
    jd: '京东联盟',
    pdd: '拼多多联盟',
    douyin: '抖音精选联盟',
    vip: '唯品会',
    meituan: '美团联盟',
    didi: '滴滴联盟',
    eleme: '淘宝闪购',
    taobao_flash: '淘宝闪购'
  }
  return map[code] || code
}

const newEligibility = reactive({ title: '', category: '合规资质', required: true })
const outboundIpInput = ref('')
const outboundIpError = ref('')
const callbackIpInput = ref('')
const callbackIpError = ref('')
const oauthDomainInput = ref('')
const oauthDomainError = ref('')
const safeDomainInput = ref('')
const safeDomainError = ref('')

const resetInputs = () => {
  outboundIpInput.value = ''
  outboundIpError.value = ''
  callbackIpInput.value = ''
  callbackIpError.value = ''
  oauthDomainInput.value = ''
  oauthDomainError.value = ''
  safeDomainInput.value = ''
  safeDomainError.value = ''
  preflightResult.value = null
  advancedBasePanels.value = []
  showCopyTemplates.value = true
  Object.keys(openRemarkKeys).forEach((key) => delete openRemarkKeys[key])
}

const openCreate = (
  vendorGuide?: CpxVendorGuideRespVO,
  initialStep = 0,
  overridePlatforms?: string[]
) => {
  resetInputs()
  const model = buildSaveModelFromVendorGuide(
    vendorGuide || props.vendorGuides[0],
    overridePlatforms
  )
  Object.assign(formData, model)
  formData.onboardingGuide = cloneGuide(model.onboardingGuide)
  activeStep.value = Math.min(2, Math.max(0, initialStep))
  visible.value = true
  if (activeStep.value === 2) {
    void runPreflight()
  }
}

const openEdit = (profile: CpxPlatformProfileRespVO, initialStep = 0) => {
  resetInputs()
  const model = buildSaveModelFromProfile(profile)
  Object.assign(formData, model)
  formData.onboardingGuide = cloneGuide(model.onboardingGuide)
  activeStep.value = Math.min(2, Math.max(0, initialStep))
  visible.value = true
  if (activeStep.value === 2) {
    void runPreflight()
  }
}

const applyVendorGuide = (vg: CpxVendorGuideRespVO) => {
  const fresh = buildSaveModelFromVendorGuide(vg)
  if (!formData.id) {
    formData.platformCode = fresh.platformCode
    formData.platformName = fresh.platformName
  }
  formData.supportedMethods = fresh.supportedMethods
  formData.apiBaseUrl = fresh.apiBaseUrl
  formData.callbackUrl = fresh.callbackUrl
  formData.importTemplate = fresh.importTemplate
  formData.onboardingGuide = cloneGuide(fresh.onboardingGuide)
  ElMessage.success(`已套用「${vg.vendorName}」接入引导与模板`)
}

const fillCustomDemoTemplate = () => {
  if (!formData.platformCode) formData.platformCode = 'partner_cpa_demo'
  if (!formData.platformName) formData.platformName = '示例 CPA 任务合作平台'
  formData.supportedMethods = 'CPA,CPL'
  formData.apiBaseUrl = 'https://openapi.partner.example.com'
  formData.importTemplate =
    'CSV/JSON：source_event_id,tracking_id,event_type,conversion_amount,occur_time,status'
  fillRecommendedCallbackUrl()
  ElMessage.success('已填充标准自定义 CPX 示例模板')
}

const toggleEligibilityItem = (item: CpxPlatformEligibilityItem, checked: boolean) => {
  item.status = checked ? 'SATISFIED' : 'PENDING'
}

const toggleMaterialItem = (item: CpxPlatformMaterialItem, checked: boolean) => {
  item.status = checked ? 'VERIFIED' : 'NOT_READY'
}

const toggleRemarkOpen = (key: string) => {
  openRemarkKeys[key] = !openRemarkKeys[key]
}

const markAllExternalPrepDone = () => {
  activeEligibilityItems.value.forEach((item) => {
    item.status = 'SATISFIED'
  })
  guide.value.materialItems
    .filter((item) => isPlatformApplicable(item.platformCode))
    .forEach((item) => {
      item.status = 'VERIFIED'
    })
  ElMessage.success('已标记全部外部准备项为已办妥')
}

const removeEligibility = (key: string) => {
  const idx = guide.value.eligibilityItems.findIndex((i) => i.key === key)
  if (idx >= 0) guide.value.eligibilityItems.splice(idx, 1)
}

const addCustomEligibility = () => {
  const title = newEligibility.title.trim()
  if (!title) {
    ElMessage.warning('请输入检查项名称')
    return
  }
  guide.value.eligibilityItems.push({
    key: `custom_elig_${Date.now()}`,
    title,
    category: newEligibility.category.trim() || '自定义资质',
    configScope: 'EXTERNAL_VENDOR',
    required: newEligibility.required,
    status: 'PENDING',
    custom: true
  })
  newEligibility.title = ''
}

const addIpEntries = (raw: string, target: string[], setError: (msg: string) => void): boolean => {
  const entries = splitBatchEntries(raw)
  if (entries.length === 0) return false
  const invalid = entries.filter((entry) => !isValidIpOrCidr(entry))
  if (invalid.length > 0) {
    setError(`存在非法 IP/CIDR 格式：${invalid.join(', ')}（示例：203.0.113.10 或 198.51.100.0/24）`)
    return false
  }
  setError('')
  entries.forEach((entry) => {
    if (!target.includes(entry)) {
      target.push(entry)
    }
  })
  return true
}

const addOutboundIps = () => {
  if (addIpEntries(outboundIpInput.value, guide.value.whitelistConfig.serverOutboundIps, (m) => (outboundIpError.value = m))) {
    outboundIpInput.value = ''
  }
}

const addCallbackIps = () => {
  if (addIpEntries(callbackIpInput.value, guide.value.whitelistConfig.platformCallbackIps, (m) => (callbackIpError.value = m))) {
    callbackIpInput.value = ''
  }
}

const addDomainEntries = (raw: string, target: string[], setError: (msg: string) => void): boolean => {
  const entries = splitBatchEntries(raw)
  if (entries.length === 0) return false
  const invalid = entries.filter((entry) => !isValidDomain(entry))
  if (invalid.length > 0) {
    setError(`存在非法域名格式：${invalid.join(', ')}（示例：cps.example.com 或 *.example.com）`)
    return false
  }
  setError('')
  entries.forEach((entry) => {
    if (!target.includes(entry)) {
      target.push(entry)
    }
  })
  return true
}

const addOauthDomains = () => {
  if (addDomainEntries(oauthDomainInput.value, guide.value.whitelistConfig.oauthRedirectDomains, (m) => (oauthDomainError.value = m))) {
    oauthDomainInput.value = ''
  }
}

const addSafeDomains = () => {
  if (addDomainEntries(safeDomainInput.value, guide.value.whitelistConfig.safeDomains, (m) => (safeDomainError.value = m))) {
    safeDomainInput.value = ''
  }
}

const removeListItem = (list: string[], value: string) => {
  const idx = list.indexOf(value)
  if (idx >= 0) list.splice(idx, 1)
}

const fillSystemOutboundIps = () => {
  systemOutboundIps.value.forEach((ip) => {
    if (!guide.value.whitelistConfig.serverOutboundIps.includes(ip)) {
      guide.value.whitelistConfig.serverOutboundIps.push(ip)
    }
  })
  outboundIpError.value = ''
  ElMessage.success('已填入服务端出口 IP')
}

const fillRecommendedCallbackUrl = () => {
  const base =
    activeVendorGuide.value?.systemCallbackBaseUrl?.replace(/\/+$/, '') ||
    props.vendorGuides[0]?.systemCallbackBaseUrl?.replace(/\/+$/, '') ||
    'https://your-domain.example.com'
  const code = formData.platformCode?.trim() || guide.value.vendorCode || 'custom'
  formData.callbackUrl = `${base}/openapi/cpx/events/callback/${code}`
  ElMessage.success('已生成推荐回调地址')
}

const copyText = async (value: string, successMsg: string) => {
  if (!value) {
    ElMessage.warning('暂无可复制内容')
    return
  }
  try {
    await navigator.clipboard.writeText(value)
    ElMessage.success(successMsg)
  } catch {
    ElMessage.info(value)
  }
}

const openPlatformConfigEntry = (platformCode?: string, vendorCode?: string, step?: string) => {
  visible.value = false
  emit('open-platform-onboarding', platformCode, vendorCode, step)
}

const refreshRuntimeStatuses = async () => {
  refreshingRuntime.value = true
  try {
    emit('refresh-guides')
    await runPreflight()
    ElMessage.success('已刷新平台配置中心最新状态')
  } finally {
    refreshingRuntime.value = false
  }
}

const goToStep = (step: number) => {
  const normalized = Math.min(2, Math.max(0, step))
  activeStep.value = normalized
  if (normalized === 2) {
    void runPreflight()
  }
}

const handleNextStep = async () => {
  if (activeStep.value === 0 && isCustomVendor.value) {
    await baseFormRef.value?.validate()
  }
  goToStep(Math.min(2, activeStep.value + 1))
}

const buildSubmitPayload = (targetStatus: number): CpxPlatformProfileSaveVO => {
  const nextGuide = cloneGuide(guide.value)
  if (preflightResult.value) {
    nextGuide.lastPreflight = {
      checkedAt: preflightResult.value.checkedAt,
      passed: preflightResult.value.passed,
      readinessPercent: preflightResult.value.readinessPercent,
      blockingCount: preflightResult.value.blockingCount,
      warningCount: preflightResult.value.warningCount,
      summary: preflightResult.value.summary
    }
  }
  return {
    ...formData,
    platformCode: formData.platformCode.trim(),
    platformName: formData.platformName.trim(),
    status: targetStatus,
    onboardingGuide: nextGuide
  }
}

const runPreflight = async () => {
  preflightLoading.value = true
  try {
    const res = await CpxTaskApi.preflightPlatformProfile(buildSubmitPayload(formData.status ?? 0))
    preflightResult.value = res
    if (!res.passed && formData.status === 1) {
      formData.status = 0
    }
  } finally {
    preflightLoading.value = false
  }
}

const handleSave = async (enableAfterSave: boolean) => {
  if (!formData.platformCode?.trim() || !formData.platformName?.trim()) {
    activeStep.value = 0
    if (!isCustomVendor.value) {
      advancedBasePanels.value = ['base']
    }
    await nextTick()
    await baseFormRef.value?.validate()
    return
  }
  if (enableAfterSave) {
    await runPreflight()
    if (!preflightResult.value?.passed) {
      ElMessage.warning('存在待处理的阻断项，请先处理或选择「保存为草稿」')
      return
    }
  }

  const targetStatus =
    enableAfterSave ? 1 : formData.status === 1 && preflightResult.value?.passed ? 1 : 0
  const payload = buildSubmitPayload(targetStatus)
  if (enableAfterSave) {
    submitting.value = true
  } else {
    savingDraft.value = true
  }
  try {
    if (payload.id) {
      await CpxTaskApi.updatePlatformProfile(payload)
      ElMessage.success(enableAfterSave ? '接入档案已更新并启用' : '接入进度已保存')
    } else {
      await CpxTaskApi.createPlatformProfile(payload)
      ElMessage.success(enableAfterSave ? '接入档案已创建并启用' : '接入进度已保存为草稿')
    }
    visible.value = false
    emit('saved')
  } finally {
    submitting.value = false
    savingDraft.value = false
  }
}

defineExpose({ openCreate, openEdit })
</script>
