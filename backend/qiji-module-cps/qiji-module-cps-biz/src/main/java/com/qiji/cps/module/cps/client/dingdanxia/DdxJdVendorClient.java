package com.qiji.cps.module.cps.client.dingdanxia;

import com.fasterxml.jackson.databind.JsonNode;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.common.JdOrderSemantics;
import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.enums.CpsPlatformCodeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 订单侠-京东联盟供应商客户端
 *
 * <p>基于订单侠开放平台京东接口（https://www.dingdanxia.com/jd）：
 * <ul>
 *   <li>商品搜索：{@code POST /jd/query_goods}</li>
 *   <li>推广转链：{@code POST /jd/by_unionid_promotion}（可选 {@code /jd/url_privilege}）</li>
 *   <li>链接解析：{@code POST /jd/get_jd_skuid}</li>
 *   <li>订单查询：{@code POST /jd/order_details2}</li>
 *   <li>连接检测：{@code POST /jd/query_goods_rank}</li>
 * </ul>
 * </p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class DdxJdVendorClient extends AbstractDdxVendorClient {

    public static final String SEARCH_PATH = "/jd/query_goods";
    public static final String RANK_PATH = "/jd/query_goods_rank";
    public static final String LINK_UNION_PATH = "/jd/by_unionid_promotion";
    public static final String LINK_RAW_PATH = "/jd/url_privilege";
    public static final String PARSE_SKUID_PATH = "/jd/get_jd_skuid";
    public static final String ORDER_DETAILS_PATH = "/jd/order_details2";

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.JD.getCode();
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
                .supportedFilterKeys(List.of("priceLowerLimit", "priceUpperLimit", "hasCoupon", "categoryId", "minCommissionRate"))
                .pageLocalFilterKeys(List.of("minCommissionAmount"))
                .supportsNativeInitialFeed(false)
                .capabilityDesc("订单侠京东支持关键词搜索、价格/有券/佣金率/类目筛选与排序；热词与联想词自动适配")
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
        params.put("pageIndex", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("pageSize", clamp(request.getPageSize(), 20, 1, 20));
        if (request.getPriceLowerLimit() != null) {
            params.put("pricefrom", request.getPriceLowerLimit());
        }
        if (request.getPriceUpperLimit() != null) {
            params.put("priceto", request.getPriceUpperLimit());
        }
        if (request.getHasCoupon() != null) {
            params.put("isCoupon", request.getHasCoupon());
        }
        if (request.getMinCommissionRate() != null) {
            params.put("commissionShareStart", request.getMinCommissionRate()
                    .setScale(0, RoundingMode.HALF_UP).intValue());
        }
        if (hasText(request.getCategoryId()) && request.getCategoryId().trim().matches("\\d+")
                && !"0".equals(request.getCategoryId().trim())) {
            params.put("cid1", Long.valueOf(request.getCategoryId().trim()));
        }
        applySortParams(params, request.getSortType());
        String pid = config.getDefaultAdzoneId();
        if (isValidJdPid(pid)) {
            params.put("pid", pid.trim());
        }
        String sceneId = getExtraConfig(config, "sceneId");
        if (hasText(sceneId)) {
            params.put("sceneId", sceneId.trim());
        }
        return params;
    }

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode response, CpsGoodsSearchRequest request) {
        JsonNode data = response.path("data");
        List<CpsGoodsItem> goodsList = new ArrayList<>();
        if (data.isArray()) {
            for (JsonNode item : data) {
                goodsList.add(parseJdGoodsItem(item));
            }
        }
        long total = response.path("total_results").asLong(goodsList.size());
        return CpsGoodsSearchResult.builder()
                .list(goodsList)
                .total(total)
                .pageNo(request.getPageNo() == null ? 1 : request.getPageNo())
                .pageSize(clamp(request.getPageSize(), 20, 1, 20))
                .build();
    }

    // ==================== 推广转链 ====================

    @Override
    protected String getPromotionLinkApiPath() {
        return LINK_UNION_PATH;
    }

    @Override
    public CpsPromotionLinkResult generatePromotionLink(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        try {
            String path = firstNonBlank(getExtraConfig(config, "link_api_path"), LINK_UNION_PATH);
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

    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        String path = firstNonBlank(getExtraConfig(config, "link_api_path"), LINK_UNION_PATH);
        return buildPromotionLinkParamsForPath(path, request, config);
    }

    protected Map<String, Object> buildPromotionLinkParamsForPath(String path,
                                                                  CpsPromotionLinkRequest request,
                                                                  CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("materialId", resolveMaterialId(request));
        String unionId = firstNonBlank(
                getExtraConfig(config, "unionId"),
                getExtraConfig(config, "union_id"),
                config.getAuthToken());
        if (hasText(unionId)) {
            params.put("unionId", unionId);
        }
        String positionId = extractJdPositionId(firstNonBlank(request.getAdzoneId(), config.getDefaultAdzoneId()));
        if (hasText(positionId)) {
            params.put("positionId", positionId);
        }
        if (hasText(request.getCouponUrl())) {
            params.put("couponUrl", request.getCouponUrl().trim());
        } else if (LINK_UNION_PATH.equals(path)) {
            params.put("autoSearch", true);
        }
        params.put("chainType", 3);
        String subUnionId = firstNonBlank(request.getExternalId(), request.getChannelId());
        if (hasText(subUnionId)) {
            params.put("subUnionId", subUnionId);
        }
        String sceneId = getExtraConfig(config, "sceneId");
        if (hasText(sceneId)) {
            params.put("sceneId", sceneId.trim());
        }
        return params;
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode response) {
        JsonNode data = response.path("data");
        String shortUrl = normalizeUrl(firstText(data, "shortURL", "shortUrl", "short_url"));
        String clickUrl = normalizeUrl(firstText(data, "clickURL", "clickUrl", "click_url"));
        String weChatShortLink = firstText(data, "weChatShortLink");
        JsonNode priceInfo = data.path("priceInfo");
        JsonNode commissionInfo = data.path("commissionInfo");
        return CpsPromotionLinkResult.builder()
                .shortUrl(firstNonBlank(shortUrl, clickUrl))
                .longUrl(firstNonBlank(clickUrl, shortUrl))
                .mobileUrl(weChatShortLink)
                .actualPrice(firstDecimal(priceInfo, "lowestCouponPrice", "lowestPrice", "price"))
                .commissionRate(firstDecimal(commissionInfo, "commissionShare"))
                .commissionAmount(firstDecimal(commissionInfo, "couponCommission", "commission"))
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
        JsonNode response = executeRequest(PARSE_SKUID_PATH, params, config);
        if (response == null || !isSuccessResponse(response)) {
            return CpsContentParseResult.unsupported("PARSE_FAILED", extractSearchFailureReason(response));
        }
        String skuId = firstText(response, "data");
        String originUrl = normalizeUrl(firstText(response, "url"));
        if (!hasText(skuId) && !hasText(originUrl)) {
            return CpsContentParseResult.unsupported("PARSE_EMPTY", "未能从订单侠响应中解析出京东商品ID");
        }
        return CpsContentParseResult.builder()
                .platformCode(getPlatformCode())
                .supported(true)
                .goodsId(skuId)
                .itemLink(firstNonBlank(originUrl, hasText(skuId) ? "https://item.jd.com/" + skuId + ".html" : null))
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
        params.put("pageIndex", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("pageSize", clamp(request.getPageSize(), 20, 1, 500));
        int queryType = request.getQueryType() == null ? 1 : request.getQueryType();
        params.put("type", switch (queryType) {
            case 1, 2 -> 1;
            case 3 -> 2;
            case 4 -> 3;
            default -> throw new IllegalArgumentException(
                    "Dingdanxia JD order query only supports CREATED(1), PAID(2), SETTLED(3), UPDATED(4): " + queryType);
        });
        params.put("startTime", request.getStartTime());
        params.put("endTime", request.getEndTime());
        String key = firstNonBlank(
                getExtraConfig(config, "authKey"),
                getExtraConfig(config, "orderKey"),
                getExtraConfig(config, "key"));
        if (hasText(key)) {
            params.put("key", key);
        }
        String jdAppKey = getExtraConfig(config, "jd_appkey");
        if (hasText(jdAppKey)) {
            params.put("appkey", jdAppKey.trim());
        }
        String jdSecretKey = getExtraConfig(config, "jd_secretkey");
        if (hasText(jdSecretKey)) {
            params.put("secretkey", jdSecretKey.trim());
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
        LocalDate today = LocalDate.now(SHANGHAI_ZONE);
        for (JsonNode item : data) {
            String sourceOrderId = firstText(item, "orderId", "order_id");
            String skuId = firstText(item, "skuId", "sku_id");
            if (!hasText(sourceOrderId) || !hasText(skuId)) {
                throw new CpsVendorException("JD order line identity missing");
            }
            int validCode = item.path("validCode").asInt(-1);
            String payMonth = firstText(item, "payMonth");
            int mappedStatus = JdOrderSemantics.status(validCode, payMonth, today);
            int skuNum = item.path("skuNum").asInt(1);
            int skuReturnNum = item.path("skuReturnNum").asInt(0);

            Map<String, Object> evidence = new LinkedHashMap<>();
            evidence.put("validCode", String.valueOf(validCode));
            if (payMonth != null) {
                evidence.put("payMonth", payMonth);
            }
            evidence.put("statusReviewRequired", !JdOrderSemantics.known(validCode));
            if (skuReturnNum > 0 && skuReturnNum < skuNum) {
                evidence.put("refundReviewRequired", true);
            }

            String parentId = firstText(item, "parentId");
            String resolvedParentId = (hasText(parentId) && !"0".equals(parentId)) ? parentId : sourceOrderId;
            String positionId = firstText(item, "positionId");
            String adzoneId = (hasText(positionId) && !"0".equals(positionId))
                    ? positionId : firstText(item, "pid");

            orders.add(CpsOrderDTO.builder()
                    .platformCode(getPlatformCode())
                    .vendorCode(getVendorCode())
                    .platformOrderId(sourceOrderId + ":" + skuId)
                    .parentOrderId(resolvedParentId)
                    .itemId(skuId)
                    .itemTitle(firstText(item, "skuName"))
                    .itemPrice(firstDecimal(item, "price"))
                    .finalPrice(firstNonZeroDecimal(item, "actualCosPrice", "estimateCosPrice"))
                    .commissionRate(firstDecimal(item, "commissionRate"))
                    .commissionAmount(firstNonZeroDecimal(item, "actualFee", "estimateFee"))
                    .quantity(skuNum)
                    .platformStatus(mappedStatus)
                    .refundTag((skuReturnNum > 0 || mappedStatus == -1) ? 1 : 0)
                    .orderTime(firstText(item, "orderTime"))
                    .receiveTime(firstText(item, "finishTime"))
                    .settleTime(JdOrderSemantics.settlementTime(payMonth))
                    .platformUpdateTime(firstText(item, "modifyTime"))
                    .adzoneId(adzoneId)
                    .externalId(firstText(item, "subUnionId", "sub_union_id", "ext1"))
                    .extraFields(evidence)
                    .rawPayload(item.toString())
                    .build());
        }
        return orders;
    }

    // ==================== 连接测试 ====================

    @Override
    protected String getTestConnectionApiPath() {
        // /jd/query_goods 在无京东联盟历史订单时可能受限，使用 /jd/query_goods_rank 探测更稳定。
        return RANK_PATH;
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("rankId", 200000);
        params.put("sortType", 2);
        params.put("pageIndex", 1);
        params.put("pageSize", 1);
        return params;
    }

    // ==================== 私有方法 ====================

    private CpsGoodsItem parseJdGoodsItem(JsonNode item) {
        JsonNode priceInfo = item.path("priceInfo");
        JsonNode commissionInfo = item.path("commissionInfo");
        JsonNode shopInfo = item.path("shopInfo");
        JsonNode categoryInfo = item.path("categoryInfo");
        JsonNode bestCoupon = selectBestCoupon(item.path("couponInfo").path("couponList"));

        BigDecimal originalPrice = firstDecimal(priceInfo, "price");
        BigDecimal actualPrice = firstDecimal(priceInfo, "lowestCouponPrice", "lowestPrice", "price");
        String skuId = firstText(item, "skuId");
        String itemId = firstText(item, "itemId");
        String goodsId = firstNonBlank(itemId, skuId);
        String materialUrl = normalizeUrl(firstText(item, "materialUrl"));
        if (!hasText(materialUrl) && hasText(skuId)) {
            materialUrl = "https://item.jd.com/" + skuId + ".html";
        }
        String mainPic = extractMainPic(item);

        return CpsGoodsItem.builder()
                .goodsId(goodsId)
                .platformCode(getPlatformCode())
                .vendorCode(getVendorCode())
                .title(firstText(item, "skuName"))
                .mainPic(mainPic)
                .originalPrice(originalPrice)
                .actualPrice(actualPrice != null ? actualPrice : originalPrice)
                .couponPrice(bestCoupon == null ? null : firstDecimal(bestCoupon, "discount"))
                .couponConditions(bestCoupon == null ? null : firstDecimal(bestCoupon, "quota"))
                .couponEndTime(bestCoupon == null ? null
                        : formatEpochTime(firstText(bestCoupon, "useEndTime", "getEndTime")))
                .commissionRate(firstDecimal(commissionInfo, "commissionShare"))
                .commissionAmount(firstDecimal(commissionInfo, "couponCommission", "commission"))
                .monthSales(item.path("inOrderCount30Days").asLong(0L))
                .shopName(firstText(shopInfo, "shopName"))
                .shopType("g".equalsIgnoreCase(firstText(item, "owner")) ? 1 : 0)
                .itemLink(materialUrl)
                .brandName(firstText(item, "brandName"))
                .categoryName(firstText(categoryInfo, "cid1Name", "cid3Name"))
                .source("dingdanxia:jd_query_goods")
                .rawPayload(item.toString())
                .build();
    }

    private JsonNode selectBestCoupon(JsonNode couponList) {
        if (couponList == null || !couponList.isArray() || couponList.isEmpty()) {
            return null;
        }
        JsonNode first = null;
        for (JsonNode coupon : couponList) {
            if (first == null) {
                first = coupon;
            }
            if (coupon.path("isBest").asInt(0) == 1) {
                return coupon;
            }
        }
        return first;
    }

    private String extractMainPic(JsonNode item) {
        JsonNode imageList = item.path("imageInfo").path("imageList");
        if (imageList.isArray() && !imageList.isEmpty()) {
            String url = normalizeUrl(firstText(imageList.get(0), "url"));
            if (hasText(url)) {
                return url;
            }
        }
        return normalizeUrl(firstText(item.path("imageInfo"), "whiteImage"));
    }

    private String resolveMaterialId(CpsPromotionLinkRequest request) {
        String goodsId = request.getGoodsId();
        String itemLink = request.getItemLink();
        if (hasText(goodsId)) {
            String trimmedId = goodsId.trim();
            if (trimmedId.matches("\\d+")) {
                return hasText(itemLink) ? itemLink.trim() : "https://item.jd.com/" + trimmedId + ".html";
            }
            return trimmedId;
        }
        return firstNonBlank(itemLink, request.getOriginalContent());
    }

    private void applySortParams(Map<String, Object> params, Integer sortType) {
        if (sortType == null) {
            return;
        }
        switch (sortType) {
            case 1 -> {
                params.put("sortName", "inOrderCount30Days");
                params.put("sort", "desc");
            }
            case 2 -> {
                params.put("sortName", "price");
                params.put("sort", "asc");
            }
            case 3 -> {
                params.put("sortName", "price");
                params.put("sort", "desc");
            }
            case 4 -> {
                params.put("sortName", "commissionShare");
                params.put("sort", "desc");
            }
            default -> {
                // 综合排序不传 sortName
            }
        }
    }

    private String extractJdPositionId(String rawAdzoneId) {
        if (!hasText(rawAdzoneId)) {
            return null;
        }
        String trimmed = rawAdzoneId.trim();
        if (trimmed.matches("\\d+_\\d+_\\d+")) {
            return trimmed.substring(trimmed.lastIndexOf('_') + 1);
        }
        return trimmed.matches("\\d+") ? trimmed : null;
    }

    private boolean isValidJdPid(String pid) {
        return hasText(pid) && pid.trim().matches("\\d+_\\d+_\\d+");
    }

}
