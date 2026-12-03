package com.qiji.cps.module.cps.client.dataoke;

import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.enums.CpsPlatformCodeEnum;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

/**
 * 大淘客-拼多多供应商客户端
 *
 * <p>通过大淘客开放平台聚合 API 对接拼多多联盟，迁移自 PddPlatformClientAdapter 的业务逻辑。</p>
 *
 * <p>大淘客拼多多聚合接口的价格字段单位为元；佣金率仍按千分比除以10转为百分比。</p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class DtkPddVendorClient extends AbstractDtkVendorClient {

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.PDD.getCode();
    }

    @Override
    public CpsVendorSearchCapabilityProfile getSearchCapabilityProfile() {
        return CpsVendorSearchCapabilityProfile.builder()
                .supportedSearchModes(List.of("keyword", "goods_id"))
                .supportedSortOptions(List.of(
                        CpsGoodsSelectionOption.of("0", "综合"),
                        CpsGoodsSelectionOption.of("1", "月热销"),
                        CpsGoodsSelectionOption.of("2", "券后价升序"),
                        CpsGoodsSelectionOption.of("3", "券后价降序"),
                        CpsGoodsSelectionOption.of("4", "佣金比例")))
                .supportedFilterKeys(List.of("hasCoupon"))
                .pageLocalFilterKeys(List.of("priceLowerLimit", "priceUpperLimit", "minCommissionRate", "minCommissionAmount"))
                .supportsNativeInitialFeed(false)
                .capabilityDesc("大淘客拼多多支持关键词搜索、有券筛选与排序；初始货源、热词与联想词自动适配平台配置与本地记录")
                .build();
    }

    // ==================== 商品搜索 ====================

    @Override
    protected String getSearchApiPath() {
        return "/dels/pdd/goods/search";
    }

    @Override
    protected Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("keyword", request.getKeyword());
        params.put("page", request.getPageNo());
        params.put("pageSize", request.getPageSize());
        params.put("version", "v1.0.0");
        if (request.getHasCoupon() != null) {
            params.put("withCoupon", request.getHasCoupon());
        }
        if (request.getSortType() != null) {
            params.put("sortType", convertSortType(request.getSortType()));
        }
        // 使用配置中的默认推广位
        if (config.getDefaultAdzoneId() != null) {
            params.put("pid", config.getDefaultAdzoneId());
        }
        return params;
    }

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode response, CpsGoodsSearchRequest request) {
        JsonNode data = response.path("data");
        JsonNode goodsList = data.path("goodsList");
        List<CpsGoodsItem> list = new ArrayList<>();
        if (goodsList.isArray()) {
            for (JsonNode item : goodsList) {
                list.add(parsePddGoodsItem(item));
            }
        }
        long total = data.path("totalCount").asLong(-1);
        return CpsGoodsSearchResult.builder()
                .list(list)
                .total(total)
                .pageNo(request.getPageNo())
                .pageSize(request.getPageSize())
                .nextPageId(data.path("listId").asText(null))
                .build();
    }

    // ==================== 推广转链 ====================

    @Override
    protected String getPromotionLinkApiPath() {
        return "/dels/pdd/kit/goods-prom-generate";
    }

    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("goodsSign", request.getGoodsSign() != null ? request.getGoodsSign() : request.getGoodsId());
        params.put("pid", request.getAdzoneId() != null ? request.getAdzoneId() : config.getDefaultAdzoneId());
        params.put("version", "1.0.0");
        if (request.getExternalId() != null) {
            try {
                params.put("customParameters", objectMapper.writeValueAsString(
                        Map.of("uid", request.getExternalId())));
            } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
                throw new IllegalStateException("拼多多归因参数序列化失败", e);
            }
        }
        return params;
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode response) {
        JsonNode data = response.path("data");
        return CpsPromotionLinkResult.builder()
                .shortUrl(data.path("mobileShortUrl").asText(null))
                .longUrl(data.path("mobileUrl").asText(null))
                .mobileUrl(data.path("mobileUrl").asText(null))
                .build();
    }

    // ==================== 订单查询 ====================

    @Override
    protected String getOrderQueryApiPath() {
        return "/dels/pdd/order/get-order-list";
    }

    @Override
    protected Map<String, Object> buildOrderQueryParams(CpsOrderQueryRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("startTime", request.getStartTime());
        params.put("endTime", request.getEndTime());
        params.put("page", request.getPageNo());
        params.put("pageSize", request.getPageSize());
        params.put("version", "v1.0.0");
        if (request.getQueryType() != null) {
            params.put("queryOrderType", switch (request.getQueryType()) {
                case 1, 2 -> 1;
                case 3 -> 2;
                case 4 -> 3;
                default -> throw new IllegalArgumentException(
                        "Unsupported Dataoke PDD queryType: " + request.getQueryType());
            });
        }
        if (config.getDefaultAdzoneId() != null) {
            params.put("pid", config.getDefaultAdzoneId());
        }
        return params;
    }

    @Override
    protected List<CpsOrderDTO> parseOrderQueryResponse(JsonNode response) {
        List<CpsOrderDTO> orders = new ArrayList<>();
        JsonNode data = response.path("data");
        JsonNode list = data.path("orderList");
        if (list.isArray()) {
            for (JsonNode item : list) {
                orders.add(parsePddOrder(item));
            }
        }
        return orders;
    }

    // ==================== 连接测试 ====================

    @Override
    protected String getTestConnectionApiPath() {
        return "/dels/pdd/goods/search";
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        Map<String, Object> params = new HashMap<>();
        params.put("version", "v1.0.0");
        params.put("keyword", "手机");
        params.put("page", 1);
        params.put("pageSize", 1);
        return params;
    }

    // ==================== 私有方法 ====================

    private CpsGoodsItem parsePddGoodsItem(JsonNode item) {
        String minNormalPriceStr = item.path("minNormalPrice").asText("0");
        String minGroupPriceStr = item.path("minGroupPrice").asText("0");
        BigDecimal normalPrice = parseSafeDecimal(minNormalPriceStr);
        BigDecimal groupPrice = parseSafeDecimal(minGroupPriceStr);

        String couponDiscountStr = item.path("couponDiscount").asText("0");
        BigDecimal couponAmount = parseSafeDecimal(couponDiscountStr);

        BigDecimal commissionRate = parseSafeDecimal(item.path("promotionRate").asText("0"));
        BigDecimal commissionRatePct = commissionRate != null ? commissionRate.divide(BigDecimal.valueOf(10)) : null;

        return CpsGoodsItem.builder()
                .goodsId(item.path("goodsSign").asText(null))
                .goodsSign(item.path("goodsSign").asText(null))
                .platformCode(getPlatformCode())
                .title(item.path("goodsName").asText(null))
                .mainPic(item.path("goodsImageUrl").asText(null))
                .originalPrice(normalPrice)
                .actualPrice(groupPrice)
                .couponPrice(couponAmount)
                .commissionRate(commissionRatePct)
                .shopName(item.path("mallName").asText(null))
                .brandName(item.path("brandName").asText(null))
                .build();
    }

    private CpsOrderDTO parsePddOrder(JsonNode item) {
        int rawStatus = item.path("orderStatus").asInt(-1);
        int mappedStatus = mapPddNativeOrderStatus(rawStatus);
        int refundTag = (rawStatus == 4 || rawStatus == 10) ? 1 : 0;
        String rawCustomParams = firstText(item, "customParameters", "custom_parameters");
        BigDecimal rawRate = parseDecimal(item, "promotionRate");
        BigDecimal commissionRatePct = rawRate != null ? rawRate.divide(BigDecimal.TEN) : null;
        return CpsOrderDTO.builder()
                .platformCode(getPlatformCode())
                .vendorCode(getVendorCode())
                .platformOrderId(item.path("orderSn").asText(null))
                .itemId(item.path("goodsSign").asText(null))
                .itemTitle(item.path("goodsName").asText(null))
                .finalPrice(parseDecimal(item, "orderAmount"))
                .commissionRate(commissionRatePct)
                .commissionAmount(parseDecimal(item, "promotionAmount"))
                .platformStatus(mappedStatus)
                .refundTag(refundTag)
                .orderTime(firstText(item, "orderCreateTime", "order_create_time"))
                .payTime(firstText(item, "orderPayTime", "order_pay_time"))
                .receiveTime(firstText(item, "orderReceiveTime", "order_receive_time"))
                .settleTime(firstText(item, "orderSettleTime", "order_settle_time"))
                .platformUpdateTime(firstText(item, "orderModifyAt", "order_modify_at"))
                .adzoneId(firstText(item, "pid", "pId"))
                .externalId(unwrapCustomParametersUid(rawCustomParams))
                .build();
    }

    private int mapPddNativeOrderStatus(int rawStatus) {
        return switch (rawStatus) {
            case -1 -> 0;
            case 0, 1 -> 1;
            case 2, 3 -> 2;
            case 5 -> 3;
            case 4, 8, 10 -> -1;
            default -> rawStatus;
        };
    }

    private String unwrapCustomParametersUid(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            try {
                JsonNode node = objectMapper.readTree(trimmed);
                String uid = firstText(node, "uid", "sid", "externalId", "external_id");
                if (uid != null) {
                    return uid;
                }
            } catch (Exception ignored) {
                // Fall back to raw value if not valid JSON.
            }
        }
        return trimmed;
    }

    private Integer convertSortType(Integer sortType) {
        return switch (sortType) {
            case 1 -> 6;  // 销量降序
            case 2 -> 3;  // 价格升序
            case 3 -> 4;  // 价格降序
            case 4 -> 2;  // 佣金率降序
            default -> 0; // 综合排序
        };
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
