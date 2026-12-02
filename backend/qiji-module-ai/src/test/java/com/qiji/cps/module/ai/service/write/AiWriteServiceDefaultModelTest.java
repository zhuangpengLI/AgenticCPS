package com.qiji.cps.module.ai.service.write;

import com.qiji.cps.framework.common.pojo.CommonResult;
import com.qiji.cps.framework.dict.core.DictFrameworkUtils;
import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.framework.test.core.ut.BaseMockitoUnitTest;
import com.qiji.cps.module.ai.controller.admin.write.vo.AiWriteGenerateReqVO;
import com.qiji.cps.module.ai.controller.admin.write.vo.AiWriteGenerateRespVO;
import com.qiji.cps.module.ai.dal.dataobject.model.AiModelDO;
import com.qiji.cps.module.ai.dal.dataobject.write.AiWriteDO;
import com.qiji.cps.module.ai.dal.mysql.write.AiWriteMapper;
import com.qiji.cps.module.ai.enums.ErrorCodeConstants;
import com.qiji.cps.module.ai.enums.model.AiModelTypeEnum;
import com.qiji.cps.module.ai.enums.model.AiPlatformEnum;
import com.qiji.cps.module.ai.enums.write.AiWriteTypeEnum;
import com.qiji.cps.module.ai.service.model.AiModelService;
import com.qiji.cps.module.ai.service.requestlog.AiRequestLogService;
import com.qiji.cps.module.ai.service.requestlog.dto.AiRequestLogCreateReqDTO;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.qiji.cps.framework.common.exception.util.ServiceExceptionUtil.exception;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * {@link AiWriteServiceImpl} 默认对话模型回退与参数校验单元测试
 */
public class AiWriteServiceDefaultModelTest extends BaseMockitoUnitTest {

    private static final Long TENANT_ID = 1L;
    private static final Long USER_ID = 1L;
    private static final Long DEFAULT_MODEL_ID = 65L;
    private static final String DEFAULT_MODEL = "deepseek-v4-flash";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    @InjectMocks
    private AiWriteServiceImpl writeService;

    @Mock
    private AiModelService modalService;
    @Mock
    private AiRequestLogService requestLogService;
    @Mock
    private AiWriteMapper writeMapper;

    private MockedStatic<DictFrameworkUtils> dictMock;

    @BeforeEach
    public void setUp() {
        TenantContextHolder.setTenantId(TENANT_ID);
        dictMock = mockStatic(DictFrameworkUtils.class);
        dictMock.when(() -> DictFrameworkUtils.parseDictDataLabel(anyString(), nullable(Integer.class)))
                .thenReturn("自动");
    }

    @AfterEach
    public void tearDown() {
        dictMock.close();
        TenantContextHolder.clear();
    }

    @Test
    public void testGenerate_usesDefaultChatModelWhenModelIdIsNull() {
        // 准备：未传 modelId 的社群改写请求，应通过 Bean Validation 并回退默认对话模型
        AiWriteGenerateReqVO reqVO = buildRewriteReqVO(null);
        Set<String> violations = VALIDATOR.validate(reqVO).stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.toSet());
        assertEquals(Set.of(), violations);

        AiModelDO defaultModel = AiModelDO.builder()
                .id(DEFAULT_MODEL_ID)
                .platform(AiPlatformEnum.DEEP_SEEK.getPlatform())
                .model(DEFAULT_MODEL)
                .type(AiModelTypeEnum.CHAT.getType())
                .build();
        ChatModel chatModel = mock(ChatModel.class);
        when(modalService.getRequiredDefaultModel(AiModelTypeEnum.CHAT.getType())).thenReturn(defaultModel);
        when(modalService.getChatModel(DEFAULT_MODEL_ID)).thenReturn(chatModel);
        when(writeMapper.insert(any(AiWriteDO.class))).thenAnswer(inv -> {
            AiWriteDO writeDO = inv.getArgument(0);
            writeDO.setId(100L);
            return 1;
        });
        when(requestLogService.buildCreateReqDTO(anyString(), eq(USER_ID), any(), eq(100L), eq(defaultModel)))
                .thenReturn(new AiRequestLogCreateReqDTO().setTenantId(TENANT_ID).setUserId(USER_ID));
        ChatResponseMetadata metadata = ChatResponseMetadata.builder()
                .id("ut-resp").model(DEFAULT_MODEL).usage(new DefaultUsage(10, 20, 30)).build();
        ChatResponse response = new ChatResponse(
                Collections.singletonList(new Generation(new AssistantMessage("改写后的社群文案"))), metadata);
        when(chatModel.stream(any(Prompt.class))).thenReturn(Flux.just(response));

        // 执行
        List<CommonResult<AiWriteGenerateRespVO>> results = writeService
                .generateWriteContent(reqVO, USER_ID)
                .collectList()
                .block(TIMEOUT);

        // 断言
        assertNotNull(results);
        assertEquals(1, results.size());
        assertTrue(results.get(0).isSuccess());
        assertEquals("改写后的社群文案", results.get(0).getData().getContent());
        verify(modalService).getRequiredDefaultModel(AiModelTypeEnum.CHAT.getType());
        verify(modalService, never()).validateModel(any());
        verify(modalService).getChatModel(DEFAULT_MODEL_ID);
    }

    @Test
    public void testGenerate_returnsErrorFrameWhenNoDefaultChatModelExists() {
        when(modalService.getRequiredDefaultModel(AiModelTypeEnum.CHAT.getType()))
                .thenThrow(exception(ErrorCodeConstants.MODEL_DEFAULT_NOT_EXISTS));

        List<CommonResult<AiWriteGenerateRespVO>> results = writeService
                .generateWriteContent(buildRewriteReqVO(null), USER_ID)
                .collectList()
                .block(TIMEOUT);

        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals(ErrorCodeConstants.MODEL_DEFAULT_NOT_EXISTS.getCode(), results.get(0).getCode());
        verify(modalService, never()).getChatModel(any());
        verify(writeMapper, never()).insert(any(AiWriteDO.class));
    }

    @Test
    public void testGenerate_doesNotFallbackWhenExplicitModelIdIsDisabled() {
        when(modalService.validateModel(DEFAULT_MODEL_ID))
                .thenThrow(exception(ErrorCodeConstants.MODEL_DISABLE, DEFAULT_MODEL));

        List<CommonResult<AiWriteGenerateRespVO>> results = writeService
                .generateWriteContent(buildRewriteReqVO(DEFAULT_MODEL_ID), USER_ID)
                .collectList()
                .block(TIMEOUT);

        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals(ErrorCodeConstants.MODEL_DISABLE.getCode(), results.get(0).getCode());
        verify(modalService, never()).getRequiredDefaultModel(any());
        verify(modalService, never()).getChatModel(any());
    }

    private static AiWriteGenerateReqVO buildRewriteReqVO(Long modelId) {
        AiWriteGenerateReqVO reqVO = new AiWriteGenerateReqVO();
        reqVO.setType(AiWriteTypeEnum.REWRITE.getType());
        reqVO.setModelId(modelId);
        reqVO.setPrompt("请改写成高转化社群文案");
        reqVO.setOriginalContent("原始商品推广文案");
        reqVO.setLength(1);
        reqVO.setFormat(1);
        reqVO.setTone(1);
        reqVO.setLanguage(1);
        reqVO.setSceneParams(new AiWriteGenerateReqVO.SceneParams().setMode("改写"));
        return reqVO;
    }

}
