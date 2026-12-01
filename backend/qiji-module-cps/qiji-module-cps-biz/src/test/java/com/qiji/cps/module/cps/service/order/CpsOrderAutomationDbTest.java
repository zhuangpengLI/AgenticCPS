package com.qiji.cps.module.cps.service.order;

import com.qiji.cps.framework.test.core.ut.BaseDbUnitTest;
import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.framework.tenant.core.service.TenantFrameworkService;
import com.qiji.cps.module.cps.client.*;
import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.dal.dataobject.order.*;
import com.qiji.cps.module.cps.dal.dataobject.platform.CpsPlatformDO;
import com.qiji.cps.module.cps.dal.mysql.order.*;
import com.qiji.cps.module.cps.job.CpsOrderAutomationJob;
import com.qiji.cps.module.cps.service.platform.CpsPlatformService;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Supplier;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

@Import({CpsOrderAutomationService.class, CpsOrderSyncBatchServiceImpl.class, CpsOrderSyncWindowExecutor.class,
        CpsOrderAutomationJob.class, CpsOrderAutomationDbTest.Config.class})
@TestPropertySource(properties={"cps.order-automation.initial-delay-ms=2000", "cps.order-automation.tick-ms=100"})
@DirtiesContext(classMode=DirtiesContext.ClassMode.AFTER_CLASS)
class CpsOrderAutomationDbTest extends BaseDbUnitTest {
    @TestConfiguration @EnableScheduling
    static class Config {
        @Bean TransactionTemplate transactionTemplate(PlatformTransactionManager manager) { return new TransactionTemplate(manager); }
        @Bean com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor tenantInterceptor(
                com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor interceptor) {
            var tenant=new com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor(
                    new com.qiji.cps.framework.tenant.core.db.TenantDatabaseInterceptor(new com.qiji.cps.framework.tenant.config.TenantProperties()));
            com.qiji.cps.framework.mybatis.core.util.MyBatisUtils.addInterceptor(interceptor,tenant,0);
            return tenant;
        }
    }
    @Resource private CpsOrderSyncPolicyMapper policyMapper;
    @Resource private CpsOrderSyncWindowMapper windowMapper;
    @Resource private CpsOrderSyncBatchMapper batchMapper;
    @Resource private CpsOrderSyncWindowExecutor executor;
    @Resource private CpsOrderAutomationJob scheduledJob;
    @Resource private com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor tenantInterceptor;
    @Resource private javax.sql.DataSource dataSource;
    @MockitoBean private CpsPlatformService platformService;
    @MockitoBean private TenantFrameworkService tenantService;
    @MockitoBean private CpsPlatformClientFactory factory;
    @MockitoBean private CpsOrderSyncLockService lockService;
    @MockitoBean private CpsOrderSyncPageService pageService;
    @MockitoBean private CpsOrderAttributionRetryService attributionRetryService;
    @MockitoBean private CpsOrderSyncFailureRecoveryService failureRecoveryService;
    @MockitoBean private CpsOrderSyncMonitoringService monitoringService;

    @AfterEach void clear() { TenantContextHolder.clear(); }

    @Test void failedBusinessPageRollsBackAndCannotAdvanceItsCursor() {
        TenantContextHolder.setTenantId(1L);
        var now = LocalDateTime.now();
        var window = CpsOrderSyncWindowDO.builder().batchId(1L).platformCode("jd").vendorCode("official")
                .orderScene(0).queryType(4).windowStart(now.minusHours(1)).windowEnd(now)
                .status("RUNNING").leaseOwner("owner").leaseUntil(now.plusMinutes(2)).nextPageNo(1).build();
        window.setTenantId(1L); windowMapper.insert(window);
        CpsPlatformClient client = mock(CpsPlatformClient.class);
        when(factory.getRequiredClient("jd")).thenReturn(client);
        when(factory.withVendorCode(eq("official"), any())).thenAnswer(i -> ((Supplier<?>)i.getArgument(1)).get());
        var order = CpsOrderDTO.builder().platformCode("jd").platformOrderId("atomic-line").build();
        when(client.queryOrderPage(any())).thenReturn(CpsOrderPageResult.cursor(List.of(order), "next-cursor", true));
        when(pageService.persistPage(any())).thenAnswer(i -> {
            new org.springframework.jdbc.core.JdbcTemplate(dataSource).update(
                    "UPDATE cps_order_sync_window SET fetched_count=99 WHERE id=?", window.getId());
            throw new IllegalStateException("business write failed");
        });
        var guard = mock(CpsOrderSyncLockService.Guard.class); when(guard.isHeld()).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> executor.execute(window,"owner",guard));
        var saved = windowMapper.selectById(window.getId());
        assertEquals(1,saved.getNextPageNo()); assertNull(saved.getNextCursor());
        assertEquals(0,saved.getFetchedCount());
    }

    @Test void scheduledTickProducesAndCompletesWorkWithoutAnOperatorRequest() throws Exception {
        TenantContextHolder.setTenantId(1L);
        CpsOrderSyncPolicyDO policy = CpsOrderAutomationService.defaults("jd", "official");
        policy.setNextReconcileTime(LocalDateTime.now().plusDays(1));
        policy.setPlannedThrough(LocalDateTime.now().minusMinutes(10));
        policy.setTenantId(1L); policyMapper.insert(policy);
        when(platformService.getEnabledPlatformList()).thenReturn(List.of(CpsPlatformDO.builder().platformCode("jd").activeVendorCode("official").build()));
        when(tenantService.getTenantIds()).thenReturn(List.of(1L));
        var guard = mock(CpsOrderSyncLockService.Guard.class);
        when(lockService.tryAcquire("jd")).thenReturn(guard); when(guard.isHeld()).thenReturn(true);
        CpsPlatformClient client = mock(CpsPlatformClient.class);
        when(factory.getRequiredClient("jd")).thenReturn(client);
        when(factory.withVendorCode(eq("official"), any())).thenAnswer(i -> ((Supplier<?>)i.getArgument(1)).get());
        CpsOrderDTO order = CpsOrderDTO.builder().platformCode("jd").platformOrderId("order:line").build();
        when(client.queryOrderPage(any())).thenReturn(CpsOrderPageResult.page(List.of(order), null, false));
        when(pageService.persistPage(any())).thenReturn(new int[]{1,0,0});
        when(monitoringService.streams()).thenReturn(List.of());
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(12);
        while (windowMapper.selectCount(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CpsOrderSyncWindowDO>()
                .eq(CpsOrderSyncWindowDO::getStatus,"SUCCESS")) == 0 && System.nanoTime() < deadline) Thread.sleep(100);
        var windows = windowMapper.selectList();
        assertFalse(windows.isEmpty()); assertEquals("SUCCESS", windows.getFirst().getStatus(),windows.toString());
        assertEquals(1, windows.getFirst().getNewCount());
        assertEquals("SUCCESS", batchMapper.selectById(windows.getFirst().getBatchId()).getStatus());
        verify(pageService, atLeastOnce()).persistPage(any());
        when(tenantService.getTenantIds()).thenReturn(List.of());
    }
}
