# 淘宝联盟官方 API 接入、权限申请与验收说明

核对日期：2026-11-24（Asia/Shanghai）。适用项目：AgenticCPS；供应商：`official:taobao`。

> 2026-11-25 已重新核查账号权限与真实连通性，并经用户批准补齐本机出口 IP 白名单。最新结果、退款权限缺口及可提交工单的 requestID 见 [官方 API 连通性与权限缺口核查](diagnostics/2026-11-25-taobao-api-connectivity-audit.md)。下文保留 11 月 24 日的接入与验收记录。

本文依据淘宝联盟官方文档、当前登录应用的证书权限页面，以及本项目真实调用结果编写。**账号有权限、推广位有效、项目已经实现接口，是三个独立条件。**

本次最终验收：已补齐官方搜索客户端，使用新 PID 通过三家供应商连接检测，并已发布 `official` 为淘宝主供应商。发布后商品广场 API 以官方供应商和新版价格排序搜索，成功返回 2 个真实商品；后台页面已确认“淘宝联盟官方 / 主供应商 / 已启用”。转链和订单的权限及实现限制仍见下文。

## 1. 当前需要申请什么权限

搜索目前已经可用。要补齐“商品推广转链 + 常规订单追踪”，需要为当前 AppKey 开通下面两个 API 对应的调用权限：

| 能力 | 申请时提供的准确 API 名称 | 当前结果 | 申请说明 |
| --- | --- | --- | --- |
| 万能转链 | `taobao.tbk.dg.general.link.convert` | 真实调用返回 `code=11`、`isv.permission-api-package-limit` | 申请推广者万能转链能力；同时说明需要商品 ID 转链，以及是否需要链接/淘口令转链 |
| 常规正向订单明细 | `taobao.tbk.order.details.get` | 真实调用返回相同权限错误 | 申请推广者常规订单查询能力；如需渠道/会员运营订单，说明具体订单场景与可信关系 ID 来源 |

这两个能力对应的**当前正式权限包名称、权限包 ID 和本账号准入条件，公开文档与本账号可申请列表未能确认**。提交申请咨询时使用上表 API 全名，请官方明确对应权限包，避免按历史文章中的名称误申请。

万能转链的链接/淘口令输入能力存在邀约限制，并区分联盟推广链接和淘宝/天猫复制链接。指定优惠券的相关能力还存在 KA 限制。不能因为拥有商品搜索或淘口令生成权限，就认定拥有万能转链权限。[官方万能转链 API](https://developer.alibaba.com/docs/api.htm?apiId=65409)

订单 API 文档中的“不需要授权”指该接口不要求 OAuth `session`，**不等于 AppKey 不需要 API 权限**。[官方订单 API](https://jaq-doc.alibaba.com/docs/api.htm?apiId=43328)

## 2. 在哪里申请

### 2.1 当前后台的实际入口

本次已在登录状态下核实以下路径：

1. 打开[淘宝联盟开放平台](https://aff-open.taobao.com/)。
2. 点击 **进入后台 → 应用管理 → 对应应用的“管理” → 概览**。
3. 在 **APP证书 → 权限包** 查看已获得、申请中、可申请和未满足条件的权限包。
4. 对可申请的目标权限包，先点击“详情”核对包含的 API，再申请。

本次核对的应用与项目 `.env` 中 AppKey 一致，页面显示：已获得 **20** 个权限包，申请中 **0** 个，可申请 **1** 个，未满足条件 **0** 个。

唯一可申请项为 **淘宝客【下线勿用】【公用】店铺关联推荐（16292）**，页面明确标注接口已下线。它不能解决万能转链或订单查询问题，不应申请来代替目标权限。

### 2.2 目标权限没有出现在可申请列表时

使用实际后台入口：**工单支持 → 提交工单**，或打开[淘宝联盟官方工单入口](https://aff-open.taobao.com/#!/answer?id=1)。

本次在官方工单分类页核实：

| 诉求 | 建议选择的实际分类 | 页面依据 |
| --- | --- | --- |
| 咨询本账号如何申请权限、是否满足准入条件 | 平台业务 | 分类说明明确包含“API权限申请” |
| 万能转链权限或接口问题 | 基建类API | 分类说明包含商品/店铺转链、活动转链、淘口令等 |
| 常规订单查询问题 | 数据类API | 官方工单页面提供此分类；提交时明确写入目标 API 名称 |

这里只核对了入口和分类，未代为提交申请或工单。

官方新手指南还提供“开放门户 → 能力地图/解决方案 → 申请权限包”及“功能中心 → 具体能力 → 选择 AppKey → 申请”的路径；高级权限需邀约合作后开通。指南更新时间为 2023-02-01，操作时优先以当前账号后台实际界面为准。[官方新手指南](https://alimama.open.taobao.com/docV3.htm?docId=118970&docType=1&noHeader=1)

### 2.3 可复制的权限咨询内容

```text
标题：申请确认推广者万能转链与常规订单查询 API 权限

应用名称：<填写应用名称>
AppKey：<在官方工单内填写对应应用 AppKey>
业务场景：自有 CPS 商品推荐、推广链接生成、订单追踪及对账。

已验证：新版商品搜索 taobao.tbk.dg.material.optional.upgrade 可以正常调用。
待开通接口：
1. taobao.tbk.dg.general.link.convert
2. taobao.tbk.order.details.get

当前调用返回：code=11，sub_code=isv.permission-api-package-limit。
当前应用证书的可申请权限列表没有显示以上目标能力。

请确认：
1. 两个接口分别对应的当前权限包名称与权限包 ID；
2. 本账号/应用的申请条件、申请入口，以及是否需要邀约；
3. 万能转链的商品 ID、联盟链接、淘宝复制链接、淘口令输入是否分别需要权限；
4. 常规、渠道、会员运营订单是否需要分别申请，以及应提交哪些业务证明。

附件：脱敏错误响应、request_id 和发生时间；按官方要求补充应用说明。
```

不要在工单或截图中提交 AppSecret、签名原文或完整用户订单数据。

## 3. 当前应用已经具备的相关权限

以下名称与 ID 来自本次实际登录后台的证书页面，仅表示核对当时的应用状态：

| 权限包名称 | ID | 与本次接入的关系 |
| --- | --- | --- |
| 淘宝客【推广者】商品物料获取 | 27939 | 新版商品搜索/物料获取相关；新版搜索已经实测成功 |
| 淘宝客【推广者】物料搜索 | 16516 | 已获得；不能据此推断所有历史/新版搜索方法均可调用 |
| 淘宝客【推广者】物料精选 | 16518 | 选品物料相关 |
| 淘宝客【公用】淘口令生成 | 11655 | 淘口令生成已经实测成功 |
| 淘宝客【公用】物料信息查询 | 16189 | 商品简版详情已经实测成功 |
| 淘宝客【推广者】官方活动转链 | 18294 | 官方活动转链权限，不等于任意商品万能转链权限 |
| 淘宝客【推广者】新用户订单及数据查询 | 16188 | 拉新业务相关，不等于常规全部订单查询权限 |
| 淘宝客【公用】私域用户管理 | 14474 | 渠道/会员备案相关；不能用普通会员 ID 冒充官方关系 ID |

可在权限包“详情”中查看准确 API 列表。例如：[商品物料获取包](https://open.taobao.com/doc2/apiList.htm?scopeId=27939)、[新用户订单及数据查询包](https://open.taobao.com/doc2/apiList.htm?scopeId=16188)。

## 4. 项目中如何配置

### 4.1 凭证与推广位

本地凭证保存在根目录 `.env`，该文件被 Git 忽略：

```dotenv
TAOBAO_APP_KEY=<应用 AppKey>
TAOBAO_APP_SECRET=<应用 AppSecret>
```

根目录 `.env` **不会自动成为 Spring Boot 的淘宝供应商运行配置**。项目实际从 `cps_api_vendor` 读取配置，通过后台供应商/平台接入业务接口保存后才生效。

| 配置项 | 值或要求 |
| --- | --- |
| 平台编码 | `taobao` |
| 供应商编码 | `official` |
| 供应商类型 | `official` |
| 名称 | 淘宝联盟官方 |
| 网关 | `https://eco.taobao.com/router/rest` |
| AppKey / AppSecret | 与申请权限的应用一致 |
| 默认推广位 | 该账号的有效完整 PID，或数字 adzoneId |
| 主供应商 | 验证通过后选择 `official` 并发布 |

本次用户提供并已通过新版搜索实测的 PID：

```text
mm_10343758606_3420100257_116286950253
```

发给 TOP 的 `adzone_id` 为 PID 最后一段：`116286950253`。旧配置 `mm_44480323_46012675_116291900443` 曾被当前应用搜索接口拒绝，不能继续用于该应用的官方搜索验收。

### 4.2 平台接入工作台流程

进入 **联盟配置 → 平台配置中心 → 淘宝 → 接入工作台**：

1. API供应商：配置淘宝联盟官方凭证与有效推广位，并按实际意图启用该供应商。
2. 推广位：登记上述完整 PID；要作为平台默认推广位时，将其设为默认。
3. 主供应商：选择 `official`。大淘客、好单库可以继续作为备用配置。
4. 检测与启用：保存草稿，执行连接测试。
5. 测试通过后，按当前草稿版本及配置指纹发布并启用。

草稿修改并不等于运行配置已经切换；以页面“当前运行配置”和发布后回读结果为准。连接测试必须保留，不能通过增加虚假能力标记或强行改表绕过。

## 5. 官方请求协议与当前实现

当前实现入口：

- `backend/qiji-module-cps/qiji-module-cps-biz/src/main/java/com/qiji/cps/module/cps/client/official/taobao/TaobaoOfficialVendorClient.java`
- 复用签名器：`client/official/eleme/TaobaoTopSigner.java`。
- 配置加载：`CpsApiVendorServiceImpl`。
- 接入检测：`CpsPlatformOnboardingConnectionTester`。

当前官方客户端实现并声明 **商品搜索、连接检测**。它不声明推广转链、订单查询能力；这两项尚未实现的调用会明确报“不支持”，不会把空订单当同步成功。开通外部权限后仍需实现相应客户端、归因及分页契约测试，才能宣称项目功能可用。

TOP 调用使用 HTTPS POST 表单，请求公共参数包括 `method`、`app_key`、`timestamp`、`format=json`、`v=2.0`、`sign_method=md5` 和 `sign`。时间戳显式使用 `Asia/Shanghai`。MD5 签名规则为：排除 `sign` 和空值，按参数名排序，将 `secret + 参数名和值串 + secret` 以 UTF-8 求摘要，再转大写十六进制。[官方搜索 API 与公共参数](https://developer.alibaba.com/docs/api.htm?apiId=64759)

### 5.1 新版搜索

方法：`taobao.tbk.dg.material.optional.upgrade`。

本次实现使用 `q`、`adzone_id`、`page_no`、`page_size`、`material_id=80309`、`biz_scene_id=1`，并映射基础排序、价格、优惠券及类目筛选。新版价格排序字段为 `final_promotion_price_asc` / `final_promotion_price_des`。

响应集合路径：

```text
tbk_dg_material_optional_upgrade_response
  ├─ total_results
  └─ result_list.map_data[]
       ├─ item_id
       ├─ item_basic_info
       ├─ price_promotion_info
       └─ publish_info
```

新商品 ID 可能是加密字符串，不能按 Long 解析。搜索返回的价格为元；`income_rate` 已是百分比，并包含补贴。缺失价格、佣金保持空值，不伪造零值或通过价差推导优惠券。搜索快照不能用于返利结算。

### 5.2 将来补齐万能转链时的约束

- 商品 ID 输入使用 `item_id_list` 或 `item_dto`，不是顶层 `content`。
- URL/淘口令使用 `material_list` 或 `material_dto`，需核对对应邀约权限。
- `relationId → relation_id`，`specialId → special_id`；普通 `externalId` 不能冒充这两个归因字段。
- 每个转链结果项也有业务错误码；HTTP 200 或外层无错误，均不足以证明单项成功。
- 转链响应 `promotion_info_dto.promotion_price` 的单位为分；不能照搬搜索响应的元单位。
- 淘口令 API 只包装已有推广链接，不能替代带正确归因的商品转链。[官方转链契约](https://developer.alibaba.com/docs/api.htm?apiId=65409)

## 6. 实测结果与验收边界

| API | 实际结果 | 能证明什么 |
| --- | --- | --- |
| `taobao.tbk.dg.material.optional.upgrade` | 新 PID 成功返回商品；Java 新客户端连接与搜索实测通过 | 新版搜索、该 AppKey/PID 组合可用 |
| `taobao.tbk.item.info.get` | 成功返回 3 个已有选品商品详情 | 简版详情接口可用 |
| `taobao.tbk.tpwd.create` | 对已有官方推广链接成功生成非空口令 | 口令包装能力可用，不证明重新转链/会员归因 |
| `taobao.tbk.dg.general.link.convert` | `code=11`、权限不足 | 当前应用缺少本次请求所需调用权限 |
| `taobao.tbk.order.details.get` | `code=11`、权限不足 | 当前应用不能按该请求查询常规订单 |
| 旧 `taobao.tbk.dg.material.optional` | 权限不足 | 不应继续作为本项目官方搜索检测方法 |
| 旧 `taobao.tbk.uatm.favorites.get` | `code=22`、Invalid method | 不能使用这个旧方法验收当前选品能力 |

官方连接检测实际调用新版搜索，不用“详情成功”替代“搜索成功”。响应必须具有正确 envelope 和结果结构；`{}`、错误响应及权限失败均不能通过验收。

## 7. 常见错误处理

| 现象 | 原因与处理 |
| --- | --- |
| 供应商客户端至少需要一项真实业务能力 | 原淘宝官方客户端仅为骨架；需使用本次补齐的新版搜索实现，不能只改 capability 标记 |
| `code=15`、`sub_code=4`，推广位不存在 | 核对当前应用所属账号与 PID，发送 PID 最后数字段作为 adzoneId |
| `code=11`、`isv.permission-api-package-limit` | 接口权限问题；按准确 API 名称向官方申请咨询，不是重填 Secret 或补 OAuth token 就能解决 |
| `50001`，无结果 | 可能是样例商品失效或不可查；用有效商品重测，不能直接判定密钥错误 |
| HTTP 200，但功能失败 | 继续检查 `error_response`、业务结果码及关键字段 |
| 检查失败，却建议继续发布 | 已修正结果面板：整体成功且明确返回 `VENDOR_CONNECTION_OK` 才显示通过 |

不要把 `taobao.tbk.content.order.get.upgrade` 当作通用订单升级接口：其官方场景为 b站内容 ID 订单数据。`taobao.tbk.sc.order.details.get` 属需要用户授权的另一接入角色，也不能作为绕过推广者权限的替代。[b站订单接口](https://jaq-doc.alibaba.com/docs/api.htm?apiId=74319)、[服务商订单接口](https://jaq-doc.alibaba.com/docs/api.htm?apiId=43755)

## 8. 官方资料索引

- [用户指定的淘宝联盟官方文档中心](https://aff-open.taobao.com/#!/document)
- [官方新手指南与权限申请流程](https://alimama.open.taobao.com/docV3.htm?docId=118970&docType=1&noHeader=1)
- [官方后台应用管理入口](https://aff-open.taobao.com/developer/index.htm#/index)
- [官方提交工单入口](https://aff-open.taobao.com/#!/answer?id=1)
- [新版推广者物料搜索](https://developer.alibaba.com/docs/api.htm?apiId=64759)
- [推广者万能转链](https://developer.alibaba.com/docs/api.htm?apiId=65409)
- [推广者常规订单明细](https://jaq-doc.alibaba.com/docs/api.htm?apiId=43328)
- [商品简版详情](https://developer.alibaba.com/docs/api.htm?apiId=24518&scopeId=11655)
- [淘口令生成](https://developer.alibaba.com/doc2/apiDetail.htm?apiId=31127)

账号权限与申请规则会变化，本文中的权限数量和实测结果是上述核对日期的快照。未经当前官方页面证实的流量/成交量门槛，不作为本账号的确定申请条件。
