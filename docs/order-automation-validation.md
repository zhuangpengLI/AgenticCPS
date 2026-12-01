# 订单自动化验证记录

验证日期：2026-11-26，Asia/Shanghai。

后续状态更新：用户授权的业务库升级已于 **21:29** 完成，数据库现为 **v2.1.15**，详见 [迁移记录](diagnostics/2026-11-26-cps-v2.1.15-migration.md)。下文 15:56、21:05 的 v2.1.14 状态是升级前的历史只读证据。

## 验收边界

验证分成两部分：隔离环境内证明自动生产任务、分页入库、归因、退款和返利幂等；使用现有账号进行上游只读查询，证明当前接口权限及真实响应适配。上游零条响应不能证明真实订单已落库、归因或退款完成，Quartz 执行成功也不能代替业务同步成功。

现有本地 profile 指向远程业务库 `106.75.236.70/cps`。本次验证不启动连接该库的新 Spring 实例、不执行生产同步、不调整资产、不替换凭据，也不执行全量初始化 SQL。数据库运行状态证据只读获取。

截至 **15:56** 的[再次只读复核](diagnostics/2026-11-26-order-automation-runtime-after.json)：本机 `48080` 健康检查为 `UP`，运行进程 PID 为 `26536`；同库两个 Quartz 实例仍有心跳。Quartz 仍只有淘宝主同步、批次消费及暂停的 Jutuike 处理器。新 `CpsOrderAutomationJob` 使用 Spring 定时器，本来就不需要 Quartz 注册，不能以 Quartz 清单断定其是否加载。数据库仍登记 `v2.1.14`；既有 `cps_order_sync_policy` 为空，且仅有旧字段，新的时间类型/频率/分页等策略字段尚未迁移；`cps_order_refund_event` 尚不存在。这些结构证据表明运行库尚不具备本次新链路条件，本地实现不能被描述为已经部署到该运行库。

## 修复前现场

详见 [运行现场复核](diagnostics/2026-11-26-order-automation-runtime-verification.md) 和 [结构化证据](diagnostics/2026-11-26-order-automation-runtime-before.json)。

| 平台 | 运行库当前供应商 | 既有自动覆盖 | 真实订单样本 |
| --- | --- | --- | --- |
| 京东 | official | 无 | 无 |
| 唯品会 | haodanku | 无 | 无 |
| 抖音 | csj | 无 | 无 |
| 美团 | official | 无 | 无 |

淘宝原有 `cpsOrderSyncJob` 参数限定淘宝；现有批次执行器仅消费既有工作。运行库存在两个新鲜 Quartz 实例，验证必须覆盖并发领取与检查点保护。CPS 数据库登记版本为 `v2.1.14`。这些是改动前现场事实，不代表本地新实现已经部署。

**21:05 最终复核**的[只读证据](diagnostics/2026-11-26-order-automation-runtime-final.json)仍显示：健康状态 `UP`、结构版本 `v2.1.14`、租户 1 策略 0 条，订单只有淘宝 18 条。该复核只读配置、调度、表结构和计数，没有触发同步业务。

## 确定性验证范围

主验证应保留测试命令、Surefire 汇总及构建日志，至少覆盖以下边界：

| 行为 | 相关测试 |
| --- | --- |
| 无人工触发生产增量/补偿工作、租户平台策略 | `CpsOrderAutomationPolicyTest`、`CpsOrderAutomationDbTest` |
| 固定上界、分页/游标、失败恢复、事务提交与水位 | `CpsOrderSyncWindowExecutorTest`、`CpsOrderSyncPageServiceImplTest`、`CpsOrderSyncFailureRecoveryServiceImplTest` |
| 多实例领取、平台锁、检查点并发 | `CpsOrderSyncWindowClaimDbTest`、`CpsOrderSyncCheckpointMapperDbTest` |
| 多商品身份、过期快照、归因冲突与可信 token | `CpsOrderServiceImplTest`、`CpsPromotionAttributionServiceTest` |
| 平台实际时间字段、空页语义、独立售后适配 | 四平台供应商客户端测试及 `AbstractApiVendorClientOrderSyncTest` |
| 财务幂等、部分退款、退款撤销、失败重放 | 隔离退款业务测试及返利资产回归测试；以最终 Surefire 实际类清单为准 |
| 租户失败传播、业务失败不能伪装任务成功 | `TenantOrderSyncFailureTest`、`CpsOrderSyncJobTest` |

本机 IntelliJ JPS 同时重新写入原 checkout 的 `target/classes`，曾导致 Maven 编译与测试编译互相干扰。验证构建使用独立 `.omx/validation/order-automation` 快照，以最终构建日志为依据。原运行服务不因此被停止。

## 上游只读探测方法

运营推广入口另有独立回归：`E2E_SKIP_WEB_SERVER=true pnpm exec playwright test e2e/cps-promotion-identity.contract.spec.ts --workers=1 --reporter=list`。该契约验证真实 API 模块发送参数及四个页面的身份输入边界；修复前 7 项失败，修复后 **7 项通过**。三种运营转链请求不发送 `memberId/userId/tenantId`，后台请求对象禁止携带会员身份；会员自动归因仍由 App/MCP 的可信登录上下文生成。运营推广页已移除会员选择和默认缓存会员。目标 API/页面及该测试通过 ESLint。此处是参数/页面契约验证，未宣称真实浏览器下单完成。

监控页追加 `cps-order-sync-monitor.contract.spec.ts`，直接编译并 SSR 渲染实际页面，只将 Element Plus 容器替换为语义 HTML，验证四平台供应商、最近成功/水位、积压重试、归因率、退款数量和告警内容；另验证监控 GET 请求地址。测试先发现唯品会、美团中文标签缺失，再补齐标签和手动补偿平台选项。两组契约合并执行 **9 项通过**；监控页面及 `src/api/cps/order.ts` 的目标 ESLint 无错误、无警告，页面 SFC 编译通过。

工具为 [Python 入口](../script/probe_order_sync_readonly.py) 和 [Java 探针](../script/diagnostics/OrderSyncReadOnlyProbe.java)。Python 读取既有数据库配置，使用只读事务获取当前启用供应商；凭据仅在进程内及 Java stdin 中传递。Java 只构造平台客户端，不加载 Spring，不调用订单、资产或结算业务服务；临时编译输出使用系统临时目录，避免修改仓库的 `target`。

从既有 Java classpath 参数文件运行；`--classes-root` 将项目 `target` 类路径映射到隔离 backend 快照，SDK 与外部依赖仍复用已安装文件：

```powershell
python script/probe_order_sync_readonly.py `
  --classpath-args <既有classpath参数文件> `
  --classes-root F:/ai/AgenticCPS/.omx/validation/order-automation/backend `
  --java-home C:/Users/zhuangpengli/.jdks/corretto-25.0.5 `
  --output docs/diagnostics/2026-11-26-order-automation-live-after.json
```

京东统一时间类型与授权分别验证：

```powershell
python script/probe_order_sync_readonly.py <上述公共参数> `
  --platform jd --query-types 1,4 `
  --output docs/diagnostics/2026-11-26-order-automation-jd-clocks-after.json
```

唯品会官方供应商已存在合法配置时，可直接读取其配置进行官方订单/售后查询，不切换现用供应商：

```powershell
python script/probe_order_sync_readonly.py <上述公共参数> `
  --platform vip --vendor official --query-types 1,4 `
  --output docs/diagnostics/2026-11-26-order-automation-vip-official-after.json

python script/probe_order_sync_readonly.py <上述公共参数> `
  --platform vip --vendor official --refund --refund-time-type 1 `
  --output docs/diagnostics/2026-11-26-order-automation-vip-refund-after.json
```

`refund-time-type` 是唯品会售后接口原生 `searchType`，与项目统一订单 `queryType` 分开记录。SDK 探针输出的 `clientRequestId` 只表示本地生成的请求关联 ID，不能冒充上游返回的 request ID。输出中只保留接口名、时间参数、业务码、请求 ID、列表数量和分页状态，数组商品/订单内容不输出。

## 修复后真实只读结果

以下调用使用当前合法配置、隔离快照编译的客户端和固定上界的一小时窗口；没有订单业务持久化或资产变更。

| 平台/供应商 | 实际查询映射或接口 | 真实结果 |
| --- | --- | --- |
| 京东/official | `jd.union.open.order.row.query`，统一创建 `1`→原生 `type=1`，统一更新 `4`→原生 `type=3` | 两种时间均返回 `1002006 授权key无权限或错误`，映射错误已修，权限仍阻塞 |
| 唯品会/haodanku | `/vip_union_order_list`，统一更新→`date_type=4` | `200 success`，空 `list`、`min_id=2`，现 `hasMore=false`，不再把递增页标误判为有下一页 |
| 抖音/csj | `/order/search`，统一更新→`time_type=update` | `code=0`，空 `orders`、`hasMore=false` |
| 美团/official | `/query_order`，统一更新→`queryTimeType=2` | 外层与业务层 `code=0`，空 `dataList`、`hasMore=false` |
| 唯品会/official（补充，未切换现用供应商） | `UnionOrderV2Service.orderList`，创建使用 `orderTimeStart/End`，更新使用 `updateTimeStart/End` | 两种时间均 SDK 正常返回，0 条、`hasMore=false` |
| 唯品会/official 独立售后 | `UnionOrderV2Service.refundOrderList`，独立 `searchType=0/1/2` | 三种时钟均 SDK 正常返回，0 条、`hasMore=false`；没有真实退款样本 |

四平台现用供应商证据：[active vendors](diagnostics/2026-11-26-order-automation-live-after.json)。京东时间与权限证据：[JD clocks](diagnostics/2026-11-26-order-automation-jd-clocks-after.json)。京东创建请求 ID `o_06552eef_mwwzc5f8_63908565`，更新请求 ID `o_064e3d2a_mwwzc5s0_64000162`，可供平台排查订单授权。

**21:10 使用最终编译源码复测**：[最终四平台只读响应](diagnostics/2026-11-26-order-automation-live-final.json)。京东明确保留结构化 `UPSTREAM_REJECTED / 1002006`，更新时间原生 `type=3`，上游请求 ID `o_065e54c8_mwxkm12b_66949204`；唯品会好单库、抖音、美团仍正常返回零条且终止分页。最新复测没有业务持久化。

唯品会官方证据：[正向订单](diagnostics/2026-11-26-order-automation-vip-official-after.json)、[售后时钟 0](diagnostics/2026-11-26-order-automation-vip-refund-0-after.json)、[售后时钟 1](diagnostics/2026-11-26-order-automation-vip-refund-1-after.json)、[售后时钟 2](diagnostics/2026-11-26-order-automation-vip-refund-2-after.json)。官方售后时钟 1/2 于 15:54 补测，其他探测于 11:14—11:16 进行；每个证据文件保留准确时间窗和时间戳。

本轮所有成功查询都为零条。因此真实多商品订单、付款/结算乱序更新、会员归因以及部分/全额/撤销退款，仍以隔离确定性测试证明实现行为；真实订单样本验收没有被零条结果替代。

## 真实样本与授权缺口

- 京东已有 `appKey`、`appSecret`、`authToken`、`authKey`，修复前 `type=4` 返回 `400 参数错误`。映射修复后的权限结果必须另查，不能以字段非空认定授权有效。
- 四平台当前缺少真实本地订单样本，因此多商品首次入库、付款/结算更新、真实会员回传及退款不能在生产资产域补测；应由平台订单沙箱或隔离导入的合法脱敏样本补齐。
- 对无法证实包含退款明细、稳定售后身份、更新时间或金额语义的供应商，保留能力限制和隔离原因，不能由正向订单无异常推断独立售后覆盖完整。
- 任何缺权限接口均记录具体接口、平台错误码和请求 ID，集中处理授权，不改写现有生产凭据。

## 最终本地验证结果

| 检查 | 实际结果与证据 |
| --- | --- |
| 完整 CPS 模块测试及依赖编译 | **1144 项，0 失败，0 错误，0 跳过，BUILD SUCCESS**；[完整日志](diagnostics/2026-11-26-order-automation-acceptance-green.log)、[汇总](diagnostics/2026-11-26-order-automation-backend-summary.json) |
| 自动执行与持久分页 | `CpsOrderAutomationDbTest` 自动启动、创建并完成工作；`CpsOrderSyncWindowExecutorDbTest` 验证已提交第一页后第二页失败、另一个 owner 接续、固定时间范围、分页预算及限流让出 |
| 批量生产与事务 | `CpsOrderSyncBatchDbTest` 验证实际批量执行、租户填充、外层事务回滚和生产失败回滚；单测覆盖 CSJ 21,600 个历史窗口使用一批强类型写入 |
| 真实隔离资金事务 | `CpsRebateAssetRefundIntegrationTest` 的 4 项使用真实资产服务和 6 类真实 Mapper，验证部分/多次退款、重放、撤销、冻结净额、欠款、分账回滚与租户隔离；只有规则/开关被模拟 |
| 归因、退款与旧任务回归 | 完整模块覆盖可信归因、冲突、过期快照、相同时间冲突隔离、售后无时间证据恢复、旧检查点下界恢复及 SQL NULL 真正落库 |
| 前端契约复跑 | **9 项通过**；[最终日志](diagnostics/2026-11-26-order-automation-frontend-final-contract.log)；真实监控 SFC 的 SSR 与 API 传输契约，不冒充真实浏览器下单 |
| 前端目标 ESLint | 11 个测试/API/页面文件，**0 错误、0 警告**；[最终日志](diagnostics/2026-11-26-order-automation-frontend-final-eslint.log) |
| SQL 升级结构契约 | **5 项通过**；[日志](diagnostics/2026-11-26-order-automation-schema-green.log)，包括旧策略表条件升级、版本记录最后写入、退款角色和毫秒限流精度 |
| 全仓前端类型检查 | **未通过**：742 条 `error TS` 诊断；[原始结果](diagnostics/2026-11-26-order-automation-frontend-typecheck.log)。本次订单监控和推广修改相关文件未出现在诊断中。没有据此宣称全仓类型检查通过 |

自动调度测试使用模拟平台响应及分页业务边界；资金集成测试使用专用 H2 数据库。二者共同验证后台组合边界，但没有把真实上游零订单响应当作完整生产业务端到端验收。独立 MySQL 迁移执行及新服务连接真实库的启动没有运行，部署前仍须按迁移步骤核对实际列、索引与版本。

最终全量验证前，对 **4766 个当前后端文件进行内容哈希核对**，包含已提交和未提交源码；测试后再次确认没有漂移。最初仅复制 Git 未提交修改的快照漏掉了期间的新提交，产生过一次旧快照失败；该轮不计入最终验收。最终结果以 `acceptance-green.log` 为准。

实际后端命令（在内容已校验的独立快照中，避免 IDE 同时重写原 `target`）：

```powershell
$env:JAVA_HOME='C:/Users/zhuangpengli/.jdks/corretto-25.0.5'
$env:PATH="$env:JAVA_HOME/bin;$env:PATH"
$env:MAVEN_OPTS='-Xmx1536m'
$mvn='C:/Users/zhuangpengli/.m2/wrapper/dists/apache-maven-3.9.11-bin/6mqf5t809d9geo83kj4ttckcbc/apache-maven-3.9.11/bin/mvn.cmd'
& $mvn -f F:/ai/AgenticCPS/.omx/validation/order-automation/backend/pom.xml `
  -pl qiji-module-cps/qiji-module-cps-biz -am test `
  '-Dtest=com/qiji/cps/module/cps/**/*Test.java' `
  '-Dsurefire.failIfNoSpecifiedTests=false' `
  '-DargLine=-Xmx768m -XX:+UseSerialGC -Djdk.net.unixdomain.tmpdir=F:/ai/AgenticCPS/.omx/socket-tmp'
```

常规环境可以在 `backend` 目录执行同样的 `-pl/-am/test` 参数。前端在 `frontend/admin-vue3` 执行：

```powershell
$env:E2E_SKIP_WEB_SERVER='true'
pnpm exec playwright test e2e/cps-order-sync-monitor.contract.spec.ts e2e/cps-promotion-identity.contract.spec.ts --workers=1 --reporter=list
pnpm ts:check
```

结构契约命令：`python -m unittest script.test.test_order_automation_schema -v`；部署、迁移、启停、回滚和主要文件清单见 [交付说明](order-automation-deployment.md)。上述功能验证阶段没有执行生产迁移；后续用户授权的 v2.1.15 增量升级已单独核验并记录，没有修改平台凭证或调用真实会员资产接口。
