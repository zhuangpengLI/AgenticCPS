package com.qiji.cps.module.cps.client.dto;

import lombok.Builder;
import lombok.Data;

/** One platform after-sale case, never a guessed cumulative order amount. */
@Data @Builder
public class CpsAfterSaleDTO {
    private String afterSaleId;
    private String status; // APPLIED, COMPLETED, CANCELLED
    private Long refundCommissionCent;
    private Long refundAmountCent;
    private Long commissionBaseCent;
    private String updateTime;
}
