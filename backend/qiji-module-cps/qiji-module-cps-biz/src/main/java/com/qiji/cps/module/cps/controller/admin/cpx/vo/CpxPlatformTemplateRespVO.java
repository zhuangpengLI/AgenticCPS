package com.qiji.cps.module.cps.controller.admin.cpx.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 平台对接预设模板响应 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpxPlatformTemplateRespVO {

    private String templateCode;
    private String platformCode;
    private String platformName;
    private String category;
    private String tagline;
    private String recommendedMethods;
    private String defaultApiBaseUrl;
    private String recommendedCallbackPath;
    private String defaultImportTemplate;
    private String officialPortalName;
    private String officialPortalUrl;
    private String whitelistGuide;
    private String defaultSignAlgorithm;
    private String defaultSignHeader;
    private List<String> systemOutboundIps;
    private String systemCallbackBaseUrl;

    @Builder.Default
    private List<CpxPlatformOnboardingGuideVO.EligibilityItem> eligibilityItems = new ArrayList<>();

    @Builder.Default
    private List<CpxPlatformOnboardingGuideVO.MaterialItem> materialItems = new ArrayList<>();
}
