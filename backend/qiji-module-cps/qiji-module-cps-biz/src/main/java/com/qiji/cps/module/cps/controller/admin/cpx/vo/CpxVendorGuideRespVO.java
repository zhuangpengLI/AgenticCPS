package com.qiji.cps.module.cps.controller.admin.cpx.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 按 API 供应商维度组织的平台接入引导模板响应 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpxVendorGuideRespVO {

    private String vendorCode;
    private String vendorName;
    /**
     * aggregator / official / custom
     */
    private String vendorType;
    private String category;
    private String tagline;
    /**
     * 推荐接入场景标签（如：全电商快速起量（首选）、本地生活高转化等）
     */
    private String recommendedScene;
    /**
     * 预计外部准备耗时（如：约 15-30 分钟）
     */
    private String estimatedTime;
    /**
     * 常见审核驳回/联调避坑提示
     */
    @Builder.Default
    private List<String> pitfallTips = new ArrayList<>();
    /**
     * 推荐默认勾选的主力下游平台编码列表
     */
    @Builder.Default
    private List<String> defaultSelectedPlatforms = new ArrayList<>();
    /**
     * 能力开关：是否需要向供应商提交我方固定出口 IP 白名单
     */
    private Boolean requiresOutboundIpWhitelist;
    /**
     * 能力开关：是否必须配置事件/订单回调地址（纯主动拉取聚合商为 false）
     */
    private Boolean requiresCallback;
    /**
     * 能力开关：是否需要配置 OAuth 授权回调域名
     */
    private Boolean requiresOauthDomain;
    /**
     * 能力开关：是否需要离线对账/任务导入模板
     */
    private Boolean requiresImportTemplate;
    /**
     * 账号/媒体备案/权限申请现成文案模板（一键复制）
     */
    @Builder.Default
    private List<CopyTemplate> applicationCopyTemplates = new ArrayList<>();
    /**
     * 下游平台 PID / 推广位申请、备案与测试指引
     */
    @Builder.Default
    private List<PidGuide> pidGuides = new ArrayList<>();
    /**
     * 需前往「平台配置中心」录入的凭证字段速查与格式示例
     */
    @Builder.Default
    private List<CredentialFieldGuide> credentialFieldGuides = new ArrayList<>();
    /**
     * 已预填我方出口 IP / 回调地址的白名单提交模板（一键复制给供应商）
     */
    private String whitelistSubmitTemplate;
    /**
     * 当系统未配置出口 IP 时，一键复制给运维的固定公网出口 IP 申请模板
     */
    private String opsIpRequestTemplate;
    private String recommendedMethods;
    private String defaultApiBaseUrl;
    private String recommendedCallbackPath;
    private String defaultImportTemplate;
    private String officialPortalName;
    private String officialPortalUrl;
    private String whitelistGuide;
    private String defaultSignAlgorithm;
    private String defaultSignHeader;
    @Builder.Default
    private List<String> systemOutboundIps = new ArrayList<>();
    private String systemCallbackBaseUrl;
    @Builder.Default
    private List<String> capabilities = new ArrayList<>();
    @Builder.Default
    private List<SupportedPlatform> supportedPlatforms = new ArrayList<>();
    @Builder.Default
    private List<CpxPlatformOnboardingGuideVO.EligibilityItem> eligibilityItems = new ArrayList<>();
    @Builder.Default
    private List<CpxPlatformOnboardingGuideVO.MaterialItem> materialItems = new ArrayList<>();

    /**
     * 若当前租户已为该供应商建档，关联返回档案概要
     */
    private Long existingProfileId;
    private Integer existingReadinessPercent;
    private String existingOnboardingStage;
    private String existingOnboardingStageLabel;
    private Integer existingStatus;
    private Integer externalPendingCount;
    private Integer platformSidePendingCount;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SupportedPlatform {
        private String platformCode;
        private String platformName;
        @Builder.Default
        private List<String> capabilities = new ArrayList<>();
        @Builder.Default
        private List<ConfigFieldMeta> configFields = new ArrayList<>();
        private CpxPlatformRuntimeEntryVO runtimeStatus;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ConfigFieldMeta {
        private String name;
        private String label;
        private Boolean required;
        private Boolean sensitive;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CopyTemplate {
        private String key;
        private String title;
        private String scene;
        private String platformCode;
        private String content;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PidGuide {
        private String platformCode;
        private String platformName;
        private String obtainPath;
        private String formatExample;
        private String filingRequirement;
        private String testHint;
        private String officialPortalUrl;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CredentialFieldGuide {
        private String fieldName;
        private String label;
        private String obtainPath;
        private String exampleValue;
        private Boolean required;
        private Boolean sensitive;
        private String note;
    }
}
