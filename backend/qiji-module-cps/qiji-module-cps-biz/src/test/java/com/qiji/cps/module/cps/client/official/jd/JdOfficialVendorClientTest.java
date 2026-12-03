package com.qiji.cps.module.cps.client.official.jd;

import com.jd.open.api.sdk.JdClient;
import com.jd.open.api.sdk.request.JdRequest;
import com.jd.open.api.sdk.response.AbstractResponse;
import com.qiji.cps.module.cps.client.CpsCouponInfoVendorClient;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkRequest;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkResult;
import com.qiji.cps.module.cps.client.dto.CpsOrderQueryRequest;
import com.qiji.cps.module.cps.client.dto.CpsThirdPartyActivityRequest;
import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdOfficialVendorClientTest {

    @Test
    void orderPermissionRejectionPreservesItsBusinessCodeAndRequestIdWithoutRawResponse() throws Exception {
        var response = new com.fasterxml.jackson.databind.ObjectMapper().readTree("""
                {"code":"0","requestId":"o_actual_permission_request","queryResult":{
                  "code":1002006,"message":"授权key无权限或错误"},"accessToken":"never-log-this-token"}
                """);
        JdOfficialVendorClient vendor = new JdOfficialVendorClient() {
            @Override protected com.fasterxml.jackson.databind.JsonNode executeRequest(String path, Map<String, Object> params,
                                                                                       CpsVendorConfig config) {
                return response;
            }
        };
        CpsOrderQueryRequest request = new CpsOrderQueryRequest();
        request.setQueryType(4);
        var exception = org.junit.jupiter.api.Assertions.assertThrows(com.qiji.cps.module.cps.client.CpsVendorException.class,
                () -> vendor.queryOrderPage(request, config(Map.of())));
        assertEquals("UPSTREAM_REJECTED", exception.getCode());
        assertEquals("1002006", exception.getUpstreamCode());
        assertEquals("jd", exception.getPlatformCode());
        assertEquals("official", exception.getVendorCode());
        assertEquals(com.qiji.cps.module.cps.client.CpsVendorCapability.ORDER_QUERY, exception.getCapability());
        assertTrue(exception.getUpstreamMessage().contains("授权key无权限或错误"));
        assertTrue(exception.getMessage().contains("o_actual_permission_request"));
        org.junit.jupiter.api.Assertions.assertFalse(exception.getMessage().contains("never-log-this-token"));
        var listException = org.junit.jupiter.api.Assertions.assertThrows(com.qiji.cps.module.cps.client.CpsVendorException.class,
                () -> vendor.queryOrders(request, config(Map.of())));
        assertEquals("1002006", listException.getUpstreamCode());
    }

    @Test
    void orderRejectionRedactsEchoedSecretsAndPersonalInformation() throws Exception {
        var response = new com.fasterxml.jackson.databind.ObjectMapper().readTree("""
                {"code":"0","requestId":"o_actual_redaction_request","queryResult":{"code":1002006,
                  "message":"授权key无权限或错误 authKey=secret-order-key accessToken=echoed-token mobile=13800138000"}}
                """);
        JdOfficialVendorClient vendor = new JdOfficialVendorClient() {
            @Override protected com.fasterxml.jackson.databind.JsonNode executeRequest(String path, Map<String, Object> params,
                                                                                       CpsVendorConfig config) {
                return response;
            }
        };
        CpsOrderQueryRequest request = new CpsOrderQueryRequest();
        request.setQueryType(4);
        var exception = org.junit.jupiter.api.Assertions.assertThrows(com.qiji.cps.module.cps.client.CpsVendorException.class,
                () -> vendor.queryOrderPage(request, config(Map.of("authKey", "secret-order-key"))));
        assertEquals("1002006", exception.getUpstreamCode());
        assertTrue(exception.getMessage().contains("授权key无权限或错误"));
        assertTrue(exception.getMessage().contains("o_actual_redaction_request"));
        org.junit.jupiter.api.Assertions.assertFalse(exception.getMessage().contains("secret-order-key"));
        org.junit.jupiter.api.Assertions.assertFalse(exception.getMessage().contains("echoed-token"));
        org.junit.jupiter.api.Assertions.assertFalse(exception.getMessage().contains("13800138000"));
    }

    @Test
    void paidOrderUsesEstimateAndCompletedOrderKeepsZeroActualFee() throws Exception {
        JdOfficialVendorClient vendor = new JdOfficialVendorClient();
        var rows = vendor.parseOrderQueryResponse(new com.fasterxml.jackson.databind.ObjectMapper().readTree("""
                {"queryResult":{"code":200,"data":[
                  {"orderId":"1","skuId":"sku-1","validCode":16,"estimateFee":"9.90","actualFee":"0.00","estimateCosPrice":"99.00","actualCosPrice":"0.00"},
                  {"orderId":"2","skuId":"sku-2","validCode":17,"estimateFee":"9.90","actualFee":"0.00","estimateCosPrice":"99.00","actualCosPrice":"0.00"}
                ]}}
                """));
        assertEquals(new java.math.BigDecimal("9.90"), rows.get(0).getCommissionAmount());
        assertEquals(new java.math.BigDecimal("99.00"), rows.get(0).getFinalPrice());
        assertEquals(new java.math.BigDecimal("0.00"), rows.get(1).getCommissionAmount());
    }

    @Test
    void mapsUnifiedUpdateTimeAndNeverUsesCursorAsAuthorizationKey() {
        JdOfficialVendorClient vendor = new JdOfficialVendorClient();
        CpsOrderQueryRequest request = new CpsOrderQueryRequest();
        request.setQueryType(4);
        request.setPositionIndex("cursor-is-not-an-auth-key");
        Map<String, Object> params = vendor.buildOrderQueryParams(request,
                config(Map.of("jdOrderQueryMode", "tool", "authKey", "approved-key")));
        assertEquals(3, params.get("type"));
        assertEquals("approved-key", params.get("key"));
        request.setQueryType(2);
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> vendor.buildOrderQueryParams(request, config(Map.of())));
        request.setQueryType(3);
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> vendor.buildOrderQueryParams(request, config(Map.of())));
    }

    @Test
    void selfOrdersOmitToolAuthorizationFromSdkRequestDespiteLegacyCredentials() throws Exception {
        CapturingClient client = new CapturingClient();
        TestJdOfficialVendorClient vendor = new TestJdOfficialVendorClient(client);
        CpsOrderQueryRequest request = new CpsOrderQueryRequest();
        request.setQueryType(4);
        for (Map<String, String> extra : List.of(Map.of("authKey", "legacy-tool-key"),
                Map.of("jdOrderQueryMode", "self", "authKey", "legacy-tool-key"),
                Map.of("jdOrderQueryMode", " ", "authKey", "legacy-tool-key"))) {
            CpsVendorConfig configuration = CpsVendorConfig.builder()
                    .appKey("app-key").appSecret("app-secret").authToken("oauth-access-token")
                    .extraConfig(extra).build();

            Map<String, Object> params = vendor.buildOrderQueryParams(request, configuration);
            assertFalse(params.containsKey("key"));
            vendor.queryOrderPage(request, configuration);

            var sdkRequest = assertInstanceOf(
                    com.jd.open.api.sdk.request.kplunion.UnionOpenOrderRowQueryRequest.class, client.lastRequest);
            assertNull(sdkRequest.getOrderReq().getKey());
            assertFalse(sdkRequest.getAppJsonParams().contains("legacy-tool-key"));
            assertFalse(sdkRequest.getAppJsonParams().contains("oauth-access-token"));
            assertEquals("oauth-access-token", configuration.getAuthToken());
        }
    }

    @Test
    void explicitToolOrderModePassesOnlyItsDedicatedAuthorizationKeyToSdk() {
        CapturingClient client = new CapturingClient();
        TestJdOfficialVendorClient vendor = new TestJdOfficialVendorClient(client);
        CpsOrderQueryRequest request = new CpsOrderQueryRequest();
        request.setQueryType(4);
        CpsVendorConfig configuration = CpsVendorConfig.builder()
                .appKey("app-key").appSecret("app-secret").authToken("oauth-is-not-order-key")
                .extraConfig(Map.of("jdOrderQueryMode", "tool", "authKey", "approved-tool-key")).build();

        vendor.queryOrderPage(request, configuration);

        var sdkRequest = assertInstanceOf(
                com.jd.open.api.sdk.request.kplunion.UnionOpenOrderRowQueryRequest.class, client.lastRequest);
        assertEquals("approved-tool-key", sdkRequest.getOrderReq().getKey());
        assertEquals(3, sdkRequest.getOrderReq().getType());
    }

    @Test
    void toolOrderModeRequiresDedicatedKeyAndNeverFallsBackToOauthToken() {
        CapturingClient client = new CapturingClient();
        TestJdOfficialVendorClient vendor = new TestJdOfficialVendorClient(client);
        CpsOrderQueryRequest request = new CpsOrderQueryRequest();
        request.setQueryType(4);
        for (String key : List.of("", " ")) {
            CpsVendorConfig configuration = CpsVendorConfig.builder()
                    .appKey("app-key").appSecret("app-secret").authToken("oauth-is-not-order-key")
                    .extraConfig(Map.of("jdOrderQueryMode", "tool", "authKey", key)).build();

            CpsVendorException error = assertThrows(CpsVendorException.class,
                    () -> vendor.queryOrderPage(request, configuration));

            assertTrue(error.getMessage().contains("authKey"));
            assertFalse(error.getMessage().contains("oauth-is-not-order-key"));
        }
        assertTrue(client.methods().isEmpty());
    }

    @Test
    void unknownOrderModeFailsBeforeCallingUpstream() {
        CapturingClient client = new CapturingClient();
        TestJdOfficialVendorClient vendor = new TestJdOfficialVendorClient(client);
        CpsOrderQueryRequest request = new CpsOrderQueryRequest();
        request.setQueryType(4);

        CpsVendorException error = assertThrows(CpsVendorException.class,
                () -> vendor.queryOrderPage(request, config(Map.of("jdOrderQueryMode", "invalid-mode-secret"))));

        assertTrue(error.getMessage().contains("jdOrderQueryMode"));
        assertFalse(error.getMessage().contains("invalid-mode-secret"));
        assertTrue(client.methods().isEmpty());
    }

    @Test
    void orderConfigurationAdvertisesModeAndMasksTheToolKey() {
        var schema = new JdOfficialVendorClient().getConfigSchema();

        assertTrue(schema.getFields().stream().anyMatch(field -> "jdOrderQueryMode".equals(field.getName())
                && !field.isRequired()));
        assertEquals("***", schema.maskedSummary(config(Map.of("authKey", "sensitive-key"))).get("authKey"));
    }

    @Test
    void partialReturnMustNotBecomeAFullRefundAndKeepsRowIdentity() throws Exception {
        JdOfficialVendorClient vendor = new JdOfficialVendorClient();
        var response = new com.fasterxml.jackson.databind.ObjectMapper().readTree("""
                {"queryResult":{"code":200,"hasMore":false,"data":[
                 {"id":"row-1","orderId":"order-1","skuId":"sku-1","skuNum":2,"skuReturnNum":1,
                  "validCode":17,"actualFee":3.5,"modifyTime":"2026-11-25 11:00:00"},
                 {"orderId":"order-1","skuId":"sku-2","skuNum":1,"skuReturnNum":1,"validCode":17}
                ]}}
                """);
        var rows = vendor.parseOrderQueryResponse(response);
        assertEquals("order-1:sku-1", rows.get(0).getPlatformOrderId());
        assertEquals("order-1:sku-2", rows.get(1).getPlatformOrderId());
        assertEquals(0, rows.get(0).getRefundTag());
        assertEquals(1, rows.get(1).getRefundTag());
        assertEquals("2026-11-25 11:00:00", rows.get(0).getPlatformUpdateTime());
        assertEquals(true, rows.get(0).getExtraFields().get("refundReviewRequired"));
    }

    @Test
    void routesGoodsModesToTheOfficialSdkEndpoints() {
        CapturingClient client = new CapturingClient();
        TestJdOfficialVendorClient vendor = new TestJdOfficialVendorClient(client);

        CpsGoodsSearchRequest keyword = request(null);
        vendor.searchGoods(keyword, config(Map.of()));
        assertEquals("jd.union.open.goods.query", client.lastMethod());

        CpsGoodsSearchRequest jingfen = request("jingfen");
        vendor.searchGoods(jingfen, config(Map.of("jdEliteId", "1")));
        assertEquals("jd.union.open.goods.jingfen.query", client.lastMethod());

        CpsGoodsSearchRequest recommend = request("recommend");
        recommend.setKeyword("100012043978");
        vendor.searchGoods(recommend, config(Map.of("jdRecommendSceneId", "1")));
        assertEquals("jd.union.open.goods.recommend.query", client.lastMethod());
    }

    @Test
    void routesPromotionModesWithoutLosingAttributionParameters() {
        CapturingClient client = new CapturingClient();
        TestJdOfficialVendorClient vendor = new TestJdOfficialVendorClient(client);
        CpsPromotionLinkRequest request = new CpsPromotionLinkRequest();
        request.setGoodsId("100012043978");
        request.setAdzoneId("1001_2002_3003");
        request.setExternalId("member-42");

        vendor.generatePromotionLink(request, config(Map.of("promotionMode", "common")));
        assertEquals("jd.union.open.promotion.common.get", client.lastMethod());

        vendor.generatePromotionLink(request, config(Map.of("promotionMode", "social")));
        assertEquals("jd.union.open.promotion.bysubunionid.get", client.lastMethod());

        vendor.generatePromotionLink(request, config(Map.of("promotionMode", "tool", "unionId", "88")));
        assertEquals("jd.union.open.promotion.byunionid.get", client.lastMethod());
    }

    @Test
    void exposesCouponQueryThroughTheExistingToolboxContract() {
        CapturingClient client = new CapturingClient();
        TestJdOfficialVendorClient vendor = new TestJdOfficialVendorClient(client);

        vendor.queryCouponInfo("https://coupon.m.jd.com/coupons/show.action?key=test", config(Map.of()));

        assertInstanceOf(CpsCouponInfoVendorClient.class, vendor);
        assertEquals("jd.union.open.coupon.query", client.lastMethod());
        assertTrue(vendor.getCapabilities().stream().anyMatch(capability -> "coupon_query".equals(capability.getCode())));
    }

    @Test
    void routesRemotePositionPidAndChannelManagementThroughTheOfficialSdk() {
        CapturingClient client = new CapturingClient();
        TestJdOfficialVendorClient vendor = new TestJdOfficialVendorClient(client);
        CpsVendorConfig config = config(Map.of("unionId", "88"));

        vendor.createPositions(new JdOfficialManagementClient.CreatePositionCommand(
                88L, null, 1, 1, 1001L, List.of("系统推广位")), config);
        assertEquals("jd.union.open.position.create", client.lastMethod());

        vendor.queryPositions(new JdOfficialManagementClient.QueryPositionCommand(
                88L, null, 1, 1, 20), config);
        assertEquals("jd.union.open.position.query", client.lastMethod());

        vendor.getPid(new JdOfficialManagementClient.PidCommand(
                88L, null, 1, "系统推广位", "AgenticCPS"), config);
        assertEquals("jd.union.open.user.pid.get", client.lastMethod());

        vendor.createChannelRelation(new JdOfficialManagementClient.ChannelRelationCommand(
                "invite-code", "member-42", "AgenticCPS"), config);
        assertEquals("jd.union.open.channel.relation.get", client.lastMethod());
    }

    @Test
    void queriesBonusOrdersWhenTheVendorConfigEnablesThem() {
        CapturingClient client = new CapturingClient();
        TestJdOfficialVendorClient vendor = new TestJdOfficialVendorClient(client);
        CpsOrderQueryRequest request = new CpsOrderQueryRequest();
        request.setPageNo(1);
        request.setPageSize(20);
        request.setQueryType(1);
        request.setStartTime("2026-08-14 00:00:00");
        request.setEndTime("2026-08-14 01:00:00");

        vendor.queryOrderPage(request, config(Map.of("includeBonusOrders", "true")));

        assertEquals(List.of("jd.union.open.order.row.query", "jd.union.open.order.bonus.query"),
                client.methods());
    }

    @Test
    void testConnection_shouldPassOnSuccessOrQuotaLimit() {
        CapturingClient client = new CapturingClient();
        TestJdOfficialVendorClient vendor = new TestJdOfficialVendorClient(client);

        // Success code 0
        assertTrue(vendor.testConnection(config(Map.of())));
        assertEquals("jd.union.open.goods.query", client.lastMethod());

        // Quota limit code 2000 (sign and network verified)
        client.nextCode = "2000";
        assertTrue(vendor.testConnection(config(Map.of())));

        // Missing credentials
        org.junit.jupiter.api.Assertions.assertFalse(vendor.testConnection(CpsVendorConfig.builder().build()));
    }

    @Test
    void routesJdMarketingAndEffectApisThroughTheOfficialSdk() {
        CapturingClient client = new CapturingClient();
        TestJdOfficialVendorClient vendor = new TestJdOfficialVendorClient(client);
        CpsVendorConfig config = config(Map.of());

        vendor.createGiftCoupon(Map.of("skuMaterialId", "100012043978"), config);
        vendor.stopGiftCoupon(Map.of("giftCouponKey", "gift-key"), config);
        vendor.queryGiftCouponEffect(Map.of("giftCouponKey", "gift-key"), config);
        vendor.queryRedPacketEffect(Map.of("pageIndex", 1), config);
        vendor.queryPromotionEffect(Map.of("itemId", "100012043978"), config);

        assertEquals(List.of(
                        "jd.union.open.coupon.gift.get",
                        "jd.union.open.coupon.gift.stop",
                        "jd.union.open.statistics.giftcoupon.query",
                        "jd.union.open.statistics.redpacket.query",
                        "jd.union.open.statistics.promotion.query"),
                client.methods());
    }

    @Test
    void routesActivityQueryToTheOfficialSdkEndpoint() {
        CapturingClient client = new CapturingClient();
        TestJdOfficialVendorClient vendor = new TestJdOfficialVendorClient(client);

        CpsThirdPartyActivityRequest request = CpsThirdPartyActivityRequest.builder()
                .pageNo(1)
                .pageSize(20)
                .build();
        vendor.fetchActivities(request, config(Map.of()));
        assertTrue(client.methods.contains("jd.union.open.activity.query"));
        assertTrue(vendor.getCapabilities().stream().anyMatch(capability -> "activity_pull".equals(capability.getCode())));
    }

    @Test
    void rejectsPromotionLinkWithUpstreamCodeAndMessageWhenJdRejectsSiteId() {
        CapturingClient client = new CapturingClient();
        com.jd.open.api.sdk.response.kplunion.UnionOpenPromotionCommonGetResponse response =
                new com.jd.open.api.sdk.response.kplunion.UnionOpenPromotionCommonGetResponse();
        response.setCode("0");
        com.jd.open.api.sdk.domain.kplunion.promotioncommon.PromotionService.response.get.GetResult getResult =
                new com.jd.open.api.sdk.domain.kplunion.promotioncommon.PromotionService.response.get.GetResult();
        getResult.setCode(2001701);
        getResult.setMessage("不支持siteId存在此地址形式推广,只支持网站/APP");
        response.setGetResult(getResult);
        client.nextResponse = response;

        TestJdOfficialVendorClient vendor = new TestJdOfficialVendorClient(client);

        CpsPromotionLinkRequest request = new CpsPromotionLinkRequest();
        request.setItemLink("https://shop.m.jd.com/?shopId=1000376745");
        request.setAdzoneId("2018437167_4100531328_3107726628");

        CpsPromotionLinkResult result = vendor.generatePromotionLink(request, config(Map.of()));
        org.junit.jupiter.api.Assertions.assertNotNull(result);
        org.junit.jupiter.api.Assertions.assertNull(result.getShortUrl());
        assertEquals("2001701", result.getExtraFields().get("upstreamCode"));
        assertEquals("不支持siteId存在此地址形式推广,只支持网站/APP", result.getExtraFields().get("upstreamMessage"));

        CpsPromotionLinkRequest propagateRequest = new CpsPromotionLinkRequest();
        propagateRequest.setItemLink("https://shop.m.jd.com/?shopId=1000376745");
        propagateRequest.setAdzoneId("2018437167_4100531328_3107726628");
        propagateRequest.setPropagateVendorError(true);
        client.nextResponse = response;

        com.qiji.cps.module.cps.client.CpsVendorException ex = org.junit.jupiter.api.Assertions.assertThrows(
                com.qiji.cps.module.cps.client.CpsVendorException.class,
                () -> vendor.generatePromotionLink(propagateRequest, config(Map.of()))
        );
        assertEquals("2001701", ex.getUpstreamCode());
        assertEquals("不支持siteId存在此地址形式推广,只支持网站/APP", ex.getUpstreamMessage());
        assertTrue(ex.getMessage().contains("不支持siteId存在此地址形式推广,只支持网站/APP"));
    }

    @Test
    void searchGoods_shouldReportQuotaLimitReasonWhenJdReturnsCode2000() {
        CapturingClient client = new CapturingClient();
        com.jd.open.api.sdk.response.kplunion.UnionOpenGoodsQueryResponse response =
                new com.jd.open.api.sdk.response.kplunion.UnionOpenGoodsQueryResponse();
        response.setCode("2000");
        response.setZhDesc("已达接口调用上限，请0点后再试");
        client.nextResponse = response;

        TestJdOfficialVendorClient vendor = new TestJdOfficialVendorClient(client);
        var result = vendor.searchGoods(request(null), config(Map.of()));

        assertTrue(result.getList().isEmpty());
        assertEquals("[2000] 已达接口调用上限，请0点后再试", result.getFallbackReason());
    }

    @Test
    void searchGoods_jingfenShouldReportUpstreamFailureReason() {
        CapturingClient client = new CapturingClient();
        com.jd.open.api.sdk.response.kplunion.UnionOpenGoodsJingfenQueryResponse response =
                new com.jd.open.api.sdk.response.kplunion.UnionOpenGoodsJingfenQueryResponse();
        response.setCode("2000");
        response.setZhDesc("已达接口调用上限，请0点后再试");
        client.nextResponse = response;

        TestJdOfficialVendorClient vendor = new TestJdOfficialVendorClient(client);
        var result = vendor.searchGoods(request("jingfen"), config(Map.of("jdEliteId", "1")));

        assertTrue(result.getList().isEmpty());
        assertEquals("[2000] 已达接口调用上限，请0点后再试", result.getFallbackReason());
    }

    @Test
    void fetchCategories_callsOfficialCategoryGoodsGetAndReturnsLevelOneTree() {
        CapturingClient client = new CapturingClient();
        com.jd.open.api.sdk.response.kplunion.UnionOpenCategoryGoodsGetResponse response =
                new com.jd.open.api.sdk.response.kplunion.UnionOpenCategoryGoodsGetResponse();
        response.setCode("0");
        com.jd.open.api.sdk.domain.kplunion.CategoryService.response.get.GetResult getResult =
                new com.jd.open.api.sdk.domain.kplunion.CategoryService.response.get.GetResult();
        getResult.setCode(200);
        com.jd.open.api.sdk.domain.kplunion.CategoryService.response.get.CategoryResp cat =
                new com.jd.open.api.sdk.domain.kplunion.CategoryService.response.get.CategoryResp();
        cat.setId(670);
        cat.setName("电脑、办公");
        cat.setGrade(0);
        cat.setParentId(0);
        getResult.setData(new com.jd.open.api.sdk.domain.kplunion.CategoryService.response.get.CategoryResp[]{cat});
        response.setGetResult(getResult);
        client.nextResponse = response;

        TestJdOfficialVendorClient vendor = new TestJdOfficialVendorClient(client);
        var categories = vendor.fetchCategories(config(Map.of()));

        assertTrue(client.methods.contains("jd.union.open.category.goods.get"));
        assertTrue(vendor.getSearchCapabilityProfile().isSupportsCategoriesApi());
        assertTrue(vendor.getSearchCapabilityProfile().getSupportedFilterKeys().contains("categoryId"));
        assertEquals(2, categories.size());
        assertEquals("0", categories.get(0).getValue());
        assertEquals("670", categories.get(1).getValue());
        assertEquals("电脑、办公", categories.get(1).getLabel());
        assertEquals("cid", categories.get(1).getQueryType());
    }

    @Test
    void buildSearchParams_passesNumericCid1AndCid2ToJdGoodsQuery() {
        TestJdOfficialVendorClient vendor = new TestJdOfficialVendorClient(new CapturingClient());
        CpsGoodsSearchRequest req = new CpsGoodsSearchRequest();
        req.setKeyword("笔记本");
        req.setCategoryId("670");
        req.setSubCategoryId("671");
        req.setPageNo(1);
        req.setPageSize(20);

        Map<String, Object> params = vendor.buildSearchParams(req, config(Map.of()));
        assertEquals(670L, params.get("cid1"));
        assertEquals(671L, params.get("cid2"));
        assertEquals("笔记本", params.get("keyword"));

        // 非数字预设类目名兼容回退为 keyword
        CpsGoodsSearchRequest presetReq = new CpsGoodsSearchRequest();
        presetReq.setCategoryId("食品饮料");
        presetReq.setPageNo(1);
        presetReq.setPageSize(20);
        Map<String, Object> presetParams = vendor.buildSearchParams(presetReq, config(Map.of()));
        assertEquals("食品饮料", presetParams.get("keyword"));
        org.junit.jupiter.api.Assertions.assertNull(presetParams.get("cid1"));
    }

    private CpsGoodsSearchRequest request(String mode) {
        CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
        request.setSearchMode(mode);
        request.setKeyword("手机");
        request.setPageNo(1);
        request.setPageSize(10);
        return request;
    }

    private CpsVendorConfig config(Map<String, String> extraConfig) {
        return CpsVendorConfig.builder()
                .appKey("app-key")
                .appSecret("app-secret")
                .defaultAdzoneId("1001_2002_3003")
                .extraConfig(extraConfig)
                .build();
    }

    private static final class TestJdOfficialVendorClient extends JdOfficialVendorClient {
        private final JdClient client;

        private TestJdOfficialVendorClient(JdClient client) {
            this.client = client;
        }

        @Override
        protected JdClient createClient(CpsVendorConfig config) {
            return client;
        }
    }

    private static final class CapturingClient implements JdClient {
        private final List<String> methods = new ArrayList<>();
        private JdRequest<?> lastRequest;
        private String nextCode = "0";
        private Object nextResponse = null;

        @Override
        @SuppressWarnings("unchecked")
        public <T extends AbstractResponse> T execute(JdRequest<T> request) throws Exception {
            methods.add(request.getApiMethod());
            lastRequest = request;
            if (nextResponse != null) {
                T res = (T) nextResponse;
                nextResponse = null;
                return res;
            }
            T response = request.getResponseClass().getDeclaredConstructor().newInstance();
            response.setCode(nextCode != null ? nextCode : "0");
            nextCode = "0";
            return response;
        }

        @Override
        public <T extends AbstractResponse> String executeToString(JdRequest<T> request) {
            methods.add(request.getApiMethod());
            return "{}";
        }

        private String lastMethod() {
            return methods.get(methods.size() - 1);
        }

        private List<String> methods() {
            return List.copyOf(methods);
        }
    }
}
