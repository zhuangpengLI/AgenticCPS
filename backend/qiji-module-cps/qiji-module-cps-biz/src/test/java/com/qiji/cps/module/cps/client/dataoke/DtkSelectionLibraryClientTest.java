package com.qiji.cps.module.cps.client.dataoke;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qiji.cps.module.cps.client.dto.CpsThirdPartyActivityRequest;
import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import com.qiji.cps.module.cps.controller.admin.selection.vo.CpsSelectionThemeSyncReqVO;
import com.qiji.cps.module.cps.service.selection.CpsSelectionRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DtkSelectionLibraryClientTest {

    private static class TestDtkSelectionLibraryClient extends DtkSelectionLibraryClient {

        private final JsonNode response;
        private String requestedUrlOrPath;
        private Map<String, Object> requestedParams;

        TestDtkSelectionLibraryClient(JsonNode response) {
            this.response = response;
        }

        @Override
        protected JsonNode executeRequest(String urlOrPath, Map<String, Object> params, CpsVendorConfig config) {
            this.requestedUrlOrPath = urlOrPath;
            this.requestedParams = params;
            return response;
        }
    }

    @Test
    @DisplayName("fetchThemes - 默认使用爆品清单接口并生成 爆品商品_二级主题名")
    void fetchThemes_usesScenePalletListAsSelectionThemes() throws Exception {
        JsonNode response = new ObjectMapper().readTree("""
                {
                  "code": 0,
                  "msg": "查询成功",
                  "data": [
                    {"id": 2, "name": "淘金币玩法"},
                    {"id": 3, "name": "红包签到"}
                  ]
                }
                """);
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(response);
        CpsSelectionThemeSyncReqVO syncReqVO = new CpsSelectionThemeSyncReqVO();

        var page = client.fetchThemes(syncReqVO,
                CpsThirdPartyActivityRequest.builder()
                        .platformCode("taobao")
                        .pageNo(1)
                        .pageSize(20)
                        .build(),
                CpsVendorConfig.builder().build());

        assertEquals("/open-api/scene-pallet", client.requestedUrlOrPath);
        assertEquals("v1.0.0", client.requestedParams.get("version"));
        assertEquals(2, page.getList().size());
        assertEquals("dtk:scene_pallet:2", page.getList().get(0).getExternalActivityId());
        assertEquals("爆品商品_淘金币玩法", page.getList().get(0).getActivityName());
        assertEquals("/open-api/goods/scene-pallet", page.getList().get(0).getExtraFields().get("goodsListUrl"));
        assertEquals(2L, ((Map<?, ?>) page.getList().get(0).getExtraFields().get("goodsListParams")).get("id"));
    }

    @Test
    @DisplayName("fetchThemeGoods - 按主题规则中的商品列表 URL 和可选参数拉商品")
    void fetchThemeGoods_usesRuleGoodsUrlAndParams() throws Exception {
        JsonNode response = new ObjectMapper().readTree("""
                {
                  "code": 0,
                  "data": {
                    "total": 1,
                    "list": [
                      {
                        "sign": "encrypted-goods-id",
                        "goodsLink": "https://uland.taobao.com/item/edetail?id=encrypted-goods-id",
                        "title": "沐浴露3瓶保湿补水家庭装",
                        "pic": "https://img.example/goods.jpg",
                        "originalPrice": 38.84,
                        "postRollPrice": 20.84,
                        "commission": 37.2,
                        "ticketPrice": 18,
                        "storeName": "澳宝化妆品旗舰店",
                        "sales": 8000
                      }
                    ]
                  }
                }
                """);
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(response);
        CpsSelectionRule rule = new CpsSelectionRule();
        rule.setVendorCode("dataoke");
        rule.setPlatforms(List.of("taobao"));
        rule.setVendorThemeSource("SCENE_PALLET");
        rule.setExternalThemeName("淘金币玩法");
        rule.setGoodsListUrl("/open-api/goods/scene-pallet");
        rule.setGoodsListParams(Map.of("version", "v1.0.0", "id", 2, "sortType", 4));

        var goodsList = client.fetchThemeGoods(rule, 20, CpsVendorConfig.builder().build());

        assertEquals("/open-api/goods/scene-pallet", client.requestedUrlOrPath);
        assertEquals(2, client.requestedParams.get("id"));
        assertEquals(4, client.requestedParams.get("sortType"));
        assertEquals(30, client.requestedParams.get("page_size"));
        assertEquals(1, goodsList.size());
        assertEquals("encrypted-goods-id", goodsList.get(0).getGoodsId());
        assertEquals("沐浴露3瓶保湿补水家庭装", goodsList.get(0).getTitle());
        assertEquals(new BigDecimal("20.84"), goodsList.get(0).getActualPrice());
        assertEquals(new BigDecimal("18"), goodsList.get(0).getCouponPrice());
        assertEquals("澳宝化妆品旗舰店", goodsList.get(0).getShopName());
    }

    @Test
    @DisplayName("fetchThemes - 采集群列表生成 采集群_群名 并配置 group-goods 参数")
    void fetchThemes_usesCollectGroupListAndGroupGoodsParams() throws Exception {
        JsonNode response = new ObjectMapper().readTree("""
                {
                  "code": 0,
                  "data": {
                    "list": [
                      {"id": 12, "name": "官方精推采集1群", "avgGoodsNum": "30-50个"}
                    ],
                    "total": 1
                  }
                }
                """);
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(response);
        CpsSelectionThemeSyncReqVO syncReqVO = new CpsSelectionThemeSyncReqVO();
        syncReqVO.setSourceCode("COLLECT_GROUP");

        var page = client.fetchThemes(syncReqVO,
                CpsThirdPartyActivityRequest.builder()
                        .platformCode("taobao")
                        .pageNo(1)
                        .pageSize(20)
                        .build(),
                CpsVendorConfig.builder().build());

        assertEquals("/api/collect-group", client.requestedUrlOrPath);
        assertEquals("采集群_官方精推采集1群", page.getList().get(0).getActivityName());
        assertEquals("dtk:collect_group:12", page.getList().get(0).getExternalActivityId());
        assertEquals("/api/group-goods", page.getList().get(0).getExtraFields().get("goodsListUrl"));
        assertEquals(12L, ((Map<?, ?>) page.getList().get(0).getExtraFields().get("goodsListParams")).get("group_id"));
    }

    @Test
    @DisplayName("fetchThemeGoods - 采集群商品列表使用 page/size 分页并规范 size")
    void fetchThemeGoods_usesGroupGoodsPaging() throws Exception {
        JsonNode response = new ObjectMapper().readTree("""
                {
                  "code": 0,
                  "data": {
                    "list": [
                      {"signId": "encrypted-sign", "productId": "product-1", "dTitle": "伊利纯牛奶", "couponPrice": "¥11.9"}
                    ]
                  }
                }
                """);
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(response);
        CpsSelectionRule rule = new CpsSelectionRule();
        rule.setVendorCode("dataoke");
        rule.setPlatforms(List.of("taobao"));
        rule.setVendorThemeSource("COLLECT_GROUP");
        rule.setExternalThemeName("官方精推采集1群");
        rule.setGoodsListUrl("/api/group-goods");
        rule.setGoodsListParams(Map.of("version", "v1.0.0", "group_id", 12, "sort", 0));

        var goodsList = client.fetchThemeGoods(rule, 30, CpsVendorConfig.builder().build());

        assertEquals("/api/group-goods", client.requestedUrlOrPath);
        assertEquals(12, client.requestedParams.get("group_id"));
        assertEquals(1, client.requestedParams.get("page"));
        assertEquals(50, client.requestedParams.get("size"));
        assertEquals(1, goodsList.size());
        assertEquals("product-1", goodsList.get(0).getGoodsId());
        assertEquals("伊利纯牛奶", goodsList.get(0).getTitle());
        assertEquals(new BigDecimal("11.9"), goodsList.get(0).getActualPrice());
    }

    @Test
    @DisplayName("fetchThemes - 热门活动生成 热门活动_活动名 并配置 activity-goods 参数")
    void fetchThemes_usesHotActivityListAndActivityGoodsParams() throws Exception {
        JsonNode response = new ObjectMapper().readTree("""
                {
                  "code": 0,
                  "data": [
                    {"activityId": 32549, "activityName": "双11定金预售", "goodsCount": 67}
                  ]
                }
                """);
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(response);
        CpsSelectionThemeSyncReqVO syncReqVO = new CpsSelectionThemeSyncReqVO();
        syncReqVO.setSourceCode("HOT_ACTIVITY");

        var page = client.fetchThemes(syncReqVO,
                CpsThirdPartyActivityRequest.builder()
                        .platformCode("taobao")
                        .pageNo(1)
                        .pageSize(20)
                        .build(),
                CpsVendorConfig.builder().build());

        assertEquals("/api/goods/activity/catalogue", client.requestedUrlOrPath);
        assertEquals("热门活动_双11定金预售", page.getList().get(0).getActivityName());
        assertEquals("dtk:hot_activity:32549", page.getList().get(0).getExternalActivityId());
        assertEquals("/api/goods/activity/goods-list", page.getList().get(0).getExtraFields().get("goodsListUrl"));
        assertEquals(32549L, ((Map<?, ?>) page.getList().get(0).getExtraFields().get("goodsListParams")).get("activityId"));
    }

    @Test
    @DisplayName("fetchThemeGoods - 活动商品列表使用 pageId/pageSize 分页")
    void fetchThemeGoods_usesActivityGoodsPaging() throws Exception {
        JsonNode response = new ObjectMapper().readTree("""
                {
                  "code": 0,
                  "data": {
                    "list": [
                      {"goodsId": "589284195570", "title": "夏季睡衣男冰丝短袖", "actualPrice": 28.5}
                    ]
                  }
                }
                """);
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(response);
        CpsSelectionRule rule = new CpsSelectionRule();
        rule.setVendorCode("dataoke");
        rule.setPlatforms(List.of("taobao"));
        rule.setVendorThemeSource("HOT_ACTIVITY");
        rule.setExternalThemeName("双11定金预售");
        rule.setGoodsListUrl("/api/goods/activity/goods-list");
        rule.setGoodsListParams(Map.of("version", "v1.0.0", "activityId", 32549));

        var goodsList = client.fetchThemeGoods(rule, 120, CpsVendorConfig.builder().build());

        assertEquals("/api/goods/activity/goods-list", client.requestedUrlOrPath);
        assertEquals(32549, client.requestedParams.get("activityId"));
        assertEquals(1, client.requestedParams.get("pageId"));
        assertEquals(100, client.requestedParams.get("pageSize"));
        assertEquals(1, goodsList.size());
        assertEquals("589284195570", goodsList.get(0).getGoodsId());
        assertEquals("夏季睡衣男冰丝短袖", goodsList.get(0).getTitle());
    }

    @Test
    @DisplayName("fetchThemes - 专辑列表生成 专辑_标题 并配置 album goods 参数")
    void fetchThemes_usesAlbumListAndAlbumGoodsParams() throws Exception {
        JsonNode response = new ObjectMapper().readTree("""
                {
                  "code": 0,
                  "data": {
                    "list": [
                      {"id": 48728, "title": "近2小时热卖单品", "goodsCount": 50}
                    ]
                  }
                }
                """);
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(response);
        CpsSelectionThemeSyncReqVO syncReqVO = new CpsSelectionThemeSyncReqVO();
        syncReqVO.setSourceCode("ALBUM");

        var page = client.fetchThemes(syncReqVO,
                CpsThirdPartyActivityRequest.builder()
                        .platformCode("taobao")
                        .pageNo(2)
                        .pageSize(50)
                        .build(),
                CpsVendorConfig.builder().build());

        assertEquals("/api/album/album-list", client.requestedUrlOrPath);
        assertEquals(2, client.requestedParams.get("pageId"));
        assertEquals(50, client.requestedParams.get("pageSize"));
        assertEquals("专辑_近2小时热卖单品", page.getList().get(0).getActivityName());
        assertEquals("dtk:album:48728", page.getList().get(0).getExternalActivityId());
        assertEquals("/api/album/goods-list", page.getList().get(0).getExtraFields().get("goodsListUrl"));
        assertEquals(48728L, ((Map<?, ?>) page.getList().get(0).getExtraFields().get("goodsListParams")).get("albumId"));
    }

    @Test
    @DisplayName("fetchThemeGoods - 单个专辑商品列表从 goodlist 读取商品")
    void fetchThemeGoods_usesAlbumGoodlist() throws Exception {
        JsonNode response = new ObjectMapper().readTree("""
                {
                  "code": 0,
                  "data": {
                    "albumId": 48728,
                    "goodlist": [
                      {"goodsId": "594036262947", "title": "法丽兹夹心饼干", "mainPic": "https://img.example/a.jpg", "actualPrice": 10.9}
                    ]
                  }
                }
                """);
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(response);
        CpsSelectionRule rule = new CpsSelectionRule();
        rule.setVendorCode("dataoke");
        rule.setPlatforms(List.of("taobao"));
        rule.setVendorThemeSource("ALBUM");
        rule.setExternalThemeName("近2小时热卖单品");
        rule.setGoodsListUrl("/api/album/goods-list");
        rule.setGoodsListParams(Map.of("version", "v1.0.0", "albumId", 48728));

        var goodsList = client.fetchThemeGoods(rule, 20, CpsVendorConfig.builder().build());

        assertEquals("/api/album/goods-list", client.requestedUrlOrPath);
        assertEquals(48728, client.requestedParams.get("albumId"));
        assertEquals(1, goodsList.size());
        assertEquals("594036262947", goodsList.get(0).getGoodsId());
        assertEquals("法丽兹夹心饼干", goodsList.get(0).getTitle());
    }

    @Test
    @DisplayName("fetchThemes - 品牌栏目生成 品牌_品牌名 并配置 brand goods 参数")
    void fetchThemes_usesBrandColumnAndBrandGoodsParams() throws Exception {
        JsonNode response = new ObjectMapper().readTree("""
                {
                  "code": 0,
                  "data": {
                    "list": [
                      {"brandId": "94385", "brandName": "仁和", "goodsCount": 12}
                    ]
                  }
                }
                """);
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(response);
        CpsSelectionThemeSyncReqVO syncReqVO = new CpsSelectionThemeSyncReqVO();
        syncReqVO.setSourceCode("BRAND_COLUMN");

        var page = client.fetchThemes(syncReqVO,
                CpsThirdPartyActivityRequest.builder()
                        .platformCode("taobao")
                        .pageNo(1)
                        .pageSize(20)
                        .build(),
                CpsVendorConfig.builder().build());

        assertEquals("/api/delanys/brand/get-column-list", client.requestedUrlOrPath);
        assertEquals(1, client.requestedParams.get("cid"));
        assertEquals("品牌_仁和", page.getList().get(0).getActivityName());
        assertEquals("dtk:brand_column:94385", page.getList().get(0).getExternalActivityId());
        assertEquals("/api/delanys/brand/get-goods-list", page.getList().get(0).getExtraFields().get("goodsListUrl"));
        assertEquals("94385", ((Map<?, ?>) page.getList().get(0).getExtraFields().get("goodsListParams")).get("brandId"));
    }

    @Test
    @DisplayName("fetchThemes - 直接商品列表接口生成单主题并保存商品参数")
    void fetchThemes_createsSingleThemeForDirectGoodsSource() {
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(null);
        CpsSelectionThemeSyncReqVO syncReqVO = new CpsSelectionThemeSyncReqVO();
        syncReqVO.setSourceCode("HIGH_COMMISSION");
        syncReqVO.setGoodsListParamsJson("{\"cid\":6}");

        var page = client.fetchThemes(syncReqVO,
                CpsThirdPartyActivityRequest.builder()
                        .platformCode("taobao")
                        .pageNo(1)
                        .pageSize(20)
                        .build(),
                CpsVendorConfig.builder().build());

        assertEquals(1, page.getList().size());
        assertEquals("dtk:high_commission:default", page.getList().get(0).getExternalActivityId());
        assertEquals("高佣精选", page.getList().get(0).getActivityName());
        assertEquals("/api/goods/singlePage/list-height-commission",
                page.getList().get(0).getExtraFields().get("goodsListUrl"));
        assertEquals(6, ((Map<?, ?>) page.getList().get(0).getExtraFields().get("goodsListParams")).get("cid"));
        assertEquals(3, ((Map<?, ?>) page.getList().get(0).getExtraFields().get("goodsListParams")).get("sort"));
        assertEquals(null, client.requestedUrlOrPath);
    }

    @Test
    @DisplayName("fetchThemeGoods - 直接商品列表接口使用 pageId/pageSize 分页")
    void fetchThemeGoods_usesDirectGoodsPageIdPaging() throws Exception {
        JsonNode response = new ObjectMapper().readTree("""
                {
                  "code": 0,
                  "data": {
                    "list": [
                      {"goodsId": "612415107604", "title": "少儿在线学习编程课", "actualPrice": 5.1}
                    ]
                  }
                }
                """);
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(response);
        CpsSelectionRule rule = new CpsSelectionRule();
        rule.setVendorCode("dataoke");
        rule.setPlatforms(List.of("taobao"));
        rule.setVendorThemeSource("HIGH_COMMISSION");
        rule.setExternalThemeName("高佣精选");
        rule.setGoodsListUrl("/api/goods/singlePage/list-height-commission");
        rule.setGoodsListParams(Map.of("version", "v1.0.0", "sort", 3));

        var goodsList = client.fetchThemeGoods(rule, 20, CpsVendorConfig.builder().build());

        assertEquals("/api/goods/singlePage/list-height-commission", client.requestedUrlOrPath);
        assertEquals(1, client.requestedParams.get("pageId"));
        assertEquals(20, client.requestedParams.get("pageSize"));
        assertEquals(1, goodsList.size());
        assertEquals("612415107604", goodsList.get(0).getGoodsId());
    }

    @Test
    @DisplayName("fetchThemeGoods - 线报接口从 itemIds 和图文内容生成商品快照")
    void fetchThemeGoods_mapsTipOffGoodsSnapshot() throws Exception {
        JsonNode response = new ObjectMapper().readTree("""
                {
                  "code": 0,
                  "data": {
                    "list": [
                      {
                        "itemIds": "DRRqPdZfDt5bp3a3ONuQp0Cjtn-D3G9b6AsP79PYkBBcn",
                        "contentCopy": "淘口令请转链",
                        "picUrls": "https://img.example/tip.jpg",
                        "urls": "https://uland.taobao.com/item/edetail?id=abc"
                      }
                    ]
                  }
                }
                """);
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(response);
        CpsSelectionRule rule = new CpsSelectionRule();
        rule.setVendorCode("dataoke");
        rule.setPlatforms(List.of("taobao"));
        rule.setVendorThemeSource("TIP_OFF");
        rule.setExternalThemeName("线报");
        rule.setGoodsListUrl("/api/dels/spider/list-tip-off");
        rule.setGoodsListParams(Map.of("version", "v1.0.0", "platform", 0));

        var goodsList = client.fetchThemeGoods(rule, 20, CpsVendorConfig.builder().build());

        assertEquals("/api/dels/spider/list-tip-off", client.requestedUrlOrPath);
        assertEquals(1, client.requestedParams.get("pageId"));
        assertEquals(20, client.requestedParams.get("pageSize"));
        assertEquals("DRRqPdZfDt5bp3a3ONuQp0Cjtn-D3G9b6AsP79PYkBBcn", goodsList.get(0).getGoodsId());
        assertEquals("淘口令请转链", goodsList.get(0).getTitle());
        assertEquals("https://img.example/tip.jpg", goodsList.get(0).getMainPic());
    }

    @Test
    @DisplayName("fetchThemes - 细分类目合集生成细分类目主题并配置榜单参数")
    void fetchThemes_usesSubdivisionListAndRankParams() throws Exception {
        JsonNode response = new ObjectMapper().readTree("""
                {
                  "code": 0,
                  "data": {
                    "list": [
                      {"id": 20, "name": "螺蛳粉", "totalNum": 23}
                    ]
                  }
                }
                """);
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(response);
        CpsSelectionThemeSyncReqVO syncReqVO = new CpsSelectionThemeSyncReqVO();
        syncReqVO.setSourceCode("SUBDIVISION");

        var page = client.fetchThemes(syncReqVO,
                CpsThirdPartyActivityRequest.builder()
                        .platformCode("taobao")
                        .pageNo(1)
                        .pageSize(20)
                        .build(),
                CpsVendorConfig.builder().build());

        assertEquals("/api/subdivision/get-list", client.requestedUrlOrPath);
        assertEquals("细分类目_螺蛳粉", page.getList().get(0).getActivityName());
        assertEquals("/api/subdivision/get-rank-list", page.getList().get(0).getExtraFields().get("goodsListUrl"));
        assertEquals(20L, ((Map<?, ?>) page.getList().get(0).getExtraFields().get("goodsListParams")).get("subdivisionId"));
    }

    @Test
    @DisplayName("fetchThemeGoods - 榜单接口同时返回 actualPrice 和 couponPrice 时应分别解析为券后价与券面额")
    void fetchThemeGoods_parsesCouponPriceWhenActualPricePresent() throws Exception {
        JsonNode response = new ObjectMapper().readTree("""
                {
                  "code": 0,
                  "data": [
                    {
                      "goodsId": "778899",
                      "title": "热销榜单抽纸",
                      "mainPic": "https://img.example/rank.jpg",
                      "originalPrice": 39.9,
                      "actualPrice": 19.9,
                      "couponPrice": 20,
                      "commissionRate": 25.5,
                      "monthSales": 12000,
                      "shopName": "旗舰店"
                    }
                  ]
                }
                """);
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(response);
        CpsSelectionRule rule = new CpsSelectionRule();
        rule.setVendorCode("dataoke");
        rule.setPlatforms(List.of("taobao"));
        rule.setVendorThemeSource("HOT_SALE_RANK");
        rule.setExternalThemeName("商品热销榜");
        rule.setGoodsListUrl("/api/goods/get-ranking-list");
        rule.setGoodsListParams(Map.of("version", "v1.0.0", "rankType", 1, "pageId", 2));

        var goodsList = client.fetchThemeGoods(rule, 20, CpsVendorConfig.builder().build());

        assertEquals(2, client.requestedParams.get("pageId"));
        assertEquals(1, goodsList.size());
        assertEquals(new BigDecimal("19.9"), goodsList.get(0).getActualPrice());
        assertEquals(new BigDecimal("20"), goodsList.get(0).getCouponPrice());
    }

    @Test
    @DisplayName("fetchThemes - 每日爆品推荐预设不硬编码 PriceCid")
    void fetchThemes_dailyExplosivePresetOmitsPriceCid() {
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(null);
        CpsSelectionThemeSyncReqVO syncReqVO = new CpsSelectionThemeSyncReqVO();
        syncReqVO.setSourceCode("DAILY_EXPLOSIVE");

        var page = client.fetchThemes(syncReqVO,
                CpsThirdPartyActivityRequest.builder()
                        .platformCode("taobao")
                        .pageNo(1)
                        .pageSize(20)
                        .build(),
                CpsVendorConfig.builder().build());

        assertEquals(1, page.getList().size());
        assertEquals("/api/goods/explosive-goods-list", page.getList().get(0).getExtraFields().get("goodsListUrl"));
        Map<?, ?> goodsParams = (Map<?, ?>) page.getList().get(0).getExtraFields().get("goodsListParams");
        org.junit.jupiter.api.Assertions.assertFalse(goodsParams.containsKey("PriceCid"));
    }

    @Test
    @DisplayName("fetchThemeGoodsPage - 每日爆品接口透传 totalNum 与 nextPageId 且规范 pageSize")
    void fetchThemeGoodsPage_parsesTotalAndNextPageIdForExplosiveGoods() throws Exception {
        JsonNode response = new ObjectMapper().readTree("""
                {
                  "code": 0,
                  "data": {
                    "totalNum": 81,
                    "pageId": "0c77dcc68110f8ab",
                    "list": [
                      {
                        "goodsId": "exp-1",
                        "title": "每日爆品商品1",
                        "actualPrice": 19.9,
                        "commissionRate": 20
                      }
                    ]
                  }
                }
                """);
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(response);
        CpsSelectionRule rule = new CpsSelectionRule();
        rule.setVendorCode("dataoke");
        rule.setPlatforms(List.of("taobao"));
        rule.setVendorThemeSource("DAILY_EXPLOSIVE");
        rule.setExternalThemeName("爆品清单");
        rule.setGoodsListUrl("/api/goods/explosive-goods-list");
        rule.setGoodsListParams(Map.of("version", "v1.0.0", "pageId", 1));

        var page = client.fetchThemeGoodsPage(rule, 20, CpsVendorConfig.builder().build());

        assertEquals(20, client.requestedParams.get("pageSize"));
        assertEquals(81L, page.getTotal());
        assertEquals("0c77dcc68110f8ab", page.getNextPageId());
        assertEquals(20, page.getPageSize());
        assertEquals(1, page.getList().size());
    }

    @Test
    @DisplayName("fetchThemeGoodsPage - 各大榜单数组响应无总数时返回 total=-1 且规范 pageSize<=50 并解析上榜理由")
    void fetchThemeGoodsPage_returnsUnknownTotalForRankingArrayAndNormalizesPageSize() throws Exception {
        JsonNode response = new ObjectMapper().readTree("""
                {
                  "code": 0,
                  "data": [
                    {
                      "goodsId": "rank-9-1",
                      "title": "必推榜商品",
                      "actualPrice": 29.9,
                      "couponPrice": 10,
                      "commissionRate": 30,
                      "ranking": 1,
                      "label": "比去年同期降价11元",
                      "7daySales": 12000
                    }
                  ]
                }
                """);
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(response);
        CpsSelectionRule rule = new CpsSelectionRule();
        rule.setVendorCode("dataoke");
        rule.setPlatforms(List.of("taobao"));
        rule.setVendorThemeSource("RANKING:9");
        rule.setExternalThemeName("必推榜");
        rule.setGoodsListUrl("/api/goods/get-ranking-list");
        rule.setGoodsListParams(Map.of("version", "v1.3.1", "rankType", 9, "pageId", 1));

        var page = client.fetchThemeGoodsPage(rule, 80, CpsVendorConfig.builder().build());

        assertEquals(50, client.requestedParams.get("pageSize"));
        assertEquals(-1L, page.getTotal());
        org.junit.jupiter.api.Assertions.assertNull(page.getNextPageId());
        assertEquals(50, page.getPageSize());
        assertEquals(1, page.getList().size());
        assertEquals("比去年同期降价11元", page.getList().get(0).getSellingPoint());
        assertEquals(12000L, page.getList().get(0).getMonthSales());
    }

    @Test
    @DisplayName("fetchThemeGoodsPage - 朋友圈素材仅支持 10/50/100，请求20自动升为50并忽略与当前页相同的pageId")
    void fetchThemeGoodsPage_normalizesFriendsCirclePageSizeAndGuardsSamePageId() throws Exception {
        JsonNode response = new ObjectMapper().readTree("""
                {
                  "code": 0,
                  "data": {
                    "totalNum": 8639,
                    "pageId": "1",
                    "list": [
                      {
                        "goodsId": "fc-1",
                        "title": "朋友圈好物",
                        "actualPrice": 9.9
                      }
                    ]
                  }
                }
                """);
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(response);
        CpsSelectionRule rule = new CpsSelectionRule();
        rule.setVendorCode("dataoke");
        rule.setPlatforms(List.of("taobao"));
        rule.setVendorThemeSource("FRIENDS_CIRCLE");
        rule.setExternalThemeName("朋友圈素材库");
        rule.setGoodsListUrl("/api/goods/friends-circle-list");
        rule.setGoodsListParams(Map.of("version", "v1.3.0", "pageId", 1));

        var page = client.fetchThemeGoodsPage(rule, 20, CpsVendorConfig.builder().build());

        assertEquals(50, client.requestedParams.get("pageSize"));
        assertEquals(8639L, page.getTotal());
        org.junit.jupiter.api.Assertions.assertNull(page.getNextPageId());
        assertEquals(50, page.getPageSize());
    }

    @Test
    @DisplayName("fetchThemeGoodsPage - 爆品商品列表 scene-pallet 使用 page/page_size(30/50/100) 并返回真实 total")
    void fetchThemeGoodsPage_parsesScenePalletTotalAndNormalizedPageSize() throws Exception {
        JsonNode response = new ObjectMapper().readTree("""
                {
                  "code": 0,
                  "data": {
                    "total": 982,
                    "list": [
                      {
                        "sign": "sign-pallet-1",
                        "title": "澳宝沐浴露3瓶装",
                        "postRollPrice": 20.84,
                        "ticketPrice": 18,
                        "commission": 37.2,
                        "storeName": "澳宝旗舰店"
                      }
                    ]
                  }
                }
                """);
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(response);
        CpsSelectionRule rule = new CpsSelectionRule();
        rule.setVendorCode("dataoke");
        rule.setPlatforms(List.of("taobao"));
        rule.setVendorThemeSource("SCENE_PALLET:5");
        rule.setExternalThemeName("实时爆单");
        rule.setGoodsListUrl("/open-api/goods/scene-pallet");
        rule.setGoodsListParams(Map.of("version", "v1.0.0", "id", 5L, "page", 2, "sortType", 4));

        var page = client.fetchThemeGoodsPage(rule, 20, CpsVendorConfig.builder().build());

        assertEquals(2, client.requestedParams.get("page"));
        assertEquals(30, client.requestedParams.get("page_size"));
        assertEquals(982L, page.getTotal());
        assertEquals(30, page.getPageSize());
        assertEquals(1, page.getList().size());
        assertEquals("sign-pallet-1", page.getList().get(0).getGoodsId());
    }

    @Test
    @DisplayName("fetchScenePalletOptions - 调用 /open-api/scene-pallet 解析爆品场景子项")
    void fetchScenePalletOptions_parsesScenePalletList() throws Exception {
        JsonNode response = new ObjectMapper().readTree("""
                {
                  "code": 0,
                  "data": [
                    { "id": 2, "name": "淘金币玩法" },
                    { "id": 5, "name": "实时爆单" }
                  ]
                }
                """);
        TestDtkSelectionLibraryClient client = new TestDtkSelectionLibraryClient(response);

        var options = client.fetchScenePalletOptions(CpsVendorConfig.builder().build());

        assertEquals("/open-api/scene-pallet", client.requestedUrlOrPath);
        assertEquals(2, options.size());
        assertEquals("SCENE_PALLET:2", options.get(0).getValue());
        assertEquals("淘金币玩法", options.get(0).getLabel());
        assertEquals("SCENE_PALLET", options.get(0).getParentId());
        assertEquals("SCENE_PALLET:5", options.get(1).getValue());
        assertEquals("实时爆单", options.get(1).getLabel());
    }
}
