# 第 1 章：CPS 管理端接口（Admin API）

> 范围：`backend/qiji-module-cps/qiji-module-cps-biz/.../controller/admin/**` ｜ 覆盖 **32 个 Controller / 209 个接口**
> 全局规范（统一前缀 `/admin-api`、鉴权头、`CommonResult`/`PageResult`、金额单位分、错误码等）见 [总索引 README.md](./README.md)。

## 1.1 商品与选品（商品广场 / 查返利工具箱 / 商品主数据 / 选品主题 / 券池）

### 1.1.1 CpsGoodsSquareController（管理后台 - CPS返利商品广场）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goods/CpsGoodsSquareController.java` ｜ 接口数：**9**

#### 1.1.1.1 获取返利商品广场选品元数据

- **接口名称与用途**：获取返利商品广场选品元数据
- **HTTP 方法与完整路径**：`GET /admin-api/cps/goods-square/meta`
- **源码定位**：`CpsGoodsSquareController#getMeta`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goods/CpsGoodsSquareController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:goods-square:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Query | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `vendorCode` | Query | `String` | 否 | 无 | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGoodsSquareMetaRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGoodsSquareMetaRespVO` | 返回对象 |
| `data.platformCode` | `String` | 平台编码 |
| `data.vendorCode` | `String` | 供应商编码 |
| `data.metaSource` | `String` | 元数据来源 |
| `data.usingVendorMeta` | `Boolean` | 是否使用供应商真实元数据 |
| `data.taobaoSelectionSupported` | `Boolean` | 是否支持淘宝选品模式 |
| `data.capabilityDesc` | `String` | 能力说明 |
| `data.activities` | `List<CpsGoodsSquareMetaItemRespVO>` | 活动入口 |
| `data.activities[].value` | `String` | 选项值 |
| `data.activities[].label` | `String` | 展示名称 |
| `data.activities[].tag` | `String` | 标签 |
| `data.activities[].imageUrl` | `String` | 图片地址 |
| `data.activities[].description` | `String` | 描述 |
| `data.hotKeywords` | `List<CpsGoodsSquareMetaItemRespVO>` | 推荐热词 |
| `data.hotKeywords[].value` | `String` | 选项值 |
| `data.hotKeywords[].label` | `String` | 展示名称 |
| `data.hotKeywords[].tag` | `String` | 标签 |
| `data.hotKeywords[].imageUrl` | `String` | 图片地址 |
| `data.hotKeywords[].description` | `String` | 描述 |
| `data.categories` | `List<CpsGoodsSquareMetaItemRespVO>` | 热门类目 |
| `data.categories[].value` | `String` | 选项值 |
| `data.categories[].label` | `String` | 展示名称 |
| `data.categories[].tag` | `String` | 标签 |
| `data.categories[].imageUrl` | `String` | 图片地址 |
| `data.categories[].description` | `String` | 描述 |
| `data.sortOptions` | `List<CpsGoodsSquareMetaItemRespVO>` | 排序项 |
| `data.sortOptions[].value` | `String` | 选项值 |
| `data.sortOptions[].label` | `String` | 展示名称 |
| `data.sortOptions[].tag` | `String` | 标签 |
| `data.sortOptions[].imageUrl` | `String` | 图片地址 |
| `data.sortOptions[].description` | `String` | 描述 |
| `data.filterOptions` | `List<CpsGoodsSquareMetaItemRespVO>` | 筛选项 |
| `data.filterOptions[].value` | `String` | 选项值 |
| `data.filterOptions[].label` | `String` | 展示名称 |
| `data.filterOptions[].tag` | `String` | 标签 |
| `data.filterOptions[].imageUrl` | `String` | 图片地址 |
| `data.filterOptions[].description` | `String` | 描述 |
| `data.supportsPromotionLink` | `Boolean` | 该供应商是否支持转链能力 |
| `data.supportsImageSearch` | `Boolean` | 该供应商是否支持图片搜商品 |
| `data.supportsVendorRanking` | `Boolean` | 该供应商是否支持真实上游榜单 |
| `data.supportsSuggestions` | `Boolean` | 该供应商是否支持搜索联想词 |
| `data.hotKeywordsSource` | `String` | 热词数据来源 |
| `data.categoriesSource` | `String` | 分类数据来源 |
| `data.usingDefaultHotKeywords` | `Boolean` | 热词是否回退到平台预设默认值 |
| `data.usingDefaultCategories` | `Boolean` | 分类是否回退到平台预设默认值 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/goods-square/meta?platformCode=taobao&vendorCode=dataoke
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "platformCode": "taobao",
    "vendorCode": "dataoke",
    "metaSource": "example",
    "usingVendorMeta": true,
    "taobaoSelectionSupported": true,
    "capabilityDesc": "example",
    "activities": [
      {
        "value": "example",
        "label": "example",
        "tag": "example",
        "imageUrl": "https://s.click.taobao.com/demo123",
        "description": "example"
      }
    ],
    "hotKeywords": [
      {
        "value": "example",
        "label": "example",
        "tag": "example",
        "imageUrl": "https://s.click.taobao.com/demo123",
        "description": "example"
      }
    ],
    "categories": [
      {
        "value": "example",
        "label": "example",
        "tag": "example",
        "imageUrl": "https://s.click.taobao.com/demo123",
        "description": "example"
      }
    ],
    "sortOptions": [
      {
        "value": "example",
        "label": "example",
        "tag": "example",
        "imageUrl": "https://s.click.taobao.com/demo123",
        "description": "example"
      }
    ],
    "filterOptions": [
      {
        "value": "example",
        "label": "example",
        "tag": "example",
        "imageUrl": "https://s.click.taobao.com/demo123",
        "description": "example"
      }
    ],
    "supportsPromotionLink": true,
    "supportsImageSearch": true,
    "supportsVendorRanking": true,
    "supportsSuggestions": true,
    "hotKeywordsSource": "无线蓝牙耳机",
    "categoriesSource": "example",
    "usingDefaultHotKeywords": true
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：商品广场接口用于运营选品、搜索与多平台聚合展示，返回结果仅作运营/推荐快照，**不得直接驱动返利结算、订单归因或资金入账**。

#### 1.1.1.2 获取商品广场热搜词

- **接口名称与用途**：获取商品广场热搜词
- **HTTP 方法与完整路径**：`GET /admin-api/cps/goods-square/hot-keywords`
- **源码定位**：`CpsGoodsSquareController#getHotKeywords`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goods/CpsGoodsSquareController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:goods-square:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Query | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`）；默认值 `taobao` |
| `vendorCode` | Query | `String` | 否 | 无 | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `type` | Query | `Integer` | 否 | 无 | 类型；默认值 `1` |
- **响应体结构表**：统一响应包装 `CommonResult<List<CpsGoodsSquareMetaItemRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpsGoodsSquareMetaItemRespVO>` | 返回列表 |
| `data[].value` | `String` | 选项值 |
| `data[].label` | `String` | 展示名称 |
| `data[].tag` | `String` | 标签 |
| `data[].imageUrl` | `String` | 图片地址 |
| `data[].description` | `String` | 描述 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/goods-square/hot-keywords?platformCode=taobao&vendorCode=dataoke&type=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "value": "example",
      "label": "example",
      "tag": "example",
      "imageUrl": "https://s.click.taobao.com/demo123",
      "description": "example"
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：商品广场接口用于运营选品、搜索与多平台聚合展示，返回结果仅作运营/推荐快照，**不得直接驱动返利结算、订单归因或资金入账**。

#### 1.1.1.3 获取商品广场搜索联想词

- **接口名称与用途**：获取商品广场搜索联想词
- **HTTP 方法与完整路径**：`GET /admin-api/cps/goods-square/suggestions`
- **源码定位**：`CpsGoodsSquareController#suggestKeywords`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goods/CpsGoodsSquareController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:goods-square:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Query | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`）；默认值 `taobao` |
| `vendorCode` | Query | `String` | 否 | 无 | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `keyword` | Query | `String` | 是 | 无 | 业务字段 `keyword` [待补充业务语义] |
| `type` | Query | `Integer` | 否 | 无 | 类型；默认值 `1` |
- **响应体结构表**：统一响应包装 `CommonResult<List<CpsGoodsSquareMetaItemRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpsGoodsSquareMetaItemRespVO>` | 返回列表 |
| `data[].value` | `String` | 选项值 |
| `data[].label` | `String` | 展示名称 |
| `data[].tag` | `String` | 标签 |
| `data[].imageUrl` | `String` | 图片地址 |
| `data[].description` | `String` | 描述 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/goods-square/suggestions?platformCode=taobao&vendorCode=dataoke&keyword=无线蓝牙耳机&type=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "value": "example",
      "label": "example",
      "tag": "example",
      "imageUrl": "https://s.click.taobao.com/demo123",
      "description": "example"
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：商品广场接口用于运营选品、搜索与多平台聚合展示，返回结果仅作运营/推荐快照，**不得直接驱动返利结算、订单归因或资金入账**。

#### 1.1.1.4 获取供应商榜单商品

- **接口名称与用途**：获取供应商榜单商品
- **HTTP 方法与完整路径**：`GET /admin-api/cps/goods-square/vendor-goods`
- **源码定位**：`CpsGoodsSquareController#getVendorGoods`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goods/CpsGoodsSquareController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:goods-square:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `sourceCode` | Query | `String` | 是 | 无 | 业务字段 `sourceCode` [待补充业务语义] |
| `platformCode` | Query | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`）；默认值 `taobao` |
| `vendorCode` | Query | `String` | 否 | 无 | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `pageSize` | Query | `Integer` | 否 | 无 | 每页条数（最大 200；导出可传 -1）；默认值 `20` |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGoodsSquareSearchRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGoodsSquareSearchRespVO` | 返回对象 |
| `data.list` | `List<CpsGoodsSquareGoodsRespVO>` | 商品列表 |
| `data.list[].goodsId` | `String` | 商品ID |
| `data.list[].platformCode` | `String` | 平台编码 |
| `data.list[].vendorCode` | `String` | 供应商编码 |
| `data.list[].title` | `String` | 商品标题 |
| `data.list[].mainPic` | `String` | 商品主图 |
| `data.list[].originalPrice` | `BigDecimal` | 原价 |
| `data.list[].actualPrice` | `BigDecimal` | 券后价 |
| `data.list[].couponPrice` | `BigDecimal` | 优惠券金额 |
| `data.list[].couponConditions` | `BigDecimal` | 优惠券使用门槛 |
| `data.list[].couponTotalNum` | `Long` | 优惠券总量 |
| `data.list[].couponRemainNum` | `Long` | 优惠券剩余数量 |
| `data.list[].couponReceiveNum` | `Long` | 优惠券已领取数量 |
| `data.list[].commissionRate` | `BigDecimal` | 佣金比例 |
| `data.list[].commissionAmount` | `BigDecimal` | 预估佣金 |
| `data.list[].monthSales` | `Long` | 30天销量 |
| `data.list[].shopName` | `String` | 店铺名称 |
| `data.list[].itemLink` | `String` | 商品原始链接 |
| `data.list[].brandName` | `String` | 品牌名称 |
| `data.list[].goodsSign` | `String` | 拼多多 goodsSign |
| `data.list[].source` | `String` | 商品来源 |
| `data.list[].activityTag` | `String` | 活动标签 |
| `data.list[].categoryName` | `String` | 类目名称 |
| `data.list[].couponEndTime` | `String` | 优惠券结束时间 |
| `data.list[].couponStartTime` | `String` | 优惠券开始时间 |
| `data.list[].rankTag` | `String` | 榜单或热销标签 |
| `data.list[].sellingPoint` | `String` | 商品卖点文案 |
| `data.total` | `Long` | 总数；平台不支持时返回当前页数量 |
| `data.nextPageId` | `String` | 下一页游标 |
| `data.pageNo` | `Integer` | 页码 |
| `data.pageSize` | `Integer` | 每页大小 |
| `data.requestedVendorCode` | `String` | 请求的供应商编码（空表示自动路由） |
| `data.actualVendorCode` | `String` | 实际执行并返回结果的供应商编码 |
| `data.routeMode` | `String` | 路由模式：STRICT / AUTO / LOCAL_THEME |
| `data.fallbackUsed` | `Boolean` | 是否发生备用供应商回退 |
| `data.fallbackReason` | `String` | 回退或降级原因 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/goods-square/vendor-goods?sourceCode=DEMO_CODE&platformCode=taobao&vendorCode=dataoke&pageSize=10
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "list": [
      {
        "goodsId": "example",
        "platformCode": "taobao",
        "vendorCode": "dataoke",
        "title": "示例名称",
        "mainPic": "example",
        "originalPrice": 19.9,
        "actualPrice": 19.9,
        "couponPrice": 19.9,
        "couponConditions": 19.9,
        "couponTotalNum": 100,
        "couponRemainNum": 100,
        "couponReceiveNum": 100,
        "commissionRate": 0.15,
        "commissionAmount": 19.9,
        "monthSales": 100,
        "shopName": "示例名称",
        "itemLink": "https://s.click.taobao.com/demo123",
        "brandName": "示例名称"
      }
    ],
    "total": 100,
    "nextPageId": "example",
    "pageNo": 1,
    "pageSize": 10,
    "requestedVendorCode": "dataoke",
    "actualVendorCode": "dataoke",
    "routeMode": "example",
    "fallbackUsed": true,
    "fallbackReason": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：商品广场接口用于运营选品、搜索与多平台聚合展示，返回结果仅作运营/推荐快照，**不得直接驱动返利结算、订单归因或资金入账**。

#### 1.1.1.5 获取选品库主题商品

- **接口名称与用途**：获取选品库主题商品
- **HTTP 方法与完整路径**：`GET /admin-api/cps/goods-square/selection-theme-goods`
- **源码定位**：`CpsGoodsSquareController#getSelectionThemeGoods`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goods/CpsGoodsSquareController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:goods-square:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `themeCode` | Query | `String` | 否 | 无 | 业务字段 `themeCode` [待补充业务语义] |
| `keyword` | Query | `String` | 否 | 无 | 关键词 |
| `searchMode` | Query | `String` | 否 | 无 | 搜索模式（keyword/dataoke_image） |
| `searchField` | Query | `String` | 否 | 无 | 搜索字段模式（title/title_content/goods_id） |
| `imageBase64` | Query | `String` | 否 | 无 | 图片 BASE64，支持 data:image 前缀 |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `vendorCode` | Query | `String` | 否 | 无 | 供应商编码 |
| `pageNo` | Query | `Integer` | 否 | @Min(value = 1, message = "页码最小值为 1") | 页码；默认 `1` |
| `pageSize` | Query | `Integer` | 否 | @Min(value = 1, message = "每页大小最小值为 1"), @Max(value = 100, message = "每页大小最大值为 100") | 每页大小；默认 `20` |
| `priceLowerLimit` | Query | `BigDecimal` | 否 | 无 | 最低券后价 |
| `priceUpperLimit` | Query | `BigDecimal` | 否 | 无 | 最高券后价 |
| `sortType` | Query | `Integer` | 否 | 无 | 排序方式（0综合 1销量 2价格升序 3价格降序 4佣金比例） |
| `hasCoupon` | Query | `Integer` | 否 | 无 | 是否只返回有券商品（1是 0全部） |
| `channelCode` | Query | `String` | 否 | 无 | 选品频道编码 |
| `categoryId` | Query | `String` | 否 | 无 | 供应商类目ID |
| `minCommissionRate` | Query | `BigDecimal` | 否 | 无 | 最低佣金比例 |
| `minCommissionAmount` | Query | `BigDecimal` | 否 | 无 | 最低预估佣金 |
| `minMonthSales` | Query | `Long` | 否 | 无 | 最低月销量 |
| `couponAmountMin` | Query | `BigDecimal` | 否 | 无 | 最低优惠券金额 |
| `couponPriceUpperLimit` | Query | `BigDecimal` | 否 | 无 | 最高优惠券金额 |
| `hotRankMin` | Query | `Long` | 否 | 无 | 最低热销排名 |
| `couponExpireDays` | Query | `Integer` | 否 | 无 | 券到期天数上限 |
| `tmallOnly` | Query | `Boolean` | 否 | 无 | 是否只看天猫 |
| `brandOnly` | Query | `Boolean` | 否 | 无 | 是否只看品牌 |
| `haitaoOnly` | Query | `Boolean` | 否 | 无 | 是否只看海淘 |
| `goldSellerOnly` | Query | `Boolean` | 否 | 无 | 是否只看金牌卖家 |
| `tchaoshiOnly` | Query | `Boolean` | 否 | 无 | 是否只看天猫超市 |
| `juhuasuanOnly` | Query | `Boolean` | 否 | 无 | 是否只看聚划算 |
| `taoqianggouOnly` | Query | `Boolean` | 否 | 无 | 是否只看淘抢购 |
| `inspectedGoodsOnly` | Query | `Boolean` | 否 | 无 | 是否只看验货商品 |
| `freeshipRemoteDistrict` | Query | `Boolean` | 否 | 无 | 是否偏远地区包邮 |
| `shopType` | Query | `String` | 否 | 无 | 店铺类型 |
| `goodsPerformance` | Query | `String` | 否 | 无 | 商品表现筛选：hot/daily/two_hours/coupon/new |
| `commercialOnly` | Query | `Boolean` | 否 | 无 | 是否只看商单 |
| `preSaleOnly` | Query | `Boolean` | 否 | 无 | 是否只看预告 |
| `activityTag` | Query | `String` | 否 | 无 | 活动标签 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGoodsSquareSearchRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGoodsSquareSearchRespVO` | 返回对象 |
| `data.list` | `List<CpsGoodsSquareGoodsRespVO>` | 商品列表 |
| `data.list[].goodsId` | `String` | 商品ID |
| `data.list[].platformCode` | `String` | 平台编码 |
| `data.list[].vendorCode` | `String` | 供应商编码 |
| `data.list[].title` | `String` | 商品标题 |
| `data.list[].mainPic` | `String` | 商品主图 |
| `data.list[].originalPrice` | `BigDecimal` | 原价 |
| `data.list[].actualPrice` | `BigDecimal` | 券后价 |
| `data.list[].couponPrice` | `BigDecimal` | 优惠券金额 |
| `data.list[].couponConditions` | `BigDecimal` | 优惠券使用门槛 |
| `data.list[].couponTotalNum` | `Long` | 优惠券总量 |
| `data.list[].couponRemainNum` | `Long` | 优惠券剩余数量 |
| `data.list[].couponReceiveNum` | `Long` | 优惠券已领取数量 |
| `data.list[].commissionRate` | `BigDecimal` | 佣金比例 |
| `data.list[].commissionAmount` | `BigDecimal` | 预估佣金 |
| `data.list[].monthSales` | `Long` | 30天销量 |
| `data.list[].shopName` | `String` | 店铺名称 |
| `data.list[].itemLink` | `String` | 商品原始链接 |
| `data.list[].brandName` | `String` | 品牌名称 |
| `data.list[].goodsSign` | `String` | 拼多多 goodsSign |
| `data.list[].source` | `String` | 商品来源 |
| `data.list[].activityTag` | `String` | 活动标签 |
| `data.list[].categoryName` | `String` | 类目名称 |
| `data.list[].couponEndTime` | `String` | 优惠券结束时间 |
| `data.list[].couponStartTime` | `String` | 优惠券开始时间 |
| `data.list[].rankTag` | `String` | 榜单或热销标签 |
| `data.list[].sellingPoint` | `String` | 商品卖点文案 |
| `data.total` | `Long` | 总数；平台不支持时返回当前页数量 |
| `data.nextPageId` | `String` | 下一页游标 |
| `data.pageNo` | `Integer` | 页码 |
| `data.pageSize` | `Integer` | 每页大小 |
| `data.requestedVendorCode` | `String` | 请求的供应商编码（空表示自动路由） |
| `data.actualVendorCode` | `String` | 实际执行并返回结果的供应商编码 |
| `data.routeMode` | `String` | 路由模式：STRICT / AUTO / LOCAL_THEME |
| `data.fallbackUsed` | `Boolean` | 是否发生备用供应商回退 |
| `data.fallbackReason` | `String` | 回退或降级原因 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/goods-square/selection-theme-goods?themeCode=DEMO_CODE&keyword=今日精选&searchMode=example&searchField=example&imageBase64=example&platformCode=taobao&vendorCode=haodanku
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "list": [
      {
        "goodsId": "example",
        "platformCode": "taobao",
        "vendorCode": "dataoke",
        "title": "示例名称",
        "mainPic": "example",
        "originalPrice": 19.9,
        "actualPrice": 19.9,
        "couponPrice": 19.9,
        "couponConditions": 19.9,
        "couponTotalNum": 100,
        "couponRemainNum": 100,
        "couponReceiveNum": 100,
        "commissionRate": 0.15,
        "commissionAmount": 19.9,
        "monthSales": 100,
        "shopName": "示例名称",
        "itemLink": "https://s.click.taobao.com/demo123",
        "brandName": "示例名称"
      }
    ],
    "total": 100,
    "nextPageId": "example",
    "pageNo": 1,
    "pageSize": 10,
    "requestedVendorCode": "dataoke",
    "actualVendorCode": "dataoke",
    "routeMode": "example",
    "fallbackUsed": true,
    "fallbackReason": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：商品广场接口用于运营选品、搜索与多平台聚合展示，返回结果仅作运营/推荐快照，**不得直接驱动返利结算、订单归因或资金入账**。

#### 1.1.1.6 搜索返利商品广场

- **接口名称与用途**：搜索返利商品广场
- **HTTP 方法与完整路径**：`GET /admin-api/cps/goods-square/search`
- **源码定位**：`CpsGoodsSquareController#searchGoods`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goods/CpsGoodsSquareController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:goods-square:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `keyword` | Query | `String` | 否 | 无 | 关键词 |
| `searchMode` | Query | `String` | 否 | 无 | 搜索模式（keyword/dataoke_image） |
| `searchField` | Query | `String` | 否 | 无 | 搜索字段模式（title/title_content/goods_id） |
| `imageBase64` | Query | `String` | 否 | 无 | 图片 BASE64，支持 data:image 前缀 |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `vendorCode` | Query | `String` | 否 | 无 | 供应商编码 |
| `pageNo` | Query | `Integer` | 否 | @Min(value = 1, message = "页码最小值为 1") | 页码；默认 `1` |
| `pageSize` | Query | `Integer` | 否 | @Min(value = 1, message = "每页大小最小值为 1"), @Max(value = 100, message = "每页大小最大值为 100") | 每页大小；默认 `20` |
| `priceLowerLimit` | Query | `BigDecimal` | 否 | 无 | 最低券后价 |
| `priceUpperLimit` | Query | `BigDecimal` | 否 | 无 | 最高券后价 |
| `sortType` | Query | `Integer` | 否 | 无 | 排序方式（0综合 1销量 2价格升序 3价格降序 4佣金比例） |
| `hasCoupon` | Query | `Integer` | 否 | 无 | 是否只返回有券商品（1是 0全部） |
| `channelCode` | Query | `String` | 否 | 无 | 选品频道编码 |
| `categoryId` | Query | `String` | 否 | 无 | 供应商类目ID |
| `minCommissionRate` | Query | `BigDecimal` | 否 | 无 | 最低佣金比例 |
| `minCommissionAmount` | Query | `BigDecimal` | 否 | 无 | 最低预估佣金 |
| `minMonthSales` | Query | `Long` | 否 | 无 | 最低月销量 |
| `couponAmountMin` | Query | `BigDecimal` | 否 | 无 | 最低优惠券金额 |
| `couponPriceUpperLimit` | Query | `BigDecimal` | 否 | 无 | 最高优惠券金额 |
| `hotRankMin` | Query | `Long` | 否 | 无 | 最低热销排名 |
| `couponExpireDays` | Query | `Integer` | 否 | 无 | 券到期天数上限 |
| `tmallOnly` | Query | `Boolean` | 否 | 无 | 是否只看天猫 |
| `brandOnly` | Query | `Boolean` | 否 | 无 | 是否只看品牌 |
| `haitaoOnly` | Query | `Boolean` | 否 | 无 | 是否只看海淘 |
| `goldSellerOnly` | Query | `Boolean` | 否 | 无 | 是否只看金牌卖家 |
| `tchaoshiOnly` | Query | `Boolean` | 否 | 无 | 是否只看天猫超市 |
| `juhuasuanOnly` | Query | `Boolean` | 否 | 无 | 是否只看聚划算 |
| `taoqianggouOnly` | Query | `Boolean` | 否 | 无 | 是否只看淘抢购 |
| `inspectedGoodsOnly` | Query | `Boolean` | 否 | 无 | 是否只看验货商品 |
| `freeshipRemoteDistrict` | Query | `Boolean` | 否 | 无 | 是否偏远地区包邮 |
| `shopType` | Query | `String` | 否 | 无 | 店铺类型 |
| `goodsPerformance` | Query | `String` | 否 | 无 | 商品表现筛选：hot/daily/two_hours/coupon/new |
| `commercialOnly` | Query | `Boolean` | 否 | 无 | 是否只看商单 |
| `preSaleOnly` | Query | `Boolean` | 否 | 无 | 是否只看预告 |
| `activityTag` | Query | `String` | 否 | 无 | 活动标签 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGoodsSquareSearchRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGoodsSquareSearchRespVO` | 返回对象 |
| `data.list` | `List<CpsGoodsSquareGoodsRespVO>` | 商品列表 |
| `data.list[].goodsId` | `String` | 商品ID |
| `data.list[].platformCode` | `String` | 平台编码 |
| `data.list[].vendorCode` | `String` | 供应商编码 |
| `data.list[].title` | `String` | 商品标题 |
| `data.list[].mainPic` | `String` | 商品主图 |
| `data.list[].originalPrice` | `BigDecimal` | 原价 |
| `data.list[].actualPrice` | `BigDecimal` | 券后价 |
| `data.list[].couponPrice` | `BigDecimal` | 优惠券金额 |
| `data.list[].couponConditions` | `BigDecimal` | 优惠券使用门槛 |
| `data.list[].couponTotalNum` | `Long` | 优惠券总量 |
| `data.list[].couponRemainNum` | `Long` | 优惠券剩余数量 |
| `data.list[].couponReceiveNum` | `Long` | 优惠券已领取数量 |
| `data.list[].commissionRate` | `BigDecimal` | 佣金比例 |
| `data.list[].commissionAmount` | `BigDecimal` | 预估佣金 |
| `data.list[].monthSales` | `Long` | 30天销量 |
| `data.list[].shopName` | `String` | 店铺名称 |
| `data.list[].itemLink` | `String` | 商品原始链接 |
| `data.list[].brandName` | `String` | 品牌名称 |
| `data.list[].goodsSign` | `String` | 拼多多 goodsSign |
| `data.list[].source` | `String` | 商品来源 |
| `data.list[].activityTag` | `String` | 活动标签 |
| `data.list[].categoryName` | `String` | 类目名称 |
| `data.list[].couponEndTime` | `String` | 优惠券结束时间 |
| `data.list[].couponStartTime` | `String` | 优惠券开始时间 |
| `data.list[].rankTag` | `String` | 榜单或热销标签 |
| `data.list[].sellingPoint` | `String` | 商品卖点文案 |
| `data.total` | `Long` | 总数；平台不支持时返回当前页数量 |
| `data.nextPageId` | `String` | 下一页游标 |
| `data.pageNo` | `Integer` | 页码 |
| `data.pageSize` | `Integer` | 每页大小 |
| `data.requestedVendorCode` | `String` | 请求的供应商编码（空表示自动路由） |
| `data.actualVendorCode` | `String` | 实际执行并返回结果的供应商编码 |
| `data.routeMode` | `String` | 路由模式：STRICT / AUTO / LOCAL_THEME |
| `data.fallbackUsed` | `Boolean` | 是否发生备用供应商回退 |
| `data.fallbackReason` | `String` | 回退或降级原因 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/goods-square/search?keyword=今日精选&searchMode=example&searchField=example&imageBase64=example&platformCode=taobao&vendorCode=haodanku
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "list": [
      {
        "goodsId": "example",
        "platformCode": "taobao",
        "vendorCode": "dataoke",
        "title": "示例名称",
        "mainPic": "example",
        "originalPrice": 19.9,
        "actualPrice": 19.9,
        "couponPrice": 19.9,
        "couponConditions": 19.9,
        "couponTotalNum": 100,
        "couponRemainNum": 100,
        "couponReceiveNum": 100,
        "commissionRate": 0.15,
        "commissionAmount": 19.9,
        "monthSales": 100,
        "shopName": "示例名称",
        "itemLink": "https://s.click.taobao.com/demo123",
        "brandName": "示例名称"
      }
    ],
    "total": 100,
    "nextPageId": "example",
    "pageNo": 1,
    "pageSize": 10,
    "requestedVendorCode": "dataoke",
    "actualVendorCode": "dataoke",
    "routeMode": "example",
    "fallbackUsed": true,
    "fallbackReason": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：商品广场接口用于运营选品、搜索与多平台聚合展示，返回结果仅作运营/推荐快照，**不得直接驱动返利结算、订单归因或资金入账**。

#### 1.1.1.7 图片搜商品

- **接口名称与用途**：图片搜商品
- **HTTP 方法与完整路径**：`POST /admin-api/cps/goods-square/search-by-image`
- **源码定位**：`CpsGoodsSquareController#searchByImage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goods/CpsGoodsSquareController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:goods-square:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `keyword` | Body | `String` | 否 | 无 | 关键词 |
| `searchMode` | Body | `String` | 否 | 无 | 搜索模式（keyword/dataoke_image） |
| `searchField` | Body | `String` | 否 | 无 | 搜索字段模式（title/title_content/goods_id） |
| `imageBase64` | Body | `String` | 否 | 无 | 图片 BASE64，支持 data:image 前缀 |
| `platformCode` | Body | `String` | 否 | 无 | 平台编码 |
| `vendorCode` | Body | `String` | 否 | 无 | 供应商编码 |
| `pageNo` | Body | `Integer` | 否 | @Min(value = 1, message = "页码最小值为 1") | 页码；默认 `1` |
| `pageSize` | Body | `Integer` | 否 | @Min(value = 1, message = "每页大小最小值为 1"), @Max(value = 100, message = "每页大小最大值为 100") | 每页大小；默认 `20` |
| `priceLowerLimit` | Body | `BigDecimal` | 否 | 无 | 最低券后价 |
| `priceUpperLimit` | Body | `BigDecimal` | 否 | 无 | 最高券后价 |
| `sortType` | Body | `Integer` | 否 | 无 | 排序方式（0综合 1销量 2价格升序 3价格降序 4佣金比例） |
| `hasCoupon` | Body | `Integer` | 否 | 无 | 是否只返回有券商品（1是 0全部） |
| `channelCode` | Body | `String` | 否 | 无 | 选品频道编码 |
| `categoryId` | Body | `String` | 否 | 无 | 供应商类目ID |
| `minCommissionRate` | Body | `BigDecimal` | 否 | 无 | 最低佣金比例 |
| `minCommissionAmount` | Body | `BigDecimal` | 否 | 无 | 最低预估佣金 |
| `minMonthSales` | Body | `Long` | 否 | 无 | 最低月销量 |
| `couponAmountMin` | Body | `BigDecimal` | 否 | 无 | 最低优惠券金额 |
| `couponPriceUpperLimit` | Body | `BigDecimal` | 否 | 无 | 最高优惠券金额 |
| `hotRankMin` | Body | `Long` | 否 | 无 | 最低热销排名 |
| `couponExpireDays` | Body | `Integer` | 否 | 无 | 券到期天数上限 |
| `tmallOnly` | Body | `Boolean` | 否 | 无 | 是否只看天猫 |
| `brandOnly` | Body | `Boolean` | 否 | 无 | 是否只看品牌 |
| `haitaoOnly` | Body | `Boolean` | 否 | 无 | 是否只看海淘 |
| `goldSellerOnly` | Body | `Boolean` | 否 | 无 | 是否只看金牌卖家 |
| `tchaoshiOnly` | Body | `Boolean` | 否 | 无 | 是否只看天猫超市 |
| `juhuasuanOnly` | Body | `Boolean` | 否 | 无 | 是否只看聚划算 |
| `taoqianggouOnly` | Body | `Boolean` | 否 | 无 | 是否只看淘抢购 |
| `inspectedGoodsOnly` | Body | `Boolean` | 否 | 无 | 是否只看验货商品 |
| `freeshipRemoteDistrict` | Body | `Boolean` | 否 | 无 | 是否偏远地区包邮 |
| `shopType` | Body | `String` | 否 | 无 | 店铺类型 |
| `goodsPerformance` | Body | `String` | 否 | 无 | 商品表现筛选：hot/daily/two_hours/coupon/new |
| `commercialOnly` | Body | `Boolean` | 否 | 无 | 是否只看商单 |
| `preSaleOnly` | Body | `Boolean` | 否 | 无 | 是否只看预告 |
| `activityTag` | Body | `String` | 否 | 无 | 活动标签 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGoodsSquareSearchRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGoodsSquareSearchRespVO` | 返回对象 |
| `data.list` | `List<CpsGoodsSquareGoodsRespVO>` | 商品列表 |
| `data.list[].goodsId` | `String` | 商品ID |
| `data.list[].platformCode` | `String` | 平台编码 |
| `data.list[].vendorCode` | `String` | 供应商编码 |
| `data.list[].title` | `String` | 商品标题 |
| `data.list[].mainPic` | `String` | 商品主图 |
| `data.list[].originalPrice` | `BigDecimal` | 原价 |
| `data.list[].actualPrice` | `BigDecimal` | 券后价 |
| `data.list[].couponPrice` | `BigDecimal` | 优惠券金额 |
| `data.list[].couponConditions` | `BigDecimal` | 优惠券使用门槛 |
| `data.list[].couponTotalNum` | `Long` | 优惠券总量 |
| `data.list[].couponRemainNum` | `Long` | 优惠券剩余数量 |
| `data.list[].couponReceiveNum` | `Long` | 优惠券已领取数量 |
| `data.list[].commissionRate` | `BigDecimal` | 佣金比例 |
| `data.list[].commissionAmount` | `BigDecimal` | 预估佣金 |
| `data.list[].monthSales` | `Long` | 30天销量 |
| `data.list[].shopName` | `String` | 店铺名称 |
| `data.list[].itemLink` | `String` | 商品原始链接 |
| `data.list[].brandName` | `String` | 品牌名称 |
| `data.list[].goodsSign` | `String` | 拼多多 goodsSign |
| `data.list[].source` | `String` | 商品来源 |
| `data.list[].activityTag` | `String` | 活动标签 |
| `data.list[].categoryName` | `String` | 类目名称 |
| `data.list[].couponEndTime` | `String` | 优惠券结束时间 |
| `data.list[].couponStartTime` | `String` | 优惠券开始时间 |
| `data.list[].rankTag` | `String` | 榜单或热销标签 |
| `data.list[].sellingPoint` | `String` | 商品卖点文案 |
| `data.total` | `Long` | 总数；平台不支持时返回当前页数量 |
| `data.nextPageId` | `String` | 下一页游标 |
| `data.pageNo` | `Integer` | 页码 |
| `data.pageSize` | `Integer` | 每页大小 |
| `data.requestedVendorCode` | `String` | 请求的供应商编码（空表示自动路由） |
| `data.actualVendorCode` | `String` | 实际执行并返回结果的供应商编码 |
| `data.routeMode` | `String` | 路由模式：STRICT / AUTO / LOCAL_THEME |
| `data.fallbackUsed` | `Boolean` | 是否发生备用供应商回退 |
| `data.fallbackReason` | `String` | 回退或降级原因 |
- **请求 / 响应 JSON 示例**：

```json
{
  "keyword": "今日精选",
  "searchMode": "example",
  "searchField": "example",
  "imageBase64": "example",
  "platformCode": "taobao",
  "vendorCode": "haodanku",
  "pageNo": 1,
  "pageSize": 20,
  "priceLowerLimit": 19.9,
  "priceUpperLimit": 19.9,
  "sortType": 1,
  "hasCoupon": 1,
  "channelCode": "hot",
  "categoryId": "10",
  "minCommissionRate": 0.15,
  "minCommissionAmount": 19.9,
  "minMonthSales": 100,
  "couponAmountMin": 19.9
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "list": [
      {
        "goodsId": "example",
        "platformCode": "taobao",
        "vendorCode": "dataoke",
        "title": "示例名称",
        "mainPic": "example",
        "originalPrice": 19.9,
        "actualPrice": 19.9,
        "couponPrice": 19.9,
        "couponConditions": 19.9,
        "couponTotalNum": 100,
        "couponRemainNum": 100,
        "couponReceiveNum": 100,
        "commissionRate": 0.15,
        "commissionAmount": 19.9,
        "monthSales": 100,
        "shopName": "示例名称",
        "itemLink": "https://s.click.taobao.com/demo123",
        "brandName": "示例名称"
      }
    ],
    "total": 100,
    "nextPageId": "example",
    "pageNo": 1,
    "pageSize": 10,
    "requestedVendorCode": "dataoke",
    "actualVendorCode": "dataoke",
    "routeMode": "example",
    "fallbackUsed": true,
    "fallbackReason": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：商品广场接口用于运营选品、搜索与多平台聚合展示，返回结果仅作运营/推荐快照，**不得直接驱动返利结算、订单归因或资金入账**。

#### 1.1.1.8 生成商品推广链接

- **接口名称与用途**：生成商品推广链接
- **HTTP 方法与完整路径**：`POST /admin-api/cps/goods-square/link`
- **源码定位**：`CpsGoodsSquareController#generateLink`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goods/CpsGoodsSquareController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:goods-square:link')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `goodsId` | Body | `String` | 是 | @NotBlank(商品ID不能为空) | 商品ID |
| `goodsSign` | Body | `String` | 否 | 无 | 拼多多 goodsSign |
| `memberId` | Body | `Long` | 否 | 无 | 兼容字段，禁止请求指定会员身份 |
| `adzoneId` | Body | `String` | 否 | 无 | 推广位ID |
| `vendorCode` | Body | `String` | 否 | 无 | 供应商编码 |
| `title` | Body | `String` | 否 | 无 | 商品标题 |
| `originalContent` | Body | `String` | 否 | 无 | 原始链接或口令 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGoodsSquareLinkRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGoodsSquareLinkRespVO` | 返回对象 |
| `data.linkStatus` | `String` | 转链状态 SUCCESS/FAILED |
| `data.linkMessage` | `String` | 转链消息 |
| `data.transferRecordId` | `Long` | 转链记录ID |
| `data.adzoneId` | `String` | 实际推广位ID |
| `data.shortUrl` | `String` | 推广短链 |
| `data.longUrl` | `String` | 推广长链 |
| `data.tpwd` | `String` | 淘口令 |
| `data.mobileUrl` | `String` | 移动端链接 |
| `data.actualPrice` | `BigDecimal` | 券后价 |
| `data.commissionRate` | `BigDecimal` | 佣金比例 |
| `data.commissionAmount` | `BigDecimal` | 预估佣金 |
| `data.couponInfo` | `String` | 优惠券信息 |
| `data.promotionContent` | `String` | 可复制推广内容 |
| `data.requestedVendorCode` | `String` | 请求的供应商编码 |
| `data.actualVendorCode` | `String` | 实际执行转链的供应商编码 |
| `data.routeMode` | `String` | 路由模式：STRICT / AUTO |
| `data.fallbackUsed` | `Boolean` | 是否发生备用供应商回退 |
| `data.fallbackReason` | `String` | 回退原因 |
| `data.attributedMemberId` | `Long` | 实际归因会员ID（来自租户默认归因会员配置） |
| `data.attributedMemberNickname` | `String` | 实际归因会员昵称 |
- **请求 / 响应 JSON 示例**：

```json
{
  "platformCode": "taobao",
  "goodsId": "example",
  "goodsSign": "example",
  "memberId": 1001,
  "adzoneId": "example",
  "vendorCode": "dataoke",
  "title": "示例名称",
  "originalContent": "帮我找一款 200 元以内高返利无线耳机"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "linkStatus": "https://s.click.taobao.com/demo123",
    "linkMessage": "https://s.click.taobao.com/demo123",
    "transferRecordId": 1001,
    "adzoneId": "example",
    "shortUrl": "https://s.click.taobao.com/demo123",
    "longUrl": "https://s.click.taobao.com/demo123",
    "tpwd": "example",
    "mobileUrl": "https://s.click.taobao.com/demo123",
    "actualPrice": 19.9,
    "commissionRate": 0.15,
    "commissionAmount": 19.9,
    "couponInfo": "example",
    "promotionContent": "帮我找一款 200 元以内高返利无线耳机",
    "requestedVendorCode": "dataoke",
    "actualVendorCode": "dataoke",
    "routeMode": "example",
    "fallbackUsed": true,
    "fallbackReason": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：商品广场接口用于运营选品、搜索与多平台聚合展示，返回结果仅作运营/推荐快照，**不得直接驱动返利结算、订单归因或资金入账**。

#### 1.1.1.9 获取商品价格趋势

- **接口名称与用途**：获取商品价格趋势
- **HTTP 方法与完整路径**：`GET /admin-api/cps/goods-square/price-trend`
- **源码定位**：`CpsGoodsSquareController#getPriceTrend`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goods/CpsGoodsSquareController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:goods-square:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `selectionItemId` | Query | `Long` | 否 | 无 | 关联对象编号 `selectionItemId` [待补充业务语义] |
| `platformCode` | Query | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `goodsId` | Query | `String` | 否 | 无 | 平台商品编号 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGoodsPriceTrendRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGoodsPriceTrendRespVO` | 返回对象 |
| `data.trackStatus` | `Integer` | 价格跟踪状态：0未开启 1已开启 |
| `data.selectionItemId` | `Long` | 选品库商品快照ID |
| `data.goodsId` | `String` | 商品ID |
| `data.platformCode` | `String` | 平台编码 |
| `data.vendorCode` | `String` | 供应商编码 |
| `data.title` | `String` | 商品标题 |
| `data.currentPrice` | `BigDecimal` | 当前券后价（元） |
| `data.originalPrice` | `BigDecimal` | 当前原价（元） |
| `data.couponPrice` | `BigDecimal` | 当前优惠券（元） |
| `data.minPrice` | `BigDecimal` | 历史最低券后价（元） |
| `data.maxPrice` | `BigDecimal` | 历史最高券后价（元） |
| `data.avgPrice` | `BigDecimal` | 历史平均券后价（元） |
| `data.priceChange` | `BigDecimal` | 价格变动金额（元，最新相较最初；负为降价，正为涨价） |
| `data.lastTrackTime` | `LocalDateTime` | 最近一次价格跟踪抓取时间 |
| `data.historyList` | `List<CpsGoodsPricePointVO>` | 价格趋势走势数据序列 |
| `data.historyList[].id` | `Long` | 快照ID |
| `data.historyList[].snapshotTime` | `LocalDateTime` | 快照时间 |
| `data.historyList[].endTime` | `LocalDateTime` | 价格维持截止时间（若价格未变动则顺延） |
| `data.historyList[].actualPrice` | `BigDecimal` | 券后价（元） |
| `data.historyList[].originalPrice` | `BigDecimal` | 原价（元） |
| `data.historyList[].couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `data.historyList[].commissionRate` | `BigDecimal` | 佣金率（%） |
| `data.historyList[].commissionAmount` | `BigDecimal` | 预估佣金（元） |
| `data.historyList[].monthSales` | `Long` | 近30天销量 |
| `data.historyList[].shopName` | `String` | 店铺名称 |
| `data.historyList[].activityTag` | `String` | 活动标签 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/goods-square/price-trend?selectionItemId=1001&platformCode=taobao&goodsId=example
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "trackStatus": 1,
    "selectionItemId": 1024,
    "goodsId": "654321",
    "platformCode": "taobao",
    "vendorCode": "dataoke",
    "title": "示例名称",
    "currentPrice": 29.9,
    "originalPrice": 59.9,
    "couponPrice": 30.0,
    "minPrice": 24.9,
    "maxPrice": 39.9,
    "avgPrice": 31.5,
    "priceChange": -5.0,
    "lastTrackTime": 1764576000000,
    "historyList": [
      {
        "id": 100,
        "snapshotTime": 1764576000000,
        "endTime": 1764576000000,
        "actualPrice": 29.9,
        "originalPrice": 59.9,
        "couponPrice": 30.0,
        "commissionRate": 20.5,
        "commissionAmount": 6.13,
        "monthSales": 15000,
        "shopName": "旗舰店",
        "activityTag": "聚划算"
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：商品广场接口用于运营选品、搜索与多平台聚合展示，返回结果仅作运营/推荐快照，**不得直接驱动返利结算、订单归因或资金入账**。

### 1.1.2 CpsGoodsRebateQueryController（管理后台 - CPS商品返利查询）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goods/CpsGoodsRebateQueryController.java` ｜ 接口数：**6**

#### 1.1.2.1 查询商品返利并生成推广内容

- **接口名称与用途**：查询商品返利并生成推广内容
- **HTTP 方法与完整路径**：`POST /admin-api/cps/goods/rebate-query`
- **源码定位**：`CpsGoodsRebateQueryController#queryRebate`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goods/CpsGoodsRebateQueryController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:goods-rebate-query:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `originalContent` | Body | `String` | 是 | @NotBlank(原始内容不能为空) | 原始商品链接、商品ID或口令 |
| `memberId` | Body | `Long` | 否 | 无 | 兼容字段，禁止请求指定会员身份 |
| `vendorCode` | Body | `String` | 否 | 无 | API供应商编码，不传则使用平台默认供应商 |
| `adzoneId` | Body | `String` | 否 | 无 | 推广位ID，不传则使用平台默认推广位 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGoodsRebateQueryRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGoodsRebateQueryRespVO` | 返回对象 |
| `data.parseStatus` | `String` | 解析状态：SUCCESS/PARSE_FAILED/LINK_FAILED |
| `data.parseMessage` | `String` | 解析或转链提示 |
| `data.goods` | `Goods` | 商品信息 |
| `data.goods.platformCode` | `String` | 平台编码 |
| `data.goods.goodsId` | `String` | 商品ID |
| `data.goods.goodsSign` | `String` | 商品goodsSign |
| `data.goods.itemLink` | `String` | 商品原始链接 |
| `data.goods.title` | `String` | 商品标题 |
| `data.goods.mainPic` | `String` | 商品主图 |
| `data.goods.shopName` | `String` | 店铺名称 |
| `data.goods.actualPrice` | `BigDecimal` | 券后价 |
| `data.goods.couponInfo` | `String` | 优惠券信息 |
| `data.rebate` | `Rebate` | 返利信息 |
| `data.rebate.commissionRate` | `BigDecimal` | 佣金比例 |
| `data.rebate.commissionAmount` | `BigDecimal` | 预估佣金 |
| `data.rebate.estimateRebateAmount` | `BigDecimal` | 会员预估返利金额 |
| `data.rebate.usedAdzoneId` | `String` | 实际使用推广位ID |
| `data.rebate.usedVendorCode` | `String` | 实际使用API供应商编码 |
| `data.rebate.attributedMemberId` | `Long` | 实际归因会员ID（来自租户默认归因会员配置） |
| `data.rebate.attributedMemberNickname` | `String` | 实际归因会员昵称 |
| `data.links` | `Links` | 可复制链接信息 |
| `data.links.shortUrl` | `String` | 推广短链接 |
| `data.links.longUrl` | `String` | 推广长链接 |
| `data.links.tpwd` | `String` | 淘口令 |
| `data.links.mobileUrl` | `String` | 移动端链接 |
| `data.transferRecordId` | `Long` | 转链记录ID |
- **请求 / 响应 JSON 示例**：

```json
{
  "platformCode": "taobao",
  "originalContent": "帮我找一款 200 元以内高返利无线耳机",
  "memberId": 1001,
  "vendorCode": "dataoke",
  "adzoneId": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "parseStatus": "SUCCESS",
    "parseMessage": "example",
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
    "transferRecordId": 1001
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：查返利与批量转链工具箱接口；批量转链底层委托 `CpsGoodsRebateQueryService.queryRebate()` 执行，涉及风控拦截（`RISK_TRANSFER_BLOCKED`）与转链记录留痕。

#### 1.1.2.2 解析商品链接、商品ID或口令

- **接口名称与用途**：解析商品链接、商品ID或口令
- **HTTP 方法与完整路径**：`POST /admin-api/cps/goods/parse`
- **源码定位**：`CpsGoodsRebateQueryController#parseContent`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goods/CpsGoodsRebateQueryController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:toolbox:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `vendorCode` | Body | `String` | 否 | 无 | API supplier code. Empty means using the platform default supplier |
| `originalContent` | Body | `String` | 是 | @NotBlank(原始内容不能为空) | 原始商品链接、商品ID或口令 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGoodsParseRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGoodsParseRespVO` | 返回对象 |
| `data.platformCode` | `String` | 平台编码 |
| `data.supported` | `Boolean` | 是否解析成功或内容是否支持 |
| `data.goodsId` | `String` | 平台商品ID |
| `data.goodsSign` | `String` | 平台商品goodsSign |
| `data.itemLink` | `String` | 商品原始链接 |
| `data.couponLink` | `String` | 优惠券链接 |
| `data.sourceLink` | `String` | 来源长链，例如二合一外层链接 |
| `data.title` | `String` | 商品标题 |
| `data.parseSource` | `String` | 解析来源 local/platform |
| `data.failureCode` | `String` | 失败编码 |
| `data.failureReason` | `String` | 失败原因 |
- **请求 / 响应 JSON 示例**：

```json
{
  "platformCode": "taobao",
  "vendorCode": "haodanku",
  "originalContent": "帮我找一款 200 元以内高返利无线耳机"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "platformCode": "taobao",
    "supported": true,
    "goodsId": "example",
    "goodsSign": "example",
    "itemLink": "https://s.click.taobao.com/demo123",
    "couponLink": "https://s.click.taobao.com/demo123",
    "sourceLink": "https://s.click.taobao.com/demo123",
    "title": "示例名称",
    "parseSource": "example",
    "failureCode": "DEMO_CODE",
    "failureReason": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：查返利与批量转链工具箱接口；批量转链底层委托 `CpsGoodsRebateQueryService.queryRebate()` 执行，涉及风控拦截（`RISK_TRANSFER_BLOCKED`）与转链记录留痕。

#### 1.1.2.3 批量查询返利并生成推广内容

- **接口名称与用途**：批量查询返利并生成推广内容
- **HTTP 方法与完整路径**：`POST /admin-api/cps/goods/batch-transfer`
- **源码定位**：`CpsGoodsRebateQueryController#batchTransfer`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goods/CpsGoodsRebateQueryController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:toolbox:link')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Body | `String` | 否 | 无 | 平台编码，传 auto 或留空时自动识别每条链接对应平台 |
| `originalContents` | Body | `List<String>` | 是 | @NotEmpty(原始内容不能为空), @Size(max = 50, message = "原始内容列表过长") | 原始商品链接、商品ID或口令列表 |
| `memberId` | Body | `Long` | 否 | 无 | 兼容字段，禁止请求指定会员身份 |
| `vendorCode` | Body | `String` | 否 | 无 | API供应商编码，不传则使用平台默认主供应商 |
| `adzoneId` | Body | `String` | 否 | 无 | 推广位ID，不传则使用平台默认推广位 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGoodsBatchTransferRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGoodsBatchTransferRespVO` | 返回对象 |
| `data.items` | `List<Item>` | 批量转链结果列表 |
| `data.items[].inputIndex` | `Integer` | 原始输入下标 |
| `data.items[].originalContent` | `String` | 原始内容 |
| `data.items[].platformCode` | `String` | 所属平台编码，如 taobao, jd, pdd, meituan 等 |
| `data.items[].status` | `String` | 处理状态 SUCCESS/PARSE_FAILED/LINK_FAILED |
| `data.items[].message` | `String` | 处理消息 |
| `data.items[].goods` | `CpsGoodsRebateQueryRespVO.Goods` | 商品信息 |
| `data.items[].goods.platformCode` | `String` | 平台编码 |
| `data.items[].goods.goodsId` | `String` | 商品ID |
| `data.items[].goods.goodsSign` | `String` | 商品goodsSign |
| `data.items[].goods.itemLink` | `String` | 商品原始链接 |
| `data.items[].goods.title` | `String` | 商品标题 |
| `data.items[].goods.mainPic` | `String` | 商品主图 |
| `data.items[].goods.shopName` | `String` | 店铺名称 |
| `data.items[].goods.actualPrice` | `BigDecimal` | 券后价 |
| `data.items[].goods.couponInfo` | `String` | 优惠券信息 |
| `data.items[].rebate` | `CpsGoodsRebateQueryRespVO.Rebate` | 返利信息 |
| `data.items[].rebate.commissionRate` | `BigDecimal` | 佣金比例 |
| `data.items[].rebate.commissionAmount` | `BigDecimal` | 预估佣金 |
| `data.items[].rebate.estimateRebateAmount` | `BigDecimal` | 会员预估返利金额 |
| `data.items[].rebate.usedAdzoneId` | `String` | 实际使用推广位ID |
| `data.items[].rebate.usedVendorCode` | `String` | 实际使用API供应商编码 |
| `data.items[].rebate.attributedMemberId` | `Long` | 实际归因会员ID（来自租户默认归因会员配置） |
| `data.items[].rebate.attributedMemberNickname` | `String` | 实际归因会员昵称 |
| `data.items[].links` | `CpsGoodsRebateQueryRespVO.Links` | 链接信息 |
| `data.items[].links.shortUrl` | `String` | 推广短链接 |
| `data.items[].links.longUrl` | `String` | 推广长链接 |
| `data.items[].links.tpwd` | `String` | 淘口令 |
| `data.items[].links.mobileUrl` | `String` | 移动端链接 |
| `data.items[].transferRecordId` | `Long` | 转链记录ID |
| `data.items[].promotionContent` | `String` | 可复制推广内容 |
| `data.successCount` | `Integer` | 成功数量 |
| `data.failureCount` | `Integer` | 失败数量 |
- **请求 / 响应 JSON 示例**：

```json
{
  "platformCode": "auto",
  "originalContents": [
    "帮我找一款 200 元以内高返利无线耳机"
  ],
  "memberId": 1001,
  "vendorCode": "dataoke",
  "adzoneId": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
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
    ],
    "successCount": 1,
    "failureCount": 1
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：查返利与批量转链工具箱接口；批量转链底层委托 `CpsGoodsRebateQueryService.queryRebate()` 执行，涉及风控拦截（`RISK_TRANSFER_BLOCKED`）与转链记录留痕。

#### 1.1.2.4 检测转链会员和推广位归属

- **接口名称与用途**：检测转链会员和推广位归属
- **HTTP 方法与完整路径**：`POST /admin-api/cps/goods/ownership-check`
- **源码定位**：`CpsGoodsRebateQueryController#checkOwnership`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goods/CpsGoodsRebateQueryController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:toolbox:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `originalContent` | Body | `String` | 是 | @NotBlank(待检测内容不能为空) | 待检测内容 |
| `memberId` | Body | `Long` | 否 | 无 | 期望会员ID |
| `adzoneId` | Body | `String` | 否 | 无 | 期望推广位ID |
| `transferRecordId` | Body | `Long` | 否 | 无 | 转链记录ID |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGoodsOwnershipCheckRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGoodsOwnershipCheckRespVO` | 返回对象 |
| `data.checkStatus` | `String` | 检测状态：MATCH/MISMATCH/NOT_FOUND |
| `data.message` | `String` | 检测结论 |
| `data.ownershipResult` | `String` | 归属结论文案 |
| `data.platformCode` | `String` | 平台编码 |
| `data.itemId` | `String` | 商品ID |
| `data.itemTitle` | `String` | 商品标题 |
| `data.transferRecordId` | `Long` | 转链记录ID |
| `data.recordMemberId` | `Long` | 记录会员ID |
| `data.recordMemberNickname` | `String` | 记录会员昵称 |
| `data.recordMemberMobile` | `String` | 记录会员手机号 |
| `data.recordAdzoneId` | `String` | 记录推广位ID |
| `data.pid` | `String` | 推广位ID / PID |
| `data.promotionUrl` | `String` | 推广链接 |
| `data.taoCommand` | `String` | 淘口令 |
| `data.recordStatus` | `Integer` | 记录状态 |
| `data.createTime` | `LocalDateTime` | 记录创建时间 |
| `data.mismatches` | `List<String>` | 不匹配项 |
- **请求 / 响应 JSON 示例**：

```json
{
  "platformCode": "taobao",
  "originalContent": "https://item.taobao.com/item.htm?id=123",
  "memberId": 100,
  "adzoneId": "mm_1_2_3",
  "transferRecordId": 1000
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "checkStatus": "SUCCESS",
    "message": "example",
    "ownershipResult": "example",
    "platformCode": "taobao",
    "itemId": "example",
    "itemTitle": "示例名称",
    "transferRecordId": 1001,
    "recordMemberId": 1001,
    "recordMemberNickname": "示例名称",
    "recordMemberMobile": "example",
    "recordAdzoneId": "example",
    "pid": "example",
    "promotionUrl": "https://s.click.taobao.com/demo123",
    "taoCommand": "example",
    "recordStatus": 1,
    "createTime": 1764576000000,
    "mismatches": [
      "example"
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：查返利与批量转链工具箱接口；批量转链底层委托 `CpsGoodsRebateQueryService.queryRebate()` 执行，涉及风控拦截（`RISK_TRANSFER_BLOCKED`）与转链记录留痕。

#### 1.1.2.5 查询优惠券商品

- **接口名称与用途**：查询优惠券商品
- **HTTP 方法与完整路径**：`POST /admin-api/cps/goods/coupon-query`
- **源码定位**：`CpsGoodsRebateQueryController#queryCoupons`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goods/CpsGoodsRebateQueryController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:toolbox:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `queryText` | Body | `String` | 是 | @NotBlank(查询内容不能为空) | 关键词、商品ID或链接 |
| `vendorCode` | Body | `String` | 否 | 无 | 供应商编码 |
| `couponAmountMin` | Body | `BigDecimal` | 否 | 无 | 最低优惠券金额 |
| `pageNo` | Body | `Integer` | 否 | @Min(value = 1, message = "页码最小值为 1") | 页码；默认 `1` |
| `pageSize` | Body | `Integer` | 否 | @Min(value = 1, message = "每页大小最小值为 1"), @Max(value = 50, message = "每页大小最大值为 50") | 每页大小；默认 `10` |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGoodsCouponQueryRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGoodsCouponQueryRespVO` | 返回对象 |
| `data.platformCode` | `String` | 平台编码 |
| `data.vendorCode` | `String` | 供应商编码 |
| `data.keyword` | `String` | 实际搜索关键词 |
| `data.list` | `List<CpsGoodsSquareGoodsRespVO>` | 商品列表 |
| `data.list[].goodsId` | `String` | 商品ID |
| `data.list[].platformCode` | `String` | 平台编码 |
| `data.list[].vendorCode` | `String` | 供应商编码 |
| `data.list[].title` | `String` | 商品标题 |
| `data.list[].mainPic` | `String` | 商品主图 |
| `data.list[].originalPrice` | `BigDecimal` | 原价 |
| `data.list[].actualPrice` | `BigDecimal` | 券后价 |
| `data.list[].couponPrice` | `BigDecimal` | 优惠券金额 |
| `data.list[].couponConditions` | `BigDecimal` | 优惠券使用门槛 |
| `data.list[].couponTotalNum` | `Long` | 优惠券总量 |
| `data.list[].couponRemainNum` | `Long` | 优惠券剩余数量 |
| `data.list[].couponReceiveNum` | `Long` | 优惠券已领取数量 |
| `data.list[].commissionRate` | `BigDecimal` | 佣金比例 |
| `data.list[].commissionAmount` | `BigDecimal` | 预估佣金 |
| `data.list[].monthSales` | `Long` | 30天销量 |
| `data.list[].shopName` | `String` | 店铺名称 |
| `data.list[].itemLink` | `String` | 商品原始链接 |
| `data.list[].brandName` | `String` | 品牌名称 |
| `data.list[].goodsSign` | `String` | 拼多多 goodsSign |
| `data.list[].source` | `String` | 商品来源 |
| `data.list[].activityTag` | `String` | 活动标签 |
| `data.list[].categoryName` | `String` | 类目名称 |
| `data.list[].couponEndTime` | `String` | 优惠券结束时间 |
| `data.list[].couponStartTime` | `String` | 优惠券开始时间 |
| `data.list[].rankTag` | `String` | 榜单或热销标签 |
| `data.list[].sellingPoint` | `String` | 商品卖点文案 |
| `data.total` | `Long` | 总数 |
| `data.pageNo` | `Integer` | 页码 |
| `data.pageSize` | `Integer` | 每页大小 |
| `data.summary` | `String` | 摘要文案 |
- **请求 / 响应 JSON 示例**：

```json
{
  "platformCode": "taobao",
  "queryText": "零食",
  "vendorCode": "haodanku",
  "couponAmountMin": 19.9,
  "pageNo": 1,
  "pageSize": 10
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "platformCode": "taobao",
    "vendorCode": "dataoke",
    "keyword": "无线蓝牙耳机",
    "list": [
      {
        "goodsId": "example",
        "platformCode": "taobao",
        "vendorCode": "dataoke",
        "title": "示例名称",
        "mainPic": "example",
        "originalPrice": 19.9,
        "actualPrice": 19.9,
        "couponPrice": 19.9,
        "couponConditions": 19.9,
        "couponTotalNum": 100,
        "couponRemainNum": 100,
        "couponReceiveNum": 100,
        "commissionRate": 0.15,
        "commissionAmount": 19.9,
        "monthSales": 100,
        "shopName": "示例名称",
        "itemLink": "https://s.click.taobao.com/demo123",
        "brandName": "示例名称"
      }
    ],
    "total": 100,
    "pageNo": 1,
    "pageSize": 10,
    "summary": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：查返利与批量转链工具箱接口；批量转链底层委托 `CpsGoodsRebateQueryService.queryRebate()` 执行，涉及风控拦截（`RISK_TRANSFER_BLOCKED`）与转链记录留痕。

#### 1.1.2.6 生成淘礼金计划配置

- **接口名称与用途**：生成淘礼金计划配置
- **HTTP 方法与完整路径**：`POST /admin-api/cps/goods/cash-gift/plan`
- **源码定位**：`CpsGoodsRebateQueryController#planCashGift`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goods/CpsGoodsRebateQueryController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:toolbox:link')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `templateCode` | Body | `String` | 是 | @NotBlank(模板编码不能为空) | 模板编码 |
| `campaignName` | Body | `String` | 是 | @NotBlank(计划名称不能为空) | 计划名称 |
| `platformCode` | Body | `String` | 否 | 无 | 平台编码；默认 `"taobao"` |
| `goodsId` | Body | `String` | 否 | 无 | 商品ID |
| `title` | Body | `String` | 否 | 无 | 商品标题 |
| `budgetAmount` | Body | `BigDecimal` | 是 | @NotNull(总预算不能为空), @DecimalMin(value = "0.01", message = "总预算必须大于 0") | 总预算（元） |
| `giftAmount` | Body | `BigDecimal` | 是 | @NotNull(单个淘礼金金额不能为空), @DecimalMin(value = "0.01", message = "单个淘礼金金额必须大于 0") | 单个淘礼金金额（元） |
| `totalQuantity` | Body | `Integer` | 是 | @NotNull(发放份数不能为空), @Min(value = 1, message = "发放份数最小值为 1") | 发放份数 |
| `perUserLimit` | Body | `Integer` | 否 | @Min(value = 1, message = "每人限领份数最小值为 1") | 每人限领份数；默认 `1` |
| `startTime` | Body | `LocalDateTime` | 否 | 无 | 开始时间 |
| `endTime` | Body | `LocalDateTime` | 否 | 无 | 结束时间 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGoodsCashGiftPlanRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGoodsCashGiftPlanRespVO` | 返回对象 |
| `data.planStatus` | `String` | 计划状态：PLAN_ONLY/READY/RISK |
| `data.message` | `String` | 状态说明 |
| `data.templateCode` | `String` | 模板编码 |
| `data.campaignName` | `String` | 计划名称 |
| `data.budgetAmount` | `BigDecimal` | 总预算（元） |
| `data.giftAmount` | `BigDecimal` | 单个淘礼金金额（元） |
| `data.totalQuantity` | `Integer` | 发放份数 |
| `data.budgetGap` | `BigDecimal` | 预算缺口（元） |
| `data.budgetEnough` | `Boolean` | 预算是否足够 |
| `data.promotionContent` | `String` | 推广文案 |
| `data.checklist` | `List<String>` | 上线检查项 |
| `data.warnings` | `List<String>` | 风险提示 |
| `data.templates` | `List<Template>` | 可选模板 |
| `data.templates[].code` | `String` | 模板编码 |
| `data.templates[].name` | `String` | 模板名称 |
| `data.templates[].scene` | `String` | 适用场景 |
| `data.templates[].suggestion` | `String` | 推荐配置 |
- **请求 / 响应 JSON 示例**：

```json
{
  "templateCode": "new-user",
  "campaignName": "618 爆品补贴",
  "platformCode": "taobao",
  "goodsId": "123456",
  "title": "示例名称",
  "budgetAmount": 19.9,
  "giftAmount": 19.9,
  "totalQuantity": 1,
  "perUserLimit": 1,
  "startTime": 1764576000000,
  "endTime": 1764576000000
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "planStatus": "SUCCESS",
    "message": "example",
    "templateCode": "DEMO_CODE",
    "campaignName": "示例名称",
    "budgetAmount": 19.9,
    "giftAmount": 19.9,
    "totalQuantity": 1,
    "budgetGap": 19.9,
    "budgetEnough": true,
    "promotionContent": "帮我找一款 200 元以内高返利无线耳机",
    "checklist": [
      "example"
    ],
    "warnings": [
      "example"
    ],
    "templates": [
      {
        "code": "DEMO_CODE",
        "name": "示例名称",
        "scene": "example",
        "suggestion": "example"
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：查返利与批量转链工具箱接口；批量转链底层委托 `CpsGoodsRebateQueryService.queryRebate()` 执行，涉及风控拦截（`RISK_TRANSFER_BLOCKED`）与转链记录留痕。

### 1.1.3 CpsGoodsMasterController（管理后台 - CPS商品主档）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goodsmaster/CpsGoodsMasterController.java` ｜ 接口数：**5**

#### 1.1.3.1 分页查询商品主档

- **接口名称与用途**：分页查询商品主档
- **HTTP 方法与完整路径**：`GET /admin-api/cps/goods-master/page`
- **源码定位**：`CpsGoodsMasterController#getGoodsMasterPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goodsmaster/CpsGoodsMasterController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:goods-master:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `keyword` | Query | `String` | 否 | 无 | 关键词 |
| `brandName` | Query | `String` | 否 | 无 | 品牌 |
| `categoryName` | Query | `String` | 否 | 无 | 类目 |
| `status` | Query | `Integer` | 否 | 无 | 状态 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsGoodsMasterRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsGoodsMasterRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].masterCode` | `String` | 业务字段 `masterCode` [待补充业务语义] |
| `data.list[].standardTitle` | `String` | 业务字段 `standardTitle` [待补充业务语义] |
| `data.list[].brandName` | `String` | 业务字段 `brandName` [待补充业务语义] |
| `data.list[].categoryName` | `String` | 业务字段 `categoryName` [待补充业务语义] |
| `data.list[].mainPic` | `String` | 业务字段 `mainPic` [待补充业务语义] |
| `data.list[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.list[].remark` | `String` | 备注说明 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/goods-master/page?pageNo=1&pageSize=10&keyword=无线蓝牙耳机&brandName=示例名称&categoryName=示例名称&status=1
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
        "masterCode": "DEMO_CODE",
        "standardTitle": "示例名称",
        "brandName": "示例名称",
        "categoryName": "示例名称",
        "mainPic": "example",
        "status": 1,
        "remark": "example",
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.1.3.2 获得商品主档

- **接口名称与用途**：获得商品主档
- **HTTP 方法与完整路径**：`GET /admin-api/cps/goods-master/get`
- **源码定位**：`CpsGoodsMasterController#getGoodsMaster`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goodsmaster/CpsGoodsMasterController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:goods-master:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 商品主档ID |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGoodsMasterRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGoodsMasterRespVO` | 返回对象 |
| `data.id` | `Long` | 主键编号 |
| `data.masterCode` | `String` | 业务字段 `masterCode` [待补充业务语义] |
| `data.standardTitle` | `String` | 业务字段 `standardTitle` [待补充业务语义] |
| `data.brandName` | `String` | 业务字段 `brandName` [待补充业务语义] |
| `data.categoryName` | `String` | 业务字段 `categoryName` [待补充业务语义] |
| `data.mainPic` | `String` | 业务字段 `mainPic` [待补充业务语义] |
| `data.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.remark` | `String` | 备注说明 |
| `data.createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/goods-master/get?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1001,
    "masterCode": "DEMO_CODE",
    "standardTitle": "示例名称",
    "brandName": "示例名称",
    "categoryName": "示例名称",
    "mainPic": "example",
    "status": 1,
    "remark": "example",
    "createTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.1.3.3 从选品主题商品快照导入商品主档

- **接口名称与用途**：从选品主题商品快照导入商品主档
- **HTTP 方法与完整路径**：`POST /admin-api/cps/goods-master/import-selection-item`
- **源码定位**：`CpsGoodsMasterController#importSelectionItem`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goodsmaster/CpsGoodsMasterController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:goods-master:import')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `selectionItemId` | Body | `Long` | 是 | @NotNull(选品主题商品快照ID不能为空) | 选品主题商品快照ID |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "selectionItemId": 1001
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

#### 1.1.3.4 分页查询商品来源映射

- **接口名称与用途**：分页查询商品来源映射
- **HTTP 方法与完整路径**：`GET /admin-api/cps/goods-master/source/page`
- **源码定位**：`CpsGoodsMasterController#getSourceMappingPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goodsmaster/CpsGoodsMasterController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:goods-master:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `masterId` | Query | `Long` | 否 | 无 | 关联对象编号 `masterId` [待补充业务语义] |
| `platformCode` | Query | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `vendorCode` | Query | `String` | 否 | 无 | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `externalGoodsId` | Query | `String` | 否 | 无 | 关联对象编号 `externalGoodsId` [待补充业务语义] |
| `status` | Query | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsGoodsSourceMappingRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsGoodsSourceMappingRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].masterId` | `Long` | 关联对象编号 `masterId` [待补充业务语义] |
| `data.list[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.list[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.list[].externalGoodsId` | `String` | 关联对象编号 `externalGoodsId` [待补充业务语义] |
| `data.list[].goodsSign` | `String` | 业务字段 `goodsSign` [待补充业务语义] |
| `data.list[].itemLink` | `String` | 业务字段 `itemLink` [待补充业务语义] |
| `data.list[].sourceTitle` | `String` | 业务字段 `sourceTitle` [待补充业务语义] |
| `data.list[].sourceMainPic` | `String` | 业务字段 `sourceMainPic` [待补充业务语义] |
| `data.list[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.list[].lastSnapshotTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/goods-master/source/page?pageNo=1&pageSize=10&masterId=1001&platformCode=taobao&vendorCode=dataoke&externalGoodsId=example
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
        "masterId": 1001,
        "platformCode": "taobao",
        "vendorCode": "dataoke",
        "externalGoodsId": "example",
        "goodsSign": "example",
        "itemLink": "https://s.click.taobao.com/demo123",
        "sourceTitle": "示例名称",
        "sourceMainPic": "example",
        "status": 1,
        "lastSnapshotTime": 1764576000000,
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.1.3.5 分页查询商品价格快照

- **接口名称与用途**：分页查询商品价格快照
- **HTTP 方法与完整路径**：`GET /admin-api/cps/goods-master/price-snapshot/page`
- **源码定位**：`CpsGoodsMasterController#getPriceSnapshotPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/goodsmaster/CpsGoodsMasterController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:goods-master:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `masterId` | Query | `Long` | 否 | 无 | 关联对象编号 `masterId` [待补充业务语义] |
| `sourceMappingId` | Query | `Long` | 否 | 无 | 关联对象编号 `sourceMappingId` [待补充业务语义] |
| `platformCode` | Query | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `vendorCode` | Query | `String` | 否 | 无 | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `snapshotTime` | Query | `LocalDateTime[]` | 否 | 无 | 时间字段（`Asia/Shanghai`）[待补充业务语义]；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsGoodsPriceSnapshotRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsGoodsPriceSnapshotRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].masterId` | `Long` | 关联对象编号 `masterId` [待补充业务语义] |
| `data.list[].sourceMappingId` | `Long` | 关联对象编号 `sourceMappingId` [待补充业务语义] |
| `data.list[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.list[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.list[].externalGoodsId` | `String` | 关联对象编号 `externalGoodsId` [待补充业务语义] |
| `data.list[].goodsSign` | `String` | 业务字段 `goodsSign` [待补充业务语义] |
| `data.list[].originalPrice` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `data.list[].actualPrice` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `data.list[].couponPrice` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `data.list[].commissionRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.list[].commissionAmount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `data.list[].monthSales` | `Long` | 业务字段 `monthSales` [待补充业务语义] |
| `data.list[].shopName` | `String` | 业务字段 `shopName` [待补充业务语义] |
| `data.list[].activityTag` | `String` | 业务字段 `activityTag` [待补充业务语义] |
| `data.list[].snapshotTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].endTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/goods-master/price-snapshot/page?pageNo=1&pageSize=10&masterId=1001&sourceMappingId=1001&platformCode=taobao&vendorCode=dataoke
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
        "masterId": 1001,
        "sourceMappingId": 1001,
        "platformCode": "taobao",
        "vendorCode": "dataoke",
        "externalGoodsId": "example",
        "goodsSign": "example",
        "originalPrice": 19900,
        "actualPrice": 19900,
        "couponPrice": 19900,
        "commissionRate": 0.15,
        "commissionAmount": 19900,
        "monthSales": 100,
        "shopName": "示例名称",
        "activityTag": "example",
        "snapshotTime": 1764576000000,
        "endTime": 1764576000000,
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

### 1.1.4 CpsSelectionThemeController（管理后台 - CPS选品库）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java` ｜ 接口数：**28**

#### 1.1.4.1 创建选品主题

- **接口名称与用途**：创建选品主题
- **HTTP 方法与完整路径**：`POST /admin-api/cps/selection-theme/create`
- **源码定位**：`CpsSelectionThemeController#createTheme`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键ID |
| `themeCode` | Body | `String` | 是 | @NotBlank(主题编码不能为空) | 主题编码 |
| `themeName` | Body | `String` | 是 | @NotBlank(主题名称不能为空) | 主题名称 |
| `themeType` | Body | `String` | 否 | 无 | 主题类型 |
| `promotionEvent` | Body | `String` | 否 | 无 | 大促标识 |
| `platformCodes` | Body | `String` | 否 | 无 | 平台范围，逗号分隔 |
| `vendorCode` | Body | `String` | 否 | 无 | 供应商编码 |
| `coverPic` | Body | `String` | 否 | 无 | 封面图 |
| `description` | Body | `String` | 否 | 无 | 描述 |
| `tags` | Body | `String` | 否 | 无 | 标签，逗号分隔 |
| `ruleJson` | Body | `String` | 否 | 无 | 主题规则 JSON |
| `aiPrompt` | Body | `String` | 否 | 无 | AI Prompt |
| `aiSummary` | Body | `String` | 否 | 无 | AI 摘要 |
| `status` | Body | `String` | 否 | 无 | 状态 |
| `goodsSquareVisible` | Body | `Integer` | 否 | 无 | 是否展示到返利商品广场：0否 1是 |
| `startTime` | Body | `LocalDateTime` | 否 | 无 | 上线时间 |
| `endTime` | Body | `LocalDateTime` | 否 | 无 | 下线时间 |
| `sort` | Body | `Integer` | 否 | 无 | 排序 |
| `remark` | Body | `String` | 否 | 无 | 备注 |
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
  "themeCode": "DEMO_CODE",
  "themeName": "示例名称",
  "themeType": "example",
  "promotionEvent": "example",
  "platformCodes": "taobao",
  "vendorCode": "dataoke",
  "coverPic": "example",
  "description": "example",
  "tags": "example",
  "ruleJson": "example",
  "aiPrompt": "帮我找一款 200 元以内高返利无线耳机",
  "aiSummary": "example",
  "status": "SUCCESS",
  "goodsSquareVisible": 1,
  "startTime": 1764576000000,
  "endTime": 1764576000000,
  "sort": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.2 更新选品主题

- **接口名称与用途**：更新选品主题
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/selection-theme/update`
- **源码定位**：`CpsSelectionThemeController#updateTheme`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键ID |
| `themeCode` | Body | `String` | 是 | @NotBlank(主题编码不能为空) | 主题编码 |
| `themeName` | Body | `String` | 是 | @NotBlank(主题名称不能为空) | 主题名称 |
| `themeType` | Body | `String` | 否 | 无 | 主题类型 |
| `promotionEvent` | Body | `String` | 否 | 无 | 大促标识 |
| `platformCodes` | Body | `String` | 否 | 无 | 平台范围，逗号分隔 |
| `vendorCode` | Body | `String` | 否 | 无 | 供应商编码 |
| `coverPic` | Body | `String` | 否 | 无 | 封面图 |
| `description` | Body | `String` | 否 | 无 | 描述 |
| `tags` | Body | `String` | 否 | 无 | 标签，逗号分隔 |
| `ruleJson` | Body | `String` | 否 | 无 | 主题规则 JSON |
| `aiPrompt` | Body | `String` | 否 | 无 | AI Prompt |
| `aiSummary` | Body | `String` | 否 | 无 | AI 摘要 |
| `status` | Body | `String` | 否 | 无 | 状态 |
| `goodsSquareVisible` | Body | `Integer` | 否 | 无 | 是否展示到返利商品广场：0否 1是 |
| `startTime` | Body | `LocalDateTime` | 否 | 无 | 上线时间 |
| `endTime` | Body | `LocalDateTime` | 否 | 无 | 下线时间 |
| `sort` | Body | `Integer` | 否 | 无 | 排序 |
| `remark` | Body | `String` | 否 | 无 | 备注 |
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
  "themeCode": "DEMO_CODE",
  "themeName": "示例名称",
  "themeType": "example",
  "promotionEvent": "example",
  "platformCodes": "taobao",
  "vendorCode": "dataoke",
  "coverPic": "example",
  "description": "example",
  "tags": "example",
  "ruleJson": "example",
  "aiPrompt": "帮我找一款 200 元以内高返利无线耳机",
  "aiSummary": "example",
  "status": "SUCCESS",
  "goodsSquareVisible": 1,
  "startTime": 1764576000000,
  "endTime": 1764576000000,
  "sort": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.3 删除选品主题

- **接口名称与用途**：删除选品主题
- **HTTP 方法与完整路径**：`DELETE /admin-api/cps/selection-theme/delete`
- **源码定位**：`CpsSelectionThemeController#deleteTheme`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主题ID |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/cps/selection-theme/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.4 批量删除选品主题

- **接口名称与用途**：批量删除选品主题
- **HTTP 方法与完整路径**：`DELETE /admin-api/cps/selection-theme/delete-list`
- **源码定位**：`CpsSelectionThemeController#deleteThemeList`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `ids` | Query | `List<Long>` | 是 | 无 | 主题ID列表 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/cps/selection-theme/delete-list?ids=[1001]
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.5 获得选品主题

- **接口名称与用途**：获得选品主题
- **HTTP 方法与完整路径**：`GET /admin-api/cps/selection-theme/get`
- **源码定位**：`CpsSelectionThemeController#getTheme`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主题ID |
- **响应体结构表**：统一响应包装 `CommonResult<CpsSelectionThemeRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsSelectionThemeRespVO` | 返回对象 |
| `data.id` | `Long` | 主键编号 |
| `data.themeCode` | `String` | 业务字段 `themeCode` [待补充业务语义] |
| `data.themeName` | `String` | 业务字段 `themeName` [待补充业务语义] |
| `data.themeType` | `String` | 业务字段 `themeType` [待补充业务语义] |
| `data.promotionEvent` | `String` | 业务字段 `promotionEvent` [待补充业务语义] |
| `data.platformCodes` | `String` | 业务字段 `platformCodes` [待补充业务语义] |
| `data.vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.coverPic` | `String` | 业务字段 `coverPic` [待补充业务语义] |
| `data.description` | `String` | 业务字段 `description` [待补充业务语义] |
| `data.tags` | `String` | 业务字段 `tags` [待补充业务语义] |
| `data.ruleJson` | `String` | 业务字段 `ruleJson` [待补充业务语义] |
| `data.aiPrompt` | `String` | 业务字段 `aiPrompt` [待补充业务语义] |
| `data.aiSummary` | `String` | 业务字段 `aiSummary` [待补充业务语义] |
| `data.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.goodsSquareVisible` | `Integer` | 业务字段 `goodsSquareVisible` [待补充业务语义] |
| `data.startTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.endTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.refreshStatus` | `String` | 业务字段 `refreshStatus` [待补充业务语义] |
| `data.lastRefreshTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.refreshMessage` | `String` | 业务字段 `refreshMessage` [待补充业务语义] |
| `data.sort` | `Integer` | 排序值 |
| `data.remark` | `String` | 备注说明 |
| `data.createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/selection-theme/get?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1001,
    "themeCode": "DEMO_CODE",
    "themeName": "示例名称",
    "themeType": "example",
    "promotionEvent": "example",
    "platformCodes": "taobao",
    "vendorCode": "dataoke",
    "coverPic": "example",
    "description": "example",
    "tags": "example",
    "ruleJson": "example",
    "aiPrompt": "帮我找一款 200 元以内高返利无线耳机",
    "aiSummary": "example",
    "status": "SUCCESS",
    "goodsSquareVisible": 1,
    "startTime": 1764576000000,
    "endTime": 1764576000000,
    "refreshStatus": "SUCCESS"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.6 选品主题分页

- **接口名称与用途**：选品主题分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/selection-theme/page`
- **源码定位**：`CpsSelectionThemeController#getThemePage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `themeCode` | Query | `String` | 否 | 无 | 主题编码 |
| `themeName` | Query | `String` | 否 | 无 | 主题名称 |
| `themeType` | Query | `String` | 否 | 无 | 主题类型 |
| `promotionEvent` | Query | `String` | 否 | 无 | 大促标识 |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `vendorCode` | Query | `String` | 否 | 无 | 供应商编码 |
| `status` | Query | `String` | 否 | 无 | 状态 |
| `goodsSquareVisible` | Query | `Integer` | 否 | 无 | 是否展示到返利商品广场：0否 1是 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsSelectionThemeRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsSelectionThemeRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].themeCode` | `String` | 业务字段 `themeCode` [待补充业务语义] |
| `data.list[].themeName` | `String` | 业务字段 `themeName` [待补充业务语义] |
| `data.list[].themeType` | `String` | 业务字段 `themeType` [待补充业务语义] |
| `data.list[].promotionEvent` | `String` | 业务字段 `promotionEvent` [待补充业务语义] |
| `data.list[].platformCodes` | `String` | 业务字段 `platformCodes` [待补充业务语义] |
| `data.list[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.list[].coverPic` | `String` | 业务字段 `coverPic` [待补充业务语义] |
| `data.list[].description` | `String` | 业务字段 `description` [待补充业务语义] |
| `data.list[].tags` | `String` | 业务字段 `tags` [待补充业务语义] |
| `data.list[].ruleJson` | `String` | 业务字段 `ruleJson` [待补充业务语义] |
| `data.list[].aiPrompt` | `String` | 业务字段 `aiPrompt` [待补充业务语义] |
| `data.list[].aiSummary` | `String` | 业务字段 `aiSummary` [待补充业务语义] |
| `data.list[].status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.list[].goodsSquareVisible` | `Integer` | 业务字段 `goodsSquareVisible` [待补充业务语义] |
| `data.list[].startTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].endTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].refreshStatus` | `String` | 业务字段 `refreshStatus` [待补充业务语义] |
| `data.list[].lastRefreshTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].refreshMessage` | `String` | 业务字段 `refreshMessage` [待补充业务语义] |
| `data.list[].sort` | `Integer` | 排序值 |
| `data.list[].remark` | `String` | 备注说明 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/selection-theme/page?pageNo=1&pageSize=10&themeCode=DEMO_CODE&themeName=示例名称&themeType=example&promotionEvent=example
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
        "themeCode": "DEMO_CODE",
        "themeName": "示例名称",
        "themeType": "example",
        "promotionEvent": "example",
        "platformCodes": "taobao",
        "vendorCode": "dataoke",
        "coverPic": "example",
        "description": "example",
        "tags": "example",
        "ruleJson": "example",
        "aiPrompt": "帮我找一款 200 元以内高返利无线耳机",
        "aiSummary": "example",
        "status": "SUCCESS",
        "goodsSquareVisible": 1,
        "startTime": 1764576000000,
        "endTime": 1764576000000,
        "refreshStatus": "SUCCESS"
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.7 选品主题统计

- **接口名称与用途**：选品主题统计
- **HTTP 方法与完整路径**：`GET /admin-api/cps/selection-theme/stats`
- **源码定位**：`CpsSelectionThemeController#getThemeStats`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `themeCode` | Query | `String` | 否 | 无 | 主题编码 |
| `themeName` | Query | `String` | 否 | 无 | 主题名称 |
| `themeType` | Query | `String` | 否 | 无 | 主题类型 |
| `promotionEvent` | Query | `String` | 否 | 无 | 大促标识 |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `vendorCode` | Query | `String` | 否 | 无 | 供应商编码 |
| `status` | Query | `String` | 否 | 无 | 状态 |
| `goodsSquareVisible` | Query | `Integer` | 否 | 无 | 是否展示到返利商品广场：0否 1是 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsSelectionThemeStatsRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsSelectionThemeStatsRespVO` | 返回对象 |
| `data.total` | `Long` | 主题总数 |
| `data.draft` | `Long` | 草稿数量 |
| `data.published` | `Long` | 已发布数量 |
| `data.offline` | `Long` | 已下线数量 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/selection-theme/stats?pageNo=1&pageSize=10&themeCode=DEMO_CODE&themeName=示例名称&themeType=example&promotionEvent=example
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 100,
    "draft": 100,
    "published": 100,
    "offline": 100
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.8 发布选品主题

- **接口名称与用途**：发布选品主题
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/selection-theme/publish`
- **源码定位**：`CpsSelectionThemeController#publishTheme`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:publish')")`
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
PUT /admin-api/cps/selection-theme/publish?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.9 下线选品主题

- **接口名称与用途**：下线选品主题
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/selection-theme/offline`
- **源码定位**：`CpsSelectionThemeController#offlineTheme`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:offline')")`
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
PUT /admin-api/cps/selection-theme/offline?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.10 AI 推荐商品入库

- **接口名称与用途**：AI 推荐商品入库
- **HTTP 方法与完整路径**：`POST /admin-api/cps/selection-theme/ai-recommend`
- **源码定位**：`CpsSelectionThemeController#aiRecommend`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `themeId` | Body | `Long` | 是 | @NotNull(主题ID不能为空) | 关联对象编号 `themeId` [待补充业务语义] |
| `objective` | Body | `String` | 否 | 无 | 运营输入的主题目标 |
| `ruleJson` | Body | `String` | 否 | 无 | 临时覆盖规则 JSON |
- **响应体结构表**：统一响应包装 `CommonResult<CpsSelectionThemeOperationRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsSelectionThemeOperationRespVO` | 返回对象 |
| `data.themeId` | `Long` | 关联对象编号 `themeId` [待补充业务语义] |
| `data.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.pulledCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.importedCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.message` | `String` | 业务字段 `message` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "themeId": 1001,
  "objective": "example",
  "ruleJson": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "themeId": 1001,
    "status": "SUCCESS",
    "pulledCount": 1,
    "importedCount": 1,
    "message": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.11 第三方平台拉取商品入库

- **接口名称与用途**：第三方平台拉取商品入库
- **HTTP 方法与完整路径**：`POST /admin-api/cps/selection-theme/vendor-pull`
- **源码定位**：`CpsSelectionThemeController#vendorPull`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `themeId` | Body | `Long` | 是 | @NotNull(主题ID不能为空) | 关联对象编号 `themeId` [待补充业务语义] |
| `ruleJson` | Body | `String` | 否 | 无 | 临时覆盖规则 JSON |
- **响应体结构表**：统一响应包装 `CommonResult<CpsSelectionThemeOperationRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsSelectionThemeOperationRespVO` | 返回对象 |
| `data.themeId` | `Long` | 关联对象编号 `themeId` [待补充业务语义] |
| `data.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.pulledCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.importedCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.message` | `String` | 业务字段 `message` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "themeId": 1001,
  "ruleJson": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "themeId": 1001,
    "status": "SUCCESS",
    "pulledCount": 1,
    "importedCount": 1,
    "message": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.12 同步大淘客主题和主题商品

- **接口名称与用途**：同步大淘客主题和主题商品
- **HTTP 方法与完整路径**：`POST /admin-api/cps/selection-theme/dataoke-theme-sync`
- **源码定位**：`CpsSelectionThemeController#syncDataokeThemes`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `vendorCode` | Body | `String` | 否 | 无 | 供应商编码，默认 dataoke |
| `sourceCode` | Body | `String` | 否 | 无 | 选品库同步源编码，默认 SCENE_PALLET |
| `themeNamePrefix` | Body | `String` | 否 | 无 | 主题名前缀，最终主题名为 前缀_列表主题名 |
| `themeListUrl` | Body | `String` | 否 | 无 | 主题列表请求 URL 或路径 |
| `themeListParamsJson` | Body | `String` | 否 | 无 | 主题列表请求可选参数 JSON |
| `goodsListUrl` | Body | `String` | 否 | 无 | 主题商品列表请求 URL 或路径 |
| `goodsListParamsJson` | Body | `String` | 否 | 无 | 主题商品列表请求可选参数 JSON |
| `keyword` | Body | `String` | 否 | 无 | 关键词过滤 |
| `maxPages` | Body | `Integer` | 否 | @Min(value = 1, message = "同步页数最小值为 1"), @Max(value = 20, message = "同步页数最大值为 20") | 同步页数 |
| `pageSize` | Body | `Integer` | 否 | @Min(value = 1, message = "每页主题数最小值为 1"), @Max(value = 100, message = "每页主题数最大值为 100") | 每页主题数 |
| `syncGoods` | Body | `Boolean` | 否 | 无 | 是否同步主题下商品 |
| `goodsPullCount` | Body | `Integer` | 否 | @Min(value = 1, message = "每个主题同步商品数最小值为 1"), @Max(value = 100, message = "每个主题同步商品数最大值为 100") | 每个主题同步商品数 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsSelectionThemeOperationRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsSelectionThemeOperationRespVO` | 返回对象 |
| `data.themeId` | `Long` | 关联对象编号 `themeId` [待补充业务语义] |
| `data.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.pulledCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.importedCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.message` | `String` | 业务字段 `message` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "vendorCode": "haodanku",
  "sourceCode": "SCENE_PALLET",
  "themeNamePrefix": "爆品商品",
  "themeListUrl": "/open-api/scene-pallet",
  "themeListParamsJson": "{\"version\":\"v1.0.0\"}",
  "goodsListUrl": "/open-api/goods/scene-pallet",
  "goodsListParamsJson": "{\"sortType\":4}",
  "keyword": "无线蓝牙耳机",
  "maxPages": 1,
  "pageSize": 20,
  "syncGoods": true,
  "goodsPullCount": 20
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "themeId": 1001,
    "status": "SUCCESS",
    "pulledCount": 1,
    "importedCount": 1,
    "message": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.13 同步供应商选品主题和主题商品

- **接口名称与用途**：同步供应商选品主题和主题商品
- **HTTP 方法与完整路径**：`POST /admin-api/cps/selection-theme/vendor-theme-sync`
- **源码定位**：`CpsSelectionThemeController#syncVendorThemes`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `vendorCode` | Body | `String` | 否 | 无 | 供应商编码，默认 dataoke |
| `sourceCode` | Body | `String` | 否 | 无 | 选品库同步源编码，默认 SCENE_PALLET |
| `themeNamePrefix` | Body | `String` | 否 | 无 | 主题名前缀，最终主题名为 前缀_列表主题名 |
| `themeListUrl` | Body | `String` | 否 | 无 | 主题列表请求 URL 或路径 |
| `themeListParamsJson` | Body | `String` | 否 | 无 | 主题列表请求可选参数 JSON |
| `goodsListUrl` | Body | `String` | 否 | 无 | 主题商品列表请求 URL 或路径 |
| `goodsListParamsJson` | Body | `String` | 否 | 无 | 主题商品列表请求可选参数 JSON |
| `keyword` | Body | `String` | 否 | 无 | 关键词过滤 |
| `maxPages` | Body | `Integer` | 否 | @Min(value = 1, message = "同步页数最小值为 1"), @Max(value = 20, message = "同步页数最大值为 20") | 同步页数 |
| `pageSize` | Body | `Integer` | 否 | @Min(value = 1, message = "每页主题数最小值为 1"), @Max(value = 100, message = "每页主题数最大值为 100") | 每页主题数 |
| `syncGoods` | Body | `Boolean` | 否 | 无 | 是否同步主题下商品 |
| `goodsPullCount` | Body | `Integer` | 否 | @Min(value = 1, message = "每个主题同步商品数最小值为 1"), @Max(value = 100, message = "每个主题同步商品数最大值为 100") | 每个主题同步商品数 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsSelectionThemeOperationRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsSelectionThemeOperationRespVO` | 返回对象 |
| `data.themeId` | `Long` | 关联对象编号 `themeId` [待补充业务语义] |
| `data.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.pulledCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.importedCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.message` | `String` | 业务字段 `message` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "vendorCode": "haodanku",
  "sourceCode": "SCENE_PALLET",
  "themeNamePrefix": "爆品商品",
  "themeListUrl": "/open-api/scene-pallet",
  "themeListParamsJson": "{\"version\":\"v1.0.0\"}",
  "goodsListUrl": "/open-api/goods/scene-pallet",
  "goodsListParamsJson": "{\"sortType\":4}",
  "keyword": "无线蓝牙耳机",
  "maxPages": 1,
  "pageSize": 20,
  "syncGoods": true,
  "goodsPullCount": 20
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "themeId": 1001,
    "status": "SUCCESS",
    "pulledCount": 1,
    "importedCount": 1,
    "message": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.14 查询主题商品快照

- **接口名称与用途**：查询主题商品快照
- **HTTP 方法与完整路径**：`GET /admin-api/cps/selection-theme/items/list`
- **源码定位**：`CpsSelectionThemeController#listItems`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `themeId` | Query | `Long` | 是 | 无 | 关联对象编号 `themeId` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<List<CpsSelectionThemeItemRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpsSelectionThemeItemRespVO>` | 返回列表 |
| `data[].id` | `Long` | 主键编号 |
| `data[].themeId` | `Long` | 关联对象编号 `themeId` [待补充业务语义] |
| `data[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data[].goodsId` | `String` | 平台商品编号 |
| `data[].goodsSign` | `String` | 业务字段 `goodsSign` [待补充业务语义] |
| `data[].title` | `String` | 标题 |
| `data[].mainPic` | `String` | 业务字段 `mainPic` [待补充业务语义] |
| `data[].originalPrice` | `BigDecimal` | 业务字段 `originalPrice` [待补充业务语义] |
| `data[].actualPrice` | `BigDecimal` | 业务字段 `actualPrice` [待补充业务语义] |
| `data[].couponPrice` | `BigDecimal` | 业务字段 `couponPrice` [待补充业务语义] |
| `data[].commissionRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data[].commissionAmount` | `BigDecimal` | 业务字段 `commissionAmount` [待补充业务语义] |
| `data[].monthSales` | `Long` | 业务字段 `monthSales` [待补充业务语义] |
| `data[].shopName` | `String` | 业务字段 `shopName` [待补充业务语义] |
| `data[].brandName` | `String` | 业务字段 `brandName` [待补充业务语义] |
| `data[].categoryName` | `String` | 业务字段 `categoryName` [待补充业务语义] |
| `data[].activityTag` | `String` | 业务字段 `activityTag` [待补充业务语义] |
| `data[].rankTag` | `String` | 业务字段 `rankTag` [待补充业务语义] |
| `data[].sellingPoint` | `String` | 业务字段 `sellingPoint` [待补充业务语义] |
| `data[].recommendScore` | `BigDecimal` | 业务字段 `recommendScore` [待补充业务语义] |
| `data[].recommendReason` | `String` | 业务字段 `recommendReason` [待补充业务语义] |
| `data[].topFlag` | `Integer` | 业务字段 `topFlag` [待补充业务语义] |
| `data[].manualAdjusted` | `Integer` | 业务字段 `manualAdjusted` [待补充业务语义] |
| `data[].status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data[].sourceType` | `String` | 业务字段 `sourceType` [待补充业务语义] |
| `data[].itemLink` | `String` | 业务字段 `itemLink` [待补充业务语义] |
| `data[].snapshotTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data[].sort` | `Integer` | 排序值 |
| `data[].priceTrackStatus` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `data[].priceTrackTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/selection-theme/items/list?themeId=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1001,
      "themeId": 1001,
      "platformCode": "taobao",
      "vendorCode": "dataoke",
      "goodsId": "example",
      "goodsSign": "example",
      "title": "示例名称",
      "mainPic": "example",
      "originalPrice": 19.9,
      "actualPrice": 19.9,
      "couponPrice": 19.9,
      "commissionRate": 0.15,
      "commissionAmount": 19.9,
      "monthSales": 100,
      "shopName": "示例名称",
      "brandName": "示例名称",
      "categoryName": "示例名称",
      "activityTag": "example"
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.15 分页查询主题商品快照

- **接口名称与用途**：分页查询主题商品快照
- **HTTP 方法与完整路径**：`GET /admin-api/cps/selection-theme/items/page`
- **源码定位**：`CpsSelectionThemeController#getItemPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `themeId` | Query | `Long` | 是 | @NotNull(主题ID不能为空) | 主题ID |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsSelectionThemeItemRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsSelectionThemeItemRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].themeId` | `Long` | 关联对象编号 `themeId` [待补充业务语义] |
| `data.list[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.list[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.list[].goodsId` | `String` | 平台商品编号 |
| `data.list[].goodsSign` | `String` | 业务字段 `goodsSign` [待补充业务语义] |
| `data.list[].title` | `String` | 标题 |
| `data.list[].mainPic` | `String` | 业务字段 `mainPic` [待补充业务语义] |
| `data.list[].originalPrice` | `BigDecimal` | 业务字段 `originalPrice` [待补充业务语义] |
| `data.list[].actualPrice` | `BigDecimal` | 业务字段 `actualPrice` [待补充业务语义] |
| `data.list[].couponPrice` | `BigDecimal` | 业务字段 `couponPrice` [待补充业务语义] |
| `data.list[].commissionRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.list[].commissionAmount` | `BigDecimal` | 业务字段 `commissionAmount` [待补充业务语义] |
| `data.list[].monthSales` | `Long` | 业务字段 `monthSales` [待补充业务语义] |
| `data.list[].shopName` | `String` | 业务字段 `shopName` [待补充业务语义] |
| `data.list[].brandName` | `String` | 业务字段 `brandName` [待补充业务语义] |
| `data.list[].categoryName` | `String` | 业务字段 `categoryName` [待补充业务语义] |
| `data.list[].activityTag` | `String` | 业务字段 `activityTag` [待补充业务语义] |
| `data.list[].rankTag` | `String` | 业务字段 `rankTag` [待补充业务语义] |
| `data.list[].sellingPoint` | `String` | 业务字段 `sellingPoint` [待补充业务语义] |
| `data.list[].recommendScore` | `BigDecimal` | 业务字段 `recommendScore` [待补充业务语义] |
| `data.list[].recommendReason` | `String` | 业务字段 `recommendReason` [待补充业务语义] |
| `data.list[].topFlag` | `Integer` | 业务字段 `topFlag` [待补充业务语义] |
| `data.list[].manualAdjusted` | `Integer` | 业务字段 `manualAdjusted` [待补充业务语义] |
| `data.list[].status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.list[].sourceType` | `String` | 业务字段 `sourceType` [待补充业务语义] |
| `data.list[].itemLink` | `String` | 业务字段 `itemLink` [待补充业务语义] |
| `data.list[].snapshotTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].sort` | `Integer` | 排序值 |
| `data.list[].priceTrackStatus` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `data.list[].priceTrackTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/selection-theme/items/page?pageNo=1&pageSize=10&themeId=1001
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
        "themeId": 1001,
        "platformCode": "taobao",
        "vendorCode": "dataoke",
        "goodsId": "example",
        "goodsSign": "example",
        "title": "示例名称",
        "mainPic": "example",
        "originalPrice": 19.9,
        "actualPrice": 19.9,
        "couponPrice": 19.9,
        "commissionRate": 0.15,
        "commissionAmount": 19.9,
        "monthSales": 100,
        "shopName": "示例名称",
        "brandName": "示例名称",
        "categoryName": "示例名称",
        "activityTag": "example"
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.16 人工导入主题商品快照

- **接口名称与用途**：人工导入主题商品快照
- **HTTP 方法与完整路径**：`POST /admin-api/cps/selection-theme/items/import`
- **源码定位**：`CpsSelectionThemeController#importItems`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `themeId` | Body | `Long` | 是 | @NotNull(主题ID不能为空) | 主题ID |
| `sourceType` | Body | `String` | 否 | 无 | 来源类型 |
| `items` | Body | `List<ImportItem>` | 是 | @Valid, @NotEmpty(导入商品不能为空) | 导入商品列表 |
| `items[].platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `items[].vendorCode` | Body | `String` | 否 | 无 | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `items[].goodsId` | Body | `String` | 是 | @NotBlank(商品ID不能为空) | 平台商品编号 |
| `items[].goodsSign` | Body | `String` | 否 | 无 | 业务字段 `goodsSign` [待补充业务语义] |
| `items[].title` | Body | `String` | 否 | 无 | 标题 |
| `items[].mainPic` | Body | `String` | 否 | 无 | 业务字段 `mainPic` [待补充业务语义] |
| `items[].originalPrice` | Body | `BigDecimal` | 否 | 无 | 业务字段 `originalPrice` [待补充业务语义] |
| `items[].actualPrice` | Body | `BigDecimal` | 否 | 无 | 业务字段 `actualPrice` [待补充业务语义] |
| `items[].couponPrice` | Body | `BigDecimal` | 否 | 无 | 业务字段 `couponPrice` [待补充业务语义] |
| `items[].commissionRate` | Body | `BigDecimal` | 否 | 无 | 比例/比率字段 [待补充业务语义] |
| `items[].commissionAmount` | Body | `BigDecimal` | 否 | 无 | 业务字段 `commissionAmount` [待补充业务语义] |
| `items[].monthSales` | Body | `Long` | 否 | 无 | 业务字段 `monthSales` [待补充业务语义] |
| `items[].shopName` | Body | `String` | 否 | 无 | 业务字段 `shopName` [待补充业务语义] |
| `items[].brandName` | Body | `String` | 否 | 无 | 业务字段 `brandName` [待补充业务语义] |
| `items[].categoryName` | Body | `String` | 否 | 无 | 业务字段 `categoryName` [待补充业务语义] |
| `items[].activityTag` | Body | `String` | 否 | 无 | 业务字段 `activityTag` [待补充业务语义] |
| `items[].rankTag` | Body | `String` | 否 | 无 | 业务字段 `rankTag` [待补充业务语义] |
| `items[].sellingPoint` | Body | `String` | 否 | 无 | 业务字段 `sellingPoint` [待补充业务语义] |
| `items[].recommendScore` | Body | `BigDecimal` | 否 | 无 | 业务字段 `recommendScore` [待补充业务语义] |
| `items[].recommendReason` | Body | `String` | 否 | 无 | 业务字段 `recommendReason` [待补充业务语义] |
| `items[].topFlag` | Body | `Integer` | 否 | 无 | 业务字段 `topFlag` [待补充业务语义] |
| `items[].status` | Body | `String` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `items[].itemLink` | Body | `String` | 否 | 无 | 业务字段 `itemLink` [待补充业务语义] |
| `items[].sort` | Body | `Integer` | 否 | 无 | 排序值 |
| `items[].rawData` | Body | `String` | 否 | 无 | 业务字段 `rawData` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<Integer>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Integer` | 返回的计数值/状态码 |
- **请求 / 响应 JSON 示例**：

```json
{
  "themeId": 1001,
  "sourceType": "example",
  "items": [
    {
      "platformCode": "taobao",
      "vendorCode": "dataoke",
      "goodsId": "example",
      "goodsSign": "example",
      "title": "示例名称",
      "mainPic": "example",
      "originalPrice": 19.9,
      "actualPrice": 19.9,
      "couponPrice": 19.9,
      "commissionRate": 0.15,
      "commissionAmount": 19.9,
      "monthSales": 100,
      "shopName": "示例名称",
      "brandName": "示例名称",
      "categoryName": "示例名称",
      "activityTag": "example",
      "rankTag": "example",
      "sellingPoint": "example"
    }
  ]
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.17 更新主题商品排序

- **接口名称与用途**：更新主题商品排序
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/selection-theme/items/sort`
- **源码定位**：`CpsSelectionThemeController#updateItemSort`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `themeId` | Body | `Long` | 是 | @NotNull(主题ID不能为空) | 关联对象编号 `themeId` [待补充业务语义] |
| `items` | Body | `List<SortItem>` | 是 | @Valid, @NotEmpty(排序商品不能为空) | 业务字段 `items` [待补充业务语义] |
| `items[].id` | Body | `Long` | 是 | @NotNull(商品快照ID不能为空) | 主键编号 |
| `items[].sort` | Body | `Integer` | 否 | 无 | 排序值 |
| `items[].topFlag` | Body | `Integer` | 否 | 无 | 业务字段 `topFlag` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "themeId": 1001,
  "items": [
    {
      "id": 1001,
      "sort": 1,
      "topFlag": 1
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
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.18 更新主题商品状态

- **接口名称与用途**：更新主题商品状态
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/selection-theme/items/status`
- **源码定位**：`CpsSelectionThemeController#updateItemStatus`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `ids` | Body | `List<Long>` | 是 | @NotEmpty(商品快照ID不能为空) | 关联对象编号列表 `ids` [待补充业务语义] |
| `status` | Body | `String` | 是 | @NotBlank(商品状态不能为空) | 状态码 [具体枚举见业务模块说明] |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "ids": [
    1001
  ],
  "status": "SUCCESS"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.19 删除主题商品快照

- **接口名称与用途**：删除主题商品快照
- **HTTP 方法与完整路径**：`DELETE /admin-api/cps/selection-theme/items/delete`
- **源码定位**：`CpsSelectionThemeController#deleteItem`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:update')")`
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
DELETE /admin-api/cps/selection-theme/items/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.20 获得大促主题模板

- **接口名称与用途**：获得大促主题模板
- **HTTP 方法与完整路径**：`GET /admin-api/cps/selection-theme/templates`
- **源码定位**：`CpsSelectionThemeController#listPromotionTemplates`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:query')")`
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<CpsSelectionThemeTemplateRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpsSelectionThemeTemplateRespVO>` | 返回列表 |
| `data[].templateCode` | `String` | 业务字段 `templateCode` [待补充业务语义] |
| `data[].themeName` | `String` | 业务字段 `themeName` [待补充业务语义] |
| `data[].promotionEvent` | `String` | 业务字段 `promotionEvent` [待补充业务语义] |
| `data[].description` | `String` | 业务字段 `description` [待补充业务语义] |
| `data[].tags` | `String` | 业务字段 `tags` [待补充业务语义] |
| `data[].ruleJson` | `String` | 业务字段 `ruleJson` [待补充业务语义] |
| `data[].aiPrompt` | `String` | 业务字段 `aiPrompt` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/selection-theme/templates
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "templateCode": "DEMO_CODE",
      "themeName": "示例名称",
      "promotionEvent": "example",
      "description": "example",
      "tags": "example",
      "ruleJson": "example",
      "aiPrompt": "帮我找一款 200 元以内高返利无线耳机"
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.21 按大促模板创建主题草稿

- **接口名称与用途**：按大促模板创建主题草稿
- **HTTP 方法与完整路径**：`POST /admin-api/cps/selection-theme/templates/create`
- **源码定位**：`CpsSelectionThemeController#createFromTemplate`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `templateCode` | Body | `String` | 是 | @NotBlank(模板编码不能为空) | 业务字段 `templateCode` [待补充业务语义] |
| `themeCode` | Body | `String` | 否 | 无 | 主题编码，不填自动生成 |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "templateCode": "DEMO_CODE",
  "themeCode": "DEMO_CODE"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.22 刷新 AI 保存条件

- **接口名称与用途**：刷新 AI 保存条件
- **HTTP 方法与完整路径**：`POST /admin-api/cps/selection-theme/ai-saved-filters/refresh`
- **源码定位**：`CpsSelectionThemeController#refreshAiSavedFilter`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsSelectionThemeOperationRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsSelectionThemeOperationRespVO` | 返回对象 |
| `data.themeId` | `Long` | 关联对象编号 `themeId` [待补充业务语义] |
| `data.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.pulledCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.importedCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.message` | `String` | 业务字段 `message` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
POST /admin-api/cps/selection-theme/ai-saved-filters/refresh?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "themeId": 1001,
    "status": "SUCCESS",
    "pulledCount": 1,
    "importedCount": 1,
    "message": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.23 查询 AI 选品人工复核记录

- **接口名称与用途**：查询 AI 选品人工复核记录
- **HTTP 方法与完整路径**：`GET /admin-api/cps/selection-theme/ai-reviews/list`
- **源码定位**：`CpsSelectionThemeController#listAiReviews`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `reviewContextId` | Query | `String` | 是 | 无 | 关联对象编号 `reviewContextId` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<List<CpsSelectionAiReviewRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpsSelectionAiReviewRespVO>` | 返回列表 |
| `data[].id` | `Long` | 主键编号 |
| `data[].reviewContextId` | `String` | 关联对象编号 `reviewContextId` [待补充业务语义] |
| `data[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data[].goodsId` | `String` | 平台商品编号 |
| `data[].goodsSign` | `String` | 业务字段 `goodsSign` [待补充业务语义] |
| `data[].title` | `String` | 标题 |
| `data[].mainPic` | `String` | 业务字段 `mainPic` [待补充业务语义] |
| `data[].reviewStatus` | `String` | 业务字段 `reviewStatus` [待补充业务语义] |
| `data[].reviewerId` | `Long` | 关联对象编号 `reviewerId` [待补充业务语义] |
| `data[].reviewTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data[].remark` | `String` | 备注说明 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/selection-theme/ai-reviews/list?reviewContextId=example
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1001,
      "reviewContextId": "example",
      "platformCode": "taobao",
      "vendorCode": "dataoke",
      "goodsId": "example",
      "goodsSign": "example",
      "title": "示例名称",
      "mainPic": "example",
      "reviewStatus": "SUCCESS",
      "reviewerId": 1001,
      "reviewTime": 1764576000000,
      "remark": "example"
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 1.1.4.24 记录 AI 选品人工复核结果

- **接口名称与用途**：记录 AI 选品人工复核结果
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/selection-theme/ai-reviews`
- **源码定位**：`CpsSelectionThemeController#upsertAiReview`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `reviewContextId` | Body | `String` | 是 | @NotBlank(复核上下文不能为空), @Size(max = 128, message = "复核上下文长度不能超过 128 个字符") | 关联对象编号 `reviewContextId` [待补充业务语义] |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空), @Size(max = 32, message = "平台编码长度不能超过 32 个字符") | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `vendorCode` | Body | `String` | 否 | @Size(max = 32, message = "供应商编码长度不能超过 32 个字符") | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `goodsId` | Body | `String` | 是 | @NotBlank(商品 ID 不能为空), @Size(max = 128, message = "商品 ID 长度不能超过 128 个字符") | 平台商品编号 |
| `goodsSign` | Body | `String` | 否 | @Size(max = 255, message = "商品签名长度不能超过 255 个字符") | 业务字段 `goodsSign` [待补充业务语义] |
| `title` | Body | `String` | 否 | @Size(max = 255, message = "商品标题长度不能超过 255 个字符") | 标题 |
| `mainPic` | Body | `String` | 否 | @Size(max = 1024, message = "商品主图长度不能超过 1024 个字符") | 业务字段 `mainPic` [待补充业务语义] |
| `reviewStatus` | Body | `String` | 是 | @NotBlank(复核状态不能为空), @Pattern(regexp = "CONFIRMED\|WITHDRAWN", message = "复核状态仅支持 CONFIRMED 或 WITHDRAWN") | 业务字段 `reviewStatus` [待补充业务语义] |
| `remark` | Body | `String` | 否 | @Size(max = 500, message = "复核备注长度不能超过 500 个字符") | 备注说明 |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "reviewContextId": "example",
  "platformCode": "taobao",
  "vendorCode": "dataoke",
  "goodsId": "example",
  "goodsSign": "example",
  "title": "示例名称",
  "mainPic": "example",
  "reviewStatus": "SUCCESS",
  "remark": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 1.1.4.25 更新选品商品价格趋势跟踪状态

- **接口名称与用途**：更新选品商品价格趋势跟踪状态
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/selection-theme/items/price-track-status`
- **源码定位**：`CpsSelectionThemeController#updateItemPriceTrackStatus`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 商品快照ID |
| `platformCode` | Body | `String` | 否 | 无 | 平台编码 |
| `goodsId` | Body | `String` | 否 | 无 | 商品ID |
| `vendorCode` | Body | `String` | 否 | 无 | 供应商编码 |
| `title` | Body | `String` | 否 | 无 | 商品标题 |
| `mainPic` | Body | `String` | 否 | 无 | 商品主图 |
| `actualPrice` | Body | `BigDecimal` | 否 | 无 | 券后价（元） |
| `originalPrice` | Body | `BigDecimal` | 否 | 无 | 原价（元） |
| `couponPrice` | Body | `BigDecimal` | 否 | 无 | 优惠券（元） |
| `priceTrackStatus` | Body | `Integer` | 是 | @NotNull(价格跟踪状态不能为空) | 价格跟踪状态：0关闭 1开启 |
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
  "platformCode": "taobao",
  "goodsId": "654321",
  "vendorCode": "dataoke",
  "title": "示例名称",
  "mainPic": "example",
  "actualPrice": 19.9,
  "originalPrice": 19.9,
  "couponPrice": 19.9,
  "priceTrackStatus": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.26 批量更新选品商品价格趋势跟踪状态

- **接口名称与用途**：批量更新选品商品价格趋势跟踪状态
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/selection-theme/items/price-track-status/batch`
- **源码定位**：`CpsSelectionThemeController#batchUpdateItemPriceTrackStatus`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `ids` | Body | `List<Long>` | 是 | @NotEmpty(商品快照ID列表不能为空) | 商品快照ID列表 |
| `priceTrackStatus` | Body | `Integer` | 是 | @NotNull(价格跟踪状态不能为空) | 价格跟踪状态：0关闭 1开启 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "ids": [
    1001
  ],
  "priceTrackStatus": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.27 手动触发选品商品价格抓取

- **接口名称与用途**：手动触发选品商品价格抓取
- **HTTP 方法与完整路径**：`POST /admin-api/cps/selection-theme/items/pull-price`
- **源码定位**：`CpsSelectionThemeController#pullItemPrice`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 选品商品快照ID |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGoodsPricePointVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGoodsPricePointVO` | 返回对象 |
| `data.id` | `Long` | 快照ID |
| `data.snapshotTime` | `LocalDateTime` | 快照时间 |
| `data.endTime` | `LocalDateTime` | 价格维持截止时间（若价格未变动则顺延） |
| `data.actualPrice` | `BigDecimal` | 券后价（元） |
| `data.originalPrice` | `BigDecimal` | 原价（元） |
| `data.couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `data.commissionRate` | `BigDecimal` | 佣金率（%） |
| `data.commissionAmount` | `BigDecimal` | 预估佣金（元） |
| `data.monthSales` | `Long` | 近30天销量 |
| `data.shopName` | `String` | 店铺名称 |
| `data.activityTag` | `String` | 活动标签 |
- **请求 / 响应 JSON 示例**：

```http
POST /admin-api/cps/selection-theme/items/pull-price?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 100,
    "snapshotTime": 1764576000000,
    "endTime": 1764576000000,
    "actualPrice": 29.9,
    "originalPrice": 59.9,
    "couponPrice": 30.0,
    "commissionRate": 20.5,
    "commissionAmount": 6.13,
    "monthSales": 15000,
    "shopName": "旗舰店",
    "activityTag": "聚划算"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

#### 1.1.4.28 查询选品商品价格趋势

- **接口名称与用途**：查询选品商品价格趋势
- **HTTP 方法与完整路径**：`GET /admin-api/cps/selection-theme/items/price-trend`
- **源码定位**：`CpsSelectionThemeController#getPriceTrend`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/selection/CpsSelectionThemeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:selection-theme:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `selectionItemId` | Query | `Long` | 否 | 无 | 关联对象编号 `selectionItemId` [待补充业务语义] |
| `platformCode` | Query | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `goodsId` | Query | `String` | 否 | 无 | 平台商品编号 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGoodsPriceTrendRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGoodsPriceTrendRespVO` | 返回对象 |
| `data.trackStatus` | `Integer` | 价格跟踪状态：0未开启 1已开启 |
| `data.selectionItemId` | `Long` | 选品库商品快照ID |
| `data.goodsId` | `String` | 商品ID |
| `data.platformCode` | `String` | 平台编码 |
| `data.vendorCode` | `String` | 供应商编码 |
| `data.title` | `String` | 商品标题 |
| `data.currentPrice` | `BigDecimal` | 当前券后价（元） |
| `data.originalPrice` | `BigDecimal` | 当前原价（元） |
| `data.couponPrice` | `BigDecimal` | 当前优惠券（元） |
| `data.minPrice` | `BigDecimal` | 历史最低券后价（元） |
| `data.maxPrice` | `BigDecimal` | 历史最高券后价（元） |
| `data.avgPrice` | `BigDecimal` | 历史平均券后价（元） |
| `data.priceChange` | `BigDecimal` | 价格变动金额（元，最新相较最初；负为降价，正为涨价） |
| `data.lastTrackTime` | `LocalDateTime` | 最近一次价格跟踪抓取时间 |
| `data.historyList` | `List<CpsGoodsPricePointVO>` | 价格趋势走势数据序列 |
| `data.historyList[].id` | `Long` | 快照ID |
| `data.historyList[].snapshotTime` | `LocalDateTime` | 快照时间 |
| `data.historyList[].endTime` | `LocalDateTime` | 价格维持截止时间（若价格未变动则顺延） |
| `data.historyList[].actualPrice` | `BigDecimal` | 券后价（元） |
| `data.historyList[].originalPrice` | `BigDecimal` | 原价（元） |
| `data.historyList[].couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `data.historyList[].commissionRate` | `BigDecimal` | 佣金率（%） |
| `data.historyList[].commissionAmount` | `BigDecimal` | 预估佣金（元） |
| `data.historyList[].monthSales` | `Long` | 近30天销量 |
| `data.historyList[].shopName` | `String` | 店铺名称 |
| `data.historyList[].activityTag` | `String` | 活动标签 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/selection-theme/items/price-trend?selectionItemId=1001&platformCode=taobao&goodsId=example
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "trackStatus": 1,
    "selectionItemId": 1024,
    "goodsId": "654321",
    "platformCode": "taobao",
    "vendorCode": "dataoke",
    "title": "示例名称",
    "currentPrice": 29.9,
    "originalPrice": 59.9,
    "couponPrice": 30.0,
    "minPrice": 24.9,
    "maxPrice": 39.9,
    "avgPrice": 31.5,
    "priceChange": -5.0,
    "lastTrackTime": 1764576000000,
    "historyList": [
      {
        "id": 100,
        "snapshotTime": 1764576000000,
        "endTime": 1764576000000,
        "actualPrice": 29.9,
        "originalPrice": 59.9,
        "couponPrice": 30.0,
        "commissionRate": 20.5,
        "commissionAmount": 6.13,
        "monthSales": 15000,
        "shopName": "旗舰店",
        "activityTag": "聚划算"
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：选品主题及主题商品快照仅用于运营推荐与活动展示，不直接参与订单归因、返利结算、冻结/扣减、提现或 Token 兑换。

### 1.1.5 CpsCouponPoolController（管理后台 - CPS券池）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/couponpool/CpsCouponPoolController.java` ｜ 接口数：**3**

#### 1.1.5.1 分页查询券池

- **接口名称与用途**：分页查询券池
- **HTTP 方法与完整路径**：`GET /admin-api/cps/coupon-pool/page`
- **源码定位**：`CpsCouponPoolController#getCouponPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/couponpool/CpsCouponPoolController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:coupon-pool:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `platformCode` | Query | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `vendorCode` | Query | `String` | 否 | 无 | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `externalGoodsId` | Query | `String` | 否 | 无 | 关联对象编号 `externalGoodsId` [待补充业务语义] |
| `status` | Query | `String` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `sourceType` | Query | `String` | 否 | 无 | 业务字段 `sourceType` [待补充业务语义] |
| `activityId` | Query | `Long` | 否 | 无 | 关联对象编号 `activityId` [待补充业务语义] |
| `themeId` | Query | `Long` | 否 | 无 | 关联对象编号 `themeId` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsCouponPoolRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsCouponPoolRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].masterId` | `Long` | 关联对象编号 `masterId` [待补充业务语义] |
| `data.list[].sourceMappingId` | `Long` | 关联对象编号 `sourceMappingId` [待补充业务语义] |
| `data.list[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.list[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.list[].externalGoodsId` | `String` | 关联对象编号 `externalGoodsId` [待补充业务语义] |
| `data.list[].goodsSign` | `String` | 业务字段 `goodsSign` [待补充业务语义] |
| `data.list[].couponId` | `String` | 关联对象编号 `couponId` [待补充业务语义] |
| `data.list[].couponName` | `String` | 业务字段 `couponName` [待补充业务语义] |
| `data.list[].couponAmount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `data.list[].thresholdAmount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `data.list[].startTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].endTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].stockTotal` | `Integer` | 业务字段 `stockTotal` [待补充业务语义] |
| `data.list[].stockRemain` | `Integer` | 业务字段 `stockRemain` [待补充业务语义] |
| `data.list[].status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.list[].sourceType` | `String` | 业务字段 `sourceType` [待补充业务语义] |
| `data.list[].activityId` | `Long` | 关联对象编号 `activityId` [待补充业务语义] |
| `data.list[].themeId` | `Long` | 关联对象编号 `themeId` [待补充业务语义] |
| `data.list[].lastSyncTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/coupon-pool/page?pageNo=1&pageSize=10&platformCode=taobao&vendorCode=dataoke&externalGoodsId=example&status=SUCCESS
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
        "masterId": 1001,
        "sourceMappingId": 1001,
        "platformCode": "taobao",
        "vendorCode": "dataoke",
        "externalGoodsId": "example",
        "goodsSign": "example",
        "couponId": "example",
        "couponName": "示例名称",
        "couponAmount": 19900,
        "thresholdAmount": 19900,
        "startTime": 1764576000000,
        "endTime": 1764576000000,
        "stockTotal": 1,
        "stockRemain": 1,
        "status": "SUCCESS",
        "sourceType": "example",
        "activityId": 1001
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.1.5.2 保存券池记录

- **接口名称与用途**：保存券池记录
- **HTTP 方法与完整路径**：`POST /admin-api/cps/coupon-pool/save`
- **源码定位**：`CpsCouponPoolController#saveCoupon`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/couponpool/CpsCouponPoolController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:coupon-pool:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键编号 |
| `masterId` | Body | `Long` | 否 | 无 | 关联对象编号 `masterId` [待补充业务语义] |
| `sourceMappingId` | Body | `Long` | 否 | 无 | 关联对象编号 `sourceMappingId` [待补充业务语义] |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `vendorCode` | Body | `String` | 否 | 无 | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `externalGoodsId` | Body | `String` | 是 | @NotBlank(外部商品ID不能为空) | 关联对象编号 `externalGoodsId` [待补充业务语义] |
| `goodsSign` | Body | `String` | 否 | 无 | 业务字段 `goodsSign` [待补充业务语义] |
| `couponId` | Body | `String` | 否 | 无 | 关联对象编号 `couponId` [待补充业务语义] |
| `couponName` | Body | `String` | 否 | 无 | 业务字段 `couponName` [待补充业务语义] |
| `couponAmount` | Body | `Integer` | 否 | 无 | 金额字段（单位：分）[待补充业务语义] |
| `thresholdAmount` | Body | `Integer` | 否 | 无 | 金额字段（单位：分）[待补充业务语义] |
| `startTime` | Body | `LocalDateTime` | 否 | 无 | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `endTime` | Body | `LocalDateTime` | 否 | 无 | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `stockTotal` | Body | `Integer` | 否 | 无 | 业务字段 `stockTotal` [待补充业务语义] |
| `stockRemain` | Body | `Integer` | 否 | 无 | 业务字段 `stockRemain` [待补充业务语义] |
| `status` | Body | `String` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `sourceType` | Body | `String` | 否 | 无 | 业务字段 `sourceType` [待补充业务语义] |
| `activityId` | Body | `Long` | 否 | 无 | 关联对象编号 `activityId` [待补充业务语义] |
| `themeId` | Body | `Long` | 否 | 无 | 关联对象编号 `themeId` [待补充业务语义] |
| `lastSyncTime` | Body | `LocalDateTime` | 否 | 无 | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `rawData` | Body | `String` | 否 | 无 | 业务字段 `rawData` [待补充业务语义] |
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
  "masterId": 1001,
  "sourceMappingId": 1001,
  "platformCode": "taobao",
  "vendorCode": "dataoke",
  "externalGoodsId": "example",
  "goodsSign": "example",
  "couponId": "example",
  "couponName": "示例名称",
  "couponAmount": 19900,
  "thresholdAmount": 19900,
  "startTime": 1764576000000,
  "endTime": 1764576000000,
  "stockTotal": 1,
  "stockRemain": 1,
  "status": "SUCCESS",
  "sourceType": "example",
  "activityId": 1001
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

#### 1.1.5.3 查询商品可用券

- **接口名称与用途**：查询商品可用券
- **HTTP 方法与完整路径**：`GET /admin-api/cps/coupon-pool/usable-list`
- **源码定位**：`CpsCouponPoolController#listUsableCoupons`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/couponpool/CpsCouponPoolController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:coupon-pool:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Query | `String` | 是 | @NotBlank(平台编码不能为空) | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `vendorCode` | Query | `String` | 否 | 无 | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `externalGoodsId` | Query | `String` | 是 | @NotBlank(外部商品ID不能为空) | 关联对象编号 `externalGoodsId` [待补充业务语义] |
| `goodsSign` | Query | `String` | 否 | 无 | 业务字段 `goodsSign` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<List<CpsCouponPoolRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpsCouponPoolRespVO>` | 返回列表 |
| `data[].id` | `Long` | 主键编号 |
| `data[].masterId` | `Long` | 关联对象编号 `masterId` [待补充业务语义] |
| `data[].sourceMappingId` | `Long` | 关联对象编号 `sourceMappingId` [待补充业务语义] |
| `data[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data[].externalGoodsId` | `String` | 关联对象编号 `externalGoodsId` [待补充业务语义] |
| `data[].goodsSign` | `String` | 业务字段 `goodsSign` [待补充业务语义] |
| `data[].couponId` | `String` | 关联对象编号 `couponId` [待补充业务语义] |
| `data[].couponName` | `String` | 业务字段 `couponName` [待补充业务语义] |
| `data[].couponAmount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `data[].thresholdAmount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `data[].startTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data[].endTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data[].stockTotal` | `Integer` | 业务字段 `stockTotal` [待补充业务语义] |
| `data[].stockRemain` | `Integer` | 业务字段 `stockRemain` [待补充业务语义] |
| `data[].status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data[].sourceType` | `String` | 业务字段 `sourceType` [待补充业务语义] |
| `data[].activityId` | `Long` | 关联对象编号 `activityId` [待补充业务语义] |
| `data[].themeId` | `Long` | 关联对象编号 `themeId` [待补充业务语义] |
| `data[].lastSyncTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/coupon-pool/usable-list?platformCode=taobao&vendorCode=dataoke&externalGoodsId=example&goodsSign=example
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1001,
      "masterId": 1001,
      "sourceMappingId": 1001,
      "platformCode": "taobao",
      "vendorCode": "dataoke",
      "externalGoodsId": "example",
      "goodsSign": "example",
      "couponId": "example",
      "couponName": "示例名称",
      "couponAmount": 19900,
      "thresholdAmount": 19900,
      "startTime": 1764576000000,
      "endTime": 1764576000000,
      "stockTotal": 1,
      "stockRemain": 1,
      "status": "SUCCESS",
      "sourceType": "example",
      "activityId": 1001
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

## 1.2 活动与营销（返利活动 / 营销短链 / 点击事件 / 营销漏斗 / 增长分析）

### 1.2.1 CpsRebateActivityController（管理后台 - CPS返利活动广场）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/activity/CpsRebateActivityController.java` ｜ 接口数：**10**

#### 1.2.1.1 创建返利活动

- **接口名称与用途**：创建返利活动
- **HTTP 方法与完整路径**：`POST /admin-api/cps/rebate-activity/create`
- **源码定位**：`CpsRebateActivityController#createActivity`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/activity/CpsRebateActivityController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-activity:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键ID |
| `activityName` | Body | `String` | 是 | @NotBlank(活动名称不能为空) | 活动名称 |
| `activityType` | Body | `String` | 是 | @NotBlank(专题类型不能为空) | 专题类型 |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `mainPic` | Body | `String` | 否 | 无 | 活动主图 |
| `shortDesc` | Body | `String` | 否 | 无 | 短描述 |
| `rebateDesc` | Body | `String` | 否 | 无 | 返利文案 |
| `billingType` | Body | `String` | 否 | 无 | 计费类型 |
| `promotionCount` | Body | `Integer` | 否 | 无 | 推广数 |
| `sourceType` | Body | `String` | 否 | 无 | 来源类型 |
| `externalActivityId` | Body | `String` | 否 | 无 | 外部活动ID |
| `tagText` | Body | `String` | 否 | 无 | 标签文案 |
| `jumpType` | Body | `String` | 是 | @NotBlank(跳转类型不能为空) | 跳转类型 |
| `jumpUrl` | Body | `String` | 否 | 无 | 跳转地址 |
| `searchKeyword` | Body | `String` | 否 | 无 | 搜索关键词 |
| `sort` | Body | `Integer` | 是 | @NotNull(排序不能为空) | 排序 |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空) | 状态（0禁用 1启用） |
| `startTime` | Body | `LocalDateTime` | 否 | 无 | 上线时间 |
| `endTime` | Body | `LocalDateTime` | 否 | 无 | 下线时间 |
| `remark` | Body | `String` | 否 | 无 | 备注 |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1,
  "activityName": "淘宝闪购外卖红包",
  "activityType": "外卖",
  "platformCode": "eleme",
  "mainPic": "example",
  "shortDesc": "example",
  "rebateDesc": "example",
  "billingType": "CPS",
  "promotionCount": 1405,
  "sourceType": "configured",
  "externalActivityId": "example",
  "tagText": "热",
  "jumpType": "search",
  "jumpUrl": "https://s.click.taobao.com/demo123",
  "searchKeyword": "无线蓝牙耳机",
  "sort": 1,
  "status": 1,
  "startTime": 1764576000000
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利活动卡片配置仅用于活动展示与合规跳转，跳转配置不合法将返回 `1100015001`（`REBATE_ACTIVITY_JUMP_INVALID`）。

#### 1.2.1.2 更新返利活动

- **接口名称与用途**：更新返利活动
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/rebate-activity/update`
- **源码定位**：`CpsRebateActivityController#updateActivity`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/activity/CpsRebateActivityController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-activity:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键ID |
| `activityName` | Body | `String` | 是 | @NotBlank(活动名称不能为空) | 活动名称 |
| `activityType` | Body | `String` | 是 | @NotBlank(专题类型不能为空) | 专题类型 |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `mainPic` | Body | `String` | 否 | 无 | 活动主图 |
| `shortDesc` | Body | `String` | 否 | 无 | 短描述 |
| `rebateDesc` | Body | `String` | 否 | 无 | 返利文案 |
| `billingType` | Body | `String` | 否 | 无 | 计费类型 |
| `promotionCount` | Body | `Integer` | 否 | 无 | 推广数 |
| `sourceType` | Body | `String` | 否 | 无 | 来源类型 |
| `externalActivityId` | Body | `String` | 否 | 无 | 外部活动ID |
| `tagText` | Body | `String` | 否 | 无 | 标签文案 |
| `jumpType` | Body | `String` | 是 | @NotBlank(跳转类型不能为空) | 跳转类型 |
| `jumpUrl` | Body | `String` | 否 | 无 | 跳转地址 |
| `searchKeyword` | Body | `String` | 否 | 无 | 搜索关键词 |
| `sort` | Body | `Integer` | 是 | @NotNull(排序不能为空) | 排序 |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空) | 状态（0禁用 1启用） |
| `startTime` | Body | `LocalDateTime` | 否 | 无 | 上线时间 |
| `endTime` | Body | `LocalDateTime` | 否 | 无 | 下线时间 |
| `remark` | Body | `String` | 否 | 无 | 备注 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1,
  "activityName": "淘宝闪购外卖红包",
  "activityType": "外卖",
  "platformCode": "eleme",
  "mainPic": "example",
  "shortDesc": "example",
  "rebateDesc": "example",
  "billingType": "CPS",
  "promotionCount": 1405,
  "sourceType": "configured",
  "externalActivityId": "example",
  "tagText": "热",
  "jumpType": "search",
  "jumpUrl": "https://s.click.taobao.com/demo123",
  "searchKeyword": "无线蓝牙耳机",
  "sort": 1,
  "status": 1,
  "startTime": 1764576000000
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利活动卡片配置仅用于活动展示与合规跳转，跳转配置不合法将返回 `1100015001`（`REBATE_ACTIVITY_JUMP_INVALID`）。

#### 1.2.1.3 删除返利活动

- **接口名称与用途**：删除返利活动
- **HTTP 方法与完整路径**：`DELETE /admin-api/cps/rebate-activity/delete`
- **源码定位**：`CpsRebateActivityController#deleteActivity`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/activity/CpsRebateActivityController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-activity:delete')")`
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
DELETE /admin-api/cps/rebate-activity/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利活动卡片配置仅用于活动展示与合规跳转，跳转配置不合法将返回 `1100015001`（`REBATE_ACTIVITY_JUMP_INVALID`）。

#### 1.2.1.4 清理当前租户已过期的返利活动

- **接口名称与用途**：清理当前租户已过期的返利活动
- **HTTP 方法与完整路径**：`DELETE /admin-api/cps/rebate-activity/delete-expired`
- **源码定位**：`CpsRebateActivityController#deleteExpiredActivities`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/activity/CpsRebateActivityController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-activity:delete')")`
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<Integer>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Integer` | 返回的计数值/状态码 |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/cps/rebate-activity/delete-expired
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利活动卡片配置仅用于活动展示与合规跳转，跳转配置不合法将返回 `1100015001`（`REBATE_ACTIVITY_JUMP_INVALID`）。

#### 1.2.1.5 获得返利活动

- **接口名称与用途**：获得返利活动
- **HTTP 方法与完整路径**：`GET /admin-api/cps/rebate-activity/get`
- **源码定位**：`CpsRebateActivityController#getActivity`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/activity/CpsRebateActivityController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-activity:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsRebateActivityRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsRebateActivityRespVO` | 返回对象 |
| `data.id` | `Long` | 主键ID |
| `data.activityName` | `String` | 活动名称 |
| `data.activityType` | `String` | 专题类型 |
| `data.platformCode` | `String` | 平台编码 |
| `data.mainPic` | `String` | 活动主图 |
| `data.shortDesc` | `String` | 短描述 |
| `data.rebateDesc` | `String` | 返利文案 |
| `data.billingType` | `String` | 计费类型 |
| `data.promotionCount` | `Integer` | 推广数 |
| `data.sourceType` | `String` | 来源类型 |
| `data.externalActivityId` | `String` | 外部活动ID |
| `data.tagText` | `String` | 标签文案 |
| `data.jumpType` | `String` | 跳转类型 |
| `data.jumpUrl` | `String` | 跳转地址 |
| `data.searchKeyword` | `String` | 搜索关键词 |
| `data.sort` | `Integer` | 排序 |
| `data.status` | `Integer` | 状态（0禁用 1启用） |
| `data.startTime` | `LocalDateTime` | 上线时间 |
| `data.endTime` | `LocalDateTime` | 下线时间 |
| `data.remark` | `String` | 备注 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/rebate-activity/get?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1,
    "activityName": "淘宝闪购外卖红包",
    "activityType": "外卖",
    "platformCode": "eleme",
    "mainPic": "example",
    "shortDesc": "example",
    "rebateDesc": "example",
    "billingType": "CPS",
    "promotionCount": 1405,
    "sourceType": "configured",
    "externalActivityId": "example",
    "tagText": "热",
    "jumpType": "search",
    "jumpUrl": "https://s.click.taobao.com/demo123",
    "searchKeyword": "无线蓝牙耳机",
    "sort": 1,
    "status": 1,
    "startTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利活动卡片配置仅用于活动展示与合规跳转，跳转配置不合法将返回 `1100015001`（`REBATE_ACTIVITY_JUMP_INVALID`）。

#### 1.2.1.6 获得返利活动分页

- **接口名称与用途**：获得返利活动分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/rebate-activity/page`
- **源码定位**：`CpsRebateActivityController#getActivityPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/activity/CpsRebateActivityController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-activity:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `activityName` | Query | `String` | 否 | 无 | 活动名称 |
| `activityType` | Query | `String` | 否 | 无 | 专题类型 |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `billingType` | Query | `String` | 否 | 无 | 计费类型 |
| `status` | Query | `Integer` | 否 | 无 | 状态 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsRebateActivityRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsRebateActivityRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键ID |
| `data.list[].activityName` | `String` | 活动名称 |
| `data.list[].activityType` | `String` | 专题类型 |
| `data.list[].platformCode` | `String` | 平台编码 |
| `data.list[].mainPic` | `String` | 活动主图 |
| `data.list[].shortDesc` | `String` | 短描述 |
| `data.list[].rebateDesc` | `String` | 返利文案 |
| `data.list[].billingType` | `String` | 计费类型 |
| `data.list[].promotionCount` | `Integer` | 推广数 |
| `data.list[].sourceType` | `String` | 来源类型 |
| `data.list[].externalActivityId` | `String` | 外部活动ID |
| `data.list[].tagText` | `String` | 标签文案 |
| `data.list[].jumpType` | `String` | 跳转类型 |
| `data.list[].jumpUrl` | `String` | 跳转地址 |
| `data.list[].searchKeyword` | `String` | 搜索关键词 |
| `data.list[].sort` | `Integer` | 排序 |
| `data.list[].status` | `Integer` | 状态（0禁用 1启用） |
| `data.list[].startTime` | `LocalDateTime` | 上线时间 |
| `data.list[].endTime` | `LocalDateTime` | 下线时间 |
| `data.list[].remark` | `String` | 备注 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/rebate-activity/page?pageNo=1&pageSize=10&activityName=淘宝闪购外卖红包&activityType=外卖&platformCode=meituan&billingType=CPS
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1,
        "activityName": "淘宝闪购外卖红包",
        "activityType": "外卖",
        "platformCode": "eleme",
        "mainPic": "example",
        "shortDesc": "example",
        "rebateDesc": "example",
        "billingType": "CPS",
        "promotionCount": 1405,
        "sourceType": "configured",
        "externalActivityId": "example",
        "tagText": "热",
        "jumpType": "search",
        "jumpUrl": "https://s.click.taobao.com/demo123",
        "searchKeyword": "无线蓝牙耳机",
        "sort": 1,
        "status": 1,
        "startTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利活动卡片配置仅用于活动展示与合规跳转，跳转配置不合法将返回 `1100015001`（`REBATE_ACTIVITY_JUMP_INVALID`）。

#### 1.2.1.7 获得当前启用返利活动列表

- **接口名称与用途**：获得当前启用返利活动列表
- **HTTP 方法与完整路径**：`GET /admin-api/cps/rebate-activity/list-enabled`
- **源码定位**：`CpsRebateActivityController#getEnabledActivityList`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/activity/CpsRebateActivityController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-activity:query')")`
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<CpsRebateActivityRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpsRebateActivityRespVO>` | 返回列表 |
| `data[].id` | `Long` | 主键ID |
| `data[].activityName` | `String` | 活动名称 |
| `data[].activityType` | `String` | 专题类型 |
| `data[].platformCode` | `String` | 平台编码 |
| `data[].mainPic` | `String` | 活动主图 |
| `data[].shortDesc` | `String` | 短描述 |
| `data[].rebateDesc` | `String` | 返利文案 |
| `data[].billingType` | `String` | 计费类型 |
| `data[].promotionCount` | `Integer` | 推广数 |
| `data[].sourceType` | `String` | 来源类型 |
| `data[].externalActivityId` | `String` | 外部活动ID |
| `data[].tagText` | `String` | 标签文案 |
| `data[].jumpType` | `String` | 跳转类型 |
| `data[].jumpUrl` | `String` | 跳转地址 |
| `data[].searchKeyword` | `String` | 搜索关键词 |
| `data[].sort` | `Integer` | 排序 |
| `data[].status` | `Integer` | 状态（0禁用 1启用） |
| `data[].startTime` | `LocalDateTime` | 上线时间 |
| `data[].endTime` | `LocalDateTime` | 下线时间 |
| `data[].remark` | `String` | 备注 |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/rebate-activity/list-enabled
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1,
      "activityName": "淘宝闪购外卖红包",
      "activityType": "外卖",
      "platformCode": "eleme",
      "mainPic": "example",
      "shortDesc": "example",
      "rebateDesc": "example",
      "billingType": "CPS",
      "promotionCount": 1405,
      "sourceType": "configured",
      "externalActivityId": "example",
      "tagText": "热",
      "jumpType": "search",
      "jumpUrl": "https://s.click.taobao.com/demo123",
      "searchKeyword": "无线蓝牙耳机",
      "sort": 1,
      "status": 1,
      "startTime": 1764576000000
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利活动卡片配置仅用于活动展示与合规跳转，跳转配置不合法将返回 `1100015001`（`REBATE_ACTIVITY_JUMP_INVALID`）。

#### 1.2.1.8 获得活动中心聚合卡片

- **接口名称与用途**：获得活动中心聚合卡片
- **HTTP 方法与完整路径**：`GET /admin-api/cps/rebate-activity/center`
- **源码定位**：`CpsRebateActivityController#getActivityCenter`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/activity/CpsRebateActivityController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-activity:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码，hot 表示热门全平台 |
| `sourceType` | Query | `String` | 否 | 无 | 活动来源/API 供应商，all 表示全部 |
| `billingType` | Query | `String` | 否 | 无 | 计费类型：CPS/CPA/CPS+CPA |
| `keyword` | Query | `String` | 否 | 无 | 搜索关键词 |
| `sortMode` | Query | `String` | 否 | 无 | 排序模式：hot/latest |
| `localLifeOnly` | Query | `Boolean` | 否 | 无 | 是否只看本地生活活动 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsRebateActivityCenterRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsRebateActivityCenterRespVO` | 返回对象 |
| `data.tabs` | `List<Tab>` | 平台/场景页签 |
| `data.tabs[].platformCode` | `String` | 平台编码 |
| `data.tabs[].platformName` | `String` | 平台名称 |
| `data.tabs[].platformLogo` | `String` | 平台 Logo |
| `data.tabs[].activityCount` | `Integer` | 活动数量 |
| `data.billingTypeOptions` | `List<Option>` | 计费类型选项 |
| `data.billingTypeOptions[].value` | `String` | 选项值 |
| `data.billingTypeOptions[].label` | `String` | 选项名称 |
| `data.billingTypeOptions[].count` | `Integer` | 活动数量 |
| `data.cards` | `List<Card>` | 活动卡片列表 |
| `data.cards[].id` | `Long` | 活动 ID |
| `data.cards[].activityName` | `String` | 活动名称 |
| `data.cards[].activityType` | `String` | 专题类型 |
| `data.cards[].platformCode` | `String` | 平台编码 |
| `data.cards[].platformName` | `String` | 平台名称 |
| `data.cards[].platformLogo` | `String` | 平台 Logo |
| `data.cards[].mainPic` | `String` | 活动主图 |
| `data.cards[].shortDesc` | `String` | 短描述 |
| `data.cards[].rebateDesc` | `String` | 返利/奖励文案 |
| `data.cards[].billingType` | `String` | 计费类型 |
| `data.cards[].promotionCount` | `Integer` | 推广数 |
| `data.cards[].sourceType` | `String` | 来源类型 |
| `data.cards[].externalActivityId` | `String` | 外部活动 ID |
| `data.cards[].tagText` | `String` | 标签文案 |
| `data.cards[].jumpType` | `String` | 跳转类型 |
| `data.cards[].jumpUrl` | `String` | 跳转地址 |
| `data.cards[].searchKeyword` | `String` | 搜索关键词 |
| `data.cards[].startTime` | `LocalDateTime` | 上线时间 |
| `data.cards[].endTime` | `LocalDateTime` | 下线时间 |
| `data.cards[].supportsList` | `Boolean` | 是否支持官方活动列表同步 |
| `data.cards[].supportsPromotionLink` | `Boolean` | 是否支持官方推广转链 |
| `data.cards[].supportsOrders` | `Boolean` | 是否支持订单同步 |
| `data.cards[].supportsMiniProgram` | `Boolean` | 是否支持小程序素材 |
| `data.cards[].supportsLocalLife` | `Boolean` | 是否本地生活活动 |
| `data.total` | `Long` | 总量 |
| `data.pageNo` | `Integer` | 页码 |
| `data.pageSize` | `Integer` | 每页条数 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/rebate-activity/center?pageNo=1&pageSize=10&platformCode=meituan&sourceType=dataoke&billingType=CPS&keyword=外卖
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "tabs": [
      {
        "platformCode": "taobao",
        "platformName": "taobao",
        "platformLogo": "taobao",
        "activityCount": 1
      }
    ],
    "billingTypeOptions": [
      {
        "value": "example",
        "label": "example",
        "count": 1
      }
    ],
    "cards": [
      {
        "id": 1001,
        "activityName": "示例名称",
        "activityType": "example",
        "platformCode": "taobao",
        "platformName": "taobao",
        "platformLogo": "taobao",
        "mainPic": "example",
        "shortDesc": "example",
        "rebateDesc": "example",
        "billingType": "example",
        "promotionCount": 1,
        "sourceType": "example",
        "externalActivityId": "example",
        "tagText": "example",
        "jumpType": "example",
        "jumpUrl": "https://s.click.taobao.com/demo123",
        "searchKeyword": "无线蓝牙耳机",
        "startTime": 1764576000000
      }
    ],
    "total": 100,
    "pageNo": 1,
    "pageSize": 10
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利活动卡片配置仅用于活动展示与合规跳转，跳转配置不合法将返回 `1100015001`（`REBATE_ACTIVITY_JUMP_INVALID`）。

#### 1.2.1.9 生成活动推广链接和文案

- **接口名称与用途**：生成活动推广链接和文案
- **HTTP 方法与完整路径**：`POST /admin-api/cps/rebate-activity/promotion`
- **源码定位**：`CpsRebateActivityController#generatePromotionContent`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/activity/CpsRebateActivityController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-activity:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `activityId` | Body | `Long` | 是 | @NotNull(活动 ID 不能为空) | 活动 ID |
| `memberId` | Body | `Long` | 否 | 无 | 归因会员 ID；为空时自动使用租户默认归因会员配置 |
| `adzoneId` | Body | `String` | 否 | 无 | 推广位 ID / PID |
| `channelTag` | Body | `String` | 否 | 无 | 渠道标识，用于文案标记 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsRebateActivityPromotionRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsRebateActivityPromotionRespVO` | 返回对象 |
| `data.linkStatus` | `String` | 生成状态 SUCCESS/INTERNAL_FALLBACK/FAILED |
| `data.linkType` | `String` | 链接类型 EXTERNAL_PROMOTION/INTERNAL_LANDING/NONE |
| `data.linkMessage` | `String` | 生成提示 |
| `data.attributionStatus` | `String` | 归因状态 MEMBER_TRACKED/CHANNEL_TRACKED/UNTRACKED |
| `data.attributionMessage` | `String` | 订单归因提示 |
| `data.activityId` | `Long` | 活动 ID |
| `data.activityName` | `String` | 活动名称 |
| `data.platformCode` | `String` | 平台编码 |
| `data.adzoneId` | `String` | 推广位 ID / PID |
| `data.channelTag` | `String` | 渠道标识 |
| `data.promotionUrl` | `String` | 可投放活动链接 |
| `data.tpwd` | `String` | 淘口令 |
| `data.longTpwd` | `String` | 长淘口令 |
| `data.promotionContent` | `String` | 可复制推广文案 |
- **请求 / 响应 JSON 示例**：

```json
{
  "activityId": 1001,
  "memberId": 1001,
  "adzoneId": "example",
  "channelTag": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "linkStatus": "https://s.click.taobao.com/demo123",
    "linkType": "https://s.click.taobao.com/demo123",
    "linkMessage": "https://s.click.taobao.com/demo123",
    "attributionStatus": "SUCCESS",
    "attributionMessage": "example",
    "activityId": 1001,
    "activityName": "示例名称",
    "platformCode": "taobao",
    "adzoneId": "example",
    "channelTag": "example",
    "promotionUrl": "https://s.click.taobao.com/demo123",
    "tpwd": "example",
    "longTpwd": "example",
    "promotionContent": "帮我找一款 200 元以内高返利无线耳机"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利活动卡片配置仅用于活动展示与合规跳转，跳转配置不合法将返回 `1100015001`（`REBATE_ACTIVITY_JUMP_INVALID`）。

#### 1.2.1.10 同步第三方返利活动

- **接口名称与用途**：同步第三方返利活动
- **HTTP 方法与完整路径**：`POST /admin-api/cps/rebate-activity/sync`
- **源码定位**：`CpsRebateActivityController#syncActivities`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/activity/CpsRebateActivityController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-activity:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `vendorCode` | Body | `String` | 是 | @NotBlank(供应商编码不能为空) | 供应商编码：all/dataoke/haodanku/jutuike，all 表示同步大淘客和好单库 |
| `platformCode` | Body | `String` | 否 | 无 | 平台编码 |
| `keyword` | Body | `String` | 否 | 无 | 搜索关键词 |
| `pageSize` | Body | `Integer` | 否 | 无 | 每页条数 |
| `maxPages` | Body | `Integer` | 否 | 无 | 最大同步页数；不传则同步到接口最后一页 |
| `activityMaterialIds` | Body | `java.util.List<@jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 112) String>` | 否 | @Size(max = 100) | 淘宝官方会场ID；留空自动从已同步会场、大淘客与好单库发现，最多100个 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsRebateActivitySyncRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsRebateActivitySyncRespVO` | 返回对象 |
| `data.insertedCount` | `Integer` | 新增数量 |
| `data.updatedCount` | `Integer` | 更新数量 |
| `data.skippedCount` | `Integer` | 跳过数量 |
| `data.warnings` | `java.util.List<String>` | 同步未完成的原因提示 |
- **请求 / 响应 JSON 示例**：

```json
{
  "vendorCode": "all",
  "platformCode": "taobao",
  "keyword": "618",
  "pageSize": 20,
  "maxPages": 1,
  "activityMaterialIds": null
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "insertedCount": 1,
    "updatedCount": 1,
    "skippedCount": 1,
    "warnings": null
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利活动卡片配置仅用于活动展示与合规跳转，跳转配置不合法将返回 `1100015001`（`REBATE_ACTIVITY_JUMP_INVALID`）。

### 1.2.2 CpsMarketingShortLinkController（管理后台 - CPS营销短链）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/marketing/CpsMarketingShortLinkController.java` ｜ 接口数：**2**

#### 1.2.2.1 创建营销短链

- **接口名称与用途**：创建营销短链
- **HTTP 方法与完整路径**：`POST /admin-api/cps/marketing-short-link/create`
- **源码定位**：`CpsMarketingShortLinkController#createShortLink`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/marketing/CpsMarketingShortLinkController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:marketing-short-link:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `targetUrl` | Body | `String` | 是 | @NotBlank(目标跳转链接不能为空) | 目标跳转链接 |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `vendorCode` | Body | `String` | 否 | 无 | 供应商编码 |
| `transferRecordId` | Body | `Long` | 否 | 无 | 已有转链记录ID |
| `campaignId` | Body | `String` | 否 | 无 | 营销活动ID |
| `creativeId` | Body | `String` | 否 | 无 | 素材ID |
| `channelCode` | Body | `String` | 否 | 无 | 渠道编码 |
| `memberAttributionKey` | Body | `String` | 否 | 无 | 会员归因键，仅用于服务端计算摘要，不落库明文 |
| `expireTime` | Body | `LocalDateTime` | 否 | 无 | 过期时间 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsMarketingShortLinkRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsMarketingShortLinkRespVO` | 返回对象 |
| `data.id` | `Long` | 短链ID |
| `data.shortCode` | `String` | 短码 |
| `data.targetUrl` | `String` | 目标跳转链接 |
| `data.platformCode` | `String` | 平台编码 |
| `data.vendorCode` | `String` | 供应商编码 |
| `data.transferRecordId` | `Long` | 已有转链记录ID |
| `data.campaignId` | `String` | 营销活动ID |
| `data.creativeId` | `String` | 素材ID |
| `data.channelCode` | `String` | 渠道编码 |
| `data.memberAttributionHash` | `String` | 会员归因摘要 |
| `data.requestHash` | `String` | 请求摘要 |
| `data.status` | `Integer` | 状态 |
| `data.expireTime` | `LocalDateTime` | 过期时间 |
| `data.accessCount` | `Long` | 访问次数 |
| `data.lastAccessTime` | `LocalDateTime` | 最近访问时间 |
- **请求 / 响应 JSON 示例**：

```json
{
  "targetUrl": "https://s.click.taobao.com/demo123",
  "platformCode": "taobao",
  "vendorCode": "dataoke",
  "transferRecordId": 1001,
  "campaignId": "example",
  "creativeId": "example",
  "channelCode": "DEMO_CODE",
  "memberAttributionKey": "example",
  "expireTime": 1764576000000
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1001,
    "shortCode": "DEMO_CODE",
    "targetUrl": "https://s.click.taobao.com/demo123",
    "platformCode": "taobao",
    "vendorCode": "dataoke",
    "transferRecordId": 1001,
    "campaignId": "example",
    "creativeId": "example",
    "channelCode": "DEMO_CODE",
    "memberAttributionHash": "example",
    "requestHash": "example",
    "status": 1,
    "expireTime": 1764576000000,
    "accessCount": 100,
    "lastAccessTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.2.2.2 分页查询营销短链

- **接口名称与用途**：分页查询营销短链
- **HTTP 方法与完整路径**：`GET /admin-api/cps/marketing-short-link/page`
- **源码定位**：`CpsMarketingShortLinkController#getShortLinkPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/marketing/CpsMarketingShortLinkController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:marketing-short-link:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `shortCode` | Query | `String` | 否 | 无 | 短码 |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `vendorCode` | Query | `String` | 否 | 无 | 供应商编码 |
| `campaignId` | Query | `String` | 否 | 无 | 营销活动ID |
| `channelCode` | Query | `String` | 否 | 无 | 渠道编码 |
| `status` | Query | `Integer` | 否 | 无 | 状态（0禁用 1启用） |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsMarketingShortLinkRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsMarketingShortLinkRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 短链ID |
| `data.list[].shortCode` | `String` | 短码 |
| `data.list[].targetUrl` | `String` | 目标跳转链接 |
| `data.list[].platformCode` | `String` | 平台编码 |
| `data.list[].vendorCode` | `String` | 供应商编码 |
| `data.list[].transferRecordId` | `Long` | 已有转链记录ID |
| `data.list[].campaignId` | `String` | 营销活动ID |
| `data.list[].creativeId` | `String` | 素材ID |
| `data.list[].channelCode` | `String` | 渠道编码 |
| `data.list[].memberAttributionHash` | `String` | 会员归因摘要 |
| `data.list[].requestHash` | `String` | 请求摘要 |
| `data.list[].status` | `Integer` | 状态 |
| `data.list[].expireTime` | `LocalDateTime` | 过期时间 |
| `data.list[].accessCount` | `Long` | 访问次数 |
| `data.list[].lastAccessTime` | `LocalDateTime` | 最近访问时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/marketing-short-link/page?pageNo=1&pageSize=10&shortCode=DEMO_CODE&platformCode=taobao&vendorCode=dataoke&campaignId=example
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
        "shortCode": "DEMO_CODE",
        "targetUrl": "https://s.click.taobao.com/demo123",
        "platformCode": "taobao",
        "vendorCode": "dataoke",
        "transferRecordId": 1001,
        "campaignId": "example",
        "creativeId": "example",
        "channelCode": "DEMO_CODE",
        "memberAttributionHash": "example",
        "requestHash": "example",
        "status": 1,
        "expireTime": 1764576000000,
        "accessCount": 100,
        "lastAccessTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

### 1.2.3 CpsMarketingClickEventController（管理后台 - CPS营销点击事件）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/marketing/CpsMarketingClickEventController.java` ｜ 接口数：**2**

#### 1.2.3.1 记录营销点击

- **接口名称与用途**：记录营销点击
- **HTTP 方法与完整路径**：`POST /admin-api/cps/marketing-click-event/record`
- **源码定位**：`CpsMarketingClickEventController#recordClick`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/marketing/CpsMarketingClickEventController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:marketing-click-event:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `shortCode` | Body | `String` | 是 | @NotBlank(短码不能为空) | 短码 |
| `ip` | Body | `String` | 否 | 无 | IP |
| `userAgent` | Body | `String` | 否 | 无 | User-Agent |
| `deviceFingerprint` | Body | `String` | 否 | 无 | 设备指纹 |
| `memberAttributionKey` | Body | `String` | 否 | 无 | 归因键，仅用于摘要计算 |
| `trustedSource` | Body | `String` | 否 | 无 | 可信来源 |
| `clickTime` | Body | `LocalDateTime` | 否 | 无 | 点击时间 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsMarketingClickEventRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsMarketingClickEventRespVO` | 返回对象 |
| `data.id` | `Long` | 点击事件ID |
| `data.clickId` | `String` | 点击唯一ID |
| `data.shortCode` | `String` | 短码 |
| `data.shortLinkId` | `Long` | 短链ID |
| `data.campaignId` | `String` | 营销活动ID |
| `data.creativeId` | `String` | 素材ID |
| `data.channelCode` | `String` | 渠道编码 |
| `data.memberAttributionHash` | `String` | 归因摘要 |
| `data.ipHash` | `String` | IP摘要 |
| `data.userAgentHash` | `String` | UA摘要 |
| `data.deviceHash` | `String` | 设备摘要 |
| `data.dedupeKey` | `String` | 去重摘要 |
| `data.trustedSource` | `String` | 可信来源 |
| `data.status` | `Integer` | 状态 |
| `data.clickTime` | `LocalDateTime` | 点击时间 |
- **请求 / 响应 JSON 示例**：

```json
{
  "shortCode": "DEMO_CODE",
  "ip": "127.0.0.1",
  "userAgent": "Mozilla/5.0",
  "deviceFingerprint": "example",
  "memberAttributionKey": "example",
  "trustedSource": "example",
  "clickTime": 1764576000000
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1001,
    "clickId": "example",
    "shortCode": "DEMO_CODE",
    "shortLinkId": 1001,
    "campaignId": "example",
    "creativeId": "example",
    "channelCode": "DEMO_CODE",
    "memberAttributionHash": "example",
    "ipHash": "example",
    "userAgentHash": "Mozilla/5.0",
    "deviceHash": "example",
    "dedupeKey": "example",
    "trustedSource": "example",
    "status": 1,
    "clickTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.2.3.2 分页查询营销点击

- **接口名称与用途**：分页查询营销点击
- **HTTP 方法与完整路径**：`GET /admin-api/cps/marketing-click-event/page`
- **源码定位**：`CpsMarketingClickEventController#getClickEventPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/marketing/CpsMarketingClickEventController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:marketing-click-event:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `shortCode` | Query | `String` | 否 | 无 | 短码 |
| `campaignId` | Query | `String` | 否 | 无 | 营销活动ID |
| `creativeId` | Query | `String` | 否 | 无 | 素材ID |
| `channelCode` | Query | `String` | 否 | 无 | 渠道编码 |
| `trustedSource` | Query | `String` | 否 | 无 | 可信来源 |
| `status` | Query | `Integer` | 否 | 无 | 状态 |
| `startTime` | Query | `LocalDateTime` | 否 | 无 | 开始时间 |
| `endTime` | Query | `LocalDateTime` | 否 | 无 | 结束时间 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsMarketingClickEventRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsMarketingClickEventRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 点击事件ID |
| `data.list[].clickId` | `String` | 点击唯一ID |
| `data.list[].shortCode` | `String` | 短码 |
| `data.list[].shortLinkId` | `Long` | 短链ID |
| `data.list[].campaignId` | `String` | 营销活动ID |
| `data.list[].creativeId` | `String` | 素材ID |
| `data.list[].channelCode` | `String` | 渠道编码 |
| `data.list[].memberAttributionHash` | `String` | 归因摘要 |
| `data.list[].ipHash` | `String` | IP摘要 |
| `data.list[].userAgentHash` | `String` | UA摘要 |
| `data.list[].deviceHash` | `String` | 设备摘要 |
| `data.list[].dedupeKey` | `String` | 去重摘要 |
| `data.list[].trustedSource` | `String` | 可信来源 |
| `data.list[].status` | `Integer` | 状态 |
| `data.list[].clickTime` | `LocalDateTime` | 点击时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/marketing-click-event/page?pageNo=1&pageSize=10&shortCode=DEMO_CODE&campaignId=example&creativeId=example&channelCode=DEMO_CODE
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
        "clickId": "example",
        "shortCode": "DEMO_CODE",
        "shortLinkId": 1001,
        "campaignId": "example",
        "creativeId": "example",
        "channelCode": "DEMO_CODE",
        "memberAttributionHash": "example",
        "ipHash": "example",
        "userAgentHash": "Mozilla/5.0",
        "deviceHash": "example",
        "dedupeKey": "example",
        "trustedSource": "example",
        "status": 1,
        "clickTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

### 1.2.4 CpsMarketingFunnelController（管理后台 - CPS营销漏斗）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/marketing/CpsMarketingFunnelController.java` ｜ 接口数：**1**

#### 1.2.4.1 查询营销漏斗汇总

- **接口名称与用途**：查询营销漏斗汇总
- **HTTP 方法与完整路径**：`GET /admin-api/cps/marketing-funnel/summary`
- **源码定位**：`CpsMarketingFunnelController#getFunnelSummary`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/marketing/CpsMarketingFunnelController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:marketing-funnel:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `vendorCode` | Query | `String` | 否 | 无 | 供应商编码 |
| `campaignId` | Query | `String` | 否 | 无 | 营销活动ID |
| `creativeId` | Query | `String` | 否 | 无 | 素材ID |
| `channelCode` | Query | `String` | 否 | 无 | 渠道编码 |
| `startTime` | Query | `LocalDateTime` | 否 | 无 | 开始时间 |
| `endTime` | Query | `LocalDateTime` | 否 | 无 | 结束时间 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsMarketingFunnelRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsMarketingFunnelRespVO` | 返回对象 |
| `data.exposureCount` | `Long` | 曝光数 |
| `data.clickCount` | `Long` | 点击数 |
| `data.transferCount` | `Long` | 转链数 |
| `data.orderCount` | `Long` | 订单数 |
| `data.settledOrderCount` | `Long` | 已结算订单数 |
| `data.rebateReadyOrderCount` | `Long` | 返利可处理订单数 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/marketing-funnel/summary?platformCode=taobao&vendorCode=dataoke&campaignId=example&creativeId=example&channelCode=DEMO_CODE&startTime=1764576000000
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "exposureCount": 100,
    "clickCount": 100,
    "transferCount": 100,
    "orderCount": 100,
    "settledOrderCount": 100,
    "rebateReadyOrderCount": 19900
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

### 1.2.5 CpsGrowthAnalyticsController（Admin - CPS growth analytics）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/growth/CpsGrowthAnalyticsController.java` ｜ 接口数：**5**

#### 1.2.5.1 Calculate traceable ROI summary

- **接口名称与用途**：Calculate traceable ROI summary
- **HTTP 方法与完整路径**：`POST /admin-api/cps/growth-analytics/roi`
- **源码定位**：`CpsGrowthAnalyticsController#calculateRoi`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/growth/CpsGrowthAnalyticsController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:growth-analytics:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `exposureCount` | Body | `long` | 否 | 无 | 数量统计字段 [待补充业务语义] |
| `clickCount` | Body | `long` | 否 | 无 | 数量统计字段 [待补充业务语义] |
| `transferCount` | Body | `long` | 否 | 无 | 数量统计字段 [待补充业务语义] |
| `orderCount` | Body | `long` | 否 | 无 | 数量统计字段 [待补充业务语义] |
| `validOrderCount` | Body | `long` | 否 | 无 | 数量统计字段 [待补充业务语义] |
| `platformSettlementCent` | Body | `long` | 否 | 无 | 业务字段 `platformSettlementCent` [待补充业务语义] |
| `commissionCent` | Body | `long` | 否 | 无 | 金额字段（单位：分）[待补充业务语义] |
| `rebateCostCent` | Body | `long` | 否 | 无 | 金额字段（单位：分）[待补充业务语义] |
| `refundReversalCent` | Body | `long` | 否 | 无 | 业务字段 `refundReversalCent` [待补充业务语义] |
| `immutableMarketingEventCount` | Body | `long` | 否 | 无 | 数量统计字段 [待补充业务语义] |
| `trustedOrderCount` | Body | `long` | 否 | 无 | 数量统计字段 [待补充业务语义] |
| `settledOrderCount` | Body | `long` | 否 | 无 | 数量统计字段 [待补充业务语义] |
| `assetLedgerCount` | Body | `long` | 否 | 无 | 数量统计字段 [待补充业务语义] |
| `lateOrderCount` | Body | `long` | 否 | 无 | 数量统计字段 [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGrowthAnalyticsService.RoiSummary>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGrowthAnalyticsService.RoiSummary` | 返回对象 |
| `data.netRevenueCent` | `long` | 业务字段 `netRevenueCent` [待补充业务语义] |
| `data.clickThroughRate` | `double` | 比例/比率字段 [待补充业务语义] |
| `data.orderConversionRate` | `double` | 比例/比率字段 [待补充业务语义] |
| `data.traceable` | `boolean` | 业务字段 `traceable` [待补充业务语义] |
| `data.explanations` | `List<String>` | 业务字段 `explanations` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "exposureCount": 100,
  "clickCount": 100,
  "transferCount": 100,
  "orderCount": 100,
  "validOrderCount": 1001,
  "platformSettlementCent": 100,
  "commissionCent": 19900,
  "rebateCostCent": 19900,
  "refundReversalCent": 100,
  "immutableMarketingEventCount": 100,
  "trustedOrderCount": 100,
  "settledOrderCount": 100,
  "assetLedgerCount": 100,
  "lateOrderCount": 100
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "netRevenueCent": 100,
    "clickThroughRate": 0.15,
    "orderConversionRate": 0.15,
    "traceable": true,
    "explanations": [
      "example"
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.2.5.2 Summarize tenant-level growth and risk alerts

- **接口名称与用途**：Summarize tenant-level growth and risk alerts
- **HTTP 方法与完整路径**：`POST /admin-api/cps/growth-analytics/risk-summary`
- **源码定位**：`CpsGrowthAnalyticsController#summarizeRisk`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/growth/CpsGrowthAnalyticsController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:growth-analytics:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `facts` | Body | `CpsGrowthAnalyticsService.RiskFacts` | 否 | 无 | 业务字段 `facts` [待补充业务语义] |
| `facts.totalOrderCount` | Body | `long` | 否 | 无 | 数量统计字段 [待补充业务语义] |
| `facts.unattributedOrderCount` | Body | `long` | 否 | 无 | 数量统计字段 [待补充业务语义] |
| `facts.transferAttemptCount` | Body | `long` | 否 | 无 | 数量统计字段 [待补充业务语义] |
| `facts.transferSuccessCount` | Body | `long` | 否 | 无 | 数量统计字段 [待补充业务语义] |
| `facts.maxSyncDelaySeconds` | Body | `long` | 否 | 无 | 业务字段 `maxSyncDelaySeconds` [待补充业务语义] |
| `facts.syncFailureCount` | Body | `long` | 否 | 无 | 数量统计字段 [待补充业务语义] |
| `facts.refundDebtCent` | Body | `long` | 否 | 无 | 金额字段（单位：分）[待补充业务语义] |
| `facts.assetDiffCent` | Body | `long` | 否 | 无 | 业务字段 `assetDiffCent` [待补充业务语义] |
| `thresholds` | Body | `CpsGrowthAnalyticsService.RiskThresholds` | 否 | 无 | 业务字段 `thresholds` [待补充业务语义] |
| `thresholds.maxUnattributedRate` | Body | `double` | 否 | 无 | 比例/比率字段 [待补充业务语义] |
| `thresholds.minTransferSuccessRate` | Body | `double` | 否 | 无 | 比例/比率字段 [待补充业务语义] |
| `thresholds.maxSyncDelaySeconds` | Body | `long` | 否 | 无 | 业务字段 `maxSyncDelaySeconds` [待补充业务语义] |
| `thresholds.maxSyncFailureCount` | Body | `long` | 否 | 无 | 数量统计字段 [待补充业务语义] |
| `thresholds.maxRefundDebtCent` | Body | `long` | 否 | 无 | 金额字段（单位：分）[待补充业务语义] |
| `thresholds.maxAssetDiffCent` | Body | `long` | 否 | 无 | 业务字段 `maxAssetDiffCent` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGrowthAnalyticsService.RiskSummary>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGrowthAnalyticsService.RiskSummary` | 返回对象 |
| `data.unattributedRate` | `double` | 比例/比率字段 [待补充业务语义] |
| `data.transferSuccessRate` | `double` | 比例/比率字段 [待补充业务语义] |
| `data.alertCodes` | `List<String>` | 业务字段 `alertCodes` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "facts": {
    "totalOrderCount": 100,
    "unattributedOrderCount": 100,
    "transferAttemptCount": 100,
    "transferSuccessCount": 100,
    "maxSyncDelaySeconds": 100,
    "syncFailureCount": 100,
    "refundDebtCent": 19900,
    "assetDiffCent": 100
  },
  "thresholds": {
    "maxUnattributedRate": 0.15,
    "minTransferSuccessRate": 0.15,
    "maxSyncDelaySeconds": 100,
    "maxSyncFailureCount": 100,
    "maxRefundDebtCent": 19900,
    "maxAssetDiffCent": 100
  }
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "unattributedRate": 0.15,
    "transferSuccessRate": 0.15,
    "alertCodes": [
      "DEMO_CODE"
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.2.5.3 Assign a replayable display-only experiment variant

- **接口名称与用途**：Assign a replayable display-only experiment variant
- **HTTP 方法与完整路径**：`POST /admin-api/cps/growth-analytics/experiment/assign`
- **源码定位**：`CpsGrowthAnalyticsController#assignExperiment`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/growth/CpsGrowthAnalyticsController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:growth-analytics:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `definition` | Body | `CpsGrowthAnalyticsService.ExperimentDefinition` | 否 | 无 | 业务字段 `definition` [待补充业务语义] |
| `definition.experimentId` | Body | `String` | 否 | 无 | 关联对象编号 `experimentId` [待补充业务语义] |
| `definition.variants` | Body | `List<String>` | 否 | 无 | 业务字段 `variants` [待补充业务语义] |
| `definition.bucketSize` | Body | `int` | 否 | 无 | 业务字段 `bucketSize` [待补充业务语义] |
| `subjectKey` | Body | `String` | 否 | 无 | 业务字段 `subjectKey` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGrowthAnalyticsService.ExperimentAssignment>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGrowthAnalyticsService.ExperimentAssignment` | 返回对象 |
| `data.experimentId` | `String` | 关联对象编号 `experimentId` [待补充业务语义] |
| `data.variantCode` | `String` | 业务字段 `variantCode` [待补充业务语义] |
| `data.bucket` | `int` | 业务字段 `bucket` [待补充业务语义] |
| `data.subjectHash` | `String` | 业务字段 `subjectHash` [待补充业务语义] |
| `data.settlementMutationAllowed` | `boolean` | 业务字段 `settlementMutationAllowed` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "definition": {
    "experimentId": "example",
    "variants": [
      "example"
    ],
    "bucketSize": 1
  },
  "subjectKey": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "experimentId": "example",
    "variantCode": "DEMO_CODE",
    "bucket": 1,
    "subjectHash": "example",
    "settlementMutationAllowed": true
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.2.5.4 Reconcile CPS and TokenHub exchange events

- **接口名称与用途**：Reconcile CPS and TokenHub exchange events
- **HTTP 方法与完整路径**：`POST /admin-api/cps/growth-analytics/token-reconciliation`
- **源码定位**：`CpsGrowthAnalyticsController#reconcileTokenEvents`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/growth/CpsGrowthAnalyticsController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:growth-analytics:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `events` | Body | `List<TokenEventReqVO>` | 否 | 无 | 业务字段 `events` [待补充业务语义] |
| `now` | Body | `LocalDateTime` | 否 | 无 | 业务字段 `now` [待补充业务语义] |
| `processingTimeout` | Body | `Duration` | 否 | 无 | 业务字段 `processingTimeout` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGrowthAnalyticsService.TokenReconciliationSummary>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGrowthAnalyticsService.TokenReconciliationSummary` | 返回对象 |
| `data.matchedSuccessCount` | `long` | 数量统计字段 [待补充业务语义] |
| `data.diffCodesByOrderNo` | `Map<String, List<String>>` | 业务字段 `diffCodesByOrderNo` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "events": [
    null
  ],
  "now": 1764576000000,
  "processingTimeout": null
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "matchedSuccessCount": 100,
    "diffCodesByOrderNo": {
      "key": "value"
    }
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.2.5.5 Validate billing-service CPS boundary

- **接口名称与用途**：Validate billing-service CPS boundary
- **HTTP 方法与完整路径**：`POST /admin-api/cps/growth-analytics/billing-boundary/validate`
- **源码定位**：`CpsGrowthAnalyticsController#validateBillingBoundary`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/growth/CpsGrowthAnalyticsController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:growth-analytics:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `serviceName` | Body | `String` | 否 | 无 | 业务字段 `serviceName` [待补充业务语义] |
| `action` | Body | `String` | 否 | 无 | 业务字段 `action` [待补充业务语义] |
| `writesCpsRebateAccount` | Body | `boolean` | 否 | 无 | 数量统计字段 [待补充业务语义] |
| `readsCpsRebateRules` | Body | `boolean` | 否 | 无 | 业务字段 `readsCpsRebateRules` [待补充业务语义] |
| `mutatesAttribution` | Body | `boolean` | 否 | 无 | 业务字段 `mutatesAttribution` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<CpsGrowthAnalyticsService.BillingBoundaryDecision>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsGrowthAnalyticsService.BillingBoundaryDecision` | 返回对象 |
| `data.allowed` | `boolean` | 业务字段 `allowed` [待补充业务语义] |
| `data.reasonCode` | `String` | 业务字段 `reasonCode` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "serviceName": "示例名称",
  "action": "example",
  "writesCpsRebateAccount": true,
  "readsCpsRebateRules": true,
  "mutatesAttribution": true
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "allowed": true,
    "reasonCode": "DEMO_CODE"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

## 1.3 CPX 内容推广（任务 / 文章 / 平台画像 / 数据看板）

### 1.3.1 CpxTaskController（管理后台 - CPX 任务中心）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/cpx/CpxTaskController.java` ｜ 接口数：**4**

#### 1.3.1.1 创建 CPX 任务

- **接口名称与用途**：创建 CPX 任务
- **HTTP 方法与完整路径**：`POST /admin-api/cpx/task/create`
- **源码定位**：`CpxTaskController#createTask`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/cpx/CpxTaskController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cpx:task:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 任务编号 |
| `taskName` | Body | `String` | 是 | @NotBlank(任务名称不能为空) | 任务名称 |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `promotionMethod` | Body | `String` | 否 | 无 | 推广方式：CPS/CPA/CPL/CPM/CPC/OCPA/OCPC/MIXED |
| `taskType` | Body | `String` | 否 | 无 | 业务字段 `taskType` [待补充业务语义] |
| `offerType` | Body | `String` | 否 | 无 | 业务字段 `offerType` [待补充业务语义] |
| `title` | Body | `String` | 否 | 无 | 标题 |
| `shortDesc` | Body | `String` | 否 | 无 | 业务字段 `shortDesc` [待补充业务语义] |
| `rewardDesc` | Body | `String` | 否 | 无 | 业务字段 `rewardDesc` [待补充业务语义] |
| `budgetAmount` | Body | `Integer` | 否 | 无 | 金额字段（单位：分）[待补充业务语义] |
| `dailyBudgetAmount` | Body | `Integer` | 否 | 无 | 金额字段（单位：分）[待补充业务语义] |
| `rewardAmount` | Body | `Integer` | 否 | 无 | 金额字段（单位：分）[待补充业务语义] |
| `rewardRate` | Body | `Integer` | 否 | 无 | 比例/比率字段 [待补充业务语义] |
| `memberRewardEnabled` | Body | `Boolean` | 否 | 无 | 业务字段 `memberRewardEnabled` [待补充业务语义] |
| `dedupeWindowSeconds` | Body | `Integer` | 否 | 无 | 业务字段 `dedupeWindowSeconds` [待补充业务语义] |
| `frequencyLimit` | Body | `Integer` | 否 | 无 | 业务字段 `frequencyLimit` [待补充业务语义] |
| `startTime` | Body | `LocalDateTime` | 否 | 无 | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `endTime` | Body | `LocalDateTime` | 否 | 无 | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `status` | Body | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `priority` | Body | `Integer` | 否 | 无 | 业务字段 `priority` [待补充业务语义] |
| `tags` | Body | `String` | 否 | 无 | 业务字段 `tags` [待补充业务语义] |
| `materialJson` | Body | `String` | 否 | 无 | 业务字段 `materialJson` [待补充业务语义] |
| `ruleJson` | Body | `String` | 否 | 无 | 业务字段 `ruleJson` [待补充业务语义] |
| `landingUrl` | Body | `String` | 否 | 无 | 业务字段 `landingUrl` [待补充业务语义] |
| `remark` | Body | `String` | 否 | 无 | 备注说明 |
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
  "taskName": "示例名称",
  "platformCode": "taobao",
  "promotionMethod": "CPS",
  "taskType": "example",
  "offerType": "example",
  "title": "示例名称",
  "shortDesc": "example",
  "rewardDesc": "example",
  "budgetAmount": 19900,
  "dailyBudgetAmount": 19900,
  "rewardAmount": 19900,
  "rewardRate": 1500,
  "memberRewardEnabled": true,
  "dedupeWindowSeconds": 1,
  "frequencyLimit": 1,
  "startTime": 1764576000000,
  "endTime": 1764576000000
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

#### 1.3.1.2 更新 CPX 任务

- **接口名称与用途**：更新 CPX 任务
- **HTTP 方法与完整路径**：`PUT /admin-api/cpx/task/update`
- **源码定位**：`CpxTaskController#updateTask`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/cpx/CpxTaskController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cpx:task:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 任务编号 |
| `taskName` | Body | `String` | 是 | @NotBlank(任务名称不能为空) | 任务名称 |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `promotionMethod` | Body | `String` | 否 | 无 | 推广方式：CPS/CPA/CPL/CPM/CPC/OCPA/OCPC/MIXED |
| `taskType` | Body | `String` | 否 | 无 | 业务字段 `taskType` [待补充业务语义] |
| `offerType` | Body | `String` | 否 | 无 | 业务字段 `offerType` [待补充业务语义] |
| `title` | Body | `String` | 否 | 无 | 标题 |
| `shortDesc` | Body | `String` | 否 | 无 | 业务字段 `shortDesc` [待补充业务语义] |
| `rewardDesc` | Body | `String` | 否 | 无 | 业务字段 `rewardDesc` [待补充业务语义] |
| `budgetAmount` | Body | `Integer` | 否 | 无 | 金额字段（单位：分）[待补充业务语义] |
| `dailyBudgetAmount` | Body | `Integer` | 否 | 无 | 金额字段（单位：分）[待补充业务语义] |
| `rewardAmount` | Body | `Integer` | 否 | 无 | 金额字段（单位：分）[待补充业务语义] |
| `rewardRate` | Body | `Integer` | 否 | 无 | 比例/比率字段 [待补充业务语义] |
| `memberRewardEnabled` | Body | `Boolean` | 否 | 无 | 业务字段 `memberRewardEnabled` [待补充业务语义] |
| `dedupeWindowSeconds` | Body | `Integer` | 否 | 无 | 业务字段 `dedupeWindowSeconds` [待补充业务语义] |
| `frequencyLimit` | Body | `Integer` | 否 | 无 | 业务字段 `frequencyLimit` [待补充业务语义] |
| `startTime` | Body | `LocalDateTime` | 否 | 无 | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `endTime` | Body | `LocalDateTime` | 否 | 无 | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `status` | Body | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `priority` | Body | `Integer` | 否 | 无 | 业务字段 `priority` [待补充业务语义] |
| `tags` | Body | `String` | 否 | 无 | 业务字段 `tags` [待补充业务语义] |
| `materialJson` | Body | `String` | 否 | 无 | 业务字段 `materialJson` [待补充业务语义] |
| `ruleJson` | Body | `String` | 否 | 无 | 业务字段 `ruleJson` [待补充业务语义] |
| `landingUrl` | Body | `String` | 否 | 无 | 业务字段 `landingUrl` [待补充业务语义] |
| `remark` | Body | `String` | 否 | 无 | 备注说明 |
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
  "taskName": "示例名称",
  "platformCode": "taobao",
  "promotionMethod": "CPS",
  "taskType": "example",
  "offerType": "example",
  "title": "示例名称",
  "shortDesc": "example",
  "rewardDesc": "example",
  "budgetAmount": 19900,
  "dailyBudgetAmount": 19900,
  "rewardAmount": 19900,
  "rewardRate": 1500,
  "memberRewardEnabled": true,
  "dedupeWindowSeconds": 1,
  "frequencyLimit": 1,
  "startTime": 1764576000000,
  "endTime": 1764576000000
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

#### 1.3.1.3 获取 CPX 任务详情

- **接口名称与用途**：获取 CPX 任务详情
- **HTTP 方法与完整路径**：`GET /admin-api/cpx/task/get`
- **源码定位**：`CpxTaskController#getTask`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/cpx/CpxTaskController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cpx:task:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<CpxTaskRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpxTaskRespVO` | 返回对象 |
| `data.id` | `Long` | 主键编号 |
| `data.taskNo` | `String` | 业务字段 `taskNo` [待补充业务语义] |
| `data.taskName` | `String` | 业务字段 `taskName` [待补充业务语义] |
| `data.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.promotionMethod` | `String` | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `data.taskType` | `String` | 业务字段 `taskType` [待补充业务语义] |
| `data.offerType` | `String` | 业务字段 `offerType` [待补充业务语义] |
| `data.title` | `String` | 标题 |
| `data.shortDesc` | `String` | 业务字段 `shortDesc` [待补充业务语义] |
| `data.rewardDesc` | `String` | 业务字段 `rewardDesc` [待补充业务语义] |
| `data.budgetAmount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `data.dailyBudgetAmount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `data.rewardAmount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `data.rewardRate` | `Integer` | 比例/比率字段 [待补充业务语义] |
| `data.memberRewardEnabled` | `Boolean` | 业务字段 `memberRewardEnabled` [待补充业务语义] |
| `data.dedupeWindowSeconds` | `Integer` | 业务字段 `dedupeWindowSeconds` [待补充业务语义] |
| `data.frequencyLimit` | `Integer` | 业务字段 `frequencyLimit` [待补充业务语义] |
| `data.startTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.endTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
| `data.tags` | `String` | 业务字段 `tags` [待补充业务语义] |
| `data.materialJson` | `String` | 业务字段 `materialJson` [待补充业务语义] |
| `data.ruleJson` | `String` | 业务字段 `ruleJson` [待补充业务语义] |
| `data.landingUrl` | `String` | 业务字段 `landingUrl` [待补充业务语义] |
| `data.remark` | `String` | 备注说明 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cpx/task/get?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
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
    "dailyBudgetAmount": 19900,
    "rewardAmount": 19900,
    "rewardRate": 1500,
    "memberRewardEnabled": true,
    "dedupeWindowSeconds": 1,
    "frequencyLimit": 1,
    "startTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.3.1.4 获取 CPX 任务列表，CPS 优先

- **接口名称与用途**：获取 CPX 任务列表，CPS 优先
- **HTTP 方法与完整路径**：`GET /admin-api/cpx/task/list`
- **源码定位**：`CpxTaskController#listTasks`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/cpx/CpxTaskController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cpx:task:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `keyword` | Query | `String` | 否 | 无 | 业务字段 `keyword` [待补充业务语义] |
| `promotionMethod` | Query | `String` | 否 | 无 | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `limit` | Query | `Integer` | 否 | 无 | 业务字段 `limit` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<List<CpxTaskRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpxTaskRespVO>` | 返回列表 |
| `data[].id` | `Long` | 主键编号 |
| `data[].taskNo` | `String` | 业务字段 `taskNo` [待补充业务语义] |
| `data[].taskName` | `String` | 业务字段 `taskName` [待补充业务语义] |
| `data[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data[].promotionMethod` | `String` | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `data[].taskType` | `String` | 业务字段 `taskType` [待补充业务语义] |
| `data[].offerType` | `String` | 业务字段 `offerType` [待补充业务语义] |
| `data[].title` | `String` | 标题 |
| `data[].shortDesc` | `String` | 业务字段 `shortDesc` [待补充业务语义] |
| `data[].rewardDesc` | `String` | 业务字段 `rewardDesc` [待补充业务语义] |
| `data[].budgetAmount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `data[].dailyBudgetAmount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `data[].rewardAmount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `data[].rewardRate` | `Integer` | 比例/比率字段 [待补充业务语义] |
| `data[].memberRewardEnabled` | `Boolean` | 业务字段 `memberRewardEnabled` [待补充业务语义] |
| `data[].dedupeWindowSeconds` | `Integer` | 业务字段 `dedupeWindowSeconds` [待补充业务语义] |
| `data[].frequencyLimit` | `Integer` | 业务字段 `frequencyLimit` [待补充业务语义] |
| `data[].startTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data[].endTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
| `data[].tags` | `String` | 业务字段 `tags` [待补充业务语义] |
| `data[].materialJson` | `String` | 业务字段 `materialJson` [待补充业务语义] |
| `data[].ruleJson` | `String` | 业务字段 `ruleJson` [待补充业务语义] |
| `data[].landingUrl` | `String` | 业务字段 `landingUrl` [待补充业务语义] |
| `data[].remark` | `String` | 备注说明 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cpx/task/list?keyword=无线蓝牙耳机&promotionMethod=CPS&limit=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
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
      "dailyBudgetAmount": 19900,
      "rewardAmount": 19900,
      "rewardRate": 1500,
      "memberRewardEnabled": true,
      "dedupeWindowSeconds": 1,
      "frequencyLimit": 1,
      "startTime": 1764576000000
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

### 1.3.2 CpxArticleController（管理后台 - CPX 资讯中心）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/cpx/CpxArticleController.java` ｜ 接口数：**4**

#### 1.3.2.1 发布 CPX 资讯/教程/攻略

- **接口名称与用途**：发布 CPX 资讯/教程/攻略
- **HTTP 方法与完整路径**：`POST /admin-api/cpx/article/create`
- **源码定位**：`CpxArticleController#createArticle`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/cpx/CpxArticleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cpx:article:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键编号 |
| `title` | Body | `String` | 是 | @NotBlank(标题不能为空) | 标题 |
| `category` | Body | `String` | 否 | 无 | 业务字段 `category` [待补充业务语义] |
| `summary` | Body | `String` | 否 | 无 | 业务字段 `summary` [待补充业务语义] |
| `coverUrl` | Body | `String` | 否 | 无 | 业务字段 `coverUrl` [待补充业务语义] |
| `content` | Body | `String` | 否 | 无 | 业务字段 `content` [待补充业务语义] |
| `platformCode` | Body | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `promotionMethod` | Body | `String` | 否 | 无 | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `relatedTaskId` | Body | `Long` | 否 | 无 | 关联对象编号 `relatedTaskId` [待补充业务语义] |
| `tags` | Body | `String` | 否 | 无 | 业务字段 `tags` [待补充业务语义] |
| `status` | Body | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `publishTime` | Body | `LocalDateTime` | 否 | 无 | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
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
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.3.2.2 更新 CPX 资讯/教程/攻略

- **接口名称与用途**：更新 CPX 资讯/教程/攻略
- **HTTP 方法与完整路径**：`PUT /admin-api/cpx/article/update`
- **源码定位**：`CpxArticleController#updateArticle`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/cpx/CpxArticleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cpx:article:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键编号 |
| `title` | Body | `String` | 是 | @NotBlank(标题不能为空) | 标题 |
| `category` | Body | `String` | 否 | 无 | 业务字段 `category` [待补充业务语义] |
| `summary` | Body | `String` | 否 | 无 | 业务字段 `summary` [待补充业务语义] |
| `coverUrl` | Body | `String` | 否 | 无 | 业务字段 `coverUrl` [待补充业务语义] |
| `content` | Body | `String` | 否 | 无 | 业务字段 `content` [待补充业务语义] |
| `platformCode` | Body | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `promotionMethod` | Body | `String` | 否 | 无 | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `relatedTaskId` | Body | `Long` | 否 | 无 | 关联对象编号 `relatedTaskId` [待补充业务语义] |
| `tags` | Body | `String` | 否 | 无 | 业务字段 `tags` [待补充业务语义] |
| `status` | Body | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `publishTime` | Body | `LocalDateTime` | 否 | 无 | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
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
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.3.2.3 获取 CPX 资讯详情

- **接口名称与用途**：获取 CPX 资讯详情
- **HTTP 方法与完整路径**：`GET /admin-api/cpx/article/get`
- **源码定位**：`CpxArticleController#getArticle`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/cpx/CpxArticleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cpx:article:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<CpxArticleDO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpxArticleDO` | 返回对象 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.deleted` | `Boolean` | 是否删除 |
| `data.tenantId` | `Long` | 多租户编号 |
| `data.id` | `Long` | 主键编号 |
| `data.title` | `String` | 标题 |
| `data.category` | `String` | 业务字段 `category` [待补充业务语义] |
| `data.summary` | `String` | 业务字段 `summary` [待补充业务语义] |
| `data.coverUrl` | `String` | 业务字段 `coverUrl` [待补充业务语义] |
| `data.content` | `String` | 业务字段 `content` [待补充业务语义] |
| `data.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.promotionMethod` | `String` | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `data.relatedTaskId` | `Long` | 关联对象编号 `relatedTaskId` [待补充业务语义] |
| `data.tags` | `String` | 业务字段 `tags` [待补充业务语义] |
| `data.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.publishTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cpx/article/get?id=1001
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
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.3.2.4 查询 CPX 资讯

- **接口名称与用途**：查询 CPX 资讯
- **HTTP 方法与完整路径**：`GET /admin-api/cpx/article/list`
- **源码定位**：`CpxArticleController#listArticles`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/cpx/CpxArticleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cpx:article:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `keyword` | Query | `String` | 否 | 无 | 业务字段 `keyword` [待补充业务语义] |
| `category` | Query | `String` | 否 | 无 | 业务字段 `category` [待补充业务语义] |
| `promotionMethod` | Query | `String` | 否 | 无 | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `limit` | Query | `Integer` | 否 | 无 | 业务字段 `limit` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<List<CpxArticleDO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpxArticleDO>` | 返回列表 |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
| `data[].updateTime` | `LocalDateTime` | 最后更新时间 |
| `data[].creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data[].updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data[].deleted` | `Boolean` | 是否删除 |
| `data[].tenantId` | `Long` | 多租户编号 |
| `data[].id` | `Long` | 主键编号 |
| `data[].title` | `String` | 标题 |
| `data[].category` | `String` | 业务字段 `category` [待补充业务语义] |
| `data[].summary` | `String` | 业务字段 `summary` [待补充业务语义] |
| `data[].coverUrl` | `String` | 业务字段 `coverUrl` [待补充业务语义] |
| `data[].content` | `String` | 业务字段 `content` [待补充业务语义] |
| `data[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data[].promotionMethod` | `String` | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `data[].relatedTaskId` | `Long` | 关联对象编号 `relatedTaskId` [待补充业务语义] |
| `data[].tags` | `String` | 业务字段 `tags` [待补充业务语义] |
| `data[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data[].publishTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cpx/article/list?keyword=无线蓝牙耳机&category=example&promotionMethod=CPS&limit=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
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
- **关键业务规则 / 幂等 / 安全备注**：无

### 1.3.3 CpxPlatformProfileController（管理后台 - CPX 平台对接中心）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/cpx/CpxPlatformProfileController.java` ｜ 接口数：**5**

#### 1.3.3.1 创建平台对接档案

- **接口名称与用途**：创建平台对接档案
- **HTTP 方法与完整路径**：`POST /admin-api/cpx/platform-profile/create`
- **源码定位**：`CpxPlatformProfileController#createPlatformProfile`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/cpx/CpxPlatformProfileController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cpx:platform:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键编号 |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `platformName` | Body | `String` | 是 | @NotBlank(平台名称不能为空) | 业务字段 `platformName` [待补充业务语义] |
| `platformLogo` | Body | `String` | 否 | 无 | 业务字段 `platformLogo` [待补充业务语义] |
| `supportedMethods` | Body | `String` | 否 | 无 | 业务字段 `supportedMethods` [待补充业务语义] |
| `apiBaseUrl` | Body | `String` | 否 | 无 | 业务字段 `apiBaseUrl` [待补充业务语义] |
| `callbackUrl` | Body | `String` | 否 | 无 | 业务字段 `callbackUrl` [待补充业务语义] |
| `importTemplate` | Body | `String` | 否 | 无 | 业务字段 `importTemplate` [待补充业务语义] |
| `healthStatus` | Body | `String` | 否 | 无 | 业务字段 `healthStatus` [待补充业务语义] |
| `status` | Body | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `remark` | Body | `String` | 否 | 无 | 备注说明 |
| `extraConfig` | Body | `String` | 否 | 无 | 业务字段 `extraConfig` [待补充业务语义] |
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
  "platformCode": "taobao",
  "platformName": "taobao",
  "platformLogo": "taobao",
  "supportedMethods": "example",
  "apiBaseUrl": "https://s.click.taobao.com/demo123",
  "callbackUrl": "https://s.click.taobao.com/demo123",
  "importTemplate": "example",
  "healthStatus": "SUCCESS",
  "status": 1,
  "remark": "example",
  "extraConfig": "example"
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

#### 1.3.3.2 更新平台对接档案

- **接口名称与用途**：更新平台对接档案
- **HTTP 方法与完整路径**：`PUT /admin-api/cpx/platform-profile/update`
- **源码定位**：`CpxPlatformProfileController#updatePlatformProfile`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/cpx/CpxPlatformProfileController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cpx:platform:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键编号 |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `platformName` | Body | `String` | 是 | @NotBlank(平台名称不能为空) | 业务字段 `platformName` [待补充业务语义] |
| `platformLogo` | Body | `String` | 否 | 无 | 业务字段 `platformLogo` [待补充业务语义] |
| `supportedMethods` | Body | `String` | 否 | 无 | 业务字段 `supportedMethods` [待补充业务语义] |
| `apiBaseUrl` | Body | `String` | 否 | 无 | 业务字段 `apiBaseUrl` [待补充业务语义] |
| `callbackUrl` | Body | `String` | 否 | 无 | 业务字段 `callbackUrl` [待补充业务语义] |
| `importTemplate` | Body | `String` | 否 | 无 | 业务字段 `importTemplate` [待补充业务语义] |
| `healthStatus` | Body | `String` | 否 | 无 | 业务字段 `healthStatus` [待补充业务语义] |
| `status` | Body | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `remark` | Body | `String` | 否 | 无 | 备注说明 |
| `extraConfig` | Body | `String` | 否 | 无 | 业务字段 `extraConfig` [待补充业务语义] |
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
  "platformCode": "taobao",
  "platformName": "taobao",
  "platformLogo": "taobao",
  "supportedMethods": "example",
  "apiBaseUrl": "https://s.click.taobao.com/demo123",
  "callbackUrl": "https://s.click.taobao.com/demo123",
  "importTemplate": "example",
  "healthStatus": "SUCCESS",
  "status": 1,
  "remark": "example",
  "extraConfig": "example"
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

#### 1.3.3.3 获取平台对接档案详情

- **接口名称与用途**：获取平台对接档案详情
- **HTTP 方法与完整路径**：`GET /admin-api/cpx/platform-profile/get`
- **源码定位**：`CpxPlatformProfileController#getPlatformProfile`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/cpx/CpxPlatformProfileController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cpx:platform:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<CpxPlatformProfileDO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpxPlatformProfileDO` | 返回对象 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.deleted` | `Boolean` | 是否删除 |
| `data.tenantId` | `Long` | 多租户编号 |
| `data.id` | `Long` | 主键编号 |
| `data.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.platformName` | `String` | 业务字段 `platformName` [待补充业务语义] |
| `data.platformLogo` | `String` | 业务字段 `platformLogo` [待补充业务语义] |
| `data.supportedMethods` | `String` | 业务字段 `supportedMethods` [待补充业务语义] |
| `data.apiBaseUrl` | `String` | 业务字段 `apiBaseUrl` [待补充业务语义] |
| `data.callbackUrl` | `String` | 业务字段 `callbackUrl` [待补充业务语义] |
| `data.importTemplate` | `String` | 业务字段 `importTemplate` [待补充业务语义] |
| `data.healthStatus` | `String` | 业务字段 `healthStatus` [待补充业务语义] |
| `data.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.remark` | `String` | 备注说明 |
| `data.extraConfig` | `String` | 业务字段 `extraConfig` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cpx/platform-profile/get?id=1001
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
    "platformCode": "taobao",
    "platformName": "taobao",
    "platformLogo": "taobao",
    "supportedMethods": "example",
    "apiBaseUrl": "https://s.click.taobao.com/demo123",
    "callbackUrl": "https://s.click.taobao.com/demo123",
    "importTemplate": "example",
    "healthStatus": "SUCCESS",
    "status": 1,
    "remark": "example",
    "extraConfig": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.3.3.4 查询平台对接档案

- **接口名称与用途**：查询平台对接档案
- **HTTP 方法与完整路径**：`GET /admin-api/cpx/platform-profile/list`
- **源码定位**：`CpxPlatformProfileController#listPlatformProfiles`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/cpx/CpxPlatformProfileController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cpx:platform:query')")`
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<CpxPlatformProfileDO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpxPlatformProfileDO>` | 返回列表 |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
| `data[].updateTime` | `LocalDateTime` | 最后更新时间 |
| `data[].creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data[].updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data[].deleted` | `Boolean` | 是否删除 |
| `data[].tenantId` | `Long` | 多租户编号 |
| `data[].id` | `Long` | 主键编号 |
| `data[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data[].platformName` | `String` | 业务字段 `platformName` [待补充业务语义] |
| `data[].platformLogo` | `String` | 业务字段 `platformLogo` [待补充业务语义] |
| `data[].supportedMethods` | `String` | 业务字段 `supportedMethods` [待补充业务语义] |
| `data[].apiBaseUrl` | `String` | 业务字段 `apiBaseUrl` [待补充业务语义] |
| `data[].callbackUrl` | `String` | 业务字段 `callbackUrl` [待补充业务语义] |
| `data[].importTemplate` | `String` | 业务字段 `importTemplate` [待补充业务语义] |
| `data[].healthStatus` | `String` | 业务字段 `healthStatus` [待补充业务语义] |
| `data[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data[].remark` | `String` | 备注说明 |
| `data[].extraConfig` | `String` | 业务字段 `extraConfig` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cpx/platform-profile/list
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "createTime": 1764576000000,
      "updateTime": 1764576000000,
      "creator": "example",
      "updater": "example",
      "deleted": false,
      "tenantId": 1001,
      "id": 1001,
      "platformCode": "taobao",
      "platformName": "taobao",
      "platformLogo": "taobao",
      "supportedMethods": "example",
      "apiBaseUrl": "https://s.click.taobao.com/demo123",
      "callbackUrl": "https://s.click.taobao.com/demo123",
      "importTemplate": "example",
      "healthStatus": "SUCCESS",
      "status": 1,
      "remark": "example",
      "extraConfig": "example"
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.3.3.5 查询可用平台对接档案

- **接口名称与用途**：查询可用平台对接档案
- **HTTP 方法与完整路径**：`GET /admin-api/cpx/platform-profile/list-enabled`
- **源码定位**：`CpxPlatformProfileController#listEnabledPlatformProfiles`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/cpx/CpxPlatformProfileController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cpx:platform:query')")`
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<CpxPlatformProfileDO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpxPlatformProfileDO>` | 返回列表 |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
| `data[].updateTime` | `LocalDateTime` | 最后更新时间 |
| `data[].creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data[].updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data[].deleted` | `Boolean` | 是否删除 |
| `data[].tenantId` | `Long` | 多租户编号 |
| `data[].id` | `Long` | 主键编号 |
| `data[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data[].platformName` | `String` | 业务字段 `platformName` [待补充业务语义] |
| `data[].platformLogo` | `String` | 业务字段 `platformLogo` [待补充业务语义] |
| `data[].supportedMethods` | `String` | 业务字段 `supportedMethods` [待补充业务语义] |
| `data[].apiBaseUrl` | `String` | 业务字段 `apiBaseUrl` [待补充业务语义] |
| `data[].callbackUrl` | `String` | 业务字段 `callbackUrl` [待补充业务语义] |
| `data[].importTemplate` | `String` | 业务字段 `importTemplate` [待补充业务语义] |
| `data[].healthStatus` | `String` | 业务字段 `healthStatus` [待补充业务语义] |
| `data[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data[].remark` | `String` | 备注说明 |
| `data[].extraConfig` | `String` | 业务字段 `extraConfig` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cpx/platform-profile/list-enabled
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "createTime": 1764576000000,
      "updateTime": 1764576000000,
      "creator": "example",
      "updater": "example",
      "deleted": false,
      "tenantId": 1001,
      "id": 1001,
      "platformCode": "taobao",
      "platformName": "taobao",
      "platformLogo": "taobao",
      "supportedMethods": "example",
      "apiBaseUrl": "https://s.click.taobao.com/demo123",
      "callbackUrl": "https://s.click.taobao.com/demo123",
      "importTemplate": "example",
      "healthStatus": "SUCCESS",
      "status": 1,
      "remark": "example",
      "extraConfig": "example"
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

### 1.3.4 CpxDashboardController（管理后台 - CPX 看板）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/cpx/CpxDashboardController.java` ｜ 接口数：**1**

#### 1.3.4.1 获取 CPX 任务漏斗和结算汇总

- **接口名称与用途**：获取 CPX 任务漏斗和结算汇总
- **HTTP 方法与完整路径**：`GET /admin-api/cpx/dashboard/summary`
- **源码定位**：`CpxDashboardController#getDashboardSummary`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/cpx/CpxDashboardController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cpx:dashboard:query')")`
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<CpxDashboardRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpxDashboardRespVO` | 返回对象 |
| `data.taskCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.onlineTaskCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.taskCountByMethod` | `Map<String, Long>` | 业务字段 `taskCountByMethod` [待补充业务语义]；默认 `new LinkedHashMap<>()` |
| `data.impressionCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.clickCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.leadCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.actionCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.conversionCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.settlementCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.settlementAmount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `data.rewardAmount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cpx/dashboard/summary
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "taskCount": 1,
    "onlineTaskCount": 1,
    "taskCountByMethod": {
      "key": "value"
    },
    "impressionCount": 1,
    "clickCount": 1,
    "leadCount": 1,
    "actionCount": 1,
    "conversionCount": 1,
    "settlementCount": 1,
    "settlementAmount": 19900,
    "rewardAmount": 19900
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

## 1.4 订单与返利资金（订单 / 返利资产与Token兑换 / 返利配置 / 返利流水 / 冻结 / 提现 / 转链记录 / 退款报表 / 分账规则 / 风控规则）

### 1.4.1 CpsOrderController（管理后台 - CPS 订单管理）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java` ｜ 接口数：**26**

#### 1.4.1.1 获取订单分页

- **接口名称与用途**：获取订单分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/order/page`
- **源码定位**：`CpsOrderController#getOrderPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `memberId` | Query | `Long` | 否 | 无 | 会员ID |
| `memberName` | Query | `String` | 否 | 无 | 会员名，支持模糊搜索 |
| `memberIds` | Query | `List<Long>` | 否 | 无 | 会员ID列表，后端按会员名模糊搜索使用 |
| `orderStatus` | Query | `String` | 否 | 无 | 订单状态 |
| `attributionStatus` | Query | `String` | 否 | 无 | 归因状态：ATTRIBUTED 已归因，UNATTRIBUTED 未归因；为空时查询全部 |
| `itemTitle` | Query | `String` | 否 | 无 | 商品标题 |
| `platformOrderId` | Query | `String` | 否 | 无 | 平台订单号 |
| `createTime` | Query | `LocalDateTime[]` | 否 | 无 | 创建时间；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsOrderRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsOrderRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 订单ID |
| `data.list[].platformCode` | `String` | 平台编码 |
| `data.list[].platformOrderId` | `String` | 平台订单号 |
| `data.list[].parentOrderId` | `String` | 父订单号 |
| `data.list[].memberId` | `Long` | 会员ID |
| `data.list[].memberNickname` | `String` | 会员昵称 |
| `data.list[].itemId` | `String` | 商品ID |
| `data.list[].itemTitle` | `String` | 商品标题 |
| `data.list[].itemPic` | `String` | 商品主图 |
| `data.list[].itemPrice` | `BigDecimal` | 商品原价（元） |
| `data.list[].finalPrice` | `BigDecimal` | 券后价（元） |
| `data.list[].couponAmount` | `BigDecimal` | 优惠券金额（元） |
| `data.list[].commissionRate` | `BigDecimal` | 佣金比例（万分比） |
| `data.list[].commissionAmount` | `BigDecimal` | 预估佣金金额（元） |
| `data.list[].estimateRebate` | `BigDecimal` | 预估返利金额（元） |
| `data.list[].realRebate` | `BigDecimal` | 实际返利金额（元） |
| `data.list[].adzoneId` | `String` | 推广位ID |
| `data.list[].externalInfo` | `String` | 外部追踪参数 |
| `data.list[].specialId` | `String` | 淘宝会员运营ID |
| `data.list[].relationId` | `String` | 淘宝渠道关系ID |
| `data.list[].orderScene` | `Integer` | 淘宝订单场景（1-常规订单，2-渠道订单，3-会员运营订单） |
| `data.list[].attributionSource` | `String` | 会员归因来源 |
| `data.list[].orderStatus` | `String` | 订单状态 |
| `data.list[].syncTime` | `LocalDateTime` | 同步时间 |
| `data.list[].settleTime` | `LocalDateTime` | 结算时间 |
| `data.list[].rebateTime` | `LocalDateTime` | 返利入账时间 |
| `data.list[].refundTime` | `LocalDateTime` | 退款时间 |
| `data.list[].confirmReceiptTime` | `LocalDateTime` | 确认收货时间 |
| `data.list[].rebateFreezeStatus` | `String` | 返利冻结状态 |
| `data.list[].planUnfreezeTime` | `LocalDateTime` | 计划解冻时间 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/order/page?pageNo=1&pageSize=10&platformCode=taobao&memberId=1&memberName=张三
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1,
        "platformCode": "taobao",
        "platformOrderId": "1234567890",
        "parentOrderId": "example",
        "memberId": 1,
        "memberNickname": "示例名称",
        "itemId": "example",
        "itemTitle": "示例名称",
        "itemPic": "example",
        "itemPrice": 19.9,
        "finalPrice": 19.9,
        "couponAmount": 19.9,
        "commissionRate": 0.15,
        "commissionAmount": 19.9,
        "estimateRebate": 19.9,
        "realRebate": 19.9,
        "adzoneId": "example",
        "externalInfo": "example"
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.2 获取订单详情

- **接口名称与用途**：获取订单详情
- **HTTP 方法与完整路径**：`GET /admin-api/cps/order/get`
- **源码定位**：`CpsOrderController#getOrder`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 订单ID |
- **响应体结构表**：统一响应包装 `CommonResult<CpsOrderRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsOrderRespVO` | 返回对象 |
| `data.id` | `Long` | 订单ID |
| `data.platformCode` | `String` | 平台编码 |
| `data.platformOrderId` | `String` | 平台订单号 |
| `data.parentOrderId` | `String` | 父订单号 |
| `data.memberId` | `Long` | 会员ID |
| `data.memberNickname` | `String` | 会员昵称 |
| `data.itemId` | `String` | 商品ID |
| `data.itemTitle` | `String` | 商品标题 |
| `data.itemPic` | `String` | 商品主图 |
| `data.itemPrice` | `BigDecimal` | 商品原价（元） |
| `data.finalPrice` | `BigDecimal` | 券后价（元） |
| `data.couponAmount` | `BigDecimal` | 优惠券金额（元） |
| `data.commissionRate` | `BigDecimal` | 佣金比例（万分比） |
| `data.commissionAmount` | `BigDecimal` | 预估佣金金额（元） |
| `data.estimateRebate` | `BigDecimal` | 预估返利金额（元） |
| `data.realRebate` | `BigDecimal` | 实际返利金额（元） |
| `data.adzoneId` | `String` | 推广位ID |
| `data.externalInfo` | `String` | 外部追踪参数 |
| `data.specialId` | `String` | 淘宝会员运营ID |
| `data.relationId` | `String` | 淘宝渠道关系ID |
| `data.orderScene` | `Integer` | 淘宝订单场景（1-常规订单，2-渠道订单，3-会员运营订单） |
| `data.attributionSource` | `String` | 会员归因来源 |
| `data.orderStatus` | `String` | 订单状态 |
| `data.syncTime` | `LocalDateTime` | 同步时间 |
| `data.settleTime` | `LocalDateTime` | 结算时间 |
| `data.rebateTime` | `LocalDateTime` | 返利入账时间 |
| `data.refundTime` | `LocalDateTime` | 退款时间 |
| `data.confirmReceiptTime` | `LocalDateTime` | 确认收货时间 |
| `data.rebateFreezeStatus` | `String` | 返利冻结状态 |
| `data.planUnfreezeTime` | `LocalDateTime` | 计划解冻时间 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/order/get?id=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1,
    "platformCode": "taobao",
    "platformOrderId": "1234567890",
    "parentOrderId": "example",
    "memberId": 1,
    "memberNickname": "示例名称",
    "itemId": "example",
    "itemTitle": "示例名称",
    "itemPic": "example",
    "itemPrice": 19.9,
    "finalPrice": 19.9,
    "couponAmount": 19.9,
    "commissionRate": 0.15,
    "commissionAmount": 19.9,
    "estimateRebate": 19.9,
    "realRebate": 19.9,
    "adzoneId": "example",
    "externalInfo": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.3 获取订单归因日志分页

- **接口名称与用途**：获取订单归因日志分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/order/attribution-log/page`
- **源码定位**：`CpsOrderController#getAttributionLogPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `orderId` | Query | `Long` | 否 | 无 | 订单 ID |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `platformOrderId` | Query | `String` | 否 | 无 | 平台订单号 |
| `candidateMemberId` | Query | `Long` | 否 | 无 | 候选会员 ID |
| `attributedMemberId` | Query | `Long` | 否 | 无 | 最终归因会员 ID |
| `attributionSource` | Query | `String` | 否 | 无 | 归因来源 |
| `action` | Query | `String` | 否 | 无 | 动作 |
| `result` | Query | `String` | 否 | 无 | 归因结果 |
| `reviewStatus` | Query | `String` | 否 | 无 | 审核状态 |
| `createTime` | Query | `LocalDateTime[]` | 否 | 无 | 创建时间范围；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsOrderAttributionLogRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsOrderAttributionLogRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].orderId` | `Long` | 订单编号 |
| `data.list[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.list[].platformOrderId` | `String` | 关联对象编号 `platformOrderId` [待补充业务语义] |
| `data.list[].candidateMemberId` | `Long` | 关联对象编号 `candidateMemberId` [待补充业务语义] |
| `data.list[].attributedMemberId` | `Long` | 关联对象编号 `attributedMemberId` [待补充业务语义] |
| `data.list[].attributionSource` | `String` | 业务字段 `attributionSource` [待补充业务语义] |
| `data.list[].bindingType` | `String` | 业务字段 `bindingType` [待补充业务语义] |
| `data.list[].bindingId` | `String` | 关联对象编号 `bindingId` [待补充业务语义] |
| `data.list[].action` | `String` | 业务字段 `action` [待补充业务语义] |
| `data.list[].result` | `String` | 业务字段 `result` [待补充业务语义] |
| `data.list[].rejectReason` | `String` | 业务字段 `rejectReason` [待补充业务语义] |
| `data.list[].operatorType` | `String` | 业务字段 `operatorType` [待补充业务语义] |
| `data.list[].operatorId` | `String` | 关联对象编号 `operatorId` [待补充业务语义] |
| `data.list[].idempotencyKey` | `String` | 幂等键（防重复提交） |
| `data.list[].reviewStatus` | `String` | 业务字段 `reviewStatus` [待补充业务语义] |
| `data.list[].reviewAuditNote` | `String` | 业务字段 `reviewAuditNote` [待补充业务语义] |
| `data.list[].reviewOperatorId` | `Long` | 关联对象编号 `reviewOperatorId` [待补充业务语义] |
| `data.list[].reviewTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/order/attribution-log/page?pageNo=1&pageSize=10&orderId=1&platformCode=taobao&platformOrderId=TB20260713001&candidateMemberId=1001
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
        "orderId": 1001,
        "platformCode": "taobao",
        "platformOrderId": "taobao",
        "candidateMemberId": 1001,
        "attributedMemberId": 1001,
        "attributionSource": "example",
        "bindingType": "example",
        "bindingId": "example",
        "action": "example",
        "result": "example",
        "rejectReason": "example",
        "operatorType": "example",
        "operatorId": "example",
        "idempotencyKey": "idem-20261201-0001",
        "reviewStatus": "SUCCESS",
        "reviewAuditNote": "example",
        "reviewOperatorId": 1001
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.4 获取订单申领审核分页

- **接口名称与用途**：获取订单申领审核分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/order/claim/page`
- **源码定位**：`CpsOrderController#getClaimPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:attribution-bind')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `orderId` | Query | `Long` | 否 | 无 | 订单 ID |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `platformOrderId` | Query | `String` | 否 | 无 | 平台订单号 |
| `candidateMemberId` | Query | `Long` | 否 | 无 | 候选会员 ID |
| `attributedMemberId` | Query | `Long` | 否 | 无 | 最终归因会员 ID |
| `attributionSource` | Query | `String` | 否 | 无 | 归因来源 |
| `action` | Query | `String` | 否 | 无 | 动作 |
| `result` | Query | `String` | 否 | 无 | 归因结果 |
| `reviewStatus` | Query | `String` | 否 | 无 | 审核状态 |
| `createTime` | Query | `LocalDateTime[]` | 否 | 无 | 创建时间范围；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsOrderAttributionLogRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsOrderAttributionLogRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].orderId` | `Long` | 订单编号 |
| `data.list[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.list[].platformOrderId` | `String` | 关联对象编号 `platformOrderId` [待补充业务语义] |
| `data.list[].candidateMemberId` | `Long` | 关联对象编号 `candidateMemberId` [待补充业务语义] |
| `data.list[].attributedMemberId` | `Long` | 关联对象编号 `attributedMemberId` [待补充业务语义] |
| `data.list[].attributionSource` | `String` | 业务字段 `attributionSource` [待补充业务语义] |
| `data.list[].bindingType` | `String` | 业务字段 `bindingType` [待补充业务语义] |
| `data.list[].bindingId` | `String` | 关联对象编号 `bindingId` [待补充业务语义] |
| `data.list[].action` | `String` | 业务字段 `action` [待补充业务语义] |
| `data.list[].result` | `String` | 业务字段 `result` [待补充业务语义] |
| `data.list[].rejectReason` | `String` | 业务字段 `rejectReason` [待补充业务语义] |
| `data.list[].operatorType` | `String` | 业务字段 `operatorType` [待补充业务语义] |
| `data.list[].operatorId` | `String` | 关联对象编号 `operatorId` [待补充业务语义] |
| `data.list[].idempotencyKey` | `String` | 幂等键（防重复提交） |
| `data.list[].reviewStatus` | `String` | 业务字段 `reviewStatus` [待补充业务语义] |
| `data.list[].reviewAuditNote` | `String` | 业务字段 `reviewAuditNote` [待补充业务语义] |
| `data.list[].reviewOperatorId` | `Long` | 关联对象编号 `reviewOperatorId` [待补充业务语义] |
| `data.list[].reviewTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/order/claim/page?pageNo=1&pageSize=10&orderId=1&platformCode=taobao&platformOrderId=TB20260713001&candidateMemberId=1001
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
        "orderId": 1001,
        "platformCode": "taobao",
        "platformOrderId": "taobao",
        "candidateMemberId": 1001,
        "attributedMemberId": 1001,
        "attributionSource": "example",
        "bindingType": "example",
        "bindingId": "example",
        "action": "example",
        "result": "example",
        "rejectReason": "example",
        "operatorType": "example",
        "operatorId": "example",
        "idempotencyKey": "idem-20261201-0001",
        "reviewStatus": "SUCCESS",
        "reviewAuditNote": "example",
        "reviewOperatorId": 1001
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.5 审核订单申领

- **接口名称与用途**：审核订单申领
- **HTTP 方法与完整路径**：`POST /admin-api/cps/order/claim/review`
- **源码定位**：`CpsOrderController#reviewClaim`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:attribution-bind')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `claimId` | Body | `Long` | 是 | @NotNull(申领记录ID不能为空) | 关联对象编号 `claimId` [待补充业务语义] |
| `approved` | Body | `Boolean` | 是 | @NotNull(审核结论不能为空) | 业务字段 `approved` [待补充业务语义] |
| `auditNote` | Body | `String` | 是 | @NotBlank(审核说明不能为空), @Size(max = 500, message = "审核说明长度不能超过500个字符") | 业务字段 `auditNote` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<CpsOrderClaimResult>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsOrderClaimResult` | 返回对象 |
| `data.claimId` | `Long` | 关联对象编号 `claimId` [待补充业务语义] |
| `data.orderId` | `Long` | 订单编号 |
| `data.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.platformOrderId` | `String` | 关联对象编号 `platformOrderId` [待补充业务语义] |
| `data.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.message` | `String` | 业务字段 `message` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "claimId": 1001,
  "approved": true,
  "auditNote": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "claimId": 1001,
    "orderId": 1001,
    "platformCode": "taobao",
    "platformOrderId": "taobao",
    "status": "SUCCESS",
    "message": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 1.4.1.6 获取订单同步检查点分页

- **接口名称与用途**：获取订单同步检查点分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/order/sync-checkpoint/page`
- **源码定位**：`CpsOrderController#getSyncCheckpointPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `vendorCode` | Query | `String` | 否 | 无 | 供应商编码 |
| `orderScene` | Query | `Integer` | 否 | 无 | 订单场景 |
| `queryType` | Query | `String` | 否 | 无 | 查询类型 |
| `paginationMode` | Query | `String` | 否 | 无 | 分页模式 |
| `lastSyncStatus` | Query | `String` | 否 | 无 | 最后同步状态 |
| `updateTime` | Query | `LocalDateTime[]` | 否 | 无 | 更新时间范围；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsOrderSyncCheckpointRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsOrderSyncCheckpointRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.list[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.list[].orderScene` | `Integer` | 业务字段 `orderScene` [待补充业务语义] |
| `data.list[].queryType` | `String` | 业务字段 `queryType` [待补充业务语义] |
| `data.list[].paginationMode` | `String` | 业务字段 `paginationMode` [待补充业务语义] |
| `data.list[].nextCursor` | `String` | 业务字段 `nextCursor` [待补充业务语义] |
| `data.list[].nextPageNo` | `Integer` | 业务字段 `nextPageNo` [待补充业务语义] |
| `data.list[].watermarkTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].lastSyncStatus` | `String` | 业务字段 `lastSyncStatus` [待补充业务语义] |
| `data.list[].lastSuccessCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.list[].lastFailureCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.list[].failureSummary` | `String` | 业务字段 `failureSummary` [待补充业务语义] |
| `data.list[].version` | `Integer` | 业务字段 `version` [待补充业务语义] |
| `data.list[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
| `data.list[].updateTime` | `LocalDateTime` | 更新时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/order/sync-checkpoint/page?pageNo=1&pageSize=10&platformCode=taobao&vendorCode=dataoke&orderScene=2&queryType=4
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
        "platformCode": "taobao",
        "vendorCode": "dataoke",
        "orderScene": 1,
        "queryType": "无线蓝牙耳机",
        "paginationMode": "example",
        "nextCursor": "example",
        "nextPageNo": 1,
        "watermarkTime": 1764576000000,
        "lastSyncStatus": "SUCCESS",
        "lastSuccessCount": 1,
        "lastFailureCount": 1,
        "failureSummary": "example",
        "version": 1,
        "createTime": 1764576000000,
        "updateTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.7 获取订单同步失败恢复队列分页

- **接口名称与用途**：获取订单同步失败恢复队列分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/order/sync-failure/page`
- **源码定位**：`CpsOrderController#getSyncFailurePage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `vendorCode` | Query | `String` | 否 | 无 | 供应商编码 |
| `orderScene` | Query | `Integer` | 否 | 无 | 订单场景 |
| `queryType` | Query | `String` | 否 | 无 | 查询时间类型 |
| `failureStage` | Query | `String` | 否 | 无 | 失败阶段 |
| `status` | Query | `String` | 否 | 无 | 恢复状态 |
| `createTime` | Query | `LocalDateTime[]` | 否 | 无 | 创建时间 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsOrderSyncFailureRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsOrderSyncFailureRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.list[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.list[].orderScene` | `Integer` | 业务字段 `orderScene` [待补充业务语义] |
| `data.list[].queryType` | `String` | 业务字段 `queryType` [待补充业务语义] |
| `data.list[].paginationMode` | `String` | 业务字段 `paginationMode` [待补充业务语义] |
| `data.list[].pageNo` | `Integer` | 页码，从 1 开始 |
| `data.list[].nextCursor` | `String` | 业务字段 `nextCursor` [待补充业务语义] |
| `data.list[].syncBatchNo` | `String` | 业务字段 `syncBatchNo` [待补充业务语义] |
| `data.list[].failureStage` | `String` | 业务字段 `failureStage` [待补充业务语义] |
| `data.list[].requestSnapshot` | `String` | 业务字段 `requestSnapshot` [待补充业务语义] |
| `data.list[].rawSummary` | `String` | 业务字段 `rawSummary` [待补充业务语义] |
| `data.list[].failureReason` | `String` | 业务字段 `failureReason` [待补充业务语义] |
| `data.list[].status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.list[].retryCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.list[].maxRetryCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.list[].nextRetryTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].lastReplayTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].replayOperatorId` | `Long` | 关联对象编号 `replayOperatorId` [待补充业务语义] |
| `data.list[].replayAuditNote` | `String` | 业务字段 `replayAuditNote` [待补充业务语义] |
| `data.list[].idempotencyKey` | `String` | 幂等键（防重复提交） |
| `data.list[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
| `data.list[].updateTime` | `LocalDateTime` | 更新时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/order/sync-failure/page?pageNo=1&pageSize=10&platformCode=taobao&vendorCode=dataoke&orderScene=1&queryType=无线蓝牙耳机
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
        "platformCode": "taobao",
        "vendorCode": "dataoke",
        "orderScene": 1,
        "queryType": "无线蓝牙耳机",
        "paginationMode": "example",
        "pageNo": 1,
        "nextCursor": "example",
        "syncBatchNo": "example",
        "failureStage": "example",
        "requestSnapshot": "example",
        "rawSummary": "example",
        "failureReason": "example",
        "status": "SUCCESS",
        "retryCount": 1,
        "maxRetryCount": 1,
        "nextRetryTime": 1764576000000,
        "lastReplayTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.8 删除订单

- **接口名称与用途**：删除订单
- **HTTP 方法与完整路径**：`DELETE /admin-api/cps/order/delete`
- **源码定位**：`CpsOrderController#deleteOrder`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 订单ID |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/cps/order/delete?id=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.9 批量删除订单

- **接口名称与用途**：批量删除订单
- **HTTP 方法与完整路径**：`DELETE /admin-api/cps/order/delete-list`
- **源码定位**：`CpsOrderController#deleteOrderList`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `ids` | Query | `List<Long>` | 是 | 无 | 订单ID列表 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/cps/order/delete-list?ids=[1001]
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.10 手动触发订单同步

- **接口名称与用途**：手动触发订单同步（立即拉取指定平台订单；大淘客只接收开始时间并固定同步后续3小时）
- **HTTP 方法与完整路径**：`POST /admin-api/cps/order/sync`
- **源码定位**：`CpsOrderController#manualSync`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:sync')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Query | `String` | 是 | 无 | 平台编码（taobao/jd/pdd/douyin） |
| `vendorCode` | Query | `String` | 否 | 无 | API 供应商编码；为空时使用平台默认供应商 |
| `hours` | Query | `Integer` | 否 | 无 | 向前追溯小时数，默认2；默认值 `2` |
| `queryType` | Query | `Integer` | 否 | 无 | 查询时间维度：1下单时间 2付款时间 3结算时间 4更新时间，默认1；默认值 `1` |
| `orderStatus` | Query | `Integer` | 否 | 无 | 供应商原始订单状态；为空时同步全部状态 |
| `startTime` | Query | `LocalDateTime` | 否 | 无 | 同步起始时间，格式 yyyy-MM-dd HH:mm:ss |
| `endTime` | Query | `LocalDateTime` | 否 | 无 | 同步结束时间；大淘客传入开始时间时由服务端固定为开始时间加3小时 |
- **响应体结构表**：统一响应包装 `CommonResult<String>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `String` | 返回的字符串结果 |
- **请求 / 响应 JSON 示例**：

```http
POST /admin-api/cps/order/sync?platformCode=taobao&vendorCode=dataoke&hours=2&queryType=4&orderStatus=1&startTime=1764576000000&endTime=1764576000000
```

```json
{
  "code": 0,
  "msg": "",
  "data": "ok"
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.11 创建订单同步补偿批次

- **接口名称与用途**：创建订单同步补偿批次
- **HTTP 方法与完整路径**：`POST /admin-api/cps/order/sync/batches`
- **源码定位**：`CpsOrderController#createSyncBatch`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:sync')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `createTime` | Body | `LocalDateTime` | 否 | 无 | 创建时间 |
| `updateTime` | Body | `LocalDateTime` | 否 | 无 | 最后更新时间 |
| `creator` | Body | `String` | 否 | 无 | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `updater` | Body | `String` | 否 | 无 | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `deleted` | Body | `Boolean` | 否 | 无 | 是否删除 |
| `tenantId` | Body | `Long` | 否 | 无 | 多租户编号 |
| `id` | Body | `Long` | 否 | 无 | 主键编号 |
| `batchNo` | Body | `String` | 否 | 无 | 业务字段 `batchNo` [待补充业务语义] |
| `batchType` | Body | `String` | 否 | 无 | 业务字段 `batchType` [待补充业务语义] |
| `queryType` | Body | `Integer` | 否 | 无 | 业务字段 `queryType` [待补充业务语义] |
| `platformCode` | Body | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `vendorCode` | Body | `String` | 否 | 无 | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `startTime` | Body | `LocalDateTime` | 否 | 无 | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `endTime` | Body | `LocalDateTime` | 否 | 无 | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `status` | Body | `String` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `totalWindows` | Body | `Integer` | 否 | 无 | 业务字段 `totalWindows` [待补充业务语义] |
| `successWindows` | Body | `Integer` | 否 | 无 | 业务字段 `successWindows` [待补充业务语义] |
| `failedWindows` | Body | `Integer` | 否 | 无 | 业务字段 `failedWindows` [待补充业务语义] |
| `retryWindows` | Body | `Integer` | 否 | 无 | 业务字段 `retryWindows` [待补充业务语义] |
| `failureSummary` | Body | `String` | 否 | 无 | 业务字段 `failureSummary` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<CpsOrderSyncBatchDO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsOrderSyncBatchDO` | 返回对象 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.deleted` | `Boolean` | 是否删除 |
| `data.tenantId` | `Long` | 多租户编号 |
| `data.id` | `Long` | 主键编号 |
| `data.batchNo` | `String` | 业务字段 `batchNo` [待补充业务语义] |
| `data.batchType` | `String` | 业务字段 `batchType` [待补充业务语义] |
| `data.queryType` | `Integer` | 业务字段 `queryType` [待补充业务语义] |
| `data.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.startTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.endTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.totalWindows` | `Integer` | 业务字段 `totalWindows` [待补充业务语义] |
| `data.successWindows` | `Integer` | 业务字段 `successWindows` [待补充业务语义] |
| `data.failedWindows` | `Integer` | 业务字段 `failedWindows` [待补充业务语义] |
| `data.retryWindows` | `Integer` | 业务字段 `retryWindows` [待补充业务语义] |
| `data.failureSummary` | `String` | 业务字段 `failureSummary` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "createTime": 1764576000000,
  "updateTime": 1764576000000,
  "creator": "example",
  "updater": "example",
  "deleted": false,
  "tenantId": 1001,
  "id": 1001,
  "batchNo": "example",
  "batchType": "example",
  "queryType": 1,
  "platformCode": "taobao",
  "vendorCode": "dataoke",
  "startTime": 1764576000000,
  "endTime": 1764576000000,
  "status": "SUCCESS",
  "totalWindows": 1,
  "successWindows": 1,
  "failedWindows": 1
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
    "batchNo": "example",
    "batchType": "example",
    "queryType": 1,
    "platformCode": "taobao",
    "vendorCode": "dataoke",
    "startTime": 1764576000000,
    "endTime": 1764576000000,
    "status": "SUCCESS",
    "totalWindows": 1,
    "successWindows": 1,
    "failedWindows": 1
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.12 查询订单同步批次

- **接口名称与用途**：查询订单同步批次
- **HTTP 方法与完整路径**：`GET /admin-api/cps/order/sync/batches`
- **源码定位**：`CpsOrderController#getSyncBatchPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `int` | 否 | 无 | 页码，从 1 开始；默认值 `1` |
| `pageSize` | Query | `int` | 否 | 无 | 每页条数（最大 200；导出可传 -1）；默认值 `10` |
| `platformCode` | Query | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `status` | Query | `String` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `batchType` | Query | `String` | 否 | 无 | 业务字段 `batchType` [待补充业务语义] |
| `queryType` | Query | `Integer` | 否 | 无 | 业务字段 `queryType` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsOrderSyncBatchDO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsOrderSyncBatchDO>` | 当前页数据列表 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
| `data.list[].updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.list[].creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.list[].updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.list[].deleted` | `Boolean` | 是否删除 |
| `data.list[].tenantId` | `Long` | 多租户编号 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].batchNo` | `String` | 业务字段 `batchNo` [待补充业务语义] |
| `data.list[].batchType` | `String` | 业务字段 `batchType` [待补充业务语义] |
| `data.list[].queryType` | `Integer` | 业务字段 `queryType` [待补充业务语义] |
| `data.list[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.list[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.list[].startTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].endTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.list[].totalWindows` | `Integer` | 业务字段 `totalWindows` [待补充业务语义] |
| `data.list[].successWindows` | `Integer` | 业务字段 `successWindows` [待补充业务语义] |
| `data.list[].failedWindows` | `Integer` | 业务字段 `failedWindows` [待补充业务语义] |
| `data.list[].retryWindows` | `Integer` | 业务字段 `retryWindows` [待补充业务语义] |
| `data.list[].failureSummary` | `String` | 业务字段 `failureSummary` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/order/sync/batches?pageNo=1&pageSize=10&platformCode=taobao&status=SUCCESS&batchType=example&queryType=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "createTime": 1764576000000,
        "updateTime": 1764576000000,
        "creator": "example",
        "updater": "example",
        "deleted": false,
        "tenantId": 1001,
        "id": 1001,
        "batchNo": "example",
        "batchType": "example",
        "queryType": 1,
        "platformCode": "taobao",
        "vendorCode": "dataoke",
        "startTime": 1764576000000,
        "endTime": 1764576000000,
        "status": "SUCCESS",
        "totalWindows": 1,
        "successWindows": 1,
        "failedWindows": 1
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.13 查询订单同步窗口

- **接口名称与用途**：查询订单同步窗口
- **HTTP 方法与完整路径**：`GET /admin-api/cps/order/sync/batches/{id}/windows`
- **源码定位**：`CpsOrderController#getSyncBatchWindows`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Path | `Long` | 是 | 无 | 主键编号 |
| `pageNo` | Query | `int` | 否 | 无 | 页码，从 1 开始；默认值 `1` |
| `pageSize` | Query | `int` | 否 | 无 | 每页条数（最大 200；导出可传 -1）；默认值 `50` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsOrderSyncWindowDO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsOrderSyncWindowDO>` | 当前页数据列表 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
| `data.list[].updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.list[].creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.list[].updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.list[].deleted` | `Boolean` | 是否删除 |
| `data.list[].tenantId` | `Long` | 多租户编号 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].batchId` | `Long` | 关联对象编号 `batchId` [待补充业务语义] |
| `data.list[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.list[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.list[].orderScene` | `Integer` | 业务字段 `orderScene` [待补充业务语义] |
| `data.list[].queryType` | `Integer` | 业务字段 `queryType` [待补充业务语义] |
| `data.list[].windowStart` | `LocalDateTime` | 业务字段 `windowStart` [待补充业务语义] |
| `data.list[].windowEnd` | `LocalDateTime` | 业务字段 `windowEnd` [待补充业务语义] |
| `data.list[].status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.list[].paginationMode` | `String` | 业务字段 `paginationMode` [待补充业务语义] |
| `data.list[].nextCursor` | `String` | 业务字段 `nextCursor` [待补充业务语义] |
| `data.list[].nextPageNo` | `Integer` | 业务字段 `nextPageNo` [待补充业务语义] |
| `data.list[].retryCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.list[].maxRetryCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.list[].nextRetryTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].leaseOwner` | `String` | 业务字段 `leaseOwner` [待补充业务语义] |
| `data.list[].leaseUntil` | `LocalDateTime` | 业务字段 `leaseUntil` [待补充业务语义] |
| `data.list[].lastErrorCode` | `String` | 业务字段 `lastErrorCode` [待补充业务语义] |
| `data.list[].lastErrorMessage` | `String` | 业务字段 `lastErrorMessage` [待补充业务语义] |
| `data.list[].fetchedCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.list[].newCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.list[].updateCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.list[].skipCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.list[].completedTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
| `data.list[].cursorHistory` | `String` | 业务字段 `cursorHistory` [待补充业务语义] |
| `data.list[].streamType` | `String` | 业务字段 `streamType` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/order/sync/batches/1001/windows?pageNo=1&pageSize=10
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "createTime": 1764576000000,
        "updateTime": 1764576000000,
        "creator": "example",
        "updater": "example",
        "deleted": false,
        "tenantId": 1001,
        "id": 1001,
        "batchId": 1001,
        "platformCode": "taobao",
        "vendorCode": "dataoke",
        "orderScene": 1,
        "queryType": 1,
        "windowStart": 1764576000000,
        "windowEnd": 1764576000000,
        "status": "SUCCESS",
        "paginationMode": "example",
        "nextCursor": "example",
        "nextPageNo": 1
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.14 控制订单同步批次

- **接口名称与用途**：控制订单同步批次
- **HTTP 方法与完整路径**：`POST /admin-api/cps/order/sync/batches/{id}/{action}`
- **源码定位**：`CpsOrderController#controlSyncBatch`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:sync')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Path | `Long` | 是 | 无 | 主键编号 |
| `action` | Path | `String` | 是 | 无 | 业务字段 `action` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
POST /admin-api/cps/order/sync/batches/1001/1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.15 重放订单同步窗口

- **接口名称与用途**：重放订单同步窗口
- **HTTP 方法与完整路径**：`POST /admin-api/cps/order/sync/windows/{id}/replay`
- **源码定位**：`CpsOrderController#replaySyncWindow`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:sync')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Path | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
POST /admin-api/cps/order/sync/windows/1001/replay
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.16 删除订单同步补偿批次

- **接口名称与用途**：删除订单同步补偿批次
- **HTTP 方法与完整路径**：`DELETE /admin-api/cps/order/sync/batches/{id}`
- **源码定位**：`CpsOrderController#deleteSyncBatch`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:sync')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Path | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/cps/order/sync/batches/1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.17 查询订单同步指标

- **接口名称与用途**：查询订单同步指标
- **HTTP 方法与完整路径**：`GET /admin-api/cps/order/sync/metrics`
- **源码定位**：`CpsOrderController#getSyncMetrics`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:query')")`
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<Map<String, Object>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Map<String, Object>` | 业务数据（`Map<String, Object>`） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/order/sync/metrics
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
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.18 获取订单自动同步策略配置

- **接口名称与用途**：获取订单自动同步策略配置
- **HTTP 方法与完整路径**：`GET /admin-api/cps/order/sync/policy/get`
- **源码定位**：`CpsOrderController#getSyncPolicy`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Query | `String` | 是 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `vendorCode` | Query | `String` | 是 | 无 | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
- **响应体结构表**：统一响应包装 `CommonResult<CpsOrderSyncPolicyDO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsOrderSyncPolicyDO` | 返回对象 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.deleted` | `Boolean` | 是否删除 |
| `data.tenantId` | `Long` | 多租户编号 |
| `data.id` | `Long` | 主键编号 |
| `data.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.orderScene` | `Integer` | 业务字段 `orderScene` [待补充业务语义] |
| `data.enabled` | `Boolean` | 业务字段 `enabled` [待补充业务语义] |
| `data.queryType` | `Integer` | 业务字段 `queryType` [待补充业务语义] |
| `data.intervalSeconds` | `Integer` | 业务字段 `intervalSeconds` [待补充业务语义] |
| `data.lookbackDays` | `Integer` | 业务字段 `lookbackDays` [待补充业务语义] |
| `data.overlapMinutes` | `Integer` | 业务字段 `overlapMinutes` [待补充业务语义] |
| `data.safetyDelaySeconds` | `Integer` | 业务字段 `safetyDelaySeconds` [待补充业务语义] |
| `data.windowMinutes` | `Integer` | 业务字段 `windowMinutes` [待补充业务语义] |
| `data.pageSize` | `Integer` | 每页条数（最大 200；导出可传 -1） |
| `data.maxPages` | `Integer` | 业务字段 `maxPages` [待补充业务语义] |
| `data.maxConcurrency` | `Integer` | 业务字段 `maxConcurrency` [待补充业务语义] |
| `data.rateLimitPerMinute` | `Integer` | 业务字段 `rateLimitPerMinute` [待补充业务语义] |
| `data.maxRetryCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.reconcileDays` | `Integer` | 业务字段 `reconcileDays` [待补充业务语义] |
| `data.reconcileIntervalHours` | `Integer` | 业务字段 `reconcileIntervalHours` [待补充业务语义] |
| `data.requestTimeoutSeconds` | `Integer` | 业务字段 `requestTimeoutSeconds` [待补充业务语义] |
| `data.plannedThrough` | `LocalDateTime` | 业务字段 `plannedThrough` [待补充业务语义] |
| `data.nextRunTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.nextReconcileTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.nextRequestTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/order/sync/policy/get?platformCode=taobao&vendorCode=dataoke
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
    "platformCode": "taobao",
    "vendorCode": "dataoke",
    "orderScene": 1,
    "enabled": true,
    "queryType": 1,
    "intervalSeconds": 1,
    "lookbackDays": 1,
    "overlapMinutes": 1,
    "safetyDelaySeconds": 1,
    "windowMinutes": 1,
    "pageSize": 10
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.19 保存订单自动同步策略配置

- **接口名称与用途**：保存订单自动同步策略配置
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/order/sync/policy/save`
- **源码定位**：`CpsOrderController#saveSyncPolicy`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:sync')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Body | `String` | 是 | @NotBlank | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `vendorCode` | Body | `String` | 是 | @NotBlank | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `enabled` | Body | `Boolean` | 否 | 无 | 业务字段 `enabled` [待补充业务语义] |
| `queryType` | Body | `Integer` | 否 | 无 | 业务字段 `queryType` [待补充业务语义] |
| `intervalSeconds` | Body | `Integer` | 否 | 无 | 业务字段 `intervalSeconds` [待补充业务语义] |
| `lookbackDays` | Body | `Integer` | 否 | 无 | 业务字段 `lookbackDays` [待补充业务语义] |
| `overlapMinutes` | Body | `Integer` | 否 | 无 | 业务字段 `overlapMinutes` [待补充业务语义] |
| `safetyDelaySeconds` | Body | `Integer` | 否 | 无 | 业务字段 `safetyDelaySeconds` [待补充业务语义] |
| `windowMinutes` | Body | `Integer` | 否 | 无 | 业务字段 `windowMinutes` [待补充业务语义] |
| `pageSize` | Body | `Integer` | 否 | 无 | 每页条数（最大 200；导出可传 -1） |
| `maxPages` | Body | `Integer` | 否 | 无 | 业务字段 `maxPages` [待补充业务语义] |
| `rateLimitPerMinute` | Body | `Integer` | 否 | 无 | 业务字段 `rateLimitPerMinute` [待补充业务语义] |
| `maxRetryCount` | Body | `Integer` | 否 | 无 | 数量统计字段 [待补充业务语义] |
| `reconcileDays` | Body | `Integer` | 否 | 无 | 业务字段 `reconcileDays` [待补充业务语义] |
| `reconcileIntervalHours` | Body | `Integer` | 否 | 无 | 业务字段 `reconcileIntervalHours` [待补充业务语义] |
| `requestTimeoutSeconds` | Body | `Integer` | 否 | 无 | 业务字段 `requestTimeoutSeconds` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "platformCode": "taobao",
  "vendorCode": "dataoke",
  "enabled": true,
  "queryType": 1,
  "intervalSeconds": 1,
  "lookbackDays": 1,
  "overlapMinutes": 1,
  "safetyDelaySeconds": 1,
  "windowMinutes": 1,
  "pageSize": 10,
  "maxPages": 1,
  "rateLimitPerMinute": 1500,
  "maxRetryCount": 1,
  "reconcileDays": 1,
  "reconcileIntervalHours": 1,
  "requestTimeoutSeconds": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.20 人工重放订单同步失败记录

- **接口名称与用途**：人工重放订单同步失败记录
- **HTTP 方法与完整路径**：`POST /admin-api/cps/order/sync-failure/replay`
- **源码定位**：`CpsOrderController#replaySyncFailure`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:sync')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 是 | @NotNull(失败记录编号不能为空) | 主键编号 |
| `operatorId` | Body | `Long` | 否 | 无 | 操作人编号；自动化调用无法获得登录上下文时由调用方显式传入 |
| `auditNote` | Body | `String` | 否 | 无 | 审计说明 |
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
  "operatorId": 1001,
  "auditNote": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.21 获取平台账单对账差异分页

- **接口名称与用途**：获取平台账单对账差异分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/order/platform-bill-diff/page`
- **源码定位**：`CpsOrderController#getPlatformBillDiffPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `platformCode` | Query | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `vendorCode` | Query | `String` | 否 | 无 | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `billBatchNo` | Query | `String` | 否 | 无 | 业务字段 `billBatchNo` [待补充业务语义] |
| `platformOrderId` | Query | `String` | 否 | 无 | 关联对象编号 `platformOrderId` [待补充业务语义] |
| `diffType` | Query | `String` | 否 | 无 | 业务字段 `diffType` [待补充业务语义] |
| `diffStatus` | Query | `String` | 否 | 无 | 业务字段 `diffStatus` [待补充业务语义] |
| `createTime` | Query | `LocalDateTime[]` | 否 | 无 | 创建时间（毫秒时间戳）；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsPlatformBillDiffRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsPlatformBillDiffRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].billRowId` | `Long` | 关联对象编号 `billRowId` [待补充业务语义] |
| `data.list[].orderId` | `Long` | 订单编号 |
| `data.list[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.list[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.list[].billBatchNo` | `String` | 业务字段 `billBatchNo` [待补充业务语义] |
| `data.list[].platformOrderId` | `String` | 关联对象编号 `platformOrderId` [待补充业务语义] |
| `data.list[].diffType` | `String` | 业务字段 `diffType` [待补充业务语义] |
| `data.list[].diffStatus` | `String` | 业务字段 `diffStatus` [待补充业务语义] |
| `data.list[].diffSummary` | `String` | 业务字段 `diffSummary` [待补充业务语义] |
| `data.list[].orderCommissionAmount` | `BigDecimal` | 业务字段 `orderCommissionAmount` [待补充业务语义] |
| `data.list[].billCommissionAmount` | `BigDecimal` | 业务字段 `billCommissionAmount` [待补充业务语义] |
| `data.list[].billRefundAmount` | `BigDecimal` | 业务字段 `billRefundAmount` [待补充业务语义] |
| `data.list[].orderStatus` | `String` | 业务字段 `orderStatus` [待补充业务语义] |
| `data.list[].billStatus` | `String` | 业务字段 `billStatus` [待补充业务语义] |
| `data.list[].orderSettleTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].billSettleTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].handleConclusion` | `String` | 业务字段 `handleConclusion` [待补充业务语义] |
| `data.list[].handleAuditNote` | `String` | 业务字段 `handleAuditNote` [待补充业务语义] |
| `data.list[].handleOperatorId` | `Long` | 关联对象编号 `handleOperatorId` [待补充业务语义] |
| `data.list[].handleTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/order/platform-bill-diff/page?pageNo=1&pageSize=10&platformCode=taobao&vendorCode=dataoke&billBatchNo=example&platformOrderId=taobao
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
        "billRowId": 1001,
        "orderId": 1001,
        "platformCode": "taobao",
        "vendorCode": "dataoke",
        "billBatchNo": "example",
        "platformOrderId": "taobao",
        "diffType": "example",
        "diffStatus": "SUCCESS",
        "diffSummary": "example",
        "orderCommissionAmount": 19.9,
        "billCommissionAmount": 19.9,
        "billRefundAmount": 19.9,
        "orderStatus": "SUCCESS",
        "billStatus": "SUCCESS",
        "orderSettleTime": 1764576000000,
        "billSettleTime": 1764576000000,
        "handleConclusion": "example"
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.22 处理平台账单对账差异

- **接口名称与用途**：处理平台账单对账差异
- **HTTP 方法与完整路径**：`POST /admin-api/cps/order/platform-bill-diff/handle`
- **源码定位**：`CpsOrderController#handlePlatformBillDiff`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:sync')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 是 | @NotNull | 主键编号 |
| `operatorId` | Body | `Long` | 是 | @NotNull | 关联对象编号 `operatorId` [待补充业务语义] |
| `conclusion` | Body | `String` | 否 | 无 | 业务字段 `conclusion` [待补充业务语义] |
| `auditNote` | Body | `String` | 否 | 无 | 业务字段 `auditNote` [待补充业务语义] |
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
  "operatorId": 1001,
  "conclusion": "example",
  "auditNote": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.23 请求重拉平台账单差异订单

- **接口名称与用途**：请求重拉平台账单差异订单
- **HTTP 方法与完整路径**：`POST /admin-api/cps/order/platform-bill-diff/repull`
- **源码定位**：`CpsOrderController#requestPlatformBillDiffRepull`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:sync')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 是 | @NotNull | 主键编号 |
| `operatorId` | Body | `Long` | 是 | @NotNull | 关联对象编号 `operatorId` [待补充业务语义] |
| `conclusion` | Body | `String` | 否 | 无 | 业务字段 `conclusion` [待补充业务语义] |
| `auditNote` | Body | `String` | 否 | 无 | 业务字段 `auditNote` [待补充业务语义] |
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
  "operatorId": 1001,
  "conclusion": "example",
  "auditNote": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

#### 1.4.1.24 手动绑定 special_id 到会员

- **接口名称与用途**：手动绑定 special_id 到会员
- **HTTP 方法与完整路径**：`POST /admin-api/cps/order/bind-special-id-member`
- **源码定位**：`CpsOrderController#bindSpecialIdToMember`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:attribution-bind')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `orderId` | Body | `Long` | 是 | @NotNull(订单ID不能为空) | 订单ID |
| `memberId` | Body | `Long` | 是 | @NotNull(会员ID不能为空), @Positive(message = "会员ID必须为正数") | 会员ID |
| `idempotencyKey` | Body | `String` | 是 | @NotBlank(请求幂等键不能为空), @Size(max = 128, message = "请求幂等键长度不能超过128个字符") | 请求幂等键 |
| `auditNote` | Body | `String` | 否 | @Size(max = 500, message = "人工复核说明长度不能超过500个字符") | 人工复核说明 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "orderId": 1,
  "memberId": 1001,
  "idempotencyKey": "manual-bind-20260714-0001",
  "auditNote": "平台截图与会员申诉单一致"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 1.4.1.25 手动归属订单会员

- **接口名称与用途**：手动归属订单会员
- **HTTP 方法与完整路径**：`POST /admin-api/cps/order/manual-attribution`
- **源码定位**：`CpsOrderController#manuallyAttributeOrder`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:attribution-bind')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `orderId` | Body | `Long` | 是 | @NotNull(订单ID不能为空) | 订单ID |
| `memberId` | Body | `Long` | 是 | @NotNull(会员ID不能为空), @Positive(message = "会员ID必须为正数") | 会员ID |
| `idempotencyKey` | Body | `String` | 是 | @NotBlank(请求幂等键不能为空), @Size(max = 128, message = "请求幂等键长度不能超过128个字符") | 请求幂等键 |
| `auditNote` | Body | `String` | 否 | @Size(max = 500, message = "人工复核说明长度不能超过500个字符") | 人工复核说明 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "orderId": 1,
  "memberId": 1001,
  "idempotencyKey": "manual-attribution-20260903-0001",
  "auditNote": "平台订单截图与会员申诉单一致"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 1.4.1.26 查询订单资金追溯链路

- **接口名称与用途**：查询订单资金追溯链路
- **HTTP 方法与完整路径**：`GET /admin-api/cps/order/funds-trace`
- **源码定位**：`CpsOrderController#traceFunds`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/order/CpsOrderController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `orderId` | Query | `Long` | 否 | 无 | 订单ID |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `platformOrderId` | Query | `String` | 否 | 无 | 平台订单号 |
| `businessId` | Query | `String` | 否 | 无 | 业务单号 |
| `idempotencyKey` | Query | `String` | 否 | 无 | 幂等键 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsFundsTraceResult>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsFundsTraceResult` | 返回对象 |
| `data.order` | `CpsOrderDO` | 业务字段 `order` [待补充业务语义] |
| `data.order.createTime` | `LocalDateTime` | 创建时间 |
| `data.order.updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.order.creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.order.updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.order.deleted` | `Boolean` | 是否删除 |
| `data.order.tenantId` | `Long` | 多租户编号 |
| `data.order.id` | `Long` | 主键ID |
| `data.order.platformCode` | `String` | 平台编码 |
| `data.order.vendorCode` | `String` | 订单来源供应商；不得从供应商切换后的默认配置推断历史来源。 |
| `data.order.platformUpdateTime` | `LocalDateTime` | 平台快照的业务更新时间，用于拒绝陈旧回调和拉单快照。 |
| `data.order.platformOrderTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.order.syncReviewReason` | `String` | 业务字段 `syncReviewReason` [待补充业务语义] |
| `data.order.attributionStatus` | `String` | BOUND / UNATTRIBUTED / CONFLICT / REJECTED，冲突会阻断自动结算。 |
| `data.order.attributionFailureReason` | `String` | 业务字段 `attributionFailureReason` [待补充业务语义] |
| `data.order.attributionNextRetryTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.order.attributionRetryCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.order.refundAmountCent` | `Long` | 平台返回的明细累计净退款/退佣，整数分；撤销后可下降。 |
| `data.order.refundCommissionCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.order.refundStatus` | `String` | 业务字段 `refundStatus` [待补充业务语义] |
| `data.order.refundUpdateTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.order.refundFailureReason` | `String` | 业务字段 `refundFailureReason` [待补充业务语义] |
| `data.order.platformOrderId` | `String` | 平台订单号 |
| `data.order.parentOrderId` | `String` | 父订单号 |
| `data.order.memberId` | `Long` | 会员ID（归因后） |
| `data.order.memberNickname` | `String` | 会员昵称 |
| `data.order.itemId` | `String` | 商品ID |
| `data.order.itemTitle` | `String` | 商品标题 |
| `data.order.itemPic` | `String` | 商品主图 |
| `data.order.itemPrice` | `BigDecimal` | 商品原价 |
| `data.order.finalPrice` | `BigDecimal` | 券后价 |
| `data.order.couponAmount` | `BigDecimal` | 优惠券金额 |
| `data.order.commissionRate` | `BigDecimal` | 佣金比例（万分比） |
| `data.order.commissionAmount` | `BigDecimal` | 预估佣金金额 |
| `data.order.estimateRebate` | `BigDecimal` | 预估返利金额 |
| `data.order.realRebate` | `BigDecimal` | 实际返利金额 |
| `data.order.adzoneId` | `String` | 推广位ID |
| `data.order.externalInfo` | `String` | 外部追踪参数 |
| `data.order.specialId` | `String` | 淘宝会员运营ID |
| `data.order.relationId` | `String` | 淘宝渠道关系ID |
| `data.order.orderScene` | `Integer` | 淘宝订单场景（1-常规订单，2-渠道订单，3-会员运营订单） |
| `data.order.attributionSource` | `String` | 会员归因来源（specialId/relationId/externalId/adzone/transferRecord） |
| `data.order.orderStatus` | `String` | 订单状态 枚举 {@link CpsOrderStatusEnum} |
| `data.order.syncTime` | `LocalDateTime` | 同步时间 |
| `data.order.settleTime` | `LocalDateTime` | 结算时间 |
| `data.order.rebateTime` | `LocalDateTime` | 返利入账时间 |
| `data.order.refundTime` | `LocalDateTime` | 退款时间 |
| `data.order.confirmReceiptTime` | `LocalDateTime` | 确认收货时间 |
| `data.order.rebateFreezeStatus` | `String` | 返利冻结状态 枚举 {@link CpsFreezeStatusEnum} |
| `data.order.planUnfreezeTime` | `LocalDateTime` | 计划解冻时间 |
| `data.order.actualUnfreezeTime` | `LocalDateTime` | 实际解冻时间 |
| `data.order.platformConfirmTime` | `LocalDateTime` | 平台确认时间 |
| `data.order.retryCount` | `Integer` | 同步重试次数 |
| `data.order.lastSyncError` | `String` | 最后同步错误信息 |
| `data.order.lastSyncResult` | `String` | 最后同步结果 |
| `data.order.rawPlatformStatusSummary` | `String` | 最近一次平台原始状态摘要 |
| `data.order.statusVersion` | `Integer` | 订单状态乐观锁版本号 |
| `data.order.rebateSettleRetryCount` | `Integer` | 返利结算重试次数，用于公平调度永久待处理订单 |
| `data.order.rebateSettleNextRetryTime` | `LocalDateTime` | 下次允许尝试返利结算的时间 |
| `data.order.rebateSettleLastError` | `String` | 最近一次返利结算待处理或失败原因 |
| `data.statusEvents` | `List<CpsOrderStatusEventDO>` | 业务字段 `statusEvents` [待补充业务语义] |
| `data.statusEvents[].createTime` | `LocalDateTime` | 创建时间 |
| `data.statusEvents[].updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.statusEvents[].creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.statusEvents[].updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.statusEvents[].deleted` | `Boolean` | 是否删除 |
| `data.statusEvents[].tenantId` | `Long` | 多租户编号 |
| `data.statusEvents[].id` | `Long` | 主键编号 |
| `data.statusEvents[].orderId` | `Long` | 订单编号 |
| `data.statusEvents[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.statusEvents[].platformOrderId` | `String` | 关联对象编号 `platformOrderId` [待补充业务语义] |
| `data.statusEvents[].sourceType` | `String` | 业务字段 `sourceType` [待补充业务语义] |
| `data.statusEvents[].sourceBatchNo` | `String` | 业务字段 `sourceBatchNo` [待补充业务语义] |
| `data.statusEvents[].rawStatus` | `String` | 业务字段 `rawStatus` [待补充业务语义] |
| `data.statusEvents[].rawStatusSummary` | `String` | 业务字段 `rawStatusSummary` [待补充业务语义] |
| `data.statusEvents[].previousStatus` | `String` | 业务字段 `previousStatus` [待补充业务语义] |
| `data.statusEvents[].mappedStatus` | `String` | 业务字段 `mappedStatus` [待补充业务语义] |
| `data.statusEvents[].currentStatus` | `String` | 业务字段 `currentStatus` [待补充业务语义] |
| `data.statusEvents[].eventTime` | `LocalDateTime` | 事件发生时间（`Asia/Shanghai`，默认毫秒时间戳） |
| `data.statusEvents[].statusVersion` | `Integer` | 业务字段 `statusVersion` [待补充业务语义] |
| `data.statusEvents[].downgradeRejected` | `Boolean` | 业务字段 `downgradeRejected` [待补充业务语义] |
| `data.statusEvents[].rejectReason` | `String` | 业务字段 `rejectReason` [待补充业务语义] |
| `data.rebateRecords` | `List<CpsRebateRecordDO>` | 业务字段 `rebateRecords` [待补充业务语义] |
| `data.rebateRecords[].createTime` | `LocalDateTime` | 创建时间 |
| `data.rebateRecords[].updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.rebateRecords[].creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.rebateRecords[].updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.rebateRecords[].deleted` | `Boolean` | 是否删除 |
| `data.rebateRecords[].tenantId` | `Long` | 多租户编号 |
| `data.rebateRecords[].id` | `Long` | 主键ID |
| `data.rebateRecords[].memberId` | `Long` | 会员ID |
| `data.rebateRecords[].memberNickname` | `String` | 会员昵称，仅用于管理端展示 |
| `data.rebateRecords[].orderId` | `Long` | 订单ID |
| `data.rebateRecords[].platformCode` | `String` | 平台编码 |
| `data.rebateRecords[].platformOrderId` | `String` | 平台订单号 |
| `data.rebateRecords[].itemId` | `String` | 商品ID |
| `data.rebateRecords[].itemTitle` | `String` | 商品标题 |
| `data.rebateRecords[].orderAmount` | `BigDecimal` | 订单金额 |
| `data.rebateRecords[].commissionAmount` | `BigDecimal` | 可分配佣金 |
| `data.rebateRecords[].rebateRate` | `BigDecimal` | 返利比例 |
| `data.rebateRecords[].rebateAmount` | `BigDecimal` | 返利金额 |
| `data.rebateRecords[].rebateConfigId` | `Long` | 结算时命中的返利配置ID快照 |
| `data.rebateRecords[].memberLevelIdSnapshot` | `Long` | 结算时会员等级快照 |
| `data.rebateRecords[].rebateAmountCent` | `Long` | 结算结果整数分快照 |
| `data.rebateRecords[].idempotencyKey` | `String` | 业务幂等键 |
| `data.rebateRecords[].rebateType` | `String` | 返利类型 枚举 {@link CpsRebateTypeEnum} |
| `data.rebateRecords[].splitRole` | `String` | Refunds are event rows, not a second SELF allocation. Explicit NULL preserves the original allocation unique key while allowing multiple refund deltas. |
| `data.rebateRecords[].sourceMemberId` | `Long` | 产生订单的消费者/出单会员ID |
| `data.rebateRecords[].splitRuleId` | `Long` | 匹配的分账规则ID |
| `data.rebateRecords[].splitRuleSnapshot` | `String` | 分账规则与参数快照JSON |
| `data.rebateRecords[].rebateStatus` | `String` | 返利状态 枚举 {@link CpsRebateStatusEnum} |
| `data.rebateRecords[].precedingRebateId` | `Long` | 前序返利ID（扣回时关联） |
| `data.rebateRecords[].freezeRecordId` | `Long` | 关联的冻结记录ID |
| `data.rebateRecords[].remark` | `String` | 备注 |
| `data.freezeRecords` | `List<CpsFreezeRecordDO>` | 业务字段 `freezeRecords` [待补充业务语义] |
| `data.freezeRecords[].createTime` | `LocalDateTime` | 创建时间 |
| `data.freezeRecords[].updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.freezeRecords[].creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.freezeRecords[].updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.freezeRecords[].deleted` | `Boolean` | 是否删除 |
| `data.freezeRecords[].tenantId` | `Long` | 多租户编号 |
| `data.freezeRecords[].id` | `Long` | 主键ID |
| `data.freezeRecords[].memberId` | `Long` | 会员ID |
| `data.freezeRecords[].orderId` | `Long` | 订单ID |
| `data.freezeRecords[].platformOrderId` | `String` | 平台订单号 |
| `data.freezeRecords[].businessType` | `String` | 业务类型 |
| `data.freezeRecords[].businessId` | `String` | 业务单号 |
| `data.freezeRecords[].idempotencyKey` | `String` | 幂等键 |
| `data.freezeRecords[].freezeAmount` | `BigDecimal` | 冻结金额 |
| `data.freezeRecords[].amountCent` | `Long` | 冻结金额（分）。V2 资产操作优先读取该字段。 |
| `data.freezeRecords[].freezeConfigId` | `Long` | 冻结配置快照。 |
| `data.freezeRecords[].freezeDaysSnapshot` | `Integer` | 业务字段 `freezeDaysSnapshot` [待补充业务语义] |
| `data.freezeRecords[].eligibleTime` | `LocalDateTime` | 同时满足确认收货与平台结算后的资格时间。 |
| `data.freezeRecords[].manualUnfreezeReason` | `String` | 手工解冻审计信息。 |
| `data.freezeRecords[].manualUnfreezeOperatorId` | `String` | 关联对象编号 `manualUnfreezeOperatorId` [待补充业务语义] |
| `data.freezeRecords[].unfreezeTime` | `LocalDateTime` | 计划解冻时间 |
| `data.freezeRecords[].actualUnfreezeTime` | `LocalDateTime` | 实际解冻时间 |
| `data.freezeRecords[].status` | `String` | 状态 枚举 {@link CpsFreezeStatusEnum} |
| `data.debtRecords` | `List<CpsRebateDebtDO>` | 业务字段 `debtRecords` [待补充业务语义] |
| `data.debtRecords[].createTime` | `LocalDateTime` | 创建时间 |
| `data.debtRecords[].updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.debtRecords[].creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.debtRecords[].updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.debtRecords[].deleted` | `Boolean` | 是否删除 |
| `data.debtRecords[].tenantId` | `Long` | 多租户编号 |
| `data.debtRecords[].id` | `Long` | 主键编号 |
| `data.debtRecords[].memberId` | `Long` | 会员编号 |
| `data.debtRecords[].orderId` | `Long` | 订单编号 |
| `data.debtRecords[].platformOrderId` | `String` | 关联对象编号 `platformOrderId` [待补充业务语义] |
| `data.debtRecords[].sourceBusinessId` | `String` | 关联对象编号 `sourceBusinessId` [待补充业务语义] |
| `data.debtRecords[].idempotencyKey` | `String` | 幂等键（防重复提交） |
| `data.debtRecords[].originalDebtCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.debtRecords[].repaidDebtCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.debtRecords[].waivedDebtCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.debtRecords[].outstandingDebtCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.debtRecords[].status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.debtRecords[].lastReminderTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.debtRecords[].lastSmsTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.debtRecords[].nextReminderTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.assetLedgers` | `List<CpsRebateAssetLedgerDO>` | 业务字段 `assetLedgers` [待补充业务语义] |
| `data.assetLedgers[].createTime` | `LocalDateTime` | 创建时间 |
| `data.assetLedgers[].updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.assetLedgers[].creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.assetLedgers[].updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.assetLedgers[].deleted` | `Boolean` | 是否删除 |
| `data.assetLedgers[].tenantId` | `Long` | 多租户编号 |
| `data.assetLedgers[].id` | `Long` | 主键编号 |
| `data.assetLedgers[].memberId` | `Long` | 会员编号 |
| `data.assetLedgers[].sourceSystem` | `String` | 业务字段 `sourceSystem` [待补充业务语义] |
| `data.assetLedgers[].businessType` | `String` | 业务字段 `businessType` [待补充业务语义] |
| `data.assetLedgers[].businessId` | `String` | 关联对象编号 `businessId` [待补充业务语义] |
| `data.assetLedgers[].orderId` | `Long` | 订单编号 |
| `data.assetLedgers[].platformOrderId` | `String` | 关联对象编号 `platformOrderId` [待补充业务语义] |
| `data.assetLedgers[].idempotencyKey` | `String` | 幂等键（防重复提交） |
| `data.assetLedgers[].availableChangeCent` | `Long` | 业务字段 `availableChangeCent` [待补充业务语义] |
| `data.assetLedgers[].frozenChangeCent` | `Long` | 业务字段 `frozenChangeCent` [待补充业务语义] |
| `data.assetLedgers[].debtChangeCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.assetLedgers[].availableBeforeCent` | `Long` | 业务字段 `availableBeforeCent` [待补充业务语义] |
| `data.assetLedgers[].availableAfterCent` | `Long` | 业务字段 `availableAfterCent` [待补充业务语义] |
| `data.assetLedgers[].frozenBeforeCent` | `Long` | 业务字段 `frozenBeforeCent` [待补充业务语义] |
| `data.assetLedgers[].frozenAfterCent` | `Long` | 业务字段 `frozenAfterCent` [待补充业务语义] |
| `data.assetLedgers[].debtBeforeCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.assetLedgers[].debtAfterCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.assetLedgers[].operatorType` | `String` | 业务字段 `operatorType` [待补充业务语义] |
| `data.assetLedgers[].operatorId` | `String` | 关联对象编号 `operatorId` [待补充业务语义] |
| `data.assetLedgers[].reason` | `String` | 业务字段 `reason` [待补充业务语义] |
| `data.billDiffs` | `List<CpsPlatformBillDiffDO>` | 业务字段 `billDiffs` [待补充业务语义] |
| `data.billDiffs[].createTime` | `LocalDateTime` | 创建时间 |
| `data.billDiffs[].updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.billDiffs[].creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.billDiffs[].updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.billDiffs[].deleted` | `Boolean` | 是否删除 |
| `data.billDiffs[].tenantId` | `Long` | 多租户编号 |
| `data.billDiffs[].id` | `Long` | 主键编号 |
| `data.billDiffs[].billRowId` | `Long` | 关联对象编号 `billRowId` [待补充业务语义] |
| `data.billDiffs[].orderId` | `Long` | 订单编号 |
| `data.billDiffs[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.billDiffs[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.billDiffs[].billBatchNo` | `String` | 业务字段 `billBatchNo` [待补充业务语义] |
| `data.billDiffs[].platformOrderId` | `String` | 关联对象编号 `platformOrderId` [待补充业务语义] |
| `data.billDiffs[].diffType` | `String` | 业务字段 `diffType` [待补充业务语义] |
| `data.billDiffs[].diffStatus` | `String` | 业务字段 `diffStatus` [待补充业务语义] |
| `data.billDiffs[].diffSummary` | `String` | 业务字段 `diffSummary` [待补充业务语义] |
| `data.billDiffs[].orderCommissionAmount` | `BigDecimal` | 业务字段 `orderCommissionAmount` [待补充业务语义] |
| `data.billDiffs[].billCommissionAmount` | `BigDecimal` | 业务字段 `billCommissionAmount` [待补充业务语义] |
| `data.billDiffs[].billRefundAmount` | `BigDecimal` | 业务字段 `billRefundAmount` [待补充业务语义] |
| `data.billDiffs[].orderStatus` | `String` | 业务字段 `orderStatus` [待补充业务语义] |
| `data.billDiffs[].billStatus` | `String` | 业务字段 `billStatus` [待补充业务语义] |
| `data.billDiffs[].orderSettleTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.billDiffs[].billSettleTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.billDiffs[].handleConclusion` | `String` | 业务字段 `handleConclusion` [待补充业务语义] |
| `data.billDiffs[].handleAuditNote` | `String` | 业务字段 `handleAuditNote` [待补充业务语义] |
| `data.billDiffs[].handleOperatorId` | `Long` | 关联对象编号 `handleOperatorId` [待补充业务语义] |
| `data.billDiffs[].handleTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.billDiffs[].idempotencyKey` | `String` | 幂等键（防重复提交） |
| `data.billDiffs[].version` | `Integer` | 业务字段 `version` [待补充业务语义] |
| `data.traceWarnings` | `List<String>` | 业务字段 `traceWarnings` [待补充业务语义] |
| `data.traceComplete` | `boolean` | 业务字段 `traceComplete` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/order/funds-trace?orderId=10001&platformCode=taobao&platformOrderId=TB_20260714001&businessId=biz-10001&idempotencyKey=idem-10001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "order": {
      "createTime": 1764576000000,
      "updateTime": 1764576000000,
      "creator": "example",
      "updater": "example",
      "deleted": false,
      "tenantId": 1001,
      "id": 1001,
      "platformCode": "taobao",
      "vendorCode": "dataoke",
      "platformUpdateTime": 1764576000000,
      "platformOrderTime": 1764576000000,
      "syncReviewReason": "example",
      "attributionStatus": "SUCCESS",
      "attributionFailureReason": "example",
      "attributionNextRetryTime": 1764576000000,
      "attributionRetryCount": 1,
      "refundAmountCent": 19900,
      "refundCommissionCent": 19900
    },
    "statusEvents": [
      {
        "createTime": 1764576000000,
        "updateTime": 1764576000000,
        "creator": "example",
        "updater": "example",
        "deleted": false,
        "tenantId": 1001,
        "id": 1001,
        "orderId": 1001,
        "platformCode": "taobao",
        "platformOrderId": "taobao",
        "sourceType": "example",
        "sourceBatchNo": "example",
        "rawStatus": "SUCCESS",
        "rawStatusSummary": "SUCCESS",
        "previousStatus": "SUCCESS",
        "mappedStatus": "SUCCESS",
        "currentStatus": "SUCCESS",
        "eventTime": 1764576000000
      }
    ],
    "rebateRecords": [
      {
        "createTime": 1764576000000,
        "updateTime": 1764576000000,
        "creator": "example",
        "updater": "example",
        "deleted": false,
        "tenantId": 1001,
        "id": 1001,
        "memberId": 1001,
        "memberNickname": "示例名称",
        "orderId": 1001,
        "platformCode": "taobao",
        "platformOrderId": "taobao",
        "itemId": "example",
        "itemTitle": "示例名称",
        "orderAmount": 19.9,
        "commissionAmount": 19.9,
        "rebateRate": 0.15,
        "rebateAmount": 19.9
      }
    ],
    "freezeRecords": [
      {
        "createTime": 1764576000000,
        "updateTime": 1764576000000,
        "creator": "example",
        "updater": "example",
        "deleted": false,
        "tenantId": 1001,
        "id": 1001,
        "memberId": 1001,
        "orderId": 1001,
        "platformOrderId": "taobao",
        "businessType": "example",
        "businessId": "example",
        "idempotencyKey": "idem-20261201-0001",
        "freezeAmount": 19.9,
        "amountCent": 19900,
        "freezeConfigId": 1001,
        "freezeDaysSnapshot": 1,
        "eligibleTime": 1764576000000
      }
    ],
    "debtRecords": [
      {
        "createTime": 1764576000000,
        "updateTime": 1764576000000,
        "creator": "example",
        "updater": "example",
        "deleted": false,
        "tenantId": 1001,
        "id": 1001,
        "memberId": 1001,
        "orderId": 1001,
        "platformOrderId": "taobao",
        "sourceBusinessId": "example",
        "idempotencyKey": "idem-20261201-0001",
        "originalDebtCent": 19900,
        "repaidDebtCent": 19900,
        "waivedDebtCent": 19900,
        "outstandingDebtCent": 19900,
        "status": "SUCCESS",
        "lastReminderTime": 1764576000000
      }
    ],
    "assetLedgers": [
      {
        "createTime": 1764576000000,
        "updateTime": 1764576000000,
        "creator": "example",
        "updater": "example",
        "deleted": false,
        "tenantId": 1001,
        "id": 1001,
        "memberId": 1001,
        "sourceSystem": "example",
        "businessType": "example",
        "businessId": "example",
        "orderId": 1001,
        "platformOrderId": "taobao",
        "idempotencyKey": "idem-20261201-0001",
        "availableChangeCent": 100,
        "frozenChangeCent": 100,
        "debtChangeCent": 19900,
        "availableBeforeCent": 100
      }
    ],
    "billDiffs": [
      {
        "createTime": 1764576000000,
        "updateTime": 1764576000000,
        "creator": "example",
        "updater": "example",
        "deleted": false,
        "tenantId": 1001,
        "id": 1001,
        "billRowId": 1001,
        "orderId": 1001,
        "platformCode": "taobao",
        "vendorCode": "dataoke",
        "billBatchNo": "example",
        "platformOrderId": "taobao",
        "diffType": "example",
        "diffStatus": "SUCCESS",
        "diffSummary": "example",
        "orderCommissionAmount": 19.9,
        "billCommissionAmount": 19.9
      }
    ],
    "traceWarnings": [
      "example"
    ],
    "traceComplete": true
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：订单状态机流转：`created(已下单)` -> `paid(已付款)` -> `received(已收货)` -> `settled(已结算)` -> `rebate_received(已到账)`，收货后可分支进入 `refunded(已退款)`。缺少 `specialId`/`relationId` 或已验证外部映射的订单仅可入库对账，严禁自动变更会员返利资产。

### 1.4.2 CpsRebateAssetController（管理后台 - CPS 返利资产）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateAssetController.java` ｜ 接口数：**13**

#### 1.4.2.1 获取当前租户资产策略

- **接口名称与用途**：获取当前租户资产策略
- **HTTP 方法与完整路径**：`GET /admin-api/cps/rebate-asset/policy`
- **源码定位**：`CpsRebateAssetController#getPolicy`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateAssetController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-asset-policy:query')")`
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<CpsRebateAssetPolicyDO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsRebateAssetPolicyDO` | 返回对象 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.deleted` | `Boolean` | 是否删除 |
| `data.tenantId` | `Long` | 多租户编号 |
| `data.id` | `Long` | 主键编号 |
| `data.v2Enabled` | `Boolean` | 业务字段 `v2Enabled` [待补充业务语义] |
| `data.migrationReady` | `Boolean` | 仅由发布B变更单在唯一键、期初流水和冻结对账全部完成后置为 true。 |
| `data.latestReadyCheckBatchNo` | `String` | 发布B审批所绑定的最新 ready 预检批次。 |
| `data.readyCheckTime` | `LocalDateTime` | 上述预检批次的执行时间。 |
| `data.migrationApprovalRef` | `String` | 发布 B 变更单/审批单号，用于审计核验凭证。 |
| `data.readOnly` | `Boolean` | 业务字段 `readOnly` [待补充业务语义] |
| `data.largeDebtThresholdCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.reminderIntervalDays` | `Integer` | 业务字段 `reminderIntervalDays` [待补充业务语义] |
| `data.normalReminderDays` | `Integer` | 业务字段 `normalReminderDays` [待补充业务语义] |
| `data.largeReminderDays` | `Integer` | 业务字段 `largeReminderDays` [待补充业务语义] |
| `data.smsIntervalDays` | `Integer` | 业务字段 `smsIntervalDays` [待补充业务语义] |
| `data.defaultAttributionMemberId` | `Long` | 管理端默认归因会员ID（仅管理端转链使用；会员端始终使用登录会员上下文）。 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/rebate-asset/policy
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
    "v2Enabled": true,
    "migrationReady": true,
    "latestReadyCheckBatchNo": "example",
    "readyCheckTime": 1764576000000,
    "migrationApprovalRef": "example",
    "readOnly": true,
    "largeDebtThresholdCent": 19900,
    "reminderIntervalDays": 1,
    "normalReminderDays": 1,
    "largeReminderDays": 1,
    "smsIntervalDays": 1
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：资金敏感接口：所有金额字段单位为**分（Integer/Long）**；Token 兑换遵循本地建单 -> 冻结 `AVAILABLE` 余额 -> 调用 AgenticTokenHub -> 成功确认扣减 / 失败解冻 / 超时保持 `PROCESSING` 补偿的 Saga 流程；变更操作必须幂等并留存完整审计账本。

#### 1.4.2.2 初始化当前租户资产默认策略

- **接口名称与用途**：初始化当前租户资产默认策略
- **HTTP 方法与完整路径**：`POST /admin-api/cps/rebate-asset/policy/initialize`
- **源码定位**：`CpsRebateAssetController#initializePolicy`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateAssetController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-asset-policy:update')")`
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<CpsRebateAssetPolicyDO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsRebateAssetPolicyDO` | 返回对象 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.deleted` | `Boolean` | 是否删除 |
| `data.tenantId` | `Long` | 多租户编号 |
| `data.id` | `Long` | 主键编号 |
| `data.v2Enabled` | `Boolean` | 业务字段 `v2Enabled` [待补充业务语义] |
| `data.migrationReady` | `Boolean` | 仅由发布B变更单在唯一键、期初流水和冻结对账全部完成后置为 true。 |
| `data.latestReadyCheckBatchNo` | `String` | 发布B审批所绑定的最新 ready 预检批次。 |
| `data.readyCheckTime` | `LocalDateTime` | 上述预检批次的执行时间。 |
| `data.migrationApprovalRef` | `String` | 发布 B 变更单/审批单号，用于审计核验凭证。 |
| `data.readOnly` | `Boolean` | 业务字段 `readOnly` [待补充业务语义] |
| `data.largeDebtThresholdCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.reminderIntervalDays` | `Integer` | 业务字段 `reminderIntervalDays` [待补充业务语义] |
| `data.normalReminderDays` | `Integer` | 业务字段 `normalReminderDays` [待补充业务语义] |
| `data.largeReminderDays` | `Integer` | 业务字段 `largeReminderDays` [待补充业务语义] |
| `data.smsIntervalDays` | `Integer` | 业务字段 `smsIntervalDays` [待补充业务语义] |
| `data.defaultAttributionMemberId` | `Long` | 管理端默认归因会员ID（仅管理端转链使用；会员端始终使用登录会员上下文）。 |
- **请求 / 响应 JSON 示例**：

```http
POST /admin-api/cps/rebate-asset/policy/initialize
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
    "v2Enabled": true,
    "migrationReady": true,
    "latestReadyCheckBatchNo": "example",
    "readyCheckTime": 1764576000000,
    "migrationApprovalRef": "example",
    "readOnly": true,
    "largeDebtThresholdCent": 19900,
    "reminderIntervalDays": 1,
    "normalReminderDays": 1,
    "largeReminderDays": 1,
    "smsIntervalDays": 1
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：资金敏感接口：所有金额字段单位为**分（Integer/Long）**；Token 兑换遵循本地建单 -> 冻结 `AVAILABLE` 余额 -> 调用 AgenticTokenHub -> 成功确认扣减 / 失败解冻 / 超时保持 `PROCESSING` 补偿的 Saga 流程；变更操作必须幂等并留存完整审计账本。

#### 1.4.2.3 一键准备返利资产迁移数据并执行预检

- **接口名称与用途**：一键准备返利资产迁移数据并执行预检
- **HTTP 方法与完整路径**：`POST /admin-api/cps/rebate-asset/policy/bootstrap`
- **源码定位**：`CpsRebateAssetController#bootstrapPolicy`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateAssetController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-asset-policy:update')")`
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<CpsRebateAssetBootstrapRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsRebateAssetBootstrapRespVO` | 返回对象 |
| `data.policy` | `CpsRebateAssetPolicyDO` | 业务字段 `policy` [待补充业务语义] |
| `data.policy.createTime` | `LocalDateTime` | 创建时间 |
| `data.policy.updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.policy.creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.policy.updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.policy.deleted` | `Boolean` | 是否删除 |
| `data.policy.tenantId` | `Long` | 多租户编号 |
| `data.policy.id` | `Long` | 主键编号 |
| `data.policy.v2Enabled` | `Boolean` | 业务字段 `v2Enabled` [待补充业务语义] |
| `data.policy.migrationReady` | `Boolean` | 仅由发布B变更单在唯一键、期初流水和冻结对账全部完成后置为 true。 |
| `data.policy.latestReadyCheckBatchNo` | `String` | 发布B审批所绑定的最新 ready 预检批次。 |
| `data.policy.readyCheckTime` | `LocalDateTime` | 上述预检批次的执行时间。 |
| `data.policy.migrationApprovalRef` | `String` | 发布 B 变更单/审批单号，用于审计核验凭证。 |
| `data.policy.readOnly` | `Boolean` | 业务字段 `readOnly` [待补充业务语义] |
| `data.policy.largeDebtThresholdCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.policy.reminderIntervalDays` | `Integer` | 业务字段 `reminderIntervalDays` [待补充业务语义] |
| `data.policy.normalReminderDays` | `Integer` | 业务字段 `normalReminderDays` [待补充业务语义] |
| `data.policy.largeReminderDays` | `Integer` | 业务字段 `largeReminderDays` [待补充业务语义] |
| `data.policy.smsIntervalDays` | `Integer` | 业务字段 `smsIntervalDays` [待补充业务语义] |
| `data.policy.defaultAttributionMemberId` | `Long` | 管理端默认归因会员ID（仅管理端转链使用；会员端始终使用登录会员上下文）。 |
| `data.openingBalanceCount` | `int` | 金额字段（单位：分）[待补充业务语义] |
| `data.migrationReport` | `CpsRebateAssetMigrationCheckReport` | 业务字段 `migrationReport` [待补充业务语义] |
| `data.migrationReport.batchNo` | `String` | 业务字段 `batchNo` [待补充业务语义] |
| `data.migrationReport.tenantId` | `Long` | 租户编号 |
| `data.migrationReport.duplicateAccountCount` | `long` | 数量统计字段 [待补充业务语义] |
| `data.migrationReport.duplicateOrderCount` | `long` | 数量统计字段 [待补充业务语义] |
| `data.migrationReport.duplicateRebateRecordCount` | `long` | 金额字段（单位：分）[待补充业务语义] |
| `data.migrationReport.duplicateLedgerIdempotencyCount` | `long` | 数量统计字段 [待补充业务语义] |
| `data.migrationReport.duplicateFreezeIdempotencyCount` | `long` | 数量统计字段 [待补充业务语义] |
| `data.migrationReport.accountLedgerMismatchCount` | `long` | 数量统计字段 [待补充业务语义] |
| `data.migrationReport.freezeAccountMismatchCount` | `long` | 数量统计字段 [待补充业务语义] |
| `data.migrationReport.missingOpeningBalanceCount` | `long` | 金额字段（单位：分）[待补充业务语义] |
| `data.migrationReport.orphanLedgerCount` | `long` | 数量统计字段 [待补充业务语义] |
| `data.migrationReport.orphanActiveFreezeCount` | `long` | 数量统计字段 [待补充业务语义] |
| `data.migrationReport.ready` | `boolean` | 业务字段 `ready` [待补充业务语义] |
| `data.migrationReport.operatorId` | `String` | 关联对象编号 `operatorId` [待补充业务语义] |
| `data.migrationReport.executedAt` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.migrationReport.summary` | `String` | 业务字段 `summary` [待补充业务语义] |
| `data.enabled` | `boolean` | 业务字段 `enabled` [待补充业务语义] |
| `data.nextStep` | `String` | 业务字段 `nextStep` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
POST /admin-api/cps/rebate-asset/policy/bootstrap
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "policy": {
      "createTime": 1764576000000,
      "updateTime": 1764576000000,
      "creator": "example",
      "updater": "example",
      "deleted": false,
      "tenantId": 1001,
      "id": 1001,
      "v2Enabled": true,
      "migrationReady": true,
      "latestReadyCheckBatchNo": "example",
      "readyCheckTime": 1764576000000,
      "migrationApprovalRef": "example",
      "readOnly": true,
      "largeDebtThresholdCent": 19900,
      "reminderIntervalDays": 1,
      "normalReminderDays": 1,
      "largeReminderDays": 1,
      "smsIntervalDays": 1
    },
    "openingBalanceCount": 19900,
    "migrationReport": {
      "batchNo": "example",
      "tenantId": 1001,
      "duplicateAccountCount": 100,
      "duplicateOrderCount": 100,
      "duplicateRebateRecordCount": 19900,
      "duplicateLedgerIdempotencyCount": 1001,
      "duplicateFreezeIdempotencyCount": 1001,
      "accountLedgerMismatchCount": 100,
      "freezeAccountMismatchCount": 100,
      "missingOpeningBalanceCount": 19900,
      "orphanLedgerCount": 100,
      "orphanActiveFreezeCount": 100,
      "ready": true,
      "operatorId": "example",
      "executedAt": 1764576000000,
      "summary": "example"
    },
    "enabled": true,
    "nextStep": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：资金敏感接口：所有金额字段单位为**分（Integer/Long）**；Token 兑换遵循本地建单 -> 冻结 `AVAILABLE` 余额 -> 调用 AgenticTokenHub -> 成功确认扣减 / 失败解冻 / 超时保持 `PROCESSING` 补偿的 Saga 流程；变更操作必须幂等并留存完整审计账本。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 1.4.2.4 确认发布B迁移核验

- **接口名称与用途**：确认发布B迁移核验
- **HTTP 方法与完整路径**：`POST /admin-api/cps/rebate-asset/policy/confirm-migration`
- **源码定位**：`CpsRebateAssetController#confirmMigration`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateAssetController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-asset-policy:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `approvalRef` | Body | `String` | 是 | @NotBlank, @Size(max = 128) | 业务字段 `approvalRef` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<CpsRebateAssetPolicyDO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsRebateAssetPolicyDO` | 返回对象 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.deleted` | `Boolean` | 是否删除 |
| `data.tenantId` | `Long` | 多租户编号 |
| `data.id` | `Long` | 主键编号 |
| `data.v2Enabled` | `Boolean` | 业务字段 `v2Enabled` [待补充业务语义] |
| `data.migrationReady` | `Boolean` | 仅由发布B变更单在唯一键、期初流水和冻结对账全部完成后置为 true。 |
| `data.latestReadyCheckBatchNo` | `String` | 发布B审批所绑定的最新 ready 预检批次。 |
| `data.readyCheckTime` | `LocalDateTime` | 上述预检批次的执行时间。 |
| `data.migrationApprovalRef` | `String` | 发布 B 变更单/审批单号，用于审计核验凭证。 |
| `data.readOnly` | `Boolean` | 业务字段 `readOnly` [待补充业务语义] |
| `data.largeDebtThresholdCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.reminderIntervalDays` | `Integer` | 业务字段 `reminderIntervalDays` [待补充业务语义] |
| `data.normalReminderDays` | `Integer` | 业务字段 `normalReminderDays` [待补充业务语义] |
| `data.largeReminderDays` | `Integer` | 业务字段 `largeReminderDays` [待补充业务语义] |
| `data.smsIntervalDays` | `Integer` | 业务字段 `smsIntervalDays` [待补充业务语义] |
| `data.defaultAttributionMemberId` | `Long` | 管理端默认归因会员ID（仅管理端转链使用；会员端始终使用登录会员上下文）。 |
- **请求 / 响应 JSON 示例**：

```json
{
  "approvalRef": "example"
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
    "v2Enabled": true,
    "migrationReady": true,
    "latestReadyCheckBatchNo": "example",
    "readyCheckTime": 1764576000000,
    "migrationApprovalRef": "example",
    "readOnly": true,
    "largeDebtThresholdCent": 19900,
    "reminderIntervalDays": 1,
    "normalReminderDays": 1,
    "largeReminderDays": 1,
    "smsIntervalDays": 1
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：资金敏感接口：所有金额字段单位为**分（Integer/Long）**；Token 兑换遵循本地建单 -> 冻结 `AVAILABLE` 余额 -> 调用 AgenticTokenHub -> 成功确认扣减 / 失败解冻 / 超时保持 `PROCESSING` 补偿的 Saga 流程；变更操作必须幂等并留存完整审计账本。

#### 1.4.2.5 保存当前租户资产策略

- **接口名称与用途**：保存当前租户资产策略
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/rebate-asset/policy`
- **源码定位**：`CpsRebateAssetController#savePolicy`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateAssetController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-asset-policy:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `v2Enabled` | Body | `Boolean` | 否 | 无 | 业务字段 `v2Enabled` [待补充业务语义] |
| `readOnly` | Body | `Boolean` | 否 | 无 | 业务字段 `readOnly` [待补充业务语义] |
| `largeDebtThresholdCent` | Body | `Long` | 否 | @Min(1) | 金额字段（单位：分）[待补充业务语义] |
| `reminderIntervalDays` | Body | `Integer` | 否 | @Min(1) | 业务字段 `reminderIntervalDays` [待补充业务语义] |
| `normalReminderDays` | Body | `Integer` | 否 | @Min(1) | 业务字段 `normalReminderDays` [待补充业务语义] |
| `largeReminderDays` | Body | `Integer` | 否 | @Min(1) | 业务字段 `largeReminderDays` [待补充业务语义] |
| `smsIntervalDays` | Body | `Integer` | 否 | @Min(1) | 业务字段 `smsIntervalDays` [待补充业务语义] |
| `defaultAttributionMemberId` | Body | `Long` | 否 | 无 | 关联对象编号 `defaultAttributionMemberId` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "v2Enabled": true,
  "readOnly": true,
  "largeDebtThresholdCent": 19900,
  "reminderIntervalDays": 1,
  "normalReminderDays": 1,
  "largeReminderDays": 1,
  "smsIntervalDays": 1,
  "defaultAttributionMemberId": 1001
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：资金敏感接口：所有金额字段单位为**分（Integer/Long）**；Token 兑换遵循本地建单 -> 冻结 `AVAILABLE` 余额 -> 调用 AgenticTokenHub -> 成功确认扣减 / 失败解冻 / 超时保持 `PROCESSING` 补偿的 Saga 流程；变更操作必须幂等并留存完整审计账本。

#### 1.4.2.6 为当前租户历史账户追加期初资产流水

- **接口名称与用途**：为当前租户历史账户追加期初资产流水
- **HTTP 方法与完整路径**：`POST /admin-api/cps/rebate-asset/migration/opening-balances`
- **源码定位**：`CpsRebateAssetController#backfillOpeningBalances`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateAssetController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-asset-policy:update')")`
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<Integer>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Integer` | 返回的计数值/状态码 |
- **请求 / 响应 JSON 示例**：

```http
POST /admin-api/cps/rebate-asset/migration/opening-balances
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1
}
```
- **关键业务规则 / 幂等 / 安全备注**：资金敏感接口：所有金额字段单位为**分（Integer/Long）**；Token 兑换遵循本地建单 -> 冻结 `AVAILABLE` 余额 -> 调用 AgenticTokenHub -> 成功确认扣减 / 失败解冻 / 超时保持 `PROCESSING` 补偿的 Saga 流程；变更操作必须幂等并留存完整审计账本。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 1.4.2.7 执行当前租户返利资产迁移只读预检并归档

- **接口名称与用途**：执行当前租户返利资产迁移只读预检并归档
- **HTTP 方法与完整路径**：`POST /admin-api/cps/rebate-asset/migration/check`
- **源码定位**：`CpsRebateAssetController#runMigrationCheck`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateAssetController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-asset-policy:update')")`
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<CpsRebateAssetMigrationCheckReport>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsRebateAssetMigrationCheckReport` | 返回对象 |
| `data.batchNo` | `String` | 业务字段 `batchNo` [待补充业务语义] |
| `data.tenantId` | `Long` | 租户编号 |
| `data.duplicateAccountCount` | `long` | 数量统计字段 [待补充业务语义] |
| `data.duplicateOrderCount` | `long` | 数量统计字段 [待补充业务语义] |
| `data.duplicateRebateRecordCount` | `long` | 金额字段（单位：分）[待补充业务语义] |
| `data.duplicateLedgerIdempotencyCount` | `long` | 数量统计字段 [待补充业务语义] |
| `data.duplicateFreezeIdempotencyCount` | `long` | 数量统计字段 [待补充业务语义] |
| `data.accountLedgerMismatchCount` | `long` | 数量统计字段 [待补充业务语义] |
| `data.freezeAccountMismatchCount` | `long` | 数量统计字段 [待补充业务语义] |
| `data.missingOpeningBalanceCount` | `long` | 金额字段（单位：分）[待补充业务语义] |
| `data.orphanLedgerCount` | `long` | 数量统计字段 [待补充业务语义] |
| `data.orphanActiveFreezeCount` | `long` | 数量统计字段 [待补充业务语义] |
| `data.ready` | `boolean` | 业务字段 `ready` [待补充业务语义] |
| `data.operatorId` | `String` | 关联对象编号 `operatorId` [待补充业务语义] |
| `data.executedAt` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.summary` | `String` | 业务字段 `summary` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
POST /admin-api/cps/rebate-asset/migration/check
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "batchNo": "example",
    "tenantId": 1001,
    "duplicateAccountCount": 100,
    "duplicateOrderCount": 100,
    "duplicateRebateRecordCount": 19900,
    "duplicateLedgerIdempotencyCount": 1001,
    "duplicateFreezeIdempotencyCount": 1001,
    "accountLedgerMismatchCount": 100,
    "freezeAccountMismatchCount": 100,
    "missingOpeningBalanceCount": 19900,
    "orphanLedgerCount": 100,
    "orphanActiveFreezeCount": 100,
    "ready": true,
    "operatorId": "example",
    "executedAt": 1764576000000,
    "summary": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：资金敏感接口：所有金额字段单位为**分（Integer/Long）**；Token 兑换遵循本地建单 -> 冻结 `AVAILABLE` 余额 -> 调用 AgenticTokenHub -> 成功确认扣减 / 失败解冻 / 超时保持 `PROCESSING` 补偿的 Saga 流程；变更操作必须幂等并留存完整审计账本。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 1.4.2.8 查询当前租户返利资产迁移预检归档

- **接口名称与用途**：查询当前租户返利资产迁移预检归档
- **HTTP 方法与完整路径**：`GET /admin-api/cps/rebate-asset/migration/check-archives`
- **源码定位**：`CpsRebateAssetController#getMigrationCheckArchives`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateAssetController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-asset-policy:query')")`
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<CpsRebateAssetMigrationCheckArchiveDO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpsRebateAssetMigrationCheckArchiveDO>` | 返回列表 |
| `data[].id` | `Long` | 主键编号 |
| `data[].batchNo` | `String` | 业务字段 `batchNo` [待补充业务语义] |
| `data[].tenantId` | `Long` | 租户编号 |
| `data[].duplicateAccountCount` | `Long` | 数量统计字段 [待补充业务语义] |
| `data[].duplicateOrderCount` | `Long` | 数量统计字段 [待补充业务语义] |
| `data[].duplicateRebateRecordCount` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data[].duplicateLedgerIdempotencyCount` | `Long` | 数量统计字段 [待补充业务语义] |
| `data[].duplicateFreezeIdempotencyCount` | `Long` | 数量统计字段 [待补充业务语义] |
| `data[].accountLedgerMismatchCount` | `Long` | 数量统计字段 [待补充业务语义] |
| `data[].freezeAccountMismatchCount` | `Long` | 数量统计字段 [待补充业务语义] |
| `data[].missingOpeningBalanceCount` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data[].orphanLedgerCount` | `Long` | 数量统计字段 [待补充业务语义] |
| `data[].orphanActiveFreezeCount` | `Long` | 数量统计字段 [待补充业务语义] |
| `data[].ready` | `boolean` | 业务字段 `ready` [待补充业务语义] |
| `data[].operatorId` | `String` | 关联对象编号 `operatorId` [待补充业务语义] |
| `data[].executedAt` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data[].summary` | `String` | 业务字段 `summary` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/rebate-asset/migration/check-archives
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1001,
      "batchNo": "example",
      "tenantId": 1001,
      "duplicateAccountCount": 100,
      "duplicateOrderCount": 100,
      "duplicateRebateRecordCount": 19900,
      "duplicateLedgerIdempotencyCount": 1001,
      "duplicateFreezeIdempotencyCount": 1001,
      "accountLedgerMismatchCount": 100,
      "freezeAccountMismatchCount": 100,
      "missingOpeningBalanceCount": 19900,
      "orphanLedgerCount": 100,
      "orphanActiveFreezeCount": 100,
      "ready": true,
      "operatorId": "example",
      "executedAt": 1764576000000,
      "summary": "example"
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：资金敏感接口：所有金额字段单位为**分（Integer/Long）**；Token 兑换遵循本地建单 -> 冻结 `AVAILABLE` 余额 -> 调用 AgenticTokenHub -> 成功确认扣减 / 失败解冻 / 超时保持 `PROCESSING` 补偿的 Saga 流程；变更操作必须幂等并留存完整审计账本。

#### 1.4.2.9 获取欠款分页

- **接口名称与用途**：获取欠款分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/rebate-asset/debt/page`
- **源码定位**：`CpsRebateAssetController#getDebtPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateAssetController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-debt:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `memberId` | Query | `Long` | 否 | 无 | 会员编号 |
| `orderId` | Query | `Long` | 否 | 无 | 订单编号 |
| `status` | Query | `String` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `createTime` | Query | `LocalDateTime[]` | 否 | 无 | 创建时间（毫秒时间戳）；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsRebateDebtDO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsRebateDebtDO>` | 当前页数据列表 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
| `data.list[].updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.list[].creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.list[].updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.list[].deleted` | `Boolean` | 是否删除 |
| `data.list[].tenantId` | `Long` | 多租户编号 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].memberId` | `Long` | 会员编号 |
| `data.list[].orderId` | `Long` | 订单编号 |
| `data.list[].platformOrderId` | `String` | 关联对象编号 `platformOrderId` [待补充业务语义] |
| `data.list[].sourceBusinessId` | `String` | 关联对象编号 `sourceBusinessId` [待补充业务语义] |
| `data.list[].idempotencyKey` | `String` | 幂等键（防重复提交） |
| `data.list[].originalDebtCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.list[].repaidDebtCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.list[].waivedDebtCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.list[].outstandingDebtCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.list[].status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.list[].lastReminderTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].lastSmsTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].nextReminderTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/rebate-asset/debt/page?pageNo=1&pageSize=10&memberId=1001&orderId=1001&status=SUCCESS&createTime=None
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "createTime": 1764576000000,
        "updateTime": 1764576000000,
        "creator": "example",
        "updater": "example",
        "deleted": false,
        "tenantId": 1001,
        "id": 1001,
        "memberId": 1001,
        "orderId": 1001,
        "platformOrderId": "taobao",
        "sourceBusinessId": "example",
        "idempotencyKey": "idem-20261201-0001",
        "originalDebtCent": 19900,
        "repaidDebtCent": 19900,
        "waivedDebtCent": 19900,
        "outstandingDebtCent": 19900,
        "status": "SUCCESS",
        "lastReminderTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：资金敏感接口：所有金额字段单位为**分（Integer/Long）**；Token 兑换遵循本地建单 -> 冻结 `AVAILABLE` 余额 -> 调用 AgenticTokenHub -> 成功确认扣减 / 失败解冻 / 超时保持 `PROCESSING` 补偿的 Saga 流程；变更操作必须幂等并留存完整审计账本。

#### 1.4.2.10 获取欠款详情

- **接口名称与用途**：获取欠款详情
- **HTTP 方法与完整路径**：`GET /admin-api/cps/rebate-asset/debt/get`
- **源码定位**：`CpsRebateAssetController#getDebt`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateAssetController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-debt:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsRebateDebtDO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsRebateDebtDO` | 返回对象 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.deleted` | `Boolean` | 是否删除 |
| `data.tenantId` | `Long` | 多租户编号 |
| `data.id` | `Long` | 主键编号 |
| `data.memberId` | `Long` | 会员编号 |
| `data.orderId` | `Long` | 订单编号 |
| `data.platformOrderId` | `String` | 关联对象编号 `platformOrderId` [待补充业务语义] |
| `data.sourceBusinessId` | `String` | 关联对象编号 `sourceBusinessId` [待补充业务语义] |
| `data.idempotencyKey` | `String` | 幂等键（防重复提交） |
| `data.originalDebtCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.repaidDebtCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.waivedDebtCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.outstandingDebtCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.lastReminderTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.lastSmsTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.nextReminderTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/rebate-asset/debt/get?id=1001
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
    "memberId": 1001,
    "orderId": 1001,
    "platformOrderId": "taobao",
    "sourceBusinessId": "example",
    "idempotencyKey": "idem-20261201-0001",
    "originalDebtCent": 19900,
    "repaidDebtCent": 19900,
    "waivedDebtCent": 19900,
    "outstandingDebtCent": 19900,
    "status": "SUCCESS",
    "lastReminderTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：资金敏感接口：所有金额字段单位为**分（Integer/Long）**；Token 兑换遵循本地建单 -> 冻结 `AVAILABLE` 余额 -> 调用 AgenticTokenHub -> 成功确认扣减 / 失败解冻 / 超时保持 `PROCESSING` 补偿的 Saga 流程；变更操作必须幂等并留存完整审计账本。

#### 1.4.2.11 获取会员欠款汇总

- **接口名称与用途**：获取会员欠款汇总
- **HTTP 方法与完整路径**：`GET /admin-api/cps/rebate-asset/debt/member-summary`
- **源码定位**：`CpsRebateAssetController#getMemberDebtSummary`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateAssetController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-debt:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `memberId` | Query | `Long` | 是 | 无 | 会员编号 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsRebateDebtSummaryRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsRebateDebtSummaryRespVO` | 返回对象 |
| `data.memberId` | `Long` | 会员编号 |
| `data.debtCount` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.originalDebtCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.repaidDebtCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.waivedDebtCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.outstandingDebtCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/rebate-asset/debt/member-summary?memberId=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "memberId": 1001,
    "debtCount": 19900,
    "originalDebtCent": 19900,
    "repaidDebtCent": 19900,
    "waivedDebtCent": 19900,
    "outstandingDebtCent": 19900
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：资金敏感接口：所有金额字段单位为**分（Integer/Long）**；Token 兑换遵循本地建单 -> 冻结 `AVAILABLE` 余额 -> 调用 AgenticTokenHub -> 成功确认扣减 / 失败解冻 / 超时保持 `PROCESSING` 补偿的 Saga 流程；变更操作必须幂等并留存完整审计账本。

#### 1.4.2.12 人工调整欠款

- **接口名称与用途**：人工调整欠款
- **HTTP 方法与完整路径**：`POST /admin-api/cps/rebate-asset/debt/adjust`
- **源码定位**：`CpsRebateAssetController#adjustDebt`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateAssetController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-debt:adjust')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `memberId` | Body | `Long` | 是 | @NotNull | 会员编号 |
| `action` | Body | `String` | 是 | @NotBlank, @Pattern(regexp = "WAIVE\|INCREASE") | 业务字段 `action` [待补充业务语义] |
| `amountCent` | Body | `Long` | 是 | @NotNull, @Min(1) | 金额字段（单位：分）[待补充业务语义] |
| `reason` | Body | `String` | 是 | @NotBlank | 业务字段 `reason` [待补充业务语义] |
| `idempotencyKey` | Body | `String` | 是 | @NotBlank | 幂等键（防重复提交） |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "memberId": 1001,
  "action": "example",
  "amountCent": 19900,
  "reason": "example",
  "idempotencyKey": "idem-20261201-0001"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：资金敏感接口：所有金额字段单位为**分（Integer/Long）**；Token 兑换遵循本地建单 -> 冻结 `AVAILABLE` 余额 -> 调用 AgenticTokenHub -> 成功确认扣减 / 失败解冻 / 超时保持 `PROCESSING` 补偿的 Saga 流程；变更操作必须幂等并留存完整审计账本。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 1.4.2.13 获取不可变资产流水分页

- **接口名称与用途**：获取不可变资产流水分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/rebate-asset/ledger/page`
- **源码定位**：`CpsRebateAssetController#getLedgerPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateAssetController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-asset-ledger:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `memberId` | Query | `Long` | 否 | 无 | 会员编号 |
| `businessType` | Query | `String` | 否 | 无 | 业务字段 `businessType` [待补充业务语义] |
| `businessId` | Query | `String` | 否 | 无 | 关联对象编号 `businessId` [待补充业务语义] |
| `orderId` | Query | `Long` | 否 | 无 | 订单编号 |
| `idempotencyKey` | Query | `String` | 否 | 无 | 幂等键（防重复提交） |
| `createTime` | Query | `LocalDateTime[]` | 否 | 无 | 创建时间（毫秒时间戳）；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsRebateAssetLedgerDO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsRebateAssetLedgerDO>` | 当前页数据列表 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
| `data.list[].updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.list[].creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.list[].updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.list[].deleted` | `Boolean` | 是否删除 |
| `data.list[].tenantId` | `Long` | 多租户编号 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].memberId` | `Long` | 会员编号 |
| `data.list[].sourceSystem` | `String` | 业务字段 `sourceSystem` [待补充业务语义] |
| `data.list[].businessType` | `String` | 业务字段 `businessType` [待补充业务语义] |
| `data.list[].businessId` | `String` | 关联对象编号 `businessId` [待补充业务语义] |
| `data.list[].orderId` | `Long` | 订单编号 |
| `data.list[].platformOrderId` | `String` | 关联对象编号 `platformOrderId` [待补充业务语义] |
| `data.list[].idempotencyKey` | `String` | 幂等键（防重复提交） |
| `data.list[].availableChangeCent` | `Long` | 业务字段 `availableChangeCent` [待补充业务语义] |
| `data.list[].frozenChangeCent` | `Long` | 业务字段 `frozenChangeCent` [待补充业务语义] |
| `data.list[].debtChangeCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.list[].availableBeforeCent` | `Long` | 业务字段 `availableBeforeCent` [待补充业务语义] |
| `data.list[].availableAfterCent` | `Long` | 业务字段 `availableAfterCent` [待补充业务语义] |
| `data.list[].frozenBeforeCent` | `Long` | 业务字段 `frozenBeforeCent` [待补充业务语义] |
| `data.list[].frozenAfterCent` | `Long` | 业务字段 `frozenAfterCent` [待补充业务语义] |
| `data.list[].debtBeforeCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.list[].debtAfterCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.list[].operatorType` | `String` | 业务字段 `operatorType` [待补充业务语义] |
| `data.list[].operatorId` | `String` | 关联对象编号 `operatorId` [待补充业务语义] |
| `data.list[].reason` | `String` | 业务字段 `reason` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/rebate-asset/ledger/page?pageNo=1&pageSize=10&memberId=1001&businessType=example&businessId=example&orderId=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "createTime": 1764576000000,
        "updateTime": 1764576000000,
        "creator": "example",
        "updater": "example",
        "deleted": false,
        "tenantId": 1001,
        "id": 1001,
        "memberId": 1001,
        "sourceSystem": "example",
        "businessType": "example",
        "businessId": "example",
        "orderId": 1001,
        "platformOrderId": "taobao",
        "idempotencyKey": "idem-20261201-0001",
        "availableChangeCent": 100,
        "frozenChangeCent": 100,
        "debtChangeCent": 19900,
        "availableBeforeCent": 100
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：资金敏感接口：所有金额字段单位为**分（Integer/Long）**；Token 兑换遵循本地建单 -> 冻结 `AVAILABLE` 余额 -> 调用 AgenticTokenHub -> 成功确认扣减 / 失败解冻 / 超时保持 `PROCESSING` 补偿的 Saga 流程；变更操作必须幂等并留存完整审计账本。

### 1.4.3 CpsRebateConfigController（管理后台 - CPS返利配置）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateConfigController.java` ｜ 接口数：**8**

#### 1.4.3.1 创建返利配置

- **接口名称与用途**：创建返利配置
- **HTTP 方法与完整路径**：`POST /admin-api/cps/rebate-config/create`
- **源码定位**：`CpsRebateConfigController#createRebateConfig`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateConfigController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-config:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键ID（修改时必填） |
| `memberId` | Body | `Long` | 否 | 无 | 会员ID（NULL表示非个人规则） |
| `memberLevelId` | Body | `Long` | 否 | 无 | 会员等级ID（NULL表示无等级限制） |
| `platformCode` | Body | `String` | 否 | 无 | 平台编码（NULL表示全平台） |
| `rebateRate` | Body | `BigDecimal` | 是 | @NotNull(返利比例不能为空), @DecimalMin(value = "0", message = "返利比例不能小于0"), @DecimalMax(value = "100", message = "返利比例不能超过100") | 返利比例（百分比） |
| `maxRebateAmount` | Body | `BigDecimal` | 否 | 无 | 单笔最大返利金额（0表示不限） |
| `minRebateAmount` | Body | `BigDecimal` | 否 | 无 | 单笔最小返利金额（0表示不限） |
| `freezeThresholdAmount` | Body | `BigDecimal` | 否 | @DecimalMin(value = "0", message = "冻结阈值不能小于0") | 冻结阈值（元，实际返利大于该金额才冻结；为空或0表示不冻结） |
| `freezeDays` | Body | `Integer` | 否 | @Min(value = 1, message = "冻结天数必须大于0"), @Max(value = 365, message = "冻结天数不能超过365天") | 冻结天数（配置冻结阈值时必填） |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空) | 状态（0禁用 1启用） |
| `priority` | Body | `Integer` | 否 | 无 | 优先级（数字越大优先级越高，默认0）；默认 `0` |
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
  "memberId": 1001,
  "memberLevelId": 1001,
  "platformCode": "taobao",
  "rebateRate": 0.15,
  "maxRebateAmount": 19.9,
  "minRebateAmount": 19.9,
  "freezeThresholdAmount": 19.9,
  "freezeDays": 1,
  "status": 1,
  "priority": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利比例匹配优先级：会员指定平台 -> 会员全平台 -> 会员等级指定平台 -> 会员等级全平台 -> 平台默认比例 -> 全局默认比例。

#### 1.4.3.2 更新返利配置

- **接口名称与用途**：更新返利配置
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/rebate-config/update`
- **源码定位**：`CpsRebateConfigController#updateRebateConfig`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateConfigController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-config:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键ID（修改时必填） |
| `memberId` | Body | `Long` | 否 | 无 | 会员ID（NULL表示非个人规则） |
| `memberLevelId` | Body | `Long` | 否 | 无 | 会员等级ID（NULL表示无等级限制） |
| `platformCode` | Body | `String` | 否 | 无 | 平台编码（NULL表示全平台） |
| `rebateRate` | Body | `BigDecimal` | 是 | @NotNull(返利比例不能为空), @DecimalMin(value = "0", message = "返利比例不能小于0"), @DecimalMax(value = "100", message = "返利比例不能超过100") | 返利比例（百分比） |
| `maxRebateAmount` | Body | `BigDecimal` | 否 | 无 | 单笔最大返利金额（0表示不限） |
| `minRebateAmount` | Body | `BigDecimal` | 否 | 无 | 单笔最小返利金额（0表示不限） |
| `freezeThresholdAmount` | Body | `BigDecimal` | 否 | @DecimalMin(value = "0", message = "冻结阈值不能小于0") | 冻结阈值（元，实际返利大于该金额才冻结；为空或0表示不冻结） |
| `freezeDays` | Body | `Integer` | 否 | @Min(value = 1, message = "冻结天数必须大于0"), @Max(value = 365, message = "冻结天数不能超过365天") | 冻结天数（配置冻结阈值时必填） |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空) | 状态（0禁用 1启用） |
| `priority` | Body | `Integer` | 否 | 无 | 优先级（数字越大优先级越高，默认0）；默认 `0` |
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
  "memberId": 1001,
  "memberLevelId": 1001,
  "platformCode": "taobao",
  "rebateRate": 0.15,
  "maxRebateAmount": 19.9,
  "minRebateAmount": 19.9,
  "freezeThresholdAmount": 19.9,
  "freezeDays": 1,
  "status": 1,
  "priority": 1
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利比例匹配优先级：会员指定平台 -> 会员全平台 -> 会员等级指定平台 -> 会员等级全平台 -> 平台默认比例 -> 全局默认比例。

#### 1.4.3.3 删除返利配置

- **接口名称与用途**：删除返利配置
- **HTTP 方法与完整路径**：`DELETE /admin-api/cps/rebate-config/delete`
- **源码定位**：`CpsRebateConfigController#deleteRebateConfig`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateConfigController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-config:delete')")`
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
DELETE /admin-api/cps/rebate-config/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利比例匹配优先级：会员指定平台 -> 会员全平台 -> 会员等级指定平台 -> 会员等级全平台 -> 平台默认比例 -> 全局默认比例。

#### 1.4.3.4 获取返利配置详情

- **接口名称与用途**：获取返利配置详情
- **HTTP 方法与完整路径**：`GET /admin-api/cps/rebate-config/get`
- **源码定位**：`CpsRebateConfigController#getRebateConfig`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateConfigController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-config:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsRebateConfigRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsRebateConfigRespVO` | 返回对象 |
| `data.id` | `Long` | 主键ID |
| `data.memberLevelId` | `Long` | 会员等级ID（NULL表示无等级限制） |
| `data.platformCode` | `String` | 平台编码（NULL表示全平台） |
| `data.rebateRate` | `BigDecimal` | 返利比例（百分比） |
| `data.maxRebateAmount` | `BigDecimal` | 单笔最大返利金额（0表示不限） |
| `data.minRebateAmount` | `BigDecimal` | 单笔最小返利金额（0表示不限） |
| `data.freezeThresholdAmount` | `BigDecimal` | 冻结阈值（元，实际返利大于该金额才冻结） |
| `data.freezeDays` | `Integer` | 冻结天数 |
| `data.status` | `Integer` | 状态（0禁用 1启用） |
| `data.priority` | `Integer` | 优先级（数字越大优先级越高） |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 更新时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/rebate-config/get?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1001,
    "memberLevelId": 1001,
    "platformCode": "taobao",
    "rebateRate": 0.15,
    "maxRebateAmount": 19.9,
    "minRebateAmount": 19.9,
    "freezeThresholdAmount": 19.9,
    "freezeDays": 1,
    "status": 1,
    "priority": 1,
    "createTime": 1764576000000,
    "updateTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利比例匹配优先级：会员指定平台 -> 会员全平台 -> 会员等级指定平台 -> 会员等级全平台 -> 平台默认比例 -> 全局默认比例。

#### 1.4.3.5 获取返利配置分页

- **接口名称与用途**：获取返利配置分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/rebate-config/page`
- **源码定位**：`CpsRebateConfigController#getRebateConfigPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateConfigController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-config:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `memberId` | Query | `Long` | 否 | 无 | 会员ID |
| `memberLevelId` | Query | `Long` | 否 | 无 | 会员等级ID |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `status` | Query | `Integer` | 否 | 无 | 状态（0禁用 1启用） |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsRebateConfigRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsRebateConfigRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键ID |
| `data.list[].memberLevelId` | `Long` | 会员等级ID（NULL表示无等级限制） |
| `data.list[].platformCode` | `String` | 平台编码（NULL表示全平台） |
| `data.list[].rebateRate` | `BigDecimal` | 返利比例（百分比） |
| `data.list[].maxRebateAmount` | `BigDecimal` | 单笔最大返利金额（0表示不限） |
| `data.list[].minRebateAmount` | `BigDecimal` | 单笔最小返利金额（0表示不限） |
| `data.list[].freezeThresholdAmount` | `BigDecimal` | 冻结阈值（元，实际返利大于该金额才冻结） |
| `data.list[].freezeDays` | `Integer` | 冻结天数 |
| `data.list[].status` | `Integer` | 状态（0禁用 1启用） |
| `data.list[].priority` | `Integer` | 优先级（数字越大优先级越高） |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
| `data.list[].updateTime` | `LocalDateTime` | 更新时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/rebate-config/page?pageNo=1&pageSize=10&memberId=1001&memberLevelId=1001&platformCode=taobao&status=1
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
        "memberLevelId": 1001,
        "platformCode": "taobao",
        "rebateRate": 0.15,
        "maxRebateAmount": 19.9,
        "minRebateAmount": 19.9,
        "freezeThresholdAmount": 19.9,
        "freezeDays": 1,
        "status": 1,
        "priority": 1,
        "createTime": 1764576000000,
        "updateTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利比例匹配优先级：会员指定平台 -> 会员全平台 -> 会员等级指定平台 -> 会员等级全平台 -> 平台默认比例 -> 全局默认比例。

#### 1.4.3.6 获取所有已启用的返利配置列表

- **接口名称与用途**：获取所有已启用的返利配置列表
- **HTTP 方法与完整路径**：`GET /admin-api/cps/rebate-config/list-enabled`
- **源码定位**：`CpsRebateConfigController#getEnabledRebateConfigList`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateConfigController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-config:query')")`
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<CpsRebateConfigRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpsRebateConfigRespVO>` | 返回列表 |
| `data[].id` | `Long` | 主键ID |
| `data[].memberLevelId` | `Long` | 会员等级ID（NULL表示无等级限制） |
| `data[].platformCode` | `String` | 平台编码（NULL表示全平台） |
| `data[].rebateRate` | `BigDecimal` | 返利比例（百分比） |
| `data[].maxRebateAmount` | `BigDecimal` | 单笔最大返利金额（0表示不限） |
| `data[].minRebateAmount` | `BigDecimal` | 单笔最小返利金额（0表示不限） |
| `data[].freezeThresholdAmount` | `BigDecimal` | 冻结阈值（元，实际返利大于该金额才冻结） |
| `data[].freezeDays` | `Integer` | 冻结天数 |
| `data[].status` | `Integer` | 状态（0禁用 1启用） |
| `data[].priority` | `Integer` | 优先级（数字越大优先级越高） |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
| `data[].updateTime` | `LocalDateTime` | 更新时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/rebate-config/list-enabled
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1001,
      "memberLevelId": 1001,
      "platformCode": "taobao",
      "rebateRate": 0.15,
      "maxRebateAmount": 19.9,
      "minRebateAmount": 19.9,
      "freezeThresholdAmount": 19.9,
      "freezeDays": 1,
      "status": 1,
      "priority": 1,
      "createTime": 1764576000000,
      "updateTime": 1764576000000
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利比例匹配优先级：会员指定平台 -> 会员全平台 -> 会员等级指定平台 -> 会员等级全平台 -> 平台默认比例 -> 全局默认比例。

#### 1.4.3.7 获取管理端默认归因会员配置

- **接口名称与用途**：获取管理端默认归因会员配置
- **HTTP 方法与完整路径**：`GET /admin-api/cps/rebate-config/default-attribution-member`
- **源码定位**：`CpsRebateConfigController#getDefaultAttributionMember`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateConfigController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasAnyPermissions('cps:rebate-config:query','cps:goods-square:query','cps:goods-square:link','cps:goods-rebate-query:query','cps:rebate-activity:query','cps:rebate-asset-policy:query')")`
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<CpsDefaultAttributionMemberRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsDefaultAttributionMemberRespVO` | 返回对象 |
| `data.configured` | `Boolean` | 是否已配置有效的默认归因会员 |
| `data.memberId` | `Long` | 默认归因会员ID |
| `data.nickname` | `String` | 会员昵称 |
| `data.mobile` | `String` | 脱敏手机号 |
| `data.avatar` | `String` | 会员头像 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/rebate-config/default-attribution-member
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "configured": true,
    "memberId": 1001,
    "nickname": "示例名称",
    "mobile": "example",
    "avatar": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利比例匹配优先级：会员指定平台 -> 会员全平台 -> 会员等级指定平台 -> 会员等级全平台 -> 平台默认比例 -> 全局默认比例。

#### 1.4.3.8 设置管理端默认归因会员

- **接口名称与用途**：设置管理端默认归因会员
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/rebate-config/default-attribution-member`
- **源码定位**：`CpsRebateConfigController#saveDefaultAttributionMember`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateConfigController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasAnyPermissions('cps:rebate-config:update','cps:rebate-asset-policy:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `memberId` | Body | `Long` | 否 | 无 | 默认归因会员ID；传 null 表示清除默认归因会员 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsDefaultAttributionMemberRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsDefaultAttributionMemberRespVO` | 返回对象 |
| `data.configured` | `Boolean` | 是否已配置有效的默认归因会员 |
| `data.memberId` | `Long` | 默认归因会员ID |
| `data.nickname` | `String` | 会员昵称 |
| `data.mobile` | `String` | 脱敏手机号 |
| `data.avatar` | `String` | 会员头像 |
- **请求 / 响应 JSON 示例**：

```json
{
  "memberId": 1001
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "configured": true,
    "memberId": 1001,
    "nickname": "示例名称",
    "mobile": "example",
    "avatar": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利比例匹配优先级：会员指定平台 -> 会员全平台 -> 会员等级指定平台 -> 会员等级全平台 -> 平台默认比例 -> 全局默认比例。

### 1.4.4 CpsRebateRecordController（管理后台 - CPS返利记录）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateRecordController.java` ｜ 接口数：**5**

#### 1.4.4.1 获取返利记录分页

- **接口名称与用途**：获取返利记录分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/rebate-record/page`
- **源码定位**：`CpsRebateRecordController#getRebateRecordPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateRecordController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-record:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `memberId` | Query | `Long` | 否 | 无 | 会员ID |
| `memberName` | Query | `String` | 否 | 无 | 会员名，支持模糊搜索 |
| `memberIds` | Query | `List<Long>` | 否 | 无 | 会员ID列表，后端按会员名模糊搜索使用 |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `rebateType` | Query | `String` | 否 | 无 | 返利类型 |
| `rebateStatus` | Query | `String` | 否 | 无 | 返利状态 |
| `createTime` | Query | `LocalDateTime[]` | 否 | 无 | 创建时间；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsRebateRecordRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsRebateRecordRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键ID |
| `data.list[].memberId` | `Long` | 会员ID |
| `data.list[].memberNickname` | `String` | 会员昵称 |
| `data.list[].orderId` | `Long` | 订单ID |
| `data.list[].platformCode` | `String` | 平台编码 |
| `data.list[].platformOrderId` | `String` | 平台订单号 |
| `data.list[].itemId` | `String` | 商品ID |
| `data.list[].itemTitle` | `String` | 商品标题 |
| `data.list[].orderAmount` | `BigDecimal` | 订单金额 |
| `data.list[].commissionAmount` | `BigDecimal` | 可分配佣金 |
| `data.list[].rebateRate` | `BigDecimal` | 返利比例（百分比） |
| `data.list[].rebateAmount` | `BigDecimal` | 返利金额 |
| `data.list[].rebateType` | `String` | 返利类型（rebate=正常返利, reverse=退款扣回） |
| `data.list[].rebateStatus` | `String` | 返利状态（received=已到账, refunded=已扣回） |
| `data.list[].precedingRebateId` | `Long` | 前序返利ID（扣回时关联原始记录） |
| `data.list[].remark` | `String` | 备注 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
| `data.list[].updateTime` | `LocalDateTime` | 更新时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/rebate-record/page?pageNo=1&pageSize=10&memberId=1&memberName=张三&platformCode=taobao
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
        "memberId": 1001,
        "memberNickname": "示例名称",
        "orderId": 1001,
        "platformCode": "taobao",
        "platformOrderId": "taobao",
        "itemId": "example",
        "itemTitle": "示例名称",
        "orderAmount": 19.9,
        "commissionAmount": 19.9,
        "rebateRate": 0.15,
        "rebateAmount": 19.9,
        "rebateType": "example",
        "rebateStatus": "SUCCESS",
        "precedingRebateId": 19900,
        "remark": "example",
        "createTime": 1764576000000,
        "updateTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.4.4.2 获取返利记录详情

- **接口名称与用途**：获取返利记录详情
- **HTTP 方法与完整路径**：`GET /admin-api/cps/rebate-record/get`
- **源码定位**：`CpsRebateRecordController#getRebateRecord`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateRecordController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-record:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 返利记录ID |
- **响应体结构表**：统一响应包装 `CommonResult<CpsRebateRecordRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsRebateRecordRespVO` | 返回对象 |
| `data.id` | `Long` | 主键ID |
| `data.memberId` | `Long` | 会员ID |
| `data.memberNickname` | `String` | 会员昵称 |
| `data.orderId` | `Long` | 订单ID |
| `data.platformCode` | `String` | 平台编码 |
| `data.platformOrderId` | `String` | 平台订单号 |
| `data.itemId` | `String` | 商品ID |
| `data.itemTitle` | `String` | 商品标题 |
| `data.orderAmount` | `BigDecimal` | 订单金额 |
| `data.commissionAmount` | `BigDecimal` | 可分配佣金 |
| `data.rebateRate` | `BigDecimal` | 返利比例（百分比） |
| `data.rebateAmount` | `BigDecimal` | 返利金额 |
| `data.rebateType` | `String` | 返利类型（rebate=正常返利, reverse=退款扣回） |
| `data.rebateStatus` | `String` | 返利状态（received=已到账, refunded=已扣回） |
| `data.precedingRebateId` | `Long` | 前序返利ID（扣回时关联原始记录） |
| `data.remark` | `String` | 备注 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 更新时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/rebate-record/get?id=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1001,
    "memberId": 1001,
    "memberNickname": "示例名称",
    "orderId": 1001,
    "platformCode": "taobao",
    "platformOrderId": "taobao",
    "itemId": "example",
    "itemTitle": "示例名称",
    "orderAmount": 19.9,
    "commissionAmount": 19.9,
    "rebateRate": 0.15,
    "rebateAmount": 19.9,
    "rebateType": "example",
    "rebateStatus": "SUCCESS",
    "precedingRebateId": 19900,
    "remark": "example",
    "createTime": 1764576000000,
    "updateTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.4.4.3 删除返利记录

- **接口名称与用途**：删除返利记录
- **HTTP 方法与完整路径**：`DELETE /admin-api/cps/rebate-record/delete`
- **源码定位**：`CpsRebateRecordController#deleteRebateRecord`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateRecordController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-record:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 返利记录ID |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/cps/rebate-record/delete?id=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.4.4.4 批量删除返利记录

- **接口名称与用途**：批量删除返利记录
- **HTTP 方法与完整路径**：`DELETE /admin-api/cps/rebate-record/delete-list`
- **源码定位**：`CpsRebateRecordController#deleteRebateRecordList`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateRecordController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-record:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `ids` | Query | `List<Long>` | 是 | 无 | 返利记录ID列表 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/cps/rebate-record/delete-list?ids=[1001]
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.4.4.5 触发订单退款回扣

- **接口名称与用途**：触发订单退款回扣（扣回该订单已入账的返利金额）
- **HTTP 方法与完整路径**：`POST /admin-api/cps/rebate-record/reverse`
- **源码定位**：`CpsRebateRecordController#reverseRebate`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/rebate/CpsRebateRecordController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:rebate-record:reverse')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `orderId` | Query | `Long` | 是 | 无 | 订单ID |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
POST /admin-api/cps/rebate-record/reverse?orderId=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

### 1.4.5 CpsFreezeController（管理后台 - CPS冻结解冻）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/freeze/CpsFreezeController.java` ｜ 接口数：**6**

#### 1.4.5.1 创建冻结配置

- **接口名称与用途**：创建冻结配置
- **HTTP 方法与完整路径**：`POST /admin-api/cps/freeze/config/create`
- **源码定位**：`CpsFreezeController#createFreezeConfig`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/freeze/CpsFreezeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:freeze-config:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键ID（修改时必填） |
| `platformCode` | Body | `String` | 否 | 无 | 平台编码（NULL表示全平台默认配置） |
| `minAmountCent` | Body | `Long` | 是 | @NotNull(金额下限不能为空), @Min(value = 0, message = "金额下限不能小于0") | 返利金额下限（分，包含） |
| `maxAmountCent` | Body | `Long` | 否 | 无 | 返利金额上限（分，不包含；NULL表示无上限） |
| `unfreezeDays` | Body | `Integer` | 是 | @NotNull(解冻天数不能为空), @Min(value = 1, message = "解冻天数至少为1天") | 解冻天数（确认收货后N天自动解冻） |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空) | 状态（0禁用 1启用） |
| `remark` | Body | `String` | 否 | 无 | 备注 |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1,
  "platformCode": "taobao",
  "minAmountCent": 19900,
  "maxAmountCent": 19900,
  "unfreezeDays": 7,
  "status": 1,
  "remark": "淘宝平台专属解冻配置"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利冻结/解冻涉及资金状态流转：`pending` -> `frozen` -> `unfreezing` -> `unfreezed` / `deducted`，所有变更必须幂等且写流水。

#### 1.4.5.2 更新冻结配置

- **接口名称与用途**：更新冻结配置
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/freeze/config/update`
- **源码定位**：`CpsFreezeController#updateFreezeConfig`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/freeze/CpsFreezeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:freeze-config:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键ID（修改时必填） |
| `platformCode` | Body | `String` | 否 | 无 | 平台编码（NULL表示全平台默认配置） |
| `minAmountCent` | Body | `Long` | 是 | @NotNull(金额下限不能为空), @Min(value = 0, message = "金额下限不能小于0") | 返利金额下限（分，包含） |
| `maxAmountCent` | Body | `Long` | 否 | 无 | 返利金额上限（分，不包含；NULL表示无上限） |
| `unfreezeDays` | Body | `Integer` | 是 | @NotNull(解冻天数不能为空), @Min(value = 1, message = "解冻天数至少为1天") | 解冻天数（确认收货后N天自动解冻） |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空) | 状态（0禁用 1启用） |
| `remark` | Body | `String` | 否 | 无 | 备注 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1,
  "platformCode": "taobao",
  "minAmountCent": 19900,
  "maxAmountCent": 19900,
  "unfreezeDays": 7,
  "status": 1,
  "remark": "淘宝平台专属解冻配置"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利冻结/解冻涉及资金状态流转：`pending` -> `frozen` -> `unfreezing` -> `unfreezed` / `deducted`，所有变更必须幂等且写流水。

#### 1.4.5.3 删除冻结配置

- **接口名称与用途**：删除冻结配置
- **HTTP 方法与完整路径**：`DELETE /admin-api/cps/freeze/config/delete`
- **源码定位**：`CpsFreezeController#deleteFreezeConfig`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/freeze/CpsFreezeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:freeze-config:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 配置ID |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/cps/freeze/config/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利冻结/解冻涉及资金状态流转：`pending` -> `frozen` -> `unfreezing` -> `unfreezed` / `deducted`，所有变更必须幂等且写流水。

#### 1.4.5.4 获取冻结配置分页

- **接口名称与用途**：获取冻结配置分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/freeze/config/page`
- **源码定位**：`CpsFreezeController#getFreezeConfigPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/freeze/CpsFreezeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:freeze-config:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `status` | Query | `Integer` | 否 | 无 | 状态（0禁用 1启用） |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsFreezeConfigRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsFreezeConfigRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键ID |
| `data.list[].platformCode` | `String` | 平台编码（null=全平台） |
| `data.list[].minAmountCent` | `Long` | 返利金额下限（分，包含） |
| `data.list[].maxAmountCent` | `Long` | 返利金额上限（分，不包含） |
| `data.list[].unfreezeDays` | `Integer` | 解冻天数 |
| `data.list[].status` | `Integer` | 状态（0禁用 1启用） |
| `data.list[].remark` | `String` | 备注 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
| `data.list[].updateTime` | `LocalDateTime` | 更新时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/freeze/config/page?pageNo=1&pageSize=10&platformCode=taobao&status=1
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
        "platformCode": "taobao",
        "minAmountCent": 19900,
        "maxAmountCent": 19900,
        "unfreezeDays": 1,
        "status": 1,
        "remark": "example",
        "createTime": 1764576000000,
        "updateTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利冻结/解冻涉及资金状态流转：`pending` -> `frozen` -> `unfreezing` -> `unfreezed` / `deducted`，所有变更必须幂等且写流水。

#### 1.4.5.5 获取冻结记录分页

- **接口名称与用途**：获取冻结记录分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/freeze/record/page`
- **源码定位**：`CpsFreezeController#getFreezeRecordPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/freeze/CpsFreezeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:freeze-record:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `memberId` | Query | `Long` | 否 | 无 | 会员ID |
| `status` | Query | `String` | 否 | 无 | 状态（pending/frozen/unfreezing/unfreezed） |
| `createTime` | Query | `LocalDateTime[]` | 否 | 无 | 创建时间范围；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsFreezeRecordRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsFreezeRecordRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键ID |
| `data.list[].memberId` | `Long` | 会员ID |
| `data.list[].orderId` | `Long` | 订单ID |
| `data.list[].platformOrderId` | `String` | 平台订单号 |
| `data.list[].freezeAmount` | `BigDecimal` | 冻结金额 |
| `data.list[].unfreezeTime` | `LocalDateTime` | 计划解冻时间 |
| `data.list[].actualUnfreezeTime` | `LocalDateTime` | 实际解冻时间 |
| `data.list[].status` | `String` | 状态（pending/frozen/unfreezing/unfreezed） |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/freeze/record/page?pageNo=1&pageSize=10&memberId=1001&status=frozen&createTime=None
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1,
        "memberId": 1001,
        "orderId": 10001,
        "platformOrderId": "TB_20240101001",
        "freezeAmount": 50.0,
        "unfreezeTime": 1764576000000,
        "actualUnfreezeTime": 1764576000000,
        "status": "frozen",
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利冻结/解冻涉及资金状态流转：`pending` -> `frozen` -> `unfreezing` -> `unfreezed` / `deducted`，所有变更必须幂等且写流水。

#### 1.4.5.6 手动解冻指定记录

- **接口名称与用途**：手动解冻指定记录
- **HTTP 方法与完整路径**：`POST /admin-api/cps/freeze/record/manual-unfreeze`
- **源码定位**：`CpsFreezeController#manualUnfreeze`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/freeze/CpsFreezeController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:freeze-record:unfreeze')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `recordId` | Body | `Long` | 是 | @NotNull(冻结记录ID不能为空) | 关联对象编号 `recordId` [待补充业务语义] |
| `reason` | Body | `String` | 是 | @NotBlank(解冻原因不能为空) | 业务字段 `reason` [待补充业务语义] |
| `idempotencyKey` | Body | `String` | 是 | @NotBlank(幂等键不能为空) | 幂等键（防重复提交） |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "recordId": 1001,
  "reason": "example",
  "idempotencyKey": "idem-20261201-0001"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：返利冻结/解冻涉及资金状态流转：`pending` -> `frozen` -> `unfreezing` -> `unfreezed` / `deducted`，所有变更必须幂等且写流水。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

### 1.4.6 CpsWithdrawController（管理后台 - CPS提现管理）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/withdraw/CpsWithdrawController.java` ｜ 接口数：**4**

#### 1.4.6.1 提现申请分页查询

- **接口名称与用途**：提现申请分页查询
- **HTTP 方法与完整路径**：`GET /admin-api/cps/withdraw/page`
- **源码定位**：`CpsWithdrawController#getWithdrawPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/withdraw/CpsWithdrawController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:withdraw:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `memberId` | Query | `Long` | 否 | 无 | 会员ID |
| `status` | Query | `String` | 否 | 无 | 状态 |
| `withdrawType` | Query | `String` | 否 | 无 | 提现类型 |
| `createTime` | Query | `LocalDateTime[]` | 否 | 无 | 创建时间；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsWithdrawRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsWithdrawRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键ID |
| `data.list[].memberId` | `Long` | 会员ID |
| `data.list[].withdrawNo` | `String` | 提现单号 |
| `data.list[].withdrawType` | `String` | 提现类型（alipay:支付宝 wechat:微信 bank:银行卡） |
| `data.list[].withdrawAccount` | `String` | 提现账户 |
| `data.list[].withdrawAccountName` | `String` | 账户名称 |
| `data.list[].amount` | `BigDecimal` | 提现金额 |
| `data.list[].feeAmount` | `BigDecimal` | 手续费 |
| `data.list[].actualAmount` | `BigDecimal` | 实际到账金额 |
| `data.list[].status` | `String` | 状态 |
| `data.list[].auditUserId` | `Long` | 审核人ID |
| `data.list[].auditTime` | `LocalDateTime` | 审核时间 |
| `data.list[].reviewNote` | `String` | 审核备注 |
| `data.list[].transactionNo` | `String` | 转账单号 |
| `data.list[].transferStatus` | `String` | 打款状态 |
| `data.list[].transferTime` | `LocalDateTime` | 转账时间 |
| `data.list[].transferError` | `String` | 转账错误信息 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/withdraw/page?pageNo=1&pageSize=10&memberId=1&status=created&withdrawType=alipay&createTime=None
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
        "memberId": 1001,
        "withdrawNo": "example",
        "withdrawType": "example",
        "withdrawAccount": "example",
        "withdrawAccountName": "示例名称",
        "amount": 19.9,
        "feeAmount": 19.9,
        "actualAmount": 19.9,
        "status": "SUCCESS",
        "auditUserId": 1001,
        "auditTime": 1764576000000,
        "reviewNote": "example",
        "transactionNo": "example",
        "transferStatus": "SUCCESS",
        "transferTime": 1764576000000,
        "transferError": "example",
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：提现审核与打款流程：`created` -> `reviewing` -> `passed`/`rejected` -> `success`/`failed`，所有金额单位为分，受单笔上下限、日次数/日累计额及实名校验约束。

#### 1.4.6.2 获取提现申请详情

- **接口名称与用途**：获取提现申请详情
- **HTTP 方法与完整路径**：`GET /admin-api/cps/withdraw/get`
- **源码定位**：`CpsWithdrawController#getWithdraw`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/withdraw/CpsWithdrawController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:withdraw:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 提现ID |
- **响应体结构表**：统一响应包装 `CommonResult<CpsWithdrawRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsWithdrawRespVO` | 返回对象 |
| `data.id` | `Long` | 主键ID |
| `data.memberId` | `Long` | 会员ID |
| `data.withdrawNo` | `String` | 提现单号 |
| `data.withdrawType` | `String` | 提现类型（alipay:支付宝 wechat:微信 bank:银行卡） |
| `data.withdrawAccount` | `String` | 提现账户 |
| `data.withdrawAccountName` | `String` | 账户名称 |
| `data.amount` | `BigDecimal` | 提现金额 |
| `data.feeAmount` | `BigDecimal` | 手续费 |
| `data.actualAmount` | `BigDecimal` | 实际到账金额 |
| `data.status` | `String` | 状态 |
| `data.auditUserId` | `Long` | 审核人ID |
| `data.auditTime` | `LocalDateTime` | 审核时间 |
| `data.reviewNote` | `String` | 审核备注 |
| `data.transactionNo` | `String` | 转账单号 |
| `data.transferStatus` | `String` | 打款状态 |
| `data.transferTime` | `LocalDateTime` | 转账时间 |
| `data.transferError` | `String` | 转账错误信息 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/withdraw/get?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1001,
    "memberId": 1001,
    "withdrawNo": "example",
    "withdrawType": "example",
    "withdrawAccount": "example",
    "withdrawAccountName": "示例名称",
    "amount": 19.9,
    "feeAmount": 19.9,
    "actualAmount": 19.9,
    "status": "SUCCESS",
    "auditUserId": 1001,
    "auditTime": 1764576000000,
    "reviewNote": "example",
    "transactionNo": "example",
    "transferStatus": "SUCCESS",
    "transferTime": 1764576000000,
    "transferError": "example",
    "createTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：提现审核与打款流程：`created` -> `reviewing` -> `passed`/`rejected` -> `success`/`failed`，所有金额单位为分，受单笔上下限、日次数/日累计额及实名校验约束。

#### 1.4.6.3 审核通过提现申请

- **接口名称与用途**：审核通过提现申请
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/withdraw/approve`
- **源码定位**：`CpsWithdrawController#approveWithdraw`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/withdraw/CpsWithdrawController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:withdraw:audit')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 提现ID |
| `reviewNote` | Query | `String` | 否 | 无 | 业务字段 `reviewNote` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
PUT /admin-api/cps/withdraw/approve?id=1001&reviewNote=example
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：提现审核与打款流程：`created` -> `reviewing` -> `passed`/`rejected` -> `success`/`failed`，所有金额单位为分，受单笔上下限、日次数/日累计额及实名校验约束。

#### 1.4.6.4 驳回提现申请

- **接口名称与用途**：驳回提现申请
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/withdraw/reject`
- **源码定位**：`CpsWithdrawController#rejectWithdraw`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/withdraw/CpsWithdrawController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:withdraw:audit')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 提现ID |
| `reviewNote` | Query | `String` | 是 | 无 | 业务字段 `reviewNote` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
PUT /admin-api/cps/withdraw/reject?id=1001&reviewNote=example
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：提现审核与打款流程：`created` -> `reviewing` -> `passed`/`rejected` -> `success`/`failed`，所有金额单位为分，受单笔上下限、日次数/日累计额及实名校验约束。

### 1.4.7 CpsTransferRecordController（管理后台 - CPS转链记录）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/transfer/CpsTransferRecordController.java` ｜ 接口数：**1**

#### 1.4.7.1 转链记录分页查询

- **接口名称与用途**：转链记录分页查询
- **HTTP 方法与完整路径**：`GET /admin-api/cps/transfer-record/page`
- **源码定位**：`CpsTransferRecordController#getTransferPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/transfer/CpsTransferRecordController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:transfer-record:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `memberId` | Query | `Long` | 否 | 无 | 会员ID |
| `memberName` | Query | `String` | 否 | 无 | 会员名，支持模糊搜索 |
| `memberIds` | Query | `List<Long>` | 否 | 无 | 会员ID列表，后端按会员名模糊搜索使用 |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `itemTitle` | Query | `String` | 否 | 无 | 商品标题（模糊匹配） |
| `status` | Query | `Integer` | 否 | 无 | 状态（0无效 1有效） |
| `createTime` | Query | `LocalDateTime[]` | 否 | 无 | 创建时间范围；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsTransferRecordRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsTransferRecordRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键ID |
| `data.list[].memberId` | `Long` | 会员ID |
| `data.list[].memberName` | `String` | 会员名 |
| `data.list[].platformCode` | `String` | 平台编码 |
| `data.list[].itemId` | `String` | 商品ID |
| `data.list[].itemTitle` | `String` | 商品标题 |
| `data.list[].originalContent` | `String` | 原始口令/链接 |
| `data.list[].promotionUrl` | `String` | 推广链接 |
| `data.list[].taoCommand` | `String` | 生成的淘口令 |
| `data.list[].platformOrderId` | `String` | 关联的订单号 |
| `data.list[].adzoneId` | `String` | 推广位ID |
| `data.list[].expireTime` | `LocalDateTime` | 过期时间 |
| `data.list[].status` | `Integer` | 状态（0无效 1有效） |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/transfer-record/page?pageNo=1&pageSize=10&memberId=1&memberName=张三&platformCode=taobao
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
        "memberId": 1001,
        "memberName": "示例名称",
        "platformCode": "taobao",
        "itemId": "example",
        "itemTitle": "示例名称",
        "originalContent": "帮我找一款 200 元以内高返利无线耳机",
        "promotionUrl": "https://s.click.taobao.com/demo123",
        "taoCommand": "example",
        "platformOrderId": "taobao",
        "adzoneId": "example",
        "expireTime": 1764576000000,
        "status": 1,
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

### 1.4.8 CpsRefundReportController（管理后台 - CPS 退款报表）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/refund/CpsRefundReportController.java` ｜ 接口数：**3**

#### 1.4.8.1 导入维权退款报表

- **接口名称与用途**：导入维权退款报表
- **HTTP 方法与完整路径**：`POST /admin-api/cps/order/refund-reports/import` 或 `POST /admin-api/cps/orders/refund-reports/import`
- **源码定位**：`CpsRefundReportController#importReport`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/refund/CpsRefundReportController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:sync')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `file` | Multipart | `MultipartFile` | 是 | 无 | 业务字段 `file` [待补充业务语义] |
| `platformCode` | Query | `String` | 是 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `vendorCode` | Query | `String` | 否 | 无 | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `reportPeriod` | Query | `String` | 否 | 无 | 业务字段 `reportPeriod` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<CpsRefundReportImportRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsRefundReportImportRespVO` | 返回对象 |
| `data.id` | `Long` | 主键编号 |
| `data.batchNo` | `String` | 业务字段 `batchNo` [待补充业务语义] |
| `data.source` | `String` | 业务字段 `source` [待补充业务语义] |
| `data.fileName` | `String` | 业务字段 `fileName` [待补充业务语义] |
| `data.fileHash` | `String` | 业务字段 `fileHash` [待补充业务语义] |
| `data.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.totalRows` | `Integer` | 业务字段 `totalRows` [待补充业务语义] |
| `data.matchedRows` | `Integer` | 业务字段 `matchedRows` [待补充业务语义] |
| `data.diffRows` | `Integer` | 业务字段 `diffRows` [待补充业务语义] |
| `data.failureReason` | `String` | 业务字段 `failureReason` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
POST /admin-api/cps/order/refund-reports/import
Content-Type: multipart/form-data
# -F 'file=@/path/to/file' -F 'platformCode=example' -F 'vendorCode=example' -F 'reportPeriod=example'
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1001,
    "batchNo": "example",
    "source": "example",
    "fileName": "示例名称",
    "fileHash": "example",
    "status": "SUCCESS",
    "totalRows": 1,
    "matchedRows": 1,
    "diffRows": 1,
    "failureReason": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.4.8.2 查询退款报表导入结果

- **接口名称与用途**：查询退款报表导入结果
- **HTTP 方法与完整路径**：`GET /admin-api/cps/order/refund-reports/{id}` 或 `GET /admin-api/cps/orders/refund-reports/{id}`
- **源码定位**：`CpsRefundReportController#getReport`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/refund/CpsRefundReportController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Path | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsRefundReportImportRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsRefundReportImportRespVO` | 返回对象 |
| `data.id` | `Long` | 主键编号 |
| `data.batchNo` | `String` | 业务字段 `batchNo` [待补充业务语义] |
| `data.source` | `String` | 业务字段 `source` [待补充业务语义] |
| `data.fileName` | `String` | 业务字段 `fileName` [待补充业务语义] |
| `data.fileHash` | `String` | 业务字段 `fileHash` [待补充业务语义] |
| `data.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.totalRows` | `Integer` | 业务字段 `totalRows` [待补充业务语义] |
| `data.matchedRows` | `Integer` | 业务字段 `matchedRows` [待补充业务语义] |
| `data.diffRows` | `Integer` | 业务字段 `diffRows` [待补充业务语义] |
| `data.failureReason` | `String` | 业务字段 `failureReason` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/order/refund-reports/1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1001,
    "batchNo": "example",
    "source": "example",
    "fileName": "示例名称",
    "fileHash": "example",
    "status": "SUCCESS",
    "totalRows": 1,
    "matchedRows": 1,
    "diffRows": 1,
    "failureReason": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.4.8.3 查询退款报表导入明细

- **接口名称与用途**：查询退款报表导入明细
- **HTTP 方法与完整路径**：`GET /admin-api/cps/order/refund-reports/{id}/details` 或 `GET /admin-api/cps/orders/refund-reports/{id}/details`
- **源码定位**：`CpsRefundReportController#getDetails`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/refund/CpsRefundReportController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Path | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<java.util.List<CpsRefundReportDetailRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `java.util.List<CpsRefundReportDetailRespVO>` | 返回对象 |
| `data.id` | `Long` | 主键编号 |
| `data.importId` | `Long` | 关联对象编号 `importId` [待补充业务语义] |
| `data.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.platformOrderId` | `String` | 关联对象编号 `platformOrderId` [待补充业务语义] |
| `data.refundType` | `String` | 业务字段 `refundType` [待补充业务语义] |
| `data.refundAmount` | `BigDecimal` | 业务字段 `refundAmount` [待补充业务语义] |
| `data.refundTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.orderId` | `Long` | 订单编号 |
| `data.matchStatus` | `String` | 业务字段 `matchStatus` [待补充业务语义] |
| `data.differenceReason` | `String` | 业务字段 `differenceReason` [待补充业务语义] |
| `data.assetLedgerId` | `Long` | 关联对象编号 `assetLedgerId` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/order/refund-reports/1001/details
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1001,
    "importId": 1001,
    "platformCode": "taobao",
    "platformOrderId": "taobao",
    "refundType": "example",
    "refundAmount": 19.9,
    "refundTime": 1764576000000,
    "orderId": 1001,
    "matchStatus": "SUCCESS",
    "differenceReason": "example",
    "assetLedgerId": 1001
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

### 1.4.9 CpsSplitRuleController（管理后台 - CPS 多级分账规则配置）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/split/CpsSplitRuleController.java` ｜ 接口数：**5**

#### 1.4.9.1 创建分账规则

- **接口名称与用途**：创建分账规则
- **HTTP 方法与完整路径**：`POST /admin-api/cps/split-rule/create`
- **源码定位**：`CpsSplitRuleController#createSplitRule`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/split/CpsSplitRuleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:split-rule:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 规则编号 |
| `ruleName` | Body | `String` | 是 | @NotBlank(规则名称不能为空) | 规则名称 |
| `platformCode` | Body | `String` | 否 | 无 | 适用电商平台(NULL表示全平台) |
| `memberLevelId` | Body | `Long` | 否 | 无 | 适用会员等级(NULL表示全等级) |
| `platformShareRate` | Body | `BigDecimal` | 是 | @NotNull(平台留存比例不能为空), @DecimalMin(value = "0.0000", message = "平台留存比例不能小于0"), @DecimalMax(value = "1.0000", message = "平台留存比例不能大于1") | 平台技术服务费留存比例(0.00-1.00) |
| `selfRebateRate` | Body | `BigDecimal` | 是 | @NotNull(自购返利比例不能为空), @DecimalMin(value = "0.0000", message = "自购返利比例不能小于0"), @DecimalMax(value = "1.0000", message = "自购返利比例不能大于1") | 自购返利比例(0.00-1.00) |
| `parentRebateRate` | Body | `BigDecimal` | 是 | @NotNull(一级推荐人提成比例不能为空), @DecimalMin(value = "0.0000", message = "一级推荐人提成比例不能小于0"), @DecimalMax(value = "1.0000", message = "一级推荐人提成比例不能大于1") | 一级直接推荐人提成比例(0.00-1.00) |
| `grandparentRebateRate` | Body | `BigDecimal` | 是 | @NotNull(二级推荐人提成比例不能为空), @DecimalMin(value = "0.0000", message = "二级推荐人提成比例不能小于0"), @DecimalMax(value = "1.0000", message = "二级推荐人提成比例不能大于1") | 二级间接推荐人提成比例(0.00-1.00) |
| `partnerSpreadRate` | Body | `BigDecimal` | 否 | 无 | 合伙人/团队级差预留比例 |
| `attributionPriority` | Body | `Integer` | 否 | 无 | 归属冲突优先级: 1关系链优先 2转链推广者优先 |
| `autoLockInviterOnFirstOrder` | Body | `Integer` | 否 | 无 | 无上级新客首单是否自动锁粉: 0否 1是 |
| `freezeDays` | Body | `Integer` | 否 | 无 | 提成分账冻结天数(天) |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空) | 状态: 0停用 1启用 |
| `priority` | Body | `Integer` | 否 | 无 | 优先级(越大越优先) |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1,
  "ruleName": "淘宝默认80-50-30-20规则",
  "platformCode": "taobao",
  "memberLevelId": 1,
  "platformShareRate": 0.2,
  "selfRebateRate": 0.5,
  "parentRebateRate": 0.3,
  "grandparentRebateRate": 0.2,
  "partnerSpreadRate": 0.0,
  "attributionPriority": 2,
  "autoLockInviterOnFirstOrder": 1,
  "freezeDays": 15,
  "status": 1,
  "priority": 10
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：多级分账规则支持角色：`SELF`(自购)、`PARENT_L1`(一级推广)、`GRANDPARENT_L2`(二级推广)、`PARTNER`(合伙人级差)、`PLATFORM`(平台留存)。

#### 1.4.9.2 更新分账规则

- **接口名称与用途**：更新分账规则
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/split-rule/update`
- **源码定位**：`CpsSplitRuleController#updateSplitRule`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/split/CpsSplitRuleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:split-rule:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 规则编号 |
| `ruleName` | Body | `String` | 是 | @NotBlank(规则名称不能为空) | 规则名称 |
| `platformCode` | Body | `String` | 否 | 无 | 适用电商平台(NULL表示全平台) |
| `memberLevelId` | Body | `Long` | 否 | 无 | 适用会员等级(NULL表示全等级) |
| `platformShareRate` | Body | `BigDecimal` | 是 | @NotNull(平台留存比例不能为空), @DecimalMin(value = "0.0000", message = "平台留存比例不能小于0"), @DecimalMax(value = "1.0000", message = "平台留存比例不能大于1") | 平台技术服务费留存比例(0.00-1.00) |
| `selfRebateRate` | Body | `BigDecimal` | 是 | @NotNull(自购返利比例不能为空), @DecimalMin(value = "0.0000", message = "自购返利比例不能小于0"), @DecimalMax(value = "1.0000", message = "自购返利比例不能大于1") | 自购返利比例(0.00-1.00) |
| `parentRebateRate` | Body | `BigDecimal` | 是 | @NotNull(一级推荐人提成比例不能为空), @DecimalMin(value = "0.0000", message = "一级推荐人提成比例不能小于0"), @DecimalMax(value = "1.0000", message = "一级推荐人提成比例不能大于1") | 一级直接推荐人提成比例(0.00-1.00) |
| `grandparentRebateRate` | Body | `BigDecimal` | 是 | @NotNull(二级推荐人提成比例不能为空), @DecimalMin(value = "0.0000", message = "二级推荐人提成比例不能小于0"), @DecimalMax(value = "1.0000", message = "二级推荐人提成比例不能大于1") | 二级间接推荐人提成比例(0.00-1.00) |
| `partnerSpreadRate` | Body | `BigDecimal` | 否 | 无 | 合伙人/团队级差预留比例 |
| `attributionPriority` | Body | `Integer` | 否 | 无 | 归属冲突优先级: 1关系链优先 2转链推广者优先 |
| `autoLockInviterOnFirstOrder` | Body | `Integer` | 否 | 无 | 无上级新客首单是否自动锁粉: 0否 1是 |
| `freezeDays` | Body | `Integer` | 否 | 无 | 提成分账冻结天数(天) |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空) | 状态: 0停用 1启用 |
| `priority` | Body | `Integer` | 否 | 无 | 优先级(越大越优先) |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1,
  "ruleName": "淘宝默认80-50-30-20规则",
  "platformCode": "taobao",
  "memberLevelId": 1,
  "platformShareRate": 0.2,
  "selfRebateRate": 0.5,
  "parentRebateRate": 0.3,
  "grandparentRebateRate": 0.2,
  "partnerSpreadRate": 0.0,
  "attributionPriority": 2,
  "autoLockInviterOnFirstOrder": 1,
  "freezeDays": 15,
  "status": 1,
  "priority": 10
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：多级分账规则支持角色：`SELF`(自购)、`PARENT_L1`(一级推广)、`GRANDPARENT_L2`(二级推广)、`PARTNER`(合伙人级差)、`PLATFORM`(平台留存)。

#### 1.4.9.3 删除分账规则

- **接口名称与用途**：删除分账规则
- **HTTP 方法与完整路径**：`DELETE /admin-api/cps/split-rule/delete`
- **源码定位**：`CpsSplitRuleController#deleteSplitRule`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/split/CpsSplitRuleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:split-rule:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 规则编号 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/cps/split-rule/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：多级分账规则支持角色：`SELF`(自购)、`PARENT_L1`(一级推广)、`GRANDPARENT_L2`(二级推广)、`PARTNER`(合伙人级差)、`PLATFORM`(平台留存)。

#### 1.4.9.4 获得分账规则详情

- **接口名称与用途**：获得分账规则详情
- **HTTP 方法与完整路径**：`GET /admin-api/cps/split-rule/get`
- **源码定位**：`CpsSplitRuleController#getSplitRule`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/split/CpsSplitRuleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:split-rule:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 规则编号 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsSplitRuleRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsSplitRuleRespVO` | 返回对象 |
| `data.id` | `Long` | 规则编号 |
| `data.ruleName` | `String` | 规则名称 |
| `data.platformCode` | `String` | 适用电商平台 |
| `data.memberLevelId` | `Long` | 适用会员等级 |
| `data.platformShareRate` | `BigDecimal` | 平台留存技术服务费比例 |
| `data.selfRebateRate` | `BigDecimal` | 自购返利比例 |
| `data.parentRebateRate` | `BigDecimal` | 一级推荐人提成比例 |
| `data.grandparentRebateRate` | `BigDecimal` | 二级推荐人提成比例 |
| `data.partnerSpreadRate` | `BigDecimal` | 合伙人团队级差比例 |
| `data.attributionPriority` | `Integer` | 归属冲突优先级: 1关系链优先 2转链推广者优先 |
| `data.autoLockInviterOnFirstOrder` | `Integer` | 无上级新客首单是否自动锁粉: 0否 1是 |
| `data.freezeDays` | `Integer` | 提成分账冻结天数(天) |
| `data.status` | `Integer` | 状态: 0停用 1启用 |
| `data.priority` | `Integer` | 优先级 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/split-rule/get?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1,
    "ruleName": "淘宝默认80-50-30-20规则",
    "platformCode": "taobao",
    "memberLevelId": 1,
    "platformShareRate": 0.2,
    "selfRebateRate": 0.5,
    "parentRebateRate": 0.3,
    "grandparentRebateRate": 0.2,
    "partnerSpreadRate": 0.0,
    "attributionPriority": 2,
    "autoLockInviterOnFirstOrder": 1,
    "freezeDays": 15,
    "status": 1,
    "priority": 10,
    "createTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：多级分账规则支持角色：`SELF`(自购)、`PARENT_L1`(一级推广)、`GRANDPARENT_L2`(二级推广)、`PARTNER`(合伙人级差)、`PLATFORM`(平台留存)。

#### 1.4.9.5 获得分账规则分页

- **接口名称与用途**：获得分账规则分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/split-rule/page`
- **源码定位**：`CpsSplitRuleController#getSplitRulePage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/split/CpsSplitRuleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:split-rule:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `ruleName` | Query | `String` | 否 | 无 | 规则名称(模糊) |
| `platformCode` | Query | `String` | 否 | 无 | 电商平台 |
| `status` | Query | `Integer` | 否 | 无 | 状态: 0停用 1启用 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsSplitRuleRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsSplitRuleRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 规则编号 |
| `data.list[].ruleName` | `String` | 规则名称 |
| `data.list[].platformCode` | `String` | 适用电商平台 |
| `data.list[].memberLevelId` | `Long` | 适用会员等级 |
| `data.list[].platformShareRate` | `BigDecimal` | 平台留存技术服务费比例 |
| `data.list[].selfRebateRate` | `BigDecimal` | 自购返利比例 |
| `data.list[].parentRebateRate` | `BigDecimal` | 一级推荐人提成比例 |
| `data.list[].grandparentRebateRate` | `BigDecimal` | 二级推荐人提成比例 |
| `data.list[].partnerSpreadRate` | `BigDecimal` | 合伙人团队级差比例 |
| `data.list[].attributionPriority` | `Integer` | 归属冲突优先级: 1关系链优先 2转链推广者优先 |
| `data.list[].autoLockInviterOnFirstOrder` | `Integer` | 无上级新客首单是否自动锁粉: 0否 1是 |
| `data.list[].freezeDays` | `Integer` | 提成分账冻结天数(天) |
| `data.list[].status` | `Integer` | 状态: 0停用 1启用 |
| `data.list[].priority` | `Integer` | 优先级 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/split-rule/page?pageNo=1&pageSize=10&ruleName=淘宝&platformCode=taobao&status=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1,
        "ruleName": "淘宝默认80-50-30-20规则",
        "platformCode": "taobao",
        "memberLevelId": 1,
        "platformShareRate": 0.2,
        "selfRebateRate": 0.5,
        "parentRebateRate": 0.3,
        "grandparentRebateRate": 0.2,
        "partnerSpreadRate": 0.0,
        "attributionPriority": 2,
        "autoLockInviterOnFirstOrder": 1,
        "freezeDays": 15,
        "status": 1,
        "priority": 10,
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：多级分账规则支持角色：`SELF`(自购)、`PARENT_L1`(一级推广)、`GRANDPARENT_L2`(二级推广)、`PARTNER`(合伙人级差)、`PLATFORM`(平台留存)。

### 1.4.10 CpsRiskRuleController（管理后台 - CPS风控规则）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/risk/CpsRiskRuleController.java` ｜ 接口数：**4**

#### 1.4.10.1 创建风控规则

- **接口名称与用途**：创建风控规则
- **HTTP 方法与完整路径**：`POST /admin-api/cps/risk/rule/create`
- **源码定位**：`CpsRiskRuleController#createRule`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/risk/CpsRiskRuleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:risk-rule:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键ID（修改时必填） |
| `ruleType` | Body | `String` | 是 | @NotBlank(规则类型不能为空) | 规则类型（rate_limit:频率限制 blacklist:黑名单） |
| `targetType` | Body | `String` | 是 | @NotBlank(目标类型不能为空) | 目标类型（member:会员 ip:IP） |
| `targetValue` | Body | `String` | 否 | 无 | 目标值（blacklist类型：会员ID或IP地址；rate_limit类型留空表示全量限制） |
| `limitCount` | Body | `Integer` | 否 | @Min(value = 1, message = "限制次数至少为1次") | 限制次数（rate_limit类型：每日最大转链次数） |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空) | 状态（0禁用 1启用） |
| `remark` | Body | `String` | 否 | 无 | 备注 |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1,
  "ruleType": "rate_limit",
  "targetType": "member",
  "targetValue": "12345",
  "limitCount": 100,
  "status": 1,
  "remark": "每日转链次数默认上限"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：风控规则支持频率限制（`rate_limit`）和黑名单（`blacklist`），命中拦截时返回 `1100012001`。

#### 1.4.10.2 更新风控规则

- **接口名称与用途**：更新风控规则
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/risk/rule/update`
- **源码定位**：`CpsRiskRuleController#updateRule`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/risk/CpsRiskRuleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:risk-rule:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键ID（修改时必填） |
| `ruleType` | Body | `String` | 是 | @NotBlank(规则类型不能为空) | 规则类型（rate_limit:频率限制 blacklist:黑名单） |
| `targetType` | Body | `String` | 是 | @NotBlank(目标类型不能为空) | 目标类型（member:会员 ip:IP） |
| `targetValue` | Body | `String` | 否 | 无 | 目标值（blacklist类型：会员ID或IP地址；rate_limit类型留空表示全量限制） |
| `limitCount` | Body | `Integer` | 否 | @Min(value = 1, message = "限制次数至少为1次") | 限制次数（rate_limit类型：每日最大转链次数） |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空) | 状态（0禁用 1启用） |
| `remark` | Body | `String` | 否 | 无 | 备注 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1,
  "ruleType": "rate_limit",
  "targetType": "member",
  "targetValue": "12345",
  "limitCount": 100,
  "status": 1,
  "remark": "每日转链次数默认上限"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：风控规则支持频率限制（`rate_limit`）和黑名单（`blacklist`），命中拦截时返回 `1100012001`。

#### 1.4.10.3 删除风控规则

- **接口名称与用途**：删除风控规则
- **HTTP 方法与完整路径**：`DELETE /admin-api/cps/risk/rule/delete`
- **源码定位**：`CpsRiskRuleController#deleteRule`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/risk/CpsRiskRuleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:risk-rule:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 规则ID |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/cps/risk/rule/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：风控规则支持频率限制（`rate_limit`）和黑名单（`blacklist`），命中拦截时返回 `1100012001`。

#### 1.4.10.4 获取风控规则分页

- **接口名称与用途**：获取风控规则分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/risk/rule/page`
- **源码定位**：`CpsRiskRuleController#getRulePage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/risk/CpsRiskRuleController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:risk-rule:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `ruleType` | Query | `String` | 否 | 无 | 规则类型（rate_limit:频率限制 blacklist:黑名单） |
| `status` | Query | `Integer` | 否 | 无 | 状态（0禁用 1启用） |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsRiskRuleRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsRiskRuleRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键ID |
| `data.list[].ruleType` | `String` | 规则类型（rate_limit:频率限制 blacklist:黑名单） |
| `data.list[].targetType` | `String` | 目标类型（member:会员 ip:IP） |
| `data.list[].targetValue` | `String` | 目标值（blacklist类型：会员ID或IP地址） |
| `data.list[].limitCount` | `Integer` | 限制次数（rate_limit类型） |
| `data.list[].status` | `Integer` | 状态（0禁用 1启用） |
| `data.list[].remark` | `String` | 备注 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/risk/rule/page?pageNo=1&pageSize=10&ruleType=rate_limit&status=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1,
        "ruleType": "rate_limit",
        "targetType": "member",
        "targetValue": "12345",
        "limitCount": 100,
        "status": 1,
        "remark": "每日转链次数默认上限",
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：风控规则支持频率限制（`rate_limit`）和黑名单（`blacklist`），命中拦截时返回 `1100012001`。

## 1.5 推广员与统计（推广员管理 / 统计报表）

### 1.5.1 CpsAdminPromoterController（管理后台 - CPS 推广员与分销关系）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/promoter/CpsAdminPromoterController.java` ｜ 接口数：**3**

#### 1.5.1.1 获得推广员关系分页列表

- **接口名称与用途**：获得推广员关系分页列表
- **HTTP 方法与完整路径**：`GET /admin-api/cps/promoter/page`
- **源码定位**：`CpsAdminPromoterController#getPromoterPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/promoter/CpsAdminPromoterController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:promoter:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `memberId` | Query | `Long` | 否 | 无 | 会员编号 |
| `inviteCode` | Query | `String` | 否 | 无 | 邀请码 |
| `promoterLevel` | Query | `Integer` | 否 | 无 | 推广员层级: 0普通会员 1初级团长 2中级合伙人 3高级合伙人 |
| `promoterStatus` | Query | `Integer` | 否 | 无 | 分销资格状态: 0停用 1正常 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsAdminPromoterRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsAdminPromoterRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键ID |
| `data.list[].memberId` | `Long` | 会员ID |
| `data.list[].nickname` | `String` | 会员昵称 |
| `data.list[].mobile` | `String` | 会员手机号 |
| `data.list[].inviteCode` | `String` | 专属邀请码 |
| `data.list[].parentMemberId` | `Long` | 一级直接推荐人会员ID |
| `data.list[].parentNickname` | `String` | 一级直接推荐人昵称 |
| `data.list[].grandparentMemberId` | `Long` | 二级间接推荐人会员ID |
| `data.list[].promoterLevel` | `Integer` | 推广员层级: 0普通会员 1初级团长 2中级合伙人 3高级合伙人 |
| `data.list[].promoterStatus` | `Integer` | 分销状态: 0停用 1正常 |
| `data.list[].teamCountL1` | `Integer` | 直推团队人数 |
| `data.list[].teamCountL2` | `Integer` | 间推团队人数 |
| `data.list[].teamOrderCount` | `Integer` | 团队总出单数 |
| `data.list[].totalRebateCent` | `Long` | 累计自购返利(分) |
| `data.list[].totalRebateYuan` | `BigDecimal` | 累计自购返利(元) |
| `data.list[].totalSplitCent` | `Long` | 累计推广提成(分) |
| `data.list[].totalSplitYuan` | `BigDecimal` | 累计推广提成(元) |
| `data.list[].bindTime` | `LocalDateTime` | 绑定上级时间 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/promoter/page?pageNo=1&pageSize=10&memberId=100&inviteCode=CP8866&promoterLevel=1&promoterStatus=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1,
        "memberId": 100,
        "nickname": "张三",
        "mobile": "13800000000",
        "inviteCode": "CP8866",
        "parentMemberId": 90,
        "parentNickname": "李四",
        "grandparentMemberId": 80,
        "promoterLevel": 1,
        "promoterStatus": 1,
        "teamCountL1": 10,
        "teamCountL2": 25,
        "teamOrderCount": 58,
        "totalRebateCent": 3000,
        "totalRebateYuan": 30.0,
        "totalSplitCent": 12000,
        "totalSplitYuan": 120.0,
        "bindTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.5.1.2 管理员人工换绑/解绑上级推荐人

- **接口名称与用途**：管理员人工换绑/解绑上级推荐人
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/promoter/rebind`
- **源码定位**：`CpsAdminPromoterController#rebindInviter`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/promoter/CpsAdminPromoterController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:promoter:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `memberId` | Body | `Long` | 是 | @NotNull(会员ID不能为空) | 会员ID |
| `newParentMemberId` | Body | `Long` | 否 | 无 | 新的一级推荐人会员ID(传null表示解绑为无上级) |
| `reason` | Body | `String` | 否 | 无 | 换绑操作原因备注 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "memberId": 100,
  "newParentMemberId": 105,
  "reason": "用户申请手工绑定推广人"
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

#### 1.5.1.3 修改推广员等级与分销资格状态

- **接口名称与用途**：修改推广员等级与分销资格状态
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/promoter/update-status`
- **源码定位**：`CpsAdminPromoterController#updatePromoterStatus`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/promoter/CpsAdminPromoterController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:promoter:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `memberId` | Body | `Long` | 是 | @NotNull(会员ID不能为空) | 会员ID |
| `promoterLevel` | Body | `Integer` | 否 | 无 | 推广员层级: 0普通会员 1初级团长 2中级合伙人 3高级合伙人 |
| `promoterStatus` | Body | `Integer` | 否 | 无 | 分销状态: 0停用 1正常 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "memberId": 100,
  "promoterLevel": 1,
  "promoterStatus": 1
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

### 1.5.2 CpsStatisticsController（管理后台 - CPS数据统计）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/statistics/CpsStatisticsController.java` ｜ 接口数：**3**

#### 1.5.2.1 运营数据看板

- **接口名称与用途**：运营数据看板
- **HTTP 方法与完整路径**：`GET /admin-api/cps/statistics/dashboard`
- **源码定位**：`CpsStatisticsController#getDashboard`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/statistics/CpsStatisticsController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:statistics:query')")`
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<CpsDashboardRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsDashboardRespVO` | 返回对象 |
| `data.todayOrderCount` | `Integer` | 今日订单数 |
| `data.todayCommission` | `BigDecimal` | 今日佣金（元） |
| `data.todayRebate` | `BigDecimal` | 今日返利（元） |
| `data.todayProfit` | `BigDecimal` | 今日利润（元） |
| `data.todayActiveMembers` | `Integer` | 今日活跃会员数 |
| `data.activeMemberCount` | `Integer` | 累计活跃会员数（至少有一笔已归因订单的去重会员） |
| `data.yesterdayOrderCount` | `Integer` | 昨日订单数 |
| `data.yesterdayCommission` | `BigDecimal` | 昨日佣金（元） |
| `data.yesterdayRebate` | `BigDecimal` | 昨日返利（元） |
| `data.yesterdayProfit` | `BigDecimal` | 昨日利润（元） |
| `data.totalPendingCommission` | `BigDecimal` | 累计待结算佣金（元） |
| `data.totalSettledCommission` | `BigDecimal` | 累计已结算佣金（元） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/statistics/dashboard
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "todayOrderCount": 1,
    "todayCommission": 19.9,
    "todayRebate": 19.9,
    "todayProfit": 19.9,
    "todayActiveMembers": 1,
    "activeMemberCount": 1,
    "yesterdayOrderCount": 1,
    "yesterdayCommission": 19.9,
    "yesterdayRebate": 19.9,
    "yesterdayProfit": 19.9,
    "totalPendingCommission": 19.9,
    "totalSettledCommission": 19.9
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.5.2.2 趋势图表数据

- **接口名称与用途**：趋势图表数据
- **HTTP 方法与完整路径**：`GET /admin-api/cps/statistics/trend`
- **源码定位**：`CpsStatisticsController#getTrend`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/statistics/CpsStatisticsController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:statistics:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `startDate` | Query | `LocalDate` | 是 | 无 | 业务字段 `startDate` [待补充业务语义] |
| `endDate` | Query | `LocalDate` | 是 | 无 | 业务字段 `endDate` [待补充业务语义] |
| `platformCode` | Query | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`）；默认值 `total` |
- **响应体结构表**：统一响应包装 `CommonResult<CpsTrendRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsTrendRespVO` | 返回对象 |
| `data.dates` | `List<String>` | 日期列表（YYYY-MM-DD） |
| `data.orderCounts` | `List<Integer>` | 订单数序列 |
| `data.commissions` | `List<BigDecimal>` | 佣金序列（元） |
| `data.rebates` | `List<BigDecimal>` | 返利序列（元） |
| `data.profits` | `List<BigDecimal>` | 利润序列（元） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/statistics/trend?startDate=2026-12-01&endDate=2026-12-01&platformCode=taobao
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "dates": [
      "example"
    ],
    "orderCounts": [
      1
    ],
    "commissions": [
      19.9
    ],
    "rebates": [
      19.9
    ],
    "profits": [
      19.9
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.5.2.3 平台占比统计

- **接口名称与用途**：平台占比统计
- **HTTP 方法与完整路径**：`GET /admin-api/cps/statistics/platform-summary`
- **源码定位**：`CpsStatisticsController#getPlatformSummary`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/statistics/CpsStatisticsController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:statistics:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `startDate` | Query | `LocalDate` | 是 | 无 | 业务字段 `startDate` [待补充业务语义] |
| `endDate` | Query | `LocalDate` | 是 | 无 | 业务字段 `endDate` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<List<CpsPlatformSummaryVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpsPlatformSummaryVO>` | 返回列表 |
| `data[].platformCode` | `String` | 平台编码 |
| `data[].platformName` | `String` | 平台名称 |
| `data[].orderCount` | `Integer` | 订单数 |
| `data[].commissionAmount` | `BigDecimal` | 佣金（元） |
| `data[].rebateAmount` | `BigDecimal` | 返利（元） |
| `data[].profitAmount` | `BigDecimal` | 利润（元） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/statistics/platform-summary?startDate=2026-12-01&endDate=2026-12-01
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "platformCode": "taobao",
      "platformName": "taobao",
      "orderCount": 1,
      "commissionAmount": 19.9,
      "rebateAmount": 19.9,
      "profitAmount": 19.9
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

## 1.6 平台与渠道接入（平台配置 / 平台引导与连通性测试 / API 供应商 / 推广位 / 滴滴联盟 / Schema 版本）

### 1.6.1 CpsPlatformController（管理后台 - CPS平台配置）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/platform/CpsPlatformController.java` ｜ 接口数：**7**

#### 1.6.1.1 创建CPS平台配置

- **接口名称与用途**：创建CPS平台配置
- **HTTP 方法与完整路径**：`POST /admin-api/cps/platform/create`
- **源码定位**：`CpsPlatformController#createPlatform`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/platform/CpsPlatformController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键ID |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `platformName` | Body | `String` | 是 | @NotBlank(平台名称不能为空) | 平台名称 |
| `platformLogo` | Body | `String` | 否 | 无 | 平台Logo图片URL |
| `defaultAdzoneId` | Body | `String` | 否 | 无 | 默认推广位ID |
| `platformServiceRate` | Body | `BigDecimal` | 否 | 无 | 平台服务费率（百分比） |
| `sort` | Body | `Integer` | 否 | 无 | 排序权重 |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空) | 状态（0禁用 1启用） |
| `extraConfig` | Body | `String` | 否 | 无 | 扩展配置（JSON格式） |
| `remark` | Body | `String` | 否 | 无 | 备注 |
| `activeVendorCode` | Body | `String` | 否 | 无 | 当前激活的供应商编码 |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1,
  "platformCode": "taobao",
  "platformName": "淘宝联盟",
  "platformLogo": "https://xxx.com/logo.png",
  "defaultAdzoneId": "example",
  "platformServiceRate": 0.06,
  "sort": 0,
  "status": 1,
  "extraConfig": "example",
  "remark": "example",
  "activeVendorCode": "dataoke"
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

#### 1.6.1.2 更新CPS平台配置

- **接口名称与用途**：更新CPS平台配置
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/platform/update`
- **源码定位**：`CpsPlatformController#updatePlatform`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/platform/CpsPlatformController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键ID |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `platformName` | Body | `String` | 是 | @NotBlank(平台名称不能为空) | 平台名称 |
| `platformLogo` | Body | `String` | 否 | 无 | 平台Logo图片URL |
| `defaultAdzoneId` | Body | `String` | 否 | 无 | 默认推广位ID |
| `platformServiceRate` | Body | `BigDecimal` | 否 | 无 | 平台服务费率（百分比） |
| `sort` | Body | `Integer` | 否 | 无 | 排序权重 |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空) | 状态（0禁用 1启用） |
| `extraConfig` | Body | `String` | 否 | 无 | 扩展配置（JSON格式） |
| `remark` | Body | `String` | 否 | 无 | 备注 |
| `activeVendorCode` | Body | `String` | 否 | 无 | 当前激活的供应商编码 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1,
  "platformCode": "taobao",
  "platformName": "淘宝联盟",
  "platformLogo": "https://xxx.com/logo.png",
  "defaultAdzoneId": "example",
  "platformServiceRate": 0.06,
  "sort": 0,
  "status": 1,
  "extraConfig": "example",
  "remark": "example",
  "activeVendorCode": "dataoke"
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

#### 1.6.1.3 删除CPS平台配置

- **接口名称与用途**：删除CPS平台配置
- **HTTP 方法与完整路径**：`DELETE /admin-api/cps/platform/delete`
- **源码定位**：`CpsPlatformController#deletePlatform`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/platform/CpsPlatformController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform:delete')")`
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
DELETE /admin-api/cps/platform/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.6.1.4 获取CPS平台配置

- **接口名称与用途**：获取CPS平台配置
- **HTTP 方法与完整路径**：`GET /admin-api/cps/platform/get`
- **源码定位**：`CpsPlatformController#getPlatform`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/platform/CpsPlatformController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsPlatformRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsPlatformRespVO` | 返回对象 |
| `data.id` | `Long` | 主键ID |
| `data.platformCode` | `String` | 平台编码 |
| `data.platformName` | `String` | 平台名称 |
| `data.platformLogo` | `String` | 平台Logo图片URL |
| `data.defaultAdzoneId` | `String` | 默认推广位ID |
| `data.platformServiceRate` | `BigDecimal` | 平台服务费率（百分比） |
| `data.sort` | `Integer` | 排序权重 |
| `data.status` | `Integer` | 状态（0禁用 1启用） |
| `data.extraConfig` | `String` | 扩展配置（JSON格式） |
| `data.remark` | `String` | 备注 |
| `data.activeVendorCode` | `String` | 当前激活的供应商编码 |
| `data.supportedVendors` | `String` | 支持的供应商列表（逗号分隔） |
| `data.createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/platform/get?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1,
    "platformCode": "taobao",
    "platformName": "淘宝联盟",
    "platformLogo": "taobao",
    "defaultAdzoneId": "example",
    "platformServiceRate": 0.15,
    "sort": 1,
    "status": 1,
    "extraConfig": "example",
    "remark": "example",
    "activeVendorCode": "dataoke",
    "supportedVendors": "dataoke,haodanku",
    "createTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.6.1.5 获取CPS平台配置分页

- **接口名称与用途**：获取CPS平台配置分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/platform/page`
- **源码定位**：`CpsPlatformController#getPlatformPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/platform/CpsPlatformController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `platformName` | Query | `String` | 否 | 无 | 平台名称 |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `status` | Query | `Integer` | 否 | 无 | 状态 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsPlatformRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsPlatformRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键ID |
| `data.list[].platformCode` | `String` | 平台编码 |
| `data.list[].platformName` | `String` | 平台名称 |
| `data.list[].platformLogo` | `String` | 平台Logo图片URL |
| `data.list[].defaultAdzoneId` | `String` | 默认推广位ID |
| `data.list[].platformServiceRate` | `BigDecimal` | 平台服务费率（百分比） |
| `data.list[].sort` | `Integer` | 排序权重 |
| `data.list[].status` | `Integer` | 状态（0禁用 1启用） |
| `data.list[].extraConfig` | `String` | 扩展配置（JSON格式） |
| `data.list[].remark` | `String` | 备注 |
| `data.list[].activeVendorCode` | `String` | 当前激活的供应商编码 |
| `data.list[].supportedVendors` | `String` | 支持的供应商列表（逗号分隔） |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/platform/page?pageNo=1&pageSize=10&platformName=淘宝联盟&platformCode=taobao&status=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1,
        "platformCode": "taobao",
        "platformName": "淘宝联盟",
        "platformLogo": "taobao",
        "defaultAdzoneId": "example",
        "platformServiceRate": 0.15,
        "sort": 1,
        "status": 1,
        "extraConfig": "example",
        "remark": "example",
        "activeVendorCode": "dataoke",
        "supportedVendors": "dataoke,haodanku",
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.6.1.6 获取已启用的平台列表

- **接口名称与用途**：获取已启用的平台列表
- **HTTP 方法与完整路径**：`GET /admin-api/cps/platform/list-enabled`
- **源码定位**：`CpsPlatformController#getEnabledPlatformList`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/platform/CpsPlatformController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform:query')")`
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<CpsPlatformRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpsPlatformRespVO>` | 返回列表 |
| `data[].id` | `Long` | 主键ID |
| `data[].platformCode` | `String` | 平台编码 |
| `data[].platformName` | `String` | 平台名称 |
| `data[].platformLogo` | `String` | 平台Logo图片URL |
| `data[].defaultAdzoneId` | `String` | 默认推广位ID |
| `data[].platformServiceRate` | `BigDecimal` | 平台服务费率（百分比） |
| `data[].sort` | `Integer` | 排序权重 |
| `data[].status` | `Integer` | 状态（0禁用 1启用） |
| `data[].extraConfig` | `String` | 扩展配置（JSON格式） |
| `data[].remark` | `String` | 备注 |
| `data[].activeVendorCode` | `String` | 当前激活的供应商编码 |
| `data[].supportedVendors` | `String` | 支持的供应商列表（逗号分隔） |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/platform/list-enabled
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1,
      "platformCode": "taobao",
      "platformName": "淘宝联盟",
      "platformLogo": "taobao",
      "defaultAdzoneId": "example",
      "platformServiceRate": 0.15,
      "sort": 1,
      "status": 1,
      "extraConfig": "example",
      "remark": "example",
      "activeVendorCode": "dataoke",
      "supportedVendors": "dataoke,haodanku",
      "createTime": 1764576000000
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.6.1.7 测试 CPS 平台连接

- **接口名称与用途**：测试 CPS 平台连接
- **HTTP 方法与完整路径**：`GET /admin-api/cps/platform/test-connection`
- **源码定位**：`CpsPlatformController#testConnection`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/platform/CpsPlatformController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Query | `String` | 是 | 无 | 平台编码 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsPlatformConnectionTestRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsPlatformConnectionTestRespVO` | 返回对象 |
| `data.platformCode` | `String` | 平台编码 |
| `data.supported` | `Boolean` | 是否存在平台适配器 |
| `data.success` | `Boolean` | 连接测试是否成功 |
| `data.failureReason` | `String` | 失败原因 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/platform/test-connection?platformCode=taobao
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "platformCode": "taobao",
    "supported": true,
    "success": true,
    "failureReason": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

### 1.6.2 CpsPlatformOnboardingController（管理后台 - CPS平台配置中心）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/onboarding/CpsPlatformOnboardingController.java` ｜ 接口数：**13**

#### 1.6.2.1 获取平台配置中心聚合分页

- **接口名称与用途**：获取平台配置中心聚合分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/platform-onboarding/page`
- **源码定位**：`CpsPlatformOnboardingController#getPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/onboarding/CpsPlatformOnboardingController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform-onboarding:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `keyword` | Query | `String` | 否 | 无 | 业务字段 `keyword` [待补充业务语义] |
| `platformName` | Query | `String` | 否 | 无 | 业务字段 `platformName` [待补充业务语义] |
| `platformCode` | Query | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `status` | Query | `String` | 否 | 无 | ALL/INCOMPLETE/READY/ENABLED/FAILED |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsPlatformOnboardingPageRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsPlatformOnboardingPageRespVO>` | 当前页数据列表 |
| `data.list[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.list[].platformName` | `String` | 业务字段 `platformName` [待补充业务语义] |
| `data.list[].primaryVendorCode` | `String` | 业务字段 `primaryVendorCode` [待补充业务语义] |
| `data.list[].backupVendorCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.list[].runtimeDefaultAdzoneId` | `String` | 关联对象编号 `runtimeDefaultAdzoneId` [待补充业务语义] |
| `data.list[].defaultRebateRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.list[].completionPercent` | `Integer` | 业务字段 `completionPercent` [待补充业务语义] |
| `data.list[].missingItems` | `List<String>` | 业务字段 `missingItems` [待补充业务语义] |
| `data.list[].connectionStatus` | `String` | 业务字段 `connectionStatus` [待补充业务语义] |
| `data.list[].runtimeStatus` | `Integer` | 业务字段 `runtimeStatus` [待补充业务语义] |
| `data.list[].draftStatus` | `String` | 业务字段 `draftStatus` [待补充业务语义] |
| `data.list[].updateTime` | `LocalDateTime` | 更新时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/platform-onboarding/page?pageNo=1&pageSize=10&keyword=无线蓝牙耳机&platformName=taobao&platformCode=taobao&status=SUCCESS
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "platformCode": "taobao",
        "platformName": "taobao",
        "primaryVendorCode": "dataoke",
        "backupVendorCount": 1,
        "runtimeDefaultAdzoneId": "example",
        "defaultRebateRate": 0.15,
        "completionPercent": 1,
        "missingItems": [
          "example"
        ],
        "connectionStatus": "SUCCESS",
        "runtimeStatus": 1,
        "draftStatus": "SUCCESS",
        "updateTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：平台接入引导状态机：`DRAFT` -> `VALIDATING` -> `READY` / `FAILED` -> `PUBLISHED`；发布前要求连通性测试通过且草稿配置与已检测配置一致（否则报错 `1100017003`/`1100017005`），草稿更新受乐观锁版本校验（`1100017001`）。

#### 1.6.2.2 获取平台运行配置和草稿

- **接口名称与用途**：获取平台运行配置和草稿
- **HTTP 方法与完整路径**：`GET /admin-api/cps/platform-onboarding/get`
- **源码定位**：`CpsPlatformOnboardingController#get`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/onboarding/CpsPlatformOnboardingController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform-onboarding:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Query | `String` | 是 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
- **响应体结构表**：统一响应包装 `CommonResult<CpsPlatformOnboardingDetailRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsPlatformOnboardingDetailRespVO` | 返回对象 |
| `data.id` | `Long` | 草稿主键；未首次保存时为空 |
| `data.platformCode` | `String` | 平台编码 |
| `data.mode` | `String` | 接入模式：CREATE/RECONFIGURE |
| `data.draftVersion` | `Long` | 草稿版本；未首次保存时为空 |
| `data.configFingerprint` | `String` | 当前配置指纹 |
| `data.validatedFingerprint` | `String` | 最近通过检测的配置指纹 |
| `data.status` | `String` | 草稿状态 |
| `data.checkSummary` | `String` | 检测摘要 |
| `data.validatedAt` | `LocalDateTime` | 最近检测时间 |
| `data.publishedAt` | `LocalDateTime` | 最近发布时间 |
| `data.payload` | `CpsPlatformOnboardingPayloadRespVO` | 平台接入配置；敏感凭证只返回 configured 标记 |
| `data.payload.platform` | `CpsOnboardingPlatformRespVO` | 业务字段 `platform` [待补充业务语义] |
| `data.payload.platform.id` | `Long` | 主键编号 |
| `data.payload.platform.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.payload.platform.platformName` | `String` | 业务字段 `platformName` [待补充业务语义] |
| `data.payload.platform.platformLogo` | `String` | 业务字段 `platformLogo` [待补充业务语义] |
| `data.payload.platform.defaultAdzoneId` | `String` | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `data.payload.platform.platformServiceRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.payload.platform.sort` | `Integer` | 排序值 |
| `data.payload.platform.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.payload.platform.extraConfigConfigured` | `Boolean` | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `data.payload.platform.remark` | `String` | 备注说明 |
| `data.payload.platform.activeVendorCode` | `String` | 业务字段 `activeVendorCode` [待补充业务语义] |
| `data.payload.primaryVendorCode` | `String` | 业务字段 `primaryVendorCode` [待补充业务语义] |
| `data.payload.runtimeDefaultAdzoneId` | `String` | 关联对象编号 `runtimeDefaultAdzoneId` [待补充业务语义] |
| `data.payload.vendors` | `List<CpsOnboardingVendorRespVO>` | 业务字段 `vendors` [待补充业务语义] |
| `data.payload.vendors[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.payload.vendors[].vendorName` | `String` | 业务字段 `vendorName` [待补充业务语义] |
| `data.payload.vendors[].vendorType` | `String` | 业务字段 `vendorType` [待补充业务语义] |
| `data.payload.vendors[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.payload.vendors[].apiBaseUrl` | `String` | 业务字段 `apiBaseUrl` [待补充业务语义] |
| `data.payload.vendors[].appKeyConfigured` | `Boolean` | 业务字段 `appKeyConfigured` [待补充业务语义] |
| `data.payload.vendors[].appSecretConfigured` | `Boolean` | 业务字段 `appSecretConfigured` [待补充业务语义] |
| `data.payload.vendors[].authTokenConfigured` | `Boolean` | 业务字段 `authTokenConfigured` [待补充业务语义] |
| `data.payload.vendors[].defaultAdzoneId` | `String` | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `data.payload.vendors[].extraConfigConfigured` | `Boolean` | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `data.payload.vendors[].configuredFields` | `List<String>` | 业务字段 `configuredFields` [待补充业务语义]；默认 `List.of()` |
| `data.payload.vendors[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
| `data.payload.vendors[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.payload.vendors[].remark` | `String` | 备注说明 |
| `data.payload.adzones` | `List<CpsOnboardingAdzone>` | 业务字段 `adzones` [待补充业务语义] |
| `data.payload.adzones[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.payload.adzones[].adzoneId` | `String` | 关联对象编号 `adzoneId` [待补充业务语义] |
| `data.payload.adzones[].adzoneName` | `String` | 业务字段 `adzoneName` [待补充业务语义] |
| `data.payload.adzones[].adzoneType` | `String` | 业务字段 `adzoneType` [待补充业务语义] |
| `data.payload.adzones[].relationType` | `String` | 业务字段 `relationType` [待补充业务语义] |
| `data.payload.adzones[].relationId` | `Long` | 关联对象编号 `relationId` [待补充业务语义] |
| `data.payload.adzones[].externalRelationId` | `String` | 关联对象编号 `externalRelationId` [待补充业务语义] |
| `data.payload.adzones[].externalSpecialId` | `String` | 关联对象编号 `externalSpecialId` [待补充业务语义] |
| `data.payload.adzones[].isDefault` | `Integer` | 业务字段 `isDefault` [待补充业务语义] |
| `data.payload.adzones[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.payload.rebateRules` | `List<CpsOnboardingRebateRule>` | 业务字段 `rebateRules` [待补充业务语义] |
| `data.payload.rebateRules[].memberId` | `Long` | 会员编号 |
| `data.payload.rebateRules[].memberLevelId` | `Long` | 关联对象编号 `memberLevelId` [待补充业务语义] |
| `data.payload.rebateRules[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.payload.rebateRules[].rebateRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.payload.rebateRules[].minRebateAmount` | `BigDecimal` | 业务字段 `minRebateAmount` [待补充业务语义] |
| `data.payload.rebateRules[].maxRebateAmount` | `BigDecimal` | 业务字段 `maxRebateAmount` [待补充业务语义] |
| `data.payload.rebateRules[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.payload.rebateRules[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
| `data.runtimePayload` | `CpsPlatformOnboardingPayloadRespVO` | 已发布的运行配置 |
| `data.runtimePayload.platform` | `CpsOnboardingPlatformRespVO` | 业务字段 `platform` [待补充业务语义] |
| `data.runtimePayload.platform.id` | `Long` | 主键编号 |
| `data.runtimePayload.platform.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.runtimePayload.platform.platformName` | `String` | 业务字段 `platformName` [待补充业务语义] |
| `data.runtimePayload.platform.platformLogo` | `String` | 业务字段 `platformLogo` [待补充业务语义] |
| `data.runtimePayload.platform.defaultAdzoneId` | `String` | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `data.runtimePayload.platform.platformServiceRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.runtimePayload.platform.sort` | `Integer` | 排序值 |
| `data.runtimePayload.platform.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.runtimePayload.platform.extraConfigConfigured` | `Boolean` | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `data.runtimePayload.platform.remark` | `String` | 备注说明 |
| `data.runtimePayload.platform.activeVendorCode` | `String` | 业务字段 `activeVendorCode` [待补充业务语义] |
| `data.runtimePayload.primaryVendorCode` | `String` | 业务字段 `primaryVendorCode` [待补充业务语义] |
| `data.runtimePayload.runtimeDefaultAdzoneId` | `String` | 关联对象编号 `runtimeDefaultAdzoneId` [待补充业务语义] |
| `data.runtimePayload.vendors` | `List<CpsOnboardingVendorRespVO>` | 业务字段 `vendors` [待补充业务语义] |
| `data.runtimePayload.vendors[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.runtimePayload.vendors[].vendorName` | `String` | 业务字段 `vendorName` [待补充业务语义] |
| `data.runtimePayload.vendors[].vendorType` | `String` | 业务字段 `vendorType` [待补充业务语义] |
| `data.runtimePayload.vendors[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.runtimePayload.vendors[].apiBaseUrl` | `String` | 业务字段 `apiBaseUrl` [待补充业务语义] |
| `data.runtimePayload.vendors[].appKeyConfigured` | `Boolean` | 业务字段 `appKeyConfigured` [待补充业务语义] |
| `data.runtimePayload.vendors[].appSecretConfigured` | `Boolean` | 业务字段 `appSecretConfigured` [待补充业务语义] |
| `data.runtimePayload.vendors[].authTokenConfigured` | `Boolean` | 业务字段 `authTokenConfigured` [待补充业务语义] |
| `data.runtimePayload.vendors[].defaultAdzoneId` | `String` | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `data.runtimePayload.vendors[].extraConfigConfigured` | `Boolean` | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `data.runtimePayload.vendors[].configuredFields` | `List<String>` | 业务字段 `configuredFields` [待补充业务语义]；默认 `List.of()` |
| `data.runtimePayload.vendors[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
| `data.runtimePayload.vendors[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.runtimePayload.vendors[].remark` | `String` | 备注说明 |
| `data.runtimePayload.adzones` | `List<CpsOnboardingAdzone>` | 业务字段 `adzones` [待补充业务语义] |
| `data.runtimePayload.adzones[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.runtimePayload.adzones[].adzoneId` | `String` | 关联对象编号 `adzoneId` [待补充业务语义] |
| `data.runtimePayload.adzones[].adzoneName` | `String` | 业务字段 `adzoneName` [待补充业务语义] |
| `data.runtimePayload.adzones[].adzoneType` | `String` | 业务字段 `adzoneType` [待补充业务语义] |
| `data.runtimePayload.adzones[].relationType` | `String` | 业务字段 `relationType` [待补充业务语义] |
| `data.runtimePayload.adzones[].relationId` | `Long` | 关联对象编号 `relationId` [待补充业务语义] |
| `data.runtimePayload.adzones[].externalRelationId` | `String` | 关联对象编号 `externalRelationId` [待补充业务语义] |
| `data.runtimePayload.adzones[].externalSpecialId` | `String` | 关联对象编号 `externalSpecialId` [待补充业务语义] |
| `data.runtimePayload.adzones[].isDefault` | `Integer` | 业务字段 `isDefault` [待补充业务语义] |
| `data.runtimePayload.adzones[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.runtimePayload.rebateRules` | `List<CpsOnboardingRebateRule>` | 业务字段 `rebateRules` [待补充业务语义] |
| `data.runtimePayload.rebateRules[].memberId` | `Long` | 会员编号 |
| `data.runtimePayload.rebateRules[].memberLevelId` | `Long` | 关联对象编号 `memberLevelId` [待补充业务语义] |
| `data.runtimePayload.rebateRules[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.runtimePayload.rebateRules[].rebateRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.runtimePayload.rebateRules[].minRebateAmount` | `BigDecimal` | 业务字段 `minRebateAmount` [待补充业务语义] |
| `data.runtimePayload.rebateRules[].maxRebateAmount` | `BigDecimal` | 业务字段 `maxRebateAmount` [待补充业务语义] |
| `data.runtimePayload.rebateRules[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.runtimePayload.rebateRules[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
| `data.draftPayload` | `CpsPlatformOnboardingPayloadRespVO` | 当前草稿配置 |
| `data.draftPayload.platform` | `CpsOnboardingPlatformRespVO` | 业务字段 `platform` [待补充业务语义] |
| `data.draftPayload.platform.id` | `Long` | 主键编号 |
| `data.draftPayload.platform.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.draftPayload.platform.platformName` | `String` | 业务字段 `platformName` [待补充业务语义] |
| `data.draftPayload.platform.platformLogo` | `String` | 业务字段 `platformLogo` [待补充业务语义] |
| `data.draftPayload.platform.defaultAdzoneId` | `String` | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `data.draftPayload.platform.platformServiceRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.draftPayload.platform.sort` | `Integer` | 排序值 |
| `data.draftPayload.platform.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.draftPayload.platform.extraConfigConfigured` | `Boolean` | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `data.draftPayload.platform.remark` | `String` | 备注说明 |
| `data.draftPayload.platform.activeVendorCode` | `String` | 业务字段 `activeVendorCode` [待补充业务语义] |
| `data.draftPayload.primaryVendorCode` | `String` | 业务字段 `primaryVendorCode` [待补充业务语义] |
| `data.draftPayload.runtimeDefaultAdzoneId` | `String` | 关联对象编号 `runtimeDefaultAdzoneId` [待补充业务语义] |
| `data.draftPayload.vendors` | `List<CpsOnboardingVendorRespVO>` | 业务字段 `vendors` [待补充业务语义] |
| `data.draftPayload.vendors[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.draftPayload.vendors[].vendorName` | `String` | 业务字段 `vendorName` [待补充业务语义] |
| `data.draftPayload.vendors[].vendorType` | `String` | 业务字段 `vendorType` [待补充业务语义] |
| `data.draftPayload.vendors[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.draftPayload.vendors[].apiBaseUrl` | `String` | 业务字段 `apiBaseUrl` [待补充业务语义] |
| `data.draftPayload.vendors[].appKeyConfigured` | `Boolean` | 业务字段 `appKeyConfigured` [待补充业务语义] |
| `data.draftPayload.vendors[].appSecretConfigured` | `Boolean` | 业务字段 `appSecretConfigured` [待补充业务语义] |
| `data.draftPayload.vendors[].authTokenConfigured` | `Boolean` | 业务字段 `authTokenConfigured` [待补充业务语义] |
| `data.draftPayload.vendors[].defaultAdzoneId` | `String` | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `data.draftPayload.vendors[].extraConfigConfigured` | `Boolean` | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `data.draftPayload.vendors[].configuredFields` | `List<String>` | 业务字段 `configuredFields` [待补充业务语义]；默认 `List.of()` |
| `data.draftPayload.vendors[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
| `data.draftPayload.vendors[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.draftPayload.vendors[].remark` | `String` | 备注说明 |
| `data.draftPayload.adzones` | `List<CpsOnboardingAdzone>` | 业务字段 `adzones` [待补充业务语义] |
| `data.draftPayload.adzones[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.draftPayload.adzones[].adzoneId` | `String` | 关联对象编号 `adzoneId` [待补充业务语义] |
| `data.draftPayload.adzones[].adzoneName` | `String` | 业务字段 `adzoneName` [待补充业务语义] |
| `data.draftPayload.adzones[].adzoneType` | `String` | 业务字段 `adzoneType` [待补充业务语义] |
| `data.draftPayload.adzones[].relationType` | `String` | 业务字段 `relationType` [待补充业务语义] |
| `data.draftPayload.adzones[].relationId` | `Long` | 关联对象编号 `relationId` [待补充业务语义] |
| `data.draftPayload.adzones[].externalRelationId` | `String` | 关联对象编号 `externalRelationId` [待补充业务语义] |
| `data.draftPayload.adzones[].externalSpecialId` | `String` | 关联对象编号 `externalSpecialId` [待补充业务语义] |
| `data.draftPayload.adzones[].isDefault` | `Integer` | 业务字段 `isDefault` [待补充业务语义] |
| `data.draftPayload.adzones[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.draftPayload.rebateRules` | `List<CpsOnboardingRebateRule>` | 业务字段 `rebateRules` [待补充业务语义] |
| `data.draftPayload.rebateRules[].memberId` | `Long` | 会员编号 |
| `data.draftPayload.rebateRules[].memberLevelId` | `Long` | 关联对象编号 `memberLevelId` [待补充业务语义] |
| `data.draftPayload.rebateRules[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.draftPayload.rebateRules[].rebateRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.draftPayload.rebateRules[].minRebateAmount` | `BigDecimal` | 业务字段 `minRebateAmount` [待补充业务语义] |
| `data.draftPayload.rebateRules[].maxRebateAmount` | `BigDecimal` | 业务字段 `maxRebateAmount` [待补充业务语义] |
| `data.draftPayload.rebateRules[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.draftPayload.rebateRules[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/platform-onboarding/get?platformCode=taobao
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1001,
    "platformCode": "taobao",
    "mode": "example",
    "draftVersion": 100,
    "configFingerprint": "example",
    "validatedFingerprint": "example",
    "status": "SUCCESS",
    "checkSummary": "example",
    "validatedAt": 1764576000000,
    "publishedAt": 1764576000000,
    "payload": {
      "platform": {
        "id": 1001,
        "platformCode": "taobao",
        "platformName": "taobao",
        "platformLogo": "taobao",
        "defaultAdzoneId": "example",
        "platformServiceRate": 0.15,
        "sort": 1,
        "status": 1,
        "extraConfigConfigured": true,
        "remark": "example",
        "activeVendorCode": "dataoke"
      },
      "primaryVendorCode": "dataoke",
      "runtimeDefaultAdzoneId": "example",
      "vendors": [
        {
          "vendorCode": "dataoke",
          "vendorName": "dataoke",
          "vendorType": "dataoke",
          "platformCode": "taobao",
          "apiBaseUrl": "https://s.click.taobao.com/demo123",
          "appKeyConfigured": true,
          "appSecretConfigured": true,
          "authTokenConfigured": true,
          "defaultAdzoneId": "example",
          "extraConfigConfigured": true,
          "configuredFields": [],
          "priority": 1,
          "status": 1,
          "remark": "example"
        }
      ],
      "adzones": [
        {
          "platformCode": "taobao",
          "adzoneId": "example",
          "adzoneName": "示例名称",
          "adzoneType": "example",
          "relationType": "example",
          "relationId": 1001,
          "externalRelationId": "example",
          "externalSpecialId": "example",
          "isDefault": 1,
          "status": 1
        }
      ],
      "rebateRules": [
        {
          "memberId": 1001,
          "memberLevelId": 1001,
          "platformCode": "taobao",
          "rebateRate": 0.15,
          "minRebateAmount": 19.9,
          "maxRebateAmount": 19.9,
          "status": 1,
          "priority": 1
        }
      ]
    },
    "runtimePayload": {
      "platform": {
        "id": 1001,
        "platformCode": "taobao",
        "platformName": "taobao",
        "platformLogo": "taobao",
        "defaultAdzoneId": "example",
        "platformServiceRate": 0.15,
        "sort": 1,
        "status": 1,
        "extraConfigConfigured": true,
        "remark": "example",
        "activeVendorCode": "dataoke"
      },
      "primaryVendorCode": "dataoke",
      "runtimeDefaultAdzoneId": "example",
      "vendors": [
        {
          "vendorCode": "dataoke",
          "vendorName": "dataoke",
          "vendorType": "dataoke",
          "platformCode": "taobao",
          "apiBaseUrl": "https://s.click.taobao.com/demo123",
          "appKeyConfigured": true,
          "appSecretConfigured": true,
          "authTokenConfigured": true,
          "defaultAdzoneId": "example",
          "extraConfigConfigured": true,
          "configuredFields": [],
          "priority": 1,
          "status": 1,
          "remark": "example"
        }
      ],
      "adzones": [
        {
          "platformCode": "taobao",
          "adzoneId": "example",
          "adzoneName": "示例名称",
          "adzoneType": "example",
          "relationType": "example",
          "relationId": 1001,
          "externalRelationId": "example",
          "externalSpecialId": "example",
          "isDefault": 1,
          "status": 1
        }
      ],
      "rebateRules": [
        {
          "memberId": 1001,
          "memberLevelId": 1001,
          "platformCode": "taobao",
          "rebateRate": 0.15,
          "minRebateAmount": 19.9,
          "maxRebateAmount": 19.9,
          "status": 1,
          "priority": 1
        }
      ]
    },
    "draftPayload": {
      "platform": {
        "id": 1001,
        "platformCode": "taobao",
        "platformName": "taobao",
        "platformLogo": "taobao",
        "defaultAdzoneId": "example",
        "platformServiceRate": 0.15,
        "sort": 1,
        "status": 1,
        "extraConfigConfigured": true,
        "remark": "example",
        "activeVendorCode": "dataoke"
      },
      "primaryVendorCode": "dataoke",
      "runtimeDefaultAdzoneId": "example",
      "vendors": [
        {
          "vendorCode": "dataoke",
          "vendorName": "dataoke",
          "vendorType": "dataoke",
          "platformCode": "taobao",
          "apiBaseUrl": "https://s.click.taobao.com/demo123",
          "appKeyConfigured": true,
          "appSecretConfigured": true,
          "authTokenConfigured": true,
          "defaultAdzoneId": "example",
          "extraConfigConfigured": true,
          "configuredFields": [],
          "priority": 1,
          "status": 1,
          "remark": "example"
        }
      ],
      "adzones": [
        {
          "platformCode": "taobao",
          "adzoneId": "example",
          "adzoneName": "示例名称",
          "adzoneType": "example",
          "relationType": "example",
          "relationId": 1001,
          "externalRelationId": "example",
          "externalSpecialId": "example",
          "isDefault": 1,
          "status": 1
        }
      ],
      "rebateRules": [
        {
          "memberId": 1001,
          "memberLevelId": 1001,
          "platformCode": "taobao",
          "rebateRate": 0.15,
          "minRebateAmount": 19.9,
          "maxRebateAmount": 19.9,
          "status": 1,
          "priority": 1
        }
      ]
    }
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：平台接入引导状态机：`DRAFT` -> `VALIDATING` -> `READY` / `FAILED` -> `PUBLISHED`；发布前要求连通性测试通过且草稿配置与已检测配置一致（否则报错 `1100017003`/`1100017005`），草稿更新受乐观锁版本校验（`1100017001`）。

#### 1.6.2.3 创建或更新平台接入草稿

- **接口名称与用途**：创建或更新平台接入草稿
- **HTTP 方法与完整路径**：`POST /admin-api/cps/platform-onboarding/draft`
- **源码定位**：`CpsPlatformOnboardingController#saveDraft`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/onboarding/CpsPlatformOnboardingController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission(#request.draftVersion == null ? 'cps:platform-onboarding:create' : 'cps:platform-onboarding:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `draftVersion` | Body | `Long` | 否 | 无 | 当前草稿版本；首次保存不传 |
| `payload` | Body | `CpsPlatformOnboardingPayload` | 是 | @NotNull(平台接入配置不能为空), @Valid | 待保存的平台接入配置 |
| `payload.platform` | Body | `CpsPlatformSaveReqVO` | 否 | 无 | 业务字段 `platform` [待补充业务语义] |
| `payload.platform.id` | Body | `Long` | 否 | 无 | 主键ID |
| `payload.platform.platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `payload.platform.platformName` | Body | `String` | 是 | @NotBlank(平台名称不能为空) | 平台名称 |
| `payload.platform.platformLogo` | Body | `String` | 否 | 无 | 平台Logo图片URL |
| `payload.platform.defaultAdzoneId` | Body | `String` | 否 | 无 | 默认推广位ID |
| `payload.platform.platformServiceRate` | Body | `BigDecimal` | 否 | 无 | 平台服务费率（百分比） |
| `payload.platform.sort` | Body | `Integer` | 否 | 无 | 排序权重 |
| `payload.platform.status` | Body | `Integer` | 是 | @NotNull(状态不能为空) | 状态（0禁用 1启用） |
| `payload.platform.extraConfig` | Body | `String` | 否 | 无 | 扩展配置（JSON格式） |
| `payload.platform.remark` | Body | `String` | 否 | 无 | 备注 |
| `payload.platform.activeVendorCode` | Body | `String` | 否 | 无 | 当前激活的供应商编码 |
| `payload.primaryVendorCode` | Body | `String` | 否 | 无 | 业务字段 `primaryVendorCode` [待补充业务语义] |
| `payload.runtimeDefaultAdzoneId` | Body | `String` | 否 | 无 | 关联对象编号 `runtimeDefaultAdzoneId` [待补充业务语义] |
| `payload.vendors` | Body | `List<CpsOnboardingVendor>` | 否 | 无 | 业务字段 `vendors` [待补充业务语义] |
| `payload.vendors[].vendorCode` | Body | `String` | 否 | 无 | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `payload.vendors[].vendorName` | Body | `String` | 否 | 无 | 业务字段 `vendorName` [待补充业务语义] |
| `payload.vendors[].vendorType` | Body | `String` | 否 | 无 | 业务字段 `vendorType` [待补充业务语义] |
| `payload.vendors[].platformCode` | Body | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `payload.vendors[].appKey` | Body | `String` | 否 | 无 | 业务字段 `appKey` [待补充业务语义] |
| `payload.vendors[].appSecret` | Body | `String` | 否 | 无 | 业务字段 `appSecret` [待补充业务语义] |
| `payload.vendors[].apiBaseUrl` | Body | `String` | 否 | 无 | 业务字段 `apiBaseUrl` [待补充业务语义] |
| `payload.vendors[].authToken` | Body | `String` | 否 | 无 | 业务字段 `authToken` [待补充业务语义] |
| `payload.vendors[].appKeyConfigured` | Body | `Boolean` | 否 | 无 | 业务字段 `appKeyConfigured` [待补充业务语义] |
| `payload.vendors[].appSecretConfigured` | Body | `Boolean` | 否 | 无 | 业务字段 `appSecretConfigured` [待补充业务语义] |
| `payload.vendors[].authTokenConfigured` | Body | `Boolean` | 否 | 无 | 业务字段 `authTokenConfigured` [待补充业务语义] |
| `payload.vendors[].extraConfigConfigured` | Body | `Boolean` | 否 | 无 | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `payload.vendors[].defaultAdzoneId` | Body | `String` | 否 | 无 | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `payload.vendors[].extraConfig` | Body | `String` | 否 | 无 | 业务字段 `extraConfig` [待补充业务语义] |
| `payload.vendors[].priority` | Body | `Integer` | 否 | 无 | 业务字段 `priority` [待补充业务语义] |
| `payload.vendors[].status` | Body | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `payload.vendors[].remark` | Body | `String` | 否 | 无 | 备注说明 |
| `payload.adzones` | Body | `List<CpsOnboardingAdzone>` | 否 | 无 | 业务字段 `adzones` [待补充业务语义] |
| `payload.adzones[].platformCode` | Body | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `payload.adzones[].adzoneId` | Body | `String` | 否 | 无 | 关联对象编号 `adzoneId` [待补充业务语义] |
| `payload.adzones[].adzoneName` | Body | `String` | 否 | 无 | 业务字段 `adzoneName` [待补充业务语义] |
| `payload.adzones[].adzoneType` | Body | `String` | 否 | 无 | 业务字段 `adzoneType` [待补充业务语义] |
| `payload.adzones[].relationType` | Body | `String` | 否 | 无 | 业务字段 `relationType` [待补充业务语义] |
| `payload.adzones[].relationId` | Body | `Long` | 否 | 无 | 关联对象编号 `relationId` [待补充业务语义] |
| `payload.adzones[].externalRelationId` | Body | `String` | 否 | 无 | 关联对象编号 `externalRelationId` [待补充业务语义] |
| `payload.adzones[].externalSpecialId` | Body | `String` | 否 | 无 | 关联对象编号 `externalSpecialId` [待补充业务语义] |
| `payload.adzones[].isDefault` | Body | `Integer` | 否 | 无 | 业务字段 `isDefault` [待补充业务语义] |
| `payload.adzones[].status` | Body | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `payload.rebateRules` | Body | `List<CpsOnboardingRebateRule>` | 否 | 无 | 业务字段 `rebateRules` [待补充业务语义] |
| `payload.rebateRules[].memberId` | Body | `Long` | 否 | 无 | 会员编号 |
| `payload.rebateRules[].memberLevelId` | Body | `Long` | 否 | 无 | 关联对象编号 `memberLevelId` [待补充业务语义] |
| `payload.rebateRules[].platformCode` | Body | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `payload.rebateRules[].rebateRate` | Body | `BigDecimal` | 否 | 无 | 比例/比率字段 [待补充业务语义] |
| `payload.rebateRules[].minRebateAmount` | Body | `BigDecimal` | 否 | 无 | 业务字段 `minRebateAmount` [待补充业务语义] |
| `payload.rebateRules[].maxRebateAmount` | Body | `BigDecimal` | 否 | 无 | 业务字段 `maxRebateAmount` [待补充业务语义] |
| `payload.rebateRules[].status` | Body | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `payload.rebateRules[].priority` | Body | `Integer` | 否 | 无 | 业务字段 `priority` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<CpsPlatformOnboardingDetailRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsPlatformOnboardingDetailRespVO` | 返回对象 |
| `data.id` | `Long` | 草稿主键；未首次保存时为空 |
| `data.platformCode` | `String` | 平台编码 |
| `data.mode` | `String` | 接入模式：CREATE/RECONFIGURE |
| `data.draftVersion` | `Long` | 草稿版本；未首次保存时为空 |
| `data.configFingerprint` | `String` | 当前配置指纹 |
| `data.validatedFingerprint` | `String` | 最近通过检测的配置指纹 |
| `data.status` | `String` | 草稿状态 |
| `data.checkSummary` | `String` | 检测摘要 |
| `data.validatedAt` | `LocalDateTime` | 最近检测时间 |
| `data.publishedAt` | `LocalDateTime` | 最近发布时间 |
| `data.payload` | `CpsPlatformOnboardingPayloadRespVO` | 平台接入配置；敏感凭证只返回 configured 标记 |
| `data.payload.platform` | `CpsOnboardingPlatformRespVO` | 业务字段 `platform` [待补充业务语义] |
| `data.payload.platform.id` | `Long` | 主键编号 |
| `data.payload.platform.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.payload.platform.platformName` | `String` | 业务字段 `platformName` [待补充业务语义] |
| `data.payload.platform.platformLogo` | `String` | 业务字段 `platformLogo` [待补充业务语义] |
| `data.payload.platform.defaultAdzoneId` | `String` | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `data.payload.platform.platformServiceRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.payload.platform.sort` | `Integer` | 排序值 |
| `data.payload.platform.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.payload.platform.extraConfigConfigured` | `Boolean` | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `data.payload.platform.remark` | `String` | 备注说明 |
| `data.payload.platform.activeVendorCode` | `String` | 业务字段 `activeVendorCode` [待补充业务语义] |
| `data.payload.primaryVendorCode` | `String` | 业务字段 `primaryVendorCode` [待补充业务语义] |
| `data.payload.runtimeDefaultAdzoneId` | `String` | 关联对象编号 `runtimeDefaultAdzoneId` [待补充业务语义] |
| `data.payload.vendors` | `List<CpsOnboardingVendorRespVO>` | 业务字段 `vendors` [待补充业务语义] |
| `data.payload.vendors[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.payload.vendors[].vendorName` | `String` | 业务字段 `vendorName` [待补充业务语义] |
| `data.payload.vendors[].vendorType` | `String` | 业务字段 `vendorType` [待补充业务语义] |
| `data.payload.vendors[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.payload.vendors[].apiBaseUrl` | `String` | 业务字段 `apiBaseUrl` [待补充业务语义] |
| `data.payload.vendors[].appKeyConfigured` | `Boolean` | 业务字段 `appKeyConfigured` [待补充业务语义] |
| `data.payload.vendors[].appSecretConfigured` | `Boolean` | 业务字段 `appSecretConfigured` [待补充业务语义] |
| `data.payload.vendors[].authTokenConfigured` | `Boolean` | 业务字段 `authTokenConfigured` [待补充业务语义] |
| `data.payload.vendors[].defaultAdzoneId` | `String` | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `data.payload.vendors[].extraConfigConfigured` | `Boolean` | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `data.payload.vendors[].configuredFields` | `List<String>` | 业务字段 `configuredFields` [待补充业务语义]；默认 `List.of()` |
| `data.payload.vendors[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
| `data.payload.vendors[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.payload.vendors[].remark` | `String` | 备注说明 |
| `data.payload.adzones` | `List<CpsOnboardingAdzone>` | 业务字段 `adzones` [待补充业务语义] |
| `data.payload.adzones[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.payload.adzones[].adzoneId` | `String` | 关联对象编号 `adzoneId` [待补充业务语义] |
| `data.payload.adzones[].adzoneName` | `String` | 业务字段 `adzoneName` [待补充业务语义] |
| `data.payload.adzones[].adzoneType` | `String` | 业务字段 `adzoneType` [待补充业务语义] |
| `data.payload.adzones[].relationType` | `String` | 业务字段 `relationType` [待补充业务语义] |
| `data.payload.adzones[].relationId` | `Long` | 关联对象编号 `relationId` [待补充业务语义] |
| `data.payload.adzones[].externalRelationId` | `String` | 关联对象编号 `externalRelationId` [待补充业务语义] |
| `data.payload.adzones[].externalSpecialId` | `String` | 关联对象编号 `externalSpecialId` [待补充业务语义] |
| `data.payload.adzones[].isDefault` | `Integer` | 业务字段 `isDefault` [待补充业务语义] |
| `data.payload.adzones[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.payload.rebateRules` | `List<CpsOnboardingRebateRule>` | 业务字段 `rebateRules` [待补充业务语义] |
| `data.payload.rebateRules[].memberId` | `Long` | 会员编号 |
| `data.payload.rebateRules[].memberLevelId` | `Long` | 关联对象编号 `memberLevelId` [待补充业务语义] |
| `data.payload.rebateRules[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.payload.rebateRules[].rebateRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.payload.rebateRules[].minRebateAmount` | `BigDecimal` | 业务字段 `minRebateAmount` [待补充业务语义] |
| `data.payload.rebateRules[].maxRebateAmount` | `BigDecimal` | 业务字段 `maxRebateAmount` [待补充业务语义] |
| `data.payload.rebateRules[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.payload.rebateRules[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
| `data.runtimePayload` | `CpsPlatformOnboardingPayloadRespVO` | 已发布的运行配置 |
| `data.runtimePayload.platform` | `CpsOnboardingPlatformRespVO` | 业务字段 `platform` [待补充业务语义] |
| `data.runtimePayload.platform.id` | `Long` | 主键编号 |
| `data.runtimePayload.platform.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.runtimePayload.platform.platformName` | `String` | 业务字段 `platformName` [待补充业务语义] |
| `data.runtimePayload.platform.platformLogo` | `String` | 业务字段 `platformLogo` [待补充业务语义] |
| `data.runtimePayload.platform.defaultAdzoneId` | `String` | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `data.runtimePayload.platform.platformServiceRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.runtimePayload.platform.sort` | `Integer` | 排序值 |
| `data.runtimePayload.platform.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.runtimePayload.platform.extraConfigConfigured` | `Boolean` | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `data.runtimePayload.platform.remark` | `String` | 备注说明 |
| `data.runtimePayload.platform.activeVendorCode` | `String` | 业务字段 `activeVendorCode` [待补充业务语义] |
| `data.runtimePayload.primaryVendorCode` | `String` | 业务字段 `primaryVendorCode` [待补充业务语义] |
| `data.runtimePayload.runtimeDefaultAdzoneId` | `String` | 关联对象编号 `runtimeDefaultAdzoneId` [待补充业务语义] |
| `data.runtimePayload.vendors` | `List<CpsOnboardingVendorRespVO>` | 业务字段 `vendors` [待补充业务语义] |
| `data.runtimePayload.vendors[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.runtimePayload.vendors[].vendorName` | `String` | 业务字段 `vendorName` [待补充业务语义] |
| `data.runtimePayload.vendors[].vendorType` | `String` | 业务字段 `vendorType` [待补充业务语义] |
| `data.runtimePayload.vendors[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.runtimePayload.vendors[].apiBaseUrl` | `String` | 业务字段 `apiBaseUrl` [待补充业务语义] |
| `data.runtimePayload.vendors[].appKeyConfigured` | `Boolean` | 业务字段 `appKeyConfigured` [待补充业务语义] |
| `data.runtimePayload.vendors[].appSecretConfigured` | `Boolean` | 业务字段 `appSecretConfigured` [待补充业务语义] |
| `data.runtimePayload.vendors[].authTokenConfigured` | `Boolean` | 业务字段 `authTokenConfigured` [待补充业务语义] |
| `data.runtimePayload.vendors[].defaultAdzoneId` | `String` | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `data.runtimePayload.vendors[].extraConfigConfigured` | `Boolean` | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `data.runtimePayload.vendors[].configuredFields` | `List<String>` | 业务字段 `configuredFields` [待补充业务语义]；默认 `List.of()` |
| `data.runtimePayload.vendors[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
| `data.runtimePayload.vendors[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.runtimePayload.vendors[].remark` | `String` | 备注说明 |
| `data.runtimePayload.adzones` | `List<CpsOnboardingAdzone>` | 业务字段 `adzones` [待补充业务语义] |
| `data.runtimePayload.adzones[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.runtimePayload.adzones[].adzoneId` | `String` | 关联对象编号 `adzoneId` [待补充业务语义] |
| `data.runtimePayload.adzones[].adzoneName` | `String` | 业务字段 `adzoneName` [待补充业务语义] |
| `data.runtimePayload.adzones[].adzoneType` | `String` | 业务字段 `adzoneType` [待补充业务语义] |
| `data.runtimePayload.adzones[].relationType` | `String` | 业务字段 `relationType` [待补充业务语义] |
| `data.runtimePayload.adzones[].relationId` | `Long` | 关联对象编号 `relationId` [待补充业务语义] |
| `data.runtimePayload.adzones[].externalRelationId` | `String` | 关联对象编号 `externalRelationId` [待补充业务语义] |
| `data.runtimePayload.adzones[].externalSpecialId` | `String` | 关联对象编号 `externalSpecialId` [待补充业务语义] |
| `data.runtimePayload.adzones[].isDefault` | `Integer` | 业务字段 `isDefault` [待补充业务语义] |
| `data.runtimePayload.adzones[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.runtimePayload.rebateRules` | `List<CpsOnboardingRebateRule>` | 业务字段 `rebateRules` [待补充业务语义] |
| `data.runtimePayload.rebateRules[].memberId` | `Long` | 会员编号 |
| `data.runtimePayload.rebateRules[].memberLevelId` | `Long` | 关联对象编号 `memberLevelId` [待补充业务语义] |
| `data.runtimePayload.rebateRules[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.runtimePayload.rebateRules[].rebateRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.runtimePayload.rebateRules[].minRebateAmount` | `BigDecimal` | 业务字段 `minRebateAmount` [待补充业务语义] |
| `data.runtimePayload.rebateRules[].maxRebateAmount` | `BigDecimal` | 业务字段 `maxRebateAmount` [待补充业务语义] |
| `data.runtimePayload.rebateRules[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.runtimePayload.rebateRules[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
| `data.draftPayload` | `CpsPlatformOnboardingPayloadRespVO` | 当前草稿配置 |
| `data.draftPayload.platform` | `CpsOnboardingPlatformRespVO` | 业务字段 `platform` [待补充业务语义] |
| `data.draftPayload.platform.id` | `Long` | 主键编号 |
| `data.draftPayload.platform.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.draftPayload.platform.platformName` | `String` | 业务字段 `platformName` [待补充业务语义] |
| `data.draftPayload.platform.platformLogo` | `String` | 业务字段 `platformLogo` [待补充业务语义] |
| `data.draftPayload.platform.defaultAdzoneId` | `String` | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `data.draftPayload.platform.platformServiceRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.draftPayload.platform.sort` | `Integer` | 排序值 |
| `data.draftPayload.platform.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.draftPayload.platform.extraConfigConfigured` | `Boolean` | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `data.draftPayload.platform.remark` | `String` | 备注说明 |
| `data.draftPayload.platform.activeVendorCode` | `String` | 业务字段 `activeVendorCode` [待补充业务语义] |
| `data.draftPayload.primaryVendorCode` | `String` | 业务字段 `primaryVendorCode` [待补充业务语义] |
| `data.draftPayload.runtimeDefaultAdzoneId` | `String` | 关联对象编号 `runtimeDefaultAdzoneId` [待补充业务语义] |
| `data.draftPayload.vendors` | `List<CpsOnboardingVendorRespVO>` | 业务字段 `vendors` [待补充业务语义] |
| `data.draftPayload.vendors[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.draftPayload.vendors[].vendorName` | `String` | 业务字段 `vendorName` [待补充业务语义] |
| `data.draftPayload.vendors[].vendorType` | `String` | 业务字段 `vendorType` [待补充业务语义] |
| `data.draftPayload.vendors[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.draftPayload.vendors[].apiBaseUrl` | `String` | 业务字段 `apiBaseUrl` [待补充业务语义] |
| `data.draftPayload.vendors[].appKeyConfigured` | `Boolean` | 业务字段 `appKeyConfigured` [待补充业务语义] |
| `data.draftPayload.vendors[].appSecretConfigured` | `Boolean` | 业务字段 `appSecretConfigured` [待补充业务语义] |
| `data.draftPayload.vendors[].authTokenConfigured` | `Boolean` | 业务字段 `authTokenConfigured` [待补充业务语义] |
| `data.draftPayload.vendors[].defaultAdzoneId` | `String` | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `data.draftPayload.vendors[].extraConfigConfigured` | `Boolean` | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `data.draftPayload.vendors[].configuredFields` | `List<String>` | 业务字段 `configuredFields` [待补充业务语义]；默认 `List.of()` |
| `data.draftPayload.vendors[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
| `data.draftPayload.vendors[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.draftPayload.vendors[].remark` | `String` | 备注说明 |
| `data.draftPayload.adzones` | `List<CpsOnboardingAdzone>` | 业务字段 `adzones` [待补充业务语义] |
| `data.draftPayload.adzones[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.draftPayload.adzones[].adzoneId` | `String` | 关联对象编号 `adzoneId` [待补充业务语义] |
| `data.draftPayload.adzones[].adzoneName` | `String` | 业务字段 `adzoneName` [待补充业务语义] |
| `data.draftPayload.adzones[].adzoneType` | `String` | 业务字段 `adzoneType` [待补充业务语义] |
| `data.draftPayload.adzones[].relationType` | `String` | 业务字段 `relationType` [待补充业务语义] |
| `data.draftPayload.adzones[].relationId` | `Long` | 关联对象编号 `relationId` [待补充业务语义] |
| `data.draftPayload.adzones[].externalRelationId` | `String` | 关联对象编号 `externalRelationId` [待补充业务语义] |
| `data.draftPayload.adzones[].externalSpecialId` | `String` | 关联对象编号 `externalSpecialId` [待补充业务语义] |
| `data.draftPayload.adzones[].isDefault` | `Integer` | 业务字段 `isDefault` [待补充业务语义] |
| `data.draftPayload.adzones[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.draftPayload.rebateRules` | `List<CpsOnboardingRebateRule>` | 业务字段 `rebateRules` [待补充业务语义] |
| `data.draftPayload.rebateRules[].memberId` | `Long` | 会员编号 |
| `data.draftPayload.rebateRules[].memberLevelId` | `Long` | 关联对象编号 `memberLevelId` [待补充业务语义] |
| `data.draftPayload.rebateRules[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.draftPayload.rebateRules[].rebateRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.draftPayload.rebateRules[].minRebateAmount` | `BigDecimal` | 业务字段 `minRebateAmount` [待补充业务语义] |
| `data.draftPayload.rebateRules[].maxRebateAmount` | `BigDecimal` | 业务字段 `maxRebateAmount` [待补充业务语义] |
| `data.draftPayload.rebateRules[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.draftPayload.rebateRules[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "platformCode": "taobao",
  "draftVersion": 1,
  "payload": {
    "platform": {
      "id": 1,
      "platformCode": "taobao",
      "platformName": "淘宝联盟",
      "platformLogo": "https://xxx.com/logo.png",
      "defaultAdzoneId": "example",
      "platformServiceRate": 0.06,
      "sort": 0,
      "status": 1,
      "extraConfig": "example",
      "remark": "example",
      "activeVendorCode": "dataoke"
    },
    "primaryVendorCode": "dataoke",
    "runtimeDefaultAdzoneId": "example",
    "vendors": [
      {
        "vendorCode": "dataoke",
        "vendorName": "dataoke",
        "vendorType": "dataoke",
        "platformCode": "taobao",
        "appKey": "example",
        "appSecret": "example",
        "apiBaseUrl": "https://s.click.taobao.com/demo123",
        "authToken": "example",
        "appKeyConfigured": true,
        "appSecretConfigured": true,
        "authTokenConfigured": true,
        "extraConfigConfigured": true,
        "defaultAdzoneId": "example",
        "extraConfig": "example",
        "priority": 1,
        "status": 1,
        "remark": "example"
      }
    ],
    "adzones": [
      {
        "platformCode": "taobao",
        "adzoneId": "example",
        "adzoneName": "示例名称",
        "adzoneType": "example",
        "relationType": "example",
        "relationId": 1001,
        "externalRelationId": "example",
        "externalSpecialId": "example",
        "isDefault": 1,
        "status": 1
      }
    ],
    "rebateRules": [
      {
        "memberId": 1001,
        "memberLevelId": 1001,
        "platformCode": "taobao",
        "rebateRate": 0.15,
        "minRebateAmount": 19.9,
        "maxRebateAmount": 19.9,
        "status": 1,
        "priority": 1
      }
    ]
  }
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1001,
    "platformCode": "taobao",
    "mode": "example",
    "draftVersion": 100,
    "configFingerprint": "example",
    "validatedFingerprint": "example",
    "status": "SUCCESS",
    "checkSummary": "example",
    "validatedAt": 1764576000000,
    "publishedAt": 1764576000000,
    "payload": {
      "platform": {
        "id": 1001,
        "platformCode": "taobao",
        "platformName": "taobao",
        "platformLogo": "taobao",
        "defaultAdzoneId": "example",
        "platformServiceRate": 0.15,
        "sort": 1,
        "status": 1,
        "extraConfigConfigured": true,
        "remark": "example",
        "activeVendorCode": "dataoke"
      },
      "primaryVendorCode": "dataoke",
      "runtimeDefaultAdzoneId": "example",
      "vendors": [
        {
          "vendorCode": "dataoke",
          "vendorName": "dataoke",
          "vendorType": "dataoke",
          "platformCode": "taobao",
          "apiBaseUrl": "https://s.click.taobao.com/demo123",
          "appKeyConfigured": true,
          "appSecretConfigured": true,
          "authTokenConfigured": true,
          "defaultAdzoneId": "example",
          "extraConfigConfigured": true,
          "configuredFields": [],
          "priority": 1,
          "status": 1,
          "remark": "example"
        }
      ],
      "adzones": [
        {
          "platformCode": "taobao",
          "adzoneId": "example",
          "adzoneName": "示例名称",
          "adzoneType": "example",
          "relationType": "example",
          "relationId": 1001,
          "externalRelationId": "example",
          "externalSpecialId": "example",
          "isDefault": 1,
          "status": 1
        }
      ],
      "rebateRules": [
        {
          "memberId": 1001,
          "memberLevelId": 1001,
          "platformCode": "taobao",
          "rebateRate": 0.15,
          "minRebateAmount": 19.9,
          "maxRebateAmount": 19.9,
          "status": 1,
          "priority": 1
        }
      ]
    },
    "runtimePayload": {
      "platform": {
        "id": 1001,
        "platformCode": "taobao",
        "platformName": "taobao",
        "platformLogo": "taobao",
        "defaultAdzoneId": "example",
        "platformServiceRate": 0.15,
        "sort": 1,
        "status": 1,
        "extraConfigConfigured": true,
        "remark": "example",
        "activeVendorCode": "dataoke"
      },
      "primaryVendorCode": "dataoke",
      "runtimeDefaultAdzoneId": "example",
      "vendors": [
        {
          "vendorCode": "dataoke",
          "vendorName": "dataoke",
          "vendorType": "dataoke",
          "platformCode": "taobao",
          "apiBaseUrl": "https://s.click.taobao.com/demo123",
          "appKeyConfigured": true,
          "appSecretConfigured": true,
          "authTokenConfigured": true,
          "defaultAdzoneId": "example",
          "extraConfigConfigured": true,
          "configuredFields": [],
          "priority": 1,
          "status": 1,
          "remark": "example"
        }
      ],
      "adzones": [
        {
          "platformCode": "taobao",
          "adzoneId": "example",
          "adzoneName": "示例名称",
          "adzoneType": "example",
          "relationType": "example",
          "relationId": 1001,
          "externalRelationId": "example",
          "externalSpecialId": "example",
          "isDefault": 1,
          "status": 1
        }
      ],
      "rebateRules": [
        {
          "memberId": 1001,
          "memberLevelId": 1001,
          "platformCode": "taobao",
          "rebateRate": 0.15,
          "minRebateAmount": 19.9,
          "maxRebateAmount": 19.9,
          "status": 1,
          "priority": 1
        }
      ]
    },
    "draftPayload": {
      "platform": {
        "id": 1001,
        "platformCode": "taobao",
        "platformName": "taobao",
        "platformLogo": "taobao",
        "defaultAdzoneId": "example",
        "platformServiceRate": 0.15,
        "sort": 1,
        "status": 1,
        "extraConfigConfigured": true,
        "remark": "example",
        "activeVendorCode": "dataoke"
      },
      "primaryVendorCode": "dataoke",
      "runtimeDefaultAdzoneId": "example",
      "vendors": [
        {
          "vendorCode": "dataoke",
          "vendorName": "dataoke",
          "vendorType": "dataoke",
          "platformCode": "taobao",
          "apiBaseUrl": "https://s.click.taobao.com/demo123",
          "appKeyConfigured": true,
          "appSecretConfigured": true,
          "authTokenConfigured": true,
          "defaultAdzoneId": "example",
          "extraConfigConfigured": true,
          "configuredFields": [],
          "priority": 1,
          "status": 1,
          "remark": "example"
        }
      ],
      "adzones": [
        {
          "platformCode": "taobao",
          "adzoneId": "example",
          "adzoneName": "示例名称",
          "adzoneType": "example",
          "relationType": "example",
          "relationId": 1001,
          "externalRelationId": "example",
          "externalSpecialId": "example",
          "isDefault": 1,
          "status": 1
        }
      ],
      "rebateRules": [
        {
          "memberId": 1001,
          "memberLevelId": 1001,
          "platformCode": "taobao",
          "rebateRate": 0.15,
          "minRebateAmount": 19.9,
          "maxRebateAmount": 19.9,
          "status": 1,
          "priority": 1
        }
      ]
    }
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：平台接入引导状态机：`DRAFT` -> `VALIDATING` -> `READY` / `FAILED` -> `PUBLISHED`；发布前要求连通性测试通过且草稿配置与已检测配置一致（否则报错 `1100017003`/`1100017005`），草稿更新受乐观锁版本校验（`1100017001`）。

#### 1.6.2.4 删除平台接入草稿

- **接口名称与用途**：删除平台接入草稿
- **HTTP 方法与完整路径**：`DELETE /admin-api/cps/platform-onboarding/draft`
- **源码定位**：`CpsPlatformOnboardingController#deleteDraft`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/onboarding/CpsPlatformOnboardingController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform-onboarding:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Query | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `draftVersion` | Query | `Long` | 否 | 无 | 业务字段 `draftVersion` [待补充业务语义] |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `draftVersion` | Body | `Long` | 否 | 无 | 业务字段 `draftVersion` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "platformCode": "taobao",
  "draftVersion": 100
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：平台接入引导状态机：`DRAFT` -> `VALIDATING` -> `READY` / `FAILED` -> `PUBLISHED`；发布前要求连通性测试通过且草稿配置与已检测配置一致（否则报错 `1100017003`/`1100017005`），草稿更新受乐观锁版本校验（`1100017001`）。

#### 1.6.2.5 校验平台接入草稿

- **接口名称与用途**：校验平台接入草稿
- **HTTP 方法与完整路径**：`POST /admin-api/cps/platform-onboarding/validate`
- **源码定位**：`CpsPlatformOnboardingController#validate`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/onboarding/CpsPlatformOnboardingController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform-onboarding:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `payload` | Body | `CpsPlatformOnboardingPayload` | 是 | @NotNull, @Valid | 业务字段 `payload` [待补充业务语义] |
| `payload.platform` | Body | `CpsPlatformSaveReqVO` | 否 | 无 | 业务字段 `platform` [待补充业务语义] |
| `payload.platform.id` | Body | `Long` | 否 | 无 | 主键ID |
| `payload.platform.platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `payload.platform.platformName` | Body | `String` | 是 | @NotBlank(平台名称不能为空) | 平台名称 |
| `payload.platform.platformLogo` | Body | `String` | 否 | 无 | 平台Logo图片URL |
| `payload.platform.defaultAdzoneId` | Body | `String` | 否 | 无 | 默认推广位ID |
| `payload.platform.platformServiceRate` | Body | `BigDecimal` | 否 | 无 | 平台服务费率（百分比） |
| `payload.platform.sort` | Body | `Integer` | 否 | 无 | 排序权重 |
| `payload.platform.status` | Body | `Integer` | 是 | @NotNull(状态不能为空) | 状态（0禁用 1启用） |
| `payload.platform.extraConfig` | Body | `String` | 否 | 无 | 扩展配置（JSON格式） |
| `payload.platform.remark` | Body | `String` | 否 | 无 | 备注 |
| `payload.platform.activeVendorCode` | Body | `String` | 否 | 无 | 当前激活的供应商编码 |
| `payload.primaryVendorCode` | Body | `String` | 否 | 无 | 业务字段 `primaryVendorCode` [待补充业务语义] |
| `payload.runtimeDefaultAdzoneId` | Body | `String` | 否 | 无 | 关联对象编号 `runtimeDefaultAdzoneId` [待补充业务语义] |
| `payload.vendors` | Body | `List<CpsOnboardingVendor>` | 否 | 无 | 业务字段 `vendors` [待补充业务语义] |
| `payload.vendors[].vendorCode` | Body | `String` | 否 | 无 | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `payload.vendors[].vendorName` | Body | `String` | 否 | 无 | 业务字段 `vendorName` [待补充业务语义] |
| `payload.vendors[].vendorType` | Body | `String` | 否 | 无 | 业务字段 `vendorType` [待补充业务语义] |
| `payload.vendors[].platformCode` | Body | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `payload.vendors[].appKey` | Body | `String` | 否 | 无 | 业务字段 `appKey` [待补充业务语义] |
| `payload.vendors[].appSecret` | Body | `String` | 否 | 无 | 业务字段 `appSecret` [待补充业务语义] |
| `payload.vendors[].apiBaseUrl` | Body | `String` | 否 | 无 | 业务字段 `apiBaseUrl` [待补充业务语义] |
| `payload.vendors[].authToken` | Body | `String` | 否 | 无 | 业务字段 `authToken` [待补充业务语义] |
| `payload.vendors[].appKeyConfigured` | Body | `Boolean` | 否 | 无 | 业务字段 `appKeyConfigured` [待补充业务语义] |
| `payload.vendors[].appSecretConfigured` | Body | `Boolean` | 否 | 无 | 业务字段 `appSecretConfigured` [待补充业务语义] |
| `payload.vendors[].authTokenConfigured` | Body | `Boolean` | 否 | 无 | 业务字段 `authTokenConfigured` [待补充业务语义] |
| `payload.vendors[].extraConfigConfigured` | Body | `Boolean` | 否 | 无 | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `payload.vendors[].defaultAdzoneId` | Body | `String` | 否 | 无 | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `payload.vendors[].extraConfig` | Body | `String` | 否 | 无 | 业务字段 `extraConfig` [待补充业务语义] |
| `payload.vendors[].priority` | Body | `Integer` | 否 | 无 | 业务字段 `priority` [待补充业务语义] |
| `payload.vendors[].status` | Body | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `payload.vendors[].remark` | Body | `String` | 否 | 无 | 备注说明 |
| `payload.adzones` | Body | `List<CpsOnboardingAdzone>` | 否 | 无 | 业务字段 `adzones` [待补充业务语义] |
| `payload.adzones[].platformCode` | Body | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `payload.adzones[].adzoneId` | Body | `String` | 否 | 无 | 关联对象编号 `adzoneId` [待补充业务语义] |
| `payload.adzones[].adzoneName` | Body | `String` | 否 | 无 | 业务字段 `adzoneName` [待补充业务语义] |
| `payload.adzones[].adzoneType` | Body | `String` | 否 | 无 | 业务字段 `adzoneType` [待补充业务语义] |
| `payload.adzones[].relationType` | Body | `String` | 否 | 无 | 业务字段 `relationType` [待补充业务语义] |
| `payload.adzones[].relationId` | Body | `Long` | 否 | 无 | 关联对象编号 `relationId` [待补充业务语义] |
| `payload.adzones[].externalRelationId` | Body | `String` | 否 | 无 | 关联对象编号 `externalRelationId` [待补充业务语义] |
| `payload.adzones[].externalSpecialId` | Body | `String` | 否 | 无 | 关联对象编号 `externalSpecialId` [待补充业务语义] |
| `payload.adzones[].isDefault` | Body | `Integer` | 否 | 无 | 业务字段 `isDefault` [待补充业务语义] |
| `payload.adzones[].status` | Body | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `payload.rebateRules` | Body | `List<CpsOnboardingRebateRule>` | 否 | 无 | 业务字段 `rebateRules` [待补充业务语义] |
| `payload.rebateRules[].memberId` | Body | `Long` | 否 | 无 | 会员编号 |
| `payload.rebateRules[].memberLevelId` | Body | `Long` | 否 | 无 | 关联对象编号 `memberLevelId` [待补充业务语义] |
| `payload.rebateRules[].platformCode` | Body | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `payload.rebateRules[].rebateRate` | Body | `BigDecimal` | 否 | 无 | 比例/比率字段 [待补充业务语义] |
| `payload.rebateRules[].minRebateAmount` | Body | `BigDecimal` | 否 | 无 | 业务字段 `minRebateAmount` [待补充业务语义] |
| `payload.rebateRules[].maxRebateAmount` | Body | `BigDecimal` | 否 | 无 | 业务字段 `maxRebateAmount` [待补充业务语义] |
| `payload.rebateRules[].status` | Body | `Integer` | 否 | 无 | 状态码 [具体枚举见业务模块说明] |
| `payload.rebateRules[].priority` | Body | `Integer` | 否 | 无 | 业务字段 `priority` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<CpsPlatformOnboardingCheckRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsPlatformOnboardingCheckRespVO` | 返回对象 |
| `data.success` | `boolean` | 业务字段 `success` [待补充业务语义] |
| `data.items` | `List<Item>` | 业务字段 `items` [待补充业务语义]；默认 `List.of()` |
| `data.items[].code` | `String` | 编码 |
| `data.items[].fieldPath` | `String` | 业务字段 `fieldPath` [待补充业务语义] |
| `data.items[].message` | `String` | 业务字段 `message` [待补充业务语义] |
| `data.items[].section` | `String` | 业务字段 `section` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "payload": {
    "platform": {
      "id": 1,
      "platformCode": "taobao",
      "platformName": "淘宝联盟",
      "platformLogo": "https://xxx.com/logo.png",
      "defaultAdzoneId": "example",
      "platformServiceRate": 0.06,
      "sort": 0,
      "status": 1,
      "extraConfig": "example",
      "remark": "example",
      "activeVendorCode": "dataoke"
    },
    "primaryVendorCode": "dataoke",
    "runtimeDefaultAdzoneId": "example",
    "vendors": [
      {
        "vendorCode": "dataoke",
        "vendorName": "dataoke",
        "vendorType": "dataoke",
        "platformCode": "taobao",
        "appKey": "example",
        "appSecret": "example",
        "apiBaseUrl": "https://s.click.taobao.com/demo123",
        "authToken": "example",
        "appKeyConfigured": true,
        "appSecretConfigured": true,
        "authTokenConfigured": true,
        "extraConfigConfigured": true,
        "defaultAdzoneId": "example",
        "extraConfig": "example",
        "priority": 1,
        "status": 1,
        "remark": "example"
      }
    ],
    "adzones": [
      {
        "platformCode": "taobao",
        "adzoneId": "example",
        "adzoneName": "示例名称",
        "adzoneType": "example",
        "relationType": "example",
        "relationId": 1001,
        "externalRelationId": "example",
        "externalSpecialId": "example",
        "isDefault": 1,
        "status": 1
      }
    ],
    "rebateRules": [
      {
        "memberId": 1001,
        "memberLevelId": 1001,
        "platformCode": "taobao",
        "rebateRate": 0.15,
        "minRebateAmount": 19.9,
        "maxRebateAmount": 19.9,
        "status": 1,
        "priority": 1
      }
    ]
  }
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "success": true,
    "items": [
      {
        "code": "DEMO_CODE",
        "fieldPath": "example",
        "message": "example",
        "section": "example"
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：平台接入引导状态机：`DRAFT` -> `VALIDATING` -> `READY` / `FAILED` -> `PUBLISHED`；发布前要求连通性测试通过且草稿配置与已检测配置一致（否则报错 `1100017003`/`1100017005`），草稿更新受乐观锁版本校验（`1100017001`）。

#### 1.6.2.6 测试平台接入连接和能力

- **接口名称与用途**：测试平台接入连接和能力
- **HTTP 方法与完整路径**：`POST /admin-api/cps/platform-onboarding/test`
- **源码定位**：`CpsPlatformOnboardingController#test`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/onboarding/CpsPlatformOnboardingController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform-onboarding:test')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Body | `String` | 是 | @NotBlank | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `draftVersion` | Body | `Long` | 是 | @NotNull | 业务字段 `draftVersion` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<CpsPlatformOnboardingCheckRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsPlatformOnboardingCheckRespVO` | 返回对象 |
| `data.success` | `boolean` | 业务字段 `success` [待补充业务语义] |
| `data.items` | `List<Item>` | 业务字段 `items` [待补充业务语义]；默认 `List.of()` |
| `data.items[].code` | `String` | 编码 |
| `data.items[].fieldPath` | `String` | 业务字段 `fieldPath` [待补充业务语义] |
| `data.items[].message` | `String` | 业务字段 `message` [待补充业务语义] |
| `data.items[].section` | `String` | 业务字段 `section` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "platformCode": "taobao",
  "draftVersion": 100
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "success": true,
    "items": [
      {
        "code": "DEMO_CODE",
        "fieldPath": "example",
        "message": "example",
        "section": "example"
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：平台接入引导状态机：`DRAFT` -> `VALIDATING` -> `READY` / `FAILED` -> `PUBLISHED`；发布前要求连通性测试通过且草稿配置与已检测配置一致（否则报错 `1100017003`/`1100017005`），草稿更新受乐观锁版本校验（`1100017001`）。

#### 1.6.2.7 测试单个平台供应商连接

- **接口名称与用途**：测试单个平台供应商连接
- **HTTP 方法与完整路径**：`POST /admin-api/cps/platform-onboarding/test-vendor`
- **源码定位**：`CpsPlatformOnboardingController#testVendor`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/onboarding/CpsPlatformOnboardingController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform-onboarding:test')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Body | `String` | 是 | @NotBlank | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `draftVersion` | Body | `Long` | 是 | @NotNull | 业务字段 `draftVersion` [待补充业务语义] |
| `vendorCode` | Body | `String` | 是 | @NotBlank | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
- **响应体结构表**：统一响应包装 `CommonResult<CpsPlatformOnboardingCheckRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsPlatformOnboardingCheckRespVO` | 返回对象 |
| `data.success` | `boolean` | 业务字段 `success` [待补充业务语义] |
| `data.items` | `List<Item>` | 业务字段 `items` [待补充业务语义]；默认 `List.of()` |
| `data.items[].code` | `String` | 编码 |
| `data.items[].fieldPath` | `String` | 业务字段 `fieldPath` [待补充业务语义] |
| `data.items[].message` | `String` | 业务字段 `message` [待补充业务语义] |
| `data.items[].section` | `String` | 业务字段 `section` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "platformCode": "taobao",
  "draftVersion": 100,
  "vendorCode": "dataoke"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "success": true,
    "items": [
      {
        "code": "DEMO_CODE",
        "fieldPath": "example",
        "message": "example",
        "section": "example"
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：平台接入引导状态机：`DRAFT` -> `VALIDATING` -> `READY` / `FAILED` -> `PUBLISHED`；发布前要求连通性测试通过且草稿配置与已检测配置一致（否则报错 `1100017003`/`1100017005`），草稿更新受乐观锁版本校验（`1100017001`）。

#### 1.6.2.8 发布平台接入草稿

- **接口名称与用途**：发布平台接入草稿
- **HTTP 方法与完整路径**：`POST /admin-api/cps/platform-onboarding/publish`
- **源码定位**：`CpsPlatformOnboardingController#publish`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/onboarding/CpsPlatformOnboardingController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform-onboarding:publish')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `draftVersion` | Body | `Long` | 是 | @NotNull(草稿版本不能为空) | 草稿版本 |
| `configFingerprint` | Body | `String` | 是 | @NotBlank(配置指纹不能为空) | 检测通过的配置指纹 |
| `enableAfterPublish` | Body | `Boolean` | 是 | @NotNull(发布后启用标记不能为空) | 发布后是否启用平台 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsPlatformOnboardingDetailRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsPlatformOnboardingDetailRespVO` | 返回对象 |
| `data.id` | `Long` | 草稿主键；未首次保存时为空 |
| `data.platformCode` | `String` | 平台编码 |
| `data.mode` | `String` | 接入模式：CREATE/RECONFIGURE |
| `data.draftVersion` | `Long` | 草稿版本；未首次保存时为空 |
| `data.configFingerprint` | `String` | 当前配置指纹 |
| `data.validatedFingerprint` | `String` | 最近通过检测的配置指纹 |
| `data.status` | `String` | 草稿状态 |
| `data.checkSummary` | `String` | 检测摘要 |
| `data.validatedAt` | `LocalDateTime` | 最近检测时间 |
| `data.publishedAt` | `LocalDateTime` | 最近发布时间 |
| `data.payload` | `CpsPlatformOnboardingPayloadRespVO` | 平台接入配置；敏感凭证只返回 configured 标记 |
| `data.payload.platform` | `CpsOnboardingPlatformRespVO` | 业务字段 `platform` [待补充业务语义] |
| `data.payload.platform.id` | `Long` | 主键编号 |
| `data.payload.platform.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.payload.platform.platformName` | `String` | 业务字段 `platformName` [待补充业务语义] |
| `data.payload.platform.platformLogo` | `String` | 业务字段 `platformLogo` [待补充业务语义] |
| `data.payload.platform.defaultAdzoneId` | `String` | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `data.payload.platform.platformServiceRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.payload.platform.sort` | `Integer` | 排序值 |
| `data.payload.platform.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.payload.platform.extraConfigConfigured` | `Boolean` | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `data.payload.platform.remark` | `String` | 备注说明 |
| `data.payload.platform.activeVendorCode` | `String` | 业务字段 `activeVendorCode` [待补充业务语义] |
| `data.payload.primaryVendorCode` | `String` | 业务字段 `primaryVendorCode` [待补充业务语义] |
| `data.payload.runtimeDefaultAdzoneId` | `String` | 关联对象编号 `runtimeDefaultAdzoneId` [待补充业务语义] |
| `data.payload.vendors` | `List<CpsOnboardingVendorRespVO>` | 业务字段 `vendors` [待补充业务语义] |
| `data.payload.vendors[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.payload.vendors[].vendorName` | `String` | 业务字段 `vendorName` [待补充业务语义] |
| `data.payload.vendors[].vendorType` | `String` | 业务字段 `vendorType` [待补充业务语义] |
| `data.payload.vendors[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.payload.vendors[].apiBaseUrl` | `String` | 业务字段 `apiBaseUrl` [待补充业务语义] |
| `data.payload.vendors[].appKeyConfigured` | `Boolean` | 业务字段 `appKeyConfigured` [待补充业务语义] |
| `data.payload.vendors[].appSecretConfigured` | `Boolean` | 业务字段 `appSecretConfigured` [待补充业务语义] |
| `data.payload.vendors[].authTokenConfigured` | `Boolean` | 业务字段 `authTokenConfigured` [待补充业务语义] |
| `data.payload.vendors[].defaultAdzoneId` | `String` | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `data.payload.vendors[].extraConfigConfigured` | `Boolean` | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `data.payload.vendors[].configuredFields` | `List<String>` | 业务字段 `configuredFields` [待补充业务语义]；默认 `List.of()` |
| `data.payload.vendors[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
| `data.payload.vendors[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.payload.vendors[].remark` | `String` | 备注说明 |
| `data.payload.adzones` | `List<CpsOnboardingAdzone>` | 业务字段 `adzones` [待补充业务语义] |
| `data.payload.adzones[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.payload.adzones[].adzoneId` | `String` | 关联对象编号 `adzoneId` [待补充业务语义] |
| `data.payload.adzones[].adzoneName` | `String` | 业务字段 `adzoneName` [待补充业务语义] |
| `data.payload.adzones[].adzoneType` | `String` | 业务字段 `adzoneType` [待补充业务语义] |
| `data.payload.adzones[].relationType` | `String` | 业务字段 `relationType` [待补充业务语义] |
| `data.payload.adzones[].relationId` | `Long` | 关联对象编号 `relationId` [待补充业务语义] |
| `data.payload.adzones[].externalRelationId` | `String` | 关联对象编号 `externalRelationId` [待补充业务语义] |
| `data.payload.adzones[].externalSpecialId` | `String` | 关联对象编号 `externalSpecialId` [待补充业务语义] |
| `data.payload.adzones[].isDefault` | `Integer` | 业务字段 `isDefault` [待补充业务语义] |
| `data.payload.adzones[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.payload.rebateRules` | `List<CpsOnboardingRebateRule>` | 业务字段 `rebateRules` [待补充业务语义] |
| `data.payload.rebateRules[].memberId` | `Long` | 会员编号 |
| `data.payload.rebateRules[].memberLevelId` | `Long` | 关联对象编号 `memberLevelId` [待补充业务语义] |
| `data.payload.rebateRules[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.payload.rebateRules[].rebateRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.payload.rebateRules[].minRebateAmount` | `BigDecimal` | 业务字段 `minRebateAmount` [待补充业务语义] |
| `data.payload.rebateRules[].maxRebateAmount` | `BigDecimal` | 业务字段 `maxRebateAmount` [待补充业务语义] |
| `data.payload.rebateRules[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.payload.rebateRules[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
| `data.runtimePayload` | `CpsPlatformOnboardingPayloadRespVO` | 已发布的运行配置 |
| `data.runtimePayload.platform` | `CpsOnboardingPlatformRespVO` | 业务字段 `platform` [待补充业务语义] |
| `data.runtimePayload.platform.id` | `Long` | 主键编号 |
| `data.runtimePayload.platform.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.runtimePayload.platform.platformName` | `String` | 业务字段 `platformName` [待补充业务语义] |
| `data.runtimePayload.platform.platformLogo` | `String` | 业务字段 `platformLogo` [待补充业务语义] |
| `data.runtimePayload.platform.defaultAdzoneId` | `String` | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `data.runtimePayload.platform.platformServiceRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.runtimePayload.platform.sort` | `Integer` | 排序值 |
| `data.runtimePayload.platform.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.runtimePayload.platform.extraConfigConfigured` | `Boolean` | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `data.runtimePayload.platform.remark` | `String` | 备注说明 |
| `data.runtimePayload.platform.activeVendorCode` | `String` | 业务字段 `activeVendorCode` [待补充业务语义] |
| `data.runtimePayload.primaryVendorCode` | `String` | 业务字段 `primaryVendorCode` [待补充业务语义] |
| `data.runtimePayload.runtimeDefaultAdzoneId` | `String` | 关联对象编号 `runtimeDefaultAdzoneId` [待补充业务语义] |
| `data.runtimePayload.vendors` | `List<CpsOnboardingVendorRespVO>` | 业务字段 `vendors` [待补充业务语义] |
| `data.runtimePayload.vendors[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.runtimePayload.vendors[].vendorName` | `String` | 业务字段 `vendorName` [待补充业务语义] |
| `data.runtimePayload.vendors[].vendorType` | `String` | 业务字段 `vendorType` [待补充业务语义] |
| `data.runtimePayload.vendors[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.runtimePayload.vendors[].apiBaseUrl` | `String` | 业务字段 `apiBaseUrl` [待补充业务语义] |
| `data.runtimePayload.vendors[].appKeyConfigured` | `Boolean` | 业务字段 `appKeyConfigured` [待补充业务语义] |
| `data.runtimePayload.vendors[].appSecretConfigured` | `Boolean` | 业务字段 `appSecretConfigured` [待补充业务语义] |
| `data.runtimePayload.vendors[].authTokenConfigured` | `Boolean` | 业务字段 `authTokenConfigured` [待补充业务语义] |
| `data.runtimePayload.vendors[].defaultAdzoneId` | `String` | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `data.runtimePayload.vendors[].extraConfigConfigured` | `Boolean` | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `data.runtimePayload.vendors[].configuredFields` | `List<String>` | 业务字段 `configuredFields` [待补充业务语义]；默认 `List.of()` |
| `data.runtimePayload.vendors[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
| `data.runtimePayload.vendors[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.runtimePayload.vendors[].remark` | `String` | 备注说明 |
| `data.runtimePayload.adzones` | `List<CpsOnboardingAdzone>` | 业务字段 `adzones` [待补充业务语义] |
| `data.runtimePayload.adzones[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.runtimePayload.adzones[].adzoneId` | `String` | 关联对象编号 `adzoneId` [待补充业务语义] |
| `data.runtimePayload.adzones[].adzoneName` | `String` | 业务字段 `adzoneName` [待补充业务语义] |
| `data.runtimePayload.adzones[].adzoneType` | `String` | 业务字段 `adzoneType` [待补充业务语义] |
| `data.runtimePayload.adzones[].relationType` | `String` | 业务字段 `relationType` [待补充业务语义] |
| `data.runtimePayload.adzones[].relationId` | `Long` | 关联对象编号 `relationId` [待补充业务语义] |
| `data.runtimePayload.adzones[].externalRelationId` | `String` | 关联对象编号 `externalRelationId` [待补充业务语义] |
| `data.runtimePayload.adzones[].externalSpecialId` | `String` | 关联对象编号 `externalSpecialId` [待补充业务语义] |
| `data.runtimePayload.adzones[].isDefault` | `Integer` | 业务字段 `isDefault` [待补充业务语义] |
| `data.runtimePayload.adzones[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.runtimePayload.rebateRules` | `List<CpsOnboardingRebateRule>` | 业务字段 `rebateRules` [待补充业务语义] |
| `data.runtimePayload.rebateRules[].memberId` | `Long` | 会员编号 |
| `data.runtimePayload.rebateRules[].memberLevelId` | `Long` | 关联对象编号 `memberLevelId` [待补充业务语义] |
| `data.runtimePayload.rebateRules[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.runtimePayload.rebateRules[].rebateRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.runtimePayload.rebateRules[].minRebateAmount` | `BigDecimal` | 业务字段 `minRebateAmount` [待补充业务语义] |
| `data.runtimePayload.rebateRules[].maxRebateAmount` | `BigDecimal` | 业务字段 `maxRebateAmount` [待补充业务语义] |
| `data.runtimePayload.rebateRules[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.runtimePayload.rebateRules[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
| `data.draftPayload` | `CpsPlatformOnboardingPayloadRespVO` | 当前草稿配置 |
| `data.draftPayload.platform` | `CpsOnboardingPlatformRespVO` | 业务字段 `platform` [待补充业务语义] |
| `data.draftPayload.platform.id` | `Long` | 主键编号 |
| `data.draftPayload.platform.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.draftPayload.platform.platformName` | `String` | 业务字段 `platformName` [待补充业务语义] |
| `data.draftPayload.platform.platformLogo` | `String` | 业务字段 `platformLogo` [待补充业务语义] |
| `data.draftPayload.platform.defaultAdzoneId` | `String` | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `data.draftPayload.platform.platformServiceRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.draftPayload.platform.sort` | `Integer` | 排序值 |
| `data.draftPayload.platform.status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.draftPayload.platform.extraConfigConfigured` | `Boolean` | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `data.draftPayload.platform.remark` | `String` | 备注说明 |
| `data.draftPayload.platform.activeVendorCode` | `String` | 业务字段 `activeVendorCode` [待补充业务语义] |
| `data.draftPayload.primaryVendorCode` | `String` | 业务字段 `primaryVendorCode` [待补充业务语义] |
| `data.draftPayload.runtimeDefaultAdzoneId` | `String` | 关联对象编号 `runtimeDefaultAdzoneId` [待补充业务语义] |
| `data.draftPayload.vendors` | `List<CpsOnboardingVendorRespVO>` | 业务字段 `vendors` [待补充业务语义] |
| `data.draftPayload.vendors[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data.draftPayload.vendors[].vendorName` | `String` | 业务字段 `vendorName` [待补充业务语义] |
| `data.draftPayload.vendors[].vendorType` | `String` | 业务字段 `vendorType` [待补充业务语义] |
| `data.draftPayload.vendors[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.draftPayload.vendors[].apiBaseUrl` | `String` | 业务字段 `apiBaseUrl` [待补充业务语义] |
| `data.draftPayload.vendors[].appKeyConfigured` | `Boolean` | 业务字段 `appKeyConfigured` [待补充业务语义] |
| `data.draftPayload.vendors[].appSecretConfigured` | `Boolean` | 业务字段 `appSecretConfigured` [待补充业务语义] |
| `data.draftPayload.vendors[].authTokenConfigured` | `Boolean` | 业务字段 `authTokenConfigured` [待补充业务语义] |
| `data.draftPayload.vendors[].defaultAdzoneId` | `String` | 关联对象编号 `defaultAdzoneId` [待补充业务语义] |
| `data.draftPayload.vendors[].extraConfigConfigured` | `Boolean` | 业务字段 `extraConfigConfigured` [待补充业务语义] |
| `data.draftPayload.vendors[].configuredFields` | `List<String>` | 业务字段 `configuredFields` [待补充业务语义]；默认 `List.of()` |
| `data.draftPayload.vendors[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
| `data.draftPayload.vendors[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.draftPayload.vendors[].remark` | `String` | 备注说明 |
| `data.draftPayload.adzones` | `List<CpsOnboardingAdzone>` | 业务字段 `adzones` [待补充业务语义] |
| `data.draftPayload.adzones[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.draftPayload.adzones[].adzoneId` | `String` | 关联对象编号 `adzoneId` [待补充业务语义] |
| `data.draftPayload.adzones[].adzoneName` | `String` | 业务字段 `adzoneName` [待补充业务语义] |
| `data.draftPayload.adzones[].adzoneType` | `String` | 业务字段 `adzoneType` [待补充业务语义] |
| `data.draftPayload.adzones[].relationType` | `String` | 业务字段 `relationType` [待补充业务语义] |
| `data.draftPayload.adzones[].relationId` | `Long` | 关联对象编号 `relationId` [待补充业务语义] |
| `data.draftPayload.adzones[].externalRelationId` | `String` | 关联对象编号 `externalRelationId` [待补充业务语义] |
| `data.draftPayload.adzones[].externalSpecialId` | `String` | 关联对象编号 `externalSpecialId` [待补充业务语义] |
| `data.draftPayload.adzones[].isDefault` | `Integer` | 业务字段 `isDefault` [待补充业务语义] |
| `data.draftPayload.adzones[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.draftPayload.rebateRules` | `List<CpsOnboardingRebateRule>` | 业务字段 `rebateRules` [待补充业务语义] |
| `data.draftPayload.rebateRules[].memberId` | `Long` | 会员编号 |
| `data.draftPayload.rebateRules[].memberLevelId` | `Long` | 关联对象编号 `memberLevelId` [待补充业务语义] |
| `data.draftPayload.rebateRules[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.draftPayload.rebateRules[].rebateRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.draftPayload.rebateRules[].minRebateAmount` | `BigDecimal` | 业务字段 `minRebateAmount` [待补充业务语义] |
| `data.draftPayload.rebateRules[].maxRebateAmount` | `BigDecimal` | 业务字段 `maxRebateAmount` [待补充业务语义] |
| `data.draftPayload.rebateRules[].status` | `Integer` | 状态码 [具体枚举见业务模块说明] |
| `data.draftPayload.rebateRules[].priority` | `Integer` | 业务字段 `priority` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "platformCode": "taobao",
  "draftVersion": 100,
  "configFingerprint": "example",
  "enableAfterPublish": true
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1001,
    "platformCode": "taobao",
    "mode": "example",
    "draftVersion": 100,
    "configFingerprint": "example",
    "validatedFingerprint": "example",
    "status": "SUCCESS",
    "checkSummary": "example",
    "validatedAt": 1764576000000,
    "publishedAt": 1764576000000,
    "payload": {
      "platform": {
        "id": 1001,
        "platformCode": "taobao",
        "platformName": "taobao",
        "platformLogo": "taobao",
        "defaultAdzoneId": "example",
        "platformServiceRate": 0.15,
        "sort": 1,
        "status": 1,
        "extraConfigConfigured": true,
        "remark": "example",
        "activeVendorCode": "dataoke"
      },
      "primaryVendorCode": "dataoke",
      "runtimeDefaultAdzoneId": "example",
      "vendors": [
        {
          "vendorCode": "dataoke",
          "vendorName": "dataoke",
          "vendorType": "dataoke",
          "platformCode": "taobao",
          "apiBaseUrl": "https://s.click.taobao.com/demo123",
          "appKeyConfigured": true,
          "appSecretConfigured": true,
          "authTokenConfigured": true,
          "defaultAdzoneId": "example",
          "extraConfigConfigured": true,
          "configuredFields": [],
          "priority": 1,
          "status": 1,
          "remark": "example"
        }
      ],
      "adzones": [
        {
          "platformCode": "taobao",
          "adzoneId": "example",
          "adzoneName": "示例名称",
          "adzoneType": "example",
          "relationType": "example",
          "relationId": 1001,
          "externalRelationId": "example",
          "externalSpecialId": "example",
          "isDefault": 1,
          "status": 1
        }
      ],
      "rebateRules": [
        {
          "memberId": 1001,
          "memberLevelId": 1001,
          "platformCode": "taobao",
          "rebateRate": 0.15,
          "minRebateAmount": 19.9,
          "maxRebateAmount": 19.9,
          "status": 1,
          "priority": 1
        }
      ]
    },
    "runtimePayload": {
      "platform": {
        "id": 1001,
        "platformCode": "taobao",
        "platformName": "taobao",
        "platformLogo": "taobao",
        "defaultAdzoneId": "example",
        "platformServiceRate": 0.15,
        "sort": 1,
        "status": 1,
        "extraConfigConfigured": true,
        "remark": "example",
        "activeVendorCode": "dataoke"
      },
      "primaryVendorCode": "dataoke",
      "runtimeDefaultAdzoneId": "example",
      "vendors": [
        {
          "vendorCode": "dataoke",
          "vendorName": "dataoke",
          "vendorType": "dataoke",
          "platformCode": "taobao",
          "apiBaseUrl": "https://s.click.taobao.com/demo123",
          "appKeyConfigured": true,
          "appSecretConfigured": true,
          "authTokenConfigured": true,
          "defaultAdzoneId": "example",
          "extraConfigConfigured": true,
          "configuredFields": [],
          "priority": 1,
          "status": 1,
          "remark": "example"
        }
      ],
      "adzones": [
        {
          "platformCode": "taobao",
          "adzoneId": "example",
          "adzoneName": "示例名称",
          "adzoneType": "example",
          "relationType": "example",
          "relationId": 1001,
          "externalRelationId": "example",
          "externalSpecialId": "example",
          "isDefault": 1,
          "status": 1
        }
      ],
      "rebateRules": [
        {
          "memberId": 1001,
          "memberLevelId": 1001,
          "platformCode": "taobao",
          "rebateRate": 0.15,
          "minRebateAmount": 19.9,
          "maxRebateAmount": 19.9,
          "status": 1,
          "priority": 1
        }
      ]
    },
    "draftPayload": {
      "platform": {
        "id": 1001,
        "platformCode": "taobao",
        "platformName": "taobao",
        "platformLogo": "taobao",
        "defaultAdzoneId": "example",
        "platformServiceRate": 0.15,
        "sort": 1,
        "status": 1,
        "extraConfigConfigured": true,
        "remark": "example",
        "activeVendorCode": "dataoke"
      },
      "primaryVendorCode": "dataoke",
      "runtimeDefaultAdzoneId": "example",
      "vendors": [
        {
          "vendorCode": "dataoke",
          "vendorName": "dataoke",
          "vendorType": "dataoke",
          "platformCode": "taobao",
          "apiBaseUrl": "https://s.click.taobao.com/demo123",
          "appKeyConfigured": true,
          "appSecretConfigured": true,
          "authTokenConfigured": true,
          "defaultAdzoneId": "example",
          "extraConfigConfigured": true,
          "configuredFields": [],
          "priority": 1,
          "status": 1,
          "remark": "example"
        }
      ],
      "adzones": [
        {
          "platformCode": "taobao",
          "adzoneId": "example",
          "adzoneName": "示例名称",
          "adzoneType": "example",
          "relationType": "example",
          "relationId": 1001,
          "externalRelationId": "example",
          "externalSpecialId": "example",
          "isDefault": 1,
          "status": 1
        }
      ],
      "rebateRules": [
        {
          "memberId": 1001,
          "memberLevelId": 1001,
          "platformCode": "taobao",
          "rebateRate": 0.15,
          "minRebateAmount": 19.9,
          "maxRebateAmount": 19.9,
          "status": 1,
          "priority": 1
        }
      ]
    }
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：平台接入引导状态机：`DRAFT` -> `VALIDATING` -> `READY` / `FAILED` -> `PUBLISHED`；发布前要求连通性测试通过且草稿配置与已检测配置一致（否则报错 `1100017003`/`1100017005`），草稿更新受乐观锁版本校验（`1100017001`）。

#### 1.6.2.9 启用已发布平台

- **接口名称与用途**：启用已发布平台
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/platform-onboarding/enable`
- **源码定位**：`CpsPlatformOnboardingController#enable`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/onboarding/CpsPlatformOnboardingController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform-onboarding:publish')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "platformCode": "taobao"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：平台接入引导状态机：`DRAFT` -> `VALIDATING` -> `READY` / `FAILED` -> `PUBLISHED`；发布前要求连通性测试通过且草稿配置与已检测配置一致（否则报错 `1100017003`/`1100017005`），草稿更新受乐观锁版本校验（`1100017001`）。

#### 1.6.2.10 停用平台

- **接口名称与用途**：停用平台
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/platform-onboarding/disable`
- **源码定位**：`CpsPlatformOnboardingController#disable`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/onboarding/CpsPlatformOnboardingController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform-onboarding:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "platformCode": "taobao"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：平台接入引导状态机：`DRAFT` -> `VALIDATING` -> `READY` / `FAILED` -> `PUBLISHED`；发布前要求连通性测试通过且草稿配置与已检测配置一致（否则报错 `1100017003`/`1100017005`），草稿更新受乐观锁版本校验（`1100017001`）。

#### 1.6.2.11 删除已停用平台配置包

- **接口名称与用途**：删除已停用平台配置包
- **HTTP 方法与完整路径**：`DELETE /admin-api/cps/platform-onboarding/delete`
- **源码定位**：`CpsPlatformOnboardingController#delete`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/onboarding/CpsPlatformOnboardingController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform-onboarding:delete')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Query | `String` | 是 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```http
DELETE /admin-api/cps/platform-onboarding/delete?platformCode=taobao
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：平台接入引导状态机：`DRAFT` -> `VALIDATING` -> `READY` / `FAILED` -> `PUBLISHED`；发布前要求连通性测试通过且草稿配置与已检测配置一致（否则报错 `1100017003`/`1100017005`），草稿更新受乐观锁版本校验（`1100017001`）。

#### 1.6.2.12 获取已注册平台能力

- **接口名称与用途**：获取已注册平台能力
- **HTTP 方法与完整路径**：`GET /admin-api/cps/platform-onboarding/platform-capabilities`
- **源码定位**：`CpsPlatformOnboardingController#platformCapabilities`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/onboarding/CpsPlatformOnboardingController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform-onboarding:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Query | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
- **响应体结构表**：统一响应包装 `CommonResult<List<CpsPlatformCapabilityRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpsPlatformCapabilityRespVO>` | 返回列表 |
| `data[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data[].platformName` | `String` | 业务字段 `platformName` [待补充业务语义] |
| `data[].capabilities` | `List<String>` | 业务字段 `capabilities` [待补充业务语义] |
| `data[].vendors` | `List<CpsVendorDescriptorRespVO>` | 业务字段 `vendors` [待补充业务语义] |
| `data[].vendors[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data[].vendors[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data[].vendors[].vendorType` | `String` | 业务字段 `vendorType` [待补充业务语义] |
| `data[].vendors[].capabilities` | `List<String>` | 业务字段 `capabilities` [待补充业务语义] |
| `data[].vendors[].configSchema` | `CpsVendorConfigSchema` | 业务字段 `configSchema` [待补充业务语义] |
| `data[].vendors[].configSchema.fields` | `List<CpsVendorConfigField>` | 业务字段 `fields` [待补充业务语义] |
| `data[].vendors[].governancePolicy` | `CpsVendorGovernancePolicy` | 业务字段 `governancePolicy` [待补充业务语义] |
| `data[].vendors[].governancePolicy.timeoutMillis` | `int` | 业务字段 `timeoutMillis` [待补充业务语义] |
| `data[].vendors[].governancePolicy.rateLimitPerMinute` | `int` | 业务字段 `rateLimitPerMinute` [待补充业务语义] |
| `data[].vendors[].governancePolicy.circuitBreakerFailureThreshold` | `int` | 业务字段 `circuitBreakerFailureThreshold` [待补充业务语义] |
| `data[].vendors[].governancePolicy.circuitBreakerOpenMillis` | `int` | 业务字段 `circuitBreakerOpenMillis` [待补充业务语义] |
| `data[].vendors[].governancePolicy.tokenRefreshSupported` | `boolean` | 业务字段 `tokenRefreshSupported` [待补充业务语义] |
| `data[].vendors[].governancePolicy.metricsEnabled` | `boolean` | 业务字段 `metricsEnabled` [待补充业务语义] |
| `data[].vendors[].governancePolicy.maskedDiagnosticsEnabled` | `boolean` | 业务字段 `maskedDiagnosticsEnabled` [待补充业务语义] |
| `data[].vendors[].governancePolicy.retryPolicy` | `CpsVendorRetryPolicy` | 业务字段 `retryPolicy` [待补充业务语义] |
| `data[].vendors[].sdkModule` | `String` | 业务字段 `sdkModule` [待补充业务语义] |
| `data[].vendors[].version` | `String` | 业务字段 `version` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/platform-onboarding/platform-capabilities?platformCode=taobao
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "platformCode": "taobao",
      "platformName": "taobao",
      "capabilities": [
        "example"
      ],
      "vendors": [
        {
          "vendorCode": "dataoke",
          "platformCode": "taobao",
          "vendorType": "dataoke",
          "capabilities": [
            "example"
          ],
          "configSchema": {
            "fields": []
          },
          "governancePolicy": {
            "timeoutMillis": 1,
            "rateLimitPerMinute": 1500,
            "circuitBreakerFailureThreshold": 1,
            "circuitBreakerOpenMillis": 1,
            "tokenRefreshSupported": true,
            "metricsEnabled": true,
            "maskedDiagnosticsEnabled": true,
            "retryPolicy": null
          },
          "sdkModule": "example",
          "version": "example"
        }
      ]
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：平台接入引导状态机：`DRAFT` -> `VALIDATING` -> `READY` / `FAILED` -> `PUBLISHED`；发布前要求连通性测试通过且草稿配置与已检测配置一致（否则报错 `1100017003`/`1100017005`），草稿更新受乐观锁版本校验（`1100017001`）。

#### 1.6.2.13 获取供应商能力描述符

- **接口名称与用途**：获取供应商能力描述符
- **HTTP 方法与完整路径**：`GET /admin-api/cps/platform-onboarding/vendor-descriptors`
- **源码定位**：`CpsPlatformOnboardingController#vendorDescriptors`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/onboarding/CpsPlatformOnboardingController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform-onboarding:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Query | `String` | 否 | 无 | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
- **响应体结构表**：统一响应包装 `CommonResult<List<CpsVendorDescriptorRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpsVendorDescriptorRespVO>` | 返回列表 |
| `data[].vendorCode` | `String` | API 供应商编码（`dataoke`/`haodanku`/`jutuike`/`official` 等） |
| `data[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data[].vendorType` | `String` | 业务字段 `vendorType` [待补充业务语义] |
| `data[].capabilities` | `List<String>` | 业务字段 `capabilities` [待补充业务语义] |
| `data[].configSchema` | `CpsVendorConfigSchema` | 业务字段 `configSchema` [待补充业务语义] |
| `data[].configSchema.fields` | `List<CpsVendorConfigField>` | 业务字段 `fields` [待补充业务语义] |
| `data[].configSchema.fields[].name` | `String` | 名称 |
| `data[].configSchema.fields[].required` | `boolean` | 业务字段 `required` [待补充业务语义] |
| `data[].configSchema.fields[].sensitive` | `boolean` | 业务字段 `sensitive` [待补充业务语义] |
| `data[].governancePolicy` | `CpsVendorGovernancePolicy` | 业务字段 `governancePolicy` [待补充业务语义] |
| `data[].governancePolicy.timeoutMillis` | `int` | 业务字段 `timeoutMillis` [待补充业务语义] |
| `data[].governancePolicy.rateLimitPerMinute` | `int` | 业务字段 `rateLimitPerMinute` [待补充业务语义] |
| `data[].governancePolicy.circuitBreakerFailureThreshold` | `int` | 业务字段 `circuitBreakerFailureThreshold` [待补充业务语义] |
| `data[].governancePolicy.circuitBreakerOpenMillis` | `int` | 业务字段 `circuitBreakerOpenMillis` [待补充业务语义] |
| `data[].governancePolicy.tokenRefreshSupported` | `boolean` | 业务字段 `tokenRefreshSupported` [待补充业务语义] |
| `data[].governancePolicy.metricsEnabled` | `boolean` | 业务字段 `metricsEnabled` [待补充业务语义] |
| `data[].governancePolicy.maskedDiagnosticsEnabled` | `boolean` | 业务字段 `maskedDiagnosticsEnabled` [待补充业务语义] |
| `data[].governancePolicy.retryPolicy` | `CpsVendorRetryPolicy` | 业务字段 `retryPolicy` [待补充业务语义] |
| `data[].governancePolicy.retryPolicy.maxAttempts` | `int` | 业务字段 `maxAttempts` [待补充业务语义] |
| `data[].governancePolicy.retryPolicy.initialBackoffMillis` | `int` | 业务字段 `initialBackoffMillis` [待补充业务语义] |
| `data[].governancePolicy.retryPolicy.maxBackoffMillis` | `int` | 业务字段 `maxBackoffMillis` [待补充业务语义] |
| `data[].governancePolicy.retryPolicy.idempotentOnly` | `boolean` | 业务字段 `idempotentOnly` [待补充业务语义] |
| `data[].governancePolicy.retryPolicy.retryOnTimeout` | `boolean` | 业务字段 `retryOnTimeout` [待补充业务语义] |
| `data[].governancePolicy.retryPolicy.retryOnRateLimit` | `boolean` | 业务字段 `retryOnRateLimit` [待补充业务语义] |
| `data[].governancePolicy.retryPolicy.retryOnBusinessError` | `boolean` | 业务字段 `retryOnBusinessError` [待补充业务语义] |
| `data[].sdkModule` | `String` | 业务字段 `sdkModule` [待补充业务语义] |
| `data[].version` | `String` | 业务字段 `version` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/platform-onboarding/vendor-descriptors?platformCode=taobao
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "vendorCode": "dataoke",
      "platformCode": "taobao",
      "vendorType": "dataoke",
      "capabilities": [
        "example"
      ],
      "configSchema": {
        "fields": [
          {
            "name": "示例名称",
            "required": true,
            "sensitive": true
          }
        ]
      },
      "governancePolicy": {
        "timeoutMillis": 1,
        "rateLimitPerMinute": 1500,
        "circuitBreakerFailureThreshold": 1,
        "circuitBreakerOpenMillis": 1,
        "tokenRefreshSupported": true,
        "metricsEnabled": true,
        "maskedDiagnosticsEnabled": true,
        "retryPolicy": {
          "maxAttempts": 1,
          "initialBackoffMillis": 1,
          "maxBackoffMillis": 1,
          "idempotentOnly": true,
          "retryOnTimeout": true,
          "retryOnRateLimit": true,
          "retryOnBusinessError": true
        }
      },
      "sdkModule": "example",
      "version": "example"
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：平台接入引导状态机：`DRAFT` -> `VALIDATING` -> `READY` / `FAILED` -> `PUBLISHED`；发布前要求连通性测试通过且草稿配置与已检测配置一致（否则报错 `1100017003`/`1100017005`），草稿更新受乐观锁版本校验（`1100017001`）。

### 1.6.3 CpsApiVendorController（管理后台 - CPS API供应商配置）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/vendor/CpsApiVendorController.java` ｜ 接口数：**7**

#### 1.6.3.1 创建API供应商配置

- **接口名称与用途**：创建API供应商配置
- **HTTP 方法与完整路径**：`POST /admin-api/cps/api-vendor/create`
- **源码定位**：`CpsApiVendorController#createVendor`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/vendor/CpsApiVendorController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:api-vendor:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键ID（更新时必填） |
| `vendorCode` | Body | `String` | 是 | @NotBlank(供应商编码不能为空) | 供应商编码 |
| `vendorName` | Body | `String` | 是 | @NotBlank(供应商名称不能为空) | 供应商名称 |
| `vendorType` | Body | `String` | 是 | @NotBlank(供应商类型不能为空) | 供应商类型 |
| `platformCode` | Body | `String` | 是 | @NotBlank(电商平台编码不能为空) | 电商平台编码 |
| `appKey` | Body | `String` | 否 | 无 | API Key |
| `appSecret` | Body | `String` | 否 | 无 | API Secret（新增时必填；更新时留空表示不修改） |
| `apiBaseUrl` | Body | `String` | 否 | 无 | API基础URL |
| `authToken` | Body | `String` | 否 | 无 | 授权令牌 |
| `defaultAdzoneId` | Body | `String` | 否 | 无 | 默认推广位ID |
| `extraConfig` | Body | `String` | 否 | 无 | 扩展配置（JSON格式） |
| `priority` | Body | `Integer` | 否 | 无 | 优先级 |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空) | 状态 |
| `remark` | Body | `String` | 否 | 无 | 备注 |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1,
  "vendorCode": "dataoke",
  "vendorName": "大淘客",
  "vendorType": "aggregator",
  "platformCode": "taobao",
  "appKey": "5vxxx",
  "appSecret": "9fxxx",
  "apiBaseUrl": "https://openapi.dataoke.com/api",
  "authToken": "xxx",
  "defaultAdzoneId": "mm_xxx_xxx_xxx",
  "extraConfig": "{}",
  "priority": 0,
  "status": 1,
  "remark": "大淘客-淘宝配置"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：启用供应商前须通过能力验收，否则返回 `1100013004`（`VENDOR_CAPABILITY_NOT_READY`）；同租户下供应商+平台组合唯一。

#### 1.6.3.2 更新API供应商配置

- **接口名称与用途**：更新API供应商配置
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/api-vendor/update`
- **源码定位**：`CpsApiVendorController#updateVendor`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/vendor/CpsApiVendorController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:api-vendor:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键ID（更新时必填） |
| `vendorCode` | Body | `String` | 是 | @NotBlank(供应商编码不能为空) | 供应商编码 |
| `vendorName` | Body | `String` | 是 | @NotBlank(供应商名称不能为空) | 供应商名称 |
| `vendorType` | Body | `String` | 是 | @NotBlank(供应商类型不能为空) | 供应商类型 |
| `platformCode` | Body | `String` | 是 | @NotBlank(电商平台编码不能为空) | 电商平台编码 |
| `appKey` | Body | `String` | 否 | 无 | API Key |
| `appSecret` | Body | `String` | 否 | 无 | API Secret（新增时必填；更新时留空表示不修改） |
| `apiBaseUrl` | Body | `String` | 否 | 无 | API基础URL |
| `authToken` | Body | `String` | 否 | 无 | 授权令牌 |
| `defaultAdzoneId` | Body | `String` | 否 | 无 | 默认推广位ID |
| `extraConfig` | Body | `String` | 否 | 无 | 扩展配置（JSON格式） |
| `priority` | Body | `Integer` | 否 | 无 | 优先级 |
| `status` | Body | `Integer` | 是 | @NotNull(状态不能为空) | 状态 |
| `remark` | Body | `String` | 否 | 无 | 备注 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "id": 1,
  "vendorCode": "dataoke",
  "vendorName": "大淘客",
  "vendorType": "aggregator",
  "platformCode": "taobao",
  "appKey": "5vxxx",
  "appSecret": "9fxxx",
  "apiBaseUrl": "https://openapi.dataoke.com/api",
  "authToken": "xxx",
  "defaultAdzoneId": "mm_xxx_xxx_xxx",
  "extraConfig": "{}",
  "priority": 0,
  "status": 1,
  "remark": "大淘客-淘宝配置"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：启用供应商前须通过能力验收，否则返回 `1100013004`（`VENDOR_CAPABILITY_NOT_READY`）；同租户下供应商+平台组合唯一。

#### 1.6.3.3 删除API供应商配置

- **接口名称与用途**：删除API供应商配置
- **HTTP 方法与完整路径**：`DELETE /admin-api/cps/api-vendor/delete`
- **源码定位**：`CpsApiVendorController#deleteVendor`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/vendor/CpsApiVendorController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:api-vendor:delete')")`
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
DELETE /admin-api/cps/api-vendor/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：启用供应商前须通过能力验收，否则返回 `1100013004`（`VENDOR_CAPABILITY_NOT_READY`）；同租户下供应商+平台组合唯一。

#### 1.6.3.4 获取API供应商配置

- **接口名称与用途**：获取API供应商配置
- **HTTP 方法与完整路径**：`GET /admin-api/cps/api-vendor/get`
- **源码定位**：`CpsApiVendorController#getVendor`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/vendor/CpsApiVendorController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:api-vendor:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsApiVendorRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsApiVendorRespVO` | 返回对象 |
| `data.id` | `Long` | 主键ID |
| `data.vendorCode` | `String` | 供应商编码 |
| `data.vendorName` | `String` | 供应商名称 |
| `data.vendorType` | `String` | 供应商类型 |
| `data.platformCode` | `String` | 电商平台编码 |
| `data.appKey` | `String` | API Key |
| `data.apiBaseUrl` | `String` | API基础URL |
| `data.authToken` | `String` | 授权令牌 |
| `data.defaultAdzoneId` | `String` | 默认推广位ID |
| `data.extraConfig` | `String` | 扩展配置（JSON格式） |
| `data.priority` | `Integer` | 优先级 |
| `data.status` | `Integer` | 状态 |
| `data.remark` | `String` | 备注 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/api-vendor/get?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1,
    "vendorCode": "dataoke",
    "vendorName": "大淘客",
    "vendorType": "aggregator",
    "platformCode": "taobao",
    "appKey": "5vxxx",
    "apiBaseUrl": "https://openapi.dataoke.com/api",
    "authToken": "xxx",
    "defaultAdzoneId": "mm_xxx_xxx_xxx",
    "extraConfig": "{}",
    "priority": 0,
    "status": 1,
    "remark": "大淘客-淘宝配置",
    "createTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：启用供应商前须通过能力验收，否则返回 `1100013004`（`VENDOR_CAPABILITY_NOT_READY`）；同租户下供应商+平台组合唯一。

#### 1.6.3.5 获取API供应商配置分页

- **接口名称与用途**：获取API供应商配置分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/api-vendor/page`
- **源码定位**：`CpsApiVendorController#getVendorPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/vendor/CpsApiVendorController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:api-vendor:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `vendorCode` | Query | `String` | 否 | 无 | 供应商编码 |
| `vendorName` | Query | `String` | 否 | 无 | 供应商名称 |
| `vendorType` | Query | `String` | 否 | 无 | 供应商类型 |
| `platformCode` | Query | `String` | 否 | 无 | 电商平台编码 |
| `status` | Query | `Integer` | 否 | 无 | 状态 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsApiVendorRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsApiVendorRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键ID |
| `data.list[].vendorCode` | `String` | 供应商编码 |
| `data.list[].vendorName` | `String` | 供应商名称 |
| `data.list[].vendorType` | `String` | 供应商类型 |
| `data.list[].platformCode` | `String` | 电商平台编码 |
| `data.list[].appKey` | `String` | API Key |
| `data.list[].apiBaseUrl` | `String` | API基础URL |
| `data.list[].authToken` | `String` | 授权令牌 |
| `data.list[].defaultAdzoneId` | `String` | 默认推广位ID |
| `data.list[].extraConfig` | `String` | 扩展配置（JSON格式） |
| `data.list[].priority` | `Integer` | 优先级 |
| `data.list[].status` | `Integer` | 状态 |
| `data.list[].remark` | `String` | 备注 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/api-vendor/page?pageNo=1&pageSize=10&vendorCode=dataoke&vendorName=大淘客&vendorType=aggregator&platformCode=taobao
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1,
        "vendorCode": "dataoke",
        "vendorName": "大淘客",
        "vendorType": "aggregator",
        "platformCode": "taobao",
        "appKey": "5vxxx",
        "apiBaseUrl": "https://openapi.dataoke.com/api",
        "authToken": "xxx",
        "defaultAdzoneId": "mm_xxx_xxx_xxx",
        "extraConfig": "{}",
        "priority": 0,
        "status": 1,
        "remark": "大淘客-淘宝配置",
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：启用供应商前须通过能力验收，否则返回 `1100013004`（`VENDOR_CAPABILITY_NOT_READY`）；同租户下供应商+平台组合唯一。

#### 1.6.3.6 获取已启用的供应商列表

- **接口名称与用途**：获取已启用的供应商列表
- **HTTP 方法与完整路径**：`GET /admin-api/cps/api-vendor/list-enabled`
- **源码定位**：`CpsApiVendorController#getEnabledVendorList`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/vendor/CpsApiVendorController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:api-vendor:query')")`
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<CpsApiVendorRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpsApiVendorRespVO>` | 返回列表 |
| `data[].id` | `Long` | 主键ID |
| `data[].vendorCode` | `String` | 供应商编码 |
| `data[].vendorName` | `String` | 供应商名称 |
| `data[].vendorType` | `String` | 供应商类型 |
| `data[].platformCode` | `String` | 电商平台编码 |
| `data[].appKey` | `String` | API Key |
| `data[].apiBaseUrl` | `String` | API基础URL |
| `data[].authToken` | `String` | 授权令牌 |
| `data[].defaultAdzoneId` | `String` | 默认推广位ID |
| `data[].extraConfig` | `String` | 扩展配置（JSON格式） |
| `data[].priority` | `Integer` | 优先级 |
| `data[].status` | `Integer` | 状态 |
| `data[].remark` | `String` | 备注 |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/api-vendor/list-enabled
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1,
      "vendorCode": "dataoke",
      "vendorName": "大淘客",
      "vendorType": "aggregator",
      "platformCode": "taobao",
      "appKey": "5vxxx",
      "apiBaseUrl": "https://openapi.dataoke.com/api",
      "authToken": "xxx",
      "defaultAdzoneId": "mm_xxx_xxx_xxx",
      "extraConfig": "{}",
      "priority": 0,
      "status": 1,
      "remark": "大淘客-淘宝配置",
      "createTime": 1764576000000
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：启用供应商前须通过能力验收，否则返回 `1100013004`（`VENDOR_CAPABILITY_NOT_READY`）；同租户下供应商+平台组合唯一。

#### 1.6.3.7 获取指定平台的供应商列表

- **接口名称与用途**：获取指定平台的供应商列表
- **HTTP 方法与完整路径**：`GET /admin-api/cps/api-vendor/list-by-platform`
- **源码定位**：`CpsApiVendorController#getVendorsByPlatform`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/vendor/CpsApiVendorController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:api-vendor:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Query | `String` | 是 | 无 | 平台编码 |
- **响应体结构表**：统一响应包装 `CommonResult<List<CpsApiVendorRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpsApiVendorRespVO>` | 返回列表 |
| `data[].id` | `Long` | 主键ID |
| `data[].vendorCode` | `String` | 供应商编码 |
| `data[].vendorName` | `String` | 供应商名称 |
| `data[].vendorType` | `String` | 供应商类型 |
| `data[].platformCode` | `String` | 电商平台编码 |
| `data[].appKey` | `String` | API Key |
| `data[].apiBaseUrl` | `String` | API基础URL |
| `data[].authToken` | `String` | 授权令牌 |
| `data[].defaultAdzoneId` | `String` | 默认推广位ID |
| `data[].extraConfig` | `String` | 扩展配置（JSON格式） |
| `data[].priority` | `Integer` | 优先级 |
| `data[].status` | `Integer` | 状态 |
| `data[].remark` | `String` | 备注 |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/api-vendor/list-by-platform?platformCode=taobao
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1,
      "vendorCode": "dataoke",
      "vendorName": "大淘客",
      "vendorType": "aggregator",
      "platformCode": "taobao",
      "appKey": "5vxxx",
      "apiBaseUrl": "https://openapi.dataoke.com/api",
      "authToken": "xxx",
      "defaultAdzoneId": "mm_xxx_xxx_xxx",
      "extraConfig": "{}",
      "priority": 0,
      "status": 1,
      "remark": "大淘客-淘宝配置",
      "createTime": 1764576000000
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：启用供应商前须通过能力验收，否则返回 `1100013004`（`VENDOR_CAPABILITY_NOT_READY`）；同租户下供应商+平台组合唯一。

### 1.6.4 CpsAdzoneController（管理后台 - CPS推广位）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/adzone/CpsAdzoneController.java` ｜ 接口数：**11**

#### 1.6.4.1 创建推广位

- **接口名称与用途**：创建推广位
- **HTTP 方法与完整路径**：`POST /admin-api/cps/adzone/create`
- **源码定位**：`CpsAdzoneController#createAdzone`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/adzone/CpsAdzoneController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:adzone:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键ID |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `adzoneId` | Body | `String` | 是 | @NotBlank(推广位ID不能为空) | 推广位ID |
| `adzoneName` | Body | `String` | 否 | 无 | 推广位名称 |
| `adzoneType` | Body | `String` | 否 | @InEnum(CpsAdzoneTypeEnum) | 推广位类型：general(通用)/channel(渠道专属)/member(用户专属)；枚举 `CpsAdzoneTypeEnum`: `general`(通用) / `channel`(渠道专属) / `member`(用户专属) |
| `relationType` | Body | `String` | 否 | 无 | 关联类型（自动同步自 adzoneType） |
| `relationId` | Body | `Long` | 否 | 无 | 关联ID（channel/member 类型时必填） |
| `externalRelationId` | Body | `String` | 否 | 无 | 淘宝联盟渠道关系ID（渠道专属 PID 使用） |
| `externalSpecialId` | Body | `String` | 否 | 无 | 淘宝联盟会员运营ID（用户专属 PID 使用） |
| `isDefault` | Body | `Integer` | 否 | 无 | 是否默认 |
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
  "id": 1,
  "platformCode": "taobao",
  "adzoneId": "example",
  "adzoneName": "示例名称",
  "adzoneType": "general",
  "relationType": "example",
  "relationId": 1001,
  "externalRelationId": "example",
  "externalSpecialId": "example",
  "isDefault": 0,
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

#### 1.6.4.2 批量创建推广位

- **接口名称与用途**：批量创建推广位
- **HTTP 方法与完整路径**：`POST /admin-api/cps/adzone/batch-create`
- **源码定位**：`CpsAdzoneController#batchCreateAdzones`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/adzone/CpsAdzoneController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:adzone:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `items` | Body | `List<CpsAdzoneSaveReqVO>` | 是 | @NotEmpty(推广位创建项不能为空), @Size(max = 50, message = "单次最多创建 50 个推广位"), @Valid | 推广位创建项，最多 50 条 |
| `items[].id` | Body | `Long` | 否 | 无 | 主键ID |
| `items[].platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `items[].adzoneId` | Body | `String` | 是 | @NotBlank(推广位ID不能为空) | 推广位ID |
| `items[].adzoneName` | Body | `String` | 否 | 无 | 推广位名称 |
| `items[].adzoneType` | Body | `String` | 否 | @InEnum(CpsAdzoneTypeEnum) | 推广位类型：general(通用)/channel(渠道专属)/member(用户专属)；枚举 `CpsAdzoneTypeEnum`: `general`(通用) / `channel`(渠道专属) / `member`(用户专属) |
| `items[].relationType` | Body | `String` | 否 | 无 | 关联类型（自动同步自 adzoneType） |
| `items[].relationId` | Body | `Long` | 否 | 无 | 关联ID（channel/member 类型时必填） |
| `items[].externalRelationId` | Body | `String` | 否 | 无 | 淘宝联盟渠道关系ID（渠道专属 PID 使用） |
| `items[].externalSpecialId` | Body | `String` | 否 | 无 | 淘宝联盟会员运营ID（用户专属 PID 使用） |
| `items[].isDefault` | Body | `Integer` | 否 | 无 | 是否默认 |
| `items[].status` | Body | `Integer` | 是 | @NotNull(状态不能为空) | 状态 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsAdzoneBatchCreateRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsAdzoneBatchCreateRespVO` | 返回对象 |
| `data.totalCount` | `Integer` | 总条数 |
| `data.successCount` | `Integer` | 成功条数 |
| `data.failureCount` | `Integer` | 失败条数 |
| `data.results` | `List<ItemResult>` | 逐条结果 |
| `data.results[].index` | `Integer` | 输入序号，从 0 开始 |
| `data.results[].adzoneId` | `String` | 推广位 ID |
| `data.results[].id` | `Long` | 创建后的记录 ID |
| `data.results[].success` | `Boolean` | 是否成功 |
| `data.results[].failureReason` | `String` | 失败原因 |
- **请求 / 响应 JSON 示例**：

```json
{
  "items": [
    {
      "id": 1,
      "platformCode": "taobao",
      "adzoneId": "example",
      "adzoneName": "示例名称",
      "adzoneType": "general",
      "relationType": "example",
      "relationId": 1001,
      "externalRelationId": "example",
      "externalSpecialId": "example",
      "isDefault": 0,
      "status": 1
    }
  ]
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "totalCount": 1,
    "successCount": 1,
    "failureCount": 1,
    "results": [
      {
        "index": 1,
        "adzoneId": "example",
        "id": 1001,
        "success": true,
        "failureReason": "example"
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.6.4.3 更新推广位

- **接口名称与用途**：更新推广位
- **HTTP 方法与完整路径**：`PUT /admin-api/cps/adzone/update`
- **源码定位**：`CpsAdzoneController#updateAdzone`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/adzone/CpsAdzoneController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:adzone:update')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 主键ID |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `adzoneId` | Body | `String` | 是 | @NotBlank(推广位ID不能为空) | 推广位ID |
| `adzoneName` | Body | `String` | 否 | 无 | 推广位名称 |
| `adzoneType` | Body | `String` | 否 | @InEnum(CpsAdzoneTypeEnum) | 推广位类型：general(通用)/channel(渠道专属)/member(用户专属)；枚举 `CpsAdzoneTypeEnum`: `general`(通用) / `channel`(渠道专属) / `member`(用户专属) |
| `relationType` | Body | `String` | 否 | 无 | 关联类型（自动同步自 adzoneType） |
| `relationId` | Body | `Long` | 否 | 无 | 关联ID（channel/member 类型时必填） |
| `externalRelationId` | Body | `String` | 否 | 无 | 淘宝联盟渠道关系ID（渠道专属 PID 使用） |
| `externalSpecialId` | Body | `String` | 否 | 无 | 淘宝联盟会员运营ID（用户专属 PID 使用） |
| `isDefault` | Body | `Integer` | 否 | 无 | 是否默认 |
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
  "id": 1,
  "platformCode": "taobao",
  "adzoneId": "example",
  "adzoneName": "示例名称",
  "adzoneType": "general",
  "relationType": "example",
  "relationId": 1001,
  "externalRelationId": "example",
  "externalSpecialId": "example",
  "isDefault": 0,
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

#### 1.6.4.4 删除推广位

- **接口名称与用途**：删除推广位
- **HTTP 方法与完整路径**：`DELETE /admin-api/cps/adzone/delete`
- **源码定位**：`CpsAdzoneController#deleteAdzone`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/adzone/CpsAdzoneController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:adzone:delete')")`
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
DELETE /admin-api/cps/adzone/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.6.4.5 获取推广位

- **接口名称与用途**：获取推广位
- **HTTP 方法与完整路径**：`GET /admin-api/cps/adzone/get`
- **源码定位**：`CpsAdzoneController#getAdzone`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/adzone/CpsAdzoneController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:adzone:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Query | `Long` | 是 | 无 | 编号 |
- **响应体结构表**：统一响应包装 `CommonResult<CpsAdzoneRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsAdzoneRespVO` | 返回对象 |
| `data.id` | `Long` | 主键ID |
| `data.platformCode` | `String` | 平台编码 |
| `data.adzoneId` | `String` | 推广位ID |
| `data.adzoneName` | `String` | 推广位名称 |
| `data.adzoneType` | `String` | 推广位类型 |
| `data.relationType` | `String` | 关联类型 |
| `data.relationId` | `Long` | 关联ID |
| `data.externalRelationId` | `String` | 淘宝联盟渠道关系ID |
| `data.externalSpecialId` | `String` | 淘宝联盟会员运营ID |
| `data.isDefault` | `Integer` | 是否默认 |
| `data.status` | `Integer` | 状态 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/adzone/get?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1,
    "platformCode": "taobao",
    "adzoneId": "example",
    "adzoneName": "示例名称",
    "adzoneType": "general",
    "relationType": "example",
    "relationId": 1001,
    "externalRelationId": "example",
    "externalSpecialId": "example",
    "isDefault": 1,
    "status": 1,
    "createTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.6.4.6 获取推广位分页

- **接口名称与用途**：获取推广位分页
- **HTTP 方法与完整路径**：`GET /admin-api/cps/adzone/page`
- **源码定位**：`CpsAdzoneController#getAdzonePage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/adzone/CpsAdzoneController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:adzone:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `adzoneName` | Query | `String` | 否 | 无 | 推广位名称 |
| `adzoneType` | Query | `String` | 否 | 无 | 推广位类型 |
| `status` | Query | `Integer` | 否 | 无 | 状态 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<CpsAdzoneRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<CpsAdzoneRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键ID |
| `data.list[].platformCode` | `String` | 平台编码 |
| `data.list[].adzoneId` | `String` | 推广位ID |
| `data.list[].adzoneName` | `String` | 推广位名称 |
| `data.list[].adzoneType` | `String` | 推广位类型 |
| `data.list[].relationType` | `String` | 关联类型 |
| `data.list[].relationId` | `Long` | 关联ID |
| `data.list[].externalRelationId` | `String` | 淘宝联盟渠道关系ID |
| `data.list[].externalSpecialId` | `String` | 淘宝联盟会员运营ID |
| `data.list[].isDefault` | `Integer` | 是否默认 |
| `data.list[].status` | `Integer` | 状态 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/adzone/page?pageNo=1&pageSize=10&platformCode=taobao&adzoneName=默认推广位&adzoneType=general&status=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "id": 1,
        "platformCode": "taobao",
        "adzoneId": "example",
        "adzoneName": "示例名称",
        "adzoneType": "general",
        "relationType": "example",
        "relationId": 1001,
        "externalRelationId": "example",
        "externalSpecialId": "example",
        "isDefault": 1,
        "status": 1,
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.6.4.7 获取平台下的推广位列表

- **接口名称与用途**：获取平台下的推广位列表
- **HTTP 方法与完整路径**：`GET /admin-api/cps/adzone/list-by-platform`
- **源码定位**：`CpsAdzoneController#getAdzoneListByPlatformCode`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/adzone/CpsAdzoneController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:adzone:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Query | `String` | 是 | 无 | 平台编码 |
- **响应体结构表**：统一响应包装 `CommonResult<List<CpsAdzoneRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpsAdzoneRespVO>` | 返回列表 |
| `data[].id` | `Long` | 主键ID |
| `data[].platformCode` | `String` | 平台编码 |
| `data[].adzoneId` | `String` | 推广位ID |
| `data[].adzoneName` | `String` | 推广位名称 |
| `data[].adzoneType` | `String` | 推广位类型 |
| `data[].relationType` | `String` | 关联类型 |
| `data[].relationId` | `Long` | 关联ID |
| `data[].externalRelationId` | `String` | 淘宝联盟渠道关系ID |
| `data[].externalSpecialId` | `String` | 淘宝联盟会员运营ID |
| `data[].isDefault` | `Integer` | 是否默认 |
| `data[].status` | `Integer` | 状态 |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/adzone/list-by-platform?platformCode=taobao
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1,
      "platformCode": "taobao",
      "adzoneId": "example",
      "adzoneName": "示例名称",
      "adzoneType": "general",
      "relationType": "example",
      "relationId": 1001,
      "externalRelationId": "example",
      "externalSpecialId": "example",
      "isDefault": 1,
      "status": 1,
      "createTime": 1764576000000
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.6.4.8 创建并同步京东远端推广位

- **接口名称与用途**：创建并同步京东远端推广位
- **HTTP 方法与完整路径**：`POST /admin-api/cps/adzone/jd/remote-create`
- **源码定位**：`CpsAdzoneController#createJdRemotePositions`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/adzone/CpsAdzoneController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:adzone:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `unionId` | Body | `Long` | 否 | 无 | 联盟 ID；为空时读取京东供应商配置 unionId |
| `key` | Body | `String` | 否 | 无 | 接口调用 key |
| `unionType` | Body | `Integer` | 是 | @NotNull(联盟类型不能为空) | 联盟类型 |
| `type` | Body | `Integer` | 是 | @NotNull(推广位类型不能为空) | 推广位类型 |
| `siteId` | Body | `Long` | 是 | @NotNull(媒体站点 ID 不能为空) | 媒体站点 ID |
| `names` | Body | `List<String>` | 是 | @NotEmpty(推广位名称列表不能为空) | 推广位名称列表 |
- **响应体结构表**：统一响应包装 `CommonResult<List<JdOfficialManagementClient.Position>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<JdOfficialManagementClient.Position>` | 返回列表 |
| `data[].positionId` | `String` | 关联对象编号 `positionId` [待补充业务语义] |
| `data[].siteId` | `Long` | 关联对象编号 `siteId` [待补充业务语义] |
| `data[].name` | `String` | 名称 |
| `data[].type` | `Integer` | 类型 |
| `data[].pid` | `String` | 关联对象编号 `pid` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "unionId": 1001,
  "key": "example",
  "unionType": 1,
  "type": 1,
  "siteId": 1001,
  "names": [
    "示例名称"
  ]
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "positionId": "example",
      "siteId": 1001,
      "name": "示例名称",
      "type": 1,
      "pid": "example"
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.6.4.9 查询并同步京东远端推广位

- **接口名称与用途**：查询并同步京东远端推广位
- **HTTP 方法与完整路径**：`POST /admin-api/cps/adzone/jd/remote-sync`
- **源码定位**：`CpsAdzoneController#syncJdRemotePositions`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/adzone/CpsAdzoneController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:adzone:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `unionId` | Body | `Long` | 否 | 无 | 联盟 ID；为空时读取京东供应商配置 unionId |
| `key` | Body | `String` | 否 | 无 | 接口调用 key |
| `unionType` | Body | `Integer` | 是 | @NotNull(联盟类型不能为空) | 联盟类型 |
| `pageNo` | Body | `Integer` | 否 | @Min(value = 1, message = "页码必须大于 0") | 页码；默认 `1` |
| `pageSize` | Body | `Integer` | 否 | @Min(value = 1, message = "每页条数必须大于 0"), @Max(value = 100, message = "每页条数不能超过 100") | 每页条数；默认 `20` |
- **响应体结构表**：统一响应包装 `CommonResult<JdOfficialManagementClient.PositionPage>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `JdOfficialManagementClient.PositionPage` | 返回对象 |
| `data.items` | `List<Position>` | 业务字段 `items` [待补充业务语义] |
| `data.items[].positionId` | `String` | 关联对象编号 `positionId` [待补充业务语义] |
| `data.items[].siteId` | `Long` | 关联对象编号 `siteId` [待补充业务语义] |
| `data.items[].name` | `String` | 名称 |
| `data.items[].type` | `Integer` | 类型 |
| `data.items[].pid` | `String` | 关联对象编号 `pid` [待补充业务语义] |
| `data.total` | `long` | 总记录数 |
| `data.pageNo` | `int` | 页码，从 1 开始 |
| `data.pageSize` | `int` | 每页条数（最大 200；导出可传 -1） |
- **请求 / 响应 JSON 示例**：

```json
{
  "unionId": 1001,
  "key": "example",
  "unionType": 1,
  "pageNo": 1,
  "pageSize": 20
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "items": [
      {
        "positionId": "example",
        "siteId": 1001,
        "name": "示例名称",
        "type": 1,
        "pid": "example"
      }
    ],
    "total": 100,
    "pageNo": 1,
    "pageSize": 10
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.6.4.10 获取并同步京东 PID

- **接口名称与用途**：获取并同步京东 PID
- **HTTP 方法与完整路径**：`POST /admin-api/cps/adzone/jd/pid`
- **源码定位**：`CpsAdzoneController#getJdPid`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/adzone/CpsAdzoneController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:adzone:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `unionId` | Body | `Long` | 否 | 无 | 联盟 ID；为空时读取京东供应商配置 unionId |
| `childUnionId` | Body | `Long` | 否 | 无 | 子联盟 ID |
| `promotionType` | Body | `Integer` | 否 | 无 | 推广类型 |
| `positionName` | Body | `String` | 否 | 无 | 推广位名称 |
| `mediaName` | Body | `String` | 否 | 无 | 媒体名称 |
- **响应体结构表**：统一响应包装 `CommonResult<String>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `String` | 返回的字符串结果 |
- **请求 / 响应 JSON 示例**：

```json
{
  "unionId": 1001,
  "childUnionId": 1001,
  "promotionType": 1,
  "positionName": "示例名称",
  "mediaName": "示例名称"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": "ok"
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.6.4.11 生成京东渠道关系 ID

- **接口名称与用途**：生成京东渠道关系 ID
- **HTTP 方法与完整路径**：`POST /admin-api/cps/adzone/jd/channel-relation`
- **源码定位**：`CpsAdzoneController#createJdChannelRelation`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/adzone/CpsAdzoneController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:adzone:create')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `inviteCode` | Body | `String` | 是 | @NotBlank(邀请码不能为空) | 邀请码 |
| `note` | Body | `String` | 否 | 无 | 备注 |
| `channelNote` | Body | `String` | 否 | 无 | 渠道备注 |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "inviteCode": "DEMO_CODE",
  "note": "example",
  "channelNote": "example"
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

### 1.6.5 DidiUnionController（管理后台 - 滴滴联盟）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/didi/DidiUnionController.java` ｜ 接口数：**3**

#### 1.6.5.1 生成滴滴联盟推广素材

- **接口名称与用途**：生成滴滴联盟推广素材
- **HTTP 方法与完整路径**：`POST /admin-api/cps/didi-union/material/generate`
- **源码定位**：`DidiUnionController#generateMaterial`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/didi/DidiUnionController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:toolbox:link')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `materialType` | Body | `DidiUnionMaterialType` | 是 | @NotNull | 业务字段 `materialType` [待补充业务语义] |
| `activityId` | Body | `Long` | 是 | @NotNull, @Positive | 关联对象编号 `activityId` [待补充业务语义] |
| `promotionId` | Body | `Long` | 否 | @Positive | 关联对象编号 `promotionId` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<DidiUnionMaterialResult>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `DidiUnionMaterialResult` | 返回对象 |
| `data.materialType` | `DidiUnionMaterialType` | 业务字段 `materialType` [待补充业务语义] |
| `data.activityId` | `long` | 关联对象编号 `activityId` [待补充业务语义] |
| `data.promotionId` | `long` | 关联对象编号 `promotionId` [待补充业务语义] |
| `data.sourceId` | `String` | 关联对象编号 `sourceId` [待补充业务语义] |
| `data.link` | `String` | 业务字段 `link` [待补充业务语义] |
| `data.dsi` | `String` | 业务字段 `dsi` [待补充业务语义] |
| `data.appId` | `String` | 关联对象编号 `appId` [待补充业务语义] |
| `data.appSource` | `String` | 业务字段 `appSource` [待补充业务语义] |
| `data.qrCodeUrl` | `String` | 业务字段 `qrCodeUrl` [待补充业务语义] |
| `data.posterUrl` | `String` | 业务字段 `posterUrl` [待补充业务语义] |
| `data.couponCode` | `String` | 业务字段 `couponCode` [待补充业务语义] |
| `data.traceId` | `String` | 关联对象编号 `traceId` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "materialType": null,
  "activityId": 1001,
  "promotionId": 1001
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "materialType": null,
    "activityId": 1001,
    "promotionId": 1001,
    "sourceId": "example",
    "link": "https://s.click.taobao.com/demo123",
    "dsi": "example",
    "appId": "example",
    "appSource": "example",
    "qrCodeUrl": "https://s.click.taobao.com/demo123",
    "posterUrl": "https://s.click.taobao.com/demo123",
    "couponCode": "DEMO_CODE",
    "traceId": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.6.5.2 测试滴滴联盟连接

- **接口名称与用途**：测试滴滴联盟连接
- **HTTP 方法与完整路径**：`GET /admin-api/cps/didi-union/connection-test`
- **源码定位**：`DidiUnionController#testConnection`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/didi/DidiUnionController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:api-vendor:query')")`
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
GET /admin-api/cps/didi-union/connection-test
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.6.5.3 诊断滴滴联盟订单归因

- **接口名称与用途**：诊断滴滴联盟订单归因
- **HTTP 方法与完整路径**：`GET /admin-api/cps/didi-union/order-attribution`
- **源码定位**：`DidiUnionController#queryOrderAttribution`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/didi/DidiUnionController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:order:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `orderId` | Query | `String` | 是 | @NotBlank | 订单编号 |
- **响应体结构表**：统一响应包装 `CommonResult<DidiUnionOrderAttributionResult>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `DidiUnionOrderAttributionResult` | 返回对象 |
| `data.orderId` | `String` | 订单编号 |
| `data.traceId` | `String` | 关联对象编号 `traceId` [待补充业务语义] |
| `data.successList` | `List<SuccessItem>` | 业务字段 `successList` [待补充业务语义] |
| `data.successList[].estimateTime` | `String` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.successList[].estimateChannel` | `String` | 业务字段 `estimateChannel` [待补充业务语义] |
| `data.successList[].receiveStatus` | `int` | 业务字段 `receiveStatus` [待补充业务语义] |
| `data.successList[].receiveTime` | `String` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.successList[].sceneName` | `String` | 业务字段 `sceneName` [待补充业务语义] |
| `data.failList` | `List<FailItem>` | 业务字段 `failList` [待补充业务语义] |
| `data.failList[].failReason` | `String` | 业务字段 `failReason` [待补充业务语义] |
| `data.failList[].sceneName` | `String` | 业务字段 `sceneName` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/didi-union/order-attribution?orderId=example
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "orderId": "example",
    "traceId": "example",
    "successList": [
      {
        "estimateTime": "example",
        "estimateChannel": "example",
        "receiveStatus": 1,
        "receiveTime": "example",
        "sceneName": "示例名称"
      }
    ],
    "failList": [
      {
        "failReason": "example",
        "sceneName": "示例名称"
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

### 1.6.6 CpsSchemaVersionController（管理后台 - 数据库结构版本与更新时间）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/version/CpsSchemaVersionController.java` ｜ 接口数：**2**

#### 1.6.6.1 获得最新数据库结构版本与更新时间

- **接口名称与用途**：获得最新数据库结构版本与更新时间
- **HTTP 方法与完整路径**：`GET /admin-api/cps/schema-version/latest`
- **源码定位**：`CpsSchemaVersionController#getLatestSchemaVersion`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/version/CpsSchemaVersionController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `module` | Query | `String` | 否 | 无 | 模块标识（默认 cps）；默认值 `cps` |
- **响应体结构表**：统一响应包装 `CommonResult<CpsSchemaVersionRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsSchemaVersionRespVO` | 返回对象 |
| `data.id` | `Long` | 主键ID |
| `data.module` | `String` | 模块标识 |
| `data.version` | `String` | 结构版本号 |
| `data.schemaUpdateTime` | `LocalDateTime` | 数据库结构版本更新时间 |
| `data.appliedTime` | `LocalDateTime` | 本环境执行应用时间 |
| `data.scriptSource` | `String` | 来源脚本文件 |
| `data.description` | `String` | 版本描述与主要改动说明 |
| `data.status` | `String` | 状态 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/schema-version/latest?module=cps
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1,
    "module": "cps",
    "version": "v2.1.0",
    "schemaUpdateTime": 1764576000000,
    "appliedTime": 1764576000000,
    "scriptSource": "cps-all.sql",
    "description": "example",
    "status": "SUCCESS",
    "createTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 1.6.6.2 获得数据库结构版本历史列表

- **接口名称与用途**：获得数据库结构版本历史列表
- **HTTP 方法与完整路径**：`GET /admin-api/cps/schema-version/list`
- **源码定位**：`CpsSchemaVersionController#listSchemaVersions`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/admin/version/CpsSchemaVersionController.java`）
- **鉴权与权限标识**：需管理端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：`@PreAuthorize("@ss.hasPermission('cps:platform:query')")`
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `module` | Query | `String` | 否 | 无 | 模块标识（可选） |
- **响应体结构表**：统一响应包装 `CommonResult<List<CpsSchemaVersionRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpsSchemaVersionRespVO>` | 返回列表 |
| `data[].id` | `Long` | 主键ID |
| `data[].module` | `String` | 模块标识 |
| `data[].version` | `String` | 结构版本号 |
| `data[].schemaUpdateTime` | `LocalDateTime` | 数据库结构版本更新时间 |
| `data[].appliedTime` | `LocalDateTime` | 本环境执行应用时间 |
| `data[].scriptSource` | `String` | 来源脚本文件 |
| `data[].description` | `String` | 版本描述与主要改动说明 |
| `data[].status` | `String` | 状态 |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /admin-api/cps/schema-version/list?module=cps
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1,
      "module": "cps",
      "version": "v2.1.0",
      "schemaUpdateTime": 1764576000000,
      "appliedTime": 1764576000000,
      "scriptSource": "cps-all.sql",
      "description": "example",
      "status": "SUCCESS",
      "createTime": 1764576000000
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无
