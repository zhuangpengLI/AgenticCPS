package com.qiji.cps.module.cps.controller.admin.cpx.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * CPX 平台对接档案响应 VO（完全兼容原 CpxPlatformProfileDO 字段，并补充接入引导进度摘要）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpxPlatformProfileRespVO {

    private Long id;
    private String platformCode;
    private String platformName;
    private String platformLogo;
    private String supportedMethods;
    private String apiBaseUrl;
    private String callbackUrl;
    private String importTemplate;
    private String healthStatus;
    private Integer status;
    private String remark;
    private String extraConfig;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    private CpxPlatformOnboardingGuideVO onboardingGuide;
    private String onboardingStage;
    private String onboardingStageLabel;
    private Integer readinessPercent;
    private Integer blockingCount;
    private Integer warningCount;
    private Integer eligibilityDoneCount;
    private Integer eligibilityTotalCount;
    private Integer materialDoneCount;
    private Integer materialTotalCount;
    private Boolean whitelistConfigured;
    private Boolean callbackConfigured;
    private Boolean preflightPassed;

    @Builder.Default
    private List<String> missingItems = new ArrayList<>();
}
