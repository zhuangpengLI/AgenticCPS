package com.qiji.cps.module.cps.config;

import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.data.redis.cache.RedisCache;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheWriter;

import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class CpsCacheConfigTest {

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    @Test
    @DisplayName("cpsCacheManager - 不同租户获取同配置缓存时自动按租户隔离且保留TTL")
    void cpsCacheManager_isolatesCachesByTenantAndAppliesPrefixTtl() {
        RedisCacheWriter writer = mock(RedisCacheWriter.class);
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10));
        CpsCacheConfig.CpsTenantRedisCacheManager manager = new CpsCacheConfig.CpsTenantRedisCacheManager(
                writer,
                defaultConfig,
                Map.of(
                        CpsCacheConfig.CACHE_PLATFORM, Duration.ofMinutes(30),
                        CpsCacheConfig.CACHE_API_VENDOR, Duration.ofMinutes(30),
                        CpsCacheConfig.CACHE_RISK_RATE_RULE, Duration.ofMinutes(5)
                )
        );

        TenantContextHolder.setTenantId(101L);
        Cache tenant1Platform = manager.getCache(CpsCacheConfig.CACHE_PLATFORM);
        Cache tenant1Vendor = manager.getCache(CpsCacheConfig.CACHE_API_VENDOR);
        Cache tenant1Risk = manager.getCache(CpsCacheConfig.CACHE_RISK_RATE_RULE);

        TenantContextHolder.setTenantId(202L);
        Cache tenant2Platform = manager.getCache(CpsCacheConfig.CACHE_PLATFORM);
        Cache tenant2Vendor = manager.getCache(CpsCacheConfig.CACHE_API_VENDOR);

        assertNotNull(tenant1Platform);
        assertNotNull(tenant2Platform);
        assertEquals("cps:platform:101", tenant1Platform.getName());
        assertEquals("cps:platform:202", tenant2Platform.getName());
        assertEquals("cps:apiVendor:101", tenant1Vendor.getName());
        assertEquals("cps:apiVendor:202", tenant2Vendor.getName());
        assertNotSame(tenant1Platform, tenant2Platform);
        assertNotSame(tenant1Vendor, tenant2Vendor);

        assertEquals(Duration.ofMinutes(30),
                ((RedisCache) tenant1Platform).getCacheConfiguration().getTtlFunction().getTimeToLive("taobao", null));
        assertEquals(Duration.ofMinutes(30),
                ((RedisCache) tenant1Vendor).getCacheConfiguration().getTtlFunction().getTimeToLive("dataoke:taobao", null));
        assertEquals(Duration.ofMinutes(5),
                ((RedisCache) tenant1Risk).getCacheConfiguration().getTtlFunction().getTimeToLive("rule-1", null));
    }

}
