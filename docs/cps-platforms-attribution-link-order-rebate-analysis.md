# 全平台 CPS 归因机制、转链方式、订单同步与会员返利深度梳理报告

> **梳理范围**：淘宝联盟（阿里妈妈）、京东联盟、抖音精选联盟（巨量百应官方 & 穿山甲 CSJ 双通道）、美团联盟，以及聚合开放平台大淘客（Dataoke）、好单库（Haodanku）、聚推客（Jutuike）；附带补充仓库中已存在的拼多多、淘宝闪购（饿了么）作为横向对照。  
> **核对基线**：结合 `AgenticCPS` 当前最新代码（`backend/qiji-module-cps`）及项目接入/诊断文档（核对日期：2026-11-27）。  
> **阅读约定**：本文严格区分三层能力——① **平台官方原生能力**、② **聚合平台代理/透传能力**、③ **业务侧间接模拟方案**；凡依赖最新联盟政策、账号等级或尚未以真实成交样本验证的外部规则，均显式标注 `[待核验]`。

---

## 核心结论先行（TL;DR）

1. **所有主流平台均不支持“按单个会员维度主动拉取订单”**：
   - 淘宝、京东、抖音、美团、大淘客、好单客、聚推客的订单接口，本质上都是 **按联盟主账号 / 应用（或推广位 PID）维度按时间窗口全量拉单**，再根据订单明细回传的归因字段（`special_id`、`relation_id`、`subUnionId`、`external_info`、`sid`、`positionId` 等）在 `AgenticCPS` 侧反查映射到本地 `memberId`。
2. **能否“精准结合会员同步订单并自动返利”？结论：可以，但不同平台成本与实现机制截然不同**：
   - **支持“转链动态注入不透明追踪码（零 C 端授权摩擦、百万级会员可扩展）”的平台**：京东（`subUnionId`）、抖音官方/穿山甲（`external_info`）、美团官方（`sid`）、淘宝闪购/饿了么（`sid`）、聚推客（`sid`）、拼多多（`custom_parameters`）。推荐全部统一采用 **可信后端签发 14~15 位随机不透明 Token → 落 `cps_transfer_record` → 订单回传反查**，严禁直接传裸 `memberId`。
   - **强依赖“C 端授权备案 + 专属 PID + 分场景拉单”的平台**：**淘宝**（`special_id` 会员运营 ID / `relation_id` 渠道 ID）。淘宝不能靠裸 `externalId` 闭环跟单，必须完成私域授权备案并在 `cps_adzone` 建立 `memberId ↔ specialId/relationId ↔ 专属 PID` 映射，拉单时覆盖 `orderScene=1/2/3`。
3. **当前 `AgenticCPS` 代码库已具备生产级资金与归因安全底座（`exact-binding-v2` + `CpsRebateAssetService` + 自动化窗口流水线），但实查代码发现 6 处关键断链（详见第六章 P0/P1 修复清单）**：
   - 活动广场 `CpsRebateActivityServiceImpl` 写入的 `attribution_type='SID'` 与订单归因 `CpsOrderServiceImpl.resolveByAttributionToken()` 放行名单不一致，导致美团/京东/穿山甲/滴滴/大淘客活动转链的 `SID` 订单无法自动认主；
   - 商品转链 `CpsPromotionAttributionService` 仅开启 5 组 `(platform, vendor)`，未覆盖通道默认发送裸数字 `memberId`，回单后会被 `exact-binding-v2` 拒绝；
   - `DtkJdVendorClient` 订单解析漏读 `subUnionId`；
   - `HdkTaobaoVendorClient` 订单查询忽略入参 `request.getOrderScene()`，默认写死 `"1"`；
   - `JutuikeUnionVendorClient` 订单解析未填 `settleTime`，导致永远无法满足结算前置条件，且 `platformCode='union'` 与 `brand_id` 映射值在自动化窗口执行器存在平台名冲突；
   - `TaobaoOfficialVendorClient` 目前仅实现搜索与活动拉取，万能转链与订单查询因账号权限缺口（`code=11`）仍显式抛 `capabilityUnsupported`。

---

## 一、全平台核心能力总览对比矩阵

| 平台 | 类型 | 核心归因字段 | 是否需 C 端授权备案 | 转链注入会员方式 | 订单同步方式（拉取/推送+时间维度） | 是否支持“按会员拉单” | 能否精准到会员返利 | 会员规模上限 / 主要限制 | AgenticCPS 当前闭环成熟度 |
| :--- | :--- | :--- | :--- | :--- | :--- | :---: | :---: | :--- | :--- |
| **淘宝联盟（官方直连）** | 直连 | `special_id`（会员运营 ID）<br>`relation_id`（渠道 ID）<br>`adzone_id`（PID 末段） | **是**（私域备案获取 `special_id` 或 `relation_id`） | 万能转链传 `special_id` / `relation_id` + 对应专属 PID；`external_id` 仅用于备案绑定桥 | 轮询 `taobao.tbk.order.details.get`（创建时间/付款时间/结算时间/更新时间）；需分别查 `order_scene=1/2/3`；另有独立退款/维权接口 | **否**（按账号+场景全量拉单） | **是**（强依赖备案 + 营销商品库透出） | 需开通会员运营/渠道管理权限；部分单品/活动不透出 `special_id`；大促单窗缩至 20 分钟 `[待核验]` | **未闭环**：仅实现新版搜索与会场拉取；转链/订单/退款缺权限且客户端未实现 |
| **京东联盟（官方直连）** | 直连 | `subUnionId`（子联盟标识）<br>`positionId` / `pid`（推广位）<br>`channelId`（渠道关系） | **否**（`subUnionId` 无需 C 端授权） | `promotion.common.get` / `bysubunionid.get` 传入动态不透明 Token 到 `subUnionId`（可配 `positionId`） | 轮询 `jd.union.open.order.row.query`（支持 `type=1` 下单 / `type=2` 完成 / `type=3` 更新，单窗 ≤ 1 小时）；可选礼金单 `order.bonus.query` | **否**（按应用/推客全量拉单） | **是**（原生强归因，体验无摩擦） | `subUnionId` 几乎无会员规模上限（有字符格式/长度限制 `[待核验]`）；`common.get` 需网站/App PID，社交 PID 需走 `bysubunionid.get` | **高（商品链路已闭环）**：`GOODS_TRACKING` 已闭环；**活动转链 `SID` 存在归因断链**；待真实非空订单验收 |
| **抖音精选联盟（巨量百应官方）** | 直连 | `external_info`（自定义追踪）<br>`pid`（抖客推广位） | **否**（`external_info` 无需 C 端授权） | `buyin.doukeCommandParseAndShare` 传 `pid` + `external_info` | 轮询 `buyin.doukeOrderList`（游标分页，支付/更新时间） | **否**（按抖客账号/PID 全量拉单） | **是**（原生支持，但受直播间/跨店链路影响） | 企业法人 + 软著主体完全一致 + ICP 备案，准入门槛极高；单品/直播间归因窗口差异 `[待核验]` | **中（缺可信 Token 登记）**：客户端已实现，但未纳入 `GOODS_TRACKING`，默认传裸 `memberId` 会被归因引擎拒收 |
| **抖音电商（穿山甲 CSJ）** | 字节官方聚合通道 | `external_info` / `custom_info`（≤40 位字母数字下划线）<br>`pid` | **否** | `/product/link` 传 `external_info` + `pid` | 轮询 `/order/search`（28733 协议，游标分页，`time_type=pay/update`，需覆盖 `order_type=1..5` 五种分销类型） | **否**（按媒体 AppID 全量拉单） | **是**（`external_info` 原生回传） | 支持企业/个体户，无需软著，需流量备案开通搜/转链权限（否则报 `100011`）；退货率红线 40%；每页 ≤ 50 | **高（商品链路已闭环）**：`GOODS_TRACKING` + 自动化 5 场景拉单已落地；**活动转链 `SID` 存在断链** |
| **美团联盟（官方直连）** | 直连 | `sid`（自定义追踪，≤32 位字母数字下划线） | **否** | `/get_referral_link` 传 `sid`（且 `actId`/`productViewSign`/`text` 严格三选一） | 轮询 `/query_order`（`scrollId` 滚动分页，`queryTimeType=1` 支付 / `2` 更新）；官方后台另支持 Webhook 回调 | **否**（按媒体 AppKey 全量拉单） | **是**（原生 `sid` 精准回传，按子券明细拆单） | 需企业主体+媒体备案；新账号日调用配额较低（2000~5000 次/天）；`sid` 禁用 `-` 等特殊符号 | **高（商品链路已闭环）**：`GOODS_TRACKING` + 子券拆单 + 自动化同步已落地；**活动转链 `SID` 存在断链** |
| **大淘客（Dataoke）** | 聚合 | 透传上游：淘宝 `pid`/`channelId`/`specialId`/`externalId`；京东 `subUnionId`/`positionId`；拼多多 `pid`/`customParameters` | 取决于上游（淘宝需备案，京东/拼多多免授权） | 淘宝 `/tb-service/get-privilege-link` 或万能解析 `/tb-service/parse-content`；京东 `/dels/jd/kit/promotion-union-convert`；拼多多 `/dels/pdd/kit/goods-prom-generate` | 分别轮询各上游代理订单接口（淘宝 `/tb-service/get-order-details` 支持 `orderScene=1/2/3`；京东 `/dels/jd/order/get-official-order-list`；拼多多 `/dels/pdd/order/get-order-list`） | **否**（按授权上游账号全量拉单） | **淘宝/拼多多可；京东当前代码断链** | 依赖大淘客后台授权上游联盟账号；普通窗 ≤ 3 小时、大促窗 ≤ 20 分钟；京东查单需推客 `key` | **中**：淘宝三场景+`specialId`/`relationId` 已闭环；**京东缺 `subUnionId` 解析**；拼多多/京东未接 `GOODS_TRACKING` |
| **好单库（Haodanku）** | 聚合 | 透传上游：淘宝 `pid`/`special_id`/`relation_id`；京东 `pid`/`subUnionId`；拼多多 `pid`/`subUnionId`；闪购 `sid`→`channel_code`；唯品会 `channel` | 取决于上游（淘宝需备案，其余免 C 端授权） | 淘宝 v3 `/ratesurl`；京东 v2 `/get_jditems_link`；拼多多 v2 `/get_pdditems_link`；闪购 v3 `/elm_activity_ratesurl` | 轮询各平台统一订单接口（淘宝 v3 `/rest method=tbk.order`；京东 v3 `/unify_jd_order_list`；拼多多 v3 `/unify_pdd_order_list`；闪购 v3 `/elm_order_list`） | **否**（按授权上游账号全量拉单） | **闪购/唯品会可；淘宝/京东/拼多多代码有缺口** | v2/v3 域名按接口混用；增值/订单接口权限严于搜索；京东搜索不可误传 `unionId` 到 `jd_user_id` | **中**：闪购 `SID` & 唯品会 `GOODS_TRACKING` 已闭环；**淘宝订单忽略 `orderScene` 入参**；京东/拼多多未接 `GOODS_TRACKING` |
| **聚推客（Jutuike）** | 聚合 | `sid`（自定义追踪标识）<br>`relation_flag_name`（渠道标识） | **否** | 统一活动转链 `/union/act`（入参 `act_id` + `sid` + `relation_flag_name`） | 统一订单接口 `/union/orders`（按 `start_time`/`end_time`/`query_type`/`status` 分页拉取，按 `brand_id` 区分上游品牌） | **否**（按聚推客 apikey 全量拉单） | **机制支持，但当前代码无法自动结算** | 聚合分佣（按聚推客 `jtk_share_fee` 结算，非上游直结）；偏向本地生活/外卖/打车/卡券活动，不适合标品全库搜 | **低（有结算与窗口断链）**：转链+`SID` 归因代码存在，但**订单未解析 `settleTime` 导致永不自动结算**，且与自动化窗口校验冲突 |

> **仓库内其他已接平台速览**：
> - **淘宝闪购/饿了么（`official:eleme` / `haodanku:eleme`）**：原生支持 `sid`（官方最长 100 位，好单库限制 15 位字母数字下划线），活动转链与 `CpsOrderServiceImpl` `SID` 归因均已放行，是本地生活最完整的双通道闭环之一。
> - **拼多多（`official:pdd` / `dataoke:pdd` / `haodanku:pdd`）**：官方原生通过 `p_id` + `custom_parameters={"uid":"..."}` 强归因；当前 `PddOfficialVendorClient` 仍为骨架未实现，大淘客/好单库已通接口但尚未纳入 `GOODS_TRACKING`。
> - **唯品会（`official:vip` / `haodanku:vip`）**：官方支持 `statParam` 且具备独立 `refundOrderList` 售后流；好单库支持 `channel`/`channel_code`；两者均已纳入 `GOODS_TRACKING` 与自动化订单同步。

---

## 二、直连平台 vs 聚合平台（大淘客 / 好单库 / 聚推客）归因与拉单透传对照表

| 对比维度 | 大淘客（Dataoke） | 好单库（Haodanku） | 聚推客（Jutuike） | 对应官方直连平台 |
| :--- | :--- | :--- | :--- | :--- |
| **覆盖上游平台（仓库已接入）** | 淘宝（`taobao`）、京东（`jd`）、拼多多（`pdd`） | 淘宝（`taobao`）、京东（`jd`）、拼多多（`pdd`）、淘宝闪购（`eleme`）、唯品会（`vip`）（好单库文档还提供抖音/美团/快手等接口，但仓库尚未接客户端） | 统一挂在 `union` 下，订单按 `brand_id` 映射美团(`1,36`)、饿了么(`2`)、拼多多(`3`)、京东(`4`)、唯品会(`14`)、抖音(`22`)、淘宝(`32`)及其他本地生活(`local_life`) | 淘宝、京东、抖音（百应/穿山甲）、美团、淘宝闪购、唯品会、滴滴（拼多多官方尚为骨架） |
| **归因参数透传能力** | **淘宝**：完整透传 `pid`、`channelId`/`relationId`、`specialId`、`externalId`<br>**京东**：支持 `subUnionId`（注：仓库代码漏回读）<br>**拼多多**：透传 `pid` + `customParameters={"uid":...}` | **淘宝**：透传 `pid`、`special_id`、`relation_id`（不透传 `external_id`）<br>**京东**：透传 `union_id`、`pid`、`subUnionId`<br>**拼多多**：透传 `pid`、`subUnionId`（回单走 `channel_code`/`custom_parameters`）<br>**闪购**：透传 `sid`（≤15 位），回单映射为 `channel_code` | **统一自有归因层**：所有上游活动统一传 `sid`（+ `relation_flag_name`），由聚推客内部映射给上游并统一在 `/union/orders` 回传 `sid` | 原生完整字段，无中间层改名或截断（如美团 `sid` 最长 32 位、闪购 `sid` 最长 100 位、穿山甲 `external_info` 最长 40 位） |
| **佣金与资金结算主体** | **上游联盟直结**：大淘客仅代理调用你的淘宝/京东/拼多多授权账号，佣金直接进你的联盟账号 | **混合模式**：淘宝/京东/拼多多授权自有账号时直结；部分本地生活/公共池特权接口可能经好单库分账结算 `[待核验]` | **聚合平台二次结算**：聚推客统一代结，接口返回 `jtk_share_rate`、`jtk_share_fee`（存在平台抽成/服务费与对账延迟） | **上游官方直结**：无二次抽佣、无中间账期风险，支持直接对接官方对账单与独立售后接口 |
| **字段裁剪与能力打折点** | 1. 淘宝万能解析转链偶发失败需重试；<br>2. 订单仅代理正向明细，缺乏各平台独立售后/维权细粒度字段；<br>3. 京东拉单需额外配置推客授权 `key` | 1. v2/v3 域名和成功码（`1`/`200`/`0+暂无数据`）碎片化；<br>2. 订单多为好单库二次封装状态（`1/2/3/4`），丢失官方细分 `validCode`/部分退佣明细；<br>3. 淘宝订单走 `/rest` 增值网关需额外 `app_id/sign` | 1. **无精细商品搜索**，仅活动级推广；<br>2. 订单字段较粗（当前代码未见可靠 `settleTime`、子券明细、部分退佣金额）；<br>3. 资金依赖聚推客提现账期 | 1. 接入成本高（企业资质、软著、ICP、IP 白名单、权限包审批）；<br>2. 淘宝官方万能转链/订单/退款目前权限审批门槛高 |
| **何时用聚合 vs 何时必须切直连** | **适用**：淘宝官方缺转链/订单权限时的主力生产通道；商品选品/榜单/热词/口令解析补强。<br>**切直连时机**：京东/抖音/美团/闪购应直接用官方直连 | **适用**：冷启动快速验证多平台、淘宝/唯品会/闪购容灾备用、社交型京东 PID 容灾转链。<br>**切直连时机**：GMV 上量后涉及部分退款精确扣佣、财务对账审计时切直连 | **适用**：本地生活长尾吃喝玩乐（电影票、打车、咖啡奶茶、快递、多品牌券）冷启动一站式覆盖。<br>**切直连时机**：美团、淘宝闪购、滴滴等核心高频本地生活主力流量建议切官方直连 | **强烈建议直连**：京东、美团、抖音（穿山甲/百应）、淘宝闪购、唯品会（已有成熟官方客户端）；淘宝待官方权限包获批后切直连 |

---

## 三、各平台逐一深度拆解

### 3.1 淘宝联盟（阿里妈妈 / 官方直连 `official:taobao`）

#### 1. 归因机制
- **官方原生能力**：淘宝联盟存在三套严格隔离的归因体系，且必须与对应类型的 PID 配套使用：
  1. **普通 PID（`mm_memberId_siteId_adzoneId`）**：仅归属到媒体推广位（接口常传末段数字 `adzone_id`），**无法识别具体 C 端下单会员**。
  2. **渠道关系 ID（`relation_id`）**：面向代理/合伙人/分销渠道；要求账号开通“渠道管理”权限，渠道方完成 OAuth 授权备案获取 `relation_id`，转链必须绑定**渠道专属 PID**，查单必须指定 `order_scene=2`。
  3. **会员运营 ID（`special_id`）**：面向 C 端消费者/粉丝返利；要求账号开通“会员运营管理”权限，C 端用户完成授权备案获取 `special_id`，转链必须绑定**会员专属 PID**，查单必须指定 `order_scene=3`。
  4. **`external_id` 的真实角色**：它是建立 `本系统用户 → 淘宝私域备案` 的桥（配合 `taobao.tbk.sc.publisher.info.save` / `get` 查询对应的 `special_id`），**不是订单回传的可靠归因主键**。
- **归因优先级与失效场景**：
  - 淘宝按最后有效引导归因；若经百川 SDK 二次转链可能覆盖/丢失 `relation_id`；
  - 即使配置了会员专属 PID 与 `special_id`，**非营销商品库单品、部分大促/百亿补贴/比价订单仍可能不透出 `special_id`**（但主账号仍正常结算佣金）；
  - 渠道 ID 若触发自推自买或违规风控，会静默停止在订单中透出。

#### 2. 转链方式
- **官方原生接口**：
  - 新版万能转链：`taobao.tbk.dg.general.link.convert`（支持商品 ID `item_id_list`/`item_dto`、链接/口令 `material_list`/`material_dto`，其中链接/口令输入存在邀约制子权限，指定优惠券存在 KA 限制；回包 `promotion_price` 单位为**分**，而搜索返回为**元**）。
  - 官方活动转链：`taobao.tbk.activity.info.get`（入参 `activity_material_id` + `adzone_id`）。
  - 淘口令包装：`taobao.tbk.tpwd.create`（**仅包装已有推广链接，绝不能替代带归因的商品转链**）。
- **会员标识注入**：必须按 `special_id`（会员）或 `relation_id`（渠道）配合专属 PID 注入；严禁将普通 `memberId` 冒充为 `relation_id` 或 `special_id`。

#### 3. 订单同步机制
- **官方原生接口**：
  - 正向订单明细：`taobao.tbk.order.details.get`（支持 `query_type`：1 创建时间 / 2 付款时间 / 3 结算时间 / 4 更新时间；支持游标 `position_index` + `jump_type=1` 翻页；必须分 `order_scene=1/2/3` 分别拉取）。
  - 全量维权退款：`taobao.tbk.order.refund.get`；渠道/会员售后：`taobao.tbk.relation.refund`。
- **窗口与状态映射**：
  - 常规窗口 ≤ 3 小时，大促期间（618/双11 等）联盟会收紧至 ≤ 20 分钟 `[待核验]`。
  - 状态映射：`tk_status=12` → `paid`，`14` → `received`，`3` → `settled`，`13` → `invalid`；`refund_tag=1` → 维权退款。
- **幂等键**：使用子订单号 `trade_id`（对应父订单 `trade_parent_id`），同租户内以 `(tenant_id, platform_code, platform_order_id)` 唯一去重。

#### 4. 会员返利落地方案
- 必须引导 C 端会员走一次淘宝私域备案授权拿到 `special_id`（或通过合规的私域绑定流程），在 `cps_adzone` 登记 `adzone_type=member, relation_type=member, relation_id=memberId, external_special_id=specialId, adzone_id=会员专属PID`。
- 订单同步同时扫 `orderScene=1/2/3`，命中 `special_id` / `relation_id` 自动绑定会员；未透出 `special_id` 的订单落入未归因池，仅对账或由会员凭订单号走人工审核申领，绝不自动入账。

#### 5. 高频坑点
- 淘宝开放平台文档中标注的“不需要授权”仅指免用户 OAuth `session`，**不代表 AppKey 免 API 权限包**；
- 新版商品 ID（`taobao.tbk.dg.material.optional.upgrade`）为加密字符串，不能按 `Long` 解析；
- 出口 IP 必须加入开放平台白名单，否则报 `isv.permission-ip-whitelist-limit`。

#### 6. AgenticCPS 当前实现现状 vs 差距（Gap Analysis）
- **现状**（[`TaobaoOfficialVendorClient.java`](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/taobao/TaobaoOfficialVendorClient.java) & [`2026-11-25 连通性核查`](file:///f:/ai/AgenticCPS/docs/diagnostics/2026-11-25-taobao-api-connectivity-audit.md)）：
  - 仅声明并实现了 `GOODS_SEARCH`（`taobao.tbk.dg.material.optional.upgrade`）、`ACTIVITY_PULL`（`taobao.tbk.activity.info.get`）与 `CONNECTION_TEST`；
  - `generatePromotionLink`、`queryOrders`、`queryOrderPage` 全部显式抛出 `CpsVendorException.capabilityUnsupported`；
  - 2026-11-25 实测当前 AppKey 调用 `taobao.tbk.dg.general.link.convert`、`taobao.tbk.order.details.get`、`taobao.tbk.order.refund.get` 均返回 `code=11 / isv.permission-api-package-limit`。
- **差距**：
  1. 外部权限缺口：需向淘宝联盟工单申请上述 3 个核心 API 权限包；
  2. 缺少 C 端私域备案（OAuth `session` + `taobao.tbk.sc.publisher.info.save/get`）自动获取 `special_id` 并写入 `cps_adzone` 的闭环流程（当前靠后台手动录入 `external_special_id`）；
  3. 获批权限后需补齐官方万能转链、三场景订单查询、全量维权退款接口及契约测试。

---

### 3.2 京东联盟（官方直连 `official:jd`）

#### 1. 归因机制
- **官方原生能力**：
  - **`subUnionId`（推荐会员归因主键）**：免 C 端授权，每次转链可动态传入自定义标识（如 14 位不透明追踪 Token），用户下单后在订单行接口原样回传 `subUnionId`，**无会员规模天花板**。
  - **`positionId` / `pid`（推广位）**：格式为 `unionId_siteId_positionId`（三段式），支持远端创建/同步（`jd.union.open.position.create/query`），但推广位数量存在账号配额上限 `[待核验]`，更适合渠道级/媒体级而非百万级 C 端一人一位。
  - **`channelId`（渠道关系 ID）**：通过 `jd.union.open.channel.relation.get` 获取，用于渠道分销场景。
- **归因特点**：支持跨店跟单（同一次引导会话内购买非目标商品仍可产生同店/跨店佣金，但佣金率可能下降）；拆单或一单多 SKU 时按行返回。

#### 2. 转链方式
- **官方三套转链接口**（由 `extraConfig.promotionMode` 切换）：
  - `common`（默认）：`jd.union.open.promotion.common.get` —— **仅适用于网站/App 媒体类型 `siteId`**，若传入社交媒体类型 PID 会报 `2001701`；
  - `social`：`jd.union.open.promotion.bysubunionid.get` —— 面向社交媒体/导购场景，原生主打 `subUnionId`；
  - `tool`：`jd.union.open.promotion.byunionid.get` —— 面向工具商代转链。
- **返回形态**：短链 `shortURL`、长链 `clickURL`、微信短链 `weChatShortLink`、京口令 `jCommand` / `jShortCommand`。
- **会员标识注入**：将可信随机 Token 同时映射给 `subUnionId`（搭配平台默认/渠道三段式 PID 拆分出的 `siteId`、`positionId`）。

#### 3. 订单同步机制
- **官方原生接口**：
  - 普通订单行：`jd.union.open.order.row.query`（**非权限接口**，查询自有订单时**必须省略业务参数 `key`**；只有工具商代查推客订单时才传 `key`）。
  - 礼金订单：`jd.union.open.order.bonus.query`（通过 `extraConfig.includeBonusOrders=true` 合并拉取）。
- **时间类型与分页**：
  - 仅支持 `type=1`（下单时间）、`type=2`（完成时间）、`type=3`（更新时间）；项目统一映射为 `CREATED(1)→1`、`UPDATED(4)→3`，明确拒绝不支持的支付/结算时间查询；
  - 单次窗口 ≤ 1 小时，按 `pageIndex` + `hasMore` 分页。
- **状态与结算语义（[`JdOrderSemantics.java`](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/common/JdOrderSemantics.java)）**：
  - `validCode=16` → 已付款（`paid`）；
  - `validCode=17` → **已完成（买家确认收货，`finishTime` 是收货时间，不是结算时间！）**；只有当 `payMonth`（`yyyyMMdd`，预估/实际结算日期）已早于今天时，才视为 `settled`（`settleTime` 取当日 `23:59:59` 作为保守冻结边界）；
  - `validCode ∈ {2..9,11,13,14,19..23,25..31,33..44}` → 无效/取消/拆单/退款（`invalid`）；
  - 部分退货识别：`skuReturnNum > 0 && skuReturnNum < skuNum` 时打标 `refundReviewRequired=true`，阻塞自动结算/解冻等待核验；
  - 金额取值：`validCode=17` 优先取 `actualCosPrice` / `actualFee`，否则取 `estimateCosPrice` / `estimateFee`。
- **幂等键**：强拼 `orderId + ":" + skuId` 作为 `platformOrderId`（解决一单多 SKU 行级幂等，父订单存 `parentOrderId=orderId`）。

#### 4. 会员返利落地方案
- 商品转链走 `CpsPromotionAttributionService` 生成 14 位 `GOODS_TRACKING` Token 注入 `subUnionId` → 落 `cps_transfer_record`（30 天有效期）→ 订单行同步提取 `subUnionId` 到 `externalId` → `exact-binding-v2` 校验租户/平台/供应商/下单时间窗口唯一命中 → 自动绑定 `memberId` → 待 `validCode=17` 且跨越 `payMonth` 后进入冻结与结算。

#### 5. 高频坑点
- 2024-12-03 起京东推广接口要求完整商品 ID/链接；
- 自有订单查询若误传历史 `authKey` 会触发 `1002006` 权限报错（仓库 2026-11-26 已修复为默认 `jdOrderQueryMode=self` 不传 `key`）；
- `common.get` 与 `bysubunionid.get` 对 `siteId` 媒体类型强校验，不可混用。

#### 6. AgenticCPS 当前实现现状 vs 差距（Gap Analysis）
- **现状**（[`JdOfficialVendorClient.java`](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/jd/JdOfficialVendorClient.java)）：
  - 商品搜/选品/转链/订单行/礼金单/远端 PID/活动拉取全链路实现完备，已接入 `GOODS_TRACKING` 与 `CpsOrderAutomationService` 自动调度（每 60 秒增量、60 分钟窗口、300 秒安全延迟）。
- **差距**：
  1. **活动转链 `SID` 归因断链**：`CpsRebateActivityServiceImpl.generateJdOfficialActivityLink`（第 478 行）创建的是 `attribution_type='SID'`，而 `CpsOrderServiceImpl.resolveByAttributionToken` 仅对 `official:jd` 查 `GOODS_TRACKING`、不放行 `SID`，导致从活动广场转链的京东订单**无法自动认主**；
  2. **缺少真实非空订单端到端样本验证**：只读探测返回 0 条，尚缺真实多 SKU 拆单、部分退货和 `payMonth` 跨日结算实单验证；
  3. 礼金/红包/效果报表接口已封装在 SDK 层，尚未落业务表与对账界面。

---

### 3.3 抖音电商（巨量百应官方 `official:douyin` & 穿山甲联盟 `csj:douyin` 双通道）

#### 1. 归因机制
- **官方原生能力（双通道对比）**：
  - **巨量百应官方（`official:douyin`）**：通过 `pid`（抖客推广位，`buyin.doukePidCreate` 创建）+ `external_info`（自定义会员追踪参数）实现归因，免 C 端授权。
  - **穿山甲电商联盟（`csj:douyin`）**：字节官方低门槛渠道，同样免 C 端授权，通过 `external_info`（严格限定 `[A-Za-z0-9_]{1,40}`）+ `pid` 实现归因，订单回传 `external_info` / `custom_info`。
- **归因规则与场景差异 `[待核验]`**：
  - 抖音存在商品卡、直播间、短视频、商城频道/超值购、团购等多分销场景；在穿山甲 28733 协议中显式拆分为 `order_type=1..5` 五种分销订单类型，漏拉任意类型都会丢单。
  - 直播间跳转/换商品/超时复购归因有效期受抖客/穿山甲实时政策约束 `[待核验]`。

#### 2. 转链方式
- **百应官方**：`buyin.doukeCommandParseAndShare`（HMAC-SHA256 签名），支持口令 `command` 或商品链接 `product_url`，注入 `pid` + `external_info`，返回抖口令 `share_command`、短链 `share_url`、长链 `long_url`、唤端 `deep_link`。
- **穿山甲 CSJ**：`/product/link`（MD5 Envelope 封包，注意 `version`/`sign_type`/`sign` 不参与加签），入参 `product_id`/`material_id`/`product_url` + `external_info` + `pid`，返回 `click_url`、`short_url`、`deep_link`（`snssdk1128://`）、抖口令 `dy_password`。
- **权限拦截**：穿山甲新应用默认仅通 `/order/search`，商品搜索与转链必须提交应用市场上架链接或《媒体流量备案登记表》审核通过，否则报 `100011 暂无业务权限`。

#### 3. 订单同步机制
- **百应官方**：`buyin.doukeOrderList`，支持游标 `cursor` + `has_more` 分页；支持 `flow_point` / `status` 映射到四态（`PAY→1`、`RECEIVE→2`、`SETTLE→3`、`REFUND→-1`）。
- **穿山甲 CSJ（28733 协议）**：`/order/search`，严格游标 `cursor` 分页，`size ≤ 50`；仅支持 `time_type=pay`（付款）与 `update`（更新），**必须按 `order_type=1..5` 分别拉取**；所有金额字段（含浮点佣金）均为**分**；结算态取 `ads_real_commission`，非结算态取 `estimated_commission`；`after_sales_status=2` 或 `refundTag=1` 触发 `refundReviewRequired=true` 人工/差额隔离。
- **结算周期**：买家确认收货后通常 T+15 结算（穿山甲按月/周期统一打款给媒体主体）。

#### 4. 会员返利落地方案
- 优先选用 **穿山甲 CSJ** 快速落地（个体户/无软著可接入），大型主体有软著后再切/并行 **百应官方**；
- 均采用 `GOODS_TRACKING` 14 位不透明 Token 写入 `external_info`（完全满足 CSJ ≤ 40 位纯字母数字要求）→ 定时按 `order_type=1..5` 游标拉单 → 回传 `external_info` 自动绑定 `memberId` → 到达 `SETTLE` 且有 `settle_time` 后进入冻结与结算。

#### 5. 高频坑点
- 穿山甲 `/product/search` 单页 `page_size` 严格 `≤ 20`，`/order/search` 单页 `size ≤ 50`，超限即报 `100002`；
- 穿山甲 30 天退货退款率红线 40%，超标触发降级或封禁；
- 百应官方硬性要求企业法人 + **主体名称完全一致的软著** + ICP 备案；
- 穿山甲 30 天历史回溯 × 5 场景 × 10 分钟窗口会产生 21,600 个同步窗口（系统已用每 100 条批量写入优化）。

#### 6. AgenticCPS 当前实现现状 vs 差距（Gap Analysis）
- **穿山甲（`csj:douyin`）现状**（[`CsjDouyinVendorClient.java`](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/csj/CsjDouyinVendorClient.java)）：
  - 商品搜、转链、28733 五场景游标拉单、分转元精度、自动同步策略（30 秒间隔、10 分钟窗、60 QPM）、商品 `GOODS_TRACKING` 均已落地。
  - **差距**：活动转链 `CpsRebateActivityServiceImpl.generateCsjActivityLink` 写入的是 `attribution_type='SID'`，订单归因引擎未放行 `csj:douyin` 的 `SID` 查询 → **活动转链归因断链**。
- **百应官方（`official:douyin`）现状**（[`DouyinOfficialVendorClient.java`](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/douyin/DouyinOfficialVendorClient.java)）：
  - 客户端代码已完整实现搜/转/单，但存在 **3 处差距**：
    1. 未纳入 `CpsPromotionAttributionService.supports()`，商品转链会传裸数字 `memberId` 到 `external_info`，回单时会被 `exact-binding-v2` 拒绝；
    2. `buildOrderQueryParams` 未映射 `queryType`（创建/付款/更新时间）且强制传了 `defaultAdzoneId`（若存在多 PID 场景会漏单）；
    3. `mapOrder` 未解析 `receiveTime` 与 `platformUpdateTime`，且 `toYuan` 对 `< 100` 的整数分判断存在启发式风险（如 50 分会被误判为 50 元！建议改为明确按官方分单位转换）。

---

### 3.4 美团联盟（官方直连 `official:meituan`）

#### 1. 归因机制
- **官方原生能力**：
  - 核心归因字段为 **`sid`**（最长 32 位，**仅限半角字母、数字、下划线**，严禁 `-` 或空格），免 C 端授权；
  - 美团支持“红包归因”与“页面归因”双路径（同活动不同场景佣金率不同，如红包归因 1.3% vs 页面归因 0.4%），只要用户经带 `sid` 链路领券/进页并核销，订单即回传该 `sid`。

#### 2. 转链方式
- **官方原生接口**：`POST /cps_open/common/api/v1/get_referral_link`（Shepherd API Gateway HMAC-SHA256 + `Content-MD5` Base64 Header 签名）。
- **核心互斥规则**：`actId`（活动 ID）、`productViewSign`（商品加密标识）、`text`（链接/文本）**严格三选一**，同时传多个直接报错。
- **返回形态（`referralLinkMap`）**：`"1"` H5 长链、`"2"` 短链、`"3"` App Deeplink、`"4"` 微信小程序路径、`"5"` 美团团口令。
- **会员标识注入**：生成 14~15 位合法不透明 Token 传入 `sid`（同时回填 `adzoneId`）。

#### 3. 订单同步机制
- **官方原生接口**：`POST /cps_open/common/api/v1/query_order`（以及后台可选配置订单状态变更 Webhook 回调 `[待核验]`）。
- **查询维度与分页**：
  - `queryTimeType` 仅支持 `1`（支付时间）与 `2`（更新时间），`searchType=2` + `scrollId` 游标分页，`limit ≤ 100`；
  - 支持按 `businessLine`（外卖/闪购/优选/到店）与 `tradeType` 过滤。
- **一单多券（子券拆单）与状态映射**：
  - 美团团购/卡券订单存在父单与子券数组 `orderDetail[]`；**父单总额/佣金覆盖所有券，绝不可复制到每个子券行**；
  - 每张子券按 `itemOrderId`/`orderViewId` 拆为独立 `platformOrderId`（`parentOrderId=orderId`），取子券自身的 `couponFee`（佣金）与 `basicAmount`（计佣基数）；若父单有退款但子券缺独立 `refundFee`，自动标 `refundReviewRequired=true` 隔离；
  - 状态映射：`status=2` / `couponStatus=1` → `paid`，`3`/`2` → `received`（已核销），`6`/`3` → `settled`，`4,5`/`4` → `invalid`/`refunded`。

#### 4. 会员返利落地方案
- 美团是最适合“会员精准返利”的本地生活直连平台之一：免 C 端授权、支持任意动态 `sid`、支持 H5/小程序/Deeplink/口令全端唤起、且子券核销与退款时间粒度清晰；
- 注意美团外卖/闪购类订单退单、部分退款（`refundProfit` 仅为预估退佣而非确定 `refundFee` 时需隔离核验）要走差额冲正。

#### 5. 高频坑点
- Shepherd 签名校验严格：服务器 NTP 时间偏差不能超过 2 分钟；`Content-MD5` 必须是对 UTF-8 字节流的原始 MD5 摘要做 Base64，不能对 MD5 Hex 做 Base64；
- 新审核媒体日调用配额仅 2,000~5,000 次/天，卡券搜索必须加 Redis 缓存防击穿；
- 仅支持企业法人主体（个体户无法开通 API）。

#### 6. AgenticCPS 当前实现现状 vs 差距（Gap Analysis）
- **现状**（[`MeituanOfficialVendorClient.java`](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/meituan/MeituanOfficialVendorClient.java)）：
  - Shepherd 签名、三选一转链、`scrollId` 游标分页、子券级拆单与父单退款隔离、商品 `GOODS_TRACKING`、自动化调度（600 秒间隔、60 分钟窗）均已实现。
- **差距**：
  1. **活动转链 `SID` 归因断链**：`CpsRebateActivityServiceImpl.generateMeituanActivityLink`（第 370 行）写的是 `attribution_type='SID'`，而 `CpsOrderServiceImpl.resolveByAttributionToken` 仅对 `official:meituan` 查 `GOODS_TRACKING`、未放行 `SID`！导致从活动广场领取“天天神券/美团闪购”转链的订单**无法自动绑定会员**；
  2. 尚未接入美团官方订单 Webhook 回调接口（当前纯轮询，600 秒延迟可接受，但即时通知体验偏慢）；
  3. 缺少真实多子券部分退款样本实测。

---

### 3.5 大淘客（Dataoke 聚合平台：`dataoke:taobao` / `dataoke:jd` / `dataoke:pdd`）

#### 1. 归因机制（聚合透传层）
- **淘宝（`/tb-service/*`）**：完整透传淘宝联盟原生归因体系——`pid` + `channelId`（对应 `relationId`）+ `specialId` + `externalId`，并要求遵守淘宝专属 PID 与 `orderScene=1/2/3` 规则。
- **京东（`/dels/jd/*`）**：透传 `unionId`（取 `config.authToken`）+ `subUnionId`。
- **拼多多（`/dels/pdd/*`）**：透传 `pid` + `customParameters`（JSON 字符串 `{"uid":"..."}`）。
- **活动转链（`DtkActivityVendorClient`）**：调用 `/tb-service/activity-link`，传 `promotionSceneId`、`pid`、`relationId`、`unionId`。

#### 2. 转链方式
- **淘宝高效转链**：`/tb-service/get-privilege-link`（v1.3.1），入参 `goodsId`、`pid`、`channelId`、`specialId`、`externalId`，返回 `shortUrl`、`itemUrl`、`tpwd`、`couponInfo`、`maxCommissionRate`、`actualPrice`。
- **淘宝万能解析转链**：`/tb-service/parse-content`（v1.0.0），当传入 `originalContent`（口令/链接）时直接解析并转链，偶发失败允许重试一次。
- **京东转链**：`/dels/jd/kit/promotion-union-convert`（`chainType=2` 短链），返回 `shortURL` / `clickURL`。
- **拼多多转链**：`/dels/pdd/kit/goods-prom-generate`，返回 `mobileShortUrl` / `mobileUrl`。

#### 3. 订单同步机制
- **淘宝订单**：`/tb-service/get-order-details`（v1.0.0），支持 `queryType=1..4`、`orderScene=1/2/3`、`positionIndex` + `jumpType=1` 游标分页；单窗口常规 ≤ 3 小时、大促 ≤ 20 分钟；最多 100 页。回传 `trade_id`、`trade_parent_id`、`tk_status`、`special_id`、`relation_id`、`external_id`、`adzone_id`、`refund_tag`。
- **京东订单**：`/dels/jd/order/get-official-order-list`（v1.0.0），需要传京东推客授权 `key`（`config.authToken`）；按 `orderId:skuId` 构造行唯一键并复用 `JdOrderSemantics`。
- **拼多多订单**：`/dels/pdd/order/get-order-list`（v1.0.0），按 `startTime`/`endTime`/`page`/`pageSize`/`pid` 拉取，回传 `orderSn`、`customParameters`。

#### 4. 会员返利落地方案
- **大淘客淘宝**：**当前仓库淘宝会员返利的主力可用通道**。在 `cps_adzone` 配置会员 `specialId` + 会员专属 PID → 高效转链自动注入 `specialId` → 订单三场景拉取回传 `special_id` → `exact-binding-v2` 精确认主 → 结算冻结。
- **大淘客京东/拼多多**：不建议作为主力会员返利通道（京东应优先走 `official:jd`）；若需使用，必须补齐 `GOODS_TRACKING` 与回单 `subUnionId` / `customParameters` 解析。

#### 5. 高频坑点
- 大淘客新旧接口响应信封不统一（旧 `{code,msg,data}` vs 新 `{status,data:{code,msg,data}}`，`AbstractDtkVendorClient.unwrapResponse` 已统一拆壳）；
- `DtkJdVendorClient` 将 `config.authToken` 同时复用于转链的 `unionId` 和拉单的推客授权 `key`（语义冲突！实际线上 `unionId` 是纯数字，而推客授权 `key` 是长字符串，混用会导致转链或拉单必有一侧失败）；
- 万能转链 `/tb-service/parse-content` 偶发空回包，且 `buildUniversalTransferParams` 未传 `relationId`（仅读了 `request.getChannelId()`）。

#### 6. AgenticCPS 当前实现现状 vs 差距（Gap Analysis）
- **现状**（[`DtkTaobaoVendorClient.java`](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/dataoke/DtkTaobaoVendorClient.java)、[`DtkJdVendorClient.java`](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/dataoke/DtkJdVendorClient.java)、[`DtkPddVendorClient.java`](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/dataoke/DtkPddVendorClient.java)）：
  - 大淘客淘宝已完整跑通搜索、口令解析、高效转链、三场景订单同步与 `specialId`/`relationId` 归因。
- **差距**：
  1. **`DtkJdVendorClient` 归因双向断链**：`parseJdOrder`（第 176–198 行）**完全未解析 `subUnionId` 到 `externalId`**，且 `buildPromotionLinkParams` 未传 `positionId`/`pid`，且 `authToken` 混用 `unionId` 与订单 `key`；
  2. **`DtkPddVendorClient` 未接入 `GOODS_TRACKING` 且未做状态标准化**：`parsePddOrder` 直接把拼多多原始 `orderStatus` 透传给 `platformStatus`（拼多多原生 `-1/0/1/2/3/4/5/8/10` 与 `CpsPlatformOrderStatusMapper.mapPddStatus` 的 `0/1/2/3/4/-1` 存在语义错位风险 `[待核验]`），且 `customParameters` 是 JSON 字符串 `{"uid":"..."}`，直接存入 `externalId` 无法直接匹配纯字符串 Token；
  3. **大淘客活动转链（`DtkActivityVendorClient`）**：把随机 `SID` 塞给了 `unionId` 参数，淘宝订单不会以此作为会员归因依据，却给前端返回了 `ATTRIBUTION_MEMBER_TRACKED`。

---

### 3.6 好单库（Haodanku 聚合平台：`haodanku:taobao` / `jd` / `pdd` / `eleme` / `vip`）

#### 1. 归因机制（聚合透传层）
- **淘宝**：透传 `pid`、`special_id`、`relation_id`（另需授权淘宝账号名 `tb_name`），不透传 `external_id`。
- **京东**：透传 `union_id` + 三段式 `pid` + `subUnionId`。
- **拼多多**：透传 `pid` + `subUnionId`（好单库订单统一回传 `channel_code` / `custom_parameters`）。
- **淘宝闪购/饿了么**：透传 `sid`（严格校验 `[A-Za-z0-9_]{1,15}`），订单回传 `channel_code`。
- **唯品会**：透传 `channel`，回单取 `channel` / `channel_code`（已接入 `GOODS_TRACKING`）。

#### 2. 转链方式
- 统一采用 **POST 表单 + `apikey` 鉴权**，且**按具体接口路径动态路由 v2/v3 域名**（不可一刀切）：
  - 淘宝：`POST https://v3.api.haodanku.com/ratesurl`（返回 `coupon_click_url`、`item_url`、`taoword`）；淘宝会场走 v2 `/createConference_code`；
  - 京东：`POST https://v2.api.haodanku.com/get_jditems_link`（需 `union_id` + 三段式 `pid`，返回 `short_url`/`click_url`，可兼容社交媒体 PID）；
  - 拼多多：`POST https://v2.api.haodanku.com/get_pdditems_link`；
  - 淘宝闪购：`POST https://v3.api.haodanku.com/elm_activity_ratesurl`（支持 H5 短链、淘口令、微信/支付宝小程序路径、饿了么 Scheme）。

#### 3. 订单同步机制
- 统一走 **`v3.api.haodanku.com`**，时间入参为 **Unix 秒级时间戳**，采用 `min_id` 翻页：
  - 淘宝：`POST /rest`（JSON 增值网关，`method=tbk.order`，除 `apikey` 外还需 `extra_config` 中的 `app_id`/`sign` 及 `tb_name`）；
  - 京东：`/unify_jd_order_list`；
  - 拼多多：`/unify_pdd_order_list`；
  - 淘宝闪购：`/elm_order_list`。
- 好单库二次封装状态映射（`AbstractHdkVendorClient.mapHdkOrderStatus`）：`1`→已付款(`1`)、`2`→已结算(`3`)、`3`→失效/退款(`-1`)、`4`→已入账(`4`)（淘宝若返回 `tk_status` 优先按淘宝状态映射）。

#### 4. 会员返利落地方案
- **好单库淘宝闪购（`haodanku:eleme`）**与**好单库唯品会（`haodanku:vip`）**：已具备完整的“不透明 Token/SID → 订单回传 → 精确归因 → 结算”闭环；
- **好单库京东**：作为 `official:jd` 社交 PID 转链容灾极佳，但若要同时用好单库拉京东订单并自动归因，必须把 `haodanku:jd` 加入 `GOODS_TRACKING` 并对齐 `orderId:skuId` 订单主键（避免与官方直连订单主键冲突！）。

#### 5. 高频坑点
- 好单库不同接口的成功码不一致：`code=1`、`code=200`，以及订单接口空结果返回 `code=0 + "暂无数据"`；
- 京东搜索接口 `/jd_goods_search` 绝不能把 `unionId` 填入 `jd_user_id`（会直接 500 拦截）；
- 好单库统一订单接口是二次封装状态，**缺少官方级别的细粒度部分退款/维权金额事件**。

#### 6. AgenticCPS 当前实现现状 vs 差距（Gap Analysis）
- **现状**（[`HdkTaobaoVendorClient.java`](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/haodanku/HdkTaobaoVendorClient.java)、[`HdkJdVendorClient.java`](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/haodanku/HdkJdVendorClient.java)、[`HdkPddVendorClient.java`](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/haodanku/HdkPddVendorClient.java)、[`HdkElemeVendorClient.java`](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/haodanku/HdkElemeVendorClient.java)）：
  - 多平台适配齐全，域名自动路由（v2/v3）已精细治理；闪购活动 `SID` 与唯品会 `GOODS_TRACKING` 已闭环。
- **差距**：
  1. **`HdkTaobaoVendorClient.buildOrderQueryParams`（第 237 行）忽略 `request.getOrderScene()`**：写死读取 `extra_config.order_scene`（默认 `"1"`），导致同步任务遍历 `orderScene=1/2/3` 时无法真正拉取渠道单(`2`)与会员运营单(`3`)；
  2. **`HdkJdVendorClient` 订单唯一键与官方不一致**：`parseOrderQueryResponse` 用 `trade_id`/`order_id`（无 `:skuId`），而 `JdOfficialVendorClient`/`DtkJdVendorClient` 用 `orderId:skuId`，多 SKU 拆单会互相覆盖或与官方切换时产生重复订单；
  3. **`HdkJdVendorClient` / `HdkPddVendorClient` 未接入 `GOODS_TRACKING`**：商品转链降级传裸数字 `memberId`，回单被归因引擎拒收；
  4. **好单库京东作为活动容灾转链时**：`CpsRebateActivityServiceImpl`（第 536 行）把 `sidRecord.vendorCode` 改为 `haodanku` 但 `attributionType` 仍是 `SID`，而 `CpsOrderServiceImpl` 不接受 `haodanku:jd` 的 `SID` 归因，且跨供应商拉单（转链用好单库、拉单用京东官方）会因 `vendorCode` 不匹配被 `resolveTokenCandidates` 拒绝！

---

### 3.7 聚推客（Jutuike 聚合平台：`jutuike:union`）

#### 1. 归因机制（聚合自有归因层）
- **核心归因字段**：`sid`（聚推客统一自定义跟单标识，无 C 端授权，全品类通用）与 `relation_flag_name`（渠道标记）。
- **透传方式**：由聚推客内部将 `sid` 映射并透传给美团、饿了么、滴滴、高德、淘票票、瑞幸、肯德基、京东/淘宝/抖音活动等上游平台，订单回调/拉取时统一在 `/union/orders` 返回 `sid`。

#### 2. 转链方式
- **统一活动转链接口**：`GET/POST http://api.jutuike.com/union/act`（`apikey` 鉴权）；
- **核心入参**：`act_id`（来自 `/union/act_list`）、`sid`（会员不透明追踪码）、`relation_flag_name`（渠道/推广位标识）；
- **返回形态**：`short_url`、`long_h5`、`h5`、`qrcode`、`mini_path` / `we_app_info`（微信小程序路径）。

#### 3. 订单同步机制
- **统一订单接口**：`/union/orders`，入参 `start_time`、`end_time`、`query_type`、`status`、`page`、`pageSize`；
- **多品牌混排输出**：订单列表混合返回所有上游品牌，通过 `brand_id` 识别上游平台（`1,36→meituan`、`2→eleme`、`3→pdd`、`4→jd`、`14→vip`、`22→douyin`、`32→taobao`、默认 `local_life`）；
- **状态与分佣**：以聚推客侧状态 `status` 和分成金额 `jtk_share_fee` / `share_fee` / `profit` 为准（`status=4` 标为退款/失效）。

#### 4. 会员返利落地方案
- 适合承接 **非直连的长尾本地生活与活动聚合**（吃喝玩乐、电影票、打车、快递、咖啡茶饮等）；
- 流程：活动广场点击聚推客活动 → 签发 15 位 `SID` 写入 `cps_transfer_record` → 调 `/union/act` 传入 `sid` → 定时轮询 `/union/orders` → 通过 `sid` 归因到会员 → 按 `jtk_share_fee`（实际结算金额）结算返利。

#### 5. 高频坑点
- 聚推客属于**二级分账聚合平台**，上游结算后再由聚推客结算给开发者，存在一定账期延迟和抽佣比例波动；
- 同一个美团/饿了么活动如果同时配置了聚推客和官方直连，切忌混用或把聚推客订单当作官方订单对账；
- 聚推客接口默认 HTTP 网关（建议生产确认是否支持 HTTPS `[待核验]`）。

#### 6. AgenticCPS 当前实现现状 vs 差距（Gap Analysis）
- **现状**（[`JutuikeUnionVendorClient.java`](file:///f:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/jutuike/JutuikeUnionVendorClient.java)）：
  - 已实现活动列表拉取、活动转链、统一订单查询，且 `CpsOrderServiceImpl` 已在 `supportedSidVendor` 中放行 `jutuike` 的 `SID` 归因。
- **差距（3 处阻塞性问题）**：
  1. **无法自动触发会员返利结算（P0）**：`JutuikeUnionVendorClient.parseOrder()`（第 288–311 行）只解析了 `orderTime` 和 `payTime`，**未解析 `settleTime` 和 `receiveTime`**（聚推客原始字段如 `settle_time`/`modified_time` 未映射到 `settleTime`）；而 `CpsRebateSettleServiceImpl.isSettlementReady()` 强制要求 `order.getSettleTime() != null`，导致聚推客订单**永远无法自动结算入账**；
  2. **自动化窗口执行器平台校验冲突（P1）**：聚推客注册在 `platformCode="union"`，但 `parseOrder()` 把订单 `platformCode` 改写为 `brand_id` 对应的 `meituan`/`eleme`/`local_life` 等，进入 `CpsOrderSyncWindowExecutor`（第 56 行 `window.getPlatformCode().equals(order.getPlatformCode())`）会直接抛出 `PLATFORM_MISMATCH` 异常；
  3. **活动 `platformCode` 与回单 `brand_id` 不一致风险（P1）**：转链时 `CpsTransferRecordDO` 存入的是 `activity.getPlatformCode()`（基于 `cate_name` 关键词猜出来的），若与回单 `brand_id` 映射结果不一致（如 `local_life` vs `meituan`），`resolveTokenCandidates` 会因平台不匹配拒绝归因！建议聚推客 `SID` 匹配以 `vendorCode='jutuike'` + `attributionToken` 为主，或统一将活动与订单的归属平台映射标准化。

---

## 四、统一“多平台会员归因 + 订单同步 + 返利结算”系统设计建议

### 4.1 核心问题结论：如何结合会员同步订单与返利？

> **标准范式：全量按平台/场景拉单 + 双轨可信归因映射 + 结算/冻结/冲正统一资产账本。**

绝对不要尝试“遍历全库会员逐个调联盟接口拉单”（联盟既不提供该接口，也会瞬间打爆 QPS 限流）。正确架构是：

1. **淘宝系（强备案轨）**：`memberId ↔ externalId(备案桥) ↔ specialId / relationId ↔ 专属 PID` 持久化在 `cps_adzone`，转链带专属 PID + `specialId`/`relationId`，拉单按 `orderScene=1/2/3` 全量拉回后查 `cps_adzone` 反推 `memberId`。
2. **京东 / 抖音(百应+穿山甲) / 美团 / 淘宝闪购 / 拼多多 / 唯品会 / 聚推客（无摩擦动态追踪轨）**：转链时由后端可信登录上下文（JWT / MCP `ToolContext`）签发 **14~15 位随机不透明 Token**（纯 `[a-zA-Z0-9]`，天然兼容所有平台最短字符与正则要求），写入 `cps_transfer_record`（绑定 `tenant_id`、`member_id`、`platform_code`、`vendor_code`、`attribution_token`、`expire_time`），再注入各平台对应自定义参数（`subUnionId` / `external_info` / `sid` / `custom_parameters` / `statParam`）。拉单全量拉回后按 `exact-binding-v2` 精确匹配 `cps_transfer_record` 反推 `memberId`。
3. **无归因 / 冲突 / 弱归因兜底轨**：绝不信任裸数字 `externalId`，绝不做“商品+时间猜测归因”。缺失可信绑定或存在多会员证据冲突的订单，只落库进入待归因/冲突隔离池，支持后台审核或会员凭订单号自助申领（审核通过前绝不产生任何返利资产）。

### 4.2 端到端数据流与资金安全闭环（Mermaid）

```mermaid
flowchart TD
    U["C端会员 / MCP可信ToolContext"] -->|"1. 发起商品或活动转链"| L["转链路由层<br/>CpsGoodsService / CpsRebateActivityService"]
    L -->|"淘宝系"| TB["查 cps_adzone 会员/渠道专属记录<br/>取 专属PID + specialId/relationId"]
    L -->|"京东/抖音/美团/闪购/PDD/唯品会/聚推客"| TK["签发14位不透明追踪Token<br/>落 cps_transfer_record (30天有效期)"]
    TB --> V["平台适配器 / 聚合供应商转链"]
    TK --> V
    V -->|"返回短链/口令/小程序/DeepLink"| U

    U -->|"2. 电商平台下单/付款/收货/退款"| P["各电商联盟 / 聚合平台"]

    JOB["自动化调度 CpsOrderAutomationJob<br/>(平台锁 + 窗口租约 + 限流预约)"] -->|"3. 分窗/分场景全量拉单 + 独立售后流"| P
    P -->|"CpsOrderPageResult (PAGE/CURSOR)"| EXEC["CpsOrderSyncWindowExecutor<br/>单页同事务落库 + 推进游标"]
    EXEC --> ORD["CpsOrderServiceImpl.saveOrUpdateOrder<br/>(时钟防回退 + 同钟冲突隔离 + 状态机保护)"]

    ORD -->|"4. exact-binding-v2 多源交叉归因"| ATTR{"精确绑定核验<br/>specialId / relationId / Token / 专属PID"}
    ATTR -->|"唯一命中且无冲突"| BOUND["绑定 memberId<br/>写 cps_order_attribution_log (BOUND)<br/>回填转链闭环"]
    ATTR -->|"未命中 / 裸数字 / 多会员冲突"| ISO["保持未归因或隔离(CONFLICT)<br/>绝不入账，仅对账/人工申领复核"]

    BOUND -->|"5. 满足 SETTLED + settleTime 且无隔离标记"| SET["CpsRebateSettleService<br/>六级返利规则 / 多级分账"]
    SET -->|"唯一资产写入口 CpsRebateAssetService"| FRZ["创建 ORDER_REBATE 冻结<br/>写不可变资产流水 (单位:分)"]
    FRZ -->|"到期自动解冻"| AVAIL["优先偿还 cps_rebate_debt 欠款<br/>余款进入 available_balance"]

    ORD -->|"6. 售中/售后退款或部分退佣"| REF["CpsOrderRefundSyncService<br/>(CUMULATIVE / CASE 差额重算)"]
    REF -->|"未解冻取消冻结 / 已解冻扣余额 / 不足记欠款"| AVAIL
```

### 4.3 核心统一数据模型现状与增强建议

`AgenticCPS` 当前已具备非常扎实的核心表体系（Schema `v2.1.15`），建议保持既有表结构并按以下职责对齐统一边界：

| 核心表 | 职责定位 | 关键唯一/索引与安全约束 |
| :--- | :--- | :--- |
| `cps_adzone` | 推广位与淘宝私域关系主表 | 存 `platform_code`、`adzone_id`、`adzone_type(general/channel/member)`、`relation_id(本地memberId)`、`external_special_id`、`external_relation_id`；淘宝会员专属位强校验 `mm_x_x_x` + 纯数字 `specialId` |
| `cps_transfer_record` | 可信转链追踪令牌主表 | 统一收口 `GOODS_TRACKING` 与 `SID` 两种追踪记录（建议统一 `attribution_token` 规范为 14 位 `[a-z0-9]`，同时兼容美团/CSJ/好单库/聚推客所有长度与字符集限制），绑定 `tenant_id`、`member_id`、`platform_code`、`vendor_code`、`expire_time` |
| `cps_order` | 全平台标准订单明细主表 | 强唯一键 `(tenant_id, platform_code, platform_order_id)`（京东用 `orderId:skuId`，美团用子券 `itemOrderId`，淘宝用子单 `trade_id`）；保留 `vendor_code`、`platform_update_time`、`status_version`、`attribution_status`、`refund_status`、`sync_review_reason` |
| `cps_order_attribution_log` | 不可变归因与申领审计日志 | 记录每次 `AUTO`/`MANUAL`/`CLAIM`/`REBIND` 结果（`BOUND`/`CONFLICT`/`REJECTED`/`UNATTRIBUTED`）、`rule_version`、`idempotency_key` |
| `cps_order_refund_event` | 独立售后/退款事件账本 | 支持 `CUMULATIVE`（累计退佣）与 `CASE`（独立售后单）两种事件模式，按事件指纹幂等防重放、按差额触发资金冲正 |
| `cps_order_sync_policy` / `batch` / `window` | 多平台自动化同步调度层 | 每平台/供应商独立限流、窗口切片、租约 CAS、游标历史防死循环、重试退避与 DEAD 死信队列 |
| `cps_rebate_record` / `account` / `freeze` / `debt` / 不可变流水 | 唯一资金账本（`CpsRebateAssetService`） | 整数分记账、幂等键防双写、冻结到期先还欠款再入 `available`、退款先撤冻结再扣可用再记欠款；AI 对话层严禁任何资产写操作 |

---

## 五、AgenticCPS 分阶段补齐路线图（基于本次代码审计）

| 优先级 | 编号 | 状态 | 具体问题与证据位置 | 修复动作与落地说明 |
| :---: | :---: | :---: | :--- | :--- |
| **P0** | GAP-01 | **已修复** | **活动转链 `SID` 与订单自动归因断链**：`CpsRebateActivityServiceImpl` 为美团/京东/穿山甲/滴滴写 `attribution_type='SID'`，原 `CpsOrderServiceImpl.resolveByAttributionToken()` 仅放行 `jutuike` 和 `(haodanku\|official):eleme` | 已在 `CpsOrderServiceImpl.isSupportedSidAttribution()` 统一放行所有 `GOODS_TRACKING` 支持平台及 `official:didi` 的活动 `SID` 归因（继续严格拒绝淘宝 `SID`）；已补齐 `CpsOrderClaimServiceImpl.resolveEvidence()` 对 `GOODS_TRACKING` 及全平台可信 `SID` 的自动核验 |
| **P0** | GAP-02 | **已修复** | **聚推客订单缺 `settleTime` 导致永不自动结算 & 自动化窗口平台校验冲突**：原 `JutuikeUnionVendorClient.parseOrder` 未映射结算时间，且 `union` 窗口拒绝 `brand_id` 子平台订单 | 已在 `JutuikeUnionVendorClient.parseOrder` 补齐 `receiveTime`、`platformUpdateTime`、`settleTime`（优先取显式结算时间字段，`status=3` 时回退 `modified_time`/`update_time`）；已在 `CpsOrderSyncWindowExecutor.isAllowedOrderPlatform` 放行 `union:jutuike` 的子品牌平台映射；已在 `CpsTransferRecordMapper` 与 `CpsOrderServiceImpl` 增加 `selectValidJutuikeSidCandidates` 跨分类回退匹配 |
| **P0** | GAP-03 | **已修复** | **好单库淘宝订单忽略 `orderScene` 入参**：原 `HdkTaobaoVendorClient.buildOrderQueryParams` 固定读 `extra_config.order_scene` 默认 `"1"` | 已改为优先读取 `request.getOrderScene()`，仅为空时回退 `extra_config.order_scene` / `"1"`，并在 `queryOrderPage` 中将 `orderScene` 与 `vendorCode` 回填到订单 DTO |
| **P1** | GAP-04 | **已修复** | **多组商品转链未纳入 `GOODS_TRACKING` & 大淘客京东/拼多多归因缺口**：原 `official:douyin`、`haodanku:jd`、`dataoke:jd`、`dataoke:pdd`、`haodanku:pdd` 降级发裸 `memberId`；`DtkJdVendorClient` 漏读 `subUnionId` | 1) 已将上述 5 组纳入 `CpsPromotionAttributionService.supports()`；2) `DtkJdVendorClient` 已支持 `extraConfig.unionId` / `authKey` 拆分、转链传 `positionId` 与 `subUnionId`（含 `externalId` 兜底）、拉单解析 `subUnionId` 到 `externalId`；3) `DtkPddVendorClient` 与 `HdkPddVendorClient` 已支持解包 `customParameters` JSON 中的 `uid` 令牌，且 `DtkPddVendorClient` 已标准化拼多多原生状态与收货/结算时间 |
| **P1** | GAP-05 | **待外部权限** | **淘宝联盟官方权限与私域备案自动化**：`TaobaoOfficialVendorClient` 缺万能转链/订单/退款权限（当前 AppKey 实测报 `code=11`） | 需先向淘宝联盟工单申请开通 `taobao.tbk.dg.general.link.convert`、`taobao.tbk.order.details.get`、`taobao.tbk.order.refund.get` 权限包（不可绕过权限强改能力声明）；获批后再补齐官方客户端与 `taobao.tbk.sc.publisher.info.save/get` 私域备案自动闭环 |
| **P1** | GAP-06 | **已修复** | **京东好单库与官方订单主键格式不一致**：原 `HdkJdVendorClient` 用 `orderId`（无 `:skuId`），而 `JdOfficialVendorClient` / `DtkJdVendorClient` 用 `orderId:skuId` | 已将 `HdkJdVendorClient.parseOrderQueryResponse` 统一为 `orderId:skuId` 行级唯一键并回填 `vendorCode`，与京东官方及大淘客对齐 |
| **P2** | GAP-07 | 待处理 | **`DouyinOfficialVendorClient.toYuan` 金额启发式转换风险 & `PddOfficialVendorClient` 骨架实现** | 将 `DouyinOfficialVendorClient` 金额解析改为严格按官方接口单位（分→元），补齐 `receiveTime`/`platformUpdateTime`/`queryType`；按需补齐 `PddOfficialVendorClient` 真实 HTTP 签名与解析 |
| **P2** | GAP-08 | 待处理 | **大淘客活动转链误将 `SID` 传给淘宝 `unionId` 并回报 `MEMBER_TRACKED`** | 修正 `CpsRebateActivityServiceImpl.generateDtkActivityLink`：淘宝活动仅当命中会员 `specialId` 或渠道 `relationId` 时才回报 `ATTRIBUTION_MEMBER_TRACKED`，避免误导前端与用户预期 |

---

## 六、政策变动与待核验清单（反幻觉约束）

以下外部平台规则会随联盟政策、账号等级或 API 版本动态调整，在正式上线或大促放量前必须对照最新开放平台文档或使用真实账号沙箱/实单验证：

1. `[待核验]` **淘宝联盟官方权限包与准入门槛**：`taobao.tbk.dg.general.link.convert`（含链接/口令邀约子权限及指定券 KA 限制）、`taobao.tbk.order.details.get`（1/2/3 场景是否需分别申请）、`taobao.tbk.order.refund.get` 在当前账号体系下的现行权限包 ID、申请条件及是否强制月 GMV 门槛，以官方工单回复为准。
2. `[待核验]` **淘宝 `special_id` 透出覆盖率与大促窗口限制**：当前淘宝对百亿补贴、淘金币、直播间、比价/非营销商品库订单的 `special_id` 透出策略，以及大促期间 `order.details.get` 单次时间跨度是否仍限制在 20 分钟以内。
3. `[待核验]` **京东 `subUnionId` 格式/长度上限与跨店归因口径**：京东联盟最新版本对 `subUnionId` 允许的最大字符数、特殊字符限制、社交媒体 PID 走 `bysubunionid.get` 与 `common.get` 的佣金差异，以及真实多 SKU 拆单/部分退货订单行响应结构。
4. `[待核验]` **抖音百应官方与穿山甲 CSJ 归因有效期与直播间规则**：通过 `external_info` 转链进入单品页/直播间/商城频道后，跨店购买或切换主播直播间时的跟单归因口径、实单 `after_sales_status` 枚举全集以及退佣金额字段（`ads_real_commission` 在部分退款后的变化规律）。
5. `[待核验]` **美团联盟 Webhook 推送协议与多业务线退款字段**：美团开放平台是否对当前媒体账号开放订单状态 Webhook 实时推送、推送验签方式，以及闪购/到店/酒旅多子券部分退单时 `refundFee` vs `refundProfit` 的实际返回样本。
6. `[待核验]` **聚推客 `/union/orders` 结算时间字段与 HTTPS 支持**：需实测聚推客订单接口在“已结算”状态下的真实 JSON 返回字段（确认结算时间戳字段名及状态码枚举），以补齐 `settleTime` 映射并确认网关是否支持全链路 HTTPS。
7. `[待核验]` **拼多多官方/聚合渠道 `custom_parameters` 与比价订单规则**：拼多多多多进宝比价订单（`price_compare_status`）、免单/百亿补贴降佣、以及大淘客/好单库对拼多多 `order_status` 原始枚举值的精确映射。
8. `[待核验]` **真实非空交易样本端到端验收**：当前京东官方、穿山甲、美团官方只读探针均返回 0 条样本，正式放量前需对每个主通道完成至少 1 笔真实闭环压测（转链 → 支付 → 收货 → 结算冻结 → 到期解冻 / 部分退款冲正）。
