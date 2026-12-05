package com.qiji.cps.module.cps.client.zhetaoke;

import com.fasterxml.jackson.databind.JsonNode;
import com.qiji.cps.module.cps.client.CpsVendorCapability;
import com.qiji.cps.module.cps.client.CpsVendorConfigField;
import com.qiji.cps.module.cps.client.CpsVendorConfigSchema;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.common.AbstractAggregatorVendorClient;
import com.qiji.cps.module.cps.client.dto.CpsOrderDTO;
import com.qiji.cps.module.cps.client.dto.CpsOrderPageResult;
import com.qiji.cps.module.cps.client.dto.CpsOrderQueryRequest;
import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import com.qiji.cps.module.cps.enums.CpsVendorCodeEnum;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 折淘客 / 折京客开放平台聚合供应商客户端抽象基类
 *
 * <p>封装折淘客（https://www.zhetaoke.com/one/api3.aspx）与折京客
 * （https://j.zhetaoke.com/user/extend/extend_lingquan_default.aspx）通用能力：
 * <ul>
 *   <li>多集群端口路由（:10001 工具商核心、:10003 淘宝全网搜索、:20000 折京客京东库）及 extraConfig 覆写</li>
 *   <li>统一 appkey 注入（无需 appSecret 签名）</li>
 *   <li>多形态响应成功校验（折淘客 status=200 与联盟透传 JSON）</li>
 *   <li>折淘客联盟统一订单接口（open_lianmeng_orderList.ashx）查询与分页解析</li>
 *   <li>上游错误码脱敏分类与连通性检测</li>
 * </ul>
 * </p>
 *
 * @author CPS System
 */
@Slf4j
public abstract class AbstractZtkVendorClient extends AbstractAggregatorVendorClient {

    public static final String DEFAULT_API_BASE_URL = "https://api.zhetaoke.com:10001";
    public static final String DEFAULT_SEARCH_API_BASE_URL = "https://api.zhetaoke.com:10003";
    public static final String DEFAULT_JD_ZJK_API_BASE_URL = "http://api.zhetaoke.com:20000";
    public static final String DEFAULT_ACTIVITY_API_BASE_URL = "https://api.zhetaoke.com:10001";
    public static final String LIANMENG_ORDER_PATH = "/api/open_lianmeng_orderList.ashx";

    protected static final ZoneId SHANGHAI_ZONE = ZoneId.of("Asia/Shanghai");
    protected static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    protected static final DateTimeFormatter SLASH_DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");

    @Override
    public String getVendorCode() {
        return CpsVendorCodeEnum.ZHETAOKE.getCode();
    }

    @Override
    public CpsVendorConfigSchema getConfigSchema() {
        return new CpsVendorConfigSchema(List.of(
                CpsVendorConfigField.required("appKey", true),
                CpsVendorConfigField.optional("apiBaseUrl", false),
                CpsVendorConfigField.optional("appSecret", true),
                CpsVendorConfigField.optional("authToken", true),
                CpsVendorConfigField.optional("defaultAdzoneId", false),
                CpsVendorConfigField.optional("timeoutMs", false),
                CpsVendorConfigField.optional("rateLimitPerMinute", false),
                CpsVendorConfigField.optional("retryMaxAttempts", false)
        ));
    }

    protected String getDefaultApiBaseUrl() {
        return DEFAULT_API_BASE_URL;
    }

    /**
     * 子类可按路径指定官方集群地址（仅在用户配置为折淘客官方域名或未配置时生效，不覆盖本地/代理地址）。
     */
    protected String resolveClusterBaseUrlForPath(String path, CpsVendorConfig config) {
        return null;
    }

    @Override
    protected String resolveApiBaseUrl(CpsVendorConfig config) {
        String configured = config == null ? null : trimTrailingSlash(config.getApiBaseUrl());
        if (!hasText(configured)) {
            return getDefaultApiBaseUrl();
        }
        return configured;
    }

    @Override
    protected String resolveApiBaseUrl(String path, CpsVendorConfig config) {
        String override = resolvePathSpecificExtraBaseUrl(path, config);
        if (hasText(override)) {
            return trimTrailingSlash(override);
        }
        String configured = config == null ? null : trimTrailingSlash(config.getApiBaseUrl());
        if (!hasText(configured)) {
            String clusterUrl = resolveClusterBaseUrlForPath(path, config);
            return hasText(clusterUrl) ? trimTrailingSlash(clusterUrl) : getDefaultApiBaseUrl();
        }
        if (isOfficialZhetaokeHost(configured)) {
            String clusterUrl = resolveClusterBaseUrlForPath(path, config);
            if (hasText(clusterUrl)) {
                return trimTrailingSlash(clusterUrl);
            }
        }
        return configured;
    }

    protected String resolvePathSpecificExtraBaseUrl(String path, CpsVendorConfig config) {
        if (config == null || !hasText(path)) {
            return null;
        }
        String lower = path.toLowerCase(Locale.ROOT);
        if (lower.contains("api_quanwang") || lower.contains("api_all")) {
            String searchOverride = firstNonBlank(getExtraConfig(config, "searchApiBaseUrl"),
                    getExtraConfig(config, "search_api_base_url"));
            if (hasText(searchOverride)) {
                return searchOverride;
            }
        }
        if (lower.contains("order") || lower.contains("dingdan")) {
            String orderOverride = firstNonBlank(getExtraConfig(config, "orderApiBaseUrl"),
                    getExtraConfig(config, "order_api_base_url"));
            if (hasText(orderOverride)) {
                return orderOverride;
            }
        }
        if (lower.contains("zhuanlian") || lower.contains("promotion") || lower.contains("generatelink")) {
            String linkOverride = firstNonBlank(getExtraConfig(config, "linkApiBaseUrl"),
                    getExtraConfig(config, "link_api_base_url"));
            if (hasText(linkOverride)) {
                return linkOverride;
            }
        }
        if (lower.contains("api_activity") || lower.contains("api_xianbao")) {
            String actOverride = firstNonBlank(getExtraConfig(config, "activityApiBaseUrl"),
                    getExtraConfig(config, "activity_api_base_url"));
            if (hasText(actOverride)) {
                return actOverride;
            }
        }
        return null;
    }

    protected boolean isOfficialZhetaokeHost(String url) {
        if (!hasText(url)) {
            return false;
        }
        try {
            String host = URI.create(url).getHost();
            if (!hasText(host)) {
                return false;
            }
            String lower = host.toLowerCase(Locale.ROOT);
            return lower.equals("zhetaoke.com") || lower.endsWith(".zhetaoke.com")
                    || lower.equals("zhetaoke.cn") || lower.endsWith(".zhetaoke.cn");
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    protected Map<String, String> computeSignContext(Map<String, Object> params, CpsVendorConfig config) {
        return Collections.emptyMap();
    }

    @Override
    protected void injectSignParams(Map<String, Object> params, CpsVendorConfig config,
                                    Map<String, String> signContext) {
        if (config != null && hasText(config.getAppKey()) && !params.containsKey("appkey")) {
            params.put("appkey", config.getAppKey().trim());
        }
    }

    /**
     * 折淘客/折京客接口同时包含标准 status=200 包裹响应与联盟开放平台透传响应，统一判定成功态。
     */
    @Override
    protected boolean isSuccessResponse(JsonNode root) {
        if (root == null || root.isMissingNode() || root.isNull()) {
            return false;
        }
        if (root.has("error_response") && !root.path("error_response").isNull()) {
            return false;
        }
        if (root.has("status") && !root.path("status").isNull()) {
            Integer status = parseIntNode(root.path("status"));
            if (status != null) {
                return status == 200 || status == 0;
            }
        }
        if (root.has("returnCode") && !root.path("returnCode").isNull()) {
            String returnCode = root.path("returnCode").asText("");
            return "0".equals(returnCode) || "200".equals(returnCode);
        }
        if (root.has("code") && !root.path("code").isNull()) {
            Integer code = parseIntNode(root.path("code"));
            if (code != null) {
                return code == 200 || code == 0;
            }
        }
        if (root.has("err_no") && !root.path("err_no").isNull()) {
            Integer errNo = parseIntNode(root.path("err_no"));
            if (errNo != null) {
                return errNo == 0;
            }
        }
        // 淘宝/京东/拼多多直透 wrapper：含 *_response 且不含 error_response
        var fieldNames = root.fieldNames();
        while (fieldNames.hasNext()) {
            String field = fieldNames.next();
            if (field.endsWith("_response") || field.endsWith("_responce")) {
                JsonNode inner = root.path(field);
                if (inner.has("code") && !inner.path("code").isNull()) {
                    Integer innerCode = parseIntNode(inner.path("code"));
                    return innerCode != null && (innerCode == 200 || innerCode == 0);
                }
                if (inner.has("queryResult")) {
                    JsonNode qr = parseEmbeddedJson(inner.path("queryResult"));
                    if (qr != null && qr.has("code")) {
                        Integer qrCode = parseIntNode(qr.path("code"));
                        return qrCode != null && (qrCode == 200 || qrCode == 0);
                    }
                }
                if (inner.has("getResult")) {
                    JsonNode gr = parseEmbeddedJson(inner.path("getResult"));
                    if (gr != null && gr.has("code")) {
                        Integer grCode = parseIntNode(gr.path("code"));
                        return grCode != null && (grCode == 200 || grCode == 0);
                    }
                }
                if (inner.has("result")) {
                    JsonNode res = parseEmbeddedJson(inner.path("result"));
                    if (res != null && res.has("code")) {
                        Integer resCode = parseIntNode(res.path("code"));
                        return resCode != null && (resCode == 200 || resCode == 0);
                    }
                }
                return true;
            }
        }
        return root.has("content") && root.path("content").isArray();
    }

    @Override
    protected String extractSearchFailureReason(JsonNode response) {
        if (response == null || response.isMissingNode() || response.isNull()) {
            return "上游接口无响应或调用失败";
        }
        String statusCode = firstText(response, "status", "code", "returnCode", "err_no");
        String message = firstText(response, "msg", "message", "returnMessage", "desc", "sub_msg");
        if (!hasText(message) && response.path("content").isTextual()) {
            message = response.path("content").asText();
        }
        if (!hasText(message) && response.has("error_response")) {
            JsonNode err = response.path("error_response");
            statusCode = firstNonBlank(firstText(err, "sub_code", "code", "error_code"), statusCode);
            message = firstText(err, "sub_msg", "error_msg", "msg", "zh_desc");
        }
        if (hasText(statusCode) || hasText(message)) {
            return formatUpstreamFailureReason(statusCode, message);
        }
        return super.extractSearchFailureReason(response);
    }

    @Override
    public boolean testConnection(CpsVendorConfig config) {
        try {
            String path = getTestConnectionApiPath();
            Map<String, Object> params = buildTestConnectionParams(config);
            JsonNode response = executeRequest(path, params, config);
            if (response == null) {
                return false;
            }
            if (isSuccessResponse(response)) {
                return true;
            }
            String recognizedCode = classifyFailureCode(response);
            log.warn("[{}:{}] 连接测试失败: path={}, reason={}",
                    getVendorCode(), getPlatformCode(), path,
                    recognizedCode != null ? recognizedCode : "UPSTREAM_ERROR");
            if (recognizedCode != null) {
                throw CpsVendorException.upstreamRejected(getVendorCode(), getPlatformCode(),
                        CpsVendorCapability.CONNECTION_TEST, recognizedCode,
                        fixedFailureMessage(recognizedCode));
            }
            return false;
        } catch (CpsVendorException e) {
            throw e;
        } catch (Exception e) {
            log.warn("[{}:{}] 连接测试异常: type={}", getVendorCode(), getPlatformCode(),
                    e.getClass().getSimpleName());
            return false;
        }
    }

    /**
     * 折淘客/折京客在“无符合条件数据 / 时间窗内无订单”时常见返回 status=301 且 content 为“无数据”等提示，
     * 属于合法空结果而非上游故障。
     */
    protected boolean isEmptyDataResponse(JsonNode response) {
        if (response == null || response.isMissingNode() || response.isNull()) {
            return false;
        }
        Integer status = parseIntNode(response.path("status"));
        if (status == null || status != 301) {
            return false;
        }
        String text = firstNonBlank(
                response.path("content").isTextual() ? response.path("content").asText() : null,
                firstText(response, "msg", "message"));
        if (!hasText(text)) {
            return true;
        }
        return text.contains("无数据") || text.contains("无符合条件") || text.contains("无新数据");
    }

    @Override
    protected CpsVendorException createOrderQueryRejection(JsonNode response, CpsVendorConfig config) {
        String recognizedCode = classifyFailureCode(response);
        if (recognizedCode != null) {
            return CpsVendorException.upstreamRejected(getVendorCode(), getPlatformCode(),
                    CpsVendorCapability.ORDER_QUERY, recognizedCode,
                    fixedFailureMessage(recognizedCode));
        }
        return super.createOrderQueryRejection(response, config);
    }

    protected String classifyFailureCode(JsonNode response) {
        if (response == null) {
            return null;
        }
        Integer status = parseIntNode(response.path("status"));
        Integer code = parseIntNode(response.path("code"));
        String msg = firstNonBlank(
                firstText(response, "msg", "message", "returnMessage", "sub_msg"),
                response.path("content").isTextual() ? response.path("content").asText() : null,
                firstText(response.path("error_response"), "sub_msg", "error_msg", "msg")
        );
        String lowerMsg = msg == null ? "" : msg.toLowerCase(Locale.ROOT);
        if (lowerMsg.contains("appkey") || (status != null && status == 4001)) {
            return "ZTK_APPKEY_INVALID";
        }
        if (lowerMsg.contains("sid") || lowerMsg.contains("授权") || lowerMsg.contains("session")) {
            return "ZTK_AUTH_EXPIRED";
        }
        if (lowerMsg.contains("unionid") || lowerMsg.contains("pid")) {
            return "ZTK_PID_OR_UNION_INVALID";
        }
        if (lowerMsg.contains("频率") || lowerMsg.contains("限流") || lowerMsg.contains("频繁")
                || (status != null && status == 429) || (code != null && code == 429)) {
            return "ZTK_RATE_LIMITED";
        }
        if (lowerMsg.contains("额度") || lowerMsg.contains("余额") || lowerMsg.contains("金币") || lowerMsg.contains("到期")) {
            return "ZTK_QUOTA_EXCEEDED";
        }
        if (lowerMsg.contains("无权限") || lowerMsg.contains("权限不足") || (status != null && status == 403)) {
            return "ZTK_NO_PERMISSION";
        }
        if (status != null && (status == 300 || status == 400 || status == 500)) {
            return "ZTK_UPSTREAM_REJECTED";
        }
        return null;
    }

    protected String fixedFailureMessage(String recognizedCode) {
        return switch (recognizedCode) {
            case "ZTK_APPKEY_INVALID" -> "折淘客 appkey 未配置或无效";
            case "ZTK_AUTH_EXPIRED" -> "折淘客对应联盟账号授权 SID 无效或已过期";
            case "ZTK_PID_OR_UNION_INVALID" -> "折淘客推广位 PID 或京东 unionId 未授权或配置异常";
            case "ZTK_RATE_LIMITED" -> "折淘客接口调用频率超限，请降低并发与频次";
            case "ZTK_QUOTA_EXCEEDED" -> "折淘客账号额度或套餐不足";
            case "ZTK_NO_PERMISSION" -> "折淘客当前账号无权调用该接口";
            case "ZTK_UPSTREAM_REJECTED" -> "折淘客上游接口拒绝请求，请检查参数与授权配置";
            default -> "折淘客接口调用失败";
        };
    }

    // ==================== 折淘客联盟统一订单（open_lianmeng_orderList.ashx）公共支持 ====================

    protected Map<String, Object> buildLianmengOrderParams(CpsOrderQueryRequest request, CpsVendorConfig config,
                                                           String sanPingtaiId) {
        Map<String, Object> params = new LinkedHashMap<>();
        int type = resolveLianmengQueryType(request);
        params.put("type", type);
        params.put("page", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("page_size", clamp(request.getPageSize(), 50, 1, 50));
        if (hasText(request.getStartTime())) {
            params.put("startTime", request.getStartTime().trim());
        }
        if (hasText(request.getEndTime())) {
            params.put("endTime", request.getEndTime().trim());
        }
        if (hasText(sanPingtaiId)) {
            params.put("san_pingtai_id", sanPingtaiId);
        }
        String sid = resolveSid(config);
        if (hasText(sid)) {
            params.put("sid", sid);
        }
        return params;
    }

    protected int resolveLianmengQueryType(CpsOrderQueryRequest request) {
        if (request == null || request.getQueryType() == null) {
            return 2;
        }
        return switch (request.getQueryType()) {
            case 1 -> 1; // 下单/支付时间
            default -> 2; // 更新时间
        };
    }

    protected CpsOrderPageResult executeLianmengOrderPage(CpsOrderQueryRequest request, CpsVendorConfig config,
                                                          String path, String sanPingtaiId, String platformCode) {
        Map<String, Object> params = buildLianmengOrderParams(request, config, sanPingtaiId);
        JsonNode response = executeRequest(path, params, config);
        if (isEmptyDataResponse(response)) {
            return CpsOrderPageResult.page(Collections.emptyList(), null, false);
        }
        if (response == null || !isSuccessResponse(response)) {
            throw createOrderQueryRejection(response, config);
        }
        List<CpsOrderDTO> orders = parseLianmengOrders(response, platformCode);
        return resolveZtkArrayOrderPageResult(response, request, orders, 50);
    }

    protected List<CpsOrderDTO> parseLianmengOrders(JsonNode responseRoot, String platformCode) {
        List<CpsOrderDTO> result = new ArrayList<>();
        JsonNode content = responseRoot == null ? null : responseRoot.path("content");
        if (content == null || !content.isArray()) {
            return result;
        }
        for (JsonNode node : content) {
            String orderId = firstText(node, "orderid", "order_id", "orderId");
            if (!hasText(orderId)) {
                continue;
            }
            BigDecimal payPrice = firstDecimal(node, "payprice", "pay_price", "actualCosPrice");
            BigDecimal commission = firstNonZeroDecimal(node, "jiesuan_profit", "profit", "commission");
            Integer platformStatus = parseLianmengOrderStatus(node);
            String payTime = normalizeDateTime(firstText(node, "paytime", "pay_time"));
            String settleTime = normalizeDateTime(firstText(node, "jiesuan_time", "settle_time"));
            String refundTime = normalizeDateTime(firstText(node, "refundtime", "refund_time"));
            String updateTime = firstNonBlank(
                    normalizeDateTime(firstText(node, "update_time", "updatetime")),
                    settleTime, refundTime, payTime);

            String externalId = firstText(node, "customer_id_ztk", "customer_id", "external_info", "subUnionId", "sid_ztk", "sid");
            Map<String, Object> extraFields = selectedFields(node,
                    "san_pingtai", "san_pingtai_id", "actId", "is_jiesuan", "status", "sid", "sid_ztk",
                    "customer_id", "customer_id_ztk", "type", "platform_ztk");

            CpsOrderDTO.CpsOrderDTOBuilder builder = CpsOrderDTO.builder()
                    .platformOrderId(orderId)
                    .parentOrderId(firstNonBlank(firstText(node, "parent_orderid", "parentOrderId"), orderId))
                    .platformCode(platformCode)
                    .vendorCode(getVendorCode())
                    .itemId(firstNonBlank(firstText(node, "actId", "goods_id", "item_id", "code"), orderId))
                    .itemTitle(firstText(node, "smstitle", "title", "goods_title", "item_title"))
                    .itemPic(normalizeUrl(firstText(node, "pic", "img", "pict_url")))
                    .itemPrice(payPrice)
                    .finalPrice(payPrice)
                    .commissionAmount(commission)
                    .quantity(firstNonNullInt(firstInt(node, "num", "quantity"), 1))
                    .platformStatus(platformStatus)
                    .orderTime(payTime)
                    .payTime(payTime)
                    .settleTime(settleTime)
                    .platformUpdateTime(updateTime)
                    .externalId(externalId)
                    .refundTag(platformStatus == -1 ? 1 : 0)
                    .extraFields(extraFields)
                    .rawPayload(node.toString());

            BigDecimal refundPrice = firstDecimal(node, "refundprice", "refund_price");
            if (refundPrice != null && refundPrice.compareTo(BigDecimal.ZERO) > 0) {
                builder.refundAmountCent(toCents(refundPrice));
                builder.refundUpdateTime(refundTime);
                builder.refundStatus("REFUNDED");
            }
            result.add(builder.build());
        }
        return result;
    }

    /**
     * 折淘客联盟订单状态归一化（0-下单/待定，1-已付款，2-已收货，3-已结算，-1-失效/退款）。
     */
    protected int parseLianmengOrderStatus(JsonNode node) {
        String refundTime = firstText(node, "refundtime", "refund_time");
        BigDecimal refundPrice = firstDecimal(node, "refundprice", "refund_price");
        if (hasText(refundTime) || (refundPrice != null && refundPrice.compareTo(BigDecimal.ZERO) > 0)) {
            return -1;
        }
        Integer rawStatus = firstInt(node, "status", "order_status");
        if (rawStatus != null) {
            if (rawStatus == 9 || rawStatus == -1 || rawStatus == 4) {
                return -1;
            }
            if (rawStatus == 8 || rawStatus == 3) {
                return 3;
            }
            if (rawStatus == 2) {
                return 2;
            }
        }
        Integer isJiesuan = firstInt(node, "is_jiesuan");
        if (isJiesuan != null && isJiesuan == 1) {
            return 3;
        }
        return 1;
    }

    protected CpsOrderPageResult resolveZtkArrayOrderPageResult(JsonNode response, CpsOrderQueryRequest request,
                                                                List<CpsOrderDTO> orders, int maxPageSize) {
        if (response == null) {
            return CpsOrderPageResult.page(orders, null, false);
        }
        String nextCursor = firstText(response, "position_index", "positionIndex", "next_cursor", "nextCursor");
        Boolean hasMore = firstBoolean(response, "has_next", "hasNext", "has_more", "hasMore");
        int pageNo = request == null || request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo());
        int pageSize = clamp(request == null ? null : request.getPageSize(), maxPageSize, 1, maxPageSize);

        if (hasText(nextCursor)) {
            boolean more = hasMore == null ? !orders.isEmpty() : hasMore;
            return CpsOrderPageResult.cursor(orders, more ? nextCursor : null, more);
        }
        if (hasMore != null) {
            return CpsOrderPageResult.page(orders, hasMore ? pageNo + 1 : null, hasMore);
        }
        Long total = firstLong(response, "total", "total_count", "totalCount", "total_results");
        if (total != null) {
            boolean more = (long) pageNo * pageSize < total;
            return CpsOrderPageResult.page(orders, more ? pageNo + 1 : null, more);
        }
        if (orders.isEmpty()) {
            return CpsOrderPageResult.page(orders, null, false);
        }
        // 折淘客联盟/美团数组接口仅返回 content 数组：按当前页条数是否达到 pageSize 判断是否继续翻页
        boolean more = orders.size() >= pageSize;
        return CpsOrderPageResult.page(orders, more ? pageNo + 1 : null, more);
    }

    // ==================== 公共配置、编码与解析工具 ====================

    protected String resolveSid(CpsVendorConfig config) {
        if (config == null) {
            return null;
        }
        return firstNonBlank(config.getAuthToken(), getExtraConfig(config, "sid"));
    }

    protected String getExtraConfig(CpsVendorConfig config, String key) {
        return config != null && config.getExtraConfig() != null ? config.getExtraConfig().get(key) : null;
    }

    protected String urlEncode(String value) {
        if (value == null) {
            return null;
        }
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    /**
     * 美团/饿了么 customer_id 仅允许数字且最大 11 位。
     */
    protected String sanitizeNumericCustomerId(String value, int maxLen) {
        if (!hasText(value)) {
            return null;
        }
        String digits = value.replaceAll("\\D+", "");
        if (digits.isEmpty()) {
            return null;
        }
        return digits.length() <= maxLen ? digits : digits.substring(digits.length() - maxLen);
    }

    protected JsonNode parseEmbeddedJson(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        if (node.isObject() || node.isArray()) {
            return node;
        }
        if (node.isTextual() && hasText(node.asText())) {
            try {
                return objectMapper.readTree(node.asText());
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }

    protected String trimTrailingSlash(String url) {
        if (!hasText(url)) {
            return null;
        }
        String trimmed = url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    protected boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    protected String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (hasText(value)) {
                return value.trim();
            }
        }
        return null;
    }

    protected String firstText(JsonNode node, String... fieldNames) {
        if (node == null || node.isMissingNode() || node.isNull() || fieldNames == null) {
            return null;
        }
        for (String fieldName : fieldNames) {
            JsonNode field = node.path(fieldName);
            if (!field.isMissingNode() && !field.isNull()) {
                String value = field.asText(null);
                if (hasText(value)) {
                    return value.trim();
                }
            }
        }
        return null;
    }

    protected BigDecimal firstDecimal(JsonNode node, String... fieldNames) {
        if (node == null || fieldNames == null) {
            return null;
        }
        for (String fieldName : fieldNames) {
            BigDecimal value = parseDecimal(node, fieldName);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    protected BigDecimal firstNonZeroDecimal(JsonNode node, String... fieldNames) {
        BigDecimal firstValue = null;
        if (node == null || fieldNames == null) {
            return null;
        }
        for (String fieldName : fieldNames) {
            BigDecimal value = parseDecimal(node, fieldName);
            if (value == null) {
                continue;
            }
            if (firstValue == null) {
                firstValue = value;
            }
            if (BigDecimal.ZERO.compareTo(value) != 0) {
                return value;
            }
        }
        return firstValue;
    }

    protected Integer parseIntNode(JsonNode field) {
        if (field == null || field.isMissingNode() || field.isNull()) {
            return null;
        }
        if (field.isInt() || field.isLong()) {
            return field.asInt();
        }
        String text = field.asText(null);
        if (hasText(text)) {
            try {
                return Integer.valueOf(text.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    protected Integer firstInt(JsonNode node, String... fieldNames) {
        if (node == null || fieldNames == null) {
            return null;
        }
        for (String fieldName : fieldNames) {
            Integer parsed = parseIntNode(node.path(fieldName));
            if (parsed != null) {
                return parsed;
            }
        }
        return null;
    }

    protected Integer firstNonNullInt(Integer value, int defaultValue) {
        return value != null ? value : defaultValue;
    }

    protected Long firstLong(JsonNode node, String... fieldNames) {
        if (node == null || fieldNames == null) {
            return null;
        }
        for (String fieldName : fieldNames) {
            JsonNode field = node.path(fieldName);
            if (!field.isMissingNode() && !field.isNull()) {
                if (field.canConvertToLong()) {
                    return field.asLong();
                }
                String text = field.asText(null);
                if (hasText(text)) {
                    try {
                        return Long.valueOf(text.trim());
                    } catch (NumberFormatException ignored) {
                        // continue
                    }
                }
            }
        }
        return null;
    }

    protected Boolean firstBoolean(JsonNode node, String... fieldNames) {
        if (node == null || fieldNames == null) {
            return null;
        }
        for (String fieldName : fieldNames) {
            JsonNode field = node.path(fieldName);
            if (field.isBoolean()) {
                return field.asBoolean();
            }
            if (field.isTextual()) {
                String text = field.asText().trim();
                if ("true".equalsIgnoreCase(text) || "false".equalsIgnoreCase(text)) {
                    return Boolean.valueOf(text);
                }
            }
        }
        return null;
    }

    protected String normalizeUrl(String url) {
        if (!hasText(url)) {
            return null;
        }
        String trimmed = url.trim();
        if (trimmed.startsWith("//")) {
            return "https:" + trimmed;
        }
        return trimmed;
    }

    protected String normalizeDateTime(String value) {
        if (!hasText(value) || "0".equals(value.trim())) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.matches("\\d{10,13}")) {
            long epoch = Long.parseLong(trimmed);
            if (trimmed.length() == 13) {
                epoch /= 1000L;
            }
            return LocalDateTime.ofInstant(Instant.ofEpochSecond(epoch), SHANGHAI_ZONE)
                    .format(DATE_TIME_FORMATTER);
        }
        if (trimmed.contains("/")) {
            try {
                return LocalDateTime.parse(trimmed, SLASH_DATE_TIME_FORMATTER).format(DATE_TIME_FORMATTER);
            } catch (Exception ignored) {
                return trimmed.replace('/', '-');
            }
        }
        return trimmed;
    }

    protected Long toUnixSeconds(String value) {
        if (!hasText(value)) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.matches("\\d{10,13}")) {
            long epoch = Long.parseLong(trimmed);
            return trimmed.length() == 13 ? epoch / 1000L : epoch;
        }
        String normalized = normalizeDateTime(trimmed);
        return LocalDateTime.parse(normalized, DATE_TIME_FORMATTER).atZone(SHANGHAI_ZONE).toEpochSecond();
    }

    protected Long toUnixMillis(String value) {
        if (!hasText(value)) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.matches("\\d{10,13}")) {
            long epoch = Long.parseLong(trimmed);
            return trimmed.length() == 13 ? epoch : epoch * 1000L;
        }
        String normalized = normalizeDateTime(trimmed);
        return LocalDateTime.parse(normalized, DATE_TIME_FORMATTER).atZone(SHANGHAI_ZONE).toInstant().toEpochMilli();
    }

    protected Long toCents(BigDecimal yuan) {
        if (yuan == null) {
            return null;
        }
        return yuan.movePointRight(2).longValue();
    }

    protected Map<String, Object> selectedFields(JsonNode node, String... fieldNames) {
        Map<String, Object> fields = new LinkedHashMap<>();
        if (node == null || fieldNames == null) {
            return fields;
        }
        for (String fieldName : fieldNames) {
            JsonNode field = node.path(fieldName);
            if (!field.isMissingNode() && !field.isNull()) {
                fields.put(fieldName, field.asText());
            }
        }
        return fields;
    }

    protected int clamp(Integer value, int defaultValue, int min, int max) {
        int resolved = value == null ? defaultValue : value;
        return Math.max(min, Math.min(max, resolved));
    }

    /**
     * 解析淘宝三段式 PID（mm_memberId_siteId_adzoneId）中的第二段 siteId 与第三段 adzoneId。
     */
    protected String[] splitTaobaoPid(String pid) {
        if (!hasText(pid)) {
            return null;
        }
        String[] parts = pid.trim().split("_");
        if (parts.length == 4 && "mm".equalsIgnoreCase(parts[0])) {
            return new String[]{parts[2], parts[3]};
        }
        return null;
    }

    protected Map<String, String> emptyMap() {
        return new HashMap<>();
    }

}
