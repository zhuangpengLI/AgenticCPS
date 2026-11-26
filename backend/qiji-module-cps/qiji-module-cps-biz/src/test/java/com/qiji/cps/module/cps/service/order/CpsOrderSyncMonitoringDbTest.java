package com.qiji.cps.module.cps.service.order;

import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.framework.test.core.ut.BaseDbUnitTest;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncMonitoringMapper;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Executes the production aggregate SQL and service against the unit-test H2 database. */
@Import(CpsOrderSyncMonitoringService.class)
class CpsOrderSyncMonitoringDbTest extends BaseDbUnitTest {
    @Resource private DataSource dataSource;
    @Resource private CpsOrderSyncMonitoringMapper mapper;
    @Resource private CpsOrderSyncMonitoringService service;
    private JdbcTemplate jdbc;

    @BeforeEach void setUpMonitoringFixtures() {
        jdbc = new JdbcTemplate(dataSource);
        TenantContextHolder.setTenantId(7L);
        policy(7L, "official");
    }

    @AfterEach void clearTenant() { TenantContextHolder.clear(); }

    @Test void legacyNullAttributionIsPendingAndOtherTenantsAndVendorsDoNotAffectCounts() {
        policy(8L, "official");
        order(7L, "official", "bound", 11L, "BOUND", false);
        order(7L, "official", "legacy-null", null, null, false);
        order(7L, "official", "pending", null, "PENDING", false);
        order(7L, "official", "conflict", null, "CONFLICT", false);
        order(7L, "official", "deleted", null, "PENDING", true);
        order(7L, "other-vendor", "other-vendor", null, "CONFLICT", false);
        order(8L, "official", "other-tenant", null, "CONFLICT", false);

        List<Map<String,Object>> rows = mapper.streams(7L);
        assertEquals(1, rows.size());
        Map<String,Object> row = rows.getFirst();
        assertEquals(4, count(row, "orderCount"));
        assertEquals(1, count(row, "attributedCount"));
        assertEquals(1, count(row, "conflictCount"));
        assertEquals(2, count(row, "pendingAttributionCount"),
                "Legacy rows with NULL attribution_status are awaiting evidence too");
    }

    @Test void cancelledAndPausedWindowsAreNotAnActiveBacklogOrDataLag() {
        LocalDateTime now = now();
        LocalDateTime completed = now.minusMinutes(1);
        LocalDateTime watermark = now.minusMinutes(2);
        window(7L, "SUCCESS", watermark.minusMinutes(1), watermark, completed);
        window(7L, "CANCELLED", now.minusDays(30), now.minusDays(29), null);
        window(7L, "PAUSED", now.minusDays(20), now.minusDays(19), null);
        Map<String,Object> raw = mapper.streams(7L).getFirst();
        assertNull(value(raw, "oldestPendingTime"),
                "Cancelled and intentionally paused windows must not lower the live synchronization watermark");
        Map<String,Object> stream = service.streams().getFirst();
        assertEquals(watermark, date(stream.get("dataWatermark")));
        assertFalse(((List<?>) stream.get("alerts")).contains("DATA_LAG"));
    }

    @Test void realMapperAliasesReachTheServiceAndTrustedTenantMetricsRemainAccurate() {
        LocalDateTime now = now();
        LocalDateTime watermark = now.minusMinutes(4);
        window(7L, "SUCCESS", watermark.minusMinutes(1), watermark, now.minusMinutes(2));
        order(7L, "official", "bound", 11L, "BOUND", false);
        order(7L, "official", "pending", null, "PENDING", false);
        policy(8L, "official");
        window(8L, "DEAD", now.minusDays(100), now.minusDays(99), null);
        order(8L, "official", "other-tenant", null, "CONFLICT", false);

        List<Map<String,Object>> streams = service.streams();
        assertEquals(1, streams.size());
        Map<String,Object> stream = streams.getFirst();
        assertEquals("jd", stream.get("platformCode"), "The public map contract uses camelCase keys");
        assertEquals("official", stream.get("vendorCode"));
        assertEquals(watermark, date(stream.get("dataWatermark")));
        assertTrue(((Number) stream.get("delayMinutes")).longValue() >= 4);
        assertNotNull(stream.get("attributionRate"));
        assertEquals(0.5, ((Number) stream.get("attributionRate")).doubleValue());
        assertTrue(((List<?>) stream.get("alerts")).isEmpty(), stream.toString());
    }

    private void policy(long tenant, String vendor) {
        jdbc.update("INSERT INTO cps_order_sync_policy (tenant_id,platform_code,vendor_code,enabled,interval_seconds) VALUES (?,'jd',?,1,300)",
                tenant, vendor);
    }

    private void order(long tenant, String vendor, String id, Long member, String attribution, boolean deleted) {
        jdbc.update("INSERT INTO cps_order (tenant_id,platform_code,vendor_code,platform_order_id,member_id,attribution_status,order_status,deleted) VALUES (?,'jd',?,?,?,?,'PAID',?)",
                tenant, vendor, id, member, attribution, deleted);
    }

    private void window(long tenant, String status, LocalDateTime start, LocalDateTime end, LocalDateTime completed) {
        jdbc.update("INSERT INTO cps_order_sync_window (tenant_id,batch_id,platform_code,vendor_code,query_type,window_start,window_end,status,completed_time) VALUES (?,1,'jd','official',4,?,?,?,?)",
                tenant, start, end, status, completed);
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneId.of("Asia/Shanghai")).truncatedTo(ChronoUnit.SECONDS);
    }

    // Inspect SQL semantics independently from JDBC's alias casing; the service contract test stays strict.
    private static Object value(Map<String,Object> row, String key) {
        for (Map.Entry<String,Object> entry : row.entrySet()) {
            if (key.equalsIgnoreCase(entry.getKey())) return entry.getValue();
        }
        return null;
    }

    private static long count(Map<String,Object> row, String key) {
        return ((Number) value(row, key)).longValue();
    }

    private static LocalDateTime date(Object value) {
        return value instanceof Timestamp timestamp ? timestamp.toLocalDateTime() : (LocalDateTime) value;
    }
}
