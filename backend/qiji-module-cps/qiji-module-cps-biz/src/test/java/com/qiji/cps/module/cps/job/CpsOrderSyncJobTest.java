package com.qiji.cps.module.cps.job;

import com.qiji.cps.module.cps.client.CpsPlatformClient;
import com.qiji.cps.module.cps.client.CpsPlatformClientFactory;
import com.qiji.cps.module.cps.client.CpsApiVendorClient;
import com.qiji.cps.module.cps.client.CpsVendorCapability;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import com.qiji.cps.module.cps.client.official.taobao.TaobaoOfficialVendorClient;
import com.qiji.cps.module.cps.client.taobao.TaobaoPlatformClientAdapter;
import com.qiji.cps.module.cps.client.dto.CpsOrderDTO;
import com.qiji.cps.module.cps.client.dto.CpsOrderPageResult;
import com.qiji.cps.module.cps.client.dto.CpsOrderQueryRequest;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncCheckpointDO;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncFailureDO;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncLogDO;
import com.qiji.cps.module.cps.dal.dataobject.platform.CpsPlatformDO;
import com.qiji.cps.module.cps.dal.dataobject.vendor.CpsApiVendorDO;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncCheckpointMapper;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncFailureMapper;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncLogMapper;
import com.qiji.cps.module.cps.service.order.CpsOrderSyncFailureRecordCommand;
import com.qiji.cps.module.cps.service.order.CpsOrderSyncFailureRecoveryService;
import com.qiji.cps.module.cps.service.order.CpsOrderSyncPageService;
import com.qiji.cps.module.cps.service.platform.CpsPlatformService;
import com.qiji.cps.module.cps.service.vendor.CpsApiVendorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CpsOrderSyncJobTest {

    private CpsOrderSyncJob job;

    @Mock
    private CpsPlatformService platformService;
    @Mock
    private CpsPlatformClientFactory platformClientFactory;
    @Mock
    private CpsPlatformClient client;
    @Mock
    private CpsOrderSyncPageService pageService;
    @Mock
    private CpsOrderSyncLogMapper syncLogMapper;
    @Mock
    private CpsOrderSyncCheckpointMapper checkpointMapper;
    @Mock
    private CpsOrderSyncFailureRecoveryService failureRecoveryService;
    @Mock private CpsOrderSyncFailureMapper failureMapper;

    @Mock private com.qiji.cps.module.cps.service.order.CpsOrderSyncLockService syncLockService;
    @Mock private com.qiji.cps.module.cps.service.order.CpsOrderSyncLockService.Guard guard;

    @BeforeEach
    void setUp() {
        job = new CpsOrderSyncJob();
        ReflectionTestUtils.setField(job, "syncLockService", syncLockService);
        lenient().when(syncLockService.tryAcquire(any())).thenReturn(guard);
        ReflectionTestUtils.setField(job, "platformService", platformService);
        ReflectionTestUtils.setField(job, "platformClientFactory", platformClientFactory);
        ReflectionTestUtils.setField(job, "pageService", pageService);
        ReflectionTestUtils.setField(job, "syncLogMapper", syncLogMapper);
        ReflectionTestUtils.setField(job, "checkpointMapper", checkpointMapper);
        ReflectionTestUtils.setField(job, "failureRecoveryService", failureRecoveryService);
        ReflectionTestUtils.setField(job, "failureMapper", failureMapper);

        CpsPlatformDO platform = CpsPlatformDO.builder()
                .platformCode("jd")
                .activeVendorCode("jingdong")
                .build();
        lenient().when(platformService.getEnabledPlatformList()).thenReturn(List.of(platform));
        lenient().when(platformClientFactory.getRequiredClient("jd")).thenReturn(client);
        lenient().when(platformClientFactory.resolveOrderSyncVendorCode("jd")).thenReturn("jingdong");
        lenient().when(platformClientFactory.resolveOrderSyncVendorCode("taobao")).thenReturn("dataoke");
        lenient().when(platformClientFactory.resolveOrderSyncVendorCode("pdd")).thenReturn("pinduoduo");
        lenient().when(platformClientFactory.withVendorCode(any(), any())).thenAnswer(invocation ->
                ((Supplier<?>) invocation.getArgument(1)).get());
        lenient().when(pageService.persistPage(anyList())).thenReturn(new int[]{1, 0, 0});
        AtomicLong ids = new AtomicLong(1L);
        lenient().when(checkpointMapper.insert(any(CpsOrderSyncCheckpointDO.class))).thenAnswer(invocation -> {
            CpsOrderSyncCheckpointDO checkpoint = invocation.getArgument(0);
            checkpoint.setId(ids.getAndIncrement());
            return 1;
        });
        lenient().when(checkpointMapper.updateById(any(CpsOrderSyncCheckpointDO.class))).thenReturn(1);
    }

    @Test
    void unconfiguredTenantSkipsBeforeCreatingCheckpointsOrFailures() throws Exception {
        when(platformService.getEnabledPlatformList()).thenReturn(List.of(CpsPlatformDO.builder()
                .platformCode("taobao").activeVendorCode("official").build()));
        when(platformClientFactory.resolveOrderSyncVendorCode("taobao")).thenReturn(null);

        String result = assertDoesNotThrow(() -> job.execute(""));

        assertTrue(result.contains("SKIPPED_UNCONFIGURED"));
        assertTrue(result.contains("成功0平台"));
        verifyNoInteractions(client, checkpointMapper, pageService, syncLogMapper, failureRecoveryService);
    }

    @Test
    void busyPlatformIsSkippedWithoutBeingCountedAsSuccessful() throws Exception {
        when(syncLockService.tryAcquire("jd")).thenReturn(null);

        String result = job.execute("");

        assertTrue(result.contains("SKIPPED_BUSY"));
        assertTrue(result.contains("成功0平台"));
        verifyNoInteractions(client, checkpointMapper, pageService, syncLogMapper, failureRecoveryService);
    }

    @Test
    void searchOnlyOfficialRoutesOrdersAndCheckpointsToEnabledDataoke() throws Exception {
        CpsPlatformDO taobao = CpsPlatformDO.builder()
                .platformCode("taobao").activeVendorCode("official").build();
        CpsApiVendorService vendorService = mock(CpsApiVendorService.class);
        CpsApiVendorClient dataoke = mock(CpsApiVendorClient.class);
        when(dataoke.getPlatformCode()).thenReturn("taobao");
        when(dataoke.getVendorCode()).thenReturn("dataoke");
        when(dataoke.getCapabilities()).thenReturn(Set.of(CpsVendorCapability.ORDER_QUERY));
        when(platformService.getEnabledPlatformList()).thenReturn(List.of(taobao));
        when(platformService.getPlatformByCode("taobao")).thenReturn(taobao);
        when(vendorService.getEnabledVendorsByPlatform("taobao")).thenReturn(List.of(
                CpsApiVendorDO.builder().vendorCode("official").status(1).build(),
                CpsApiVendorDO.builder().vendorCode("dataoke").status(1).build()));
        CpsVendorConfig config = CpsVendorConfig.builder().vendorCode("dataoke").platformCode("taobao").build();
        when(vendorService.getVendorConfig("dataoke", "taobao")).thenReturn(config);
        when(dataoke.queryOrderPage(any(), eq(config)))
                .thenReturn(CpsOrderPageResult.page(List.of(), null, false));
        CpsPlatformClientFactory realFactory = new CpsPlatformClientFactory();
        TaobaoPlatformClientAdapter adapter = new TaobaoPlatformClientAdapter();
        ReflectionTestUtils.setField(adapter, "factory", realFactory);
        ReflectionTestUtils.setField(realFactory, "platformService", platformService);
        ReflectionTestUtils.setField(realFactory, "vendorService", vendorService);
        ReflectionTestUtils.setField(realFactory, "platformClients", List.of(adapter));
        ReflectionTestUtils.setField(realFactory, "vendorClients", List.of(new TaobaoOfficialVendorClient(), dataoke));
        realFactory.init();
        ReflectionTestUtils.setField(job, "platformClientFactory", realFactory);

        String result = job.execute("{\"platformCode\":\"taobao\"}");

        assertTrue(result.contains("成功1平台，失败0平台"));
        verify(dataoke, times(3)).queryOrderPage(any(), eq(config));
        for (int scene : List.of(1, 2, 3)) {
            verify(checkpointMapper).selectByKey("taobao", "dataoke", scene, "4");
        }
        assertEquals("official", realFactory.resolveActiveVendorCode("taobao"));
        assertEquals("official", taobao.getActiveVendorCode());
    }

    @Test
    void configuredUnsupportedVendorFailsOnceBeforeCreatingSceneCheckpoints() throws Exception {
        when(platformClientFactory.resolveOrderSyncVendorCode("jd"))
                .thenThrow(CpsVendorException.capabilityUnsupported("official", "jd", CpsVendorCapability.ORDER_QUERY));

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> job.execute(""));

        assertTrue(error.getMessage().contains("失败1平台"));
        assertTrue(error.getMessage().contains("ORDER_QUERY"));
        verifyNoInteractions(client, checkpointMapper, pageService, failureRecoveryService);
        verify(syncLogMapper).insert(any(CpsOrderSyncLogDO.class));
    }

    @Test
    void selectedVendorFailureKeepsItsIdentityAndDoesNotSwitchSources() throws Exception {
        when(platformService.getEnabledPlatformList()).thenReturn(List.of(CpsPlatformDO.builder()
                .platformCode("taobao").activeVendorCode("official").build()));
        when(platformClientFactory.getRequiredClient("taobao")).thenReturn(client);
        when(client.queryOrderPage(any())).thenThrow(new IllegalStateException("authorization rejected"));

        assertThrows(IllegalStateException.class, () -> job.execute(""));

        verify(platformClientFactory).resolveOrderSyncVendorCode("taobao");
        ArgumentCaptor<CpsOrderSyncFailureRecordCommand> failures =
                ArgumentCaptor.forClass(CpsOrderSyncFailureRecordCommand.class);
        verify(failureRecoveryService, times(3)).recordFailure(failures.capture());
        assertTrue(failures.getAllValues().stream().allMatch(failure -> "dataoke".equals(failure.vendorCode())));
        verifyNoInteractions(pageService);
    }

    @Test
    void explicitlyRequestedPlatformMustBeEnabledInCurrentTenant() throws Exception {
        when(platformService.getEnabledPlatformList()).thenReturn(List.of());

        assertEquals("没有已启用的平台", job.execute("{\"platformCode\":\"taobao\"}"));

        verify(platformService, never()).getPlatformByCode(any());
        verifyNoInteractions(client, checkpointMapper, pageService, syncLogMapper, failureRecoveryService);
    }

    @Test
    void pagePaginationPersistsEachPageBeforeAdvancingCheckpoint() throws Exception {
        when(client.queryOrderPage(any())).thenReturn(
                CpsOrderPageResult.page(List.of(order("1")), 2, true),
                CpsOrderPageResult.page(List.of(order("2")), null, false));

        String result = executeJob("");

        verify(pageService, times(2)).persistPage(anyList());
        ArgumentCaptor<CpsOrderQueryRequest> requestCaptor = ArgumentCaptor.forClass(CpsOrderQueryRequest.class);
        verify(client, times(2)).queryOrderPage(requestCaptor.capture());
        assertEquals(List.of(1, 2), requestCaptor.getAllValues().stream().map(CpsOrderQueryRequest::getPageNo).toList());
        ArgumentCaptor<CpsOrderSyncCheckpointDO> checkpointCaptor =
                ArgumentCaptor.forClass(CpsOrderSyncCheckpointDO.class);
        verify(checkpointMapper, times(2)).updateById(checkpointCaptor.capture());
        CpsOrderSyncCheckpointDO completed = checkpointCaptor.getValue();
        assertEquals("SUCCESS", completed.getLastSyncStatus());
        assertEquals("jingdong", completed.getVendorCode());
        assertEquals(0, completed.getOrderScene());
        assertEquals("4", completed.getQueryType());
        assertEquals(null, completed.getNextPageNo());
        assertTrue(result.contains("新增2"));
    }

    @Test
    void pagePaginationFetchesMoreThanFiftyOrdersWithoutLoopOrLoss() throws Exception {
        when(client.queryOrderPage(any())).thenReturn(
                CpsOrderPageResult.page(orders("JD-P1-", 25), 2, true),
                CpsOrderPageResult.page(orders("JD-P2-", 25), 3, true),
                CpsOrderPageResult.page(orders("JD-P3-", 10), null, false));
        List<CpsOrderDTO> persistedOrders = new ArrayList<>();
        when(pageService.persistPage(anyList())).thenAnswer(invocation -> {
            List<CpsOrderDTO> pageOrders = invocation.getArgument(0);
            persistedOrders.addAll(pageOrders);
            return new int[]{pageOrders.size(), 0, 0};
        });

        String result = executeJob("");

        ArgumentCaptor<CpsOrderQueryRequest> requestCaptor = ArgumentCaptor.forClass(CpsOrderQueryRequest.class);
        verify(client, times(3)).queryOrderPage(requestCaptor.capture());
        assertEquals(List.of(1, 2, 3), requestCaptor.getAllValues().stream().map(CpsOrderQueryRequest::getPageNo).toList());
        assertEquals(List.of(50, 50, 50), requestCaptor.getAllValues().stream().map(CpsOrderQueryRequest::getPageSize).toList());
        assertEquals(60, persistedOrders.size());
        Set<String> orderIds = new HashSet<>(persistedOrders.stream().map(CpsOrderDTO::getPlatformOrderId).toList());
        assertEquals(60, orderIds.size());
        assertTrue(result.contains("新增60"));
    }

    @Test
    void cursorPaginationUsesExplicitNextCursor() throws Exception {
        when(client.queryOrderPage(any())).thenReturn(
                CpsOrderPageResult.cursor(List.of(order("1")), "cursor-2", true),
                CpsOrderPageResult.cursor(List.of(order("2")), null, false));

        executeJob("");

        ArgumentCaptor<CpsOrderQueryRequest> requestCaptor = ArgumentCaptor.forClass(CpsOrderQueryRequest.class);
        verify(client, times(2)).queryOrderPage(requestCaptor.capture());
        assertEquals(null, requestCaptor.getAllValues().get(0).getPositionIndex());
        assertEquals("cursor-2", requestCaptor.getAllValues().get(1).getPositionIndex());
    }

    @Test
    void upstreamExceptionDoesNotPersistAnEmptyPageOrAdvanceCheckpoint() throws Exception {
        when(client.queryOrderPage(any())).thenThrow(new IllegalStateException("vendor unavailable"));

        executeJob("");

        verify(pageService, never()).persistPage(anyList());
        ArgumentCaptor<CpsOrderSyncCheckpointDO> checkpointCaptor =
                ArgumentCaptor.forClass(CpsOrderSyncCheckpointDO.class);
        verify(checkpointMapper).updateById(checkpointCaptor.capture());
        assertEquals("FAILED", checkpointCaptor.getValue().getLastSyncStatus());
        assertEquals(1, checkpointCaptor.getValue().getNextPageNo());
        ArgumentCaptor<CpsOrderSyncLogDO> logCaptor = ArgumentCaptor.forClass(CpsOrderSyncLogDO.class);
        verify(syncLogMapper).insert(logCaptor.capture());
        assertEquals(2, logCaptor.getValue().getSyncStatus());
        assertTrue(logCaptor.getValue().getErrorMsg().contains("vendor unavailable"));
    }

    @Test
    void failedPageLeavesCheckpointAtThatPageAndMarksPartialSuccess() throws Exception {
        when(client.queryOrderPage(any())).thenReturn(
                CpsOrderPageResult.page(List.of(order("1")), 2, true),
                CpsOrderPageResult.page(List.of(order("2")), null, false));
        when(pageService.persistPage(anyList())).thenAnswer(invocation -> {
            List<CpsOrderDTO> orders = invocation.getArgument(0);
            if ("2".equals(orders.get(0).getPlatformOrderId())) {
                throw new IllegalStateException("db rejected order 2");
            }
            return new int[]{1, 0, 0};
        });

        executeJob("");

        ArgumentCaptor<CpsOrderSyncCheckpointDO> checkpointCaptor =
                ArgumentCaptor.forClass(CpsOrderSyncCheckpointDO.class);
        verify(checkpointMapper, times(2)).updateById(checkpointCaptor.capture());
        CpsOrderSyncCheckpointDO partial = checkpointCaptor.getValue();
        assertEquals("PARTIAL", partial.getLastSyncStatus());
        assertEquals(2, partial.getNextPageNo());
        assertTrue(partial.getFailureSummary().contains("db rejected order 2"));
        ArgumentCaptor<CpsOrderSyncLogDO> logCaptor = ArgumentCaptor.forClass(CpsOrderSyncLogDO.class);
        verify(syncLogMapper).insert(logCaptor.capture());
        assertEquals(3, logCaptor.getValue().getSyncStatus());
        assertEquals(1, logCaptor.getValue().getNewCount());
    }

    @Test
    void failedPageRecordsRetryableFailureDetailWithSanitizedRawSummary() throws Exception {
        CpsOrderDTO order = order("2");
        order.setRawPayload("{\"mobile\":\"13800138000\",\"accessToken\":\"secret-token\",\"buyer\":\"alice\"}");
        when(client.queryOrderPage(any())).thenReturn(CpsOrderPageResult.page(List.of(order), null, false));
        when(pageService.persistPage(anyList())).thenThrow(new IllegalStateException("db rejected order 2"));

        executeJob("");

        ArgumentCaptor<CpsOrderSyncFailureRecordCommand> failureCaptor =
                ArgumentCaptor.forClass(CpsOrderSyncFailureRecordCommand.class);
        verify(failureRecoveryService).recordFailure(failureCaptor.capture());
        CpsOrderSyncFailureRecordCommand failure = failureCaptor.getValue();
        assertEquals("jd", failure.platformCode());
        assertEquals("jingdong", failure.vendorCode());
        assertEquals("PERSIST_PAGE", failure.failureStage());
        assertEquals(1, failure.pageNo());
        assertTrue(failure.syncBatchNo().startsWith("order-sync:jd:jingdong:0:4:"));
        assertTrue(failure.failureReason().contains("db rejected order 2"));
        assertTrue(failure.rawSummary().contains("***"));
        assertTrue(!failure.rawSummary().contains("13800138000"));
        assertTrue(!failure.rawSummary().contains("secret-token"));
    }

    @Test
    void maxPageLimitWithMoreDataMarksPartialAndRetainsNextPage() throws Exception {
        when(client.queryOrderPage(any())).thenAnswer(invocation -> {
            CpsOrderQueryRequest request = invocation.getArgument(0);
            return CpsOrderPageResult.page(List.of(order(String.valueOf(request.getPageNo()))),
                    request.getPageNo() + 1, true);
        });

        executeJob("");

        verify(pageService, times(20)).persistPage(anyList());
        ArgumentCaptor<CpsOrderSyncCheckpointDO> checkpointCaptor =
                ArgumentCaptor.forClass(CpsOrderSyncCheckpointDO.class);
        verify(checkpointMapper, times(21)).updateById(checkpointCaptor.capture());
        CpsOrderSyncCheckpointDO partial = checkpointCaptor.getValue();
        assertEquals("PARTIAL", partial.getLastSyncStatus());
        assertEquals(21, partial.getNextPageNo());
        assertTrue(partial.getFailureSummary().contains("20"));
        ArgumentCaptor<CpsOrderSyncLogDO> logCaptor = ArgumentCaptor.forClass(CpsOrderSyncLogDO.class);
        verify(syncLogMapper).insert(logCaptor.capture());
        assertEquals(3, logCaptor.getValue().getSyncStatus());
        ArgumentCaptor<CpsOrderSyncFailureRecordCommand> failureCaptor =
                ArgumentCaptor.forClass(CpsOrderSyncFailureRecordCommand.class);
        verify(failureRecoveryService).recordFailure(failureCaptor.capture());
        assertTrue(failureCaptor.getValue().requestSnapshot().contains("startTime="));
        assertTrue(failureCaptor.getValue().requestSnapshot().contains("endTime="));
    }

    @Test
    void taobaoScenesUseIndependentCheckpointKeys() throws Exception {
        CpsPlatformDO taobao = CpsPlatformDO.builder()
                .platformCode("taobao")
                .activeVendorCode("dataoke")
                .build();
        when(platformService.getEnabledPlatformList()).thenReturn(List.of(taobao));
        when(platformClientFactory.getRequiredClient("taobao")).thenReturn(client);
        when(client.queryOrderPage(any())).thenReturn(CpsOrderPageResult.page(List.of(), null, false));

        executeJob("");

        verify(checkpointMapper).selectByKey("taobao", "dataoke", 1, "4");
        verify(checkpointMapper).selectByKey("taobao", "dataoke", 2, "4");
        verify(checkpointMapper).selectByKey("taobao", "dataoke", 3, "4");
    }

    @Test
    void resumedPaginationReusesCheckpointQueryEndTimeUntilWindowCompletes() throws Exception {
        LocalDateTime fixedEndTime = LocalDateTime.of(2026, 7, 13, 10, 30);
        CpsOrderSyncCheckpointDO checkpoint = CpsOrderSyncCheckpointDO.builder()
                .id(99L)
                .platformCode("jd")
                .vendorCode("jingdong")
                .orderScene(0)
                .queryType("4")
                .paginationMode("PAGE")
                .nextPageNo(2)
                .watermarkTime(LocalDateTime.of(2026, 7, 13, 8, 30))
                .queryStartTime(LocalDateTime.of(2026, 7, 13, 8, 30))
                .queryEndTime(fixedEndTime)
                .lastSyncStatus("PARTIAL")
                .version(1)
                .build();
        when(checkpointMapper.selectByKey("jd", "jingdong", 0, "4")).thenReturn(checkpoint);
        when(client.queryOrderPage(any())).thenReturn(CpsOrderPageResult.page(List.of(), null, false));

        executeJob("");

        ArgumentCaptor<CpsOrderQueryRequest> requestCaptor = ArgumentCaptor.forClass(CpsOrderQueryRequest.class);
        verify(client).queryOrderPage(requestCaptor.capture());
        assertEquals("2026-07-13 10:30:00", requestCaptor.getValue().getEndTime());
        assertEquals(2, requestCaptor.getValue().getPageNo());
        ArgumentCaptor<CpsOrderSyncCheckpointDO> checkpointCaptor =
                ArgumentCaptor.forClass(CpsOrderSyncCheckpointDO.class);
        verify(checkpointMapper).updateById(checkpointCaptor.capture());
        assertEquals(fixedEndTime, checkpointCaptor.getValue().getWatermarkTime());
        assertEquals(null, checkpointCaptor.getValue().getQueryEndTime());
    }

    @Test
    void resumedPaginationPreservesTheLowerBoundAfterLongOutage() throws Exception {
        LocalDateTime fixedStart = LocalDateTime.of(2026, 7, 13, 8, 30);
        LocalDateTime fixedEnd = fixedStart.plusHours(2);
        CpsOrderSyncCheckpointDO checkpoint = CpsOrderSyncCheckpointDO.builder()
                .id(101L).platformCode("jd").vendorCode("jingdong").orderScene(0).queryType("4")
                .paginationMode("PAGE").nextPageNo(2).watermarkTime(fixedStart)
                .queryStartTime(fixedStart)
                .queryEndTime(fixedEnd).lastSyncStatus("PARTIAL").version(1).build();
        when(checkpointMapper.selectByKey("jd", "jingdong", 0, "4")).thenReturn(checkpoint);
        when(client.queryOrderPage(any())).thenReturn(CpsOrderPageResult.page(List.of(), null, false));

        executeJob("{\"hours\":2,\"queryType\":4}");

        ArgumentCaptor<CpsOrderQueryRequest> requestCaptor = ArgumentCaptor.forClass(CpsOrderQueryRequest.class);
        verify(client).queryOrderPage(requestCaptor.capture());
        assertEquals("2026-07-13 08:30:00", requestCaptor.getValue().getStartTime(),
                "resuming must not replace a durable lower bound with now-hours");
        assertEquals("2026-07-13 10:30:00", requestCaptor.getValue().getEndTime());
        assertEquals(2, requestCaptor.getValue().getPageNo());
    }

    @Test
    void legacyCheckpointRecoversExactBoundsFromItsFailureSnapshot() throws Exception {
        LocalDateTime fixedEnd = LocalDateTime.of(2026, 7, 13, 10, 30);
        CpsOrderSyncCheckpointDO checkpoint = CpsOrderSyncCheckpointDO.builder()
                .id(102L).platformCode("jd").vendorCode("jingdong").orderScene(0).queryType("4")
                .paginationMode("CURSOR").nextCursor("cursor-2").nextPageNo(null)
                .watermarkTime(fixedEnd.minusHours(3)).queryEndTime(fixedEnd)
                .lastSyncStatus("PARTIAL").version(1).build();
        when(checkpointMapper.selectByKey("jd", "jingdong", 0, "4")).thenReturn(checkpoint);
        when(failureMapper.selectList(any())).thenReturn(List.of(CpsOrderSyncFailureDO.builder()
                .requestSnapshot("queryType=4,orderScene=0,startTime=2026-07-13 09:15:00,endTime=2026-07-13 10:30:00,pageNo=2,positionIndex=cursor-2,pageSize=50")
                .build()));
        when(client.queryOrderPage(any())).thenReturn(CpsOrderPageResult.cursor(List.of(), null, false));

        executeJob("{\"hours\":2,\"queryType\":4}");

        ArgumentCaptor<CpsOrderQueryRequest> requestCaptor = ArgumentCaptor.forClass(CpsOrderQueryRequest.class);
        verify(client).queryOrderPage(requestCaptor.capture());
        assertEquals("2026-07-13 09:15:00", requestCaptor.getValue().getStartTime());
        assertEquals("2026-07-13 10:30:00", requestCaptor.getValue().getEndTime());
        assertEquals("cursor-2", requestCaptor.getValue().getPositionIndex());
    }

    @Test
    void legacyCheckpointWithoutTrustworthyBoundsReplaysFromPageOneWithoutAdvancingWatermark() throws Exception {
        LocalDateTime committed = LocalDateTime.of(2026, 7, 13, 8, 30);
        CpsOrderSyncCheckpointDO checkpoint = CpsOrderSyncCheckpointDO.builder()
                .id(103L).platformCode("jd").vendorCode("jingdong").orderScene(0).queryType("4")
                .paginationMode("CURSOR").nextCursor("old-cursor").nextPageNo(4)
                .watermarkTime(committed).queryEndTime(committed.plusHours(2))
                .lastSyncStatus("PARTIAL").version(1).build();
        when(checkpointMapper.selectByKey("jd", "jingdong", 0, "4")).thenReturn(checkpoint);
        when(client.queryOrderPage(any())).thenThrow(new IllegalStateException("upstream unavailable"));

        executeJob("{\"hours\":2,\"queryType\":4}");

        ArgumentCaptor<CpsOrderQueryRequest> requestCaptor = ArgumentCaptor.forClass(CpsOrderQueryRequest.class);
        verify(client).queryOrderPage(requestCaptor.capture());
        assertEquals("2026-07-13 08:30:00", requestCaptor.getValue().getStartTime());
        assertEquals("2026-07-13 10:30:00", requestCaptor.getValue().getEndTime());
        assertEquals(1, requestCaptor.getValue().getPageNo());
        assertEquals(null, requestCaptor.getValue().getPositionIndex());
        assertEquals(committed, checkpoint.getWatermarkTime());
        assertEquals(committed, checkpoint.getQueryStartTime());
    }

    @Test
    void legacyCheckpointWithoutWatermarkUsesBoundedHistoricalReplay() throws Exception {
        LocalDateTime fixedEnd = LocalDateTime.of(2026, 7, 13, 10, 30);
        CpsOrderSyncCheckpointDO checkpoint = CpsOrderSyncCheckpointDO.builder()
                .id(104L).platformCode("jd").vendorCode("jingdong").orderScene(0).queryType("4")
                .nextPageNo(5).queryEndTime(fixedEnd).lastSyncStatus("PARTIAL").version(1).build();
        when(checkpointMapper.selectByKey("jd", "jingdong", 0, "4")).thenReturn(checkpoint);
        when(client.queryOrderPage(any())).thenThrow(new IllegalStateException("upstream unavailable"));

        executeJob("{\"hours\":2,\"queryType\":4}");

        ArgumentCaptor<CpsOrderQueryRequest> requestCaptor = ArgumentCaptor.forClass(CpsOrderQueryRequest.class);
        verify(client).queryOrderPage(requestCaptor.capture());
        assertEquals("2026-07-13 07:30:00", requestCaptor.getValue().getStartTime());
        assertEquals("2026-07-13 10:30:00", requestCaptor.getValue().getEndTime());
        assertEquals(1, requestCaptor.getValue().getPageNo());
        assertEquals(null, checkpoint.getWatermarkTime());
    }

    @Test
    void completedCheckpointStartsNextRunFromRequestedWindowInsteadOfOldWatermark() throws Exception {
        CpsOrderSyncCheckpointDO checkpoint = CpsOrderSyncCheckpointDO.builder()
                .id(100L)
                .platformCode("jd")
                .vendorCode("jingdong")
                .orderScene(0)
                .queryType("4")
                .nextPageNo(null)
                .watermarkTime(LocalDateTime.now().minusMinutes(1))
                .queryEndTime(null)
                .lastSyncStatus("SUCCESS")
                .version(1)
                .build();
        when(checkpointMapper.selectByKey("jd", "jingdong", 0, "4")).thenReturn(checkpoint);
        when(client.queryOrderPage(any())).thenReturn(CpsOrderPageResult.page(List.of(), null, false));

        executeJob("{\"hours\":1,\"queryType\":4}");

        ArgumentCaptor<CpsOrderQueryRequest> requestCaptor = ArgumentCaptor.forClass(CpsOrderQueryRequest.class);
        verify(client).queryOrderPage(requestCaptor.capture());
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        LocalDateTime requestStart = LocalDateTime.parse(requestCaptor.getValue().getStartTime(), formatter);
        LocalDateTime requestEnd = LocalDateTime.parse(requestCaptor.getValue().getEndTime(), formatter);
        assertTrue(Duration.between(requestStart, requestEnd).toMinutes() >= 50,
                "completed checkpoint must not collapse the next run to the old watermark");
    }

    @Test
    void checkpointUpdateFailureIsReportedAsPlatformFailure() throws Exception {
        when(client.queryOrderPage(any())).thenReturn(
                CpsOrderPageResult.page(List.of(order("1")), 2, true));
        when(checkpointMapper.updateById(any(CpsOrderSyncCheckpointDO.class))).thenReturn(0);

        String result = executeJob("");

        ArgumentCaptor<CpsOrderSyncLogDO> logCaptor = ArgumentCaptor.forClass(CpsOrderSyncLogDO.class);
        verify(syncLogMapper).insert(logCaptor.capture());
        assertEquals(2, logCaptor.getValue().getSyncStatus());
        assertTrue(logCaptor.getValue().getErrorMsg().contains("checkpoint"));
        assertTrue(result.contains("失败1平台"));
    }

    @Test
    void enabledPlatformsContinueIndependentlyWhenOneVendorFails() throws Exception {
        CpsPlatformClient failedClient = mock(CpsPlatformClient.class);
        CpsPlatformClient successClient = mock(CpsPlatformClient.class);
        CpsPlatformDO jd = CpsPlatformDO.builder()
                .platformCode("jd")
                .activeVendorCode("jingdong")
                .build();
        CpsPlatformDO pdd = CpsPlatformDO.builder()
                .platformCode("pdd")
                .activeVendorCode("pinduoduo")
                .build();
        when(platformService.getEnabledPlatformList()).thenReturn(List.of(jd, pdd));
        when(platformClientFactory.getRequiredClient("jd")).thenReturn(failedClient);
        when(platformClientFactory.getRequiredClient("pdd")).thenReturn(successClient);
        when(failedClient.queryOrderPage(any())).thenThrow(new IllegalStateException("jd timeout"));
        when(successClient.queryOrderPage(any())).thenReturn(CpsOrderPageResult.page(List.of(order("PDD-1")), null, false));

        String result = executeJob("");

        verify(failedClient).queryOrderPage(any());
        verify(successClient).queryOrderPage(any());
        verify(checkpointMapper).selectByKey("jd", "jingdong", 0, "4");
        verify(checkpointMapper).selectByKey("pdd", "pinduoduo", 0, "4");
        assertTrue(result.contains("成功1平台，失败1平台"));
    }

    private CpsOrderDTO order(String id) {
        return CpsOrderDTO.builder().platformCode("jd").platformOrderId(id).build();
    }

    private List<CpsOrderDTO> orders(String prefix, int count) {
        List<CpsOrderDTO> orders = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            orders.add(order(prefix + i));
        }
        return orders;
    }
    private String executeJob(String param) throws Exception {
        try { return job.execute(param); }
        catch (IllegalStateException ex) {
            if (ex.getMessage().startsWith("同步完成:")) return ex.getMessage();
            throw ex;
        }
    }

}
