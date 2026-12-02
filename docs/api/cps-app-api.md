# 第 2 章：CPS 会员端接口（App API）

> 范围：`backend/qiji-module-cps/qiji-module-cps-biz/.../controller/app/**` ｜ 覆盖 **13 个 Controller / 44 个接口**
> 面向小程序、H5 与原生 App 会员端联调。所有资产、订单、提现、浏览/收藏、推广员与 CPX 接口均强绑定登录态 `getLoginUserId()`，严禁信任客户端传入 `memberId`/`userId`。
> 全局规范见 [总索引 README.md](./README.md)。

## 2.1 商品搜索、转链与活动

### 2.1.1 AppCpsGoodsController（用户 APP - CPS商品搜索与转链）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/goods/AppCpsGoodsController.java` ｜ 接口数：**5**

#### 2.1.1.1 搜索商品（单平台）

- **接口名称与用途**：搜索商品（单平台）
- **HTTP 方法与完整路径**：`GET /app-api/cps/goods/search`
- **源码定位**：`AppCpsGoodsController#searchGoods`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/goods/AppCpsGoodsController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `keyword` | Query | `String` | 是 | @NotBlank(搜索关键词不能为空) | 搜索关键词 |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码（不传则聚合所有平台） |
| `pageNo` | Query | `Integer` | 否 | 无 | 页码；默认 `1` |
| `pageSize` | Query | `Integer` | 否 | 无 | 每页大小；默认 `20` |
| `priceLowerLimit` | Query | `BigDecimal` | 否 | 无 | 最低价格（券后价，元） |
| `priceUpperLimit` | Query | `BigDecimal` | 否 | 无 | 最高价格（券后价，元） |
| `sortType` | Query | `Integer` | 否 | 无 | 排序方式（0-综合，1-销量，2-价格升序，3-价格降序，4-佣金比例）；默认 `0` |
| `hasCoupon` | Query | `Integer` | 否 | 无 | 是否只返回有券商品（1-是，0-全部） |
- **响应体结构表**：统一响应包装 `CommonResult<AppCpsGoodsSearchResult>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AppCpsGoodsSearchResult` | 返回对象 |
| `data.list` | `List<AppCpsGoodsRespVO>` | 商品列表 |
| `data.list[].goodsId` | `String` | 商品ID（平台原始ID） |
| `data.list[].goodsSign` | `String` | 商品goodsSign（拼多多转链需要） |
| `data.list[].platformCode` | `String` | 平台编码 |
| `data.list[].title` | `String` | 商品标题 |
| `data.list[].mainPic` | `String` | 商品主图 |
| `data.list[].originalPrice` | `BigDecimal` | 商品原价（元） |
| `data.list[].actualPrice` | `BigDecimal` | 券后价（元） |
| `data.list[].couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `data.list[].couponConditions` | `BigDecimal` | 优惠券使用门槛（元） |
| `data.list[].couponTotalNum` | `Long` | 优惠券总量 |
| `data.list[].couponRemainNum` | `Long` | 优惠券剩余量 |
| `data.list[].couponReceiveNum` | `Long` | 优惠券领取量 |
| `data.list[].couponStartTime` | `String` | 优惠券开始时间 |
| `data.list[].couponEndTime` | `String` | 优惠券结束时间 |
| `data.list[].estimateRebateAmount` | `BigDecimal` | 预估返利金额（元，已计算用户返利比例） |
| `data.list[].commissionRate` | `BigDecimal` | 佣金比例（百分比，如10.5%） |
| `data.list[].monthSales` | `Long` | 30天销量 |
| `data.list[].shopName` | `String` | 店铺名称 |
| `data.list[].shopType` | `Integer` | 店铺类型（1-天猫/自营，0-普通） |
| `data.list[].itemLink` | `String` | 商品原始链接 |
| `data.list[].brandName` | `String` | 品牌名称 |
| `data.list[].vendorCode` | `String` | 实际使用的 API 供应商编码 |
| `data.list[].source` | `String` | 商品来源 |
| `data.list[].activityTag` | `String` | 活动标签 |
| `data.list[].categoryName` | `String` | 类目名称 |
| `data.list[].rankTag` | `String` | 榜单或热销标签 |
| `data.list[].sellingPoint` | `String` | 商品卖点文案 |
| `data.total` | `Long` | 总数量（部分平台不支持，返回-1） |
| `data.pageNo` | `Integer` | 当前页码 |
| `data.pageSize` | `Integer` | 每页大小 |
| `data.nextPageId` | `String` | 下一页标识（部分平台使用游标翻页） |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/goods/search?keyword=无线蓝牙耳机&platformCode=taobao&pageNo=1&pageSize=10&priceLowerLimit=19.9&priceUpperLimit=19.9
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "list": [
      {
        "goodsId": "example",
        "goodsSign": "example",
        "platformCode": "taobao",
        "title": "示例名称",
        "mainPic": "example",
        "originalPrice": 19.9,
        "actualPrice": 19.9,
        "couponPrice": 19.9,
        "couponConditions": 19.9,
        "couponTotalNum": 100,
        "couponRemainNum": 100,
        "couponReceiveNum": 100,
        "couponStartTime": "example",
        "couponEndTime": "example",
        "estimateRebateAmount": 19.9,
        "commissionRate": 0.15,
        "monthSales": 100,
        "shopName": "示例名称"
      }
    ],
    "total": 100,
    "pageNo": 1,
    "pageSize": 10,
    "nextPageId": "example"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 2.1.1.2 跨平台比价

- **接口名称与用途**：跨平台比价
- **HTTP 方法与完整路径**：`GET /app-api/cps/goods/compare`
- **源码定位**：`AppCpsGoodsController#compareGoods`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/goods/AppCpsGoodsController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `keyword` | Query | `String` | 是 | @NotBlank(搜索关键词不能为空) | 搜索关键词 |
| `pageSize` | Query | `Integer` | 否 | 无 | 候选商品数量；默认 `20` |
| `sortType` | Query | `Integer` | 否 | 无 | 排序方式（0-综合，1-销量，2-价格升序，3-价格降序，4-佣金比例）；默认 `0` |
| `hasCoupon` | Query | `Integer` | 否 | 无 | 是否只返回有券商品（1-是，0-全部） |
- **响应体结构表**：统一响应包装 `CommonResult<AppCpsGoodsCompareRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AppCpsGoodsCompareRespVO` | 返回对象 |
| `data.list` | `List<AppCpsGoodsRespVO>` | 比价候选商品 |
| `data.list[].goodsId` | `String` | 商品ID（平台原始ID） |
| `data.list[].goodsSign` | `String` | 商品goodsSign（拼多多转链需要） |
| `data.list[].platformCode` | `String` | 平台编码 |
| `data.list[].title` | `String` | 商品标题 |
| `data.list[].mainPic` | `String` | 商品主图 |
| `data.list[].originalPrice` | `BigDecimal` | 商品原价（元） |
| `data.list[].actualPrice` | `BigDecimal` | 券后价（元） |
| `data.list[].couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `data.list[].couponConditions` | `BigDecimal` | 优惠券使用门槛（元） |
| `data.list[].couponTotalNum` | `Long` | 优惠券总量 |
| `data.list[].couponRemainNum` | `Long` | 优惠券剩余量 |
| `data.list[].couponReceiveNum` | `Long` | 优惠券领取量 |
| `data.list[].couponStartTime` | `String` | 优惠券开始时间 |
| `data.list[].couponEndTime` | `String` | 优惠券结束时间 |
| `data.list[].estimateRebateAmount` | `BigDecimal` | 预估返利金额（元，已计算用户返利比例） |
| `data.list[].commissionRate` | `BigDecimal` | 佣金比例（百分比，如10.5%） |
| `data.list[].monthSales` | `Long` | 30天销量 |
| `data.list[].shopName` | `String` | 店铺名称 |
| `data.list[].shopType` | `Integer` | 店铺类型（1-天猫/自营，0-普通） |
| `data.list[].itemLink` | `String` | 商品原始链接 |
| `data.list[].brandName` | `String` | 品牌名称 |
| `data.list[].vendorCode` | `String` | 实际使用的 API 供应商编码 |
| `data.list[].source` | `String` | 商品来源 |
| `data.list[].activityTag` | `String` | 活动标签 |
| `data.list[].categoryName` | `String` | 类目名称 |
| `data.list[].rankTag` | `String` | 榜单或热销标签 |
| `data.list[].sellingPoint` | `String` | 商品卖点文案 |
| `data.cheapestGoods` | `AppCpsGoodsRespVO` | 最低价商品 |
| `data.cheapestGoods.goodsId` | `String` | 商品ID（平台原始ID） |
| `data.cheapestGoods.goodsSign` | `String` | 商品goodsSign（拼多多转链需要） |
| `data.cheapestGoods.platformCode` | `String` | 平台编码 |
| `data.cheapestGoods.title` | `String` | 商品标题 |
| `data.cheapestGoods.mainPic` | `String` | 商品主图 |
| `data.cheapestGoods.originalPrice` | `BigDecimal` | 商品原价（元） |
| `data.cheapestGoods.actualPrice` | `BigDecimal` | 券后价（元） |
| `data.cheapestGoods.couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `data.cheapestGoods.couponConditions` | `BigDecimal` | 优惠券使用门槛（元） |
| `data.cheapestGoods.couponTotalNum` | `Long` | 优惠券总量 |
| `data.cheapestGoods.couponRemainNum` | `Long` | 优惠券剩余量 |
| `data.cheapestGoods.couponReceiveNum` | `Long` | 优惠券领取量 |
| `data.cheapestGoods.couponStartTime` | `String` | 优惠券开始时间 |
| `data.cheapestGoods.couponEndTime` | `String` | 优惠券结束时间 |
| `data.cheapestGoods.estimateRebateAmount` | `BigDecimal` | 预估返利金额（元，已计算用户返利比例） |
| `data.cheapestGoods.commissionRate` | `BigDecimal` | 佣金比例（百分比，如10.5%） |
| `data.cheapestGoods.monthSales` | `Long` | 30天销量 |
| `data.cheapestGoods.shopName` | `String` | 店铺名称 |
| `data.cheapestGoods.shopType` | `Integer` | 店铺类型（1-天猫/自营，0-普通） |
| `data.cheapestGoods.itemLink` | `String` | 商品原始链接 |
| `data.cheapestGoods.brandName` | `String` | 品牌名称 |
| `data.cheapestGoods.vendorCode` | `String` | 实际使用的 API 供应商编码 |
| `data.cheapestGoods.source` | `String` | 商品来源 |
| `data.cheapestGoods.activityTag` | `String` | 活动标签 |
| `data.cheapestGoods.categoryName` | `String` | 类目名称 |
| `data.cheapestGoods.rankTag` | `String` | 榜单或热销标签 |
| `data.cheapestGoods.sellingPoint` | `String` | 商品卖点文案 |
| `data.highestRebateGoods` | `AppCpsGoodsRespVO` | 最高返利商品 |
| `data.highestRebateGoods.goodsId` | `String` | 商品ID（平台原始ID） |
| `data.highestRebateGoods.goodsSign` | `String` | 商品goodsSign（拼多多转链需要） |
| `data.highestRebateGoods.platformCode` | `String` | 平台编码 |
| `data.highestRebateGoods.title` | `String` | 商品标题 |
| `data.highestRebateGoods.mainPic` | `String` | 商品主图 |
| `data.highestRebateGoods.originalPrice` | `BigDecimal` | 商品原价（元） |
| `data.highestRebateGoods.actualPrice` | `BigDecimal` | 券后价（元） |
| `data.highestRebateGoods.couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `data.highestRebateGoods.couponConditions` | `BigDecimal` | 优惠券使用门槛（元） |
| `data.highestRebateGoods.couponTotalNum` | `Long` | 优惠券总量 |
| `data.highestRebateGoods.couponRemainNum` | `Long` | 优惠券剩余量 |
| `data.highestRebateGoods.couponReceiveNum` | `Long` | 优惠券领取量 |
| `data.highestRebateGoods.couponStartTime` | `String` | 优惠券开始时间 |
| `data.highestRebateGoods.couponEndTime` | `String` | 优惠券结束时间 |
| `data.highestRebateGoods.estimateRebateAmount` | `BigDecimal` | 预估返利金额（元，已计算用户返利比例） |
| `data.highestRebateGoods.commissionRate` | `BigDecimal` | 佣金比例（百分比，如10.5%） |
| `data.highestRebateGoods.monthSales` | `Long` | 30天销量 |
| `data.highestRebateGoods.shopName` | `String` | 店铺名称 |
| `data.highestRebateGoods.shopType` | `Integer` | 店铺类型（1-天猫/自营，0-普通） |
| `data.highestRebateGoods.itemLink` | `String` | 商品原始链接 |
| `data.highestRebateGoods.brandName` | `String` | 品牌名称 |
| `data.highestRebateGoods.vendorCode` | `String` | 实际使用的 API 供应商编码 |
| `data.highestRebateGoods.source` | `String` | 商品来源 |
| `data.highestRebateGoods.activityTag` | `String` | 活动标签 |
| `data.highestRebateGoods.categoryName` | `String` | 类目名称 |
| `data.highestRebateGoods.rankTag` | `String` | 榜单或热销标签 |
| `data.highestRebateGoods.sellingPoint` | `String` | 商品卖点文案 |
| `data.bestOverallGoods` | `AppCpsGoodsRespVO` | 综合推荐商品 |
| `data.bestOverallGoods.goodsId` | `String` | 商品ID（平台原始ID） |
| `data.bestOverallGoods.goodsSign` | `String` | 商品goodsSign（拼多多转链需要） |
| `data.bestOverallGoods.platformCode` | `String` | 平台编码 |
| `data.bestOverallGoods.title` | `String` | 商品标题 |
| `data.bestOverallGoods.mainPic` | `String` | 商品主图 |
| `data.bestOverallGoods.originalPrice` | `BigDecimal` | 商品原价（元） |
| `data.bestOverallGoods.actualPrice` | `BigDecimal` | 券后价（元） |
| `data.bestOverallGoods.couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `data.bestOverallGoods.couponConditions` | `BigDecimal` | 优惠券使用门槛（元） |
| `data.bestOverallGoods.couponTotalNum` | `Long` | 优惠券总量 |
| `data.bestOverallGoods.couponRemainNum` | `Long` | 优惠券剩余量 |
| `data.bestOverallGoods.couponReceiveNum` | `Long` | 优惠券领取量 |
| `data.bestOverallGoods.couponStartTime` | `String` | 优惠券开始时间 |
| `data.bestOverallGoods.couponEndTime` | `String` | 优惠券结束时间 |
| `data.bestOverallGoods.estimateRebateAmount` | `BigDecimal` | 预估返利金额（元，已计算用户返利比例） |
| `data.bestOverallGoods.commissionRate` | `BigDecimal` | 佣金比例（百分比，如10.5%） |
| `data.bestOverallGoods.monthSales` | `Long` | 30天销量 |
| `data.bestOverallGoods.shopName` | `String` | 店铺名称 |
| `data.bestOverallGoods.shopType` | `Integer` | 店铺类型（1-天猫/自营，0-普通） |
| `data.bestOverallGoods.itemLink` | `String` | 商品原始链接 |
| `data.bestOverallGoods.brandName` | `String` | 品牌名称 |
| `data.bestOverallGoods.vendorCode` | `String` | 实际使用的 API 供应商编码 |
| `data.bestOverallGoods.source` | `String` | 商品来源 |
| `data.bestOverallGoods.activityTag` | `String` | 活动标签 |
| `data.bestOverallGoods.categoryName` | `String` | 类目名称 |
| `data.bestOverallGoods.rankTag` | `String` | 榜单或热销标签 |
| `data.bestOverallGoods.sellingPoint` | `String` | 商品卖点文案 |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/goods/compare?keyword=无线蓝牙耳机&pageSize=10&sortType=1&hasCoupon=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "list": [
      {
        "goodsId": "example",
        "goodsSign": "example",
        "platformCode": "taobao",
        "title": "示例名称",
        "mainPic": "example",
        "originalPrice": 19.9,
        "actualPrice": 19.9,
        "couponPrice": 19.9,
        "couponConditions": 19.9,
        "couponTotalNum": 100,
        "couponRemainNum": 100,
        "couponReceiveNum": 100,
        "couponStartTime": "example",
        "couponEndTime": "example",
        "estimateRebateAmount": 19.9,
        "commissionRate": 0.15,
        "monthSales": 100,
        "shopName": "示例名称"
      }
    ],
    "cheapestGoods": {
      "goodsId": "example",
      "goodsSign": "example",
      "platformCode": "taobao",
      "title": "示例名称",
      "mainPic": "example",
      "originalPrice": 19.9,
      "actualPrice": 19.9,
      "couponPrice": 19.9,
      "couponConditions": 19.9,
      "couponTotalNum": 100,
      "couponRemainNum": 100,
      "couponReceiveNum": 100,
      "couponStartTime": "example",
      "couponEndTime": "example",
      "estimateRebateAmount": 19.9,
      "commissionRate": 0.15,
      "monthSales": 100,
      "shopName": "示例名称"
    },
    "highestRebateGoods": {
      "goodsId": "example",
      "goodsSign": "example",
      "platformCode": "taobao",
      "title": "示例名称",
      "mainPic": "example",
      "originalPrice": 19.9,
      "actualPrice": 19.9,
      "couponPrice": 19.9,
      "couponConditions": 19.9,
      "couponTotalNum": 100,
      "couponRemainNum": 100,
      "couponReceiveNum": 100,
      "couponStartTime": "example",
      "couponEndTime": "example",
      "estimateRebateAmount": 19.9,
      "commissionRate": 0.15,
      "monthSales": 100,
      "shopName": "示例名称"
    },
    "bestOverallGoods": {
      "goodsId": "example",
      "goodsSign": "example",
      "platformCode": "taobao",
      "title": "示例名称",
      "mainPic": "example",
      "originalPrice": 19.9,
      "actualPrice": 19.9,
      "couponPrice": 19.9,
      "couponConditions": 19.9,
      "couponTotalNum": 100,
      "couponRemainNum": 100,
      "couponReceiveNum": 100,
      "couponStartTime": "example",
      "couponEndTime": "example",
      "estimateRebateAmount": 19.9,
      "commissionRate": 0.15,
      "monthSales": 100,
      "shopName": "示例名称"
    }
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 2.1.1.3 查询商品详情

- **接口名称与用途**：查询商品详情
- **HTTP 方法与完整路径**：`GET /app-api/cps/goods/detail`
- **源码定位**：`AppCpsGoodsController#getDetail`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/goods/AppCpsGoodsController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Query | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `goodsId` | Query | `String` | 否 | 无 | 商品ID（淘宝/京东必填，拼多多传 goodsSign 时可不填） |
| `goodsSign` | Query | `String` | 否 | 无 | 商品goodsSign（拼多多必填，传此字段时 goodsId 可不填） |
| `vendorCode` | Query | `String` | 否 | 无 | API供应商编码（可选，选品库等场景透传） |
- **响应体结构表**：统一响应包装 `CommonResult<AppCpsGoodsRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AppCpsGoodsRespVO` | 返回对象 |
| `data.goodsId` | `String` | 商品ID（平台原始ID） |
| `data.goodsSign` | `String` | 商品goodsSign（拼多多转链需要） |
| `data.platformCode` | `String` | 平台编码 |
| `data.title` | `String` | 商品标题 |
| `data.mainPic` | `String` | 商品主图 |
| `data.originalPrice` | `BigDecimal` | 商品原价（元） |
| `data.actualPrice` | `BigDecimal` | 券后价（元） |
| `data.couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `data.couponConditions` | `BigDecimal` | 优惠券使用门槛（元） |
| `data.couponTotalNum` | `Long` | 优惠券总量 |
| `data.couponRemainNum` | `Long` | 优惠券剩余量 |
| `data.couponReceiveNum` | `Long` | 优惠券领取量 |
| `data.couponStartTime` | `String` | 优惠券开始时间 |
| `data.couponEndTime` | `String` | 优惠券结束时间 |
| `data.estimateRebateAmount` | `BigDecimal` | 预估返利金额（元，已计算用户返利比例） |
| `data.commissionRate` | `BigDecimal` | 佣金比例（百分比，如10.5%） |
| `data.monthSales` | `Long` | 30天销量 |
| `data.shopName` | `String` | 店铺名称 |
| `data.shopType` | `Integer` | 店铺类型（1-天猫/自营，0-普通） |
| `data.itemLink` | `String` | 商品原始链接 |
| `data.brandName` | `String` | 品牌名称 |
| `data.vendorCode` | `String` | 实际使用的 API 供应商编码 |
| `data.source` | `String` | 商品来源 |
| `data.activityTag` | `String` | 活动标签 |
| `data.categoryName` | `String` | 类目名称 |
| `data.rankTag` | `String` | 榜单或热销标签 |
| `data.sellingPoint` | `String` | 商品卖点文案 |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/goods/detail?platformCode=taobao&goodsId=example&goodsSign=example&vendorCode=dataoke
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "goodsId": "example",
    "goodsSign": "example",
    "platformCode": "taobao",
    "title": "示例名称",
    "mainPic": "example",
    "originalPrice": 19.9,
    "actualPrice": 19.9,
    "couponPrice": 19.9,
    "couponConditions": 19.9,
    "couponTotalNum": 100,
    "couponRemainNum": 100,
    "couponReceiveNum": 100,
    "couponStartTime": "example",
    "couponEndTime": "example",
    "estimateRebateAmount": 19.9,
    "commissionRate": 0.15,
    "monthSales": 100,
    "shopName": "示例名称"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 2.1.1.4 解析商品链接、商品ID或口令

- **接口名称与用途**：解析商品链接、商品ID或口令
- **HTTP 方法与完整路径**：`POST /app-api/cps/goods/parse`
- **源码定位**：`AppCpsGoodsController#parseContent`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/goods/AppCpsGoodsController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `originalContent` | Body | `String` | 是 | @NotBlank(原始内容不能为空) | 原始商品链接、商品ID或口令 |
- **响应体结构表**：统一响应包装 `CommonResult<AppCpsGoodsParseRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AppCpsGoodsParseRespVO` | 返回对象 |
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
| `data.mainPic` | `String` | 商品主图 |
| `data.originalPrice` | `BigDecimal` | 商品原价（元） |
| `data.actualPrice` | `BigDecimal` | 券后价（元） |
| `data.couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `data.couponConditions` | `BigDecimal` | 优惠券门槛（元） |
| `data.couponInfo` | `String` | 优惠券描述信息 |
| `data.estimateRebateAmount` | `BigDecimal` | 预估返利金额（元） |
| `data.commissionRate` | `BigDecimal` | 佣金比例（百分比） |
| `data.monthSales` | `Long` | 月销量 |
| `data.shopName` | `String` | 店铺名称 |
| `data.vendorCode` | `String` | 解析/查询到的供应商来源编码 |
- **请求 / 响应 JSON 示例**：

```json
{
  "platformCode": "taobao",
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
    "failureReason": "example",
    "mainPic": "example",
    "originalPrice": 19.9,
    "actualPrice": 19.9,
    "couponPrice": 19.9,
    "couponConditions": 19.9,
    "couponInfo": "example",
    "estimateRebateAmount": 19.9
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 2.1.1.5 生成推广链接（转链）

- **接口名称与用途**：生成推广链接（转链）
- **HTTP 方法与完整路径**：`POST /app-api/cps/goods/link`
- **源码定位**：`AppCpsGoodsController#generateLink`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/goods/AppCpsGoodsController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空) | 平台编码 |
| `goodsId` | Body | `String` | 否 | 无 | 商品ID（淘宝/京东必填，拼多多传 goodsSign 时可不填） |
| `goodsSign` | Body | `String` | 否 | 无 | 商品goodsSign（拼多多必填，传此字段时 goodsId 可不填） |
| `adzoneId` | Body | `String` | 否 | 无 | 推广位ID（不传则使用平台/会员默认推广位） |
| `originalContent` | Body | `String` | 否 | 无 | 用户粘贴的完整商品链接或口令，用于供应商万能转链 |
| `vendorCode` | Body | `String` | 否 | 无 | 搜索结果所属 API 供应商编码（可选，用于保持搜索与转链供应商一致） |
- **响应体结构表**：统一响应包装 `CommonResult<AppCpsLinkRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AppCpsLinkRespVO` | 返回对象 |
| `data.shortUrl` | `String` | 推广短链接（优先使用） |
| `data.longUrl` | `String` | 推广长链接 |
| `data.tpwd` | `String` | 淘口令（淘宝专用） |
| `data.mobileUrl` | `String` | 移动端链接（拼多多专用） |
| `data.promotionUrl` | `String` | 推荐购买链接（移动端链接、短链接或长链接） |
| `data.commandLabel` | `String` | 口令名称 |
| `data.command` | `String` | 平台口令 |
| `data.actualPrice` | `BigDecimal` | 券后价（元） |
| `data.commissionRate` | `BigDecimal` | 佣金比例（百分比） |
| `data.estimateRebateAmount` | `BigDecimal` | 预估返利金额（元，已计算用户返利比例） |
| `data.couponInfo` | `String` | 优惠券信息 |
| `data.platformCode` | `String` | 平台编码 |
| `data.goodsId` | `String` | 商品ID |
| `data.goodsSign` | `String` | 商品goodsSign |
| `data.title` | `String` | 商品标题 |
| `data.mainPic` | `String` | 商品主图 |
| `data.originalPrice` | `BigDecimal` | 商品原价（元） |
| `data.couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `data.vendorCode` | `String` | 实际执行转链的供应商编码 |
- **请求 / 响应 JSON 示例**：

```json
{
  "platformCode": "taobao",
  "goodsId": "example",
  "goodsSign": "example",
  "adzoneId": "example",
  "originalContent": "帮我找一款 200 元以内高返利无线耳机",
  "vendorCode": "dataoke"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "shortUrl": "https://s.click.taobao.com/demo123",
    "longUrl": "https://s.click.taobao.com/demo123",
    "tpwd": "example",
    "mobileUrl": "https://s.click.taobao.com/demo123",
    "promotionUrl": "https://s.click.taobao.com/demo123",
    "commandLabel": "example",
    "command": "example",
    "actualPrice": 19.9,
    "commissionRate": 0.15,
    "estimateRebateAmount": 19.9,
    "couponInfo": "example",
    "platformCode": "taobao",
    "goodsId": "example",
    "goodsSign": "example",
    "title": "示例名称",
    "mainPic": "example",
    "originalPrice": 19.9,
    "couponPrice": 19.9
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

### 2.1.2 AppCpsRebateActivityController（用户 APP - CPS 活动）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/activity/AppCpsRebateActivityController.java` ｜ 接口数：**1**

#### 2.1.2.1 生成当前会员的活动推广链接

- **接口名称与用途**：生成当前会员的活动推广链接
- **HTTP 方法与完整路径**：`POST /app-api/cps/rebate-activity/promotion`
- **源码定位**：`AppCpsRebateActivityController#generatePromotion`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/activity/AppCpsRebateActivityController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `activityId` | Body | `Long` | 是 | @NotNull(活动 ID 不能为空) | 关联对象编号 `activityId` [待补充业务语义] |
| `channelTag` | Body | `String` | 否 | @Size(max = 64, message = "渠道标识长度不能超过64个字符") | 业务字段 `channelTag` [待补充业务语义] |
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
- **关键业务规则 / 幂等 / 安全备注**：无

## 2.2 浏览历史与商品收藏

### 2.2.1 AppCpsBrowseHistoryController（用户 APP - CPS 浏览足迹）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/membergoods/AppCpsBrowseHistoryController.java` ｜ 接口数：**3**

#### 2.2.1.1 记录商品浏览足迹

- **接口名称与用途**：记录商品浏览足迹
- **HTTP 方法与完整路径**：`POST /app-api/cps/browse-history/record`
- **源码定位**：`AppCpsBrowseHistoryController#record`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/membergoods/AppCpsBrowseHistoryController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空), @Size(max = 32, message = "平台编码长度不能超过 32") | 平台编码 |
| `goodsId` | Body | `String` | 否 | @Size(max = 128, message = "商品 ID 长度不能超过 128") | 平台商品 ID |
| `goodsSign` | Body | `String` | 否 | @Size(max = 512, message = "商品签名长度不能超过 512") | 平台商品签名 |
| `title` | Body | `String` | 否 | @Size(max = 512, message = "商品标题长度不能超过 512") | 商品标题 |
| `mainPic` | Body | `String` | 否 | @Size(max = 1024, message = "商品主图长度不能超过 1024") | 商品主图 |
| `originalPrice` | Body | `BigDecimal` | 否 | @DecimalMin(value = "0", message = "商品原价不能小于 0") | 商品原价（元） |
| `actualPrice` | Body | `BigDecimal` | 否 | @DecimalMin(value = "0", message = "券后价不能小于 0") | 券后价（元） |
| `couponPrice` | Body | `BigDecimal` | 否 | @DecimalMin(value = "0", message = "优惠券金额不能小于 0") | 优惠券金额（元） |
| `estimateRebateAmount` | Body | `BigDecimal` | 否 | @DecimalMin(value = "0", message = "预估返利金额不能小于 0") | 预估返利金额（元） |
| `monthSales` | Body | `Long` | 否 | 无 | 近 30 天销量 |
| `shopName` | Body | `String` | 否 | @Size(max = 255, message = "店铺名称长度不能超过 255") | 店铺名称 |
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
  "goodsId": "example",
  "goodsSign": "example",
  "title": "示例名称",
  "mainPic": "example",
  "originalPrice": 19.9,
  "actualPrice": 19.9,
  "couponPrice": 19.9,
  "estimateRebateAmount": 19.9,
  "monthSales": 100,
  "shopName": "示例名称"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.2.1.2 获取我的浏览足迹

- **接口名称与用途**：获取我的浏览足迹
- **HTTP 方法与完整路径**：`GET /app-api/cps/browse-history/page`
- **源码定位**：`AppCpsBrowseHistoryController#getPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/membergoods/AppCpsBrowseHistoryController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `platformCode` | Query | `String` | 否 | @Size(max = 32, message = "平台编码长度不能超过 32") | 平台编码 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AppCpsMemberGoodsRecordRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AppCpsMemberGoodsRecordRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.list[].goodsId` | `String` | 平台商品编号 |
| `data.list[].goodsSign` | `String` | 业务字段 `goodsSign` [待补充业务语义] |
| `data.list[].title` | `String` | 标题 |
| `data.list[].mainPic` | `String` | 业务字段 `mainPic` [待补充业务语义] |
| `data.list[].originalPrice` | `BigDecimal` | 商品原价（元） |
| `data.list[].actualPrice` | `BigDecimal` | 券后价（元） |
| `data.list[].couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `data.list[].estimateRebateAmount` | `BigDecimal` | 预估返利金额（元） |
| `data.list[].monthSales` | `Long` | 业务字段 `monthSales` [待补充业务语义] |
| `data.list[].shopName` | `String` | 业务字段 `shopName` [待补充业务语义] |
| `data.list[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
| `data.list[].updateTime` | `LocalDateTime` | 更新时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/browse-history/page?pageNo=1&pageSize=10&platformCode=taobao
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
        "goodsId": "example",
        "goodsSign": "example",
        "title": "示例名称",
        "mainPic": "example",
        "originalPrice": 19.9,
        "actualPrice": 19.9,
        "couponPrice": 19.9,
        "estimateRebateAmount": 19.9,
        "monthSales": 100,
        "shopName": "示例名称",
        "createTime": 1764576000000,
        "updateTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.2.1.3 清空我的浏览足迹

- **接口名称与用途**：清空我的浏览足迹
- **HTTP 方法与完整路径**：`DELETE /app-api/cps/browse-history/clean`
- **源码定位**：`AppCpsBrowseHistoryController#clean`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/membergoods/AppCpsBrowseHistoryController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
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
DELETE /app-api/cps/browse-history/clean
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

### 2.2.2 AppCpsFavoriteController（用户 APP - CPS 商品收藏）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/membergoods/AppCpsFavoriteController.java` ｜ 接口数：**3**

#### 2.2.2.1 收藏商品

- **接口名称与用途**：收藏商品
- **HTTP 方法与完整路径**：`POST /app-api/cps/favorite/create`
- **源码定位**：`AppCpsFavoriteController#create`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/membergoods/AppCpsFavoriteController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空), @Size(max = 32, message = "平台编码长度不能超过 32") | 平台编码 |
| `goodsId` | Body | `String` | 否 | @Size(max = 128, message = "商品 ID 长度不能超过 128") | 平台商品 ID |
| `goodsSign` | Body | `String` | 否 | @Size(max = 512, message = "商品签名长度不能超过 512") | 平台商品签名 |
| `title` | Body | `String` | 否 | @Size(max = 512, message = "商品标题长度不能超过 512") | 商品标题 |
| `mainPic` | Body | `String` | 否 | @Size(max = 1024, message = "商品主图长度不能超过 1024") | 商品主图 |
| `originalPrice` | Body | `BigDecimal` | 否 | @DecimalMin(value = "0", message = "商品原价不能小于 0") | 商品原价（元） |
| `actualPrice` | Body | `BigDecimal` | 否 | @DecimalMin(value = "0", message = "券后价不能小于 0") | 券后价（元） |
| `couponPrice` | Body | `BigDecimal` | 否 | @DecimalMin(value = "0", message = "优惠券金额不能小于 0") | 优惠券金额（元） |
| `estimateRebateAmount` | Body | `BigDecimal` | 否 | @DecimalMin(value = "0", message = "预估返利金额不能小于 0") | 预估返利金额（元） |
| `monthSales` | Body | `Long` | 否 | 无 | 近 30 天销量 |
| `shopName` | Body | `String` | 否 | @Size(max = 255, message = "店铺名称长度不能超过 255") | 店铺名称 |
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
  "goodsId": "example",
  "goodsSign": "example",
  "title": "示例名称",
  "mainPic": "example",
  "originalPrice": 19.9,
  "actualPrice": 19.9,
  "couponPrice": 19.9,
  "estimateRebateAmount": 19.9,
  "monthSales": 100,
  "shopName": "示例名称"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.2.2.2 取消收藏商品

- **接口名称与用途**：取消收藏商品
- **HTTP 方法与完整路径**：`DELETE /app-api/cps/favorite/delete`
- **源码定位**：`AppCpsFavoriteController#delete`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/membergoods/AppCpsFavoriteController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空), @Size(max = 32, message = "平台编码长度不能超过 32") | 平台编码 |
| `goodsId` | Body | `String` | 否 | @Size(max = 128, message = "商品 ID 长度不能超过 128") | 平台商品 ID |
| `goodsSign` | Body | `String` | 否 | @Size(max = 512, message = "商品签名长度不能超过 512") | 平台商品签名 |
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
  "goodsId": "example",
  "goodsSign": "example"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.2.2.3 获取我的收藏商品

- **接口名称与用途**：获取我的收藏商品
- **HTTP 方法与完整路径**：`GET /app-api/cps/favorite/page`
- **源码定位**：`AppCpsFavoriteController#getPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/membergoods/AppCpsFavoriteController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `platformCode` | Query | `String` | 否 | @Size(max = 32, message = "平台编码长度不能超过 32") | 平台编码 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AppCpsMemberGoodsRecordRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AppCpsMemberGoodsRecordRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data.list[].goodsId` | `String` | 平台商品编号 |
| `data.list[].goodsSign` | `String` | 业务字段 `goodsSign` [待补充业务语义] |
| `data.list[].title` | `String` | 标题 |
| `data.list[].mainPic` | `String` | 业务字段 `mainPic` [待补充业务语义] |
| `data.list[].originalPrice` | `BigDecimal` | 商品原价（元） |
| `data.list[].actualPrice` | `BigDecimal` | 券后价（元） |
| `data.list[].couponPrice` | `BigDecimal` | 优惠券金额（元） |
| `data.list[].estimateRebateAmount` | `BigDecimal` | 预估返利金额（元） |
| `data.list[].monthSales` | `Long` | 业务字段 `monthSales` [待补充业务语义] |
| `data.list[].shopName` | `String` | 业务字段 `shopName` [待补充业务语义] |
| `data.list[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
| `data.list[].updateTime` | `LocalDateTime` | 更新时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/favorite/page?pageNo=1&pageSize=10&platformCode=taobao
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
        "goodsId": "example",
        "goodsSign": "example",
        "title": "示例名称",
        "mainPic": "example",
        "originalPrice": 19.9,
        "actualPrice": 19.9,
        "couponPrice": 19.9,
        "estimateRebateAmount": 19.9,
        "monthSales": 100,
        "shopName": "示例名称",
        "createTime": 1764576000000,
        "updateTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

## 2.3 订单与返利资产（含 Token 兑换）

### 2.3.1 AppCpsOrderController（用户 APP - CPS 订单）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/order/AppCpsOrderController.java` ｜ 接口数：**4**

#### 2.3.1.1 获取我的 CPS 订单

- **接口名称与用途**：获取我的 CPS 订单
- **HTTP 方法与完整路径**：`GET /app-api/cps/order/page`
- **源码定位**：`AppCpsOrderController#getMyOrderPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/order/AppCpsOrderController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `orderStatus` | Query | `String` | 否 | 无 | 订单状态 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AppCpsOrderRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AppCpsOrderRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 订单ID |
| `data.list[].platformCode` | `String` | 平台编码 |
| `data.list[].platformOrderId` | `String` | 平台订单号 |
| `data.list[].itemId` | `String` | 商品ID |
| `data.list[].itemTitle` | `String` | 商品标题 |
| `data.list[].itemPic` | `String` | 商品主图 |
| `data.list[].itemPrice` | `BigDecimal` | 商品原价（元） |
| `data.list[].finalPrice` | `BigDecimal` | 券后价（元） |
| `data.list[].couponAmount` | `BigDecimal` | 优惠券金额（元） |
| `data.list[].commissionAmount` | `BigDecimal` | 预估佣金金额（元） |
| `data.list[].estimateRebate` | `BigDecimal` | 预估返利金额（元） |
| `data.list[].realRebate` | `BigDecimal` | 实际返利金额（元） |
| `data.list[].orderStatus` | `String` | 订单状态 |
| `data.list[].rebateFreezeStatus` | `String` | 返利冻结状态 |
| `data.list[].syncTime` | `LocalDateTime` | 同步时间 |
| `data.list[].settleTime` | `LocalDateTime` | 结算时间 |
| `data.list[].rebateTime` | `LocalDateTime` | 返利入账时间 |
| `data.list[].refundTime` | `LocalDateTime` | 退款时间 |
| `data.list[].confirmReceiptTime` | `LocalDateTime` | 确认收货时间 |
| `data.list[].planUnfreezeTime` | `LocalDateTime` | 计划解冻时间 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/order/page?pageNo=1&pageSize=10&platformCode=taobao&orderStatus=settled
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
        "itemId": "example",
        "itemTitle": "示例名称",
        "itemPic": "example",
        "itemPrice": 19.9,
        "finalPrice": 19.9,
        "couponAmount": 19.9,
        "commissionAmount": 19.9,
        "estimateRebate": 19.9,
        "realRebate": 19.9,
        "orderStatus": "SUCCESS",
        "rebateFreezeStatus": "SUCCESS",
        "syncTime": 1764576000000,
        "settleTime": 1764576000000,
        "rebateTime": 1764576000000,
        "refundTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：强身份隔离：仅返回当前登录会员名下已归因的订单；订单申领（claim）受归因核验与状态校验约束。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.3.1.2 获取我的 CPS 订单详情

- **接口名称与用途**：获取我的 CPS 订单详情
- **HTTP 方法与完整路径**：`GET /app-api/cps/order/{id}`
- **源码定位**：`AppCpsOrderController#getMyOrder`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/order/AppCpsOrderController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Path | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AppCpsOrderRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AppCpsOrderRespVO` | 返回对象 |
| `data.id` | `Long` | 订单ID |
| `data.platformCode` | `String` | 平台编码 |
| `data.platformOrderId` | `String` | 平台订单号 |
| `data.itemId` | `String` | 商品ID |
| `data.itemTitle` | `String` | 商品标题 |
| `data.itemPic` | `String` | 商品主图 |
| `data.itemPrice` | `BigDecimal` | 商品原价（元） |
| `data.finalPrice` | `BigDecimal` | 券后价（元） |
| `data.couponAmount` | `BigDecimal` | 优惠券金额（元） |
| `data.commissionAmount` | `BigDecimal` | 预估佣金金额（元） |
| `data.estimateRebate` | `BigDecimal` | 预估返利金额（元） |
| `data.realRebate` | `BigDecimal` | 实际返利金额（元） |
| `data.orderStatus` | `String` | 订单状态 |
| `data.rebateFreezeStatus` | `String` | 返利冻结状态 |
| `data.syncTime` | `LocalDateTime` | 同步时间 |
| `data.settleTime` | `LocalDateTime` | 结算时间 |
| `data.rebateTime` | `LocalDateTime` | 返利入账时间 |
| `data.refundTime` | `LocalDateTime` | 退款时间 |
| `data.confirmReceiptTime` | `LocalDateTime` | 确认收货时间 |
| `data.planUnfreezeTime` | `LocalDateTime` | 计划解冻时间 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/order/1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1,
    "platformCode": "taobao",
    "platformOrderId": "1234567890",
    "itemId": "example",
    "itemTitle": "示例名称",
    "itemPic": "example",
    "itemPrice": 19.9,
    "finalPrice": 19.9,
    "couponAmount": 19.9,
    "commissionAmount": 19.9,
    "estimateRebate": 19.9,
    "realRebate": 19.9,
    "orderStatus": "SUCCESS",
    "rebateFreezeStatus": "SUCCESS",
    "syncTime": 1764576000000,
    "settleTime": 1764576000000,
    "rebateTime": 1764576000000,
    "refundTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：强身份隔离：仅返回当前登录会员名下已归因的订单；订单申领（claim）受归因核验与状态校验约束。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.3.1.3 按平台订单号找回订单

- **接口名称与用途**：按平台订单号找回订单
- **HTTP 方法与完整路径**：`POST /app-api/cps/order/claim`
- **源码定位**：`AppCpsOrderController#claimOrder`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/order/AppCpsOrderController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Body | `String` | 是 | @NotBlank(平台编码不能为空), @Size(max = 32, message = "平台编码长度不能超过32个字符") | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `platformOrderId` | Body | `String` | 是 | @NotBlank(订单号不能为空), @Size(max = 128, message = "订单号长度不能超过128个字符") | 关联对象编号 `platformOrderId` [待补充业务语义] |
| `orderTime` | Body | `LocalDateTime` | 否 | 无 | 时间字段（`Asia/Shanghai`）[待补充业务语义]；格式 `@DateTimeFormat(pattern=FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)` |
| `payAmount` | Body | `BigDecimal` | 否 | 无 | 业务字段 `payAmount` [待补充业务语义] |
| `itemTitle` | Body | `String` | 否 | @Size(max = 512, message = "商品名称长度不能超过512个字符") | 业务字段 `itemTitle` [待补充业务语义] |
| `idempotencyKey` | Body | `String` | 是 | @NotBlank(幂等键不能为空), @Size(max = 128, message = "幂等键长度不能超过128个字符") | 幂等键（防重复提交） |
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
  "platformCode": "taobao",
  "platformOrderId": "taobao",
  "orderTime": 1764576000000,
  "payAmount": 19.9,
  "itemTitle": "示例名称",
  "idempotencyKey": "idem-20261201-0001"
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
- **关键业务规则 / 幂等 / 安全备注**：强身份隔离：仅返回当前登录会员名下已归因的订单；订单申领（claim）受归因核验与状态校验约束。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.3.1.4 查询我的订单申领记录

- **接口名称与用途**：查询我的订单申领记录
- **HTTP 方法与完整路径**：`GET /app-api/cps/order/claim/list`
- **源码定位**：`AppCpsOrderController#getMyClaims`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/order/AppCpsOrderController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<CpsOrderClaimResult>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpsOrderClaimResult>` | 返回列表 |
| `data[].claimId` | `Long` | 关联对象编号 `claimId` [待补充业务语义] |
| `data[].orderId` | `Long` | 订单编号 |
| `data[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data[].platformOrderId` | `String` | 关联对象编号 `platformOrderId` [待补充业务语义] |
| `data[].status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data[].message` | `String` | 业务字段 `message` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/order/claim/list
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "claimId": 1001,
      "orderId": 1001,
      "platformCode": "taobao",
      "platformOrderId": "taobao",
      "status": "SUCCESS",
      "message": "example"
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：强身份隔离：仅返回当前登录会员名下已归因的订单；订单申领（claim）受归因核验与状态校验约束。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

### 2.3.2 AppCpsRebateController（用户 APP - 我的返利）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/rebate/AppCpsRebateController.java` ｜ 接口数：**7**

#### 2.3.2.1 获取我的返利账户

- **接口名称与用途**：获取我的返利账户（返回当前登录会员的返利账户余额信息）
- **HTTP 方法与完整路径**：`GET /app-api/cps/rebate/account`
- **源码定位**：`AppCpsRebateController#getMyAccount`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/rebate/AppCpsRebateController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<AppCpsRebateAccountRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AppCpsRebateAccountRespVO` | 返回对象 |
| `data.id` | `Long` | 账户ID |
| `data.totalRebate` | `BigDecimal` | 累计返利总额 |
| `data.availableBalance` | `BigDecimal` | 可用余额 |
| `data.pendingRebate` | `BigDecimal` | 待平台结算返利 |
| `data.frozenBalance` | `BigDecimal` | 冻结余额 |
| `data.debtBalance` | `BigDecimal` | 欠款余额 |
| `data.withdrawableBalance` | `BigDecimal` | 可提现余额 |
| `data.exchangeableBalance` | `BigDecimal` | 可兑换余额 |
| `data.withdrawnAmount` | `BigDecimal` | 已提现金额 |
| `data.status` | `Integer` | 账户状态（0冻结 1正常） |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/rebate/account
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1001,
    "totalRebate": 19.9,
    "availableBalance": 19.9,
    "pendingRebate": 19.9,
    "frozenBalance": 19.9,
    "debtBalance": 19.9,
    "withdrawableBalance": 19.9,
    "exchangeableBalance": 19.9,
    "withdrawnAmount": 19.9,
    "status": 1
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：强身份隔离：所有接口均从 `SecurityFrameworkUtils.getLoginUserId()` 获取当前登录会员 ID，严禁信任请求体中的 `memberId`/`userId`。Token 兑换仅允许使用 `AVAILABLE` 可用余额，必须携带 `idempotencyKey` 防止重复扣款；查询兑换单时会校验归属权，越权统一返回 `1100014000`。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.3.2.2 获取我的返利记录分页

- **接口名称与用途**：获取我的返利记录分页
- **HTTP 方法与完整路径**：`GET /app-api/cps/rebate/record/page`
- **源码定位**：`AppCpsRebateController#getMyRebateRecordPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/rebate/AppCpsRebateController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 否 | 无 | 页码，从1开始；默认值 `1` |
| `pageSize` | Query | `Integer` | 否 | 无 | 每页数量，默认10；默认值 `10` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AppCpsRebateRecordRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AppCpsRebateRecordRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键ID |
| `data.list[].platformCode` | `String` | 平台编码（taobao/jd/pdd/douyin） |
| `data.list[].platformOrderId` | `String` | 平台订单号 |
| `data.list[].itemTitle` | `String` | 商品标题 |
| `data.list[].orderAmount` | `BigDecimal` | 订单金额 |
| `data.list[].rebateAmount` | `BigDecimal` | 返利金额 |
| `data.list[].rebateType` | `String` | 返利类型（rebate=正常返利, reverse=退款扣回） |
| `data.list[].rebateStatus` | `String` | 返利状态（received=已到账, refunded=已扣回） |
| `data.list[].createTime` | `LocalDateTime` | 创建时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/rebate/record/page?pageNo=1&pageSize=10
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
        "platformOrderId": "taobao",
        "itemTitle": "示例名称",
        "orderAmount": 19.9,
        "rebateAmount": 19.9,
        "rebateType": "example",
        "rebateStatus": "SUCCESS",
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：强身份隔离：所有接口均从 `SecurityFrameworkUtils.getLoginUserId()` 获取当前登录会员 ID，严禁信任请求体中的 `memberId`/`userId`。Token 兑换仅允许使用 `AVAILABLE` 可用余额，必须携带 `idempotencyKey` 防止重复扣款；查询兑换单时会校验归属权，越权统一返回 `1100014000`。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.3.2.3 获取我的返利欠款汇总

- **接口名称与用途**：获取我的返利欠款汇总
- **HTTP 方法与完整路径**：`GET /app-api/cps/rebate/debt/summary`
- **源码定位**：`AppCpsRebateController#getMyDebtSummary`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/rebate/AppCpsRebateController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<AppCpsRebateDebtSummaryRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AppCpsRebateDebtSummaryRespVO` | 返回对象 |
| `data.debtCount` | `Long` | 欠款记录数 |
| `data.originalDebtCent` | `Long` | 原始欠款金额，单位：分 |
| `data.repaidDebtCent` | `Long` | 已偿还金额，单位：分 |
| `data.waivedDebtCent` | `Long` | 已减免金额，单位：分 |
| `data.outstandingDebtCent` | `Long` | 未偿还金额，单位：分 |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/rebate/debt/summary
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "debtCount": 19900,
    "originalDebtCent": 19900,
    "repaidDebtCent": 19900,
    "waivedDebtCent": 19900,
    "outstandingDebtCent": 19900
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：强身份隔离：所有接口均从 `SecurityFrameworkUtils.getLoginUserId()` 获取当前登录会员 ID，严禁信任请求体中的 `memberId`/`userId`。Token 兑换仅允许使用 `AVAILABLE` 可用余额，必须携带 `idempotencyKey` 防止重复扣款；查询兑换单时会校验归属权，越权统一返回 `1100014000`。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.3.2.4 获取我的欠款偿还流水分页

- **接口名称与用途**：获取我的欠款偿还流水分页
- **HTTP 方法与完整路径**：`GET /app-api/cps/rebate/debt/repayment/page`
- **源码定位**：`AppCpsRebateController#getMyDebtRepaymentPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/rebate/AppCpsRebateController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 否 | 无 | 页码，从 1 开始；默认值 `1` |
| `pageSize` | Query | `Integer` | 否 | 无 | 每页条数（最大 200；导出可传 -1）；默认值 `10` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AppCpsRebateDebtRepaymentRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AppCpsRebateDebtRepaymentRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 流水编号 |
| `data.list[].businessType` | `String` | 业务类型 |
| `data.list[].businessId` | `String` | 来源业务单号 |
| `data.list[].orderId` | `Long` | 来源订单编号 |
| `data.list[].debtChangeCent` | `Long` | 欠款变化金额，负数表示偿还，单位：分 |
| `data.list[].debtBeforeCent` | `Long` | 变化前欠款余额，单位：分 |
| `data.list[].debtAfterCent` | `Long` | 变化后欠款余额，单位：分 |
| `data.list[].reason` | `String` | 变更原因 |
| `data.list[].createTime` | `LocalDateTime` | 偿还时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/rebate/debt/repayment/page?pageNo=1&pageSize=10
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
        "businessType": "example",
        "businessId": "example",
        "orderId": 1001,
        "debtChangeCent": 19900,
        "debtBeforeCent": 19900,
        "debtAfterCent": 19900,
        "reason": "example",
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：强身份隔离：所有接口均从 `SecurityFrameworkUtils.getLoginUserId()` 获取当前登录会员 ID，严禁信任请求体中的 `memberId`/`userId`。Token 兑换仅允许使用 `AVAILABLE` 可用余额，必须携带 `idempotencyKey` 防止重复扣款；查询兑换单时会校验归属权，越权统一返回 `1100014000`。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.3.2.5 预估返利兑换 AI Token

- **接口名称与用途**：预估返利兑换 AI Token
- **HTTP 方法与完整路径**：`POST /app-api/cps/rebate/token-exchange/preview`
- **源码定位**：`AppCpsRebateController#previewTokenExchange`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/rebate/AppCpsRebateController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `amount` | Body | `BigDecimal` | 是 | @NotNull(兑换金额不能为空), @DecimalMin(value = "0.01", message = "兑换金额必须大于0") | 业务字段 `amount` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<CpsAitokenExchangePreviewRespDTO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsAitokenExchangePreviewRespDTO` | 返回对象 |
| `data.userId` | `Long` | 用户编号 |
| `data.tenantId` | `String` | 租户编号 |
| `data.sourceSystem` | `String` | 业务字段 `sourceSystem` [待补充业务语义] |
| `data.sourceAsset` | `String` | 业务字段 `sourceAsset` [待补充业务语义] |
| `data.sourceAmount` | `BigDecimal` | 业务字段 `sourceAmount` [待补充业务语义] |
| `data.targetAsset` | `String` | 业务字段 `targetAsset` [待补充业务语义] |
| `data.exchangeRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.targetTokens` | `Long` | 业务字段 `targetTokens` [待补充业务语义] |
| `data.fee` | `BigDecimal` | 业务字段 `fee` [待补充业务语义] |
| `data.actualTokens` | `Long` | 业务字段 `actualTokens` [待补充业务语义] |
| `data.bonusRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.bonusTokens` | `Long` | 业务字段 `bonusTokens` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "amount": 19.9
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "userId": 1001,
    "tenantId": "example",
    "sourceSystem": "example",
    "sourceAsset": "example",
    "sourceAmount": 19.9,
    "targetAsset": "example",
    "exchangeRate": 0.15,
    "targetTokens": 100,
    "fee": 19.9,
    "actualTokens": 100,
    "bonusRate": 0.15,
    "bonusTokens": 100
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：强身份隔离：所有接口均从 `SecurityFrameworkUtils.getLoginUserId()` 获取当前登录会员 ID，严禁信任请求体中的 `memberId`/`userId`。Token 兑换仅允许使用 `AVAILABLE` 可用余额，必须携带 `idempotencyKey` 防止重复扣款；查询兑换单时会校验归属权，越权统一返回 `1100014000`。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.3.2.6 提交返利兑换 AI Token

- **接口名称与用途**：提交返利兑换 AI Token
- **HTTP 方法与完整路径**：`POST /app-api/cps/rebate/token-exchange/submit`
- **源码定位**：`AppCpsRebateController#submitTokenExchange`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/rebate/AppCpsRebateController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `amount` | Body | `BigDecimal` | 是 | @NotNull(兑换金额不能为空), @DecimalMin(value = "0.01", message = "兑换金额必须大于0") | 业务字段 `amount` [待补充业务语义] |
| `idempotencyKey` | Body | `String` | 是 | @NotBlank(幂等键不能为空) | 幂等键（防重复提交） |
- **响应体结构表**：统一响应包装 `CommonResult<CpsRebateTokenExchangeOrderDO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsRebateTokenExchangeOrderDO` | 返回对象 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.deleted` | `Boolean` | 是否删除 |
| `data.tenantId` | `Long` | 多租户编号 |
| `data.id` | `Long` | 主键编号 |
| `data.exchangeOrderNo` | `String` | 业务字段 `exchangeOrderNo` [待补充业务语义] |
| `data.memberId` | `Long` | 会员编号 |
| `data.sourceSystem` | `String` | 业务字段 `sourceSystem` [待补充业务语义] |
| `data.sourceAsset` | `String` | 业务字段 `sourceAsset` [待补充业务语义] |
| `data.sourceAmount` | `BigDecimal` | 业务字段 `sourceAmount` [待补充业务语义] |
| `data.targetAsset` | `String` | 业务字段 `targetAsset` [待补充业务语义] |
| `data.targetTokens` | `Long` | 业务字段 `targetTokens` [待补充业务语义] |
| `data.exchangeRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.freezeRecordId` | `Long` | 关联对象编号 `freezeRecordId` [待补充业务语义] |
| `data.aitokenExchangeOrderId` | `String` | 关联对象编号 `aitokenExchangeOrderId` [待补充业务语义] |
| `data.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.failureReason` | `String` | 业务字段 `failureReason` [待补充业务语义] |
| `data.idempotencyKey` | `String` | 幂等键（防重复提交） |
| `data.completedAt` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.retryCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.nextRetryTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.lastCompensationAt` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.statusVersion` | `Integer` | 业务字段 `statusVersion` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```json
{
  "amount": 19.9,
  "idempotencyKey": "idem-20261201-0001"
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
}
```
- **关键业务规则 / 幂等 / 安全备注**：强身份隔离：所有接口均从 `SecurityFrameworkUtils.getLoginUserId()` 获取当前登录会员 ID，严禁信任请求体中的 `memberId`/`userId`。Token 兑换仅允许使用 `AVAILABLE` 可用余额，必须携带 `idempotencyKey` 防止重复扣款；查询兑换单时会校验归属权，越权统一返回 `1100014000`。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.3.2.7 查询返利兑换 AI Token 订单

- **接口名称与用途**：查询返利兑换 AI Token 订单
- **HTTP 方法与完整路径**：`GET /app-api/cps/rebate/token-exchange/{exchangeOrderNo}`
- **源码定位**：`AppCpsRebateController#getTokenExchangeOrder`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/rebate/AppCpsRebateController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `exchangeOrderNo` | Path | `String` | 是 | 无 | 业务字段 `exchangeOrderNo` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<CpsRebateTokenExchangeOrderDO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `CpsRebateTokenExchangeOrderDO` | 返回对象 |
| `data.createTime` | `LocalDateTime` | 创建时间 |
| `data.updateTime` | `LocalDateTime` | 最后更新时间 |
| `data.creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data.deleted` | `Boolean` | 是否删除 |
| `data.tenantId` | `Long` | 多租户编号 |
| `data.id` | `Long` | 主键编号 |
| `data.exchangeOrderNo` | `String` | 业务字段 `exchangeOrderNo` [待补充业务语义] |
| `data.memberId` | `Long` | 会员编号 |
| `data.sourceSystem` | `String` | 业务字段 `sourceSystem` [待补充业务语义] |
| `data.sourceAsset` | `String` | 业务字段 `sourceAsset` [待补充业务语义] |
| `data.sourceAmount` | `BigDecimal` | 业务字段 `sourceAmount` [待补充业务语义] |
| `data.targetAsset` | `String` | 业务字段 `targetAsset` [待补充业务语义] |
| `data.targetTokens` | `Long` | 业务字段 `targetTokens` [待补充业务语义] |
| `data.exchangeRate` | `BigDecimal` | 比例/比率字段 [待补充业务语义] |
| `data.freezeRecordId` | `Long` | 关联对象编号 `freezeRecordId` [待补充业务语义] |
| `data.aitokenExchangeOrderId` | `String` | 关联对象编号 `aitokenExchangeOrderId` [待补充业务语义] |
| `data.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.failureReason` | `String` | 业务字段 `failureReason` [待补充业务语义] |
| `data.idempotencyKey` | `String` | 幂等键（防重复提交） |
| `data.completedAt` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.retryCount` | `Integer` | 数量统计字段 [待补充业务语义] |
| `data.nextRetryTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.lastCompensationAt` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.statusVersion` | `Integer` | 业务字段 `statusVersion` [待补充业务语义] |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/rebate/token-exchange/1001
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
}
```
- **关键业务规则 / 幂等 / 安全备注**：强身份隔离：所有接口均从 `SecurityFrameworkUtils.getLoginUserId()` 获取当前登录会员 ID，严禁信任请求体中的 `memberId`/`userId`。Token 兑换仅允许使用 `AVAILABLE` 可用余额，必须携带 `idempotencyKey` 防止重复扣款；查询兑换单时会校验归属权，越权统一返回 `1100014000`。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

## 2.4 提现与收款账户

### 2.4.1 AppCpsWithdrawAccountController（用户 APP - CPS 提现账户）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/withdraw/AppCpsWithdrawAccountController.java` ｜ 接口数：**4**

#### 2.4.1.1 获取我的提现账户列表

- **接口名称与用途**：获取我的提现账户列表
- **HTTP 方法与完整路径**：`GET /app-api/cps/withdraw-account/list`
- **源码定位**：`AppCpsWithdrawAccountController#getMyAccountList`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/withdraw/AppCpsWithdrawAccountController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<List<AppCpsWithdrawAccountRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AppCpsWithdrawAccountRespVO>` | 返回列表 |
| `data[].id` | `Long` | 账户编号 |
| `data[].type` | `String` | 账户类型（alipay:支付宝 wechat:微信 bank:银行卡） |
| `data[].account` | `String` | 提现账号 |
| `data[].accountMasked` | `String` | 脱敏提现账号 |
| `data[].accountName` | `String` | 真实姓名 |
| `data[].accountNameMasked` | `String` | 脱敏真实姓名 |
| `data[].bankName` | `String` | 开户行 |
| `data[].isDefault` | `Boolean` | 是否默认账户 |
| `data[].lastUsedTime` | `LocalDateTime` | 最近使用时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/withdraw-account/list
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 10,
      "type": "alipay",
      "account": "13800138000",
      "accountMasked": "138****8000",
      "accountName": "张三",
      "accountNameMasked": "*三",
      "bankName": "招商银行",
      "isDefault": true,
      "lastUsedTime": 1764576000000
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：强身份隔离：仅可查询/维护当前登录会员名下的提现账户，重复绑定同一账户返回 `1100007005`。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.4.1.2 保存提现账户（新增或修改）

- **接口名称与用途**：保存提现账户（新增或修改）
- **HTTP 方法与完整路径**：`POST /app-api/cps/withdraw-account/save`
- **源码定位**：`AppCpsWithdrawAccountController#saveAccount`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/withdraw/AppCpsWithdrawAccountController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Body | `Long` | 否 | 无 | 账户编号（修改时传入） |
| `type` | Body | `String` | 是 | @NotBlank(账户类型不能为空), @Pattern(regexp = "alipay\|wechat\|bank", message = "账户类型仅支持 alipay、wechat 或 bank") | 账户类型（alipay:支付宝 wechat:微信 bank:银行卡） |
| `account` | Body | `String` | 是 | @NotBlank(提现账号不能为空), @Size(max = 128, message = "提现账号不能超过128位") | 提现账号 |
| `accountName` | Body | `String` | 是 | @NotBlank(真实姓名不能为空), @Size(max = 64, message = "真实姓名不能超过64位") | 真实姓名 |
| `bankName` | Body | `String` | 否 | @Size(max = 64, message = "开户行不能超过64位") | 开户行（银行卡时有效） |
| `isDefault` | Body | `Boolean` | 否 | 无 | 是否设为默认账户 |
| `smsCode` | Body | `String` | 否 | 无 | 短信验证码（用于高安全绑定） |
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
  "type": "alipay",
  "account": "13800138000",
  "accountName": "张三",
  "bankName": "招商银行",
  "isDefault": true,
  "smsCode": "123456"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：强身份隔离：仅可查询/维护当前登录会员名下的提现账户，重复绑定同一账户返回 `1100007005`。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.4.1.3 设置默认提现账户

- **接口名称与用途**：设置默认提现账户
- **HTTP 方法与完整路径**：`PUT /app-api/cps/withdraw-account/set-default`
- **源码定位**：`AppCpsWithdrawAccountController#setDefaultAccount`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/withdraw/AppCpsWithdrawAccountController.java`）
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
PUT /app-api/cps/withdraw-account/set-default?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：强身份隔离：仅可查询/维护当前登录会员名下的提现账户，重复绑定同一账户返回 `1100007005`。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.4.1.4 删除提现账户

- **接口名称与用途**：删除提现账户
- **HTTP 方法与完整路径**：`DELETE /app-api/cps/withdraw-account/delete`
- **源码定位**：`AppCpsWithdrawAccountController#deleteAccount`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/withdraw/AppCpsWithdrawAccountController.java`）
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
DELETE /app-api/cps/withdraw-account/delete?id=1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：强身份隔离：仅可查询/维护当前登录会员名下的提现账户，重复绑定同一账户返回 `1100007005`。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

### 2.4.2 AppCpsWithdrawController（用户 APP - CPS 提现）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/withdraw/AppCpsWithdrawController.java` ｜ 接口数：**3**

#### 2.4.2.1 申请提现

- **接口名称与用途**：申请提现
- **HTTP 方法与完整路径**：`POST /app-api/cps/withdraw/create`
- **源码定位**：`AppCpsWithdrawController#createWithdraw`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/withdraw/AppCpsWithdrawController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `accountId` | Body | `Long` | 否 | 无 | 绑定的提现账户ID（优先传绑定账户） |
| `amountCent` | Body | `Long` | 是 | @Min(value = 1, message = "提现金额必须大于0"), @Max(value = Integer.MAX_VALUE, message = "提现金额超出单笔上限"), @NotNull(提现金额不能为空) | 金额字段（单位：分）[待补充业务语义] |
| `withdrawType` | Body | `String` | 否 | @Pattern(regexp = "alipay\|wechat\|bank", message = "提现类型仅支持 alipay、wechat 或 bank") | 业务字段 `withdrawType` [待补充业务语义] |
| `withdrawAccount` | Body | `String` | 否 | @Size(max = 128) | 数量统计字段 [待补充业务语义] |
| `withdrawAccountName` | Body | `String` | 否 | @Size(max = 64) | 业务字段 `withdrawAccountName` [待补充业务语义] |
| `smsCode` | Body | `String` | 否 | 无 | 短信验证码（大额提现或敏感出金时必填） |
| `idempotencyKey` | Body | `String` | 是 | @NotBlank(幂等键不能为空), @Size(max = 128) | 幂等键（防重复提交） |
- **响应体结构表**：统一响应包装 `CommonResult<Long>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Long` | 返回的主键编号/数值 |
- **请求 / 响应 JSON 示例**：

```json
{
  "accountId": 101,
  "amountCent": 19900,
  "withdrawType": "example",
  "withdrawAccount": "example",
  "withdrawAccountName": "示例名称",
  "smsCode": "123456",
  "idempotencyKey": "idem-20261201-0001"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": 1001
}
```
- **关键业务规则 / 幂等 / 安全备注**：强身份隔离：会员身份从登录态获取；提现申请校验实名一致性、单笔最小/最大金额、日次数/日累计金额及必要时的短信验证码（`1100007009`）。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.4.2.2 获取我的提现记录

- **接口名称与用途**：获取我的提现记录
- **HTTP 方法与完整路径**：`GET /app-api/cps/withdraw/page`
- **源码定位**：`AppCpsWithdrawController#getMyWithdrawPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/withdraw/AppCpsWithdrawController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 否 | 无 | 页码，从 1 开始；默认值 `1` |
| `pageSize` | Query | `Integer` | 否 | 无 | 每页条数（最大 200；导出可传 -1）；默认值 `10` |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AppCpsWithdrawRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AppCpsWithdrawRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 主键编号 |
| `data.list[].withdrawNo` | `String` | 业务字段 `withdrawNo` [待补充业务语义] |
| `data.list[].withdrawType` | `String` | 业务字段 `withdrawType` [待补充业务语义] |
| `data.list[].amountCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.list[].status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.list[].transferStatus` | `String` | 业务字段 `transferStatus` [待补充业务语义] |
| `data.list[].reviewNote` | `String` | 业务字段 `reviewNote` [待补充业务语义] |
| `data.list[].transferTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.list[].createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/withdraw/page?pageNo=1&pageSize=10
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
        "withdrawNo": "example",
        "withdrawType": "example",
        "amountCent": 19900,
        "status": "SUCCESS",
        "transferStatus": "SUCCESS",
        "reviewNote": "example",
        "transferTime": 1764576000000,
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：强身份隔离：会员身份从登录态获取；提现申请校验实名一致性、单笔最小/最大金额、日次数/日累计金额及必要时的短信验证码（`1100007009`）。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.4.2.3 获取我的提现详情

- **接口名称与用途**：获取我的提现详情
- **HTTP 方法与完整路径**：`GET /app-api/cps/withdraw/{id}`
- **源码定位**：`AppCpsWithdrawController#getMyWithdraw`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/withdraw/AppCpsWithdrawController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `id` | Path | `Long` | 是 | 无 | 主键编号 |
- **响应体结构表**：统一响应包装 `CommonResult<AppCpsWithdrawRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AppCpsWithdrawRespVO` | 返回对象 |
| `data.id` | `Long` | 主键编号 |
| `data.withdrawNo` | `String` | 业务字段 `withdrawNo` [待补充业务语义] |
| `data.withdrawType` | `String` | 业务字段 `withdrawType` [待补充业务语义] |
| `data.amountCent` | `Long` | 金额字段（单位：分）[待补充业务语义] |
| `data.status` | `String` | 状态码 [具体枚举见业务模块说明] |
| `data.transferStatus` | `String` | 业务字段 `transferStatus` [待补充业务语义] |
| `data.reviewNote` | `String` | 业务字段 `reviewNote` [待补充业务语义] |
| `data.transferTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data.createTime` | `LocalDateTime` | 创建时间（毫秒时间戳） |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/withdraw/1001
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "id": 1001,
    "withdrawNo": "example",
    "withdrawType": "example",
    "amountCent": 19900,
    "status": "SUCCESS",
    "transferStatus": "SUCCESS",
    "reviewNote": "example",
    "transferTime": 1764576000000,
    "createTime": 1764576000000
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：强身份隔离：会员身份从登录态获取；提现申请校验实名一致性、单笔最小/最大金额、日次数/日累计金额及必要时的短信验证码（`1100007009`）。 身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

## 2.5 推广员中心与营销短链跳转

### 2.5.1 AppCpsPromoterController（用户 APP - CPS 推广中心）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/promoter/AppCpsPromoterController.java` ｜ 接口数：**4**

#### 2.5.1.1 获得我的推广中心概览（邀请码、收益、团队人数）

- **接口名称与用途**：获得我的推广中心概览（邀请码、收益、团队人数）
- **HTTP 方法与完整路径**：`GET /app-api/cps/promoter/summary`
- **源码定位**：`AppCpsPromoterController#getPromoterSummary`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/promoter/AppCpsPromoterController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：
  无
- **响应体结构表**：统一响应包装 `CommonResult<AppCpsPromoterSummaryRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AppCpsPromoterSummaryRespVO` | 返回对象 |
| `data.inviteCode` | `String` | 专属邀请码 |
| `data.promoterLevel` | `Integer` | 推广员等级: 0普通会员 1初级团长 2中级合伙人 3高级合伙人 |
| `data.parentMemberId` | `Long` | 上级推荐人ID |
| `data.parentNickname` | `String` | 上级昵称 |
| `data.parentAvatar` | `String` | 上级头像 |
| `data.totalCommissionCent` | `Long` | 累计推广提成收益(分) |
| `data.totalCommissionYuan` | `BigDecimal` | 累计推广提成收益(元) |
| `data.totalOrdersCount` | `Integer` | 团队累计出单数 |
| `data.directTeamCount` | `Long` | 直推下级人数 |
| `data.indirectTeamCount` | `Long` | 间推下级人数 |
| `data.totalTeamCount` | `Long` | 团队总人数 |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/promoter/summary
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "inviteCode": "CP8866",
    "promoterLevel": 1,
    "parentMemberId": 100,
    "parentNickname": "张三",
    "parentAvatar": "https://...",
    "totalCommissionCent": 25800,
    "totalCommissionYuan": 258.0,
    "totalOrdersCount": 128,
    "directTeamCount": 12,
    "indirectTeamCount": 45,
    "totalTeamCount": 57
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.5.1.2 绑定上级推荐人

- **接口名称与用途**：绑定上级推荐人
- **HTTP 方法与完整路径**：`POST /app-api/cps/promoter/bind`
- **源码定位**：`AppCpsPromoterController#bindInviter`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/promoter/AppCpsPromoterController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `inviteCode` | Body | `String` | 是 | @NotBlank(邀请码不能为空) | 邀请码 |
- **响应体结构表**：统一响应包装 `CommonResult<Boolean>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `Boolean` | 操作是否成功（`true`/`false`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "inviteCode": "CP8866"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": true
}
```
- **关键业务规则 / 幂等 / 安全备注**：身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.5.1.3 分页查询我的推广团队成员

- **接口名称与用途**：分页查询我的推广团队成员
- **HTTP 方法与完整路径**：`GET /app-api/cps/promoter/team/page`
- **源码定位**：`AppCpsPromoterController#getTeamPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/promoter/AppCpsPromoterController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `level` | Query | `Integer` | 否 | 无 | 团队层级: 1直推 2间推，空表示全部 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AppCpsPromoterTeamMemberRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AppCpsPromoterTeamMemberRespVO>` | 当前页数据列表 |
| `data.list[].memberId` | `Long` | 会员ID |
| `data.list[].nickname` | `String` | 昵称 |
| `data.list[].avatar` | `String` | 头像 |
| `data.list[].mobile` | `String` | 手机号(脱敏) |
| `data.list[].level` | `Integer` | 关系层级: 1直推 2间推 |
| `data.list[].bindTime` | `LocalDateTime` | 绑定时间 |
| `data.list[].teamOrdersCount` | `Integer` | 团队累计出单数 |
| `data.list[].contributedCommissionCent` | `Long` | 该成员贡献提成金额(分) |
| `data.list[].contributedCommissionYuan` | `BigDecimal` | 该成员贡献提成金额(元) |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/promoter/team/page?pageNo=1&pageSize=10&level=1
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "total": 1,
    "list": [
      {
        "memberId": 101,
        "nickname": "李四",
        "avatar": "https://...",
        "mobile": "138****8888",
        "level": 1,
        "bindTime": 1764576000000,
        "teamOrdersCount": 15,
        "contributedCommissionCent": 1200,
        "contributedCommissionYuan": 12.0
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

#### 2.5.1.4 分页查询推广提成与出单记录

- **接口名称与用途**：分页查询推广提成与出单记录
- **HTTP 方法与完整路径**：`GET /app-api/cps/promoter/team-orders/page`
- **源码定位**：`AppCpsPromoterController#getTeamOrdersPage`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/promoter/AppCpsPromoterController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `pageNo` | Query | `Integer` | 是 | @NotNull(页码不能为空), @Min(value = 1, message = "页码最小值为 1") | 页码，从 1 开始；默认 `PAGE_NO` |
| `pageSize` | Query | `Integer` | 是 | @NotNull(每页条数不能为空), @Min(value = 1, message = "每页条数最小值为 1"), @Max(value = 200, message = "每页条数最大值为 200") | 每页条数，最大值为 200；默认 `PAGE_SIZE` |
| `splitRole` | Query | `String` | 否 | 无 | 分账角色过滤: self自购 parent_l1一级提成 grandparent_l2二级提成，空表示全部 |
- **响应体结构表**：统一响应包装 `CommonResult<PageResult<AppCpsPromoterOrderRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data.total` | `Long` | 总记录数 |
| `data.list` | `List<AppCpsPromoterOrderRespVO>` | 当前页数据列表 |
| `data.list[].id` | `Long` | 返利/提成记录ID |
| `data.list[].orderId` | `Long` | 订单ID |
| `data.list[].platformCode` | `String` | 电商平台编码 |
| `data.list[].platformOrderId` | `String` | 平台订单号 |
| `data.list[].itemId` | `String` | 商品ID |
| `data.list[].itemTitle` | `String` | 商品标题 |
| `data.list[].orderAmount` | `BigDecimal` | 订单金额(元) |
| `data.list[].commissionAmount` | `BigDecimal` | 总佣金金额(元) |
| `data.list[].rebateRate` | `BigDecimal` | 分账提成比例 |
| `data.list[].rebateAmount` | `BigDecimal` | 提成分润金额(元) |
| `data.list[].rebateAmountCent` | `Long` | 提成分润金额(分) |
| `data.list[].splitRole` | `String` | 分账角色: self自购 parent_l1一级提成 grandparent_l2二级提成 |
| `data.list[].sourceMemberId` | `Long` | 出单购买人会员ID |
| `data.list[].sourceMemberNickname` | `String` | 出单购买人昵称 |
| `data.list[].rebateStatus` | `String` | 状态: pending待结算/received已到账/refunded已扣回 |
| `data.list[].createTime` | `LocalDateTime` | 创建时间/出单时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/promoter/team-orders/page?pageNo=1&pageSize=10&splitRole=parent_l1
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
        "orderId": 5001,
        "platformCode": "taobao",
        "platformOrderId": "TB123456789",
        "itemId": "689123",
        "itemTitle": "夏季速干透气T恤",
        "orderAmount": 99.0,
        "commissionAmount": 20.0,
        "rebateRate": 25.0,
        "rebateAmount": 4.0,
        "rebateAmountCent": 400,
        "splitRole": "parent_l1",
        "sourceMemberId": 108,
        "sourceMemberNickname": "王小二",
        "rebateStatus": "received",
        "createTime": 1764576000000
      }
    ]
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：身份绑定：服务端从登录态 `SecurityFrameworkUtils.getLoginUserId()` 获取操作人/会员 ID，不信任客户端传参。

### 2.5.2 AppCpsMarketingController（用户 APP - CPS营销）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/marketing/AppCpsMarketingController.java` ｜ 接口数：**4**

#### 2.5.2.1 按 ID 查询有效营销活动

- **接口名称与用途**：按 ID 查询有效营销活动
- **HTTP 方法与完整路径**：`GET /app-api/cps/marketing/activities`
- **源码定位**：`AppCpsMarketingController#getActivities`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/marketing/AppCpsMarketingController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `ids` | Query | `List<Long>` | 是 | @NotEmpty(活动 ID 不能为空), @Size(max = 10, message = "活动 ID 最多 10 个") | 活动 ID 列表 |
- **响应体结构表**：统一响应包装 `CommonResult<List<AppCpsMarketingActivityCardRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AppCpsMarketingActivityCardRespVO>` | 返回列表 |
| `data[].id` | `Long` | 活动 ID |
| `data[].activityName` | `String` | 活动名称 |
| `data[].platformCode` | `String` | 平台编码 |
| `data[].platformName` | `String` | 平台名称 |
| `data[].mainPic` | `String` | 主图 |
| `data[].shortDesc` | `String` | 短描述 |
| `data[].rebateDesc` | `String` | 返利说明 |
| `data[].tagText` | `String` | 标签 |
| `data[].jumpType` | `String` | 跳转类型 |
| `data[].jumpUrl` | `String` | 跳转地址 |
| `data[].searchKeyword` | `String` | 搜索关键词 |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/marketing/activities
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1001,
      "activityName": "示例名称",
      "platformCode": "taobao",
      "platformName": "taobao",
      "mainPic": "example",
      "shortDesc": "example",
      "rebateDesc": "example",
      "tagText": "example",
      "jumpType": "example",
      "jumpUrl": "https://s.click.taobao.com/demo123",
      "searchKeyword": "无线蓝牙耳机"
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 2.5.2.2 查询营销活动中心

- **接口名称与用途**：查询营销活动中心
- **HTTP 方法与完整路径**：`GET /app-api/cps/marketing/activity-center`
- **源码定位**：`AppCpsMarketingController#getActivityCenter`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/marketing/AppCpsMarketingController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `platformCode` | Query | `String` | 否 | 无 | 平台编码 |
| `billingType` | Query | `String` | 否 | 无 | 结算类型 |
| `keyword` | Query | `String` | 否 | 无 | 关键词 |
- **响应体结构表**：统一响应包装 `CommonResult<List<AppCpsMarketingActivityRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AppCpsMarketingActivityRespVO>` | 返回列表 |
| `data[].id` | `Long` | 活动ID |
| `data[].activityName` | `String` | 活动名称 |
| `data[].activityType` | `String` | 活动类型 |
| `data[].platformCode` | `String` | 平台编码 |
| `data[].mainPic` | `String` | 主图 |
| `data[].shortDesc` | `String` | 短描述 |
| `data[].rebateDesc` | `String` | 返利说明 |
| `data[].billingType` | `String` | 结算类型 |
| `data[].promotionCount` | `Integer` | 推广数量 |
| `data[].tagText` | `String` | 标签 |
| `data[].jumpType` | `String` | 跳转类型 |
| `data[].jumpUrl` | `String` | 跳转地址 |
| `data[].searchKeyword` | `String` | 搜索关键词 |
| `data[].startTime` | `LocalDateTime` | 开始时间 |
| `data[].endTime` | `LocalDateTime` | 结束时间 |
| `data[].supportsList` | `Boolean` | 是否支持官方活动列表同步 |
| `data[].supportsPromotionLink` | `Boolean` | 是否支持官方推广转链 |
| `data[].supportsOrders` | `Boolean` | 是否支持订单同步 |
| `data[].supportsMiniProgram` | `Boolean` | 是否支持小程序素材 |
| `data[].supportsLocalLife` | `Boolean` | 是否本地生活活动 |
| `data[].linkStatus` | `String` | Current member entrance generation status |
| `data[].linkType` | `String` | Current member entrance type |
| `data[].linkMessage` | `String` | Current member entrance message |
| `data[].attributionStatus` | `String` | Current member attribution status |
| `data[].attributionMessage` | `String` | Current member attribution message |
| `data[].promotionUrl` | `String` | Current member official promotion URL |
| `data[].tpwd` | `String` | Current member platform command |
| `data[].promotionContent` | `String` | Current member promotion content |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/marketing/activity-center?platformCode=taobao&billingType=example&keyword=无线蓝牙耳机
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
    {
      "id": 1001,
      "activityName": "示例名称",
      "activityType": "example",
      "platformCode": "taobao",
      "mainPic": "example",
      "shortDesc": "example",
      "rebateDesc": "example",
      "billingType": "example",
      "promotionCount": 1,
      "tagText": "example",
      "jumpType": "example",
      "jumpUrl": "https://s.click.taobao.com/demo123",
      "searchKeyword": "无线蓝牙耳机",
      "startTime": 1764576000000,
      "endTime": 1764576000000,
      "supportsList": true,
      "supportsPromotionLink": true,
      "supportsOrders": true
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 2.5.2.3 查询已发布选品主题

- **接口名称与用途**：查询已发布选品主题
- **HTTP 方法与完整路径**：`GET /app-api/cps/marketing/selection-themes`
- **源码定位**：`AppCpsMarketingController#getSelectionThemes`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/marketing/AppCpsMarketingController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `keyword` | Query | `String` | 否 | 无 | 关键词 |
| `promotionEvent` | Query | `String` | 否 | 无 | 促销事件 |
- **响应体结构表**：统一响应包装 `CommonResult<List<AppCpsMarketingSelectionThemeRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AppCpsMarketingSelectionThemeRespVO>` | 返回列表 |
| `data[].id` | `Long` | 主题ID |
| `data[].themeCode` | `String` | 主题编码 |
| `data[].themeName` | `String` | 主题名称 |
| `data[].themeType` | `String` | 主题类型 |
| `data[].promotionEvent` | `String` | 促销事件 |
| `data[].platformCodes` | `String` | 平台编码集合 |
| `data[].vendorCode` | `String` | 供应商编码 |
| `data[].coverPic` | `String` | 封面图 |
| `data[].description` | `String` | 描述 |
| `data[].tags` | `String` | 标签 |
| `data[].aiSummary` | `String` | AI摘要 |
| `data[].startTime` | `LocalDateTime` | 开始时间 |
| `data[].endTime` | `LocalDateTime` | 结束时间 |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/marketing/selection-themes?keyword=无线蓝牙耳机&promotionEvent=example
```

```json
{
  "code": 0,
  "msg": "",
  "data": [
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
      "aiSummary": "example",
      "startTime": 1764576000000,
      "endTime": 1764576000000
    }
  ]
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 2.5.2.4 查询选品主题商品

- **接口名称与用途**：查询选品主题商品
- **HTTP 方法与完整路径**：`GET /app-api/cps/marketing/selection-theme-items`
- **源码定位**：`AppCpsMarketingController#getSelectionThemeItems`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/marketing/AppCpsMarketingController.java`）
- **鉴权与权限标识**：免登录（`@PermitAll`）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `themeId` | Query | `Long` | 是 | 无 | 关联对象编号 `themeId` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<List<AppCpsMarketingSelectionThemeItemRespVO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<AppCpsMarketingSelectionThemeItemRespVO>` | 返回列表 |
| `data[].id` | `Long` | 商品快照ID |
| `data[].themeId` | `Long` | 主题ID |
| `data[].platformCode` | `String` | 平台编码 |
| `data[].vendorCode` | `String` | 供应商编码 |
| `data[].goodsId` | `String` | 商品ID |
| `data[].goodsSign` | `String` | 商品签名 |
| `data[].title` | `String` | 标题 |
| `data[].mainPic` | `String` | 主图 |
| `data[].originalPrice` | `BigDecimal` | 原价 |
| `data[].actualPrice` | `BigDecimal` | 到手价 |
| `data[].couponPrice` | `BigDecimal` | 优惠券金额 |
| `data[].commissionRate` | `BigDecimal` | 佣金比例 |
| `data[].commissionAmount` | `BigDecimal` | 佣金金额 |
| `data[].monthSales` | `Long` | 月销量 |
| `data[].shopName` | `String` | 店铺名称 |
| `data[].brandName` | `String` | 品牌名称 |
| `data[].categoryName` | `String` | 类目名称 |
| `data[].activityTag` | `String` | 活动标签 |
| `data[].rankTag` | `String` | 榜单标签 |
| `data[].sellingPoint` | `String` | 卖点 |
| `data[].recommendScore` | `BigDecimal` | 推荐分 |
| `data[].recommendReason` | `String` | 推荐理由 |
| `data[].itemLink` | `String` | 商品链接 |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/marketing/selection-theme-items?themeId=1001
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
- **关键业务规则 / 幂等 / 安全备注**：无

### 2.5.3 AppCpsMarketingShortLinkRedirectController（AppCpsMarketingShortLinkRedirectController）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/marketing/AppCpsMarketingShortLinkRedirectController.java` ｜ 接口数：**1**

#### 2.5.3.1 营销短链 302 跳转并记录点击事件

- **接口名称与用途**：营销短链 302 跳转并记录点击事件
- **HTTP 方法与完整路径**：`GET /app-api/cps/s/{shortCode}`
- **源码定位**：`AppCpsMarketingShortLinkRedirectController#redirect`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/marketing/AppCpsMarketingShortLinkRedirectController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `shortCode` | Path | `String` | 是 | 无 | 业务字段 `shortCode` [待补充业务语义] |
- **响应体结构表**：HTTP 重定向响应：有效短码返回 `302 Found`（`Location` 指向目标推广链接），无效短码返回 `404 Not Found`
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cps/s/1001
```

```text
// HTTP 302 Found
// Location: https://s.click.taobao.com/demo123  (未命中时返回 HTTP 404 Not Found)
```
- **关键业务规则 / 幂等 / 安全备注**：公开访问短链跳转入口：命中有效 `shortCode` 返回 HTTP `302 Found` 并记录点击事件（`trustedSource=app-short-link-redirect`）；未命中返回 HTTP `404 Not Found` 重定向至 `/`。

## 2.6 CPX 任务大厅与内容资讯

### 2.6.1 AppCpxTaskController（用户 App - CPX 任务大厅）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/cpx/AppCpxTaskController.java` ｜ 接口数：**4**

#### 2.6.1.1 查询 CPX 任务大厅，默认 CPS 优先

- **接口名称与用途**：查询 CPX 任务大厅，默认 CPS 优先
- **HTTP 方法与完整路径**：`GET /app-api/cpx/task/list`
- **源码定位**：`AppCpxTaskController#listTasks`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/cpx/AppCpxTaskController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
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
GET /app-api/cpx/task/list?keyword=无线蓝牙耳机&promotionMethod=CPS&limit=1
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

#### 2.6.1.2 查询 CPX 任务详情

- **接口名称与用途**：查询 CPX 任务详情
- **HTTP 方法与完整路径**：`GET /app-api/cpx/task/get`
- **源码定位**：`AppCpxTaskController#getTask`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/cpx/AppCpxTaskController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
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
GET /app-api/cpx/task/get?id=1001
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

#### 2.6.1.3 生成 CPX tracking link

- **接口名称与用途**：生成 CPX tracking link
- **HTTP 方法与完整路径**：`POST /app-api/cpx/task/tracking-link`
- **源码定位**：`AppCpxTaskController#generateTrackingLink`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/cpx/AppCpxTaskController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `taskId` | Body | `Long` | 是 | @NotNull(任务编号不能为空) | 任务编号 |
| `offerId` | Body | `Long` | 否 | 无 | 关联对象编号 `offerId` [待补充业务语义] |
| `materialId` | Body | `Long` | 否 | 无 | 关联对象编号 `materialId` [待补充业务语义] |
| `adzoneId` | Body | `String` | 否 | 无 | 关联对象编号 `adzoneId` [待补充业务语义] |
| `channelCode` | Body | `String` | 否 | 无 | 业务字段 `channelCode` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<AppCpxTrackingLinkRespVO>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `AppCpxTrackingLinkRespVO` | 返回对象 |
| `data.trackingId` | `String` | CPX 跟踪链接归因编号 |
| `data.trackingUrl` | `String` | 业务字段 `trackingUrl` [待补充业务语义] |
| `data.targetUrl` | `String` | 业务字段 `targetUrl` [待补充业务语义] |
| `data.promotionMethod` | `String` | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `data.platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
- **请求 / 响应 JSON 示例**：

```json
{
  "taskId": 1001,
  "offerId": 1001,
  "materialId": 1001,
  "adzoneId": "example",
  "channelCode": "DEMO_CODE"
}
```

```json
{
  "code": 0,
  "msg": "",
  "data": {
    "trackingId": "example",
    "trackingUrl": "https://s.click.taobao.com/demo123",
    "targetUrl": "https://s.click.taobao.com/demo123",
    "promotionMethod": "CPS",
    "platformCode": "taobao"
  }
}
```
- **关键业务规则 / 幂等 / 安全备注**：无

#### 2.6.1.4 查询我的 CPX 转化

- **接口名称与用途**：查询我的 CPX 转化
- **HTTP 方法与完整路径**：`GET /app-api/cpx/task/my-conversions`
- **源码定位**：`AppCpxTaskController#getMyConversions`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/cpx/AppCpxTaskController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
- **请求参数表**：

| 字段名 | 位置 | 类型 | 必填 | 校验约束 | 说明与枚举值 |
| --- | --- | --- | --- | --- | --- |
| `limit` | Query | `Integer` | 否 | 无 | 业务字段 `limit` [待补充业务语义] |
- **响应体结构表**：统一响应包装 `CommonResult<List<CpxConversionDO>>`（外层含 `code`、`msg`、`data`）

| 字段名 | 类型 | 说明与枚举值 |
| --- | --- | --- |
| `code` | `Integer` | 状态码（`0` 表示成功，非 0 为业务/系统错误码） |
| `msg` | `String` | 错误提示信息（成功时为空字符串） |
| `data` | `List<CpxConversionDO>` | 返回列表 |
| `data[].createTime` | `LocalDateTime` | 创建时间 |
| `data[].updateTime` | `LocalDateTime` | 最后更新时间 |
| `data[].creator` | `String` | 创建者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data[].updater` | `String` | 更新者，目前使用 SysUser 的 id 编号 使用 String 类型的原因是，未来可能会存在非数值的情况，留好拓展性。 |
| `data[].deleted` | `Boolean` | 是否删除 |
| `data[].tenantId` | `Long` | 多租户编号 |
| `data[].id` | `Long` | 主键编号 |
| `data[].conversionNo` | `String` | 业务字段 `conversionNo` [待补充业务语义] |
| `data[].taskId` | `Long` | 任务编号 |
| `data[].trackingId` | `String` | CPX 跟踪链接归因编号 |
| `data[].platformCode` | `String` | 电商平台编码（`taobao`/`jd`/`pdd`/`douyin`/`didi`/`vip`） |
| `data[].promotionMethod` | `String` | CPX 推广计费方式（枚举 `CpxPromotionMethodEnum`: `CPS`/`CPA`/`CPL`/`CPM`/`CPC`/`OCPA`） |
| `data[].sourceEventId` | `String` | 上游渠道来源事件唯一编号 |
| `data[].targetEventType` | `String` | 业务字段 `targetEventType` [待补充业务语义] |
| `data[].memberId` | `Long` | 会员编号 |
| `data[].amount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `data[].rewardAmount` | `Integer` | 金额字段（单位：分）[待补充业务语义] |
| `data[].conversionStatus` | `String` | 业务字段 `conversionStatus` [待补充业务语义] |
| `data[].settlementStatus` | `String` | 业务字段 `settlementStatus` [待补充业务语义] |
| `data[].confirmedTime` | `LocalDateTime` | 时间字段（`Asia/Shanghai`）[待补充业务语义] |
| `data[].remark` | `String` | 备注说明 |
- **请求 / 响应 JSON 示例**：

```http
GET /app-api/cpx/task/my-conversions?limit=1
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
- **关键业务规则 / 幂等 / 安全备注**：无

### 2.6.2 AppCpxArticleController（用户 App - CPX 资讯）

> 源码文件：`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/cpx/AppCpxArticleController.java` ｜ 接口数：**1**

#### 2.6.2.1 查询 CPX 资讯、教程和任务攻略

- **接口名称与用途**：查询 CPX 资讯、教程和任务攻略
- **HTTP 方法与完整路径**：`GET /app-api/cpx/article/list`
- **源码定位**：`AppCpxArticleController#listArticles`（`backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/cpx/AppCpxArticleController.java`）
- **鉴权与权限标识**：需会员端登录（`Authorization: Bearer <token>` + `tenant-id`）；权限标识：无（仅需登录态）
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
GET /app-api/cpx/article/list?keyword=无线蓝牙耳机&category=example&promotionMethod=CPS&limit=1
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
