# CPS 全平台会员归因、订单同步与返利闭环审计

核查日期：2026-11-27（Asia/Shanghai）。工作区：F:\ai\AgenticCPS；Git HEAD：42a141e2；源码证据包括审计期间工作区出现的未提交修改。本文是只读审计与改造方案，不是上线验收报告。

## 1. 总体结论

**当前不能宣布任何一个“平台 × 供应商 × 联盟账户 × 场景”已经通过本轮完整真实业务闭环验收。项目已具备相当完整的订单、可信归因和资产领域服务，但多平台还停留在“部分接口可用、部分自动调度运行、缺少非空订单串联证据”的阶段。**

本轮重新查询了 application-local.yaml 指向的 cps 运行库，使用 START TRANSACTION READ ONLY，结束时 rollback；查询了现有租户、配置、调度、订单、转链、返利、资产流水及索引。还通过独立 Java 客户端查询上游订单/售后，不启动 Spring、不调用业务同步或资金服务。所有账户、会员、推广位和订单标识只记录配置行号、摘要或本地记录 ID。没有生成推广链接、触发任务、授权备案、提交交易/退款、调整白名单、修改业务代码/生产配置/数据库。临时探针只在系统临时目录编译；唯一交付写入是本文。

四类证据分别标记：

| 标记 | 含义 | 能证明什么 |
| --- | --- | --- |
| D | 当日读取的官方/供应商原始文档 | 对应接口公开契约；不证明本账户已授权 |
| C | 当前源码、接口模型、数据库索引 | 项目实现；不保证运行实例已加载 |
| R | 当日只读运行库和上游响应 | 指定租户/应用/时间窗的现状 |
| E | 完整既有真实订单证据链 | 必须串起上游订单、可信绑定、订单、返利与流水；本轮没有完整样本 |

主要判断：

1. **淘宝存在历史归因及返利记账证据，但不是当前供应商闭环证据。** 有 18 条未删除淘宝订单，6 条已返利；7 条未删除返利记录对应 7 条入账流水，其中 1 条关联的订单已不在未删除订单集合。订单 vendor_code、platform_order_time、attribution_status 全空，转链到订单的严格关联为 0，无法确认当时具体供应商、账户及生成链接的人。不能据此认定当前官方、好单库或大淘客均已跑通。
2. **京东官方、唯品会好单库、抖音穿山甲、美团官方已有自动策略及已完成窗口。** 这已不同于 11 月 26 日早期报告“没有覆盖四平台”的状态；本轮所见这些窗口 fetched/new/update 均为 0。本轮直接查单也均为空，尚未验证会员标记回传、非空落库、结算或退款。
3. **淘宝旧 Quartz 任务仍失败。** job 43 每 5 分钟仅查淘宝，08:30 的业务结果显示 official 查询失败；Quartz 日志 status=1 不等于订单同步成功。源码工厂已增加按 ORDER_QUERY 能力选择供应商，现场旧任务仍表现为旧链路，属于源码/运行版本可能不一致，应核验实际加载版本。
4. **当前阻断点是具体的。** 淘宝官方查单受当前出口 IP 白名单限制；会员备案查询缺 session；好单库淘宝旧 REST 查单缺 app_id；拼多多好单库有空页重复游标；滴滴只读查询发生传输异常；聚推客专用自动任务暂停且通用调度没有 union 平台适配器。
5. **准确发钱的先决条件仍未满足。** 发现 App 淘宝会员上下文丢失、活动标记与供应商查单覆盖不一致、联盟账户作用域缺失、分账与返利比例两套计算路径不一致等风险。现有锁、幂等流水、退款隔离有价值，但不能替代这些前置条件。

### 1.1 当日运行证据摘要

R1：运行库时间在 08:30—08:45 核查期间为上海时间；SELECT NOW(), UTC_TIMESTAMP() 返回相差 8 小时，time_zone=SYSTEM、system_time_zone=CST。源码和数据库可能被其他会话/实例更新，本报告是该时段快照，不是持续监控。

| 对象/只读查询范围 | 当日结果 | 解释 |
| --- | --- | --- |
| system_tenant，deleted=0 | 租户 1、121、122；121/122 的 expire_time 已过期 | CPS 配置仅在租户 1；过期租户仍有旧任务失败日志，需复核调度租户筛选 |
| cps_platform，deleted=0 | 8 个正式枚举平台；另有 union 聚合路由和禁用 audit_p1 测试配置 | union 不是电商平台；audit_p1 不纳入商业能力 |
| cps_api_vendor | 租户 1 有 17 行，含 2 行禁用 audit_p1；正式配置 15 行 | 凭证非空、status=1 不代表所有接口权限通过 |
| cps_order，deleted=0 | 18 条，全部淘宝；invalid 10、paid 2、rebate_received 6 | 其他平台没有本地非空订单证据 |
| cps_transfer_record，deleted=0 | 62 条；GOODS_TRACKING=0；带 token 的多为历史 SID | 新的 14 位商品追踪标记尚无现存记录证明曾被正式入口使用 |
| cps_order_attribution_log | 租户 1 共 100 条，全部淘宝；specialId 自动成功 34、adzone 成功 3、未归因 59，另有人工绑定 | rule_version 全空；属于旧归因证据 |
| cps_rebate_record / asset_ledger | 7 条返利；7 条 ORDER_REBATE_CREDIT，共 182 分；另有 2 条期初流水 | 只证明历史入账；不是退款、冻结或当前比例引擎验收 |
| cps_freeze_record / rebate_debt / order_refund_event / didi_callback_event | 当前未删除记录均为 0 | 冻结、解冻、欠款、部分退款和回调均无现存闭环样本 |
| 账户与流水只读聚合 | 3 个账户，available/frozen/debt 与逐账户流水汇总差异数 0 | 仅限已查集合；不能替代完整迁移预检及上游账单对账 |
| 资产策略 | tenant 1：v2_enabled=1、migration_ready=1、read_only=0 | 不是“尚未开启资产服务”；最近 ready 归档为 9 月 3 日旧记录 |
| cps_order_sync_attempt | 0 条 | 虽有表，不能宣称每次请求/重试已完整留痕 |

R2：自动调度重新核实：

| 链路 | 当前策略/实际状态 |
| --- | --- |
| 淘宝旧 job 43 | cpsOrderSyncJob；0 */5 * * * ?；hours=3、queryType=4、platformCode=taobao；Quartz WAITING，业务失败 |
| 窗口 job 44 | cpsOrderSyncBatchExecutionJob 每分钟；当前返回“派发工作”，与旧报告“仅处理 0 窗口”不同 |
| 自动生产器 | CpsOrderAutomationJob 用 @Scheduled，默认启用，每 30 秒；不能只查 infra_job 判断是否存在调度。[C-AUTOJOB] |
| 京东 official | policy enabled=1；60 秒；更新时间；60 分钟窗口、5 分钟重叠；最近成功窗口结束约 08:25 |
| 唯品会 haodanku | 300 秒；更新时间；60 分钟窗口、5 分钟重叠；成功空窗口 |
| 美团 official | 600 秒；更新时间；60 分钟窗口、5 分钟重叠；成功空窗口 |
| 抖音 csj | 30 秒；更新时间；10 分钟窗口、1 分钟重叠，分 5 类订单；有成功窗口，也有约 1.67 万个 PENDING 回扫窗口 |
| 聚推客 job 41 | cpsJutuikeOrderSyncJob；status=2，Quartz PAUSED；未发现 union 自动 policy |
| 返利/解冻 | job 45 每小时；job 46 每 10 分钟；最近成功处理数均为 0 |

R2 抽样统计：过去 24 小时被更新的窗口，京东成功 1052/DEAD 52，唯品会成功 832，美团成功 781，抖音成功 13683/PENDING 16832，均 fetched=0；队列持续运行，后续计数会变化。京东历史 DEAD 包含 1002006 及“大促日查询时间范围超过20分钟”453；后来的成功不能自动抹去这些失败窗口。另有淘宝 official 216 个 DEAD 和租户 121/122 各 270 个大淘客 DEAD。

### 1.2 并发工作区与部署版本边界


开始时 git status 只有既有未跟踪文件；结束前发现其他会话产生了20个源文件/测试文件修改，另有一份不同名称的审计文档已暂存。本审计没有产生、回退、暂存或提交这些变更。末次重新读取了相关diff，本文C证据采用当时磁盘源码；例如扩展商品追踪白名单、JD/CSJ/MT/滴滴活动SID支持、JTK跨品牌SID以及部分供应商标记解析，是工作区新增能力，不能算作已部署证据。它们并未修复本文指出的PDD空页、JTK query_type、账户作用域或App淘宝上下文问题。

初始Git状态、编译产物、正在运行的Spring类、末次磁盘源码不是同一时间切片。报告中的C/R/E特意分开；探针不验证新归因服务已在生产加载，后续发布者须以构建版本、实际加载来源及非空业务样本复核。未将其他会话的测试结果据为本轮验证。
## 2. 平台与供应商覆盖矩阵

账户列 Axx 是下面的本地配置别名，**不是经联盟后台核验的账户所有权证明**。N 表示当前没有该平台供应商配置。返利“共享”指进入现有确定性服务的可能性，仍需可信归因、实际佣金、结算条件及规则齐备。

| 平台 | 供应商/账户 | 业务场景 | 转链接口 | 绑定/跟踪字段 | 订单回传字段 | 查单范围 | 权限条件 | 同步方式 | 会员归因能力 | 返利能力 | 项目实现状态 | 真实验证状态 | 阻塞项 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 淘宝/天猫 | 官方 A01 | 商品、会场 | 商品转链未实现；会场 info.get 只导入物料 | 当前无可用转链绑定闭环 | order.details 的 special_id/relation_id 仅外部契约线索 | 联盟应用场景订单 | IP 白名单、订单权限；备案 OAuth 分开 | 无可用官方订单实现 | 当前不支持 | 未进入共享结算 | 搜索/会场导入已实现 | 查单被白名单拒绝 | 客户端明确不支持转链/查单 |
| 淘宝/天猫 | 大淘客 A02 | 商品/券/口令 | get-privilege-link；parse-content | pid、specialId、channelId；externalId 用于备案 | special_id、relation_id、adzone_id | 账户全量，场景1/2/3 | 对应联盟授权、专属 PID、会员/渠道及查单权限 | 旧定时/手动/批次 | 绑定齐备后可；App 入口有断点 | 共享，有历史资金证据但供应商不明 | 适配已实现、配置启用 | scene3 更新时间查单空成功 | App 丢绑定、跨账户查单边界 |
| 淘宝/天猫 | 大淘客 A02 | 活动会场 | /tb-service/activity-link | 代码 externalId→unionId；relationId 未由会员绑定补齐 | 没有证据证明 unionId 原样回订单 | 同上 | 活动权限独立核实 | 同上 | 当前不能认定可靠 | 不应据 MEMBER_TRACKED 放款 | 生成 SID 并宣称会员跟踪 | 无匹配订单 | unionId 语义和归因白名单断裂 |
| 淘宝/天猫 | 好单库 A03 | 自有授权商品/会场 | /ratesurl；/createConference_code | special_id/relation_id；会场仅支持 relation_id 契约 | special_id/relation_id | 旧 /rest tbk.order | tb_name、自有授权、REST app_id/sign 等 | 有代码；无自动策略 | 条件具备时部分支持 | 共享 | 配置启用但关键项缺失 | /rest 403 缺 app_id | 不可拿高佣账户接口替代旧契约 |
| 淘宝/天猫 | 好单库 N | 官方高佣账户模式 | /unify_tb_ratesurl v3.0.0 | 授权 relation_id；授权 remarks≤10字符 | relation_id、channel_code=remarks | /tb_union_order_list v3 | 新渠道授权，独立于自有淘宝号 | 未接入该组合 | 改造后可 | 需定义供应商净佣金口径 | 当前客户端仍为旧模式 | 未查此接口/无订单 | 模式、账户、字段及绑定均待接入 |
| 京东 | 官方 A04 | 商品/券/活动 | common.get / bysubunionid.get / byunionid.get | PID拆分、subUnionId | subUnionId、positionId/pid | 应用自有账户；工具商可代查 | 自有查单与代查权限分开；subUnionId 返回白名单 | 自动策略+批次 | 商品token及活动SID均有映射 | 共享，待规则统一 | 已实现启用 | type1/3 空成功 | 标记权限无非空证据；降级后查单范围 |
| 京东 | 好单库 A05 | 商品、官方活动降级 | /get_jditems_link | pid、subUnionId | sub_union_id / ext1 | 好单库官方高佣账户 | 好单库京东授权及订单权限 | 未见独立自动 policy | 商品token与活动SID条件可 | 共享 | 已配置、备用 | 更新时间空成功 | 不是官方自有订单的自动镜像 |
| 京东 | 大淘客 N | 商品/活动 | /dels/jd/kit/promotion-union-convert | unionId、positionId、subUnionId | subUnionId | 推客授权 key 范围 | 应用+推客代查 key | 仅代码 | 标记条件可 | 共享 | 有客户端，无配置 | 未验证 | 查询 type 错用 positionIndex；无账户 |
| 拼多多 | 好单库 A06 | 商品/多多进宝 | /get_pdditems_link | pid、subUnionId | channel_code/custom_parameters 解包 | 高佣账户推广订单 | 平台接口/备案/查单资格分别核实 | 未见自动 policy | 代码支持精确 token；实际回传待证 | 共享 | 启用 | 空页、min_id=0 重复 | 分页契约；订单标识字段需样本 |
| 拼多多 | 大淘客 N | 商品 | /dels/pdd/kit/goods-prom-generate | pid、customParameters JSON uid | customParameters.uid | 配置 PID/账户 | 多多进宝授权及订单权限 | 仅代码 | token 条件可 | 共享 | 无配置 | 未验证 | 查单时间类型映射及权限待核 |
| 拼多多 | 官方 N | 商品 | pdd.ddk.goods.promotion.url.generate | 当前骨架未透传 custom_parameters | 解析未实现 | increment.get 未实现 | 多多进宝应用/授权/备案 | 无 | 当前不支持 | 无 | 骨架、仅连接能力声明 | 未验证 | HTTP/解析/追踪完整缺失 |
| 抖音 | 穿山甲 A07 | 商品、活动；查商品/直播/红包/抖礼金 | /product/link；活动仍走同方法 | external_info；app_id/role_id | external_info、app_id、pid | 同一 app_id、API/SDK及订单类型 | 电商联盟协议/应用、role/secure_key、分接口权限 | 自动5场景 | 商品token及活动SID可精确映射 | 退款证据不足会隔离 | 已实现启用 | 更新查询 type1 空成功 | 转链与当前28733契约差异；售后金额缺证 |
| 抖音 | 官方 A08 | 商品/抖客 | buyin.doukeCommandParseAndShare | pid、external_info | external_info等候选 | 抖客授权账户 | 抖客/应用/OAuth及接口权限 | 无启用策略 | 商品 token 代码支持 | 共享 | 适配代码；配置禁用且无密钥 | 未验证 | 当前不是官方启用链路 |
| 美团 | 官方 A09 | 外卖/闪购/到店等需分别核实 | /get_referral_link | sid；platform/bizLine | sid、itemOrderId/orderViewId | 当前platform及业务线；账户全量 | 联盟应用/媒体/业务线/转链与订单分别授权 | 自动策略 | 商品GOODS_TRACKING、活动SID均有匹配 | 缺退佣时隔离 | 已启用 | 更新时间空成功 | 默认platform=1不能覆盖全部业务；缺真实标记订单 |
| 唯品会 | 好单库 A10 | 商品，旧转链模式另计 | /unify_vip_item_convert | channel≤14字符 | channel_code | 高佣账户订单 | 普通API应用+平台/查单权限 | 自动策略 | 14位商品token代码支持 | 共享 | 已启用，新模式已适配 | 创建/更新空成功 | 无 token 订单样本；售后细节不足 |
| 唯品会 | 官方 A11 | 商品/链接/会场 | UnionUrlV2Service.genByGoodsId/genByVIPUrl | chanTag、statParam；openId辅助 | statParam、channelTag/pid | 应用/chanTag；WithOauth独立 | appKey/secret；代授权 OAuth | 非当前供应商；无policy | 商品 token 条件可 | 独立退款流已实现 | 已配置启用、未选为主 | orderList、refundOrderList 空成功 | 未运行独立退款策略；无非空样本 |
| 淘宝闪购/饿了么 | 官方 A12 | 红包活动/单店 | officialactivity.get / storepromotion.get | PID、sid（代码截到100） | sid等候选 | kbcpx.positive.order.get，固定CPS及闪购 | 阿里本地生活媒体应用/PID、各API权限 | 未启用 | 活动 SID 有本地匹配 | 共享；逆向报表仅常量未接流 | 代码有；配置禁用、凭证空 | 无订单 | 正逆向/处罚流、时间映射及资格 |
| 淘宝闪购/饿了么 | 好单库 A13 | 红包活动 | /elm_activity_ratesurl | sid | channel_code | /elm_order_list 账户推广订单 | 好单库应用、闪购权限 | 未启用；活动可回退淘宝HDK配置 | 活动 SID 支持 | 共享 | 本平台配置禁用、空凭证；有活动 | 无订单 | “页面活动可见”不等于接入启用 |
| 滴滴 | 官方 A14 | 打车/CPA+CPS活动 | /link/generate，SDK v1.0 | promotion_id、source_id、dunion_callback | source_id、promotion_id | /order/list 按支付时间 | 联盟应用、活动/推广位、回调配置 | 拉取代码+回调；无自动policy | 活动 SID 支持；普通商品路径不支持 | 缺结算时间，尚不可保证 | 启用 | 只读查询 UncheckedIOException | 回调正文验签、终态/结算、补拉 |
| 美团 | 聚推客 A15 | 活动红包/生活服务 | /union/act | sid | sid、brand_id=1/36 | 聚推客账户活动单 | apikey/活动权限；推送需申请 | 专用任务暂停 | SID条件可；非购买者实名 | 共享 | 活动代码和配置有 | 只证统一账户空查询 | 未调度、query_type错配 |
| 闪购/饿了么 | 聚推客 A15 | 活动 | /union/act | sid | sid、brand_id=2 | 同上 | 同上 | 同上 | 同上 | 同上 | 有活动记录 | 无订单 | 同上 |
| 京东 | 聚推客 A15 | 活动 | /union/act | sid | sid、brand_id=4 | 同上 | 同上 | 同上 | 同上 | 同上 | 有活动记录 | 无订单 | 非官方/HDK查单范围 |
| 淘宝/天猫 | 聚推客 A15 | 活动 | /union/act | sid | sid、brand_id=32 | 同上 | 同上 | 同上 | 同上 | 同上 | 有活动记录 | 无订单 | 不套用淘宝 specialId 规则 |
| 拼多多/唯品会/抖音 | 聚推客 A15 | 聚合活动品牌映射 | /union/act | sid | sid，brand_id=3/14/22 | 同上 | 活动是否对当前账户开放待证 | 同上 | 仅通用解析能力 | 共享 | 品牌映射有；本轮无对应活动/订单证据 | 未验证 | 不能当成3个独立客户端已启用 |
| 其他生活服务/union | 聚推客 A15 | 电影、餐饮、酒旅、充值、出行等 | /union/act | sid、品牌/活动ID | sid、brand_id | 聚推客聚合订单 | 逐活动核实CPS/CPA权限 | 专用任务暂停 | 同SID唯一映射才可 | 不等同商品CPS结算 | local_life/union活动存在 | 未验证 | 多品牌被折叠为union，去重/状态/结算需分型 |
| 滴滴/花小猪 | 聚推客 A15外部能力 | 专用滴滴活动 | 文档有 /didi/orders | sid | sid/order_no | 聚推客滴滴账户 | 与官方滴滴独立 | 项目未接专用接口 | 当前缺专用闭环 | 当前缺 | brand_id=15尚未映射didi | 未验证 | 不得误认为官方A14覆盖 |
| 全平台 | 喵有卷/实惠猪 N | 无实际场景 | 无客户端 | 无 | 无 | 无 | 无当前授权证据 | 无 | 当前不支持 | 无 | 仅枚举和前端选项 | 未验证 | 不能从名称推导能力 |
| 快手/同程等 | 好单库 N | 文档支持的其他平台 | 文档有独立API | 平台独立字段 | 平台独立订单字段 | 各供应商账户 | 独立权限 | 项目未接 | 当前不支持 | 无 | 无枚举/客户端/配置闭环 | 未验证 | 供应商有API不等于项目已支持 |

### 2.1 账户、租户与启用清单

本地配置模型仅支持同一 tenant/platform/vendor 一个有效配置（active_unique_key 唯一约束），未建 alliance_account_id。下表 Axx 只能绑定“这条配置”，不能跨供应商证明同一联盟账户。租户 121/122 未发现正式 CPS 账户配置。

| 别名 | tenant_id / cps_api_vendor.id | 平台/供应商 | 当前状态/关键配置 |
| --- | --- | --- | --- |
| A01 | 1 / 990721010040 | taobao/official | 启用、平台主供应商；key/secret有，session无 |
| A02 | 1 / 990721010010 | taobao/dataoke | 启用；key/secret/PID有 |
| A03 | 1 / 990721010020 | taobao/haodanku | 启用；apikey有，tb_name/authToken、默认PID、REST额外配置无 |
| A04 | 1 / 990721010039 | jd/official | 主供应商；key/secret/authToken有；extra有authKey/unionId；未配jdOrderQueryMode，源码默认self |
| A05 | 1 / 990721010021 | jd/haodanku | 启用备用；apikey、authToken、PID有 |
| A06 | 1 / 990721010022 | pdd/haodanku | 启用主供应商；apikey/PID有 |
| A07 | 1 / 990721010034 | douyin/csj | 启用主供应商；appId、roleId、签名配置有 |
| A08 | 1 / 990721010035 | douyin/official | 禁用；key/secret/token空 |
| A09 | 1 / 990721010033 | meituan/official | 启用主供应商；key/secret及platform/bizLine配置有 |
| A10 | 1 / 990721010031 | vip/haodanku | 启用主供应商；apikey/PID有 |
| A11 | 1 / 990721010038 | vip/official | 启用备用；key/secret/PID有；OAuth空 |
| A12 | 1 / 990721010036 | eleme/official | 平台和配置禁用；凭证/PID空 |
| A13 | 1 / 990721010037 | eleme/haodanku | 禁用；凭证空 |
| A14 | 1 / 990721010032 | didi/official | 启用；key/secret/推广位有 |
| A15 | 1 / 990721010030 | union/jutuike | 启用；apikey有，HTTP网关；自动任务暂停 |

A01 与 A02 配置的淘宝 PID 前两段（账户/媒体段）比较不相同；这不是“已确认不同所有人”，但足以否定“默认就属于同一可互查账户”的假设。需要分别由联盟后台/PID授权清单证明归属。现存 cps_adzone 只有 1 个淘宝会员绑定，adzone_type=general、external_special_id非空、会员在同租户存在；PID及specialId形式校验通过；general标签本身并不会被当前校验器拒绝，但本轮没有联盟后台证据证明该位已备案为会员专属位，不能仅凭本地relation_type证明上游资格。[C-ADZONEVALIDATOR]

“好单客”：仓库供应商正式名为“好单库”，编码 haodanku，网关为 haodanku.com；未发现名为“好单客”的独立客户端/配置。若该用词指本项目供应商，可对应好单库；**没有证据能确认所有叫“好单客”的服务都是好单库**，不得借此合并不同公司/应用/账户。

## 3. 各接入组合详细说明与证据

### 3.1 原始文档、版本与可验证边界

均于 2026-11-27 读取；网页发布日期与核查日分开。部分 web 检索/打开失败后改用只读 HTTP 获取原始页面或页面自身使用的公开文档数据接口；没有登录或修改供应商后台。

| 编号 | 原始来源/版本 | 当日支持的结论及限制 |
| --- | --- | --- |
| D1 | [大淘客 externalId 绑定说明](https://www.dataoke.com/kfpt/open-gz.html?id=88)，页面更新2021-02-03 | externalId是备案映射输入，最终通过specialId识别；页面较旧，不能用其“人人可申请”证明2026当前准入 |
| D2 | [大淘客渠道/会员说明](https://www.dataoke.com/kfpt/open-gz.html?id=87)，页面更新2021-02-03 | 渠道关系和会员身份有别；不同合作方作用域不同，需专属PID；当前申请资格仍需账户控制台补证 |
| D3 | [京东JOS订单行API](https://joshome.jd.com/api/detail?id=16108)，1.0，modified=2026-10-21 | 自有查单与工具商key代查不同；subUnionId出参需运营白名单；下单90天、普通窗口≤1小时、页上限200 |
| D4 | [穿山甲28733原始文档](https://www.csjplatform.com/supportcenter/28733)，最近更新2026-09-11，协议version=1 | external_info≤40字母数字下划线；app/role作用域；五类订单、pay/update游标；转链输出与项目存在差异 |
| D5 | [好单库VIP查单](https://www.haodanku.com/Openapi/api_detail?id=331)，v3.0.0，2026-05-30 | channel_code；date_type支付1/结算2/创建3/更新4；min_id页码；最多100 |
| D6 | [好单库京东查单](https://www.haodanku.com/Openapi/api_detail?id=239)，v3.0.0，2024-12-18 | 官方高佣账户范围；sub_union_id、ext1；预估/实际到手佣金；不是自有京东账户全量镜像 |
| D7 | [好单库PDD查单](https://www.haodanku.com/Openapi/api_detail?id=189)，v3.0.0，2023-12-05 | channel_code、goods_sign、实际/预估佣金；订单唯一标识仍需原始样本确认 |
| D8 | [好单库闪购查单](https://www.haodanku.com/Openapi/api_detail?id=154)，v3.0.0，2023-03-11 | channel_code、order_channel、售中/售后补充状态；付款不代表参与结算 |
| D9 | [好单库自有授权转链](https://www.haodanku.com/Openapi/api_detail?id=1)，v2.0.3 | /ratesurl需要已授权tb_name/PID；外部标记不同于备案ID；不能与高佣账户模式混用 |
| D10 | [好单库会场](https://www.haodanku.com/Openapi/api_detail?id=12)，v2.0.0 | /createConference_code公开参数有relation_id，无可直接套用的special_id/SID闭环契约 |
| D11 | [好单库高佣淘宝转链](https://www.haodanku.com/Openapi/api_detail?id=342)、[授权](https://www.haodanku.com/Openapi/api_detail?id=341)、[查单](https://www.haodanku.com/Openapi/api_detail?id=346)，v3.0.0，2026-09-08 | 另一账户模式；relation_id来自授权，remarks最多10位；channel_code对应remarks；查单窗口≤3小时 |
| D12 | [聚推客活动转链](https://www.jutuike.com/doc/48)、[活动订单](https://www.jutuike.com/doc/37)，未公开版本 | sid为跟单标记；query_type=支付1/更新2/创建3；统一单仅有公共字段；推送需申请，不证明本账户已开 |
| D13 | [聚推客API说明](https://www.jutuike.com/support/13)、[电商聚合转链](https://www.jutuike.com/doc/60)、[滴滴专用订单](https://www.jutuike.com/doc/75) | apikey有效期及续期说明；不同产品接口独立；不能把专用接口视为当前代码 |
| D14 | [好单库抖音](https://www.haodanku.com/Openapi/api_detail?id=108)、[美团](https://www.haodanku.com/Openapi/api_detail?id=207) | 供应商有这些能力；项目没有对应HDK客户端，不计已接入 |

好单库动态文档通过其页面公开 GET /api_doc/document_details?id=… 读取结构化参数表、版本和更新日期。没有调用其“在线测试”转链功能。版本不由域名 v2/v3 机械推断。

淘宝官方、阿里本地生活、抖音官方、唯品会官方、美团官方、滴滴官方的完整当前权限控制台/全部私有接口文档，本轮未取得认证后的原始证据；精确名称来自源码/已安装 SDK/仓库文档，标 C，不能冒充 D。美团门户和京东联盟文章页部分只返回前端壳。后续必须在指定账户后台补取每项授权、有效期、场景规则；不采用网络二手“永久可用/免资质”等说法。

### 3.2 代码证据索引

链接为当前工作区绝对路径；行号指本次源码快照。表内方法可直接定位上述结论，测试文件存在不表示本轮执行过。

| 编号 | 文件/方法与证据 |
| --- | --- |
| C-ENUM | [平台枚举][C-ENUM] 第18行起，8个平台；[供应商枚举][C-VENDORENUM] 第20行起，7个供应商 |
| C-FACTORY | [CpsPlatformClientFactory.init / resolveOrderSyncVendorCode][C-FACTORY]：Bean注册、双维度路由、按订单能力选择 |
| C-GOODS | [CpsGoodsServiceImpl.doGeneratePromotionLink / resolvePromotionAdzone][C-GOODS]：生成token、传参、记录；显式adzone会跳过会员绑定上下文 |
| C-TOKEN | [CpsPromotionAttributionService.newToken / supports / record][C-TOKEN]：14位小写数字串、平台供应商白名单、30天快照 |
| C-APP | [AppCpsGoodsController.generateLink][C-APP]：登录会员来自requireMemberId；先解析adzone再传给服务；另写旧格式记录 |
| C-ATTR | [CpsOrderServiceImpl.resolveExactAttribution / resolveByAttributionToken][C-ATTR]：精确证据合并，冲突隔离，数字externalId不能当memberId |
| C-TRANSFER | [CpsTransferRecordMapper.selectValidAttributionTokenCandidates][C-TRANSFER]：vendor/platform/type/token/有效期匹配；JTK跨品牌单独路径 |
| C-ADZONE | [CpsAdzoneMapper.selectActiveMemberAdzoneBySpecialId等][C-ADZONE]：绑定只按租户拦截+平台+标记，无联盟账户字段 |
| C-ADZONEVALIDATOR | [CpsAdzoneAttributionValidator][C-ADZONEVALIDATOR]：专属PID/关系类型校验 |
| C-TBADAPTER | [TaobaoPlatformClientAdapter.generatePromotionLink / queryOrderPage][C-TBADAPTER]：转链降级，查单另走当前供应商 |
| C-TBOFFICIAL | [TaobaoOfficialVendorClient.generatePromotionLink / queryOrderPage][C-TBOFFICIAL]：明确抛出能力不支持 |
| C-DTKTB | [DtkTaobaoVendorClient.buildPromotionLinkParams等][C-DTKTB]：v1.3.1转链、万能解析v1.0.0、订单v1.0.0 |
| C-DTKACT | [DtkActivityVendorClient.generateActivityLink][C-DTKACT]：externalId写入unionId，不能据此推断订单会员回传 |
| C-HDKTB | [HdkTaobaoVendorClient][C-HDKTB]：旧ratesurl与REST tbk.order 3.7.12 |
| C-JD | [JdOfficialVendorClient.buildOrderQueryParams][C-JD]：self/tool及时间映射；[SDK执行分支][C-JDLINK]；[京东结算语义][C-JDSEM] |
| C-DTKJD | [DtkJdVendorClient.buildOrderQueryParams][C-DTKJD]：错误地以positionIndex给type；未按queryType构造时间语义 |
| C-HDKJD | [HdkJdVendorClient][C-HDKJD]：转链和高佣账户查单、行键及sub_union_id |
| C-PDD | [HdkPddVendorClient][C-PDD]；[大淘客PDD][C-DTKPDD]；[官方PDD骨架][C-OFFICIALPDD] |
| C-CSJ | [CsjDouyinVendorClient.buildPromotionLinkParams等][C-CSJ]：external_info、输出字段、订单金额/售后 |
| C-DY | [DouyinOfficialVendorClient][C-DY]：官方抖客适配，当前禁用 |
| C-MT | [MeituanOfficialVendorClient][C-MT]：sid、业务线、时间类型、滚动分页及商品明细键 |
| C-VIP | [VipOfficialVendorClient.queryOrderPage][C-VIP]、[refundOrderList][C-VIPREFUND]；[HdkVipVendorClient][C-HDKVIP] |
| C-ELE | [ElemeOfficialVendorClient][C-ELE]、[HdkElemeVendorClient][C-HDKELE] |
| C-DD | [DidiOfficialVendorClient][C-DD]；[DUnion SDK路径和支付时间查询][C-DDSDK] |
| C-JTK | [JutuikeUnionVendorClient][C-JTK]；[专用同步任务][C-JTKJOB] |
| C-ACT | [CpsRebateActivityServiceImpl][C-ACT]：多场景转链、15位SID、活动有效期、JD降级记录修订 |
| C-AUTOJOB | [CpsOrderAutomationJob.tick][C-AUTOJOB]：生产/派发/归因重试/补偿/日志告警 |
| C-AUTO | [CpsOrderAutomationService.produceLocked][C-AUTO]：持久规划前沿、四平台bootstrap、重叠回扫、退款流选择 |
| C-BATCH | [CpsOrderSyncBatchServiceImpl][C-BATCH]：场景分窗、优先级、虚拟线程派发、租约、每平台预算 |
| C-WORKER | [CpsOrderSyncWindowExecutor][C-WORKER]：租户传播、按页事务、限流、超时、游标校验、退避 |
| C-LOCK | [CpsOrderSyncLockService][C-LOCK]：tenant+platform Redis watchdog锁 |
| C-PAGE | [CpsOrderSyncPageServiceImpl.persistPage][C-PAGE]：行键去重、同钟快照冲突拒绝 |
| C-SETTLE | [CpsRebateSettleServiceImpl.settleOrder][C-SETTLE]：行锁、前置条件、分账优先、规则快照和幂等 |
| C-SPLIT | [CpsSplitRuleServiceImpl.matchSplitRule][C-SPLIT]、[CpsSplitCalculator][C-SPLITCALC]：无规则时内置兜底；净池分账与舍入 |
| C-ASSET | [CpsRebateAssetServiceImpl][C-ASSET]：冻结/直接入账/解冻/冲正/欠款；[累计退佣差额][C-ASSETREFUND] |
| C-REFUND | [CpsOrderRefundSyncService.apply / acceptCases][C-REFUND]：售后事件、乱序、缺金额隔离、PENDING_ORDER |
| C-CALLBACK | [DidiCallbackServiceImpl.handleOrder / processOrder][C-CALLBACK]；[验签][C-CALLBACKSIGN] |
| C-AICHAT | [CpsMcpToolConfiguration][C-MCPCONFIG]、[兑换工具实际提交][C-EXCHANGETOOL]、[AiCapabilityRuntime.invoke][C-AICHAT] |
| C-UI | [订单管理][C-UIORDER]、[同步监控][C-UIMONITOR]、[商品广场][C-UIGOODS]、[活动中心][C-UIACT]、[商城商品API][C-MALLAPI] |

### 3.3 共用身份、归因及跨账户边界

#### 可信入口

App 商品及活动入口取 CpsAppMemberContext.requireMemberId，商城商品页面先检查登录，再调用 /app-api/cps/goods/link。H5/小程序由 mall-uniapp 同一 API 发起，不能因为运行在微信就假设自动拿到了淘宝/京东购买者身份。MCP 链接工具从可信 ToolContext 获取会员，后台商品广场/返利工具属于运营入口，不能把管理员 ID 或随意选择的 memberId 当购买者。[C-APP] [C-MALLAPI]

普通商品支持的追踪组合由 CpsPromotionAttributionService.supports 明确列举：JD三供应商、VIP两供应商、抖音两供应商、美团官方、PDD两供应商。服务端生成 c 开头共14位、字母数字的随机token，落库绑定 tenant/member/platform/vendor，30天有效；不携带可被客户端改写的裸memberId。活动链生成15位大小写字母/数字/下划线SID，尝试复用同会员同平台同供应商有效记录，有效期为活动结束或30天上限。**这是本地证据有效期，不是联盟点击归因期。** 商品token仅在存在可保存URL时落库，只有口令而无URL的结果可能没有绑定快照。[C-TOKEN] [C-ACT]

入库后：[平台返回标记] → dto.externalId → 精确查询同租户转链记录，或 specialId/relationId/推广位的管理员绑定 → 同一唯一会员才 BOUND；多标记指向不同会员则 CONFLICT；纯数字externalId未经绑定被拒绝；不得按商品/时间/金额推测。追踪记录的创建/到期时间用平台下单时间判断，晚到订单不应仅因“今天token已到期”被误拒；缺平台下单时间仍无法用token归因。[C-ATTR] [C-TRANSFER]

#### 存在的断点

- App 商品入口先 resolvePromotionAdzoneId，再将已解析的非空adzoneId传入 generatePromotionLink。服务内看到显式adzone即返回 (id,null)，所以即使原先有会员专属位，也丢失 external_special_id/relation上下文。淘宝 specialId/orderScene 由此不会自动补齐；普通平台的14位token不受同样影响；本轮现存淘宝绑定的PID/specialId格式均通过校验，专属资格仍需后台补证。代码可直接推出此路径，未进行真实转链测试。[C-APP] [C-GOODS]
- 活动JD、穿山甲、美团生成的是SID；归因侧先查GOODS_TRACKING，再经isSupportedSidAttribution中的supports分支接受这些组合的SID，类型链实际已经接上。JD官方活动降级还会把记录vendor修订为HDK，这是已有防护；但现有自动policy只查官方账户，仍未证明能收到该HDK高佣账户订单。页面MEMBER_TRACKED只表示本地已登记，仍需上游回传和有效期等证据。[C-ACT] [C-ATTR]
- 大淘客淘宝活动把SID放 unionId；本地淘宝dataoke也不在SID支持白名单。当前没有字段证据证明该unionId会原样回到订单 external_id；不得宣称“已经精准返”。[C-DTKACT]
- goods token未绑定明确的联盟账户版本、凭证版本、推广位所有权证明；specialId/relationId绑定表也没有账户作用域。租户隔离已存在，但同租户更换联盟账户后相同标记仍可能命中旧绑定。不能把“有tenant_id”当成账户层安全已齐全。[C-ADZONE] [C-TOKEN]

#### A分享给B时归谁

JD subUnionId、穿山甲 external_info、美团sid、VIP statParam、HDK channel_code、JTK sid，是本应用注入的渠道/跟踪标记；它们通常证明“从哪条推广上下文产生”，**不能直接证明实际购买者是A**。若A生成并分享给B，现有本地token映射会指向A；多级分账还把这个member当作 SELF/出单人。因此产品应明确“推广者收益”和“购买者自购返利”两种场景。若要求返给B，必须由B登录并重新生成其专属链接，或平台返回并验证B的购买者备案身份；不能从A的token推断B。

淘宝specialId是备案会员，relationId是渠道关系，PID是推广位；三者身份层次不同。多个平台账号可属于同会员，但需要逐账户独立绑定。多人共用推广位只能确认推广账户/位；只有确属单一会员的专属位才可走当前adzone归因。历史补绑定可以让本地待处理订单重试，但不能倒推改变上游历史点击归因，也不能自动认领任何用户提交的订单号。

短链、口令、App、小程序路径是不同载体。公开文档声明携带跟踪字段，不等于每种分享/换商品/购物车/跨端购买都经过实测。多次点击覆盖、跨设备、换商品、活动跳转、延迟回传、字段截断/脱敏与各平台点击有效期，本轮均无完整原始规则和订单样本，统一列为待验证，不使用行业经验代替验收。

### 3.4 淘宝/天猫逐组合

**官方 A01。** 网关 https://eco.taobao.com/router/rest，TOP系统版本2.0。当前客户端支持商品搜索及官方会场数据导入，包含 taobao.tbk.activity.info.get；generatePromotionLink/queryOrderPage明确拒绝，不实现官方订单适配。官方平台存在能力与本项目已实现不同。[C-TBOFFICIAL]

08:39:36 以A01执行只读 taobao.tbk.order.details.get，scene=3、query_type=4、08:14:36—08:34:36、page1/20：HTTP200但业务code11、isv.permission-ip-whitelist-limit，request_id=15rt84t12f5tj。当前IP不在白名单；本轮不改白名单。该限制遮住后续权限检查，不能重用旧报告断言“当前仅缺订单权限包”。同刻 taobao.tbk.sc.publisher.info.get 只读查询返回code26，要求session，request_id=16kligmspbo8a。没有OAuth，无法证明会员/渠道备案读取权限。订单/转链/会员/售后需分别留证。

购买链：登录会员 → 官方商品/会场搜索 → **断点：无官方转链** → 无官方订单解析 → 无当前官方返利闭环。活动资料导入不会建立会员关系。

**大淘客 A02。** https://openapi.dataoke.com/api。商品ID使用 /tb-service/get-privilege-link v1.3.1；输入pid、specialId或channelId等；originalContent存在则实际走 /tb-service/parse-content v1.0.0，输出短长链和口令。万能解析构造器没有透传externalId，不能认为两条转链路径备案能力完全一致。查单 /tb-service/get-order-details v1.0.0，queryType/startTime/endTime/pageSize/pageNo/orderScene，positionIndex续页；返回trade_id/trade_parent_id、special_id、relation_id、adzone_id等。[C-DTKTB]

会员链：登录上下文 → 按会员绑定取专属PID及specialId → 转链 → 上游会员订单special_id → cps_adzone同租户精确映射 → cps_order → 真实已结算佣金 → 资产服务。新会员externalId需要备案后建立specialId映射，不是随便传memberId即完成；未发现覆盖完整备案回调/查询的闭环服务。渠道场景同理，且当前自动匹配只把relation_type=member的关系认作会员，不把所有推广渠道当购买者。

R3：A02 scene3、queryType4，07:36:09—08:36:09、page1/20，code0/msg ok、0条、hasMore=false，requestId=9a32903f9f0d0f0a544d6692ced0ab57。本轮未把scene1/2的旧成功报告当成当前分场景权限证据。转链接口本轮未调用。

**好单库 A03。** 自有授权模式 /ratesurl（D9，v2.0.3），需要已授权tb_name及对应PID，可传special_id/relation_id；当前代码没传external_id，tb_name配置也为空。会场 /createConference_code只按其relation_id契约分析，不套用商品specialId字段。当前查单为 https://v3.api.haodanku.com/rest，method=tbk.order、v默认3.7.12、app_id/sign/date/tb_name、order_scene/query_type/position_index；这是一套单独的REST认证要求。[C-HDKTB]

R3：07:36:09—08:36:09，旧REST scene3更新时间，业务403“缺失必要参数:app_id”。已有apikey无法替代这些参数。商品转链 → 自有淘宝号订单 → specialId精确绑定在条件具备时可实现；当前配置和App断点未闭合。

**好单库官方高佣新模式。** D11明确使用另一组接口：授权 /unify_tb_relation_auth 的 remarks最多10位，返回relation_id；转链 /unify_tb_ratesurl；查单 /tb_union_order_list，channel_code=remarks。当前实现不是这一模式；不能直接把A03的14/15位token塞入remarks，也不能沿用“自有淘宝PID订单都可查”的范围。改造需新增明确模式、可信授权state/回调校验、账户范围、remarks映射和相应适配测试，不是只换URL。

**跨供应商结论。** 自有淘宝联盟账户相同、授权范围及PID/订单场景一致，才可能由其他工具查询同一上游订单；供应商高佣托管账户订单不必属于本应用的官方账户。当前A01/A02 PID账户/媒体段不同，A03授权资料缺失，不能宣称互查。TaobaoPlatformClientAdapter在转链失败后换HDK/DTK，但查单不会自动同时覆盖实际转链来源。应记录实际供应商/账户/场景，而非仅记录用户最初选项。[C-TBADAPTER]

### 3.5 京东逐组合

**官方 A04。** 网关 https://api.jd.com/routerjson，JOS API 1.0。promotionMode=common/social/tool分别实际调用 common.get、bysubunionid.get、byunionid.get。PID支持 unionId_siteId_positionId，token放subUnionId。订单 jd.union.open.order.row.query，统一创建1→type1、更新4→type3；支付2/结算3明确拒绝。自有查询默认self不传业务key；tool模式必须extra.authKey。authToken不是推客代查key。[C-JD] [C-JDLINK]

D3还明确：**即使订单接口能查，subUnionId出参仍需要联系运营开白名单。** 格式为字母数字下划线、最多80字符，14位token形式兼容但权限是否已开未证。不能拿自有查单成功替代此权限。按应用/推客账户拉取后在本地映射，不是按项目memberId查单。

R3（08:35左右）：queryType1和4均返回queryResult.code200/success、0条、无下一页。请求号分别 o_06ae2ce1_mwy924mm_69972789、o_06559d3c_mwy924vs_69976921。不再沿用旧“1002006证明自有订单没授权”的结论。历史453大促窗口限制需单独补偿。

链：会员登录 → 服务端14位token及GOODS_TRACKING → subUnionId → 订单行回传subUnionId → 同租户同vendor token记录 → orderId:skuId订单行 → validCode/payMonth确认结算 → 共享资产服务。**活动链使用SID，归因侧已支持；若降级HDK账户，当前官方查单不保证看得见。**

订单唯一键：当前实现以 orderId:skuId，对齐本项目DTK/HDK归一化，保留父单。原文档还有官方id（订单行唯一标识）；同订单同SKU能否存在多行、拆单及奖励订单跨流碰撞，需要非空样本确认，不能忽视官方id直接认为100%无损。[C-JD] [C-PAGE]

**好单库 A05。** 转链 https://v2.api.haodanku.com/get_jditems_link（代码对该旧转链接口保留v2域名）；输入商品链接/ID、pid、subUnionId；高佣账户查单 /unify_jd_order_list v3.0.0，秒时间戳、date_type、min_id/back；出参sub_union_id、ext1。R3更新查询返回code200“暂无数据”、0条、hasMore=false。商品token与京东活动SID都在归因支持范围；降级后订单查询账户覆盖仍待补。HDK该接口的结算佣金为供应商扣费后到手金额，不能和官方actualFee直接混合为同一计佣口径。（D6）

**大淘客 N。** 转链 /dels/jd/kit/promotion-union-convert 1.0.0；查单 /dels/jd/order/get-official-order-list 1.0.0。代码请求type来自positionIndex，未根据queryType映射；查单key从authKey/orderKey/authToken回退，和官方新版self契约不同。没有当前配置和上游样本，不应直接开启。[C-DTKJD]

### 3.6 拼多多逐组合

**好单库 A06。** /get_pdditems_link使用goodsSign/PID/subUnionId，/unify_pdd_order_list v3.0.0按账户全量拉取。代码从channel_code/custom_parameters等候选解包uid；D7当前公开字段主要是channel_code，**不能把其他供应商的custom_parameters规则当成此接口保证**。goodSign是商品身份，不是会员身份。[C-PDD]

R3：更新4、07:36:07—08:36:07，code0“暂无数据”，data=[]、min_id="0"。当前客户端却 hasMore=true/CURSOR；第二页仍0条且相同游标。这不是正常完成；旧任务可EMPTY_HAS_MORE失败，新worker会重复游标失败。没有自动policy，不能直接启用后赌空页语义。D7参数min_id描述为页码，需按该版本单独实现终页逻辑。

D7当前文档返回表缺少明确子单ID说明，而代码尝试trade_id/order_sn/order_id。必须用既有原始真实单证明稳定唯一键、明细粒度、channel_code以及下单时间，否则不能只靠父单号归并结算。

**大淘客 N。** goods-prom-generate把token编码为customParameters={"uid":token}，查单get-order-list解析customParameters.uid；输入PID、商品sign、输出推广链接，代码具备字段链但无配置/权限/订单证据。时间类型和分页接口实际契约仍需当前原始文档复核。[C-DTKPDD]

**官方 N。** 仅骨架：搜索/转链/查单解析和HTTP都待实现，没透传custom_parameters，能力声明只继承连接测试。官方方法名存在不代表可以查单。[C-OFFICIALPDD]

链：登录 → 服务端token → 对应供应商实际支持的自定义字段 → 上游订单原样回传 → 精确映射 → 稳定订单行及实际佣金 → 结算。当前HDK断在分页及真实标记样本，DTK断在配置和合同验证，官方断在实现。

### 3.7 抖音逐组合

**穿山甲 A07。** D4协议HTTPS POST，version默认"1"，app_id/role/secure_key有账户作用域；timestamp允许误差规则由上游定义。订单 /order/search：size≤50、cursor初始"0"、直到空串结束；time_type pay/update；order_type1商品、2直播、3活动、4超级红包、5抖礼金；仅API模式与SDK模式范围不同。D4描述单窗≤90天、支付时间近1年，项目采用更小10分钟窗口，不是官方只允许10分钟。

上游external_info原样作为扩展字段回单；订单费用单位分；estimated_commission为预估、ads_real_commission为实际。当前代码已按分转元并把售后不完整信息隔离。R3只重新查询order_type=1、time_type=update，返回code0、orders=[]；五场景运行窗口虽存在，不能声称五类非空单均验证。

**转链契约差异是实际缺口。** D4当前/product/link主参数为product_url及product_ext，输出dy_deeplink/dy_zlink/dy_sharelink/dy_password；代码优先写product_id/material_id，未完整请求share_type，并主要从deep_link/schema/open_url取App链接。活动还复用/product/link，而D4活动聚合页有/aggregate/h5。没有在本轮真实生成链接，故不认定线上转链一定失败，但应先按原始契约锁定测试后再声称支持所有载体。[C-CSJ]

链：登录 → GOODS_TRACKING token → external_info → 同app订单external_info → 唯一绑定 → 结算；活动SID本地匹配已支持，活动转链接口和真实回传仍待验证。售后仅有after_sales_status/flow_point而无可靠累计退佣时，应该进入REVIEW_REQUIRED，不能把“产生退款”直接等同整单全额扣回。

**官方 A08。** https://openapi-fxg.jinritemai.com，代码采用v=2，默认路径buyin.kolMaterialsProductsSearch、buyin.doukeCommandParseAndShare、buyin.doukeOrderList。需要抖客应用及相应OAuth/接口权限，和CSJ应用权限分开。配置禁用且key/token空；当前官方文档和权限未取得完整证据，暂不启用。[C-DY]

### 3.8 美团逐组合

**官方 A09。** 当前配置网关 https://media.meituan.com/cps_open/common/api/v1，/get_referral_link、/query_order、/query_coupon；原始媒体后台权限资料未获，参数细节以C/R标注。转链可输入text、actId或productViewSign，sid用token；输出referralLinkMap长链/短链/App/小程序路径/口令候选，是否全部获权未验证。[C-MT]

查单使用platform、businessLine、tradeType、searchType=2、scrollId、epoch秒，统一支付2→queryTimeType1、更新4→2，其余明确拒绝。订单明细优先itemOrderId/orderViewId，缺稳定明细ID报错，避免父单覆盖多商品。R3更新查询code0/成功、dataList=[]、无后续页；未验证scrollId有数据场景。

链：登录 → 商品token→sid → 订单sid → GOODS_TRACKING映射 → 实际佣金与平台结算时间 → 资产服务。活动SID有精确匹配路径，但尚无真实回传订单。platform默认1不能证明到店platform2也覆盖；配置bizLine（转链）与businessLine（查单）不是同字段，必须逐业务线核对。缺真实退佣额时不能自动部分冲正。

**聚推客 A15。** 见3.11。**好单库美团**仅D14外部能力，无HdkMeituan客户端/配置；与官方A09不互相代表权限或订单范围。

### 3.9 唯品会逐组合

**好单库 A10。** 默认新转链模式/unify_vip_item_convert的goods_id/channel，代码校验channel不超过14位，因此14位商品token可兼容；遗留vip_goods_link类路径另属旧模式，不能保证透传。订单/vip_union_order_list（D5），date_type创建3/支付1/结算2/更新4，当前客户端已经做统一时间映射；空列表时即使有递增min_id也结束，旧VIP空页缺陷不再列为现存缺陷。[C-HDKVIP]

R3创建/更新查询均200/success、list=[]、hasMore=false。没有channel_code非空订单；自动policy有效不等于字段闭环通过。

**官方 A11。** https://vop.vipapis.com/，V2服务UnionUrlV2Service、UnionOrderV2Service。genByGoodsId/genByVIPUrl及WithOauth变体使用chanTag/statParam；openId不代表本地已验证购买者身份。订单statParam→token，当前代码用orderSn:goodsId[:sizeId]分行，已修复旧“同orderSn覆盖多商品”的问题；更新时间1/4的映射也已经修复，不沿用历史报告。[C-VIP]

独立退款流支持refundOrderList/refundOrderListWithOauth，searchType0/1/2及searchTime毫秒，按afterSaleSn+商品规格映射。R3订单更新查询返回空；08:41:54 独立退款searchType1、07:36:53—08:36:53，SDK成功、0条，clientRequestId=e3977b3e-b73d-421b-a7c0-86bb92591357。这证明指定账户售后接口可调用，不证明真实退佣解析/冲正成功。A11虽启用但非主供应商，当前不存在其policy/退款窗口；A10不能自动获得A11售后数据。

链：登录 → 14位token→statParam → 订单字段 → 同vendor绑定 → 订单明细 → 真实结算佣金 → 资产；独立售后→事件→累计退佣差额。缺口为真实单、规则、对应账户退款调度。

### 3.10 闪购/饿了么与滴滴

**闪购官方 A12。** TOP网关2.0；alibaba.alsc.union.eleme.promotion.officialactivity.get（红包）、storepromotion.query/get（店铺）、alibaba.alsc.union.kbcpx.positive.order.get（正向）。code将sid截到100；本轮只确认代码行为，未确认上游正式长度承诺。order_channel固定taobao_shangou、biz_unit固定CPS；旧饿了么其他渠道/CPA不能据此宣称覆盖。日期类型注释为支付1/创建2，而当前代码直接传统一queryType，至少1/2需要专门核验。refund.order.get、punish.order.get只是常量，未发现接入统一退款流的实现。[C-ELE]

**闪购好单库 A13。** /elm_activity_ratesurl→sid，/elm_order_list v3.0.0→channel_code，秒时间戳+min_id/back；D8需联合官方与供应商settled_status、order_item_status，售中/售后“付款但不结算”不能发钱。现有代码有活动SID持久化和匹配，平台/配置均禁用。活动生成在缺配置时允许取淘宝好单库配置，导致“闪购禁用但活动仍可能走共享apikey”的控制边界需整合；本轮未调用验证。[C-HDKELE] [C-ACT]

链：会员登录 → 活动SID登记 → 红包/店铺推广 → channel_code或sid回单 → 唯一SID映射 → 平台实际可结算佣金 → 资产；当前断在凭证、权限、调度及正逆向真实证据。

**滴滴官方 A14。** SDK网关 https://union.didi.cn/openapi/v1.0，/link/generate输入activity_id/promotion_id/source_id，dunion_callback附带source_id；H5链接由活动服务登记SID。拉取/order/list实际上只支持pay_start_time/pay_end_time，page≤100、size≤100；适配器忽略queryType，不能把配置4称作更新时间同步。若启用必须明确支付时间补拉、历史回扫与回调组合。[C-DD] [C-DDSDK]

R3只读SDK查询发生UncheckedIOException，未获得可靠业务响应码/请求编号；不能诊断为“账号无权限”，应补充脱敏HTTP/协议元数据后定位。现有无滴滴订单、无回调事件，不能用1条历史转链记录证明闭环。

回调路径 /openapi/cps/didi/callback/order、/reward：按App-Key唯一匹配租户配置，拒绝跨租户多个活动配置；5分钟timestamp校验和业务事件幂等已实现。但当前签名校验只签App-Key和Timestamp，未将rawBody纳入，处理后直接信任order/member标记/佣金字段；缺少可验证的正文完整性保障或权威接口回读。**这是代码级P0风险，未进行任何线上攻击/伪造回调。** 同订单相同status/refundTime但佣金修改，事件key可能相同而被跳过；toOrder回调只映射paid/invalid，拉取未补齐settleTime，自动入账终态条件仍断。[C-CALLBACK] [C-CALLBACKSIGN]

### 3.11 聚推客、其他平台及仅枚举供应商

A15为“供应商聚合账户”，不是第九个电商平台。活动列表/union/act_list、转链/union/act、查单/union/orders，当前生产配置是http://api.jutuike.com；apikey会进入请求参数，需确认HTTPS支持后迁移，不能凭现有明文通道宣称安全。文档未公开版本。（D12/D13）

字段链：可信会员 →15位SID及tenant/member/vendor记录 → /union/act.sid → /union/orders.sid → brand_id选平台 → 本地SID精确映射；唯一候选才可。relation_flag_name只当渠道/辅助字段，不能无条件当购买者。跨品牌检索本地SID存在专门路径，多个匹配时隔离。[C-JTK] [C-ATTR]

当前源码将品牌1/36→meituan、2→eleme、3→pdd、4→jd、14→vip、22→douyin、32→taobao，其余→union；**文档brand15是滴滴/花小猪，但代码未映射didi**。union下还混入电影、餐饮、充值、酒旅等，主键若只有union+order_sn会面对跨品牌同号风险，结算状态/CPA奖励不能统一套商品“收货”规则。

D12定义query_type支付1/更新2/创建3，代码直接传项目统一数字（创建1/支付2/结算3/更新4）；job41现场配置4，且暂停。因此探针 query_type4返回“对应条件内无数据”、code0、0条，只能算响应观测，**不是已按更新时间正确查询的证据**。还没有union的CpsPlatformClient适配器；通用worker getRequiredClient("union")不可直接处理，即使其isAllowedOrderPlatform允许跨品牌，也不能绕过路由缺失。专用job直接调用JTK客户端，但当前未运行。[C-JTKJOB] [C-WORKER]

D12支持sid筛选，项目构造器目前未将项目会员映射成sid请求筛选；常规仍是账户全量拉取本地归因。订单推送文档写明日均量门槛及联系申请，本项目未见通用JTK回调验签、队列和乱序接收实现；不能认为“供应商支持推送”即项目已开通。

其它供应商：miaoyouquan、shihuizhu只出现在枚举/前端选项，无已注册VendorClient、当前配置或流水证据。好单库外部有快手、同程等接口但本项目未实现；活动列表中local_life/union/fliggy类标签不能自动升级成独立平台订单/结算适配。cpx_platform_profile当日为空；CPX通用任务框架也不作为本次联盟平台真实闭环证据。

### 3.12 同步、幂等及返利公共链路

#### 订单同步已实现到哪一步

- 老同步任务按tenant执行，淘宝拆1/2/3场景checkpoint；源码工厂按启用配置及ORDER_QUERY选源。手动入口 /admin-api/cps/order/sync，批次 /sync/batches；它们不是无人值守调度的证明。[C-FACTORY]
- 新生产器四平台bootstrap，按policy生成持久窗口；planned_through是“已规划”，不是“已成功拉完”。生产和前沿同事务；停机补追按天分块，不直接跳到now；额外有创建/付款回扫和更新时间回扫。[C-AUTO]
- worker按页持久化；业务写入与nextCursor/page在同事务推进；租约owner和Redis锁共同防失效执行者提交。达到maxPages会让出窗口继续执行，不是将截断结果标成功。异常退避至DEAD并保留错误。[C-WORKER] [C-LOCK]
- 空页是否可续取取决于接口，不能统一“空即结束”或“有min_id即hasMore”。当前VIP专项已修，PDD仍实测错误。CSJ订单游标与商品page不能混用。
- 归因重试和失败补偿已有调用；监控能报队列/归因/退款隔离等，当前主要是进程内去重后的error日志。未发现足够证据证明已接入有人接收的告警渠道、SLA升级和死信闭环。attempt表为0，原始请求只保留安全摘要的要求也仍需落地。
- 查询粒度总体是联盟/供应商账户及业务场景，非项目会员；有的上游支持sid过滤也不代表所有平台支持memberId。应先完整拉取，再用可信字段本地归因。
- 当前唯一约束tenant_id+platform_code+platform_order_id，防同键重复发放，但没有account维度或多源观测表。JDK/HDK/DTK统一行键后，仍需供应商间佣金口径、刷新时间及来源优先级，不能“后到的覆盖前到的”。VIP官方与HDK使用不同订单行编码，跨供应商同单可能生成两条本地订单。
- cps_order saveOrUpdate对旧时间快照、同时间冲突、已有归属冲突有保护；这能隔离部分问题，不能证明所有供应商时间语义均正确。[C-PAGE] [C-ATTR]

#### 返利计算与资金闭环

1. **预估和实际入账分开。** 商品佣金/搜索快照仅运营展示。订单commission_amount是结算基础，estimate_rebate是买前/同步预估，real_rebate和rebate_record/ledger才是发放证据。单比例计算为实际佣金×rebate_rate/100，HALF_UP到分，有上下限，不应凭商品价格反推结算佣金。[C-SETTLE]
2. **两套比例路径需要优先统一。** 文档所述传统顺序是会员指定平台→会员全平台→等级平台→等级全平台→平台默认→全局默认。当前实际settleOrder会在三个分账Bean已注入时优先走多级分账：平台+等级→平台→等级→全局→第一条规则；缺规则则内置留存20%、净池SELF60%/L1 25%/L2 15%。本轮DB只有tenant0的一条分账规则，tenant1没有；在正常租户隔离下tenant1会走内置兜底，SELF约为总佣金48%，而tenant1传统淘宝/JD/PDD/VIP配置为90%、美团/抖音80%。**这是源码+配置推出的当前风险，不是本轮发钱实测，也不把9月90%历史记录当成新引擎结果。** 缺规则不应静默决定会员资产。[C-SETTLE] [C-SPLIT] [C-SPLITCALC]
3. **准入条件。** settleOrder在事务中重新SELECT FOR UPDATE；缺member、归因冲突、退款复核、同步快照异常则跳过。isSettlementReady要求settle_time；SETTLED状态可没有收货时间，RECEIVED还需confirmReceiptTime。与安全基线文字“同时收货和结算”存在特例，应该文档化逐平台证据。JD的validCode17是收货，源码进一步按payMonth过去日期才给已结算，不能把17直接当结算。[C-JDSEM]
4. **金额单位。** 资产流水/欠款/冻结用整数分，存量订单、账户及部分返利字段为小数元，通过CpsMoneyConverter衔接；不是全库所有金额都是分。CSJ/滴滴上游分须除100，HDK/JTK到手佣金为元；退款委托额不能以支付金额按比例臆测。
5. **冻结与解冻。** 按真实结算佣金计算记录、保存规则/等级/冻结天数快照，再走唯一资产服务。当前启用规则是全平台返利≥1000分冻结7天，小额直接入账；多级规则的上级提成另有freezeDays路径，应纳入同一政策验收。正常解冻再次锁订单/冻结/账户，资格时间和退款隔离均需满足；先还欠款，余量可用。[C-ASSET]
6. **幂等。** 订单行唯一键、账户tenant/member唯一、返利tenant/order/type/split_role唯一、流水tenant/business_type/idempotency_key唯一、冻结同类唯一、退款tenant/event_key唯一均在现场information_schema核实。结算/资产服务中有行锁、重复幂等返回和CAS；本轮没做并发资金测试，因此结论是“已有防护”，不是“已实测所有并发绝不重发”。
7. **退款分三期。** 未入账先存可信售后证据、影响可发金额；冻结后取消/冲正对应冻结；解冻后先扣可用，不足形成欠款，后续收入偿还；部分退款按累计退佣与原返利比例算目标，再减已冲正额，仅记差额，舍入DOWN到分；取消售后可用新版证据恢复差额。多级提成需级联对应原记录，不能仅冲SELF。[C-ASSETREFUND] [C-REFUND]
8. **不完整售后必须待复核。** 缺事件ID、时间、退佣额、同钟冲突或未知状态，事件隔离；售后先到可PENDING_ORDER。CSJ/美团等当前常见响应不能证明可靠累计退佣，自动售后仍未完全闭合。订单状态“refunded”不是金额证据。
9. **佣金后调并未自动等价于补发/扣回。** 新订单快照可以更新commission_amount，但settleOrder遇已发放非pending返利通常跳过；需要明确正负佣金差异事件、不可变调整流水和对账服务。不能依赖重复同步自动重算旧返利。
10. **改绑。** 已存在返利活动禁止直接改member，记录PENDING_COMPENSATION；要单独授权的冲正/重算过程。人工未归因分配虽然有管理员权限、幂等、审计和CAS，但目前命令本身不是购买证据校验器；不能让“提交订单号+选会员”自动拥有可信购买证明。App订单找回另有CpsOrderClaimServiceImpl校验绑定/标记，并非只有订单号即认领；其工作区新SID/token路径还需要与主归因服务统一候选冲突和下单时间校验，缺platformOrderTime不应放宽为当前时间。[C-ATTR] [C-CLAIM]

#### AI/MCP资产边界

已有可信身份上下文、风险登记、审计和确认流程，但**当前仍有资产写工具违反AGENTS的严格只读边界**：CpsMcpToolConfiguration注册cps_create_token_exchange，工具apply会直接exchangeService.submit；AiCapabilityRuntime对高风险走会话确认后仍可执行，不是永久拒绝ASSET_WRITE。

R4只读库证据：ai_tool.id32=cps_create_token_exchange、status0；tenant1的cps-assistant角色id20已发布、status0、allow_mutation=1、risk_level=ASSET_WRITE，tool_ids包含32；另发现MCP工具同名行。status0在此AI模块是启用语义，不可套CPS配置status1。未发现该工具确认执行记录，本轮从未调用。应从会话能力、角色绑定、MCP广告清单及工具执行边界同时移除资产写入口，改为专用UI深链；用户确认卡也不能替代AGENTS要求的确定性页面认证。[C-AICHAT] [C-EXCHANGETOOL]


### 3.13 可复核的只读现场查询与样本

R3的独立探针使用运行IDE参数文件中的classpath，仅构造VendorClient.queryOrderPage/queryRefundPage；不调用OrderService、返利服务或回调。classpath中的编译文件时间晚于所检查源文件，但**现有Spring实例可能在这些class重编译前已经加载旧类**，所以不把独立探针的行为冒充当前定时任务行为。未为审计重启运行实例。

| 账户/调用 | 查询条件（上海时间，2026-11-27） | 当日脱敏结果 |
| --- | --- | --- |
| A04/JOS | 07:30:11—08:30:11；创建1→type1、更新4→type3，page1/20，self | 200/success，0条；两种时钟分别调用 |
| A07/CSJ | 07:30:10—08:30:10；queryType4→time_type=update；order_type1，size20 | code0、orders0、无后续；queryType1被本地拒绝，不算接口失败 |
| A09/美团 | 07:30:11—08:30:11；queryType4→queryTimeType2；当前platform/业务配置 | 外层/业务code0、dataList0、无后续；queryType1本地拒绝 |
| A10/HDK VIP | 07:30:12—08:30:12；创建1→date_type3、更新4→4，page1/20 | 200，list0，即使min_id2也hasMore=false |
| A05/HDK JD | 07:36:07—08:36:07；date_type4、min_id1/back20 | 200/暂无数据、0条、hasMore=false |
| A06/HDK PDD | 同上，date_type4、min_id1/back20 | code0/暂无数据、min_id0、hasMore=true；第二页0条且重复游标 |
| A02/DTK TB | 07:36:09—08:36:09；queryType4、scene3、page1/20 | code0/ok、0条、hasMore=false；请求号见3.4 |
| A03/HDK TB旧REST | 同上，query_type4、scene3、page1/20 | code403，缺失必要参数app_id |
| A15/JTK统一单 | 同上；代码发送query_type4、page1/20 | code0/对应条件内无数据、0条；4不在D12时间类型定义中，不能给查询语义验收 |
| A11/VIP官方正向 | 同上，updateTimeStart/End毫秒，page1/20 | SDK SUCCESS，orderInfoList0；非主供应商 |
| A11/VIP官方售后 | 07:36:53—08:36:53，searchType1，page1/20 | SDK SUCCESS，refundOrderInfoList0；无业务冲正 |
| A14/滴滴 | 07:36:06—08:36:06；实际为支付时间，page1/20 | UncheckedIOException，未获可靠上游业务元数据 |
| A01/TOP | 08:14:36—08:34:36，scene3、query_type4、page1/20；另只读备案查询 | 查单code11白名单；备案code26缺session；请求号见3.4 |

R5历史样本：tenant1、本地order.id155，源单摘要2a7600d389，会员摘要a0d177b496，specialId摘要08999d92ec；来源标记specialId、scene3、commission=0.21元、real_rebate=0.19元，settle_time=2026-08-14 09:50:05，rebate_time=2026-09-03 14:40:02。rebate_record.id368、rebate_amount_cent=19，有1条同订单资产流水。**vendor、平台下单时间和原转链关联均缺失，上游原始订单未在本轮获得，因此只是局部历史记账链，不是E级验收。** 会员、推广位、源单不输出原值。

R1/R2/R5的核心SQL形态如下，可由有权人员在同一只读会话复核；不要追加UPDATE/DDL：

~~~sql
START TRANSACTION READ ONLY;

SELECT tenant_id, platform_code, vendor_code, order_status, attribution_status,
       COUNT(*) AS n
FROM cps_order
WHERE deleted=0
GROUP BY tenant_id, platform_code, vendor_code, order_status, attribution_status;

SELECT tenant_id, platform_code, vendor_code, stream_type, status,
       COUNT(*) AS n, SUM(fetched_count) AS fetched,
       SUM(new_count) AS new_orders, MAX(update_time) AS latest
FROM cps_order_sync_window
WHERE deleted=0 AND update_time > NOW() - INTERVAL 24 HOUR
GROUP BY tenant_id, platform_code, vendor_code, stream_type, status;

SELECT COUNT(*) AS trusted_token_links
FROM cps_order o JOIN cps_transfer_record t
  ON t.tenant_id=o.tenant_id AND t.platform_code=o.platform_code
 AND t.vendor_code=o.vendor_code AND t.attribution_token=o.external_info
 AND t.member_id=o.member_id
WHERE o.tenant_id=1 AND o.deleted=0 AND t.deleted=0 AND t.status=1
  AND t.create_time<=o.platform_order_time
  AND (t.expire_time IS NULL OR t.expire_time>o.platform_order_time);

SELECT COUNT(*) AS account_ledger_mismatches
FROM cps_rebate_account a
LEFT JOIN (
  SELECT tenant_id, member_id, SUM(available_change_cent) AS ac,
         SUM(frozen_change_cent) AS fc, SUM(debt_change_cent) AS dc
  FROM cps_rebate_asset_ledger WHERE deleted=0 GROUP BY tenant_id,member_id
) l ON l.tenant_id=a.tenant_id AND l.member_id=a.member_id
WHERE a.tenant_id=1 AND a.deleted=0
  AND (ROUND(a.available_balance*100)<>COALESCE(l.ac,0)
    OR ROUND(a.frozen_balance*100)<>COALESCE(l.fc,0)
    OR ROUND(a.debt_balance*100)<>COALESCE(l.dc,0));

ROLLBACK;
~~~

对应快照：可信token连接0，账户流水差异0；另按platform_order_id直连历史转链的结果也为0。数据随正常业务运行变化，数字仅用于记录本轮现场，不是未来不变量。

## 4. 会员归因与订单同步时序图

实线表示项目已有的公共实现；参与某具体组合仍需满足第2节条件。图中的联盟账户登记/权限核验尚不完整。

~~~mermaid
sequenceDiagram
    autonumber
    actor U as 登录会员
    participant UI as App/H5/小程序或可信MCP入口
    participant G as CPS转链服务
    participant T as 归因记录/绑定
    participant V as 指定供应商与联盟账户
    participant J as 自动生产器与窗口Worker
    participant O as 订单/归因/状态事件
    participant A as 确定性结算与资产服务
    U->>UI: 请求推广链接
    UI->>G: 服务端登录上下文或已验证服务身份
    G->>T: 生成token并绑定tenant/member/vendor/平台
    Note over G,T: 缺口：账户作用域；淘宝备案上下文和DTK活动标记
    G->>V: PID与该接口支持的绑定或跟踪字段
    V-->>UI: 链接/口令/App或小程序载体
    U->>V: 自主购买，可能由分享接收者购买
    Note over U,V: 跟踪推广者不等于识别实际购买者
    J->>V: 按账户/场景/时间窗口拉取并续游标
    V-->>J: 订单行、标记、状态、实际佣金、更新时间
    J->>O: 按页事务保存；租约与游标同提交
    O->>T: 精确可信证据匹配
    alt 无绑定或冲突
        O->>O: 待归因/隔离/重试及审计，禁止发钱
    else 唯一可信会员
        O->>A: 满足平台结算条件后请求结算
        A->>O: 重新行锁校验状态和版本
        A->>A: 规则快照/整数分/幂等资产流水
        A-->>UI: 冻结或可用返利
    end
~~~

~~~mermaid
sequenceDiagram
    participant V as 平台/供应商
    participant C as 回调接收或售后拉取Worker
    participant R as 售后事件服务
    participant O as 本地订单与原返利
    participant A as 资产服务
    V-->>C: 原订单更新或独立售后事件
    Note over V,C: 滴滴需补正文完整性与权威回读；其它回调未默认已接
    C->>R: 验租户/账户/签名/时间/幂等
    R->>R: 按售后单及版本去重，处理乱序
    alt 订单尚未到
        R->>R: PENDING_ORDER
    else 缺退佣额/时间或冲突
        R->>O: REVIEW_REQUIRED，暂停相关发放
    else 可信累计退佣
        R->>O: 锁订单，关联原返利与分账记录
        O->>A: 计算目标冲正减已冲正，仅记差额
        alt 仍在冻结
            A->>A: 减少/撤销冻结
        else 已解冻
            A->>A: 扣可用，不足记欠款
        end
        A->>A: 追加不可变流水与幂等键
    end
~~~

## 5. 风险与缺口清单

“代码缺陷”表示存在可推导的错误/契约断裂；“待验证”不表示已发生线上损失。风险按资金/归属与漏同步影响排序。

| 优先级/编号 | 类别 | 风险与具体证据 | 影响及补证 |
| --- | --- | --- | --- |
| P0-01 | 代码+资金边界 | AI资产工具仍注册且cps-assistant允许ASSET_WRITE，工具可submit（R4） | 绕过专用资产UI；应硬拒绝会话资金写，确认卡不算合规替代 |
| P0-02 | 代码+回调安全 | 滴滴签名未绑定正文，业务层直接信任回调字段 | 潜在伪造/篡改佣金或归因；先完成协议级完整性验证或权威回读，禁止直接资产推进 |
| P0-03 | 代码+规则配置 | tenant1无分账规则但实际优先分账，内置默认可能SELF48%，传统比例90/80% | 预估与实际返利不一致；缺规则静默发钱；需单一策略准入 |
| P0-04 | 账户建模 | 配置/订单/绑定/水位缺alliance_account_id及配置版本，跨供应商订单口径不同 | 同租户多账户串归属、账号切换污染水位、跨账户重复或漏单；先建账户边界和证据 |
| P0-05 | 代码/错归因漏归因 | App预解析adzone抹去淘宝specialId；当前唯一会员绑定的上游会员专属资格未核 | 正常会员链可能丢标记；需按真实入口锁定契约 |
| P0-06 | 代码/归因 | DTK淘宝活动把SID放unionId且归因侧不接受该SID；JD活动降级HDK后，当前policy仍只查官方 | DTK活动会员跟踪没有可信回传契约；JD降级可能漏单；不得凭UI状态发放 |
| P0-07 | 代码/售后资金 | 多平台缺可靠累计退佣、已发放后佣金调整缺统一差额事件 | 漏部分退款冲正/佣金补发；需要真实证据、隔离和对账补偿 |
| P1-01 | 权限/配置 | 淘宝official当前IP不准入、会员读取缺session，HDK旧REST缺app_id/sign/tb_name | 不能自动更新既有淘宝订单；分别解决权限与实现，禁止把200当成功 |
| P1-02 | 运行调度 | 旧淘宝任务持续失败，过期无配置租户仍报错；源码已有选源但现场不一致 | 日志假绿、重复无效重试；核验部署版本/租户筛选，停用仅属后续变更 |
| P1-03 | 代码/分页 | PDD HDK空列表+min_id0被当可续页，第二页重复 | 失败/卡水位；不能直接复制VIP修复不核契约 |
| P1-04 | 文档/代码 | JTK统一queryType直传4，而当前契约更新2；union无平台适配器且任务暂停 | 漏更新/无日常同步；sid可筛也未用；先修路由和时钟映射 |
| P1-05 | 权限 | JD订单可查但subUnionId出参另需白名单 | 只能看到推广订单，未必看到会员标记；找既有非空单核实 |
| P1-06 | 文档/代码 | CSJ转链入参/返回字段、活动路由与当日28733不一致 | App唤起/口令或活动标记可能失效；按载体测试 |
| P1-07 | 调度容量 | 抖音历史回扫约1.67万窗口未完成；请求attempt表为空 | 有增量成功仍可能历史漏单，需追踪最老未成功窗口/耗尽时间 |
| P1-08 | 调度/售后 | A11 VIP官方独立退款能读但非主供应商、无退款policy；闪购逆向仅常量 | 已有代码不等于真实售后常态执行；不能跨账户借查退款 |
| P1-09 | 错归因/产品规则 | A分享B当前token认A，分账称SELF；未证明购买者 | 自购返利与推广收益混淆；需产品规则与身份契约 |
| P1-10 | 重复返利/行键 | VIP跨供应商行ID不统一；JTK其他品牌都union；缺账户；JD同SKU行粒度未证 | 唯一键只能挡同键，不能挡同业务不同键 |
| P1-12 | 代码/申领证据一致性 | CpsOrderClaimServiceImpl.resolveEvidence按specialId/relationId/token/adzone首次命中即返回，未汇总全部候选；新token路径缺下单时间时回退now | 与主归因服务的冲突隔离/证据时间准入不同；需共用可信判定，不能把找回入口作为放宽规则的后门 |
| P1-11 | 运行可观测性 | 告警主要日志、调度派发成功不等业务成功、attempt无数据 | 失败无人处理、空跑长期不被发现；需业务SLA而非HTTP可用率 |
| P2-01 | 平台能力限制 | 点击归因期、跨端/购物车/换商品、部分售后上游不返回精细字段 | 明确禁止自动猜测；补原始规则及历史订单证据 |
| P2-02 | 证据缺失 | 全平台无完整E级样本、新GOODS_TRACKING记录为0 | 不能宣称无人值守闭环上线；优先回溯已有真实订单 |
| P2-03 | 配置治理 | 缺接口级权限清单、token到期/续期/撤权检测及账户所有权快照 | 凭证有值不证明有效，过期恢复靠人工；需脱敏探测与轮换手册 |
| P2-04 | 实现缺失 | 喵有卷/实惠猪/官方PDD/HDK其它平台未接 | 明确标“当前不支持”，不以页面补齐假覆盖 |

## 6. 分阶段改造计划

以下是方案，**本轮不实施，不开任务、不变更运行配置**。优先复用现有工厂、policy/window、归因日志、资产服务和审计；不引入通用SQL工具或第二套钱包。

### P0：先锁住可信身份、账户和发放规则

| 工作包 | 涉及文件/表/API | 依赖 | 验收标准 | 回退方式 |
| --- | --- | --- | --- | --- |
| 会话资产只读 | CpsMcpToolConfiguration、RiskRegistry、AiCapabilityRuntime、AI角色/能力绑定；专用兑换UI | 明确AGENTS资产边界 | 任意AI角色/allowMutation/确认卡都无法submit资产写；查询与UI深链仍可用；负向身份/重放测试 | 只恢复只读工具，资产业务保留专用UI；不回退为对话发钱 |
| 滴滴回调可信性 | verifier、callback service、DUnion SDK、callback_event；/order/selfQuery | 正式回调协议、上游验签向量 | 改正文、跨租户、过期、重复/乱序、同状态佣金修订都被正确处理；无法验证时仅隔离不驱动资产 | 关闭回调推进，只保留证据隔离+只读权威补拉 |
| 账户作用域与来源快照 | cps_api_vendor、adzone、transfer、order、checkpoint、policy/window及新账户/源观测模型 | 运营确认每个PID/应用所属联盟账户 | 同租户两个账户相同标记不串；切凭证保留旧账户历史流；account+订单行映射可跨供应商对账 | 功能开关按账户关闭新流，旧数据只读，保留新表证据，不反向抹账户信息 |
| 淘宝及活动归因契约 | AppCpsGoodsController、GoodsService、ActivityService、OrderService、TransferMapper | 账户/场景规则 | 先写失败测试：App member专属位不丢specialId；JD/CSJ/MT活动SID既有支持必须保留并补入口/跨源回归；DTK活动未证标记明确UNTRACKED；裸ID/碰撞拒绝 | 停相关入口会员返利承诺，回退运营推广/查询；不按猜测认领旧单 |
| 统一返利比例准入 | RebateSettle、SplitRule、ConfigService、SplitCalculator、rebate_record快照 | 业务确认self/推广者/上级分配及佣金净额 | 无匹配规则保持待处理；买前预估与实际同策略版本；平台/会员优先级明确；分资金守恒、舍入、上下限测试 | 只读/暂停该账户结算；保留已发放流水，仅通过授权调整服务冲正 |

账户建模是目标设计，并非要求现在就批量改表。若沿用一配置一账户，应显式固定其生命周期；多账户再扩表，不让“修改凭证”隐式改账户。所有未来SQL同时维护cps-all.sql/cps-update.sql，增量只追加、真实时间注释、schema patch版本递增；先预检/备份及回滚演练，不运行初始化覆盖生产。

### P1：补齐平台契约、调度和售后

| 工作包 | 涉及文件/表/API | 依赖 | 验收标准 | 回退方式 |
| --- | --- | --- | --- | --- |
| 淘宝接入分型 | Official、DTK、HDK客户端/绑定服务/订单场景policy | IP允许、session、精确API权限；选择自有/HDK高佣模式 | 每账户商品/渠道/会员/活动分别有只读非空字段样本；HDK新模式remarks≤10且服务端映射；非支持场景拒绝 | 仅关闭该模式/场景，不切到未知账户备用链 |
| 各平台时间与分页 | PDD HDK、DTK JD、JTK、Eleme、Didi、CSJ链接与订单客户端 | 当日原始文档/真实脱敏响应 | 锁定本轮PDD空页、重复游标，JTK更新2、JD大促20分钟、自有key模式，所有受限时间不静默降级 | 保留失败窗口和原游标，暂停错误源；修复后审计重放 |
| 多账户/多供应商调度 | AutomationService、Batch/Worker/Factory、union适配、租户选择 | P0来源模型及接口限额 | 按账户/场景列出期望流与实际流；无配置/过期租户不空跑；重启/断网/锁失效后不跳水位；新旧实例版本有标识 | 账户级policy关闭，保留已规划窗口和失败证据；旧任务仅在验证不重叠后保留 |
| 售后及佣金差额 | RefundSync、AssetService、VIP独立退款、JD实际佣金变化、MT/CSJ退佣证据、Eleme逆向/处罚 | 对应账户有权；明确累计/事件语义 | 冻结前/冻结后/解冻后、部分退款、重复事件、取消售后、退款先到、跨源冲突均资金守恒且仅差额；缺证据不改钱 | 只暂停发放/售后推进、保留事件；不删流水不恢复旧余额 |
| 行键与跨源对账 | OrderDTO、OrderService、PageService、platform_bill_row/diff、源观测表 | 父/子/商品行真实样本 | 两SKU、同SKU多行、拆单、奖励单、VIP跨源、JTK不同brand同号均不覆盖/不重发；不混总佣金和到手佣金 | 单源主账；其他源仅比对，不进入结算 |
| 业务监控与失败恢复 | Monitoring、FailureRecovery、sync_attempt、运维告警通道 | 统一错误分类与接收人 | 每次请求有脱敏账户/窗口/场景/请求号/业务码；旧淘宝失败可见；队列积压、空跑、撤权、退款隔离有可确认处理闭环 | 降低扫描频率/暂停历史批次，优先可信增量；不推进失败水位 |

顺序：先P0，再以已能只读查询的A04/A07/A09/A10做非资金链验证；不是立即扩到所有平台。A01/A03/PDD/JTK等先解权限/分页/语义阻塞。VIP官方售后必须配同账户的正向订单链，不能把A11退款数据冲A10高佣账户订单。

### P2：真实闭环证据、凭证生命周期与长尾场景

1. 建立“平台×供应商×账户×场景”证据登记：文档版本、接口能力、权限来源/到期、最近非空单、调度成功水位、归因状态、实际发放与售后对账分别记录。
2. 凭证生命周期：存过期时间/授权主体/权限包/最后验证；到期前告警；撤权失败分类停止该账户流；续期后先只读复核原账户身份与历史窗口，再显式恢复。不能通过日志输出token，不因HTTP200恢复绿色状态。
3. 旧数据治理先出只读差异单：18条历史淘宝缺vendor/下单时间，7条返利中有1条关联已删除订单，100条归因日志无规则版本。不得从当前默认供应商批量回填历史来源，也不以订单号自动重新认领。
4. 运营入口明确区分“推广账户已识别”“推广者已绑定”“购买者已验证”“仅统计标记”；MEMBER_TRACKED只有服务端证据契约满足才展示。表单可选不等于能力可用。
5. 扩快手、同程、喵有卷、实惠猪等前先独立准入，逐接口/账户场景补文档与适配；不把新供应商乘以所有平台生成假矩阵。

#### 每个组合的具体补证步骤与停止条件

本轮未创建交易。后续优先使用运营已掌握、合法可查询的真实单：

1. 给出该组合既有订单的脱敏源单号及账户归属，读取其上游字段和对应请求号；没有权限则止于“权限待补”，不假造数据。
2. 回溯原转链记录，必须有生成时间、可信会员来源、tenant、实际vendor/账户、推广位、场景、原标记和到期；旧链缺信息明确缺证，不从点击/商品/金额补猜。
3. 逐字段比对原标记与上游回传，核实短链/口令/App/小程序各载体、A分享B、跨端/购物车等规则；无样本只登记待验证。
4. 读取本地订单、归因日志、规则快照、返利/冻结/解冻/冲正流水，用同账户上游账单核对净佣金；重复同步和乱序先在隔离测试库回放脱敏报文。
5. 每个组合至少覆盖一笔非空成功单、未归因/冲突样本、终态佣金变化和可获得的售后样本；非空订单数量及场景覆盖不够时，不给E级结论。真实资金验收另需专用UI与受控执行授权，不在本审计中代做。
6. 自动化验收以期望账户/场景覆盖、最老未成功窗口、失败恢复、已结算订单对账及退款差额为准；HTTP200、空订单、mock通过、任务派发成功均不能签收。

本轮没有修改代码，因此没有运行会写测试库或调用live转链接口的测试套件；只读探针与静态核对即为本轮验证。已有CpsOrderSyncWindowExecutorTest、CpsPromotionAttributionServiceTest、CpsOrderRefundSyncServiceTest、资产退款/并发测试等可作为未来回归基础，不能写成这次已通过。

## 7. 最终回答

分类针对当前项目，并同时保留条件性能力。**“满足明确条件后可以”不表示已经真实验证。**

| 接入组合 | 最终分类 | 当前最关键条件/断点 |
| --- | --- | --- |
| 淘宝/官方A01 | 当前不支持 | 客户端转链/查单未实现；当前白名单、session及后续权限待核 |
| 淘宝/大淘客A02商品 | 满足明确条件后可以 | 同账户专属PID与specialId/relation绑定、App修复；需非空回单与当前结算样本 |
| 淘宝/大淘客A02活动 | 证据不足，尚未验证 | unionId回传无证，SID不受归因侧接受 |
| 淘宝/好单库A03旧模式 | 满足明确条件后可以 | 自有淘宝授权、tb_name/PID、REST app_id/sign、专属绑定和正确查单 |
| 淘宝/好单库高佣新模式 | 当前不支持 | 另一套授权/转链/查单和≤10位remarks映射尚未实现 |
| 京东/官方A04商品 | 满足明确条件后可以 | subUnionId返回权限、真实标记订单、规则统一；自有查单当前可读 |
| 京东/官方A04活动 | 证据不足，尚未验证 | 降级账户查单覆盖及真实SID回传证据 |
| 京东/好单库A05商品/活动降级 | 满足明确条件后可以 | 同HDK高佣账户、活动SID回传证据、独立调度；无非空证据 |
| 京东/大淘客N | 当前不支持当前账户运行 | 有代码；需配置/授权并修type映射后才具条件 |
| 拼多多/好单库A06 | 满足明确条件后可以 | 先修分页，核实channel_code/稳定行号及备案权限，再加调度 |
| 拼多多/大淘客N | 证据不足，尚未验证 | 有代码，无当前账户/权限/订单 |
| 拼多多/官方N | 当前不支持 | 骨架 |
| 抖音/穿山甲A07商品 | 满足明确条件后可以 | 转链契约对齐、external_info非空回单、实际佣金及售后证据 |
| 抖音/穿山甲A07活动 | 证据不足，尚未验证 | 活动路由/返回字段及SID真实回传 |
| 抖音/官方A08 | 当前不支持当前账户运行 | 禁用、无凭证/OAuth；代码不能证明资格 |
| 美团/官方A09商品 | 满足明确条件后可以 | 当前业务线sid回单、规则和售后差额；不可泛化所有业务线 |
| 美团/官方A09活动 | 证据不足，尚未验证 | SID真实回传、有效期及业务线覆盖 |
| 唯品会/好单库A10 | 满足明确条件后可以 | 新token回单、真实结算与售后；当前只有空窗口 |
| 唯品会/官方A11 | 满足明确条件后可以 | 同账户正向/独立退款策略、statParam非空样本 |
| 闪购/官方A12 | 当前不支持当前配置运行 | 禁用无凭证；正逆向、时间映射和权限 |
| 闪购/好单库A13 | 满足明确条件后可以 | 明确启用/授权账户、sid回单及售后调度 |
| 滴滴/官方A14 | 证据不足，尚未验证 | 传输、回调完整性、支付时间补拉、结算终态 |
| 美团/聚推客A15 | 满足明确条件后可以 | 专用调度恢复前修query_type/账户/售后与真实SID单 |
| 闪购/聚推客A15 | 满足明确条件后可以 | 同上；不能借官方/HDK订单作证 |
| 京东/聚推客A15 | 满足明确条件后可以 | 同上；独立聚推客账户 |
| 淘宝/聚推客A15 | 满足明确条件后可以 | 同上；非specialId模式 |
| PDD/VIP/抖音/聚推客A15 | 证据不足，尚未验证 | 仅通用brand映射，当前无对应活动订单证据 |
| 其他生活服务/聚推客A15 | 证据不足，尚未验证 | brand分型、路由、CPA/CPS结算和行键 |
| 滴滴/聚推客专用 | 当前不支持 | 专用接口未接，brand15未映射 |
| 喵有卷/实惠猪全部平台 | 当前不支持 | 仅枚举/选项 |
| 好单库美团/抖音/快手/同程等未接组合 | 当前不支持 | 供应商有能力，本项目未接 |

“只能同步推广订单，无法可靠识别会员”是所有上述可查询账户在**缺少独立可信会员标记/绑定或相应标记回传权限**时的降级结论；应留待归因，不发会员返利。当前没有组合可以不附条件地列入“可自动同步并归因到会员”的E级验收类别。

**当前项目距离“多平台自动同步订单、自动关联会员、自动计算与发放返利、自动处理售后”还差的具体工作：**

- 固定每条链的联盟账户、真实供应商、场景与权限，补齐账户作用域及凭证版本。
- 修复淘宝App专属绑定、DTK活动标记契约与跨源查单覆盖、PDD分页、JTK时钟/路由和CSJ载体等具体断点。
- 统一返利/分账规则，缺规则拒绝发放，明确推广者收益与购买者自购返利，保留计算快照。
- 让当前源码与实际运行任务一致；覆盖应启用的账户/场景/售后流，处理已DEAD窗口和历史回扫积压，补业务告警及请求留痕。
- 从真实结算佣金和可靠退佣事件做幂等差额调整，补跨供应商行键与账单对账；缺金额或冲突继续隔离。
- 修复滴滴回调正文可信性，移除AI会话资产写能力，资金继续走专用确定性业务服务。
- 为每个计划上线组合补齐“原转链→上游字段→可信映射→订单→返利/资产流水→售后”的既有真实证据，之后才可签收无人值守闭环。

本轮到报告与改造清单为止，未进入实施。

[C-ENUM]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-api/src/main/java/com/qiji/cps/module/cps/enums/CpsPlatformCodeEnum.java:18
[C-VENDORENUM]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-api/src/main/java/com/qiji/cps/module/cps/enums/CpsVendorCodeEnum.java:20
[C-FACTORY]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/CpsPlatformClientFactory.java:182
[C-GOODS]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/goods/CpsGoodsServiceImpl.java:151
[C-TOKEN]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/goods/CpsPromotionAttributionService.java:17
[C-APP]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/controller/app/goods/AppCpsGoodsController.java:154
[C-ATTR]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/order/CpsOrderServiceImpl.java:874
[C-TRANSFER]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/dal/mysql/transfer/CpsTransferRecordMapper.java:74
[C-ADZONE]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/dal/mysql/adzone/CpsAdzoneMapper.java:55
[C-ADZONEVALIDATOR]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/adzone/CpsAdzoneAttributionValidator.java:23
[C-TBADAPTER]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/taobao/TaobaoPlatformClientAdapter.java:80
[C-TBOFFICIAL]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/taobao/TaobaoOfficialVendorClient.java:384
[C-DTKTB]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/dataoke/DtkTaobaoVendorClient.java:188
[C-DTKACT]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/dataoke/DtkActivityVendorClient.java:117
[C-HDKTB]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/haodanku/HdkTaobaoVendorClient.java:153
[C-JD]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/jd/JdOfficialVendorClient.java:456
[C-JDLINK]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/jd/JdOfficialVendorClient.java:908
[C-JDSEM]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/common/JdOrderSemantics.java:11
[C-DTKJD]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/dataoke/DtkJdVendorClient.java:122
[C-HDKJD]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/haodanku/HdkJdVendorClient.java:130
[C-PDD]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/haodanku/HdkPddVendorClient.java:135
[C-DTKPDD]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/dataoke/DtkPddVendorClient.java:85
[C-OFFICIALPDD]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/pdd/PddOfficialVendorClient.java:23
[C-CSJ]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/csj/CsjDouyinVendorClient.java:163
[C-DY]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/douyin/DouyinOfficialVendorClient.java:236
[C-MT]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/meituan/MeituanOfficialVendorClient.java:168
[C-VIP]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/vip/VipOfficialVendorClient.java:329
[C-VIPREFUND]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/vip/VipOfficialVendorClient.java:433
[C-HDKVIP]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/haodanku/HdkVipVendorClient.java:141
[C-ELE]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/eleme/ElemeOfficialVendorClient.java:57
[C-HDKELE]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/haodanku/HdkElemeVendorClient.java:64
[C-DD]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/didi/DidiOfficialVendorClient.java:78
[C-DDSDK]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-sdk-dunion/src/main/java/cn/didi/union/client/impl/UnionClientImpl.java:78
[C-JTK]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/jutuike/JutuikeUnionVendorClient.java:159
[C-JTKJOB]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/job/CpsJutuikeOrderSyncJob.java:102
[C-ACT]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/activity/CpsRebateActivityServiceImpl.java:315
[C-AUTOJOB]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/job/CpsOrderAutomationJob.java:25
[C-AUTO]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/order/CpsOrderAutomationService.java:48
[C-BATCH]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/order/CpsOrderSyncBatchServiceImpl.java:19
[C-WORKER]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/order/CpsOrderSyncWindowExecutor.java:25
[C-LOCK]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/order/CpsOrderSyncLockService.java:14
[C-PAGE]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/order/CpsOrderSyncPageServiceImpl.java:31
[C-SETTLE]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/rebate/CpsRebateSettleServiceImpl.java:107
[C-SPLIT]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/split/CpsSplitRuleServiceImpl.java:31
[C-SPLITCALC]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/split/calculator/CpsSplitCalculator.java:48
[C-ASSET]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/rebate/asset/CpsRebateAssetServiceImpl.java:69
[C-ASSETREFUND]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/rebate/asset/CpsRebateAssetServiceImpl.java:412
[C-REFUND]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/refund/CpsOrderRefundSyncService.java:36
[C-CALLBACK]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/didi/DidiCallbackServiceImpl.java:46
[C-CALLBACKSIGN]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/didi/DidiCallbackSignatureVerifier.java:19
[C-MCPCONFIG]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsMcpToolConfiguration.java:127
[C-EXCHANGETOOL]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/mcp/tool/CpsCreateTokenExchangeToolFunction.java:43
[C-AICHAT]: F:/ai/AgenticCPS/backend/qiji-module-ai/src/main/java/com/qiji/cps/module/ai/service/capability/AiCapabilityRuntime.java:84
[C-UIORDER]: F:/ai/AgenticCPS/frontend/admin-vue3/src/views/cps/order/index.vue:141
[C-UIMONITOR]: F:/ai/AgenticCPS/frontend/admin-vue3/src/views/cps/order/sync-monitor/index.vue:54
[C-UIGOODS]: F:/ai/AgenticCPS/frontend/admin-vue3/src/views/cps/goods/square/index.vue:1154
[C-UIACT]: F:/ai/AgenticCPS/frontend/admin-vue3/src/views/cps/activity/square/index.vue:1
[C-MALLAPI]: F:/ai/AgenticCPS/frontend/mall-uniapp/sheep/api/cps/goods.js:63
[C-CLAIM]: F:/ai/AgenticCPS/backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/service/order/CpsOrderClaimServiceImpl.java:199

