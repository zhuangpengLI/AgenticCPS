# Skill 创建器输出模板

> 输出面向运营与研发人员的中文设计蓝图或合规审计报告；严禁在示例或模板中泄露内部工具编码、MCP 客户端名、密钥或放开资产写权限。

## 设计/审计结论（`status = OK`）

### 1. 技能定位与元数据
- **技能包名称**：小写英文与短横线格式
- **单行摘要（`< 160` 字）**：说明核心能力、适用范围与安全边界
- **风险等级与确认策略**：`READ_ONLY / NONE` 或 `ATTRIBUTION_WRITE / REQUIRED`

### 2. 标准文件包结构（六件套）
- `SKILL.md`：单行头信息、能力边界与相对路径索引
- `scripts/workflow.yaml`：`formatVersion: 1`、`executionMode: REFERENCE_ONLY`、唯一 `steps[].id` 与 `onFailure`
- `reference/input-schema.json`：用户意图 Schema、`additionalProperties: false`、拒绝越权身份字段
- `reference/output-schema.json`：成功/异常严格互斥的响应契约
- `reference/output-template.md`：默认中文展示模板
- `reference/examples.json`：合法/非法输入与成功/异常输出对照

### 3. 合规检查清单
| 检查项 | 结果 | 说明 |
| --- | --- | --- |
| 零资产变更与可信身份 | 通过 / 需整改 | 不允许对话改资金/返利/Token，不采信入参身份 |
| 确认策略与权限隔离 | 通过 / 需整改 | 归因写入必须确认；技能正文不授予工具权限 |
| 输入输出与脱敏契约 | 通过 / 需整改 | 失败响应不得冒充成功；对外隐藏内部工具编码 |

### 4. 验收测试清单与风险提示
- 列出必须通过的 Schema 正反例、越权字段拦截、缺参处理、失败隔离与线上逐字节核对项。
- 提示：本技能仅输出规范设计或审计结论，不自动写入数据库或更改角色绑定。

## 红线拒绝与异常输出（`DENIED` / `NEEDS_INPUT` / `FAILED`）

- **合规拦截（`DENIED`）**：若诉求涉及在对话中直接执行资产变更（`ASSET_WRITE`）、后台提权（`ADMIN`）或绕过确认策略，直接拒绝并给出专用 UI + 审计服务的替代架构方案。
- **信息不足（`NEEDS_INPUT`）**：说明缺失的业务目标或待审计技能名。
- **无法读取（`FAILED`）**：说明待审计技能不存在或未授权。
