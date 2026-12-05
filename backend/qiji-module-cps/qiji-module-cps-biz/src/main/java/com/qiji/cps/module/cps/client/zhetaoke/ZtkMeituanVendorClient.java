package com.qiji.cps.module.cps.client.zhetaoke;

import com.fasterxml.jackson.databind.JsonNode;
import com.qiji.cps.module.cps.client.CpsVendorCapability;
import com.qiji.cps.module.cps.client.CpsVendorConfigField;
import com.qiji.cps.module.cps.client.CpsVendorConfigSchema;
import com.qiji.cps.module.cps.client.CpsVendorException;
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
 * 折淘客-美团联盟供应商客户端
 *
 * <p>基于折淘客开放平台美团接口（https://www.zhetaoke.com/one/api3.aspx）：
 * <ul>
 *   <li>商品券查询：{@code POST/GET /Api/open_meituan_query_coupon.ashx}（注意路径大小写 {@code /Api/}）</li>
 *   <li>活动转链：{@code POST/GET /api/open_meituan_generateLink.ashx}（{@code customer_id} 限 11 位数字）</li>
 *   <li>订单查询：{@code GET /api/open_meituan_orderList2.ashx}</li>
 *   <li>活动列表/连通测试：{@code GET /api/api_activity.ashx?type=10}</li>
 * </ul>
 * </p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class ZtkMeituanVendorClient extends AbstractZtkVendorClient {

    public static final String SEARCH_PATH = "/Api/open_meituan_query_coupon.ashx";
    public static final String LINK_PATH = "/api/open_meituan_generateLink.ashx";
    public static final String ORDER_PATH = "/api/open_meituan_orderList2.ashx";
    public static final String ACTIVITY_LIST_PATH = "/api/api_activity.ashx";

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.MEITUAN.getCode();
    }

    @Override
    public Set<CpsVendorCapability> getCapabilities() {
        return EnumSet.of(
                CpsVendorCapability.GOODS_SEARCH,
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
                .supportedSearchModes(List.of("keyword"))
                .supportedSortOptions(List.of(
                        CpsGoodsSelectionOption.of("0", "综合"),
                        CpsGoodsSelectionOption.of("1", "销量降序"),
                        CpsGoodsSelectionOption.of("2", "价格升序")))
                .supportedFilterKeys(List.of("priceLowerLimit", "priceUpperLimit"))
                .pageLocalFilterKeys(List.of("minCommissionRate", "minCommissionAmount"))
                .supportsNativeInitialFeed(true)
                .supportsCategoriesApi(false)
                .capabilityDesc("折淘客美团支持到家/到店商品券搜索、活动转链（H5/短链/小程序/团口令）与美团订单同步")
                .build();
    }

    // ==================== 商品券搜索 ====================

    @Override
    protected String getSearchApiPath() {
        return SEARCH_PATH;
    }

    @Override
    public CpsGoodsSearchResult searchGoods(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        try {
            Map<String, Object> params = buildSearchParams(request, config);
            String fullUrl = resolveApiBaseUrl(SEARCH_PATH, config) + SEARCH_PATH;
            JsonNode response = executePostRequest(fullUrl, params, config);
            if (response == null || !isSuccessResponse(response)) {
                String failureReason = extractSearchFailureReason(response);
                log.warn("[{}:{}] 美团商品券搜索失败: reason={}", getVendorCode(), getPlatformCode(), failureReason);
                return buildEmptyResult(request, failureReason);
            }
            return parseSearchResponse(response, request);
        } catch (Exception e) {
            log.error("[{}:{}] 美团商品券搜索异常: type={}", getVendorCode(), getPlatformCode(),
                    e.getClass().getSimpleName());
            return buildEmptyResult(request, "折淘客美团商品券搜索调用异常");
        }
    }

    @Override
    protected Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("platform", firstNonBlank(getExtraConfig(config, "platform"), "1"));
        String bizLine = getExtraConfig(config, "bizLine");
        if (hasText(bizLine)) {
            params.put("bizLine", bizLine);
        }
        if (hasText(request.getKeyword())) {
            params.put("searchText", request.getKeyword().trim());
        }
        params.put("pageNo", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("pageSize", clamp(request.getPageSize(), 20, 1, 50));
        String longitude = getExtraConfig(config, "longitude");
        String latitude = getExtraConfig(config, "latitude");
        if (hasText(longitude) && hasText(latitude)) {
            params.put("longitude", longitude);
            params.put("latitude", latitude);
        }
        return params;
    }

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode responseRoot, CpsGoodsSearchRequest request) {
        JsonNode data = responseRoot.path("data");
        List<CpsGoodsItem> items = new ArrayList<>();
        if (data.isArray()) {
            for (JsonNode node : data) {
                CpsGoodsItem item = parseMeituanCouponItem(node);
                if (item != null) {
                    items.add(item);
                }
            }
        }
        int pageNo = request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo());
        int pageSize = clamp(request.getPageSize(), 20, 1, 50);
        Long total = firstLong(responseRoot, "total", "totalCount");
        long resolvedTotal = total != null ? total
                : (items.size() >= pageSize ? (long) (pageNo + 1) * pageSize : (long) (pageNo - 1) * pageSize + items.size());
        return CpsGoodsSearchResult.builder()
                .list(items)
                .total(resolvedTotal)
                .pageNo(pageNo)
                .pageSize(pageSize)
                .build();
    }

    private CpsGoodsItem parseMeituanCouponItem(JsonNode node) {
        JsonNode detail = node.path("couponPackDetail");
        String skuViewId = firstText(detail, "skuViewId", "id");
        if (!hasText(skuViewId)) {
            skuViewId = firstText(node, "skuViewId", "id");
        }
        if (!hasText(skuViewId)) {
            return null;
        }
        BigDecimal originalPrice = firstDecimal(detail, "originalPrice", "marketPrice");
        BigDecimal sellPrice = firstDecimal(detail, "sellPrice", "price");
        BigDecimal commPercentRaw = firstDecimal(node.path("commissionInfo"), "commissionPercent");
        // 美团 commissionPercent 为万分比（例如 1000 表示 10%）
        BigDecimal commRate = commPercentRaw == null ? null
                : (commPercentRaw.compareTo(BigDecimal.valueOf(100)) > 0
                ? commPercentRaw.divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP) : commPercentRaw);
        BigDecimal commAmount = firstDecimal(node.path("commissionInfo"), "commission");
        if (commAmount == null && sellPrice != null && commRate != null) {
            commAmount = sellPrice.multiply(commRate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        }
        return CpsGoodsItem.builder()
                .goodsId(skuViewId)
                .platformCode(CpsPlatformCodeEnum.MEITUAN.getCode())
                .vendorCode(getVendorCode())
                .title(firstText(detail, "name", "title"))
                .mainPic(normalizeUrl(firstText(detail, "headUrl", "pic")))
                .originalPrice(originalPrice)
                .actualPrice(sellPrice != null ? sellPrice : originalPrice)
                .commissionRate(commRate)
                .commissionAmount(commAmount)
                .monthSales(parseSaleVolume(firstText(detail, "saleVolume")))
                .shopName(firstText(node.path("brandInfo"), "brandName"))
                .brandName(firstText(node.path("brandInfo"), "brandName"))
                .couponStartTime(normalizeDateTime(firstText(detail, "startTime")))
                .couponEndTime(normalizeDateTime(firstText(detail, "endTime")))
                .source("折淘客美团")
                .extraFields(selectedFields(detail, "skuViewId", "couponNum", "validTime", "saleVolume"))
                .rawPayload(node.toString())
                .build();
    }

    private Long parseSaleVolume(String text) {
        if (!hasText(text)) {
            return null;
        }
        String digits = text.replaceAll("\\D+", "");
        if (digits.isEmpty()) {
            return null;
        }
        try {
            return Long.valueOf(digits);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    // ==================== 推广转链 ====================

    @Override
    protected String getPromotionLinkApiPath() {
        return LINK_PATH;
    }

    @Override
    public CpsPromotionLinkResult generatePromotionLink(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        try {
            Map<String, Object> params = buildPromotionLinkParams(request, config);
            String fullUrl = resolveApiBaseUrl(LINK_PATH, config) + LINK_PATH;
            JsonNode response = executePostRequest(fullUrl, params, config);
            if (response == null || !isSuccessResponse(response)) {
                return rejectPromotionLink(request, response);
            }
            return parsePromotionLinkResponse(response);
        } catch (CpsVendorException e) {
            throw e;
        } catch (Exception e) {
            log.error("[{}:{}] 美团转链异常: actId={}, type={}",
                    getVendorCode(), getPlatformCode(), request.getGoodsId(), e.getClass().getSimpleName());
            return null;
        }
    }

    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("sid", resolveSid(config));
        params.put("actId", firstNonBlank(request.getGoodsId(), request.getItemLink(), getExtraConfig(config, "defaultActId")));
        params.put("linkType", firstNonBlank(getExtraConfig(config, "linkType"), "2"));
        String customerId = sanitizeNumericCustomerId(firstNonBlank(request.getExternalId(), request.getChannelId()), 11);
        if (hasText(customerId)) {
            params.put("customer_id", customerId);
        }
        String miniCode = getExtraConfig(config, "miniCode");
        if (hasText(miniCode)) {
            params.put("miniCode", miniCode);
        }
        return params;
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode responseRoot) {
        String dataStr = firstText(responseRoot, "data");
        boolean isUrl = hasText(dataStr) && (dataStr.startsWith("http://") || dataStr.startsWith("https://"));
        Map<String, Object> extraFields = selectedFields(responseRoot,
                "wx_mini_pic", "qrcode_chang_pic", "qrcode_wx_pic", "des");
        return CpsPromotionLinkResult.builder()
                .shortUrl(isUrl ? dataStr : null)
                .longUrl(isUrl ? dataStr : null)
                .mobileUrl(!isUrl && hasText(dataStr) && dataStr.contains("://") ? dataStr : null)
                .tpwd(!isUrl && hasText(dataStr) && !dataStr.contains("://") ? dataStr : null)
                .extraFields(extraFields)
                .rawPayload(responseRoot.toString())
                .build();
    }

    // ==================== 订单查询 ====================

    @Override
    protected String getOrderQueryApiPath() {
        return ORDER_PATH;
    }

    @Override
    protected Map<String, Object> buildOrderQueryParams(CpsOrderQueryRequest request, CpsVendorConfig config) {
        return buildLianmengOrderParams(request, config, null);
    }

    @Override
    public CpsOrderPageResult queryOrderPage(CpsOrderQueryRequest request, CpsVendorConfig config) {
        return executeLianmengOrderPage(request, config, ORDER_PATH, null, CpsPlatformCodeEnum.MEITUAN.getCode());
    }

    @Override
    protected List<CpsOrderDTO> parseOrderQueryResponse(JsonNode responseRoot) {
        return parseLianmengOrders(responseRoot, CpsPlatformCodeEnum.MEITUAN.getCode());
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
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("type", "10");
        return params;
    }

}
