package com.qiji.cps.module.cps.service.order;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.qiji.cps.framework.mybatis.core.util.MyBatisUtils;
import com.qiji.cps.framework.tenant.config.TenantProperties;
import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.framework.tenant.core.db.TenantDatabaseInterceptor;
import com.qiji.cps.framework.test.core.ut.BaseDbUnitTest;
import com.qiji.cps.module.cps.client.CpsPlatformClient;
import com.qiji.cps.module.cps.client.CpsPlatformClientFactory;
import com.qiji.cps.module.cps.client.CpsVendorCapability;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.dto.CpsOrderDTO;
import com.qiji.cps.module.cps.client.dto.CpsOrderPageResult;
import com.qiji.cps.module.cps.client.dto.CpsOrderQueryRequest;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncPolicyDO;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncWindowDO;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncPolicyMapper;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncWindowMapper;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Real H2 policy, window, lease and page commits; no scheduler or external API is started. */
@Import({CpsOrderSyncWindowExecutor.class, CpsOrderSyncWindowExecutorDbTest.Config.class})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class CpsOrderSyncWindowExecutorDbTest extends BaseDbUnitTest {
    @TestConfiguration(proxyBeanMethods = false)
    static class Config {
        @Bean TransactionTemplate transactionTemplate(PlatformTransactionManager manager) {
            return new TransactionTemplate(manager);
        }
        @Bean TenantLineInnerInterceptor tenantInterceptor(MybatisPlusInterceptor interceptor) {
            var tenant = new TenantLineInnerInterceptor(new TenantDatabaseInterceptor(new TenantProperties()));
            MyBatisUtils.addInterceptor(interceptor, tenant, 0);
            return tenant;
        }
    }

    @Resource private CpsOrderSyncPolicyMapper policyMapper;
    @Resource private CpsOrderSyncWindowMapper windowMapper;
    @Resource private CpsOrderSyncWindowExecutor executor;
    @Resource private TenantLineInnerInterceptor tenantInterceptor;
    @MockitoBean private CpsPlatformClientFactory factory;
    @MockitoBean private CpsOrderSyncPageService pageService;
    private CpsPlatformClient client;
    private CpsOrderSyncLockService.Guard guard;

    @BeforeEach void setUp() {
        TenantContextHolder.setTenantId(7L);
        client = mock(CpsPlatformClient.class);
        guard = mock(CpsOrderSyncLockService.Guard.class);
        when(guard.isHeld()).thenReturn(true);
        when(factory.getRequiredClient("jd")).thenReturn(client);
        when(factory.withVendorCode(eq("official"), any())).thenAnswer(invocation ->
                ((Supplier<?>) invocation.getArgument(1)).get());
        when(pageService.persistPage(any())).thenReturn(new int[]{1, 0, 0});
    }

    @AfterEach void clearTenant() { TenantContextHolder.clear(); }

    @Test void committedFirstPageSurvivesSecondPageFailureAndRecoveryUsesThePersistedSecondPage() {
        CpsOrderSyncPolicyDO policy = policy(10, null);
        CpsOrderSyncWindowDO window = pendingWindow();
        assertEquals(1, windowMapper.claim(window.getId(), "instance-a", now()));
        CpsOrderSyncWindowDO firstClaim = windowMapper.selectById(window.getId());
        when(client.queryOrderPage(any()))
                .thenReturn(CpsOrderPageResult.page(List.of(order("line-1")), 2, true))
                .thenThrow(CpsVendorException.upstreamRejected("official", "jd", CpsVendorCapability.ORDER_QUERY,
                        "429", "rate limit"))
                .thenReturn(CpsOrderPageResult.page(List.of(order("line-2")), null, false));

        RuntimeException failed = assertThrows(CpsVendorException.class,
                () -> executor.execute(firstClaim, "instance-a", guard));
        CpsOrderSyncWindowDO committed = windowMapper.selectById(window.getId());
        assertEquals(1, committed.getFetchedCount());
        assertEquals(1, committed.getNewCount());
        assertEquals(2, committed.getNextPageNo(), "Only page one committed before the upstream error");
        executor.fail(committed, "instance-a", failed);
        CpsOrderSyncWindowDO waiting = windowMapper.selectById(window.getId());
        assertEquals("RETRY_WAIT", waiting.getStatus());
        assertEquals(1, waiting.getRetryCount());
        assertNull(waiting.getLeaseOwner());
        assertEquals(2, waiting.getNextPageNo());

        // Advance only isolated database retry/rate timestamps; no wall-clock sleep is needed to simulate recovery.
        windowMapper.update(null, new LambdaUpdateWrapper<CpsOrderSyncWindowDO>()
                .eq(CpsOrderSyncWindowDO::getId, window.getId())
                .set(CpsOrderSyncWindowDO::getNextRetryTime, now().minusSeconds(1)));
        policyMapper.updateById(CpsOrderSyncPolicyDO.builder().id(policy.getId())
                .nextRequestTime(now().minusSeconds(1)).build());
        assertEquals(1, windowMapper.claim(window.getId(), "instance-b", now()));
        executor.execute(windowMapper.selectById(window.getId()), "instance-b", guard);

        CpsOrderSyncWindowDO completed = windowMapper.selectById(window.getId());
        assertEquals("SUCCESS", completed.getStatus());
        assertEquals(2, completed.getFetchedCount());
        assertEquals(2, completed.getNewCount());
        assertEquals(1, completed.getRetryCount());
        assertNull(completed.getNextPageNo());
        assertNull(completed.getLeaseOwner());
        ArgumentCaptor<CpsOrderQueryRequest> requests = ArgumentCaptor.forClass(CpsOrderQueryRequest.class);
        verify(client, times(3)).queryOrderPage(requests.capture());
        assertEquals(List.of(1, 2, 2), requests.getAllValues().stream().map(CpsOrderQueryRequest::getPageNo).toList());
        for (CpsOrderQueryRequest request : requests.getAllValues()) {
            assertEquals("2026-11-20 10:00:00", request.getStartTime());
            assertEquals("2026-11-20 11:00:00", request.getEndTime());
        }
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<CpsOrderDTO>> pages = ArgumentCaptor.forClass(List.class);
        verify(pageService, times(2)).persistPage(pages.capture());
        assertEquals(List.of("line-1", "line-2"), pages.getAllValues().stream()
                .map(page -> page.getFirst().getPlatformOrderId()).toList());
    }

    @Test void pageBudgetYieldsItsCommittedNextPageWithoutConsumingFailureRetries() {
        policy(1, null);
        CpsOrderSyncWindowDO window = pendingWindow();
        assertEquals(1, windowMapper.claim(window.getId(), "bounded-worker", now()));
        when(client.queryOrderPage(any()))
                .thenReturn(CpsOrderPageResult.page(List.of(order("line-1")), 2, true));
        executor.execute(windowMapper.selectById(window.getId()), "bounded-worker", guard);

        CpsOrderSyncWindowDO yielded = windowMapper.selectById(window.getId());
        assertEquals("RETRY_WAIT", yielded.getStatus());
        assertEquals(0, yielded.getRetryCount());
        assertEquals(2, yielded.getNextPageNo());
        assertEquals(1, yielded.getFetchedCount());
        assertEquals(1, yielded.getNewCount());
        assertNotNull(yielded.getNextRetryTime());
        assertNull(yielded.getLastErrorCode());
        assertNull(yielded.getLeaseOwner());
        assertNull(yielded.getLeaseUntil());
        verify(client, times(1)).queryOrderPage(any());
        verify(pageService, times(1)).persistPage(any());
    }

    @Test void persistedRateReservationOverFiveSecondsYieldsWithoutAnUpstreamCallOrFailureRetry() {
        LocalDateTime reserved = now().plusMinutes(1);
        CpsOrderSyncPolicyDO policy = policy(10, reserved);
        CpsOrderSyncWindowDO window = pendingWindow();
        assertEquals(1, windowMapper.claim(window.getId(), "limited-worker", now()));
        executor.execute(windowMapper.selectById(window.getId()), "limited-worker", guard);

        CpsOrderSyncWindowDO yielded = windowMapper.selectById(window.getId());
        assertEquals("RETRY_WAIT", yielded.getStatus());
        assertEquals(0, yielded.getRetryCount());
        assertEquals(0, yielded.getFetchedCount());
        assertEquals(1, yielded.getNextPageNo());
        assertEquals(reserved, yielded.getNextRetryTime());
        assertEquals(reserved, policyMapper.selectById(policy.getId()).getNextRequestTime());
        assertNull(yielded.getLeaseOwner());
        assertNull(yielded.getLeaseUntil());
        assertNull(yielded.getLastErrorCode());
        verifyNoInteractions(client, pageService);
        verify(factory, never()).getRequiredClient(any());
    }

    private CpsOrderSyncPolicyDO policy(int maxPages, LocalDateTime nextRequest) {
        CpsOrderSyncPolicyDO policy = CpsOrderAutomationService.defaults("jd", "official");
        policy.setMaxPages(maxPages);
        policy.setRateLimitPerMinute(300);
        policy.setNextRequestTime(nextRequest);
        policy.setTenantId(7L);
        policyMapper.insert(policy);
        return policy;
    }

    private CpsOrderSyncWindowDO pendingWindow() {
        CpsOrderSyncWindowDO window = CpsOrderSyncWindowDO.builder().batchId(1L)
                .platformCode("jd").vendorCode("official").orderScene(0).queryType(4).streamType("ORDER")
                .windowStart(LocalDateTime.of(2026, 11, 20, 10, 0))
                .windowEnd(LocalDateTime.of(2026, 11, 20, 11, 0))
                .status("PENDING").nextPageNo(1).retryCount(0).maxRetryCount(8).build();
        window.setTenantId(7L);
        windowMapper.insert(window);
        return window;
    }

    private static CpsOrderDTO order(String id) {
        return CpsOrderDTO.builder().platformCode("jd").platformOrderId(id).build();
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneId.of("Asia/Shanghai")).truncatedTo(ChronoUnit.SECONDS);
    }
}
