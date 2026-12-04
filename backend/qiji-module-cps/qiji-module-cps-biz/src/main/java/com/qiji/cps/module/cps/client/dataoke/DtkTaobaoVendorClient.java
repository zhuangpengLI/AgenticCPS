package com.qiji.cps.module.cps.client.dataoke;

import com.qiji.cps.module.cps.client.CpsVendorCapability;
import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.client.selection.CpsSearchAssistVendorClient;
import com.qiji.cps.module.cps.client.selection.CpsTaobaoSelectionVendorClient;
import com.qiji.cps.module.cps.enums.CpsPlatformCodeEnum;
import com.fasterxml.jackson.databind.JsonNode;
import com.qiji.cps.module.cps.client.CpsCouponInfoVendorClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

/**
 * 大淘客-淘宝供应商客户端
 *
 * <p>通过大淘客开放平台 API 对接淘宝联盟，迁移自 TaobaoPlatformClientAdapter 的业务逻辑。</p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class DtkTaobaoVendorClient extends AbstractDtkVendorClient
        implements CpsTaobaoSelectionVendorClient, CpsSearchAssistVendorClient, CpsCouponInfoVendorClient {

    private static final String PARSE_CONTENT_PATH = "/tb-service/parse-content";
    private static final String COUPON_INFO_PATH = "/dels/taobao/kit/coupon/get-coupon-info";
    private static final String SUPER_CATEGORY_PATH = "/category/get-super-category";
    private static final String HOT_KEYWORDS_PATH = "/category/get-top100";
    private static final String SEARCH_SUGGESTION_PATH = "/goods/search-suggestion";
    private static final String SUPER_SEARCH_PATH = "/goods/list-super-goods";
    private static final String IMAGE_SEARCH_URL = "https://openapiv2.dataoke.com/open-api/goods/search-by-image";
    private static final String SEARCH_MODE_IMAGE = "dataoke_image";
    private static final String SEARCH_MODE_SUPER = "dataoke_super";

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.TAOBAO.getCode();
    }

    @Override
    public Set<CpsVendorCapability> getCapabilities() {
        return EnumSet.of(
                CpsVendorCapability.GOODS_SEARCH,
                CpsVendorCapability.SUPER_SEARCH,
                CpsVendorCapability.IMAGE_SEARCH,
                CpsVendorCapability.CONTENT_PARSE,
                CpsVendorCapability.PROMOTION_LINK,
                CpsVendorCapability.COUPON_QUERY,
                CpsVendorCapability.ORDER_QUERY,
                CpsVendorCapability.SELECTION_LIBRARY,
                CpsVendorCapability.SEARCH_SUGGESTION,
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
                .supportedSearchModes(List.of("keyword", "goods_id", "link_parse", SEARCH_MODE_SUPER, SEARCH_MODE_IMAGE))
                .supportedSortOptions(List.of(
                        CpsGoodsSelectionOption.of("0", "综合"),
                        CpsGoodsSelectionOption.of("1", "月热销"),
                        CpsGoodsSelectionOption.of("2", "券后价升序"),
                        CpsGoodsSelectionOption.of("3", "券后价降序"),
                        CpsGoodsSelectionOption.of("4", "佣金比例"),
                        CpsGoodsSelectionOption.of("5", "领券量"),
                        CpsGoodsSelectionOption.of("6", "最新上架")))
                .supportedFilterKeys(List.of(
                        "priceLowerLimit", "priceUpperLimit", "hasCoupon", "categoryId",
                        "minCommissionRate", "minMonthSales", "couponAmountMin", "couponPriceUpperLimit",
                        "hotRankMin", "couponExpireDays", "shopType", "goodsPerformance",
                        "tmallOnly", "brandOnly", "haitaoOnly", "goldSellerOnly", "tchaoshiOnly",
                        "juhuasuanOnly", "taoqianggouOnly", "inspectedGoodsOnly",
                        "freeshipRemoteDistrict", "commercialOnly", "preSaleOnly"))
                .pageLocalFilterKeys(List.of("minCommissionAmount"))
                .initialFeedStrategies(List.of(
                        CpsGoodsSelectionOption.builder().value("DAILY_EXPLOSIVE").label("大淘客爆品清单").tag("爆").description("高转化每日爆品").build(),
                        CpsGoodsSelectionOption.builder().value("HOT_SALE_RANK").label("各大榜单").tag("榜").description("大淘客官方实时/全天/必推/周期热销榜")
                                .children(List.of(
                                        CpsGoodsSelectionOption.builder().value("RANKING:1").label("实时榜").tag("榜").parentId("HOT_SALE_RANK").level(2).description("实时热销排行（支持分类）").build(),
                                        CpsGoodsSelectionOption.builder().value("RANKING:2").label("全天榜").tag("榜").parentId("HOT_SALE_RANK").level(2).description("全天热销排行（支持分类）").build(),
                                        CpsGoodsSelectionOption.builder().value("RANKING:3").label("热推榜").tag("推").parentId("HOT_SALE_RANK").level(2).description("达人热推排行").build(),
                                        CpsGoodsSelectionOption.builder().value("RANKING:7").label("综合热搜榜").tag("搜").parentId("HOT_SALE_RANK").level(2).description("综合热搜商品排行").build(),
                                        CpsGoodsSelectionOption.builder().value("RANKING:9").label("必推榜").tag("必").parentId("HOT_SALE_RANK").level(2).description("高转化必推商品（带推荐理由）").build(),
                                        CpsGoodsSelectionOption.builder().value("RANKING:11").label("昨日热销榜").tag("热").parentId("HOT_SALE_RANK").level(2).description("昨日销量排行").build(),
                                        CpsGoodsSelectionOption.builder().value("RANKING:12").label("7日热销榜").tag("热").parentId("HOT_SALE_RANK").level(2).description("近7日销量排行").build(),
                                        CpsGoodsSelectionOption.builder().value("RANKING:13").label("30日热销榜").tag("热").parentId("HOT_SALE_RANK").level(2).description("近30日销量排行").build(),
                                        CpsGoodsSelectionOption.builder().value("RANKING:14").label("去年同期热销榜").tag("季").parentId("HOT_SALE_RANK").level(2).description("去年同期季节爆款").build(),
                                        CpsGoodsSelectionOption.builder().value("RANKING:15").label("低价高佣榜").tag("佣").parentId("HOT_SALE_RANK").level(2).description("低价高佣优选商品").build()))
                                .build(),
                        CpsGoodsSelectionOption.builder().value("SCENE_PALLET").label("爆品商品列表").tag("爆").description("大淘客官方场景爆品货盘")
                                .children(List.of(
                                        CpsGoodsSelectionOption.builder().value("SCENE_PALLET:5").label("实时爆单").tag("爆").parentId("SCENE_PALLET").level(2).build(),
                                        CpsGoodsSelectionOption.builder().value("SCENE_PALLET:2").label("淘金币玩法").tag("爆").parentId("SCENE_PALLET").level(2).build(),
                                        CpsGoodsSelectionOption.builder().value("SCENE_PALLET:3").label("红包签到").tag("爆").parentId("SCENE_PALLET").level(2).build(),
                                        CpsGoodsSelectionOption.builder().value("SCENE_PALLET:4").label("首单礼金").tag("爆").parentId("SCENE_PALLET").level(2).build(),
                                        CpsGoodsSelectionOption.builder().value("SCENE_PALLET:6").label("大牛都在推").tag("爆").parentId("SCENE_PALLET").level(2).build(),
                                        CpsGoodsSelectionOption.builder().value("SCENE_PALLET:7").label("社群疯抢").tag("爆").parentId("SCENE_PALLET").level(2).build(),
                                        CpsGoodsSelectionOption.builder().value("SCENE_PALLET:17").label("国家补贴").tag("爆").parentId("SCENE_PALLET").level(2).build(),
                                        CpsGoodsSelectionOption.builder().value("SCENE_PALLET:19").label("好价精选").tag("爆").parentId("SCENE_PALLET").level(2).build()))
                                .build(),
                        CpsGoodsSelectionOption.builder().value("FEATURE_GOODS").label("品牌优选货盘").tag("品").description("高佣品牌严选商品").build(),
                        CpsGoodsSelectionOption.builder().value("NINE_NINE").label("9.9包邮专区").tag("惠").description("高性价比引流爆款").build(),
                        CpsGoodsSelectionOption.builder().value("FRIENDS_CIRCLE").label("朋友圈素材库").tag("推").description("带文案精选好货").build()))
                .supportsNativeInitialFeed(true)
                .supportsVendorRanking(true)
                .supportsHotKeywordsApi(true)
                .supportsSuggestionsApi(true)
                .supportsCategoriesApi(true)
                .supportsImageSearch(true)
                .supportsSuperSearch(true)
                .capabilityDesc("大淘客淘宝支持精准搜索、超级搜索扩召回、搜图、实时联想词、热搜榜与全量淘系高级筛选")
                .build();
    }

    // ==================== 商品搜索 ====================

    @Override
    public CpsGoodsSearchResult searchGoods(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        if (SEARCH_MODE_IMAGE.equals(request.getSearchMode())) {
            return searchGoodsByImage(request, config);
        }
        if (SEARCH_MODE_SUPER.equals(request.getSearchMode())) {
            return searchSuperGoods(request, config);
        }
        return super.searchGoods(request, config);
    }

    @Override
    protected String getSearchApiPath() {
        return "/goods/get-dtk-search-goods";
    }

    @Override
    protected Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        if (hasText(request.getKeyword())) {
            params.put("keyWords", request.getKeyword().trim());
        }
        String pageId = hasText(request.getPageId())
                ? request.getPageId().trim()
                : String.valueOf(request.getPageNo() == null ? 1 : request.getPageNo());
        params.put("pageId", pageId);
        params.put("pageSize", request.getPageSize() == null ? 20 : request.getPageSize());
        if (request.getSortType() != null && request.getSortType() > 0) {
            params.put("sort", convertSortType(request.getSortType()));
        } else if (hasText(request.getGoodsPerformance())) {
            params.put("sort", convertGoodsPerformanceSort(request.getGoodsPerformance()));
        } else if (request.getSortType() != null) {
            params.put("sort", convertSortType(request.getSortType()));
        }
        if (hasText(request.getShopType())) {
            switch (request.getShopType().trim().toLowerCase(Locale.ROOT)) {
                case "tmall" -> params.put("tmall", 1);
                case "tchaoshi" -> params.put("tchaoshi", 1);
                case "gold" -> params.put("goldSeller", 1);
                default -> {
                    // taobao or default does not restrict to tmall
                }
            }
        }
        if (request.getPriceLowerLimit() != null) {
            params.put("priceLowerLimit", request.getPriceLowerLimit());
        }
        if (request.getPriceUpperLimit() != null) {
            params.put("priceUpperLimit", request.getPriceUpperLimit());
        }
        if (request.getHasCoupon() != null) {
            params.put("hasCoupon", request.getHasCoupon());
        }
        if (hasText(request.getCategoryId()) && !"0".equals(request.getCategoryId().trim())) {
            params.put("cids", request.getCategoryId().trim());
        }
        if (hasText(request.getSubCategoryId()) && !"0".equals(request.getSubCategoryId().trim())) {
            String trimmedSubCid = request.getSubCategoryId().trim();
            if (trimmedSubCid.matches("^\\d+$")) {
                params.put("subcid", Integer.valueOf(trimmedSubCid));
            }
        }
        if (request.getMinCommissionRate() != null) {
            params.put("commissionRateLowerLimit", request.getMinCommissionRate());
        }
        if (request.getMinMonthSales() != null) {
            params.put("monthSalesLowerLimit", request.getMinMonthSales());
        }
        if (request.getCouponAmountMin() != null) {
            params.put("couponPriceLowerLimit", request.getCouponAmountMin());
        }
        if (request.getCouponPriceUpperLimit() != null) {
            params.put("couponPriceUpperLimit", request.getCouponPriceUpperLimit());
        }
        if (request.getHotRankMin() != null) {
            params.put("hotRankLowerLimit", request.getHotRankMin());
        }
        if (request.getCouponExpireDays() != null) {
            params.put("couponExpireDays", request.getCouponExpireDays());
        }
        if (Boolean.TRUE.equals(request.getJuhuasuanOnly())) {
            params.put("juHuaSuan", 1);
        }
        if (Boolean.TRUE.equals(request.getTaoqianggouOnly())) {
            params.put("taoQiangGou", 1);
        }
        if (Boolean.TRUE.equals(request.getTmallOnly())) {
            params.put("tmall", 1);
        }
        if (Boolean.TRUE.equals(request.getTchaoshiOnly())) {
            params.put("tchaoshi", 1);
        }
        if (Boolean.TRUE.equals(request.getGoldSellerOnly())) {
            params.put("goldSeller", 1);
        }
        if (Boolean.TRUE.equals(request.getBrandOnly())) {
            params.put("brand", 1);
        }
        if (Boolean.TRUE.equals(request.getHaitaoOnly())) {
            params.put("haitao", 1);
        }
        if (Boolean.TRUE.equals(request.getCommercialOnly())) {
            params.put("directCommissionType", 3);
        }
        if (Boolean.TRUE.equals(request.getPreSaleOnly())) {
            params.put("pre", 1);
        }
        if (Boolean.TRUE.equals(request.getFreeshipRemoteDistrict())) {
            params.put("freeshipRemoteDistrict", 1);
        }
        if (Boolean.TRUE.equals(request.getInspectedGoodsOnly())) {
            params.put("inspectedGoods", 1);
        }
        params.put("version", "v2.1.2");
        return params;
    }

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode response, CpsGoodsSearchRequest request) {
        JsonNode data = response.path("data");
        JsonNode list = data.path("list");
        List<CpsGoodsItem> goodsList = new ArrayList<>();
        if (list.isArray()) {
            for (JsonNode item : list) {
                goodsList.add(parseTaobaoGoodsItem(item));
            }
        }
        Long parsedTotal = parseLong(data, "totalNum", "totalCount", "total");
        long totalCount = parsedTotal != null ? parsedTotal : -1L;
        String nextPageId = firstText(data, "pageId");
        return CpsGoodsSearchResult.builder()
                .list(goodsList)
                .total(totalCount)
                .nextPageId(nextPageId)
                .pageNo(request.getPageNo())
                .pageSize(request.getPageSize())
                .build();
    }

    private CpsGoodsSearchResult searchGoodsByImage(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        if (!hasText(request.getImageBase64())) {
            return buildEmptyResult(request);
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("version", "v1.0.0");
        params.put("img_base64", request.getImageBase64());
        JsonNode response = unwrapResponse(executePostRequest(IMAGE_SEARCH_URL, params, config));
        if (response == null || !isSuccessResponse(response)) {
            log.warn("[{}:{}] 图片搜商品失败: {}", getVendorCode(), getPlatformCode(), response);
            return buildEmptyResult(request);
        }
        JsonNode data = response.path("data");
        JsonNode list = data.isArray() ? data : data.path("list");
        List<CpsGoodsItem> goodsList = new ArrayList<>();
        if (list.isArray()) {
            for (JsonNode item : list) {
                goodsList.add(parseTaobaoGoodsItem(item));
            }
        } else if (data.isObject() && hasText(firstText(data, "goodsId", "id", "goodsSign"))) {
            goodsList.add(parseTaobaoGoodsItem(data));
        }
        return CpsGoodsSearchResult.builder()
                .list(goodsList)
                .total((long) goodsList.size())
                .pageNo(request.getPageNo())
                .pageSize(request.getPageSize())
                .build();
    }

    /**
     * 大淘客超级搜索（大淘客商品库 + 淘宝联盟全网广度召回）.
     */
    private CpsGoodsSearchResult searchSuperGoods(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> params = buildSuperSearchParams(request);
        JsonNode response = executeRequest(SUPER_SEARCH_PATH, params, config);
        if (response == null || !isSuccessResponse(response)) {
            log.warn("[{}:{}] 超级搜索失败: {}", getVendorCode(), getPlatformCode(), response);
            return buildEmptyResult(request);
        }
        CpsGoodsSearchResult result = parseSearchResponse(response, request);
        if (result != null && result.getList() != null) {
            result.getList().forEach(item -> item.setSource("大淘客超级搜索"));
        }
        return result;
    }

    public Map<String, Object> buildSuperSearchParams(CpsGoodsSearchRequest request) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("type", 0); // 0-综合结果（大淘客+联盟）
        params.put("keyWords", firstNonBlank(request.getKeyword(), request.getCategoryName()));
        params.put("pageId", String.valueOf(request.getPageNo() == null ? 1 : request.getPageNo()));
        params.put("pageSize", request.getPageSize() == null ? 20 : request.getPageSize());
        if (Boolean.TRUE.equals(request.getTmallOnly()) || "tmall".equalsIgnoreCase(request.getShopType())) {
            params.put("tmall", 1);
        }
        if (Boolean.TRUE.equals(request.getHaitaoOnly())) {
            params.put("haitao", 1);
        }
        if (request.getHasCoupon() != null) {
            params.put("hasCoupon", request.getHasCoupon());
        }
        if (request.getSortType() != null) {
            params.put("sort", convertSuperSearchSortType(request.getSortType()));
        }
        if (request.getPriceLowerLimit() != null) {
            params.put("priceLowerLimit", request.getPriceLowerLimit());
        }
        if (request.getPriceUpperLimit() != null) {
            params.put("priceUpperLimit", request.getPriceUpperLimit());
        }
        if (request.getMinCommissionRate() != null) {
            params.put("commissionRateLowerLimit", request.getMinCommissionRate());
        }
        if (request.getMinMonthSales() != null) {
            params.put("monthSalesLowerLimit", request.getMinMonthSales());
        }
        params.put("version", "v1.3.0");
        return params;
    }

    private String convertSuperSearchSortType(Integer sortType) {
        if (sortType == null) {
            return "total_sales_des";
        }
        return switch (sortType) {
            case 1 -> "total_sales_des";
            case 2 -> "price_asc";
            case 3 -> "price_des";
            case 4 -> "tk_rate_des";
            default -> "total_sales_des";
        };
    }

    private String convertGoodsPerformanceSort(String goodsPerformance) {
        return switch (goodsPerformance.trim().toLowerCase(Locale.ROOT)) {
            case "coupon" -> "3";
            case "new" -> "1";
            case "daily", "two_hours", "promoter", "community" -> "2";
            default -> "0";
        };
    }

    // ==================== 推广转链 ====================

    @Override
    protected String getPromotionLinkApiPath() {
        return "/tb-service/get-privilege-link";
    }

    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("goodsId", request.getGoodsId());
        params.put("version", "v1.3.1");
        if (request.getAdzoneId() != null) {
            params.put("pid", request.getAdzoneId());
        }
        String configuredChannelId = firstNonBlankExtraConfig(getExtraConfig(config, "channelId"), getExtraConfig(config, "relationId"));
        String channelId = firstNonBlankExtraConfig(request.getRelationId(), request.getChannelId(), configuredChannelId);
        if (channelId != null) {
            params.put("channelId", channelId);
        }
        if (hasText(request.getSpecialId())) {
            params.put("specialId", request.getSpecialId());
        }
        if (request.getExternalId() != null) {
            params.put("externalId", request.getExternalId());
        }
        return params;
    }

    @Override
    public CpsPromotionLinkResult generatePromotionLink(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        if (!hasText(request.getOriginalContent())) {
            return super.generatePromotionLink(request, config);
        }
        try {
            Map<String, Object> params = buildUniversalTransferParams(request);
            JsonNode response = executeRequest(PARSE_CONTENT_PATH, params, config);
            if (response == null || !isSuccessResponse(response)) {
                // 大淘客文档注明万能解析偶发失败时可重试一次；仅做一次有界重试。
                response = executeRequest(PARSE_CONTENT_PATH, params, config);
            }
            if (response == null || !isSuccessResponse(response)) {
                return rejectPromotionLink(request, response);
            }
            CpsPromotionLinkResult result = parseUniversalPromotionLinkResponse(response);
            if (!hasPromotionMaterial(result)) {
                log.warn("[dataoke:taobao] 万能转链未返回推广素材: goodsId={}", request.getGoodsId());
                return null;
            }
            return result;
        } catch (com.qiji.cps.module.cps.client.CpsVendorException e) {
            throw e;
        } catch (Exception e) {
            log.error("[dataoke:taobao] 万能转链异常: type={}", e.getClass().getSimpleName());
            return null;
        }
    }

    private Map<String, Object> buildUniversalTransferParams(CpsPromotionLinkRequest request) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("version", "v1.0.0");
        params.put("content", request.getOriginalContent());
        if (hasText(request.getAdzoneId())) {
            params.put("pid", request.getAdzoneId());
        }
        if (hasText(request.getChannelId())) {
            params.put("channelId", request.getChannelId());
        }
        if (hasText(request.getSpecialId())) {
            params.put("specialId", request.getSpecialId());
        }
        return params;
    }

    private CpsPromotionLinkResult parseUniversalPromotionLinkResponse(JsonNode response) {
        JsonNode data = response.path("data");
        return CpsPromotionLinkResult.builder()
                .shortUrl(firstText(data, "shortUrl", "couponShortUrl", "cpsShortUrl", "cpsSuperedShortUrl"))
                .longUrl(firstText(data, "cpsLongUrl", "couponLongUrl", "cpsSuperedLongUrl", "originUrl"))
                .tpwd(firstText(data, "shortTpwd", "cpsFullTpwd", "cpsShortTpwd",
                        "couponShortTpwd", "couponLongTpwd"))
                .commissionRate(parseDecimal(data, "commissionRate", "maxCommissionRate"))
                .commissionAmount(parseDecimal(data, "commissionAmount"))
                .actualPrice(parseDecimal(data, "actualPrice", "price"))
                .couponInfo(firstText(data, "couponInfo"))
                .rawPayload(response.toString())
                .build();
    }

    private boolean hasPromotionMaterial(CpsPromotionLinkResult result) {
        return result != null && (hasText(result.getShortUrl()) || hasText(result.getLongUrl())
                || hasText(result.getTpwd()));
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode response) {
        JsonNode data = response.path("data");
        java.math.BigDecimal actualPrice = parseDecimal(data, "actualPrice", "originalPrice");
        java.math.BigDecimal commissionRate = parseDecimal(data, "maxCommissionRate", "commissionRate", "minCommissionRate");
        java.math.BigDecimal commissionAmount = parseDecimal(data, "commissionAmount");
        if (commissionAmount == null && actualPrice != null && commissionRate != null) {
            commissionAmount = actualPrice.multiply(commissionRate)
                    .divide(java.math.BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);
        }
        return CpsPromotionLinkResult.builder()
                .shortUrl(firstText(data, "shortUrl"))
                .longUrl(firstText(data, "couponClickUrl", "itemUrl"))
                .tpwd(firstText(data, "tpwd", "longTpwd"))
                .couponInfo(firstText(data, "couponInfo"))
                .commissionRate(commissionRate)
                .commissionAmount(commissionAmount)
                .actualPrice(actualPrice)
                .build();
    }

    @Override
    public CpsContentParseResult parseContent(CpsContentParseRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("version", "v1.0.0");
        params.put("content", request.getOriginalContent());

        JsonNode response = executeRequest(PARSE_CONTENT_PATH, params, config);
        if (response == null || !isSuccessResponse(response)) {
            return CpsContentParseResult.unsupported("PARSE_FAILED", parseFailureMessage(response));
        }

        JsonNode data = response.path("data");
        String goodsId = firstText(data, "goodsId", "itemId");
        if (!hasText(goodsId)) {
            return CpsContentParseResult.unsupported("PARSE_NO_GOODS_ID", "大淘客未解析出商品ID");
        }
        JsonNode originInfo = data.path("originInfo");
        String title = firstNonBlank(firstText(data, "itemName", "title", "dtitle", "name", "goodsName"),
                originInfo.path("title").asText(null));
        return CpsContentParseResult.builder()
                .supported(true)
                .goodsId(goodsId)
                .itemLink(firstText(data, "originUrl", "itemLink"))
                .title(title)
                .build();
    }

    private String parseFailureMessage(JsonNode response) {
        String msg = response == null ? null : response.path("msg").asText(null);
        return hasText(msg) ? msg : "大淘客万能解析失败，请检查口令或链接是否有效";
    }

    // ==================== 订单查询 ====================

    @Override
    protected String getOrderQueryApiPath() {
        return "/tb-service/get-order-details";
    }

    @Override
    public List<CpsOrderDTO> queryOrders(CpsOrderQueryRequest request, CpsVendorConfig config) {
        List<CpsOrderDTO> orders = super.queryOrders(request, config);
        applyOrderScene(request, orders);
        return orders;
    }

    @Override
    public CpsOrderPageResult queryOrderPage(CpsOrderQueryRequest request, CpsVendorConfig config) {
        CpsOrderPageResult result = super.queryOrderPage(request, config);
        applyOrderScene(request, result.getItems());
        return result;
    }

    private void applyOrderScene(CpsOrderQueryRequest request, List<CpsOrderDTO> orders) {
        if (orders != null && request != null && request.getOrderScene() != null) {
            orders.forEach(order -> {
                if (order.getOrderScene() == null) {
                    order.setOrderScene(request.getOrderScene());
                }
            });
        }
    }

    @Override
    protected Map<String, Object> buildOrderQueryParams(CpsOrderQueryRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("queryType", request.getQueryType());
        params.put("startTime", request.getStartTime());
        params.put("endTime", request.getEndTime());
        params.put("pageSize", request.getPageSize());
        params.put("pageNo", request.getPageNo());
        params.put("version", "v1.0.0");
        if (request.getOrderStatus() != null) {
            params.put("tkStatus", request.getOrderStatus());
        }
        if (request.getPositionIndex() != null) {
            params.put("positionIndex", request.getPositionIndex());
            params.put("jumpType", 1);
        }
        if (request.getOrderScene() != null) {
            params.put("orderScene", request.getOrderScene());
        }
        return params;
    }

    @Override
    protected List<CpsOrderDTO> parseOrderQueryResponse(JsonNode response) {
        List<CpsOrderDTO> orders = new ArrayList<>();
        JsonNode data = response.path("data");
        JsonNode results = data.path("results");
        JsonNode items = results.path("publisher_order_dto");
        String nextPositionIndex = data.path("positionIndex").asText(null);

        if (items.isArray()) {
            for (JsonNode item : items) {
                orders.add(parseTaobaoOrder(item, nextPositionIndex));
            }
        }
        return orders;
    }

    // ==================== 连接测试 ====================

    @Override
    protected String getTestConnectionApiPath() {
        return SUPER_CATEGORY_PATH;
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("version", "v1.1.0");
        return params;
    }

    @Override
    public CpsCouponInfo queryCouponInfo(String content, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("version", "v1.0.0");
        params.put("content", content);

        JsonNode response = executeRequest(COUPON_INFO_PATH, params, config);
        if (response == null || !isSuccessResponse(response)) {
            log.warn("[{}:{}] query coupon info failed: {}", getVendorCode(), getPlatformCode(), response);
            return null;
        }
        JsonNode data = response.path("data");
        return CpsCouponInfo.builder()
                .couponId(firstText(data, "couponId", "coupon_id", "activityId", "activity_id"))
                .couponLink(firstText(data, "couponLink", "coupon_link", "couponUrl", "coupon_url"))
                .couponAmount(parseDecimal(data, "couponAmount", "coupon_amount", "couponMoney", "coupon_money"))
                .couponConditions(parseDecimal(data, "couponConditions", "coupon_conditions",
                        "couponCondition", "coupon_condition", "couponStartFee", "coupon_start_fee"))
                .couponTotalNum(parseLong(data, "couponTotalNum", "coupon_total_num"))
                .couponRemainNum(parseLong(data, "couponRemainNum", "coupon_remain_num",
                        "couponSurplusNum", "coupon_surplus_num"))
                .couponReceiveNum(parseLong(data, "couponReceiveNum", "coupon_receive_num",
                        "couponUseNum", "coupon_use_num"))
                .couponStartTime(firstText(data, "couponStartTime", "coupon_start_time"))
                .couponEndTime(firstText(data, "couponEndTime", "coupon_end_time"))
                .build();
    }

    @Override
    public List<CpsGoodsSelectionOption> fetchCategories(CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("version", "v1.1.0");
        JsonNode response = executeRequest(SUPER_CATEGORY_PATH, params, config);
        if (response == null || !isSuccessResponse(response)) {
            return Collections.emptyList();
        }
        return parseCategoryOptions(response.path("data"));
    }

    @Override
    public CpsGoodsSelectionMeta getSelectionMeta(CpsVendorConfig config) {
        return CpsGoodsSelectionMeta.builder()
                .categories(fetchCategories(config))
                .metaSource(getVendorCode())
                .build();
    }

    @Override
    public List<CpsGoodsSelectionOption> getHotKeywords(Integer type, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("version", "v1.0.1");
        params.put("type", type == null ? 1 : type);
        JsonNode response = executeRequest(HOT_KEYWORDS_PATH, params, config);
        if (response == null || !isSuccessResponse(response)) {
            return Collections.emptyList();
        }
        JsonNode hotWords = response.path("data").path("hotWords");
        if (!hotWords.isArray()) {
            return Collections.emptyList();
        }
        List<CpsGoodsSelectionOption> result = new ArrayList<>();
        for (JsonNode item : hotWords) {
            String keyword = item.asText(null);
            if (hasText(keyword)) {
                result.add(CpsGoodsSelectionOption.of(keyword, keyword));
            }
        }
        return result;
    }

    @Override
    public List<CpsGoodsSelectionOption> suggestKeywords(String keyword, Integer type, CpsVendorConfig config) {
        if (!hasText(keyword)) {
            return Collections.emptyList();
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("version", "v1.0.2");
        params.put("keyWords", keyword);
        params.put("type", type == null ? 1 : type);
        JsonNode response = executeRequest(SEARCH_SUGGESTION_PATH, params, config);
        if (response == null || !isSuccessResponse(response)) {
            return Collections.emptyList();
        }
        JsonNode data = response.path("data");
        if (!data.isArray()) {
            return Collections.emptyList();
        }
        List<CpsGoodsSelectionOption> result = new ArrayList<>();
        for (JsonNode item : data) {
            String kw = firstText(item, "kw", "keyword", "word");
            if (!hasText(kw)) {
                continue;
            }
            long total = item.path("total").asLong(-1);
            String description = total >= 0 ? total + " 个商品" : null;
            result.add(CpsGoodsSelectionOption.builder()
                    .value(kw)
                    .label(kw)
                    .description(description)
                    .build());
        }
        return result;
    }

    // ==================== 私有方法 ====================

    private CpsGoodsItem parseTaobaoGoodsItem(JsonNode item) {
        return CpsGoodsItem.builder()
                .goodsId(item.path("goodsId").asText(null))
                .platformCode(getPlatformCode())
                .title(item.path("title").asText(null))
                .mainPic(item.path("mainPic").asText(null))
                .originalPrice(parseDecimal(item, "originalPrice"))
                .actualPrice(parseDecimal(item, "actualPrice"))
                .couponPrice(parseDecimal(item, "couponPrice"))
                .couponConditions(parseDecimal(item, "couponConditions"))
                .couponTotalNum(parseLong(item, "couponTotalNum", "coupon_total_num"))
                .couponRemainNum(parseLong(item, "couponRemainNum", "couponRemainCount", "coupon_remain_num"))
                .couponReceiveNum(parseLong(item, "couponReceiveNum", "coupon_receive_num"))
                .commissionRate(parseDecimal(item, "commissionRate"))
                .commissionAmount(parseCommissionAmount(item))
                .monthSales(item.path("monthSales").asLong(0))
                .shopName(item.path("shopName").asText(null))
                .shopType(item.path("shopType").asInt(0))
                .itemLink(item.path("itemLink").asText(null))
                .goodsSign(firstText(item, "goodsSign", "sign"))
                .brandName(item.path("brandName").asText(null))
                .vendorCode(getVendorCode())
                .source("大淘客")
                .activityTag(firstText(item, "activityType", "activityTag", "marketingTag"))
                .categoryName(firstText(item, "cidName", "categoryName", "subcidName"))
                .couponEndTime(firstText(item, "couponEndTime", "couponEndTimeStr"))
                .couponStartTime(firstText(item, "couponStartTime", "couponStartTimeStr"))
                .rankTag(firstText(item, "ranking", "rankTag"))
                .sellingPoint(firstText(item, "desc", "marketingMainPic", "dtitle"))
                .build();
    }

    private BigDecimal parseCommissionAmount(JsonNode item) {
        BigDecimal actualPrice = parseDecimal(item, "actualPrice");
        BigDecimal commissionRate = parseDecimal(item, "commissionRate");
        if (actualPrice == null || commissionRate == null) {
            return parseDecimal(item, "commissionAmount", "commission");
        }
        return actualPrice.multiply(commissionRate).divide(new BigDecimal("100"), 2, java.math.RoundingMode.HALF_UP);
    }

    private CpsOrderDTO parseTaobaoOrder(JsonNode item, String nextPositionIndex) {
        int tkStatus = item.path("tk_status").asInt(-1);
        String specialId = firstText(item, "special_id", "specialId");
        String relationId = firstText(item, "relation_id", "relationId");
        Map<String, Object> extraFields = new LinkedHashMap<>();
        putIfHasText(extraFields, "specialId", specialId);
        putIfHasText(extraFields, "relationId", relationId);
        putIfHasText(extraFields, "rawTkStatus", String.valueOf(tkStatus));
        return CpsOrderDTO.builder()
                .platformCode(getPlatformCode())
                .platformOrderId(item.path("trade_id").asText(null))
                .parentOrderId(item.path("trade_parent_id").asText(null))
                .itemId(item.path("item_id").asText(null))
                .itemTitle(item.path("item_title").asText(null))
                .itemPic(item.path("item_img").asText(null))
                .itemPrice(firstDecimal(item, "item_price", "auction_price", "itemPrice"))
                .finalPrice(firstNonZeroDecimal(item, "pay_price", "alipay_total_price", "payPrice", "alipayTotalPrice"))
                .commissionRate(firstNonZeroDecimal(item, "total_commission_rate", "pub_share_rate", "commission_rate", "pubShareRate"))
                .commissionAmount(firstNonZeroDecimal(item, "pub_share_fee", "pub_share_pre_fee", "pubShareFee", "pubSharePreFee", "commission"))
                .quantity(item.path("item_num").asInt(1))
                .platformStatus(mapTaobaoTkStatus(tkStatus))
                .orderTime(item.path("tk_create_time").asText(null))
                .payTime(item.path("tk_paid_time").asText(null))
                .receiveTime(firstText(item, "tb_deposit_time", "tk_deposit_time", "confirm_receipt_time"))
                .settleTime(firstText(item, "tk_earning_time", "earning_time", "settle_time"))
                .adzoneId(item.path("adzone_id").asText(null))
                .externalId(firstText(item, "external_id", "externalId"))
                .specialId(specialId)
                .relationId(relationId)
                .orderScene(parseInteger(item, "order_scene", "orderScene"))
                .refundTag(item.path("refund_tag").asInt(0))
                .nextPositionIndex(nextPositionIndex)
                .extraFields(extraFields)
                .build();
    }

    private int mapTaobaoTkStatus(int tkStatus) {
        return switch (tkStatus) {
            case 12 -> 1; // 已付款
            case 14 -> 2; // 已收货/订单成功
            case 3 -> 3;  // 已结算
            case 13 -> -1; // 已失效
            default -> tkStatus;
        };
    }

    private BigDecimal firstNonZeroDecimal(JsonNode item, String... fieldNames) {
        BigDecimal first = null;
        for (String fieldName : fieldNames) {
            BigDecimal value = parseDecimal(item, fieldName);
            if (value == null) {
                continue;
            }
            if (first == null) {
                first = value;
            }
            if (value.compareTo(BigDecimal.ZERO) > 0) {
                return value;
            }
        }
        return first;
    }

    private BigDecimal firstDecimal(JsonNode item, String... fieldNames) {
        for (String fieldName : fieldNames) {
            BigDecimal value = parseDecimal(item, fieldName);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private void putIfHasText(Map<String, Object> target, String key, String value) {
        if (hasText(value)) {
            target.put(key, value);
        }
    }

    private String convertSortType(Integer sortType) {
        return switch (sortType) {
            case 1 -> "2";  // 销量降序
            case 2 -> "6";  // 价格升序
            case 3 -> "5";  // 价格降序
            case 4 -> "4";  // 佣金率降序
            case 5 -> "3";  // 领券量降序
            case 6 -> "1";  // 最新上架
            default -> "0"; // 综合排序
        };
    }

    private List<CpsGoodsSelectionOption> parseCategoryOptions(JsonNode data) {
        List<CpsGoodsSelectionOption> options = new ArrayList<>();
        if (data == null || data.isMissingNode() || data.isNull()) {
            return options;
        }
        JsonNode list = data.isArray() ? data : firstArray(data, "list", "categories", "data");
        if (list == null || !list.isArray()) {
            return options;
        }
        boolean hasAll = false;
        for (JsonNode item : list) {
            String value = firstText(item, "cid", "cids", "id");
            String label = firstText(item, "cname", "name", "label");
            if (!hasText(value) || !hasText(label)) {
                continue;
            }
            if ("0".equals(value.trim())) {
                hasAll = true;
            }
            String imageUrl = firstText(item, "cpic", "pic", "icon", "imageUrl");
            List<CpsGoodsSelectionOption> children = parseSubCategoryOptions(value,
                    firstArray(item, "subcategories", "subCategories", "children", "list"));
            options.add(CpsGoodsSelectionOption.builder()
                    .value(value.trim())
                    .label(label.trim())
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

    private List<CpsGoodsSelectionOption> parseSubCategoryOptions(String parentCid, JsonNode subList) {
        if (subList == null || !subList.isArray()) {
            return Collections.emptyList();
        }
        List<CpsGoodsSelectionOption> children = new ArrayList<>();
        for (JsonNode sub : subList) {
            String subVal = firstText(sub, "subcid", "cid", "id");
            String subLabel = firstText(sub, "scname", "cname", "name", "label");
            if (!hasText(subVal) || !hasText(subLabel)) {
                continue;
            }
            children.add(CpsGoodsSelectionOption.builder()
                    .value(subVal.trim())
                    .label(subLabel.trim())
                    .imageUrl(firstText(sub, "scpic", "cpic", "pic", "icon", "imageUrl"))
                    .parentId(parentCid)
                    .level(2)
                    .queryType("subcid")
                    .build());
        }
        return children;
    }

    private JsonNode firstArray(JsonNode node, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode value = node.path(fieldName);
            if (value.isArray()) {
                return value;
            }
        }
        return null;
    }

    private String firstText(JsonNode node, String... fieldNames) {
        for (String fieldName : fieldNames) {
            String value = node.path(fieldName).asText(null);
            if (hasText(value)) {
                return value;
            }
        }
        return null;
    }

    private BigDecimal parseDecimal(JsonNode node, String... fieldNames) {
        for (String fieldName : fieldNames) {
            BigDecimal value = parseDecimal(node, fieldName);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private Long parseLong(JsonNode node, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode value = node.path(fieldName);
            if (value.isMissingNode() || value.isNull()) {
                continue;
            }
            try {
                return Long.valueOf(value.asText());
            } catch (Exception ignored) {
                // Try the next known alias.
            }
        }
        return null;
    }

    private Integer parseInteger(JsonNode node, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode value = node.path(fieldName);
            if (value.isMissingNode() || value.isNull()) {
                continue;
            }
            try {
                return Integer.valueOf(value.asText());
            } catch (Exception ignored) {
                // Try the next known alias.
            }
        }
        return null;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (hasText(value)) {
                return value;
            }
        }
        return null;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

}
