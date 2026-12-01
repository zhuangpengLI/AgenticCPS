package com.qiji.cps.module.cps.dal.mysql.activity;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.qiji.cps.framework.mybatis.core.util.MyBatisUtils;
import com.qiji.cps.framework.tenant.config.TenantProperties;
import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.framework.tenant.core.db.TenantDatabaseInterceptor;
import com.qiji.cps.framework.test.core.ut.BaseDbUnitTest;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Import(CpsRebateActivityExpiryMapperDbTest.TenantTestConfiguration.class)
class CpsRebateActivityExpiryMapperDbTest extends BaseDbUnitTest {

    @TestConfiguration(proxyBeanMethods = false)
    static class TenantTestConfiguration {
        @Bean
        TenantLineInnerInterceptor tenantLineInnerInterceptor(MybatisPlusInterceptor interceptor) {
            TenantLineInnerInterceptor tenantInterceptor = new TenantLineInnerInterceptor(
                    new TenantDatabaseInterceptor(new TenantProperties()));
            MyBatisUtils.addInterceptor(interceptor, tenantInterceptor, 0);
            return tenantInterceptor;
        }
    }

    @Resource
    private CpsRebateActivityMapper activityMapper;

    @Resource
    private DataSource dataSource;

    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void createActivityTable() {
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS cps_rebate_activity (
                    id BIGINT PRIMARY KEY,
                    tenant_id BIGINT NOT NULL,
                    end_time TIMESTAMP NULL,
                    deleted BIT NOT NULL DEFAULT 0
                )
                """);
        jdbcTemplate.update("DELETE FROM cps_rebate_activity");
    }

    @AfterEach
    void clearTenantAndActivities() {
        TenantContextHolder.clear();
        jdbcTemplate.update("DELETE FROM cps_rebate_activity");
    }

    @Test
    void deletesOnlyExpiredRowsInCurrentTenantAndKeepsHistory() {
        LocalDateTime cutoff = LocalDateTime.of(2026, 11, 26, 12, 0);
        insert(1L, 1L, cutoff.minusSeconds(1), false);
        insert(2L, 1L, cutoff, false);
        insert(3L, 1L, cutoff.plusSeconds(1), false);
        insert(4L, 1L, null, false);
        insert(5L, 2L, cutoff.minusDays(1), false);
        insert(6L, 1L, cutoff.minusDays(1), true);
        TenantContextHolder.setTenantId(1L);

        assertEquals(1, activityMapper.deleteExpired(cutoff));
        assertEquals(0, activityMapper.deleteExpired(cutoff));

        assertEquals(6, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM cps_rebate_activity", Integer.class));
        assertEquals(Boolean.TRUE, jdbcTemplate.queryForObject(
                "SELECT deleted FROM cps_rebate_activity WHERE id = 1", Boolean.class));
        assertEquals(4, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cps_rebate_activity WHERE deleted = 0", Integer.class));
        assertEquals(Boolean.FALSE, jdbcTemplate.queryForObject(
                "SELECT deleted FROM cps_rebate_activity WHERE id = 5", Boolean.class));
    }

    private void insert(long id, long tenantId, LocalDateTime endTime, boolean deleted) {
        jdbcTemplate.update("INSERT INTO cps_rebate_activity (id, tenant_id, end_time, deleted) VALUES (?, ?, ?, ?)",
                id, tenantId, endTime, deleted);
    }

    @Test
    void refusesCleanupWithoutTrustedTenantEvenWhenInterceptorIsIgnored() {
        TenantContextHolder.setIgnore(true);
        assertThrows(NullPointerException.class, () -> activityMapper.deleteExpired(LocalDateTime.now()));
    }

    @Test
    void explicitTenantPredicateAlsoProtectsIgnoredInterceptorContext() {
        LocalDateTime cutoff = LocalDateTime.of(2026, 11, 26, 12, 0);
        insert(1L, 1L, cutoff.minusDays(1), false);
        insert(2L, 2L, cutoff.minusDays(1), false);
        TenantContextHolder.setTenantId(1L);
        TenantContextHolder.setIgnore(true);

        assertEquals(1, activityMapper.deleteExpired(cutoff));
        assertEquals(Boolean.FALSE, jdbcTemplate.queryForObject(
                "SELECT deleted FROM cps_rebate_activity WHERE id = 2", Boolean.class));
    }
}
