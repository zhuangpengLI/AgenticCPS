package com.qiji.cps.module.cps.service.goods;

import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSelectionOption;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CpsCategoryMetaCacheServiceTest {

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    @Test
    @DisplayName("getOrLoad - L1 缓存命中且 TTL 过期后重新回源，且按租户×平台×供应商隔离")
    void getOrLoad_hitsL1WithinTtlAndIsolatesByTenantAndVendor() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-03T12:00:00Z"));
        CpsCategoryMetaCacheService cacheService = new CpsCategoryMetaCacheService(clock);
        AtomicInteger calls = new AtomicInteger(0);

        TenantContextHolder.setTenantId(1L);
        List<CpsGoodsSelectionOption> first = cacheService.getOrLoad("taobao", "dataoke", () -> {
            calls.incrementAndGet();
            return List.of(CpsGoodsSelectionOption.of("4", "居家日用"));
        });
        List<CpsGoodsSelectionOption> second = cacheService.getOrLoad("taobao", "dataoke", () -> {
            calls.incrementAndGet();
            return List.of(CpsGoodsSelectionOption.of("4", "不应命中"));
        });
        assertEquals(1, calls.get());
        assertEquals("居家日用", first.get(0).getLabel());
        assertEquals("居家日用", second.get(0).getLabel());

        // 切换租户应隔离缓存
        TenantContextHolder.setTenantId(2L);
        List<CpsGoodsSelectionOption> otherTenant = cacheService.getOrLoad("taobao", "dataoke", () -> {
            calls.incrementAndGet();
            return List.of(CpsGoodsSelectionOption.of("1", "女装"));
        });
        assertEquals(2, calls.get());
        assertEquals("女装", otherTenant.get(0).getLabel());

        // 推进超过 30 分钟后 L1 过期应重新回源
        TenantContextHolder.setTenantId(1L);
        clock.advance(Duration.ofMinutes(31));
        List<CpsGoodsSelectionOption> reloaded = cacheService.getOrLoad("taobao", "dataoke", () -> {
            calls.incrementAndGet();
            return List.of(CpsGoodsSelectionOption.of("4", "居家日用-新版"));
        });
        assertEquals(3, calls.get());
        assertEquals("居家日用-新版", reloaded.get(0).getLabel());
    }

    @Test
    @DisplayName("getOrLoad - 上游返回空或抛异常时不写入负缓存，后续调用可正常恢复")
    void getOrLoad_doesNotNegativeCacheEmptyOrFailures() {
        CpsCategoryMetaCacheService cacheService = new CpsCategoryMetaCacheService();
        AtomicInteger calls = new AtomicInteger(0);

        List<CpsGoodsSelectionOption> failed = cacheService.getOrLoad("jd", "official", () -> {
            calls.incrementAndGet();
            throw new RuntimeException("upstream timeout");
        });
        assertTrue(failed.isEmpty());

        List<CpsGoodsSelectionOption> empty = cacheService.getOrLoad("jd", "official", () -> {
            calls.incrementAndGet();
            return Collections.emptyList();
        });
        assertTrue(empty.isEmpty());

        List<CpsGoodsSelectionOption> recovered = cacheService.getOrLoad("jd", "official", () -> {
            calls.incrementAndGet();
            return List.of(CpsGoodsSelectionOption.of("670", "电脑、办公"));
        });
        assertEquals(3, calls.get());
        assertEquals(1, recovered.size());
        assertEquals("670", recovered.get(0).getValue());
    }

    @Test
    @DisplayName("getOrLoad & evict - L1 未命中时可从 Redis L2 恢复并回填 L1")
    void getOrLoad_readsFromRedisL2AndEvictsBothLayers() {
        CpsCategoryMetaCacheService cacheService = new CpsCategoryMetaCacheService();
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> ops = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(ops);
        when(ops.get("cps:goods-square:category:0:taobao:haodanku"))
                .thenReturn("[{\"value\":\"1\",\"label\":\"女装\",\"level\":1,\"queryType\":\"cid\"}]");
        ReflectionTestUtils.setField(cacheService, "stringRedisTemplate", redisTemplate);

        AtomicInteger calls = new AtomicInteger(0);
        List<CpsGoodsSelectionOption> fromL2 = cacheService.getOrLoad("taobao", "haodanku", () -> {
            calls.incrementAndGet();
            return List.of(CpsGoodsSelectionOption.of("99", "不应调用"));
        });
        assertEquals(0, calls.get());
        assertEquals(1, fromL2.size());
        assertEquals("女装", fromL2.get(0).getLabel());

        cacheService.evict("taobao", "haodanku");
        verify(redisTemplate).delete(eq("cps:goods-square:category:0:taobao:haodanku"));
    }

    private static class MutableClock extends Clock {
        private final AtomicReference<Instant> current;

        MutableClock(Instant initial) {
            this.current = new AtomicReference<>(initial);
        }

        void advance(Duration duration) {
            current.updateAndGet(instant -> instant.plus(duration));
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current.get();
        }
    }
}
