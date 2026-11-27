package com.qiji.cps.module.cps.service.order;

import com.qiji.cps.module.cps.client.dto.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class CpsOrderSyncWindowExecutorTest {
    @Test void rateReservationsRoundUpToTheDatabaseMillisecondPrecision() {
        var now = java.time.LocalDateTime.of(2026,11,26,10,0,0,123456789);
        for (int rate : new int[]{1,30,60,300}) {
            var next = CpsOrderSyncWindowExecutor.nextReservationTime(now,rate);
            assertEquals(0,next.getNano()%1_000_000);
            long nanos = java.time.Duration.between(now,next).toNanos();
            assertTrue(nanos * rate >= 60_000_000_000L);
            assertTrue(nanos < 60_000_000_000L / rate + 1_000_000L);
        }
    }
    @Test void emptyCursorPageIsAllowedOnlyWithProgressAndCyclesFail() {
        Set<String> visited = new HashSet<>();
        CpsOrderSyncWindowExecutor.validatePage(CpsOrderPageResult.cursor(List.of(), "b", true), 1, "a", visited);
        assertThrows(IllegalStateException.class, () -> CpsOrderSyncWindowExecutor.validatePage(
                CpsOrderPageResult.cursor(List.of(), "a", true), 2, "a", visited));
        assertThrows(IllegalStateException.class, () -> CpsOrderSyncWindowExecutor.validatePage(
                CpsOrderPageResult.cursor(List.of(), "b", true), 3, "c", visited));
    }
    @Test void pageNumberCannotAdvanceAcrossAnUnexplainedEmptyPage() {
        assertThrows(IllegalStateException.class, () -> CpsOrderSyncWindowExecutor.validatePage(
                CpsOrderPageResult.page(List.of(), 2, true), 1, null, new HashSet<>()));
        assertDoesNotThrow(() -> CpsOrderSyncWindowExecutor.validatePage(
                CpsOrderPageResult.page(List.of(), null, false), 1, null, new HashSet<>()));
    }
    @Test void errorsPersistNoCredentialValues() {
        String safe = CpsOrderSyncWindowExecutor.safeMessage(new RuntimeException("authKey=secret123 token=abcdef password=letmein 13800138000"));
        assertFalse(safe.contains("secret123")); assertFalse(safe.contains("abcdef"));
        assertFalse(safe.contains("letmein")); assertFalse(safe.contains("13800138000"));
    }
    @Test void jutuikeUnionWindowAllowsBrandMappedPlatformsWhileRegularPlatformsRejectMismatch() {
        var unionWindow = com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncWindowDO.builder()
                .platformCode("union").vendorCode("jutuike").build();
        assertTrue(CpsOrderSyncWindowExecutor.isAllowedOrderPlatform(
                unionWindow, CpsOrderDTO.builder().platformCode("meituan").build()));
        assertTrue(CpsOrderSyncWindowExecutor.isAllowedOrderPlatform(
                unionWindow, CpsOrderDTO.builder().platformCode("local_life").build()));
        assertFalse(CpsOrderSyncWindowExecutor.isAllowedOrderPlatform(
                unionWindow, CpsOrderDTO.builder().platformCode("").build()));

        var jdWindow = com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncWindowDO.builder()
                .platformCode("jd").vendorCode("official").build();
        assertTrue(CpsOrderSyncWindowExecutor.isAllowedOrderPlatform(
                jdWindow, CpsOrderDTO.builder().platformCode("jd").build()));
        assertFalse(CpsOrderSyncWindowExecutor.isAllowedOrderPlatform(
                jdWindow, CpsOrderDTO.builder().platformCode("meituan").build()));
    }
    @Test void executeRoutesJutuikeUnionWindowDirectlyToVendorClientWhenNoUnionPlatformAdapterExists() {
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(
                new org.apache.ibatis.builder.MapperBuilderAssistant(
                        new com.baomidou.mybatisplus.core.MybatisConfiguration(), ""),
                com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncWindowDO.class);
        com.qiji.cps.framework.tenant.core.context.TenantContextHolder.setTenantId(1L);
        try {
            var executor = new CpsOrderSyncWindowExecutor();
            var clientFactory = org.mockito.Mockito.mock(com.qiji.cps.module.cps.client.CpsPlatformClientFactory.class);
            var pageService = org.mockito.Mockito.mock(CpsOrderSyncPageService.class);
            var windowMapper = org.mockito.Mockito.mock(com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncWindowMapper.class);
            var policyMapper = org.mockito.Mockito.mock(com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncPolicyMapper.class);
            var txTemplate = org.mockito.Mockito.mock(org.springframework.transaction.support.TransactionTemplate.class);
            var vendorClient = org.mockito.Mockito.mock(com.qiji.cps.module.cps.client.CpsApiVendorClient.class);
            var guard = org.mockito.Mockito.mock(CpsOrderSyncLockService.Guard.class);
            org.springframework.test.util.ReflectionTestUtils.setField(executor, "clientFactory", clientFactory);
            org.springframework.test.util.ReflectionTestUtils.setField(executor, "pageService", pageService);
            org.springframework.test.util.ReflectionTestUtils.setField(executor, "windowMapper", windowMapper);
            org.springframework.test.util.ReflectionTestUtils.setField(executor, "policyMapper", policyMapper);
            org.springframework.test.util.ReflectionTestUtils.setField(executor, "transactionTemplate", txTemplate);

            org.mockito.Mockito.when(guard.isHeld()).thenReturn(true);
            org.mockito.Mockito.when(clientFactory.withVendorCode(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                    .thenAnswer(inv -> ((java.util.function.Supplier<?>) inv.getArgument(1)).get());
            org.mockito.Mockito.when(clientFactory.getClient("union")).thenReturn(null);
            org.mockito.Mockito.when(clientFactory.getRequiredClient("union"))
                    .thenThrow(new IllegalArgumentException("未找到平台适配器: union"));
            var vendorConfig = CpsVendorConfig.builder().vendorCode("jutuike").platformCode("union").appKey("k").build();
            org.mockito.Mockito.when(clientFactory.getVendorClient("jutuike", "union")).thenReturn(vendorClient);
            org.mockito.Mockito.when(clientFactory.getVendorConfig("jutuike", "union")).thenReturn(vendorConfig);
            var jtkOrder = CpsOrderDTO.builder().platformCode("meituan").platformOrderId("JTK-1").build();
            org.mockito.Mockito.when(vendorClient.queryOrderPage(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq(vendorConfig)))
                    .thenReturn(CpsOrderPageResult.page(List.of(jtkOrder), null, false));
            org.mockito.Mockito.doAnswer(inv -> {
                java.util.function.Consumer<org.springframework.transaction.TransactionStatus> action = inv.getArgument(0);
                action.accept(null);
                return null;
            }).when(txTemplate).executeWithoutResult(org.mockito.ArgumentMatchers.any());

            var window = com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncWindowDO.builder()
                    .id(99L).platformCode("union").vendorCode("jutuike").queryType(4).orderScene(0)
                    .status("RUNNING").leaseOwner("worker-1")
                    .leaseUntil(java.time.LocalDateTime.now(java.time.ZoneId.of("Asia/Shanghai")).plusMinutes(5))
                    .windowStart(java.time.LocalDateTime.of(2026, 11, 27, 8, 0))
                    .windowEnd(java.time.LocalDateTime.of(2026, 11, 27, 9, 0))
                    .build();
            org.mockito.Mockito.when(windowMapper.lock(99L)).thenReturn(window);
            org.mockito.Mockito.when(windowMapper.update(org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.any())).thenReturn(1);
            org.mockito.Mockito.when(pageService.persistPage(org.mockito.ArgumentMatchers.anyList())).thenReturn(new int[]{1, 0, 0});

            assertDoesNotThrow(() -> executor.execute(window, "worker-1", guard));
            org.mockito.Mockito.verify(vendorClient).queryOrderPage(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq(vendorConfig));
            assertEquals("jutuike", jtkOrder.getVendorCode());
        } finally {
            com.qiji.cps.framework.tenant.core.context.TenantContextHolder.clear();
        }
    }
}
