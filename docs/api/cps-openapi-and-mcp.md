# 第 3 章与第 4 章：CPS 开放平台回调（OpenAPI）与 MCP 工具契约

> 范围：OpenAPI 控制器 **4 个 / 12 个 HTTP 接口** ＋ MCP 工具层 **25 个 Tool**
> 面向 `AgenticTokenHub`、`AgenticAIoT` 等生态微服务间调用、CPX 渠道事件回调、滴滴联盟回调及 AI Agent MCP 接入。
> 全局签名算法、安全头及错误码详见 [总索引 README.md](./README.md)。

---

## 第 3 章：CPS 开放平台与回调接口（OpenAPI）

### 3.0 生态 OpenAPI 签名与安全接入速查

- **适用接口**：`/openapi/cps/rebate/**`、`/openapi/cps/recommend/**`、`/openapi/cpx/**`（均标注 `@PermitAll`，放行登录鉴权后由 `CpsOpenApiSignatureService.verify()` 执行强验签）。
- **必传请求头**：`X-App-Id`、`X-Tenant-Id`（且必须与请求头 `tenant-id` 解析出的 `TenantContextHolder` 一致）、`X-Timestamp`（UTC 秒级时间戳，有效期默认 300s，允许未来时钟偏移 30s）、`X-Nonce`（一次性防重放随机串）、`X-Signature`；涉及资金或事件写操作强烈建议传 `X-Idempotency-Key`。
- **签名原文（Canonical String）**：
  ```text
  METHOD(大写) + "\n" + requestURI + "\n" + X-Timestamp + "\n" + X-Nonce + "\n" + X-Tenant-Id + "\n" + (X-Idempotency-Key 或空串) + "\n" + LowerHex(SHA256(bodyJsonBytes))
  ```
- **签名结果**：`Base64(HMAC-SHA256(appSecret, canonicalString))`。验签失败会写入 `cps_open_api_access_log`（脱敏 Nonce/Signature）。
- **例外说明**：`/openapi/cps/didi/callback/**` 为滴滴联盟第三方回调，标注 `@TenantIgnore`，采用滴滴标准 `App-Key` + `Timestamp` + `Sign` + 原始 JSON 请求体验签，并直接返回 `DidiCallbackResponse`。

### 3.1 OpenApiCpxEventController（OpenAPI - CPX 事件回调）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/openapi/cpx/OpenApiCpxEventController.java` ｜ 接口数：**5**

#### 3.1.1 通用 CPX 事件上报

- **接口名称与用途**：通用 CPX 事件上报
- **HTTP 方法与完整路径**：`POST /openapi/cpx/event`
- **源码定位**：`OpenApiCpxEventController#recordEvent`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/openapi/cpx/OpenApiCpxEventController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`）；须通过 OpenAPI HMAC-SHA256 签名校验（`X-App-Id` / `X-Tenant-Id` / `X-Timestamp` / `X-Nonce` / `X-Signature`）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `X-Idempotency-Key` | Header | `String` | 否 | 无 | 请求头幂等键（防重复提交；若请求体未传 idempotencyKey 时回填） |
| `trackingId` | Body | `String` | 否 | 无 | CPX 跟踪链接归因编号 |
| `taskId` | Body | `Long` | 是 | @NotNull(任务编号不能为空) | 任务编号 |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `promotionMethod` | Body | `String` | 是 | @NotBlank(推广方式不能为空) | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `eventType` | Body | `String` | 否 | 无 | CPX 事件类型（常量 `CpxTaskConstants`: `IMPRESSION`/`CLICK`/`LEAD`/`ACTION`/`ORDER`/`IMPORT`/`ADJUST`） |
| `sourceEventId` | Body | `String` | 是 | @NotBlank(来源事件编号不能为空) | 上游渠道来源事件唯一编号 |
| `idempotencyKey` | Body | `String` | 否 | 无 | 幂等键（防重复提交） |
| `memberId` | Body | `Long` | 否 | 无 | 会员编号 |
| `clientIp` | Body | `String` | 否 | 无 | 客户端 IP 地址 |
| `userAgent` | Body | `String` | 否 | 无 | 客户端 User-Agent |
| `eventTime` | Body | `LocalDateTime` | 否 | 无 | 事件发生时间（`Asia/Shanghai`，默认毫秒时间戳） |
| `rawPayload` | Body | `String` | 否 | 无 | 原始回调/事件报文 JSON |
- **响应体结构表**：统一响应包装 `CommonResult<CpxEventDO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpxEventDO` | 返回对象 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.deleted` | `Boolean` | 是否删除 |
| `data.tenantId` | `Long` | 多租户编号 |
| `data.id` | `Long` | 主键编号 |
| `data.eventId` | `String` | 平台生成的 CPX 事件唯一编号 |
| `data.trackingId` | `String` | CPX 跟踪链接归因编号 |
| `data.taskId` | `Long` | 任务编号 |
| `data.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.promotionMethod` | `String` | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `data.eventType` | `String` | CPX 事件类型（常量 `CpxTaskConstants`: `IMPRESSION`/`CLICK`/`LEAD`/`ACTION`/`ORDER`/`IMPORT`/`ADJUST`） |
| `data.sourceEventId` | `String` | 上游渠道来源事件唯一编号 |
| `data.idempotencyKey` | `String` | 幂等键（防重复提交） |
| `data.memberId` | `Long` | 会员编号 |
| `data.clientIp` | `String` | 客户端 IP 地址 |
| `data.userAgent` | `String` | 客户端 User-Agent |
| `data.eventTime` | `LocalDateTime` | 事件发生时间（`Asia/Shanghai`，默认毫秒时间戳） |
| `data.rawPayload` | `String` | 原始回调/事件报文 JSON |
| `data.validFlag` | `Boolean` | 事件是否有效（风控/反作弊校验标记） |
| `data.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
- **请求 / 响应 JSON 示例**：

```json
{
  "trackingId": "example",
  "taskId": 1001,
  "platformCode": "taobao",
  "promotionMethod": "CPS",
  "eventType": "CLICK",
  "sourceEventId": "example",
  "idempotencyKey": "idem-20261201-0001",
  "memberId": 1001,
  "clientIp": "127.0.0.1",
  "userAgent": "Mozilla/5.0",
  "eventTime": 1764576000000,
  "rawPayload": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "createTime": 1764576000000,
    "updateTime": 1764576000000,
    "creator": "example",
    "updater": "example",
    "deleted": false,
    "tenantId": 1001,
    "id": 1001,
    "eventId": "example",
    "trackingId": "example",
    "taskId": 1001,
    "platformCode": "taobao",
    "promotionMethod": "CPS",
    "eventType": "CLICK",
    "sourceEventId": "example",
    "idempotencyKey": "idem-20261201-0001",
    "memberId": 1001,
    "clientIp": "127.0.0.1",
    "userAgent": "Mozilla/5.0"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：CPX 事件回调开放接口（`@PermitAll`），强制执行 OpenAPI HMAC-SHA256 签名校验；支持通过请求头 `X-Idempotency-Key` 或请求体 `idempotencyKey` 去重。**重要签名注意**：`/impression`、`/click`、`/lead`、`/conversion` 四个接口在验签前会将 `createReqVO.eventType` 设为固定事件类型（`IMPRESSION`/`CLICK`/`LEAD`/`ACTION`），调用方签名前请求体须保持对应 `eventType` 一致。 幂等头：支持请求头 `X-Idempotency-Key` 进行重试幂等控制。

#### 3.1.2 CPM 曝光上报

- **接口名称与用途**：CPM 曝光上报
- **HTTP 方法与完整路径**：`POST /openapi/cpx/impression`
- **源码定位**：`OpenApiCpxEventController#recordImpression`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/openapi/cpx/OpenApiCpxEventController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`）；须通过 OpenAPI HMAC-SHA256 签名校验（`X-App-Id` / `X-Tenant-Id` / `X-Timestamp` / `X-Nonce` / `X-Signature`）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `X-Idempotency-Key` | Header | `String` | 否 | 无 | 请求头幂等键（防重复提交；若请求体未传 idempotencyKey 时回填） |
| `trackingId` | Body | `String` | 否 | 无 | CPX 跟踪链接归因编号 |
| `taskId` | Body | `Long` | 是 | @NotNull(任务编号不能为空) | 任务编号 |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `promotionMethod` | Body | `String` | 是 | @NotBlank(推广方式不能为空) | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `eventType` | Body | `String` | 否 | 无 | CPX 事件类型（常量 `CpxTaskConstants`: `IMPRESSION`/`CLICK`/`LEAD`/`ACTION`/`ORDER`/`IMPORT`/`ADJUST`） |
| `sourceEventId` | Body | `String` | 是 | @NotBlank(来源事件编号不能为空) | 上游渠道来源事件唯一编号 |
| `idempotencyKey` | Body | `String` | 否 | 无 | 幂等键（防重复提交） |
| `memberId` | Body | `Long` | 否 | 无 | 会员编号 |
| `clientIp` | Body | `String` | 否 | 无 | 客户端 IP 地址 |
| `userAgent` | Body | `String` | 否 | 无 | 客户端 User-Agent |
| `eventTime` | Body | `LocalDateTime` | 否 | 无 | 事件发生时间（`Asia/Shanghai`，默认毫秒时间戳） |
| `rawPayload` | Body | `String` | 否 | 无 | 原始回调/事件报文 JSON |
- **响应体结构表**：统一响应包装 `CommonResult<CpxEventDO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpxEventDO` | 返回对象 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.deleted` | `Boolean` | 是否删除 |
| `data.tenantId` | `Long` | 多租户编号 |
| `data.id` | `Long` | 主键编号 |
| `data.eventId` | `String` | 平台生成的 CPX 事件唯一编号 |
| `data.trackingId` | `String` | CPX 跟踪链接归因编号 |
| `data.taskId` | `Long` | 任务编号 |
| `data.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.promotionMethod` | `String` | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `data.eventType` | `String` | CPX 事件类型（常量 `CpxTaskConstants`: `IMPRESSION`/`CLICK`/`LEAD`/`ACTION`/`ORDER`/`IMPORT`/`ADJUST`） |
| `data.sourceEventId` | `String` | 上游渠道来源事件唯一编号 |
| `data.idempotencyKey` | `String` | 幂等键（防重复提交） |
| `data.memberId` | `Long` | 会员编号 |
| `data.clientIp` | `String` | 客户端 IP 地址 |
| `data.userAgent` | `String` | 客户端 User-Agent |
| `data.eventTime` | `LocalDateTime` | 事件发生时间（`Asia/Shanghai`，默认毫秒时间戳） |
| `data.rawPayload` | `String` | 原始回调/事件报文 JSON |
| `data.validFlag` | `Boolean` | 事件是否有效（风控/反作弊校验标记） |
| `data.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
- **请求 / 响应 JSON 示例**：

```json
{
  "trackingId": "example",
  "taskId": 1001,
  "platformCode": "taobao",
  "promotionMethod": "CPS",
  "eventType": "CLICK",
  "sourceEventId": "example",
  "idempotencyKey": "idem-20261201-0001",
  "memberId": 1001,
  "clientIp": "127.0.0.1",
  "userAgent": "Mozilla/5.0",
  "eventTime": 1764576000000,
  "rawPayload": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "createTime": 1764576000000,
    "updateTime": 1764576000000,
    "creator": "example",
    "updater": "example",
    "deleted": false,
    "tenantId": 1001,
    "id": 1001,
    "eventId": "example",
    "trackingId": "example",
    "taskId": 1001,
    "platformCode": "taobao",
    "promotionMethod": "CPS",
    "eventType": "CLICK",
    "sourceEventId": "example",
    "idempotencyKey": "idem-20261201-0001",
    "memberId": 1001,
    "clientIp": "127.0.0.1",
    "userAgent": "Mozilla/5.0"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：CPX 事件回调开放接口（`@PermitAll`），强制执行 OpenAPI HMAC-SHA256 签名校验；支持通过请求头 `X-Idempotency-Key` 或请求体 `idempotencyKey` 去重。**重要签名注意**：`/impression`、`/click`、`/lead`、`/conversion` 四个接口在验签前会将 `createReqVO.eventType` 设为固定事件类型（`IMPRESSION`/`CLICK`/`LEAD`/`ACTION`），调用方签名前请求体须保持对应 `eventType` 一致。 幂等头：支持请求头 `X-Idempotency-Key` 进行重试幂等控制。

#### 3.1.3 CPC/oCPC 点击上报

- **接口名称与用途**：CPC/oCPC 点击上报
- **HTTP 方法与完整路径**：`POST /openapi/cpx/click`
- **源码定位**：`OpenApiCpxEventController#recordClick`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/openapi/cpx/OpenApiCpxEventController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`）；须通过 OpenAPI HMAC-SHA256 签名校验（`X-App-Id` / `X-Tenant-Id` / `X-Timestamp` / `X-Nonce` / `X-Signature`）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `X-Idempotency-Key` | Header | `String` | 否 | 无 | 请求头幂等键（防重复提交；若请求体未传 idempotencyKey 时回填） |
| `trackingId` | Body | `String` | 否 | 无 | CPX 跟踪链接归因编号 |
| `taskId` | Body | `Long` | 是 | @NotNull(任务编号不能为空) | 任务编号 |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `promotionMethod` | Body | `String` | 是 | @NotBlank(推广方式不能为空) | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `eventType` | Body | `String` | 否 | 无 | CPX 事件类型（常量 `CpxTaskConstants`: `IMPRESSION`/`CLICK`/`LEAD`/`ACTION`/`ORDER`/`IMPORT`/`ADJUST`） |
| `sourceEventId` | Body | `String` | 是 | @NotBlank(来源事件编号不能为空) | 上游渠道来源事件唯一编号 |
| `idempotencyKey` | Body | `String` | 否 | 无 | 幂等键（防重复提交） |
| `memberId` | Body | `Long` | 否 | 无 | 会员编号 |
| `clientIp` | Body | `String` | 否 | 无 | 客户端 IP 地址 |
| `userAgent` | Body | `String` | 否 | 无 | 客户端 User-Agent |
| `eventTime` | Body | `LocalDateTime` | 否 | 无 | 事件发生时间（`Asia/Shanghai`，默认毫秒时间戳） |
| `rawPayload` | Body | `String` | 否 | 无 | 原始回调/事件报文 JSON |
- **响应体结构表**：统一响应包装 `CommonResult<CpxEventDO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpxEventDO` | 返回对象 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.deleted` | `Boolean` | 是否删除 |
| `data.tenantId` | `Long` | 多租户编号 |
| `data.id` | `Long` | 主键编号 |
| `data.eventId` | `String` | 平台生成的 CPX 事件唯一编号 |
| `data.trackingId` | `String` | CPX 跟踪链接归因编号 |
| `data.taskId` | `Long` | 任务编号 |
| `data.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.promotionMethod` | `String` | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `data.eventType` | `String` | CPX 事件类型（常量 `CpxTaskConstants`: `IMPRESSION`/`CLICK`/`LEAD`/`ACTION`/`ORDER`/`IMPORT`/`ADJUST`） |
| `data.sourceEventId` | `String` | 上游渠道来源事件唯一编号 |
| `data.idempotencyKey` | `String` | 幂等键（防重复提交） |
| `data.memberId` | `Long` | 会员编号 |
| `data.clientIp` | `String` | 客户端 IP 地址 |
| `data.userAgent` | `String` | 客户端 User-Agent |
| `data.eventTime` | `LocalDateTime` | 事件发生时间（`Asia/Shanghai`，默认毫秒时间戳） |
| `data.rawPayload` | `String` | 原始回调/事件报文 JSON |
| `data.validFlag` | `Boolean` | 事件是否有效（风控/反作弊校验标记） |
| `data.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
- **请求 / 响应 JSON 示例**：

```json
{
  "trackingId": "example",
  "taskId": 1001,
  "platformCode": "taobao",
  "promotionMethod": "CPS",
  "eventType": "CLICK",
  "sourceEventId": "example",
  "idempotencyKey": "idem-20261201-0001",
  "memberId": 1001,
  "clientIp": "127.0.0.1",
  "userAgent": "Mozilla/5.0",
  "eventTime": 1764576000000,
  "rawPayload": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "createTime": 1764576000000,
    "updateTime": 1764576000000,
    "creator": "example",
    "updater": "example",
    "deleted": false,
    "tenantId": 1001,
    "id": 1001,
    "eventId": "example",
    "trackingId": "example",
    "taskId": 1001,
    "platformCode": "taobao",
    "promotionMethod": "CPS",
    "eventType": "CLICK",
    "sourceEventId": "example",
    "idempotencyKey": "idem-20261201-0001",
    "memberId": 1001,
    "clientIp": "127.0.0.1",
    "userAgent": "Mozilla/5.0"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：CPX 事件回调开放接口（`@PermitAll`），强制执行 OpenAPI HMAC-SHA256 签名校验；支持通过请求头 `X-Idempotency-Key` 或请求体 `idempotencyKey` 去重。**重要签名注意**：`/impression`、`/click`、`/lead`、`/conversion` 四个接口在验签前会将 `createReqVO.eventType` 设为固定事件类型（`IMPRESSION`/`CLICK`/`LEAD`/`ACTION`），调用方签名前请求体须保持对应 `eventType` 一致。 幂等头：支持请求头 `X-Idempotency-Key` 进行重试幂等控制。

#### 3.1.4 CPL 线索上报

- **接口名称与用途**：CPL 线索上报
- **HTTP 方法与完整路径**：`POST /openapi/cpx/lead`
- **源码定位**：`OpenApiCpxEventController#recordLead`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/openapi/cpx/OpenApiCpxEventController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`）；须通过 OpenAPI HMAC-SHA256 签名校验（`X-App-Id` / `X-Tenant-Id` / `X-Timestamp` / `X-Nonce` / `X-Signature`）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `X-Idempotency-Key` | Header | `String` | 否 | 无 | 请求头幂等键（防重复提交；若请求体未传 idempotencyKey 时回填） |
| `trackingId` | Body | `String` | 否 | 无 | CPX 跟踪链接归因编号 |
| `taskId` | Body | `Long` | 是 | @NotNull(任务编号不能为空) | 任务编号 |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `promotionMethod` | Body | `String` | 是 | @NotBlank(推广方式不能为空) | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `eventType` | Body | `String` | 否 | 无 | CPX 事件类型（常量 `CpxTaskConstants`: `IMPRESSION`/`CLICK`/`LEAD`/`ACTION`/`ORDER`/`IMPORT`/`ADJUST`） |
| `sourceEventId` | Body | `String` | 是 | @NotBlank(来源事件编号不能为空) | 上游渠道来源事件唯一编号 |
| `idempotencyKey` | Body | `String` | 否 | 无 | 幂等键（防重复提交） |
| `memberId` | Body | `Long` | 否 | 无 | 会员编号 |
| `clientIp` | Body | `String` | 否 | 无 | 客户端 IP 地址 |
| `userAgent` | Body | `String` | 否 | 无 | 客户端 User-Agent |
| `eventTime` | Body | `LocalDateTime` | 否 | 无 | 事件发生时间（`Asia/Shanghai`，默认毫秒时间戳） |
| `rawPayload` | Body | `String` | 否 | 无 | 原始回调/事件报文 JSON |
- **响应体结构表**：统一响应包装 `CommonResult<CpxEventDO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpxEventDO` | 返回对象 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.deleted` | `Boolean` | 是否删除 |
| `data.tenantId` | `Long` | 多租户编号 |
| `data.id` | `Long` | 主键编号 |
| `data.eventId` | `String` | 平台生成的 CPX 事件唯一编号 |
| `data.trackingId` | `String` | CPX 跟踪链接归因编号 |
| `data.taskId` | `Long` | 任务编号 |
| `data.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.promotionMethod` | `String` | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `data.eventType` | `String` | CPX 事件类型（常量 `CpxTaskConstants`: `IMPRESSION`/`CLICK`/`LEAD`/`ACTION`/`ORDER`/`IMPORT`/`ADJUST`） |
| `data.sourceEventId` | `String` | 上游渠道来源事件唯一编号 |
| `data.idempotencyKey` | `String` | 幂等键（防重复提交） |
| `data.memberId` | `Long` | 会员编号 |
| `data.clientIp` | `String` | 客户端 IP 地址 |
| `data.userAgent` | `String` | 客户端 User-Agent |
| `data.eventTime` | `LocalDateTime` | 事件发生时间（`Asia/Shanghai`，默认毫秒时间戳） |
| `data.rawPayload` | `String` | 原始回调/事件报文 JSON |
| `data.validFlag` | `Boolean` | 事件是否有效（风控/反作弊校验标记） |
| `data.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
- **请求 / 响应 JSON 示例**：

```json
{
  "trackingId": "example",
  "taskId": 1001,
  "platformCode": "taobao",
  "promotionMethod": "CPS",
  "eventType": "CLICK",
  "sourceEventId": "example",
  "idempotencyKey": "idem-20261201-0001",
  "memberId": 1001,
  "clientIp": "127.0.0.1",
  "userAgent": "Mozilla/5.0",
  "eventTime": 1764576000000,
  "rawPayload": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "createTime": 1764576000000,
    "updateTime": 1764576000000,
    "creator": "example",
    "updater": "example",
    "deleted": false,
    "tenantId": 1001,
    "id": 1001,
    "eventId": "example",
    "trackingId": "example",
    "taskId": 1001,
    "platformCode": "taobao",
    "promotionMethod": "CPS",
    "eventType": "CLICK",
    "sourceEventId": "example",
    "idempotencyKey": "idem-20261201-0001",
    "memberId": 1001,
    "clientIp": "127.0.0.1",
    "userAgent": "Mozilla/5.0"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：CPX 事件回调开放接口（`@PermitAll`），强制执行 OpenAPI HMAC-SHA256 签名校验；支持通过请求头 `X-Idempotency-Key` 或请求体 `idempotencyKey` 去重。**重要签名注意**：`/impression`、`/click`、`/lead`、`/conversion` 四个接口在验签前会将 `createReqVO.eventType` 设为固定事件类型（`IMPRESSION`/`CLICK`/`LEAD`/`ACTION`），调用方签名前请求体须保持对应 `eventType` 一致。 幂等头：支持请求头 `X-Idempotency-Key` 进行重试幂等控制。

#### 3.1.5 CPA/oCPA 转化动作回调

- **接口名称与用途**：CPA/oCPA 转化动作回调
- **HTTP 方法与完整路径**：`POST /openapi/cpx/conversion`
- **源码定位**：`OpenApiCpxEventController#recordConversion`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/openapi/cpx/OpenApiCpxEventController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`）；须通过 OpenAPI HMAC-SHA256 签名校验（`X-App-Id` / `X-Tenant-Id` / `X-Timestamp` / `X-Nonce` / `X-Signature`）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `X-Idempotency-Key` | Header | `String` | 否 | 无 | 请求头幂等键（防重复提交；若请求体未传 idempotencyKey 时回填） |
| `trackingId` | Body | `String` | 否 | 无 | CPX 跟踪链接归因编号 |
| `taskId` | Body | `Long` | 是 | @NotNull(任务编号不能为空) | 任务编号 |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `promotionMethod` | Body | `String` | 是 | @NotBlank(推广方式不能为空) | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `eventType` | Body | `String` | 否 | 无 | CPX 事件类型（常量 `CpxTaskConstants`: `IMPRESSION`/`CLICK`/`LEAD`/`ACTION`/`ORDER`/`IMPORT`/`ADJUST`） |
| `sourceEventId` | Body | `String` | 是 | @NotBlank(来源事件编号不能为空) | 上游渠道来源事件唯一编号 |
| `idempotencyKey` | Body | `String` | 否 | 无 | 幂等键（防重复提交） |
| `memberId` | Body | `Long` | 否 | 无 | 会员编号 |
| `clientIp` | Body | `String` | 否 | 无 | 客户端 IP 地址 |
| `userAgent` | Body | `String` | 否 | 无 | 客户端 User-Agent |
| `eventTime` | Body | `LocalDateTime` | 否 | 无 | 事件发生时间（`Asia/Shanghai`，默认毫秒时间戳） |
| `rawPayload` | Body | `String` | 否 | 无 | 原始回调/事件报文 JSON |
- **响应体结构表**：统一响应包装 `CommonResult<CpxEventDO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpxEventDO` | 返回对象 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.deleted` | `Boolean` | 是否删除 |
| `data.tenantId` | `Long` | 多租户编号 |
| `data.id` | `Long` | 主键编号 |
| `data.eventId` | `String` | 平台生成的 CPX 事件唯一编号 |
| `data.trackingId` | `String` | CPX 跟踪链接归因编号 |
| `data.taskId` | `Long` | 任务编号 |
| `data.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.promotionMethod` | `String` | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `data.eventType` | `String` | CPX 事件类型（常量 `CpxTaskConstants`: `IMPRESSION`/`CLICK`/`LEAD`/`ACTION`/`ORDER`/`IMPORT`/`ADJUST`） |
| `data.sourceEventId` | `String` | 上游渠道来源事件唯一编号 |
| `data.idempotencyKey` | `String` | 幂等键（防重复提交） |
| `data.memberId` | `Long` | 会员编号 |
| `data.clientIp` | `String` | 客户端 IP 地址 |
| `data.userAgent` | `String` | 客户端 User-Agent |
| `data.eventTime` | `LocalDateTime` | 事件发生时间（`Asia/Shanghai`，默认毫秒时间戳） |
| `data.rawPayload` | `String` | 原始回调/事件报文 JSON |
| `data.validFlag` | `Boolean` | 事件是否有效（风控/反作弊校验标记） |
| `data.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
- **请求 / 响应 JSON 示例**：

```json
{
  "trackingId": "example",
  "taskId": 1001,
  "platformCode": "taobao",
  "promotionMethod": "CPS",
  "eventType": "CLICK",
  "sourceEventId": "example",
  "idempotencyKey": "idem-20261201-0001",
  "memberId": 1001,
  "clientIp": "127.0.0.1",
  "userAgent": "Mozilla/5.0",
  "eventTime": 1764576000000,
  "rawPayload": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "createTime": 1764576000000,
    "updateTime": 1764576000000,
    "creator": "example",
    "updater": "example",
    "deleted": false,
    "tenantId": 1001,
    "id": 1001,
    "eventId": "example",
    "trackingId": "example",
    "taskId": 1001,
    "platformCode": "taobao",
    "promotionMethod": "CPS",
    "eventType": "CLICK",
    "sourceEventId": "example",
    "idempotencyKey": "idem-20261201-0001",
    "memberId": 1001,
    "clientIp": "127.0.0.1",
    "userAgent": "Mozilla/5.0"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：CPX 事件回调开放接口（`@PermitAll`），强制执行 OpenAPI HMAC-SHA256 签名校验；支持通过请求头 `X-Idempotency-Key` 或请求体 `idempotencyKey` 去重。**重要签名注意**：`/impression`、`/click`、`/lead`、`/conversion` 四个接口在验签前会将 `createReqVO.eventType` 设为固定事件类型（`IMPRESSION`/`CLICK`/`LEAD`/`ACTION`），调用方签名前请求体须保持对应 `eventType` 一致。 幂等头：支持请求头 `X-Idempotency-Key` 进行重试幂等控制。

### 3.2 OpenApiDidiCallbackController（OpenApiDidiCallbackController）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/openapi/didi/OpenApiDidiCallbackController.java` ｜ 接口数：**2**

#### 3.2.1 滴滴联盟订单状态变更回调

- **接口名称与用途**：滴滴联盟订单状态变更回调
- **HTTP 方法与完整路径**：`POST /openapi/cps/didi/callback/order`
- **源码定位**：`OpenApiDidiCallbackController#order`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/openapi/didi/OpenApiDidiCallbackController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`，`@TenantIgnore`）；须校验滴滴回调请求头 `App-Key` / `Timestamp` / `Sign`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `App-Key` | Header | `String` | 是 | 无 | 滴滴开放平台分配的 App-Key |
| `Timestamp` | Header | `String` | 是 | 无 | 回调时间戳 |
| `Sign` | Header | `String` | 是 | 无 | 滴滴回调签名 |
| `cpa_profit` | Body | `Long` | 视业务 | 无 | 业务字段 `cpa_profit` [待补充业务语义] |
| `cpa_type` | Body | `String` | 视业务 | 无 | 业务字段 `cpa_type` [待补充业务语义] |
| `cps_profit` | Body | `Long` | 视业务 | 无 | 业务字段 `cps_profit` [待补充业务语义] |
| `is_risk` | Body | `Integer` | 视业务 | 无 | 业务字段 `is_risk` [待补充业务语义] |
| `is_mock` | Body | `Integer` | 视业务 | 无 | 业务字段 `is_mock` [待补充业务语义] |
| `open_uid` | Body | `String` | 视业务 | 无 | 关联对象编号 `open_uid` [待补充业务语义] |
| `callback` | Body | `String` | 视业务 | 无 | 业务字段 `callback` [待补充业务语义] |
| `order_id` | Body | `String` | 视业务 | 无 | 关联对象编号 `order_id` [待补充业务语义] |
| `order_status` | Body | `Integer` | 视业务 | 无 | 业务字段 `order_status` [待补充业务语义] |
| `pay_price` | Body | `Long` | 视业务 | 无 | 金额字段（单位：分）[待补充业务语义] |
| `pay_time` | Body | `Long` | 视业务 | 无 | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `product_id` | Body | `String` | 视业务 | 无 | 关联对象编号 `product_id` [待补充业务语义] |
| `promotion_id` | Body | `String` | 视业务 | 无 | 关联对象编号 `promotion_id` [待补充业务语义] |
| `refund_price` | Body | `Long` | 视业务 | 无 | 金额字段（单位：分）[待补充业务语义] |
| `refund_time` | Body | `Long` | 视业务 | 无 | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `retry_times` | Body | `Integer` | 视业务 | 无 | 业务字段 `retry_times` [待补充业务语义] |
| `source_id` | Body | `String` | 视业务 | 无 | 关联对象编号 `source_id` [待补充业务语义] |
| `status` | Body | `Integer` | 视业务 | 无 | 状态码 [具体枚举见业务模块说明] |
| `fail_reason` | Body | `String` | 视业务 | 无 | 业务字段 `fail_reason` [待补充业务语义] |
| `activity_id` | Body | `String` | 视业务 | 无 | 关联对象编号 `activity_id` [待补充业务语义] |
| `title` | Body | `String` | 视业务 | 无 | 标题 |
- **响应体结构表**：原始响应类型 `DidiCallbackResponse`（未包装 `CommonResult`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `int` | 编码 |
| `msg` | `String` | 业务字段 `msg` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "cpa_profit": 100,
  "cpa_type": "example",
  "cps_profit": 100,
  "is_risk": 1,
  "is_mock": 1,
  "open_uid": "example",
  "callback": "example",
  "order_id": "example",
  "order_status": 1,
  "pay_price": 19900,
  "pay_time": 1764576000000,
  "product_id": "example",
  "promotion_id": "example",
  "refund_price": 19900,
  "refund_time": 1764576000000,
  "retry_times": 1,
  "source_id": "example",
  "status": 1
}
```

```json
{
  "code": 1,
  "msg": "example"
}
```
- **关键业务规则 / 幂等 / 安全备注**：滴滴联盟第三方回调接口（`@PermitAll`、`@TenantIgnore`），不使用平台统一 OpenAPI HMAC 头与 `CommonResult` 包装，而是校验滴滴标准请求头 `App-Key`、`Timestamp`、`Sign` 与原始 JSON 请求体 `rawBody`，直接返回 `DidiCallbackResponse`。

#### 3.2.2 滴滴联盟奖励/补贴变更回调

- **接口名称与用途**：滴滴联盟奖励/补贴变更回调
- **HTTP 方法与完整路径**：`POST /openapi/cps/didi/callback/reward`
- **源码定位**：`OpenApiDidiCallbackController#reward`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/openapi/didi/OpenApiDidiCallbackController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`，`@TenantIgnore`）；须校验滴滴回调请求头 `App-Key` / `Timestamp` / `Sign`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `App-Key` | Header | `String` | 是 | 无 | 滴滴开放平台分配的 App-Key |
| `Timestamp` | Header | `String` | 是 | 无 | 回调时间戳 |
| `Sign` | Header | `String` | 是 | 无 | 滴滴回调签名 |
| `activity_id` | Body | `String` | 视业务 | 无 | 关联对象编号 `activity_id` [待补充业务语义] |
| `callback_info` | Body | `String` | 视业务 | 无 | 业务字段 `callback_info` [待补充业务语义] |
| `is_reward_sent` | Body | `Boolean` | 视业务 | 无 | 业务字段 `is_reward_sent` [待补充业务语义] |
| `retry_times` | Body | `Integer` | 视业务 | 无 | 业务字段 `retry_times` [待补充业务语义] |
| `trace_id` | Body | `String` | 视业务 | 无 | 关联对象编号 `trace_id` [待补充业务语义] |
- **响应体结构表**：原始响应类型 `DidiCallbackResponse`（未包装 `CommonResult`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `int` | 编码 |
| `msg` | `String` | 业务字段 `msg` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "activity_id": "example",
  "callback_info": "example",
  "is_reward_sent": true,
  "retry_times": 1,
  "trace_id": "example"
}
```

```json
{
  "code": 1,
  "msg": "example"
}
```
- **关键业务规则 / 幂等 / 安全备注**：滴滴联盟第三方回调接口（`@PermitAll`、`@TenantIgnore`），不使用平台统一 OpenAPI HMAC 头与 `CommonResult` 包装，而是校验滴滴标准请求头 `App-Key`、`Timestamp`、`Sign` 与原始 JSON 请求体 `rawBody`，直接返回 `DidiCallbackResponse`。

### 3.3 OpenApiCpsRebateController（开放接口 - CPS返利资产）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/openapi/rebate/OpenApiCpsRebateController.java` ｜ 接口数：**4**

#### 3.3.1 查询返利余额

- **接口名称与用途**：查询返利余额
- **HTTP 方法与完整路径**：`GET /openapi/cps/rebate/balance`
- **源码定位**：`OpenApiCpsRebateController#getBalance`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/openapi/rebate/OpenApiCpsRebateController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`）；须通过 OpenAPI HMAC-SHA256 签名校验（`X-App-Id` / `X-Tenant-Id` / `X-Timestamp` / `X-Nonce` / `X-Signature`）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `userId` | Query | `Long` | 是 | 无 | 用户编号 |
- **响应体结构表**：统一响应包装 `CommonResult<OpenApiCpsRebateBalanceRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `OpenApiCpsRebateBalanceRespVO` | 返回对象 |
| `data.userId` | `Long` | 用户编号 |
| `data.tenantId` | `Long` | 租户编号 |
| `data.pending` | `BigDecimal` | 业务字段 `pending` [待补充业务语义] |
| `data.settled` | `BigDecimal` | 业务字段 `settled` [待补充业务语义] |
| `data.available` | `BigDecimal` | 业务字段 `available` [待补充业务语义] |
| `data.frozen` | `BigDecimal` | 业务字段 `frozen` [待补充业务语义] |
| `data.exchanged` | `BigDecimal` | 业务字段 `exchanged` [待补充业务语义] |
| `data.withdrawn` | `BigDecimal` | 业务字段 `withdrawn` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /openapi/cps/rebate/balance?userId=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "userId": 1001,
    "tenantId": 1001,
    "pending": 19.9,
    "settled": 19.9,
    "available": 19.9,
    "frozen": 19.9,
    "exchanged": 19.9,
    "withdrawn": 19.9
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：服务间开放接口（`@PermitAll`），**强制执行 `CpsOpenApiSignatureService.verify()` HMAC-SHA256 签名与 Nonce 防重放校验**，并校验 `X-Tenant-Id` 与租户上下文一致。资金冻结/解冻/确认扣减需配合 `X-Idempotency-Key` 保证严格幂等。

#### 3.3.2 冻结返利

- **接口名称与用途**：冻结返利
- **HTTP 方法与完整路径**：`POST /openapi/cps/rebate/freeze`
- **源码定位**：`OpenApiCpsRebateController#freeze`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/openapi/rebate/OpenApiCpsRebateController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`）；须通过 OpenAPI HMAC-SHA256 签名校验（`X-App-Id` / `X-Tenant-Id` / `X-Timestamp` / `X-Nonce` / `X-Signature`）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `userId` | Body | `Long` | 是 | @NotNull(用户ID不能为空) | 用户编号 |
| `amount` | Body | `BigDecimal` | 是 | @NotNull(冻结金额不能为空), @DecimalMin(value = "0.01", message = "冻结金额必须大于0") | 业务字段 `amount` [待补充业务语义] |
| `businessType` | Body | `String` | 是 | @NotBlank(业务类型不能为空) | 业务字段 `businessType` [待补充业务语义] |
| `businessId` | Body | `String` | 是 | @NotBlank(业务单号不能为空) | 关联对象编号 `businessId` [待补充业务语义] |
| `idempotencyKey` | Body | `String` | 是 | @NotBlank(幂等键不能为空) | 幂等键（防重复提交） |
- **响应体结构表**：统一响应包装 `CommonResult<OpenApiCpsRebateFreezeRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `OpenApiCpsRebateFreezeRespVO` | 返回对象 |
| `data.freezeId` | `String` | 关联对象编号 `freezeId` [待补充业务语义] |
| `data.userId` | `Long` | 用户编号 |
| `data.amount` | `BigDecimal` | 业务字段 `amount` [待补充业务语义] |
| `data.businessType` | `String` | 业务字段 `businessType` [待补充业务语义] |
| `data.businessId` | `String` | 关联对象编号 `businessId` [待补充业务语义] |
| `data.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.idempotencyKey` | `String` | 幂等键（防重复提交） |
- **请求 / 响应 JSON 示例**：

```json
{
  "userId": 1001,
  "amount": 19.9,
  "businessType": "example",
  "businessId": "example",
  "idempotencyKey": "idem-20261201-0001"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "freezeId": "example",
    "userId": 1001,
    "amount": 19.9,
    "businessType": "example",
    "businessId": "example",
    "status": "SUCCESS",
    "idempotencyKey": "idem-20261201-0001"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：服务间开放接口（`@PermitAll`），**强制执行 `CpsOpenApiSignatureService.verify()` HMAC-SHA256 签名与 Nonce 防重放校验**，并校验 `X-Tenant-Id` 与租户上下文一致。资金冻结/解冻/确认扣减需配合 `X-Idempotency-Key` 保证严格幂等。

#### 3.3.3 解冻返利

- **接口名称与用途**：解冻返利
- **HTTP 方法与完整路径**：`POST /openapi/cps/rebate/unfreeze`
- **源码定位**：`OpenApiCpsRebateController#unfreeze`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/openapi/rebate/OpenApiCpsRebateController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`）；须通过 OpenAPI HMAC-SHA256 签名校验（`X-App-Id` / `X-Tenant-Id` / `X-Timestamp` / `X-Nonce` / `X-Signature`）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `freezeId` | Body | `String` | 是 | @NotBlank(冻结ID不能为空) | 关联对象编号 `freezeId` [待补充业务语义] |
| `reason` | Body | `String` | 否 | 无 | 业务字段 `reason` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "freezeId": "example",
  "reason": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：服务间开放接口（`@PermitAll`），**强制执行 `CpsOpenApiSignatureService.verify()` HMAC-SHA256 签名与 Nonce 防重放校验**，并校验 `X-Tenant-Id` 与租户上下文一致。资金冻结/解冻/确认扣减需配合 `X-Idempotency-Key` 保证严格幂等。

#### 3.3.4 确认扣减冻结返利

- **接口名称与用途**：确认扣减冻结返利
- **HTTP 方法与完整路径**：`POST /openapi/cps/rebate/confirm-deduct`
- **源码定位**：`OpenApiCpsRebateController#confirmDeduct`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/openapi/rebate/OpenApiCpsRebateController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`）；须通过 OpenAPI HMAC-SHA256 签名校验（`X-App-Id` / `X-Tenant-Id` / `X-Timestamp` / `X-Nonce` / `X-Signature`）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `freezeId` | Body | `String` | 是 | @NotBlank(冻结ID不能为空) | 关联对象编号 `freezeId` [待补充业务语义] |
| `exchangeOrderId` | Body | `String` | 是 | @NotBlank(兑换订单号不能为空) | 关联对象编号 `exchangeOrderId` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "freezeId": "example",
  "exchangeOrderId": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：服务间开放接口（`@PermitAll`），**强制执行 `CpsOpenApiSignatureService.verify()` HMAC-SHA256 签名与 Nonce 防重放校验**，并校验 `X-Tenant-Id` 与租户上下文一致。资金冻结/解冻/确认扣减需配合 `X-Idempotency-Key` 保证严格幂等。

### 3.4 OpenApiCpsRecommendController（开放接口 - CPS场景推荐）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/openapi/recommend/OpenApiCpsRecommendController.java` ｜ 接口数：**1**

#### 3.4.1 AIoT场景商品推荐

- **接口名称与用途**：AIoT场景商品推荐
- **HTTP 方法与完整路径**：`POST /openapi/cps/recommend/by-scene`
- **源码定位**：`OpenApiCpsRecommendController#recommendByScene`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/openapi/recommend/OpenApiCpsRecommendController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`）；须通过 OpenAPI HMAC-SHA256 签名校验（`X-App-Id` / `X-Tenant-Id` / `X-Timestamp` / `X-Nonce` / `X-Signature`）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `tenantId` | Body | `String` | 是 | @NotBlank | 租户编号 |
| `userId` | Body | `Long` | 是 | @NotNull | 用户编号 |
| `sceneCode` | Body | `String` | 是 | @NotBlank | 业务字段 `sceneCode` [待补充业务语义] |
| `deviceType` | Body | `String` | 否 | 无 | 业务字段 `deviceType` [待补充业务语义] |
| `problemDescription` | Body | `String` | 否 | 无 | 业务字段 `problemDescription` [待补充业务语义] |
| `keywords` | Body | `List<String>` | 是 | @NotEmpty | 业务字段 `keywords` [待补充业务语义] |
| `budgetMin` | Body | `BigDecimal` | 否 | 无 | 业务字段 `budgetMin` [待补充业务语义] |
| `budgetMax` | Body | `BigDecimal` | 否 | 无 | 业务字段 `budgetMax` [待补充业务语义] |
| `platforms` | Body | `List<String>` | 否 | 无 | 业务字段 `platforms` [待补充业务语义] |
| `sortBy` | Body | `String` | 否 | 无 | 业务字段 `sortBy` [待补充业务语义] |
| `rebateOwnerType` | Body | `String` | 否 | 无 | 业务字段 `rebateOwnerType` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<OpenApiCpsSceneRecommendRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `OpenApiCpsSceneRecommendRespVO` | 返回对象 |
| `data.sceneCode` | `String` | 业务字段 `sceneCode` [待补充业务语义] |
| `data.rebateOwnerType` | `String` | 业务字段 `rebateOwnerType` [待补充业务语义] |
| `data.recommendations` | `List<RecommendationVO>` | 业务字段 `recommendations` [待补充业务语义] |
| `data.recommendations[].platform` | `String` | 业务字段 `platform` [待补充业务语义] |
| `data.recommendations[].goodsId` | `String` | 平台商品编号 |
| `data.recommendations[].goodsSign` | `String` | 业务字段 `goodsSign` [待补充业务语义] |
| `data.recommendations[].title` | `String` | 标题 |
| `data.recommendations[].mainPic` | `String` | 业务字段 `mainPic` [待补充业务语义] |
| `data.recommendations[].price` | `BigDecimal` | 业务字段 `price` [待补充业务语义] |
| `data.recommendations[].commissionRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.recommendations[].estimatedRebate` | `BigDecimal` | 业务字段 `estimatedRebate` [待补充业务语义] |
| `data.recommendations[].reason` | `String` | 业务字段 `reason` [待补充业务语义] |
| `data.recommendations[].promotionUrl` | `String` | 业务字段 `promotionUrl` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "tenantId": "example",
  "userId": 1001,
  "sceneCode": "DEMO_CODE",
  "deviceType": "example",
  "problemDescription": "example",
  "keywords": [
    "无线蓝牙耳机"
  ],
  "budgetMin": 19.9,
  "budgetMax": 19.9,
  "platforms": [
    "taobao"
  ],
  "sortBy": "example",
  "rebateOwnerType": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "sceneCode": "DEMO_CODE",
    "rebateOwnerType": "example",
    "recommendations": [
      {
        "platform": "taobao",
        "goodsId": "example",
        "goodsSign": "example",
        "title": "示例名称",
        "mainPic": "example",
        "price": 19.9,
        "commissionRate": 0.15,
        "estimatedRebate": 19.9,
        "reason": "example",
        "promotionUrl": "https://s.click.taobao.com/demo123"
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：面向 AgenticAIoT 生态的场景推荐开放接口（`@PermitAll`），强制执行 OpenAPI HMAC-SHA256 签名校验与租户校验。

---

## 第 4 章：CPS MCP 工具接口清单

### 4.1 MCP Server 接入端点与风险治理矩阵

- **服务名称与版本**：`cps-mcp-server`（`version: 1.0.0`，`spring.ai.mcp.server.type: SYNC`）。
- **实际运行时端点**（以 `application.yaml` 与 `ai/framework/security/config/SecurityConfiguration.java` 为准）：
  - SSE 连接端点：`GET /sse`
  - SSE 消息推送端点：`POST /mcp/message`
  - Streamable HTTP 端点：`/mcp`（历史架构设计文档中常以逻辑路径 `/mcp/cps` 代指该 CPS MCP Server）
- **工具注册入口**：`CpsMcpToolConfiguration#cpsMcpToolCallbacks`，所有工具均经过 `AuthorizedToolCallback` 与 `CpsMcpAuthorizationService` 统一鉴权并在可信租户上下文 `TenantUtils.execute(tenantId, ...)` 中执行。
- **自测签名信封机制**：AI 后台自测调用 MCP 时，通过短生命周期 HMAC-SHA256 签名信封（`McpIdentityEnvelope` + `CpsMcpIdentityVerifier` + Redis Nonce 防重放）传递可信 `memberId` / `tenantId` / `actorUserId` / `conversationId` / `allowMutation` / `traceId`。

| 序号 | Tool 名称 | 风险等级 | 源码类 | 功能摘要 |
| --- | --- | --- | --- | --- |
| 1 | `cps_search_goods` | `READ_ONLY` | `CpsSearchGoodsToolFunction` | 多平台商品搜索，返回商品标题、价格、券后价、优惠券金额、佣金比例、预估返利和销量等信息 |
| 2 | `cps_find_resonance_goods` | `READ_ONLY` | `CpsFindResonanceGoodsToolFunction` | 聚合综合搜索、销量、高佣、2 小时热销和全天热销候选，规则评分并返回多来源共振商品与证据 |
| 3 | `cps_find_alternatives` | `READ_ONLY` | `CpsFindAlternativesToolFunction` | 为商品或品类寻找价格相近、销量可靠且佣金更优的替代候选；只做选品分析 |
| 4 | `cps_analyze_goods_detail` | `READ_ONLY` | `CpsAnalyzeGoodsDetailToolFunction` | 分析商品搜索候选的价格带、优惠券、佣金、销量和平台覆盖，仅返回运营快照 |
| 5 | `cps_analyze_order_profile` | `READ_ONLY` | `CpsAnalyzeOrderProfileToolFunction` | 分析当前可信会员最近一段时间的成交画像，聚合订单、GMV、返利、平台、价格带和热销商品 |
| 6 | `cps_analyze_order_trend` | `READ_ONLY` | `CpsAnalyzeOrderTrendToolFunction` | 分析当前可信会员已归因 CPS 订单的成交、客单价与返利时间趋势 |
| 7 | `cps_compare_prices` | `READ_ONLY` | `CpsComparePricesToolFunction` | 跨平台或单平台比价，按券后价、返利金额和到手净价推荐最优商品 |
| 8 | `cps_generate_link` | `ATTRIBUTION_WRITE` | `CpsGenerateLinkToolFunction` | 为指定商品生成 CPS 推广/返利链接，返回短链、长链、淘口令、券后价、优惠券和预估返利 |
| 9 | `cps_query_orders` | `READ_ONLY` | `CpsQueryOrdersToolFunction` | 查询当前可信会员上下文下的 CPS 订单和返利状态 |
| 10 | `cps_get_rebate_summary` | `READ_ONLY` | `CpsGetRebateSummaryToolFunction` | 查询当前可信会员上下文下的返利账户汇总、可用返利、待结算返利和近期记录 |
| 11 | `cps_recommend_by_scene` | `READ_ONLY` | `CpsRecommendBySceneToolFunction` | 按 AIoT 或自然语言场景需求推荐 CPS 商品，返回价格、优惠券、佣金和推荐原因 |
| 12 | `cps_purchase_decision` | `READ_ONLY` | `CpsPurchaseDecisionToolFunction` | 基于 CPS 候选商品和外部证据生成购买决策建议，可返回价格、优惠券、返利和推荐理由 |
| 13 | `cps_promotion_strategy_advice` | `READ_ONLY` | `CpsPromotionStrategyAdviceToolFunction` | 根据商品需求、人群、渠道、价格、优惠券、返利和归因约束生成 CPS 推广策略建议 |
| 14 | `cps_explain_rebate` | `READ_ONLY` | `CpsExplainRebateToolFunction` | 解释 CPS 返利规则、计算优先级、冻结结算流程，并返回当前可信账户汇总 |
| 15 | `cps_list_selection_themes` | `READ_ONLY` | `CpsListSelectionThemesToolFunction` | 查询已发布选品主题 |
| 16 | `cps_recommend_from_selection_theme` | `ATTRIBUTION_WRITE` | `CpsRecommendFromSelectionThemeToolFunction` | 从已发布选品主题中推荐商品，默认只读返回价格、优惠券、佣金和推荐理由 |
| 17 | `cps_get_rebate_balance` | `READ_ONLY` | `CpsGetRebateBalanceToolFunction` | 查询当前可信会员上下文下可兑换返利余额 |
| 18 | `cps_create_token_exchange` | `ASSET_WRITE` | `CpsCreateTokenExchangeToolFunction` | 创建返利兑换 Token 订单，只能兑换 AVAILABLE 可用返利 |
| 19 | `cps_query_exchange_status` | `READ_ONLY` | `CpsQueryExchangeStatusToolFunction` | 查询返利兑换 Token 订单状态 |
| 20 | `cpx_list_tasks` | `READ_ONLY` | `CpxListTasksToolFunction` | 查询已发布 CPX/CPS 任务列表 |
| 21 | `cpx_get_task_detail` | `READ_ONLY` | `CpxGetTaskDetailToolFunction` | 查询 CPX/CPS 任务详情 |
| 22 | `cpx_generate_tracking_link` | `ATTRIBUTION_WRITE` | `CpxGenerateTrackingLinkToolFunction` | 生成 CPX/CPS 任务跟踪链接，使用可信会员上下文做归因 |
| 23 | `cpx_query_conversions` | `READ_ONLY` | `CpxQueryConversionsToolFunction` | 查询当前可信会员上下文下的 CPX/CPS 转化记录 |
| 24 | `cpx_recommend_tasks_by_scene` | `READ_ONLY` | `CpxRecommendTasksBySceneToolFunction` | 按场景推荐 CPX/CPS 任务 |
| 25 | `cpx_search_articles` | `READ_ONLY` | `CpxSearchArticlesToolFunction` | 搜索 CPX/CPS 内容和资讯 |

### 4.2 MCP 工具详细契约（共 25 个）

### 4.2.1 `cps_search_goods`

- **接口名称与用途**：`cps_search_goods` — 多平台商品搜索，返回商品标题、价格、券后价、优惠券金额、佣金比例、预估返利和销量等信息
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpsSearchGoodsToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsSearchGoodsToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `keyword` | Tool Args | `String` | 是 | 无 | 商品搜索关键词，例如：iPhone 16 手机壳、耐克运动鞋 |
| `platform_code` | Tool Args | `String` | 否 | 无 | 指定搜索平台编码：taobao=淘宝、jd=京东、pdd=拼多多、douyin=抖音。不传则搜索全平台并聚合结果 |
| `page_size` | Tool Args | `Integer` | 否 | 无 | 最终返回数量，默认10，最大20；全平台搜索会优先覆盖有结果的平台 |
| `price_min` | Tool Args | `BigDecimal` | 否 | 无 | 最低价格（元），可选筛选条件 |
| `price_max` | Tool Args | `BigDecimal` | 否 | 无 | 最高价格（元），可选筛选条件 |
| `vendor_code` | Tool Args | `String` | 否 | 无 | API供应商编码；指定单平台搜索时可用，不填则使用平台默认供应商 |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `total` | `Integer` | 搜索结果总数 |
| `returned` | `Integer` | 本次实际返回数量 |
| `platformCounts` | `Map<String, Integer>` | 各平台候选数量 |
| `goods` | `List<GoodsVO>` | 商品列表 |
| `goods[].goodsId` | `String` | 平台商品ID |
| `goods[].platformCode` | `String` | 平台编码 |
| `goods[].platformName` | `String` | 平台中文名称 |
| `goods[].title` | `String` | 商品标题 |
| `goods[].mainPic` | `String` | 商品主图URL |
| `goods[].originalPrice` | `BigDecimal` | 原价（元） |
| `goods[].actualPrice` | `BigDecimal` | 券后实付价（元） |
| `goods[].couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `goods[].couponConditions` | `BigDecimal` | 优惠券使用门槛（元） |
| `goods[].couponStartTime` | `String` | 优惠券开始时间 |
| `goods[].couponEndTime` | `String` | 优惠券结束时间 |
| `goods[].commissionRate` | `BigDecimal` | 佣金比例（%） |
| `goods[].commissionAmount` | `BigDecimal` | 预估佣金（元） |
| `goods[].monthSales` | `Long` | 月销量 |
| `goods[].shopName` | `String` | 店铺名称 |
| `goods[].goodsSign` | `String` | 商品goodsSign（拼多多转链必填） |
| `goods[].vendorCode` | `String` | 搜索结果所属 API 供应商，转链时应原样传入 vendor_code |
| `goods[].itemLink` | `String` | 商品原始链接，供应商需要原始素材时可用于转链 |
| `selectionNote` | `String` | 结果选择口径 |
| `error` | `String` | 错误信息（成功时为null） |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 1,
  "method": "tools/call",
  "params": {
    "name": "cps_search_goods",
    "arguments": {
      "keyword": "无线蓝牙耳机",
      "platform_code": "taobao",
      "page_size": 1,
      "price_min": 19.9,
      "price_max": 19.9,
      "vendor_code": "dataoke"
    }
  }
}
```

```json
{
  "total": 1,
  "returned": 1,
  "platformCounts": {
    "key": "value"
  },
  "goods": [
    {
      "goodsId": "example",
      "platformCode": "taobao",
      "platformName": "taobao",
      "title": "示例名称",
      "mainPic": "example",
      "originalPrice": 19.9,
      "actualPrice": 19.9,
      "couponPrice": 19.9,
      "couponConditions": 19.9,
      "couponStartTime": "example",
      "couponEndTime": "example",
      "commissionRate": 0.15,
      "commissionAmount": 19.9,
      "monthSales": 100,
      "shopName": "示例名称",
      "goodsSign": "example",
      "vendorCode": "dataoke",
      "itemLink": "https://s.click.taobao.com/demo123"
    }
  ],
  "selectionNote": "example",
  "error": "example"
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。

### 4.2.2 `cps_find_resonance_goods`

- **接口名称与用途**：`cps_find_resonance_goods` — 聚合综合搜索、销量、高佣、2 小时热销和全天热销候选，规则评分并返回多来源共振商品与证据
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpsFindResonanceGoodsToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsFindResonanceGoodsToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `keyword` | Tool Args | `String` | 是 | 无 | 商品关键词或品类，例如：抽纸、儿童牛奶 |
| `platform_code` | Tool Args | `String` | 否 | 无 | 平台编码：taobao、jd、pdd、douyin；不传则聚合全平台 |
| `vendor_code` | Tool Args | `String` | 否 | 无 | 指定单平台时可选的 API 供应商编码 |
| `page_size` | Tool Args | `Integer` | 否 | 无 | 最终返回数量，默认10，最大20 |
| `price_min` | Tool Args | `BigDecimal` | 否 | 无 | 最低券后价（元） |
| `price_max` | Tool Args | `BigDecimal` | 否 | 无 | 最高券后价（元） |
| `min_commission_rate` | Tool Args | `BigDecimal` | 否 | 无 | 最低佣金比例（百分比） |
| `min_month_sales` | Tool Args | `Long` | 否 | 无 | 最低月销量 |
| `has_coupon` | Tool Args | `Boolean` | 否 | 无 | 是否只返回有优惠券的商品 |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `candidateCount` | `Integer` | 去重并执行本地条件过滤后的候选商品数量。 |
| `successfulSources` | `Integer` | 成功返回（包括空结果）的来源数量。 |
| `sourceCounts` | `Map<String, Integer>` | 各候选来源命中数量。 |
| `sourceErrors` | `Map<String, String>` | 降级来源及原因。 |
| `goods` | `List<GoodsVO>` | 按共振分降序排列的商品。 |
| `goods[].goodsId` | `String` | 平台商品ID |
| `goods[].platformCode` | `String` | 平台编码 |
| `goods[].platformName` | `String` | 平台中文名称 |
| `goods[].title` | `String` | 商品标题 |
| `goods[].mainPic` | `String` | 商品主图URL |
| `goods[].originalPrice` | `BigDecimal` | 原价（元） |
| `goods[].actualPrice` | `BigDecimal` | 券后实付价（元） |
| `goods[].couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `goods[].couponConditions` | `BigDecimal` | 优惠券使用门槛（元） |
| `goods[].couponStartTime` | `String` | 优惠券开始时间 |
| `goods[].couponEndTime` | `String` | 优惠券结束时间 |
| `goods[].commissionRate` | `BigDecimal` | 佣金比例（%） |
| `goods[].commissionAmount` | `BigDecimal` | 预估佣金（元） |
| `goods[].monthSales` | `Long` | 月销量 |
| `goods[].shopName` | `String` | 店铺名称 |
| `goods[].goodsSign` | `String` | 商品goodsSign（拼多多转链必填） |
| `goods[].vendorCode` | `String` | 搜索结果所属 API 供应商，转链时应原样传入 vendor_code |
| `goods[].itemLink` | `String` | 商品原始链接，供应商需要原始素材时可用于转链 |
| `selectionNote` | `String` | 评分及业务边界说明。 |
| `error` | `String` | 全部来源失败或参数错误时的信息。 |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 2,
  "method": "tools/call",
  "params": {
    "name": "cps_find_resonance_goods",
    "arguments": {
      "keyword": "无线蓝牙耳机",
      "platform_code": "taobao",
      "vendor_code": "dataoke",
      "page_size": 1,
      "price_min": 19.9,
      "price_max": 19.9,
      "min_commission_rate": 0.15,
      "min_month_sales": 100,
      "has_coupon": true
    }
  }
}
```

```json
{
  "candidateCount": 1,
  "successfulSources": 1,
  "sourceCounts": {
    "key": "value"
  },
  "sourceErrors": {
    "key": "value"
  },
  "goods": [
    {
      "goodsId": "example",
      "platformCode": "taobao",
      "platformName": "taobao",
      "title": "示例名称",
      "mainPic": "example",
      "originalPrice": 19.9,
      "actualPrice": 19.9,
      "couponPrice": 19.9,
      "couponConditions": 19.9,
      "couponStartTime": "example",
      "couponEndTime": "example",
      "commissionRate": 0.15,
      "commissionAmount": 19.9,
      "monthSales": 100,
      "shopName": "示例名称",
      "goodsSign": "example",
      "vendorCode": "dataoke",
      "itemLink": "https://s.click.taobao.com/demo123"
    }
  ],
  "selectionNote": "example",
  "error": "example"
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。

### 4.2.3 `cps_find_alternatives`

- **接口名称与用途**：`cps_find_alternatives` — 为商品或品类寻找价格相近、销量可靠且佣金更优的替代候选；只做选品分析
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpsFindAlternativesToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsFindAlternativesToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `keyword` | Tool Args | `String` | 是 | 无 | 原商品标题、品类或搜索关键词，例如：无线降噪耳机 |
| `platform_code` | Tool Args | `String` | 否 | 无 | 平台编码：taobao、jd、pdd、douyin；不传则聚合全平台 |
| `vendor_code` | Tool Args | `String` | 否 | 无 | 指定单平台时可选的 API 供应商编码 |
| `reference_price` | Tool Args | `BigDecimal` | 否 | 无 | 原商品券后价（元），用于控制价格相近度，可选 |
| `reference_commission_rate` | Tool Args | `BigDecimal` | 否 | 无 | 原商品佣金比例（百分比）；传入后只保留佣金比例更高的替代候选 |
| `reference_commission_amount` | Tool Args | `BigDecimal` | 否 | 无 | 原商品预估佣金金额（元）；传入后只保留预估佣金金额更高的替代候选 |
| `max_price_premium_percent` | Tool Args | `BigDecimal` | 否 | 无 | 相对原商品允许的最高溢价百分比，默认20；仅在传入 reference_price 时生效 |
| `min_commission_rate` | Tool Args | `BigDecimal` | 否 | 无 | 最低佣金比例（百分比），可选 |
| `min_month_sales` | Tool Args | `Long` | 否 | 无 | 最低月销量，可选 |
| `exclude_goods_ids` | Tool Args | `List<String>` | 否 | 无 | 需要排除的原商品或已选商品 ID 列表，可选 |
| `has_coupon` | Tool Args | `Boolean` | 否 | 无 | 是否只返回有优惠券的候选 |
| `page_size` | Tool Args | `Integer` | 否 | 无 | 返回数量，默认10，最大20 |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `keyword` | `String` | 业务字段 `keyword` [待补充业务语义] |
| `referencePrice` | `BigDecimal` | 业务字段 `referencePrice` [待补充业务语义] |
| `candidateCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `goods` | `List<AlternativeGoodsVO>` | 业务字段 `goods` [待补充业务语义] |
| `selectionNote` | `String` | 业务字段 `selectionNote` [待补充业务语义] |
| `error` | `String` | 业务字段 `error` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 3,
  "method": "tools/call",
  "params": {
    "name": "cps_find_alternatives",
    "arguments": {
      "keyword": "无线蓝牙耳机",
      "platform_code": "taobao",
      "vendor_code": "dataoke",
      "reference_price": 19.9,
      "reference_commission_rate": 0.15,
      "reference_commission_amount": 19.9,
      "max_price_premium_percent": 19.9,
      "min_commission_rate": 0.15,
      "min_month_sales": 100,
      "exclude_goods_ids": [
        "example"
      ],
      "has_coupon": true,
      "page_size": 1
    }
  }
}
```

```json
{
  "keyword": "无线蓝牙耳机",
  "referencePrice": 19.9,
  "candidateCount": 1,
  "goods": [
    null
  ],
  "selectionNote": "example",
  "error": "example"
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。

### 4.2.4 `cps_analyze_goods_detail`

- **接口名称与用途**：`cps_analyze_goods_detail` — 分析商品搜索候选的价格带、优惠券、佣金、销量和平台覆盖，仅返回运营快照
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpsAnalyzeGoodsDetailToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsAnalyzeGoodsDetailToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `keyword` | Tool Args | `String` | 是 | 无 | 商品关键词、品牌或型号，例如：无线降噪耳机 |
| `platform_code` | Tool Args | `String` | 否 | 无 | 指定平台编码，不传则聚合全部可用平台 |
| `vendor_code` | Tool Args | `String` | 否 | 无 | API 供应商编码；指定单平台时可选 |
| `price_min` | Tool Args | `BigDecimal` | 否 | 无 | 最低券后价（元），启用后缺失价格的商品会被排除 |
| `price_max` | Tool Args | `BigDecimal` | 否 | 无 | 最高券后价（元），启用后缺失价格的商品会被排除 |
| `min_month_sales` | Tool Args | `Long` | 否 | 无 | 最低近30天销量 |
| `sample_size` | Tool Args | `Integer` | 否 | 无 | 分析候选数量，默认20，最大50 |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `keyword` | `String` | 业务字段 `keyword` [待补充业务语义] |
| `platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `sampledCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `eligibleCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `price` | `PriceSummary` | 业务字段 `price` [待补充业务语义] |
| `commission` | `CommissionSummary` | 业务字段 `commission` [待补充业务语义] |
| `coupon` | `CouponSummary` | 业务字段 `coupon` [待补充业务语义] |
| `sales` | `SalesSummary` | 业务字段 `sales` [待补充业务语义] |
| `platformBreakdown` | `Map<String, Integer>` | 业务字段 `platformBreakdown` [待补充业务语义] |
| `topGoods` | `List<GoodsInsight>` | 业务字段 `topGoods` [待补充业务语义] |
| `insights` | `List<String>` | 业务字段 `insights` [待补充业务语义] |
| `dataLimitations` | `List<String>` | 业务字段 `dataLimitations` [待补充业务语义] |
| `error` | `String` | 业务字段 `error` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 4,
  "method": "tools/call",
  "params": {
    "name": "cps_analyze_goods_detail",
    "arguments": {
      "keyword": "无线蓝牙耳机",
      "platform_code": "taobao",
      "vendor_code": "dataoke",
      "price_min": 19.9,
      "price_max": 19.9,
      "min_month_sales": 100,
      "sample_size": 1
    }
  }
}
```

```json
{
  "keyword": "无线蓝牙耳机",
  "platformCode": "taobao",
  "sampledCount": 1,
  "eligibleCount": 1,
  "price": null,
  "commission": null,
  "coupon": null,
  "sales": null,
  "platformBreakdown": {
    "key": "value"
  },
  "topGoods": [
    null
  ],
  "insights": [
    "example"
  ],
  "dataLimitations": [
    "example"
  ],
  "error": "example"
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。

### 4.2.5 `cps_analyze_order_profile`

- **接口名称与用途**：`cps_analyze_order_profile` — 分析当前可信会员最近一段时间的成交画像，聚合订单、GMV、返利、平台、价格带和热销商品
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpsAnalyzeOrderProfileToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsAnalyzeOrderProfileToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `days` | Tool Args | `Integer` | 否 | 无 | 分析最近天数，默认30，最小1，最大90 |
| `exclude_item_ids` | Tool Args | `List<String>` | 否 | 无 | 排除已推广或不希望重复推荐的商品ID |
| `exclude_item_ids_csv` | Tool Args | `String` | 否 | 无 | 逗号、中文逗号或换行分隔的排除商品ID；用于表单输入兼容 |
| `max_orders` | Tool Args | `Integer` | 否 | 无 | 最多分析订单数，默认200，最大500 |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `days` | `Integer` | 业务字段 `days` [待补充业务语义] |
| `analyzedOrders` | `Integer` | 业务字段 `analyzedOrders` [待补充业务语义] |
| `excludedOrders` | `Integer` | 业务字段 `excludedOrders` [待补充业务语义] |
| `gmv` | `BigDecimal` | 业务字段 `gmv` [待补充业务语义] |
| `estimatedRebate` | `BigDecimal` | 业务字段 `estimatedRebate` [待补充业务语义] |
| `realRebate` | `BigDecimal` | 业务字段 `realRebate` [待补充业务语义] |
| `averageOrderValue` | `BigDecimal` | 业务字段 `averageOrderValue` [待补充业务语义] |
| `platformBreakdown` | `List<Breakdown>` | 业务字段 `platformBreakdown` [待补充业务语义] |
| `priceBandBreakdown` | `List<Breakdown>` | 业务字段 `priceBandBreakdown` [待补充业务语义] |
| `topProducts` | `List<TopProduct>` | 业务字段 `topProducts` [待补充业务语义] |
| `insights` | `List<String>` | 业务字段 `insights` [待补充业务语义] |
| `dataLimitations` | `List<String>` | 业务字段 `dataLimitations` [待补充业务语义] |
| `error` | `String` | 业务字段 `error` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 5,
  "method": "tools/call",
  "params": {
    "name": "cps_analyze_order_profile",
    "arguments": {
      "days": 1,
      "exclude_item_ids": [
        "example"
      ],
      "exclude_item_ids_csv": "example",
      "max_orders": 1
    }
  }
}
```

```json
{
  "days": 1,
  "analyzedOrders": 1,
  "excludedOrders": 1,
  "gmv": 19.9,
  "estimatedRebate": 19.9,
  "realRebate": 19.9,
  "averageOrderValue": 19.9,
  "platformBreakdown": [
    null
  ],
  "priceBandBreakdown": [
    null
  ],
  "topProducts": [
    null
  ],
  "insights": [
    "example"
  ],
  "dataLimitations": [
    "example"
  ],
  "error": "example"
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。 身份隔离：会员编号必须来自服务端可信 `ToolContext.LOGIN_USER_ID`，拒绝任何入参伪造身份。

### 4.2.6 `cps_analyze_order_trend`

- **接口名称与用途**：`cps_analyze_order_trend` — 分析当前可信会员已归因 CPS 订单的成交、客单价与返利时间趋势
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpsAnalyzeOrderTrendToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsAnalyzeOrderTrendToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `days` | Tool Args | `Integer` | 否 | 无 | 分析最近天数，默认30，最小7，最大180 |
| `granularity` | Tool Args | `String` | 否 | 无 | 趋势粒度：daily 或 weekly；不传时30天以内按 daily，否则按 weekly |
| `max_orders` | Tool Args | `Integer` | 否 | 无 | 最多分析订单数，默认300，最大500 |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `days` | `Integer` | 业务字段 `days` [待补充业务语义] |
| `granularity` | `String` | 业务字段 `granularity` [待补充业务语义] |
| `analyzedOrders` | `Integer` | 业务字段 `analyzedOrders` [待补充业务语义] |
| `totalGmv` | `BigDecimal` | 业务字段 `totalGmv` [待补充业务语义] |
| `totalEstimatedRebate` | `BigDecimal` | 业务字段 `totalEstimatedRebate` [待补充业务语义] |
| `totalRealRebate` | `BigDecimal` | 业务字段 `totalRealRebate` [待补充业务语义] |
| `points` | `List<TrendPoint>` | 业务字段 `points` [待补充业务语义] |
| `insights` | `List<String>` | 业务字段 `insights` [待补充业务语义] |
| `dataLimitations` | `List<String>` | 业务字段 `dataLimitations` [待补充业务语义] |
| `error` | `String` | 业务字段 `error` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 6,
  "method": "tools/call",
  "params": {
    "name": "cps_analyze_order_trend",
    "arguments": {
      "days": 1,
      "granularity": "example",
      "max_orders": 1
    }
  }
}
```

```json
{
  "days": 1,
  "granularity": "example",
  "analyzedOrders": 1,
  "totalGmv": 19.9,
  "totalEstimatedRebate": 19.9,
  "totalRealRebate": 19.9,
  "points": [
    null
  ],
  "insights": [
    "example"
  ],
  "dataLimitations": [
    "example"
  ],
  "error": "example"
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。 身份隔离：会员编号必须来自服务端可信 `ToolContext.LOGIN_USER_ID`，拒绝任何入参伪造身份。

### 4.2.7 `cps_compare_prices`

- **接口名称与用途**：`cps_compare_prices` — 跨平台或单平台比价，按券后价、返利金额和到手净价推荐最优商品
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpsComparePricesToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsComparePricesToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `keyword` | Tool Args | `String` | 是 | 无 | 要比价的商品关键词，例如：iPhone 16、耐克 Air Max 2024 |
| `top_n` | Tool Args | `Integer` | 否 | 无 | 每个平台返回前N条结果参与比价，默认5，最大10 |
| `platform_code` | Tool Args | `String` | 否 | 无 | 指定单个平台进行平台内比价；不传则跨全平台聚合比价 |
| `vendor_code` | Tool Args | `String` | 否 | 无 | API供应商编码；仅指定 platform_code 时生效，不填则使用平台默认供应商 |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `total` | `Integer` | 参与比价的商品总数 |
| `cheapest` | `PriceItem` | 价格最低的商品 |
| `cheapest.goodsId` | `String` | 平台商品ID |
| `cheapest.platformCode` | `String` | 平台编码 |
| `cheapest.title` | `String` | 商品标题 |
| `cheapest.mainPic` | `String` | 商品主图 |
| `cheapest.originalPrice` | `BigDecimal` | 原价（元） |
| `cheapest.actualPrice` | `BigDecimal` | 券后价（元） |
| `cheapest.couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `cheapest.couponConditions` | `BigDecimal` | 优惠券使用门槛（元） |
| `cheapest.couponStartTime` | `String` | 优惠券开始时间 |
| `cheapest.couponEndTime` | `String` | 优惠券结束时间 |
| `cheapest.commissionAmount` | `BigDecimal` | 预估佣金（元） |
| `cheapest.netPrice` | `BigDecimal` | 扣除返利后实付（元）= 券后价 - 佣金 |
| `cheapest.monthSales` | `Long` | 月销量 |
| `cheapest.goodsSign` | `String` | 商品goodsSign（拼多多转链必填） |
| `cheapest.vendorCode` | `String` | 搜索结果所属 API 供应商 |
| `highestRebate` | `PriceItem` | 返利最高的商品 |
| `highestRebate.goodsId` | `String` | 平台商品ID |
| `highestRebate.platformCode` | `String` | 平台编码 |
| `highestRebate.title` | `String` | 商品标题 |
| `highestRebate.mainPic` | `String` | 商品主图 |
| `highestRebate.originalPrice` | `BigDecimal` | 原价（元） |
| `highestRebate.actualPrice` | `BigDecimal` | 券后价（元） |
| `highestRebate.couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `highestRebate.couponConditions` | `BigDecimal` | 优惠券使用门槛（元） |
| `highestRebate.couponStartTime` | `String` | 优惠券开始时间 |
| `highestRebate.couponEndTime` | `String` | 优惠券结束时间 |
| `highestRebate.commissionAmount` | `BigDecimal` | 预估佣金（元） |
| `highestRebate.netPrice` | `BigDecimal` | 扣除返利后实付（元）= 券后价 - 佣金 |
| `highestRebate.monthSales` | `Long` | 月销量 |
| `highestRebate.goodsSign` | `String` | 商品goodsSign（拼多多转链必填） |
| `highestRebate.vendorCode` | `String` | 搜索结果所属 API 供应商 |
| `bestValue` | `PriceItem` | 综合最优（价格-返利实付最低） |
| `bestValue.goodsId` | `String` | 平台商品ID |
| `bestValue.platformCode` | `String` | 平台编码 |
| `bestValue.title` | `String` | 商品标题 |
| `bestValue.mainPic` | `String` | 商品主图 |
| `bestValue.originalPrice` | `BigDecimal` | 原价（元） |
| `bestValue.actualPrice` | `BigDecimal` | 券后价（元） |
| `bestValue.couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `bestValue.couponConditions` | `BigDecimal` | 优惠券使用门槛（元） |
| `bestValue.couponStartTime` | `String` | 优惠券开始时间 |
| `bestValue.couponEndTime` | `String` | 优惠券结束时间 |
| `bestValue.commissionAmount` | `BigDecimal` | 预估佣金（元） |
| `bestValue.netPrice` | `BigDecimal` | 扣除返利后实付（元）= 券后价 - 佣金 |
| `bestValue.monthSales` | `Long` | 月销量 |
| `bestValue.goodsSign` | `String` | 商品goodsSign（拼多多转链必填） |
| `bestValue.vendorCode` | `String` | 搜索结果所属 API 供应商 |
| `items` | `List<PriceItem>` | 完整比价列表（按实付价升序） |
| `items[].goodsId` | `String` | 平台商品ID |
| `items[].platformCode` | `String` | 平台编码 |
| `items[].title` | `String` | 商品标题 |
| `items[].mainPic` | `String` | 商品主图 |
| `items[].originalPrice` | `BigDecimal` | 原价（元） |
| `items[].actualPrice` | `BigDecimal` | 券后价（元） |
| `items[].couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `items[].couponConditions` | `BigDecimal` | 优惠券使用门槛（元） |
| `items[].couponStartTime` | `String` | 优惠券开始时间 |
| `items[].couponEndTime` | `String` | 优惠券结束时间 |
| `items[].commissionAmount` | `BigDecimal` | 预估佣金（元） |
| `items[].netPrice` | `BigDecimal` | 扣除返利后实付（元）= 券后价 - 佣金 |
| `items[].monthSales` | `Long` | 月销量 |
| `items[].goodsSign` | `String` | 商品goodsSign（拼多多转链必填） |
| `items[].vendorCode` | `String` | 搜索结果所属 API 供应商 |
| `error` | `String` | 错误信息 |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 7,
  "method": "tools/call",
  "params": {
    "name": "cps_compare_prices",
    "arguments": {
      "keyword": "无线蓝牙耳机",
      "top_n": 1,
      "platform_code": "taobao",
      "vendor_code": "dataoke"
    }
  }
}
```

```json
{
  "total": 1,
  "cheapest": {
    "goodsId": "example",
    "platformCode": "taobao",
    "title": "示例名称",
    "mainPic": "example",
    "originalPrice": 19.9,
    "actualPrice": 19.9,
    "couponPrice": 19.9,
    "couponConditions": 19.9,
    "couponStartTime": "example",
    "couponEndTime": "example",
    "commissionAmount": 19.9,
    "netPrice": 19.9,
    "monthSales": 100,
    "goodsSign": "example",
    "vendorCode": "dataoke"
  },
  "highestRebate": {
    "goodsId": "example",
    "platformCode": "taobao",
    "title": "示例名称",
    "mainPic": "example",
    "originalPrice": 19.9,
    "actualPrice": 19.9,
    "couponPrice": 19.9,
    "couponConditions": 19.9,
    "couponStartTime": "example",
    "couponEndTime": "example",
    "commissionAmount": 19.9,
    "netPrice": 19.9,
    "monthSales": 100,
    "goodsSign": "example",
    "vendorCode": "dataoke"
  },
  "bestValue": {
    "goodsId": "example",
    "platformCode": "taobao",
    "title": "示例名称",
    "mainPic": "example",
    "originalPrice": 19.9,
    "actualPrice": 19.9,
    "couponPrice": 19.9,
    "couponConditions": 19.9,
    "couponStartTime": "example",
    "couponEndTime": "example",
    "commissionAmount": 19.9,
    "netPrice": 19.9,
    "monthSales": 100,
    "goodsSign": "example",
    "vendorCode": "dataoke"
  },
  "items": [
    {
      "goodsId": "example",
      "platformCode": "taobao",
      "title": "示例名称",
      "mainPic": "example",
      "originalPrice": 19.9,
      "actualPrice": 19.9,
      "couponPrice": 19.9,
      "couponConditions": 19.9,
      "couponStartTime": "example",
      "couponEndTime": "example",
      "commissionAmount": 19.9,
      "netPrice": 19.9,
      "monthSales": 100,
      "goodsSign": "example",
      "vendorCode": "dataoke"
    }
  ],
  "error": "example"
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。

### 4.2.8 `cps_generate_link`

- **接口名称与用途**：`cps_generate_link` — 为指定商品生成 CPS 推广/返利链接，返回短链、长链、淘口令、券后价、优惠券和预估返利
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpsGenerateLinkToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsGenerateLinkToolFunction.java`）
- **鉴权与风险分级**：`ATTRIBUTION_WRITE`（受控归因/转链写操作，自测需 `allowMutation=true`）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platform_code` | Tool Args | `String` | 是 | 无 | 平台编码：taobao=淘宝、jd=京东、pdd=拼多多、douyin=抖音 |
| `goods_id` | Tool Args | `String` | 是 | 无 | 平台商品ID，从搜索/比价结果的 goodsId 字段获取 |
| `goods_sign` | Tool Args | `String` | 否 | 无 | 商品goodsSign（拼多多必填，其他平台可不填），从搜索结果的 goodsSign 字段获取 |
| `member_id` | Tool Args | `Long` | 否 | 无 | 兼容字段，不作为归因依据；会员身份只接受可信 ToolContext |
| `adzone_id` | Tool Args | `String` | 否 | 无 | 推广位ID，不填则使用平台默认推广位 |
| `vendor_code` | Tool Args | `String` | 否 | 无 | API供应商编码，不填则使用平台默认供应商 |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `shortUrl` | `String` | 推广短链接（优先） |
| `longUrl` | `String` | 推广长链接 |
| `tpwd` | `String` | 淘口令（淘宝专用） |
| `mobileUrl` | `String` | 移动端链接（拼多多专用） |
| `actualPrice` | `BigDecimal` | 券后价（元） |
| `commissionRate` | `BigDecimal` | 佣金比例（%） |
| `commissionAmount` | `BigDecimal` | 预估佣金（元） |
| `couponInfo` | `String` | 券信息描述 |
| `promotionUrl` | `String` | 推荐直接展示给用户的推广链接，按短链、移动链接、长链优先级选择 |
| `commandLabel` | `String` | 平台口令名称，例如淘口令 |
| `command` | `String` | 平台真实返回的口令；无口令时为null |
| `errorCode` | `String` | 上游错误码（成功时为null） |
| `error` | `String` | 错误信息 |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 8,
  "method": "tools/call",
  "params": {
    "name": "cps_generate_link",
    "arguments": {
      "platform_code": "taobao",
      "goods_id": "example",
      "goods_sign": "example",
      "member_id": 1001,
      "adzone_id": "example",
      "vendor_code": "dataoke"
    }
  }
}
```

```json
{
  "shortUrl": "https://s.click.taobao.com/demo123",
  "longUrl": "https://s.click.taobao.com/demo123",
  "tpwd": "example",
  "mobileUrl": "https://s.click.taobao.com/demo123",
  "actualPrice": 19.9,
  "commissionRate": 0.15,
  "commissionAmount": 19.9,
  "couponInfo": "example",
  "promotionUrl": "https://s.click.taobao.com/demo123",
  "commandLabel": "example",
  "command": "example",
  "errorCode": "DEMO_CODE",
  "error": "example"
}
```
- **关键业务规则 / 幂等 / 安全备注**：受控归因写操作：仅生成推广/跟踪链接并记录归因日志，不直接变更会员返利余额；自测调用时须在签名信封中显式声明 `allowMutation=true`。 身份隔离：会员编号必须来自服务端可信 `ToolContext.LOGIN_USER_ID`，拒绝任何入参伪造身份。

### 4.2.9 `cps_query_orders`

- **接口名称与用途**：`cps_query_orders` — 查询当前可信会员上下文下的 CPS 订单和返利状态
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpsQueryOrdersToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsQueryOrdersToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platform_code` | Tool Args | `String` | 否 | 无 | 筛选平台编码：taobao=淘宝、jd=京东、pdd=拼多多、douyin=抖音。不填则查所有平台 |
| `order_status` | Tool Args | `String` | 否 | 无 | 筛选订单状态：ordered=已下单、paid=已付款、received=已收货、settled=已结算、rebate_received=已到账、refunded=已退款、invalid=已失效。不填则查所有状态 |
| `page_no` | Tool Args | `Integer` | 否 | 无 | 页码，从1开始，默认1 |
| `page_size` | Tool Args | `Integer` | 否 | 无 | 每页数量，默认10，最大20 |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `total` | `Long` | 总记录数 |
| `orders` | `List<OrderVO>` | 订单列表 |
| `orders[].id` | `Long` | 订单ID |
| `orders[].platformCode` | `String` | 平台编码 |
| `orders[].platformOrderId` | `String` | 平台订单号 |
| `orders[].itemTitle` | `String` | 商品标题 |
| `orders[].itemPic` | `String` | 商品主图 |
| `orders[].finalPrice` | `BigDecimal` | 券后价（元） |
| `orders[].estimateRebate` | `BigDecimal` | 预估返利金额（元） |
| `orders[].realRebate` | `BigDecimal` | 实际返利金额（元） |
| `orders[].orderStatus` | `String` | 订单状态 |
| `orders[].rebateTime` | `LocalDateTime` | 返利入账时间 |
| `orders[].createTime` | `LocalDateTime` | 创建时间 |
| `error` | `String` | 错误信息 |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 9,
  "method": "tools/call",
  "params": {
    "name": "cps_query_orders",
    "arguments": {
      "platform_code": "taobao",
      "order_status": "SUCCESS",
      "page_no": 1,
      "page_size": 1
    }
  }
}
```

```json
{
  "total": 100,
  "orders": [
    {
      "id": 1001,
      "platformCode": "taobao",
      "platformOrderId": "taobao",
      "itemTitle": "示例名称",
      "itemPic": "example",
      "finalPrice": 19.9,
      "estimateRebate": 19.9,
      "realRebate": 19.9,
      "orderStatus": "SUCCESS",
      "rebateTime": 1764576000000,
      "createTime": 1764576000000
    }
  ],
  "error": "example"
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。 身份隔离：会员编号必须来自服务端可信 `ToolContext.LOGIN_USER_ID`，拒绝任何入参伪造身份。

### 4.2.10 `cps_get_rebate_summary`

- **接口名称与用途**：`cps_get_rebate_summary` — 查询当前可信会员上下文下的返利账户汇总、可用返利、待结算返利和近期记录
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpsGetRebateSummaryToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsGetRebateSummaryToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `recent_count` | Tool Args | `Integer` | 否 | 无 | 查询最近N条返利记录，默认5，最大20 |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `availableBalance` | `BigDecimal` | 可用余额（元） |
| `frozenBalance` | `BigDecimal` | 冻结余额（元） |
| `totalRebate` | `BigDecimal` | 累计返利总额（元） |
| `withdrawnAmount` | `BigDecimal` | 已提现金额（元） |
| `accountStatus` | `String` | 账户状态（normal=正常, frozen=冻结） |
| `recentRecords` | `List<RecentRebateVO>` | 最近返利记录 |
| `recentRecords[].itemTitle` | `String` | 商品标题 |
| `recentRecords[].platformCode` | `String` | 平台编码 |
| `recentRecords[].rebateAmount` | `BigDecimal` | 返利金额（元） |
| `recentRecords[].rebateType` | `String` | 返利类型（rebate=返利入账, reverse=退款扣回） |
| `recentRecords[].rebateStatus` | `String` | 返利状态 |
| `recentRecords[].createTime` | `java.time.LocalDateTime` | 创建时间 |
| `error` | `String` | 错误信息 |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 10,
  "method": "tools/call",
  "params": {
    "name": "cps_get_rebate_summary",
    "arguments": {
      "recent_count": 1
    }
  }
}
```

```json
{
  "availableBalance": 19.9,
  "frozenBalance": 19.9,
  "totalRebate": 19.9,
  "withdrawnAmount": 19.9,
  "accountStatus": "SUCCESS",
  "recentRecords": [
    {
      "itemTitle": "示例名称",
      "platformCode": "taobao",
      "rebateAmount": 19.9,
      "rebateType": "example",
      "rebateStatus": "SUCCESS",
      "createTime": null
    }
  ],
  "error": "example"
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。 身份隔离：会员编号必须来自服务端可信 `ToolContext.LOGIN_USER_ID`，拒绝任何入参伪造身份。

### 4.2.11 `cps_recommend_by_scene`

- **接口名称与用途**：`cps_recommend_by_scene` — 按 AIoT 或自然语言场景需求推荐 CPS 商品，返回价格、优惠券、佣金和推荐原因
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpsRecommendBySceneToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsRecommendBySceneToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `tenant_id` | Tool Args | `String` | 是 | 无 | 关联对象编号 `tenant_id` [待补充业务语义] |
| `user_id` | Tool Args | `Long` | 是 | 无 | 关联对象编号 `user_id` [待补充业务语义] |
| `scene_code` | Tool Args | `String` | 是 | 无 | 业务字段 `scene_code` [待补充业务语义] |
| `device_type` | Tool Args | `String` | 否 | 无 | 业务字段 `device_type` [待补充业务语义] |
| `problem_description` | Tool Args | `String` | 否 | 无 | 业务字段 `problem_description` [待补充业务语义] |
| `keywords` | Tool Args | `List<String>` | 是 | 无 | 业务字段 `keywords` [待补充业务语义] |
| `budget_min` | Tool Args | `BigDecimal` | 否 | 无 | 业务字段 `budget_min` [待补充业务语义] |
| `budget_max` | Tool Args | `BigDecimal` | 否 | 无 | 业务字段 `budget_max` [待补充业务语义] |
| `platforms` | Tool Args | `List<String>` | 否 | 无 | 业务字段 `platforms` [待补充业务语义] |
| `sort_by` | Tool Args | `String` | 否 | 无 | best_value/low_price/high_rebate |
| `rebate_owner_type` | Tool Args | `String` | 否 | 无 | 业务字段 `rebate_owner_type` [待补充业务语义] |
- **响应体结构表（返回值类型：`OpenApiCpsSceneRecommendRespVO`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `sceneCode` | `String` | 业务字段 `sceneCode` [待补充业务语义] |
| `rebateOwnerType` | `String` | 业务字段 `rebateOwnerType` [待补充业务语义] |
| `recommendations` | `List<RecommendationVO>` | 业务字段 `recommendations` [待补充业务语义] |
| `recommendations[].platform` | `String` | 业务字段 `platform` [待补充业务语义] |
| `recommendations[].goodsId` | `String` | 平台商品编号 |
| `recommendations[].goodsSign` | `String` | 业务字段 `goodsSign` [待补充业务语义] |
| `recommendations[].title` | `String` | 标题 |
| `recommendations[].mainPic` | `String` | 业务字段 `mainPic` [待补充业务语义] |
| `recommendations[].price` | `BigDecimal` | 业务字段 `price` [待补充业务语义] |
| `recommendations[].commissionRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `recommendations[].estimatedRebate` | `BigDecimal` | 业务字段 `estimatedRebate` [待补充业务语义] |
| `recommendations[].reason` | `String` | 业务字段 `reason` [待补充业务语义] |
| `recommendations[].promotionUrl` | `String` | 业务字段 `promotionUrl` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 11,
  "method": "tools/call",
  "params": {
    "name": "cps_recommend_by_scene",
    "arguments": {
      "tenant_id": "example",
      "user_id": 1001,
      "scene_code": "DEMO_CODE",
      "device_type": "example",
      "problem_description": "example",
      "keywords": [
        "无线蓝牙耳机"
      ],
      "budget_min": 19.9,
      "budget_max": 19.9,
      "platforms": [
        "taobao"
      ],
      "sort_by": "example",
      "rebate_owner_type": "example"
    }
  }
}
```

```json
{
  "sceneCode": "DEMO_CODE",
  "rebateOwnerType": "example",
  "recommendations": [
    {
      "platform": "taobao",
      "goodsId": "example",
      "goodsSign": "example",
      "title": "示例名称",
      "mainPic": "example",
      "price": 19.9,
      "commissionRate": 0.15,
      "estimatedRebate": 19.9,
      "reason": "example",
      "promotionUrl": "https://s.click.taobao.com/demo123"
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。

### 4.2.12 `cps_purchase_decision`

- **接口名称与用途**：`cps_purchase_decision` — 基于 CPS 候选商品和外部证据生成购买决策建议，可返回价格、优惠券、返利和推荐理由
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpsPurchaseDecisionToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsPurchaseDecisionToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `need` | Tool Args | `String` | 是 | 无 | 购买需求，例如：给 iPhone 16 买一个防摔手机壳 |
| `scenario` | Tool Args | `String` | 否 | 无 | 使用场景，例如：日常通勤、办公室采购、AIoT 设备维护 |
| `budget_min` | Tool Args | `BigDecimal` | 否 | 无 | 最低预算（元） |
| `budget_max` | Tool Args | `BigDecimal` | 否 | 无 | 最高预算（元） |
| `preferred_platforms` | Tool Args | `List<String>` | 否 | 无 | 偏好的平台编码列表：taobao、jd、pdd、douyin 等；为空时搜索全平台 |
| `decision_mode` | Tool Args | `String` | 否 | 无 | 决策模式：best_value=综合价值、low_price=低价、high_rebate=高返利、reliable_shop=可信店铺 |
| `generate_link` | Tool Args | `Boolean` | 否 | 无 | 是否为推荐商品生成 CPS 推广链接；只有存在可信登录上下文时才会转链 |
- **响应体结构表（返回值类型：`CpsPurchaseDecisionResponse`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `summary` | `String` | 业务字段 `summary` [待补充业务语义] |
| `bestChoice` | `DecisionItem` | 业务字段 `bestChoice` [待补充业务语义] |
| `bestChoice.goodsId` | `String` | 平台商品编号 |
| `bestChoice.goodsSign` | `String` | 业务字段 `goodsSign` [待补充业务语义] |
| `bestChoice.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `bestChoice.vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `bestChoice.title` | `String` | 标题 |
| `bestChoice.mainPic` | `String` | 业务字段 `mainPic` [待补充业务语义] |
| `bestChoice.actualPrice` | `BigDecimal` | 业务字段 `actualPrice` [待补充业务语义] |
| `bestChoice.estimatedRebate` | `BigDecimal` | 业务字段 `estimatedRebate` [待补充业务语义] |
| `bestChoice.netPrice` | `BigDecimal` | 业务字段 `netPrice` [待补充业务语义] |
| `bestChoice.shopName` | `String` | 业务字段 `shopName` [待补充业务语义] |
| `bestChoice.decisionScore` | `Integer` | 业务字段 `decisionScore` [待补充业务语义] |
| `bestChoice.reasons` | `List<String>` | 业务字段 `reasons` [待补充业务语义] |
| `bestChoice.promotionUrl` | `String` | 业务字段 `promotionUrl` [待补充业务语义] |
| `bestChoice.linkError` | `String` | 业务字段 `linkError` [待补充业务语义] |
| `alternatives` | `List<DecisionItem>` | 业务字段 `alternatives` [待补充业务语义] |
| `alternatives[].goodsId` | `String` | 平台商品编号 |
| `alternatives[].goodsSign` | `String` | 业务字段 `goodsSign` [待补充业务语义] |
| `alternatives[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `alternatives[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `alternatives[].title` | `String` | 标题 |
| `alternatives[].mainPic` | `String` | 业务字段 `mainPic` [待补充业务语义] |
| `alternatives[].actualPrice` | `BigDecimal` | 业务字段 `actualPrice` [待补充业务语义] |
| `alternatives[].estimatedRebate` | `BigDecimal` | 业务字段 `estimatedRebate` [待补充业务语义] |
| `alternatives[].netPrice` | `BigDecimal` | 业务字段 `netPrice` [待补充业务语义] |
| `alternatives[].shopName` | `String` | 业务字段 `shopName` [待补充业务语义] |
| `alternatives[].decisionScore` | `Integer` | 业务字段 `decisionScore` [待补充业务语义] |
| `alternatives[].reasons` | `List<String>` | 业务字段 `reasons` [待补充业务语义] |
| `alternatives[].promotionUrl` | `String` | 业务字段 `promotionUrl` [待补充业务语义] |
| `alternatives[].linkError` | `String` | 业务字段 `linkError` [待补充业务语义] |
| `evidence` | `EvidenceVO` | 业务字段 `evidence` [待补充业务语义]；默认 `EvidenceVO.empty()` |
| `evidence.hainaGraph` | `List<HainaGraphVO>` | 业务字段 `hainaGraph` [待补充业务语义] |
| `evidence.hainaDiscounts` | `List<HainaDiscountVO>` | 业务字段 `hainaDiscounts` [待补充业务语义] |
| `evidence.hainaProducts` | `List<HainaProductVO>` | 业务字段 `hainaProducts` [待补充业务语义] |
| `evidence.cpsCandidates` | `List<CpsCandidateVO>` | 业务字段 `cpsCandidates` [待补充业务语义] |
| `risks` | `List<String>` | 业务字段 `risks` [待补充业务语义] |
| `hainaAvailable` | `Boolean` | 业务字段 `hainaAvailable` [待补充业务语义] |
| `hainaUnavailableReason` | `String` | 业务字段 `hainaUnavailableReason` [待补充业务语义] |
| `error` | `String` | 业务字段 `error` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 12,
  "method": "tools/call",
  "params": {
    "name": "cps_purchase_decision",
    "arguments": {
      "need": "example",
      "scenario": "example",
      "budget_min": 19.9,
      "budget_max": 19.9,
      "preferred_platforms": [
        "taobao"
      ],
      "decision_mode": "example",
      "generate_link": true
    }
  }
}
```

```json
{
  "summary": "example",
  "bestChoice": {
    "goodsId": "example",
    "goodsSign": "example",
    "platformCode": "taobao",
    "vendorCode": "dataoke",
    "title": "示例名称",
    "mainPic": "example",
    "actualPrice": 19.9,
    "estimatedRebate": 19.9,
    "netPrice": 19.9,
    "shopName": "示例名称",
    "decisionScore": 1,
    "reasons": [
      "example"
    ],
    "promotionUrl": "https://s.click.taobao.com/demo123",
    "linkError": "https://s.click.taobao.com/demo123"
  },
  "alternatives": [
    {
      "goodsId": "example",
      "goodsSign": "example",
      "platformCode": "taobao",
      "vendorCode": "dataoke",
      "title": "示例名称",
      "mainPic": "example",
      "actualPrice": 19.9,
      "estimatedRebate": 19.9,
      "netPrice": 19.9,
      "shopName": "示例名称",
      "decisionScore": 1,
      "reasons": [
        "example"
      ],
      "promotionUrl": "https://s.click.taobao.com/demo123",
      "linkError": "https://s.click.taobao.com/demo123"
    }
  ],
  "evidence": {
    "hainaGraph": [
      null
    ],
    "hainaDiscounts": [
      null
    ],
    "hainaProducts": [
      null
    ],
    "cpsCandidates": [
      null
    ]
  },
  "risks": [
    "example"
  ],
  "hainaAvailable": true,
  "hainaUnavailableReason": "example",
  "error": "example"
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。 身份隔离：会员编号必须来自服务端可信 `ToolContext.LOGIN_USER_ID`，拒绝任何入参伪造身份。

### 4.2.13 `cps_promotion_strategy_advice`

- **接口名称与用途**：`cps_promotion_strategy_advice` — 根据商品需求、人群、渠道、价格、优惠券、返利和归因约束生成 CPS 推广策略建议
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpsPromotionStrategyAdviceToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsPromotionStrategyAdviceToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `product_need` | Tool Args | `String` | 是 | 无 | Product or category to promote |
| `campaign_goal` | Tool Args | `String` | 否 | 无 | Promotion goal such as increase conversion, clear inventory, or maximize rebate |
| `target_audience` | Tool Args | `String` | 否 | 无 | Audience segment for the promotion |
| `content_channel` | Tool Args | `String` | 否 | 无 | Distribution channel such as WeChat group, short video, blog, or app push |
| `budget_min` | Tool Args | `BigDecimal` | 否 | 无 | Minimum acceptable item price |
| `budget_max` | Tool Args | `BigDecimal` | 否 | 无 | Maximum acceptable item price |
| `preferred_platforms` | Tool Args | `List<String>` | 否 | 无 | Preferred CPS platform codes |
| `decision_mode` | Tool Args | `String` | 否 | 无 | best_value, low_price, high_rebate, or reliable_shop |
| `generate_link` | Tool Args | `Boolean` | 否 | 无 | Whether to generate a promotion link using trusted ToolContext identity |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `strategySummary` | `String` | 业务字段 `strategySummary` [待补充业务语义] |
| `recommendedGoods` | `CpsPurchaseDecisionResponse.DecisionItem` | 业务字段 `recommendedGoods` [待补充业务语义] |
| `recommendedGoods.goodsId` | `String` | 平台商品编号 |
| `recommendedGoods.goodsSign` | `String` | 业务字段 `goodsSign` [待补充业务语义] |
| `recommendedGoods.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `recommendedGoods.vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `recommendedGoods.title` | `String` | 标题 |
| `recommendedGoods.mainPic` | `String` | 业务字段 `mainPic` [待补充业务语义] |
| `recommendedGoods.actualPrice` | `BigDecimal` | 业务字段 `actualPrice` [待补充业务语义] |
| `recommendedGoods.estimatedRebate` | `BigDecimal` | 业务字段 `estimatedRebate` [待补充业务语义] |
| `recommendedGoods.netPrice` | `BigDecimal` | 业务字段 `netPrice` [待补充业务语义] |
| `recommendedGoods.shopName` | `String` | 业务字段 `shopName` [待补充业务语义] |
| `recommendedGoods.decisionScore` | `Integer` | 业务字段 `decisionScore` [待补充业务语义] |
| `recommendedGoods.reasons` | `List<String>` | 业务字段 `reasons` [待补充业务语义] |
| `recommendedGoods.promotionUrl` | `String` | 业务字段 `promotionUrl` [待补充业务语义] |
| `recommendedGoods.linkError` | `String` | 业务字段 `linkError` [待补充业务语义] |
| `alternatives` | `List<CpsPurchaseDecisionResponse.DecisionItem>` | 业务字段 `alternatives` [待补充业务语义] |
| `alternatives[].goodsId` | `String` | 平台商品编号 |
| `alternatives[].goodsSign` | `String` | 业务字段 `goodsSign` [待补充业务语义] |
| `alternatives[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `alternatives[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `alternatives[].title` | `String` | 标题 |
| `alternatives[].mainPic` | `String` | 业务字段 `mainPic` [待补充业务语义] |
| `alternatives[].actualPrice` | `BigDecimal` | 业务字段 `actualPrice` [待补充业务语义] |
| `alternatives[].estimatedRebate` | `BigDecimal` | 业务字段 `estimatedRebate` [待补充业务语义] |
| `alternatives[].netPrice` | `BigDecimal` | 业务字段 `netPrice` [待补充业务语义] |
| `alternatives[].shopName` | `String` | 业务字段 `shopName` [待补充业务语义] |
| `alternatives[].decisionScore` | `Integer` | 业务字段 `decisionScore` [待补充业务语义] |
| `alternatives[].reasons` | `List<String>` | 业务字段 `reasons` [待补充业务语义] |
| `alternatives[].promotionUrl` | `String` | 业务字段 `promotionUrl` [待补充业务语义] |
| `alternatives[].linkError` | `String` | 业务字段 `linkError` [待补充业务语义] |
| `promotionActions` | `List<String>` | 业务字段 `promotionActions` [待补充业务语义] |
| `copyAngles` | `List<String>` | 业务字段 `copyAngles` [待补充业务语义] |
| `riskNotes` | `List<String>` | 业务字段 `riskNotes` [待补充业务语义] |
| `decisionEvidence` | `CpsPurchaseDecisionResponse` | 业务字段 `decisionEvidence` [待补充业务语义] |
| `decisionEvidence.summary` | `String` | 业务字段 `summary` [待补充业务语义] |
| `decisionEvidence.bestChoice` | `DecisionItem` | 业务字段 `bestChoice` [待补充业务语义] |
| `decisionEvidence.bestChoice.goodsId` | `String` | 平台商品编号 |
| `decisionEvidence.bestChoice.goodsSign` | `String` | 业务字段 `goodsSign` [待补充业务语义] |
| `decisionEvidence.bestChoice.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `decisionEvidence.bestChoice.vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `decisionEvidence.bestChoice.title` | `String` | 标题 |
| `decisionEvidence.bestChoice.mainPic` | `String` | 业务字段 `mainPic` [待补充业务语义] |
| `decisionEvidence.bestChoice.actualPrice` | `BigDecimal` | 业务字段 `actualPrice` [待补充业务语义] |
| `decisionEvidence.bestChoice.estimatedRebate` | `BigDecimal` | 业务字段 `estimatedRebate` [待补充业务语义] |
| `decisionEvidence.bestChoice.netPrice` | `BigDecimal` | 业务字段 `netPrice` [待补充业务语义] |
| `decisionEvidence.bestChoice.shopName` | `String` | 业务字段 `shopName` [待补充业务语义] |
| `decisionEvidence.bestChoice.decisionScore` | `Integer` | 业务字段 `decisionScore` [待补充业务语义] |
| `decisionEvidence.bestChoice.reasons` | `List<String>` | 业务字段 `reasons` [待补充业务语义] |
| `decisionEvidence.bestChoice.promotionUrl` | `String` | 业务字段 `promotionUrl` [待补充业务语义] |
| `decisionEvidence.bestChoice.linkError` | `String` | 业务字段 `linkError` [待补充业务语义] |
| `decisionEvidence.alternatives` | `List<DecisionItem>` | 业务字段 `alternatives` [待补充业务语义] |
| `decisionEvidence.alternatives[].goodsId` | `String` | 平台商品编号 |
| `decisionEvidence.alternatives[].goodsSign` | `String` | 业务字段 `goodsSign` [待补充业务语义] |
| `decisionEvidence.alternatives[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `decisionEvidence.alternatives[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `decisionEvidence.alternatives[].title` | `String` | 标题 |
| `decisionEvidence.alternatives[].mainPic` | `String` | 业务字段 `mainPic` [待补充业务语义] |
| `decisionEvidence.alternatives[].actualPrice` | `BigDecimal` | 业务字段 `actualPrice` [待补充业务语义] |
| `decisionEvidence.alternatives[].estimatedRebate` | `BigDecimal` | 业务字段 `estimatedRebate` [待补充业务语义] |
| `decisionEvidence.alternatives[].netPrice` | `BigDecimal` | 业务字段 `netPrice` [待补充业务语义] |
| `decisionEvidence.alternatives[].shopName` | `String` | 业务字段 `shopName` [待补充业务语义] |
| `decisionEvidence.alternatives[].decisionScore` | `Integer` | 业务字段 `decisionScore` [待补充业务语义] |
| `decisionEvidence.alternatives[].reasons` | `List<String>` | 业务字段 `reasons` [待补充业务语义] |
| `decisionEvidence.alternatives[].promotionUrl` | `String` | 业务字段 `promotionUrl` [待补充业务语义] |
| `decisionEvidence.alternatives[].linkError` | `String` | 业务字段 `linkError` [待补充业务语义] |
| `decisionEvidence.evidence` | `EvidenceVO` | 业务字段 `evidence` [待补充业务语义]；默认 `EvidenceVO.empty()` |
| `decisionEvidence.evidence.hainaGraph` | `List<HainaGraphVO>` | 业务字段 `hainaGraph` [待补充业务语义] |
| `decisionEvidence.evidence.hainaDiscounts` | `List<HainaDiscountVO>` | 业务字段 `hainaDiscounts` [待补充业务语义] |
| `decisionEvidence.evidence.hainaProducts` | `List<HainaProductVO>` | 业务字段 `hainaProducts` [待补充业务语义] |
| `decisionEvidence.evidence.cpsCandidates` | `List<CpsCandidateVO>` | 业务字段 `cpsCandidates` [待补充业务语义] |
| `decisionEvidence.risks` | `List<String>` | 业务字段 `risks` [待补充业务语义] |
| `decisionEvidence.hainaAvailable` | `Boolean` | 业务字段 `hainaAvailable` [待补充业务语义] |
| `decisionEvidence.hainaUnavailableReason` | `String` | 业务字段 `hainaUnavailableReason` [待补充业务语义] |
| `decisionEvidence.error` | `String` | 业务字段 `error` [待补充业务语义] |
| `error` | `String` | 业务字段 `error` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 13,
  "method": "tools/call",
  "params": {
    "name": "cps_promotion_strategy_advice",
    "arguments": {
      "product_need": "example",
      "campaign_goal": "example",
      "target_audience": "example",
      "content_channel": "帮我找一款 200 元以内高返利无线耳机",
      "budget_min": 19.9,
      "budget_max": 19.9,
      "preferred_platforms": [
        "taobao"
      ],
      "decision_mode": "example",
      "generate_link": true
    }
  }
}
```

```json
{
  "strategySummary": "example",
  "recommendedGoods": {
    "goodsId": "example",
    "goodsSign": "example",
    "platformCode": "taobao",
    "vendorCode": "dataoke",
    "title": "示例名称",
    "mainPic": "example",
    "actualPrice": 19.9,
    "estimatedRebate": 19.9,
    "netPrice": 19.9,
    "shopName": "示例名称",
    "decisionScore": 1,
    "reasons": [
      "example"
    ],
    "promotionUrl": "https://s.click.taobao.com/demo123",
    "linkError": "https://s.click.taobao.com/demo123"
  },
  "alternatives": [
    {
      "goodsId": "example",
      "goodsSign": "example",
      "platformCode": "taobao",
      "vendorCode": "dataoke",
      "title": "示例名称",
      "mainPic": "example",
      "actualPrice": 19.9,
      "estimatedRebate": 19.9,
      "netPrice": 19.9,
      "shopName": "示例名称",
      "decisionScore": 1,
      "reasons": [
        "example"
      ],
      "promotionUrl": "https://s.click.taobao.com/demo123",
      "linkError": "https://s.click.taobao.com/demo123"
    }
  ],
  "promotionActions": [
    "example"
  ],
  "copyAngles": [
    "example"
  ],
  "riskNotes": [
    "example"
  ],
  "decisionEvidence": {
    "summary": "example",
    "bestChoice": {
      "goodsId": "example",
      "goodsSign": "example",
      "platformCode": "taobao",
      "vendorCode": "dataoke",
      "title": "示例名称",
      "mainPic": "example",
      "actualPrice": 19.9,
      "estimatedRebate": 19.9,
      "netPrice": 19.9,
      "shopName": "示例名称",
      "decisionScore": 1,
      "reasons": [],
      "promotionUrl": "https://s.click.taobao.com/demo123",
      "linkError": "https://s.click.taobao.com/demo123"
    },
    "alternatives": [
      {
        "goodsId": "example",
        "goodsSign": "example",
        "platformCode": "taobao",
        "vendorCode": "dataoke",
        "title": "示例名称",
        "mainPic": "example",
        "actualPrice": 19.9,
        "estimatedRebate": 19.9,
        "netPrice": 19.9,
        "shopName": "示例名称",
        "decisionScore": 1,
        "reasons": [],
        "promotionUrl": "https://s.click.taobao.com/demo123",
        "linkError": "https://s.click.taobao.com/demo123"
      }
    ],
    "evidence": {
      "hainaGraph": [],
      "hainaDiscounts": [],
      "hainaProducts": [],
      "cpsCandidates": []
    },
    "risks": [
      "example"
    ],
    "hainaAvailable": true,
    "hainaUnavailableReason": "example",
    "error": "example"
  },
  "error": "example"
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。 身份隔离：会员编号必须来自服务端可信 `ToolContext.LOGIN_USER_ID`，拒绝任何入参伪造身份。

### 4.2.14 `cps_explain_rebate`

- **接口名称与用途**：`cps_explain_rebate` — 解释 CPS 返利规则、计算优先级、冻结结算流程，并返回当前可信账户汇总
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpsExplainRebateToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsExplainRebateToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `question` | Tool Args | `String` | 否 | 无 | Natural-language rebate question |
| `recent_count` | Tool Args | `Integer` | 否 | 无 | Number of recent rebate records to include, default 5, max 20 |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `answer` | `String` | 业务字段 `answer` [待补充业务语义] |
| `calculationPriority` | `List<String>` | 业务字段 `calculationPriority` [待补充业务语义] |
| `settlementSteps` | `List<String>` | 业务字段 `settlementSteps` [待补充业务语义] |
| `accountSummary` | `AccountSummary` | 业务字段 `accountSummary` [待补充业务语义] |
| `recentRecords` | `List<CpsGetRebateSummaryToolFunction.Response.RecentRebateVO>` | 业务字段 `recentRecords` [待补充业务语义] |
| `recentRecords[].itemTitle` | `String` | 商品标题 |
| `recentRecords[].platformCode` | `String` | 平台编码 |
| `recentRecords[].rebateAmount` | `BigDecimal` | 返利金额（元） |
| `recentRecords[].rebateType` | `String` | 返利类型（rebate=返利入账, reverse=退款扣回） |
| `recentRecords[].rebateStatus` | `String` | 返利状态 |
| `recentRecords[].createTime` | `java.time.LocalDateTime` | 创建时间 |
| `warnings` | `List<String>` | 业务字段 `warnings` [待补充业务语义] |
| `error` | `String` | 业务字段 `error` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 14,
  "method": "tools/call",
  "params": {
    "name": "cps_explain_rebate",
    "arguments": {
      "question": "example",
      "recent_count": 1
    }
  }
}
```

```json
{
  "answer": "example",
  "calculationPriority": [
    "example"
  ],
  "settlementSteps": [
    "example"
  ],
  "accountSummary": null,
  "recentRecords": [
    {
      "itemTitle": "示例名称",
      "platformCode": "taobao",
      "rebateAmount": 19.9,
      "rebateType": "example",
      "rebateStatus": "SUCCESS",
      "createTime": null
    }
  ],
  "warnings": [
    "example"
  ],
  "error": "example"
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。

### 4.2.15 `cps_list_selection_themes`

- **接口名称与用途**：`cps_list_selection_themes` — 查询已发布选品主题
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpsListSelectionThemesToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsListSelectionThemesToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `keyword` | Tool Args | `String` | 否 | 无 | 主题名称、主题编码或标签关键词 |
| `promotion_event` | Tool Args | `String` | 否 | 无 | 大促标识，例如 618、双11、年货节 |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `reason` | `String` | 业务字段 `reason` [待补充业务语义] |
| `source` | `String` | 业务字段 `source` [待补充业务语义] |
| `themes` | `List<Theme>` | 业务字段 `themes` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 15,
  "method": "tools/call",
  "params": {
    "name": "cps_list_selection_themes",
    "arguments": {
      "keyword": "无线蓝牙耳机",
      "promotion_event": "example"
    }
  }
}
```

```json
{
  "status": "SUCCESS",
  "reason": "example",
  "source": "example",
  "themes": [
    null
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。

### 4.2.16 `cps_recommend_from_selection_theme`

- **接口名称与用途**：`cps_recommend_from_selection_theme` — 从已发布选品主题中推荐商品，默认只读返回价格、优惠券、佣金和推荐理由
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpsRecommendFromSelectionThemeToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsRecommendFromSelectionThemeToolFunction.java`）
- **鉴权与风险分级**：`ATTRIBUTION_WRITE`（受控归因/转链写操作，自测需 `allowMutation=true`）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `theme_id` | Tool Args | `Long` | 否 | 无 | 关联对象编号 `theme_id` [待补充业务语义] |
| `theme_code` | Tool Args | `String` | 否 | 无 | 业务字段 `theme_code` [待补充业务语义] |
| `limit` | Tool Args | `Integer` | 否 | 无 | 业务字段 `limit` [待补充业务语义] |
| `generate_link` | Tool Args | `Boolean` | 否 | 无 | 是否生成推广链接。默认 false |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `reason` | `String` | 业务字段 `reason` [待补充业务语义] |
| `source` | `String` | 业务字段 `source` [待补充业务语义] |
| `theme` | `Theme` | 业务字段 `theme` [待补充业务语义] |
| `items` | `List<Item>` | 业务字段 `items` [待补充业务语义] |
| `items[].inputIndex` | `Integer` | 原始输入下标 |
| `items[].originalContent` | `String` | 原始内容 |
| `items[].platformCode` | `String` | 所属平台编码，如 taobao, jd, pdd, meituan 等 |
| `items[].status` | `String` | 处理状态 SUCCESS/PARSE_FAILED/LINK_FAILED |
| `items[].message` | `String` | 处理消息 |
| `items[].goods` | `CpsGoodsRebateQueryRespVO.Goods` | 商品信息 |
| `items[].goods.platformCode` | `String` | 平台编码 |
| `items[].goods.goodsId` | `String` | 商品ID |
| `items[].goods.goodsSign` | `String` | 商品goodsSign |
| `items[].goods.itemLink` | `String` | 商品原始链接 |
| `items[].goods.title` | `String` | 商品标题 |
| `items[].goods.mainPic` | `String` | 商品主图 |
| `items[].goods.shopName` | `String` | 店铺名称 |
| `items[].goods.actualPrice` | `BigDecimal` | 券后价 |
| `items[].goods.couponInfo` | `String` | 优惠券信息 |
| `items[].rebate` | `CpsGoodsRebateQueryRespVO.Rebate` | 返利信息 |
| `items[].rebate.commissionRate` | `BigDecimal` | 佣金比例 |
| `items[].rebate.commissionAmount` | `BigDecimal` | 预估佣金 |
| `items[].rebate.estimateRebateAmount` | `BigDecimal` | 会员预估返利金额 |
| `items[].rebate.usedAdzoneId` | `String` | 实际使用推广位ID |
| `items[].rebate.usedVendorCode` | `String` | 实际使用API供应商编码 |
| `items[].rebate.attributedMemberId` | `Long` | 实际归因会员ID（来自租户默认归因会员配置） |
| `items[].rebate.attributedMemberNickname` | `String` | 实际归因会员昵称 |
| `items[].links` | `CpsGoodsRebateQueryRespVO.Links` | 链接信息 |
| `items[].links.shortUrl` | `String` | 推广短链接 |
| `items[].links.longUrl` | `String` | 推广长链接 |
| `items[].links.tpwd` | `String` | 淘口令 |
| `items[].links.mobileUrl` | `String` | 移动端链接 |
| `items[].transferRecordId` | `Long` | 转链记录ID |
| `items[].promotionContent` | `String` | 可复制推广内容 |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 16,
  "method": "tools/call",
  "params": {
    "name": "cps_recommend_from_selection_theme",
    "arguments": {
      "theme_id": 1001,
      "theme_code": "DEMO_CODE",
      "limit": 1,
      "generate_link": true
    }
  }
}
```

```json
{
  "status": "SUCCESS",
  "reason": "example",
  "source": "example",
  "theme": null,
  "items": [
    {
      "inputIndex": 1,
      "originalContent": "帮我找一款 200 元以内高返利无线耳机",
      "platformCode": "taobao",
      "status": "SUCCESS",
      "message": "example",
      "goods": {
        "platformCode": "taobao",
        "goodsId": "example",
        "goodsSign": "example",
        "itemLink": "https://s.click.taobao.com/demo123",
        "title": "示例名称",
        "mainPic": "example",
        "shopName": "示例名称",
        "actualPrice": 19.9,
        "couponInfo": "example"
      },
      "rebate": {
        "commissionRate": 0.15,
        "commissionAmount": 19.9,
        "estimateRebateAmount": 19.9,
        "usedAdzoneId": "example",
        "usedVendorCode": "dataoke",
        "attributedMemberId": 1001,
        "attributedMemberNickname": "示例名称"
      },
      "links": {
        "shortUrl": "https://s.click.taobao.com/demo123",
        "longUrl": "https://s.click.taobao.com/demo123",
        "tpwd": "example",
        "mobileUrl": "https://s.click.taobao.com/demo123"
      },
      "transferRecordId": 1001,
      "promotionContent": "帮我找一款 200 元以内高返利无线耳机"
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：受控归因写操作：仅生成推广/跟踪链接并记录归因日志，不直接变更会员返利余额；自测调用时须在签名信封中显式声明 `allowMutation=true`。 身份隔离：会员编号必须来自服务端可信 `ToolContext.LOGIN_USER_ID`，拒绝任何入参伪造身份。

### 4.2.17 `cps_get_rebate_balance`

- **接口名称与用途**：`cps_get_rebate_balance` — 查询当前可信会员上下文下可兑换返利余额
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpsGetRebateBalanceToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsGetRebateBalanceToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：
  无（空对象 `{}`；当前会员上下文由服务端 `ToolContext.LOGIN_USER_ID` 注入）
- **响应体结构表（返回值类型：`OpenApiCpsRebateBalanceRespVO`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `userId` | `Long` | 用户编号 |
| `tenantId` | `Long` | 租户编号 |
| `pending` | `BigDecimal` | 业务字段 `pending` [待补充业务语义] |
| `settled` | `BigDecimal` | 业务字段 `settled` [待补充业务语义] |
| `available` | `BigDecimal` | 业务字段 `available` [待补充业务语义] |
| `frozen` | `BigDecimal` | 业务字段 `frozen` [待补充业务语义] |
| `exchanged` | `BigDecimal` | 业务字段 `exchanged` [待补充业务语义] |
| `withdrawn` | `BigDecimal` | 业务字段 `withdrawn` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 17,
  "method": "tools/call",
  "params": {
    "name": "cps_get_rebate_balance",
    "arguments": {}
  }
}
```

```json
{
  "userId": 1001,
  "tenantId": 1001,
  "pending": 19.9,
  "settled": 19.9,
  "available": 19.9,
  "frozen": 19.9,
  "exchanged": 19.9,
  "withdrawn": 19.9
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。 身份隔离：会员编号必须来自服务端可信 `ToolContext.LOGIN_USER_ID`，拒绝任何入参伪造身份。

### 4.2.18 `cps_create_token_exchange`

- **接口名称与用途**：`cps_create_token_exchange` — 创建返利兑换 Token 订单，只能兑换 AVAILABLE 可用返利
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpsCreateTokenExchangeToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsCreateTokenExchangeToolFunction.java`）
- **鉴权与风险分级**：`ASSET_WRITE`（高危资金变更，**严禁绑定至 AI 对话角色**，仅限受信任生态/显式人工流程）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `amount` | Tool Args | `BigDecimal` | 是 | 无 | 兑换返利金额，单位元 |
| `idempotency_key` | Tool Args | `String` | 是 | 无 | 幂等键，防止重复兑换 |
- **响应体结构表（返回值类型：`CpsRebateTokenExchangeOrderDO`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `createTime` | `LocalDateTime` | 创建时间 |
| `updateTime` | `LocalDateTime` | 最后更新时间 |
| `creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `deleted` | `Boolean` | 是否删除 |
| `tenantId` | `Long` | 多租户编号 |
| `id` | `Long` | 主键编号 |
| `exchangeOrderNo` | `String` | 业务字段 `exchangeOrderNo` [待补充业务语义] |
| `memberId` | `Long` | 会员编号 |
| `sourceSystem` | `String` | 业务字段 `sourceSystem` [待补充业务语义] |
| `sourceAsset` | `String` | 业务字段 `sourceAsset` [待补充业务语义] |
| `sourceAmount` | `BigDecimal` | 业务字段 `sourceAmount` [待补充业务语义] |
| `targetAsset` | `String` | 业务字段 `targetAsset` [待补充业务语义] |
| `targetTokens` | `Long` | 业务字段 `targetTokens` [待补充业务语义] |
| `exchangeRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `freezeRecordId` | `Long` | 关联对象编号 `freezeRecordId` [待补充业务语义] |
| `aitokenExchangeOrderId` | `String` | 关联对象编号 `aitokenExchangeOrderId` [待补充业务语义] |
| `status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `failureReason` | `String` | 业务字段 `failureReason` [待补充业务语义] |
| `idempotencyKey` | `String` | 幂等键（防重复提交） |
| `completedAt` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `retryCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `nextRetryTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `lastCompensationAt` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `statusVersion` | `Integer` | 业务字段 `statusVersion` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 18,
  "method": "tools/call",
  "params": {
    "name": "cps_create_token_exchange",
    "arguments": {
      "amount": 19.9,
      "idempotency_key": "idem-20261201-0001"
    }
  }
}
```

```json
{
  "createTime": 1764576000000,
  "updateTime": 1764576000000,
  "creator": "example",
  "updater": "example",
  "deleted": false,
  "tenantId": 1001,
  "id": 1001,
  "exchangeOrderNo": "CPS202612010001",
  "memberId": 1001,
  "sourceSystem": "example",
  "sourceAsset": "example",
  "sourceAmount": 19.9,
  "targetAsset": "example",
  "targetTokens": 100,
  "exchangeRate": 0.15,
  "freezeRecordId": 1001,
  "aitokenExchangeOrderId": "example",
  "status": "SUCCESS"
}
```
- **关键业务规则 / 幂等 / 安全备注**：**零资产变更红线**：该工具属于 `ASSET_WRITE`，禁止绑定到任何 AI 聊天角色或面向普通用户的对话工具集；仅允许扣除 `AVAILABLE` 状态可用返利，且必须提供幂等键 `idempotencyKey`。 身份隔离：会员编号必须来自服务端可信 `ToolContext.LOGIN_USER_ID`，拒绝任何入参伪造身份。

### 4.2.19 `cps_query_exchange_status`

- **接口名称与用途**：`cps_query_exchange_status` — 查询返利兑换 Token 订单状态
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpsQueryExchangeStatusToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsQueryExchangeStatusToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `exchange_order_no` | Tool Args | `String` | 是 | 无 | CPS兑换订单号 |
- **响应体结构表（返回值类型：`CpsRebateTokenExchangeOrderDO`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `createTime` | `LocalDateTime` | 创建时间 |
| `updateTime` | `LocalDateTime` | 最后更新时间 |
| `creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `deleted` | `Boolean` | 是否删除 |
| `tenantId` | `Long` | 多租户编号 |
| `id` | `Long` | 主键编号 |
| `exchangeOrderNo` | `String` | 业务字段 `exchangeOrderNo` [待补充业务语义] |
| `memberId` | `Long` | 会员编号 |
| `sourceSystem` | `String` | 业务字段 `sourceSystem` [待补充业务语义] |
| `sourceAsset` | `String` | 业务字段 `sourceAsset` [待补充业务语义] |
| `sourceAmount` | `BigDecimal` | 业务字段 `sourceAmount` [待补充业务语义] |
| `targetAsset` | `String` | 业务字段 `targetAsset` [待补充业务语义] |
| `targetTokens` | `Long` | 业务字段 `targetTokens` [待补充业务语义] |
| `exchangeRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `freezeRecordId` | `Long` | 关联对象编号 `freezeRecordId` [待补充业务语义] |
| `aitokenExchangeOrderId` | `String` | 关联对象编号 `aitokenExchangeOrderId` [待补充业务语义] |
| `status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `failureReason` | `String` | 业务字段 `failureReason` [待补充业务语义] |
| `idempotencyKey` | `String` | 幂等键（防重复提交） |
| `completedAt` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `retryCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `nextRetryTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `lastCompensationAt` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `statusVersion` | `Integer` | 业务字段 `statusVersion` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 19,
  "method": "tools/call",
  "params": {
    "name": "cps_query_exchange_status",
    "arguments": {
      "exchange_order_no": "example"
    }
  }
}
```

```json
{
  "createTime": 1764576000000,
  "updateTime": 1764576000000,
  "creator": "example",
  "updater": "example",
  "deleted": false,
  "tenantId": 1001,
  "id": 1001,
  "exchangeOrderNo": "CPS202612010001",
  "memberId": 1001,
  "sourceSystem": "example",
  "sourceAsset": "example",
  "sourceAmount": 19.9,
  "targetAsset": "example",
  "targetTokens": 100,
  "exchangeRate": 0.15,
  "freezeRecordId": 1001,
  "aitokenExchangeOrderId": "example",
  "status": "SUCCESS"
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。 身份隔离：会员编号必须来自服务端可信 `ToolContext.LOGIN_USER_ID`，拒绝任何入参伪造身份。

### 4.2.20 `cpx_list_tasks`

- **接口名称与用途**：`cpx_list_tasks` — 查询已发布 CPX/CPS 任务列表
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpxListTasksToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpxListTasksToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `keyword` | Tool Args | `String` | 否 | 无 | 任务名称、标签或描述关键词 |
| `promotion_method` | Tool Args | `String` | 否 | 无 | 推广方式：CPS/CPA/CPL/CPM/CPC/OCPA/OCPC/MIXED |
| `limit` | Tool Args | `Integer` | 否 | 无 | 返回数量，默认 20，最大 100 |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `reason` | `String` | 业务字段 `reason` [待补充业务语义] |
| `tasks` | `List<Task>` | 业务字段 `tasks` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 20,
  "method": "tools/call",
  "params": {
    "name": "cpx_list_tasks",
    "arguments": {
      "keyword": "无线蓝牙耳机",
      "promotion_method": "example",
      "limit": 1
    }
  }
}
```

```json
{
  "status": "SUCCESS",
  "reason": "example",
  "tasks": [
    null
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。

### 4.2.21 `cpx_get_task_detail`

- **接口名称与用途**：`cpx_get_task_detail` — 查询 CPX/CPS 任务详情
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpxGetTaskDetailToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpxGetTaskDetailToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `task_id` | Tool Args | `Long` | 是 | 无 | 关联对象编号 `task_id` [待补充业务语义] |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `reason` | `String` | 业务字段 `reason` [待补充业务语义] |
| `task` | `CpxTaskDO` | 业务字段 `task` [待补充业务语义] |
| `task.createTime` | `LocalDateTime` | 创建时间 |
| `task.updateTime` | `LocalDateTime` | 最后更新时间 |
| `task.creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `task.updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `task.deleted` | `Boolean` | 是否删除 |
| `task.tenantId` | `Long` | 多租户编号 |
| `task.id` | `Long` | 主键编号 |
| `task.taskNo` | `String` | 业务字段 `taskNo` [待补充业务语义] |
| `task.taskName` | `String` | 业务字段 `taskName` [待补充业务语义] |
| `task.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `task.promotionMethod` | `String` | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `task.taskType` | `String` | 业务字段 `taskType` [待补充业务语义] |
| `task.offerType` | `String` | 业务字段 `offerType` [待补充业务语义] |
| `task.title` | `String` | 标题 |
| `task.shortDesc` | `String` | 业务字段 `shortDesc` [待补充业务语义] |
| `task.rewardDesc` | `String` | 业务字段 `rewardDesc` [待补充业务语义] |
| `task.budgetAmount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `task.dailyBudgetAmount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `task.rewardAmount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `task.rewardRate` | `Integer` | 比例/比率字段 [待补充业务语义] |
| `task.memberRewardEnabled` | `Boolean` | 业务字段 `memberRewardEnabled` [待补充业务语义] |
| `task.dedupeWindowSeconds` | `Integer` | 业务字段 `dedupeWindowSeconds` [待补充业务语义] |
| `task.frequencyLimit` | `Integer` | 业务字段 `frequencyLimit` [待补充业务语义] |
| `task.startTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `task.endTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `task.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `task.priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
| `task.tags` | `String` | 业务字段 `tags` [待补充业务语义] |
| `task.materialJson` | `String` | 业务字段 `materialJson` [待补充业务语义] |
| `task.ruleJson` | `String` | 业务字段 `ruleJson` [待补充业务语义] |
| `task.landingUrl` | `String` | 业务字段 `landingUrl` [待补充业务语义] |
| `task.remark` | `String` | 备注说明 |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 21,
  "method": "tools/call",
  "params": {
    "name": "cpx_get_task_detail",
    "arguments": {
      "task_id": 1001
    }
  }
}
```

```json
{
  "status": "SUCCESS",
  "reason": "example",
  "task": {
    "createTime": 1764576000000,
    "updateTime": 1764576000000,
    "creator": "example",
    "updater": "example",
    "deleted": false,
    "tenantId": 1001,
    "id": 1001,
    "taskNo": "example",
    "taskName": "示例名称",
    "platformCode": "taobao",
    "promotionMethod": "CPS",
    "taskType": "example",
    "offerType": "example",
    "title": "示例名称",
    "shortDesc": "example",
    "rewardDesc": "example",
    "budgetAmount": 19900,
    "dailyBudgetAmount": 19900
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。

### 4.2.22 `cpx_generate_tracking_link`

- **接口名称与用途**：`cpx_generate_tracking_link` — 生成 CPX/CPS 任务跟踪链接，使用可信会员上下文做归因
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpxGenerateTrackingLinkToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpxGenerateTrackingLinkToolFunction.java`）
- **鉴权与风险分级**：`ATTRIBUTION_WRITE`（受控归因/转链写操作，自测需 `allowMutation=true`）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `task_id` | Tool Args | `Long` | 是 | 无 | 关联对象编号 `task_id` [待补充业务语义] |
| `adzone_id` | Tool Args | `String` | 否 | 无 | 关联对象编号 `adzone_id` [待补充业务语义] |
| `channel_code` | Tool Args | `String` | 否 | 无 | 业务字段 `channel_code` [待补充业务语义] |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `reason` | `String` | 业务字段 `reason` [待补充业务语义] |
| `trackingId` | `String` | CPX 跟踪链接归因编号 |
| `trackingUrl` | `String` | 业务字段 `trackingUrl` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 22,
  "method": "tools/call",
  "params": {
    "name": "cpx_generate_tracking_link",
    "arguments": {
      "task_id": 1001,
      "adzone_id": "example",
      "channel_code": "DEMO_CODE"
    }
  }
}
```

```json
{
  "status": "SUCCESS",
  "reason": "example",
  "trackingId": "example",
  "trackingUrl": "https://s.click.taobao.com/demo123"
}
```
- **关键业务规则 / 幂等 / 安全备注**：受控归因写操作：仅生成推广/跟踪链接并记录归因日志，不直接变更会员返利余额；自测调用时须在签名信封中显式声明 `allowMutation=true`。 身份隔离：会员编号必须来自服务端可信 `ToolContext.LOGIN_USER_ID`，拒绝任何入参伪造身份。

### 4.2.23 `cpx_query_conversions`

- **接口名称与用途**：`cpx_query_conversions` — 查询当前可信会员上下文下的 CPX/CPS 转化记录
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpxQueryConversionsToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpxQueryConversionsToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `limit` | Tool Args | `Integer` | 否 | 无 | 业务字段 `limit` [待补充业务语义] |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `reason` | `String` | 业务字段 `reason` [待补充业务语义] |
| `conversions` | `List<CpxConversionDO>` | 业务字段 `conversions` [待补充业务语义] |
| `conversions[].createTime` | `LocalDateTime` | 创建时间 |
| `conversions[].updateTime` | `LocalDateTime` | 最后更新时间 |
| `conversions[].creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `conversions[].updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `conversions[].deleted` | `Boolean` | 是否删除 |
| `conversions[].tenantId` | `Long` | 多租户编号 |
| `conversions[].id` | `Long` | 主键编号 |
| `conversions[].conversionNo` | `String` | 业务字段 `conversionNo` [待补充业务语义] |
| `conversions[].taskId` | `Long` | 任务编号 |
| `conversions[].trackingId` | `String` | CPX 跟踪链接归因编号 |
| `conversions[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `conversions[].promotionMethod` | `String` | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `conversions[].sourceEventId` | `String` | 上游渠道来源事件唯一编号 |
| `conversions[].targetEventType` | `String` | 业务字段 `targetEventType` [待补充业务语义] |
| `conversions[].memberId` | `Long` | 会员编号 |
| `conversions[].amount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `conversions[].rewardAmount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `conversions[].conversionStatus` | `String` | 业务字段 `conversionStatus` [待补充业务语义] |
| `conversions[].settlementStatus` | `String` | 业务字段 `settlementStatus` [待补充业务语义] |
| `conversions[].confirmedTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `conversions[].remark` | `String` | 备注说明 |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 23,
  "method": "tools/call",
  "params": {
    "name": "cpx_query_conversions",
    "arguments": {
      "limit": 1
    }
  }
}
```

```json
{
  "status": "SUCCESS",
  "reason": "example",
  "conversions": [
    {
      "createTime": 1764576000000,
      "updateTime": 1764576000000,
      "creator": "example",
      "updater": "example",
      "deleted": false,
      "tenantId": 1001,
      "id": 1001,
      "conversionNo": "example",
      "taskId": 1001,
      "trackingId": "example",
      "platformCode": "taobao",
      "promotionMethod": "CPS",
      "sourceEventId": "example",
      "targetEventType": "CLICK",
      "memberId": 1001,
      "amount": 19900,
      "rewardAmount": 19900,
      "conversionStatus": "SUCCESS"
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。 身份隔离：会员编号必须来自服务端可信 `ToolContext.LOGIN_USER_ID`，拒绝任何入参伪造身份。

### 4.2.24 `cpx_recommend_tasks_by_scene`

- **接口名称与用途**：`cpx_recommend_tasks_by_scene` — 按场景推荐 CPX/CPS 任务
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpxRecommendTasksBySceneToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpxRecommendTasksBySceneToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `keyword` | Tool Args | `String` | 否 | 无 | 任务名称、标签或描述关键词 |
| `promotion_method` | Tool Args | `String` | 否 | 无 | 推广方式：CPS/CPA/CPL/CPM/CPC/OCPA/OCPC/MIXED |
| `limit` | Tool Args | `Integer` | 否 | 无 | 返回数量，默认 20，最大 100 |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `reason` | `String` | 业务字段 `reason` [待补充业务语义] |
| `tasks` | `List<Task>` | 业务字段 `tasks` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 24,
  "method": "tools/call",
  "params": {
    "name": "cpx_recommend_tasks_by_scene",
    "arguments": {
      "keyword": "无线蓝牙耳机",
      "promotion_method": "example",
      "limit": 1
    }
  }
}
```

```json
{
  "status": "SUCCESS",
  "reason": "example",
  "tasks": [
    null
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。

### 4.2.25 `cpx_search_articles`

- **接口名称与用途**：`cpx_search_articles` — 搜索 CPX/CPS 内容和资讯
- **调用协议与端点**：MCP JSON-RPC `tools/call`（SSE 入口 `GET /sse` + 消息入口 `POST /mcp/message`；Streamable HTTP `/mcp`；架构文档逻辑名 `/mcp/cps`）
- **源码定位**：`CpxSearchArticlesToolFunction#apply`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpxSearchArticlesToolFunction.java`）
- **鉴权与风险分级**：`READ_ONLY`（只读查询/分析，可用于 AI 对话与外部 MCP）
- **请求参数表（MCP Tool `arguments`）**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `keyword` | Tool Args | `String` | 否 | 无 | 业务字段 `keyword` [待补充业务语义] |
| `category` | Tool Args | `String` | 否 | 无 | 业务字段 `category` [待补充业务语义] |
| `promotion_method` | Tool Args | `String` | 否 | 无 | 业务字段 `promotion_method` [待补充业务语义] |
| `limit` | Tool Args | `Integer` | 否 | 无 | 业务字段 `limit` [待补充业务语义] |
- **响应体结构表（返回值类型：`Response`）**：

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `reason` | `String` | 业务字段 `reason` [待补充业务语义] |
| `articles` | `List<CpxArticleDO>` | 业务字段 `articles` [待补充业务语义] |
| `articles[].createTime` | `LocalDateTime` | 创建时间 |
| `articles[].updateTime` | `LocalDateTime` | 最后更新时间 |
| `articles[].creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `articles[].updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `articles[].deleted` | `Boolean` | 是否删除 |
| `articles[].tenantId` | `Long` | 多租户编号 |
| `articles[].id` | `Long` | 主键编号 |
| `articles[].title` | `String` | 标题 |
| `articles[].category` | `String` | 业务字段 `category` [待补充业务语义] |
| `articles[].summary` | `String` | 业务字段 `summary` [待补充业务语义] |
| `articles[].coverUrl` | `String` | 业务字段 `coverUrl` [待补充业务语义] |
| `articles[].content` | `String` | 业务字段 `content` [待补充业务语义] |
| `articles[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `articles[].promotionMethod` | `String` | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `articles[].relatedTaskId` | `Long` | 关联对象编号 `relatedTaskId` [待补充业务语义] |
| `articles[].tags` | `String` | 业务字段 `tags` [待补充业务语义] |
| `articles[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `articles[].publishTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "jsonrpc": "2.0",
  "id": 25,
  "method": "tools/call",
  "params": {
    "name": "cpx_search_articles",
    "arguments": {
      "keyword": "无线蓝牙耳机",
      "category": "example",
      "promotion_method": "example",
      "limit": 1
    }
  }
}
```

```json
{
  "status": "SUCCESS",
  "reason": "example",
  "articles": [
    {
      "createTime": 1764576000000,
      "updateTime": 1764576000000,
      "creator": "example",
      "updater": "example",
      "deleted": false,
      "tenantId": 1001,
      "id": 1001,
      "title": "示例名称",
      "category": "example",
      "summary": "example",
      "coverUrl": "https://s.click.taobao.com/demo123",
      "content": "帮我找一款 200 元以内高返利无线耳机",
      "platformCode": "taobao",
      "promotionMethod": "CPS",
      "relatedTaskId": 1001,
      "tags": "example",
      "status": 1,
      "publishTime": 1764576000000
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：只读工具：仅执行查询、比价、选品推荐或规则解释，不产生资产或订单状态变更。
