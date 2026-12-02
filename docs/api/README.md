# AgenticCPS — CPS 与 AI 会话 API 接口文档（总索引与全局规范）

> **文档基准**：严格以当前仓库最新后端源码为唯一事实来源（Java 17 / Spring Boot 4.1.1 / Spring AI 2.0.1），全量扫描并覆盖 **70 个核心 Controller（412 个 HTTP 接口）** 及 **25 个 CPS/CPX MCP 工具**。
>
> **适用对象**：管理后台前端（`admin-vue3`）、小程序 / H5 / 移动端（`mall-uniapp` / `admin-uniapp`）、生态微服务（`AgenticTokenHub`、`AgenticAIoT`）及外部 AI Agent / MCP 客户端联调。

---

## 分册导航与模块总览

| 章节 | 文档分册 | 范围与前缀 | Controller 数 | 接口 / 工具数 |
| --- | --- | --- | ---: | ---: |
| 第 0 章 / 第 7 章 / 第 8 章 | [README.md](./README.md)（本文） | 全局规范、高频业务时序链路、覆盖率自检清单 | — | — |
| 第 1 章 | [cps-admin-api.md](./cps-admin-api.md) | CPS 管理端（`/admin-api/cps/**`、`/admin-api/cpx/**`） | 32 | 209 |
| 第 2 章 | [cps-app-api.md](./cps-app-api.md) | CPS 会员端 / C 端（`/app-api/cps/**`、`/app-api/cpx/**`） | 13 | 44 |
| 第 3 章 & 第 4 章 | [cps-openapi-and-mcp.md](./cps-openapi-and-mcp.md) | CPS 开放接口（`/openapi/**`）与 MCP 工具清单（`/sse`、`/mcp/message`、`/mcp`） | 4 | 12 HTTP + 25 MCP |
| 第 5 章 & 第 6 章 | [ai-chat-api.md](./ai-chat-api.md) | AI 会话管理端（`/admin-api/ai/**`）与会员端（`/app-api/ai/**`）＋非会话模块附录 | 21 | 147 |
| **合计** | **5 个文档文件** | **CPS 全域 + AI 会话核心链路** | **70** | **412 HTTP + 25 MCP** |

> 附注：非会话创作类 AI 模块（短剧、画图、音乐、视频、思维导图、PPT、写作、OCR、工作流，共 14 个 Controller）不展开单接口详情，仅在 [ai-chat-api.md 附录](./ai-chat-api.md#附录未纳入本次会话主文档的非会话-ai-创作模块一览) 中列出源码定位。

---

## 第 0 章：全局接入规范

### 0.1 服务地址与路由前缀

源码依据：`application-local.yaml`、`WebProperties.java`、`application.yaml`、`ai/framework/security/config/SecurityConfiguration.java`。

- **主服务模块**：`backend/qiji-server`
- **本地默认监听端口**：`48080`（生产环境通过环境变量 `SERVER_PORT` 覆盖，默认仍为 `48080`）
- **OpenAPI / Knife4j 文档**：`/v3/api-docs`、`/swagger-ui`（CPS 分组 `cps`，AI 分组 `ai`）

| 接口域 | URL 前缀 | 匹配包规则 / 声明方式 | 典型调用方 |
| --- | --- | --- | --- |
| 管理端（Admin API） | `/admin-api` | `**.controller.admin.**` 自动追加前缀 | `frontend/admin-vue3`、`frontend/admin-uniapp` |
| 会员端 / C 端（App API） | `/app-api` | `**.controller.app.**` 自动追加前缀 | `frontend/mall-uniapp`、小程序 / H5 / App |
| 开放平台与回调（OpenAPI） | `/openapi` | 控制器显式声明 `/openapi/cps/**`、`/openapi/cpx/**` | `AgenticTokenHub`、`AgenticAIoT`、CPX 渠道、滴滴联盟 |
| CPS MCP Server | `/sse`、`/mcp/message`、`/mcp`（逻辑名 `/mcp/cps`） | `spring.ai.mcp.server`（`type: SYNC`，`name: cps-mcp-server`） | AI Agent、内部自测 MCP Client、外部 MCP 客户端 |

> **MCP 路径核对说明**：以最新 `application.yaml` 与 `SecurityConfiguration.java` 为准，Spring AI MCP Server 实际暴露的放行端点为 SSE 连接 `GET /sse`、消息提交 `POST /mcp/message` 以及 Streamable HTTP `/mcp`；部分历史设计文档与运维约定中以 `/mcp/cps` 指代该服务入口（如反向代理路径重写场景）。

---

### 0.2 认证与请求头规范

#### 1. Admin 端 & App 端通用请求头

源码依据：`SecurityProperties.java`、`TokenAuthenticationFilter.java`、`WebFrameworkUtils.java`、`TenantContextWebFilter.java`。

| Header 名称 | 必填 | 格式 / 示例 | 说明 |
| --- | --- | --- | --- |
| `Authorization` | 除 `@PermitAll` 外必填 | `Bearer <access_token>` | OAuth2 访问令牌；系统按 URL 前缀校验 `userType`（`/admin-api` 对应 `ADMIN`，`/app-api` 对应 `MEMBER`），跨端复用 Token 会被 `AccessDeniedException` 拒绝。 |
| `tenant-id` | 必填（除 `@TenantIgnore`） | `1` | 多租户编号（`Long`），由 `TenantContextWebFilter` 解析写入 `TenantContextHolder`。 |
| `visit-tenant-id` | 否（仅超管跨租户） | `2` | 管理端跨租户访问头（受 `qiji.tenant.ignore-visit-urls` 约束）。 |
| `terminal` | 否（App 端推荐） | `10` / `20` / `31` | 客户端终端类型（见 `TerminalEnum`），未传默认 `UNKNOWN`。 |
| `Content-Type` | 视方法 | `application/json; charset=UTF-8` | JSON 请求体统一 UTF-8；文件上传使用 `multipart/form-data`（单文件最大 `16MB`，单次请求最大 `32MB`）。 |

> **Token 查询参数兼容**：`TokenAuthenticationFilter` 同时兼容 `?token=<access_token>` 查询参数（主要用于 WebSocket 或部分无法自定义 Header 的浏览器 EventSource 场景，常规 HTTP/Fetch 请求请优先使用 `Authorization` 请求头）。

#### 2. OpenAPI 服务间调用请求头与 HMAC-SHA256 签名规范

源码依据：`CpsOpenApiSignatureService.java`、`CpsAitokenExchangeProperties.java`。

适用范围：`/openapi/cps/rebate/**`、`/openapi/cps/recommend/**`、`/openapi/cpx/**`（控制器标注 `@PermitAll` 跳过用户 OAuth2 登录，强制在入口执行 `signatureService.verify(request, body)`）。

| Header 名称 | 必填 | 示例 | 说明 |
| --- | --- | --- | --- |
| `tenant-id` | **是** | `1` | 供 `TenantContextWebFilter` 注入 `TenantContextHolder`，必须与 `X-Tenant-Id` 数值严格一致。 |
| `X-App-Id` | **是** | `AgenticCPS` | 生态服务应用标识，与服务端配置 `qiji.cps.aitoken.app-id` 比对。 |
| `X-Tenant-Id` | **是** | `1` | 租户编号，验签阶段强制校验 `TenantContextHolder.getTenantId().equals(Long.valueOf(X-Tenant-Id))`。 |
| `X-Timestamp` | **是** | `1764576000` | UTC 秒级 Unix 时间戳；有效窗口默认 `[now - 300s, now + 30s]`（`signatureValiditySeconds=300`，`signatureMaxFutureSkewSeconds=30`）。 |
| `X-Nonce` | **是** | `8f3c2a1b9e4d` | 一次性随机串；按 `appId + ":" + tenantId` 维度在剩余有效期内写入 `CpsOpenApiNonceStore` 防重放，重复使用直接拒绝。 |
| `X-Signature` | **是** | `Base64(...)` | HMAC-SHA256 签名值，常量时间比对（`MessageDigest.isEqual`）。 |
| `X-Idempotency-Key` | 写操作强烈建议 | `exch-20261201-0001` | 幂等键（参与签名计算；未传时在签名原文中按空字符串处理）。 |

**签名原文（Canonical String）构造规则**（7 行，使用 `
` 拼接，无尾部换行）：

```text
METHOD(全大写，如 GET / POST)
request.getRequestURI()（不含 query string，如 /openapi/cps/rebate/freeze）
X-Timestamp
X-Nonce
X-Tenant-Id
X-Idempotency-Key（若请求头未传则为空字符串 ""）
LowerHex(SHA-256(bodyJsonBytes))（无请求体如 GET 时对空字节数组 byte[0] 求 SHA-256，即 e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855）
```

**签名计算**：`X-Signature = Base64(HmacSHA256(appSecret, canonicalString.getBytes(UTF-8)))`。

- 缺失必填头返回错误码 `1100014006`（`OPENAPI_HEADER_MISSING`），签名错误/超时/重放/租户不匹配返回 `1100014005`（`OPENAPI_SIGNATURE_INVALID`），并自动记录脱敏失败审计日志到 `cps_open_api_access_log`。

#### 3. 滴滴联盟第三方回调例外规范

`/openapi/cps/didi/callback/order` 与 `/openapi/cps/didi/callback/reward` 标注 `@PermitAll` + `@TenantIgnore`，遵循滴滴开放平台回调协议：使用请求头 `App-Key`、`Timestamp`、`Sign` 对原始 JSON `rawBody` 验签，直接返回 `DidiCallbackResponse`（非 `CommonResult`）。

---

### 0.3 统一响应结构、分页结构与常见错误码

#### 1. `CommonResult<T>` 统一响应结构

源码依据：`CommonResult.java`。

| 字段名 | 类型 | 说明 |
| --- | --- | --- |
| `code` | `Integer` | 状态码：`0` 表示成功，非 `0` 表示业务或系统异常 |
| `msg` | `String` | 用户可读错误提示（成功时为 `""`） |
| `data` | `T` | 业务数据载荷（失败或无返回值时为 `null`） |

```json
{
  "code": 0,
  "msg": "",
  "data": {}
}
```

#### 2. `PageParam` 请求参数与 `PageResult<T>` 分页响应

源码依据：`PageParam.java`、`PageResult.java`。

- **分页请求**：`pageNo`（`Integer`，默认 `1`，`@Min(1)`）、`pageSize`（`Integer`，默认 `10`，`@Min(1)` `@Max(200)`；部分导出接口内部传 `-1` 表示不分页）。
- **分页响应**：`data.total`（`Long`，总条数）、`data.list`（`List<T>`，当前页数据）。

#### 3. 全局与核心模块错误码速查

源码依据：`GlobalErrorCodeConstants.java`、`CpsErrorCodeConstants.java`、`ai/enums/ErrorCodeConstants.java`。

| 分类 | 错误码 | 常量名 | 提示文案 |
| --- | ---: | --- | --- |
| 全局通用 | `0` | `SUCCESS` | 成功 |
| 全局通用 | `400` / `401` / `403` / `404` / `405` | `BAD_REQUEST` / `UNAUTHORIZED` / `FORBIDDEN` / `NOT_FOUND` / `METHOD_NOT_ALLOWED` | 请求参数不正确 / 账号未登录 / 没有该操作权限 / 请求未找到 / 请求方法不正确 |
| 全局通用 | `423` / `429` / `900` | `LOCKED` / `TOO_MANY_REQUESTS` / `REPEATED_REQUESTS` | 并发锁定 / 请求过于频繁 / 重复请求 |
| 全局通用 | `500` / `501` / `502` | `INTERNAL_SERVER_ERROR` / `NOT_IMPLEMENTED` / `ERROR_CONFIGURATION` | 系统异常 / 功能未实现 / 错误配置项 |
| CPS 平台/供应商 | `1100001000` ~ `1100001003` | `PLATFORM_NOT_EXISTS` / `PLATFORM_CODE_DUPLICATE` / `PLATFORM_IS_DISABLE` / `PLATFORM_CAPABILITY_UNSUPPORTED` | 平台不存在 / 编码重复 / 已禁用 / 不支持搜索 |
| CPS 平台/供应商 | `1100013000` ~ `1100013004` | `VENDOR_*` / `DIDI_UNION_*` / `VENDOR_CAPABILITY_NOT_READY` | 供应商配置不存在 / 重复 / 滴滴请求失败 / 未通过能力验收禁止启用 |
| CPS 订单/归因 | `1100003000` ~ `1100003006` | `ORDER_NOT_EXISTS` / `ORDER_STATUS_INVALID` / `ORDER_ATTRIBUTION_BIND_INVALID` / `ORDER_CLAIM_*` | 订单不存在 / 状态不合法 / 归因绑定失败 / 订单申领异常 |
| CPS 返利与资金 | `1100006000` ~ `1100006002` | `REBATE_ACCOUNT_NOT_EXISTS` / `REBATE_ACCOUNT_BALANCE_NOT_ENOUGH` / `REBATE_ACCOUNT_IS_FROZEN` | 返利账户不存在 / 可用余额不足 / 账户已冻结 |
| CPS 提现 | `1100007000` ~ `1100007009` | `WITHDRAW_*` | 提现不存在 / 状态不合法 / 低于下限 / 超单笔上限 / 超日限次或日限额 / 实名不符 / 需短信验证码 |
| CPS 冻结与风控 | `1100011000` ~ `1100012001` | `FREEZE_*` / `RISK_RULE_NOT_EXISTS` / `RISK_TRANSFER_BLOCKED` | 冻结配置或记录异常 / 风控规则不存在 / 转链请求被风控拦截 |
| CPS 兑换与 OpenAPI | `1100014000` ~ `1100014006` | `REBATE_EXCHANGE_*` / `OPENAPI_SIGNATURE_INVALID` / `OPENAPI_HEADER_MISSING` | 兑换单不存在 / 状态不合法 / 金额必须大于0 / 缺幂等键 / 兑换失败 / 开放接口签名无效 / 缺请求头 |
| CPS 活动/选品/引导 | `1100015000` ~ `1100017007` | `REBATE_ACTIVITY_*` / `SELECTION_THEME_*` / `ONBOARDING_*` / `ADZONE_RELATION_REQUIRED` | 活动跳转非法 / 选品主题异常 / 平台引导草稿版本冲突或未测通 / 返利区间非法 |
| AI 密钥与模型 | `1040000000` ~ `1040001009` | `API_KEY_*` / `MODEL_*` | 密钥不存在或禁用 / 模型禁用或类型错误 / 思考档位不支持 / 平台不支持工具调用 |
| AI 角色与会话 | `1040002000` ~ `1040004004` | `CHAT_ROLE_*` / `CHAT_CONVERSATION_*` / `CHAT_MESSAGE_*` / `CHAT_STREAM_ERROR` (`1040004001`) | 角色未开放会员 / 身份不可变 / 会话不存在 / 流式对话异常 / 快捷工具意图非法或缺少 `intentRequestId` / 图片读取失败 |
| AI 知识库/工具/MCP | `1040009000` ~ `1040012000` | `KNOWLEDGE_*` / `TOOL_*` / `MCP_SERVER_TEST_FAILED` | 知识库/文档/段落不存在或超 Token / 工具 Bean 不存在 / MCP 测试失败 |
| AI 语音/技能包 | `1040013000` ~ `1040019112` | `SPEECH_*` / `SKILL_*` / `ASR_*` / `SKILL_PACKAGE_*` | 语音/ASR 模型不可用 / 技能重名或停用 / 技能文件锁定、路径非法、超单文件或总大小限制 |

---

### 0.4 通用数据约定

1. **金额单位（务必注意区分两类场景）**：
   - **账本、订单结算、返利余额、冻结、欠款、提现、Token 兑换等所有资金域字段**：统一以 **分（`Integer` / `Long`）** 存储与传输（例如 `19900` 表示 `199.00` 元）。兑换/提现金额必须 `> 0`；余额与统计字段允许为 `0`；仅系统调整或扣回流水场景可能出现负向变动。
   - **上游电商实时搜索 / 比价预览展示字段**（如 `AppCpsGoodsRespVO`、`CpsGoodsSquare` 部分 `BigDecimal` 字段）：源码中直接沿用电商联盟返回单位 **元（`BigDecimal`）**，各分册字段说明均已严格按源码 `@Schema` 显式标出 `（元）` 或 `（分）`，联调时切勿混用！
2. **大整数（`Long`）防精度丢失**：
   - 依据 `NumberSerializer.java`，`Long` 值在 JavaScript 安全整数区间 `(-9007199254740991, 9007199254740991)` 内序列化为 JSON Number；超出该范围（如雪花算法 ID）自动序列化为 **JSON String**，前端请按 `string | number` 兼容处理。
3. **时间格式与时区**：
   - 数据库与服务端默认时区为 **`Asia/Shanghai`（UTC+8）**。
   - 依据 `QijiJacksonAutoConfiguration.java` 与 `TimestampLocalDateTimeSerializer.java`：`LocalDateTime` 字段若标注了 `@JsonFormat(pattern=...)`，按指定格式化字符串序列化；**未标注时默认序列化为 13 位毫秒级时间戳（Epoch Millis）**；`LocalDate` / `LocalTime` 使用 ISO-8601 字符串（`yyyy-MM-dd` / `HH:mm:ss`）。
4. **软删除与多租户隔离**：
   - 全局逻辑删除字段为 `deleted`（MyBatis-Plus 配置 `0` = 未删除，`1` = 已删除；VO 中为 `Boolean`）。
   - 多租户隔离字段为 `tenant_id`，由 `TenantDatabaseInterceptor` 自动注入过滤条件；仅显式标注 `@TenantIgnore` 的回调接口（如滴滴回调）豁免租户过滤。

---

### 0.5 流式响应（SSE）约定（AI 对话）

源码依据：`AiChatMessageController.java`、`AppAiChatMessageController.java`、`AiChatMessageServiceImpl.java`、`AiChatToolCallbackService.java`。

- **适用接口**：
  - 管理端：`POST /admin-api/ai/chat/message/send-stream`
  - 会员端：`POST /app-api/ai/chat/message/send-stream`
- **响应头**：`Content-Type: text/event-stream;charset=UTF-8`
- **帧结构**：服务端返回 `Flux<CommonResult<AiChatMessageSendRespVO>>`（会员端为 `Flux<CommonResult<AppAiChatMessageSendRespVO>>`），Spring MVC 以标准 SSE `data: <JSON>

` 逐帧推送，每帧均包含 `code`、`msg`、`data`，其中 `data.eventType` 区分事件类型：

| `data.eventType` | 典型 `stage` | 适用端 | 语义与前端处理建议 |
| --- | --- | --- | --- |
| `TASK_ACCEPTED` | `ACCEPTED` | Admin & App | 请求受理确认帧（在查询 DB/RAG/LLM 前立即推送，消除首字白屏），携带全局 `requestId` |
| `TASK_PROGRESS` | `PREPARING` / `GENERATING` / `WAITING_FOR_RESPONSE` | Admin & App | 进度帧与心跳帧（首字输出前每 **4 秒** 推送一次 `WAITING_FOR_RESPONSE` 保活心跳） |
| `TASK_DEGRADED` | `DEGRADED` | Admin & App | 降级提示帧（`degraded=true`，当知识库 RAG 检索或联网搜索超时降级时发出，回答仍继续） |
| `TOOL_STARTED` | `TOOL_EXECUTION` | Admin & App | 工具开始执行（`toolExecution.status="RUNNING"`） |
| `TOOL_CONFIRM_REQUIRED` | `TOOL_EXECUTION` | Admin & App | 工具触发人工确认暂停（`toolExecution.status="WAITING_CONFIRMATION"`），前端应调用待确认查询与确认接口 |
| `TOOL_SUCCEEDED` | `TOOL_EXECUTION` | Admin & App | 工具执行成功（`toolExecution.status="SUCCEEDED"`） |
| `TOOL_FAILED` | `TOOL_EXECUTION` | Admin & App | 工具执行失败（`toolExecution.status="FAILED"`） |
| `MESSAGE_DELTA` | `GENERATING` | Admin & App | 模型增量输出帧：`receive.content`（正文增量）、`receive.reasoningContent`（思考增量）；首个内容帧附带 RAG `segments` 与联网搜索 `webSearchPages` |
| `MESSAGE_COMPLETE` | `COMPLETE` | Admin & App | 完整消息落库完成帧，返回聚合后的最终文本、结构化卡片 `blocks` 与 Token `usage` |
| `MODEL_TRACE` | `DEBUG` | **仅 Admin** | 调试轨迹帧（仅当管理员显式传 `debugMode=true` 时推送，含完整 Prompt 与输出；**会员端硬编码强制关闭**，且永不落库/不打日志） |
| `TASK_COMPLETE` | `COMPLETE` | Admin & App | **流式正常结束标记**（`completedItems=2, totalItems=2, message="回答已完成"`），客户端可关闭进度状态 |

- **异常事件处理**：预处理失败或模型流发生异常时，服务端通过 `onErrorResume` 推送一帧 `code=1040004001`（`CHAT_STREAM_ERROR`，`"对话生成异常!"`）后优雅结束流；若已产生部分内容会更新保存，否则删除空的助手消息占位记录。
- **客户端主动中断（Cancel）**：客户端关闭 HTTP/SSE 连接会触发服务端 `doOnCancel` 钩子：立即停止上游模型订阅；若 `contentBuffer` 非空则持久化已生成片段，若为空则清理占位消息，避免产生脏数据。

---

### 0.6 资金与 AI 安全红线说明

1. **严禁信任客户端身份参数**：所有 C 端（`/app-api/**`）及 AI 会话/MCP 工具接口，禁止通过请求体信任 `memberId` / `userId` / `tenantId` / `allowMutation`；会员身份必须来自登录态（`SecurityFrameworkUtils.getLoginUserId()`）、OpenAPI 签名上下文或 MCP 签名信封（`McpIdentityEnvelope`）。
2. **AI 对话“零资产变更”红线**：
   - AI 聊天角色与对话工具集中**严禁绑定**任何资金/资产变更工具（如 `ASSET_WRITE` 级别的 `cps_create_token_exchange`）。
   - 对话中资产场景仅开放**只读查询**（`cps_get_rebate_balance`、`cps_get_rebate_summary`、`cps_query_exchange_status`）、规则解释（`cps_explain_rebate`）与合规 Deep-Link 引导；真实提现与 Token 兑换必须在独立 UI 页面经显式用户认证（密码/短信）与幂等 Saga 执行。
   - 当对话角色获授受控写权限（`allowMutation=true`）时，写操作严格限定在归因转链（`cps_generate_link`、`cpx_generate_tracking_link`）与选品推荐卡片（`cps_recommend_from_selection_theme`），严禁任意 SQL/通用表写操作。
3. **运营快照与资金结算严格隔离**：商品广场、选品主题快照、活动卡片和搜索结果仅用于展示与推荐，绝不作为订单归因、返利结算、冻结扣减或提现依据；无 `specialId`/`relationId` 或已验证映射的订单仅可入库对账，不得自动变更会员资产。
4. **脱敏与审计留痕**：所有 MCP/AI 工具调用必须写入审计日志（`cps_mcp_access_log` / `ai_mcp_log`），严禁在普通应用日志或访问日志中记录未脱敏密钥、签名、Nonce 及完整 Prompt。

---

## 第 7 章：高频核心业务时序与调用链路

### 7.1 CPS 全链路：选品搜索 → 查返利转链 → 订单归因 → 返利结算 → 提现 / Token 兑换

```mermaid
sequenceDiagram
    autonumber
    actor User as 会员端 (小程序/App)
    participant CPS as AgenticCPS (/app-api & /admin-api)
    participant Union as 上游电商联盟 (大淘客/好单库/官方)
    participant Hub as AgenticTokenHub

    User->>CPS: GET /app-api/cps/goods/search (选品/比价)
    CPS->>Union: 多平台商品检索
    Union-->>CPS: 商品与预估佣金快照
    CPS-->>User: CommonResult<AppCpsGoodsSearchResult>

    User->>CPS: POST /app-api/cps/goods/transfer (生成归因推广链)
    CPS->>CPS: 风控校验 + 绑定登录态 memberId/relationId + 记录转链日志
    CPS-->>User: 短链/长链/淘口令 + 预估返利

    User->>Union: 跳转领券下单支付
    CPS->>Union: 定时/手动触发订单同步 (/admin-api/cps/order/sync/trigger)
    Union-->>CPS: 订单流转 (created→paid→received→settled)
    CPS->>CPS: 按归因映射匹配会员 -> 计算返利 -> 冻结期满入账 AVAILABLE

    alt 现金提现
        User->>CPS: POST /app-api/cps/withdraw/create (校验实名/限额/短信)
        CPS->>CPS: 审核通过并打款 (/admin-api/cps/withdraw/audit & /pay)
    else 返利兑换 AI Token (Saga)
        User->>CPS: POST /app-api/cps/rebate/token-exchange/preview
        User->>CPS: POST /app-api/cps/rebate/token-exchange/submit (带 idempotencyKey)
        CPS->>CPS: 1.本地建单 INIT -> 2.冻结 AVAILABLE 余额 FROZEN
        CPS->>Hub: 3.OpenAPI HMAC 签名提交兑换 (/api/v1/openapi/token/exchange/submit)
        alt TokenHub 成功
            Hub-->>CPS: 发放成功
            CPS->>CPS: 4a.确认扣减冻结余额 -> SUCCESS
        else TokenHub 明确失败
            Hub-->>CPS: 失败原因
            CPS->>CPS: 4b.解冻返利余额 -> FAILED
        else 网络超时
            CPS->>CPS: 4c.保持 PROCESSING 等待定时补偿对账
        end
        CPS-->>User: CommonResult<CpsRebateTokenExchangeOrderDO>
    end
```

**关键步骤接口映射表**：

| 业务阶段 | 核心接口 | 关键约束 |
| --- | --- | --- |
| 1. 选品与比价 | `GET /app-api/cps/goods/search`、`GET /app-api/cps/goods/compare`、`GET /app-api/cps/rebate-activity/list` | 结果仅作展示，不驱动资金结算 |
| 2. 查返利与转链 | `POST /app-api/cps/goods/transfer`（后台：`POST /admin-api/cps/goods/query-rebate` / `batch-query`） | 绑定会员归因标识、风控拦截校验、记录转链日志 |
| 3. 订单同步与归因 | `POST /admin-api/cps/order/sync/trigger`、`GET /app-api/cps/order/page`、`POST /app-api/cps/order/claim` | 无合法 `specialId`/`relationId` 仅对账不自动入账 |
| 4. 返利入账与查询 | `GET /app-api/cps/rebate/account`、`GET /app-api/cps/rebate/record/page` | 金额统一分；`pending` → `received`（冻结期满转为 `AVAILABLE`） |
| 5. 提现或 Token 兑换 | `POST /app-api/cps/withdraw/create`、`POST /app-api/cps/rebate/token-exchange/submit`、`POST /openapi/cps/rebate/freeze` | 仅可动用 `AVAILABLE`；强制 `idempotencyKey`；OpenAPI 强 HMAC 验签 |

---

### 7.2 AI 会话全链路：创建会话 → 能力绑定 → 流式对话（含工具调用/人工确认）→ 语音交互

```mermaid
sequenceDiagram
    autonumber
    actor Client as 前端 (Admin / App)
    participant AI as AgenticCPS AI 模块
    participant RAG as 知识库向量检索
    participant LLM as Spring AI ChatModel
    participant MCP as CPS MCP Server (/sse & /mcp/message)

    Client->>AI: GET /app-api/ai/chat/role/list (或 /admin-api/ai/chat-role/published-list)
    AI-->>Client: 可用已发布角色列表（仅含合规工具集）

    Client->>AI: POST /app-api/ai/chat/conversation/create (或 /admin-api/ai/chat/conversation/create-my)
    AI->>AI: 冻结会话能力快照 (角色/模型/知识库/Skill/MCP 策略)
    AI-->>Client: conversationId

    opt 语音输入 (可选)
        Client->>AI: POST /app-api/ai/chat/voice/transcribe (或管理端 /admin-api/ai/asr/...)
        Client->>AI: GET /app-api/ai/chat/voice/transcribe/status?requestId=...
        AI-->>Client: 转写文本
    end

    Client->>AI: POST /app-api/ai/chat/message/send-stream (Accept: text/event-stream)
    AI-->>Client: SSE data: TASK_ACCEPTED + TASK_PROGRESS(PREPARING)
    AI->>RAG: 并行召回知识库段落 / 联网搜索（超时降级为 TASK_DEGRADED）
    AI->>LLM: 构建 Prompt + 注入可信 ToolContext(LOGIN_USER_ID, TENANT_ID)

    opt 模型触发工具调用
        AI-->>Client: SSE data: TOOL_STARTED
        LLM->>MCP: tools/call (如 cps_search_goods / cps_generate_link)
        alt 命中人工确认策略
            AI-->>Client: SSE data: TOOL_CONFIRM_REQUIRED
            Client->>AI: GET /admin-api/ai/chat/conversation/tool-confirmations?conversationId=...
            Client->>AI: POST /admin-api/ai/chat/conversation/confirm-tool?id=...
        end
        MCP-->>LLM: 工具返回结果（写审计日志）
        AI-->>Client: SSE data: TOOL_SUCCEEDED
    end

    loop 流式生成
        LLM-->>AI: Token Chunk
        AI-->>Client: SSE data: MESSAGE_DELTA (content / reasoningContent / blocks)
    end
    AI->>AI: 持久化助手消息与 Token 用量
    AI-->>Client: SSE data: MESSAGE_COMPLETE (+ Admin debugMode 下的 MODEL_TRACE) + TASK_COMPLETE
```

**关键步骤接口映射表**：

| 业务阶段 | 管理端接口 | 会员端接口 |
| --- | --- | --- |
| 1. 角色与能力配置 | `GET /admin-api/ai/chat-role/published-list`、`/admin-api/ai/mcp/**`、`/admin-api/ai/skill/**`、`/admin-api/ai/knowledge/**` | `GET /app-api/ai/chat/role/list` |
| 2. 会话生命周期 | `POST /admin-api/ai/chat/conversation/create-my`、`GET .../my-list`、`PUT .../update-my` | `POST /app-api/ai/chat/conversation/create`、`GET .../list`、`DELETE .../delete` |
| 3. 流式 / 段式对话 | `POST /admin-api/ai/chat/message/send-stream`、`POST .../send`、`GET .../list-by-conversation-id` | `POST /app-api/ai/chat/message/send-stream`、`POST .../send`、`GET .../list` |
| 4. 工具人工确认 | `GET /admin-api/ai/chat/conversation/tool-confirmations`、`POST .../confirm-tool` | （由服务端策略控制，会员端对话严禁绑定资产变更工具） |
| 5. 语音交互 | `POST /admin-api/ai/asr/**`、`POST /admin-api/ai/speech/**` | `POST /app-api/ai/chat/voice/transcribe`、`GET .../transcribe/status` |

---

## 第 8 章：Controller 与 MCP 工具覆盖率自检清单

以下清单基于最新源码自动核对，确保扫描范围内 **70 个 Controller、412 个 HTTP 接口** 与 **25 个 MCP 工具** **100% 全量入档、零遗漏**：

| 序号 | 所属模块 | Controller 类名 | 基础路径前缀 | 接口数 | 归属文档 | 覆盖状态 |
| ---: | --- | --- | --- | ---: | --- | --- |
| 1 | CPS 管理端 | `CpsRebateActivityController` | `/admin-api/cps/rebate-activity` | 10 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 2 | CPS 管理端 | `CpsAdzoneController` | `/admin-api/cps/adzone` | 11 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 3 | CPS 管理端 | `CpsCouponPoolController` | `/admin-api/cps/coupon-pool` | 3 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 4 | CPS 管理端 | `CpxArticleController` | `/admin-api/cpx/article` | 4 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 5 | CPS 管理端 | `CpxDashboardController` | `/admin-api/cpx/dashboard` | 1 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 6 | CPS 管理端 | `CpxPlatformProfileController` | `/admin-api/cpx/platform-profile` | 5 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 7 | CPS 管理端 | `CpxTaskController` | `/admin-api/cpx/task` | 4 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 8 | CPS 管理端 | `DidiUnionController` | `/admin-api/cps/didi-union` | 3 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 9 | CPS 管理端 | `CpsFreezeController` | `/admin-api/cps/freeze` | 6 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 10 | CPS 管理端 | `CpsGoodsRebateQueryController` | `/admin-api/cps/goods` | 6 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 11 | CPS 管理端 | `CpsGoodsSquareController` | `/admin-api/cps/goods-square` | 9 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 12 | CPS 管理端 | `CpsGoodsMasterController` | `/admin-api/cps/goods-master` | 5 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 13 | CPS 管理端 | `CpsGrowthAnalyticsController` | `/admin-api/cps/growth-analytics` | 5 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 14 | CPS 管理端 | `CpsMarketingClickEventController` | `/admin-api/cps/marketing-click-event` | 2 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 15 | CPS 管理端 | `CpsMarketingFunnelController` | `/admin-api/cps/marketing-funnel` | 1 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 16 | CPS 管理端 | `CpsMarketingShortLinkController` | `/admin-api/cps/marketing-short-link` | 2 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 17 | CPS 管理端 | `CpsPlatformOnboardingController` | `/admin-api/cps/platform-onboarding` | 13 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 18 | CPS 管理端 | `CpsOrderController` | `/admin-api/cps/order` | 26 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 19 | CPS 管理端 | `CpsPlatformController` | `/admin-api/cps/platform` | 7 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 20 | CPS 管理端 | `CpsAdminPromoterController` | `/admin-api/cps/promoter` | 3 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 21 | CPS 管理端 | `CpsRebateAssetController` | `/admin-api/cps/rebate-asset` | 13 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 22 | CPS 管理端 | `CpsRebateConfigController` | `/admin-api/cps/rebate-config` | 8 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 23 | CPS 管理端 | `CpsRebateRecordController` | `/admin-api/cps/rebate-record` | 5 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 24 | CPS 管理端 | `CpsRefundReportController` | `/admin-api/cps/order/refund-reports` | 3 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 25 | CPS 管理端 | `CpsRiskRuleController` | `/admin-api/cps/risk/rule` | 4 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 26 | CPS 管理端 | `CpsSelectionThemeController` | `/admin-api/cps/selection-theme` | 28 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 27 | CPS 管理端 | `CpsSplitRuleController` | `/admin-api/cps/split-rule` | 5 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 28 | CPS 管理端 | `CpsStatisticsController` | `/admin-api/cps/statistics` | 3 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 29 | CPS 管理端 | `CpsTransferRecordController` | `/admin-api/cps/transfer-record` | 1 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 30 | CPS 管理端 | `CpsApiVendorController` | `/admin-api/cps/api-vendor` | 7 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 31 | CPS 管理端 | `CpsSchemaVersionController` | `/admin-api/cps/schema-version` | 2 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 32 | CPS 管理端 | `CpsWithdrawController` | `/admin-api/cps/withdraw` | 4 | [cps-admin-api.md](./cps-admin-api.md) | ✅ 已全量入档 |
| 33 | CPS 会员端 | `AppCpsRebateActivityController` | `/app-api/cps/rebate-activity` | 1 | [cps-app-api.md](./cps-app-api.md) | ✅ 已全量入档 |
| 34 | CPS 会员端 | `AppCpxArticleController` | `/app-api/cpx/article` | 1 | [cps-app-api.md](./cps-app-api.md) | ✅ 已全量入档 |
| 35 | CPS 会员端 | `AppCpxTaskController` | `/app-api/cpx/task` | 4 | [cps-app-api.md](./cps-app-api.md) | ✅ 已全量入档 |
| 36 | CPS 会员端 | `AppCpsGoodsController` | `/app-api/cps/goods` | 5 | [cps-app-api.md](./cps-app-api.md) | ✅ 已全量入档 |
| 37 | CPS 会员端 | `AppCpsMarketingController` | `/app-api/cps/marketing` | 4 | [cps-app-api.md](./cps-app-api.md) | ✅ 已全量入档 |
| 38 | CPS 会员端 | `AppCpsMarketingShortLinkRedirectController` | `/app-api/cps/s` | 1 | [cps-app-api.md](./cps-app-api.md) | ✅ 已全量入档 |
| 39 | CPS 会员端 | `AppCpsBrowseHistoryController` | `/app-api/cps/browse-history` | 3 | [cps-app-api.md](./cps-app-api.md) | ✅ 已全量入档 |
| 40 | CPS 会员端 | `AppCpsFavoriteController` | `/app-api/cps/favorite` | 3 | [cps-app-api.md](./cps-app-api.md) | ✅ 已全量入档 |
| 41 | CPS 会员端 | `AppCpsOrderController` | `/app-api/cps/order` | 4 | [cps-app-api.md](./cps-app-api.md) | ✅ 已全量入档 |
| 42 | CPS 会员端 | `AppCpsPromoterController` | `/app-api/cps/promoter` | 4 | [cps-app-api.md](./cps-app-api.md) | ✅ 已全量入档 |
| 43 | CPS 会员端 | `AppCpsRebateController` | `/app-api/cps/rebate` | 7 | [cps-app-api.md](./cps-app-api.md) | ✅ 已全量入档 |
| 44 | CPS 会员端 | `AppCpsWithdrawAccountController` | `/app-api/cps/withdraw-account` | 4 | [cps-app-api.md](./cps-app-api.md) | ✅ 已全量入档 |
| 45 | CPS 会员端 | `AppCpsWithdrawController` | `/app-api/cps/withdraw` | 3 | [cps-app-api.md](./cps-app-api.md) | ✅ 已全量入档 |
| 46 | CPS 开放平台 | `OpenApiCpxEventController` | `/openapi/cpx` | 5 | [cps-openapi-and-mcp.md](./cps-openapi-and-mcp.md) | ✅ 已全量入档 |
| 47 | CPS 开放平台 | `OpenApiDidiCallbackController` | `/openapi/cps/didi/callback` | 2 | [cps-openapi-and-mcp.md](./cps-openapi-and-mcp.md) | ✅ 已全量入档 |
| 48 | CPS 开放平台 | `OpenApiCpsRebateController` | `/openapi/cps/rebate` | 4 | [cps-openapi-and-mcp.md](./cps-openapi-and-mcp.md) | ✅ 已全量入档 |
| 49 | CPS 开放平台 | `OpenApiCpsRecommendController` | `/openapi/cps/recommend` | 1 | [cps-openapi-and-mcp.md](./cps-openapi-and-mcp.md) | ✅ 已全量入档 |
| 50 | AI 会话管理端 | `AiAsrController` | `/admin-api/ai/asr` | 7 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 51 | AI 会话管理端 | `AiMcpController` | `/admin-api/ai/mcp` | 14 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 52 | AI 会话管理端 | `AiSkillController` | `/admin-api/ai/skill` | 17 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 53 | AI 会话管理端 | `AiToolConfirmationController` | `/admin-api/ai/chat/conversation` | 2 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 54 | AI 会话管理端 | `AiChatConversationController` | `/admin-api/ai/chat/conversation` | 10 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 55 | AI 会话管理端 | `AiChatMessageController` | `/admin-api/ai/chat/message` | 7 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 56 | AI 会话管理端 | `AiKnowledgeController` | `/admin-api/ai/knowledge` | 6 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 57 | AI 会话管理端 | `AiKnowledgeDocumentController` | `/admin-api/ai/knowledge/document` | 7 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 58 | AI 会话管理端 | `AiKnowledgeSegmentController` | `/admin-api/ai/knowledge/segment` | 8 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 59 | AI 会话管理端 | `AiApiKeyController` | `/admin-api/ai/api-key` | 6 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 60 | AI 会话管理端 | `AiChatRoleController` | `/admin-api/ai/chat-role` | 16 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 61 | AI 会话管理端 | `AiModelController` | `/admin-api/ai/model` | 7 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 62 | AI 会话管理端 | `AiToolController` | `/admin-api/ai/tool` | 6 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 63 | AI 会话管理端 | `AiRequestLogController` | `/admin-api/ai/request-log` | 3 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 64 | AI 会话管理端 | `AiSkillPackageController` | `/admin-api/ai/skill-package` | 6 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 65 | AI 会话管理端 | `AiSkillPackageFileController` | `/admin-api/ai/skill-package-file` | 7 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 66 | AI 会话管理端 | `AiSpeechController` | `/admin-api/ai/speech` | 7 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 67 | AI 会话会员端 | `AppAiChatConversationController` | `/app-api/ai/chat/conversation` | 5 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 68 | AI 会话会员端 | `AppAiChatMessageController` | `/app-api/ai/chat/message` | 3 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 69 | AI 会话会员端 | `AppAiChatRoleController` | `/app-api/ai/chat/role` | 1 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| 70 | AI 会话会员端 | `AppAiChatVoiceController` | `/app-api/ai/chat/voice` | 2 | [ai-chat-api.md](./ai-chat-api.md) | ✅ 已全量入档 |
| **MCP** | **CPS MCP 工具层** | `CpsMcpToolConfiguration`（25 个 `*ToolFunction`） | `/sse`、`/mcp/message`、`/mcp` | **25** | [cps-openapi-and-mcp.md](./cps-openapi-and-mcp.md) | ✅ 已全量入档 |
| **合计** | **全范围扫描** | **70 Controllers + 25 MCP Tools** | — | **412 HTTP + 25 MCP** | **5 个文档文件** | **✅ 100% 覆盖** |
