package com.qiji.cps.module.cps.client.official.taobao;

import com.fasterxml.jackson.databind.JsonNode;
import com.qiji.cps.module.cps.client.CpsVendorCapability;
import com.qiji.cps.module.cps.client.CpsVendorConfigField;
import com.qiji.cps.module.cps.client.CpsVendorConfigSchema;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.common.AbstractOfficialVendorClient;
import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.client.official.eleme.TaobaoTopSigner;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 淘宝联盟官方新版物料搜索。仅声明已实现的能力；淘口令生成不能代替带归因的转链。
 */
@Component
public class TaobaoOfficialVendorClient extends AbstractOfficialVendorClient {
    private static final String SEARCH_API = "/taobao.tbk.dg.material.optional.upgrade";
    private static final String RESPONSE_KEY = "tbk_dg_material_optional_upgrade_response";
    private static final String DEFAULT_GATEWAY = "https://eco.taobao.com/router/rest";
    private HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    @Override
    public String getPlatformCode() {
        return "taobao";
    }

    @Override
    public Set<CpsVendorCapability> getCapabilities() {
        return Set.of(CpsVendorCapability.GOODS_SEARCH, CpsVendorCapability.CONNECTION_TEST);
    }

    @Override
    public CpsVendorConfigSchema getConfigSchema() {
        return new CpsVendorConfigSchema(List.of(
                CpsVendorConfigField.required("appKey", true),
                CpsVendorConfigField.required("appSecret", true),
                CpsVendorConfigField.required("defaultAdzoneId", false),
                CpsVendorConfigField.optional("apiBaseUrl", false),
                CpsVendorConfigField.optional("authToken", true),
                CpsVendorConfigField.optional("timeoutMs", false)));
    }

    @Override
    protected String getSearchApiPath() {
        return SEARCH_API;
    }

    @Override
    protected Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("q", request.getKeyword());
        params.put("page_no", request.getPageNo());
        params.put("page_size", request.getPageSize());
        params.put("adzone_id", numericAdzone(StringUtils.hasText(request.getAdzoneId())
                ? request.getAdzoneId() : config.getDefaultAdzoneId()));
        params.put("material_id", "80309");
        params.put("biz_scene_id", "1");
        if (request.getHasCoupon() != null) params.put("has_coupon", request.getHasCoupon() == 1);
        if (request.getTmallOnly() != null) params.put("is_tmall", request.getTmallOnly());
        if (request.getCategoryId() != null) params.put("cat", request.getCategoryId());
        if (request.getPriceLowerLimit() != null) params.put("start_price", request.getPriceLowerLimit());
        if (request.getPriceUpperLimit() != null) params.put("end_price", request.getPriceUpperLimit());
        if (request.getSortType() != null) {
            String sort = switch (request.getSortType()) {
                case 1 -> "total_sales_des";
                case 2 -> "final_promotion_price_asc";
                case 3 -> "final_promotion_price_des";
                case 4 -> "tk_rate_des";
                default -> null;
            };
            if (sort != null) params.put("sort", sort);
        }
        return params;
    }

    private String numericAdzone(String pid) {
        if (!StringUtils.hasText(pid)) throw upstreamFailure("4");
        String value = pid.trim();
        if (value.matches("mm_[0-9]+_[0-9]+_[0-9]+")) {
            value = value.substring(value.lastIndexOf('_') + 1);
        }
        if (!value.matches("[1-9][0-9]*")) throw upstreamFailure("4");
        return value;
    }

    @Override
    public CpsGoodsSearchResult searchGoods(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        // Keep upstream errors distinguishable from a successful search with no matches.
        return parseSearchResponse(executeRequest(SEARCH_API, buildSearchParams(request, config), config), request);
    }

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode response, CpsGoodsSearchRequest request) {
        if (!isSuccessResponse(response)) throw upstreamFailure("TOP_RESPONSE_INVALID");
        JsonNode body = response.path(RESPONSE_KEY);
        List<CpsGoodsItem> items = new ArrayList<>();
        for (JsonNode row : body.path("result_list").path("map_data")) {
            String id = text(row, "item_id");
            if (!StringUtils.hasText(id)) continue; // Some permission scopes suppress item IDs.
            JsonNode basic = row.path("item_basic_info");
            JsonNode price = row.path("price_promotion_info");
            JsonNode publish = row.path("publish_info");
            var actualPrice = parseDecimal(price, "final_promotion_price");
            if (actualPrice == null) actualPrice = parseDecimal(price, "zk_final_price");
            items.add(CpsGoodsItem.builder()
                    .goodsId(id).platformCode(getPlatformCode()).vendorCode(getVendorCode())
                    .source("淘宝联盟官方").title(text(basic, "title"))
                    .mainPic(https(text(basic, "pict_url")))
                    .originalPrice(parseDecimal(price, "reserve_price")).actualPrice(actualPrice)
                    .commissionRate(parseDecimal(publish, "income_rate"))
                    .monthSales(basic.path("volume").canConvertToLong() ? basic.path("volume").asLong() : null)
                    .shopName(text(basic, "shop_title"))
                    .shopType(basic.path("user_type").canConvertToInt() ? basic.path("user_type").asInt() : null)
                    .brandName(text(basic, "brand_name")).categoryName(text(basic, "category_name"))
                    .itemLink(https(text(publish, "click_url"))).build());
        }
        return CpsGoodsSearchResult.builder().list(items).total(body.path("total_results").asLong())
                .pageNo(request.getPageNo()).pageSize(request.getPageSize()).build();
    }

    private String text(JsonNode node, String name) {
        return node.path(name).isValueNode() && !node.path(name).isNull() ? node.path(name).asText() : null;
    }

    private String https(String url) {
        if (!StringUtils.hasText(url)) return null;
        if (url.startsWith("//")) return "https:" + url;
        return url.startsWith("https://") || url.startsWith("http://") ? url : null;
    }

    @Override
    protected String getTestConnectionApiPath() {
        return SEARCH_API;
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        return Map.of("q", "手机", "page_no", 1, "page_size", 1);
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams(CpsVendorConfig config) {
        CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
        request.setKeyword("手机");
        request.setPageSize(1);
        return buildSearchParams(request, config);
    }

    @Override
    public boolean testConnection(CpsVendorConfig config) {
        JsonNode root = executeRequest(SEARCH_API, buildTestConnectionParams(config), config);
        if (!isSuccessResponse(root)) throw upstreamFailure("TOP_RESPONSE_INVALID");
        return true;
    }

    @Override
    protected JsonNode executeRequest(String path, Map<String, Object> params, CpsVendorConfig config) {
        if (config == null || !StringUtils.hasText(config.getAppKey()) || !StringUtils.hasText(config.getAppSecret())) {
            throw upstreamFailure("TOP_CREDENTIALS_REQUIRED");
        }
        String gateway = StringUtils.hasText(config.getApiBaseUrl()) ? config.getApiBaseUrl() : DEFAULT_GATEWAY;
        URI uri;
        try {
            uri = URI.create(gateway);
            if (!"https".equals(uri.getScheme()) || uri.getUserInfo() != null
                    || !Set.of("eco.taobao.com", "gw.api.taobao.com").contains(uri.getHost())
                    || !"/router/rest".equals(uri.getPath()) || uri.getQuery() != null || uri.getFragment() != null) {
                throw upstreamFailure("TOP_GATEWAY_INVALID");
            }
        } catch (IllegalArgumentException exception) {
            throw upstreamFailure("TOP_GATEWAY_INVALID");
        }
        Map<String, String> business = new LinkedHashMap<>();
        params.forEach((key, value) -> { if (value != null) business.put(key, String.valueOf(value)); });
        if (StringUtils.hasText(config.getAuthToken())) business.put("session", config.getAuthToken());
        business.put("timestamp", ZonedDateTime.now(ZoneId.of("Asia/Shanghai"))
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        var signed = TaobaoTopSigner.buildSignedParams(path.substring(1), config.getAppKey(), config.getAppSecret(), business);
        long timeout = 5000;
        try {
            if (config.getExtraConfig() != null && config.getExtraConfig().containsKey("timeoutMs")) {
                timeout = Long.parseLong(config.getExtraConfig().get("timeoutMs"));
            }
            if (timeout < 1 || timeout > 30000) throw new IllegalArgumentException();
        } catch (IllegalArgumentException exception) {
            throw upstreamFailure("TOP_CONFIG_INVALID");
        }
        HttpRequest httpRequest = HttpRequest.newBuilder(uri)
                .header("Content-Type", "application/x-www-form-urlencoded;charset=utf-8")
                .header("Accept", "application/json").timeout(Duration.ofMillis(timeout))
                .POST(HttpRequest.BodyPublishers.ofString(TaobaoTopSigner.buildFormUrlEncoded(signed), StandardCharsets.UTF_8))
                .build();
        try {
            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) throw upstreamFailure("TOP_HTTP_ERROR");
            JsonNode root = objectMapper.readTree(response.body());
            if (root != null && root.has("error_response")) {
                JsonNode error = root.path("error_response");
                String code = "4".equals(error.path("sub_code").asText()) ? "4"
                        : error.path("code").asInt() == 11 ? "11" : "TOP_REJECTED";
                throw upstreamFailure(code);
            }
            return root;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw upstreamFailure("TOP_INTERRUPTED");
        } catch (CpsVendorException exception) {
            throw exception;
        } catch (Exception exception) {
            // Never expose the form, response body, token, URI or transport exception text.
            throw upstreamFailure("TOP_NETWORK_ERROR");
        }
    }

    private CpsVendorException upstreamFailure(String code) {
        String message = switch (code) {
            case "4" -> "淘宝官方推广位无效或不属于当前 AppKey，请填写该应用所属账号的 PID/adzoneId";
            case "11" -> "淘宝官方应用缺少搜索接口权限，请在淘宝联盟开放平台申请对应权限";
            case "TOP_CREDENTIALS_REQUIRED" -> "淘宝官方配置缺少 AppKey 或 AppSecret";
            case "TOP_GATEWAY_INVALID" -> "淘宝官方网关地址应为 https://eco.taobao.com/router/rest";
            default -> "淘宝官方搜索检测失败，请检查凭证、推广位、权限和网络后重试";
        };
        return CpsVendorException.upstreamRejected(getVendorCode(), getPlatformCode(),
                CpsVendorCapability.GOODS_SEARCH, code, message);
    }

    @Override
    protected boolean isSuccessResponse(JsonNode root) {
        if (root == null || root.has("error_response")) return false;
        JsonNode body = root.path(RESPONSE_KEY);
        JsonNode total = body.path("total_results");
        if (!body.isObject() || (!total.isIntegralNumber() && !total.isTextual())
                || !total.asText().matches("[0-9]+") || total.asLong(-1) < 0) return false;
        JsonNode rows = body.path("result_list").path("map_data");
        return rows.isArray() || (total.asLong() == 0 && rows.isMissingNode());
    }

    @Override
    public CpsPromotionLinkResult generatePromotionLink(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        throw CpsVendorException.capabilityUnsupported(getVendorCode(), getPlatformCode(), CpsVendorCapability.PROMOTION_LINK);
    }

    @Override
    public List<CpsOrderDTO> queryOrders(CpsOrderQueryRequest request, CpsVendorConfig config) {
        throw CpsVendorException.capabilityUnsupported(getVendorCode(), getPlatformCode(), CpsVendorCapability.ORDER_QUERY);
    }

    @Override
    public CpsOrderPageResult queryOrderPage(CpsOrderQueryRequest request, CpsVendorConfig config) {
        throw CpsVendorException.capabilityUnsupported(getVendorCode(), getPlatformCode(), CpsVendorCapability.ORDER_QUERY);
    }

    @Override
    protected String getPromotionLinkApiPath() { throw unsupportedPromotion(); }
    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) { throw unsupportedPromotion(); }
    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode response) { throw unsupportedPromotion(); }
    private CpsVendorException unsupportedPromotion() {
        return CpsVendorException.capabilityUnsupported(getVendorCode(), getPlatformCode(), CpsVendorCapability.PROMOTION_LINK);
    }
    @Override
    protected String getOrderQueryApiPath() { throw unsupportedOrders(); }
    @Override
    protected Map<String, Object> buildOrderQueryParams(CpsOrderQueryRequest request, CpsVendorConfig config) { throw unsupportedOrders(); }
    @Override
    protected List<CpsOrderDTO> parseOrderQueryResponse(JsonNode response) { throw unsupportedOrders(); }
    private CpsVendorException unsupportedOrders() {
        return CpsVendorException.capabilityUnsupported(getVendorCode(), getPlatformCode(), CpsVendorCapability.ORDER_QUERY);
    }
}
