package com.qiji.cps.module.cps.client.common;

import com.qiji.cps.module.cps.client.CpsApiVendorClient;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.dto.*;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.net.URLEncoder;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * API 供应商客户端抽象基类
 *
 * <p>提供所有供应商客户端的公共基础设施：
 * <ul>
 *   <li>ObjectMapper JSON 解析</li>
 *   <li>模板方法模式：统一执行流程 + 子类定制差异</li>
 *   <li>公共工具方法：空结果构建、安全数值解析</li>
 * </ul>
 * </p>
 *
 * @author CPS System
 */
@Slf4j
public abstract class AbstractApiVendorClient implements CpsApiVendorClient {

    protected final ObjectMapper objectMapper;

    protected AbstractApiVendorClient() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    // ==================== 模板方法（商品搜索） ====================

    /** 子类实现：获取商品搜索 API 路径 */
    protected abstract String getSearchApiPath();

    /** 子类实现：构建商品搜索参数 */
    protected abstract Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config);

    /** 子类实现：解析商品搜索响应 */
    protected abstract CpsGoodsSearchResult parseSearchResponse(JsonNode responseRoot, CpsGoodsSearchRequest request);

    // ==================== 模板方法（推广转链） ====================

    /** 子类实现：获取推广转链 API 路径 */
    protected abstract String getPromotionLinkApiPath();

    /** 子类实现：构建推广转链参数 */
    protected abstract Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config);

    /** 子类实现：解析推广转链响应 */
    protected abstract CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode responseRoot);

    // ==================== 模板方法（订单查询） ====================

    /** 子类实现：获取订单查询 API 路径 */
    protected abstract String getOrderQueryApiPath();

    /** 子类实现：构建订单查询参数 */
    protected abstract Map<String, Object> buildOrderQueryParams(CpsOrderQueryRequest request, CpsVendorConfig config);

    /** 子类实现：解析订单查询响应 */
    protected abstract List<CpsOrderDTO> parseOrderQueryResponse(JsonNode responseRoot);

    // ==================== 模板方法（连接测试） ====================

    /** 子类实现：获取连接测试 API 路径 */
    protected abstract String getTestConnectionApiPath();

    /** 子类实现：构建连接测试参数 */
    protected abstract Map<String, Object> buildTestConnectionParams();

    /**
     * 构建可读取当前供应商配置的连接测试参数。
     *
     * <p>默认保持旧实现，只有测试接口依赖推广位等配置时才需要覆盖。</p>
     */
    protected Map<String, Object> buildTestConnectionParams(CpsVendorConfig config) {
        return buildTestConnectionParams();
    }

    // ==================== HTTP 执行（由子类实现） ====================

    /**
     * 执行 HTTP 请求并返回 JSON 响应
     *
     * @param path   API 路径
     * @param params 请求参数
     * @param config 供应商配置
     * @return JSON 响应根节点
     */
    protected abstract JsonNode executeRequest(String path, Map<String, Object> params, CpsVendorConfig config);

    /**
     * 判断 API 响应是否成功
     *
     * @param root JSON 响应根节点
     * @return true-成功，false-失败
     */
    protected abstract boolean isSuccessResponse(JsonNode root);

    // ==================== 统一执行流程 ====================

    @Override
    public CpsGoodsSearchResult searchGoods(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        try {
            String path = getSearchApiPath();
            Map<String, Object> params = buildSearchParams(request, config);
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
    public CpsPromotionLinkResult generatePromotionLink(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        try {
            String path = getPromotionLinkApiPath();
            Map<String, Object> params = buildPromotionLinkParams(request, config);
            JsonNode response = executeRequest(path, params, config);
            if (response == null || !isSuccessResponse(response)) {
                return rejectPromotionLink(request, response);
            }
            return parsePromotionLinkResponse(response);
        } catch (CpsVendorException e) {
            throw e;
        } catch (Exception e) {
            log.error("[{}:{}] 转链异常: goodsId={}, type={}",
                    getVendorCode(), getPlatformCode(), request.getGoodsId(),
                    e.getClass().getSimpleName());
            return null;
        }
    }

    protected CpsPromotionLinkResult rejectPromotionLink(CpsPromotionLinkRequest request, JsonNode response) {
        String upstreamCode = response == null ? null : textOrNull(response.path("code"));
        String upstreamMessage = response == null ? null
                : sanitizeUpstreamMessage(firstNonBlankText(response.path("msg"), response.path("message")));
        log.warn("[{}:{}] 转链失败: goodsId={}, upstreamStatus=REJECTED, upstreamCode={}",
                getVendorCode(), getPlatformCode(), request.getGoodsId(), upstreamCode);
        if (request.isPropagateVendorError()) {
            throw CpsVendorException.upstreamRejected(getVendorCode(), getPlatformCode(),
                    com.qiji.cps.module.cps.client.CpsVendorCapability.PROMOTION_LINK,
                    upstreamCode, upstreamMessage);
        }
        return null;
    }

    private String firstNonBlankText(JsonNode... nodes) {
        for (JsonNode node : nodes) {
            String value = textOrNull(node);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private String textOrNull(JsonNode node) {
        return node == null || node.isMissingNode() || node.isNull() ? null : node.asText(null);
    }

    private String sanitizeUpstreamMessage(String message) {
        if (message == null) {
            return null;
        }
        String sanitized = message.replaceAll("[\\p{Cntrl}&&[^\\r\\n\\t]]", " ")
                .replaceAll("[\\r\\n\\t]+", " ").trim();
        return sanitized.length() <= 500 ? sanitized : sanitized.substring(0, 500);
    }

    @Override
    public List<CpsOrderDTO> queryOrders(CpsOrderQueryRequest request, CpsVendorConfig config) {
        try {
            return parseOrderQueryResponse(requireSuccessfulOrderResponse(request, config));
        } catch (CpsVendorException e) {
            throw e;
        } catch (Exception e) {
            log.error("[{}:{}] 查询订单异常: type={}", getVendorCode(), getPlatformCode(),
                    e.getClass().getSimpleName());
            throw new CpsVendorException(orderFailureMessage("query failed"), e);
        }
    }

    @Override
    public CpsOrderPageResult queryOrderPage(CpsOrderQueryRequest request, CpsVendorConfig config) {
        try {
            JsonNode response = requireSuccessfulOrderResponse(request, config);
            List<CpsOrderDTO> orders = parseOrderQueryResponse(response);
            return resolveOrderPageResult(response, request, orders);
        } catch (CpsVendorException e) {
            throw e;
        } catch (Exception e) {
            log.error("[{}:{}] 查询订单分页异常: type={}", getVendorCode(), getPlatformCode(),
                    e.getClass().getSimpleName());
            throw new CpsVendorException(orderFailureMessage("page query failed"), e);
        }
    }

    protected CpsOrderPageResult resolveOrderPageResult(JsonNode response, CpsOrderQueryRequest request,
                                                        List<CpsOrderDTO> orders) {
        String nextCursor = firstText(response,
                "/data/positionIndex", "/data/position_index", "/data/nextCursor", "/data/next_cursor",
                "/positionIndex", "/position_index", "/nextCursor", "/next_cursor", "/data/min_id", "/min_id");
        Boolean hasMore = firstBoolean(response,
                "/data/hasMore", "/data/has_more", "/data/hasNext", "/data/has_next",
                "/hasMore", "/has_more", "/hasNext", "/has_next");
        if (nextCursor != null && !nextCursor.isBlank()) {
            return CpsOrderPageResult.cursor(orders, nextCursor, hasMore == null || hasMore);
        }

        int pageNo = request.getPageNo() == null ? 1 : request.getPageNo();
        if (hasMore != null) {
            return CpsOrderPageResult.page(orders, hasMore ? pageNo + 1 : null, hasMore);
        }

        Long total = firstLong(response, "/data/total", "/total", "/data/totalCount", "/data/total_count");
        if (total != null) {
            int pageSize = request.getPageSize() == null ? 50 : request.getPageSize();
            boolean more = (long) pageNo * pageSize < total;
            return CpsOrderPageResult.page(orders, more ? pageNo + 1 : null, more);
        }
        if (orders.isEmpty()) {
            return CpsOrderPageResult.page(orders, null, false);
        }
        throw new CpsVendorException(orderFailureMessage("response lacks pagination metadata"));
    }

    private JsonNode requireSuccessfulOrderResponse(CpsOrderQueryRequest request, CpsVendorConfig config) {
        String path = getOrderQueryApiPath();
        Map<String, Object> params = buildOrderQueryParams(request, config);
        JsonNode response = executeRequest(path, params, config);
        if (response == null || !isSuccessResponse(response)) {
            log.warn("[{}:{}] 查询订单失败，上游返回非成功状态",
                    getVendorCode(), getPlatformCode());
            throw createOrderQueryRejection(response, config);
        }
        return response;
    }

    /** Vendor-specific error envelopes can expose a safe business code without returning raw payloads. */
    protected CpsVendorException createOrderQueryRejection(JsonNode response, CpsVendorConfig config) {
        return new CpsVendorException(orderFailureMessage("upstream rejected request"));
    }

    private String orderFailureMessage(String reason) {
        return "CPS vendor order query failed [" + getVendorCode() + ":" + getPlatformCode() + "]: " + reason;
    }

    private String firstText(JsonNode root, String... pointers) {
        for (String pointer : pointers) {
            JsonNode node = root.at(pointer);
            if (!node.isMissingNode() && !node.isNull() && !node.asText().isBlank()) {
                return node.asText();
            }
        }
        return null;
    }

    private Boolean firstBoolean(JsonNode root, String... pointers) {
        for (String pointer : pointers) {
            JsonNode node = root.at(pointer);
            if (node.isBoolean()) {
                return node.asBoolean();
            }
            if (node.isTextual() && ("true".equalsIgnoreCase(node.asText()) || "false".equalsIgnoreCase(node.asText()))) {
                return Boolean.valueOf(node.asText());
            }
        }
        return null;
    }

    private Long firstLong(JsonNode root, String... pointers) {
        for (String pointer : pointers) {
            JsonNode node = root.at(pointer);
            if (node.canConvertToLong()) {
                return node.asLong();
            }
        }
        return null;
    }

    @Override
    public boolean testConnection(CpsVendorConfig config) {
        try {
            String path = getTestConnectionApiPath();
            Map<String, Object> params = buildTestConnectionParams(config);
            JsonNode response = executeRequest(path, params, config);
            return response != null && isSuccessResponse(response);
        } catch (Exception e) {
            log.warn("[{}:{}] 连接测试失败: type={}", getVendorCode(), getPlatformCode(),
                    e.getClass().getSimpleName());
            return false;
        }
    }

    // ==================== 公共工具方法 ====================

    /**
     * 构建空搜索结果
     */
    protected CpsGoodsSearchResult buildEmptyResult(CpsGoodsSearchRequest request) {
        return CpsGoodsSearchResult.builder()
                .list(Collections.emptyList())
                .total(0L)
                .pageNo(request.getPageNo())
                .pageSize(request.getPageSize())
                .build();
    }

    /**
     * 构建带上游失败原因说明的空搜索结果
     */
    protected CpsGoodsSearchResult buildEmptyResult(CpsGoodsSearchRequest request, String fallbackReason) {
        CpsGoodsSearchResult result = buildEmptyResult(request);
        result.setFallbackReason(fallbackReason);
        return result;
    }

    /**
     * 从上游非成功响应中提取已脱敏的失败原因，供日志与管理端空态展示使用。
     */
    protected String extractSearchFailureReason(JsonNode response) {
        if (response == null || response.isMissingNode() || response.isNull()) {
            return "上游接口无响应或调用失败";
        }
        String code = firstNonBlankText(
                response.path("code"),
                response.path("err_no"),
                response.path("error_code"),
                response.at("/error_response/code"),
                response.at("/error_response/sub_code"));
        String message = firstNonBlankText(
                response.path("msg"),
                response.path("message"),
                response.path("desc"),
                response.path("zhDesc"),
                response.path("zh_desc"),
                response.at("/error_response/zh_desc"),
                response.at("/error_response/sub_msg"),
                response.at("/error_response/msg"));
        String subMessage = firstNonBlankText(
                response.path("sub_msg"),
                response.path("subMsg"),
                response.at("/error_response/sub_msg"));
        return formatUpstreamFailureReason(code, combineFailureMessages(message, subMessage));
    }

    private String combineFailureMessages(String message, String subMessage) {
        if (message == null || message.isBlank()) {
            return subMessage;
        }
        if (subMessage == null || subMessage.isBlank()) {
            return message;
        }
        String trimmedMessage = message.trim();
        String trimmedSub = subMessage.trim();
        if (trimmedMessage.contains(trimmedSub)) {
            return trimmedMessage;
        }
        return trimmedMessage + "：" + trimmedSub;
    }

    protected final String formatUpstreamFailureReason(String code, String message) {
        String sanitizedMsg = sanitizeUpstreamFailureMessage(message);
        if (code != null && !code.isBlank() && sanitizedMsg != null && !sanitizedMsg.isBlank()) {
            return "[" + code + "] " + sanitizedMsg;
        }
        if (sanitizedMsg != null && !sanitizedMsg.isBlank()) {
            return sanitizedMsg;
        }
        if (code != null && !code.isBlank()) {
            return "上游返回错误码: " + code;
        }
        return "上游接口返回非成功状态";
    }

    private String sanitizeUpstreamFailureMessage(String message) {
        String sanitized = sanitizeUpstreamMessage(message);
        if (sanitized == null) {
            return null;
        }
        sanitized = sanitized
                .replaceAll("(?i)(authkey|access[_-]?token|token|app[_-]?secret|secret|password|apikey|api[_-]?key|authorization)"
                        + "([\"'\\s:=]+)[^,\"'\\s}&]+", "$1$2***")
                .replaceAll("(?<!\\d)1[3-9]\\d{9}(?!\\d)", "***")
                .trim();
        return sanitized.length() <= 200 ? sanitized : sanitized.substring(0, 200);
    }

    /**
     * 安全解析 JsonNode 字段为 BigDecimal
     */
    protected BigDecimal parseDecimal(JsonNode node, String fieldName) {
        JsonNode field = node.path(fieldName);
        if (field.isNull() || field.isMissingNode()) {
            return null;
        }
        try {
            return new BigDecimal(field.asText());
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 安全解析字符串为 BigDecimal
     */
    protected BigDecimal parseSafeDecimal(String str) {
        try {
            return new BigDecimal(str);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 构建带查询参数的 URL
     */
    protected String buildUrlWithParams(String baseUrl, Map<String, Object> params) {
        StringBuilder queryStr = new StringBuilder();
        params.forEach((k, v) -> {
            if (v != null) {
                if (queryStr.length() > 0) {
                    queryStr.append("&");
                }
                queryStr.append(encodeQueryParam(k)).append("=").append(encodeQueryParam(v));
            }
        });
        return baseUrl + "?" + queryStr;
    }

    private String encodeQueryParam(Object value) {
        return URLEncoder.encode(String.valueOf(value), StandardCharsets.UTF_8);
    }

}
