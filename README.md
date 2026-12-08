<p align="center">
  <img src="https://img.shields.io/badge/Spring%20Boot-4.1.2-blue.svg" alt="Spring Boot">
  <img src="https://img.shields.io/badge/Spring%20AI-2.0.1-6DB33F.svg" alt="Spring AI">
  <img src="https://img.shields.io/badge/Java-25-orange.svg" alt="Java">
  <img src="https://img.shields.io/badge/Vue-3.5-brightgreen.svg" alt="Vue">
  <img src="https://img.shields.io/badge/MCP-Model%20Context%20Protocol-blueviolet.svg" alt="MCP">
  <img src="https://img.shields.io/badge/License-AGPL--3.0-green.svg" alt="License">
</p>

<h1 align="center">AgenticCPS</h1>

<p align="center">
  面向一人公司和小团队的 CPS 联盟返利与智能导购平台<br/>
  聚合商品、优惠、推广、订单和返利资产，让运营与 AI Agent 共用一套能力底座
</p>

> 在线文档：[https://zhuangpengli.github.io/AgenticCPS-doc/](https://zhuangpengli.github.io/AgenticCPS-doc/)<br/>
> 代码仓库：[Gitee](https://gitee.com/zhuangpengli/AgenticCPS) · [GitCode](https://gitcode.com/lizhuangpeng/AgenticCPS) · [GitHub](https://github.com/zhuangpengLI/AgenticCPS)

快速部署请先阅读 [快速开始](./docs/快速开始.md)；模块位置和接口入口见 [项目地图](./docs/project-map.md)。

## 🌐 在线演示

欢迎在线体验 AgenticCPS 系统的完整功能：

| 平台端 | 演示入口 | 说明 |
| :--- | :--- | :--- |
| 💻 **管理后台** | [http://106.75.236.70/index](http://106.75.236.70/index) | 支持电脑端访问，体验平台配置中心、返利工具箱、选品库、运营工作台等完整后台功能 |
| 📱 **移动端 (H5)** | [http://106.75.236.70/h5/](http://106.75.236.70/h5/) | 支持手机浏览器直接访问/扫码，或电脑端使用 F12 移动端模式体验查券转链与返利商城 |

> 💡 **提示**：演示环境为沙箱测试数据，将定期清理与重置，请勿录入真实生产密钥。

## 📢 广告位与商务合作

本项目面向独立开发者、一人公司、CPS 淘客联盟运营与 AI Agent 创业团队，具备高粘性的精准受众群体。现开放核心广告位与合作通道，支持**资源互换**、**广告位合作**以及**付费广告位**等多种形式：

<p align="center">
  <a href="#交流社区"><img src="./.image/ads/ad-slot-paid.gif" alt="黄金展位 · 付费广告" width="32%"></a>
  <a href="#交流社区"><img src="./.image/ads/ad-slot-exchange.gif" alt="资源互换 · 友情链接" width="32%"></a>
  <a href="#交流社区"><img src="./.image/ads/ad-slot-coop.gif" alt="广告位合作 · 商务定制" width="32%"></a>
</p>

| 广告位 | 合作类型 | 展示形式与位置 | 适用对象 | 状态 |
| :--- | :--- | :--- | :--- | :--- |
| **🥇 黄金横幅广告位** | 付费广告位 | README 顶部黄金区域 / 显眼横幅展示 | 云厂商、大模型与 API、开发工具、出海服务、电商 SaaS 等 | 🟢 [虚位以待 · 欢迎洽谈](#交流社区) |
| **🚀 核心功能推荐位** | 广告位合作 | 核心功能区推荐卡片 / 推荐解决方案 | CPS 联盟平台、选品平台、供应链服务商、生态合作方等 | 🟢 [虚位以待 · 欢迎洽谈](#交流社区) |
| **🤝 开发者生态友链** | 资源互换 | 开源生态互推 / 友情链接互换 | 优质开源项目、技术社区、技术博客互相引流与推广 | 🟢 [虚位以待 · 申请互换](#交流社区) |
| **📱 演示站点展示位** | 付费/赞助合作 | 在线演示后台与 H5 移动端体验页面曝光 | 面向实际体验系统用户的直达转化推荐位 | 🟢 [虚位以待 · 欢迎洽谈](#交流社区) |

> 💬 **合作咨询**：欢迎添加微信（备注：`广告合作` 或 `资源互换`）交流对接，详见文末 [交流社区](#交流社区)。

## 项目定位

AgenticCPS 是 Agentic 生态中的 CPS 返利与商品推荐服务，覆盖“选品 → 搜索/比价 → 转链 → 下单 → 订单同步 → 返利结算 → 提现/Token 消费”的完整链路。它既可以作为独立的返利商城后端，也可以作为 AI 导购、活动运营和其他 Agent 场景的商品与返利服务。

项目与其他 Agentic 系统保持清晰边界：

| 系统 | 负责什么 | 不负责什么 |
| --- | --- | --- |
| **AgenticCPS** | CPS 平台适配、商品推荐、订单归因、返利结算、返利资产和 CPS MCP Tools | 大模型网关、Token 主账本、设备接入与 IoT 规则 |
| **AgenticTokenHub** | 模型网关、Token 钱包与计费、会员套餐、返利兑换 Token 的入账 | CPS 订单、商品推荐和返利结算 |
| **AgenticAIoT** | 设备、指标、告警、规则和 AI 运维，并触发场景化商品推荐 | CPS 返利账户和电商平台适配 |

当前已落地的生态闭环是：可用 CPS 返利经过冻结、扣减、幂等和审计后兑换为 AgenticTokenHub 的 AI Token；失败解冻，超时进入可补偿的处理中状态。详见 [返利兑换 Token 说明](./docs/agentic-ecosystem-p0-rebate-token-exchange.md)。

## AI 编程与 Vibe Coding

AgenticCPS 适合用 AI 编程（AI-assisted coding）和 Vibe Coding 的方式快速迭代：先用自然语言描述业务目标，再让 Agent 检索项目地图、接口契约和现有实现，生成小步可审查的改动，最后用自动化测试和人工验收闭环。

推荐协作节奏：

1. **先说清结果**：描述用户场景、输入输出、边界条件和验收标准。
2. **让 AI 先读后改**：优先复用现有模块、Service、MCP Tool 和前端组件，避免重复造轮子。
3. **小步提交**：每次只处理一个功能点，保留可回滚的 diff，并补充必要的单元测试、接口测试或 Playwright 用例。
4. **人机共同验收**：AI 负责检索、实现和初步验证，维护者负责业务、资金安全、隐私和上线风险判断。

项目已提供 [Codex / TDD / E2E 开发流程](./docs/codex-agentic-development-workflow.md)。欢迎提交你的 Prompt、工作流和 Vibe Coding 案例，让更多人用一人团队完成可维护的 CPS 产品。

例如，可以从这样的需求开始：

> 为 AI 购物助手增加“按预算推荐”能力。先阅读项目地图与现有搜索、比价、转链工具，复用已有接口；列出需要修改的文件与验收标准，补充最小测试后实现，并报告验证结果。

## 核心功能

> ✨ **版本核心新特性**：底层已升级至 **Spring Boot 4.1.2 + Spring AI 2.0.1 + Java 25** 与 **Vue 3.5 + Vite 8**；新增**订单侠 (`dingdanxia`)** 供应商、主备供应商热切换与自动识别混合转链、**推广员分销与多级分账**、**CPS → AI 推广草稿联动**，以及 **AI 能力中心（MCP 治理 / Skill / 文件技能包）、可视化工作流业务节点与多模态创作套件**。完整更新明细见 [《版本核心新特性一览》](./docs/whats-new.md)。

### 多平台商品与推广

- 原生适配 **淘宝、京东、拼多多、唯品会、抖音、美团、淘宝闪购、滴滴出行** 8 大平台，提供官方直连 API 与 **大淘客、好单库、订单侠、聚推客、穿山甲** 5 大第三方聚合供应商，支持主备热切换与智能兜底。
- 支持跨平台商品搜索、热搜与联想、口令/链接解析、优惠券校验、全网比价、**自动识别平台及混合平台智能批量转链**与多供应商默认推广位。
- 平台配置中心提供“平台信息 → 供应商 → 推广位 → 返利配置 → 检测发布”五步向导，支持主供应商切换与连接自检。

### 运营选品与营销工具

- **活动中心与官方活动**：支持 CPS/CPA 活动卡片及京东、淘宝闪购、穿山甲抖音、大淘客、好单库、聚推客等官方/聚合活动拉取与一键转链。
- **返利工具箱与 AI 联动**：万能转链、口令解析、归属检测、查券、批量转链、淘礼金计划，以及 **CPS 商品推广草稿直达 AI 写作（`ai-handoff`）**。
- **选品库、榜单与价格参考**：自定义选品主题、AI 选品工作台、爆款/热销货架、商品价格趋势与好单库外部历史参考；配套商品主档、券池、自有短链、点击事件与漏斗分析。
- **推广员分销与多级分账**：支持推广员管理、邀请关系、分销团队及多级分账规则（管理后台 + `mall-uniapp` 移动端）。

### 订单、返利与资金安全

- 支持多供应商并发订单同步与失败恢复补偿，状态覆盖已下单、已付款、已收货、已结算、已入账及退款/失效分支，完整保留状态事件与归因证据（`externalId` / `relationId` / `specialId` / 专属 PID）。
- 未验证映射订单仅进入对账/人工申领，不自动变更会员资产；会员端严格采用服务端登录上下文，拒绝请求体伪造 `memberId`/`userId`。
- 返利账户、冻结/解冻、确认扣减、提现账户管理、安全风控、退款报表与 Token 兑换统一写入可审计资产台账；金额按分存储，敏感凭证加密保存。

### CPX 任务与增长分析

- 提供 CPS 优先的 CPX 任务大厅、任务详情、Tracking Link、转化查询与资讯教程，OpenAPI 支持曝光/点击/线索/转化事件上报。
- 提供增长分析、渠道/活动漏斗、风险监控、实验分流和 Token 事件对账能力。

### AI 能力中心与多模态应用

- **多模型与多模态底座**：基于 Spring AI `2.0.1` 接入 **24 个国内外 AI 平台**（通义千问、DeepSeek、豆包、文心一言、智谱、混元、硅基流动、MiniMax、Kimi、OpenAI、Anthropic、Gemini、Grok、Ollama、可灵、Midjourney、Suno、TypeSafe Jev 等），支持思考档位、API 密钥中间脱敏、Token 消耗与请求审计日志。
- **AI 能力中心与治理**：提供聊天角色版本历史、会话不可变能力快照、治理型 **AI Skill**（内置 `skill-creator` 元技能与只读沙箱）、**AI 文件技能包（`AiSkillPackage`）**、**MCP 注册与策略治理中心**及高风险操作二次确认。
- **知识库、工作流与创作套件**：支持多向量库（Simple/Redis/Qdrant/Milvus）RAG 知识库、Tinyflow 可视化 DAG 工作流（支持直接调用内部 CPS 业务工具节点）、AI 写作/绘图/视频/音乐/TTS/ASR/OCR/PPT/思维导图、AI 短剧工作台，以及 `mall-uniapp` 移动端 AI 导购对话页。

### MCP / Agent 原生能力

内置 Spring AI MCP Server（`cps-mcp-server`，默认 SSE 端点 `/sse`），对外暴露 **25 个结构化 CPS/CPX 工具**，覆盖商品搜索与深度分析、选品决策、推广转链、订单画像与返利查询、资产状态查询及 CPX 任务 6 大能力组。

- **安全与资金边界**：AI 对话内严守**零资金资产变更 / 资产域只读查询**红线，禁止模型通过对话直接触发返利扣减、提现或无保护资金划转；所有工具调用均经可信租户/会员上下文（或签名信封）校验、风险分级控制与全链路审计。
- 详细 24 平台能力矩阵、25 个 MCP 工具全量清单与安全边界见 [《AI 模块全景与 MCP 能力指南》](./docs/ai-features-overview.md)；外部 Agent（Codex 等）接入见 [《CPS MCP Server 接入说明》](./docs/agentic-cps-mcp-server-guide.md)。


## 🔌 支持平台与准入指南

AgenticCPS 采用 **“平台适配器（`CpsPlatformClient`）+ 供应商客户端（`CpsApiVendorClient`）”** 双层解耦架构，支持**官方直连**与**第三方聚合**双通道自由切换与主备容灾。

### 1. 原生支持平台总览（8 大平台）

| 平台 | 标识 | 官方直连实现 | 可选聚合代理 | 核心能力 | 专属接入文档 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **淘宝联盟** | `taobao` | ✅ TOP OpenAPI | 大淘客 / 好单库 / 订单侠 | 搜索、解析、查券、高佣转链、活动、订单、RID/SID 归因 | [淘宝官方](./docs/taobao-official-api-integration.md) · [大淘客](./docs/dataoke-high-efficiency-link-attribution.md) |
| **京东联盟** | `jd` | ✅ JOS SDK | 大淘客 / 好单库 / 订单侠 | 搜索/京粉、查券、三模式转链、官方活动、礼金/明细订单、远程 PID | [京东官方](./docs/jd-official-api-integration.md) |
| **拼多多联盟** | `pdd` | ✅ 多多客 DDK（需保证金） | 大淘客 / 好单库 / 订单侠（免保） | 商品搜索、转链、增量订单同步 | [供应商接入指南](./docs/cps-vendor-onboarding-dataoke-haodanku-jutuike.md) |
| **唯品会联盟** | `vip` | ✅ VOP SDK 2.0 | 好单库 / 订单侠 | 品牌特卖搜索、高佣转链、实时订单与售后追踪 | 内置 VOP SDK 直连 |
| **抖音联盟** | `douyin` | ✅ 百应/抖客（高门槛） | 穿山甲 (`csj`) / 聚推客·好单库活动 | 精选联盟检索、高佣转链/口令、官方活动、订单同步 | [百应官方](./docs/douyin-official-api-integration.md) · [穿山甲](./docs/douyin-csj-api-integration.md) |
| **美团联盟** | `meituan` | ✅ Shepherd Gateway | 聚推客 / 好单库活动 | 外卖/闪购/到店选品、自动化转链、小程序唤起、订单同步 | [美团官方](./docs/meituan-official-api-integration.md) |
| **淘宝闪购** | `eleme` | ✅ TOP OpenAPI | 好单库（仅转链/订单） | 官方活动拉取与转链、商户选品、分销订单与 SID 归因 | [淘宝闪购官方](./docs/taobao-shangou-official-api-integration.md) |
| **滴滴出行** | `didi` | ✅ 内置 DUnion SDK | 聚推客活动 | 打车/加油/代驾活动转链、小程序路径/海报、订单同步 | [滴滴 SDK 指南](./docs/didi-union-sdk-usage-configuration.md) |

### 2. 已实现第三方聚合 API 供应商（5 家）

| 供应商 | 标识 | 覆盖平台 | 核心定位与特点 |
| :--- | :--- | :--- | :--- |
| **大淘客** | `dataoke` | 淘宝 / 京东 / 拼多多 | 🟢 零门槛；淘宝超选库/热搜/榜单/查券/高效转链/活动 + 京东/拼多多搜索转链与订单 |
| **好单库** | `haodanku` | 淘宝 / 京东 / 拼多多 / 唯品会 / 闪购 + 活动 | 🟢 低门槛；全网搜索比价、转链、游标订单与外部历史参考，覆盖多平台活动 |
| **订单侠** | `dingdanxia` | 淘宝 / 京东 / 拼多多 / 唯品会 | 🟢 低门槛；四平台统一商品搜索、口令/链接解析、推广转链与订单同步 |
| **聚推客** | `jutuike` | 外卖 / 出行 / 票务 / 充值 / 电商活动 | 🟢 零门槛；一站式 CPS/CPA 活动转链（含同程旅行等生活出行）、SID 归因与统一订单 |
| **穿山甲电商联盟** | `csj` | 抖音 | ⚠️ 官方聚合；支持抖音商品检索、高佣转链、活动与 28733 协议订单（搜索/转链需流量达标） |

> 💡 **快速选型建议**：个人/初创团队推荐先用「大淘客 + 好单库/订单侠 + 聚推客」零软著零保证金快速跑通，成长期在后台一键热切换为各平台官方直连并将聚合通道保留为备用容灾。
>
> 📖 **详细功能矩阵、分平台申请资质（保证金/软著/穿山甲等级考核）、同程聚合说明及三阶段演进路径**，请查看 [《支持平台与 API 供应商接入指南》](./docs/cps-platforms-and-vendors-guide.md)。（注：`miaoyouquan` 喵有卷与 `shihuizhu` 实惠猪目前仅在枚举中预留，暂未实现客户端。）

## 谁在使用？典型场景

### 场景 1：一人公司经营返利业务

> **小张**是一名独立创业者，通过公众号、社群和移动端运营自己的返利业务。
>
> 以前：分别登录多个联盟后台找商品、生成链接，再用表格跟踪订单、核算返利和处理提现。
>
> 现在：使用 AgenticCPS 统一完成选品、搜索、比价、转链、订单同步、返利结算和会员提现，把日常精力集中在内容与用户运营上。

### 场景 2：搭建 AI 导购助手

> **小李**是一名独立开发者，希望为网站或聊天应用增加智能购物能力。
>
> 以前：需要逐个平台对接商品、优惠券、转链和订单 API，还要自行设计工具协议与会员归因链路。
>
> 现在：通过 AgenticCPS MCP Tools 直接获得商品搜索、跨平台比价、购买决策、推广链接、订单和返利查询能力，并使用可信上下文完成会员归因。

### 场景 3：运营团队做活动与选品

> **小王**负责社群、直播和内容渠道的选品与推广，需要持续更新活动和商品货架。
>
> 以前：选品记录散落在表格和聊天记录中，活动入口、优惠券与推广文案需要重复整理。
>
> 现在：通过活动中心、返利工具箱、选品库、榜单专区和 AI 选品工作台沉淀主题商品，批量生成推广内容，并用短链和漏斗数据复盘渠道效果。

### 场景 4：已有平台扩展联盟能力

> **某内容社区或垂直商城**已经拥有用户、内容和交易入口，希望增加 CPS 商品推荐与返利服务。
>
> 以前：需要在原系统中同时实现平台适配、订单同步、归因、返利账户和风控，容易与主业务深度耦合。
>
> 现在：通过 App API、OpenAPI 或 MCP 接入 AgenticCPS，复用多租户、订单状态、资产台账和审计能力，同时保持原系统的业务边界。

### 场景 5：Agentic 生态场景联动

> **AIoT 或其他 Agent 应用**根据设备告警、采购需求或用户对话产生商品推荐任务。
>
> 以前：场景分析、商品推荐和权益结算彼此割裂，难以形成可追踪的业务闭环。
>
> 现在：Agent 调用 CPS 场景推荐和转链工具，AgenticCPS 负责商品与返利链路，可用返利还可兑换为 AgenticTokenHub 的 AI Token，继续用于后续 AI 服务消费。

## 主要特点

- **一套接口，多平台复用**：平台与供应商采用策略/工厂模式，搜索、转链、订单同步和结算流程统一。
- **运营配置优先**：活动、主题、榜单、券池、短链和返利规则可在管理后台配置，减少重复开发。
- **资产安全可追溯**：订单归因、状态事件、资产台账、冻结扣减和 OpenAPI 签名形成可审计链路。
- **AI 原生**：MCP Tools、场景推荐和 AI 选品工作台可直接嵌入聊天、Agent 或 AIoT 流程。
- **多租户与可演进**：沿用系统权限、租户、缓存、任务和消息基础设施，新增平台或业务模块不需要改造成单体。
- **前后端一体**：提供 Vue3 管理后台、UniApp 管理端和商城移动端，覆盖运营、会员和部署场景。

## 能力边界与数据原则

商品价格、券、佣金、销量和选品快照属于营销/推荐数据，不是订单佣金、返利比例、冻结或资产入账事实。只有经过可信归因并进入订单结算流程的数据，才能产生会员返利；只有 `AVAILABLE` 返利才能兑换 Token。

服务间 OpenAPI 使用 `X-App-Id`、`X-Tenant-Id`、`X-Timestamp`、`X-Nonce`、`X-Signature`、`X-Idempotency-Key` 进行鉴权和幂等。平台凭证、accessKey 和签名不会写入响应或日志。

## 技术架构

```text
frontend/admin-vue3       管理后台（Vue 3.5 + Vite 8 + Element Plus + TypeScript 6）
frontend/admin-uniapp     移动管理端（UniApp 3 / unibest）
frontend/mall-uniapp      会员商城、AI 导购与返利端（UniApp / Vue 3.5）
        │
backend/qiji-server       Spring Boot 4.1.2 应用入口（端口 48080）
        ├── qiji-module-cps             CPS 联盟返利与 25 个 MCP Tools
        │     ├── qiji-module-cps-api
        │     ├── qiji-module-cps-biz   Controller / Service / Job / VendorClient / MCP
        │     └── qiji-module-cps-sdk-dunion  滴滴联盟 SDK
        ├── qiji-module-ai              Spring AI 2.0.1 / 能力中心 / Skill / 知识库 / 工作流 / 多模态
        ├── qiji-framework              多租户 / 安全 / 缓存 / 异步 / 数据权限基础框架
        └── qiji-module-{system,infra,member,pay,mall,mp,report}  基础与商城支撑模块
        │
MySQL + Redis/Redisson + 向量库（Redis/Qdrant/Milvus）+ 定时任务 + 外部联盟 & AI 模型 API
```

核心技术：Java 25、Spring Boot 4.1.2、Spring AI 2.0.1（含 MCP Server）、Spring Security、MyBatis Plus 3.5、MySQL、Redis/Redisson 4.8、Quartz、Vue 3.5 + Vite 8 + Element Plus 2.14、UniApp。

## 文档导航

**快速入门与版本总览**
- [快速开始：本地开发、数据库、前端与 Docker](./docs/快速开始.md)
- [版本核心新特性一览](./docs/whats-new.md)
- [项目地图：模块、入口、数据流和接口](./docs/project-map.md)

**平台与供应商接入**
- [支持平台与 API 供应商接入指南（全平台矩阵 / 资质门槛 / 双通道演进）](./docs/cps-platforms-and-vendors-guide.md)
- [平台配置与供应商接入指南（大淘客 / 好单库 / 聚推客）](./docs/cps-vendor-onboarding-dataoke-haodanku-jutuike.md)
- [淘宝联盟官方 API 接入说明](./docs/taobao-official-api-integration.md) · [淘宝闪购官方 OpenAPI 指南](./docs/taobao-shangou-official-api-integration.md)
- [京东联盟官方 API 集成与推广位管理](./docs/jd-official-api-integration.md) · [美团联盟官方 API 指南](./docs/meituan-official-api-integration.md)
- [滴滴联盟 DUnion SDK 使用与配置](./docs/didi-union-sdk-usage-configuration.md) · [抖音百应官方指南](./docs/douyin-official-api-integration.md) · [穿山甲电商联盟指南](./docs/douyin-csj-api-integration.md)
- [大淘客搜索与商品广场](./docs/dataoke-search-page-implementation.md) · [大淘客高效转链与订单归因](./docs/dataoke-high-efficiency-link-attribution.md)

**AI 模块与 MCP 能力**
- [AI 模块全景与 MCP 能力指南（24 个模型平台 / 25 个 MCP 工具 / 安全红线）](./docs/ai-features-overview.md)
- [CPS MCP Server 接入说明（Codex 等外部 Agent）](./docs/agentic-cps-mcp-server-guide.md)
- [AI 大模型核心组件全景说明](./docs/ai-core-components-guide.md) · [AI 能力中心 vNext 部署与运营说明](./docs/ai-capability-center-vnext.md)
- [Spring AI 2.0 开发指导](./docs/spring-ai-development-guide.md)

**安全、生态与开发流程**
- [资金与归因安全基线](./docs/cps-funds-attribution-safety-baseline.md) · [返利兑换 AgenticToken](./docs/agentic-ecosystem-p0-rebate-token-exchange.md)
- [Codex / TDD / E2E 开发流程](./docs/codex-agentic-development-workflow.md) · [CPS 技术债与风险清单](./docs/cps-tech-debt-inventory.md)

## 截图

### 管理后台

管理后台示例（数据为演示数据）：

<p align="center">
  <img src="./.image/cps/ai-assistant.png" alt="AI 联盟助手" width="31%">
  <img src="./.image/cps/rebate-toolbox.png" alt="返利工具箱" width="31%">
  <img src="./.image/cps/platform-config-center.png" alt="平台配置中心" width="31%">
</p>
<p align="center">
  <img src="./.image/cps/selection-square.png" alt="返利商品广场" width="31%">
  <img src="./.image/cps/selection-library.png" alt="选品库" width="31%">
  <img src="./.image/cps/ai-selection-workbench.png" alt="AI 选品工作台" width="31%">
</p>

### App 移动端

UniApp 页面示例：查券转链首页、返利工作台、个人中心（未登录）。页面中的价格、返利和商品仅作演示。

<p align="center">
  <img src="./.image/cps/mobile-home.png" alt="App 查券转链首页" width="30%">
  <img src="./.image/cps/mobile-rebate-flow1.png" alt="App 返利工作台" width="30%">
  <img src="./.image/cps/mobile-rebate-flow2.png" alt="App 个人中心（未登录）" width="30%">
</p>

## 交流社区

欢迎加入 AgenticCPS 交流社区，与志同道合的开发者、创业者一起探索 Vibe Coding 与 CPS 赚钱的无限可能！

| 渠道 |            二维码            |
|:---------:|:-------------------------:|
| 加入知识星球，获取深度教程、源码解析、运营经验分享| ![知识星球](/.image/知识星球.jpg) |
| 添加群主，备注：进技术交流群 |   ![微信](/.image/微信.png)   |
| 扫码加入微信群，获取最新动态、技术答疑、部署支持 |  ![微信群](/.image/微信群.jpg)  |



> **微信群**：技术交流、Bug 反馈、功能建议，欢迎扫码加入。
>
> **知识星球**：付费精品社区，内含完整部署教程、Vibe Coding 实战案例、一人公司 CPS 创业经验分享，以及专属答疑服务。
>
> **商务合作**：广告位投放、资源互换、商业合作或定制需求，请添加群主微信并备注：`广告合作` 或 `资源互换`。

---

## 开源协议

本项目采用 **GNU Affero General Public License v3.0 (AGPL-3.0)** 开源协议。

| 使用场景 | 是否允许 |
|---------|---------|
| 个人学习、研究 | ✅ 允许 |
| 内部企业使用 | ✅ 允许 |
| 商业二次开发（需开源） | ✅ 允许 |
| 对外提供 SaaS 服务 | ✅ 允许（需开源修改部分） |
| 闭源商业化分发 | ❌ 禁止 |

详见 [LICENSE](./LICENSE)

---

## 💝 赞助与支持

开源项目的发展离不开社区的支持。如果您觉得本项目对您有帮助，欢迎赞助支持持续开发！

### 为什么需要赞助？

| 用途 | 说明 |
|------|------|
| 🖥️ 服务器部署 | 测试环境、演示环境、CI/CD 服务器租赁费用 |
| 🤖 AI Token 费用 | 大模型 API 调用费用（通义千问、DeepSeek、OpenAI 等） |
| 🔧 持续开发 | 新平台对接开发、功能迭代、Bug 修复 |
| 📚 文档完善 | 技术文档、API 文档、视频教程制作 |

### 赞助方式
#### 微信支付 / 支付宝

<p align="center">
  <img src="./.image/微信收款.jpg" alt="微信支付">
  <img src="./.image/支付宝收款.jpg" alt="支付宝">
</p>

> 💡 请在备注中留下您的 GitHub ID 或联系方式，我们将列在赞助者名单中（如愿意公开）


### 企业赞助

欢迎企业用户进行商业赞助，我们将提供以下回报：

| 赞助等级 | 回报 |
|---------|------|
| 🥉 青铜赞助商 | README 中显示企业 Logo |
| 🥈 白银赞助商 | 优先 Issue 处理 + Logo 展示 |
| 🥇 黄金赞助商 | 专属技术支持 + 优先功能开发 + Logo 展示 |
| 💎 钻石赞助商 | 定制开发支持 + 专属技术顾问 + 首页显著展示 |

---

## 🎁 功能悬赏

为了加速项目功能开发，我们推出**功能悬赏计划**。您可以悬赏特定功能的开发，开发者完成后可获得赏金。

### 当前悬赏列表

以下为悬赏征集与定制方向，支持按需求评估、拆分里程碑和报价；金额以 Issue 中双方确认的预算为准。物业版、商家版等模板为待定制方向，表中内容是建议交付范围，不代表已提供完整成品。

| 悬赏方向 | 预算/方式 | 状态 | 交付范围示例 |
|------|--------|------|------|
| AI 购物 Agent 定制 | 面议 / 按里程碑 | 🟡 可评估 | 购物问答、需求澄清、搜索比价、推荐、转链和订单/返利查询，支持 MCP 或 App API 接入 |
| 新电商平台接入开发 | 面议 / 按平台报价 | 🟡 可评估 | 平台授权、商品搜索、优惠券、推广链接、订单同步、归因与失败重试，遵循 `CpsPlatformClient` 适配器规范 |
| App 物业版模板 | 面议 / 模板定制 | 🟡 可评估 | 物业首页、报修/缴费/公告、住户身份与消息通知，可复用 UniApp 与租户能力 |
| App 商家版模板 | 面议 / 模板定制 | 🟡 可评估 | 商家入驻、商品/订单、营销活动、结算和经营看板，可复用商城与 CPS 模块 |
| 其他行业 App / 小程序模板 | 面议 / 需求评估 | 🟡 可评估 | 根据行业流程复用登录、租户、工作流、商城和 AI 能力，形成可交付模板 |

### 悬赏规则

1. **明确需求**：使用功能悬赏表单，写明场景、交付范围、预算、期望时间和可验证的验收标准。
2. **认领与约定**：开发者在 Issue 中评论认领；由发起方、开发者和维护者确认范围、里程碑、验收责任及付款条件。
3. **开发与验收**：通过关联 PR 提交代码、测试、部署说明和必要截图，按约定验收并完成代码审核。
4. **结算赏金**：按双方确认的验收结果及付款条件结算；发起或认领 Issue 本身不代表预算已落实。

### 如何发起悬赏？

如果您需要特定功能但不在列表中，可以：

1. 通过 [功能悬赏 / 定制开发表单](https://github.com/zhuangpengLI/AgenticCPS/issues/new?template=feature_bounty.yml) 发起需求，选择 AI 购物 Agent、新平台接入或 App 模板等方向。
2. 填写使用场景、目标端、交付范围、验收标准、预算与期望时间。平台接入请附官方接口文档，模板定制请附页面与角色清单。
3. 在 Issue 中讨论与认领，确认具体里程碑后推进；普通建议可使用 [功能建议表单](https://github.com/zhuangpengLI/AgenticCPS/issues/new?template=feature_request.yml)，无需提供悬赏预算。

---

### 🙏 感谢所有赞助者

感谢以下赞助者的慷慨支持（按时间排序）：

<!-- 赞助者名单将在此处更新 -->

> 成为第一个赞助者，让开源走得更远！

## 开源协议

本项目采用 [GNU Affero General Public License v3.0](./LICENSE)。欢迎提交 Issue、改进文档和 Pull Request。


<p align="center">
  <b>AgenticCPS —— 让商品、返利与 AI Agent 在一条可审计链路上协同工作。</b><br/>
  <sub>一人公司 &bull; Vibe Coding &bull; AI 自主编程 &bull; 低代码 &bull; 开箱即用</sub>
</p>
