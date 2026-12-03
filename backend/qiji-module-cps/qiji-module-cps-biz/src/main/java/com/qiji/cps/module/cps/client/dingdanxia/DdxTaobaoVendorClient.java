package com.qiji.cps.module.cps.client.dingdanxia;

import com.fasterxml.jackson.databind.JsonNode;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.enums.CpsPlatformCodeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 订单侠-淘宝联盟供应商客户端
 *
 * <p>基于订单侠开放平台淘宝接口（https://www.dingdanxia.com/taobao）：
 * <ul>
 *   <li>商品搜索：{@code POST /tbk/super_search_material}</li>
 *   <li>推广转链：{@code POST /tbk/id_privilege}（商品ID） / {@code /tbk/wn_convert}（口令或链接） / 可选新版 {@code /tbk/general_convert}</li>
 *   <li>内容解析：{@code POST /tbk/general_parse}（可选 {@code /tbk/id_query}）</li>
 *   <li>订单查询：{@code POST /tbk/order_details}</li>
 * </ul>
 * </p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class DdxTaobaoVendorClient extends AbstractDdxVendorClient {

    public static final String SEARCH_PATH = "/tbk/super_search_material";
    public static final String LINK_ID_PATH = "/tbk/id_privilege";
    public static final String LINK_OMNI_PATH = "/tbk/wn_convert";
    public static final String LINK_GENERAL_CARD_PATH = "/tbk/general_convert";
    public static final String LINK_GENERAL_PKG_PATH = "/tbk/tc_general_convert";
    public static final String PARSE_GENERAL_PATH = "/tbk/general_parse";
    public static final String PARSE_ID_PATH = "/tbk/id_query";
    public static final String ORDER_DETAILS_PATH = "/tbk/order_details";

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.TAOBAO.getCode();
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
                .supportedFilterKeys(List.of("priceLowerLimit", "priceUpperLimit", "hasCoupon", "categoryId", "minCommissionRate", "tmallOnly", "haitaoOnly"))
                .pageLocalFilterKeys(List.of("minCommissionAmount"))
                .supportsNativeInitialFeed(false)
                .capabilityDesc("订单侠淘宝支持关键词搜索、价格/有券/佣金率/天猫/海淘/类目筛选与排序；初始货源由选品主题或平台配置兜底")
                .build();
    }

    // ==================== 商品搜索 ====================

    @Override
    protected String getSearchApiPath() {
        return SEARCH_PATH;
    }

    @Override
    protected Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        if (hasText(request.getKeyword())) {
            params.put("q", request.getKeyword().trim());
        }
        params.put("page_no", request.getPageNo() == null ? 1 : Math.max(1, request.getPageNo()));
        params.put("page_size", clamp(request.getPageSize(), 20, 1, 20));
        if (hasText(config.getDefaultAdzoneId())) {
            params.put("pid", config.getDefaultAdzoneId().trim());
        }
        if (hasText(request.getCategoryId()) && !"0".equals(request.getCategoryId().trim())) {
            params.put("cat", request.getCategoryId().trim());
        }
        String materialId = getExtraConfig(config, "material_id");
        if (hasText(materialId)) {
            params.put("material_id", materialId.trim());
        }
        String sort = convertSortType(request.getSortType());
        if (sort != null) {
            params.put("sort", sort);
        }
        if (request.getPriceLowerLimit() != null) {
            params.put("start_price", request.getPriceLowerLimit().toPlainString());
        }
        if (request.getPriceUpperLimit() != null) {
            params.put("end_price", request.getPriceUpperLimit().toPlainString());
        }
        if (request.getHasCoupon() != null && request.getHasCoupon() == 1) {
            params.put("has_coupon", true);
        }
        if (Boolean.TRUE.equals(request.getTmallOnly())) {
            params.put("is_tmall", true);
        }
        if (Boolean.TRUE.equals(request.getHaitaoOnly())) {
            params.put("is_overseas", true);
        }
        if (request.getMinCommissionRate() != null) {
            params.put("start_tk_rate", request.getMinCommissionRate()
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(0, RoundingMode.HALF_UP)
                    .intValue());
        }
        return params;
    }

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode response, CpsGoodsSearchRequest request) {
        JsonNode data = response.path("data");
        List<CpsGoodsItem> goodsList = new ArrayList<>();
        if (data.isArray()) {
            for (JsonNode item : data) {
                goodsList.add(parseSearchGoodsItem(item));
            }
        }
        long total = response.path("total_results").asLong(goodsList.size());
        return CpsGoodsSearchResult.builder()
                .list(goodsList)
                .total(total)
                .pageNo(request.getPageNo() == null ? 1 : request.getPageNo())
                .pageSize(clamp(request.getPageSize(), 20, 1, 20))
                .build();
    }

    // ==================== 推广转链 ====================

    @Override
    protected String getPromotionLinkApiPath() {
        return LINK_ID_PATH;
    }

    @Override
    public CpsPromotionLinkResult generatePromotionLink(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        try {
            String path = resolvePromotionLinkPath(request, config);
            Map<String, Object> params = buildPromotionLinkParamsForPath(path, request, config);
            JsonNode response = executeRequest(path, params, config);
            if (response == null || !isSuccessResponse(response)) {
                return rejectPromotionLink(request, response);
            }
            return parsePromotionLinkResponse(response);
        } catch (CpsVendorException e) {
            throw e;
        } catch (Exception e) {
            log.error("[{}:{}] 转链异常: goodsId={}, type={}",
                    getVendorCode(), getPlatformCode(),
                    request == null ? null : request.getGoodsId(),
                    e.getClass().getSimpleName());
            return null;
        }
    }

    protected String resolvePromotionLinkPath(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        String configuredPath = getExtraConfig(config, "link_api_path");
        if (hasText(configuredPath)) {
            return configuredPath.trim();
        }
        if (request != null && !hasText(request.getGoodsId())
                && (hasText(request.getOriginalContent()) || hasText(request.getItemLink()))) {
            return LINK_OMNI_PATH;
        }
        return LINK_ID_PATH;
    }

    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        return buildPromotionLinkParamsForPath(resolvePromotionLinkPath(request, config), request, config);
    }

    protected Map<String, Object> buildPromotionLinkParamsForPath(String path,
                                                                  CpsPromotionLinkRequest request,
                                                                  CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        String pid = firstNonBlank(request.getAdzoneId(), config.getDefaultAdzoneId());
        if (LINK_GENERAL_CARD_PATH.equals(path) || LINK_GENERAL_PKG_PATH.equals(path)) {
            if (hasText(request.getGoodsId())) {
                params.put("item_id", request.getGoodsId().trim());
            } else {
                String material = firstNonBlank(request.getOriginalContent(), request.getItemLink());
                if (hasText(material)) {
                    params.put("material", material);
                }
            }
        } else if (LINK_OMNI_PATH.equals(path)) {
            String content = firstNonBlank(request.getOriginalContent(), request.getItemLink(), request.getGoodsId());
            params.put("content", content);
        } else {
            params.put("id", firstNonBlank(request.getGoodsId(), request.getItemLink()));
        }
        if (hasText(pid)) {
            params.put("pid", pid);
        }
        if (hasText(request.getRelationId())) {
            params.put("relation_id", request.getRelationId().trim());
        }
        if (hasText(request.getSpecialId())) {
            params.put("special_id", request.getSpecialId().trim());
        }
        if (hasText(request.getCouponUrl())) {
            params.put("activityId", request.getCouponUrl().trim());
        }
        String tbAuthId = getExtraConfig(config, "tb_auth_id");
        if (hasText(tbAuthId)) {
            params.put("tb_auth_id", tbAuthId.trim());
        }
        String accessToken = firstNonBlank(getExtraConfig(config, "access_token"), config.getAuthToken());
        if (hasText(accessToken)) {
            params.put("access_token", accessToken);
        }
        return params;
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode response) {
        JsonNode data = response.path("data");
        // 兼容新版万能转链（/tbk/general_convert、/tbk/tc_general_convert）结构
        JsonNode itemUrlList = data.path("item_url_list").path("item_url_list");
        if (!itemUrlList.isArray() || itemUrlList.isEmpty()) {
            itemUrlList = data.path("material_url_list").path("material_url_list");
        }
        if (itemUrlList.isArray() && !itemUrlList.isEmpty()) {
            JsonNode first = itemUrlList.get(0);
            JsonNode linkInfo = first.path("link_info_dto");
            JsonNode couponInfo = first.path("coupon_info_dto");
            JsonNode promoInfo = first.path("promotion_info_dto");
            String shortUrl = normalizeUrl(firstText(linkInfo, "coupon_short_url", "cps_short_url", "share_unit_url"));
            String longUrl = normalizeUrl(firstText(linkInfo, "coupon_long_url", "cps_long_url"));
            String tpwd = firstText(linkInfo, "coupon_short_tpwd", "cps_short_tpwd",
                    "coupon_full_tpwd", "cps_full_tpwd");
            return CpsPromotionLinkResult.builder()
                    .shortUrl(firstNonBlank(shortUrl, longUrl))
                    .longUrl(firstNonBlank(longUrl, shortUrl))
                    .tpwd(tpwd)
                    .commissionRate(firstDecimal(promoInfo, "commission_rate"))
                    .couponInfo(firstText(couponInfo, "coupon_desc"))
                    .rawPayload(response.toString())
                    .build();
        }

        // 标准高佣转链（/tbk/id_privilege、/tbk/wn_convert）结构
        String couponClickUrl = normalizeUrl(firstText(data, "coupon_click_url"));
        String itemUrl = normalizeUrl(firstText(data, "item_url", "click_url"));
        String shortUrl = normalizeUrl(firstText(data, "short_url", "shortUrl"));
        String tpwd = firstText(data, "coupon_tpwd", "item_tpwd", "long_coupon_tpwd", "long_item_tpwd");
        JsonNode itemInfo = data.path("itemInfo");
        return CpsPromotionLinkResult.builder()
                .shortUrl(firstNonBlank(shortUrl, couponClickUrl, itemUrl))
                .longUrl(firstNonBlank(couponClickUrl, itemUrl, shortUrl))
                .tpwd(tpwd)
                .actualPrice(firstDecimal(itemInfo, "qh_final_price", "zk_final_price"))
                .commissionRate(firstDecimal(data, "max_commission_rate", "commission_rate"))
                .commissionAmount(firstDecimal(itemInfo, "qh_final_commission"))
                .couponInfo(firstText(data, "coupon_info"))
                .rawPayload(response.toString())
                .build();
    }

    // ==================== 内容解析 ====================

    @Override
    public CpsContentParseResult parseContent(CpsContentParseRequest request, CpsVendorConfig config) {
        if (request == null || !hasText(request.getOriginalContent())) {
            return CpsContentParseResult.unsupported("CONTENT_REQUIRED", "待解析内容不能为空");
        }
        String path = firstNonBlank(getExtraConfig(config, "parse_api_path"), PARSE_GENERAL_PATH);
        Map<String, Object> params = new LinkedHashMap<>();
        if (PARSE_ID_PATH.equals(path)) {
            params.put("content", request.getOriginalContent().trim());
        } else {
            params.put("material_url", request.getOriginalContent().trim());
            if (hasText(config.getDefaultAdzoneId())) {
                params.put("pid", config.getDefaultAdzoneId().trim());
            }
        }
        JsonNode response = executeRequest(path, params, config);
        if (response == null || !isSuccessResponse(response)) {
            return CpsContentParseResult.unsupported("PARSE_FAILED", extractSearchFailureReason(response));
        }
        return parseContentResponse(response);
    }

    protected CpsContentParseResult parseContentResponse(JsonNode response) {
        JsonNode data = response.path("data");
        if (data.isTextual() || data.isNumber()) {
            String itemId = data.asText(null);
            if (hasText(itemId)) {
                return CpsContentParseResult.builder()
                        .platformCode(getPlatformCode())
                        .supported(true)
                        .goodsId(itemId.trim())
                        .itemLink("https://item.taobao.com/item.htm?id=" + itemId.trim())
                        .build();
            }
        }
        JsonNode list = data.path("material_url_list").path("material_url_list");
        if (list.isArray() && !list.isEmpty()) {
            JsonNode first = list.get(0);
            JsonNode linkInfo = first.path("link_info_dto");
            String materialId = firstText(linkInfo, "material_id", "item_id");
            String originUrl = normalizeUrl(firstText(linkInfo, "tpwd_origin_url", "origin_url"));
            if (hasText(materialId) || hasText(originUrl)) {
                return CpsContentParseResult.builder()
                        .platformCode(getPlatformCode())
                        .supported(true)
                        .goodsId(materialId)
                        .itemLink(originUrl)
                        .sourceLink(firstText(first, "input_material_url"))
                        .build();
            }
        }
        return CpsContentParseResult.unsupported("PARSE_EMPTY", "未能从订单侠响应中解析出商品标识");
    }

    // ==================== 订单查询 ====================

    @Override
    protected String getOrderQueryApiPath() {
        return ORDER_DETAILS_PATH;
    }

    @Override
    public CpsOrderPageResult queryOrderPage(CpsOrderQueryRequest request, CpsVendorConfig config) {
        CpsOrderPageResult pageResult = super.queryOrderPage(request, config);
        if (pageResult != null && pageResult.getItems() != null && request != null && request.getOrderScene() != null) {
            for (CpsOrderDTO order : pageResult.getItems()) {
                if (order != null && order.getOrderScene() == null) {
                    order.setOrderScene(request.getOrderScene());
                }
            }
        }
        return pageResult;
    }

    @Override
    protected Map<String, Object> buildOrderQueryParams(CpsOrderQueryRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("start_time", request.getStartTime());
        params.put("end_time", request.getEndTime());
        if (request.getQueryType() != null) {
            params.put("query_type", request.getQueryType());
        }
        params.put("page_no", request.getPageNo() == null ? 1 : request.getPageNo());
        params.put("page_size", clamp(request.getPageSize(), 20, 1, 100));
        if (hasText(request.getPositionIndex())) {
            params.put("position_index", request.getPositionIndex().trim());
        }
        params.put("jump_type", firstNonBlank(getExtraConfig(config, "jump_type"), "1"));
        if (request.getOrderStatus() != null) {
            params.put("tk_status", request.getOrderStatus());
        }
        String orderScene = request.getOrderScene() != null
                ? String.valueOf(request.getOrderScene())
                : firstNonBlank(getExtraConfig(config, "order_scene"), "1");
        params.put("order_scene", orderScene);
        String memberType = getExtraConfig(config, "member_type");
        if (hasText(memberType)) {
            params.put("member_type", memberType.trim());
        }
        String tbAuthId = getExtraConfig(config, "tb_auth_id");
        if (hasText(tbAuthId)) {
            params.put("tb_auth_id", tbAuthId.trim());
        }
        String accessToken = firstNonBlank(getExtraConfig(config, "access_token"), config.getAuthToken());
        if (hasText(accessToken)) {
            params.put("access_token", accessToken);
        }
        return params;
    }

    @Override
    protected List<CpsOrderDTO> parseOrderQueryResponse(JsonNode response) {
        List<CpsOrderDTO> orders = new ArrayList<>();
        JsonNode data = response.path("data");
        if (!data.isArray()) {
            return orders;
        }
        for (JsonNode item : data) {
            Integer tkStatus = firstInt(item, "tk_status");
            orders.add(CpsOrderDTO.builder()
                    .platformCode(getPlatformCode())
                    .vendorCode(getVendorCode())
                    .platformOrderId(firstText(item, "trade_id", "tradeId"))
                    .parentOrderId(firstText(item, "trade_parent_id", "tradeParentId"))
                    .itemId(firstText(item, "item_id", "itemId"))
                    .itemTitle(firstText(item, "item_title", "itemTitle"))
                    .itemPic(normalizeUrl(firstText(item, "item_img", "itemImg")))
                    .itemPrice(firstDecimal(item, "item_price", "itemPrice"))
                    .finalPrice(firstNonZeroDecimal(item, "pay_price", "alipay_total_price", "payPrice", "alipayTotalPrice"))
                    .commissionRate(firstNonZeroDecimal(item, "income_rate", "total_commission_rate", "tk_total_rate", "pub_share_rate"))
                    .commissionAmount(firstNonZeroDecimal(item, "pub_share_fee", "pub_share_pre_fee", "total_commission_fee"))
                    .quantity(firstInt(item, "item_num"))
                    .platformStatus(mapTaobaoTkStatus(tkStatus))
                    .refundTag(firstInt(item, "refund_tag"))
                    .orderTime(firstText(item, "tk_create_time", "tb_create_time", "create_time"))
                    .payTime(firstText(item, "tk_paid_time", "tb_paid_time", "paid_time"))
                    .settleTime(firstText(item, "tk_earning_time", "earning_time"))
                    .platformUpdateTime(firstText(item, "modified_time", "modify_time"))
                    .adzoneId(firstText(item, "adzone_id", "adzoneId"))
                    .specialId(firstText(item, "special_id", "specialId"))
                    .relationId(firstText(item, "relation_id", "relationId"))
                    .extraFields(selectedFields(item, "tk_status", "refund_tag", "tk_order_role",
                            "special_id", "relation_id", "adzone_id", "site_id", "flow_source"))
                    .rawPayload(item.toString())
                    .build());
        }
        return orders;
    }

    // ==================== 连接测试 ====================

    @Override
    protected String getTestConnectionApiPath() {
        return SEARCH_PATH;
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("q", "手机");
        params.put("page_no", 1);
        params.put("page_size", 1);
        return params;
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams(CpsVendorConfig config) {
        Map<String, Object> params = buildTestConnectionParams();
        if (config != null && hasText(config.getDefaultAdzoneId())) {
            params.put("pid", config.getDefaultAdzoneId().trim());
        }
        return params;
    }

    // ==================== 私有解析方法 ====================

    private CpsGoodsItem parseSearchGoodsItem(JsonNode item) {
        JsonNode basic = item.path("item_basic_info");
        JsonNode priceInfo = item.path("price_promotion_info");
        JsonNode publishInfo = item.path("publish_info");
        JsonNode incomeInfo = publishInfo.path("income_info");

        BigDecimal originalPrice = firstDecimal(priceInfo, "zk_final_price", "reserve_price");
        BigDecimal actualPrice = firstDecimal(priceInfo, "final_promotion_price", "zk_final_price");

        BigDecimal couponPrice = null;
        String couponEndTime = null;
        JsonNode promoPaths = priceInfo.path("final_promotion_path_list").path("final_promotion_path_map_data");
        if (promoPaths.isArray() && !promoPaths.isEmpty()) {
            JsonNode firstPromo = promoPaths.get(0);
            couponPrice = firstDecimal(firstPromo, "promotion_fee");
            couponEndTime = formatEpochTime(firstText(firstPromo, "promotion_end_time"));
        }

        BigDecimal commissionRate = firstDecimal(publishInfo, "income_rate");
        if (commissionRate == null) {
            BigDecimal rateBasis = firstDecimal(incomeInfo, "commission_rate");
            if (rateBasis != null) {
                commissionRate = rateBasis.movePointLeft(2);
            }
        }
        BigDecimal commissionAmount = firstDecimal(incomeInfo, "commission_amount");
        String clickUrl = normalizeUrl(firstText(publishInfo, "click_url"));
        String couponShareUrl = normalizeUrl(firstText(publishInfo, "coupon_share_url"));

        return CpsGoodsItem.builder()
                .goodsId(firstText(item, "item_id", "itemId"))
                .platformCode(getPlatformCode())
                .vendorCode(getVendorCode())
                .title(firstText(basic, "title", "short_title"))
                .mainPic(normalizeUrl(firstText(basic, "pict_url", "white_image")))
                .originalPrice(originalPrice)
                .actualPrice(actualPrice != null ? actualPrice : originalPrice)
                .couponPrice(couponPrice)
                .commissionRate(commissionRate)
                .commissionAmount(commissionAmount)
                .monthSales(basic.path("volume").asLong(0L))
                .shopName(firstText(basic, "shop_title"))
                .shopType(basic.path("user_type").asInt(0))
                .itemLink(firstNonBlank(couponShareUrl, clickUrl))
                .brandName(firstText(basic, "brand_name"))
                .categoryName(firstText(basic, "level_one_category_name", "category_name"))
                .couponEndTime(couponEndTime)
                .sellingPoint(firstText(basic, "sub_title", "short_title"))
                .source("dingdanxia:super_search_material")
                .rawPayload(item.toString())
                .build();
    }

    private String convertSortType(Integer sortType) {
        if (sortType == null) {
            return null;
        }
        return switch (sortType) {
            case 1 -> "total_sales_des";
            case 2 -> "final_promotion_price_asc";
            case 3 -> "final_promotion_price_des";
            case 4 -> "tk_rate_des";
            default -> null;
        };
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

}
