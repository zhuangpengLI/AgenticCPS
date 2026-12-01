package com.qiji.cps.module.cps.service.order;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.qiji.cps.module.cps.client.*;
import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.dal.dataobject.order.*;
import com.qiji.cps.module.cps.dal.mysql.order.*;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Bounded paged worker. Every committed page is fenced by its database lease owner. */
@Service
public class CpsOrderSyncWindowExecutor {
    @Resource private CpsPlatformClientFactory clientFactory;
    @Resource private CpsOrderSyncPageService pageService;
    @Resource private CpsOrderSyncWindowMapper windowMapper;
    @Resource private CpsOrderSyncPolicyMapper policyMapper;
    @Resource private TransactionTemplate transactionTemplate;
    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public void execute(CpsOrderSyncWindowDO window, String owner, CpsOrderSyncLockService.Guard guard) {
        CpsOrderSyncPolicyDO policy = policyMapper.find(window.getPlatformCode(), window.getVendorCode());
        if (policy == null) policy = CpsOrderAutomationService.defaults(window.getPlatformCode(), window.getVendorCode());
        CpsOrderAutomationService.validate(policy);
        CpsOrderSyncPolicyDO effective = policy;
        Set<String> visited = new HashSet<>();
        if (window.getCursorHistory() != null && !window.getCursorHistory().isBlank())
            visited.addAll(Arrays.asList(window.getCursorHistory().split(",")));
        int page = window.getNextPageNo() == null ? 1 : window.getNextPageNo();
        String cursor = window.getNextCursor();
        for (int attempt = 0; attempt < policy.getMaxPages(); attempt++) {
            if (!guard.isHeld()) throw new IllegalStateException("SYNC_LOCK_LOST");
            // Rate reservation persists across job ticks and instance changes. Yield rather than busy-wait.
            LocalDateTime nextRequest = reserveRequest(effective);
            while(nextRequest!=null) {
                long waitMillis=Math.max(1,Duration.between(now(),nextRequest).toMillis()+1);
                if(waitMillis>5000) { yieldWindow(window.getId(),owner,nextRequest);return; }
                try { Thread.sleep(waitMillis); }
                catch(InterruptedException interrupted) { Thread.currentThread().interrupt();throw new IllegalStateException("SYNC_INTERRUPTED"); }
                nextRequest=reserveRequest(effective);
            }
            CpsOrderQueryRequest req = new CpsOrderQueryRequest();
            req.setQueryType(window.getQueryType());
            req.setOrderScene(window.getOrderScene() == 0 ? null : window.getOrderScene());
            if("REFUND".equals(window.getStreamType())) req.setRefundTimeType(window.getOrderScene());
            req.setStartTime(window.getWindowStart().format(DTF)); req.setEndTime(window.getWindowEnd().format(DTF));
            req.setPageNo(page); req.setPageSize(policy.getPageSize()); req.setPositionIndex(cursor);
            CpsOrderPageResult result = query(window, req, policy.getRequestTimeoutSeconds());
            validatePage(result, page, cursor, visited);
            List<CpsOrderDTO> orders = result.getItems();
            for (CpsOrderDTO order : orders) {
                if (!isAllowedOrderPlatform(window, order)) throw new IllegalStateException("PLATFORM_MISMATCH");
                order.setVendorCode(window.getVendorCode());
                order.setSyncBatchNo("window:" + window.getId() + ":" + page + ":" + Objects.toString(cursor, ""));
            }
            transactionTemplate.executeWithoutResult(tx -> {
                CpsOrderSyncWindowDO locked = requireOwned(window.getId(), owner);
                if (!guard.isHeld()) throw new IllegalStateException("SYNC_LOCK_LOST");
                int[] stats = orders.isEmpty() ? new int[]{0,0,0} : "REFUND".equals(window.getStreamType())
                        ? pageService.persistRefundPage(orders) : pageService.persistPage(orders);
                if(!guard.isHeld()) throw new IllegalStateException("SYNC_LOCK_LOST");
                // Cursor and business changes share this commit. Failed persistence cannot advance it.
                LambdaUpdateWrapper<CpsOrderSyncWindowDO> update = owned(window.getId(), owner)
                        .set(CpsOrderSyncWindowDO::getPaginationMode, result.getPaginationMode().name())
                        .set(CpsOrderSyncWindowDO::getNextCursor, result.getNextCursor())
                        .set(CpsOrderSyncWindowDO::getNextPageNo, result.getNextPageNo())
                        .set(CpsOrderSyncWindowDO::getCursorHistory, String.join(",", visited))
                        .set(CpsOrderSyncWindowDO::getFetchedCount, n(locked.getFetchedCount()) + orders.size())
                        .set(CpsOrderSyncWindowDO::getNewCount, n(locked.getNewCount()) + stats[0])
                        .set(CpsOrderSyncWindowDO::getUpdateCount, n(locked.getUpdateCount()) + stats[1])
                        .set(CpsOrderSyncWindowDO::getSkipCount, n(locked.getSkipCount()) + stats[2]);
                if (!result.isHasMore()) update.set(CpsOrderSyncWindowDO::getStatus, "SUCCESS")
                        .set(CpsOrderSyncWindowDO::getCompletedTime, now())
                        .set(CpsOrderSyncWindowDO::getLastErrorCode, null).set(CpsOrderSyncWindowDO::getLastErrorMessage, null)
                        .set(CpsOrderSyncWindowDO::getLeaseOwner, null).set(CpsOrderSyncWindowDO::getLeaseUntil, null);
                else update.set(CpsOrderSyncWindowDO::getLeaseUntil,now().plusMinutes(2));
                if (windowMapper.update(null, update) != 1) throw new IllegalStateException("SYNC_LEASE_LOST");
            });
            if (!result.isHasMore()) return;
            cursor = result.getNextCursor(); page = result.getNextPageNo() == null ? page + 1 : result.getNextPageNo();
        }
        yieldWindow(window.getId(), owner, now());
    }

    private CpsOrderPageResult query(CpsOrderSyncWindowDO window, CpsOrderQueryRequest req, int timeoutSeconds) {
        Long tenant = com.qiji.cps.framework.tenant.core.context.TenantContextHolder.getRequiredTenantId();
        var future = new java.util.concurrent.FutureTask<CpsOrderPageResult>(() ->
                com.qiji.cps.framework.tenant.core.util.TenantUtils.execute(tenant, () ->
                        clientFactory.withVendorCode(window.getVendorCode(),
                                () -> "REFUND".equals(window.getStreamType())
                                        ? clientFactory.getVendorClient(window.getVendorCode(),window.getPlatformCode()).queryRefundPage(req,
                                            clientFactory.getVendorConfig(window.getVendorCode(),window.getPlatformCode()))
                                        : queryOrderPageForWindow(window, req))));
        Thread.ofVirtual().name("cps-order-query").start(future);
        try { return future.get(timeoutSeconds, java.util.concurrent.TimeUnit.SECONDS); }
        catch (java.util.concurrent.TimeoutException timeout) { future.cancel(true); throw new IllegalStateException("UPSTREAM_TIMEOUT"); }
        catch (InterruptedException interrupted) { future.cancel(true); Thread.currentThread().interrupt(); throw new IllegalStateException("SYNC_INTERRUPTED"); }
        catch (java.util.concurrent.ExecutionException failure) {
            Throwable cause = failure.getCause();
            while(cause!=null && cause.getClass()==RuntimeException.class && cause.getCause()!=null) cause=cause.getCause();
            if (cause instanceof RuntimeException runtime) throw runtime;
            throw new IllegalStateException("UPSTREAM_QUERY_FAILED");
        }
    }

    private CpsOrderPageResult queryOrderPageForWindow(CpsOrderSyncWindowDO window, CpsOrderQueryRequest req) {
        CpsPlatformClient platformClient = clientFactory.getClient(window.getPlatformCode());
        if (platformClient != null) {
            return platformClient.queryOrderPage(req);
        }
        CpsApiVendorClient vendorClient = clientFactory.getVendorClient(window.getVendorCode(), window.getPlatformCode());
        CpsVendorConfig vendorConfig = clientFactory.getVendorConfig(window.getVendorCode(), window.getPlatformCode());
        if (vendorClient != null && vendorConfig != null) {
            return vendorClient.queryOrderPage(req, vendorConfig);
        }
        return clientFactory.getRequiredClient(window.getPlatformCode()).queryOrderPage(req);
    }

    static boolean isAllowedOrderPlatform(CpsOrderSyncWindowDO window, CpsOrderDTO order) {
        if (window == null || order == null || order.getPlatformCode() == null || order.getPlatformCode().isBlank()) {
            return false;
        }
        if (window.getPlatformCode().equals(order.getPlatformCode())) {
            return true;
        }
        return "union".equalsIgnoreCase(window.getPlatformCode())
                && "jutuike".equalsIgnoreCase(window.getVendorCode());
    }

    static void validatePage(CpsOrderPageResult result, int page, String cursor, Set<String> visited) {
        if (result == null || result.getPaginationMode() == null || result.getItems() == null)
            throw new IllegalStateException("INVALID_PAGE_RESPONSE");
        if (!result.isHasMore()) return;
        if (result.getPaginationMode() == CpsOrderPaginationMode.CURSOR) {
            String next = result.getNextCursor();
            if (next == null || next.isBlank() || next.equals(cursor)
                    || !visited.add(cn.hutool.crypto.digest.DigestUtil.sha256Hex(next)))
                throw new IllegalStateException("INVALID_OR_REPEATED_CURSOR");
            if (visited.size() > 1000) throw new IllegalStateException("CURSOR_HISTORY_LIMIT");
            // Some verified cursor APIs legally return an empty intermediate page.
        } else if (result.getNextPageNo() == null || result.getNextPageNo() <= page || result.getItems().isEmpty()) {
            throw new IllegalStateException("EMPTY_OR_INVALID_PAGE_CONTINUATION");
        }
    }

    private LocalDateTime reserveRequest(CpsOrderSyncPolicyDO policy) {
        if (policy.getId() == null) return null;
        return transactionTemplate.execute(tx -> {
            CpsOrderSyncPolicyDO locked = policyMapper.lock(policy.getId());
            if (!Boolean.TRUE.equals(locked.getEnabled())) throw new IllegalStateException("SYNC_POLICY_DISABLED");
            LocalDateTime now = now();
            if (locked.getNextRequestTime() != null && locked.getNextRequestTime().isAfter(now)) return locked.getNextRequestTime();
            policyMapper.updateById(CpsOrderSyncPolicyDO.builder().id(policy.getId())
                    .nextRequestTime(nextReservationTime(now, policy.getRateLimitPerMinute())).build());
            return null;
        });
    }

    static LocalDateTime nextReservationTime(LocalDateTime now, int requestsPerMinute) {
        long intervalNanos = (60_000_000_000L + requestsPerMinute - 1) / requestsPerMinute;
        LocalDateTime candidate = now.plusNanos(intervalNanos);
        LocalDateTime millis = candidate.truncatedTo(java.time.temporal.ChronoUnit.MILLIS);
        // Match DATETIME(3), rounding up so database precision never shortens the rate interval.
        return millis.equals(candidate) ? millis : millis.plusNanos(1_000_000);
    }

    public void fail(CpsOrderSyncWindowDO window, String owner, RuntimeException ex) {
        transactionTemplate.executeWithoutResult(tx -> {
            CpsOrderSyncWindowDO locked = requireOwned(window.getId(), owner);
            int retries = n(locked.getRetryCount()) + 1;
            int max = locked.getMaxRetryCount() == null ? 8 : locked.getMaxRetryCount();
            boolean dead = retries >= max;
            // Persist only a classified message, never untrusted upstream payload/credentials.
            String code = ex instanceof CpsVendorException vendor
                    ? Objects.toString(vendor.getCode(),"UPSTREAM_FAILURE")+":"+Objects.toString(vendor.getUpstreamCode(),"UNKNOWN") : "SYNC_FAILURE";
            code=code.replaceAll("[^A-Za-z0-9_.:-]","");
            if(code.length()>64) code=code.substring(0,64);
            windowMapper.update(null, owned(window.getId(), owner)
                    .set(CpsOrderSyncWindowDO::getStatus, dead ? "DEAD" : "RETRY_WAIT")
                    .set(CpsOrderSyncWindowDO::getRetryCount, retries)
                    .set(CpsOrderSyncWindowDO::getNextRetryTime, dead ? null : now().plusSeconds(Math.min(3600, 30L << Math.min(retries - 1, 7))))
                    .set(CpsOrderSyncWindowDO::getLastErrorCode, code)
                    .set(CpsOrderSyncWindowDO::getLastErrorMessage, safeMessage(ex))
                    .set(CpsOrderSyncWindowDO::getLeaseOwner, null).set(CpsOrderSyncWindowDO::getLeaseUntil, null));
        });
    }

    private void yieldWindow(Long id, String owner, LocalDateTime next) {
        if (windowMapper.update(null, owned(id, owner).set(CpsOrderSyncWindowDO::getStatus, "RETRY_WAIT")
                .set(CpsOrderSyncWindowDO::getNextRetryTime, next)
                .set(CpsOrderSyncWindowDO::getLeaseOwner, null).set(CpsOrderSyncWindowDO::getLeaseUntil, null)) != 1)
            throw new IllegalStateException("SYNC_LEASE_LOST");
    }
    private CpsOrderSyncWindowDO requireOwned(Long id, String owner) {
        CpsOrderSyncWindowDO row = windowMapper.lock(id);
        if (row == null || !"RUNNING".equals(row.getStatus()) || !owner.equals(row.getLeaseOwner())
                || row.getLeaseUntil() == null || !row.getLeaseUntil().isAfter(now())) throw new IllegalStateException("SYNC_LEASE_LOST");
        return row;
    }
    private LambdaUpdateWrapper<CpsOrderSyncWindowDO> owned(Long id, String owner) {
        return new LambdaUpdateWrapper<CpsOrderSyncWindowDO>().eq(CpsOrderSyncWindowDO::getId, id)
                .eq(CpsOrderSyncWindowDO::getLeaseOwner, owner).eq(CpsOrderSyncWindowDO::getStatus, "RUNNING");
    }
    private static int n(Integer value) { return value == null ? 0 : value; }
    private static LocalDateTime now() { return LocalDateTime.now(ZoneId.of("Asia/Shanghai")); }
    static String safeMessage(Exception ex) {
        String message = Objects.toString(ex.getMessage(), ex.getClass().getSimpleName());
        message = message.replaceAll("(?i)(authkey|access.?token|token|app.?secret|secret|password|authorization)([\\\"'\\s:=]+)[^,\\\"'\\s}&]+", "$1$2***")
                .replaceAll("(?<!\\d)1[3-9]\\d{9}(?!\\d)", "***");
        return message.substring(0, Math.min(900, message.length()));
    }
}
