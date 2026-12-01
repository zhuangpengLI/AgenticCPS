# 京东联盟官方 API 集成

当前 CPS 的 `official/jd` 客户端使用项目内的京东官方 Java SDK，支持以下系统业务能力：

- 商品查询：`jd.union.open.goods.query`；
- 京粉精选商品：`jd.union.open.goods.jingfen.query`（商品广场/选品主题使用）；
- 猜你喜欢：`jd.union.open.goods.recommend.query`（推荐 SKU 会自动二次调用商品查询补齐商品卡字段）；
- 优惠券领取情况：`jd.union.open.coupon.query`；
- 网站/App 转链：`jd.union.open.promotion.common.get`；
- 社交媒体转链：`jd.union.open.promotion.bysubunionid.get`；
- 工具商转链：`jd.union.open.promotion.byunionid.get`；
- 普通订单行查询：`jd.union.open.order.row.query`；
- 礼金订单查询：`jd.union.open.order.bonus.query`（通过 `extraConfig.includeBonusOrders=true` 开启，独立标记为 `BONUS`）；
- 连接测试。

另外，后台提供京东远端管理入口，会调用并同步以下接口返回的推广位到本地 `cps_adzone`：

- `jd.union.open.position.create`、`jd.union.open.position.query`：创建/查询推广位；
- `jd.union.open.user.pid.get`：获取 PID；
- `jd.union.open.channel.relation.get`：生成渠道关系 ID。

官方 SDK 客户端还已保留以下营销/效果接口的统一调用方法，供后续业务模块直接复用：

- 礼金创建/停止：`jd.union.open.coupon.gift.get`、`jd.union.open.coupon.gift.stop`；
- 礼金效果：`jd.union.open.statistics.giftcoupon.query`；
- 京享红包效果：`jd.union.open.statistics.redpacket.query`；
- 推广效果：`jd.union.open.statistics.promotion.query`。

后台路由为 `/admin-api/cps/adzone/jd/remote-create`、`/jd/remote-sync`、`/jd/pid`、`/jd/channel-relation`，权限沿用 `cps:adzone:create/query`。

SDK 文件位于 `backend/qiji-module-cps/qiji-module-cps-biz/lib/jd-api-sdk-java-20260814.jar`，Maven 坐标为
`com.jd.open.api:open-api-sdk:2.0`。服务打包时通过 `includeSystemScope` 将该 JAR 放入 Spring Boot fat jar。

当前文件 SHA-256：`BC49D82415094FDB41DE8DC3B19361BA51DBEC1CAEB6D9CB31404A544C1EDAC5`。

## 后台供应商配置

在 CPS API 供应商中新增/启用 `vendorCode=official`、`platformCode=jd`，字段映射如下：

| 配置字段 | 京东含义 |
| --- | --- |
| `appKey` | 京东联盟网站/APP/社交媒体审核通过后获得的 appkey |
| `appSecret` | 对应 secretkey |
| `authToken` | SDK 的 OAuth/access token 系统参数；未使用时可留空，与订单代查业务参数 `key` 分开 |
| `apiBaseUrl` | SDK 推荐 `https://api.jd.com/routerjson`；留空时客户端使用该默认值 |
| `defaultAdzoneId` | 默认推广位/PID；转链时可由请求中的 `adzoneId` 覆盖 |

`extraConfig` 可配置：

| 配置项 | 作用 |
| --- | --- |
| `promotionMode` | `common`（默认）、`social`、`tool`，选择三种转链接口 |
| `jdOrderQueryMode` | 订单查询模式：`self`（默认）查询当前应用自有订单，不发送业务参数 `key`；`tool` 用于工具商代查推客订单 |
| `authKey` | `jdOrderQueryMode=tool` 时必填的推客授权 key；`self` 模式忽略此项，不会用 `authToken` 代替 |
| `unionId` | 远端推广位/PID 管理的默认联盟 ID |
| `jdEliteId` | 京粉精选接口的 eliteId，默认 `1` |
| `jdRecommendSceneId` | 猜你喜欢场景 ID，默认 `1` |
| `includeBonusOrders` | `true` 时合并礼金订单查询 |
| `jdBonusOptType` | 礼金订单查询类型，默认 `1` |

不要把 appKey、secretKey 或 access token 写入源码、SQL 或版本库。

自有订单保持默认 `jdOrderQueryMode=self` 即可；历史配置即使存在 `authKey`，订单查询也不会发送它。工具商代查需明确设置 `jdOrderQueryMode=tool`，并提供非空 `extraConfig.authKey`。未知模式或工具商模式缺少 key 时，本地会明确失败，不会发起有歧义的查询，也不会回退使用 `authToken`。订单模式不改变推广转链或远端推广位接口既有的 key 传参。

商品广场、场景推荐和优惠券查询已统一走现有 CPS 服务入口，不需要新增前端调用方式。京东 PID 支持常见的 `unionId_siteId_positionId` 复合格式，转链时会拆分为 SDK 所需的 `siteId`、`positionId` 和 `pid`，避免把复合 PID 错误当成数值 0。

上述营销/效果接口当前只完成 SDK 客户端层接入，没有强行写入本地礼金、红包或效果报表表结构；后续建立对应业务实体、状态机和对账入口后，可直接复用 `JdOfficialExtendedClient`，避免再次改动签名和请求封装。

## 重点接口限流说明

京东联盟根据调用者等级限制重点 API 的每日调用额度（单位：万次/天），评定与限流规则如下：

- **考核口径**：订单量必须达标，且 GMV / UV 两者满足其一即可。
- **更新周期**：每月计算一次等级，每月月初更新。

### 调用者等级评定标准

| 等级 | 订单/月 | GMV/月 | UV/月 |
| --- | --- | --- | --- |
| V0 | 0-49 | 0-1000 | 0-999 |
| V1 | 50-899 | 1000-3w | 1000-3w |
| V2 | 900-2999 | 3w-150w | 3w-30w |
| V3 | 3000-3w | 150w-3000w | 30w-300w |
| V4 | 3w+ | 3000w+ | 300w+ |

### 等级对应重点接口调用量（万次/天）

| 接口名称 | 对应接口标识 | V0 | V1 | V2 | V3 | V4 |
| --- | --- | --- | --- | --- | --- | --- |
| 关键词接口 | `jd.union.open.goods.query` | 0 | 0.5 | 30 | 100 | 500 |
| 商品查询接口 | `jd.union.open.goods.promotiongoodsinfo.query` | 0 | 0.5 | 30 | 30 | 100 |
| 订单行查询接口 | `jd.union.open.order.row.query` | 5 | 5 | 30 | 100 | 500 |
| 订单查询接口 | `jd.union.open.order.query` | 5 | 5 | 30 | 100 | 500 |
| 商品详情查询接口 | `jd.union.open.goods.bigfield.query` | 0 | 0.5 | 30 | 30 | 100 |
| 猜你喜欢商品推荐 | `jd.union.open.goods.recommend.query` | 0 | 0.5 | 30 | 30 | 100 |
| 京粉精选商品查询接口 | `jd.union.open.goods.jingfen.query` | 0 | 0.5 | 30 | 30 | 100 |
| 奖励订单查询接口 | `jd.union.open.order.bonus.query` | 0 | 0.5 | 30 | 30 | 100 |

### 接入与运维影响说明

- **V0 阶段表现**：除订单行查询、订单查询仍保留 `5w/天` 额度外，上述商品查询类与奖励订单接口额度均为 `0`（开放平台控制台显示 `0 次/天`，实际请求返回 `[2000] 已达接口调用上限，请0点后再试`）。
- **推荐运行策略**：
  - V0 阶段（或开发联调期），商品搜索与选品广场建议路由至大淘客/好单库等已接入的第三方京东货源通道，官方通道优先保障推广转链与自有订单行同步（`5w/天`）；
  - 开发调试如需临时测试额度，可通过京东联盟开放平台工单说明开发阶段需求申请；
  - 正式上线后通过真实合规的用户访问与推广转化提升月订单量与 GMV/UV，次月初升至 V1 及以上即可自动解锁商品类重点接口额度，并对商品查询结果做好短时缓存以节省日配额。

## 官方资料与权限

- [京东联盟新手引导/API 权限管理](https://news.jd.com/153_1.html)：账号开通、appkey/secretkey 获取、接口权限申请与正式路由示例。
- [京东联盟/JOS 接口总览](https://jos.jd.com/jdunion)：商品、转链、订单接口说明及 Java SDK 建议。
- [京东 API 调用指南](https://open.healthjd.com/docs/%E6%8E%A5%E5%85%A5%E6%8C%87%E5%8D%97/%E5%BC%80%E6%94%BE%E5%B9%B3%E5%8F%B0-%E4%BA%AC%E4%B8%9CAPI%E8%B0%83%E7%94%A8%E6%8C%87%E5%8D%97/)：`routerjson`、签名和 `360buy_param_json` 调用约定。

### 订单行查询授权结论更正（2026-11-26 23:07）

本文此前笼统把订单行查询列入“可能需要单独申请权限”，范围过宽。[京东官方 108188 接口清单](https://union.jd.com/searchResultDetail?articleId=108188) 将 `jd.union.open.order.row.query` 标为非权限接口；[JOS 订单行查询参数说明](https://joshome.jd.com/api/detail?id=16108) 中业务参数 `key` 为可选，仅工具商代查推客订单时使用，该代查场景仍需申请运营工具商权限。查询当前应用自有订单无需申请工具商权限，应省略 `key`；不能仅因携带 key 返回 `1002006`，就认定自有订单接口尚未开通。

2026-11-26 23:07 使用同一组现有凭据、同一时间窗口只读对照：携带当前配置的 `authKey` 返回 `1002006`（授权 key 无权限或错误）；不传 `key` 返回 `200 / success`、0 条订单。这证明本次自有订单查询可以正常响应，不证明真实非空订单已入库、归因或完成退款处理。证据位于 `.omx/validation/order-sync-vendor/live-jd-key-comparison.json`。

`goods.query`、带渠道参数的转链等接口仍应分别核对账号及场景授权；不能把某一接口或工具商代查 key 的权限结论套用到其他接口。本轮不修改生产凭证、不重启运行服务；订单模式源码需重新构建并由运行实例加载后生效。

### 订单查询修复验收（2026-11-26 23:24）

- 修复前，4 项新增回归均失败；最终隔离构建 **82 项测试通过，0 失败、0 错误、0 跳过，BUILD SUCCESS**，记录在 `.omx/validation/order-sync-vendor/jd-key-final.log`。
- 回归检查实际 SDK 请求：默认/显式 `self` 不携带工具商 key，显式 `tool` 仅使用专用 `authKey`；未知模式和缺 key 的提示不会被通用异常包装隐藏。保留时间类型映射、上游拒绝及脱敏、供应商配置、订单 Job 和分页窗口回归。
- 使用最终编译的客户端及未修改的现有供应商配置，直接只读查询创建时间（统一类型 1 → 京东 type=1）和更新时间（统一类型 4 → 京东 type=3），两次均返回 **200 / success，0 条，hasMore=false**。
- 更新时间查询的 `queryResult.requestId` 为 `o_0659ab33_mwxpdfxg_67680584`，脱敏响应在 `.omx/validation/order-sync-vendor/live-jd-self-after-fix.json`。探针不启动 Spring，不调用订单持久化、资产或结算服务；本次证明查询通道恢复，尚未证明真实非空订单入库。
- 本次无数据库结构或凭证变更；当前存有历史授权 key 的配置可直接使用默认自有订单模式，无需清空 key 或申请工具商权限。
