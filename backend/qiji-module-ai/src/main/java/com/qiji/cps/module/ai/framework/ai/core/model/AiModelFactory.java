package com.qiji.cps.module.ai.framework.ai.core.model;

import com.qiji.cps.module.ai.enums.model.AiPlatformEnum;
import com.qiji.cps.module.ai.framework.ai.core.model.midjourney.api.MidjourneyApi;
import com.qiji.cps.module.ai.framework.ai.core.model.speech.AiSpeechModel;
import com.qiji.cps.module.ai.framework.ai.core.model.suno.api.SunoApi;
import com.qiji.cps.module.ai.framework.ai.core.model.tencent.api.TencentTtsApi;
import com.qiji.cps.module.ai.framework.ai.core.model.jev.TypeSafeJevClient;
import com.qiji.cps.module.ai.framework.ai.core.ocr.OcrModel;
import com.volcengine.ark.runtime.service.ArkService;
import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.image.ImageModel;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.Map;

/**
 * AI Model 模型工厂的接口类
 *
 * @author fansili
 */
public interface AiModelFactory {

    /**
     * 基于指定配置和思考参数，获得 ChatModel 对象
     *
     * 如果不存在，则进行创建。思考参数为 null、或平台不走 HTTP 层补丁时，按平台、API KEY、URL 缓存；
     * 否则参数通过 AiRequestBodyPatcher 绑定在客户端实例的 HTTP 层，缓存键追加参数的规范化哈希
     *
     * @param platform 平台
     * @param apiKey API KEY
     * @param url API URL
     * @param reasoningOptions 思考参数，可为 null
     * @return ChatModel 对象
     */
    ChatModel getOrCreateChatModel(AiPlatformEnum platform, String apiKey, String url, Map<String, Object> reasoningOptions);

    /**
     * 基于指定配置，获得 ChatModel 对象
     *
     * 如果不存在，则进行创建
     *
     * @param platform 平台
     * @param apiKey API KEY
     * @param url API URL
     * @return ChatModel 对象
     */
    default ChatModel getOrCreateChatModel(AiPlatformEnum platform, String apiKey, String url) {
        return getOrCreateChatModel(platform, apiKey, url, null);
    }

    /**
     * 基于默认配置，获得 ChatModel 对象
     *
     * 默认配置，指的是在 application.yaml 配置文件中的 spring.ai 相关的配置
     *
     * @param platform 平台
     * @return ChatModel 对象
     */
    ChatModel getDefaultChatModel(AiPlatformEnum platform);

    /**
     * 获得 TypeSafe Jev 结构化评估客户端。Jev 不是 Spring AI ChatModel。
     */
    TypeSafeJevClient getOrCreateJevClient(String apiKey, String url);

    /**
     * 基于默认配置，获得 ImageModel 对象
     *
     * 默认配置，指的是在 application.yaml 配置文件中的 spring.ai 相关的配置
     *
     * @param platform 平台
     * @return ImageModel 对象
     */
    ImageModel getDefaultImageModel(AiPlatformEnum platform);

    /**
     * 基于指定配置，获得 ImageModel 对象
     *
     * 如果不存在，则进行创建
     *
     * @param platform 平台
     * @param apiKey API KEY
     * @param url API URL
     * @return ImageModel 对象
     */
    ImageModel getOrCreateImageModel(AiPlatformEnum platform, String apiKey, String url, String model);

    default ImageModel getOrCreateImageModel(AiPlatformEnum platform, String apiKey, String url) {
        return getOrCreateImageModel(platform, apiKey, url, null);
    }

    /**
     * 基于指定配置，获得 MidjourneyApi 对象
     *
     * 如果不存在，则进行创建
     *
     * @param apiKey API KEY
     * @param url API URL
     * @return MidjourneyApi 对象
     */
    MidjourneyApi getOrCreateMidjourneyApi(String apiKey, String url);

    /**
     * 基于指定配置，获得 SunoApi 对象
     *
     * 如果不存在，则进行创建
     *
     * @param apiKey API KEY
     * @param url API URL
     * @return SunoApi 对象
     */
    SunoApi getOrCreateSunoApi(String apiKey, String url);

    /**
     * 基于指定配置，获得火山方舟 ArkService 对象（豆包 Seedream 绘图）
     *
     * @param apiKey API Key
     * @param url API URL，允许空
     * @return ArkService 对象
     */
    ArkService getOrCreateArkService(String apiKey, String url);

    /**
     * 基于指定配置，获得语音合成的 AiSpeechModel 对象
     *
     * @param platform 平台
     * @param apiKey API KEY
     * @param url API URL，允许空
     * @param model 模型标识
     * @return AiSpeechModel 对象
     */
    AiSpeechModel getOrCreateTextToSpeechModel(AiPlatformEnum platform, String apiKey, String url, String model);

    /**
     * 基于指定配置，获得语音识别的 TranscriptionModel 对象
     *
     * @param platform 平台
     * @param apiKey API KEY
     * @param url API URL，允许空
     * @param model 模型标识
     * @return TranscriptionModel 对象
     */
    TranscriptionModel getOrCreateTranscriptionModel(AiPlatformEnum platform, String apiKey, String url, String model);

    /**
     * 基于指定配置，获得腾讯云语音合成 TencentTtsApi 对象
     *
     * @param apiKey API KEY
     * @param url API URL
     * @return TencentTtsApi 对象
     */
    TencentTtsApi getOrCreateTencentTtsApi(String apiKey, String url);

    /**
     * 基于指定配置，获得文字识别的 OcrModel 对象
     *
     * @param platform 平台
     * @param apiKey API KEY
     * @param url API URL
     * @param model 模型标识
     * @return OcrModel 对象
     */
    OcrModel getOrCreateOcrModel(AiPlatformEnum platform, String apiKey, String url, String model);

    /**
     * 基于指定配置，获得 EmbeddingModel 对象
     *
     * 如果不存在，则进行创建
     *
     * @param platform 平台
     * @param apiKey   API KEY
     * @param url      API URL
     * @param model     模型
     * @return ChatModel 对象
     */
    EmbeddingModel getOrCreateEmbeddingModel(AiPlatformEnum platform, String apiKey, String url, String model);

    /**
     * 基于指定配置，获得 VectorStore 对象
     *
     * 如果不存在，则进行创建
     *
     * @param type           向量存储类型
     * @param embeddingModel 向量模型
     * @param metadataFields 元数据字段
     * @return VectorStore 对象
     */
    VectorStore getOrCreateVectorStore(Class<? extends VectorStore> type,
                                       EmbeddingModel embeddingModel,
                                       Map<String, Class<?>> metadataFields);

}
