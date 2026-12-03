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

    @Test
    @DisplayName("有关键词叠加天猫/类目筛选时必须保留关键词走 supersearch，不得丢词劫持到 column")
    void keywordSearchWithFiltersShouldStayOnSuperSearch() throws Exception {
        final String[] capturedPath = new String[1];
        final Map<String, Object>[] capturedParams = new Map[1];
        HdkTaobaoVendorClient client = new HdkTaobaoVendorClient() {
            @Override
            protected com.fasterxml.jackson.databind.JsonNode executeRequest(
                    String path, Map<String, Object> params, CpsVendorConfig config) {
                capturedPath[0] = path;
                capturedParams[0] = params;
                try {
                    return OBJECT_MAPPER.readTree("""
                            {"code": 1, "min_id": 2, "data": [{"itemid": "9988", "itemtitle": "天猫防晒霜"}]}
                            """);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        CpsVendorConfig config = CpsVendorConfig.builder().appKey("test-key").build();
        CpsGoodsSearchRequest req = new CpsGoodsSearchRequest();
        req.setKeyword("防晒霜");
        req.setTmallOnly(true);
        req.setCategoryId("4");
        req.setHasCoupon(1);
        req.setPageNo(1);
        req.setPageSize(20);

        CpsGoodsSearchResult result = client.searchGoods(req, config);

        assertEquals("/supersearch", capturedPath[0]);
        assertEquals("防晒霜", capturedParams[0].get("keyword"));
        assertEquals(1, capturedParams[0].get("is_tmall"));
        assertEquals(4, capturedParams[0].get("cid"));
        assertEquals(1, capturedParams[0].get("is_coupon"));
        assertEquals(1, result.getList().size());

        // 无关键词时才路由到 /column 精选频道
        CpsGoodsSearchRequest browseReq = new CpsGoodsSearchRequest();
        browseReq.setCategoryId("4");
        browseReq.setTmallOnly(true);
        browseReq.setPageNo(1);
        browseReq.setPageSize(20);
        client.searchGoods(browseReq, config);
        assertEquals("/column", capturedPath[0]);
        assertEquals("B", capturedParams[0].get("shoptype"));
    }

    @Test
    @DisplayName("fetchCategories - 完整解析好单库超级分类 general_classify 多级结构、图标与去重，且 getSelectionMeta 不再冗余调用 /column")
    void fetchCategories_parsesGeneralClassifyTreeAndAvoidsRedundantColumnCall() throws Exception {
        java.util.List<String> calledPaths = new java.util.ArrayList<>();
        HdkTaobaoVendorClient client = new HdkTaobaoVendorClient() {
            @Override
            protected com.fasterxml.jackson.databind.JsonNode executeRequest(
                    String path, Map<String, Object> params, CpsVendorConfig config) {
                calledPaths.add(path);
                try {
                    if ("/super_classify".equals(path)) {
                        return OBJECT_MAPPER.readTree("""
                                {
                                  "code": 1,
                                  "general_classify": [
                                    {
                                      "cid": 1,
                                      "main_name": "女装",
                                      "data": [
                                        {
                                          "next_name": "裙装",
                                          "info": [
                                            {"son_name": "连衣裙", "imgurl": "https://img.hdk.com/dress.jpg"},
                                            {"son_name": "半身裙", "imgurl": "https://img.hdk.com/skirt.jpg"},
                                            {"son_name": "连衣裙", "imgurl": "https://img.hdk.com/dup.jpg"}
                                          ]
                                        }
                                      ]
                                    }
                                  ]
                                }
                                """);
                    }
                    return OBJECT_MAPPER.readTree("{\"code\": 1, \"data\": [{\"keyword\": \"连衣裙\"}]}");
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
        CpsVendorConfig config = CpsVendorConfig.builder().appKey("test-key").build();

        var meta = client.getSelectionMeta(config);

        assertFalse(calledPaths.contains("/column"));
        assertEquals(2, meta.getCategories().size());
        assertEquals("0", meta.getCategories().get(0).getValue());
        assertEquals("全部", meta.getCategories().get(0).getLabel());

        var women = meta.getCategories().get(1);
        assertEquals("1", women.getValue());
        assertEquals("女装", women.getLabel());
        assertEquals("https://img.hdk.com/dress.jpg", women.getImageUrl());
        assertEquals(1, women.getLevel());
        assertEquals("cid", women.getQueryType());
        assertEquals(2, women.getChildren().size());
        assertEquals("连衣裙", women.getChildren().get(0).getValue());
        assertEquals("裙装", women.getChildren().get(0).getGroupName());
        assertEquals("keyword", women.getChildren().get(0).getQueryType());
    }

    @Test
    @DisplayName("parseSearchResponse & subCategoryId - 修复 fqcat 12~17 类目名映射且选子分类词时路由至 supersearch")
    void fqcatMappingFixedAndSubCategoryRoutesToSuperSearch() throws Exception {
        final String[] capturedPath = new String[1];
        final Map<String, Object>[] capturedParams = new Map[1];
        HdkTaobaoVendorClient client = new HdkTaobaoVendorClient() {
            @Override
            protected com.fasterxml.jackson.databind.JsonNode executeRequest(
                    String path, Map<String, Object> params, CpsVendorConfig config) {
                capturedPath[0] = path;
                capturedParams[0] = params;
                try {
                    return OBJECT_MAPPER.readTree("""
                            {
                              "code": 1,
                              "min_id": 2,
                              "data": [
                                {"itemid": "12", "itemtitle": "耳机", "fqcat": "12"},
                                {"itemid": "13", "itemtitle": "电饭煲", "fqcat": "13"},
                                {"itemid": "15", "itemtitle": "车载支架", "fqcat": "15"},
                                {"itemid": "17", "itemtitle": "猫粮", "fqcat": "17"}
                              ]
                            }
                            """);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };

        CpsGoodsSearchRequest subCatReq = new CpsGoodsSearchRequest();
        subCatReq.setCategoryId("1");
        subCatReq.setSubCategoryId("连衣裙");
        subCatReq.setPageNo(1);
        subCatReq.setPageSize(20);

        CpsGoodsSearchResult result = client.searchGoods(subCatReq, CpsVendorConfig.builder().appKey("k").build());

        assertEquals("/supersearch", capturedPath[0]);
        assertEquals("连衣裙", capturedParams[0].get("keyword"));
        assertEquals(1, capturedParams[0].get("cid"));
        assertEquals("数码", result.getList().get(0).getCategoryName());
        assertEquals("家电", result.getList().get(1).getCategoryName());
        assertEquals("车品", result.getList().get(2).getCategoryName());
        assertEquals("宠物", result.getList().get(3).getCategoryName());
    }
}
