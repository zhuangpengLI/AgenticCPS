package com.qiji.cps.module.cps.service.goods;

import com.qiji.cps.module.ai.dal.dataobject.model.AiModelDO;
import com.qiji.cps.module.ai.service.model.AiModelService;
import com.qiji.cps.module.cps.client.CpsPlatformClientFactory;
import com.qiji.cps.module.cps.client.dataoke.DtkTaobaoVendorClient;
import com.qiji.cps.module.cps.client.official.pdd.PddOfficialVendorClient;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSearchHistoryRespVO;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderDO;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderMapper;
import com.qiji.cps.module.cps.dal.mysql.transfer.CpsTransferRecordMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CpsGoodsSquareAiRecommendServiceImplTest {

    @Mock
    private AiModelService aiModelService;

    @Mock
    private CpsGoodsSquareSearchHistoryService searchHistoryService;

    @Mock
    private CpsOrderMapper orderMapper;

    @Mock
    private CpsTransferRecordMapper transferRecordMapper;

    @Mock
    private CpsPlatformClientFactory platformClientFactory;

    private TestableAiRecommendService service;

    @BeforeEach
    void setUp() {
        service = new TestableAiRecommendService();
        ReflectionTestUtils.setField(service, "aiModelService", aiModelService);
        ReflectionTestUtils.setField(service, "searchHistoryService", searchHistoryService);
        ReflectionTestUtils.setField(service, "orderMapper", orderMapper);
        ReflectionTestUtils.setField(service, "transferRecordMapper", transferRecordMapper);
        ReflectionTestUtils.setField(service, "platformClientFactory", platformClientFactory);
        ReflectionTestUtils.setField(service, "presetRegistry", new CpsGoodsSquarePlatformPresetRegistry());
    }

    @Test
    @DisplayName("AI 结构化输出应过滤伪词并按当前平台×供应商能力白名单裁剪筛选配方")
    void aiOutput_validatesAndClipsUnsupportedFilters() {
        when(platformClientFactory.getVendorClient("official", "pdd")).thenReturn(new PddOfficialVendorClient());
        when(searchHistoryService.listRecentHistory("pdd", 15)).thenReturn(List.of(
                CpsGoodsSearchHistoryRespVO.builder().keyword("抽纸").searchCount(3).hasClickOrTransfer(true).build()));
        when(aiModelService.getRequiredDefaultModel(1)).thenReturn(AiModelDO.builder().id(9L).build());
        when(aiModelService.getChatModel(9L)).thenReturn(mock(ChatModel.class));

        service.stubbedOutput = new CpsGoodsSquareAiRecommendServiceImpl.AiRecommendStructuredOutput(
                List.of(
                        new CpsGoodsSquareAiRecommendServiceImpl.AiKeywordItem("今日精选", "无效", "应过滤", 0.9),
                        new CpsGoodsSquareAiRecommendServiceImpl.AiKeywordItem("婴儿湿巾", "复购潜力", "高频母婴日用", 0.88)),
                List.of(
                        new CpsGoodsSquareAiRecommendServiceImpl.AiFilterPresetItem(
                                "拼多多高佣配方",
                                "高佣金筛选",
                                Map.of("tmallOnly", true, "minCommissionRate", 18, "priceLowerLimit", 15)))
        );

        var resp = service.getRecommendations("pdd", "official");

        assertEquals("ai", resp.getSource());
        assertEquals(1, resp.getRecommendedKeywords().size());
        assertEquals("婴儿湿巾", resp.getRecommendedKeywords().get(0).getKeyword());
        // 拼多多官方不支持 tmallOnly 与 priceLowerLimit，应被白名单裁剪，仅保留支持的 minCommissionRate（page_local）
        assertEquals(1, resp.getRecommendedFilterPresets().size());
        Map<String, Object> filters = resp.getRecommendedFilterPresets().get(0).getFilters();
        assertFalse(filters.containsKey("tmallOnly"));
        assertFalse(filters.containsKey("priceLowerLimit"));
        assertEquals(new BigDecimal("18"), filters.get("minCommissionRate"));
    }

    @Test
    @DisplayName("AI 调用超时时应静默降级为确定性规则推荐且结合历史下单价位带")
    void aiTimeout_fallsBackToDeterministicRuleEngine() {
        when(platformClientFactory.getVendorClient("dataoke", "taobao")).thenReturn(new DtkTaobaoVendorClient());
        when(searchHistoryService.listRecentHistory("taobao", 15)).thenReturn(List.of(
                CpsGoodsSearchHistoryRespVO.builder().keyword("防晒霜").searchCount(4).hasClickOrTransfer(true).build()));
        when(orderMapper.selectRecentForPreference(eq("taobao"), any(), anyInt())).thenReturn(List.of(
                CpsOrderDO.builder().itemTitle("夏季冰丝防晒衣女").finalPrice(new BigDecimal("29.00")).commissionRate(new BigDecimal("20")).build(),
                CpsOrderDO.builder().itemTitle("温和氨基酸洁面乳").finalPrice(new BigDecimal("49.00")).commissionRate(new BigDecimal("18")).build(),
                CpsOrderDO.builder().itemTitle("清爽防晒喷雾").finalPrice(new BigDecimal("69.00")).commissionRate(new BigDecimal("16")).build(),
                CpsOrderDO.builder().itemTitle("便携补水喷雾").finalPrice(new BigDecimal("39.00")).commissionRate(new BigDecimal("18")).build()));
        when(aiModelService.getRequiredDefaultModel(1)).thenReturn(AiModelDO.builder().id(9L).build());
        when(aiModelService.getChatModel(9L)).thenReturn(mock(ChatModel.class));

        service.stubbedException = new TimeoutException("simulated timeout");

        var resp = service.getRecommendations("taobao", "dataoke");

        assertEquals("rule_fallback", resp.getSource());
        assertEquals("AI_TIMEOUT", resp.getDegradedReason());
        assertFalse(resp.getRecommendedKeywords().isEmpty());
        assertEquals("防晒霜", resp.getRecommendedKeywords().get(0).getKeyword());
        assertEquals("高转化词", resp.getRecommendedKeywords().get(0).getReasonTag());
        assertFalse(resp.getRecommendedFilterPresets().isEmpty());
        assertNotNull(resp.getRecommendedFilterPresets().get(0).getFilters().get("priceLowerLimit"));
        assertNotNull(resp.getRecommendedFilterPresets().get(0).getFilters().get("priceUpperLimit"));
        assertTrue(resp.getRecommendedFilterPresets().get(0).getTitle().contains("历史常买价位"));
    }

    @Test
    @DisplayName("租户未配置可用 AI 模型时应静默降级为规则推荐")
    void noModelConfigured_fallsBackCleanly() {
        when(platformClientFactory.getVendorClient("dataoke", "taobao")).thenReturn(new DtkTaobaoVendorClient());
        when(searchHistoryService.listRecentHistory("taobao", 15)).thenReturn(List.of(
                CpsGoodsSearchHistoryRespVO.builder().keyword("洗衣液").searchCount(2).hasClickOrTransfer(false).build()));
        when(aiModelService.getRequiredDefaultModel(1)).thenThrow(new RuntimeException("no default chat model"));

        var resp = service.getRecommendations("taobao", "dataoke");

        assertEquals("rule_fallback", resp.getSource());
        assertEquals("MODEL_UNAVAILABLE", resp.getDegradedReason());
        assertEquals("洗衣液", resp.getRecommendedKeywords().get(0).getKeyword());
    }

    private static class TestableAiRecommendService extends CpsGoodsSquareAiRecommendServiceImpl {
        AiRecommendStructuredOutput stubbedOutput;
        Exception stubbedException;

        @Override
        protected AiRecommendStructuredOutput invokeChatModelWithTimeout(
                ChatModel chatModel, String systemPrompt, String userPrompt) throws Exception {
            if (stubbedException != null) {
                throw stubbedException;
            }
            return stubbedOutput;
        }
    }

}
