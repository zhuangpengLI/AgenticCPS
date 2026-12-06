package com.qiji.cps.module.cps.controller.admin.cpx.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * CPX 平台对接向导结构化配置（序列化存储在 cpx_platform_profile.extra_config.onboardingGuide 中）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpxPlatformOnboardingGuideVO {

    public static final int CURRENT_SCHEMA_VERSION = 2;

    private Integer schemaVersion;
    private String templateCode;
    /**
     * 主接入 API 供应商编码：dataoke / haodanku / zhetaoke / dingdanxia / jutuike / miaoyouquan / shihuizhu / csj / official / custom
     */
    private String vendorCode;
    private String vendorName;
    /**
     * aggregator / official / custom
     */
    private String vendorType;
    /**
     * 该供应商本次计划开通/覆盖的下游平台编码列表（如 taobao, jd, pdd, douyin, meituan, eleme）
     */
    @Builder.Default
    private List<String> targetPlatformCodes = new ArrayList<>();

    @Builder.Default
    private List<EligibilityItem> eligibilityItems = new ArrayList<>();

    @Builder.Default
    private List<MaterialItem> materialItems = new ArrayList<>();

    @Builder.Default
    private WhitelistConfig whitelistConfig = new WhitelistConfig();

    private LastPreflightSummary lastPreflight;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EligibilityItem {
        private String key;
        private String title;
        private String category;
        /**
         * 配置归属方：EXTERNAL_VENDOR / EXTERNAL_ALLIANCE / PLATFORM_INTEGRATION / PLATFORM_ONBOARDING
         */
        private String configScope;
        /**
         * 若该资格项仅针对特定下游平台（如 taobao / jd / pdd），标明对应平台编码；为空表示供应商通用项
         */
        private String platformCode;
        private String description;
        private String officialGuideUrl;
        private Boolean required;
        /**
         * PENDING / APPLYING / SATISFIED / NOT_APPLICABLE
         */
        private String status;
        private String remark;
        private Boolean custom;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MaterialItem {
        private String key;
        private String title;
        /**
         * 配置归属方：EXTERNAL_VENDOR / EXTERNAL_ALLIANCE / PLATFORM_INTEGRATION / PLATFORM_ONBOARDING
         */
        private String configScope;
        /**
         * 对应下游平台编码；为空表示供应商通用材料
         */
        private String platformCode;
        private String description;
        private String obtainPath;
        private Boolean required;
        private Boolean sensitive;
        /**
         * NOT_READY / READY / VERIFIED
         */
        private String status;
        private String referenceHint;
        private String remark;
        private Boolean custom;
        /**
         * 当需在本系统平台侧配置时，指向站内配置路由与步骤（vendor / adzone / rebate / review）
         */
        private String configEntryRoute;
        private String configEntryStep;
        private String configEntryLabel;
        private String fieldKey;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WhitelistConfig {
        /**
         * 需在第三方平台后台加白的我方服务端出口 IP / CIDR 列表
         */
        @Builder.Default
        private List<String> serverOutboundIps = new ArrayList<>();
        /**
         * 允许向我方发起回调的第三方平台来源 IP / CIDR 白名单
         */
        @Builder.Default
        private List<String> platformCallbackIps = new ArrayList<>();
        /**
         * OAuth / 授权回调域名白名单
         */
        @Builder.Default
        private List<String> oauthRedirectDomains = new ArrayList<>();
        /**
         * 安全域名 / Referer 白名单
         */
        @Builder.Default
        private List<String> safeDomains = new ArrayList<>();
        /**
         * 回调验签算法：HMAC_SHA256 / MD5 / RSA2 / SHA1 / NONE
         */
        private String callbackSignAlgorithm;
        /**
         * 回调签名请求头或参数说明
         */
        private String callbackSignHeader;
        /**
         * 是否已在第三方平台后台提交并确认白名单配置
         */
        private Boolean whitelistConfirmed;
        private String remark;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LastPreflightSummary {
        private String checkedAt;
        private Boolean passed;
        private Integer readinessPercent;
        private Integer blockingCount;
        private Integer warningCount;
        private String summary;
    }
}
