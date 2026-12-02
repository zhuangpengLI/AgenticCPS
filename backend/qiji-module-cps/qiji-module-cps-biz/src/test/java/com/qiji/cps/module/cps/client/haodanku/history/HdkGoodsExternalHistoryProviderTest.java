package com.qiji.cps.module.cps.client.haodanku.history;

import com.qiji.cps.module.cps.config.CpsExternalHistoryProperties;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsExternalHistoryRespVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HdkGoodsExternalHistoryProviderTest {

    private Map<String, String> stubResponses;
    private HdkGoodsExternalHistoryProvider provider;

    @BeforeEach
    void setUp() {
        stubResponses = new HashMap<>();
        CpsExternalHistoryProperties properties = new CpsExternalHistoryProperties();
        properties.setHaodankuBaseUrl("https://www.haodanku.com");
        properties.setTimeoutMs(2000);
        provider = new HdkGoodsExternalHistoryProvider() {
            @Override
            protected String doGet(String url, int timeoutMs) {
                if (!stubResponses.containsKey(url)) {
                    throw new RuntimeException("simulated timeout for " + url);
                }
                return stubResponses.get(url);
            }
        };
        ReflectionTestUtils.setField(provider, "properties", properties);
    }

    @Test
    @DisplayName("supportsPlatform - 仅支持 taobao 和 tmall")
    void supportsPlatform_onlySupportsTaobaoAndTmall() {
        assertTrue(provider.supportsPlatform("taobao"));
        assertTrue(provider.supportsPlatform("TMALL"));
        assertFalse(provider.supportsPlatform("jd"));
        assertFalse(provider.supportsPlatform("pdd"));
        assertFalse(provider.supportsPlatform(""));
    }

    @Test
    @DisplayName("fetchHistory - 正确解析历史走势、历史最佳和推广方案并完成分转元与时间升序")
    void fetchHistory_parsesAllThreeEndpointsCorrectly() {
        stubResponses.put(
                "https://www.haodanku.com/detail/get_history_content?itemid=690257841045",
                """
                {
                  "status": 1,
                  "sales_record": [
                    {"time": "2026-12-01", "todaysale": "1050", "tkrates": "30.00", "itemendprice": "19.00", "couponmoney": "48"},
                    {"time": "2026-11-25", "todaysale": "75", "tkrates": "20.00", "itemendprice": "19.10", "couponmoney": "40"}
                  ]
                }
                """
        );
        stubResponses.put(
                "https://www.haodanku.com/ItemStatistics/historyStat?itemid=690257841045",
                """
                {
                  "code": 200,
                  "data": [
                    {"title": "最低券后价", "day": "2026-11-30", "final_price": 1900, "coupon_value": 4800, "rate": 30, "day_sale": "--", "source_count": 3, "tag": "min_final_price"}
                  ]
                }
                """
        );
        stubResponses.put(
                "https://www.haodanku.com/ItemStatistics/historicalPromotion?itemid=690257841045",
                """
                {
                  "code": 200,
                  "data": {
                    "list": [
                      {
                        "time": "2026-11-30",
                        "week": "星期一",
                        "daysale": 120,
                        "monthsale": 10000,
                        "content": "圣美伦缘香水券后19元",
                        "promotion_plan": {"final_price": 1900, "coupon_value": 4800, "rate": 30, "commission_value": 570},
                        "channal_info": {"qq": 2, "wechat": 5, "hdk": 1, "dtk": 0, "sina": 0}
                      }
                    ]
                  }
                }
                """
        );

        CpsGoodsExternalHistoryRespVO resp = provider.fetchHistory("taobao", "690257841045");

        assertTrue(resp.getAvailable());
        assertEquals("haodanku", resp.getProviderCode());
        // 走势按日期升序
        assertEquals(2, resp.getTrendList().size());
        assertEquals("2026-11-25", resp.getTrendList().get(0).getDate());
        assertEquals("2026-12-01", resp.getTrendList().get(1).getDate());
        assertEquals(1050L, resp.getTrendList().get(1).getDailySales());
        assertEquals(new BigDecimal("19.00"), resp.getTrendList().get(1).getActualPrice());

        // 历史最佳分转元
        assertEquals(1, resp.getBestStatList().size());
        assertEquals(new BigDecimal("19.00"), resp.getBestStatList().get(0).getActualPrice());
        assertEquals(new BigDecimal("48.00"), resp.getBestStatList().get(0).getCouponPrice());

        // 推广方案与渠道
        assertEquals(1, resp.getPromotionList().size());
        assertEquals(new BigDecimal("5.70"), resp.getPromotionList().get(0).getCommissionAmount());
        assertEquals(5, resp.getPromotionList().get(0).getChannelCounts().get("wechat"));
        assertFalse(resp.getPromotionList().get(0).getChannelCounts().containsKey("dtk"));
    }

    @Test
    @DisplayName("fetchHistory - 部分子接口超时时仍返回已成功部分")
    void fetchHistory_partialFailureStillReturnsSucceededData() {
        stubResponses.put(
                "https://www.haodanku.com/detail/get_history_content?itemid=123456",
                """
                {"status": 1, "sales_record": [{"time": "2026-12-01", "todaysale": "88", "tkrates": "25.00", "itemendprice": "29.90", "couponmoney": "10"}]}
                """
        );

        CpsGoodsExternalHistoryRespVO resp = provider.fetchHistory("taobao", "123456");

        assertTrue(resp.getAvailable());
        assertEquals(1, resp.getTrendList().size());
        assertTrue(resp.getBestStatList().isEmpty());
        assertTrue(resp.getPromotionList().isEmpty());
    }

    @Test
    @DisplayName("fetchHistory - 三个子接口全部异常时抛出异常交由上层熔断处理")
    void fetchHistory_allEndpointsFailThrowsException() {
        assertThrows(IllegalStateException.class, () -> provider.fetchHistory("taobao", "999999"));
    }
}
