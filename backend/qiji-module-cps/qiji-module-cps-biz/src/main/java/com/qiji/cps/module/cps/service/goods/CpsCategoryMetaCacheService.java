package com.qiji.cps.module.cps.service.goods;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSelectionOption;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * 商品分类树两级缓存服务（进程内 L1 TTL + 可选 Redis L2）。
 *
 * <p>隔离维度：{@code tenantId : platformCode : vendorCode}。
 * 仅缓存非空成功结果；上游返回空或抛异常时不缓存负结果，保证瞬时故障恢复后可及时生效。</p>
 */
@Slf4j
@Component
public class CpsCategoryMetaCacheService {

    private static final String REDIS_KEY_PREFIX = "cps:goods-square:category:";
    private static final Duration L1_TTL = Duration.ofMinutes(30);
    private static final Duration L2_TTL = Duration.ofHours(6);
    private static final int MAX_L1_ENTRIES = 200;

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private final Map<String, CacheEntry> localCache = new ConcurrentHashMap<>();
    private final Clock clock;

    @Autowired(required = false)
    private StringRedisTemplate stringRedisTemplate;

    public CpsCategoryMetaCacheService() {
        this(Clock.systemUTC());
    }

    public CpsCategoryMetaCacheService(Clock clock) {
        this.clock = clock == null ? Clock.systemUTC() : clock;
    }

    /**
     * 获取或加载指定平台×供应商的分类列表。
     *
     * @param platformCode 平台编码
     * @param vendorCode   供应商编码
     * @param loader       上游分类加载器
     * @return 非空分类列表，失败或无数据时返回空列表
     */
    public List<CpsGoodsSelectionOption> getOrLoad(
            String platformCode,
            String vendorCode,
            Supplier<List<CpsGoodsSelectionOption>> loader) {
        if (loader == null || !StringUtils.hasText(platformCode) || !StringUtils.hasText(vendorCode)) {
            return Collections.emptyList();
        }
        String cacheKey = buildCacheKey(platformCode, vendorCode);

        List<CpsGoodsSelectionOption> l1 = readLocal(cacheKey);
        if (l1 != null) {
            return l1;
        }

        List<CpsGoodsSelectionOption> l2 = readRedis(cacheKey);
        if (l2 != null && !l2.isEmpty()) {
            writeLocal(cacheKey, l2);
            return l2;
        }

        List<CpsGoodsSelectionOption> loaded;
        try {
            loaded = loader.get();
        } catch (Exception e) {
            log.warn("[goods-square] 上游分类加载失败，将回退默认配置: platform={}, vendor={}, err={}",
                    platformCode, vendorCode, e.getMessage());
            return Collections.emptyList();
        }
        if (loaded == null || loaded.isEmpty()) {
            return Collections.emptyList();
        }
        List<CpsGoodsSelectionOption> immutable = List.copyOf(loaded);
        writeLocal(cacheKey, immutable);
        writeRedis(cacheKey, immutable);
        return immutable;
    }

    /**
     * 仅读取已缓存的分类列表（不触发上游请求），用于反查类目名称等轻量路径。
     */
    public List<CpsGoodsSelectionOption> getCachedIfPresent(String platformCode, String vendorCode) {
        if (!StringUtils.hasText(platformCode) || !StringUtils.hasText(vendorCode)) {
            return Collections.emptyList();
        }
        String cacheKey = buildCacheKey(platformCode, vendorCode);
        List<CpsGoodsSelectionOption> l1 = readLocal(cacheKey);
        if (l1 != null) {
            return l1;
        }
        List<CpsGoodsSelectionOption> l2 = readRedis(cacheKey);
        if (l2 != null && !l2.isEmpty()) {
            writeLocal(cacheKey, l2);
            return l2;
        }
        return Collections.emptyList();
    }

    /**
     * 失效指定平台×供应商的分类缓存。
     */
    public void evict(String platformCode, String vendorCode) {
        if (!StringUtils.hasText(platformCode) || !StringUtils.hasText(vendorCode)) {
            return;
        }
        String cacheKey = buildCacheKey(platformCode, vendorCode);
        localCache.remove(cacheKey);
        if (stringRedisTemplate != null) {
            try {
                stringRedisTemplate.delete(REDIS_KEY_PREFIX + cacheKey);
            } catch (Exception e) {
                log.debug("[goods-square] 清理分类 Redis 缓存失败: key={}, err={}", cacheKey, e.getMessage());
            }
        }
    }

    /**
     * 清空进程内 L1 缓存（测试或全量刷新用）。
     */
    public void clearLocal() {
        localCache.clear();
    }

    String buildCacheKey(String platformCode, String vendorCode) {
        Long tenantId = TenantContextHolder.getTenantId();
        String tenantPart = tenantId == null ? "0" : String.valueOf(tenantId);
        return tenantPart + ":"
                + platformCode.trim().toLowerCase(Locale.ROOT) + ":"
                + vendorCode.trim().toLowerCase(Locale.ROOT);
    }

    private List<CpsGoodsSelectionOption> readLocal(String key) {
        CacheEntry entry = localCache.get(key);
        if (entry == null) {
            return null;
        }
        if (clock.millis() >= entry.expireAtMillis()) {
            localCache.remove(key, entry);
            return null;
        }
        return entry.categories();
    }

    private void writeLocal(String key, List<CpsGoodsSelectionOption> categories) {
        if (localCache.size() >= MAX_L1_ENTRIES) {
            long now = clock.millis();
            localCache.entrySet().removeIf(e -> now >= e.getValue().expireAtMillis());
            if (localCache.size() >= MAX_L1_ENTRIES) {
                localCache.clear();
            }
        }
        localCache.put(key, new CacheEntry(categories, clock.millis() + L1_TTL.toMillis()));
    }

    private List<CpsGoodsSelectionOption> readRedis(String key) {
        if (stringRedisTemplate == null) {
            return null;
        }
        try {
            String raw = stringRedisTemplate.opsForValue().get(REDIS_KEY_PREFIX + key);
            if (!StringUtils.hasText(raw)) {
                return null;
            }
            List<CpsGoodsSelectionOption> parsed = OBJECT_MAPPER.readValue(raw, new TypeReference<>() {});
            return parsed == null || parsed.isEmpty() ? null : List.copyOf(parsed);
        } catch (Exception e) {
            log.debug("[goods-square] 读取分类 Redis 缓存失败，将回源上游: key={}, err={}", key, e.getMessage());
            return null;
        }
    }

    private void writeRedis(String key, List<CpsGoodsSelectionOption> categories) {
        if (stringRedisTemplate == null) {
            return;
        }
        try {
            String json = OBJECT_MAPPER.writeValueAsString(categories);
            stringRedisTemplate.opsForValue().set(REDIS_KEY_PREFIX + key, json, L2_TTL);
        } catch (Exception e) {
            log.debug("[goods-square] 写入分类 Redis 缓存失败（已保留 L1 缓存）: key={}, err={}", key, e.getMessage());
        }
    }

    private record CacheEntry(List<CpsGoodsSelectionOption> categories, long expireAtMillis) {}

}
