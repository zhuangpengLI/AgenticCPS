package com.qiji.cps.module.cps.service.goods;

import com.qiji.cps.module.cps.client.CpsPlatformClient;
import com.qiji.cps.module.cps.client.CpsPlatformClientFactory;
import com.qiji.cps.module.cps.client.dto.CpsContentParseResult;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkResult;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsRebateQueryReqVO;
import com.qiji.cps.module.cps.dal.dataobject.transfer.CpsTransferRecordDO;
import com.qiji.cps.module.cps.dal.mysql.transfer.CpsTransferRecordMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CpsGoodsRebateQueryServiceImplTest {

    @InjectMocks
    private CpsGoodsRebateQueryServiceImpl service;

    @Mock
    private CpsGoodsService goodsService;

    @Mock
    private CpsPlatformClientFactory platformClientFactory;

    @Mock
    private CpsPlatformClient platformClient;

    @Mock
    private CpsTransferRecordMapper transferRecordMapper;

    @BeforeEach
    void setUp() {
        lenient().when(platformClientFactory.withVendorCode(any(), any())).thenAnswer(invocation -> {
            java.util.function.Supplier<?> supplier = invocation.getArgument(1);
            return supplier.get();
        });
    }

    @Test
    @DisplayName("queryRebate - 链接解析后使用默认推广位转链并保留无会员运营记录")
    void queryRebate_generatesOperationsLinkWithoutMemberAndWritesTransferRecord() {
        CpsGoodsRebateQueryReqVO reqVO = new CpsGoodsRebateQueryReqVO();
        reqVO.setPlatformCode("jd");
        reqVO.setOriginalContent("https://item.jd.com/100012043978.html");


        when(goodsService.resolvePromotionAdzoneId("jd", null, null)).thenReturn("jd-default-pid");
        when(goodsService.generatePromotionLink("jd", "100012043978", null, null, "jd-default-pid", null,
                "https://item.jd.com/100012043978.html"))
                .thenReturn(CpsPromotionLinkResult.builder()
                        .shortUrl("https://u.jd.com/short")
                        .longUrl("https://union.jd.com/long")
                        .actualPrice(new BigDecimal("88.00"))
                        .commissionRate(new BigDecimal("10.00"))
                        .commissionAmount(new BigDecimal("8.80"))
                        .couponInfo("满100减12")
                        .build());
        when(transferRecordMapper.insert(any(CpsTransferRecordDO.class))).thenAnswer(invocation -> {
            CpsTransferRecordDO record = invocation.getArgument(0);
            record.setId(999L);
            return 1;
        });
        when(platformClientFactory.resolveActiveVendorCode("jd")).thenReturn("dataoke");

        var response = service.queryRebate(reqVO);

        assertEquals("SUCCESS", response.getParseStatus());
        assertEquals("解析成功", response.getParseMessage());
        assertEquals(999L, response.getTransferRecordId());
        assertEquals("100012043978", response.getGoods().getGoodsId());
        assertEquals("https://item.jd.com/100012043978.html", response.getGoods().getItemLink());
        assertEquals(new BigDecimal("8.80"), response.getRebate().getEstimateRebateAmount());
        assertEquals("jd-default-pid", response.getRebate().getUsedAdzoneId());
        assertEquals("dataoke", response.getRebate().getUsedVendorCode());
        assertEquals("https://u.jd.com/short", response.getLinks().getShortUrl());

        verify(goodsService).generatePromotionLink("jd", "100012043978", null, null, "jd-default-pid", null,
                "https://item.jd.com/100012043978.html");
        ArgumentCaptor<CpsTransferRecordDO> recordCaptor = ArgumentCaptor.forClass(CpsTransferRecordDO.class);
        verify(transferRecordMapper).insert(recordCaptor.capture());
        CpsTransferRecordDO record = recordCaptor.getValue();
        assertNull(record.getMemberId());
        assertEquals("jd", record.getPlatformCode());
        assertEquals("100012043978", record.getItemId());
        assertEquals("https://item.jd.com/100012043978.html", record.getOriginalContent());
        assertEquals("https://u.jd.com/short", record.getPromotionUrl());
        assertEquals("jd-default-pid", record.getAdzoneId());
        assertEquals(1, record.getStatus());
    }

    @Test
    @DisplayName("queryRebate - 指定供应商和推广位时返回实际使用路由")
    void queryRebate_returnsExplicitVendorAndAdzoneRoute() {
        CpsGoodsRebateQueryReqVO reqVO = new CpsGoodsRebateQueryReqVO();
        reqVO.setPlatformCode("taobao");
        reqVO.setOriginalContent("https://item.taobao.com/item.htm?id=123456");

        reqVO.setVendorCode("haodanku");
        reqVO.setAdzoneId("mm_1_2_3");

        when(goodsService.resolvePromotionAdzoneId("taobao", null, "mm_1_2_3")).thenReturn("mm_1_2_3");
        when(goodsService.generatePromotionLink("taobao", "123456", null, null, "mm_1_2_3", "haodanku",
                "https://item.taobao.com/item.htm?id=123456"))
                .thenReturn(CpsPromotionLinkResult.builder()
                        .shortUrl("https://cps.example/s")
                        .commissionAmount(new BigDecimal("3.20"))
                        .build());
        when(transferRecordMapper.insert(org.mockito.ArgumentMatchers.<CpsTransferRecordDO>any())).thenReturn(1);
        when(platformClientFactory.resolveActiveVendorCode("taobao")).thenReturn("haodanku");

        var response = service.queryRebate(reqVO);

        assertEquals("SUCCESS", response.getParseStatus());
        assertEquals("mm_1_2_3", response.getRebate().getUsedAdzoneId());
        assertEquals("haodanku", response.getRebate().getUsedVendorCode());
        verify(platformClientFactory).withVendorCode(eq("haodanku"), any());
        verify(goodsService).generatePromotionLink("taobao", "123456", null, null, "mm_1_2_3", "haodanku",
                "https://item.taobao.com/item.htm?id=123456");
    }

    @Test
    @DisplayName("queryRebate - 口令 URL 解析失败时调用平台解析能力并正常转链")
    void queryRebate_usesPlatformParseFallbackForCommand() {
        CpsGoodsRebateQueryReqVO reqVO = new CpsGoodsRebateQueryReqVO();
        reqVO.setPlatformCode("taobao");
        reqVO.setOriginalContent("￥abc123￥复制打开淘宝");

        reqVO.setAdzoneId("mm_1_2_3");

        when(platformClientFactory.getRequiredClient("taobao")).thenReturn(platformClient);
        when(platformClient.parseContent(any())).thenReturn(CpsContentParseResult.builder()
                .supported(true)
                .goodsId("123456")
                .itemLink("https://item.taobao.com/item.htm?id=123456")
                .title("平台解析商品")
                .build());
        when(goodsService.resolvePromotionAdzoneId("taobao", null, "mm_1_2_3")).thenReturn("mm_1_2_3");
        when(goodsService.generatePromotionLink("taobao", "123456", null, null, "mm_1_2_3", null,
                "￥abc123￥复制打开淘宝"))
                .thenReturn(CpsPromotionLinkResult.builder()
                        .tpwd("￥newcmd￥")
                        .commissionAmount(new BigDecimal("3.20"))
                        .build());

        var response = service.queryRebate(reqVO);

        assertEquals("SUCCESS", response.getParseStatus());
        assertEquals("平台解析商品", response.getGoods().getTitle());
        assertEquals("￥newcmd￥", response.getLinks().getTpwd());
        verify(platformClient).parseContent(argThat(request ->
                "taobao".equals(request.getPlatformCode())
                        && "￥abc123￥复制打开淘宝".equals(request.getOriginalContent())));
    }

    @Test
    @DisplayName("queryRebate - 淘宝短链由平台解析后应保留完整原文执行万能转链")
    void queryRebate_preservesOriginalContentForTaobaoUniversalTransfer() {
        String originalContent = "https://e.tb.cn/h.84VUo3aSGRvlgaM?tk=9aINgxwNAdO HU293 「活力28衣物柔顺剂官方旗舰店正品柔软防静电持久留香护理衣物家用」";
        CpsGoodsRebateQueryReqVO reqVO = new CpsGoodsRebateQueryReqVO();
        reqVO.setPlatformCode("taobao");
        reqVO.setOriginalContent(originalContent);

        reqVO.setAdzoneId("mm_4480323_46012675_116291900443");

        when(platformClientFactory.getRequiredClient("taobao")).thenReturn(platformClient);
        when(platformClient.parseContent(any())).thenReturn(CpsContentParseResult.builder()
                .supported(true)
                .goodsId("839586501738")
                .itemLink("https://item.taobao.com/item.htm?id=839586501738")
                .title("活力28衣物柔顺剂")
                .build());
        when(goodsService.resolvePromotionAdzoneId("taobao", null, "mm_4480323_46012675_116291900443"))
                .thenReturn("mm_4480323_46012675_116291900443");
        when(goodsService.generatePromotionLink("taobao", "839586501738", null, null,
                "mm_4480323_46012675_116291900443", null, originalContent))
                .thenReturn(CpsPromotionLinkResult.builder()
                        .shortUrl("https://s.click.taobao.com/short")
                        .tpwd("9￥ newTpwd￥")
                        .build());

        var response = service.queryRebate(reqVO);

        assertEquals("SUCCESS", response.getParseStatus());
        assertEquals("https://s.click.taobao.com/short", response.getLinks().getShortUrl());
        verify(goodsService).generatePromotionLink("taobao", "839586501738", null, null,
                "mm_4480323_46012675_116291900443", null, originalContent);
    }

    @Test
    @DisplayName("queryRebate - 解析失败时不转链且返回失败原因")
    void queryRebate_returnsParseFailureWithoutGeneratingLink() {
        CpsGoodsRebateQueryReqVO reqVO = new CpsGoodsRebateQueryReqVO();
        reqVO.setPlatformCode("taobao");
        reqVO.setOriginalContent("￥abc123￥复制打开淘宝");


        when(platformClientFactory.getRequiredClient("taobao")).thenReturn(platformClient);
        when(platformClient.parseContent(any())).thenReturn(CpsContentParseResult.unsupported(
                "COMMAND_UNSUPPORTED", "暂不支持该渠道口令自动解析，请粘贴商品链接或商品ID"));

        var response = service.queryRebate(reqVO);

        assertEquals("PARSE_FAILED", response.getParseStatus());
        assertEquals("暂不支持该渠道口令自动解析，请粘贴商品链接或商品ID", response.getParseMessage());
        assertNull(response.getLinks());
        verify(goodsService, never()).generatePromotionLink(anyString(), any(), any(), any(), any());
        verify(goodsService, never()).generatePromotionLink(anyString(), any(), any(), any(), any(), any());
        verify(goodsService, never()).generatePromotionLink(anyString(), any(), any(), any(), any(), any(), any());
        verify(transferRecordMapper, never()).insert(org.mockito.ArgumentMatchers.<CpsTransferRecordDO>any());
    }

    @Test
    @DisplayName("queryRebate - 配置默认归因会员时服务端自动绑定该会员并拒绝请求体传memberId")
    void queryRebate_usesDefaultAttributionMemberAndRejectsRequestBodyMemberId() {
        var defaultMemberService = mock(
                com.qiji.cps.module.cps.service.rebate.CpsDefaultAttributionMemberService.class);
        org.springframework.test.util.ReflectionTestUtils.setField(
                service, "defaultAttributionMemberService", defaultMemberService);
        when(defaultMemberService.getDefaultAttributionMember()).thenReturn(
                com.qiji.cps.module.cps.controller.admin.rebate.vo.CpsDefaultAttributionMemberRespVO.builder()
                        .configured(true)
                        .memberId(6601L)
                        .nickname("工具箱默认会员")
                        .build());

        CpsGoodsRebateQueryReqVO untrusted = new CpsGoodsRebateQueryReqVO();
        untrusted.setPlatformCode("taobao");
        untrusted.setOriginalContent("https://item.taobao.com/item.htm?id=123456");
        untrusted.setMemberId(999L);
        assertThrows(IllegalArgumentException.class, () -> service.queryRebate(untrusted));

        CpsGoodsRebateQueryReqVO reqVO = new CpsGoodsRebateQueryReqVO();
        reqVO.setPlatformCode("taobao");
        reqVO.setOriginalContent("https://item.taobao.com/item.htm?id=123456");
        when(goodsService.resolvePromotionAdzoneId("taobao", 6601L, null)).thenReturn("mm_member_6601");
        when(goodsService.generatePromotionLink("taobao", "123456", null, 6601L, "mm_member_6601", null,
                "https://item.taobao.com/item.htm?id=123456"))
                .thenReturn(CpsPromotionLinkResult.builder()
                        .shortUrl("https://s.click.taobao.com/6601")
                        .actualVendorCode("dataoke")
                        .actualAdzoneId("mm_member_6601")
                        .build());
        when(transferRecordMapper.insert(any(CpsTransferRecordDO.class))).thenAnswer(invocation -> {
            CpsTransferRecordDO record = invocation.getArgument(0);
            record.setId(501L);
            return 1;
        });

        var resp = service.queryRebate(reqVO);

        assertEquals("SUCCESS", resp.getParseStatus());
        assertEquals(6601L, resp.getRebate().getAttributedMemberId());
        assertEquals("工具箱默认会员", resp.getRebate().getAttributedMemberNickname());
        ArgumentCaptor<CpsTransferRecordDO> captor = ArgumentCaptor.forClass(CpsTransferRecordDO.class);
        verify(transferRecordMapper).insert(captor.capture());
        assertEquals(6601L, captor.getValue().getMemberId());
        org.springframework.test.util.ReflectionTestUtils.setField(service, "defaultAttributionMemberService", null);
    }
}
