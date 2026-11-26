package com.qiji.cps.module.cps.job;

import com.qiji.cps.framework.tenant.core.service.TenantFrameworkService;
import com.qiji.cps.framework.tenant.core.util.TenantUtils;
import com.qiji.cps.module.cps.service.order.*;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Starts without infra_job registration; database policies remain the per-stream kill switch. */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "cps.order-automation", name = "enabled", havingValue = "true", matchIfMissing = true)
public class CpsOrderAutomationJob {
    @Resource private TenantFrameworkService tenantService;
    @Resource private CpsOrderAutomationService automationService;
    @Resource private CpsOrderSyncBatchService batchService;
    @Resource private CpsOrderAttributionRetryService attributionRetryService;
    @Resource private CpsOrderSyncMonitoringService monitoringService;
    @Resource private CpsOrderSyncFailureRecoveryService failureRecoveryService;
    private final java.util.Map<String,Long> alerted = new java.util.concurrent.ConcurrentHashMap<>();

    @Scheduled(initialDelayString = "${cps.order-automation.initial-delay-ms:30000}",
            fixedDelayString = "${cps.order-automation.tick-ms:30000}")
    public void tick() {
        for (Long tenant : tenantService.getTenantIds()) {
            TenantUtils.execute(tenant, () -> {
                try { automationService.produceDueWork(); }
                catch (RuntimeException ex) { log.error("CPS_SYNC_PRODUCER_FAILED tenant={} category={}", tenant, ex.getClass().getSimpleName()); }
                try { batchService.dispatchDueWindows(25); }
                catch (RuntimeException ex) { log.error("CPS_SYNC_WORKER_FAILED tenant={} category={}", tenant, ex.getClass().getSimpleName()); }
                try { attributionRetryService.retryPending(100); }
                catch (RuntimeException ex) { log.error("CPS_ATTRIBUTION_RETRY_FAILED tenant={} category={}", tenant, ex.getClass().getSimpleName()); }
                try { failureRecoveryService.compensateDueFailures(20); }
                catch (RuntimeException ex) { log.error("CPS_FAILURE_RECOVERY_FAILED tenant={} category={}", tenant, ex.getClass().getSimpleName()); }
                try {
                    for (var stream : monitoringService.streams()) {
                        Object alerts = stream.get("alerts");
                        if (!(alerts instanceof java.util.List<?> list) || list.isEmpty()) continue;
                        String key = tenant + ":" + stream.get("platformCode") + ":" + stream.get("vendorCode") + ":" + list;
                        long now = System.currentTimeMillis();
                        if (now - alerted.getOrDefault(key, 0L) >= 3_600_000) {
                            log.error("CPS_ORDER_SYNC_ALERT tenant={} platform={} vendor={} reasons={}",
                                    tenant, stream.get("platformCode"), stream.get("vendorCode"), list);
                            alerted.put(key, now);
                        }
                    }
                } catch (RuntimeException ex) { log.error("CPS_SYNC_MONITOR_FAILED tenant={} category={}", tenant, ex.getClass().getSimpleName()); }
            });
        }
    }
}
