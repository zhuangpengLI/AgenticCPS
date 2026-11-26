package com.qiji.cps.module.cps.controller.admin.order.vo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** Configuration only: no identity, lease, watermark, or execution state fields. */
@Data
public class CpsOrderSyncPolicyReqVO {
    @com.fasterxml.jackson.annotation.JsonAnySetter
    public void rejectUnknown(String name,Object ignored) {
        throw new IllegalArgumentException(java.util.Set.of("memberId","userId","tenantId","allowMutation").contains(name)
                ? "UNTRUSTED_IDENTITY" : "Unsupported synchronization policy field: "+name);
    }
    @NotBlank private String platformCode;
    @NotBlank private String vendorCode;
    private Boolean enabled;
    private Integer queryType; private Integer intervalSeconds; private Integer lookbackDays;
    private Integer overlapMinutes; private Integer safetyDelaySeconds; private Integer windowMinutes;
    private Integer pageSize; private Integer maxPages; private Integer rateLimitPerMinute;
    private Integer maxRetryCount; private Integer reconcileDays; private Integer reconcileIntervalHours;
    private Integer requestTimeoutSeconds;
}
