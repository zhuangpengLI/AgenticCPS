package com.qiji.cps.module.cps.client.haodanku;

import com.qiji.cps.module.cps.client.CpsVendorCapability;
import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.selection.CpsSearchAssistVendorClient;
import com.qiji.cps.module.cps.client.selection.CpsTaobaoSelectionVendorClient;
import com.qiji.cps.module.cps.enums.CpsPlatformCodeEnum;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 好单库-淘宝供应商客户端
 *
 * <p>通过好单库 API 对接淘宝联盟。</p>
 * <p>API文档：https://www.haodanku.com/openapi</p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class HdkTaobaoVendorClient extends AbstractHdkVendorClient
        implements CpsTaobaoSelectionVendorClient, CpsSearchAssistVendorClient {

    private static final String V2_API_HOST = "v2.api.haodanku.com";
    private static final String V3_API_HOST = "v3.api.haodanku.com";
    private static final String SEARCH_MODE_COLUMN = "haodanku_column";

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.TAOBAO.getCode();
    }

    @Override
    public Set<CpsVendorCapability> getCapabilities() {
        return EnumSet.of(
                CpsVendorCapability.GOODS_SEARCH,
                CpsVendorCapability.PROMOTION_LINK,
                CpsVendorCapability.ORDER_QUERY,
                CpsVendorCapability.SELECTION_LIBRARY,
                CpsVendorCapability.HOT_KEYWORDS,
                CpsVendorCapability.VENDOR_RANKING,
                CpsVendorCapability.CATEGORY_META,
                CpsVendorCapability.INITIAL_FEED,
                CpsVendorCapability.CONNECTION_TEST
        );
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
                .supportedFilterKeys(List.of(
                        "priceLowerLimit", "priceUpperLimit", "hasCoupon", "categoryId",
                        "minMonthSales", "couponAmountMin", "couponPriceUpperLimit",
                        "shopType", "goodsPerformance", "tmallOnly", "brandOnly",
                        "haitaoOnly", "tchaoshiOnly", "juhuasuanOnly", "taoqianggouOnly",
                        "freeshipRemoteDistrict", "preSaleOnly"))
                .pageLocalFilterKeys(List.of("minCommissionRate", "minCommissionAmount"))
                .initialFeedStrategies(List.of(
                        CpsGoodsSelectionOption.builder().value("hot").label("好单库今日上新").tag("新").description("当天新券高转化精选").build(),
                        CpsGoodsSelectionOption.builder().value("nine_nine").label("好单库9.9包邮").tag("惠").description("9.9元爆款引流专区").build(),
                        CpsGoodsSelectionOption.builder().value("brand").label("好单库品牌单").tag("品").description("品牌优选好货").build(),
                        CpsGoodsSelectionOption.builder().value("tmall").label("好单库天猫精选").tag("猫").description("天猫品质商品").build(),
                        CpsGoodsSelectionOption.builder().value("flash").label("好单库淘抢购").tag("抢").description("限时秒杀精选").build()))
                .supportsNativeInitialFeed(true)
                .supportsVendorRanking(true)
                .supportsHotKeywordsApi(true)
                .supportsSuggestionsApi(false)
                .supportsCategoriesApi(true)
                .supportsImageSearch(false)
                .supportsSuperSearch(false)
                .capabilityDesc("好单库淘宝支持超级搜索、精选频道浏览、官方热搜与超级分类；输入联想词自动适配本地历史与热词")
                .build();
    }

    @Override
    protected String resolveApiBaseUrl(String path, CpsVendorConfig config) {
        String baseUrl = super.resolveApiBaseUrl(path, config);
        if (baseUrl == null) {
            return null;
        }
        if ("/supersearch".equals(path) || "/ratesurl".equals(path) || "/rest".equals(path)) {
            return baseUrl.replace(V2_API_HOST, V3_API_HOST);
        }
        if ("/column".equals(path) || "/hot_key".equals(path) || "/super_classify".equals(path)) {
            return baseUrl.replace(V3_API_HOST, V2_API_HOST);
        }
        return baseUrl;
    }

    // ==================== 商品搜索 ====================

    @Override
    protected String getSearchApiPath() {
        return "/supersearch";
    }

    @Override
    protected Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("v", "3.7.12");
        params.put("keyword", firstNonBlank(request.getKeyword(), resolveSubCategoryKeyword(request)));
        params.put("min_id", resolveMinId(request));
        params.put("back", normalizeBackSize(resolveSearchPageSize(request)));
        if (request.getSortType() != null) {
            // 好单库 v3/supersearch 排序：0-综合，1-券后价升，2-券后价降，3-销量降，4-佣金比例降
            params.put("sort", convertSortType(request.getSortType()));
        }
        if (request.getPriceLowerLimit() != null) {
            params.put("startprice", request.getPriceLowerLimit());
        }
        if (request.getPriceUpperLimit() != null) {
            params.put("endprice", request.getPriceUpperLimit());
        }
        if (request.getHasCoupon() != null) {
            params.put("is_coupon", request.getHasCoupon());
        }
        if (Boolean.TRUE.equals(request.getTmallOnly()) || "tmall".equalsIgnoreCase(request.getShopType())) {
            params.put("is_tmall", 1);
        }
        Integer cid = parseCategoryId(request.getCategoryId());
        if (cid != null && cid > 0) {
            params.put("cid", cid);
        }
        return params;
    }

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode response, CpsGoodsSearchRequest request) {
        JsonNode data = response.path("data");
        int requestedPageSize = resolveSearchPageSize(request);
        List<CpsGoodsItem> goodsList = new ArrayList<>();
        if (data.isArray()) {
            for (JsonNode item : data) {
                if (goodsList.size() >= requestedPageSize) {
                    break;
                }
                goodsList.add(parseGoodsItem(item));
            }
        }
        long total = response.path("total").asLong(goodsList.size());
        return CpsGoodsSearchResult.builder()
                .list(goodsList)
                .total(total)
                .nextPageId(firstText(response, "min_id"))
                .pageNo(request.getPageNo() == null ? 1 : request.getPageNo())
                .pageSize(requestedPageSize)
                .build();
    }

    @Override
    public CpsGoodsSearchResult searchGoods(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        if (!shouldUseColumnEndpoint(request)) {
            return super.searchGoods(request, config);
        }
        try {
            JsonNode response = executeRequest("/column", buildColumnSearchParams(request), config);
            if (response == null || !isSuccessResponse(response)) {
                log.warn("[{}:{}] column search failed: {}", getVendorCode(), getPlatformCode(), response);
                return buildEmptyResult(request);
            }
            return parseSearchResponse(response, request);
        } catch (Exception e) {
            log.error("[{}:{}] column search exception", getVendorCode(), getPlatformCode(), e);
            return buildEmptyResult(request);
        }
    }

    public Map<String, Object> buildColumnSearchParams(CpsGoodsSearchRequest request) {
        Map<String, Object> params = new LinkedHashMap<>();
        Integer columnType = resolveColumnType(request);
        if (columnType != null) {
            params.put("type", columnType);
        }
        params.put("back", normalizeBackSize(resolveSearchPageSize(request)));
        params.put("min_id", resolveMinId(request));
        if (request.getSortType() != null && request.getSortType() > 0) {
            params.put("sort", convertColumnSortType(request.getSortType()));
        } else if (hasText(request.getGoodsPerformance())) {
            params.put("sort", convertColumnPerformanceSort(request.getGoodsPerformance()));
        } else if (request.getSortType() != null) {
            params.put("sort", convertColumnSortType(request.getSortType()));
        }
        Integer cid = parseCategoryId(request.getCategoryId());
        if (cid != null && cid > 0) {
            params.put("cid", cid);
        }
        if (request.getPriceLowerLimit() != null) {
            params.put("price_min", request.getPriceLowerLimit());
        }
        if (request.getPriceUpperLimit() != null) {
            params.put("price_max", request.getPriceUpperLimit());
        }
        if (request.getCouponAmountMin() != null) {
            params.put("coupon_min", request.getCouponAmountMin());
        }
        if (request.getCouponPriceUpperLimit() != null) {
            params.put("coupon_max", request.getCouponPriceUpperLimit());
        }
        if (request.getMinMonthSales() != null) {
            params.put("sale_min", request.getMinMonthSales());
        }
        if (Boolean.TRUE.equals(request.getTmallOnly()) || "tmall".equalsIgnoreCase(request.getShopType())) {
            params.put("shoptype", "B");
        } else if ("taobao".equalsIgnoreCase(request.getShopType())) {
            params.put("shoptype", "C");
        }
        return params;
    }

    // ==================== 推广转链 ====================

    @Override
    protected String getPromotionLinkApiPath() {
        return "/ratesurl";
    }

    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("itemid", request.getGoodsId());
        params.put("title", firstNonBlank(request.getTitle(), request.getOriginalContent(), request.getGoodsId()));
        if (request.getAdzoneId() != null) {
            params.put("pid", request.getAdzoneId());
        } else if (config.getDefaultAdzoneId() != null) {
            params.put("pid", config.getDefaultAdzoneId());
        }
        // 好单库转链API可选参数：淘宝授权账号昵称
        if (config.getAuthToken() != null) {
            params.put("tb_name", config.getAuthToken());
        }
        if (request.getSpecialId() != null && !request.getSpecialId().isBlank()) {
            params.put("special_id", request.getSpecialId());
        }
        if (request.getRelationId() != null && !request.getRelationId().isBlank()) {
            params.put("relation_id", request.getRelationId());
        }
        // 默认返回淘口令
        params.put("get_taoword", 1);
        return params;
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode response) {
        JsonNode data = response.path("data");
        // 好单库 v3 转链API返回字段：coupon_click_url, item_url, taoword
        return CpsPromotionLinkResult.builder()
                .shortUrl(data.path("coupon_click_url").asText(null))
                .longUrl(data.path("item_url").asText(null))
                .tpwd(data.path("taoword").asText(null))
                .build();
    }

    // ==================== 订单查询 ====================

    @Override
    protected String getOrderQueryApiPath() {
        return "/rest";
    }

    @Override
    public List<CpsOrderDTO> queryOrders(CpsOrderQueryRequest request, CpsVendorConfig config) {
        return queryOrderPage(request, config).getItems();
    }

    @Override
    public CpsOrderPageResult queryOrderPage(CpsOrderQueryRequest request, CpsVendorConfig config) {
        try {
            String path = getOrderQueryApiPath();
            String fullUrl = resolveApiBaseUrl(path, config) + path;
            JsonNode response = executeJsonPostRequest(fullUrl, buildOrderQueryParams(request, config), config);
            if (response == null || !isSuccessResponse(response)) {
                log.warn("[{}:{}] 查询订单失败: {}", getVendorCode(), getPlatformCode(), response);
                throw new CpsVendorException("CPS vendor order query failed [" + getVendorCode() + ":"
                        + getPlatformCode() + "]: upstream rejected request");
            }
            List<CpsOrderDTO> orders = parseOrderQueryResponse(response);
            for (CpsOrderDTO order : orders) {
                if (order.getVendorCode() == null || order.getVendorCode().isBlank()) {
                    order.setVendorCode(getVendorCode());
                }
                if (request != null && request.getOrderScene() != null && order.getOrderScene() == null) {
                    order.setOrderScene(request.getOrderScene());
                }
            }
            return resolveOrderPageResult(response, request, orders);
        } catch (CpsVendorException e) {
            throw e;
        } catch (Exception e) {
            log.error("[{}:{}] 查询订单异常", getVendorCode(), getPlatformCode(), e);
            throw new CpsVendorException("CPS vendor order query failed [" + getVendorCode() + ":"
                    + getPlatformCode() + "]", e);
        }
    }

    @Override
    protected Map<String, Object> buildOrderQueryParams(CpsOrderQueryRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("method", "tbk.order");
        params.put("v", firstNonBlank(getExtraConfig(config, "order_version"), "3.7.12"));
        params.put("app_id", firstNonBlank(getExtraConfig(config, "app_id"), getExtraConfig(config, "order_app_id")));
        params.put("sign", firstNonBlank(getExtraConfig(config, "sign"), getExtraConfig(config, "order_sign")));
        params.put("date", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        params.put("tb_name", firstNonBlank(config.getAuthToken(), getExtraConfig(config, "tb_name")));
        params.put("start_time", request.getStartTime());
        params.put("end_time", request.getEndTime());
        params.put("page_no", request.getPageNo());
        params.put("page_size", request.getPageSize());
        params.put("jump_type", firstNonBlank(getExtraConfig(config, "jump_type"), "1"));
        params.put("tk_status", request.getOrderStatus());
        String orderScene = request.getOrderScene() != null
                ? String.valueOf(request.getOrderScene())
                : firstNonBlank(getExtraConfig(config, "order_scene"), "1");
        params.put("order_scene", orderScene);
        params.put("query_type", request.getQueryType());
        params.put("member_type", getExtraConfig(config, "member_type"));
        params.put("position_index", request.getPositionIndex());
        return params;
    }

    @Override
    protected List<CpsOrderDTO> parseOrderQueryResponse(JsonNode response) {
        List<CpsOrderDTO> orders = new ArrayList<>();
        JsonNode data = response.path("data");
        if (data.isArray()) {
            for (JsonNode item : data) {
                Integer tkStatus = firstInt(item, "tk_status");
                Integer rawStatus = tkStatus != null ? tkStatus : firstInt(item, "order_status");
                orders.add(CpsOrderDTO.builder()
                        .platformCode(getPlatformCode())
                        .vendorCode(getVendorCode())
                        .platformOrderId(firstText(item, "trade_id", "tradeId", "order_id", "orderId"))
                        .parentOrderId(firstText(item, "trade_parent_id", "tradeParentId", "parent_order_id", "parentOrderId"))
                        .itemId(firstText(item, "item_id", "itemId", "goods_id", "goodsId"))
                        .itemTitle(firstText(item, "item_title", "itemTitle", "goods_name", "goodsName", "title"))
                        .itemPic(firstText(item, "item_img", "itemImg", "itempic", "item_pic"))
                        .itemPrice(firstDecimal(item, "item_price", "itemPrice", "auction_price", "auctionPrice"))
                        .finalPrice(firstNonZeroDecimal(item, "pay_price", "alipay_total_price", "payPrice", "alipayTotalPrice", "order_amount", "orderAmount"))
                        .commissionRate(firstNonZeroDecimal(item, "commission_rate", "pub_share_rate", "pubShareRate", "total_commission_rate", "totalCommissionRate"))
                        .commissionAmount(firstNonZeroDecimal(item, "commission", "predict_money", "actual_money", "pub_share_fee", "pub_share_pre_fee", "pubShareFee", "pubSharePreFee"))
                        .platformStatus(tkStatus != null ? mapTaobaoTkStatus(rawStatus) : mapHdkOrderStatus(rawStatus))
                        .orderTime(firstText(item, "create_time", "tk_create_time", "order_time", "orderTime"))
                        .payTime(firstText(item, "paid_time", "pay_time", "tk_paid_time", "tb_paid_time"))
                        .receiveTime(firstText(item, "receive_time", "confirm_receipt_time", "tk_deposit_time", "tb_deposit_time"))
                        .settleTime(firstText(item, "earning_time", "settle_time", "settled_at", "tk_earning_time"))
                        .adzoneId(firstText(item, "adzone_id", "adzoneId", "pid", "position_id"))
                        .specialId(firstText(item, "special_id", "specialId"))
                        .relationId(firstText(item, "relation_id", "relationId"))
                        .externalId(firstText(item, "channel_code", "external_id", "externalId", "sid"))
                        .extraFields(selectedFields(item, "order_status", "tk_status", "settled_status", "special_id",
                                "relation_id", "channel_code", "sub_union_id", "refund_time", "fail_reason"))
                        .rawPayload(item.toString())
                        .build());
            }
        }
        return orders;
    }

    // ==================== 连接测试 ====================

    @Override
    protected String getTestConnectionApiPath() {
        return "/supersearch";
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        Map<String, Object> params = new HashMap<>();
        params.put("keyword", "手机");
        params.put("page", 1);
        params.put("pagesize", 1);
        return params;
    }

    @Override
    public CpsGoodsSelectionMeta getSelectionMeta(CpsVendorConfig config) {
        return CpsGoodsSelectionMeta.builder()
                .hotKeywords(fetchHotKeywords(config))
                .categories(fetchCategories(config))
                .activities(fetchColumns(config))
                .metaSource(getVendorCode())
                .build();
    }

    @Override
    public List<CpsGoodsSelectionOption> getHotKeywords(Integer type, CpsVendorConfig config) {
        return fetchHotKeywords(config);
    }

    @Override
    public List<CpsGoodsSelectionOption> suggestKeywords(String keyword, Integer type, CpsVendorConfig config) {
        // 好单库无官方联想词接口，返回空列表由商品广场统一降级为本地历史/热词/类目匹配
        return Collections.emptyList();
    }

    // ==================== 私有方法 ====================

    private CpsGoodsItem parseGoodsItem(JsonNode item) {
        return CpsGoodsItem.builder()
                .goodsId(item.path("itemid").asText(null))
                .platformCode(getPlatformCode())
                .title(item.path("itemtitle").asText(null))
                .mainPic(item.path("itempic").asText(null))
                .originalPrice(parseDecimal(item, "itemprice"))
                .actualPrice(parseDecimal(item, "itemendprice"))
                .couponPrice(parseDecimal(item, "couponmoney"))
                .commissionRate(parseDecimal(item, "tkrates"))
                .monthSales(item.path("itemsale").asLong(0))
                .shopName(item.path("shopname").asText(null))
                .shopType(item.path("shoptype").asInt(0))
                .itemLink(item.path("itemlink").asText(null))
                .vendorCode(getVendorCode())
                .source(firstText(item, "item_from", "source"))
                .activityTag(firstText(item, "activity_type", "activity_tag"))
                .categoryName(categoryName(item.path("fqcat").asText(null)))
                .couponEndTime(firstText(item, "couponendtime", "coupon_end_time"))
                .rankTag(firstText(item, "rank_tag", "son_category"))
                .sellingPoint(firstText(item, "itemdesc", "guide_article", "itemshorttitle"))
                .build();
    }

    private Integer convertSortType(Integer sortType) {
        return switch (sortType) {
            case 1 -> 3;  // 销量降序
            case 2 -> 1;  // 价格升序
            case 3 -> 2;  // 价格降序
            case 4 -> 4;  // 佣金率降序
            default -> 0; // 综合排序
        };
    }

    /**
     * 仅在无关键词且无子分类词浏览（或显式频道模式）时路由到 /column；有明确用户输入关键词或好单库子分类词（son_name）时走 /supersearch。
     */
    private boolean shouldUseColumnEndpoint(CpsGoodsSearchRequest request) {
        if (request == null) {
            return false;
        }
        if (hasText(resolveSubCategoryKeyword(request))) {
            return false;
        }
        if (SEARCH_MODE_COLUMN.equalsIgnoreCase(request.getSearchMode())) {
            return true;
        }
        return !hasText(request.getKeyword());
    }

    private String resolveSubCategoryKeyword(CpsGoodsSearchRequest request) {
        if (request == null || !hasText(request.getSubCategoryId())) {
            return null;
        }
        String trimmed = request.getSubCategoryId().trim();
        if ("0".equals(trimmed) || "全部".equals(trimmed)) {
            return null;
        }
        return trimmed;
    }

    private Integer convertColumnPerformanceSort(String goodsPerformance) {
        return switch (goodsPerformance.trim().toLowerCase(Locale.ROOT)) {
            case "daily" -> 9;
            case "two_hours" -> 11;
            case "coupon" -> 13;
            default -> 0;
        };
    }

    private Integer resolveColumnType(CpsGoodsSearchRequest request) {
        if (request == null) {
            return null;
        }
        if (hasText(request.getChannelCode())) {
            return convertChannelType(request.getChannelCode());
        }
        if (Boolean.TRUE.equals(request.getBrandOnly())) {
            return 8;
        }
        if (Boolean.TRUE.equals(request.getTmallOnly())) {
            return 9;
        }
        if (Boolean.TRUE.equals(request.getPreSaleOnly())) {
            return 7;
        }
        if (Boolean.TRUE.equals(request.getJuhuasuanOnly())) {
            return 4;
        }
        if (Boolean.TRUE.equals(request.getTaoqianggouOnly())) {
            return 5;
        }
        if (Boolean.TRUE.equals(request.getTchaoshiOnly())) {
            return 11;
        }
        if (Boolean.TRUE.equals(request.getHaitaoOnly())) {
            return 14;
        }
        if (Boolean.TRUE.equals(request.getFreeshipRemoteDistrict())) {
            return 12;
        }
        return null;
    }

    private Integer convertChannelType(String channelCode) {
        if (!hasText(channelCode)) {
            return null;
        }
        return switch (channelCode.trim().toLowerCase(Locale.ROOT)) {
            case "hot", "today_new" -> 1;
            case "nine_nine" -> 2;
            case "juhuasuan" -> 4;
            case "flash" -> 5;
            case "presale" -> 7;
            case "brand" -> 8;
            case "tmall" -> 9;
            case "tchaoshi" -> 11;
            case "freeship_remote" -> 12;
            case "haitao" -> 14;
            default -> null;
        };
    }

    private Integer parseCategoryId(String categoryId) {
        if (!hasText(categoryId)) {
            return null;
        }
        String trimmed = categoryId.trim();
        if ("0".equals(trimmed) || "全部".equals(trimmed)) {
            return null;
        }
        Integer numeric = parseInteger(trimmed);
        if (numeric != null) {
            return numeric > 0 ? numeric : null;
        }
        return switch (trimmed) {
            case "女装" -> 1;
            case "男装" -> 2;
            case "内衣" -> 3;
            case "美妆" -> 4;
            case "配饰" -> 5;
            case "鞋品" -> 6;
            case "箱包" -> 7;
            case "儿童", "童装" -> 8;
            case "母婴" -> 9;
            case "居家", "居家日用" -> 10;
            case "美食" -> 11;
            case "数码", "数码家电" -> 12;
            case "家电" -> 13;
            case "其他" -> 14;
            case "车品" -> 15;
            case "文体" -> 16;
            case "宠物" -> 17;
            default -> null;
        };
    }

    private Integer convertColumnSortType(Integer sortType) {
        return switch (sortType) {
            case 1 -> 4;
            case 2 -> 1;
            case 3 -> 2;
            case 4 -> 5;
            default -> 0;
        };
    }

    private List<CpsGoodsSelectionOption> fetchHotKeywords(CpsVendorConfig config) {
        JsonNode response = executeRequest("/hot_key", new LinkedHashMap<>(), config);
        if (response == null || !isSuccessResponse(response)) {
            return Collections.emptyList();
        }
        JsonNode payload = hdkPayload(response);
        JsonNode list = payload.isArray() ? payload : firstArray(payload, "data", "hot_key", "list");
        return parseOptionList(list, "keyword", "keyword", "word", "name");
    }

    @Override
    public List<CpsGoodsSelectionOption> fetchCategories(CpsVendorConfig config) {
        JsonNode response = executeRequest("/super_classify", new LinkedHashMap<>(), config);
        if (response == null || !isSuccessResponse(response)) {
            return Collections.emptyList();
        }
        JsonNode payload = hdkPayload(response);
        JsonNode list = payload.isArray() ? payload : firstArray(payload, "general_classify", "data", "list");
        return parseSuperClassifyTree(list);
    }

    private List<CpsGoodsSelectionOption> parseSuperClassifyTree(JsonNode list) {
        if (list == null || !list.isArray()) {
            return Collections.emptyList();
        }
        List<CpsGoodsSelectionOption> options = new ArrayList<>();
        boolean hasAll = false;
        for (JsonNode item : list) {
            String cid = firstText(item, "cid", "id");
            String mainName = firstText(item, "main_name", "name", "label");
            if (!hasText(cid) || !hasText(mainName)) {
                continue;
            }
            String trimmedCid = cid.trim();
            if ("0".equals(trimmedCid)) {
                hasAll = true;
            }
            List<CpsGoodsSelectionOption> children = parseHdkSubCategories(trimmedCid, item.path("data"));
            String imageUrl = firstText(item, "imgurl", "pic", "icon");
            if (!hasText(imageUrl) && !children.isEmpty()) {
                for (CpsGoodsSelectionOption child : children) {
                    if (hasText(child.getImageUrl())) {
                        imageUrl = child.getImageUrl();
                        break;
                    }
                }
            }
            options.add(CpsGoodsSelectionOption.builder()
                    .value(trimmedCid)
                    .label(mainName.trim())
                    .imageUrl(imageUrl)
                    .level(1)
                    .queryType("cid")
                    .children(children.isEmpty() ? null : children)
                    .build());
        }
        if (!options.isEmpty() && !hasAll) {
            options.add(0, CpsGoodsSelectionOption.builder()
                    .value("0")
                    .label("全部")
                    .level(1)
                    .queryType("cid")
                    .build());
        }
        return options;
    }

    private List<CpsGoodsSelectionOption> parseHdkSubCategories(String parentCid, JsonNode dataNode) {
        if (dataNode == null || !dataNode.isArray()) {
            return Collections.emptyList();
        }
        List<CpsGoodsSelectionOption> children = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (JsonNode group : dataNode) {
            String nextName = firstText(group, "next_name", "group_name");
            JsonNode infoList = group.path("info");
            if (infoList.isArray()) {
                for (JsonNode leaf : infoList) {
                    String sonName = firstText(leaf, "son_name", "name", "label");
                    if (!hasText(sonName)) {
                        continue;
                    }
                    String trimmed = sonName.trim();
                    if (!seen.add(trimmed)) {
                        continue;
                    }
                    children.add(CpsGoodsSelectionOption.builder()
                            .value(trimmed)
                            .label(trimmed)
                            .imageUrl(firstText(leaf, "imgurl", "pic", "icon"))
                            .parentId(parentCid)
                            .level(2)
                            .queryType("keyword")
                            .groupName(hasText(nextName) ? nextName.trim() : null)
                            .build());
                }
            } else {
                String fallbackName = firstText(group, "son_name", "next_name", "name");
                if (hasText(fallbackName) && seen.add(fallbackName.trim())) {
                    String trimmed = fallbackName.trim();
                    children.add(CpsGoodsSelectionOption.builder()
                            .value(trimmed)
                            .label(trimmed)
                            .imageUrl(firstText(group, "imgurl", "pic", "icon"))
                            .parentId(parentCid)
                            .level(2)
                            .queryType("keyword")
                            .build());
                }
            }
        }
        return children;
    }

    private List<CpsGoodsSelectionOption> fetchColumns(CpsVendorConfig config) {
        return List.of(
                option("hot", "今日热卖", "热", "实时热销选品"),
                option("brand", "品牌精选", "品", "品牌和天猫精选"),
                option("flash", "限时爆款", "抢", "限时高转化商品"),
                option("presale", "预售清单", null, "活动预售商品"));
    }

    private List<CpsGoodsSelectionOption> parseOptionList(JsonNode list, String valueField, String... labelFields) {
        if (list == null || !list.isArray()) {
            return Collections.emptyList();
        }
        List<CpsGoodsSelectionOption> options = new ArrayList<>();
        for (JsonNode item : list) {
            String value = firstText(item, valueField, "id", "cid");
            String label = firstText(item, labelFields);
            if (!hasText(label) && item.isTextual()) {
                label = item.asText();
                value = label;
            }
            if (hasText(value) && hasText(label)) {
                options.add(CpsGoodsSelectionOption.of(value, label));
            }
        }
        return options;
    }

    private CpsGoodsSelectionOption option(String value, String label, String tag, String description) {
        return CpsGoodsSelectionOption.builder()
                .value(value)
                .label(label)
                .tag(tag)
                .description(description)
                .build();
    }

    private JsonNode firstArray(JsonNode node, String... fieldNames) {
        if (node == null) {
            return null;
        }
        for (String fieldName : fieldNames) {
            JsonNode value = node.path(fieldName);
            if (value.isArray()) {
                return value;
            }
        }
        return null;
    }

    private Integer parseInteger(String value) {
        try {
            return Integer.valueOf(value);
        } catch (Exception ignored) {
            return null;
        }
    }

    private Integer mapTaobaoTkStatus(Integer status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case 12 -> 1;
            case 14 -> 2;
            case 3 -> 3;
            case 13 -> -1;
            default -> status;
        };
    }

    private String categoryName(String fqcat) {
        if (!hasText(fqcat)) {
            return null;
        }
        return switch (fqcat.trim()) {
            case "1" -> "女装";
            case "2" -> "男装";
            case "3" -> "内衣";
            case "4" -> "美妆";
            case "5" -> "配饰";
            case "6" -> "鞋品";
            case "7" -> "箱包";
            case "8" -> "儿童";
            case "9" -> "母婴";
            case "10" -> "居家";
            case "11" -> "美食";
            case "12" -> "数码";
            case "13" -> "家电";
            case "14" -> "其他";
            case "15" -> "车品";
            case "16" -> "文体";
            case "17" -> "宠物";
            default -> null;
        };
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

}
