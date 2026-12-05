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
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 折淘客-淘宝联盟供应商客户端
 *
 * <p>基于折淘客开放平台淘宝联盟接口（https://www.zhetaoke.com/user/open/open_default.html）：
 * <ul>
 *   <li>全网搜索：{@code GET https://api.zhetaoke.com:10003/api/api_quanwang.ashx}</li>
 *   <li>分类/初筛列表：{@code GET https://api.zhetaoke.com:10001/api/api_all.ashx}</li>
 *   <li>分类树：{@code GET https://api.zhetaoke.com:10001/api/api_type_one.ashx}</li>
 *   <li>高佣转链（商品ID）：{@code POST/GET https://api.zhetaoke.com:10001/api/open_gaoyongzhuanlian.ashx}</li>
 *   <li>高佣转链（淘口令/链接）：{@code POST/GET https://api.zhetaoke.com:10001/api/open_gaoyongzhuanlian_tkl.ashx}</li>
 *   <li>口令/链接解析：{@code GET https://api.zhetaoke.com:10001/api/open_shangpin_id.ashx}</li>
 *   <li>订单查询：{@code GET https://api.zhetaoke.com:10001/api/open_dingdanchaxun2.ashx}</li>
 *   <li>维权订单查询：{@code GET https://api.zhetaoke.com:10001/Api/open_dingdanchaxun2_refund.ashx}</li>
 * </ul>
 * </p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class ZtkTaobaoVendorClient extends AbstractZtkVendorClient {

    public static final String SEARCH_QUANWANG_PATH = "/api/api_quanwang.ashx";
    public static final String SEARCH_ALL_PATH = "/api/api_all.ashx";
    public static final String TYPE_ONE_PATH = "/api/api_type_one.ashx";
    public static final String LINK_ID_PATH = "/api/open_gaoyongzhuanlian.ashx";
    public static final String LINK_TKL_PATH = "/api/open_gaoyongzhuanlian_tkl.ashx";
    public static final String PARSE_ITEM_ID_PATH = "/api/open_shangpin_id.ashx";
    public static final String ORDER_QUERY_PATH = "/api/open_dingdanchaxun2.ashx";
    public static final String REFUND_QUERY_PATH = "/Api/open_dingdanchaxun2_refund.ashx";

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.TAOBAO.getCode();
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
    public boolean supportsRefundQuery() {
        return true;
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
                        CpsGoodsSelectionOption.of("1", "销量降序"),
                        CpsGoodsSelectionOption.of("2", "券后价升序"),
                        CpsGoodsSelectionOption.of("3", "券后价降序"),
                        CpsGoodsSelectionOption.of("4", "佣金比例")))
                .supportedFilterKeys(List.of("priceLowerLimit", "priceUpperLimit", "hasCoupon",
                        "categoryId", "minCommissionRate", "tmallOnly", "haitaoOnly"))
                .pageLocalFilterKeys(List.of("minCommissionAmount"))
                .supportsNativeInitialFeed(true)
                .supportsCategoriesApi(true)
                .capabilityDesc("折淘客淘宝支持全网超级搜、分类列表、一级类目加载、价格/有券/佣金率/天猫/海淘筛选与排序")
                .build();
    }

    @Override
    protected String resolveClusterBaseUrlForPath(String path, CpsVendorConfig config) {
        // 实测 :10001 同时承载 api_quanwang.ashx 且响应稳定；如需切换 :10003 可通过 extraConfig.searchApiBaseUrl 覆写
        return DEFAULT_API_BASE_URL;
    }

    // ==================== 商品搜索与分类 ====================

    @Override
    protected String getSearchApiPath() {
        return SEARCH_QUANWANG_PATH;
    }

    @Override
    public CpsGoodsSearchResult searchGoods(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        try {
            boolean hasKeyword = hasText(request.getKeyword());
            String path = hasKeyword ? SEARCH_QUANWANG_PATH : SEARCH_ALL_PATH;
            Map<String, Object> params = buildSearchParams(request, config);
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
            return buildEmptyResult(request, "折淘客淘宝商品搜索调用异常");
        }
    }

    @Override
    protected Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        String sid = resolveSid(config);
        if (hasText(sid)) {
            params.put("sid", sid);
        }
        if (hasText(config.getDefaultAdzoneId())) {
            params.put("pid", config.getDefaultAdzoneId().trim());
        }
        params.put("page", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("page_size", clamp(request.getPageSize(), 20, 1, 50));
        params.put("sort", convertSortType(request.getSortType()));
        if (hasText(request.getKeyword())) {
            params.put("q", request.getKeyword().trim());
        }
        if (hasText(request.getCategoryId()) && !"0".equals(request.getCategoryId().trim())) {
            params.put("cid", request.getCategoryId().trim());
        }
        if (Integer.valueOf(1).equals(request.getHasCoupon())) {
            params.put("youquan", "1");
        }
        if (Boolean.TRUE.equals(request.getTmallOnly())) {
            params.put("tj", "tmall");
        }
        if (Boolean.TRUE.equals(request.getHaitaoOnly())) {
            params.put("haitao", "1");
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

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode responseRoot, CpsGoodsSearchRequest request) {
        JsonNode content = responseRoot.path("content");
        List<CpsGoodsItem> items = new ArrayList<>();
        if (content.isArray()) {
            for (JsonNode node : content) {
                CpsGoodsItem item = parseZtkGoodsItem(node);
                if (item != null) {
                    items.add(item);
                }
            }
        }
        int pageNo = request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo());
        int pageSize = clamp(request.getPageSize(), 20, 1, 50);
        Long total = firstLong(responseRoot, "total_count", "total", "totalCount");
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
            JsonNode response = executeRequest(TYPE_ONE_PATH, new LinkedHashMap<>(), config);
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
            log.warn("[{}:{}] 获取分类失败: type={}", getVendorCode(), getPlatformCode(),
                    e.getClass().getSimpleName());
            return Collections.emptyList();
        }
    }

    private CpsGoodsItem parseZtkGoodsItem(JsonNode node) {
        String goodsId = firstText(node, "tao_id", "item_id", "num_iid", "code");
        if (!hasText(goodsId)) {
            return null;
        }
        BigDecimal originalPrice = firstDecimal(node, "size", "reserve_price", "zk_final_price");
        BigDecimal couponPrice = firstDecimal(node, "coupon_info_money", "coupon_amount");
        BigDecimal actualPrice = firstDecimal(node, "quanhou_jiage", "actual_price");
        if (actualPrice == null && originalPrice != null) {
            actualPrice = couponPrice != null ? originalPrice.subtract(couponPrice).max(BigDecimal.ZERO) : originalPrice;
        }
        BigDecimal commissionRate = firstDecimal(node, "tkrate3", "commission_rate");
        BigDecimal commissionAmount = firstDecimal(node, "tkfee3", "commission_amount");
        if (commissionAmount == null && actualPrice != null && commissionRate != null) {
            commissionAmount = actualPrice.multiply(commissionRate)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        }
        Integer userType = firstInt(node, "user_type");
        Map<String, Object> extraFields = selectedFields(node,
                "coupon_id", "coupon_info", "coupon_click_url", "category_id", "pinpai", "seller_id");
        return CpsGoodsItem.builder()
                .goodsId(goodsId)
                .platformCode(CpsPlatformCodeEnum.TAOBAO.getCode())
                .vendorCode(getVendorCode())
                .title(firstText(node, "tao_title", "title"))
                .mainPic(normalizeUrl(firstText(node, "pict_url", "white_image")))
                .originalPrice(originalPrice)
                .actualPrice(actualPrice)
                .couponPrice(couponPrice)
                .couponTotalNum(firstLong(node, "coupon_total_count"))
                .couponRemainNum(firstLong(node, "coupon_remain_count"))
                .commissionRate(commissionRate)
                .commissionAmount(commissionAmount)
                .monthSales(firstLong(node, "volume", "sale_num"))
                .shopName(firstText(node, "shop_title", "nick"))
                .shopType(userType != null && userType == 1 ? 1 : 0)
                .itemLink(normalizeUrl(firstText(node, "item_url")))
                .brandName(firstText(node, "pinpai_name"))
                .categoryName(firstText(node, "category_name", "level_one_category_name"))
                .couponStartTime(normalizeDateTime(firstText(node, "coupon_start_time")))
                .couponEndTime(normalizeDateTime(firstText(node, "coupon_end_time")))
                .sellingPoint(firstText(node, "jianjie", "short_title"))
                .source("折淘客")
                .extraFields(extraFields)
                .rawPayload(node.toString())
                .build();
    }

    private String convertSortType(Integer sortType) {
        if (sortType == null) {
            return "new";
        }
        return switch (sortType) {
            case 1 -> "total_sale_num_desc";
            case 2 -> "price_asc";
            case 3 -> "price_desc";
            case 4 -> "commission_rate_desc";
            default -> "new";
        };
    }

    // ==================== 推广转链 ====================

    @Override
    protected String getPromotionLinkApiPath() {
        return LINK_ID_PATH;
    }

    @Override
    public CpsPromotionLinkResult generatePromotionLink(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        try {
            boolean useTklPath = !hasText(request.getGoodsId())
                    && hasText(firstNonBlank(request.getOriginalContent(), request.getItemLink()));
            String path = useTklPath ? LINK_TKL_PATH : LINK_ID_PATH;
            Map<String, Object> params = useTklPath
                    ? buildTklPromotionLinkParams(request, config)
                    : buildPromotionLinkParams(request, config);
            JsonNode response = executeRequest(path, params, config);
            if (response == null || !isSuccessResponse(response)) {
                return rejectPromotionLink(request, response);
            }
            return parsePromotionLinkResponse(response);
        } catch (CpsVendorException e) {
            throw e;
        } catch (Exception e) {
            log.error("[{}:{}] 转链异常: goodsId={}, type={}",
                    getVendorCode(), getPlatformCode(), request.getGoodsId(), e.getClass().getSimpleName());
            return null;
        }
    }

    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("sid", resolveSid(config));
        params.put("pid", firstNonBlank(request.getAdzoneId(), config.getDefaultAdzoneId()));
        params.put("num_iid", request.getGoodsId());
        params.put("signurl", "5");
        applyTaobaoAttributionParams(params, request);
        return params;
    }

    private Map<String, Object> buildTklPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("sid", resolveSid(config));
        params.put("pid", firstNonBlank(request.getAdzoneId(), config.getDefaultAdzoneId()));
        // 注意：AbstractAggregatorVendorClient.buildUrlWithParams 会对每个参数做一次 UTF-8 URL 编码
        params.put("tkl", firstNonBlank(request.getOriginalContent(), request.getItemLink()));
        params.put("signurl", "5");
        applyTaobaoAttributionParams(params, request);
        return params;
    }

    private void applyTaobaoAttributionParams(Map<String, Object> params, CpsPromotionLinkRequest request) {
        if (hasText(request.getRelationId())) {
            params.put("relation_id", request.getRelationId().trim());
        } else if (hasText(request.getChannelId())) {
            params.put("relation_id", request.getChannelId().trim());
        }
        if (hasText(request.getSpecialId())) {
            params.put("special_id", request.getSpecialId().trim());
        }
        if (hasText(request.getExternalId())) {
            params.put("external_id", request.getExternalId().trim());
        }
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode responseRoot) {
        JsonNode data = responseRoot.path("content");
        if (data.isArray() && !data.isEmpty()) {
            data = data.get(0);
        } else if (responseRoot.has("tbk_privilege_get_response")) {
            data = responseRoot.path("tbk_privilege_get_response").path("result").path("data");
        } else if (data.isMissingNode() || data.isNull()) {
            data = responseRoot;
        }
        String shortUrl = normalizeUrl(firstText(data, "shorturl", "shorturl2", "short_url"));
        String longUrl = normalizeUrl(firstText(data, "coupon_click_url", "item_url", "click_url"));
        String tpwd = firstText(data, "tkl", "tpwd", "model");
        Map<String, Object> extraFields = selectedFields(data,
                "tao_id", "shorturl2", "pcDescContent", "coupon_id", "coupon_info", "coupon_end_time");
        return CpsPromotionLinkResult.builder()
                .shortUrl(firstNonBlank(shortUrl, longUrl))
                .longUrl(longUrl)
                .tpwd(tpwd)
                .actualPrice(firstDecimal(data, "quanhou_jiage", "actual_price"))
                .commissionRate(firstDecimal(data, "tkrate3", "max_commission_rate", "commission_rate"))
                .commissionAmount(firstDecimal(data, "tkfee3", "commission_amount"))
                .couponInfo(firstText(data, "coupon_info"))
                .extraFields(extraFields)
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
            params.put("content", content.trim());
            params.put("type", "1");
            if (hasText(config.getDefaultAdzoneId())) {
                params.put("pid", config.getDefaultAdzoneId().trim());
            }
            JsonNode response = executeRequest(PARSE_ITEM_ID_PATH, params, config);
            if (response == null || !isSuccessResponse(response)) {
                return CpsContentParseResult.unsupported("PARSE_FAILED", extractSearchFailureReason(response));
            }
            JsonNode data = response.path("content");
            if (data.isArray() && !data.isEmpty()) {
                data = data.get(0);
            } else if (!data.isObject()) {
                data = response;
            }
            String goodsId = firstText(data, "item_id", "num_iid", "tao_id", "goodsId");
            String itemLink = normalizeUrl(firstText(data, "item_url", "url", "origin_url"));
            if (!hasText(goodsId) && !hasText(itemLink)) {
                return CpsContentParseResult.unsupported("GOODS_ID_NOT_FOUND", "折淘客未能从该口令或链接中解析出淘宝商品ID");
            }
            return CpsContentParseResult.builder()
                    .platformCode(CpsPlatformCodeEnum.TAOBAO.getCode())
                    .supported(true)
                    .goodsId(goodsId)
                    .itemLink(itemLink)
                    .couponLink(normalizeUrl(firstText(data, "coupon_click_url", "coupon_url")))
                    .sourceLink(normalizeUrl(firstText(data, "url", "origin_url")))
                    .title(firstText(data, "title", "tao_title"))
                    .build();
        } catch (Exception e) {
            log.warn("[{}:{}] 解析口令异常: type={}", getVendorCode(), getPlatformCode(),
                    e.getClass().getSimpleName());
            return CpsContentParseResult.unsupported("PARSE_ERROR", "折淘客淘宝口令解析异常");
        }
    }

    // ==================== 订单与维权查询 ====================

    @Override
    protected String getOrderQueryApiPath() {
        return ORDER_QUERY_PATH;
    }

    @Override
    protected Map<String, Object> buildOrderQueryParams(CpsOrderQueryRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("sid", resolveSid(config));
        params.put("signurl", "1");
        params.put("start_time", request.getStartTime());
        params.put("end_time", request.getEndTime());
        params.put("page_no", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("page_size", clamp(request.getPageSize(), 100, 1, 100));
        int queryType = request.getQueryType() == null ? 4 : switch (request.getQueryType()) {
            case 1 -> 1; // 创建时间
            case 2 -> 2; // 付款时间
            case 3 -> 3; // 结算时间
            default -> 4; // 更新时间
        };
        params.put("query_type", queryType);
        if (request.getOrderScene() != null) {
            params.put("order_scene", request.getOrderScene());
        }
        if (hasText(request.getPositionIndex())) {
            params.put("position_index", request.getPositionIndex().trim());
        }
        return params;
    }

    @Override
    protected List<CpsOrderDTO> parseOrderQueryResponse(JsonNode responseRoot) {
        List<CpsOrderDTO> orders = new ArrayList<>();
        JsonNode dataNode = extractTaobaoOrderDataNode(responseRoot);
        JsonNode array = dataNode.path("results").path("publisher_order_dto");
        if (!array.isArray()) {
            array = responseRoot.path("content");
        }
        if (!array.isArray()) {
            return orders;
        }
        String positionIndex = firstText(dataNode, "position_index", "positionIndex");
        for (JsonNode node : array) {
            String tradeId = firstText(node, "trade_id", "order_id");
            if (!hasText(tradeId)) {
                continue;
            }
            Integer tkStatus = firstInt(node, "tk_status", "order_status");
            int platformStatus = mapTaobaoOrderStatus(tkStatus);
            BigDecimal payPrice = firstDecimal(node, "alipay_total_price", "pay_price", "item_price");
            BigDecimal commission = firstNonZeroDecimal(node, "pub_share_fee", "pub_share_pre_fee");
            orders.add(CpsOrderDTO.builder()
                    .platformOrderId(tradeId)
                    .parentOrderId(firstNonBlank(firstText(node, "trade_parent_id"), tradeId))
                    .platformCode(CpsPlatformCodeEnum.TAOBAO.getCode())
                    .vendorCode(getVendorCode())
                    .itemId(firstText(node, "item_id", "num_iid"))
                    .itemTitle(firstText(node, "item_title", "title"))
                    .itemPic(normalizeUrl(firstText(node, "item_img", "pict_url")))
                    .itemPrice(firstDecimal(node, "item_price"))
                    .finalPrice(payPrice)
                    .commissionRate(firstDecimal(node, "total_commission_rate", "tk_total_rate"))
                    .commissionAmount(commission)
                    .quantity(firstNonNullInt(firstInt(node, "item_num"), 1))
                    .platformStatus(platformStatus)
                    .orderTime(normalizeDateTime(firstText(node, "tk_create_time")))
                    .payTime(normalizeDateTime(firstText(node, "tk_paid_time")))
                    .receiveTime(normalizeDateTime(firstText(node, "tk_earning_time")))
                    .settleTime(platformStatus == 3 ? normalizeDateTime(firstText(node, "tk_earning_time")) : null)
                    .platformUpdateTime(normalizeDateTime(firstText(node, "modified_time", "tk_paid_time", "tk_create_time")))
                    .adzoneId(firstText(node, "adzone_id"))
                    .specialId(firstText(node, "special_id"))
                    .relationId(firstText(node, "relation_id"))
                    .orderScene(firstInt(node, "order_scene", "flow_source"))
                    .refundTag(firstNonNullInt(firstInt(node, "refund_tag"), 0))
                    .nextPositionIndex(positionIndex)
                    .extraFields(selectedFields(node, "tk_status", "site_id", "adzone_name", "seller_shop_title"))
                    .rawPayload(node.toString())
                    .build());
        }
        return orders;
    }

    @Override
    protected CpsOrderPageResult resolveOrderPageResult(JsonNode response, CpsOrderQueryRequest request,
                                                        List<CpsOrderDTO> orders) {
        JsonNode dataNode = extractTaobaoOrderDataNode(response);
        String nextCursor = firstText(dataNode, "position_index", "positionIndex");
        Boolean hasNext = firstBoolean(dataNode, "has_next", "hasNext");
        if (hasNext != null || hasText(nextCursor)) {
            boolean more = Boolean.TRUE.equals(hasNext) && hasText(nextCursor);
            return CpsOrderPageResult.cursor(orders, more ? nextCursor : null, more);
        }
        return resolveZtkArrayOrderPageResult(response, request, orders, 100);
    }

    @Override
    public CpsOrderPageResult queryRefundPage(CpsOrderQueryRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("sid", resolveSid(config));
        params.put("start_time", request.getStartTime());
        params.put("page_no", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("page_size", clamp(request.getPageSize(), 50, 1, 100));
        params.put("search_type", 1);
        params.put("refund_type", 1);
        params.put("biz_type", 1);
        params.put("simplify", 0);
        JsonNode response = executeRequest(REFUND_QUERY_PATH, params, config);
        if (response == null || !isSuccessResponse(response)) {
            throw createOrderQueryRejection(response, config);
        }
        JsonNode dataNode = response.path("tbk_relation_refund_response").path("result").path("data");
        JsonNode results = dataNode.path("results").path("result");
        List<CpsOrderDTO> orders = new ArrayList<>();
        if (results.isArray()) {
            for (JsonNode node : results) {
                String tradeId = firstText(node, "tb_trade_id", "trade_id");
                if (!hasText(tradeId)) {
                    continue;
                }
                BigDecimal refundFee = firstDecimal(node, "refund_fee");
                BigDecimal reverseCommission = firstDecimal(node, "tb_auction_commission_fee", "return_commission");
                orders.add(CpsOrderDTO.builder()
                        .platformOrderId(tradeId)
                        .parentOrderId(firstNonBlank(firstText(node, "tb_trade_parent_id"), tradeId))
                        .platformCode(CpsPlatformCodeEnum.TAOBAO.getCode())
                        .vendorCode(getVendorCode())
                        .itemTitle(firstText(node, "tb_auction_title"))
                        .platformStatus(-1)
                        .refundTag(1)
                        .refundStatus(firstNonBlank(firstText(node, "refund_status"), "REFUNDED"))
                        .refundAmountCent(toCents(refundFee))
                        .refundCommissionCent(toCents(reverseCommission))
                        .refundUpdateTime(normalizeDateTime(firstText(node, "tb_trade_finish_price_time", "modified_time")))
                        .platformUpdateTime(normalizeDateTime(firstText(node, "modified_time", "tb_trade_create_time")))
                        .specialId(firstText(node, "special_id"))
                        .relationId(firstText(node, "relation_id"))
                        .rawPayload(node.toString())
                        .build());
            }
        }
        int pageNo = request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo());
        int pageSize = clamp(request.getPageSize(), 50, 1, 100);
        Long total = firstLong(dataNode, "total_count", "totalCount");
        if (total != null) {
            boolean more = (long) pageNo * pageSize < total;
            return CpsOrderPageResult.page(orders, more ? pageNo + 1 : null, more);
        }
        return CpsOrderPageResult.page(orders, null, false);
    }

    private JsonNode extractTaobaoOrderDataNode(JsonNode responseRoot) {
        if (responseRoot == null) {
            return objectMapper.createObjectNode();
        }
        JsonNode sc = responseRoot.path("tbk_sc_order_details_get_response").path("data");
        if (sc.isObject()) {
            return sc;
        }
        JsonNode direct = responseRoot.path("tbk_order_details_get_response").path("data");
        if (direct.isObject()) {
            return direct;
        }
        JsonNode data = responseRoot.path("data");
        return data.isObject() ? data : responseRoot;
    }

    private int mapTaobaoOrderStatus(Integer tkStatus) {
        if (tkStatus == null) {
            return 0;
        }
        return switch (tkStatus) {
            case 3 -> 3;  // 订单结算
            case 12 -> 1; // 订单付款
            case 13 -> -1; // 订单失效
            case 14 -> 2; // 订单成功/确认收货
            default -> 0;
        };
    }

    // ==================== 连接测试 ====================

    @Override
    protected String getTestConnectionApiPath() {
        return TYPE_ONE_PATH;
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        return new LinkedHashMap<>();
    }

}
