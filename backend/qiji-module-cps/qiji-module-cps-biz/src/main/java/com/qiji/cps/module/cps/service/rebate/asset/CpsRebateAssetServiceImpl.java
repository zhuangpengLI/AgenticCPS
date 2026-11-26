package com.qiji.cps.module.cps.service.rebate.asset;

import com.qiji.cps.module.cps.dal.dataobject.freeze.CpsFreezeConfigDO;
import com.qiji.cps.module.cps.dal.dataobject.freeze.CpsFreezeRecordDO;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderDO;
import com.qiji.cps.module.cps.dal.dataobject.rebate.CpsRebateAccountDO;
import com.qiji.cps.module.cps.dal.dataobject.rebate.CpsRebateAssetLedgerDO;
import com.qiji.cps.module.cps.dal.dataobject.rebate.CpsRebateDebtDO;
import com.qiji.cps.module.cps.dal.dataobject.rebate.CpsRebateRecordDO;
import com.qiji.cps.module.cps.dal.mysql.freeze.CpsFreezeRecordMapper;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderMapper;
import com.qiji.cps.module.cps.dal.mysql.rebate.CpsRebateAccountMapper;
import com.qiji.cps.module.cps.dal.mysql.rebate.CpsRebateAssetLedgerMapper;
import com.qiji.cps.module.cps.dal.mysql.rebate.CpsRebateDebtMapper;
import com.qiji.cps.module.cps.dal.mysql.rebate.CpsRebateRecordMapper;
import com.qiji.cps.module.cps.enums.CpsFreezeStatusEnum;
import com.qiji.cps.module.cps.enums.CpsOrderStatusEnum;
import com.qiji.cps.module.cps.enums.CpsRebateStatusEnum;
import com.qiji.cps.module.cps.enums.CpsRebateTypeEnum;
import com.qiji.cps.module.cps.service.freeze.CpsFreezeService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 返利账户唯一写服务。所有余额变更、业务记录与资产流水在同一事务提交。
 */
@Service
public class CpsRebateAssetServiceImpl implements CpsRebateAssetService {

    static final String ORDER_REBATE = "ORDER_REBATE";
    static final String ORDER_REBATE_CREDIT = "ORDER_REBATE_CREDIT";
    static final String ORDER_REBATE_RELEASE = "ORDER_REBATE_RELEASE";
    static final String ORDER_REFUND = "ORDER_REFUND";
    static final String REBATE_INCOMING = "REBATE_INCOMING";
    static final String TOKEN_EXCHANGE = "TOKEN_EXCHANGE";
    static final String TOKEN_EXCHANGE_UNFREEZE = "TOKEN_EXCHANGE_UNFREEZE";
    static final String TOKEN_EXCHANGE_DEDUCT = "TOKEN_EXCHANGE_DEDUCT";
    static final String WITHDRAWAL = "WITHDRAWAL";
    static final String WITHDRAWAL_UNFREEZE = "WITHDRAWAL_UNFREEZE";
    static final String WITHDRAWAL_DEDUCT = "WITHDRAWAL_DEDUCT";
    static final String DEBT_ADJUST = "DEBT_ADJUST";

    @Resource private CpsOrderMapper orderMapper;
    @Resource private CpsRebateRecordMapper rebateRecordMapper;
    @Resource private CpsRebateAccountMapper accountMapper;
    @Resource private CpsFreezeRecordMapper freezeRecordMapper;
    @Resource private CpsRebateAssetLedgerMapper ledgerMapper;
    @Resource private CpsRebateDebtMapper debtMapper;
    @Resource private CpsFreezeService freezeService;
    @Resource private CpsMoneyConverter moneyConverter;
    @Resource private CpsRebateAssetPolicyService policyService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CpsFreezeRecordDO createOrderRebateFreeze(Long orderId, String idempotencyKey) {
        return createOrderRebateFreeze(orderId, idempotencyKey, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CpsFreezeRecordDO createOrderRebateFreeze(Long orderId, String idempotencyKey, Integer freezeDaysOverride) {
        requirePositive(orderId, "订单ID");
        requireText(idempotencyKey, "幂等键");
        if (freezeDaysOverride != null && (freezeDaysOverride < 1 || freezeDaysOverride > 365)) {
            throw new IllegalArgumentException("冻结天数必须为 1 至 365 天");
        }
        CpsRebateAssetLedgerDO replay = ledgerMapper.selectByBusinessAndIdempotencyKey(ORDER_REBATE, idempotencyKey);
        if (replay != null) {
            return freezeRecordMapper.selectById(replay.getBusinessId());
        }
        policyService.assertWritable();

        CpsOrderDO order = requireNonNull(orderMapper.selectForUpdateById(orderId), "订单不存在: " + orderId);
        assertOrderNotQuarantined(order);
        if (order.getMemberId() == null) {
            throw new IllegalStateException("未归因订单不能创建返利冻结: " + orderId);
        }
        if (order.getSettleTime() == null
                || (!CpsOrderStatusEnum.SETTLED.getStatus().equals(order.getOrderStatus())
                && order.getConfirmReceiptTime() == null)) {
            throw new IllegalStateException("订单必须具备平台结算时间，非已结算状态还必须具备确认收货时间: " + orderId);
        }
        CpsRebateRecordDO rebate = requireNonNull(rebateRecordMapper.selectByOrderIdTypeAndRole(
                orderId, CpsRebateTypeEnum.REBATE.getType(), "SELF"), "订单返利记录不存在: " + orderId);
        if (!Objects.equals(order.getMemberId(), rebate.getMemberId()))
            throw new IllegalStateException("订单与自购返利会员不一致: " + orderId);
        long amountCent = moneyConverter.yuanToCent(rebate.getRebateAmount());
        requirePositive(amountCent, "返利金额");
        CpsFreezeConfigDO config = freezeService.getActiveConfig(order.getPlatformCode(), amountCent);
        if (config == null && freezeDaysOverride == null) {
            throw new IllegalStateException("没有可匹配的冻结规则: " + order.getPlatformCode());
        }
        Integer freezeDays = freezeDaysOverride != null
                ? freezeDaysOverride : config.getUnfreezeDays();
        if (freezeDays == null || freezeDays < 1) {
            throw new IllegalStateException("冻结规则天数非法: "
                    + (config == null ? freezeDays : config.getId()));
        }
        LocalDateTime eligibleTime = later(order.getConfirmReceiptTime(), order.getSettleTime());

        replay = ledgerMapper.selectByBusinessAndIdempotencyKey(ORDER_REBATE, idempotencyKey);
        if (replay != null) return freezeRecordMapper.selectById(replay.getBusinessId());
        if (freezeRecordMapper.selectForUpdateByBusinessId(ORDER_REBATE, String.valueOf(orderId)) != null)
            throw new IllegalStateException("订单已有返利冻结记录: " + orderId);
        CpsRebateAccountDO account = lockOrCreateAccount(order.getMemberId());
        Balance before = balance(account);
        Balance after = new Balance(before.available, Math.addExact(before.frozen, amountCent), before.debt);
        persistAccount(account, after, 0L);

        CpsFreezeRecordDO freeze = CpsFreezeRecordDO.builder()
                .memberId(order.getMemberId()).orderId(orderId).platformOrderId(order.getPlatformOrderId())
                .businessType(ORDER_REBATE).businessId(String.valueOf(orderId)).idempotencyKey(idempotencyKey)
                .freezeAmount(moneyConverter.centToYuan(amountCent)).amountCent(amountCent)
                .freezeConfigId(config == null ? null : config.getId()).freezeDaysSnapshot(freezeDays)
                .eligibleTime(eligibleTime).unfreezeTime(eligibleTime.plusDays(freezeDays))
                .status(CpsFreezeStatusEnum.FROZEN.getStatus()).build();
        freezeRecordMapper.insert(freeze);
        CpsRebateRecordDO rebateUpdate = new CpsRebateRecordDO();
        rebateUpdate.setId(rebate.getId());
        rebateUpdate.setFreezeRecordId(freeze.getId());
        rebateUpdate.setRebateStatus(CpsRebateStatusEnum.PENDING.getStatus());
        rebateRecordMapper.updateById(rebateUpdate);
        appendLedger(order.getMemberId(), ORDER_REBATE, String.valueOf(freeze.getId()), orderId,
                order.getPlatformOrderId(), idempotencyKey, before, after,
                CpsAssetOperatorContext.system(idempotencyKey, "平台结算后创建订单返利冻结"));
        return freeze;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CpsRebateAssetResult creditOrderRebate(Long orderId, String idempotencyKey) {
        requirePositive(orderId, "订单ID");
        requireText(idempotencyKey, "幂等键");
        CpsRebateAssetLedgerDO replay = ledgerMapper.selectByBusinessAndIdempotencyKey(
                ORDER_REBATE_CREDIT, idempotencyKey);
        if (replay != null) return result(replay, orderId, true);
        policyService.assertWritable();

        CpsOrderDO order = requireNonNull(orderMapper.selectForUpdateById(orderId), "订单不存在: " + orderId);
        assertOrderNotQuarantined(order);
        // 并发请求可能在第一次幂等查询后才提交流水；拿到行锁后必须再次检查，
        // 否则第二个请求会把已完成的订单误判为非法状态并抛错。
        replay = ledgerMapper.selectByBusinessAndIdempotencyKey(ORDER_REBATE_CREDIT, idempotencyKey);
        if (replay != null) return result(replay, orderId, true);
        boolean settled = CpsOrderStatusEnum.SETTLED.getStatus().equals(order.getOrderStatus());
        boolean receivedAfterPlatformSettlement = CpsOrderStatusEnum.RECEIVED.getStatus().equals(order.getOrderStatus())
                && order.getSettleTime() != null && order.getConfirmReceiptTime() != null;
        if (order.getMemberId() == null
                || ((!settled || order.getSettleTime() == null) && !receivedAfterPlatformSettlement)) {
            throw new IllegalStateException("只有平台已结算订单才能直接入账: " + orderId);
        }
        CpsFreezeRecordDO existingFreeze = freezeRecordMapper.selectByBusinessId(
                ORDER_REBATE, String.valueOf(orderId));
        if (existingFreeze != null) {
            throw new IllegalStateException("订单已有返利冻结记录，不能直接入账: " + orderId);
        }
        CpsRebateRecordDO rebate = requireNonNull(rebateRecordMapper.selectByOrderIdTypeAndRole(
                orderId, CpsRebateTypeEnum.REBATE.getType(), "SELF"), "订单返利记录不存在: " + orderId);
        if (!order.getMemberId().equals(rebate.getMemberId())) {
            throw new IllegalStateException("订单与返利记录会员不一致: " + orderId);
        }
        if (!CpsRebateStatusEnum.PENDING.getStatus().equals(rebate.getRebateStatus())) {
            throw new IllegalStateException("订单返利记录不是待入账状态: " + orderId);
        }
        long amountCent = moneyConverter.yuanToCent(rebate.getRebateAmount());
        requirePositive(amountCent, "返利金额");

        CpsRebateAccountDO account = lockOrCreateAccount(order.getMemberId());
        replay = ledgerMapper.selectByBusinessAndIdempotencyKey(ORDER_REBATE_CREDIT, idempotencyKey);
        if (replay != null) return result(replay, orderId, true);
        Balance before = balance(account);
        long repaid = repayOutstandingDebt(order.getMemberId(), Math.min(amountCent, before.debt));
        Balance after = new Balance(Math.addExact(before.available, amountCent - repaid),
                before.frozen, before.debt - repaid);
        persistAccount(account, after, amountCent);

        CpsRebateRecordDO rebateUpdate = new CpsRebateRecordDO();
        rebateUpdate.setId(rebate.getId());
        rebateUpdate.setRebateStatus(CpsRebateStatusEnum.RECEIVED.getStatus());
        if (rebateRecordMapper.updateById(rebateUpdate) != 1) {
            throw new IllegalStateException("返利记录直接入账状态更新失败: " + orderId);
        }
        LocalDateTime receivedAt = LocalDateTime.now();
        int updated = orderMapper.markDirectRebateReceived(orderId, receivedAt, rebate.getRebateAmount());
        if (updated == 0) {
            throw new IllegalStateException("订单返利直接入账状态回写失败: " + orderId);
        }
        CpsRebateAssetLedgerDO ledger = appendLedger(order.getMemberId(), ORDER_REBATE_CREDIT,
                String.valueOf(orderId), orderId, order.getPlatformOrderId(), idempotencyKey,
                before, after, CpsAssetOperatorContext.system(idempotencyKey, "小额订单返利直接入账"));
        return result(ledger, orderId, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CpsRebateAssetResult releaseOrderRebate(Long freezeRecordId, CpsAssetOperatorContext context) {
        return releaseOrderRebate(freezeRecordId, context, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CpsRebateAssetResult manualReleaseOrderRebate(Long freezeRecordId, CpsAssetOperatorContext context) {
        return releaseOrderRebate(freezeRecordId, context, true);
    }

    private CpsRebateAssetResult releaseOrderRebate(Long freezeRecordId, CpsAssetOperatorContext context,
                                                     boolean manual) {
        CpsRebateAssetResult replay = replay(ORDER_REBATE_RELEASE, context.idempotencyKey());
        if (replay != null) return replay;
        policyService.assertWritable();
        CpsFreezeRecordDO snapshot = requireNonNull(freezeRecordMapper.selectById(freezeRecordId),
                "冻结记录不存在: " + freezeRecordId);
        CpsOrderDO assetOrder = requireNonNull(orderMapper.selectForUpdateById(snapshot.getOrderId()),
                "订单不存在: " + snapshot.getOrderId());
        replay = replay(ORDER_REBATE_RELEASE, context.idempotencyKey());
        if (replay != null) return replay;
        CpsFreezeRecordDO freeze = requireNonNull(freezeRecordMapper.selectForUpdateById(freezeRecordId),
                "冻结记录不存在: " + freezeRecordId);
        if (!Objects.equals(freeze.getOrderId(), assetOrder.getId())
                || !Objects.equals(freeze.getMemberId(), assetOrder.getMemberId()))
            throw new IllegalStateException("ORDER_FREEZE_MEMBER_MISMATCH");
        requireBusinessAndStatus(freeze, ORDER_REBATE, CpsFreezeStatusEnum.FROZEN.getStatus());
        assertOrderNotQuarantined(assetOrder);
        if(CpsOrderStatusEnum.REFUNDED.getStatus().equals(assetOrder.getOrderStatus())
                || CpsOrderStatusEnum.INVALID.getStatus().equals(assetOrder.getOrderStatus()))
            throw new IllegalStateException("REVERSED_ORDER_CANNOT_RELEASE");
        if (!manual && (freeze.getUnfreezeTime() == null || freeze.getUnfreezeTime().isAfter(LocalDateTime.now()))) {
            throw new IllegalStateException("订单返利尚未到自动解冻时间: " + freezeRecordId);
        }
        if (manual) {
            CpsOrderDO order = assetOrder;
            if (order.getSettleTime() == null
                    || (!CpsOrderStatusEnum.SETTLED.getStatus().equals(order.getOrderStatus())
                    && order.getConfirmReceiptTime() == null)) {
                throw new IllegalStateException("手动解冻不能绕过平台结算条件");
            }
        }
        long amountCent = freezeAmountCent(freeze);
        CpsRebateAccountDO account = lockOrCreateAccount(freeze.getMemberId());
        replay = replay(ORDER_REBATE_RELEASE, context.idempotencyKey());
        if (replay != null) return replay;
        Balance before = balance(account);
        if (before.frozen < amountCent) throw new IllegalStateException("账户冻结余额不足");
        long repaid = repayOutstandingDebt(freeze.getMemberId(), Math.min(amountCent, before.debt));
        Balance after = new Balance(Math.addExact(before.available, amountCent - repaid),
                before.frozen - amountCent, before.debt - repaid);
        persistAccount(account, after, amountCent);
        LocalDateTime releasedAt = LocalDateTime.now();
        markFreeze(freeze, CpsFreezeStatusEnum.UNFREEZED.getStatus(), releasedAt,
                manual ? context : null);
        markOriginalRebateReceived(freeze.getOrderId(), releasedAt);
        CpsRebateAssetLedgerDO ledger = appendLedger(freeze.getMemberId(), ORDER_REBATE_RELEASE,
                String.valueOf(freezeRecordId), freeze.getOrderId(), freeze.getPlatformOrderId(),
                context.idempotencyKey(), before, after, context);
        return result(ledger, freezeRecordId, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CpsFreezeRecordDO createSplitRebateFreeze(Long memberId, Long orderId, String platformOrderId,
                                                     String businessType, String businessId, long amountCent,
                                                     Integer freezeDays, String idempotencyKey) {
        requirePositive(memberId, "会员ID");
        requirePositive(amountCent, "冻结金额");
        requireText(idempotencyKey, "幂等键");
        CpsRebateAssetLedgerDO replay = ledgerMapper.selectByBusinessAndIdempotencyKey(businessType, idempotencyKey);
        if (replay != null) {
            return freezeRecordMapper.selectById(replay.getBusinessId());
        }
        policyService.assertWritable();
        requirePositive(orderId, "订单ID");
        CpsOrderDO order = requireNonNull(orderMapper.selectForUpdateById(orderId), "订单不存在: " + orderId);
        assertOrderNotQuarantined(order);
        replay = ledgerMapper.selectByBusinessAndIdempotencyKey(businessType, idempotencyKey);
        if (replay != null) return freezeRecordMapper.selectById(replay.getBusinessId());
        if (freezeRecordMapper.selectForUpdateByBusinessId(businessType, businessId) != null)
            throw new IllegalStateException("已有分账冻结记录: " + businessId);
        CpsRebateAccountDO account = lockOrCreateAccount(memberId);
        replay = ledgerMapper.selectByBusinessAndIdempotencyKey(businessType, idempotencyKey);
        if (replay != null) {
            return freezeRecordMapper.selectById(replay.getBusinessId());
        }
        Balance before = balance(account);
        Balance after = new Balance(before.available, Math.addExact(before.frozen, amountCent), before.debt);
        persistAccount(account, after, 0L);

        int days = freezeDays != null && freezeDays >= 1 ? freezeDays : 15;
        LocalDateTime eligibleTime = LocalDateTime.now();
        CpsFreezeRecordDO freeze = CpsFreezeRecordDO.builder()
                .memberId(memberId).orderId(orderId).platformOrderId(platformOrderId)
                .businessType(businessType).businessId(businessId).idempotencyKey(idempotencyKey)
                .freezeAmount(moneyConverter.centToYuan(amountCent)).amountCent(amountCent)
                .freezeDaysSnapshot(days).eligibleTime(eligibleTime)
                .unfreezeTime(eligibleTime.plusDays(days))
                .status(CpsFreezeStatusEnum.FROZEN.getStatus()).build();
        freezeRecordMapper.insert(freeze);

        appendLedger(memberId, businessType, String.valueOf(freeze.getId()), orderId,
                platformOrderId, idempotencyKey, before, after,
                CpsAssetOperatorContext.system(idempotencyKey, "平台结算后创建分账提成冻结"));
        return freeze;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CpsRebateAssetResult creditSplitRebate(Long memberId, Long orderId, String platformOrderId,
                                                  String businessType, String businessId, long amountCent,
                                                  String idempotencyKey) {
        requirePositive(memberId, "会员ID");
        requirePositive(amountCent, "入账金额");
        requireText(idempotencyKey, "幂等键");
        CpsRebateAssetLedgerDO replay = ledgerMapper.selectByBusinessAndIdempotencyKey(businessType, idempotencyKey);
        if (replay != null) return result(replay, orderId, true);
        policyService.assertWritable();
        requirePositive(orderId, "订单ID");
        CpsOrderDO order = requireNonNull(orderMapper.selectForUpdateById(orderId), "订单不存在: " + orderId);
        assertOrderNotQuarantined(order);
        CpsRebateAccountDO account = lockOrCreateAccount(memberId);
        replay = ledgerMapper.selectByBusinessAndIdempotencyKey(businessType, idempotencyKey);
        if (replay != null) return result(replay, orderId, true);

        Balance before = balance(account);
        long repaid = repayOutstandingDebt(memberId, Math.min(amountCent, before.debt));
        Balance after = new Balance(Math.addExact(before.available, amountCent - repaid),
                before.frozen, before.debt - repaid);
        persistAccount(account, after, amountCent);

        CpsRebateAssetLedgerDO ledger = appendLedger(memberId, businessType, businessId, orderId,
                platformOrderId, idempotencyKey, before, after,
                CpsAssetOperatorContext.system(idempotencyKey, "平台结算后直接入账分账提成"));
        return result(ledger, orderId, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CpsRebateAssetResult reverseOrderRebate(Long orderId, String idempotencyKey) {
        CpsRebateAssetResult replay = replay(ORDER_REFUND, idempotencyKey);
        if (replay != null) return replay;
        policyService.assertWritable();
        CpsOrderDO lockedOrder = requireNonNull(orderMapper.selectForUpdateById(orderId), "订单不存在: " + orderId);
        assertOrderNotQuarantined(lockedOrder);
        replay = replay(ORDER_REFUND, idempotencyKey);
        if (replay != null) return replay;
        List<CpsRebateRecordDO> allRecords = rebateRecordMapper.selectListByOrderId(orderId);
        List<CpsRebateRecordDO> selfRecords = allRecords.stream()
                .filter(r -> CpsRebateTypeEnum.REBATE.getType().equals(r.getRebateType()))
                .filter(r -> r.getSplitRole() == null || "SELF".equals(r.getSplitRole()))
                .filter(r -> Objects.equals(lockedOrder.getMemberId(), r.getMemberId())).toList();
        CpsRebateRecordDO rebate;
        if (!allRecords.isEmpty()) {
            if (selfRecords.size() != 1) throw new IllegalStateException("REFUND_SELF_ALLOCATION_CONFLICT");
            rebate = selfRecords.get(0);
        } else {
            rebate = requireNonNull(rebateRecordMapper.selectByOrderIdTypeAndRole(
                    orderId, CpsRebateTypeEnum.REBATE.getType(), "SELF"), "订单自购返利记录不存在: " + orderId);
        }
        if (!Objects.equals(lockedOrder.getMemberId(), rebate.getMemberId()))
            throw new IllegalStateException("REFUND_SELF_MEMBER_MISMATCH");
        // A final refund may follow any number of partial refunds and cancellations.
        // Deduct only the still-posted amount, using immutable refund delta records.
        long amountCent = remainingRefundableCent(rebate, allRecords);
        CpsFreezeRecordDO freeze = freezeRecordMapper.selectForUpdateByBusinessId(ORDER_REBATE, String.valueOf(orderId));
        CpsRebateAccountDO account = lockOrCreateAccount(rebate.getMemberId());
        replay = replay(ORDER_REFUND, idempotencyKey);
        if (replay != null) return replay;
        Balance before = balance(account);
        boolean reversingFrozen = freeze != null && CpsFreezeStatusEnum.FROZEN.getStatus().equals(freeze.getStatus());
        if (reversingFrozen && (before.frozen < amountCent || freezeAmountCent(freeze) != amountCent)) {
            throw new IllegalStateException("对应订单冻结余额账实不一致: orderId=" + orderId);
        }
        long frozenDeduct = reversingFrozen ? amountCent : 0L;
        long remaining = amountCent - frozenDeduct;
        long availableDeduct = Math.min(remaining, before.available);
        long debtIncrease = remaining - availableDeduct;
        Balance after = new Balance(before.available - availableDeduct, before.frozen - frozenDeduct,
                Math.addExact(before.debt, debtIncrease));
        persistAccount(account, after, reversingFrozen ? 0L : -amountCent);
        if (frozenDeduct > 0L) markFreeze(freeze, CpsFreezeStatusEnum.DEDUCTED.getStatus(), null, null);
        if (debtIncrease > 0L) {
            createDebt(rebate.getMemberId(), orderId, rebate.getPlatformOrderId(), String.valueOf(orderId),
                    idempotencyKey, debtIncrease);
        }
        if (amountCent > 0) createRefundRecord(rebate, idempotencyKey, amountCent);
        CpsRebateAssetLedgerDO ledger = appendLedger(rebate.getMemberId(), ORDER_REFUND, String.valueOf(orderId),
                orderId, rebate.getPlatformOrderId(), idempotencyKey, before, after,
                CpsAssetOperatorContext.system(idempotencyKey, "订单退款返利冲正"));

        // 级联扣回该订单下的其他多级分账记录 (如 L1, L2 推荐人提成)
        for (CpsRebateRecordDO other : allRecords) {
            if (Objects.equals(other.getId(), rebate.getId())) {
                continue;
            }
            if (CpsRebateTypeEnum.REBATE.getType().equals(other.getRebateType())
                    && !CpsRebateStatusEnum.REFUNDED.getStatus().equals(other.getRebateStatus())) {
                reverseOneSplitRecord(other, idempotencyKey + ":" + other.getId(), allRecords);
            }
        }

        return result(ledger, orderId, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reconcileOrderRefund(Long orderId, long cumulativeRefundCommissionCent, String idempotencyKey) {
        requirePositive(orderId, "订单ID"); requireText(idempotencyKey, "幂等键");
        if (cumulativeRefundCommissionCent < 0) throw new IllegalArgumentException("累计退佣不能为负数");
        policyService.assertWritable();
        CpsOrderDO order = requireNonNull(orderMapper.selectForUpdateById(orderId), "订单不存在: " + orderId);
        assertOrderNotQuarantined(order);
        List<CpsRebateRecordDO> records = rebateRecordMapper.selectListByOrderId(orderId);
        List<CpsRebateRecordDO> originals = records.stream()
                .filter(r -> CpsRebateTypeEnum.REBATE.getType().equals(r.getRebateType()))
                .sorted(java.util.Comparator.comparing(CpsRebateRecordDO::getMemberId).thenComparing(CpsRebateRecordDO::getId)).toList();
        for (CpsRebateRecordDO original : originals) {
            String key = idempotencyKey + ":" + original.getId();
            if (key.length() > 120) key = cn.hutool.crypto.digest.DigestUtil.sha256Hex(key);
            if (ledgerMapper.selectByBusinessAndIdempotencyKey("ORDER_REFUND_RECONCILE", key) != null) continue;
            long gross = original.getRebateAmountCent() != null ? original.getRebateAmountCent()
                    : moneyConverter.yuanToCent(original.getRebateAmount());
            long commission = moneyConverter.yuanToCent(original.getCommissionAmount());
            if (gross <= 0 || commission <= 0 || cumulativeRefundCommissionCent > commission)
                throw new IllegalStateException("REFUND_SNAPSHOT_AMOUNT_CONFLICT");
            long target = BigDecimal.valueOf(gross).multiply(BigDecimal.valueOf(cumulativeRefundCommissionCent))
                    .divide(BigDecimal.valueOf(commission),0,java.math.RoundingMode.DOWN).longValueExact();
            long prior = 0;
            for (CpsRebateRecordDO refund : records) {
                if (CpsRebateTypeEnum.REFUND.getType().equals(refund.getRebateType())
                        && original.getId().equals(refund.getPrecedingRebateId()))
                    prior = Math.subtractExact(prior, moneyConverter.yuanToCent(refund.getRebateAmount()));
            }
            if (prior < 0 || prior > gross) throw new IllegalStateException("REFUND_HISTORY_CONFLICT");
            long delta = target - prior;
            if (delta == 0) continue;
            CpsFreezeRecordDO freeze = original.getFreezeRecordId() == null
                    ? (Objects.equals(original.getMemberId(),order.getMemberId())
                        ? freezeRecordMapper.selectForUpdateByBusinessId(ORDER_REBATE,String.valueOf(orderId)) : null)
                    : freezeRecordMapper.selectForUpdateById(original.getFreezeRecordId());
            boolean frozen = freeze != null && (CpsFreezeStatusEnum.FROZEN.getStatus().equals(freeze.getStatus())
                    || (CpsFreezeStatusEnum.DEDUCTED.getStatus().equals(freeze.getStatus()) && freeze.getActualUnfreezeTime() == null));
            if (!frozen && !CpsRebateStatusEnum.RECEIVED.getStatus().equals(original.getRebateStatus())
                    && !CpsRebateStatusEnum.REFUNDED.getStatus().equals(original.getRebateStatus()))
                throw new IllegalStateException("REFUND_REBATE_NOT_POSTED");
            CpsRebateAccountDO account = lockOrCreateAccount(original.getMemberId());
            if (ledgerMapper.selectByBusinessAndIdempotencyKey("ORDER_REFUND_RECONCILE",key) != null) continue;
            Balance before = balance(account), after;
            if (frozen) {
                long remaining = CpsFreezeStatusEnum.DEDUCTED.getStatus().equals(freeze.getStatus()) ? 0 : freezeAmountCent(freeze);
                if (remaining != gross-prior || (delta > 0 && (before.frozen < delta || remaining < delta)))
                    throw new IllegalStateException("REFUND_FREEZE_SNAPSHOT_CONFLICT");
                long next = Math.subtractExact(remaining,delta);
                after = new Balance(before.available,Math.subtractExact(before.frozen,delta),before.debt);
                if (freezeRecordMapper.updateById(CpsFreezeRecordDO.builder().id(freeze.getId()).amountCent(next)
                        .freezeAmount(moneyConverter.centToYuan(next)).status(next==0 ? CpsFreezeStatusEnum.DEDUCTED.getStatus()
                                : CpsFreezeStatusEnum.FROZEN.getStatus()).build()) != 1)
                    throw new IllegalStateException("REFUND_FREEZE_UPDATE_FAILED");
            } else if (delta > 0) {
                long available = Math.min(before.available,delta), debt = delta-available;
                after = new Balance(before.available-available,before.frozen,Math.addExact(before.debt,debt));
                if (debt > 0) createDebt(original.getMemberId(),orderId,original.getPlatformOrderId(),String.valueOf(original.getId()),key,debt);
            } else {
                long restored = -delta;
                long repaid = before.debt == 0 ? 0 : repayOutstandingDebt(original.getMemberId(),Math.min(restored,before.debt));
                after = new Balance(Math.addExact(before.available,restored-repaid),before.frozen,before.debt-repaid);
            }
            persistAccount(account,after,frozen ? 0 : -delta);
            CpsRebateRecordDO refund = CpsRebateRecordDO.builder().memberId(original.getMemberId()).orderId(orderId)
                    .platformCode(original.getPlatformCode()).platformOrderId(original.getPlatformOrderId())
                    .itemId(original.getItemId()).itemTitle(original.getItemTitle()).commissionAmount(original.getCommissionAmount())
                    .rebateAmount(moneyConverter.centToYuan(-delta)).rebateType(CpsRebateTypeEnum.REFUND.getType())
                    .splitRole(null).rebateStatus(CpsRebateStatusEnum.REFUNDED.getStatus()).precedingRebateId(original.getId())
                    .idempotencyKey(key).remark("累计退佣差额；来源="+idempotencyKey).build();
            rebateRecordMapper.insert(refund);
            rebateRecordMapper.updateById(CpsRebateRecordDO.builder().id(original.getId())
                    .rebateStatus(target == gross ? CpsRebateStatusEnum.REFUNDED.getStatus()
                            : frozen ? CpsRebateStatusEnum.PENDING.getStatus() : CpsRebateStatusEnum.RECEIVED.getStatus()).build());
            appendLedger(original.getMemberId(),"ORDER_REFUND_RECONCILE",String.valueOf(original.getId()),orderId,
                    original.getPlatformOrderId(),key,before,after,
                    CpsAssetOperatorContext.system(key,"累计退佣="+cumulativeRefundCommissionCent+";目标扣回="+target));
        }
    }

    private void assertOrderNotQuarantined(CpsOrderDO order) {
        if ("CONFLICT".equals(order.getAttributionStatus()) || "REVIEW_REQUIRED".equals(order.getRefundStatus())
                || order.getRefundFailureReason() != null || StringUtils.hasText(order.getSyncReviewReason()))
            throw new IllegalStateException("ORDER_QUARANTINED");
    }

    private long remainingRefundableCent(CpsRebateRecordDO original, List<CpsRebateRecordDO> records) {
        long gross = original.getRebateAmountCent() != null ? original.getRebateAmountCent()
                : moneyConverter.yuanToCent(original.getRebateAmount());
        long prior = 0;
        for (CpsRebateRecordDO event : records) {
            if (CpsRebateTypeEnum.REFUND.getType().equals(event.getRebateType())
                    && Objects.equals(original.getId(), event.getPrecedingRebateId())) {
                prior = Math.subtractExact(prior, moneyConverter.yuanToCent(event.getRebateAmount()));
            }
        }
        if (gross < 0 || prior < 0 || prior > gross) throw new IllegalStateException("REFUND_HISTORY_CONFLICT");
        return gross - prior;
    }

    private void reverseOneSplitRecord(CpsRebateRecordDO other, String idempotencyKey,
                                       List<CpsRebateRecordDO> records) {
        if (replay(ORDER_REFUND, idempotencyKey) != null) return;
        long otherAmountCent = remainingRefundableCent(other, records);
        if (otherAmountCent <= 0) return;
        CpsFreezeRecordDO otherFreeze = other.getFreezeRecordId() != null
                ? freezeRecordMapper.selectForUpdateById(other.getFreezeRecordId()) : null;
        CpsRebateAccountDO otherAccount = lockOrCreateAccount(other.getMemberId());
        Balance otherBefore = balance(otherAccount);
        boolean otherReversingFrozen = otherFreeze != null && CpsFreezeStatusEnum.FROZEN.getStatus().equals(otherFreeze.getStatus());
        if (otherReversingFrozen && (freezeAmountCent(otherFreeze) != otherAmountCent || otherBefore.frozen < otherAmountCent))
            throw new IllegalStateException("REFUND_FREEZE_SNAPSHOT_CONFLICT");
        long otherFrozenDeduct = otherReversingFrozen ? otherAmountCent : 0L;
        long otherRemaining = otherAmountCent - otherFrozenDeduct;
        long otherAvailableDeduct = Math.min(otherRemaining, otherBefore.available);
        long otherDebtIncrease = otherRemaining - otherAvailableDeduct;
        Balance otherAfter = new Balance(otherBefore.available - otherAvailableDeduct,
                otherBefore.frozen - otherFrozenDeduct, Math.addExact(otherBefore.debt, otherDebtIncrease));
        persistAccount(otherAccount, otherAfter, otherReversingFrozen ? 0L : -otherAmountCent);
        if (otherFrozenDeduct > 0L) markFreeze(otherFreeze, CpsFreezeStatusEnum.DEDUCTED.getStatus(), null, null);
        if (otherDebtIncrease > 0L) {
            createDebt(other.getMemberId(), other.getOrderId(), other.getPlatformOrderId(),
                    String.valueOf(other.getOrderId()), idempotencyKey, otherDebtIncrease);
        }
        createRefundRecord(other, idempotencyKey, otherAmountCent);
        appendLedger(other.getMemberId(), ORDER_REFUND, String.valueOf(other.getOrderId()),
                other.getOrderId(), other.getPlatformOrderId(), idempotencyKey, otherBefore, otherAfter,
                CpsAssetOperatorContext.system(idempotencyKey, "分账提成级联扣回冲正"));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CpsRebateAssetResult repayDebt(Long memberId, long incomingAmountCent, String sourceBusinessId) {
        requirePositive(incomingAmountCent, "入账金额");
        requireText(sourceBusinessId, "来源业务单号");
        String key = "repay:" + sourceBusinessId;
        CpsRebateAssetResult replay = replay(REBATE_INCOMING, key);
        if (replay != null) return replay;
        policyService.assertWritable();
        CpsRebateAccountDO account = lockOrCreateAccount(memberId);
        replay = replay(REBATE_INCOMING, key);
        if (replay != null) return replay;
        Balance before = balance(account);
        long repaid = repayOutstandingDebt(memberId, Math.min(incomingAmountCent, before.debt));
        Balance after = new Balance(Math.addExact(before.available, incomingAmountCent - repaid),
                before.frozen, before.debt - repaid);
        persistAccount(account, after, incomingAmountCent);
        CpsRebateAssetLedgerDO ledger = appendLedger(memberId, REBATE_INCOMING, sourceBusinessId, null,
                null, key, before, after, CpsAssetOperatorContext.system(key, "新增返利优先偿还欠款"));
        return result(ledger, null, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CpsFreezeRecordDO freezeAvailableForExchange(Long memberId, long amountCent, String businessId,
                                                         String idempotencyKey, CpsAssetOperatorContext context) {
        requirePositive(amountCent, "兑换冻结金额");
        CpsRebateAssetLedgerDO existing = ledgerMapper.selectByBusinessAndIdempotencyKey(TOKEN_EXCHANGE, idempotencyKey);
        if (existing != null) return validateExchangeFreezeReplay(existing, memberId, amountCent);
        policyService.assertWritable();
        CpsRebateAccountDO account = lockOrCreateAccount(memberId);
        existing = ledgerMapper.selectByBusinessAndIdempotencyKey(TOKEN_EXCHANGE, idempotencyKey);
        if (existing != null) return validateExchangeFreezeReplay(existing, memberId, amountCent);
        Balance before = balance(account);
        if (before.debt > 0L || before.available < amountCent) {
            throw new IllegalStateException("欠款未清零或可用余额不足，不能兑换");
        }
        Balance after = new Balance(before.available - amountCent, before.frozen + amountCent, before.debt);
        persistAccount(account, after, 0L);
        CpsFreezeRecordDO freeze = CpsFreezeRecordDO.builder().memberId(memberId).businessType(TOKEN_EXCHANGE)
                .businessId(businessId).idempotencyKey(idempotencyKey).amountCent(amountCent)
                .freezeAmount(moneyConverter.centToYuan(amountCent)).status(CpsFreezeStatusEnum.FROZEN.getStatus())
                .unfreezeTime(LocalDateTime.now().plusDays(30))
                .build();
        freezeRecordMapper.insert(freeze);
        appendLedger(memberId, TOKEN_EXCHANGE, String.valueOf(freeze.getId()), null, null,
                idempotencyKey, before, after, context);
        return freeze;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CpsRebateAssetResult unfreezeExchangeAsset(Long freezeRecordId, String idempotencyKey,
                                                       CpsAssetOperatorContext context) {
        return changeExchangeFreeze(freezeRecordId, idempotencyKey, context, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CpsRebateAssetResult confirmExchangeDeduct(Long freezeRecordId, String idempotencyKey,
                                                       CpsAssetOperatorContext context) {
        return changeExchangeFreeze(freezeRecordId, idempotencyKey, context, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CpsFreezeRecordDO freezeAvailableForWithdrawal(Long memberId, long amountCent, String businessId,
                                                           String idempotencyKey, CpsAssetOperatorContext context) {
        requirePositive(amountCent, "提现冻结金额");
        requireText(businessId, "提现业务单号");
        requireText(idempotencyKey, "幂等键");
        CpsRebateAssetLedgerDO existing = ledgerMapper.selectByBusinessAndIdempotencyKey(WITHDRAWAL, idempotencyKey);
        if (existing != null) return validateWithdrawalFreezeReplay(existing, memberId, amountCent, businessId);
        policyService.assertWritable();
        CpsRebateAccountDO account = lockOrCreateAccount(memberId);
        existing = ledgerMapper.selectByBusinessAndIdempotencyKey(WITHDRAWAL, idempotencyKey);
        if (existing != null) return validateWithdrawalFreezeReplay(existing, memberId, amountCent, businessId);
        Balance before = balance(account);
        if (before.debt > 0L) throw new IllegalStateException("欠款未清零，不能提现");
        if (before.available < amountCent) throw new IllegalStateException("可用余额不足，不能提现");
        Balance after = new Balance(before.available - amountCent, before.frozen + amountCent, before.debt);
        persistAccount(account, after, 0L);
        CpsFreezeRecordDO freeze = CpsFreezeRecordDO.builder().memberId(memberId).businessType(WITHDRAWAL)
                .businessId(businessId).idempotencyKey(idempotencyKey).amountCent(amountCent)
                .freezeAmount(moneyConverter.centToYuan(amountCent)).status(CpsFreezeStatusEnum.FROZEN.getStatus())
                .build();
        freezeRecordMapper.insert(freeze);
        appendLedger(memberId, WITHDRAWAL, String.valueOf(freeze.getId()), null, null,
                idempotencyKey, before, after, context);
        return freeze;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CpsRebateAssetResult unfreezeWithdrawalAsset(Long freezeRecordId, String idempotencyKey,
                                                         CpsAssetOperatorContext context) {
        return changeWithdrawalFreeze(freezeRecordId, idempotencyKey, context, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CpsRebateAssetResult confirmWithdrawalDeduct(Long freezeRecordId, String idempotencyKey,
                                                         CpsAssetOperatorContext context) {
        return changeWithdrawalFreeze(freezeRecordId, idempotencyKey, context, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CpsRebateAssetResult manualAdjustDebt(Long memberId, CpsDebtAdjustAction action, long amountCent,
                                                 String sourceBusinessId, CpsAssetOperatorContext context) {
        requirePositive(amountCent, "调整金额");
        CpsRebateAssetResult replay = replay(DEBT_ADJUST, context.idempotencyKey());
        if (replay != null) return replay;
        policyService.assertWritable();
        CpsRebateAccountDO account = lockOrCreateAccount(memberId);
        replay = replay(DEBT_ADJUST, context.idempotencyKey());
        if (replay != null) return replay;
        Balance before = balance(account);
        long debtChange;
        if (action == CpsDebtAdjustAction.INCREASE) {
            createDebt(memberId, null, null, sourceBusinessId,
                    context.idempotencyKey(), amountCent);
            debtChange = amountCent;
        } else {
            long waived = Math.min(amountCent, before.debt);
            if (waived != amountCent) throw new IllegalStateException("减免金额超过当前欠款");
            waiveOutstandingDebt(memberId, waived);
            debtChange = -waived;
        }
        Balance after = new Balance(before.available, before.frozen, before.debt + debtChange);
        persistAccount(account, after, 0L);
        CpsRebateAssetLedgerDO ledger = appendLedger(memberId, DEBT_ADJUST, sourceBusinessId, null, null,
                context.idempotencyKey(), before, after, context);
        // 调整来源业务号可能不是数字；首次与幂等重放均返回同一可重建结果。
        return result(ledger, parseLong(ledger.getBusinessId()), false);
    }

    private CpsRebateAssetResult changeExchangeFreeze(Long freezeRecordId, String idempotencyKey,
                                                       CpsAssetOperatorContext context, boolean deduct) {
        String businessType = deduct ? TOKEN_EXCHANGE_DEDUCT : TOKEN_EXCHANGE_UNFREEZE;
        CpsRebateAssetResult replay = replay(businessType, idempotencyKey);
        if (replay != null) return replay;
        policyService.assertWritable();
        CpsFreezeRecordDO freeze = requireNonNull(freezeRecordMapper.selectForUpdateById(freezeRecordId),
                "冻结记录不存在: " + freezeRecordId);
        requireBusinessAndStatus(freeze, TOKEN_EXCHANGE, CpsFreezeStatusEnum.FROZEN.getStatus());
        CpsRebateAccountDO account = lockOrCreateAccount(freeze.getMemberId());
        replay = replay(businessType, idempotencyKey);
        if (replay != null) return replay;
        long amountCent = freezeAmountCent(freeze);
        Balance before = balance(account);
        if (before.frozen < amountCent) throw new IllegalStateException("账户冻结余额不足");
        if (before.available > 0L && before.debt > 0L) {
            throw new IllegalStateException("账户可用余额与欠款同时存在，需先完成资产对账");
        }
        if (deduct && before.debt > 0L) {
            throw new IllegalStateException("兑换冻结期间产生欠款，不能确认扣减");
        }
        long repaid = deduct ? 0L : repayOutstandingDebt(freeze.getMemberId(), Math.min(amountCent, before.debt));
        Balance after = new Balance(before.available + (deduct ? 0L : amountCent - repaid),
                before.frozen - amountCent, before.debt - repaid);
        persistAccount(account, after, 0L);
        markFreeze(freeze, deduct ? CpsFreezeStatusEnum.DEDUCTED.getStatus()
                : CpsFreezeStatusEnum.UNFREEZED.getStatus(), deduct ? null : LocalDateTime.now(), null);
        CpsRebateAssetLedgerDO ledger = appendLedger(freeze.getMemberId(), businessType,
                String.valueOf(freezeRecordId), null, null, idempotencyKey, before, after, context);
        return result(ledger, freezeRecordId, false);
    }

    private CpsRebateAssetResult changeWithdrawalFreeze(Long freezeRecordId, String idempotencyKey,
                                                          CpsAssetOperatorContext context, boolean deduct) {
        String businessType = deduct ? WITHDRAWAL_DEDUCT : WITHDRAWAL_UNFREEZE;
        CpsRebateAssetResult replay = replay(businessType, idempotencyKey);
        if (replay != null) return replay;
        policyService.assertWritable();
        CpsFreezeRecordDO freeze = requireNonNull(freezeRecordMapper.selectForUpdateById(freezeRecordId),
                "提现冻结记录不存在: " + freezeRecordId);
        requireBusinessAndStatus(freeze, WITHDRAWAL, CpsFreezeStatusEnum.FROZEN.getStatus());
        CpsRebateAccountDO account = lockOrCreateAccount(freeze.getMemberId());
        replay = replay(businessType, idempotencyKey);
        if (replay != null) return replay;
        long amountCent = freezeAmountCent(freeze);
        Balance before = balance(account);
        if (before.frozen < amountCent) throw new IllegalStateException("账户冻结余额不足");
        if (before.available > 0L && before.debt > 0L) {
            throw new IllegalStateException("账户可用余额与欠款同时存在，需先完成资产对账");
        }
        long repaid = deduct ? 0L : repayOutstandingDebt(freeze.getMemberId(), Math.min(amountCent, before.debt));
        Balance after = new Balance(before.available + (deduct ? 0L : amountCent - repaid),
                before.frozen - amountCent, before.debt - repaid);
        persistAccount(account, after, 0L, deduct ? amountCent : 0L);
        markFreeze(freeze, deduct ? CpsFreezeStatusEnum.DEDUCTED.getStatus()
                : CpsFreezeStatusEnum.UNFREEZED.getStatus(), deduct ? null : LocalDateTime.now(), null);
        CpsRebateAssetLedgerDO ledger = appendLedger(freeze.getMemberId(), businessType,
                String.valueOf(freezeRecordId), null, null, idempotencyKey, before, after, context);
        return result(ledger, freezeRecordId, false);
    }

    private CpsFreezeRecordDO validateExchangeFreezeReplay(CpsRebateAssetLedgerDO ledger,
                                                            Long memberId, long amountCent) {
        CpsFreezeRecordDO freeze = requireNonNull(freezeRecordMapper.selectById(ledger.getBusinessId()),
                "兑换幂等流水对应的冻结记录不存在: " + ledger.getBusinessId());
        if (!memberId.equals(freeze.getMemberId()) || freezeAmountCent(freeze) != amountCent) {
            throw new IllegalStateException("幂等键已用于其他会员或金额的兑换请求");
        }
        return freeze;
    }

    private CpsFreezeRecordDO validateWithdrawalFreezeReplay(CpsRebateAssetLedgerDO ledger,
                                                               Long memberId, long amountCent, String businessId) {
        CpsFreezeRecordDO freeze = requireNonNull(freezeRecordMapper.selectById(ledger.getBusinessId()),
                "提现幂等流水对应的冻结记录不存在: " + ledger.getBusinessId());
        if (!memberId.equals(freeze.getMemberId()) || freezeAmountCent(freeze) != amountCent
                || !businessId.equals(freeze.getBusinessId())) {
            throw new IllegalStateException("幂等键已用于其他提现请求");
        }
        return freeze;
    }

    private CpsRebateAccountDO lockOrCreateAccount(Long memberId) {
        requirePositive(memberId, "会员ID");
        CpsRebateAccountDO account = accountMapper.selectForUpdateByMemberId(memberId);
        if (account != null) return account;
        CpsRebateAccountDO created = CpsRebateAccountDO.builder().memberId(memberId)
                .totalRebate(BigDecimal.ZERO).availableBalance(BigDecimal.ZERO).frozenBalance(BigDecimal.ZERO)
                .debtBalance(BigDecimal.ZERO).withdrawnAmount(BigDecimal.ZERO).status(1).version(0).build();
        try {
            accountMapper.insert(created);
            return created;
        } catch (DuplicateKeyException duplicate) {
            CpsRebateAccountDO concurrent = accountMapper.selectForUpdateByMemberId(memberId);
            if (concurrent == null) throw duplicate;
            return concurrent;
        }
    }

    private Balance balance(CpsRebateAccountDO account) {
        return new Balance(moneyConverter.yuanToCent(zero(account.getAvailableBalance())),
                moneyConverter.yuanToCent(zero(account.getFrozenBalance())),
                moneyConverter.yuanToCent(zero(account.getDebtBalance())));
    }

    private void persistAccount(CpsRebateAccountDO account, Balance after, long totalChangeCent) {
        persistAccount(account, after, totalChangeCent, 0L);
    }

    private void persistAccount(CpsRebateAccountDO account, Balance after, long totalChangeCent,
                                long withdrawnChangeCent) {
        CpsRebateAccountDO update = CpsRebateAccountDO.builder().id(account.getId())
                .availableBalance(moneyConverter.centToYuan(after.available))
                .frozenBalance(moneyConverter.centToYuan(after.frozen))
                .debtBalance(moneyConverter.centToYuan(after.debt))
                .totalRebate(zero(account.getTotalRebate()).add(moneyConverter.centToYuan(totalChangeCent))
                        .max(BigDecimal.ZERO))
                .withdrawnAmount(zero(account.getWithdrawnAmount())
                        .add(moneyConverter.centToYuan(withdrawnChangeCent)))
                .version(account.getVersion()).build();
        if (accountMapper.updateById(update) != 1) {
            throw new IllegalStateException("返利账户并发更新失败: " + account.getMemberId());
        }
    }

    private long repayOutstandingDebt(Long memberId, long repaymentCent) {
        long remaining = repaymentCent;
        List<CpsRebateDebtDO> debts = debtMapper.selectOutstandingForUpdateByMemberId(memberId);
        for (CpsRebateDebtDO debt : debts) {
            if (remaining == 0L) break;
            long outstanding = value(debt.getOutstandingDebtCent());
            long paid = Math.min(remaining, outstanding);
            CpsRebateDebtDO update = CpsRebateDebtDO.builder().id(debt.getId())
                    .repaidDebtCent(Math.addExact(value(debt.getRepaidDebtCent()), paid))
                    .outstandingDebtCent(outstanding - paid)
                    .status(outstanding == paid ? "PAID" : "PARTIAL").build();
            if (debtMapper.updateById(update) != 1) {
                throw new IllegalStateException("欠款并发偿还失败: " + debt.getId());
            }
            remaining -= paid;
        }
        if (remaining != 0L) {
            throw new IllegalStateException("账户欠款余额与欠款明细不一致: memberId=" + memberId);
        }
        return repaymentCent;
    }

    private CpsRebateDebtDO createDebt(Long memberId, Long orderId, String platformOrderId,
                                        String sourceBusinessId, String idempotencyKey, long amountCent) {
        CpsRebateDebtDO debt = CpsRebateDebtDO.builder().memberId(memberId).orderId(orderId)
                .platformOrderId(platformOrderId).sourceBusinessId(sourceBusinessId).idempotencyKey(idempotencyKey)
                .originalDebtCent(amountCent).repaidDebtCent(0L).waivedDebtCent(0L).outstandingDebtCent(amountCent)
                .status("OPEN").nextReminderTime(LocalDateTime.now()).build();
        debtMapper.insert(debt);
        return debt;
    }

    private void waiveOutstandingDebt(Long memberId, long waiverCent) {
        long remaining = waiverCent;
        for (CpsRebateDebtDO debt : debtMapper.selectOutstandingForUpdateByMemberId(memberId)) {
            if (remaining == 0L) break;
            long outstanding = value(debt.getOutstandingDebtCent());
            long waived = Math.min(remaining, outstanding);
            CpsRebateDebtDO update = CpsRebateDebtDO.builder().id(debt.getId())
                    .waivedDebtCent(Math.addExact(value(debt.getWaivedDebtCent()), waived))
                    .outstandingDebtCent(outstanding - waived)
                    .status(outstanding == waived ? "WAIVED" : "PARTIAL").build();
            if (debtMapper.updateById(update) != 1) {
                throw new IllegalStateException("欠款并发减免失败: " + debt.getId());
            }
            remaining -= waived;
        }
        if (remaining != 0L) {
            throw new IllegalStateException("账户欠款余额与欠款明细不一致: memberId=" + memberId);
        }
    }

    private void createRefundRecord(CpsRebateRecordDO rebate, String idempotencyKey, long refundCent) {
        CpsRebateRecordDO refund = CpsRebateRecordDO.builder().memberId(rebate.getMemberId())
                .orderId(rebate.getOrderId()).platformCode(rebate.getPlatformCode())
                .platformOrderId(rebate.getPlatformOrderId()).itemId(rebate.getItemId()).itemTitle(rebate.getItemTitle())
                .orderAmount(rebate.getOrderAmount()).commissionAmount(rebate.getCommissionAmount())
                .rebateRate(rebate.getRebateRate()).rebateAmount(moneyConverter.centToYuan(-refundCent))
                .rebateType(CpsRebateTypeEnum.REFUND.getType()).splitRole(null).idempotencyKey(idempotencyKey).rebateStatus(CpsRebateStatusEnum.REFUNDED.getStatus())
                .precedingRebateId(rebate.getId()).remark("订单退款由统一资产服务冲正，幂等键=" + idempotencyKey).build();
        rebateRecordMapper.insert(refund);
        CpsRebateRecordDO original = new CpsRebateRecordDO();
        original.setId(rebate.getId());
        original.setRebateStatus(CpsRebateStatusEnum.REFUNDED.getStatus());
        rebateRecordMapper.updateById(original);
    }

    private void markOriginalRebateReceived(Long orderId, LocalDateTime receivedAt) {
        if (orderId == null) return;
        CpsRebateRecordDO rebate = rebateRecordMapper.selectByOrderIdTypeAndRole(orderId, CpsRebateTypeEnum.REBATE.getType(), "SELF");
        if (rebate != null) {
            CpsRebateRecordDO update = new CpsRebateRecordDO();
            update.setId(rebate.getId());
            update.setRebateStatus(CpsRebateStatusEnum.RECEIVED.getStatus());
            rebateRecordMapper.updateById(update);
        }
        int updated = orderMapper.markRebateReceived(orderId, receivedAt);
        if (updated == 0) {
            CpsOrderDO current = orderMapper.selectById(orderId);
            if (current == null || !CpsOrderStatusEnum.REBATE_RECEIVED.getStatus().equals(current.getOrderStatus())) {
                throw new IllegalStateException("订单返利到账状态回写失败: " + orderId);
            }
        }
    }

    private void markFreeze(CpsFreezeRecordDO freeze, String status, LocalDateTime actualUnfreezeTime,
                            CpsAssetOperatorContext manualContext) {
        CpsFreezeRecordDO update = CpsFreezeRecordDO.builder().id(freeze.getId()).status(status)
                .actualUnfreezeTime(actualUnfreezeTime)
                .manualUnfreezeReason(manualContext == null ? null : manualContext.reason())
                .manualUnfreezeOperatorId(manualContext == null ? null : manualContext.operatorId())
                .build();
        if (freezeRecordMapper.updateById(update) != 1) {
            throw new IllegalStateException("冻结记录并发更新失败: " + freeze.getId());
        }
    }

    private CpsRebateAssetLedgerDO appendLedger(Long memberId, String businessType, String businessId,
                                                 Long orderId, String platformOrderId, String idempotencyKey,
                                                 Balance before, Balance after, CpsAssetOperatorContext context) {
        CpsRebateAssetLedgerDO ledger = CpsRebateAssetLedgerDO.builder().memberId(memberId)
                .sourceSystem("AgenticCPS").businessType(businessType).businessId(businessId)
                .orderId(orderId).platformOrderId(platformOrderId).idempotencyKey(idempotencyKey)
                .availableChangeCent(after.available - before.available)
                .frozenChangeCent(after.frozen - before.frozen).debtChangeCent(after.debt - before.debt)
                .availableBeforeCent(before.available).availableAfterCent(after.available)
                .frozenBeforeCent(before.frozen).frozenAfterCent(after.frozen)
                .debtBeforeCent(before.debt).debtAfterCent(after.debt)
                .operatorType(context.operatorType()).operatorId(context.operatorId()).reason(context.reason()).build();
        if(ledgerMapper.insert(ledger)!=1) throw new IllegalStateException("ASSET_LEDGER_COMMIT_FAILED");
        return ledger;
    }

    private CpsRebateAssetResult replay(String businessType, String idempotencyKey) {
        requireText(idempotencyKey, "幂等键");
        CpsRebateAssetLedgerDO ledger = ledgerMapper.selectByBusinessAndIdempotencyKey(businessType, idempotencyKey);
        return ledger == null ? null : result(ledger, parseLong(ledger.getBusinessId()), true);
    }

    private CpsRebateAssetResult result(CpsRebateAssetLedgerDO ledger, Long businessRecordId, boolean replay) {
        return new CpsRebateAssetResult(ledger.getId(), businessRecordId,
                value(ledger.getAvailableAfterCent()), value(ledger.getFrozenAfterCent()),
                value(ledger.getDebtAfterCent()), replay);
    }

    private long freezeAmountCent(CpsFreezeRecordDO freeze) {
        long amountCent = freeze.getAmountCent() != null && freeze.getAmountCent() > 0
                ? freeze.getAmountCent() : moneyConverter.yuanToCent(freeze.getFreezeAmount());
        requirePositive(amountCent, "冻结金额");
        return amountCent;
    }

    private void requireBusinessAndStatus(CpsFreezeRecordDO freeze, String businessType, String status) {
        if (!businessType.equals(freeze.getBusinessType()) || !status.equals(freeze.getStatus())) {
            throw new IllegalStateException("冻结记录业务类型或状态不允许当前操作: " + freeze.getId());
        }
    }

    private static LocalDateTime later(LocalDateTime first, LocalDateTime second) {
        if (first == null) return second;
        if (second == null) return first;
        return first.isAfter(second) ? first : second;
    }

    private static BigDecimal zero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static long value(Long value) {
        return value == null ? 0L : value;
    }

    private static Long parseLong(String value) {
        if (!StringUtils.hasText(value)) return null;
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static <T> T requireNonNull(T value, String message) {
        if (value == null) throw new IllegalStateException(message);
        return value;
    }

    private static void requireText(String value, String name) {
        if (!StringUtils.hasText(value)) throw new IllegalArgumentException(name + "不能为空");
    }

    private static void requirePositive(long value, String name) {
        if (value <= 0L) throw new IllegalArgumentException(name + "必须大于0");
    }

    private record Balance(long available, long frozen, long debt) {
        private Balance {
            if (available < 0L || frozen < 0L || debt < 0L) {
                throw new IllegalStateException("资产余额不能为负数");
            }
        }
    }
}
