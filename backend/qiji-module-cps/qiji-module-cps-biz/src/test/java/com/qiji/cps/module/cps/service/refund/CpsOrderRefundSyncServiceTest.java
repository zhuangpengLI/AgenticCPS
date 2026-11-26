package com.qiji.cps.module.cps.service.refund;

import com.qiji.cps.module.cps.client.dto.CpsOrderDTO;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderDO;
import com.qiji.cps.module.cps.dal.dataobject.refund.CpsOrderRefundEventDO;
import com.qiji.cps.module.cps.dal.dataobject.rebate.CpsRebateRecordDO;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderMapper;
import com.qiji.cps.module.cps.dal.mysql.refund.CpsOrderRefundEventMapper;
import com.qiji.cps.module.cps.dal.mysql.rebate.CpsRebateRecordMapper;
import com.qiji.cps.module.cps.service.rebate.asset.CpsRebateAssetService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDateTime;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CpsOrderRefundSyncServiceTest {
    @org.junit.jupiter.api.BeforeAll
    static void initializeLambdaMetadata() {
        var configuration=new com.baomidou.mybatisplus.core.MybatisConfiguration();
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(
                new org.apache.ibatis.builder.MapperBuilderAssistant(configuration,"refund-order-test"),CpsOrderDO.class);
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(
                new org.apache.ibatis.builder.MapperBuilderAssistant(configuration,"refund-event-test"),CpsOrderRefundEventDO.class);
    }
    @InjectMocks private CpsOrderRefundSyncService service;
    @Mock private CpsOrderMapper orderMapper;
    @Mock private CpsOrderRefundEventMapper eventMapper;
    @Mock private CpsRebateRecordMapper rebateMapper;
    @Mock private CpsRebateAssetService assetService;

    private CpsOrderDO order() {
        return CpsOrderDO.builder().id(1L).platformCode("jd").platformOrderId("LINE-1")
                .vendorCode("official").memberId(10L).orderStatus("settled").build();
    }
    private CpsOrderDTO.CpsOrderDTOBuilder evidence() {
        return CpsOrderDTO.builder().platformCode("jd").platformOrderId("LINE-1").vendorCode("official")
                .refundCommissionCent(200L).refundAmountCent(1000L).refundStatus("PARTIAL")
                .refundUpdateTime("2026-11-26 12:00:00");
    }
    @Test
    void missingClockDoesNotEraseAnActualEqualClockConflict() {
        when(orderMapper.selectForUpdateById(1L)).thenReturn(order());
        CpsOrderRefundEventDO incomplete=caseEvent(3L,0L); incomplete.setPlatformUpdateTime(null);
        when(eventMapper.selectList(any())).thenReturn(List.of(caseEvent(1L,200L),caseEvent(2L,300L),
                incomplete,caseEvent(4L,200L)));
        when(orderMapper.update(isNull(),any())).thenReturn(1);
        service.reconcileStoredCases(1L);
        verify(eventMapper).insert(argThat((CpsOrderRefundEventDO event)->"QUARANTINED".equals(event.getProcessingStatus())));
        verifyNoInteractions(assetService);
    }

    @Test
    void laterCompleteCaseEvidenceRepairsEarlierMissingClock() {
        when(orderMapper.selectForUpdateById(1L)).thenReturn(order());
        CpsOrderRefundEventDO incomplete=caseEvent(1L,0L);
        incomplete.setPlatformUpdateTime(null); incomplete.setRefundStatus("CANCELLED");
        CpsOrderRefundEventDO complete=caseEvent(2L,0L); complete.setRefundStatus("CANCELLED");
        when(eventMapper.selectList(any())).thenReturn(List.of(incomplete,complete));
        when(orderMapper.update(isNull(),any())).thenReturn(1);
        service.reconcileStoredCases(1L);
        ArgumentCaptor<CpsOrderRefundEventDO> captor=ArgumentCaptor.forClass(CpsOrderRefundEventDO.class);
        verify(eventMapper).insert((CpsOrderRefundEventDO)captor.capture());
        assertEquals("APPLIED",captor.getValue().getProcessingStatus());
        assertNull(captor.getValue().getFailureReason());
        assertEquals(LocalDateTime.of(2026,11,26,12,0),captor.getValue().getPlatformUpdateTime());
    }

    @Test
    void refusesRefundForAnotherOrderLineBeforeAnyWrite() {
        when(orderMapper.selectForUpdateById(1L)).thenReturn(order());
        assertThrows(IllegalStateException.class, () -> service.apply(1L,evidence().platformOrderId("LINE-2").build()));
        verifyNoInteractions(eventMapper,rebateMapper,assetService);
    }
    @Test
    void refusesRefundFromAnotherVendorBeforeAnyWrite() {
        when(orderMapper.selectForUpdateById(1L)).thenReturn(order());
        assertThrows(IllegalStateException.class, () -> service.apply(1L,evidence().vendorCode("other").build()));
        verifyNoInteractions(eventMapper,rebateMapper,assetService);
    }
    @Test
    void staleRefundIsJournaledButNeverChangesOrderOrMoney() {
        CpsOrderDO order=order(); order.setRefundUpdateTime(LocalDateTime.of(2026,11,26,13,0));
        when(orderMapper.selectForUpdateById(1L)).thenReturn(order);
        service.apply(1L,evidence().build());
        verify(eventMapper).insert(argThat((CpsOrderRefundEventDO event)->"IGNORED_STALE".equals(event.getProcessingStatus())));
        verify(orderMapper,never()).update(any(),any());
        verifyNoInteractions(rebateMapper,assetService);
    }
    @Test
    void equalClockCaseConflictSurvivesReplayOfEarlierValue() {
        when(orderMapper.selectForUpdateById(1L)).thenReturn(order());
        when(eventMapper.selectList(any())).thenReturn(List.of(caseEvent(1L,200L),caseEvent(2L,300L),caseEvent(3L,200L)));
        when(orderMapper.update(isNull(),any())).thenReturn(1);
        lenient().when(rebateMapper.selectByOrderIdAndType(anyLong(),anyString())).thenReturn(CpsRebateRecordDO.builder().id(1L).build());
        service.reconcileStoredCases(1L);
        ArgumentCaptor<CpsOrderRefundEventDO> captor=ArgumentCaptor.forClass(CpsOrderRefundEventDO.class);
        verify(eventMapper).insert((CpsOrderRefundEventDO)captor.capture());
        assertEquals("QUARANTINED",captor.getValue().getProcessingStatus());
        verifyNoInteractions(assetService);
    }
    private CpsOrderRefundEventDO caseEvent(Long id,long commission) {
        return CpsOrderRefundEventDO.builder().id(id).platformCode("jd").vendorCode("official")
                .platformOrderId("LINE-1").afterSaleId("CASE-1").eventMode("CASE")
                .refundStatus("COMPLETED").refundCommissionCent(commission).refundAmountCent(1000L)
                .platformUpdateTime(LocalDateTime.of(2026,11,26,12,0)).build();
    }
}
