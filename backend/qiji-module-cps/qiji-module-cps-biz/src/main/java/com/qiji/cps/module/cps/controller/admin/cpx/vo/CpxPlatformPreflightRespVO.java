package com.qiji.cps.module.cps.controller.admin.cpx.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * CPX 平台对接预检结果响应 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpxPlatformPreflightRespVO {

    private Boolean passed;
    private Integer readinessPercent;
    private String onboardingStage;
    private String onboardingStageLabel;
    private Integer blockingCount;
    private Integer warningCount;
    private Integer passedCount;
    private String checkedAt;
    private String summary;

    private String vendorCode;
    private String vendorName;
    private String vendorType;
    @Builder.Default
    private List<String> targetPlatformCodes = new ArrayList<>();

    private Integer eligibilityDoneCount;
    private Integer eligibilityTotalCount;
    private Integer materialDoneCount;
    private Integer materialTotalCount;
    private Boolean whitelistConfigured;
    private Boolean callbackConfigured;
    private Integer externalPendingCount;
    private Integer platformSidePendingCount;

    @Builder.Default
    private List<String> missingItems = new ArrayList<>();

    @Builder.Default
    private List<CheckItem> items = new ArrayList<>();

    /**
     * 本系统「平台配置中心」侧各目标下游平台的实时配置就绪状态（只读脱敏）
     */
    @Builder.Default
    private List<CpxPlatformRuntimeEntryVO> platformConfigStatuses = new ArrayList<>();

    /**
     * 平台侧配置检查项（带直达平台配置中心配置入口）
     */
    @Builder.Default
    private List<CheckItem> platformSideItems = new ArrayList<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CheckItem {
        private String code;
        private String category;
        /**
         * 配置归属方：EXTERNAL_VENDOR / EXTERNAL_ALLIANCE / PLATFORM_INTEGRATION / PLATFORM_ONBOARDING
         */
        private String configScope;
        /**
         * 对应前端向导步骤索引：0供应商与平台 / 1资格检查 / 2材料准备 / 3白名单与回调 / 4预检启用
         */
        private Integer stepIndex;
        private String title;
        /**
         * PASS / WARN / BLOCK
         */
        private String level;
        private String message;
        private String actionLabel;
        /**
         * WIZARD_STEP / PLATFORM_CONFIG_ROUTE / EXTERNAL_LINK
         */
        private String actionType;
        private String actionRoute;
        private String actionPlatformCode;
        private String actionVendorCode;
        private String actionStep;
    }
}
