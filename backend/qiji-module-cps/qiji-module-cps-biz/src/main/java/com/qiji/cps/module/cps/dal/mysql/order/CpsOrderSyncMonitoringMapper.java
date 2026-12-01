package com.qiji.cps.module.cps.dal.mysql.order;

import org.apache.ibatis.annotations.*;
import java.util.*;

@Mapper
public interface CpsOrderSyncMonitoringMapper {
    @Select("""
        SELECT p.platform_code AS platformCode, p.vendor_code AS vendorCode, p.enabled,
          p.interval_seconds AS intervalSeconds, p.planned_through AS plannedThrough,
          w.lastSuccessTime, w.lastSuccessWatermark, w.oldestPendingTime,
          COALESCE(w.pendingWindows,0) AS pendingWindows, COALESCE(w.retryWindows,0) AS retryWindows,
          COALESCE(w.deadWindows,0) AS deadWindows, COALESCE(w.fetchedCount,0) AS fetchedCount,
          COALESCE(w.newCount,0) AS newCount, COALESCE(w.updateCount,0) AS updateCount,
          COALESCE(w.skipCount,0) AS skipCount, w.failureReason,
          COALESCE(o.orderCount,0) AS orderCount, COALESCE(o.attributedCount,0) AS attributedCount,
          COALESCE(o.pendingAttributionCount,0) AS pendingAttributionCount,
          COALESCE(o.conflictCount,0) AS conflictCount, COALESCE(o.refundReviewCount,0) AS refundReviewCount,
          COALESCE(o.refundedCount,0) AS refundedCount
        FROM cps_order_sync_policy p
        LEFT JOIN (
          SELECT platform_code, vendor_code,
            MAX(CASE WHEN status='SUCCESS' THEN completed_time END) AS lastSuccessTime,
            MAX(CASE WHEN status='SUCCESS' THEN window_end END) AS lastSuccessWatermark,
            MIN(CASE WHEN status IN ('PENDING','RUNNING','RETRY_WAIT','DEAD') THEN window_start END) AS oldestPendingTime,
            SUM(status IN ('PENDING','RUNNING')) AS pendingWindows, SUM(status='RETRY_WAIT') AS retryWindows,
            SUM(status='DEAD') AS deadWindows, SUM(fetched_count) AS fetchedCount, SUM(new_count) AS newCount,
            SUM(update_count) AS updateCount, SUM(skip_count) AS skipCount,
            MAX(CASE WHEN status IN ('DEAD','RETRY_WAIT') THEN last_error_message END) AS failureReason
          FROM cps_order_sync_window WHERE tenant_id=#{tenantId} AND deleted=0 GROUP BY platform_code,vendor_code
        ) w ON p.platform_code=w.platform_code AND p.vendor_code=w.vendor_code
        LEFT JOIN (
          SELECT platform_code,vendor_code,COUNT(*) AS orderCount,
            SUM(attribution_status='BOUND') AS attributedCount,
            SUM(member_id IS NULL AND (attribution_status IS NULL OR attribution_status<>'CONFLICT')) AS pendingAttributionCount,
            SUM(attribution_status='CONFLICT') AS conflictCount,
            SUM(refund_failure_reason IS NOT NULL) AS refundReviewCount,
            SUM(refund_commission_cent>0 OR refund_status='REFUNDED') AS refundedCount
          FROM cps_order WHERE tenant_id=#{tenantId} AND deleted=0 GROUP BY platform_code,vendor_code
        ) o ON p.platform_code=o.platform_code AND p.vendor_code=o.vendor_code
        WHERE p.tenant_id=#{tenantId} AND p.deleted=0 ORDER BY p.platform_code,p.vendor_code
        """)
    List<Map<String,Object>> streams(@Param("tenantId") Long tenantId);
}
