package com.qiji.cps.module.cps.client.taobao;

import com.qiji.cps.module.cps.client.CpsApiVendorClient;
import com.qiji.cps.module.cps.client.CpsPlatformClientFactory;
import com.qiji.cps.module.cps.client.dto.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaobaoPlatformClientAdapterTest {

    @Mock private CpsPlatformClientFactory factory;
    @Mock private CpsApiVendorClient primaryVendor;
    @Mock private CpsApiVendorClient fallbackVendor;
    private TaobaoPlatformClientAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new TaobaoPlatformClientAdapter();
        ReflectionTestUtils.setField(adapter, "factory", factory);
    }

    @Test
    void searchGoods_returnsPrimaryResultWhenNotEmpty() {
        CpsVendorConfig primaryConfig = CpsVendorConfig.builder().vendorCode("dataoke").platformCode("taobao").build();
        CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
        request.setKeyword("手机");
        CpsGoodsSearchResult primaryResult = CpsGoodsSearchResult.builder()
                .list(List.of(CpsGoodsItem.builder().goodsId("1001").title("苹果手机").build()))
                .total(1L)
                .build();

        when(factory.getActiveVendorClient("taobao")).thenReturn(primaryVendor);
        when(factory.getActiveVendorConfig("taobao")).thenReturn(primaryConfig);
        when(primaryVendor.searchGoods(request, primaryConfig)).thenReturn(primaryResult);

        CpsGoodsSearchResult result = adapter.searchGoods(request);

        assertNotNull(result);
        assertEquals(1, result.getList().size());
        assertEquals("1001", result.getList().get(0).getGoodsId());
        verify(factory, never()).getVendorClient("haodanku", "taobao");
    }

    @Test
    void searchGoods_fallsBackToHaodankuWhenPrimaryDataokeReturnsEmpty() {
        CpsVendorConfig primaryConfig = CpsVendorConfig.builder().vendorCode("dataoke").platformCode("taobao").build();
        CpsVendorConfig fallbackConfig = CpsVendorConfig.builder().vendorCode("haodanku").platformCode("taobao").build();
        CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
        request.setKeyword("鼠标垫");

        CpsGoodsSearchResult emptyPrimaryResult = CpsGoodsSearchResult.builder()
                .list(Collections.emptyList())
                .total(0L)
                .build();
        CpsGoodsSearchResult fallbackResult = CpsGoodsSearchResult.builder()
                .list(List.of(CpsGoodsItem.builder().goodsId("hdk-2001").title("超大鼠标垫").build()))
                .total(1L)
                .build();

        when(factory.getActiveVendorClient("taobao")).thenReturn(primaryVendor);
        when(factory.getActiveVendorConfig("taobao")).thenReturn(primaryConfig);
        when(primaryVendor.getVendorCode()).thenReturn("dataoke");
        when(primaryVendor.searchGoods(request, primaryConfig)).thenReturn(emptyPrimaryResult);

        when(factory.getVendorClient("haodanku", "taobao")).thenReturn(fallbackVendor);
        when(factory.getVendorConfig("haodanku", "taobao")).thenReturn(fallbackConfig);
        when(fallbackVendor.searchGoods(request, fallbackConfig)).thenReturn(fallbackResult);

        CpsGoodsSearchResult result = adapter.searchGoods(request);

        assertNotNull(result);
        assertEquals(1, result.getList().size());
        assertEquals("hdk-2001", result.getList().get(0).getGoodsId());
        verify(fallbackVendor).searchGoods(request, fallbackConfig);
    }

    @Test
    void generatePromotionLink_fallsBackToDataokeWhenPrimaryFails() {
        CpsVendorConfig primaryConfig = CpsVendorConfig.builder().vendorCode("haodanku").platformCode("taobao").build();
        CpsVendorConfig fallbackConfig = CpsVendorConfig.builder().vendorCode("dataoke").platformCode("taobao").build();
        CpsPromotionLinkRequest request = new CpsPromotionLinkRequest();
        request.setGoodsId("hdk-2001");

        CpsPromotionLinkResult fallbackLinkResult = CpsPromotionLinkResult.builder()
                .shortUrl("https://s.click.taobao.com/test")
                .tpwd("￥test￥")
                .build();

        when(factory.getActiveVendorClient("taobao")).thenReturn(primaryVendor);
        when(factory.getActiveVendorConfig("taobao")).thenReturn(primaryConfig);
        when(primaryVendor.getVendorCode()).thenReturn("haodanku");
        when(primaryVendor.generatePromotionLink(request, primaryConfig)).thenReturn(null);

        when(factory.getVendorClient("dataoke", "taobao")).thenReturn(fallbackVendor);
        when(factory.getVendorConfig("dataoke", "taobao")).thenReturn(fallbackConfig);
        when(fallbackVendor.generatePromotionLink(request, fallbackConfig)).thenReturn(fallbackLinkResult);

        CpsPromotionLinkResult result = adapter.generatePromotionLink(request);

        assertNotNull(result);
        assertEquals("https://s.click.taobao.com/test", result.getShortUrl());
        verify(fallbackVendor).generatePromotionLink(request, fallbackConfig);
    }

    @Test
    void generatePromotionLink_fallsBackToDataokeWithVendorDefaultPidWhenOfficialUnsupported() {
        CpsVendorConfig officialConfig = CpsVendorConfig.builder()
                .vendorCode("official")
                .platformCode("taobao")
                .defaultAdzoneId("mm_10343758606_3420100257_116286950253")
                .build();
        CpsVendorConfig dataokeConfig = CpsVendorConfig.builder()
                .vendorCode("dataoke")
                .platformCode("taobao")
                .defaultAdzoneId("mm_44480323_46012675_116291900443")
                .build();
        CpsPromotionLinkRequest request = new CpsPromotionLinkRequest();
        request.setGoodsId("K2grz5S3toVj65gQMTmVOFJtW-5n4WgaoHWdmBeR0mUZ");
        request.setAdzoneId("mm_10343758606_3420100257_116286950253");

        CpsPromotionLinkResult dtkLinkResult = CpsPromotionLinkResult.builder()
                .shortUrl("https://s.click.taobao.com/GEU1jOh")
                .tpwd("￥Hjxu6hNc3Kq￥")
                .build();

        when(factory.getActiveVendorClient("taobao")).thenReturn(primaryVendor);
        when(factory.getActiveVendorConfig("taobao")).thenReturn(officialConfig);
        when(primaryVendor.getVendorCode()).thenReturn("official");
        when(primaryVendor.generatePromotionLink(request, officialConfig))
                .thenThrow(com.qiji.cps.module.cps.client.CpsVendorException.capabilityUnsupported(
                        "official", "taobao", com.qiji.cps.module.cps.client.CpsVendorCapability.PROMOTION_LINK));

        when(factory.getVendorClient("dataoke", "taobao")).thenReturn(fallbackVendor);
        when(factory.getVendorConfig("dataoke", "taobao")).thenReturn(dataokeConfig);
        when(fallbackVendor.generatePromotionLink(argThat(req ->
                "mm_44480323_46012675_116291900443".equals(req.getAdzoneId())), eq(dataokeConfig)))
                .thenReturn(dtkLinkResult);

        CpsPromotionLinkResult result = adapter.generatePromotionLink(request);

        assertNotNull(result);
        assertEquals("https://s.click.taobao.com/GEU1jOh", result.getShortUrl());
        assertEquals("official", result.getRequestedVendorCode());
        assertEquals("dataoke", result.getActualVendorCode());
        assertEquals("mm_44480323_46012675_116291900443", result.getActualAdzoneId());
        assertEquals(Boolean.TRUE, result.getFallbackUsed());
        assertEquals("AUTO", result.getRouteMode());
    }

    @Test
    void searchGoods_strictModeDoesNotFallbackWhenPrimaryReturnsEmpty() {
        CpsVendorConfig primaryConfig = CpsVendorConfig.builder().vendorCode("official").platformCode("taobao").build();
        CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
        request.setKeyword("不存在的商品");
        request.setStrictVendor(true);

        when(factory.getActiveVendorClient("taobao")).thenReturn(primaryVendor);
        when(factory.getActiveVendorConfig("taobao")).thenReturn(primaryConfig);
        when(primaryVendor.getVendorCode()).thenReturn("official");
        when(primaryVendor.searchGoods(request, primaryConfig)).thenReturn(CpsGoodsSearchResult.builder()
                .list(Collections.emptyList())
                .total(0L)
                .build());

        CpsGoodsSearchResult result = adapter.searchGoods(request);

        assertNotNull(result);
        assertTrue(result.getList().isEmpty());
        assertEquals("STRICT", result.getRouteMode());
        assertEquals("official", result.getRequestedVendorCode());
        assertEquals("official", result.getActualVendorCode());
        assertEquals(Boolean.FALSE, result.getFallbackUsed());
        verify(factory, never()).getVendorClient("dataoke", "taobao");
        verify(factory, never()).getVendorClient("haodanku", "taobao");
    }

    @Test
    void searchGoods_strictModePreservesOfficialIpWhitelistReasonInsteadOfGenericError() {
        CpsVendorConfig primaryConfig = CpsVendorConfig.builder().vendorCode("official").platformCode("taobao").build();
        CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
        request.setKeyword("今日精选");
        request.setStrictVendor(true);

        when(factory.getActiveVendorClient("taobao")).thenReturn(primaryVendor);
        when(factory.getActiveVendorConfig("taobao")).thenReturn(primaryConfig);
        when(primaryVendor.getVendorCode()).thenReturn("official");
        when(primaryVendor.searchGoods(request, primaryConfig)).thenThrow(
                com.qiji.cps.module.cps.client.CpsVendorException.upstreamRejected(
                        "official", "taobao", com.qiji.cps.module.cps.client.CpsVendorCapability.GOODS_SEARCH,
                        "TOP_IP_WHITELIST_LIMIT",
                        "淘宝官方接口被 IP 白名单拦截（当前出口 IP: 223.74.98.44），请在淘宝联盟开放平台应用管理中将其加入白名单"));

        CpsGoodsSearchResult result = adapter.searchGoods(request);

        assertNotNull(result);
        assertTrue(result.getList().isEmpty());
        assertEquals("STRICT", result.getRouteMode());
        assertNotNull(result.getFallbackReason());
        assertTrue(result.getFallbackReason().contains("白名单"));
        assertTrue(result.getFallbackReason().contains("223.74.98.44"));
        assertNotEquals("PRIMARY_SEARCH_ERROR", result.getFallbackReason());
    }

    @Test
    void searchGoods_strictModeKeepsPrimarySearchErrorForUnexpectedException() {
        CpsVendorConfig primaryConfig = CpsVendorConfig.builder().vendorCode("official").platformCode("taobao").build();
        CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
        request.setKeyword("今日精选");
        request.setStrictVendor(true);

        when(factory.getActiveVendorClient("taobao")).thenReturn(primaryVendor);
        when(factory.getActiveVendorConfig("taobao")).thenReturn(primaryConfig);
        when(primaryVendor.getVendorCode()).thenReturn("official");
        when(primaryVendor.searchGoods(request, primaryConfig))
                .thenThrow(new IllegalStateException("raw-secret transport error"));

        CpsGoodsSearchResult result = adapter.searchGoods(request);

        assertNotNull(result);
        assertTrue(result.getList().isEmpty());
        assertEquals("PRIMARY_SEARCH_ERROR", result.getFallbackReason());
        assertFalse(result.getFallbackReason().contains("raw-secret"));
    }

    @Test
    void generatePromotionLink_strictModeDoesNotFallbackWhenOfficialLacksCapability() {
        CpsVendorConfig officialConfig = CpsVendorConfig.builder().vendorCode("official").platformCode("taobao").build();
        CpsPromotionLinkRequest request = new CpsPromotionLinkRequest();
        request.setGoodsId("item-1");
        request.setStrictVendor(true);

        when(factory.getActiveVendorClient("taobao")).thenReturn(primaryVendor);
        when(factory.getActiveVendorConfig("taobao")).thenReturn(officialConfig);
        when(primaryVendor.getVendorCode()).thenReturn("official");
        when(primaryVendor.getCapabilities()).thenReturn(java.util.Set.of(
                com.qiji.cps.module.cps.client.CpsVendorCapability.GOODS_SEARCH,
                com.qiji.cps.module.cps.client.CpsVendorCapability.CONNECTION_TEST));

        CpsPromotionLinkResult result = adapter.generatePromotionLink(request);

        assertNull(result);
        verify(primaryVendor, never()).generatePromotionLink(any(), any());
        verify(factory, never()).getVendorClient("dataoke", "taobao");
        verify(factory, never()).getVendorClient("haodanku", "taobao");
    }
}
