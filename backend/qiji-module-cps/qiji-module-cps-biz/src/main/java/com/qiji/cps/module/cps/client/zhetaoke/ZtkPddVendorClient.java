package com.qiji.cps.module.cps.client.zhetaoke;

import com.fasterxml.jackson.databind.JsonNode;
import com.qiji.cps.module.cps.client.CpsVendorCapability;
import com.qiji.cps.module.cps.client.CpsVendorConfigField;
import com.qiji.cps.module.cps.client.CpsVendorConfigSchema;
import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.enums.CpsPlatformCodeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 折淘客-拼多多（多多进宝）供应商客户端
 *
 * <p>基于折淘客开放平台拼多多接口（https://www.zhetaoke.com/one/api3.aspx）：
 * <ul>
 *   <li>商品搜索/详版详情：{@code GET /api/open_pdd_goods_detail_search_new.ashx}</li>
 *   <li>商品简版详情/解析：{@code GET /api/open_pdd_goods_detail_get_new.ashx}</li>
 *   <li>标准类目：{@code GET /api/open_pdd_goods_cats_new.ashx}</li>
 *   <li>推广转链：{@code GET /api/open_pdd_zhuanlian_new.ashx}</li>
 *   <li>订单查询：{@code GET /api/open_pdd_dingdan_new.ashx}</li>
 * </ul>
 * 注意：拼多多接口均需配置 {@code extraConfig.pddAppKey} 与 {@code extraConfig.pddAppSecret}。
 * </p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class ZtkPddVendorClient extends AbstractZtkVendorClient {

    public static final String SEARCH_PATH = "/api/open_pdd_goods_detail_search_new.ashx";
    public static final String DETAIL_PATH = "/api/open_pdd_goods_detail_get_new.ashx";
    public static final String CATS_PATH = "/api/open_pdd_goods_cats_new.ashx";
    public static final String LINK_PATH = "/api/open_pdd_zhuanlian_new.ashx";
    public static final String ORDER_PATH = "/api/open_pdd_dingdan_new.ashx";

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.PDD.getCode();
    }

    @Override
    public Set<CpsVendorCapability> getCapabilities() {
        return EnumSet.of(
                CpsVendorCapability.GOODS_SEARCH,
                CpsVendorCapability.CONTENT_PARSE,
                CpsVendorCapability.PROMOTION_LINK,
                CpsVendorCapability.ORDER_QUERY,
                CpsVendorCapability.CONNECTION_TEST);
    }

    @Override
    public CpsVendorConfigSchema getConfigSchema() {
        return new CpsVendorConfigSchema(List.of(
                CpsVendorConfigField.required("appKey", true),
                CpsVendorConfigField.required("defaultAdzoneId", false),
                CpsVendorConfigField.optional("apiBaseUrl", false),
                CpsVendorConfigField.optional("appSecret", true),
                CpsVendorConfigField.optional("authToken", true),
                CpsVendorConfigField.optional("timeoutMs", false),
                CpsVendorConfigField.optional("rateLimitPerMinute", false),
                CpsVendorConfigField.optional("retryMaxAttempts", false)
        ));
    }

    @Override
    public CpsVendorSearchCapabilityProfile getSearchCapabilityProfile() {
        return CpsVendorSearchCapabilityProfile.builder()
                .supportedSearchModes(List.of("keyword", "goods_id", "link_parse"))
                .supportedSortOptions(List.of(
                        CpsGoodsSelectionOption.of("0", "综合"),
                        CpsGoodsSelectionOption.of("1", "销量降序"),
                        CpsGoodsSelectionOption.of("2", "券后价升序"),
                        CpsGoodsSelectionOption.of("3", "券后价降序"),
                        CpsGoodsSelectionOption.of("4", "佣金比例")))
                .supportedFilterKeys(List.of("priceLowerLimit", "priceUpperLimit", "hasCoupon", "categoryId"))
                .pageLocalFilterKeys(List.of("minCommissionRate", "minCommissionAmount"))
                .supportsNativeInitialFeed(false)
                .supportsCategoriesApi(true)
                .capabilityDesc("折淘客拼多多支持关键词/商品链接搜索、标准类目加载、高效转链与增量订单同步")
                .build();
    }

    private void injectPddAppCredentials(Map<String, Object> params, CpsVendorConfig config) {
        String pddAppKey = firstNonBlank(getExtraConfig(config, "pddAppKey"), getExtraConfig(config, "pdd_app_key"));
        String pddAppSecret = firstNonBlank(getExtraConfig(config, "pddAppSecret"), getExtraConfig(config, "pdd_app_secret"));
        if (hasText(pddAppKey)) {
            params.put("pdd_app_key", pddAppKey);
        }
        if (hasText(pddAppSecret)) {
            params.put("pdd_app_secret", pddAppSecret);
        }
    }

    private String buildPddCustomParameters(String externalId) {
        if (!hasText(externalId)) {
            return null;
        }
        String sanitized = externalId.trim().replace("\"", "").replace("\\", "");
        if (sanitized.length() > 36) {
            sanitized = sanitized.substring(0, 36);
        }
        // AbstractAggregatorVendorClient.buildUrlWithParams 会执行标准 UTF-8 URL 编码
        return "{\"uid\":\"" + sanitized + "\",\"sid\":\"\"}";
    }

    // ==================== 商品搜索与类目 ====================

    @Override
    protected String getSearchApiPath() {
        return SEARCH_PATH;
    }

    @Override
    protected Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        injectPddAppCredentials(params, config);
        if (hasText(config.getDefaultAdzoneId())) {
            params.put("pid", config.getDefaultAdzoneId().trim());
        }
        if (hasText(request.getKeyword())) {
            params.put("keyword", request.getKeyword().trim());
        }
        params.put("page", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("page_size", clamp(request.getPageSize(), 20, 1, 100));
        if (hasText(request.getCategoryId()) && !"0".equals(request.getCategoryId().trim())) {
            params.put("cat_id", request.getCategoryId().trim());
        }
        if (Integer.valueOf(1).equals(request.getHasCoupon())) {
            params.put("with_coupon", "true");
        }
        Integer sortType = convertPddSortType(request.getSortType());
        if (sortType != null) {
            params.put("sort_type", sortType);
        }
        return params;
    }

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode responseRoot, CpsGoodsSearchRequest request) {
        JsonNode wrapper = responseRoot.has("goods_search_response")
                ? responseRoot.path("goods_search_response")
                : responseRoot;
        JsonNode list = wrapper.path("goods_list");
        List<CpsGoodsItem> items = new ArrayList<>();
        if (list.isArray()) {
            for (JsonNode node : list) {
                CpsGoodsItem item = parsePddGoodsItem(node);
                if (item != null) {
                    items.add(item);
                }
            }
        }
        int pageNo = request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo());
        int pageSize = clamp(request.getPageSize(), 20, 1, 100);
        Long total = firstLong(wrapper, "total_count", "total");
        return CpsGoodsSearchResult.builder()
                .list(items)
                .total(total != null ? total : (long) items.size())
                .pageNo(pageNo)
                .pageSize(pageSize)
                .build();
    }

    @Override
    public List<CpsGoodsSelectionOption> fetchCategories(CpsVendorConfig config) {
        try {
            Map<String, Object> params = new LinkedHashMap<>();
            injectPddAppCredentials(params, config);
            params.put("parent_cat_id", 0);
            JsonNode response = executeRequest(CATS_PATH, params, config);
            if (response == null || !isSuccessResponse(response)) {
                return Collections.emptyList();
            }
            JsonNode cats = response.path("goods_cats_get_response").path("goods_cats_list");
            if (!cats.isArray()) {
                return Collections.emptyList();
            }
            List<CpsGoodsSelectionOption> options = new ArrayList<>();
            for (JsonNode node : cats) {
                String catId = firstText(node, "cat_id");
                String catName = firstText(node, "cat_name");
                if (hasText(catId) && hasText(catName)) {
                    options.add(CpsGoodsSelectionOption.of(catId, catName));
                }
            }
            return options;
        } catch (Exception e) {
            log.warn("[{}:{}] 获取拼多多类目失败: type={}", getVendorCode(), getPlatformCode(),
                    e.getClass().getSimpleName());
            return Collections.emptyList();
        }
    }

    private CpsGoodsItem parsePddGoodsItem(JsonNode node) {
        String goodsSign = firstText(node, "goods_sign");
        String goodsId = firstNonBlank(firstText(node, "goods_id"), goodsSign);
        if (!hasText(goodsId)) {
            return null;
        }
        BigDecimal originalPrice = fenToYuan(firstLong(node, "min_group_price", "min_normal_price"));
        BigDecimal couponPrice = fenToYuan(firstLong(node, "coupon_discount"));
        BigDecimal actualPrice = originalPrice == null ? null
                : (couponPrice != null ? originalPrice.subtract(couponPrice).max(BigDecimal.ZERO) : originalPrice);
        // 拼多多 promotion_rate 为千分比（例如 150 表示 15.0%）
        BigDecimal promotionRate = firstDecimal(node, "promotion_rate");
        BigDecimal commissionRate = promotionRate == null ? null
                : promotionRate.divide(BigDecimal.TEN, 2, RoundingMode.HALF_UP);
        BigDecimal commissionAmount = (actualPrice != null && commissionRate != null)
                ? actualPrice.multiply(commissionRate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : null;
        return CpsGoodsItem.builder()
                .goodsId(goodsId)
                .goodsSign(goodsSign)
                .platformCode(CpsPlatformCodeEnum.PDD.getCode())
                .vendorCode(getVendorCode())
                .title(firstText(node, "goods_name"))
                .mainPic(normalizeUrl(firstText(node, "goods_thumbnail_url", "goods_image_url")))
                .originalPrice(originalPrice)
                .actualPrice(actualPrice)
                .couponPrice(couponPrice)
                .couponTotalNum(firstLong(node, "coupon_total_quantity"))
                .couponRemainNum(firstLong(node, "coupon_remain_quantity"))
                .commissionRate(commissionRate)
                .commissionAmount(commissionAmount)
                .monthSales(parseSalesTip(firstText(node, "sales_tip")))
                .shopName(firstText(node, "mall_name"))
                .shopType(Boolean.TRUE.equals(firstBoolean(node, "has_mall_coupon")) ? 1 : 0)
                .brandName(firstText(node, "brand_name"))
                .categoryName(firstText(node, "category_name", "opt_name"))
                .couponStartTime(normalizeDateTime(firstText(node, "coupon_start_time")))
                .couponEndTime(normalizeDateTime(firstText(node, "coupon_end_time")))
                .source("折淘客拼多多")
                .extraFields(selectedFields(node, "goods_sign", "mall_id", "opt_id"))
                .rawPayload(node.toString())
                .build();
    }

    private Integer convertPddSortType(Integer sortType) {
        if (sortType == null) {
            return 0;
        }
        return switch (sortType) {
            case 1 -> 6;
            case 2 -> 9;
            case 3 -> 10;
            case 4 -> 2;
            default -> 0;
        };
    }

    // ==================== 推广转链 ====================

    @Override
    protected String getPromotionLinkApiPath() {
        return LINK_PATH;
    }

    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        injectPddAppCredentials(params, config);
        params.put("pid", firstNonBlank(request.getAdzoneId(), config.getDefaultAdzoneId()));
        String target = firstNonBlank(request.getGoodsSign(), request.getItemLink(),
                request.getOriginalContent(), request.getGoodsId());
        if (hasText(target)) {
            params.put("source_url", target);
        }
        String customParams = buildPddCustomParameters(request.getExternalId());
        if (hasText(customParams)) {
            params.put("custom_parameters", customParams);
        }
        return params;
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode responseRoot) {
        JsonNode data = responseRoot.path("goods_zs_unit_generate_response");
        if (data.isMissingNode() || data.isNull()) {
            JsonNode list = responseRoot.path("goods_promotion_url_generate_response").path("goods_promotion_url_list");
            data = list.isArray() && !list.isEmpty() ? list.get(0) : responseRoot;
        }
        String shortUrl = normalizeUrl(firstText(data, "mobile_short_url", "short_url", "multi_group_short_url"));
        String longUrl = normalizeUrl(firstText(data, "url", "multi_group_url"));
        String mobileUrl = normalizeUrl(firstText(data, "mobile_url", "multi_group_mobile_url"));
        return CpsPromotionLinkResult.builder()
                .shortUrl(firstNonBlank(shortUrl, mobileUrl, longUrl))
                .longUrl(longUrl)
                .mobileUrl(mobileUrl)
                .extraFields(selectedFields(data, "multi_group_short_url", "multi_group_mobile_short_url", "schema_url"))
                .rawPayload(responseRoot.toString())
                .build();
    }

    // ==================== 内容解析 ====================

    @Override
    public CpsContentParseResult parseContent(CpsContentParseRequest request, CpsVendorConfig config) {
        String content = request == null ? null : request.getOriginalContent();
        if (!hasText(content)) {
            return CpsContentParseResult.unsupported("CONTENT_EMPTY", "解析内容不能为空");
        }
        try {
            Map<String, Object> params = new LinkedHashMap<>();
            injectPddAppCredentials(params, config);
            if (hasText(config.getDefaultAdzoneId())) {
                params.put("pid", config.getDefaultAdzoneId().trim());
            }
            params.put("goods_sign", content.trim());
            JsonNode response = executeRequest(DETAIL_PATH, params, config);
            if (response == null || !isSuccessResponse(response)) {
                return CpsContentParseResult.unsupported("PARSE_FAILED", extractSearchFailureReason(response));
            }
            JsonNode list = response.path("goods_detail_response").path("goods_details");
            JsonNode data = list.isArray() && !list.isEmpty() ? list.get(0) : response;
            String goodsSign = firstText(data, "goods_sign");
            String goodsId = firstNonBlank(firstText(data, "goods_id"), goodsSign);
            if (!hasText(goodsId)) {
                return CpsContentParseResult.unsupported("GOODS_ID_NOT_FOUND", "未能解析拼多多商品标识");
            }
            return CpsContentParseResult.builder()
                    .platformCode(CpsPlatformCodeEnum.PDD.getCode())
                    .supported(true)
                    .goodsId(goodsId)
                    .goodsSign(goodsSign)
                    .title(firstText(data, "goods_name"))
                    .build();
        } catch (Exception e) {
            log.warn("[{}:{}] 解析拼多多内容异常: type={}", getVendorCode(), getPlatformCode(),
                    e.getClass().getSimpleName());
            return CpsContentParseResult.unsupported("PARSE_ERROR", "折淘客拼多多内容解析异常");
        }
    }

    // ==================== 订单查询 ====================

    @Override
    protected String getOrderQueryApiPath() {
        return ORDER_PATH;
    }

    @Override
    protected Map<String, Object> buildOrderQueryParams(CpsOrderQueryRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        injectPddAppCredentials(params, config);
        Long startSec = toUnixSeconds(request.getStartTime());
        Long endSec = toUnixSeconds(request.getEndTime());
        if (startSec != null) {
            params.put("start_update_time", startSec);
        }
        if (endSec != null) {
            params.put("end_update_time", endSec);
        }
        params.put("page", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("page_size", clamp(request.getPageSize(), 50, 1, 50));
        params.put("return_count", "true");
        return params;
    }

    @Override
    protected List<CpsOrderDTO> parseOrderQueryResponse(JsonNode responseRoot) {
        List<CpsOrderDTO> orders = new ArrayList<>();
        JsonNode list = responseRoot.path("order_list_get_response").path("order_list");
        if (!list.isArray()) {
            return orders;
        }
        for (JsonNode node : list) {
            String orderSn = firstText(node, "order_sn");
            if (!hasText(orderSn)) {
                continue;
            }
            Integer rawStatus = firstInt(node, "order_status");
            int platformStatus = mapPddOrderStatus(rawStatus);
            BigDecimal payPrice = fenToYuan(firstLong(node, "order_amount"));
            BigDecimal commission = fenToYuan(firstLong(node, "promotion_amount"));
            BigDecimal promoRate = firstDecimal(node, "promotion_rate");
            BigDecimal commissionRate = promoRate == null ? null
                    : promoRate.divide(BigDecimal.TEN, 2, RoundingMode.HALF_UP);
            String externalId = extractUidFromCustomParameters(firstText(node, "custom_parameters"));

            orders.add(CpsOrderDTO.builder()
                    .platformOrderId(orderSn)
                    .parentOrderId(orderSn)
                    .platformCode(CpsPlatformCodeEnum.PDD.getCode())
                    .vendorCode(getVendorCode())
                    .itemId(firstNonBlank(firstText(node, "goods_id"), firstText(node, "goods_sign")))
                    .itemTitle(firstText(node, "goods_name"))
                    .itemPic(normalizeUrl(firstText(node, "goods_thumbnail_url")))
                    .itemPrice(fenToYuan(firstLong(node, "goods_price")))
                    .finalPrice(payPrice)
                    .commissionRate(commissionRate)
                    .commissionAmount(commission)
                    .quantity(firstNonNullInt(firstInt(node, "goods_quantity"), 1))
                    .platformStatus(platformStatus)
                    .orderTime(normalizeDateTime(firstText(node, "order_create_time")))
                    .payTime(normalizeDateTime(firstText(node, "order_pay_time")))
                    .receiveTime(normalizeDateTime(firstText(node, "order_receive_time")))
                    .settleTime(normalizeDateTime(firstText(node, "order_settle_time")))
                    .platformUpdateTime(normalizeDateTime(firstText(node, "order_modify_at", "order_pay_time")))
                    .adzoneId(firstText(node, "p_id"))
                    .externalId(externalId)
                    .refundTag(platformStatus == -1 ? 1 : 0)
                    .extraFields(selectedFields(node, "order_status", "order_status_desc", "goods_sign", "custom_parameters"))
                    .rawPayload(node.toString())
                    .build());
        }
        return orders;
    }

    @Override
    protected CpsOrderPageResult resolveOrderPageResult(JsonNode response, CpsOrderQueryRequest request,
                                                        List<CpsOrderDTO> orders) {
        JsonNode wrapper = response == null ? null : response.path("order_list_get_response");
        Long total = firstLong(wrapper, "total_count", "total");
        int pageNo = request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo());
        int pageSize = clamp(request.getPageSize(), 50, 1, 50);
        if (total != null) {
            boolean more = (long) pageNo * pageSize < total;
            return CpsOrderPageResult.page(orders, more ? pageNo + 1 : null, more);
        }
        return resolveZtkArrayOrderPageResult(wrapper, request, orders, 50);
    }

    private int mapPddOrderStatus(Integer rawStatus) {
        if (rawStatus == null) {
            return 0;
        }
        return switch (rawStatus) {
            case 0, 1 -> 1;        // 已支付 / 已成团
            case 2, 3 -> 2;        // 确认收货 / 审核成功
            case 5 -> 3;           // 已经结算
            case 4, 8, 10 -> -1;   // 审核失败 / 非多多进宝商品 / 已处罚
            default -> 0;
        };
    }

    private String extractUidFromCustomParameters(String customParameters) {
        if (!hasText(customParameters)) {
            return null;
        }
        try {
            JsonNode parsed = objectMapper.readTree(customParameters);
            return firstText(parsed, "uid", "externalId", "sid");
        } catch (Exception ignored) {
            return customParameters.trim();
        }
    }

    private BigDecimal fenToYuan(Long fen) {
        if (fen == null) {
            return null;
        }
        return BigDecimal.valueOf(fen).movePointLeft(2);
    }

    private Long parseSalesTip(String salesTip) {
        if (!hasText(salesTip)) {
            return null;
        }
        String clean = salesTip.replace("+", "").replace("件", "").trim();
        try {
            if (clean.endsWith("万")) {
                BigDecimal num = new BigDecimal(clean.substring(0, clean.length() - 1));
                return num.multiply(BigDecimal.valueOf(10000)).longValue();
            }
            return Long.valueOf(clean.replaceAll("\\D+", ""));
        } catch (Exception ignored) {
            return null;
        }
    }

    // ==================== 连接测试 ====================

    @Override
    protected String getTestConnectionApiPath() {
        return CATS_PATH;
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        return new LinkedHashMap<>();
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams(CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        injectPddAppCredentials(params, config);
        params.put("parent_cat_id", 0);
        return params;
    }

}
