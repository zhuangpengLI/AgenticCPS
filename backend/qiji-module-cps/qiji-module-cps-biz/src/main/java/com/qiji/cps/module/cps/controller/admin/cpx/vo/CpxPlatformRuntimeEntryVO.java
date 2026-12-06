package com.qiji.cps.module.cps.controller.admin.cpx.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 脱敏后的平台配置中心运行状态摘要（只读，严禁包含明文密钥）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpxPlatformRuntimeEntryVO {

    private String platformCode;
    private String platformName;
    private String vendorCode;
    private Boolean vendorRegisteredInPlatform;
    private Boolean credentialsConfigured;
    @Builder.Default
    private List<String> missingCredentialFields = new ArrayList<>();
    private Boolean adzoneConfigured;
    private Boolean rebateConfigured;
    /**
     * CONNECTED / FAILED / UNTESTED
     */
    private String connectionStatus;
    private Boolean runtimeEnabled;
    private Integer completionPercent;
    /**
     * 站内平台配置中心直达路径
     */
    private String onboardingRoute;
}
