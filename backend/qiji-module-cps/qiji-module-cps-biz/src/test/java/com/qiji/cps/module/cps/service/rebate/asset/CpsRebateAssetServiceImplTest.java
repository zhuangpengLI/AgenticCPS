package com.qiji.cps.module.cps.service.rebate.asset;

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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CpsRebateAssetServiceImplTest {
    @org.junit.jupiter.api.BeforeEach
    void ledgerWritesMustBeAcknowledged() {
        lenient().when(ledgerMapper.insert(any(CpsRebateAssetLedgerDO.class))).thenAnswer(i -> {
            ((CpsRebateAssetLedgerDO)i.getArgument(0)).setId(901L); return 1;
        });
    }

    @InjectMocks
    private CpsRebateAssetServiceImpl service;

    @Mock private CpsOrderMapper orderMapper;
    @Mock private CpsRebateRecordMapper rebateRecordMapper;
    @Mock private CpsRebateAccountMapper accountMapper;
    @Mock private CpsFreezeRecordMapper freezeRecordMapper;
    @Mock private CpsRebateAssetLedgerMapper ledgerMapper;
    @Mock private CpsRebateDebtMapper debtMapper;
    @Mock private CpsFreezeService freezeService;
    @Mock private CpsRebateAssetPolicyService policyService;
    @Spy private CpsMoneyConverter moneyConverter = new CpsMoneyConverter();

    @Test
    void splitCreditAndFreezeCannotBypassQuarantinedOrder() {
        when(orderMapper.selectForUpdateById(22L)).thenReturn(CpsOrderDO.builder().id(22L)
                .memberId(33L).attributionStatus("CONFLICT").build());
        assertThrows(IllegalStateException.class,()->service.creditSplitRebate(44L,22L,"P22",
                "SPLIT_L1","split-22",100L,"split-credit-blocked"));
        assertThrows(IllegalStateException.class,()->service.createSplitRebateFreeze(44L,22L,"P22",
                "SPLIT_L1","split-22",100L,15,"split-freeze-blocked"));
        verifyNoInteractions(accountMapper,freezeRecordMapper,debtMapper);
    }

    @Test
    void reverseOrderRebate_usesSelfAllocationEvenWhenParentIsReturnedFirst() {
        CpsRebateRecordDO self=CpsRebateRecordDO.builder().id(11L).orderId(22L).memberId(33L)
                .rebateType(CpsRebateTypeEnum.REBATE.getType()).splitRole("SELF").rebateAmount(new BigDecimal("10.00"))
                .rebateStatus(CpsRebateStatusEnum.RECEIVED.getStatus()).build();
        CpsRebateRecordDO parent=CpsRebateRecordDO.builder().id(12L).orderId(22L).memberId(44L)
                .rebateType(CpsRebateTypeEnum.REBATE.getType()).splitRole("PARENT_L1").rebateAmount(new BigDecimal("2.00"))
                .rebateStatus(CpsRebateStatusEnum.RECEIVED.getStatus()).build();
        when(orderMapper.selectForUpdateById(22L)).thenReturn(CpsOrderDO.builder().id(22L).memberId(33L).build());
        when(rebateRecordMapper.selectListByOrderId(22L)).thenReturn(List.of(parent,self));
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L,1000,0,0));
        when(accountMapper.selectForUpdateByMemberId(44L)).thenReturn(account(44L,200,0,0));
        when(accountMapper.updateById(any(CpsRebateAccountDO.class))).thenReturn(1);
        assertEquals(0L,service.reverseOrderRebate(22L,"refund-self-selection").availableBalanceCent());
        verify(ledgerMapper).insert(argThat((CpsRebateAssetLedgerDO event)->
                Long.valueOf(33L).equals(event.getMemberId()) && event.getAvailableChangeCent()==-1000L));
        verify(ledgerMapper).insert(argThat((CpsRebateAssetLedgerDO event)->
                Long.valueOf(44L).equals(event.getMemberId()) && event.getAvailableChangeCent()==-200L));
        verify(rebateRecordMapper,never()).selectByOrderIdAndType(any(),any());
    }

    @Test
    void reverseOrderRebate_refusesAllocationBelongingToAnotherMember() {
        when(orderMapper.selectForUpdateById(22L)).thenReturn(CpsOrderDO.builder().id(22L).memberId(33L).build());
        when(rebateRecordMapper.selectListByOrderId(22L)).thenReturn(List.of(CpsRebateRecordDO.builder()
                .id(11L).orderId(22L).memberId(99L).rebateType(CpsRebateTypeEnum.REBATE.getType()).splitRole("SELF")
                .rebateAmount(new BigDecimal("10.00")).build()));
        assertThrows(IllegalStateException.class,()->service.reverseOrderRebate(22L,"mismatched-self"));
        verifyNoInteractions(accountMapper,freezeRecordMapper,debtMapper);
    }

    @Test
    void reconcileOrderRefund_cancellationRepaysDebtBeforeRestoringAvailableBalance() {
        CpsRebateRecordDO original=CpsRebateRecordDO.builder().id(11L).orderId(22L).memberId(33L)
                .commissionAmount(new BigDecimal("20.00")).rebateAmount(new BigDecimal("10.00"))
                .rebateType(CpsRebateTypeEnum.REBATE.getType()).rebateStatus(CpsRebateStatusEnum.RECEIVED.getStatus()).build();
        CpsRebateRecordDO earlier=CpsRebateRecordDO.builder().precedingRebateId(11L)
                .rebateType(CpsRebateTypeEnum.REFUND.getType()).rebateAmount(new BigDecimal("-5.00")).build();
        when(orderMapper.selectForUpdateById(22L)).thenReturn(CpsOrderDO.builder().id(22L).memberId(33L).build());
        when(rebateRecordMapper.selectListByOrderId(22L)).thenReturn(List.of(original,earlier));
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L,0,0,500));
        when(accountMapper.updateById(any(CpsRebateAccountDO.class))).thenReturn(1);
        when(debtMapper.selectOutstandingForUpdateByMemberId(33L)).thenReturn(List.of(CpsRebateDebtDO.builder()
                .id(90L).memberId(33L).outstandingDebtCent(500L).repaidDebtCent(0L).build()));
        when(debtMapper.updateById(any(CpsRebateDebtDO.class))).thenReturn(1);
        service.reconcileOrderRefund(22L,500L,"cancel-partial-debt");
        verify(ledgerMapper).insert(argThat((CpsRebateAssetLedgerDO event)->
                event.getDebtChangeCent()==-250L && event.getAvailableChangeCent()==0L));
        verify(debtMapper).updateById(argThat((CpsRebateDebtDO debt)->debt.getOutstandingDebtCent()==250L));
    }

    @Test
    void reverseOrderRebate_afterPartialRefundOnlyDeductsRemainingRebate() {
        when(orderMapper.selectForUpdateById(22L)).thenReturn(CpsOrderDO.builder().id(22L).memberId(33L).build());
        CpsRebateRecordDO original=CpsRebateRecordDO.builder().id(11L).orderId(22L).memberId(33L)
                .rebateType(CpsRebateTypeEnum.REBATE.getType()).rebateAmount(new BigDecimal("10.00"))
                .rebateStatus(CpsRebateStatusEnum.RECEIVED.getStatus()).build();
        CpsRebateRecordDO earlier=CpsRebateRecordDO.builder().id(12L).orderId(22L).memberId(33L)
                .rebateType(CpsRebateTypeEnum.REFUND.getType()).precedingRebateId(11L)
                .rebateAmount(new BigDecimal("-2.50")).build();
        when(rebateRecordMapper.selectListByOrderId(22L)).thenReturn(List.of(original,earlier));
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L,1000,0,0));
        when(accountMapper.updateById(any(CpsRebateAccountDO.class))).thenReturn(1);
        CpsRebateAssetResult result=service.reverseOrderRebate(22L,"full-after-partial");
        assertEquals(250L,result.availableBalanceCent());
        verify(rebateRecordMapper).insert(argThat((CpsRebateRecordDO refund)->
                new BigDecimal("-7.50").compareTo(refund.getRebateAmount())==0 && refund.getSplitRole()==null));
    }

    @Test
    void reconcileOrderRefund_reducesFrozenRemainderWithoutTouchingAvailableBalance() {
        CpsRebateRecordDO original=CpsRebateRecordDO.builder().id(11L).orderId(22L).memberId(33L)
                .platformOrderId("P22").commissionAmount(new BigDecimal("20.00"))
                .rebateAmount(new BigDecimal("10.00")).rebateType(CpsRebateTypeEnum.REBATE.getType())
                .rebateStatus(CpsRebateStatusEnum.PENDING.getStatus()).freezeRecordId(40L).build();
        CpsRebateRecordDO earlier=CpsRebateRecordDO.builder().precedingRebateId(11L)
                .rebateType(CpsRebateTypeEnum.REFUND.getType()).rebateAmount(new BigDecimal("-2.50")).build();
        when(orderMapper.selectForUpdateById(22L)).thenReturn(CpsOrderDO.builder().id(22L).memberId(33L).build());
        when(rebateRecordMapper.selectListByOrderId(22L)).thenReturn(List.of(original,earlier));
        when(freezeRecordMapper.selectForUpdateById(40L)).thenReturn(CpsFreezeRecordDO.builder().id(40L)
                .amountCent(750L).status(CpsFreezeStatusEnum.FROZEN.getStatus()).build());
        when(freezeRecordMapper.updateById(any(CpsFreezeRecordDO.class))).thenReturn(1);
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L,500,750,0));
        when(accountMapper.updateById(any(CpsRebateAccountDO.class))).thenReturn(1);
        service.reconcileOrderRefund(22L,1000L,"second-partial-frozen");
        verify(ledgerMapper).insert(argThat((CpsRebateAssetLedgerDO event)->
                event.getFrozenChangeCent()==-250L && event.getAvailableChangeCent()==0L));
        verify(freezeRecordMapper).updateById(argThat((CpsFreezeRecordDO freeze)->freeze.getAmountCent()==500L));
        verifyNoInteractions(debtMapper);
    }

    @Test
    void reconcileOrderRefund_fullRefundCancellationRestoresOriginalFreeze() {
        CpsRebateRecordDO original=CpsRebateRecordDO.builder().id(11L).orderId(22L).memberId(33L)
                .commissionAmount(new BigDecimal("20.00")).rebateAmount(new BigDecimal("10.00"))
                .rebateType(CpsRebateTypeEnum.REBATE.getType()).rebateStatus(CpsRebateStatusEnum.REFUNDED.getStatus())
                .freezeRecordId(40L).build();
        CpsRebateRecordDO earlier=CpsRebateRecordDO.builder().precedingRebateId(11L)
                .rebateType(CpsRebateTypeEnum.REFUND.getType()).rebateAmount(new BigDecimal("-10.00")).build();
        when(orderMapper.selectForUpdateById(22L)).thenReturn(CpsOrderDO.builder().id(22L).memberId(33L).build());
        when(rebateRecordMapper.selectListByOrderId(22L)).thenReturn(List.of(original,earlier));
        when(freezeRecordMapper.selectForUpdateById(40L)).thenReturn(CpsFreezeRecordDO.builder().id(40L)
                .amountCent(0L).freezeAmount(BigDecimal.ZERO).status(CpsFreezeStatusEnum.DEDUCTED.getStatus()).build());
        when(freezeRecordMapper.updateById(any(CpsFreezeRecordDO.class))).thenReturn(1);
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L,0,0,0));
        when(accountMapper.updateById(any(CpsRebateAccountDO.class))).thenReturn(1);
        service.reconcileOrderRefund(22L,0L,"cancel-full");
        verify(ledgerMapper).insert(argThat((CpsRebateAssetLedgerDO event)->
                event.getFrozenChangeCent()==1000L && event.getAvailableChangeCent()==0L));
        verify(freezeRecordMapper).updateById(argThat((CpsFreezeRecordDO freeze)->
                freeze.getAmountCent()==1000L && CpsFreezeStatusEnum.FROZEN.getStatus().equals(freeze.getStatus())));
    }

    @Test
    void releaseOrderRebate_blocksQuarantinedRefundBeforeReadingBalances() {
        CpsFreezeRecordDO freeze = CpsFreezeRecordDO.builder().id(40L).orderId(22L).memberId(33L)
                .businessType("ORDER_REBATE").status(CpsFreezeStatusEnum.FROZEN.getStatus())
                .amountCent(1000L).unfreezeTime(java.time.LocalDateTime.now().minusDays(1)).build();
        when(freezeRecordMapper.selectById(40L)).thenReturn(freeze);
        when(freezeRecordMapper.selectForUpdateById(40L)).thenReturn(freeze);
        when(orderMapper.selectForUpdateById(22L)).thenReturn(CpsOrderDO.builder().id(22L).memberId(33L)
                .refundStatus("REVIEW_REQUIRED").build());
        assertThrows(IllegalStateException.class, () -> service.releaseOrderRebate(40L,
                CpsAssetOperatorContext.system("blocked-release", "test")));
        verifyNoInteractions(accountMapper, debtMapper);
    }

    @Test
    void reconcileOrderRefund_deductsOnlyIncrementSinceEarlierPartialRefund() {
        CpsOrderDO order = CpsOrderDO.builder().id(22L).memberId(33L).build();
        CpsRebateRecordDO original = CpsRebateRecordDO.builder().id(11L).orderId(22L).memberId(33L)
                .platformOrderId("P22").commissionAmount(new BigDecimal("20.00"))
                .rebateAmount(new BigDecimal("10.00")).rebateType(CpsRebateTypeEnum.REBATE.getType())
                .rebateStatus(CpsRebateStatusEnum.RECEIVED.getStatus()).build();
        CpsRebateRecordDO earlier = CpsRebateRecordDO.builder().precedingRebateId(11L)
                .rebateType(CpsRebateTypeEnum.REFUND.getType()).rebateAmount(new BigDecimal("-2.50")).build();
        when(orderMapper.selectForUpdateById(22L)).thenReturn(order);
        when(rebateRecordMapper.selectListByOrderId(22L)).thenReturn(List.of(original, earlier));
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L, 1000, 0, 0));
        when(accountMapper.updateById(any(CpsRebateAccountDO.class))).thenReturn(1);
        service.reconcileOrderRefund(22L, 1000L, "after-sale-event-2");
        verify(ledgerMapper).insert(argThat((CpsRebateAssetLedgerDO ledger) ->
                "ORDER_REFUND_RECONCILE".equals(ledger.getBusinessType()) && ledger.getAvailableChangeCent() == -250));
        verify(rebateRecordMapper).insert(argThat((CpsRebateRecordDO refund) ->
                new BigDecimal("-2.50").compareTo(refund.getRebateAmount()) == 0 && Long.valueOf(11L).equals(refund.getPrecedingRebateId())));
    }

    @Test
    void reconcileOrderRefund_restoresOnlyCancelledPortion() {
        CpsRebateRecordDO original = CpsRebateRecordDO.builder().id(11L).orderId(22L).memberId(33L)
                .platformOrderId("P22").commissionAmount(new BigDecimal("20.00"))
                .rebateAmount(new BigDecimal("10.00")).rebateType(CpsRebateTypeEnum.REBATE.getType())
                .rebateStatus(CpsRebateStatusEnum.RECEIVED.getStatus()).build();
        CpsRebateRecordDO earlier = CpsRebateRecordDO.builder().precedingRebateId(11L)
                .rebateType(CpsRebateTypeEnum.REFUND.getType()).rebateAmount(new BigDecimal("-5.00")).build();
        when(orderMapper.selectForUpdateById(22L)).thenReturn(CpsOrderDO.builder().id(22L).memberId(33L).build());
        when(rebateRecordMapper.selectListByOrderId(22L)).thenReturn(List.of(original, earlier));
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L, 500, 0, 0));
        when(accountMapper.updateById(any(CpsRebateAccountDO.class))).thenReturn(1);
        service.reconcileOrderRefund(22L, 500L, "after-sale-cancel-1");
        verify(ledgerMapper).insert(argThat((CpsRebateAssetLedgerDO ledger) -> ledger.getAvailableChangeCent() == 250L));
        verify(rebateRecordMapper).insert(argThat((CpsRebateRecordDO refund) ->
                new BigDecimal("2.50").compareTo(refund.getRebateAmount()) == 0));
    }

    @Test
    void reconcileOrderRefund_replayNeverMutatesBalances() {
        CpsRebateRecordDO original = CpsRebateRecordDO.builder().id(11L).orderId(22L).memberId(33L)
                .commissionAmount(new BigDecimal("20.00")).rebateAmount(new BigDecimal("10.00"))
                .rebateType(CpsRebateTypeEnum.REBATE.getType()).rebateStatus(CpsRebateStatusEnum.RECEIVED.getStatus()).build();
        when(orderMapper.selectForUpdateById(22L)).thenReturn(CpsOrderDO.builder().id(22L).memberId(33L).build());
        when(rebateRecordMapper.selectListByOrderId(22L)).thenReturn(List.of(original));
        when(ledgerMapper.selectByBusinessAndIdempotencyKey("ORDER_REFUND_RECONCILE", "replay:11"))
                .thenReturn(CpsRebateAssetLedgerDO.builder().id(1L).build());
        service.reconcileOrderRefund(22L, 500L, "replay");
        verifyNoInteractions(accountMapper, freezeRecordMapper, debtMapper);
        verify(rebateRecordMapper, never()).insert(any(CpsRebateRecordDO.class));
    }

    @Test
    void reverseOrderRebateStopsBeforeAnyMoneyReadWhenTenantPolicyIsReadOnly() {
        doThrow(new IllegalStateException("只读模式")).when(policyService).assertWritable();

        assertThrows(IllegalStateException.class, () -> service.reverseOrderRebate(22L, "refund-read-only"));

        verifyNoInteractions(rebateRecordMapper, accountMapper, freezeRecordMapper, debtMapper);
    }

    @Test
    void reverseOrderRebateCreatesDebtWhenAvailableIsInsufficient() {
        when(orderMapper.selectForUpdateById(22L)).thenReturn(CpsOrderDO.builder().id(22L).memberId(33L).build());
        CpsRebateRecordDO rebate = CpsRebateRecordDO.builder()
                .id(11L).orderId(22L).memberId(33L).platformCode("taobao")
                .platformOrderId("P22").rebateAmount(new BigDecimal("10.00"))
                .rebateType(CpsRebateTypeEnum.REBATE.getType())
                .rebateStatus(CpsRebateStatusEnum.RECEIVED.getStatus()).build();
        when(ledgerMapper.selectByBusinessAndIdempotencyKey("ORDER_REFUND", "refund-22")).thenReturn(null);
        when(rebateRecordMapper.selectByOrderIdTypeAndRole(22L, CpsRebateTypeEnum.REBATE.getType(), "SELF")).thenReturn(rebate);
        when(freezeRecordMapper.selectForUpdateByBusinessId("ORDER_REBATE", "22")).thenReturn(null);
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L, 300, 0, 0));
        when(accountMapper.updateById(any(CpsRebateAccountDO.class))).thenReturn(1);

        CpsRebateAssetResult result = service.reverseOrderRebate(22L, "refund-22");

        assertEquals(0, result.availableBalanceCent());
        assertEquals(700, result.debtBalanceCent());
        ArgumentCaptor<CpsRebateDebtDO> debtCaptor = ArgumentCaptor.forClass(CpsRebateDebtDO.class);
        verify(debtMapper).insert((CpsRebateDebtDO) debtCaptor.capture());
        assertEquals(700L, debtCaptor.getValue().getOutstandingDebtCent());
        verify(ledgerMapper).insert(argThat((CpsRebateAssetLedgerDO ledger) -> ledger.getAvailableChangeCent() == -300L
                && ledger.getDebtChangeCent() == 700L));
    }

    @Test
    void createOrderRebateFreezeAllowsSettledOrderWithoutReceiptTime() {
        CpsOrderDO order = CpsOrderDO.builder().id(24L).memberId(33L).platformCode("taobao")
                .platformOrderId("P24").orderStatus(CpsOrderStatusEnum.SETTLED.getStatus())
                .settleTime(java.time.LocalDateTime.now()).build();
        CpsRebateRecordDO rebate = CpsRebateRecordDO.builder().id(25L).orderId(24L).memberId(33L)
                .rebateAmount(new BigDecimal("10.00")).build();
        when(ledgerMapper.selectByBusinessAndIdempotencyKey("ORDER_REBATE", "order-rebate:24"))
                .thenReturn(null);
        when(orderMapper.selectForUpdateById(24L)).thenReturn(order);
        when(rebateRecordMapper.selectByOrderIdTypeAndRole(24L, CpsRebateTypeEnum.REBATE.getType(), "SELF"))
                .thenReturn(rebate);
        when(moneyConverter.yuanToCent(new BigDecimal("10.00"))).thenReturn(1000L);
        when(freezeService.getActiveConfig("taobao", 1000L))
                .thenReturn(com.qiji.cps.module.cps.dal.dataobject.freeze.CpsFreezeConfigDO.builder()
                        .id(26L).unfreezeDays(15).build());
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L, 0, 0, 0));
        when(accountMapper.updateById(any(CpsRebateAccountDO.class))).thenReturn(1);
        when(freezeRecordMapper.selectForUpdateByBusinessId("ORDER_REBATE", "24")).thenReturn(null);

        CpsFreezeRecordDO freeze = service.createOrderRebateFreeze(24L, "order-rebate:24");

        assertEquals(order.getSettleTime(), freeze.getEligibleTime());
        verify(freezeRecordMapper).insert(any(CpsFreezeRecordDO.class));
    }

    @Test
    void creditOrderRebateCreditsAvailableWithoutCreatingFreeze() {
        CpsOrderDO order = CpsOrderDO.builder().id(24L).memberId(33L).platformCode("taobao")
                .platformOrderId("P24").orderStatus(CpsOrderStatusEnum.SETTLED.getStatus())
                .settleTime(java.time.LocalDateTime.now()).build();
        CpsRebateRecordDO rebate = CpsRebateRecordDO.builder().id(25L).orderId(24L)
                .memberId(33L).rebateAmount(new BigDecimal("5.00"))
                .rebateStatus(CpsRebateStatusEnum.PENDING.getStatus()).build();
        when(ledgerMapper.selectByBusinessAndIdempotencyKey("ORDER_REBATE_CREDIT", "credit-24"))
                .thenReturn(null);
        when(orderMapper.selectForUpdateById(24L)).thenReturn(order);
        when(rebateRecordMapper.selectByOrderIdTypeAndRole(24L, CpsRebateTypeEnum.REBATE.getType(), "SELF"))
                .thenReturn(rebate);
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L, 0, 0, 0));
        when(accountMapper.updateById(any(CpsRebateAccountDO.class))).thenReturn(1);
        when(rebateRecordMapper.updateById(any(CpsRebateRecordDO.class))).thenReturn(1);
        when(orderMapper.markDirectRebateReceived(eq(24L), any(), eq(new BigDecimal("5.00"))))
                .thenReturn(1);

        CpsRebateAssetResult result = service.creditOrderRebate(24L, "credit-24");

        assertEquals(500, result.availableBalanceCent());
        assertEquals(0, result.frozenBalanceCent());
        verify(freezeRecordMapper, never()).insert(any(CpsFreezeRecordDO.class));
        verify(rebateRecordMapper).updateById(argThat((CpsRebateRecordDO update) ->
                CpsRebateStatusEnum.RECEIVED.getStatus().equals(update.getRebateStatus())));
        verify(ledgerMapper).insert(argThat((CpsRebateAssetLedgerDO ledger) ->
                ledger.getAvailableChangeCent() == 500L && ledger.getFrozenChangeCent() == 0L));
    }

    @Test
    void creditOrderRebateFailsBeforeLedgerWhenOrderStateCannotBeUpdated() {
        CpsOrderDO order = CpsOrderDO.builder().id(24L).memberId(33L).platformCode("taobao")
                .platformOrderId("P24").orderStatus(CpsOrderStatusEnum.SETTLED.getStatus())
                .settleTime(java.time.LocalDateTime.now()).build();
        CpsRebateRecordDO rebate = CpsRebateRecordDO.builder().id(25L).orderId(24L)
                .memberId(33L).rebateAmount(new BigDecimal("5.00"))
                .rebateStatus(CpsRebateStatusEnum.PENDING.getStatus()).build();
        when(orderMapper.selectForUpdateById(24L)).thenReturn(order);
        when(rebateRecordMapper.selectByOrderIdTypeAndRole(24L, CpsRebateTypeEnum.REBATE.getType(), "SELF"))
                .thenReturn(rebate);
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L, 0, 0, 0));
        when(accountMapper.updateById(any(CpsRebateAccountDO.class))).thenReturn(1);
        when(rebateRecordMapper.updateById(any(CpsRebateRecordDO.class))).thenReturn(1);
        when(orderMapper.markDirectRebateReceived(eq(24L), any(), eq(new BigDecimal("5.00"))))
                .thenReturn(0);

        assertThrows(IllegalStateException.class, () -> service.creditOrderRebate(24L, "credit-24"));
        verify(ledgerMapper, never()).insert(any(CpsRebateAssetLedgerDO.class));
    }

    @Test
    void releaseOrderRebateRepaysOldestDebtBeforeCreditingAvailable() {
        when(orderMapper.selectForUpdateById(22L)).thenReturn(CpsOrderDO.builder().id(22L).memberId(33L).orderStatus("settled").build());
        CpsFreezeRecordDO freeze = CpsFreezeRecordDO.builder()
                .id(40L).memberId(33L).orderId(22L).businessType("ORDER_REBATE")
                .businessId("22").amountCent(1000L).freezeAmount(new BigDecimal("10.00"))
                .unfreezeTime(java.time.LocalDateTime.now().minusMinutes(1))
                .status(CpsFreezeStatusEnum.FROZEN.getStatus()).build();
        CpsRebateDebtDO debt = CpsRebateDebtDO.builder()
                .id(50L).memberId(33L).originalDebtCent(700L).repaidDebtCent(0L)
                .outstandingDebtCent(700L).status("OPEN").build();
        when(ledgerMapper.selectByBusinessAndIdempotencyKey("ORDER_REBATE_RELEASE", "release-40")).thenReturn(null);
        when(freezeRecordMapper.selectById(40L)).thenReturn(freeze);
        when(freezeRecordMapper.selectForUpdateById(40L)).thenReturn(freeze);
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L, 0, 1000, 700));
        when(debtMapper.selectOutstandingForUpdateByMemberId(33L)).thenReturn(List.of(debt));
        when(debtMapper.updateById(any(CpsRebateDebtDO.class))).thenReturn(1);
        when(accountMapper.updateById(any(CpsRebateAccountDO.class))).thenReturn(1);
        when(freezeRecordMapper.updateById(any(CpsFreezeRecordDO.class))).thenReturn(1);
        when(orderMapper.markRebateReceived(eq(22L), any())).thenReturn(1);

        CpsRebateAssetResult result = service.releaseOrderRebate(40L,
                CpsAssetOperatorContext.system("release-40", "scheduled release"));

        assertEquals(300, result.availableBalanceCent());
        assertEquals(0, result.frozenBalanceCent());
        assertEquals(0, result.debtBalanceCent());
        verify(debtMapper).updateById(argThat((CpsRebateDebtDO updated) -> updated.getOutstandingDebtCent() == 0L
                && "PAID".equals(updated.getStatus())));
        verify(ledgerMapper).insert(argThat((CpsRebateAssetLedgerDO ledger) -> ledger.getAvailableChangeCent() == 300L
                && ledger.getFrozenChangeCent() == -1000L
                && ledger.getDebtChangeCent() == -700L));
        var locks=inOrder(freezeRecordMapper,orderMapper,accountMapper);
        locks.verify(freezeRecordMapper).selectById(40L);
        locks.verify(orderMapper).selectForUpdateById(22L);
        locks.verify(freezeRecordMapper).selectForUpdateById(40L);
        locks.verify(accountMapper).selectForUpdateByMemberId(33L);
        verify(orderMapper).markRebateReceived(eq(22L), any());
    }

    @Test
    void releaseOrderRebateFallsBackToLegacyYuanAmountWhenCentColumnIsZero() {
        when(orderMapper.selectForUpdateById(23L)).thenReturn(CpsOrderDO.builder().id(23L).memberId(33L).orderStatus("settled").build());
        CpsFreezeRecordDO freeze = CpsFreezeRecordDO.builder()
                .id(41L).memberId(33L).orderId(23L).businessType("ORDER_REBATE")
                .businessId("23").amountCent(0L).freezeAmount(new BigDecimal("10.00"))
                .unfreezeTime(java.time.LocalDateTime.now().minusMinutes(1))
                .status(CpsFreezeStatusEnum.FROZEN.getStatus()).build();
        when(ledgerMapper.selectByBusinessAndIdempotencyKey("ORDER_REBATE_RELEASE", "release-legacy-41"))
                .thenReturn(null);
        when(freezeRecordMapper.selectById(41L)).thenReturn(freeze);
        when(freezeRecordMapper.selectForUpdateById(41L)).thenReturn(freeze);
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L, 0, 1000, 0));
        when(accountMapper.updateById(any(CpsRebateAccountDO.class))).thenReturn(1);
        when(freezeRecordMapper.updateById(any(CpsFreezeRecordDO.class))).thenReturn(1);
        when(orderMapper.markRebateReceived(eq(23L), any())).thenReturn(1);

        CpsRebateAssetResult result = service.releaseOrderRebate(41L,
                CpsAssetOperatorContext.system("release-legacy-41", "legacy release"));

        assertEquals(1000, result.availableBalanceCent());
        assertEquals(0, result.frozenBalanceCent());
        verify(ledgerMapper).insert(argThat((CpsRebateAssetLedgerDO ledger) ->
                ledger.getAvailableChangeCent() == 1000L && ledger.getFrozenChangeCent() == -1000L));
    }

    @Test
    void repeatedIdempotencyKeyReturnsOriginalBalancesWithoutMutatingAccount() {
        CpsRebateAssetLedgerDO prior = CpsRebateAssetLedgerDO.builder()
                .businessType("ORDER_REFUND").idempotencyKey("same-key")
                .availableAfterCent(125L).frozenAfterCent(0L).debtAfterCent(75L).build();
        when(ledgerMapper.selectByBusinessAndIdempotencyKey("ORDER_REFUND", "same-key")).thenReturn(prior);

        CpsRebateAssetResult result = service.reverseOrderRebate(22L, "same-key");

        assertEquals(125, result.availableBalanceCent());
        assertEquals(75, result.debtBalanceCent());
        verifyNoInteractions(accountMapper, rebateRecordMapper, freezeRecordMapper, debtMapper);
        verify(ledgerMapper, never()).insert(any(CpsRebateAssetLedgerDO.class));
    }

    @Test
    void unfreezeExchangeAssetRepaysNewDebtBeforeRestoringAvailableBalance() {
        CpsFreezeRecordDO freeze = CpsFreezeRecordDO.builder()
                .id(60L).memberId(33L).businessType("TOKEN_EXCHANGE").businessId("CPSX60")
                .amountCent(1000L).freezeAmount(new BigDecimal("10.00"))
                .status(CpsFreezeStatusEnum.FROZEN.getStatus()).build();
        CpsRebateDebtDO debt = CpsRebateDebtDO.builder()
                .id(61L).memberId(33L).originalDebtCent(400L).repaidDebtCent(0L)
                .outstandingDebtCent(400L).status("OPEN").build();
        when(ledgerMapper.selectByBusinessAndIdempotencyKey("TOKEN_EXCHANGE_UNFREEZE", "unfreeze-60"))
                .thenReturn(null);
        when(freezeRecordMapper.selectForUpdateById(60L)).thenReturn(freeze);
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L, 0, 1000, 400));
        when(debtMapper.selectOutstandingForUpdateByMemberId(33L)).thenReturn(List.of(debt));
        when(debtMapper.updateById(any(CpsRebateDebtDO.class))).thenReturn(1);
        when(accountMapper.updateById(any(CpsRebateAccountDO.class))).thenReturn(1);
        when(freezeRecordMapper.updateById(any(CpsFreezeRecordDO.class))).thenReturn(1);

        CpsRebateAssetResult result = service.unfreezeExchangeAsset(60L, "unfreeze-60",
                CpsAssetOperatorContext.system("unfreeze-60", "exchange failed"));

        assertEquals(600L, result.availableBalanceCent());
        assertEquals(0L, result.frozenBalanceCent());
        assertEquals(0L, result.debtBalanceCent());
        verify(debtMapper).updateById(argThat((CpsRebateDebtDO updated) ->
                updated.getOutstandingDebtCent() == 0L && "PAID".equals(updated.getStatus())));
        verify(ledgerMapper).insert(argThat((CpsRebateAssetLedgerDO ledger) ->
                ledger.getAvailableChangeCent() == 600L
                        && ledger.getFrozenChangeCent() == -1000L
                        && ledger.getDebtChangeCent() == -400L));
    }

    @Test
    void confirmExchangeDeductRejectsWhenDebtAppearsAfterFreeze() {
        CpsFreezeRecordDO freeze = CpsFreezeRecordDO.builder()
                .id(70L).memberId(33L).businessType("TOKEN_EXCHANGE").businessId("CPSX70")
                .amountCent(1000L).freezeAmount(new BigDecimal("10.00"))
                .status(CpsFreezeStatusEnum.FROZEN.getStatus()).build();
        when(ledgerMapper.selectByBusinessAndIdempotencyKey("TOKEN_EXCHANGE_DEDUCT", "deduct-70"))
                .thenReturn(null);
        when(freezeRecordMapper.selectForUpdateById(70L)).thenReturn(freeze);
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L, 0, 1000, 400));

        assertThrows(IllegalStateException.class, () -> service.confirmExchangeDeduct(70L, "deduct-70",
                CpsAssetOperatorContext.system("deduct-70", "confirm exchange")));

        verify(accountMapper, never()).updateById(any(CpsRebateAccountDO.class));
        verify(freezeRecordMapper, never()).updateById(any(CpsFreezeRecordDO.class));
        verify(ledgerMapper, never()).insert(any(CpsRebateAssetLedgerDO.class));
    }

    @Test
    void freezeExchangeReplayRejectsDifferentMember() {
        CpsRebateAssetLedgerDO prior = CpsRebateAssetLedgerDO.builder()
                .businessType("TOKEN_EXCHANGE").businessId("80").idempotencyKey("exchange-replay")
                .memberId(33L).frozenChangeCent(1000L).build();
        CpsFreezeRecordDO freeze = CpsFreezeRecordDO.builder()
                .id(80L).memberId(33L).businessType("TOKEN_EXCHANGE").businessId("CPSX80")
                .amountCent(1000L).freezeAmount(new BigDecimal("10.00"))
                .status(CpsFreezeStatusEnum.FROZEN.getStatus()).build();
        when(ledgerMapper.selectByBusinessAndIdempotencyKey("TOKEN_EXCHANGE", "exchange-replay"))
                .thenReturn(prior);
        when(freezeRecordMapper.selectById("80")).thenReturn(freeze);

        assertThrows(IllegalStateException.class, () -> service.freezeAvailableForExchange(
                34L, 1000L, "CPSX80", "exchange-replay",
                CpsAssetOperatorContext.system("exchange-replay", "replay")));
    }

    @Test
    void freezeExchangeReplayRejectsDifferentAmount() {
        CpsRebateAssetLedgerDO prior = CpsRebateAssetLedgerDO.builder()
                .businessType("TOKEN_EXCHANGE").businessId("81").idempotencyKey("exchange-replay-amount")
                .memberId(33L).frozenChangeCent(1000L).build();
        CpsFreezeRecordDO freeze = CpsFreezeRecordDO.builder()
                .id(81L).memberId(33L).businessType("TOKEN_EXCHANGE").businessId("CPSX81")
                .amountCent(1000L).freezeAmount(new BigDecimal("10.00"))
                .status(CpsFreezeStatusEnum.FROZEN.getStatus()).build();
        when(ledgerMapper.selectByBusinessAndIdempotencyKey("TOKEN_EXCHANGE", "exchange-replay-amount"))
                .thenReturn(prior);
        when(freezeRecordMapper.selectById("81")).thenReturn(freeze);

        assertThrows(IllegalStateException.class, () -> service.freezeAvailableForExchange(
                33L, 900L, "CPSX81", "exchange-replay-amount",
                CpsAssetOperatorContext.system("exchange-replay-amount", "replay")));
    }

    @Test
    void freezeWithdrawalRejectsDebtAndDoesNotMutateAccount() {
        when(ledgerMapper.selectByBusinessAndIdempotencyKey("WITHDRAWAL", "withdraw-1")).thenReturn(null);
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L, 1000, 0, 200));

        assertThrows(IllegalStateException.class, () -> service.freezeAvailableForWithdrawal(
                33L, 1000L, "W1", "withdraw-1",
                CpsAssetOperatorContext.member(33L, "withdraw-1", "申请提现")));

        verify(accountMapper, never()).updateById(any(CpsRebateAccountDO.class));
        verify(freezeRecordMapper, never()).insert(any(CpsFreezeRecordDO.class));
        verify(ledgerMapper, never()).insert(any(CpsRebateAssetLedgerDO.class));
    }

    @Test
    void withdrawalFreezeUnfreezeAndDeductUseDedicatedLedgerTypes() {
        when(ledgerMapper.selectByBusinessAndIdempotencyKey("WITHDRAWAL", "withdraw-2")).thenReturn(null);
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L, 2000, 0, 0));
        when(accountMapper.updateById(any(CpsRebateAccountDO.class))).thenReturn(1);

        CpsFreezeRecordDO freeze = service.freezeAvailableForWithdrawal(33L, 1000L, "W2", "withdraw-2",
                CpsAssetOperatorContext.member(33L, "withdraw-2", "申请提现"));
        assertEquals("WITHDRAWAL", freeze.getBusinessType());
        verify(ledgerMapper).insert(argThat((CpsRebateAssetLedgerDO ledger) ->
                "WITHDRAWAL".equals(ledger.getBusinessType())
                        && ledger.getAvailableChangeCent() == -1000L
                        && ledger.getFrozenChangeCent() == 1000L));
    }

    @Test
    void confirmWithdrawalDeductRemovesFrozenAndIncrementsWithdrawnTotal() {
        CpsFreezeRecordDO freeze = CpsFreezeRecordDO.builder().id(90L).memberId(33L)
                .businessType("WITHDRAWAL").businessId("W90").amountCent(1000L)
                .status(CpsFreezeStatusEnum.FROZEN.getStatus()).build();
        when(ledgerMapper.selectByBusinessAndIdempotencyKey("WITHDRAWAL_DEDUCT", "deduct-w90"))
                .thenReturn(null);
        when(freezeRecordMapper.selectForUpdateById(90L)).thenReturn(freeze);
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L, 0, 1000, 0));
        when(accountMapper.updateById(any(CpsRebateAccountDO.class))).thenReturn(1);
        when(freezeRecordMapper.updateById(any(CpsFreezeRecordDO.class))).thenReturn(1);

        CpsRebateAssetResult result = service.confirmWithdrawalDeduct(90L, "deduct-w90",
                CpsAssetOperatorContext.system("deduct-w90", "withdraw success"));

        assertEquals(0L, result.frozenBalanceCent());
        verify(accountMapper).updateById(argThat((CpsRebateAccountDO update) ->
                new BigDecimal("10.00").equals(update.getWithdrawnAmount())));
        verify(ledgerMapper).insert(argThat((CpsRebateAssetLedgerDO ledger) ->
                "WITHDRAWAL_DEDUCT".equals(ledger.getBusinessType())
                        && ledger.getFrozenChangeCent() == -1000L));
    }

    @Test
    void confirmWithdrawalDeductKeepsDebtCreatedAfterExternalPayment() {
        CpsFreezeRecordDO freeze = CpsFreezeRecordDO.builder().id(93L).memberId(33L)
                .businessType("WITHDRAWAL").businessId("W93").amountCent(1000L)
                .status(CpsFreezeStatusEnum.FROZEN.getStatus()).build();
        when(ledgerMapper.selectByBusinessAndIdempotencyKey("WITHDRAWAL_DEDUCT", "deduct-w93"))
                .thenReturn(null);
        when(freezeRecordMapper.selectForUpdateById(93L)).thenReturn(freeze);
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L, 0, 1000, 400));
        when(accountMapper.updateById(any(CpsRebateAccountDO.class))).thenReturn(1);
        when(freezeRecordMapper.updateById(any(CpsFreezeRecordDO.class))).thenReturn(1);

        CpsRebateAssetResult result = service.confirmWithdrawalDeduct(93L, "deduct-w93",
                CpsAssetOperatorContext.system("deduct-w93", "Pay already succeeded"));

        assertEquals(0L, result.frozenBalanceCent());
        assertEquals(400L, result.debtBalanceCent());
    }

    @Test
    void failedWithdrawalUnfreezeRepaysDebtBeforeRestoringAvailable() {
        CpsFreezeRecordDO freeze = CpsFreezeRecordDO.builder().id(91L).memberId(33L)
                .businessType("WITHDRAWAL").businessId("W91").amountCent(1000L)
                .status(CpsFreezeStatusEnum.FROZEN.getStatus()).build();
        CpsRebateDebtDO debt = CpsRebateDebtDO.builder().id(92L).memberId(33L)
                .originalDebtCent(400L).repaidDebtCent(0L).outstandingDebtCent(400L).status("OPEN").build();
        when(ledgerMapper.selectByBusinessAndIdempotencyKey("WITHDRAWAL_UNFREEZE", "unfreeze-w91"))
                .thenReturn(null);
        when(freezeRecordMapper.selectForUpdateById(91L)).thenReturn(freeze);
        when(accountMapper.selectForUpdateByMemberId(33L)).thenReturn(account(33L, 0, 1000, 400));
        when(debtMapper.selectOutstandingForUpdateByMemberId(33L)).thenReturn(List.of(debt));
        when(debtMapper.updateById(any(CpsRebateDebtDO.class))).thenReturn(1);
        when(accountMapper.updateById(any(CpsRebateAccountDO.class))).thenReturn(1);
        when(freezeRecordMapper.updateById(any(CpsFreezeRecordDO.class))).thenReturn(1);

        CpsRebateAssetResult result = service.unfreezeWithdrawalAsset(91L, "unfreeze-w91",
                CpsAssetOperatorContext.system("unfreeze-w91", "withdraw closed"));

        assertEquals(600L, result.availableBalanceCent());
        assertEquals(0L, result.debtBalanceCent());
        verify(ledgerMapper).insert(argThat((CpsRebateAssetLedgerDO ledger) ->
                "WITHDRAWAL_UNFREEZE".equals(ledger.getBusinessType())
                        && ledger.getAvailableChangeCent() == 600L
                        && ledger.getDebtChangeCent() == -400L));
    }

    private CpsRebateAccountDO account(long memberId, long availableCent, long frozenCent, long debtCent) {
        return CpsRebateAccountDO.builder()
                .id(1L).memberId(memberId)
                .availableBalance(BigDecimal.valueOf(availableCent, 2))
                .frozenBalance(BigDecimal.valueOf(frozenCent, 2))
                .debtBalance(BigDecimal.valueOf(debtCent, 2))
                .totalRebate(BigDecimal.ZERO).withdrawnAmount(BigDecimal.ZERO)
                .status(1).version(0).build();
    }
}
