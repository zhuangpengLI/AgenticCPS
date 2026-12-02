package com.qiji.cps.module.cps.service.goods;

import com.qiji.cps.framework.common.util.json.JsonUtils;
import com.qiji.cps.module.cps.client.history.CpsGoodsExternalHistoryProvider;
import com.qiji.cps.module.cps.config.CpsExternalHistoryProperties;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsExternalHistoryRespVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CpsGoodsExternalHistoryServiceImplTest {

    private CpsExternalHistoryProperties properties;

    @Mock
    private CpsGoodsExternalHistoryProvider provider;
    @Mock
    private ObjectProvider<StringRedisTemplate> redisTemplateProvider;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;

    private CpsGoodsExternalHistoryServiceImpl service;

    @BeforeEach
    void setUp() {
        properties = new CpsExternalHistoryProperties();
        properties.setEnabled(true);
        properties.setProvider("haodanku");
        properties.setCacheTtlSeconds(10800L);
        properties.setEmptyCacheTtlSeconds(1800L);
        properties.setCircuitBreakerFailureThreshold(2);
        properties.setCircuitBreakerOpenSeconds(300L);

        lenient().when(provider.getProviderCode()).thenReturn("haodanku");
        lenient().when(provider.getProviderName()).thenReturn("好单库");
        lenient().when(provider.supportsPlatform("taobao")).thenReturn(true);
        lenient().when(provider.supportsPlatform("jd")).thenReturn(false);
        lenient().when(redisTemplateProvider.getIfAvailable()).thenReturn(redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        service = new CpsGoodsExternalHistoryServiceImpl(properties, List.of(provider), redisTemplateProvider);
    }

    @Test
    @DisplayName("getExternalHistory - 配置关闭时直接返回禁用状态，不发起外部调用")
    void getExternalHistory_returnsDisabledWhenFeatureOff() {
        properties.setEnabled(false);

        CpsGoodsExternalHistoryRespVO resp = service.getExternalHistory("taobao", "690257841045", false);

        assertFalse(resp.getEnabled());
        assertFalse(resp.getAvailable());
        verify(provider, never()).fetchHistory(anyString(), anyString());
    }

    @Test
    @DisplayName("getExternalHistory - 不支持的平台直接返回 unsupported，不发起外部调用")
    void getExternalHistory_returnsUnsupportedForJdPlatform() {
        CpsGoodsExternalHistoryRespVO resp = service.getExternalHistory("jd", "10001", false);

        assertTrue(resp.getEnabled());
        assertFalse(resp.getSupported());
        assertFalse(resp.getAvailable());
        verify(provider, never()).fetchHistory(anyString(), anyString());
    }

    @Test
    @DisplayName("getExternalHistory - 命中 Redis 缓存时直接返回缓存结果")
    void getExternalHistory_returnsCachedResultWhenRedisHit() {
        CpsGoodsExternalHistoryRespVO cached = CpsGoodsExternalHistoryRespVO.builder()
                .enabled(true)
                .supported(true)
                .available(true)
                .providerCode("haodanku")
                .goodsId("690257841045")
                .trendList(List.of(CpsGoodsExternalHistoryRespVO.TrendPoint.builder()
                        .date("2026-12-01")
                        .actualPrice(new BigDecimal("19.00"))
                        .build()))
                .build();
        when(valueOperations.get("cps:goods:external-history:haodanku:taobao:690257841045"))
                .thenReturn(JsonUtils.toJsonString(cached));

        CpsGoodsExternalHistoryRespVO resp = service.getExternalHistory("taobao", "690257841045", false);

        assertTrue(resp.getAvailable());
        assertTrue(resp.getFromCache());
        assertEquals(1, resp.getTrendList().size());
        verify(provider, never()).fetchHistory(anyString(), anyString());
    }

    @Test
    @DisplayName("getExternalHistory - 未命中缓存时调用 Provider 并写入 3 小时缓存")
    void getExternalHistory_fetchesAndCachesOnMiss() {
        when(valueOperations.get("cps:goods:external-history:haodanku:taobao:690257841045")).thenReturn(null);
        when(provider.fetchHistory("taobao", "690257841045")).thenReturn(CpsGoodsExternalHistoryRespVO.builder()
                .available(true)
                .providerCode("haodanku")
                .providerName("好单库")
                .platformCode("taobao")
                .goodsId("690257841045")
                .build());

        CpsGoodsExternalHistoryRespVO resp = service.getExternalHistory("taobao", "690257841045", false);

        assertTrue(resp.getAvailable());
        assertFalse(resp.getFromCache());
        verify(valueOperations).set(
                eq("cps:goods:external-history:haodanku:taobao:690257841045"),
                anyString(),
                eq(Duration.ofSeconds(10800L)));
    }

    @Test
    @DisplayName("getExternalHistory - 连续失败达到阈值后触发熔断，冷却期内不再调用外部接口")
    void getExternalHistory_opensCircuitAfterConsecutiveFailures() {
        when(valueOperations.get(anyString())).thenReturn(null);
        when(provider.fetchHistory("taobao", "111")).thenThrow(new IllegalStateException("timeout"));

        CpsGoodsExternalHistoryRespVO r1 = service.getExternalHistory("taobao", "111", false);
        CpsGoodsExternalHistoryRespVO r2 = service.getExternalHistory("taobao", "111", false);
        CpsGoodsExternalHistoryRespVO r3 = service.getExternalHistory("taobao", "111", false);

        assertFalse(r1.getAvailable());
        assertFalse(r2.getAvailable());
        assertFalse(r3.getAvailable());
        assertTrue(r3.getDegradedMessage().contains("保护降级"));
        // 阈值 = 2，第 3 次被熔断短路，provider 只被调用 2 次
        verify(provider, times(2)).fetchHistory("taobao", "111");
    }

    @Test
    @DisplayName("getExternalHistory - forceRefresh=true 时跳过缓存直接刷新")
    void getExternalHistory_forceRefreshSkipsCacheRead() {
        when(provider.fetchHistory("taobao", "690257841045")).thenReturn(CpsGoodsExternalHistoryRespVO.builder()
                .available(false)
                .providerCode("haodanku")
                .providerName("好单库")
                .platformCode("taobao")
                .goodsId("690257841045")
                .build());

        CpsGoodsExternalHistoryRespVO resp = service.getExternalHistory("taobao", "690257841045", true);

        assertFalse(resp.getAvailable());
        verify(valueOperations, never()).get(anyString());
        verify(valueOperations).set(
                eq("cps:goods:external-history:haodanku:taobao:690257841045"),
                anyString(),
                eq(Duration.ofSeconds(1800L)));
    }
}
