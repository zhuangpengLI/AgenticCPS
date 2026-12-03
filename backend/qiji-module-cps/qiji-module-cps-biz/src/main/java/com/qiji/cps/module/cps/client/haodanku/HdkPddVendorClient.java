package com.qiji.cps.module.cps.client.haodanku;

import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.enums.CpsPlatformCodeEnum;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

/**
 * 好单库-拼多多供应商客户端
 *
 * <p>通过好单库 API 对接拼多多联盟。</p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class HdkPddVendorClient extends AbstractHdkVendorClient {

    private static final String SEARCH_API_PATH = "/pdd_goods_search";
    private static final String LIST_API_PATH = "/unify_pdd_itemlist";
    private static final String V2_API_HOST = "v2.api.haodanku.com";
    private static final String V3_API_HOST = "v3.api.haodanku.com";
    private static final int DEFAULT_SEARCH_PAGE_SIZE = 20;
    private static final int MIN_SEARCH_LIMIT = 10;
    private static final int MAX_SEARCH_LIMIT = 100;
    private static final int SEARCH_LIMIT_STEP = 10;

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.PDD.getCode();
    }

    @Override
    public CpsVendorSearchCapabilityProfile getSearchCapabilityProfile() {
        return CpsVendorSearchCapabilityProfile.builder()
                .supportedSearchModes(List.of("keyword", "goods_id"))
                .supportedSortOptions(List.of(
                        CpsGoodsSelectionOption.of("0", "综合"),
                        CpsGoodsSelectionOption.of("1", "月热销"),
                        CpsGoodsSelectionOption.of("2", "券后价升序"),
                        CpsGoodsSelectionOption.of("3", "券后价降序"),
                        CpsGoodsSelectionOption.of("4", "佣金比例")))
                .supportedFilterKeys(List.of("priceLowerLimit", "priceUpperLimit", "hasCoupon", "categoryId"))
                .pageLocalFilterKeys(List.of("minCommissionRate", "minCommissionAmount"))
                .initialFeedStrategies(List.of(
                        CpsGoodsSelectionOption.builder().value("hdk_pdd_list").label("好单库拼多多精选").tag("拼").description("拼多多精选商品列表").build()))
                .supportsNativeInitialFeed(true)
                .supportsVendorRanking(false)
                .supportsHotKeywordsApi(false)
                .supportsSuggestionsApi(false)
                .supportsCategoriesApi(false)
                .supportsImageSearch(false)
                .supportsSuperSearch(false)
                .capabilityDesc("好单库拼多多支持超级搜索、价格与有券筛选及排序；无词浏览优先拉取拼多多商品列表")
                .build();
    }

    @Override
    protected String getSearchApiPath() {
        // 好单库拼多多超级搜索统一使用 v2 接口；v3 统一接口需要额外的官方授权。
        return SEARCH_API_PATH;
    }

    @Override
    protected String resolveApiBaseUrl(String path, CpsVendorConfig config) {
        String baseUrl = super.resolveApiBaseUrl(path, config);
        if (SEARCH_API_PATH.equals(path) && baseUrl != null) {
            return baseUrl.replace(V3_API_HOST, V2_API_HOST);
        }
        if ((LIST_API_PATH.equals(path) || getOrderQueryApiPath().equals(path)) && baseUrl != null) {
            return baseUrl.replace(V2_API_HOST, V3_API_HOST);
        }
        return baseUrl;
    }

    @Override
    public CpsGoodsSearchResult searchGoods(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        if (request != null && ("haodanku_list".equalsIgnoreCase(request.getSearchMode())
                || (request.getKeyword() == null || request.getKeyword().isBlank()))) {
            try {
                Map<String, Object> params = new LinkedHashMap<>();
                params.put("min_id", resolveMinId(request));
                params.put("back", normalizeSearchLimit(resolveRequestedPageSize(request)));
                if (request.getCategoryId() != null && !request.getCategoryId().isBlank() && !"0".equals(request.getCategoryId().trim())) {
                    params.put("cat_id", request.getCategoryId().trim());
                }
                params.put("order", convertListOrder(request.getSortType()));
                JsonNode response = executeRequest(LIST_API_PATH, params, config);
                if (response != null && isSuccessResponse(response)) {
                    CpsGoodsSearchResult result = parseSearchResponse(response, request);
                    if (result != null && result.getList() != null && !result.getList().isEmpty()) {
                        return result;
                    }
                }
            } catch (Exception e) {
                log.debug("[haodanku:pdd] unify_pdd_itemlist unavailable: {}", e.getMessage());
            }
            if (request.getKeyword() == null || request.getKeyword().isBlank()) {
                return buildEmptyResult(request);
            }
        }
        return super.searchGoods(request, config);
    }

    private Integer convertListOrder(Integer sortType) {
        if (sortType == null) {
            return 1;
        }
        return switch (sortType) {
            case 1 -> 3; // 销量从高到低
            case 2 -> 4; // 券后价从低到高
            case 3 -> 5; // 券后价从高到低
            default -> 1; // 默认
        };
    }

    @Override
    protected Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("keyword", request.getKeyword());
        params.put("min_id", resolveMinId(request));
        params.put("limit", normalizeSearchLimit(resolveRequestedPageSize(request)));
        params.put("sort", convertSortType(request.getSortType()));
        params.put("is_coupon", request.getHasCoupon() == null ? 0 : request.getHasCoupon());
        if (request.getPriceLowerLimit() != null) {
            params.put("start_price", request.getPriceLowerLimit());
        }
        if (request.getPriceUpperLimit() != null) {
            params.put("end_price", request.getPriceUpperLimit());
        }
        if (config.getDefaultAdzoneId() != null) {
            params.put("pid", config.getDefaultAdzoneId());
        }
        return params;
    }

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode response, CpsGoodsSearchRequest request) {
        JsonNode data = response.path("data");
        int requestedPageSize = resolveRequestedPageSize(request);
        List<CpsGoodsItem> goodsList = new ArrayList<>();
        if (data.isArray()) {
            for (JsonNode item : data) {
                if (goodsList.size() >= requestedPageSize) {
                    break;
                }
                // 好单库 v2 的 itemprice/itemendprice 已经是元；兼容旧版 PDD 原生分字段。
                BigDecimal originalPrice = parseDecimal(item, "itemprice");
                if (originalPrice == null) {
                    BigDecimal priceInCent = parseDecimal(item, "min_normal_price");
                    originalPrice = priceInCent == null ? null : priceInCent.movePointLeft(2);
                }
                BigDecimal actualPrice = parseDecimal(item, "itemendprice");
                if (actualPrice == null) {
                    BigDecimal groupPriceInCent = parseDecimal(item, "min_group_price");
                    actualPrice = groupPriceInCent == null ? null : groupPriceInCent.movePointLeft(2);
                }

                goodsList.add(CpsGoodsItem.builder()
                        .goodsId(item.path("goods_sign").asText(null))
                        .goodsSign(item.path("goods_sign").asText(null))
                        .platformCode(getPlatformCode())
                        .title(firstText(item, "goodsname", "goods_name"))
                        .mainPic(firstText(item, "itempic", "goods_image_url"))
                        .originalPrice(originalPrice)
                        .actualPrice(actualPrice)
                        .couponPrice(parseDecimal(item, "couponmoney"))
                        .commissionRate(parseDecimal(item, "promotion_rate"))
                        .commissionAmount(parseDecimal(item, "commission"))
                        .monthSales(item.path("itemsale").asLong(0))
                        .shopName(firstText(item, "shopname", "mall_name"))
                        .vendorCode(getVendorCode())
                        .build());
            }
        }
        long total = response.hasNonNull("total") ? response.path("total").asLong(goodsList.size()) : goodsList.size();
        return CpsGoodsSearchResult.builder()
                .list(goodsList)
                .total(total)
                .nextPageId(firstText(response, "min_id"))
                .pageNo(request.getPageNo() == null ? 1 : request.getPageNo())
                .pageSize(requestedPageSize)
                .build();
    }

    @Override
    protected String getPromotionLinkApiPath() {
        return "/get_pdditems_link";
    }

    @Override
    protected String getPromotionLinkBaseUrl(CpsVendorConfig config) {
        String baseUrl = super.resolveApiBaseUrl(config);
        return baseUrl == null ? null : baseUrl.replace(V3_API_HOST, V2_API_HOST);
    }

    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("goods_sign", firstNonBlank(request.getGoodsSign(), request.getGoodsId()));
        params.put("pid", firstNonBlank(request.getAdzoneId(), config.getDefaultAdzoneId()));
        params.put("subUnionId", firstNonBlank(request.getExternalId(), request.getChannelId()));
        return params;
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode response) {
        JsonNode data = hdkPayload(response);
        return CpsPromotionLinkResult.builder()
                .shortUrl(data.path("short_url").asText(null))
                .longUrl(data.path("url").asText(null))
                .mobileUrl(data.path("mobile_url").asText(null))
                .build();
    }

    @Override
    protected String getOrderQueryApiPath() {
        return "/unify_pdd_order_list";
    }

    @Override
    protected Map<String, Object> buildOrderQueryParams(CpsOrderQueryRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("min_id", firstNonBlank(request.getPositionIndex(), String.valueOf(request.getPageNo())));
        params.put("back", request.getPageSize());
        params.put("date_type", mapHdkUnifyOrderDateType(request.getQueryType()));
        params.put("state", request.getOrderStatus() == null ? 0 : request.getOrderStatus());
        params.put("start_date", toHdkUnixSeconds(request.getStartTime()));
        params.put("end_date", toHdkUnixSeconds(request.getEndTime()));
        return params;
    }

    @Override
    protected List<CpsOrderDTO> parseOrderQueryResponse(JsonNode response) {
        List<CpsOrderDTO> orders = new ArrayList<>();
        JsonNode data = response.path("data");
        if (data.isArray()) {
            for (JsonNode item : data) {
                Integer rawStatus = firstInt(item, "order_status", "orderStatus");
                String rawExternal = firstText(item, "channel_code", "custom_parameters", "customParameters",
                        "channel", "external_id", "externalId", "sid");
                orders.add(CpsOrderDTO.builder()
                        .platformCode(getPlatformCode())
                        .vendorCode(getVendorCode())
                        .platformOrderId(firstText(item, "trade_id", "order_sn", "orderSn", "order_id", "orderId"))
                        .parentOrderId(firstText(item, "trade_parent_id", "parent_order_sn", "parentOrderSn"))
                        .itemId(firstText(item, "goods_sign", "goods_id", "goodsId", "item_id", "itemId"))
                        .itemTitle(firstText(item, "item_title", "goods_name", "goodsName", "title"))
                        .itemPic(firstText(item, "item_img", "goods_thumbnail_url", "goods_image_url", "itempic"))
                        .itemPrice(firstDecimal(item, "goods_price", "goods_price_amount", "min_group_price", "item_price"))
                        .finalPrice(firstNonZeroDecimal(item, "pay_price", "order_amount", "orderAmount", "order_pay_amount"))
                        .commissionRate(firstNonZeroDecimal(item, "commission_rate", "promotion_rate", "promotionRate"))
                        .commissionAmount(firstNonZeroDecimal(item, "actual_money", "predict_money", "promotion_amount", "promotionAmount"))
                        .platformStatus(mapHdkOrderStatus(rawStatus))
                        .refundTag(Integer.valueOf(3).equals(rawStatus) ? 1 : 0)
                        .orderTime(hdkOrderTime(firstText(item, "create_time", "order_create_time", "orderCreateTime")))
                        .payTime(hdkOrderTime(firstText(item, "paid_time", "order_pay_time", "orderPayTime")))
                        .receiveTime(hdkOrderTime(firstText(item, "order_receive_time", "receive_time", "confirm_time")))
                        .settleTime(hdkOrderTime(firstText(item, "earning_time", "settled_at", "settle_time")))
                        .platformUpdateTime(hdkOrderTime(firstText(item, "update_time", "updated_at", "order_modify_at")))
                        .externalId(unwrapCustomParametersUid(rawExternal))
                        .extraFields(selectedFields(item, "order_status", "settled_status", "channel_code",
                                "custom_parameters", "customParameters", "refund_time", "fail_reason", "price_compare_status"))
                        .rawPayload(item.toString())
                        .build());
            }
        }
        return orders;
    }

    private String unwrapCustomParametersUid(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            try {
                JsonNode node = objectMapper.readTree(trimmed);
                String uid = firstText(node, "uid", "sid", "externalId", "external_id");
                if (uid != null) {
                    return uid;
                }
            } catch (Exception ignored) {
                // Fall back to raw value if not valid JSON.
            }
        }
        return trimmed;
    }

    @Override
    protected String getTestConnectionApiPath() {
        return SEARCH_API_PATH;
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        Map<String, Object> params = new HashMap<>();
        params.put("keyword", "手机");
        params.put("min_id", 1);
        params.put("limit", 10);
        return params;
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams(CpsVendorConfig config) {
        Map<String, Object> params = buildTestConnectionParams();
        if (config != null && config.getDefaultAdzoneId() != null
                && !config.getDefaultAdzoneId().isBlank()) {
            params.put("pid", config.getDefaultAdzoneId().trim());
        }
        return params;
    }

    private Integer convertSortType(Integer sortType) {
        return switch (sortType == null ? 0 : sortType) {
            case 1 -> 2;
            case 2 -> 4;
            case 3 -> 5;
            case 4 -> 6;
            default -> 0;
        };
    }

    private int resolveRequestedPageSize(CpsGoodsSearchRequest request) {
        return request.getPageSize() == null ? DEFAULT_SEARCH_PAGE_SIZE : Math.max(1, request.getPageSize());
    }

    private int normalizeSearchLimit(int requestedPageSize) {
        // 好单库拼多多搜索仅接受 10 到 100 的十倍数，业务侧可继续请求更小的结果集。
        int cappedPageSize = Math.max(MIN_SEARCH_LIMIT, Math.min(MAX_SEARCH_LIMIT, requestedPageSize));
        return ((cappedPageSize + SEARCH_LIMIT_STEP - 1) / SEARCH_LIMIT_STEP) * SEARCH_LIMIT_STEP;
    }

}
