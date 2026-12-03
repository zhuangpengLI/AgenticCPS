package com.qiji.cps.module.cps.client.haodanku;

import com.fasterxml.jackson.databind.JsonNode;
import com.qiji.cps.module.cps.client.dto.CpsGoodsItem;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSearchResult;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSelectionOption;
import com.qiji.cps.module.cps.client.dto.CpsOrderDTO;
import com.qiji.cps.module.cps.client.dto.CpsOrderPageResult;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.dto.CpsOrderQueryRequest;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkRequest;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkResult;
import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import com.qiji.cps.module.cps.client.dto.CpsVendorSearchCapabilityProfile;
import com.qiji.cps.module.cps.enums.CpsPlatformCodeEnum;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 好单库唯品会供应商客户端。 */
@Component
public class HdkVipVendorClient extends AbstractHdkVendorClient {

    private static final String LIST_API_PATH = "/unify_vip_item_list";

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.VIP.getCode();
    }

    @Override
    public CpsVendorSearchCapabilityProfile getSearchCapabilityProfile() {
        return CpsVendorSearchCapabilityProfile.builder()
                .supportedSearchModes(List.of("keyword", "goods_id", "link_parse"))
                .supportedSortOptions(List.of(
                        CpsGoodsSelectionOption.of("0", "综合")))
                .supportedFilterKeys(List.of("priceLowerLimit", "priceUpperLimit", "categoryId"))
                .pageLocalFilterKeys(List.of("hasCoupon", "minCommissionRate", "minCommissionAmount", "minMonthSales", "brandOnly"))
                .initialFeedStrategies(List.of(
                        CpsGoodsSelectionOption.builder().value("hdk_vip_list").label("好单库唯品会特卖").tag("特").description("唯品会特卖精选列表").build()))
                .supportsNativeInitialFeed(true)
                .supportsVendorRanking(false)
                .supportsHotKeywordsApi(false)
                .supportsSuggestionsApi(false)
                .supportsCategoriesApi(false)
                .supportsImageSearch(false)
                .supportsSuperSearch(false)
                .capabilityDesc("好单库唯品会支持关键词/商品ID/链接搜索与价位筛选；无词浏览优先拉取唯品会精选列表")
                .build();
    }

    @Override
    protected String resolveApiBaseUrl(CpsVendorConfig config) {
        String baseUrl = super.resolveApiBaseUrl(config);
        return baseUrl == null ? null : baseUrl.replace("v2.api.haodanku.com", "v3.api.haodanku.com");
    }

    @Override
    protected String resolveApiBaseUrl(String path, CpsVendorConfig config) {
        if (getSearchApiPath().equals(path)) {
            String baseUrl = super.resolveApiBaseUrl(config);
            return baseUrl == null ? null : baseUrl.replace("v3.api.haodanku.com", "v2.api.haodanku.com");
        }
        return resolveApiBaseUrl(config);
    }

    @Override
    protected String getSearchApiPath() {
        return "/vip_goods_search";
    }

    @Override
    public CpsGoodsSearchResult searchGoods(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        if (request != null && ("haodanku_list".equalsIgnoreCase(request.getSearchMode())
                || !org.springframework.util.StringUtils.hasText(request.getKeyword()))) {
            try {
                Map<String, Object> params = new LinkedHashMap<>();
                params.put("min_id", resolveMinId(request));
                params.put("back", request.getPageSize() == null ? 20 : request.getPageSize());
                JsonNode response = executeRequest(LIST_API_PATH, params, config);
                if (response != null && isSuccessResponse(response)) {
                    CpsGoodsSearchResult result = parseSearchResponse(response, request);
                    if (result != null && result.getList() != null && !result.getList().isEmpty()) {
                        return result;
                    }
                }
            } catch (Exception ignored) {
                // Fall back to search endpoint with category or seed keyword if caller provided one.
            }
            if (!org.springframework.util.StringUtils.hasText(request.getKeyword())
                    && (!org.springframework.util.StringUtils.hasText(request.getCategoryId()) || "0".equals(request.getCategoryId().trim()))) {
                return buildEmptyResult(request);
            }
        }
        return super.searchGoods(request, config);
    }

    @Override
    protected Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        String kw = request.getKeyword();
        if (!org.springframework.util.StringUtils.hasText(kw)) {
            kw = (org.springframework.util.StringUtils.hasText(request.getCategoryId()) && !"0".equals(request.getCategoryId().trim()))
                    ? request.getCategoryId().trim() : "特卖";
        } else if ("link".equalsIgnoreCase(request.getSearchField()) || "link_parse".equalsIgnoreCase(request.getSearchField()) || kw.contains("vip.com")) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?:detail-|goodsId=)(\\d+)").matcher(kw);
            if (m.find()) {
                kw = m.group(1);
            }
        }
        params.put("keyword", kw);
        params.put("min_id", resolveMinId(request));
        params.put("min_size", request.getPageSize() == null ? 20 : request.getPageSize());
        if (request.getPriceLowerLimit() != null) {
            params.put("start_price", request.getPriceLowerLimit());
        }
        if (request.getPriceUpperLimit() != null) {
            params.put("end_price", request.getPriceUpperLimit());
        }
        return params;
    }

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode response, CpsGoodsSearchRequest request) {
        JsonNode data = response.path("data");
        List<CpsGoodsItem> goodsList = new ArrayList<>();
        if (data.isArray()) {
            for (JsonNode item : data) {
                CpsGoodsItem goods = CpsGoodsItem.builder()
                        .goodsId(firstText(item, "goodsid", "goodsId", "goods_id"))
                        .platformCode(getPlatformCode())
                        .vendorCode(getVendorCode())
                        .title(firstText(item, "itemtitle", "goodsName", "goods_name"))
                        .mainPic(firstText(item, "itempic", "goodsMainPicture", "goods_main_picture"))
                        .originalPrice(firstDecimal(item, "itemprice", "marketPrice", "market_price"))
                        .actualPrice(firstDecimal(item, "itemendprice", "vipPrice", "vip_price"))
                        .couponPrice(firstDecimal(item, "couponmoney", "coupon_money", "couponPrice"))
                        .commissionRate(firstDecimal(item, "tkrates", "commissionRate", "commission_rate"))
                        .commissionAmount(firstDecimal(item, "tkmoney", "commission"))
                        .brandName(firstText(item, "brandname", "brandName", "brand_name"))
                        .monthSales(firstLong(item, "itemsale", "productSales"))
                        .rawPayload(item.toString())
                        .build();

                if (request.getMinCommissionRate() != null && goods.getCommissionRate() != null
                        && goods.getCommissionRate().compareTo(request.getMinCommissionRate()) < 0) {
                    continue;
                }
                if (request.getMinMonthSales() != null && goods.getMonthSales() != null
                        && goods.getMonthSales() < request.getMinMonthSales()) {
                    continue;
                }
                if (Integer.valueOf(1).equals(request.getHasCoupon())) {
                    if (goods.getCouponPrice() == null || goods.getCouponPrice().compareTo(java.math.BigDecimal.ZERO) <= 0) {
                        continue;
                    }
                }
                if (Boolean.TRUE.equals(request.getBrandOnly()) && !org.springframework.util.StringUtils.hasText(goods.getBrandName())) {
                    continue;
                }
                goodsList.add(goods);
            }
        }
        return CpsGoodsSearchResult.builder()
                .list(goodsList)
                .total(response.path("total").asLong(-1L))
                .nextPageId(firstText(response, "min_id"))
                .pageNo(request.getPageNo() == null ? 1 : request.getPageNo())
                .pageSize(request.getPageSize() == null ? 20 : request.getPageSize())
                .build();
    }

    @Override
    protected String getPromotionLinkApiPath() {
        return "/unify_vip_item_convert";
    }

    @Override protected String getPromotionLinkApiPath(CpsVendorConfig config) {
        return legacyLinkMode(config) ? "/vip_ratesurl" : getPromotionLinkApiPath();
    }
    private boolean legacyLinkMode(CpsVendorConfig config) {
        return config!=null && config.getExtraConfig()!=null && "legacy".equals(config.getExtraConfig().get("vipLinkMode"));
    }

    @Override
    protected String getPromotionLinkBaseUrl(CpsVendorConfig config) {
        String baseUrl = super.resolveApiBaseUrl(config);
        return baseUrl == null ? null : legacyLinkMode(config)
                ? baseUrl.replace("v3.api.haodanku.com", "v2.api.haodanku.com")
                : baseUrl.replace("v2.api.haodanku.com", "v3.api.haodanku.com");
    }

    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        if (!legacyLinkMode(config)) {
            params.put("goods_id",firstNonBlank(request.getGoodsId(),request.getGoodsSign()));
            String channel=request.getExternalId();
            if(channel!=null && !channel.matches("[A-Za-z0-9_]{1,14}")) throw new IllegalArgumentException("VIP union channel must be shorter than 15 characters");
            params.put("channel",channel);
            return params;
        }
        params.put("goodsid", firstNonBlank(request.getGoodsId(), request.getGoodsSign()));
        params.put("pid", firstNonBlank(request.getAdzoneId(), config.getDefaultAdzoneId()));
        params.put("relation_id", request.getRelationId());
        return params;
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode response) {
        JsonNode data = hdkPayload(response);
        return CpsPromotionLinkResult.builder()
                .shortUrl(firstText(data, "url"))
                .longUrl(firstText(data, "longUrl", "long_url"))
                .tpwd(firstText(data, "onlyCommand", "only_command"))
                .mobileUrl(firstText(data, "deeplinkUrl", "deeplink_url"))
                .extraFields(selectedFields(data, "deeplinkUrl", "onlyCommand"))
                .rawPayload(response.toString())
                .build();
    }

    @Override
    protected String getOrderQueryApiPath() {
        return "/vip_union_order_list";
    }

    @Override
    protected Map<String, Object> buildOrderQueryParams(CpsOrderQueryRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("min_id", firstNonBlank(request.getPositionIndex(), String.valueOf(request.getPageNo() == null ? 1 : request.getPageNo())));
        params.put("back", request.getPageSize() == null ? 100 : Math.max(1, Math.min(100, request.getPageSize())));
        params.put("start_date", toHdkUnixSeconds(request.getStartTime()));
        params.put("end_date", toHdkUnixSeconds(request.getEndTime()));
        params.put("date_type", switch (request.getQueryType() == null ? 1 : request.getQueryType()) {
            case 1 -> 3;
            case 2 -> 1;
            case 3 -> 2;
            case 4 -> 4;
            default -> throw new IllegalArgumentException("Unsupported unified VIP query time");
        });
        params.put("state", request.getOrderStatus() == null ? 0 : request.getOrderStatus());
        return params;
    }

    @Override
    protected CpsOrderPageResult resolveOrderPageResult(JsonNode response, CpsOrderQueryRequest request,
                                                       List<CpsOrderDTO> orders) {
        // HDK documents min_id as the next page number; it also increments on the
        // terminal empty list. A numeric next page alone is not a promise of data.
        JsonNode data = response.path("data");
        JsonNode list = data.isObject() ? data.path("list") : data;
        if (!list.isArray()) {
            throw new CpsVendorException("HDK VIP order response lacks a list array");
        }
        boolean explicitMore = data.path("hasMore").asBoolean(false) || data.path("has_more").asBoolean(false)
                || response.path("hasMore").asBoolean(false) || response.path("has_more").asBoolean(false);
        if (orders.isEmpty() && !explicitMore) {
            return CpsOrderPageResult.page(orders, null, false);
        }
        return super.resolveOrderPageResult(response, request, orders);
    }

    @Override
    protected List<CpsOrderDTO> parseOrderQueryResponse(JsonNode response) {
        List<CpsOrderDTO> orders = new ArrayList<>();
        JsonNode payload = response.path("data");
        String nextPositionIndex = firstNonBlank(firstText(payload, "min_id"), firstText(response, "min_id"));
        JsonNode data = payload.isObject() ? payload.path("list") : payload;
        if (!data.isArray()) {
            return orders;
        }
        for (JsonNode item : data) {
            Integer rawStatus = firstInt(item, "order_status");
            orders.add(CpsOrderDTO.builder()
                    .platformCode(getPlatformCode())
                    .vendorCode(getVendorCode())
                    .platformOrderId(firstText(item, "trade_id"))
                    .parentOrderId(firstText(item, "trade_parent_id"))
                    .itemId(firstText(item, "goods_id"))
                    .itemTitle(firstText(item, "item_title"))
                    .itemPic(firstText(item, "item_img"))
                    .finalPrice(firstDecimal(item, "pay_price"))
                    .commissionAmount(Integer.valueOf(1).equals(firstInt(item, "settled_status"))
                            ? firstDecimal(item, "actual_money")
                            : firstDecimal(item, "predict_money", "actual_money"))
                    .platformStatus(mapVipOrderStatus(rawStatus))
                    .refundTag(Integer.valueOf(6).equals(rawStatus) ? 1 : 0)
                    .orderTime(hdkOrderTime(firstText(item, "create_time")))
                    .payTime(hdkOrderTime(firstText(item, "paid_time")))
                    .settleTime(hdkOrderTime(firstText(item, "settled_at", "earning_time")))
                    .platformUpdateTime(hdkOrderTime(firstText(item, "updated_at")))
                    .externalId(firstText(item, "channel_code"))
                    .nextPositionIndex(nextPositionIndex)
                    .extraFields(selectedFields(item, "shop_name", "order_status", "settled_status",
                            "earning_time", "settled_at", "channel_code", "updated_at"))
                    .rawPayload(item.toString())
                    .build());
        }
        return orders;
    }

    @Override
    protected String getTestConnectionApiPath() {
        return getSearchApiPath();
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        return Map.of("keyword", "手机", "min_id", 1, "min_size", 10);
    }

    private long firstLong(JsonNode node, String... fieldNames) {
        String value = firstText(node, fieldNames);
        if (value == null) {
            return 0L;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ignored) {
            return 0L;
        }
    }

    private Integer mapVipOrderStatus(Integer status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case 1, 2 -> 1;
            case 3, 4 -> 2;
            case 5 -> 4;
            case 6 -> -1;
            default -> status;
        };
    }
}
