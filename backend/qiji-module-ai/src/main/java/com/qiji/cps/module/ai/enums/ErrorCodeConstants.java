package com.qiji.cps.module.ai.enums;

import com.qiji.cps.framework.common.exception.ErrorCode;

/**
 * AI 错误码枚举类
 * <p>
 * ai 系统，使用 1-040-000-000 段
 */
public interface ErrorCodeConstants {

    // ========== API 密钥 1-040-000-000 ==========
    ErrorCode API_KEY_NOT_EXISTS = new ErrorCode(1_040_000_000, "API 密钥不存在");
    ErrorCode API_KEY_DISABLE = new ErrorCode(1_040_000_001, "API 密钥已禁用！");
    ErrorCode API_CONFIG_PLACEHOLDER_NOT_RESOLVED = new ErrorCode(1_040_000_002, "AI 配置({})无法解析，请检查环境变量或配置项");

    // ========== API 模型 1-040-001-000 ==========
    ErrorCode MODEL_NOT_EXISTS = new ErrorCode(1_040_001_000, "模型不存在!");
    ErrorCode MODEL_DISABLE = new ErrorCode(1_040_001_001, "模型({})已禁用!");
    ErrorCode MODEL_DEFAULT_NOT_EXISTS = new ErrorCode(1_040_001_002, "操作失败，找不到默认模型");
    ErrorCode MODEL_USE_TYPE_ERROR = new ErrorCode(1_040_001_003, "操作失败，该模型的模型类型不正确");
    ErrorCode MODEL_REASONING_NOT_CONFIGURED = new ErrorCode(1_040_001_004, "该模型未配置思考档位，请刷新页面后重试");
    ErrorCode MODEL_REASONING_LEVEL_NOT_SUPPORTED = new ErrorCode(1_040_001_005, "该模型不支持思考档位({})，请刷新页面后重试");
    ErrorCode MODEL_REASONING_PLATFORM_NOT_SUPPORTED = new ErrorCode(1_040_001_006, "平台({})暂不支持思考配置");
    ErrorCode MODEL_REASONING_PLATFORM_MISMATCH = new ErrorCode(1_040_001_007, "模型平台({})与 API 密钥平台({})不一致，无法使用思考配置");
    ErrorCode MODEL_TOOL_CALL_UNSUPPORTED = new ErrorCode(1_040_001_008, "模型平台({})不支持工具调用");
    ErrorCode MODEL_REASONING_CONFIG_INVALID = new ErrorCode(1_040_001_009, "思考配置不正确：{}");

    // ========== API 聊天角色 1-040-002-000 ==========
    ErrorCode CHAT_ROLE_NOT_EXISTS = new ErrorCode(1_040_002_000, "聊天角色不存在");
    ErrorCode CHAT_ROLE_DISABLE = new ErrorCode(1_040_002_001, "聊天角色({})已禁用!");
    ErrorCode CHAT_ROLE_MEMBER_DISABLED = new ErrorCode(1_040_002_002, "该聊天角色未开放给会员使用");
    ErrorCode CHAT_ROLE_IDENTITY_IMMUTABLE = new ErrorCode(1_040_002_003, "聊天角色身份不可修改");
    ErrorCode CHAT_ROLE_SELF_MCP_UNAVAILABLE = new ErrorCode(1_040_002_004, "自建 MCP 服务不可用");
    ErrorCode CHAT_ROLE_MCP_IDENTITY_INVALID = new ErrorCode(1_040_002_005, "MCP 身份标识不合法");
    ErrorCode CHAT_ROLE_MUTATION_DENIED = new ErrorCode(1_040_002_006, "不允许修改该聊天角色");
    ErrorCode CHAT_ROLE_MEMBER_NOT_AVAILABLE = new ErrorCode(1_040_002_007, "系统暂未配置可用的会员 AI 角色");

    // ========== MCP 管理 1-040-012-000 ==========
    ErrorCode MCP_SERVER_TEST_FAILED = new ErrorCode(1_040_012_000, "MCP 服务测试失败：{}");

    // ========== API 聊天会话 1-040-003-000 ==========
    ErrorCode CHAT_CONVERSATION_NOT_EXISTS = new ErrorCode(1_040_003_000, "对话不存在!");
    ErrorCode CHAT_CONVERSATION_MODEL_ERROR = new ErrorCode(1_040_003_001, "操作失败，该聊天模型的配置不完整");

    // ========== API 聊天消息 1-040-004-000 ==========
    ErrorCode CHAT_MESSAGE_NOT_EXIST = new ErrorCode(1_040_004_000, "消息不存在!");
    ErrorCode CHAT_STREAM_ERROR = new ErrorCode(1_040_004_001, "对话生成异常!");
    ErrorCode CHAT_TOOL_INTENT_NOT_ALLOWED = new ErrorCode(1_040_004_002, "当前对话不支持快捷操作({})");
    ErrorCode CHAT_TOOL_INTENT_REQUEST_ID_REQUIRED = new ErrorCode(1_040_004_003, "资产操作缺少请求标识");
    ErrorCode CHAT_MESSAGE_IMAGE_READ_FAIL = new ErrorCode(1_040_004_004, "读取图片附件({})失败，请重新上传后重试");

    // ========== API 绘画 1-040-005-000 ==========
    ErrorCode IMAGE_NOT_EXISTS = new ErrorCode(1_040_005_000, "图片不存在!");
    ErrorCode IMAGE_MIDJOURNEY_SUBMIT_FAIL = new ErrorCode(1_040_005_001, "Midjourney 提交失败!原因：{}");
    ErrorCode IMAGE_CUSTOM_ID_NOT_EXISTS = new ErrorCode(1_040_005_002, "Midjourney 按钮 customId 不存在! {}");

    // ========== API 音乐 1-040-006-000 ==========
    ErrorCode MUSIC_NOT_EXISTS = new ErrorCode(1_040_006_000, "音乐不存在!");

    // ========== API 写作 1-040-007-000 ==========
    ErrorCode WRITE_NOT_EXISTS = new ErrorCode(1_040_007_000, "作文不存在!");
    ErrorCode WRITE_STREAM_ERROR = new ErrorCode(1_040_07_001, "写作生成异常!");

    // ========== API 思维导图 1-040-008-000 ==========
    ErrorCode MIND_MAP_NOT_EXISTS = new ErrorCode(1_040_008_000, "思维导图不存在!");

    // ========== API 知识库 1-040-009-000 ==========
    ErrorCode KNOWLEDGE_NOT_EXISTS = new ErrorCode(1_040_009_000, "知识库不存在!");

    ErrorCode KNOWLEDGE_DOCUMENT_NOT_EXISTS = new ErrorCode(1_040_009_101, "文档不存在!");
    ErrorCode KNOWLEDGE_DOCUMENT_FILE_EMPTY = new ErrorCode(1_040_009_102, "文档内容为空!");
    ErrorCode KNOWLEDGE_DOCUMENT_FILE_DOWNLOAD_FAIL = new ErrorCode(1_040_009_102, "文件下载失败!");
    ErrorCode KNOWLEDGE_DOCUMENT_FILE_READ_FAIL = new ErrorCode(1_040_009_102, "文档加载失败!");

    ErrorCode KNOWLEDGE_SEGMENT_NOT_EXISTS = new ErrorCode(1_040_009_202, "段落不存在!");
    ErrorCode KNOWLEDGE_SEGMENT_CONTENT_TOO_LONG = new ErrorCode(1_040_009_203, "内容 Token 数为 {}，超过最大限制 {}");

    // ========== AI 工具 1-040-010-000 ==========
    ErrorCode TOOL_NOT_EXISTS = new ErrorCode(1_040_010_000, "工具不存在");
    ErrorCode TOOL_NAME_NOT_EXISTS = new ErrorCode(1_040_010_001, "工具({})找不到 Bean");

    // ========== AI 工作流 1-040-011-000 ==========
    ErrorCode WORKFLOW_NOT_EXISTS = new ErrorCode(1_040_011_000, "工作流不存在");
    ErrorCode WORKFLOW_CODE_EXISTS = new ErrorCode(1_040_011_001, "工作流标识已存在");

}
