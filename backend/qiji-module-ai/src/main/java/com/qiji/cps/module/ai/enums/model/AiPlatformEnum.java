package com.qiji.cps.module.ai.enums.model;

import com.qiji.cps.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * AI 模型平台
 *
 * @author fansili
 */
@Getter
@AllArgsConstructor
public enum AiPlatformEnum implements ArrayValuable<String> {

    // ========== 国内平台 ==========

    TONG_YI("TongYi", "通义千问"), // 阿里
    YI_YAN("YiYan", "文心一言"), // 百度
    DEEP_SEEK("DeepSeek", "DeepSeek"), // DeepSeek
    ZHI_PU("ZhiPu", "智谱"), // 智谱 AI
    XING_HUO("XingHuo", "星火"), // 讯飞
    DOU_BAO("DouBao", "豆包"), // 字节
    HUN_YUAN("HunYuan", "混元"), // 腾讯
    SILICON_FLOW("SiliconFlow", "硅基流动"), // 硅基流动
    MINI_MAX("MiniMax", "MiniMax"), // 稀宇科技
    MOONSHOT("Moonshot", "月之暗面"), // KIMI
    BAI_CHUAN("BaiChuan", "百川智能"), // 百川智能
    STEP_FUN("StepFun", "阶跃星辰"), // 阶跃星辰
    MI_MO("MiMo", "小米 MiMo"), // 小米
    KLING("Kling", "可灵"), // 快手：可灵视频
    // ========== 国外平台 ==========

    OPENAI("OpenAI", "OpenAI"), // OpenAI 官方
    AZURE_OPENAI("AzureOpenAI", "AzureOpenAI"), // OpenAI 微软
    ANTHROPIC("Anthropic", "Anthropic"), // Anthropic Claude
    GEMINI("Gemini", "Gemini"), // 谷歌 Gemini
    OLLAMA("Ollama", "Ollama"),

    STABLE_DIFFUSION("StableDiffusion", "StableDiffusion"), // Stability AI
    MIDJOURNEY("Midjourney", "Midjourney"), // Midjourney
    SUNO("Suno", "Suno"), // Suno AI
    GROK("Grok","Grok"), // Grok
    JEV("Jev", "TypeSafe AI Jev"), // TypeSafe AI 结构化评估模型

    ;

    /**
     * 平台
     */
    private final String platform;
    /**
     * 平台名
     */
    private final String name;

    public static final String[] ARRAYS = Arrays.stream(values()).map(AiPlatformEnum::getPlatform).toArray(String[]::new);

    public static AiPlatformEnum validatePlatform(String platform) {
        if (platform == null) {
            throw new IllegalArgumentException("平台不能为空");
        }
        for (AiPlatformEnum platformEnum : AiPlatformEnum.values()) {
            if (platformEnum.getPlatform().equalsIgnoreCase(platform)
                    || platformEnum.name().equalsIgnoreCase(platform)) {
                return platformEnum;
            }
        }
        // Aliases for upstream compatibility
        if ("ALIBABA".equalsIgnoreCase(platform)) return TONG_YI;
        if ("BAIDU".equalsIgnoreCase(platform)) return YI_YAN;
        if ("BYTEDANCE".equalsIgnoreCase(platform)) return DOU_BAO;
        if ("TENCENT".equalsIgnoreCase(platform)) return HUN_YUAN;
        if ("SILICONFLOW".equalsIgnoreCase(platform)) return SILICON_FLOW;
        if ("IFLYTEK".equalsIgnoreCase(platform)) return XING_HUO;
        if ("BAICHUAN".equalsIgnoreCase(platform)) return BAI_CHUAN;
        if ("STEPFUN".equalsIgnoreCase(platform)) return STEP_FUN;
        if ("XIAOMI".equalsIgnoreCase(platform)) return MI_MO;
        if ("AZURE".equalsIgnoreCase(platform)) return AZURE_OPENAI;
        if ("STABILITYAI".equalsIgnoreCase(platform)) return STABLE_DIFFUSION;
        throw new IllegalArgumentException("非法平台： " + platform);
    }

    @Override
    public String[] array() {
        return ARRAYS;
    }

}
