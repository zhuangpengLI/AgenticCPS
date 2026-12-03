package com.qiji.cps.module.cps.service.goods;

import com.qiji.cps.module.cps.client.CpsPlatformClientFactory;
import com.qiji.cps.module.cps.client.dataoke.DtkSelectionLibraryClient;
import com.qiji.cps.module.cps.client.dataoke.DtkTaobaoVendorClient;
import com.qiji.cps.module.cps.client.dto.CpsGoodsItem;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSearchResult;
import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import com.qiji.cps.module.cps.client.haodanku.HdkTaobaoVendorClient;
import com.qiji.cps.module.cps.client.official.pdd.PddOfficialVendorClient;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareGoodsRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareInitialFeedReqVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareSearchReqVO;
import com.qiji.cps.module.cps.service.selection.CpsSelectionRule;
import com.qiji.cps.module.cps.dal.dataobject.goods.CpsPlatformSearchConfigDO;
import com.qiji.cps.module.cps.dal.dataobject.selection.CpsSelectionThemeDO;
import com.qiji.cps.module.cps.dal.dataobject.selection.CpsSelectionThemeItemDO;
import com.qiji.cps.module.cps.dal.mysql.goods.CpsPlatformSearchConfigMapper;
import com.qiji.cps.module.cps.dal.mysql.selection.CpsSelectionThemeItemMapper;
import com.qiji.cps.module.cps.dal.mysql.selection.CpsSelectionThemeMapper;
import com.qiji.cps.module.cps.dal.mysql.transfer.CpsTransferRecordMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CpsGoodsSquareInitialFeedAndFallbackTest {

    @InjectMocks
    private CpsGoodsSquareServiceImpl service;

    @Mock
    private CpsGoodsService goodsService;

    @Mock
    private CpsTransferRecordMapper transferRecordMapper;

    @Mock
    private CpsPlatformClientFactory platformClientFactory;

    @Mock
    private DtkSelectionLibraryClient dtkSelectionLibraryClient;

    @Mock
    private CpsSelectionThemeMapper selectionThemeMapper;

    @Mock
    private CpsSelectionThemeItemMapper selectionThemeItemMapper;

    @Mock
    private CpsPlatformSearchConfigMapper platformSearchConfigMapper;

    @Mock
    private CpsGoodsSquareSearchHistoryService searchHistoryService;

    @Mock
    private CpsGoodsSquareAiRecommendService aiRecommendService;

    private CpsGoodsSquarePlatformPresetRegistry presetRegistry;

    @BeforeEach
    void setUp() {
        presetRegistry = new CpsGoodsSquarePlatformPresetRegistry();
        ReflectionTestUtils.setField(presetRegistry, "platformSearchConfigMapper", platformSearchConfigMapper);
        ReflectionTestUtils.setField(service, "presetRegistry", presetRegistry);
        ReflectionTestUtils.setField(service, "searchHistoryService", searchHistoryService);
        ReflectionTestUtils.setField(service, "aiRecommendService", aiRecommendService);
    }

    @Test
    @DisplayName("getInitialFeed - AUTO 模式优先加载已发布到广场的选品库主题并标注明确来源")
    void getInitialFeed_autoPrefersPublishedSelectionTheme() {
        CpsSelectionThemeDO theme = CpsSelectionThemeDO.builder()
                .id(11L)
                .themeCode("HIGH_COMM_DAILY")
                .themeName("高佣日百")
                .vendorCode("dataoke")
                .build();
        CpsSelectionThemeItemDO item = CpsSelectionThemeItemDO.builder()
                .themeId(11L)
                .platformCode("taobao")
                .goodsId("tb-11")
                .title("抽纸整箱")
                .actualPrice(new BigDecimal("19.90"))
                .commissionRate(new BigDecimal("22.0"))
                .status("ENABLED")
                .build();
        when(platformClientFactory.resolveActiveVendorCode("taobao")).thenReturn("dataoke");
        when(selectionThemeMapper.selectPublishedGoodsSquareThemes("taobao")).thenReturn(List.of(theme));
        when(selectionThemeMapper.selectPublishedGoodsSquareByThemeCode("HIGH_COMM_DAILY")).thenReturn(theme);
        when(selectionThemeItemMapper.selectEnabledListByThemeId(11L)).thenReturn(List.of(item));

        CpsGoodsSquareInitialFeedReqVO req = new CpsGoodsSquareInitialFeedReqVO();
        req.setPlatformCode("taobao");
        var resp = service.getInitialFeed(req);

        assertEquals("SELECTION_THEME", resp.getSourceType());
        assertEquals("选品库主题「高佣日百」", resp.getSourceLabel());
        assertEquals(1, resp.getList().size());
    }

    @Test
    @DisplayName("getInitialFeed - 拼多多官方无原生列表接口时自动使用后台默认配置种子词，不塞入今日精选")
    void getInitialFeed_pddOfficialFallsBackToPlatformConfiguredSeed() {
        when(platformSearchConfigMapper.selectByPlatformCode("pdd")).thenReturn(
                CpsPlatformSearchConfigDO.builder()
                        .platformCode("pdd")
                        .defaultInitialStrategy("AUTO")
                        .defaultSeedKeywordsJson("[\"湿巾\",\"抽纸\"]")
                        .status(1)
                        .build());
        when(selectionThemeMapper.selectPublishedGoodsSquareThemes("pdd")).thenReturn(List.of());
        when(goodsService.searchGoods(eq("pdd"), any(), eq("official"))).thenReturn(
                CpsGoodsSearchResult.builder()
                        .list(List.of(CpsGoodsItem.builder().platformCode("pdd").goodsId("pdd-1").title("婴儿湿巾").build()))
                        .total(1L)
                        .actualVendorCode("official")
                        .routeMode("STRICT")
                        .build());

        CpsGoodsSquareInitialFeedReqVO req = new CpsGoodsSquareInitialFeedReqVO();
        req.setPlatformCode("pdd");
        req.setVendorCode("official");
        var resp = service.getInitialFeed(req);

        ArgumentCaptor<CpsGoodsSearchRequest> captor = ArgumentCaptor.forClass(CpsGoodsSearchRequest.class);
        verify(goodsService).searchGoods(eq("pdd"), captor.capture(), eq("official"));
        assertEquals("湿巾", captor.getValue().getKeyword());
        assertNotEquals("今日精选", captor.getValue().getKeyword());
        assertEquals("PLATFORM_DEFAULT_CONFIG", resp.getSourceType());
        assertEquals("拼多多 · 默认推荐配置", resp.getSourceLabel());
        assertEquals(1, resp.getList().size());
    }

    @Test
    @DisplayName("getMeta - 按平台×供应商真实能力矩阵返回筛选项，隐藏不支持字段")
    void getMeta_returnsRealCapabilityMatrixPerVendor() {
        when(platformClientFactory.getVendorClient("dataoke", "taobao")).thenReturn(new DtkTaobaoVendorClient());
        when(platformClientFactory.getVendorClient("official", "pdd")).thenReturn(new PddOfficialVendorClient());

        var dtkMeta = service.getMeta("taobao", "dataoke");
        assertTrue(dtkMeta.getSupportedFilterKeys().contains("tmallOnly"));
        assertTrue(dtkMeta.getSupportedFilterKeys().contains("freeshipRemoteDistrict"));
        assertTrue(Boolean.TRUE.equals(dtkMeta.getSupportsSuperSearch()));
        assertEquals("vendor_api", dtkMeta.getSuggestionsSource());

        var pddOfficialMeta = service.getMeta("pdd", "official");
        assertTrue(pddOfficialMeta.getSupportedFilterKeys().isEmpty());
        assertFalse(Boolean.TRUE.equals(pddOfficialMeta.getSupportsImageSearch()));
        assertFalse(Boolean.TRUE.equals(pddOfficialMeta.getSupportsVendorRanking()));
        assertEquals("local_derived", pddOfficialMeta.getSuggestionsSource());
    }

    @Test
    @DisplayName("suggestKeywords - 供应商无联想词接口时平滑降级为本地搜索历史与热词匹配")
    void suggestKeywords_fallsBackToLocalHistoryAndHotWords() {
        when(platformClientFactory.getVendorClient("haodanku", "taobao")).thenReturn(new HdkTaobaoVendorClient());
        when(platformClientFactory.getVendorConfig("haodanku", "taobao")).thenReturn(CpsVendorConfig.builder().build());
        when(searchHistoryService.matchUserHistorySuggestions("taobao", "防晒", 5))
                .thenReturn(List.of("防晒喷雾", "防晒衣"));

        var list = service.suggestKeywords("taobao", "haodanku", "防晒", 1);

        assertFalse(list.isEmpty());
        assertEquals("防晒喷雾", list.get(0).getLabel());
        assertEquals("历史", list.get(0).getTag());
        assertTrue(list.stream().anyMatch(item -> "防晒霜".equals(item.getLabel())));
    }

    @Test
    @DisplayName("searchGoods - 主动搜索记录历史并透明标注当前页二次过滤（minCommissionAmount）")
    void searchGoods_recordsHistoryAndAppliesPageLocalFilter() {
        when(platformClientFactory.getVendorClient("dataoke", "taobao")).thenReturn(new DtkTaobaoVendorClient());
        when(goodsService.searchGoods(eq("taobao"), any(), eq("dataoke"))).thenReturn(
                CpsGoodsSearchResult.builder()
                        .list(List.of(
                                CpsGoodsItem.builder().platformCode("taobao").goodsId("1").title("低佣商品")
                                        .commissionAmount(new BigDecimal("2.00")).build(),
                                CpsGoodsItem.builder().platformCode("taobao").goodsId("2").title("高佣商品")
                                        .commissionAmount(new BigDecimal("12.50")).build()))
                        .total(2L)
                        .actualVendorCode("dataoke")
                        .routeMode("STRICT")
                        .build());

        CpsGoodsSquareSearchReqVO req = new CpsGoodsSquareSearchReqVO();
        req.setPlatformCode("taobao");
        req.setVendorCode("dataoke");
        req.setKeyword("洗衣液");
        req.setMinCommissionAmount(new BigDecimal("5.00"));

        var resp = service.searchGoods(req);

        assertEquals(1, resp.getList().size());
        assertEquals("2", resp.getList().get(0).getGoodsId());
        assertTrue(resp.getPageLocalAppliedFilters().contains("minCommissionAmount"));
        assertEquals("ACTIVE_SEARCH", resp.getSourceType());
        verify(searchHistoryService).recordSearch(eq(req), eq("dataoke"), eq(1));
        verify(aiRecommendService).evictUserCache("taobao");
    }

    @Test
    @DisplayName("getInitialFeed - 显式指定 VENDOR_FEED 与大淘客榜单 channelCode 时必须正常拉取榜单商品")
    void getInitialFeed_explicitVendorFeedWithDataokeChannelCodeReturnsRankingGoods() {
        CpsVendorConfig config = CpsVendorConfig.builder().appKey("k").appSecret("s").build();
        when(platformClientFactory.getVendorConfig("dataoke", "taobao")).thenReturn(config);
        CpsGoodsSquareGoodsRespVO item = new CpsGoodsSquareGoodsRespVO();
        item.setGoodsId("dtk-rank-1");
        item.setPlatformCode("taobao");
        item.setVendorCode("dataoke");
        item.setTitle("大淘客实时热销抽纸");
        item.setActualPrice(new BigDecimal("19.90"));
        item.setCouponPrice(new BigDecimal("10.00"));
        item.setCommissionRate(new BigDecimal("25.00"));
        item.setMonthSales(5000L);
        when(dtkSelectionLibraryClient.fetchThemeGoods(any(CpsSelectionRule.class), eq(20), eq(config)))
                .thenReturn(List.of(item));

        CpsGoodsSquareInitialFeedReqVO req = new CpsGoodsSquareInitialFeedReqVO();
        req.setPlatformCode("taobao");
        req.setVendorCode("dataoke");
        req.setFeedStrategy("VENDOR_FEED");
        req.setChannelCode("HOT_SALE_RANK");
        req.setCategoryId("0");
        req.setSortType(0);
        req.setPageNo(1);
        req.setPageSize(20);

        var resp = service.getInitialFeed(req);

        ArgumentCaptor<CpsSelectionRule> ruleCaptor = ArgumentCaptor.forClass(CpsSelectionRule.class);
        verify(dtkSelectionLibraryClient).fetchThemeGoods(ruleCaptor.capture(), eq(20), eq(config));
        assertEquals("/api/goods/get-ranking-list", ruleCaptor.getValue().getGoodsListUrl());
        assertEquals(1, ruleCaptor.getValue().getGoodsListParams().get("rankType"));
        assertEquals(1, ruleCaptor.getValue().getGoodsListParams().get("pageId"));
        assertEquals("VENDOR_RANKING", resp.getSourceType());
        assertEquals("淘宝 · 大淘客商品热销榜", resp.getSourceLabel());
        assertEquals(1, resp.getList().size());
        assertEquals("dtk-rank-1", resp.getList().get(0).getGoodsId());
    }

    @Test
    @DisplayName("getInitialFeed - 显式指定 VENDOR_FEED 带类目、有券筛选与排序时仍拉取榜单并应用筛选排序")
    void getInitialFeed_explicitVendorFeedSupportsCategoryFilterAndLocalSort() {
        CpsVendorConfig config = CpsVendorConfig.builder().appKey("k").appSecret("s").build();
        when(platformClientFactory.getVendorConfig("dataoke", "taobao")).thenReturn(config);
        CpsGoodsSquareGoodsRespVO lowSales = new CpsGoodsSquareGoodsRespVO();
        lowSales.setGoodsId("rank-a");
        lowSales.setPlatformCode("taobao");
        lowSales.setTitle("无券商品");
        lowSales.setActualPrice(new BigDecimal("29.90"));
        lowSales.setCouponPrice(BigDecimal.ZERO);
        lowSales.setMonthSales(100L);

        CpsGoodsSquareGoodsRespVO highSales = new CpsGoodsSquareGoodsRespVO();
        highSales.setGoodsId("rank-b");
        highSales.setPlatformCode("taobao");
        highSales.setTitle("高销有券商品");
        highSales.setActualPrice(new BigDecimal("19.90"));
        highSales.setCouponPrice(new BigDecimal("5.00"));
        highSales.setMonthSales(8000L);

        CpsGoodsSquareGoodsRespVO midSales = new CpsGoodsSquareGoodsRespVO();
        midSales.setGoodsId("rank-c");
        midSales.setPlatformCode("taobao");
        midSales.setTitle("中销有券商品");
        midSales.setActualPrice(new BigDecimal("15.90"));
        midSales.setCouponPrice(new BigDecimal("3.00"));
        midSales.setMonthSales(3000L);

        when(dtkSelectionLibraryClient.fetchThemeGoods(any(CpsSelectionRule.class), eq(50), eq(config)))
                .thenReturn(List.of(lowSales, midSales, highSales));

        CpsGoodsSquareInitialFeedReqVO req = new CpsGoodsSquareInitialFeedReqVO();
        req.setPlatformCode("taobao");
        req.setVendorCode("dataoke");
        req.setFeedStrategy("VENDOR_FEED");
        req.setChannelCode("HOT_SALE_RANK");
        req.setCategoryId("11");
        req.setHasCoupon(1);
        req.setSortType(1); // 月销量降序
        req.setPageNo(2);
        req.setPageSize(20);

        var resp = service.getInitialFeed(req);

        ArgumentCaptor<CpsSelectionRule> ruleCaptor = ArgumentCaptor.forClass(CpsSelectionRule.class);
        verify(dtkSelectionLibraryClient).fetchThemeGoods(ruleCaptor.capture(), eq(50), eq(config));
        assertEquals(2, ruleCaptor.getValue().getGoodsListParams().get("pageId"));
        assertEquals(11, ruleCaptor.getValue().getGoodsListParams().get("cid"));
        assertEquals(2, resp.getList().size());
        assertEquals("rank-b", resp.getList().get(0).getGoodsId());
        assertEquals("rank-c", resp.getList().get(1).getGoodsId());
        assertTrue(resp.getPageLocalAppliedFilters().contains("hasCoupon"));
    }

    @Test
    @DisplayName("getMeta - 京东官方加载真实类目并走两级缓存，上游失败时平滑降级默认预设；大淘客兜底与好单库编号隔离")
    void getMeta_supportsAllPlatformOfficialCategoriesWithCacheAndVendorIsolatedFallback() {
        CpsCategoryMetaCacheService cacheService = new CpsCategoryMetaCacheService();
        ReflectionTestUtils.setField(service, "categoryMetaCacheService", cacheService);

        CpsVendorConfig jdConfig = CpsVendorConfig.builder().appKey("jd-k").appSecret("jd-s").build();
        java.util.concurrent.atomic.AtomicInteger jdFetchCount = new java.util.concurrent.atomic.AtomicInteger(0);
        com.qiji.cps.module.cps.client.official.jd.JdOfficialVendorClient jdClient =
                new com.qiji.cps.module.cps.client.official.jd.JdOfficialVendorClient() {
                    @Override
                    public List<com.qiji.cps.module.cps.client.dto.CpsGoodsSelectionOption> fetchCategories(
                            CpsVendorConfig config) {
                        jdFetchCount.incrementAndGet();
                        return List.of(
                                com.qiji.cps.module.cps.client.dto.CpsGoodsSelectionOption.of("0", "全部"),
                                com.qiji.cps.module.cps.client.dto.CpsGoodsSelectionOption.of("670", "电脑、办公"));
                    }
                };
        when(platformClientFactory.getVendorClient("official", "jd")).thenReturn(jdClient);
        when(platformClientFactory.getVendorConfig("official", "jd")).thenReturn(jdConfig);

        var firstJdMeta = service.getMeta("jd", "official");
        var secondJdMeta = service.getMeta("jd", "official");
        assertEquals(1, jdFetchCount.get());
        assertFalse(Boolean.TRUE.equals(firstJdMeta.getUsingDefaultCategories()));
        assertEquals("official", firstJdMeta.getCategoriesSource());
        assertEquals("670", secondJdMeta.getCategories().get(1).getValue());
        assertEquals("电脑、办公", secondJdMeta.getCategories().get(1).getLabel());

        // 大淘客未配置凭证时应回退大淘客专属默认编号（cid=4 为居家日用，而非好单库的 4=美妆）
        when(platformClientFactory.getVendorClient("dataoke", "taobao")).thenReturn(new DtkTaobaoVendorClient());
        when(platformClientFactory.getVendorConfig("dataoke", "taobao")).thenReturn(null);
        var dtkFallbackMeta = service.getMeta("taobao", "dataoke");
        assertTrue(Boolean.TRUE.equals(dtkFallbackMeta.getUsingDefaultCategories()));
        assertTrue(dtkFallbackMeta.getCategories().stream()
                .anyMatch(c -> "4".equals(c.getValue()) && "居家日用".equals(c.getLabel())));

        // 淘宝官方不支持分类加载接口，回退默认预设
        when(platformClientFactory.getVendorClient("official", "taobao"))
                .thenReturn(new com.qiji.cps.module.cps.client.official.taobao.TaobaoOfficialVendorClient());
        var tbOfficialMeta = service.getMeta("taobao", "official");
        assertTrue(Boolean.TRUE.equals(tbOfficialMeta.getUsingDefaultCategories()));
        assertFalse(tbOfficialMeta.getCategories().isEmpty());
    }

    @Test
    @DisplayName("getInitialFeed - 大淘客淘宝 AUTO 模式选一级类目直接走大淘客搜索接口，不塞种子词且不走爆品小榜")
    void getInitialFeed_dataokeCategoryRoutesDirectlyToDataokeSearchApi() {
        when(platformClientFactory.getVendorClient("dataoke", "taobao")).thenReturn(new DtkTaobaoVendorClient());
        when(goodsService.searchGoods(eq("taobao"), any(CpsGoodsSearchRequest.class), eq("dataoke")))
                .thenReturn(CpsGoodsSearchResult.builder()
                        .list(List.of(CpsGoodsItem.builder()
                                .platformCode("taobao")
                                .goodsId("dtk-cat-4")
                                .title("居家收纳盒")
                                .build()))
                        .total(587L)
                        .nextPageId("scroll-next-1")
                        .actualVendorCode("dataoke")
                        .routeMode("STRICT")
                        .build());

        CpsGoodsSquareInitialFeedReqVO req = new CpsGoodsSquareInitialFeedReqVO();
        req.setPlatformCode("taobao");
        req.setVendorCode("dataoke");
        req.setFeedStrategy("AUTO");
        req.setCategoryId("4");
        req.setCategoryName("居家日用");
        req.setPageNo(1);
        req.setPageSize(20);

        var resp = service.getInitialFeed(req);

        ArgumentCaptor<CpsGoodsSearchRequest> searchCaptor = ArgumentCaptor.forClass(CpsGoodsSearchRequest.class);
        verify(goodsService).searchGoods(eq("taobao"), searchCaptor.capture(), eq("dataoke"));
        assertEquals(null, searchCaptor.getValue().getKeyword());
        assertEquals("4", searchCaptor.getValue().getCategoryId());
        assertEquals("VENDOR_CHANNEL", resp.getSourceType());
        assertEquals(587L, resp.getTotal());
        assertEquals("scroll-next-1", resp.getNextPageId());
        assertEquals(1, resp.getList().size());
        assertEquals("dtk-cat-4", resp.getList().get(0).getGoodsId());
    }

    @Test
    @DisplayName("getInitialFeed - 显式指定 VENDOR_FEED 的大淘客爆品清单不再传 PriceCid=1")
    void getInitialFeed_explicitDataokeDailyExplosiveOmitsPriceCid() {
        CpsVendorConfig config = CpsVendorConfig.builder().appKey("k").appSecret("s").build();
        when(platformClientFactory.getVendorConfig("dataoke", "taobao")).thenReturn(config);
        CpsGoodsSquareGoodsRespVO item = new CpsGoodsSquareGoodsRespVO();
        item.setGoodsId("dtk-exp-1");
        item.setPlatformCode("taobao");
        item.setTitle("高价全区间爆品");
        when(dtkSelectionLibraryClient.fetchThemeGoods(any(CpsSelectionRule.class), eq(20), eq(config)))
                .thenReturn(List.of(item));

        CpsGoodsSquareInitialFeedReqVO req = new CpsGoodsSquareInitialFeedReqVO();
        req.setPlatformCode("taobao");
        req.setVendorCode("dataoke");
        req.setFeedStrategy("VENDOR_FEED");
        req.setChannelCode("DAILY_EXPLOSIVE");
        req.setPageNo(1);
        req.setPageSize(20);

        var resp = service.getInitialFeed(req);

        ArgumentCaptor<CpsSelectionRule> ruleCaptor = ArgumentCaptor.forClass(CpsSelectionRule.class);
        verify(dtkSelectionLibraryClient).fetchThemeGoods(ruleCaptor.capture(), eq(20), eq(config));
        assertEquals("/api/goods/explosive-goods-list", ruleCaptor.getValue().getGoodsListUrl());
        assertFalse(ruleCaptor.getValue().getGoodsListParams().containsKey("PriceCid"));
        assertEquals("VENDOR_RANKING", resp.getSourceType());
        assertEquals(1, resp.getList().size());
    }

}
