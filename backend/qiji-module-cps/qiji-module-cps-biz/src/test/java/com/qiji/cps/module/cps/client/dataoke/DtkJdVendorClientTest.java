package com.qiji.cps.module.cps.client.dataoke;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qiji.cps.module.cps.client.dto.CpsOrderDTO;
import com.qiji.cps.module.cps.client.dto.CpsOrderQueryRequest;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkRequest;
import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DtkJdVendorClientTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Test
    @DisplayName("testConnection uses the official Dataoke JD goods search path")
    void testConnection_usesOfficialJdGoodsSearchPath() throws Exception {
        TestDtkJdVendorClient client = new TestDtkJdVendorClient(
                OBJECT_MAPPER.readTree("{\"code\":0,\"data\":[]}"));

        boolean success = client.testConnection(CpsVendorConfig.builder().build());

        assertTrue(success);
        assertEquals("/dels/jd/goods/search", client.requestedPath);
        assertEquals("v1.0.0", client.requestedParams.get("version"));
        assertEquals(1, client.requestedParams.get("pageNo"));
        assertEquals(1, client.requestedParams.get("pageSize"));
    }

    @Test
    @DisplayName("大淘客京东转链和拉单应分离 unionId 与 authKey 并双向透传 subUnionId")
    void promotionLinkAndOrderQuery_supportSeparatedCredentialsAndSubUnionIdAttribution() throws Exception {
        TestDtkJdVendorClient client = new TestDtkJdVendorClient(OBJECT_MAPPER.readTree("""
                {
                  "code": 0,
                  "data": [{
                    "orderId": "90001",
                    "skuId": "10086",
                    "skuName": "测试京东商品",
                    "actualPrice": "99.00",
                    "commissionShare": "5.00",
                    "commission": "4.95",
                    "validCode": 17,
                    "payMonth": "20260120",
                    "orderTime": "2026-01-01 10:00:00",
                    "finishTime": "2026-01-05 12:00:00",
                    "positionId": "3107726628",
                    "subUnionId": "c123456789abcd"
                  }]
                }
                """));
        CpsVendorConfig config = CpsVendorConfig.builder()
                .authToken("legacy-token")
                .defaultAdzoneId("2018437167_4100531328_3107726628")
                .extraConfig(Map.of("unionId", "2018437167", "authKey", "jd-order-auth-key"))
                .build();

        CpsPromotionLinkRequest linkReq = new CpsPromotionLinkRequest();
        linkReq.setGoodsId("10086");
        linkReq.setExternalId("c123456789abcd");
        Map<String, Object> linkParams = client.buildPromotionLinkParams(linkReq, config);

        assertEquals("2018437167", linkParams.get("unionId"));
        assertEquals("3107726628", linkParams.get("positionId"));
        assertEquals("c123456789abcd", linkParams.get("subUnionId"));

        CpsOrderQueryRequest orderReq = new CpsOrderQueryRequest();
        orderReq.setStartTime("2026-01-01 00:00:00");
        orderReq.setEndTime("2026-01-01 01:00:00");
        orderReq.setPageNo(1);
        List<CpsOrderDTO> orders = client.queryOrders(orderReq, config);

        assertEquals("jd-order-auth-key", client.requestedParams.get("key"));
        assertEquals(1, client.requestedParams.get("type"));
        assertEquals(1, orders.size());
        assertEquals("90001:10086", orders.get(0).getPlatformOrderId());
        assertEquals("c123456789abcd", orders.get(0).getExternalId());
        assertEquals("3107726628", orders.get(0).getAdzoneId());
    }

    @Test
    @DisplayName("大淘客京东应按 queryType 映射时间类型 type 且转链 subUnionId 优先使用 externalId")
    void orderQueryMapsQueryTypeToTypeAndPromotionPrefersExternalId() {
        TestDtkJdVendorClient client = new TestDtkJdVendorClient(
                OBJECT_MAPPER.createObjectNode().put("code", 0).set("data", OBJECT_MAPPER.createArrayNode()));
        CpsVendorConfig config = CpsVendorConfig.builder()
                .extraConfig(Map.of("unionId", "2018437167", "authKey", "jd-order-auth-key"))
                .build();

        CpsPromotionLinkRequest linkReq = new CpsPromotionLinkRequest();
        linkReq.setGoodsId("10086");
        linkReq.setChannelId("legacy-channel");
        linkReq.setExternalId("c123456789abcd");
        Map<String, Object> linkParams = client.buildPromotionLinkParams(linkReq, config);
        assertEquals("c123456789abcd", linkParams.get("subUnionId"));

        CpsOrderQueryRequest updateReq = new CpsOrderQueryRequest();
        updateReq.setQueryType(4);
        updateReq.setPositionIndex("CURSOR-SHOULD-NOT-BE-TYPE");
        updateReq.setPageNo(2);
        client.queryOrders(updateReq, config);
        assertEquals(3, client.requestedParams.get("type"));
    }

    private static class TestDtkJdVendorClient extends DtkJdVendorClient {

        private final JsonNode response;
        private String requestedPath;
        private Map<String, Object> requestedParams;

        TestDtkJdVendorClient(JsonNode response) {
            this.response = response;
        }

        @Override
        protected JsonNode executeRequest(String path, Map<String, Object> params, CpsVendorConfig config) {
            this.requestedPath = path;
            this.requestedParams = params;
            return response;
        }
    }
}
