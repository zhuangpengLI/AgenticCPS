package com.qiji.cps.module.cps.client.dataoke;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkRequest;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkResult;
import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DtkTaobaoVendorClientTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Test
    @DisplayName("generatePromotionLink - 高效转链优先使用 couponClickUrl 作为长链并计算预估佣金与长口令兜底")
    void generatePromotionLink_prefersCouponClickUrlAndComputesCommissionAmount() throws Exception {
        TestDtkTaobaoVendorClient client = new TestDtkTaobaoVendorClient(OBJECT_MAPPER.readTree("""
                {
                  "code": 0,
                  "data": {
                    "couponClickUrl": "https://uland.taobao.com/coupon/edetail?e=coupon-140",
                    "itemUrl": "https://s.click.taobao.com/t?e=item-no-coupon",
                    "shortUrl": "https://s.click.taobao.com/tUyLjOh",
                    "tpwd": "",
                    "longTpwd": "1復制( CZ3457 cMI06hNaNX3)打开tao寳抢购/",
                    "couponInfo": "满280元减140元",
                    "maxCommissionRate": "4.50",
                    "actualPrice": 142
                  }
                }
                """));
        CpsPromotionLinkRequest request = new CpsPromotionLinkRequest();
        request.setGoodsId("K2grz5S3toVj65gQMTmVOFJtW-5n4WgaoHWdmBeR0mUZ");
        request.setAdzoneId("mm_44480323_46012675_116291900443");

        CpsPromotionLinkResult result = client.generatePromotionLink(request, CpsVendorConfig.builder().build());

        assertNotNull(result);
        assertEquals("/tb-service/get-privilege-link", client.requestedPath);
        assertEquals("https://s.click.taobao.com/tUyLjOh", result.getShortUrl());
        assertEquals("https://uland.taobao.com/coupon/edetail?e=coupon-140", result.getLongUrl());
        assertEquals("1復制( CZ3457 cMI06hNaNX3)打开tao寳抢购/", result.getTpwd());
        assertEquals("满280元减140元", result.getCouponInfo());
        assertEquals(new BigDecimal("142"), result.getActualPrice());
        assertEquals(new BigDecimal("4.50"), result.getCommissionRate());
        assertEquals(new BigDecimal("6.39"), result.getCommissionAmount());
    }

    @Test
    @DisplayName("generatePromotionLink - 无优惠券时回退使用 itemUrl 作为长链")
    void generatePromotionLink_fallsBackToItemUrlWhenNoCouponClickUrl() throws Exception {
        TestDtkTaobaoVendorClient client = new TestDtkTaobaoVendorClient(OBJECT_MAPPER.readTree("""
                {
                  "code": 0,
                  "data": {
                    "couponClickUrl": "",
                    "itemUrl": "https://s.click.taobao.com/t?e=item-only",
                    "shortUrl": "https://s.click.taobao.com/short-only",
                    "tpwd": "￥abc123￥"
                  }
                }
                """));
        CpsPromotionLinkRequest request = new CpsPromotionLinkRequest();
        request.setGoodsId("goods-no-coupon");

        CpsPromotionLinkResult result = client.generatePromotionLink(request, CpsVendorConfig.builder().build());

        assertNotNull(result);
        assertEquals("https://s.click.taobao.com/t?e=item-only", result.getLongUrl());
        assertEquals("￥abc123￥", result.getTpwd());
    }

    @Test
    @DisplayName("testConnection - 使用大淘客超级分类正确路径")
    void testConnection_usesCategorySuperCategoryPath() throws Exception {
        TestDtkTaobaoVendorClient client = new TestDtkTaobaoVendorClient(
                OBJECT_MAPPER.readTree("{\"code\":0,\"data\":[]}"));

        boolean success = client.testConnection(CpsVendorConfig.builder().build());

        assertTrue(success);
        assertEquals("/category/get-super-category", client.requestedPath);
        assertEquals("v1.1.0", client.requestedParams.get("version"));
    }

    @Test
    @DisplayName("getSelectionMeta - 使用大淘客超级分类正确路径")
    void getSelectionMeta_usesCategorySuperCategoryPath() throws Exception {
        TestDtkTaobaoVendorClient client = new TestDtkTaobaoVendorClient(
                OBJECT_MAPPER.readTree("{\"code\":0,\"data\":[]}"));

        client.getSelectionMeta(CpsVendorConfig.builder().build());

        assertEquals("/category/get-super-category", client.requestedPath);
        assertEquals("v1.1.0", client.requestedParams.get("version"));
    }

    private static class TestDtkTaobaoVendorClient extends DtkTaobaoVendorClient {

        private final JsonNode response;
        private String requestedPath;
        private Map<String, Object> requestedParams;

        TestDtkTaobaoVendorClient(JsonNode response) {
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
