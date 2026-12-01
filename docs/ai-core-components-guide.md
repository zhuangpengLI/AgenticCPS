# AgenticCPS AI 大模型核心组件全景说明文档
> **版本**：v1.0.0  
> **适用模块**：`qiji-module-ai`、`qiji-module-cps`、`frontend/admin-vue3`  
> **适用对象**：系统管理员、业务运营专家、架构师及开发工程师

---

## 目录
- [一、 全局架构与五大组件协同全景](#一-全局架构与五大组件协同全景)
- [二、 聊天角色（AI Chat Roles）深度指南](#二-聊天角色ai-chat-roles深度指南)
- [三、 AI 知识库（AI Knowledge Base）深度指南](#三-ai-知识库ai-knowledge-base深度指南)
- [四、 MCP 管理（Model Context Protocol）深度指南](#四-mcp-管理model-context-protocol深度指南)
- [五、 Skills 管理（业务技能包体系）深度指南](#五-skills-管理业务技能包体系深度指南)
- [六、 AI 工作流（AI Workflow）深度指南](#六-ai-工作流ai-workflow深度指南)
- [七、 核心组件选型矩阵与协同实战案例](#七-核心组件选型矩阵与协同实战案例)
- [八、 平台安全底线与研发合规红线](#八-平台安全底线与研发合规红线)

---

## 一、 全局架构与五大组件协同全景

在 AgenticCPS 智能体电商与返利生态中，AI 并不是简单的“单一大模型对话框”，而是一个由**人设分发层、常识知识层、业务技能层、协议治理层与确定性流程引擎**构成的分层协作系统。

```mermaid
flowchart TD
    subgraph Client["终端与应用层 (Audience & Channels)"]
        AdminUI["管理后台 (ADMIN)"]
        MallApp["会员商城 (MALL)"]
        VideoLive["视频号/抖音 (WECHAT_VIDEO / DOUYIN)"]
        ExternalAgent["外部 Agent / Codex (SSE)"]
    end

    subgraph RolesLayer["1. 聊天角色层 (AI Chat Roles) - 业务门面与交互中枢"]
        RoleGeneral["通用 AI 助手 (READ_ONLY)"]
        RoleCPS["CPS 联盟助手 (ASSET_WRITE)"]
        RoleSelector["流量主选品官 (READ_ONLY)"]
        RoleMerchant["商家投放助手 (ATTRIBUTION_WRITE)"]
        RoleConsumer["消费者返利查询 (READ_ONLY / MEMBER)"]
        RoleVideo["视频号带货助手 (ATTRIBUTION_WRITE)"]
        RoleDouyin["抖音号带货助手 (ATTRIBUTION_WRITE)"]
    end

    subgraph CapabilityLayer["能力支撑与装配层"]
        subgraph KnowledgeLayer["2. AI 知识库 (RAG 向量检索)"]
            KB_Rules["平台佣金与结算规则库"]
            KB_Compliance["带货违禁词与合规手册"]
            KB_FAQ["会员等级与返利制度 FAQ"]
        end

        subgraph SkillsLayer["3. Skills 管理 (业务技能包)"]
            SkillCreator["内置基座元技能 (skill-creator)"]
            SkillSelection["CPS 选品分析 (cps-selection)"]
            SkillAd["商家投放策略 (merchant-ad-placement)"]
            SkillRebate["消费者返利查询 (consumer-rebate-query)"]
            SkillVideo["短视频/直播带货 (video/douyin-commerce)"]
        end

        subgraph WorkflowLayer["5. AI 工作流 (Tinyflow DAG)"]
            WF_Engine["确定性流水线编排引擎"]
            WF_Nodes["LLM 节点 + CPS 工具节点 + 逻辑判断"]
        end
    end

    subgraph GovernanceLayer["4. MCP 协议与工具治理层 (Model Context Protocol)"]
        MCP_Policy["MCP 权限策略治理 (Policy / 白名单 / 确认拦截)"]
        MCP_Local["本地系统服务 (Local Tools: 搜索/比价/转链/订单)"]
        MCP_Remote["远程扩展服务 (Remote MCP: 海纳商品/外部服务)"]
        MCP_Audit["调用审计日志 (Trace / P95 / 成功率)"]
    end

    Client --> RolesLayer
    RolesLayer -.->|RAG 检索增强| KnowledgeLayer
    RolesLayer -->|装载与执行| SkillsLayer
    RolesLayer -.->|触发离散任务| WorkflowLayer
    SkillsLayer -->|权限过滤与调用| GovernanceLayer
    WorkflowLayer -->|拓扑调度执行| GovernanceLayer
```

### 五大核心组件职责总览

| 核心组件 | 核心定位 | 解决的问题 | 核心载体 | 协作关系 |
| :--- | :--- | :--- | :--- | :--- |
| **聊天角色 (Role)** | 业务对外暴露的人格化门面 | 解决“针对谁、在什么渠道、以什么身份沟通、拥有什么最高权限”的问题 | System Prompt、模型绑定、渠道范围、风险等级 | 装配知识库、Skills、MCP 策略 |
| **AI 知识库 (Knowledge)** | 基于 RAG 的领域静态外脑 | 解决大语言模型“缺乏垂直领域常识、行业规则及幻觉编造”的问题 | 非结构化文档、分块向量索引、Top-K 语义召回 | 为角色或工作流注入静态上下文 |
| **MCP 管理 (Protocol)** | 标准化跨服务工具总线与安全网关 | 解决多系统间接口协议割裂、外部 Agent 接入及工具调用越权风险问题 | SSE / Streamable HTTP 协议、Tool Catalog、MCP Policy | 充当底层物理通道与访问控制防火墙 |
| **Skills 管理 (Skill)** | 针对单一业务场景的高阶能力包 | 解决“原子工具零散、入参无约束、缺乏输出模板和人工二次确认”的问题 | 元技能 `skill-creator`、输入 Schema、输出模板、确认策略 | 装配在角色上，执行确定性的技能动作 |
| **AI 工作流 (Workflow)** | 确定性长链条任务自动化引擎 | 解决多步骤、复杂分支、不可预测的发散对话无法稳定跑通生产流水线的问题 | Tinyflow 可视化 DAG 画布、节点参数映射与拓扑调度 | 串联大模型、CPS 业务工具与逻辑判断 |

---

## 二、 聊天角色（AI Chat Roles）深度指南

### 1. 概念定位
聊天角色是系统面向不同渠道受众（管理员、商家运营、消费端会员）输出的具象化智能体。角色负责约束大模型的语气口吻、调用权限上限、知识引用范围及受众边界。

### 2. 控制台预置 7 大角色深度剖析

根据系统基线配置，当前系统预设了 7 大业务角色：

#### ① 通用 AI 助手 (`general-assistant`)
- **角色分类**：`助手` | **排序**：1
- **风险等级**：`READ_ONLY`（只读） | **适用渠道**：通用
- **权限与写操作**：`allow_mutation = false`，不绑定任何 CPS 交易或资金工具。
- **人设与定位**：系统基础通识顾问，提供日常问答、平台功能介绍、文案润色与操作帮助。
- **功能边界**：仅具备基础模型语言能力；严禁调用电商搜索、转链及用户资产接口。
- **典型使用场景**：平台新手引导、日常常规咨询、文案初稿编写。

#### ② CPS 联盟助手 (`cps-assistant`)
- **角色分类**：`CPS 联盟` | **排序**：20
- **风险等级**：`ASSET_WRITE`（受控审计） | **适用渠道**：`ALL`（全渠道）
- **权限与写操作**：绑定系统全部 18+ 个 CPS/CPX 工具，拥有高阶调试权限。
- **人设与定位**：全功能 CPS 综合管家，覆盖商品多平台搜索、全网比价、推广转链、订单追踪、返利汇总与 Token 兑换协助。
- **功能边界**：**严格坚守“零对话资产篡改（Zero Asset Mutation via AI Chat）”底线**。虽然具备查询和生成转链能力，但严禁通过对话直接执行返利划转、余额扣除或无密提现。资金变动必须引导至具有 MFA 校验的确定性 UI 界面。
- **典型使用场景**：运营人员全链路业务联调、跨平台选品对比、一键批量转链生成。

#### ③ 流量主选品官 (`traffic-product-selector`)
- **角色分类**：`CPS` | **排序**：21 | **受众**：`ADMIN, MERCHANT`
- **风险等级**：`READ_ONLY` | **适用渠道**：`ALL`
- **绑定能力**：`cps-selection` 技能包 + `cps-selection-policy` MCP 策略
- **人设与定位**：面向站长、社群群主、淘客等流量主的选品决策专家。
- **功能边界**：基于各电商平台（淘宝、京东、拼多多、唯品会）真实券后价、佣金率与销量数据输出比价与趋势报告；**严禁凭空编造虚假爆款或未核实的高佣数据**，不可执行转链操作。
- **典型使用场景**：社群爆款挖掘、高佣商品清单生成、竞品横向价格与收益对比。

#### ④ 商家投放助手 (`merchant-ad-operator`)
- **角色分类**：`CPS` | **排序**：22 | **受众**：`ADMIN, MERCHANT`
- **风险等级**：`ATTRIBUTION_WRITE`（归因写入） | **适用渠道**：`ALL`
- **绑定能力**：`merchant-ad-placement` 技能包 + `merchant-ad-policy` MCP 策略
- **权限与写操作**：`allow_mutation = true`。允许生成带有商家专属追踪位的推广转链。
- **人设与定位**：服务于品牌商家与推广服务商的投放策略规划师。
- **功能边界**：分析商品卖点、匹配目标客群、制定投放策略并生成推荐推广链。**涉及转链和归因写操作时，强制触发用户前置确认（Confirmation Policy: REQUIRED）**。
- **典型使用场景**：商品冷启动投放策略规划、活动大促营销排期建议、转链与追踪位分配。

#### ⑤ 消费者返利查询 (`consumer-rebate-query`)
- **角色分类**：`CPS` | **排序**：23 | **受众**：`MEMBER`（仅会员）
- **风险等级**：`READ_ONLY` | **适用渠道**：`MALL`（商城端）
- **绑定能力**：`consumer-rebate-query` 技能包 + `consumer-rebate-policy` MCP 策略
- **权限与写操作**：`allow_mutation = false`。
- **人设与定位**：面向商城消费端会员的返利与订单专属服务顾问。
- **功能边界**：**严格受限身份原则**。只允许通过当前登录会话可信上下文查询名下订单与返利余额；**坚决拒绝并拦截用户在对话 Prompt 中显式指定的 `memberId` 或 `userId`**，严防越权水平渗透与资产窃听。
- **典型使用场景**：商城会员中心订单返利跟单状态查询、待结算佣金明细查询、提现规则咨询。

#### ⑥ 视频号带货助手 (`wechat-video-commerce`)
- **角色分类**：`CPS` | **排序**：24 | **受众**：`ADMIN, MERCHANT`
- **风险等级**：`ATTRIBUTION_WRITE` | **适用渠道**：`WECHAT_VIDEO`
- **绑定能力**：`wechat-video-commerce` 技能包 + `wechat-video-policy` MCP 策略
- **人设与定位**：专精于微信视频号生态的短视频带货与直播排品顾问。
- **功能边界**：针对微信生态社交裂变与微信小店规范推荐商品；生成符合微信审美的口播脚本、短视频分镜与互动话术。转链前执行用户确认。
- **典型使用场景**：视频号选品库筛选、直播间引流品与利润品排盘、短视频挂车脚本创作。

#### ⑦ 抖音号带货助手 (`douyin-commerce`)
- **角色分类**：`CPS` | **排序**：25 | **受众**：`ADMIN, MERCHANT`
- **风险等级**：`ATTRIBUTION_WRITE` | **适用渠道**：`DOUYIN`
- **绑定能力**：`douyin-commerce` 技能包 + `douyin-commerce-policy` MCP 策略
- **人设与定位**：专精于抖音内容电商的爆款孵化与投放建议专家。
- **功能边界**：遵循抖音巨量引擎与精选联盟算法偏好，推荐符合抖音当季热点商品；输出强抓眼球的“黄金 3 秒”口播话术与直播间逼单促单脚本。
- **典型使用场景**：抖音自然流爆款脚本撰写、千川投放选品建议、直播间节奏话术编排。

### 3. 使用方法与后台配置流程
1. **基础信息配置**：进入【AI 大模型】->【控制台】->【聊天角色】，点击新增或编辑。维护名称、头像、分类、排序及开启状态。
2. **人设与模型绑定**：
   - 指定大模型实例（留空则默认继承系统全局默认模型）。
   - 编写 `System Message`，明确角色定位、业务专长及安全边界。
3. **能力编排**：
   - 勾选挂载的 **知识库**（可多选）。
   - 勾选绑定的 **Skills 技能**（可多选已发布的业务技能）。
   - 选择 **MCP 策略（MCP Policy）**，统一接管底层工具调用的白名单与审计。
4. **分发与安全控制**：
   - 设定适用受众（`ADMIN, MERCHANT, MEMBER`）与渠道范围（`ALL, MALL, WECHAT_VIDEO, DOUYIN`）。
   - 设定风险等级（`READ_ONLY`、`ATTRIBUTION_WRITE`、`ASSET_WRITE`）与 `allow_mutation` 开关。

---

## 三、 AI 知识库（AI Knowledge Base）深度指南

### 1. 概念定位
AI 知识库是基于向量检索增强生成（RAG）构建的“领域外脑”。通过将企业非结构化资料切片、向量化并在对话时相似度召回，解决大模型在特定行业规则上的认知盲区与幻觉问题。

```mermaid
flowchart LR
    Doc["原始文档 (PDF / Word / TXT / FAQ)"] --> Split["分段切分 (Chunking & Overlap)"]
    Split --> Embedding["向量化计算 (Embedding Model)"]
    Embedding --> VectorDB[("向量数据库 (Redis / Milvus)")]
    
    UserQuery["用户对话提问"] --> Search["语义向量检索 (Top-K / 相似度过滤)"]
    VectorDB -.-> Search
    Search --> Augment["Prompt 上下文组装 (Context Injection)"]
    Augment --> LLM["大语言模型生成回答"]
```

### 2. 完整使用方法
1. **创建知识库**：进入【AI 知识库】->【新增】，输入名称、描述，指定对应的向量化模型（Embedding Model）。
2. **文档上传与解析**：进入【文档】管理，支持批量上传 Word、PDF、TXT、Markdown 等格式文档，或手工录入标准 FAQ 问答对。
3. **分段切分调优（Chunking Strategy）**：
   - **分块大小（Chunk Size）**：建议设为 300~600 字符，保证语义完整度。
   - **重叠大小（Overlap）**：建议设为 10%~20%（50~100 字符），防止关键断句切裂导致上下文丢失。
   - **自定义切分符**：支持使用换行符、标题标识（如 `##`）进行语义级精准切割。
4. **检索验证与召回测试**：进入【检索测试】，输入用户常见提问，测试 Top-K（推荐 3~5 条）与相似度阈值（建议 $\ge 0.65$），微调切片直到命中率理想。
5. **挂载角色生效**：在【聊天角色】的能力编排页，直接勾选对应知识库即可自动生效。

### 3. 功能边界与禁区
- **适用场景**：
  - 平台分佣政策与结算周期说明（如各电商平台每月结算日规则）。
  - 各渠道带货合规要求与广告法违禁词指南。
  - 商城会员等级成长体系与返利兑换规则 FAQ。
- **严格禁区**：
  - **严禁将高频变动的实时资产与交易数据放入知识库**（如：商品实时秒杀价、实时库存、会员账户即时余额）。这些动态数据必须通过 MCP / 本地 Tool 接口实时查询。

---

## 四、 MCP 管理（Model Context Protocol）深度指南

### 1. 概念定位
MCP 是遵循业界开放标准（Anthropic / Spring AI 2.0.1）的跨系统工具连接与安全治理网关。它统一了本地 Java 服务工具、远程微服务以及外部 AI 代理（如 Codex、Claude Desktop）之间的工具调用契约。

### 2. 四大管理面板与使用方法
进入【AI 大模型】->【MCP 管理】，包含四大核心切面：

```mermaid
classDiagram
    class McpServer {
        +String code
        +String name
        +String transportProtocol (SSE / Streamable HTTP)
        +String endpoint
        +String healthStatus
        +testConnection()
        +syncTools()
    }

    class McpToolCatalog {
        +String name
        +String title
        +String riskLevel
        +Integer status
        +updateRiskLevel()
    }

    class McpPolicy {
        +String code
        +String name
        +String riskLevelCap
        +Integer requireConfirmation
        +List allowedTools
    }

    class McpAuditLog {
        +String traceId
        +String roleCode
        +String skillCode
        +String toolName
        +String policyResult (ALLOW / DENY)
        +Long durationMs
    }

    McpServer "1" --> "*" McpToolCatalog : 暴露并同步
    McpPolicy "1" --> "*" McpToolCatalog : 授权与约束
    McpPolicy ..> McpAuditLog : 判定审计
```

1. **服务注册（Servers）**：
   - 登记本地或外部 MCP 节点，支持 `SSE`（Server-Sent Events）及 `Streamable HTTP` 协议。
   - 配置 Endpoint（例如本地后端 `/sse`，远程第三方服务 `https://gw-openapi.zhidemai.com/...`）。
   - 支持配置安全鉴权凭据（API_KEY 绑定环境变量，如 `AI_MCP_TENANT_1_HAINA_API_KEY`）。
   - 提供**一键连通性测试（Test）**与**工具目录同步（Sync Tools）**。
2. **工具目录（Tools）**：
   - 展示从各个 MCP Server 同步发现的工具全集（商品搜索、比价、转链、订单查询等）。
   - 单独为每个工具设定基线风险等级（`READ_ONLY`、`ATTRIBUTION_WRITE`、`ASSET_WRITE`）与启用开关。
3. **权限策略（Policies）**：
   - 创建细粒度的安全策略（如 `cps-selection-policy`、`consumer-rebate-policy`）。
   - 设定**最高风险上限（Risk Level Cap）**与**强制人工确认（requireConfirmation）**。
   - 角色绑定该策略后，任何不在白名单内或越权的工具调用将被网关自动阻断。
4. **调用日志与监控（Logs）**：
   - 仪表盘实时监控：累计调用量、调用成功率、失败次数、策略拒绝拦截数、P95 延迟（ms）。
   - 明细审计：精确记录每次调用的 TraceId、角色/Skill 版本、调用耗时、策略判定（ALLOW / DENY）及拦截原因。

### 3. 外部 Agent（如 Codex）接入 MCP 规范
外部智能体可通过配置接入本地 AgenticCPS 的 MCP 服务：
```toml
# ~/.codex/config.toml
[mcp_servers.agenticcps]
type = "stdio"
command = "cmd"
args = ["/c", "npx", "-y", "mcp-remote@latest", "http://127.0.0.1:48080/sse", "--transport", "sse-only"]
startup_timeout_sec = 30
enabled = true
```

---

## 五、 Skills 管理（业务技能包体系）深度指南

### 1. 概念定位与演进
单一的 Tool 只是一个底层的 API 接口；而 **Skill 是面向特定业务场景的高阶能力包**。它将**专业业务 Prompt + 入参强校验（Schema） + 出参结构化模板 + 风险确认策略 + 工具/知识库绑定**封装为一个可插拔、可版本化灰度的业务单元。

$$ \text{Skill} = \text{业务元数据} + \text{专属 Prompt 契约} + \text{Input Schema} + \text{Output Template} + \text{确认机制} + \text{能力绑定} $$

### 2. 内置元技能：`skill-creator` 规范机制
平台强制实行元技能管理机制：所有新增业务 Skill 与新版本均基于内置的 `skill-creator` 规范派生生成。

```mermaid
flowchart TD
    Goal["业务目标描述 (自然语言输入)"] --> Blueprint["AI 蓝图引擎 (skill-creator 元技能)"]
    Blueprint --> Spec["自动生成规范草案 (Draft)"]
    Spec --> Schema["1. 强类型 Input Schema 约束"]
    Spec --> Template["2. 结构化 Output Template 模板"]
    Spec --> Prompt["3. 防编造/证据溯源专有 Prompt"]
    Spec --> Policy["4. 确认策略 (NONE / REQUIRED)"]
    Spec --> Bindings["5. 绑定本地工具 / MCP 工具 / 知识库"]
    Spec --> Release["版本发布审批 (v1, v2... PUBLISHED)"]
    Release --> Mount["装配给目标聊天角色"]
```

### 3. 核心机制：用户确认策略（Confirmation Policy）
- **`NONE`（无需确认）**：适用于只读查询类技能（如 `cps-selection` 选品比价、`consumer-rebate-query` 返利查询），模型规划工具后自动执行并响应。
- **`REQUIRED`（强制确认）**：适用于带有归因写入或配置变更的操作（如 `merchant-ad-placement` 生成转链与推广位）。调用被拦截并生成持久化审批记录 `ai_tool_confirmation`，前端弹出操作确认卡片，待操作者显式点击“确认”后才真正落库。

---

## 六、 AI 工作流（AI Workflow）深度指南

### 1. 概念定位
AI 工作流是基于可视化有向无环图（DAG）构建的**企业级自动化流水线引擎**。当业务场景步骤繁多、逻辑严格、包含多平台数据联动时，自由对话容易发散失控，必须通过工作流保障 100% 确定性执行。

```mermaid
flowchart LR
    StartNode(["1. 开始节点 (接收参数)"]) --> SearchNode["2. 商品搜索工具节点 (cps_search_goods)"]
    SearchNode --> CompareNode["3. 跨平台比价节点 (cps_compare_prices)"]
    CompareNode --> LLMNode["4. 大模型文案节点 (提炼卖点与话术)"]
    LLMNode --> LinkNode["5. 自动转链节点 (cps_generate_link)"]
    LinkNode --> EndNode(["6. 结束节点 (输出选品推广包)"])
```

### 2. 核心节点全家桶与使用方法
进入【AI 工作流】->【新建/编辑流程】，在 Tinyflow 画布中进行可视化设计：

1. **开始节点（Start Node）**：定义流程入参，声明参数类型（String、Number、Object）与默认值（如：搜索关键词、目标品类、期望佣金比例）。
2. **大模型节点（LLM Node）**：选择指定大模型，编写 Prompt 模板，使用变量插值语法（如 `{{nodes.searchNode.result}}`）接收上游节点产出。
3. **CPS 业务工具节点（Internal Tools）**：平台原生内置了开箱即用的 CPS 业务节点：
   - `cps_search_goods`：多平台商品检索。
   - `cps_compare_prices`：多平台券后价与收益比价。
   - `cps_generate_link`：商品专属推广转链与淘口令生成。
   - `cps_recommend_by_scene`：AIoT 场景化智能推荐。
   - `cps_query_orders` / `cps_get_rebate_summary`：订单与返利汇总。
4. **知识库节点（Knowledge Node）**：在流程特定步骤触发向量知识检索，引入特定规范。
5. **结束节点（End Node）**：汇总整个执行链条的上下文，输出标准格式响应。

### 3. 抽屉式单步调试与验证
- 点击右上角【测试】按钮唤起测试抽屉。
- 输入测试参数，点击【运行流程】。
- 抽屉实时高亮展示各个节点的执行状态、输入/输出数据快照及执行延迟，确保流程逻辑完全可靠后方可保存上线。

---

## 七、 核心组件选型矩阵与协同实战案例

### 1. 组件选型决策指南

```mermaid
flowchart TD
    Q1{"任务是开放式多轮人机交互，还是固定步骤自动化？"}
    Q1 -- "开放式交互 / 问答 / 业务咨询" --> Q2{"属于哪类业务受众与渠道？"}
    Q1 -- "固定步骤 / 批量批处理 / 自动化流水线" --> UseWF["采用【AI 工作流 (Workflow)】编排"]

    Q2 --> UseRole["配置对应的【聊天角色 (Role)】"]
    UseRole --> Q3{"需要哪些能力支撑？"}
    
    Q3 -- "需要平台制度、合规标准、FAQ" --> UseKB["挂载【AI 知识库 (Knowledge)】"]
    Q3 -- "需要单域独立业务动作与输出卡片" --> UseSkill["装配【Skills 技能包】"]
    Q3 -- "需要调用系统工具或第三方微服务" --> UseMCP["配置【MCP 策略与工具目录】"]
```

### 2. 综合实战案例：社群淘客高佣爆款推送闭环

```mermaid
sequenceDiagram
    autonumber
    actor Operator as 社群淘客运营
    participant Role as 流量主选品官 (Role)
    participant Skill as CPS 选品分析 (Skill)
    participant MCP as MCP 网关与本地工具
    participant WF as 爆款自动化编排 (Workflow)

    Operator->>Role: "帮我挑选今天数码品类佣金最高且跨平台比价最划算的 3 款爆品"
    Role->>Skill: 激活选品分析技能 (输入契约校验)
    Skill->>MCP: 调用 cps_search_goods & cps_compare_prices
    MCP-->>Skill: 返回商品价格、优惠券、佣金收益证据
    Skill-->>Role: 渲染结构化选品分析报告 (含数据依据)
    Role-->>Operator: 交互卡片展示爆款对比
    Operator->>WF: 点击一键“批量生成社群推广包”
    WF->>WF: 自动执行转链、生成带货文案与排版海报
    WF-->>Operator: 输出已就绪的社群宣发物料
```

---

## 八、 平台安全底线与研发合规红线

所有开发人员与业务配置人员必须严格遵守以下六大安全军规：

1. **零对话直接资产篡改（Zero Asset Mutation via AI Chat）**：
   - 返利解冻、资金扣减、提现申请、Token 兑换等资金或余额变动，**绝对禁止**通过自然语言或对话式 Tool Calling 自动执行。
   - 对话交互仅能提供数据查询或深层页面跳转链接，真实资金划转必须通过带有认证鉴权（密码/短信/MFA）的专有 UI 页面落地。
2. **不可信身份防御（Untrusted Identity Defense）**：
   - 在会员端接口与 MCP 工具中，凡参数包含 `memberId`、`userId`、`tenantId` 等身份字段，**一律不得信任模型生成或对话传递的值**。
   - 会员身份必须由可信网关服务从当前已校验的 JWT/Session 安全注入到 `ToolContext`。
3. **写操作强制前置确认（Confirmation Policy: REQUIRED）**：
   - 凡风险级别为 `ATTRIBUTION_WRITE` 的操作（如创建转链、绑定专属位），Skill 必须配置确认策略为 `REQUIRED`，由前端用户显式点击确认后方可调用。
4. **禁止模型直连数据库（Database Mutation Defense）**：
   - 严禁向大模型暴露执行原始 SQL、DDL/DML、通用表更新的工具。所有数据操作必须封装为强类型、带业务审计的微服务接口。
5. **时效性数据禁止知识库伪造**：
   - 价格、库存、余额等高敏感数据必须通过 API 实时查询，知识库中严禁录入易变行情数据，防止误导用户。
6. **全链路审计留痕**：
   - 每一次角色交互、Skill 执行、MCP 协议路由均须记录 TraceId、用户 ID、入参快照与执行耗时，确保所有操作可溯源、可定责。
