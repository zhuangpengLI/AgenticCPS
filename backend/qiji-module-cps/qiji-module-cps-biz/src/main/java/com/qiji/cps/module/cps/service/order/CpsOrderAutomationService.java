package com.qiji.cps.module.cps.service.order;

import com.qiji.cps.module.cps.dal.dataobject.order.*;
import com.qiji.cps.module.cps.dal.dataobject.platform.CpsPlatformDO;
import com.qiji.cps.module.cps.dal.mysql.order.*;
import com.qiji.cps.module.cps.service.platform.CpsPlatformService;
import jakarta.annotation.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.*;
import java.util.*;

/** Durable work producer. Planning and its frontier commit in the same database transaction. */
@Service
public class CpsOrderAutomationService {
    @Resource private CpsPlatformService platformService;
    @Resource private CpsOrderSyncPolicyMapper policyMapper;
    @Resource private CpsOrderSyncBatchService batchService;
    @Resource private TransactionTemplate transactionTemplate;
    @Resource private com.qiji.cps.module.cps.client.CpsPlatformClientFactory clientFactory;
    private static final Set<String> BOOTSTRAP = Set.of("jd", "vip", "douyin", "meituan");

    public int produceDueWork() {
        int count = 0;
        List<CpsOrderSyncPolicyDO> allEnabledPolicies = policyMapper.enabled();
        for (CpsPlatformDO platform : platformService.getEnabledPlatformList()) {
            try {
                String code = platform.getPlatformCode();
                String activeVendor = platform.getActiveVendorCode();
                Map<String, CpsOrderSyncPolicyDO> targetPolicies = new LinkedHashMap<>();
                if (allEnabledPolicies != null) {
                    for (CpsOrderSyncPolicyDO enabledPolicy : allEnabledPolicies) {
                        if (enabledPolicy != null
                                && Objects.equals(code, enabledPolicy.getPlatformCode())
                                && enabledPolicy.getVendorCode() != null
                                && !enabledPolicy.getVendorCode().isBlank()) {
                            targetPolicies.put(enabledPolicy.getVendorCode(), enabledPolicy);
                        }
                    }
                }
                if (activeVendor != null && !activeVendor.isBlank() && !targetPolicies.containsKey(activeVendor)) {
                    CpsOrderSyncPolicyDO activePolicy = policyMapper.find(code, activeVendor);
                    if (activePolicy == null && BOOTSTRAP.contains(code)) {
                        activePolicy = defaults(code, activeVendor);
                        try {
                            policyMapper.insert(activePolicy);
                        } catch (DuplicateKeyException race) {
                            activePolicy = policyMapper.find(code, activeVendor);
                        }
                    }
                    if (activePolicy != null && Boolean.TRUE.equals(activePolicy.getEnabled())) {
                        targetPolicies.put(activeVendor, activePolicy);
                    }
                }
                for (CpsOrderSyncPolicyDO policy : targetPolicies.values()) {
                    if (policy == null || !Boolean.TRUE.equals(policy.getEnabled()) || policy.getId() == null) {
                        continue;
                    }
                    Long id = policy.getId();
                    Integer created = transactionTemplate.execute(
                            status -> produceLocked(id, LocalDateTime.now(ZoneId.of("Asia/Shanghai"))));
                    count += created == null ? 0 : created;
                }
            } catch (RuntimeException ex) {
                org.slf4j.LoggerFactory.getLogger(getClass()).error("CPS_SYNC_PRODUCTION_FAILED platform={} category={}",
                        platform.getPlatformCode(), ex.getClass().getSimpleName());
            }
        }
        return count;
    }

    int produceLocked(Long id, LocalDateTime now) {
        CpsOrderSyncPolicyDO p = policyMapper.lock(id);
        if (p == null || !Boolean.TRUE.equals(p.getEnabled())) return 0;
        validate(p);
        int count = 0;
        LocalDateTime upper = now.minusSeconds(p.getSafetyDelaySeconds()).withNano(0);
        if (p.getNextRunTime() == null || !p.getNextRunTime().isAfter(now)) {
            LocalDateTime from = p.getPlannedThrough() == null ? upper.minusHours(3)
                    : p.getPlannedThrough().minusMinutes(p.getOverlapMinutes());
            // Catch up outages in bounded chunks, never jump the planning frontier to 'now'.
            LocalDateTime to = from.plusDays(1).isBefore(upper) ? from.plusDays(1) : upper;
            if (from.isBefore(to)) {
                batchService.create(p.getPlatformCode(), p.getVendorCode(), "AUTO_INCREMENTAL", p.getQueryType(), from, to);
                if(supportsRefund(p)) {
                    batchService.create(p.getPlatformCode(),p.getVendorCode(),"AUTO_REFUND_INCREMENTAL",4,from,to); count++;
                }
                p.setPlannedThrough(to);
                count++;
            }
            p.setNextRunTime(now.plusSeconds(p.getIntervalSeconds()));
        }
        if (p.getNextReconcileTime() == null || !p.getNextReconcileTime().isAfter(now)) {
            // Creation/payment compensation finds orders absent from the update stream.
            int historyType = ("douyin".equals(p.getPlatformCode()) || "meituan".equals(p.getPlatformCode())) ? 2 : 1;
            int days = p.getNextReconcileTime() == null ? p.getLookbackDays() : p.getReconcileDays();
            batchService.create(p.getPlatformCode(), p.getVendorCode(), "AUTO_RECONCILE", historyType, upper.minusDays(days), upper);
            batchService.create(p.getPlatformCode(),p.getVendorCode(),"AUTO_UPDATE_RECONCILE",p.getQueryType(),upper.minusDays(p.getReconcileDays()),upper);
            count++;
            if(supportsRefund(p)) {
                batchService.create(p.getPlatformCode(),p.getVendorCode(),"AUTO_REFUND_RECONCILE",4,upper.minusDays(Math.min(days,60)),upper);count++;
            }
            p.setNextReconcileTime(now.plusHours(p.getReconcileIntervalHours()));
            count++;
        }
        policyMapper.updateById(p);
        return count;
    }
    private boolean supportsRefund(CpsOrderSyncPolicyDO policy) {
        var vendor=clientFactory.getVendorClient(policy.getVendorCode(),policy.getPlatformCode());
        return vendor!=null && vendor.supportsRefundQuery();
    }

    public CpsOrderSyncPolicyDO getPolicy(String platform, String vendor) { return policyMapper.find(platform, vendor); }
    public void savePolicy(CpsOrderSyncPolicyDO policy) {
        validate(policy);
        transactionTemplate.executeWithoutResult(status -> savePolicyLocked(policy));
    }
    private void savePolicyLocked(CpsOrderSyncPolicyDO policy) {
        CpsOrderSyncPolicyDO old = policyMapper.find(policy.getPlatformCode(), policy.getVendorCode());
        if (old != null) old = policyMapper.lock(old.getId());
        policy.setOrderScene(0);
        // Operational state cannot be supplied by an API request.
        if (old == null) {
            policy.setId(null); policy.setPlannedThrough(null); policy.setNextRunTime(null);
            policy.setNextReconcileTime(null); policy.setNextRequestTime(null); policyMapper.insert(policy);
        } else {
            policy.setId(old.getId()); policy.setPlannedThrough(old.getPlannedThrough());
            policy.setNextRunTime(old.getNextRunTime()); policy.setNextReconcileTime(old.getNextReconcileTime());
            policy.setNextRequestTime(old.getNextRequestTime()); policyMapper.updateById(policy);
        }
    }

    public static CpsOrderSyncPolicyDO defaults(String platform, String vendor) {
        boolean csj = "douyin".equals(platform) && "csj".equals(vendor);
        return CpsOrderSyncPolicyDO.builder().platformCode(platform).vendorCode(vendor).orderScene(0).enabled(true)
                .queryType(4).intervalSeconds(csj ? 30 : "jd".equals(platform) ? 60 : "meituan".equals(platform) ? 600 : 300)
                .lookbackDays(30).overlapMinutes(csj ? 1 : 5).safetyDelaySeconds(csj ? 60 : 300)
                .windowMinutes(csj ? 10 : 60).pageSize(csj ? 50 : 100).maxPages(20)
                .maxConcurrency(1).rateLimitPerMinute(csj ? 60 : 30).maxRetryCount(8)
                .requestTimeoutSeconds(30)
                .reconcileDays(7).reconcileIntervalHours(24).build();
    }

    public static void validate(CpsOrderSyncPolicyDO p) {
        if (p == null || p.getPlatformCode() == null || p.getVendorCode() == null
                || p.getQueryType() == null || p.getQueryType() < 1 || p.getQueryType() > 4
                || !within(p.getIntervalSeconds(), 10, 86400) || !within(p.getWindowMinutes(), 1, 60)
                || !within(p.getPageSize(), 1, 100) || !within(p.getMaxPages(), 1, 100)
                || !within(p.getRateLimitPerMinute(), 1, 300) || !within(p.getMaxRetryCount(), 1, 20)
                || !within(p.getSafetyDelaySeconds(), 0, 3600) || !within(p.getOverlapMinutes(), 0, 20)
                || !within(p.getLookbackDays(), 1, 90) || !within(p.getReconcileDays(), 1, 90)
                || !within(p.getReconcileIntervalHours(), 1, 168) || !Objects.equals(p.getMaxConcurrency(), 1))
            throw new IllegalArgumentException("Invalid order synchronization policy");
        if (!within(p.getRequestTimeoutSeconds(), 1, 60)) throw new IllegalArgumentException("Invalid request timeout");
        if ("jd".equals(p.getPlatformCode()) && "official".equals(p.getVendorCode()) && !Set.of(1,4).contains(p.getQueryType()))
            throw new IllegalArgumentException("JD official supports creation/update time only");
        if("vip".equals(p.getPlatformCode()) && "official".equals(p.getVendorCode()) && !Set.of(1,4).contains(p.getQueryType()))
            throw new IllegalArgumentException("VIP official supports creation/update time only");
        if("meituan".equals(p.getPlatformCode()) && "official".equals(p.getVendorCode()) && !Set.of(2,4).contains(p.getQueryType()))
            throw new IllegalArgumentException("Meituan official supports payment/update time only");
        if ("douyin".equals(p.getPlatformCode()) && "csj".equals(p.getVendorCode())
                && (!Set.of(2,4).contains(p.getQueryType()) || p.getPageSize() > 50))
            throw new IllegalArgumentException("CSJ requires pay/update time and page size <= 50");
    }
    private static boolean within(Integer value, int min, int max) { return value != null && value >= min && value <= max; }
}
