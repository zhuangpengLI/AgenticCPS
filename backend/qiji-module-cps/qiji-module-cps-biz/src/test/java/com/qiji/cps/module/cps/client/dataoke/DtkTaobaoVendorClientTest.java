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

    @Test
    @DisplayName("searchGoods - dataoke_super 模式走超级搜索接口并标明来源")
    void searchGoods_superSearchModeUsesListSuperGoodsPath() throws Exception {
        TestDtkTaobaoVendorClient client = new TestDtkTaobaoVendorClient(OBJECT_MAPPER.readTree("""
                {
                  "code": 0,
                  "data": {
                    "totalCount": 52,
                    "list": [
                      {
                        "goodsId": "super-1001",
                        "title": "超级搜索洗衣液",
                        "actualPrice": 29.9,
                        "commissionRate": 18.5
                      }
                    ]
                  }
                }
                """));
        var req = new com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest();
        req.setKeyword("洗衣液");
        req.setSearchMode("dataoke_super");
        req.setTmallOnly(true);
        req.setHasCoupon(1);
        req.setSortType(1);
        req.setPageNo(1);
        req.setPageSize(20);

        var result = client.searchGoods(req, CpsVendorConfig.builder().build());

        assertEquals("/goods/list-super-goods", client.requestedPath);
        assertEquals("v1.3.0", client.requestedParams.get("version"));
        assertEquals(0, client.requestedParams.get("type"));
        assertEquals("洗衣液", client.requestedParams.get("keyWords"));
        assertEquals(1, client.requestedParams.get("tmall"));
        assertEquals("total_sales_des", client.requestedParams.get("sort"));
        assertEquals(1, result.getList().size());
        assertEquals("大淘客超级搜索", result.getList().get(0).getSource());
        assertTrue(client.getSearchCapabilityProfile().isSupportsSuperSearch());
    }

    @Test
    @DisplayName("fetchCategories - 完整解析大淘客超级分类一级图标、二级 subcategories 与全部首项")
    void fetchCategories_parsesTwoLevelTreeWithIconsAndAllOption() throws Exception {
        TestDtkTaobaoVendorClient client = new TestDtkTaobaoVendorClient(OBJECT_MAPPER.readTree("""
                {
                  "code": 0,
                  "data": [
                    {
                      "cid": 4,
                      "cname": "居家日用",
                      "cpic": "https://img.dtk.com/c4.png",
                      "subcategories": [
                        {
                          "subcid": 401,
                          "scname": "纸品湿巾",
                          "scpic": "https://img.dtk.com/s401.png"
                        },
                        {
                          "subcid": 402,
                          "scname": "收纳整理",
                          "scpic": "https://img.dtk.com/s402.png"
                        }
                      ]
                    }
                  ]
                }
                """));

        var categories = client.fetchCategories(CpsVendorConfig.builder().build());

        assertEquals("/category/get-super-category", client.requestedPath);
        assertEquals("v1.1.0", client.requestedParams.get("version"));
        assertEquals(2, categories.size());
        assertEquals("0", categories.get(0).getValue());
        assertEquals("全部", categories.get(0).getLabel());

        var home = categories.get(1);
        assertEquals("4", home.getValue());
        assertEquals("居家日用", home.getLabel());
        assertEquals("https://img.dtk.com/c4.png", home.getImageUrl());
        assertEquals(1, home.getLevel());
        assertEquals("cid", home.getQueryType());
        assertNotNull(home.getChildren());
        assertEquals(2, home.getChildren().size());
        assertEquals("401", home.getChildren().get(0).getValue());
        assertEquals("纸品湿巾", home.getChildren().get(0).getLabel());
        assertEquals("https://img.dtk.com/s401.png", home.getChildren().get(0).getImageUrl());
        assertEquals("4", home.getChildren().get(0).getParentId());
        assertEquals(2, home.getChildren().get(0).getLevel());
        assertEquals("subcid", home.getChildren().get(0).getQueryType());
    }

    @Test
    @DisplayName("buildSearchParams - 大淘客搜索同时透传一级 cids 与正整数二级 subcid")
    void buildSearchParams_passesCidsAndSubcid() {
        DtkTaobaoVendorClient client = new DtkTaobaoVendorClient();
        var req = new com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest();
        req.setKeyword("抽纸");
        req.setCategoryId("4");
        req.setSubCategoryId("401");
        req.setPageNo(1);
        req.setPageSize(20);

        Map<String, Object> params = client.buildSearchParams(req, CpsVendorConfig.builder().build());

        assertEquals("4", params.get("cids"));
        assertEquals(401, params.get("subcid"));
    }

    @Test
    @DisplayName("searchGoods - 大淘客搜索接口支持无关键词按类目筛选，并解析 totalNum 与 pageId")
    void searchGoods_supportsEmptyKeywordAndParsesTotalNumAndPageId() throws Exception {
        TestDtkTaobaoVendorClient client = new TestDtkTaobaoVendorClient(OBJECT_MAPPER.readTree("""
                {
                  "code": 0,
                  "msg": "请求成功",
                  "data": {
                    "totalNum": 587,
                    "pageId": "8ff77f0f38ac7a3c",
                    "list": [
                      {
                        "goodsId": "612345678901",
                        "title": "赣南脐橙鲜果5斤装",
                        "actualPrice": 15.9,
                        "originalPrice": 25.9,
                        "couponPrice": 10,
                        "commissionRate": 20,
                        "monthSales": 3200
                      }
                    ]
                  }
                }
                """));
        var req = new com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest();
        req.setCategoryId("6");
        req.setPageNo(1);
        req.setPageSize(20);

        var result = client.searchGoods(req, CpsVendorConfig.builder().build());

        assertEquals("/goods/get-dtk-search-goods", client.requestedPath);
        assertEquals("v2.1.2", client.requestedParams.get("version"));
        assertEquals("6", client.requestedParams.get("cids"));
        assertEquals("1", client.requestedParams.get("pageId"));
        assertEquals(20, client.requestedParams.get("pageSize"));
        org.junit.jupiter.api.Assertions.assertFalse(client.requestedParams.containsKey("keyWords"));
        assertEquals(587L, result.getTotal());
        assertEquals("8ff77f0f38ac7a3c", result.getNextPageId());
        assertEquals(1, result.getList().size());
        assertEquals("612345678901", result.getList().get(0).getGoodsId());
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
