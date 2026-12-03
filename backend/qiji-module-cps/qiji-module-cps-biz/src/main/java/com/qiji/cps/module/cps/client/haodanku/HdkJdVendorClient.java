package com.qiji.cps.module.cps.client.haodanku;

import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.enums.CpsPlatformCodeEnum;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * 好单库-京东供应商客户端
 *
 * <p>通过好单库 API 对接京东联盟。</p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class HdkJdVendorClient extends AbstractHdkVendorClient {

    private static final String V2_API_HOST = "v2.api.haodanku.com";
    private static final String V3_API_HOST = "v3.api.haodanku.com";
    private static final String UNIFY_SEARCH_API_PATH = "/unify_jdgoods_search";

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.JD.getCode();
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
                .supportedFilterKeys(List.of("priceLowerLimit", "priceUpperLimit", "hasCoupon"))
                .pageLocalFilterKeys(List.of("minCommissionRate", "minCommissionAmount"))
                .initialFeedStrategies(List.of(
                        CpsGoodsSelectionOption.builder().value("hdk_jd_list").label("好单库京东精选").tag("精").description("京东高转化热销精选").build()))
                .supportsNativeInitialFeed(true)
                .supportsVendorRanking(false)
                .supportsHotKeywordsApi(false)
                .supportsSuggestionsApi(false)
                .supportsCategoriesApi(false)
                .supportsImageSearch(false)
                .supportsSuperSearch(false)
                .capabilityDesc("好单库京东支持关键词搜索、价格与有券筛选及排序；无词浏览自动尝试京东精选列表")
                .build();
    }

    @Override
    protected String getSearchApiPath() {
        // 好单库京东搜索接口：/jd_goods_search，返回 code=200
        return "/jd_goods_search";
    }

    @Override
    protected String resolveApiBaseUrl(String path, CpsVendorConfig config) {
        String baseUrl = super.resolveApiBaseUrl(path, config);
        if (baseUrl != null && (getSearchApiPath().equals(path) || UNIFY_SEARCH_API_PATH.equals(path) || getOrderQueryApiPath().equals(path))) {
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
                params.put("back", normalizeBackSize(resolveSearchPageSize(request)));
                params.put("sort", convertSortType(request.getSortType()));
                if (request.getPriceLowerLimit() != null) {
                    params.put("start_price", request.getPriceLowerLimit());
                }
                if (request.getPriceUpperLimit() != null) {
                    params.put("end_price", request.getPriceUpperLimit());
                }
                JsonNode response = executeRequest(UNIFY_SEARCH_API_PATH, params, config);
                if (response != null && isSuccessResponse(response)) {
                    CpsGoodsSearchResult result = parseSearchResponse(response, request);
                    if (result != null && result.getList() != null && !result.getList().isEmpty()) {
                        return result;
                    }
                }
            } catch (Exception e) {
                log.debug("[haodanku:jd] unify_jdgoods_search unavailable, falling back: {}", e.getMessage());
            }
            if (request.getKeyword() == null || request.getKeyword().isBlank()) {
                return buildEmptyResult(request);
            }
        }
        return super.searchGoods(request, config);
    }

    @Override
    protected Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        // 好单库京东搜索接口(/jd_goods_search)的 jd_user_id 是在好单库后台授权绑定的京东用户ID。
        // config.authToken 用于转链时的 union_id，不可直接注入搜索接口，否则未在好单库授权会导致 500。
        // 仅当用户在 extra_config 显式指定 jd_user_id 时才传递，默认使用好单库公共池。
        String jdUserId = getExtraConfig(config, "jd_user_id");
        if (jdUserId != null && !jdUserId.isBlank()) {
            params.put("jd_user_id", jdUserId);
        }
        params.put("keyword", encodeKeywordOnce(request.getKeyword()));
        params.put("min_id", resolveMinId(request));
        params.put("back", normalizeBackSize(resolveSearchPageSize(request)));
        params.put("has_coupon", request.getHasCoupon() == null ? 0 : request.getHasCoupon());
        params.put("sort", convertSortType(request.getSortType()));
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
        // /jd_goods_search 实际返回字段（已通过API测试验证）：
        //   itemid/skuid → goodsId
        //   goodsname    → title
        //   itempic      → mainPic
        //   itemprice    → originalPrice
        //   itemendprice → actualPrice
        //   commissionshare (0.01 = 1%) → commissionRate (需×100)
        //   shopname     → shopName
        //   itemsale     → monthSales
        JsonNode data = response.path("data");
        int requestedPageSize = resolveSearchPageSize(request);
        List<CpsGoodsItem> goodsList = new ArrayList<>();
        if (data.isArray()) {
            for (JsonNode item : data) {
                if (goodsList.size() >= requestedPageSize) {
                    break;
                }
                BigDecimal price = parseDecimal(item, "itemprice");
                BigDecimal endPrice = parseDecimal(item, "itemendprice");
                // commissionshare 字段值为小数（如 0.01 = 1%），需转换为百分比
                BigDecimal commissionShare = parseDecimal(item, "commissionshare");
                BigDecimal commissionRate = commissionShare != null
                        ? commissionShare.multiply(BigDecimal.valueOf(100)) : null;
                goodsList.add(CpsGoodsItem.builder()
                        .goodsId(item.path("itemid").asText(null))
                        .platformCode(getPlatformCode())
                        .title(item.path("goodsname").asText(null))
                        .mainPic(item.path("itempic").asText(null))
                        .originalPrice(price)
                        .actualPrice(endPrice != null ? endPrice : price)
                        .commissionRate(commissionRate)
                        .shopName(item.path("shopname").asText(null))
                        .monthSales(item.path("itemsale").asLong(0))
                        .build());
            }
        }
        long total = response.path("total").asLong(-1);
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
        return "/get_jditems_link";
    }

    @Override
    protected String getPromotionLinkBaseUrl(CpsVendorConfig config) {
        String baseUrl = resolveApiBaseUrl(config);
        if (baseUrl != null && baseUrl.contains(V3_API_HOST)) {
            return baseUrl.replace(V3_API_HOST, V2_API_HOST);
        }
        return baseUrl;
    }

    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        // 京东自 2024-12-03 起要求完整的京东联盟商品 ID，优先使用搜索接口返回的 goodsId。
        params.put("material_id", firstNonBlank(request.getGoodsId(), request.getItemLink()));
        params.put("union_id", firstNonBlank(config.getAuthToken(), getExtraConfig(config, "union_id"),
                getExtraConfig(config, "jd_union_id")));
        params.put("coupon_url", request.getCouponUrl());
        String pid = firstNonBlank(request.getAdzoneId(), config.getDefaultAdzoneId(),
                getExtraConfig(config, "pid"));
        if (isValidJdPid(pid)) {
            params.put("pid", pid);
        }
        params.put("subUnionId", firstNonBlank(request.getExternalId(), request.getChannelId()));
        params.put("proType", getExtraConfig(config, "proType"));
        params.put("scene_id", getExtraConfig(config, "scene_id"));
        return params;
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode response) {
        JsonNode data = hdkPayload(response);
        String shortUrl = data.path("short_url").asText(null);
        String clickUrl = data.path("click_url").asText(null);
        return CpsPromotionLinkResult.builder()
                .shortUrl(shortUrl)
                .longUrl(firstNonBlank(clickUrl, shortUrl))
                .rawPayload(response.toString())
                .build();
    }

    @Override
    protected String getOrderQueryApiPath() {
        return "/unify_jd_order_list";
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
                Integer rawStatus = firstInt(item, "order_status", "valid_code", "validCode");
                String rawOrderId = firstText(item, "trade_id", "order_id", "orderId");
                String skuId = firstText(item, "item_id", "sku_id", "skuId", "goods_id", "goodsId");
                String normalizedOrderLineId = (rawOrderId != null && skuId != null && !rawOrderId.contains(":"))
                        ? rawOrderId + ":" + skuId : rawOrderId;
                orders.add(CpsOrderDTO.builder()
                        .platformCode(getPlatformCode())
                        .vendorCode(getVendorCode())
                        .platformOrderId(normalizedOrderLineId)
                        .parentOrderId(firstText(item, "trade_parent_id", "parent_order_id", "parentOrderId", "order_id", "orderId"))
                        .itemId(skuId)
                        .itemTitle(firstText(item, "item_title", "goods_name", "goodsName", "sku_name", "skuName"))
                        .itemPic(firstText(item, "item_img", "item_pic", "goods_img", "image_url"))
                        .itemPrice(firstDecimal(item, "item_price", "sku_price", "goods_price", "price"))
                        .finalPrice(firstNonZeroDecimal(item, "pay_price", "actual_price", "estimate_cos_price", "order_amount"))
                        .commissionRate(firstNonZeroDecimal(item, "commission_rate", "commissionShare", "commission_share"))
                        .commissionAmount(firstNonZeroDecimal(item, "actual_money", "predict_money", "commission", "estimateFee", "estimate_fee", "actual_commission"))
                        .platformStatus(mapHdkOrderStatus(rawStatus))
                        .refundTag(Integer.valueOf(3).equals(rawStatus) ? 1 : 0)
                        .orderTime(hdkOrderTime(firstText(item, "create_time", "order_time", "orderTime")))
                        .payTime(hdkOrderTime(firstText(item, "paid_time", "pay_time", "finish_time")))
                        .settleTime(hdkOrderTime(firstText(item, "earning_time", "settled_at", "settle_time")))
                        .platformUpdateTime(hdkOrderTime(firstText(item, "update_time", "updated_at", "modify_time", "modifyTime")))
                        .adzoneId(firstText(item, "position_id", "adzone_id", "pid"))
                        .externalId(firstText(item, "sub_union_id", "subUnionId", "subunionid", "channel_code",
                                "position_id", "sid", "external_id", "externalId"))
                        .extraFields(selectedFields(item, "order_status", "valid_code", "settled_status", "sub_union_id",
                                "subUnionId", "channel_code", "refund_time", "fail_reason"))
                        .rawPayload(item.toString())
                        .build());
            }
        }
        return orders;
    }

    @Override
    protected String getTestConnectionApiPath() {
        // /jd_goods_search 公共池易触发京东开放平台风控拦截；/jd_hot_rank 同样校验 apikey 且连接探测更稳定。
        return "/jd_hot_rank";
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        Map<String, Object> params = new HashMap<>();
        params.put("min_id", 1);
        return params;
    }

    private String encodeKeywordOnce(String keyword) {
        return keyword == null ? null : URLEncoder.encode(keyword, StandardCharsets.UTF_8);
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

    private boolean isValidJdPid(String pid) {
        return pid != null && pid.matches("\\d+_\\d+_\\d+");
    }

}
