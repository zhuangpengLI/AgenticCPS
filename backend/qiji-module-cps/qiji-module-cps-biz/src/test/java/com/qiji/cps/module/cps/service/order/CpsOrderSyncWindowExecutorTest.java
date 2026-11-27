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
}
