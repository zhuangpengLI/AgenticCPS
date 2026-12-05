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
import java.util.List;
import java.time.LocalDateTime;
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
    void syncsOfficialVenueUsingOpaqueMaterialIdAndInclusiveEndDate() throws Exception {
        var http = mockHttp("""
                {"tbk_activity_info_get_response":{"data":{"page_name":"双十二会场",
                "click_url":"//s.click.taobao.com/venue","page_start_time":"2026-12-01",
                "page_end_time":"2026-12-12"}}}
                """);
        var result = client.fetchActivities(CpsThirdPartyActivityRequest.builder()
                .activityMaterialIds(List.of("aB-venue", "aB-venue"))
                .pageNo(1).pageSize(20).build(), config("mm_11_22_123"));
        assertEquals(1L, result.getTotal());
        var item = result.getList().get(0);
        assertEquals("taobao:official:aB-venue", item.getExternalActivityId());
        assertEquals("aB-venue", item.getPromotionActivityId());
        assertEquals("双十二会场", item.getActivityName());
        assertEquals("https://s.click.taobao.com/venue", item.getJumpUrl());
        assertEquals(LocalDateTime.of(2026, 12, 12, 23, 59, 59), item.getEndTime());
        assertNull(item.getMainPic()); // material_oss_url is a download, not a banner.
        var captor = org.mockito.ArgumentCaptor.forClass(HttpRequest.class);
        verify(http).send(captor.capture(), any());
        var params = form(captor.getValue());
        assertEquals("taobao.tbk.activity.info.get", params.get("method"));
        assertEquals("aB-venue", params.get("activity_material_id"));
        assertEquals("123", params.get("adzone_id"));
        assertEquals(TaobaoTopSigner.sign(params, "test-secret"), params.get("sign"));
        assertEquals(false, item.getExtraFields().get("supportsPromotionLink"));
    }

    @Test
    void missingVenueIdsAndMalformedActivityNeverCountAsEmptySuccess() throws Exception {
        var error = assertThrows(CpsVendorException.class, () -> client.fetchActivities(
                CpsThirdPartyActivityRequest.builder().build(), config("123")));
        assertTrue(error.getMessage().contains("会场"));
        mockHttp("{\"tbk_activity_info_get_response\":{\"data\":{}}}");
        assertThrows(CpsVendorException.class, () -> client.fetchActivities(
                CpsThirdPartyActivityRequest.builder().activityMaterialIds(List.of("bad")).build(), config("123")));
    }

    @Test
    void activityPermissionFailureUsesActivityCapabilityAndSanitizedMessage() throws Exception {
        mockHttp("{\"error_response\":{\"code\":11,\"sub_msg\":\"test-secret\"}}");
        var error = assertThrows(CpsVendorException.class, () -> client.fetchActivities(
                CpsThirdPartyActivityRequest.builder().activityMaterialIds(List.of("venue")).build(), config("123")));
        assertEquals(CpsVendorCapability.ACTIVITY_PULL, error.getCapability());
        assertTrue(error.getMessage().contains("活动"));
        assertFalse(error.getMessage().contains("test-secret"));
    }

    @Test
    void skipsInvalidVenueAndContinuesRemainingVenuesInBatch() throws Exception {
        HttpClient http = mockHttpSequence(List.of(
                "{\"tbk_activity_info_get_response\":{\"data\":{}}}",
                """
                {"tbk_activity_info_get_response":{"data":{"page_name":"双十二会场",
                "click_url":"//s.click.taobao.com/venue","page_start_time":"2026-12-01",
                "page_end_time":"2026-12-12"}}}
                """,
                "{\"error_response\":{\"code\":15,\"sub_code\":\"50001\",\"sub_msg\":\"test-secret expired\"}}"
        ));
        var result = client.fetchActivities(CpsThirdPartyActivityRequest.builder()
                .activityMaterialIds(List.of("bad-venue", "good-venue", "rejected-venue"))
                .pageNo(1).pageSize(20).continueOnItemFailure(true).build(), config("mm_11_22_123"));
        assertEquals(3L, result.getTotal());
        assertEquals(1, result.getList().size());
        assertEquals("good-venue", result.getList().get(0).getPromotionActivityId());
        assertNotNull(result.getExtraFields());
        assertEquals(2, result.getExtraFields().get("skippedCount"));
        @SuppressWarnings("unchecked")
        List<String> warnings = (List<String>) result.getExtraFields().get("warnings");
        assertNotNull(warnings);
        assertFalse(warnings.isEmpty());
        assertTrue(warnings.get(0).contains("2"));
        assertFalse(warnings.get(0).contains("test-secret"));
        verify(http, times(3)).send(any(HttpRequest.class), any());
    }

    @Test
    void returnsSkippedSummaryWhenAllVenuesFailAndContinueOnItemFailureEnabled() throws Exception {
        mockHttpSequence(List.of(
                "{\"tbk_activity_info_get_response\":{\"data\":{}}}",
                "{\"error_response\":{\"code\":15,\"sub_code\":\"50001\",\"sub_msg\":\"invalid\"}}"
        ));
        var result = client.fetchActivities(CpsThirdPartyActivityRequest.builder()
                .activityMaterialIds(List.of("bad-1", "bad-2"))
                .pageNo(1).pageSize(20).continueOnItemFailure(true).build(), config("123"));
        assertEquals(2L, result.getTotal());
        assertTrue(result.getList().isEmpty());
        assertEquals(2, result.getExtraFields().get("skippedCount"));
        @SuppressWarnings("unchecked")
        List<String> warnings = (List<String>) result.getExtraFields().get("warnings");
        assertNotNull(warnings);
        assertFalse(warnings.isEmpty());
    }

    @Test
    void fatalPermissionFailureStillAbortsBatchImmediatelyEvenWhenContinueEnabled() throws Exception {
        HttpClient http = mockHttp("{\"error_response\":{\"code\":11,\"sub_msg\":\"test-secret\"}}");
        var error = assertThrows(CpsVendorException.class, () -> client.fetchActivities(
                CpsThirdPartyActivityRequest.builder()
                        .activityMaterialIds(List.of("venue-1", "venue-2"))
                        .continueOnItemFailure(true).build(), config("123")));
        assertEquals("11", error.getUpstreamCode());
        verify(http, times(1)).send(any(HttpRequest.class), any());
    }

    @Test
    void declaresOnlyImplementedCapabilitiesAndRequiresAdzone() {
        assertEquals(Set.of(CpsVendorCapability.GOODS_SEARCH, CpsVendorCapability.CONNECTION_TEST,
                        CpsVendorCapability.ACTIVITY_PULL),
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
    void categoryAdaptationMapsGenericCategoryIdsWithoutLeakingInvalidOfficialCat() {
        var allCategoryReq = new CpsGoodsSearchRequest();
        allCategoryReq.setKeyword("今日精选");
        allCategoryReq.setCategoryId("0");
        var allParams = client.buildSearchParams(allCategoryReq, config("123"));
        assertEquals("今日精选", allParams.get("q"));
        assertFalse(allParams.containsKey("cat"));

        var beautyDefaultReq = new CpsGoodsSearchRequest();
        beautyDefaultReq.setKeyword("今日精选");
        beautyDefaultReq.setCategoryId("4");
        var beautyDefaultParams = client.buildSearchParams(beautyDefaultReq, config("123"));
        assertEquals("美妆", beautyDefaultParams.get("q"));
        assertFalse(beautyDefaultParams.containsKey("cat"));

        var beautyBlankKeywordReq = new CpsGoodsSearchRequest();
        beautyBlankKeywordReq.setCategoryId("4");
        var beautyBlankParams = client.buildSearchParams(beautyBlankKeywordReq, config("123"));
        assertEquals("美妆", beautyBlankParams.get("q"));
        assertFalse(beautyBlankParams.containsKey("cat"));

        var beautyCustomKeywordReq = new CpsGoodsSearchRequest();
        beautyCustomKeywordReq.setKeyword("口红");
        beautyCustomKeywordReq.setCategoryId("4");
        var beautyCustomParams = client.buildSearchParams(beautyCustomKeywordReq, config("123"));
        assertEquals("口红", beautyCustomParams.get("q"));
        assertFalse(beautyCustomParams.containsKey("cat"));

        var labelCategoryReq = new CpsGoodsSearchRequest();
        labelCategoryReq.setKeyword("今日精选");
        labelCategoryReq.setCategoryId("居家日用");
        var labelParams = client.buildSearchParams(labelCategoryReq, config("123"));
        assertEquals("居家日用", labelParams.get("q"));
        assertFalse(labelParams.containsKey("cat"));

        var officialCatReq = new CpsGoodsSearchRequest();
        officialCatReq.setKeyword("精华");
        officialCatReq.setCategoryId("1801,50010788");
        var officialCatParams = client.buildSearchParams(officialCatReq, config("123"));
        assertEquals("精华", officialCatParams.get("q"));
        assertEquals("1801,50010788", officialCatParams.get("cat"));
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
    void ipWhitelistRejectionIsDistinguishedFromApiPermissionAndExtractsOnlySourceIp() throws Exception {
        mockHttp("""
                {"error_response":{"code":11,"msg":"Insufficient isv permissions",
                "sub_code":"isv.permission-ip-whitelist-limit",
                "sub_msg":"The appkey test-key is only allowed to call from its ip white list, but the source ip 223.74.98.44 is not included",
                "request_id":"15rihqv2o3tyd"}}
                """);
        var error = assertThrows(CpsVendorException.class,
                () -> client.searchGoods(new CpsGoodsSearchRequest(), config("123")));
        assertEquals("TOP_IP_WHITELIST_LIMIT", error.getUpstreamCode());
        assertTrue(error.getMessage().contains("白名单"));
        assertTrue(error.getMessage().contains("223.74.98.44"));
        assertFalse(error.getMessage().contains("缺少搜索接口权限"));
        assertFalse(error.getMessage().contains("test-key"));
        assertFalse(error.getMessage().contains("test-secret"));

        mockHttp("""
                {"error_response":{"code":11,"msg":"Insufficient isv permissions",
                "sub_code":"isv.permission-ip-whitelist-limit",
                "sub_msg":"The appkey test-key failed with test-secret"}}
                """);
        var noIpError = assertThrows(CpsVendorException.class, () -> client.testConnection(config("123")));
        assertEquals("TOP_IP_WHITELIST_LIMIT", noIpError.getUpstreamCode());
        assertTrue(noIpError.getMessage().contains("白名单"));
        assertFalse(noIpError.getMessage().contains("test-key"));
        assertFalse(noIpError.getMessage().contains("test-secret"));

        HttpClient http = mockHttp("""
                {"error_response":{"code":11,"msg":"Insufficient isv permissions",
                "sub_code":"isv.permission-ip-whitelist-limit",
                "sub_msg":"The appkey test-key is only allowed to call from its ip white list, but the source ip 223.74.98.44 is not included"}}
                """);
        var activityError = assertThrows(CpsVendorException.class, () -> client.fetchActivities(
                CpsThirdPartyActivityRequest.builder()
                        .activityMaterialIds(List.of("venue-1", "venue-2"))
                        .continueOnItemFailure(true).build(), config("123")));
        assertEquals(CpsVendorCapability.ACTIVITY_PULL, activityError.getCapability());
        assertEquals("TOP_IP_WHITELIST_LIMIT", activityError.getUpstreamCode());
        assertTrue(activityError.getMessage().contains("白名单"));
        assertTrue(activityError.getMessage().contains("223.74.98.44"));
        assertFalse(activityError.getMessage().contains("test-key"));
        verify(http, times(1)).send(any(HttpRequest.class), any());
    }

    @Test
    void apiPackagePermissionFailureRemainsCode11WithoutLeakingSubMsg() throws Exception {
        mockHttp("""
                {"error_response":{"code":11,"msg":"Insufficient isv permissions",
                "sub_code":"isv.permission-api-package-limit",
                "sub_msg":"test-secret package required"}}
                """);
        var error = assertThrows(CpsVendorException.class,
                () -> client.searchGoods(new CpsGoodsSearchRequest(), config("123")));
        assertEquals("11", error.getUpstreamCode());
        assertTrue(error.getMessage().contains("缺少搜索接口权限"));
        assertFalse(error.getMessage().contains("白名单"));
        assertFalse(error.getMessage().contains("test-secret"));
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
        return mockHttpSequence(List.of(json));
    }

    @SuppressWarnings("unchecked")
    private HttpClient mockHttpSequence(List<String> jsonBodies) throws Exception {
        HttpClient http = mock(HttpClient.class);
        List<HttpResponse<String>> responses = new java.util.ArrayList<>();
        for (String json : jsonBodies) {
            HttpResponse<String> response = mock(HttpResponse.class);
            when(response.statusCode()).thenReturn(200);
            when(response.body()).thenReturn(json);
            responses.add(response);
        }
        if (responses.size() == 1) {
            when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(responses.get(0));
        } else {
            HttpResponse<String>[] rest = responses.subList(1, responses.size()).toArray(new HttpResponse[0]);
            when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                    .thenReturn(responses.get(0), rest);
        }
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
