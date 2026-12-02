package com.qiji.cps.module.cps.client.haodanku;

import com.qiji.cps.module.cps.client.common.AbstractAggregatorVendorClient;
import com.qiji.cps.module.cps.client.CpsVendorCapability;
import com.qiji.cps.module.cps.client.CpsVendorConfigField;
import com.qiji.cps.module.cps.client.CpsVendorConfigSchema;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.enums.CpsVendorCodeEnum;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 好单库聚合平台供应商客户端抽象基类
 *
 * <p>封装好单库特有的 apikey 鉴权机制，所有通过好单库对接的电商平台（淘宝/京东/拼多多）继承此类。</p>
 *
 * <p>普通接口通过 apikey 鉴权；v3 REST 增值接口还需要其文档声明的 app_id/sign 等参数。</p>
 * <p>好单库的 v2/v3 分配不是按业务类型统一划分，具体域名由各平台适配器按接口路径解析。</p>
 *
 * @author CPS System
 */
@Slf4j
public abstract class AbstractHdkVendorClient extends AbstractAggregatorVendorClient {

    private static final int DEFAULT_BACK_SIZE = 20;
    private static final int[] ALLOWED_BACK_SIZES = {1, 2, 5, 10, 20, 50, 100};

    @Override
    public String getVendorCode() {
        return CpsVendorCodeEnum.HAODANKU.getCode();
    }

    @Override
    public CpsVendorConfigSchema getConfigSchema() {
        return new CpsVendorConfigSchema(List.of(
                CpsVendorConfigField.required("appKey", true),
                CpsVendorConfigField.required("apiBaseUrl", false),
                CpsVendorConfigField.optional("authToken", true),
                CpsVendorConfigField.optional("defaultAdzoneId", false),
                CpsVendorConfigField.optional("timeoutMs", false),
                CpsVendorConfigField.optional("rateLimitPerMinute", false),
                CpsVendorConfigField.optional("retryMaxAttempts", false)
        ));
    }

    /**
     * 好单库无需签名，直接传递 apikey
     */
    @Override
    protected Map<String, String> computeSignContext(Map<String, Object> params, CpsVendorConfig config) {
        // 好单库无签名计算，返回空上下文
        return new HashMap<>();
    }

    /**
     * 好单库注入 apikey 参数
     */
    @Override
    protected void injectSignParams(Map<String, Object> params, CpsVendorConfig config,
                                    Map<String, String> signContext) {
        params.put("apikey", config.getAppKey());
    }

    @Override
    protected String resolveApiBaseUrl(CpsVendorConfig config) {
        String baseUrl = super.resolveApiBaseUrl(config);
        if (baseUrl != null && (baseUrl.startsWith("http://v2.api.haodanku.com")
                || baseUrl.startsWith("http://v3.api.haodanku.com"))) {
            return "https://" + baseUrl.substring("http://".length());
        }
        return baseUrl;
    }

    @Override
    protected boolean isSuccessResponse(JsonNode root) {
        // 好单库不同接口成功码不完全一致：淘宝商品/转链常见 code=1，京东/PDD/本地生活 v3 接口常见 code=200。
        int code = root == null ? -1 : root.path("code").asInt(-1);
        if (code == 1 || code == 200) {
            return true;
        }
        // 部分订单接口以 code=0 + 暂无数据表示请求成功但结果为空，不能误判为鉴权或接口失败。
        String message = firstNonBlank(root == null ? null : root.path("msg").asText(null),
                root == null ? null : root.path("message").asText(null));
        return code == 0 && message != null && message.contains("暂无数据");
    }

    /**
     * 获取好单库转链API的基础URL
     *
     * <p>不同平台转链接口可能属于 v2 或 v3，交由具体接口路径的版本路由决定。</p>
     *
     * @param config 供应商配置
     * @return 转链API基础URL
     */
    protected String getPromotionLinkBaseUrl(CpsVendorConfig config) {
        return resolveApiBaseUrl(getPromotionLinkApiPath(), config);
    }

    /**
     * 好单库部分接口把业务字段直接放在根节点，部分接口放在 data 节点。
     */
    protected JsonNode hdkPayload(JsonNode response) {
        JsonNode data = response == null ? null : response.path("data");
        return data != null && !data.isMissingNode() && !data.isNull() ? data : response;
    }

    protected String getExtraConfig(CpsVendorConfig config, String key) {
        return config != null && config.getExtraConfig() != null ? config.getExtraConfig().get(key) : null;
    }

    /**
     * 解析好单库分页参数 min_id：优先使用上一页返回的游标 pageId，缺失时回退为 pageNo（默认 1）。
     */
    protected Object resolveMinId(CpsGoodsSearchRequest request) {
        if (request != null && request.getPageId() != null && !request.getPageId().isBlank()) {
            return request.getPageId().trim();
        }
        return request == null || request.getPageNo() == null ? 1 : request.getPageNo();
    }

    /**
     * 解析商品搜索请求条数，缺失或非法时回退默认值 20。
     */
    protected int resolveSearchPageSize(CpsGoodsSearchRequest request) {
        return request == null || request.getPageSize() == null || request.getPageSize() <= 0
                ? DEFAULT_BACK_SIZE
                : request.getPageSize();
    }

    /**
     * 规范化好单库 back 参数：上游仅接受 1, 2, 5, 10, 20, 50, 100，向上取最接近的合法档位。
     */
    protected int normalizeBackSize(Integer requestedPageSize) {
        int target = requestedPageSize == null || requestedPageSize <= 0 ? DEFAULT_BACK_SIZE : requestedPageSize;
        for (int allowed : ALLOWED_BACK_SIZES) {
            if (target <= allowed) {
                return allowed;
            }
        }
        return ALLOWED_BACK_SIZES[ALLOWED_BACK_SIZES.length - 1];
    }

    protected String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    protected String firstText(JsonNode node, String... fieldNames) {
        if (node == null || fieldNames == null) {
            return null;
        }
        for (String fieldName : fieldNames) {
            JsonNode field = node.path(fieldName);
            if (!field.isMissingNode() && !field.isNull()) {
                String value = field.asText(null);
                if (value != null && !value.isBlank()) {
                    return value;
                }
            }
        }
        return null;
    }

    protected BigDecimal firstDecimal(JsonNode node, String... fieldNames) {
        if (fieldNames == null) {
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
        if (fieldNames == null) {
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
                return field.asInt();
            }
        }
        return null;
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

    protected Integer mapHdkOrderStatus(Integer status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case 1 -> 1;
            case 2 -> 3;
            case 3 -> -1;
            case 4 -> 4;
            default -> status;
        };
    }

    /**
     * 好单库统一订单接口(/unify_jd_order_list、/unify_pdd_order_list)的 date_type：
     * 1=付款时间，2=结算时间，4=更新时间（无独立下单时间维度，queryType=1 回退为付款时间 1）。
     */
    protected int mapHdkUnifyOrderDateType(Integer queryType) {
        return switch (queryType == null ? 1 : queryType) {
            case 1, 2 -> 1;
            case 3 -> 2;
            case 4 -> 4;
            default -> throw new IllegalArgumentException("Unsupported Haodanku unify order queryType: " + queryType);
        };
    }

    protected String hdkOrderTime(String value) {
        if (value == null || value.isBlank() || "0".equals(value.trim())) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.matches("\\d{10,13}")) {
            long epoch = Long.parseLong(trimmed);
            if (trimmed.length() == 13) {
                epoch /= 1000;
            }
            return LocalDateTime.ofInstant(java.time.Instant.ofEpochSecond(epoch),
                    ZoneId.of("Asia/Shanghai")).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        }
        return trimmed;
    }

    @Override
    protected CpsOrderPageResult resolveOrderPageResult(JsonNode response, CpsOrderQueryRequest request,
                                                        List<CpsOrderDTO> orders) {
        JsonNode data = response == null ? null : response.path("data");
        boolean explicitMore = (data != null && (data.path("hasMore").asBoolean(false)
                || data.path("has_more").asBoolean(false)
                || data.path("hasNext").asBoolean(false)
                || data.path("has_next").asBoolean(false)))
                || (response != null && (response.path("hasMore").asBoolean(false)
                || response.path("has_more").asBoolean(false)
                || response.path("hasNext").asBoolean(false)
                || response.path("has_next").asBoolean(false)));
        if (orders.isEmpty() && !explicitMore) {
            return CpsOrderPageResult.page(orders, null, false);
        }
        String minId = firstNonBlank(data == null ? null : firstText(data, "min_id"),
                response == null ? null : firstText(response, "min_id"));
        if ("0".equals(minId) && !explicitMore) {
            return CpsOrderPageResult.page(orders, null, false);
        }
        return super.resolveOrderPageResult(response, request, orders);
    }

    protected String toHdkUnixSeconds(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        if (value.matches("\\d+")) {
            return value;
        }
        LocalDateTime dateTime = LocalDateTime.parse(value, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        return String.valueOf(dateTime.atZone(ZoneId.of("Asia/Shanghai")).toEpochSecond());
    }

    /**
     * 重写转链流程：好单库当前接入的转链接口使用 POST 方式
     *
     * <p>接口域名由 {@link #getPromotionLinkBaseUrl(CpsVendorConfig)} 按具体路径选择。</p>
     */
    @Override
    public CpsPromotionLinkResult generatePromotionLink(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        try {
            String path = getPromotionLinkApiPath(config);
            Map<String, Object> params = buildPromotionLinkParams(request, config);
            String fullUrl = getPromotionLinkBaseUrl(config) + path;
            JsonNode response = executePostRequest(fullUrl, params, config);
            if (response == null || !isSuccessResponse(response)) {
                return rejectPromotionLink(request, response);
            }
            return parsePromotionLinkResponse(response);
        } catch (CpsVendorException e) {
            throw e;
        } catch (Exception e) {
            log.error("[{}:{}] 转链异常: goodsId={}", getVendorCode(), getPlatformCode(),
                    request.getGoodsId(), e);
            return null;
        }
    }

    protected String getPromotionLinkApiPath(CpsVendorConfig config) { return getPromotionLinkApiPath(); }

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
                        CpsVendorCapability.GOODS_SEARCH, recognizedCode,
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

    private String classifyConnectionFailureCode(JsonNode response) {
        String msg = firstText(response, "msg", "message");
        String subMsg = firstText(response, "sub_msg", "subMsg");
        String combined = ((msg == null ? "" : msg) + " " + (subMsg == null ? "" : subMsg))
                .toLowerCase(java.util.Locale.ROOT);
        if (combined.contains("apikey")
                && (combined.contains("失败") || combined.contains("无效") || combined.contains("错误") || combined.contains("不存在"))) {
            return "HDK_APIKEY_INVALID";
        }
        if (combined.contains("暂无权限") || combined.contains("开通") || combined.contains("未授权")) {
            return "HDK_PLATFORM_UNAUTHORIZED";
        }
        if (combined.contains("被拦截") || combined.contains("限流")) {
            return "HDK_UPSTREAM_INTERCEPTED";
        }
        return null;
    }

    private String fixedConnectionFailureMessage(String recognizedCode) {
        return switch (recognizedCode) {
            case "HDK_APIKEY_INVALID" -> "好单库 APIKEY 无效或已失效";
            case "HDK_PLATFORM_UNAUTHORIZED" -> "好单库尚未开通该平台官方授权";
            case "HDK_UPSTREAM_INTERCEPTED" -> "好单库上游平台接口触发风控拦截";
            default -> "好单库连接检测失败";
        };
    }

}
