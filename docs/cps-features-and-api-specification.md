# AgenticCPS 功能全景与 API 接口规范全量参考手册

> **文档版本**：v2.1.0  
> **运行基线**：Spring Boot 4.1.1 / Spring AI 2.0.1 / JDK 17  
> **服务端口**：默认 `48080` | **MCP 协议端口**：`/mcp/cps`  
> **更新说明**：本文档系统性梳理了 AgenticCPS 平台提供的全量 CPS 导购返利能力、后台管理接口、移动客户端接口、生态 OpenAPI 以及 25 个大模型 MCP 智能体工具。

---

## 一、 系统架构与通用技术规范

### 1.1 系统核心定位与边界

在整个 Agentic 智能生态中，**AgenticCPS** 独立承载**电商导购、流量分发、商品检索比价、转链推广、订单归因、返利结算与资产兑换流转**的职责。

| 系统名称 | 拥有核心能力 (Owns) | 严禁越界能力 (Must NOT own) |
| :--- | :--- | :--- |
| **AgenticCPS** (`F:\ai\AgenticCPS`) | 跨电商联盟适配（淘宝/京东/拼多多/唯品会/美团/饿了么/抖音/滴滴等）、商品搜索与智能比价、淘口令转链、官方活动广场、订单同步与归因溯源、返利预估与结算流水、资产冻结与核销、推客分销分润、CPX 推广任务分发、CPS MCP 智能体工具库、AIoT 场景化采购推荐 | 大模型网关与调度、Token 权益主账本、IoT 设备物理接入与物联规则引擎 |

### 1.2 API 路由与分层规范

- **管理后台接口 (Admin API)**：统一前缀 `/admin-api`（如 `/admin-api/cps/...`），受后台管理权限与员工 JWT 鉴权保护。
- **用户移动端接口 (App API)**：统一前缀 `/app-api`（如 `/app-api/cps/...`），受会员认证过滤器拦截，支持会员上下文注入。
- **生态开放接口 (OpenAPI)**：前缀 `/openapi/...`，提供给生态兄弟系统（TokenHub / AIoT）或第三方联盟异步通知使用，采用基于 HMAC-SHA256 的强签名鉴权与幂等键保障。
- **大模型 MCP 端点 (MCP Endpoint)**：`/mcp/cps`，基于 Spring AI MCP 标准注册 25 个工具，供 AI Agent 会话与工作流自动调度。

### 1.3 统一响应模型与数据协议

#### 1.3.1 统一通用响应封装 (`CommonResult<T>`)
```json
{
  "code": 0,          // 业务响应码：0 表示成功，非 0 表示业务失败（如 1004001000 参数错误）
  "data": { ... },    // 响应业务数据，类型由各接口具体定义
  "msg": "操作成功"   // 响应提示信息
}
```

#### 1.3.2 统一分页返回模型 (`PageResult<T>`)
```json
{
  "list": [ ... ],    // 当前页数据记录数组
  "total": 128        // 满足查询条件的数据总条数
}
```

#### 1.3.3 金额存储规范
> [!IMPORTANT]
> **货币金额单位**：系统中所有涉及金额的字段（原价、券后价、返利佣金、结算金额、账户余额、提现金额等）**统一采用整数「分（Cent）」存储与传输**（例如：`100` 代表 `1.00 元`，`1990` 代表 `19.90 元`），严格禁止使用浮点数避免金融精度误差。

#### 1.3.4 OpenAPI 验签头部规范
服务间调用必须携带以下 Header：
- `X-App-Id`：分配的应用客户端标识
- `X-Tenant-Id`：租户 ID（租户数据隔离）
- `X-Timestamp`：当前 Unix 时间戳（毫秒）
- `X-Nonce`：随机防重放字符串
- `X-Signature`：HMAC-SHA256 签名
- `X-Idempotency-Key`：业务幂等键（资产类操作必传）

#### 1.3.5 AI 会话安全边界守则
> [!CAUTION]
> **AI 会话资产零变更防御**：在 AI 对话和 MCP 工具调用场景中，所有涉及真实资金、返利余额扣减/冻结、提现发起等操作，**严禁开放任何大模型工具写权限**。AI 只能执行只读查询（如 `cps_get_rebate_balance`, `cps_query_orders`）与营销转链（`cps_generate_link`）。真实资产变动必须引导至具有强鉴权和防重保护的专属前端页面完成。

---

## 1. 商品检索、智能比价与选品中心

**功能说明**：汇聚主流电商联盟（淘宝、天猫、京东、拼多多、唯品会、抖音、快手等）全网商品库，支持关键字跨平台搜索、智能多维度比价、淘口令转链取券、商品主数据管理及运营主题选品库构建。

### 接口全览清单

| 控制器类 | 模块定位 | 接口总数 | 核心 API 路径摘要 |
| :--- | :--- | :---: | :--- |
| `CpsGoodsSquareController` | 管理后台 - CPS返利商品广场 | 9 | `REQUEST /admin-api/cps/goods-square/cps/goods-square`, `GET /admin-api/cps/goods-square/hot-keywords` ... 等共 9 个 |
| `CpsGoodsRebateQueryController` | 管理后台 - CPS商品返利查询 | 6 | `REQUEST /admin-api/cps/goods/cps/goods`, `POST /admin-api/cps/goods/parse` ... 等共 6 个 |
| `CpsGoodsMasterController` | 管理后台 - CPS商品主档 | 5 | `REQUEST /admin-api/cps/goods-master/cps/goods-master`, `GET /admin-api/cps/goods-master/get` ... 等共 5 个 |
| `AppCpsGoodsController` | 用户 APP - CPS商品搜索与转链 | 5 | `REQUEST /app-api/cps/goods/cps/goods`, `GET /app-api/cps/goods/compare` ... 等共 5 个 |
| `AppCpsBrowseHistoryController` | 用户 APP - CPS 浏览足迹 | 3 | `REQUEST /app-api/cps/browse-history/cps/browse-history`, `GET /app-api/cps/browse-history/page` ... 等共 3 个 |
| `AppCpsFavoriteController` | 用户 APP - CPS 商品收藏 | 3 | `REQUEST /app-api/cps/favorite/cps/favorite`, `DELETE /app-api/cps/favorite/delete` ... 等共 3 个 |
| `CpsSelectionThemeController` | 管理后台 - CPS选品主题与场景池 | 28 | `REQUEST /admin-api/cps/selection-theme/cps/selection-theme`, `PUT /admin-api/cps/selection-theme/update` ... 等共 28 个 |

### 控制器：`CpsGoodsSquareController` (管理后台 - CPS返利商品广场)

> **职责说明**：全网商品聚合选品、跨平台比价、一键转链与榜单同步  
> **基础路径**：`/admin-api/cps/goods-square`

#### ❖ getMeta

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/goods-square/cps/goods-square`
- **返回类型**：`CommonResult<CpsGoodsSquareMetaRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"platformCode"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsGoodsSquareMetaRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | 平台编码 |
| `vendorCode` | `String` | 供应商编码 |
| `metaSource` | `String` | 元数据来源 |
| `usingVendorMeta` | `Boolean` | 是否使用供应商真实元数据 |
| `taobaoSelectionSupported` | `Boolean` | 是否支持淘宝选品模式 |
| `capabilityDesc` | `String` | 能力说明 |
| `activities` | `List<CpsGoodsSquareMetaItemRespVO>` | 活动入口 |
| `hotKeywords` | `List<CpsGoodsSquareMetaItemRespVO>` | 推荐热词 |
| `categories` | `List<CpsGoodsSquareMetaItemRespVO>` | 热门类目 |
| `sortOptions` | `List<CpsGoodsSquareMetaItemRespVO>` | 排序项 |
| `filterOptions` | `List<CpsGoodsSquareMetaItemRespVO>` | 筛选项 |


#### ❖ getHotKeywords

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/goods-square/hot-keywords`
- **返回类型**：`CommonResult<List<CpsGoodsSquareMetaItemRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"platformCode"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |
| `"taobao"` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpsGoodsSquareMetaItemRespVO>>`。


#### ❖ suggestKeywords

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/goods-square/suggestions`
- **返回类型**：`CommonResult<List<CpsGoodsSquareMetaItemRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"platformCode"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |
| `"taobao"` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpsGoodsSquareMetaItemRespVO>>`。


#### ❖ getVendorGoods

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/goods-square/vendor-goods`
- **返回类型**：`CommonResult<CpsGoodsSquareSearchRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("sourceCode"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsGoodsSquareSearchRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `list` | `List<CpsGoodsSquareGoodsRespVO>` | 商品列表 |
| `total` | `Long` | 总数；平台不支持时返回当前页数量 |
| `nextPageId` | `String` | 下一页游标 |
| `pageNo` | `Integer` | 页码 |
| `pageSize` | `Integer` | 每页大小 |


#### ❖ getSelectionThemeGoods

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/goods-square/selection-theme-goods`
- **返回类型**：`CommonResult<CpsGoodsSquareSearchRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"themeCode"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsGoodsSquareSearchRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `list` | `List<CpsGoodsSquareGoodsRespVO>` | 商品列表 |
| `total` | `Long` | 总数；平台不支持时返回当前页数量 |
| `nextPageId` | `String` | 下一页游标 |
| `pageNo` | `Integer` | 页码 |
| `pageSize` | `Integer` | 每页大小 |


#### ❖ searchGoods

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/goods-square/search`
- **返回类型**：`CommonResult<CpsGoodsSquareSearchRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `CpsGoodsSquareSearchReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsGoodsSquareSearchRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `list` | `List<CpsGoodsSquareGoodsRespVO>` | 商品列表 |
| `total` | `Long` | 总数；平台不支持时返回当前页数量 |
| `nextPageId` | `String` | 下一页游标 |
| `pageNo` | `Integer` | 页码 |
| `pageSize` | `Integer` | 每页大小 |


#### ❖ searchByImage

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/goods-square/search-by-image`
- **返回类型**：`CommonResult<CpsGoodsSquareSearchRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsGoodsSquareSearchReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsGoodsSquareSearchReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `keyword` | `String` | 关键词 |
| `searchMode` | `String` | 搜索模式（keyword/dataoke_image） |
| `searchField` | `String` | 搜索字段模式（title/title_content/goods_id） |
| `imageBase64` | `String` | 图片 BASE64，支持 data:image 前缀 |
| `platformCode` | `String` | 平台编码 |
| `vendorCode` | `String` | 供应商编码 |
| `priceLowerLimit` | `BigDecimal` | 最低券后价 |
| `priceUpperLimit` | `BigDecimal` | 最高券后价 |
| `sortType` | `Integer` | 排序方式（0综合 1销量 2价格升序 3价格降序 4佣金比例） |
| `hasCoupon` | `Integer` | 是否只返回有券商品（1是 0全部） |
| `channelCode` | `String` | 选品频道编码 |
| `categoryId` | `String` | 供应商类目ID |
| `minCommissionRate` | `BigDecimal` | 最低佣金比例 |
| `minCommissionAmount` | `BigDecimal` | 最低预估佣金 |
| `minMonthSales` | `Long` | 最低月销量 |
| `couponAmountMin` | `BigDecimal` | 最低优惠券金额 |
| `couponPriceUpperLimit` | `BigDecimal` | 最高优惠券金额 |
| `hotRankMin` | `Long` | 最低热销排名 |
| `couponExpireDays` | `Integer` | 券到期天数上限 |
| `tmallOnly` | `Boolean` | 是否只看天猫 |
| `brandOnly` | `Boolean` | 是否只看品牌 |
| `haitaoOnly` | `Boolean` | 是否只看海淘 |
| `goldSellerOnly` | `Boolean` | 是否只看金牌卖家 |
| `tchaoshiOnly` | `Boolean` | 是否只看天猫超市 |
| `juhuasuanOnly` | `Boolean` | 是否只看聚划算 |
| `taoqianggouOnly` | `Boolean` | 是否只看淘抢购 |
| `inspectedGoodsOnly` | `Boolean` | 是否只看验货商品 |
| `freeshipRemoteDistrict` | `Boolean` | 是否偏远地区包邮 |
| `shopType` | `String` | 店铺类型 |
| `goodsPerformance` | `String` | 商品表现筛选：hot/daily/two_hours/coupon/new |
| `commercialOnly` | `Boolean` | 是否只看商单 |
| `preSaleOnly` | `Boolean` | 是否只看预告 |
| `activityTag` | `String` | 活动标签 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsGoodsSquareSearchRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `list` | `List<CpsGoodsSquareGoodsRespVO>` | 商品列表 |
| `total` | `Long` | 总数；平台不支持时返回当前页数量 |
| `nextPageId` | `String` | 下一页游标 |
| `pageNo` | `Integer` | 页码 |
| `pageSize` | `Integer` | 每页大小 |


#### ❖ generateLink

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/goods-square/link`
- **返回类型**：`CommonResult<CpsGoodsSquareLinkRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsGoodsSquareLinkReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsGoodsSquareLinkReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | 平台编码 |
| `goodsId` | `String` | 商品ID |
| `goodsSign` | `String` | 拼多多 goodsSign |
| `memberId` | `Long` | 会员ID |
| `adzoneId` | `String` | 推广位ID |
| `vendorCode` | `String` | 供应商编码 |
| `title` | `String` | 商品标题 |
| `originalContent` | `String` | 原始链接或口令 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsGoodsSquareLinkRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `linkStatus` | `String` | 转链状态 SUCCESS/FAILED |
| `linkMessage` | `String` | 转链消息 |
| `transferRecordId` | `Long` | 转链记录ID |
| `adzoneId` | `String` | 实际推广位ID |
| `shortUrl` | `String` | 推广短链 |
| `longUrl` | `String` | 推广长链 |
| `tpwd` | `String` | 淘口令 |
| `mobileUrl` | `String` | 移动端链接 |
| `actualPrice` | `BigDecimal` | 券后价 |
| `commissionRate` | `BigDecimal` | 佣金比例 |
| `commissionAmount` | `BigDecimal` | 预估佣金 |
| `couponInfo` | `String` | 优惠券信息 |
| `promotionContent` | `String` | 可复制推广内容 |


#### ❖ getPriceTrend

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/goods-square/price-trend`
- **返回类型**：`CommonResult<CpsGoodsPriceTrendRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"selectionItemId"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsGoodsPriceTrendRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `trackStatus` | `Integer` | 价格跟踪状态：0未开启 1已开启 |
| `selectionItemId` | `Long` | 选品库商品快照ID |
| `goodsId` | `String` | 商品ID |
| `platformCode` | `String` | 平台编码 |
| `vendorCode` | `String` | 供应商编码 |
| `title` | `String` | 商品标题 |
| `currentPrice` | `BigDecimal` | 当前券后价（元） |
| `originalPrice` | `BigDecimal` | 当前原价（元） |
| `couponPrice` | `BigDecimal` | 当前优惠券（元） |
| `minPrice` | `BigDecimal` | 历史最低券后价（元） |
| `maxPrice` | `BigDecimal` | 历史最高券后价（元） |
| `avgPrice` | `BigDecimal` | 历史平均券后价（元） |
| `priceChange` | `BigDecimal` | 价格变动金额（元，最新相较最初；负为降价，正为涨价） |
| `lastTrackTime` | `LocalDateTime` | 最近一次价格跟踪抓取时间 |
| `historyList` | `List<CpsGoodsPricePointVO>` | 价格趋势走势数据序列 |


### 控制器：`CpsGoodsRebateQueryController` (管理后台 - CPS商品返利查询)

> **职责说明**：淘口令/URL文本智能解析、返利诊断、批量转链与佣金试算  
> **基础路径**：`/admin-api/cps/goods`

#### ❖ queryRebate

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/goods/cps/goods`
- **返回类型**：`CommonResult<CpsGoodsRebateQueryRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsGoodsRebateQueryReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsGoodsRebateQueryReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | 平台编码 |
| `originalContent` | `String` | 原始商品链接、商品ID或口令 |
| `memberId` | `Long` | 会员ID |
| `vendorCode` | `String` | API供应商编码，不传则使用平台默认供应商 |
| `adzoneId` | `String` | 推广位ID，不传则使用会员推广位或平台默认推广位 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsGoodsRebateQueryRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `parseStatus` | `String` | 解析状态：SUCCESS/PARSE_FAILED/LINK_FAILED |
| `parseMessage` | `String` | 解析或转链提示 |
| `goods` | `Goods` | 商品信息 |
| `rebate` | `Rebate` | 返利信息 |
| `links` | `Links` | 可复制链接信息 |
| `transferRecordId` | `Long` | 转链记录ID |
| `platformCode` | `String` | 平台编码 |
| `goodsId` | `String` | 商品ID |
| `goodsSign` | `String` | 商品goodsSign |
| `itemLink` | `String` | 商品原始链接 |
| `title` | `String` | 商品标题 |
| `mainPic` | `String` | 商品主图 |
| `shopName` | `String` | 店铺名称 |
| `actualPrice` | `BigDecimal` | 券后价 |
| `couponInfo` | `String` | 优惠券信息 |
| *...* | *...* | *(共计 24 个属性，详情见代码定义)* |


#### ❖ parseContent

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/goods/parse`
- **返回类型**：`CommonResult<CpsGoodsParseRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsGoodsParseReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsGoodsParseReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | 平台编码 |
| `vendorCode` | `String` | API supplier code. Empty means using the platform default supplier |
| `originalContent` | `String` | 原始商品链接、商品ID或口令 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsGoodsParseRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | 平台编码 |
| `supported` | `Boolean` | 是否解析成功或内容是否支持 |
| `goodsId` | `String` | 平台商品ID |
| `goodsSign` | `String` | 平台商品goodsSign |
| `itemLink` | `String` | 商品原始链接 |
| `couponLink` | `String` | 优惠券链接 |
| `sourceLink` | `String` | 来源长链，例如二合一外层链接 |
| `title` | `String` | 商品标题 |
| `parseSource` | `String` | 解析来源 local/platform |
| `failureCode` | `String` | 失败编码 |
| `failureReason` | `String` | 失败原因 |


#### ❖ batchTransfer

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/goods/batch-transfer`
- **返回类型**：`CommonResult<CpsGoodsBatchTransferRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsGoodsBatchTransferReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsGoodsBatchTransferReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | 平台编码，传 auto 或留空时自动识别每条链接对应平台 |
| `originalContents` | `List<String>` | 原始商品链接、商品ID或口令列表 |
| `memberId` | `Long` | 会员ID |
| `vendorCode` | `String` | API供应商编码，不传则使用平台默认主供应商 |
| `adzoneId` | `String` | 推广位ID，不传则使用会员推广位或平台默认推广位 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsGoodsBatchTransferRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `items` | `List<Item>` | 批量转链结果列表 |
| `successCount` | `Integer` | 成功数量 |
| `failureCount` | `Integer` | 失败数量 |
| `inputIndex` | `Integer` | 原始输入下标 |
| `originalContent` | `String` | 原始内容 |
| `platformCode` | `String` | 所属平台编码，如 taobao, jd, pdd, meituan 等 |
| `status` | `String` | 处理状态 SUCCESS/PARSE_FAILED/LINK_FAILED |
| `message` | `String` | 处理消息 |
| `transferRecordId` | `Long` | 转链记录ID |
| `promotionContent` | `String` | 可复制推广内容 |


#### ❖ checkOwnership

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/goods/ownership-check`
- **返回类型**：`CommonResult<CpsGoodsOwnershipCheckRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsGoodsOwnershipCheckReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsGoodsOwnershipCheckReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | 平台编码 |
| `originalContent` | `String` | 待检测内容 |
| `memberId` | `Long` | 期望会员ID |
| `adzoneId` | `String` | 期望推广位ID |
| `transferRecordId` | `Long` | 转链记录ID |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsGoodsOwnershipCheckRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `checkStatus` | `String` | 检测状态：MATCH/MISMATCH/NOT_FOUND |
| `message` | `String` | 检测结论 |
| `ownershipResult` | `String` | 归属结论文案 |
| `platformCode` | `String` | 平台编码 |
| `itemId` | `String` | 商品ID |
| `itemTitle` | `String` | 商品标题 |
| `transferRecordId` | `Long` | 转链记录ID |
| `recordMemberId` | `Long` | 记录会员ID |
| `recordMemberNickname` | `String` | 记录会员昵称 |
| `recordMemberMobile` | `String` | 记录会员手机号 |
| `recordAdzoneId` | `String` | 记录推广位ID |
| `pid` | `String` | 推广位ID / PID |
| `promotionUrl` | `String` | 推广链接 |
| `taoCommand` | `String` | 淘口令 |
| `recordStatus` | `Integer` | 记录状态 |
| *...* | *...* | *(共计 17 个属性，详情见代码定义)* |


#### ❖ queryCoupons

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/goods/coupon-query`
- **返回类型**：`CommonResult<CpsGoodsCouponQueryRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsGoodsCouponQueryReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsGoodsCouponQueryReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | 平台编码 |
| `queryText` | `String` | 关键词、商品ID或链接 |
| `vendorCode` | `String` | 供应商编码 |
| `couponAmountMin` | `BigDecimal` | 最低优惠券金额 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsGoodsCouponQueryRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | 平台编码 |
| `vendorCode` | `String` | 供应商编码 |
| `keyword` | `String` | 实际搜索关键词 |
| `list` | `List<CpsGoodsSquareGoodsRespVO>` | 商品列表 |
| `total` | `Long` | 总数 |
| `pageNo` | `Integer` | 页码 |
| `pageSize` | `Integer` | 每页大小 |
| `summary` | `String` | 摘要文案 |


#### ❖ planCashGift

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/goods/cash-gift/plan`
- **返回类型**：`CommonResult<CpsGoodsCashGiftPlanRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsGoodsCashGiftPlanReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsGoodsCashGiftPlanReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `templateCode` | `String` | 模板编码 |
| `campaignName` | `String` | 计划名称 |
| `goodsId` | `String` | 商品ID |
| `title` | `String` | 商品标题 |
| `budgetAmount` | `BigDecimal` | 总预算（元） |
| `giftAmount` | `BigDecimal` | 单个淘礼金金额（元） |
| `totalQuantity` | `Integer` | 发放份数 |
| `startTime` | `LocalDateTime` | 开始时间 |
| `endTime` | `LocalDateTime` | 结束时间 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsGoodsCashGiftPlanRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `planStatus` | `String` | 计划状态：PLAN_ONLY/READY/RISK |
| `message` | `String` | 状态说明 |
| `templateCode` | `String` | 模板编码 |
| `campaignName` | `String` | 计划名称 |
| `budgetAmount` | `BigDecimal` | 总预算（元） |
| `giftAmount` | `BigDecimal` | 单个淘礼金金额（元） |
| `totalQuantity` | `Integer` | 发放份数 |
| `budgetGap` | `BigDecimal` | 预算缺口（元） |
| `budgetEnough` | `Boolean` | 预算是否足够 |
| `promotionContent` | `String` | 推广文案 |
| `checklist` | `List<String>` | 上线检查项 |
| `warnings` | `List<String>` | 风险提示 |
| `templates` | `List<Template>` | 可选模板 |
| `code` | `String` | 模板编码 |
| `name` | `String` | 模板名称 |
| *...* | *...* | *(共计 17 个属性，详情见代码定义)* |


### 控制器：`CpsGoodsMasterController` (管理后台 - CPS商品主档)

> **职责说明**：平台核心商品主数据、标品信息、品类标签与价格归档  
> **基础路径**：`/admin-api/cps/goods-master`

#### ❖ getGoodsMasterPage

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/goods-master/cps/goods-master`
- **返回类型**：`CommonResult<PageResult<CpsGoodsMasterRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsGoodsMasterPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsGoodsMasterRespVO>>`。


#### ❖ getGoodsMaster

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/goods-master/get`
- **返回类型**：`CommonResult<CpsGoodsMasterRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsGoodsMasterRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 管理后台 - CPS商品主档 Response VO |
| `masterCode` | `String` | - |
| `standardTitle` | `String` | - |
| `brandName` | `String` | - |
| `categoryName` | `String` | - |
| `mainPic` | `String` | - |
| `status` | `Integer` | - |
| `remark` | `String` | - |
| `createTime` | `LocalDateTime` | - |


#### ❖ importSelectionItem

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/goods-master/import-selection-item`
- **返回类型**：`CommonResult<Long>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsGoodsMasterImportSelectionItemReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsGoodsMasterImportSelectionItemReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `selectionItemId` | `Long` | 选品主题商品快照ID |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Long>`。


#### ❖ getSourceMappingPage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/goods-master/source/page`
- **返回类型**：`CommonResult<PageResult<CpsGoodsSourceMappingRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsGoodsSourceMappingPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsGoodsSourceMappingRespVO>>`。


#### ❖ getPriceSnapshotPage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/goods-master/price-snapshot/page`
- **返回类型**：`CommonResult<PageResult<CpsGoodsPriceSnapshotRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsGoodsPriceSnapshotPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsGoodsPriceSnapshotRespVO>>`。


### 控制器：`AppCpsGoodsController` (用户 APP - CPS商品搜索与转链)

> **职责说明**：移动端跨平台商品搜索、领券转链、同款比价、热销精选与口令解析  
> **基础路径**：`/app-api/cps/goods`

#### ❖ searchGoods

- **请求方式**：`REQUEST`
- **完整路径**：`/app-api/cps/goods/cps/goods`
- **返回类型**：`CommonResult<AppCpsGoodsSearchResult>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `AppCpsGoodsSearchReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<AppCpsGoodsSearchResult>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `list` | `List<AppCpsGoodsRespVO>` | 商品列表 |
| `total` | `Long` | 总数量（部分平台不支持，返回-1） |
| `pageNo` | `Integer` | 当前页码 |
| `pageSize` | `Integer` | 每页大小 |
| `nextPageId` | `String` | 下一页标识（部分平台使用游标翻页） |


#### ❖ compareGoods

- **请求方式**：`GET`
- **完整路径**：`/app-api/cps/goods/compare`
- **返回类型**：`CommonResult<AppCpsGoodsCompareRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `AppCpsGoodsCompareReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<AppCpsGoodsCompareRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `list` | `List<AppCpsGoodsRespVO>` | 比价候选商品 |
| `cheapestGoods` | `AppCpsGoodsRespVO` | 最低价商品 |
| `highestRebateGoods` | `AppCpsGoodsRespVO` | 最高返利商品 |
| `bestOverallGoods` | `AppCpsGoodsRespVO` | 综合推荐商品 |


#### ❖ getDetail

- **请求方式**：`GET`
- **完整路径**：`/app-api/cps/goods/detail`
- **返回类型**：`CommonResult<AppCpsGoodsRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `AppCpsGoodsDetailReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<AppCpsGoodsRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `goodsId` | `String` | 商品ID（平台原始ID） |
| `goodsSign` | `String` | 商品goodsSign（拼多多转链需要） |
| `platformCode` | `String` | 平台编码 |
| `title` | `String` | 商品标题 |
| `mainPic` | `String` | 商品主图 |
| `originalPrice` | `BigDecimal` | 商品原价（元） |
| `actualPrice` | `BigDecimal` | 券后价（元） |
| `couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `couponConditions` | `BigDecimal` | 优惠券使用门槛（元） |
| `couponTotalNum` | `Long` | 优惠券总量 |
| `couponRemainNum` | `Long` | 优惠券剩余量 |
| `couponReceiveNum` | `Long` | 优惠券领取量 |
| `couponStartTime` | `String` | 优惠券开始时间 |
| `couponEndTime` | `String` | 优惠券结束时间 |
| `estimateRebateAmount` | `BigDecimal` | 预估返利金额（元，已计算用户返利比例） |
| *...* | *...* | *(共计 27 个属性，详情见代码定义)* |


#### ❖ parseContent

- **请求方式**：`POST`
- **完整路径**：`/app-api/cps/goods/parse`
- **返回类型**：`CommonResult<AppCpsGoodsParseRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `AppCpsGoodsParseReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `AppCpsGoodsParseReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | 平台编码 |
| `originalContent` | `String` | 原始商品链接、商品ID或口令 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<AppCpsGoodsParseRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | 平台编码 |
| `supported` | `Boolean` | 是否解析成功或内容是否支持 |
| `goodsId` | `String` | 平台商品ID |
| `goodsSign` | `String` | 平台商品goodsSign |
| `itemLink` | `String` | 商品原始链接 |
| `couponLink` | `String` | 优惠券链接 |
| `sourceLink` | `String` | 来源长链，例如二合一外层链接 |
| `title` | `String` | 商品标题 |
| `parseSource` | `String` | 解析来源 local/platform |
| `failureCode` | `String` | 失败编码 |
| `failureReason` | `String` | 失败原因 |
| `mainPic` | `String` | 商品主图 |
| `originalPrice` | `BigDecimal` | 商品原价（元） |
| `actualPrice` | `BigDecimal` | 券后价（元） |
| `couponPrice` | `BigDecimal` | 优惠券金额（元） |
| *...* | *...* | *(共计 21 个属性，详情见代码定义)* |


#### ❖ generateLink

- **请求方式**：`POST`
- **完整路径**：`/app-api/cps/goods/link`
- **返回类型**：`CommonResult<AppCpsLinkRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `AppCpsLinkReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `AppCpsLinkReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | 平台编码 |
| `goodsId` | `String` | 商品ID（淘宝/京东必填，拼多多传 goodsSign 时可不填） |
| `goodsSign` | `String` | 商品goodsSign（拼多多必填，传此字段时 goodsId 可不填） |
| `adzoneId` | `String` | 推广位ID（不传则使用平台/会员默认推广位） |
| `originalContent` | `String` | 用户粘贴的完整商品链接或口令，用于供应商万能转链 |
| `vendorCode` | `String` | 搜索结果所属 API 供应商编码（可选，用于保持搜索与转链供应商一致） |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<AppCpsLinkRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `shortUrl` | `String` | 推广短链接（优先使用） |
| `longUrl` | `String` | 推广长链接 |
| `tpwd` | `String` | 淘口令（淘宝专用） |
| `mobileUrl` | `String` | 移动端链接（拼多多专用） |
| `promotionUrl` | `String` | 推荐购买链接（移动端链接、短链接或长链接） |
| `commandLabel` | `String` | 口令名称 |
| `command` | `String` | 平台口令 |
| `actualPrice` | `BigDecimal` | 券后价（元） |
| `commissionRate` | `BigDecimal` | 佣金比例（百分比） |
| `estimateRebateAmount` | `BigDecimal` | 预估返利金额（元，已计算用户返利比例） |
| `couponInfo` | `String` | 优惠券信息 |
| `platformCode` | `String` | 平台编码 |
| `goodsId` | `String` | 商品ID |
| `goodsSign` | `String` | 商品goodsSign |
| `title` | `String` | 商品标题 |
| *...* | *...* | *(共计 18 个属性，详情见代码定义)* |


### 控制器：`AppCpsBrowseHistoryController` (用户 APP - CPS 浏览足迹)

> **职责说明**：用户商品足迹记录、分页与一键清空  
> **基础路径**：`/app-api/cps/browse-history`

#### ❖ record

- **请求方式**：`REQUEST`
- **完整路径**：`/app-api/cps/browse-history/cps/browse-history`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `AppCpsMemberGoodsRecordSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `AppCpsMemberGoodsRecordSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | 平台编码 |
| `goodsId` | `String` | 平台商品 ID |
| `goodsSign` | `String` | 平台商品签名 |
| `title` | `String` | 商品标题 |
| `mainPic` | `String` | 商品主图 |
| `originalPrice` | `BigDecimal` | 商品原价（元） |
| `actualPrice` | `BigDecimal` | 券后价（元） |
| `couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `estimateRebateAmount` | `BigDecimal` | 预估返利金额（元） |
| `monthSales` | `Long` | 近 30 天销量 |
| `shopName` | `String` | 店铺名称 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ getPage

- **请求方式**：`GET`
- **完整路径**：`/app-api/cps/browse-history/page`
- **返回类型**：`CommonResult<PageResult<AppCpsMemberGoodsRecordRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `AppCpsMemberGoodsRecordPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<AppCpsMemberGoodsRecordRespVO>>`。


#### ❖ clean

- **请求方式**：`DELETE`
- **完整路径**：`/app-api/cps/browse-history/clean`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


### 控制器：`AppCpsFavoriteController` (用户 APP - CPS 商品收藏)

> **职责说明**：用户心愿单与收藏夹管理  
> **基础路径**：`/app-api/cps/favorite`

#### ❖ create

- **请求方式**：`REQUEST`
- **完整路径**：`/app-api/cps/favorite/cps/favorite`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `AppCpsMemberGoodsRecordSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `AppCpsMemberGoodsRecordSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | 平台编码 |
| `goodsId` | `String` | 平台商品 ID |
| `goodsSign` | `String` | 平台商品签名 |
| `title` | `String` | 商品标题 |
| `mainPic` | `String` | 商品主图 |
| `originalPrice` | `BigDecimal` | 商品原价（元） |
| `actualPrice` | `BigDecimal` | 券后价（元） |
| `couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `estimateRebateAmount` | `BigDecimal` | 预估返利金额（元） |
| `monthSales` | `Long` | 近 30 天销量 |
| `shopName` | `String` | 店铺名称 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ delete

- **请求方式**：`DELETE`
- **完整路径**：`/app-api/cps/favorite/delete`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `AppCpsMemberGoodsIdentityReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `AppCpsMemberGoodsIdentityReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | 平台编码 |
| `goodsId` | `String` | 平台商品 ID |
| `goodsSign` | `String` | 平台商品签名 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ getPage

- **请求方式**：`GET`
- **完整路径**：`/app-api/cps/favorite/page`
- **返回类型**：`CommonResult<PageResult<AppCpsMemberGoodsRecordRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `AppCpsMemberGoodsRecordPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<AppCpsMemberGoodsRecordRespVO>>`。


### 控制器：`CpsSelectionThemeController` (管理后台 - CPS选品主题与场景池)

> **职责说明**：精选主题维护、智能选品池管理、场景化推荐商品绑定与上下架  
> **基础路径**：`/admin-api/cps/selection-theme`

#### ❖ createTheme

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/selection-theme/cps/selection-theme`
- **返回类型**：`CommonResult<Long>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsSelectionThemeSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsSelectionThemeSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID |
| `themeCode` | `String` | 主题编码 |
| `themeName` | `String` | 主题名称 |
| `themeType` | `String` | 主题类型 |
| `promotionEvent` | `String` | 大促标识 |
| `platformCodes` | `String` | 平台范围，逗号分隔 |
| `vendorCode` | `String` | 供应商编码 |
| `coverPic` | `String` | 封面图 |
| `description` | `String` | 描述 |
| `tags` | `String` | 标签，逗号分隔 |
| `ruleJson` | `String` | 主题规则 JSON |
| `aiPrompt` | `String` | AI Prompt |
| `aiSummary` | `String` | AI 摘要 |
| `status` | `String` | 状态 |
| `goodsSquareVisible` | `Integer` | 是否展示到返利商品广场：0否 1是 |
| `startTime` | `LocalDateTime` | 上线时间 |
| `endTime` | `LocalDateTime` | 下线时间 |
| `sort` | `Integer` | 排序 |
| `remark` | `String` | 备注 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Long>`。


#### ❖ updateTheme

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/selection-theme/update`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsSelectionThemeSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsSelectionThemeSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID |
| `themeCode` | `String` | 主题编码 |
| `themeName` | `String` | 主题名称 |
| `themeType` | `String` | 主题类型 |
| `promotionEvent` | `String` | 大促标识 |
| `platformCodes` | `String` | 平台范围，逗号分隔 |
| `vendorCode` | `String` | 供应商编码 |
| `coverPic` | `String` | 封面图 |
| `description` | `String` | 描述 |
| `tags` | `String` | 标签，逗号分隔 |
| `ruleJson` | `String` | 主题规则 JSON |
| `aiPrompt` | `String` | AI Prompt |
| `aiSummary` | `String` | AI 摘要 |
| `status` | `String` | 状态 |
| `goodsSquareVisible` | `Integer` | 是否展示到返利商品广场：0否 1是 |
| `startTime` | `LocalDateTime` | 上线时间 |
| `endTime` | `LocalDateTime` | 下线时间 |
| `sort` | `Integer` | 排序 |
| `remark` | `String` | 备注 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ deleteTheme

- **请求方式**：`DELETE`
- **完整路径**：`/admin-api/cps/selection-theme/delete`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ deleteThemeList

- **请求方式**：`DELETE`
- **完整路径**：`/admin-api/cps/selection-theme/delete-list`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("ids"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ getTheme

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/selection-theme/get`
- **返回类型**：`CommonResult<CpsSelectionThemeRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsSelectionThemeRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 管理后台 - CPS选品主题 Response VO |
| `themeCode` | `String` | - |
| `themeName` | `String` | - |
| `themeType` | `String` | - |
| `promotionEvent` | `String` | - |
| `platformCodes` | `String` | - |
| `vendorCode` | `String` | - |
| `coverPic` | `String` | - |
| `description` | `String` | - |
| `tags` | `String` | - |
| `ruleJson` | `String` | - |
| `aiPrompt` | `String` | - |
| `aiSummary` | `String` | - |
| `status` | `String` | - |
| `goodsSquareVisible` | `Integer` | - |
| *...* | *...* | *(共计 23 个属性，详情见代码定义)* |


#### ❖ getThemePage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/selection-theme/page`
- **返回类型**：`CommonResult<PageResult<CpsSelectionThemeRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsSelectionThemePageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsSelectionThemeRespVO>>`。


#### ❖ getThemeStats

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/selection-theme/stats`
- **返回类型**：`CommonResult<CpsSelectionThemeStatsRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsSelectionThemePageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsSelectionThemeStatsRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `total` | `Long` | 主题总数 |
| `draft` | `Long` | 草稿数量 |
| `published` | `Long` | 已发布数量 |
| `offline` | `Long` | 已下线数量 |


#### ❖ publishTheme

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/selection-theme/publish`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ offlineTheme

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/selection-theme/offline`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ aiRecommend

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/selection-theme/ai-recommend`
- **返回类型**：`CommonResult<CpsSelectionThemeOperationRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsSelectionThemeAiRecommendReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsSelectionThemeAiRecommendReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `themeId` | `Long` | 管理后台 - CPS选品主题 AI 推荐 Request VO |
| `objective` | `String` | 运营输入的主题目标 |
| `ruleJson` | `String` | 临时覆盖规则 JSON |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsSelectionThemeOperationRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `themeId` | `Long` | 管理后台 - CPS选品主题操作 Response VO |
| `status` | `String` | - |
| `pulledCount` | `Integer` | - |
| `importedCount` | `Integer` | - |
| `message` | `String` | - |


#### ❖ vendorPull

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/selection-theme/vendor-pull`
- **返回类型**：`CommonResult<CpsSelectionThemeOperationRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsSelectionThemeVendorPullReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsSelectionThemeVendorPullReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `themeId` | `Long` | 管理后台 - CPS选品主题第三方拉取 Request VO |
| `ruleJson` | `String` | 临时覆盖规则 JSON |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsSelectionThemeOperationRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `themeId` | `Long` | 管理后台 - CPS选品主题操作 Response VO |
| `status` | `String` | - |
| `pulledCount` | `Integer` | - |
| `importedCount` | `Integer` | - |
| `message` | `String` | - |


#### ❖ syncDataokeThemes

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/selection-theme/dataoke-theme-sync`
- **返回类型**：`CommonResult<CpsSelectionThemeOperationRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsSelectionThemeSyncReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsSelectionThemeSyncReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `vendorCode` | `String` | 供应商编码，默认 dataoke |
| `sourceCode` | `String` | 选品库同步源编码，默认 SCENE_PALLET |
| `themeNamePrefix` | `String` | 主题名前缀，最终主题名为 前缀_列表主题名 |
| `themeListUrl` | `String` | 主题列表请求 URL 或路径 |
| `themeListParamsJson` | `String` | 主题列表请求可选参数 JSON |
| `goodsListUrl` | `String` | 主题商品列表请求 URL 或路径 |
| `goodsListParamsJson` | `String` | 主题商品列表请求可选参数 JSON |
| `keyword` | `String` | 关键词过滤 |
| `maxPages` | `Integer` | 同步页数 |
| `pageSize` | `Integer` | 每页主题数 |
| `syncGoods` | `Boolean` | 是否同步主题下商品 |
| `goodsPullCount` | `Integer` | 每个主题同步商品数 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsSelectionThemeOperationRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `themeId` | `Long` | 管理后台 - CPS选品主题操作 Response VO |
| `status` | `String` | - |
| `pulledCount` | `Integer` | - |
| `importedCount` | `Integer` | - |
| `message` | `String` | - |


#### ❖ syncVendorThemes

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/selection-theme/vendor-theme-sync`
- **返回类型**：`CommonResult<CpsSelectionThemeOperationRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsSelectionThemeSyncReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsSelectionThemeSyncReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `vendorCode` | `String` | 供应商编码，默认 dataoke |
| `sourceCode` | `String` | 选品库同步源编码，默认 SCENE_PALLET |
| `themeNamePrefix` | `String` | 主题名前缀，最终主题名为 前缀_列表主题名 |
| `themeListUrl` | `String` | 主题列表请求 URL 或路径 |
| `themeListParamsJson` | `String` | 主题列表请求可选参数 JSON |
| `goodsListUrl` | `String` | 主题商品列表请求 URL 或路径 |
| `goodsListParamsJson` | `String` | 主题商品列表请求可选参数 JSON |
| `keyword` | `String` | 关键词过滤 |
| `maxPages` | `Integer` | 同步页数 |
| `pageSize` | `Integer` | 每页主题数 |
| `syncGoods` | `Boolean` | 是否同步主题下商品 |
| `goodsPullCount` | `Integer` | 每个主题同步商品数 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsSelectionThemeOperationRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `themeId` | `Long` | 管理后台 - CPS选品主题操作 Response VO |
| `status` | `String` | - |
| `pulledCount` | `Integer` | - |
| `importedCount` | `Integer` | - |
| `message` | `String` | - |


#### ❖ listItems

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/selection-theme/items/list`
- **返回类型**：`CommonResult<List<CpsSelectionThemeItemRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("themeId"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpsSelectionThemeItemRespVO>>`。


#### ❖ getItemPage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/selection-theme/items/page`
- **返回类型**：`CommonResult<PageResult<CpsSelectionThemeItemRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsSelectionThemeItemPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsSelectionThemeItemRespVO>>`。


#### ❖ importItems

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/selection-theme/items/import`
- **返回类型**：`CommonResult<Integer>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsSelectionThemeItemImportReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsSelectionThemeItemImportReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `themeId` | `Long` | 主题ID |
| `sourceType` | `String` | 来源类型 |
| `items` | `List<ImportItem>` | 导入商品列表 |
| `platformCode` | `String` | - |
| `vendorCode` | `String` | - |
| `goodsId` | `String` | - |
| `goodsSign` | `String` | - |
| `title` | `String` | - |
| `mainPic` | `String` | - |
| `originalPrice` | `BigDecimal` | - |
| `actualPrice` | `BigDecimal` | - |
| `couponPrice` | `BigDecimal` | - |
| `commissionRate` | `BigDecimal` | - |
| `commissionAmount` | `BigDecimal` | - |
| `monthSales` | `Long` | - |
| `shopName` | `String` | - |
| `brandName` | `String` | - |
| `categoryName` | `String` | - |
| `activityTag` | `String` | - |
| `rankTag` | `String` | - |
| `sellingPoint` | `String` | - |
| `recommendScore` | `BigDecimal` | - |
| `recommendReason` | `String` | - |
| `topFlag` | `Integer` | - |
| `status` | `String` | - |
| `itemLink` | `String` | - |
| `sort` | `Integer` | - |
| `rawData` | `String` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Integer>`。


#### ❖ updateItemSort

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/selection-theme/items/sort`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsSelectionThemeItemSortReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsSelectionThemeItemSortReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `themeId` | `Long` | 管理后台 - CPS选品主题商品排序 Request VO |
| `items` | `List<SortItem>` | - |
| `id` | `Long` | - |
| `sort` | `Integer` | - |
| `topFlag` | `Integer` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ updateItemStatus

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/selection-theme/items/status`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsSelectionThemeItemStatusReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsSelectionThemeItemStatusReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `ids` | `List<Long>` | 管理后台 - CPS选品主题商品状态 Request VO |
| `status` | `String` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ deleteItem

- **请求方式**：`DELETE`
- **完整路径**：`/admin-api/cps/selection-theme/items/delete`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ listPromotionTemplates

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/selection-theme/templates`
- **返回类型**：`CommonResult<List<CpsSelectionThemeTemplateRespVO>>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpsSelectionThemeTemplateRespVO>>`。


#### ❖ createFromTemplate

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/selection-theme/templates/create`
- **返回类型**：`CommonResult<Long>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsSelectionThemeTemplateCreateReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsSelectionThemeTemplateCreateReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `templateCode` | `String` | 管理后台 - CPS选品大促模板创建 Request VO |
| `themeCode` | `String` | 主题编码，不填自动生成 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Long>`。


#### ❖ refreshAiSavedFilter

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/selection-theme/ai-saved-filters/refresh`
- **返回类型**：`CommonResult<CpsSelectionThemeOperationRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsSelectionThemeOperationRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `themeId` | `Long` | 管理后台 - CPS选品主题操作 Response VO |
| `status` | `String` | - |
| `pulledCount` | `Integer` | - |
| `importedCount` | `Integer` | - |
| `message` | `String` | - |


#### ❖ listAiReviews

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/selection-theme/ai-reviews/list`
- **返回类型**：`CommonResult<List<CpsSelectionAiReviewRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("reviewContextId"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpsSelectionAiReviewRespVO>>`。


#### ❖ upsertAiReview

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/selection-theme/ai-reviews`
- **返回类型**：`CommonResult<Long>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsSelectionAiReviewReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsSelectionAiReviewReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `reviewContextId` | `String` | 管理后台 - AI 选品结果人工复核 Request VO |
| `platformCode` | `String` | - |
| `vendorCode` | `String` | - |
| `goodsId` | `String` | - |
| `goodsSign` | `String` | - |
| `title` | `String` | - |
| `mainPic` | `String` | - |
| `reviewStatus` | `String` | - |
| `remark` | `String` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Long>`。


#### ❖ updateItemPriceTrackStatus

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/selection-theme/items/price-track-status`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsSelectionThemeItemPriceTrackReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsSelectionThemeItemPriceTrackReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 商品快照ID |
| `platformCode` | `String` | 平台编码 |
| `goodsId` | `String` | 商品ID |
| `vendorCode` | `String` | 供应商编码 |
| `title` | `String` | 商品标题 |
| `mainPic` | `String` | 商品主图 |
| `actualPrice` | `BigDecimal` | 券后价（元） |
| `originalPrice` | `BigDecimal` | 原价（元） |
| `couponPrice` | `BigDecimal` | 优惠券（元） |
| `priceTrackStatus` | `Integer` | 价格跟踪状态：0关闭 1开启 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ batchUpdateItemPriceTrackStatus

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/selection-theme/items/price-track-status/batch`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsSelectionThemeItemPriceTrackBatchReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsSelectionThemeItemPriceTrackBatchReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `ids` | `List<Long>` | 商品快照ID列表 |
| `priceTrackStatus` | `Integer` | 价格跟踪状态：0关闭 1开启 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ pullItemPrice

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/selection-theme/items/pull-price`
- **返回类型**：`CommonResult<CpsGoodsPricePointVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsGoodsPricePointVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 快照ID |
| `snapshotTime` | `LocalDateTime` | 快照时间 |
| `endTime` | `LocalDateTime` | 价格维持截止时间（若价格未变动则顺延） |
| `actualPrice` | `BigDecimal` | 券后价（元） |
| `originalPrice` | `BigDecimal` | 原价（元） |
| `couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `commissionRate` | `BigDecimal` | 佣金率（%） |
| `commissionAmount` | `BigDecimal` | 预估佣金（元） |
| `monthSales` | `Long` | 近30天销量 |
| `shopName` | `String` | 店铺名称 |
| `activityTag` | `String` | 活动标签 |


#### ❖ getPriceTrend

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/selection-theme/items/price-trend`
- **返回类型**：`CommonResult<CpsGoodsPriceTrendRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"selectionItemId"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsGoodsPriceTrendRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `trackStatus` | `Integer` | 价格跟踪状态：0未开启 1已开启 |
| `selectionItemId` | `Long` | 选品库商品快照ID |
| `goodsId` | `String` | 商品ID |
| `platformCode` | `String` | 平台编码 |
| `vendorCode` | `String` | 供应商编码 |
| `title` | `String` | 商品标题 |
| `currentPrice` | `BigDecimal` | 当前券后价（元） |
| `originalPrice` | `BigDecimal` | 当前原价（元） |
| `couponPrice` | `BigDecimal` | 当前优惠券（元） |
| `minPrice` | `BigDecimal` | 历史最低券后价（元） |
| `maxPrice` | `BigDecimal` | 历史最高券后价（元） |
| `avgPrice` | `BigDecimal` | 历史平均券后价（元） |
| `priceChange` | `BigDecimal` | 价格变动金额（元，最新相较最初；负为降价，正为涨价） |
| `lastTrackTime` | `LocalDateTime` | 最近一次价格跟踪抓取时间 |
| `historyList` | `List<CpsGoodsPricePointVO>` | 价格趋势走势数据序列 |


## 2. 官方活动广场与营销推广中心

**功能说明**：支持饿了么外卖、美团外卖、打车加油、拼多多大促、京东限时抢购等官方 CPS 营销活动的集中配置与一键领券推广；同时提供企业级营销短链系统、多渠道点击埋点追踪、转化漏斗分析及优惠券池管理。

### 接口全览清单

| 控制器类 | 模块定位 | 接口总数 | 核心 API 路径摘要 |
| :--- | :--- | :---: | :--- |
| `CpsRebateActivityController` | 管理后台 - CPS返利活动广场 | 9 | `REQUEST /admin-api/cps/rebate-activity/cps/rebate-activity`, `PUT /admin-api/cps/rebate-activity/update` ... 等共 9 个 |
| `AppCpsRebateActivityController` | 用户 APP - CPS 官方活动 | 1 | `REQUEST /app-api/cps/rebate-activity/cps/rebate-activity` |
| `CpsMarketingShortLinkController` | 管理后台 - CPS营销短链 | 2 | `REQUEST /admin-api/cps/marketing-short-link/cps/marketing-short-link`, `GET /admin-api/cps/marketing-short-link/page` |
| `AppCpsMarketingShortLinkRedirectController` | 用户 APP - 短链 302 跳转 | 1 | `REQUEST /app-api/cps/s/cps/s` |
| `CpsMarketingClickEventController` | 管理后台 - 营销点击事件 | 2 | `REQUEST /admin-api/cps/marketing-click-event/cps/marketing-click-event`, `GET /admin-api/cps/marketing-click-event/page` |
| `AppCpsMarketingController` | 用户 APP - 营销活动位 | 4 | `REQUEST /app-api/cps/marketing/cps/marketing`, `GET /app-api/cps/marketing/activity-center` ... 等共 4 个 |
| `CpsMarketingFunnelController` | 管理后台 - 营销转化漏斗 | 1 | `REQUEST /admin-api/cps/marketing-funnel/cps/marketing-funnel` |
| `CpsCouponPoolController` | 管理后台 - CPS 优惠券池 | 3 | `REQUEST /admin-api/cps/coupon-pool/cps/coupon-pool`, `POST /admin-api/cps/coupon-pool/save` ... 等共 3 个 |

### 控制器：`CpsRebateActivityController` (管理后台 - CPS返利活动广场)

> **职责说明**：官方品牌活动/限时大促活动录入、状态管理与一键取链  
> **基础路径**：`/admin-api/cps/rebate-activity`

#### ❖ createActivity

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/rebate-activity/cps/rebate-activity`
- **返回类型**：`CommonResult<Long>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsRebateActivitySaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsRebateActivitySaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID |
| `activityName` | `String` | 活动名称 |
| `activityType` | `String` | 专题类型 |
| `platformCode` | `String` | 平台编码 |
| `mainPic` | `String` | 活动主图 |
| `shortDesc` | `String` | 短描述 |
| `rebateDesc` | `String` | 返利文案 |
| `billingType` | `String` | 计费类型 |
| `promotionCount` | `Integer` | 推广数 |
| `sourceType` | `String` | 来源类型 |
| `externalActivityId` | `String` | 外部活动ID |
| `tagText` | `String` | 标签文案 |
| `jumpType` | `String` | 跳转类型 |
| `jumpUrl` | `String` | 跳转地址 |
| `searchKeyword` | `String` | 搜索关键词 |
| `sort` | `Integer` | 排序 |
| `status` | `Integer` | 状态（0禁用 1启用） |
| `startTime` | `LocalDateTime` | 上线时间 |
| `endTime` | `LocalDateTime` | 下线时间 |
| `remark` | `String` | 备注 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Long>`。


#### ❖ updateActivity

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/rebate-activity/update`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsRebateActivitySaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsRebateActivitySaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID |
| `activityName` | `String` | 活动名称 |
| `activityType` | `String` | 专题类型 |
| `platformCode` | `String` | 平台编码 |
| `mainPic` | `String` | 活动主图 |
| `shortDesc` | `String` | 短描述 |
| `rebateDesc` | `String` | 返利文案 |
| `billingType` | `String` | 计费类型 |
| `promotionCount` | `Integer` | 推广数 |
| `sourceType` | `String` | 来源类型 |
| `externalActivityId` | `String` | 外部活动ID |
| `tagText` | `String` | 标签文案 |
| `jumpType` | `String` | 跳转类型 |
| `jumpUrl` | `String` | 跳转地址 |
| `searchKeyword` | `String` | 搜索关键词 |
| `sort` | `Integer` | 排序 |
| `status` | `Integer` | 状态（0禁用 1启用） |
| `startTime` | `LocalDateTime` | 上线时间 |
| `endTime` | `LocalDateTime` | 下线时间 |
| `remark` | `String` | 备注 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ deleteActivity

- **请求方式**：`DELETE`
- **完整路径**：`/admin-api/cps/rebate-activity/delete`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ getActivity

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/rebate-activity/get`
- **返回类型**：`CommonResult<CpsRebateActivityRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsRebateActivityRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID |
| `activityName` | `String` | 活动名称 |
| `activityType` | `String` | 专题类型 |
| `platformCode` | `String` | 平台编码 |
| `mainPic` | `String` | 活动主图 |
| `shortDesc` | `String` | 短描述 |
| `rebateDesc` | `String` | 返利文案 |
| `billingType` | `String` | 计费类型 |
| `promotionCount` | `Integer` | 推广数 |
| `sourceType` | `String` | 来源类型 |
| `externalActivityId` | `String` | 外部活动ID |
| `tagText` | `String` | 标签文案 |
| `jumpType` | `String` | 跳转类型 |
| `jumpUrl` | `String` | 跳转地址 |
| `searchKeyword` | `String` | 搜索关键词 |
| *...* | *...* | *(共计 21 个属性，详情见代码定义)* |


#### ❖ getActivityPage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/rebate-activity/page`
- **返回类型**：`CommonResult<PageResult<CpsRebateActivityRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsRebateActivityPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsRebateActivityRespVO>>`。


#### ❖ getEnabledActivityList

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/rebate-activity/list-enabled`
- **返回类型**：`CommonResult<List<CpsRebateActivityRespVO>>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpsRebateActivityRespVO>>`。


#### ❖ getActivityCenter

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/rebate-activity/center`
- **返回类型**：`CommonResult<CpsRebateActivityCenterRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `CpsRebateActivityCenterReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsRebateActivityCenterRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `tabs` | `List<Tab>` | 平台/场景页签 |
| `billingTypeOptions` | `List<Option>` | 计费类型选项 |
| `cards` | `List<Card>` | 活动卡片列表 |
| `total` | `Long` | 总量 |
| `pageNo` | `Integer` | 页码 |
| `pageSize` | `Integer` | 每页条数 |
| `platformCode` | `String` | 平台编码 |
| `platformName` | `String` | 平台名称 |
| `platformLogo` | `String` | 平台 Logo |
| `activityCount` | `Integer` | 活动数量 |
| `value` | `String` | 选项值 |
| `label` | `String` | 选项名称 |
| `count` | `Integer` | 活动数量 |
| `id` | `Long` | 活动 ID |
| `activityName` | `String` | 活动名称 |
| *...* | *...* | *(共计 37 个属性，详情见代码定义)* |


#### ❖ generatePromotionContent

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/rebate-activity/promotion`
- **返回类型**：`CommonResult<CpsRebateActivityPromotionRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsRebateActivityPromotionReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsRebateActivityPromotionReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `activityId` | `Long` | 活动 ID |
| `memberId` | `Long` | 归因会员 ID |
| `adzoneId` | `String` | 推广位 ID / PID |
| `channelTag` | `String` | 渠道标识，用于文案标记 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsRebateActivityPromotionRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `linkStatus` | `String` | 生成状态 SUCCESS/INTERNAL_FALLBACK/FAILED |
| `linkType` | `String` | 链接类型 EXTERNAL_PROMOTION/INTERNAL_LANDING/NONE |
| `linkMessage` | `String` | 生成提示 |
| `attributionStatus` | `String` | 归因状态 MEMBER_TRACKED/CHANNEL_TRACKED/UNTRACKED |
| `attributionMessage` | `String` | 订单归因提示 |
| `activityId` | `Long` | 活动 ID |
| `activityName` | `String` | 活动名称 |
| `platformCode` | `String` | 平台编码 |
| `adzoneId` | `String` | 推广位 ID / PID |
| `channelTag` | `String` | 渠道标识 |
| `promotionUrl` | `String` | 可投放活动链接 |
| `tpwd` | `String` | 淘口令 |
| `longTpwd` | `String` | 长淘口令 |
| `promotionContent` | `String` | 可复制推广文案 |


#### ❖ syncActivities

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/rebate-activity/sync`
- **返回类型**：`CommonResult<CpsRebateActivitySyncRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsRebateActivitySyncReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsRebateActivitySyncReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `vendorCode` | `String` | 供应商编码：all/dataoke/haodanku/jutuike，all 表示同步大淘客和好单库 |
| `platformCode` | `String` | 平台编码 |
| `keyword` | `String` | 搜索关键词 |
| `pageSize` | `Integer` | 每页条数 |
| `maxPages` | `Integer` | 最大同步页数；不传则同步到接口最后一页 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsRebateActivitySyncRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `insertedCount` | `Integer` | 新增数量 |
| `updatedCount` | `Integer` | 更新数量 |
| `skippedCount` | `Integer` | 跳过数量 |


### 控制器：`AppCpsRebateActivityController` (用户 APP - CPS 官方活动)

> **职责说明**：移动端活动中心、分类活动展示、个人推广链接获取  
> **基础路径**：`/app-api/cps/rebate-activity`

#### ❖ generatePromotion

- **请求方式**：`REQUEST`
- **完整路径**：`/app-api/cps/rebate-activity/cps/rebate-activity`
- **返回类型**：`CommonResult<CpsRebateActivityPromotionRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `AppCpsRebateActivityPromotionReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `AppCpsRebateActivityPromotionReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `activityId` | `Long` | 用户 APP - CPS 活动推广链接 Request VO |
| `channelTag` | `String` | - |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsRebateActivityPromotionRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `linkStatus` | `String` | 生成状态 SUCCESS/INTERNAL_FALLBACK/FAILED |
| `linkType` | `String` | 链接类型 EXTERNAL_PROMOTION/INTERNAL_LANDING/NONE |
| `linkMessage` | `String` | 生成提示 |
| `attributionStatus` | `String` | 归因状态 MEMBER_TRACKED/CHANNEL_TRACKED/UNTRACKED |
| `attributionMessage` | `String` | 订单归因提示 |
| `activityId` | `Long` | 活动 ID |
| `activityName` | `String` | 活动名称 |
| `platformCode` | `String` | 平台编码 |
| `adzoneId` | `String` | 推广位 ID / PID |
| `channelTag` | `String` | 渠道标识 |
| `promotionUrl` | `String` | 可投放活动链接 |
| `tpwd` | `String` | 淘口令 |
| `longTpwd` | `String` | 长淘口令 |
| `promotionContent` | `String` | 可复制推广文案 |


### 控制器：`CpsMarketingShortLinkController` (管理后台 - CPS营销短链)

> **职责说明**：营销推广短链生成、有效期限与溯源渠道绑定  
> **基础路径**：`/admin-api/cps/marketing-short-link`

#### ❖ createShortLink

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/marketing-short-link/cps/marketing-short-link`
- **返回类型**：`CommonResult<CpsMarketingShortLinkRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsMarketingShortLinkCreateReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsMarketingShortLinkCreateReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `targetUrl` | `String` | 目标跳转链接 |
| `platformCode` | `String` | 平台编码 |
| `vendorCode` | `String` | 供应商编码 |
| `transferRecordId` | `Long` | 已有转链记录ID |
| `campaignId` | `String` | 营销活动ID |
| `creativeId` | `String` | 素材ID |
| `channelCode` | `String` | 渠道编码 |
| `memberAttributionKey` | `String` | 会员归因键，仅用于服务端计算摘要，不落库明文 |
| `expireTime` | `LocalDateTime` | 过期时间 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsMarketingShortLinkRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 短链ID |
| `shortCode` | `String` | 短码 |
| `targetUrl` | `String` | 目标跳转链接 |
| `platformCode` | `String` | 平台编码 |
| `vendorCode` | `String` | 供应商编码 |
| `transferRecordId` | `Long` | 已有转链记录ID |
| `campaignId` | `String` | 营销活动ID |
| `creativeId` | `String` | 素材ID |
| `channelCode` | `String` | 渠道编码 |
| `memberAttributionHash` | `String` | 会员归因摘要 |
| `requestHash` | `String` | 请求摘要 |
| `status` | `Integer` | 状态 |
| `expireTime` | `LocalDateTime` | 过期时间 |
| `accessCount` | `Long` | 访问次数 |
| `lastAccessTime` | `LocalDateTime` | 最近访问时间 |


#### ❖ getShortLinkPage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/marketing-short-link/page`
- **返回类型**：`CommonResult<PageResult<CpsMarketingShortLinkRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsMarketingShortLinkPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsMarketingShortLinkRespVO>>`。


### 控制器：`AppCpsMarketingShortLinkRedirectController` (用户 APP - 短链 302 跳转)

> **职责说明**：高效短链解析、点击打点与无缝跳转电商目标页  
> **基础路径**：`/app-api/cps/s`

#### ❖ redirect

- **请求方式**：`REQUEST`
- **完整路径**：`/app-api/cps/s/cps/s`
- **返回类型**：`RedirectView`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@PathVariable("shortCode"` | `` | Path | 是 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `RedirectView`。


### 控制器：`CpsMarketingClickEventController` (管理后台 - 营销点击事件)

> **职责说明**：点击日志追踪、IP与设备指纹分析、归因事件回溯  
> **基础路径**：`/admin-api/cps/marketing-click-event`

#### ❖ recordClick

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/marketing-click-event/cps/marketing-click-event`
- **返回类型**：`CommonResult<CpsMarketingClickEventRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsMarketingClickEventRecordReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsMarketingClickEventRecordReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `shortCode` | `String` | 短码 |
| `ip` | `String` | IP |
| `userAgent` | `String` | User-Agent |
| `deviceFingerprint` | `String` | 设备指纹 |
| `memberAttributionKey` | `String` | 归因键，仅用于摘要计算 |
| `trustedSource` | `String` | 可信来源 |
| `clickTime` | `LocalDateTime` | 点击时间 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsMarketingClickEventRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 点击事件ID |
| `clickId` | `String` | 点击唯一ID |
| `shortCode` | `String` | 短码 |
| `shortLinkId` | `Long` | 短链ID |
| `campaignId` | `String` | 营销活动ID |
| `creativeId` | `String` | 素材ID |
| `channelCode` | `String` | 渠道编码 |
| `memberAttributionHash` | `String` | 归因摘要 |
| `ipHash` | `String` | IP摘要 |
| `userAgentHash` | `String` | UA摘要 |
| `deviceHash` | `String` | 设备摘要 |
| `dedupeKey` | `String` | 去重摘要 |
| `trustedSource` | `String` | 可信来源 |
| `status` | `Integer` | 状态 |
| `clickTime` | `LocalDateTime` | 点击时间 |


#### ❖ getClickEventPage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/marketing-click-event/page`
- **返回类型**：`CommonResult<PageResult<CpsMarketingClickEventRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsMarketingClickEventPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsMarketingClickEventRespVO>>`。


### 控制器：`AppCpsMarketingController` (用户 APP - 营销活动位)

> **职责说明**：客户端轮播 Banner、金刚区运营位、推荐流活动注入  
> **基础路径**：`/app-api/cps/marketing`

#### ❖ getActivities

- **请求方式**：`REQUEST`
- **完整路径**：`/app-api/cps/marketing/cps/marketing`
- **返回类型**：`CommonResult<List<AppCpsMarketingActivityCardRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `AppCpsMarketingActivitiesReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<AppCpsMarketingActivityCardRespVO>>`。


#### ❖ getActivityCenter

- **请求方式**：`GET`
- **完整路径**：`/app-api/cps/marketing/activity-center`
- **返回类型**：`CommonResult<List<AppCpsMarketingActivityRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `AppCpsMarketingActivityReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<AppCpsMarketingActivityRespVO>>`。


#### ❖ getSelectionThemes

- **请求方式**：`GET`
- **完整路径**：`/app-api/cps/marketing/selection-themes`
- **返回类型**：`CommonResult<List<AppCpsMarketingSelectionThemeRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `AppCpsMarketingSelectionThemeReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<AppCpsMarketingSelectionThemeRespVO>>`。


#### ❖ getSelectionThemeItems

- **请求方式**：`GET`
- **完整路径**：`/app-api/cps/marketing/selection-theme-items`
- **返回类型**：`CommonResult<List<AppCpsMarketingSelectionThemeItemRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("themeId"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<AppCpsMarketingSelectionThemeItemRespVO>>`。


### 控制器：`CpsMarketingFunnelController` (管理后台 - 营销转化漏斗)

> **职责说明**：曝光->点击->转链->下单->结算全链路漏斗分析  
> **基础路径**：`/admin-api/cps/marketing-funnel`

#### ❖ getFunnelSummary

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/marketing-funnel/cps/marketing-funnel`
- **返回类型**：`CommonResult<CpsMarketingFunnelRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `CpsMarketingFunnelReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsMarketingFunnelRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `exposureCount` | `Long` | 曝光数 |
| `clickCount` | `Long` | 点击数 |
| `transferCount` | `Long` | 转链数 |
| `orderCount` | `Long` | 订单数 |
| `settledOrderCount` | `Long` | 已结算订单数 |
| `rebateReadyOrderCount` | `Long` | 返利可处理订单数 |


### 控制器：`CpsCouponPoolController` (管理后台 - CPS 优惠券池)

> **职责说明**：内部优惠券、大额神券统一入池与发放控制  
> **基础路径**：`/admin-api/cps/coupon-pool`

#### ❖ getCouponPage

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/coupon-pool/cps/coupon-pool`
- **返回类型**：`CommonResult<PageResult<CpsCouponPoolRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsCouponPoolPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsCouponPoolRespVO>>`。


#### ❖ saveCoupon

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/coupon-pool/save`
- **返回类型**：`CommonResult<Long>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsCouponPoolSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsCouponPoolSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `masterId` | `Long` | - |
| `sourceMappingId` | `Long` | - |
| `platformCode` | `String` | - |
| `vendorCode` | `String` | - |
| `externalGoodsId` | `String` | - |
| `goodsSign` | `String` | - |
| `couponId` | `String` | - |
| `couponName` | `String` | - |
| `couponAmount` | `Integer` | - |
| `thresholdAmount` | `Integer` | - |
| `startTime` | `LocalDateTime` | - |
| `endTime` | `LocalDateTime` | - |
| `stockTotal` | `Integer` | - |
| `stockRemain` | `Integer` | - |
| `status` | `String` | - |
| `sourceType` | `String` | - |
| `activityId` | `Long` | - |
| `themeId` | `Long` | - |
| `lastSyncTime` | `LocalDateTime` | - |
| `rawData` | `String` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Long>`。


#### ❖ listUsableCoupons

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/coupon-pool/usable-list`
- **返回类型**：`CommonResult<List<CpsCouponPoolRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `CpsCouponPoolUsableReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpsCouponPoolRespVO>>`。


## 3. 订单同步、追踪与归因溯源中心

**功能说明**：全渠道订单实时/定时拉取，支持淘宝联盟、京东联盟、多多客等全状态订单归集，提供订单生命周期扭转、多租户与渠道位 PID/RelationId 自动归因、用户手动输入订单号补录申诉，以及退款维权订单逆向处理。

### 接口全览清单

| 控制器类 | 模块定位 | 接口总数 | 核心 API 路径摘要 |
| :--- | :--- | :---: | :--- |
| `CpsOrderController` | 管理后台 - CPS 订单管理 | 23 | `REQUEST /admin-api/cps/order/cps/order`, `GET /admin-api/cps/order/get` ... 等共 23 个 |
| `AppCpsOrderController` | 用户 APP - 我的返利订单 | 4 | `REQUEST /app-api/cps/order/cps/order`, `GET /app-api/cps/order/{id}` ... 等共 4 个 |
| `CpsRefundReportController` | 管理后台 - CPS 退款报表 | 3 | `REQUEST /admin-api`, `GET /admin-api/{id}` ... 等共 3 个 |

### 控制器：`CpsOrderController` (管理后台 - CPS 订单管理)

> **职责说明**：全网订单查询、状态追踪、手动触发同步、订单补录审批与归因修正  
> **基础路径**：`/admin-api/cps/order`

#### ❖ getOrderPage

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/order/cps/order`
- **返回类型**：`CommonResult<PageResult<CpsOrderRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsOrderPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsOrderRespVO>>`。


#### ❖ getOrder

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/order/get`
- **返回类型**：`CommonResult<CpsOrderRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsOrderRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 订单ID |
| `platformCode` | `String` | 平台编码 |
| `platformOrderId` | `String` | 平台订单号 |
| `parentOrderId` | `String` | 父订单号 |
| `memberId` | `Long` | 会员ID |
| `memberNickname` | `String` | 会员昵称 |
| `itemId` | `String` | 商品ID |
| `itemTitle` | `String` | 商品标题 |
| `itemPic` | `String` | 商品主图 |
| `itemPrice` | `BigDecimal` | 商品原价（元） |
| `finalPrice` | `BigDecimal` | 券后价（元） |
| `couponAmount` | `BigDecimal` | 优惠券金额（元） |
| `commissionRate` | `BigDecimal` | 佣金比例（万分比） |
| `commissionAmount` | `BigDecimal` | 预估佣金金额（元） |
| `estimateRebate` | `BigDecimal` | 预估返利金额（元） |
| *...* | *...* | *(共计 31 个属性，详情见代码定义)* |


#### ❖ getAttributionLogPage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/order/attribution-log/page`
- **返回类型**：`CommonResult<PageResult<CpsOrderAttributionLogRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsOrderAttributionLogPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsOrderAttributionLogRespVO>>`。


#### ❖ getClaimPage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/order/claim/page`
- **返回类型**：`CommonResult<PageResult<CpsOrderAttributionLogRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsOrderAttributionLogPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsOrderAttributionLogRespVO>>`。


#### ❖ reviewClaim

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/order/claim/review`
- **返回类型**：`CommonResult<CpsOrderClaimResult>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsOrderClaimReviewReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsOrderClaimReviewReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `claimId` | `Long` | 管理后台 - CPS 订单申领审核 Request VO |
| `approved` | `Boolean` | - |
| `auditNote` | `String` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<CpsOrderClaimResult>`。


#### ❖ getSyncCheckpointPage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/order/sync-checkpoint/page`
- **返回类型**：`CommonResult<PageResult<CpsOrderSyncCheckpointRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsOrderSyncCheckpointPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsOrderSyncCheckpointRespVO>>`。


#### ❖ getSyncFailurePage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/order/sync-failure/page`
- **返回类型**：`CommonResult<PageResult<CpsOrderSyncFailureRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsOrderSyncFailurePageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsOrderSyncFailureRespVO>>`。


#### ❖ deleteOrder

- **请求方式**：`DELETE`
- **完整路径**：`/admin-api/cps/order/delete`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ deleteOrderList

- **请求方式**：`DELETE`
- **完整路径**：`/admin-api/cps/order/delete-list`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("ids"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ manualSync

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/order/sync`
- **返回类型**：`CommonResult<String>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("platformCode"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<String>`。


#### ❖ createSyncBatch

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/order/sync/batches`
- **返回类型**：`CommonResult<CpsOrderSyncBatchDO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsOrderSyncBatchDO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsOrderSyncBatchDO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `platformCode` | `String` | - |
| `status` | `String` | - |
| `retryWindows` | `Integer` | - |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsOrderSyncBatchDO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `platformCode` | `String` | - |
| `status` | `String` | - |
| `retryWindows` | `Integer` | - |


#### ❖ getSyncBatchPage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/order/sync/batches`
- **返回类型**：`CommonResult<PageResult<CpsOrderSyncBatchDO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"1"` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsOrderSyncBatchDO>>`。


#### ❖ getSyncBatchWindows

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/order/sync/batches/{id}/windows`
- **返回类型**：`CommonResult<PageResult<CpsOrderSyncWindowDO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `id` | `Long` | Path | 是 | 参数入参 |
| `"1"` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsOrderSyncWindowDO>>`。


#### ❖ controlSyncBatch

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/order/sync/batches/{id}/{action}`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `id` | `Long` | Path | 是 | 参数入参 |
| `action` | `String` | Path | 是 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ replaySyncWindow

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/order/sync/windows/{id}/replay`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `id` | `Long` | Path | 是 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ deleteSyncBatch

- **请求方式**：`DELETE`
- **完整路径**：`/admin-api/cps/order/sync/batches/{id}`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `id` | `Long` | Path | 是 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ replaySyncFailure

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/order/sync/metrics`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsOrderSyncFailureReplayReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsOrderSyncFailureReplayReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 管理后台 - CPS 订单同步失败人工重放 Request VO |
| `operatorId` | `Long` | 操作人编号；自动化调用无法获得登录上下文时由调用方显式传入 |
| `auditNote` | `String` | 审计说明 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ getPlatformBillDiffPage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/order/platform-bill-diff/page`
- **返回类型**：`CommonResult<PageResult<CpsPlatformBillDiffRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsPlatformBillDiffPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsPlatformBillDiffRespVO>>`。


#### ❖ handlePlatformBillDiff

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/order/platform-bill-diff/handle`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsPlatformBillDiffHandleReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsPlatformBillDiffHandleReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 管理后台 - CPS 平台账单差异处理 Request VO |
| `operatorId` | `Long` | - |
| `conclusion` | `String` | - |
| `auditNote` | `String` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ requestPlatformBillDiffRepull

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/order/platform-bill-diff/repull`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsPlatformBillDiffHandleReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsPlatformBillDiffHandleReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 管理后台 - CPS 平台账单差异处理 Request VO |
| `operatorId` | `Long` | - |
| `conclusion` | `String` | - |
| `auditNote` | `String` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ bindSpecialIdToMember

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/order/bind-special-id-member`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsOrderBindSpecialIdReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsOrderBindSpecialIdReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `orderId` | `Long` | 订单ID |
| `memberId` | `Long` | 会员ID |
| `idempotencyKey` | `String` | 请求幂等键 |
| `auditNote` | `String` | 人工复核说明 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ manuallyAttributeOrder

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/order/manual-attribution`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsOrderManualAttributionReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsOrderManualAttributionReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `orderId` | `Long` | 订单ID |
| `memberId` | `Long` | 会员ID |
| `idempotencyKey` | `String` | 请求幂等键 |
| `auditNote` | `String` | 人工复核说明 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ traceFunds

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/order/funds-trace`
- **返回类型**：`CommonResult<CpsFundsTraceResult>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `CpsFundsTraceReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsFundsTraceResult>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `order` | `CpsOrderDO` | - |
| `statusEvents` | `List<CpsOrderStatusEventDO>` | - |
| `rebateRecords` | `List<CpsRebateRecordDO>` | - |
| `freezeRecords` | `List<CpsFreezeRecordDO>` | - |
| `debtRecords` | `List<CpsRebateDebtDO>` | - |
| `assetLedgers` | `List<CpsRebateAssetLedgerDO>` | - |
| `billDiffs` | `List<CpsPlatformBillDiffDO>` | - |
| `traceWarnings` | `List<String>` | - |
| `traceComplete` | `boolean` | - |


### 控制器：`AppCpsOrderController` (用户 APP - 我的返利订单)

> **职责说明**：个人返利订单列表、预估返利收益追踪、手工绑定认领遗漏订单  
> **基础路径**：`/app-api/cps/order`

#### ❖ getMyOrderPage

- **请求方式**：`REQUEST`
- **完整路径**：`/app-api/cps/order/cps/order`
- **返回类型**：`CommonResult<PageResult<AppCpsOrderRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `AppCpsOrderPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<AppCpsOrderRespVO>>`。


#### ❖ getMyOrder

- **请求方式**：`GET`
- **完整路径**：`/app-api/cps/order/{id}`
- **返回类型**：`CommonResult<AppCpsOrderRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `id` | `Long` | Path | 是 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<AppCpsOrderRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 订单ID |
| `platformCode` | `String` | 平台编码 |
| `platformOrderId` | `String` | 平台订单号 |
| `itemId` | `String` | 商品ID |
| `itemTitle` | `String` | 商品标题 |
| `itemPic` | `String` | 商品主图 |
| `itemPrice` | `BigDecimal` | 商品原价（元） |
| `finalPrice` | `BigDecimal` | 券后价（元） |
| `couponAmount` | `BigDecimal` | 优惠券金额（元） |
| `commissionAmount` | `BigDecimal` | 预估佣金金额（元） |
| `estimateRebate` | `BigDecimal` | 预估返利金额（元） |
| `realRebate` | `BigDecimal` | 实际返利金额（元） |
| `orderStatus` | `String` | 订单状态 |
| `rebateFreezeStatus` | `String` | 返利冻结状态 |
| `syncTime` | `LocalDateTime` | 同步时间 |
| *...* | *...* | *(共计 21 个属性，详情见代码定义)* |


#### ❖ claimOrder

- **请求方式**：`POST`
- **完整路径**：`/app-api/cps/order/claim`
- **返回类型**：`CommonResult<CpsOrderClaimResult>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `AppCpsOrderClaimReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `AppCpsOrderClaimReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | 用户 APP - CPS 订单申领 Request VO |
| `platformOrderId` | `String` | - |
| `orderTime` | `LocalDateTime` | - |
| `payAmount` | `BigDecimal` | - |
| `itemTitle` | `String` | - |
| `idempotencyKey` | `String` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<CpsOrderClaimResult>`。


#### ❖ getMyClaims

- **请求方式**：`GET`
- **完整路径**：`/app-api/cps/order/claim/list`
- **返回类型**：`CommonResult<List<CpsOrderClaimResult>>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpsOrderClaimResult>>`。


### 控制器：`CpsRefundReportController` (管理后台 - CPS 退款报表)

> **职责说明**：维权退款订单汇总、预估佣金扣回与风控预警分析  
> **基础路径**：`/admin-api`

#### ❖ importReport

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api`
- **返回类型**：`CommonResult<CpsRefundReportImportRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestPart("file"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsRefundReportImportRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 退款报表导入结果 |
| `batchNo` | `String` | - |
| `source` | `String` | - |
| `fileName` | `String` | - |
| `fileHash` | `String` | - |
| `status` | `String` | - |
| `totalRows` | `Integer` | - |
| `matchedRows` | `Integer` | - |
| `diffRows` | `Integer` | - |
| `failureReason` | `String` | - |


#### ❖ getReport

- **请求方式**：`GET`
- **完整路径**：`/admin-api/{id}`
- **返回类型**：`CommonResult<CpsRefundReportImportRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `id` | `Long` | Path | 是 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsRefundReportImportRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 退款报表导入结果 |
| `batchNo` | `String` | - |
| `source` | `String` | - |
| `fileName` | `String` | - |
| `fileHash` | `String` | - |
| `status` | `String` | - |
| `totalRows` | `Integer` | - |
| `matchedRows` | `Integer` | - |
| `diffRows` | `Integer` | - |
| `failureReason` | `String` | - |


#### ❖ getDetails

- **请求方式**：`GET`
- **完整路径**：`/admin-api/{id}/details`
- **返回类型**：`CommonResult<java.util.List<CpsRefundReportDetailRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `id` | `Long` | Path | 是 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<java.util.List<CpsRefundReportDetailRespVO>>`。


## 4. 返利结算、佣金配置与资产中心

**功能说明**：CPS 核心金融结算引擎。提供分佣规则配置（平台级、等级级、推客级）、多状态返利记录明细流（预估->结算->扣减->失效）、用户资产账户总账（可用余额、待结算预估、冻结资金）以及与 TokenHub 的代币兑换 Saga 分布式事务对接。

### 接口全览清单

| 控制器类 | 模块定位 | 接口总数 | 核心 API 路径摘要 |
| :--- | :--- | :---: | :--- |
| `CpsRebateAssetController` | 管理后台 - CPS 返利资产管理 | 13 | `REQUEST /admin-api/cps/rebate-asset/cps/rebate-asset`, `POST /admin-api/cps/rebate-asset/policy/initialize` ... 等共 13 个 |
| `CpsRebateConfigController` | 管理后台 - CPS 返利分佣配置 | 6 | `REQUEST /admin-api/cps/rebate-config/cps/rebate-config`, `PUT /admin-api/cps/rebate-config/update` ... 等共 6 个 |
| `CpsRebateRecordController` | 管理后台 - CPS 返利明细流水 | 5 | `REQUEST /admin-api/cps/rebate-record/cps/rebate-record`, `GET /admin-api/cps/rebate-record/get` ... 等共 5 个 |
| `CpsFreezeController` | 管理后台 - CPS 资产冻结解冻 | 6 | `REQUEST /admin-api/cps/freeze/cps/freeze`, `PUT /admin-api/cps/freeze/config/update` ... 等共 6 个 |
| `AppCpsRebateController` | 用户 APP - 我的返利钱包 | 7 | `REQUEST /app-api/cps/rebate/cps/rebate`, `GET /app-api/cps/rebate/record/page` ... 等共 7 个 |
| `OpenApiCpsRebateController` | 开放接口 - 返利代币兑换 Saga | 4 | `REQUEST /openapi/cps/rebate/openapi/cps/rebate`, `POST /openapi/cps/rebate/freeze` ... 等共 4 个 |

### 控制器：`CpsRebateAssetController` (管理后台 - CPS 返利资产管理)

> **职责说明**：用户返利资产账户明细、资产状态监控、人工调账记账  
> **基础路径**：`/admin-api/cps/rebate-asset`

#### ❖ getPolicy

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/rebate-asset/cps/rebate-asset`
- **返回类型**：`CommonResult<CpsRebateAssetPolicyDO>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsRebateAssetPolicyDO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `v2Enabled` | `Boolean` | - |
| `migrationReady` | `Boolean` | - |
| `latestReadyCheckBatchNo` | `String` | - |
| `readyCheckTime` | `LocalDateTime` | - |
| `migrationApprovalRef` | `String` | - |
| `readOnly` | `Boolean` | - |
| `largeDebtThresholdCent` | `Long` | - |
| `reminderIntervalDays` | `Integer` | - |
| `normalReminderDays` | `Integer` | - |
| `largeReminderDays` | `Integer` | - |
| `smsIntervalDays` | `Integer` | - |


#### ❖ initializePolicy

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/rebate-asset/policy/initialize`
- **返回类型**：`CommonResult<CpsRebateAssetPolicyDO>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsRebateAssetPolicyDO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `v2Enabled` | `Boolean` | - |
| `migrationReady` | `Boolean` | - |
| `latestReadyCheckBatchNo` | `String` | - |
| `readyCheckTime` | `LocalDateTime` | - |
| `migrationApprovalRef` | `String` | - |
| `readOnly` | `Boolean` | - |
| `largeDebtThresholdCent` | `Long` | - |
| `reminderIntervalDays` | `Integer` | - |
| `normalReminderDays` | `Integer` | - |
| `largeReminderDays` | `Integer` | - |
| `smsIntervalDays` | `Integer` | - |


#### ❖ bootstrapPolicy

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/rebate-asset/policy/bootstrap`
- **返回类型**：`CommonResult<CpsRebateAssetBootstrapRespVO>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<CpsRebateAssetBootstrapRespVO>`。


#### ❖ confirmMigration

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/rebate-asset/policy/confirm-migration`
- **返回类型**：`CommonResult<CpsRebateAssetPolicyDO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsRebateAssetMigrationConfirmReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsRebateAssetMigrationConfirmReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `approvalRef` | `String` | - |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsRebateAssetPolicyDO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `v2Enabled` | `Boolean` | - |
| `migrationReady` | `Boolean` | - |
| `latestReadyCheckBatchNo` | `String` | - |
| `readyCheckTime` | `LocalDateTime` | - |
| `migrationApprovalRef` | `String` | - |
| `readOnly` | `Boolean` | - |
| `largeDebtThresholdCent` | `Long` | - |
| `reminderIntervalDays` | `Integer` | - |
| `normalReminderDays` | `Integer` | - |
| `largeReminderDays` | `Integer` | - |
| `smsIntervalDays` | `Integer` | - |


#### ❖ savePolicy

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/rebate-asset/policy`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsRebateAssetPolicySaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsRebateAssetPolicySaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `v2Enabled` | `Boolean` | - |
| `readOnly` | `Boolean` | - |
| `largeDebtThresholdCent` | `Long` | - |
| `reminderIntervalDays` | `Integer` | - |
| `normalReminderDays` | `Integer` | - |
| `largeReminderDays` | `Integer` | - |
| `smsIntervalDays` | `Integer` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ backfillOpeningBalances

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/rebate-asset/migration/opening-balances`
- **返回类型**：`CommonResult<Integer>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Integer>`。


#### ❖ runMigrationCheck

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/rebate-asset/migration/check`
- **返回类型**：`CommonResult<CpsRebateAssetMigrationCheckReport>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<CpsRebateAssetMigrationCheckReport>`。


#### ❖ getMigrationCheckArchives

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/rebate-asset/migration/check-archives`
- **返回类型**：`CommonResult<List<CpsRebateAssetMigrationCheckArchiveDO>>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpsRebateAssetMigrationCheckArchiveDO>>`。


#### ❖ getDebtPage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/rebate-asset/debt/page`
- **返回类型**：`CommonResult<PageResult<CpsRebateDebtDO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `CpsRebateDebtPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsRebateDebtDO>>`。


#### ❖ getDebt

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/rebate-asset/debt/get`
- **返回类型**：`CommonResult<CpsRebateDebtDO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `id` | `Long` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsRebateDebtDO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `memberId` | `Long` | - |
| `orderId` | `Long` | - |
| `platformOrderId` | `String` | - |
| `sourceBusinessId` | `String` | - |
| `idempotencyKey` | `String` | - |
| `originalDebtCent` | `Long` | - |
| `repaidDebtCent` | `Long` | - |
| `waivedDebtCent` | `Long` | - |
| `outstandingDebtCent` | `Long` | - |
| `status` | `String` | - |
| `lastReminderTime` | `LocalDateTime` | - |
| `lastSmsTime` | `LocalDateTime` | - |
| `nextReminderTime` | `LocalDateTime` | - |


#### ❖ getMemberDebtSummary

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/rebate-asset/debt/member-summary`
- **返回类型**：`CommonResult<CpsRebateDebtSummaryRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `memberId` | `Long` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsRebateDebtSummaryRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `memberId` | `Long` | - |
| `debtCount` | `Long` | - |
| `originalDebtCent` | `Long` | - |
| `repaidDebtCent` | `Long` | - |
| `waivedDebtCent` | `Long` | - |
| `outstandingDebtCent` | `Long` | - |


#### ❖ adjustDebt

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/rebate-asset/debt/adjust`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsRebateDebtAdjustReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsRebateDebtAdjustReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `memberId` | `Long` | - |
| `action` | `String` | - |
| `amountCent` | `Long` | - |
| `reason` | `String` | - |
| `idempotencyKey` | `String` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ getLedgerPage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/rebate-asset/ledger/page`
- **返回类型**：`CommonResult<PageResult<CpsRebateAssetLedgerDO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `CpsRebateAssetLedgerPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsRebateAssetLedgerDO>>`。


### 控制器：`CpsRebateConfigController` (管理后台 - CPS 返利分佣配置)

> **职责说明**：全局返利基准、会员等级返利比例、各电商渠道分佣基线设置  
> **基础路径**：`/admin-api/cps/rebate-config`

#### ❖ createRebateConfig

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/rebate-config/cps/rebate-config`
- **返回类型**：`CommonResult<Long>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsRebateConfigSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsRebateConfigSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID（修改时必填） |
| `memberId` | `Long` | 会员ID（NULL表示非个人规则） |
| `memberLevelId` | `Long` | 会员等级ID（NULL表示无等级限制） |
| `platformCode` | `String` | 平台编码（NULL表示全平台） |
| `rebateRate` | `BigDecimal` | 返利比例（百分比） |
| `maxRebateAmount` | `BigDecimal` | 单笔最大返利金额（0表示不限） |
| `minRebateAmount` | `BigDecimal` | 单笔最小返利金额（0表示不限） |
| `freezeThresholdAmount` | `BigDecimal` | 冻结阈值（元，实际返利大于该金额才冻结；为空或0表示不冻结） |
| `freezeDays` | `Integer` | 冻结天数（配置冻结阈值时必填） |
| `status` | `Integer` | 状态（0禁用 1启用） |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Long>`。


#### ❖ updateRebateConfig

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/rebate-config/update`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsRebateConfigSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsRebateConfigSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID（修改时必填） |
| `memberId` | `Long` | 会员ID（NULL表示非个人规则） |
| `memberLevelId` | `Long` | 会员等级ID（NULL表示无等级限制） |
| `platformCode` | `String` | 平台编码（NULL表示全平台） |
| `rebateRate` | `BigDecimal` | 返利比例（百分比） |
| `maxRebateAmount` | `BigDecimal` | 单笔最大返利金额（0表示不限） |
| `minRebateAmount` | `BigDecimal` | 单笔最小返利金额（0表示不限） |
| `freezeThresholdAmount` | `BigDecimal` | 冻结阈值（元，实际返利大于该金额才冻结；为空或0表示不冻结） |
| `freezeDays` | `Integer` | 冻结天数（配置冻结阈值时必填） |
| `status` | `Integer` | 状态（0禁用 1启用） |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ deleteRebateConfig

- **请求方式**：`DELETE`
- **完整路径**：`/admin-api/cps/rebate-config/delete`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ getRebateConfig

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/rebate-config/get`
- **返回类型**：`CommonResult<CpsRebateConfigRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsRebateConfigRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID |
| `memberLevelId` | `Long` | 会员等级ID（NULL表示无等级限制） |
| `platformCode` | `String` | 平台编码（NULL表示全平台） |
| `rebateRate` | `BigDecimal` | 返利比例（百分比） |
| `maxRebateAmount` | `BigDecimal` | 单笔最大返利金额（0表示不限） |
| `minRebateAmount` | `BigDecimal` | 单笔最小返利金额（0表示不限） |
| `freezeThresholdAmount` | `BigDecimal` | 冻结阈值（元，实际返利大于该金额才冻结） |
| `freezeDays` | `Integer` | 冻结天数 |
| `status` | `Integer` | 状态（0禁用 1启用） |
| `priority` | `Integer` | 优先级（数字越大优先级越高） |
| `createTime` | `LocalDateTime` | 创建时间 |
| `updateTime` | `LocalDateTime` | 更新时间 |


#### ❖ getRebateConfigPage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/rebate-config/page`
- **返回类型**：`CommonResult<PageResult<CpsRebateConfigRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsRebateConfigPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsRebateConfigRespVO>>`。


#### ❖ getEnabledRebateConfigList

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/rebate-config/list-enabled`
- **返回类型**：`CommonResult<List<CpsRebateConfigRespVO>>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpsRebateConfigRespVO>>`。


### 控制器：`CpsRebateRecordController` (管理后台 - CPS 返利明细流水)

> **职责说明**：全量返利收益明细、订单佣金分配与状态流转历史  
> **基础路径**：`/admin-api/cps/rebate-record`

#### ❖ getRebateRecordPage

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/rebate-record/cps/rebate-record`
- **返回类型**：`CommonResult<PageResult<CpsRebateRecordRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsRebateRecordPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsRebateRecordRespVO>>`。


#### ❖ getRebateRecord

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/rebate-record/get`
- **返回类型**：`CommonResult<CpsRebateRecordRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsRebateRecordRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID |
| `memberId` | `Long` | 会员ID |
| `memberNickname` | `String` | 会员昵称 |
| `orderId` | `Long` | 订单ID |
| `platformCode` | `String` | 平台编码 |
| `platformOrderId` | `String` | 平台订单号 |
| `itemId` | `String` | 商品ID |
| `itemTitle` | `String` | 商品标题 |
| `orderAmount` | `BigDecimal` | 订单金额 |
| `commissionAmount` | `BigDecimal` | 可分配佣金 |
| `rebateRate` | `BigDecimal` | 返利比例（百分比） |
| `rebateAmount` | `BigDecimal` | 返利金额 |
| `rebateType` | `String` | 返利类型（rebate=正常返利, reverse=退款扣回） |
| `rebateStatus` | `String` | 返利状态（received=已到账, refunded=已扣回） |
| `precedingRebateId` | `Long` | 前序返利ID（扣回时关联原始记录） |
| *...* | *...* | *(共计 18 个属性，详情见代码定义)* |


#### ❖ deleteRebateRecord

- **请求方式**：`DELETE`
- **完整路径**：`/admin-api/cps/rebate-record/delete`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ deleteRebateRecordList

- **请求方式**：`DELETE`
- **完整路径**：`/admin-api/cps/rebate-record/delete-list`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("ids"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ reverseRebate

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/rebate-record/reverse`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("orderId"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


### 控制器：`CpsFreezeController` (管理后台 - CPS 资产冻结解冻)

> **职责说明**：风险风控冻结、Token 兑换 Saga 事务暂冻与解冻核销  
> **基础路径**：`/admin-api/cps/freeze`

#### ❖ createFreezeConfig

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/freeze/cps/freeze`
- **返回类型**：`CommonResult<Long>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsFreezeConfigSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsFreezeConfigSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID（修改时必填） |
| `platformCode` | `String` | 平台编码（NULL表示全平台默认配置） |
| `minAmountCent` | `Long` | 返利金额下限（分，包含） |
| `maxAmountCent` | `Long` | 返利金额上限（分，不包含；NULL表示无上限） |
| `unfreezeDays` | `Integer` | 解冻天数（确认收货后N天自动解冻） |
| `status` | `Integer` | 状态（0禁用 1启用） |
| `remark` | `String` | 备注 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Long>`。


#### ❖ updateFreezeConfig

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/freeze/config/update`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsFreezeConfigSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsFreezeConfigSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID（修改时必填） |
| `platformCode` | `String` | 平台编码（NULL表示全平台默认配置） |
| `minAmountCent` | `Long` | 返利金额下限（分，包含） |
| `maxAmountCent` | `Long` | 返利金额上限（分，不包含；NULL表示无上限） |
| `unfreezeDays` | `Integer` | 解冻天数（确认收货后N天自动解冻） |
| `status` | `Integer` | 状态（0禁用 1启用） |
| `remark` | `String` | 备注 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ deleteFreezeConfig

- **请求方式**：`DELETE`
- **完整路径**：`/admin-api/cps/freeze/config/delete`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `id` | `Long` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ getFreezeConfigPage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/freeze/config/page`
- **返回类型**：`CommonResult<PageResult<CpsFreezeConfigRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `CpsFreezeConfigPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsFreezeConfigRespVO>>`。


#### ❖ getFreezeRecordPage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/freeze/record/page`
- **返回类型**：`CommonResult<PageResult<CpsFreezeRecordRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `CpsFreezeRecordPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsFreezeRecordRespVO>>`。


#### ❖ manualUnfreeze

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/freeze/record/manual-unfreeze`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsManualUnfreezeReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsManualUnfreezeReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `recordId` | `Long` | 管理后台 - 受控手动解冻请求 |
| `reason` | `String` | - |
| `idempotencyKey` | `String` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


### 控制器：`AppCpsRebateController` (用户 APP - 我的返利钱包)

> **职责说明**：返利资产总览、可提现金额、月度累计收益明细、返利知识说明  
> **基础路径**：`/app-api/cps/rebate`

#### ❖ getMyAccount

- **请求方式**：`REQUEST`
- **完整路径**：`/app-api/cps/rebate/cps/rebate`
- **返回类型**：`CommonResult<AppCpsRebateAccountRespVO>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<AppCpsRebateAccountRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 账户ID |
| `totalRebate` | `BigDecimal` | 累计返利总额 |
| `availableBalance` | `BigDecimal` | 可用余额 |
| `pendingRebate` | `BigDecimal` | 待平台结算返利 |
| `frozenBalance` | `BigDecimal` | 冻结余额 |
| `debtBalance` | `BigDecimal` | 欠款余额 |
| `withdrawableBalance` | `BigDecimal` | 可提现余额 |
| `exchangeableBalance` | `BigDecimal` | 可兑换余额 |
| `withdrawnAmount` | `BigDecimal` | 已提现金额 |
| `status` | `Integer` | 账户状态（0冻结 1正常） |


#### ❖ getMyRebateRecordPage

- **请求方式**：`GET`
- **完整路径**：`/app-api/cps/rebate/record/page`
- **返回类型**：`CommonResult<PageResult<AppCpsRebateRecordRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"pageNo"` | `=` | Query | 否 | 参数入参 |
| `"1"` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<AppCpsRebateRecordRespVO>>`。


#### ❖ getMyDebtSummary

- **请求方式**：`GET`
- **完整路径**：`/app-api/cps/rebate/debt/summary`
- **返回类型**：`CommonResult<AppCpsRebateDebtSummaryRespVO>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<AppCpsRebateDebtSummaryRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `debtCount` | `Long` | 欠款记录数 |
| `originalDebtCent` | `Long` | 原始欠款金额，单位：分 |
| `repaidDebtCent` | `Long` | 已偿还金额，单位：分 |
| `waivedDebtCent` | `Long` | 已减免金额，单位：分 |
| `outstandingDebtCent` | `Long` | 未偿还金额，单位：分 |


#### ❖ getMyDebtRepaymentPage

- **请求方式**：`GET`
- **完整路径**：`/app-api/cps/rebate/debt/repayment/page`
- **返回类型**：`CommonResult<PageResult<AppCpsRebateDebtRepaymentRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"pageNo"` | `=` | Query | 否 | 参数入参 |
| `"1"` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<AppCpsRebateDebtRepaymentRespVO>>`。


#### ❖ previewTokenExchange

- **请求方式**：`POST`
- **完整路径**：`/app-api/cps/rebate/token-exchange/preview`
- **返回类型**：`CommonResult<CpsAitokenExchangePreviewRespDTO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `AppCpsRebateTokenExchangePreviewReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `AppCpsRebateTokenExchangePreviewReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `amount` | `BigDecimal` | - |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsAitokenExchangePreviewRespDTO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `userId` | `Long` | - |
| `tenantId` | `String` | - |
| `sourceSystem` | `String` | - |
| `sourceAsset` | `String` | - |
| `sourceAmount` | `BigDecimal` | - |
| `targetAsset` | `String` | - |
| `exchangeRate` | `BigDecimal` | - |
| `targetTokens` | `Long` | - |
| `fee` | `BigDecimal` | - |
| `actualTokens` | `Long` | - |
| `bonusRate` | `BigDecimal` | - |
| `bonusTokens` | `Long` | - |


#### ❖ submitTokenExchange

- **请求方式**：`POST`
- **完整路径**：`/app-api/cps/rebate/token-exchange/submit`
- **返回类型**：`CommonResult<CpsRebateTokenExchangeOrderDO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `AppCpsRebateTokenExchangeSubmitReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `AppCpsRebateTokenExchangeSubmitReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `amount` | `BigDecimal` | - |
| `idempotencyKey` | `String` | - |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsRebateTokenExchangeOrderDO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `exchangeOrderNo` | `String` | - |
| `memberId` | `Long` | - |
| `sourceSystem` | `String` | - |
| `sourceAsset` | `String` | - |
| `sourceAmount` | `BigDecimal` | - |
| `targetAsset` | `String` | - |
| `targetTokens` | `Long` | - |
| `exchangeRate` | `BigDecimal` | - |
| `freezeRecordId` | `Long` | - |
| `aitokenExchangeOrderId` | `String` | - |
| `status` | `String` | - |
| `failureReason` | `String` | - |
| `idempotencyKey` | `String` | - |
| `completedAt` | `LocalDateTime` | - |
| *...* | *...* | *(共计 19 个属性，详情见代码定义)* |


#### ❖ getTokenExchangeOrder

- **请求方式**：`GET`
- **完整路径**：`/app-api/cps/rebate/token-exchange/{exchangeOrderNo}`
- **返回类型**：`CommonResult<CpsRebateTokenExchangeOrderDO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `exchangeOrderNo` | `String` | Path | 是 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsRebateTokenExchangeOrderDO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `exchangeOrderNo` | `String` | - |
| `memberId` | `Long` | - |
| `sourceSystem` | `String` | - |
| `sourceAsset` | `String` | - |
| `sourceAmount` | `BigDecimal` | - |
| `targetAsset` | `String` | - |
| `targetTokens` | `Long` | - |
| `exchangeRate` | `BigDecimal` | - |
| `freezeRecordId` | `Long` | - |
| `aitokenExchangeOrderId` | `String` | - |
| `status` | `String` | - |
| `failureReason` | `String` | - |
| `idempotencyKey` | `String` | - |
| `completedAt` | `LocalDateTime` | - |
| *...* | *...* | *(共计 19 个属性，详情见代码定义)* |


### 控制器：`OpenApiCpsRebateController` (开放接口 - 返利代币兑换 Saga)

> **职责说明**：供 TokenHub 系统调用的资产查验、预冻结、确认扣款与异常补偿 Saga 接口  
> **基础路径**：`/openapi/cps/rebate`

#### ❖ getBalance

- **请求方式**：`REQUEST`
- **完整路径**：`/openapi/cps/rebate/openapi/cps/rebate`
- **返回类型**：`CommonResult<OpenApiCpsRebateBalanceRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("userId"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<OpenApiCpsRebateBalanceRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `userId` | `Long` | - |
| `tenantId` | `Long` | - |
| `pending` | `BigDecimal` | - |
| `settled` | `BigDecimal` | - |
| `available` | `BigDecimal` | - |
| `frozen` | `BigDecimal` | - |
| `exchanged` | `BigDecimal` | - |
| `withdrawn` | `BigDecimal` | - |


#### ❖ freeze

- **请求方式**：`POST`
- **完整路径**：`/openapi/cps/rebate/freeze`
- **返回类型**：`CommonResult<OpenApiCpsRebateFreezeRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `OpenApiCpsRebateFreezeReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |
| `request` | `HttpServletRequest` | Query | 否 | 参数入参 |

**请求体 `OpenApiCpsRebateFreezeReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `userId` | `Long` | - |
| `amount` | `BigDecimal` | - |
| `businessType` | `String` | - |
| `businessId` | `String` | - |
| `idempotencyKey` | `String` | - |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<OpenApiCpsRebateFreezeRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `freezeId` | `String` | - |
| `userId` | `Long` | - |
| `amount` | `BigDecimal` | - |
| `businessType` | `String` | - |
| `businessId` | `String` | - |
| `status` | `String` | - |
| `idempotencyKey` | `String` | - |


#### ❖ unfreeze

- **请求方式**：`POST`
- **完整路径**：`/openapi/cps/rebate/unfreeze`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `OpenApiCpsRebateUnfreezeReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |
| `request` | `HttpServletRequest` | Query | 否 | 参数入参 |

**请求体 `OpenApiCpsRebateUnfreezeReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `freezeId` | `String` | - |
| `reason` | `String` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ confirmDeduct

- **请求方式**：`POST`
- **完整路径**：`/openapi/cps/rebate/confirm-deduct`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `OpenApiCpsRebateConfirmDeductReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |
| `request` | `HttpServletRequest` | Query | 否 | 参数入参 |

**请求体 `OpenApiCpsRebateConfirmDeductReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `freezeId` | `String` | - |
| `exchangeOrderId` | `String` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


## 5. 提现审核与收款账户管理中心

**功能说明**：打通用户返利变现最后一公里。支持多类型收款渠道（微信零钱、支付宝、银行卡）绑定，提供提现申请门槛与频次校验、后台批量审核打款流，以及异常驳回自动回滚返利余额机制。

### 接口全览清单

| 控制器类 | 模块定位 | 接口总数 | 核心 API 路径摘要 |
| :--- | :--- | :---: | :--- |
| `CpsWithdrawController` | 管理后台 - CPS 提现管理 | 4 | `REQUEST /admin-api/cps/withdraw/cps/withdraw`, `GET /admin-api/cps/withdraw/get` ... 等共 4 个 |
| `AppCpsWithdrawController` | 用户 APP - 提现中心 | 3 | `REQUEST /app-api/cps/withdraw/cps/withdraw`, `GET /app-api/cps/withdraw/page` ... 等共 3 个 |
| `AppCpsWithdrawAccountController` | 用户 APP - 提现收款账户 | 4 | `REQUEST /app-api/cps/withdraw-account/cps/withdraw-account`, `POST /app-api/cps/withdraw-account/save` ... 等共 4 个 |

### 控制器：`CpsWithdrawController` (管理后台 - CPS 提现管理)

> **职责说明**：用户提现申请审核、通过自动打款、异常打款驳回并原路还款  
> **基础路径**：`/admin-api/cps/withdraw`

#### ❖ getWithdrawPage

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/withdraw/cps/withdraw`
- **返回类型**：`CommonResult<PageResult<CpsWithdrawRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `CpsWithdrawPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsWithdrawRespVO>>`。


#### ❖ getWithdraw

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/withdraw/get`
- **返回类型**：`CommonResult<CpsWithdrawRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsWithdrawRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID |
| `memberId` | `Long` | 会员ID |
| `withdrawNo` | `String` | 提现单号 |
| `withdrawType` | `String` | 提现类型（alipay:支付宝 wechat:微信 bank:银行卡） |
| `withdrawAccount` | `String` | 提现账户 |
| `withdrawAccountName` | `String` | 账户名称 |
| `amount` | `BigDecimal` | 提现金额 |
| `feeAmount` | `BigDecimal` | 手续费 |
| `actualAmount` | `BigDecimal` | 实际到账金额 |
| `status` | `String` | 状态 |
| `auditUserId` | `Long` | 审核人ID |
| `auditTime` | `LocalDateTime` | 审核时间 |
| `reviewNote` | `String` | 审核备注 |
| `transactionNo` | `String` | 转账单号 |
| `transferStatus` | `String` | 打款状态 |
| *...* | *...* | *(共计 18 个属性，详情见代码定义)* |


#### ❖ approveWithdraw

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/withdraw/approve`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ rejectWithdraw

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/withdraw/reject`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


### 控制器：`AppCpsWithdrawController` (用户 APP - 提现中心)

> **职责说明**：发起提现申请、提现额度校验、提现状态轨迹查询  
> **基础路径**：`/app-api/cps/withdraw`

#### ❖ createWithdraw

- **请求方式**：`REQUEST`
- **完整路径**：`/app-api/cps/withdraw/cps/withdraw`
- **返回类型**：`CommonResult<Long>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `AppCpsWithdrawCreateReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `AppCpsWithdrawCreateReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `accountId` | `Long` | 绑定的提现账户ID（优先传绑定账户） |
| `amountCent` | `Long` | - |
| `withdrawType` | `String` | - |
| `withdrawAccount` | `String` | - |
| `withdrawAccountName` | `String` | - |
| `smsCode` | `String` | 短信验证码（大额提现或敏感出金时必填） |
| `idempotencyKey` | `String` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Long>`。


#### ❖ getMyWithdrawPage

- **请求方式**：`GET`
- **完整路径**：`/app-api/cps/withdraw/page`
- **返回类型**：`CommonResult<PageResult<AppCpsWithdrawRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"1"` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<AppCpsWithdrawRespVO>>`。


#### ❖ getMyWithdraw

- **请求方式**：`GET`
- **完整路径**：`/app-api/cps/withdraw/{id}`
- **返回类型**：`CommonResult<AppCpsWithdrawRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `id` | `Long` | Path | 是 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<AppCpsWithdrawRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `withdrawNo` | `String` | - |
| `withdrawType` | `String` | - |
| `amountCent` | `Long` | - |
| `status` | `String` | - |
| `transferStatus` | `String` | - |
| `reviewNote` | `String` | - |
| `transferTime` | `LocalDateTime` | - |
| `createTime` | `LocalDateTime` | - |


### 控制器：`AppCpsWithdrawAccountController` (用户 APP - 提现收款账户)

> **职责说明**：用户微信/支付宝/银行卡提现账户绑定、默认账户维护  
> **基础路径**：`/app-api/cps/withdraw-account`

#### ❖ getMyAccountList

- **请求方式**：`REQUEST`
- **完整路径**：`/app-api/cps/withdraw-account/cps/withdraw-account`
- **返回类型**：`CommonResult<List<AppCpsWithdrawAccountRespVO>>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<AppCpsWithdrawAccountRespVO>>`。


#### ❖ saveAccount

- **请求方式**：`POST`
- **完整路径**：`/app-api/cps/withdraw-account/save`
- **返回类型**：`CommonResult<Long>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `AppCpsWithdrawAccountSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `AppCpsWithdrawAccountSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 账户编号（修改时传入） |
| `type` | `String` | 账户类型（alipay:支付宝 wechat:微信 bank:银行卡） |
| `account` | `String` | 提现账号 |
| `accountName` | `String` | 真实姓名 |
| `bankName` | `String` | 开户行（银行卡时有效） |
| `isDefault` | `Boolean` | 是否设为默认账户 |
| `smsCode` | `String` | 短信验证码（用于高安全绑定） |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Long>`。


#### ❖ setDefaultAccount

- **请求方式**：`PUT`
- **完整路径**：`/app-api/cps/withdraw-account/set-default`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ deleteAccount

- **请求方式**：`DELETE`
- **完整路径**：`/app-api/cps/withdraw-account/delete`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


## 6. 推客裂变与多级分销分润中心

**功能说明**：社交电商分销引擎。构建会员推客体系，支持专属邀请海报与带参二维码生成、团队上下级网络关系树维护、多级分账比例规则（自购返利 + 一级推客佣金 + 二级推客提成），赋能私域流量变现。

### 接口全览清单

| 控制器类 | 模块定位 | 接口总数 | 核心 API 路径摘要 |
| :--- | :--- | :---: | :--- |
| `CpsAdminPromoterController` | 管理后台 - 推广员与分销网络 | 3 | `REQUEST /admin-api/cps/promoter/cps/promoter`, `PUT /admin-api/cps/promoter/rebind` ... 等共 3 个 |
| `AppCpsPromoterController` | 用户 APP - 推客推广中心 | 4 | `REQUEST /app-api/cps/promoter/cps/promoter`, `POST /app-api/cps/promoter/bind` ... 等共 4 个 |
| `CpsSplitRuleController` | 管理后台 - 多级分账规则配置 | 5 | `REQUEST /admin-api/cps/split-rule/cps/split-rule`, `PUT /admin-api/cps/split-rule/update` ... 等共 5 个 |

### 控制器：`CpsAdminPromoterController` (管理后台 - 推广员与分销网络)

> **职责说明**：推客层级关系树、推客业绩排行榜、推客升降级调整  
> **基础路径**：`/admin-api/cps/promoter`

#### ❖ getPromoterPage

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/promoter/cps/promoter`
- **返回类型**：`CommonResult<PageResult<CpsAdminPromoterRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsAdminPromoterPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsAdminPromoterRespVO>>`。


#### ❖ rebindInviter

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/promoter/rebind`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsAdminPromoterRebindReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsAdminPromoterRebindReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `memberId` | `Long` | 会员ID |
| `newParentMemberId` | `Long` | 新的一级推荐人会员ID(传null表示解绑为无上级) |
| `reason` | `String` | 换绑操作原因备注 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ updatePromoterStatus

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/promoter/update-status`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsAdminPromoterUpdateReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsAdminPromoterUpdateReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `memberId` | `Long` | 会员ID |
| `promoterLevel` | `Integer` | 推广员层级: 0普通会员 1初级团长 2中级合伙人 3高级合伙人 |
| `promoterStatus` | `Integer` | 分销状态: 0停用 1正常 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


### 控制器：`AppCpsPromoterController` (用户 APP - 推客推广中心)

> **职责说明**：个人推客主页、专属海报/邀请码获取、直属与间接团队成员列表、团队提成流水  
> **基础路径**：`/app-api/cps/promoter`

#### ❖ getPromoterSummary

- **请求方式**：`REQUEST`
- **完整路径**：`/app-api/cps/promoter/cps/promoter`
- **返回类型**：`CommonResult<AppCpsPromoterSummaryRespVO>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<AppCpsPromoterSummaryRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `inviteCode` | `String` | 专属邀请码 |
| `promoterLevel` | `Integer` | 推广员等级: 0普通会员 1初级团长 2中级合伙人 3高级合伙人 |
| `parentMemberId` | `Long` | 上级推荐人ID |
| `parentNickname` | `String` | 上级昵称 |
| `parentAvatar` | `String` | 上级头像 |
| `totalCommissionCent` | `Long` | 累计推广提成收益(分) |
| `totalCommissionYuan` | `BigDecimal` | 累计推广提成收益(元) |
| `totalOrdersCount` | `Integer` | 团队累计出单数 |
| `directTeamCount` | `Long` | 直推下级人数 |
| `indirectTeamCount` | `Long` | 间推下级人数 |
| `totalTeamCount` | `Long` | 团队总人数 |


#### ❖ bindInviter

- **请求方式**：`POST`
- **完整路径**：`/app-api/cps/promoter/bind`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `AppCpsPromoterBindReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `AppCpsPromoterBindReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `inviteCode` | `String` | 邀请码 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ getTeamPage

- **请求方式**：`GET`
- **完整路径**：`/app-api/cps/promoter/team/page`
- **返回类型**：`CommonResult<PageResult<AppCpsPromoterTeamMemberRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `AppCpsPromoterTeamPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<AppCpsPromoterTeamMemberRespVO>>`。


#### ❖ getTeamOrdersPage

- **请求方式**：`GET`
- **完整路径**：`/app-api/cps/promoter/team-orders/page`
- **返回类型**：`CommonResult<PageResult<AppCpsPromoterOrderRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `AppCpsPromoterOrderPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<AppCpsPromoterOrderRespVO>>`。


### 控制器：`CpsSplitRuleController` (管理后台 - 多级分账规则配置)

> **职责说明**：配置平台留存比例、自购返利比例、直接推客奖励与间接推客奖励  
> **基础路径**：`/admin-api/cps/split-rule`

#### ❖ createSplitRule

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/split-rule/cps/split-rule`
- **返回类型**：`CommonResult<Long>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsSplitRuleSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsSplitRuleSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 规则编号 |
| `ruleName` | `String` | 规则名称 |
| `platformCode` | `String` | 适用电商平台(NULL表示全平台) |
| `memberLevelId` | `Long` | 适用会员等级(NULL表示全等级) |
| `platformShareRate` | `BigDecimal` | 平台技术服务费留存比例(0.00-1.00) |
| `selfRebateRate` | `BigDecimal` | 自购返利比例(0.00-1.00) |
| `parentRebateRate` | `BigDecimal` | 一级直接推荐人提成比例(0.00-1.00) |
| `grandparentRebateRate` | `BigDecimal` | 二级间接推荐人提成比例(0.00-1.00) |
| `partnerSpreadRate` | `BigDecimal` | 合伙人/团队级差预留比例 |
| `attributionPriority` | `Integer` | 归属冲突优先级: 1关系链优先 2转链推广者优先 |
| `autoLockInviterOnFirstOrder` | `Integer` | 无上级新客首单是否自动锁粉: 0否 1是 |
| `freezeDays` | `Integer` | 提成分账冻结天数(天) |
| `status` | `Integer` | 状态: 0停用 1启用 |
| `priority` | `Integer` | 优先级(越大越优先) |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Long>`。


#### ❖ updateSplitRule

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/split-rule/update`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsSplitRuleSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsSplitRuleSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 规则编号 |
| `ruleName` | `String` | 规则名称 |
| `platformCode` | `String` | 适用电商平台(NULL表示全平台) |
| `memberLevelId` | `Long` | 适用会员等级(NULL表示全等级) |
| `platformShareRate` | `BigDecimal` | 平台技术服务费留存比例(0.00-1.00) |
| `selfRebateRate` | `BigDecimal` | 自购返利比例(0.00-1.00) |
| `parentRebateRate` | `BigDecimal` | 一级直接推荐人提成比例(0.00-1.00) |
| `grandparentRebateRate` | `BigDecimal` | 二级间接推荐人提成比例(0.00-1.00) |
| `partnerSpreadRate` | `BigDecimal` | 合伙人/团队级差预留比例 |
| `attributionPriority` | `Integer` | 归属冲突优先级: 1关系链优先 2转链推广者优先 |
| `autoLockInviterOnFirstOrder` | `Integer` | 无上级新客首单是否自动锁粉: 0否 1是 |
| `freezeDays` | `Integer` | 提成分账冻结天数(天) |
| `status` | `Integer` | 状态: 0停用 1启用 |
| `priority` | `Integer` | 优先级(越大越优先) |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ deleteSplitRule

- **请求方式**：`DELETE`
- **完整路径**：`/admin-api/cps/split-rule/delete`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ getSplitRule

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/split-rule/get`
- **返回类型**：`CommonResult<CpsSplitRuleRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsSplitRuleRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 规则编号 |
| `ruleName` | `String` | 规则名称 |
| `platformCode` | `String` | 适用电商平台 |
| `memberLevelId` | `Long` | 适用会员等级 |
| `platformShareRate` | `BigDecimal` | 平台留存技术服务费比例 |
| `selfRebateRate` | `BigDecimal` | 自购返利比例 |
| `parentRebateRate` | `BigDecimal` | 一级推荐人提成比例 |
| `grandparentRebateRate` | `BigDecimal` | 二级推荐人提成比例 |
| `partnerSpreadRate` | `BigDecimal` | 合伙人团队级差比例 |
| `attributionPriority` | `Integer` | 归属冲突优先级: 1关系链优先 2转链推广者优先 |
| `autoLockInviterOnFirstOrder` | `Integer` | 无上级新客首单是否自动锁粉: 0否 1是 |
| `freezeDays` | `Integer` | 提成分账冻结天数(天) |
| `status` | `Integer` | 状态: 0停用 1启用 |
| `priority` | `Integer` | 优先级 |
| `createTime` | `LocalDateTime` | 创建时间 |


#### ❖ getSplitRulePage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/split-rule/page`
- **返回类型**：`CommonResult<PageResult<CpsSplitRuleRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsSplitRulePageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsSplitRuleRespVO>>`。


## 7. 电商联盟对接、推广位与服务商配置

**功能说明**：多电商平台全连接中枢。支持淘宝客（淘宝/天猫）、京东联盟、拼多多多多客、唯品会联盟、美团联盟、饿了么、抖音电商等平台入驻向导与联调连通性测试；提供推广位 PID/SubPID 池化动态分配与大淘客、好单库等第三方 API 供应商接入。

### 接口全览清单

| 控制器类 | 模块定位 | 接口总数 | 核心 API 路径摘要 |
| :--- | :--- | :---: | :--- |
| `CpsPlatformController` | 管理后台 - CPS 联盟平台配置 | 7 | `REQUEST /admin-api/cps/platform/cps/platform`, `PUT /admin-api/cps/platform/update` ... 等共 7 个 |
| `CpsPlatformOnboardingController` | 管理后台 - 平台入驻与连通性测试 | 13 | `REQUEST /admin-api/cps/platform-onboarding/cps/platform-onboarding`, `GET /admin-api/cps/platform-onboarding/get` ... 等共 13 个 |
| `CpsAdzoneController` | 管理后台 - CPS 推广位/PID 管理 | 11 | `REQUEST /admin-api/cps/adzone/cps/adzone`, `POST /admin-api/cps/adzone/batch-create` ... 等共 11 个 |
| `CpsApiVendorController` | 管理后台 - 第三方 API 供应商配置 | 7 | `REQUEST /admin-api/cps/api-vendor/cps/api-vendor`, `PUT /admin-api/cps/api-vendor/update` ... 等共 7 个 |
| `DidiUnionController` | 管理后台 - 滴滴出行联盟 | 3 | `REQUEST /admin-api/cps/didi-union/cps/didi-union`, `GET /admin-api/cps/didi-union/connection-test` ... 等共 3 个 |

### 控制器：`CpsPlatformController` (管理后台 - CPS 联盟平台配置)

> **职责说明**：主流电商平台基础接入参数、AppKey/Secret/回调配置  
> **基础路径**：`/admin-api/cps/platform`

#### ❖ createPlatform

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/platform/cps/platform`
- **返回类型**：`CommonResult<Long>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsPlatformSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsPlatformSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID |
| `platformCode` | `String` | 平台编码 |
| `platformName` | `String` | 平台名称 |
| `platformLogo` | `String` | 平台Logo图片URL |
| `defaultAdzoneId` | `String` | 默认推广位ID |
| `platformServiceRate` | `BigDecimal` | 平台服务费率（百分比） |
| `sort` | `Integer` | 排序权重 |
| `status` | `Integer` | 状态（0禁用 1启用） |
| `extraConfig` | `String` | 扩展配置（JSON格式） |
| `remark` | `String` | 备注 |
| `activeVendorCode` | `String` | 当前激活的供应商编码 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Long>`。


#### ❖ updatePlatform

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/platform/update`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsPlatformSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsPlatformSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID |
| `platformCode` | `String` | 平台编码 |
| `platformName` | `String` | 平台名称 |
| `platformLogo` | `String` | 平台Logo图片URL |
| `defaultAdzoneId` | `String` | 默认推广位ID |
| `platformServiceRate` | `BigDecimal` | 平台服务费率（百分比） |
| `sort` | `Integer` | 排序权重 |
| `status` | `Integer` | 状态（0禁用 1启用） |
| `extraConfig` | `String` | 扩展配置（JSON格式） |
| `remark` | `String` | 备注 |
| `activeVendorCode` | `String` | 当前激活的供应商编码 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ deletePlatform

- **请求方式**：`DELETE`
- **完整路径**：`/admin-api/cps/platform/delete`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ getPlatform

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/platform/get`
- **返回类型**：`CommonResult<CpsPlatformRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsPlatformRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID |
| `platformCode` | `String` | 平台编码 |
| `platformName` | `String` | 平台名称 |
| `platformLogo` | `String` | 平台Logo图片URL |
| `defaultAdzoneId` | `String` | 默认推广位ID |
| `platformServiceRate` | `BigDecimal` | 平台服务费率（百分比） |
| `sort` | `Integer` | 排序权重 |
| `status` | `Integer` | 状态（0禁用 1启用） |
| `extraConfig` | `String` | 扩展配置（JSON格式） |
| `remark` | `String` | 备注 |
| `activeVendorCode` | `String` | 当前激活的供应商编码 |
| `supportedVendors` | `String` | 支持的供应商列表（逗号分隔） |
| `createTime` | `LocalDateTime` | 创建时间 |


#### ❖ getPlatformPage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/platform/page`
- **返回类型**：`CommonResult<PageResult<CpsPlatformRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsPlatformPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsPlatformRespVO>>`。


#### ❖ getEnabledPlatformList

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/platform/list-enabled`
- **返回类型**：`CommonResult<List<CpsPlatformRespVO>>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpsPlatformRespVO>>`。


#### ❖ testConnection

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/platform/test-connection`
- **返回类型**：`CommonResult<CpsPlatformConnectionTestRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("platformCode"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsPlatformConnectionTestRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | 平台编码 |
| `supported` | `Boolean` | 是否存在平台适配器 |
| `success` | `Boolean` | 连接测试是否成功 |
| `failureReason` | `String` | 失败原因 |


### 控制器：`CpsPlatformOnboardingController` (管理后台 - 平台入驻与连通性测试)

> **职责说明**：一键向导化平台接入、模拟连通性拨测与自动化审核配置  
> **基础路径**：`/admin-api/cps/platform-onboarding`

#### ❖ getPage

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/platform-onboarding/cps/platform-onboarding`
- **返回类型**：`CommonResult<PageResult<CpsPlatformOnboardingPageRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `request` | `CpsPlatformOnboardingPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsPlatformOnboardingPageRespVO>>`。


#### ❖ get

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/platform-onboarding/get`
- **返回类型**：`CommonResult<CpsPlatformOnboardingDetailRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("platformCode"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsPlatformOnboardingDetailRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 草稿主键；未首次保存时为空 |
| `platformCode` | `String` | 平台编码 |
| `mode` | `String` | 接入模式：CREATE/RECONFIGURE |
| `draftVersion` | `Long` | 草稿版本；未首次保存时为空 |
| `configFingerprint` | `String` | 当前配置指纹 |
| `validatedFingerprint` | `String` | 最近通过检测的配置指纹 |
| `status` | `String` | 草稿状态 |
| `checkSummary` | `String` | 检测摘要 |
| `validatedAt` | `LocalDateTime` | 最近检测时间 |
| `publishedAt` | `LocalDateTime` | 最近发布时间 |
| `payload` | `CpsPlatformOnboardingPayloadRespVO` | 平台接入配置；敏感凭证只返回 configured 标记 |
| `runtimePayload` | `CpsPlatformOnboardingPayloadRespVO` | 已发布的运行配置 |
| `draftPayload` | `CpsPlatformOnboardingPayloadRespVO` | 当前草稿配置 |


#### ❖ saveDraft

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/platform-onboarding/draft`
- **返回类型**：`CommonResult<CpsPlatformOnboardingDetailRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsPlatformOnboardingDraftSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsPlatformOnboardingDraftSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | 平台编码 |
| `draftVersion` | `Long` | 当前草稿版本；首次保存不传 |
| `payload` | `CpsPlatformOnboardingPayload` | 待保存的平台接入配置 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsPlatformOnboardingDetailRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 草稿主键；未首次保存时为空 |
| `platformCode` | `String` | 平台编码 |
| `mode` | `String` | 接入模式：CREATE/RECONFIGURE |
| `draftVersion` | `Long` | 草稿版本；未首次保存时为空 |
| `configFingerprint` | `String` | 当前配置指纹 |
| `validatedFingerprint` | `String` | 最近通过检测的配置指纹 |
| `status` | `String` | 草稿状态 |
| `checkSummary` | `String` | 检测摘要 |
| `validatedAt` | `LocalDateTime` | 最近检测时间 |
| `publishedAt` | `LocalDateTime` | 最近发布时间 |
| `payload` | `CpsPlatformOnboardingPayloadRespVO` | 平台接入配置；敏感凭证只返回 configured 标记 |
| `runtimePayload` | `CpsPlatformOnboardingPayloadRespVO` | 已发布的运行配置 |
| `draftPayload` | `CpsPlatformOnboardingPayloadRespVO` | 当前草稿配置 |


#### ❖ deleteDraft

- **请求方式**：`DELETE`
- **完整路径**：`/admin-api/cps/platform-onboarding/draft`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"platformCode"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ validate

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/platform-onboarding/validate`
- **返回类型**：`CommonResult<CpsPlatformOnboardingCheckRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsPlatformOnboardingValidateReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsPlatformOnboardingValidateReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `payload` | `CpsPlatformOnboardingPayload` | - |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsPlatformOnboardingCheckRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `success` | `boolean` | - |
| `code` | `String` | - |
| `fieldPath` | `String` | - |
| `message` | `String` | - |
| `section` | `String` | - |


#### ❖ test

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/platform-onboarding/test`
- **返回类型**：`CommonResult<CpsPlatformOnboardingCheckRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsPlatformOnboardingTestReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsPlatformOnboardingTestReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | - |
| `draftVersion` | `Long` | - |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsPlatformOnboardingCheckRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `success` | `boolean` | - |
| `code` | `String` | - |
| `fieldPath` | `String` | - |
| `message` | `String` | - |
| `section` | `String` | - |


#### ❖ testVendor

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/platform-onboarding/test-vendor`
- **返回类型**：`CommonResult<CpsPlatformOnboardingCheckRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsPlatformOnboardingVendorTestReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsPlatformOnboardingVendorTestReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | - |
| `draftVersion` | `Long` | - |
| `vendorCode` | `String` | - |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsPlatformOnboardingCheckRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `success` | `boolean` | - |
| `code` | `String` | - |
| `fieldPath` | `String` | - |
| `message` | `String` | - |
| `section` | `String` | - |


#### ❖ publish

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/platform-onboarding/publish`
- **返回类型**：`CommonResult<CpsPlatformOnboardingDetailRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsPlatformOnboardingPublishReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsPlatformOnboardingPublishReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | 平台编码 |
| `draftVersion` | `Long` | 草稿版本 |
| `configFingerprint` | `String` | 检测通过的配置指纹 |
| `enableAfterPublish` | `Boolean` | 发布后是否启用平台 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsPlatformOnboardingDetailRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 草稿主键；未首次保存时为空 |
| `platformCode` | `String` | 平台编码 |
| `mode` | `String` | 接入模式：CREATE/RECONFIGURE |
| `draftVersion` | `Long` | 草稿版本；未首次保存时为空 |
| `configFingerprint` | `String` | 当前配置指纹 |
| `validatedFingerprint` | `String` | 最近通过检测的配置指纹 |
| `status` | `String` | 草稿状态 |
| `checkSummary` | `String` | 检测摘要 |
| `validatedAt` | `LocalDateTime` | 最近检测时间 |
| `publishedAt` | `LocalDateTime` | 最近发布时间 |
| `payload` | `CpsPlatformOnboardingPayloadRespVO` | 平台接入配置；敏感凭证只返回 configured 标记 |
| `runtimePayload` | `CpsPlatformOnboardingPayloadRespVO` | 已发布的运行配置 |
| `draftPayload` | `CpsPlatformOnboardingPayloadRespVO` | 当前草稿配置 |


#### ❖ enable

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/platform-onboarding/enable`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsPlatformOnboardingLifecycleReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsPlatformOnboardingLifecycleReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ disable

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/platform-onboarding/disable`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsPlatformOnboardingLifecycleReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsPlatformOnboardingLifecycleReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `platformCode` | `String` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ delete

- **请求方式**：`DELETE`
- **完整路径**：`/admin-api/cps/platform-onboarding/delete`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("platformCode"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ platformCapabilities

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/platform-onboarding/platform-capabilities`
- **返回类型**：`CommonResult<List<CpsPlatformCapabilityRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"platformCode"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpsPlatformCapabilityRespVO>>`。


#### ❖ vendorDescriptors

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/platform-onboarding/vendor-descriptors`
- **返回类型**：`CommonResult<List<CpsVendorDescriptorRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"platformCode"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpsVendorDescriptorRespVO>>`。


### 控制器：`CpsAdzoneController` (管理后台 - CPS 推广位/PID 管理)

> **职责说明**：推广位池化管理、PID/SubPID 批量导入、渠道位占用与轮询策略  
> **基础路径**：`/admin-api/cps/adzone`

#### ❖ createAdzone

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/adzone/cps/adzone`
- **返回类型**：`CommonResult<Long>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsAdzoneSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsAdzoneSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID |
| `platformCode` | `String` | 平台编码 |
| `adzoneId` | `String` | 推广位ID |
| `adzoneName` | `String` | 推广位名称 |
| `adzoneType` | `String` | 推广位类型：general(通用)/channel(渠道专属)/member(用户专属) |
| `relationType` | `String` | 关联类型（自动同步自 adzoneType） |
| `relationId` | `Long` | 关联ID（channel/member 类型时必填） |
| `externalRelationId` | `String` | 淘宝联盟渠道关系ID（渠道专属 PID 使用） |
| `externalSpecialId` | `String` | 淘宝联盟会员运营ID（用户专属 PID 使用） |
| `isDefault` | `Integer` | 是否默认 |
| `status` | `Integer` | 状态 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Long>`。


#### ❖ batchCreateAdzones

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/adzone/batch-create`
- **返回类型**：`CommonResult<CpsAdzoneBatchCreateRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsAdzoneBatchCreateReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsAdzoneBatchCreateReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `items` | `List<CpsAdzoneSaveReqVO>` | 推广位创建项，最多 50 条 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsAdzoneBatchCreateRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `totalCount` | `Integer` | 总条数 |
| `successCount` | `Integer` | 成功条数 |
| `failureCount` | `Integer` | 失败条数 |
| `results` | `List<ItemResult>` | 逐条结果 |
| `index` | `Integer` | 输入序号，从 0 开始 |
| `adzoneId` | `String` | 推广位 ID |
| `id` | `Long` | 创建后的记录 ID |
| `success` | `Boolean` | 是否成功 |
| `failureReason` | `String` | 失败原因 |


#### ❖ updateAdzone

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/adzone/update`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsAdzoneSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsAdzoneSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID |
| `platformCode` | `String` | 平台编码 |
| `adzoneId` | `String` | 推广位ID |
| `adzoneName` | `String` | 推广位名称 |
| `adzoneType` | `String` | 推广位类型：general(通用)/channel(渠道专属)/member(用户专属) |
| `relationType` | `String` | 关联类型（自动同步自 adzoneType） |
| `relationId` | `Long` | 关联ID（channel/member 类型时必填） |
| `externalRelationId` | `String` | 淘宝联盟渠道关系ID（渠道专属 PID 使用） |
| `externalSpecialId` | `String` | 淘宝联盟会员运营ID（用户专属 PID 使用） |
| `isDefault` | `Integer` | 是否默认 |
| `status` | `Integer` | 状态 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ deleteAdzone

- **请求方式**：`DELETE`
- **完整路径**：`/admin-api/cps/adzone/delete`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ getAdzone

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/adzone/get`
- **返回类型**：`CommonResult<CpsAdzoneRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsAdzoneRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID |
| `platformCode` | `String` | 平台编码 |
| `adzoneId` | `String` | 推广位ID |
| `adzoneName` | `String` | 推广位名称 |
| `adzoneType` | `String` | 推广位类型 |
| `relationType` | `String` | 关联类型 |
| `relationId` | `Long` | 关联ID |
| `externalRelationId` | `String` | 淘宝联盟渠道关系ID |
| `externalSpecialId` | `String` | 淘宝联盟会员运营ID |
| `isDefault` | `Integer` | 是否默认 |
| `status` | `Integer` | 状态 |
| `createTime` | `LocalDateTime` | 创建时间 |


#### ❖ getAdzonePage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/adzone/page`
- **返回类型**：`CommonResult<PageResult<CpsAdzoneRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsAdzonePageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsAdzoneRespVO>>`。


#### ❖ getAdzoneListByPlatformCode

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/adzone/list-by-platform`
- **返回类型**：`CommonResult<List<CpsAdzoneRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("platformCode"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpsAdzoneRespVO>>`。


#### ❖ createJdRemotePositions

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/adzone/jd/remote-create`
- **返回类型**：`CommonResult<List<JdOfficialManagementClient.Position>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsJdPositionCreateReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsJdPositionCreateReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `unionId` | `Long` | 联盟 ID；为空时读取京东供应商配置 unionId |
| `key` | `String` | 接口调用 key |
| `unionType` | `Integer` | 联盟类型 |
| `type` | `Integer` | 推广位类型 |
| `siteId` | `Long` | 媒体站点 ID |
| `names` | `List<String>` | 推广位名称列表 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<JdOfficialManagementClient.Position>>`。


#### ❖ syncJdRemotePositions

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/adzone/jd/remote-sync`
- **返回类型**：`CommonResult<JdOfficialManagementClient.PositionPage>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsJdPositionQueryReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsJdPositionQueryReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `unionId` | `Long` | 联盟 ID；为空时读取京东供应商配置 unionId |
| `key` | `String` | 接口调用 key |
| `unionType` | `Integer` | 联盟类型 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<JdOfficialManagementClient.PositionPage>`。


#### ❖ getJdPid

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/adzone/jd/pid`
- **返回类型**：`CommonResult<String>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsJdPidReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsJdPidReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `unionId` | `Long` | 联盟 ID；为空时读取京东供应商配置 unionId |
| `childUnionId` | `Long` | 子联盟 ID |
| `promotionType` | `Integer` | 推广类型 |
| `positionName` | `String` | 推广位名称 |
| `mediaName` | `String` | 媒体名称 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<String>`。


#### ❖ createJdChannelRelation

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/adzone/jd/channel-relation`
- **返回类型**：`CommonResult<Long>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsJdChannelRelationReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsJdChannelRelationReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `inviteCode` | `String` | 邀请码 |
| `note` | `String` | 备注 |
| `channelNote` | `String` | 渠道备注 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Long>`。


### 控制器：`CpsApiVendorController` (管理后台 - 第三方 API 供应商配置)

> **职责说明**：大淘客、好单库、折京客等数据聚合服务商接口秘钥与限流规则  
> **基础路径**：`/admin-api/cps/api-vendor`

#### ❖ createVendor

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/api-vendor/cps/api-vendor`
- **返回类型**：`CommonResult<Long>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsApiVendorSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsApiVendorSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID（更新时必填） |
| `vendorCode` | `String` | 供应商编码 |
| `vendorName` | `String` | 供应商名称 |
| `vendorType` | `String` | 供应商类型 |
| `platformCode` | `String` | 电商平台编码 |
| `appKey` | `String` | API Key |
| `appSecret` | `String` | API Secret（新增时必填；更新时留空表示不修改） |
| `apiBaseUrl` | `String` | API基础URL |
| `authToken` | `String` | 授权令牌 |
| `defaultAdzoneId` | `String` | 默认推广位ID |
| `extraConfig` | `String` | 扩展配置（JSON格式） |
| `priority` | `Integer` | 优先级 |
| `status` | `Integer` | 状态 |
| `remark` | `String` | 备注 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Long>`。


#### ❖ updateVendor

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/api-vendor/update`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsApiVendorSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsApiVendorSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID（更新时必填） |
| `vendorCode` | `String` | 供应商编码 |
| `vendorName` | `String` | 供应商名称 |
| `vendorType` | `String` | 供应商类型 |
| `platformCode` | `String` | 电商平台编码 |
| `appKey` | `String` | API Key |
| `appSecret` | `String` | API Secret（新增时必填；更新时留空表示不修改） |
| `apiBaseUrl` | `String` | API基础URL |
| `authToken` | `String` | 授权令牌 |
| `defaultAdzoneId` | `String` | 默认推广位ID |
| `extraConfig` | `String` | 扩展配置（JSON格式） |
| `priority` | `Integer` | 优先级 |
| `status` | `Integer` | 状态 |
| `remark` | `String` | 备注 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ deleteVendor

- **请求方式**：`DELETE`
- **完整路径**：`/admin-api/cps/api-vendor/delete`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ getVendor

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/api-vendor/get`
- **返回类型**：`CommonResult<CpsApiVendorRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsApiVendorRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID |
| `vendorCode` | `String` | 供应商编码 |
| `vendorName` | `String` | 供应商名称 |
| `vendorType` | `String` | 供应商类型 |
| `platformCode` | `String` | 电商平台编码 |
| `appKey` | `String` | API Key |
| `apiBaseUrl` | `String` | API基础URL |
| `authToken` | `String` | 授权令牌 |
| `defaultAdzoneId` | `String` | 默认推广位ID |
| `extraConfig` | `String` | 扩展配置（JSON格式） |
| `priority` | `Integer` | 优先级 |
| `status` | `Integer` | 状态 |
| `remark` | `String` | 备注 |
| `createTime` | `LocalDateTime` | 创建时间 |


#### ❖ getVendorPage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/api-vendor/page`
- **返回类型**：`CommonResult<PageResult<CpsApiVendorRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `pageReqVO` | `CpsApiVendorPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsApiVendorRespVO>>`。


#### ❖ getEnabledVendorList

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/api-vendor/list-enabled`
- **返回类型**：`CommonResult<List<CpsApiVendorRespVO>>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpsApiVendorRespVO>>`。


#### ❖ getVendorsByPlatform

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/api-vendor/list-by-platform`
- **返回类型**：`CommonResult<List<CpsApiVendorRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("platformCode"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpsApiVendorRespVO>>`。


### 控制器：`DidiUnionController` (管理后台 - 滴滴出行联盟)

> **职责说明**：滴滴打车/特惠加油/代驾活动专属推广渠道与回调配置  
> **基础路径**：`/admin-api/cps/didi-union`

#### ❖ generateMaterial

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/didi-union/cps/didi-union`
- **返回类型**：`CommonResult<DidiUnionMaterialResult>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `DidiUnionMaterialGenerateReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `DidiUnionMaterialGenerateReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `materialType` | `DidiUnionMaterialType` | - |
| `activityId` | `Long` | - |
| `promotionId` | `Long` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<DidiUnionMaterialResult>`。


#### ❖ testConnection

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/didi-union/connection-test`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ queryOrderAttribution

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/didi-union/order-attribution`
- **返回类型**：`CommonResult<DidiUnionOrderAttributionResult>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("orderId"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<DidiUnionOrderAttributionResult>`。


## 8. 风控拦截、转账流水与运营分析中心

**功能说明**：保障 CPS 资金安全与运营效果的监控底座。提供防刷单与异常高频退款风控拦截规则、批量代付转账核销记录与多维度运营大盘看板（GMV、转化率、佣金 ROI 增长分析）。

### 接口全览清单

| 控制器类 | 模块定位 | 接口总数 | 核心 API 路径摘要 |
| :--- | :--- | :---: | :--- |
| `CpsRiskRuleController` | 管理后台 - CPS 风控规则中心 | 4 | `REQUEST /admin-api/cps/risk/rule/cps/risk/rule`, `PUT /admin-api/cps/risk/rule/update` ... 等共 4 个 |
| `CpsStatisticsController` | 管理后台 - CPS 运营数据大盘 | 3 | `REQUEST /admin-api/cps/statistics/cps/statistics`, `GET /admin-api/cps/statistics/trend` ... 等共 3 个 |
| `CpsGrowthAnalyticsController` | 管理后台 - 用户增长与转化分析 | 5 | `REQUEST /admin-api/cps/growth-analytics/cps/growth-analytics`, `POST /admin-api/cps/growth-analytics/risk-summary` ... 等共 5 个 |
| `CpsTransferRecordController` | 管理后台 - CPS 转链审计流水 | 1 | `REQUEST /admin-api/cps/transfer-record/cps/transfer-record` |
| `CpsSchemaVersionController` | 管理后台 - 数据库结构版本溯源 | 2 | `REQUEST /admin-api/cps/schema-version/cps/schema-version`, `GET /admin-api/cps/schema-version/list` |

### 控制器：`CpsRiskRuleController` (管理后台 - CPS 风控规则中心)

> **职责说明**：订单高频预警、异常退款率封禁、可疑推客账户黑名单  
> **基础路径**：`/admin-api/cps/risk/rule`

#### ❖ createRule

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/risk/rule/cps/risk/rule`
- **返回类型**：`CommonResult<Long>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsRiskRuleSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsRiskRuleSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID（修改时必填） |
| `ruleType` | `String` | 规则类型（rate_limit:频率限制 blacklist:黑名单） |
| `targetType` | `String` | 目标类型（member:会员 ip:IP） |
| `targetValue` | `String` | 目标值（blacklist类型：会员ID或IP地址；rate_limit类型留空表示全量限制） |
| `limitCount` | `Integer` | 限制次数（rate_limit类型：每日最大转链次数） |
| `status` | `Integer` | 状态（0禁用 1启用） |
| `remark` | `String` | 备注 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Long>`。


#### ❖ updateRule

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cps/risk/rule/update`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpsRiskRuleSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpsRiskRuleSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID（修改时必填） |
| `ruleType` | `String` | 规则类型（rate_limit:频率限制 blacklist:黑名单） |
| `targetType` | `String` | 目标类型（member:会员 ip:IP） |
| `targetValue` | `String` | 目标值（blacklist类型：会员ID或IP地址；rate_limit类型留空表示全量限制） |
| `limitCount` | `Integer` | 限制次数（rate_limit类型：每日最大转链次数） |
| `status` | `Integer` | 状态（0禁用 1启用） |
| `remark` | `String` | 备注 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ deleteRule

- **请求方式**：`DELETE`
- **完整路径**：`/admin-api/cps/risk/rule/delete`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `id` | `Long` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ getRulePage

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/risk/rule/page`
- **返回类型**：`CommonResult<PageResult<CpsRiskRuleRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `CpsRiskRulePageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsRiskRuleRespVO>>`。


### 控制器：`CpsStatisticsController` (管理后台 - CPS 运营数据大盘)

> **职责说明**：核心业务指标看板（订单总量、GMV、预估返利、结算净利、平台分布）  
> **基础路径**：`/admin-api/cps/statistics`

#### ❖ getDashboard

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/statistics/cps/statistics`
- **返回类型**：`CommonResult<CpsDashboardRespVO>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsDashboardRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `todayOrderCount` | `Integer` | 今日订单数 |
| `todayCommission` | `BigDecimal` | 今日佣金（元） |
| `todayRebate` | `BigDecimal` | 今日返利（元） |
| `todayProfit` | `BigDecimal` | 今日利润（元） |
| `todayActiveMembers` | `Integer` | 今日活跃会员数 |
| `activeMemberCount` | `Integer` | 累计活跃会员数（至少有一笔已归因订单的去重会员） |
| `yesterdayOrderCount` | `Integer` | 昨日订单数 |
| `yesterdayCommission` | `BigDecimal` | 昨日佣金（元） |
| `yesterdayRebate` | `BigDecimal` | 昨日返利（元） |
| `yesterdayProfit` | `BigDecimal` | 昨日利润（元） |
| `totalPendingCommission` | `BigDecimal` | 累计待结算佣金（元） |
| `totalSettledCommission` | `BigDecimal` | 累计已结算佣金（元） |


#### ❖ getTrend

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/statistics/trend`
- **返回类型**：`CommonResult<CpsTrendRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `DateTimeFormat.ISO.DATE` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsTrendRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `dates` | `List<String>` | 日期列表（YYYY-MM-DD） |
| `orderCounts` | `List<Integer>` | 订单数序列 |
| `commissions` | `List<BigDecimal>` | 佣金序列（元） |
| `rebates` | `List<BigDecimal>` | 返利序列（元） |
| `profits` | `List<BigDecimal>` | 利润序列（元） |


#### ❖ getPlatformSummary

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/statistics/platform-summary`
- **返回类型**：`CommonResult<List<CpsPlatformSummaryVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `DateTimeFormat.ISO.DATE` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpsPlatformSummaryVO>>`。


### 控制器：`CpsGrowthAnalyticsController` (管理后台 - 用户增长与转化分析)

> **职责说明**：推客增长漏斗、用户复购率留存分析、各推广渠道转化效果统计  
> **基础路径**：`/admin-api/cps/growth-analytics`

#### ❖ calculateRoi

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/growth-analytics/cps/growth-analytics`
- **返回类型**：`CommonResult<CpsGrowthAnalyticsService.RoiSummary>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `facts` | `CpsGrowthAnalyticsService.RoiFacts` | Body | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<CpsGrowthAnalyticsService.RoiSummary>`。


#### ❖ summarizeRisk

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/growth-analytics/risk-summary`
- **返回类型**：`CommonResult<CpsGrowthAnalyticsService.RiskSummary>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `RiskSummaryReqVO` | Body | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<CpsGrowthAnalyticsService.RiskSummary>`。


#### ❖ assignExperiment

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/growth-analytics/experiment/assign`
- **返回类型**：`CommonResult<CpsGrowthAnalyticsService.ExperimentAssignment>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `ExperimentAssignReqVO` | Body | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<CpsGrowthAnalyticsService.ExperimentAssignment>`。


#### ❖ reconcileTokenEvents

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/growth-analytics/token-reconciliation`
- **返回类型**：`CommonResult<CpsGrowthAnalyticsService.TokenReconciliationSummary>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `TokenReconciliationReqVO` | Body | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<CpsGrowthAnalyticsService.TokenReconciliationSummary>`。


#### ❖ validateBillingBoundary

- **请求方式**：`POST`
- **完整路径**：`/admin-api/cps/growth-analytics/billing-boundary/validate`
- **返回类型**：`CommonResult<CpsGrowthAnalyticsService.BillingBoundaryDecision>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `command` | `CpsGrowthAnalyticsService.BillingBoundaryCommand` | Body | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<CpsGrowthAnalyticsService.BillingBoundaryDecision>`。


### 控制器：`CpsTransferRecordController` (管理后台 - CPS 转链审计流水)

> **职责说明**：用户转链行为轨迹、渠道归因审计日志  
> **基础路径**：`/admin-api/cps/transfer-record`

#### ❖ getTransferPage

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/transfer-record/cps/transfer-record`
- **返回类型**：`CommonResult<PageResult<CpsTransferRecordRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `CpsTransferRecordPageReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<PageResult<CpsTransferRecordRespVO>>`。


### 控制器：`CpsSchemaVersionController` (管理后台 - 数据库结构版本溯源)

> **职责说明**：全模块数据库版本与升级状态追踪  
> **基础路径**：`/admin-api/cps/schema-version`

#### ❖ getLatestSchemaVersion

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cps/schema-version/cps/schema-version`
- **返回类型**：`CommonResult<CpsSchemaVersionRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"module"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |
| `"cps"` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpsSchemaVersionRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 主键ID |
| `module` | `String` | 模块标识 |
| `version` | `String` | 结构版本号 |
| `schemaUpdateTime` | `LocalDateTime` | 数据库结构版本更新时间 |
| `appliedTime` | `LocalDateTime` | 本环境执行应用时间 |
| `scriptSource` | `String` | 来源脚本文件 |
| `description` | `String` | 版本描述与主要改动说明 |
| `status` | `String` | 状态 |
| `createTime` | `LocalDateTime` | 创建时间 |


#### ❖ listSchemaVersions

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cps/schema-version/list`
- **返回类型**：`CommonResult<List<CpsSchemaVersionRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"module"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpsSchemaVersionRespVO>>`。


## 9. CPX 内容营销与任务分发平台 (CPA/CPS)

**功能说明**：扩展内容种草与互动任务推广体系。支持软文资讯发布、CPA 试玩/问卷/下载类推广任务大厅构建、推广任务领取与执行进度上报，以及第三方广告主转化事件的回调接收与记账。

### 接口全览清单

| 控制器类 | 模块定位 | 接口总数 | 核心 API 路径摘要 |
| :--- | :--- | :---: | :--- |
| `CpxDashboardController` | 管理后台 - CPX 推广大盘看板 | 1 | `REQUEST /admin-api/cpx/dashboard/cpx/dashboard` |
| `CpxTaskController` | 管理后台 - CPX 任务中心 | 4 | `REQUEST /admin-api/cpx/task/cpx/task`, `PUT /admin-api/cpx/task/update` ... 等共 4 个 |
| `CpxArticleController` | 管理后台 - CPX 资讯种草中心 | 4 | `REQUEST /admin-api/cpx/article/cpx/article`, `PUT /admin-api/cpx/article/update` ... 等共 4 个 |
| `CpxPlatformProfileController` | 管理后台 - CPX 平台对接配置 | 5 | `REQUEST /admin-api/cpx/platform-profile/cpx/platform-profile`, `PUT /admin-api/cpx/platform-profile/update` ... 等共 5 个 |
| `AppCpxTaskController` | 用户 APP - CPX 任务大厅 | 4 | `REQUEST /app-api/cpx/task/cpx/task`, `GET /app-api/cpx/task/get` ... 等共 4 个 |
| `AppCpxArticleController` | 用户 APP - CPX 资讯动态 | 1 | `REQUEST /app-api/cpx/article/cpx/article` |
| `OpenApiCpxEventController` | OpenAPI - CPX 转化事件回调 | 5 | `REQUEST /openapi/cpx/openapi/cpx`, `POST /openapi/cpx/impression` ... 等共 5 个 |

### 控制器：`CpxDashboardController` (管理后台 - CPX 推广大盘看板)

> **职责说明**：CPX 任务总体曝光、转化单量与预算消耗分析  
> **基础路径**：`/admin-api/cpx/dashboard`

#### ❖ getDashboardSummary

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cpx/dashboard/cpx/dashboard`
- **返回类型**：`CommonResult<CpxDashboardRespVO>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpxDashboardRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `taskCount` | `Integer` | - |
| `onlineTaskCount` | `Integer` | - |
| `impressionCount` | `Integer` | - |
| `clickCount` | `Integer` | - |
| `leadCount` | `Integer` | - |
| `actionCount` | `Integer` | - |
| `conversionCount` | `Integer` | - |
| `settlementCount` | `Integer` | - |
| `settlementAmount` | `Integer` | - |
| `rewardAmount` | `Integer` | - |


### 控制器：`CpxTaskController` (管理后台 - CPX 任务中心)

> **职责说明**：推广任务发布、佣金单价、任务审核与结算上下架  
> **基础路径**：`/admin-api/cpx/task`

#### ❖ createTask

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cpx/task/cpx/task`
- **返回类型**：`CommonResult<Long>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpxTaskSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpxTaskSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 任务编号 |
| `taskName` | `String` | 任务名称 |
| `platformCode` | `String` | 平台编码 |
| `promotionMethod` | `String` | 推广方式：CPS/CPA/CPL/CPM/CPC/OCPA/OCPC/MIXED |
| `taskType` | `String` | - |
| `offerType` | `String` | - |
| `title` | `String` | - |
| `shortDesc` | `String` | - |
| `rewardDesc` | `String` | - |
| `budgetAmount` | `Integer` | - |
| `dailyBudgetAmount` | `Integer` | - |
| `rewardAmount` | `Integer` | - |
| `rewardRate` | `Integer` | - |
| `memberRewardEnabled` | `Boolean` | - |
| `dedupeWindowSeconds` | `Integer` | - |
| `frequencyLimit` | `Integer` | - |
| `startTime` | `LocalDateTime` | - |
| `endTime` | `LocalDateTime` | - |
| `status` | `Integer` | - |
| `priority` | `Integer` | - |
| `tags` | `String` | - |
| `materialJson` | `String` | - |
| `ruleJson` | `String` | - |
| `landingUrl` | `String` | - |
| `remark` | `String` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Long>`。


#### ❖ updateTask

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cpx/task/update`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpxTaskSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpxTaskSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | 任务编号 |
| `taskName` | `String` | 任务名称 |
| `platformCode` | `String` | 平台编码 |
| `promotionMethod` | `String` | 推广方式：CPS/CPA/CPL/CPM/CPC/OCPA/OCPC/MIXED |
| `taskType` | `String` | - |
| `offerType` | `String` | - |
| `title` | `String` | - |
| `shortDesc` | `String` | - |
| `rewardDesc` | `String` | - |
| `budgetAmount` | `Integer` | - |
| `dailyBudgetAmount` | `Integer` | - |
| `rewardAmount` | `Integer` | - |
| `rewardRate` | `Integer` | - |
| `memberRewardEnabled` | `Boolean` | - |
| `dedupeWindowSeconds` | `Integer` | - |
| `frequencyLimit` | `Integer` | - |
| `startTime` | `LocalDateTime` | - |
| `endTime` | `LocalDateTime` | - |
| `status` | `Integer` | - |
| `priority` | `Integer` | - |
| `tags` | `String` | - |
| `materialJson` | `String` | - |
| `ruleJson` | `String` | - |
| `landingUrl` | `String` | - |
| `remark` | `String` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ getTask

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cpx/task/get`
- **返回类型**：`CommonResult<CpxTaskRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpxTaskRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `taskNo` | `String` | - |
| `taskName` | `String` | - |
| `platformCode` | `String` | - |
| `promotionMethod` | `String` | - |
| `taskType` | `String` | - |
| `offerType` | `String` | - |
| `title` | `String` | - |
| `shortDesc` | `String` | - |
| `rewardDesc` | `String` | - |
| `budgetAmount` | `Integer` | - |
| `dailyBudgetAmount` | `Integer` | - |
| `rewardAmount` | `Integer` | - |
| `rewardRate` | `Integer` | - |
| `memberRewardEnabled` | `Boolean` | - |
| *...* | *...* | *(共计 26 个属性，详情见代码定义)* |


#### ❖ listTasks

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cpx/task/list`
- **返回类型**：`CommonResult<List<CpxTaskRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `reqVO` | `CpxTaskListReqVO` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpxTaskRespVO>>`。


### 控制器：`CpxArticleController` (管理后台 - CPX 资讯种草中心)

> **职责说明**：好物评测、爆款推荐图文资讯撰写与多端分发  
> **基础路径**：`/admin-api/cpx/article`

#### ❖ createArticle

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cpx/article/cpx/article`
- **返回类型**：`CommonResult<Long>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpxArticleSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpxArticleSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `title` | `String` | - |
| `category` | `String` | - |
| `summary` | `String` | - |
| `coverUrl` | `String` | - |
| `content` | `String` | - |
| `platformCode` | `String` | - |
| `promotionMethod` | `String` | - |
| `relatedTaskId` | `Long` | - |
| `tags` | `String` | - |
| `status` | `Integer` | - |
| `publishTime` | `LocalDateTime` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Long>`。


#### ❖ updateArticle

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cpx/article/update`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpxArticleSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpxArticleSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `title` | `String` | - |
| `category` | `String` | - |
| `summary` | `String` | - |
| `coverUrl` | `String` | - |
| `content` | `String` | - |
| `platformCode` | `String` | - |
| `promotionMethod` | `String` | - |
| `relatedTaskId` | `Long` | - |
| `tags` | `String` | - |
| `status` | `Integer` | - |
| `publishTime` | `LocalDateTime` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ getArticle

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cpx/article/get`
- **返回类型**：`CommonResult<CpxArticleDO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpxArticleDO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `title` | `String` | - |
| `category` | `String` | - |
| `summary` | `String` | - |
| `coverUrl` | `String` | - |
| `content` | `String` | - |
| `platformCode` | `String` | - |
| `promotionMethod` | `String` | - |
| `relatedTaskId` | `Long` | - |
| `tags` | `String` | - |
| `status` | `Integer` | - |
| `publishTime` | `LocalDateTime` | - |


#### ❖ listArticles

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cpx/article/list`
- **返回类型**：`CommonResult<List<CpxArticleDO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"keyword"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpxArticleDO>>`。


### 控制器：`CpxPlatformProfileController` (管理后台 - CPX 平台对接配置)

> **职责说明**：广告主对接参数、回传密钥与平台资质维护  
> **基础路径**：`/admin-api/cpx/platform-profile`

#### ❖ createPlatformProfile

- **请求方式**：`REQUEST`
- **完整路径**：`/admin-api/cpx/platform-profile/cpx/platform-profile`
- **返回类型**：`CommonResult<Long>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpxPlatformProfileSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpxPlatformProfileSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `platformCode` | `String` | - |
| `platformName` | `String` | - |
| `platformLogo` | `String` | - |
| `supportedMethods` | `String` | - |
| `apiBaseUrl` | `String` | - |
| `callbackUrl` | `String` | - |
| `importTemplate` | `String` | - |
| `healthStatus` | `String` | - |
| `status` | `Integer` | - |
| `remark` | `String` | - |
| `extraConfig` | `String` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Long>`。


#### ❖ updatePlatformProfile

- **请求方式**：`PUT`
- **完整路径**：`/admin-api/cpx/platform-profile/update`
- **返回类型**：`CommonResult<Boolean>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `CpxPlatformProfileSaveReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `CpxPlatformProfileSaveReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `platformCode` | `String` | - |
| `platformName` | `String` | - |
| `platformLogo` | `String` | - |
| `supportedMethods` | `String` | - |
| `apiBaseUrl` | `String` | - |
| `callbackUrl` | `String` | - |
| `importTemplate` | `String` | - |
| `healthStatus` | `String` | - |
| `status` | `Integer` | - |
| `remark` | `String` | - |
| `extraConfig` | `String` | - |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<Boolean>`。


#### ❖ getPlatformProfile

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cpx/platform-profile/get`
- **返回类型**：`CommonResult<CpxPlatformProfileDO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpxPlatformProfileDO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `platformCode` | `String` | - |
| `platformName` | `String` | - |
| `platformLogo` | `String` | - |
| `supportedMethods` | `String` | - |
| `apiBaseUrl` | `String` | - |
| `callbackUrl` | `String` | - |
| `importTemplate` | `String` | - |
| `healthStatus` | `String` | - |
| `status` | `Integer` | - |
| `remark` | `String` | - |
| `extraConfig` | `String` | - |


#### ❖ listPlatformProfiles

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cpx/platform-profile/list`
- **返回类型**：`CommonResult<List<CpxPlatformProfileDO>>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpxPlatformProfileDO>>`。


#### ❖ listEnabledPlatformProfiles

- **请求方式**：`GET`
- **完整路径**：`/admin-api/cpx/platform-profile/list-enabled`
- **返回类型**：`CommonResult<List<CpxPlatformProfileDO>>`

**入参定义 (Request Parameters)**：

*(该接口无需请求参数)*

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpxPlatformProfileDO>>`。


### 控制器：`AppCpxTaskController` (用户 APP - CPX 任务大厅)

> **职责说明**：用户浏览任务、领取任务、提交任务凭证与任务收益明细  
> **基础路径**：`/app-api/cpx/task`

#### ❖ listTasks

- **请求方式**：`REQUEST`
- **完整路径**：`/app-api/cpx/task/cpx/task`
- **返回类型**：`CommonResult<List<CpxTaskRespVO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"keyword"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpxTaskRespVO>>`。


#### ❖ getTask

- **请求方式**：`GET`
- **完整路径**：`/app-api/cpx/task/get`
- **返回类型**：`CommonResult<CpxTaskRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestParam("id"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpxTaskRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `taskNo` | `String` | - |
| `taskName` | `String` | - |
| `platformCode` | `String` | - |
| `promotionMethod` | `String` | - |
| `taskType` | `String` | - |
| `offerType` | `String` | - |
| `title` | `String` | - |
| `shortDesc` | `String` | - |
| `rewardDesc` | `String` | - |
| `budgetAmount` | `Integer` | - |
| `dailyBudgetAmount` | `Integer` | - |
| `rewardAmount` | `Integer` | - |
| `rewardRate` | `Integer` | - |
| `memberRewardEnabled` | `Boolean` | - |
| *...* | *...* | *(共计 26 个属性，详情见代码定义)* |


#### ❖ generateTrackingLink

- **请求方式**：`POST`
- **完整路径**：`/app-api/cpx/task/tracking-link`
- **返回类型**：`CommonResult<AppCpxTrackingLinkRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `AppCpxTrackingLinkCreateReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |

**请求体 `AppCpxTrackingLinkCreateReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `taskId` | `Long` | - |
| `offerId` | `Long` | - |
| `materialId` | `Long` | - |
| `adzoneId` | `String` | - |
| `channelCode` | `String` | - |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<AppCpxTrackingLinkRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `trackingId` | `String` | - |
| `trackingUrl` | `String` | - |
| `targetUrl` | `String` | - |
| `promotionMethod` | `String` | - |
| `platformCode` | `String` | - |


#### ❖ getMyConversions

- **请求方式**：`GET`
- **完整路径**：`/app-api/cpx/task/my-conversions`
- **返回类型**：`CommonResult<List<CpxConversionDO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"limit"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpxConversionDO>>`。


### 控制器：`AppCpxArticleController` (用户 APP - CPX 资讯动态)

> **职责说明**：移动端好物种草文章列表与详情  
> **基础路径**：`/app-api/cpx/article`

#### ❖ listArticles

- **请求方式**：`REQUEST`
- **完整路径**：`/app-api/cpx/article/cpx/article`
- **返回类型**：`CommonResult<List<CpxArticleDO>>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"keyword"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `CommonResult<List<CpxArticleDO>>`。


### 控制器：`OpenApiCpxEventController` (OpenAPI - CPX 转化事件回调)

> **职责说明**：接收外部广告主或渠道的转化激活、注册、下单等事件回传  
> **基础路径**：`/openapi/cpx`

#### ❖ recordEvent

- **请求方式**：`REQUEST`
- **完整路径**：`/openapi/cpx/openapi/cpx`
- **返回类型**：`CommonResult<CpxEventDO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"X-Idempotency-Key"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpxEventDO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `eventId` | `String` | - |
| `trackingId` | `String` | - |
| `taskId` | `Long` | - |
| `platformCode` | `String` | - |
| `promotionMethod` | `String` | - |
| `eventType` | `String` | - |
| `sourceEventId` | `String` | - |
| `idempotencyKey` | `String` | - |
| `memberId` | `Long` | - |
| `clientIp` | `String` | - |
| `userAgent` | `String` | - |
| `eventTime` | `LocalDateTime` | - |
| `rawPayload` | `String` | - |
| `validFlag` | `Boolean` | - |
| *...* | *...* | *(共计 16 个属性，详情见代码定义)* |


#### ❖ recordImpression

- **请求方式**：`POST`
- **完整路径**：`/openapi/cpx/impression`
- **返回类型**：`CommonResult<CpxEventDO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"X-Idempotency-Key"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpxEventDO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `eventId` | `String` | - |
| `trackingId` | `String` | - |
| `taskId` | `Long` | - |
| `platformCode` | `String` | - |
| `promotionMethod` | `String` | - |
| `eventType` | `String` | - |
| `sourceEventId` | `String` | - |
| `idempotencyKey` | `String` | - |
| `memberId` | `Long` | - |
| `clientIp` | `String` | - |
| `userAgent` | `String` | - |
| `eventTime` | `LocalDateTime` | - |
| `rawPayload` | `String` | - |
| `validFlag` | `Boolean` | - |
| *...* | *...* | *(共计 16 个属性，详情见代码定义)* |


#### ❖ recordClick

- **请求方式**：`POST`
- **完整路径**：`/openapi/cpx/click`
- **返回类型**：`CommonResult<CpxEventDO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"X-Idempotency-Key"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpxEventDO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `eventId` | `String` | - |
| `trackingId` | `String` | - |
| `taskId` | `Long` | - |
| `platformCode` | `String` | - |
| `promotionMethod` | `String` | - |
| `eventType` | `String` | - |
| `sourceEventId` | `String` | - |
| `idempotencyKey` | `String` | - |
| `memberId` | `Long` | - |
| `clientIp` | `String` | - |
| `userAgent` | `String` | - |
| `eventTime` | `LocalDateTime` | - |
| `rawPayload` | `String` | - |
| `validFlag` | `Boolean` | - |
| *...* | *...* | *(共计 16 个属性，详情见代码定义)* |


#### ❖ recordLead

- **请求方式**：`POST`
- **完整路径**：`/openapi/cpx/lead`
- **返回类型**：`CommonResult<CpxEventDO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"X-Idempotency-Key"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpxEventDO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `eventId` | `String` | - |
| `trackingId` | `String` | - |
| `taskId` | `Long` | - |
| `platformCode` | `String` | - |
| `promotionMethod` | `String` | - |
| `eventType` | `String` | - |
| `sourceEventId` | `String` | - |
| `idempotencyKey` | `String` | - |
| `memberId` | `Long` | - |
| `clientIp` | `String` | - |
| `userAgent` | `String` | - |
| `eventTime` | `LocalDateTime` | - |
| `rawPayload` | `String` | - |
| `validFlag` | `Boolean` | - |
| *...* | *...* | *(共计 16 个属性，详情见代码定义)* |


#### ❖ recordConversion

- **请求方式**：`POST`
- **完整路径**：`/openapi/cpx/conversion`
- **返回类型**：`CommonResult<CpxEventDO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `"X-Idempotency-Key"` | `=` | Query | 否 | 参数入参 |
| `false` | `=` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<CpxEventDO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `id` | `Long` | - |
| `eventId` | `String` | - |
| `trackingId` | `String` | - |
| `taskId` | `Long` | - |
| `platformCode` | `String` | - |
| `promotionMethod` | `String` | - |
| `eventType` | `String` | - |
| `sourceEventId` | `String` | - |
| `idempotencyKey` | `String` | - |
| `memberId` | `Long` | - |
| `clientIp` | `String` | - |
| `userAgent` | `String` | - |
| `eventTime` | `LocalDateTime` | - |
| `rawPayload` | `String` | - |
| `validFlag` | `Boolean` | - |
| *...* | *...* | *(共计 16 个属性，详情见代码定义)* |


## 10. 生态协同与跨系统开放接口 (OpenAPI)

**功能说明**：连接 Agentic 生态的专用通道。提供面向 AgenticAIoT 智能硬件的场景化采购推荐（如净水滤芯耗尽时由设备触发推荐对应替换芯返利卡片）及滴滴联盟专属回调通道。

### 接口全览清单

| 控制器类 | 模块定位 | 接口总数 | 核心 API 路径摘要 |
| :--- | :--- | :---: | :--- |
| `OpenApiCpsRecommendController` | 开放接口 - AIoT 场景化智能推荐 | 1 | `REQUEST /openapi/cps/recommend/openapi/cps/recommend` |
| `OpenApiDidiCallbackController` | 开放接口 - 滴滴联盟异步回调 | 2 | `REQUEST /openapi/cps/didi/callback/openapi/cps/didi/callback`, `POST /openapi/cps/didi/callback` |

### 控制器：`OpenApiCpsRecommendController` (开放接口 - AIoT 场景化智能推荐)

> **职责说明**：根据物联网设备运行状态、故障码、生活场景智能召回匹配商品及高佣转链  
> **基础路径**：`/openapi/cps/recommend`

#### ❖ recommendByScene

- **请求方式**：`REQUEST`
- **完整路径**：`/openapi/cps/recommend/openapi/cps/recommend`
- **返回类型**：`CommonResult<OpenApiCpsSceneRecommendRespVO>`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `(Request Body)` | `OpenApiCpsSceneRecommendReqVO` | Body | 是 | 复合 JSON 实体对象，具体属性见下表 |
| `request` | `HttpServletRequest` | Query | 否 | 参数入参 |

**请求体 `OpenApiCpsSceneRecommendReqVO` 属性结构**：

| 字段名 | 属性类型 | 描述说明 |
| :--- | :--- | :--- |
| `tenantId` | `String` | - |
| `userId` | `Long` | - |
| `sceneCode` | `String` | - |
| `deviceType` | `String` | - |
| `problemDescription` | `String` | - |
| `keywords` | `List<String>` | - |
| `budgetMin` | `BigDecimal` | - |
| `budgetMax` | `BigDecimal` | - |
| `platforms` | `List<String>` | - |
| `sortBy` | `String` | - |
| `rebateOwnerType` | `String` | - |

**返回值定义 (Response Data)**：

返回包装对象 `CommonResult<OpenApiCpsSceneRecommendRespVO>` 内 `data` 属性包含以下字段：

| 字段名 | 类型 | 描述说明 |
| :--- | :--- | :--- |
| `sceneCode` | `String` | - |
| `rebateOwnerType` | `String` | - |
| `recommendations` | `List<RecommendationVO>` | - |
| `platform` | `String` | - |
| `goodsId` | `String` | - |
| `goodsSign` | `String` | - |
| `title` | `String` | - |
| `mainPic` | `String` | - |
| `price` | `BigDecimal` | - |
| `commissionRate` | `BigDecimal` | - |
| `estimatedRebate` | `BigDecimal` | - |
| `reason` | `String` | - |
| `promotionUrl` | `String` | - |


### 控制器：`OpenApiDidiCallbackController` (开放接口 - 滴滴联盟异步回调)

> **职责说明**：接收滴滴出行/加油订单状态变更与佣金结算回调  
> **基础路径**：`/openapi/cps/didi/callback`

#### ❖ order

- **请求方式**：`REQUEST`
- **完整路径**：`/openapi/cps/didi/callback/openapi/cps/didi/callback`
- **返回类型**：`DidiCallbackResponse`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestHeader("App-Key"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `DidiCallbackResponse`。


#### ❖ reward

- **请求方式**：`POST`
- **完整路径**：`/openapi/cps/didi/callback`
- **返回类型**：`DidiCallbackResponse`

**入参定义 (Request Parameters)**：

| 参数名 | 类型 | 参数位置 | 必填 | 中文描述 / 说明 |
| :--- | :--- | :---: | :---: | :--- |
| `@RequestHeader("App-Key"` | `` | Query | 否 | 参数入参 |

**返回值定义 (Response Data)**：

返回统一包装体 `CommonResult`，`data` 为 `DidiCallbackResponse`。


## 十一、 CPS MCP 智能体大模型工具集 (25 Tools)

> **端点入口**：`/mcp/cps`  
> **技术协议**：遵循 Model Context Protocol (MCP) 与 Spring AI 规范，暴露给 AI 智能体（如 Chatbot、AI 导购助理、自动化选品工作流）调用。

### 11.1 工具分类速查表

| 分类 | 包含 MCP 工具名 | 核心职责 |
| :--- | :--- | :--- |
| **商品检索与导购** | `cps_search_goods`, `cps_compare_prices`, `cps_analyze_goods_detail`, `cps_find_alternatives`, `cps_find_resonance_goods` | 关键词找商品、跨平台比价、商品深度参数解析、寻找同款低价平替、情绪/场景共鸣商品匹配 |
| **转链与营销工具** | `cps_generate_link`, `cps_explain_rebate`, `cps_promotion_strategy_advice`, `cps_purchase_decision` | 自动转链生成带渠道追踪的推广链接、返利规则智能解读、商品转化促进策略建议、买家购买决策卡片 |
| **主题与场景推荐** | `cps_list_selection_themes`, `cps_recommend_from_selection_theme`, `cps_recommend_by_scene` | 选品主题库浏览、选品库精选商品召回、用户生活场景化导购推荐（如下厨、露营、开学季） |
| **订单与用户资产** | `cps_query_orders`, `cps_get_rebate_summary`, `cps_get_rebate_balance`, `cps_query_exchange_status` | 个人返利订单进度查询、返利收益概览、可用可提现余额只读查询、Token 兑换进度追踪 |
| **CPX 内容与任务** | `cpx_list_tasks`, `cpx_get_task_detail`, `cpx_generate_tracking_link`, `cpx_recommend_tasks_by_scene`, `cpx_search_articles`, `cpx_query_conversions` | 推广任务大厅浏览、任务详情、带参追踪短链生成、场景匹配任务、种草软文检索、转化数据查询 |
| **深度分析工具** | `cps_analyze_order_profile`, `cps_analyze_order_trend` | 用户消费画像分析、订单历史趋势与复购分析 |
| **受限/阻断工具** | `cps_create_token_exchange` | **严格受控/禁止在对话中暴露**（按安全准则由前端确定性 Saga 页面触发） |

### 11.2 MCP 工具参数与返回值详细规格

#### ❖ Tool: `cps_analyze_goods_detail`

- **工具描述**：对商品搜索候选做价格、优惠券、佣金、销量和平台覆盖的深度分析，仅返回运营分析快照

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `keyword` | `keyword` | `String` | 是 | 商品关键词、品牌或型号，例如：无线降噪耳机 |
| `platform_code` | `platformCode` | `String` | 否 | 指定平台编码，不传则聚合全部可用平台 |
| `vendor_code` | `vendorCode` | `String` | 否 | API 供应商编码；指定单平台时可选 |
| `price_min` | `priceMin` | `BigDecimal` | 否 | 最低券后价（元），启用后缺失价格的商品会被排除 |
| `price_max` | `priceMax` | `BigDecimal` | 否 | 最高券后价（元），启用后缺失价格的商品会被排除 |
| `min_month_sales` | `minMonthSales` | `Long` | 否 | 最低近30天销量 |
| `sample_size` | `sampleSize` | `Integer` | 否 | 分析候选数量，默认20，最大50 |

**返回规格 (`Response`)**：

| JSON 属性名 | 对应属性 | 类型 | 描述说明 |
| :--- | :--- | :--- | :--- |
| `keyword` | `keyword` | `String` | - |
| `platformCode` | `platformCode` | `String` | - |
| `sampledCount` | `sampledCount` | `Integer` | - |
| `eligibleCount` | `eligibleCount` | `Integer` | - |
| `price` | `price` | `PriceSummary` | - |
| `commission` | `commission` | `CommissionSummary` | - |
| `coupon` | `coupon` | `CouponSummary` | - |
| `sales` | `sales` | `SalesSummary` | - |
| `platformBreakdown` | `platformBreakdown` | `Map<String, Integer>` | - |
| `topGoods` | `topGoods` | `List<GoodsInsight>` | - |
| `insights` | `insights` | `List<String>` | - |
| `dataLimitations` | `dataLimitations` | `List<String>` | - |
| `error` | `error` | `String` | - |


#### ❖ Tool: `cps_analyze_order_profile`

- **工具描述**：分析当前可信会员最近一段时间的 CPS 成交画像，仅返回聚合数据

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `days` | `days` | `Integer` | 否 | 分析最近天数，默认30，最小1，最大90 |
| `excludeItemIds` | `excludeItemIds` | `List<String>` | 否 | 排除已推广或不希望重复推荐的商品ID |
| `exclude_item_ids_csv` | `excludeItemIdsCsv` | `String` | 否 | 逗号、中文逗号或换行分隔的排除商品ID；用于表单输入兼容 |
| `max_orders` | `maxOrders` | `Integer` | 否 | 最多分析订单数，默认200，最大500 |

**返回规格 (`Response`)**：

| JSON 属性名 | 对应属性 | 类型 | 描述说明 |
| :--- | :--- | :--- | :--- |
| `days` | `days` | `Integer` | - |
| `analyzedOrders` | `analyzedOrders` | `Integer` | - |
| `excludedOrders` | `excludedOrders` | `Integer` | - |
| `gmv` | `gmv` | `BigDecimal` | - |
| `estimatedRebate` | `estimatedRebate` | `BigDecimal` | - |
| `realRebate` | `realRebate` | `BigDecimal` | - |
| `averageOrderValue` | `averageOrderValue` | `BigDecimal` | - |
| `platformBreakdown` | `platformBreakdown` | `List<Breakdown>` | - |
| `priceBandBreakdown` | `priceBandBreakdown` | `List<Breakdown>` | - |
| `topProducts` | `topProducts` | `List<TopProduct>` | - |
| `insights` | `insights` | `List<String>` | - |
| `dataLimitations` | `dataLimitations` | `List<String>` | - |
| `error` | `error` | `String` | - |


#### ❖ Tool: `cps_analyze_order_trend`

- **工具描述**：分析当前可信会员已归因 CPS 订单的成交与返利趋势，仅返回聚合数据

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `days` | `days` | `Integer` | 否 | 分析最近天数，默认30，最小7，最大180 |
| `granularity` | `granularity` | `String` | 否 | 趋势粒度：daily 或 weekly；不传时30天以内按 daily，否则按 weekly |
| `max_orders` | `maxOrders` | `Integer` | 否 | 最多分析订单数，默认300，最大500 |

**返回规格 (`Response`)**：

| JSON 属性名 | 对应属性 | 类型 | 描述说明 |
| :--- | :--- | :--- | :--- |
| `days` | `days` | `Integer` | - |
| `granularity` | `granularity` | `String` | - |
| `analyzedOrders` | `analyzedOrders` | `Integer` | - |
| `totalGmv` | `totalGmv` | `BigDecimal` | - |
| `totalEstimatedRebate` | `totalEstimatedRebate` | `BigDecimal` | - |
| `totalRealRebate` | `totalRealRebate` | `BigDecimal` | - |
| `points` | `points` | `List<TrendPoint>` | - |
| `insights` | `insights` | `List<String>` | - |
| `dataLimitations` | `dataLimitations` | `List<String>` | - |
| `error` | `error` | `String` | - |


#### ❖ Tool: `cps_compare_prices`

- **工具描述**：跨平台比价：在淘宝/京东/拼多多/抖音搜索同一关键词，对比价格和返利，推荐最优购买方案

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `keyword` | `keyword` | `String` | 是 | 要比价的商品关键词，例如：iPhone 16、耐克 Air Max 2024 |
| `top_n` | `topN` | `Integer` | 否 | 每个平台返回前N条结果参与比价，默认5，最大10 |
| `platform_code` | `platformCode` | `String` | 否 | 指定单个平台进行平台内比价；不传则跨全平台聚合比价 |
| `vendor_code` | `vendorCode` | `String` | 否 | API供应商编码；仅指定 platform_code 时生效，不填则使用平台默认供应商 |

**返回规格 (`Response`)**：

| JSON 属性名 | 对应属性 | 类型 | 描述说明 |
| :--- | :--- | :--- | :--- |
| `total` | `total` | `Integer` | - |
| `cheapest` | `cheapest` | `PriceItem` | - |
| `highestRebate` | `highestRebate` | `PriceItem` | - |
| `bestValue` | `bestValue` | `PriceItem` | - |
| `items` | `items` | `List<PriceItem>` | - |
| `error` | `error` | `String` | - |


#### ❖ Tool: `cps_create_token_exchange`

- **工具描述**：将当前登录用户的可用CPS返利兑换为AI Token

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `amount` | `amount` | `BigDecimal` | 是 | 兑换返利金额，单位元 |
| `idempotency_key` | `idempotencyKey` | `String` | 是 | 幂等键，防止重复兑换 |

**返回规格 (`Response`)**：

*(返回通用对象或文本说明)*


#### ❖ Tool: `cps_explain_rebate`

- **工具描述**：Explain CPS rebate calculation, freezing, settlement, withdrawal, and current account summary

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `question` | `question` | `String` | 否 | Natural-language rebate question |
| `recent_count` | `recentCount` | `Integer` | 否 | Number of recent rebate records to include, default 5, max 20 |

**返回规格 (`Response`)**：

| JSON 属性名 | 对应属性 | 类型 | 描述说明 |
| :--- | :--- | :--- | :--- |
| `answer` | `answer` | `String` | - |
| `calculationPriority` | `calculationPriority` | `List<String>` | - |
| `settlementSteps` | `settlementSteps` | `List<String>` | - |
| `accountSummary` | `accountSummary` | `AccountSummary` | - |
| `warnings` | `warnings` | `List<String>` | - |
| `error` | `error` | `String` | - |


#### ❖ Tool: `cps_find_alternatives`

- **工具描述**：为指定商品或品类寻找价格相近、销量可靠且佣金更优的替代商品

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `keyword` | `keyword` | `String` | 是 | 原商品标题、品类或搜索关键词，例如：无线降噪耳机 |
| `platform_code` | `platformCode` | `String` | 否 | 平台编码：taobao、jd、pdd、douyin；不传则聚合全平台 |
| `vendor_code` | `vendorCode` | `String` | 否 | 指定单平台时可选的 API 供应商编码 |
| `reference_price` | `referencePrice` | `BigDecimal` | 否 | 原商品券后价（元），用于控制价格相近度，可选 |
| `reference_commission_rate` | `referenceCommissionRate` | `BigDecimal` | 否 | 原商品佣金比例（百分比）；传入后只保留佣金比例更高的替代候选 |
| `reference_commission_amount` | `referenceCommissionAmount` | `BigDecimal` | 否 | 原商品预估佣金金额（元）；传入后只保留预估佣金金额更高的替代候选 |
| `max_price_premium_percent` | `maxPricePremiumPercent` | `BigDecimal` | 否 | 相对原商品允许的最高溢价百分比，默认20；仅在传入 reference_price 时生效 |
| `min_commission_rate` | `minCommissionRate` | `BigDecimal` | 否 | 最低佣金比例（百分比），可选 |
| `min_month_sales` | `minMonthSales` | `Long` | 否 | 最低月销量，可选 |
| `exclude_goods_ids` | `excludeGoodsIds` | `List<String>` | 否 | 需要排除的原商品或已选商品 ID 列表，可选 |
| `has_coupon` | `hasCoupon` | `Boolean` | 否 | 是否只返回有优惠券的候选 |
| `page_size` | `pageSize` | `Integer` | 否 | 返回数量，默认10，最大20 |

**返回规格 (`Response`)**：

| JSON 属性名 | 对应属性 | 类型 | 描述说明 |
| :--- | :--- | :--- | :--- |
| `keyword` | `keyword` | `String` | - |
| `referencePrice` | `referencePrice` | `BigDecimal` | - |
| `candidateCount` | `candidateCount` | `Integer` | - |
| `goods` | `goods` | `List<AlternativeGoodsVO>` | - |
| `selectionNote` | `selectionNote` | `String` | - |
| `error` | `error` | `String` | - |


#### ❖ Tool: `cps_find_resonance_goods`

- **工具描述**：从综合搜索、销量、高佣、2 小时热销和全天热销候选中发现多来源共振商品

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `keyword` | `keyword` | `String` | 是 | 商品关键词或品类，例如：抽纸、儿童牛奶 |
| `platform_code` | `platformCode` | `String` | 否 | 平台编码：taobao、jd、pdd、douyin；不传则聚合全平台 |
| `vendor_code` | `vendorCode` | `String` | 否 | 指定单平台时可选的 API 供应商编码 |
| `page_size` | `pageSize` | `Integer` | 否 | 最终返回数量，默认10，最大20 |
| `price_min` | `priceMin` | `BigDecimal` | 否 | 最低券后价（元） |
| `price_max` | `priceMax` | `BigDecimal` | 否 | 最高券后价（元） |
| `min_commission_rate` | `minCommissionRate` | `BigDecimal` | 否 | 最低佣金比例（百分比） |
| `min_month_sales` | `minMonthSales` | `Long` | 否 | 最低月销量 |
| `has_coupon` | `hasCoupon` | `Boolean` | 否 | 是否只返回有优惠券的商品 |

**返回规格 (`Response`)**：

| JSON 属性名 | 对应属性 | 类型 | 描述说明 |
| :--- | :--- | :--- | :--- |
| `candidateCount` | `candidateCount` | `Integer` | - |
| `successfulSources` | `successfulSources` | `Integer` | - |
| `sourceCounts` | `sourceCounts` | `Map<String, Integer>` | - |
| `sourceErrors` | `sourceErrors` | `Map<String, String>` | - |
| `goods` | `goods` | `List<GoodsVO>` | - |
| `selectionNote` | `selectionNote` | `String` | - |
| `error` | `error` | `String` | - |


#### ❖ Tool: `cps_generate_link`

- **工具描述**：为指定商品生成带返利追踪的推广链接（转链），支持淘宝口令、短链、移动链接等格式

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `platform_code` | `platformCode` | `String` | 是 | 平台编码：taobao=淘宝、jd=京东、pdd=拼多多、douyin=抖音 |
| `goods_id` | `goodsId` | `String` | 是 | 平台商品ID，从搜索/比价结果的 goodsId 字段获取 |
| `goods_sign` | `goodsSign` | `String` | 否 | 商品goodsSign（拼多多必填，其他平台可不填），从搜索结果的 goodsSign 字段获取 |
| `member_id` | `memberId` | `Long` | 否 | 兼容字段，不作为归因依据；会员身份只接受可信 ToolContext |
| `adzone_id` | `adzoneId` | `String` | 否 | 推广位ID，不填则使用平台默认推广位 |
| `vendor_code` | `vendorCode` | `String` | 否 | API供应商编码，不填则使用平台默认供应商 |

**返回规格 (`Response`)**：

| JSON 属性名 | 对应属性 | 类型 | 描述说明 |
| :--- | :--- | :--- | :--- |
| `shortUrl` | `shortUrl` | `String` | - |
| `longUrl` | `longUrl` | `String` | - |
| `tpwd` | `tpwd` | `String` | - |
| `mobileUrl` | `mobileUrl` | `String` | - |
| `actualPrice` | `actualPrice` | `BigDecimal` | - |
| `commissionRate` | `commissionRate` | `BigDecimal` | - |
| `commissionAmount` | `commissionAmount` | `BigDecimal` | - |
| `couponInfo` | `couponInfo` | `String` | - |
| `promotionUrl` | `promotionUrl` | `String` | - |
| `commandLabel` | `commandLabel` | `String` | - |
| `command` | `command` | `String` | - |
| `errorCode` | `errorCode` | `String` | - |
| `error` | `error` | `String` | - |


#### ❖ Tool: `cps_get_rebate_balance`

- **工具描述**：查询当前登录用户的CPS返利余额，包含可用、冻结、已提现等金额

**入参规格 (`Request`)**：

*(无入参)*

**返回规格 (`Response`)**：

*(返回通用对象或文本说明)*


#### ❖ Tool: `cps_get_rebate_summary`

- **工具描述**：查询当前登录会员的返利账户汇总信息：可用余额、冻结余额、累计返利总额、已提现金额，以及最近5条返利记录

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `recent_count` | `recentCount` | `Integer` | 否 | 查询最近N条返利记录，默认5，最大20 |

**返回规格 (`Response`)**：

| JSON 属性名 | 对应属性 | 类型 | 描述说明 |
| :--- | :--- | :--- | :--- |
| `availableBalance` | `availableBalance` | `BigDecimal` | - |
| `frozenBalance` | `frozenBalance` | `BigDecimal` | - |
| `totalRebate` | `totalRebate` | `BigDecimal` | - |
| `withdrawnAmount` | `withdrawnAmount` | `BigDecimal` | - |
| `accountStatus` | `accountStatus` | `String` | - |
| `recentRecords` | `recentRecords` | `List<RecentRebateVO>` | - |
| `error` | `error` | `String` | - |


#### ❖ Tool: `cps_list_selection_themes`

- **工具描述**：查询已发布的 CPS 选品主题库，可按关键词或大促标识筛选

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `keyword` | `keyword` | `String` | 否 | 主题名称、主题编码或标签关键词 |
| `promotion_event` | `promotionEvent` | `String` | 否 | 大促标识，例如 618、双11、年货节 |

**返回规格 (`Response`)**：

| JSON 属性名 | 对应属性 | 类型 | 描述说明 |
| :--- | :--- | :--- | :--- |
| `status` | `status` | `String` | - |
| `reason` | `reason` | `String` | - |
| `source` | `source` | `String` | - |
| `themes` | `themes` | `List<Theme>` | - |


#### ❖ Tool: `cps_promotion_strategy_advice`

- **工具描述**：Generate CPS promotion strategy advice from a product need, audience, goal, and channel

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `product_need` | `productNeed` | `String` | 是 | Product or category to promote |
| `campaign_goal` | `campaignGoal` | `String` | 否 | Promotion goal such as increase conversion, clear inventory, or maximize rebate |
| `target_audience` | `targetAudience` | `String` | 否 | Audience segment for the promotion |
| `content_channel` | `contentChannel` | `String` | 否 | Distribution channel such as WeChat group, short video, blog, or app push |
| `budget_min` | `budgetMin` | `BigDecimal` | 否 | Minimum acceptable item price |
| `budget_max` | `budgetMax` | `BigDecimal` | 否 | Maximum acceptable item price |
| `preferred_platforms` | `preferredPlatforms` | `List<String>` | 否 | Preferred CPS platform codes |
| `decision_mode` | `decisionMode` | `String` | 否 | best_value, low_price, high_rebate, or reliable_shop |
| `generate_link` | `generateLink` | `Boolean` | 否 | Whether to generate a promotion link using trusted ToolContext identity |

**返回规格 (`Response`)**：

| JSON 属性名 | 对应属性 | 类型 | 描述说明 |
| :--- | :--- | :--- | :--- |
| `strategySummary` | `strategySummary` | `String` | - |
| `promotionActions` | `promotionActions` | `List<String>` | - |
| `copyAngles` | `copyAngles` | `List<String>` | - |
| `riskNotes` | `riskNotes` | `List<String>` | - |
| `decisionEvidence` | `decisionEvidence` | `CpsPurchaseDecisionResponse` | - |
| `error` | `error` | `String` | - |


#### ❖ Tool: `cps_purchase_decision`

- **工具描述**：整合 CPS 商品搜索/比价/返利和海纳商品证据，给出可解释购买决策建议

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `need` | `need` | `String` | 是 | 购买需求，例如：给 iPhone 16 买一个防摔手机壳 |
| `scenario` | `scenario` | `String` | 否 | 使用场景，例如：日常通勤、办公室采购、AIoT 设备维护 |
| `budget_min` | `budgetMin` | `BigDecimal` | 否 | 最低预算（元） |
| `budget_max` | `budgetMax` | `BigDecimal` | 否 | 最高预算（元） |
| `preferred_platforms` | `preferredPlatforms` | `List<String>` | 否 | 偏好的平台编码列表：taobao、jd、pdd、douyin 等；为空时搜索全平台 |
| `decision_mode` | `decisionMode` | `String` | 否 | 决策模式：best_value=综合价值、low_price=低价、high_rebate=高返利、reliable_shop=可信店铺 |
| `generate_link` | `generateLink` | `Boolean` | 否 | 是否为推荐商品生成 CPS 推广链接；只有存在可信登录上下文时才会转链 |

**返回规格 (`Response`)**：

*(返回通用对象或文本说明)*


#### ❖ Tool: `cps_query_exchange_status`

- **工具描述**：查询CPS返利兑换AI Token订单状态

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `exchange_order_no` | `exchangeOrderNo` | `String` | 是 | CPS兑换订单号 |

**返回规格 (`Response`)**：

*(返回通用对象或文本说明)*


#### ❖ Tool: `cps_query_orders`

- **工具描述**：查询当前登录会员的CPS联盟返利订单列表，可按平台、状态筛选，分页返回

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `platform_code` | `platformCode` | `String` | 否 | 筛选平台编码：taobao=淘宝、jd=京东、pdd=拼多多、douyin=抖音。不填则查所有平台 |
| `order_status` | `orderStatus` | `String` | 否 | 筛选订单状态：ordered=已下单、paid=已付款、received=已收货、settled=已结算、rebate_received=已到账、refunded=已退款、invalid=已失效。不填则查所有状态 |
| `page_no` | `pageNo` | `Integer` | 否 | 页码，从1开始，默认1 |
| `page_size` | `pageSize` | `Integer` | 否 | 每页数量，默认10，最大20 |

**返回规格 (`Response`)**：

| JSON 属性名 | 对应属性 | 类型 | 描述说明 |
| :--- | :--- | :--- | :--- |
| `total` | `total` | `Long` | - |
| `orders` | `orders` | `List<OrderVO>` | - |
| `error` | `error` | `String` | - |


#### ❖ Tool: `cps_recommend_by_scene`

- **工具描述**：根据AIoT设备场景、问题和预算推荐可转链的CPS商品

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `tenant_id` | `tenantId` | `String` | 是 | - |
| `user_id` | `userId` | `Long` | 是 | - |
| `scene_code` | `sceneCode` | `String` | 是 | - |
| `device_type` | `deviceType` | `String` | 否 | - |
| `problem_description` | `problemDescription` | `String` | 否 | - |
| `keywords` | `keywords` | `List<String>` | 是 | - |
| `budget_min` | `budgetMin` | `BigDecimal` | 否 | - |
| `budget_max` | `budgetMax` | `BigDecimal` | 否 | - |
| `platforms` | `platforms` | `List<String>` | 否 | - |
| `sort_by` | `sortBy` | `String` | 否 | best_value/low_price/high_rebate |
| `rebate_owner_type` | `rebateOwnerType` | `String` | 否 | - |

**返回规格 (`Response`)**：

*(返回通用对象或文本说明)*


#### ❖ Tool: `cps_recommend_from_selection_theme`

- **工具描述**：按已发布选品主题返回商品推荐；默认只读，仅显式 generate_link 且有可信登录上下文时转链

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `theme_id` | `themeId` | `Long` | 否 | - |
| `theme_code` | `themeCode` | `String` | 否 | - |
| `limit` | `limit` | `Integer` | 否 | - |
| `generate_link` | `generateLink` | `Boolean` | 否 | 是否生成推广链接。默认 false |

**返回规格 (`Response`)**：

| JSON 属性名 | 对应属性 | 类型 | 描述说明 |
| :--- | :--- | :--- | :--- |
| `status` | `status` | `String` | - |
| `reason` | `reason` | `String` | - |
| `source` | `source` | `String` | - |
| `theme` | `theme` | `Theme` | - |
| `items` | `items` | `List<Item>` | - |


#### ❖ Tool: `cps_search_goods`

- **工具描述**：在联盟平台（淘宝/京东/拼多多/抖音）搜索商品，返回商品列表及价格信息

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `keyword` | `keyword` | `String` | 是 | 商品搜索关键词，例如：iPhone 16 手机壳、耐克运动鞋 |
| `platform_code` | `platformCode` | `String` | 否 | 指定搜索平台编码：taobao=淘宝、jd=京东、pdd=拼多多、douyin=抖音。不传则搜索全平台并聚合结果 |
| `page_size` | `pageSize` | `Integer` | 否 | 最终返回数量，默认10，最大20；全平台搜索会优先覆盖有结果的平台 |
| `price_min` | `priceMin` | `BigDecimal` | 否 | 最低价格（元），可选筛选条件 |
| `price_max` | `priceMax` | `BigDecimal` | 否 | 最高价格（元），可选筛选条件 |
| `vendor_code` | `vendorCode` | `String` | 否 | API供应商编码；指定单平台搜索时可用，不填则使用平台默认供应商 |

**返回规格 (`Response`)**：

| JSON 属性名 | 对应属性 | 类型 | 描述说明 |
| :--- | :--- | :--- | :--- |
| `total` | `total` | `Integer` | - |
| `returned` | `returned` | `Integer` | - |
| `platformCounts` | `platformCounts` | `Map<String, Integer>` | - |
| `goods` | `goods` | `List<GoodsVO>` | - |
| `selectionNote` | `selectionNote` | `String` | - |
| `error` | `error` | `String` | - |


#### ❖ Tool: `cpx_generate_tracking_link`

- **工具描述**：为 CPX 任务生成可信会员归因 tracking link

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `task_id` | `taskId` | `Long` | 是 | - |
| `adzone_id` | `adzoneId` | `String` | 否 | - |
| `channel_code` | `channelCode` | `String` | 否 | - |

**返回规格 (`Response`)**：

| JSON 属性名 | 对应属性 | 类型 | 描述说明 |
| :--- | :--- | :--- | :--- |
| `status` | `status` | `String` | - |
| `reason` | `reason` | `String` | - |
| `trackingId` | `trackingId` | `String` | - |
| `trackingUrl` | `trackingUrl` | `String` | - |


#### ❖ Tool: `cpx_get_task_detail`

- **工具描述**：查询 CPX 任务详情

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `task_id` | `taskId` | `Long` | 是 | - |

**返回规格 (`Response`)**：

| JSON 属性名 | 对应属性 | 类型 | 描述说明 |
| :--- | :--- | :--- | :--- |
| `status` | `status` | `String` | - |
| `reason` | `reason` | `String` | - |
| `task` | `task` | `CpxTaskDO` | - |


#### ❖ Tool: `cpx_list_tasks`

- **工具描述**：查询 CPX 任务大厅，默认 CPS 成交返利任务优先返回

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `keyword` | `keyword` | `String` | 否 | 任务名称、标签或描述关键词 |
| `promotion_method` | `promotionMethod` | `String` | 否 | 推广方式：CPS/CPA/CPL/CPM/CPC/OCPA/OCPC/MIXED |
| `limit` | `limit` | `Integer` | 否 | 返回数量，默认 20，最大 100 |

**返回规格 (`Response`)**：

| JSON 属性名 | 对应属性 | 类型 | 描述说明 |
| :--- | :--- | :--- | :--- |
| `status` | `status` | `String` | - |
| `reason` | `reason` | `String` | - |
| `tasks` | `tasks` | `List<Task>` | - |


#### ❖ Tool: `cpx_query_conversions`

- **工具描述**：查询当前会员的 CPX 转化和奖励状态

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `limit` | `limit` | `Integer` | 否 | - |

**返回规格 (`Response`)**：

| JSON 属性名 | 对应属性 | 类型 | 描述说明 |
| :--- | :--- | :--- | :--- |
| `status` | `status` | `String` | - |
| `reason` | `reason` | `String` | - |
| `conversions` | `conversions` | `List<CpxConversionDO>` | - |


#### ❖ Tool: `cpx_recommend_tasks_by_scene`

- **工具描述**：CPS 业务辅助工具

**入参规格 (`Request`)**：

*(无入参)*

**返回规格 (`Response`)**：

*(返回通用对象或文本说明)*


#### ❖ Tool: `cpx_search_articles`

- **工具描述**：搜索 CPX 资讯、教程、平台对接指南和任务攻略

**入参规格 (`Request`)**：

| JSON 参数名 | 对应属性 | 类型 | 必填 | 描述说明 |
| :--- | :--- | :--- | :---: | :--- |
| `keyword` | `keyword` | `String` | 否 | - |
| `category` | `category` | `String` | 否 | - |
| `promotion_method` | `promotionMethod` | `String` | 否 | - |
| `limit` | `limit` | `Integer` | 否 | - |

**返回规格 (`Response`)**：

| JSON 属性名 | 对应属性 | 类型 | 描述说明 |
| :--- | :--- | :--- | :--- |
| `status` | `status` | `String` | - |
| `reason` | `reason` | `String` | - |
| `articles` | `articles` | `List<CpxArticleDO>` | - |

