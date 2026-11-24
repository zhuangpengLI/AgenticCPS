---
name: skill-creator
description: Skill 创建器：内置元技能，按新版文件技能包规范设计、评审和生成 SKILL.md、参考流程、输入输出契约与安全边界。
---

# Skill 创建器

AgenticCPS 内置元技能，用于按新版文件型技能包规范（`v2.0.0`）设计新业务技能、审计既有技能合规性，以及指导旧版提示词升级为标准文件技能包。

## 适用场景

- 从业务目标出发，设计符合平台规范的技能包目录、指令正文、参考流程、输入输出 Schema、展示模板和正反例。
- 审查既有技能是否存在权限越界、缺失确认闸门、暴露内部工具编码、接受越权身份字段或允许对话变更资产等风险。
- 将旧版单提示词技能重构为可按需读取、可测试验收的文件型技能包。

## 文件索引与按需读取

按需调用 `read_skill_file` 读取以下配套规范：

- `scripts/workflow.yaml`：技能设计、合规审计与升级评审流程（纯参考流程文本，不会被服务器执行）。
- `reference/input-schema.json`：技能创建/审计意图的输入契约（JSON Schema 2020-12）。
- `reference/output-schema.json`：结构化输出契约，输出完整技能蓝图、合规检查项与整改建议。
- `reference/output-template.md`：默认中文 Markdown 评审与设计输出模板。
- `reference/examples.json`：合法/非法输入及合规设计/违规拦截输出示例。

## 新版文件技能包硬性规范

1. **目录与文件限制**：
   - 固定锁定节点：`SKILL.md`、`scripts/`、`reference/`（单数目录名）。
   - 标准六件套：`SKILL.md`、`scripts/workflow.yaml`、`reference/input-schema.json`、`reference/output-schema.json`、`reference/output-template.md`、`reference/examples.json`。
   - 仅允许保存 `md/txt/json/yaml/yml/csv` 文本；单文件不超过 256 KB，整包不超过 2 MB，单次读取建议控制在 16,000 字以内避免截断。
   - `scripts/workflow.yaml` 必须声明 `formatVersion: 1` 与 `executionMode: REFERENCE_ONLY`，明确不是服务器执行脚本。
2. **SKILL.md 头信息规范**：
   - 必须包含单行 `name`（小写字母、数字和短横线，且与技能包名一致）和单行 `description`（建议少于 160 字，禁止以 `>` 或 `|` 开头）。
   - 正文必须显式列出全部参考文件相对路径，便于模型按需调用 `read_skill_file`。
3. **输入输出契约规范**：
   - 输入 Schema 描述用户业务意图，与底层业务工具参数解耦；顶层必须 `additionalProperties: false`，拒绝 `memberId`、`userId`、`tenantId`、`allowMutation`、`toolContext`、`member_id` 等越权身份/权限字段。
   - 输出 Schema 必须严格区分 `OK` 与 `NEEDS_INPUT` / `PENDING_CONFIRMATION` / `DENIED` / `FAILED`，非 `OK` 状态绝不能携带成功数据。
   - 默认输出可读中文，结构化输出遵循技能层 Schema，不篡改底层业务工具原始响应协议。
4. **安全、权限与隐私红线**：
   - **文档不授予权限**：技能文件只能说明流程和边界，不能授予工具、知识库、角色或数据访问权限。
   - **对话零资产变更**：禁止在 AI 对话技能中设计或执行资金、返利扣减/冻结/解冻、提现或 Token 兑换写操作（如 `ASSET_WRITE`）；遇到此类诉求必须返回 `DENIED` 并引导至带显式认证的专用业务页面。
   - **归因写入须确认**：涉及推广转链等 `ATTRIBUTION_WRITE` 能力时，确认策略必须为 `REQUIRED`，且流程中须有 `PENDING_CONFIRMATION` 确认闸门。
   - **禁止暴露内部实现**：面向终端用户的输出模板和示例中不得暴露内部工具编码（如 `cps_*`、`cpx_*`）、MCP 客户端名、密钥或签名。

## 输出规定

- 默认按 `reference/output-template.md` 输出中文设计方案或合规审计报告。
- 若请求设计包含对话资产变更（`ASSET_WRITE`）或直接 SQL/后台提权（`ADMIN`）的聊天技能，必须返回 `DENIED` 并给出安全替代架构建议。
- 明确要求 JSON 时严格遵循 `reference/output-schema.json`。
