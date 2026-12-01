# 多平台订单自动化交付与部署

本地代码已实现自动生产工作、分页消费、归因重试、退款差额处理和监控。功能实现阶段仅进行隔离测试及真实只读探测；随后经用户授权，于 2026-11-26 21:29 将 `106.75.236.70/cps` 升级到 v2.1.15，详见 [数据库迁移记录](diagnostics/2026-11-26-cps-v2.1.15-migration.md)。迁移没有手动触发拉单或资产服务。上游权限与真实订单验收仍以 [验证记录](order-automation-validation.md) 为准。

## 当前供应商与自动策略

2026-11-26 只读核实的租户 1 活跃配置如下。数值为本次实现的默认起点；每个租户和供应商可独立调低频率、分页与限流以匹配实际账号配额，并非平台承诺的账号额度。

| 平台 | 活跃供应商 | 增量间隔 | 单窗口上限 | 每页 | 安全延迟 / 重叠 | 每分钟请求上限 |
| --- | --- | --- | --- | --- | --- | --- |
| 京东 | official | 60 秒 | 60 分钟 | 100 | 300 秒 / 5 分钟 | 30 |
| 唯品会 | haodanku | 300 秒 | 60 分钟 | 100 | 300 秒 / 5 分钟 | 30 |
| 抖音 | csj | 30 秒 | 10 分钟 | 50 | 60 秒 / 1 分钟 | 60 |
| 美团 | official | 600 秒 | 60 分钟 | 100 | 300 秒 / 5 分钟 | 30 |

每次消费最多 20 页，达到上限保存进度让出执行权；请求超时 30 秒，失败最多 8 次，指数退避最高 1 小时。初次自动建立 30 天历史补拉，每 24 小时建立近 7 天创建/付款维度及更新维度对账。停机追赶按不超过一天的生产段推进，实际请求继续拆为平台窗口。抖音自动覆盖 5 个订单场景，淘宝批次兼容 3 个订单场景。实际回看范围受上游保留期及权限限制，超界失败不会伪装成功。

| 接口 | 项目统一时间类型 → 平台字段 | 明细身份与可信归因 | 售后能力 |
| --- | --- | --- | --- |
| 京东 official | 1→type=1；4→type=3；2/3 拒绝 | orderId:skuId；subUnionId 追踪登记 | 正向行的退货/佣金状态；缺可靠部分退佣金额时隔离 |
| 唯品会 haodanku | 1/2/3/4→date_type=3/1/2/4 | 订单/商品明细；v3 channel/channel_code 追踪登记 | 正向退款字段；不能声称拥有官方独立售后覆盖 |
| 唯品会 official（兼容配置） | 1→orderTimeStart/End；4→updateTimeStart/End；2/3 拒绝 | orderSn:goodsId[:sizeId]；statParam 追踪登记 | 独立 refundOrderList，searchType=0/1/2 三种时钟独立窗口与进度 |
| 抖音 csj | 2→time_type=pay；4→update；order_type 单独表示场景 | 商品订单标识；external_info 追踪登记 | 正向订单退款/退佣字段，缺确定金额时隔离 |
| 美团 official | 2→queryTimeType=1；4→2 | 子券单身份；sid 追踪登记 | 子明细正向退款证据；refundProfit 为预估时不按实际退佣扣款 |

不为不支持的时间维度伪造等价字段。京东收货完成不等同结算；唯品会失效状态不等同退款完成；美团父单金额不复制到每个子券。已有淘宝和其他平台入口保留，使用共享平台锁、分页持久化与归因服务。合法滴滴回调仍通过现有验签服务进入统一订单业务服务。本次没有新增消费者投诉或退款申请操作。

接口语义复核依据：[京东订单行](https://joshome.jd.com/api/detail?id=16108)、[好单库订单文档](https://www.haodanku.com/api_doc/document_details?id=328)、[穿山甲订单](https://www.csjplatform.com/en/supportcenter/28733)、[美团订单](https://page.meituan.net/html/1706169509872_eb0353/index.html)、[美团推广归因](https://page.meituan.net/html/1701831845934_13e608/index.html)、[唯品会 refundOrderList](https://vop.vip.com/api/method/detail?serviceName=com.vip.adp.api.open.service.UnionOrderV2Service&version=2.0.0&methodName=refundOrderList)，并核对仓库现有 SDK 请求/响应类型及真实只读返回。后台接口网页可能需要平台登录；可运行行为以本地契约测试和探测证据为准。

## 后台闭环

`CpsOrderAutomationJob` 是 Spring 定时器，启动后默认 30 秒开始工作，默认每 30 秒扫描可信租户。它不需要复制同名 `infra_job` 或新增 Quartz 处理器。启用平台的当前供应商自动创建策略；策略锁内创建持久批次并推进生产水位。批次消费者按租户、平台独立分发，某个平台上游失败不会占住其他平台的消费线程。

Redis watchdog 平台锁与数据库窗口 CAS/租约共同防止重入。分页时间上下界固定；持久游标历史检测重复和循环。每页业务入库与该页进度更新同事务，锁失效、业务失败或事务回滚均不推进检查点。旧 Quartz 同步保留固定下界，并真实清空已完成窗口的数据库游标。过期租约、失败页和历史失败快照由自动恢复入口重放；无可信完整范围的历史失败保留 DEAD 原因，不猜范围。

历史窗口使用既有强类型 Mapper 的批量写入，每 100 条 flush，批量失败回滚批次和窗口，避免 CSJ 初始 30 天、5 场景的 21,600 个窗口逐行往返。持久限流预约使用 `DATETIME(3)`，计算时向上取整到毫秒；因为 [MySQL 默认时间精度为 0](https://dev.mysql.com/doc/refman/8.4/en/fractional-seconds.html)，不能让数据库取整缩短预约间隔。没有把未测量的耗时改善写成性能承诺。

推广追踪标识由可信登录上下文生成，记录租户、会员、平台、供应商和有效期。运营转链请求不能指定会员。拉单和已有合法回调进入统一归因；只有精确有效映射才能绑定。无映射订单保留待归因并自动重试；多会员证据冲突保留原归属并隔离。审计记录规则版本 `exact-binding-v2`、来源、时间和失败原因。旧快照被拒绝；同一平台时钟的金额或原始状态冲突隔离，严格更新的可信快照可恢复。

售后事件先按原订单/明细、售后单及平台时钟记账，订单尚未到达时保留待关联。部分、多次退款及撤销以累计可靠退佣计算每个原始返利分配的目标净额，只处理差额；冻结余额、可用余额和欠款均走既有强类型资产服务。流水和退款记录具有幂等键。原返利记录和 `order.realRebate` 保留总额快照，净返利为原分配加退款差额流水。未知金额、时钟或冲突证据阻止结算/解冻，后续证据补齐后自动复核。新增逻辑没有 AI 聊天资产工具，也没有直接 SQL 修改会员余额。

金额沿用既有代码边界：历史订单/返利快照的 `BigDecimal` 是元，资产流水、账户计算和新增退款字段是整数分；平台分/元在适配器入口明确转换。不能将唯品会 `totalCost`（佣金基数）当作实际退款或退佣，也不能将缺失实际佣金兜底成商品金额。

## 迁移、启停与回滚

1. 后续上线前建议关闭相关自动消费者，完成数据库备份与当前版本确认。本次升级前为 v2.1.14，授权升级后为 v2.1.15；实际采用的在线迁移条件、保护措施与运行状态见迁移记录。
2. 新库使用唯一基线 [cps-all.sql](../backend/sql/module/cps-all.sql)；原 `cps-all-in-one.sql` 已无损更名，版本工具和可执行引用同步。现有库只应用 [cps-update.sql](../backend/sql/module/cps-update.sql) 末尾 `Autonomous multi-platform order pipeline v2.1.15` 起至最终版本记录的增量，不执行全量初始化，不重跑未审核的早期历史块。
3. v2.1.15 为字段追加、条件索引、新售后事件表及返利角色兼容调整。已存在的旧策略表通过条件 ALTER 升级。最后一个 DDL 成功后才记录 v2.1.15。确认版本、列、索引、既有订单唯一约束及备份完整性，再启动新代码。
4. 设置 `CPS_ORDER_AUTOMATION_ENABLED=true`（代码默认值），检查自动策略和窗口自然产生。原有淘宝 Quartz 保留；已有批次执行器可继续使用，和 Spring 自动消费者共享锁。不要复制同名 `cpsOrderSyncJob`。各节点 JVM 时区使用 `Asia/Shanghai`。
5. 查询 `/admin-api/cps/order/sync/policy/get?platformCode=jd&vendorCode=official` 获取策略；具有 `cps:order:sync` 的可信运维账号通过 `PUT /admin-api/cps/order/sync/policy/save` 调整配置。请求不得包含 tenantId/memberId/userId 或水位、租约等执行状态。每个供应商独立启停。正常业务无需调用手动补单或会员绑定入口。
6. 暂停时先关闭供应商策略，再关闭全局定时器。仅关闭全局定时器并不停止现存 Quartz 批次消费者。运行页通过租约检查退出，保留进度供恢复；必要时通过原批次暂停接口停止存量工作。
7. 回滚保留新增表、证据、检查点和资金流水，不删除真实账证。未产生新退款流水前，可停消费者后回退兼容旧二进制。已产生差额账证时，停止新旧同步、结算和解冻消费，先修复或验证旧版本能正确理解差额，避免旧全额扣回流程重复扣款；禁止直接 SQL 修余额。

离线结构检查：`python -m unittest script.test.test_order_automation_schema -v`；版本文件核对：`python script/update_schema_version.py --status`。这些检查不能代替真实迁移验证。本次授权升级另有 MySQL 隔离重复执行、业务库独立连接结构核验及金额校验的实际证据。

## 监控与验收

原订单同步监控页及 `/admin-api/cps/order/sync/metrics` 新增按平台/供应商的最近成功时间、可靠水位、活动积压、拉取/新增/更新/跳过、归因率、待归因/冲突、退款处理/隔离、重试与失败原因。长期无成功、延迟、重试耗尽、异常积压和冲突产生分类告警；同一告警按小时抑制重复日志。主动暂停/取消的窗口不算活动积压。部署方应把 `CPS_ORDER_SYNC_ALERT` 等结构化日志接入现有告警接收渠道。

自动生成工作、分页原子提交、并发抢占、归因/订单乱序、退款重放和真实资金事务测试使用 H2 隔离环境；平台适配器用固定响应验证。现有合法配置只用于只读上游探测。详细命令、结果、脱敏响应、权限及样本缺口见 [验证记录](order-automation-validation.md)。

京东需给当前推客授权 Key 开通 `jd.union.open.order.row.query` 订单行查询权限，当前错误 `1002006`；不能用换凭证或商品连接测试代替修复授权。其他平台成功探测均为零条，仍缺实际订单、多商品、可信回传标识、部分退款、撤销和结算后退款样本。唯品会当前活跃供应商是好单库，官方独立售后虽能只读查询，但不会跨供应商合并原订单归属或自动切换生产配置。

## 修改文件导航

| 范围 | 主要文件 |
| --- | --- |
| 生产、锁、调度、恢复 | `CpsOrderAutomationJob`、`CpsOrderAutomationService`、`CpsOrderSyncWindowExecutor`、`CpsOrderSyncLockService`、`CpsOrderSyncBatchServiceImpl`、`CpsOrderSyncJob`、`CpsOrderSyncFailureRecoveryServiceImpl`、`TenantJobAspect` |
| 订单与归因 | `CpsOrderServiceImpl`、`CpsOrderAttributionRetryService`、`CpsPromotionAttributionService`、`CpsGoodsServiceImpl`、相关 DO/Mapper 和运营请求 VO |
| 售后与资金 | `CpsOrderRefundSyncService`、`CpsAfterSaleDTO`、`CpsOrderRefundEventDO/Mapper`、`CpsRebateAssetServiceImpl`、`CpsRebateSettleServiceImpl`、`CpsRebateRecordDO` |
| 供应商 | JD official/Dataoke、VIP official/Haodanku、CSJ、Meituan official、`JdOrderSemantics` 及公共分页适配 |
| 监控与策略 API | `CpsOrderController`、`CpsOrderSyncPolicyReqVO`、`CpsOrderSyncMonitoringService/Mapper`、`frontend/admin-vue3/src/api/cps/order.ts`、`views/cps/order/sync-monitor/index.vue` |
| 迁移与配置 | `backend/sql/module/cps-all.sql`、`cps-update.sql`、全局版本记录、`application.yaml`、版本工具及引用 |
| 回归 | 新增自动调度/窗口/监控/退款 H2 测试、订单/返利/四平台回归、两组前端契约、只读探针和诊断证据 |

本次保留工作区原有活动中心、淘宝、AI 文档与其他前端修改，没有自动提交、清理索引或删除无关未跟踪文件。
