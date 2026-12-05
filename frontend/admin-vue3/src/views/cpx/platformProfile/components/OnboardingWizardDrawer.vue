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
          <div class="flex items-center gap-8px">
            <span class="text-17px font-600 text-gray-900">
              {{ formData.id ? `平台接入向导 · ${formData.platformName || formData.platformCode}` : '新建平台接入向导' }}
            </span>
            <el-tag v-if="formData.platformCode" size="small" type="info">{{ formData.platformCode }}</el-tag>
            <el-tag :type="formData.status === 1 ? 'success' : 'info'" size="small" effect="plain">
              {{ formData.status === 1 ? '已启用' : '草稿 / 未启用' }}
            </el-tag>
          </div>
          <div class="mt-4px text-12px text-gray-500">
            按步骤核验接入资格、备齐材料并配置白名单与回调地址，预检通过后即可启用档案
          </div>
        </div>
        <div class="flex items-center gap-12px">
          <div class="w-150px">
            <div class="mb-2px flex justify-between text-12px text-gray-500">
              <span>当前准备度</span>
              <span class="font-600 text-gray-800">{{ liveReadinessPercent }}%</span>
            </div>
            <el-progress
              :percentage="liveReadinessPercent"
              :stroke-width="6"
              :show-text="false"
              :status="liveReadinessPercent === 100 ? 'success' : undefined"
            />
          </div>
          <el-button :loading="savingDraft" @click="handleSave(false)">保存草稿</el-button>
        </div>
      </div>
    </template>

    <div class="mb-20px rounded-8px border border-gray-200 bg-gray-50 px-16px py-14px">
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

    <!-- Step 0: 基础档案与计费模式 -->
    <div v-show="activeStep === 0" data-testid="wizard-step-0">
      <div v-if="templates.length > 0" class="mb-18px">
        <div class="mb-8px flex items-center justify-between">
          <span class="text-13px font-600 text-gray-700">快速套用平台接入预设模板</span>
          <span class="text-12px text-gray-400">套用后将自动带入推荐计费模式、资格核验项与材料清单</span>
        </div>
        <div class="flex flex-wrap gap-8px">
          <el-button
            v-for="tpl in templates"
            :key="tpl.templateCode"
            size="small"
            :type="guide.templateCode === tpl.templateCode ? 'primary' : 'default'"
            :plain="guide.templateCode !== tpl.templateCode"
            @click="applyTemplate(tpl)"
          >
            {{ tpl.platformName }}
          </el-button>
        </div>
      </div>

      <el-form ref="baseFormRef" :model="formData" :rules="baseFormRules" label-width="115px">
        <el-row :gutter="16">
          <el-col :xs="24" :sm="12">
            <el-form-item label="平台编码" prop="platformCode">
              <el-input
                v-model="formData.platformCode"
                data-testid="input-platform-code"
                placeholder="如 taobao / jd / pdd / douyin / custom_cpa"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="平台名称" prop="platformName">
              <el-input
                v-model="formData.platformName"
                data-testid="input-platform-name"
                placeholder="请输入平台展示名称"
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
                placeholder="https://openapi.example.com"
              />
              <div
                v-if="formData.apiBaseUrl && !isSafePublicHttpUrl(formData.apiBaseUrl)"
                class="mt-4px text-12px text-red-500"
              >
                请输入公网可访问的 HTTP/HTTPS 域名地址（禁止内网 IP、localhost 或云元数据地址）
              </div>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="14">
            <el-form-item label="平台 Logo">
              <el-input v-model="formData.platformLogo" placeholder="https://...（可选）" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="10">
            <el-form-item label="健康状态">
              <el-select v-model="formData.healthStatus" class="w-full">
                <el-option label="待检测 (unknown)" value="unknown" />
                <el-option label="健康 (healthy)" value="healthy" />
                <el-option label="降级 (degraded)" value="degraded" />
                <el-option label="离线 (offline)" value="offline" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="导入模板规范">
              <el-input
                v-model="formData.importTemplate"
                type="textarea"
                :rows="2"
                placeholder="CSV / Excel / JSON 离线对账或任务导入字段说明"
              />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="运营对接备注">
              <el-input
                v-model="formData.remark"
                type="textarea"
                :rows="2"
                placeholder="记录商务对接人、结算周期或特殊注意事项（切勿填写明文密钥）"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </div>

    <!-- Step 1: 接入资格检查 -->
    <div v-show="activeStep === 1" data-testid="wizard-step-1">
      <div class="mb-14px flex flex-wrap items-center justify-between gap-10px rounded-8px border border-blue-100 bg-blue-50/70 px-14px py-12px">
        <div>
          <div class="text-14px font-600 text-gray-800">
            接入资格自查（必填项已满足 {{ eligibilitySummary.done }} / {{ eligibilitySummary.total }}）
          </div>
          <div class="mt-2px text-12px text-gray-600">
            正式申请接口凭证前，请先确认主体资质、媒体备案和平台接口权限是否均已达标。
          </div>
        </div>
        <div class="flex items-center gap-8px">
          <el-button size="small" plain type="success" @click="markAllEligibilitySatisfied">
            一键标记全部已满足
          </el-button>
          <el-link
            v-if="matchedTemplate?.officialPortalUrl"
            :href="matchedTemplate.officialPortalUrl"
            target="_blank"
            type="primary"
            underline="never"
          >
            打开{{ matchedTemplate.officialPortalName || '官方平台' }} ↗
          </el-link>
        </div>
      </div>

      <div class="space-y-12px">
        <div
          v-for="(item, idx) in guide.eligibilityItems"
          :key="item.key || idx"
          :data-testid="`eligibility-item-${idx}`"
          class="rounded-8px border border-gray-200 p-14px transition hover:border-blue-300"
        >
          <div class="flex flex-wrap items-start justify-between gap-10px">
            <div class="min-w-0 flex-1">
              <div class="flex flex-wrap items-center gap-6px">
                <el-tag size="small" effect="plain">{{ item.category || '通用资质' }}</el-tag>
                <el-tag :type="item.required ? 'danger' : 'info'" size="small" effect="light">
                  {{ item.required ? '必填' : '可选' }}
                </el-tag>
                <span class="font-600 text-gray-900">{{ item.title }}</span>
              </div>
              <div v-if="item.description" class="mt-6px text-12px leading-5 text-gray-600">
                {{ item.description }}
              </div>
            </div>
            <div class="flex items-center gap-8px">
              <el-radio-group v-model="item.status" size="small">
                <el-radio-button
                  v-for="opt in ELIGIBILITY_STATUS_OPTIONS"
                  :key="opt.value"
                  :value="opt.value"
                >
                  {{ opt.label }}
                </el-radio-button>
              </el-radio-group>
              <el-button
                v-if="item.custom"
                link
                type="danger"
                size="small"
                @click="guide.eligibilityItems.splice(idx, 1)"
              >
                移除
              </el-button>
            </div>
          </div>
          <div class="mt-10px flex flex-wrap items-center gap-10px">
            <el-input
              v-model="item.remark"
              size="small"
              class="flex-1"
              placeholder="记录核验结果、审核工单号或待办阻塞原因（可选）"
            />
            <el-link
              v-if="item.officialGuideUrl"
              :href="item.officialGuideUrl"
              target="_blank"
              type="primary"
              class="text-12px"
            >
              官方指引 ↗
            </el-link>
          </div>
        </div>
      </div>

      <div class="mt-14px rounded-8px border border-dashed border-gray-300 p-12px">
        <div class="mb-8px text-12px font-600 text-gray-600">补充自定义资格检查项</div>
        <div class="flex flex-wrap items-center gap-8px">
          <el-input
            v-model="newEligibility.title"
            size="small"
            class="!w-260px"
            placeholder="例如：特殊类目推广报备"
          />
          <el-input
            v-model="newEligibility.category"
            size="small"
            class="!w-130px"
            placeholder="分类，如 合规资质"
          />
          <el-checkbox v-model="newEligibility.required" size="small">必填项</el-checkbox>
          <el-button size="small" type="primary" plain @click="addCustomEligibility">添加检查项</el-button>
        </div>
      </div>
    </div>

    <!-- Step 2: 接入材料准备 -->
    <div v-show="activeStep === 2" data-testid="wizard-step-2">
      <el-alert
        type="warning"
        :closable="false"
        show-icon
        class="mb-14px"
        title="安全提醒：此处仅用于核对材料清单与获取路径，AppSecret / Token 等真实敏感密钥请统一前往「平台配置中心」加密录入，严禁在备注中填写明文密钥。"
      />

      <div class="mb-14px flex flex-wrap items-center justify-between gap-10px rounded-8px border border-emerald-100 bg-emerald-50/60 px-14px py-12px">
        <div>
          <div class="text-14px font-600 text-gray-800">
            接入材料清单（必填材料已备齐 {{ materialSummary.done }} / {{ materialSummary.total }}）
          </div>
          <div class="mt-2px text-12px text-gray-600">
            请逐项核对接口凭证、推广位与对账导入模板是否准备就绪，以便联调阶段顺畅推进。
          </div>
        </div>
        <el-button size="small" plain type="success" @click="markAllMaterialsReady">
          一键标记全部已备齐
        </el-button>
      </div>

      <div class="space-y-12px">
        <div
          v-for="(item, idx) in guide.materialItems"
          :key="item.key || idx"
          :data-testid="`material-item-${idx}`"
          class="rounded-8px border border-gray-200 p-14px transition hover:border-emerald-300"
        >
          <div class="flex flex-wrap items-start justify-between gap-10px">
            <div class="min-w-0 flex-1">
              <div class="flex flex-wrap items-center gap-6px">
                <el-tag :type="item.required ? 'danger' : 'info'" size="small" effect="light">
                  {{ item.required ? '必填' : '可选' }}
                </el-tag>
                <el-tag v-if="item.sensitive" type="warning" size="small" effect="plain">
                  敏感凭证（配置中心托管）
                </el-tag>
                <span class="font-600 text-gray-900">{{ item.title }}</span>
              </div>
              <div v-if="item.description" class="mt-6px text-12px leading-5 text-gray-600">
                {{ item.description }}
              </div>
              <div v-if="item.obtainPath" class="mt-4px text-12px text-blue-600">
                获取路径：{{ item.obtainPath }}
              </div>
            </div>
            <div class="flex items-center gap-8px">
              <el-radio-group v-model="item.status" size="small">
                <el-radio-button
                  v-for="opt in MATERIAL_STATUS_OPTIONS"
                  :key="opt.value"
                  :value="opt.value"
                >
                  {{ opt.label }}
                </el-radio-button>
              </el-radio-group>
              <el-button
                v-if="item.custom"
                link
                type="danger"
                size="small"
                @click="guide.materialItems.splice(idx, 1)"
              >
                移除
              </el-button>
            </div>
          </div>
          <div class="mt-10px">
            <el-input
              v-model="item.referenceHint"
              size="small"
              :placeholder="
                item.sensitive
                  ? '仅填写非敏感核对线索（如：已移交运维存入配置中心 / 工单号 #1024）'
                  : '填写推广位 ID、模板版本或材料存放位置说明'
              "
            />
          </div>
        </div>
      </div>

      <div class="mt-14px rounded-8px border border-dashed border-gray-300 p-12px">
        <div class="mb-8px text-12px font-600 text-gray-600">补充自定义材料清单项</div>
        <div class="flex flex-wrap items-center gap-8px">
          <el-input
            v-model="newMaterial.title"
            size="small"
            class="!w-240px"
            placeholder="例如：商务对账联系人与发票模板"
          />
          <el-input
            v-model="newMaterial.obtainPath"
            size="small"
            class="!w-220px"
            placeholder="获取路径说明（可选）"
          />
          <el-checkbox v-model="newMaterial.required" size="small">必填</el-checkbox>
          <el-checkbox v-model="newMaterial.sensitive" size="small">敏感凭证</el-checkbox>
          <el-button size="small" type="primary" plain @click="addCustomMaterial">添加材料项</el-button>
        </div>
      </div>
    </div>

    <!-- Step 3: 白名单与回调配置 -->
    <div v-show="activeStep === 3" data-testid="wizard-step-3">
      <div
        v-if="matchedTemplate?.whitelistGuide"
        class="mb-14px rounded-8px border border-indigo-100 bg-indigo-50/70 px-14px py-10px text-12px leading-5 text-indigo-900"
      >
        <span class="font-600">平台白名单指引：</span>{{ matchedTemplate.whitelistGuide }}
      </div>

      <!-- 系统出口 IP 提示栏 -->
      <div class="mb-16px rounded-8px border border-gray-200 bg-gray-50 p-14px">
        <div class="flex flex-wrap items-center justify-between gap-8px">
          <div>
            <div class="text-13px font-600 text-gray-800">我方服务端参考出口 IP</div>
            <div class="mt-2px text-12px text-gray-500">
              将以下固定公网出口 IP 提交至第三方平台后台「IP 白名单」后，再在下方登记并勾选确认。
            </div>
          </div>
          <div class="flex flex-wrap items-center gap-8px">
            <template v-if="systemOutboundIps.length > 0">
              <el-tag v-for="ip in systemOutboundIps" :key="ip" type="primary" effect="plain">{{ ip }}</el-tag>
              <el-button size="small" @click="copyText(systemOutboundIps.join('\n'), '已复制出口 IP')">
                一键复制
              </el-button>
              <el-button size="small" type="primary" plain @click="fillSystemOutboundIps">
                一键填入加白列表
              </el-button>
            </template>
            <el-tag v-else type="info" effect="plain">
              未在环境变量 qiji.cps.cpx.outbound-ips 预设，请向运维获取固定公网出口 IP 后手工录入
            </el-tag>
          </div>
        </div>
      </div>

      <el-form label-width="138px">
        <el-form-item label="我方出口 IP 白名单" required>
          <div class="w-full">
            <div class="mb-8px flex flex-wrap gap-6px">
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
                暂未录入出口 IP（支持 IPv4 或 CIDR，如 203.0.113.10、198.51.100.0/24）
              </span>
            </div>
            <div class="flex gap-8px">
              <el-input
                v-model="outboundIpInput"
                data-testid="input-outbound-ip"
                placeholder="输入或批量粘贴 IPv4 / CIDR（逗号、空格或换行分隔）"
                @keyup.enter="addOutboundIps"
              />
              <el-button data-testid="btn-add-outbound-ip" type="primary" plain @click="addOutboundIps">
                添加
              </el-button>
            </div>
            <div v-if="outboundIpError" data-testid="error-outbound-ip" class="mt-4px text-12px text-red-500">
              {{ outboundIpError }}
            </div>
          </div>
        </el-form-item>

        <el-form-item label="平台回调来源 IP">
          <div class="w-full">
            <div class="mb-8px flex flex-wrap gap-6px">
              <el-tag
                v-for="ip in guide.whitelistConfig.platformCallbackIps"
                :key="ip"
                closable
                :type="isValidIpOrCidr(ip) ? 'success' : 'danger'"
                @close="removeListItem(guide.whitelistConfig.platformCallbackIps, ip)"
              >
                {{ ip }}
              </el-tag>
              <span v-if="guide.whitelistConfig.platformCallbackIps.length === 0" class="text-12px text-gray-400">
                可选：录入合作方回调服务器出口 IP，便于网关侧加强来源校验
              </span>
            </div>
            <div class="flex gap-8px">
              <el-input
                v-model="callbackIpInput"
                data-testid="input-callback-ip"
                placeholder="输入第三方平台回调来源 IPv4 / CIDR"
                @keyup.enter="addCallbackIps"
              />
              <el-button plain @click="addCallbackIps">添加</el-button>
            </div>
            <div v-if="callbackIpError" class="mt-4px text-12px text-red-500">{{ callbackIpError }}</div>
          </div>
        </el-form-item>

        <el-form-item label="事件回调地址" required>
          <div class="w-full">
            <div class="flex flex-wrap gap-8px">
              <el-input
                v-model="formData.callbackUrl"
                data-testid="input-callback-url"
                class="flex-1"
                placeholder="https://cps.example.com/openapi/cpx/events/callback/taobao"
              />
              <el-button plain @click="fillRecommendedCallbackUrl">生成推荐地址</el-button>
              <el-button plain @click="copyText(formData.callbackUrl || '', '已复制回调地址')">复制</el-button>
            </div>
            <div
              v-if="formData.callbackUrl && !isSafePublicHttpUrl(formData.callbackUrl)"
              class="mt-4px text-12px text-red-500"
            >
              回调地址必须为公网可访问的 HTTPS/HTTP 地址，禁止 localhost 或内网 IP。
            </div>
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
                placeholder="例如：X-Signature / Event-Sign"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="OAuth 授权域名">
          <div class="w-full">
            <div class="mb-8px flex flex-wrap gap-6px">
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
            <div class="mb-8px flex flex-wrap gap-6px">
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

        <el-form-item label="白名单提交确认" required>
          <el-checkbox
            v-model="guide.whitelistConfig.whitelistConfirmed"
            data-testid="checkbox-whitelist-confirmed"
          >
            我已将上述出口 IP 与回调域名提交至第三方平台后台并确认生效
          </el-checkbox>
        </el-form-item>
      </el-form>

      <el-collapse class="mt-16px">
        <el-collapse-item title="高级配置预览（只读 extraConfig 结构，供研发排查）" name="json-preview">
          <pre class="max-h-220px overflow-auto rounded-6px bg-gray-900 p-12px text-12px text-gray-100">{{
            extraConfigPreview
          }}</pre>
        </el-collapse-item>
      </el-collapse>
    </div>

    <!-- Step 4: 接入预检与启用 -->
    <div v-show="activeStep === 4" data-testid="wizard-step-4">
      <div class="mb-16px flex flex-wrap items-center justify-between gap-12px rounded-8px border border-gray-200 bg-gray-50 p-16px">
        <div class="flex items-center gap-16px">
          <el-progress
            type="circle"
            :width="72"
            :percentage="preflightResult?.readinessPercent ?? liveReadinessPercent"
            :status="preflightResult?.passed ? 'success' : preflightResult ? 'exception' : undefined"
          />
          <div>
            <div class="flex items-center gap-8px">
              <span class="text-15px font-600 text-gray-900">
                {{ preflightResult?.passed ? '接入预检已通过' : '接入预检待完善' }}
              </span>
              <el-tag v-if="preflightResult" :type="stageTagType(preflightResult.onboardingStage)" size="small">
                {{ preflightResult.onboardingStageLabel }}
              </el-tag>
            </div>
            <div class="mt-4px text-12px text-gray-600">
              {{ preflightResult?.summary || '点击右侧按钮执行完整接入预检。' }}
            </div>
            <div v-if="preflightResult" class="mt-6px flex flex-wrap gap-10px text-12px">
              <span class="text-red-600">阻断项：{{ preflightResult.blockingCount }}</span>
              <span class="text-amber-600">优化建议：{{ preflightResult.warningCount }}</span>
              <span class="text-emerald-600">已通过：{{ preflightResult.passedCount }}</span>
              <span class="text-gray-400">检查时间：{{ preflightResult.checkedAt }}</span>
            </div>
          </div>
        </div>
        <el-button type="primary" plain :loading="preflightLoading" @click="runPreflight">
          重新运行预检
        </el-button>
      </div>

      <div v-loading="preflightLoading" class="space-y-8px">
        <div
          v-for="item in preflightResult?.items || []"
          :key="item.code"
          :data-testid="`preflight-item-${item.code}`"
          class="flex flex-wrap items-center justify-between gap-10px rounded-8px border px-14px py-10px"
          :class="
            item.level === 'BLOCK'
              ? 'border-red-200 bg-red-50/60'
              : item.level === 'WARN'
                ? 'border-amber-200 bg-amber-50/60'
                : 'border-emerald-200 bg-emerald-50/40'
          "
        >
          <div class="min-w-0 flex-1">
            <div class="flex items-center gap-8px">
              <el-tag
                size="small"
                :type="item.level === 'BLOCK' ? 'danger' : item.level === 'WARN' ? 'warning' : 'success'"
              >
                {{ item.level === 'BLOCK' ? '阻断' : item.level === 'WARN' ? '建议' : '通过' }}
              </el-tag>
              <el-tag size="small" effect="plain" type="info">{{ item.category }}</el-tag>
              <span class="font-600 text-gray-800">{{ item.title }}</span>
            </div>
            <div class="mt-4px text-12px text-gray-600">{{ item.message }}</div>
          </div>
          <el-button
            v-if="item.level !== 'PASS'"
            size="small"
            :type="item.level === 'BLOCK' ? 'danger' : 'warning'"
            plain
            :data-testid="`btn-fix-${item.code}`"
            @click="goToStep(item.stepIndex)"
          >
            {{ item.actionLabel || '去修复' }}
          </el-button>
        </div>
      </div>

      <div class="mt-18px rounded-8px border border-gray-200 p-14px">
        <div class="flex flex-wrap items-center justify-between gap-12px">
          <div>
            <div class="text-14px font-600 text-gray-800">启用状态设置</div>
            <div class="mt-2px text-12px text-gray-500">
              <template v-if="preflightResult && !preflightResult.passed">
                当前仍有 {{ preflightResult.blockingCount }} 项阻断问题，建议先以「未启用草稿」保存并逐项修复。
              </template>
              <template v-else>
                预检已通过，启用后任务与资讯中心即可直接引用该平台档案。
              </template>
            </div>
          </div>
          <el-radio-group v-model="formData.status">
            <el-radio :value="1" :disabled="Boolean(preflightResult && !preflightResult.passed)">
              立即启用
            </el-radio>
            <el-radio :value="0">保存为未启用草稿</el-radio>
          </el-radio-group>
        </div>

        <div class="mt-12px flex flex-wrap items-center justify-between gap-8px border-t border-gray-100 pt-12px">
          <span class="text-12px text-gray-500">
            完成对接准备后，如需维护供应商加密密钥、推广位与返利规则，可前往「平台配置中心」继续配置。
          </span>
          <el-button link type="primary" @click="emit('open-platform-onboarding', formData.platformCode)">
            前往平台配置中心 →
          </el-button>
        </div>
      </div>
    </div>

    <template #footer>
      <div class="flex flex-wrap items-center justify-between gap-8px">
        <div>
          <el-button v-if="activeStep > 0" @click="goToStep(activeStep - 1)">上一步</el-button>
        </div>
        <div class="flex items-center gap-8px">
          <el-button @click="visible = false">取消</el-button>
          <el-button v-if="activeStep < 4" type="primary" data-testid="btn-next-step" @click="handleNextStep">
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
  type CpxPlatformOnboardingGuide,
  type CpxPlatformPreflightRespVO,
  type CpxPlatformProfileRespVO,
  type CpxPlatformProfileSaveVO,
  type CpxPlatformTemplateVO
} from '@/api/cpx/task'
import {
  ELIGIBILITY_STATUS_OPTIONS,
  MATERIAL_STATUS_OPTIONS,
  ONBOARDING_ROADMAP_STEPS,
  SIGN_ALGORITHM_OPTIONS,
  buildSaveModelFromProfile,
  buildSaveModelFromTemplate,
  cloneGuide,
  createEmptyGuide,
  isSafePublicHttpUrl,
  isValidDomain,
  isValidIpOrCidr,
  splitBatchEntries,
  stageTagType
} from '../model'

defineOptions({ name: 'CpxOnboardingWizardDrawer' })

const props = defineProps<{
  templates: CpxPlatformTemplateVO[]
}>()

const emit = defineEmits<{
  (e: 'saved'): void
  (e: 'open-platform-onboarding', platformCode?: string): void
}>()

const visible = ref(false)
const activeStep = ref(0)
const submitting = ref(false)
const savingDraft = ref(false)
const preflightLoading = ref(false)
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
  platformCode: [{ required: true, message: '请输入平台编码', trigger: 'blur' }],
  platformName: [{ required: true, message: '请输入平台名称', trigger: 'blur' }]
}

const matchedTemplate = computed(() =>
  props.templates.find(
    (t) =>
      t.templateCode === guide.value.templateCode ||
      (formData.platformCode && t.platformCode === formData.platformCode)
  )
)

const systemOutboundIps = computed(() => {
  const fromMatched = matchedTemplate.value?.systemOutboundIps || []
  if (fromMatched.length > 0) return fromMatched
  return props.templates[0]?.systemOutboundIps || []
})

const eligibilitySummary = computed(() => {
  const required = guide.value.eligibilityItems.filter((item) => item.required !== false)
  const done = required.filter((item) => item.status === 'SATISFIED' || item.status === 'NOT_APPLICABLE').length
  return { done, total: required.length }
})

const materialSummary = computed(() => {
  const required = guide.value.materialItems.filter((item) => item.required !== false)
  const done = required.filter((item) => item.status === 'READY' || item.status === 'VERIFIED').length
  return { done, total: required.length }
})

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
    materialSummary.value.total === 0
      ? 25
      : (materialSummary.value.done * 25) / materialSummary.value.total

  const wl = guide.value.whitelistConfig
  let wlScore = 0
  if (isSafePublicHttpUrl(formData.callbackUrl)) wlScore += 10
  const outboundValid =
    wl.serverOutboundIps.length > 0 && wl.serverOutboundIps.every((ip) => isValidIpOrCidr(ip))
  if (outboundValid) wlScore += 8
  const allWlValid =
    outboundValid &&
    wl.platformCallbackIps.every((ip) => isValidIpOrCidr(ip)) &&
    wl.oauthRedirectDomains.every((d) => isValidDomain(d)) &&
    wl.safeDomains.every((d) => isValidDomain(d))
  if (wl.whitelistConfirmed && allWlValid) wlScore += 7

  return Math.min(100, Math.round(baseScore + eligScore + matScore + wlScore))
})

const extraConfigPreview = computed(() => {
  let base: Record<string, unknown> = {}
  if (formData.extraConfig?.trim()) {
    try {
      base = JSON.parse(formData.extraConfig)
    } catch {
      base = { legacyRawExtraConfig: formData.extraConfig }
    }
  }
  return JSON.stringify({ ...base, onboardingGuide: guide.value }, null, 2)
})

// Custom checklist inputs
const newEligibility = reactive({ title: '', category: '合规资质', required: true })
const newMaterial = reactive({ title: '', obtainPath: '', required: true, sensitive: false })

// Whitelist tag inputs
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
}

const openCreate = (template?: CpxPlatformTemplateVO, initialStep = 0) => {
  resetInputs()
  const model = buildSaveModelFromTemplate(template || props.templates[0])
  Object.assign(formData, model)
  formData.onboardingGuide = cloneGuide(model.onboardingGuide)
  activeStep.value = initialStep
  visible.value = true
  if (initialStep === 4) {
    void runPreflight()
  }
}

const openEdit = (profile: CpxPlatformProfileRespVO, initialStep = 0) => {
  resetInputs()
  const model = buildSaveModelFromProfile(profile)
  Object.assign(formData, model)
  formData.onboardingGuide = cloneGuide(model.onboardingGuide)
  activeStep.value = initialStep
  visible.value = true
  if (initialStep === 4) {
    void runPreflight()
  }
}

const applyTemplate = (tpl: CpxPlatformTemplateVO) => {
  const fresh = buildSaveModelFromTemplate(tpl)
  if (!formData.id) {
    formData.platformCode = fresh.platformCode
    formData.platformName = fresh.platformName
  }
  formData.supportedMethods = fresh.supportedMethods
  if (!formData.apiBaseUrl) {
    formData.apiBaseUrl = fresh.apiBaseUrl
  }
  if (!formData.callbackUrl) {
    formData.callbackUrl = fresh.callbackUrl
  }
  if (!formData.importTemplate) {
    formData.importTemplate = fresh.importTemplate
  }
  formData.onboardingGuide = cloneGuide(fresh.onboardingGuide)
  ElMessage.success(`已套用「${tpl.platformName}」接入模板`)
}

const markAllEligibilitySatisfied = () => {
  guide.value.eligibilityItems.forEach((item) => {
    item.status = 'SATISFIED'
  })
}

const markAllMaterialsReady = () => {
  guide.value.materialItems.forEach((item) => {
    item.status = 'VERIFIED'
  })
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
    required: newEligibility.required,
    status: 'PENDING',
    custom: true
  })
  newEligibility.title = ''
}

const addCustomMaterial = () => {
  const title = newMaterial.title.trim()
  if (!title) {
    ElMessage.warning('请输入材料名称')
    return
  }
  guide.value.materialItems.push({
    key: `custom_mat_${Date.now()}`,
    title,
    obtainPath: newMaterial.obtainPath.trim() || undefined,
    required: newMaterial.required,
    sensitive: newMaterial.sensitive,
    status: 'NOT_READY',
    custom: true
  })
  newMaterial.title = ''
  newMaterial.obtainPath = ''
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
    matchedTemplate.value?.systemCallbackBaseUrl?.replace(/\/+$/, '') ||
    props.templates[0]?.systemCallbackBaseUrl?.replace(/\/+$/, '') ||
    'https://your-domain.example.com'
  const code = formData.platformCode?.trim() || matchedTemplate.value?.platformCode || 'custom'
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

const goToStep = (step: number) => {
  activeStep.value = step
  if (step === 4) {
    void runPreflight()
  }
}

const handleNextStep = async () => {
  if (activeStep.value === 0) {
    await baseFormRef.value?.validate()
  }
  goToStep(Math.min(4, activeStep.value + 1))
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
    await nextTick()
    await baseFormRef.value?.validate()
    return
  }
  if (enableAfterSave) {
    await runPreflight()
    if (!preflightResult.value?.passed) {
      ElMessage.warning('存在未修复的阻断项，请先修复或选择「保存为草稿」')
      return
    }
  }

  const targetStatus = enableAfterSave ? 1 : formData.status === 1 && preflightResult.value?.passed ? 1 : 0
  const payload = buildSubmitPayload(targetStatus)
  if (enableAfterSave) {
    submitting.value = true
  } else {
    savingDraft.value = true
  }
  try {
    if (payload.id) {
      await CpxTaskApi.updatePlatformProfile(payload)
      ElMessage.success(enableAfterSave ? '平台档案已更新并启用' : '接入草稿已保存')
    } else {
      await CpxTaskApi.createPlatformProfile(payload)
      ElMessage.success(enableAfterSave ? '平台档案已创建并启用' : '平台接入草稿已创建')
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
