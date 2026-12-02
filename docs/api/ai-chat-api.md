# 第 5 章与第 6 章：AI 会话管理端与会员端接口（Admin & App AI Chat API）

> 范围：管理端 AI 会话及依赖能力 **17 个 Controller / 136 个接口** ＋ 会员端 AI 会话 **4 个 Controller / 11 个接口**
> 技术基线：Spring AI `2.0.1` ＋ Spring Boot `4.1.1` ＋ Java `17`。全局 SSE 流式协议、安全红线及错误码详见 [总索引 README.md](./README.md)。

---

## 第 5 章：AI 会话管理端接口（Admin AI Chat & 依赖配置）

## 5.1 会话与消息（含 SSE 流式对话）

### 5.1.1 AiChatConversationController（管理后台 - AI 聊天对话）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/chat/AiChatConversationController.java` ｜ 接口数：**10**

#### 5.1.1.1 创建【我的】聊天对话

- **接口名称与用途**：创建【我的】聊天对话
- **HTTP 方法与完整路径**：`POST /admin-api/ai/chat/conversation/create-my`
- **源码定位**：`AiChatConversationController#createChatConversationMy`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/chat/AiChatConversationController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `roleId` | Body | `Long` | 否 | 无 | 聊天角色编号 |
| `sourceConversationId` | Body | `Long` | 否 | 无 | 来源会话编号；仅建立来源关系，不复制身份和能力授权 |
| `knowledgeId` | Body | `Long` | 否 | 无 | 知识库编号 |
| `memberId` | Body | `Long` | 否 | 无 | 会员编号（仅管理员可指定其他会员） |
- **响应体结构表**：统一响应包装 `CommonResult<String>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `String` | 返回的字符串结果 |
- **请求 / 响应 JSON 示例**：

```json
{
  "roleId": 666,
  "sourceConversationId": 1001,
  "knowledgeId": 1204,
  "memberId": 2048
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": "ok"
}
```
- **关键业务规则 / 幂等 / 安全备注**：会话归属严格按当前登录管理员 `userId` + `ownerUserType=ADMIN` 校验；`self-mcp-test` 等测试会话受独立自测签名信封与工具风险策略约束。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.1.1.2 创建 CPS MCP 管理员自测会话

- **接口名称与用途**：创建 CPS MCP 管理员自测会话
- **HTTP 方法与完整路径**：`POST /admin-api/ai/chat/conversation/create-mcp-test`
- **源码定位**：`AiChatConversationController#createMcpTestConversation`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/chat/AiChatConversationController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:chat:mcp-test')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `roleId` | Body | `Long` | 否 | 无 | CPS 聊天角色编号；为空时默认 CPS 联盟助手 |
| `memberId` | Body | `Long` | 是 | @NotNull(测试会员不能为空) | 用于测试的会员编号 |
- **响应体结构表**：统一响应包装 `CommonResult<String>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `String` | 返回的字符串结果 |
- **请求 / 响应 JSON 示例**：

```json
{
  "roleId": 1001,
  "memberId": 1001
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": "ok"
}
```
- **关键业务规则 / 幂等 / 安全备注**：会话归属严格按当前登录管理员 `userId` + `ownerUserType=ADMIN` 校验；`self-mcp-test` 等测试会话受独立自测签名信封与工具风险策略约束。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.1.1.3 更新【我的】聊天对话

- **接口名称与用途**：更新【我的】聊天对话
- **HTTP 方法与完整路径**：`PUT /admin-api/ai/chat/conversation/update-my`
- **源码定位**：`AiChatConversationController#updateChatConversationMy`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/chat/AiChatConversationController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 是 | @NotNull(对话编号不能为空) | 对话编号 |
| `title` | Body | `String` | 否 | 无 | 对话标题 |
| `pinned` | Body | `Boolean` | 否 | 无 | 是否置顶 |
| `modelId` | Body | `Long` | 否 | 无 | 模型编号 |
| `knowledgeId` | Body | `Long` | 否 | 无 | 知识库编号 |
| `systemMessage` | Body | `String` | 否 | 无 | 角色设定 |
| `temperature` | Body | `Double` | 否 | 无 | 温度参数 |
| `maxTokens` | Body | `Integer` | 否 | 无 | 单条回复的最大 Token 数量 |
| `maxContexts` | Body | `Integer` | 否 | 无 | 上下文的最大 Message 数量 |
| `memberId` | Body | `Long` | 否 | 无 | 会员编号（仅管理员可切换运行会员） |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1024,
  "title": "我是一个标题",
  "pinned": true,
  "modelId": 1,
  "knowledgeId": 1,
  "systemMessage": "一个快乐的程序员",
  "temperature": 0.8,
  "maxTokens": 4096,
  "maxContexts": 10,
  "memberId": 2048
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：会话归属严格按当前登录管理员 `userId` + `ownerUserType=ADMIN` 校验；`self-mcp-test` 等测试会话受独立自测签名信封与工具风险策略约束。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.1.1.4 获得【我的】聊天对话列表

- **接口名称与用途**：获得【我的】聊天对话列表
- **HTTP 方法与完整路径**：`GET /admin-api/ai/chat/conversation/my-list`
- **源码定位**：`AiChatConversationController#getChatConversationMyList`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/chat/AiChatConversationController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<AiChatConversationRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AiChatConversationRespVO>` | 返回列表 |
| `data[].sourceConversationId` | `Long` | 来源会话编号（仅记录引用来源，不继承原会话身份或能力授权） |
| `data[].id` | `String` | 对话编号 |
| `data[].userId` | `Long` | 用户编号 |
| `data[].ownerUserType` | `String` | 对话所有者类型 |
| `data[].memberId` | `Long` | 会员编号，仅会员对话使用 |
| `data[].chatMode` | `String` | 对话模式 |
| `data[].mcpClientName` | `String` | MCP Client 名称 |
| `data[].rolePresetCode` | `String` | 角色预设编码（兼容历史预设标识） |
| `data[].roleVersion` | `Integer` | 角色配置版本号 |
| `data[].effectiveCapabilitySnapshot` | `String` | 会话生效能力快照 JSON（冻结创建时的工具/MCP/知识库/Skill 授权） |
| `data[].skillSnapshot` | `String` | 会话生效技能（Skill）快照 JSON |
| `data[].mcpPolicySnapshot` | `String` | 会话生效 MCP 治理策略快照 JSON |
| `data[].allowMutation` | `Boolean` | 是否允许执行变更类工具 |
| `data[].identityBoundTime` | `LocalDateTime` | 身份绑定时间 |
| `data[].title` | `String` | 对话标题 |
| `data[].pinned` | `Boolean` | 是否置顶 |
| `data[].roleId` | `Long` | 角色编号 |
| `data[].modelId` | `Long` | 模型编号 |
| `data[].model` | `String` | 模型标志 |
| `data[].modelName` | `String` | 模型名字 |
| `data[].systemMessage` | `String` | 角色设定 |
| `data[].temperature` | `Double` | 温度参数 |
| `data[].maxTokens` | `Integer` | 单条回复的最大 Token 数量 |
| `data[].maxContexts` | `Integer` | 上下文的最大 Message 数量 |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
| `data[].modelReasoningConfig` | `AiModelDO.ReasoningConfig` | 模型的思考配置；为空表示模型未配置思考 |
| `data[].modelReasoningConfig.levels` | `List<ReasoningLevel>` | 档位数组，从低到高 |
| `data[].modelReasoningConfig.defaultLevel` | `String` | 默认档位，必须在 {@link #levels} 中 |
| `data[].roleAvatar` | `String` | 角色头像 |
| `data[].roleName` | `String` | 角色名字 |
| `data[].messageCount` | `Integer` | 消息数量 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/chat/conversation/my-list
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "sourceConversationId": 1001,
      "id": "1024",
      "userId": 2048,
      "ownerUserType": "ADMIN",
      "memberId": 2048,
      "chatMode": "STANDARD",
      "mcpClientName": "cps",
      "rolePresetCode": "DEMO_CODE",
      "roleVersion": 1,
      "effectiveCapabilitySnapshot": "example",
      "skillSnapshot": "example",
      "mcpPolicySnapshot": "example",
      "allowMutation": false,
      "identityBoundTime": 1764576000000,
      "title": "我是一个标题",
      "pinned": true,
      "roleId": 1,
      "modelId": 1
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：会话归属严格按当前登录管理员 `userId` + `ownerUserType=ADMIN` 校验；`self-mcp-test` 等测试会话受独立自测签名信封与工具风险策略约束。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.1.1.5 获得【我的】聊天对话

- **接口名称与用途**：获得【我的】聊天对话
- **HTTP 方法与完整路径**：`GET /admin-api/ai/chat/conversation/get-my`
- **源码定位**：`AiChatConversationController#getChatConversationMy`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/chat/AiChatConversationController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 对话编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiChatConversationRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiChatConversationRespVO` | 返回对象 |
| `data.sourceConversationId` | `Long` | 来源会话编号（仅记录引用来源，不继承原会话身份或能力授权） |
| `data.id` | `String` | 对话编号 |
| `data.userId` | `Long` | 用户编号 |
| `data.ownerUserType` | `String` | 对话所有者类型 |
| `data.memberId` | `Long` | 会员编号，仅会员对话使用 |
| `data.chatMode` | `String` | 对话模式 |
| `data.mcpClientName` | `String` | MCP Client 名称 |
| `data.rolePresetCode` | `String` | 角色预设编码（兼容历史预设标识） |
| `data.roleVersion` | `Integer` | 角色配置版本号 |
| `data.effectiveCapabilitySnapshot` | `String` | 会话生效能力快照 JSON（冻结创建时的工具/MCP/知识库/Skill 授权） |
| `data.skillSnapshot` | `String` | 会话生效技能（Skill）快照 JSON |
| `data.mcpPolicySnapshot` | `String` | 会话生效 MCP 治理策略快照 JSON |
| `data.allowMutation` | `Boolean` | 是否允许执行变更类工具 |
| `data.identityBoundTime` | `LocalDateTime` | 身份绑定时间 |
| `data.title` | `String` | 对话标题 |
| `data.pinned` | `Boolean` | 是否置顶 |
| `data.roleId` | `Long` | 角色编号 |
| `data.modelId` | `Long` | 模型编号 |
| `data.model` | `String` | 模型标志 |
| `data.modelName` | `String` | 模型名字 |
| `data.systemMessage` | `String` | 角色设定 |
| `data.temperature` | `Double` | 温度参数 |
| `data.maxTokens` | `Integer` | 单条回复的最大 Token 数量 |
| `data.maxContexts` | `Integer` | 上下文的最大 Message 数量 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.modelReasoningConfig` | `AiModelDO.ReasoningConfig` | 模型的思考配置；为空表示模型未配置思考 |
| `data.modelReasoningConfig.levels` | `List<ReasoningLevel>` | 档位数组，从低到高 |
| `data.modelReasoningConfig.defaultLevel` | `String` | 默认档位，必须在 {@link #levels} 中 |
| `data.roleAvatar` | `String` | 角色头像 |
| `data.roleName` | `String` | 角色名字 |
| `data.messageCount` | `Integer` | 消息数量 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/chat/conversation/get-my?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "sourceConversationId": 1001,
    "id": "1024",
    "userId": 2048,
    "ownerUserType": "ADMIN",
    "memberId": 2048,
    "chatMode": "STANDARD",
    "mcpClientName": "cps",
    "rolePresetCode": "DEMO_CODE",
    "roleVersion": 1,
    "effectiveCapabilitySnapshot": "example",
    "skillSnapshot": "example",
    "mcpPolicySnapshot": "example",
    "allowMutation": false,
    "identityBoundTime": 1764576000000,
    "title": "我是一个标题",
    "pinned": true,
    "roleId": 1,
    "modelId": 1
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：会话归属严格按当前登录管理员 `userId` + `ownerUserType=ADMIN` 校验；`self-mcp-test` 等测试会话受独立自测签名信封与工具风险策略约束。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.1.1.6 获得当前对话可用的业务快捷操作

- **接口名称与用途**：获得当前对话可用的业务快捷操作
- **HTTP 方法与完整路径**：`GET /admin-api/ai/chat/conversation/tool-actions`
- **源码定位**：`AiChatConversationController#getToolActions`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/chat/AiChatConversationController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `conversationId` | Query | `Long` | 是 | 无 | 会话编号 |
- **响应体结构表**：统一响应包装 `CommonResult<List<AiChatToolActionRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AiChatToolActionRespVO>` | 返回列表 |
| `data[].intent` | `String` | 业务字段 `intent` [待补充业务语义] |
| `data[].label` | `String` | 业务字段 `label` [待补充业务语义] |
| `data[].group` | `String` | 业务字段 `group` [待补充业务语义] |
| `data[].riskLevel` | `String` | 业务字段 `riskLevel` [待补充业务语义] |
| `data[].interactionType` | `String` | 业务字段 `interactionType` [待补充业务语义] |
| `data[].runningMessage` | `String` | 业务字段 `runningMessage` [待补充业务语义] |
| `data[].successMessage` | `String` | 业务字段 `successMessage` [待补充业务语义] |
| `data[].promptTemplate` | `String` | 业务字段 `promptTemplate` [待补充业务语义] |
| `data[].fields` | `List<Field>` | 业务字段 `fields` [待补充业务语义] |
| `data[].fields[].name` | `String` | 名称 |
| `data[].fields[].label` | `String` | 业务字段 `label` [待补充业务语义] |
| `data[].fields[].type` | `String` | 类型 |
| `data[].fields[].required` | `Boolean` | 业务字段 `required` [待补充业务语义] |
| `data[].fields[].placeholder` | `String` | 业务字段 `placeholder` [待补充业务语义] |
| `data[].fields[].defaultValue` | `String` | 业务字段 `defaultValue` [待补充业务语义] |
| `data[].fields[].options` | `List<Option>` | 业务字段 `options` [待补充业务语义] |
| `data[].fields[].options[].value` | `String` | 选项值 |
| `data[].fields[].options[].label` | `String` | 选项名称 |
| `data[].fields[].options[].count` | `Integer` | 活动数量 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/chat/conversation/tool-actions?conversationId=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "intent": "example",
      "label": "example",
      "group": "example",
      "riskLevel": "example",
      "interactionType": "example",
      "runningMessage": "example",
      "successMessage": "example",
      "promptTemplate": "帮我找一款 200 元以内高返利无线耳机",
      "fields": [
        {
          "name": "示例名称",
          "label": "example",
          "type": "example",
          "required": true,
          "placeholder": "example",
          "defaultValue": "example",
          "options": [
            {
              "value": "example",
              "label": "example",
              "count": 1
            }
          ]
        }
      ]
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：会话归属严格按当前登录管理员 `userId` + `ownerUserType=ADMIN` 校验；`self-mcp-test` 等测试会话受独立自测签名信封与工具风险策略约束。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.1.1.7 删除聊天对话

- **接口名称与用途**：删除聊天对话
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/chat/conversation/delete-my`
- **源码定位**：`AiChatConversationController#deleteChatConversationMy`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/chat/AiChatConversationController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 对话编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/chat/conversation/delete-my?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：会话归属严格按当前登录管理员 `userId` + `ownerUserType=ADMIN` 校验；`self-mcp-test` 等测试会话受独立自测签名信封与工具风险策略约束。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.1.1.8 删除未置顶的聊天对话

- **接口名称与用途**：删除未置顶的聊天对话
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/chat/conversation/delete-by-unpinned`
- **源码定位**：`AiChatConversationController#deleteChatConversationMyByUnpinned`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/chat/AiChatConversationController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/chat/conversation/delete-by-unpinned
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：会话归属严格按当前登录管理员 `userId` + `ownerUserType=ADMIN` 校验；`self-mcp-test` 等测试会话受独立自测签名信封与工具风险策略约束。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.1.1.9 获得对话分页

- **接口名称与用途**：获得对话分页（用于【对话管理】菜单）
- **HTTP 方法与完整路径**：`GET /admin-api/ai/chat/conversation/page`
- **源码定位**：`AiChatConversationController#getChatConversationPage`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/chat/AiChatConversationController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:chat-conversation:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `userId` | Query | `Long` | 否 | 无 | 用户编号 |
| `title` | Query | `String` | 否 | 无 | 对话标题 |
| `createTime` | Query | `LocalDateTime[]` | 否 | 无 | 创建时间；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiChatConversationRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiChatConversationRespVO>` | 当前页数据列表 |
| `data.list[].sourceConversationId` | `Long` | 来源会话编号（仅记录引用来源，不继承原会话身份或能力授权） |
| `data.list[].id` | `String` | 对话编号 |
| `data.list[].userId` | `Long` | 用户编号 |
| `data.list[].ownerUserType` | `String` | 对话所有者类型 |
| `data.list[].memberId` | `Long` | 会员编号，仅会员对话使用 |
| `data.list[].chatMode` | `String` | 对话模式 |
| `data.list[].mcpClientName` | `String` | MCP Client 名称 |
| `data.list[].rolePresetCode` | `String` | 角色预设编码（兼容历史预设标识） |
| `data.list[].roleVersion` | `Integer` | 角色配置版本号 |
| `data.list[].effectiveCapabilitySnapshot` | `String` | 会话生效能力快照 JSON（冻结创建时的工具/MCP/知识库/Skill 授权） |
| `data.list[].skillSnapshot` | `String` | 会话生效技能（Skill）快照 JSON |
| `data.list[].mcpPolicySnapshot` | `String` | 会话生效 MCP 治理策略快照 JSON |
| `data.list[].allowMutation` | `Boolean` | 是否允许执行变更类工具 |
| `data.list[].identityBoundTime` | `LocalDateTime` | 身份绑定时间 |
| `data.list[].title` | `String` | 对话标题 |
| `data.list[].pinned` | `Boolean` | 是否置顶 |
| `data.list[].roleId` | `Long` | 角色编号 |
| `data.list[].modelId` | `Long` | 模型编号 |
| `data.list[].model` | `String` | 模型标志 |
| `data.list[].modelName` | `String` | 模型名字 |
| `data.list[].systemMessage` | `String` | 角色设定 |
| `data.list[].temperature` | `Double` | 温度参数 |
| `data.list[].maxTokens` | `Integer` | 单条回复的最大 Token 数量 |
| `data.list[].maxContexts` | `Integer` | 上下文的最大 Message 数量 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
| `data.list[].modelReasoningConfig` | `AiModelDO.ReasoningConfig` | 模型的思考配置；为空表示模型未配置思考 |
| `data.list[].modelReasoningConfig.levels` | `List<ReasoningLevel>` | 档位数组，从低到高 |
| `data.list[].modelReasoningConfig.defaultLevel` | `String` | 默认档位，必须在 {@link #levels} 中 |
| `data.list[].roleAvatar` | `String` | 角色头像 |
| `data.list[].roleName` | `String` | 角色名字 |
| `data.list[].messageCount` | `Integer` | 消息数量 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/chat/conversation/page?pageNo=1&pageSize=10&userId=1024&title=你好&createTime=None
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "sourceConversationId": 1001,
        "id": "1024",
        "userId": 2048,
        "ownerUserType": "ADMIN",
        "memberId": 2048,
        "chatMode": "STANDARD",
        "mcpClientName": "cps",
        "rolePresetCode": "DEMO_CODE",
        "roleVersion": 1,
        "effectiveCapabilitySnapshot": "example",
        "skillSnapshot": "example",
        "mcpPolicySnapshot": "example",
        "allowMutation": false,
        "identityBoundTime": 1764576000000,
        "title": "我是一个标题",
        "pinned": true,
        "roleId": 1,
        "modelId": 1
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：会话归属严格按当前登录管理员 `userId` + `ownerUserType=ADMIN` 校验；`self-mcp-test` 等测试会话受独立自测签名信封与工具风险策略约束。

#### 5.1.1.10 管理员删除对话

- **接口名称与用途**：管理员删除对话
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/chat/conversation/delete-by-admin`
- **源码定位**：`AiChatConversationController#deleteChatConversationByAdmin`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/chat/AiChatConversationController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:chat-conversation:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 对话编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/chat/conversation/delete-by-admin?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：会话归属严格按当前登录管理员 `userId` + `ownerUserType=ADMIN` 校验；`self-mcp-test` 等测试会话受独立自测签名信封与工具风险策略约束。

### 5.1.2 AiChatMessageController（管理后台 - 聊天消息）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/chat/AiChatMessageController.java` ｜ 接口数：**7**

#### 5.1.2.1 发送消息（段式）

- **接口名称与用途**：发送消息（段式）（一次性返回，响应较慢）
- **HTTP 方法与完整路径**：`POST /admin-api/ai/chat/message/send`
- **源码定位**：`AiChatMessageController#sendMessage`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/chat/AiChatMessageController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `conversationId` | Body | `Long` | 是 | @NotNull(聊天对话编号不能为空) | 聊天对话编号 |
| `content` | Body | `String` | 是 | 无 | 聊天内容 |
| `useContext` | Body | `Boolean` | 否 | 无 | 是否携带上下文 |
| `useSearch` | Body | `Boolean` | 否 | 无 | 是否联网搜索 |
| `reasoningLevel` | Body | `String` | 否 | 无 | 本次思考档位；为空表示使用模型默认档位，模型未配置档位时必须为空 |
| `debugMode` | Body | `Boolean` | 否 | 无 | 是否返回模型调试轨迹（仅当前请求，不持久化原始提示词） |
| `attachmentUrls` | Body | `List<String>` | 否 | @Size(max = 3, message = "最多上传 3 个附件") | 附件 URL 数组 |
| `toolIntent` | Body | `String` | 否 | 无 | 服务端白名单工具意图，仅作为路由建议 |
| `intentRequestId` | Body | `UUID` | 否 | 无 | 快捷操作请求标识，可用于写操作幂等 |
- **响应体结构表**：统一响应包装 `CommonResult<AiChatMessageSendRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiChatMessageSendRespVO` | 返回对象 |
| `data.eventType` | `String` | 流式事件类型 |
| `data.requestId` | `String` | 客户端可见的请求追踪标识，不包含内部工具或身份信息。 |
| `data.stage` | `String` | 当前业务阶段，例如 RETRIEVING、GENERATING。 |
| `data.completedItems` | `Integer` | 业务字段 `completedItems` [待补充业务语义] |
| `data.totalItems` | `Integer` | 业务字段 `totalItems` [待补充业务语义] |
| `data.elapsedMs` | `Long` | 业务字段 `elapsedMs` [待补充业务语义] |
| `data.degraded` | `Boolean` | 业务字段 `degraded` [待补充业务语义] |
| `data.message` | `String` | 用户友好的阶段提示。 |
| `data.taskId` | `String` | 超过长任务阈值时由后台任务实现填充。 |
| `data.usage` | `ModelUsage` | 模型调用消耗，仅返回供应商提供的 usage 元数据。 |
| `data.usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data.usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data.usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data.usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data.usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data.modelTrace` | `ModelDebugTrace` | 调试模式下的单次模型调用轨迹，不写入聊天消息表。 |
| `data.modelTrace.traceId` | `String` | 关联对象编号 `traceId` [待补充业务语义] |
| `data.modelTrace.round` | `Integer` | 业务字段 `round` [待补充业务语义] |
| `data.modelTrace.model` | `String` | 业务字段 `model` [待补充业务语义] |
| `data.modelTrace.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.modelTrace.durationMs` | `Long` | 业务字段 `durationMs` [待补充业务语义] |
| `data.modelTrace.input` | `List<ModelDebugMessage>` | 业务字段 `input` [待补充业务语义] |
| `data.modelTrace.output` | `String` | 业务字段 `output` [待补充业务语义] |
| `data.modelTrace.reasoning` | `String` | 业务字段 `reasoning` [待补充业务语义] |
| `data.modelTrace.usage` | `ModelUsage` | 模型调用消耗，仅返回供应商提供的 usage 元数据。 |
| `data.modelTrace.usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data.modelTrace.usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data.modelTrace.usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data.modelTrace.usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data.modelTrace.usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data.toolExecution` | `ToolExecution` | 工具执行状态，仅工具事件返回 |
| `data.toolExecution.executionId` | `String` | 关联对象编号 `executionId` [待补充业务语义] |
| `data.toolExecution.toolName` | `String` | 业务字段 `toolName` [待补充业务语义] |
| `data.toolExecution.intent` | `String` | 业务字段 `intent` [待补充业务语义] |
| `data.toolExecution.label` | `String` | 业务字段 `label` [待补充业务语义] |
| `data.toolExecution.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.toolExecution.message` | `String` | 用户友好的阶段提示。 |
| `data.toolExecution.source` | `String` | 业务字段 `source` [待补充业务语义] |
| `data.toolExecution.mcpClientName` | `String` | 业务字段 `mcpClientName` [待补充业务语义] |
| `data.toolExecution.skillCode` | `String` | 业务字段 `skillCode` [待补充业务语义] |
| `data.toolExecution.skillVersion` | `Integer` | 业务字段 `skillVersion` [待补充业务语义] |
| `data.send` | `Message` | 发送消息 |
| `data.send.id` | `Long` | 编号 |
| `data.send.type` | `String` | 消息类型 |
| `data.send.content` | `String` | 聊天内容 |
| `data.send.reasoningContent` | `String` | 推理内容 |
| `data.send.segmentIds` | `List<Long>` | 知识库段落编号数组 |
| `data.send.segments` | `List<AiChatMessageRespVO.KnowledgeSegment>` | 知识库段落数组 |
| `data.send.segments[].id` | `Long` | 段落编号 |
| `data.send.segments[].content` | `String` | 切片内容 |
| `data.send.segments[].documentId` | `Long` | 文档编号 |
| `data.send.segments[].documentName` | `String` | 文档名称 |
| `data.send.webSearchPages` | `List<AiWebSearchResponse.WebPage>` | 联网搜索的网页内容数组 |
| `data.send.webSearchPages[].name` | `String` | 名称 例如说：搜狐网 |
| `data.send.webSearchPages[].icon` | `String` | 图标 |
| `data.send.webSearchPages[].title` | `String` | 标题 例如说：186页\|阿里巴巴：2024年环境、社会和治理（ESG）报告 |
| `data.send.webSearchPages[].url` | `String` | URL 例如说：https://m.sohu.com/a/815036254_121819701/?pvid=000115_3w_a |
| `data.send.webSearchPages[].snippet` | `String` | 内容的简短描述 |
| `data.send.webSearchPages[].summary` | `String` | 内容的文本摘要 |
| `data.send.blocks` | `List<java.util.Map<String, Object>>` | 结构化 UI 块 |
| `data.send.usage` | `ModelUsage` | 模型调用消耗，仅返回供应商提供的 usage 元数据。 |
| `data.send.usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data.send.usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data.send.usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data.send.usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data.send.usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data.send.createTime` | `LocalDateTime` | 创建时间 |
| `data.send.inputTokens` | `Long` | 输入 Token 数，未知为空 |
| `data.send.outputTokens` | `Long` | 输出 Token 数，未知为空 |
| `data.send.totalTokens` | `Long` | 合计 Token 数，未知为空 |
| `data.receive` | `Message` | 接收消息 |
| `data.receive.id` | `Long` | 编号 |
| `data.receive.type` | `String` | 消息类型 |
| `data.receive.content` | `String` | 聊天内容 |
| `data.receive.reasoningContent` | `String` | 推理内容 |
| `data.receive.segmentIds` | `List<Long>` | 知识库段落编号数组 |
| `data.receive.segments` | `List<AiChatMessageRespVO.KnowledgeSegment>` | 知识库段落数组 |
| `data.receive.segments[].id` | `Long` | 段落编号 |
| `data.receive.segments[].content` | `String` | 切片内容 |
| `data.receive.segments[].documentId` | `Long` | 文档编号 |
| `data.receive.segments[].documentName` | `String` | 文档名称 |
| `data.receive.webSearchPages` | `List<AiWebSearchResponse.WebPage>` | 联网搜索的网页内容数组 |
| `data.receive.webSearchPages[].name` | `String` | 名称 例如说：搜狐网 |
| `data.receive.webSearchPages[].icon` | `String` | 图标 |
| `data.receive.webSearchPages[].title` | `String` | 标题 例如说：186页\|阿里巴巴：2024年环境、社会和治理（ESG）报告 |
| `data.receive.webSearchPages[].url` | `String` | URL 例如说：https://m.sohu.com/a/815036254_121819701/?pvid=000115_3w_a |
| `data.receive.webSearchPages[].snippet` | `String` | 内容的简短描述 |
| `data.receive.webSearchPages[].summary` | `String` | 内容的文本摘要 |
| `data.receive.blocks` | `List<java.util.Map<String, Object>>` | 结构化 UI 块 |
| `data.receive.usage` | `ModelUsage` | 模型调用消耗，仅返回供应商提供的 usage 元数据。 |
| `data.receive.usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data.receive.usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data.receive.usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data.receive.usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data.receive.usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data.receive.createTime` | `LocalDateTime` | 创建时间 |
| `data.receive.inputTokens` | `Long` | 输入 Token 数，未知为空 |
| `data.receive.outputTokens` | `Long` | 输出 Token 数，未知为空 |
| `data.receive.totalTokens` | `Long` | 合计 Token 数，未知为空 |
- **请求 / 响应 JSON 示例**：

```json
{
  "conversationId": 1024,
  "content": "帮我写个 Java 算法",
  "useContext": true,
  "useSearch": true,
  "reasoningLevel": "high",
  "debugMode": false,
  "attachmentUrls": [
    "https://s.click.taobao.com/demo123"
  ],
  "toolIntent": "SEARCH_GOODS",
  "intentRequestId": "550e8400-e29b-41d4-a716-446655440000"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "eventType": "MESSAGE_DELTA",
    "requestId": "example",
    "stage": "example",
    "completedItems": 1,
    "totalItems": 1,
    "elapsedMs": 100,
    "degraded": false,
    "message": "example",
    "taskId": "example",
    "usage": {
      "promptTokens": 1,
      "completionTokens": 1,
      "totalTokens": 1,
      "cacheReadInputTokens": 100,
      "cacheWriteInputTokens": 100
    },
    "modelTrace": {
      "traceId": "example",
      "round": 1,
      "model": "example",
      "status": "SUCCESS",
      "durationMs": 100,
      "input": [
        null
      ],
      "output": "example",
      "reasoning": "example",
      "usage": {
        "promptTokens": 1,
        "completionTokens": 1,
        "totalTokens": 1,
        "cacheReadInputTokens": 100,
        "cacheWriteInputTokens": 100
      }
    },
    "toolExecution": {
      "executionId": "example",
      "toolName": "示例名称",
      "intent": "example",
      "label": "example",
      "status": "SUCCESS",
      "message": "example",
      "source": "example",
      "mcpClientName": "示例名称",
      "skillCode": "DEMO_CODE",
      "skillVersion": 1
    },
    "send": {
      "id": 1024,
      "type": "role",
      "content": "你好，你好啊",
      "reasoningContent": "要达到这个目标，你需要...",
      "segmentIds": [
        1001
      ],
      "segments": [
        {
          "id": 1024,
          "content": "Java 开发手册",
          "documentId": 24790,
          "documentName": "产品使用手册"
        }
      ],
      "webSearchPages": [
        {
          "name": "示例名称",
          "icon": "example",
          "title": "示例名称",
          "url": "https://s.click.taobao.com/demo123",
          "snippet": "example",
          "summary": "example"
        }
      ],
      "blocks": [
        null
      ],
      "usage": {
        "promptTokens": 1,
        "completionTokens": 1,
        "totalTokens": 1,
        "cacheReadInputTokens": 100,
        "cacheWriteInputTokens": 100
      },
      "createTime": 1764576000000,
      "inputTokens": 100,
      "outputTokens": 20,
      "totalTokens": 120
    },
    "receive": {
      "id": 1024,
      "type": "role",
      "content": "你好，你好啊",
      "reasoningContent": "要达到这个目标，你需要...",
      "segmentIds": [
        1001
      ],
      "segments": [
        {
          "id": 1024,
          "content": "Java 开发手册",
          "documentId": 24790,
          "documentName": "产品使用手册"
        }
      ],
      "webSearchPages": [
        {
          "name": "示例名称",
          "icon": "example",
          "title": "示例名称",
          "url": "https://s.click.taobao.com/demo123",
          "snippet": "example",
          "summary": "example"
        }
      ],
      "blocks": [
        null
      ],
      "usage": {
        "promptTokens": 1,
        "completionTokens": 1,
        "totalTokens": 1,
        "cacheReadInputTokens": 100,
        "cacheWriteInputTokens": 100
      },
      "createTime": 1764576000000,
      "inputTokens": 100,
      "outputTokens": 20,
      "totalTokens": 120
    }
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持段式（`/send`）与 SSE 流式（`/send-stream`，`Content-Type: text/event-stream`）两种对话模式；管理员可显式开启 `debugMode` 获取 `MODEL_TRACE` 调试事件（不落库、不记明文日志）；AI 对话严格遵循**零资产变更红线**，禁止直接执行扣款/冻结/提现/兑换。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.1.2.2 发送消息（流式）

- **接口名称与用途**：发送消息（流式）（流式返回，响应较快）
- **HTTP 方法与完整路径**：`POST /admin-api/ai/chat/message/send-stream`
- **源码定位**：`AiChatMessageController#sendChatMessageStream`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/chat/AiChatMessageController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `conversationId` | Body | `Long` | 是 | @NotNull(聊天对话编号不能为空) | 聊天对话编号 |
| `content` | Body | `String` | 是 | 无 | 聊天内容 |
| `useContext` | Body | `Boolean` | 否 | 无 | 是否携带上下文 |
| `useSearch` | Body | `Boolean` | 否 | 无 | 是否联网搜索 |
| `reasoningLevel` | Body | `String` | 否 | 无 | 本次思考档位；为空表示使用模型默认档位，模型未配置档位时必须为空 |
| `debugMode` | Body | `Boolean` | 否 | 无 | 是否返回模型调试轨迹（仅当前请求，不持久化原始提示词） |
| `attachmentUrls` | Body | `List<String>` | 否 | @Size(max = 3, message = "最多上传 3 个附件") | 附件 URL 数组 |
| `toolIntent` | Body | `String` | 否 | 无 | 服务端白名单工具意图，仅作为路由建议 |
| `intentRequestId` | Body | `UUID` | 否 | 无 | 快捷操作请求标识，可用于写操作幂等 |
- **响应体结构表**：SSE 流式响应：`Content-Type: text/event-stream`，每帧 `data:` 为 JSON 序列化的 `CommonResult<T>`（含 `TASK_ACCEPTED`/`TASK_PROGRESS`/`TASK_DEGRADED`/`TOOL_STARTED`/`TOOL_CONFIRM_REQUIRED`/`TOOL_SUCCEEDED`/`TOOL_FAILED`/`MESSAGE_DELTA`/`MESSAGE_COMPLETE`/`MODEL_TRACE`(仅管理端)/`TASK_COMPLETE` 事件帧）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiChatMessageSendRespVO` | 返回对象 |
| `data.eventType` | `String` | 流式事件类型 |
| `data.requestId` | `String` | 客户端可见的请求追踪标识，不包含内部工具或身份信息。 |
| `data.stage` | `String` | 当前业务阶段，例如 RETRIEVING、GENERATING。 |
| `data.completedItems` | `Integer` | 业务字段 `completedItems` [待补充业务语义] |
| `data.totalItems` | `Integer` | 业务字段 `totalItems` [待补充业务语义] |
| `data.elapsedMs` | `Long` | 业务字段 `elapsedMs` [待补充业务语义] |
| `data.degraded` | `Boolean` | 业务字段 `degraded` [待补充业务语义] |
| `data.message` | `String` | 用户友好的阶段提示。 |
| `data.taskId` | `String` | 超过长任务阈值时由后台任务实现填充。 |
| `data.usage` | `ModelUsage` | 模型调用消耗，仅返回供应商提供的 usage 元数据。 |
| `data.usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data.usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data.usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data.usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data.usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data.modelTrace` | `ModelDebugTrace` | 调试模式下的单次模型调用轨迹，不写入聊天消息表。 |
| `data.modelTrace.traceId` | `String` | 关联对象编号 `traceId` [待补充业务语义] |
| `data.modelTrace.round` | `Integer` | 业务字段 `round` [待补充业务语义] |
| `data.modelTrace.model` | `String` | 业务字段 `model` [待补充业务语义] |
| `data.modelTrace.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.modelTrace.durationMs` | `Long` | 业务字段 `durationMs` [待补充业务语义] |
| `data.modelTrace.input` | `List<ModelDebugMessage>` | 业务字段 `input` [待补充业务语义] |
| `data.modelTrace.output` | `String` | 业务字段 `output` [待补充业务语义] |
| `data.modelTrace.reasoning` | `String` | 业务字段 `reasoning` [待补充业务语义] |
| `data.modelTrace.usage` | `ModelUsage` | 模型调用消耗，仅返回供应商提供的 usage 元数据。 |
| `data.modelTrace.usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data.modelTrace.usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data.modelTrace.usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data.modelTrace.usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data.modelTrace.usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data.toolExecution` | `ToolExecution` | 工具执行状态，仅工具事件返回 |
| `data.toolExecution.executionId` | `String` | 关联对象编号 `executionId` [待补充业务语义] |
| `data.toolExecution.toolName` | `String` | 业务字段 `toolName` [待补充业务语义] |
| `data.toolExecution.intent` | `String` | 业务字段 `intent` [待补充业务语义] |
| `data.toolExecution.label` | `String` | 业务字段 `label` [待补充业务语义] |
| `data.toolExecution.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.toolExecution.message` | `String` | 用户友好的阶段提示。 |
| `data.toolExecution.source` | `String` | 业务字段 `source` [待补充业务语义] |
| `data.toolExecution.mcpClientName` | `String` | 业务字段 `mcpClientName` [待补充业务语义] |
| `data.toolExecution.skillCode` | `String` | 业务字段 `skillCode` [待补充业务语义] |
| `data.toolExecution.skillVersion` | `Integer` | 业务字段 `skillVersion` [待补充业务语义] |
| `data.send` | `Message` | 发送消息 |
| `data.send.id` | `Long` | 编号 |
| `data.send.type` | `String` | 消息类型 |
| `data.send.content` | `String` | 聊天内容 |
| `data.send.reasoningContent` | `String` | 推理内容 |
| `data.send.segmentIds` | `List<Long>` | 知识库段落编号数组 |
| `data.send.segments` | `List<AiChatMessageRespVO.KnowledgeSegment>` | 知识库段落数组 |
| `data.send.segments[].id` | `Long` | 段落编号 |
| `data.send.segments[].content` | `String` | 切片内容 |
| `data.send.segments[].documentId` | `Long` | 文档编号 |
| `data.send.segments[].documentName` | `String` | 文档名称 |
| `data.send.webSearchPages` | `List<AiWebSearchResponse.WebPage>` | 联网搜索的网页内容数组 |
| `data.send.webSearchPages[].name` | `String` | 名称 例如说：搜狐网 |
| `data.send.webSearchPages[].icon` | `String` | 图标 |
| `data.send.webSearchPages[].title` | `String` | 标题 例如说：186页\|阿里巴巴：2024年环境、社会和治理（ESG）报告 |
| `data.send.webSearchPages[].url` | `String` | URL 例如说：https://m.sohu.com/a/815036254_121819701/?pvid=000115_3w_a |
| `data.send.webSearchPages[].snippet` | `String` | 内容的简短描述 |
| `data.send.webSearchPages[].summary` | `String` | 内容的文本摘要 |
| `data.send.blocks` | `List<java.util.Map<String, Object>>` | 结构化 UI 块 |
| `data.send.usage` | `ModelUsage` | 模型调用消耗，仅返回供应商提供的 usage 元数据。 |
| `data.send.usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data.send.usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data.send.usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data.send.usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data.send.usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data.send.createTime` | `LocalDateTime` | 创建时间 |
| `data.send.inputTokens` | `Long` | 输入 Token 数，未知为空 |
| `data.send.outputTokens` | `Long` | 输出 Token 数，未知为空 |
| `data.send.totalTokens` | `Long` | 合计 Token 数，未知为空 |
| `data.receive` | `Message` | 接收消息 |
| `data.receive.id` | `Long` | 编号 |
| `data.receive.type` | `String` | 消息类型 |
| `data.receive.content` | `String` | 聊天内容 |
| `data.receive.reasoningContent` | `String` | 推理内容 |
| `data.receive.segmentIds` | `List<Long>` | 知识库段落编号数组 |
| `data.receive.segments` | `List<AiChatMessageRespVO.KnowledgeSegment>` | 知识库段落数组 |
| `data.receive.segments[].id` | `Long` | 段落编号 |
| `data.receive.segments[].content` | `String` | 切片内容 |
| `data.receive.segments[].documentId` | `Long` | 文档编号 |
| `data.receive.segments[].documentName` | `String` | 文档名称 |
| `data.receive.webSearchPages` | `List<AiWebSearchResponse.WebPage>` | 联网搜索的网页内容数组 |
| `data.receive.webSearchPages[].name` | `String` | 名称 例如说：搜狐网 |
| `data.receive.webSearchPages[].icon` | `String` | 图标 |
| `data.receive.webSearchPages[].title` | `String` | 标题 例如说：186页\|阿里巴巴：2024年环境、社会和治理（ESG）报告 |
| `data.receive.webSearchPages[].url` | `String` | URL 例如说：https://m.sohu.com/a/815036254_121819701/?pvid=000115_3w_a |
| `data.receive.webSearchPages[].snippet` | `String` | 内容的简短描述 |
| `data.receive.webSearchPages[].summary` | `String` | 内容的文本摘要 |
| `data.receive.blocks` | `List<java.util.Map<String, Object>>` | 结构化 UI 块 |
| `data.receive.usage` | `ModelUsage` | 模型调用消耗，仅返回供应商提供的 usage 元数据。 |
| `data.receive.usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data.receive.usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data.receive.usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data.receive.usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data.receive.usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data.receive.createTime` | `LocalDateTime` | 创建时间 |
| `data.receive.inputTokens` | `Long` | 输入 Token 数，未知为空 |
| `data.receive.outputTokens` | `Long` | 输出 Token 数，未知为空 |
| `data.receive.totalTokens` | `Long` | 合计 Token 数，未知为空 |
- **请求 / 响应 JSON 示例**：

```json
{
  "conversationId": 1024,
  "content": "帮我写个 Java 算法",
  "useContext": true,
  "useSearch": true,
  "reasoningLevel": "high",
  "debugMode": false,
  "attachmentUrls": [
    "https://s.click.taobao.com/demo123"
  ],
  "toolIntent": "SEARCH_GOODS",
  "intentRequestId": "550e8400-e29b-41d4-a716-446655440000"
}
```

```text
data: {"code": 0, "msg": "", "data": {"eventType": "TASK_ACCEPTED", "requestId": "req-20261201-001", "stage": "ACCEPTED", "elapsedMs": 0, "message": "已接收请求，正在分析需求"}}

data: {"code": 0, "msg": "", "data": {"eventType": "MESSAGE_DELTA", "requestId": "req-20261201-001", "stage": "GENERATING", "elapsedMs": 420, "receive": {"id": 2002, "type": "assistant", "content": "为您推荐以下高返利商品：", "reasoningContent": ""}}}

data: {"code": 0, "msg": "", "data": {"eventType": "TASK_COMPLETE", "requestId": "req-20261201-001", "stage": "COMPLETE", "completedItems": 2, "totalItems": 2, "elapsedMs": 1280, "message": "回答已完成"}}
// 注：管理端请求 debugMode=true 时，在 TASK_COMPLETE 前额外推送 eventType=MODEL_TRACE 调试帧
```
- **关键业务规则 / 幂等 / 安全备注**：支持段式（`/send`）与 SSE 流式（`/send-stream`，`Content-Type: text/event-stream`）两种对话模式；管理员可显式开启 `debugMode` 获取 `MODEL_TRACE` 调试事件（不落库、不记明文日志）；AI 对话严格遵循**零资产变更红线**，禁止直接执行扣款/冻结/提现/兑换。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。 流式与中断：客户端主动断开 SSE 连接时触发 `doOnCancel`，已有增量文本会落库保存，无内容则清理空助手消息；异常统一返回错误码 `1040004001`。

#### 5.1.2.3 获得指定对话的消息列表

- **接口名称与用途**：获得指定对话的消息列表
- **HTTP 方法与完整路径**：`GET /admin-api/ai/chat/message/list-by-conversation-id`
- **源码定位**：`AiChatMessageController#getChatMessageListByConversationId`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/chat/AiChatMessageController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `conversationId` | Query | `Long` | 是 | 无 | 对话编号 |
- **响应体结构表**：统一响应包装 `CommonResult<List<AiChatMessageRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AiChatMessageRespVO>` | 返回列表 |
| `data[].id` | `Long` | 编号 |
| `data[].conversationId` | `Long` | 对话编号 |
| `data[].replyId` | `Long` | 回复消息编号 |
| `data[].type` | `String` | 消息类型 |
| `data[].userId` | `Long` | 用户编号 |
| `data[].roleId` | `Long` | 角色编号 |
| `data[].model` | `String` | 模型标志 |
| `data[].modelId` | `Long` | 模型编号 |
| `data[].content` | `String` | 聊天内容 |
| `data[].reasoningContent` | `String` | 推理内容 |
| `data[].useContext` | `Boolean` | 是否携带上下文 |
| `data[].segmentIds` | `List<Long>` | 知识库段落编号数组 |
| `data[].segments` | `List<KnowledgeSegment>` | 知识库段落数组 |
| `data[].segments[].id` | `Long` | 段落编号 |
| `data[].segments[].content` | `String` | 切片内容 |
| `data[].segments[].documentId` | `Long` | 文档编号 |
| `data[].segments[].documentName` | `String` | 文档名称 |
| `data[].webSearchPages` | `List<AiWebSearchResponse.WebPage>` | 联网搜索的网页内容数组 |
| `data[].webSearchPages[].name` | `String` | 名称 例如说：搜狐网 |
| `data[].webSearchPages[].icon` | `String` | 图标 |
| `data[].webSearchPages[].title` | `String` | 标题 例如说：186页\|阿里巴巴：2024年环境、社会和治理（ESG）报告 |
| `data[].webSearchPages[].url` | `String` | URL 例如说：https://m.sohu.com/a/815036254_121819701/?pvid=000115_3w_a |
| `data[].webSearchPages[].snippet` | `String` | 内容的简短描述 |
| `data[].webSearchPages[].summary` | `String` | 内容的文本摘要 |
| `data[].attachmentUrls` | `List<String>` | 附件 URL 数组 |
| `data[].blocks` | `List<java.util.Map<String, Object>>` | 结构化 UI 块 |
| `data[].usage` | `ModelUsage` | 模型调用消耗；原始调试输入输出不持久化。 |
| `data[].usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data[].usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data[].usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data[].usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data[].usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data[].debugTraces` | `List<ModelDebugTrace>` | 历史消息不持久化原始模型调试轨迹，字段保留用于协议兼容。 |
| `data[].debugTraces[].traceId` | `String` | 关联对象编号 `traceId` [待补充业务语义] |
| `data[].debugTraces[].round` | `Integer` | 业务字段 `round` [待补充业务语义] |
| `data[].debugTraces[].model` | `String` | 业务字段 `model` [待补充业务语义] |
| `data[].debugTraces[].status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data[].debugTraces[].durationMs` | `Long` | 业务字段 `durationMs` [待补充业务语义] |
| `data[].debugTraces[].input` | `List<ModelDebugMessage>` | 业务字段 `input` [待补充业务语义] |
| `data[].debugTraces[].output` | `String` | 业务字段 `output` [待补充业务语义] |
| `data[].debugTraces[].reasoning` | `String` | 业务字段 `reasoning` [待补充业务语义] |
| `data[].debugTraces[].usage` | `ModelUsage` | 模型调用消耗；原始调试输入输出不持久化。 |
| `data[].debugTraces[].usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data[].debugTraces[].usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data[].debugTraces[].usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data[].debugTraces[].usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data[].debugTraces[].usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
| `data[].requestId` | `String` | 请求编号（本地 UUID） |
| `data[].inputTokens` | `Long` | 输入 Token 数，未知为空 |
| `data[].outputTokens` | `Long` | 输出 Token 数，未知为空 |
| `data[].totalTokens` | `Long` | 合计 Token 数，未知为空 |
| `data[].roleName` | `String` | 角色名字 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/chat/message/list-by-conversation-id?conversationId=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1024,
      "conversationId": 2048,
      "replyId": 1024,
      "type": "role",
      "userId": 4096,
      "roleId": 888,
      "model": "gpt-3.5-turbo",
      "modelId": 123,
      "content": "你好，你好啊",
      "reasoningContent": "要达到这个目标，你需要...",
      "useContext": true,
      "segmentIds": [
        1001
      ],
      "segments": [
        {
          "id": 1024,
          "content": "Java 开发手册",
          "documentId": 24790,
          "documentName": "产品使用手册"
        }
      ],
      "webSearchPages": [
        {
          "name": "示例名称",
          "icon": "example",
          "title": "示例名称",
          "url": "https://s.click.taobao.com/demo123",
          "snippet": "example",
          "summary": "example"
        }
      ],
      "attachmentUrls": [
        "https://s.click.taobao.com/demo123"
      ],
      "blocks": [
        null
      ],
      "usage": {
        "promptTokens": 1,
        "completionTokens": 1,
        "totalTokens": 1,
        "cacheReadInputTokens": 100,
        "cacheWriteInputTokens": 100
      },
      "debugTraces": [
        {
          "traceId": "example",
          "round": 1,
          "model": "example",
          "status": "SUCCESS",
          "durationMs": 100,
          "input": [
            null
          ],
          "output": "example",
          "reasoning": "example",
          "usage": {
            "promptTokens": 1,
            "completionTokens": 1,
            "totalTokens": 1,
            "cacheReadInputTokens": 100,
            "cacheWriteInputTokens": 100
          }
        }
      ]
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持段式（`/send`）与 SSE 流式（`/send-stream`，`Content-Type: text/event-stream`）两种对话模式；管理员可显式开启 `debugMode` 获取 `MODEL_TRACE` 调试事件（不落库、不记明文日志）；AI 对话严格遵循**零资产变更红线**，禁止直接执行扣款/冻结/提现/兑换。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.1.2.4 删除消息

- **接口名称与用途**：删除消息
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/chat/message/delete`
- **源码定位**：`AiChatMessageController#deleteChatMessage`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/chat/AiChatMessageController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 消息编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/chat/message/delete?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持段式（`/send`）与 SSE 流式（`/send-stream`，`Content-Type: text/event-stream`）两种对话模式；管理员可显式开启 `debugMode` 获取 `MODEL_TRACE` 调试事件（不落库、不记明文日志）；AI 对话严格遵循**零资产变更红线**，禁止直接执行扣款/冻结/提现/兑换。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.1.2.5 删除指定对话的消息

- **接口名称与用途**：删除指定对话的消息
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/chat/message/delete-by-conversation-id`
- **源码定位**：`AiChatMessageController#deleteChatMessageByConversationId`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/chat/AiChatMessageController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `conversationId` | Query | `Long` | 是 | 无 | 对话编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/chat/message/delete-by-conversation-id?conversationId=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持段式（`/send`）与 SSE 流式（`/send-stream`，`Content-Type: text/event-stream`）两种对话模式；管理员可显式开启 `debugMode` 获取 `MODEL_TRACE` 调试事件（不落库、不记明文日志）；AI 对话严格遵循**零资产变更红线**，禁止直接执行扣款/冻结/提现/兑换。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.1.2.6 获得消息分页

- **接口名称与用途**：获得消息分页（用于【对话管理】菜单）
- **HTTP 方法与完整路径**：`GET /admin-api/ai/chat/message/page`
- **源码定位**：`AiChatMessageController#getChatMessagePage`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/chat/AiChatMessageController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:chat-conversation:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `conversationId` | Query | `Long` | 否 | 无 | 对话编号 |
| `userId` | Query | `Long` | 否 | 无 | 用户编号 |
| `content` | Query | `String` | 否 | 无 | 消息内容 |
| `createTime` | Query | `LocalDateTime[]` | 否 | 无 | 创建时间；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiChatMessageRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiChatMessageRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 编号 |
| `data.list[].conversationId` | `Long` | 对话编号 |
| `data.list[].replyId` | `Long` | 回复消息编号 |
| `data.list[].type` | `String` | 消息类型 |
| `data.list[].userId` | `Long` | 用户编号 |
| `data.list[].roleId` | `Long` | 角色编号 |
| `data.list[].model` | `String` | 模型标志 |
| `data.list[].modelId` | `Long` | 模型编号 |
| `data.list[].content` | `String` | 聊天内容 |
| `data.list[].reasoningContent` | `String` | 推理内容 |
| `data.list[].useContext` | `Boolean` | 是否携带上下文 |
| `data.list[].segmentIds` | `List<Long>` | 知识库段落编号数组 |
| `data.list[].segments` | `List<KnowledgeSegment>` | 知识库段落数组 |
| `data.list[].segments[].id` | `Long` | 段落编号 |
| `data.list[].segments[].content` | `String` | 切片内容 |
| `data.list[].segments[].documentId` | `Long` | 文档编号 |
| `data.list[].segments[].documentName` | `String` | 文档名称 |
| `data.list[].webSearchPages` | `List<AiWebSearchResponse.WebPage>` | 联网搜索的网页内容数组 |
| `data.list[].webSearchPages[].name` | `String` | 名称 例如说：搜狐网 |
| `data.list[].webSearchPages[].icon` | `String` | 图标 |
| `data.list[].webSearchPages[].title` | `String` | 标题 例如说：186页\|阿里巴巴：2024年环境、社会和治理（ESG）报告 |
| `data.list[].webSearchPages[].url` | `String` | URL 例如说：https://m.sohu.com/a/815036254_121819701/?pvid=000115_3w_a |
| `data.list[].webSearchPages[].snippet` | `String` | 内容的简短描述 |
| `data.list[].webSearchPages[].summary` | `String` | 内容的文本摘要 |
| `data.list[].attachmentUrls` | `List<String>` | 附件 URL 数组 |
| `data.list[].blocks` | `List<java.util.Map<String, Object>>` | 结构化 UI 块 |
| `data.list[].usage` | `ModelUsage` | 模型调用消耗；原始调试输入输出不持久化。 |
| `data.list[].usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data.list[].usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data.list[].usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data.list[].usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data.list[].usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data.list[].debugTraces` | `List<ModelDebugTrace>` | 历史消息不持久化原始模型调试轨迹，字段保留用于协议兼容。 |
| `data.list[].debugTraces[].traceId` | `String` | 关联对象编号 `traceId` [待补充业务语义] |
| `data.list[].debugTraces[].round` | `Integer` | 业务字段 `round` [待补充业务语义] |
| `data.list[].debugTraces[].model` | `String` | 业务字段 `model` [待补充业务语义] |
| `data.list[].debugTraces[].status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.list[].debugTraces[].durationMs` | `Long` | 业务字段 `durationMs` [待补充业务语义] |
| `data.list[].debugTraces[].input` | `List<ModelDebugMessage>` | 业务字段 `input` [待补充业务语义] |
| `data.list[].debugTraces[].output` | `String` | 业务字段 `output` [待补充业务语义] |
| `data.list[].debugTraces[].reasoning` | `String` | 业务字段 `reasoning` [待补充业务语义] |
| `data.list[].debugTraces[].usage` | `ModelUsage` | 模型调用消耗；原始调试输入输出不持久化。 |
| `data.list[].debugTraces[].usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data.list[].debugTraces[].usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data.list[].debugTraces[].usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data.list[].debugTraces[].usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data.list[].debugTraces[].usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
| `data.list[].requestId` | `String` | 请求编号（本地 UUID） |
| `data.list[].inputTokens` | `Long` | 输入 Token 数，未知为空 |
| `data.list[].outputTokens` | `Long` | 输出 Token 数，未知为空 |
| `data.list[].totalTokens` | `Long` | 合计 Token 数，未知为空 |
| `data.list[].roleName` | `String` | 角色名字 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/chat/message/page?pageNo=1&pageSize=10&conversationId=2048&userId=1024&content=你好&createTime=None
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1024,
        "conversationId": 2048,
        "replyId": 1024,
        "type": "role",
        "userId": 4096,
        "roleId": 888,
        "model": "gpt-3.5-turbo",
        "modelId": 123,
        "content": "你好，你好啊",
        "reasoningContent": "要达到这个目标，你需要...",
        "useContext": true,
        "segmentIds": [
          1001
        ],
        "segments": [
          {
            "id": 1024,
            "content": "Java 开发手册",
            "documentId": 24790,
            "documentName": "产品使用手册"
          }
        ],
        "webSearchPages": [
          {
            "name": "示例名称",
            "icon": "example",
            "title": "示例名称",
            "url": "https://s.click.taobao.com/demo123",
            "snippet": "example",
            "summary": "example"
          }
        ],
        "attachmentUrls": [
          "https://s.click.taobao.com/demo123"
        ],
        "blocks": [
          null
        ],
        "usage": {
          "promptTokens": 1,
          "completionTokens": 1,
          "totalTokens": 1,
          "cacheReadInputTokens": 100,
          "cacheWriteInputTokens": 100
        },
        "debugTraces": [
          {
            "traceId": "example",
            "round": 1,
            "model": "example",
            "status": "SUCCESS",
            "durationMs": 100,
            "input": [
              null
            ],
            "output": "example",
            "reasoning": "example",
            "usage": {
              "promptTokens": 1,
              "completionTokens": 1,
              "totalTokens": 1,
              "cacheReadInputTokens": 100,
              "cacheWriteInputTokens": 100
            }
          }
        ]
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持段式（`/send`）与 SSE 流式（`/send-stream`，`Content-Type: text/event-stream`）两种对话模式；管理员可显式开启 `debugMode` 获取 `MODEL_TRACE` 调试事件（不落库、不记明文日志）；AI 对话严格遵循**零资产变更红线**，禁止直接执行扣款/冻结/提现/兑换。

#### 5.1.2.7 管理员删除消息

- **接口名称与用途**：管理员删除消息
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/chat/message/delete-by-admin`
- **源码定位**：`AiChatMessageController#deleteChatMessageByAdmin`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/chat/AiChatMessageController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:chat-message:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 消息编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/chat/message/delete-by-admin?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持段式（`/send`）与 SSE 流式（`/send-stream`，`Content-Type: text/event-stream`）两种对话模式；管理员可显式开启 `debugMode` 获取 `MODEL_TRACE` 调试事件（不落库、不记明文日志）；AI 对话严格遵循**零资产变更红线**，禁止直接执行扣款/冻结/提现/兑换。

## 5.2 角色、模型、密钥与内置工具

### 5.2.1 AiChatRoleController（管理后台 - AI 聊天角色）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiChatRoleController.java` ｜ 接口数：**16**

#### 5.2.1.1 获得【我的】聊天角色分页

- **接口名称与用途**：获得【我的】聊天角色分页
- **HTTP 方法与完整路径**：`GET /admin-api/ai/chat-role/my-page`
- **源码定位**：`AiChatRoleController#getChatRoleMyPage`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiChatRoleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `name` | Query | `String` | 否 | 无 | 角色名称 |
| `category` | Query | `String` | 否 | 无 | 角色类别 |
| `publicStatus` | Query | `Boolean` | 否 | 无 | 是否公开 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiChatRoleRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiChatRoleRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 角色编号 |
| `data.list[].userId` | `Long` | 用户编号 |
| `data.list[].modelId` | `Long` | 模型编号 |
| `data.list[].modelName` | `String` | 模型名字 |
| `data.list[].model` | `String` | 模型标识 |
| `data.list[].name` | `String` | 角色名称 |
| `data.list[].avatar` | `String` | 角色头像 |
| `data.list[].category` | `String` | 角色类别 |
| `data.list[].presetCode` | `String` | 业务字段 `presetCode` [待补充业务语义] |
| `data.list[].roleType` | `String` | 业务字段 `roleType` [待补充业务语义] |
| `data.list[].audience` | `String` | 业务字段 `audience` [待补充业务语义] |
| `data.list[].channelScope` | `String` | 业务字段 `channelScope` [待补充业务语义] |
| `data.list[].sort` | `Integer` | 角色排序 |
| `data.list[].description` | `String` | 角色描述 |
| `data.list[].systemMessage` | `String` | 角色设定 |
| `data.list[].knowledgeIds` | `List<Long>` | 引用的知识库编号列表 |
| `data.list[].toolIds` | `List<Long>` | 引用的工具编号列表 |
| `data.list[].mcpClientNames` | `List<String>` | 引用的 MCP Client 名字列表 |
| `data.list[].skillIds` | `List<Long>` | 关联对象编号列表 `skillIds` [待补充业务语义] |
| `data.list[].packageSkillIds` | `List<Long>` | 绑定的文件型技能包编号 |
| `data.list[].mcpPolicyId` | `Long` | 关联对象编号 `mcpPolicyId` [待补充业务语义] |
| `data.list[].riskLevel` | `String` | 业务字段 `riskLevel` [待补充业务语义] |
| `data.list[].version` | `Integer` | 业务字段 `version` [待补充业务语义] |
| `data.list[].publishStatus` | `String` | 业务字段 `publishStatus` [待补充业务语义] |
| `data.list[].allowMutation` | `Boolean` | 业务字段 `allowMutation` [待补充业务语义] |
| `data.list[].publicStatus` | `Boolean` | 是否公开 |
| `data.list[].memberEnabled` | `Boolean` | 是否允许会员使用 |
| `data.list[].status` | `Integer` | 状态 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/chat-role/my-page?pageNo=1&pageSize=10&name=李四&category=创作&publicStatus=False
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 32746,
        "userId": 9442,
        "modelId": 17640,
        "modelName": "张三",
        "model": "gpt-3.5-turbo-0125",
        "name": "李四",
        "avatar": "https://www.iocoder.cn/1.png",
        "category": "创作",
        "presetCode": "DEMO_CODE",
        "roleType": "example",
        "audience": "example",
        "channelScope": "example",
        "sort": 1,
        "description": "你说的对",
        "systemMessage": "example",
        "knowledgeIds": [
          1001
        ],
        "toolIds": [
          1001
        ],
        "mcpClientNames": [
          "示例名称"
        ]
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持管理端角色配置及已发布角色查询；角色配置严禁绑定 `ASSET_WRITE` 级资产变更工具（如 `cps_create_token_exchange`）；`/list` 与 `/preset-list` 已标记 `@Deprecated`，请统一迁移至 `/published-list`。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.2.1.2 获得【我的】聊天角色

- **接口名称与用途**：获得【我的】聊天角色
- **HTTP 方法与完整路径**：`GET /admin-api/ai/chat-role/get-my`
- **源码定位**：`AiChatRoleController#getChatRoleMy`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiChatRoleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiChatRoleRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiChatRoleRespVO` | 返回对象 |
| `data.id` | `Long` | 角色编号 |
| `data.userId` | `Long` | 用户编号 |
| `data.modelId` | `Long` | 模型编号 |
| `data.modelName` | `String` | 模型名字 |
| `data.model` | `String` | 模型标识 |
| `data.name` | `String` | 角色名称 |
| `data.avatar` | `String` | 角色头像 |
| `data.category` | `String` | 角色类别 |
| `data.presetCode` | `String` | 业务字段 `presetCode` [待补充业务语义] |
| `data.roleType` | `String` | 业务字段 `roleType` [待补充业务语义] |
| `data.audience` | `String` | 业务字段 `audience` [待补充业务语义] |
| `data.channelScope` | `String` | 业务字段 `channelScope` [待补充业务语义] |
| `data.sort` | `Integer` | 角色排序 |
| `data.description` | `String` | 角色描述 |
| `data.systemMessage` | `String` | 角色设定 |
| `data.knowledgeIds` | `List<Long>` | 引用的知识库编号列表 |
| `data.toolIds` | `List<Long>` | 引用的工具编号列表 |
| `data.mcpClientNames` | `List<String>` | 引用的 MCP Client 名字列表 |
| `data.skillIds` | `List<Long>` | 关联对象编号列表 `skillIds` [待补充业务语义] |
| `data.packageSkillIds` | `List<Long>` | 绑定的文件型技能包编号 |
| `data.mcpPolicyId` | `Long` | 关联对象编号 `mcpPolicyId` [待补充业务语义] |
| `data.riskLevel` | `String` | 业务字段 `riskLevel` [待补充业务语义] |
| `data.version` | `Integer` | 业务字段 `version` [待补充业务语义] |
| `data.publishStatus` | `String` | 业务字段 `publishStatus` [待补充业务语义] |
| `data.allowMutation` | `Boolean` | 业务字段 `allowMutation` [待补充业务语义] |
| `data.publicStatus` | `Boolean` | 是否公开 |
| `data.memberEnabled` | `Boolean` | 是否允许会员使用 |
| `data.status` | `Integer` | 状态 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/chat-role/get-my?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 32746,
    "userId": 9442,
    "modelId": 17640,
    "modelName": "张三",
    "model": "gpt-3.5-turbo-0125",
    "name": "李四",
    "avatar": "https://www.iocoder.cn/1.png",
    "category": "创作",
    "presetCode": "DEMO_CODE",
    "roleType": "example",
    "audience": "example",
    "channelScope": "example",
    "sort": 1,
    "description": "你说的对",
    "systemMessage": "example",
    "knowledgeIds": [
      1001
    ],
    "toolIds": [
      1001
    ],
    "mcpClientNames": [
      "示例名称"
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持管理端角色配置及已发布角色查询；角色配置严禁绑定 `ASSET_WRITE` 级资产变更工具（如 `cps_create_token_exchange`）；`/list` 与 `/preset-list` 已标记 `@Deprecated`，请统一迁移至 `/published-list`。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.2.1.3 创建【我的】聊天角色

- **接口名称与用途**：创建【我的】聊天角色
- **HTTP 方法与完整路径**：`POST /admin-api/ai/chat-role/create-my`
- **源码定位**：`AiChatRoleController#createChatRoleMy`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiChatRoleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 角色编号 |
| `version` | Body | `Integer` | 否 | 无 | 期望当前版本，用于避免覆盖他人修改 |
| `name` | Body | `String` | 是 | @NotEmpty(角色名称不能为空) | 角色名称 |
| `avatar` | Body | `String` | 是 | @NotEmpty(角色头像不能为空), @URL(message = "角色头像必须是 URL 格式") | 角色头像 |
| `description` | Body | `String` | 是 | @NotEmpty(角色描述不能为空) | 角色描述 |
| `systemMessage` | Body | `String` | 是 | @NotEmpty(角色设定不能为空) | 角色设定 |
| `knowledgeIds` | Body | `List<Long>` | 否 | 无 | 引用的知识库编号列表 |
| `toolIds` | Body | `List<Long>` | 否 | 无 | 引用的工具编号列表 |
| `mcpClientNames` | Body | `List<String>` | 否 | 无 | 引用的 MCP Client 名字列表 |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 32746,
  "version": 1,
  "name": "李四",
  "avatar": "https://www.iocoder.cn/1.png",
  "description": "你说的对",
  "systemMessage": "现在开始你扮演一位程序员，你是一名优秀的程序员，具有很强的逻辑思维能力，总能高效的解决问题",
  "knowledgeIds": [
    1001
  ],
  "toolIds": [
    1001
  ],
  "mcpClientNames": [
    "示例名称"
  ]
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持管理端角色配置及已发布角色查询；角色配置严禁绑定 `ASSET_WRITE` 级资产变更工具（如 `cps_create_token_exchange`）；`/list` 与 `/preset-list` 已标记 `@Deprecated`，请统一迁移至 `/published-list`。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.2.1.4 更新【我的】聊天角色

- **接口名称与用途**：更新【我的】聊天角色
- **HTTP 方法与完整路径**：`PUT /admin-api/ai/chat-role/update-my`
- **源码定位**：`AiChatRoleController#updateChatRoleMy`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiChatRoleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 角色编号 |
| `version` | Body | `Integer` | 否 | 无 | 期望当前版本，用于避免覆盖他人修改 |
| `name` | Body | `String` | 是 | @NotEmpty(角色名称不能为空) | 角色名称 |
| `avatar` | Body | `String` | 是 | @NotEmpty(角色头像不能为空), @URL(message = "角色头像必须是 URL 格式") | 角色头像 |
| `description` | Body | `String` | 是 | @NotEmpty(角色描述不能为空) | 角色描述 |
| `systemMessage` | Body | `String` | 是 | @NotEmpty(角色设定不能为空) | 角色设定 |
| `knowledgeIds` | Body | `List<Long>` | 否 | 无 | 引用的知识库编号列表 |
| `toolIds` | Body | `List<Long>` | 否 | 无 | 引用的工具编号列表 |
| `mcpClientNames` | Body | `List<String>` | 否 | 无 | 引用的 MCP Client 名字列表 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 32746,
  "version": 1,
  "name": "李四",
  "avatar": "https://www.iocoder.cn/1.png",
  "description": "你说的对",
  "systemMessage": "现在开始你扮演一位程序员，你是一名优秀的程序员，具有很强的逻辑思维能力，总能高效的解决问题",
  "knowledgeIds": [
    1001
  ],
  "toolIds": [
    1001
  ],
  "mcpClientNames": [
    "示例名称"
  ]
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持管理端角色配置及已发布角色查询；角色配置严禁绑定 `ASSET_WRITE` 级资产变更工具（如 `cps_create_token_exchange`）；`/list` 与 `/preset-list` 已标记 `@Deprecated`，请统一迁移至 `/published-list`。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.2.1.5 删除【我的】聊天角色

- **接口名称与用途**：删除【我的】聊天角色
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/chat-role/delete-my`
- **源码定位**：`AiChatRoleController#deleteChatRoleMy`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiChatRoleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/chat-role/delete-my?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持管理端角色配置及已发布角色查询；角色配置严禁绑定 `ASSET_WRITE` 级资产变更工具（如 `cps_create_token_exchange`）；`/list` 与 `/preset-list` 已标记 `@Deprecated`，请统一迁移至 `/published-list`。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.2.1.6 获得聊天角色的分类列表

- **接口名称与用途**：获得聊天角色的分类列表
- **HTTP 方法与完整路径**：`GET /admin-api/ai/chat-role/category-list`
- **源码定位**：`AiChatRoleController#getChatRoleCategoryList`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiChatRoleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<String>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<String>` | 返回列表 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/chat-role/category-list
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    "example"
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持管理端角色配置及已发布角色查询；角色配置严禁绑定 `ASSET_WRITE` 级资产变更工具（如 `cps_create_token_exchange`）；`/list` 与 `/preset-list` 已标记 `@Deprecated`，请统一迁移至 `/published-list`。

#### 5.2.1.7 获得聊天框可选择的已发布角色

- **接口名称与用途**：获得聊天框可选择的已发布角色
- **HTTP 方法与完整路径**：`GET /admin-api/ai/chat-role/published-list`
- **源码定位**：`AiChatRoleController#getPublishedChatRoleList`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiChatRoleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<AiChatRoleRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AiChatRoleRespVO>` | 返回列表 |
| `data[].id` | `Long` | 角色编号 |
| `data[].userId` | `Long` | 用户编号 |
| `data[].modelId` | `Long` | 模型编号 |
| `data[].modelName` | `String` | 模型名字 |
| `data[].model` | `String` | 模型标识 |
| `data[].name` | `String` | 角色名称 |
| `data[].avatar` | `String` | 角色头像 |
| `data[].category` | `String` | 角色类别 |
| `data[].presetCode` | `String` | 业务字段 `presetCode` [待补充业务语义] |
| `data[].roleType` | `String` | 业务字段 `roleType` [待补充业务语义] |
| `data[].audience` | `String` | 业务字段 `audience` [待补充业务语义] |
| `data[].channelScope` | `String` | 业务字段 `channelScope` [待补充业务语义] |
| `data[].sort` | `Integer` | 角色排序 |
| `data[].description` | `String` | 角色描述 |
| `data[].systemMessage` | `String` | 角色设定 |
| `data[].knowledgeIds` | `List<Long>` | 引用的知识库编号列表 |
| `data[].toolIds` | `List<Long>` | 引用的工具编号列表 |
| `data[].mcpClientNames` | `List<String>` | 引用的 MCP Client 名字列表 |
| `data[].skillIds` | `List<Long>` | 关联对象编号列表 `skillIds` [待补充业务语义] |
| `data[].packageSkillIds` | `List<Long>` | 绑定的文件型技能包编号 |
| `data[].mcpPolicyId` | `Long` | 关联对象编号 `mcpPolicyId` [待补充业务语义] |
| `data[].riskLevel` | `String` | 业务字段 `riskLevel` [待补充业务语义] |
| `data[].version` | `Integer` | 业务字段 `version` [待补充业务语义] |
| `data[].publishStatus` | `String` | 业务字段 `publishStatus` [待补充业务语义] |
| `data[].allowMutation` | `Boolean` | 业务字段 `allowMutation` [待补充业务语义] |
| `data[].publicStatus` | `Boolean` | 是否公开 |
| `data[].memberEnabled` | `Boolean` | 是否允许会员使用 |
| `data[].status` | `Integer` | 状态 |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/chat-role/published-list
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 32746,
      "userId": 9442,
      "modelId": 17640,
      "modelName": "张三",
      "model": "gpt-3.5-turbo-0125",
      "name": "李四",
      "avatar": "https://www.iocoder.cn/1.png",
      "category": "创作",
      "presetCode": "DEMO_CODE",
      "roleType": "example",
      "audience": "example",
      "channelScope": "example",
      "sort": 1,
      "description": "你说的对",
      "systemMessage": "example",
      "knowledgeIds": [
        1001
      ],
      "toolIds": [
        1001
      ],
      "mcpClientNames": [
        "示例名称"
      ]
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持管理端角色配置及已发布角色查询；角色配置严禁绑定 `ASSET_WRITE` 级资产变更工具（如 `cps_create_token_exchange`）；`/list` 与 `/preset-list` 已标记 `@Deprecated`，请统一迁移至 `/published-list`。

#### 5.2.1.8 兼容旧客户端：获得聊天角色列表 `[已废弃]`

- **接口名称与用途**：兼容旧客户端：获得聊天角色列表 `[已废弃]`
- **HTTP 方法与完整路径**：`GET /admin-api/ai/chat-role/list`
- **源码定位**：`AiChatRoleController#getChatRoleList`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiChatRoleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<AiChatRoleRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AiChatRoleRespVO>` | 返回列表 |
| `data[].id` | `Long` | 角色编号 |
| `data[].userId` | `Long` | 用户编号 |
| `data[].modelId` | `Long` | 模型编号 |
| `data[].modelName` | `String` | 模型名字 |
| `data[].model` | `String` | 模型标识 |
| `data[].name` | `String` | 角色名称 |
| `data[].avatar` | `String` | 角色头像 |
| `data[].category` | `String` | 角色类别 |
| `data[].presetCode` | `String` | 业务字段 `presetCode` [待补充业务语义] |
| `data[].roleType` | `String` | 业务字段 `roleType` [待补充业务语义] |
| `data[].audience` | `String` | 业务字段 `audience` [待补充业务语义] |
| `data[].channelScope` | `String` | 业务字段 `channelScope` [待补充业务语义] |
| `data[].sort` | `Integer` | 角色排序 |
| `data[].description` | `String` | 角色描述 |
| `data[].systemMessage` | `String` | 角色设定 |
| `data[].knowledgeIds` | `List<Long>` | 引用的知识库编号列表 |
| `data[].toolIds` | `List<Long>` | 引用的工具编号列表 |
| `data[].mcpClientNames` | `List<String>` | 引用的 MCP Client 名字列表 |
| `data[].skillIds` | `List<Long>` | 关联对象编号列表 `skillIds` [待补充业务语义] |
| `data[].packageSkillIds` | `List<Long>` | 绑定的文件型技能包编号 |
| `data[].mcpPolicyId` | `Long` | 关联对象编号 `mcpPolicyId` [待补充业务语义] |
| `data[].riskLevel` | `String` | 业务字段 `riskLevel` [待补充业务语义] |
| `data[].version` | `Integer` | 业务字段 `version` [待补充业务语义] |
| `data[].publishStatus` | `String` | 业务字段 `publishStatus` [待补充业务语义] |
| `data[].allowMutation` | `Boolean` | 业务字段 `allowMutation` [待补充业务语义] |
| `data[].publicStatus` | `Boolean` | 是否公开 |
| `data[].memberEnabled` | `Boolean` | 是否允许会员使用 |
| `data[].status` | `Integer` | 状态 |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/chat-role/list
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 32746,
      "userId": 9442,
      "modelId": 17640,
      "modelName": "张三",
      "model": "gpt-3.5-turbo-0125",
      "name": "李四",
      "avatar": "https://www.iocoder.cn/1.png",
      "category": "创作",
      "presetCode": "DEMO_CODE",
      "roleType": "example",
      "audience": "example",
      "channelScope": "example",
      "sort": 1,
      "description": "你说的对",
      "systemMessage": "example",
      "knowledgeIds": [
        1001
      ],
      "toolIds": [
        1001
      ],
      "mcpClientNames": [
        "示例名称"
      ]
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持管理端角色配置及已发布角色查询；角色配置严禁绑定 `ASSET_WRITE` 级资产变更工具（如 `cps_create_token_exchange`）；`/list` 与 `/preset-list` 已标记 `@Deprecated`，请统一迁移至 `/published-list`。 **已废弃（`@Deprecated`）**：仅保留向后兼容，新接入请改用替代接口。

#### 5.2.1.9 兼容旧客户端：获得聊天角色列表 `[已废弃]`

- **接口名称与用途**：兼容旧客户端：获得聊天角色列表 `[已废弃]`
- **HTTP 方法与完整路径**：`GET /admin-api/ai/chat-role/preset-list`
- **源码定位**：`AiChatRoleController#getPresetList`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiChatRoleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<AiChatRoleRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AiChatRoleRespVO>` | 返回列表 |
| `data[].id` | `Long` | 角色编号 |
| `data[].userId` | `Long` | 用户编号 |
| `data[].modelId` | `Long` | 模型编号 |
| `data[].modelName` | `String` | 模型名字 |
| `data[].model` | `String` | 模型标识 |
| `data[].name` | `String` | 角色名称 |
| `data[].avatar` | `String` | 角色头像 |
| `data[].category` | `String` | 角色类别 |
| `data[].presetCode` | `String` | 业务字段 `presetCode` [待补充业务语义] |
| `data[].roleType` | `String` | 业务字段 `roleType` [待补充业务语义] |
| `data[].audience` | `String` | 业务字段 `audience` [待补充业务语义] |
| `data[].channelScope` | `String` | 业务字段 `channelScope` [待补充业务语义] |
| `data[].sort` | `Integer` | 角色排序 |
| `data[].description` | `String` | 角色描述 |
| `data[].systemMessage` | `String` | 角色设定 |
| `data[].knowledgeIds` | `List<Long>` | 引用的知识库编号列表 |
| `data[].toolIds` | `List<Long>` | 引用的工具编号列表 |
| `data[].mcpClientNames` | `List<String>` | 引用的 MCP Client 名字列表 |
| `data[].skillIds` | `List<Long>` | 关联对象编号列表 `skillIds` [待补充业务语义] |
| `data[].packageSkillIds` | `List<Long>` | 绑定的文件型技能包编号 |
| `data[].mcpPolicyId` | `Long` | 关联对象编号 `mcpPolicyId` [待补充业务语义] |
| `data[].riskLevel` | `String` | 业务字段 `riskLevel` [待补充业务语义] |
| `data[].version` | `Integer` | 业务字段 `version` [待补充业务语义] |
| `data[].publishStatus` | `String` | 业务字段 `publishStatus` [待补充业务语义] |
| `data[].allowMutation` | `Boolean` | 业务字段 `allowMutation` [待补充业务语义] |
| `data[].publicStatus` | `Boolean` | 是否公开 |
| `data[].memberEnabled` | `Boolean` | 是否允许会员使用 |
| `data[].status` | `Integer` | 状态 |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/chat-role/preset-list
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 32746,
      "userId": 9442,
      "modelId": 17640,
      "modelName": "张三",
      "model": "gpt-3.5-turbo-0125",
      "name": "李四",
      "avatar": "https://www.iocoder.cn/1.png",
      "category": "创作",
      "presetCode": "DEMO_CODE",
      "roleType": "example",
      "audience": "example",
      "channelScope": "example",
      "sort": 1,
      "description": "你说的对",
      "systemMessage": "example",
      "knowledgeIds": [
        1001
      ],
      "toolIds": [
        1001
      ],
      "mcpClientNames": [
        "示例名称"
      ]
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持管理端角色配置及已发布角色查询；角色配置严禁绑定 `ASSET_WRITE` 级资产变更工具（如 `cps_create_token_exchange`）；`/list` 与 `/preset-list` 已标记 `@Deprecated`，请统一迁移至 `/published-list`。 **已废弃（`@Deprecated`）**：仅保留向后兼容，新接入请改用替代接口。

#### 5.2.1.10 获得角色有效能力摘要

- **接口名称与用途**：获得角色有效能力摘要
- **HTTP 方法与完整路径**：`GET /admin-api/ai/chat-role/capability-summary`
- **源码定位**：`AiChatRoleController#getCapabilitySummary`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiChatRoleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `roleId` | Query | `Long` | 是 | 无 | 聊天角色编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Map<String, Object>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Map<String, Object>` | 业务数据（`Map<String, Object>`） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/chat-role/capability-summary?roleId=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "key": "value"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持管理端角色配置及已发布角色查询；角色配置严禁绑定 `ASSET_WRITE` 级资产变更工具（如 `cps_create_token_exchange`）；`/list` 与 `/preset-list` 已标记 `@Deprecated`，请统一迁移至 `/published-list`。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.2.1.11 查询角色版本历史

- **接口名称与用途**：查询角色版本历史
- **HTTP 方法与完整路径**：`GET /admin-api/ai/chat-role/version/list`
- **源码定位**：`AiChatRoleController#versionHistory`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiChatRoleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:chat-role:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `roleId` | Query | `Long` | 是 | 无 | 聊天角色编号 |
- **响应体结构表**：统一响应包装 `CommonResult<List<com.qiji.cps.module.ai.controller.admin.model.vo.chatRole.AiChatRoleVersionRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<com.qiji.cps.module.ai.controller.admin.model.vo.chatRole.AiChatRoleVersionRespVO>` | 返回列表 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/chat-role/version/list?roleId=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {}
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持管理端角色配置及已发布角色查询；角色配置严禁绑定 `ASSET_WRITE` 级资产变更工具（如 `cps_create_token_exchange`）；`/list` 与 `/preset-list` 已标记 `@Deprecated`，请统一迁移至 `/published-list`。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.2.1.12 创建聊天角色

- **接口名称与用途**：创建聊天角色
- **HTTP 方法与完整路径**：`POST /admin-api/ai/chat-role/create`
- **源码定位**：`AiChatRoleController#createChatRole`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiChatRoleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:chat-role:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 角色编号 |
| `modelId` | Body | `Long` | 否 | 无 | 模型编号 |
| `name` | Body | `String` | 是 | @NotEmpty(角色名称不能为空) | 角色名称 |
| `avatar` | Body | `String` | 是 | @NotEmpty(角色头像不能为空), @URL(message = "角色头像必须是 URL 格式") | 角色头像 |
| `category` | Body | `String` | 是 | @NotEmpty(角色类别不能为空) | 角色类别 |
| `presetCode` | Body | `String` | 否 | 无 | 系统预设编码 |
| `roleType` | Body | `String` | 否 | 无 | 角色类型 |
| `audience` | Body | `String` | 否 | 无 | 适用用户类型 |
| `channelScope` | Body | `String` | 否 | 无 | 适用渠道 |
| `sort` | Body | `Integer` | 是 | @NotNull(角色排序不能为空) | 角色排序 |
| `description` | Body | `String` | 是 | @NotEmpty(角色描述不能为空) | 角色描述 |
| `systemMessage` | Body | `String` | 是 | @NotEmpty(角色设定不能为空) | 角色设定 |
| `knowledgeIds` | Body | `List<Long>` | 否 | 无 | 引用的知识库编号列表 |
| `toolIds` | Body | `List<Long>` | 否 | 无 | 引用的工具编号列表 |
| `mcpClientNames` | Body | `List<String>` | 否 | 无 | 引用的 MCP Client 名字列表 |
| `skillIds` | Body | `List<Long>` | 否 | 无 | 绑定的 Skill 编号列表 |
| `packageSkillIds` | Body | `List<Long>` | 否 | 无 | 绑定的文件型技能包编号 |
| `mcpPolicyId` | Body | `Long` | 否 | 无 | MCP 权限策略编号 |
| `riskLevel` | Body | `String` | 否 | 无 | 风险级别 |
| `version` | Body | `Integer` | 否 | 无 | 角色版本 |
| `publishStatus` | Body | `String` | 否 | 无 | 发布状态 |
| `allowMutation` | Body | `Boolean` | 否 | 无 | 是否允许执行变更类工具 |
| `publicStatus` | Body | `Boolean` | 是 | @NotNull(是否公开不能为空) | 是否公开 |
| `memberEnabled` | Body | `Boolean` | 否 | 无 | 是否允许会员使用；默认 `false` |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空), @InEnum(CommonStatusEnum) | 状态；枚举 `CommonStatusEnum` |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 32746,
  "modelId": 17640,
  "name": "李四",
  "avatar": "https://www.iocoder.cn/1.png",
  "category": "创作",
  "presetCode": "traffic_selection_officer",
  "roleType": "PRESET",
  "audience": "ADMIN",
  "channelScope": "WECHAT_VIDEO",
  "sort": 1,
  "description": "你说的对",
  "systemMessage": "现在开始你扮演一位程序员，你是一名优秀的程序员，具有很强的逻辑思维能力，总能高效的解决问题",
  "knowledgeIds": [
    1001
  ],
  "toolIds": [
    1001
  ],
  "mcpClientNames": [
    "示例名称"
  ],
  "skillIds": [
    1001
  ],
  "packageSkillIds": [
    1001
  ],
  "mcpPolicyId": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持管理端角色配置及已发布角色查询；角色配置严禁绑定 `ASSET_WRITE` 级资产变更工具（如 `cps_create_token_exchange`）；`/list` 与 `/preset-list` 已标记 `@Deprecated`，请统一迁移至 `/published-list`。

#### 5.2.1.13 更新聊天角色

- **接口名称与用途**：更新聊天角色
- **HTTP 方法与完整路径**：`PUT /admin-api/ai/chat-role/update`
- **源码定位**：`AiChatRoleController#updateChatRole`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiChatRoleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:chat-role:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 角色编号 |
| `modelId` | Body | `Long` | 否 | 无 | 模型编号 |
| `name` | Body | `String` | 是 | @NotEmpty(角色名称不能为空) | 角色名称 |
| `avatar` | Body | `String` | 是 | @NotEmpty(角色头像不能为空), @URL(message = "角色头像必须是 URL 格式") | 角色头像 |
| `category` | Body | `String` | 是 | @NotEmpty(角色类别不能为空) | 角色类别 |
| `presetCode` | Body | `String` | 否 | 无 | 系统预设编码 |
| `roleType` | Body | `String` | 否 | 无 | 角色类型 |
| `audience` | Body | `String` | 否 | 无 | 适用用户类型 |
| `channelScope` | Body | `String` | 否 | 无 | 适用渠道 |
| `sort` | Body | `Integer` | 是 | @NotNull(角色排序不能为空) | 角色排序 |
| `description` | Body | `String` | 是 | @NotEmpty(角色描述不能为空) | 角色描述 |
| `systemMessage` | Body | `String` | 是 | @NotEmpty(角色设定不能为空) | 角色设定 |
| `knowledgeIds` | Body | `List<Long>` | 否 | 无 | 引用的知识库编号列表 |
| `toolIds` | Body | `List<Long>` | 否 | 无 | 引用的工具编号列表 |
| `mcpClientNames` | Body | `List<String>` | 否 | 无 | 引用的 MCP Client 名字列表 |
| `skillIds` | Body | `List<Long>` | 否 | 无 | 绑定的 Skill 编号列表 |
| `packageSkillIds` | Body | `List<Long>` | 否 | 无 | 绑定的文件型技能包编号 |
| `mcpPolicyId` | Body | `Long` | 否 | 无 | MCP 权限策略编号 |
| `riskLevel` | Body | `String` | 否 | 无 | 风险级别 |
| `version` | Body | `Integer` | 否 | 无 | 角色版本 |
| `publishStatus` | Body | `String` | 否 | 无 | 发布状态 |
| `allowMutation` | Body | `Boolean` | 否 | 无 | 是否允许执行变更类工具 |
| `publicStatus` | Body | `Boolean` | 是 | @NotNull(是否公开不能为空) | 是否公开 |
| `memberEnabled` | Body | `Boolean` | 否 | 无 | 是否允许会员使用；默认 `false` |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空), @InEnum(CommonStatusEnum) | 状态；枚举 `CommonStatusEnum` |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 32746,
  "modelId": 17640,
  "name": "李四",
  "avatar": "https://www.iocoder.cn/1.png",
  "category": "创作",
  "presetCode": "traffic_selection_officer",
  "roleType": "PRESET",
  "audience": "ADMIN",
  "channelScope": "WECHAT_VIDEO",
  "sort": 1,
  "description": "你说的对",
  "systemMessage": "现在开始你扮演一位程序员，你是一名优秀的程序员，具有很强的逻辑思维能力，总能高效的解决问题",
  "knowledgeIds": [
    1001
  ],
  "toolIds": [
    1001
  ],
  "mcpClientNames": [
    "示例名称"
  ],
  "skillIds": [
    1001
  ],
  "packageSkillIds": [
    1001
  ],
  "mcpPolicyId": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持管理端角色配置及已发布角色查询；角色配置严禁绑定 `ASSET_WRITE` 级资产变更工具（如 `cps_create_token_exchange`）；`/list` 与 `/preset-list` 已标记 `@Deprecated`，请统一迁移至 `/published-list`。

#### 5.2.1.14 删除聊天角色

- **接口名称与用途**：删除聊天角色
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/chat-role/delete`
- **源码定位**：`AiChatRoleController#deleteChatRole`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiChatRoleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:chat-role:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/chat-role/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持管理端角色配置及已发布角色查询；角色配置严禁绑定 `ASSET_WRITE` 级资产变更工具（如 `cps_create_token_exchange`）；`/list` 与 `/preset-list` 已标记 `@Deprecated`，请统一迁移至 `/published-list`。

#### 5.2.1.15 获得聊天角色

- **接口名称与用途**：获得聊天角色
- **HTTP 方法与完整路径**：`GET /admin-api/ai/chat-role/get`
- **源码定位**：`AiChatRoleController#getChatRole`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiChatRoleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:chat-role:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiChatRoleRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiChatRoleRespVO` | 返回对象 |
| `data.id` | `Long` | 角色编号 |
| `data.userId` | `Long` | 用户编号 |
| `data.modelId` | `Long` | 模型编号 |
| `data.modelName` | `String` | 模型名字 |
| `data.model` | `String` | 模型标识 |
| `data.name` | `String` | 角色名称 |
| `data.avatar` | `String` | 角色头像 |
| `data.category` | `String` | 角色类别 |
| `data.presetCode` | `String` | 业务字段 `presetCode` [待补充业务语义] |
| `data.roleType` | `String` | 业务字段 `roleType` [待补充业务语义] |
| `data.audience` | `String` | 业务字段 `audience` [待补充业务语义] |
| `data.channelScope` | `String` | 业务字段 `channelScope` [待补充业务语义] |
| `data.sort` | `Integer` | 角色排序 |
| `data.description` | `String` | 角色描述 |
| `data.systemMessage` | `String` | 角色设定 |
| `data.knowledgeIds` | `List<Long>` | 引用的知识库编号列表 |
| `data.toolIds` | `List<Long>` | 引用的工具编号列表 |
| `data.mcpClientNames` | `List<String>` | 引用的 MCP Client 名字列表 |
| `data.skillIds` | `List<Long>` | 关联对象编号列表 `skillIds` [待补充业务语义] |
| `data.packageSkillIds` | `List<Long>` | 绑定的文件型技能包编号 |
| `data.mcpPolicyId` | `Long` | 关联对象编号 `mcpPolicyId` [待补充业务语义] |
| `data.riskLevel` | `String` | 业务字段 `riskLevel` [待补充业务语义] |
| `data.version` | `Integer` | 业务字段 `version` [待补充业务语义] |
| `data.publishStatus` | `String` | 业务字段 `publishStatus` [待补充业务语义] |
| `data.allowMutation` | `Boolean` | 业务字段 `allowMutation` [待补充业务语义] |
| `data.publicStatus` | `Boolean` | 是否公开 |
| `data.memberEnabled` | `Boolean` | 是否允许会员使用 |
| `data.status` | `Integer` | 状态 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/chat-role/get?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 32746,
    "userId": 9442,
    "modelId": 17640,
    "modelName": "张三",
    "model": "gpt-3.5-turbo-0125",
    "name": "李四",
    "avatar": "https://www.iocoder.cn/1.png",
    "category": "创作",
    "presetCode": "DEMO_CODE",
    "roleType": "example",
    "audience": "example",
    "channelScope": "example",
    "sort": 1,
    "description": "你说的对",
    "systemMessage": "example",
    "knowledgeIds": [
      1001
    ],
    "toolIds": [
      1001
    ],
    "mcpClientNames": [
      "示例名称"
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持管理端角色配置及已发布角色查询；角色配置严禁绑定 `ASSET_WRITE` 级资产变更工具（如 `cps_create_token_exchange`）；`/list` 与 `/preset-list` 已标记 `@Deprecated`，请统一迁移至 `/published-list`。

#### 5.2.1.16 获得聊天角色分页

- **接口名称与用途**：获得聊天角色分页
- **HTTP 方法与完整路径**：`GET /admin-api/ai/chat-role/page`
- **源码定位**：`AiChatRoleController#getChatRolePage`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiChatRoleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:chat-role:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `name` | Query | `String` | 否 | 无 | 角色名称 |
| `category` | Query | `String` | 否 | 无 | 角色类别 |
| `publicStatus` | Query | `Boolean` | 否 | 无 | 是否公开 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiChatRoleRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiChatRoleRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 角色编号 |
| `data.list[].userId` | `Long` | 用户编号 |
| `data.list[].modelId` | `Long` | 模型编号 |
| `data.list[].modelName` | `String` | 模型名字 |
| `data.list[].model` | `String` | 模型标识 |
| `data.list[].name` | `String` | 角色名称 |
| `data.list[].avatar` | `String` | 角色头像 |
| `data.list[].category` | `String` | 角色类别 |
| `data.list[].presetCode` | `String` | 业务字段 `presetCode` [待补充业务语义] |
| `data.list[].roleType` | `String` | 业务字段 `roleType` [待补充业务语义] |
| `data.list[].audience` | `String` | 业务字段 `audience` [待补充业务语义] |
| `data.list[].channelScope` | `String` | 业务字段 `channelScope` [待补充业务语义] |
| `data.list[].sort` | `Integer` | 角色排序 |
| `data.list[].description` | `String` | 角色描述 |
| `data.list[].systemMessage` | `String` | 角色设定 |
| `data.list[].knowledgeIds` | `List<Long>` | 引用的知识库编号列表 |
| `data.list[].toolIds` | `List<Long>` | 引用的工具编号列表 |
| `data.list[].mcpClientNames` | `List<String>` | 引用的 MCP Client 名字列表 |
| `data.list[].skillIds` | `List<Long>` | 关联对象编号列表 `skillIds` [待补充业务语义] |
| `data.list[].packageSkillIds` | `List<Long>` | 绑定的文件型技能包编号 |
| `data.list[].mcpPolicyId` | `Long` | 关联对象编号 `mcpPolicyId` [待补充业务语义] |
| `data.list[].riskLevel` | `String` | 业务字段 `riskLevel` [待补充业务语义] |
| `data.list[].version` | `Integer` | 业务字段 `version` [待补充业务语义] |
| `data.list[].publishStatus` | `String` | 业务字段 `publishStatus` [待补充业务语义] |
| `data.list[].allowMutation` | `Boolean` | 业务字段 `allowMutation` [待补充业务语义] |
| `data.list[].publicStatus` | `Boolean` | 是否公开 |
| `data.list[].memberEnabled` | `Boolean` | 是否允许会员使用 |
| `data.list[].status` | `Integer` | 状态 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/chat-role/page?pageNo=1&pageSize=10&name=李四&category=创作&publicStatus=False
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 32746,
        "userId": 9442,
        "modelId": 17640,
        "modelName": "张三",
        "model": "gpt-3.5-turbo-0125",
        "name": "李四",
        "avatar": "https://www.iocoder.cn/1.png",
        "category": "创作",
        "presetCode": "DEMO_CODE",
        "roleType": "example",
        "audience": "example",
        "channelScope": "example",
        "sort": 1,
        "description": "你说的对",
        "systemMessage": "example",
        "knowledgeIds": [
          1001
        ],
        "toolIds": [
          1001
        ],
        "mcpClientNames": [
          "示例名称"
        ]
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：支持管理端角色配置及已发布角色查询；角色配置严禁绑定 `ASSET_WRITE` 级资产变更工具（如 `cps_create_token_exchange`）；`/list` 与 `/preset-list` 已标记 `@Deprecated`，请统一迁移至 `/published-list`。

### 5.2.2 AiModelController（管理后台 - AI 模型）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiModelController.java` ｜ 接口数：**7**

#### 5.2.2.1 创建模型

- **接口名称与用途**：创建模型
- **HTTP 方法与完整路径**：`POST /admin-api/ai/model/create`
- **源码定位**：`AiModelController#createModel`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiModelController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:model:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 编号 |
| `keyId` | Body | `Long` | 是 | @NotNull(API 秘钥编号不能为空) | API 秘钥编号 |
| `name` | Body | `String` | 是 | @NotEmpty(模型名字不能为空) | 模型名字 |
| `description` | Body | `String` | 否 | 无 | 模型简介 |
| `iconUrl` | Body | `String` | 否 | 无 | 模型图标地址 |
| `model` | Body | `String` | 是 | @NotEmpty(模型标识不能为空) | 模型标识 |
| `platform` | Body | `String` | 是 | @NotEmpty(模型平台不能为空), @InEnum(AiPlatformEnum) | 模型平台；枚举 `AiPlatformEnum`: `TongYi`(通义千问) / `YiYan`(文心一言) / `DeepSeek`(DeepSeek) / `ZhiPu`(智谱) / `XingHuo`(星火) / `DouBao`(豆包) / `HunYuan`(混元) / `SiliconFlow`(硅基流动) / `MiniMax`(MiniMax) / `Moonshot`(月之暗面) / ... |
| `type` | Body | `Integer` | 是 | @NotNull(模型类型不能为空), @InEnum(AiModelTypeEnum) | 模型类型；枚举 `AiModelTypeEnum`: `1`(对话) / `2`(图片) / `3`(语音) / `4`(视频) / `5`(向量) / `6`(重排序) / `7`(音乐) / `8`(文字识别) / `9`(语音识别) / `10`(评估) |
| `sort` | Body | `Integer` | 是 | @NotNull(排序不能为空) | 排序 |
| `status` | Body | `Integer` | 是 | @InEnum(CommonStatusEnum), @NotNull(状态不能为空) | 状态；枚举 `CommonStatusEnum` |
| `temperature` | Body | `Double` | 否 | 无 | 温度参数 |
| `maxTokens` | Body | `Integer` | 否 | 无 | 单条回复的最大 Token 数量 |
| `maxContexts` | Body | `Integer` | 否 | 无 | 上下文的最大 Message 数量 |
| `inputModalities` | Body | `List<String>` | 否 | @InEnum(AiModelInputModalityEnum) | 输入模态数组；枚举 `AiModelInputModalityEnum`: `text`(文本) / `image`(图片) / `video`(视频) |
| `reasoningConfig` | Body | `ReasoningConfig` | 否 | @Valid | 思考配置；null 或 levels 为 [] 表示不配置，修改时清空 |
| `reasoningConfig.levels` | Body | `List<@NotNull(message = "思考档位不能为空") ReasoningLevel>` | 是 | @NotNull(思考档位数组不能为空，清空请传 []), @Valid | 档位数组，从低到高；[] 表示清空 |
| `reasoningConfig.defaultLevel` | Body | `String` | 否 | 无 | 默认档位，必须在档位数组中；清空时不传 |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 2630,
  "keyId": 22042,
  "name": "张三",
  "description": "example",
  "iconUrl": "https://s.click.taobao.com/demo123",
  "model": "gpt-3.5-turbo-0125",
  "platform": "OpenAI",
  "type": 1,
  "sort": 1,
  "status": 1,
  "temperature": 1.0,
  "maxTokens": 4096,
  "maxContexts": 8192,
  "inputModalities": [
    "example"
  ],
  "reasoningConfig": {
    "levels": [
      null
    ],
    "defaultLevel": "off"
  }
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.2.2.2 更新模型

- **接口名称与用途**：更新模型
- **HTTP 方法与完整路径**：`PUT /admin-api/ai/model/update`
- **源码定位**：`AiModelController#updateModel`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiModelController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:model:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 编号 |
| `keyId` | Body | `Long` | 是 | @NotNull(API 秘钥编号不能为空) | API 秘钥编号 |
| `name` | Body | `String` | 是 | @NotEmpty(模型名字不能为空) | 模型名字 |
| `description` | Body | `String` | 否 | 无 | 模型简介 |
| `iconUrl` | Body | `String` | 否 | 无 | 模型图标地址 |
| `model` | Body | `String` | 是 | @NotEmpty(模型标识不能为空) | 模型标识 |
| `platform` | Body | `String` | 是 | @NotEmpty(模型平台不能为空), @InEnum(AiPlatformEnum) | 模型平台；枚举 `AiPlatformEnum`: `TongYi`(通义千问) / `YiYan`(文心一言) / `DeepSeek`(DeepSeek) / `ZhiPu`(智谱) / `XingHuo`(星火) / `DouBao`(豆包) / `HunYuan`(混元) / `SiliconFlow`(硅基流动) / `MiniMax`(MiniMax) / `Moonshot`(月之暗面) / ... |
| `type` | Body | `Integer` | 是 | @NotNull(模型类型不能为空), @InEnum(AiModelTypeEnum) | 模型类型；枚举 `AiModelTypeEnum`: `1`(对话) / `2`(图片) / `3`(语音) / `4`(视频) / `5`(向量) / `6`(重排序) / `7`(音乐) / `8`(文字识别) / `9`(语音识别) / `10`(评估) |
| `sort` | Body | `Integer` | 是 | @NotNull(排序不能为空) | 排序 |
| `status` | Body | `Integer` | 是 | @InEnum(CommonStatusEnum), @NotNull(状态不能为空) | 状态；枚举 `CommonStatusEnum` |
| `temperature` | Body | `Double` | 否 | 无 | 温度参数 |
| `maxTokens` | Body | `Integer` | 否 | 无 | 单条回复的最大 Token 数量 |
| `maxContexts` | Body | `Integer` | 否 | 无 | 上下文的最大 Message 数量 |
| `inputModalities` | Body | `List<String>` | 否 | @InEnum(AiModelInputModalityEnum) | 输入模态数组；枚举 `AiModelInputModalityEnum`: `text`(文本) / `image`(图片) / `video`(视频) |
| `reasoningConfig` | Body | `ReasoningConfig` | 否 | @Valid | 思考配置；null 或 levels 为 [] 表示不配置，修改时清空 |
| `reasoningConfig.levels` | Body | `List<@NotNull(message = "思考档位不能为空") ReasoningLevel>` | 是 | @NotNull(思考档位数组不能为空，清空请传 []), @Valid | 档位数组，从低到高；[] 表示清空 |
| `reasoningConfig.defaultLevel` | Body | `String` | 否 | 无 | 默认档位，必须在档位数组中；清空时不传 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 2630,
  "keyId": 22042,
  "name": "张三",
  "description": "example",
  "iconUrl": "https://s.click.taobao.com/demo123",
  "model": "gpt-3.5-turbo-0125",
  "platform": "OpenAI",
  "type": 1,
  "sort": 1,
  "status": 1,
  "temperature": 1.0,
  "maxTokens": 4096,
  "maxContexts": 8192,
  "inputModalities": [
    "example"
  ],
  "reasoningConfig": {
    "levels": [
      null
    ],
    "defaultLevel": "off"
  }
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.2.2.3 删除模型

- **接口名称与用途**：删除模型
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/model/delete`
- **源码定位**：`AiModelController#deleteModel`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiModelController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:model:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/model/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.2.2.4 获得模型

- **接口名称与用途**：获得模型
- **HTTP 方法与完整路径**：`GET /admin-api/ai/model/get`
- **源码定位**：`AiModelController#getModel`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiModelController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:model:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiModelRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiModelRespVO` | 返回对象 |
| `data.id` | `Long` | 编号 |
| `data.keyId` | `Long` | API 秘钥编号 |
| `data.name` | `String` | 模型名字 |
| `data.description` | `String` | 模型简介 |
| `data.iconUrl` | `String` | 模型图标地址 |
| `data.model` | `String` | 模型标识 |
| `data.platform` | `String` | 模型平台 |
| `data.type` | `Integer` | 模型类型 |
| `data.sort` | `Integer` | 排序 |
| `data.status` | `Integer` | 状态 |
| `data.temperature` | `Double` | 温度参数 |
| `data.maxTokens` | `Integer` | 单条回复的最大 Token 数量 |
| `data.maxContexts` | `Integer` | 上下文的最大 Message 数量 |
| `data.inputModalities` | `List<String>` | 输入模态数组 |
| `data.reasoningConfig` | `AiModelSaveReqVO.ReasoningConfig` | 思考配置 |
| `data.reasoningConfig.levels` | `List<@NotNull(message = "思考档位不能为空") ReasoningLevel>` | 档位数组，从低到高；[] 表示清空 |
| `data.reasoningConfig.defaultLevel` | `String` | 默认档位，必须在档位数组中；清空时不传 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/model/get?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 2630,
    "keyId": 22042,
    "name": "张三",
    "description": "通用推荐",
    "iconUrl": "https://www.iocoder.cn/suno.png",
    "model": "gpt-3.5-turbo-0125",
    "platform": "OpenAI",
    "type": 1,
    "sort": 1,
    "status": 2,
    "temperature": 1.0,
    "maxTokens": 4096,
    "maxContexts": 8192,
    "inputModalities": [
      "example"
    ],
    "reasoningConfig": {
      "levels": [
        null
      ],
      "defaultLevel": "off"
    },
    "createTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.2.2.5 获得模型分页

- **接口名称与用途**：获得模型分页
- **HTTP 方法与完整路径**：`GET /admin-api/ai/model/page`
- **源码定位**：`AiModelController#getModelPage`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiModelController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:model:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `name` | Query | `String` | 否 | 无 | 模型名字 |
| `model` | Query | `String` | 否 | 无 | 模型标识 |
| `platform` | Query | `String` | 否 | 无 | 模型平台 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiModelRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiModelRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 编号 |
| `data.list[].keyId` | `Long` | API 秘钥编号 |
| `data.list[].name` | `String` | 模型名字 |
| `data.list[].description` | `String` | 模型简介 |
| `data.list[].iconUrl` | `String` | 模型图标地址 |
| `data.list[].model` | `String` | 模型标识 |
| `data.list[].platform` | `String` | 模型平台 |
| `data.list[].type` | `Integer` | 模型类型 |
| `data.list[].sort` | `Integer` | 排序 |
| `data.list[].status` | `Integer` | 状态 |
| `data.list[].temperature` | `Double` | 温度参数 |
| `data.list[].maxTokens` | `Integer` | 单条回复的最大 Token 数量 |
| `data.list[].maxContexts` | `Integer` | 上下文的最大 Message 数量 |
| `data.list[].inputModalities` | `List<String>` | 输入模态数组 |
| `data.list[].reasoningConfig` | `AiModelSaveReqVO.ReasoningConfig` | 思考配置 |
| `data.list[].reasoningConfig.levels` | `List<@NotNull(message = "思考档位不能为空") ReasoningLevel>` | 档位数组，从低到高；[] 表示清空 |
| `data.list[].reasoningConfig.defaultLevel` | `String` | 默认档位，必须在档位数组中；清空时不传 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/model/page?pageNo=1&pageSize=10&name=张三&model=gpt-3.5-turbo-0125&platform=OpenAI
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 2630,
        "keyId": 22042,
        "name": "张三",
        "description": "通用推荐",
        "iconUrl": "https://www.iocoder.cn/suno.png",
        "model": "gpt-3.5-turbo-0125",
        "platform": "OpenAI",
        "type": 1,
        "sort": 1,
        "status": 2,
        "temperature": 1.0,
        "maxTokens": 4096,
        "maxContexts": 8192,
        "inputModalities": [
          "example"
        ],
        "reasoningConfig": {
          "levels": [
            null
          ],
          "defaultLevel": "off"
        },
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.2.2.6 获得模型列表

- **接口名称与用途**：获得模型列表
- **HTTP 方法与完整路径**：`GET /admin-api/ai/model/simple-list`
- **源码定位**：`AiModelController#getModelSimpleList`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiModelController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `type` | Query | `Integer` | 是 | 无 | 类型 |
| `platform` | Query | `String` | 否 | 无 | 平台 |
- **响应体结构表**：统一响应包装 `CommonResult<List<AiModelRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AiModelRespVO>` | 返回列表 |
| `data[].id` | `Long` | 编号 |
| `data[].keyId` | `Long` | API 秘钥编号 |
| `data[].name` | `String` | 模型名字 |
| `data[].description` | `String` | 模型简介 |
| `data[].iconUrl` | `String` | 模型图标地址 |
| `data[].model` | `String` | 模型标识 |
| `data[].platform` | `String` | 模型平台 |
| `data[].type` | `Integer` | 模型类型 |
| `data[].sort` | `Integer` | 排序 |
| `data[].status` | `Integer` | 状态 |
| `data[].temperature` | `Double` | 温度参数 |
| `data[].maxTokens` | `Integer` | 单条回复的最大 Token 数量 |
| `data[].maxContexts` | `Integer` | 上下文的最大 Message 数量 |
| `data[].inputModalities` | `List<String>` | 输入模态数组 |
| `data[].reasoningConfig` | `AiModelSaveReqVO.ReasoningConfig` | 思考配置 |
| `data[].reasoningConfig.levels` | `List<@NotNull(message = "思考档位不能为空") ReasoningLevel>` | 档位数组，从低到高；[] 表示清空 |
| `data[].reasoningConfig.defaultLevel` | `String` | 默认档位，必须在档位数组中；清空时不传 |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/model/simple-list?type=1&platform=midjourney
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 2630,
      "keyId": 22042,
      "name": "张三",
      "description": "通用推荐",
      "iconUrl": "https://www.iocoder.cn/suno.png",
      "model": "gpt-3.5-turbo-0125",
      "platform": "OpenAI",
      "type": 1,
      "sort": 1,
      "status": 2,
      "temperature": 1.0,
      "maxTokens": 4096,
      "maxContexts": 8192,
      "inputModalities": [
        "example"
      ],
      "reasoningConfig": {
        "levels": [
          null
        ],
        "defaultLevel": "off"
      },
      "createTime": 1764576000000
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.2.2.7 执行 Jev 结构化评估

- **接口名称与用途**：执行 Jev 结构化评估
- **HTTP 方法与完整路径**：`POST /admin-api/ai/model/jev/evaluate`
- **源码定位**：`AiModelController#evaluateJev`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiModelController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:model:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `modelId` | Body | `Long` | 是 | @NotNull | 模型编号 |
| `state` | Body | `Object` | 是 | @NotNull | 业务字段 `state` [待补充业务语义] |
| `questions` | Body | `Map<String, TypeSafeJevClient.JevQuestion>` | 是 | @NotEmpty | 业务字段 `questions` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<AiJevEvaluateRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiJevEvaluateRespVO` | 返回对象 |
| `data.result` | `TypeSafeJevClient.JevResponse` | 业务字段 `result` [待补充业务语义] |
| `data.result.id` | `String` | 主键编号 |
| `data.result.model` | `String` | 业务字段 `model` [待补充业务语义] |
| `data.result.provider` | `String` | 业务字段 `provider` [待补充业务语义] |
| `data.result.answers` | `Map<String, Object>` | 业务字段 `answers` [待补充业务语义] |
| `data.result.confidence` | `Object` | 业务字段 `confidence` [待补充业务语义] |
| `data.result.usage` | `Map<String, Object>` | 业务字段 `usage` [待补充业务语义] |
| `data.result.task_id` | `String` | 关联对象编号 `task_id` [待补充业务语义] |
| `data.result.consumed` | `Object` | 业务字段 `consumed` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "modelId": 1001,
  "state": null,
  "questions": {
    "key": "value"
  }
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "result": {
      "id": "example",
      "model": "example",
      "provider": "example",
      "answers": {
        "key": "value"
      },
      "confidence": null,
      "usage": {
        "key": "value"
      },
      "task_id": "example",
      "consumed": null
    }
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

### 5.2.3 AiApiKeyController（管理后台 - AI API 密钥）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiApiKeyController.java` ｜ 接口数：**6**

#### 5.2.3.1 创建 API 密钥

- **接口名称与用途**：创建 API 密钥
- **HTTP 方法与完整路径**：`POST /admin-api/ai/api-key/create`
- **源码定位**：`AiApiKeyController#createApiKey`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiApiKeyController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:api-key:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 是 | 无 | 编号 |
| `name` | Body | `String` | 是 | @NotEmpty(名称不能为空) | 名称 |
| `apiKey` | Body | `String` | 是 | @NotEmpty(密钥不能为空) | 密钥 |
| `platform` | Body | `String` | 是 | @NotEmpty(平台不能为空) | 平台 |
| `url` | Body | `String` | 否 | 无 | 自定义 API 地址 |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空) | 状态 |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 23538,
  "name": "文心一言",
  "apiKey": "ABC",
  "platform": "OpenAI",
  "url": "https://aip.baidubce.com",
  "status": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.2.3.2 更新 API 密钥

- **接口名称与用途**：更新 API 密钥
- **HTTP 方法与完整路径**：`PUT /admin-api/ai/api-key/update`
- **源码定位**：`AiApiKeyController#updateApiKey`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiApiKeyController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:api-key:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 是 | 无 | 编号 |
| `name` | Body | `String` | 是 | @NotEmpty(名称不能为空) | 名称 |
| `apiKey` | Body | `String` | 是 | @NotEmpty(密钥不能为空) | 密钥 |
| `platform` | Body | `String` | 是 | @NotEmpty(平台不能为空) | 平台 |
| `url` | Body | `String` | 否 | 无 | 自定义 API 地址 |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空) | 状态 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 23538,
  "name": "文心一言",
  "apiKey": "ABC",
  "platform": "OpenAI",
  "url": "https://aip.baidubce.com",
  "status": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.2.3.3 删除 API 密钥

- **接口名称与用途**：删除 API 密钥
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/api-key/delete`
- **源码定位**：`AiApiKeyController#deleteApiKey`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiApiKeyController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:api-key:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/api-key/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.2.3.4 获得 API 密钥

- **接口名称与用途**：获得 API 密钥
- **HTTP 方法与完整路径**：`GET /admin-api/ai/api-key/get`
- **源码定位**：`AiApiKeyController#getApiKey`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiApiKeyController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:api-key:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiApiKeyRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiApiKeyRespVO` | 返回对象 |
| `data.id` | `Long` | 编号 |
| `data.name` | `String` | 名称 |
| `data.apiKey` | `String` | 密钥 |
| `data.platform` | `String` | 平台 |
| `data.url` | `String` | 自定义 API 地址 |
| `data.status` | `Integer` | 状态 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/api-key/get?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 23538,
    "name": "文心一言",
    "apiKey": "ABC",
    "platform": "OpenAI",
    "url": "https://aip.baidubce.com",
    "status": 1
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.2.3.5 获得 API 密钥分页

- **接口名称与用途**：获得 API 密钥分页
- **HTTP 方法与完整路径**：`GET /admin-api/ai/api-key/page`
- **源码定位**：`AiApiKeyController#getApiKeyPage`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiApiKeyController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:api-key:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `name` | Query | `String` | 否 | 无 | 名称 |
| `platform` | Query | `String` | 否 | 无 | 平台 |
| `status` | Query | `Integer` | 否 | 无 | 状态 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiApiKeyRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiApiKeyRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 编号 |
| `data.list[].name` | `String` | 名称 |
| `data.list[].apiKey` | `String` | 密钥 |
| `data.list[].platform` | `String` | 平台 |
| `data.list[].url` | `String` | 自定义 API 地址 |
| `data.list[].status` | `Integer` | 状态 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/api-key/page?pageNo=1&pageSize=10&name=文心一言&platform=OpenAI&status=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 23538,
        "name": "文心一言",
        "apiKey": "ABC",
        "platform": "OpenAI",
        "url": "https://aip.baidubce.com",
        "status": 1
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.2.3.6 获得 API 密钥分页列表

- **接口名称与用途**：获得 API 密钥分页列表
- **HTTP 方法与完整路径**：`GET /admin-api/ai/api-key/simple-list`
- **源码定位**：`AiApiKeyController#getApiKeySimpleList`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiApiKeyController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<AiModelRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AiModelRespVO>` | 返回列表 |
| `data[].id` | `Long` | 编号 |
| `data[].keyId` | `Long` | API 秘钥编号 |
| `data[].name` | `String` | 模型名字 |
| `data[].description` | `String` | 模型简介 |
| `data[].iconUrl` | `String` | 模型图标地址 |
| `data[].model` | `String` | 模型标识 |
| `data[].platform` | `String` | 模型平台 |
| `data[].type` | `Integer` | 模型类型 |
| `data[].sort` | `Integer` | 排序 |
| `data[].status` | `Integer` | 状态 |
| `data[].temperature` | `Double` | 温度参数 |
| `data[].maxTokens` | `Integer` | 单条回复的最大 Token 数量 |
| `data[].maxContexts` | `Integer` | 上下文的最大 Message 数量 |
| `data[].inputModalities` | `List<String>` | 输入模态数组 |
| `data[].reasoningConfig` | `AiModelSaveReqVO.ReasoningConfig` | 思考配置 |
| `data[].reasoningConfig.levels` | `List<@NotNull(message = "思考档位不能为空") ReasoningLevel>` | 档位数组，从低到高；[] 表示清空 |
| `data[].reasoningConfig.defaultLevel` | `String` | 默认档位，必须在档位数组中；清空时不传 |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/api-key/simple-list
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 2630,
      "keyId": 22042,
      "name": "张三",
      "description": "通用推荐",
      "iconUrl": "https://www.iocoder.cn/suno.png",
      "model": "gpt-3.5-turbo-0125",
      "platform": "OpenAI",
      "type": 1,
      "sort": 1,
      "status": 2,
      "temperature": 1.0,
      "maxTokens": 4096,
      "maxContexts": 8192,
      "inputModalities": [
        "example"
      ],
      "reasoningConfig": {
        "levels": [
          null
        ],
        "defaultLevel": "off"
      },
      "createTime": 1764576000000
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

### 5.2.4 AiToolController（管理后台 - AI 工具）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiToolController.java` ｜ 接口数：**6**

#### 5.2.4.1 创建工具

- **接口名称与用途**：创建工具
- **HTTP 方法与完整路径**：`POST /admin-api/ai/tool/create`
- **源码定位**：`AiToolController#createTool`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiToolController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:tool:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 是 | 无 | 工具编号 |
| `name` | Body | `String` | 是 | @NotEmpty(工具名称不能为空) | 工具名称 |
| `description` | Body | `String` | 否 | 无 | 工具描述 |
| `status` | Body | `Integer` | 是 | @InEnum(CommonStatusEnum) | 状态；枚举 `CommonStatusEnum` |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 19661,
  "name": "王五",
  "description": "你猜",
  "status": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.2.4.2 更新工具

- **接口名称与用途**：更新工具
- **HTTP 方法与完整路径**：`PUT /admin-api/ai/tool/update`
- **源码定位**：`AiToolController#updateTool`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiToolController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:tool:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 是 | 无 | 工具编号 |
| `name` | Body | `String` | 是 | @NotEmpty(工具名称不能为空) | 工具名称 |
| `description` | Body | `String` | 否 | 无 | 工具描述 |
| `status` | Body | `Integer` | 是 | @InEnum(CommonStatusEnum) | 状态；枚举 `CommonStatusEnum` |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 19661,
  "name": "王五",
  "description": "你猜",
  "status": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.2.4.3 删除工具

- **接口名称与用途**：删除工具
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/tool/delete`
- **源码定位**：`AiToolController#deleteTool`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiToolController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:tool:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/tool/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.2.4.4 获得工具

- **接口名称与用途**：获得工具
- **HTTP 方法与完整路径**：`GET /admin-api/ai/tool/get`
- **源码定位**：`AiToolController#getTool`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiToolController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:tool:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiToolRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiToolRespVO` | 返回对象 |
| `data.id` | `Long` | 工具编号 |
| `data.name` | `String` | 工具名称 |
| `data.description` | `String` | 工具描述 |
| `data.status` | `Integer` | 状态 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/tool/get?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 19661,
    "name": "王五",
    "description": "你猜",
    "status": 1,
    "createTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.2.4.5 获得工具分页

- **接口名称与用途**：获得工具分页
- **HTTP 方法与完整路径**：`GET /admin-api/ai/tool/page`
- **源码定位**：`AiToolController#getToolPage`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiToolController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:tool:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `name` | Query | `String` | 否 | 无 | 工具名称 |
| `description` | Query | `String` | 否 | 无 | 工具描述 |
| `status` | Query | `Integer` | 否 | @InEnum(CommonStatusEnum) | 状态；枚举 `CommonStatusEnum` |
| `createTime` | Query | `LocalDateTime[]` | 否 | 无 | 创建时间；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiToolRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiToolRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 工具编号 |
| `data.list[].name` | `String` | 工具名称 |
| `data.list[].description` | `String` | 工具描述 |
| `data.list[].status` | `Integer` | 状态 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/tool/page?pageNo=1&pageSize=10&name=王五&description=你猜&status=1&createTime=None
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 19661,
        "name": "王五",
        "description": "你猜",
        "status": 1,
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.2.4.6 获得工具列表

- **接口名称与用途**：获得工具列表
- **HTTP 方法与完整路径**：`GET /admin-api/ai/tool/simple-list`
- **源码定位**：`AiToolController#getToolSimpleList`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/model/AiToolController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<AiToolRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AiToolRespVO>` | 返回列表 |
| `data[].id` | `Long` | 工具编号 |
| `data[].name` | `String` | 工具名称 |
| `data[].description` | `String` | 工具描述 |
| `data[].status` | `Integer` | 状态 |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/tool/simple-list
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 19661,
      "name": "王五",
      "description": "你猜",
      "status": 1,
      "createTime": 1764576000000
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

## 5.3 能力与工具治理（MCP 注册中心 / 数据库 Skill / 工具人工确认 / 文件技能包）

### 5.3.1 AiMcpController（管理后台 - AI MCP）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiMcpController.java` ｜ 接口数：**14**

#### 5.3.1.1 创建 MCP Server 配置

- **接口名称与用途**：创建 MCP Server 配置
- **HTTP 方法与完整路径**：`POST /admin-api/ai/mcp/server/create`
- **源码定位**：`AiMcpController#createServer`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiMcpController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:mcp:manage')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键编号 |
| `code` | Body | `String` | 否 | 无 | 编码 |
| `name` | Body | `String` | 否 | 无 | 名称 |
| `type` | Body | `String` | 否 | 无 | 类型 |
| `location` | Body | `String` | 否 | 无 | 业务字段 `location` [待补充业务语义] |
| `transportProtocol` | Body | `String` | 否 | 无 | 业务字段 `transportProtocol` [待补充业务语义] |
| `endpoint` | Body | `String` | 否 | 无 | 业务字段 `endpoint` [待补充业务语义] |
| `authType` | Body | `String` | 否 | 无 | 业务字段 `authType` [待补充业务语义] |
| `secretRef` | Body | `String` | 否 | 无 | 业务字段 `secretRef` [待补充业务语义] |
| `secretValue` | Body | `String` | 否 | 无 | Directly entered secret. It is encrypted by the entity type handler and never returned. |
| `timeoutMillis` | Body | `Integer` | 否 | 无 | 业务字段 `timeoutMillis` [待补充业务语义] |
| `status` | Body | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1001,
  "code": "DEMO_CODE",
  "name": "示例名称",
  "type": "example",
  "location": "example",
  "transportProtocol": "example",
  "endpoint": "example",
  "authType": "example",
  "secretRef": "example",
  "secretValue": "example",
  "timeoutMillis": 1,
  "status": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：租户级外部 MCP Server 与工具治理中心；类级别要求 `ai:mcp:query` 权限，写操作要求 `ai:mcp:manage` 权限；所有接口均关闭请求/响应体明文日志以防凭证泄露。

#### 5.3.1.2 更新 MCP Server 配置

- **接口名称与用途**：更新 MCP Server 配置
- **HTTP 方法与完整路径**：`PUT /admin-api/ai/mcp/server/update`
- **源码定位**：`AiMcpController#updateServer`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiMcpController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:mcp:manage')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键编号 |
| `code` | Body | `String` | 否 | 无 | 编码 |
| `name` | Body | `String` | 否 | 无 | 名称 |
| `type` | Body | `String` | 否 | 无 | 类型 |
| `location` | Body | `String` | 否 | 无 | 业务字段 `location` [待补充业务语义] |
| `transportProtocol` | Body | `String` | 否 | 无 | 业务字段 `transportProtocol` [待补充业务语义] |
| `endpoint` | Body | `String` | 否 | 无 | 业务字段 `endpoint` [待补充业务语义] |
| `authType` | Body | `String` | 否 | 无 | 业务字段 `authType` [待补充业务语义] |
| `secretRef` | Body | `String` | 否 | 无 | 业务字段 `secretRef` [待补充业务语义] |
| `secretValue` | Body | `String` | 否 | 无 | Directly entered secret. It is encrypted by the entity type handler and never returned. |
| `timeoutMillis` | Body | `Integer` | 否 | 无 | 业务字段 `timeoutMillis` [待补充业务语义] |
| `status` | Body | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1001,
  "code": "DEMO_CODE",
  "name": "示例名称",
  "type": "example",
  "location": "example",
  "transportProtocol": "example",
  "endpoint": "example",
  "authType": "example",
  "secretRef": "example",
  "secretValue": "example",
  "timeoutMillis": 1,
  "status": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：租户级外部 MCP Server 与工具治理中心；类级别要求 `ai:mcp:query` 权限，写操作要求 `ai:mcp:manage` 权限；所有接口均关闭请求/响应体明文日志以防凭证泄露。

#### 5.3.1.3 获取 MCP Server 详情

- **接口名称与用途**：获取 MCP Server 详情
- **HTTP 方法与完整路径**：`GET /admin-api/ai/mcp/server/get`
- **源码定位**：`AiMcpController#getServer`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiMcpController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:mcp:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiMcpServerRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiMcpServerRespVO` | 返回对象 |
| `data.id` | `Long` | 主键编号 |
| `data.code` | `String` | 编码 |
| `data.name` | `String` | 名称 |
| `data.type` | `String` | 类型 |
| `data.location` | `String` | 业务字段 `location` [待补充业务语义] |
| `data.transportProtocol` | `String` | 业务字段 `transportProtocol` [待补充业务语义] |
| `data.endpoint` | `String` | 业务字段 `endpoint` [待补充业务语义] |
| `data.authType` | `String` | 业务字段 `authType` [待补充业务语义] |
| `data.secretRef` | `String` | 业务字段 `secretRef` [待补充业务语义] |
| `data.secretConfigured` | `Boolean` | 业务字段 `secretConfigured` [待补充业务语义] |
| `data.timeoutMillis` | `Integer` | 业务字段 `timeoutMillis` [待补充业务语义] |
| `data.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.healthStatus` | `String` | 业务字段 `healthStatus` [待补充业务语义] |
| `data.lastHealthCheckAt` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.lastError` | `String` | 业务字段 `lastError` [待补充业务语义] |
| `data.createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/mcp/server/get?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1001,
    "code": "DEMO_CODE",
    "name": "示例名称",
    "type": "example",
    "location": "example",
    "transportProtocol": "example",
    "endpoint": "example",
    "authType": "example",
    "secretRef": "example",
    "secretConfigured": true,
    "timeoutMillis": 1,
    "status": 1,
    "healthStatus": "SUCCESS",
    "lastHealthCheckAt": 1764576000000,
    "lastError": "example",
    "createTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：租户级外部 MCP Server 与工具治理中心；类级别要求 `ai:mcp:query` 权限，写操作要求 `ai:mcp:manage` 权限；所有接口均关闭请求/响应体明文日志以防凭证泄露。

#### 5.3.1.4 获取 MCP Server 分页列表

- **接口名称与用途**：获取 MCP Server 分页列表
- **HTTP 方法与完整路径**：`GET /admin-api/ai/mcp/server/page`
- **源码定位**：`AiMcpController#pageServers`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiMcpController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:mcp:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `code` | Query | `String` | 否 | 无 | 编码 |
| `name` | Query | `String` | 否 | 无 | 名称 |
| `transportProtocol` | Query | `String` | 否 | 无 | 业务字段 `transportProtocol` [待补充业务语义] |
| `status` | Query | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `healthStatus` | Query | `String` | 否 | 无 | 业务字段 `healthStatus` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiMcpServerRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiMcpServerRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].code` | `String` | 编码 |
| `data.list[].name` | `String` | 名称 |
| `data.list[].type` | `String` | 类型 |
| `data.list[].location` | `String` | 业务字段 `location` [待补充业务语义] |
| `data.list[].transportProtocol` | `String` | 业务字段 `transportProtocol` [待补充业务语义] |
| `data.list[].endpoint` | `String` | 业务字段 `endpoint` [待补充业务语义] |
| `data.list[].authType` | `String` | 业务字段 `authType` [待补充业务语义] |
| `data.list[].secretRef` | `String` | 业务字段 `secretRef` [待补充业务语义] |
| `data.list[].secretConfigured` | `Boolean` | 业务字段 `secretConfigured` [待补充业务语义] |
| `data.list[].timeoutMillis` | `Integer` | 业务字段 `timeoutMillis` [待补充业务语义] |
| `data.list[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.list[].healthStatus` | `String` | 业务字段 `healthStatus` [待补充业务语义] |
| `data.list[].lastHealthCheckAt` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].lastError` | `String` | 业务字段 `lastError` [待补充业务语义] |
| `data.list[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/mcp/server/page?pageNo=1&pageSize=10&code=DEMO_CODE&name=示例名称&transportProtocol=example&status=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1001,
        "code": "DEMO_CODE",
        "name": "示例名称",
        "type": "example",
        "location": "example",
        "transportProtocol": "example",
        "endpoint": "example",
        "authType": "example",
        "secretRef": "example",
        "secretConfigured": true,
        "timeoutMillis": 1,
        "status": 1,
        "healthStatus": "SUCCESS",
        "lastHealthCheckAt": 1764576000000,
        "lastError": "example",
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：租户级外部 MCP Server 与工具治理中心；类级别要求 `ai:mcp:query` 权限，写操作要求 `ai:mcp:manage` 权限；所有接口均关闭请求/响应体明文日志以防凭证泄露。

#### 5.3.1.5 测试 MCP Server 连通性

- **接口名称与用途**：测试 MCP Server 连通性
- **HTTP 方法与完整路径**：`POST /admin-api/ai/mcp/server/test`
- **源码定位**：`AiMcpController#testServer`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiMcpController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:mcp:manage')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
POST /admin-api/ai/mcp/server/test?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：租户级外部 MCP Server 与工具治理中心；类级别要求 `ai:mcp:query` 权限，写操作要求 `ai:mcp:manage` 权限；所有接口均关闭请求/响应体明文日志以防凭证泄露。

#### 5.3.1.6 从 MCP Server 同步工具元数据

- **接口名称与用途**：从 MCP Server 同步工具元数据
- **HTTP 方法与完整路径**：`POST /admin-api/ai/mcp/server/sync-tools`
- **源码定位**：`AiMcpController#syncTools`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiMcpController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:mcp:manage')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Integer>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Integer` | 返回的计数值/状态码 |
- **请求 / 响应 JSON 示例**：

```http
POST /admin-api/ai/mcp/server/sync-tools?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1
}
```
- **关键业务规则 / 幂等 / 安全备注**：租户级外部 MCP Server 与工具治理中心；类级别要求 `ai:mcp:query` 权限，写操作要求 `ai:mcp:manage` 权限；所有接口均关闭请求/响应体明文日志以防凭证泄露。

#### 5.3.1.7 启用或禁用 MCP Server

- **接口名称与用途**：启用或禁用 MCP Server
- **HTTP 方法与完整路径**：`POST /admin-api/ai/mcp/server/status`
- **源码定位**：`AiMcpController#status`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiMcpController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:mcp:manage')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
| `status` | Query | `Integer` | 是 | 无 | 状态码 [具体枚举见业务模块说明] |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
POST /admin-api/ai/mcp/server/status?id=1001&status=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：租户级外部 MCP Server 与工具治理中心；类级别要求 `ai:mcp:query` 权限，写操作要求 `ai:mcp:manage` 权限；所有接口均关闭请求/响应体明文日志以防凭证泄露。

#### 5.3.1.8 保存 MCP 工具配置与治理策略

- **接口名称与用途**：保存 MCP 工具配置与治理策略
- **HTTP 方法与完整路径**：`POST /admin-api/ai/mcp/tool/save`
- **源码定位**：`AiMcpController#saveTool`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiMcpController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:mcp:manage')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键编号 |
| `serverId` | Body | `Long` | 否 | 无 | 关联对象编号 `serverId` [待补充业务语义] |
| `name` | Body | `String` | 否 | 无 | 名称 |
| `title` | Body | `String` | 否 | 无 | 标题 |
| `description` | Body | `String` | 否 | 无 | 业务字段 `description` [待补充业务语义] |
| `inputSchema` | Body | `String` | 否 | 无 | 业务字段 `inputSchema` [待补充业务语义] |
| `outputSchema` | Body | `String` | 否 | 无 | 业务字段 `outputSchema` [待补充业务语义] |
| `sourceVersion` | Body | `String` | 否 | 无 | 业务字段 `sourceVersion` [待补充业务语义] |
| `syncStatus` | Body | `String` | 否 | 无 | 业务字段 `syncStatus` [待补充业务语义] |
| `riskLevel` | Body | `String` | 否 | 无 | 业务字段 `riskLevel` [待补充业务语义] |
| `status` | Body | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1001,
  "serverId": 1001,
  "name": "示例名称",
  "title": "示例名称",
  "description": "example",
  "inputSchema": "example",
  "outputSchema": "example",
  "sourceVersion": "example",
  "syncStatus": "SUCCESS",
  "riskLevel": "example",
  "status": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：租户级外部 MCP Server 与工具治理中心；类级别要求 `ai:mcp:query` 权限，写操作要求 `ai:mcp:manage` 权限；所有接口均关闭请求/响应体明文日志以防凭证泄露。

#### 5.3.1.9 获取 MCP 工具分页列表

- **接口名称与用途**：获取 MCP 工具分页列表
- **HTTP 方法与完整路径**：`GET /admin-api/ai/mcp/tool/page`
- **源码定位**：`AiMcpController#pageTools`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiMcpController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:mcp:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `serverId` | Query | `Long` | 否 | 无 | 关联对象编号 `serverId` [待补充业务语义] |
| `name` | Query | `String` | 否 | 无 | 名称 |
| `riskLevel` | Query | `String` | 否 | 无 | 业务字段 `riskLevel` [待补充业务语义] |
| `status` | Query | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiMcpToolRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiMcpToolRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].serverId` | `Long` | 关联对象编号 `serverId` [待补充业务语义] |
| `data.list[].name` | `String` | 名称 |
| `data.list[].title` | `String` | 标题 |
| `data.list[].description` | `String` | 业务字段 `description` [待补充业务语义] |
| `data.list[].inputSchema` | `String` | 业务字段 `inputSchema` [待补充业务语义] |
| `data.list[].outputSchema` | `String` | 业务字段 `outputSchema` [待补充业务语义] |
| `data.list[].sourceVersion` | `String` | 业务字段 `sourceVersion` [待补充业务语义] |
| `data.list[].syncStatus` | `String` | 业务字段 `syncStatus` [待补充业务语义] |
| `data.list[].riskLevel` | `String` | 业务字段 `riskLevel` [待补充业务语义] |
| `data.list[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.list[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/mcp/tool/page?pageNo=1&pageSize=10&serverId=1001&name=示例名称&riskLevel=example&status=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1001,
        "serverId": 1001,
        "name": "示例名称",
        "title": "示例名称",
        "description": "example",
        "inputSchema": "example",
        "outputSchema": "example",
        "sourceVersion": "example",
        "syncStatus": "SUCCESS",
        "riskLevel": "example",
        "status": 1,
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：租户级外部 MCP Server 与工具治理中心；类级别要求 `ai:mcp:query` 权限，写操作要求 `ai:mcp:manage` 权限；所有接口均关闭请求/响应体明文日志以防凭证泄露。

#### 5.3.1.10 获取 MCP 治理策略详情

- **接口名称与用途**：获取 MCP 治理策略详情
- **HTTP 方法与完整路径**：`GET /admin-api/ai/mcp/policy/get`
- **源码定位**：`AiMcpController#getPolicy`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiMcpController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:mcp:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiMcpPolicyRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiMcpPolicyRespVO` | 返回对象 |
| `data.id` | `Long` | 主键编号 |
| `data.code` | `String` | 编码 |
| `data.name` | `String` | 名称 |
| `data.roleId` | `Long` | 聊天角色编号 |
| `data.skillId` | `Long` | 技能编号 |
| `data.mcpServerIds` | `String` | 关联对象编号列表 `mcpServerIds` [待补充业务语义] |
| `data.mcpToolIds` | `String` | 关联对象编号列表 `mcpToolIds` [待补充业务语义] |
| `data.riskLevel` | `String` | 业务字段 `riskLevel` [待补充业务语义] |
| `data.requireConfirmation` | `Integer` | 业务字段 `requireConfirmation` [待补充业务语义] |
| `data.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/mcp/policy/get?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1001,
    "code": "DEMO_CODE",
    "name": "示例名称",
    "roleId": 1001,
    "skillId": 1001,
    "mcpServerIds": "example",
    "mcpToolIds": "example",
    "riskLevel": "example",
    "requireConfirmation": 1,
    "status": 1,
    "createTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：租户级外部 MCP Server 与工具治理中心；类级别要求 `ai:mcp:query` 权限，写操作要求 `ai:mcp:manage` 权限；所有接口均关闭请求/响应体明文日志以防凭证泄露。

#### 5.3.1.11 获取 MCP 治理策略分页列表

- **接口名称与用途**：获取 MCP 治理策略分页列表
- **HTTP 方法与完整路径**：`GET /admin-api/ai/mcp/policy/page`
- **源码定位**：`AiMcpController#pagePolicies`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiMcpController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:mcp:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `code` | Query | `String` | 否 | 无 | 编码 |
| `name` | Query | `String` | 否 | 无 | 名称 |
| `status` | Query | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiMcpPolicyRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiMcpPolicyRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].code` | `String` | 编码 |
| `data.list[].name` | `String` | 名称 |
| `data.list[].roleId` | `Long` | 聊天角色编号 |
| `data.list[].skillId` | `Long` | 技能编号 |
| `data.list[].mcpServerIds` | `String` | 关联对象编号列表 `mcpServerIds` [待补充业务语义] |
| `data.list[].mcpToolIds` | `String` | 关联对象编号列表 `mcpToolIds` [待补充业务语义] |
| `data.list[].riskLevel` | `String` | 业务字段 `riskLevel` [待补充业务语义] |
| `data.list[].requireConfirmation` | `Integer` | 业务字段 `requireConfirmation` [待补充业务语义] |
| `data.list[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.list[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/mcp/policy/page?pageNo=1&pageSize=10&code=DEMO_CODE&name=示例名称&status=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1001,
        "code": "DEMO_CODE",
        "name": "示例名称",
        "roleId": 1001,
        "skillId": 1001,
        "mcpServerIds": "example",
        "mcpToolIds": "example",
        "riskLevel": "example",
        "requireConfirmation": 1,
        "status": 1,
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：租户级外部 MCP Server 与工具治理中心；类级别要求 `ai:mcp:query` 权限，写操作要求 `ai:mcp:manage` 权限；所有接口均关闭请求/响应体明文日志以防凭证泄露。

#### 5.3.1.12 保存 MCP 治理策略

- **接口名称与用途**：保存 MCP 治理策略
- **HTTP 方法与完整路径**：`POST /admin-api/ai/mcp/policy/save`
- **源码定位**：`AiMcpController#savePolicy`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiMcpController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:mcp:manage')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键编号 |
| `code` | Body | `String` | 否 | 无 | 编码 |
| `name` | Body | `String` | 否 | 无 | 名称 |
| `roleId` | Body | `Long` | 否 | 无 | 聊天角色编号 |
| `skillId` | Body | `Long` | 否 | 无 | 技能编号 |
| `mcpServerIds` | Body | `String` | 否 | 无 | 关联对象编号列表 `mcpServerIds` [待补充业务语义] |
| `mcpToolIds` | Body | `String` | 否 | 无 | 关联对象编号列表 `mcpToolIds` [待补充业务语义] |
| `riskLevel` | Body | `String` | 否 | 无 | 业务字段 `riskLevel` [待补充业务语义] |
| `requireConfirmation` | Body | `Integer` | 否 | 无 | 业务字段 `requireConfirmation` [待补充业务语义] |
| `status` | Body | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1001,
  "code": "DEMO_CODE",
  "name": "示例名称",
  "roleId": 1001,
  "skillId": 1001,
  "mcpServerIds": "example",
  "mcpToolIds": "example",
  "riskLevel": "example",
  "requireConfirmation": 1,
  "status": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：租户级外部 MCP Server 与工具治理中心；类级别要求 `ai:mcp:query` 权限，写操作要求 `ai:mcp:manage` 权限；所有接口均关闭请求/响应体明文日志以防凭证泄露。

#### 5.3.1.13 MCP 调用审计

- **接口名称与用途**：MCP 调用审计
- **HTTP 方法与完整路径**：`GET /admin-api/ai/mcp/log/page`
- **源码定位**：`AiMcpController#logs`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiMcpController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:mcp:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `roleCode` | Query | `String` | 否 | 无 | 业务字段 `roleCode` [待补充业务语义] |
| `skillCode` | Query | `String` | 否 | 无 | 业务字段 `skillCode` [待补充业务语义] |
| `toolName` | Query | `String` | 否 | 无 | 业务字段 `toolName` [待补充业务语义] |
| `result` | Query | `String` | 否 | 无 | 业务字段 `result` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiMcpLogRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiMcpLogRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].mcpClientName` | `String` | 业务字段 `mcpClientName` [待补充业务语义] |
| `data.list[].roleCode` | `String` | 业务字段 `roleCode` [待补充业务语义] |
| `data.list[].roleVersion` | `String` | 角色配置版本号 |
| `data.list[].skillCode` | `String` | 业务字段 `skillCode` [待补充业务语义] |
| `data.list[].skillVersion` | `String` | 业务字段 `skillVersion` [待补充业务语义] |
| `data.list[].policyResult` | `String` | 业务字段 `policyResult` [待补充业务语义] |
| `data.list[].rejectReason` | `String` | 业务字段 `rejectReason` [待补充业务语义] |
| `data.list[].toolName` | `String` | 业务字段 `toolName` [待补充业务语义] |
| `data.list[].result` | `String` | 业务字段 `result` [待补充业务语义] |
| `data.list[].durationMs` | `Integer` | 业务字段 `durationMs` [待补充业务语义] |
| `data.list[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/mcp/log/page?pageNo=1&pageSize=10&roleCode=DEMO_CODE&skillCode=DEMO_CODE&toolName=示例名称&result=example
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1001,
        "mcpClientName": "示例名称",
        "roleCode": "DEMO_CODE",
        "roleVersion": "example",
        "skillCode": "DEMO_CODE",
        "skillVersion": "example",
        "policyResult": "example",
        "rejectReason": "example",
        "toolName": "示例名称",
        "result": "example",
        "durationMs": 1500,
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：租户级外部 MCP Server 与工具治理中心；类级别要求 `ai:mcp:query` 权限，写操作要求 `ai:mcp:manage` 权限；所有接口均关闭请求/响应体明文日志以防凭证泄露。

#### 5.3.1.14 获取 MCP 调用审计统计

- **接口名称与用途**：获取 MCP 调用审计统计
- **HTTP 方法与完整路径**：`GET /admin-api/ai/mcp/log/stats`
- **源码定位**：`AiMcpController#stats`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiMcpController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:mcp:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `roleCode` | Query | `String` | 否 | 无 | 业务字段 `roleCode` [待补充业务语义] |
| `skillCode` | Query | `String` | 否 | 无 | 业务字段 `skillCode` [待补充业务语义] |
| `toolName` | Query | `String` | 否 | 无 | 业务字段 `toolName` [待补充业务语义] |
| `result` | Query | `String` | 否 | 无 | 业务字段 `result` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<Map<String,Object>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Map<String,Object>` | 业务数据（`Map<String,Object>`） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/mcp/log/stats?pageNo=1&pageSize=10&roleCode=DEMO_CODE&skillCode=DEMO_CODE&toolName=示例名称&result=example
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "key": "value"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：租户级外部 MCP Server 与工具治理中心；类级别要求 `ai:mcp:query` 权限，写操作要求 `ai:mcp:manage` 权限；所有接口均关闭请求/响应体明文日志以防凭证泄露。

### 5.3.2 AiSkillController（管理后台 - AI Skills）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiSkillController.java` ｜ 接口数：**17**

#### 5.3.2.1 基于内置 skill-creator 创建 Skill

- **接口名称与用途**：基于内置 skill-creator 创建 Skill
- **HTTP 方法与完整路径**：`POST /admin-api/ai/skill/create`
- **源码定位**：`AiSkillController#create`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiSkillController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill:manage')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键编号 |
| `code` | Body | `String` | 否 | 无 | 编码 |
| `name` | Body | `String` | 否 | 无 | 名称 |
| `category` | Body | `String` | 否 | 无 | 业务字段 `category` [待补充业务语义] |
| `description` | Body | `String` | 否 | 无 | 业务字段 `description` [待补充业务语义] |
| `channelScope` | Body | `String` | 否 | 无 | 业务字段 `channelScope` [待补充业务语义] |
| `riskLevel` | Body | `String` | 否 | 无 | 业务字段 `riskLevel` [待补充业务语义] |
| `status` | Body | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `goal` | Body | `String` | 否 | 无 | 业务目标说明（用于基于内置 skill-creator 派生初始版本） |
| `systemPrompt` | Body | `String` | 否 | 无 | 初始版本系统提示词 |
| `inputSchema` | Body | `String` | 否 | 无 | 初始版本输入契约 JSON Schema |
| `outputTemplate` | Body | `String` | 否 | 无 | 初始版本输出模板 |
| `confirmationPolicy` | Body | `String` | 否 | 无 | 初始版本确认策略（NONE/REQUIRED） |
| `changeLog` | Body | `String` | 否 | 无 | 初始版本变更说明 |
| `bindings` | Body | `List<AiSkillBindingSaveReqVO>` | 否 | 无 | 初始版本能力绑定 |
| `bindings[].id` | Body | `Long` | 否 | 无 | 主键编号 |
| `bindings[].skillVersionId` | Body | `Long` | 否 | 无 | 关联对象编号 `skillVersionId` [待补充业务语义] |
| `bindings[].bindingType` | Body | `String` | 否 | 无 | 业务字段 `bindingType` [待补充业务语义] |
| `bindings[].localToolName` | Body | `String` | 否 | 无 | 业务字段 `localToolName` [待补充业务语义] |
| `bindings[].mcpServerId` | Body | `Long` | 否 | 无 | 关联对象编号 `mcpServerId` [待补充业务语义] |
| `bindings[].mcpToolName` | Body | `String` | 否 | 无 | 业务字段 `mcpToolName` [待补充业务语义] |
| `bindings[].knowledgeBaseId` | Body | `Long` | 否 | 无 | 关联对象编号 `knowledgeBaseId` [待补充业务语义] |
| `bindings[].enabled` | Body | `Integer` | 否 | 无 | 业务字段 `enabled` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1001,
  "code": "DEMO_CODE",
  "name": "示例名称",
  "category": "example",
  "description": "example",
  "channelScope": "example",
  "riskLevel": "example",
  "status": 1,
  "goal": "example",
  "systemPrompt": "帮我找一款 200 元以内高返利无线耳机",
  "inputSchema": "example",
  "outputTemplate": "example",
  "confirmationPolicy": "example",
  "changeLog": "example",
  "bindings": [
    {
      "id": 1001,
      "skillVersionId": 1001,
      "bindingType": "example",
      "localToolName": "示例名称",
      "mcpServerId": 1001,
      "mcpToolName": "示例名称",
      "knowledgeBaseId": 1001,
      "enabled": 1
    }
  ]
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：数据库版 AI Skill 与版本发布治理（含沙箱试运行与乐观锁 `expectedRevision` 绑定保存）；类级别要求 `ai:skill:query` 权限，写操作要求 `ai:skill:manage` 权限。

#### 5.3.2.2 更新 AI Skill 基础信息

- **接口名称与用途**：更新 AI Skill 基础信息
- **HTTP 方法与完整路径**：`PUT /admin-api/ai/skill/update`
- **源码定位**：`AiSkillController#update`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiSkillController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill:manage')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键编号 |
| `code` | Body | `String` | 否 | 无 | 编码 |
| `name` | Body | `String` | 否 | 无 | 名称 |
| `category` | Body | `String` | 否 | 无 | 业务字段 `category` [待补充业务语义] |
| `description` | Body | `String` | 否 | 无 | 业务字段 `description` [待补充业务语义] |
| `channelScope` | Body | `String` | 否 | 无 | 业务字段 `channelScope` [待补充业务语义] |
| `riskLevel` | Body | `String` | 否 | 无 | 业务字段 `riskLevel` [待补充业务语义] |
| `status` | Body | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `goal` | Body | `String` | 否 | 无 | 业务目标说明（用于基于内置 skill-creator 派生初始版本） |
| `systemPrompt` | Body | `String` | 否 | 无 | 初始版本系统提示词 |
| `inputSchema` | Body | `String` | 否 | 无 | 初始版本输入契约 JSON Schema |
| `outputTemplate` | Body | `String` | 否 | 无 | 初始版本输出模板 |
| `confirmationPolicy` | Body | `String` | 否 | 无 | 初始版本确认策略（NONE/REQUIRED） |
| `changeLog` | Body | `String` | 否 | 无 | 初始版本变更说明 |
| `bindings` | Body | `List<AiSkillBindingSaveReqVO>` | 否 | 无 | 初始版本能力绑定 |
| `bindings[].id` | Body | `Long` | 否 | 无 | 主键编号 |
| `bindings[].skillVersionId` | Body | `Long` | 否 | 无 | 关联对象编号 `skillVersionId` [待补充业务语义] |
| `bindings[].bindingType` | Body | `String` | 否 | 无 | 业务字段 `bindingType` [待补充业务语义] |
| `bindings[].localToolName` | Body | `String` | 否 | 无 | 业务字段 `localToolName` [待补充业务语义] |
| `bindings[].mcpServerId` | Body | `Long` | 否 | 无 | 关联对象编号 `mcpServerId` [待补充业务语义] |
| `bindings[].mcpToolName` | Body | `String` | 否 | 无 | 业务字段 `mcpToolName` [待补充业务语义] |
| `bindings[].knowledgeBaseId` | Body | `Long` | 否 | 无 | 关联对象编号 `knowledgeBaseId` [待补充业务语义] |
| `bindings[].enabled` | Body | `Integer` | 否 | 无 | 业务字段 `enabled` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1001,
  "code": "DEMO_CODE",
  "name": "示例名称",
  "category": "example",
  "description": "example",
  "channelScope": "example",
  "riskLevel": "example",
  "status": 1,
  "goal": "example",
  "systemPrompt": "帮我找一款 200 元以内高返利无线耳机",
  "inputSchema": "example",
  "outputTemplate": "example",
  "confirmationPolicy": "example",
  "changeLog": "example",
  "bindings": [
    {
      "id": 1001,
      "skillVersionId": 1001,
      "bindingType": "example",
      "localToolName": "示例名称",
      "mcpServerId": 1001,
      "mcpToolName": "示例名称",
      "knowledgeBaseId": 1001,
      "enabled": 1
    }
  ]
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：数据库版 AI Skill 与版本发布治理（含沙箱试运行与乐观锁 `expectedRevision` 绑定保存）；类级别要求 `ai:skill:query` 权限，写操作要求 `ai:skill:manage` 权限。

#### 5.3.2.3 删除 AI Skill

- **接口名称与用途**：删除 AI Skill
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/skill/delete`
- **源码定位**：`AiSkillController#delete`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiSkillController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill:manage')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/skill/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：数据库版 AI Skill 与版本发布治理（含沙箱试运行与乐观锁 `expectedRevision` 绑定保存）；类级别要求 `ai:skill:query` 权限，写操作要求 `ai:skill:manage` 权限。

#### 5.3.2.4 获取 AI Skill 详情

- **接口名称与用途**：获取 AI Skill 详情
- **HTTP 方法与完整路径**：`GET /admin-api/ai/skill/get`
- **源码定位**：`AiSkillController#get`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiSkillController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiSkillRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiSkillRespVO` | 返回对象 |
| `data.id` | `Long` | 主键编号 |
| `data.code` | `String` | 编码 |
| `data.name` | `String` | 名称 |
| `data.category` | `String` | 业务字段 `category` [待补充业务语义] |
| `data.description` | `String` | 业务字段 `description` [待补充业务语义] |
| `data.channelScope` | `String` | 业务字段 `channelScope` [待补充业务语义] |
| `data.riskLevel` | `String` | 业务字段 `riskLevel` [待补充业务语义] |
| `data.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.currentVersion` | `Integer` | 业务字段 `currentVersion` [待补充业务语义] |
| `data.builtIn` | `Boolean` | 业务字段 `builtIn` [待补充业务语义] |
| `data.creatorSkillCode` | `String` | 业务字段 `creatorSkillCode` [待补充业务语义] |
| `data.createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/skill/get?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1001,
    "code": "DEMO_CODE",
    "name": "示例名称",
    "category": "example",
    "description": "example",
    "channelScope": "example",
    "riskLevel": "example",
    "status": 1,
    "currentVersion": 1,
    "builtIn": true,
    "creatorSkillCode": "DEMO_CODE",
    "createTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：数据库版 AI Skill 与版本发布治理（含沙箱试运行与乐观锁 `expectedRevision` 绑定保存）；类级别要求 `ai:skill:query` 权限，写操作要求 `ai:skill:manage` 权限。

#### 5.3.2.5 获取 AI Skill 分页列表

- **接口名称与用途**：获取 AI Skill 分页列表
- **HTTP 方法与完整路径**：`GET /admin-api/ai/skill/page`
- **源码定位**：`AiSkillController#page`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiSkillController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `code` | Query | `String` | 否 | 无 | 编码 |
| `name` | Query | `String` | 否 | 无 | 名称 |
| `category` | Query | `String` | 否 | 无 | 业务字段 `category` [待补充业务语义] |
| `riskLevel` | Query | `String` | 否 | 无 | 业务字段 `riskLevel` [待补充业务语义] |
| `status` | Query | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiSkillRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiSkillRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].code` | `String` | 编码 |
| `data.list[].name` | `String` | 名称 |
| `data.list[].category` | `String` | 业务字段 `category` [待补充业务语义] |
| `data.list[].description` | `String` | 业务字段 `description` [待补充业务语义] |
| `data.list[].channelScope` | `String` | 业务字段 `channelScope` [待补充业务语义] |
| `data.list[].riskLevel` | `String` | 业务字段 `riskLevel` [待补充业务语义] |
| `data.list[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.list[].currentVersion` | `Integer` | 业务字段 `currentVersion` [待补充业务语义] |
| `data.list[].builtIn` | `Boolean` | 业务字段 `builtIn` [待补充业务语义] |
| `data.list[].creatorSkillCode` | `String` | 业务字段 `creatorSkillCode` [待补充业务语义] |
| `data.list[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/skill/page?pageNo=1&pageSize=10&code=DEMO_CODE&name=示例名称&category=example&riskLevel=example
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1001,
        "code": "DEMO_CODE",
        "name": "示例名称",
        "category": "example",
        "description": "example",
        "channelScope": "example",
        "riskLevel": "example",
        "status": 1,
        "currentVersion": 1,
        "builtIn": true,
        "creatorSkillCode": "DEMO_CODE",
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：数据库版 AI Skill 与版本发布治理（含沙箱试运行与乐观锁 `expectedRevision` 绑定保存）；类级别要求 `ai:skill:query` 权限，写操作要求 `ai:skill:manage` 权限。

#### 5.3.2.6 获取内置 skill-creator 元信息与可绑定能力选项

- **接口名称与用途**：获取内置 skill-creator 元信息与可绑定能力选项
- **HTTP 方法与完整路径**：`GET /admin-api/ai/skill/creator/options`
- **源码定位**：`AiSkillController#creatorOptions`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiSkillController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill:query')")`
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<AiSkillCreatorOptionsRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiSkillCreatorOptionsRespVO` | 返回对象 |
| `data.creatorSkill` | `AiSkillRespVO` | 业务字段 `creatorSkill` [待补充业务语义] |
| `data.creatorSkill.id` | `Long` | 主键编号 |
| `data.creatorSkill.code` | `String` | 编码 |
| `data.creatorSkill.name` | `String` | 名称 |
| `data.creatorSkill.category` | `String` | 业务字段 `category` [待补充业务语义] |
| `data.creatorSkill.description` | `String` | 业务字段 `description` [待补充业务语义] |
| `data.creatorSkill.channelScope` | `String` | 业务字段 `channelScope` [待补充业务语义] |
| `data.creatorSkill.riskLevel` | `String` | 业务字段 `riskLevel` [待补充业务语义] |
| `data.creatorSkill.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.creatorSkill.currentVersion` | `Integer` | 业务字段 `currentVersion` [待补充业务语义] |
| `data.creatorSkill.builtIn` | `Boolean` | 业务字段 `builtIn` [待补充业务语义] |
| `data.creatorSkill.creatorSkillCode` | `String` | 业务字段 `creatorSkillCode` [待补充业务语义] |
| `data.creatorSkill.createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
| `data.creatorVersion` | `Integer` | 业务字段 `creatorVersion` [待补充业务语义] |
| `data.localTools` | `List<LocalToolOption>` | 业务字段 `localTools` [待补充业务语义] |
| `data.localTools[].name` | `String` | 名称 |
| `data.localTools[].description` | `String` | 业务字段 `description` [待补充业务语义] |
| `data.localTools[].riskLevel` | `String` | 业务字段 `riskLevel` [待补充业务语义] |
| `data.mcpServers` | `List<McpServerOption>` | 业务字段 `mcpServers` [待补充业务语义] |
| `data.mcpServers[].id` | `Long` | 主键编号 |
| `data.mcpServers[].code` | `String` | 编码 |
| `data.mcpServers[].name` | `String` | 名称 |
| `data.mcpServers[].healthStatus` | `String` | 业务字段 `healthStatus` [待补充业务语义] |
| `data.mcpTools` | `List<McpToolOption>` | 业务字段 `mcpTools` [待补充业务语义] |
| `data.mcpTools[].id` | `Long` | 主键编号 |
| `data.mcpTools[].serverId` | `Long` | 关联对象编号 `serverId` [待补充业务语义] |
| `data.mcpTools[].serverName` | `String` | 业务字段 `serverName` [待补充业务语义] |
| `data.mcpTools[].name` | `String` | 名称 |
| `data.mcpTools[].title` | `String` | 标题 |
| `data.mcpTools[].description` | `String` | 业务字段 `description` [待补充业务语义] |
| `data.mcpTools[].riskLevel` | `String` | 业务字段 `riskLevel` [待补充业务语义] |
| `data.knowledgeBases` | `List<KnowledgeOption>` | 业务字段 `knowledgeBases` [待补充业务语义] |
| `data.knowledgeBases[].id` | `Long` | 主键编号 |
| `data.knowledgeBases[].name` | `String` | 名称 |
| `data.knowledgeBases[].description` | `String` | 业务字段 `description` [待补充业务语义] |
| `data.complianceRules` | `List<String>` | 业务字段 `complianceRules` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/skill/creator/options
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "creatorSkill": {
      "id": 1001,
      "code": "DEMO_CODE",
      "name": "示例名称",
      "category": "example",
      "description": "example",
      "channelScope": "example",
      "riskLevel": "example",
      "status": 1,
      "currentVersion": 1,
      "builtIn": true,
      "creatorSkillCode": "DEMO_CODE",
      "createTime": 1764576000000
    },
    "creatorVersion": 1,
    "localTools": [
      {
        "name": "示例名称",
        "description": "example",
        "riskLevel": "example"
      }
    ],
    "mcpServers": [
      {
        "id": 1001,
        "code": "DEMO_CODE",
        "name": "示例名称",
        "healthStatus": "SUCCESS"
      }
    ],
    "mcpTools": [
      {
        "id": 1001,
        "serverId": 1001,
        "serverName": "示例名称",
        "name": "示例名称",
        "title": "示例名称",
        "description": "example",
        "riskLevel": "example"
      }
    ],
    "knowledgeBases": [
      {
        "id": 1001,
        "name": "示例名称",
        "description": "example"
      }
    ],
    "complianceRules": [
      "example"
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：数据库版 AI Skill 与版本发布治理（含沙箱试运行与乐观锁 `expectedRevision` 绑定保存）；类级别要求 `ai:skill:query` 权限，写操作要求 `ai:skill:manage` 权限。

#### 5.3.2.7 基于内置 skill-creator 生成符合管理规范的 Skill 蓝图

- **接口名称与用途**：基于内置 skill-creator 生成符合管理规范的 Skill 蓝图
- **HTTP 方法与完整路径**：`POST /admin-api/ai/skill/creator/blueprint`
- **源码定位**：`AiSkillController#generateBlueprint`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiSkillController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill:manage')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `code` | Body | `String` | 否 | 无 | 编码 |
| `name` | Body | `String` | 否 | 无 | 名称 |
| `category` | Body | `String` | 否 | 无 | 业务字段 `category` [待补充业务语义] |
| `channelScope` | Body | `String` | 否 | 无 | 业务字段 `channelScope` [待补充业务语义] |
| `riskLevel` | Body | `String` | 否 | 无 | 业务字段 `riskLevel` [待补充业务语义] |
| `goal` | Body | `String` | 否 | 无 | 业务字段 `goal` [待补充业务语义] |
| `useAi` | Body | `Boolean` | 否 | 无 | 业务字段 `useAi` [待补充业务语义] |
| `modelId` | Body | `Long` | 否 | 无 | 模型编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiSkillBlueprintRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiSkillBlueprintRespVO` | 返回对象 |
| `data.creatorSkillCode` | `String` | 业务字段 `creatorSkillCode` [待补充业务语义] |
| `data.creatorSkillVersion` | `Integer` | 业务字段 `creatorSkillVersion` [待补充业务语义] |
| `data.generationMode` | `String` | 业务字段 `generationMode` [待补充业务语义] |
| `data.code` | `String` | 编码 |
| `data.name` | `String` | 名称 |
| `data.category` | `String` | 业务字段 `category` [待补充业务语义] |
| `data.channelScope` | `String` | 业务字段 `channelScope` [待补充业务语义] |
| `data.description` | `String` | 业务字段 `description` [待补充业务语义] |
| `data.riskLevel` | `String` | 业务字段 `riskLevel` [待补充业务语义] |
| `data.systemPrompt` | `String` | 业务字段 `systemPrompt` [待补充业务语义] |
| `data.inputSchema` | `String` | 业务字段 `inputSchema` [待补充业务语义] |
| `data.outputTemplate` | `String` | 业务字段 `outputTemplate` [待补充业务语义] |
| `data.confirmationPolicy` | `String` | 业务字段 `confirmationPolicy` [待补充业务语义] |
| `data.changeLog` | `String` | 业务字段 `changeLog` [待补充业务语义] |
| `data.bindings` | `List<AiSkillBindingSaveReqVO>` | 业务字段 `bindings` [待补充业务语义] |
| `data.bindings[].id` | `Long` | 主键编号 |
| `data.bindings[].skillVersionId` | `Long` | 关联对象编号 `skillVersionId` [待补充业务语义] |
| `data.bindings[].bindingType` | `String` | 业务字段 `bindingType` [待补充业务语义] |
| `data.bindings[].localToolName` | `String` | 业务字段 `localToolName` [待补充业务语义] |
| `data.bindings[].mcpServerId` | `Long` | 关联对象编号 `mcpServerId` [待补充业务语义] |
| `data.bindings[].mcpToolName` | `String` | 业务字段 `mcpToolName` [待补充业务语义] |
| `data.bindings[].knowledgeBaseId` | `Long` | 关联对象编号 `knowledgeBaseId` [待补充业务语义] |
| `data.bindings[].enabled` | `Integer` | 业务字段 `enabled` [待补充业务语义] |
| `data.complianceRules` | `List<String>` | 业务字段 `complianceRules` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "code": "DEMO_CODE",
  "name": "示例名称",
  "category": "example",
  "channelScope": "example",
  "riskLevel": "example",
  "goal": "example",
  "useAi": true,
  "modelId": 1001
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "creatorSkillCode": "DEMO_CODE",
    "creatorSkillVersion": 1,
    "generationMode": "example",
    "code": "DEMO_CODE",
    "name": "示例名称",
    "category": "example",
    "channelScope": "example",
    "description": "example",
    "riskLevel": "example",
    "systemPrompt": "帮我找一款 200 元以内高返利无线耳机",
    "inputSchema": "example",
    "outputTemplate": "example",
    "confirmationPolicy": "example",
    "changeLog": "example",
    "bindings": [
      {
        "id": 1001,
        "skillVersionId": 1001,
        "bindingType": "example",
        "localToolName": "示例名称",
        "mcpServerId": 1001,
        "mcpToolName": "示例名称",
        "knowledgeBaseId": 1001,
        "enabled": 1
      }
    ],
    "complianceRules": [
      "example"
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：数据库版 AI Skill 与版本发布治理（含沙箱试运行与乐观锁 `expectedRevision` 绑定保存）；类级别要求 `ai:skill:query` 权限，写操作要求 `ai:skill:manage` 权限。

#### 5.3.2.8 创建 AI Skill 新版本草稿

- **接口名称与用途**：创建 AI Skill 新版本草稿
- **HTTP 方法与完整路径**：`POST /admin-api/ai/skill/version/create`
- **源码定位**：`AiSkillController#createVersion`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiSkillController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill:manage')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键编号 |
| `expectedRevision` | Body | `Long` | 否 | 无 | 业务字段 `expectedRevision` [待补充业务语义] |
| `skillId` | Body | `Long` | 否 | 无 | 技能编号 |
| `version` | Body | `Integer` | 否 | 无 | 业务字段 `version` [待补充业务语义] |
| `systemPrompt` | Body | `String` | 否 | 无 | 业务字段 `systemPrompt` [待补充业务语义] |
| `inputSchema` | Body | `String` | 否 | 无 | 业务字段 `inputSchema` [待补充业务语义] |
| `outputTemplate` | Body | `String` | 否 | 无 | 业务字段 `outputTemplate` [待补充业务语义] |
| `confirmationPolicy` | Body | `String` | 否 | 无 | 业务字段 `confirmationPolicy` [待补充业务语义] |
| `publishStatus` | Body | `String` | 否 | 无 | 业务字段 `publishStatus` [待补充业务语义] |
| `changeLog` | Body | `String` | 否 | 无 | 业务字段 `changeLog` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1001,
  "expectedRevision": 100,
  "skillId": 1001,
  "version": 1,
  "systemPrompt": "帮我找一款 200 元以内高返利无线耳机",
  "inputSchema": "example",
  "outputTemplate": "example",
  "confirmationPolicy": "example",
  "publishStatus": "SUCCESS",
  "changeLog": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：数据库版 AI Skill 与版本发布治理（含沙箱试运行与乐观锁 `expectedRevision` 绑定保存）；类级别要求 `ai:skill:query` 权限，写操作要求 `ai:skill:manage` 权限。

#### 5.3.2.9 更新 AI Skill 版本草稿

- **接口名称与用途**：更新 AI Skill 版本草稿
- **HTTP 方法与完整路径**：`PUT /admin-api/ai/skill/version/update`
- **源码定位**：`AiSkillController#updateVersion`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiSkillController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill:manage')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键编号 |
| `expectedRevision` | Body | `Long` | 否 | 无 | 业务字段 `expectedRevision` [待补充业务语义] |
| `skillId` | Body | `Long` | 否 | 无 | 技能编号 |
| `version` | Body | `Integer` | 否 | 无 | 业务字段 `version` [待补充业务语义] |
| `systemPrompt` | Body | `String` | 否 | 无 | 业务字段 `systemPrompt` [待补充业务语义] |
| `inputSchema` | Body | `String` | 否 | 无 | 业务字段 `inputSchema` [待补充业务语义] |
| `outputTemplate` | Body | `String` | 否 | 无 | 业务字段 `outputTemplate` [待补充业务语义] |
| `confirmationPolicy` | Body | `String` | 否 | 无 | 业务字段 `confirmationPolicy` [待补充业务语义] |
| `publishStatus` | Body | `String` | 否 | 无 | 业务字段 `publishStatus` [待补充业务语义] |
| `changeLog` | Body | `String` | 否 | 无 | 业务字段 `changeLog` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1001,
  "expectedRevision": 100,
  "skillId": 1001,
  "version": 1,
  "systemPrompt": "帮我找一款 200 元以内高返利无线耳机",
  "inputSchema": "example",
  "outputTemplate": "example",
  "confirmationPolicy": "example",
  "publishStatus": "SUCCESS",
  "changeLog": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：数据库版 AI Skill 与版本发布治理（含沙箱试运行与乐观锁 `expectedRevision` 绑定保存）；类级别要求 `ai:skill:query` 权限，写操作要求 `ai:skill:manage` 权限。

#### 5.3.2.10 获取 AI Skill 版本列表

- **接口名称与用途**：获取 AI Skill 版本列表
- **HTTP 方法与完整路径**：`GET /admin-api/ai/skill/version/list`
- **源码定位**：`AiSkillController#versions`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiSkillController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `skillId` | Query | `Long` | 是 | 无 | 技能编号 |
- **响应体结构表**：统一响应包装 `CommonResult<List<AiSkillVersionRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AiSkillVersionRespVO>` | 返回列表 |
| `data[].id` | `Long` | 主键编号 |
| `data[].revision` | `Long` | 业务字段 `revision` [待补充业务语义] |
| `data[].skillId` | `Long` | 技能编号 |
| `data[].version` | `Integer` | 业务字段 `version` [待补充业务语义] |
| `data[].systemPrompt` | `String` | 业务字段 `systemPrompt` [待补充业务语义] |
| `data[].inputSchema` | `String` | 业务字段 `inputSchema` [待补充业务语义] |
| `data[].outputTemplate` | `String` | 业务字段 `outputTemplate` [待补充业务语义] |
| `data[].confirmationPolicy` | `String` | 业务字段 `confirmationPolicy` [待补充业务语义] |
| `data[].publishStatus` | `String` | 业务字段 `publishStatus` [待补充业务语义] |
| `data[].changeLog` | `String` | 业务字段 `changeLog` [待补充业务语义] |
| `data[].publishedAt` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/skill/version/list?skillId=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1001,
      "revision": 100,
      "skillId": 1001,
      "version": 1,
      "systemPrompt": "帮我找一款 200 元以内高返利无线耳机",
      "inputSchema": "example",
      "outputTemplate": "example",
      "confirmationPolicy": "example",
      "publishStatus": "SUCCESS",
      "changeLog": "example",
      "publishedAt": 1764576000000,
      "createTime": 1764576000000
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：数据库版 AI Skill 与版本发布治理（含沙箱试运行与乐观锁 `expectedRevision` 绑定保存）；类级别要求 `ai:skill:query` 权限，写操作要求 `ai:skill:manage` 权限。

#### 5.3.2.11 发布 AI Skill 版本

- **接口名称与用途**：发布 AI Skill 版本
- **HTTP 方法与完整路径**：`POST /admin-api/ai/skill/version/publish`
- **源码定位**：`AiSkillController#publish`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiSkillController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill:manage')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
POST /admin-api/ai/skill/version/publish?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：数据库版 AI Skill 与版本发布治理（含沙箱试运行与乐观锁 `expectedRevision` 绑定保存）；类级别要求 `ai:skill:query` 权限，写操作要求 `ai:skill:manage` 权限。

#### 5.3.2.12 回滚 AI Skill 到历史版本

- **接口名称与用途**：回滚 AI Skill 到历史版本
- **HTTP 方法与完整路径**：`POST /admin-api/ai/skill/version/rollback`
- **源码定位**：`AiSkillController#rollback`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiSkillController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill:manage')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `skillId` | Query | `Long` | 是 | 无 | 技能编号 |
| `version` | Query | `Integer` | 是 | 无 | 业务字段 `version` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
POST /admin-api/ai/skill/version/rollback?skillId=1001&version=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：数据库版 AI Skill 与版本发布治理（含沙箱试运行与乐观锁 `expectedRevision` 绑定保存）；类级别要求 `ai:skill:query` 权限，写操作要求 `ai:skill:manage` 权限。

#### 5.3.2.13 获取 AI Skill 版本能力绑定列表

- **接口名称与用途**：获取 AI Skill 版本能力绑定列表
- **HTTP 方法与完整路径**：`GET /admin-api/ai/skill/bindings`
- **源码定位**：`AiSkillController#bindings`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiSkillController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `skillVersionId` | Query | `Long` | 是 | 无 | 关联对象编号 `skillVersionId` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<List<AiSkillBindingRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AiSkillBindingRespVO>` | 返回列表 |
| `data[].id` | `Long` | 主键编号 |
| `data[].skillVersionId` | `Long` | 关联对象编号 `skillVersionId` [待补充业务语义] |
| `data[].bindingType` | `String` | 业务字段 `bindingType` [待补充业务语义] |
| `data[].localToolName` | `String` | 业务字段 `localToolName` [待补充业务语义] |
| `data[].mcpServerId` | `Long` | 关联对象编号 `mcpServerId` [待补充业务语义] |
| `data[].mcpToolName` | `String` | 业务字段 `mcpToolName` [待补充业务语义] |
| `data[].knowledgeBaseId` | `Long` | 关联对象编号 `knowledgeBaseId` [待补充业务语义] |
| `data[].enabled` | `Integer` | 业务字段 `enabled` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/skill/bindings?skillVersionId=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1001,
      "skillVersionId": 1001,
      "bindingType": "example",
      "localToolName": "示例名称",
      "mcpServerId": 1001,
      "mcpToolName": "示例名称",
      "knowledgeBaseId": 1001,
      "enabled": 1
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：数据库版 AI Skill 与版本发布治理（含沙箱试运行与乐观锁 `expectedRevision` 绑定保存）；类级别要求 `ai:skill:query` 权限，写操作要求 `ai:skill:manage` 权限。

#### 5.3.2.14 保存 AI Skill 版本能力绑定（带乐观锁版本号）

- **接口名称与用途**：保存 AI Skill 版本能力绑定（带乐观锁版本号）
- **HTTP 方法与完整路径**：`POST /admin-api/ai/skill/bindings`
- **源码定位**：`AiSkillController#saveBindings`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiSkillController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill:manage')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `skillVersionId` | Query | `Long` | 是 | 无 | 关联对象编号 `skillVersionId` [待补充业务语义] |
| `(root array) r` | Body | `List<AiSkillBindingSaveReqVO>` | 是 | 无 | JSON 数组请求体 |
| `[].id` | Body | `Long` | 否 | 无 | 主键编号 |
| `[].skillVersionId` | Body | `Long` | 否 | 无 | 关联对象编号 `skillVersionId` [待补充业务语义] |
| `[].bindingType` | Body | `String` | 否 | 无 | 业务字段 `bindingType` [待补充业务语义] |
| `[].localToolName` | Body | `String` | 否 | 无 | 业务字段 `localToolName` [待补充业务语义] |
| `[].mcpServerId` | Body | `Long` | 否 | 无 | 关联对象编号 `mcpServerId` [待补充业务语义] |
| `[].mcpToolName` | Body | `String` | 否 | 无 | 业务字段 `mcpToolName` [待补充业务语义] |
| `[].knowledgeBaseId` | Body | `Long` | 否 | 无 | 关联对象编号 `knowledgeBaseId` [待补充业务语义] |
| `[].enabled` | Body | `Integer` | 否 | 无 | 业务字段 `enabled` [待补充业务语义] |
| `expectedRevision` | Query | `Long` | 是 | 无 | 业务字段 `expectedRevision` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
[
  {
    "id": 1001,
    "skillVersionId": 1001,
    "bindingType": "example",
    "localToolName": "示例名称",
    "mcpServerId": 1001,
    "mcpToolName": "示例名称",
    "knowledgeBaseId": 1001,
    "enabled": 1
  }
]
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：数据库版 AI Skill 与版本发布治理（含沙箱试运行与乐观锁 `expectedRevision` 绑定保存）；类级别要求 `ai:skill:query` 权限，写操作要求 `ai:skill:manage` 权限。

#### 5.3.2.15 审核 AI Skill 版本

- **接口名称与用途**：审核 AI Skill 版本
- **HTTP 方法与完整路径**：`POST /admin-api/ai/skill/version/review`
- **源码定位**：`AiSkillController#review`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiSkillController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill:manage')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
POST /admin-api/ai/skill/version/review?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：数据库版 AI Skill 与版本发布治理（含沙箱试运行与乐观锁 `expectedRevision` 绑定保存）；类级别要求 `ai:skill:query` 权限，写操作要求 `ai:skill:manage` 权限。

#### 5.3.2.16 归档 AI Skill 版本

- **接口名称与用途**：归档 AI Skill 版本
- **HTTP 方法与完整路径**：`POST /admin-api/ai/skill/version/archive`
- **源码定位**：`AiSkillController#archive`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiSkillController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill:manage')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
POST /admin-api/ai/skill/version/archive?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：数据库版 AI Skill 与版本发布治理（含沙箱试运行与乐观锁 `expectedRevision` 绑定保存）；类级别要求 `ai:skill:query` 权限，写操作要求 `ai:skill:manage` 权限。

#### 5.3.2.17 沙箱试运行 AI Skill

- **接口名称与用途**：沙箱试运行 AI Skill
- **HTTP 方法与完整路径**：`POST /admin-api/ai/skill/test`
- **源码定位**：`AiSkillController#test`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiSkillController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill:manage')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `skillVersionId` | Body | `Long` | 是 | @NotNull | 关联对象编号 `skillVersionId` [待补充业务语义] |
| `input` | Body | `String` | 否 | @Size(max = 16000) | 业务字段 `input` [待补充业务语义] |
| `executeModel` | Body | `Boolean` | 否 | 无 | 业务字段 `executeModel` [待补充业务语义]；默认 `false` |
| `modelId` | Body | `Long` | 否 | 无 | 模型编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiSkillTestRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiSkillTestRespVO` | 返回对象 |
| `data.skillVersionId` | `Long` | 关联对象编号 `skillVersionId` [待补充业务语义] |
| `data.systemPrompt` | `String` | 业务字段 `systemPrompt` [待补充业务语义] |
| `data.inputSchema` | `String` | 业务字段 `inputSchema` [待补充业务语义] |
| `data.outputTemplate` | `String` | 业务字段 `outputTemplate` [待补充业务语义] |
| `data.input` | `String` | 业务字段 `input` [待补充业务语义] |
| `data.bindings` | `List<AiSkillBindingRespVO>` | 业务字段 `bindings` [待补充业务语义] |
| `data.bindings[].id` | `Long` | 主键编号 |
| `data.bindings[].skillVersionId` | `Long` | 关联对象编号 `skillVersionId` [待补充业务语义] |
| `data.bindings[].bindingType` | `String` | 业务字段 `bindingType` [待补充业务语义] |
| `data.bindings[].localToolName` | `String` | 业务字段 `localToolName` [待补充业务语义] |
| `data.bindings[].mcpServerId` | `Long` | 关联对象编号 `mcpServerId` [待补充业务语义] |
| `data.bindings[].mcpToolName` | `String` | 业务字段 `mcpToolName` [待补充业务语义] |
| `data.bindings[].knowledgeBaseId` | `Long` | 关联对象编号 `knowledgeBaseId` [待补充业务语义] |
| `data.bindings[].enabled` | `Integer` | 业务字段 `enabled` [待补充业务语义] |
| `data.excludedBindingCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.executionMode` | `String` | 业务字段 `executionMode` [待补充业务语义] |
| `data.output` | `String` | 业务字段 `output` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "skillVersionId": 1001,
  "input": "example",
  "executeModel": true,
  "modelId": 1001
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "skillVersionId": 1001,
    "systemPrompt": "帮我找一款 200 元以内高返利无线耳机",
    "inputSchema": "example",
    "outputTemplate": "example",
    "input": "example",
    "bindings": [
      {
        "id": 1001,
        "skillVersionId": 1001,
        "bindingType": "example",
        "localToolName": "示例名称",
        "mcpServerId": 1001,
        "mcpToolName": "示例名称",
        "knowledgeBaseId": 1001,
        "enabled": 1
      }
    ],
    "excludedBindingCount": 1,
    "executionMode": "example",
    "output": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：数据库版 AI Skill 与版本发布治理（含沙箱试运行与乐观锁 `expectedRevision` 绑定保存）；类级别要求 `ai:skill:query` 权限，写操作要求 `ai:skill:manage` 权限。

### 5.3.3 AiToolConfirmationController（AiToolConfirmationController）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiToolConfirmationController.java` ｜ 接口数：**2**

#### 5.3.3.1 查询会话中待人工确认的工具调用列表

- **接口名称与用途**：查询会话中待人工确认的工具调用列表
- **HTTP 方法与完整路径**：`GET /admin-api/ai/chat/conversation/tool-confirmations`
- **源码定位**：`AiToolConfirmationController#pending`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiToolConfirmationController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `conversationId` | Query | `Long` | 是 | 无 | 会话编号 |
- **响应体结构表**：统一响应包装 `CommonResult<List<Map<String,Object>>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<Map<String,Object>>` | 返回列表 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/chat/conversation/tool-confirmations?conversationId=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "key": "value"
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：工具人工确认机制：当受治理工具返回 `CONFIRM_REQUIRED` 状态时，流式通道推送 `TOOL_CONFIRM_REQUIRED` 事件，由前端调用 `/tool-confirmations` 查询待确认项并通过 `/confirm-tool` 显式确认后继续执行（严格校验当前登录用户归属）。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.3.3.2 确认并执行待确认的工具调用

- **接口名称与用途**：确认并执行待确认的工具调用
- **HTTP 方法与完整路径**：`POST /admin-api/ai/chat/conversation/confirm-tool`
- **源码定位**：`AiToolConfirmationController#confirm`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/capability/AiToolConfirmationController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<String>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `String` | 返回的字符串结果 |
- **请求 / 响应 JSON 示例**：

```http
POST /admin-api/ai/chat/conversation/confirm-tool?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": "ok"
}
```
- **关键业务规则 / 幂等 / 安全备注**：工具人工确认机制：当受治理工具返回 `CONFIRM_REQUIRED` 状态时，流式通道推送 `TOOL_CONFIRM_REQUIRED` 事件，由前端调用 `/tool-confirmations` 查询待确认项并通过 `/confirm-tool` 显式确认后继续执行（严格校验当前登录用户归属）。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

### 5.3.4 AiSkillPackageController（管理后台 - AI 技能）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/skill/AiSkillPackageController.java` ｜ 接口数：**6**

#### 5.3.4.1 创建技能

- **接口名称与用途**：创建技能（自动生成固定文件 SKILL.md、scripts/、reference/）
- **HTTP 方法与完整路径**：`POST /admin-api/ai/skill-package/create`
- **源码定位**：`AiSkillPackageController#createSkill`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/skill/AiSkillPackageController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill-package:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 技能编号 |
| `name` | Body | `String` | 是 | @NotEmpty(技能名称不能为空), @Size(max = 64, message = "技能名称长度不能超过 64 个字符"), @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$", message = "技能名称仅支持小写字母、数字、中划线，且不能以中划线开头或结尾") | 技能名称，创建后不可修改 |
| `description` | Body | `String` | 是 | @NotBlank(技能描述不能为空), @Size(max = 1024, message = "技能描述长度不能超过 1024 个字符") | 技能描述，仅创建时写入 SKILL.md；之后以 SKILL.md 头信息为准 |
| `version` | Body | `String` | 是 | @NotEmpty(版本不能为空), @Size(max = 32, message = "版本长度不能超过 32 个字符") | 版本 |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空), @InEnum(CommonStatusEnum) | 状态；枚举 `CommonStatusEnum` |
| `remark` | Body | `String` | 否 | @Size(max = 255, message = "备注长度不能超过 255 个字符") | 备注 |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1024,
  "name": "order-analysis",
  "description": "订单统计口径与报表格式",
  "version": "1.0.0",
  "status": 0,
  "remark": "订单相关"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：文件型 AI 技能包管理（支持 `SKILL.md` 头信息校验与文件大小限制）；停用技能不可被角色绑定。

#### 5.3.4.2 更新技能

- **接口名称与用途**：更新技能（名称不可修改；描述以 SKILL.md 为准）
- **HTTP 方法与完整路径**：`PUT /admin-api/ai/skill-package/update`
- **源码定位**：`AiSkillPackageController#updateSkill`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/skill/AiSkillPackageController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill-package:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 技能编号 |
| `name` | Body | `String` | 是 | @NotEmpty(技能名称不能为空), @Size(max = 64, message = "技能名称长度不能超过 64 个字符"), @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$", message = "技能名称仅支持小写字母、数字、中划线，且不能以中划线开头或结尾") | 技能名称，创建后不可修改 |
| `description` | Body | `String` | 是 | @NotBlank(技能描述不能为空), @Size(max = 1024, message = "技能描述长度不能超过 1024 个字符") | 技能描述，仅创建时写入 SKILL.md；之后以 SKILL.md 头信息为准 |
| `version` | Body | `String` | 是 | @NotEmpty(版本不能为空), @Size(max = 32, message = "版本长度不能超过 32 个字符") | 版本 |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空), @InEnum(CommonStatusEnum) | 状态；枚举 `CommonStatusEnum` |
| `remark` | Body | `String` | 否 | @Size(max = 255, message = "备注长度不能超过 255 个字符") | 备注 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1024,
  "name": "order-analysis",
  "description": "订单统计口径与报表格式",
  "version": "1.0.0",
  "status": 0,
  "remark": "订单相关"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：文件型 AI 技能包管理（支持 `SKILL.md` 头信息校验与文件大小限制）；停用技能不可被角色绑定。

#### 5.3.4.3 删除技能

- **接口名称与用途**：删除技能（同时删除全部文件；引用该技能的角色在对话中自动跳过）
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/skill-package/delete`
- **源码定位**：`AiSkillPackageController#deleteSkill`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/skill/AiSkillPackageController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill-package:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/skill-package/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：文件型 AI 技能包管理（支持 `SKILL.md` 头信息校验与文件大小限制）；停用技能不可被角色绑定。

#### 5.3.4.4 获得技能

- **接口名称与用途**：获得技能
- **HTTP 方法与完整路径**：`GET /admin-api/ai/skill-package/get`
- **源码定位**：`AiSkillPackageController#getSkill`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/skill/AiSkillPackageController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill-package:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiSkillPackageRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiSkillPackageRespVO` | 返回对象 |
| `data.id` | `Long` | 技能编号 |
| `data.name` | `String` | 技能名称 |
| `data.description` | `String` | 技能描述，以 SKILL.md 头信息为准 |
| `data.version` | `String` | 版本 |
| `data.status` | `Integer` | 状态 |
| `data.remark` | `String` | 备注 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 更新时间 |
| `data.fileCount` | `Integer` | 文件数量 |
| `data.roleNames` | `List<String>` | 引用的角色名称列表 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/skill-package/get?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1024,
    "name": "order-analysis",
    "description": "订单统计口径与报表格式",
    "version": "1.0.0",
    "status": 0,
    "remark": "订单相关",
    "createTime": 1764576000000,
    "updateTime": 1764576000000,
    "fileCount": 3,
    "roleNames": [
      "示例名称"
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：文件型 AI 技能包管理（支持 `SKILL.md` 头信息校验与文件大小限制）；停用技能不可被角色绑定。

#### 5.3.4.5 获得技能分页

- **接口名称与用途**：获得技能分页
- **HTTP 方法与完整路径**：`GET /admin-api/ai/skill-package/page`
- **源码定位**：`AiSkillPackageController#getSkillPage`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/skill/AiSkillPackageController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill-package:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `name` | Query | `String` | 否 | 无 | 技能名称，模糊匹配 |
| `status` | Query | `Integer` | 否 | @InEnum(CommonStatusEnum) | 状态；枚举 `CommonStatusEnum` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiSkillPackageRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiSkillPackageRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 技能编号 |
| `data.list[].name` | `String` | 技能名称 |
| `data.list[].description` | `String` | 技能描述，以 SKILL.md 头信息为准 |
| `data.list[].version` | `String` | 版本 |
| `data.list[].status` | `Integer` | 状态 |
| `data.list[].remark` | `String` | 备注 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
| `data.list[].updateTime` | `LocalDateTime` | 更新时间 |
| `data.list[].fileCount` | `Integer` | 文件数量 |
| `data.list[].roleNames` | `List<String>` | 引用的角色名称列表 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/skill-package/page?pageNo=1&pageSize=10&name=order-analysis&status=0
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1024,
        "name": "order-analysis",
        "description": "订单统计口径与报表格式",
        "version": "1.0.0",
        "status": 0,
        "remark": "订单相关",
        "createTime": 1764576000000,
        "updateTime": 1764576000000,
        "fileCount": 3,
        "roleNames": [
          "示例名称"
        ]
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：文件型 AI 技能包管理（支持 `SKILL.md` 头信息校验与文件大小限制）；停用技能不可被角色绑定。

#### 5.3.4.6 获得技能精简列表

- **接口名称与用途**：获得技能精简列表（只包含启用的技能，用于角色绑定技能的下拉选择；不返回文件内容）
- **HTTP 方法与完整路径**：`GET /admin-api/ai/skill-package/simple-list`
- **源码定位**：`AiSkillPackageController#getSkillSimpleList`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/skill/AiSkillPackageController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<AiSkillPackageRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AiSkillPackageRespVO>` | 返回列表 |
| `data[].id` | `Long` | 技能编号 |
| `data[].name` | `String` | 技能名称 |
| `data[].description` | `String` | 技能描述，以 SKILL.md 头信息为准 |
| `data[].version` | `String` | 版本 |
| `data[].status` | `Integer` | 状态 |
| `data[].remark` | `String` | 备注 |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
| `data[].updateTime` | `LocalDateTime` | 更新时间 |
| `data[].fileCount` | `Integer` | 文件数量 |
| `data[].roleNames` | `List<String>` | 引用的角色名称列表 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/skill-package/simple-list
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1024,
      "name": "order-analysis",
      "description": "订单统计口径与报表格式",
      "version": "1.0.0",
      "status": 0,
      "remark": "订单相关",
      "createTime": 1764576000000,
      "updateTime": 1764576000000,
      "fileCount": 3,
      "roleNames": [
        "示例名称"
      ]
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：文件型 AI 技能包管理（支持 `SKILL.md` 头信息校验与文件大小限制）；停用技能不可被角色绑定。

### 5.3.5 AiSkillPackageFileController（管理后台 - AI 技能文件）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/skill/AiSkillPackageFileController.java` ｜ 接口数：**7**

#### 5.3.5.1 获得技能文件列表

- **接口名称与用途**：获得技能文件列表（平铺返回技能下的全部节点（包含文件内容））
- **HTTP 方法与完整路径**：`GET /admin-api/ai/skill-package-file/list`
- **源码定位**：`AiSkillPackageFileController#getSkillFileList`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/skill/AiSkillPackageFileController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill-package:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `skillId` | Query | `Long` | 是 | 无 | 技能编号 |
- **响应体结构表**：统一响应包装 `CommonResult<List<AiSkillPackageFileRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AiSkillPackageFileRespVO>` | 返回列表 |
| `data[].id` | `Long` | 编号 |
| `data[].skillId` | `Long` | 技能编号 |
| `data[].parentId` | `Long` | 父目录编号，0 为根级 |
| `data[].name` | `String` | 名称 |
| `data[].type` | `Integer` | 类型 |
| `data[].fileType` | `String` | 文件类型，即扩展名；目录为空 |
| `data[].content` | `String` | 文件内容；目录为空 |
| `data[].size` | `Integer` | 文件大小，单位：字节 |
| `data[].locked` | `Boolean` | 是否固定：固定节点不可删除、改名、移动 |
| `data[].sort` | `Integer` | 排序 |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
| `data[].updateTime` | `LocalDateTime` | 更新时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/skill-package-file/list?skillId=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1024,
      "skillId": 1,
      "parentId": 0,
      "name": "SKILL.md",
      "type": 2,
      "fileType": "md",
      "content": "# 订单统计",
      "size": 1024,
      "locked": true,
      "sort": 1,
      "createTime": 1764576000000,
      "updateTime": 1764576000000
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：技能包内文本文件树管理（禁止路径穿越、锁定文件不可删改、单文件及总大小受限）。

#### 5.3.5.2 获得技能文件

- **接口名称与用途**：获得技能文件（包含文件内容）
- **HTTP 方法与完整路径**：`GET /admin-api/ai/skill-package-file/get`
- **源码定位**：`AiSkillPackageFileController#getSkillFile`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/skill/AiSkillPackageFileController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill-package:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiSkillPackageFileRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiSkillPackageFileRespVO` | 返回对象 |
| `data.id` | `Long` | 编号 |
| `data.skillId` | `Long` | 技能编号 |
| `data.parentId` | `Long` | 父目录编号，0 为根级 |
| `data.name` | `String` | 名称 |
| `data.type` | `Integer` | 类型 |
| `data.fileType` | `String` | 文件类型，即扩展名；目录为空 |
| `data.content` | `String` | 文件内容；目录为空 |
| `data.size` | `Integer` | 文件大小，单位：字节 |
| `data.locked` | `Boolean` | 是否固定：固定节点不可删除、改名、移动 |
| `data.sort` | `Integer` | 排序 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 更新时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/skill-package-file/get?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1024,
    "skillId": 1,
    "parentId": 0,
    "name": "SKILL.md",
    "type": 2,
    "fileType": "md",
    "content": "# 订单统计",
    "size": 1024,
    "locked": true,
    "sort": 1,
    "createTime": 1764576000000,
    "updateTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：技能包内文本文件树管理（禁止路径穿越、锁定文件不可删改、单文件及总大小受限）。

#### 5.3.5.3 创建技能目录或文件

- **接口名称与用途**：创建技能目录或文件
- **HTTP 方法与完整路径**：`POST /admin-api/ai/skill-package-file/create`
- **源码定位**：`AiSkillPackageFileController#createSkillFile`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/skill/AiSkillPackageFileController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill-package:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `skillId` | Body | `Long` | 是 | @NotNull(技能编号不能为空) | 技能编号 |
| `parentId` | Body | `Long` | 是 | @NotNull(父目录编号不能为空) | 父目录编号，0 为根级 |
| `name` | Body | `String` | 是 | @NotEmpty(名称不能为空) | 名称 |
| `type` | Body | `Integer` | 是 | @NotNull(类型不能为空), @InEnum(AiSkillPackageFileTypeEnum) | 类型；枚举 `AiSkillPackageFileTypeEnum`: `1`(目录) / `2`(文件) |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "skillId": 1,
  "parentId": 0,
  "name": "guide.md",
  "type": 2
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：技能包内文本文件树管理（禁止路径穿越、锁定文件不可删改、单文件及总大小受限）。

#### 5.3.5.4 重命名技能目录或文件

- **接口名称与用途**：重命名技能目录或文件
- **HTTP 方法与完整路径**：`PUT /admin-api/ai/skill-package-file/rename`
- **源码定位**：`AiSkillPackageFileController#renameSkillFile`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/skill/AiSkillPackageFileController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill-package:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 是 | @NotNull(编号不能为空) | 编号 |
| `name` | Body | `String` | 是 | @NotEmpty(名称不能为空) | 新名称 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1024,
  "name": "guide.md"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：技能包内文本文件树管理（禁止路径穿越、锁定文件不可删改、单文件及总大小受限）。

#### 5.3.5.5 移动技能目录或文件

- **接口名称与用途**：移动技能目录或文件
- **HTTP 方法与完整路径**：`PUT /admin-api/ai/skill-package-file/move`
- **源码定位**：`AiSkillPackageFileController#moveSkillFile`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/skill/AiSkillPackageFileController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill-package:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 是 | @NotNull(编号不能为空) | 编号 |
| `parentId` | Body | `Long` | 是 | @NotNull(目标父目录编号不能为空) | 目标父目录编号，0 为根级 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1024,
  "parentId": 0
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：技能包内文本文件树管理（禁止路径穿越、锁定文件不可删改、单文件及总大小受限）。

#### 5.3.5.6 保存技能文件内容

- **接口名称与用途**：保存技能文件内容（保存 SKILL.md 时校验头信息，并同步描述到技能）
- **HTTP 方法与完整路径**：`PUT /admin-api/ai/skill-package-file/update-content`
- **源码定位**：`AiSkillPackageFileController#updateSkillFileContent`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/skill/AiSkillPackageFileController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill-package:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 是 | @NotNull(编号不能为空) | 编号 |
| `content` | Body | `String` | 是 | @NotNull(文件内容不能为空) | 文件内容，允许为空字符串；大小由服务端按 UTF-8 字节校验 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1024,
  "content": "# 订单统计"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：技能包内文本文件树管理（禁止路径穿越、锁定文件不可删改、单文件及总大小受限）。

#### 5.3.5.7 删除技能目录或文件

- **接口名称与用途**：删除技能目录或文件（目录递归删除后代）
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/skill-package-file/delete`
- **源码定位**：`AiSkillPackageFileController#deleteSkillFile`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/skill/AiSkillPackageFileController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:skill-package:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/skill-package-file/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：技能包内文本文件树管理（禁止路径穿越、锁定文件不可删改、单文件及总大小受限）。

## 5.4 知识库（RAG 会话上下文：知识库 / 文档 / 分段）

### 5.4.1 AiKnowledgeController（管理后台 - AI 知识库）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeController.java` ｜ 接口数：**6**

#### 5.4.1.1 获取知识库分页

- **接口名称与用途**：获取知识库分页
- **HTTP 方法与完整路径**：`GET /admin-api/ai/knowledge/page`
- **源码定位**：`AiKnowledgeController#getKnowledgePage`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `name` | Query | `String` | 否 | 无 | 知识库名称 |
| `status` | Query | `Integer` | 否 | @InEnum(CommonStatusEnum) | 是否启用；枚举 `CommonStatusEnum` |
| `createTime` | Query | `LocalDateTime[]` | 否 | 无 | 创建时间；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiKnowledgeRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiKnowledgeRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 编号 |
| `data.list[].name` | `String` | 知识库名称 |
| `data.list[].description` | `String` | 知识库描述 |
| `data.list[].embeddingModelId` | `Long` | 向量模型编号 |
| `data.list[].embeddingModel` | `String` | 向量模型标识 |
| `data.list[].topK` | `Integer` | topK |
| `data.list[].similarityThreshold` | `Double` | 相似度阈值 |
| `data.list[].status` | `Integer` | 状态 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/knowledge/page?pageNo=1&pageSize=10&name=芋艿&status=1&createTime=None
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 24790,
        "name": "ruoyi-vue-pro 用户指南",
        "description": "帮助你快速构建系统",
        "embeddingModelId": 14,
        "embeddingModel": "qwen-72b-chat",
        "topK": 3,
        "similarityThreshold": 0.7,
        "status": 1,
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.4.1.2 获得知识库

- **接口名称与用途**：获得知识库
- **HTTP 方法与完整路径**：`GET /admin-api/ai/knowledge/get`
- **源码定位**：`AiKnowledgeController#getKnowledge`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiKnowledgeRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiKnowledgeRespVO` | 返回对象 |
| `data.id` | `Long` | 编号 |
| `data.name` | `String` | 知识库名称 |
| `data.description` | `String` | 知识库描述 |
| `data.embeddingModelId` | `Long` | 向量模型编号 |
| `data.embeddingModel` | `String` | 向量模型标识 |
| `data.topK` | `Integer` | topK |
| `data.similarityThreshold` | `Double` | 相似度阈值 |
| `data.status` | `Integer` | 状态 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/knowledge/get?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 24790,
    "name": "ruoyi-vue-pro 用户指南",
    "description": "帮助你快速构建系统",
    "embeddingModelId": 14,
    "embeddingModel": "qwen-72b-chat",
    "topK": 3,
    "similarityThreshold": 0.7,
    "status": 1,
    "createTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.4.1.3 创建知识库

- **接口名称与用途**：创建知识库
- **HTTP 方法与完整路径**：`POST /admin-api/ai/knowledge/create`
- **源码定位**：`AiKnowledgeController#createKnowledge`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 对话编号 |
| `name` | Body | `String` | 是 | @NotBlank(知识库名称不能为空) | 知识库名称 |
| `description` | Body | `String` | 是 | 无 | 知识库描述 |
| `embeddingModelId` | Body | `Long` | 是 | @NotNull(向量模型不能为空) | 向量模型编号 |
| `topK` | Body | `Integer` | 是 | @NotNull(topK 不能为空) | topK |
| `similarityThreshold` | Body | `Double` | 是 | @NotNull(相似性阈值不能为空) | 相似性阈值 |
| `status` | Body | `Integer` | 是 | @NotNull(是否启用不能为空), @InEnum(CommonStatusEnum) | 是否启用；枚举 `CommonStatusEnum` |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1204,
  "name": "ruoyi-vue-pro 用户指南",
  "description": "存储 ruoyi-vue-pro 操作文档",
  "embeddingModelId": 1,
  "topK": 3,
  "similarityThreshold": 0.5,
  "status": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.4.1.4 更新知识库

- **接口名称与用途**：更新知识库
- **HTTP 方法与完整路径**：`PUT /admin-api/ai/knowledge/update`
- **源码定位**：`AiKnowledgeController#updateKnowledge`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 对话编号 |
| `name` | Body | `String` | 是 | @NotBlank(知识库名称不能为空) | 知识库名称 |
| `description` | Body | `String` | 是 | 无 | 知识库描述 |
| `embeddingModelId` | Body | `Long` | 是 | @NotNull(向量模型不能为空) | 向量模型编号 |
| `topK` | Body | `Integer` | 是 | @NotNull(topK 不能为空) | topK |
| `similarityThreshold` | Body | `Double` | 是 | @NotNull(相似性阈值不能为空) | 相似性阈值 |
| `status` | Body | `Integer` | 是 | @NotNull(是否启用不能为空), @InEnum(CommonStatusEnum) | 是否启用；枚举 `CommonStatusEnum` |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1204,
  "name": "ruoyi-vue-pro 用户指南",
  "description": "存储 ruoyi-vue-pro 操作文档",
  "embeddingModelId": 1,
  "topK": 3,
  "similarityThreshold": 0.5,
  "status": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.4.1.5 删除知识库

- **接口名称与用途**：删除知识库
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/knowledge/delete`
- **源码定位**：`AiKnowledgeController#deleteKnowledge`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/knowledge/delete?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.4.1.6 获得知识库的精简列表

- **接口名称与用途**：获得知识库的精简列表
- **HTTP 方法与完整路径**：`GET /admin-api/ai/knowledge/simple-list`
- **源码定位**：`AiKnowledgeController#getKnowledgeSimpleList`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<AiKnowledgeRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AiKnowledgeRespVO>` | 返回列表 |
| `data[].id` | `Long` | 编号 |
| `data[].name` | `String` | 知识库名称 |
| `data[].description` | `String` | 知识库描述 |
| `data[].embeddingModelId` | `Long` | 向量模型编号 |
| `data[].embeddingModel` | `String` | 向量模型标识 |
| `data[].topK` | `Integer` | topK |
| `data[].similarityThreshold` | `Double` | 相似度阈值 |
| `data[].status` | `Integer` | 状态 |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/knowledge/simple-list
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 24790,
      "name": "ruoyi-vue-pro 用户指南",
      "description": "帮助你快速构建系统",
      "embeddingModelId": 14,
      "embeddingModel": "qwen-72b-chat",
      "topK": 3,
      "similarityThreshold": 0.7,
      "status": 1,
      "createTime": 1764576000000
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

### 5.4.2 AiKnowledgeDocumentController（管理后台 - AI 知识库文档）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeDocumentController.java` ｜ 接口数：**7**

#### 5.4.2.1 获取文档分页

- **接口名称与用途**：获取文档分页
- **HTTP 方法与完整路径**：`GET /admin-api/ai/knowledge/document/page`
- **源码定位**：`AiKnowledgeDocumentController#getKnowledgeDocumentPage`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeDocumentController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `knowledgeId` | Query | `Long` | 否 | 无 | 知识库编号 |
| `name` | Query | `String` | 否 | 无 | 文档名称 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiKnowledgeDocumentRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiKnowledgeDocumentRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 文档编号 |
| `data.list[].knowledgeId` | `Long` | 知识库编号 |
| `data.list[].name` | `String` | 文档名称 |
| `data.list[].url` | `String` | 文档 URL |
| `data.list[].content` | `String` | 文档内容 |
| `data.list[].contentLength` | `Integer` | 文档内容长度 |
| `data.list[].tokens` | `Integer` | 文档 Token 数量 |
| `data.list[].segmentMaxTokens` | `Integer` | 分片最大 Token 数 |
| `data.list[].retrievalCount` | `Integer` | 召回次数 |
| `data.list[].status` | `Integer` | 文档状态 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/knowledge/document/page?pageNo=1&pageSize=10&knowledgeId=1&name=Java 开发手册
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 24790,
        "knowledgeId": 24790,
        "name": "Java 开发手册",
        "url": "https://doc.iocoder.cn",
        "content": "Java 是一门面向对象的语言.....",
        "contentLength": 2048,
        "tokens": 1024,
        "segmentMaxTokens": 512,
        "retrievalCount": 10,
        "status": 0,
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.4.2.2 获取文档详情

- **接口名称与用途**：获取文档详情
- **HTTP 方法与完整路径**：`GET /admin-api/ai/knowledge/document/get`
- **源码定位**：`AiKnowledgeDocumentController#getKnowledgeDocument`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeDocumentController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiKnowledgeDocumentRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiKnowledgeDocumentRespVO` | 返回对象 |
| `data.id` | `Long` | 文档编号 |
| `data.knowledgeId` | `Long` | 知识库编号 |
| `data.name` | `String` | 文档名称 |
| `data.url` | `String` | 文档 URL |
| `data.content` | `String` | 文档内容 |
| `data.contentLength` | `Integer` | 文档内容长度 |
| `data.tokens` | `Integer` | 文档 Token 数量 |
| `data.segmentMaxTokens` | `Integer` | 分片最大 Token 数 |
| `data.retrievalCount` | `Integer` | 召回次数 |
| `data.status` | `Integer` | 文档状态 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/knowledge/document/get?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 24790,
    "knowledgeId": 24790,
    "name": "Java 开发手册",
    "url": "https://doc.iocoder.cn",
    "content": "Java 是一门面向对象的语言.....",
    "contentLength": 2048,
    "tokens": 1024,
    "segmentMaxTokens": 512,
    "retrievalCount": 10,
    "status": 0,
    "createTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.4.2.3 新建文档（单个）

- **接口名称与用途**：新建文档（单个）
- **HTTP 方法与完整路径**：`POST /admin-api/ai/knowledge/document/create`
- **源码定位**：`AiKnowledgeDocumentController#createKnowledgeDocument`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeDocumentController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `knowledgeId` | Body | `Long` | 是 | @NotNull(知识库编号不能为空) | 知识库编号 |
| `name` | Body | `String` | 是 | @NotBlank(文档名称不能为空) | 文档名称 |
| `url` | Body | `String` | 是 | @URL(message = "文档 URL 格式不正确") | 文档 URL |
| `segmentMaxTokens` | Body | `Integer` | 是 | @NotNull(分段的最大 Token 数不能为空) | 分段的最大 Token 数 |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "knowledgeId": 1204,
  "name": "三方登陆",
  "url": "https://doc.iocoder.cn",
  "segmentMaxTokens": 800
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.4.2.4 新建文档（多个）

- **接口名称与用途**：新建文档（多个）
- **HTTP 方法与完整路径**：`POST /admin-api/ai/knowledge/document/create-list`
- **源码定位**：`AiKnowledgeDocumentController#createKnowledgeDocumentList`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeDocumentController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `knowledgeId` | Body | `Long` | 是 | @NotNull(知识库编号不能为空) | 知识库编号 |
| `segmentMaxTokens` | Body | `Integer` | 是 | @NotNull(分段的最大 Token 数不能为空) | 分段的最大 Token 数 |
| `list` | Body | `List<Document>` | 是 | @NotEmpty(文档列表不能为空) | 文档列表 |
| `list[].name` | Body | `String` | 是 | @NotBlank(文档名称不能为空) | 文档名称 |
| `list[].url` | Body | `String` | 是 | @URL(message = "文档 URL 格式不正确") | 文档 URL |
- **响应体结构表**：统一响应包装 `CommonResult<List<Long>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<Long>` | 返回列表 |
- **请求 / 响应 JSON 示例**：

```json
{
  "knowledgeId": 1204,
  "segmentMaxTokens": 800,
  "list": [
    {
      "name": "三方登陆",
      "url": "https://doc.iocoder.cn"
    }
  ]
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    100
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.4.2.5 更新文档

- **接口名称与用途**：更新文档
- **HTTP 方法与完整路径**：`PUT /admin-api/ai/knowledge/document/update`
- **源码定位**：`AiKnowledgeDocumentController#updateKnowledgeDocument`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeDocumentController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 是 | @NotNull(编号不能为空) | 编号 |
| `name` | Body | `String` | 否 | 无 | 名称 |
| `segmentMaxTokens` | Body | `Integer` | 否 | 无 | 分片最大 Token 数 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 15583,
  "name": "Java 开发手册",
  "segmentMaxTokens": 1000
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.4.2.6 更新文档状态

- **接口名称与用途**：更新文档状态
- **HTTP 方法与完整路径**：`PUT /admin-api/ai/knowledge/document/update-status`
- **源码定位**：`AiKnowledgeDocumentController#updateKnowledgeDocumentStatus`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeDocumentController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 是 | @NotNull(编号不能为空) | 编号 |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空), @InEnum(CommonStatusEnum) | 状态；枚举 `CommonStatusEnum` |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 15583,
  "status": 0
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.4.2.7 删除文档

- **接口名称与用途**：删除文档
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/knowledge/document/delete`
- **源码定位**：`AiKnowledgeDocumentController#deleteKnowledgeDocument`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeDocumentController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/knowledge/document/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

### 5.4.3 AiKnowledgeSegmentController（管理后台 - AI 知识库段落）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeSegmentController.java` ｜ 接口数：**8**

#### 5.4.3.1 获取段落详情

- **接口名称与用途**：获取段落详情
- **HTTP 方法与完整路径**：`GET /admin-api/ai/knowledge/segment/get`
- **源码定位**：`AiKnowledgeSegmentController#getKnowledgeSegment`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeSegmentController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 段落编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiKnowledgeSegmentRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiKnowledgeSegmentRespVO` | 返回对象 |
| `data.id` | `Long` | 编号 |
| `data.documentId` | `Long` | 文档编号 |
| `data.knowledgeId` | `Long` | 知识库编号 |
| `data.vectorId` | `String` | 向量库编号 |
| `data.content` | `String` | 切片内容 |
| `data.contentLength` | `Integer` | 切片内容长度 |
| `data.tokens` | `Integer` | token 数量 |
| `data.retrievalCount` | `Integer` | 召回次数 |
| `data.status` | `Integer` | 文档状态 |
| `data.createTime` | `Long` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/knowledge/segment/get?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 24790,
    "documentId": 24790,
    "knowledgeId": 24790,
    "vectorId": "1858496a-1dde-4edf-a43e-0aed08f37f8c",
    "content": "Java 开发手册",
    "contentLength": 1024,
    "tokens": 1024,
    "retrievalCount": 10,
    "status": 1,
    "createTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.4.3.2 获取段落分页

- **接口名称与用途**：获取段落分页
- **HTTP 方法与完整路径**：`GET /admin-api/ai/knowledge/segment/page`
- **源码定位**：`AiKnowledgeSegmentController#getKnowledgeSegmentPage`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeSegmentController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `documentId` | Query | `Long` | 否 | 无 | 文档编号 |
| `content` | Query | `String` | 否 | 无 | 分段内容关键字 |
| `status` | Query | `Integer` | 否 | @InEnum(CommonStatusEnum) | 分段状态；枚举 `CommonStatusEnum` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiKnowledgeSegmentRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiKnowledgeSegmentRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 编号 |
| `data.list[].documentId` | `Long` | 文档编号 |
| `data.list[].knowledgeId` | `Long` | 知识库编号 |
| `data.list[].vectorId` | `String` | 向量库编号 |
| `data.list[].content` | `String` | 切片内容 |
| `data.list[].contentLength` | `Integer` | 切片内容长度 |
| `data.list[].tokens` | `Integer` | token 数量 |
| `data.list[].retrievalCount` | `Integer` | 召回次数 |
| `data.list[].status` | `Integer` | 文档状态 |
| `data.list[].createTime` | `Long` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/knowledge/segment/page?pageNo=1&pageSize=10&documentId=1&content=Java 开发&status=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 24790,
        "documentId": 24790,
        "knowledgeId": 24790,
        "vectorId": "1858496a-1dde-4edf-a43e-0aed08f37f8c",
        "content": "Java 开发手册",
        "contentLength": 1024,
        "tokens": 1024,
        "retrievalCount": 10,
        "status": 1,
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.4.3.3 创建段落

- **接口名称与用途**：创建段落
- **HTTP 方法与完整路径**：`POST /admin-api/ai/knowledge/segment/create`
- **源码定位**：`AiKnowledgeSegmentController#createKnowledgeSegment`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeSegmentController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 编号 |
| `documentId` | Body | `Long` | 否 | 无 | 知识库文档编号 |
| `content` | Body | `String` | 是 | @NotEmpty(切片内容不能为空) | 切片内容 |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 24790,
  "documentId": 1024,
  "content": "Java 开发手册"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.4.3.4 更新段落内容

- **接口名称与用途**：更新段落内容
- **HTTP 方法与完整路径**：`PUT /admin-api/ai/knowledge/segment/update`
- **源码定位**：`AiKnowledgeSegmentController#updateKnowledgeSegment`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeSegmentController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 编号 |
| `documentId` | Body | `Long` | 否 | 无 | 知识库文档编号 |
| `content` | Body | `String` | 是 | @NotEmpty(切片内容不能为空) | 切片内容 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 24790,
  "documentId": 1024,
  "content": "Java 开发手册"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.4.3.5 启禁用段落内容

- **接口名称与用途**：启禁用段落内容
- **HTTP 方法与完整路径**：`PUT /admin-api/ai/knowledge/segment/update-status`
- **源码定位**：`AiKnowledgeSegmentController#updateKnowledgeSegmentStatus`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeSegmentController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 是 | 无 | 编号 |
| `status` | Body | `Integer` | 是 | @NotNull(是否启用不能为空), @InEnum(CommonStatusEnum) | 是否启用；枚举 `CommonStatusEnum` |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 24790,
  "status": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.4.3.6 切片内容

- **接口名称与用途**：切片内容
- **HTTP 方法与完整路径**：`GET /admin-api/ai/knowledge/segment/split`
- **源码定位**：`AiKnowledgeSegmentController#splitContent`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeSegmentController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `url` | Query | `String` | 是 | 无 | 文档 URL |
| `segmentMaxTokens` | Query | `Integer` | 是 | 无 | 分段的最大 Token 数 |
- **响应体结构表**：统一响应包装 `CommonResult<List<AiKnowledgeSegmentRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AiKnowledgeSegmentRespVO>` | 返回列表 |
| `data[].id` | `Long` | 编号 |
| `data[].documentId` | `Long` | 文档编号 |
| `data[].knowledgeId` | `Long` | 知识库编号 |
| `data[].vectorId` | `String` | 向量库编号 |
| `data[].content` | `String` | 切片内容 |
| `data[].contentLength` | `Integer` | 切片内容长度 |
| `data[].tokens` | `Integer` | token 数量 |
| `data[].retrievalCount` | `Integer` | 召回次数 |
| `data[].status` | `Integer` | 文档状态 |
| `data[].createTime` | `Long` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/knowledge/segment/split?url=https://s.click.taobao.com/demo123&segmentMaxTokens=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 24790,
      "documentId": 24790,
      "knowledgeId": 24790,
      "vectorId": "1858496a-1dde-4edf-a43e-0aed08f37f8c",
      "content": "Java 开发手册",
      "contentLength": 1024,
      "tokens": 1024,
      "retrievalCount": 10,
      "status": 1,
      "createTime": 1764576000000
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.4.3.7 获取文档处理列表

- **接口名称与用途**：获取文档处理列表
- **HTTP 方法与完整路径**：`GET /admin-api/ai/knowledge/segment/get-process-list`
- **源码定位**：`AiKnowledgeSegmentController#getKnowledgeSegmentProcessList`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeSegmentController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `documentIds` | Query | `List<Long>` | 是 | 无 | 文档编号列表 |
- **响应体结构表**：统一响应包装 `CommonResult<List<AiKnowledgeSegmentProcessRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AiKnowledgeSegmentProcessRespVO>` | 返回列表 |
| `data[].documentId` | `Long` | 文档编号 |
| `data[].count` | `Long` | 总段落数量 |
| `data[].embeddingCount` | `Long` | 已向量化段落数量 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/knowledge/segment/get-process-list?documentIds=[1001]
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "documentId": 1,
      "count": 10,
      "embeddingCount": 5
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.4.3.8 搜索段落内容

- **接口名称与用途**：搜索段落内容
- **HTTP 方法与完整路径**：`GET /admin-api/ai/knowledge/segment/search`
- **源码定位**：`AiKnowledgeSegmentController#searchKnowledgeSegment`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/knowledge/AiKnowledgeSegmentController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:knowledge:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `knowledgeId` | Query | `Long` | 是 | @NotNull(知识库编号不能为空) | 知识库编号 |
| `content` | Query | `String` | 是 | @NotEmpty(内容不能为空) | 内容 |
| `topK` | Query | `Integer` | 否 | 无 | 最大返回数量 |
| `similarityThreshold` | Query | `Double` | 否 | 无 | 相似度阈值 |
- **响应体结构表**：统一响应包装 `CommonResult<List<AiKnowledgeSegmentSearchRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AiKnowledgeSegmentSearchRespVO>` | 返回列表 |
| `data[].id` | `Long` | 编号 |
| `data[].documentId` | `Long` | 文档编号 |
| `data[].knowledgeId` | `Long` | 知识库编号 |
| `data[].vectorId` | `String` | 向量库编号 |
| `data[].content` | `String` | 切片内容 |
| `data[].contentLength` | `Integer` | 切片内容长度 |
| `data[].tokens` | `Integer` | token 数量 |
| `data[].retrievalCount` | `Integer` | 召回次数 |
| `data[].status` | `Integer` | 文档状态 |
| `data[].createTime` | `Long` | 创建时间 |
| `data[].documentName` | `String` | 文档名称 |
| `data[].score` | `Double` | 相似度分数 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/knowledge/segment/search?knowledgeId=1024&content=如何使用这个产品&topK=5&similarityThreshold=0.7
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 24790,
      "documentId": 24790,
      "knowledgeId": 24790,
      "vectorId": "1858496a-1dde-4edf-a43e-0aed08f37f8c",
      "content": "Java 开发手册",
      "contentLength": 1024,
      "tokens": 1024,
      "retrievalCount": 10,
      "status": 1,
      "createTime": 1764576000000,
      "documentName": "产品使用手册",
      "score": 0.95
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

## 5.5 语音能力与请求日志（ASR / TTS / RequestLog）

### 5.5.1 AiAsrController（管理后台 - AI 语音识别）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/asr/AiAsrController.java` ｜ 接口数：**7**

#### 5.5.1.1 识别音频中的语音

- **接口名称与用途**：识别音频中的语音（音频先上传到文件服务；同步识别，成功、失败都会新增一条记录）
- **HTTP 方法与完整路径**：`POST /admin-api/ai/asr/recognize`
- **源码定位**：`AiAsrController#recognizeAsr`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/asr/AiAsrController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `modelId` | Body | `Long` | 是 | @NotNull(模型不能为空) | 模型编号 |
| `fileUrl` | Body | `String` | 是 | @NotEmpty(音频文件地址不能为空), @Size(max = 1024, message = "音频文件地址不能超过 1024 个字符") | 音频文件地址，先上传到文件服务 |
- **响应体结构表**：统一响应包装 `CommonResult<AiAsrRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiAsrRespVO` | 返回对象 |
| `data.id` | `Long` | 编号 |
| `data.userId` | `Long` | 用户编号 |
| `data.userNickname` | `String` | 用户昵称（仅管理端） |
| `data.modelId` | `Long` | 模型编号 |
| `data.modelName` | `String` | 模型名字 |
| `data.platform` | `String` | 平台 |
| `data.model` | `String` | 模型标识 |
| `data.fileName` | `String` | 音频文件名 |
| `data.audioUrl` | `String` | 音频地址 |
| `data.status` | `Integer` | 识别状态 |
| `data.originalText` | `String` | 识别出的原文 |
| `data.errorMessage` | `String` | 失败原因 |
| `data.duration` | `Integer` | 识别耗时，单位：毫秒 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 更新时间 |
- **请求 / 响应 JSON 示例**：

```json
{
  "modelId": 1,
  "fileUrl": "https://www.iocoder.cn/meeting.wav"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1024,
    "userId": 1,
    "userNickname": "芋艿",
    "modelId": 1,
    "modelName": "腾讯云一句话识别",
    "platform": "TENCENT",
    "model": "16k_zh",
    "fileName": "meeting.wav",
    "audioUrl": "https://www.iocoder.cn/1.wav",
    "status": 20,
    "originalText": "芋道源码",
    "errorMessage": "音频不正确：音频必须是 WAV 格式",
    "duration": 1200,
    "createTime": 1764576000000,
    "updateTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.5.1.2 获得【我的】识别记录分页

- **接口名称与用途**：获得【我的】识别记录分页
- **HTTP 方法与完整路径**：`GET /admin-api/ai/asr/my-page`
- **源码定位**：`AiAsrController#getAsrMyPage`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/asr/AiAsrController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiAsrRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiAsrRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 编号 |
| `data.list[].userId` | `Long` | 用户编号 |
| `data.list[].userNickname` | `String` | 用户昵称（仅管理端） |
| `data.list[].modelId` | `Long` | 模型编号 |
| `data.list[].modelName` | `String` | 模型名字 |
| `data.list[].platform` | `String` | 平台 |
| `data.list[].model` | `String` | 模型标识 |
| `data.list[].fileName` | `String` | 音频文件名 |
| `data.list[].audioUrl` | `String` | 音频地址 |
| `data.list[].status` | `Integer` | 识别状态 |
| `data.list[].originalText` | `String` | 识别出的原文 |
| `data.list[].errorMessage` | `String` | 失败原因 |
| `data.list[].duration` | `Integer` | 识别耗时，单位：毫秒 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
| `data.list[].updateTime` | `LocalDateTime` | 更新时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/asr/my-page?pageNo=1&pageSize=10
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1024,
        "userId": 1,
        "userNickname": "芋艿",
        "modelId": 1,
        "modelName": "腾讯云一句话识别",
        "platform": "TENCENT",
        "model": "16k_zh",
        "fileName": "meeting.wav",
        "audioUrl": "https://www.iocoder.cn/1.wav",
        "status": 20,
        "originalText": "芋道源码",
        "errorMessage": "音频不正确：音频必须是 WAV 格式",
        "duration": 1200,
        "createTime": 1764576000000,
        "updateTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.5.1.3 获得【我的】识别记录

- **接口名称与用途**：获得【我的】识别记录
- **HTTP 方法与完整路径**：`GET /admin-api/ai/asr/get-my`
- **源码定位**：`AiAsrController#getAsrMy`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/asr/AiAsrController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiAsrRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiAsrRespVO` | 返回对象 |
| `data.id` | `Long` | 编号 |
| `data.userId` | `Long` | 用户编号 |
| `data.userNickname` | `String` | 用户昵称（仅管理端） |
| `data.modelId` | `Long` | 模型编号 |
| `data.modelName` | `String` | 模型名字 |
| `data.platform` | `String` | 平台 |
| `data.model` | `String` | 模型标识 |
| `data.fileName` | `String` | 音频文件名 |
| `data.audioUrl` | `String` | 音频地址 |
| `data.status` | `Integer` | 识别状态 |
| `data.originalText` | `String` | 识别出的原文 |
| `data.errorMessage` | `String` | 失败原因 |
| `data.duration` | `Integer` | 识别耗时，单位：毫秒 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 更新时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/asr/get-my?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1024,
    "userId": 1,
    "userNickname": "芋艿",
    "modelId": 1,
    "modelName": "腾讯云一句话识别",
    "platform": "TENCENT",
    "model": "16k_zh",
    "fileName": "meeting.wav",
    "audioUrl": "https://www.iocoder.cn/1.wav",
    "status": 20,
    "originalText": "芋道源码",
    "errorMessage": "音频不正确：音频必须是 WAV 格式",
    "duration": 1200,
    "createTime": 1764576000000,
    "updateTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.5.1.4 删除【我的】识别记录

- **接口名称与用途**：删除【我的】识别记录
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/asr/delete-my`
- **源码定位**：`AiAsrController#deleteAsrMy`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/asr/AiAsrController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/asr/delete-my?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.5.1.5 获得识别记录分页

- **接口名称与用途**：获得识别记录分页
- **HTTP 方法与完整路径**：`GET /admin-api/ai/asr/page`
- **源码定位**：`AiAsrController#getAsrPage`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/asr/AiAsrController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:asr:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `userId` | Query | `Long` | 否 | 无 | 用户编号 |
| `platform` | Query | `String` | 否 | 无 | 平台 |
| `status` | Query | `Integer` | 否 | @InEnum(AiAsrStatusEnum) | 识别状态，参见 AiAsrStatusEnum 枚举；枚举 `AiAsrStatusEnum`: `20`(识别成功) / `30`(识别失败) |
| `fileName` | Query | `String` | 否 | 无 | 音频文件名，模糊匹配 |
| `createTime` | Query | `LocalDateTime[]` | 否 | 无 | 创建时间；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiAsrRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiAsrRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 编号 |
| `data.list[].userId` | `Long` | 用户编号 |
| `data.list[].userNickname` | `String` | 用户昵称（仅管理端） |
| `data.list[].modelId` | `Long` | 模型编号 |
| `data.list[].modelName` | `String` | 模型名字 |
| `data.list[].platform` | `String` | 平台 |
| `data.list[].model` | `String` | 模型标识 |
| `data.list[].fileName` | `String` | 音频文件名 |
| `data.list[].audioUrl` | `String` | 音频地址 |
| `data.list[].status` | `Integer` | 识别状态 |
| `data.list[].originalText` | `String` | 识别出的原文 |
| `data.list[].errorMessage` | `String` | 失败原因 |
| `data.list[].duration` | `Integer` | 识别耗时，单位：毫秒 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
| `data.list[].updateTime` | `LocalDateTime` | 更新时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/asr/page?pageNo=1&pageSize=10&userId=1024&platform=TENCENT&status=20&fileName=meeting
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1024,
        "userId": 1,
        "userNickname": "芋艿",
        "modelId": 1,
        "modelName": "腾讯云一句话识别",
        "platform": "TENCENT",
        "model": "16k_zh",
        "fileName": "meeting.wav",
        "audioUrl": "https://www.iocoder.cn/1.wav",
        "status": 20,
        "originalText": "芋道源码",
        "errorMessage": "音频不正确：音频必须是 WAV 格式",
        "duration": 1200,
        "createTime": 1764576000000,
        "updateTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.5.1.6 获得识别记录

- **接口名称与用途**：获得识别记录
- **HTTP 方法与完整路径**：`GET /admin-api/ai/asr/get`
- **源码定位**：`AiAsrController#getAsr`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/asr/AiAsrController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:asr:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiAsrRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiAsrRespVO` | 返回对象 |
| `data.id` | `Long` | 编号 |
| `data.userId` | `Long` | 用户编号 |
| `data.userNickname` | `String` | 用户昵称（仅管理端） |
| `data.modelId` | `Long` | 模型编号 |
| `data.modelName` | `String` | 模型名字 |
| `data.platform` | `String` | 平台 |
| `data.model` | `String` | 模型标识 |
| `data.fileName` | `String` | 音频文件名 |
| `data.audioUrl` | `String` | 音频地址 |
| `data.status` | `Integer` | 识别状态 |
| `data.originalText` | `String` | 识别出的原文 |
| `data.errorMessage` | `String` | 失败原因 |
| `data.duration` | `Integer` | 识别耗时，单位：毫秒 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 更新时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/asr/get?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1024,
    "userId": 1,
    "userNickname": "芋艿",
    "modelId": 1,
    "modelName": "腾讯云一句话识别",
    "platform": "TENCENT",
    "model": "16k_zh",
    "fileName": "meeting.wav",
    "audioUrl": "https://www.iocoder.cn/1.wav",
    "status": 20,
    "originalText": "芋道源码",
    "errorMessage": "音频不正确：音频必须是 WAV 格式",
    "duration": 1200,
    "createTime": 1764576000000,
    "updateTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.5.1.7 删除识别记录

- **接口名称与用途**：删除识别记录
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/asr/delete`
- **源码定位**：`AiAsrController#deleteAsr`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/asr/AiAsrController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:asr:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/asr/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

### 5.5.2 AiSpeechController（管理后台 - AI 语音生成）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/speech/AiSpeechController.java` ｜ 接口数：**7**

#### 5.5.2.1 合成语音

- **接口名称与用途**：合成语音
- **HTTP 方法与完整路径**：`POST /admin-api/ai/speech/generate`
- **源码定位**：`AiSpeechController#generateSpeech`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/speech/AiSpeechController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `modelId` | Body | `Long` | 是 | @NotNull(模型不能为空) | 模型编号 |
| `inputText` | Body | `String` | 是 | @NotBlank(朗读文本不能为空), @Size(max = 10000, message = "朗读文本不能超过 10000 个字符") | 朗读文本，上限按模型（字符数或 GBK 字节），最多 10000 字符 |
| `voice` | Body | `String` | 是 | @NotBlank(音色不能为空), @Size(max = 64, message = "音色不能超过 64 个字符") | 音色 |
| `format` | Body | `String` | 是 | @NotBlank(音频格式不能为空) | 音频格式 |
| `speed` | Body | `Double` | 否 | 无 | 语速倍数，最多两位小数，为空时为 1 |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "modelId": 31,
  "inputText": "欢迎使用芋道语音合成",
  "voice": "male-qn-qingse",
  "format": "mp3",
  "speed": 1.2
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.5.2.2 获得【我的】语音分页

- **接口名称与用途**：获得【我的】语音分页
- **HTTP 方法与完整路径**：`GET /admin-api/ai/speech/my-page`
- **源码定位**：`AiSpeechController#getSpeechMyPage`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/speech/AiSpeechController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiSpeechRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiSpeechRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 编号 |
| `data.list[].userId` | `Long` | 用户编号 |
| `data.list[].userNickname` | `String` | 用户昵称（仅管理端） |
| `data.list[].modelId` | `Long` | 模型编号 |
| `data.list[].platform` | `String` | 平台 |
| `data.list[].model` | `String` | 模型标识 |
| `data.list[].inputText` | `String` | 朗读文本 |
| `data.list[].voice` | `String` | 音色 |
| `data.list[].format` | `String` | 音频格式 |
| `data.list[].speed` | `Double` | 语速倍数 |
| `data.list[].status` | `Integer` | 状态，参见 AiSpeechStatusEnum 枚举 |
| `data.list[].audioUrl` | `String` | 音频地址 |
| `data.list[].audioSize` | `Integer` | 音频大小，单位：字节 |
| `data.list[].errorMessage` | `String` | 错误信息 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
| `data.list[].finishTime` | `LocalDateTime` | 完成时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/speech/my-page?pageNo=1&pageSize=10
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1024,
        "userId": 1,
        "userNickname": "芋艿",
        "modelId": 31,
        "platform": "MINIMAX",
        "model": "speech-2.8-hd",
        "inputText": "欢迎使用芋道语音合成",
        "voice": "male-qn-qingse",
        "format": "mp3",
        "speed": 1.2,
        "status": 20,
        "audioUrl": "https://www.iocoder.cn/speech-1024.mp3",
        "audioSize": 102400,
        "errorMessage": "MiniMax 语音合成失败",
        "createTime": 1764576000000,
        "finishTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.5.2.3 获得【我的】语音

- **接口名称与用途**：获得【我的】语音
- **HTTP 方法与完整路径**：`GET /admin-api/ai/speech/get-my`
- **源码定位**：`AiSpeechController#getSpeechMy`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/speech/AiSpeechController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiSpeechRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiSpeechRespVO` | 返回对象 |
| `data.id` | `Long` | 编号 |
| `data.userId` | `Long` | 用户编号 |
| `data.userNickname` | `String` | 用户昵称（仅管理端） |
| `data.modelId` | `Long` | 模型编号 |
| `data.platform` | `String` | 平台 |
| `data.model` | `String` | 模型标识 |
| `data.inputText` | `String` | 朗读文本 |
| `data.voice` | `String` | 音色 |
| `data.format` | `String` | 音频格式 |
| `data.speed` | `Double` | 语速倍数 |
| `data.status` | `Integer` | 状态，参见 AiSpeechStatusEnum 枚举 |
| `data.audioUrl` | `String` | 音频地址 |
| `data.audioSize` | `Integer` | 音频大小，单位：字节 |
| `data.errorMessage` | `String` | 错误信息 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.finishTime` | `LocalDateTime` | 完成时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/speech/get-my?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1024,
    "userId": 1,
    "userNickname": "芋艿",
    "modelId": 31,
    "platform": "MINIMAX",
    "model": "speech-2.8-hd",
    "inputText": "欢迎使用芋道语音合成",
    "voice": "male-qn-qingse",
    "format": "mp3",
    "speed": 1.2,
    "status": 20,
    "audioUrl": "https://www.iocoder.cn/speech-1024.mp3",
    "audioSize": 102400,
    "errorMessage": "MiniMax 语音合成失败",
    "createTime": 1764576000000,
    "finishTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.5.2.4 删除【我的】语音

- **接口名称与用途**：删除【我的】语音
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/speech/delete-my`
- **源码定位**：`AiSpeechController#deleteSpeechMy`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/speech/AiSpeechController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/speech/delete-my?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 5.5.2.5 获得语音分页

- **接口名称与用途**：获得语音分页
- **HTTP 方法与完整路径**：`GET /admin-api/ai/speech/page`
- **源码定位**：`AiSpeechController#getSpeechPage`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/speech/AiSpeechController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:speech:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `userId` | Query | `Long` | 否 | 无 | 用户编号 |
| `platform` | Query | `String` | 否 | 无 | 平台 |
| `status` | Query | `Integer` | 否 | @InEnum(AiSpeechStatusEnum) | 状态，参见 AiSpeechStatusEnum 枚举；枚举 `AiSpeechStatusEnum`: `10`(生成中) / `20`(已完成) / `30`(已失败) |
| `inputText` | Query | `String` | 否 | 无 | 朗读文本，模糊匹配 |
| `createTime` | Query | `LocalDateTime[]` | 否 | 无 | 创建时间；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiSpeechRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiSpeechRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 编号 |
| `data.list[].userId` | `Long` | 用户编号 |
| `data.list[].userNickname` | `String` | 用户昵称（仅管理端） |
| `data.list[].modelId` | `Long` | 模型编号 |
| `data.list[].platform` | `String` | 平台 |
| `data.list[].model` | `String` | 模型标识 |
| `data.list[].inputText` | `String` | 朗读文本 |
| `data.list[].voice` | `String` | 音色 |
| `data.list[].format` | `String` | 音频格式 |
| `data.list[].speed` | `Double` | 语速倍数 |
| `data.list[].status` | `Integer` | 状态，参见 AiSpeechStatusEnum 枚举 |
| `data.list[].audioUrl` | `String` | 音频地址 |
| `data.list[].audioSize` | `Integer` | 音频大小，单位：字节 |
| `data.list[].errorMessage` | `String` | 错误信息 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
| `data.list[].finishTime` | `LocalDateTime` | 完成时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/speech/page?pageNo=1&pageSize=10&userId=1024&platform=MINIMAX&status=20&inputText=欢迎
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1024,
        "userId": 1,
        "userNickname": "芋艿",
        "modelId": 31,
        "platform": "MINIMAX",
        "model": "speech-2.8-hd",
        "inputText": "欢迎使用芋道语音合成",
        "voice": "male-qn-qingse",
        "format": "mp3",
        "speed": 1.2,
        "status": 20,
        "audioUrl": "https://www.iocoder.cn/speech-1024.mp3",
        "audioSize": 102400,
        "errorMessage": "MiniMax 语音合成失败",
        "createTime": 1764576000000,
        "finishTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.5.2.6 获得语音

- **接口名称与用途**：获得语音
- **HTTP 方法与完整路径**：`GET /admin-api/ai/speech/get`
- **源码定位**：`AiSpeechController#getSpeech`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/speech/AiSpeechController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:speech:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiSpeechRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiSpeechRespVO` | 返回对象 |
| `data.id` | `Long` | 编号 |
| `data.userId` | `Long` | 用户编号 |
| `data.userNickname` | `String` | 用户昵称（仅管理端） |
| `data.modelId` | `Long` | 模型编号 |
| `data.platform` | `String` | 平台 |
| `data.model` | `String` | 模型标识 |
| `data.inputText` | `String` | 朗读文本 |
| `data.voice` | `String` | 音色 |
| `data.format` | `String` | 音频格式 |
| `data.speed` | `Double` | 语速倍数 |
| `data.status` | `Integer` | 状态，参见 AiSpeechStatusEnum 枚举 |
| `data.audioUrl` | `String` | 音频地址 |
| `data.audioSize` | `Integer` | 音频大小，单位：字节 |
| `data.errorMessage` | `String` | 错误信息 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.finishTime` | `LocalDateTime` | 完成时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/speech/get?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1024,
    "userId": 1,
    "userNickname": "芋艿",
    "modelId": 31,
    "platform": "MINIMAX",
    "model": "speech-2.8-hd",
    "inputText": "欢迎使用芋道语音合成",
    "voice": "male-qn-qingse",
    "format": "mp3",
    "speed": 1.2,
    "status": 20,
    "audioUrl": "https://www.iocoder.cn/speech-1024.mp3",
    "audioSize": 102400,
    "errorMessage": "MiniMax 语音合成失败",
    "createTime": 1764576000000,
    "finishTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.5.2.7 删除语音

- **接口名称与用途**：删除语音
- **HTTP 方法与完整路径**：`DELETE /admin-api/ai/speech/delete`
- **源码定位**：`AiSpeechController#deleteSpeech`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/speech/AiSpeechController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:speech:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/ai/speech/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

### 5.5.3 AiRequestLogController（管理后台 - AI 请求日志）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/requestlog/AiRequestLogController.java` ｜ 接口数：**3**

#### 5.5.3.1 获得请求日志

- **接口名称与用途**：获得请求日志
- **HTTP 方法与完整路径**：`GET /admin-api/ai/request-log/get`
- **源码定位**：`AiRequestLogController#getRequestLog`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/requestlog/AiRequestLogController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:request-log:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AiRequestLogRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiRequestLogRespVO` | 返回对象 |
| `data.id` | `Long` | 编号 |
| `data.requestId` | `String` | 请求编号（本地 UUID） |
| `data.userId` | `Long` | 用户编号 |
| `data.userNickname` | `String` | 用户昵称 |
| `data.bizType` | `Integer` | 业务类型 |
| `data.bizId` | `Long` | 业务编号 |
| `data.platform` | `String` | 平台 |
| `data.modelId` | `Long` | 模型编号 |
| `data.model` | `String` | 模型标识 |
| `data.status` | `Integer` | 状态 |
| `data.errorMessage` | `String` | 错误信息 |
| `data.beginTime` | `LocalDateTime` | 开始时间 |
| `data.endTime` | `LocalDateTime` | 结束时间 |
| `data.duration` | `Long` | 耗时（毫秒） |
| `data.inputTokens` | `Long` | 输入 Token，未知为空 |
| `data.outputTokens` | `Long` | 输出 Token，未知为空 |
| `data.totalTokens` | `Long` | 合计 Token，未知为空 |
| `data.responseMetadata` | `Map<String, Object>` | 响应元数据快照 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/request-log/get?id=1024
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1024,
    "requestId": "0b4f6c0e-7d3c-4f0e-9a3c-1f2a3b4c5d6e",
    "userId": 1,
    "userNickname": "芋艿",
    "bizType": 1,
    "bizId": 2048,
    "platform": "TongYi",
    "modelId": 10,
    "model": "qwen-plus",
    "status": 20,
    "errorMessage": "请求超时",
    "beginTime": 1764576000000,
    "endTime": 1764576000000,
    "duration": 1500,
    "inputTokens": 120,
    "outputTokens": 80,
    "totalTokens": 200,
    "responseMetadata": {
      "key": "value"
    }
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.5.3.2 获得请求日志分页

- **接口名称与用途**：获得请求日志分页
- **HTTP 方法与完整路径**：`GET /admin-api/ai/request-log/page`
- **源码定位**：`AiRequestLogController#getRequestLogPage`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/requestlog/AiRequestLogController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:request-log:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `requestId` | Query | `String` | 否 | 无 | 请求编号（本地 UUID） |
| `userId` | Query | `Long` | 否 | 无 | 用户编号 |
| `bizType` | Query | `Integer` | 否 | @InEnum(AiRequestLogBizTypeEnum) | 业务类型；枚举 `AiRequestLogBizTypeEnum`: `1`(聊天) / `2`(写作) / `3`(思维导图) |
| `platform` | Query | `String` | 否 | 无 | 平台 |
| `modelId` | Query | `Long` | 否 | 无 | 模型编号 |
| `model` | Query | `String` | 否 | 无 | 模型标识，模糊匹配 |
| `status` | Query | `Integer` | 否 | @InEnum(AiRequestLogStatusEnum) | 状态；枚举 `AiRequestLogStatusEnum`: `20`(成功) / `30`(失败) / `40`(取消) |
| `beginTime` | Query | `LocalDateTime[]` | 否 | 无 | 开始时间；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AiRequestLogRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AiRequestLogRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 编号 |
| `data.list[].requestId` | `String` | 请求编号（本地 UUID） |
| `data.list[].userId` | `Long` | 用户编号 |
| `data.list[].userNickname` | `String` | 用户昵称 |
| `data.list[].bizType` | `Integer` | 业务类型 |
| `data.list[].bizId` | `Long` | 业务编号 |
| `data.list[].platform` | `String` | 平台 |
| `data.list[].modelId` | `Long` | 模型编号 |
| `data.list[].model` | `String` | 模型标识 |
| `data.list[].status` | `Integer` | 状态 |
| `data.list[].errorMessage` | `String` | 错误信息 |
| `data.list[].beginTime` | `LocalDateTime` | 开始时间 |
| `data.list[].endTime` | `LocalDateTime` | 结束时间 |
| `data.list[].duration` | `Long` | 耗时（毫秒） |
| `data.list[].inputTokens` | `Long` | 输入 Token，未知为空 |
| `data.list[].outputTokens` | `Long` | 输出 Token，未知为空 |
| `data.list[].totalTokens` | `Long` | 合计 Token，未知为空 |
| `data.list[].responseMetadata` | `Map<String, Object>` | 响应元数据快照 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/request-log/page?pageNo=1&pageSize=10&requestId=0b4f6c0e-7d3c-4f0e-9a3c-1f2a3b4c5d6e&userId=1024&bizType=1&platform=TongYi
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1024,
        "requestId": "0b4f6c0e-7d3c-4f0e-9a3c-1f2a3b4c5d6e",
        "userId": 1,
        "userNickname": "芋艿",
        "bizType": 1,
        "bizId": 2048,
        "platform": "TongYi",
        "modelId": 10,
        "model": "qwen-plus",
        "status": 20,
        "errorMessage": "请求超时",
        "beginTime": 1764576000000,
        "endTime": 1764576000000,
        "duration": 1500,
        "inputTokens": 120,
        "outputTokens": 80,
        "totalTokens": 200,
        "responseMetadata": {
          "key": "value"
        }
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 5.5.3.3 获得请求日志统计

- **接口名称与用途**：获得请求日志统计（统计全部匹配筛选条件的记录，不受分页参数影响）
- **HTTP 方法与完整路径**：`GET /admin-api/ai/request-log/statistics`
- **源码定位**：`AiRequestLogController#getRequestLogStatistics`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/requestlog/AiRequestLogController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('ai:request-log:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `requestId` | Query | `String` | 否 | 无 | 请求编号（本地 UUID） |
| `userId` | Query | `Long` | 否 | 无 | 用户编号 |
| `bizType` | Query | `Integer` | 否 | @InEnum(AiRequestLogBizTypeEnum) | 业务类型；枚举 `AiRequestLogBizTypeEnum`: `1`(聊天) / `2`(写作) / `3`(思维导图) |
| `platform` | Query | `String` | 否 | 无 | 平台 |
| `modelId` | Query | `Long` | 否 | 无 | 模型编号 |
| `model` | Query | `String` | 否 | 无 | 模型标识，模糊匹配 |
| `status` | Query | `Integer` | 否 | @InEnum(AiRequestLogStatusEnum) | 状态；枚举 `AiRequestLogStatusEnum`: `20`(成功) / `30`(失败) / `40`(取消) |
| `beginTime` | Query | `LocalDateTime[]` | 否 | 无 | 开始时间；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<AiRequestLogStatisticsRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AiRequestLogStatisticsRespVO` | 返回对象 |
| `data.requestCount` | `Long` | 请求总数 |
| `data.successCount` | `Long` | 成功数 |
| `data.failCount` | `Long` | 失败数 |
| `data.cancelCount` | `Long` | 取消数 |
| `data.inputTokens` | `Long` | 已知输入 Token 合计，没有任何已知值时为空 |
| `data.outputTokens` | `Long` | 已知输出 Token 合计，没有任何已知值时为空 |
| `data.totalTokens` | `Long` | 完整用量记录的合计 Token，没有完整用量记录时为空 |
| `data.knownUsageCount` | `Long` | 完整用量条数（输入、输出、合计都已知） |
| `data.unknownUsageCount` | `Long` | 用量不完整或未知条数 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/ai/request-log/statistics?pageNo=1&pageSize=10&requestId=0b4f6c0e-7d3c-4f0e-9a3c-1f2a3b4c5d6e&userId=1024&bizType=1&platform=TongYi
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "requestCount": 100,
    "successCount": 90,
    "failCount": 6,
    "cancelCount": 4,
    "inputTokens": 12000,
    "outputTokens": 8000,
    "totalTokens": 19500,
    "knownUsageCount": 95,
    "unknownUsageCount": 5
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

---

## 第 6 章：AI 会话会员端接口（App AI Chat & Voice）

> 所有会员端接口前缀均为 `/app-api`，强制从登录态注入 `ownerUserType=MEMBER` 与 `userId=getLoginUserId()`；对话接口硬编码关闭 `debugMode=false`，严禁泄露 Prompt 与 `MODEL_TRACE`，严禁绑定或触发任何资产变更类工具。

### 6.1 AppAiChatConversationController（会员端 - AI 聊天会话）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/app/chat/AppAiChatConversationController.java` ｜ 接口数：**5**

#### 6.1.1 创建会员 AI 聊天会话

- **接口名称与用途**：创建会员 AI 聊天会话
- **HTTP 方法与完整路径**：`POST /app-api/ai/chat/conversation/create`
- **源码定位**：`AppAiChatConversationController#create`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/app/chat/AppAiChatConversationController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `roleId` | Body | `Long` | 否 | 无 | 聊天角色编号 |
| `knowledgeId` | Body | `Long` | 否 | 无 | 知识库编号 |
- **响应体结构表**：统一响应包装 `CommonResult<String>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `String` | 返回的字符串结果 |
- **请求 / 响应 JSON 示例**：

```json
{
  "roleId": 666,
  "knowledgeId": 1204
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": "ok"
}
```
- **关键业务规则 / 幂等 / 安全备注**：会员端（C端）AI 会话管理：严格以登录态 `getLoginUserId()` + `ownerUserType=MEMBER` 隔离数据，禁止跨会员访问。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 6.1.2 获取当前会员的 AI 聊天会话

- **接口名称与用途**：获取当前会员的 AI 聊天会话
- **HTTP 方法与完整路径**：`GET /app-api/ai/chat/conversation/list`
- **源码定位**：`AppAiChatConversationController#list`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/app/chat/AppAiChatConversationController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<AppAiChatConversationRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AppAiChatConversationRespVO>` | 返回列表 |
| `data[].id` | `String` | 主键编号 |
| `data[].title` | `String` | 标题 |
| `data[].pinned` | `Boolean` | 业务字段 `pinned` [待补充业务语义] |
| `data[].roleId` | `Long` | 聊天角色编号 |
| `data[].modelId` | `Long` | 模型编号 |
| `data[].model` | `String` | 业务字段 `model` [待补充业务语义] |
| `data[].modelName` | `String` | 业务字段 `modelName` [待补充业务语义] |
| `data[].systemMessage` | `String` | 业务字段 `systemMessage` [待补充业务语义] |
| `data[].temperature` | `Double` | 业务字段 `temperature` [待补充业务语义] |
| `data[].maxTokens` | `Integer` | 业务字段 `maxTokens` [待补充业务语义] |
| `data[].maxContexts` | `Integer` | 业务字段 `maxContexts` [待补充业务语义] |
| `data[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
| `data[].roleAvatar` | `String` | 业务字段 `roleAvatar` [待补充业务语义] |
| `data[].roleName` | `String` | 业务字段 `roleName` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/ai/chat/conversation/list
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": "example",
      "title": "示例名称",
      "pinned": true,
      "roleId": 1001,
      "modelId": 1001,
      "model": "example",
      "modelName": "示例名称",
      "systemMessage": "example",
      "temperature": 19.9,
      "maxTokens": 1,
      "maxContexts": 1,
      "createTime": 1764576000000,
      "roleAvatar": "example",
      "roleName": "示例名称"
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：会员端（C端）AI 会话管理：严格以登录态 `getLoginUserId()` + `ownerUserType=MEMBER` 隔离数据，禁止跨会员访问。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 6.1.3 获取会员 AI 聊天会话

- **接口名称与用途**：获取会员 AI 聊天会话
- **HTTP 方法与完整路径**：`GET /app-api/ai/chat/conversation/get`
- **源码定位**：`AppAiChatConversationController#get`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/app/chat/AppAiChatConversationController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AppAiChatConversationRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AppAiChatConversationRespVO` | 返回对象 |
| `data.id` | `String` | 主键编号 |
| `data.title` | `String` | 标题 |
| `data.pinned` | `Boolean` | 业务字段 `pinned` [待补充业务语义] |
| `data.roleId` | `Long` | 聊天角色编号 |
| `data.modelId` | `Long` | 模型编号 |
| `data.model` | `String` | 业务字段 `model` [待补充业务语义] |
| `data.modelName` | `String` | 业务字段 `modelName` [待补充业务语义] |
| `data.systemMessage` | `String` | 业务字段 `systemMessage` [待补充业务语义] |
| `data.temperature` | `Double` | 业务字段 `temperature` [待补充业务语义] |
| `data.maxTokens` | `Integer` | 业务字段 `maxTokens` [待补充业务语义] |
| `data.maxContexts` | `Integer` | 业务字段 `maxContexts` [待补充业务语义] |
| `data.createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
| `data.roleAvatar` | `String` | 业务字段 `roleAvatar` [待补充业务语义] |
| `data.roleName` | `String` | 业务字段 `roleName` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/ai/chat/conversation/get?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": "example",
    "title": "示例名称",
    "pinned": true,
    "roleId": 1001,
    "modelId": 1001,
    "model": "example",
    "modelName": "示例名称",
    "systemMessage": "example",
    "temperature": 19.9,
    "maxTokens": 1,
    "maxContexts": 1,
    "createTime": 1764576000000,
    "roleAvatar": "example",
    "roleName": "示例名称"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：会员端（C端）AI 会话管理：严格以登录态 `getLoginUserId()` + `ownerUserType=MEMBER` 隔离数据，禁止跨会员访问。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 6.1.4 更新会员 AI 聊天会话

- **接口名称与用途**：更新会员 AI 聊天会话
- **HTTP 方法与完整路径**：`PUT /app-api/ai/chat/conversation/update`
- **源码定位**：`AppAiChatConversationController#update`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/app/chat/AppAiChatConversationController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 是 | @NotNull | 会话编号 |
| `title` | Body | `String` | 否 | 无 | 标题 |
| `pinned` | Body | `Boolean` | 否 | 无 | 业务字段 `pinned` [待补充业务语义] |
| `modelId` | Body | `Long` | 否 | 无 | 模型编号 |
| `knowledgeId` | Body | `Long` | 否 | 无 | 知识库编号 |
| `systemMessage` | Body | `String` | 否 | 无 | 业务字段 `systemMessage` [待补充业务语义] |
| `temperature` | Body | `Double` | 否 | 无 | 业务字段 `temperature` [待补充业务语义] |
| `maxTokens` | Body | `Integer` | 否 | 无 | 业务字段 `maxTokens` [待补充业务语义] |
| `maxContexts` | Body | `Integer` | 否 | 无 | 业务字段 `maxContexts` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1024,
  "title": "示例名称",
  "pinned": true,
  "modelId": 1001,
  "knowledgeId": 1001,
  "systemMessage": "example",
  "temperature": 19.9,
  "maxTokens": 1,
  "maxContexts": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：会员端（C端）AI 会话管理：严格以登录态 `getLoginUserId()` + `ownerUserType=MEMBER` 隔离数据，禁止跨会员访问。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 6.1.5 删除会员 AI 聊天会话

- **接口名称与用途**：删除会员 AI 聊天会话
- **HTTP 方法与完整路径**：`DELETE /app-api/ai/chat/conversation/delete`
- **源码定位**：`AppAiChatConversationController#delete`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/app/chat/AppAiChatConversationController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /app-api/ai/chat/conversation/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：会员端（C端）AI 会话管理：严格以登录态 `getLoginUserId()` + `ownerUserType=MEMBER` 隔离数据，禁止跨会员访问。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

### 6.2 AppAiChatMessageController（会员端 - AI 聊天消息）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/app/chat/AppAiChatMessageController.java` ｜ 接口数：**3**

#### 6.2.1 发送会员 AI 聊天消息

- **接口名称与用途**：发送会员 AI 聊天消息
- **HTTP 方法与完整路径**：`POST /app-api/ai/chat/message/send`
- **源码定位**：`AppAiChatMessageController#sendMessage`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/app/chat/AppAiChatMessageController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `conversationId` | Body | `Long` | 是 | @NotNull | 会话编号 |
| `content` | Body | `String` | 否 | 无 | 业务字段 `content` [待补充业务语义] |
| `useContext` | Body | `Boolean` | 否 | 无 | 业务字段 `useContext` [待补充业务语义] |
| `useSearch` | Body | `Boolean` | 否 | 无 | 业务字段 `useSearch` [待补充业务语义] |
| `debugMode` | Body | `Boolean` | 否 | 无 | 业务字段 `debugMode` [待补充业务语义] |
| `attachmentUrls` | Body | `List<String>` | 否 | @Size(max = 3, message = "最多上传 3 个附件") | 业务字段 `attachmentUrls` [待补充业务语义] |
| `toolIntent` | Body | `String` | 否 | 无 | 业务字段 `toolIntent` [待补充业务语义] |
| `intentRequestId` | Body | `UUID` | 否 | 无 | 关联对象编号 `intentRequestId` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<AppAiChatMessageSendRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AppAiChatMessageSendRespVO` | 返回对象 |
| `data.eventType` | `String` | CPX 事件类型（常量 `CpxTaskConstants`: `IMPRESSION`/`CLICK`/`LEAD`/`ACTION`/`ORDER`/`IMPORT`/`ADJUST`） |
| `data.requestId` | `String` | 关联对象编号 `requestId` [待补充业务语义] |
| `data.stage` | `String` | 业务字段 `stage` [待补充业务语义] |
| `data.completedItems` | `Integer` | 业务字段 `completedItems` [待补充业务语义] |
| `data.totalItems` | `Integer` | 业务字段 `totalItems` [待补充业务语义] |
| `data.elapsedMs` | `Long` | 业务字段 `elapsedMs` [待补充业务语义] |
| `data.degraded` | `Boolean` | 业务字段 `degraded` [待补充业务语义] |
| `data.message` | `String` | 业务字段 `message` [待补充业务语义] |
| `data.taskId` | `String` | 任务编号 |
| `data.toolExecution` | `ToolExecution` | 业务字段 `toolExecution` [待补充业务语义] |
| `data.toolExecution.executionId` | `String` | 关联对象编号 `executionId` [待补充业务语义] |
| `data.toolExecution.toolName` | `String` | 业务字段 `toolName` [待补充业务语义] |
| `data.toolExecution.intent` | `String` | 业务字段 `intent` [待补充业务语义] |
| `data.toolExecution.label` | `String` | 业务字段 `label` [待补充业务语义] |
| `data.toolExecution.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.toolExecution.message` | `String` | 业务字段 `message` [待补充业务语义] |
| `data.toolExecution.source` | `String` | 业务字段 `source` [待补充业务语义] |
| `data.toolExecution.mcpClientName` | `String` | 业务字段 `mcpClientName` [待补充业务语义] |
| `data.toolExecution.skillCode` | `String` | 业务字段 `skillCode` [待补充业务语义] |
| `data.toolExecution.skillVersion` | `Integer` | 业务字段 `skillVersion` [待补充业务语义] |
| `data.usage` | `ModelUsage` | 业务字段 `usage` [待补充业务语义] |
| `data.usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data.usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data.usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data.usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data.usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data.modelTrace` | `ModelDebugTrace` | 业务字段 `modelTrace` [待补充业务语义] |
| `data.modelTrace.traceId` | `String` | 关联对象编号 `traceId` [待补充业务语义] |
| `data.modelTrace.round` | `Integer` | 业务字段 `round` [待补充业务语义] |
| `data.modelTrace.model` | `String` | 业务字段 `model` [待补充业务语义] |
| `data.modelTrace.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.modelTrace.durationMs` | `Long` | 业务字段 `durationMs` [待补充业务语义] |
| `data.modelTrace.input` | `List<ModelDebugMessage>` | 业务字段 `input` [待补充业务语义] |
| `data.modelTrace.output` | `String` | 业务字段 `output` [待补充业务语义] |
| `data.modelTrace.reasoning` | `String` | 业务字段 `reasoning` [待补充业务语义] |
| `data.modelTrace.usage` | `ModelUsage` | 业务字段 `usage` [待补充业务语义] |
| `data.modelTrace.usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data.modelTrace.usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data.modelTrace.usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data.modelTrace.usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data.modelTrace.usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data.send` | `Message` | 业务字段 `send` [待补充业务语义] |
| `data.send.id` | `Long` | 主键编号 |
| `data.send.type` | `String` | 类型 |
| `data.send.content` | `String` | 业务字段 `content` [待补充业务语义] |
| `data.send.reasoningContent` | `String` | 业务字段 `reasoningContent` [待补充业务语义] |
| `data.send.segmentIds` | `List<Long>` | 关联对象编号列表 `segmentIds` [待补充业务语义] |
| `data.send.segments` | `List<AppAiChatMessageRespVO.KnowledgeSegment>` | 业务字段 `segments` [待补充业务语义] |
| `data.send.segments[].id` | `Long` | 主键编号 |
| `data.send.segments[].content` | `String` | 业务字段 `content` [待补充业务语义] |
| `data.send.segments[].documentId` | `Long` | 文档编号 |
| `data.send.segments[].documentName` | `String` | 业务字段 `documentName` [待补充业务语义] |
| `data.send.webSearchPages` | `List<AiWebSearchResponse.WebPage>` | 业务字段 `webSearchPages` [待补充业务语义] |
| `data.send.webSearchPages[].name` | `String` | 名称 例如说：搜狐网 |
| `data.send.webSearchPages[].icon` | `String` | 图标 |
| `data.send.webSearchPages[].title` | `String` | 标题 例如说：186页\|阿里巴巴：2024年环境、社会和治理（ESG）报告 |
| `data.send.webSearchPages[].url` | `String` | URL 例如说：https://m.sohu.com/a/815036254_121819701/?pvid=000115_3w_a |
| `data.send.webSearchPages[].snippet` | `String` | 内容的简短描述 |
| `data.send.webSearchPages[].summary` | `String` | 内容的文本摘要 |
| `data.send.blocks` | `List<java.util.Map<String, Object>>` | 业务字段 `blocks` [待补充业务语义] |
| `data.send.usage` | `ModelUsage` | 业务字段 `usage` [待补充业务语义] |
| `data.send.usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data.send.usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data.send.usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data.send.usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data.send.usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data.send.createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
| `data.receive` | `Message` | 业务字段 `receive` [待补充业务语义] |
| `data.receive.id` | `Long` | 主键编号 |
| `data.receive.type` | `String` | 类型 |
| `data.receive.content` | `String` | 业务字段 `content` [待补充业务语义] |
| `data.receive.reasoningContent` | `String` | 业务字段 `reasoningContent` [待补充业务语义] |
| `data.receive.segmentIds` | `List<Long>` | 关联对象编号列表 `segmentIds` [待补充业务语义] |
| `data.receive.segments` | `List<AppAiChatMessageRespVO.KnowledgeSegment>` | 业务字段 `segments` [待补充业务语义] |
| `data.receive.segments[].id` | `Long` | 主键编号 |
| `data.receive.segments[].content` | `String` | 业务字段 `content` [待补充业务语义] |
| `data.receive.segments[].documentId` | `Long` | 文档编号 |
| `data.receive.segments[].documentName` | `String` | 业务字段 `documentName` [待补充业务语义] |
| `data.receive.webSearchPages` | `List<AiWebSearchResponse.WebPage>` | 业务字段 `webSearchPages` [待补充业务语义] |
| `data.receive.webSearchPages[].name` | `String` | 名称 例如说：搜狐网 |
| `data.receive.webSearchPages[].icon` | `String` | 图标 |
| `data.receive.webSearchPages[].title` | `String` | 标题 例如说：186页\|阿里巴巴：2024年环境、社会和治理（ESG）报告 |
| `data.receive.webSearchPages[].url` | `String` | URL 例如说：https://m.sohu.com/a/815036254_121819701/?pvid=000115_3w_a |
| `data.receive.webSearchPages[].snippet` | `String` | 内容的简短描述 |
| `data.receive.webSearchPages[].summary` | `String` | 内容的文本摘要 |
| `data.receive.blocks` | `List<java.util.Map<String, Object>>` | 业务字段 `blocks` [待补充业务语义] |
| `data.receive.usage` | `ModelUsage` | 业务字段 `usage` [待补充业务语义] |
| `data.receive.usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data.receive.usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data.receive.usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data.receive.usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data.receive.usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data.receive.createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```json
{
  "conversationId": 1001,
  "content": "帮我找一款 200 元以内高返利无线耳机",
  "useContext": true,
  "useSearch": true,
  "debugMode": true,
  "attachmentUrls": [
    "https://s.click.taobao.com/demo123"
  ],
  "toolIntent": "example",
  "intentRequestId": "550e8400-e29b-41d4-a716-446655440000"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "eventType": "CLICK",
    "requestId": "example",
    "stage": "example",
    "completedItems": 1,
    "totalItems": 1,
    "elapsedMs": 100,
    "degraded": false,
    "message": "example",
    "taskId": "example",
    "toolExecution": {
      "executionId": "example",
      "toolName": "示例名称",
      "intent": "example",
      "label": "example",
      "status": "SUCCESS",
      "message": "example",
      "source": "example",
      "mcpClientName": "示例名称",
      "skillCode": "DEMO_CODE",
      "skillVersion": 1
    },
    "usage": {
      "promptTokens": 1,
      "completionTokens": 1,
      "totalTokens": 1,
      "cacheReadInputTokens": 100,
      "cacheWriteInputTokens": 100
    },
    "modelTrace": {
      "traceId": "example",
      "round": 1,
      "model": "example",
      "status": "SUCCESS",
      "durationMs": 100,
      "input": [
        null
      ],
      "output": "example",
      "reasoning": "example",
      "usage": {
        "promptTokens": 1,
        "completionTokens": 1,
        "totalTokens": 1,
        "cacheReadInputTokens": 100,
        "cacheWriteInputTokens": 100
      }
    },
    "send": {
      "id": 1001,
      "type": "example",
      "content": "帮我找一款 200 元以内高返利无线耳机",
      "reasoningContent": "帮我找一款 200 元以内高返利无线耳机",
      "segmentIds": [
        1001
      ],
      "segments": [
        {
          "id": 1001,
          "content": "帮我找一款 200 元以内高返利无线耳机",
          "documentId": 1001,
          "documentName": "示例名称"
        }
      ],
      "webSearchPages": [
        {
          "name": "示例名称",
          "icon": "example",
          "title": "示例名称",
          "url": "https://s.click.taobao.com/demo123",
          "snippet": "example",
          "summary": "example"
        }
      ],
      "blocks": [
        null
      ],
      "usage": {
        "promptTokens": 1,
        "completionTokens": 1,
        "totalTokens": 1,
        "cacheReadInputTokens": 100,
        "cacheWriteInputTokens": 100
      },
      "createTime": 1764576000000
    },
    "receive": {
      "id": 1001,
      "type": "example",
      "content": "帮我找一款 200 元以内高返利无线耳机",
      "reasoningContent": "帮我找一款 200 元以内高返利无线耳机",
      "segmentIds": [
        1001
      ],
      "segments": [
        {
          "id": 1001,
          "content": "帮我找一款 200 元以内高返利无线耳机",
          "documentId": 1001,
          "documentName": "示例名称"
        }
      ],
      "webSearchPages": [
        {
          "name": "示例名称",
          "icon": "example",
          "title": "示例名称",
          "url": "https://s.click.taobao.com/demo123",
          "snippet": "example",
          "summary": "example"
        }
      ],
      "blocks": [
        null
      ],
      "usage": {
        "promptTokens": 1,
        "completionTokens": 1,
        "totalTokens": 1,
        "cacheReadInputTokens": 100,
        "cacheWriteInputTokens": 100
      },
      "createTime": 1764576000000
    }
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：会员端（C端）AI 对话消息接口：强制关闭 `debugMode`（绝不向会员暴露 Prompt 或 `MODEL_TRACE`）；流式 `/send-stream` 采用统一 SSE 事件协议；严格遵循 AI 对话零资产变更红线。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 6.2.2 流式发送会员 AI 聊天消息

- **接口名称与用途**：流式发送会员 AI 聊天消息
- **HTTP 方法与完整路径**：`POST /app-api/ai/chat/message/send-stream`
- **源码定位**：`AppAiChatMessageController#sendChatMessageStream`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/app/chat/AppAiChatMessageController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `conversationId` | Body | `Long` | 是 | @NotNull | 会话编号 |
| `content` | Body | `String` | 否 | 无 | 业务字段 `content` [待补充业务语义] |
| `useContext` | Body | `Boolean` | 否 | 无 | 业务字段 `useContext` [待补充业务语义] |
| `useSearch` | Body | `Boolean` | 否 | 无 | 业务字段 `useSearch` [待补充业务语义] |
| `debugMode` | Body | `Boolean` | 否 | 无 | 业务字段 `debugMode` [待补充业务语义] |
| `attachmentUrls` | Body | `List<String>` | 否 | @Size(max = 3, message = "最多上传 3 个附件") | 业务字段 `attachmentUrls` [待补充业务语义] |
| `toolIntent` | Body | `String` | 否 | 无 | 业务字段 `toolIntent` [待补充业务语义] |
| `intentRequestId` | Body | `UUID` | 否 | 无 | 关联对象编号 `intentRequestId` [待补充业务语义] |
- **响应体结构表**：SSE 流式响应：`Content-Type: text/event-stream`，每帧 `data:` 为 JSON 序列化的 `CommonResult<T>`（含 `TASK_ACCEPTED`/`TASK_PROGRESS`/`TASK_DEGRADED`/`TOOL_STARTED`/`TOOL_CONFIRM_REQUIRED`/`TOOL_SUCCEEDED`/`TOOL_FAILED`/`MESSAGE_DELTA`/`MESSAGE_COMPLETE`/`MODEL_TRACE`(仅管理端)/`TASK_COMPLETE` 事件帧）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AppAiChatMessageSendRespVO` | 返回对象 |
| `data.eventType` | `String` | CPX 事件类型（常量 `CpxTaskConstants`: `IMPRESSION`/`CLICK`/`LEAD`/`ACTION`/`ORDER`/`IMPORT`/`ADJUST`） |
| `data.requestId` | `String` | 关联对象编号 `requestId` [待补充业务语义] |
| `data.stage` | `String` | 业务字段 `stage` [待补充业务语义] |
| `data.completedItems` | `Integer` | 业务字段 `completedItems` [待补充业务语义] |
| `data.totalItems` | `Integer` | 业务字段 `totalItems` [待补充业务语义] |
| `data.elapsedMs` | `Long` | 业务字段 `elapsedMs` [待补充业务语义] |
| `data.degraded` | `Boolean` | 业务字段 `degraded` [待补充业务语义] |
| `data.message` | `String` | 业务字段 `message` [待补充业务语义] |
| `data.taskId` | `String` | 任务编号 |
| `data.toolExecution` | `ToolExecution` | 业务字段 `toolExecution` [待补充业务语义] |
| `data.toolExecution.executionId` | `String` | 关联对象编号 `executionId` [待补充业务语义] |
| `data.toolExecution.toolName` | `String` | 业务字段 `toolName` [待补充业务语义] |
| `data.toolExecution.intent` | `String` | 业务字段 `intent` [待补充业务语义] |
| `data.toolExecution.label` | `String` | 业务字段 `label` [待补充业务语义] |
| `data.toolExecution.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.toolExecution.message` | `String` | 业务字段 `message` [待补充业务语义] |
| `data.toolExecution.source` | `String` | 业务字段 `source` [待补充业务语义] |
| `data.toolExecution.mcpClientName` | `String` | 业务字段 `mcpClientName` [待补充业务语义] |
| `data.toolExecution.skillCode` | `String` | 业务字段 `skillCode` [待补充业务语义] |
| `data.toolExecution.skillVersion` | `Integer` | 业务字段 `skillVersion` [待补充业务语义] |
| `data.usage` | `ModelUsage` | 业务字段 `usage` [待补充业务语义] |
| `data.usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data.usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data.usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data.usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data.usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data.modelTrace` | `ModelDebugTrace` | 业务字段 `modelTrace` [待补充业务语义] |
| `data.modelTrace.traceId` | `String` | 关联对象编号 `traceId` [待补充业务语义] |
| `data.modelTrace.round` | `Integer` | 业务字段 `round` [待补充业务语义] |
| `data.modelTrace.model` | `String` | 业务字段 `model` [待补充业务语义] |
| `data.modelTrace.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.modelTrace.durationMs` | `Long` | 业务字段 `durationMs` [待补充业务语义] |
| `data.modelTrace.input` | `List<ModelDebugMessage>` | 业务字段 `input` [待补充业务语义] |
| `data.modelTrace.output` | `String` | 业务字段 `output` [待补充业务语义] |
| `data.modelTrace.reasoning` | `String` | 业务字段 `reasoning` [待补充业务语义] |
| `data.modelTrace.usage` | `ModelUsage` | 业务字段 `usage` [待补充业务语义] |
| `data.modelTrace.usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data.modelTrace.usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data.modelTrace.usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data.modelTrace.usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data.modelTrace.usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data.send` | `Message` | 业务字段 `send` [待补充业务语义] |
| `data.send.id` | `Long` | 主键编号 |
| `data.send.type` | `String` | 类型 |
| `data.send.content` | `String` | 业务字段 `content` [待补充业务语义] |
| `data.send.reasoningContent` | `String` | 业务字段 `reasoningContent` [待补充业务语义] |
| `data.send.segmentIds` | `List<Long>` | 关联对象编号列表 `segmentIds` [待补充业务语义] |
| `data.send.segments` | `List<AppAiChatMessageRespVO.KnowledgeSegment>` | 业务字段 `segments` [待补充业务语义] |
| `data.send.segments[].id` | `Long` | 主键编号 |
| `data.send.segments[].content` | `String` | 业务字段 `content` [待补充业务语义] |
| `data.send.segments[].documentId` | `Long` | 文档编号 |
| `data.send.segments[].documentName` | `String` | 业务字段 `documentName` [待补充业务语义] |
| `data.send.webSearchPages` | `List<AiWebSearchResponse.WebPage>` | 业务字段 `webSearchPages` [待补充业务语义] |
| `data.send.webSearchPages[].name` | `String` | 名称 例如说：搜狐网 |
| `data.send.webSearchPages[].icon` | `String` | 图标 |
| `data.send.webSearchPages[].title` | `String` | 标题 例如说：186页\|阿里巴巴：2024年环境、社会和治理（ESG）报告 |
| `data.send.webSearchPages[].url` | `String` | URL 例如说：https://m.sohu.com/a/815036254_121819701/?pvid=000115_3w_a |
| `data.send.webSearchPages[].snippet` | `String` | 内容的简短描述 |
| `data.send.webSearchPages[].summary` | `String` | 内容的文本摘要 |
| `data.send.blocks` | `List<java.util.Map<String, Object>>` | 业务字段 `blocks` [待补充业务语义] |
| `data.send.usage` | `ModelUsage` | 业务字段 `usage` [待补充业务语义] |
| `data.send.usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data.send.usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data.send.usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data.send.usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data.send.usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data.send.createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
| `data.receive` | `Message` | 业务字段 `receive` [待补充业务语义] |
| `data.receive.id` | `Long` | 主键编号 |
| `data.receive.type` | `String` | 类型 |
| `data.receive.content` | `String` | 业务字段 `content` [待补充业务语义] |
| `data.receive.reasoningContent` | `String` | 业务字段 `reasoningContent` [待补充业务语义] |
| `data.receive.segmentIds` | `List<Long>` | 关联对象编号列表 `segmentIds` [待补充业务语义] |
| `data.receive.segments` | `List<AppAiChatMessageRespVO.KnowledgeSegment>` | 业务字段 `segments` [待补充业务语义] |
| `data.receive.segments[].id` | `Long` | 主键编号 |
| `data.receive.segments[].content` | `String` | 业务字段 `content` [待补充业务语义] |
| `data.receive.segments[].documentId` | `Long` | 文档编号 |
| `data.receive.segments[].documentName` | `String` | 业务字段 `documentName` [待补充业务语义] |
| `data.receive.webSearchPages` | `List<AiWebSearchResponse.WebPage>` | 业务字段 `webSearchPages` [待补充业务语义] |
| `data.receive.webSearchPages[].name` | `String` | 名称 例如说：搜狐网 |
| `data.receive.webSearchPages[].icon` | `String` | 图标 |
| `data.receive.webSearchPages[].title` | `String` | 标题 例如说：186页\|阿里巴巴：2024年环境、社会和治理（ESG）报告 |
| `data.receive.webSearchPages[].url` | `String` | URL 例如说：https://m.sohu.com/a/815036254_121819701/?pvid=000115_3w_a |
| `data.receive.webSearchPages[].snippet` | `String` | 内容的简短描述 |
| `data.receive.webSearchPages[].summary` | `String` | 内容的文本摘要 |
| `data.receive.blocks` | `List<java.util.Map<String, Object>>` | 业务字段 `blocks` [待补充业务语义] |
| `data.receive.usage` | `ModelUsage` | 业务字段 `usage` [待补充业务语义] |
| `data.receive.usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data.receive.usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data.receive.usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data.receive.usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data.receive.usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data.receive.createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```json
{
  "conversationId": 1001,
  "content": "帮我找一款 200 元以内高返利无线耳机",
  "useContext": true,
  "useSearch": true,
  "debugMode": true,
  "attachmentUrls": [
    "https://s.click.taobao.com/demo123"
  ],
  "toolIntent": "example",
  "intentRequestId": "550e8400-e29b-41d4-a716-446655440000"
}
```

```text
data: {"code": 0, "msg": "", "data": {"eventType": "TASK_ACCEPTED", "requestId": "req-20261201-001", "stage": "ACCEPTED", "elapsedMs": 0, "message": "已接收请求，正在分析需求"}}

data: {"code": 0, "msg": "", "data": {"eventType": "MESSAGE_DELTA", "requestId": "req-20261201-001", "stage": "GENERATING", "elapsedMs": 420, "receive": {"id": 2002, "type": "assistant", "content": "为您推荐以下高返利商品：", "reasoningContent": ""}}}

data: {"code": 0, "msg": "", "data": {"eventType": "TASK_COMPLETE", "requestId": "req-20261201-001", "stage": "COMPLETE", "completedItems": 2, "totalItems": 2, "elapsedMs": 1280, "message": "回答已完成"}}
```
- **关键业务规则 / 幂等 / 安全备注**：会员端（C端）AI 对话消息接口：强制关闭 `debugMode`（绝不向会员暴露 Prompt 或 `MODEL_TRACE`）；流式 `/send-stream` 采用统一 SSE 事件协议；严格遵循 AI 对话零资产变更红线。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。 流式与中断：客户端主动断开 SSE 连接时触发 `doOnCancel`，已有增量文本会落库保存，无内容则清理空助手消息；异常统一返回错误码 `1040004001`。

#### 6.2.3 获取会员 AI 聊天消息

- **接口名称与用途**：获取会员 AI 聊天消息
- **HTTP 方法与完整路径**：`GET /app-api/ai/chat/message/list`
- **源码定位**：`AppAiChatMessageController#listMessages`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/app/chat/AppAiChatMessageController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `conversationId` | Query | `Long` | 是 | 无 | 会话编号 |
- **响应体结构表**：统一响应包装 `CommonResult<List<AppAiChatMessageRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AppAiChatMessageRespVO>` | 返回列表 |
| `data[].id` | `Long` | 主键编号 |
| `data[].conversationId` | `Long` | 会话编号 |
| `data[].replyId` | `Long` | 关联对象编号 `replyId` [待补充业务语义] |
| `data[].type` | `String` | 类型 |
| `data[].roleId` | `Long` | 聊天角色编号 |
| `data[].model` | `String` | 业务字段 `model` [待补充业务语义] |
| `data[].modelId` | `Long` | 模型编号 |
| `data[].content` | `String` | 业务字段 `content` [待补充业务语义] |
| `data[].reasoningContent` | `String` | 业务字段 `reasoningContent` [待补充业务语义] |
| `data[].useContext` | `Boolean` | 业务字段 `useContext` [待补充业务语义] |
| `data[].segmentIds` | `List<Long>` | 关联对象编号列表 `segmentIds` [待补充业务语义] |
| `data[].segments` | `List<KnowledgeSegment>` | 业务字段 `segments` [待补充业务语义] |
| `data[].segments[].id` | `Long` | 主键编号 |
| `data[].segments[].content` | `String` | 业务字段 `content` [待补充业务语义] |
| `data[].segments[].documentId` | `Long` | 文档编号 |
| `data[].segments[].documentName` | `String` | 业务字段 `documentName` [待补充业务语义] |
| `data[].webSearchPages` | `List<AiWebSearchResponse.WebPage>` | 业务字段 `webSearchPages` [待补充业务语义] |
| `data[].webSearchPages[].name` | `String` | 名称 例如说：搜狐网 |
| `data[].webSearchPages[].icon` | `String` | 图标 |
| `data[].webSearchPages[].title` | `String` | 标题 例如说：186页\|阿里巴巴：2024年环境、社会和治理（ESG）报告 |
| `data[].webSearchPages[].url` | `String` | URL 例如说：https://m.sohu.com/a/815036254_121819701/?pvid=000115_3w_a |
| `data[].webSearchPages[].snippet` | `String` | 内容的简短描述 |
| `data[].webSearchPages[].summary` | `String` | 内容的文本摘要 |
| `data[].attachmentUrls` | `List<String>` | 业务字段 `attachmentUrls` [待补充业务语义] |
| `data[].blocks` | `List<java.util.Map<String, Object>>` | 业务字段 `blocks` [待补充业务语义] |
| `data[].usage` | `ModelUsage` | 业务字段 `usage` [待补充业务语义] |
| `data[].usage.promptTokens` | `Integer` | 业务字段 `promptTokens` [待补充业务语义] |
| `data[].usage.completionTokens` | `Integer` | 业务字段 `completionTokens` [待补充业务语义] |
| `data[].usage.totalTokens` | `Integer` | 业务字段 `totalTokens` [待补充业务语义] |
| `data[].usage.cacheReadInputTokens` | `Long` | 业务字段 `cacheReadInputTokens` [待补充业务语义] |
| `data[].usage.cacheWriteInputTokens` | `Long` | 业务字段 `cacheWriteInputTokens` [待补充业务语义] |
| `data[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
| `data[].roleName` | `String` | 业务字段 `roleName` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/ai/chat/message/list?conversationId=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1001,
      "conversationId": 1001,
      "replyId": 1001,
      "type": "example",
      "roleId": 1001,
      "model": "example",
      "modelId": 1001,
      "content": "帮我找一款 200 元以内高返利无线耳机",
      "reasoningContent": "帮我找一款 200 元以内高返利无线耳机",
      "useContext": true,
      "segmentIds": [
        1001
      ],
      "segments": [
        {
          "id": 1001,
          "content": "帮我找一款 200 元以内高返利无线耳机",
          "documentId": 1001,
          "documentName": "示例名称"
        }
      ],
      "webSearchPages": [
        {
          "name": "示例名称",
          "icon": "example",
          "title": "示例名称",
          "url": "https://s.click.taobao.com/demo123",
          "snippet": "example",
          "summary": "example"
        }
      ],
      "attachmentUrls": [
        "https://s.click.taobao.com/demo123"
      ],
      "blocks": [
        null
      ],
      "usage": {
        "promptTokens": 1,
        "completionTokens": 1,
        "totalTokens": 1,
        "cacheReadInputTokens": 100,
        "cacheWriteInputTokens": 100
      },
      "createTime": 1764576000000,
      "roleName": "示例名称"
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：会员端（C端）AI 对话消息接口：强制关闭 `debugMode`（绝不向会员暴露 Prompt 或 `MODEL_TRACE`）；流式 `/send-stream` 采用统一 SSE 事件协议；严格遵循 AI 对话零资产变更红线。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

### 6.3 AppAiChatRoleController（会员端 - AI 聊天角色）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/app/chat/AppAiChatRoleController.java` ｜ 接口数：**1**

#### 6.3.1 获取会员可用 AI 聊天角色

- **接口名称与用途**：获取会员可用 AI 聊天角色
- **HTTP 方法与完整路径**：`GET /app-api/ai/chat/role/simple-list`
- **源码定位**：`AppAiChatRoleController#getRoleSimpleList`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/app/chat/AppAiChatRoleController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<AppAiChatRoleSimpleRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AppAiChatRoleSimpleRespVO>` | 返回列表 |
| `data[].id` | `Long` | 主键编号 |
| `data[].name` | `String` | 名称 |
| `data[].avatar` | `String` | 业务字段 `avatar` [待补充业务语义] |
| `data[].category` | `String` | 业务字段 `category` [待补充业务语义] |
| `data[].description` | `String` | 业务字段 `description` [待补充业务语义] |
| `data[].modelId` | `Long` | 模型编号 |
| `data[].presetCode` | `String` | 业务字段 `presetCode` [待补充业务语义] |
| `data[].roleType` | `String` | 业务字段 `roleType` [待补充业务语义] |
| `data[].audience` | `String` | 业务字段 `audience` [待补充业务语义] |
| `data[].channelScope` | `String` | 业务字段 `channelScope` [待补充业务语义] |
| `data[].riskLevel` | `String` | 业务字段 `riskLevel` [待补充业务语义] |
| `data[].version` | `Integer` | 业务字段 `version` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/ai/chat/role/simple-list
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1001,
      "name": "示例名称",
      "avatar": "example",
      "category": "example",
      "description": "example",
      "modelId": 1001,
      "presetCode": "DEMO_CODE",
      "roleType": "example",
      "audience": "example",
      "channelScope": "example",
      "riskLevel": "example",
      "version": 1
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：仅返回开放给会员端使用的已发布聊天角色列表。

### 6.4 AppAiChatVoiceController（会员端 - AI 语音）

> 源码文件：`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/app/chat/AppAiChatVoiceController.java` ｜ 接口数：**2**

#### 6.4.1 提交会员 AI 语音转写任务

- **接口名称与用途**：提交会员 AI 语音转写任务
- **HTTP 方法与完整路径**：`POST /app-api/ai/chat/voice/transcribe`
- **源码定位**：`AppAiChatVoiceController#transcribe`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/app/chat/AppAiChatVoiceController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `audioUrl` | Body | `String` | 是 | @NotBlank, @Size(max = 2048) | 业务字段 `audioUrl` [待补充业务语义] |
| `format` | Body | `String` | 是 | @NotBlank | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `durationMs` | Body | `Long` | 否 | @PositiveOrZero | 业务字段 `durationMs` [待补充业务语义] |
| `language` | Body | `String` | 否 | 无 | 业务字段 `language` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<AppAiChatVoiceTranscribeRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AppAiChatVoiceTranscribeRespVO` | 返回对象 |
| `data.requestId` | `String` | 关联对象编号 `requestId` [待补充业务语义] |
| `data.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.text` | `String` | 业务字段 `text` [待补充业务语义] |
| `data.errorMessage` | `String` | 业务字段 `errorMessage` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "audioUrl": "https://s.click.taobao.com/demo123",
  "format": "example",
  "durationMs": 100,
  "language": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "requestId": "example",
    "status": "SUCCESS",
    "text": "example",
    "errorMessage": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：会员端异步语音转写接口（提交转写任务 + 轮询转写状态），严格绑定当前登录会员身份。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 6.4.2 查询会员 AI 语音转写任务

- **接口名称与用途**：查询会员 AI 语音转写任务
- **HTTP 方法与完整路径**：`GET /app-api/ai/chat/voice/transcribe/status`
- **源码定位**：`AppAiChatVoiceController#status`（`backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/app/chat/AppAiChatVoiceController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `requestId` | Query | `String` | 是 | 无 | 关联对象编号 `requestId` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<AppAiChatVoiceTranscribeRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AppAiChatVoiceTranscribeRespVO` | 返回对象 |
| `data.requestId` | `String` | 关联对象编号 `requestId` [待补充业务语义] |
| `data.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.text` | `String` | 业务字段 `text` [待补充业务语义] |
| `data.errorMessage` | `String` | 业务字段 `errorMessage` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/ai/chat/voice/transcribe/status?requestId=example
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "requestId": "example",
    "status": "SUCCESS",
    "text": "example",
    "errorMessage": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：会员端异步语音转写接口（提交转写任务 + 轮询转写状态），严格绑定当前登录会员身份。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

---

## 附录：未纳入本次会话主文档的非会话 AI 创作模块一览

以下 **14 个 Controller** 属于非会话创作/独立任务模块（短剧、绘图、音乐、视频、思维导图、PPT、写作、OCR、工作流），按范围约定不展开单接口字段，仅列明入口定位供查阅：

| 子模块 | Controller 类 | 源码路径 |
| --- | --- | --- |
| `admin/drama` | `AiDramaAssetController` | `backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/drama/AiDramaAssetController.java` |
| `admin/drama` | `AiDramaCanvasController` | `backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/drama/AiDramaCanvasController.java` |
| `admin/drama` | `AiDramaProjectController` | `backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/drama/AiDramaProjectController.java` |
| `admin/drama` | `AiDramaScriptController` | `backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/drama/AiDramaScriptController.java` |
| `admin/drama` | `AiDramaStoryboardController` | `backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/drama/AiDramaStoryboardController.java` |
| `admin/drama` | `AiDramaTaskController` | `backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/drama/AiDramaTaskController.java` |
| `admin/image` | `AiImageController` | `backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/image/AiImageController.java` |
| `admin/mindmap` | `AiMindMapController` | `backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/mindmap/AiMindMapController.java` |
| `admin/music` | `AiMusicController` | `backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/music/AiMusicController.java` |
| `admin/ocr` | `AiOcrController` | `backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/ocr/AiOcrController.java` |
| `admin/ppt` | `AiPptController` | `backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/ppt/AiPptController.java` |
| `admin/video` | `AiVideoController` | `backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/video/AiVideoController.java` |
| `admin/workflow` | `AiWorkflowController` | `backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/workflow/AiWorkflowController.java` |
| `admin/write` | `AiWriteController` | `backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/controller/admin/write/AiWriteController.java` |
