package com.qiji.cps.module.cps.client.haodanku.history;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qiji.cps.module.cps.client.history.CpsGoodsExternalHistoryProvider;
import com.qiji.cps.module.cps.config.CpsExternalHistoryProperties;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsExternalHistoryRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsExternalHistoryRespVO.BestStat;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsExternalHistoryRespVO.PromotionRecord;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsExternalHistoryRespVO.TrendPoint;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 好单库商品外部历史参考提供方（仅支持淘宝/天猫商品）。
 *
 * <p>聚合好单库详情页 3 个只读接口：历史数据走势、历史推广最佳、历史推广方案。
 * 所有单接口均设置短超时且互不影响，异常降级不会影响管理后台商品详情主体展示。</p>
 */
@Slf4j
@Component
public class HdkGoodsExternalHistoryProvider implements CpsGoodsExternalHistoryProvider {

    public static final String PROVIDER_CODE = "haodanku";
    private static final String PROVIDER_NAME = "好单库";
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36";

    private static final String PATH_HISTORY_CONTENT = "/detail/get_history_content";
    private static final String PATH_HISTORY_STAT = "/ItemStatistics/historyStat";
    private static final String PATH_HISTORICAL_PROMOTION = "/ItemStatistics/historicalPromotion";

    @Resource
    private CpsExternalHistoryProperties properties;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public String getProviderCode() {
        return PROVIDER_CODE;
    }

    @Override
    public String getProviderName() {
        return PROVIDER_NAME;
    }

    @Override
    public boolean supportsPlatform(String platformCode) {
        if (!StringUtils.hasText(platformCode)) {
            return false;
        }
        String normalized = platformCode.trim().toLowerCase(Locale.ROOT);
        return "taobao".equals(normalized) || "tmall".equals(normalized);
    }

    @Override
    public CpsGoodsExternalHistoryRespVO fetchHistory(String platformCode, String goodsId) {
        String encodedId = URLEncoder.encode(goodsId.trim(), StandardCharsets.UTF_8);
        int successCalls = 0;
        int failedCalls = 0;

        List<TrendPoint> trendList = Collections.emptyList();
        try {
            JsonNode root = requestJson(PATH_HISTORY_CONTENT + "?itemid=" + encodedId);
            if (root != null) {
                successCalls++;
                trendList = parseTrendList(root);
            } else {
                failedCalls++;
            }
        } catch (Exception ex) {
            failedCalls++;
            log.warn("[HdkGoodsExternalHistoryProvider] 拉取历史数据走势失败 goodsId={}: {}", goodsId, ex.getMessage());
        }

        List<BestStat> bestStatList = Collections.emptyList();
        try {
            JsonNode root = requestJson(PATH_HISTORY_STAT + "?itemid=" + encodedId);
            if (root != null) {
                successCalls++;
                bestStatList = parseBestStatList(root);
            } else {
                failedCalls++;
            }
        } catch (Exception ex) {
            failedCalls++;
            log.warn("[HdkGoodsExternalHistoryProvider] 拉取历史推广最佳失败 goodsId={}: {}", goodsId, ex.getMessage());
        }

        List<PromotionRecord> promotionList = Collections.emptyList();
        try {
            JsonNode root = requestJson(PATH_HISTORICAL_PROMOTION + "?itemid=" + encodedId);
            if (root != null) {
                successCalls++;
                promotionList = parsePromotionList(root);
            } else {
                failedCalls++;
            }
        } catch (Exception ex) {
            failedCalls++;
            log.warn("[HdkGoodsExternalHistoryProvider] 拉取历史推广方案失败 goodsId={}: {}", goodsId, ex.getMessage());
        }

        if (successCalls == 0 && failedCalls > 0) {
            throw new IllegalStateException("好单库外部历史接口均不可用或超时");
        }

        boolean hasData = !trendList.isEmpty() || !bestStatList.isEmpty() || !promotionList.isEmpty();
        return CpsGoodsExternalHistoryRespVO.builder()
                .enabled(true)
                .supported(true)
                .available(hasData)
                .providerCode(PROVIDER_CODE)
                .providerName(PROVIDER_NAME)
                .platformCode(platformCode)
                .goodsId(goodsId)
                .fromCache(false)
                .cachedAt(LocalDateTime.now())
                .degradedMessage(hasData ? null : "外部数据源暂未收录该商品的历史推广与走势数据")
                .trendList(trendList)
                .bestStatList(bestStatList)
                .promotionList(promotionList)
                .build();
    }

    protected String doGet(String url, int timeoutMs) {
        try (HttpResponse response = HttpRequest.get(url)
                .header("User-Agent", USER_AGENT)
                .header("Referer", resolveBaseUrl() + "/")
                .header("X-Requested-With", "XMLHttpRequest")
                .timeout(timeoutMs)
                .execute()) {
            if (!response.isOk()) {
                log.warn("[HdkGoodsExternalHistoryProvider] HTTP状态异常 status={} url={}", response.getStatus(), url);
                return null;
            }
            return response.body();
        }
    }

    private JsonNode requestJson(String pathAndQuery) throws Exception {
        String url = resolveBaseUrl() + pathAndQuery;
        int timeoutMs = resolveTimeoutMs();
        String body = doGet(url, timeoutMs);
        if (!StringUtils.hasText(body)) {
            return null;
        }
        return objectMapper.readTree(body);
    }

    private String resolveBaseUrl() {
        String base = properties != null ? properties.getHaodankuBaseUrl() : null;
        if (!StringUtils.hasText(base)) {
            return "https://www.haodanku.com";
        }
        return base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    private int resolveTimeoutMs() {
        int raw = properties != null ? properties.getTimeoutMs() : 2000;
        return Math.max(500, Math.min(raw, 5000));
    }

    private List<TrendPoint> parseTrendList(JsonNode root) {
        JsonNode records = root.path("sales_record");
        if (!records.isArray() || records.isEmpty()) {
            return Collections.emptyList();
        }
        List<TrendPoint> list = new ArrayList<>();
        for (JsonNode item : records) {
            String date = textOrNull(item, "time");
            if (!StringUtils.hasText(date)) {
                continue;
            }
            list.add(TrendPoint.builder()
                    .date(date)
                    .dailySales(parseLong(textOrNull(item, "todaysale")))
                    .commissionRate(parseDecimal(textOrNull(item, "tkrates")))
                    .actualPrice(parseDecimal(textOrNull(item, "itemendprice")))
                    .couponPrice(parseDecimal(textOrNull(item, "couponmoney")))
                    .build());
        }
        // 好单库返回按日期倒序，转为按日期升序便于 ECharts 绘制
        Collections.reverse(list);
        return list;
    }

    private List<BestStat> parseBestStatList(JsonNode root) {
        JsonNode data = root.path("data");
        if (!data.isArray() || data.isEmpty()) {
            return Collections.emptyList();
        }
        List<BestStat> list = new ArrayList<>();
        for (JsonNode item : data) {
            String title = textOrNull(item, "title");
            if (!StringUtils.hasText(title)) {
                continue;
            }
            list.add(BestStat.builder()
                    .title(title)
                    .day(textOrNull(item, "day"))
                    .actualPrice(fenToYuan(item.path("final_price")))
                    .couponPrice(fenToYuan(item.path("coupon_value")))
                    .commissionRate(parseDecimal(textOrNull(item, "rate")))
                    .dailySales(textOrNull(item, "day_sale"))
                    .sourceCount(parseInt(textOrNull(item, "source_count")))
                    .tag(textOrNull(item, "tag"))
                    .build());
        }
        return list;
    }

    private List<PromotionRecord> parsePromotionList(JsonNode root) {
        JsonNode dataList = root.path("data").path("list");
        if (!dataList.isArray() || dataList.isEmpty()) {
            return Collections.emptyList();
        }
        List<PromotionRecord> list = new ArrayList<>();
        for (JsonNode item : dataList) {
            JsonNode plan = item.path("promotion_plan");
            Map<String, Integer> channels = new LinkedHashMap<>();
            JsonNode channelNode = item.path("channal_info");
            if (channelNode.isObject()) {
                for (String key : List.of("qq", "wechat", "hdk", "dtk", "sina")) {
                    Integer count = parseInt(textOrNull(channelNode, key));
                    if (count != null && count > 0) {
                        channels.put(key, count);
                    }
                }
            }
            list.add(PromotionRecord.builder()
                    .date(textOrNull(item, "time"))
                    .week(textOrNull(item, "week"))
                    .actualPrice(fenToYuan(plan.path("final_price")))
                    .couponPrice(fenToYuan(plan.path("coupon_value")))
                    .commissionRate(parseDecimal(textOrNull(plan, "rate")))
                    .commissionAmount(fenToYuan(plan.path("commission_value")))
                    .dailySales(parseLong(textOrNull(item, "daysale")))
                    .monthSales(parseLong(textOrNull(item, "monthsale")))
                    .content(textOrNull(item, "content"))
                    .channelCounts(channels)
                    .build());
        }
        return list;
    }

    private static String textOrNull(JsonNode node, String field) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        JsonNode val = node.path(field);
        if (val.isMissingNode() || val.isNull()) {
            return null;
        }
        String text = val.asText(null);
        return StringUtils.hasText(text) ? text.trim() : null;
    }

    private static BigDecimal fenToYuan(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        BigDecimal fen = parseDecimal(node.asText(null));
        if (fen == null) {
            return null;
        }
        return fen.divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal parseDecimal(String raw) {
        if (!StringUtils.hasText(raw) || "--".equals(raw.trim())) {
            return null;
        }
        try {
            return new BigDecimal(raw.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Long parseLong(String raw) {
        if (!StringUtils.hasText(raw) || "--".equals(raw.trim())) {
            return null;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Integer parseInt(String raw) {
        if (!StringUtils.hasText(raw) || "--".equals(raw.trim())) {
            return null;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
