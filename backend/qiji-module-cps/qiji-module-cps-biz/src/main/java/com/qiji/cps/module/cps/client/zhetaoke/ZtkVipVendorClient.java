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
 * 折淘客-唯品会联盟供应商客户端
 *
 * <p>基于折淘客开放平台唯品会接口（https://www.zhetaoke.com/one/api3.aspx）：
 * <ul>
 *   <li>关键词搜索：{@code GET /api/open_vip_queryWithOauth.ashx}</li>
 *   <li>商品详情V2/解析：{@code GET /api/open_vip_getByGoodsIdsV2WithOauth.ashx}</li>
 *   <li>推广转链：{@code GET /api/open_vip_genByVIPUrlWithOauth.ashx}</li>
 *   <li>订单查询：{@code GET /api/open_vip_orderListWithOauth.ashx}</li>
 *   <li>授权列表/连通测试：{@code GET /api/vip_shouquaninfo.ashx}</li>
 * </ul>
 * </p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class ZtkVipVendorClient extends AbstractZtkVendorClient {

    public static final String SEARCH_PATH = "/api/open_vip_queryWithOauth.ashx";
    public static final String DETAIL_V2_PATH = "/api/open_vip_getByGoodsIdsV2WithOauth.ashx";
    public static final String LINK_PATH = "/api/open_vip_genByVIPUrlWithOauth.ashx";
    public static final String ORDER_PATH = "/api/open_vip_orderListWithOauth.ashx";
    public static final String AUTH_INFO_PATH = "/api/vip_shouquaninfo.ashx";

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.VIP.getCode();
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
                        CpsGoodsSelectionOption.of("2", "价格升序"),
                        CpsGoodsSelectionOption.of("3", "价格降序"),
                        CpsGoodsSelectionOption.of("4", "佣金比例")))
                .supportedFilterKeys(List.of("priceLowerLimit", "priceUpperLimit"))
                .pageLocalFilterKeys(List.of("minCommissionRate", "minCommissionAmount"))
                .supportsNativeInitialFeed(false)
                .supportsCategoriesApi(false)
                .capabilityDesc("折淘客唯品会支持关键词搜索、详情V2解析、OAuth转链与订单同步")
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
            params.put("keyword", request.getKeyword().trim());
        }
        params.put("page", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("pageSize", clamp(request.getPageSize(), 20, 1, 50));
        if (request.getPriceLowerLimit() != null) {
            params.put("priceStart", request.getPriceLowerLimit().toPlainString());
        }
        if (request.getPriceUpperLimit() != null) {
            params.put("priceEnd", request.getPriceUpperLimit().toPlainString());
        }
        applyVipSort(params, request.getSortType());
        return params;
    }

    private void applyVipSort(Map<String, Object> params, Integer sortType) {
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
                params.put("fieldName", "COMMISSION");
                params.put("order", 1);
            }
            default -> {
                // 综合默认排序
            }
        }
    }

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode responseRoot, CpsGoodsSearchRequest request) {
        JsonNode resultNode = responseRoot.path("result");
        JsonNode list = resultNode.path("goodsInfoList");
        List<CpsGoodsItem> items = new ArrayList<>();
        if (list.isArray()) {
            for (JsonNode node : list) {
                CpsGoodsItem item = parseVipGoodsItem(node);
                if (item != null) {
                    items.add(item);
                }
            }
        }
        int pageNo = request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo());
        int pageSize = clamp(request.getPageSize(), 20, 1, 50);
        Long total = firstLong(resultNode, "total");
        return CpsGoodsSearchResult.builder()
                .list(items)
                .total(total != null ? total : (long) items.size())
                .pageNo(pageNo)
                .pageSize(pageSize)
                .build();
    }

    private CpsGoodsItem parseVipGoodsItem(JsonNode node) {
        String goodsId = firstText(node, "goodsId");
        if (!hasText(goodsId)) {
            return null;
        }
        BigDecimal marketPrice = firstDecimal(node, "marketPrice");
        BigDecimal vipPrice = firstDecimal(node, "vipPrice");
        BigDecimal commRate = firstDecimal(node, "commissionRate");
        BigDecimal commission = firstDecimal(node, "commission");
        if (commission == null && vipPrice != null && commRate != null) {
            commission = vipPrice.multiply(commRate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        }
        return CpsGoodsItem.builder()
                .goodsId(goodsId)
                .platformCode(CpsPlatformCodeEnum.VIP.getCode())
                .vendorCode(getVendorCode())
                .title(firstText(node, "goodsName"))
                .mainPic(normalizeUrl(firstText(node, "goodsMainPicture", "goodsThumbUrl")))
                .originalPrice(marketPrice)
                .actualPrice(vipPrice != null ? vipPrice : marketPrice)
                .commissionRate(commRate)
                .commissionAmount(commission)
                .shopName(firstText(node, "storeName", "brandName"))
                .shopType(1)
                .itemLink(normalizeUrl(firstText(node, "destUrl")))
                .brandName(firstText(node, "brandName"))
                .categoryName(firstText(node, "categoryName", "cat1stName"))
                .source("折淘客唯品会")
                .extraFields(selectedFields(node, "brandStoreSn", "discount", "cat1stId", "haiTao"))
                .rawPayload(node.toString())
                .build();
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
        params.put("url", firstNonBlank(request.getItemLink(), request.getGoodsId(), request.getOriginalContent()));
        String chanTag = firstNonBlank(request.getAdzoneId(), request.getChannelId(), config.getDefaultAdzoneId());
        if (hasText(chanTag)) {
            params.put("chanTag", chanTag);
        }
        if (hasText(request.getExternalId())) {
            params.put("statParam", request.getExternalId().trim());
        }
        return params;
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode responseRoot) {
        JsonNode list = responseRoot.path("result").path("urlInfoList");
        JsonNode data = list.isArray() && !list.isEmpty() ? list.get(0) : responseRoot;
        String shortUrl = normalizeUrl(firstText(data, "noEvokeUrl", "url"));
        String longUrl = normalizeUrl(firstText(data, "longUrl", "ulUrl"));
        return CpsPromotionLinkResult.builder()
                .shortUrl(firstNonBlank(shortUrl, longUrl))
                .longUrl(longUrl)
                .mobileUrl(normalizeUrl(firstText(data, "deeplinkUrl", "vipWxUrl")))
                .extraFields(selectedFields(data, "vipWxUrl", "deeplinkUrl", "vipQuickAppUrl", "ulUrl", "source"))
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
            params.put("sid", resolveSid(config));
            params.put("id", content.trim());
            params.put("queryDetail", "true");
            JsonNode response = executeRequest(DETAIL_V2_PATH, params, config);
            if (response == null || !isSuccessResponse(response)) {
                return CpsContentParseResult.unsupported("PARSE_FAILED", extractSearchFailureReason(response));
            }
            JsonNode list = response.path("result");
            if (list.isObject() && list.has("goodsInfoList")) {
                list = list.path("goodsInfoList");
            }
            JsonNode data = list.isArray() && !list.isEmpty() ? list.get(0) : response;
            String goodsId = firstText(data, "goodsId");
            if (!hasText(goodsId)) {
                return CpsContentParseResult.unsupported("GOODS_ID_NOT_FOUND", "未能解析唯品会商品ID");
            }
            return CpsContentParseResult.builder()
                    .platformCode(CpsPlatformCodeEnum.VIP.getCode())
                    .supported(true)
                    .goodsId(goodsId)
                    .itemLink(normalizeUrl(firstText(data, "destUrl")))
                    .title(firstText(data, "goodsName"))
                    .build();
        } catch (Exception e) {
            log.warn("[{}:{}] 解析唯品会内容异常: type={}", getVendorCode(), getPlatformCode(),
                    e.getClass().getSimpleName());
            return CpsContentParseResult.unsupported("PARSE_ERROR", "折淘客唯品会内容解析异常");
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
        params.put("sid", resolveSid(config));
        Long startMs = toUnixMillis(request.getStartTime());
        Long endMs = toUnixMillis(request.getEndTime());
        boolean byUpdate = request.getQueryType() == null || request.getQueryType() != 1;
        if (byUpdate) {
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
        params.put("page", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("pageSize", clamp(request.getPageSize(), 50, 1, 100));
        return params;
    }

    @Override
    protected List<CpsOrderDTO> parseOrderQueryResponse(JsonNode responseRoot) {
        List<CpsOrderDTO> orders = new ArrayList<>();
        JsonNode list = responseRoot.path("result").path("orderInfoList");
        if (!list.isArray()) {
            return orders;
        }
        for (JsonNode node : list) {
            String orderSn = firstText(node, "orderSn");
            if (!hasText(orderSn)) {
                continue;
            }
            Integer rawStatus = firstInt(node, "status");
            int platformStatus = mapVipOrderStatus(rawStatus, firstInt(node, "settled"));
            JsonNode detail = node.path("detailList").isArray() && !node.path("detailList").isEmpty()
                    ? node.path("detailList").get(0) : objectMapper.createObjectNode();

            orders.add(CpsOrderDTO.builder()
                    .platformOrderId(orderSn)
                    .parentOrderId(orderSn)
                    .platformCode(CpsPlatformCodeEnum.VIP.getCode())
                    .vendorCode(getVendorCode())
                    .itemId(firstText(detail, "goodsId"))
                    .itemTitle(firstText(detail, "goodsName"))
                    .itemPic(normalizeUrl(firstText(detail, "goodsThumb")))
                    .finalPrice(firstDecimal(node, "totalCost", "commissionTotalCost"))
                    .commissionRate(firstDecimal(detail, "commissionRate"))
                    .commissionAmount(firstNonZeroDecimal(node, "commission"))
                    .quantity(firstNonNullInt(firstInt(detail, "goodsCount"), 1))
                    .platformStatus(platformStatus)
                    .orderTime(normalizeDateTime(firstText(node, "orderTime")))
                    .payTime(normalizeDateTime(firstText(node, "orderTime")))
                    .receiveTime(normalizeDateTime(firstText(node, "signTime")))
                    .settleTime(normalizeDateTime(firstText(node, "settledTime")))
                    .platformUpdateTime(normalizeDateTime(firstText(node, "lastUpdateTime", "orderTime")))
                    .adzoneId(firstText(node, "channelTag", "pid"))
                    .externalId(firstText(node, "statParam", "channelTag"))
                    .refundTag(platformStatus == -1 ? 1 : 0)
                    .extraFields(selectedFields(node, "status", "settled", "channelTag", "statParam", "orderSubStatusName"))
                    .rawPayload(node.toString())
                    .build());
        }
        return orders;
    }

    @Override
    protected CpsOrderPageResult resolveOrderPageResult(JsonNode response, CpsOrderQueryRequest request,
                                                        List<CpsOrderDTO> orders) {
        JsonNode resultNode = response == null ? null : response.path("result");
        Long total = firstLong(resultNode, "total");
        int pageNo = request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo());
        int pageSize = clamp(request.getPageSize(), 50, 1, 100);
        if (total != null) {
            boolean more = (long) pageNo * pageSize < total;
            return CpsOrderPageResult.page(orders, more ? pageNo + 1 : null, more);
        }
        return resolveZtkArrayOrderPageResult(resultNode, request, orders, 100);
    }

    private int mapVipOrderStatus(Integer status, Integer settled) {
        if (status == null) {
            return 0;
        }
        if (status == 0) {
            return -1; // 不合格/失效
        }
        if (status == 2) {
            return settled != null && settled == 1 ? 3 : 2;
        }
        return 1; // 1-待定/已付款
    }

    // ==================== 连接测试 ====================

    @Override
    protected String getTestConnectionApiPath() {
        return AUTH_INFO_PATH;
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        return new LinkedHashMap<>();
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams(CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        String sid = resolveSid(config);
        if (hasText(sid)) {
            params.put("sid", sid);
        }
        params.put("page", 1);
        return params;
    }

}
