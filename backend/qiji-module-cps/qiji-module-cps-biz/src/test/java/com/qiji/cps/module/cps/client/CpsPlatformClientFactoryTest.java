package com.qiji.cps.module.cps.client;

import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.dal.dataobject.platform.CpsPlatformDO;
import com.qiji.cps.module.cps.dal.dataobject.vendor.CpsApiVendorDO;
import com.qiji.cps.module.cps.service.platform.CpsPlatformService;
import com.qiji.cps.module.cps.service.vendor.CpsApiVendorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * {@link CpsPlatformClientFactory} 路由逻辑单元测试
 *
 * @author CPS System
 */
@ExtendWith(MockitoExtension.class)
class CpsPlatformClientFactoryTest {

    @InjectMocks
    private CpsPlatformClientFactory factory;

    @Mock
    private CpsPlatformService platformService;

    @Mock
    private CpsApiVendorService vendorService;

    /**
     * 简单的平台客户端实现
     */
    private static class StubPlatformClient implements CpsPlatformClient {
        private final String code;
        StubPlatformClient(String code) { this.code = code; }
        @Override public String getPlatformCode() { return code; }
        @Override public CpsGoodsSearchResult searchGoods(CpsGoodsSearchRequest request) { return null; }
        @Override public CpsPromotionLinkResult generatePromotionLink(CpsPromotionLinkRequest request) { return null; }
        @Override public List<CpsOrderDTO> queryOrders(CpsOrderQueryRequest request) { return null; }
        @Override public boolean testConnection() { return true; }
    }

    /**
     * 简单的供应商客户端实现
     */
    private static class StubVendorClient implements CpsApiVendorClient {
        private final String vendorCode;
        private final String platformCode;
        StubVendorClient(String vendorCode, String platformCode) {
            this.vendorCode = vendorCode;
            this.platformCode = platformCode;
        }
        @Override public String getVendorCode() { return vendorCode; }
        @Override public String getPlatformCode() { return platformCode; }
        @Override public String getVendorType() { return "aggregator"; }
        @Override public CpsGoodsSearchResult searchGoods(CpsGoodsSearchRequest request, CpsVendorConfig config) { return null; }
        @Override public CpsPromotionLinkResult generatePromotionLink(CpsPromotionLinkRequest request, CpsVendorConfig config) { return null; }
        @Override public List<CpsOrderDTO> queryOrders(CpsOrderQueryRequest request, CpsVendorConfig config) { return Collections.emptyList(); }
        @Override public boolean testConnection(CpsVendorConfig config) { return true; }
    }

    @BeforeEach
    void setUp() throws Exception {
        // 通过反射注入平台客户端和供应商客户端列表
        var platformClientsField = CpsPlatformClientFactory.class.getDeclaredField("platformClients");
        platformClientsField.setAccessible(true);
        platformClientsField.set(factory, List.of(
                new StubPlatformClient("taobao"),
                new StubPlatformClient("jd")
        ));

        var vendorClientsField = CpsPlatformClientFactory.class.getDeclaredField("vendorClients");
        vendorClientsField.setAccessible(true);
        vendorClientsField.set(factory, List.of(
                new StubVendorClient("dataoke", "taobao"),
                new StubVendorClient("dataoke", "jd"),
                new StubVendorClient("haodanku", "taobao")
        ));

        // 执行初始化
        factory.init();
    }

    @Test
    @DisplayName("getClient 应返回正确的平台适配器")
    void testGetClient() {
        assertNotNull(factory.getClient("taobao"));
        assertNotNull(factory.getClient("jd"));
        assertNull(factory.getClient("pdd"));
    }

    @Test
    @DisplayName("getRequiredClient 不存在时应抛出异常")
    void testGetRequiredClient_throwsOnMissing() {
        assertThrows(IllegalArgumentException.class, () -> factory.getRequiredClient("nonexistent"));
    }

    @Test
    @DisplayName("getVendorClient 应根据 vendorCode:platformCode 返回供应商客户端")
    void testGetVendorClient() {
        CpsApiVendorClient client = factory.getVendorClient("dataoke", "taobao");
        assertNotNull(client);
        assertEquals("dataoke", client.getVendorCode());
        assertEquals("taobao", client.getPlatformCode());

        // 好单库-淘宝
        CpsApiVendorClient hdkClient = factory.getVendorClient("haodanku", "taobao");
        assertNotNull(hdkClient);
        assertEquals("haodanku", hdkClient.getVendorCode());

        // 不存在的组合
        assertNull(factory.getVendorClient("haodanku", "jd"));
    }

    @Test
    @DisplayName("getActiveVendorClient 应根据平台配置返回激活的供应商")
    void testGetActiveVendorClient() {
        CpsPlatformDO platform = new CpsPlatformDO();
        platform.setActiveVendorCode("dataoke");
        when(platformService.getPlatformByCode("taobao")).thenReturn(platform);

        CpsApiVendorClient client = factory.getActiveVendorClient("taobao");
        assertNotNull(client);
        assertEquals("dataoke", client.getVendorCode());
    }

    @Test
    @DisplayName("getActiveVendorClient 平台不存在时返回 null")
    void testGetActiveVendorClient_platformNotFound() {
        when(platformService.getPlatformByCode("vip")).thenReturn(null);
        assertNull(factory.getActiveVendorClient("vip"));
    }

    @Test
    @DisplayName("getActiveVendorClient 未设置 activeVendorCode 时返回 null，不再硬编码 dataoke")
    void testGetActiveVendorClient_returnsNullWhenActiveVendorMissing() {
        CpsPlatformDO platform = new CpsPlatformDO();
        platform.setActiveVendorCode(null);
        when(platformService.getPlatformByCode("taobao")).thenReturn(platform);

        assertNull(factory.getActiveVendorClient("taobao"));
    }

    @Test
    @DisplayName("withVendorCode 指定供应商只影响当前回调且执行后不串扰")
    void testWithVendorCode_overrideDoesNotLeak() {
        CpsPlatformDO platform = new CpsPlatformDO();
        platform.setActiveVendorCode("dataoke");
        when(platformService.getPlatformByCode("taobao")).thenReturn(platform);

        CpsApiVendorClient overrideClient = factory.withVendorCode("haodanku",
                () -> factory.getActiveVendorClient("taobao"));
        CpsApiVendorClient defaultClient = factory.getActiveVendorClient("taobao");

        assertNotNull(overrideClient);
        assertEquals("haodanku", overrideClient.getVendorCode());
        assertNotNull(defaultClient);
        assertEquals("dataoke", defaultClient.getVendorCode());
    }

    @Test
    @DisplayName("getActiveVendorConfig 应通过 vendorService 获取配置")
    void testGetActiveVendorConfig() {
        CpsPlatformDO platform = new CpsPlatformDO();
        platform.setActiveVendorCode("dataoke");
        when(platformService.getPlatformByCode("taobao")).thenReturn(platform);

        CpsVendorConfig expectedConfig = CpsVendorConfig.builder()
                .vendorCode("dataoke")
                .platformCode("taobao")
                .appKey("testKey")
                .appSecret("testSecret")
                .apiBaseUrl("https://openapi.dataoke.com/api")
                .build();
        when(vendorService.getVendorConfig("dataoke", "taobao")).thenReturn(expectedConfig);

        CpsVendorConfig config = factory.getActiveVendorConfig("taobao");
        assertNotNull(config);
        assertEquals("dataoke", config.getVendorCode());
        assertEquals("testKey", config.getAppKey());
    }

    @Test
    @DisplayName("getRegisteredPlatformCodes 应返回所有注册的平台编码")
    void testGetRegisteredPlatformCodes() {
        var codes = factory.getRegisteredPlatformCodes();
        assertTrue(codes.contains("taobao"));
        assertTrue(codes.contains("jd"));
        assertEquals(2, codes.size());
    }

    @Test
    @DisplayName("getRegisteredVendorDescriptors 应忽略空描述符并保持排序稳定")
    void testGetRegisteredVendorDescriptors_ignoresNullDescriptor() throws Exception {
        CpsApiVendorClient nullDescriptor = new StubVendorClient("null-vendor", "taobao") {
            @Override
            public CpsVendorDescriptor describe() {
                return null;
            }
        };
        var field = CpsPlatformClientFactory.class.getDeclaredField("vendorClientMap");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        var map = (java.util.Map<String, CpsApiVendorClient>) field.get(factory);
        map.put("null-vendor:taobao", nullDescriptor);

        assertDoesNotThrow(() -> factory.getRegisteredVendorDescriptors());
        assertTrue(factory.getRegisteredVendorDescriptors().stream()
                .noneMatch(descriptor -> descriptor == null));
    }

    @Test
    void orderSyncReturnsNullWhenTenantHasNoEnabledVendor() {
        when(vendorService.getEnabledVendorsByPlatform("taobao")).thenReturn(List.of());

        assertNull(factory.resolveOrderSyncVendorCode("taobao"));
    }

    @Test
    void orderSyncPrefersEnabledActiveVendorWithOrderCapability() {
        when(platformService.getPlatformByCode("taobao")).thenReturn(platformWithActiveVendor("dataoke"));
        when(vendorService.getEnabledVendorsByPlatform("taobao")).thenReturn(List.of(
                enabledVendor("haodanku"), enabledVendor("dataoke")));

        assertEquals("dataoke", factory.resolveOrderSyncVendorCode("taobao"));
    }

    @Test
    void orderSyncFallsBackByEnabledPriorityWithoutChangingSearchRoute() throws Exception {
        registerSearchOnlyOfficialVendor();
        when(platformService.getPlatformByCode("taobao")).thenReturn(platformWithActiveVendor("official"));
        when(vendorService.getEnabledVendorsByPlatform("taobao")).thenReturn(List.of(
                enabledVendor("unknown"), enabledVendor("official"),
                enabledVendor("haodanku"), enabledVendor("dataoke")));

        assertEquals("haodanku", factory.resolveOrderSyncVendorCode("taobao"));
        assertEquals("official", factory.getActiveVendorClient("taobao").getVendorCode());
    }

    @Test
    void orderSyncRejectsConfiguredVendorsWithoutOrderCapability() throws Exception {
        registerSearchOnlyOfficialVendor();
        when(platformService.getPlatformByCode("taobao")).thenReturn(platformWithActiveVendor("official"));
        when(vendorService.getEnabledVendorsByPlatform("taobao")).thenReturn(List.of(enabledVendor("official")));

        assertThrows(CpsVendorException.class, () -> factory.resolveOrderSyncVendorCode("taobao"));
    }

    @Test
    void orderSyncRejectsConfiguredVendorWithoutRegisteredImplementation() {
        when(platformService.getPlatformByCode("taobao")).thenReturn(platformWithActiveVendor("unknown"));
        when(vendorService.getEnabledVendorsByPlatform("taobao")).thenReturn(List.of(enabledVendor("unknown")));

        assertThrows(CpsVendorException.class, () -> factory.resolveOrderSyncVendorCode("taobao"));
    }

    @Test
    void orderSyncNeverSelectsActiveOrRegisteredVendorsOutsideEnabledList() {
        when(platformService.getPlatformByCode("taobao")).thenReturn(platformWithActiveVendor("dataoke"));
        when(vendorService.getEnabledVendorsByPlatform("taobao")).thenReturn(List.of(enabledVendor("haodanku")));

        assertEquals("haodanku", factory.resolveOrderSyncVendorCode("taobao"));
        assertEquals("dataoke", factory.getActiveVendorClient("taobao").getVendorCode());
    }

    @Test
    void orderSyncUsesEnabledVendorWhenActiveVendorIsUnset() {
        when(platformService.getPlatformByCode("taobao")).thenReturn(platformWithActiveVendor(null));
        when(vendorService.getEnabledVendorsByPlatform("taobao")).thenReturn(List.of(enabledVendor("haodanku")));

        assertEquals("haodanku", factory.resolveOrderSyncVendorCode("taobao"));
    }

    @Test
    void orderSyncReevaluatesTenantScopedEnabledVendorsOnEveryCall() throws Exception {
        registerSearchOnlyOfficialVendor();
        when(platformService.getPlatformByCode("taobao")).thenReturn(platformWithActiveVendor("official"));
        when(vendorService.getEnabledVendorsByPlatform("taobao")).thenReturn(
                List.of(enabledVendor("dataoke")), List.of(enabledVendor("haodanku")), List.of());

        assertEquals("dataoke", factory.resolveOrderSyncVendorCode("taobao"));
        assertEquals("haodanku", factory.resolveOrderSyncVendorCode("taobao"));
        assertNull(factory.resolveOrderSyncVendorCode("taobao"));
        verify(vendorService, times(3)).getEnabledVendorsByPlatform("taobao");
    }

    @Test
    @DisplayName("withStrictVendorCode 应设置严格模式并在结束后清理")
    void withStrictVendorCode_setsStrictModeAndRestores() {
        assertFalse(factory.isStrictVendorMode());
        boolean inside = factory.withStrictVendorCode("official", () -> {
            assertEquals("official", factory.resolveActiveVendorCode("taobao"));
            return factory.isStrictVendorMode();
        });
        assertTrue(inside);
        assertFalse(factory.isStrictVendorMode());
    }

    @Test
    @DisplayName("resolveOrderSyncVendorCodes 返回全部已启用且支持查单的供应商且默认优先")
    void resolveOrderSyncVendorCodes_returnsAllCapableEnabledVendorsWithActiveFirst() throws Exception {
        registerSearchOnlyOfficialVendor();
        when(platformService.getPlatformByCode("taobao")).thenReturn(platformWithActiveVendor("haodanku"));
        when(vendorService.getEnabledVendorsByPlatform("taobao")).thenReturn(List.of(
                enabledVendor("dataoke"), enabledVendor("official"), enabledVendor("haodanku")));

        assertEquals(List.of("haodanku", "dataoke"), factory.resolveOrderSyncVendorCodes("taobao"));
    }

    private CpsPlatformDO platformWithActiveVendor(String vendorCode) {
        return CpsPlatformDO.builder().platformCode("taobao").activeVendorCode(vendorCode).build();
    }

    private CpsApiVendorDO enabledVendor(String vendorCode) {
        return CpsApiVendorDO.builder().platformCode("taobao").vendorCode(vendorCode).status(1).build();
    }

    private void registerSearchOnlyOfficialVendor() throws Exception {
        CpsApiVendorClient official = new StubVendorClient("official", "taobao") {
            @Override
            public Set<CpsVendorCapability> getCapabilities() {
                return Set.of(CpsVendorCapability.GOODS_SEARCH, CpsVendorCapability.CONNECTION_TEST);
            }
        };
        var field = CpsPlatformClientFactory.class.getDeclaredField("vendorClientMap");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        var clients = (java.util.Map<String, CpsApiVendorClient>) field.get(factory);
        clients.put("official:taobao", official);
    }

}
