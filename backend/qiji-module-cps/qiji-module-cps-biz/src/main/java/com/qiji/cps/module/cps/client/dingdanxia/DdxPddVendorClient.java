package com.qiji.cps.module.cps.client.dingdanxia;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.enums.CpsPlatformCodeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 订单侠-拼多多联盟供应商客户端
 *
 * <p>基于订单侠开放平台拼多多接口（https://www.dingdanxia.com/pdd）：
 * <ul>
 *   <li>商品搜索：{@code POST /pdd/goods_search}（价格字段单位为分，佣金率为千分比）</li>
 *   <li>推广转链：{@code POST /pdd/convert}（goods_sign/goods_id） / {@code /pdd/url_convert}（链接转链）</li>
 *   <li>链接解析：{@code POST /pdd/url_convert}</li>
 *   <li>订单查询：{@code POST /pdd/orderlist}（按更新时间增量查询，金额单位为分，佣金率为千分比）</li>
 * </ul>
 * </p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class DdxPddVendorClient extends AbstractDdxVendorClient {

    public static final String SEARCH_PATH = "/pdd/goods_search";
    public static final String LINK_CONVERT_PATH = "/pdd/convert";
    public static final String LINK_URL_CONVERT_PATH = "/pdd/url_convert";
    public static final String ORDER_LIST_PATH = "/pdd/orderlist";

    private static final Pattern NUMBER_PATTERN = Pattern.compile("(\\d+(?:\\.\\d+)?)");

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.PDD.getCode();
    }

    @Override
    public CpsVendorSearchCapabilityProfile getSearchCapabilityProfile() {
        return CpsVendorSearchCapabilityProfile.builder()
                .supportedSearchModes(List.of("keyword", "goods_id", "link_parse"))
                .supportedSortOptions(List.of(
                        CpsGoodsSelectionOption.of("0", "综合"),
                        CpsGoodsSelectionOption.of("1", "月热销"),
                        CpsGoodsSelectionOption.of("2", "券后价升序"),
                        CpsGoodsSelectionOption.of("3", "券后价降序"),
                        CpsGoodsSelectionOption.of("4", "佣金比例")))
                .supportedFilterKeys(List.of("priceLowerLimit", "priceUpperLimit", "hasCoupon", "categoryId"))
                .pageLocalFilterKeys(List.of("minCommissionRate", "minCommissionAmount"))
                .supportsNativeInitialFeed(false)
                .capabilityDesc("订单侠拼多多支持关键词搜索、价格/有券/类目筛选与排序；热词与联想词自动适配")
                .build();
    }

    // ==================== 商品搜索 ====================

    @Override
    protected String getSearchApiPath() {
        return SEARCH_PATH;
    }

    @Override
    protected Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        if (hasText(request.getKeyword())) {
            params.put("keyword", request.getKeyword().trim());
        }
        params.put("page", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("page_size", clamp(request.getPageSize(), 20, 10, 100));
        if (request.getSortType() != null) {
            params.put("sort_type", convertSortType(request.getSortType()));
        }
        if (request.getHasCoupon() != null) {
            params.put("with_coupon", request.getHasCoupon() == 1);
        }
        if (hasText(request.getCategoryId()) && request.getCategoryId().trim().matches("\\d+")
                && !"0".equals(request.getCategoryId().trim())) {
            params.put("cat_id", Long.valueOf(request.getCategoryId().trim()));
        }
        if (hasText(config.getDefaultAdzoneId())) {
            params.put("pid", config.getDefaultAdzoneId().trim());
        }
        String customParams = getExtraConfig(config, "custom_parameters");
        if (hasText(customParams)) {
            params.put("custom_parameters", customParams.trim());
        }
        String pddAuthId = getExtraConfig(config, "pdd_auth_id");
        if (hasText(pddAuthId)) {
            params.put("pdd_auth_id", pddAuthId.trim());
        }
        if (request.getPriceLowerLimit() != null || request.getPriceUpperLimit() != null) {
            Map<String, Object> priceRange = new LinkedHashMap<>();
            priceRange.put("range_id", 1); // 券后价（单位：分）
            if (request.getPriceLowerLimit() != null) {
                priceRange.put("range_from", toCents(request.getPriceLowerLimit()));
            }
            if (request.getPriceUpperLimit() != null) {
                priceRange.put("range_to", toCents(request.getPriceUpperLimit()));
            }
            try {
                params.put("range_list", objectMapper.writeValueAsString(List.of(priceRange)));
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("拼多多价格区间参数序列化失败", e);
            }
        }
        return params;
    }

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode response, CpsGoodsSearchRequest request) {
        JsonNode data = response.path("data");
        List<CpsGoodsItem> goodsList = new ArrayList<>();
        int requestedPageSize = request.getPageSize() == null ? 20 : Math.max(1, request.getPageSize());
        if (data.isArray()) {
            for (JsonNode item : data) {
                if (goodsList.size() >= requestedPageSize) {
                    break;
                }
                goodsList.add(parsePddGoodsItem(item));
            }
        }
        long total = response.path("total_results").asLong(goodsList.size());
        return CpsGoodsSearchResult.builder()
                .list(goodsList)
                .total(total)
                .pageNo(request.getPageNo() == null ? 1 : request.getPageNo())
                .pageSize(requestedPageSize)
                .nextPageId(firstText(response, "list_id", "search_id"))
                .build();
    }

    // ==================== 推广转链 ====================

    @Override
    protected String getPromotionLinkApiPath() {
        return LINK_CONVERT_PATH;
    }

    @Override
    public CpsPromotionLinkResult generatePromotionLink(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        try {
            String path = resolvePromotionLinkPath(request);
            Map<String, Object> params = buildPromotionLinkParamsForPath(path, request, config);
            JsonNode response = executeRequest(path, params, config);
            if (response == null || !isSuccessResponse(response)) {
                return rejectPromotionLink(request, response);
            }
            return parsePromotionLinkResponse(response);
        } catch (CpsVendorException e) {
            throw e;
        } catch (Exception e) {
            log.error("[{}:{}] 转链异常: goodsId={}, type={}",
                    getVendorCode(), getPlatformCode(),
                    request == null ? null : request.getGoodsId(),
                    e.getClass().getSimpleName());
            return null;
        }
    }

    protected String resolvePromotionLinkPath(CpsPromotionLinkRequest request) {
        if (request != null && !hasText(request.getGoodsSign()) && !hasText(request.getGoodsId())
                && (hasText(request.getItemLink()) || hasText(request.getOriginalContent()))) {
            return LINK_URL_CONVERT_PATH;
        }
        return LINK_CONVERT_PATH;
    }

    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        return buildPromotionLinkParamsForPath(resolvePromotionLinkPath(request), request, config);
    }

    protected Map<String, Object> buildPromotionLinkParamsForPath(String path,
                                                                  CpsPromotionLinkRequest request,
                                                                  CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        String pid = firstNonBlank(request.getAdzoneId(), config.getDefaultAdzoneId());
        String customParameters = buildCustomParameters(request, config);

        if (LINK_URL_CONVERT_PATH.equals(path)) {
            params.put("source_url", firstNonBlank(request.getItemLink(), request.getOriginalContent()));
            if (hasText(pid)) {
                params.put("pid", pid);
            }
            if (hasText(customParameters)) {
                params.put("custom_parameters", customParameters);
            }
            params.put("itemInfo", true);
            return params;
        }

        if (hasText(pid)) {
            params.put("p_id", pid);
        }
        String goodsSign = request.getGoodsSign();
        String goodsId = request.getGoodsId();
        if (hasText(goodsSign)) {
            params.put("goods_sign", goodsSign.trim());
        } else if (hasText(goodsId)) {
            String trimmedId = goodsId.trim();
            if (trimmedId.matches("\\d+")) {
                params.put("goods_id_list", trimmedId);
            } else {
                params.put("goods_sign", trimmedId);
            }
        }
        if (hasText(customParameters)) {
            params.put("custom_parameters", customParameters);
        }
        params.put("generate_short_url", true);
        params.put("generate_we_app", true);
        params.put("itemInfo", true);
        String pddAuthId = getExtraConfig(config, "pdd_auth_id");
        if (hasText(pddAuthId)) {
            params.put("pdd_auth_id", pddAuthId.trim());
        }
        return params;
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode response) {
        JsonNode data = response.path("data");
        String shortUrl = firstText(data, "short_url", "mobile_short_url", "we_app_web_view_short_url");
        String longUrl = firstText(data, "url", "we_app_web_view_url");
        String mobileUrl = firstText(data, "mobile_url", "mobile_short_url");

        JsonNode itemInfo = data.path("itemInfo");
        BigDecimal groupPriceYuan = centsToYuan(firstDecimal(itemInfo, "min_group_price"));
        BigDecimal couponYuan = centsToYuan(firstDecimal(itemInfo, "coupon_discount"));
        BigDecimal actualPrice = subtractCoupon(groupPriceYuan, couponYuan, itemInfo.path("has_coupon").asBoolean(false));
        BigDecimal commissionRate = permilleToPercent(firstDecimal(itemInfo, "promotion_rate"));

        Map<String, Object> extraFields = new LinkedHashMap<>();
        JsonNode weAppInfo = data.path("we_app_info");
        if (weAppInfo.isObject() && !weAppInfo.isEmpty()) {
            String appId = firstText(weAppInfo, "app_id");
            String pagePath = firstText(weAppInfo, "page_path");
            if (hasText(appId)) {
                extraFields.put("weAppId", appId);
            }
            if (hasText(pagePath)) {
                extraFields.put("weAppPagePath", pagePath);
            }
        }
        return CpsPromotionLinkResult.builder()
                .shortUrl(firstNonBlank(shortUrl, longUrl))
                .longUrl(firstNonBlank(longUrl, shortUrl))
                .mobileUrl(firstNonBlank(mobileUrl, shortUrl))
                .actualPrice(actualPrice)
                .commissionRate(commissionRate)
                .extraFields(extraFields.isEmpty() ? null : extraFields)
                .rawPayload(response.toString())
                .build();
    }

    // ==================== 内容解析 ====================

    @Override
    public CpsContentParseResult parseContent(CpsContentParseRequest request, CpsVendorConfig config) {
        if (request == null || !hasText(request.getOriginalContent())) {
            return CpsContentParseResult.unsupported("CONTENT_REQUIRED", "待解析内容不能为空");
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("source_url", request.getOriginalContent().trim());
        if (hasText(config.getDefaultAdzoneId())) {
            params.put("pid", config.getDefaultAdzoneId().trim());
        }
        params.put("custom_parameters", firstNonBlank(getExtraConfig(config, "custom_parameters"), "{\"uid\":\"parse\"}"));
        params.put("itemInfo", true);

        JsonNode response = executeRequest(LINK_URL_CONVERT_PATH, params, config);
        if (response == null || !isSuccessResponse(response)) {
            return CpsContentParseResult.unsupported("PARSE_FAILED", extractSearchFailureReason(response));
        }
        JsonNode data = response.path("data");
        JsonNode itemInfo = data.path("itemInfo");
        String goodsSign = firstNonBlank(firstText(data, "goods_sign"), firstText(itemInfo, "goods_sign"));
        String goodsId = firstNonBlank(goodsSign, firstText(data, "goods_id"), firstText(itemInfo, "goods_id"));
        if (!hasText(goodsId)) {
            return CpsContentParseResult.unsupported("PARSE_EMPTY", "未能从订单侠响应中解析出拼多多商品ID");
        }
        return CpsContentParseResult.builder()
                .platformCode(getPlatformCode())
                .supported(true)
                .goodsId(goodsId)
                .goodsSign(goodsSign)
                .title(firstText(itemInfo, "goods_name"))
                .itemLink(firstText(data, "url", "short_url"))
                .sourceLink(request.getOriginalContent().trim())
                .build();
    }

    // ==================== 订单查询 ====================

    @Override
    protected String getOrderQueryApiPath() {
        return ORDER_LIST_PATH;
    }

    @Override
    protected Map<String, Object> buildOrderQueryParams(CpsOrderQueryRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("start_update_time", toUnixSeconds(request.getStartTime()));
        params.put("end_update_time", toUnixSeconds(request.getEndTime()));
        params.put("page", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("page_size", clamp(request.getPageSize(), 50, 10, 100));
        String pddAuthId = getExtraConfig(config, "pdd_auth_id");
        if (hasText(pddAuthId)) {
            params.put("pdd_auth_id", pddAuthId.trim());
        }
        return params;
    }

    @Override
    protected List<CpsOrderDTO> parseOrderQueryResponse(JsonNode response) {
        List<CpsOrderDTO> orders = new ArrayList<>();
        JsonNode data = response.path("data");
        if (!data.isArray()) {
            return orders;
        }
        for (JsonNode item : data) {
            int rawStatus = item.path("order_status").asInt(-1);
            int mappedStatus = mapPddNativeOrderStatus(rawStatus);
            int refundTag = (rawStatus == 4 || rawStatus == 10) ? 1 : 0;
            String rawCustomParams = firstText(item, "custom_parameters", "customParameters");

            orders.add(CpsOrderDTO.builder()
                    .platformCode(getPlatformCode())
                    .vendorCode(getVendorCode())
                    .platformOrderId(firstText(item, "order_sn", "order_id"))
                    .parentOrderId(firstText(item, "group_id"))
                    .itemId(firstText(item, "goods_sign", "goods_id"))
                    .itemTitle(firstText(item, "goods_name"))
                    .itemPic(normalizeUrl(firstText(item, "goods_thumbnail_url", "goods_image_url")))
                    .itemPrice(centsToYuan(firstDecimal(item, "goods_price")))
                    .finalPrice(centsToYuan(firstDecimal(item, "order_amount")))
                    .commissionRate(permilleToPercent(firstDecimal(item, "promotion_rate")))
                    .commissionAmount(centsToYuan(firstDecimal(item, "promotion_amount")))
                    .quantity(firstInt(item, "goods_quantity"))
                    .platformStatus(mappedStatus)
                    .refundTag(refundTag)
                    .orderTime(formatEpochTime(firstText(item, "order_create_time")))
                    .payTime(formatEpochTime(firstText(item, "order_pay_time")))
                    .receiveTime(formatEpochTime(firstText(item, "order_receive_time")))
                    .settleTime(formatEpochTime(firstText(item, "order_settle_time")))
                    .platformUpdateTime(formatEpochTime(firstText(item, "order_modify_at")))
                    .adzoneId(firstText(item, "p_id", "pid"))
                    .externalId(unwrapCustomParametersUid(rawCustomParams))
                    .extraFields(selectedFields(item, "order_status", "order_status_desc", "fail_reason",
                            "custom_parameters", "p_id", "goods_id", "goods_sign", "type"))
                    .rawPayload(item.toString())
                    .build());
        }
        return orders;
    }

    // ==================== 连接测试 ====================

    @Override
    protected String getTestConnectionApiPath() {
        return SEARCH_PATH;
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("keyword", "手机");
        params.put("page", 1);
        params.put("page_size", 10);
        return params;
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams(CpsVendorConfig config) {
        Map<String, Object> params = buildTestConnectionParams();
        if (config != null) {
            if (hasText(config.getDefaultAdzoneId())) {
                params.put("pid", config.getDefaultAdzoneId().trim());
            }
            String customParams = getExtraConfig(config, "custom_parameters");
            if (hasText(customParams)) {
                params.put("custom_parameters", customParams.trim());
            }
            String pddAuthId = getExtraConfig(config, "pdd_auth_id");
            if (hasText(pddAuthId)) {
                params.put("pdd_auth_id", pddAuthId.trim());
            }
        }
        return params;
    }

    // ==================== 私有方法 ====================

    private CpsGoodsItem parsePddGoodsItem(JsonNode item) {
        BigDecimal normalPriceYuan = centsToYuan(firstDecimal(item, "min_normal_price"));
        BigDecimal groupPriceYuan = centsToYuan(firstDecimal(item, "min_group_price"));
        boolean hasCoupon = item.path("has_coupon").asBoolean(false);
        BigDecimal couponYuan = hasCoupon ? centsToYuan(firstDecimal(item, "coupon_discount")) : BigDecimal.ZERO;
        BigDecimal actualPrice = subtractCoupon(groupPriceYuan != null ? groupPriceYuan : normalPriceYuan,
                couponYuan, hasCoupon);
        BigDecimal commissionRatePct = permilleToPercent(firstDecimal(item, "promotion_rate"));
        BigDecimal commissionAmount = null;
        if (actualPrice != null && commissionRatePct != null) {
            commissionAmount = actualPrice.multiply(commissionRatePct)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        }
        String goodsSign = firstText(item, "goods_sign");
        String goodsId = firstNonBlank(goodsSign, firstText(item, "goods_id"));

        return CpsGoodsItem.builder()
                .goodsId(goodsId)
                .goodsSign(goodsSign)
                .platformCode(getPlatformCode())
                .vendorCode(getVendorCode())
                .title(firstText(item, "goods_name"))
                .mainPic(normalizeUrl(firstText(item, "goods_image_url", "goods_thumbnail_url")))
                .originalPrice(normalPriceYuan != null ? normalPriceYuan : groupPriceYuan)
                .actualPrice(actualPrice)
                .couponPrice(hasCoupon ? couponYuan : null)
                .couponConditions(hasCoupon ? centsToYuan(firstDecimal(item, "coupon_min_order_amount")) : null)
                .couponTotalNum(firstLong(item, "coupon_total_quantity"))
                .couponRemainNum(firstLong(item, "coupon_remain_quantity"))
                .couponStartTime(formatEpochTime(firstText(item, "coupon_start_time")))
                .couponEndTime(formatEpochTime(firstText(item, "coupon_end_time")))
                .commissionRate(commissionRatePct)
                .commissionAmount(commissionAmount)
                .monthSales(parseSalesTip(firstText(item, "sales_tip")))
                .shopName(firstText(item, "mall_name"))
                .shopType(Integer.valueOf(3).equals(firstInt(item, "merchant_type")) ? 1 : 0)
                .categoryName(firstText(item, "category_name", "opt_name"))
                .sellingPoint(firstText(item, "goods_desc"))
                .source("dingdanxia:pdd_goods_search")
                .rawPayload(item.toString())
                .build();
    }

    private String buildCustomParameters(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        String trackingId = firstNonBlank(request.getExternalId(), request.getChannelId());
        if (hasText(trackingId)) {
            try {
                return objectMapper.writeValueAsString(Map.of("uid", trackingId));
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("拼多多归因参数序列化失败", e);
            }
        }
        return getExtraConfig(config, "custom_parameters");
    }

    private String unwrapCustomParametersUid(String raw) {
        if (!hasText(raw)) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            try {
                JsonNode node = objectMapper.readTree(trimmed);
                String uid = firstText(node, "uid", "sid", "externalId", "external_id");
                if (hasText(uid)) {
                    return uid;
                }
            } catch (Exception ignored) {
                // 非 JSON 时直接回退原始值
            }
        }
        return trimmed;
    }

    private int convertSortType(Integer sortType) {
        return switch (sortType == null ? 0 : sortType) {
            case 1 -> 6;  // 销量降序
            case 2 -> 9;  // 券后价升序
            case 3 -> 10; // 券后价降序
            case 4 -> 2;  // 佣金比例降序
            default -> 0; // 综合排序
        };
    }

    private int mapPddNativeOrderStatus(int rawStatus) {
        return switch (rawStatus) {
            case -1 -> 0;
            case 0, 1 -> 1;
            case 2, 3 -> 2;
            case 5 -> 3;
            case 4, 8, 10 -> -1;
            default -> rawStatus;
        };
    }

    private BigDecimal centsToYuan(BigDecimal cents) {
        return cents == null ? null : cents.movePointLeft(2);
    }

    private BigDecimal permilleToPercent(BigDecimal permille) {
        return permille == null ? null : permille.movePointLeft(1);
    }

    private long toCents(BigDecimal yuan) {
        return yuan.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).longValue();
    }

    private BigDecimal subtractCoupon(BigDecimal price, BigDecimal coupon, boolean hasCoupon) {
        if (price == null) {
            return null;
        }
        if (!hasCoupon || coupon == null || coupon.compareTo(BigDecimal.ZERO) <= 0) {
            return price;
        }
        BigDecimal discounted = price.subtract(coupon);
        return discounted.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : discounted;
    }

    protected long parseSalesTip(String salesTip) {
        if (!hasText(salesTip)) {
            return 0L;
        }
        Matcher matcher = NUMBER_PATTERN.matcher(salesTip);
        if (!matcher.find()) {
            return 0L;
        }
        try {
            BigDecimal number = new BigDecimal(matcher.group(1));
            if (salesTip.contains("万")) {
                number = number.multiply(BigDecimal.valueOf(10_000));
            }
            return number.setScale(0, RoundingMode.DOWN).longValue();
        } catch (NumberFormatException ignored) {
            return 0L;
        }
    }

}
