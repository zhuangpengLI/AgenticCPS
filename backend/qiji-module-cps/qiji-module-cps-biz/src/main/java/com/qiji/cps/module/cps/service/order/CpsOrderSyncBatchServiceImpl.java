package com.qiji.cps.module.cps.service.order;
import com.qiji.cps.framework.common.pojo.PageResult;
import com.qiji.cps.module.cps.dal.dataobject.order.*;
import com.qiji.cps.module.cps.dal.mysql.order.*;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*; import java.util.*;

@Service public class CpsOrderSyncBatchServiceImpl implements CpsOrderSyncBatchService {
    private static final LocalDateTime MIN_SYNC_TIME = LocalDateTime.of(2000, 1, 1, 0, 0);

    @Resource private CpsOrderSyncBatchMapper batchMapper; @Resource private CpsOrderSyncWindowMapper windowMapper;
    @Resource private CpsOrderSyncPolicyMapper policyMapper;
    @Resource private CpsOrderSyncLockService lockService;
    @Resource private CpsOrderSyncWindowExecutor windowExecutor;
    @Resource private com.qiji.cps.module.cps.service.platform.CpsPlatformService platformService;
    private final Set<String> inFlight=java.util.concurrent.ConcurrentHashMap.newKeySet();
    @Override public int dispatchDueWindows(int limit) {
        Long tenant=com.qiji.cps.framework.tenant.core.context.TenantContextHolder.getRequiredTenantId();
        int dispatched=0;
        for(var platform:platformService.getEnabledPlatformList()) {
            String code=platform.getPlatformCode(),key=tenant+":"+code;
            if(!inFlight.add(key)) continue;
            Thread.ofVirtual().name("cps-sync-"+code).start(() -> {
                try {
                    com.qiji.cps.framework.tenant.core.util.TenantUtils.execute(tenant, () ->
                            executeCandidates(windowMapper.selectExecutableForPlatform(LocalDateTime.now(),Math.max(1,Math.min(limit,25)),code)));
                } catch(RuntimeException ex) {
                    org.slf4j.LoggerFactory.getLogger(getClass()).error("CPS_SYNC_DISPATCH_FAILED platform={} category={}",code,ex.getClass().getSimpleName());
                } finally { inFlight.remove(key); }
            });
            dispatched++;
        }
        return dispatched;
    }
    @Override @Transactional(rollbackFor = Exception.class)
    public CpsOrderSyncBatchDO create(String platform, String vendor, String type, Integer queryType, LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null || start.isAfter(end) || start.isBefore(MIN_SYNC_TIME) || end.isBefore(MIN_SYNC_TIME)) {
            throw new IllegalArgumentException("同步时间范围无效");
        }
        boolean durableAutomatic=type!=null && (type.startsWith("AUTO_") || "FAILURE_RECOVERY".equals(type));
        String no = durableAutomatic ? "sync-"+cn.hutool.crypto.digest.DigestUtil.sha256Hex(platform+"|"+vendor+"|"+type+"|"+queryType+"|"+start+"|"+end).substring(0,56)
                : "sync-" + UUID.randomUUID().toString().replace("-", "");
        if(durableAutomatic) {
            var existing=batchMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CpsOrderSyncBatchDO>()
                    .eq(CpsOrderSyncBatchDO::getBatchNo,no));
            if(existing!=null) return existing;
        }
        CpsOrderSyncBatchDO batch = CpsOrderSyncBatchDO.builder().batchNo(no).batchType(type == null ? "MANUAL" : type)
                // A compensation batch is normally used to recover orders by
                // payment date.  Update-time (4) is for the rolling status job
                // and can miss old paid orders whose last update is outside
                // the selected historical range.
                .queryType(queryType == null ? 2 : queryType).platformCode(platform).vendorCode(vendor == null ? "OFFICIAL" : vendor)
                .startTime(start).endTime(end).status("PENDING").totalWindows(0).successWindows(0).failedWindows(0).retryWindows(0).build();
        try { batchMapper.insert(batch); }
        catch(org.springframework.dao.DuplicateKeyException race) {
            if(!durableAutomatic) throw race;
            return batchMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CpsOrderSyncBatchDO>()
                    .eq(CpsOrderSyncBatchDO::getBatchNo,no).last("FOR UPDATE"));
        }
        CpsOrderSyncPolicyDO policy = policyMapper.find(platform, batch.getVendorCode());
        if (policy == null) policy = CpsOrderAutomationService.defaults(platform, batch.getVendorCode());
        List<CpsOrderSyncWindowPlanner.Window> windows = CpsOrderSyncWindowPlanner.plan(start, end, Duration.ofMinutes(policy.getWindowMinutes()));
        boolean refundStream=type!=null && type.startsWith("AUTO_REFUND");
        List<Integer> scenes = refundStream ? List.of(0,1,2) : "taobao".equals(platform) ? List.of(1,2,3)
                : "douyin".equals(platform) && "csj".equals(batch.getVendorCode()) ? List.of(1,2,3,4,5) : List.of(0);
        List<CpsOrderSyncWindowDO> pendingWindows = new ArrayList<>(windows.size() * scenes.size());
        for (CpsOrderSyncWindowPlanner.Window w : windows) for (int scene : scenes)
            pendingWindows.add(CpsOrderSyncWindowDO.builder().batchId(batch.getId())
                .platformCode(platform).vendorCode(batch.getVendorCode()).orderScene(scene).queryType(batch.getQueryType())
                .streamType(refundStream ? "REFUND" : "ORDER")
                .windowStart(w.start()).windowEnd(w.end()).status("PENDING").nextPageNo(1).retryCount(0)
                .fetchedCount(0).newCount(0).updateCount(0).skipCount(0)
                .priority("AUTO_INCREMENTAL".equals(type) ? 100 : "AUTO_RECONCILE".equals(type) ? 10 : 50)
                .maxRetryCount(policy.getMaxRetryCount()).build());
        if (!pendingWindows.isEmpty() && !Boolean.TRUE.equals(windowMapper.insertBatch(pendingWindows, 100))) {
            throw new IllegalStateException("SYNC_WINDOW_BATCH_INSERT_FAILED");
        }
        batch.setTotalWindows(windows.size() * scenes.size()); batchMapper.updateById(batch); return batch;
    }
    public PageResult<CpsOrderSyncBatchDO> page(int pageNo,int pageSize,String p,String s,String t,Integer q){return batchMapper.selectPage(pageNo,pageSize,p,s,t,q);}
    public PageResult<CpsOrderSyncWindowDO> windows(Long id,int pageNo,int pageSize){return windowMapper.selectPageByBatch(id,pageNo,pageSize);}
    public void updateStatus(Long id,String status){
        batchMapper.updateById(CpsOrderSyncBatchDO.builder().id(id).status(status).build());
        if ("PAUSED".equals(status)) windowMapper.update(CpsOrderSyncWindowDO.builder().status("PAUSED").build(),
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CpsOrderSyncWindowDO>()
                        .eq(CpsOrderSyncWindowDO::getBatchId, id)
                        .in(CpsOrderSyncWindowDO::getStatus, List.of("PENDING", "RETRY_WAIT", "RUNNING")));
        if ("RUNNING".equals(status)) windowMapper.update(CpsOrderSyncWindowDO.builder().status("PENDING").nextRetryTime(null).build(),
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CpsOrderSyncWindowDO>()
                        .eq(CpsOrderSyncWindowDO::getBatchId, id)
                        .eq(CpsOrderSyncWindowDO::getStatus, "PAUSED"));
        if ("CANCELLED".equals(status)) windowMapper.update(CpsOrderSyncWindowDO.builder().status("CANCELLED").build(),
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CpsOrderSyncWindowDO>()
                        .eq(CpsOrderSyncWindowDO::getBatchId, id)
                        .in(CpsOrderSyncWindowDO::getStatus, List.of("PENDING", "RETRY_WAIT", "PAUSED", "RUNNING")));
    }
    public void replayWindow(Long id){windowMapper.update(null,
            new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<CpsOrderSyncWindowDO>()
                    .eq(CpsOrderSyncWindowDO::getId,id).ne(CpsOrderSyncWindowDO::getStatus,"RUNNING")
                    .set(CpsOrderSyncWindowDO::getStatus,"PENDING").set(CpsOrderSyncWindowDO::getRetryCount,0)
                    .set(CpsOrderSyncWindowDO::getNextRetryTime,null).set(CpsOrderSyncWindowDO::getLastErrorCode,null)
                    .set(CpsOrderSyncWindowDO::getLastErrorMessage,null));}
    public long countByStatus(String status){return batchMapper.selectCount(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CpsOrderSyncBatchDO>().eq(CpsOrderSyncBatchDO::getStatus,status));}
    @Override
    public int executeDueWindows(int limit) {
        int processed = 0;
        // Each platform receives its own bounded budget; a failed platform cannot fill the entire queue head.
        List<CpsOrderSyncWindowDO> candidates = new ArrayList<>();
        for (var platform : platformService.getEnabledPlatformList())
            candidates.addAll(windowMapper.selectExecutableForPlatform(LocalDateTime.now(), Math.max(1, Math.min(limit, 25)), platform.getPlatformCode()));
        return executeCandidates(candidates);
    }
    private int executeCandidates(List<CpsOrderSyncWindowDO> candidates) {
        int processed=0;
        long deadline=System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(45);
        for (CpsOrderSyncWindowDO window : candidates) {
            if(System.nanoTime()>deadline) break;
            if ("RUNNING".equals(window.getStatus()) && window.getLeaseUntil() != null
                    && window.getLeaseUntil().isAfter(LocalDateTime.now())) continue;
            CpsOrderSyncBatchDO batch = batchMapper.selectById(window.getBatchId());
            if (batch == null || List.of("PAUSED", "CANCELLED", "SUCCESS", "DEAD").contains(batch.getStatus())) continue;
            CpsOrderSyncPolicyDO policy = policyMapper.find(window.getPlatformCode(), window.getVendorCode());
            if (policy != null && !Boolean.TRUE.equals(policy.getEnabled())) continue;
            try (CpsOrderSyncLockService.Guard guard = lockService.tryAcquire(window.getPlatformCode())) {
                if (guard == null) continue;
                String owner = UUID.randomUUID().toString();
                if (windowMapper.claim(window.getId(), owner, LocalDateTime.now()) != 1) continue;
                CpsOrderSyncWindowDO claimed=windowMapper.selectById(window.getId());
                if(claimed==null) continue;
                batchMapper.updateById(CpsOrderSyncBatchDO.builder().id(batch.getId()).status("RUNNING").build());
                try { windowExecutor.execute(claimed, owner, guard); }
                catch (RuntimeException ex) { windowExecutor.fail(claimed, owner, ex); }
                refreshBatch(window.getBatchId());
                processed++;
            } catch (RuntimeException ex) {
                org.slf4j.LoggerFactory.getLogger(getClass()).error("CPS_SYNC_WINDOW_FAILED platform={} category={}",
                        window.getPlatformCode(), ex.getClass().getSimpleName());
            }
        }
        return processed;
    }
    @Override @Transactional(rollbackFor = Exception.class)
    public void delete(Long batchId) {
        CpsOrderSyncBatchDO batch = batchMapper.selectById(batchId);
        if (batch == null) return;
        if ("RUNNING".equals(batch.getStatus())) throw new IllegalStateException("运行中的同步批次不能删除，请先暂停或取消");
        windowMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CpsOrderSyncWindowDO>()
                .eq(CpsOrderSyncWindowDO::getBatchId, batchId));
        batchMapper.deleteById(batchId);
    }
    @Override
    public Map<String, Object> metrics() {
        Map<String, Object> metrics = new LinkedHashMap<>();
        long success = countWindows("SUCCESS"), dead = countWindows("DEAD"), pending = countWindows("PENDING"), retry = countWindows("RETRY_WAIT");
        metrics.put("runningBatches", countByStatus("RUNNING"));
        metrics.put("pendingWindows", pending); metrics.put("retryWindows", retry); metrics.put("deadWindows", dead);
        metrics.put("successRate", success + dead == 0 ? 0D : (double) success / (success + dead));
        return metrics;
    }
    private void refreshBatch(Long batchId) {
        List<CpsOrderSyncWindowDO> windows = windowMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CpsOrderSyncWindowDO>()
                .eq(CpsOrderSyncWindowDO::getBatchId, batchId));
        long success = windows.stream().filter(window -> "SUCCESS".equals(window.getStatus())).count();
        long dead = windows.stream().filter(window -> "DEAD".equals(window.getStatus())).count();
        long retry = windows.stream().filter(window -> "RETRY_WAIT".equals(window.getStatus())).count();
        String status = success == windows.size() ? "SUCCESS" : success + dead == windows.size() && dead > 0 ? "DEAD" : "RUNNING";
        batchMapper.update(CpsOrderSyncBatchDO.builder().status(status).successWindows((int) success)
                .failedWindows((int) dead).retryWindows((int) retry).build(),
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CpsOrderSyncBatchDO>()
                        .eq(CpsOrderSyncBatchDO::getId,batchId).notIn(CpsOrderSyncBatchDO::getStatus,List.of("PAUSED","CANCELLED")));
    }
    private long countWindows(String status) {
        return windowMapper.selectCount(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CpsOrderSyncWindowDO>()
                .eq(CpsOrderSyncWindowDO::getStatus, status));
    }
    private String shortMessage(Exception ex) {
        String message = ex.getMessage();
        return message == null ? ex.getClass().getSimpleName() : message.substring(0, Math.min(1000, message.length()));
    }
}
