package com.qiji.cps.module.cps.dal.mysql.order;

import com.qiji.cps.framework.test.core.ut.BaseDbUnitTest;
import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncWindowDO;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.*;
import java.time.LocalDateTime;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

@org.springframework.context.annotation.Import(CpsOrderSyncCheckpointMapperDbTest.TenantTestConfiguration.class)
class CpsOrderSyncWindowClaimDbTest extends BaseDbUnitTest {
    @Resource private CpsOrderSyncWindowMapper mapper;
    @Resource private com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor tenantInterceptor;
    @AfterEach void clear() { TenantContextHolder.clear(); }
    @Test void twoInstancesCannotClaimTheSameLiveWindowAndExpiredOwnersAreFenced() throws Exception {
        TenantContextHolder.setTenantId(1L);
        var now = LocalDateTime.now();
        var window = CpsOrderSyncWindowDO.builder().batchId(1L).platformCode("jd").vendorCode("official")
                .orderScene(0).queryType(4).windowStart(now.minusHours(1)).windowEnd(now).status("PENDING").build();
        window.setTenantId(1L); mapper.insert(window);
        CountDownLatch start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            Callable<Integer> claim = () -> { TenantContextHolder.setTenantId(1L); start.await();
                try { return mapper.claim(window.getId(), Thread.currentThread().getName(), now); }
                finally { TenantContextHolder.clear(); } };
            var a=pool.submit(claim); var b=pool.submit(claim); start.countDown();
            assertEquals(1, a.get()+b.get());
        }
        assertEquals(0, mapper.claim(window.getId(), "late", now.plusSeconds(1)));
        TenantContextHolder.setTenantId(2L);
        assertEquals(0, mapper.claim(window.getId(), "wrong-tenant", now.plusMinutes(3)));
        assertNull(mapper.selectById(window.getId()));
        TenantContextHolder.setTenantId(1L);
        assertEquals(1, mapper.claim(window.getId(), "recovery", now.plusMinutes(3)));
        assertEquals("recovery", mapper.selectById(window.getId()).getLeaseOwner());
    }
}
