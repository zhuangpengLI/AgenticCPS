package com.qiji.cps.module.cps.service.rebate.asset;

import com.qiji.cps.module.cps.dal.dataobject.freeze.CpsFreezeRecordDO;

public interface CpsRebateAssetService {

    CpsFreezeRecordDO createOrderRebateFreeze(Long orderId, String idempotencyKey);

    CpsFreezeRecordDO createOrderRebateFreeze(Long orderId, String idempotencyKey, Integer freezeDays);

    /**
     * 将订单返利直接记入可用余额，不创建冻结记录。
     */
    CpsRebateAssetResult creditOrderRebate(Long orderId, String idempotencyKey);

    /**
     * 为多级分账提成记录创建冻结资产（支持一级、二级、合伙人等推荐人）
     */
    CpsFreezeRecordDO createSplitRebateFreeze(Long memberId, Long orderId, String platformOrderId,
                                             String businessType, String businessId, long amountCent,
                                             Integer freezeDays, String idempotencyKey);

    /**
     * 将多级分账提成直接记入推荐人可用余额
     */
    CpsRebateAssetResult creditSplitRebate(Long memberId, Long orderId, String platformOrderId,
                                           String businessType, String businessId, long amountCent,
                                           String idempotencyKey);

    CpsRebateAssetResult releaseOrderRebate(Long freezeRecordId, CpsAssetOperatorContext operatorContext);

    CpsRebateAssetResult manualReleaseOrderRebate(Long freezeRecordId, CpsAssetOperatorContext operatorContext);

    CpsRebateAssetResult reverseOrderRebate(Long orderId, String idempotencyKey);

    /** Reconcile trusted cumulative returned commission against immutable settlement snapshots. */
    void reconcileOrderRefund(Long orderId, long cumulativeRefundCommissionCent, String idempotencyKey);

    CpsRebateAssetResult repayDebt(Long memberId, long incomingAmountCent, String sourceBusinessId);

    CpsFreezeRecordDO freezeAvailableForExchange(Long memberId, long amountCent, String businessId,
                                                  String idempotencyKey, CpsAssetOperatorContext operatorContext);

    CpsRebateAssetResult unfreezeExchangeAsset(Long freezeRecordId, String idempotencyKey,
                                                CpsAssetOperatorContext operatorContext);

    CpsRebateAssetResult confirmExchangeDeduct(Long freezeRecordId, String idempotencyKey,
                                                CpsAssetOperatorContext operatorContext);

    CpsFreezeRecordDO freezeAvailableForWithdrawal(Long memberId, long amountCent, String businessId,
                                                    String idempotencyKey, CpsAssetOperatorContext operatorContext);

    CpsRebateAssetResult unfreezeWithdrawalAsset(Long freezeRecordId, String idempotencyKey,
                                                  CpsAssetOperatorContext operatorContext);

    CpsRebateAssetResult confirmWithdrawalDeduct(Long freezeRecordId, String idempotencyKey,
                                                  CpsAssetOperatorContext operatorContext);

    CpsRebateAssetResult manualAdjustDebt(Long memberId, CpsDebtAdjustAction action, long amountCent,
                                          String sourceBusinessId, CpsAssetOperatorContext operatorContext);
}
