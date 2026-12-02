package com.qiji.cps.module.cps.service.goods;

import com.qiji.cps.framework.common.util.json.JsonUtils;
import com.qiji.cps.module.cps.client.history.CpsGoodsExternalHistoryProvider;
import com.qiji.cps.module.cps.config.CpsExternalHistoryProperties;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsExternalHistoryRespVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * CPS 管理后台商品外部历史参考 Service 实现。
 *
 * <p>特性：配置总开关 + 多 Provider 可插拔路由 + Redis 读写缓存 + 轻量熔断保护 + 异常静默降级。</p>
 */
@Slf4j
@Service
public class CpsGoodsExternalHistoryServiceImpl implements CpsGoodsExternalHistoryService {

    private static final String CACHE_KEY_PREFIX = "cps:goods:external-history:";

    private final CpsExternalHistoryProperties properties;
    private final List<CpsGoodsExternalHistoryProvider> providers;
    private final ObjectProvider<StringRedisTemplate> redisTemplateProvider;

    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);
    private final AtomicLong circuitOpenUntilEpochMs = new AtomicLong(0L);

    public CpsGoodsExternalHistoryServiceImpl(
            CpsExternalHistoryProperties properties,
            List<CpsGoodsExternalHistoryProvider> providers,
            ObjectProvider<StringRedisTemplate> redisTemplateProvider) {
        this.properties = properties;
        this.providers = providers != null ? providers : Collections.emptyList();
        this.redisTemplateProvider = redisTemplateProvider;
    }

    @Override
    public CpsGoodsExternalHistoryRespVO getExternalHistory(String platformCode, String goodsId, boolean forceRefresh) {
        String normalizedPlatform = StringUtils.hasText(platformCode)
                ? platformCode.trim().toLowerCase(Locale.ROOT) : "";
        String normalizedGoodsId = StringUtils.hasText(goodsId) ? goodsId.trim() : "";

        if (properties == null || !properties.isEnabled()) {
            return CpsGoodsExternalHistoryRespVO.builder()
                    .enabled(false)
                    .supported(false)
                    .available(false)
                    .platformCode(normalizedPlatform)
                    .goodsId(normalizedGoodsId)
                    .fromCache(false)
                    .degradedMessage("外部历史参考功能已关闭")
                    .build();
        }

        CpsGoodsExternalHistoryProvider provider = resolveActiveProvider();
        if (provider == null) {
            return CpsGoodsExternalHistoryRespVO.builder()
                    .enabled(true)
                    .supported(false)
                    .available(false)
                    .providerCode(properties.getProvider())
                    .platformCode(normalizedPlatform)
                    .goodsId(normalizedGoodsId)
                    .fromCache(false)
                    .degradedMessage("未找到可用的外部历史数据源适配器")
                    .build();
        }

        if (!StringUtils.hasText(normalizedGoodsId) || !provider.supportsPlatform(normalizedPlatform)) {
            return CpsGoodsExternalHistoryRespVO.builder()
                    .enabled(true)
                    .supported(false)
                    .available(false)
                    .providerCode(provider.getProviderCode())
                    .providerName(provider.getProviderName())
                    .platformCode(normalizedPlatform)
                    .goodsId(normalizedGoodsId)
                    .fromCache(false)
                    .degradedMessage("当前平台暂不支持外部历史参考（仅支持淘宝/天猫商品）")
                    .build();
        }

        String cacheKey = buildCacheKey(provider.getProviderCode(), normalizedPlatform, normalizedGoodsId);
        if (!forceRefresh) {
            CpsGoodsExternalHistoryRespVO cached = readFromCache(cacheKey);
            if (cached != null) {
                cached.setFromCache(true);
                return cached;
            }
        }

        if (isCircuitOpen()) {
            return buildDegradedResponse(provider, normalizedPlatform, normalizedGoodsId,
                    "外部历史服务短时波动已触发保护降级，请稍后重试或使用自有价格跟踪");
        }

        try {
            CpsGoodsExternalHistoryRespVO result = provider.fetchHistory(normalizedPlatform, normalizedGoodsId);
            if (result == null) {
                recordFailure();
                return buildDegradedResponse(provider, normalizedPlatform, normalizedGoodsId,
                        "外部历史服务暂未返回有效数据，已自动降级");
            }
            resetCircuit();
            if (result.getCachedAt() == null) {
                result.setCachedAt(LocalDateTime.now());
            }
            result.setEnabled(true);
            result.setSupported(true);
            result.setFromCache(false);
            long ttlSeconds = Boolean.TRUE.equals(result.getAvailable())
                    ? Math.max(60L, properties.getCacheTtlSeconds())
                    : Math.max(60L, properties.getEmptyCacheTtlSeconds());
            writeToCache(cacheKey, result, ttlSeconds);
            return result;
        } catch (Exception ex) {
            recordFailure();
            log.warn("[CpsGoodsExternalHistoryService] 获取外部历史失败 provider={} platform={} goodsId={}: {}",
                    provider.getProviderCode(), normalizedPlatform, normalizedGoodsId, ex.getMessage());
            return buildDegradedResponse(provider, normalizedPlatform, normalizedGoodsId,
                    "外部历史服务请求超时或暂不可用，已自动降级（不影响商品主体功能）");
        }
    }

    private CpsGoodsExternalHistoryProvider resolveActiveProvider() {
        String configured = properties.getProvider();
        if (!StringUtils.hasText(configured) || "none".equalsIgnoreCase(configured.trim())) {
            return null;
        }
        for (CpsGoodsExternalHistoryProvider provider : providers) {
            if (configured.trim().equalsIgnoreCase(provider.getProviderCode())) {
                return provider;
            }
        }
        return null;
    }

    private String buildCacheKey(String providerCode, String platformCode, String goodsId) {
        return CACHE_KEY_PREFIX + providerCode + ":" + platformCode + ":" + goodsId;
    }

    private CpsGoodsExternalHistoryRespVO readFromCache(String cacheKey) {
        StringRedisTemplate redisTemplate = redisTemplateProvider != null
                ? redisTemplateProvider.getIfAvailable() : null;
        if (redisTemplate == null) {
            return null;
        }
        try {
            String raw = redisTemplate.opsForValue().get(cacheKey);
            if (!StringUtils.hasText(raw)) {
                return null;
            }
            return JsonUtils.parseObject(raw, CpsGoodsExternalHistoryRespVO.class);
        } catch (Exception ex) {
            log.warn("[CpsGoodsExternalHistoryService] 读取缓存失败 key={}: {}", cacheKey, ex.getMessage());
            return null;
        }
    }

    private void writeToCache(String cacheKey, CpsGoodsExternalHistoryRespVO value, long ttlSeconds) {
        StringRedisTemplate redisTemplate = redisTemplateProvider != null
                ? redisTemplateProvider.getIfAvailable() : null;
        if (redisTemplate == null) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(cacheKey, JsonUtils.toJsonString(value), Duration.ofSeconds(ttlSeconds));
        } catch (Exception ex) {
            log.warn("[CpsGoodsExternalHistoryService] 写入缓存失败 key={}: {}", cacheKey, ex.getMessage());
        }
    }

    private boolean isCircuitOpen() {
        long openUntil = circuitOpenUntilEpochMs.get();
        return openUntil > 0L && System.currentTimeMillis() < openUntil;
    }

    private void recordFailure() {
        int threshold = Math.max(1, properties.getCircuitBreakerFailureThreshold());
        int failures = consecutiveFailures.incrementAndGet();
        if (failures >= threshold) {
            long openSeconds = Math.max(10L, properties.getCircuitBreakerOpenSeconds());
            circuitOpenUntilEpochMs.set(System.currentTimeMillis() + openSeconds * 1000L);
            log.warn("[CpsGoodsExternalHistoryService] 连续失败达到阈值({})，开启熔断保护 {} 秒",
                    threshold, openSeconds);
        }
    }

    private void resetCircuit() {
        consecutiveFailures.set(0);
        circuitOpenUntilEpochMs.set(0L);
    }

    private CpsGoodsExternalHistoryRespVO buildDegradedResponse(
            CpsGoodsExternalHistoryProvider provider,
            String platformCode,
            String goodsId,
            String message) {
        return CpsGoodsExternalHistoryRespVO.builder()
                .enabled(true)
                .supported(true)
                .available(false)
                .providerCode(provider.getProviderCode())
                .providerName(provider.getProviderName())
                .platformCode(platformCode)
                .goodsId(goodsId)
                .fromCache(false)
                .cachedAt(LocalDateTime.now())
                .degradedMessage(message)
                .build();
    }
}
