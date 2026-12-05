package com.qiji.cps.module.cps.client.official.taobao;

import com.fasterxml.jackson.databind.JsonNode;
import com.qiji.cps.module.cps.client.CpsVendorCapability;
import com.qiji.cps.module.cps.client.CpsThirdPartyActivityVendorClient;
import com.qiji.cps.module.cps.client.CpsVendorConfigField;
import com.qiji.cps.module.cps.client.CpsVendorConfigSchema;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.common.AbstractOfficialVendorClient;
import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.client.official.eleme.TaobaoTopSigner;
import lombok.extern.slf4j.Slf4j;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 淘宝联盟官方搜索和指定会场同步。淘口令生成不能代替带归因的转链。
 */
@Slf4j
@Component
public class TaobaoOfficialVendorClient extends AbstractOfficialVendorClient implements CpsThirdPartyActivityVendorClient {
    public static final String UPSTREAM_CODE_IP_WHITELIST_LIMIT = "TOP_IP_WHITELIST_LIMIT";
    private static final String SEARCH_API = "/taobao.tbk.dg.material.optional.upgrade";
    private static final String RESPONSE_KEY = "tbk_dg_material_optional_upgrade_response";
    private static final String DEFAULT_GATEWAY = "https://eco.taobao.com/router/rest";
    private static final String ACTIVITY_API = "/taobao.tbk.activity.info.get";
    private static final Pattern SOURCE_IP_PATTERN = Pattern.compile("(?i)source\\s+ip\\s+([0-9a-fA-F:.]{3,45})");
    private static final Set<String> FATAL_ACTIVITY_ERROR_CODES = Set.of(
            "4", "11", UPSTREAM_CODE_IP_WHITELIST_LIMIT,
            "TOP_CREDENTIALS_REQUIRED", "TOP_GATEWAY_INVALID", "TOP_CONFIG_INVALID", "TOP_INTERRUPTED");
    private static final int MAX_WARNING_SAMPLE_IDS = 3;
    private HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    @Override
    public String getPlatformCode() {
        return "taobao";
    }

    @Override
    public Set<CpsVendorCapability> getCapabilities() {
        return Set.of(CpsVendorCapability.GOODS_SEARCH, CpsVendorCapability.CONNECTION_TEST,
                CpsVendorCapability.ACTIVITY_PULL);
    }

    @Override
    public CpsVendorSearchCapabilityProfile getSearchCapabilityProfile() {
        return CpsVendorSearchCapabilityProfile.builder()
                .supportedSearchModes(List.of("keyword"))
                .supportedSortOptions(List.of(
                        CpsGoodsSelectionOption.of("0", "综合"),
                        CpsGoodsSelectionOption.of("1", "月热销"),
                        CpsGoodsSelectionOption.of("2", "券后价升序"),
                        CpsGoodsSelectionOption.of("3", "券后价降序"),
                        CpsGoodsSelectionOption.of("4", "佣金比例")))
                .supportedFilterKeys(List.of("priceLowerLimit", "priceUpperLimit", "hasCoupon", "categoryId", "tmallOnly"))
                .pageLocalFilterKeys(List.of("minCommissionRate", "minCommissionAmount"))
                .supportsNativeInitialFeed(false)
                .supportsVendorRanking(false)
                .supportsHotKeywordsApi(false)
                .supportsSuggestionsApi(false)
                .supportsCategoriesApi(false)
                .supportsImageSearch(false)
                .supportsSuperSearch(false)
                .capabilityDesc("淘宝官方联盟支持关键词搜索、价格/有券/天猫/类目筛选与排序；初始货源由选品主题或默认推荐配置兜底")
                .build();
    }

    @Override
    public CpsThirdPartyPage<CpsThirdPartyActivity> fetchActivities(CpsThirdPartyActivityRequest request,
                                                                 CpsVendorConfig config) {
        List<String> ids = request.getActivityMaterialIds() == null ? List.of()
                : request.getActivityMaterialIds().stream().filter(StringUtils::hasText).map(String::trim).distinct().toList();
        if (ids.isEmpty() || ids.size() > 100 || ids.stream().anyMatch(id -> id.length() > 112)) {
            throw activityFailure("ACTIVITY_IDS_REQUIRED",
                    "未找到可用的淘宝官方会场ID（最多100个），请填写淘宝联盟后台官方会场ID或检查大淘客/好单库活动来源");
        }
        String adzoneId;
        try {
            adzoneId = numericAdzone(config == null ? null : config.getDefaultAdzoneId());
        } catch (CpsVendorException error) {
            throw activityFailure(error.getUpstreamCode(), error.getMessage());
        }
        int pageNo = request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo());
        int pageSize = request.getPageSize() == null ? 20 : Math.max(1, Math.min(100, request.getPageSize()));
        int from = (int) Math.min((long) (pageNo - 1) * pageSize, ids.size());
        List<CpsThirdPartyActivity> items = new ArrayList<>();
        List<String> skippedIds = new ArrayList<>();
        CpsVendorException firstFailure = null;
        for (String id : ids.subList(from, Math.min(from + pageSize, ids.size()))) {
            JsonNode root;
            try {
                root = executeRequest(ACTIVITY_API, Map.of("activity_material_id", id,
                        "adzone_id", adzoneId), config);
            } catch (CpsVendorException error) {
                CpsVendorException mapped = mapActivityException(error);
                if (isFatalActivityError(error)) {
                    throw mapped;
                }
                if (firstFailure == null) {
                    firstFailure = mapped;
                }
                skippedIds.add(id);
                continue;
            }
            JsonNode data = root == null ? null : root.path("tbk_activity_info_get_response").path("data");
            if (data == null || !data.isObject() || !StringUtils.hasText(text(data, "page_name"))
                    || https(text(data, "click_url")) == null) {
                if (firstFailure == null) {
                    firstFailure = activityFailure("ACTIVITY_RESPONSE_INVALID", "淘宝官方未返回有效会场信息，请核对官方会场ID");
                }
                skippedIds.add(id);
                continue;
            }
            LocalDateTime startTime;
            LocalDateTime endTime;
            try {
                startTime = activityTime(text(data, "page_start_time"), false);
                endTime = activityTime(text(data, "page_end_time"), true);
            } catch (CpsVendorException error) {
                if (firstFailure == null) {
                    firstFailure = error;
                }
                skippedIds.add(id);
                continue;
            }
            // Shared catalog links are not member-attributed links; promotion remains a separate capability.
            Map<String, Object> metadata = Map.of("activityMaterialId", id, "supportsList", true,
                    "supportsPromotionLink", false, "supportsOrders", false,
                    "supportsMiniProgram", false, "supportsLocalLife", false);
            items.add(CpsThirdPartyActivity.builder().platformCode(getPlatformCode()).sourceType(getVendorCode())
                    .externalActivityId("taobao:official:" + id).promotionActivityId(id)
                    .activityName(text(data, "page_name")).activityType("官方会场").tagText("淘宝官方")
                    .billingType("CPS").jumpType("url").jumpUrl(https(text(data, "click_url")))
                    .startTime(startTime)
                    .endTime(endTime)
                    .extraFields(metadata).build());
        }
        if (items.isEmpty() && firstFailure != null && !Boolean.TRUE.equals(request.getContinueOnItemFailure())) {
            throw firstFailure;
        }
        Map<String, Object> pageExtraFields = null;
        if (!skippedIds.isEmpty()) {
            pageExtraFields = Map.of(
                    "skippedCount", skippedIds.size(),
                    "warnings", List.of(buildSkippedVenuesWarning(skippedIds)));
        }
        return CpsThirdPartyPage.<CpsThirdPartyActivity>builder().category(CpsThirdPartyApiCategory.ACTIVITY_PULL)
                .list(items).total((long) ids.size()).pageNo(pageNo).pageSize(pageSize)
                .extraFields(pageExtraFields).build();
    }

    private boolean isFatalActivityError(CpsVendorException error) {
        return error != null && error.getUpstreamCode() != null
                && FATAL_ACTIVITY_ERROR_CODES.contains(error.getUpstreamCode());
    }

    private CpsVendorException mapActivityException(CpsVendorException error) {
        String code = error.getUpstreamCode();
        if ("11".equals(code)) {
            return activityFailure(code, "淘宝官方应用缺少活动接口权限，请检查 taobao.tbk.activity.info.get 权限");
        }
        if (isFatalActivityError(error)) {
            return activityFailure(code, error.getMessage());
        }
        return activityFailure(code, "淘宝官方活动同步失败，请检查会场ID、凭证、推广位、权限和网络");
    }

    private String buildSkippedVenuesWarning(List<String> skippedIds) {
        String sample = String.join("、", skippedIds.subList(0, Math.min(skippedIds.size(), MAX_WARNING_SAMPLE_IDS)));
        String suffix = skippedIds.size() > MAX_WARNING_SAMPLE_IDS ? " 等" : "";
        return "淘宝官方同步已跳过 " + skippedIds.size() + " 个失效或无效会场ID（" + sample + suffix + "）";
    }

    private LocalDateTime activityTime(String value, boolean end) {
        if (!StringUtils.hasText(value)) return null;
        try {
            if (value.length() == 10) {
                LocalDate date = LocalDate.parse(value);
                return end ? date.atTime(23, 59, 59) : date.atStartOfDay();
            }
            return LocalDateTime.parse(value, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (java.time.format.DateTimeParseException error) {
            throw activityFailure("ACTIVITY_TIME_INVALID", "淘宝官方活动时间格式无效，本次未更新该页会场");
        }
    }

    private CpsVendorException activityFailure(String code, String message) {
        return CpsVendorException.upstreamRejected(getVendorCode(), getPlatformCode(),
                CpsVendorCapability.ACTIVITY_PULL, code, message);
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

    private static final String DEFAULT_SQUARE_KEYWORD = "今日精选";
    private static final Map<String, String> GENERIC_CATEGORY_KEYWORDS = Map.ofEntries(
            Map.entry("1", "女装"),
            Map.entry("2", "男装"),
            Map.entry("3", "内衣"),
            Map.entry("4", "美妆"),
            Map.entry("5", "配饰"),
            Map.entry("6", "鞋"),
            Map.entry("7", "箱包"),
            Map.entry("8", "童装"),
            Map.entry("9", "母婴"),
            Map.entry("10", "居家日用"),
            Map.entry("11", "美食"),
            Map.entry("12", "数码家电"),
            Map.entry("13", "家电"),
            Map.entry("14", "日用百货"),
            Map.entry("15", "车品"),
            Map.entry("16", "文体"),
            Map.entry("17", "宠物")
    );

    @Override
    protected Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        String effectiveKeyword = request.getKeyword();
        String officialCat = null;
        if (StringUtils.hasText(request.getCategoryId())) {
            String trimmedCategory = request.getCategoryId().trim();
            if (!"0".equals(trimmedCategory) && !"全部".equals(trimmedCategory)) {
                if (isOfficialTaobaoCatList(trimmedCategory)) {
                    officialCat = trimmedCategory;
                } else if (StringUtils.hasText(request.getCategoryName()) && !"全部".equals(request.getCategoryName().trim())) {
                    if (isDefaultOrBlankKeyword(effectiveKeyword)) {
                        effectiveKeyword = request.getCategoryName().trim();
                    }
                } else {
                    String mappedCategoryKeyword = GENERIC_CATEGORY_KEYWORDS.get(trimmedCategory);
                    if (mappedCategoryKeyword != null) {
                        if (isDefaultOrBlankKeyword(effectiveKeyword)) {
                            effectiveKeyword = mappedCategoryKeyword;
                        }
                    } else if (isDefaultOrBlankKeyword(effectiveKeyword)) {
                        effectiveKeyword = trimmedCategory;
                    }
                }
            }
        } else if (StringUtils.hasText(request.getCategoryName())
                && !"全部".equals(request.getCategoryName().trim())
                && isDefaultOrBlankKeyword(effectiveKeyword)) {
            effectiveKeyword = request.getCategoryName().trim();
        }
        if (StringUtils.hasText(effectiveKeyword)) {
            params.put("q", effectiveKeyword.trim());
        }
        params.put("page_no", request.getPageNo());
        params.put("page_size", request.getPageSize());
        params.put("adzone_id", numericAdzone(StringUtils.hasText(request.getAdzoneId())
                ? request.getAdzoneId() : config.getDefaultAdzoneId()));
        params.put("material_id", "80309");
        params.put("biz_scene_id", "1");
        if (request.getHasCoupon() != null) params.put("has_coupon", request.getHasCoupon() == 1);
        if (request.getTmallOnly() != null) params.put("is_tmall", request.getTmallOnly());
        if (officialCat != null) params.put("cat", officialCat);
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

    private boolean isDefaultOrBlankKeyword(String keyword) {
        return !StringUtils.hasText(keyword) || DEFAULT_SQUARE_KEYWORD.equals(keyword.trim());
    }

    private boolean isOfficialTaobaoCatList(String categoryId) {
        String[] parts = categoryId.split(",");
        if (parts.length == 0 || parts.length > 10) {
            return false;
        }
        for (String part : parts) {
            String segment = part.trim();
            if (!segment.matches("[1-9][0-9]*") || GENERIC_CATEGORY_KEYWORDS.containsKey(segment)) {
                return false;
            }
        }
        return true;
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
                int topCode = error.path("code").asInt(-1);
                String subCode = text(error, "sub_code");
                String requestId = text(error, "request_id");
                String code = classifyTopErrorCode(topCode, subCode);
                String sourceIp = UPSTREAM_CODE_IP_WHITELIST_LIMIT.equals(code)
                        ? extractSourceIp(text(error, "sub_msg")) : null;
                log.warn("[official:taobao] TOP 接口调用被拒绝: method={}, code={}, subCode={}, sourceIp={}, requestId={}",
                        path.substring(1), topCode, subCode, sourceIp, requestId);
                throw upstreamFailure(code, sourceIp);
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

    private String classifyTopErrorCode(int topCode, String subCode) {
        if ("4".equals(subCode)) {
            return "4";
        }
        if (isIpWhitelistError(topCode, subCode)) {
            return UPSTREAM_CODE_IP_WHITELIST_LIMIT;
        }
        return topCode == 11 ? "11" : "TOP_REJECTED";
    }

    private boolean isIpWhitelistError(int topCode, String subCode) {
        if (!StringUtils.hasText(subCode)) {
            return false;
        }
        String normalized = subCode.trim().toLowerCase(Locale.ROOT);
        return "isv.permission-ip-whitelist-limit".equals(normalized)
                || (topCode == 11 && (normalized.contains("ip-whitelist") || normalized.contains("ip_whitelist")));
    }

    private String extractSourceIp(String subMsg) {
        if (!StringUtils.hasText(subMsg)) {
            return null;
        }
        Matcher matcher = SOURCE_IP_PATTERN.matcher(subMsg);
        if (!matcher.find()) {
            return null;
        }
        String candidate = matcher.group(1);
        return isValidIpLiteral(candidate) ? candidate : null;
    }

    private boolean isValidIpLiteral(String candidate) {
        if (!StringUtils.hasText(candidate)) {
            return false;
        }
        if (candidate.contains(".")) {
            String[] parts = candidate.split("\\.");
            if (parts.length != 4) {
                return false;
            }
            for (String part : parts) {
                if (!part.matches("[0-9]{1,3}")) {
                    return false;
                }
                int octet = Integer.parseInt(part);
                if (octet < 0 || octet > 255) {
                    return false;
                }
            }
            return true;
        }
        return candidate.contains(":") && candidate.matches("[0-9a-fA-F:]{3,45}");
    }

    private CpsVendorException upstreamFailure(String code) {
        return upstreamFailure(code, null);
    }

    private CpsVendorException upstreamFailure(String code, String sourceIp) {
        String message = switch (code) {
            case "4" -> "淘宝官方推广位无效或不属于当前 AppKey，请填写该应用所属账号的 PID/adzoneId";
            case UPSTREAM_CODE_IP_WHITELIST_LIMIT -> StringUtils.hasText(sourceIp)
                    ? "淘宝官方接口被 IP 白名单拦截（当前出口 IP: " + sourceIp + "），请在淘宝联盟开放平台应用管理中将其加入白名单"
                    : "淘宝官方接口被 IP 白名单拦截，请在淘宝联盟开放平台应用管理中将当前服务器出口 IP 加入白名单";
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
