# 淘宝联盟 & 淘宝闪购官方 API 全量梳理、系统赋能方案与权限申请矩阵

> **整理日期**：2026-11-26（Asia/Shanghai）  
> **调研基准**：基于淘宝开放平台官方在线文档（入口 `https://open.taobao.com/api.htm?docId=24518&docType=2` 及全站检索、权限指南 `docId=118970/118971/118972/118973`、FAQ `help?docId=5983/5529`），并结合 `AgenticCPS` 当前代码实现（`TaobaoOfficialVendorClient`、`ElemeOfficialVendorClient`、`CpsOrderRefundSyncService`）与最新账号权限诊断记录（[官方 API 连通性与权限缺口核查](diagnostics/2026-11-25-taobao-api-connectivity-audit.md)、[淘宝联盟官方 API 接入说明](taobao-official-api-integration.md)）整理。

---

## 一、入口文档解析与三大业务体系边界

### 1. 入口接口 `docId=24518` 详情
- **API 名称**：`taobao.tbk.item.info.get`（淘宝客-公用-淘宝客商品详情查询(简版)）
- **所属权限组**：`淘宝客【公用】物料信息查询`（开放平台免费 API，**不需用户授权**）
- **适用应用类型**：`联盟通用应用`、`联盟合作网站`、`联盟合作APP`、`联盟支付宝小程序专用`、`联盟应用标签测试`
- **核心能力**：单次支持批量查询最多 **40 个**商品基础信息；支持按 `biz_scene_id` 区分业务场景：
  - `1` = 动态 ID 转链场景（基础）
  - `2` = 消费者比价场景（需对应比价场景权限）
  - `3` = 商品库导购场景（需 `manage_item_pub_id` 商品库服务账户权限）
  - `promotion_type`（1=自购省 / 2=推广赚，代理模式专属）
- **本系统状态**：当前账号已拥有该权限包（ID `16189`），且实测 `taobao.tbk.item.info.get` 与新版 `taobao.tbk.item.info.upgrade.get` 均可正常返回数据，但 [TaobaoOfficialVendorClient.java](../backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/taobao/TaobaoOfficialVendorClient.java) 尚未封装独立的商品详情能力入口。

### 2. 必须区分的三条业务线（避免接错体系）

淘宝开放平台官方 FAQ（`help?docId=5983` / `5529`）明确将“淘宝闪购”拆为**两条完全独立**的开放体系，加上传统的淘宝联盟，共三条线：

| 业务线 | API 命名空间 | 所属开放后台 / 应用类型 | 与 AgenticCPS 匹配度 |
| --- | --- | --- | --- |
| **1. 淘宝联盟（电商 CPS）** | `taobao.tbk.*`（及海外 `taobao.ovs.tbk.*`） | 淘宝联盟开放平台 `aff-open.taobao.com`（`联盟通用应用`/`合作网站`/`合作APP`） | **核心主线**（淘宝/天猫商品搜索、转链、淘口令、活动、订单/退款、私域归因） |
| **2. 淘宝闪购联盟（本地生活/外卖/即时零售 CPS）** | `alibaba.alsc.union.*`、`alibaba.alsc.groupbuy.*` | 淘宝闪购服务商平台 `open.shop.ele.me/home`（`淘宝闪购联盟平台`） | **核心主线**（由原饿了么/本地联盟升级而来，对应本系统 `eleme` 平台适配器） |
| **3. 天猫闪购 / 淘宝小时达（商家 ERP / 履约 / 门店）** | `taobao.shangou.*`、`alibaba.xsd.*`、`taobao.xsd.*`、`taobao.inventory.shopinv.*`、`alibaba.alihealth.shangou.*` | `天猫闪购-直营/经销-门店ERP/商家自研/云打印机`（全部需商家 OAuth 授权） | **非 CPS 返利体系**（面向门店发货、库存、骑手、折扣配置，不建议接入 AgenticCPS） |

---

## 二、淘宝联盟（`taobao.tbk.*`）官方 API 全量整理

> 淘宝开放平台 `淘宝客API` 侧边栏共展示 **42 个现役接口**，全站搜索 `tbk` 还可检出部分核心高权限接口（如万能转链、推广者全量订单/退款）及历史/垂直渠道接口。下文按业务域完整归类，并对照当前账号（已拥有 20 个权限包）与项目实现状态。

### 2.1 商品选品、搜索与详情

| API 名称 | 中文名称 | docId | 权限组 / 授权 | 当前账号 & 系统现状 |
| --- | --- | --- | --- | --- |
| `taobao.tbk.dg.material.optional.upgrade` | 推广者-物料搜索升级版 | 64759 | `淘宝客【推广者】商品物料获取` / 免授权 | **已有权限(27939)**；**已接入** `TaobaoOfficialVendorClient` |
| `taobao.tbk.dg.material.recommend` | 推广者-物料精选升级版 | 62201 | `淘宝客【推广者】商品物料获取` / 免授权 | **已有权限(27939/16518)且实测通过**；未封装进官方客户端 |
| `taobao.tbk.optimus.tou.material.ids.get` | 物料 ID 列表查询 | 64333 | `淘宝客【推广者】商品物料获取` / 免授权 | **已有权限且实测返回 13 个物料ID**；未接入选品主题自动同步 |
| `taobao.tbk.dg.optimus.promotion` | 推广者-权益物料精选 | 52700 | `淘宝客【推广者】物料精选` / 免授权 | **已有权限(16518)**；未接入（可用于权益/补贴选品） |
| `taobao.tbk.item.info.get` | 公用-商品详情查询(简版) | 24518 | `淘宝客【公用】物料信息查询` / 免授权 | **已有权限(16189)且实测通过**；未封装详情入口 |
| `taobao.tbk.item.info.upgrade.get` | 公用-商品详情查询(升级版) | - | `淘宝客【公用】物料信息查询` / 免授权 | **已有权限且实测通过**；字段更全（含券/佣金结构），优先封装 |
| `taobao.tbk.shop.get` | 推广者-店铺搜索 | 24521 | 淘宝客店铺查询 / 免授权 | 未接入；可用于“按店铺找返利/品牌馆” |
| `taobao.tbk.coupon.get` | 公用-阿里妈妈推广券详情查询 | 31106 | 推广券查询 / 免授权 | 未接入；可用于返利工具箱校验券面额、剩余量与有效期 |
| `taobao.tbk.shop.recommend.get` | 公用-店铺关联推荐 | 24522 | 权限包 `16292` | **官方已标“下线勿用”**，切勿申请或接入 |

### 2.2 推广转链、口令与官方活动

| API 名称 | 中文名称 | docId | 权限组 / 授权 | 当前账号 & 系统现状 |
| --- | --- | --- | --- | --- |
| `taobao.tbk.dg.general.link.convert` | **推广者-万能转链** | 65409 | **高权限/需定向申请** / 免 OAuth | **实测 `code=11` 缺权限**；链接/口令输入需邀约，指定券有 KA 限制；**P0 核心缺口** |
| `taobao.tbk.activity.info.get` | 推广者-官方活动转链 | 48340 | `淘宝客【推广者】官方活动转链` / 免授权 | **已有权限(18294)**；已接入会场拉取，尚缺带归因转链验收 |
| `taobao.tbk.tpwd.create` | 公用-淘口令生成 | 31127 | `淘宝客【公用】淘口令生成` / 免授权 | **已有权限(11655)且实测通过**；仅包装已有链接，不能替代转链归因 |
| `taobao.tbk.spread.get` | 公用-长链转短链 | 27832 | `淘宝客【公用】长链转短链` / 免授权 | 自助可申请；支持 `uland/s.click/ai/temai` 转短链，适合分享/社群 |
| `taobao.tbk.shop.share.convert` | 店铺三方分成链接转换 | 24524 | 三方分成 API（**邀约制**） | 高门槛邀约（平台 DAU≥50万），一般自营返利无需接入 |

### 2.3 营销激励（淘礼金、超级红包、拉新与 CPA）

| API 名称 | 中文名称 | docId | 权限组 / 授权 | 当前账号 & 系统现状 |
| --- | --- | --- | --- | --- |
| `taobao.tbk.dg.vegas.tlj.create` | 推广者-淘礼金创建 | 40173 | `淘宝客【推广者】淘礼金营销` / 免授权 | **已有 API 权限包(15029)**（业务发放资格独立审核）；当前系统仅生成运营计划 |
| `taobao.tbk.dg.vegas.tlj.stop` | 推广者-淘礼金暂停发放 | 58713 | `淘宝客【推广者】淘礼金营销` / 免授权 | 未接入；配合 `tlj.create` 做预算熔断与止损 |
| `taobao.tbk.dg.vegas.tlj.report` | 推广者-淘礼金效果数据(近150天) | 58736 | `淘宝客【推广者】淘礼金营销` / 免授权 | 未接入；用于回收淘礼金领取/核销 ROI 数据 |
| `taobao.tbk.dg.vegas.tlj.list.report` | 推广者-淘礼金明细报表 | - | `淘宝客【推广者】淘礼金营销` / 免授权 | 未接入；明细对账与发放审计 |
| `taobao.tbk.dg.vegas.send.report` | 推广者-查询红包发放个数 | 47593 | 推广者红包查询 / 免授权 | 未接入；大促红包转化统计 |
| `taobao.tbk.dg.vegas.send.status` | 推广者-红包领取状态查询 | 52958 | `淘宝客【推广者】红包判定` / **需签 `hangye_laxin` 协议** | 未接入；用于大促红包任务判定 |
| `taobao.tbk.dg.rta.sr.issue.match` | 推广者-超级红包媒体直发状态查询 | 73588 | `淘宝客【推广者】超级红包媒体直发状态查询` / 免授权 | 未接入；超级红包直发投放匹配 |
| `taobao.tbk.dg.newuser.order.get` | 推广者-新用户订单明细查询 | 33892 | `淘宝客【推广者】新用户订单及数据查询` / 免授权 | **已有权限(16188)**；仅用于拉新活动，不能代替常规订单 |
| `taobao.tbk.dg.newuser.order.sum` | 推广者-拉新活动汇总 | 36836 | `淘宝客【推广者】新用户订单及数据查询` / 免授权 | **已有权限(16188)**；拉新活动看板统计 |
| `taobao.tbk.dg.cpa.activity.detail` | 推广者-CPA 活动执行明细 | 56312 | `淘宝客【推广者】CPA活动数据` / 免授权 | 未接入；可丰富系统 CPX/CPA 任务结算闭环 |
| `taobao.tbk.dg.cpa.activity.report` | 推广者-CPA 活动报表查询 | 58111 | **试运行媒体专用** / 免授权 | 定向开放，普通媒体不可直接调 |

### 2.4 订单、退款维权与风控处罚

| API 名称 | 中文名称 | docId | 权限组 / 授权 | 当前账号 & 系统现状 |
| --- | --- | --- | --- | --- |
| `taobao.tbk.order.details.get` | **推广者-所有订单查询** | 43328 | **高权限/需定向申请** / 免 OAuth | **实测 `code=11` 缺权限**（场景 1/2/3 均被拒）；**P0 核心缺口** |
| `taobao.tbk.order.refund.get` | **推广者-全量维权退款订单查询** | 65180 | **高权限/需定向申请** / 免 OAuth | **实测 `code=11` 缺权限**；对接 [CpsOrderRefundSyncService.java](../backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/refund/CpsOrderRefundSyncService.java) 必需 |
| `taobao.tbk.relation.refund` | 渠道/会员售后退款订单查询 | 40121 | **高权限/需定向申请** / 免 OAuth | **实测 `code=11` 缺权限**；如全量退款覆盖则不必重复申请 |
| `taobao.tbk.dg.punish.order.get` | 推广者-处罚订单查询 | 42050 | `淘宝客【推广者】处罚订单查询`（**无自助申请类型**） | 需额外申请；防止违规/作弊订单误发返利造成资损 |
| `taobao.tbk.dg.tpwd.report.get` | 推广者-淘口令回流数据查询 | 56693 | `淘宝客【推广者】淘口令回流数据`（**仅限`联盟合作网站`**） | 未接入；追踪淘口令真实打开/回流转化 |
| `taobao.tbk.dg.tpwd.risk.report` | 推广者-淘口令预警及拦截查询 | 59692 | 淘口令风控 | 未接入；提前识别被限流或风控拦截的口令 |

### 2.5 私域用户管理（会员归因 / 渠道分销）

| API 名称 | 中文名称 | docId | 权限组 / 授权 | 当前账号 & 系统现状 |
| --- | --- | --- | --- | --- |
| `taobao.tbk.sc.publisher.info.save` | 公用-私域用户备案 | 37988 | `淘宝客【公用】私域用户管理` / **必须用户授权(OAuth)** | **已有权限(14474)**；未配置 OAuth 流程。可实现 `relation_id`/`special_id` 真实绑定 |
| `taobao.tbk.sc.publisher.info.get` | 公用-私域用户备案信息查询 | 37989 | `淘宝客【公用】私域用户管理` / **必须用户授权(OAuth)** | **已有权限(14474)**；可用于校验会员是否已完成官方备案 |
| `taobao.tbk.sc.invitecode.get` | 公用-私域用户邀请码生成 | 38046 | `淘宝客【公用】私域用户管理` / **必须用户授权(OAuth)** | **已有权限(14474)**；生成渠道/会员运营邀请码 |

### 2.6 服务商代理（`taobao.tbk.sc.*`）、垂直生态与海外联盟

- **服务商代理接口（12 个现役 `sc.*`）**：`sc.adzone.create`(34751)、`sc.order.details.get`(43755)、`sc.relation.refund`(43874)、`sc.punish.order.get`(41942)、`sc.material.optional.upgrade`(64758)、`sc.material.recommend`(62191)、`sc.optimus.promotion`(52701)、`sc.activity.info.get`(48417)、`sc.relation.record`(53880)、`sc.membergroup.optional`(63718)、`sc.vegas.send.report`(47590)、`sc.rta.sr.issue.match`(73589)。
  - **统一限制**：官方文档中 `可获得/可申请此API权限组的应用类型` **全部为空**（仅定向开放给官方合作服务商/工具商），且除 `membergroup.optional` 外均**必须用户 OAuth 授权**。**不能拿 `sc.*` 绕过 `dg.*` 推广者权限。**
- **垂直/特定合作接口（无自助申请入口）**：`taobao.tbk.cart.coupon.expire.user.query`（54059，百川购物车催付）、`taobao.tbk.seed.kox.write`（70090，内容种草达人数据供应商）、`alibaba.eletk.settles.sum.get`（47309，旧版饿了么淘客结算汇总）。
- **海外-淘宝客 API（11 个 `taobao.ovs.tbk.*`）**：权限组 `海外联盟基础版`，仅面向 `海外联盟网站`，用于出海 CPS 业务（商品搜索/推荐/详情/转链/口令/订单/结算/收藏夹）。

---

## 三、淘宝闪购（`alibaba.alsc.union.*` 等）官方 API 全量整理

> 淘宝闪购联盟承载了原饿了么/阿里本地生活联盟的外卖、超市便利、零售、猫超小时达、卡券与闪拼团购 CPS 业务。在 `AgenticCPS` 中由 [ElemeOfficialVendorClient.java](../backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/eleme/ElemeOfficialVendorClient.java) 对接。

### 3.1 淘宝闪购联盟广告 API（基础推广位 & 全链路订单）
> 权限组：`淘宝闪购联盟业务包` | 应用类型：`淘宝闪购联盟平台`

| API 名称 | 中文名称 | docId | 授权 / 限制 | 当前系统现状 |
| --- | --- | --- | --- | --- |
| `alibaba.alsc.union.media.zone.add` | 媒体推广位创建 | 58768 | 可选授权；超 10 万推广位需提前报备 | 未接入；可支持后台一键创建/管理闪购 PID |
| `alibaba.alsc.union.media.zone.get` | 媒体推广位查询 | 59276 | 免授权 | 未接入；可用于平台接入工作台自动同步推广位 |
| `alibaba.alsc.union.kbcpx.positive.order.get` | 媒体推广订单明细报表查询 | 59449 | 免授权（限流 100 QPM） | **已接入**（`order_channel=taobao_shangou`，提取 `sid` 归因） |
| `alibaba.alsc.union.kbcpx.refund.order.get` | 媒体推广用户维权订单数据报表 | 59450 | 免授权 | **仅定义了常量，未实现调用与同步**；应尽快对接退款同步引擎 |
| `alibaba.alsc.union.kbcpx.punish.order.get` | 媒体推广用户反作弊订单数据报表 | 59451 | 免授权 | **仅定义了常量，未实现调用与同步**；用于反作弊扣佣风控 |
| `alibaba.alsc.union.kb.item.promotion.share.create` | 媒体创建商品推广链接 | 59620 | 免授权 | 未接入；本地生活口碑/闪购商品转链 |
| `alibaba.alsc.union.eleme.media.report.chaoqiangshou.detail.query` | 淘宝闪购超抢手卡券订单明细 | 73961 | 免授权 | 未接入；若推广“超抢手”卡券需接入对账 |
| `alibaba.alsc.union.eleme.word.data.get` | 口令实时数据查询接口 | 71354 | **官方标注：未开放** | 不可调用 |

### 3.2 淘宝闪购联盟-单店推广 API（餐饮/零售/猫超选品、转链、佣金与诊断）
> 权限组：`淘宝闪购联盟业务包` | 应用类型：`淘宝闪购联盟平台` | 全部免 OAuth 授权

| API 名称 | 中文名称 | docId | 特殊限制 | 当前系统现状 & 可赋能方向 |
| --- | --- | --- | --- | --- |
| `alibaba.alsc.union.eleme.promotion.officialactivity.get` | 推广官方活动查询 | 60449 | 标准可用 | **已接入**（支持活动转链、小程序路径与口令） |
| `alibaba.alsc.union.eleme.promotion.storepromotion.query` | 单店推广店铺列表 | 60447 | 标准可用 | **已接入**（作为 `eleme` 选品搜索入口） |
| `alibaba.alsc.union.eleme.promotion.storepromotion.get` | 单店推广单店铺查询 | 60448 | 标准可用 | **已接入**（单店转链） |
| `alibaba.alsc.union.eleme.promotion.storepromotion.batch.get` | **单店推广批量店铺查询** | 69539 | 标准可用 | **未接入**；批量刷新选品池门店状态/佣金，大幅减少 API 次数 |
| `alibaba.alsc.union.eleme.promotion.itempromotion.query` | **单品推广列表（餐饮）** | 67502 | `sid` 传参**需联系运营申请** | **未接入**；可从“仅推门店”升级为“推爆款外卖单品/套餐” |
| `alibaba.alsc.union.eleme.promotion.itempromotion.get` | **单品推广详情（餐饮）** | 67503 | 同上 | **未接入**；餐饮爆品详情与一键转链 |
| `alibaba.alsc.union.eleme.promotion.maochao.itempromotion.query` | **淘宝闪购联盟单品列表（猫超）** | 75310 | 标准可用 | **未接入**；新增**天猫超市小时达/闪购单品**选品池，极大丰富日用百货场景 |
| `alibaba.alsc.union.eleme.promotion.maochao.itempromotion.get` | **淘宝闪购联盟单品详情（猫超）** | 75309 | 标准可用 | **未接入**；猫超闪购单品详情与推广链接 |
| `alibaba.alsc.union.promotion.link.analyze` | **推广链接推广对象解析** | 66416 | 标准可用 | **未接入**；接入“返利工具箱”，用户丢入饿了么/闪购链接即可自动解析并转链 |
| `alibaba.alsc.union.commission.rate.query` | **淘宝闪购佣金比例查询** | 74474 | 标准可用 | **未接入**；实时校准展示给会员的预估返利比例 |
| `alibaba.alsc.union.commission.future.rate.query` | **淘宝闪购佣金比例查询（未来30天）** | 74182 | 标准可用 | **未接入**；后台运营提前预警下月佣金下调风险，防止返利倒挂 |
| `alibaba.alsc.union.eleme.tool.order.attrbute.check` | **饿了么归因排查工具** | 69007 | 标准可用 | **未接入**；客服/后台一键诊断“丢单/未归因”订单原因 |
| `alibaba.alsc.union.eleme.promotion.otherchannel.get` | 推广其他推广链接获取（抖音等） | 69788 | 标准可用 | **未接入**；支持生成适配抖音等多端外投的闪购推广链 |
| `alibaba.alsc.union.eleme.media.activity.coupon.send` | 媒体出资活动红包发放 | 67353 | 需媒体出资/预算配置 | **未接入**；类似淘礼金，支持运营补贴定向发外卖红包（严禁对 AI 开放写权限） |
| `alibaba.alsc.union.eleme.storepromotion.reviewbwc.*` (6个) | **饿了么评价有礼系列**（查列表/详情/锁库存/释放/绑链/诊断） | 68436-68439, 69626, 70260 | 霸王餐/返现类场景 | **未接入**；可扩展“霸王餐/评价返现”高频裂变频道 |
| `alibaba.alsc.union.eleme.promotion.officialactivity.wxscheme` | 官方活动生成微信短链 | 71022 | **【不开放调用】** | 不可调用 |
| `alibaba.alsc.union.eleme.promotion.itempromotion.store.query` | 单品推广门店列表 | 69009 | **尚未开放** | 不可调用 |

### 3.3 淘宝闪购联盟高级扩展包（均需额外定向申请）

| API 分组 | 包含接口（docId） | 权限组 | 权限开放度 | 业务价值 |
| --- | --- | --- | --- | --- |
| **闪购联盟-卡券 API**（7个） | `eleme.coupon.query`(68046)、`detail.get`(68045)、`store.query`(68044)、`order.create`(68050)、`order.pay`(68064)、`order.query`(68051)、`order.refund`(68049) | `淘宝闪购联盟商品券权限包` | **无自助申请类型（定向申请）** | 支持平台直接售卖/分销闪购代金券与商品券（涉及支付/退款闭环） |
| **闪购联盟-采购单 API**（5个） | `couponpackage.purchase.query`(68163)、`detail.get`(68166)、`ticket.create`(68164)、`ticket.get`(68162)、`ticket.refund`(68165) | `淘宝闪购联盟券包采购权限包` | **无自助申请类型（定向申请）** | 批量采购优惠券包用于会员权益/积分兑换/Token 生态福利 |
| **闪购联盟-闪拼**（2个） | `alibaba.alsc.groupbuy.order.query`(74760)、`refund.order.query`(74765) | `闪拼` | **无自助申请类型（定向申请）** | 淘宝闪购拼团/到店团购 CPS 订单与退款对账 |
| **淘宝闪购 GEO**（6个） | `alibaba.alsc.geo.knowledge.query`(75440) / `publish.records.submit`(75442) / `review.articles.submit`(75443) / `simulation.mentions.submit`(75444) / `review.video.submit`(75848) / `publish.video.submit`(75849) | `淘宝闪购-商业化-GEO` | 仅限 `淘宝闪购-GEO` 专用应用 | 面向 AI 搜索生成式优化（GEO）内容投放合作，非传统返利链路 |
| **闪购联盟-商品 API**（4个） | `supply.outer.item.publish/edit/state.update/share` (70934-70936, 70950) | `淘宝闪购联盟业务包` | **全部标注：未开放** | 不可调用 |

### 3.4 附：天猫闪购 / 淘宝小时达商家侧 API（不纳入 CPS 返利）
以下类目均为商家门店 ERP / 履约接口（**全部需商家 OAuth 授权**），列出以防混淆：
- `淘宝闪购-营销API`（6个，`alibaba.xsd.activity.store.discount.*`）：门店折扣创建/编辑/删除/查询。
- `淘宝小时达履约`（25个，`taobao.xsd.*`、`alibaba.xsd.logistics.*`、`taobao.shangou.open.*`、`tmall.nr.fn.trace.query`）：骑手调度、物流回调、履约范围、自提柜。
- `店铺API(小时达门店)`（8个，`alibaba.xsd.store.*`）及商品（`alibaba.xsd.item.*`）。
- 闪购订单/解密/库存/阿里健康（`taobao.shangou.trades.sold.get`、`refund.list`、`oaid.decrypt`、`inventory.shopinv.*`、`alihealth.shangou.*`），其中 `taobao.shangou.oaid.decrypt` 仅限直营门店 ERP/直营商家自研。

---

## 四、可以如何丰富 `AgenticCPS` 系统功能？（分阶段落地建议）

结合项目现有的**商品广场、选品主题池、活动中心、返利工具箱、订单/退款同步引擎、AIoT 场景推荐与 MCP 工具层**，推荐按以下 3 个阶段推进：

### 阶段一：零额外权限阻塞——立即可编码上线（利用现有权限包）

1. **淘宝官方“选品主题库”自动化补全**（已有权限包 `27939` / `16518`）
   - 接入 `taobao.tbk.optimus.tou.material.ids.get` + `taobao.tbk.dg.material.recommend` + `taobao.tbk.dg.optimus.promotion`。
   - 赋能模块：`CpsSelectionThemeService`（自动拉取官方热销榜、大促促销物料池与高额补贴权益商品）及商品广场榜单页，减少对大淘客/好单库聚合商的依赖。
2. **淘宝官方商品详情 + 券校验 + 口令/短链工具补齐**（已有权限包 `16189` / `11655` + 自助 `27832`）
   - 在 `TaobaoOfficialVendorClient` 中封装 `taobao.tbk.item.info.upgrade.get`（商品详情页、比价详情补全）、`taobao.tbk.coupon.get`（优惠券有效性校验）、`taobao.tbk.tpwd.create`（淘口令生成）和 `taobao.tbk.spread.get`（长链转短链）。
3. **淘宝闪购逆向退款 + 反作弊订单闭环**（已在 `淘宝闪购联盟业务包` 内）
   - [ElemeOfficialVendorClient.java](../backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/eleme/ElemeOfficialVendorClient.java) 已声明 `API_ORDER_REFUND_GET` 和 `API_ORDER_PUNISH_GET` 常量但未实现同步逻辑。
   - 补齐两个方法并接入 [CpsOrderRefundSyncService.java](../backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/refund/CpsOrderRefundSyncService.java)，防止外卖维权单与风控处罚单误发返利造成资金损失。
4. **淘宝闪购从“纯领券/门店”升级为“餐饮单品 + 猫超小时达 + 返利查券 + 归因排障”**
   - **猫超小时达单品导购**：接入 `maochao.itempromotion.query/get`，直接丰富“家庭日用/生鲜应急”的 **AIoT 场景采购推荐**（例如智能冰箱/家居耗材缺货时推荐 30 分钟送达的猫超闪购商品）。
   - **餐饮单品与批量刷店**：接入 `itempromotion.query/get`（注意 `sid` 需向运营申请）与 `storepromotion.batch.get`。
   - **返利工具箱支持闪购链接解析**：接入 `alibaba.alsc.union.promotion.link.analyze`，用户在工具箱粘贴外卖/闪购链接即可自动识别并转成带 `sid` 的返利链。
   - **佣金变动防倒挂预警**：定时调用 `commission.rate.query` 和 `commission.future.rate.query`，在后台展示未来 30 天佣金变化趋势。
   - **丢单自助诊断**：后台订单监控页接入 `tool.order.attrbute.check`，运营输入订单号一键定位未归因原因。
   - **推广位管理自动化**：接入 `media.zone.add/get`，在平台接入工作台直接拉取和创建闪购 PID。

### 阶段二：P0 核心交易闭环（需先通过官方工单申请权限）

1. **补齐淘宝官方交易闭环**：申请开通 `taobao.tbk.dg.general.link.convert`（万能转链）、`taobao.tbk.order.details.get`（常规订单）和 `taobao.tbk.order.refund.get`（全量维权退款），在 `TaobaoOfficialVendorClient` 中实现 `PROMOTION_LINK` 和 `ORDER_QUERY` 及退款对账，彻底摆脱淘宝主链路对第三方聚合商的强依赖。
2. **私域用户官方备案闭环**：已有权限包 `14474`，补齐前端/APP 淘宝 OAuth 授权回调后接入 `sc.publisher.info.save/get` + `sc.invitecode.get`，让系统会员真正获得官方认证的 `relation_id` / `special_id`，彻底符合本项目的归因安全红线。

### 阶段三：P1/P2 高阶运营变现与风控增强

1. **官方补贴与裂变玩法**：
   - 淘宝侧：核实淘礼金业务资格后，将现有“淘礼金运营计划”升级为真实发放/暂停熔断/150天 ROI 回收闭环（`tlj.create/stop/report/list.report`）；结合大促接入超级红包判定（`rta.sr.issue.match`、`vegas.send.status`）与 CPA 活动明细（`cpa.activity.detail`）。
   - 闪购侧：接入**评价有礼（霸王餐）**6 个接口，拓展高频本地生活返现活动；若有商务合作可申请**闪购商品券/券包采购/闪拼**权限包，打通卡券售卖与会员 Token 兑换场景。
2. **淘口令与订单风控增强**：接入 `dg.punish.order.get`（处罚订单）、`dg.tpwd.report.get`（口令回流，需合作网站类型）、`dg.tpwd.risk.report`（口令预警拦截）。

> [!CAUTION]
> **AI 会话与 MCP 安全边界提醒**：
> - **可暴露给 AI MCP 的只读/导购能力**：商品详情补全、猫超/餐饮闪购单品推荐、佣金查询、推广链接解析与带归因推广转链（`allowMutation=true` 仅限归因转链）。
> - **严禁暴露给 AI 对话/MCP 写权限的高危接口**：淘礼金发放/暂停（`tlj.create/stop`）、闪购媒体出资发红包（`activity.coupon.send`）、卡券下单支付/退款（`coupon.order.create/pay/refund`、`purchase.ticket.*`）、私域用户备案写入（`publisher.info.save`）以及任何订单/退款/处罚入账接口——以上操作必须在确定性的后台管理页或定时任务中带强鉴权与幂等保护执行。

---

## 五、需要额外申请权限的接口全景矩阵

> **重要概念区分**：淘宝开放平台 API 文档中的 **`不需用户授权`** 仅代表调用时不需要传 OAuth `session`，**绝不等于 AppKey 默认就有权调用**！接口能否调用取决于应用是否已获批对应的 **API 权限包**，以及部分高级字段是否通过了**定向邀约/KA 审核**。

### 梯队 1：核心高权限 / 定向邀约制接口（无自助申请入口，须工单或商务对接）

| 归属 | API 名称 | 缺失原因 / 官方限制说明 | 申请建议 |
| --- | --- | --- | --- |
| 淘宝联盟 | `taobao.tbk.dg.general.link.convert` | **实测 `code=11`**；无自助列表。且**链接/淘口令输入属邀约制子权限**，**指定优惠券存在 KA 限制** | **P0 必申**：在 `aff-open.taobao.com` 提交工单，明确说明商品ID/联盟链/淘宝链/口令各子能力需求 |
| 淘宝联盟 | `taobao.tbk.order.details.get` | **实测 `code=11`**；常规/渠道/会员运营订单均需对应权限包 | **P0 必申**：同工单明确申请 `order_scene=1/2/3` 权限范围 |
| 淘宝联盟 | `taobao.tbk.order.refund.get` | **实测 `code=11`**；全量维权退款订单查询 | **P0 必申**：用于官方退款自动对账 |
| 淘宝联盟 | `taobao.tbk.relation.refund` | **实测 `code=11`**；渠道/会员售后退款专用 | 按需申请，工单确认是否可由 `order.refund.get` 全覆盖 |
| 淘宝联盟 | `taobao.tbk.dg.punish.order.get` | 权限组 `淘宝客【推广者】处罚订单查询`，**无自助可申请应用类型** | **P1 建议申**：防止作弊/违规单照常发返利 |
| 淘宝联盟 | 全部 12 个 `taobao.tbk.sc.*` 服务商接口（含 `sc.order.details.get`、`sc.adzone.create`、`sc.relation.record` 等） | 全部**无自助申请类型**且多数**必须 OAuth 授权**；面向官方合作服务商/软件工具商（`docId=118973` 要求 AliCode 源码托管审计、上行门槛包、工具评分≥70/80） | 非服务商模式无需申请，勿尝试用 `sc.*` 替代 `dg.*` |
| 淘宝联盟 | 转链高级/三方分成类（如 `shop.share.convert` 等，`docId=118972`） | 官方门槛明确要求：**媒体日均有效点击≥5万且日均支付宝成交≥10万**，或 APP 下载≥100万 / DAU≥30万（且明确排除纯返利站/门户/代购）；三方分成需平台 DAU≥50万 | 达标后走商务邀约；未达标时专注 `dg` 标准媒体能力 |
| 淘宝联盟 | `cart.coupon.expire.user.query` / `seed.kox.write` / `alibaba.eletk.settles.sum.get` | 均无自助申请类型，仅面向特定合作业务（百川购物车/种草达人数据商/旧饿了么淘客） | 一般无需申请 |
| 淘宝闪购 | **卡券 API 7 个**（`eleme.coupon.*`） | 权限组 `淘宝闪购联盟商品券权限包`，**无自助申请类型** | 开展卡券直售业务时向闪购联盟运营申请 |
| 淘宝闪购 | **采购单 API 5 个**（`eleme.couponpackage.purchase.*`） | 权限组 `淘宝闪购联盟券包采购权限包`，**无自助申请类型** | 开展企业券包采购/会员福利发放时申请 |
| 淘宝闪购 | **闪拼 API 2 个**（`alsc.groupbuy.order.query` / `refund.order.query`） | 权限组 `闪拼`，**无自助申请类型** | 接入闪拼团购 CPS 时向运营申请 |

### 梯队 2：必须用户 OAuth 授权（`必须用户授权`）的接口

| 归属 | API 名称 | 说明 |
| --- | --- | --- |
| 淘宝联盟 | `taobao.tbk.sc.publisher.info.save` / `.get` / `sc.invitecode.get` | 当前账号已有权限包 `14474`，但**调用前必须先引导用户完成淘宝 OAuth 登录获取 `session`** |
| 淘宝联盟 | 除 `membergroup.optional` 外的所有 `taobao.tbk.sc.*` | 需被代理淘宝客 OAuth 授权 |
| 淘宝闪购 | `alibaba.alsc.union.media.zone.add` | 文档标为**可选用户授权**（媒体自用时免授权，代管模式需授权） |
| 闪购/小时达 ERP | 全部 `alibaba.xsd.*` / `taobao.xsd.*` / `taobao.shangou.*`（39+ 接口） | 全部必须商家 OAuth 授权（非 CPS 业务） |

### 梯队 3：存在特定应用类型、附加协议、字段或配额前置条件的接口

| API 名称 | 附加前置条件 / 隐性门槛 |
| --- | --- |
| `taobao.tbk.dg.tpwd.report.get` | 权限组仅面向 **`联盟合作网站`** 应用类型开放，非合作网站标签无法自助获取 |
| `taobao.tbk.dg.vegas.send.status` | 除权限包外，官方文档明确要求接入前**必须签署 `hangye_laxin` 协议** |
| `taobao.tbk.dg.vegas.tlj.create` | 当前账号已有 API 权限包（15029），但**淘礼金业务发放资格需独立在联盟后台开通/充值** |
| `taobao.tbk.dg.cpa.activity.report` | 官方限定 **试运行媒体专用** |
| `taobao.tbk.item.info.get` | `biz_scene_id=2`（比价）和 `3`（商品库导购）需额外开通对应场景/商品库服务账户权限 |
| `alibaba.alsc.union.eleme.promotion.itempromotion.query` / `.get` | 接口在标准 `淘宝闪购联盟业务包` 内，但入参 **`sid`（会员归因）明确注明需联系运营申请开通** |
| `alibaba.alsc.union.media.zone.add` | 创建推广位数量 **超过 10 万个** 时需提前联系运营报备 |
| `taobao.ovs.tbk.*`（11个） | 必须创建 **`海外联盟网站`** 类型应用并开通 `海外联盟基础版` |
| `alibaba.alsc.geo.*`（6个） | 必须使用专用应用类型 **`淘宝闪购-GEO`** |
| `taobao.shangou.oaid.decrypt` | 仅限 **`天猫闪购-直营-门店ERP`** 与 **`天猫闪购-直营-商家自研`** 两种直营应用类型 |

### 梯队 4：官方自助可申请（标准联盟应用直接申请）

- **淘宝联盟**（需先完成淘宝客注册、支付宝绑定及媒体备案，创建 `联盟通用应用`/`联盟合作网站`/`联盟合作APP`/`联盟支付宝小程序专用`）：
  - 当前账号**已获批**的关键包：`27939` 商品物料获取、`16516` 物料搜索、`16518` 物料精选、`11655` 淘口令生成、`16189` 物料信息查询、`18294` 官方活动转链、`14474` 私域用户管理、`15029` 淘礼金营销、`16188` 新用户订单及数据查询。
  - 若需新增可先在后台核对是否可自助开通：`淘宝客【公用】长链转短链` (`spread.get`)、`淘宝客【推广者】CPA活动数据` (`cpa.activity.detail`)、`淘宝客【推广者】超级红包媒体直发状态查询` (`rta.sr.issue.match`)、`淘宝客【推广者】红包判定` (`vegas.send.status` + 签协议)。
- **淘宝闪购联盟**：
  - 在淘宝闪购服务商平台（`open.shop.ele.me/home`）入驻为 **`淘宝闪购联盟平台`** 应用，申请 **`淘宝闪购联盟业务包`** 即可覆盖上述 3.1 与 3.2 中所有已开放的广告与单店/单品/猫超/佣金/归因排查接口。

### 梯队 5：已下线或官方标注「未开放调用」（严禁误申请）

- **淘宝联盟**：
  - 权限包 `16292`（`taobao.tbk.shop.recommend.get` 店铺关联推荐）——后台明确标注 **【下线勿用】**
  - 旧版接口：`taobao.tbk.dg.material.optional`、`taobao.tbk.dg.optimus.material`、`taobao.tbk.uatm.favorites.get`（均已由新版替代或返回失效）
  - 文档页已下线（404）：`taobao.tbk.contract.order.get`(58402)、`taobao.tbk.sc.vegas.tlj.create`(40172)
- **淘宝闪购联盟（共 7 个明确不可调用）**：
  - `alibaba.alsc.union.eleme.word.data.get` (71354) —— **未开放**
  - `alibaba.alsc.union.eleme.promotion.officialactivity.wxscheme` (71022) —— **【不开放调用】**
  - `alibaba.alsc.union.eleme.promotion.itempromotion.store.query` (69009) —— **尚未开放**
  - `alibaba.alsc.union.supply.outer.item.publish` / `.edit` / `.state.update` / `.share` (70934-70936, 70950) —— **全部未开放**

---

## 六、官方申请与对接入口汇总

| 业务线 | 官方管理与申请入口 | 关键注意点 |
| --- | --- | --- |
| **淘宝联盟** | 应用后台：`https://aff-open.taobao.com/developer/index.htm#/index`<br>工单入口：`https://aff-open.taobao.com/#!/answer?id=1`<br>新手/门槛指南：`open.taobao.com` `docId=118970/118971/118972/118973` | 申请列表里没有万能转链/订单/退款时，按“**平台业务 / 基建类API / 数据类API**”分工单提交准确 API 名称与真实 `request_id`（已有 11/25 实测 `request_id` 见 [诊断报告](diagnostics/2026-11-25-taobao-api-connectivity-audit.md)），严禁在工单中泄露 AppSecret |
| **淘宝闪购联盟** | 服务商平台：`https://open.shop.ele.me/home`<br>官方 FAQ 提及对接钉钉群：`29600013403` / `74895028977` | 确认当前 `eleme` 凭证所属应用已开通 `淘宝闪购联盟业务包`；如需餐饮单品 `sid` 归因、卡券/券包/闪拼权限包，需联系闪购联盟运营定向开通 |
