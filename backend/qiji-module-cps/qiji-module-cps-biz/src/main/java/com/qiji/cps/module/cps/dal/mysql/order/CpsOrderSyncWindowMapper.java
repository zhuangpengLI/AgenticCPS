package com.qiji.cps.module.cps.dal.mysql.order;
import com.qiji.cps.framework.mybatis.core.mapper.BaseMapperX;
import com.qiji.cps.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.qiji.cps.framework.common.pojo.PageResult;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncWindowDO;
import org.apache.ibatis.annotations.Mapper;
import java.time.LocalDateTime;
import java.util.List;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
@Mapper public interface CpsOrderSyncWindowMapper extends BaseMapperX<CpsOrderSyncWindowDO> {
    default PageResult<CpsOrderSyncWindowDO> selectPageByBatch(Long batchId, int pageNo, int pageSize) {
        return selectPage(new com.qiji.cps.framework.common.pojo.PageParam(){ { setPageNo(pageNo); setPageSize(pageSize); } },
                new LambdaQueryWrapperX<CpsOrderSyncWindowDO>().eq(CpsOrderSyncWindowDO::getBatchId, batchId)
                        .orderByAsc(CpsOrderSyncWindowDO::getWindowStart));
    }
    default List<CpsOrderSyncWindowDO> selectExecutable(LocalDateTime now, int limit) {
        return selectExecutableForPlatform(now, limit, null);
    }
    default List<CpsOrderSyncWindowDO> selectExecutableForPlatform(LocalDateTime now, int limit, String platform) {
        int safeLimit = Math.max(1, Math.min(limit, 100));
        return selectList(new LambdaQueryWrapperX<CpsOrderSyncWindowDO>()
                .eqIfPresent(CpsOrderSyncWindowDO::getPlatformCode, platform)
                .eq(CpsOrderSyncWindowDO::getTenantId, com.qiji.cps.framework.tenant.core.context.TenantContextHolder.getRequiredTenantId())
                // Newly-created windows have no retry timestamp.  Keep them
                // executable; applying `next_retry_time <= now` to PENDING
                // rows would make SQL's NULL comparison filter them forever.
                .and(wrapper -> wrapper.eq(CpsOrderSyncWindowDO::getStatus, "PENDING")
                        .or(retry -> retry.eq(CpsOrderSyncWindowDO::getStatus, "RETRY_WAIT")
                                .and(time -> time.isNull(CpsOrderSyncWindowDO::getNextRetryTime)
                                        .or().le(CpsOrderSyncWindowDO::getNextRetryTime, now)))
                        .or(expired -> expired.eq(CpsOrderSyncWindowDO::getStatus, "RUNNING")
                                .le(CpsOrderSyncWindowDO::getLeaseUntil, now)))
                .orderByDesc(CpsOrderSyncWindowDO::getPriority)
                .orderByAsc(CpsOrderSyncWindowDO::getUpdateTime).last("LIMIT " + safeLimit));
    }

    default int claim(Long id, String owner, LocalDateTime now) {
        return update(null, new LambdaUpdateWrapper<CpsOrderSyncWindowDO>()
                .eq(CpsOrderSyncWindowDO::getId, id)
                .eq(CpsOrderSyncWindowDO::getTenantId, com.qiji.cps.framework.tenant.core.context.TenantContextHolder.getRequiredTenantId())
                .and(w -> w.eq(CpsOrderSyncWindowDO::getStatus, "PENDING")
                        .or(r -> r.eq(CpsOrderSyncWindowDO::getStatus, "RETRY_WAIT")
                                .and(t -> t.isNull(CpsOrderSyncWindowDO::getNextRetryTime).or().le(CpsOrderSyncWindowDO::getNextRetryTime, now)))
                        .or(r -> r.eq(CpsOrderSyncWindowDO::getStatus, "RUNNING").le(CpsOrderSyncWindowDO::getLeaseUntil, now)))
                .set(CpsOrderSyncWindowDO::getStatus, "RUNNING").set(CpsOrderSyncWindowDO::getLeaseOwner, owner)
                .set(CpsOrderSyncWindowDO::getLeaseUntil, now.plusMinutes(2)));
    }
    default CpsOrderSyncWindowDO lock(Long id) {
        return selectOne(new LambdaQueryWrapperX<CpsOrderSyncWindowDO>().eq(CpsOrderSyncWindowDO::getId, id)
                .eq(CpsOrderSyncWindowDO::getTenantId, com.qiji.cps.framework.tenant.core.context.TenantContextHolder.getRequiredTenantId()).last("FOR UPDATE"));
    }
}
