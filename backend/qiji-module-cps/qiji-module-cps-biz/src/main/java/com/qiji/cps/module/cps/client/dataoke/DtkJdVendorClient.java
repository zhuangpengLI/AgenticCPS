package com.qiji.cps.module.cps.client.dataoke;

import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.enums.CpsPlatformCodeEnum;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

/**
 * 大淘客-京东供应商客户端
 *
 * <p>通过大淘客开放平台聚合 API 对接京东联盟，迁移自 JdPlatformClientAdapter 的业务逻辑。</p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class DtkJdVendorClient extends AbstractDtkVendorClient {

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.JD.getCode();
    }

    @Override
    public CpsVendorSearchCapabilityProfile getSearchCapabilityProfile() {
        return CpsVendorSearchCapabilityProfile.builder()
                .supportedSearchModes(List.of("keyword", "goods_id"))
                .supportedSortOptions(List.of(CpsGoodsSelectionOption.of("0", "综合")))
                .supportedFilterKeys(List.of("priceLowerLimit", "priceUpperLimit", "hasCoupon"))
                .pageLocalFilterKeys(List.of("minCommissionRate", "minCommissionAmount"))
                .supportsNativeInitialFeed(false)
                .capabilityDesc("大淘客京东支持关键词搜索、价格与有券筛选；初始货源、热词与联想词自动适配平台配置与本地记录")
                .build();
    }

    // ==================== 商品搜索 ====================

    @Override
    protected String getSearchApiPath() {
        return "/dels/jd/goods/search";
    }

    @Override
    protected Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("keyword", request.getKeyword());
        params.put("pageNo", request.getPageNo());
        params.put("pageSize", request.getPageSize());
        params.put("version", "v1.0.0");
        if (request.getPriceLowerLimit() != null) {
            params.put("priceFrom", request.getPriceLowerLimit());
        }
        if (request.getPriceUpperLimit() != null) {
            params.put("priceTo", request.getPriceUpperLimit());
        }
        if (request.getHasCoupon() != null) {
            params.put("isCoupon", request.getHasCoupon());
        }
        return params;
    }

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode response, CpsGoodsSearchRequest request) {
        JsonNode data = response.path("data");
        JsonNode list = data.path("list");
        List<CpsGoodsItem> goodsList = new ArrayList<>();
        if (list.isArray()) {
            for (JsonNode item : list) {
                goodsList.add(parseJdGoodsItem(item));
            }
        }
        long totalNum = data.path("totalNum").asLong(-1);
        return CpsGoodsSearchResult.builder()
                .list(goodsList)
                .total(totalNum)
                .pageNo(request.getPageNo())
                .pageSize(request.getPageSize())
                .build();
    }

    // ==================== 推广转链 ====================

    @Override
    protected String getPromotionLinkApiPath() {
        return "/dels/jd/kit/promotion-union-convert";
    }

    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        String materialId = request.getItemLink() != null ? request.getItemLink()
                : "https://item.jd.com/" + request.getGoodsId() + ".html";
        params.put("materialId", materialId);
        String unionId = firstNonBlankExtraConfig(
                getExtraConfig(config, "unionId"), getExtraConfig(config, "union_id"), config.getAuthToken());
        if (unionId != null) {
            params.put("unionId", unionId); // 京东联盟 unionId
        }
        String positionId = extractJdPositionId(firstNonBlankExtraConfig(
                request.getAdzoneId(), config.getDefaultAdzoneId()));
        if (positionId != null) {
            params.put("positionId", positionId);
        }
        params.put("chainType", 2); // 短链
        params.put("version", "1.0.0");
        String subUnionId = firstNonBlankExtraConfig(request.getExternalId(), request.getChannelId());
        if (subUnionId != null) {
            params.put("subUnionId", subUnionId);
        }
        return params;
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode response) {
        JsonNode data = response.path("data");
        return CpsPromotionLinkResult.builder()
                .shortUrl(data.path("shortURL").asText(null))
                .longUrl(data.path("clickURL").asText(null))
                .build();
    }

    // ==================== 订单查询 ====================

    @Override
    protected String getOrderQueryApiPath() {
        return "/dels/jd/order/get-official-order-list";
    }

    @Override
    protected Map<String, Object> buildOrderQueryParams(CpsOrderQueryRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("startTime", request.getStartTime());
        params.put("endTime", request.getEndTime());
        params.put("pageNo", request.getPageNo());
        String orderKey = firstNonBlankExtraConfig(
                getExtraConfig(config, "authKey"), getExtraConfig(config, "orderKey"), config.getAuthToken());
        if (orderKey != null) {
            params.put("key", orderKey); // 京东推客授权key
        }
        params.put("version", "1.0.0");
        int queryType = request.getQueryType() == null ? 1 : request.getQueryType();
        params.put("type", switch (queryType) {
            case 1 -> 1;
            case 3 -> 2;
            case 4 -> 3;
            default -> throw new IllegalArgumentException(
                    "Dataoke JD order query only supports CREATED(1), SETTLED(3), UPDATED(4)");
        });
        return params;
    }

    @Override
    protected List<CpsOrderDTO> parseOrderQueryResponse(JsonNode response) {
        List<CpsOrderDTO> orders = new ArrayList<>();
        JsonNode data = response.path("data");
        if (data.isArray()) {
            for (JsonNode item : data) {
                orders.add(parseJdOrder(item));
            }
        }
        return orders;
    }

    // ==================== 连接测试 ====================

    @Override
    protected String getTestConnectionApiPath() {
        return "/dels/jd/goods/search";
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        Map<String, Object> params = new HashMap<>();
        params.put("version", "v1.0.0");
        params.put("cid1", 1L);
        params.put("pageNo", 1);
        params.put("pageSize", 1);
        params.put("keyword", "手机");
        return params;
    }

    // ==================== 私有方法 ====================

    private CpsGoodsItem parseJdGoodsItem(JsonNode item) {
        BigDecimal price = parseDecimal(item, "price");
        BigDecimal lowestPrice = parseDecimal(item, "lowestCouponPrice");
        return CpsGoodsItem.builder()
                .goodsId(item.path("skuId").asText(null))
                .platformCode(getPlatformCode())
                .title(item.path("skuName").asText(null))
                .mainPic(item.path("whiteImage").asText(null))
                .originalPrice(price)
                .actualPrice(lowestPrice != null ? lowestPrice : price)
                .commissionRate(parseDecimal(item, "commissionShare"))
                .monthSales(item.path("inOrderCount30Days").asLong(0))
                .shopName(item.path("shopName").asText(null))
                .shopType("g".equals(item.path("owner").asText()) ? 1 : 0)
                .itemLink("https://item.jd.com/" + item.path("skuId").asText() + ".html")
                .brandName(item.path("brandName").asText(null))
                .build();
    }

    private CpsOrderDTO parseJdOrder(JsonNode item) {
        String sourceOrder=item.path("orderId").asText(null),sku=item.path("skuId").asText(null);
        if(sourceOrder==null || sku==null) throw new com.qiji.cps.module.cps.client.CpsVendorException("JD order line identity missing");
        Map<String,Object> evidence=new java.util.LinkedHashMap<>();
        evidence.put("validCode",item.path("validCode").asText()); evidence.put("payMonth",item.path("payMonth").asText());
        evidence.put("statusReviewRequired",!com.qiji.cps.module.cps.client.common.JdOrderSemantics.known(item.path("validCode").asInt(-1)));
        if(item.path("skuReturnNum").asInt(0)>0 && item.path("skuReturnNum").asInt(0)<item.path("skuNum").asInt(0)) evidence.put("refundReviewRequired",true);
        return CpsOrderDTO.builder()
                .platformCode(getPlatformCode())
                .vendorCode(getVendorCode()).platformOrderId(sourceOrder+":"+sku).parentOrderId(sourceOrder)
                .itemId(item.path("skuId").asText(null))
                .itemTitle(item.path("skuName").asText(null))
                .finalPrice(parseDecimal(item, "actualPrice"))
                .commissionRate(parseDecimal(item, "commissionShare"))
                .commissionAmount(parseDecimal(item, "commission"))
                .platformStatus(com.qiji.cps.module.cps.client.common.JdOrderSemantics.status(item.path("validCode").asInt(-1),item.path("payMonth").asText(null),java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai"))))
                .orderTime(item.path("orderTime").asText(null))
                .payTime(item.path("orderPayTime").asText(null)).receiveTime(item.path("finishTime").asText(null))
                .settleTime(com.qiji.cps.module.cps.client.common.JdOrderSemantics.settlementTime(item.path("payMonth").asText(null)))
                .platformUpdateTime(item.path("modifyTime").asText(null)).extraFields(evidence)
                .adzoneId(item.path("positionId").asText(null))
                .externalId(firstText(item, "subUnionId", "sub_union_id", "subunionid"))
                .build();
    }

    private String extractJdPositionId(String rawAdzoneId) {
        if (rawAdzoneId == null || rawAdzoneId.isBlank()) {
            return null;
        }
        String trimmed = rawAdzoneId.trim();
        if (trimmed.matches("\\d+_\\d+_\\d+")) {
            return trimmed.substring(trimmed.lastIndexOf('_') + 1);
        }
        return trimmed.matches("\\d+") ? trimmed : null;
    }

    private String firstText(JsonNode node, String... fieldNames) {
        for (String fieldName : fieldNames) {
            String value = node.path(fieldName).asText(null);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

}
