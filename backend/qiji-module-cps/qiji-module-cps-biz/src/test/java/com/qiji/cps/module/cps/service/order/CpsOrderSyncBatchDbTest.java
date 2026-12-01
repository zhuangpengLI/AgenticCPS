package com.qiji.cps.module.cps.service.order;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.qiji.cps.framework.mybatis.core.util.MyBatisUtils;
import com.qiji.cps.framework.tenant.config.TenantProperties;
import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.framework.tenant.core.db.TenantDatabaseInterceptor;
import com.qiji.cps.framework.test.core.ut.BaseDbUnitTest;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncBatchMapper;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncPolicyMapper;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncWindowMapper;
import com.qiji.cps.module.cps.service.platform.CpsPlatformService;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** Verifies the real batch mapper shares the producer transaction and trusted tenant context. */
@Import({CpsOrderSyncBatchServiceImpl.class, CpsOrderSyncBatchDbTest.Config.class})
class CpsOrderSyncBatchDbTest extends BaseDbUnitTest {
    @TestConfiguration(proxyBeanMethods = false)
    @EnableTransactionManagement
    static class Config {
        @Bean
        @org.springframework.context.annotation.Lazy(false)
        TenantLineInnerInterceptor tenantLineInnerInterceptor(MybatisPlusInterceptor interceptor) {
            TenantLineInnerInterceptor tenant = new TenantLineInnerInterceptor(
                    new TenantDatabaseInterceptor(new TenantProperties()));
            MyBatisUtils.addInterceptor(interceptor, tenant, 0);
            return tenant;
        }
        @Bean TransactionTemplate transactionTemplate(PlatformTransactionManager manager) {
            return new TransactionTemplate(manager);
        }
    }

    @Resource private CpsOrderSyncBatchService service;
    @Resource private CpsOrderSyncBatchMapper batchMapper;
    @Resource private CpsOrderSyncWindowMapper windowMapper;
    @Resource private CpsOrderSyncPolicyMapper policyMapper;
    @Resource private TransactionTemplate transactionTemplate;
    @Resource private TenantLineInnerInterceptor tenantLineInnerInterceptor;
    @MockitoBean private CpsOrderSyncLockService lockService;
    @MockitoBean private CpsOrderSyncWindowExecutor executor;
    @MockitoBean private CpsPlatformService platformService;

    @AfterEach void clearTenant() { TenantContextHolder.clear(); }

    @Test
    void typedBatchInsertsKeepWindowScenesBoundariesAndTenantIsolation() {
        TenantContextHolder.setTenantId(1L);
        LocalDateTime start = LocalDateTime.of(2026, 11, 25, 10, 0);
        var batch = service.create("douyin", "csj", "AUTO_RECONCILE", 2, start, start.plusMinutes(30));
        var windows = windowMapper.selectList();
        assertEquals(15, windows.size());
        assertEquals(15, batchMapper.selectById(batch.getId()).getTotalWindows());
        assertEquals(Set.of(1, 2, 3, 4, 5), windows.stream().map(window -> window.getOrderScene()).collect(Collectors.toSet()));
        assertTrue(windows.stream().allMatch(window -> Long.valueOf(1).equals(window.getTenantId())
                && batch.getId().equals(window.getBatchId()) && "ORDER".equals(window.getStreamType())
                && Duration.between(window.getWindowStart(), window.getWindowEnd()).equals(Duration.ofMinutes(10))));

        TenantContextHolder.setTenantId(2L);
        assertTrue(windowMapper.selectList().isEmpty());
        assertTrue(batchMapper.selectList().isEmpty());
    }

    @Test
    void rollbackAfterRealBatchExecutionLeavesNeitherBatchNorWindows() {
        TenantContextHolder.setTenantId(1L);
        LocalDateTime start = LocalDateTime.of(2026, 11, 25, 10, 0);
        assertThrows(IllegalStateException.class, () -> transactionTemplate.executeWithoutResult(tx -> {
            service.create("douyin", "csj", "AUTO_RECONCILE", 2, start, start.plusMinutes(30));
            assertEquals(1, batchMapper.selectList().size());
            assertEquals(15, windowMapper.selectList().size());
            throw new IllegalStateException("force outer rollback after batch flush");
        }));
        assertTrue(batchMapper.selectList().isEmpty());
        assertTrue(windowMapper.selectList().isEmpty());
    }

    @Test
    void windowPlanningFailureRollsBackThePreviouslyInsertedBatch() {
        TenantContextHolder.setTenantId(1L);
        var policy = CpsOrderAutomationService.defaults("douyin", "csj");
        policy.setWindowMinutes(0);
        policyMapper.insert(policy);
        LocalDateTime start = LocalDateTime.of(2026, 11, 25, 10, 0);
        assertThrows(IllegalArgumentException.class,
                () -> service.create("douyin", "csj", "AUTO_RECONCILE", 2, start, start.plusMinutes(30)));
        assertTrue(batchMapper.selectList().isEmpty());
        assertTrue(windowMapper.selectList().isEmpty());
    }
}
