package com.qiji.cps.module.cps.service.goods;

import com.qiji.cps.module.cps.client.dto.CpsGoodsItem;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSelectionMeta;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSelectionOption;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSearchResult;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkResult;
import com.qiji.cps.module.cps.client.dto.CpsThirdPartyPage;
import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import com.qiji.cps.module.cps.client.dataoke.DtkSelectionLibraryClient;
import com.qiji.cps.module.cps.client.selection.CpsTaobaoSelectionVendorClient;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareGoodsRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareLinkReqVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareSearchReqVO;
import com.qiji.cps.module.cps.client.CpsPlatformClientFactory;
import com.qiji.cps.module.cps.client.CpsApiVendorClient;
import com.qiji.cps.module.cps.client.selection.CpsSearchAssistVendorClient;
import com.qiji.cps.module.cps.dal.dataobject.selection.CpsSelectionThemeDO;
import com.qiji.cps.module.cps.dal.dataobject.selection.CpsSelectionThemeItemDO;
import com.qiji.cps.module.cps.dal.dataobject.transfer.CpsTransferRecordDO;
import com.qiji.cps.module.cps.dal.mysql.selection.CpsSelectionThemeItemMapper;
import com.qiji.cps.module.cps.dal.mysql.selection.CpsSelectionThemeMapper;
import com.qiji.cps.module.cps.dal.mysql.transfer.CpsTransferRecordMapper;
import com.qiji.cps.module.cps.service.selection.CpsSelectionRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CpsGoodsSquareServiceImplTest {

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

    @Test
    @DisplayName("getMeta - 淘宝选品元数据优先使用供应商真实接口")
    void getMeta_usesTaobaoSelectionVendorWhenAvailable() {
        TestSelectionVendorClient vendorClient = new TestSelectionVendorClient(CpsGoodsSelectionMeta.builder()
                .hotKeywords(List.of(CpsGoodsSelectionOption.of("phone", "手机")))
                .categories(List.of(CpsGoodsSelectionOption.of("10", "居家")))
                .metaSource("haodanku")
                .build());
        when(platformClientFactory.getVendorClient("haodanku", "taobao")).thenReturn(vendorClient);
        when(platformClientFactory.getVendorConfig("haodanku", "taobao")).thenReturn(CpsVendorConfig.builder().build());

        var result = service.getMeta("taobao", "haodanku");

        assertEquals("taobao", result.getPlatformCode());
        assertEquals("haodanku", result.getVendorCode());
        assertEquals("haodanku", result.getMetaSource());
        assertEquals("手机", result.getHotKeywords().get(0).getLabel());
        assertEquals("居家", result.getCategories().get(0).getLabel());
    }

    @Test
    @DisplayName("getMeta - 供应商异常时返回本地默认推荐")
    void getMeta_fallsBackToDefaultWhenVendorFails() {
        TestSelectionVendorClient vendorClient = new TestSelectionVendorClient(null);
        vendorClient.throwOnMeta = true;
        when(platformClientFactory.getVendorClient("haodanku", "taobao")).thenReturn(vendorClient);
        when(platformClientFactory.getVendorConfig("haodanku", "taobao")).thenReturn(CpsVendorConfig.builder().build());

        var result = service.getMeta("taobao", "haodanku");

        assertEquals("default", result.getMetaSource());
        assertEquals("haodanku", result.getVendorCode());
        assertEquals(false, result.getUsingVendorMeta());
        assertEquals(false, result.getHotKeywords().isEmpty());
        assertEquals(false, result.getCategories().isEmpty());
    }

    @Test
    @DisplayName("searchGoods - 淘宝选品筛选应透传到通用搜索请求")
    void searchGoods_passesTaobaoSelectionFilters() {
        CpsGoodsSquareSearchReqVO reqVO = new CpsGoodsSquareSearchReqVO();
        reqVO.setPlatformCode("taobao");
        reqVO.setVendorCode("dataoke");
        reqVO.setKeyword("洗衣液");
        reqVO.setCategoryId("10");
        reqVO.setChannelCode("hot");
        reqVO.setMinCommissionRate(new BigDecimal("20"));
        reqVO.setMinMonthSales(1000L);
        reqVO.setCouponAmountMin(new BigDecimal("5"));
        reqVO.setTmallOnly(true);
        reqVO.setHaitaoOnly(true);
        reqVO.setGoldSellerOnly(true);
        reqVO.setTchaoshiOnly(true);
        reqVO.setJuhuasuanOnly(true);
        reqVO.setTaoqianggouOnly(true);
        reqVO.setInspectedGoodsOnly(true);
        reqVO.setFreeshipRemoteDistrict(true);
        reqVO.setCouponPriceUpperLimit(new BigDecimal("50"));
        reqVO.setHotRankMin(2L);
        reqVO.setCouponExpireDays(7);
        reqVO.setShopType("tmall");
        reqVO.setGoodsPerformance("coupon");
        reqVO.setCommercialOnly(true);
        reqVO.setPreSaleOnly(true);
        when(goodsService.searchGoods(eq("taobao"), any(), eq("dataoke"))).thenReturn(CpsGoodsSearchResult.builder()
                .list(List.of(buildGoodsItem("taobao", "goods-1")))
                .total(1L)
                .build());

        service.searchGoods(reqVO);

        ArgumentCaptor<com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest> captor =
                ArgumentCaptor.forClass(com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest.class);
        verify(goodsService).searchGoods(eq("taobao"), captor.capture(), eq("dataoke"));
        assertEquals("10", captor.getValue().getCategoryId());
        assertEquals("hot", captor.getValue().getChannelCode());
        assertEquals(new BigDecimal("20"), captor.getValue().getMinCommissionRate());
        assertEquals(1000L, captor.getValue().getMinMonthSales());
        assertEquals(new BigDecimal("5"), captor.getValue().getCouponAmountMin());
        assertEquals(true, captor.getValue().getTmallOnly());
        assertEquals(true, captor.getValue().getHaitaoOnly());
        assertEquals(true, captor.getValue().getGoldSellerOnly());
        assertEquals(true, captor.getValue().getTchaoshiOnly());
        assertEquals(true, captor.getValue().getJuhuasuanOnly());
        assertEquals(true, captor.getValue().getTaoqianggouOnly());
        assertEquals(true, captor.getValue().getInspectedGoodsOnly());
        assertEquals(true, captor.getValue().getFreeshipRemoteDistrict());
        assertEquals(new BigDecimal("50"), captor.getValue().getCouponPriceUpperLimit());
        assertEquals(2L, captor.getValue().getHotRankMin());
        assertEquals(7, captor.getValue().getCouponExpireDays());
        assertEquals("tmall", captor.getValue().getShopType());
        assertEquals("coupon", captor.getValue().getGoodsPerformance());
        assertEquals(true, captor.getValue().getCommercialOnly());
        assertEquals(true, captor.getValue().getPreSaleOnly());
    }

    @Test
    @DisplayName("searchByImage - 只允许淘宝大淘客图片搜并复用分页响应")
    void searchByImage_usesTaobaoDataokeImageSearch() {
        CpsGoodsSquareSearchReqVO reqVO = new CpsGoodsSquareSearchReqVO();
        reqVO.setPlatformCode("taobao");
        reqVO.setVendorCode("dataoke");
        reqVO.setImageBase64("data:image/png;base64,QUJD");
        reqVO.setPageNo(1);
        reqVO.setPageSize(20);
        when(goodsService.searchGoods(eq("taobao"), any(), eq("dataoke"))).thenReturn(CpsGoodsSearchResult.builder()
                .list(List.of(buildGoodsItem("taobao", "image-goods-1")))
                .total(1L)
                .build());

        var result = service.searchByImage(reqVO);

        ArgumentCaptor<com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest> captor =
                ArgumentCaptor.forClass(com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest.class);
        verify(goodsService).searchGoods(eq("taobao"), captor.capture(), eq("dataoke"));
        assertEquals("dataoke_image", captor.getValue().getSearchMode());
        assertEquals("QUJD", captor.getValue().getImageBase64());
        assertEquals(1L, result.getTotal());
        assertEquals("image-goods-1", result.getList().get(0).getGoodsId());
    }

    @Test
    @DisplayName("getHotKeywords - 应从大淘客搜索辅助接口获取热搜记录")
    void getHotKeywords_usesSearchAssistVendorClient() {
        TestSearchAssistVendorClient vendorClient = new TestSearchAssistVendorClient();
        when(platformClientFactory.getVendorClient("dataoke", "taobao")).thenReturn(vendorClient);
        when(platformClientFactory.getVendorConfig("dataoke", "taobao")).thenReturn(CpsVendorConfig.builder().build());

        var result = service.getHotKeywords("taobao", "dataoke", 2);

        assertEquals(2, vendorClient.hotKeywordType);
        assertEquals(2, result.size());
        assertEquals("螺蛳粉", result.get(0).getLabel());
    }

    @Test
    @DisplayName("suggestKeywords - 应从大淘客搜索辅助接口获取联想词")
    void suggestKeywords_usesSearchAssistVendorClient() {
        TestSearchAssistVendorClient vendorClient = new TestSearchAssistVendorClient();
        when(platformClientFactory.getVendorClient("dataoke", "taobao")).thenReturn(vendorClient);
        when(platformClientFactory.getVendorConfig("dataoke", "taobao")).thenReturn(CpsVendorConfig.builder().build());

        var result = service.suggestKeywords("taobao", "dataoke", "裙子", 1);

        assertEquals("裙子", vendorClient.suggestionKeyword);
        assertEquals(1, result.size());
        assertEquals("裙子套装", result.get(0).getLabel());
        assertEquals("128 个商品", result.get(0).getDescription());
    }

    @Test
    @DisplayName("getVendorGoods - 朋友圈素材应复用大淘客 friends-circle-list 清单并透传分页信息")
    void getVendorGoods_usesDataokeFriendsCircleList() {
        CpsVendorConfig config = CpsVendorConfig.builder().build();
        when(platformClientFactory.getVendorConfig("dataoke", "taobao")).thenReturn(config);
        when(dtkSelectionLibraryClient.fetchThemeGoodsPage(any(), eq(20), eq(config))).thenReturn(
                CpsThirdPartyPage.<CpsGoodsSquareGoodsRespVO>builder()
                        .list(List.of(buildSquareGoods("goods-1")))
                        .total(8639L)
                        .nextPageId("fc-next-cursor")
                        .pageNo(1)
                        .pageSize(50)
                        .build());

        var result = service.getVendorGoods("FRIENDS_CIRCLE", "taobao", "dataoke", 20);

        ArgumentCaptor<CpsSelectionRule> captor = ArgumentCaptor.forClass(CpsSelectionRule.class);
        verify(dtkSelectionLibraryClient).fetchThemeGoodsPage(captor.capture(), eq(20), eq(config));
        assertEquals("/api/goods/friends-circle-list", captor.getValue().getGoodsListUrl());
        assertEquals("v1.3.0", captor.getValue().getGoodsListParams().get("version"));
        assertEquals(0, captor.getValue().getGoodsListParams().get("sort"));
        assertEquals(8639L, result.getTotal());
        assertEquals("fc-next-cursor", result.getNextPageId());
        assertEquals("dataoke:FRIENDS_CIRCLE", result.getList().get(0).getSource());
    }

    @Test
    @DisplayName("getVendorGoods - 爆品榜单应复用大淘客 ranking-list v1.3.1 清单并在无总数时返回 -1")
    void getVendorGoods_usesDataokeRankingList() {
        CpsVendorConfig config = CpsVendorConfig.builder().build();
        when(platformClientFactory.getVendorConfig("dataoke", "taobao")).thenReturn(config);
        when(dtkSelectionLibraryClient.fetchThemeGoodsPage(any(), eq(30), eq(config))).thenReturn(
                CpsThirdPartyPage.<CpsGoodsSquareGoodsRespVO>builder()
                        .list(List.of(buildSquareGoods("rank-1")))
                        .total(-1L)
                        .pageNo(1)
                        .pageSize(50)
                        .build());

        var result = service.getVendorGoods("RANKING", "taobao", "dataoke", 30);

        ArgumentCaptor<CpsSelectionRule> captor = ArgumentCaptor.forClass(CpsSelectionRule.class);
        verify(dtkSelectionLibraryClient).fetchThemeGoodsPage(captor.capture(), eq(30), eq(config));
        assertEquals("/api/goods/get-ranking-list", captor.getValue().getGoodsListUrl());
        assertEquals("v1.3.1", captor.getValue().getGoodsListParams().get("version"));
        assertEquals(1, captor.getValue().getGoodsListParams().get("rankType"));
        assertEquals(-1L, result.getTotal());
    }

    @Test
    @DisplayName("getSelectionThemeGoods - 商品广场主题应读取已启用的选品快照")
    void getSelectionThemeGoods_readsEnabledSelectionSnapshots() {
        CpsSelectionThemeDO theme = CpsSelectionThemeDO.builder()
                .id(107L)
                .themeCode("DTK_SCENE_PALLET_107")
                .themeName("爆品商品_团长主推")
                .vendorCode("dataoke")
                .build();
        CpsSelectionThemeItemDO item = CpsSelectionThemeItemDO.builder()
                .themeId(107L)
                .platformCode("taobao")
                .goodsId("goods-107")
                .title("斐思妮眼霜组合装")
                .actualPrice(new BigDecimal("68.00"))
                .commissionRate(new BigDecimal("20.00"))
                .status("ENABLED")
                .build();
        when(selectionThemeMapper.selectPublishedGoodsSquareByThemeCode("DTK_SCENE_PALLET_107"))
                .thenReturn(theme);
        when(selectionThemeItemMapper.selectEnabledListByThemeId(107L)).thenReturn(List.of(item));

        var result = service.getSelectionThemeGoods("DTK_SCENE_PALLET_107", 1, 20);

        assertEquals(1L, result.getTotal());
        assertEquals("goods-107", result.getList().get(0).getGoodsId());
        assertEquals("dataoke", result.getList().get(0).getVendorCode());
        assertEquals("selection-theme:DTK_SCENE_PALLET_107", result.getList().get(0).getSource());
        verify(goodsService, never()).searchGoods(any(), any(), any());
    }

    @Test
    @DisplayName("getSelectionThemeGoods - 支持根据关键词和平台筛选主题商品")
    void getSelectionThemeGoods_supportsFilteringAndSorting() {
        CpsSelectionThemeDO theme = CpsSelectionThemeDO.builder()
                .id(108L)
                .themeCode("THEME_MULTI_108")
                .themeName("爆品精选")
                .vendorCode("dataoke")
                .build();
        CpsSelectionThemeItemDO item1 = CpsSelectionThemeItemDO.builder()
                .themeId(108L)
                .platformCode("taobao")
                .goodsId("tb-1")
                .title("苹果手机壳")
                .actualPrice(new BigDecimal("19.90"))
                .commissionRate(new BigDecimal("15.00"))
                .monthSales(500L)
                .status("ENABLED")
                .build();
        CpsSelectionThemeItemDO item2 = CpsSelectionThemeItemDO.builder()
                .themeId(108L)
                .platformCode("jd")
                .goodsId("jd-2")
                .title("华为数据线")
                .actualPrice(new BigDecimal("9.90"))
                .commissionRate(new BigDecimal("25.00"))
                .monthSales(1200L)
                .status("ENABLED")
                .build();
        when(selectionThemeMapper.selectPublishedGoodsSquareByThemeCode("THEME_MULTI_108"))
                .thenReturn(theme);
        when(selectionThemeItemMapper.selectEnabledListByThemeId(108L)).thenReturn(List.of(item1, item2));

        // 1. Filter by keyword: "华为"
        CpsGoodsSquareSearchReqVO req1 = new CpsGoodsSquareSearchReqVO();
        req1.setKeyword("华为");
        var res1 = service.getSelectionThemeGoods("THEME_MULTI_108", req1);
        assertEquals(1L, res1.getTotal());
        assertEquals("jd-2", res1.getList().get(0).getGoodsId());

        // 2. Filter by platformCode: "taobao"
        CpsGoodsSquareSearchReqVO req2 = new CpsGoodsSquareSearchReqVO();
        req2.setPlatformCode("taobao");
        var res2 = service.getSelectionThemeGoods("THEME_MULTI_108", req2);
        assertEquals(1L, res2.getTotal());
        assertEquals("tb-1", res2.getList().get(0).getGoodsId());

        // 3. Sort by monthSales (sortType = 1)
        CpsGoodsSquareSearchReqVO req3 = new CpsGoodsSquareSearchReqVO();
        req3.setSortType(1);
        var res3 = service.getSelectionThemeGoods("THEME_MULTI_108", req3);
        assertEquals(2L, res3.getTotal());
        assertEquals("jd-2", res3.getList().get(0).getGoodsId());
        assertEquals("tb-1", res3.getList().get(1).getGoodsId());
    }

    @Test
    @DisplayName("searchGoods - 非淘宝平台忽略淘系专属筛选但保留通用筛选")
    void searchGoods_ignoresTaobaoSelectionFiltersForOtherPlatforms() {
        CpsGoodsSquareSearchReqVO reqVO = new CpsGoodsSquareSearchReqVO();
        reqVO.setPlatformCode("jd");
        reqVO.setVendorCode("haodanku");
        reqVO.setKeyword("手机");
        reqVO.setCategoryId("10");
        reqVO.setMinCommissionRate(new BigDecimal("20"));
        reqVO.setTmallOnly(true);
        reqVO.setHotRankMin(3L);
        when(goodsService.searchGoods(eq("jd"), any(), eq("haodanku"))).thenReturn(CpsGoodsSearchResult.builder()
                .list(List.of(buildGoodsItem("jd", "goods-2")))
                .total(1L)
                .build());

        service.searchGoods(reqVO);

        ArgumentCaptor<com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest> captor =
                ArgumentCaptor.forClass(com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest.class);
        verify(goodsService).searchGoods(eq("jd"), captor.capture(), eq("haodanku"));
        assertEquals("10", captor.getValue().getCategoryId());
        assertEquals(new BigDecimal("20"), captor.getValue().getMinCommissionRate());
        assertNull(captor.getValue().getTmallOnly());
        assertNull(captor.getValue().getHotRankMin());
    }

    @Test
    @DisplayName("searchGoods - 未选择平台但输入关键词时走全平台聚合且不篡改原词")
    void searchGoods_usesDefaultKeywordForAllPlatforms() {
        CpsGoodsSquareSearchReqVO reqVO = new CpsGoodsSquareSearchReqVO();
        reqVO.setKeyword("抽纸");
        reqVO.setPageNo(1);
        reqVO.setPageSize(20);
        CpsGoodsItem item = buildGoodsItem("taobao", "goods-1");
        when(goodsService.searchGoodsAllPlatforms(any())).thenReturn(List.of(item));

        var result = service.searchGoods(reqVO);

        ArgumentCaptor<com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest> captor =
                ArgumentCaptor.forClass(com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest.class);
        verify(goodsService).searchGoodsAllPlatforms(captor.capture());
        assertEquals("抽纸", captor.getValue().getKeyword());
        assertEquals(1, result.getList().size());
        assertEquals("taobao", result.getList().get(0).getPlatformCode());
    }

    @Test
    @DisplayName("searchGoods - 指定平台时透传供应商覆盖")
    void searchGoods_usesPlatformAndVendorOverride() {
        CpsGoodsSquareSearchReqVO reqVO = new CpsGoodsSquareSearchReqVO();
        reqVO.setPlatformCode("jd");
        reqVO.setVendorCode("haodanku");
        reqVO.setKeyword("手机");
        reqVO.setPageNo(2);
        reqVO.setPageSize(10);
        when(goodsService.searchGoods(eq("jd"), any(), eq("haodanku"))).thenReturn(CpsGoodsSearchResult.builder()
                .list(List.of(buildGoodsItem("jd", "goods-2")))
                .total(1L)
                .pageNo(2)
                .pageSize(10)
                .build());

        var result = service.searchGoods(reqVO);

        verify(goodsService).searchGoods(eq("jd"), any(), eq("haodanku"));
        assertEquals(1L, result.getTotal());
        assertEquals("jd", result.getList().get(0).getPlatformCode());
    }

    @Test
    @DisplayName("generateLink - 转链成功才写入有效转链记录")
    void generateLink_insertsTransferRecordOnSuccess() {
        CpsGoodsSquareLinkReqVO reqVO = buildLinkReqVO();
        when(goodsService.resolvePromotionAdzoneId("taobao", null, "pid-1")).thenReturn("pid-1");
        when(goodsService.generatePromotionLink("taobao", "goods-1", null, null, "pid-1", "haodanku"))
                .thenReturn(CpsPromotionLinkResult.builder()
                        .shortUrl("https://s.example/1")
                        .longUrl("https://example.com/long")
                        .tpwd("￥abc￥")
                        .actualPrice(new BigDecimal("19.90"))
                        .commissionRate(new BigDecimal("10"))
                        .commissionAmount(new BigDecimal("1.99"))
                        .build());
        when(transferRecordMapper.insert(any(CpsTransferRecordDO.class))).thenAnswer(invocation -> {
            CpsTransferRecordDO record = invocation.getArgument(0);
            record.setId(9L);
            return 1;
        });

        var result = service.generateLink(reqVO);

        ArgumentCaptor<CpsTransferRecordDO> captor = ArgumentCaptor.forClass(CpsTransferRecordDO.class);
        verify(transferRecordMapper).insert(captor.capture());
        assertEquals("SUCCESS", result.getLinkStatus());
        assertEquals(9L, result.getTransferRecordId());
        assertEquals("pid-1", captor.getValue().getAdzoneId());
        assertEquals("https://s.example/1", captor.getValue().getPromotionUrl());
    }

    @Test
    @DisplayName("generateLink - 超长推广链接完整写入转链记录不截断")
    void generateLink_preservesLongPromotionUrlOver500Chars() {
        CpsGoodsSquareLinkReqVO reqVO = buildLinkReqVO();
        String longPromotionUrl = "https://uland.taobao.com/coupon/edetail?e=" + "a".repeat(800);
        when(goodsService.resolvePromotionAdzoneId("taobao", null, "pid-1")).thenReturn("pid-1");
        when(goodsService.generatePromotionLink("taobao", "goods-1", null, null, "pid-1", "haodanku"))
                .thenReturn(CpsPromotionLinkResult.builder()
                        .longUrl(longPromotionUrl)
                        .tpwd("￥abc￥")
                        .build());
        when(transferRecordMapper.insert(any(CpsTransferRecordDO.class))).thenAnswer(invocation -> {
            CpsTransferRecordDO record = invocation.getArgument(0);
            record.setId(10L);
            return 1;
        });

        var result = service.generateLink(reqVO);

        ArgumentCaptor<CpsTransferRecordDO> captor = ArgumentCaptor.forClass(CpsTransferRecordDO.class);
        verify(transferRecordMapper).insert(captor.capture());
        assertEquals("SUCCESS", result.getLinkStatus());
        assertEquals(10L, result.getTransferRecordId());
        assertEquals(longPromotionUrl, captor.getValue().getPromotionUrl());
        assertEquals(longPromotionUrl, result.getLongUrl());
    }

    @Test
    @DisplayName("generateLink - 平台转链失败不写入无效记录")
    void generateLink_doesNotInsertWhenPlatformReturnsNull() {
        CpsGoodsSquareLinkReqVO reqVO = buildLinkReqVO();
        when(goodsService.resolvePromotionAdzoneId("taobao", null, "pid-1")).thenReturn("pid-1");
        when(goodsService.generatePromotionLink("taobao", "goods-1", null, null, "pid-1", "haodanku"))
                .thenReturn(null);

        var result = service.generateLink(reqVO);

        verify(transferRecordMapper, never()).insert(any(CpsTransferRecordDO.class));
        assertEquals("FAILED", result.getLinkStatus());
        assertNull(result.getTransferRecordId());
    }

    @Test
    @DisplayName("generateLink - 选品库商品未传推广位时按商品供应商解析默认推广位并记录供应商")
    void generateLink_resolvesVendorScopedDefaultAdzoneAndPersistsVendorCode() {
        CpsGoodsSquareLinkReqVO reqVO = new CpsGoodsSquareLinkReqVO();
        reqVO.setPlatformCode("taobao");
        reqVO.setGoodsId("K2grz5S3toVj65gQMTmVOFJtW-5n4WgaoHWdmBeR0mUZ");
        reqVO.setGoodsSign("K2grz5S3toVj65gQMTmVOFJtW-5n4WgaoHWdmBeR0mUZ");
        reqVO.setVendorCode("dataoke");
        reqVO.setTitle("ISDIN怡思丁儿童防晒啫喱250ml");
        reqVO.setOriginalContent("https://uland.taobao.com/item/edetail?id=K2grz5S3toVj65gQMTmVOFJtW-5n4WgaoHWdmBeR0mUZ");

        when(goodsService.resolvePromotionAdzoneId("taobao", null, null, "dataoke"))
                .thenReturn("mm_44480323_46012675_116291900443");
        when(goodsService.generatePromotionLink("taobao",
                "K2grz5S3toVj65gQMTmVOFJtW-5n4WgaoHWdmBeR0mUZ",
                "K2grz5S3toVj65gQMTmVOFJtW-5n4WgaoHWdmBeR0mUZ",
                null,
                "mm_44480323_46012675_116291900443",
                "dataoke"))
                .thenReturn(CpsPromotionLinkResult.builder()
                        .shortUrl("https://s.click.taobao.com/tUyLjOh")
                        .longUrl("https://uland.taobao.com/coupon/edetail?e=coupon-140")
                        .tpwd("￥cMI06hNaNX3￥")
                        .couponInfo("满280元减140元")
                        .actualPrice(new BigDecimal("142.00"))
                        .commissionRate(new BigDecimal("4.50"))
                        .commissionAmount(new BigDecimal("6.39"))
                        .build());
        when(transferRecordMapper.insert(any(CpsTransferRecordDO.class))).thenAnswer(invocation -> {
            CpsTransferRecordDO record = invocation.getArgument(0);
            record.setId(88L);
            return 1;
        });

        var result = service.generateLink(reqVO);

        ArgumentCaptor<CpsTransferRecordDO> captor = ArgumentCaptor.forClass(CpsTransferRecordDO.class);
        verify(transferRecordMapper).insert(captor.capture());
        assertEquals("SUCCESS", result.getLinkStatus());
        assertEquals("mm_44480323_46012675_116291900443", result.getAdzoneId());
        assertNull(captor.getValue().getMemberId());
        assertEquals("dataoke", captor.getValue().getVendorCode());
        assertEquals("mm_44480323_46012675_116291900443", captor.getValue().getAdzoneId());
    }

    private CpsGoodsSquareLinkReqVO buildLinkReqVO() {
        CpsGoodsSquareLinkReqVO reqVO = new CpsGoodsSquareLinkReqVO();
        reqVO.setPlatformCode("taobao");
        reqVO.setGoodsId("goods-1");

        reqVO.setAdzoneId("pid-1");
        reqVO.setVendorCode("haodanku");
        reqVO.setTitle("测试商品");
        reqVO.setOriginalContent("https://item.example/goods-1");
        return reqVO;
    }

    private CpsGoodsItem buildGoodsItem(String platformCode, String goodsId) {
        return CpsGoodsItem.builder()
                .platformCode(platformCode)
                .goodsId(goodsId)
                .title("测试商品")
                .actualPrice(new BigDecimal("19.90"))
                .commissionRate(new BigDecimal("10"))
                .commissionAmount(new BigDecimal("1.99"))
                .build();
    }

    private CpsGoodsSquareGoodsRespVO buildSquareGoods(String goodsId) {
        CpsGoodsSquareGoodsRespVO goods = new CpsGoodsSquareGoodsRespVO();
        goods.setPlatformCode("taobao");
        goods.setVendorCode("dataoke");
        goods.setGoodsId(goodsId);
        goods.setTitle("测试商品");
        goods.setSource("dataoke:FRIENDS_CIRCLE");
        return goods;
    }

    @Test
    @DisplayName("getMeta - 唯品会选品元数据应返回分类/活动/热词并标注平台预设语义")
    void getMeta_vip_shouldReturnVipMetaAndCategories() {
        var result = service.getMeta("vip", "official");

        assertEquals("vip", result.getPlatformCode());
        assertEquals("official", result.getVendorCode());
        assertEquals("vip-preset", result.getMetaSource());
        assertEquals(false, result.getUsingVendorMeta());
        assertEquals(false, result.getTaobaoSelectionSupported());
        assertEquals(true, result.getUsingDefaultHotKeywords());
        assertEquals(true, result.getUsingDefaultCategories());
        assertTrue(result.getCapabilityDesc().contains("唯品会"));
        assertTrue(result.getCategories().stream().anyMatch(cat -> "女装".equals(cat.getLabel())));
        assertTrue(result.getHotKeywords().stream().anyMatch(h -> "连衣裙".equals(h.getLabel())));
        assertTrue(result.getActivities().stream().anyMatch(a -> "唯品特卖".equals(a.getLabel())));
    }

    @Test
    @DisplayName("getHotKeywords - 好单库未实现 SearchAssist 时复用 selectionMeta 真实热词")
    void getHotKeywords_haodankuUsesSelectionMetaHotKeywords() {
        TestSelectionVendorClient vendorClient = new TestSelectionVendorClient(CpsGoodsSelectionMeta.builder()
                .hotKeywords(List.of(CpsGoodsSelectionOption.of("蓝牙耳机", "蓝牙耳机")))
                .metaSource("haodanku")
                .build());
        when(platformClientFactory.getVendorClient("haodanku", "taobao")).thenReturn(vendorClient);
        when(platformClientFactory.getVendorConfig("haodanku", "taobao")).thenReturn(CpsVendorConfig.builder().build());

        var result = service.getHotKeywords("taobao", "haodanku", 1);

        assertEquals(1, result.size());
        assertEquals("蓝牙耳机", result.get(0).getLabel());
    }

    @Test
    @DisplayName("getSelectionThemeGoods - 支持按供应商过滤主题商品快照")
    void getSelectionThemeGoods_filtersByVendorCode() {
        CpsSelectionThemeDO theme = CpsSelectionThemeDO.builder()
                .id(109L)
                .themeCode("THEME_MIXED")
                .themeName("混合主题")
                .vendorCode("dataoke")
                .build();
        CpsSelectionThemeItemDO dtkItem = CpsSelectionThemeItemDO.builder()
                .themeId(109L)
                .platformCode("taobao")
                .vendorCode("dataoke")
                .goodsId("dtk-1")
                .title("大淘客商品")
                .status("ENABLED")
                .build();
        CpsSelectionThemeItemDO hdkItem = CpsSelectionThemeItemDO.builder()
                .themeId(109L)
                .platformCode("taobao")
                .vendorCode("haodanku")
                .goodsId("hdk-1")
                .title("好单库商品")
                .status("ENABLED")
                .build();
        when(selectionThemeMapper.selectPublishedGoodsSquareByThemeCode("THEME_MIXED")).thenReturn(theme);
        when(selectionThemeItemMapper.selectEnabledListByThemeId(109L)).thenReturn(List.of(dtkItem, hdkItem));

        CpsGoodsSquareSearchReqVO req = new CpsGoodsSquareSearchReqVO();
        req.setVendorCode("haodanku");
        var res = service.getSelectionThemeGoods("THEME_MIXED", req);

        assertEquals(1L, res.getTotal());
        assertEquals("hdk-1", res.getList().get(0).getGoodsId());
        assertEquals("LOCAL_THEME", res.getRouteMode());
    }

    @Test
    @DisplayName("generateLink - 无有效推广物料时不写成功记录；回退时记录真实供应商与推广位")
    void generateLink_rejectsEmptyMaterialAndRecordsActualFallbackExecution() {
        CpsGoodsSquareLinkReqVO emptyReq = buildLinkReqVO();
        when(goodsService.resolvePromotionAdzoneId("taobao", null, "pid-1")).thenReturn("pid-1");
        when(goodsService.generatePromotionLink("taobao", "goods-1", null, null, "pid-1", "haodanku"))
                .thenReturn(CpsPromotionLinkResult.builder().build());

        var failed = service.generateLink(emptyReq);
        assertEquals("FAILED", failed.getLinkStatus());
        verify(transferRecordMapper, never()).insert(any(CpsTransferRecordDO.class));

        CpsGoodsSquareLinkReqVO autoReq = new CpsGoodsSquareLinkReqVO();
        autoReq.setPlatformCode("taobao");
        autoReq.setGoodsId("goods-2");
        autoReq.setTitle("回退商品");
        when(goodsService.resolvePromotionAdzoneId("taobao", null, null)).thenReturn("official-pid");
        when(goodsService.generatePromotionLink("taobao", "goods-2", null, null, "official-pid", null))
                .thenReturn(CpsPromotionLinkResult.builder()
                        .shortUrl("https://s.click.taobao.com/fallback")
                        .requestedVendorCode("official")
                        .actualVendorCode("dataoke")
                        .actualAdzoneId("dtk-pid")
                        .routeMode("AUTO")
                        .fallbackUsed(true)
                        .fallbackReason("PRIMARY_CAPABILITY_UNSUPPORTED")
                        .build());
        when(transferRecordMapper.insert(any(CpsTransferRecordDO.class))).thenAnswer(invocation -> {
            CpsTransferRecordDO record = invocation.getArgument(0);
            record.setId(55L);
            return 1;
        });

        var ok = service.generateLink(autoReq);
        ArgumentCaptor<CpsTransferRecordDO> captor = ArgumentCaptor.forClass(CpsTransferRecordDO.class);
        verify(transferRecordMapper).insert(captor.capture());
        assertEquals("SUCCESS", ok.getLinkStatus());
        assertEquals("dataoke", ok.getActualVendorCode());
        assertEquals("dtk-pid", ok.getAdzoneId());
        assertEquals(Boolean.TRUE, ok.getFallbackUsed());
        assertEquals("dataoke", captor.getValue().getVendorCode());
        assertEquals("dtk-pid", captor.getValue().getAdzoneId());
    }

    @Test
    @DisplayName("generateLink - 配置默认归因会员时服务端自动绑定该会员且避免重复写归因记录")
    void generateLink_usesServerConfiguredDefaultAttributionMember() {
        var defaultMemberService = org.mockito.Mockito.mock(
                com.qiji.cps.module.cps.service.rebate.CpsDefaultAttributionMemberService.class);
        org.springframework.test.util.ReflectionTestUtils.setField(
                service, "defaultAttributionMemberService", defaultMemberService);
        when(defaultMemberService.getDefaultAttributionMember()).thenReturn(
                com.qiji.cps.module.cps.controller.admin.rebate.vo.CpsDefaultAttributionMemberRespVO.builder()
                        .configured(true)
                        .memberId(8801L)
                        .nickname("运营主号")
                        .build());

        CpsGoodsSquareLinkReqVO reqVO = new CpsGoodsSquareLinkReqVO();
        reqVO.setPlatformCode("jd");
        reqVO.setGoodsId("sku-8801");
        reqVO.setTitle("京东自营测试");
        when(goodsService.resolvePromotionAdzoneId("jd", 8801L, null)).thenReturn("jd-member-pid");
        when(goodsService.generatePromotionLink("jd", "sku-8801", null, 8801L, "jd-member-pid", null))
                .thenReturn(CpsPromotionLinkResult.builder()
                        .shortUrl("https://u.jd.com/8801")
                        .actualVendorCode("official")
                        .actualAdzoneId("jd-member-pid")
                        .attributionRecordId(777L)
                        .build());

        var resp = service.generateLink(reqVO);

        assertEquals("SUCCESS", resp.getLinkStatus());
        assertEquals(8801L, resp.getAttributedMemberId());
        assertEquals("运营主号", resp.getAttributedMemberNickname());
        assertEquals(777L, resp.getTransferRecordId());
        verify(transferRecordMapper, never()).insert(any(CpsTransferRecordDO.class));
        org.springframework.test.util.ReflectionTestUtils.setField(service, "defaultAttributionMemberService", null);
    }

    @Test
    @DisplayName("getHotKeywords - 唯品会热搜词应返回唯品会特卖热词")
    void getHotKeywords_vip_shouldReturnVipHotKeywords() {
        var result = service.getHotKeywords("vip", "official", 1);

        assertEquals(false, result.isEmpty());
        assertTrue(result.stream().anyMatch(h -> "连衣裙".equals(h.getLabel())));
    }

    @Test
    @DisplayName("suggestKeywords - 唯品会应返回匹配的前缀联想词")
    void suggestKeywords_vip_shouldMatchVipKeywords() {
        var result = service.suggestKeywords("vip", "official", "连衣", 1);

        assertEquals(false, result.isEmpty());
        assertEquals("连衣裙", result.get(0).getLabel());
    }

    @Test
    @DisplayName("searchGoods - 唯品会通用筛选字段应正常透传")
    void searchGoods_vip_shouldPassCommonFilters() {
        CpsGoodsSquareSearchReqVO reqVO = new CpsGoodsSquareSearchReqVO();
        reqVO.setPlatformCode("vip");
        reqVO.setVendorCode("official");
        reqVO.setKeyword("连衣裙");
        reqVO.setCategoryId("女装");
        reqVO.setMinCommissionRate(new BigDecimal("15"));
        reqVO.setMinMonthSales(200L);
        reqVO.setBrandOnly(true);
        reqVO.setPriceLowerLimit(new BigDecimal("50"));
        reqVO.setPriceUpperLimit(new BigDecimal("300"));
        reqVO.setSortType(4);
        reqVO.setHasCoupon(1);

        when(goodsService.searchGoods(eq("vip"), any(), eq("official"))).thenReturn(CpsGoodsSearchResult.builder()
                .list(List.of(buildGoodsItem("vip", "vip-12345")))
                .total(1L)
                .build());

        var result = service.searchGoods(reqVO);

        ArgumentCaptor<com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest> captor =
                ArgumentCaptor.forClass(com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest.class);
        verify(goodsService).searchGoods(eq("vip"), captor.capture(), eq("official"));

        assertEquals("连衣裙", captor.getValue().getKeyword());
        assertEquals("女装", captor.getValue().getCategoryId());
        assertEquals(new BigDecimal("15"), captor.getValue().getMinCommissionRate());
        assertEquals(200L, captor.getValue().getMinMonthSales());
        assertEquals(true, captor.getValue().getBrandOnly());
        assertEquals(new BigDecimal("50"), captor.getValue().getPriceLowerLimit());
        assertEquals(new BigDecimal("300"), captor.getValue().getPriceUpperLimit());
        assertEquals(4, captor.getValue().getSortType());
        assertEquals(1, captor.getValue().getHasCoupon());
        assertEquals(1, result.getList().size());
        assertEquals("vip-12345", result.getList().get(0).getGoodsId());
    }

    @Test
    @DisplayName("getVendorGoods - 京东官方京粉榜单失败时应透传 fallbackReason")
    void getVendorGoods_jdOfficialShouldPropagateFallbackReason() {
        CpsApiVendorClient jdOfficialClient = org.mockito.Mockito.mock(CpsApiVendorClient.class);
        CpsVendorConfig config = CpsVendorConfig.builder().vendorCode("official").platformCode("jd").build();
        when(platformClientFactory.getVendorClient("official", "jd")).thenReturn(jdOfficialClient);
        when(platformClientFactory.getVendorConfig("official", "jd")).thenReturn(config);
        when(jdOfficialClient.searchGoods(any(), eq(config))).thenReturn(CpsGoodsSearchResult.builder()
                .list(List.of())
                .total(0L)
                .pageNo(1)
                .pageSize(20)
                .fallbackReason("[2000] 已达接口调用上限，请0点后再试")
                .build());

        var result = service.getVendorGoods("RANKING", "jd", "official", 20);

        assertTrue(result.getList().isEmpty());
        assertEquals("[2000] 已达接口调用上限，请0点后再试", result.getFallbackReason());
    }

    @Test
    @DisplayName("searchGoods - 下一页游标 pageId 应透传并回传 nextPageId")
    void searchGoods_passesPageIdCursorAndReturnsNextPageId() {
        CpsGoodsSquareSearchReqVO reqVO = new CpsGoodsSquareSearchReqVO();
        reqVO.setPlatformCode("taobao");
        reqVO.setVendorCode("haodanku");
        reqVO.setKeyword("今日精选");
        reqVO.setPageNo(2);
        reqVO.setPageId("21");
        reqVO.setPageSize(20);

        when(goodsService.searchGoods(eq("taobao"), any(), eq("haodanku"))).thenReturn(CpsGoodsSearchResult.builder()
                .list(List.of(CpsGoodsItem.builder().goodsId("tb-21").platformCode("taobao").title("第二页商品").build()))
                .total(20L)
                .nextPageId("41")
                .pageNo(2)
                .pageSize(20)
                .actualVendorCode("haodanku")
                .build());

        var result = service.searchGoods(reqVO);

        ArgumentCaptor<com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest> captor =
                ArgumentCaptor.forClass(com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest.class);
        verify(goodsService).searchGoods(eq("taobao"), captor.capture(), eq("haodanku"));
        assertEquals("21", captor.getValue().getPageId());
        assertEquals(2, captor.getValue().getPageNo());
        assertEquals("41", result.getNextPageId());
        assertEquals(1, result.getList().size());
    }

    private static class TestSelectionVendorClient implements CpsApiVendorClient, CpsTaobaoSelectionVendorClient {

        private final CpsGoodsSelectionMeta meta;
        private boolean throwOnMeta;

        private TestSelectionVendorClient(CpsGoodsSelectionMeta meta) {
            this.meta = meta;
        }

        @Override
        public CpsGoodsSelectionMeta getSelectionMeta(CpsVendorConfig config) {
            if (throwOnMeta) {
                throw new IllegalStateException("vendor down");
            }
            return meta;
        }

        @Override public String getVendorCode() { return "haodanku"; }
        @Override public String getVendorType() { return "aggregator"; }
        @Override public String getPlatformCode() { return "taobao"; }
        @Override public CpsGoodsSearchResult searchGoods(com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest request, CpsVendorConfig config) { return null; }
        @Override public CpsPromotionLinkResult generatePromotionLink(com.qiji.cps.module.cps.client.dto.CpsPromotionLinkRequest request, CpsVendorConfig config) { return null; }
        @Override public java.util.List<com.qiji.cps.module.cps.client.dto.CpsOrderDTO> queryOrders(com.qiji.cps.module.cps.client.dto.CpsOrderQueryRequest request, CpsVendorConfig config) { return List.of(); }
        @Override public boolean testConnection(CpsVendorConfig config) { return true; }
    }

    @Test
    @DisplayName("classifyEmptyReason - 淘宝官方 IP 白名单拦截与推广位异常应归类为 UPSTREAM_ERROR")
    void classifyEmptyReason_classifiesIpWhitelistAndAdzoneAsUpstreamError() {
        String whitelistReason = org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                service, "classifyEmptyReason",
                "淘宝官方接口被 IP 白名单拦截（当前出口 IP: 223.74.98.44），请在淘宝联盟开放平台应用管理中将其加入白名单",
                "taobao", "official");
        String adzoneReason = org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                service, "classifyEmptyReason",
                "淘宝官方推广位无效或不属于当前 AppKey，请填写该应用所属账号的 PID/adzoneId",
                "taobao", "official");
        String permissionReason = org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                service, "classifyEmptyReason",
                "淘宝官方应用缺少搜索接口权限，请在淘宝联盟开放平台申请对应权限",
                "taobao", "official");

        assertEquals("UPSTREAM_ERROR", whitelistReason);
        assertEquals("UPSTREAM_ERROR", adzoneReason);
        assertEquals("PERMISSION_DENIED", permissionReason);
    }

    private static class TestSearchAssistVendorClient implements CpsApiVendorClient, CpsSearchAssistVendorClient {

        private Integer hotKeywordType;
        private String suggestionKeyword;

        @Override
        public List<CpsGoodsSelectionOption> getHotKeywords(Integer type, CpsVendorConfig config) {
            this.hotKeywordType = type;
            return List.of(CpsGoodsSelectionOption.of("螺蛳粉", "螺蛳粉"), CpsGoodsSelectionOption.of("耳机", "耳机"));
        }

        @Override
        public List<CpsGoodsSelectionOption> suggestKeywords(String keyword, Integer type, CpsVendorConfig config) {
            this.suggestionKeyword = keyword;
            return List.of(CpsGoodsSelectionOption.builder()
                    .value("裙子套装")
                    .label("裙子套装")
                    .description("128 个商品")
                    .build());
        }

        @Override public String getVendorCode() { return "dataoke"; }
        @Override public String getVendorType() { return "aggregator"; }
        @Override public String getPlatformCode() { return "taobao"; }
        @Override public CpsGoodsSearchResult searchGoods(com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest request, CpsVendorConfig config) { return null; }
        @Override public CpsPromotionLinkResult generatePromotionLink(com.qiji.cps.module.cps.client.dto.CpsPromotionLinkRequest request, CpsVendorConfig config) { return null; }
        @Override public java.util.List<com.qiji.cps.module.cps.client.dto.CpsOrderDTO> queryOrders(com.qiji.cps.module.cps.client.dto.CpsOrderQueryRequest request, CpsVendorConfig config) { return List.of(); }
        @Override public boolean testConnection(CpsVendorConfig config) { return true; }
    }

}
