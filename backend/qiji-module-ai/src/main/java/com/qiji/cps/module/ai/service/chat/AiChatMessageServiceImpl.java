package com.qiji.cps.module.ai.service.chat;

import cn.hutool.core.codec.Base64;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.file.FileNameUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import com.qiji.cps.framework.common.pojo.CommonResult;
import com.qiji.cps.framework.common.pojo.PageResult;
import com.qiji.cps.framework.common.util.object.BeanUtils;
import com.qiji.cps.framework.tenant.core.util.TenantUtils;
import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.module.ai.controller.admin.chat.vo.message.AiChatMessagePageReqVO;
import com.qiji.cps.module.ai.controller.admin.chat.vo.message.AiChatMessageRespVO;
import com.qiji.cps.module.ai.controller.admin.chat.vo.message.AiChatMessageSendReqVO;
import com.qiji.cps.module.ai.controller.admin.chat.vo.message.AiChatMessageSendRespVO;
import com.qiji.cps.module.ai.dal.dataobject.chat.AiChatConversationDO;
import com.qiji.cps.module.ai.dal.dataobject.chat.AiChatMessageDO;
import com.qiji.cps.module.ai.dal.dataobject.knowledge.AiKnowledgeDocumentDO;
import com.qiji.cps.module.ai.dal.dataobject.model.AiChatRoleDO;
import com.qiji.cps.module.ai.dal.dataobject.model.AiModelDO;
import com.qiji.cps.module.ai.dal.mysql.chat.AiChatMessageMapper;
import com.qiji.cps.module.ai.enums.ErrorCodeConstants;
import com.qiji.cps.module.ai.enums.model.AiPlatformEnum;
import com.qiji.cps.module.ai.framework.ai.core.webserch.AiWebSearchClient;
import com.qiji.cps.module.ai.framework.ai.core.webserch.AiWebSearchRequest;
import com.qiji.cps.module.ai.framework.ai.core.webserch.AiWebSearchResponse;
import com.qiji.cps.module.ai.service.knowledge.AiKnowledgeDocumentService;
import com.qiji.cps.module.ai.service.knowledge.AiKnowledgeSegmentService;
import com.qiji.cps.module.ai.service.knowledge.bo.AiKnowledgeSegmentSearchReqBO;
import com.qiji.cps.module.ai.service.knowledge.bo.AiKnowledgeSegmentSearchRespBO;
import com.qiji.cps.module.ai.service.model.AiChatRoleService;
import com.qiji.cps.module.ai.service.model.AiModelService;
import com.qiji.cps.module.ai.service.chat.tool.AiChatToolAction;
import com.qiji.cps.module.ai.service.chat.tool.AiChatToolActionService;
import com.qiji.cps.module.ai.service.chat.tool.AiChatToolExecutionEvent;
import com.qiji.cps.module.ai.service.chat.tool.AiChatToolExecutionListener;
import com.qiji.cps.module.ai.service.chat.tool.AiChatToolRiskLevel;
import com.qiji.cps.module.ai.service.capability.AiCapabilitySnapshot;
import com.qiji.cps.module.ai.service.capability.AiCapabilitySnapshotService;
import com.qiji.cps.module.ai.util.AiUtils;
import com.qiji.cps.module.ai.util.FileTypeUtils;
import com.google.common.collect.Maps;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.StreamingChatModel;
import org.springframework.ai.chat.metadata.EmptyUsage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.util.MimeTypeUtils;
import org.springframework.ai.content.Media;
import com.qiji.cps.framework.common.util.http.HttpUtils;
import com.qiji.cps.module.ai.enums.model.AiModelInputModalityEnum;
import com.qiji.cps.module.ai.util.AiReasoningUtils;
import static com.qiji.cps.module.ai.enums.ErrorCodeConstants.CHAT_MESSAGE_IMAGE_READ_FAIL;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.time.LocalDateTime;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static com.qiji.cps.framework.common.exception.util.ServiceExceptionUtil.exception;
import static com.qiji.cps.framework.common.pojo.CommonResult.error;
import static com.qiji.cps.framework.common.pojo.CommonResult.success;
import static com.qiji.cps.framework.common.util.collection.CollectionUtils.convertList;
import static com.qiji.cps.framework.common.util.collection.CollectionUtils.convertSet;
import static com.qiji.cps.module.ai.enums.ErrorCodeConstants.CHAT_MESSAGE_NOT_EXIST;
import static com.qiji.cps.module.ai.enums.ErrorCodeConstants.CHAT_TOOL_INTENT_REQUEST_ID_REQUIRED;

/**
 * AI 聊天消息 Service 实现类
 *
 * @author fansili
 */
@Service
@Slf4j
public class AiChatMessageServiceImpl implements AiChatMessageService {

    /**
     * 联网搜索的结束数
     */
    private static final Integer WEB_SEARCH_COUNT = 10;
    /** Keep non-essential enrichment within the interactive-response budget. */
    private static final long PREPROCESS_TIMEOUT_SECONDS = 8;

    // TODO @芋艿：后续优化下对话的 Prompt 整体结构

    /**
     * 知识库转 {@link UserMessage} 的内容模版
     */
    private static final String KNOWLEDGE_USER_MESSAGE_TEMPLATE = "使用 <Reference></Reference> 标记中的内容作为本次对话的参考:\n\n" +
            "%s\n\n" + // 多个 <Reference></Reference> 的拼接
            "回答要求：\n- 避免提及你是从 <Reference></Reference> 获取的知识。";

    private static final String WEB_SEARCH_USER_MESSAGE_TEMPLATE = "使用 <WebSearch></WebSearch> 标记中的内容作为本次对话的参考:\n\n" +
            "%s\n\n" + // 多个 <WebSearch></WebSearch> 的拼接
            "回答要求：\n- 避免提及你是从 <WebSearch></WebSearch> 获取的知识。";

    /**
     * 附件转 ${@link UserMessage} 的内容模版
     */
    @SuppressWarnings("TextBlockMigration")
    private static final String Attachment_USER_MESSAGE_TEMPLATE = "使用 <Attachment></Attachment> 标记用户对话上传的附件内容:\n\n" +
            "%s\n\n" + // 多个 <Attachment></Attachment> 的拼接
            "回答要求：\n- 避免提及 <Attachment></Attachment> 附件的编码格式。";

    @Resource
    private AiChatMessageMapper chatMessageMapper;

    @Resource
    private AiChatConversationService chatConversationService;
    @Resource
    private AiChatRoleService chatRoleService;
    @Resource
    private AiModelService modalService;
    @Resource
    private AiKnowledgeSegmentService knowledgeSegmentService;
    @Resource
    private AiKnowledgeDocumentService knowledgeDocumentService;
    @Resource
    private AiChatIdentityContextService identityContextService;
    @Resource
    private AiChatToolCallbackService toolCallbackService;
    @Resource
    private AiChatToolActionService toolActionService;
    @Resource
    private List<AiChatMessageBlockResolver> blockResolvers;
    @Autowired(required = false)
    private AiWebSearchClient webSearchClient;

    @Transactional(rollbackFor = Exception.class)
    public AiChatMessageSendRespVO sendMessage(AiChatMessageSendReqVO sendReqVO, String ownerUserType, Long userId) {
        // 1.1 校验对话存在
        AiChatConversationDO conversation = chatConversationService
                .getOwnedConversation(sendReqVO.getConversationId(), ownerUserType, userId);
        normalizeAttachmentOnlyMessage(sendReqVO);
        AiChatToolAction requestedAction = toolActionService.requireAllowedAction(conversation, sendReqVO.getToolIntent());
        validateIntentRequestId(requestedAction, sendReqVO);
        List<AiChatMessageDO> historyMessages = getRecentContextMessages(conversation);
        // 1.2 校验模型
        AiModelDO model = modalService.validateModel(conversation.getModelId());
        Map<String, Object> reasoningOptions = resolveReasoningOptions(model, sendReqVO.getReasoningLevel());
        ChatModel chatModel = modalService.getChatModel(model.getId(), reasoningOptions);

        // 2.1 知识库召回
        List<AiKnowledgeSegmentSearchRespBO> knowledgeSegments = recallKnowledgeSegment(
                sendReqVO.getContent(), conversation);

        // 2.2 联网搜索
        AiWebSearchResponse webSearchResponse = Boolean.TRUE.equals(sendReqVO.getUseSearch()) && webSearchClient != null ?
                webSearchClient.search(new AiWebSearchRequest().setQuery(sendReqVO.getContent())
                        .setSummary(true).setCount(WEB_SEARCH_COUNT)) : null;

        // 3. 插入 user 发送消息
        AiChatMessageDO userMessage = createChatMessage(conversation.getId(), null, model,
                userId, conversation.getRoleId(), MessageType.USER, sendReqVO.getContent(), sendReqVO.getUseContext(),
                null, sendReqVO.getAttachmentUrls(), null);

        // 4.1 插入 assistant 接收消息
        AiChatMessageDO assistantMessage = createChatMessage(conversation.getId(), userMessage.getId(), model,
                userId, conversation.getRoleId(), MessageType.ASSISTANT, "", sendReqVO.getUseContext(),
                knowledgeSegments, null, webSearchResponse);

        AtomicReference<List<Map<String, Object>>> blocks = new AtomicReference<>(Collections.emptyList());
        AiChatToolExecutionListener blockListener = event -> collectBlocks(blocks, event);
        // The synchronous path does not expose tool events, but still resolves blocks.
        // 4.2 创建 chat 需要的 Prompt
        Prompt prompt = buildPrompt(conversation, historyMessages, knowledgeSegments, webSearchResponse, model, sendReqVO,
                requestedAction, blockListener, reasoningOptions);
        long modelStartedAt = System.nanoTime();
        ChatResponse chatResponse;
        try {
            chatResponse = ChatClient.builder(chatModel).build().prompt(prompt).call().chatResponse();
        } catch (Exception ex) {
            chatResponse = chatModel.call(prompt);
        }
        long modelDurationMs = elapsedMs(modelStartedAt);

        // 4.3 更新响应内容
        String newContent = AiUtils.getChatResponseContent(chatResponse);
        String newReasoningContent = AiUtils.getChatResponseReasoningContent(chatResponse);
        newContent = fallbackContentWhenModelReturnedEmpty(newContent, blocks.get());
        AiChatMessageSendRespVO.ModelUsage usage = toModelUsage(chatResponse);
        Long inputTokens = usage == null || usage.getPromptTokens() == null ? null : usage.getPromptTokens().longValue();
        Long outputTokens = usage == null || usage.getCompletionTokens() == null ? null : usage.getCompletionTokens().longValue();
        Long totalTokens = usage == null || usage.getTotalTokens() == null ? null : usage.getTotalTokens().longValue();
        chatMessageMapper.updateById(new AiChatMessageDO().setId(assistantMessage.getId())
                .setContent(newContent).setReasoningContent(newReasoningContent).setBlocks(blocks.get())
                .setRequestId(sendReqVO.getIntentRequestId() != null ? sendReqVO.getIntentRequestId().toString() : null)
                .setInputTokens(inputTokens).setOutputTokens(outputTokens).setTotalTokens(totalTokens)
                .setPromptTokens(usage == null ? null : usage.getPromptTokens())
                .setCompletionTokens(usage == null ? null : usage.getCompletionTokens())
                .setCacheReadInputTokens(usage == null ? null : usage.getCacheReadInputTokens())
                .setCacheWriteInputTokens(usage == null ? null : usage.getCacheWriteInputTokens()));
        // 4.4 响应结果
        Map<Long, AiKnowledgeDocumentDO> documentMap = knowledgeDocumentService.getKnowledgeDocumentMap(
                convertSet(knowledgeSegments, AiKnowledgeSegmentSearchRespBO::getDocumentId));
        List<AiChatMessageRespVO.KnowledgeSegment> segments = BeanUtils.toBean(knowledgeSegments,
                AiChatMessageRespVO.KnowledgeSegment.class, segment -> {
                    AiKnowledgeDocumentDO document = documentMap.get(segment.getDocumentId());
                    segment.setDocumentName(document != null ? document.getName() : null);
                });
        return new AiChatMessageSendRespVO()
                .setEventType("MESSAGE_COMPLETE")
                .setModelTrace(Boolean.TRUE.equals(sendReqVO.getDebugMode())
                        ? toDebugTrace(UUID.randomUUID().toString(), model, prompt, newContent,
                        newReasoningContent, usage, modelDurationMs, "SUCCEEDED") : null)
                .setSend(BeanUtils.toBean(userMessage, AiChatMessageSendRespVO.Message.class))
                .setReceive(BeanUtils.toBean(assistantMessage, AiChatMessageSendRespVO.Message.class)
                        .setContent(newContent).setSegments(segments)
                        .setWebSearchPages(webSearchResponse != null ? webSearchResponse.getLists() : null)
                        .setBlocks(blocks.get()).setUsage(usage)
                        .setInputTokens(inputTokens).setOutputTokens(outputTokens).setTotalTokens(totalTokens))
                .setUsage(usage);
    }

    @Override
    public Flux<CommonResult<AiChatMessageSendRespVO>> sendChatMessageStream(AiChatMessageSendReqVO sendReqVO,
            String ownerUserType, Long userId) {
        // MVC subscribes to the returned Flux on an async thread. Capture the request tenant before
        // returning so every deferred database operation remains scoped to the original tenant.
        Long tenantId = TenantContextHolder.getRequiredTenantId();
        // Emit an acknowledgement before any database, retrieval, or provider work starts. This
        // prevents a slow dependency from leaving SSE clients with a blank screen.
        String requestId = UUID.randomUUID().toString();
        AiChatMessageSendRespVO accepted = new AiChatMessageSendRespVO()
                .setEventType("TASK_ACCEPTED").setRequestId(requestId).setStage("ACCEPTED")
                .setElapsedMs(0L).setMessage("已接收请求，正在分析需求");
        return Flux.concat(Flux.just(success(accepted)),
                Flux.just(success(progressEvent(requestId, "PREPARING", 0, 2, 0L,
                        "正在准备对话上下文"))),
                Flux.defer(() -> TenantUtils.execute(tenantId,
                        () -> doSendChatMessageStream(sendReqVO, ownerUserType, userId, requestId, tenantId))))
                .onErrorResume(throwable -> {
                    log.warn("[sendChatMessageStream][requestId({}) conversationId({}) 预处理失败]",
                            requestId, sendReqVO.getConversationId(), throwable);
                    return Flux.just(error(ErrorCodeConstants.CHAT_STREAM_ERROR));
                });
    }

    private Flux<CommonResult<AiChatMessageSendRespVO>> doSendChatMessageStream(AiChatMessageSendReqVO sendReqVO,
            String ownerUserType, Long userId, String requestId, Long tenantId) {
        long startedAt = System.nanoTime();
        // 1.1 校验对话存在
        AiChatConversationDO conversation = chatConversationService
                .getOwnedConversation(sendReqVO.getConversationId(), ownerUserType, userId);
        normalizeAttachmentOnlyMessage(sendReqVO);
        AiChatToolAction requestedAction = toolActionService.requireAllowedAction(conversation, sendReqVO.getToolIntent());
        validateIntentRequestId(requestedAction, sendReqVO);
        List<AiChatMessageDO> historyMessages = getRecentContextMessages(conversation);
        // 1.2 校验模型
        AiModelDO model = modalService.validateModel(conversation.getModelId());
        Map<String, Object> reasoningOptions = resolveReasoningOptions(model, sendReqVO.getReasoningLevel());
        StreamingChatModel chatModel = modalService.getChatModel(model.getId(), reasoningOptions);
        // Retrieval and web search are independent. Run them concurrently and degrade only the
        // timed-out enrichment path instead of delaying the model indefinitely.
        CompletableFuture<List<AiKnowledgeSegmentSearchRespBO>> knowledgeFuture = CompletableFuture.supplyAsync(
                () -> TenantUtils.execute(tenantId,
                        () -> recallKnowledgeSegment(sendReqVO.getContent(), conversation)));
        CompletableFuture<AiWebSearchResponse> webSearchFuture = Boolean.TRUE.equals(sendReqVO.getUseSearch())
                && webSearchClient != null ? CompletableFuture.supplyAsync(() -> TenantUtils.execute(tenantId,
                () -> webSearchClient.search(new AiWebSearchRequest().setQuery(sendReqVO.getContent())
                        .setSummary(true).setCount(WEB_SEARCH_COUNT))))
                : CompletableFuture.completedFuture(null);
        AtomicBoolean degraded = new AtomicBoolean(false);
        List<AiKnowledgeSegmentSearchRespBO> knowledgeSegments = awaitEnrichment(knowledgeFuture, Collections.emptyList(),
                "knowledge", requestId, degraded);
        AiWebSearchResponse webSearchResponse = awaitEnrichment(webSearchFuture, null, "web-search", requestId, degraded);

        // 3. 插入 user 发送消息
        AiChatMessageDO userMessage = createChatMessage(conversation.getId(), null, model,
                userId, conversation.getRoleId(), MessageType.USER, sendReqVO.getContent(), sendReqVO.getUseContext(),
                null, sendReqVO.getAttachmentUrls(), null);

        // 4.1 插入 assistant 接收消息
        AiChatMessageDO assistantMessage = createChatMessage(conversation.getId(), userMessage.getId(), model,
                userId, conversation.getRoleId(), MessageType.ASSISTANT, "", sendReqVO.getUseContext(),
                knowledgeSegments, null, webSearchResponse);

        // 4.2 构建 Prompt，并进行调用
        Sinks.Many<AiChatToolExecutionEvent> toolEventSink = Sinks.many().unicast().onBackpressureBuffer();
        Object toolEventLock = new Object();
        AtomicReference<List<Map<String, Object>>> blocks = new AtomicReference<>(Collections.emptyList());
        Sinks.One<CommonResult<AiChatMessageSendRespVO>> completeSink = Sinks.one();
        AiChatToolExecutionListener toolExecutionListener = event -> {
            enrichToolEvent(conversation, event);
            collectBlocks(blocks, event);
            synchronized (toolEventLock) {
                toolEventSink.tryEmitNext(event);
            }
        };
        Prompt prompt = buildPrompt(conversation, historyMessages, knowledgeSegments, webSearchResponse, model, sendReqVO,
                requestedAction, toolExecutionListener, reasoningOptions);
        Flux<ChatResponse> streamResponse = startStreamSafely(chatModel, prompt);

        // 4.3 流式返回
        StringBuffer contentBuffer = new StringBuffer();
        StringBuffer reasoningContentBuffer = new StringBuffer();
        AtomicBoolean bodyStarted = new AtomicBoolean(false);
        AtomicReference<AiChatMessageSendRespVO.ModelUsage> lastUsage = new AtomicReference<>();

        // 防止执行多次知识库和联网搜索
        AtomicBoolean firstExecuteFlag = new AtomicBoolean(true);
        AtomicReference<List<AiChatMessageRespVO.KnowledgeSegment>> cacheSegments = new AtomicReference<>();
        AtomicReference<List<AiWebSearchResponse.WebPage>> cacheWebSearchPages = new AtomicReference<>();
        Flux<CommonResult<AiChatMessageSendRespVO>> messageFlux = streamResponse.map(chunk -> {
            // 仅首次：返回知识库、联网搜索
            if (StrUtil.isEmpty(contentBuffer)) {
                if (firstExecuteFlag.compareAndSet(true, false)) { // CAS 操作，确保仅执行一次
                    Map<Long, AiKnowledgeDocumentDO> documentMap = TenantUtils.execute(tenantId, () -> knowledgeDocumentService.getKnowledgeDocumentMap(
                            convertSet(knowledgeSegments, AiKnowledgeSegmentSearchRespBO::getDocumentId)));
                    cacheSegments.set(BeanUtils.toBean(knowledgeSegments, AiChatMessageRespVO.KnowledgeSegment.class, segment -> {
                        AiKnowledgeDocumentDO document = documentMap.get(segment.getDocumentId());
                        segment.setDocumentName(document != null ? document.getName() : null);
                    }));
                    if (webSearchResponse != null) {
                        cacheWebSearchPages.set(webSearchResponse.getLists());
                    }
                }
            }
            // 响应结果
            String newContent = AiUtils.getChatResponseContent(chunk);
            String newReasoningContent = AiUtils.getChatResponseReasoningContent(chunk);
            if (StrUtil.isNotEmpty(newContent)) {
                contentBuffer.append(newContent);
                bodyStarted.set(true);
            }
            if (StrUtil.isNotEmpty(newReasoningContent)) {
                reasoningContentBuffer.append(newReasoningContent);
            }
            AiChatMessageSendRespVO.ModelUsage usage = toModelUsage(chunk);
            if (usage != null) lastUsage.set(usage);
            return success(new AiChatMessageSendRespVO()
                    .setEventType("MESSAGE_DELTA")
                    .setRequestId(requestId).setStage("GENERATING")
                    .setElapsedMs(elapsedMs(startedAt))
                    .setSend(BeanUtils.toBean(userMessage, AiChatMessageSendRespVO.Message.class))
            .setReceive(BeanUtils.toBean(assistantMessage, AiChatMessageSendRespVO.Message.class)
                            .setContent(StrUtil.nullToDefault(newContent, "")) // 避免 null 的 情况
                            .setReasoningContent(StrUtil.nullToDefault(newReasoningContent, "")) // 避免 null 的 情况
                            .setSegments(cacheSegments.get()).setWebSearchPages(cacheWebSearchPages.get())
                            .setBlocks(blocks.get()).setUsage(usage))); // 知识库 + 联网搜索
        }).doOnComplete(() -> {
            String finalContent = fallbackContentWhenModelReturnedEmpty(contentBuffer.toString(), blocks.get());
            if (!finalContent.equals(contentBuffer.toString())) {
                contentBuffer.setLength(0);
                contentBuffer.append(finalContent);
            }
            AiChatMessageSendRespVO.ModelUsage usage = lastUsage.get();
            Long inputTokens = usage == null || usage.getPromptTokens() == null ? null : usage.getPromptTokens().longValue();
            Long outputTokens = usage == null || usage.getCompletionTokens() == null ? null : usage.getCompletionTokens().longValue();
            Long totalTokens = usage == null || usage.getTotalTokens() == null ? null : usage.getTotalTokens().longValue();
            TenantUtils.execute(tenantId, () -> chatMessageMapper.updateById(
                    new AiChatMessageDO().setId(assistantMessage.getId()).setContent(finalContent)
                            .setReasoningContent(reasoningContentBuffer.toString()).setBlocks(blocks.get())
                            .setRequestId(requestId)
                            .setInputTokens(inputTokens).setOutputTokens(outputTokens).setTotalTokens(totalTokens)
                            .setPromptTokens(lastUsage.get() == null ? null : lastUsage.get().getPromptTokens())
                            .setCompletionTokens(lastUsage.get() == null ? null : lastUsage.get().getCompletionTokens())
                            .setCacheReadInputTokens(lastUsage.get() == null ? null : lastUsage.get().getCacheReadInputTokens())
                            .setCacheWriteInputTokens(lastUsage.get() == null ? null : lastUsage.get().getCacheWriteInputTokens())));
            AiChatMessageSendRespVO response = new AiChatMessageSendRespVO().setEventType("MESSAGE_COMPLETE")
                    .setRequestId(requestId).setStage("COMPLETE").setElapsedMs(elapsedMs(startedAt))
                    .setUsage(usage)
                    .setSend(BeanUtils.toBean(userMessage, AiChatMessageSendRespVO.Message.class))
                    .setReceive(BeanUtils.toBean(assistantMessage, AiChatMessageSendRespVO.Message.class)
                            .setContent(finalContent)
                            .setReasoningContent(reasoningContentBuffer.toString())
                            .setSegments(cacheSegments.get()).setWebSearchPages(cacheWebSearchPages.get())
                            .setBlocks(blocks.get()).setUsage(usage)
                            .setInputTokens(inputTokens).setOutputTokens(outputTokens).setTotalTokens(totalTokens));
            if (Boolean.TRUE.equals(sendReqVO.getDebugMode())) {
                response.setModelTrace(toDebugTrace(requestId, model, prompt, finalContent,
                        reasoningContentBuffer.toString(), usage, elapsedMs(startedAt), "SUCCEEDED"));
            }
            completeSink.tryEmitValue(success(response));
        }).doOnError(throwable -> {
            log.error("[sendChatMessageStream][userId({}) sendReqVO({}) 发生异常]", userId, sendReqVO, throwable);
            TenantUtils.execute(tenantId, () -> {
                // 如果有内容，则更新内容
                if (StrUtil.isNotEmpty(contentBuffer)) {
                    chatMessageMapper.updateById(new AiChatMessageDO().setId(assistantMessage.getId())
                            .setContent(contentBuffer.toString()).setReasoningContent(reasoningContentBuffer.toString()));
                } else {
                    // 否则，则进行删除
                    chatMessageMapper.deleteById(assistantMessage.getId());
                }
            });
            completeSink.tryEmitEmpty();
        }).doOnCancel(() -> {
            log.info("[sendChatMessageStream][userId({}) sendReqVO({}) 取消请求]", userId, sendReqVO);
            TenantUtils.execute(tenantId, () -> {
                // 如果有内容，则更新内容
                if (StrUtil.isNotEmpty(contentBuffer)) {
                    chatMessageMapper.updateById(new AiChatMessageDO().setId(assistantMessage.getId())
                            .setContent(contentBuffer.toString()).setReasoningContent(reasoningContentBuffer.toString()));
                } else {
                    // 否则，则进行删除
                    chatMessageMapper.deleteById(assistantMessage.getId());
                }
            });
            completeSink.tryEmitEmpty();
        }).onErrorResume(error -> Flux.just(error(ErrorCodeConstants.CHAT_STREAM_ERROR)))
                .doFinally(signalType -> {
                    synchronized (toolEventLock) {
                        toolEventSink.tryEmitComplete();
                    }
                });
        Flux<CommonResult<AiChatMessageSendRespVO>> toolEventFlux = toolEventSink.asFlux()
                .map(event -> success(toToolExecutionResponse(event).setRequestId(requestId)
                        .setStage("TOOL_EXECUTION").setElapsedMs(elapsedMs(startedAt))));
        Flux<CommonResult<AiChatMessageSendRespVO>> completeEventFlux = completeSink.asMono().flux()
                .flatMap(result -> {
                    List<CommonResult<AiChatMessageSendRespVO>> events = new ArrayList<>();
                    events.add(result);
                    AiChatMessageSendRespVO data = result.getData();
                    if (data != null && data.getModelTrace() != null) {
                        events.add(success(new AiChatMessageSendRespVO().setEventType("MODEL_TRACE")
                                .setRequestId(requestId).setStage("DEBUG")
                                .setElapsedMs(elapsedMs(startedAt))
                                .setModelTrace(data.getModelTrace()).setUsage(data.getUsage())));
                    }
                    events.add(success(progressEvent(requestId, "COMPLETE", 2, 2,
                            elapsedMs(startedAt), "回答已完成").setEventType("TASK_COMPLETE")));
                    return Flux.fromIterable(events);
                });
        Flux<CommonResult<AiChatMessageSendRespVO>> heartbeatFlux = Flux.interval(Duration.ofSeconds(4))
                .takeWhile(ignored -> !bodyStarted.get())
                .map(ignored -> success(progressEvent(requestId, "WAITING_FOR_RESPONSE", 2, 2,
                        elapsedMs(startedAt), "正在整理检索结果，请稍候")))
                .takeUntilOther(completeSink.asMono());
        // Subscribe to the event sink before the single model stream subscription starts emitting tool callbacks.
        return Flux.concat(Flux.just(success(progressEvent(requestId, "GENERATING", 2, 2,
                        elapsedMs(startedAt), "资料已准备，正在生成回答"))),
                degraded.get() ? Flux.just(success(progressEvent(requestId, "DEGRADED", 2, 2,
                        elapsedMs(startedAt), "部分资料暂不可用，已使用可用信息继续回答")
                        .setEventType("TASK_DEGRADED").setDegraded(true))) : Flux.empty(),
                Flux.merge(toolEventFlux, messageFlux, completeEventFlux, heartbeatFlux));
    }

    private List<AiKnowledgeSegmentSearchRespBO> recallKnowledgeSegment(String content,
            AiChatConversationDO conversation) {
        // 1. 查询聊天角色
        if (conversation == null || conversation.getRoleId() == null) {
            return Collections.emptyList();
        }
        List<Long> knowledgeIds;
        if (conversation.getEffectiveCapabilitySnapshot() != null) {
            knowledgeIds = com.qiji.cps.module.ai.service.capability.AiCapabilitySnapshotService
                    .read(conversation).getKnowledgeIds();
        } else {
            AiChatRoleDO role = chatRoleService.getChatRole(conversation.getRoleId());
            knowledgeIds = role == null ? List.of() : role.getKnowledgeIds();
        }
        if (CollUtil.isEmpty(knowledgeIds)) return Collections.emptyList();

        // Independent vector stores can be queried concurrently. Keep a bounded merged result so
        // attaching an additional knowledge base does not linearly inflate prompt size.
        Long tenantId = TenantContextHolder.getRequiredTenantId();
        List<CompletableFuture<List<AiKnowledgeSegmentSearchRespBO>>> futures = knowledgeIds.stream()
                .map(knowledgeId -> CompletableFuture.supplyAsync(() -> TenantUtils.execute(tenantId,
                        () -> knowledgeSegmentService.searchKnowledgeSegment(new AiKnowledgeSegmentSearchReqBO()
                                .setKnowledgeId(knowledgeId).setContent(content)))
                ).exceptionally(ex -> {
                    log.warn("[recallKnowledgeSegment] knowledge [{}] retrieval failed", knowledgeId, ex);
                    return Collections.emptyList();
                })).toList();
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        return futures.stream().flatMap(future -> future.join().stream())
                .sorted(Comparator.comparing(AiKnowledgeSegmentSearchRespBO::getScore,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(10).toList();
    }

    /**
     * Some model providers perform request conversion before returning their Flux. A binary
     * incompatibility can therefore throw a fatal {@link LinkageError} outside Reactor's normal
     * error channel. Convert it to a regular stream failure so message cleanup and the SSE error
     * event still run instead of escaping into the servlet error dispatcher.
     */
    static Flux<ChatResponse> startStreamSafely(StreamingChatModel chatModel, Prompt prompt) {
        return Flux.defer(() -> {
            try {
                if (chatModel instanceof ChatModel cm) {
                    ChatClient chatClient = ChatClient.builder(cm).build();
                    return chatClient.prompt(prompt).stream().chatResponse();
                }
                return chatModel.stream(prompt);
            } catch (LinkageError error) {
                return Flux.error(new IllegalStateException(
                        "AI model provider is binary-incompatible with the current Spring AI runtime", error));
            } catch (Exception error) {
                return Flux.error(error);
            }
        });
    }

    private List<AiChatMessageDO> getRecentContextMessages(AiChatConversationDO conversation) {
        int maxContexts = conversation.getMaxContexts() == null ? 0 : conversation.getMaxContexts();
        // Two rows form one user/assistant exchange. Keep one extra exchange so the existing
        // replyId-based filtering can discard incomplete rows safely.
        return maxContexts <= 0 ? Collections.emptyList()
                : chatMessageMapper.selectRecentListByConversationId(conversation.getId(), maxContexts * 2 + 2);
    }

    private <T> T awaitEnrichment(CompletableFuture<T> future, T fallback, String dependency, String requestId,
                                  AtomicBoolean degraded) {
        try {
            // orTimeout starts when each future is created, so two concurrent dependencies share
            // one wall-clock budget instead of consuming the timeout sequentially.
            return future.orTimeout(PREPROCESS_TIMEOUT_SECONDS, TimeUnit.SECONDS).get();
        } catch (Exception ex) {
            log.warn("[ai-chat][requestId={}] {} enrichment timed out or failed; continuing with fallback",
                    requestId, dependency, ex);
            degraded.set(true);
            future.cancel(true);
            return fallback;
        }
    }

    private static long elapsedMs(long startedAt) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
    }

    private static AiChatMessageSendRespVO progressEvent(String requestId, String stage, int completed,
            int total, long elapsedMs, String message) {
        return new AiChatMessageSendRespVO().setEventType("TASK_PROGRESS").setRequestId(requestId)
                .setStage(stage).setCompletedItems(completed).setTotalItems(total)
                .setElapsedMs(elapsedMs).setMessage(message);
    }

    private Prompt buildPrompt(AiChatConversationDO conversation, List<AiChatMessageDO> messages,
                               List<AiKnowledgeSegmentSearchRespBO> knowledgeSegments,
                               AiWebSearchResponse webSearchResponse,
                               AiModelDO model, AiChatMessageSendReqVO sendReqVO,
                               AiChatToolAction requestedAction,
                               AiChatToolExecutionListener toolExecutionListener,
                               Map<String, Object> reasoningOptions) {
        List<Message> chatMessages = new ArrayList<>();
        // 1.1 System Context 角色设定
        String systemMessage = StrUtil.blankToDefault(
                toolCallbackService.appendSkillPackagePrompt(conversation, conversation.getSystemMessage()), conversation.getSystemMessage());
        if (StrUtil.isNotBlank(systemMessage)) {
            chatMessages.add(new SystemMessage(systemMessage));
        }
        if (requestedAction != null) {
            chatMessages.add(new SystemMessage(buildToolIntentMessage(requestedAction, sendReqVO.getIntentRequestId())));
        }

        // 1.2 历史 history message 历史消息
        List<AiChatMessageDO> contextMessages = filterContextMessages(messages, conversation, sendReqVO);
        contextMessages.forEach(message -> {
            chatMessages.add(MessageType.USER.getValue().equals(message.getType())
                    ? buildUserMessage(message.getContent(), message.getAttachmentUrls(), model)
                    : AiUtils.buildMessage(message.getType(), message.getContent()));
            UserMessage attachmentUserMessage = buildAttachmentUserMessage(message.getAttachmentUrls(), model);
            if (attachmentUserMessage != null) {
                chatMessages.add(attachmentUserMessage);
            }
            // TODO @芋艿：历史的知识库；历史的搜索，要不要拼接？
        });

        // 1.3 当前 user message 新发送消息：文本和本轮图片放在同一条 UserMessage
        chatMessages.add(buildUserMessage(sendReqVO.getContent(), sendReqVO.getAttachmentUrls(), model));

        // 1.4 知识库，通过 UserMessage 实现
        if (CollUtil.isNotEmpty(knowledgeSegments)) {
            String reference = knowledgeSegments.stream()
                    .map(segment -> "<Reference>" + segment.getContent() + "</Reference>")
                    .collect(Collectors.joining("\n\n"));
            chatMessages.add(new UserMessage(String.format(KNOWLEDGE_USER_MESSAGE_TEMPLATE, reference)));
        }

        // 1.5 联网搜索，通过 UserMessage 实现
        if (webSearchResponse != null && CollUtil.isNotEmpty(webSearchResponse.getLists())) {
            String webSearch = webSearchResponse.getLists().stream()
                    .map(page -> {
                        String summary = StrUtil.isNotEmpty(page.getSummary()) ?
                                "\nSummary: " + page.getSummary() : "";
                        return "<WebSearch title=\"" + page.getTitle() + "\" url=\"" + page.getUrl() + "\">"
                                + StrUtil.blankToDefault(page.getSummary(), page.getSnippet()) + "</WebSearch>";
                    })
                    .collect(Collectors.joining("\n\n"));
            chatMessages.add(new UserMessage(String.format(WEB_SEARCH_USER_MESSAGE_TEMPLATE, webSearch)));
        }

        // 1.6 附件，通过 UserMessage 实现
        if (CollUtil.isNotEmpty(sendReqVO.getAttachmentUrls())) {
            UserMessage attachmentUserMessage = buildAttachmentUserMessage(sendReqVO.getAttachmentUrls(), model);
            if (attachmentUserMessage != null) {
                chatMessages.add(attachmentUserMessage);
            }
        }

        // 2.1 查询 tool 工具
        List<ToolCallback> toolCallbacks = toolCallbackService.getToolCallbacks(conversation,
                toolActionService.getAvailableActionsByToolName(conversation), toolExecutionListener);
        Map<String,Object> toolContext = CollUtil.isNotEmpty(toolCallbacks) ? identityContextService.buildToolContext(conversation)
                : Map.of();
        // 2.2 构建 ChatOptions 对象
        AiPlatformEnum platform = AiPlatformEnum.validatePlatform(model.getPlatform());
        // 含 Media 时（包括选入上下文的历史消息），通义需要走多模态接口
        boolean hasMedia = CollUtil.anyMatch(chatMessages, message -> message instanceof UserMessage
                && CollUtil.isNotEmpty(((UserMessage) message).getMedia()));
        ChatOptions chatOptions = AiUtils.buildChatOptions(platform, model.getModel(),
                conversation.getTemperature(), conversation.getMaxTokens(),
                toolCallbacks, toolContext, hasMedia, reasoningOptions);
        return new Prompt(chatMessages, chatOptions);
    }

    private String buildToolIntentMessage(AiChatToolAction action, UUID intentRequestId) {
        StringBuilder message = new StringBuilder("[TrustedToolIntent]\n")
                .append("用户通过可信快捷入口选择了「").append(action.getLabel()).append("」。")
                .append("请优先考虑调用 ").append(action.getToolName())
                .append("，但如果该工具不适合，可以改用其他已授权工具或追问缺失参数。")
                .append("不要向用户暴露内部工具名。");
        if (intentRequestId != null) {
            message.append("本次请求的可信标识为 ").append(intentRequestId)
                    .append("；如工具支持幂等键，必须将该标识作为幂等键。");
        }
        return message.append("\n[/TrustedToolIntent]").toString();
    }

    private void validateIntentRequestId(AiChatToolAction action, AiChatMessageSendReqVO sendReqVO) {
        if (action != null && action.getRiskLevel() == AiChatToolRiskLevel.ASSET_WRITE
                && sendReqVO.getIntentRequestId() == null) {
            throw exception(CHAT_TOOL_INTENT_REQUEST_ID_REQUIRED);
        }
    }

    private AiChatMessageSendRespVO toToolExecutionResponse(AiChatToolExecutionEvent event) {
        return new AiChatMessageSendRespVO().setEventType(event.getEventType())
                .setToolExecution(new AiChatMessageSendRespVO.ToolExecution()
                        .setExecutionId(event.getExecutionId()).setToolName(event.getToolName())
                        .setIntent(event.getIntent()).setLabel(event.getLabel())
                        .setStatus(event.getStatus()).setMessage(event.getMessage())
                        .setSource(event.getSource()).setMcpClientName(event.getMcpClientName())
                        .setSkillCode(event.getSkillCode()).setSkillVersion(event.getSkillVersion()));
    }

    /**
     * Convert provider usage metadata to the public, nullable usage contract. Spring AI's
     * EmptyUsage uses zero values as a placeholder, which must not be presented as real billing
     * data to operators or persisted on the assistant message.
     */
    private AiChatMessageSendRespVO.ModelUsage toModelUsage(ChatResponse response) {
        if (response == null || response.getMetadata() == null) {
            return null;
        }
        Usage usage = response.getMetadata().getUsage();
        if (usage == null || usage instanceof EmptyUsage) {
            return null;
        }
        return new AiChatMessageSendRespVO.ModelUsage()
                .setPromptTokens(usage.getPromptTokens())
                .setCompletionTokens(usage.getCompletionTokens())
                .setTotalTokens(usage.getTotalTokens())
                .setCacheReadInputTokens(usage.getCacheReadInputTokens())
                .setCacheWriteInputTokens(usage.getCacheWriteInputTokens());
    }

    /**
     * Build a request-scoped debug record. The record is emitted only when explicitly requested
     * by an admin and is intentionally never written to the chat message table or application
     * logs, because it contains the complete prompt and model output.
     */
    private AiChatMessageSendRespVO.ModelDebugTrace toDebugTrace(String traceId, AiModelDO model,
                                                                  Prompt prompt, String output,
                                                                  String reasoning,
                                                                  AiChatMessageSendRespVO.ModelUsage usage,
                                                                  long durationMs, String status) {
        List<AiChatMessageSendRespVO.ModelDebugMessage> input = prompt == null || prompt.getInstructions() == null
                ? Collections.emptyList()
                : prompt.getInstructions().stream().map(message ->
                new AiChatMessageSendRespVO.ModelDebugMessage()
                        .setRole(message.getMessageType() == null ? null : message.getMessageType().getValue())
                        .setContent(message.getText())).toList();
        return new AiChatMessageSendRespVO.ModelDebugTrace()
                .setTraceId(traceId).setRound(0)
                .setModel(model == null ? null : model.getModel())
                .setStatus(status).setDurationMs(durationMs).setInput(input)
                .setOutput(output).setReasoning(reasoning).setUsage(usage);
    }

    /**
     * Fill source metadata when an older callback path did not attach it itself. Existing source
     * values always win because they carry the exact callback registry decision.
     */
    private void enrichToolEvent(AiChatConversationDO conversation, AiChatToolExecutionEvent event) {
        if (conversation == null || event == null || StrUtil.isNotBlank(event.getSource())
                || StrUtil.isBlank(event.getToolName())) {
            return;
        }
        try {
            AiCapabilitySnapshot snapshot = AiCapabilitySnapshotService.read(conversation);
            if (snapshot != null && CollUtil.isNotEmpty(snapshot.getTools())) {
                snapshot.getTools().stream()
                        .filter(tool -> event.getToolName().equals(tool.getName()))
                        .findFirst().ifPresent(tool -> {
                            event.setSource(tool.getServerId() == null ? "LOCAL" : "MCP")
                                    .setMcpClientName(tool.getServerCode())
                                    .setSkillCode(tool.getSkillCode())
                                    .setSkillVersion(tool.getSkillVersion());
                        });
            }
        } catch (RuntimeException ignored) {
            // Source decoration is best effort and must not affect a successful tool invocation.
        }
    }

    private void collectBlocks(AtomicReference<List<Map<String, Object>>> blocks,
                               AiChatToolExecutionEvent event) {
        if (!"TOOL_SUCCEEDED".equals(event.getEventType()) || StrUtil.isEmpty(event.getResultPayload())
                || CollUtil.isEmpty(blockResolvers)) {
            return;
        }
        for (AiChatMessageBlockResolver resolver : blockResolvers) {
            if (!resolver.supports(event.getToolName())) {
                continue;
            }
            try {
                List<Map<String, Object>> resolved = resolver.resolve(event.getToolName(), event.getResultPayload());
                if (CollUtil.isNotEmpty(resolved)) {
                    List<Map<String, Object>> merged = new ArrayList<>(blocks.get());
                    merged.addAll(resolved);
                    blocks.set(Collections.unmodifiableList(merged));
                }
            } catch (RuntimeException ex) {
                log.warn("[collectBlocks][toolName({}) resolve structured blocks failed]", event.getToolName(), ex);
            }
            return;
        }
    }

    /**
     * Some providers finish a tool call with no assistant text. Keep the structured tool result
     * visible and persisted instead of replacing it with an empty assistant bubble.
     */
    String fallbackContentWhenModelReturnedEmpty(String content, List<Map<String, Object>> blocks) {
        if (StrUtil.isNotBlank(content) || CollUtil.isEmpty(blocks)) {
            return StrUtil.nullToDefault(content, "");
        }
        Map<String, Object> first = blocks.get(0);
        Object items = first.get("items");
        if (items instanceof Collection<?> collection) {
            return "查询完成，共找到 " + collection.size() + " 条结果，请查看下方查询结果。";
        }
        Object title = first.get("title");
        return title == null ? "查询完成，请查看下方查询结果。" : "查询完成：「" + title + "」。";
    }

    /**
     * 从历史消息中，获得倒序的 n 组消息作为消息上下文
     * <p>
     * n 组：指的是 user + assistant 形成一组
     *
     * @param messages     消息列表
     * @param conversation 对话
     * @param sendReqVO    发送请求
     * @return 消息上下文
     */
    private List<AiChatMessageDO> filterContextMessages(List<AiChatMessageDO> messages,
            AiChatConversationDO conversation,
            AiChatMessageSendReqVO sendReqVO) {
        if (conversation.getMaxContexts() == null || ObjUtil.notEqual(sendReqVO.getUseContext(), Boolean.TRUE)) {
            return Collections.emptyList();
        }
        List<AiChatMessageDO> contextMessages = new ArrayList<>(conversation.getMaxContexts() * 2);
        for (int i = messages.size() - 1; i >= 0; i--) {
            AiChatMessageDO assistantMessage = CollUtil.get(messages, i);
            if (assistantMessage == null || assistantMessage.getReplyId() == null) {
                continue;
            }
            AiChatMessageDO userMessage = CollUtil.get(messages, i - 1);
            if (userMessage == null
                    || ObjUtil.notEqual(assistantMessage.getReplyId(), userMessage.getId())
                    || StrUtil.isEmpty(assistantMessage.getContent())) {
                continue;
            }
            // 由于后续要 reverse 反转，所以先添加 assistantMessage
            contextMessages.add(assistantMessage);
            contextMessages.add(userMessage);
            // 超过最大上下文，结束
            if (contextMessages.size() >= conversation.getMaxContexts() * 2) {
                break;
            }
        }
        Collections.reverse(contextMessages);
        return contextMessages;
    }

    private UserMessage buildAttachmentUserMessage(List<String> attachmentUrls, AiModelDO model) {
        if (CollUtil.isEmpty(attachmentUrls)) {
            return null;
        }
        // 读取文件内容
        Map<String, String> attachmentContents = Maps.newLinkedHashMapWithExpectedSize(attachmentUrls.size());
        for (String attachmentUrl : attachmentUrls) {
            // 模型配置了 image 输入的图片，已通过 UserMessage 的 Media 传输
            if (isMediaImage(attachmentUrl, model)) {
                continue;
            }
            try {
                String name = getAttachmentFileName(attachmentUrl);
                String mineType = FileTypeUtils.getMineType(name);
                String content;
                if (FileTypeUtils.isImage(mineType)) {
                    // 特殊：图片则转为 Base64
                    byte[] bytes = HttpUtil.downloadBytes(attachmentUrl);
                    content = Base64.encode(bytes);
                } else {
                    content = knowledgeDocumentService.readUrl(attachmentUrl);
                }
                if (StrUtil.isNotEmpty(content)) {
                    attachmentContents.put(name, content);
                }
            } catch (Exception e) {
                log.error("[buildAttachmentUserMessage][读取附件({}) 发生异常]", attachmentUrl, e);
            }
        }
        if (CollUtil.isEmpty(attachmentContents)) {
            return null;
        }

        // 拼接 UserMessage 消息
        String attachment = attachmentContents.entrySet().stream()
                .map(entry -> "<Attachment name=\"" + entry.getKey() + "\">" + entry.getValue() + "</Attachment>")
                .collect(Collectors.joining("\n\n"));
        return new UserMessage(String.format(Attachment_USER_MESSAGE_TEMPLATE, attachment));
    }

    /**
     * 构建 user 消息：文本和该轮的图片放在同一条 {@link UserMessage}，图片以 Resource 形式作为 {@link Media}
     *
     * @param content 文本
     * @param attachmentUrls 该轮附件 URL 数组
     * @param model 模型
     * @return user 消息；没有图片时为纯文本消息。图片读取失败时抛出异常，不降级为纯文本
     */
    private UserMessage buildUserMessage(String content, List<String> attachmentUrls, AiModelDO model) {
        // 1. 读取该轮图片：仅模型配置了 image 输入的图片，以 Resource 作为 Media；读取失败直接报错，不降级为纯文本
        List<Media> medias = new ArrayList<>();
        if (CollUtil.isNotEmpty(attachmentUrls)) {
            for (String url : attachmentUrls) {
                if (!isMediaImage(url, model)) {
                    continue;
                }
                try {
                    String mineType = FileTypeUtils.getMineType(getAttachmentFileName(url));
                    medias.add(new Media(MimeTypeUtils.parseMimeType(mineType),
                            new ByteArrayResource(HttpUtil.downloadBytes(url))));
                } catch (Exception e) {
                    log.error("[buildUserMessage][读取图片({}) 发生异常]", url, e);
                    throw exception(CHAT_MESSAGE_IMAGE_READ_FAIL, getAttachmentFileName(url));
                }
            }
        }
        // 2.1 没有图片：纯文本的 user 消息
        if (CollUtil.isEmpty(medias)) {
            return new UserMessage(content);
        }
        // 2.2 有图片：文本和图片放在同一条 user 消息
        return UserMessage.builder().text(content).media(medias).build();
    }

    /**
     * 判断附件是否作为 {@link Media} 传输：是图片，并且模型配置了 image 输入
     *
     * 其它附件（未配置 image 的图片、视频、文档）走原来的 Attachment 文本逻辑
     *
     * @param url 附件 URL
     * @param model 模型
     * @return 是否作为 Media 传输
     */
    private static boolean isMediaImage(String url, AiModelDO model) {
        return FileTypeUtils.isImage(FileTypeUtils.getMineType(getAttachmentFileName(url)))
                && AiModelInputModalityEnum.isSupported(model.getInputModalities(), AiModelInputModalityEnum.IMAGE);
    }

    private static String getAttachmentFileName(String url) {
        return FileNameUtil.getName(HttpUtils.removeUrlPathQueryAndFragment(url));
    }

    /**
     * 解析本次的思考参数，并完成发送前的全部思考校验
     *
     * 顺序：平台一致 → 生效档位 → 平台路由 → 取参数（深拷贝） → Gemini 按实际模型校验参数
     *
     * @param model 模型
     * @param requestedLevel 请求的档位，可为空
     * @return 思考参数；模型未配置思考时为 null，保持原有行为
     */
    private Map<String, Object> resolveReasoningOptions(AiModelDO model, String requestedLevel) {
        // 1. 未配置思考：不查 API 密钥、不做平台校验；请求仍带档位（页面过期）时报错
        if (!AiReasoningUtils.isReasoningConfigured(model)) {
            AiReasoningUtils.resolveReasoningLevel(model, requestedLevel);
            return null;
        }
        // 2. 已配置思考
        AiPlatformEnum platform = modalService.validateReasoningPlatform(model);
        String level = AiReasoningUtils.resolveReasoningLevel(model, requestedLevel);
        AiReasoningUtils.validateReasoningRoute(platform, model);
        Map<String, Object> reasoningOptions = AiReasoningUtils.getReasoningOptions(model, level);
        // Gemini：JDK17 保存的参数可能不适用于本分支的原生客户端，发送前按实际模型校验
        AiReasoningUtils.validateGeminiReasoningOptions(platform, model.getModel(), level, reasoningOptions);
        return reasoningOptions;
    }

    /**
     * Image-only messages are a supported mobile use case. Keep the request
     * contract backwards compatible by supplying a safe prompt server-side;
     * reject an actually empty message before it reaches a model provider.
     */
    private void normalizeAttachmentOnlyMessage(AiChatMessageSendReqVO request) {
        if (StrUtil.isBlank(request.getContent()) && CollUtil.isNotEmpty(request.getAttachmentUrls())) {
            request.setContent("请分析我上传的图片，并给出购买建议。");
        }
        if (StrUtil.isBlank(request.getContent())) {
            throw new IllegalArgumentException("聊天内容或附件不能为空");
        }
        if (CollUtil.size(request.getAttachmentUrls()) > 3) {
            throw new IllegalArgumentException("最多上传 3 个附件");
        }
    }

    private AiChatMessageDO createChatMessage(Long conversationId, Long replyId,
                                              AiModelDO model, Long userId, Long roleId,
                                              MessageType messageType, String content, Boolean useContext,
                                              List<AiKnowledgeSegmentSearchRespBO> knowledgeSegments,
                                              List<String> attachmentUrls,
                                              AiWebSearchResponse webSearchResponse) {
        AiChatMessageDO message = new AiChatMessageDO().setConversationId(conversationId).setReplyId(replyId)
                .setModel(model.getModel()).setModelId(model.getId()).setUserId(userId).setRoleId(roleId)
                .setType(messageType.getValue()).setContent(content).setUseContext(useContext)
                .setSegmentIds(convertList(knowledgeSegments, AiKnowledgeSegmentSearchRespBO::getId))
                .setAttachmentUrls(attachmentUrls);
        if (webSearchResponse != null) {
            message.setWebSearchPages(webSearchResponse.getLists());
        }
        message.setCreateTime(LocalDateTime.now());
        chatMessageMapper.insert(message);
        return message;
    }

    @Override
    public List<AiChatMessageDO> getChatMessageListByConversationId(Long conversationId) {
        return chatMessageMapper.selectListByConversationId(conversationId);
    }

    @Override
    public void deleteChatMessage(Long id, Long userId) {
        // 1. 校验消息存在
        AiChatMessageDO message = chatMessageMapper.selectById(id);
        if (message == null || ObjUtil.notEqual(message.getUserId(), userId)) {
            throw exception(CHAT_MESSAGE_NOT_EXIST);
        }
        // 2. 执行删除
        chatMessageMapper.deleteById(id);
    }

    @Override
    public void deleteChatMessageByConversationId(Long conversationId, Long userId) {
        // 1. 校验消息存在
        List<AiChatMessageDO> messages = chatMessageMapper.selectListByConversationId(conversationId);
        if (CollUtil.isEmpty(messages) || ObjUtil.notEqual(messages.get(0).getUserId(), userId)) {
            throw exception(CHAT_MESSAGE_NOT_EXIST);
        }
        // 2. 执行删除
        chatMessageMapper.deleteByIds(convertList(messages, AiChatMessageDO::getId));
    }

    @Override
    public void deleteChatMessageByAdmin(Long id) {
        // 1. 校验消息存在
        AiChatMessageDO message = chatMessageMapper.selectById(id);
        if (message == null) {
            throw exception(CHAT_MESSAGE_NOT_EXIST);
        }
        // 2. 执行删除
        chatMessageMapper.deleteById(id);
    }

    @Override
    public Map<Long, Integer> getChatMessageCountMap(Collection<Long> conversationIds) {
        return chatMessageMapper.selectCountMapByConversationId(conversationIds);
    }

    @Override
    public PageResult<AiChatMessageDO> getChatMessagePage(AiChatMessagePageReqVO pageReqVO) {
        return chatMessageMapper.selectPage(pageReqVO);
    }

}
