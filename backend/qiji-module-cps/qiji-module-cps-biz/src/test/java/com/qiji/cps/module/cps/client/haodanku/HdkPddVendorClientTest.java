package com.qiji.cps.module.cps.client.haodanku;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qiji.cps.module.cps.client.dto.CpsGoodsItem;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSearchResult;
import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HdkPddVendorClientTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Test
    @DisplayName("拼多多搜索应映射好单库 v2 字段并保留元价格")
    void searchResponseShouldMapHdkV2FieldsAndYuanPrices() throws Exception {
        HdkPddVendorClient client = new HdkPddVendorClient();
        CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
        request.setPageNo(3);
        request.setPageSize(10);

        assertEquals("/pdd_goods_search", client.getSearchApiPath());
        assertEquals("/pdd_goods_search", client.getTestConnectionApiPath());
        assertEquals("https://v2.api.haodanku.com", client.resolveApiBaseUrl(CpsVendorConfig.builder()
                .apiBaseUrl("http://v2.api.haodanku.com")
                .build()));
        CpsVendorConfig v3Config = CpsVendorConfig.builder()
                .apiBaseUrl("https://v3.api.haodanku.com")
                .build();
        assertEquals("https://v2.api.haodanku.com",
                client.resolveApiBaseUrl(client.getSearchApiPath(), v3Config));
        assertEquals("https://v3.api.haodanku.com",
                client.resolveApiBaseUrl(client.getOrderQueryApiPath(), CpsVendorConfig.builder()
                        .apiBaseUrl("https://v2.api.haodanku.com")
                        .build()));
        assertEquals("https://v2.api.haodanku.com", client.getPromotionLinkBaseUrl(v3Config));

        CpsGoodsSearchResult result = client.parseSearchResponse(OBJECT_MAPPER.readTree("""
                {
                  "code": 200,
                  "min_id": 4,
                  "data": [{
                    "goods_sign": "pdd-sign-1",
                    "goodsname": "拼多多测试商品",
                    "itemprice": "29.90",
                    "itemendprice": "19.80",
                    "itempic": "https://img.example/pdd.jpg",
                    "itemsale": "1234",
                    "shopname": "拼多多测试店铺",
                    "promotion_rate": "12.50",
                    "commission": "2.48",
                    "couponmoney": "10.10"
                  }]
                }
                """), request);

        CpsGoodsItem goods = result.getList().get(0);
        assertEquals("pdd-sign-1", goods.getGoodsId());
        assertEquals("pdd-sign-1", goods.getGoodsSign());
        assertEquals("拼多多测试商品", goods.getTitle());
        assertEquals("https://img.example/pdd.jpg", goods.getMainPic());
        assertEquals(new BigDecimal("29.90"), goods.getOriginalPrice());
        assertEquals(new BigDecimal("19.80"), goods.getActualPrice());
        assertEquals(new BigDecimal("10.10"), goods.getCouponPrice());
        assertEquals(new BigDecimal("12.50"), goods.getCommissionRate());
        assertEquals(new BigDecimal("2.48"), goods.getCommissionAmount());
        assertEquals(1234L, goods.getMonthSales());
        assertEquals("拼多多测试店铺", goods.getShopName());
        assertEquals("haodanku", goods.getVendorCode());
        assertEquals(1L, result.getTotal());
        assertEquals("4", result.getNextPageId());
        assertEquals(3, result.getPageNo());
        assertEquals(10, result.getPageSize());
    }

    @Test
    @DisplayName("拼多多搜索有显式总数时应优先使用并为缺失分页参数兜底")
    void searchResponseShouldPreferTotalAndFallbackRequestPagination() throws Exception {
        HdkPddVendorClient client = new HdkPddVendorClient();
        CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
        request.setPageNo(null);
        request.setPageSize(null);

        Map<String, Object> params = client.buildSearchParams(request, CpsVendorConfig.builder().build());

        CpsGoodsSearchResult result = client.parseSearchResponse(OBJECT_MAPPER.readTree("""
                {"code":200,"total":88,"data":[]}
                """), request);

        assertEquals(1, params.get("min_id"));
        assertEquals(20, params.get("limit"));
        assertEquals(88L, result.getTotal());
        assertEquals(1, result.getPageNo());
        assertEquals(20, result.getPageSize());
    }

    @Test
    @DisplayName("拼多多搜索请求 5 条时应向好单库请求 10 条并裁剪结果")
    void searchShouldNormalizeUpstreamLimitAndTrimResults() throws Exception {
        HdkPddVendorClient client = new HdkPddVendorClient();
        CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
        request.setPageNo(1);
        request.setPageSize(5);

        Map<String, Object> params = client.buildSearchParams(request, CpsVendorConfig.builder().build());
        CpsGoodsSearchResult result = client.parseSearchResponse(OBJECT_MAPPER.readTree("""
                {
                  "code": 200,
                  "total": 10,
                  "data": [
                    {"goods_sign":"pdd-sign-1","goodsname":"商品1"},
                    {"goods_sign":"pdd-sign-2","goodsname":"商品2"},
                    {"goods_sign":"pdd-sign-3","goodsname":"商品3"},
                    {"goods_sign":"pdd-sign-4","goodsname":"商品4"},
                    {"goods_sign":"pdd-sign-5","goodsname":"商品5"},
                    {"goods_sign":"pdd-sign-6","goodsname":"商品6"},
                    {"goods_sign":"pdd-sign-7","goodsname":"商品7"},
                    {"goods_sign":"pdd-sign-8","goodsname":"商品8"},
                    {"goods_sign":"pdd-sign-9","goodsname":"商品9"},
                    {"goods_sign":"pdd-sign-10","goodsname":"商品10"}
                  ]
                }
                """), request);

        assertEquals(10, params.get("limit"));
        assertEquals(5, result.getList().size());
        assertEquals("pdd-sign-5", result.getList().get(4).getGoodsSign());
        assertEquals(10L, result.getTotal());
        assertEquals(5, result.getPageSize());
    }

    @Test
    @DisplayName("好单库拼多多订单解析应解包 custom_parameters JSON 中的 uid 令牌")
    void pddOrderResponseShouldUnwrapCustomParametersJsonUid() throws Exception {
        HdkPddVendorClient pddClient = new HdkPddVendorClient();
        var orders = pddClient.parseOrderQueryResponse(OBJECT_MAPPER.readTree("""
                {"code":200,"data":[{
                  "trade_id":"PDD-JSON-1",
                  "goods_sign":"PDD-SIGN-1",
                  "item_title":"测试拼多多商品",
                  "order_status":2,
                  "create_time":"2026-07-06 18:02:08",
                  "custom_parameters":"{\\"uid\\":\\"c123456789abcd\\"}"
                }]}
                """));

        assertEquals(1, orders.size());
        assertEquals("c123456789abcd", orders.get(0).getExternalId());
        assertEquals("haodanku", orders.get(0).getVendorCode());
    }

    @Test
    @DisplayName("好单库拼多多返回空列表且 min_id=0 时应直接终止分页避免死循环")
    void emptyOrderPageWithZeroMinIdShouldTerminateWithoutCursorLoop() {
        HdkPddVendorClient pddClient = new HdkPddVendorClient() {
            @Override
            protected com.fasterxml.jackson.databind.JsonNode executeRequest(
                    String path, Map<String, Object> params, CpsVendorConfig config) {
                try {
                    return OBJECT_MAPPER.readTree("""
                            {"code":0,"msg":"暂无数据","min_id":"0","data":[]}
                            """);
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }
        };
        com.qiji.cps.module.cps.client.dto.CpsOrderQueryRequest req =
                new com.qiji.cps.module.cps.client.dto.CpsOrderQueryRequest();
        req.setPageNo(1);
        req.setPageSize(50);
        req.setQueryType(4);
        req.setStartTime("2026-11-27 07:00:00");
        req.setEndTime("2026-11-27 08:00:00");

        var page = pddClient.queryOrderPage(req, CpsVendorConfig.builder()
                .apiBaseUrl("https://v3.api.haodanku.com")
                .appKey("hdk-key")
                .build());

        org.junit.jupiter.api.Assertions.assertFalse(page.isHasMore());
        assertEquals(0, page.getItems().size());
        assertEquals(com.qiji.cps.module.cps.client.dto.CpsOrderPaginationMode.PAGE, page.getPaginationMode());
    }
}
