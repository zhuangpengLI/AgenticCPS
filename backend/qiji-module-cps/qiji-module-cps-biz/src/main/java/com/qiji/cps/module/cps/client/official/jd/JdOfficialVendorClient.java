package com.qiji.cps.module.cps.client.official.jd;

import com.fasterxml.jackson.databind.JsonNode;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSelectionOption;
import com.qiji.cps.module.cps.client.dto.CpsVendorSearchCapabilityProfile;
import com.jd.open.api.sdk.DefaultJdClient;
import com.jd.open.api.sdk.JdClient;
import com.jd.open.api.sdk.domain.kplunion.ActivityService.request.query.ActivityReq;
import com.jd.open.api.sdk.domain.kplunion.ActivityService.response.query.ActivityResp;
import com.jd.open.api.sdk.domain.kplunion.ActivityService.response.query.Image;
import com.jd.open.api.sdk.domain.kplunion.ActivityService.response.query.QueryResult;
import com.jd.open.api.sdk.domain.kplunion.CategoryService.request.get.CategoryReq;
import com.jd.open.api.sdk.domain.kplunion.GoodsService.request.query.GoodsReq;
import com.jd.open.api.sdk.domain.kplunion.GoodsService.request.query.JFGoodsReq;
import com.jd.open.api.sdk.domain.kplunion.GoodsService.request.query.RecommendGoodsReq;
import com.jd.open.api.sdk.domain.kplunion.OrderService.request.query.OrderRowReq;
import com.jd.open.api.sdk.domain.kplunion.OrderService.request.query.BonusOrderReq;
import com.jd.open.api.sdk.domain.kplunion.ChannelService.request.get.ChannelRelationGetReq;
import com.jd.open.api.sdk.domain.kplunion.UserService.request.get.PidReq;
import com.jd.open.api.sdk.domain.kplunion.promotioncommon.PromotionService.request.get.PromotionCodeReq;
import com.jd.open.api.sdk.request.kplunion.UnionOpenActivityQueryRequest;
import com.jd.open.api.sdk.request.kplunion.UnionOpenCategoryGoodsGetRequest;
import com.jd.open.api.sdk.request.kplunion.UnionOpenCouponQueryRequest;
import com.jd.open.api.sdk.request.kplunion.UnionOpenGoodsJingfenQueryRequest;
import com.jd.open.api.sdk.request.kplunion.UnionOpenGoodsQueryRequest;
import com.jd.open.api.sdk.request.kplunion.UnionOpenGoodsRecommendQueryRequest;
import com.jd.open.api.sdk.request.kplunion.UnionOpenOrderRowQueryRequest;
import com.jd.open.api.sdk.request.kplunion.UnionOpenOrderBonusQueryRequest;
import com.jd.open.api.sdk.request.kplunion.UnionOpenChannelRelationGetRequest;
import com.jd.open.api.sdk.request.kplunion.UnionOpenPositionCreateRequest;
import com.jd.open.api.sdk.request.kplunion.UnionOpenPositionQueryRequest;
import com.jd.open.api.sdk.request.kplunion.UnionOpenUserPidGetRequest;
import com.jd.open.api.sdk.request.kplunion.UnionOpenPromotionBysubunionidGetRequest;
import com.jd.open.api.sdk.request.kplunion.UnionOpenPromotionByunionidGetRequest;
import com.jd.open.api.sdk.request.kplunion.UnionOpenPromotionCommonGetRequest;
import com.jd.open.api.sdk.request.kplunion.UnionOpenCouponGiftGetRequest;
import com.jd.open.api.sdk.request.kplunion.UnionOpenCouponGiftStopRequest;
import com.jd.open.api.sdk.request.kplunion.UnionOpenStatisticsGiftcouponQueryRequest;
import com.jd.open.api.sdk.request.kplunion.UnionOpenStatisticsRedpacketQueryRequest;
import com.jd.open.api.sdk.request.kplunion.UnionOpenStatisticsPromotionQueryRequest;
import com.jd.open.api.sdk.response.kplunion.UnionOpenActivityQueryResponse;
import com.jd.open.api.sdk.response.kplunion.UnionOpenGoodsQueryResponse;
import com.jd.open.api.sdk.response.kplunion.UnionOpenOrderRowQueryResponse;
import com.jd.open.api.sdk.response.kplunion.UnionOpenPromotionCommonGetResponse;
import com.qiji.cps.module.cps.client.CpsCouponInfoVendorClient;
import com.qiji.cps.module.cps.client.CpsThirdPartyActivityVendorClient;
import com.qiji.cps.module.cps.client.CpsVendorCapability;
import com.qiji.cps.module.cps.client.CpsVendorConfigField;
import com.qiji.cps.module.cps.client.CpsVendorConfigSchema;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.common.AbstractOfficialVendorClient;
import com.qiji.cps.module.cps.client.dto.CpsCouponInfo;
import com.qiji.cps.module.cps.client.dto.CpsGoodsItem;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSearchResult;
import com.qiji.cps.module.cps.client.dto.CpsOrderDTO;
import com.qiji.cps.module.cps.client.dto.CpsOrderPageResult;
import com.qiji.cps.module.cps.client.dto.CpsOrderQueryRequest;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkRequest;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkResult;
import com.qiji.cps.module.cps.client.dto.CpsThirdPartyActivity;
import com.qiji.cps.module.cps.client.dto.CpsThirdPartyActivityRequest;
import com.qiji.cps.module.cps.client.dto.CpsThirdPartyApiCategory;
import com.qiji.cps.module.cps.client.dto.CpsThirdPartyPage;
import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import com.qiji.cps.module.cps.enums.CpsPlatformCodeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 京东联盟开放平台官方 Java SDK 客户端。 */
@Slf4j
@Component
public class JdOfficialVendorClient extends AbstractOfficialVendorClient
        implements CpsCouponInfoVendorClient, JdOfficialManagementClient, JdOfficialExtendedClient,
                   CpsThirdPartyActivityVendorClient {

    /** SDK 的 JSON 解析器要求 JOS 路由以 routerjson 结尾。 */
    private static final String DEFAULT_API_BASE_URL = "https://api.jd.com/routerjson";
    private static final String GOODS_JINGFEN_API = "jd.union.open.goods.jingfen.query";
    private static final String GOODS_RECOMMEND_API = "jd.union.open.goods.recommend.query";
    private static final String CATEGORY_GOODS_GET_API = "jd.union.open.category.goods.get";
    private static final String COUPON_QUERY_API = "jd.union.open.coupon.query";
    private static final String PROMOTION_SOCIAL_API = "jd.union.open.promotion.bysubunionid.get";
    private static final String PROMOTION_TOOL_API = "jd.union.open.promotion.byunionid.get";
    private static final String BONUS_ORDER_API = "jd.union.open.order.bonus.query";
    private static final String POSITION_CREATE_API = "jd.union.open.position.create";
    private static final String POSITION_QUERY_API = "jd.union.open.position.query";
    private static final String PID_GET_API = "jd.union.open.user.pid.get";
    private static final String CHANNEL_RELATION_GET_API = "jd.union.open.channel.relation.get";
    private static final String GIFT_CREATE_API = "jd.union.open.coupon.gift.get";
    private static final String GIFT_STOP_API = "jd.union.open.coupon.gift.stop";
    private static final String GIFT_EFFECT_API = "jd.union.open.statistics.giftcoupon.query";
    private static final String RED_PACKET_EFFECT_API = "jd.union.open.statistics.redpacket.query";
    private static final String PROMOTION_EFFECT_API = "jd.union.open.statistics.promotion.query";
    private static final String ACTIVITY_QUERY_API = "jd.union.open.activity.query";
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneId.of("Asia/Shanghai"));

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.JD.getCode();
    }

    @Override
    public java.util.Set<CpsVendorCapability> getCapabilities() {
        return java.util.Set.of(CpsVendorCapability.GOODS_SEARCH, CpsVendorCapability.SELECTION_LIBRARY,
                CpsVendorCapability.COUPON_QUERY,
                CpsVendorCapability.PROMOTION_LINK, CpsVendorCapability.ORDER_QUERY,
                CpsVendorCapability.ACTIVITY_PULL,
                CpsVendorCapability.VENDOR_RANKING,
                CpsVendorCapability.CATEGORY_META,
                CpsVendorCapability.INITIAL_FEED,
                CpsVendorCapability.CONNECTION_TEST);
    }

    @Override
    public CpsVendorSearchCapabilityProfile getSearchCapabilityProfile() {
        return CpsVendorSearchCapabilityProfile.builder()
                .supportedSearchModes(List.of("keyword", "goods_id"))
                .supportedSortOptions(List.of(
                        CpsGoodsSelectionOption.of("0", "综合")))
                .supportedFilterKeys(List.of("priceLowerLimit", "priceUpperLimit", "hasCoupon", "categoryId"))
                .pageLocalFilterKeys(List.of("minCommissionRate", "minCommissionAmount"))
                .initialFeedStrategies(List.of(
                        CpsGoodsSelectionOption.builder().value("1").label("京东好券商品").tag("券").description("京粉频道 · 好券高转化").build(),
                        CpsGoodsSelectionOption.builder().value("22").label("京东实时热销榜").tag("榜").description("京粉频道 · 实时热销").build(),
                        CpsGoodsSelectionOption.builder().value("10").label("京东9.9包邮").tag("惠").description("京粉频道 · 9.9专区").build(),
                        CpsGoodsSelectionOption.builder().value("15").label("京东配送精选").tag("自").description("京粉频道 · 京东配送").build()))
                .supportsNativeInitialFeed(true)
                .supportsVendorRanking(true)
                .supportsHotKeywordsApi(false)
                .supportsSuggestionsApi(false)
                .supportsCategoriesApi(true)
                .supportsImageSearch(false)
                .supportsSuperSearch(false)
                .capabilityDesc("京东官方联盟支持关键词/类目搜索、价格与有券筛选、官方商品类目树，以及京粉精选频道初始流；热词与联想词自动适配本地与配置")
                .build();
    }

    @Override
    public CpsVendorConfigSchema getConfigSchema() {
        return new CpsVendorConfigSchema(List.of(
                CpsVendorConfigField.required("appKey", true),
                CpsVendorConfigField.required("appSecret", true),
                CpsVendorConfigField.optional("apiBaseUrl", false),
                CpsVendorConfigField.optional("authToken", true),
                CpsVendorConfigField.optional("defaultAdzoneId", false),
                CpsVendorConfigField.optional("timeoutMs", false),
                CpsVendorConfigField.optional("promotionMode", false),
                CpsVendorConfigField.optional("jdOrderQueryMode", false),
                CpsVendorConfigField.optional("authKey", true),
                CpsVendorConfigField.optional("includeBonusOrders", false),
                CpsVendorConfigField.optional("unionId", false)));
    }

    @Override
    protected String getSearchApiPath() {
        return "jd.union.open.goods.query";
    }

    @Override
    protected Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        String keyword = request.getKeyword();
        Long cid1 = parsePositiveLongCategory(request.getCategoryId());
        Long cid2 = parsePositiveLongCategory(request.getSubCategoryId());
        if (cid1 != null) {
            params.put("cid1", cid1);
        } else if (!StringUtils.hasText(keyword)
                && StringUtils.hasText(request.getCategoryId())
                && !"0".equals(request.getCategoryId().trim())
                && !"全部".equals(request.getCategoryId().trim())) {
            // 兼容回退预设中的中文类目名作为关键词检索
            keyword = request.getCategoryId().trim();
        }
        if (cid2 != null) {
            params.put("cid2", cid2);
        }
        params.put("keyword", keyword);
        params.put("pageIndex", request.getPageNo());
        params.put("pageSize", request.getPageSize());
        params.put("pid", firstNonBlank(request.getAdzoneId(), config.getDefaultAdzoneId()));
        params.put("pricefrom", request.getPriceLowerLimit());
        params.put("priceto", request.getPriceUpperLimit());
        params.put("isCoupon", request.getHasCoupon());
        return params;
    }

    @Override
    public List<CpsGoodsSelectionOption> fetchCategories(CpsVendorConfig config) {
        if (config == null || !StringUtils.hasText(config.getAppKey()) || !StringUtils.hasText(config.getAppSecret())) {
            return Collections.emptyList();
        }
        try {
            JsonNode response = executeRequest(CATEGORY_GOODS_GET_API, Map.of("parentId", 0, "grade", 0), config);
            if (response == null || !isSuccessResponse(response)) {
                return Collections.emptyList();
            }
            JsonNode result = resultNode(response, "getResult");
            JsonNode data = result.path("data");
            if (!data.isArray()) {
                return Collections.emptyList();
            }
            List<CpsGoodsSelectionOption> options = new ArrayList<>();
            boolean hasAll = false;
            for (JsonNode item : data) {
                String id = firstText(item.path("id"));
                String name = firstText(item.path("name"));
                if (!StringUtils.hasText(id) || !StringUtils.hasText(name)) {
                    continue;
                }
                if ("0".equals(id.trim())) {
                    hasAll = true;
                }
                options.add(CpsGoodsSelectionOption.builder()
                        .value(id.trim())
                        .label(name.trim())
                        .level(1)
                        .queryType("cid")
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
        } catch (Exception e) {
            log.warn("[京东联盟官方] 拉取商品类目失败，将回退默认预设: err={}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private Long parsePositiveLongCategory(String categoryId) {
        if (!StringUtils.hasText(categoryId)) {
            return null;
        }
        String trimmed = categoryId.trim();
        if ("0".equals(trimmed) || !trimmed.matches("^\\d+$")) {
            return null;
        }
        try {
            long val = Long.parseLong(trimmed);
            return val > 0 ? val : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    @Override
    public CpsGoodsSearchResult searchGoods(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        String mode = normalizeMode(request.getSearchMode());
        if ("jingfen".equals(mode)) {
            Map<String, Object> params = new LinkedHashMap<>();
            int defaultEliteId = integer(extra(config, "jdEliteId"), 1);
            params.put("eliteId", integer(firstNonBlank(request.getChannelCode(), request.getKeyword()), defaultEliteId));
            params.put("pageIndex", request.getPageNo());
            params.put("pageSize", request.getPageSize());
            params.put("pid", firstNonBlank(request.getAdzoneId(), config.getDefaultAdzoneId()));
            JsonNode response = executeRequest(GOODS_JINGFEN_API, params, config);
            if (response == null || !isSuccessResponse(response)) {
                String failureReason = extractSearchFailureReason(response);
                log.warn("[{}:{}] 京粉精选查询失败，上游返回非成功状态: {}",
                        getVendorCode(), getPlatformCode(), failureReason);
                return buildEmptyResult(request, failureReason);
            }
            return parseSearchResponse(response, request);
        }
        if ("recommend".equals(mode)) {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("itemId", request.getKeyword());
            params.put("skuId", parseLong(request.getKeyword(), null));
            params.put("keyword", request.getKeyword());
            params.put("sceneId", integer(extra(config, "jdRecommendSceneId"), 1));
            JsonNode response = executeRequest(GOODS_RECOMMEND_API, params, config);
            if (response == null || !isSuccessResponse(response)) {
                String failureReason = extractSearchFailureReason(response);
                log.warn("[{}:{}] 猜你喜欢查询失败，上游返回非成功状态: {}",
                        getVendorCode(), getPlatformCode(), failureReason);
                return buildEmptyResult(request, failureReason);
            }
            List<Long> skuIds = recommendSkuIds(response);
            if (!skuIds.isEmpty()) {
                Map<String, Object> detailParams = buildSearchParams(request, config);
                detailParams.put("keyword", null);
                detailParams.put("skuIds", skuIds.toArray(Long[]::new));
                JsonNode detailResponse = executeRequest(getSearchApiPath(), detailParams, config);
                if (detailResponse != null && isSuccessResponse(detailResponse)) {
                    return parseSearchResponse(detailResponse, request);
                }
            }
            return parseRecommendResponse(response, request);
        }
        return super.searchGoods(request, config);
    }

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode response, CpsGoodsSearchRequest request) {
        JsonNode result = resultNode(response, "queryResult");
        JsonNode data = result.path("data");
        List<CpsGoodsItem> items = new ArrayList<>();
        if (data.isArray()) {
            for (JsonNode item : data) {
                JsonNode price = item.path("priceInfo");
                JsonNode commission = item.path("commissionInfo");
                JsonNode image = item.path("imageInfo");
                JsonNode shop = item.path("shopInfo");
                JsonNode coupon = item.at("/couponInfo/couponList/0");
                String mainPic = firstText(image.at("/imageList/0/url"), image.path("whiteImage"));
                BigDecimal originalPrice = decimal(price.path("price"));
                BigDecimal actualPrice = decimal(price.path("lowestCouponPrice"));
                items.add(CpsGoodsItem.builder()
                        .goodsId(firstText(item.path("skuId"), item.path("itemId")))
                        .platformCode(getPlatformCode())
                        .title(item.path("skuName").asText(null))
                        .mainPic(mainPic)
                        .originalPrice(originalPrice)
                        .actualPrice(actualPrice != null ? actualPrice : originalPrice)
                        .couponPrice(decimal(coupon.path("discount")))
                        .couponConditions(decimal(coupon.path("quota")))
                        .commissionRate(decimal(commission.path("commissionShare")))
                        .commissionAmount(decimal(commission.path("commission")))
                        .monthSales(longValue(item.path("inOrderCount30DaysSku"), item.path("inOrderCount30Days")))
                        .shopName(shop.path("shopName").asText(null))
                        .shopType(item.path("isJdSale").asInt(0))
                        .itemLink(item.path("materialUrl").asText(null))
                        .brandName(item.path("brandName").asText(null))
                        .vendorCode(getVendorCode())
                        .source("jd-official")
                        .rawPayload(item.toString())
                        .build());
            }
        }
        return CpsGoodsSearchResult.builder()
                .list(items)
                .total(result.path("totalCount").asLong(items.size()))
                .pageNo(request.getPageNo())
                .pageSize(request.getPageSize())
                .build();
    }

    private CpsGoodsSearchResult parseRecommendResponse(JsonNode response, CpsGoodsSearchRequest request) {
        JsonNode recommendations = resultNode(response, "queryResult").at("/data/recommendSkuInfoList");
        List<CpsGoodsItem> items = new ArrayList<>();
        if (recommendations.isArray()) {
            for (JsonNode item : recommendations) {
                String goodsId = firstText(item.path("skuId"), item.path("itemId"));
                items.add(CpsGoodsItem.builder()
                        .goodsId(goodsId)
                        .platformCode(getPlatformCode())
                        .title(firstText(item.path("reason"), item.path("itemId"), item.path("skuId")))
                        .itemLink(goodsId == null ? null : "https://item.jd.com/" + goodsId + ".html")
                        .vendorCode(getVendorCode())
                        .source("jd-official:recommend")
                        .activityTag(item.path("type").asText(null))
                        .sellingPoint(item.path("reason").asText(null))
                        .rawPayload(item.toString())
                        .build());
            }
        }
        return CpsGoodsSearchResult.builder()
                .list(items)
                .total((long) items.size())
                .pageNo(request.getPageNo())
                .pageSize(request.getPageSize())
                .build();
    }

    private List<Long> recommendSkuIds(JsonNode response) {
        JsonNode recommendations = resultNode(response, "queryResult").at("/data/recommendSkuInfoList");
        List<Long> skuIds = new ArrayList<>();
        if (recommendations.isArray()) {
            for (JsonNode item : recommendations) {
                Long skuId = firstLong(item.path("skuId"));
                if (skuId != null) {
                    skuIds.add(skuId);
                }
            }
        }
        return skuIds;
    }

    @Override
    protected String getPromotionLinkApiPath() {
        return "jd.union.open.promotion.common.get";
    }

    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        JdPid pid = parsePid(firstNonBlank(request.getAdzoneId(), config.getDefaultAdzoneId()));
        params.put("materialId", firstNonBlank(request.getItemLink(),
                request.getGoodsId() == null ? null : "https://item.jd.com/" + request.getGoodsId() + ".html"));
        params.put("siteId", pid.siteId());
        params.put("positionId", pid.positionId());
        params.put("subUnionId", firstNonBlank(request.getChannelId(), request.getExternalId()));
        params.put("pid", firstNonBlank(request.getAdzoneId(), config.getDefaultAdzoneId()));
        params.put("couponUrl", request.getCouponUrl());
        params.put("promotionMode", firstNonBlank(extra(config, "promotionMode"), "common"));
        params.put("unionId", firstNonBlank(extra(config, "unionId"), pid.unionId()));
        return params;
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode response) {
        JsonNode data = resultNode(response, "getResult").path("data");
        String clickUrl = firstText(data.path("shortURL"), data.path("clickURL"),
                data.path("weChatShortLink"));
        String command = data.path("jCommand").asText(null);
        if (clickUrl == null && command == null) {
            return null;
        }
        return CpsPromotionLinkResult.builder()
                .shortUrl(clickUrl)
                .longUrl(data.path("clickURL").asText(clickUrl))
                .extraFields(Map.of("jCommand", command == null ? "" : command,
                        "jShortCommand", data.path("jShortCommand").asText(""),
                        "weChatShortLink", data.path("weChatShortLink").asText("")))
                .rawPayload(response.toString())
                .build();
    }

    @Override
    public CpsCouponInfo queryCouponInfo(String content, CpsVendorConfig config) {
        if (content == null || content.isBlank()) {
            return null;
        }
        JsonNode response = executeRequest(COUPON_QUERY_API,
                Map.of("couponUrls", List.of(content.trim())), config);
        if (response == null || !isSuccessResponse(response)) {
            return null;
        }
        JsonNode item = resultNode(response, "queryResult").at("/data/0");
        if (item.isMissingNode()) {
            return null;
        }
        Long total = longValue(item.path("num"));
        Long remain = longValue(item.path("remainNum"));
        return CpsCouponInfo.builder()
                .couponId(item.path("link").asText(null))
                .couponLink(item.path("link").asText(null))
                .couponAmount(decimal(item.path("discount"), item.path("mzDiscount")))
                .couponConditions(decimal(item.path("quota")))
                .couponTotalNum(total)
                .couponRemainNum(remain)
                .couponReceiveNum(total != null && remain != null ? Math.max(0L, total - remain) : null)
                .couponStartTime(formatEpoch(firstLong(item.path("beginTime"), item.path("takeBeginTime"))))
                .couponEndTime(formatEpoch(firstLong(item.path("endTime"), item.path("takeEndTime"))))
                .build();
    }

    @Override
    public List<Position> createPositions(CreatePositionCommand command, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("unionId", command.unionId());
        params.put("key", command.key());
        params.put("unionType", command.unionType());
        params.put("type", command.type());
        params.put("siteId", command.siteId());
        params.put("names", command.names());
        JsonNode response = executeRequest(POSITION_CREATE_API, params, config);
        if (response == null || !isSuccessResponse(response)) {
            return Collections.emptyList();
        }
        JsonNode data = resultNode(response, "createResult").path("data");
        JsonNode resultList = data.path("resultList");
        JsonNode pidMap = data.path("pid");
        List<Position> positions = new ArrayList<>();
        if (resultList.isObject()) {
            resultList.fields().forEachRemaining(entry -> positions.add(new Position(
                    entry.getValue().asText(), longValue(data.path("siteId")), entry.getKey(),
                    data.path("type").isNumber() ? data.path("type").asInt() : command.type(),
                    pidMap.path(entry.getKey()).asText(null))));
        }
        return positions;
    }

    @Override
    public PositionPage queryPositions(QueryPositionCommand command, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("unionId", command.unionId());
        params.put("key", command.key());
        params.put("unionType", command.unionType());
        params.put("pageIndex", command.pageNo());
        params.put("pageSize", command.pageSize());
        JsonNode response = executeRequest(POSITION_QUERY_API, params, config);
        if (response == null || !isSuccessResponse(response)) {
            return new PositionPage(Collections.emptyList(), 0L, command.pageNo(), command.pageSize());
        }
        JsonNode data = resultNode(response, "queryResult").path("data");
        List<Position> positions = new ArrayList<>();
        JsonNode result = data.path("result");
        if (result.isArray()) {
            for (JsonNode item : result) {
                positions.add(new Position(item.path("id").asText(null), longValue(item.path("siteId")),
                        item.path("spaceName").asText(null), item.path("type").asInt(0),
                        item.path("pid").asText(null)));
            }
        }
        return new PositionPage(positions, data.path("total").asLong(positions.size()),
                data.path("pageNo").asInt(command.pageNo()), data.path("pageSize").asInt(command.pageSize()));
    }

    @Override
    public String getPid(PidCommand command, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("unionId", command.unionId());
        params.put("childUnionId", command.childUnionId());
        params.put("promotionType", command.promotionType());
        params.put("positionName", command.positionName());
        params.put("mediaName", command.mediaName());
        JsonNode response = executeRequest(PID_GET_API, params, config);
        return response != null && isSuccessResponse(response)
                ? resultNode(response, "getResult").path("data").asText(null) : null;
    }

    @Override
    public Long createChannelRelation(ChannelRelationCommand command, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("inviteCode", command.inviteCode());
        params.put("note", command.note());
        params.put("channelNote", command.channelNote());
        JsonNode response = executeRequest(CHANNEL_RELATION_GET_API, params, config);
        return response != null && isSuccessResponse(response)
                ? longValue(resultNode(response, "getResult").at("/data/channelId")) : null;
    }

    @Override
    public JsonNode createGiftCoupon(Map<String, Object> params, CpsVendorConfig config) {
        return executeRequest(GIFT_CREATE_API, params, config);
    }

    @Override
    public JsonNode stopGiftCoupon(Map<String, Object> params, CpsVendorConfig config) {
        return executeRequest(GIFT_STOP_API, params, config);
    }

    @Override
    public JsonNode queryGiftCouponEffect(Map<String, Object> params, CpsVendorConfig config) {
        return executeRequest(GIFT_EFFECT_API, params, config);
    }

    @Override
    public JsonNode queryRedPacketEffect(Map<String, Object> params, CpsVendorConfig config) {
        return executeRequest(RED_PACKET_EFFECT_API, params, config);
    }

    @Override
    public JsonNode queryPromotionEffect(Map<String, Object> params, CpsVendorConfig config) {
        return executeRequest(PROMOTION_EFFECT_API, params, config);
    }

    @Override
    protected String getOrderQueryApiPath() {
        return "jd.union.open.order.row.query";
    }

    @Override
    protected Map<String, Object> buildOrderQueryParams(CpsOrderQueryRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("pageIndex", request.getPageNo());
        params.put("pageSize", request.getPageSize());
        // JOS order.row.query: 1=created, 2=completed, 3=modified.
        // Unified payment/settlement time have no equivalent in this endpoint.
        int queryType = request.getQueryType() == null ? 1 : request.getQueryType();
        params.put("type", switch (queryType) {
            case 1 -> 1;
            case 4 -> 3;
            default -> throw new IllegalArgumentException("JD order.row.query only supports unified CREATED(1) and UPDATED(4) time");
        });
        params.put("startTime", request.getStartTime());
        params.put("endTime", request.getEndTime());
        // key is for tool-provider queries on behalf of another promoter, not self orders.
        // Legacy authKey/authToken configuration must not opt self queries into that permission gate.
        String mode = normalizeMode(firstNonBlank(extra(config, "jdOrderQueryMode"), "self"));
        if ("tool".equals(mode)) {
            String authKey = extra(config, "authKey");
            if (!StringUtils.hasText(authKey)) {
                throw new CpsVendorException("JD tool order queries require extraConfig.authKey");
            }
            params.put("key", authKey);
        } else if (!"self".equals(mode)) {
            throw new CpsVendorException("JD jdOrderQueryMode must be self or tool");
        }
        return params;
    }

    @Override
    protected List<CpsOrderDTO> parseOrderQueryResponse(JsonNode response) {
        JsonNode result = resultNode(response, "queryResult");
        JsonNode data = result.path("data");
        if (!data.isArray()) {
            return Collections.emptyList();
        }
        List<CpsOrderDTO> orders = new ArrayList<>();
        for (JsonNode item : data) {
            JsonNode goods = item.path("goodsInfo");
            orders.add(CpsOrderDTO.builder()
                    .platformOrderId(jdOrderLineId(item))
                    .parentOrderId(item.path("orderId").asText(null))
                    .platformCode(getPlatformCode())
                    .vendorCode(getVendorCode())
                    .itemId(firstText(item.path("skuId"), item.path("itemId")))
                    .itemTitle(item.path("skuName").asText(null))
                    .itemPic(goods.path("imageUrl").asText(null))
                    .itemPrice(decimal(item.path("price")))
                    .finalPrice(item.path("validCode").asInt() == 17
                            ? decimal(item.path("actualCosPrice"), item.path("estimateCosPrice"), item.path("price"))
                            : decimal(item.path("estimateCosPrice"), item.path("price"), item.path("actualCosPrice")))
                    .commissionRate(decimal(item.path("commissionRate")))
                    .commissionAmount(item.path("validCode").asInt() == 17
                            ? decimal(item.path("actualFee"), item.path("estimateFee"))
                            : decimal(item.path("estimateFee"), item.path("actualFee")))
                    .quantity(item.path("skuNum").asInt(0))
                    .platformStatus(com.qiji.cps.module.cps.client.common.JdOrderSemantics.status(item.path("validCode").asInt(-1),item.path("payMonth").asText(null),java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai"))))
                    .orderTime(item.path("orderTime").asText(null))
                    .payTime(item.path("orderPayTime").asText(null))
                    .receiveTime(item.path("finishTime").asText(null))
                    .settleTime(com.qiji.cps.module.cps.client.common.JdOrderSemantics.settlementTime(item.path("payMonth").asText(null)))
                    .platformUpdateTime(item.path("modifyTime").asText(null))
                    .adzoneId(firstText(item.path("positionId"), item.path("pid")))
                    .externalId(item.path("subUnionId").asText(null))
                    .refundTag(item.path("skuNum").asInt(0) > 0
                            && item.path("skuReturnNum").asInt(0) >= item.path("skuNum").asInt(0) ? 1 : 0)
                    .extraFields(jdOrderEvidence(item))
                    .rawPayload(item.toString())
                    .build());
        }
        return orders;
    }

    private String jdOrderLineId(JsonNode item) {
        String orderId = item.path("orderId").asText(null);
        String skuId = item.path("skuId").asText(null);
        if (!StringUtils.hasText(orderId) || !StringUtils.hasText(skuId)) {
            throw new CpsVendorException("JD order row lacks stable id or orderId+skuId");
        }
        return orderId + ":" + skuId;
    }

    private Map<String, Object> jdOrderEvidence(JsonNode item) {
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("statusMappingVersion","JD_ROW_V1");
        evidence.put("statusReviewRequired",!com.qiji.cps.module.cps.client.common.JdOrderSemantics.known(item.path("validCode").asInt(-1)));
        if(com.qiji.cps.module.cps.client.common.JdOrderSemantics.settlementTime(item.path("payMonth").asText(null))!=null)
            evidence.put("settlementTimeSource","payMonth-end-of-day");
        for (String field : List.of("id","orderId", "parentId", "skuReturnNum", "skuFrozenNum", "validCode", "balanceExt", "payMonth")) {
            if (item.hasNonNull(field)) evidence.put(field, item.path(field).asText());
        }
        int returned = item.path("skuReturnNum").asInt(0);
        if (returned > 0 && returned < item.path("skuNum").asInt(0)) {
            evidence.put("refundReviewRequired", true);
        }
        return evidence;
    }

    @Override
    protected CpsOrderPageResult resolveOrderPageResult(JsonNode response, CpsOrderQueryRequest request,
                                                        List<CpsOrderDTO> orders) {
        JsonNode result = resultNode(response, "queryResult");
        JsonNode hasMore = result.path("hasMore");
        if (hasMore.isBoolean()) {
            int pageNo = request.getPageNo() == null ? 1 : request.getPageNo();
            return CpsOrderPageResult.page(orders, hasMore.asBoolean() ? pageNo + 1 : null,
                    hasMore.asBoolean());
        }
        return super.resolveOrderPageResult(response, request, orders);
    }

    @Override
    public CpsOrderPageResult queryOrderPage(CpsOrderQueryRequest request, CpsVendorConfig config) {
        CpsOrderPageResult regular = super.queryOrderPage(request, config);
        if (!Boolean.parseBoolean(extra(config, "includeBonusOrders"))) {
            return regular;
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("optType", integer(extra(config, "jdBonusOptType"), 1));
        params.put("startTime", toEpochMillis(request.getStartTime()));
        params.put("endTime", toEpochMillis(request.getEndTime()));
        params.put("pageNo", request.getPageNo());
        params.put("pageSize", request.getPageSize());
        JsonNode response = executeRequest(BONUS_ORDER_API, params, config);
        if (response == null || !isSuccessResponse(response)) {
            return regular;
        }
        List<CpsOrderDTO> bonusOrders = parseBonusOrderResponse(response);
        List<CpsOrderDTO> merged = new ArrayList<>(regular.getItems());
        merged.addAll(bonusOrders);
        int pageNo = request.getPageNo() == null ? 1 : request.getPageNo();
        int pageSize = request.getPageSize() == null ? 50 : request.getPageSize();
        boolean bonusHasMore = bonusOrders.size() >= pageSize;
        boolean hasMore = regular.isHasMore() || bonusHasMore;
        return CpsOrderPageResult.page(merged, hasMore ? pageNo + 1 : null, hasMore);
    }

    private List<CpsOrderDTO> parseBonusOrderResponse(JsonNode response) {
        JsonNode data = resultNode(response, "queryResult").path("data");
        if (!data.isArray()) {
            return Collections.emptyList();
        }
        List<CpsOrderDTO> orders = new ArrayList<>();
        for (JsonNode item : data) {
            orders.add(CpsOrderDTO.builder()
                    .platformOrderId(firstText(item.path("id"), item.path("orderId")))
                    .parentOrderId(item.path("parentId").asText(null))
                    .platformCode(getPlatformCode())
                    .vendorCode(getVendorCode())
                    .itemId(firstText(item.path("skuId"), item.path("itemId")))
                    .itemTitle(item.path("skuName").asText(null))
                    .itemPrice(decimal(item.path("payPrice")))
                    .finalPrice(decimal(item.path("actualCosPrice"), item.path("estimateCosPrice")))
                    .commissionRate(decimal(item.path("commissionRate"), item.path("finalRate")))
                    .commissionAmount(decimal(item.path("actualBonusFee"), item.path("estimateBonusFee"),
                            item.path("actualFee"), item.path("estimateFee")))
                    .quantity(1)
                    .platformStatus(item.path("orderState").asInt(item.path("bonusState").asInt(0)))
                    .orderTime(item.path("orderTime").asText(null))
                    .settleTime(item.path("finishTime").asText(null))
                    .adzoneId(firstText(item.path("positionId"), item.path("pid")))
                    .externalId(item.path("subUnionId").asText(null))
                    .extraFields(Map.of("orderCategory", "BONUS"))
                    .rawPayload(item.toString())
                    .build());
        }
        return orders;
    }

    @Override
    public CpsThirdPartyPage<CpsThirdPartyActivity> fetchActivities(CpsThirdPartyActivityRequest request,
                                                                    CpsVendorConfig config) {
        int pageNo = request != null && request.getPageNo() != null && request.getPageNo() > 0 ? request.getPageNo() : 1;
        int pageSize = request != null && request.getPageSize() != null && request.getPageSize() > 0 ? request.getPageSize() : 20;
        String keyword = request != null ? firstNonBlank(request.getKeyword(), request.getCategoryName()) : null;

        if (config == null || !StringUtils.hasText(config.getAppKey()) || !StringUtils.hasText(config.getAppSecret())) {
            log.warn("[京东联盟官方] 拉取活动缺少必要配置参数: appKey 或 appSecret 为空");
            return CpsThirdPartyPage.<CpsThirdPartyActivity>builder()
                    .category(CpsThirdPartyApiCategory.ACTIVITY_PULL)
                    .list(Collections.emptyList())
                    .total(0L)
                    .pageNo(pageNo)
                    .pageSize(pageSize)
                    .build();
        }

        String activeDate = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        List<Integer> poolIds = new ArrayList<>();
        if (request != null && StringUtils.hasText(request.getCategoryName())) {
            String cat = request.getCategoryName().trim();
            if (cat.contains("榜单")) {
                poolIds.add(2);
            } else if (cat.contains("会场")) {
                poolIds.add(1);
            }
        }
        if (poolIds.isEmpty()) {
            poolIds.add(1); // 1: 营销日历热门会场
            if (pageNo == 1) {
                poolIds.add(2); // 2: 营销日历热门榜单
            }
        }

        List<CpsThirdPartyActivity> activities = new ArrayList<>();
        long totalCount = 0L;

        try {
            JdClient client = createClient(config);
            for (Integer poolId : poolIds) {
                UnionOpenActivityQueryRequest queryRequest = new UnionOpenActivityQueryRequest();
                ActivityReq activityReq = new ActivityReq();
                activityReq.setPageIndex(pageNo);
                activityReq.setPageSize(pageSize);
                activityReq.setPoolId(poolId);
                activityReq.setActiveDate(activeDate);
                queryRequest.setActivityReq(activityReq);

                UnionOpenActivityQueryResponse queryResponse = client.execute(queryRequest);
                if (queryResponse != null && queryResponse.getQueryResult() != null) {
                    QueryResult queryResult = queryResponse.getQueryResult();
                    if (queryResult.getCode() == 200 && queryResult.getData() != null) {
                        totalCount = Math.max(totalCount, queryResult.getTotalCount());
                        for (ActivityResp act : queryResult.getData()) {
                            if (act == null || act.getId() <= 0) {
                                continue;
                            }
                            CpsThirdPartyActivity parsed = mapToThirdPartyActivity(act, poolId);
                            if (StringUtils.hasText(keyword)) {
                                String kw = keyword.trim();
                                boolean match = (parsed.getActivityName() != null && parsed.getActivityName().contains(kw))
                                        || (parsed.getShortDesc() != null && parsed.getShortDesc().contains(kw))
                                        || (parsed.getActivityType() != null && parsed.getActivityType().contains(kw))
                                        || (parsed.getTagText() != null && parsed.getTagText().contains(kw));
                                if (!match) {
                                    continue;
                                }
                            }
                            activities.add(parsed);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("[京东联盟官方] 拉取活动异常: {}", e.getMessage(), e);
        }

        if (totalCount == 0L) {
            totalCount = activities.size();
        }

        return CpsThirdPartyPage.<CpsThirdPartyActivity>builder()
                .category(CpsThirdPartyApiCategory.ACTIVITY_PULL)
                .list(activities)
                .total(totalCount)
                .pageNo(pageNo)
                .pageSize(pageSize)
                .nextPageId(activities.size() >= pageSize ? String.valueOf(pageNo + 1) : null)
                .build();
    }

    private CpsThirdPartyActivity mapToThirdPartyActivity(ActivityResp act, int poolId) {
        String mainPic = null;
        String icon = null;
        if (act.getImgList() != null && act.getImgList().length > 0) {
            for (Image img : act.getImgList()) {
                if (img == null || !StringUtils.hasText(img.getImgUrl())) {
                    continue;
                }
                String name = img.getImgName() != null ? img.getImgName() : "";
                String wh = img.getWidthHeight() != null ? img.getWidthHeight() : "";
                if (mainPic == null) {
                    mainPic = img.getImgUrl();
                }
                if (wh.contains("630") || wh.contains("600") || wh.contains("686") || wh.contains("1080*430")
                        || name.contains("630") || name.contains("600") || name.contains("686") || name.contains("1080")) {
                    mainPic = img.getImgUrl();
                }
                if (wh.contains("100") || wh.contains("350") || name.contains("100") || name.contains("350")) {
                    icon = img.getImgUrl();
                }
            }
        }
        if (icon == null) {
            icon = mainPic;
        }

        LocalDateTime startTime = act.getStartTime() > 0
                ? LocalDateTime.ofInstant(Instant.ofEpochMilli(act.getStartTime()), ZoneId.of("Asia/Shanghai"))
                : null;
        LocalDateTime endTime = act.getEndTime() > 0
                ? LocalDateTime.ofInstant(Instant.ofEpochMilli(act.getEndTime()), ZoneId.of("Asia/Shanghai"))
                : null;

        String jumpUrl = firstNonBlank(act.getUrlM(), act.getUrlPC());
        String activityType = poolId == 2 ? "热门榜单" : "营销会场";
        String tagText = poolId == 2 ? "榜单" : "精选会场";
        String shortDesc = firstNonBlank(act.getAdvantage(), act.getContent(), act.getTitle());

        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("poolId", poolId);
        metadata.put("activityId", act.getId());
        metadata.put("urlM", act.getUrlM());
        metadata.put("urlPC", act.getUrlPC());
        metadata.put("actStatus", act.getActStatus());
        metadata.put("eliteId", act.getEliteId());
        metadata.put("platform", "jd");
        metadata.put("supportsList", true);
        metadata.put("supportsPromotionLink", true);
        metadata.put("supportsOrders", true);
        metadata.put("supportsMiniProgram", false);
        metadata.put("supportsLocalLife", false);

        return CpsThirdPartyActivity.builder()
                .sourceType(getVendorCode())
                .externalActivityId("jd:official:" + act.getId())
                .promotionActivityId(String.valueOf(act.getId()))
                .activityName(act.getTitle())
                .activityType(activityType)
                .platformCode(getPlatformCode())
                .mainPic(mainPic)
                .icon(icon)
                .shortDesc(shortDesc)
                .rebateDesc("京东官方高额佣金")
                .billingType("CPS")
                .promotionCount(0)
                .tagText(tagText)
                .jumpType("url")
                .jumpUrl(jumpUrl)
                .searchKeyword(act.getTitle())
                .startTime(startTime)
                .endTime(endTime)
                .extraFields(metadata)
                .vendorMetadata(toJson(metadata))
                .supportsList(true)
                .supportsPromotionLink(true)
                .supportsOrders(true)
                .supportsMiniProgram(false)
                .supportsLocalLife(false)
                .build();
    }

    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public boolean testConnection(CpsVendorConfig config) {
        if (config == null || !StringUtils.hasText(config.getAppKey()) || !StringUtils.hasText(config.getAppSecret())) {
            log.warn("[京东联盟官方] 连接测试缺少必要配置参数: appKey 或 appSecret 为空");
            return false;
        }
        try {
            JdClient client = createClient(config);
            UnionOpenGoodsQueryRequest request = new UnionOpenGoodsQueryRequest();
            GoodsReq req = new GoodsReq();
            req.setKeyword("手机");
            req.setPageIndex(1);
            req.setPageSize(1);
            if (StringUtils.hasText(config.getDefaultAdzoneId())) {
                req.setPid(config.getDefaultAdzoneId());
            }
            request.setGoodsReqDTO(req);
            UnionOpenGoodsQueryResponse response = client.execute(request);
            if (response == null) {
                return false;
            }
            String code = response.getCode();
            // 0: 接口调用完全成功
            // 2000: 已达到调用上限（代表网关连通性及 AppKey/AppSecret 签名验证完全通过）
            if ("0".equals(code) || "2000".equals(code)) {
                return true;
            }
            if (response.getQueryResult() != null) {
                Integer subCode = response.getQueryResult().getCode();
                if (subCode != null && (subCode == 0 || subCode == 200 || subCode == 400 || subCode == 403)) {
                    return true;
                }
            }
            log.warn("[京东联盟官方] 连接测试返回未通过: code={}, zhDesc={}", code, response.getZhDesc());
            return false;
        } catch (Exception e) {
            log.warn("[京东联盟官方] 连接测试异常: {}", e.getMessage());
            return false;
        }
    }

    @Override
    protected String getTestConnectionApiPath() {
        return getSearchApiPath();
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        Map<String, Object> params = new HashMap<>();
        params.put("keyword", "手机");
        params.put("pageIndex", 1);
        params.put("pageSize", 1);
        return params;
    }

    @Override
    protected JsonNode executeRequest(String path, Map<String, Object> params, CpsVendorConfig config) {
        try {
            JdClient client = createClient(config);
            Object response;
            if (GOODS_JINGFEN_API.equals(path)) {
                JFGoodsReq req = new JFGoodsReq();
                req.setEliteId(integer(params.get("eliteId"), 1));
                req.setPageIndex(integer(params.get("pageIndex"), 1));
                req.setPageSize(integer(params.get("pageSize"), 20));
                req.setPid(string(params.get("pid")));
                UnionOpenGoodsJingfenQueryRequest request = new UnionOpenGoodsJingfenQueryRequest();
                request.setGoodsReq(req);
                response = client.execute(request);
            } else if (GOODS_RECOMMEND_API.equals(path)) {
                RecommendGoodsReq req = new RecommendGoodsReq();
                req.setItemId(string(params.get("itemId")));
                req.setSkuId(longOrNull(params.get("skuId")));
                req.setKeyword(string(params.get("keyword")));
                req.setSceneId(integer(params.get("sceneId"), 1));
                UnionOpenGoodsRecommendQueryRequest request = new UnionOpenGoodsRecommendQueryRequest();
                request.setRecommendGoodsReq(req);
                response = client.execute(request);
            } else if (getSearchApiPath().equals(path)) {
                GoodsReq req = new GoodsReq();
                req.setKeyword(string(params.get("keyword")));
                req.setPageIndex(integer(params.get("pageIndex"), 1));
                req.setPageSize(integer(params.get("pageSize"), 20));
                req.setPid(string(params.get("pid")));
                if (params.get("skuIds") instanceof Long[] skuIds) {
                    req.setSkuIds(skuIds);
                }
                req.setPricefrom(decimal(params.get("pricefrom")) == null ? null : decimal(params.get("pricefrom")).doubleValue());
                req.setPriceto(decimal(params.get("priceto")) == null ? null : decimal(params.get("priceto")).doubleValue());
                req.setIsCoupon(integerOrNull(params.get("isCoupon")));
                Long cid1 = longOrNull(params.get("cid1"));
                if (cid1 != null && cid1 > 0) {
                    req.setCid1(cid1);
                }
                Long cid2 = longOrNull(params.get("cid2"));
                if (cid2 != null && cid2 > 0) {
                    req.setCid2(cid2);
                }
                UnionOpenGoodsQueryRequest request = new UnionOpenGoodsQueryRequest();
                request.setGoodsReqDTO(req);
                response = client.execute(request);
            } else if (CATEGORY_GOODS_GET_API.equals(path)) {
                CategoryReq req = new CategoryReq();
                req.setParentId(integer(params.get("parentId"), 0));
                req.setGrade(integer(params.get("grade"), 0));
                UnionOpenCategoryGoodsGetRequest request = new UnionOpenCategoryGoodsGetRequest();
                request.setReq(req);
                response = client.execute(request);
            } else if (COUPON_QUERY_API.equals(path)) {
                UnionOpenCouponQueryRequest request = new UnionOpenCouponQueryRequest();
                @SuppressWarnings("unchecked")
                List<String> couponUrls = (List<String>) params.get("couponUrls");
                request.setCouponUrls(couponUrls);
                response = client.execute(request);
            } else if (getPromotionLinkApiPath().equals(path)) {
                String mode = normalizeMode(string(params.get("promotionMode")));
                if ("social".equals(mode)) {
                    com.jd.open.api.sdk.domain.kplunion.promotionbysubunioni.PromotionService.request.get.PromotionCodeReq req =
                            new com.jd.open.api.sdk.domain.kplunion.promotionbysubunioni.PromotionService.request.get.PromotionCodeReq();
                    req.setMaterialId(string(params.get("materialId")));
                    req.setPositionId(parseLong(string(params.get("positionId")), 0L));
                    req.setSubUnionId(string(params.get("subUnionId")));
                    req.setPid(string(params.get("pid")));
                    req.setCouponUrl(string(params.get("couponUrl")));
                    UnionOpenPromotionBysubunionidGetRequest request = new UnionOpenPromotionBysubunionidGetRequest();
                    request.setPromotionCodeReq(req);
                    response = client.execute(request);
                } else if ("tool".equals(mode)) {
                    com.jd.open.api.sdk.domain.kplunion.promotionbyunionid.PromotionService.request.get.PromotionCodeReq req =
                            new com.jd.open.api.sdk.domain.kplunion.promotionbyunionid.PromotionService.request.get.PromotionCodeReq();
                    req.setMaterialId(string(params.get("materialId")));
                    req.setUnionId(longOrNull(params.get("unionId")));
                    req.setPositionId(longOrNull(params.get("positionId")));
                    req.setSubUnionId(string(params.get("subUnionId")));
                    req.setPid(string(params.get("pid")));
                    req.setCouponUrl(string(params.get("couponUrl")));
                    UnionOpenPromotionByunionidGetRequest request = new UnionOpenPromotionByunionidGetRequest();
                    request.setPromotionCodeReq(req);
                    response = client.execute(request);
                } else {
                    PromotionCodeReq req = new PromotionCodeReq();
                    req.setMaterialId(string(params.get("materialId")));
                    req.setSiteId(string(params.get("siteId")));
                    req.setPositionId(parseLong(string(params.get("positionId")), 0L));
                    req.setSubUnionId(string(params.get("subUnionId")));
                    req.setPid(string(params.get("pid")));
                    req.setCouponUrl(string(params.get("couponUrl")));
                    UnionOpenPromotionCommonGetRequest request = new UnionOpenPromotionCommonGetRequest();
                    request.setPromotionCodeReq(req);
                    response = client.execute(request);
                }
            } else if (BONUS_ORDER_API.equals(path)) {
                BonusOrderReq req = new BonusOrderReq();
                req.setOptType(integer(params.get("optType"), 1));
                req.setStartTime(longOrNull(params.get("startTime")));
                req.setEndTime(longOrNull(params.get("endTime")));
                req.setPageNo(integer(params.get("pageNo"), 1));
                req.setPageSize(integer(params.get("pageSize"), 50));
                UnionOpenOrderBonusQueryRequest request = new UnionOpenOrderBonusQueryRequest();
                request.setOrderReq(req);
                response = client.execute(request);
            } else if (POSITION_CREATE_API.equals(path)) {
                com.jd.open.api.sdk.domain.kplunion.PositionService.request.create.PositionReq req =
                        new com.jd.open.api.sdk.domain.kplunion.PositionService.request.create.PositionReq();
                req.setUnionId(parseLong(string(params.get("unionId")), 0L));
                req.setKey(string(params.get("key")));
                req.setUnionType(integer(params.get("unionType"), 0));
                req.setType(integer(params.get("type"), 0));
                req.setSiteId(parseLong(string(params.get("siteId")), 0L));
                @SuppressWarnings("unchecked")
                List<String> names = (List<String>) params.get("names");
                req.setSpaceNameList(names == null ? new String[0] : names.toArray(String[]::new));
                UnionOpenPositionCreateRequest request = new UnionOpenPositionCreateRequest();
                request.setPositionReq(req);
                response = client.execute(request);
            } else if (POSITION_QUERY_API.equals(path)) {
                com.jd.open.api.sdk.domain.kplunion.PositionService.request.query.PositionReq req =
                        new com.jd.open.api.sdk.domain.kplunion.PositionService.request.query.PositionReq();
                req.setUnionId(parseLong(string(params.get("unionId")), 0L));
                req.setKey(string(params.get("key")));
                req.setUnionType(integer(params.get("unionType"), 0));
                req.setPageIndex(integer(params.get("pageIndex"), 1));
                req.setPageSize(integer(params.get("pageSize"), 20));
                UnionOpenPositionQueryRequest request = new UnionOpenPositionQueryRequest();
                request.setPositionReq(req);
                response = client.execute(request);
            } else if (PID_GET_API.equals(path)) {
                PidReq req = new PidReq();
                req.setUnionId(longOrNull(params.get("unionId")));
                req.setChildUnionId(longOrNull(params.get("childUnionId")));
                req.setPromotionType(integerOrNull(params.get("promotionType")));
                req.setPositionName(string(params.get("positionName")));
                req.setMediaName(string(params.get("mediaName")));
                UnionOpenUserPidGetRequest request = new UnionOpenUserPidGetRequest();
                request.setPidReq(req);
                response = client.execute(request);
            } else if (CHANNEL_RELATION_GET_API.equals(path)) {
                ChannelRelationGetReq req = new ChannelRelationGetReq();
                req.setInviteCode(string(params.get("inviteCode")));
                req.setNote(string(params.get("note")));
                req.setChannelNote(string(params.get("channelNote")));
                UnionOpenChannelRelationGetRequest request = new UnionOpenChannelRelationGetRequest();
                request.setChannelRelationGetReq(req);
                response = client.execute(request);
            } else if (GIFT_CREATE_API.equals(path)) {
                com.jd.open.api.sdk.domain.kplunion.CouponService.request.get.CreateGiftCouponReq req =
                        new com.jd.open.api.sdk.domain.kplunion.CouponService.request.get.CreateGiftCouponReq();
                req.setSkuMaterialId(string(params.get("skuMaterialId")));
                req.setDiscount(doubleOrNull(params.get("discount")));
                req.setAmount(integerOrNull(params.get("amount")));
                req.setReceiveStartTime(string(params.get("receiveStartTime")));
                req.setReceiveEndTime(string(params.get("receiveEndTime")));
                req.setEffectiveDays(integerOrNull(params.get("effectiveDays")));
                req.setIsSpu(integerOrNull(params.get("isSpu")));
                req.setExpireType(integerOrNull(params.get("expireType")));
                req.setUseStartTime(string(params.get("useStartTime")));
                req.setUseEndTime(string(params.get("useEndTime")));
                req.setShare(integerOrNull(params.get("share")));
                req.setContentMatch(integerOrNull(params.get("contentMatch")));
                req.setCouponTitle(string(params.get("couponTitle")));
                req.setContentMatchMedias(integerArray(params.get("contentMatchMedias")));
                req.setShowInMedias(integerOrNull(params.get("showInMedias")));
                req.setTargetType(integerOrNull(params.get("targetType")));
                req.setChildPromoters(string(params.get("childPromoters")));
                UnionOpenCouponGiftGetRequest request = new UnionOpenCouponGiftGetRequest();
                request.setCouponReq(req);
                response = client.execute(request);
            } else if (GIFT_STOP_API.equals(path)) {
                com.jd.open.api.sdk.domain.kplunion.CouponService.request.stop.StopGiftCouponReq req =
                        new com.jd.open.api.sdk.domain.kplunion.CouponService.request.stop.StopGiftCouponReq();
                req.setGiftCouponKey(string(params.get("giftCouponKey")));
                UnionOpenCouponGiftStopRequest request = new UnionOpenCouponGiftStopRequest();
                request.setCouponReq(req);
                response = client.execute(request);
            } else if (GIFT_EFFECT_API.equals(path)) {
                com.jd.open.api.sdk.domain.kplunion.StatisticsService.request.query.GiftCouponEffectDataReq req =
                        new com.jd.open.api.sdk.domain.kplunion.StatisticsService.request.query.GiftCouponEffectDataReq();
                req.setSkuId(longOrNull(params.get("skuId")));
                req.setGiftCouponKey(string(params.get("giftCouponKey")));
                req.setCreateTime(string(params.get("createTime")));
                req.setStartTime(string(params.get("startTime")));
                req.setKey(string(params.get("key")));
                req.setTargetType(integerOrNull(params.get("targetType")));
                req.setItemId(string(params.get("itemId")));
                UnionOpenStatisticsGiftcouponQueryRequest request = new UnionOpenStatisticsGiftcouponQueryRequest();
                request.setEffectDataReq(req);
                response = client.execute(request);
            } else if (RED_PACKET_EFFECT_API.equals(path)) {
                com.jd.open.api.sdk.domain.kplunion.StatisticsService.request.query.RedPacketEffectDataReq req =
                        new com.jd.open.api.sdk.domain.kplunion.StatisticsService.request.query.RedPacketEffectDataReq();
                req.setActId(longOrNull(params.get("actId")));
                req.setPositionId(longOrNull(params.get("positionId")));
                req.setStartDate(string(params.get("startDate")));
                req.setEndDate(string(params.get("endDate")));
                req.setPageIndex(integerOrNull(params.get("pageIndex")));
                req.setPageSize(integerOrNull(params.get("pageSize")));
                req.setKey(string(params.get("key")));
                req.setType(integerOrNull(params.get("type")));
                req.setChannelIds(longArray(params.get("channelIds")));
                UnionOpenStatisticsRedpacketQueryRequest request = new UnionOpenStatisticsRedpacketQueryRequest();
                request.setEffectDataReq(req);
                response = client.execute(request);
            } else if (PROMOTION_EFFECT_API.equals(path)) {
                com.jd.open.api.sdk.domain.kplunion.StatisticsService.request.query.PromotionEffectDataReq req =
                        new com.jd.open.api.sdk.domain.kplunion.StatisticsService.request.query.PromotionEffectDataReq();
                req.setSkuId(longOrNull(params.get("skuId")));
                req.setActivityUrl(string(params.get("activityUrl")));
                req.setTimeType(integerOrNull(params.get("timeType")));
                req.setDataType(integerOrNull(params.get("dataType")));
                req.setFields(string(params.get("fields")));
                req.setItemId(string(params.get("itemId")));
                UnionOpenStatisticsPromotionQueryRequest request = new UnionOpenStatisticsPromotionQueryRequest();
                request.setPromotionEffectDataReq(req);
                response = client.execute(request);
            } else if (getOrderQueryApiPath().equals(path)) {
                OrderRowReq req = new OrderRowReq();
                req.setPageIndex(integer(params.get("pageIndex"), 1));
                req.setPageSize(integer(params.get("pageSize"), 50));
                req.setType(integer(params.get("type"), 1));
                req.setStartTime(string(params.get("startTime")));
                req.setEndTime(string(params.get("endTime")));
                req.setKey(string(params.get("key")));
                UnionOpenOrderRowQueryRequest request = new UnionOpenOrderRowQueryRequest();
                request.setOrderReq(req);
                response = client.execute(request);
            } else if (ACTIVITY_QUERY_API.equals(path)) {
                ActivityReq req = new ActivityReq();
                req.setPageIndex(integer(params.get("pageIndex"), 1));
                req.setPageSize(integer(params.get("pageSize"), 20));
                req.setPoolId(integer(params.get("poolId"), 1));
                req.setActiveDate(string(params.get("activeDate")));
                UnionOpenActivityQueryRequest request = new UnionOpenActivityQueryRequest();
                request.setActivityReq(req);
                response = client.execute(request);
            } else {
                throw new IllegalArgumentException("Unsupported JD API path: " + path);
            }
            return objectMapper.valueToTree(response);
        } catch (Exception e) {
            log.warn("[京东联盟官方] SDK 请求失败: path={}, type={}", path, e.getClass().getSimpleName());
            return null;
        }
    }

    protected JdClient createClient(CpsVendorConfig config) {
        String baseUrl = firstNonBlank(config.getApiBaseUrl(), DEFAULT_API_BASE_URL);
        String token = config.getAuthToken();
        // 京东联盟 80 位推客授权 Key (authKey) 用于推客与订单接口入参，并非 JOS OAuth accessToken
        if (token != null && token.length() > 60) {
            token = null;
        }
        return new DefaultJdClient(baseUrl, token, config.getAppKey(), config.getAppSecret());
    }

    @Override
    protected boolean isSuccessResponse(JsonNode root) {
        if (root == null || root.isMissingNode()) {
            return false;
        }
        for (String name : List.of("getResult", "queryResult", "createResult")) {
            JsonNode result = root.path(name);
            if (!result.isMissingNode() && !result.isNull()) {
                int code = result.path("code").asInt(-1);
                return code == 0 || code == 200;
            }
        }
        String code = root.path("code").asText(null);
        return "0".equals(code) || "200".equals(code);
    }

    @Override
    protected String extractSearchFailureReason(JsonNode response) {
        if (response == null || response.isMissingNode() || response.isNull()) {
            return "上游接口无响应或调用失败";
        }
        JsonNode queryResult = response.path("queryResult");
        String code = null;
        String message = null;
        if (!queryResult.isMissingNode() && !queryResult.isNull()) {
            code = firstText(queryResult.path("code"));
            message = firstText(queryResult.path("message"), queryResult.path("msg"));
        }
        code = firstNonBlank(code, firstText(response.path("code"), response.at("/error_response/code")));
        message = firstNonBlank(message, firstText(
                response.path("zhDesc"), response.path("zh_desc"),
                response.path("message"), response.path("msg"),
                response.at("/error_response/zh_desc"), response.at("/error_response/msg")));
        return formatUpstreamFailureReason(code, message);
    }

    @Override
    protected CpsVendorException createOrderQueryRejection(JsonNode response, CpsVendorConfig config) {
        JsonNode result = response == null ? null : resultNode(response, "queryResult");
        String code = result == null ? null : firstText(result.path("code"));
        String message = result == null ? null : firstText(result.path("message"), result.path("msg"));
        if (response != null) {
            code = firstNonBlank(code, firstText(response.path("code"), response.at("/error_response/code")));
            message = firstNonBlank(message, firstText(response.path("message"), response.path("msg"),
                    response.path("zhDesc"), response.at("/error_response/zh_desc"), response.at("/error_response/msg")));
        }
        message = safeOrderRejectionMessage(firstNonBlank(message, "JD order query rejected"), config);
        String requestId = response == null ? null : firstText(response.path("requestId"), response.path("request_id"),
                response.at("/queryResult/requestId"), response.at("/queryResult/request_id"),
                response.at("/error_response/request_id"));
        if (requestId != null && requestId.matches("[A-Za-z0-9_.:-]{1,128}")) {
            message += " [requestId=" + requestId + "]";
        }
        return CpsVendorException.upstreamRejected(getVendorCode(), getPlatformCode(), CpsVendorCapability.ORDER_QUERY,
                code, message);
    }

    private String safeOrderRejectionMessage(String message, CpsVendorConfig config) {
        if (config != null) {
            for (String secret : new String[]{config.getAppSecret(), config.getAuthToken(), extra(config, "authKey")}) {
                if (secret != null && !secret.isBlank()) message = message.replace(secret, "***");
            }
        }
        message = message.replaceAll("(?i)(authkey|access[_-]?token|token|app[_-]?secret|secret|password|authorization)"
                        + "([\\\"'\\s:=]+)[^,\\\"'\\s}&]+", "$1$2***")
                .replaceAll("(?<!\\d)1[3-9]\\d{9}(?!\\d)", "***")
                .replaceAll("[\\p{Cntrl}]", " ").trim();
        return message.substring(0, Math.min(500, message.length()));
    }

    @Override
    protected CpsPromotionLinkResult rejectPromotionLink(CpsPromotionLinkRequest request, JsonNode response) {
        String upstreamCode = null;
        String upstreamMessage = null;
        if (response != null) {
            for (String name : List.of("getResult", "queryResult", "createResult")) {
                JsonNode result = response.path(name);
                if (!result.isMissingNode() && !result.isNull()) {
                    if (result.has("code")) {
                        upstreamCode = result.path("code").asText(null);
                    }
                    if (result.has("message") || result.has("msg")) {
                        upstreamMessage = firstText(result.path("message"), result.path("msg"));
                    }
                    break;
                }
            }
            if (upstreamCode == null) {
                upstreamCode = response.path("code").asText(null);
            }
            if (upstreamMessage == null) {
                upstreamMessage = firstText(response.path("message"), response.path("msg"), response.path("zh_desc"));
            }
        }
        log.warn("[{}:{}] 转链失败: goodsId={}, upstreamCode={}, upstreamMessage={}",
                getVendorCode(), getPlatformCode(), request.getGoodsId(), upstreamCode, upstreamMessage);
        if (request.isPropagateVendorError()) {
            throw CpsVendorException.upstreamRejected(getVendorCode(), getPlatformCode(),
                    CpsVendorCapability.PROMOTION_LINK,
                    upstreamCode, upstreamMessage);
        }
        Map<String, Object> extra = new LinkedHashMap<>();
        if (upstreamCode != null) {
            extra.put("upstreamCode", upstreamCode);
        }
        if (upstreamMessage != null) {
            extra.put("upstreamMessage", upstreamMessage);
        }
        return CpsPromotionLinkResult.builder()
                .extraFields(extra)
                .build();
    }

    private JsonNode resultNode(JsonNode root, String name) {
        JsonNode result = root.path(name);
        return result.isMissingNode() ? root : result;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private String firstText(JsonNode... nodes) {
        for (JsonNode node : nodes) {
            if (node != null && !node.isMissingNode() && !node.isNull() && !node.asText().isBlank()) {
                return node.asText();
            }
        }
        return null;
    }

    private BigDecimal decimal(JsonNode... nodes) {
        for (JsonNode node : nodes) {
            if (node != null && !node.isMissingNode() && !node.isNull()) {
                try {
                    return new BigDecimal(node.asText());
                } catch (NumberFormatException ignored) {
                    // try next representation
                }
            }
        }
        return null;
    }

    private BigDecimal decimal(Object value) {
        return value == null ? null : decimal(new JsonNode[]{objectMapper.valueToTree(value)});
    }

    private Long longValue(JsonNode... nodes) {
        for (JsonNode node : nodes) {
            if (node != null && node.canConvertToLong()) {
                return node.asLong();
            }
        }
        return null;
    }

    private Long firstLong(JsonNode... nodes) {
        return longValue(nodes);
    }

    private String formatEpoch(Long timestamp) {
        if (timestamp == null || timestamp <= 0) {
            return null;
        }
        long epochMillis = timestamp < 10_000_000_000L ? timestamp * 1000L : timestamp;
        return DATE_TIME_FORMATTER.format(Instant.ofEpochMilli(epochMillis));
    }

    private Long toEpochMillis(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(value, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                    .atZone(ZoneId.of("Asia/Shanghai")).toInstant().toEpochMilli();
        } catch (java.time.format.DateTimeParseException ignored) {
            return parseLong(value, null);
        }
    }

    private Integer integer(Object value, int fallback) {
        Integer parsed = integerOrNull(value);
        return parsed == null ? fallback : parsed;
    }

    private Integer integerOrNull(Object value) {
        if (value == null) return null;
        try { return Integer.valueOf(String.valueOf(value)); } catch (NumberFormatException e) { return null; }
    }

    private Double doubleOrNull(Object value) {
        if (value == null) return null;
        try { return Double.valueOf(String.valueOf(value)); } catch (NumberFormatException e) { return null; }
    }

    private Integer[] integerArray(Object value) {
        if (value == null) return null;
        if (value instanceof Integer[] values) return values;
        if (value instanceof List<?> values) {
            return values.stream().map(this::integerOrNull).toArray(Integer[]::new);
        }
        return new Integer[]{integerOrNull(value)};
    }

    private Long[] longArray(Object value) {
        if (value == null) return null;
        if (value instanceof Long[] values) return values;
        if (value instanceof List<?> values) {
            return values.stream().map(this::longOrNull).toArray(Long[]::new);
        }
        return new Long[]{longOrNull(value)};
    }

    private String string(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Long longOrNull(Object value) {
        return value == null ? null : parseLong(String.valueOf(value), null);
    }

    private Long parseLong(String value, Long fallback) {
        try { return value == null ? fallback : Long.valueOf(value); } catch (NumberFormatException e) { return fallback; }
    }

    private String extra(CpsVendorConfig config, String key) {
        return config == null || config.getExtraConfig() == null ? null : config.getExtraConfig().get(key);
    }

    private String normalizeMode(String value) {
        return value == null ? null : value.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private JdPid parsePid(String value) {
        if (value == null || value.isBlank()) {
            return new JdPid(null, null, null);
        }
        String[] parts = value.trim().split("_");
        if (parts.length >= 3) {
            return new JdPid(parts[0], parts[1], parseLong(parts[2], null));
        }
        Long numeric = parseLong(value.trim(), null);
        return new JdPid(null, null, numeric);
    }

    private record JdPid(String unionId, String siteId, Long positionId) {
    }
}
