package com.qiji.cps.module.cps.client.haodanku;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSearchResult;
import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class HdkTaobaoVendorClientTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Test
    @DisplayName("淘宝搜索和类目分页应优先使用 pageId 作为 min_id 并解析返回的 nextPageId")
    void searchAndColumnShouldUsePageIdCursorAndParseNextPageId() throws Exception {
        HdkTaobaoVendorClient client = new HdkTaobaoVendorClient();
        CpsVendorConfig config = CpsVendorConfig.builder().appKey("test-key").build();

        CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
        request.setKeyword("今日精选");
        request.setCategoryId("10");
        request.setPageNo(2);
        request.setPageId("21");
        request.setPageSize(20);

        Map<String, Object> searchParams = client.buildSearchParams(request, config);
        Map<String, Object> columnParams = client.buildColumnSearchParams(request);
        assertEquals("21", searchParams.get("min_id"));
        assertEquals("21", columnParams.get("min_id"));

        CpsGoodsSearchResult result = client.parseSearchResponse(OBJECT_MAPPER.readTree("""
                {
                  "code": 1,
                  "min_id": 41,
                  "data": [
                    {
                      "itemid": "50002803",
                      "itemtitle": "高压锅测试商品",
                      "itemprice": "199.00",
                      "itemendprice": "159.00",
                      "itemsale": "520",
                      "tkrates": "15.00",
                      "tkmoney": "23.85"
                    }
                  ]
                }
                """), request);

        assertEquals(1, result.getList().size());
        assertEquals("50002803", result.getList().get(0).getGoodsId());
        assertEquals("41", result.getNextPageId());
        assertEquals(2, result.getPageNo());
        assertEquals(20, result.getPageSize());
    }

    @Test
    @DisplayName("未传 pageId 时应回退使用 pageNo 作为 min_id")
    void searchShouldFallbackToPageNoWhenPageIdBlank() {
        HdkTaobaoVendorClient client = new HdkTaobaoVendorClient();
        CpsVendorConfig config = CpsVendorConfig.builder().appKey("test-key").build();

        CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
        request.setKeyword("今日精选");
        request.setPageNo(3);
        request.setPageSize(20);

        assertEquals(3, client.buildSearchParams(request, config).get("min_id"));
        assertEquals(3, client.buildColumnSearchParams(request).get("min_id"));
    }

    @Test
    @DisplayName("淘宝搜索和栏目列表的 back 参数应规范化到好单库合法档位并按请求条数裁剪结果")
    void searchAndColumnShouldNormalizeBackSizeAndTrimResults() throws Exception {
        HdkTaobaoVendorClient client = new HdkTaobaoVendorClient();
        CpsVendorConfig config = CpsVendorConfig.builder().appKey("test-key").build();

        CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
        request.setKeyword("美食");
        request.setPageNo(1);
        request.setPageSize(6);

        assertEquals(10, client.buildSearchParams(request, config).get("back"));
        assertEquals(10, client.buildColumnSearchParams(request).get("back"));

        CpsGoodsSearchResult result = client.parseSearchResponse(OBJECT_MAPPER.readTree("""
                {
                  "code": 1,
                  "min_id": 2,
                  "data": [
                    {"itemid": "1", "itemtitle": "商品1"},
                    {"itemid": "2", "itemtitle": "商品2"},
                    {"itemid": "3", "itemtitle": "商品3"},
                    {"itemid": "4", "itemtitle": "商品4"},
                    {"itemid": "5", "itemtitle": "商品5"},
                    {"itemid": "6", "itemtitle": "商品6"},
                    {"itemid": "7", "itemtitle": "商品7"},
                    {"itemid": "8", "itemtitle": "商品8"}
                  ]
                }
                """), request);

        assertEquals(6, result.getList().size());
        assertEquals("6", result.getList().get(5).getGoodsId());
        assertEquals(6, result.getPageSize());
        assertEquals(1, result.getPageNo());
    }

    @Test
    @DisplayName("纯大类筛选不应强行传递 type=1（今日上新），应拉取该类目全量栏目商品")
    void categoryBrowseWithoutChannelShouldNotForceTodayNewType() {
        HdkTaobaoVendorClient client = new HdkTaobaoVendorClient();

        CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
        request.setKeyword("今日精选");
        request.setCategoryId("4");
        request.setPageNo(1);
        request.setPageSize(20);

        Map<String, Object> params = client.buildColumnSearchParams(request);
        assertEquals(4, params.get("cid"));
        assertFalse(params.containsKey("type"));
        assertNull(params.get("type"));

        CpsGoodsSearchRequest labelRequest = new CpsGoodsSearchRequest();
        labelRequest.setCategoryId("美妆");
        labelRequest.setPageNo(1);
        labelRequest.setPageSize(20);

        Map<String, Object> labelParams = client.buildColumnSearchParams(labelRequest);
        assertEquals(4, labelParams.get("cid"));
        assertFalse(labelParams.containsKey("type"));
    }

    @Test
    @DisplayName("显式指定频道或品牌筛选时仍应映射对应的好单库 type")
    void explicitChannelOrBrandFilterShouldMapColumnType() {
        HdkTaobaoVendorClient client = new HdkTaobaoVendorClient();

        CpsGoodsSearchRequest hotRequest = new CpsGoodsSearchRequest();
        hotRequest.setCategoryId("4");
        hotRequest.setChannelCode("hot");
        assertEquals(1, client.buildColumnSearchParams(hotRequest).get("type"));

        CpsGoodsSearchRequest brandOnlyRequest = new CpsGoodsSearchRequest();
        brandOnlyRequest.setCategoryId("4");
        brandOnlyRequest.setBrandOnly(true);
        assertEquals(8, client.buildColumnSearchParams(brandOnlyRequest).get("type"));

        CpsGoodsSearchRequest unknownChannelRequest = new CpsGoodsSearchRequest();
        unknownChannelRequest.setCategoryId("4");
        unknownChannelRequest.setChannelCode("unknown_channel");
        assertFalse(client.buildColumnSearchParams(unknownChannelRequest).containsKey("type"));
    }
}
