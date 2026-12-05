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

    private Integer eligibilityDoneCount;
    private Integer eligibilityTotalCount;
    private Integer materialDoneCount;
    private Integer materialTotalCount;
    private Boolean whitelistConfigured;
    private Boolean callbackConfigured;

    @Builder.Default
    private List<String> missingItems = new ArrayList<>();

    @Builder.Default
    private List<CheckItem> items = new ArrayList<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CheckItem {
        private String code;
        private String category;
        /**
         * 对应前端向导步骤索引：0基础档案 / 1资格检查 / 2材料准备 / 3白名单与回调 / 4预检启用
         */
        private Integer stepIndex;
        private String title;
        /**
         * PASS / WARN / BLOCK
         */
        private String level;
        private String message;
        private String actionLabel;
    }
}
