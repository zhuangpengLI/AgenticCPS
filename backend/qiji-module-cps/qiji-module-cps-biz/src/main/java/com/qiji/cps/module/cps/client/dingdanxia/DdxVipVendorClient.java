package com.qiji.cps.module.cps.client.dingdanxia;

import com.fasterxml.jackson.databind.JsonNode;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.enums.CpsPlatformCodeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 订单侠-唯品会联盟供应商客户端
 *
 * <p>基于订单侠开放平台唯品会接口（https://www.dingdanxia.com/vip）：
 * <ul>
 *   <li>商品搜索：{@code POST /vip/query}（关键词）、{@code POST /vip/goodsList}（频道精选）、{@code POST /vip/item_info2}（ID/链接直查）</li>
 *   <li>推广转链：{@code POST /vip/id_privilege}（商品ID） / {@code POST /vip/url_privilege}（URL链接）</li>
 *   <li>链接解析：{@code POST /vip/viplink_check}</li>
 *   <li>订单查询：{@code POST /vip/order_details2}（毫秒级时间戳，按 detailList 展开订单行）</li>
 *   <li>连接检测：{@code POST /vip/goodsList}</li>
 * </ul>
 * </p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class DdxVipVendorClient extends AbstractDdxVendorClient {

    public static final String SEARCH_QUERY_PATH = "/vip/query";
    public static final String GOODS_LIST_PATH = "/vip/goodsList";
    public static final String ITEM_INFO_PATH = "/vip/item_info2";
    public static final String LINK_ID_PATH = "/vip/id_privilege";
    public static final String LINK_URL_PATH = "/vip/url_privilege";
    public static final String PARSE_LINK_PATH = "/vip/viplink_check";
    public static final String ORDER_DETAILS_PATH = "/vip/order_details2";

    private static final Pattern VIP_LINK_GOODS_ID_PATTERN =
            Pattern.compile("(?:product-\\d+-|detail-|goodsId=)(\\d+)");

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.VIP.getCode();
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
                .supportedFilterKeys(List.of("priceLowerLimit", "priceUpperLimit", "categoryId"))
                .pageLocalFilterKeys(List.of("minCommissionRate", "minCommissionAmount"))
                .initialFeedStrategies(List.of(
                        CpsGoodsSelectionOption.builder().value("ddx_vip_list").label("订单侠唯品会精选").tag("特").description("唯品会频道精选").build()))
                .supportsNativeInitialFeed(true)
                .capabilityDesc("订单侠唯品会支持关键词/ID/链接搜索、价格/类目/排序以及无词频道精选")
                .build();
    }

    // ==================== 商品搜索 ====================

    @Override
    protected String getSearchApiPath() {
        return SEARCH_QUERY_PATH;
    }

    @Override
    public CpsGoodsSearchResult searchGoods(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        try {
            String directGoodsId = resolveDirectGoodsId(request);
            String path;
            Map<String, Object> params;
            if (hasText(directGoodsId)) {
                path = ITEM_INFO_PATH;
                params = buildItemInfoParams(directGoodsId, config);
            } else if (isDefaultChannelSearch(request)) {
                path = GOODS_LIST_PATH;
                params = buildGoodsListParams(request, config);
            } else {
                path = SEARCH_QUERY_PATH;
                params = buildSearchParams(request, config);
            }
            JsonNode response = executeRequest(path, params, config);
            if (response == null || !isSuccessResponse(response)) {
                String failureReason = extractSearchFailureReason(response);
                log.warn("[{}:{}] 搜索商品失败，上游返回非成功状态: {}",
                        getVendorCode(), getPlatformCode(), failureReason);
                return buildEmptyResult(request, failureReason);
            }
            return parseSearchResponse(response, request);
        } catch (Exception e) {
            log.error("[{}:{}] 搜索商品异常: type={}", getVendorCode(), getPlatformCode(),
                    e.getClass().getSimpleName());
            return buildEmptyResult(request, "上游商品搜索调用异常");
        }
    }

    @Override
    protected Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        String keyword = request.getKeyword();
        if (!hasText(keyword) || "今日精选".equalsIgnoreCase(keyword.trim())) {
            keyword = hasText(request.getCategoryId()) && !"0".equals(request.getCategoryId().trim())
                    ? request.getCategoryId().trim() : "特卖";
        }
        params.put("keyword", keyword.trim());
        params.put("page", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("pageSize", clamp(request.getPageSize(), 20, 1, 50));
        if (request.getPriceLowerLimit() != null) {
            params.put("priceStart", request.getPriceLowerLimit().toPlainString());
        }
        if (request.getPriceUpperLimit() != null) {
            params.put("priceEnd", request.getPriceUpperLimit().toPlainString());
        }
        applyQuerySortParams(params, request.getSortType());
        return params;
    }

    protected Map<String, Object> buildGoodsListParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        int page = request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo());
        int pageSize = clamp(request.getPageSize(), 20, 1, 100);
        String channelType = firstNonBlank(getExtraConfig(config, "channelType"), "1");
        params.put("channelType", channelType);
        params.put("sourceType", 0);
        params.put("offset", (page - 1) * pageSize);
        params.put("pageSize", pageSize);
        applyListSortParams(params, request.getSortType());
        return params;
    }

    protected Map<String, Object> buildItemInfoParams(String goodsId, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("goodsIds", goodsId);
        params.put("queryStock", true);
        if (hasText(config.getDefaultAdzoneId())) {
            params.put("chanTag", config.getDefaultAdzoneId().trim());
        }
        return params;
    }

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode response, CpsGoodsSearchRequest request) {
        JsonNode data = response.path("data");
        List<CpsGoodsItem> goodsList = new ArrayList<>();
        if (data.isArray()) {
            for (JsonNode item : data) {
                CpsGoodsItem goods = parseVipGoodsItem(item);
                if (!matchesClientFilters(goods, request)) {
                    continue;
                }
                goodsList.add(goods);
            }
        }
        long total = response.path("total_results").asLong(goodsList.size());
        return CpsGoodsSearchResult.builder()
                .list(goodsList)
                .total(total)
                .pageNo(request.getPageNo() == null ? 1 : request.getPageNo())
                .pageSize(clamp(request.getPageSize(), 20, 1, 50))
                .build();
    }

    // ==================== 推广转链 ====================

    @Override
    protected String getPromotionLinkApiPath() {
        return LINK_ID_PATH;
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
        if (request != null && !hasText(request.getGoodsId()) && !hasText(request.getGoodsSign())
                && (hasText(request.getItemLink()) || hasText(request.getOriginalContent()))) {
            return LINK_URL_PATH;
        }
        return LINK_ID_PATH;
    }

    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        return buildPromotionLinkParamsForPath(resolvePromotionLinkPath(request), request, config);
    }

    protected Map<String, Object> buildPromotionLinkParamsForPath(String path,
                                                                  CpsPromotionLinkRequest request,
                                                                  CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        if (LINK_URL_PATH.equals(path)) {
            params.put("url", firstNonBlank(request.getItemLink(), request.getOriginalContent()));
        } else {
            params.put("id", firstNonBlank(request.getGoodsId(), request.getGoodsSign()));
        }
        String chanTag = firstNonBlank(request.getAdzoneId(), config.getDefaultAdzoneId());
        if (hasText(chanTag)) {
            params.put("chanTag", chanTag);
        }
        String statParam = firstNonBlank(request.getExternalId(), request.getChannelId());
        if (hasText(statParam)) {
            params.put("statParam", statParam);
        }
        params.put("itemInfo", true);
        return params;
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode response) {
        JsonNode data = response.path("data");
        String shortUrl = firstText(data, "url", "noEvokeUrl");
        String longUrl = firstText(data, "longUrl", "noEvokeLongUrl", "ulUrl");
        String mobileUrl = firstText(data, "deeplinkUrl", "ulUrl", "vipQuickAppUrl");

        JsonNode itemInfo = data.path("itemInfo");
        Map<String, Object> extraFields = selectedFields(data, "vipWxUrl", "traFrom", "ulUrl", "deeplinkUrl", "vipQuickAppUrl");

        return CpsPromotionLinkResult.builder()
                .shortUrl(firstNonBlank(shortUrl, longUrl))
                .longUrl(firstNonBlank(longUrl, shortUrl))
                .mobileUrl(firstNonBlank(mobileUrl, shortUrl))
                .actualPrice(firstDecimal(itemInfo, "vipPrice"))
                .commissionRate(firstDecimal(itemInfo, "commissionRate"))
                .commissionAmount(firstDecimal(itemInfo, "commission"))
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
        params.put("url", request.getOriginalContent().trim());
        JsonNode response = executeRequest(PARSE_LINK_PATH, params, config);
        if (response == null || !isSuccessResponse(response)) {
            return CpsContentParseResult.unsupported("PARSE_FAILED", extractSearchFailureReason(response));
        }
        JsonNode data = response.path("data");
        String goodsId = firstText(data, "goodsId", "goods_id");
        if (!hasText(goodsId)) {
            return CpsContentParseResult.unsupported("PARSE_EMPTY", "未能从订单侠响应中解析出唯品会商品ID");
        }
        return CpsContentParseResult.builder()
                .platformCode(getPlatformCode())
                .supported(true)
                .goodsId(goodsId)
                .itemLink(request.getOriginalContent().trim())
                .sourceLink(request.getOriginalContent().trim())
                .build();
    }

    // ==================== 订单查询 ====================

    @Override
    protected String getOrderQueryApiPath() {
        return ORDER_DETAILS_PATH;
    }

    @Override
    protected Map<String, Object> buildOrderQueryParams(CpsOrderQueryRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("page", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("pageSize", clamp(request.getPageSize(), 20, 1, 100));
        Long startMs = toUnixMillis(request.getStartTime());
        Long endMs = toUnixMillis(request.getEndTime());
        if (Integer.valueOf(4).equals(request.getQueryType())) {
            if (startMs != null) {
                params.put("updateTimeStart", startMs);
            }
            if (endMs != null) {
                params.put("updateTimeEnd", endMs);
            }
        } else {
            if (startMs != null) {
                params.put("orderTimeStart", startMs);
            }
            if (endMs != null) {
                params.put("orderTimeEnd", endMs);
            }
        }
        if (request.getOrderStatus() != null) {
            params.put("status", mapQueryStatus(request.getOrderStatus()));
        }
        String accessToken = firstNonBlank(getExtraConfig(config, "access_token"), config.getAuthToken());
        if (hasText(accessToken)) {
            params.put("access_token", accessToken);
        }
        String vipAuthId = getExtraConfig(config, "vip_auth_id");
        if (hasText(vipAuthId)) {
            params.put("vip_auth_id", vipAuthId.trim());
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
        for (JsonNode orderNode : data) {
            String orderSn = firstText(orderNode, "orderSn", "order_sn");
            if (!hasText(orderSn)) {
                throw new CpsVendorException("VIP order lacks orderSn");
            }
            JsonNode detailList = orderNode.path("detailList");
            if (detailList.isArray() && !detailList.isEmpty()) {
                for (JsonNode detail : detailList) {
                    orders.add(buildOrderDto(orderNode, orderSn, detail));
                }
            } else {
                orders.add(buildOrderDto(orderNode, orderSn, null));
            }
        }
        return orders;
    }

    // ==================== 连接测试 ====================

    @Override
    protected String getTestConnectionApiPath() {
        return GOODS_LIST_PATH;
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("channelType", "1");
        params.put("sourceType", 0);
        params.put("offset", 0);
        params.put("pageSize", 1);
        return params;
    }

    // ==================== 私有方法 ====================

    private CpsGoodsItem parseVipGoodsItem(JsonNode item) {
        JsonNode storeInfo = item.path("storeInfo");
        JsonNode couponInfo = item.path("couponInfo");
        JsonNode prepayInfo = item.path("prepayInfo");

        BigDecimal marketPrice = firstDecimal(item, "marketPrice");
        BigDecimal vipPrice = firstDecimal(item, "vipPrice");
        BigDecimal prepayPrice = Integer.valueOf(1).equals(firstInt(prepayInfo, "isPrepay"))
                ? firstDecimal(prepayInfo, "prepayPrice") : null;
        BigDecimal actualPrice = prepayPrice != null ? prepayPrice : (vipPrice != null ? vipPrice : marketPrice);

        BigDecimal couponPrice = null;
        BigDecimal couponConditions = null;
        String couponEndTime = null;
        if (couponInfo.isObject() && !couponInfo.isEmpty()) {
            couponPrice = firstDecimal(couponInfo, "fav");
            couponConditions = firstDecimal(couponInfo, "buy");
            couponEndTime = formatEpochTime(firstText(couponInfo, "useEndTime"));
        }

        Integer sourceType = firstInt(item, "sourceType");
        return CpsGoodsItem.builder()
                .goodsId(firstText(item, "goodsId"))
                .platformCode(getPlatformCode())
                .vendorCode(getVendorCode())
                .title(firstText(item, "goodsName"))
                .mainPic(normalizeUrl(firstText(item, "goodsMainPicture", "goodsThumbUrl")))
                .originalPrice(marketPrice)
                .actualPrice(actualPrice)
                .couponPrice(couponPrice)
                .couponConditions(couponConditions)
                .couponEndTime(couponEndTime)
                .commissionRate(firstDecimal(item, "commissionRate"))
                .commissionAmount(firstDecimal(item, "commission"))
                .shopName(firstText(storeInfo, "storeName"))
                .shopType(Integer.valueOf(0).equals(sourceType) ? 1 : 0)
                .itemLink(normalizeUrl(firstText(item, "destUrl")))
                .brandName(firstText(item, "brandName"))
                .categoryName(firstText(item, "cat1stName", "categoryName"))
                .source("dingdanxia:vip")
                .rawPayload(item.toString())
                .build();
    }

    private CpsOrderDTO buildOrderDto(JsonNode orderNode, String orderSn, JsonNode detail) {
        String goodsId = detail == null ? null : firstText(detail, "goodsId");
        String sizeId = detail == null ? null : firstText(detail, "sizeId");
        if (detail != null && !hasText(goodsId)) {
            throw new CpsVendorException("VIP detail lacks stable goodsId");
        }
        String lineId = detail == null ? orderSn
                : orderSn + ":" + goodsId + (hasText(sizeId) ? ":" + sizeId : "");

        BigDecimal finalPrice = detail != null
                ? firstNonZeroDecimal(detail, "goodsFinalPrice", "commissionTotalCost")
                : firstDecimal(orderNode, "totalCost");
        if (finalPrice == null) {
            finalPrice = firstDecimal(orderNode, "totalCost");
        }
        BigDecimal commissionAmount = detail != null
                ? firstDecimal(detail, "commission")
                : firstDecimal(orderNode, "commission");
        if (commissionAmount == null) {
            commissionAmount = firstDecimal(orderNode, "commission");
        }

        Integer mappedStatus = mapVipOrderStatus(orderNode, detail);
        Map<String, Object> extraFields = selectedFields(orderNode,
                "orderSn", "parentSn", "orderSubStatusName", "status", "settled", "orderSource", "statParam");
        if (detail != null) {
            String shopName = firstText(detail, "brandStoreName");
            if (hasText(shopName)) {
                extraFields.put("shopName", shopName);
            }
            if (hasText(sizeId)) {
                extraFields.put("sizeId", sizeId);
            }
        }

        return CpsOrderDTO.builder()
                .platformCode(getPlatformCode())
                .vendorCode(getVendorCode())
                .platformOrderId(lineId)
                .parentOrderId(detail == null ? firstText(orderNode, "parentSn") : orderSn)
                .itemId(goodsId)
                .itemTitle(detail == null ? null : firstText(detail, "goodsName"))
                .itemPic(detail == null ? null : normalizeUrl(firstText(detail, "goodsThumb")))
                .itemPrice(finalPrice)
                .finalPrice(finalPrice)
                .commissionRate(detail == null ? null : firstDecimal(detail, "commissionRate"))
                .commissionAmount(commissionAmount)
                .quantity(detail != null && firstInt(detail, "goodsCount") != null ? firstInt(detail, "goodsCount") : 1)
                .platformStatus(mappedStatus)
                .refundTag(0)
                .orderTime(formatEpochTime(firstText(orderNode, "orderTime")))
                .receiveTime(formatEpochTime(firstText(orderNode, "signTime")))
                .settleTime(formatEpochTime(firstText(orderNode, "settledTime")))
                .platformUpdateTime(formatEpochTime(firstText(orderNode, "lastUpdateTime")))
                .adzoneId(firstText(orderNode, "channelTag", "pid"))
                .externalId(firstText(orderNode, "statParam"))
                .afterSales(parseVipAfterSales(orderNode, detail))
                .extraFields(extraFields)
                .rawPayload(orderNode.toString())
                .build();
    }

    private List<CpsAfterSaleDTO> parseVipAfterSales(JsonNode orderNode, JsonNode detail) {
        if (detail == null) {
            return List.of();
        }
        JsonNode afterSaleInfo = detail.path("afterSaleInfo");
        if (!afterSaleInfo.isArray() || afterSaleInfo.isEmpty()) {
            return List.of();
        }
        List<CpsAfterSaleDTO> cases = new ArrayList<>();
        String orderUpdateTime = firstText(orderNode, "lastUpdateTime");
        for (JsonNode item : afterSaleInfo) {
            Integer rawState = firstInt(item, "afterSaleStatus");
            String state = rawState == null ? "UNKNOWN" : switch (rawState) {
                case 1 -> "APPLIED";
                case 2 -> "COMPLETED";
                case 3 -> "CANCELLED";
                default -> "UNKNOWN";
            };
            String clock = "COMPLETED".equals(state) && hasText(firstText(item, "afterSaleFinishTime"))
                    ? firstText(item, "afterSaleFinishTime") : orderUpdateTime;
            cases.add(CpsAfterSaleDTO.builder()
                    .afterSaleId(firstText(item, "afterSaleSn"))
                    .status(state)
                    .refundCommissionCent("CANCELLED".equals(state) ? 0L : null)
                    .updateTime(formatEpochTime(clock))
                    .build());
        }
        return cases;
    }

    private Integer mapVipOrderStatus(JsonNode orderNode, JsonNode detail) {
        Integer status = detail != null && firstInt(detail, "status") != null
                ? firstInt(detail, "status") : firstInt(orderNode, "status");
        if (status != null) {
            if (status == 0) {
                return -1;
            }
            if (status == 2) {
                return 4;
            }
        }
        if (Integer.valueOf(1).equals(firstInt(orderNode, "settled"))) {
            return 4;
        }
        String subStatus = firstText(orderNode, "orderSubStatusName");
        if (hasText(subStatus)) {
            if (subStatus.contains("退") || subStatus.contains("失效") || subStatus.contains("不合格")) {
                return -1;
            }
            if (subStatus.contains("结算")) {
                return 4;
            }
            if (subStatus.contains("收") || subStatus.contains("签")) {
                return 2;
            }
        }
        return 1;
    }

    private int mapQueryStatus(Integer status) {
        return switch (status) {
            case 4 -> 2;      // 已完结/已结算
            case 1, 2 -> 1;   // 待定
            case -1, 6 -> 0;  // 不合格/失效
            default -> status;
        };
    }

    private String resolveDirectGoodsId(CpsGoodsSearchRequest request) {
        if (request == null || !hasText(request.getKeyword())) {
            return null;
        }
        String kw = request.getKeyword().trim();
        if ("id".equalsIgnoreCase(request.getSearchField()) && kw.matches("\\d{8,}")) {
            return kw;
        }
        if (kw.matches("\\d{12,}")) {
            return kw;
        }
        if ("link".equalsIgnoreCase(request.getSearchField()) || kw.contains("vip.com")) {
            Matcher matcher = VIP_LINK_GOODS_ID_PATTERN.matcher(kw);
            if (matcher.find()) {
                return matcher.group(1);
            }
        }
        return null;
    }

    private boolean isDefaultChannelSearch(CpsGoodsSearchRequest request) {
        if (request == null) {
            return true;
        }
        boolean emptyKw = !hasText(request.getKeyword()) || "今日精选".equalsIgnoreCase(request.getKeyword().trim());
        boolean noCategory = !hasText(request.getCategoryId()) || "0".equals(request.getCategoryId().trim());
        return emptyKw && noCategory;
    }

    private boolean matchesClientFilters(CpsGoodsItem goods, CpsGoodsSearchRequest request) {
        if (request == null) {
            return true;
        }
        if (request.getMinCommissionRate() != null && goods.getCommissionRate() != null
                && goods.getCommissionRate().compareTo(request.getMinCommissionRate()) < 0) {
            return false;
        }
        if (Integer.valueOf(1).equals(request.getHasCoupon())
                && (goods.getCouponPrice() == null || goods.getCouponPrice().compareTo(BigDecimal.ZERO) <= 0)) {
            return false;
        }
        if (Boolean.TRUE.equals(request.getBrandOnly()) && !hasText(goods.getBrandName())) {
            return false;
        }
        return true;
    }

    private void applyQuerySortParams(Map<String, Object> params, Integer sortType) {
        if (sortType == null) {
            return;
        }
        switch (sortType) {
            case 1 -> {
                params.put("fieldName", "SALES");
                params.put("order", 1);
            }
            case 2 -> {
                params.put("fieldName", "PRICE");
                params.put("order", 0);
            }
            case 3 -> {
                params.put("fieldName", "PRICE");
                params.put("order", 1);
            }
            case 5 -> {
                params.put("fieldName", "DISCOUNT");
                params.put("order", 0);
            }
            default -> {
                // /vip/query 仅支持 PRICE/DISCOUNT/SALES
            }
        }
    }

    private void applyListSortParams(Map<String, Object> params, Integer sortType) {
        if (sortType == null) {
            return;
        }
        switch (sortType) {
            case 2 -> {
                params.put("fieldName", "PRICE");
                params.put("order", 0);
            }
            case 3 -> {
                params.put("fieldName", "PRICE");
                params.put("order", 1);
            }
            case 4 -> {
                params.put("fieldName", "COMM_RATIO");
                params.put("order", 1);
            }
            case 5 -> {
                params.put("fieldName", "DISCOUNT");
                params.put("order", 0);
            }
            default -> {
                // /vip/goodsList 支持 COMMISSION/PRICE/COMM_RATIO/DISCOUNT
            }
        }
    }

}
