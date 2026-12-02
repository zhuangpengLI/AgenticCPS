# AgenticCPS 支持平台与 API 供应商接入指南

> 本文以当前代码实现（`backend/qiji-module-cps`）为唯一事实来源，完整记录系统支持的 CPS 平台适配器、官方直连与第三方聚合 API 供应商能力矩阵、分平台申请资质与准入细则，以及双通道演进路线。

## 一、架构说明

AgenticCPS 采用 **“平台适配器（`CpsPlatformClient`）+ 供应商客户端（`CpsApiVendorClient`）”** 双层解耦架构：

- **8 大原生平台适配器**（`CpsPlatformCodeEnum`）：`taobao`、`jd`、`pdd`、`vip`、`douyin`、`meituan`、`eleme`、`didi`。
- **5 大已实现第三方聚合供应商**：`dataoke`（大淘客）、`haodanku`（好单库）、`dingdanxia`（订单侠）、`jutuike`（聚推客）、`csj`（抖音穿山甲电商联盟）。
- **主备供应商路由与热切换**：支持在管理后台「平台配置中心」按平台配置主/备供应商、主供应商切换、失败兜底与多供应商默认推广位。

> **代码现状说明**：
> - `CpsVendorCodeEnum` 中预留的 `miaoyouquan`（喵有卷）与 `shihuizhu`（实惠猪）目前**尚未实现**对应的 `VendorClient` 客户端类。
> - **同程旅行**暂无独立 `CpsPlatformCodeEnum` 与官方适配器，当前通过**聚推客联盟 (`jutuike`)** 活动通道聚合覆盖。

---

## 二、全平台与 API 供应商能力矩阵

### 2.1 官方直连平台矩阵

| 平台 / 渠道 | 平台标识 | 接入实现（代码锚点） | 支持级别 | 商品/选品搜索 | 查券/解析 | 推广转链 | 订单同步 | 官方活动拉取 | 专属接入文档 |
| :--- | :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :--- |
| **淘宝联盟官方** | `taobao` | `TaobaoOfficialVendorClient`（TOP OpenAPI） | 原生支持 | ✅ | 支持内容解析（适配器路由） | ✅ | ✅ | ✅ | [淘宝官方接入指南](./taobao-official-api-integration.md) · [API 全量目录](./taobao-union-shangou-api-catalog.md) |
| **京东联盟官方** | `jd` | `JdOfficialVendorClient` + `JdOfficialExtendedClient` / `JdOfficialManagementClient`（JOS SDK） | 原生支持 | ✅（含京粉/猜你喜欢/选品库） | ✅（查券/链接解析） | ✅（三模式 + 礼金券） | ✅（明细行 + 礼金订单） | ✅（官方活动拉取与转链） | [京东官方集成指南](./jd-official-api-integration.md) |
| **唯品会官方** | `vip` | `VipOfficialVendorClient`（VOP SDK 2.0） | 原生支持 | ✅ | 支持内容解析（适配器路由） | ✅ | ✅ | — | 后台直接配置 VOP `appKey`/`appSecret` |
| **拼多多官方** | `pdd` | `PddOfficialVendorClient`（多多客 DDK） | 原生支持 | ✅ | 支持内容解析（适配器路由） | ✅ | ✅ | — | 后台直接配置 DDK 凭证 |
| **抖音官方百应** | `douyin` | `DouyinOfficialVendorClient`（巨量百应 / 抖客） | 原生支持 | ✅ | — | ✅ | ✅ | — | [抖音百应官方指南](./douyin-official-api-integration.md) |
| **美团联盟官方** | `meituan` | `MeituanOfficialVendorClient`（Shepherd Gateway） | 原生支持 | ✅ | — | ✅ | ✅ | — | [美团官方接入指南](./meituan-official-api-integration.md) |
| **淘宝闪购官方** | `eleme` | `ElemeOfficialVendorClient`（TOP OpenAPI） | 原生支持 | ✅ | — | ✅ | ✅ | ✅ | [淘宝闪购官方指南](./taobao-shangou-official-api-integration.md) |
| **滴滴出行官方** | `didi` | `DidiOfficialVendorClient`（仓内 `qiji-module-cps-sdk-dunion`） | 原生支持 | ✅（活动/商品） | — | ✅（H5/小程序/海报） | ✅ | ✅（活动推广） | [滴滴 DUnion SDK 指南](./didi-union-sdk-usage-configuration.md) |

### 2.2 第三方聚合供应商能力矩阵

| API 供应商 | 供应商标识 | 覆盖平台 | 支持级别 | 已实现能力（按代码实现核对） | 准入门槛 | 专属接入文档 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **大淘客开放平台** | `dataoke` | `taobao` / `jd` / `pdd` | 聚合代理（原生支持） | 淘宝：商品搜索、热搜/联想/榜单、口令/链接解析、查券、高佣转链、订单同步、活动拉取；京东/拼多多：商品搜索、转链、订单同步 | 🟢 零门槛（个人/企业实名即用） | [大淘客高效转链与归因](./dataoke-high-efficiency-link-attribution.md) · [大淘客搜索与商品广场](./dataoke-search-page-implementation.md) |
| **好单库开放平台** | `haodanku` | `taobao` / `jd` / `pdd` / `vip` / `eleme` + 多平台活动 | 聚合代理（原生支持） | 淘宝/京东/拼多多/唯品会：商品搜索、转链、订单同步（支持游标分页与外部历史参考）；淘宝闪购 (`eleme`)：仅部分支持（转链、订单、连接测试，不含常规商品搜索）；活动拉取覆盖淘宝/京东/拼多多/抖音/美团 | 🟢 低门槛（APIKey 实名即用，京东转链需填 `unionId` 与三段式 PID） | [大淘客/好单库/聚推客配置指南](./cps-vendor-onboarding-dataoke-haodanku-jutuike.md) · [好单库接口测试指南](./大淘客与好单库配置及接口测试指南.md) |
| **订单侠开放平台** | `dingdanxia` | `taobao` / `jd` / `pdd` / `vip` | 聚合代理（原生支持） | 淘宝/京东/拼多多/唯品会：商品搜索、口令/链接内容解析、推广转链、订单查询、连接测试 | 🟢 低门槛（实名注册获取 APIKey 与各平台授权） | 后台「平台配置中心 / 供应商配置」选择 `dingdanxia` |
| **聚推客联盟** | `jutuike` | 活动聚合（覆盖美团、饿了么、滴滴、同程出行、电影票、话费/电费、淘宝、京东、拼多多、唯品会、抖音等） | 聚合代理（活动与订单原生支持） | 活动列表拉取（`/union/act_list`）、一键活动转链（`/union/act`，支持 `sid` 会员归因）、统一订单同步（`/union/orders`） | 🟢 零门槛（个人/企业实名生成 APIKey） | [大淘客/好单库/聚推客配置指南](./cps-vendor-onboarding-dataoke-haodanku-jutuike.md) |
| **抖音穿山甲电商联盟** | `csj` | `douyin` | 官方聚合（原生支持） | 抖音商品检索（`/product/search`）、高佣转链（`/product/link`）、28733 协议订单明细（`/order/search`）、官方活动接口 | ⚠️ API 分级准入（搜索与转链需媒体备案/流量达标） | [穿山甲电商联盟接入指南](./douyin-csj-api-integration.md) |

---

## 三、分平台申请资质与准入细则

### 3.1 电商官方直连平台

- **京东联盟官方 (`official:jd`)**
  - **注册入口**：[京东联盟](https://union.jd.com/) · [京东开放平台 (JOS)](https://open.jd.com/)
  - **资质门槛**：支持个人或企业主体；需具备工信部 ICP 备案网站、已上架 App（含软著）或达标社交媒体渠道备案。审核通过后获取 `appKey`、`appSecret`。
  - **核心能力**：商品查询、京粉精选、猜你喜欢、优惠券校验、三模式转链（`common`/`social`/`tool`）、官方活动拉取与转链、增量订单明细行（`order.row.query`）、礼金订单合并（`order.bonus.query`）、远程推广位/PID 创建与渠道关系 ID 同步。
  - **配置提示**：后台填写 `appKey`、`appSecret`、`defaultAdzoneId`（三段式 PID：`unionId_siteId_adzoneId`），可选 `authToken`。详见 [《京东联盟官方 API 集成》](./jd-official-api-integration.md)。

- **淘宝联盟官方 (`official:taobao`)**
  - **注册入口**：[阿里妈妈·淘宝联盟](https://pub.alimama.com/) · [淘宝开放平台 (TOP)](https://open.taobao.com/)
  - **资质门槛**：阿里妈妈实名账户，具备备案网站、已上架 App 或认证小程序等媒体资质；高阶工具商/渠道管理接口（`relationId`/`specialId`）需企业法人主体并申请对应 TOP 商业权限包。
  - **核心能力**：物料搜索、淘口令生成、高佣转链、官方活动拉取、增量订单同步、渠道关系精细化归因。
  - **替代建议**：个人或初创团队暂无高阶权限包时，可将供应商切换为大淘客、好单库或订单侠。详见 [《淘宝联盟官方 API 接入说明》](./taobao-official-api-integration.md)。

- **唯品会官方 (`official:vip`)**
  - **注册入口**：[唯品会联盟](https://union.vip.com/) · [唯品会开放平台 (VOP)](https://vop.vip.com/)
  - **资质门槛**：支持个人或企业实名入驻开发者中心，创建应用获取 `appKey`、`appSecret`；采用 VOP 2.0 / HMAC-MD5 协议，无硬性软著或保证金要求。
  - **核心能力**：品牌特卖商品检索、单品与活动高佣转链、实时订单同步与售后退款追踪、连接检测。

- **拼多多官方 (`official:pdd`)**
  - **注册入口**：[多多进宝](https://jinbao.pinduoduo.com/) · [多多客开放平台](https://open.pinduoduo.com/)
  - **资质门槛（⚠️ 需缴纳保证金）**：需提交企业或个体工商户营业执照、推广场景说明与备案域名，并按接口权限包缴纳平台风险保证金。
  - **降级方案**：可将拼多多供应商配置为好单库、大淘客或订单侠，免保证金跑通搜索、转链与订单同步。

- **抖音官方百应 / 抖客 (`official:douyin`)**
  - **注册入口**：[巨量百应](https://buyin.jinritemai.com/) · [抖店开放平台](https://op.jinritemai.com/)
  - **资质门槛（⚠️ 准入门槛极高）**：仅限中国大陆企业法人；须具备与企业主体完全一致的计算机软件著作权与工信部 ICP 备案，提交《系统功能说明书》并通过百应机构/抖客服务商认证。详见 [《抖音电商联盟官方 API 接入指南》](./douyin-official-api-integration.md)。

### 3.2 本地生活与出行场景平台

- **美团联盟官方 (`official:meituan`)**
  - **注册入口**：[美团联盟媒体平台](https://media.meituan.com/) · [美团开放平台](https://openapi.meituan.com/)
  - **资质门槛**：企业法人营业执照、媒体资产合规备案（自有 App 需软著 + 上架证明 + App ICP；小程序/公众号需主体认证）及合规开票纳税人资质。
  - **核心能力**：外卖/闪购/到店团购卡券选品、自动化转链、Deeplink/小程序唤起、增量订单同步与佣金结算。详见 [《美团联盟官方 API 接入与资质申请指南》](./meituan-official-api-integration.md)。

- **淘宝闪购官方 (`official:eleme`)**
  - **注册入口**：[淘宝开放平台 (TOP)](https://open.taobao.com/) · [阿里妈妈](https://pub.alimama.com/)
  - **资质门槛**：企业法人执照、实名企业淘宝账号、企业对公账户与媒体资产备案，并开通“阿里本地生活媒体分销”权限包。
  - **核心能力**：官方活动拉取与转链（如天天领红包、品类会场）、商户单店选品推广、正向分销订单同步及 `sid` 精细化会员归因。详见 [《淘宝闪购官方 OpenAPI 接入指南》](./taobao-shangou-official-api-integration.md)。

- **滴滴出行官方 (`official:didi`)**
  - **注册入口**：[滴滴出行联盟 (DUnion)](https://union.didi.cn/)
  - **资质门槛**：支持个人与企业注册，创建媒体渠道与推广位（`promotionId`），获取官方 `App-Key` 与 `accessKey` 签名密钥。
  - **核心能力**：基于仓内 `qiji-module-cps-sdk-dunion` 直连，支持打车/加油/代驾等活动推广、H5 链接、微信小程序路径/海报生成及订单增量同步。详见 [《滴滴联盟 DUnion SDK 使用与配置》](./didi-union-sdk-usage-configuration.md)。

- **同程旅行（聚合接入说明）**
  - **官方说明**：[同程分销联盟](https://union.ly.com/) 与 [同程开放平台](https://open.ly.com/) 接口需人工评估业务场景与出票量后定向开通，仓库当前**未实现**独立的同程官方适配器。
  - **推荐接入**：直接通过 **聚推客联盟 (`jutuike`)** 活动通道零门槛接入同程机票、酒店、火车票等活动转链与统一订单结算。

### 3.3 第三方聚合与官方聚合平台

- **大淘客 (`dataoke`)**：个人/企业零门槛实名入驻；覆盖淘宝超选库/热搜/联想/榜单/查券/高效转链/订单/活动，以及京东/拼多多搜索、转链与订单。
- **好单库 (`haodanku`)**：个人/企业低门槛接入；覆盖淘宝/京东/拼多多/唯品会全网搜索、跨平台比价、转链、订单（含游标分页与外部历史参考），以及淘宝闪购转链/订单和全平台活动同步。
- **订单侠 (`dingdanxia`)**：覆盖淘宝/京东/拼多多/唯品会四大电商的商品搜索、内容/口令解析、推广转链与订单同步，可作为独立主通道或主备容灾通道。
- **聚推客 (`jutuike`)**：个人/企业零门槛接入；专注美团外卖、饿了么、滴滴/高德打车、电影票、话费/电费、同程旅行、电商大促等 CPS/CPA 活动聚合转链（支持 `sid` 归因）与统一订单同步。
- **抖音穿山甲电商联盟 (`csj`)**：[穿山甲媒体管理平台](https://www.csjplatform.com/)。企业或个体工商户实名认证后可调用订单查询（`/order/search`）；商品搜索与转链受权限保护（未达标返回 `100011`），需提供主流应用市场上架证明或签署《媒体流量备案登记表》审核，且执行 V1-V4 等级考核（近 30 天退货退款率 $\le 40\%$）。详见 [《穿山甲电商联盟接口接入与资质指南》](./douyin-csj-api-integration.md)。

---

## 四、双通道选型与平滑演进路径

AgenticCPS「平台配置中心」支持**五步入驻向导（平台信息 → 供应商 → 推广位 → 返利配置 → 检测发布）**，并支持**主供应商切换**与**主备供应商智能兜底**。建议按业务发展阶段平滑演进：

```text
┌────────────────────────────────────────────────────────────────────────────┐
│                      阶段一：初创期 / 一人公司 / 快速验证                   │
│  首选组合：大淘客（淘宝）+ 好单库/订单侠（京东/拼多多/唯品会）+ 聚推客（活动）│
│  优势：零软著、零保证金，1 天内跑通选品、混合转链、订单同步与返利结算闭环    │
└────────────────────────────────────┬───────────────────────────────────────┘
                                     │ 业务量增长，具备企业主体与媒体资产
                                     ▼
┌────────────────────────────────────────────────────────────────────────────┐
│                      阶段二：成长期 / 团队运营 / 利润最大化                 │
│  升级组合：京东联盟官方 + 唯品会官方 + 美团联盟官方 + 淘宝闪购官方 + 滴滴官方│
│  优势：官方直连减少中间损耗、佣金收益最大化、支持官方活动与精细化渠道归因    │
└────────────────────────────────────┬───────────────────────────────────────┘
                                     │ 规模化并发，多通道高可用容灾
                                     ▼
┌────────────────────────────────────────────────────────────────────────────┐
│                      阶段三：成熟期 / 企业级全链路容灾                      │
│  完整架构：淘宝官方 + 拼多多官方（保证金）+ 抖音官方百应/穿山甲             │
│  路由策略：官方直连作为主通道，大淘客/好单库/订单侠/聚推客作为容灾备用通道   │
└────────────────────────────────────────────────────────────────────────────┘
```

---

## 五、相关专题文档索引

- [平台配置与供应商接入指南（大淘客 / 好单库 / 聚推客）](./cps-vendor-onboarding-dataoke-haodanku-jutuike.md)
- [大淘客与好单库配置及接口测试指南](./大淘客与好单库配置及接口测试指南.md)
- [淘宝联盟官方 API 接入与验收说明](./taobao-official-api-integration.md)
- [淘宝联盟 & 淘宝闪购官方 API 全量目录](./taobao-union-shangou-api-catalog.md)
- [淘宝闪购（阿里本地生活）官方 OpenAPI 接入指南](./taobao-shangou-official-api-integration.md)
- [京东联盟官方 API 集成与推广位管理](./jd-official-api-integration.md)
- [美团联盟官方 API 接入与资质申请指南](./meituan-official-api-integration.md)
- [滴滴联盟 DUnion SDK 使用与配置](./didi-union-sdk-usage-configuration.md)
- [抖音电商联盟（抖客/百应）官方 API 接入指南](./douyin-official-api-integration.md)
- [穿山甲电商联盟（抖音电商 CPS）接口接入与资质指南](./douyin-csj-api-integration.md)
- [大淘客搜索与商品广场](./dataoke-search-page-implementation.md)
- [大淘客高效转链与订单归因](./dataoke-high-efficiency-link-attribution.md)
- [全平台 CPS 归因机制、转链、订单同步与返利深度分析](./cps-platforms-attribution-link-order-rebate-analysis.md)
