package com.qiji.cps.module.cps.dal.dataobject.order;

import com.baomidou.mybatisplus.annotation.*;
import com.qiji.cps.framework.tenant.core.db.TenantBaseDO;
import lombok.*;
import java.time.LocalDateTime;

@TableName("cps_order_sync_policy")
@Data @Builder @NoArgsConstructor @AllArgsConstructor @EqualsAndHashCode(callSuper = true)
public class CpsOrderSyncPolicyDO extends TenantBaseDO {
    @TableId private Long id;
    private String platformCode; private String vendorCode; private Integer orderScene;
    private Boolean enabled; private Integer queryType; private Integer intervalSeconds;
    private Integer lookbackDays; private Integer overlapMinutes; private Integer safetyDelaySeconds;
    private Integer windowMinutes; private Integer pageSize; private Integer maxPages;
    private Integer maxConcurrency; private Integer rateLimitPerMinute; private Integer maxRetryCount;
    private Integer reconcileDays; private Integer reconcileIntervalHours;
    private Integer requestTimeoutSeconds;
    private LocalDateTime plannedThrough; private LocalDateTime nextRunTime;
    private LocalDateTime nextReconcileTime; private LocalDateTime nextRequestTime;
}
