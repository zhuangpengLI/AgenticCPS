# 全平台 CPS 归因机制、转链方式、订单同步与会员返利深度梳理报告

> **梳理范围**：淘宝联盟（阿里妈妈）、京东联盟、抖音精选联盟（巨量百应官方 & 穿山甲 CSJ 双通道）、美团联盟，以及聚合开放平台大淘客（Dataoke）、好单库（Haodanku）、聚推客（Jutuike）；附带补充仓库中已存在的拼多多、唯品会、淘宝闪购（饿了么）、滴滴作为横向对照。  
> **核对基线**：结合 `AgenticCPS` 当前最新代码（`backend/qiji-module-cps`）及项目接入/诊断文档（核对日期：2026-11-27，含两轮 TDD 缺陷修复后状态）。  
> **阅读约定**：本文严格区分三层能力——① **平台官方原生能力**、② **聚合平台代理/透传能力**、③ **业务侧间接模拟方案**；凡依赖最新联盟政策、账号白名单或尚未以真实成交样本验证的外部规则，均显式标注 `[待核验]`。

---

## 核心结论先行（TL;DR）

1. **所有主流平台均不支持“按单个会员维度主动拉取订单”**：
   - 淘宝、京东、抖音、美团、大淘客、好单库、聚推客的订单接口，本质上都是 **按联盟主账号 / 应用（或推广位 PID）维度按时间窗口全量拉单**，再根据订单明细回传的归因字段（`special_id`、`relation_id`、`subUnionId`、`external_info`、`sid`、`channel_code`、`custom_parameters` 等）在 `AgenticCPS` 侧反查映射到本地 `memberId`。
2. **能否“精准结合会员同步订单并自动返利”？结论：可以，但必须采用双轨可信归因机制**：
   - **免 C 端授权的动态追踪轨（百万级会员可扩展）**：京东（`subUnionId`）、抖音官方/穿山甲（`external_info`）、美团官方（`sid`）、淘宝闪购/饿了么（`sid`）、聚推客（`sid`）、拼多多（`custom_parameters` / `subUnionId`）、唯品会（`statParam` / `channel`）、滴滴（`source_id`）。统一采用 **可信后端签发 14~15 位随机不透明 Token/SID → 落 `cps_transfer_record` → 订单回传经 `exact-binding-v2` 精确反查**，严禁直接传裸数字 `memberId`。
   - **强依赖 C 端授权备案的私域轨**：**淘宝**（`special_id` 会员运营 ID / `relation_id` 渠道关系 ID）。淘宝不能靠裸 `externalId` 或自定义 `SID` 闭环跟单，必须完成私域授权备案并在 `cps_adzone` 建立 `memberId ↔ specialId/relationId ↔ 专属 PID` 映射，拉单时覆盖 `orderScene=1/2/3`。
3. **当前 `AgenticCPS` 代码现状（经本轮 TDD 修复后）**：
   - **已修复并单测验证的代码链路**：
     - App 端淘宝商品转链保留会员 `specialId` / `orderScene=3` 归因上下文，不再因预解析 `adzoneId` 丢失绑定，且避免为已受 `GOODS_TRACKING` 托管的平台重复写入无类型转链记录；
     - `CpsPromotionAttributionService` 覆盖京东（官方/好单库/大淘客）、抖音（穿山甲/百应官方）、美团官方、拼多多（好单库/大淘客）、唯品会（官方/好单库）共 10 组通道，并支持纯口令（`tpwd` 无 URL）结果落库；
     - `CpsOrderServiceImpl` 与订单申领 `CpsOrderClaimServiceImpl` 统一放行可信 `GOODS_TRACKING` 与非淘宝活动 `SID` 归因，申领核验严格对齐 `exact-binding-v2`（强制要求 `platformOrderTime`、校验 `createTime <= orderTime < expireTime`、多源/重复令牌冲突隔离、自动补算 `estimateRebate`）；
     - 补齐并修正了 `DtkJdVendorClient`（分离 `unionId`/`authKey`、映射 `queryType→type`、透传 `subUnionId`）、`DtkPddVendorClient`（`customParameters.uid` 解包、千分比佣金率除 10、`queryOrderType` 映射、剔除 `orderVerifyTime` 误充结算时间）、`HdkTaobaoVendorClient`（透传并回填 `orderScene`）、`AbstractHdkVendorClient`/`HdkJdVendorClient`/`HdkPddVendorClient`（`date_type` 时间维度对齐、空页/`min_id=0` 终止防死循环、时间戳格式化、`orderId:skuId` 行键）、`JutuikeUnionVendorClient` & `CpsOrderSyncWindowExecutor`（`union:jutuike` 无平台适配器直连路由、`query_type` 协议映射、`brand_id=15→didi`、`local_life` 品牌前缀隔离及结算时间解析）、`DouyinOfficialVendorClient`（修复 `<100` 分金额漏除 100 的百倍放大缺陷、补齐实结佣金与 `time_type`）以及 `CpsRebateActivityServiceImpl`（大淘客淘宝活动不再伪造 `SID` 冒充 `MEMBER_TRACKED`）。
   - **仍需外部权限、运行配置治理或架构收口的阻塞项（详见第五章）**：
     - 淘宝官方直连受出口 IP 白名单、OAuth `session` 与转链/订单/退款权限包限制，客户端仍显式拒绝转链与查单；
     - 京东活动好单库降级与官方查单存在跨供应商/跨账号作用域边界，且京东 `subUnionId` 出参需确认运营白名单；
     - 正式租户需配置与六级预估返利一致的 `cps_split_rule`（避免回退多级分账内置 48% 兜底比例）；
     - AI 对话角色需彻底解绑 `cps_create_token_exchange` 资产写工具；滴滴回调需补充报文正文完整性核验或权威回查；全平台待完成真实非空成交样本端到端验收。

---

## 一、全平台核心能力总览对比矩阵

| 平台 | 类型 | 核心归因字段 | 是否需 C 端授权备案 | 转链注入会员方式 | 订单同步方式（拉取/推送+时间维度） | 是否支持“按会员拉单” | 能否精准到会员返利 | 会员规模上限 / 主要限制 | AgenticCPS 当前代码与运行成熟度 |
| :--- | :--- | :--- | :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| **淘宝联盟（官方直连）** | 直连 | `special_id`（会员运营 ID）<br>`relation_id`（渠道 ID）<br>`adzone_id`（PID 末段） | **是**（私域备案获取 `special_id` 或 `relation_id`） | 万能转链传 `special_id` / `relation_id` + 对应专属 PID；`external_id` 仅用于备案绑定桥 | 轮询 `taobao.tbk.order.details.get`（创建/付款/结算/更新时间）；需分别查 `order_scene=1/2/3`；另有独立维权退款接口 | **否**（按账号+场景全量拉单） | **是**（强依赖备案 + 营销商品库透出） | 需开通会员运营/渠道管理权限；部分单品/活动不透出 `special_id`；大促单窗缩至 20 分钟 `[待核验]` | **未闭环**：仅实现新版搜索与会场拉取；当前受出口 IP 白名单、OAuth `session` 与权限包拦截，转链/订单显式抛 `capabilityUnsupported` |
| **京东联盟（官方直连）** | 直连 | `subUnionId`（子联盟标识）<br>`positionId` / `pid`（推广位）<br>`channelId`（渠道关系） | **否**（`subUnionId` 无需 C 端授权） | `promotion.common.get` / `bysubunionid.get` 传入 14~15 位动态不透明 Token 到 `subUnionId`（配 `positionId`） | 轮询 `jd.union.open.order.row.query`（`type=1` 下单 / `2` 完成 / `3` 更新，单窗 ≤ 1 小时）；可选礼金单 `order.bonus.query` | **否**（按应用/推客全量拉单） | **是**（原生强归因，需开通 `subUnionId` 出参白名单） | `subUnionId` 几乎无会员规模上限（≤80 位字母数字下划线）；`common.get` 需网站/App PID，社交 PID 需走 `bysubunionid.get` | **高（代码闭环，待实单核验）**：商品 `GOODS_TRACKING` 与活动 `SID` 均已闭环；注意降级好单库转链时的跨源查单边界及 `subUnionId` 白名单核验 |
| **抖音精选联盟（巨量百应官方）** | 直连 | `external_info`（自定义追踪）<br>`pid`（抖客推广位） | **否**（`external_info` 无需 C 端授权） | `buyin.doukeCommandParseAndShare` 传 `pid` + `external_info` | 轮询 `buyin.doukeOrderList`（游标分页，支持 `time_type=pay/settle/update`） | **否**（按抖客账号/PID 全量拉单） | **是**（原生支持，受直播间/跨店链路影响） | 企业法人 + 软著主体完全一致 + ICP 备案，准入门槛极高；归因窗口差异 `[待核验]` | **代码就绪（当前未启用配置）**：已纳入 `GOODS_TRACKING`、纯口令追踪落库、分转元精度及实结佣金解析；待正式抖客凭证接入 |
| **抖音电商（穿山甲 CSJ）** | 字节官方聚合通道 | `external_info` / `custom_info`（≤40 位字母数字下划线）<br>`pid` | **否** | `/product/link` 传 `external_info` + `pid` | 轮询 `/order/search`（28733 协议，游标分页，`time_type=pay/update`，覆盖 `order_type=1..5` 五种分销类型） | **否**（按媒体 AppID 全量拉单） | **是**（`external_info` 原生回传） | 支持企业/个体户，无需软著，需流量备案开通搜/转链权限（否则报 `100011`）；退货率红线 40%；每页 ≤ 50 | **高（代码闭环，待核对最新转链载体契约）**：商品 `GOODS_TRACKING`、活动 `SID`、5 场景拉单已落地；建议实测核对 28733 最新转链出参字段 |
| **美团联盟（官方直连）** | 直连 | `sid`（自定义追踪，≤32 位字母数字下划线） | **否** | `/get_referral_link` 传 `sid`（`actId`/`productViewSign`/`text` 严格三选一） | 轮询 `/query_order`（`scrollId` 滚动分页，`queryTimeType=1` 支付 / `2` 更新）；后台另支持可选 Webhook | **否**（按媒体 AppKey 全量拉单） | **是**（原生 `sid` 精准回传，按子券明细拆单） | 需企业主体+媒体备案；新账号日调用配额较低（2000~5000 次/天）；`sid` 禁用 `-` 等特殊符号 | **高（代码闭环，待多业务线实单验证）**：商品 `GOODS_TRACKING`、活动 `SID`、子券拆单与自动调度均已就绪；需按外卖/到店业务线逐一实单验证 |
| **大淘客（Dataoke）** | 聚合 | 透传上游：淘宝 `pid`/`channelId`/`specialId`/`externalId`；京东 `subUnionId`/`positionId`；拼多多 `pid`/`customParameters` | 取决于上游（淘宝需备案，京东/拼多多免授权） | 淘宝 `/tb-service/get-privilege-link` 或 `/tb-service/parse-content`；京东 `/dels/jd/kit/promotion-union-convert`；拼多多 `/dels/pdd/kit/goods-prom-generate` | 分别轮询代理订单接口（淘宝 `/tb-service/get-order-details` 支持 `orderScene=1/2/3`；京东 `/dels/jd/order/get-official-order-list`；拼多多 `/dels/pdd/order/get-order-list`） | **否**（按授权上游账号全量拉单） | **是**（淘宝靠备案，京东/拼多多靠动态 Token） | 依赖大淘客后台授权上游联盟账号；普通窗 ≤ 3 小时、大促窗 ≤ 20 分钟；京东查单需推客 `authKey` | **高（淘宝主力可用）**：App 端淘宝 `specialId` 透传、大淘客活动 `relationId` 校验、京东/拼多多 `GOODS_TRACKING` 及时间类型映射均已修复 |
| **好单库（Haodanku）** | 聚合 | 透传上游：淘宝 `pid`/`special_id`/`relation_id`；京东 `pid`/`subUnionId`；拼多多 `pid`/`subUnionId`；闪购 `sid`→`channel_code`；唯品会 `channel` | 取决于上游（淘宝需备案，其余免 C 端授权） | 淘宝 v3 `/ratesurl`；京东 v2 `/get_jditems_link`；拼多多 v2 `/get_pdditems_link`；闪购 v3 `/elm_activity_ratesurl`；唯品会 v3 `/unify_vip_item_convert` | 轮询统一订单接口（淘宝 v3 `/rest method=tbk.order`；京东 v3 `/unify_jd_order_list`；拼多多 v3 `/unify_pdd_order_list`；闪购 v3 `/elm_order_list`；唯品会 v3 `/vip_union_order_list`） | **否**（按授权或高佣账号全量拉单） | **是**（淘宝需配齐 `/rest` 凭证与备案） | v2/v3 域名混用；订单多为好单库净佣金口径且缺细粒度部分退佣事件；淘宝 `/rest` 需 `app_id/sign/tb_name` | **中高（多平台适配已闭环）**：淘宝 `orderScene`、JD/PDD `GOODS_TRACKING`、`date_type` 对齐、空页 `min_id=0` 终止及 `trade_id:skuId` 已修复；淘宝需补齐线上 `app_id/sign` 配置 |
| **聚推客（Jutuike）** | 聚合 | `sid`（自定义追踪标识）<br>`relation_flag_name`（渠道标识） | **否** | 统一活动转链 `/union/act`（入参 `act_id` + `sid` + `relation_flag_name`） | 统一订单接口 `/union/orders`（`query_type`：`1` 支付 / `2` 更新 / `3` 创建，按 `brand_id` 识别上游品牌） | **否**（按聚推客 `apikey` 全量拉单） | **是**（跨品类统一 `sid` 追踪） | 二级聚合分账（按 `jtk_share_fee` 结算，有账期延迟）；默认 HTTP 网关；偏向本地生活与活动推广 | **中（代码链路已修通，待启用任务与实单核验）**：窗口直连路由、`query_type` 映射、跨分类 `SID` 匹配、`brand_id=15(didi)`、`local_life` 订单防撞号与 `settleTime` 已补齐；线上定时任务待恢复启用 |

---

## 二、直连平台 vs 聚合平台（大淘客 / 好单库 / 聚推客）归因与拉单透传对照表

| 对比维度 | 大淘客（Dataoke） | 好单库（Haodanku） | 聚推客（Jutuike） | 对应官方直连平台 |
| :--- | :--- | :--- | :--- | :--- |
| **覆盖上游平台（仓库已接入）** | 淘宝（`taobao`）、京东（`jd`）、拼多多（`pdd`） | 淘宝（`taobao`）、京东（`jd`）、拼多多（`pdd`）、淘宝闪购（`eleme`）、唯品会（`vip`）（好单库文档另有抖音/美团/快手等，仓库未接客户端） | 统一挂在 `union` 下，订单按 `brand_id` 映射美团(`1,36`)、饿了么(`2`)、拼多多(`3`)、京东(`4`)、唯品会(`14`)、滴滴(`15`)、抖音(`22`)、淘宝(`32`)及其他本地生活(`local_life`，订单键带 `brandId:` 前缀隔离) | 淘宝、京东、抖音（百应/穿山甲）、美团、淘宝闪购、唯品会、滴滴（拼多多官方尚为骨架） |
| **归因参数透传能力** | **淘宝**：完整透传 `pid`、`channelId`/`relationId`、`specialId`、`externalId`（活动仅透传 `pid`+`relationId`）<br>**京东**：双向透传 `positionId` + `subUnionId`<br>**拼多多**：透传 `pid` + `customParameters={"uid":...}` | **淘宝**：透传 `pid`、`special_id`、`relation_id`（不透传 `external_id`）<br>**京东**：透传 `union_id`、`pid`、`subUnionId`<br>**拼多多**：透传 `pid`、`subUnionId`（回单解包 `channel_code`/`custom_parameters`）<br>**闪购**：透传 `sid`（≤15 位），回单映射 `channel_code`<br>**唯品会**：透传 `channel`（≤14 位） | **统一自有归因层**：所有上游活动统一传 `sid`（+ `relation_flag_name`），由聚推客内部映射给上游并统一在 `/union/orders` 回传 `sid` | 原生完整字段，无中间层改名或截断（美团 `sid` ≤32 位、闪购官方 `sid` ≤100 位、穿山甲 `external_info` ≤40 位、京东 `subUnionId` ≤80 位） |
| **佣金与资金结算主体** | **上游联盟直结**：大淘客仅代理调用授权自有账号，佣金直接进你的联盟账号 | **混合模式**：自有淘宝授权直结；官方高佣托管账号（如 `/unify_jd_order_list`、`/vip_union_order_list`）为好单库扣费后净佣金结算，不可与官方原始佣金混写同一订单流 | **聚合平台二次结算**：聚推客统一代结，接口返回 `jtk_share_rate`、`jtk_share_fee`（存在平台服务费与二级账期） | **上游官方直结**：无二次抽佣、无中间账期风险，支持直接对接官方对账单与独立售后接口 |
| **字段裁剪与能力打折点** | 1. 淘宝万能解析转链偶发失败需重试，且不透传 `externalId`；<br>2. 订单仅代理正向明细，缺乏独立售后事件单；<br>3. 京东拉单需配置推客代查 `authKey` | 1. v2/v3 域名和成功码（`1`/`200`/`0+暂无数据`）碎片化；<br>2. 订单多为二次封装状态（`1/2/3/4`），缺官方细粒度部分退佣事件；<br>3. 淘宝订单走 `/rest` 增值网关需额外 `app_id/sign/tb_name` | 1. **无精细标品搜索**，仅活动级推广；<br>2. `/union/orders` 无独立 `settle_time` 字段（`status=3` 时依赖 `modified_time` 标记结算时间）；<br>3. 默认 HTTP 传输，需确认 HTTPS 支持 `[待核验]` | 1. 接入成本高（企业资质、软著、ICP、出口 IP 白名单、权限包审批）；<br>2. 淘宝官方万能转链/订单/退款权限审批门槛高 |
| **何时用聚合 vs 何时切直连** | **适用**：淘宝官方缺转链/订单权限时的主力生产通道；选品/榜单/热词/口令解析。<br>**切直连时机**：京东/抖音/美团/闪购直接用官方直连 | **适用**：唯品会冷启动主力、淘宝/闪购备用、社交型京东 PID 独立容灾（需配对应查单源）。<br>**切直连时机**：GMV 上量后涉及部分退款精确扣佣与对账审计时切直连 | **适用**：电影票、咖啡茶饮、快递、多品牌券包等长尾本地生活一站式覆盖。<br>**切直连时机**：美团、淘宝闪购、滴滴等高频核心流量优先走官方直连 | **强烈建议直连**：京东、美团、抖音（穿山甲/百应）、淘宝闪购、唯品会；淘宝待白名单与官方权限包获批后切直连 |

---

## 三、各平台逐一深度拆解与代码现状核对

### 3.1 淘宝联盟（阿里妈妈 / 官方直连 `official:taobao`）

1. **归因机制**：
   - **普通 PID（`mm_memberId_siteId_adzoneId`）**：仅归属到媒体推广位，无法识别具体 C 端会员。
   - **渠道关系 ID（`relation_id`）**：面向分销渠道或会场跟踪，需渠道备案 + **渠道专属 PID** + `order_scene=2`。
   - **会员运营 ID（`special_id`）**：面向 C 端粉丝返利，需会员授权备案 + **会员专属 PID** + `order_scene=3`。
   - **`external_id`**：仅作为 `taobao.tbk.sc.publisher.info.save/get` 私域备案映射桥，绝非免备案订单回传主键；且部分非营销库/比价/大促单可能不透出 `special_id`。
2. **转链与查单**：
   - 官方万能转链 `taobao.tbk.dg.general.link.convert`、会场 `taobao.tbk.activity.info.get`、正向订单 `taobao.tbk.order.details.get`（`query_type=1..4`，`order_scene=1/2/3`，游标 `position_index` + `jump_type=1`）、维权退款 `taobao.tbk.order.refund.get` / `taobao.tbk.relation.refund`。
3. **AgenticCPS 实现现状与差距**（[TaobaoOfficialVendorClient.java](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/taobao/TaobaoOfficialVendorClient.java)）：
   - **现状**：仅实现 `GOODS_SEARCH`、`ACTIVITY_PULL`、`CONNECTION_TEST`；转链与查单显式抛 `capabilityUnsupported`。
   - **真实阻塞点**：当前运行环境实测先被 **出口 IP 白名单（`code=11 / isv.permission-ip-whitelist-limit`）** 拦截，备案读取因无用户 OAuth `session` 报 `code=26`，且转链/订单/退款需申请对应 API 权限包；获批前淘宝生产流量应统一走 `dataoke:taobao`。

---

### 3.2 京东联盟（官方直连 `official:jd`）

1. **归因与转链**：
   - 主推 **`subUnionId`**（免 C 端授权，支持 ≤80 位字母数字下划线，注入 14 位 `GOODS_TRACKING` Token 或 15 位活动 `SID`），搭配三段式 `unionId_siteId_positionId`。
   - 支持 `common`（网站/App PID）、`social`（`bysubunionid.get`，社交媒体 PID）、`tool`（工具商）三模式。
2. **订单同步与结算语义**（[JdOfficialVendorClient.java](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/jd/JdOfficialVendorClient.java)、[JdOrderSemantics.java](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/common/JdOrderSemantics.java)）：
   - `jd.union.open.order.row.query` 默认 `jdOrderQueryMode=self` 不传业务 `key`；映射 `CREATED(1)→type=1`、`UPDATED(4)→type=3`；按 `orderId:skuId` 作为行唯一键。
   - `validCode=17` 仅代表确认收货（`finishTime` 为收货时间），只有当 `payMonth` 早于今天时才转为 `settled`；部分退货（`0 < skuReturnNum < skuNum`）自动标 `refundReviewRequired=true` 隔离。
3. **AgenticCPS 实现现状与注意事项**：
   - **现状**：商品 `GOODS_TRACKING`、活动 `SID` 自动归因、申领核验与自动窗口调度均已打通。
   - **注意事项**：① 京东 JOS 文档要求联系运营开通订单行 `subUnionId` 出参白名单 `[待核验]`；② 活动转链若触发好单库容灾（`vendorCode` 记为 `haodanku`），需确保好单库使用同一自有联盟账号或配套开启好单库查单，否则仅跑 `official:jd` 查单策略无法匹配跨源记录。

---

### 3.3 抖音电商（巨量百应官方 `official:douyin` & 穿山甲联盟 `csj:douyin`）

1. **双通道归因与转链**：
   - 均通过 `external_info`（穿山甲限 `[A-Za-z0-9_]{1,40}`）+ `pid` 免授权归因。
   - 穿山甲 28733 协议 `/order/search` 采用游标分页（`size ≤ 50`），支持 `time_type=pay/update`，必须遍历 `order_type=1..5`（商品/直播/活动/超红/礼金）；所有金额单位为**分**，结算态取 `ads_real_commission`。
2. **AgenticCPS 实现现状**（[CsjDouyinVendorClient.java](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/csj/CsjDouyinVendorClient.java)、[DouyinOfficialVendorClient.java](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/douyin/DouyinOfficialVendorClient.java)）：
   - **穿山甲（主力启用）**：商品 `GOODS_TRACKING`、活动 `SID` 归因及 5 场景自动拉单均已闭环；上线放量前建议用真实流量核对 28733 最新 `/product/link` 入参/出参载体字段及 1.67 万历史回扫窗口进度。
   - **百应官方（代码已修复备用）**：本轮已纳入 `GOODS_TRACKING`、支持纯抖口令追踪落库、修复 `<100` 分整数漏除 100 的百倍金额放大缺陷，并补齐结算态 `real_commission`、`receiveTime`、`platformUpdateTime` 与 `time_type` 映射。

---

### 3.4 美团联盟（官方直连 `official:meituan`）

1. **归因、转链与子券拆单**（[MeituanOfficialVendorClient.java](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/meituan/MeituanOfficialVendorClient.java)）：
   - 通过 `sid`（≤32 位半角字母数字下划线）免授权归因；`/get_referral_link` 严格遵守 `actId`/`productViewSign`/`text` 三选一。
   - `/query_order` 支持 `queryTimeType=1`（支付）与 `2`（更新）+ `scrollId` 滚动分页；多券订单按子券 `itemOrderId`/`orderViewId` 独立拆行计佣，父单有退款但缺子券确定 `refundFee` 时标 `refundReviewRequired=true` 隔离。
2. **AgenticCPS 实现现状**：
   - 商品 `GOODS_TRACKING` 与活动广场 `SID` 归因均已打通；后续需按外卖/闪购/到店不同 `platform` 与 `businessLine` 逐一验证配置覆盖范围。

---

### 3.5 大淘客（Dataoke：`dataoke:taobao` / `dataoke:jd` / `dataoke:pdd`）

1. **核心透传与本轮修复状态**（[DtkTaobaoVendorClient.java](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/dataoke/DtkTaobaoVendorClient.java)、[DtkJdVendorClient.java](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/dataoke/DtkJdVendorClient.java)、[DtkPddVendorClient.java](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/dataoke/DtkPddVendorClient.java)）：
   - **大淘客淘宝（当前淘宝主力通道）**：支持高效转链、万能解析转链与 `orderScene=1/2/3` 游标查单。本轮已修复 [AppCpsGoodsController.java](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/goods/AppCpsGoodsController.java) 预解析 `adzoneId` 导致会员 `specialId` 丢失的断链，并修正 [CpsRebateActivityServiceImpl.java](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/activity/CpsRebateActivityServiceImpl.java) 大淘客淘宝活动逻辑——仅当会员存在可信渠道关系 `externalRelationId` 时才传 `relationId` 并返回 `MEMBER_TRACKED`，不再伪造无效淘宝 `SID`。
   - **大淘客京东**：已纳入 `GOODS_TRACKING`，拆分 `extraConfig.unionId` 与推客查单 `authKey`，优先透传 `externalId` 到 `subUnionId`，回单解析 `subUnionId` 并按 `queryType`（`1→1, 3→2, 4→3`）正确映射必填参数 `type`。
   - **大淘客拼多多**：已纳入 `GOODS_TRACKING`，序列化与解包 `customParameters={"uid":"..."}`，将千分比 `promotionRate` 除 10 转为百分比，映射 `queryOrderType`，并剔除将 `orderVerifyTime`（审核时间）误作结算时间导致的提前结算风险。

---

### 3.6 好单库（Haodanku：`haodanku:taobao` / `jd` / `pdd` / `eleme` / `vip`）

1. **核心透传与本轮修复状态**（[AbstractHdkVendorClient.java](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/haodanku/AbstractHdkVendorClient.java)、[HdkTaobaoVendorClient.java](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/haodanku/HdkTaobaoVendorClient.java)、[HdkJdVendorClient.java](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/haodanku/HdkJdVendorClient.java)、[HdkPddVendorClient.java](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/haodanku/HdkPddVendorClient.java)）：
   - **分页与时间类型统一治理**：在基类统一拦截空列表与 `min_id="0"` 响应（修复拼多多空结果触发重复游标死循环问题），统一 `hdkOrderTime` 秒/毫秒时间戳转换，并将 `/unify_jd_order_list` 与 `/unify_pdd_order_list` 的 `date_type` 严格对齐文档（`1/2→1 付款时间，3→2 结算时间，4→4 更新时间`）。
   - **好单库淘宝**：已支持优先透传请求 `orderScene` 并回填 `orderScene` / `vendorCode`；注意线上使用 `/rest tbk.order` 必须在 `extraConfig` 配齐 `app_id`、`sign` 与 `tb_name`（当前本地配置缺失会报 `403`）。
   - **好单库京东 / 拼多多**：均已纳入 `GOODS_TRACKING` 并优先使用 `externalId` 注入 `subUnionId`；京东行唯一键统一为 `trade_id:skuId`。注意好单库统一订单属于供应商高佣净额口径，切勿与官方直连订单混写同一平台活跃流。

---

### 3.7 聚推客（Jutuike：`jutuike:union`）

1. **核心透传与本轮修复状态**（[JutuikeUnionVendorClient.java](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/jutuike/JutuikeUnionVendorClient.java)、[CpsOrderSyncWindowExecutor.java](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/order/CpsOrderSyncWindowExecutor.java)）：
   - **自动窗口路由与时间协议对齐**：`CpsOrderSyncWindowExecutor` 在顶层无 `union` `CpsPlatformClient` 时自动降级直调 `jutuike:union` 供应商客户端，并放行子品牌平台映射；`buildOrderQueryParams` 将统一 `queryType` 精确映射为聚推客 `query_type`（`1 创建→3，2 付款→1，3/4 结算或更新→2`）。
   - **品牌映射、防撞单与结算时间**：补齐 `brand_id=15→didi`；对落入 `local_life` 的长尾品牌拼接 `brandId:orderSn` 防止跨品牌撞号；支持跨分类 `SID` 回退匹配（`selectValidJutuikeSidCandidates`）；订单解析优先读取显式结算时间，`status=3`（已结算）时回退 `modified_time` 满足结算前置检查。

---

## 四、统一“多平台会员归因 + 订单同步 + 返利结算”系统架构

### 4.1 端到端数据流与资金安全闭环（Mermaid）

```mermaid
flowchart TD
    U["C端登录会员 / MCP可信ToolContext"] -->|"1. 发起商品或活动转链"| L["转链路由层<br/>AppCpsGoodsController / CpsGoodsService / CpsRebateActivityService"]
    L -->|"淘宝系(商品/会场)"| TB["查 cps_adzone 会员/渠道专属记录<br/>透传 专属PID + specialId(scene=3) / relationId(scene=2)"]
    L -->|"京东/抖音/美团/闪购/PDD/唯品会/滴滴/聚推客"| TK["签发14~15位随机Token/SID<br/>落 cps_transfer_record (URL或纯口令均登记)"]
    TB --> V["官方适配器 / 聚合供应商转链"]
    TK --> V
    V -->|"返回短链/口令/小程序/DeepLink"| U

    U -->|"2. 电商或本地生活平台成交/核销/售后"| P["各电商联盟 / 聚合平台"]

    JOB["自动化调度 CpsOrderAutomationJob<br/>(平台锁 + 窗口租约 + 限流预约)"] -->|"3. 按联盟账号+场景+时间窗全量拉单"| P
    P -->|"CpsOrderPageResult (PAGE/CURSOR)"| EXEC["CpsOrderSyncWindowExecutor<br/>单页同事务落库 + 推进游标"]
    EXEC --> ORD["CpsOrderServiceImpl.saveOrUpdateOrder<br/>(时钟防回退 + 同钟冲突隔离 + 状态机保护)"]

    ORD -->|"4. exact-binding-v2 自动归因 / 申领核验"| ATTR{"多源精确绑定核验<br/>specialId / relationId / Token(校验下单时间窗) / 专属PID"}
    ATTR -->|"唯一命中且无跨源冲突"| BOUND["绑定 memberId + 计算预估返利<br/>写 cps_order_attribution_log (BOUND)<br/>回填转链闭环"]
    ATTR -->|"未命中 / 裸数字 / 缺下单时间 / 多会员冲突"| ISO["保持未归因或隔离(CONFLICT)<br/>绝不入账，仅对账或转人工审核"]

    BOUND -->|"5. 满足 SETTLED + settleTime 且无隔离标记"| SET["CpsRebateSettleService<br/>(注意：租户须对齐 cps_split_rule 与 cps_rebate_config 比例)"]
    SET -->|"唯一资产写入口 CpsRebateAssetService"| FRZ["小额直入或创建 ORDER_REBATE 冻结<br/>写不可变整数分资产流水"]
    FRZ -->|"到期自动解冻"| AVAIL["优先偿还 cps_rebate_debt 欠款<br/>余款进入 available_balance"]

    ORD -->|"6. 售中/售后退款或部分退佣"| REF["CpsOrderRefundSyncService<br/>(CUMULATIVE / CASE 差额冲正；缺退佣额则隔离)"]
    REF -->|"未解冻撤冻结 / 已解冻扣余额 / 不足记欠款"| AVAIL
```

---

## 五、AgenticCPS 缺陷修复台账与剩余上线阻塞清单

### 5.1 已通过 TDD 完成修复的代码项

| 编号 | 模块范围 | 修复内容与验证测试 |
| :---: | :--- | :--- |
| **FIX-01** | App 淘宝商品转链 & 口令追踪 | 修复 `AppCpsGoodsController.generateLink` 预解析 `adzoneId` 导致淘宝会员 `specialId` 丢失及 `GOODS_TRACKING` 平台重复写无类型记录的问题；`CpsGoodsServiceImpl` 在显式传入会员自身淘宝 PID 时保留 `memberAdzone`；`CpsPromotionAttributionService` 支持纯口令结果落库（`AppCpsGoodsControllerTest`、`CpsGoodsServiceImplTest`、`CpsPromotionAttributionServiceTest`） |
| **FIX-02** | 活动 `SID` 与订单申领一致性 | `CpsOrderServiceImpl` 放行全平台可信 `GOODS_TRACKING` 与非淘宝 `SID`；`CpsOrderClaimServiceImpl` 收紧为严格要求 `platformOrderTime`、校验 `createTime <= orderTime < expireTime`、多源/多候选冲突返回 `CONFLICT`，并在绑定时自动计算 `estimateRebate`（`CpsOrderServiceImplTest`、`CpsOrderClaimServiceImplTest`） |
| **FIX-03** | 聚推客窗口路由、时间与防撞单 | `CpsOrderSyncWindowExecutor` 支持无平台适配器的 `union:jutuike` 直接路由供应商客户端；`JutuikeUnionVendorClient` 映射 `query_type`（`1→3, 2→1, 3/4→2`）、新增 `brand_id=15→didi`、`local_life` 订单拼接 `brandId:orderSn`、补齐 `settleTime` 与跨分类 `SID` 匹配（`CpsOrderSyncWindowExecutorTest`、`JutuikeUnionVendorClientTest`） |
| **FIX-04** | 大淘客京东 / 拼多多 / 淘宝活动 | `DtkJdVendorClient` 拆分 `unionId`/`authKey`、优先用 `externalId` 传 `subUnionId`、修复 `queryType→type(1/2/3)`；`DtkPddVendorClient` 解包 `customParameters.uid`、佣金率千分比除 10、映射 `queryOrderType`、移除 `orderVerifyTime` 充当结算时间；`CpsRebateActivityServiceImpl` 禁止大淘客淘宝活动伪造 `SID` 报 `MEMBER_TRACKED`（`DtkJdVendorClientTest`、`AbstractDtkVendorClientTest`、`CpsRebateActivityServiceImplTest`） |
| **FIX-05** | 好单库全平台订单与分页治理 | `AbstractHdkVendorClient` 拦截空列表与 `min_id="0"` 防止重复游标死循环，统一 `date_type`（`1/2→1, 3→2, 4→4`）与 `hdkOrderTime` 时间转换；`HdkTaobaoVendorClient` 透传并回填 `orderScene`/`vendorCode`；`HdkJdVendorClient` 对齐 `trade_id:skuId`（`AbstractHdkVendorClientTest`、`HdkPddVendorClientTest`） |
| **FIX-06** | 抖音百应官方金额精度与实结字段 | `DouyinOfficialVendorClient.toYuan` 修复 `<100` 分整数漏除 100 的百倍放大 Bug，补齐结算态 `real_commission`、`receiveTime`、`platformUpdateTime` 与 `time_type`（`DouyinOfficialVendorClientTest`） |

### 5.2 仍需处理的配置、权限与架构治理清单（上线前必检）

| 优先级 | 编号 | 类别 | 具体阻塞点与整改动作 |
| :---: | :---: | :---: | :--- |
| **P0** | **REM-01** | AI 资产边界 | **解绑 AI 对话角色的资产写工具**：当前 `CpsMcpToolConfiguration` 暴露 `cps_create_token_exchange` 供服务间 MCP 使用，但需从 AI 对话角色（如 `cps-assistant`）的 `tool_ids` 与会话运行时彻底移除/硬拒绝 `ASSET_WRITE` 工具，严格落实 `AGENTS.md` 对话零资金变更红线 |
| **P0** | **REM-02** | 返利规则统一 | **对齐六级返利预估与多级分账结算比例**：`CpsRebateSettleServiceImpl` 在装配分账服务时优先走 `CpsSplitRuleService`（若租户未配置 `cps_split_rule` 会回退内置兜底约 `48%` 自购比例，与 `cps_rebate_config` 的 `80%~90%` 预估不一致）。正式放量前必须为目标租户配置匹配的 `cps_split_rule` 或统一单一比例源 |
| **P0** | **REM-03** | 回调与账户边界 | **滴滴回调正文核验 & 跨供应商账户作用域**：① 滴滴回调签名目前仅覆盖 `App-Key` 与 `Timestamp`，正式开启自动入账前应增加权威查单回读核验；② 京东活动降级好单库、淘宝多供应商并存时，需确保查单策略覆盖实际出单联盟账号（后续建议演进 `alliance_account_id` 作用域） |
| **P1** | **REM-04** | 外部权限与配置 | **补齐淘宝/好单库/京东白名单与凭证**：① 淘宝官方放通服务器出口 IP 白名单、申请转链/订单/退款权限包及备案 OAuth；② 好单库淘宝若启用 `/rest` 查单需补齐 `app_id/sign/tb_name`；③ 京东官方确认运营已开 `subUnionId` 出参白名单；④ 按需恢复聚推客定时任务并确认 HTTPS 网关 |
| **P2** | **REM-05** | 骨架补齐 | `PddOfficialVendorClient` 目前仍为骨架实现（拼多多生产暂走好单库/大淘客），待官方多多进宝应用获批后再补齐真实 HTTP 签名与增量查单 |

---

## 六、政策变动与待核验清单（反幻觉约束）

1. `[待核验]` **淘宝联盟白名单、权限包与 `special_id` 透出覆盖率**：放通出口 IP 后，实测 `taobao.tbk.dg.general.link.convert`、`taobao.tbk.order.details.get`、`taobao.tbk.order.refund.get` 权限状态，以及百亿补贴/比价单不透出 `special_id` 时的兜底运营口径。
2. `[待核验]` **京东 `subUnionId` 白名单与多行同 SKU 订单结构**：在真实非空订单中确认 `subUnionId` 已原样回传，并验证同父单同 SKU 多行场景下是否需引入 JOS 行级 `id` 字段。
3. `[待核验]` **穿山甲 CSJ 28733 最新转链字段与部分退款金额**：实单核对 `/product/link` 各唤端/口令返回字段及部分售后时 `ads_real_commission` 的扣减表现。
4. `[待核验]` **聚推客 `status=3` 结算口径与 HTTPS 支持**：通过真实已结算订单确认 `/union/orders` 在 `status=3` 时 `jtk_share_fee` 已最终锁定且网关支持全链路 HTTPS。
5. `[待核验]` **全主通道至少 1 笔真实非空交易闭环验收**：正式放量前，对淘宝（大淘客）、京东（官方）、抖音（穿山甲）、美团（官方）、唯品会（好单库/官方）各完成 1 笔“转链 → 支付归因 → 结算冻结 → 解冻 / 退款冲正”实单验证。
