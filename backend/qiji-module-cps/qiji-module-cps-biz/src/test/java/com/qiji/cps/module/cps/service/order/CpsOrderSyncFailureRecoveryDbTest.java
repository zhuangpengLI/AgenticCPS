package com.qiji.cps.module.cps.service.order;

import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.framework.test.core.ut.BaseDbUnitTest;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncBatchDO;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncFailureDO;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncPolicyDO;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncBatchMapper;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncFailureMapper;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncPolicyMapper;
import com.qiji.cps.module.cps.service.platform.CpsPlatformService;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Import({
        CpsOrderSyncFailureRecoveryServiceImpl.class,
        CpsOrderSyncBatchServiceImpl.class,
        CpsOrderSyncFailureRecoveryDbTest.Config.class
})
class CpsOrderSyncFailureRecoveryDbTest extends BaseDbUnitTest {

    @TestConfiguration
    static class Config {
        @Bean
        TransactionTemplate transactionTemplate(PlatformTransactionManager manager) {
            return new TransactionTemplate(manager);
        }
    }

    @Resource
    private CpsOrderSyncFailureRecoveryService failureRecoveryService;
    @Resource
    private CpsOrderSyncFailureMapper failureMapper;
    @Resource
    private CpsOrderSyncBatchMapper batchMapper;
    @Resource
    private CpsOrderSyncPolicyMapper policyMapper;

    @MockitoBean
    private CpsOrderSyncLockService lockService;
    @MockitoBean
    private CpsOrderSyncWindowExecutor windowExecutor;
    @MockitoBean
    private CpsPlatformService platformService;

    @AfterEach
    void clearTenant() {
        TenantContextHolder.clear();
    }

    @Test
    void compensateDueFailures_marksReversedTimeRangeDeadWithoutUnexpectedRollbackAndContinuesQueue() {
        TenantContextHolder.setTenantId(1L);
        CpsOrderSyncFailureDO reversed = insertDueFailure(
                "order-sync-failure:reversed-range",
                "queryType=4,orderScene=1,startTime=2026-09-01 15:30:00,endTime=2026-09-01 15:10:00,pageNo=1",
                LocalDateTime.now().minusMinutes(5));
        CpsOrderSyncFailureDO valid = insertDueFailure(
                "order-sync-failure:valid-range",
                "queryType=4,orderScene=1,startTime=2026-09-01 12:40:00,endTime=2026-09-01 15:10:00,pageNo=1",
                LocalDateTime.now().minusMinutes(4));

        int processed = failureRecoveryService.compensateDueFailures(20);

        assertEquals(2, processed);
        CpsOrderSyncFailureDO savedReversed = failureMapper.selectById(reversed.getId());
        assertEquals("DEAD", savedReversed.getStatus());
        assertNull(savedReversed.getRecoveryBatchId());
        assertTrue(savedReversed.getFailureReason().contains("UNREPLAYABLE_REQUEST"));

        CpsOrderSyncFailureDO savedValid = failureMapper.selectById(valid.getId());
        assertEquals("RETRYING", savedValid.getStatus());
        assertNotNull(savedValid.getRecoveryBatchId());
        CpsOrderSyncBatchDO batch = batchMapper.selectById(savedValid.getRecoveryBatchId());
        assertNotNull(batch);
        assertEquals("FAILURE_RECOVERY", batch.getBatchType());
        assertTrue(batch.getTotalWindows() > 0);
    }

    @Test
    void compensateDueFailures_marksDeadWithoutUnexpectedRollbackWhenBatchCreateRejectsInsideTransactional() {
        TenantContextHolder.setTenantId(1L);
        CpsOrderSyncPolicyDO invalidPolicy = CpsOrderAutomationService.defaults("taobao", "dataoke");
        invalidPolicy.setWindowMinutes(0);
        invalidPolicy.setTenantId(1L);
        policyMapper.insert(invalidPolicy);

        CpsOrderSyncFailureDO failure = insertDueFailure(
                "order-sync-failure:invalid-policy-window",
                "queryType=4,orderScene=1,startTime=2026-09-01 12:40:00,endTime=2026-09-01 15:10:00,pageNo=1",
                LocalDateTime.now().minusMinutes(5));

        int processed = failureRecoveryService.compensateDueFailures(20);

        assertEquals(1, processed);
        CpsOrderSyncFailureDO saved = failureMapper.selectById(failure.getId());
        assertEquals("DEAD", saved.getStatus());
        assertNull(saved.getRecoveryBatchId());
        assertTrue(saved.getFailureReason().contains("UNREPLAYABLE_REQUEST"));
    }

    @Test
    void compensateDueFailures_marksZeroWidthTimeRangeDeadWithoutCreatingEmptyBatch() {
        TenantContextHolder.setTenantId(1L);
        CpsOrderSyncFailureDO zeroWidth = insertDueFailure(
                "order-sync-failure:zero-width",
                "queryType=4,orderScene=1,startTime=2026-09-01 15:10:00,endTime=2026-09-01 15:10:00,pageNo=1",
                LocalDateTime.now().minusMinutes(5));

        int processed = failureRecoveryService.compensateDueFailures(20);

        assertEquals(1, processed);
        CpsOrderSyncFailureDO saved = failureMapper.selectById(zeroWidth.getId());
        assertEquals("DEAD", saved.getStatus());
        assertNull(saved.getRecoveryBatchId());
        assertTrue(batchMapper.selectList().isEmpty());
    }

    private CpsOrderSyncFailureDO insertDueFailure(String idempotencyKey, String requestSnapshot, LocalDateTime nextRetryTime) {
        CpsOrderSyncFailureDO failure = CpsOrderSyncFailureDO.builder()
                .platformCode("taobao")
                .vendorCode("dataoke")
                .orderScene(1)
                .queryType("4")
                .paginationMode("PAGE")
                .pageNo(1)
                .failureStage("QUERY_PAGE")
                .requestSnapshot(requestSnapshot)
                .failureReason("CPS vendor unavailable for platform taobao")
                .status("PENDING")
                .retryCount(0)
                .maxRetryCount(3)
                .nextRetryTime(nextRetryTime)
                .idempotencyKey(idempotencyKey)
                .version(0)
                .build();
        failure.setTenantId(1L);
        failureMapper.insert(failure);
        return failure;
    }
}
