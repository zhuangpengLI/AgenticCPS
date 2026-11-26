package com.qiji.cps.module.cps.service.order;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncBatchDO;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncWindowDO;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncBatchMapper;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncWindowMapper;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncPolicyMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class CpsOrderSyncBatchServiceImplTest {

    private CpsOrderSyncBatchServiceImpl service;

    @Mock private CpsOrderSyncBatchMapper batchMapper;
    @Mock private CpsOrderSyncWindowMapper windowMapper;
    @Mock private CpsOrderSyncPolicyMapper policyMapper;
    @Mock private CpsOrderSyncLockService lockService;
    @Mock private CpsOrderSyncWindowExecutor executor;
    @Mock private CpsOrderSyncLockService.Guard guard;
    @Mock private com.qiji.cps.module.cps.service.platform.CpsPlatformService platformService;

    @BeforeEach
    void setUp() {
        service = new CpsOrderSyncBatchServiceImpl();
        ReflectionTestUtils.setField(service, "batchMapper", batchMapper);
        ReflectionTestUtils.setField(service, "windowMapper", windowMapper);
        ReflectionTestUtils.setField(service, "policyMapper", policyMapper);
        ReflectionTestUtils.setField(service, "lockService", lockService);
        ReflectionTestUtils.setField(service, "windowExecutor", executor);
        ReflectionTestUtils.setField(service, "platformService", platformService);
        org.mockito.Mockito.lenient().when(platformService.getEnabledPlatformList()).thenReturn(List.of(
                com.qiji.cps.module.cps.dal.dataobject.platform.CpsPlatformDO.builder().platformCode("taobao").build()));
        org.mockito.Mockito.lenient().when(windowMapper.insertBatch(anyCollection(), eq(100))).thenReturn(true);
    }

    @Test
    void executeDueWindows_syncsPendingWindowAndCompletesBatch() {
        LocalDateTime start = LocalDateTime.of(2026, 9, 1, 8, 0);
        LocalDateTime end = start.plusHours(3);
        CpsOrderSyncWindowDO pending = CpsOrderSyncWindowDO.builder().id(11L).batchId(1L)
                .platformCode("taobao").vendorCode("dataoke").queryType(4)
                .windowStart(start).windowEnd(end).status("PENDING").retryCount(0).maxRetryCount(5).build();
        CpsOrderSyncBatchDO batch = CpsOrderSyncBatchDO.builder().id(1L).status("PENDING")
                .totalWindows(1).build();
        CpsOrderSyncWindowDO completed = CpsOrderSyncWindowDO.builder().id(11L).batchId(1L)
                .status("SUCCESS").build();
        when(windowMapper.selectExecutableForPlatform(any(), eq(1), eq("taobao"))).thenReturn(List.of(pending));
        when(batchMapper.selectById(1L)).thenReturn(batch);
        when(windowMapper.selectList(any(Wrapper.class))).thenReturn(List.of(completed));
        when(lockService.tryAcquire("taobao")).thenReturn(guard);
        when(windowMapper.claim(eq(11L), any(), any())).thenReturn(1);
        when(windowMapper.selectById(11L)).thenReturn(pending);

        assertEquals(1, service.executeDueWindows(1));

        verify(executor).execute(eq(pending), any(), eq(guard));
        ArgumentCaptor<CpsOrderSyncBatchDO> batchCaptor = ArgumentCaptor.forClass(CpsOrderSyncBatchDO.class);
        verify(batchMapper).update(batchCaptor.capture(), any(Wrapper.class));
        CpsOrderSyncBatchDO completedBatch = batchCaptor.getValue();
        assertEquals("SUCCESS", completedBatch.getStatus());
        assertEquals(1, completedBatch.getSuccessWindows());
    }

    @Test
    void executeDueWindows_doesNotStealLiveLease() {
        CpsOrderSyncWindowDO running = CpsOrderSyncWindowDO.builder().id(11L).batchId(1L)
                .platformCode("jd").vendorCode("official").queryType(4)
                .status("RUNNING").leaseOwner("other-instance")
                .leaseUntil(LocalDateTime.now().plusMinutes(5)).build();
        when(windowMapper.selectExecutableForPlatform(any(), eq(1), eq("taobao"))).thenReturn(List.of(running));
        org.mockito.Mockito.lenient().when(batchMapper.selectById(1L))
                .thenReturn(CpsOrderSyncBatchDO.builder().id(1L).status("RUNNING").build());
        org.mockito.Mockito.lenient().when(windowMapper.selectList(any(Wrapper.class))).thenReturn(List.of(running));
        assertEquals(0, service.executeDueWindows(1));
        org.mockito.Mockito.verifyNoInteractions(executor);
    }

    @Test
    void deleteBatch_rejectsRunningBatchAndCascadesStoppedBatch() {
        when(batchMapper.selectById(1L)).thenReturn(CpsOrderSyncBatchDO.builder().id(1L).status("RUNNING").build());
        assertThrows(IllegalStateException.class, () -> service.delete(1L));

        when(batchMapper.selectById(2L)).thenReturn(CpsOrderSyncBatchDO.builder().id(2L).status("PAUSED").build());
        service.delete(2L);

        verify(windowMapper).delete(any(Wrapper.class));
        verify(batchMapper).deleteById(2L);
    }

    @Test
    void create_rejectsEpochTimeRange() {
        LocalDateTime epoch = LocalDateTime.of(1970, 1, 1, 8, 0);

        assertThrows(IllegalArgumentException.class,
                () -> service.create("jd", "OFFICIAL", "MANUAL", 4, epoch, epoch.plusHours(1)));
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void create_defaultsCompensationQueryToPaymentTime() {
        LocalDateTime start = LocalDateTime.of(2026, 8, 1, 0, 0);
        CpsOrderSyncBatchDO created = service.create("taobao", "dataoke", "MANUAL", null,
                start, start.plusHours(3));

        assertEquals(2, created.getQueryType());
        ArgumentCaptor<java.util.Collection<CpsOrderSyncWindowDO>> windowCaptor =
                ArgumentCaptor.forClass((Class) java.util.Collection.class);
        verify(windowMapper).insertBatch(windowCaptor.capture(), eq(100));
        assertEquals(9, windowCaptor.getValue().size());
        org.junit.jupiter.api.Assertions.assertTrue(windowCaptor.getValue().stream().allMatch(window -> window.getQueryType() == 2));
        verify(windowMapper, never()).insert(any(CpsOrderSyncWindowDO.class));
    }

    @Test
    void create_failedBatchInsertDoesNotPublishWindowTotal() {
        LocalDateTime start = LocalDateTime.of(2026, 8, 1, 0, 0);
        when(windowMapper.insertBatch(anyCollection(), eq(100))).thenReturn(false);

        assertThrows(IllegalStateException.class,
                () -> service.create("taobao", "dataoke", "MANUAL", 4, start, start.plusHours(3)));

        verify(batchMapper, never()).updateById(any(CpsOrderSyncBatchDO.class));
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void create_firstCsjHistoryUsesOneTypedBatchWithAllOrderScenes() {
        LocalDateTime start = LocalDateTime.of(2026, 8, 1, 0, 0);
        var batch = service.create("douyin", "csj", "AUTO_RECONCILE", 2, start, start.plusDays(30));
        ArgumentCaptor<java.util.Collection<CpsOrderSyncWindowDO>> windowCaptor =
                ArgumentCaptor.forClass((Class) java.util.Collection.class);
        verify(windowMapper).insertBatch(windowCaptor.capture(), eq(100));
        assertEquals(21600, windowCaptor.getValue().size());
        assertEquals(21600, batch.getTotalWindows());
        assertEquals(java.util.Set.of(1, 2, 3, 4, 5), windowCaptor.getValue().stream()
                .map(CpsOrderSyncWindowDO::getOrderScene).collect(java.util.stream.Collectors.toSet()));
        org.junit.jupiter.api.Assertions.assertTrue(windowCaptor.getValue().stream().allMatch(window ->
                java.time.Duration.between(window.getWindowStart(), window.getWindowEnd()).equals(java.time.Duration.ofMinutes(10))));
        verify(windowMapper, never()).insert(any(CpsOrderSyncWindowDO.class));
    }

    @Test
    void create_emptyRangeDoesNotInvokeAnEmptyBatchInsert() {
        LocalDateTime start = LocalDateTime.of(2026, 8, 1, 0, 0);
        assertEquals(0, service.create("douyin", "csj", "MANUAL", 2, start, start).getTotalWindows());
        verify(windowMapper, never()).insertBatch(anyCollection(), eq(100));
    }
}
