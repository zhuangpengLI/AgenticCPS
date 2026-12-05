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
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 折淘客-抖音联盟供应商客户端
 *
 * <p>基于折淘客开放平台抖音接口（https://www.zhetaoke.com/one/api3.aspx）：
 * <ul>
 *   <li>商品搜索：{@code GET/POST /api/open_douyin_product_search.ashx}</li>
 *   <li>商品详情：{@code GET/POST /api/open_douyin_product_detail.ashx}</li>
 *   <li>口令解析：{@code GET/POST /api/open_douyin_kouling_jiexi.ashx}</li>
 *   <li>商品转链：{@code GET/POST /api/open_douyin_zhuanlian.ashx}</li>
 *   <li>活动转链：{@code GET/POST /api/open_douyin_zhuanlian_activity.ashx}</li>
 *   <li>订单查询：{@code GET /api/open_lianmeng_orderList.ashx}（{@code san_pingtai_id=9}）</li>
 *   <li>连通测试：{@code GET /api/open_douyin_activity_list.ashx}</li>
 * </ul>
 * </p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class ZtkDouyinVendorClient extends AbstractZtkVendorClient {

    public static final String SEARCH_PATH = "/api/open_douyin_product_search.ashx";
    public static final String DETAIL_PATH = "/api/open_douyin_product_detail.ashx";
    public static final String PARSE_PATH = "/api/open_douyin_kouling_jiexi.ashx";
    public static final String LINK_PATH = "/api/open_douyin_zhuanlian.ashx";
    public static final String ACTIVITY_LINK_PATH = "/api/open_douyin_zhuanlian_activity.ashx";
    public static final String ACTIVITY_LIST_PATH = "/api/open_douyin_activity_list.ashx";

    private static final String SAN_PINGTAI_DOUYIN = "9";

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.DOUYIN.getCode();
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
                CpsVendorConfigField.required("authToken", true),
                CpsVendorConfigField.optional("apiBaseUrl", false),
                CpsVendorConfigField.optional("appSecret", true),
                CpsVendorConfigField.optional("defaultAdzoneId", false),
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
                        CpsGoodsSelectionOption.of("2", "价格升序"),
                        CpsGoodsSelectionOption.of("3", "价格降序"),
                        CpsGoodsSelectionOption.of("4", "佣金比例")))
                .supportedFilterKeys(List.of("priceLowerLimit", "priceUpperLimit", "categoryId", "minCommissionRate"))
                .pageLocalFilterKeys(List.of("minCommissionAmount", "hasCoupon"))
                .supportsNativeInitialFeed(true)
                .supportsCategoriesApi(false)
                .capabilityDesc("折淘客抖音支持商品搜索、抖口令解析、商品/活动转链及联盟订单同步")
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
        params.put("sid", resolveSid(config));
        if (hasText(request.getKeyword())) {
            params.put("title", request.getKeyword().trim());
        }
        if (hasText(request.getCategoryId()) && !"0".equals(request.getCategoryId().trim())) {
            params.put("first_cids", request.getCategoryId().trim());
        }
        if (request.getPriceLowerLimit() != null) {
            params.put("price_min", toCents(request.getPriceLowerLimit()));
        }
        if (request.getPriceUpperLimit() != null) {
            params.put("price_max", toCents(request.getPriceUpperLimit()));
        }
        if (request.getMinCommissionRate() != null) {
            params.put("cos_ratio_min", request.getMinCommissionRate().multiply(BigDecimal.valueOf(100))
                    .setScale(0, RoundingMode.HALF_UP).intValue());
        }
        applyDouyinSort(params, request.getSortType());
        params.put("page", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("page_size", clamp(request.getPageSize(), 20, 1, 20));
        return params;
    }

    private void applyDouyinSort(Map<String, Object> params, Integer sortType) {
        if (sortType == null) {
            return;
        }
        switch (sortType) {
            case 1 -> {
                params.put("search_type", 1);
                params.put("sort_type", 1);
            }
            case 2 -> {
                params.put("search_type", 2);
                params.put("sort_type", 0);
            }
            case 3 -> {
                params.put("search_type", 2);
                params.put("sort_type", 1);
            }
            case 4 -> {
                params.put("search_type", 4);
                params.put("sort_type", 1);
            }
            default -> params.put("search_type", 0);
        }
    }

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode responseRoot, CpsGoodsSearchRequest request) {
        JsonNode dataNode = responseRoot.path("data");
        if (dataNode.has("data") && dataNode.path("data").isObject()) {
            dataNode = dataNode.path("data");
        }
        JsonNode list = dataNode.path("products");
        if (!list.isArray()) {
            list = responseRoot.path("content");
        }
        List<CpsGoodsItem> items = new ArrayList<>();
        if (list.isArray()) {
            for (JsonNode node : list) {
                CpsGoodsItem item = parseDouyinGoodsItem(node);
                if (item != null) {
                    items.add(item);
                }
            }
        }
        int pageNo = request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo());
        int pageSize = clamp(request.getPageSize(), 20, 1, 20);
        Long total = firstLong(dataNode, "total");
        return CpsGoodsSearchResult.builder()
                .list(items)
                .total(total != null ? total : (long) items.size())
                .pageNo(pageNo)
                .pageSize(pageSize)
                .build();
    }

    private CpsGoodsItem parseDouyinGoodsItem(JsonNode node) {
        String productId = firstText(node, "product_id", "item_id");
        if (!hasText(productId)) {
            return null;
        }
        BigDecimal price = parseDouyinFen(node, "price");
        BigDecimal couponPrice = parseDouyinFen(node, "coupon_price");
        BigDecimal actualPrice = couponPrice != null && couponPrice.compareTo(BigDecimal.ZERO) > 0 ? couponPrice : price;
        BigDecimal cosRatio = firstDecimal(node, "cos_ratio", "kol_cos_ratio");
        // 抖音 cos_ratio 常见为万分比（如 1500=15%）或百分比（<=100）
        BigDecimal commRate = cosRatio == null ? null
                : (cosRatio.compareTo(BigDecimal.valueOf(100)) > 0
                ? cosRatio.divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP) : cosRatio);
        BigDecimal cosFee = parseDouyinFen(node, "cos_fee", "kol_cos_fee");
        return CpsGoodsItem.builder()
                .goodsId(productId)
                .platformCode(CpsPlatformCodeEnum.DOUYIN.getCode())
                .vendorCode(getVendorCode())
                .title(firstText(node, "title"))
                .mainPic(normalizeUrl(firstText(node, "cover", "img")))
                .originalPrice(price)
                .actualPrice(actualPrice)
                .couponPrice(price != null && actualPrice != null ? price.subtract(actualPrice).max(BigDecimal.ZERO) : null)
                .commissionRate(commRate)
                .commissionAmount(cosFee)
                .monthSales(firstLong(node, "sales"))
                .shopName(firstText(node, "shop_name"))
                .itemLink(normalizeUrl(firstText(node, "detail_url")))
                .source("折淘客抖音")
                .extraFields(selectedFields(node, "shop_id", "first_cid", "second_cid", "in_stock"))
                .rawPayload(node.toString())
                .build();
    }

    private BigDecimal parseDouyinFen(JsonNode node, String... fields) {
        Long fen = firstLong(node, fields);
        return fen == null ? null : BigDecimal.valueOf(fen).movePointLeft(2);
    }

    // ==================== 推广转链 ====================

    @Override
    protected String getPromotionLinkApiPath() {
        return LINK_PATH;
    }

    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("sid", resolveSid(config));
        params.put("product_url", firstNonBlank(request.getItemLink(), request.getOriginalContent(), request.getGoodsId()));
        if (hasText(request.getExternalId())) {
            params.put("external_info", request.getExternalId().trim());
        }
        return params;
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode responseRoot) {
        JsonNode data = responseRoot.path("data");
        if (data.has("data") && data.path("data").isObject()) {
            data = data.path("data");
        }
        String zlink = normalizeUrl(firstText(data, "dy_zlink", "zlink", "share_link", "coupon_link"));
        String deeplink = firstText(data, "dy_deeplink", "deeplink");
        String tpwd = firstText(data, "dy_password", "share_command");
        return CpsPromotionLinkResult.builder()
                .shortUrl(zlink)
                .longUrl(normalizeUrl(firstText(data, "share_link", "coupon_link", "dy_zlink")))
                .mobileUrl(deeplink)
                .tpwd(tpwd)
                .extraFields(selectedFields(data, "dy_zlink", "dy_deeplink", "dy_password", "coupon_link"))
                .rawPayload(responseRoot.toString())
                .build();
    }

    // ==================== 口令解析 ====================

    @Override
    public CpsContentParseResult parseContent(CpsContentParseRequest request, CpsVendorConfig config) {
        String content = request == null ? null : request.getOriginalContent();
        if (!hasText(content)) {
            return CpsContentParseResult.unsupported("CONTENT_EMPTY", "解析内容不能为空");
        }
        try {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("sid", resolveSid(config));
            params.put("command", content.trim());
            JsonNode response = executeRequest(PARSE_PATH, params, config);
            if (response == null || !isSuccessResponse(response)) {
                return CpsContentParseResult.unsupported("PARSE_FAILED", extractSearchFailureReason(response));
            }
            JsonNode data = response.path("data");
            if (data.has("data") && data.path("data").isObject()) {
                data = data.path("data");
            }
            JsonNode productInfo = data.path("command_info").path("product_info");
            if (!productInfo.isObject()) {
                productInfo = data.path("product_info");
            }
            String productId = firstText(productInfo, "product_id", "item_id");
            String link = normalizeUrl(firstText(productInfo, "detail_url"));
            if (!hasText(link)) {
                link = normalizeUrl(firstText(productInfo.path("share_info"), "zlink", "deeplink"));
            }
            if (!hasText(productId) && !hasText(link)) {
                return CpsContentParseResult.unsupported("GOODS_ID_NOT_FOUND", "折淘客未能从该抖口令中解析出商品信息");
            }
            return CpsContentParseResult.builder()
                    .platformCode(CpsPlatformCodeEnum.DOUYIN.getCode())
                    .supported(true)
                    .goodsId(productId)
                    .itemLink(link)
                    .title(firstText(productInfo, "title"))
                    .build();
        } catch (Exception e) {
            log.warn("[{}:{}] 抖音口令解析异常: type={}", getVendorCode(), getPlatformCode(),
                    e.getClass().getSimpleName());
            return CpsContentParseResult.unsupported("PARSE_ERROR", "折淘客抖音口令解析异常");
        }
    }

    // ==================== 订单查询（联盟统一订单 san_pingtai_id=9） ====================

    @Override
    protected String getOrderQueryApiPath() {
        return LIANMENG_ORDER_PATH;
    }

    @Override
    protected Map<String, Object> buildOrderQueryParams(CpsOrderQueryRequest request, CpsVendorConfig config) {
        return buildLianmengOrderParams(request, config, SAN_PINGTAI_DOUYIN);
    }

    @Override
    public CpsOrderPageResult queryOrderPage(CpsOrderQueryRequest request, CpsVendorConfig config) {
        return executeLianmengOrderPage(request, config, LIANMENG_ORDER_PATH, SAN_PINGTAI_DOUYIN,
                CpsPlatformCodeEnum.DOUYIN.getCode());
    }

    @Override
    protected List<CpsOrderDTO> parseOrderQueryResponse(JsonNode responseRoot) {
        return parseLianmengOrders(responseRoot, CpsPlatformCodeEnum.DOUYIN.getCode());
    }

    @Override
    protected CpsOrderPageResult resolveOrderPageResult(JsonNode response, CpsOrderQueryRequest request,
                                                        List<CpsOrderDTO> orders) {
        return resolveZtkArrayOrderPageResult(response, request, orders, 50);
    }

    // ==================== 连接测试 ====================

    @Override
    protected String getTestConnectionApiPath() {
        return ACTIVITY_LIST_PATH;
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        return new LinkedHashMap<>();
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams(CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("sid", resolveSid(config));
        params.put("page", 1);
        params.put("page_size", 1);
        return params;
    }

}
