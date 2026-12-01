package com.qiji.cps.module.cps.client.dingdanxia;

import cn.hutool.crypto.digest.DigestUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qiji.cps.module.cps.client.CpsPlatformClientFactory;
import com.qiji.cps.module.cps.client.CpsVendorCapability;
import com.qiji.cps.module.cps.client.CpsVendorDescriptor;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.client.jd.JdPlatformClientAdapter;
import com.qiji.cps.module.cps.client.pdd.PddPlatformClientAdapter;
import com.qiji.cps.module.cps.client.taobao.TaobaoPlatformClientAdapter;
import com.qiji.cps.module.cps.client.vip.VipPlatformClientAdapter;
import com.qiji.cps.module.cps.controller.admin.platform.vo.CpsPlatformSaveReqVO;
import com.qiji.cps.module.cps.service.goods.CpsPromotionAttributionService;
import com.qiji.cps.module.cps.service.onboarding.CpsPlatformOnboardingValidator;
import com.qiji.cps.module.cps.service.onboarding.model.CpsOnboardingAdzone;
import com.qiji.cps.module.cps.service.onboarding.model.CpsOnboardingRebateRule;
import com.qiji.cps.module.cps.service.onboarding.model.CpsOnboardingVendor;
import com.qiji.cps.module.cps.service.onboarding.model.CpsPlatformOnboardingPayload;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 订单侠（Dingdanxia）淘宝、京东、拼多多全链路 HTTP 集成与契约测试。
 */
class DingdanxiaVendorClientsTest {

    private HttpServer server;
    private String baseUrl;
    private final Map<String, String> responseByPath = new ConcurrentHashMap<>();
    private final Map<String, Map<String, String>> lastFormParamsByPath = new ConcurrentHashMap<>();
    private final AtomicReference<String> lastMethod = new AtomicReference<>();

    private final DdxTaobaoVendorClient taobaoClient = new DdxTaobaoVendorClient();
    private final DdxJdVendorClient jdClient = new DdxJdVendorClient();
    private final DdxPddVendorClient pddClient = new DdxPddVendorClient();
    private final DdxVipVendorClient vipClient = new DdxVipVendorClient();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            lastMethod.set(exchange.getRequestMethod());
            String path = exchange.getRequestURI().getPath();
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            lastFormParamsByPath.put(path, parseFormBody(body));
            String responseJson = responseByPath.getOrDefault(path, "{\"code\":4007,\"msg\":\"接口不存在\"}");
            byte[] bytes = responseJson.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    // ==================== 基础能力、配置与签名测试 ====================

    @Test
    @DisplayName("订单侠基类应支持仅 apikey 鉴权与可选 signature MD5 签名")
    void authAndSignatureCalculationMatchesOfficialSpec() {
        CpsVendorConfig unsignedConfig = CpsVendorConfig.builder()
                .appKey("ddx-key-123")
                .apiBaseUrl("http://api.tbk.dingdanxia.com/")
                .build();
        assertTrue(taobaoClient.getConfigSchema().validate(unsignedConfig).isValid());
        assertEquals("https://api.tbk.dingdanxia.com", taobaoClient.resolveApiBaseUrl(unsignedConfig));

        Map<String, Object> paramsNoSecret = new LinkedHashMap<>();
        paramsNoSecret.put("q", "手机");
        Map<String, String> emptySign = taobaoClient.computeSignContext(paramsNoSecret, unsignedConfig);
        assertTrue(emptySign.isEmpty());
        taobaoClient.injectSignParams(paramsNoSecret, unsignedConfig, emptySign);
        assertEquals("ddx-key-123", paramsNoSecret.get("apikey"));
        assertFalse(paramsNoSecret.containsKey("signature"));

        CpsVendorConfig signedConfig = CpsVendorConfig.builder()
                .appKey("abcdefg")
                .appSecret("SECRET_TOKEN")
                .apiBaseUrl(baseUrl)
                .build();
        Map<String, Object> paramsWithSecret = new LinkedHashMap<>();
        paramsWithSecret.put("name", "xiaoming");
        paramsWithSecret.put("age", "20");
        Map<String, String> signCtx = taobaoClient.computeSignContext(paramsWithSecret, signedConfig);
        String expectedMd5 = DigestUtil.md5Hex("age=20&apikey=abcdefg&name=xiaoming&token=SECRET_TOKEN");
        assertEquals(expectedMd5, signCtx.get("signature"));
    }

    @Test
    @DisplayName("订单侠四平台客户端均应声明完整能力且支持标准化 Descriptor")
    void allFourClientsExposeStandardCapabilitiesAndDescriptors() {
        List<AbstractDdxVendorClient> clients = List.of(taobaoClient, jdClient, pddClient, vipClient);
        Set<CpsVendorCapability> expected = Set.of(
                CpsVendorCapability.GOODS_SEARCH,
                CpsVendorCapability.CONTENT_PARSE,
                CpsVendorCapability.PROMOTION_LINK,
                CpsVendorCapability.ORDER_QUERY,
                CpsVendorCapability.CONNECTION_TEST
        );
        for (AbstractDdxVendorClient client : clients) {
            CpsVendorDescriptor descriptor = client.describe();
            assertEquals("dingdanxia", descriptor.getVendorCode());
            assertEquals("aggregator", descriptor.getVendorType());
            assertTrue(descriptor.getCapabilities().containsAll(expected), client.getPlatformCode());
        }
        assertEquals("taobao", taobaoClient.getPlatformCode());
        assertEquals("jd", jdClient.getPlatformCode());
        assertEquals("pdd", pddClient.getPlatformCode());
        assertEquals("vip", vipClient.getPlatformCode());
    }

    // ==================== 淘宝端到端测试 ====================

    @Test
    @DisplayName("订单侠-淘宝：商品搜索、高佣转链、新版转链、口令解析、订单同步与连接检测")
    void taobaoEndToEndFlowWorksOverHttp() {
        CpsVendorConfig config = CpsVendorConfig.builder()
                .vendorCode("dingdanxia")
                .platformCode("taobao")
                .appKey("tb-apikey-001")
                .appSecret("tb-sign-token")
                .apiBaseUrl(baseUrl)
                .defaultAdzoneId("mm_100_200_300")
                .build();

        // 1. 商品搜索 /tbk/super_search_material
        responseByPath.put("/tbk/super_search_material", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "total_results": 158,
                  "data": [
                    {
                      "item_id": "wWGxrbcgtDoN83nYqI39Nsbtd-9OG5WdfOXewBjYbhrQ",
                      "item_basic_info": {
                        "brand_name": "VANCAMEL/西域骆驼",
                        "category_name": "夹克",
                        "level_one_category_name": "男装",
                        "pict_url": "//img.alicdn.com/bao/uploaded/test.jpg",
                        "shop_title": "西域骆驼服饰品牌店",
                        "title": "西域骆驼冲锋衣外套",
                        "user_type": 1,
                        "volume": 500
                      },
                      "price_promotion_info": {
                        "reserve_price": "659.90",
                        "zk_final_price": "569.9",
                        "final_promotion_price": "69.9",
                        "final_promotion_path_list": {
                          "final_promotion_path_map_data": [
                            {
                              "promotion_fee": "500",
                              "promotion_end_time": "1706716799000"
                            }
                          ]
                        }
                      },
                      "publish_info": {
                        "click_url": "//s.click.taobao.com/t?e=click1",
                        "coupon_share_url": "//uland.taobao.com/coupon/edetail?e=coupon1",
                        "income_rate": "9.0",
                        "income_info": {
                          "commission_amount": "6.29",
                          "commission_rate": "900"
                        }
                      }
                    }
                  ]
                }
                """);

        CpsGoodsSearchRequest searchReq = new CpsGoodsSearchRequest();
        searchReq.setKeyword("冲锋衣");
        searchReq.setPageNo(1);
        searchReq.setPageSize(10);
        searchReq.setSortType(4);
        searchReq.setHasCoupon(1);
        searchReq.setTmallOnly(true);
        searchReq.setPriceLowerLimit(new BigDecimal("50"));
        searchReq.setPriceUpperLimit(new BigDecimal("200"));
        searchReq.setMinCommissionRate(new BigDecimal("8.5"));

        CpsGoodsSearchResult searchResult = taobaoClient.searchGoods(searchReq, config);
        assertEquals("POST", lastMethod.get());
        Map<String, String> searchForm = lastFormParamsByPath.get("/tbk/super_search_material");
        assertEquals("tb-apikey-001", searchForm.get("apikey"));
        assertNotNull(searchForm.get("signature"));
        verifySignature(searchForm, "tb-sign-token");
        assertEquals("冲锋衣", searchForm.get("q"));
        assertEquals("tk_rate_des", searchForm.get("sort"));
        assertEquals("true", searchForm.get("has_coupon"));
        assertEquals("true", searchForm.get("is_tmall"));
        assertEquals("850", searchForm.get("start_tk_rate"));
        assertEquals("mm_100_200_300", searchForm.get("pid"));

        assertEquals(158L, searchResult.getTotal());
        assertEquals(1, searchResult.getList().size());
        CpsGoodsItem item = searchResult.getList().get(0);
        assertEquals("wWGxrbcgtDoN83nYqI39Nsbtd-9OG5WdfOXewBjYbhrQ", item.getGoodsId());
        assertEquals("https://img.alicdn.com/bao/uploaded/test.jpg", item.getMainPic());
        assertEquals(new BigDecimal("569.9"), item.getOriginalPrice());
        assertEquals(new BigDecimal("69.9"), item.getActualPrice());
        assertEquals(new BigDecimal("500"), item.getCouponPrice());
        assertEquals(new BigDecimal("9.0"), item.getCommissionRate());
        assertEquals(new BigDecimal("6.29"), item.getCommissionAmount());
        assertEquals(1, item.getShopType());
        assertEquals("https://uland.taobao.com/coupon/edetail?e=coupon1", item.getItemLink());

        // 2. 高佣转链 /tbk/id_privilege
        responseByPath.put("/tbk/id_privilege", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "data": {
                    "coupon_click_url": "https://uland.taobao.com/coupon/edetail?e=test",
                    "item_url": "https://s.click.taobao.com/t?e=item",
                    "coupon_tpwd": "￥rrg7cW4O07u￥",
                    "max_commission_rate": "12.50",
                    "coupon_info": "满80元减50元",
                    "itemInfo": {
                      "qh_final_price": 89,
                      "qh_final_commission": 11.13
                    }
                  }
                }
                """);
        CpsPromotionLinkRequest linkReq = new CpsPromotionLinkRequest();
        linkReq.setGoodsId("wWGxrbcgtDoN83nYqI39Nsbtd-9OG5WdfOXewBjYbhrQ");
        linkReq.setSpecialId("sp-888");
        linkReq.setRelationId("rel-999");

        CpsPromotionLinkResult linkResult = taobaoClient.generatePromotionLink(linkReq, config);
        Map<String, String> linkForm = lastFormParamsByPath.get("/tbk/id_privilege");
        assertEquals("wWGxrbcgtDoN83nYqI39Nsbtd-9OG5WdfOXewBjYbhrQ", linkForm.get("id"));
        assertEquals("mm_100_200_300", linkForm.get("pid"));
        assertEquals("sp-888", linkForm.get("special_id"));
        assertEquals("rel-999", linkForm.get("relation_id"));
        assertEquals("https://uland.taobao.com/coupon/edetail?e=test", linkResult.getShortUrl());
        assertEquals("￥rrg7cW4O07u￥", linkResult.getTpwd());
        assertEquals(new BigDecimal("12.50"), linkResult.getCommissionRate());
        assertEquals(new BigDecimal("89"), linkResult.getActualPrice());

        // 3. 新版万能转链 /tbk/tc_general_convert
        responseByPath.put("/tbk/tc_general_convert", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "data": {
                    "item_url_list": {
                      "item_url_list": [
                        {
                          "coupon_info_dto": {"coupon_desc": "满39元减10元"},
                          "link_info_dto": {
                            "coupon_short_url": "https://s.click.taobao.com/5VNns2u",
                            "coupon_long_url": "https://uland.taobao.com/coupon/edetail?e=new",
                            "coupon_short_tpwd": "￥MNGIWgyTTaA￥"
                          },
                          "promotion_info_dto": {"commission_rate": "6.80"}
                        }
                      ]
                    }
                  }
                }
                """);
        CpsVendorConfig pkgConfig = CpsVendorConfig.builder()
                .vendorCode("dingdanxia")
                .platformCode("taobao")
                .appKey("tb-apikey-001")
                .apiBaseUrl(baseUrl)
                .defaultAdzoneId("mm_100_200_300")
                .extraConfig(Map.of("link_api_path", "/tbk/tc_general_convert"))
                .build();
        CpsPromotionLinkResult newLinkResult = taobaoClient.generatePromotionLink(linkReq, pkgConfig);
        assertEquals("https://s.click.taobao.com/5VNns2u", newLinkResult.getShortUrl());
        assertEquals("https://uland.taobao.com/coupon/edetail?e=new", newLinkResult.getLongUrl());
        assertEquals("￥MNGIWgyTTaA￥", newLinkResult.getTpwd());
        assertEquals("满39元减10元", newLinkResult.getCouponInfo());

        // 4. 内容解析 /tbk/general_parse
        responseByPath.put("/tbk/general_parse", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "data": {
                    "material_url_list": {
                      "material_url_list": [
                        {
                          "input_material_url": "https://e.tb.cn/h.TmgUCMLJsPJM0s3?tk=wIdUeVyjJli",
                          "link_info_dto": {
                            "material_id": "738367832434",
                            "material_type": 1,
                            "tpwd_origin_url": "https://item.taobao.com/item.htm?id=738367832434"
                          }
                        }
                      ]
                    }
                  }
                }
                """);
        CpsContentParseResult parseResult = taobaoClient.parseContent(
                parseReq("taobao", "https://e.tb.cn/h.TmgUCMLJsPJM0s3?tk=wIdUeVyjJli"),
                config);
        assertTrue(Boolean.TRUE.equals(parseResult.getSupported()));
        assertEquals("taobao", parseResult.getPlatformCode());
        assertEquals("738367832434", parseResult.getGoodsId());
        assertEquals("https://item.taobao.com/item.htm?id=738367832434", parseResult.getItemLink());

        // 5. 订单分页查询 /tbk/order_details
        responseByPath.put("/tbk/order_details", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "has_next": true,
                  "page_no": 1,
                  "page_size": 20,
                  "position_index": "1557662727_next_cursor",
                  "data": [
                    {
                      "trade_id": "441443136205144387",
                      "trade_parent_id": "441443136203144387",
                      "item_id": "588868343018",
                      "item_title": "测试淘宝连衣裙",
                      "item_img": "//img.alicdn.com/order.jpg",
                      "item_price": "298.00",
                      "pay_price": "198.00",
                      "income_rate": "5.50",
                      "pub_share_pre_fee": "10.89",
                      "item_num": 1,
                      "tk_status": 12,
                      "refund_tag": 0,
                      "tk_create_time": "2026-11-30 12:00:00",
                      "tk_paid_time": "2026-11-30 12:01:00",
                      "adzone_id": 44105700493,
                      "special_id": 10086,
                      "relation_id": 20086
                    }
                  ]
                }
                """);
        CpsOrderQueryRequest orderReq = new CpsOrderQueryRequest();
        orderReq.setStartTime("2026-11-30 11:00:00");
        orderReq.setEndTime("2026-11-30 13:00:00");
        orderReq.setQueryType(2);
        orderReq.setOrderScene(3);
        orderReq.setPageNo(1);
        orderReq.setPageSize(20);

        CpsOrderPageResult orderPage = taobaoClient.queryOrderPage(orderReq, config);
        assertTrue(orderPage.isHasMore());
        assertEquals("1557662727_next_cursor", orderPage.getNextCursor());
        assertEquals(1, orderPage.getItems().size());
        CpsOrderDTO order = orderPage.getItems().get(0);
        assertEquals("441443136205144387", order.getPlatformOrderId());
        assertEquals("dingdanxia", order.getVendorCode());
        assertEquals(1, order.getPlatformStatus());
        assertEquals(3, order.getOrderScene());
        assertEquals("10086", order.getSpecialId());
        assertEquals("20086", order.getRelationId());
        assertEquals(new BigDecimal("198.00"), order.getFinalPrice());
        assertEquals(new BigDecimal("10.89"), order.getCommissionAmount());

        // 6. 连接检测
        assertTrue(taobaoClient.testConnection(config));
    }

    // ==================== 京东端到端测试 ====================

    @Test
    @DisplayName("订单侠-京东：商品搜索、联盟转链、短链解析、订单行同步与榜单连接检测")
    void jdEndToEndFlowWorksOverHttp() {
        CpsVendorConfig config = CpsVendorConfig.builder()
                .vendorCode("dingdanxia")
                .platformCode("jd")
                .appKey("jd-apikey-001")
                .apiBaseUrl(baseUrl)
                .authToken("1000618618")
                .defaultAdzoneId("1000618618_4100_987654")
                .extraConfig(Map.of("authKey", "jd-order-auth-key"))
                .build();

        // 1. 商品搜索 /jd/query_goods
        responseByPath.put("/jd/query_goods", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "total_results": 42,
                  "data": [
                    {
                      "itemId": "wiGDZBE44esjZbMgJRXZt36B_3as8DQnZS4I259K2xf",
                      "skuId": 100019902498,
                      "skuName": "蓝漂抽纸 400张*24包整箱装",
                      "owner": "g",
                      "brandName": "蓝漂",
                      "inOrderCount30Days": 42065,
                      "materialUrl": "item.jd.com/100019902498.html",
                      "categoryInfo": {"cid1Name": "家居日用"},
                      "shopInfo": {"shopName": "蓝漂京东自营旗舰店"},
                      "imageInfo": {
                        "imageList": [{"url": "https://img14.360buyimg.com/main.jpg"}]
                      },
                      "priceInfo": {
                        "price": 39.9,
                        "lowestPrice": 29.9,
                        "lowestCouponPrice": 19.9
                      },
                      "commissionInfo": {
                        "commissionShare": 23.0,
                        "couponCommission": 4.58
                      },
                      "couponInfo": {
                        "couponList": [
                          {"discount": 5, "quota": 20, "isBest": 0},
                          {"discount": 10, "quota": 29, "isBest": 1, "useEndTime": 1767225599000}
                        ]
                      }
                    }
                  ]
                }
                """);

        CpsGoodsSearchRequest searchReq = new CpsGoodsSearchRequest();
        searchReq.setKeyword("蓝漂抽纸");
        searchReq.setPageNo(1);
        searchReq.setPageSize(10);
        searchReq.setSortType(2);
        searchReq.setHasCoupon(1);

        CpsGoodsSearchResult searchResult = jdClient.searchGoods(searchReq, config);
        Map<String, String> searchForm = lastFormParamsByPath.get("/jd/query_goods");
        assertEquals("jd-apikey-001", searchForm.get("apikey"));
        assertEquals("price", searchForm.get("sortName"));
        assertEquals("asc", searchForm.get("sort"));
        assertEquals("1000618618_4100_987654", searchForm.get("pid"));

        assertEquals(42L, searchResult.getTotal());
        CpsGoodsItem item = searchResult.getList().get(0);
        assertEquals("wiGDZBE44esjZbMgJRXZt36B_3as8DQnZS4I259K2xf", item.getGoodsId());
        assertEquals(new BigDecimal("39.9"), item.getOriginalPrice());
        assertEquals(new BigDecimal("19.9"), item.getActualPrice());
        assertEquals(new BigDecimal("10"), item.getCouponPrice());
        assertEquals(new BigDecimal("23.0"), item.getCommissionRate());
        assertEquals(1, item.getShopType());
        assertEquals("https://item.jd.com/100019902498.html", item.getItemLink());

        // 2. 推广转链 /jd/by_unionid_promotion
        responseByPath.put("/jd/by_unionid_promotion", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "data": {
                    "shortURL": "https://u.jd.com/nLSYwPp",
                    "clickURL": "https://union-click.jd.com/jdc?e=long",
                    "priceInfo": {"lowestCouponPrice": 19.9},
                    "commissionInfo": {"commissionShare": 23, "couponCommission": 4.58}
                  }
                }
                """);
        CpsPromotionLinkRequest linkReq = new CpsPromotionLinkRequest();
        linkReq.setGoodsId("wiGDZBE44esjZbMgJRXZt36B_3as8DQnZS4I259K2xf");
        linkReq.setExternalId("c123456789abcd");

        CpsPromotionLinkResult linkResult = jdClient.generatePromotionLink(linkReq, config);
        Map<String, String> linkForm = lastFormParamsByPath.get("/jd/by_unionid_promotion");
        assertEquals("wiGDZBE44esjZbMgJRXZt36B_3as8DQnZS4I259K2xf", linkForm.get("materialId"));
        assertEquals("1000618618", linkForm.get("unionId"));
        assertEquals("987654", linkForm.get("positionId"));
        assertEquals("c123456789abcd", linkForm.get("subUnionId"));
        assertEquals("3", linkForm.get("chainType"));
        assertEquals("https://u.jd.com/nLSYwPp", linkResult.getShortUrl());
        assertEquals("https://union-click.jd.com/jdc?e=long", linkResult.getLongUrl());

        // 3. 短链解析 /jd/get_jd_skuid
        responseByPath.put("/jd/get_jd_skuid", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "is_coupon": 1,
                  "url": "https://jingfen.jd.com/item.html?sku=10020379855801",
                  "data": "10020379855801"
                }
                """);
        CpsContentParseResult parseResult = jdClient.parseContent(
                parseReq("jd", "https://u.jd.com/nLSYwPp"), config);
        assertTrue(Boolean.TRUE.equals(parseResult.getSupported()));
        assertEquals("jd", parseResult.getPlatformCode());
        assertEquals("10020379855801", parseResult.getGoodsId());

        // 4. 订单行查询 /jd/order_details2
        responseByPath.put("/jd/order_details2", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "hasMore": false,
                  "data": [
                    {
                      "orderId": 129487980482,
                      "parentId": 0,
                      "skuId": 3236610,
                      "skuName": "测试京东商品",
                      "skuNum": 1,
                      "skuReturnNum": 0,
                      "price": 293.0,
                      "estimateCosPrice": 243.0,
                      "actualCosPrice": 240.0,
                      "commissionRate": 5.0,
                      "estimateFee": 12.15,
                      "actualFee": 12.00,
                      "validCode": 17,
                      "payMonth": "20200820",
                      "orderTime": "2020-07-30 18:56:25",
                      "finishTime": "2020-08-02 10:00:00",
                      "modifyTime": "2020-08-02 10:05:00",
                      "positionId": 987654,
                      "subUnionId": "c123456789abcd"
                    }
                  ]
                }
                """);
        CpsOrderQueryRequest orderReq = new CpsOrderQueryRequest();
        orderReq.setStartTime("2020-07-30 18:00:00");
        orderReq.setEndTime("2020-07-30 19:00:00");
        orderReq.setQueryType(4);
        orderReq.setPageNo(1);
        orderReq.setPageSize(20);

        CpsOrderPageResult orderPage = jdClient.queryOrderPage(orderReq, config);
        Map<String, String> orderForm = lastFormParamsByPath.get("/jd/order_details2");
        assertEquals("3", orderForm.get("type"));
        assertEquals("jd-order-auth-key", orderForm.get("key"));
        assertFalse(orderPage.isHasMore());
        assertEquals(1, orderPage.getItems().size());
        CpsOrderDTO order = orderPage.getItems().get(0);
        assertEquals("129487980482:3236610", order.getPlatformOrderId());
        assertEquals("129487980482", order.getParentOrderId());
        assertEquals(3, order.getPlatformStatus());
        assertEquals("2020-08-20 23:59:59", order.getSettleTime());
        assertEquals(0, new BigDecimal("240.00").compareTo(order.getFinalPrice()));
        assertEquals(0, new BigDecimal("12.00").compareTo(order.getCommissionAmount()));
        assertEquals("c123456789abcd", order.getExternalId());

        // 5. 连接测试 /jd/query_goods_rank
        responseByPath.put("/jd/query_goods_rank", "{\"code\":200,\"msg\":\"请求成功【success】\",\"data\":[]}");
        assertTrue(jdClient.testConnection(config));
        assertEquals("200000", lastFormParamsByPath.get("/jd/query_goods_rank").get("rankId"));
    }

    // ==================== 拼多多端到端测试 ====================

    @Test
    @DisplayName("订单侠-拼多多：商品搜索分转元与千分比、转链、解析、订单分页与连接检测")
    void pddEndToEndFlowWorksOverHttp() {
        CpsVendorConfig config = CpsVendorConfig.builder()
                .vendorCode("dingdanxia")
                .platformCode("pdd")
                .appKey("pdd-apikey-001")
                .apiBaseUrl(baseUrl)
                .defaultAdzoneId("8735184_70977074")
                .extraConfig(Map.of("custom_parameters", "{\"uid\":\"default_user\"}"))
                .build();

        // 1. 商品搜索 /pdd/goods_search
        responseByPath.put("/pdd/goods_search", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "total_results": 172,
                  "data": [
                    {
                      "goods_id": 58467466235,
                      "goods_sign": "c972ugZxdDpP2PPhwfDYjg1hCxiR_JKwNYDrDm",
                      "goods_name": "四大桶汽车玻璃水防冻型",
                      "goods_image_url": "https://t00img.yangkeduo.com/glass.jpg",
                      "mall_name": "亨的利车饰",
                      "merchant_type": 3,
                      "category_name": "汽车",
                      "min_normal_price": 750,
                      "min_group_price": 650,
                      "has_coupon": true,
                      "coupon_discount": 300,
                      "coupon_min_order_amount": 300,
                      "coupon_total_quantity": 1000,
                      "coupon_remain_quantity": 900,
                      "coupon_start_time": 1574265600,
                      "coupon_end_time": 1574524799,
                      "promotion_rate": 100,
                      "sales_tip": "1.5万+"
                    }
                  ]
                }
                """);

        CpsGoodsSearchRequest searchReq = new CpsGoodsSearchRequest();
        searchReq.setKeyword("玻璃水");
        searchReq.setPageNo(1);
        searchReq.setPageSize(15);
        searchReq.setSortType(1);
        searchReq.setHasCoupon(1);
        searchReq.setPriceLowerLimit(new BigDecimal("1.00"));
        searchReq.setPriceUpperLimit(new BigDecimal("15.00"));

        CpsGoodsSearchResult searchResult = pddClient.searchGoods(searchReq, config);
        Map<String, String> searchForm = lastFormParamsByPath.get("/pdd/goods_search");
        assertEquals("pdd-apikey-001", searchForm.get("apikey"));
        assertEquals("6", searchForm.get("sort_type"));
        assertEquals("true", searchForm.get("with_coupon"));
        assertEquals("8735184_70977074", searchForm.get("pid"));
        assertTrue(searchForm.get("range_list").contains("\"range_from\":100"));
        assertTrue(searchForm.get("range_list").contains("\"range_to\":1500"));

        assertEquals(172L, searchResult.getTotal());
        CpsGoodsItem item = searchResult.getList().get(0);
        assertEquals("c972ugZxdDpP2PPhwfDYjg1hCxiR_JKwNYDrDm", item.getGoodsId());
        assertEquals("c972ugZxdDpP2PPhwfDYjg1hCxiR_JKwNYDrDm", item.getGoodsSign());
        assertEquals(new BigDecimal("7.50"), item.getOriginalPrice());
        assertEquals(new BigDecimal("3.50"), item.getActualPrice());
        assertEquals(new BigDecimal("3.00"), item.getCouponPrice());
        assertEquals(new BigDecimal("10.0"), item.getCommissionRate());
        assertEquals(new BigDecimal("0.35"), item.getCommissionAmount());
        assertEquals(15000L, item.getMonthSales());
        assertEquals(1, item.getShopType());

        // 2. 推广转链 /pdd/convert
        responseByPath.put("/pdd/convert", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "data": {
                    "short_url": "https://p.pinduoduo.com/0qrvGdOS",
                    "url": "https://mobile.yangkeduo.com/duo_coupon_landing.html?goods_id=58467466235",
                    "mobile_url": "https://mobile.yangkeduo.com/app.html?goods_id=58467466235",
                    "we_app_info": {
                      "app_id": "wx32540bd863b27570",
                      "page_path": "package_a/welfare_coupon/welfare_coupon"
                    },
                    "itemInfo": {
                      "min_group_price": 2590,
                      "has_coupon": true,
                      "coupon_discount": 1400,
                      "promotion_rate": 200
                    }
                  }
                }
                """);
        CpsPromotionLinkRequest linkReq = new CpsPromotionLinkRequest();
        linkReq.setGoodsSign("c972ugZxdDpP2PPhwfDYjg1hCxiR_JKwNYDrDm");
        linkReq.setExternalId("c987654321wxyz");

        CpsPromotionLinkResult linkResult = pddClient.generatePromotionLink(linkReq, config);
        Map<String, String> linkForm = lastFormParamsByPath.get("/pdd/convert");
        assertEquals("8735184_70977074", linkForm.get("p_id"));
        assertEquals("c972ugZxdDpP2PPhwfDYjg1hCxiR_JKwNYDrDm", linkForm.get("goods_sign"));
        assertEquals("{\"uid\":\"c987654321wxyz\"}", linkForm.get("custom_parameters"));
        assertEquals("https://p.pinduoduo.com/0qrvGdOS", linkResult.getShortUrl());
        assertEquals("https://mobile.yangkeduo.com/app.html?goods_id=58467466235", linkResult.getMobileUrl());
        assertEquals(new BigDecimal("11.90"), linkResult.getActualPrice());
        assertEquals(new BigDecimal("20.0"), linkResult.getCommissionRate());
        assertEquals("wx32540bd863b27570", linkResult.getExtraFields().get("weAppId"));

        // 3. 链接解析 /pdd/url_convert
        responseByPath.put("/pdd/url_convert", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "data": {
                    "goods_id": "104895318702",
                    "short_url": "https://p.pinduoduo.com/6LYvPKFx",
                    "url": "https://mobile.yangkeduo.com/duo_coupon_landing.html?goods_id=104895318702",
                    "itemInfo": {
                      "goods_name": "纯棉短袖T恤",
                      "goods_sign": "sign_104895318702"
                    }
                  }
                }
                """);
        CpsContentParseResult parseResult = pddClient.parseContent(
                parseReq("pdd", "https://p.pinduoduo.com/vdKvL18K"), config);
        assertTrue(Boolean.TRUE.equals(parseResult.getSupported()));
        assertEquals("pdd", parseResult.getPlatformCode());
        assertEquals("sign_104895318702", parseResult.getGoodsId());
        assertEquals("sign_104895318702", parseResult.getGoodsSign());
        assertEquals("纯棉短袖T恤", parseResult.getTitle());

        // 4. 订单查询 /pdd/orderlist
        responseByPath.put("/pdd/orderlist", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "total_results": 25,
                  "data": [
                    {
                      "order_sn": "200425-485232476830887",
                      "group_id": 1106485232476830800,
                      "goods_id": 177891541,
                      "goods_name": "手抓饼家庭装",
                      "goods_thumbnail_url": "https://t00img.yangkeduo.com/pancake.jpg",
                      "goods_price": 1280,
                      "order_amount": 1280,
                      "promotion_rate": 100,
                      "promotion_amount": 128,
                      "goods_quantity": 1,
                      "order_status": 5,
                      "order_create_time": 1587779788,
                      "order_pay_time": 1587779799,
                      "order_settle_time": 1587780120,
                      "order_modify_at": 1587780120,
                      "p_id": "8735184_70977074",
                      "custom_parameters": "{\\"uid\\":\\"c987654321wxyz\\"}"
                    }
                  ]
                }
                """);
        CpsOrderQueryRequest orderReq = new CpsOrderQueryRequest();
        orderReq.setStartTime("2020-04-25 09:00:00");
        orderReq.setEndTime("2020-04-25 11:00:00");
        orderReq.setPageNo(1);
        orderReq.setPageSize(20);

        CpsOrderPageResult orderPage = pddClient.queryOrderPage(orderReq, config);
        assertTrue(orderPage.isHasMore(), "total_results=25 > pageNo(1)*pageSize(20) 应标识有下一页");
        assertEquals(2, orderPage.getNextPageNo());
        CpsOrderDTO order = orderPage.getItems().get(0);
        assertEquals("200425-485232476830887", order.getPlatformOrderId());
        assertEquals(new BigDecimal("12.80"), order.getItemPrice());
        assertEquals(new BigDecimal("12.80"), order.getFinalPrice());
        assertEquals(new BigDecimal("10.0"), order.getCommissionRate());
        assertEquals(new BigDecimal("1.28"), order.getCommissionAmount());
        assertEquals(3, order.getPlatformStatus());
        assertEquals(0, order.getRefundTag());
        assertEquals("c987654321wxyz", order.getExternalId());
        assertEquals("8735184_70977074", order.getAdzoneId());

        // 5. 连接测试
        assertTrue(pddClient.testConnection(config));
    }

    // ==================== 唯品会端到端测试 ====================

    @Test
    @DisplayName("订单侠-唯品会：关键词/频道/直查搜索、ID与URL转链、链接解析、订单行同步与连接检测")
    void vipEndToEndFlowWorksOverHttp() {
        CpsVendorConfig config = CpsVendorConfig.builder()
                .vendorCode("dingdanxia")
                .platformCode("vip")
                .appKey("vip-apikey-001")
                .apiBaseUrl(baseUrl)
                .defaultAdzoneId("vip_chan_001")
                .build();

        // 1. 关键词搜索 /vip/query
        responseByPath.put("/vip/query", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "total_results": 320,
                  "data": [
                    {
                      "goodsId": "6918175059064222031",
                      "goodsName": "春秋新款女式休闲连帽卫衣",
                      "goodsMainPicture": "https://a.vpimg2.com/main.jpg",
                      "marketPrice": "499.00",
                      "vipPrice": "68.00",
                      "commissionRate": "8.5",
                      "commission": "5.78",
                      "sourceType": 0,
                      "brandName": "huagaa",
                      "cat1stName": "女装",
                      "storeInfo": {"storeName": "唯品自营", "storeId": "ST00000"},
                      "destUrl": "https://m.vip.com/product-1710618799-6918175059064222031.html"
                    }
                  ]
                }
                """);
        CpsGoodsSearchRequest queryReq = new CpsGoodsSearchRequest();
        queryReq.setKeyword("卫衣");
        queryReq.setPageNo(1);
        queryReq.setPageSize(20);
        queryReq.setSortType(2);
        queryReq.setPriceLowerLimit(new BigDecimal("50"));
        queryReq.setPriceUpperLimit(new BigDecimal("200"));

        CpsGoodsSearchResult queryResult = vipClient.searchGoods(queryReq, config);
        Map<String, String> queryForm = lastFormParamsByPath.get("/vip/query");
        assertEquals("vip-apikey-001", queryForm.get("apikey"));
        assertEquals("卫衣", queryForm.get("keyword"));
        assertEquals("PRICE", queryForm.get("fieldName"));
        assertEquals("0", queryForm.get("order"));
        assertEquals("50", queryForm.get("priceStart"));
        assertEquals("200", queryForm.get("priceEnd"));
        assertEquals(320L, queryResult.getTotal());
        CpsGoodsItem item = queryResult.getList().get(0);
        assertEquals("6918175059064222031", item.getGoodsId());
        assertEquals(new BigDecimal("499.00"), item.getOriginalPrice());
        assertEquals(new BigDecimal("68.00"), item.getActualPrice());
        assertEquals(new BigDecimal("8.5"), item.getCommissionRate());
        assertEquals(1, item.getShopType());
        assertEquals("唯品自营", item.getShopName());

        // 2. 空关键词默认走频道精选 /vip/goodsList
        responseByPath.put("/vip/goodsList", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "total_results": 72,
                  "data": [
                    {
                      "goodsId": "6918661798452982548",
                      "goodsName": "荧光磨白破洞牛仔裤",
                      "goodsMainPicture": "https://a.vpimg3.com/jeans.jpg",
                      "marketPrice": "599.00",
                      "vipPrice": "239.00",
                      "commissionRate": "11",
                      "commission": "26.29",
                      "sourceType": 0,
                      "brandName": "丽丽"
                    }
                  ]
                }
                """);
        CpsGoodsSearchRequest defaultReq = new CpsGoodsSearchRequest();
        defaultReq.setPageNo(2);
        defaultReq.setPageSize(10);
        defaultReq.setSortType(4);
        CpsGoodsSearchResult listResult = vipClient.searchGoods(defaultReq, config);
        Map<String, String> listForm = lastFormParamsByPath.get("/vip/goodsList");
        assertEquals("10", listForm.get("offset"));
        assertEquals("COMM_RATIO", listForm.get("fieldName"));
        assertEquals("1", listForm.get("order"));
        assertEquals(72L, listResult.getTotal());
        assertEquals("6918661798452982548", listResult.getList().get(0).getGoodsId());

        // 3. 唯品会链接直查 /vip/item_info2
        responseByPath.put("/vip/item_info2", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "data": [
                    {
                      "goodsId": "6918663350057259160",
                      "goodsName": "斯凯奇熊猫鞋",
                      "marketPrice": "599.00",
                      "vipPrice": "359.00",
                      "commissionRate": "10",
                      "commission": "35.90"
                    }
                  ]
                }
                """);
        CpsGoodsSearchRequest linkSearchReq = new CpsGoodsSearchRequest();
        linkSearchReq.setKeyword("https://m.vip.com/product-1710613684-6918663350057259160.html");
        linkSearchReq.setSearchField("link");
        CpsGoodsSearchResult directResult = vipClient.searchGoods(linkSearchReq, config);
        assertEquals("6918663350057259160", lastFormParamsByPath.get("/vip/item_info2").get("goodsIds"));
        assertEquals(1, directResult.getList().size());

        // 4. 商品 ID 转链 /vip/id_privilege
        responseByPath.put("/vip/id_privilege", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "data": {
                    "url": "https://t.vip.com/Avg4kZGyhW6",
                    "longUrl": "https://t.vip.com/redirect.php?url=long",
                    "deeplinkUrl": "vipshop://showGoodsDetail?pid=6918661798452982548",
                    "vipWxUrl": "pages/productDetail/productDetail?goodsId=6918661798452982548",
                    "itemInfo": {
                      "vipPrice": "193.00",
                      "commissionRate": "8",
                      "commission": "15.44"
                    }
                  }
                }
                """);
        CpsPromotionLinkRequest idLinkReq = new CpsPromotionLinkRequest();
        idLinkReq.setGoodsId("6918661798452982548");
        idLinkReq.setExternalId("c1122334455abc");
        CpsPromotionLinkResult idLinkResult = vipClient.generatePromotionLink(idLinkReq, config);
        Map<String, String> idLinkForm = lastFormParamsByPath.get("/vip/id_privilege");
        assertEquals("6918661798452982548", idLinkForm.get("id"));
        assertEquals("vip_chan_001", idLinkForm.get("chanTag"));
        assertEquals("c1122334455abc", idLinkForm.get("statParam"));
        assertEquals("https://t.vip.com/Avg4kZGyhW6", idLinkResult.getShortUrl());
        assertEquals("https://t.vip.com/redirect.php?url=long", idLinkResult.getLongUrl());
        assertEquals("vipshop://showGoodsDetail?pid=6918661798452982548", idLinkResult.getMobileUrl());
        assertEquals(new BigDecimal("193.00"), idLinkResult.getActualPrice());
        assertEquals(new BigDecimal("15.44"), idLinkResult.getCommissionAmount());
        assertEquals("pages/productDetail/productDetail?goodsId=6918661798452982548",
                idLinkResult.getExtraFields().get("vipWxUrl"));

        // 5. URL 转链 /vip/url_privilege
        responseByPath.put("/vip/url_privilege", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "data": {
                    "url": "https://t.vip.com/NqHXHCiW0s9",
                    "longUrl": "https://t.vip.com/redirect.php?url=long2"
                  }
                }
                """);
        CpsPromotionLinkRequest urlLinkReq = new CpsPromotionLinkRequest();
        urlLinkReq.setItemLink("https://m.vip.com/product-1710613684-6918661798452982548.html");
        urlLinkReq.setExternalId("c1122334455abc");
        CpsPromotionLinkResult urlLinkResult = vipClient.generatePromotionLink(urlLinkReq, config);
        assertEquals("https://t.vip.com/NqHXHCiW0s9", urlLinkResult.getShortUrl());
        assertEquals("https://m.vip.com/product-1710613684-6918661798452982548.html",
                lastFormParamsByPath.get("/vip/url_privilege").get("url"));

        // 6. 链接解析 /vip/viplink_check
        responseByPath.put("/vip/viplink_check", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "data": {
                    "goodsId": "6918723043060636495",
                    "linkType": "GOODS"
                  }
                }
                """);
        CpsContentParseResult parseResult = vipClient.parseContent(
                parseReq("vip", "https://t.vip.com/VJTjN4syzQA"), config);
        assertTrue(Boolean.TRUE.equals(parseResult.getSupported()));
        assertEquals("vip", parseResult.getPlatformCode());
        assertEquals("6918723043060636495", parseResult.getGoodsId());

        // 7. 订单查询 /vip/order_details2（更新时间维度、detailList 展开、售后与分页）
        responseByPath.put("/vip/order_details2", """
                {
                  "code": 200,
                  "msg": "请求成功【success】",
                  "total_results": 30,
                  "data": [
                    {
                      "orderSn": "21033012779787",
                      "status": 2,
                      "settled": 1,
                      "orderSubStatusName": "已结算",
                      "orderTime": 1617079230000,
                      "signTime": 1617252030000,
                      "settledTime": 1618375230000,
                      "lastUpdateTime": 1618375233000,
                      "channelTag": "vip_chan_001",
                      "pid": "vip_chan_001",
                      "statParam": "c1122334455abc",
                      "totalCost": "359.00",
                      "commission": "35.90",
                      "detailList": [
                        {
                          "goodsId": "6918663350057259160",
                          "sizeId": "6918663362518347928",
                          "goodsName": "斯凯奇老爹鞋",
                          "goodsThumb": "https://a.vpimg3.com/shoe.jpg",
                          "goodsCount": 1,
                          "goodsFinalPrice": "359.00",
                          "commissionRate": "10.00",
                          "commission": "35.90",
                          "brandStoreName": "斯凯奇",
                          "status": 2,
                          "afterSaleInfo": [
                            {
                              "afterSaleSn": "AS-001",
                              "afterSaleStatus": 3,
                              "afterSaleFinishTime": 1618375231000
                            }
                          ]
                        }
                      ]
                    }
                  ]
                }
                """);
        CpsOrderQueryRequest orderReq = new CpsOrderQueryRequest();
        orderReq.setStartTime("2021-03-30 12:00:00");
        orderReq.setEndTime("2021-03-30 13:00:00");
        orderReq.setQueryType(4);
        orderReq.setPageNo(1);
        orderReq.setPageSize(20);

        CpsOrderPageResult orderPage = vipClient.queryOrderPage(orderReq, config);
        Map<String, String> orderForm = lastFormParamsByPath.get("/vip/order_details2");
        assertNotNull(orderForm.get("updateTimeStart"));
        assertNotNull(orderForm.get("updateTimeEnd"));
        assertTrue(orderForm.get("updateTimeStart").matches("\\d{13}"), "唯品会订单接口时间参数必须为毫秒级时间戳");
        assertTrue(orderPage.isHasMore());
        assertEquals(2, orderPage.getNextPageNo());
        assertEquals(1, orderPage.getItems().size());
        CpsOrderDTO order = orderPage.getItems().get(0);
        assertEquals("21033012779787:6918663350057259160:6918663362518347928", order.getPlatformOrderId());
        assertEquals("21033012779787", order.getParentOrderId());
        assertEquals(4, order.getPlatformStatus());
        assertEquals(new BigDecimal("359.00"), order.getFinalPrice());
        assertEquals(new BigDecimal("35.90"), order.getCommissionAmount());
        assertEquals("vip_chan_001", order.getAdzoneId());
        assertEquals("c1122334455abc", order.getExternalId());
        assertEquals(1, order.getAfterSales().size());
        assertEquals("CANCELLED", order.getAfterSales().get(0).getStatus());

        // 8. 连接测试 /vip/goodsList
        assertTrue(vipClient.testConnection(config));
    }

    // ==================== 错误码分类、平台适配器路由与接入校验 ====================

    @Test
    @DisplayName("订单侠连接测试遇到已知错误码时应抛出安全脱敏的结构化异常")
    void connectionTestClassifiesKnownDingdanxiaErrorCodesSafely() {
        CpsVendorConfig config = CpsVendorConfig.builder()
                .appKey("bad-key-secret-value")
                .apiBaseUrl(baseUrl)
                .build();

        Map<Integer, String> expectedCodes = Map.of(
                4002, "DDX_APIKEY_INVALID",
                4008, "DDX_SIGNATURE_INVALID",
                4004, "DDX_PLAN_EXPIRED",
                4009, "DDX_QUOTA_EXCEEDED",
                4012, "DDX_IP_NOT_WHITELISTED",
                4013, "DDX_AUTH_EXPIRED",
                4014, "DDX_PID_INVALID"
        );
        for (Map.Entry<Integer, String> entry : expectedCodes.entrySet()) {
            responseByPath.put("/tbk/super_search_material",
                    "{\"code\":" + entry.getKey() + ",\"msg\":\"raw bad-key-secret-value error\"}");
            CpsVendorException ex = assertThrows(CpsVendorException.class,
                    () -> taobaoClient.testConnection(config));
            assertEquals(entry.getValue(), ex.getUpstreamCode());
            assertFalse(ex.getMessage().contains("bad-key-secret-value"));
        }
    }

    @Test
    @DisplayName("淘宝/京东/拼多多平台适配器、归因白名单与接入校验应正确集成订单侠")
    void adaptersFactoryAttributionAndOnboardingValidatorSupportDingdanxia() throws Exception {
        // 1. 归因白名单
        assertTrue(CpsPromotionAttributionService.supports("jd", "dingdanxia"));
        assertTrue(CpsPromotionAttributionService.supports("pdd", "dingdanxia"));
        assertTrue(CpsPromotionAttributionService.supports("vip", "dingdanxia"));
        assertFalse(CpsPromotionAttributionService.supports("taobao", "dingdanxia"));

        // 2. 工厂注册与适配器路由
        CpsPlatformClientFactory factory = mock(CpsPlatformClientFactory.class);
        CpsVendorConfig jdCfg = CpsVendorConfig.builder()
                .vendorCode("dingdanxia").platformCode("jd").appKey("k").apiBaseUrl(baseUrl).build();
        CpsVendorConfig pddCfg = CpsVendorConfig.builder()
                .vendorCode("dingdanxia").platformCode("pdd").appKey("k").apiBaseUrl(baseUrl).build();
        CpsVendorConfig tbCfg = CpsVendorConfig.builder()
                .vendorCode("dingdanxia").platformCode("taobao").appKey("k").apiBaseUrl(baseUrl).build();
        CpsVendorConfig vipCfg = CpsVendorConfig.builder()
                .vendorCode("dingdanxia").platformCode("vip").appKey("k").apiBaseUrl(baseUrl).build();

        when(factory.getActiveVendorClient("jd")).thenReturn(jdClient);
        when(factory.getActiveVendorConfig("jd")).thenReturn(jdCfg);
        when(factory.getActiveVendorClient("pdd")).thenReturn(pddClient);
        when(factory.getActiveVendorConfig("pdd")).thenReturn(pddCfg);
        when(factory.getActiveVendorClient("taobao")).thenReturn(taobaoClient);
        when(factory.getActiveVendorConfig("taobao")).thenReturn(tbCfg);
        when(factory.getActiveVendorClient("vip")).thenReturn(vipClient);
        when(factory.getActiveVendorConfig("vip")).thenReturn(vipCfg);

        responseByPath.put("/jd/get_jd_skuid", "{\"code\":200,\"data\":\"10086\",\"url\":\"https://item.jd.com/10086.html\"}");
        responseByPath.put("/pdd/url_convert", "{\"code\":200,\"data\":{\"goods_id\":\"20086\",\"url\":\"https://p.pinduoduo.com/x\"}}");
        responseByPath.put("/tbk/super_search_material", "{\"code\":200,\"data\":[]}");
        responseByPath.put("/vip/viplink_check", "{\"code\":200,\"data\":{\"goodsId\":\"30086\",\"linkType\":\"GOODS\"}}");

        JdPlatformClientAdapter jdAdapter = new JdPlatformClientAdapter();
        ReflectionTestUtils.setField(jdAdapter, "factory", factory);
        CpsContentParseResult jdParsed = jdAdapter.parseContent(parseReq("jd", "https://u.jd.com/x"));
        assertTrue(Boolean.TRUE.equals(jdParsed.getSupported()));
        assertEquals("10086", jdParsed.getGoodsId());

        PddPlatformClientAdapter pddAdapter = new PddPlatformClientAdapter();
        ReflectionTestUtils.setField(pddAdapter, "factory", factory);
        CpsContentParseResult pddParsed = pddAdapter.parseContent(parseReq("pdd", "https://p.pinduoduo.com/x"));
        assertTrue(Boolean.TRUE.equals(pddParsed.getSupported()));
        assertEquals("20086", pddParsed.getGoodsId());

        VipPlatformClientAdapter vipAdapter = new VipPlatformClientAdapter();
        ReflectionTestUtils.setField(vipAdapter, "factory", factory);
        CpsContentParseResult vipParsed = vipAdapter.parseContent(parseReq("vip", "https://t.vip.com/x"));
        assertTrue(Boolean.TRUE.equals(vipParsed.getSupported()));
        assertEquals("30086", vipParsed.getGoodsId());

        TaobaoPlatformClientAdapter tbAdapter = new TaobaoPlatformClientAdapter();
        ReflectionTestUtils.setField(tbAdapter, "factory", factory);
        assertTrue(tbAdapter.testConnection());

        // 3. 接入校验器：合法的订单侠配置应通过，域名不匹配应被拦截
        CpsPlatformClientFactory realFactory = new CpsPlatformClientFactory();
        ReflectionTestUtils.setField(realFactory, "vendorClients", List.of(taobaoClient, jdClient, pddClient, vipClient));
        realFactory.init();

        CpsPlatformOnboardingValidator validator = new CpsPlatformOnboardingValidator(realFactory, new ObjectMapper());
        CpsPlatformOnboardingPayload validPayload = buildOnboardingPayload("taobao", "dingdanxia", "https://api.tbk.dingdanxia.com");
        assertTrue(validator.validate(validPayload).isSuccess());

        CpsPlatformOnboardingPayload validVipPayload = buildOnboardingPayload("vip", "dingdanxia", "https://api.tbk.dingdanxia.com");
        assertTrue(validator.validate(validVipPayload).isSuccess());

        CpsPlatformOnboardingPayload mismatchedHostPayload = buildOnboardingPayload("taobao", "dingdanxia", "https://v2.api.haodanku.com");
        assertFalse(validator.validate(mismatchedHostPayload).isSuccess());
    }

    private CpsContentParseRequest parseReq(String platformCode, String content) {
        CpsContentParseRequest req = new CpsContentParseRequest();
        req.setPlatformCode(platformCode);
        req.setOriginalContent(content);
        return req;
    }

    private CpsPlatformOnboardingPayload buildOnboardingPayload(String platformCode, String vendorCode, String apiBaseUrl) {
        CpsPlatformSaveReqVO platform = new CpsPlatformSaveReqVO();
        platform.setPlatformCode(platformCode);
        platform.setPlatformName("淘宝联盟");

        CpsOnboardingVendor vendor = new CpsOnboardingVendor();
        vendor.setVendorCode(vendorCode);
        vendor.setVendorName("订单侠");
        vendor.setVendorType("aggregator");
        vendor.setPlatformCode(platformCode);
        vendor.setAppKey("ddx-apikey");
        vendor.setApiBaseUrl(apiBaseUrl);
        vendor.setStatus(1);

        CpsOnboardingAdzone adzone = new CpsOnboardingAdzone();
        adzone.setPlatformCode(platformCode);
        adzone.setAdzoneId("mm_100_200_300");
        adzone.setAdzoneName("默认推广位");
        adzone.setAdzoneType("general");
        adzone.setRelationType("general");
        adzone.setIsDefault(1);
        adzone.setStatus(1);

        CpsOnboardingRebateRule rebateRule = new CpsOnboardingRebateRule();
        rebateRule.setPlatformCode(platformCode);
        rebateRule.setRebateRate(new BigDecimal("50"));
        rebateRule.setPriority(0);
        rebateRule.setStatus(1);

        CpsPlatformOnboardingPayload payload = new CpsPlatformOnboardingPayload();
        payload.setPlatform(platform);
        payload.setPrimaryVendorCode(vendorCode);
        payload.setVendors(List.of(vendor));
        payload.setAdzones(List.of(adzone));
        payload.setRuntimeDefaultAdzoneId("mm_100_200_300");
        payload.setRebateRules(List.of(rebateRule));
        return payload;
    }

    private Map<String, String> parseFormBody(String body) {
        Map<String, String> map = new LinkedHashMap<>();
        if (body == null || body.isBlank()) {
            return map;
        }
        for (String pair : body.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.put(k, v);
            }
        }
        return map;
    }

    private void verifySignature(Map<String, String> formParams, String token) {
        TreeMap<String, String> sorted = new TreeMap<>();
        formParams.forEach((k, v) -> {
            if (!"signature".equals(k)) {
                sorted.put(k, v);
            }
        });
        StringBuilder sb = new StringBuilder();
        sorted.forEach((k, v) -> sb.append(k).append('=').append(v).append('&'));
        sb.append("token=").append(token);
        assertEquals(DigestUtil.md5Hex(sb.toString()), formParams.get("signature"));
    }

}
