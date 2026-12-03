package com.qiji.cps.module.cps.client.csj;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qiji.cps.module.cps.client.CpsThirdPartyActivityVendorClient;
import com.qiji.cps.module.cps.client.CpsVendorCapability;
import com.qiji.cps.module.cps.client.CpsVendorConfigField;
import com.qiji.cps.module.cps.client.CpsVendorConfigSchema;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.CpsVendorGovernancePolicy;
import com.qiji.cps.module.cps.client.common.AbstractApiVendorClient;
import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.enums.CpsPlatformCodeEnum;
import com.qiji.cps.module.cps.enums.CpsVendorCodeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 穿山甲电商联盟（CSJ Pangolin E-commerce）抖音电商 CPS 供应商客户端
 *
 * <p>对接穿山甲电商联盟开放接口（如《订单查询接口》28733）：
 * <ul>
 *   <li>网关地址：https://ecom.pangolin-sdk-toutiao.com（支持 http/https）</li>
 *   <li>订单查询接口：/order/search（支持分页拉取与按订单状态流转对账）</li>
 *   <li>商品搜索接口：/product/search</li>
 *   <li>商品转链接口：/product/link</li>
 *   <li>认证与签名：基于 MD5 签名机制与 data 紧凑 JSON 报文封装</li>
 * </ul>
 * </p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class CsjDouyinVendorClient extends AbstractApiVendorClient
        implements CpsThirdPartyActivityVendorClient {

    private static final String DEFAULT_BASE_URL = "https://ecom.pangolin-sdk-toutiao.com";
    private static final String ORDER_SEARCH_PATH = "/order/search";
    private static final String PRODUCT_SEARCH_PATH = "/product/search";
    private static final String PRODUCT_LINK_PATH = "/product/link";

    private static final ZoneId SHANGHAI_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final HttpClient httpClient;

    public CsjDouyinVendorClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public CsjDouyinVendorClient(HttpClient httpClient) {
        this.httpClient = httpClient;
    }

    @Override
    public String getVendorCode() {
        return CpsVendorCodeEnum.CSJ.getCode();
    }

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.DOUYIN.getCode();
    }

    @Override
    public String getVendorType() {
        return "aggregator";
    }

    @Override
    protected boolean isSuccessResponse(JsonNode response) {
        return response != null && response.path("code").asInt(-1) == 0;
    }

    @Override
    public CpsVendorGovernancePolicy getGovernancePolicy() {
        return CpsVendorGovernancePolicy.builder()
                .timeoutMillis(5000)
                .rateLimitPerMinute(120)
                .circuitBreakerOpenMillis(10000)
                .metricsEnabled(true)
                .build();
    }

    @Override
    public Set<CpsVendorCapability> getCapabilities() {
        return EnumSet.of(
                CpsVendorCapability.GOODS_SEARCH,
                CpsVendorCapability.PROMOTION_LINK,
                CpsVendorCapability.ORDER_QUERY,
                CpsVendorCapability.CONNECTION_TEST
        );
    }

    @Override
    public CpsVendorSearchCapabilityProfile getSearchCapabilityProfile() {
        return CpsVendorSearchCapabilityProfile.builder()
                .supportedSearchModes(List.of("keyword"))
                .supportedSortOptions(List.of(CpsGoodsSelectionOption.of("0", "综合")))
                .supportedFilterKeys(List.of("priceLowerLimit", "priceUpperLimit"))
                .pageLocalFilterKeys(List.of("minCommissionRate", "minCommissionAmount"))
                .supportsNativeInitialFeed(false)
                .capabilityDesc("穿山甲抖音支持关键词搜索与价位筛选；初始货源、热词与联想词自动适配平台配置与本地记录")
                .build();
    }

    @Override
    public CpsVendorConfigSchema getConfigSchema() {
        return new CpsVendorConfigSchema(List.of(
                CpsVendorConfigField.required("appKey", true),
                CpsVendorConfigField.required("appSecret", true),
                CpsVendorConfigField.optional("defaultAdzoneId", false),
                CpsVendorConfigField.optional("apiBaseUrl", false),
                CpsVendorConfigField.optional("timeoutMs", false)
        ));
    }

    // ==================== 模板方法实现 ====================

    @Override
    protected String getSearchApiPath() {
        return PRODUCT_SEARCH_PATH;
    }

    @Override
    protected Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> dataMap = new LinkedHashMap<>();
        if (StringUtils.hasText(request.getKeyword())) {
            dataMap.put("keyword", request.getKeyword().trim());
        }
        int page = request.getPageNo() != null && request.getPageNo() > 0 ? request.getPageNo() : 1;
        int size = request.getPageSize() != null && request.getPageSize() > 0 ? Math.min(request.getPageSize(), 20) : 20;
        dataMap.put("page", page);
        dataMap.put("page_size", size);
        if (request.getPriceLowerLimit() != null) {
            dataMap.put("min_price", request.getPriceLowerLimit().multiply(BigDecimal.valueOf(100)).longValue());
        }
        if (request.getPriceUpperLimit() != null) {
            dataMap.put("max_price", request.getPriceUpperLimit().multiply(BigDecimal.valueOf(100)).longValue());
        }
        return dataMap;
    }

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode response, CpsGoodsSearchRequest request) {
        int page = request.getPageNo() != null && request.getPageNo() > 0 ? request.getPageNo() : 1;
        int size = request.getPageSize() != null && request.getPageSize() > 0 ? Math.min(request.getPageSize(), 50) : 20;
        return parseGoodsSearchResult(response, page, size);
    }

    @Override
    protected String getPromotionLinkApiPath() {
        return PRODUCT_LINK_PATH;
    }

    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        Map<String, Object> dataMap = new LinkedHashMap<>();
        if (StringUtils.hasText(request.getGoodsId())) {
            String goodsId = request.getGoodsId().trim();
            if (goodsId.startsWith("mat:") || goodsId.startsWith("act:") || goodsId.startsWith("material:")) {
                String matId = goodsId.substring(goodsId.indexOf(':') + 1);
                dataMap.put("material_id", matId);
                dataMap.put("product_id", matId);
            } else {
                dataMap.put("product_id", goodsId);
            }
        } else if (StringUtils.hasText(request.getItemLink())) {
            dataMap.put("product_url", request.getItemLink().trim());
        }
        String customInfo = StringUtils.hasText(request.getExternalId()) ? request.getExternalId() : request.getAdzoneId();
        if (StringUtils.hasText(customInfo)) {
            if (!customInfo.matches("[A-Za-z0-9_]{1,40}")) {
                throw new IllegalArgumentException("CSJ external_info must contain at most 40 letters, digits or underscores");
            }
            dataMap.put("external_info", customInfo.trim());
        }
        if (StringUtils.hasText(request.getAdzoneId())) {
            dataMap.put("pid", request.getAdzoneId().trim());
        }
        return dataMap;
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode response) {
        JsonNode data = response.path("data");
        String clickUrl = firstText(data, "/click_url", "/promotion_url", "/url", "/short_url");
        String shortUrl = firstText(data, "/short_url", "/short_click_url");
        String deepLink = firstText(data, "/deep_link", "/schema", "/open_url");
        String dyPassword = firstText(data, "/dy_password", "/token", "/command");

        return CpsPromotionLinkResult.builder()
                .shortUrl(shortUrl)
                .longUrl(clickUrl)
                .tpwd(dyPassword)
                .mobileUrl(deepLink)
                .build();
    }

    @Override
    protected String getOrderQueryApiPath() {
        return ORDER_SEARCH_PATH;
    }

    @Override
    protected Map<String, Object> buildOrderQueryParams(CpsOrderQueryRequest request, CpsVendorConfig config) {
        return buildOrderSearchData(request, config);
    }

    @Override
    protected List<CpsOrderDTO> parseOrderQueryResponse(JsonNode response) {
        JsonNode data = response.path("data");
        List<CpsOrderDTO> orders = new ArrayList<>();
        JsonNode orderArray = firstArray(data, "orders", "order_list", "list");
        if (orderArray == null && data.isArray()) {
            orderArray = data;
        }
        if (orderArray == null) {
            orderArray = firstArray(response, "orders", "order_list");
        }
        String nextCursor = firstText(data, "/cursor", "/next_cursor", "/next_page");
        if (orderArray != null && orderArray.isArray()) {
            for (JsonNode item : orderArray) {
                orders.add(mapOrder(item, nextCursor));
            }
        } else {
            throw new CpsVendorException("CSJ order response lacks orders array");
        }
        return orders;
    }

    @Override
    protected String getTestConnectionApiPath() {
        return ORDER_SEARCH_PATH;
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        long now = Instant.now().getEpochSecond();
        Map<String, Object> dataMap = new LinkedHashMap<>();
        dataMap.put("size", 1);
        dataMap.put("cursor", "0");
        dataMap.put("start_time", now - 3600);
        dataMap.put("end_time", now);
        dataMap.put("order_type", 2);
        return dataMap;
    }

    @Override
    protected JsonNode executeRequest(String path, Map<String, Object> params, CpsVendorConfig config) {
        return executePost(path, params, config);
    }

    // ==================== 业务接口实现 ====================

    @Override
    public boolean testConnection(CpsVendorConfig config) {
        String appId = resolveAppId(config);
        String secureKey = resolveSecureKey(config);
        if (!StringUtils.hasText(appId) || !StringUtils.hasText(secureKey)) {
            log.warn("[穿山甲CSJ客户端] 测试连接失败：appId 或 secureKey 未配置");
            return false;
        }

        try {
            Map<String, Object> dataMap = buildTestConnectionParams();
            JsonNode response = executeRequest(ORDER_SEARCH_PATH, dataMap, config);
            int code = response.path("code").asInt(-1);
            if (code == 0) {
                log.info("[穿山甲CSJ客户端] 测试连接成功 [appId={}]", appId);
                return true;
            }
            log.warn("[穿山甲CSJ客户端] 测试连接失败，上游返回 code={}, message={}",
                    code, response.path("message").asText());
            return false;
        } catch (Exception e) {
            log.warn("[穿山甲CSJ客户端] 测试连接异常: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public CpsOrderPageResult queryOrderPage(CpsOrderQueryRequest request, CpsVendorConfig config) {
        Map<String, Object> dataMap = buildOrderSearchData(request, config);
        JsonNode response = executeRequest(ORDER_SEARCH_PATH, dataMap, config);

        int code = response.path("code").asInt(-1);
        if (code != 0) {
            String msg = response.path("message").asText("上游请求失败");
            throw CpsVendorException.upstreamRejected(getVendorCode(), getPlatformCode(),
                    CpsVendorCapability.ORDER_QUERY, String.valueOf(code), msg);
        }

        List<CpsOrderDTO> orders = parseOrderQueryResponse(response);
        JsonNode data = response.path("data");
        String nextCursor = firstText(data, "/cursor", "/next_cursor", "/next_page");
        Boolean hasMore = firstBoolean(data, "/has_more", "/hasMore");
        if (Boolean.TRUE.equals(hasMore) && nextCursor == null) {
            throw new CpsVendorException("CSJ order response promises more orders without a cursor");
        }

        if (nextCursor != null && (hasMore == null || hasMore)) {
            return CpsOrderPageResult.cursor(orders, nextCursor, true);
        }
        return CpsOrderPageResult.page(orders, null, false);
    }

    @Override
    public List<CpsOrderDTO> queryOrders(CpsOrderQueryRequest request, CpsVendorConfig config) {
        return queryOrderPage(request, config).getItems();
    }

    // ==================== 私有辅助方法 ====================

    private Map<String, Object> buildOrderSearchData(CpsOrderQueryRequest request, CpsVendorConfig config) {
        Map<String, Object> data = new LinkedHashMap<>();
        int size = request.getPageSize() != null && request.getPageSize() > 0 ? Math.min(request.getPageSize(), 50) : 50;
        data.put("size", size);

        if (StringUtils.hasText(request.getPositionIndex())) {
            data.put("cursor", request.getPositionIndex().trim());
        } else if (request.getPageNo() != null && request.getPageNo() > 1) {
            data.put("cursor", String.valueOf((request.getPageNo() - 1) * size));
        } else {
            data.put("cursor", "0");
        }

        long now = Instant.now().getEpochSecond();
        long startTime = parseEpochSecond(request.getStartTime(), now - 86400);
        long endTime = parseEpochSecond(request.getEndTime(), now);
        data.put("start_time", startTime);
        data.put("end_time", endTime);

        // Protocol 28733 separates distribution category from query time.
        int queryType = request.getQueryType() == null ? 4 : request.getQueryType();
        data.put("time_type", switch (queryType) {
            case 2 -> "pay";
            case 4 -> "update";
            default -> throw new IllegalArgumentException("CSJ only supports unified PAID(2) and UPDATED(4) time");
        });
        int orderType = request.getOrderScene() == null ? 1 : request.getOrderScene();
        if (orderType < 1 || orderType > 5) throw new IllegalArgumentException("CSJ orderScene must be a distribution order type 1..5");
        data.put("order_type", orderType);

        return data;
    }

    private JsonNode executePost(String path, Map<String, Object> dataMap, CpsVendorConfig config) {
        String appId = resolveAppId(config);
        String secureKey = resolveSecureKey(config);
        String baseUrl = resolveBaseUrl(config);

        if (!StringUtils.hasText(appId) || !StringUtils.hasText(secureKey)) {
            throw new CpsVendorException("CSJ Pangolin configuration missing appId or secureKey");
        }

        Map<String, Object> envelope = CsjOpenApiSigner.buildEnvelope(appId, secureKey, dataMap);
        String requestJson = CsjOpenApiSigner.compactJson(envelope);

        int timeoutMs = resolveTimeoutMs(config);
        String fullUrl = baseUrl.replaceAll("/+$", "") + path;

        try {
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(fullUrl))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofMillis(timeoutMs))
                    .POST(HttpRequest.BodyPublishers.ofString(requestJson, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> httpResponse = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (httpResponse.statusCode() >= 400) {
                throw new CpsVendorException("CSJ HTTP error: " + httpResponse.statusCode());
            }
            return OBJECT_MAPPER.readTree(httpResponse.body());
        } catch (CpsVendorException e) {
            throw e;
        } catch (Exception e) {
            throw new CpsVendorException("Failed to invoke CSJ endpoint " + fullUrl + ": " + e.getMessage(), e);
        }
    }

    private CpsOrderDTO mapOrder(JsonNode item, String nextCursor) {
        String platformOrderId = firstText(item, "/order_id", "/orderId", "/id");
        String parentOrderId = firstText(item, "/parent_order_id", "/parentOrderId");
        String itemId = firstText(item, "/product_id", "/productId", "/goods_id");
        String itemTitle = firstText(item, "/product_name", "/productName", "/title");
        String itemPic = firstText(item, "/product_img", "/productImg", "/cover");

        BigDecimal finalPrice = orderYuan(item, "total_pay_amount", "pay_amount", "pay_goods_amount", "payGoodsAmount");
        BigDecimal itemPrice = orderYuan(item, "item_price", "price", "goods_price");
        if (itemPrice == null && finalPrice != null) {
            itemPrice = finalPrice;
        }

        BigDecimal commissionAmount = "SETTLE".equalsIgnoreCase(firstText(item, "/flow_point", "/flowPoint"))
                ? orderYuan(item, "ads_real_commission", "commission", "estimated_commission", "estimatedCommission", "cos_fee")
                : orderYuan(item, "estimated_commission", "estimatedCommission", "commission", "cos_fee", "ads_real_commission");
        BigDecimal commissionRate = item.hasNonNull("split_rate")
                ? new BigDecimal(item.path("split_rate").asText()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : parseCommissionRate(item, "commission_rate", "commissionRate", "cos_ratio");

        int quantity = firstInt(item, 1, "/item_num", "/itemNum", "/num");

        // 订单状态映射
        int rawStatus = parseOrderStatus(item);
        int refundTag = isRefunded(item, rawStatus) ? 1 : 0;

        String orderTime = formatDateTime(item, "order_time", "create_time");
        String payTime = formatDateTime(item, "pay_success_time", "pay_time");
        String settleTime = formatDateTime(item, "settle_time", "settled_time");

        String pid = firstText(item, "/pid", "/adzone_id");
        String externalId = firstText(item, "/external_info", "/custom_info", "/external_id");

        Map<String, Object> extraFields = new LinkedHashMap<>();
        if (item.has("flow_point")) {
            extraFields.put("flowPoint", item.path("flow_point").asText());
        }
        if (item.has("shop_name")) {
            extraFields.put("shopName", item.path("shop_name").asText());
        }
        if (item.hasNonNull("after_sales_status")) {
            extraFields.put("afterSalesStatus", item.path("after_sales_status").asInt());
            if (item.path("after_sales_status").asInt() == 2) {
                extraFields.put("refundReviewRequired", true);
            }
        }
        if (refundTag == 1) extraFields.put("refundReviewRequired", true);

        return CpsOrderDTO.builder()
                .platformOrderId(platformOrderId)
                .parentOrderId(parentOrderId)
                .platformCode(getPlatformCode())
                .vendorCode(getVendorCode())
                .itemId(itemId)
                .itemTitle(itemTitle)
                .itemPic(itemPic)
                .itemPrice(itemPrice)
                .finalPrice(finalPrice)
                .commissionRate(commissionRate)
                .commissionAmount(commissionAmount)
                .quantity(quantity)
                .platformStatus(rawStatus)
                .orderTime(orderTime)
                .payTime(payTime)
                .settleTime(settleTime)
                .receiveTime(formatDateTime(item, "confirm_time"))
                .platformUpdateTime(formatDateTime(item, "update_time"))
                .refundUpdateTime(formatDateTime(item, "refund_time"))
                .adzoneId(pid)
                .externalId(externalId)
                .refundTag(refundTag)
                .nextPositionIndex(nextCursor)
                .extraFields(extraFields)
                .rawPayload(item.toString())
                .build();
    }

    private BigDecimal orderYuan(JsonNode item, String... fieldNames) {
        // All order amounts in protocol 28733, including floating commission, are cents.
        for (String field : fieldNames) {
            if (item.hasNonNull(field) && !item.path(field).asText().isBlank()) {
                return new BigDecimal(item.path(field).asText()).movePointLeft(2).setScale(2, RoundingMode.HALF_UP);
            }
        }
        return null;
    }

    private int parseOrderStatus(JsonNode item) {
        String flowPoint = firstText(item, "/flow_point", "/flowPoint", "/status_desc");
        if (StringUtils.hasText(flowPoint)) {
            String upper = flowPoint.toUpperCase(Locale.ROOT);
            if (upper.contains("PAY") || upper.contains("支付")) {
                return 1; // PAID
            }
            if (upper.contains("CONFIRM") || upper.contains("RECEIVE") || upper.contains("收货")) {
                return 2; // RECEIVED
            }
            if (upper.contains("SETTLE") || upper.contains("结算")) {
                return 3; // SETTLED
            }
            if (upper.contains("REFUND") || upper.contains("退款") || upper.contains("INVALID") || upper.contains("失效")) {
                return -1; // INVALID
            }
        }

        int status = item.path("status").asInt(item.path("order_status").asInt(0));
        return switch (status) {
            case 1 -> 1;  // 已支付
            case 2 -> 2;  // 已收货
            case 3 -> 3;  // 已结算
            case 4, 5, -1 -> -1; // 退款/失效
            default -> status;
        };
    }

    private boolean isRefunded(JsonNode item, int status) {
        if (status == -1) {
            return true;
        }
        String flowPoint = firstText(item, "/flow_point", "/flowPoint");
        if (StringUtils.hasText(flowPoint) && (flowPoint.toUpperCase(Locale.ROOT).contains("REFUND") || flowPoint.contains("退款"))) {
            return true;
        }
        return item.path("refund_status").asInt(0) > 0;
    }

    private CpsGoodsSearchResult parseGoodsSearchResult(JsonNode response, int page, int size) {
        JsonNode data = response.path("data");
        JsonNode listNode = firstArray(data, "products", "goods_list", "list");
        List<CpsGoodsItem> goodsList = new ArrayList<>();
        if (listNode != null && listNode.isArray()) {
            for (JsonNode node : listNode) {
                String goodsId = firstText(node, "/product_id", "/id");
                String title = firstText(node, "/product_name", "/title");
                String cover = firstText(node, "/product_img", "/cover");
                BigDecimal price = toYuan(node, "price", "origin_price");
                BigDecimal finalPrice = toYuan(node, "pay_price", "discount_price", "price");
                BigDecimal commissionAmount = toYuan(node, "commission", "estimated_commission");
                BigDecimal commissionRate = parseCommissionRate(node, "commission_rate", "cos_ratio");

                goodsList.add(CpsGoodsItem.builder()
                        .platformCode(getPlatformCode())
                        .vendorCode(getVendorCode())
                        .goodsId(goodsId)
                        .title(title)
                        .mainPic(cover)
                        .originalPrice(price)
                        .actualPrice(finalPrice != null ? finalPrice : price)
                        .commissionRate(commissionRate)
                        .commissionAmount(commissionAmount)
                        .itemLink(firstText(node, "/product_url", "/detail_url"))
                        .source(getVendorCode())
                        .build());
            }
        }
        long total = firstInt(data, goodsList.size(), "/total", "/total_count");
        return CpsGoodsSearchResult.builder()
                .list(goodsList)
                .total(total)
                .pageNo(page)
                .pageSize(size)
                .build();
    }

    private String resolveAppId(CpsVendorConfig config) {
        if (config == null) return null;
        if (StringUtils.hasText(config.getAppKey())) return config.getAppKey().trim();
        if (config.getExtraConfig() != null) {
            String val = config.getExtraConfig().get("appId");
            if (StringUtils.hasText(val)) return val.trim();
            val = config.getExtraConfig().get("app_id");
            if (StringUtils.hasText(val)) return val.trim();
        }
        return null;
    }

    private String resolveSecureKey(CpsVendorConfig config) {
        if (config == null) return null;
        if (StringUtils.hasText(config.getAppSecret())) return config.getAppSecret().trim();
        if (config.getExtraConfig() != null) {
            String val = config.getExtraConfig().get("secureKey");
            if (StringUtils.hasText(val)) return val.trim();
            val = config.getExtraConfig().get("secure_key");
            if (StringUtils.hasText(val)) return val.trim();
        }
        return null;
    }

    private int resolveTimeoutMs(CpsVendorConfig config) {
        if (config != null && config.getExtraConfig() != null) {
            String val = config.getExtraConfig().get("timeoutMs");
            if (StringUtils.hasText(val)) {
                try {
                    return Integer.parseInt(val.trim());
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return 5000;
    }

    private String resolveBaseUrl(CpsVendorConfig config) {
        if (config != null && StringUtils.hasText(config.getApiBaseUrl())) {
            return config.getApiBaseUrl().trim();
        }
        return DEFAULT_BASE_URL;
    }

    private BigDecimal toYuan(JsonNode item, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode node = item.path(fieldName);
            if (node.isMissingNode() || node.isNull()) {
                continue;
            }
            if (node.isNumber()) {
                long val = node.asLong();
                return BigDecimal.valueOf(val).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            }
            if (node.isTextual() && StringUtils.hasText(node.asText())) {
                try {
                    String str = node.asText().trim();
                    if (str.contains(".")) {
                        return new BigDecimal(str).setScale(2, RoundingMode.HALF_UP);
                    }
                    long val = Long.parseLong(str);
                    return BigDecimal.valueOf(val).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return null;
    }

    private BigDecimal parseCommissionRate(JsonNode item, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode node = item.path(fieldName);
            if (node.isMissingNode() || node.isNull()) {
                continue;
            }
            if (node.isNumber()) {
                double val = node.asDouble();
                if (val > 100) {
                    return BigDecimal.valueOf(val).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                }
                return BigDecimal.valueOf(val).setScale(2, RoundingMode.HALF_UP);
            }
            if (node.isTextual() && StringUtils.hasText(node.asText())) {
                try {
                    double val = Double.parseDouble(node.asText().trim());
                    if (val > 100) {
                        return BigDecimal.valueOf(val).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                    }
                    return BigDecimal.valueOf(val).setScale(2, RoundingMode.HALF_UP);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return null;
    }

    private long parseEpochSecond(Object timeObj, long fallback) {
        if (timeObj == null) {
            return fallback;
        }
        if (timeObj instanceof Number n) {
            long val = n.longValue();
            return val > 1_000_000_000_000L ? val / 1000 : val;
        }
        if (timeObj instanceof String s && StringUtils.hasText(s)) {
            try {
                if (s.matches("^\\d+$")) {
                    long val = Long.parseLong(s);
                    return val > 1_000_000_000_000L ? val / 1000 : val;
                }
                return java.time.LocalDateTime.parse(s, DATE_TIME_FORMATTER)
                        .atZone(SHANGHAI_ZONE)
                        .toEpochSecond();
            } catch (Exception ignored) {
            }
        }
        return fallback;
    }

    private String formatDateTime(JsonNode item, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode node = item.path(fieldName);
            if (node.isMissingNode() || node.isNull()) {
                continue;
            }
            if (node.isNumber()) {
                long val = node.asLong();
                Instant instant = val > 1_000_000_000_000L ? Instant.ofEpochMilli(val) : Instant.ofEpochSecond(val);
                return DATE_TIME_FORMATTER.format(instant.atZone(SHANGHAI_ZONE));
            }
            if (node.isTextual() && StringUtils.hasText(node.asText())) {
                String str = node.asText().trim();
                if (str.matches("^\\d+$")) {
                    long val = Long.parseLong(str);
                    Instant instant = val > 1_000_000_000_000L ? Instant.ofEpochMilli(val) : Instant.ofEpochSecond(val);
                    return DATE_TIME_FORMATTER.format(instant.atZone(SHANGHAI_ZONE));
                }
                return str;
            }
        }
        return null;
    }

    private String firstText(JsonNode node, String... jsonPointers) {
        for (String pointer : jsonPointers) {
            JsonNode target = pointer.startsWith("/") ? node.at(pointer) : node.path(pointer);
            if (!target.isMissingNode() && !target.isNull() && StringUtils.hasText(target.asText())) {
                return target.asText();
            }
        }
        return null;
    }

    private int firstInt(JsonNode node, int defaultValue, String... jsonPointers) {
        for (String pointer : jsonPointers) {
            JsonNode target = pointer.startsWith("/") ? node.at(pointer) : node.path(pointer);
            if (target.isNumber()) {
                return target.asInt();
            }
            if (target.isTextual() && StringUtils.hasText(target.asText())) {
                try {
                    return Integer.parseInt(target.asText().trim());
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return defaultValue;
    }

    private JsonNode firstArray(JsonNode node, String... fieldNames) {
        if (node == null) return null;
        for (String fieldName : fieldNames) {
            JsonNode target = node.path(fieldName);
            if (target.isArray()) {
                return target;
            }
        }
        return null;
    }

    private Boolean firstBoolean(JsonNode node, String... jsonPointers) {
        if (node == null) return null;
        for (String pointer : jsonPointers) {
            JsonNode target = pointer.startsWith("/") ? node.at(pointer) : node.path(pointer);
            if (target.isBoolean()) {
                return target.asBoolean();
            }
            if (target.isTextual() && StringUtils.hasText(target.asText())) {
                return Boolean.parseBoolean(target.asText().trim());
            }
        }
        return null;
    }

    private static final List<CpsThirdPartyActivity> OFFICIAL_CSJ_ACTIVITIES = List.of(
            CpsThirdPartyActivity.builder()
                    .sourceType(CpsVendorCodeEnum.CSJ.getCode())
                    .externalActivityId("csj:mat:1001")
                    .promotionActivityId("1001")
                    .activityName("抖音电商超值购")
                    .activityType("官方补贴")
                    .platformCode(CpsPlatformCodeEnum.DOUYIN.getCode())
                    .mainPic("https://img-haodanku-com.cdn.fudaiapp.com/haodanku/powerful_page/385mT1zdYYf_jgs7jdBDpYuxYXDh")
                    .shortDesc("抖音电商官方超值购频道，正品大牌万人团，平台官方大额补贴")
                    .rebateDesc("最高20%返利")
                    .billingType("CPS")
                    .promotionCount(15600)
                    .tagText("超值购")
                    .jumpType("url")
                    .jumpUrl("https://haohuo.jinritemai.com/views/activity/super_value")
                    .searchKeyword("超值购")
                    .supportsList(true)
                    .supportsPromotionLink(true)
                    .supportsOrders(true)
                    .supportsMiniProgram(false)
                    .supportsLocalLife(false)
                    .extraFields(buildCsjExtraFields("1001", "官方补贴", false))
                    .build(),
            CpsThirdPartyActivity.builder()
                    .sourceType(CpsVendorCodeEnum.CSJ.getCode())
                    .externalActivityId("csj:mat:1002")
                    .promotionActivityId("1002")
                    .activityName("抖音直播间爆款精选")
                    .activityType("直播带货")
                    .platformCode(CpsPlatformCodeEnum.DOUYIN.getCode())
                    .mainPic("https://img-haodanku-com.cdn.fudaiapp.com/haodanku/powerful_page/7wqk9IFqJDm_PXo6IyTW4Zyvsnjq")
                    .shortDesc("抖音热门头部主播带货直播间精选，全网低价好物爆款集合")
                    .rebateDesc("最高30%返利")
                    .billingType("CPS")
                    .promotionCount(13200)
                    .tagText("直播爆款")
                    .jumpType("url")
                    .jumpUrl("https://haohuo.jinritemai.com/views/activity/live_hot")
                    .searchKeyword("直播带货")
                    .supportsList(true)
                    .supportsPromotionLink(true)
                    .supportsOrders(true)
                    .supportsMiniProgram(false)
                    .supportsLocalLife(false)
                    .extraFields(buildCsjExtraFields("1002", "直播带货", false))
                    .build(),
            CpsThirdPartyActivity.builder()
                    .sourceType(CpsVendorCodeEnum.CSJ.getCode())
                    .externalActivityId("csj:mat:1003")
                    .promotionActivityId("1003")
                    .activityName("抖音商城限时秒杀")
                    .activityType("限时抢购")
                    .platformCode(CpsPlatformCodeEnum.DOUYIN.getCode())
                    .mainPic("https://img-haodanku-com.cdn.fudaiapp.com/haodanku/powerful_page/MN2STQUjxz0_UmbxkgaLdQyFMpxK")
                    .shortDesc("抖音商城限时秒杀专区，每日精选尖货直降，限时限量抢购")
                    .rebateDesc("最高15%返利")
                    .billingType("CPS")
                    .promotionCount(11800)
                    .tagText("限时秒杀")
                    .jumpType("url")
                    .jumpUrl("https://haohuo.jinritemai.com/views/activity/flash_sale")
                    .searchKeyword("限时秒杀")
                    .supportsList(true)
                    .supportsPromotionLink(true)
                    .supportsOrders(true)
                    .supportsMiniProgram(false)
                    .supportsLocalLife(false)
                    .extraFields(buildCsjExtraFields("1003", "限时抢购", false))
                    .build(),
            CpsThirdPartyActivity.builder()
                    .sourceType(CpsVendorCodeEnum.CSJ.getCode())
                    .externalActivityId("csj:mat:1004")
                    .promotionActivityId("1004")
                    .activityName("抖音电商超级红包大促")
                    .activityType("官方大促")
                    .platformCode(CpsPlatformCodeEnum.DOUYIN.getCode())
                    .mainPic("https://img-haodanku-com.cdn.fudaiapp.com/haodanku/powerful_page/uqSgCIuT1cZ_heUVw1FtbFvoDO4g")
                    .shortDesc("穿山甲抖音电商大促超级红包会场，天天领无门槛红包，可叠加多重立减")
                    .rebateDesc("最高25%返利")
                    .billingType("CPS+CPA")
                    .promotionCount(18900)
                    .tagText("超级红包")
                    .jumpType("url")
                    .jumpUrl("https://haohuo.jinritemai.com/views/activity/redpack")
                    .searchKeyword("超级红包")
                    .supportsList(true)
                    .supportsPromotionLink(true)
                    .supportsOrders(true)
                    .supportsMiniProgram(false)
                    .supportsLocalLife(false)
                    .extraFields(buildCsjExtraFields("1004", "官方大促", false))
                    .build(),
            CpsThirdPartyActivity.builder()
                    .sourceType(CpsVendorCodeEnum.CSJ.getCode())
                    .externalActivityId("csj:mat:1005")
                    .promotionActivityId("1005")
                    .activityName("抖音吃喝玩乐本地团购")
                    .activityType("本地生活")
                    .platformCode(CpsPlatformCodeEnum.DOUYIN.getCode())
                    .mainPic("https://img-haodanku-com.cdn.fudaiapp.com/haodanku/powerful_page/MItOh6F3bXy_szzXbmwZHacPU2iP")
                    .shortDesc("抖音本地生活吃喝玩乐特惠，精选餐饮堂食、休闲娱乐超值团购券")
                    .rebateDesc("最高12%返利")
                    .billingType("CPS")
                    .promotionCount(9200)
                    .tagText("本地生活")
                    .jumpType("url")
                    .jumpUrl("https://haohuo.jinritemai.com/views/activity/local_life")
                    .searchKeyword("抖音团购")
                    .supportsList(true)
                    .supportsPromotionLink(true)
                    .supportsOrders(true)
                    .supportsMiniProgram(false)
                    .supportsLocalLife(true)
                    .extraFields(buildCsjExtraFields("1005", "本地生活", true))
                    .build(),
            CpsThirdPartyActivity.builder()
                    .sourceType(CpsVendorCodeEnum.CSJ.getCode())
                    .externalActivityId("csj:mat:1006")
                    .promotionActivityId("1006")
                    .activityName("抖音精选热销爆品榜")
                    .activityType("热销榜单")
                    .platformCode(CpsPlatformCodeEnum.DOUYIN.getCode())
                    .mainPic("https://img-haodanku-com.cdn.fudaiapp.com/haodanku/powerful_page/CNO5Xfwaxvd_8K5YO3FXOsotr3L5")
                    .shortDesc("抖音电商实时热销榜、好评榜、回购榜权威汇总，高转化率推手优选")
                    .rebateDesc("最高18%返利")
                    .billingType("CPS")
                    .promotionCount(10500)
                    .tagText("热销榜")
                    .jumpType("url")
                    .jumpUrl("https://haohuo.jinritemai.com/views/activity/rank_list")
                    .searchKeyword("抖音榜单")
                    .supportsList(true)
                    .supportsPromotionLink(true)
                    .supportsOrders(true)
                    .supportsMiniProgram(false)
                    .supportsLocalLife(false)
                    .extraFields(buildCsjExtraFields("1006", "热销榜单", false))
                    .build()
    );

    @Override
    public CpsThirdPartyPage<CpsThirdPartyActivity> fetchActivities(CpsThirdPartyActivityRequest request,
                                                                    CpsVendorConfig config) {
        int pageNo = request != null && request.getPageNo() != null && request.getPageNo() > 0 ? request.getPageNo() : 1;
        int pageSize = request != null && request.getPageSize() != null && request.getPageSize() > 0 ? request.getPageSize() : 20;
        String keyword = request != null ? (StringUtils.hasText(request.getKeyword()) ? request.getKeyword() : request.getCategoryName()) : null;

        List<CpsThirdPartyActivity> filtered = new ArrayList<>();
        for (CpsThirdPartyActivity activity : OFFICIAL_CSJ_ACTIVITIES) {
            if (StringUtils.hasText(keyword)) {
                String kw = keyword.trim();
                boolean match = activity.getActivityName().contains(kw)
                        || (activity.getActivityType() != null && activity.getActivityType().contains(kw))
                        || (activity.getTagText() != null && activity.getTagText().contains(kw))
                        || (activity.getSearchKeyword() != null && activity.getSearchKeyword().contains(kw));
                if (!match) {
                    continue;
                }
            }
            filtered.add(activity);
        }

        if (config != null && StringUtils.hasText(config.getAppKey()) && StringUtils.hasText(config.getAppSecret())) {
            try {
                CpsGoodsSearchRequest searchReq = new CpsGoodsSearchRequest();
                searchReq.setKeyword(StringUtils.hasText(keyword) ? keyword : "热门");
                searchReq.setPageNo(pageNo);
                searchReq.setPageSize(Math.min(pageSize, 10));
                CpsGoodsSearchResult searchResult = searchGoods(searchReq, config);
                if (searchResult != null && searchResult.getList() != null) {
                    for (CpsGoodsItem item : searchResult.getList()) {
                        if (item.getGoodsId() != null && !item.getGoodsId().isEmpty()) {
                            filtered.add(mapCsjProductToActivity(item));
                        }
                    }
                }
            } catch (Exception e) {
                log.debug("[穿山甲CSJ客户端] 拉取动态商品活动跳过: {}", e.getMessage());
            }
        }

        int total = filtered.size();
        int fromIndex = Math.min((pageNo - 1) * pageSize, total);
        int toIndex = Math.min(fromIndex + pageSize, total);
        List<CpsThirdPartyActivity> pageList = fromIndex < toIndex ? filtered.subList(fromIndex, toIndex) : Collections.emptyList();

        return CpsThirdPartyPage.<CpsThirdPartyActivity>builder()
                .category(CpsThirdPartyApiCategory.ACTIVITY_PULL)
                .list(pageList)
                .total((long) total)
                .pageNo(pageNo)
                .pageSize(pageSize)
                .nextPageId(toIndex < total ? String.valueOf(pageNo + 1) : null)
                .build();
    }

    private static Map<String, Object> buildCsjExtraFields(String materialId, String category, boolean supportsLocalLife) {
        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("row_id", "csj:mat:" + materialId);
        extra.put("material_id", materialId);
        extra.put("activity_id", materialId);
        extra.put("platform", CpsPlatformCodeEnum.DOUYIN.getCode());
        extra.put("category", category);
        extra.put("supportsList", true);
        extra.put("supportsPromotionLink", true);
        extra.put("supportsOrders", true);
        extra.put("supportsMiniProgram", false);
        extra.put("supportsLocalLife", supportsLocalLife);
        return extra;
    }

    private CpsThirdPartyActivity mapCsjProductToActivity(CpsGoodsItem item) {
        String goodsId = item.getGoodsId();
        String rebateDesc = item.getCommissionRate() != null
                ? item.getCommissionRate().multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + "%"
                : "预估返利";
        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("row_id", "csj:item:" + goodsId);
        extra.put("product_id", goodsId);
        extra.put("platform", CpsPlatformCodeEnum.DOUYIN.getCode());
        extra.put("supportsList", true);
        extra.put("supportsPromotionLink", true);
        extra.put("supportsOrders", true);
        extra.put("supportsMiniProgram", false);
        extra.put("supportsLocalLife", false);

        return CpsThirdPartyActivity.builder()
                .sourceType(CpsVendorCodeEnum.CSJ.getCode())
                .externalActivityId("csj:item:" + goodsId)
                .promotionActivityId("item:" + goodsId)
                .activityName(item.getTitle() != null ? item.getTitle() : "抖音穿山甲精选爆品")
                .activityType(item.getCategoryName() != null ? item.getCategoryName() : "精选好物")
                .platformCode(CpsPlatformCodeEnum.DOUYIN.getCode())
                .mainPic(item.getMainPic())
                .shortDesc(item.getTitle())
                .rebateDesc(rebateDesc)
                .billingType("CPS")
                .promotionCount(item.getMonthSales() != null ? item.getMonthSales().intValue() : 200)
                .tagText("爆款")
                .jumpType("url")
                .jumpUrl("")
                .searchKeyword(item.getTitle())
                .supportsList(true)
                .supportsPromotionLink(true)
                .supportsOrders(true)
                .supportsMiniProgram(false)
                .supportsLocalLife(false)
                .extraFields(extra)
                .build();
    }
}
