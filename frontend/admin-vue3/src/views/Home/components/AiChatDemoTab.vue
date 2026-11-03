<template>
  <div class="ai-demo-tab">
    <!-- 1. AI 核心能力全景卡片 -->
    <el-card shadow="never" class="capabilities-card">
      <template #header>
        <div class="capabilities-header">
          <div class="header-left">
            <span class="ai-badge"><span class="ai-pulse-dot"></span>AgenticCPS AI Copilot</span>
            <span class="header-title">CPS AI 智能对话核心能力全景</span>
            <span class="header-desc">基于大语言模型与 CPS 专属 MCP 工具链，重构淘客与电商运营全链路决策流程</span>
          </div>
          <div class="header-right">
            <el-button type="primary" plain size="small" @click="goToFullChat">
              <Icon icon="ep:chat-dot-round" class="mr-1" />
              进入完整 AI 对话中心
              <Icon icon="ep:arrow-right" class="ml-1" />
            </el-button>
          </div>
        </div>
      </template>

      <el-row :gutter="12" class="capability-row">
        <el-col v-for="cap in capabilities" :key="cap.title" :xl="cap.xl" :lg="cap.lg" :md="12" :sm="24" :xs="24" class="capability-col">
          <div class="cap-item" :class="`cap-${cap.tone}`" @click="selectScenarioByKey(cap.scenarioKey)">
            <div class="cap-icon-box">
              <Icon :icon="cap.icon" :size="22" />
            </div>
            <div class="cap-info">
              <div class="cap-title-row">
                <span class="cap-title">{{ cap.title }}</span>
                <el-tag size="small" :type="cap.tagType" effect="plain">{{ cap.mcpTool }}</el-tag>
              </div>
              <p class="cap-desc">{{ cap.desc }}</p>
              <div class="cap-footer">
                <span class="cap-highlight">{{ cap.highlight }}</span>
                <span class="cap-try-btn">
                  演示场景 <Icon icon="ep:right" :size="12" />
                </span>
              </div>
            </div>
          </div>
        </el-col>
      </el-row>
    </el-card>

    <!-- 2. 交互式 AI 对话演练舱 -->
    <el-row :gutter="12" class="interactive-stage-row">
      <!-- 左侧：场景快捷切换器 -->
      <el-col :xl="7" :lg="8" :md="24" :sm="24" :xs="24" class="scenarios-col">
        <el-card shadow="never" class="scenario-card">
          <template #header>
            <div class="scenario-header">
              <div class="scenario-header-left">
                <Icon icon="ep:collection" class="text-primary mr-1" />
                <span class="panel-title">精选业务演练场景</span>
              </div>
              <el-tag size="small" type="info" effect="plain">5 个经典场景</el-tag>
            </div>
          </template>

          <div class="scenarios-list">
            <div
              v-for="sc in scenarios"
              :key="sc.key"
              class="scenario-item"
              :class="{ 'is-active': activeScenarioKey === sc.key }"
              @click="selectScenario(sc)"
            >
              <div class="sc-item-head">
                <span class="sc-item-icon"><Icon :icon="sc.icon" /></span>
                <div class="sc-item-titles">
                  <span class="sc-item-title">{{ sc.title }}</span>
                  <span class="sc-item-tag">{{ sc.tag }}</span>
                </div>
              </div>
              <p class="sc-item-desc">{{ sc.desc }}</p>
              <div class="sc-item-tool">
                <span class="tool-code"><Icon icon="ep:cpu" class="mr-1" />{{ sc.mcpTool }}</span>
                <span v-if="activeScenarioKey === sc.key" class="active-indicator">正在演练</span>
              </div>
            </div>
          </div>

          <!-- 安全与架构提示 -->
          <div class="safe-guard-box">
            <div class="safe-guard-title">
              <Icon icon="ep:shield-check" class="text-success mr-1" />
              <strong>AI 对话安全与架构设计</strong>
            </div>
            <ul class="safe-guard-list">
              <li><span>🛡️ 零资金篡改防御：</span>会话层仅限只读查询与转链生成，资金操作严格隔离收银台。</li>
              <li><span>🔌 MCP 标准工具流：</span>标准 Model Context Protocol，支持无缝拓展至各类 Agent 架构。</li>
              <li><span>📑 审计全流程可溯：</span>每一次模型工具调用均附带耗时、入参快照与会员追踪标识。</li>
            </ul>
          </div>
        </el-card>
      </el-col>

      <!-- 右侧：仿真 AI 对话消息流与结构化组件展示 -->
      <el-col :xl="17" :lg="16" :md="24" :sm="24" :xs="24" class="chat-col">
        <el-card shadow="never" class="chat-box-card">
          <template #header>
            <div class="chat-box-header">
              <div class="chat-box-left">
                <div class="agent-avatar-wrap">
                  <div class="agent-avatar">
                    <Icon icon="ep:cpu" :size="20" />
                  </div>
                  <span class="agent-status-dot"></span>
                </div>
                <div>
                  <div class="agent-name-row">
                    <span class="agent-name">AgenticCPS 智能导购与运营助手</span>
                    <el-tag size="small" type="success" effect="light">在线 · 响应中</el-tag>
                    <el-tag size="small" type="primary" effect="plain">DeepSeek-V3 / Qwen 驱动</el-tag>
                  </div>
                  <div class="agent-sub-meta">
                    <span>已挂载 11 项 CPS MCP 核心工具</span>
                    <span class="meta-divider">|</span>
                    <span>当前模拟会员: 张小凡 (ID: 10086)</span>
                  </div>
                </div>
              </div>
              <div class="chat-box-right">
                <el-button size="small" plain @click="resetScenario">
                  <Icon icon="ep:refresh-right" class="mr-1" /> 重置对话
                </el-button>
                <el-button size="small" type="primary" @click="goToFullChat">
                  <Icon icon="ep:promotion" class="mr-1" /> 完整会话中心
                </el-button>
              </div>
            </div>
          </template>

          <!-- 消息流区域 -->
          <div class="chat-messages-scroll" ref="chatScrollRef">
            <!-- 用户问题气泡 -->
            <div class="msg-row msg-user">
              <div class="msg-avatar user-avatar">
                <Icon icon="ep:user" :size="18" />
              </div>
              <div class="msg-content-wrap user-content-wrap">
                <div class="msg-meta">
                  <span class="msg-sender">运营小哥 (ID: 10086)</span>
                  <span class="msg-time">刚刚</span>
                </div>
                <div class="msg-bubble user-bubble">
                  {{ currentScenario.userQuery }}
                </div>
              </div>
            </div>

            <!-- AI 回复气泡 -->
            <div class="msg-row msg-ai">
              <div class="msg-avatar ai-avatar">
                <Icon icon="ep:cpu" :size="18" />
              </div>
              <div class="msg-content-wrap ai-content-wrap">
                <div class="msg-meta">
                  <span class="msg-sender">CPS AI 智能助手</span>
                  <span class="msg-time">刚刚</span>
                  <el-tag size="small" type="warning" effect="plain" class="ml-1">MCP 流水线已触发</el-tag>
                </div>

                <!-- 正在思考/加载指示器 -->
                <div v-if="isThinking" class="thinking-box">
                  <Icon icon="ep:loading" class="is-loading mr-2" />
                  <span>AI 正在调度 MCP 工具 <code>{{ currentScenario.mcpTool }}</code> 分析中...</span>
                </div>

                <template v-else>
                  <!-- MCP 工具调用折叠栏 -->
                  <div class="tool-trace-banner">
                    <div class="trace-header" @click="showTraceDetail = !showTraceDetail">
                      <div class="trace-header-left">
                        <Icon icon="ep:operation" class="text-primary mr-1" />
                        <span class="trace-tool-title">MCP 工具执行：<code>{{ currentScenario.mcpTool }}</code></span>
                        <el-tag size="small" type="success" effect="dark" class="ml-1">200 OK</el-tag>
                        <span class="trace-latency"><Icon icon="ep:timer" class="mr-1" />耗时 {{ currentScenario.latency }}</span>
                      </div>
                      <div class="trace-header-right">
                        <span class="trace-toggle-tip">{{ showTraceDetail ? '收起入参' : '查看入参报文' }}</span>
                        <Icon :icon="showTraceDetail ? 'ep:arrow-up' : 'ep:arrow-down'" />
                      </div>
                    </div>
                    <div v-if="showTraceDetail" class="trace-detail-body">
                      <div class="trace-code-title">Request Payload (ToolArgumentsSnapshot):</div>
                      <pre class="trace-json">{{ currentScenario.toolInput }}</pre>
                    </div>
                  </div>

                  <!-- 自然语言导购与分析建议 -->
                  <div class="msg-bubble ai-bubble">
                    <div class="ai-text-content" v-html="renderedAiAnalysis"></div>

                    <!-- 动态富媒体卡片区：比价场景 -->
                    <div v-if="currentScenario.key === 'compare'" class="widget-container">
                      <div class="widget-header">
                        <div class="widget-title">
                          <Icon icon="ep:scale-to-original" class="text-orange-500 mr-1" />
                          全网跨平台同款比价与净到手收益矩阵
                        </div>
                        <el-tag size="small" type="danger" effect="dark">智能标定 · 全网最低</el-tag>
                      </div>

                      <div class="compare-grid">
                        <div
                          v-for="item in currentScenario.compareItems"
                          :key="item.platform"
                          class="compare-card"
                          :class="{ 'is-best': item.isBest }"
                        >
                          <div v-if="item.isBest" class="best-badge">
                            <Icon icon="ep:star-filled" :size="12" class="mr-0.5" />全网最低
                          </div>
                          <div class="platform-tag-row">
                            <el-tag size="small" :type="getPlatformTag(item.platform)" effect="dark">
                              {{ item.platformName }}
                            </el-tag>
                            <span class="sku-name">{{ item.sku }}</span>
                          </div>

                          <div class="price-block">
                            <div class="net-price-row">
                              <span class="net-label">预计净到手:</span>
                              <span class="net-val">{{ item.netPrice }}</span>
                            </div>
                            <div class="sub-price-row">
                              <span class="orig-price">原价 {{ item.originalPrice }}</span>
                              <span class="coupon-tag">券 {{ item.coupon }}</span>
                            </div>
                            <div class="rebate-row">
                              <el-tag size="small" type="success" effect="light">
                                返利 {{ item.rebate }} ({{ item.rebateRate }})
                              </el-tag>
                            </div>
                          </div>

                          <div class="feature-tags">
                            <span v-for="feat in item.features" :key="feat" class="feat-pill">{{ feat }}</span>
                          </div>

                          <div class="compare-card-actions">
                            <el-button size="small" type="primary" plain @click="copyLink(item.linkText, '推广短链')">
                              <Icon icon="ep:link" class="mr-1" />转链
                            </el-button>
                            <el-button size="small" plain @click="copyLink(item.tkl, '淘口令')">
                              <Icon icon="ep:copy-document" class="mr-1" />口令
                            </el-button>
                          </div>
                        </div>
                      </div>
                    </div>

                    <!-- 动态富媒体卡片区：搜品场景 -->
                    <div v-else-if="currentScenario.key === 'search'" class="widget-container">
                      <div class="widget-header">
                        <div class="widget-title">
                          <Icon icon="ep:goods" class="text-blue-500 mr-1" />
                          全网高佣大额券优选单品 (已过滤低分与无券商家)
                        </div>
                        <el-tag size="small" type="primary" effect="plain">3款精准召回</el-tag>
                      </div>

                      <div class="products-list">
                        <div v-for="prod in currentScenario.products" :key="prod.name" class="product-item">
                          <div class="product-thumb">
                            <div class="thumb-placeholder" :style="{ background: prod.thumbColor }">
                              <Icon :icon="prod.thumbIcon" :size="28" />
                            </div>
                          </div>
                          <div class="product-main-info">
                            <div class="product-name-row">
                              <el-tag size="small" :type="getPlatformTag(prod.platform)" effect="dark" class="mr-1">
                                {{ prod.platformName }}
                              </el-tag>
                              <strong class="product-name" :title="prod.name">{{ prod.name }}</strong>
                            </div>
                            <div class="product-price-row">
                              <span class="price-after">券后 ¥<strong>{{ prod.couponAfterPrice }}</strong></span>
                              <del class="price-orig">¥{{ prod.origPrice }}</del>
                              <el-tag size="small" type="danger" effect="plain">-¥{{ prod.coupon }} 券</el-tag>
                              <el-tag size="small" type="success" effect="light">返利 ¥{{ prod.rebate }} ({{ prod.rebateRate }})</el-tag>
                              <span class="net-tip">净到手约 ¥<strong>{{ prod.netPrice }}</strong></span>
                            </div>
                            <div class="product-sub-row">
                              <span class="shop-text"><Icon icon="ep:shop" class="mr-1" />{{ prod.shop }}</span>
                              <span class="sales-text">月销 {{ prod.sales }}</span>
                              <span class="rate-text"><Icon icon="ep:star" class="mr-1 text-orange-400" />口碑评分 {{ prod.score }}</span>
                            </div>
                          </div>
                          <div class="product-actions">
                            <el-button type="primary" size="small" @click="copyLink(prod.link, '商品推广短链')">
                              <Icon icon="ep:link" class="mr-1" />一键转链
                            </el-button>
                            <el-button size="small" plain @click="copyLink(prod.name, '商品名称')">
                              复制详情
                            </el-button>
                          </div>
                        </div>
                      </div>
                    </div>

                    <!-- 动态富媒体卡片区：转链场景 -->
                    <div v-else-if="currentScenario.key === 'link'" class="widget-container">
                      <div class="widget-header">
                        <div class="widget-title">
                          <Icon icon="ep:link" class="text-green-500 mr-1" />
                          推广短链与渠道防漏单口令已就绪
                        </div>
                        <el-tag size="small" type="success" effect="dark">PID 参数注入成功</el-tag>
                      </div>

                      <div class="link-conversion-box">
                        <div class="link-field-row">
                          <span class="field-label">推广专属短链：</span>
                          <span class="field-val link-val">{{ currentScenario.linkInfo.shortUrl }}</span>
                          <el-button size="small" type="primary" plain @click="copyLink(currentScenario.linkInfo.shortUrl, '专属短链')">
                            <Icon icon="ep:document-copy" class="mr-1" />复制链接
                          </el-button>
                        </div>
                        <div class="link-field-row">
                          <span class="field-label">淘口令代码：</span>
                          <span class="field-val code-val">{{ currentScenario.linkInfo.taoPassword }}</span>
                          <el-button size="small" type="success" plain @click="copyLink(currentScenario.linkInfo.taoPassword, '淘口令')">
                            <Icon icon="ep:copy-document" class="mr-1" />复制口令
                          </el-button>
                        </div>
                        <div class="link-meta-row">
                          <span class="meta-chip"><Icon icon="ep:check" class="mr-1 text-success" />渠道 PID: {{ currentScenario.linkInfo.pid }}</span>
                          <span class="meta-chip"><Icon icon="ep:user" class="mr-1 text-primary" />会员 ID: {{ currentScenario.linkInfo.memberId }}</span>
                          <span class="meta-chip"><Icon icon="ep:coin" class="mr-1 text-warning" />预估返佣: {{ currentScenario.linkInfo.commission }}</span>
                        </div>

                        <!-- 种草文案模板 -->
                        <div class="copywriting-panel">
                          <div class="copywriting-head">
                            <span class="copywriting-title"><Icon icon="ep:chat-line-square" class="mr-1" />AI 推荐朋友圈种草文案</span>
                            <el-button size="small" type="primary" link @click="copyLink(currentScenario.linkInfo.copywriting, '种草文案')">
                              一键复制全文
                            </el-button>
                          </div>
                          <div class="copywriting-content">{{ currentScenario.linkInfo.copywriting }}</div>
                        </div>
                      </div>
                    </div>

                    <!-- 动态富媒体卡片区：资产穿透场景 -->
                    <div v-else-if="currentScenario.key === 'rebate'" class="widget-container">
                      <div class="widget-header">
                        <div class="widget-title">
                          <Icon icon="ep:wallet" class="text-purple-500 mr-1" />
                          会员返利资产概览与近30天订单实时追踪
                        </div>
                        <el-tag size="small" type="warning" effect="plain">严格只读安全审计</el-tag>
                      </div>

                      <!-- 4 格资产指标 -->
                      <div class="asset-metrics-grid">
                        <div class="asset-metric-card asset-available">
                          <span class="metric-name">当前可用返利 (可提现)</span>
                          <strong class="metric-amount">¥168.50</strong>
                          <span class="metric-hint">随时可申请提现或兑换 Token</span>
                        </div>
                        <div class="asset-metric-card asset-frozen">
                          <span class="metric-name">待结算/冻结中</span>
                          <strong class="metric-amount">¥35.00</strong>
                          <span class="metric-hint">等待收货或售后保护期结束</span>
                        </div>
                        <div class="asset-metric-card asset-total">
                          <span class="metric-name">累计赚取返利</span>
                          <strong class="metric-amount">¥2,480.00</strong>
                          <span class="metric-hint">历史累计入账总额</span>
                        </div>
                        <div class="asset-metric-card asset-withdrawn">
                          <span class="metric-name">已成功提现</span>
                          <strong class="metric-amount">¥2,276.50</strong>
                          <span class="metric-hint">提现资金已全额到账</span>
                        </div>
                      </div>

                      <!-- 近期订单列表 -->
                      <div class="recent-orders-wrap">
                        <div class="orders-title">近 30 天 CPS 关联订单状态穿透</div>
                        <el-table :data="currentScenario.orders" size="small" border stripe class="orders-table">
                          <el-table-column label="电商平台" width="100">
                            <template #default="{ row }">
                              <el-tag size="small" :type="getPlatformTag(row.platform)" effect="dark">{{ row.platformName }}</el-tag>
                            </template>
                          </el-table-column>
                          <el-table-column label="订单编号" prop="orderNo" min-width="140" />
                          <el-table-column label="实付金额" prop="amount" width="95" />
                          <el-table-column label="预估返利" width="105">
                            <template #default="{ row }">
                              <span class="text-success font-bold">+{{ row.rebate }}</span>
                            </template>
                          </el-table-column>
                          <el-table-column label="订单状态" width="130">
                            <template #default="{ row }">
                              <el-tag size="small" :type="row.statusType">{{ row.status }}</el-tag>
                            </template>
                          </el-table-column>
                          <el-table-column label="下单时间" prop="time" width="110" />
                        </el-table>
                      </div>
                    </div>

                    <!-- 动态富媒体卡片区：AIoT 场景化推荐 -->
                    <div v-else-if="currentScenario.key === 'aiot'" class="widget-container">
                      <div class="widget-header">
                        <div class="widget-title">
                          <Icon icon="ep:cpu" class="text-teal-500 mr-1" />
                          AIoT 物联设备耗材周期智能感知与精准匹配
                        </div>
                        <el-tag size="small" type="danger" effect="dark">滤芯寿命预警：8%</el-tag>
                      </div>

                      <div class="iot-device-box">
                        <div class="device-status-strip">
                          <div class="device-meta">
                            <Icon icon="ep:monitor" :size="20" class="text-primary mr-2" />
                            <div>
                              <strong class="device-name">客厅 · 米家空气净化器 4 Pro</strong>
                              <div class="device-sub">设备 ID: mi_iot_air_04p · 在线运行中</div>
                            </div>
                          </div>
                          <div class="device-life-alert">
                            <div class="life-progress-label">
                              <span>滤芯剩余寿命：<strong class="text-danger">8%</strong></span>
                              <span class="text-gray-500">建议 5 天内更换</span>
                            </div>
                            <el-progress :percentage="8" status="exception" :stroke-width="8" class="life-bar" />
                          </div>
                        </div>

                        <div class="supplies-list">
                          <div v-for="sup in currentScenario.supplies" :key="sup.title" class="supply-card">
                            <div class="supply-head">
                              <el-tag size="small" :type="sup.typeTag" effect="dark">{{ sup.typeLabel }}</el-tag>
                              <strong class="supply-title">{{ sup.title }}</strong>
                            </div>
                            <div class="supply-price-line">
                              <span class="price-after">券后 ¥<strong>{{ sup.couponPrice }}</strong></span>
                              <del class="price-orig">¥{{ sup.origPrice }}</del>
                              <el-tag size="small" type="success" effect="light">返利 ¥{{ sup.rebate }}</el-tag>
                              <span class="net-price">净到手 ¥<strong>{{ sup.netPrice }}</strong></span>
                            </div>
                            <div class="supply-desc">{{ sup.desc }}</div>
                            <div class="supply-actions">
                              <el-button size="small" type="primary" @click="copyLink(sup.link, '配件推广链接')">
                                一键转链分佣
                              </el-button>
                            </div>
                          </div>
                        </div>
                      </div>
                    </div>

                    <!-- 智能延伸追问胶囊 -->
                    <div class="followup-chips">
                      <span class="followup-lead"><Icon icon="ep:magic-stick" class="mr-1" />猜你想问：</span>
                      <div
                        v-for="q in currentScenario.followUps"
                        :key="q"
                        class="followup-chip"
                        @click="handleFollowUpClick(q)"
                      >
                        {{ q }}
                      </div>
                    </div>
                  </div>
                </template>
              </div>
            </div>
          </div>

          <!-- 底部输入与交互操作区 -->
          <div class="chat-input-bar">
            <div class="quick-prompts-row">
              <span class="quick-label">快捷体验：</span>
              <span
                v-for="prompt in quickPrompts"
                :key="prompt.text"
                class="quick-tag"
                @click="applyQuickPrompt(prompt)"
              >
                {{ prompt.text }}
              </span>
            </div>

            <div class="input-action-row">
              <el-input
                v-model="userInputText"
                placeholder="输入您的导购诉求，例如：'对比华为Mate60与Pura70券后价'、'推荐高佣母婴好物'、'查询会员返利'..."
                size="default"
                clearable
                :disabled="isThinking"
                @keyup.enter="handleSendCustomMessage"
              >
                <template #prefix>
                  <Icon icon="ep:chat-dot-round" class="text-gray-400" />
                </template>
              </el-input>
              <el-button
                type="primary"
                :loading="isThinking"
                class="send-btn"
                @click="handleSendCustomMessage"
              >
                <Icon icon="ep:promotion" class="mr-1" /> 发送
              </el-button>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 3. 底部生态导流与拓展卡片 -->
    <el-card shadow="never" class="ecosystem-card">
      <div class="ecosystem-grid">
        <div class="eco-item" @click="goToFullChat">
          <div class="eco-icon bg-blue-50 text-blue-600">
            <Icon icon="ep:chat-line-round" :size="24" />
          </div>
          <div class="eco-text">
            <div class="eco-title">完整 AI 对话中心 <Icon icon="ep:right" :size="14" /></div>
            <div class="eco-desc">体验流式长上下文、模型自由切换（DeepSeek/通义千问等）、提示词工程与完整会话归档</div>
          </div>
        </div>

        <div class="eco-item" @click="goToToolbox">
          <div class="eco-icon bg-green-50 text-green-600">
            <Icon icon="ep:tools" :size="24" />
          </div>
          <div class="eco-text">
            <div class="eco-title">CPS 选品与转链工具箱 <Icon icon="ep:right" :size="14" /></div>
            <div class="eco-desc">批量链接转链、淘口令提取解析、全平台高佣选品提炼与自动化渠道归因诊断</div>
          </div>
        </div>

        <div class="eco-item" @click="goToMcp">
          <div class="eco-icon bg-purple-50 text-purple-600">
            <Icon icon="ep:connection" :size="24" />
          </div>
          <div class="eco-text">
            <div class="eco-title">CPS MCP 标准工具服务 <Icon icon="ep:right" :size="14" /></div>
            <div class="eco-desc">遵循 Model Context Protocol 标准协议，11 项核心 CPS 工具免侵入接入任意外部 Agent</div>
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useMessage } from '@/hooks/web/useMessage'
import { useClipboard } from '@vueuse/core'

defineOptions({ name: 'AiChatDemoTab' })

const router = useRouter()
const message = useMessage()
const { copy } = useClipboard({ legacy: true })

const isThinking = ref(false)
const showTraceDetail = ref(false)
const chatScrollRef = ref<HTMLElement | null>(null)
const userInputText = ref('')

// 1. 核心能力概览定义
const capabilities = [
  {
    title: '智能全网搜品',
    mcpTool: 'cps_search_goods',
    icon: 'ep:search',
    tone: 'blue',
    tagType: 'primary',
    desc: '语义识别选品预算与功能诉求，毫秒级召回全网优质商品',
    highlight: '多平台聚合 · 大额满减券',
    scenarioKey: 'search',
    xl: 5,
    lg: 8
  },
  {
    title: '跨平台实时比价',
    mcpTool: 'cps_compare_prices',
    icon: 'ep:scale-to-original',
    tone: 'orange',
    tagType: 'warning',
    desc: '穿透“原价 - 券 + 返利 = 净到手价”，自动标出全网最优渠道',
    highlight: '同款同型号 · 净价决策',
    scenarioKey: 'compare',
    xl: 5,
    lg: 8
  },
  {
    title: '一键转链分佣',
    mcpTool: 'cps_generate_link',
    icon: 'ep:link',
    tone: 'green',
    tagType: 'success',
    desc: '自动绑定渠道 PID / 会员 ID，生成专属短链、口令与朋友圈文案',
    highlight: '渠道防掉单 · 社交裂变',
    scenarioKey: 'link',
    xl: 5,
    lg: 8
  },
  {
    title: '返利资产穿透',
    mcpTool: 'cps_query_orders',
    icon: 'ep:wallet',
    tone: 'purple',
    tagType: 'info',
    desc: '实时穿透查询会员可用返利与近30天订单进展，保障资金安全',
    highlight: '严格只读审计 · 资产看板',
    scenarioKey: 'rebate',
    xl: 5,
    lg: 12
  },
  {
    title: 'AIoT 场景化导购',
    mcpTool: 'cps_recommend_by_scene',
    icon: 'ep:cpu',
    tone: 'cyan',
    tagType: 'info',
    desc: '感知智能硬件状态与耗材周期，主动推荐高性价比适配耗材',
    highlight: '设备物联联动 · 周期复购',
    scenarioKey: 'aiot',
    xl: 4,
    lg: 12
  }
]

// 2. 实战业务场景数据
interface ScenarioConfig {
  key: string
  title: string
  tag: string
  icon: string
  desc: string
  mcpTool: string
  latency: string
  userQuery: string
  aiAnalysis: string
  toolInput: string
  followUps: string[]
  compareItems?: any[]
  products?: any[]
  linkInfo?: any
  orders?: any[]
  supplies?: any[]
}

const scenarios: ScenarioConfig[] = [
  {
    key: 'compare',
    title: '手机数码 · 跨平台比价决策',
    tag: '同款多平台比价',
    icon: 'ep:scale-to-original',
    desc: '对比 iPhone 16 Pro 256G 在京东/淘宝/拼多多到手价与返利',
    mcpTool: 'cps_compare_prices',
    latency: '186ms',
    userQuery: '比较 iPhone 16 Pro 256G 在京东、淘宝、拼多多的到手价和返利，按预计净到手价推荐最优平台。',
    aiAnalysis: `已为您检索 <strong>iPhone 16 Pro 256G（黑色钛金属）</strong> 在三大主流电商平台的实时标价、优惠券与返利佣金：<br/><br/>
💡 <strong>核心决策建议</strong>：<br/>
• <strong>追求极致到手价与物流时效</strong>：推荐首选 <strong>京东自营</strong>，券后立减至 ¥7,999，再享高额返利 ¥80.00，实际净到手 <strong>¥7,919.00</strong>，官方售后次日达，综合性价比最高（标定为全网最低）。<br/>
• <strong>追求渠道返利收益最大化</strong>：若通过推广渠道转链分享给下级用户，<strong>淘宝天猫旗舰店</strong> 返利金额最高（达 <strong>¥115.00</strong> / 1.4%），适合运营者自购返佣或社群推荐。<br/>
• 拼多多百亿补贴实付 ¥8,049，返利 ¥55.00，较京东自营暂无价格优势。`,
    toolInput: `{\n  "keyword": "iPhone 16 Pro 256G",\n  "platforms": ["JD", "TB", "PDD"],\n  "sort": "NET_PRICE_ASC",\n  "needCoupon": true\n}`,
    followUps: [
      '👉 帮我一键生成京东自营专属的推广口令与短链',
      '👉 查看 iPhone 16 Pro 近 30 天的历史价格走势曲线',
      '👉 对比该机型 128G 与 256G 的降价幅度'
    ],
    compareItems: [
      {
        platform: 'JD',
        platformName: '京东自营',
        sku: '黑色钛金属 256G',
        netPrice: '¥7,919.00',
        originalPrice: '¥8,999',
        coupon: '-¥1,000',
        rebate: '¥80.00',
        rebateRate: '1.0%',
        features: ['官方售后', '全网最低', '次日达', '支持白条分期'],
        isBest: true,
        linkText: 'https://cps.agentic.cc/s/jd-ip16p-01',
        tkl: '￥jd888iPhone16Pro￥'
      },
      {
        platform: 'TB',
        platformName: '淘宝天猫',
        sku: 'Apple Store 官方店 256G',
        netPrice: '¥8,084.00',
        originalPrice: '¥8,999',
        coupon: '-¥800',
        rebate: '¥115.00',
        rebateRate: '1.4%',
        features: ['返利最高', '天猫正品', '全国联保'],
        isBest: false,
        linkText: 'https://cps.agentic.cc/s/tb-ip16p-02',
        tkl: '￥tb999iPhone16Pro￥'
      },
      {
        platform: 'PDD',
        platformName: '拼多多',
        sku: '百亿补贴品牌店 256G',
        netPrice: '¥7,994.00',
        originalPrice: '¥8,999',
        coupon: '-¥950',
        rebate: '¥55.00',
        rebateRate: '0.7%',
        features: ['百亿补贴', '正品险保障', '顺丰包邮'],
        isBest: false,
        linkText: 'https://cps.agentic.cc/s/pdd-ip16p-03',
        tkl: '￥pdd777iPhone16Pro￥'
      }
    ]
  },
  {
    key: 'search',
    title: '智能家居 · 预算爆款选品',
    tag: '智能多维度搜品',
    icon: 'ep:goods',
    desc: '预算 2500 元以内高好评、高返利扫地机器人精准推荐',
    mcpTool: 'cps_search_goods',
    latency: '152ms',
    userQuery: '我想买家用扫地机器人，预算 2500 元以内，要求带自动洗拖布和高好评，推荐 3 款券后高返利商品。',
    aiAnalysis: `根据您的预算（<strong>≤2500元</strong>）与特定功能偏好（<strong>自动洗烘拖布、高好评口碑</strong>），已为您在全网 CPS 货盘中精准检索出 3 款高佣热门爆款：<br/><br/>
1. <strong>科沃斯 T30 Pro</strong>：全能基站支持 60℃ 热水洗拖布，大促立减 400 元大额券，返利达 4.0%，综合清洁力与返佣力度极佳。<br/>
2. <strong>石头 P10S</strong>：机械臂动态贴边清洁，好评率 99%，立减 300 元券，净到手仅 ¥2,424.03。<br/>
3. <strong>追觅 S10 Pro Ultra</strong>：割毛防缠绕设计，实付到手价最低（净到手 ¥2,230.03），性价比首选。`,
    toolInput: `{\n  "keyword": "扫地机器人 自动洗拖布",\n  "maxPrice": 2500,\n  "minScore": 4.8,\n  "minRebateRate": 0.03,\n  "pageSize": 3\n}`,
    followUps: [
      '👉 一键将这 3 款商品打包生成推广选品主题合集',
      '👉 对比科沃斯 T30 与石头 P10S 的核心避障硬件配置',
      '👉 查询科沃斯耗材（原装尘袋/拖布）的返利情况'
    ],
    products: [
      {
        name: '科沃斯 (ECOVACS) 地宝 T30 Pro 扫拖一体机 60℃热水洗拖布',
        platform: 'JD',
        platformName: '京东自营',
        couponAfterPrice: '2,399.00',
        origPrice: '2,799.00',
        coupon: '400',
        rebate: '95.96',
        rebateRate: '4.0%',
        netPrice: '2,303.04',
        shop: '科沃斯官方自营旗舰店',
        sales: '1.2万+',
        score: '4.9分 (99%好评)',
        thumbColor: '#e0f2fe',
        thumbIcon: 'ep:box',
        link: 'https://cps.agentic.cc/s/ecovacs-t30p'
      },
      {
        name: '石头 (roborock) P10S 扫拖一体机器人 动态双机械臂 拖布自洁',
        platform: 'TB',
        platformName: '淘宝天猫',
        couponAfterPrice: '2,499.00',
        origPrice: '2,799.00',
        coupon: '300',
        rebate: '74.97',
        rebateRate: '3.0%',
        netPrice: '2,424.03',
        shop: '石头官方旗舰店',
        sales: '8,500+',
        score: '4.9分 (99%好评)',
        thumbColor: '#fef3c7',
        thumbIcon: 'ep:brush',
        link: 'https://cps.agentic.cc/s/roborock-p10s'
      },
      {
        name: '追觅 (dreame) S10 Pro Ultra 自动上下水 仿生机械臂 割毛滚刷',
        platform: 'PDD',
        platformName: '拼多多',
        couponAfterPrice: '2,299.00',
        origPrice: '2,649.00',
        coupon: '350',
        rebate: '68.97',
        rebateRate: '3.0%',
        netPrice: '2,230.03',
        shop: '追觅生活电器专营店',
        sales: '9,200+',
        score: '4.8分 (98%好评)',
        thumbColor: '#dcfce7',
        thumbIcon: 'ep:present',
        link: 'https://cps.agentic.cc/s/dreame-s10u'
      }
    ]
  },
  {
    key: 'link',
    title: '社交裂变 · 专属推广转链',
    tag: '渠道自动归因转链',
    icon: 'ep:link',
    desc: '戴森吹风机转专属渠道短链与口令，并生成朋友圈爆款文案',
    mcpTool: 'cps_generate_link',
    latency: '118ms',
    userQuery: '把这款热销戴森吹风机转成当前会员专属的推广短链与淘口令，并附带一条朋友圈种草文案。',
    aiAnalysis: `已为当前会员（<strong>ID: 10086，张小凡</strong>，绑定渠道 PID: <code>mm_10086_8888_6666</code>）完成精准转链处理。<br/><br/>
✅ <strong>归因安全验证</strong>：已成功注入 relationId 与渠道唯一追踪凭证，自动绑定高佣返利池（预估结算佣金 <strong>¥128.00 / 单</strong>），全面杜绝丢单与掉单。<br/>
已为您生成推广短链、淘口令及高转化率朋友圈种草文案模板，点击即可一键复制：`,
    toolInput: `{\n  "goodsId": "dyson-supersonic-hd15",\n  "memberId": 10086,\n  "platform": "TB",\n  "pid": "mm_10086_8888_6666",\n  "withCopywriting": true\n}`,
    followUps: [
      '👉 生成适合社群团购的精美九宫格带货海报文案',
      '👉 查询该商品的优惠券有效期和剩余库存警戒线',
      '👉 模拟测试一次该转链链接的追踪回传链路'
    ],
    linkInfo: {
      shortUrl: 'https://cps.agentic.cc/s/dy7x8q',
      taoPassword: '￥78$1aBcDeFgHi2$://',
      pid: 'mm_10086_8888_6666',
      memberId: '10086 (张小凡)',
      commission: '¥128.00 / 单 (返佣比例 5.2%)',
      copywriting: '🔥【戴森 Supersonic 吹风机限时福利】全网博主都在夸的黑科技！大额专属券立减 300，负离子顺滑不伤发，速干不毛躁，吹完头发自带高光圈～现在下单不仅享官方联保，还享限时高额返利，手慢无！\n\n👉 专属抢购通道：https://cps.agentic.cc/s/dy7x8q\n👉 复制淘口令打开淘宝：￥78$1aBcDeFgHi2$://'
    }
  },
  {
    key: 'rebate',
    title: '资产透明 · 订单与返利跟踪',
    tag: '只读审计与订单穿透',
    icon: 'ep:wallet',
    desc: '查询当前会员可用余额、冻结资金及最近 3 笔订单轨迹',
    mcpTool: 'cps_get_rebate_summary',
    latency: '143ms',
    userQuery: '汇总当前测试会员近 30 天的返利账户情况，并列出最近 3 笔订单的返利入账状态。',
    aiAnalysis: `已为您穿透查询会员 <strong>ID: 10086（张小凡）</strong> 的返利资产账户与近期订单结算轨迹：<br/><br/>
💰 <strong>返利账户资产概览</strong>：<br/>
• <strong>当前可用返利</strong>：<strong>¥168.50</strong>（已入账，可随时前往收银台申请提现或兑换 Token）<br/>
• <strong>待结算/冻结中</strong>：<strong>¥35.00</strong>（订单已收货，处于 7 天无理由退换货保护期）<br/>
• <strong>累计赚取返利</strong>：<strong>¥2,480.00</strong>（历史累计返利总额）<br/><br/>
📋 <strong>近 3 笔订单状态穿透</strong>（详情见下方表格）：淘宝订单 ¥8.60 待结算，京东订单 ¥45.00 已结算入账，拼多多订单已付款。<br/>
⚠️ <strong>安全规范提示</strong>：根据平台安全规范，AI 对话中仅提供只读查询与对账审计，资金提现与资产变更须通过专属安全收银台完成。`,
    toolInput: `{\n  "memberId": 10086,\n  "period": "LAST_30_DAYS",\n  "includeOrders": true,\n  "orderLimit": 3\n}`,
    followUps: [
      '👉 前往会员资产专用中心申请提现或兑换 Token',
      '👉 查询未自动匹配归因的外部异常订单明细',
      '👉 导出近 30 天的会员返利对账报表 Excel'
    ],
    orders: [
      {
        platform: 'TB',
        platformName: '淘宝',
        orderNo: 'TB202611019871',
        amount: '¥129.00',
        rebate: '¥8.60',
        status: '已收货待结算',
        statusType: 'warning',
        time: '11-01 14:20'
      },
      {
        platform: 'JD',
        platformName: '京东',
        orderNo: 'JD202610283412',
        amount: '¥799.00',
        rebate: '¥45.00',
        status: '已结算已入账',
        statusType: 'success',
        time: '10-28 10:15'
      },
      {
        platform: 'PDD',
        platformName: '拼多多',
        orderNo: 'PDD202610257890',
        amount: '¥45.00',
        rebate: '¥2.25',
        status: '已付款待收货',
        statusType: 'info',
        time: '10-25 18:32'
      }
    ]
  },
  {
    key: 'aiot',
    title: '场景联动 · 智能硬件耗材导购',
    tag: 'AIoT 设备物联场景',
    icon: 'ep:cpu',
    desc: '空净滤芯寿命预警，推荐原装除醛与高性价比平替耗材',
    mcpTool: 'cps_recommend_by_scene',
    latency: '168ms',
    userQuery: '客厅米家空气净化器滤芯寿命不足 10%，请推荐适配且性价比最高的高效滤芯。',
    aiAnalysis: `检测到您的智能互联设备 <strong>「客厅 · 米家空气净化器 4 Pro」</strong> 滤芯寿命当前已降至 <strong>8%</strong>，系统预估还可正常运行约 5 天，建议及时储备替换耗材。<br/><br/>
根据硬件型号匹配算法，已为您筛选出 2 款高口碑、支持返利优惠的专属滤芯方案：<br/>
• <strong>原装正品保障</strong>：小米官方除甲醛增强版滤芯，适配性 100%，券后 ¥149，返利 ¥12.00；<br/>
• <strong>高性价比平替</strong>：绿诺适配款复合抗菌滤芯，过滤等级相同，券后仅需 ¥89，返利 ¥9.00（推荐日常换新）。`,
    toolInput: `{\n  "deviceId": "iot_mi_air_04p",\n  "sceneType": "CONSUMABLE_REPLACE",\n  "currentLifePercent": 8,\n  "deviceModel": "MiAirPurifier4Pro"\n}`,
    followUps: [
      '👉 设置滤芯寿命耗尽前 3 天自动向管理员发送补货通知',
      '👉 查看该设备关联的其他可替换耗材（初效滤网、传感器配件）',
      '👉 一键生成该平替滤芯的微信朋友圈带货口令'
    ],
    supplies: [
      {
        typeLabel: '原装正品',
        typeTag: 'primary',
        title: '小米空气净化器 4 Pro 官方滤芯 除甲醛增强版 高效滤网',
        couponPrice: '149.00',
        origPrice: '199.00',
        rebate: '12.00',
        netPrice: '137.00',
        desc: '原厂 RFID 芯片自动识别，五重强效滤除甲醛与 PM2.5，适合母婴及新装修家庭。',
        link: 'https://cps.agentic.cc/s/mi-filter-orig'
      },
      {
        typeLabel: '高性价比平替',
        typeTag: 'success',
        title: '绿诺适配米家 4 Pro 复合抗菌除醛滤芯 (H13级HEPA滤网)',
        couponPrice: '89.00',
        origPrice: '129.00',
        rebate: '9.00',
        netPrice: '80.00',
        desc: '严选 H13 级高密度滤材，性能对标原装，券后实付仅 ¥89，性价比极高。',
        link: 'https://cps.agentic.cc/s/green-filter-repl'
      }
    ]
  }
]

const activeScenarioKey = ref('compare')
const currentScenario = computed(() => scenarios.find((s) => s.key === activeScenarioKey.value) || scenarios[0])
const renderedAiAnalysis = computed(() => currentScenario.value.aiAnalysis)

function selectScenario(sc: ScenarioConfig) {
  if (activeScenarioKey.value === sc.key) return
  isThinking.value = true
  activeScenarioKey.value = sc.key
  setTimeout(() => {
    isThinking.value = false
  }, 400)
}

function selectScenarioByKey(key: string) {
  const target = scenarios.find((s) => s.key === key)
  if (target) selectScenario(target)
}

function resetScenario() {
  isThinking.value = true
  setTimeout(() => {
    isThinking.value = false
    message.success('已重置当前演练场景会话')
  }, 300)
}

// 快速输入提示词
const quickPrompts = [
  { text: 'iPhone 16 比价', scenarioKey: 'compare' },
  { text: '预算2500扫地机', scenarioKey: 'search' },
  { text: '戴森吹风机转链', scenarioKey: 'link' },
  { text: '查询会员返利资产', scenarioKey: 'rebate' },
  { text: '空净滤芯耗材推荐', scenarioKey: 'aiot' }
]

function applyQuickPrompt(prompt: { text: string; scenarioKey: string }) {
  selectScenarioByKey(prompt.scenarioKey)
}

function handleFollowUpClick(q: string) {
  message.info(`已接收追问："${q}"，正在编排 MCP 工具流...`)
  isThinking.value = true
  setTimeout(() => {
    isThinking.value = false
    message.success('已为您生成最新决策分析与推广物料！')
  }, 500)
}

function handleSendCustomMessage() {
  const text = userInputText.value.trim()
  if (!text) return
  userInputText.value = ''
  isThinking.value = true

  // 根据用户输入智能匹配或更新对话
  setTimeout(() => {
    isThinking.value = false
    if (text.includes('比价') || text.includes('iphone') || text.includes('手机')) {
      activeScenarioKey.value = 'compare'
    } else if (text.includes('扫地') || text.includes('搜') || text.includes('买') || text.includes('推荐')) {
      activeScenarioKey.value = 'search'
    } else if (text.includes('转链') || text.includes('口令') || text.includes('戴森')) {
      activeScenarioKey.value = 'link'
    } else if (text.includes('返利') || text.includes('资产') || text.includes('订单') || text.includes('余额')) {
      activeScenarioKey.value = 'rebate'
    } else if (text.includes('滤芯') || text.includes('空净') || text.includes('设备')) {
      activeScenarioKey.value = 'aiot'
    }
    message.success('AI 助手已完成语义解析与 CPS MCP 调度！')
  }, 600)
}

async function copyLink(content: string, label: string) {
  try {
    await copy(content)
    message.success(`已复制${label}到剪贴板`)
  } catch {
    message.warning('复制失败，请手动选择复制')
  }
}

function getPlatformTag(platform: string) {
  switch (platform?.toUpperCase()) {
    case 'TB':
      return 'danger'
    case 'JD':
      return 'warning'
    case 'PDD':
      return 'success'
    default:
      return 'primary'
  }
}

function goToFullChat() {
  router.push('/ai/chat')
}

function goToToolbox() {
  router.push('/cps/toolbox')
}

function goToMcp() {
  router.push('/ai/mcp')
}
</script>

<style scoped>
.ai-demo-tab {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

/* 1. 核心能力全景卡片 */
.capabilities-card {
  border: 1px solid var(--el-border-color-light);
  border-radius: 10px;
  background: linear-gradient(135deg, #f8fafc 0%, #ffffff 100%);
}
.capabilities-card :deep(.el-card__header) {
  padding: 12px 16px;
  border-bottom: 1px solid #f1f5f9;
}
.capabilities-card :deep(.el-card__body) {
  padding: 14px 16px;
}
.capabilities-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
}
.header-left {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.ai-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 3px 8px;
  border-radius: 12px;
  background: #eff6ff;
  color: #2563eb;
  font-size: 11px;
  font-weight: 700;
  border: 1px solid #dbeafe;
}
.ai-pulse-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #2563eb;
  box-shadow: 0 0 0 2px rgba(37, 99, 235, 0.2);
  animation: pulse-ring 1.5s infinite;
}
@keyframes pulse-ring {
  0% { transform: scale(0.9); opacity: 0.8; }
  50% { transform: scale(1.4); opacity: 1; }
  100% { transform: scale(0.9); opacity: 0.8; }
}
.header-title {
  color: #1e293b;
  font-size: 16px;
  font-weight: 650;
}
.header-desc {
  color: #64748b;
  font-size: 12px;
}
.capability-row {
  margin-right: 0 !important;
  margin-left: 0 !important;
}
.capability-col {
  margin-bottom: 8px;
}
@media (min-width: 1200px) {
  .capability-col {
    margin-bottom: 0;
  }
}
.cap-item {
  display: flex;
  gap: 12px;
  padding: 12px 14px;
  border-radius: 10px;
  border: 1px solid #e2e8f0;
  background: #ffffff;
  cursor: pointer;
  transition: all 0.2s ease;
  height: 100%;
}
.cap-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(15, 23, 42, 0.08);
  border-color: #93c5fd;
}
.cap-icon-box {
  display: grid;
  place-items: center;
  width: 40px;
  height: 40px;
  border-radius: 10px;
  flex-shrink: 0;
}
.cap-blue .cap-icon-box { color: #2563eb; background: #eff6ff; }
.cap-orange .cap-icon-box { color: #f97316; background: #fff7ed; }
.cap-green .cap-icon-box { color: #16a34a; background: #f0fdf4; }
.cap-purple .cap-icon-box { color: #7c3aed; background: #faf5ff; }
.cap-cyan .cap-icon-box { color: #0891b2; background: #ecfeff; }

.cap-info {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  flex: 1;
  min-width: 0;
}
.cap-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
}
.cap-title {
  color: #0f172a;
  font-size: 14px;
  font-weight: 600;
}
.cap-desc {
  color: #64748b;
  font-size: 12px;
  line-height: 1.45;
  margin: 4px 0 6px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.cap-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 11px;
}
.cap-highlight {
  color: #475569;
  font-weight: 500;
}
.cap-try-btn {
  color: #2563eb;
  display: inline-flex;
  align-items: center;
  gap: 2px;
}

/* 2. 交互式演练舱 */
.interactive-stage-row {
  margin-top: 4px;
}
.scenario-card, .chat-box-card {
  border: 1px solid var(--el-border-color-light);
  border-radius: 10px;
  height: 100%;
}
.scenario-card :deep(.el-card__header), .chat-box-card :deep(.el-card__header) {
  padding: 12px 16px;
  border-bottom: 1px solid #f1f5f9;
}
.scenario-card :deep(.el-card__body) {
  padding: 12px;
}
.chat-box-card :deep(.el-card__body) {
  padding: 0;
  display: flex;
  flex-direction: column;
  height: calc(100% - 60px);
}

.scenario-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.scenario-header-left {
  display: flex;
  align-items: center;
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
}
.scenarios-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.scenario-item {
  padding: 11px 12px;
  border-radius: 8px;
  border: 1px solid #f1f5f9;
  background: #f8fafc;
  cursor: pointer;
  transition: all 0.2s ease;
}
.scenario-item:hover {
  background: #f1f5f9;
  border-color: #cbd5e1;
}
.scenario-item.is-active {
  background: #eff6ff;
  border-color: #bfdbfe;
  box-shadow: 0 2px 8px rgba(37, 99, 235, 0.08);
}
.sc-item-head {
  display: flex;
  align-items: center;
  gap: 8px;
}
.sc-item-icon {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  border-radius: 6px;
  background: #ffffff;
  color: #2563eb;
  font-size: 14px;
  border: 1px solid #e2e8f0;
}
.sc-item-titles {
  display: flex;
  flex-direction: column;
}
.sc-item-title {
  color: #0f172a;
  font-size: 13px;
  font-weight: 600;
}
.sc-item-tag {
  color: #94a3b8;
  font-size: 11px;
}
.sc-item-desc {
  color: #64748b;
  font-size: 12px;
  line-height: 1.4;
  margin: 6px 0;
}
.sc-item-tool {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 11px;
}
.tool-code {
  color: #475569;
  font-family: monospace;
  background: #ffffff;
  padding: 1px 6px;
  border-radius: 4px;
  border: 1px solid #e2e8f0;
  display: inline-flex;
  align-items: center;
}
.active-indicator {
  color: #2563eb;
  font-weight: 600;
}

.safe-guard-box {
  margin-top: 12px;
  padding: 10px 12px;
  border-radius: 8px;
  background: #fafaf9;
  border: 1px solid #e7e5e4;
}
.safe-guard-title {
  display: flex;
  align-items: center;
  font-size: 12px;
  color: #292524;
  margin-bottom: 6px;
}
.safe-guard-list {
  list-style: none;
  padding: 0;
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 5px;
  font-size: 11px;
  color: #78716c;
  line-height: 1.4;
}
.safe-guard-list span {
  color: #44403c;
  font-weight: 500;
}

/* 对话右侧视窗 */
.chat-box-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
}
.chat-box-left {
  display: flex;
  align-items: center;
  gap: 12px;
}
.agent-avatar-wrap {
  position: relative;
}
.agent-avatar {
  display: grid;
  place-items: center;
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: linear-gradient(135deg, #2563eb, #3b82f6);
  color: #ffffff;
}
.agent-status-dot {
  position: absolute;
  right: -2px;
  bottom: -2px;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #22c55e;
  border: 2px solid #ffffff;
}
.agent-name-row {
  display: flex;
  align-items: center;
  gap: 6px;
}
.agent-name {
  color: #1e293b;
  font-size: 14px;
  font-weight: 650;
}
.agent-sub-meta {
  color: #64748b;
  font-size: 11px;
  margin-top: 2px;
  display: flex;
  align-items: center;
  gap: 6px;
}
.meta-divider {
  color: #cbd5e1;
}

/* 消息滚动区 */
.chat-messages-scroll {
  flex: 1;
  padding: 16px;
  overflow-y: auto;
  min-height: 440px;
  max-height: 580px;
  background: #f8fafc;
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.msg-row {
  display: flex;
  gap: 10px;
  max-width: 100%;
}
.msg-user {
  flex-direction: row-reverse;
}
.msg-avatar {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border-radius: 8px;
  flex-shrink: 0;
}
.user-avatar {
  background: #3b82f6;
  color: #ffffff;
}
.ai-avatar {
  background: #1e293b;
  color: #ffffff;
}
.msg-content-wrap {
  display: flex;
  flex-direction: column;
  max-width: 88%;
}
.user-content-wrap {
  align-items: flex-end;
}
.msg-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  color: #94a3b8;
  margin-bottom: 4px;
}
.msg-sender {
  font-weight: 500;
  color: #475569;
}
.user-bubble {
  padding: 10px 14px;
  border-radius: 12px 2px 12px 12px;
  background: #2563eb;
  color: #ffffff;
  font-size: 13px;
  line-height: 1.5;
  box-shadow: 0 2px 6px rgba(37, 99, 235, 0.15);
}
.ai-bubble {
  padding: 14px 16px;
  border-radius: 2px 12px 12px 12px;
  background: #ffffff;
  color: #1e293b;
  font-size: 13px;
  line-height: 1.6;
  border: 1px solid #e2e8f0;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.04);
}
.thinking-box {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  border-radius: 8px;
  background: #ffffff;
  color: #64748b;
  font-size: 12px;
  border: 1px solid #e2e8f0;
}

/* MCP 调用状态条 */
.tool-trace-banner {
  margin-bottom: 10px;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  background: #f1f5f9;
  overflow: hidden;
}
.trace-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 7px 10px;
  font-size: 12px;
  cursor: pointer;
  background: #f8fafc;
}
.trace-header-left {
  display: flex;
  align-items: center;
  gap: 6px;
}
.trace-tool-title {
  color: #334155;
  font-weight: 500;
}
.trace-tool-title code {
  color: #2563eb;
  background: #dbeafe;
  padding: 1px 4px;
  border-radius: 4px;
}
.trace-latency {
  color: #64748b;
  font-size: 11px;
  display: inline-flex;
  align-items: center;
  margin-left: 4px;
}
.trace-header-right {
  display: flex;
  align-items: center;
  gap: 4px;
  color: #64748b;
  font-size: 11px;
}
.trace-detail-body {
  padding: 8px 10px;
  background: #0f172a;
  color: #38bdf8;
  font-family: monospace;
  font-size: 11px;
  border-top: 1px solid #1e293b;
}
.trace-code-title {
  color: #94a3b8;
  margin-bottom: 4px;
}
.trace-json {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-all;
}

/* 自然语言文案 */
.ai-text-content {
  color: #334155;
  line-height: 1.6;
}

/* 动态组件容器 */
.widget-container {
  margin-top: 12px;
  padding: 12px;
  border-radius: 8px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
}
.widget-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}
.widget-title {
  display: flex;
  align-items: center;
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
}

/* 场景1：比价卡片网格 */
.compare-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}
@media (max-width: 900px) {
  .compare-grid {
    grid-template-columns: 1fr;
  }
}
.compare-card {
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 12px;
  border-radius: 8px;
  background: #ffffff;
  border: 1px solid #e2e8f0;
  transition: all 0.2s ease;
}
.compare-card.is-best {
  border-color: #3b82f6;
  box-shadow: 0 4px 12px rgba(37, 99, 235, 0.12);
  background: #fcfdff;
}
.best-badge {
  position: absolute;
  top: -8px;
  right: 8px;
  display: inline-flex;
  align-items: center;
  padding: 2px 6px;
  border-radius: 10px;
  background: #ef4444;
  color: #ffffff;
  font-size: 10px;
  font-weight: 700;
}
.platform-tag-row {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 6px;
}
.sku-name {
  color: #64748b;
  font-size: 11px;
}
.price-block {
  margin: 6px 0;
  padding: 6px 0;
  border-top: 1px dashed #f1f5f9;
  border-bottom: 1px dashed #f1f5f9;
}
.net-price-row {
  display: flex;
  align-items: baseline;
  gap: 4px;
}
.net-label {
  font-size: 11px;
  color: #64748b;
}
.net-val {
  font-size: 18px;
  font-weight: 700;
  color: #ef4444;
}
.sub-price-row {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  margin-top: 2px;
}
.orig-price {
  color: #94a3b8;
  text-decoration: line-through;
}
.coupon-tag {
  color: #ef4444;
  font-weight: 600;
}
.rebate-row {
  margin-top: 6px;
}
.feature-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  margin: 6px 0 10px;
}
.feat-pill {
  font-size: 10px;
  padding: 1px 5px;
  border-radius: 4px;
  background: #f1f5f9;
  color: #475569;
}
.compare-card-actions {
  display: flex;
  gap: 6px;
}
.compare-card-actions .el-button {
  flex: 1;
}

/* 场景2：商品流 */
.products-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.product-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px;
  border-radius: 8px;
  background: #ffffff;
  border: 1px solid #e2e8f0;
}
.product-thumb {
  flex-shrink: 0;
}
.thumb-placeholder {
  display: grid;
  place-items: center;
  width: 58px;
  height: 58px;
  border-radius: 8px;
  color: #2563eb;
}
.product-main-info {
  flex: 1;
  min-width: 0;
}
.product-name-row {
  display: flex;
  align-items: center;
}
.product-name {
  color: #1e293b;
  font-size: 13px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.product-price-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin: 4px 0;
  font-size: 12px;
}
.price-after {
  color: #ef4444;
}
.price-after strong {
  font-size: 15px;
}
.price-orig {
  color: #94a3b8;
}
.net-tip {
  color: #059669;
  font-size: 11px;
}
.product-sub-row {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 11px;
  color: #64748b;
}
.product-actions {
  display: flex;
  flex-direction: column;
  gap: 4px;
  flex-shrink: 0;
}

/* 场景3：转链卡片 */
.link-conversion-box {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.link-field-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 10px;
  border-radius: 6px;
  background: #ffffff;
  border: 1px solid #e2e8f0;
}
.field-label {
  font-size: 12px;
  color: #64748b;
  width: 95px;
  flex-shrink: 0;
}
.field-val {
  flex: 1;
  font-size: 12px;
  font-family: monospace;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.link-val {
  color: #2563eb;
  font-weight: 600;
}
.code-val {
  color: #059669;
  font-weight: 600;
}
.link-meta-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  font-size: 11px;
}
.meta-chip {
  display: inline-flex;
  align-items: center;
  padding: 3px 8px;
  border-radius: 4px;
  background: #ffffff;
  border: 1px solid #e2e8f0;
  color: #475569;
}
.copywriting-panel {
  margin-top: 4px;
  padding: 10px 12px;
  border-radius: 6px;
  background: #ffffff;
  border: 1px solid #e2e8f0;
}
.copywriting-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}
.copywriting-title {
  font-size: 12px;
  font-weight: 600;
  color: #1e293b;
}
.copywriting-content {
  font-size: 12px;
  color: #475569;
  line-height: 1.5;
  white-space: pre-wrap;
  background: #f8fafc;
  padding: 8px 10px;
  border-radius: 6px;
  border: 1px dashed #cbd5e1;
}

/* 场景4：资产卡片 */
.asset-metrics-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
  margin-bottom: 12px;
}
@media (max-width: 900px) {
  .asset-metrics-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
.asset-metric-card {
  padding: 10px;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.asset-available { background: #eff6ff; border: 1px solid #bfdbfe; }
.asset-frozen { background: #fff7ed; border: 1px solid #fed7aa; }
.asset-total { background: #faf5ff; border: 1px solid #e9d5ff; }
.asset-withdrawn { background: #f0fdf4; border: 1px solid #bbf7d0; }

.metric-name { font-size: 11px; color: #64748b; }
.metric-amount { font-size: 18px; font-weight: 700; color: #0f172a; }
.metric-hint { font-size: 10px; color: #94a3b8; }

.recent-orders-wrap {
  margin-top: 8px;
}
.orders-title {
  font-size: 12px;
  font-weight: 600;
  color: #334155;
  margin-bottom: 6px;
}

/* 场景5：AIoT 卡片 */
.iot-device-box {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.device-status-strip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  border-radius: 8px;
  background: #ffffff;
  border: 1px solid #e2e8f0;
}
.device-meta {
  display: flex;
  align-items: center;
}
.device-name {
  color: #0f172a;
  font-size: 13px;
}
.device-sub {
  color: #94a3b8;
  font-size: 11px;
}
.device-life-alert {
  width: 180px;
}
.life-progress-label {
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  margin-bottom: 3px;
}
.supplies-list {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
}
@media (max-width: 768px) {
  .supplies-list {
    grid-template-columns: 1fr;
  }
}
.supply-card {
  padding: 10px;
  border-radius: 8px;
  background: #ffffff;
  border: 1px solid #e2e8f0;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}
.supply-head {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 6px;
}
.supply-title {
  font-size: 12px;
  color: #1e293b;
}
.supply-price-line {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  margin-bottom: 4px;
}
.supply-desc {
  font-size: 11px;
  color: #64748b;
  margin-bottom: 8px;
  line-height: 1.4;
}
.supply-actions {
  display: flex;
  justify-content: flex-end;
}

/* 延伸追问胶囊 */
.followup-chips {
  margin-top: 14px;
  padding-top: 10px;
  border-top: 1px dashed #e2e8f0;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
}
.followup-lead {
  font-size: 11px;
  color: #64748b;
  display: inline-flex;
  align-items: center;
}
.followup-chip {
  padding: 3px 10px;
  border-radius: 12px;
  background: #eff6ff;
  border: 1px solid #dbeafe;
  color: #2563eb;
  font-size: 11px;
  cursor: pointer;
  transition: all 0.2s;
}
.followup-chip:hover {
  background: #dbeafe;
  border-color: #93c5fd;
}

/* 底部输入框 */
.chat-input-bar {
  padding: 12px 16px;
  background: #ffffff;
  border-top: 1px solid #f1f5f9;
}
.quick-prompts-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 8px;
}
.quick-label {
  font-size: 11px;
  color: #94a3b8;
}
.quick-tag {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 10px;
  background: #f1f5f9;
  color: #475569;
  cursor: pointer;
  transition: all 0.2s;
}
.quick-tag:hover {
  background: #e2e8f0;
  color: #1e293b;
}
.input-action-row {
  display: flex;
  gap: 8px;
}
.send-btn {
  padding: 0 18px;
}

/* 3. 底部生态导流卡片 */
.ecosystem-card {
  border: 1px solid var(--el-border-color-light);
  border-radius: 10px;
}
.ecosystem-card :deep(.el-card__body) {
  padding: 12px 16px;
}
.ecosystem-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}
@media (max-width: 768px) {
  .ecosystem-grid {
    grid-template-columns: 1fr;
  }
}
.eco-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 14px;
  border-radius: 8px;
  border: 1px solid #f1f5f9;
  background: #fafaf9;
  cursor: pointer;
  transition: all 0.2s;
}
.eco-item:hover {
  background: #ffffff;
  border-color: #cbd5e1;
  box-shadow: 0 4px 12px rgba(15, 23, 42, 0.05);
}
.eco-icon {
  display: grid;
  place-items: center;
  width: 44px;
  height: 44px;
  border-radius: 10px;
  flex-shrink: 0;
}
.eco-text {
  flex: 1;
  min-width: 0;
}
.eco-title {
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.eco-desc {
  font-size: 11px;
  color: #64748b;
  line-height: 1.4;
  margin-top: 2px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
</style>
