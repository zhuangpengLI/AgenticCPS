package com.qiji.cps.module.cps.client.official.taobao;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qiji.cps.module.cps.client.CpsVendorCapability;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.client.official.eleme.TaobaoTopSigner;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Flow;
import java.nio.ByteBuffer;
import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TaobaoOfficialVendorClientTest {
    private final TaobaoOfficialVendorClient client = new TaobaoOfficialVendorClient();
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void declaresOnlyImplementedCapabilitiesAndRequiresAdzone() {
        assertEquals(Set.of(CpsVendorCapability.GOODS_SEARCH, CpsVendorCapability.CONNECTION_TEST),
                client.getCapabilities());
        assertFalse(client.getConfigSchema().validate(config(null)).isValid());
        assertTrue(client.getConfigSchema().validate(config("123")).isValid());
    }

    @Test
    void searchUsesUpgradeApiAndNumericPidSegmentWithRequestOverride() {
        CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
        request.setKeyword("咖啡");
        request.setAdzoneId("mm_11_22_456");
        request.setSortType(4);
        request.setHasCoupon(1);
        var params = client.buildSearchParams(request, config("123"));
        assertEquals("/taobao.tbk.dg.material.optional.upgrade", client.getSearchApiPath());
        assertEquals("456", params.get("adzone_id"));
        assertEquals("咖啡", params.get("q"));
        assertEquals("tk_rate_des", params.get("sort"));
        assertEquals(true, params.get("has_coupon"));
        assertThrows(CpsVendorException.class, () -> client.buildSearchParams(
                new CpsGoodsSearchRequest(), config("invalid-pid")));
    }

    @Test
    void priceSortUsesUpgradePromotionPriceField() {
        var request = new CpsGoodsSearchRequest();
        request.setSortType(2);
        assertEquals("final_promotion_price_asc", client.buildSearchParams(request, config("123")).get("sort"));
        request.setSortType(3);
        assertEquals("final_promotion_price_des", client.buildSearchParams(request, config("123")).get("sort"));
    }

    @Test
    void mapsUpgradeResponseWithoutInventingMissingPricesOrCommission() throws Exception {
        var response = mapper.readTree("""
                {"tbk_dg_material_optional_upgrade_response":{"total_results":2,"result_list":{"map_data":[
                  {"item_id":"encrypted-item-1","item_basic_info":{"title":"咖啡豆","pict_url":"//img.alicdn.com/a.jpg","shop_title":"咖啡店","volume":23,"user_type":1},
                   "price_promotion_info":{"reserve_price":"100.00","zk_final_price":"80.00","final_promotion_price":"70.00"},"publish_info":{"income_rate":"5.50","click_url":"//s.click.taobao.com/a"}},
                  {"item_id":"encrypted-item-2","item_basic_info":{"title":"咖啡杯"}}
                ]}}}
                """);
        var result = client.parseSearchResponse(response, new CpsGoodsSearchRequest());
        assertEquals(2L, result.getTotal());
        assertEquals(2, result.getList().size());
        var first = result.getList().get(0);
        assertEquals("encrypted-item-1", first.getGoodsId());
        assertEquals("咖啡豆", first.getTitle());
        assertEquals(new BigDecimal("70.00"), first.getActualPrice());
        assertEquals(new BigDecimal("5.50"), first.getCommissionRate());
        assertEquals("https://img.alicdn.com/a.jpg", first.getMainPic());
        assertEquals("official", first.getVendorCode());
        assertNull(result.getList().get(1).getActualPrice());
        assertNull(result.getList().get(1).getCommissionRate());
        assertNull(result.getList().get(1).getCommissionAmount());
    }

    @Test
    void malformedOrErrorResponsesNeverCountAsEmptySuccess() throws Exception {
        assertFalse(client.isSuccessResponse(mapper.readTree("{}")));
        assertFalse(client.isSuccessResponse(mapper.readTree("{\"error_response\":{\"code\":15}}")));
        assertThrows(CpsVendorException.class, () -> client.parseSearchResponse(
                mapper.readTree("{}"), new CpsGoodsSearchRequest()));
    }

    @Test
    void connectionTestsSearchWithConfiguredAdzoneAndSignsTopForm() throws Exception {
        HttpClient http = mockHttp("""
                {"tbk_dg_material_optional_upgrade_response":{"total_results":0,"result_list":{"map_data":[]}}}
                """);
        assertTrue(client.testConnection(config("mm_11_22_123")));
        var captor = org.mockito.ArgumentCaptor.forClass(HttpRequest.class);
        verify(http).send(captor.capture(), any());
        HttpRequest request = captor.getValue();
        assertEquals("https://eco.taobao.com/router/rest", request.uri().toString());
        assertEquals("POST", request.method());
        var params = form(request);
        assertEquals("taobao.tbk.dg.material.optional.upgrade", params.get("method"));
        assertEquals("123", params.get("adzone_id"));
        assertEquals("md5", params.get("sign_method"));
        assertEquals(TaobaoTopSigner.sign(params, "test-secret"), params.get("sign"));
    }

    @Test
    void rejectedAdzoneRemainsFailureAndDoesNotExposeUpstreamSecrets() throws Exception {
        mockHttp("""
                {"error_response":{"code":15,"sub_code":"4","sub_msg":"test-secret token rejected"}}
                """);
        var error = assertThrows(CpsVendorException.class, () -> client.testConnection(config("123")));
        assertEquals("4", error.getUpstreamCode());
        assertTrue(error.getMessage().contains("推广位"));
        assertFalse(error.getMessage().contains("test-secret"));
        assertThrows(CpsVendorException.class, () -> client.searchGoods(new CpsGoodsSearchRequest(), config("123")));
    }

    @Test
    void unsupportedPromotionAndOrdersFailExplicitly() {
        assertEquals("CAPABILITY_UNSUPPORTED", assertThrows(CpsVendorException.class,
                () -> client.generatePromotionLink(new CpsPromotionLinkRequest(), config("123"))).getCode());
        assertEquals("CAPABILITY_UNSUPPORTED", assertThrows(CpsVendorException.class,
                () -> client.queryOrders(new CpsOrderQueryRequest(), config("123"))).getCode());
    }

    @SuppressWarnings("unchecked")
    private HttpClient mockHttp(String json) throws Exception {
        HttpClient http = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn(json);
        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);
        var field = TaobaoOfficialVendorClient.class.getDeclaredField("httpClient");
        field.setAccessible(true);
        field.set(client, http);
        return http;
    }

    private static CpsVendorConfig config(String adzone) {
        return CpsVendorConfig.builder().appKey("test-key").appSecret("test-secret")
                .apiBaseUrl("https://eco.taobao.com/router/rest").defaultAdzoneId(adzone).build();
    }

    private static Map<String, String> form(HttpRequest request) {
        var bytes = new ByteArrayOutputStream();
        request.bodyPublisher().orElseThrow().subscribe(new Flow.Subscriber<ByteBuffer>() {
            public void onSubscribe(Flow.Subscription subscription) { subscription.request(Long.MAX_VALUE); }
            public void onNext(ByteBuffer data) { byte[] buffer = new byte[data.remaining()]; data.get(buffer); bytes.writeBytes(buffer); }
            public void onError(Throwable throwable) { throw new AssertionError(throwable); }
            public void onComplete() { }
        });
        Map<String, String> result = new LinkedHashMap<>();
        for (String pair : bytes.toString(StandardCharsets.UTF_8).split("&")) {
            String[] parts = pair.split("=", 2);
            result.put(URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
                    URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
        }
        return result;
    }
}
