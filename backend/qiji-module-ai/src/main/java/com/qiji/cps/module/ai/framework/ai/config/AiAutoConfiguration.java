package com.qiji.cps.module.ai.framework.ai.config;

import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.qiji.cps.module.ai.framework.ai.core.model.AiModelFactory;
import com.qiji.cps.module.ai.framework.ai.core.model.AiModelFactoryImpl;
import com.qiji.cps.module.ai.framework.ai.core.model.OpenAiCompatibleClientFactory;
import com.qiji.cps.module.ai.framework.ai.core.model.baichuan.BaiChuanChatModel;
import com.qiji.cps.module.ai.framework.ai.core.model.doubao.DouBaoChatModel;
import com.qiji.cps.module.ai.framework.ai.core.model.gemini.GeminiChatModel;
import com.qiji.cps.module.ai.framework.ai.core.model.grok.GrokChatModel;
import com.qiji.cps.module.ai.framework.ai.core.model.hunyuan.HunYuanChatModel;
import com.qiji.cps.module.ai.framework.ai.core.model.midjourney.api.MidjourneyApi;
import com.qiji.cps.module.ai.framework.ai.core.model.mimo.MiMoChatModel;
import com.qiji.cps.module.ai.framework.ai.core.model.minimax.MiniMaxChatModel;
import com.qiji.cps.module.ai.framework.ai.core.model.moonshot.MoonshotChatModel;
import com.qiji.cps.module.ai.framework.ai.core.model.siliconflow.SiliconFlowApiConstants;
import com.qiji.cps.module.ai.framework.ai.core.model.siliconflow.SiliconFlowChatModel;
import com.qiji.cps.module.ai.framework.ai.core.model.stepfun.StepFunChatModel;
import com.qiji.cps.module.ai.framework.ai.core.model.suno.api.SunoApi;
import com.qiji.cps.module.ai.framework.ai.core.model.tongyi.TongYiChatModel;
import com.qiji.cps.module.ai.framework.ai.core.model.xinghuo.XingHuoChatModel;
import com.qiji.cps.module.ai.framework.ai.core.model.yiyan.YiYanChatModel;
import com.qiji.cps.module.ai.framework.ai.core.model.zhipu.ZhiPuChatModel;
import com.qiji.cps.module.ai.framework.ai.core.reasoning.AiRequestBodyPatcher;
import com.qiji.cps.module.ai.framework.ai.core.webserch.AiWebSearchClient;
import com.qiji.cps.module.ai.framework.ai.core.webserch.baidu.AiBaiduWebSearchClient;
import com.qiji.cps.module.ai.framework.ai.core.webserch.bocha.AiBoChaWebSearchClient;
import com.qiji.cps.module.ai.framework.ai.core.webserch.deepseek.AiDeepSeekWebSearchClient;
import com.qiji.cps.module.ai.tool.method.PersonService;
import com.alibaba.cloud.ai.dashscope.api.DashScopeApi;
import com.alibaba.cloud.ai.dashscope.api.DashScopeImageApi;
import com.alibaba.cloud.ai.dashscope.embedding.text.DashScopeEmbeddingModel;
import com.alibaba.cloud.ai.dashscope.embedding.text.DashScopeEmbeddingOptions;
import com.alibaba.cloud.ai.dashscope.image.DashScopeImageModel;
import com.alibaba.cloud.ai.dashscope.image.DashScopeImageOptions;
import com.openai.client.OpenAIClient;
import io.micrometer.observation.ObservationRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.deepseek.DeepSeekChatModel;
import org.springframework.ai.deepseek.DeepSeekChatOptions;
import org.springframework.ai.deepseek.api.DeepSeekApi;
import org.springframework.ai.document.MetadataMode;
import org.springframework.ai.embedding.BatchingStrategy;
import org.springframework.ai.embedding.TokenCountBatchingStrategy;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.retry.RetryUtils;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tokenizer.JTokkitTokenCountEstimator;
import org.springframework.ai.tokenizer.TokenCountEstimator;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.vectorstore.milvus.autoconfigure.MilvusServiceClientProperties;
import org.springframework.ai.vectorstore.milvus.autoconfigure.MilvusVectorStoreProperties;
import org.springframework.ai.vectorstore.qdrant.autoconfigure.QdrantVectorStoreProperties;
import org.springframework.ai.vectorstore.redis.autoconfigure.RedisVectorStoreProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.support.RetryTemplate;

import java.util.List;
import java.util.Optional;

/**
 * AgenticCPS AI 自动配置
 *
 * @author fansili
 */
@Configuration
@EnableConfigurationProperties({ QijiAiProperties.class,
        QdrantVectorStoreProperties.class, // 解析 Qdrant 配置
        RedisVectorStoreProperties.class, // 解析 Redis 配置
        MilvusVectorStoreProperties.class, MilvusServiceClientProperties.class // 解析 Milvus 配置
})
@Slf4j
public class AiAutoConfiguration {

    @Bean
    public AiModelFactory aiModelFactory() {
        return new AiModelFactoryImpl();
    }

    @Bean
    @ConditionalOnMissingBean
    public ObservationRegistry observationRegistry() {
        // 特殊：兜底有 ObservationRegistry Bean，避免相关的 ChatModel 创建报错。相关 issue：https://t.zsxq.com/CuPu4
        return ObservationRegistry.NOOP;
    }

    /**
     * QianFan 1.0.0 still depends on Spring Retry while Spring AI 2.x uses its
     * own retry abstraction. Keep the legacy bean isolated and replaceable so
     * both generations of model starters can coexist.
     */
    @Bean
    @ConditionalOnMissingBean(RetryTemplate.class)
    public RetryTemplate qianFanRetryTemplate() {
        return RetryTemplate.builder().maxAttempts(3).fixedBackoff(1000).build();
    }

    // ========== 通义千问 / DashScope 相关 ==========

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(value = "spring.ai.dashscope.api-key")
    public TongYiChatModel tongYiChatModel(@Value("${spring.ai.dashscope.api-key}") String apiKey) {
        return buildTongYiChatModel(apiKey);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(value = "spring.ai.dashscope.api-key")
    public DashScopeImageModel dashScopeImageModel(@Value("${spring.ai.dashscope.api-key}") String apiKey,
                                                   ObservationRegistry observationRegistry) {
        return buildTongYiImagesModel(apiKey, observationRegistry);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(value = "spring.ai.dashscope.api-key")
    public DashScopeEmbeddingModel dashScopeEmbeddingModel(@Value("${spring.ai.dashscope.api-key}") String apiKey,
                                                           ObservationRegistry observationRegistry) {
        return buildTongYiEmbeddingModel(apiKey, null, observationRegistry);
    }

    /**
     * 创建通义千问的 ChatModel
     *
     * 特殊：spring-ai-alibaba-dashscope 2.0.0-M1.1 的 DashScopeChatModel 与 Spring AI 2.0.x 二进制不兼容，
     * 对话改走百炼的 OpenAI 兼容接口，参见 {@link TongYiChatModel}；图片、向量仍使用 DashScope 原生客户端
     */
    public static TongYiChatModel buildTongYiChatModel(String apiKey) {
        OpenAiChatModel openAiChatModel = OpenAiChatModel.builder()
                .options(OpenAiChatOptions.builder()
                        .baseUrl(TongYiChatModel.BASE_URL)
                        .apiKey(apiKey)
                        .model(TongYiChatModel.MODEL_DEFAULT)
                        .temperature(0.7)
                        .build())
                .build();
        return new TongYiChatModel(openAiChatModel);
    }

    public static DashScopeImageModel buildTongYiImagesModel(String apiKey) {
        return buildTongYiImagesModel(apiKey, getObservationRegistry());
    }

    private static DashScopeImageModel buildTongYiImagesModel(String apiKey, ObservationRegistry observationRegistry) {
        DashScopeImageApi dashScopeImageApi = DashScopeImageApi.builder().apiKey(apiKey).build();
        DashScopeImageOptions options = DashScopeImageOptions.builder()
                .model(DashScopeImageApi.DEFAULT_IMAGE_MODEL)
                .build();
        return new DashScopeImageModel(dashScopeImageApi, options, RetryUtils.DEFAULT_RETRY_TEMPLATE,
                observationRegistry);
    }

    public static DashScopeEmbeddingModel buildTongYiEmbeddingModel(String apiKey, String model) {
        return buildTongYiEmbeddingModel(apiKey, model, getObservationRegistry());
    }

    private static DashScopeEmbeddingModel buildTongYiEmbeddingModel(String apiKey, String model,
                                                                     ObservationRegistry observationRegistry) {
        DashScopeApi dashScopeApi = DashScopeApi.builder().apiKey(apiKey).build();
        DashScopeEmbeddingOptions options = DashScopeEmbeddingOptions.builder()
                .model(StrUtil.blankToDefault(model, DashScopeApi.DEFAULT_EMBEDDING_MODEL))
                .build();
        return new DashScopeEmbeddingModel(dashScopeApi, MetadataMode.EMBED, options, RetryUtils.DEFAULT_RETRY_TEMPLATE,
                observationRegistry);
    }

    // ========== 各种 AI Client 创建 ==========

    @Bean
    @ConditionalOnProperty(value = "qiji.ai.gemini.enable", havingValue = "true")
    @ConditionalOnExpression("T(org.springframework.util.StringUtils).hasText(@environment.getProperty('qiji.ai.gemini.api-key'))")
    public GeminiChatModel geminiChatModel(QijiAiProperties qijiAiProperties) {
        QijiAiProperties.Gemini properties = qijiAiProperties.getGemini();
        return buildGeminiChatClient(properties);
    }

    public GeminiChatModel buildGeminiChatClient(QijiAiProperties.Gemini properties) {
        if (StrUtil.isEmpty(properties.getModel())) {
            properties.setModel(GeminiChatModel.MODEL_DEFAULT);
        }
        OpenAiChatModel openAiChatModel = OpenAiChatModel.builder()
                .openAiClient(openAiClient(GeminiChatModel.BASE_URL, properties.getApiKey(), GeminiChatModel.COMPLETE_PATH))
                .options(OpenAiChatOptions.builder()
                        .model(properties.getModel())
                        .temperature(properties.getTemperature())
                        .maxTokens(properties.getMaxTokens())
                        .topP(properties.getTopP())
                        .build())
                .build();
        return new GeminiChatModel(openAiChatModel);
    }

    @Bean
    @ConditionalOnProperty(value = "qiji.ai.doubao.enable", havingValue = "true")
    @ConditionalOnExpression("T(org.springframework.util.StringUtils).hasText(@environment.getProperty('qiji.ai.doubao.api-key'))")
    public DouBaoChatModel douBaoChatClient(QijiAiProperties qijiAiProperties) {
        QijiAiProperties.DouBao properties = qijiAiProperties.getDoubao();
        return buildDouBaoChatClient(properties);
    }

    public DouBaoChatModel buildDouBaoChatClient(QijiAiProperties.DouBao properties) {
        return buildDouBaoChatClient(properties, null);
    }

    public DouBaoChatModel buildDouBaoChatClient(QijiAiProperties.DouBao properties, AiRequestBodyPatcher patcher) {
        if (StrUtil.isEmpty(properties.getModel())) {
            properties.setModel(DouBaoChatModel.MODEL_DEFAULT);
        }
        DeepSeekChatModel openAiChatModel = DeepSeekChatModel.builder()
                .deepSeekApi(AiRequestBodyPatcher.configure(DeepSeekApi.builder()
                        .baseUrl(DouBaoChatModel.BASE_URL)
                        .completionsPath(DouBaoChatModel.COMPLETE_PATH)
                        .apiKey(properties.getApiKey()), patcher)
                        .build())
                .options(DeepSeekChatOptions.builder()
                        .model(properties.getModel())
                        .temperature(properties.getTemperature())
                        .maxTokens(properties.getMaxTokens())
                        .topP(properties.getTopP())
                        .build())
                .build();
        return new DouBaoChatModel(openAiChatModel);
    }

    @Bean
    @ConditionalOnProperty(value = "qiji.ai.siliconflow.enable", havingValue = "true")
    @ConditionalOnExpression("T(org.springframework.util.StringUtils).hasText(@environment.getProperty('qiji.ai.siliconflow.api-key'))")
    public SiliconFlowChatModel siliconFlowChatClient(QijiAiProperties qijiAiProperties) {
        QijiAiProperties.SiliconFlow properties = qijiAiProperties.getSiliconflow();
        return buildSiliconFlowChatClient(properties);
    }

    public SiliconFlowChatModel buildSiliconFlowChatClient(QijiAiProperties.SiliconFlow properties) {
        return buildSiliconFlowChatClient(properties, null);
    }

    public SiliconFlowChatModel buildSiliconFlowChatClient(QijiAiProperties.SiliconFlow properties,
                                                           AiRequestBodyPatcher patcher) {
        if (StrUtil.isEmpty(properties.getModel())) {
            properties.setModel(SiliconFlowApiConstants.MODEL_DEFAULT);
        }
        DeepSeekChatModel openAiChatModel = DeepSeekChatModel.builder()
                .deepSeekApi(AiRequestBodyPatcher.configure(DeepSeekApi.builder()
                        .baseUrl(SiliconFlowApiConstants.DEFAULT_BASE_URL)
                        .apiKey(properties.getApiKey()), patcher)
                        .build())
                .options(DeepSeekChatOptions.builder()
                        .model(properties.getModel())
                        .temperature(properties.getTemperature())
                        .maxTokens(properties.getMaxTokens())
                        .topP(properties.getTopP())
                        .build())
                .build();
        return new SiliconFlowChatModel(openAiChatModel);
    }

    @Bean
    @ConditionalOnProperty(value = "qiji.ai.hunyuan.enable", havingValue = "true")
    @ConditionalOnExpression("T(org.springframework.util.StringUtils).hasText(@environment.getProperty('qiji.ai.hunyuan.api-key'))")
    public HunYuanChatModel hunYuanChatClient(QijiAiProperties qijiAiProperties) {
        QijiAiProperties.HunYuan properties = qijiAiProperties.getHunyuan();
        return buildHunYuanChatClient(properties);
    }

    public HunYuanChatModel buildHunYuanChatClient(QijiAiProperties.HunYuan properties) {
        return buildHunYuanChatClient(properties, null);
    }

    public HunYuanChatModel buildHunYuanChatClient(QijiAiProperties.HunYuan properties, AiRequestBodyPatcher patcher) {
        if (StrUtil.isEmpty(properties.getModel())) {
            properties.setModel(HunYuanChatModel.MODEL_DEFAULT);
        }
        if (StrUtil.isEmpty(properties.getBaseUrl())) {
            properties.setBaseUrl(HunYuanChatModel.BASE_URL);
        }
        // 创建 DeepSeekChatModel、HunYuanChatModel 对象
        DeepSeekChatModel openAiChatModel = DeepSeekChatModel.builder()
                .deepSeekApi(AiRequestBodyPatcher.configure(DeepSeekApi.builder()
                        .baseUrl(properties.getBaseUrl())
                        .completionsPath(HunYuanChatModel.COMPLETE_PATH)
                        .apiKey(properties.getApiKey()), patcher)
                        .build())
                .options(DeepSeekChatOptions.builder()
                        .model(properties.getModel())
                        .temperature(properties.getTemperature())
                        .maxTokens(properties.getMaxTokens())
                        .topP(properties.getTopP())
                        .build())
                .build();
        return new HunYuanChatModel(openAiChatModel);
    }

    @Bean
    @ConditionalOnProperty(value = "qiji.ai.xinghuo.enable", havingValue = "true")
    public XingHuoChatModel xingHuoChatClient(QijiAiProperties qijiAiProperties) {
        QijiAiProperties.XingHuo properties = qijiAiProperties.getXinghuo();
        return buildXingHuoChatClient(properties);
    }

    public XingHuoChatModel buildXingHuoChatClient(QijiAiProperties.XingHuo properties) {
        return buildXingHuoChatClient(properties, null);
    }

    public XingHuoChatModel buildXingHuoChatClient(QijiAiProperties.XingHuo properties, AiRequestBodyPatcher patcher) {
        if (StrUtil.isEmpty(properties.getModel())) {
            properties.setModel(XingHuoChatModel.MODEL_DEFAULT);
        }
        return XingHuoChatModel.builder()
                .apiKey(properties.getApiKey())
                .patcher(patcher)
                .options(DeepSeekChatOptions.builder()
                        .model(properties.getModel())
                        .temperature(properties.getTemperature())
                        .maxTokens(properties.getMaxTokens())
                        .topP(properties.getTopP())
                        .build())
                .build();
    }

    @Bean
    @ConditionalOnProperty(value = "qiji.ai.baichuan.enable", havingValue = "true")
    @ConditionalOnExpression("T(org.springframework.util.StringUtils).hasText(@environment.getProperty('qiji.ai.baichuan.api-key'))")
    public BaiChuanChatModel baiChuanChatClient(QijiAiProperties qijiAiProperties) {
        QijiAiProperties.BaiChuan properties = qijiAiProperties.getBaichuan();
        return buildBaiChuanChatClient(properties);
    }

    public BaiChuanChatModel buildBaiChuanChatClient(QijiAiProperties.BaiChuan properties) {
        return buildBaiChuanChatClient(properties, null);
    }

    public BaiChuanChatModel buildBaiChuanChatClient(QijiAiProperties.BaiChuan properties, AiRequestBodyPatcher patcher) {
        if (StrUtil.isEmpty(properties.getModel())) {
            properties.setModel(BaiChuanChatModel.MODEL_DEFAULT);
        }
        DeepSeekChatModel deepSeekChatModel = DeepSeekChatModel.builder()
                .deepSeekApi(AiRequestBodyPatcher.configure(DeepSeekApi.builder()
                        .baseUrl(BaiChuanChatModel.BASE_URL)
                        .apiKey(properties.getApiKey())
                        .completionsPath(BaiChuanChatModel.COMPLETE_PATH), patcher)
                        .build())
                .options(DeepSeekChatOptions.builder()
                        .model(properties.getModel())
                        .temperature(properties.getTemperature())
                        .maxTokens(properties.getMaxTokens())
                        .topP(properties.getTopP())
                        .build())
                .build();
        return new BaiChuanChatModel(deepSeekChatModel);
    }

    @Bean
    @ConditionalOnProperty(value = "qiji.ai.yiyan.enable", havingValue = "true")
    public YiYanChatModel yiYanChatClient(QijiAiProperties qijiAiProperties) {
        QijiAiProperties.YiYan properties = qijiAiProperties.getYiyan();
        return buildYiYanChatClient(properties);
    }

    public YiYanChatModel buildYiYanChatClient(QijiAiProperties.YiYan properties) {
        return buildYiYanChatClient(properties, null);
    }

    public YiYanChatModel buildYiYanChatClient(QijiAiProperties.YiYan properties, AiRequestBodyPatcher patcher) {
        if (StrUtil.isEmpty(properties.getModel())) {
            properties.setModel(YiYanChatModel.MODEL_DEFAULT);
        }
        return new YiYanChatModel(buildDeepSeekCompatibleChatModel(
                StrUtil.blankToDefault(properties.getBaseUrl(), YiYanChatModel.BASE_URL),
                null, properties.getApiKey(), properties.getModel(), properties.getTemperature(),
                properties.getMaxTokens(), properties.getTopP(), patcher));
    }

    @Bean
    @ConditionalOnProperty(value = "qiji.ai.zhipu.enable", havingValue = "true")
    public ZhiPuChatModel zhiPuChatClient(QijiAiProperties qijiAiProperties) {
        QijiAiProperties.ZhiPu properties = qijiAiProperties.getZhipu();
        return buildZhiPuChatClient(properties);
    }

    public ZhiPuChatModel buildZhiPuChatClient(QijiAiProperties.ZhiPu properties) {
        return buildZhiPuChatClient(properties, null);
    }

    public ZhiPuChatModel buildZhiPuChatClient(QijiAiProperties.ZhiPu properties, AiRequestBodyPatcher patcher) {
        if (StrUtil.isEmpty(properties.getModel())) {
            properties.setModel(ZhiPuChatModel.MODEL_DEFAULT);
        }
        DeepSeekChatModel deepSeekChatModel = DeepSeekChatModel.builder()
                .deepSeekApi(AiRequestBodyPatcher.configure(DeepSeekApi.builder()
                        .baseUrl(StrUtil.blankToDefault(properties.getBaseUrl(), ZhiPuChatModel.BASE_URL))
                        .apiKey(properties.getApiKey()), patcher)
                        .build())
                .options(DeepSeekChatOptions.builder()
                        .model(properties.getModel())
                        .temperature(properties.getTemperature())
                        .maxTokens(properties.getMaxTokens())
                        .topP(properties.getTopP())
                        .build())
                .build();
        return new ZhiPuChatModel(deepSeekChatModel);
    }

    @Bean
    @ConditionalOnProperty(value = "qiji.ai.minimax.enable", havingValue = "true")
    public MiniMaxChatModel miniMaxChatClient(QijiAiProperties qijiAiProperties) {
        QijiAiProperties.MiniMax properties = qijiAiProperties.getMinimax();
        return buildMiniMaxChatClient(properties);
    }

    public MiniMaxChatModel buildMiniMaxChatClient(QijiAiProperties.MiniMax properties) {
        return buildMiniMaxChatClient(properties, null);
    }

    public MiniMaxChatModel buildMiniMaxChatClient(QijiAiProperties.MiniMax properties, AiRequestBodyPatcher patcher) {
        if (StrUtil.isEmpty(properties.getModel())) {
            properties.setModel(MiniMaxChatModel.MODEL_DEFAULT);
        }
        return new MiniMaxChatModel(buildDeepSeekCompatibleChatModel(
                StrUtil.blankToDefault(properties.getBaseUrl(), MiniMaxChatModel.BASE_URL),
                null, properties.getApiKey(), properties.getModel(), properties.getTemperature(),
                properties.getMaxTokens(), properties.getTopP(), patcher));
    }

    @Bean
    @ConditionalOnProperty(value = "qiji.ai.moonshot.enable", havingValue = "true")
    public MoonshotChatModel moonshotChatClient(QijiAiProperties qijiAiProperties) {
        QijiAiProperties.Moonshot properties = qijiAiProperties.getMoonshot();
        return buildMoonshotChatClient(properties);
    }

    public MoonshotChatModel buildMoonshotChatClient(QijiAiProperties.Moonshot properties) {
        return buildMoonshotChatClient(properties, null);
    }

    public MoonshotChatModel buildMoonshotChatClient(QijiAiProperties.Moonshot properties, AiRequestBodyPatcher patcher) {
        if (StrUtil.isEmpty(properties.getModel())) {
            properties.setModel(MoonshotChatModel.MODEL_DEFAULT);
        }
        return new MoonshotChatModel(buildDeepSeekCompatibleChatModel(
                StrUtil.blankToDefault(properties.getBaseUrl(), MoonshotChatModel.BASE_URL),
                MoonshotChatModel.COMPLETE_PATH, properties.getApiKey(), properties.getModel(),
                properties.getTemperature(), properties.getMaxTokens(), properties.getTopP(), patcher));
    }

    @Bean
    @ConditionalOnProperty(value = "qiji.ai.stepfun.enable", havingValue = "true")
    public StepFunChatModel stepFunChatClient(QijiAiProperties qijiAiProperties) {
        QijiAiProperties.StepFun properties = qijiAiProperties.getStepfun();
        return buildStepFunChatClient(properties);
    }

    public StepFunChatModel buildStepFunChatClient(QijiAiProperties.StepFun properties) {
        return buildStepFunChatClient(properties, null);
    }

    public StepFunChatModel buildStepFunChatClient(QijiAiProperties.StepFun properties, AiRequestBodyPatcher patcher) {
        if (StrUtil.isEmpty(properties.getModel())) {
            properties.setModel(StepFunChatModel.MODEL_DEFAULT);
        }
        return new StepFunChatModel(buildDeepSeekCompatibleChatModel(
                StrUtil.blankToDefault(properties.getBaseUrl(), StepFunChatModel.BASE_URL),
                StepFunChatModel.COMPLETE_PATH, properties.getApiKey(), properties.getModel(),
                properties.getTemperature(), properties.getMaxTokens(), properties.getTopP(), patcher));
    }

    @Bean
    @ConditionalOnProperty(value = "qiji.ai.mimo.enable", havingValue = "true")
    public MiMoChatModel miMoChatClient(QijiAiProperties qijiAiProperties) {
        QijiAiProperties.MiMo properties = qijiAiProperties.getMimo();
        return buildMiMoChatClient(properties);
    }

    public MiMoChatModel buildMiMoChatClient(QijiAiProperties.MiMo properties) {
        return buildMiMoChatClient(properties, null);
    }

    public MiMoChatModel buildMiMoChatClient(QijiAiProperties.MiMo properties, AiRequestBodyPatcher patcher) {
        if (StrUtil.isEmpty(properties.getModel())) {
            properties.setModel(MiMoChatModel.MODEL_DEFAULT);
        }
        return new MiMoChatModel(buildDeepSeekCompatibleChatModel(
                StrUtil.blankToDefault(properties.getBaseUrl(), MiMoChatModel.BASE_URL),
                MiMoChatModel.COMPLETE_PATH, properties.getApiKey(), properties.getModel(),
                properties.getTemperature(), properties.getMaxTokens(), properties.getTopP(), patcher));
    }

    private static DeepSeekChatModel buildDeepSeekCompatibleChatModel(String baseUrl, String completionsPath,
                                                                     String apiKey, String model,
                                                                     Double temperature, Integer maxTokens,
                                                                     Double topP, AiRequestBodyPatcher patcher) {
        DeepSeekApi.Builder apiBuilder = DeepSeekApi.builder()
                .baseUrl(baseUrl)
                .apiKey(apiKey);
        if (StrUtil.isNotEmpty(completionsPath)) {
            apiBuilder.completionsPath(completionsPath);
        }
        AiRequestBodyPatcher.configure(apiBuilder, patcher);
        return DeepSeekChatModel.builder()
                .deepSeekApi(apiBuilder.build())
                .options(DeepSeekChatOptions.builder()
                        .model(model)
                        .temperature(temperature)
                        .maxTokens(maxTokens)
                        .topP(topP)
                        .build())
                .build();
    }

    @Bean
    @ConditionalOnProperty(value = "qiji.ai.midjourney.enable", havingValue = "true")
    public MidjourneyApi midjourneyApi(QijiAiProperties qijiAiProperties) {
        QijiAiProperties.Midjourney config = qijiAiProperties.getMidjourney();
        return new MidjourneyApi(config.getBaseUrl(), config.getApiKey(), config.getNotifyUrl());
    }

    @Bean
    @ConditionalOnProperty(value = "qiji.ai.suno.enable", havingValue = "true")
    public SunoApi sunoApi(QijiAiProperties qijiAiProperties) {
        return new SunoApi(qijiAiProperties.getSuno().getBaseUrl());
    }

    @Bean
    @ConditionalOnProperty(value = "qiji.ai.grok.enable", havingValue = "true")
    public GrokChatModel grokChatClient(QijiAiProperties qijiAiProperties) {
        QijiAiProperties.Grok properties = qijiAiProperties.getGrok();
        return buildGrokChatClient(properties);
    }

    public GrokChatModel buildGrokChatClient(QijiAiProperties.Grok properties) {
        if (StrUtil.isEmpty(properties.getModel())) {
            properties.setModel(GrokChatModel.MODEL_DEFAULT);
        }
        OpenAiChatModel openAiChatModel = OpenAiChatModel.builder()
                .options(OpenAiChatOptions.builder()
                        .baseUrl(StrUtil.blankToDefault(properties.getBaseUrl(), GrokChatModel.BASE_URL))
                        .apiKey(properties.getApiKey())
                        .model(properties.getModel())
                        .temperature(properties.getTemperature())
                        .maxTokens(properties.getMaxTokens())
                        .topP(properties.getTopP())
                        .build())
                .build();
        return new GrokChatModel(openAiChatModel);
    }

    // ========== RAG 相关 ==========

    @Bean
    public TokenCountEstimator tokenCountEstimator() {
        return new JTokkitTokenCountEstimator();
    }

    @Bean
    public BatchingStrategy batchingStrategy() {
        return new TokenCountBatchingStrategy();
    }

    private static ObservationRegistry getObservationRegistry() {
        return SpringUtil.getBean(ObservationRegistry.class);
    }

    private static OpenAIClient openAiClient(String baseUrl, String apiKey, String completionPath) {
        String normalizedBaseUrl = baseUrl;
        if (completionPath != null && completionPath.endsWith("/chat/completions")) {
            String prefix = completionPath.substring(0, completionPath.length() - "/chat/completions".length());
            if (!prefix.isEmpty() && !baseUrl.endsWith(prefix)) {
                normalizedBaseUrl = baseUrl.replaceAll("/+$", "") + prefix;
            }
        }
        return OpenAiCompatibleClientFactory.create(normalizedBaseUrl, apiKey);
    }

    // ========== Web Search 相关 ==========

    @Bean
    @ConditionalOnProperty(value = "qiji.ai.web-search.enable", havingValue = "true")
    public AiWebSearchClient webSearchClient(QijiAiProperties qijiAiProperties) {
        QijiAiProperties.WebSearch properties = qijiAiProperties.getWebSearch();
        switch (properties.getPlatform()) {
            case BOCHA:
                return new AiBoChaWebSearchClient(properties.getApiKey());
            case BAIDU:
                return new AiBaiduWebSearchClient(properties.getApiKey());
            default:
                return new AiDeepSeekWebSearchClient(properties.getApiKey());
        }
    }

    // ========== MCP 相关 ==========

    /**
     * 参考自 <a href="https://docs.spring.io/spring-ai/reference/api/mcp/mcp-client-boot-starter-docs.html">MCP Server Boot Starter</>
     */
    @Bean
    @ConditionalOnProperty(value = "qiji.ai.mcp.demo-tools.enabled", havingValue = "true")
    public List<ToolCallback> toolCallbacks(PersonService personService) {
        return List.of(ToolCallbacks.from(personService));
    }

}
