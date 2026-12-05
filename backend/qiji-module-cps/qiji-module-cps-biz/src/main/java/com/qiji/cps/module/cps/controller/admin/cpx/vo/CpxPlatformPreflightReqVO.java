package com.qiji.cps.module.cps.controller.admin.cpx.vo;

import lombok.Data;

/**
 * CPX 平台对接预检请求 VO
 */
@Data
public class CpxPlatformPreflightReqVO {

    private Long id;
    private String platformCode;
    private String platformName;
    private String supportedMethods;
    private String apiBaseUrl;
    private String callbackUrl;
    private String importTemplate;
    private String healthStatus;
    private Integer status;
    private String extraConfig;
    private CpxPlatformOnboardingGuideVO onboardingGuide;
}
