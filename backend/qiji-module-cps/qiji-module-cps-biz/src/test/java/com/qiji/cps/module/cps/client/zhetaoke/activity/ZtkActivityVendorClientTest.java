package com.qiji.cps.module.cps.client.zhetaoke.activity;

import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkRequest;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkResult;
import com.qiji.cps.module.cps.client.dto.CpsThirdPartyActivity;
import com.qiji.cps.module.cps.client.dto.CpsThirdPartyActivityRequest;
import com.qiji.cps.module.cps.client.dto.CpsThirdPartyPage;
import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 折淘客官方活动与实时线报同步适配器测试。
 */
class ZtkActivityVendorClientTest {

    private HttpServer server;
    private String baseUrl;
    private final Map<String, String> responseByKey = new ConcurrentHashMap<>();
    private final AtomicInteger xianbaoCalls = new AtomicInteger();

    private final ZtkActivityVendorClient activityClient = new ZtkActivityVendorClient();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String query = exchange.getRequestURI().getRawQuery();
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> params = new LinkedHashMap<>();
            params.putAll(parseParams(query));
            params.putAll(parseParams(body));

            if (ZtkActivityVendorClient.XIANBAO_LIST_PATH.equals(path)) {
                xianbaoCalls.incrementAndGet();
            }
            String key = ZtkActivityVendorClient.ACTIVITY_LIST_PATH.equals(path) && params.containsKey("type")
                    ? path + "?type=" + params.get("type")
                    : path;
            String responseJson = responseByKey.getOrDefault(key,
                    responseByKey.getOrDefault(path, "{\"status\":200,\"content\":[]}"));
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
                map.put(URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8),
                        URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8));
            }
        }
        return map;
    }

    @Test
    @DisplayName("默认仅同步官方活动（含淘宝/美团/饿了么/京东/抖音），不自动拉取群线报")
    void fetchOfficialActivitiesAcrossPlatformsWithoutXianbaoByDefault() {
        CpsVendorConfig config = CpsVendorConfig.builder()
                .appKey("ztk-key").authToken("ztk-sid").apiBaseUrl(baseUrl).build();

        responseByKey.put(ZtkActivityVendorClient.ACTIVITY_LIST_PATH + "?type=0",
                "{\"status\":200,\"content\":[{\"activityId\":\"20150318020000462\",\"pageName\":\"聚划算百亿补贴\",\"bannerUrl\":\"https://img.tb.com/1.jpg\",\"pageUrl\":\"https://s.click.taobao.com/p1\"}]}");
        responseByKey.put(ZtkActivityVendorClient.ACTIVITY_LIST_PATH + "?type=10",
                "{\"status\":200,\"content\":[{\"activityId\":\"529\",\"title\":\"美团神券包\"}]}");
        responseByKey.put(ZtkActivityVendorClient.ACTIVITY_LIST_PATH + "?type=11",
                "{\"status\":200,\"content\":[{\"activityId\":\"10144\",\"title\":\"饿了么天天领红包\"}]}");
        responseByKey.put(ZtkActivityVendorClient.ACTIVITY_LIST_PATH + "?type=12",
                "{\"status\":200,\"content\":[{\"activityId\":\"jd_act_1\",\"title\":\"京东大促会场\",\"url\":\"https://pro.m.jd.com/mall/active/1\"}]}");
        responseByKey.put(ZtkActivityVendorClient.DOUYIN_ACTIVITY_LIST_PATH,
                "{\"code\":0,\"data\":{\"total\":1,\"activity_list\":[{\"material_id\":\"dy_mat_1\",\"activity_name\":\"抖音超值购\"}]}}");

        CpsThirdPartyPage<CpsThirdPartyActivity> page = activityClient.fetchActivities(
                CpsThirdPartyActivityRequest.builder().vendorCode("zhetaoke").pageNo(1).pageSize(20).build(), config);

        assertEquals(0, xianbaoCalls.get());
        assertEquals(5, page.getList().size());
        assertTrue(page.getList().stream().anyMatch(a -> "ztk:act:taobao:20150318020000462".equals(a.getExternalActivityId())));
        assertTrue(page.getList().stream().anyMatch(a -> "ztk:act:meituan:529".equals(a.getExternalActivityId())));
        assertTrue(page.getList().stream().anyMatch(a -> "ztk:act:eleme:10144".equals(a.getExternalActivityId())));
        assertTrue(page.getList().stream().anyMatch(a -> "ztk:act:jd:jd_act_1".equals(a.getExternalActivityId())));
        assertTrue(page.getList().stream().anyMatch(a -> "ztk:dyact:dy_mat_1".equals(a.getExternalActivityId())));
    }

    @Test
    @DisplayName("开启线报同步时拉取 api_xianbao 并识别平台，status=301 视为合法空页")
    void xianbaoOptInAnd301Handling() {
        CpsVendorConfig enabledConfig = CpsVendorConfig.builder()
                .appKey("ztk-key")
                .apiBaseUrl(baseUrl)
                .extraConfig(Map.of("enableXianbao", "true", "xianbaoGroupIds", "340319271,1067573294"))
                .build();

        responseByKey.put(ZtkActivityVendorClient.XIANBAO_LIST_PATH, """
                {"status":200,"msg":[
                  {"code":"xb1","id":"340319271","plat":"4","content":"唯品会耐克跑鞋神价","pic":"https://img.vip.com/1.jpg"},
                  {"code":"xb2","id":"1067573294","plat":"2","content":"京东自营家电补贴<br />https://u.jd.com/1"}
                ]}
                """);

        CpsThirdPartyPage<CpsThirdPartyActivity> page = activityClient.fetchActivities(
                CpsThirdPartyActivityRequest.builder().vendorCode("zhetaoke").pageNo(2).pageSize(10).build(),
                enabledConfig);
        assertEquals(1, xianbaoCalls.get());
        assertEquals(2, page.getList().size());
        assertEquals("vip", page.getList().get(0).getPlatformCode());
        assertEquals("ztk:xb:340319271:xb1", page.getList().get(0).getExternalActivityId());
        assertEquals("jd", page.getList().get(1).getPlatformCode());
        assertFalse(Boolean.TRUE.equals(page.getList().get(0).getSupportsPromotionLink()));

        // status=301 表示 24 小时无新数据，应返回空页不抛错
        responseByKey.put(ZtkActivityVendorClient.XIANBAO_LIST_PATH, "{\"status\":301,\"content\":\"24小时内无新数据\"}");
        CpsThirdPartyPage<CpsThirdPartyActivity> empty301 = activityClient.fetchActivities(
                CpsThirdPartyActivityRequest.builder().vendorCode("zhetaoke").pageNo(3).pageSize(10).build(),
                enabledConfig);
        assertTrue(empty301.getList().isEmpty());
        assertNull(empty301.getNextPageId());
    }

    @Test
    @DisplayName("活动实时转链：覆盖淘宝/美团/饿了么/京东/抖音 5 平台")
    void generateActivityLinksAcrossPlatforms() {
        CpsVendorConfig config = CpsVendorConfig.builder()
                .appKey("ztk-key")
                .authToken("ztk-sid")
                .defaultAdzoneId("mm_100_200_300")
                .apiBaseUrl(baseUrl)
                .extraConfig(Map.of("unionId", "100200300"))
                .build();

        responseByKey.put(ZtkActivityVendorClient.TAOBAO_ACTIVITY_LINK_PATH,
                "{\"tbk_activity_info_get_response\":{\"data\":{\"short_click_url\":\"https://s.click.taobao.com/act1\",\"click_url\":\"https://uland.taobao.com/act1\"}}}");
        responseByKey.put(ZtkActivityVendorClient.MEITUAN_ACTIVITY_LINK_PATH,
                "{\"status\":0,\"data\":\"https://click.meituan.com/act529\"}");
        responseByKey.put(ZtkActivityVendorClient.ELEME_ACTIVITY_LINK_PATH,
                "{\"alibaba_alsc_union_eleme_promotion_officialactivity_get_response\":{\"data\":{\"link\":{\"h5_short_link\":\"https://u.ele.me/e1\"}}}}");
        responseByKey.put(ZtkActivityVendorClient.JD_ACTIVITY_LINK_PATH,
                "{\"jd_union_open_promotion_byunionid_get_response\":{\"getResult\":\"{\\\"code\\\":200,\\\"data\\\":{\\\"shortURL\\\":\\\"https://u.jd.com/j1\\\"}}\"}}");
        responseByKey.put(ZtkActivityVendorClient.DOUYIN_ACTIVITY_LINK_PATH,
                "{\"code\":0,\"data\":{\"dy_zlink\":\"https://z.douyin.com/actdy\"}}");

        CpsPromotionLinkRequest req = new CpsPromotionLinkRequest();
        req.setGoodsId("10144");
        req.setItemLink("https://pro.m.jd.com/mall/active/1");
        req.setExternalId("user_12345");

        CpsPromotionLinkResult tb = activityClient.generateActivityLink("taobao", req, config);
        assertEquals("https://s.click.taobao.com/act1", tb.getShortUrl());

        CpsPromotionLinkResult mt = activityClient.generateActivityLink("meituan", req, config);
        assertEquals("https://click.meituan.com/act529", mt.getShortUrl());

        CpsPromotionLinkResult ele = activityClient.generateActivityLink("eleme", req, config);
        assertEquals("https://u.ele.me/e1", ele.getShortUrl());

        CpsPromotionLinkResult jd = activityClient.generateActivityLink("jd", req, config);
        assertEquals("https://u.jd.com/j1", jd.getShortUrl());

        CpsPromotionLinkResult dy = activityClient.generateActivityLink("douyin", req, config);
        assertEquals("https://z.douyin.com/actdy", dy.getShortUrl());
    }

}
