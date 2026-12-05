package com.qiji.cps.module.cps.client.zhetaoke;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.qiji.cps.module.cps.client.CpsVendorCapability;
import com.qiji.cps.module.cps.client.CpsVendorConfigField;
import com.qiji.cps.module.cps.client.CpsVendorConfigSchema;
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
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 折淘客 / 折京客 - 京东联盟供应商客户端
 *
 * <p>同时兼容折京客（https://j.zhetaoke.com/user/extend/extend_lingquan_default.aspx，默认 :20000）
 * 与折淘客京东工具商 API（https://www.zhetaoke.com/one/api3.aspx，默认 :10001）：
 * <ul>
 *   <li>折京客全网搜索：{@code GET http://api.zhetaoke.com:20000/api/api_quanwang.ashx}</li>
 *   <li>折京客分类商品/分类树：{@code GET http://api.zhetaoke.com:20000/api/api_all.ashx} / {@code api_type_one.ashx}</li>
 *   <li>京东联盟关键词/京粉搜索备选：{@code GET https://api.zhetaoke.com:10001/api/open_jing_union_open_goods_query.ashx}</li>
 *   <li>京东详情与链接解析：{@code GET https://api.zhetaoke.com:10001/api/open_jing_goods_detail_get.ashx}</li>
 *   <li>京东转链（自动匹配官方券）：{@code POST https://api.zhetaoke.com:10001/api/open_jing_union_open_promotion_byunionid_get.ashx}</li>
 *   <li>京东订单行查询：{@code GET https://api.zhetaoke.com:10001/api/open_jing_union_openz_order_row_query.ashx}
 *       （亦支持配置 {@code extraConfig.orderSource=lianmeng} 走 {@code open_lianmeng_orderList.ashx?san_pingtai_id=5}）</li>
 * </ul>
 * </p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class ZtkJdVendorClient extends AbstractZtkVendorClient {

    public static final String ZJK_SEARCH_QUANWANG_PATH = "/api/api_quanwang.ashx";
    public static final String ZJK_SEARCH_ALL_PATH = "/api/api_all.ashx";
    public static final String ZJK_TYPE_ONE_PATH = "/api/api_type_one.ashx";
    public static final String JD_GOODS_QUERY_PATH = "/api/open_jing_union_open_goods_query.ashx";
    public static final String JD_JINGFEN_PATH = "/api/open_jing_union_open_goods_jingfen_query.ashx";
    public static final String JD_DETAIL_PATH = "/api/open_jing_goods_detail_get.ashx";
    public static final String JD_PROMOTION_LINK_PATH = "/api/open_jing_union_open_promotion_byunionid_get.ashx";
    public static final String JD_ORDER_ROW_QUERY_PATH = "/api/open_jing_union_openz_order_row_query.ashx";

    private static final String SAN_PINGTAI_JD = "5";

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.JD.getCode();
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
                CpsVendorConfigField.optional("apiBaseUrl", false),
                CpsVendorConfigField.optional("appSecret", true),
                CpsVendorConfigField.optional("authToken", true),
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
                        CpsGoodsSelectionOption.of("1", "月热销"),
                        CpsGoodsSelectionOption.of("2", "券后价升序"),
                        CpsGoodsSelectionOption.of("3", "券后价降序"),
                        CpsGoodsSelectionOption.of("4", "佣金比例")))
                .supportedFilterKeys(List.of("priceLowerLimit", "priceUpperLimit", "hasCoupon",
                        "categoryId", "minCommissionRate"))
                .pageLocalFilterKeys(List.of("minCommissionAmount"))
                .supportsNativeInitialFeed(true)
                .supportsCategoriesApi(true)
                .capabilityDesc("折淘客/折京客京东支持全网关键词搜、折京客分类商品与一级类目、京粉精选及价格/有券/佣金率筛选")
                .build();
    }

    @Override
    protected String resolvePathSpecificExtraBaseUrl(String path, CpsVendorConfig config) {
        if (config != null && isZhejingkeCatalogPath(path)) {
            String zjkOverride = firstNonBlank(
                    getExtraConfig(config, "zjkApiBaseUrl"),
                    getExtraConfig(config, "jdApiBaseUrl"),
                    getExtraConfig(config, "searchApiBaseUrl"));
            if (hasText(zjkOverride)) {
                return zjkOverride;
            }
        }
        return super.resolvePathSpecificExtraBaseUrl(path, config);
    }

    @Override
    protected String resolveClusterBaseUrlForPath(String path, CpsVendorConfig config) {
        if (isZhejingkeCatalogPath(path)) {
            return DEFAULT_JD_ZJK_API_BASE_URL;
        }
        return DEFAULT_API_BASE_URL;
    }

    private boolean isZhejingkeCatalogPath(String path) {
        return ZJK_SEARCH_QUANWANG_PATH.equals(path)
                || ZJK_SEARCH_ALL_PATH.equals(path)
                || ZJK_TYPE_ONE_PATH.equals(path);
    }

    private String resolveUnionId(CpsVendorConfig config) {
        if (config == null) {
            return null;
        }
        return firstNonBlank(
                getExtraConfig(config, "unionId"),
                getExtraConfig(config, "union_id"),
                config.getAuthToken());
    }

    private boolean useUnionGoodsQuery(CpsVendorConfig config) {
        String mode = getExtraConfig(config, "searchMode");
        return "union".equalsIgnoreCase(mode) || "jd_open".equalsIgnoreCase(mode);
    }

    private boolean useLianmengOrderQuery(CpsVendorConfig config) {
        String orderSource = getExtraConfig(config, "orderSource");
        return "lianmeng".equalsIgnoreCase(orderSource);
    }

    // ==================== 商品搜索与分类 ====================

    @Override
    protected String getSearchApiPath() {
        return ZJK_SEARCH_QUANWANG_PATH;
    }

    @Override
    public CpsGoodsSearchResult searchGoods(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        try {
            String path;
            Map<String, Object> params;
            if (useUnionGoodsQuery(config)) {
                path = hasText(request.getKeyword()) ? JD_GOODS_QUERY_PATH : JD_JINGFEN_PATH;
                params = buildUnionSearchParams(request, config, hasText(request.getKeyword()));
            } else {
                path = hasText(request.getKeyword()) ? ZJK_SEARCH_QUANWANG_PATH : ZJK_SEARCH_ALL_PATH;
                params = buildSearchParams(request, config);
            }
            JsonNode response = executeRequest(path, params, config);
            if (isEmptyDataResponse(response)) {
                return buildEmptyResult(request);
            }
            if (response == null || !isSuccessResponse(response)) {
                String failureReason = extractSearchFailureReason(response);
                log.warn("[{}:{}] 搜索商品失败: path={}, reason={}",
                        getVendorCode(), getPlatformCode(), path, failureReason);
                return buildEmptyResult(request, failureReason);
            }
            return parseSearchResponse(response, request);
        } catch (Exception e) {
            log.error("[{}:{}] 搜索商品异常: type={}", getVendorCode(), getPlatformCode(),
                    e.getClass().getSimpleName());
            return buildEmptyResult(request, "折淘客/折京客京东商品搜索调用异常");
        }
    }

    @Override
    protected Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        String unionId = resolveUnionId(config);
        if (hasText(unionId)) {
            params.put("unionId", unionId);
        }
        params.put("page", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("page_size", clamp(request.getPageSize(), 20, 1, 50));
        params.put("sort", convertZjkSortType(request.getSortType()));
        if (hasText(request.getKeyword())) {
            params.put("q", request.getKeyword().trim());
        }
        if (hasText(request.getCategoryId()) && !"0".equals(request.getCategoryId().trim())) {
            params.put("cid", request.getCategoryId().trim());
        }
        if (Integer.valueOf(1).equals(request.getHasCoupon())) {
            params.put("youquan", "1");
        }
        if (request.getPriceLowerLimit() != null || request.getPriceUpperLimit() != null) {
            String low = request.getPriceLowerLimit() == null ? "0" : request.getPriceLowerLimit().toPlainString();
            String high = request.getPriceUpperLimit() == null ? "999999" : request.getPriceUpperLimit().toPlainString();
            params.put("price", low + "-" + high);
        }
        if (request.getMinCommissionRate() != null) {
            params.put("commission_rate_start", request.getMinCommissionRate()
                    .setScale(0, RoundingMode.HALF_UP).intValue());
        }
        return params;
    }

    private Map<String, Object> buildUnionSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config,
                                                       boolean keywordSearch) {
        Map<String, Object> params = new LinkedHashMap<>();
        String jdAppKey = firstNonBlank(getExtraConfig(config, "jdAppKey"), getExtraConfig(config, "jd_app_key"));
        String jdAppSecret = firstNonBlank(getExtraConfig(config, "jdAppSecret"), getExtraConfig(config, "jd_app_secret"));
        if (hasText(jdAppKey)) {
            params.put("jd_app_key", jdAppKey);
        }
        if (hasText(jdAppSecret)) {
            params.put("jd_app_secret", jdAppSecret);
        }
        params.put("pageIndex", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("pageSize", clamp(request.getPageSize(), 20, 1, 20));
        if (keywordSearch) {
            params.put("keyword", request.getKeyword().trim());
            if (request.getPriceLowerLimit() != null) {
                params.put("pricefrom", request.getPriceLowerLimit().toPlainString());
            }
            if (request.getPriceUpperLimit() != null) {
                params.put("priceto", request.getPriceUpperLimit().toPlainString());
            }
            if (Integer.valueOf(1).equals(request.getHasCoupon())) {
                params.put("isCoupon", 1);
            }
            if (hasText(request.getCategoryId()) && request.getCategoryId().trim().matches("\\d+")
                    && !"0".equals(request.getCategoryId().trim())) {
                params.put("cid1", request.getCategoryId().trim());
            }
        } else {
            params.put("eliteId", firstNonBlank(getExtraConfig(config, "eliteId"), "1"));
        }
        return params;
    }

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode responseRoot, CpsGoodsSearchRequest request) {
        List<CpsGoodsItem> items = new ArrayList<>();
        Long total = null;
        if (responseRoot.path("content").isArray()) {
            for (JsonNode node : responseRoot.path("content")) {
                CpsGoodsItem item = parseZjkGoodsItem(node);
                if (item != null) {
                    items.add(item);
                }
            }
            total = firstLong(responseRoot, "total_count", "total", "totalCount");
        } else {
            JsonNode queryResult = extractJdQueryResult(responseRoot);
            if (queryResult != null && queryResult.path("data").isArray()) {
                for (JsonNode node : queryResult.path("data")) {
                    CpsGoodsItem item = parseJdUnionGoodsItem(node);
                    if (item != null) {
                        items.add(item);
                    }
                }
                total = firstLong(queryResult, "totalCount", "total");
            }
        }
        int pageNo = request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo());
        int pageSize = clamp(request.getPageSize(), 20, 1, 50);
        long resolvedTotal = total != null ? total
                : (items.size() >= pageSize ? (long) (pageNo + 1) * pageSize : (long) (pageNo - 1) * pageSize + items.size());
        return CpsGoodsSearchResult.builder()
                .list(items)
                .total(resolvedTotal)
                .pageNo(pageNo)
                .pageSize(pageSize)
                .build();
    }

    @Override
    public List<CpsGoodsSelectionOption> fetchCategories(CpsVendorConfig config) {
        try {
            JsonNode response = executeRequest(ZJK_TYPE_ONE_PATH, new LinkedHashMap<>(), config);
            if (response == null || !isSuccessResponse(response)) {
                return Collections.emptyList();
            }
            JsonNode content = response.path("type");
            if (!content.isArray()) {
                content = response.path("content");
            }
            if (!content.isArray()) {
                return Collections.emptyList();
            }
            List<CpsGoodsSelectionOption> options = new ArrayList<>();
            for (JsonNode node : content) {
                String cid = firstText(node, "cid", "id", "category_id");
                String name = firstText(node, "name", "cname", "category_name");
                if (hasText(cid) && hasText(name)) {
                    options.add(CpsGoodsSelectionOption.of(cid, name));
                }
            }
            return options;
        } catch (Exception e) {
            log.warn("[{}:{}] 获取折京客分类失败: type={}", getVendorCode(), getPlatformCode(),
                    e.getClass().getSimpleName());
            return Collections.emptyList();
        }
    }

    private CpsGoodsItem parseZjkGoodsItem(JsonNode node) {
        String skuId = firstText(node, "tao_id", "skuId", "sku_id", "item_id", "code");
        if (!hasText(skuId)) {
            return null;
        }
        BigDecimal originalPrice = firstDecimal(node, "size", "price", "wlPrice");
        BigDecimal couponPrice = firstDecimal(node, "coupon_info_money", "discount");
        BigDecimal actualPrice = firstDecimal(node, "quanhou_jiage", "lowestCouponPrice");
        if (actualPrice == null && originalPrice != null) {
            actualPrice = couponPrice != null ? originalPrice.subtract(couponPrice).max(BigDecimal.ZERO) : originalPrice;
        }
        BigDecimal commissionRate = firstDecimal(node, "tkrate3", "commissionShare");
        BigDecimal commissionAmount = firstDecimal(node, "tkfee3", "commission");
        if (commissionAmount == null && actualPrice != null && commissionRate != null) {
            commissionAmount = actualPrice.multiply(commissionRate)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        }
        Integer userType = firstInt(node, "user_type");
        Map<String, Object> extraFields = selectedFields(node,
                "coupon_url", "coupon_info", "category_id", "pinpai", "owner");
        return CpsGoodsItem.builder()
                .goodsId(skuId)
                .platformCode(CpsPlatformCodeEnum.JD.getCode())
                .vendorCode(getVendorCode())
                .title(firstText(node, "tao_title", "title", "skuName"))
                .mainPic(normalizeUrl(firstText(node, "pict_url", "white_image", "imgUrl")))
                .originalPrice(originalPrice)
                .actualPrice(actualPrice)
                .couponPrice(couponPrice)
                .commissionRate(commissionRate)
                .commissionAmount(commissionAmount)
                .monthSales(firstLong(node, "volume", "inOrderCount30Days"))
                .shopName(firstText(node, "shop_title", "shopName", "nick"))
                .shopType((userType != null && userType == 1) || "g".equalsIgnoreCase(firstText(node, "owner")) ? 1 : 0)
                .itemLink(normalizeUrl(firstText(node, "item_url", "materialUrl")))
                .brandName(firstText(node, "pinpai_name", "brandName"))
                .categoryName(firstText(node, "category_name", "cid1Name"))
                .couponStartTime(normalizeDateTime(firstText(node, "coupon_start_time")))
                .couponEndTime(normalizeDateTime(firstText(node, "coupon_end_time")))
                .sellingPoint(firstText(node, "jianjie"))
                .source("折京客")
                .extraFields(extraFields)
                .rawPayload(node.toString())
                .build();
    }

    private CpsGoodsItem parseJdUnionGoodsItem(JsonNode node) {
        String skuId = firstText(node, "skuId", "itemId");
        if (!hasText(skuId)) {
            return null;
        }
        JsonNode priceInfo = node.path("priceInfo");
        JsonNode commInfo = node.path("commissionInfo");
        JsonNode shopInfo = node.path("shopInfo");
        JsonNode imgList = node.path("imageInfo").path("imageList");
        String mainPic = imgList.isArray() && !imgList.isEmpty() ? firstText(imgList.get(0), "url") : null;

        BigDecimal originalPrice = firstDecimal(priceInfo, "price", "lowestPrice");
        BigDecimal couponPrice = null;
        String couponUrl = null;
        JsonNode couponList = node.path("couponInfo").path("couponList");
        if (couponList.isArray() && !couponList.isEmpty()) {
            JsonNode bestCoupon = couponList.get(0);
            couponPrice = firstDecimal(bestCoupon, "discount");
            couponUrl = firstText(bestCoupon, "link");
        }
        BigDecimal actualPrice = firstDecimal(priceInfo, "lowestCouponPrice", "lowestPrice");
        if (actualPrice == null && originalPrice != null) {
            actualPrice = couponPrice != null ? originalPrice.subtract(couponPrice).max(BigDecimal.ZERO) : originalPrice;
        }
        BigDecimal commRate = firstDecimal(commInfo, "commissionShare");
        BigDecimal commAmount = firstDecimal(commInfo, "couponCommission", "commission");
        Map<String, Object> extraFields = new LinkedHashMap<>();
        if (hasText(couponUrl)) {
            extraFields.put("couponUrl", couponUrl);
        }
        String materialUrl = firstText(node, "materialUrl");
        if (hasText(materialUrl) && !materialUrl.startsWith("http://") && !materialUrl.startsWith("https://")
                && !materialUrl.startsWith("//")) {
            materialUrl = "https://" + materialUrl;
        }
        return CpsGoodsItem.builder()
                .goodsId(skuId)
                .platformCode(CpsPlatformCodeEnum.JD.getCode())
                .vendorCode(getVendorCode())
                .title(firstText(node, "skuName"))
                .mainPic(normalizeUrl(mainPic))
                .originalPrice(originalPrice)
                .actualPrice(actualPrice)
                .couponPrice(couponPrice)
                .commissionRate(commRate)
                .commissionAmount(commAmount)
                .monthSales(firstLong(node, "inOrderCount30Days"))
                .shopName(firstText(shopInfo, "shopName"))
                .shopType("g".equalsIgnoreCase(firstText(node, "owner")) ? 1 : 0)
                .itemLink(normalizeUrl(materialUrl))
                .brandName(firstText(node, "brandName"))
                .categoryName(firstText(node.path("categoryInfo"), "cid1Name"))
                .source("折淘客京东")
                .extraFields(extraFields)
                .rawPayload(node.toString())
                .build();
    }

    private String convertZjkSortType(Integer sortType) {
        if (sortType == null) {
            return "new";
        }
        return switch (sortType) {
            case 1 -> "sale_num_desc";
            case 2 -> "price_asc";
            case 3 -> "price_desc";
            case 4 -> "commission_rate_desc";
            default -> "new";
        };
    }

    // ==================== 推广转链（POST + URL 编码） ====================

    @Override
    protected String getPromotionLinkApiPath() {
        return JD_PROMOTION_LINK_PATH;
    }

    @Override
    public CpsPromotionLinkResult generatePromotionLink(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        try {
            Map<String, Object> params = buildPromotionLinkParams(request, config);
            String fullUrl = resolveApiBaseUrl(JD_PROMOTION_LINK_PATH, config) + JD_PROMOTION_LINK_PATH;
            JsonNode response = executePostRequest(fullUrl, params, config);
            if (response == null || !isSuccessResponse(response)) {
                return rejectPromotionLink(request, response);
            }
            return parsePromotionLinkResponse(response);
        } catch (CpsVendorException e) {
            throw e;
        } catch (Exception e) {
            log.error("[{}:{}] 京东转链异常: goodsId={}, type={}",
                    getVendorCode(), getPlatformCode(), request.getGoodsId(), e.getClass().getSimpleName());
            return null;
        }
    }

    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        String unionId = resolveUnionId(config);
        if (hasText(unionId)) {
            params.put("unionId", unionId);
        }
        String material = firstNonBlank(request.getItemLink(), request.getOriginalContent(), request.getGoodsId());
        if (hasText(material)) {
            // executePostRequest 通过 application/x-www-form-urlencoded 自动执行标准 UTF-8 URL 编码，避免重复编码
            params.put("materialId", material.trim());
        }
        String positionId = firstNonBlank(request.getAdzoneId(), config.getDefaultAdzoneId());
        if (hasText(positionId)) {
            params.put("positionId", positionId);
        }
        String subUnionId = firstNonBlank(request.getExternalId(), request.getChannelId());
        if (hasText(subUnionId)) {
            params.put("subUnionId", subUnionId.length() <= 80 ? subUnionId : subUnionId.substring(0, 80));
        }
        params.put("chainType", firstNonBlank(getExtraConfig(config, "chainType"), "3"));
        if (hasText(request.getCouponUrl())) {
            params.put("couponUrl", request.getCouponUrl().trim());
        }
        return params;
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode responseRoot) {
        JsonNode data = responseRoot;
        if (responseRoot.has("jd_union_open_promotion_byunionid_get_response")) {
            JsonNode wrapper = responseRoot.path("jd_union_open_promotion_byunionid_get_response");
            JsonNode getResult = parseEmbeddedJson(wrapper.has("getResult") ? wrapper.path("getResult") : wrapper.path("result"));
            if (getResult != null && getResult.path("data").isObject()) {
                data = getResult.path("data");
            }
        } else if (responseRoot.path("content").isArray() && !responseRoot.path("content").isEmpty()) {
            data = responseRoot.path("content").get(0);
        } else if (responseRoot.path("data").isObject()) {
            data = responseRoot.path("data");
        }
        String shortUrl = normalizeUrl(firstText(data, "shortURL", "shortUrl", "short_url"));
        String longUrl = normalizeUrl(firstText(data, "clickURL", "clickUrl", "longUrl"));
        return CpsPromotionLinkResult.builder()
                .shortUrl(firstNonBlank(shortUrl, longUrl))
                .longUrl(longUrl)
                .tpwd(firstText(data, "jCommand", "j_command"))
                .extraFields(selectedFields(data, "shortURL", "clickURL", "jCommand"))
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
            params.put("content", content.trim());
            JsonNode response = executeRequest(JD_DETAIL_PATH, params, config);
            if (response == null || !isSuccessResponse(response)) {
                return CpsContentParseResult.unsupported("PARSE_FAILED", extractSearchFailureReason(response));
            }
            JsonNode data = extractJdDetailNode(response);
            String skuId = firstText(data, "skuId", "tao_id", "item_id");
            String itemLink = normalizeUrl(firstText(data, "materialUrl", "item_url"));
            if (!hasText(skuId) && !hasText(itemLink)) {
                return CpsContentParseResult.unsupported("GOODS_ID_NOT_FOUND", "折淘客未能从该链接解析出京东商品SKU");
            }
            return CpsContentParseResult.builder()
                    .platformCode(CpsPlatformCodeEnum.JD.getCode())
                    .supported(true)
                    .goodsId(skuId)
                    .itemLink(itemLink)
                    .title(firstText(data, "goodsName", "skuName", "title"))
                    .build();
        } catch (Exception e) {
            log.warn("[{}:{}] 解析京东链接异常: type={}", getVendorCode(), getPlatformCode(),
                    e.getClass().getSimpleName());
            return CpsContentParseResult.unsupported("PARSE_ERROR", "折淘客京东链接解析异常");
        }
    }

    private JsonNode extractJdDetailNode(JsonNode response) {
        JsonNode qr = extractJdQueryResult(response);
        if (qr != null && qr.path("data").isArray() && !qr.path("data").isEmpty()) {
            return qr.path("data").get(0);
        }
        if (response.path("content").isArray() && !response.path("content").isEmpty()) {
            return response.path("content").get(0);
        }
        return response.path("data").isObject() ? response.path("data") : response;
    }

    // ==================== 订单查询 ====================

    @Override
    protected String getOrderQueryApiPath() {
        return JD_ORDER_ROW_QUERY_PATH;
    }

    @Override
    public CpsOrderPageResult queryOrderPage(CpsOrderQueryRequest request, CpsVendorConfig config) {
        if (useLianmengOrderQuery(config)) {
            return executeLianmengOrderPage(request, config, LIANMENG_ORDER_PATH, SAN_PINGTAI_JD,
                    CpsPlatformCodeEnum.JD.getCode());
        }
        Map<String, Object> params = buildOrderQueryParams(request, config);
        JsonNode response = executeRequest(JD_ORDER_ROW_QUERY_PATH, params, config);
        if (response != null && response.path("status").asInt(-1) == 200
                && response.path("content").isTextual()
                && response.path("content").asText().startsWith("https://api.jd.com/routerjson")) {
            response = followSignedJdRouterUrl(response.path("content").asText());
        }
        if (isEmptyDataResponse(response)) {
            return CpsOrderPageResult.page(Collections.emptyList(), null, false);
        }
        if (response == null || !isSuccessResponse(response)) {
            throw createOrderQueryRejection(response, config);
        }
        List<CpsOrderDTO> orders = parseOrderQueryResponse(response);
        return resolveOrderPageResult(response, request, orders);
    }

    private JsonNode followSignedJdRouterUrl(String signedUrl) {
        try {
            HttpResponse resp = HttpRequest.get(signedUrl).timeout(HTTP_TIMEOUT).execute();
            return objectMapper.readTree(resp.body());
        } catch (Exception e) {
            log.warn("[{}:{}] 跟随京东签名订单接口异常: type={}", getVendorCode(), getPlatformCode(),
                    e.getClass().getSimpleName());
            return null;
        }
    }

    @Override
    protected Map<String, Object> buildOrderQueryParams(CpsOrderQueryRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        String jdAppKey = firstNonBlank(getExtraConfig(config, "jdAppKey"), getExtraConfig(config, "jd_app_key"));
        String jdAppSecret = firstNonBlank(getExtraConfig(config, "jdAppSecret"), getExtraConfig(config, "jd_app_secret"));
        String jdOrderKey = firstNonBlank(getExtraConfig(config, "jdOrderKey"), getExtraConfig(config, "key"));
        if (hasText(jdAppKey)) {
            params.put("jd_app_key", jdAppKey);
        }
        if (hasText(jdAppSecret)) {
            params.put("jd_app_secret", jdAppSecret);
        }
        if (hasText(jdOrderKey)) {
            params.put("key", jdOrderKey);
        }
        params.put("pageIndex", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("pageSize", clamp(request.getPageSize(), 50, 1, 500));
        int type = request.getQueryType() == null ? 3 : switch (request.getQueryType()) {
            case 1 -> 1; // 下单时间
            case 2 -> 2; // 完成时间
            default -> 3; // 更新时间
        };
        params.put("type", type);
        params.put("startTime", request.getStartTime());
        params.put("endTime", request.getEndTime());
        return params;
    }

    @Override
    protected List<CpsOrderDTO> parseOrderQueryResponse(JsonNode responseRoot) {
        List<CpsOrderDTO> orders = new ArrayList<>();
        JsonNode queryResult = extractJdQueryResult(responseRoot);
        JsonNode array = queryResult != null ? queryResult.path("data") : responseRoot.path("data");
        if (!array.isArray()) {
            return orders;
        }
        LocalDate today = LocalDate.now(SHANGHAI_ZONE);
        for (JsonNode node : array) {
            String orderId = firstText(node, "id", "orderId");
            if (!hasText(orderId)) {
                continue;
            }
            Integer validCode = firstInt(node, "validCode");
            String payMonth = firstText(node, "payMonth");
            int platformStatus = validCode != null ? JdOrderSemantics.status(validCode, payMonth, today) : 0;
            String settleTime = platformStatus == 3 ? JdOrderSemantics.settlementTime(payMonth) : null;
            String orderTime = normalizeDateTime(firstText(node, "orderTime"));
            String finishTime = normalizeDateTime(firstText(node, "finishTime"));
            String modifyTime = firstNonBlank(normalizeDateTime(firstText(node, "modifyTime")), finishTime, orderTime);
            BigDecimal payPrice = firstNonZeroDecimal(node, "actualCosPrice", "estimateCosPrice", "price");
            BigDecimal commission = firstNonZeroDecimal(node, "actualFee", "estimateFee");

            orders.add(CpsOrderDTO.builder()
                    .platformOrderId(orderId)
                    .parentOrderId(firstNonBlank(firstText(node, "parentId", "orderId"), orderId))
                    .platformCode(CpsPlatformCodeEnum.JD.getCode())
                    .vendorCode(getVendorCode())
                    .itemId(firstText(node, "skuId"))
                    .itemTitle(firstText(node, "skuName"))
                    .itemPic(normalizeUrl(firstText(node.path("goodsInfo"), "imageUrl")))
                    .itemPrice(firstDecimal(node, "price"))
                    .finalPrice(payPrice)
                    .commissionRate(firstDecimal(node, "commissionRate"))
                    .commissionAmount(commission)
                    .quantity(firstNonNullInt(firstInt(node, "skuNum"), 1))
                    .platformStatus(platformStatus)
                    .orderTime(orderTime)
                    .payTime(orderTime)
                    .receiveTime(finishTime)
                    .settleTime(settleTime)
                    .platformUpdateTime(modifyTime)
                    .adzoneId(firstText(node, "positionId", "pid"))
                    .externalId(firstText(node, "subUnionId", "positionId"))
                    .refundTag(platformStatus == -1 ? 1 : 0)
                    .extraFields(selectedFields(node, "validCode", "payMonth", "unionId", "subUnionId", "positionId"))
                    .rawPayload(node.toString())
                    .build());
        }
        return orders;
    }

    @Override
    protected CpsOrderPageResult resolveOrderPageResult(JsonNode response, CpsOrderQueryRequest request,
                                                        List<CpsOrderDTO> orders) {
        JsonNode queryResult = extractJdQueryResult(response);
        if (queryResult != null) {
            Boolean hasMore = firstBoolean(queryResult, "hasMore", "has_more");
            int pageNo = request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo());
            if (hasMore != null) {
                return CpsOrderPageResult.page(orders, hasMore ? pageNo + 1 : null, hasMore);
            }
        }
        return resolveZtkArrayOrderPageResult(response, request, orders, 50);
    }

    private JsonNode extractJdQueryResult(JsonNode root) {
        if (root == null) {
            return null;
        }
        var names = root.fieldNames();
        while (names.hasNext()) {
            String field = names.next();
            if (field.endsWith("_response") || field.endsWith("_responce")) {
                JsonNode inner = root.path(field);
                if (inner.has("queryResult")) {
                    return parseEmbeddedJson(inner.path("queryResult"));
                }
                if (inner.has("result")) {
                    return parseEmbeddedJson(inner.path("result"));
                }
            }
        }
        if (root.has("queryResult")) {
            return parseEmbeddedJson(root.path("queryResult"));
        }
        return null;
    }

    // ==================== 连接测试 ====================

    @Override
    protected String getTestConnectionApiPath() {
        return ZJK_TYPE_ONE_PATH;
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        return new LinkedHashMap<>();
    }

}
