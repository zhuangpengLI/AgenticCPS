package com.qiji.cps.module.cps.client.zhetaoke;

import com.qiji.cps.module.cps.client.CpsVendorCapability;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.service.goods.CpsPromotionAttributionService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 折淘客 / 折京客 7 平台（淘宝、京东、拼多多、唯品会、抖音、饿了么、美团）离线集成与契约测试。
 */
class ZhetaokeVendorClientsTest {

    private HttpServer server;
    private String baseUrl;
    private final Map<String, String> responseByPath = new ConcurrentHashMap<>();
    private final Map<String, Map<String, String>> lastParamsByPath = new ConcurrentHashMap<>();
    private final AtomicReference<String> lastMethod = new AtomicReference<>();

    private final ZtkTaobaoVendorClient taobaoClient = new ZtkTaobaoVendorClient();
    private final ZtkJdVendorClient jdClient = new ZtkJdVendorClient();
    private final ZtkPddVendorClient pddClient = new ZtkPddVendorClient();
    private final ZtkVipVendorClient vipClient = new ZtkVipVendorClient();
    private final ZtkDouyinVendorClient douyinClient = new ZtkDouyinVendorClient();
    private final ZtkElemeVendorClient elemeClient = new ZtkElemeVendorClient();
    private final ZtkMeituanVendorClient meituanClient = new ZtkMeituanVendorClient();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            lastMethod.set(exchange.getRequestMethod());
            String path = exchange.getRequestURI().getPath();
            String query = exchange.getRequestURI().getRawQuery();
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> merged = new LinkedHashMap<>();
            merged.putAll(parseParams(query));
            merged.putAll(parseParams(body));
            lastParamsByPath.put(path, merged);

            String responseJson = responseByPath.getOrDefault(path, "{\"status\":404,\"content\":\"not found\"}");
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

    private Map<String, String> parseParams(String raw) {
        Map<String, String> map = new LinkedHashMap<>();
        if (raw == null || raw.isBlank()) {
            return map;
        }
        for (String pair : raw.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.put(k, v);
            }
        }
        return map;
    }

    // ==================== 1. 多集群端口路由与配置契约 ====================

    @Test
    @DisplayName("多集群端口路由：淘宝:10003搜索/:10001工具商，折京客:20000商品库/:10001转链，并支持extraConfig覆写")
    void multiClusterRoutingAndConfigSchema() {
        CpsVendorConfig tbOfficial = CpsVendorConfig.builder()
                .appKey("ztk-key")
                .authToken("tb-sid-1")
                .apiBaseUrl("https://api.zhetaoke.com:10001/")
                .build();
        assertTrue(taobaoClient.getConfigSchema().validate(tbOfficial).isValid());
        assertEquals("https://api.zhetaoke.com:10001",
                taobaoClient.resolveApiBaseUrl(ZtkTaobaoVendorClient.SEARCH_QUANWANG_PATH, tbOfficial));
        assertEquals("https://api.zhetaoke.com:10001",
                taobaoClient.resolveApiBaseUrl(ZtkTaobaoVendorClient.LINK_ID_PATH, tbOfficial));

        CpsVendorConfig jdOfficial = CpsVendorConfig.builder()
                .appKey("ztk-key")
                .apiBaseUrl("https://api.zhetaoke.com:10001")
                .build();
        assertEquals("http://api.zhetaoke.com:20000",
                jdClient.resolveApiBaseUrl(ZtkJdVendorClient.ZJK_SEARCH_QUANWANG_PATH, jdOfficial));
        assertEquals("http://api.zhetaoke.com:20000",
                jdClient.resolveApiBaseUrl(ZtkJdVendorClient.ZJK_TYPE_ONE_PATH, jdOfficial));
        assertEquals("https://api.zhetaoke.com:10001",
                jdClient.resolveApiBaseUrl(ZtkJdVendorClient.JD_PROMOTION_LINK_PATH, jdOfficial));

        CpsVendorConfig overrideConfig = CpsVendorConfig.builder()
                .appKey("ztk-key")
                .apiBaseUrl("https://api.zhetaoke.com:10001")
                .extraConfig(Map.of("zjkApiBaseUrl", "https://custom-zjk.example.com:20443/"))
                .build();
        assertEquals("https://custom-zjk.example.com:20443",
                jdClient.resolveApiBaseUrl(ZtkJdVendorClient.ZJK_SEARCH_QUANWANG_PATH, overrideConfig));

        // 本地回环地址不被官方端口改写
        CpsVendorConfig localConfig = CpsVendorConfig.builder().appKey("ztk-key").apiBaseUrl(baseUrl).build();
        assertEquals(baseUrl, taobaoClient.resolveApiBaseUrl(ZtkTaobaoVendorClient.SEARCH_QUANWANG_PATH, localConfig));
        assertEquals(baseUrl, jdClient.resolveApiBaseUrl(ZtkJdVendorClient.ZJK_SEARCH_QUANWANG_PATH, localConfig));
    }

    // ==================== 2. 淘宝全链路 ====================

    @Test
    @DisplayName("淘宝：搜索、分类、ID/口令高佣转链、解析、订单分页、维权查询与错误码分类")
    void taobaoFullFlow() {
        CpsVendorConfig config = CpsVendorConfig.builder()
                .appKey("ztk-tb-key")
                .authToken("sid-tb-88")
                .defaultAdzoneId("mm_100_200_300")
                .apiBaseUrl(baseUrl)
                .build();

        responseByPath.put(ZtkTaobaoVendorClient.SEARCH_QUANWANG_PATH, """
                {"status":200,"content":[{"tao_id":"673981878045","tao_title":"蓝牙耳机降噪","pict_url":"//img.alicdn.com/a.jpg",
                "size":"199.00","quanhou_jiage":"129.00","coupon_info_money":"70.00","tkrate3":"15.5","tkfee3":"20.00",
                "volume":"3200","shop_title":"旗舰店","user_type":"1","item_url":"https://item.taobao.com/item.htm?id=673981878045"}]}
                """);
        responseByPath.put(ZtkTaobaoVendorClient.TYPE_ONE_PATH, """
                {"status":200,"type":[{"cid":"1","name":"女装"},{"cid":"2","name":"数码"}]}
                """);
        responseByPath.put(ZtkTaobaoVendorClient.LINK_ID_PATH, """
                {"status":200,"content":[{"tao_id":"673981878045","shorturl":"https://s.click.taobao.com/abc",
                "coupon_click_url":"https://uland.taobao.com/coupon/edetail?e=xyz","tkl":"￥AbCdEf123￥",
                "quanhou_jiage":"129.00","tkrate3":"15.5","tkfee3":"20.00","coupon_info":"满150减70"}]}
                """);
        responseByPath.put(ZtkTaobaoVendorClient.PARSE_ITEM_ID_PATH, """
                {"status":200,"content":[{"item_id":"673981878045","title":"蓝牙耳机降噪","item_url":"https://item.taobao.com/item.htm?id=673981878045"}]}
                """);
        responseByPath.put(ZtkTaobaoVendorClient.ORDER_QUERY_PATH, """
                {"tbk_sc_order_details_get_response":{"data":{"has_next":true,"position_index":"pos_99",
                "results":{"publisher_order_dto":[{"trade_id":"TB001","trade_parent_id":"TBP001","item_id":"673981878045",
                "item_title":"蓝牙耳机","alipay_total_price":"129.00","pub_share_pre_fee":"20.00","total_commission_rate":"15.5",
                "tk_status":12,"tk_create_time":"2026-12-01 10:00:00","tk_paid_time":"2026-12-01 10:01:00",
                "modified_time":"2026-12-01 10:02:00","special_id":"sp-7","relation_id":"rel-8","adzone_id":"300"}]}}}}
                """);
        responseByPath.put(ZtkTaobaoVendorClient.REFUND_QUERY_PATH, """
                {"tbk_relation_refund_response":{"result":{"data":{"total_count":1,
                "results":{"result":[{"tb_trade_id":"TB001","tb_trade_parent_id":"TBP001","tb_auction_title":"蓝牙耳机",
                "refund_fee":"129.00","tb_auction_commission_fee":"20.00","modified_time":"2026-12-02 09:00:00","special_id":"sp-7"}]}}}}}
                """);

        // 搜索
        CpsGoodsSearchRequest searchReq = new CpsGoodsSearchRequest();
        searchReq.setKeyword("蓝牙耳机");
        searchReq.setHasCoupon(1);
        searchReq.setTmallOnly(true);
        CpsGoodsSearchResult searchRes = taobaoClient.searchGoods(searchReq, config);
        assertEquals(1, searchRes.getList().size());
        assertEquals("673981878045", searchRes.getList().get(0).getGoodsId());
        assertEquals("https://img.alicdn.com/a.jpg", searchRes.getList().get(0).getMainPic());
        assertEquals("ztk-tb-key", lastParamsByPath.get(ZtkTaobaoVendorClient.SEARCH_QUANWANG_PATH).get("appkey"));
        assertEquals("sid-tb-88", lastParamsByPath.get(ZtkTaobaoVendorClient.SEARCH_QUANWANG_PATH).get("sid"));

        // 分类 & 连接测试
        List<CpsGoodsSelectionOption> cats = taobaoClient.fetchCategories(config);
        assertEquals(2, cats.size());
        assertTrue(taobaoClient.testConnection(config));

        // 转链归因
        CpsPromotionLinkRequest linkReq = new CpsPromotionLinkRequest();
        linkReq.setGoodsId("673981878045");
        linkReq.setSpecialId("sp-7");
        linkReq.setRelationId("rel-8");
        CpsPromotionLinkResult linkRes = taobaoClient.generatePromotionLink(linkReq, config);
        assertNotNull(linkRes);
        assertEquals("https://s.click.taobao.com/abc", linkRes.getShortUrl());
        assertEquals("￥AbCdEf123￥", linkRes.getTpwd());
        assertEquals("sp-7", lastParamsByPath.get(ZtkTaobaoVendorClient.LINK_ID_PATH).get("special_id"));
        assertEquals("rel-8", lastParamsByPath.get(ZtkTaobaoVendorClient.LINK_ID_PATH).get("relation_id"));

        // 口令解析
        CpsContentParseRequest parseReq = new CpsContentParseRequest();
        parseReq.setOriginalContent("￥AbCdEf123￥");
        CpsContentParseResult parseRes = taobaoClient.parseContent(parseReq, config);
        assertTrue(Boolean.TRUE.equals(parseRes.getSupported()));
        assertEquals("673981878045", parseRes.getGoodsId());

        // 订单分页 & 维权分页
        CpsOrderQueryRequest orderReq = new CpsOrderQueryRequest();
        orderReq.setStartTime("2026-12-01 10:00:00");
        orderReq.setEndTime("2026-12-01 12:00:00");
        CpsOrderPageResult orderPage = taobaoClient.queryOrderPage(orderReq, config);
        assertEquals(1, orderPage.getItems().size());
        assertTrue(orderPage.isHasMore());
        assertEquals("pos_99", orderPage.getNextCursor());
        assertEquals("sp-7", orderPage.getItems().get(0).getSpecialId());

        CpsOrderPageResult refundPage = taobaoClient.queryRefundPage(orderReq, config);
        assertEquals(1, refundPage.getItems().size());
        assertEquals(12900L, refundPage.getItems().get(0).getRefundAmountCent());
        assertFalse(refundPage.isHasMore());

        // 错误码分类
        responseByPath.put(ZtkTaobaoVendorClient.TYPE_ONE_PATH, "{\"status\":300,\"content\":\"appkey无效\"}");
        CpsVendorException ex = assertThrows(CpsVendorException.class, () -> taobaoClient.testConnection(config));
        assertEquals("ZTK_APPKEY_INVALID", ex.getUpstreamCode());
    }

    // ==================== 3. 京东（兼容折京客）全链路 ====================

    @Test
    @DisplayName("京东/折京客：折京客搜索与分类、POST转链(materialId/couponUrl无重复编码)、订单行与联盟订单兼容")
    void jdZhejingkeFullFlow() {
        CpsVendorConfig config = CpsVendorConfig.builder()
                .appKey("ztk-jd-key")
                .defaultAdzoneId("300123")
                .apiBaseUrl(baseUrl)
                .extraConfig(Map.of(
                        "unionId", "100200300",
                        "jdAppKey", "jd-app-k",
                        "jdAppSecret", "jd-app-s"))
                .build();

        responseByPath.put(ZtkJdVendorClient.ZJK_SEARCH_QUANWANG_PATH, """
                {"status":200,"content":[{"tao_id":"100012043978","title":"京东自营键盘","pict_url":"https://img14.360buyimg.com/a.jpg",
                "size":"299.00","quanhou_jiage":"249.00","coupon_info_money":"50.00","tkrate3":"8.0","tkfee3":"19.92",
                "volume":"1200","shop_title":"京东自营旗舰店","user_type":"1","item_url":"https://item.jd.com/100012043978.html"}]}
                """);
        responseByPath.put(ZtkJdVendorClient.ZJK_TYPE_ONE_PATH, """
                {"status":200,"type":[{"cid":"10","name":"电脑办公"}]}
                """);
        responseByPath.put(ZtkJdVendorClient.JD_PROMOTION_LINK_PATH, """
                {"jd_union_open_promotion_byunionid_get_response":{"code":"0","result":"{\\"code\\":200,\\"data\\":{\\"shortURL\\":\\"https://u.jd.com/s123\\",\\"clickURL\\":\\"https://union-click.jd.com/long123\\"}}"}}
                """);
        responseByPath.put(ZtkJdVendorClient.JD_DETAIL_PATH, """
                {"status":200,"content":[{"skuId":"100012043978","goodsName":"京东自营键盘","materialUrl":"https://item.jd.com/100012043978.html"}]}
                """);
        responseByPath.put(ZtkJdVendorClient.JD_ORDER_ROW_QUERY_PATH, """
                {"jd_union_open_order_row_query_responce":{"queryResult":"{\\"code\\":200,\\"hasMore\\":false,\\"data\\":[{\\"id\\":\\"JDROW1\\",\\"orderId\\":\\"JD1001\\",\\"skuId\\":\\"100012043978\\",\\"skuName\\":\\"京东自营键盘\\",\\"validCode\\":17,\\"payMonth\\":\\"20260120\\",\\"actualCosPrice\\":249.00,\\"actualFee\\":19.92,\\"commissionRate\\":8.0,\\"skuNum\\":1,\\"orderTime\\":\\"2026-01-01 10:00:00\\",\\"finishTime\\":\\"2026-01-05 10:00:00\\",\\"modifyTime\\":\\"2026-01-05 10:05:00\\",\\"positionId\\":\\"300123\\",\\"subUnionId\\":\\"member_99\\"}]}"}}
                """);

        // 折京客搜索与分类
        CpsGoodsSearchRequest searchReq = new CpsGoodsSearchRequest();
        searchReq.setKeyword("键盘");
        CpsGoodsSearchResult searchRes = jdClient.searchGoods(searchReq, config);
        assertEquals(1, searchRes.getList().size());
        assertEquals("100012043978", searchRes.getList().get(0).getGoodsId());
        assertEquals("100200300", lastParamsByPath.get(ZtkJdVendorClient.ZJK_SEARCH_QUANWANG_PATH).get("unionId"));
        assertEquals(1, jdClient.fetchCategories(config).size());
        assertTrue(jdClient.testConnection(config));

        // POST 转链（验证单次编码，解码后与原始 URL 完全一致）
        CpsPromotionLinkRequest linkReq = new CpsPromotionLinkRequest();
        linkReq.setItemLink("https://item.jd.com/100012043978.html?a=1&b=2");
        linkReq.setCouponUrl("https://coupon.m.jd.com/coupons/show.action?key=k1&roleId=r1");
        linkReq.setExternalId("member_99");
        CpsPromotionLinkResult linkRes = jdClient.generatePromotionLink(linkReq, config);
        assertEquals("POST", lastMethod.get());
        assertEquals("https://u.jd.com/s123", linkRes.getShortUrl());
        assertEquals("https://union-click.jd.com/long123", linkRes.getLongUrl());
        assertEquals("https://item.jd.com/100012043978.html?a=1&b=2",
                lastParamsByPath.get(ZtkJdVendorClient.JD_PROMOTION_LINK_PATH).get("materialId"));
        assertEquals("https://coupon.m.jd.com/coupons/show.action?key=k1&roleId=r1",
                lastParamsByPath.get(ZtkJdVendorClient.JD_PROMOTION_LINK_PATH).get("couponUrl"));
        assertEquals("member_99", lastParamsByPath.get(ZtkJdVendorClient.JD_PROMOTION_LINK_PATH).get("subUnionId"));

        // 订单行查询（validCode=17 + 历史 payMonth => 已结算 status=3）
        CpsOrderQueryRequest orderReq = new CpsOrderQueryRequest();
        orderReq.setStartTime("2026-01-01 00:00:00");
        orderReq.setEndTime("2026-01-05 23:59:59");
        CpsOrderPageResult orderPage = jdClient.queryOrderPage(orderReq, config);
        assertEquals(1, orderPage.getItems().size());
        assertEquals(3, orderPage.getItems().get(0).getPlatformStatus());
        assertEquals("member_99", orderPage.getItems().get(0).getExternalId());
        assertFalse(orderPage.isHasMore());

        // 解析链接
        CpsContentParseRequest parseReq = new CpsContentParseRequest();
        parseReq.setOriginalContent("https://item.jd.com/100012043978.html");
        CpsContentParseResult parseRes = jdClient.parseContent(parseReq, config);
        assertTrue(Boolean.TRUE.equals(parseRes.getSupported()));
        assertEquals("100012043978", parseRes.getGoodsId());
    }

    // ==================== 4. 拼多多 / 唯品会 / 抖音 / 饿了么 / 美团 5 平台全链路 ====================

    @Test
    @DisplayName("拼多多：搜索、类目、转链(custom_parameters归因)与增量订单分页")
    void pddFullFlow() {
        CpsVendorConfig config = CpsVendorConfig.builder()
                .appKey("ztk-key")
                .defaultAdzoneId("9747210_128134481")
                .apiBaseUrl(baseUrl)
                .extraConfig(Map.of("pddAppKey", "pdd-k", "pddAppSecret", "pdd-s"))
                .build();
        responseByPath.put(ZtkPddVendorClient.SEARCH_PATH, """
                {"goods_search_response":{"total_count":1,"goods_list":[{"goods_id":453581732819,"goods_sign":"E9_abc",
                "goods_name":"抽纸整箱","goods_thumbnail_url":"https://img.pddpic.com/1.jpg","min_group_price":2990,
                "coupon_discount":500,"promotion_rate":150,"mall_name":"纸品旗舰店","sales_tip":"1.2万+"}]}}
                """);
        responseByPath.put(ZtkPddVendorClient.CATS_PATH, """
                {"goods_cats_get_response":{"goods_cats_list":[{"cat_id":1,"cat_name":"百货"}]}}
                """);
        responseByPath.put(ZtkPddVendorClient.LINK_PATH, """
                {"goods_zs_unit_generate_response":{"mobile_short_url":"https://p.pinduoduo.com/QpD0PmVF",
                "url":"https://mobile.yangkeduo.com/duo_coupon_landing.html?goods_id=453581732819"}}
                """);
        responseByPath.put(ZtkPddVendorClient.ORDER_PATH, """
                {"order_list_get_response":{"total_count":1,"order_list":[{"order_sn":"PDD-001","goods_id":453581732819,
                "goods_name":"抽纸整箱","order_amount":2490,"promotion_rate":150,"promotion_amount":373,"order_status":5,
                "order_create_time":1764547200,"order_pay_time":1764547260,"order_settle_time":1764633600,
                "order_modify_at":1764633600,"p_id":"9747210_128134481","custom_parameters":"{\\"uid\\":\\"u88\\",\\"sid\\":\\"\\"}"}]}}
                """);

        CpsGoodsSearchRequest req = new CpsGoodsSearchRequest();
        req.setKeyword("抽纸");
        CpsGoodsSearchResult res = pddClient.searchGoods(req, config);
        assertEquals(1, res.getList().size());
        assertEquals(new BigDecimal("24.90"), res.getList().get(0).getActualPrice());
        assertEquals(new BigDecimal("15.00"), res.getList().get(0).getCommissionRate());
        assertEquals(1, pddClient.fetchCategories(config).size());
        assertTrue(pddClient.testConnection(config));

        CpsPromotionLinkRequest linkReq = new CpsPromotionLinkRequest();
        linkReq.setGoodsSign("E9_abc");
        linkReq.setExternalId("u88");
        CpsPromotionLinkResult linkRes = pddClient.generatePromotionLink(linkReq, config);
        assertEquals("https://p.pinduoduo.com/QpD0PmVF", linkRes.getShortUrl());
        assertEquals("{\"uid\":\"u88\",\"sid\":\"\"}", lastParamsByPath.get(ZtkPddVendorClient.LINK_PATH).get("custom_parameters"));

        CpsOrderQueryRequest orderReq = new CpsOrderQueryRequest();
        orderReq.setStartTime("2026-12-01 00:00:00");
        orderReq.setEndTime("2026-12-02 00:00:00");
        CpsOrderPageResult orderPage = pddClient.queryOrderPage(orderReq, config);
        assertEquals(1, orderPage.getItems().size());
        assertEquals(3, orderPage.getItems().get(0).getPlatformStatus());
        assertEquals("u88", orderPage.getItems().get(0).getExternalId());
    }

    @Test
    @DisplayName("唯品会：搜索、转链(chanTag/statParam)、详情V2解析与订单查询")
    void vipFullFlow() {
        CpsVendorConfig config = CpsVendorConfig.builder()
                .appKey("ztk-key").authToken("vip-sid").defaultAdzoneId("chan1").apiBaseUrl(baseUrl).build();
        responseByPath.put(ZtkVipVendorClient.SEARCH_PATH, """
                {"returnCode":"0","result":{"total":1,"goodsInfoList":[{"goodsId":"6918901004295698011","goodsName":"篮球鞋",
                "marketPrice":"339.00","vipPrice":"179.00","commissionRate":"3","commission":"5.37","brandName":"乔丹"}]}}
                """);
        responseByPath.put(ZtkVipVendorClient.LINK_PATH, """
                {"returnCode":"0","result":{"urlInfoList":[{"noEvokeUrl":"https://t.vip.com/mlCYWuKuVNA?wq=1","longUrl":"https://t.vip.com/long"}]}}
                """);
        responseByPath.put(ZtkVipVendorClient.ORDER_PATH, """
                {"returnCode":"0","result":{"total":1,"orderInfoList":[{"orderSn":"VIP-1","status":2,"settled":1,"totalCost":"179.00",
                "commission":"5.37","orderTime":"1764547200000","settledTime":"1764633600000","statParam":"u_vip",
                "detailList":[{"goodsId":"6918901004295698011","goodsName":"篮球鞋","commissionRate":"3","goodsCount":1}]}]}}
                """);
        responseByPath.put(ZtkVipVendorClient.AUTH_INFO_PATH, "{\"status\":200,\"content\":[]}");

        CpsGoodsSearchRequest req = new CpsGoodsSearchRequest();
        req.setKeyword("篮球鞋");
        assertEquals(1, vipClient.searchGoods(req, config).getList().size());
        assertTrue(vipClient.testConnection(config));

        CpsPromotionLinkRequest linkReq = new CpsPromotionLinkRequest();
        linkReq.setGoodsId("6918901004295698011");
        linkReq.setExternalId("u_vip");
        assertEquals("https://t.vip.com/mlCYWuKuVNA?wq=1", vipClient.generatePromotionLink(linkReq, config).getShortUrl());

        CpsOrderQueryRequest orderReq = new CpsOrderQueryRequest();
        orderReq.setStartTime("2026-12-01 00:00:00");
        orderReq.setEndTime("2026-12-02 00:00:00");
        CpsOrderPageResult orderPage = vipClient.queryOrderPage(orderReq, config);
        assertEquals(1, orderPage.getItems().size());
        assertEquals(3, orderPage.getItems().get(0).getPlatformStatus());
        assertEquals("u_vip", orderPage.getItems().get(0).getExternalId());
    }

    @Test
    @DisplayName("抖音、饿了么、美团：搜索/转链/口令解析与联盟订单查询")
    void douyinElemeMeituanFlows() {
        CpsVendorConfig config = CpsVendorConfig.builder()
                .appKey("ztk-key").authToken("ztk-sid").apiBaseUrl(baseUrl).build();

        // 抖音
        responseByPath.put(ZtkDouyinVendorClient.SEARCH_PATH, """
                {"code":0,"data":{"total":1,"products":[{"product_id":"35001","title":"抖音爆款保温杯","cover":"https://p.dy.com/1.jpg",
                "price":5900,"coupon_price":3900,"cos_ratio":1200,"cos_fee":468,"sales":880,"shop_name":"好物店"}]}}
                """);
        responseByPath.put(ZtkDouyinVendorClient.LINK_PATH, """
                {"code":0,"data":{"dy_zlink":"https://z.douyin.com/abc","dy_password":"抖口令XYZ"}}
                """);
        responseByPath.put(ZtkDouyinVendorClient.PARSE_PATH, """
                {"code":0,"data":{"command_info":{"product_info":{"product_id":"35001","title":"抖音爆款保温杯","detail_url":"https://haohuo.jinritemai.com/views/product/item2?id=35001"}}}}
                """);
        responseByPath.put(AbstractZtkVendorClient.LIANMENG_ORDER_PATH, """
                {"status":200,"content":[{"orderid":"LM001","smstitle":"抖音/饿了么订单","payprice":"39.00","profit":"4.68",
                "is_jiesuan":"1","status":"8","paytime":"2026/12/01 12:00:00","jiesuan_time":"2026/12/02 12:00:00","customer_id_ztk":"10086"}]}
                """);
        responseByPath.put(ZtkDouyinVendorClient.ACTIVITY_LIST_PATH, "{\"code\":0,\"data\":{\"activity_list\":[]}}");

        CpsGoodsSearchRequest dySearch = new CpsGoodsSearchRequest();
        dySearch.setKeyword("保温杯");
        assertEquals(1, douyinClient.searchGoods(dySearch, config).getList().size());
        assertTrue(douyinClient.testConnection(config));

        CpsPromotionLinkRequest dyLink = new CpsPromotionLinkRequest();
        dyLink.setGoodsId("35001");
        dyLink.setExternalId("dy_u1");
        assertEquals("https://z.douyin.com/abc", douyinClient.generatePromotionLink(dyLink, config).getShortUrl());

        CpsContentParseRequest dyParse = new CpsContentParseRequest();
        dyParse.setOriginalContent("抖口令XYZ");
        assertEquals("35001", douyinClient.parseContent(dyParse, config).getGoodsId());

        CpsOrderQueryRequest orderReq = new CpsOrderQueryRequest();
        orderReq.setStartTime("2026-12-01 00:00:00");
        orderReq.setEndTime("2026-12-02 00:00:00");
        CpsOrderPageResult dyOrders = douyinClient.queryOrderPage(orderReq, config);
        assertEquals("9", lastParamsByPath.get(AbstractZtkVendorClient.LIANMENG_ORDER_PATH).get("san_pingtai_id"));
        assertEquals("10086", dyOrders.getItems().get(0).getExternalId());

        // 饿了么（淘宝闪购）
        assertFalse(elemeClient.getCapabilities().contains(CpsVendorCapability.GOODS_SEARCH));
        responseByPath.put(ZtkElemeVendorClient.LINK_PATH, """
                {"alibaba_alsc_union_eleme_promotion_officialactivity_get_response":{"data":{"link":{"h5_short_link":"https://u.ele.me/Rel9JsB9","h5_url":"https://fc.ele.me/a/123"}}}}
                """);
        CpsPromotionLinkRequest eleReq = new CpsPromotionLinkRequest();
        eleReq.setGoodsId("10144");
        eleReq.setExternalId("user_998877");
        assertEquals("https://u.ele.me/Rel9JsB9", elemeClient.generatePromotionLink(eleReq, config).getShortUrl());
        assertEquals("998877", lastParamsByPath.get(ZtkElemeVendorClient.LINK_PATH).get("customer_id"));
        CpsOrderPageResult eleOrders = elemeClient.queryOrderPage(orderReq, config);
        assertEquals("8", lastParamsByPath.get(AbstractZtkVendorClient.LIANMENG_ORDER_PATH).get("san_pingtai_id"));
        assertEquals(3, eleOrders.getItems().get(0).getPlatformStatus());

        // 美团
        responseByPath.put(ZtkMeituanVendorClient.SEARCH_PATH, """
                {"code":0,"data":[{"brandInfo":{"brandName":"茶百道"},"commissionInfo":{"commissionPercent":"1000"},
                "couponPackDetail":{"skuViewId":"SKU_MT_1","name":"双杯酸奶套餐券","originalPrice":"36.00","sellPrice":"19.90","saleVolume":"10000+"}}]}
                """);
        responseByPath.put(ZtkMeituanVendorClient.LINK_PATH, """
                {"status":0,"des":"推广链接生成成功","data":"https://click.meituan.com/t?t=1&c=1"}
                """);
        responseByPath.put(ZtkMeituanVendorClient.ORDER_PATH, """
                {"status":200,"content":[{"orderid":"MT001","smstitle":"茶百道","payprice":"19.90","profit":"1.99",
                "status":"1","paytime":"2026/12/01 12:30:00","customer_id_ztk":"556677"}]}
                """);

        CpsGoodsSearchRequest mtSearch = new CpsGoodsSearchRequest();
        mtSearch.setKeyword("茶百道");
        CpsGoodsSearchResult mtRes = meituanClient.searchGoods(mtSearch, config);
        assertEquals(1, mtRes.getList().size());
        assertEquals(new BigDecimal("10.00"), mtRes.getList().get(0).getCommissionRate());

        CpsPromotionLinkRequest mtLink = new CpsPromotionLinkRequest();
        mtLink.setGoodsId("529");
        mtLink.setExternalId("m_556677");
        assertEquals("https://click.meituan.com/t?t=1&c=1", meituanClient.generatePromotionLink(mtLink, config).getShortUrl());
        assertEquals("556677", lastParamsByPath.get(ZtkMeituanVendorClient.LINK_PATH).get("customer_id"));

        CpsOrderPageResult mtOrders = meituanClient.queryOrderPage(orderReq, config);
        assertEquals(1, mtOrders.getItems().size());
        assertEquals("556677", mtOrders.getItems().get(0).getExternalId());

        // 归因服务契约
        assertTrue(CpsPromotionAttributionService.supports("jd", "zhetaoke"));
        assertTrue(CpsPromotionAttributionService.supports("pdd", "zhetaoke"));
        assertTrue(CpsPromotionAttributionService.supports("vip", "zhetaoke"));
        assertTrue(CpsPromotionAttributionService.supports("douyin", "zhetaoke"));
        assertTrue(CpsPromotionAttributionService.supports("meituan", "zhetaoke"));
    }

}
