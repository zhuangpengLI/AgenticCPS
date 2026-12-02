# AgenticCPS AI 模块全景与 MCP 能力指南

> 本文基于最新代码（`backend/qiji-module-ai`、`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp`、`frontend/admin-vue3/src/views/ai`、`frontend/mall-uniapp/pages/cps/ai-chat.vue`）整理，涵盖 AI 技术基线、大模型供应商矩阵、AI 能力中心与多模态应用、全量 25 个 MCP 工具清单以及 AI 安全与资金边界。

---

## 一、技术基线

- **框架与运行时**：Spring Boot `4.1.2` + Spring AI `2.0.1` + Java `25`。
- **模型统一抽象**：所有模型由 `AiModelFactory` 统一创建与缓存，支持 API 密钥中间脱敏展示与更新留空保原密钥、思考档位（Reasoning Effort）配置、Token 消耗统计与请求审计日志（`AiRequestLog`）。
- **MCP 协议形态**：基于 `spring-ai-starter-mcp-server-webmvc` 暴露同步 MCP Server（服务名 `cps-mcp-server`，默认 SSE 端点 `/sse`、消息端点 `/mcp/message`）；外部 MCP Client 由管理后台按租户动态登记加载。
- 详细开发规范见 [《Spring AI 开发指导》](./spring-ai-development-guide.md)，外部 Agent（如 Codex）接入步骤见 [《CPS MCP Server 接入说明》](./agentic-cps-mcp-server-guide.md)。

---

## 二、支持的 AI 平台与多模态能力矩阵

当前 `AiPlatformEnum` 共内置 **24 个模型平台**，覆盖 `AiModelTypeEnum` 定义的 **10 类模型能力**（对话、图片、语音、视频、向量、重排序、音乐、OCR、ASR、评估）：

### 2.1 对话、向量、语音、OCR 与评估平台（`AiModelFactoryImpl` 核对）

| 区域 | 平台名称 | 平台标识 | 对话 (Chat) | 绘图 (Image) | 向量 (Embedding) | 语音合成 (TTS) | 语音识别 (ASR) | 文字识别 (OCR) | 专用/扩展能力 |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :--- |
| 国内 | **通义千问**（阿里） | `TongYi` | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | 视频（通义万相 / HappyHorse）、思考档位 |
| 国内 | **DeepSeek** | `DeepSeek` | ✅ | — | — | ✅ | ✅ | ✅ | 默认联网搜索 + 网页读取、思考档位 |
| 国内 | **豆包**（字节火山） | `DouBao` | ✅ | ✅（Ark） | — | ✅ | — | ✅ | 视频（豆包 Seedance / 即梦 Visual） |
| 国内 | **文心一言**（百度） | `YiYan` | ✅ | — | — | ✅ | ✅ | ✅ | 联网搜索（百度千帆） |
| 国内 | **腾讯混元** | `HunYuan` | ✅ | — | — | ✅（含腾讯云 TTS） | ✅ | ✅ | — |
| 国内 | **硅基流动** | `SiliconFlow` | ✅ | ✅ | — | — | — | ✅ | — |
| 国内 | **MiniMax** | `MiniMax` | ✅ | — | — | ✅ | — | — | 视频（海螺 Hailuo / H3） |
| 国内 | **智谱 AI** | `ZhiPu` | ✅ | — | — | — | — | — | — |
| 国内 | **月之暗面 (Kimi)** | `Moonshot` | ✅ | — | — | — | — | — | — |
| 国内 | **讯飞星火** | `XingHuo` | ✅ | — | — | — | — | — | AI PPT（讯飞 / 文多多客户端） |
| 国内 | **百川智能** | `BaiChuan` | ✅ | — | — | — | — | — | — |
| 国内 | **阶跃星辰** | `StepFun` | ✅ | — | — | — | — | — | — |
| 国内 | **小米 MiMo** | `MiMo` | ✅ | — | — | — | — | — | — |
| 国内 | **可灵**（快手） | `Kling` | — | — | — | — | — | — | AI 视频生成（`KlingVideoApi`） |
| 海外/本地 | **OpenAI** | `OpenAI` | ✅ | ✅ | ✅ | — | — | — | OpenAI 兼容协议代理 |
| 海外/本地 | **Azure OpenAI** | `AzureOpenAI` | ✅ | — | ✅ | — | — | — | 企业级托管模型 |
| 海外/本地 | **Anthropic Claude** | `Anthropic` | ✅ | — | — | — | — | — | — |
| 海外/本地 | **Google Gemini** | `Gemini` | ✅ | — | — | — | — | — | 视频（Google Vertex Veo） |
| 海外/本地 | **xAI Grok** | `Grok` | ✅ | — | — | — | — | — | — |
| 海外/本地 | **Ollama** | `Ollama` | ✅ | — | ✅ | — | — | — | 本地私有化模型部署 |
| 专项 | **Stable Diffusion** | `StableDiffusion` | — | ✅ | — | — | — | — | AI 图像生成 |
| 专项 | **Midjourney** | `Midjourney` | — | ✅ | — | — | — | — | AI 图像生成（异步任务） |
| 专项 | **Suno** | `Suno` | — | — | — | — | — | — | AI 音乐生成 |
| 专项 | **TypeSafe AI Jev** | `Jev` | ✅ | — | — | — | — | — | 结构化评估模型 |

### 2.2 配套基础设施

- **向量存储（4 种）**：`SimpleVectorStore`、`RedisVectorStore`、`QdrantVectorStore`、`MilvusVectorStore`。
- **联网搜索（3 种，`AiWebSearchPlatformEnum`）**：DeepSeek（搜索 + 网页读取，默认）、博查 BoCha（搜索 + 网页读取）、百度（搜索）。

---

## 三、AI 能力中心与核心应用模块

> 组件协同架构与运营 SOP 另见 [《AI 大模型核心组件全景说明》](./ai-core-components-guide.md)、[《AI 能力中心 vNext 部署与运营说明》](./ai-capability-center-vnext.md) 和 [《AI 模块操作说明》](./ai-module-operation-guide.md)。

1. **AI 聊天与角色治理（`AiChat*` / `AiChatRole*`）**
   - 支持管理后台对话与会员端移动导购对话（`AppAiChat*` + `mall-uniapp/pages/cps/ai-chat.vue`，支持语音输入与商品推荐、比价、返利汇总、会员权益等结构化卡片渲染）。
   - 聊天角色支持版本历史（`ai_chat_role_version`）、渠道受众隔离、风险等级约束、会话能力不可变快照，以及模型 Token 消耗与工具调用调试轨迹。
2. **治理型 Skill 与 AI 文件技能包**
   - **能力中心 Skill（`AiSkillController`）**：内置受保护元技能 `skill-creator`，支持规则/AI 蓝图生成、`DRAFT → REVIEWING → PUBLISHED → ARCHIVED` 版本发布回滚、只读沙箱测试与工具/知识库绑定。
   - **AI 文件技能包（`AiSkillPackageController` / `AiSkillPackageFileController`）**：支持按租户管理 `SKILL.md`、`scripts/`、`reference/` 标准技能目录并在对话中按需加载读取。
3. **MCP 注册与治理中心（`AiMcpController` / `AiToolConfirmationController`）**
   - 支持按租户登记本地与远程 MCP Server（SSE / Streamable HTTP，`NONE` / `BEARER` / `API_KEY` 认证），自动发现工具并默认高风险停用，需审核后纳入策略白名单。
   - 提供工具调用审计日志、成功率与延迟统计，以及高风险工具的人工二次确认（含有效期、租户/会话/所有者绑定与防重放）。
4. **RAG 知识库（`AiKnowledge*`）**
   - 支持多文档上传、多种切分策略（含 Markdown QA 切分）、分段管理、多向量库存储与检索召回测试。
5. **AI 可视化工作流（`AiWorkflowController`）**
   - 基于 Tinyflow DAG 画布编排多步骤自动化流水线，已集成 `CpsInternalNodeParser`，支持在工作流节点中直接调用内部 CPS 业务工具并展示中文工具名称与描述。
6. **多模态内容创作套件**
   - **AI 写作（`AiWriteController`）**：支持未指定模型时回退默认对话模型，并支持与 **CPS 商品推广草稿联动（`ai-handoff`）** 一键生成带货文案。
   - **AI 绘图（`AiImageController`）**：文生图/图生图、任务管理与作品广场。
   - **AI 视频（`AiVideoController`）**：统一对接豆包 Seedance、即梦、可灵 Kling、MiniMax 海螺/H3、通义万相/HappyHorse、Google Vertex Veo。
   - **AI 短剧 / 漫剧创作工作台（`AiDrama*Controller`）**：覆盖短剧项目、剧本、角色视觉资产、分镜管理、可视化画布与异步合成任务。
   - **AI 音乐 / 语音 / OCR / PPT / 思维导图**：Suno 音乐生成、TTS 语音合成、ASR 语音识别、多引擎 OCR 文字识别、AI PPT 生成与思维导图。

---

## 四、全量 CPS / CPX MCP Tools 清单（25 个）

以下清单与 `CpsMcpToolConfiguration` 及 `CpsMcpToolRiskRegistry` 源码完全一致：

| 能力分组 | 工具名称 | 风险等级 | 功能说明 |
| :--- | :--- | :---: | :--- |
| **商品搜索与深度分析** | `cps_search_goods` | `READ_ONLY` | 多平台商品搜索，返回券后价、优惠券、佣金比例、预估返利和销量 |
| 商品搜索与深度分析 | `cps_find_resonance_goods` | `READ_ONLY` | 聚合综合/销量/高佣/2 小时热销/全天热销，输出多来源共振商品与证据 |
| 商品搜索与深度分析 | `cps_find_alternatives` | `READ_ONLY` | 寻找价格相近、销量可靠且佣金更优的替代商品候选 |
| 商品搜索与深度分析 | `cps_analyze_goods_detail` | `READ_ONLY` | 分析商品价格带、优惠券、佣金、销量与平台覆盖（仅返回运营快照） |
| 商品搜索与深度分析 | `cps_compare_prices` | `READ_ONLY` | 跨平台或单平台比价，按券后价、返利和到手净价排序推荐 |
| **选品与决策建议** | `cps_recommend_by_scene` | `READ_ONLY` | 按 AIoT 或自然语言场景需求推荐 CPS 商品 |
| 选品与决策建议 | `cps_list_selection_themes` | `READ_ONLY` | 查询已发布选品主题列表 |
| 选品与决策建议 | `cps_recommend_from_selection_theme` | `ATTRIBUTION_WRITE` | 从已发布选品主题推荐商品（默认只读；附带推广链接生成时涉及归因写入） |
| 选品与决策建议 | `cps_purchase_decision` | `READ_ONLY` | 结合 CPS 候选商品与外部证据生成购买决策建议 |
| 选品与决策建议 | `cps_promotion_strategy_advice` | `READ_ONLY` | 按商品、人群、渠道、价格与归因约束生成推广策略建议 |
| **推广转链** | `cps_generate_link` | `ATTRIBUTION_WRITE` | 为指定商品生成 CPS 推广/返利链接（短链、长链、口令与预估返利） |
| **订单、画像与返利查询** | `cps_query_orders` | `READ_ONLY` | 查询当前可信会员上下文下的 CPS 订单与返利状态 |
| 订单、画像与返利查询 | `cps_get_rebate_summary` | `READ_ONLY` | 查询可信会员返利账户汇总、可用/待结算返利及近期记录 |
| 订单、画像与返利查询 | `cps_explain_rebate` | `READ_ONLY` | 解释返利规则、计算优先级、冻结结算流程并返回账户汇总 |
| 订单、画像与返利查询 | `cps_analyze_order_profile` | `READ_ONLY` | 分析可信会员成交画像（订单、GMV、返利、平台、价格带与热销商品） |
| 订单、画像与返利查询 | `cps_analyze_order_trend` | `READ_ONLY` | 分析可信会员已归因 CPS 订单的成交、客单价与返利时间趋势 |
| **资产与生态兑换** | `cps_get_rebate_balance` | `READ_ONLY` | 查询当前可信会员可兑换（`AVAILABLE`）返利余额 |
| 资产与生态兑换 | `cps_query_exchange_status` | `READ_ONLY` | 查询返利兑换 AI Token 的订单状态 |
| 资产与生态兑换 | `cps_create_token_exchange` | `ASSET_WRITE` | 创建返利兑换 Token 订单（仅允许兑换 `AVAILABLE` 返利；AI 对话场景遵循下方安全红线，禁止无保护自动触发） |
| **CPX 任务与内容** | `cpx_list_tasks` | `READ_ONLY` | 查询已发布 CPX/CPS 任务列表 |
| CPX 任务与内容 | `cpx_get_task_detail` | `READ_ONLY` | 查询 CPX/CPS 任务详情 |
| CPX 任务与内容 | `cpx_generate_tracking_link` | `ATTRIBUTION_WRITE` | 生成 CPX/CPS 任务跟踪链接并绑定可信会员归因 |
| CPX 任务与内容 | `cpx_query_conversions` | `READ_ONLY` | 查询可信会员上下文下的 CPX/CPS 转化记录 |
| CPX 任务与内容 | `cpx_recommend_tasks_by_scene` | `READ_ONLY` | 按场景推荐 CPX/CPS 任务 |
| CPX 任务与内容 | `cpx_search_articles` | `READ_ONLY` | 搜索 CPX/CPS 内容与运营资讯 |

---

## 五、AI 安全边界与资金风控红线

1. **AI 对话零资金资产变更（Zero Asset Mutation via AI Chat）**
   - AI 对话内涉及资金、返利与 Token 资产的场景严格限定为**只读查询**（如 `cps_get_rebate_balance`、`cps_query_exchange_status`）、规则解释与跳转引导；严禁在普通 AI 对话中自动执行返利扣减、冻结/解冻、提现或无确认资金兑换。
   - 真实资产变更必须经由确定性 UI 界面与受控幂等 Saga（冻结 → 外部提交 → 确认扣减/失败解冻/超时补偿）完成。
2. **绝不信任模型入参的身份字段（防 `UNTRUSTED_IDENTITY`）**
   - 任何工具或接口若在请求体中携带 `memberId`、`userId`、`tenantId`、`allowMutation` 等伪造身份字段，均会被安全拦截并记录拒绝审计。
   - 会员与租户上下文仅允许来自服务端已认证会话/JWT 或经 HMAC 签名校验与防重放校验的 `McpIdentityEnvelope`（`CpsMcpAuthorizationService`）。
3. **写操作严格收口与全链路审计**
   - 严禁向模型暴露任意 SQL/DDL/DML 或通用 CRUD 工具；允许写操作仅限于受控归因转链与草稿动作（`ATTRIBUTION_WRITE`）。
   - 所有工具执行记录不可变审计日志（`traceId`、`conversationId`、`actorUserId`、`toolName`、策略结果与耗时），敏感密钥、签名与未脱敏凭证不写入日志或响应。
