package com.qiji.cps.module.cps.client.dingdanxia;

import cn.hutool.crypto.digest.DigestUtil;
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
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * 订单侠开放平台聚合供应商客户端抽象基类
 *
 * <p>封装订单侠（https://www.dingdanxia.com）通用鉴权、可选 signature 签名、
 * POST 表单请求、错误码识别及分页响应解析逻辑。</p>
 *
 * @author CPS System
 */
@Slf4j
public abstract class AbstractDdxVendorClient extends AbstractAggregatorVendorClient {

    public static final String DEFAULT_API_BASE_URL = "https://api.tbk.dingdanxia.com";
    private static final String HTTP_OFFICIAL_HOST = "http://api.tbk.dingdanxia.com";
    protected static final ZoneId SHANGHAI_ZONE = ZoneId.of("Asia/Shanghai");
    protected static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public String getVendorCode() {
        return CpsVendorCodeEnum.DINGDANXIA.getCode();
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
                CpsVendorConfigField.required("apiBaseUrl", false),
                CpsVendorConfigField.optional("appSecret", true),
                CpsVendorConfigField.optional("authToken", true),
                CpsVendorConfigField.optional("defaultAdzoneId", false),
                CpsVendorConfigField.optional("timeoutMs", false),
                CpsVendorConfigField.optional("rateLimitPerMinute", false),
                CpsVendorConfigField.optional("retryMaxAttempts", false)
        ));
    }

    @Override
    protected String resolveApiBaseUrl(CpsVendorConfig config) {
        String baseUrl = super.resolveApiBaseUrl(config);
        if (!hasText(baseUrl)) {
            return DEFAULT_API_BASE_URL;
        }
        String trimmed = baseUrl.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        if (trimmed.startsWith(HTTP_OFFICIAL_HOST)) {
            return "https://" + trimmed.substring("http://".length());
        }
        return trimmed;
    }

    /**
     * 订单侠可选 signature 签名：仅当配置了 appSecret（即订单侠后台签名 Token）时计算。
     *
     * <p>规则：将除 signature 外的所有非空参数（含 apikey）按参数名 ASCII 字典升序拼接为
     * {@code key1=val1&key2=val2&...&token=<appSecret>}，不做 URL 转义，再取小写 MD5。</p>
     */
    @Override
    protected Map<String, String> computeSignContext(Map<String, Object> params, CpsVendorConfig config) {
        if (config == null || !hasText(config.getAppSecret())) {
            return new HashMap<>();
        }
        TreeMap<String, Object> sorted = new TreeMap<>();
        if (hasText(config.getAppKey())) {
            sorted.put("apikey", config.getAppKey().trim());
        }
        if (params != null) {
            params.forEach((key, value) -> {
                if (key != null && !"signature".equals(key) && value != null) {
                    sorted.put(key, value);
                }
            });
        }
        StringBuilder builder = new StringBuilder();
        for (Map.Entry<String, Object> entry : sorted.entrySet()) {
            builder.append(entry.getKey()).append('=').append(entry.getValue()).append('&');
        }
        builder.append("token=").append(config.getAppSecret().trim());
        Map<String, String> context = new HashMap<>();
        context.put("signature", DigestUtil.md5Hex(builder.toString()));
        return context;
    }

    @Override
    protected void injectSignParams(Map<String, Object> params, CpsVendorConfig config,
                                    Map<String, String> signContext) {
        if (config != null && hasText(config.getAppKey())) {
            params.put("apikey", config.getAppKey().trim());
        }
        if (signContext != null && hasText(signContext.get("signature"))) {
            params.put("signature", signContext.get("signature"));
        }
    }

    /**
     * 订单侠接口统一通过表单 POST 提交，兼容所有仅支持 POST 以及同时支持 GET/POST 的接口。
     */
    @Override
    protected JsonNode executeRequest(String path, Map<String, Object> params, CpsVendorConfig config) {
        String fullUrl = resolveApiBaseUrl(path, config) + path;
        return executePostRequest(fullUrl, params, config);
    }

    @Override
    protected boolean isSuccessResponse(JsonNode root) {
        return root != null && root.path("code").asInt(-1) == 200;
    }

    @Override
    protected CpsOrderPageResult resolveOrderPageResult(JsonNode response, CpsOrderQueryRequest request,
                                                        List<CpsOrderDTO> orders) {
        if (response == null) {
            return CpsOrderPageResult.page(orders, null, false);
        }
        String nextCursor = firstText(response, "position_index", "positionIndex", "next_cursor", "nextCursor");
        if (!hasText(nextCursor)) {
            nextCursor = firstText(response.path("data"), "position_index", "positionIndex", "next_cursor", "nextCursor");
        }
        Boolean hasMore = firstBoolean(response, "has_next", "hasNext", "hasMore", "has_more");
        if (hasMore == null) {
            hasMore = firstBoolean(response.path("data"), "has_next", "hasNext", "hasMore", "has_more");
        }
        int pageNo = request == null || request.getPageNo() == null ? 1 : request.getPageNo();
        int pageSize = request == null || request.getPageSize() == null ? 20 : request.getPageSize();

        if (hasText(nextCursor)) {
            boolean more = hasMore == null ? !orders.isEmpty() : hasMore;
            return CpsOrderPageResult.cursor(orders, more ? nextCursor : null, more);
        }
        if (hasMore != null) {
            return CpsOrderPageResult.page(orders, hasMore ? pageNo + 1 : null, hasMore);
        }
        Long total = firstLong(response, "total_results", "total", "totalCount", "total_count");
        if (total == null) {
            total = firstLong(response.path("data"), "total_results", "total", "totalCount", "total_count");
        }
        if (total != null) {
            boolean more = (long) pageNo * pageSize < total;
            return CpsOrderPageResult.page(orders, more ? pageNo + 1 : null, more);
        }
        if (orders.isEmpty()) {
            return CpsOrderPageResult.page(orders, null, false);
        }
        return super.resolveOrderPageResult(response, request, orders);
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
            String recognizedCode = classifyConnectionFailureCode(response);
            int code = response.path("code").asInt(-1);
            log.warn("[{}:{}] 连接测试失败: path={}, code={}, reason={}",
                    getVendorCode(), getPlatformCode(), path, code,
                    recognizedCode != null ? recognizedCode : "UPSTREAM_ERROR");
            if (recognizedCode != null) {
                throw CpsVendorException.upstreamRejected(getVendorCode(), getPlatformCode(),
                        CpsVendorCapability.CONNECTION_TEST, recognizedCode,
                        fixedConnectionFailureMessage(recognizedCode));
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

    @Override
    protected CpsVendorException createOrderQueryRejection(JsonNode response, CpsVendorConfig config) {
        String recognizedCode = classifyConnectionFailureCode(response);
        if (recognizedCode != null) {
            return CpsVendorException.upstreamRejected(getVendorCode(), getPlatformCode(),
                    CpsVendorCapability.ORDER_QUERY, recognizedCode,
                    fixedConnectionFailureMessage(recognizedCode));
        }
        return super.createOrderQueryRejection(response, config);
    }

    protected String classifyConnectionFailureCode(JsonNode response) {
        if (response == null) {
            return null;
        }
        int code = response.path("code").asInt(-1);
        return switch (code) {
            case 4001, 4002 -> "DDX_APIKEY_INVALID";
            case 4004 -> "DDX_PLAN_EXPIRED";
            case 4005, 4009, 4010, 4011 -> "DDX_QUOTA_EXCEEDED";
            case 4006 -> "DDX_NO_PERMISSION";
            case 4008 -> "DDX_SIGNATURE_INVALID";
            case 4012 -> "DDX_IP_NOT_WHITELISTED";
            case 4013 -> "DDX_AUTH_EXPIRED";
            case 4014 -> "DDX_PID_INVALID";
            case 4017 -> "DDX_ACCOUNT_RESTRICTED";
            default -> null;
        };
    }

    protected String fixedConnectionFailureMessage(String recognizedCode) {
        return switch (recognizedCode) {
            case "DDX_APIKEY_INVALID" -> "订单侠 APIKEY 未配置或无效";
            case "DDX_SIGNATURE_INVALID" -> "订单侠 signature 签名校验失败";
            case "DDX_PLAN_EXPIRED" -> "订单侠服务套餐已到期，请续费";
            case "DDX_QUOTA_EXCEEDED" -> "订单侠接口调用额度或点卡已用完";
            case "DDX_NO_PERMISSION" -> "订单侠当前套餐无权调用该接口";
            case "DDX_IP_NOT_WHITELISTED" -> "当前服务器 IP 未加入订单侠白名单";
            case "DDX_AUTH_EXPIRED" -> "订单侠对应联盟账号授权已过期";
            case "DDX_PID_INVALID" -> "订单侠推广位 PID 配置异常";
            case "DDX_ACCOUNT_RESTRICTED" -> "订单侠账号状态异常，请求被拒绝";
            default -> "订单侠接口调用失败";
        };
    }

    // ==================== 公共解析辅助方法 ====================

    protected String getExtraConfig(CpsVendorConfig config, String key) {
        return config != null && config.getExtraConfig() != null ? config.getExtraConfig().get(key) : null;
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

    protected Integer firstInt(JsonNode node, String... fieldNames) {
        if (node == null || fieldNames == null) {
            return null;
        }
        for (String fieldName : fieldNames) {
            JsonNode field = node.path(fieldName);
            if (!field.isMissingNode() && !field.isNull()) {
                if (field.isInt() || field.isLong()) {
                    return field.asInt();
                }
                String text = field.asText(null);
                if (hasText(text)) {
                    try {
                        return Integer.valueOf(text.trim());
                    } catch (NumberFormatException ignored) {
                        // continue
                    }
                }
            }
        }
        return null;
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
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")
                && (trimmed.contains(".jd.com") || trimmed.contains(".taobao.com")
                || trimmed.contains(".tmall.com") || trimmed.contains(".yangkeduo.com")
                || trimmed.contains(".pinduoduo.com"))) {
            return "https://" + trimmed;
        }
        return trimmed;
    }

    protected String formatEpochTime(String value) {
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
        LocalDateTime dateTime = LocalDateTime.parse(trimmed, DATE_TIME_FORMATTER);
        return dateTime.atZone(SHANGHAI_ZONE).toEpochSecond();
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
        LocalDateTime dateTime = LocalDateTime.parse(trimmed, DATE_TIME_FORMATTER);
        return dateTime.atZone(SHANGHAI_ZONE).toInstant().toEpochMilli();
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

}
