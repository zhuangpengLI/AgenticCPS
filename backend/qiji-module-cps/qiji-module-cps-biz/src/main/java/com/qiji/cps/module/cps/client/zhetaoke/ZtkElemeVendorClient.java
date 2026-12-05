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

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 折淘客-饿了么（淘宝闪购）供应商客户端
 *
 * <p>基于折淘客开放平台饿了么接口（https://www.zhetaoke.com/one/api3.aspx）：
 * <ul>
 *   <li>活动转链：{@code POST/GET /api/open_eleme_generateLink.ashx}（{@code customer_id} 限 11 位数字）</li>
 *   <li>官方活动转链兼容：{@code GET /api/open_activitylink_get.ashx}</li>
 *   <li>订单查询：{@code GET /api/open_lianmeng_orderList.ashx}（{@code san_pingtai_id=8}）</li>
 *   <li>活动列表/连通测试：{@code GET /api/api_activity.ashx?type=11}</li>
 * </ul>
 * </p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class ZtkElemeVendorClient extends AbstractZtkVendorClient {

    public static final String LINK_PATH = "/api/open_eleme_generateLink.ashx";
    public static final String OFFICIAL_ACTIVITY_LINK_PATH = "/api/open_activitylink_get.ashx";
    public static final String ACTIVITY_LIST_PATH = "/api/api_activity.ashx";

    private static final String SAN_PINGTAI_ELEME = "8";

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.ELEME.getCode();
    }

    @Override
    public Set<CpsVendorCapability> getCapabilities() {
        return EnumSet.of(
                CpsVendorCapability.PROMOTION_LINK,
                CpsVendorCapability.ORDER_QUERY,
                CpsVendorCapability.CONNECTION_TEST);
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
    protected String getSearchApiPath() {
        return ACTIVITY_LIST_PATH;
    }

    @Override
    protected Map<String, Object> buildSearchParams(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        return Map.of();
    }

    @Override
    protected CpsGoodsSearchResult parseSearchResponse(JsonNode responseRoot, CpsGoodsSearchRequest request) {
        return buildEmptyResult(request, "折淘客饿了么（淘宝闪购）仅提供活动转链与订单同步，请从活动广场选取活动");
    }

    @Override
    public CpsGoodsSearchResult searchGoods(CpsGoodsSearchRequest request, CpsVendorConfig config) {
        return buildEmptyResult(request, "折淘客饿了么（淘宝闪购）仅提供活动转链与订单同步，请从活动广场选取活动");
    }

    // ==================== 推广转链 ====================

    @Override
    protected String getPromotionLinkApiPath() {
        return LINK_PATH;
    }

    @Override
    public CpsPromotionLinkResult generatePromotionLink(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        try {
            boolean useOfficialActivity = "official_activity".equalsIgnoreCase(getExtraConfig(config, "linkMode"));
            if (useOfficialActivity) {
                Map<String, Object> params = buildOfficialActivityLinkParams(request, config);
                JsonNode response = executeRequest(OFFICIAL_ACTIVITY_LINK_PATH, params, config);
                if (response == null || !isSuccessResponse(response)) {
                    return rejectPromotionLink(request, response);
                }
                return parsePromotionLinkResponse(response);
            }
            Map<String, Object> params = buildPromotionLinkParams(request, config);
            String fullUrl = resolveApiBaseUrl(LINK_PATH, config) + LINK_PATH;
            JsonNode response = executePostRequest(fullUrl, params, config);
            if (response == null || !isSuccessResponse(response)) {
                return rejectPromotionLink(request, response);
            }
            return parsePromotionLinkResponse(response);
        } catch (CpsVendorException e) {
            throw e;
        } catch (Exception e) {
            log.error("[{}:{}] 饿了么转链异常: activityId={}, type={}",
                    getVendorCode(), getPlatformCode(), request.getGoodsId(), e.getClass().getSimpleName());
            return null;
        }
    }

    @Override
    protected Map<String, Object> buildPromotionLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("sid", resolveSid(config));
        params.put("activity_id", firstNonBlank(request.getGoodsId(), getExtraConfig(config, "defaultActivityId"), "10144"));
        String customerId = sanitizeNumericCustomerId(firstNonBlank(request.getExternalId(), request.getChannelId()), 11);
        if (hasText(customerId)) {
            params.put("customer_id", customerId);
        }
        return params;
    }

    private Map<String, Object> buildOfficialActivityLinkParams(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("sid", resolveSid(config));
        String pid = firstNonBlank(request.getAdzoneId(), config.getDefaultAdzoneId());
        String[] parts = splitTaobaoPid(pid);
        if (parts != null) {
            params.put("site_id", parts[0]);
            params.put("adzone_id", parts[1]);
        }
        params.put("promotion_scene_id", firstNonBlank(request.getGoodsId(), getExtraConfig(config, "defaultActivityId")));
        if (hasText(request.getRelationId())) {
            params.put("relation_id", request.getRelationId().trim());
        }
        return params;
    }

    @Override
    protected CpsPromotionLinkResult parsePromotionLinkResponse(JsonNode responseRoot) {
        JsonNode data = responseRoot.path("alibaba_alsc_union_eleme_promotion_officialactivity_get_response")
                .path("data");
        JsonNode link = data.path("link");
        if (!link.isObject()) {
            JsonNode tbAct = responseRoot.path("tbk_activity_info_get_response").path("data");
            link = tbAct.isObject() ? tbAct : (responseRoot.path("data").isObject() ? responseRoot.path("data") : responseRoot);
        }
        String shortUrl = normalizeUrl(firstText(link, "h5_short_link", "short_click_url", "click_url"));
        String longUrl = normalizeUrl(firstText(link, "h5_url", "click_url"));
        String mobileUrl = firstText(link, "ele_scheme_url", "alipay_mini_url", "wx_path");
        Map<String, Object> extraFields = selectedFields(link,
                "mini_qrcode", "tb_mini_qrcode", "wx_appid", "wx_path", "alipay_mini_url", "picture", "ele_scheme_url");
        return CpsPromotionLinkResult.builder()
                .shortUrl(firstNonBlank(shortUrl, longUrl))
                .longUrl(longUrl)
                .mobileUrl(mobileUrl)
                .tpwd(firstText(link, "full_taobao_word", "tkl", "tpwd"))
                .extraFields(extraFields)
                .rawPayload(responseRoot.toString())
                .build();
    }

    // ==================== 订单查询（联盟统一订单 san_pingtai_id=8） ====================

    @Override
    protected String getOrderQueryApiPath() {
        return LIANMENG_ORDER_PATH;
    }

    @Override
    protected Map<String, Object> buildOrderQueryParams(CpsOrderQueryRequest request, CpsVendorConfig config) {
        return buildLianmengOrderParams(request, config, SAN_PINGTAI_ELEME);
    }

    @Override
    public CpsOrderPageResult queryOrderPage(CpsOrderQueryRequest request, CpsVendorConfig config) {
        return executeLianmengOrderPage(request, config, LIANMENG_ORDER_PATH, SAN_PINGTAI_ELEME,
                CpsPlatformCodeEnum.ELEME.getCode());
    }

    @Override
    protected List<CpsOrderDTO> parseOrderQueryResponse(JsonNode responseRoot) {
        return parseLianmengOrders(responseRoot, CpsPlatformCodeEnum.ELEME.getCode());
    }

    @Override
    protected CpsOrderPageResult resolveOrderPageResult(JsonNode response, CpsOrderQueryRequest request,
                                                        List<CpsOrderDTO> orders) {
        return resolveZtkArrayOrderPageResult(response, request, orders, 50);
    }

    // ==================== 连接测试 ====================

    @Override
    protected String getTestConnectionApiPath() {
        return ACTIVITY_LIST_PATH;
    }

    @Override
    protected Map<String, Object> buildTestConnectionParams() {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("type", "11");
        return params;
    }

}
