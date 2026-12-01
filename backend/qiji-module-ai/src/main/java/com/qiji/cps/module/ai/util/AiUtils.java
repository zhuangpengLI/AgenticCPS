package com.qiji.cps.module.ai.util;

import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.qiji.cps.module.ai.enums.model.AiPlatformEnum;
import com.qiji.cps.module.ai.framework.ai.core.model.OpenAiCompatibleClientFactory;
import org.springaicommunity.moonshot.MoonshotChatOptions;
import org.springaicommunity.qianfan.QianFanChatOptions;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.messages.*;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.deepseek.DeepSeekAssistantMessage;
import org.springframework.ai.deepseek.DeepSeekChatOptions;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.tool.ToolCallback;

import java.util.*;

import static com.qiji.cps.framework.common.exception.util.ServiceExceptionUtil.exception;
import static com.qiji.cps.module.ai.enums.ErrorCodeConstants.MODEL_TOOL_CALL_UNSUPPORTED;

/**
 * Spring AI 工具类
 *
 * @author AgenticCPS源码
 */
public class AiUtils {

    public static final String TOOL_CONTEXT_LOGIN_USER = "LOGIN_USER";
    public static final String TOOL_CONTEXT_LOGIN_USER_ID = "LOGIN_USER_ID";
    public static final String TOOL_CONTEXT_TENANT_ID = "TENANT_ID";
    public static final String TOOL_CONTEXT_ACTOR_USER_ID = "ACTOR_USER_ID";
    public static final String TOOL_CONTEXT_ACTOR_USER_TYPE = "ACTOR_USER_TYPE";
    public static final String TOOL_CONTEXT_CONVERSATION_ID = "CONVERSATION_ID";
    public static final String TOOL_CONTEXT_CHAT_MODE = "CHAT_MODE";
    public static final String TOOL_CONTEXT_MCP_CLIENT_NAME = "MCP_CLIENT_NAME";
    public static final String TOOL_CONTEXT_ALLOW_MUTATION = "ALLOW_MUTATION";
    public static final String TOOL_CONTEXT_TRACE_ID = "TRACE_ID";

    public static ChatOptions buildChatOptions(AiPlatformEnum platform, String model, Double temperature, Integer maxTokens) {
        return buildChatOptions(platform, model, temperature, maxTokens, null, null);
    }

    public static ChatOptions buildChatOptions(AiPlatformEnum platform, String model, Double temperature, Integer maxTokens,
                                               List<ToolCallback> toolCallbacks, Map<String, Object> toolContext) {
        return buildChatOptions(platform, model, temperature, maxTokens, toolCallbacks, toolContext, false);
    }

    public static ChatOptions buildChatOptions(AiPlatformEnum platform, String model, Double temperature, Integer maxTokens,
                                               List<ToolCallback> toolCallbacks, Map<String, Object> toolContext,
                                               boolean hasMedia) {
        return buildChatOptions(platform, model, temperature, maxTokens, toolCallbacks, toolContext, hasMedia, null);
    }

    public static ChatOptions buildChatOptions(AiPlatformEnum platform, String model, Double temperature, Integer maxTokens,
                                               List<ToolCallback> toolCallbacks, Map<String, Object> toolContext,
                                               boolean hasMedia, Map<String, Object> reasoningOptions) {
        toolCallbacks = ObjUtil.defaultIfNull(toolCallbacks, Collections.emptyList());
        toolContext = withoutNullEntries(toolContext);
        if (!toolCallbacks.isEmpty() && !supportsToolCalling(platform)) {
            throw exception(MODEL_TOOL_CALL_UNSUPPORTED, platform.getName());
        }
        return AiChatUtils.buildChatOptions(platform, model, temperature, maxTokens, toolCallbacks, toolContext, hasMedia, reasoningOptions);
    }

    public static Map<String, Object> buildCommonToolContext() {
        return AiChatUtils.buildCommonToolContext();
    }

    /**
     * Spring AI 2.0.1 copies tool context with {@code Map.copyOf}, which rejects null keys and
     * values. A missing optional identity value has the same lookup semantics as a null value for
     * tool callbacks, so remove those entries at the options boundary without mutating the caller's
     * map.
     */
    private static Map<String, Object> withoutNullEntries(Map<String, Object> toolContext) {
        if (toolContext == null || toolContext.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, Object> sanitized = new LinkedHashMap<>(toolContext.size());
        for (Map.Entry<String, Object> entry : toolContext.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                sanitized.put(entry.getKey(), entry.getValue());
            }
        }
        return sanitized.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(sanitized);
    }

    /**
     * 判断平台对应的 Spring AI ChatOptions 是否支持工具回调。
     * <p>
     * 此处必须显式列举全部平台，新增平台时不能静默继承工具能力。
     *
     * @param platform 模型平台
     * @return 是否支持工具调用
     */
    public static boolean supportsToolCalling(AiPlatformEnum platform) {
        return switch (platform) {
            case TONG_YI, DEEP_SEEK, ZHI_PU, XING_HUO, DOU_BAO, HUN_YUAN, SILICON_FLOW,
                    MINI_MAX, MOONSHOT, BAI_CHUAN, STEP_FUN, MI_MO, OPENAI, AZURE_OPENAI, ANTHROPIC, GEMINI,
                    OLLAMA, GROK -> true;
            case YI_YAN, STABLE_DIFFUSION, MIDJOURNEY, SUNO, JEV, KLING -> false;
        };
    }

    public static Message buildMessage(String type, String content) {
        if (MessageType.USER.getValue().equals(type)) {
            return new UserMessage(content);
        }
        if (MessageType.ASSISTANT.getValue().equals(type)) {
            return new AssistantMessage(content);
        }
        if (MessageType.SYSTEM.getValue().equals(type)) {
            return new SystemMessage(content);
        }
        if (MessageType.TOOL.getValue().equals(type)) {
            throw new UnsupportedOperationException("暂不支持 tool 消息：" + content);
        }
        throw new IllegalArgumentException(StrUtil.format("未知消息类型({})", type));
    }

    @SuppressWarnings("ConstantValue")
    public static String getChatResponseContent(ChatResponse response) {
        if (response == null
                || response.getResult() == null
                || response.getResult().getOutput() == null) {
            return null;
        }
        return response.getResult().getOutput().getText();
    }

    @SuppressWarnings("ConstantValue")
    public static String getChatResponseReasoningContent(ChatResponse response) {
        if (response == null
                || response.getResult() == null
                || response.getResult().getOutput() == null) {
            return null;
        }
        if (response.getResult().getOutput() instanceof DeepSeekAssistantMessage) {
            return ((DeepSeekAssistantMessage) (response.getResult().getOutput())).getReasoningContent();
        }
        return null;
    }

}
