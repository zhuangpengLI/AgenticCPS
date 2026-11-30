package com.qiji.cps.module.cps.config;

import com.qiji.cps.framework.redis.config.QijiRedisAutoConfiguration;
import com.qiji.cps.framework.tenant.core.redis.TenantRedisCacheManager;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCache;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;

import java.time.Duration;
import java.util.Map;
import java.util.Set;

/**
 * CPS 缓存配置
 *
 * <p>基于框架 {@link TenantRedisCacheManager} 的多租户隔离 Redis Spring Cache 配置，
 * 按当前可信租户上下文自动追加租户后缀，避免多租户同平台/同供应商配置串读或误清：
 * <ul>
 *   <li>{@link #CACHE_PLATFORM}：平台配置缓存，TTL=30分钟，按 tenant + platformCode 隔离</li>
 *   <li>{@link #CACHE_API_VENDOR}：API 供应商配置缓存，TTL=30分钟，按 tenant + vendorCode:platformCode 隔离</li>
 *   <li>{@link #CACHE_REBATE_CONFIG}：返利配置缓存，TTL=10分钟</li>
 *   <li>{@link #CACHE_RISK_RATE_RULE}：风控频率限制规则缓存，TTL=5分钟</li>
 * </ul>
 * </p>
 *
 * @author CPS System
 */
@Configuration
public class CpsCacheConfig {

    /** 平台配置缓存名称 */
    public static final String CACHE_PLATFORM = "cps:platform";
    /** API供应商配置缓存名称 */
    public static final String CACHE_API_VENDOR = "cps:apiVendor";
    /** 返利配置缓存名称 */
    public static final String CACHE_REBATE_CONFIG = "cps:rebateConfig";
    /** 风控频率限制规则缓存名称 */
    public static final String CACHE_RISK_RATE_RULE = "cps:riskRateRule";

    private static final Map<String, Duration> CACHE_TTL_BY_PREFIX = Map.of(
            CACHE_PLATFORM, Duration.ofMinutes(30),
            CACHE_API_VENDOR, Duration.ofMinutes(30),
            CACHE_REBATE_CONFIG, Duration.ofMinutes(10),
            CACHE_RISK_RATE_RULE, Duration.ofMinutes(5)
    );

    @Bean("cpsCacheManager")
    public CacheManager cpsCacheManager(RedisConnectionFactory factory) {
        // 使用框架统一的 Redis JSON 序列化器（含 @class 类型信息，支持正确反序列化）
        RedisSerializer<?> serializer = QijiRedisAutoConfiguration.buildRedisSerializer();
        RedisSerializationContext.SerializationPair<Object> serializationPair =
                RedisSerializationContext.SerializationPair.fromSerializer((RedisSerializer<Object>) serializer);

        // 默认缓存配置（10分钟，禁止缓存 null 值，防止因短暂查空导致长达30分钟的空值阻断）
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .serializeValuesWith(serializationPair)
                .disableCachingNullValues();

        RedisCacheWriter cacheWriter = RedisCacheWriter.nonLockingRedisCacheWriter(factory);
        return new CpsTenantRedisCacheManager(cacheWriter, defaultConfig, CACHE_TTL_BY_PREFIX);
    }

    static class CpsTenantRedisCacheManager extends TenantRedisCacheManager {

        private final Map<String, Duration> ttlByPrefix;

        CpsTenantRedisCacheManager(RedisCacheWriter cacheWriter,
                                   RedisCacheConfiguration defaultCacheConfiguration,
                                   Map<String, Duration> ttlByPrefix) {
            super(cacheWriter, defaultCacheConfiguration, Set.of());
            this.ttlByPrefix = ttlByPrefix;
        }

        @Override
        protected RedisCache createRedisCache(String name, RedisCacheConfiguration cacheConfig) {
            RedisCacheConfiguration effectiveConfig = cacheConfig;
            if (name != null && cacheConfig != null && !name.contains("#")) {
                for (Map.Entry<String, Duration> entry : ttlByPrefix.entrySet()) {
                    String prefix = entry.getKey();
                    if (name.equals(prefix) || name.startsWith(prefix + ":")) {
                        effectiveConfig = cacheConfig.entryTtl(entry.getValue());
                        break;
                    }
                }
            }
            return super.createRedisCache(name, effectiveConfig);
        }

    }

}
