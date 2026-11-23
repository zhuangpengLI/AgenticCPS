package com.qiji.cps.module.ai.service.model;

import cn.hutool.core.util.ObjUtil;
import com.qiji.cps.module.ai.enums.model.AiPlatformEnum;
import com.qiji.cps.module.ai.framework.ai.core.model.AiModelFactory;
import com.qiji.cps.module.ai.framework.ai.core.model.midjourney.api.MidjourneyApi;
import com.qiji.cps.module.ai.framework.ai.core.model.speech.AiSpeechModel;
import com.qiji.cps.module.ai.framework.ai.core.model.suno.api.SunoApi;
import com.qiji.cps.module.ai.framework.ai.core.model.tencent.api.TencentTtsApi;
import com.qiji.cps.module.ai.framework.ai.core.model.jev.TypeSafeJevClient;
import com.qiji.cps.module.ai.framework.ai.core.ocr.OcrModel;
import com.qiji.cps.module.ai.framework.ai.core.ocr.OcrException;
import com.volcengine.ark.runtime.service.ArkService;
import com.qiji.cps.module.ai.enums.model.AiModelTypeEnum;
import com.qiji.cps.framework.common.enums.CommonStatusEnum;
import com.qiji.cps.framework.common.pojo.PageResult;
import com.qiji.cps.framework.common.util.object.BeanUtils;
import static com.qiji.cps.framework.common.util.collection.CollectionUtils.convertMap;
import static com.qiji.cps.framework.common.util.collection.CollectionUtils.filterList;
import com.qiji.cps.module.ai.controller.admin.model.vo.model.AiModelPageReqVO;
import com.qiji.cps.module.ai.controller.admin.model.vo.model.AiModelSaveReqVO;
import com.qiji.cps.module.ai.dal.dataobject.model.AiApiKeyDO;
import com.qiji.cps.module.ai.dal.dataobject.model.AiModelDO;
import com.qiji.cps.module.ai.dal.mysql.model.AiChatMapper;
import com.qiji.cps.module.ai.util.AiReasoningUtils;
import static com.qiji.cps.module.ai.enums.ErrorCodeConstants.MODEL_REASONING_PLATFORM_MISMATCH;
import com.agentsflex.llm.ollama.OllamaLlm;
import com.agentsflex.llm.ollama.OllamaLlmConfig;
import com.agentsflex.llm.qwen.QwenLlm;
import com.agentsflex.llm.qwen.QwenLlmConfig;
import dev.tinyflow.core.Tinyflow;
import jakarta.annotation.Resource;
import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.image.ImageModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.qiji.cps.framework.common.exception.util.ServiceExceptionUtil.exception;
import static com.qiji.cps.module.ai.enums.ErrorCodeConstants.*;

/**
 * AI 模型 Service 实现类
 *
 * @author fansili
 */
@Service
@Validated
public class AiModelServiceImpl implements AiModelService {

    private static final Set<AiPlatformEnum> OCR_PLATFORMS = EnumSet.of(AiPlatformEnum.TONG_YI, AiPlatformEnum.SILICON_FLOW,
            AiPlatformEnum.HUN_YUAN, AiPlatformEnum.YI_YAN, AiPlatformEnum.DOU_BAO, AiPlatformEnum.DEEP_SEEK);

    @Resource
    private AiApiKeyService apiKeyService;

    @Resource
    private AiChatMapper modelMapper;

    @Resource
    private AiModelFactory modelFactory;

    @Override
    public Long createModel(AiModelSaveReqVO createReqVO) {
        // 1. 校验
        AiPlatformEnum platform = AiPlatformEnum.validatePlatform(createReqVO.getPlatform());
        validatePlatformAndType(createReqVO.getPlatform(), createReqVO.getType(), createReqVO.getKeyId());
        AiApiKeyDO apiKey = apiKeyService.validateApiKey(createReqVO.getKeyId());
        AiModelDO model = BeanUtils.toBean(createReqVO, AiModelDO.class);
        validateReasoningConfig(platform, apiKey, model);

        // 2. 插入：未配置（null 或档位为空）时思考配置不写入
        if (!AiReasoningUtils.isReasoningConfigured(model)) {
            model.setReasoningConfig(null);
        }
        modelMapper.insert(model);
        return model.getId();
    }

    @Override
    public void updateModel(AiModelSaveReqVO updateReqVO) {
        // 1. 校验
        validateModelExists(updateReqVO.getId());
        AiPlatformEnum platform = AiPlatformEnum.validatePlatform(updateReqVO.getPlatform());
        validatePlatformAndType(updateReqVO.getPlatform(), updateReqVO.getType(), updateReqVO.getKeyId());
        AiApiKeyDO apiKey = apiKeyService.validateApiKey(updateReqVO.getKeyId());
        AiModelDO updateObj = BeanUtils.toBean(updateReqVO, AiModelDO.class);
        validateReasoningConfig(platform, apiKey, updateObj);

        // 2. 更新：未配置（null 或档位为空）时思考配置清空，由 updateForSave 与普通字段同一条 UPDATE 置空
        if (!AiReasoningUtils.isReasoningConfigured(updateObj)) {
            updateObj.setReasoningConfig(null);
        }
        modelMapper.updateForSave(updateObj);
    }

    /**
     * 校验思考配置的业务规则；档位格式、判重、默认档位、思考参数 null 已由 {@link AiModelSaveReqVO} 校验
     *
     * 未配置或清空时，不做平台相关的校验
     */
    private static void validateReasoningConfig(AiPlatformEnum platform, AiApiKeyDO apiKey, AiModelDO model) {
        if (!AiReasoningUtils.isReasoningConfigured(model)) {
            return;
        }
        AiReasoningUtils.validateReasoningConfig(platform, AiPlatformEnum.validatePlatform(apiKey.getPlatform()),
                model.getType(), model.getModel(), model.getReasoningConfig());
    }

    @Override
    public void deleteModel(Long id) {
        // 校验存在
        validateModelExists(id);
        // 删除
        modelMapper.deleteById(id);
    }

    private AiModelDO validateModelExists(Long id) {
        AiModelDO model = modelMapper.selectById(id);
        if (modelMapper.selectById(id) == null) {
            throw exception(MODEL_NOT_EXISTS);
        }
        return model;
    }

    @Override
    public AiModelDO getModel(Long id) {
        return modelMapper.selectById(id);
    }

    @Override
    public AiModelDO getRequiredDefaultModel(Integer type) {
        AiModelDO model = modelMapper.selectFirstByStatus(type, CommonStatusEnum.ENABLE.getStatus());
        if (model == null) {
            throw exception(MODEL_DEFAULT_NOT_EXISTS);
        }
        return model;
    }

    @Override
    public PageResult<AiModelDO> getModelPage(AiModelPageReqVO pageReqVO) {
        return modelMapper.selectPage(pageReqVO);
    }

    @Override
    public AiModelDO validateModel(Long id) {
        AiModelDO model = validateModelExists(id);
        if (CommonStatusEnum.isDisable(model.getStatus())) {
            throw exception(MODEL_DISABLE);
        }
        return model;
    }

    @Override
    public List<AiModelDO> getModelListByStatusAndType(Integer status, Integer type, String platform) {
        return modelMapper.selectListByStatusAndType(status, type, platform);
    }

    // ========== 与 Spring AI 集成 ==========

    @Override
    public ChatModel getChatModel(Long id) {
        return getChatModel(id, null);
    }

    @Override
    public ChatModel getChatModel(Long id, Map<String, Object> reasoningOptions) {
        AiModelDO model = validateModel(id);
        AiApiKeyDO apiKey = apiKeyService.validateApiKey(model.getKeyId());
        AiPlatformEnum platform = AiPlatformEnum.validatePlatform(apiKey.getPlatform());
        return modelFactory.getOrCreateChatModel(platform, apiKey.getApiKey(), apiKey.getUrl(), reasoningOptions);
    }

    @Override
    public AiPlatformEnum validateReasoningPlatform(AiModelDO model) {
        AiPlatformEnum platform = AiPlatformEnum.validatePlatform(model.getPlatform());
        // 未配置思考：不查 API 密钥、不校验，与现状一致
        if (!AiReasoningUtils.isReasoningConfigured(model)) {
            return platform;
        }
        // 已配置思考：选客户端用 API 密钥的平台，路由用模型的平台，两者必须一致（库里已有的不一致数据也在这里拒绝）
        AiApiKeyDO apiKey = apiKeyService.validateApiKey(model.getKeyId());
        if (!platform.getPlatform().equals(apiKey.getPlatform())) {
            throw exception(MODEL_REASONING_PLATFORM_MISMATCH, platform.getPlatform(), apiKey.getPlatform());
        }
        return platform;
    }

    private void validatePlatformAndType(String platform, Integer type, Long keyId) {
        AiPlatformEnum modelPlatform = AiPlatformEnum.validatePlatform(platform);
        if (AiPlatformEnum.JEV.getPlatform().equals(platform)
                && !AiModelTypeEnum.EVALUATION.getType().equals(type)) {
            throw exception(MODEL_USE_TYPE_ERROR);
        }
        if (modelPlatform == AiPlatformEnum.JEV) {
            AiApiKeyDO apiKey = apiKeyService.validateApiKey(keyId);
            if (!AiPlatformEnum.JEV.getPlatform().equals(apiKey.getPlatform())) {
                throw exception(MODEL_USE_TYPE_ERROR);
            }
        } else {
            apiKeyService.validateApiKey(keyId);
        }
    }

    @Override
    public TypeSafeJevClient getJevClient(Long id) {
        AiModelDO model = validateModel(id);
        if (!AiPlatformEnum.JEV.getPlatform().equals(model.getPlatform())
                || !AiModelTypeEnum.EVALUATION.getType().equals(model.getType())) {
            throw exception(MODEL_USE_TYPE_ERROR);
        }
        AiApiKeyDO apiKey = apiKeyService.validateApiKey(model.getKeyId());
        AiPlatformEnum platform = AiPlatformEnum.validatePlatform(apiKey.getPlatform());
        if (platform != AiPlatformEnum.JEV) {
            throw exception(MODEL_USE_TYPE_ERROR);
        }
        return modelFactory.getOrCreateJevClient(apiKey.getApiKey(), apiKey.getUrl());
    }

    @Override
    public ImageModel getImageModel(Long id) {
        AiModelDO model = validateModel(id);
        AiApiKeyDO apiKey = apiKeyService.validateApiKey(model.getKeyId());
        AiPlatformEnum platform = AiPlatformEnum.validatePlatform(apiKey.getPlatform());
        return modelFactory.getOrCreateImageModel(platform, apiKey.getApiKey(), apiKey.getUrl(), model.getModel());
    }

    @Override
    public MidjourneyApi getMidjourneyApi(Long id) {
        AiModelDO model = validateModel(id);
        AiApiKeyDO apiKey = apiKeyService.validateApiKey(model.getKeyId());
        return modelFactory.getOrCreateMidjourneyApi(apiKey.getApiKey(), apiKey.getUrl());
    }

    @Override
    public MidjourneyApi getMidjourneyApi(AiApiKeyDO apiKey) {
        return modelFactory.getOrCreateMidjourneyApi(apiKey.getApiKey(), apiKey.getUrl());
    }

    @Override
    public ArkService getArkService(Long id) {
        AiModelDO model = validateModel(id);
        AiApiKeyDO apiKey = apiKeyService.validateApiKey(model.getKeyId());
        validateImagePlatform(model, apiKey);
        return modelFactory.getOrCreateArkService(apiKey.getApiKey(), apiKey.getUrl());
    }

    private static AiPlatformEnum validateImagePlatform(AiModelDO model, AiApiKeyDO apiKey) {
        if (ObjUtil.notEqual(model.getPlatform(), apiKey.getPlatform())) {
            throw exception(IMAGE_MODEL_PLATFORM_MISMATCH, model.getPlatform(), apiKey.getPlatform());
        }
        return AiPlatformEnum.validatePlatform(apiKey.getPlatform());
    }

    @Override
    public SunoApi getSunoApi() {
        AiApiKeyDO apiKey = apiKeyService.getRequiredDefaultApiKey(
                AiPlatformEnum.SUNO.getPlatform(), CommonStatusEnum.ENABLE.getStatus());
        return modelFactory.getOrCreateSunoApi(apiKey.getApiKey(), apiKey.getUrl());
    }

    @Override
    public SunoApi getSunoApi(AiApiKeyDO apiKey) {
        return modelFactory.getOrCreateSunoApi(apiKey.getApiKey(), apiKey.getUrl());
    }

    @Override
    public AiSpeechModel getTextToSpeechModel(AiApiKeyDO apiKey, String model) {
        AiPlatformEnum platform = AiPlatformEnum.validatePlatform(apiKey.getPlatform());
        return modelFactory.getOrCreateTextToSpeechModel(platform, apiKey.getApiKey(), apiKey.getUrl(), model);
    }

    @Override
    public TranscriptionModel getTranscriptionModel(AiApiKeyDO apiKey, String model) {
        AiPlatformEnum platform = AiPlatformEnum.validatePlatform(apiKey.getPlatform());
        return modelFactory.getOrCreateTranscriptionModel(platform, apiKey.getApiKey(), apiKey.getUrl(), model);
    }

    @Override
    public TencentTtsApi getTencentTtsApi(AiApiKeyDO apiKey) {
        return modelFactory.getOrCreateTencentTtsApi(apiKey.getApiKey(), apiKey.getUrl());
    }

    @Override
    public OcrModel getOcrModel(Long id) {
        AiModelDO model = validateModel(id);
        AiApiKeyDO apiKey = apiKeyService.validateApiKey(model.getKeyId());
        return buildOcrModel(model, apiKey);
    }

    @Override
    public List<AiModelDO> getOcrModelList() {
        List<AiModelDO> models = modelMapper.selectListByStatusAndType(
                CommonStatusEnum.ENABLE.getStatus(), AiModelTypeEnum.OCR.getType(), null);
        Map<Long, AiApiKeyDO> apiKeys = convertMap(apiKeyService.getApiKeyList(), AiApiKeyDO::getId);
        return filterList(models, model -> {
            AiApiKeyDO apiKey = apiKeys.get(model.getKeyId());
            return apiKey != null && CommonStatusEnum.isEnable(apiKey.getStatus())
                    && ObjUtil.equal(model.getPlatform(), apiKey.getPlatform())
                    && OCR_PLATFORMS.stream().anyMatch(platform -> platform.getPlatform().equals(model.getPlatform()));
        });
    }

    private OcrModel buildOcrModel(AiModelDO model, AiApiKeyDO apiKey) {
        if (ObjUtil.notEqual(model.getType(), AiModelTypeEnum.OCR.getType())) {
            throw exception(MODEL_USE_TYPE_ERROR);
        }
        if (ObjUtil.notEqual(model.getPlatform(), apiKey.getPlatform())) {
            throw exception(OCR_MODEL_PLATFORM_MISMATCH, model.getPlatform(), apiKey.getPlatform());
        }
        AiPlatformEnum platform = AiPlatformEnum.validatePlatform(apiKey.getPlatform());
        if (!OCR_PLATFORMS.contains(platform)) {
            throw exception(OCR_MODEL_PLATFORM_NOT_SUPPORTED, platform.getPlatform());
        }
        OcrModel ocrModel;
        try {
            ocrModel = modelFactory.getOrCreateOcrModel(platform, apiKey.getApiKey(), apiKey.getUrl(), model.getModel());
        } catch (OcrException ex) {
            throw exception(OCR_CONFIG_INVALID, ex.getMessage());
        }
        model.setTemperature(null).setMaxTokens(null).setMaxContexts(null).setInputModalities(null)
                .setReasoningConfig(null);
        return ocrModel;
    }

    @Override
    public VectorStore getOrCreateVectorStore(Long id, Map<String, Class<?>> metadataFields) {
        // 获取模型 + 密钥
        AiModelDO model = validateModel(id);
        AiApiKeyDO apiKey = apiKeyService.validateApiKey(model.getKeyId());
        AiPlatformEnum platform = AiPlatformEnum.validatePlatform(apiKey.getPlatform());

        // 创建或获取 EmbeddingModel 对象
        EmbeddingModel embeddingModel = modelFactory.getOrCreateEmbeddingModel(
                platform, apiKey.getApiKey(), apiKey.getUrl(), model.getModel());

        // 创建或获取 VectorStore 对象
         return modelFactory.getOrCreateVectorStore(SimpleVectorStore.class, embeddingModel, metadataFields);
//         return modelFactory.getOrCreateVectorStore(QdrantVectorStore.class, embeddingModel, metadataFields);
//         return modelFactory.getOrCreateVectorStore(RedisVectorStore.class, embeddingModel, metadataFields);
//         return modelFactory.getOrCreateVectorStore(MilvusVectorStore.class, embeddingModel, metadataFields);
    }

    // TODO @lesan：是不是返回 Llm 对象会好点哈？
    @Override
    public void getLLmProvider4Tinyflow(Tinyflow tinyflow, Long modelId) {
        AiModelDO model = validateModel(modelId);
        AiApiKeyDO apiKey = apiKeyService.validateApiKey(model.getKeyId());
        AiPlatformEnum platform = AiPlatformEnum.validatePlatform(apiKey.getPlatform());
        switch (platform) {
            // TODO @lesan 考虑到未来不需要使用agents-flex 现在仅测试通义千问
            // TODO @lesan：【重要】是不是可以实现一个 SpringAiLlm，这样的话，内部全部用它就好了。只实现 chat 部分；这样，就把 flex 作为一个 agent 框架，内部调用，还是 spring ai 相关的。成本可能低一点？！
            case TONG_YI:
                QwenLlmConfig qwenLlmConfig = new QwenLlmConfig();
                qwenLlmConfig.setApiKey(apiKey.getApiKey());
                qwenLlmConfig.setModel(model.getModel());
                // TODO @lesan：这个有点奇怪。。。如果一个链式里，有多个模型，咋整呀。。。
                tinyflow.setLlmProvider(id -> new QwenLlm(qwenLlmConfig));
                break;
            case OLLAMA:
                OllamaLlmConfig ollamaLlmConfig = new OllamaLlmConfig();
                ollamaLlmConfig.setEndpoint(apiKey.getUrl());
                ollamaLlmConfig.setModel(model.getModel());
                tinyflow.setLlmProvider(id -> new OllamaLlm(ollamaLlmConfig));
                break;
        }
    }

}
