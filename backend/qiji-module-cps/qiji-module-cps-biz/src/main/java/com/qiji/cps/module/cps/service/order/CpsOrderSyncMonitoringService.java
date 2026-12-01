package com.qiji.cps.module.cps.service.order;

import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncMonitoringMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import java.time.*;
import java.sql.Timestamp;
import java.util.*;

@Service
public class CpsOrderSyncMonitoringService {
    @Resource private CpsOrderSyncMonitoringMapper mapper;
    public List<Map<String,Object>> streams() {
        List<Map<String,Object>> rows = mapper.streams(TenantContextHolder.getRequiredTenantId());
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Shanghai"));
        for (Map<String,Object> row : rows) {
            List<String> alerts = new ArrayList<>();
            LocalDateTime success = date(row.get("lastSuccessTime"));
            LocalDateTime watermark = date(row.get("lastSuccessWatermark"));
            LocalDateTime pending = date(row.get("oldestPendingTime"));
            if (pending != null && (watermark == null || pending.isBefore(watermark))) watermark = pending;
            long delay = watermark == null ? -1 : Math.max(0, Duration.between(watermark, now).toMinutes());
            row.put("dataWatermark", watermark); row.put("delayMinutes", delay);
            long orderCount = number(row.get("orderCount"));
            row.put("attributionRate", orderCount == 0 ? null : (double)number(row.get("attributedCount")) / orderCount);
            boolean enabled = Boolean.TRUE.equals(row.get("enabled")) || number(row.get("enabled")) == 1;
            if (enabled) {
                long threshold = Math.max(30, number(row.get("intervalSeconds")) / 60 * 5);
                if (success == null || Duration.between(success, now).toMinutes() > threshold) alerts.add("NO_RECENT_SUCCESS");
                if (delay > threshold) alerts.add("DATA_LAG");
                if (number(row.get("deadWindows")) > 0) alerts.add("RETRY_EXHAUSTED");
                if (number(row.get("pendingWindows")) + number(row.get("retryWindows")) > 500) alerts.add("BACKLOG");
                if (number(row.get("conflictCount")) > 0) alerts.add("ATTRIBUTION_CONFLICT");
                if (number(row.get("refundReviewCount")) > 0) alerts.add("REFUND_QUARANTINE");
            }
            row.put("alerts", alerts);
        }
        return rows;
    }
    private static long number(Object o) { return o instanceof Number n ? n.longValue() : 0; }
    private static LocalDateTime date(Object o) { return o instanceof LocalDateTime d ? d : o instanceof Timestamp t ? t.toLocalDateTime() : null; }
}
