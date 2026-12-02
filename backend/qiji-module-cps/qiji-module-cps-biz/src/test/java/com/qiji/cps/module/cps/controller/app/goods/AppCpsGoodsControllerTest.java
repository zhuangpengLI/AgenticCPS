package com.qiji.cps.module.cps.controller.app.goods;

import com.qiji.cps.module.cps.client.dto.CpsGoodsItem;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSearchResult;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkResult;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsParseRespVO;
import com.qiji.cps.module.cps.controller.admin.selection.vo.CpsGoodsPricePointVO;
import com.qiji.cps.module.cps.controller.admin.selection.vo.CpsGoodsPriceTrendRespVO;
import com.qiji.cps.module.cps.controller.app.CpsAppMemberContext;
import com.qiji.cps.module.cps.controller.app.goods.vo.AppCpsGoodsCompareReqVO;
import com.qiji.cps.module.cps.controller.app.goods.vo.AppCpsGoodsDetailReqVO;
import com.qiji.cps.module.cps.controller.app.goods.vo.AppCpsGoodsParseReqVO;
import com.qiji.cps.module.cps.controller.app.goods.vo.AppCpsGoodsPriceTrendRespVO;
import com.qiji.cps.module.cps.controller.app.goods.vo.AppCpsGoodsSearchReqVO;
import com.qiji.cps.module.cps.controller.app.goods.vo.AppCpsLinkReqVO;
import com.qiji.cps.module.cps.dal.dataobject.transfer.CpsTransferRecordDO;
import com.qiji.cps.module.cps.dal.mysql.transfer.CpsTransferRecordMapper;
import com.qiji.cps.module.cps.service.goods.CpsGoodsService;
import com.qiji.cps.module.cps.service.goods.CpsGoodsToolboxService;
import com.qiji.cps.module.cps.service.selection.CpsSelectionThemeService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppCpsGoodsControllerTest {

    @InjectMocks
    private AppCpsGoodsController controller;

    @Mock
    private CpsGoodsService cpsGoodsService;
    @Mock
    private CpsGoodsToolboxService goodsToolboxService;
    @Mock
    private CpsTransferRecordMapper transferRecordMapper;
    @Mock
    private CpsSelectionThemeService selectionThemeService;

    @Test
    @DisplayName("searchGoods maps commission amount to estimated rebate response")
    void searchGoods_mapsCommissionAmountToEstimatedRebateResponse() {
        AppCpsGoodsSearchReqVO reqVO = new AppCpsGoodsSearchReqVO();
        reqVO.setKeyword("coffee");
        reqVO.setPlatformCode("taobao");
        reqVO.setPageNo(1);
        reqVO.setPageSize(10);
        when(cpsGoodsService.searchGoods(any(), any())).thenReturn(CpsGoodsSearchResult.builder()
                .list(List.of(CpsGoodsItem.builder()
                        .goodsId("ITEM-1")
                        .platformCode("taobao")
                        .title("Coffee")
                        .commissionAmount(new BigDecimal("1.23"))
                        .build()))
                .total(1L)
                .pageNo(1)
                .pageSize(10)
                .build());

        var response = controller.searchGoods(reqVO);

        assertEquals(new BigDecimal("1.23"),
                response.getData().getList().get(0).getEstimateRebateAmount());
    }

    @Test
    @DisplayName("compareGoods returns cheapest highest rebate and best overall goods")
    void compareGoods_returnsCheapestHighestRebateAndBestOverallGoods() {
        AppCpsGoodsCompareReqVO reqVO = new AppCpsGoodsCompareReqVO();
        reqVO.setKeyword("coffee");
        reqVO.setPageSize(10);
        when(cpsGoodsService.searchGoodsAllPlatforms(any())).thenReturn(List.of(
                CpsGoodsItem.builder()
                        .goodsId("CHEAP")
                        .platformCode("pdd")
                        .title("Cheap Coffee")
                        .actualPrice(new BigDecimal("9.90"))
                        .commissionAmount(new BigDecimal("0.50"))
                        .build(),
                CpsGoodsItem.builder()
                        .goodsId("REBATE")
                        .platformCode("taobao")
                        .title("High Rebate Coffee")
                        .actualPrice(new BigDecimal("39.90"))
                        .commissionAmount(new BigDecimal("6.00"))
                        .build(),
                CpsGoodsItem.builder()
                        .goodsId("BEST")
                        .platformCode("jd")
                        .title("Best Coffee")
                        .actualPrice(new BigDecimal("19.90"))
                        .commissionAmount(new BigDecimal("6.00"))
                        .build()
        ));

        var response = controller.compareGoods(reqVO);

        assertEquals("CHEAP", response.getData().getCheapestGoods().getGoodsId());
        assertEquals("REBATE", response.getData().getHighestRebateGoods().getGoodsId());
        assertEquals("BEST", response.getData().getBestOverallGoods().getGoodsId());
        assertEquals(3, response.getData().getList().size());
    }

    @Test
    @DisplayName("getDetail returns one goods detail with coupon and rebate estimate fields")
    void getDetail_returnsOneGoodsDetailWithCouponAndRebateEstimateFields() {
        AppCpsGoodsDetailReqVO reqVO = new AppCpsGoodsDetailReqVO();
        reqVO.setPlatformCode("taobao");
        reqVO.setGoodsId("ITEM-1");
        when(cpsGoodsService.searchGoods(any(), any())).thenReturn(CpsGoodsSearchResult.builder()
                .list(List.of(CpsGoodsItem.builder()
                        .goodsId("ITEM-1")
                        .platformCode("taobao")
                        .title("Coffee")
                        .couponPrice(new BigDecimal("5.00"))
                        .couponConditions(new BigDecimal("50.00"))
                        .couponRemainNum(88L)
                        .couponEndTime("2026-08-01 23:59:59")
                        .commissionRate(new BigDecimal("12.50"))
                        .commissionAmount(new BigDecimal("1.23"))
                        .sellingPoint("高佣好券")
                        .build()))
                .total(1L)
                .pageNo(1)
                .pageSize(1)
                .build());

        var response = controller.getDetail(reqVO);

        assertEquals("ITEM-1", response.getData().getGoodsId());
        assertEquals(new BigDecimal("5.00"), response.getData().getCouponPrice());
        assertEquals(new BigDecimal("50.00"), response.getData().getCouponConditions());
        assertEquals(88L, response.getData().getCouponRemainNum());
        assertEquals("2026-08-01 23:59:59", response.getData().getCouponEndTime());
        assertEquals(new BigDecimal("1.23"), response.getData().getEstimateRebateAmount());
        assertEquals("高佣好券", response.getData().getSellingPoint());
    }

    @Test
    @DisplayName("parseContent exposes toolbox parse result through app endpoint")
    void parseContent_exposesToolboxParseResultThroughAppEndpoint() {
        AppCpsGoodsParseReqVO reqVO = new AppCpsGoodsParseReqVO();
        reqVO.setPlatformCode("taobao");
        reqVO.setOriginalContent("https://item.taobao.com/item.htm?id=ITEM-1");
        when(goodsToolboxService.parseContent(any())).thenReturn(CpsGoodsParseRespVO.builder()
                .platformCode("taobao")
                .supported(true)
                .goodsId("ITEM-1")
                .itemLink("https://item.taobao.com/item.htm?id=ITEM-1")
                .parseSource("local")
                .build());

        var response = controller.parseContent(reqVO);

        assertEquals(true, response.getData().getSupported());
        assertEquals("ITEM-1", response.getData().getGoodsId());
        assertEquals("local", response.getData().getParseSource());
    }

    @Test
    @DisplayName("parseContent enriches response with goods price, coupon and rebate details")
    void parseContent_enrichesResponseWithGoodsPriceCouponAndRebateDetails() {
        AppCpsGoodsParseReqVO reqVO = new AppCpsGoodsParseReqVO();
        reqVO.setPlatformCode("taobao");
        reqVO.setOriginalContent("https://item.taobao.com/item.htm?id=ITEM-ENRICH");
        when(goodsToolboxService.parseContent(any())).thenReturn(CpsGoodsParseRespVO.builder()
                .platformCode("taobao")
                .supported(true)
                .goodsId("ITEM-ENRICH")
                .title("原始标题")
                .itemLink("https://item.taobao.com/item.htm?id=ITEM-ENRICH")
                .parseSource("local")
                .build());
        when(cpsGoodsService.searchGoods(any(), any())).thenReturn(CpsGoodsSearchResult.builder()
                .list(List.of(CpsGoodsItem.builder()
                        .goodsId("ITEM-ENRICH")
                        .platformCode("taobao")
                        .title("品质咖啡豆")
                        .mainPic("https://img.alicdn.com/coffee.jpg")
                        .originalPrice(new BigDecimal("99.00"))
                        .actualPrice(new BigDecimal("79.00"))
                        .couponPrice(new BigDecimal("20.00"))
                        .commissionAmount(new BigDecimal("11.85"))
                        .commissionRate(new BigDecimal("15.00"))
                        .shopName("旗舰店")
                        .monthSales(5000L)
                        .build()))
                .total(1L)
                .build());

        var response = controller.parseContent(reqVO);

        assertNotNull(response.getData());
        assertEquals(true, response.getData().getSupported());
        assertEquals("https://img.alicdn.com/coffee.jpg", response.getData().getMainPic());
        assertEquals(new BigDecimal("99.00"), response.getData().getOriginalPrice());
        assertEquals(new BigDecimal("79.00"), response.getData().getActualPrice());
        assertEquals(new BigDecimal("20.00"), response.getData().getCouponPrice());
        assertEquals(new BigDecimal("11.85"), response.getData().getEstimateRebateAmount());
        assertEquals("旗舰店", response.getData().getShopName());
        assertEquals(5000L, response.getData().getMonthSales());
    }

    @Test
    @DisplayName("generateLink inserts transfer record for order attribution")
    void generateLink_insertsTransferRecordForOrderAttribution() {
        AppCpsLinkReqVO reqVO = new AppCpsLinkReqVO();
        reqVO.setPlatformCode("taobao");
        reqVO.setGoodsId("ITEM-1");
        reqVO.setAdzoneId("mm_111_222_333");
        when(cpsGoodsService.resolvePromotionAdzoneId("taobao", 1001L, "mm_111_222_333"))
                .thenReturn("mm_111_222_333");
        when(cpsGoodsService.generatePromotionLink(
                "taobao", "ITEM-1", null, 1001L, "mm_111_222_333", null, null))
                .thenReturn(CpsPromotionLinkResult.builder()
                        .shortUrl("https://s.click/1")
                        .longUrl("https://item.taobao.com/item.htm?id=ITEM-1")
                        .tpwd("abc")
                        .actualPrice(new BigDecimal("50.00"))
                        .commissionAmount(new BigDecimal("5.00"))
                        .couponInfo("减10元")
                        .build());

        try (MockedStatic<CpsAppMemberContext> memberMock = mockStatic(CpsAppMemberContext.class)) {
            memberMock.when(CpsAppMemberContext::requireMemberId).thenReturn(1001L);

            var response = controller.generateLink(reqVO);

            assertEquals("https://s.click/1", response.getData().getShortUrl());
            assertEquals(new BigDecimal("50.00"), response.getData().getActualPrice());
            assertEquals(new BigDecimal("5.00"), response.getData().getEstimateRebateAmount());
            assertEquals(new BigDecimal("10"), response.getData().getCouponPrice());
        }

        ArgumentCaptor<CpsTransferRecordDO> captor = ArgumentCaptor.forClass(CpsTransferRecordDO.class);
        verify(transferRecordMapper).insert(captor.capture());
        CpsTransferRecordDO record = captor.getValue();
        assertEquals(1001L, record.getMemberId());
        assertEquals("taobao", record.getPlatformCode());
        assertEquals("ITEM-1", record.getItemId());
        assertEquals("ITEM-1", record.getOriginalContent());
        assertEquals("mm_111_222_333", record.getAdzoneId());
        assertEquals("https://s.click/1", record.getPromotionUrl());
        assertEquals("abc", record.getTaoCommand());
        assertEquals(1, record.getStatus());
    }

    @Test
    @DisplayName("generateLink preserves pasted content and forwards null adzone so member specialId context is kept")
    void generateLink_preservesOriginalContentForUniversalTransferVendors() {
        String originalContent = "https://e.tb.cn/h.8QmDdSBTOsKPQXg?tk=1ZJuTcccJP5 MF937";
        AppCpsLinkReqVO reqVO = new AppCpsLinkReqVO();
        reqVO.setPlatformCode("taobao");
        reqVO.setGoodsId("ITEM-1");
        reqVO.setOriginalContent(originalContent);
        when(cpsGoodsService.resolvePromotionAdzoneId("taobao", 1001L, null))
                .thenReturn("mm_111_222_333");
        when(cpsGoodsService.generatePromotionLink(
                "taobao", "ITEM-1", null, 1001L, null, null, originalContent))
                .thenReturn(CpsPromotionLinkResult.builder()
                        .shortUrl("https://s.click/1")
                        .build());

        try (MockedStatic<CpsAppMemberContext> memberMock = mockStatic(CpsAppMemberContext.class)) {
            memberMock.when(CpsAppMemberContext::requireMemberId).thenReturn(1001L);

            var response = controller.generateLink(reqVO);

            assertEquals("https://s.click/1", response.getData().getShortUrl());
        }

        verify(cpsGoodsService).generatePromotionLink(
                "taobao", "ITEM-1", null, 1001L, null, null, originalContent);
        ArgumentCaptor<CpsTransferRecordDO> captor = ArgumentCaptor.forClass(CpsTransferRecordDO.class);
        verify(transferRecordMapper).insert(captor.capture());
        assertEquals(originalContent, captor.getValue().getOriginalContent());
        assertEquals("mm_111_222_333", captor.getValue().getAdzoneId());
    }

    @Test
    @DisplayName("generateLink skips duplicate untyped transfer record when service already records GOODS_TRACKING")
    void generateLink_skipsDuplicateUntypedRecordForGoodsTrackingPlatforms() {
        AppCpsLinkReqVO reqVO = new AppCpsLinkReqVO();
        reqVO.setPlatformCode("jd");
        reqVO.setGoodsId("10086");
        when(cpsGoodsService.generatePromotionLink(
                "jd", "10086", null, 1001L, null, null, null))
                .thenReturn(CpsPromotionLinkResult.builder()
                        .shortUrl("https://u.jd.com/abc")
                        .build());

        try (MockedStatic<CpsAppMemberContext> memberMock = mockStatic(CpsAppMemberContext.class)) {
            memberMock.when(CpsAppMemberContext::requireMemberId).thenReturn(1001L);

            var response = controller.generateLink(reqVO);

            assertEquals("https://u.jd.com/abc", response.getData().getShortUrl());
        }

        verify(transferRecordMapper, never()).insert(any(CpsTransferRecordDO.class));
    }

    @Test
    @DisplayName("generateLink does not insert transfer record when link generation fails")
    void generateLink_doesNotInsertTransferRecordWhenLinkGenerationFails() {
        AppCpsLinkReqVO reqVO = new AppCpsLinkReqVO();
        reqVO.setPlatformCode("taobao");
        reqVO.setGoodsId("ITEM-1");
        reqVO.setAdzoneId("mm_111_222_333");
        when(cpsGoodsService.generatePromotionLink(
                "taobao", "ITEM-1", null, 1001L, "mm_111_222_333", null, null))
                .thenReturn(null);

        try (MockedStatic<CpsAppMemberContext> memberMock = mockStatic(CpsAppMemberContext.class)) {
            memberMock.when(CpsAppMemberContext::requireMemberId).thenReturn(1001L);

            var response = controller.generateLink(reqVO);

            assertNull(response.getData());
        }

        verify(transferRecordMapper, never()).insert(any(CpsTransferRecordDO.class));
    }

    @Test
    @DisplayName("generateLink records actual vendorCode and adzoneId from link result and enriches with same vendor")
    void generateLink_recordsActualVendorAndAdzoneAndEnrichesWithVendor() {
        AppCpsLinkReqVO reqVO = new AppCpsLinkReqVO();
        reqVO.setPlatformCode("taobao");
        reqVO.setGoodsId("ITEM-9");
        reqVO.setVendorCode("official");
        when(cpsGoodsService.generatePromotionLink(
                "taobao", "ITEM-9", null, 1001L, null, "official", null))
                .thenReturn(CpsPromotionLinkResult.builder()
                        .shortUrl("https://s.click/fallback-9")
                        .requestedVendorCode("official")
                        .actualVendorCode("dataoke")
                        .actualAdzoneId("dtk-default-pid")
                        .fallbackUsed(true)
                        .build());
        when(cpsGoodsService.searchGoods(
                org.mockito.ArgumentMatchers.eq("taobao"),
                any(),
                org.mockito.ArgumentMatchers.eq("dataoke")))
                .thenReturn(CpsGoodsSearchResult.builder()
                        .list(List.of(CpsGoodsItem.builder()
                                .goodsId("ITEM-9")
                                .platformCode("taobao")
                                .vendorCode("dataoke")
                                .title("精准商品")
                                .build()))
                        .total(1L)
                        .build());

        try (MockedStatic<CpsAppMemberContext> memberMock = mockStatic(CpsAppMemberContext.class)) {
            memberMock.when(CpsAppMemberContext::requireMemberId).thenReturn(1001L);

            var response = controller.generateLink(reqVO);

            assertEquals("dataoke", response.getData().getVendorCode());
            assertEquals("精准商品", response.getData().getTitle());
        }

        ArgumentCaptor<CpsTransferRecordDO> captor = ArgumentCaptor.forClass(CpsTransferRecordDO.class);
        verify(transferRecordMapper).insert(captor.capture());
        assertEquals("dataoke", captor.getValue().getVendorCode());
        assertEquals("dtk-default-pid", captor.getValue().getAdzoneId());
    }

    @Test
    @DisplayName("getPriceTrend returns sanitized local price snapshot history for app")
    void getPriceTrend_returnsSanitizedLocalPriceTrend() {
        java.time.LocalDateTime t1 = java.time.LocalDateTime.of(2026, 11, 20, 10, 0);
        java.time.LocalDateTime t2 = java.time.LocalDateTime.of(2026, 12, 1, 10, 0);
        when(selectionThemeService.getGoodsPriceTrend(null, "taobao", "690257841045"))
                .thenReturn(CpsGoodsPriceTrendRespVO.builder()
                        .goodsId("690257841045")
                        .platformCode("taobao")
                        .currentPrice(new BigDecimal("19.00"))
                        .minPrice(new BigDecimal("18.50"))
                        .minPriceTime(t1)
                        .maxPrice(new BigDecimal("25.00"))
                        .maxPriceTime(t2)
                        .avgPrice(new BigDecimal("21.75"))
                        .priceChange(new BigDecimal("-6.00"))
                        .maxCommissionRate(new BigDecimal("30.00"))
                        .historyList(List.of(
                                CpsGoodsPricePointVO.builder()
                                        .snapshotTime(t1)
                                        .endTime(t1)
                                        .actualPrice(new BigDecimal("18.50"))
                                        .originalPrice(new BigDecimal("67.00"))
                                        .couponPrice(new BigDecimal("48.50"))
                                        .commissionRate(new BigDecimal("30.00"))
                                        .build(),
                                CpsGoodsPricePointVO.builder()
                                        .snapshotTime(t2)
                                        .endTime(t2)
                                        .actualPrice(new BigDecimal("19.00"))
                                        .originalPrice(new BigDecimal("67.00"))
                                        .couponPrice(new BigDecimal("48.00"))
                                        .commissionRate(new BigDecimal("25.00"))
                                        .build()))
                        .build());

        var response = controller.getPriceTrend("taobao", "690257841045");

        AppCpsGoodsPriceTrendRespVO data = response.getData();
        assertNotNull(data);
        assertEquals("690257841045", data.getGoodsId());
        assertEquals(new BigDecimal("18.50"), data.getMinPrice());
        assertEquals(t1, data.getMinPriceTime());
        assertEquals(2, data.getHistoryList().size());
        assertEquals(new BigDecimal("48.50"), data.getHistoryList().get(0).getCouponPrice());
    }

    @Test
    @DisplayName("getPriceTrend returns null when local snapshot history is empty")
    void getPriceTrend_returnsNullWhenNoHistory() {
        when(selectionThemeService.getGoodsPriceTrend(null, "jd", "10001"))
                .thenReturn(CpsGoodsPriceTrendRespVO.builder()
                        .goodsId("10001")
                        .platformCode("jd")
                        .historyList(List.of())
                        .build());

        var response = controller.getPriceTrend("jd", "10001");

        assertNull(response.getData());
    }
}
