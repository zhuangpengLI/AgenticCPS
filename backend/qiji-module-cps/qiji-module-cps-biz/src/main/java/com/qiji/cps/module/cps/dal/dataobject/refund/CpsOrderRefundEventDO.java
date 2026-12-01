package com.qiji.cps.module.cps.dal.dataobject.refund;

import com.baomidou.mybatisplus.annotation.*;
import com.qiji.cps.framework.tenant.core.db.TenantBaseDO;
import lombok.*;
import java.time.LocalDateTime;

@TableName("cps_order_refund_event")
@Data @Builder @NoArgsConstructor @AllArgsConstructor @EqualsAndHashCode(callSuper=true)
public class CpsOrderRefundEventDO extends TenantBaseDO {
    @TableId private Long id;
    private String eventKey; private Long orderId; private String platformCode; private String vendorCode;
    private String platformOrderId; private String afterSaleId; private Long refundAmountCent;
    private Long refundCommissionCent; private String refundStatus; private LocalDateTime platformUpdateTime;
    private String processingStatus; private String failureReason;
    private String eventMode;
    private Long commissionBaseCent;
}
