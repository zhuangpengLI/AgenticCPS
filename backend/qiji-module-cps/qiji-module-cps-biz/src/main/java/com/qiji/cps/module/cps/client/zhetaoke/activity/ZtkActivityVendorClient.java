package com.qiji.cps.module.cps.client.zhetaoke.activity;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qiji.cps.module.cps.client.CpsThirdPartyActivityVendorClient;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkRequest;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkResult;
import com.qiji.cps.module.cps.client.dto.CpsThirdPartyActivity;
import com.qiji.cps.module.cps.client.dto.CpsThirdPartyActivityRequest;
import com.qiji.cps.module.cps.client.dto.CpsThirdPartyPage;
import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import com.qiji.cps.module.cps.client.zhetaoke.AbstractZtkVendorClient;
import com.qiji.cps.module.cps.enums.CpsPlatformCodeEnum;
import com.qiji.cps.module.cps.enums.CpsVendorCodeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 折淘客 / 折京客官方活动与实时线报统一适配器。
 *
 * <p>覆盖以下官方接口：
 * <ul>
 *   <li>淘宝/美团/饿了么/京东官方活动：{@code GET /api/api_activity.ashx}（{@code type=0/10/11/12}）</li>
 *   <li>抖音官方活动列表：{@code GET /api/open_douyin_activity_list.ashx}</li>
 *   <li>实时线报（按需开启）：{@code GET /api/api_xianbao.ashx}（{@code status=301} 表示近 24 小时无新数据）</li>
 *   <li>活动实时转链：淘宝 {@code open_activitylink_get.ashx}、美团 {@code open_meituan_generateLink.ashx}、
 *       饿了么 {@code open_eleme_generateLink.ashx}、京东 {@code open_jing_union_open_promotion_byunionid_get.ashx}、
 *       抖音 {@code open_douyin_zhuanlian_activity.ashx}</li>
 * </ul>
 * </p>
 */
@Slf4j
@Component
public class ZtkActivityVendorClient implements CpsThirdPartyActivityVendorClient {

    public static final String SOURCE_ZHETAOKE = CpsVendorCodeEnum.ZHETAOKE.getCode();
    public static final String EXTERNAL_PREFIX = "ztk:";
    public static final String ACTIVITY_LIST_PATH = "/api/api_activity.ashx";
    public static final String DOUYIN_ACTIVITY_LIST_PATH = "/api/open_douyin_activity_list.ashx";
    public static final String XIANBAO_LIST_PATH = "/api/api_xianbao.ashx";

    public static final String TAOBAO_ACTIVITY_LINK_PATH = "/api/open_activitylink_get.ashx";
    public static final String MEITUAN_ACTIVITY_LINK_PATH = "/api/open_meituan_generateLink.ashx";
    public static final String ELEME_ACTIVITY_LINK_PATH = "/api/open_eleme_generateLink.ashx";
    public static final String JD_ACTIVITY_LINK_PATH = "/api/open_jing_union_open_promotion_byunionid_get.ashx";
    public static final String DOUYIN_ACTIVITY_LINK_PATH = "/api/open_douyin_zhuanlian_activity.ashx";

    private static final int HTTP_TIMEOUT = 6000;
    private static final ZoneId SHANGHAI_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final ObjectMapper objectMapper;

    public ZtkActivityVendorClient() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    @Override
    public String getVendorCode() {
        return SOURCE_ZHETAOKE;
    }

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.TAOBAO.getCode();
    }

    @Override
    public CpsThirdPartyPage<CpsThirdPartyActivity> fetchActivities(CpsThirdPartyActivityRequest request,
                                                                    CpsVendorConfig config) {
        int pageNo = request != null && request.getPageNo() != null && request.getPageNo() > 0
                ? request.getPageNo() : 1;
        int pageSize = request != null && request.getPageSize() != null && request.getPageSize() > 0
                ? Math.min(request.getPageSize(), 50) : 20;
        if (config == null || !StringUtils.hasText(config.getAppKey())) {
            return emptyPage(pageNo, pageSize);
        }

        String requestedPlatform = request == null ? null : normalizePlatform(request.getPlatformCode());
        String keyword = request == null ? null : trimToNull(request.getKeyword());
        List<CpsThirdPartyActivity> collected = new ArrayList<>();
        boolean hasMore = false;

        // 1. 官方活动列表（仅第 1 页全量返回，避免重复拉取；抖音接口支持翻页）
        if (pageNo == 1) {
            List<String> targetPlatforms = resolveOfficialActivityPlatforms(requestedPlatform);
            for (String platform : targetPlatforms) {
                if (CpsPlatformCodeEnum.DOUYIN.getCode().equals(platform)) {
                    continue;
                }
                List<CpsThirdPartyActivity> items = fetchZtkOfficialActivitiesByPlatform(platform, keyword, config);
                collected.addAll(items);
            }
        }

        // 2. 抖音官方活动（支持分页，需 sid）
        if ((requestedPlatform == null || CpsPlatformCodeEnum.DOUYIN.getCode().equals(requestedPlatform))
                && StringUtils.hasText(resolveSid(config))) {
            DouyinActivityPage dyPage = fetchDouyinActivities(pageNo, pageSize, keyword, config);
            collected.addAll(dyPage.items);
            hasMore = hasMore || dyPage.hasMore;
        }

        // 3. 实时线报（按需开启：extraConfig.enableXianbao=true 或配置了 xianbaoGroupIds）
        if (isXianbaoEnabled(config)) {
            XianbaoPage xbPage = fetchXianbaoActivities(pageNo, Math.min(pageSize, 10), requestedPlatform, keyword, config);
            collected.addAll(xbPage.items);
            hasMore = hasMore || xbPage.hasMore;
        }

        return CpsThirdPartyPage.<CpsThirdPartyActivity>builder()
                .list(collected)
                .total(hasMore ? (long) (pageNo + 1) * pageSize : (long) (pageNo - 1) * pageSize + collected.size())
                .pageNo(pageNo)
                .pageSize(pageSize)
                .nextPageId(hasMore ? String.valueOf(pageNo + 1) : null)
                .build();
    }

    /**
     * 按活动所属平台调用折淘客对应活动转链接口。
     */
    public CpsPromotionLinkResult generateActivityLink(String platformCode,
                                                       CpsPromotionLinkRequest request,
                                                       CpsVendorConfig config) {
        if (request == null || config == null || !StringUtils.hasText(config.getAppKey())) {
            return null;
        }
        String normalizedPlatform = normalizePlatform(platformCode);
        if (!StringUtils.hasText(normalizedPlatform)) {
            normalizedPlatform = CpsPlatformCodeEnum.TAOBAO.getCode();
        }
        return switch (normalizedPlatform) {
            case "taobao" -> generateTaobaoActivityLink(request, config);
            case "meituan" -> generateMeituanActivityLink(request, config);
            case "eleme" -> generateElemeActivityLink(request, config);
            case "jd" -> generateJdActivityLink(request, config);
            case "douyin" -> generateDouyinActivityLink(request, config);
            default -> null;
        };
    }

    private CpsPromotionLinkResult generateTaobaoActivityLink(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        String sid = resolveSid(config);
        String pid = firstText(request.getAdzoneId(), config.getDefaultAdzoneId());
        String[] parts = splitTaobaoPid(pid);
        if (!StringUtils.hasText(sid) || parts == null || !StringUtils.hasText(request.getGoodsId())) {
            return null;
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("appkey", config.getAppKey().trim());
        params.put("sid", sid);
        params.put("site_id", parts[0]);
        params.put("adzone_id", parts[1]);
        params.put("promotion_scene_id", request.getGoodsId().trim());
        if (StringUtils.hasText(request.getRelationId())) {
            params.put("relation_id", request.getRelationId().trim());
        } else if (StringUtils.hasText(request.getChannelId())) {
            params.put("relation_id", request.getChannelId().trim());
        }
        JsonNode root = executeGet(resolveApiBaseUrl(TAOBAO_ACTIVITY_LINK_PATH, config) + TAOBAO_ACTIVITY_LINK_PATH, params);
        if (root == null) {
            return null;
        }
        JsonNode data = root.path("tbk_activity_info_get_response").path("data");
        if (!data.isObject()) {
            data = root.path("data").isObject() ? root.path("data") : root;
        }
        String shortUrl = firstText(text(data, "short_click_url"), text(data, "click_url"));
        String longUrl = firstText(text(data, "click_url"), shortUrl);
        if (!StringUtils.hasText(shortUrl) && !StringUtils.hasText(longUrl)) {
            return null;
        }
        return CpsPromotionLinkResult.builder()
                .shortUrl(shortUrl)
                .longUrl(longUrl)
                .tpwd(firstText(text(data, "tkl"), text(data, "tpwd")))
                .rawPayload(root.toString())
                .build();
    }

    private CpsPromotionLinkResult generateMeituanActivityLink(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        String sid = resolveSid(config);
        String actId = firstText(request.getGoodsId(), request.getItemLink());
        if (!StringUtils.hasText(sid) || !StringUtils.hasText(actId)) {
            return null;
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("appkey", config.getAppKey().trim());
        params.put("sid", sid);
        params.put("actId", actId);
        params.put("linkType", firstText(getExtraConfig(config, "linkType"), "2"));
        String customerId = sanitizeDigits(firstText(request.getExternalId(), request.getChannelId()), 11);
        if (StringUtils.hasText(customerId)) {
            params.put("customer_id", customerId);
        }
        JsonNode root = executePost(resolveApiBaseUrl(MEITUAN_ACTIVITY_LINK_PATH, config) + MEITUAN_ACTIVITY_LINK_PATH, params);
        if (root == null) {
            return null;
        }
        String dataUrl = text(root, "data");
        if (!StringUtils.hasText(dataUrl)) {
            return null;
        }
        return CpsPromotionLinkResult.builder()
                .shortUrl(dataUrl)
                .longUrl(dataUrl)
                .rawPayload(root.toString())
                .build();
    }

    private CpsPromotionLinkResult generateElemeActivityLink(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        String sid = resolveSid(config);
        String activityId = request.getGoodsId();
        if (!StringUtils.hasText(sid) || !StringUtils.hasText(activityId)) {
            return null;
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("appkey", config.getAppKey().trim());
        params.put("sid", sid);
        params.put("activity_id", activityId.trim());
        String customerId = sanitizeDigits(firstText(request.getExternalId(), request.getChannelId()), 11);
        if (StringUtils.hasText(customerId)) {
            params.put("customer_id", customerId);
        }
        JsonNode root = executePost(resolveApiBaseUrl(ELEME_ACTIVITY_LINK_PATH, config) + ELEME_ACTIVITY_LINK_PATH, params);
        if (root == null) {
            return null;
        }
        JsonNode link = root.path("alibaba_alsc_union_eleme_promotion_officialactivity_get_response")
                .path("data").path("link");
        if (!link.isObject()) {
            link = root.path("data").isObject() ? root.path("data") : root;
        }
        String shortUrl = firstText(text(link, "h5_short_link"), text(link, "h5_url"));
        String longUrl = firstText(text(link, "h5_url"), shortUrl);
        if (!StringUtils.hasText(shortUrl) && !StringUtils.hasText(longUrl)) {
            return null;
        }
        return CpsPromotionLinkResult.builder()
                .shortUrl(shortUrl)
                .longUrl(longUrl)
                .mobileUrl(firstText(text(link, "ele_scheme_url"), text(link, "alipay_mini_url")))
                .tpwd(firstText(text(link, "full_taobao_word"), text(link, "tkl")))
                .rawPayload(root.toString())
                .build();
    }

    private CpsPromotionLinkResult generateJdActivityLink(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        String unionId = firstText(getExtraConfig(config, "unionId"), getExtraConfig(config, "union_id"), config.getAuthToken());
        String material = firstText(request.getItemLink(), request.getGoodsId());
        if (!StringUtils.hasText(unionId) || !StringUtils.hasText(material)) {
            return null;
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("appkey", config.getAppKey().trim());
        params.put("unionId", unionId);
        params.put("materialId", material);
        params.put("chainType", "3");
        String positionId = firstText(request.getAdzoneId(), config.getDefaultAdzoneId());
        if (StringUtils.hasText(positionId)) {
            params.put("positionId", positionId);
        }
        String subUnionId = firstText(request.getExternalId(), request.getChannelId());
        if (StringUtils.hasText(subUnionId)) {
            params.put("subUnionId", subUnionId);
        }
        JsonNode root = executePost(resolveApiBaseUrl(JD_ACTIVITY_LINK_PATH, config) + JD_ACTIVITY_LINK_PATH, params);
        if (root == null) {
            return null;
        }
        JsonNode data = root;
        if (root.has("jd_union_open_promotion_byunionid_get_response")) {
            JsonNode wrapper = root.path("jd_union_open_promotion_byunionid_get_response");
            JsonNode getResult = parseEmbeddedJson(wrapper.has("getResult") ? wrapper.path("getResult") : wrapper.path("result"));
            if (getResult != null && getResult.path("data").isObject()) {
                data = getResult.path("data");
            }
        }
        String shortUrl = firstText(text(data, "shortURL"), text(data, "clickURL"));
        String longUrl = firstText(text(data, "clickURL"), shortUrl);
        if (!StringUtils.hasText(shortUrl) && !StringUtils.hasText(longUrl)) {
            return null;
        }
        return CpsPromotionLinkResult.builder()
                .shortUrl(shortUrl)
                .longUrl(longUrl)
                .rawPayload(root.toString())
                .build();
    }

    private CpsPromotionLinkResult generateDouyinActivityLink(CpsPromotionLinkRequest request, CpsVendorConfig config) {
        String sid = resolveSid(config);
        String materialId = request.getGoodsId();
        if (!StringUtils.hasText(sid) || !StringUtils.hasText(materialId)) {
            return null;
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("appkey", config.getAppKey().trim());
        params.put("sid", sid);
        params.put("material_id", materialId.trim());
        if (StringUtils.hasText(request.getExternalId())) {
            params.put("external_info", request.getExternalId().trim());
        }
        JsonNode root = executePost(resolveApiBaseUrl(DOUYIN_ACTIVITY_LINK_PATH, config) + DOUYIN_ACTIVITY_LINK_PATH, params);
        if (root == null) {
            return null;
        }
        JsonNode data = root.path("data");
        if (data.has("data") && data.path("data").isObject()) {
            data = data.path("data");
        }
        String zlink = firstText(text(data, "dy_zlink"), text(data, "share_link"), text(data, "zlink"));
        if (!StringUtils.hasText(zlink)) {
            return null;
        }
        return CpsPromotionLinkResult.builder()
                .shortUrl(zlink)
                .longUrl(firstText(text(data, "share_link"), zlink))
                .tpwd(firstText(text(data, "dy_password"), text(data, "share_command")))
                .mobileUrl(firstText(text(data, "dy_deeplink"), text(data, "deeplink")))
                .rawPayload(root.toString())
                .build();
    }

    // ==================== 活动与线报拉取实现 ====================

    private List<CpsThirdPartyActivity> fetchZtkOfficialActivitiesByPlatform(String platformCode,
                                                                              String keyword,
                                                                              CpsVendorConfig config) {
        String type = switch (platformCode) {
            case "taobao" -> "0";
            case "meituan" -> "10";
            case "eleme" -> "11";
            case "jd" -> "12";
            default -> null;
        };
        if (type == null) {
            return Collections.emptyList();
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("appkey", config.getAppKey().trim());
        params.put("type", type);
        params.put("platformType", "2");
        String baseUrl = CpsPlatformCodeEnum.JD.getCode().equals(platformCode)
                && StringUtils.hasText(getExtraConfig(config, "zjkApiBaseUrl"))
                ? trimTrailingSlash(getExtraConfig(config, "zjkApiBaseUrl"))
                : resolveApiBaseUrl(ACTIVITY_LIST_PATH, config);
        JsonNode root = executeGet(baseUrl + ACTIVITY_LIST_PATH, params);
        if (root == null || root.path("status").asInt(-1) != 200) {
            return Collections.emptyList();
        }
        JsonNode content = root.path("content");
        if (!content.isArray()) {
            return Collections.emptyList();
        }
        List<CpsThirdPartyActivity> items = new ArrayList<>();
        for (JsonNode node : content) {
            String actId = firstText(text(node, "activityId"), text(node, "activity_id"), text(node, "id"), text(node, "code"));
            String title = firstText(text(node, "pageName"), text(node, "title"), text(node, "activityName"), text(node, "name"));
            if (!StringUtils.hasText(actId) || !StringUtils.hasText(title)) {
                continue;
            }
            if (StringUtils.hasText(keyword) && !title.toLowerCase(Locale.ROOT).contains(keyword.toLowerCase(Locale.ROOT))) {
                continue;
            }
            String jumpUrl = firstText(text(node, "pageUrl"), text(node, "url"), text(node, "link"), text(node, "materialUrl"));
            boolean localLife = CpsPlatformCodeEnum.MEITUAN.getCode().equals(platformCode)
                    || CpsPlatformCodeEnum.ELEME.getCode().equals(platformCode);
            Map<String, Object> metadata = new LinkedHashMap<>();
            metadata.put("vendor", SOURCE_ZHETAOKE);
            metadata.put("kind", "official_activity");
            metadata.put("platformCode", platformCode);
            metadata.put("activityId", actId);
            if (StringUtils.hasText(jumpUrl)) {
                metadata.put("jumpUrl", jumpUrl);
            }
            items.add(CpsThirdPartyActivity.builder()
                    .sourceType(SOURCE_ZHETAOKE)
                    .externalActivityId(EXTERNAL_PREFIX + "act:" + platformCode + ":" + actId)
                    .promotionActivityId(actId)
                    .activityName(title)
                    .activityType("official_activity")
                    .platformCode(platformCode)
                    .mainPic(firstText(text(node, "bannerUrl"), text(node, "pic"), text(node, "banner"), text(node, "img")))
                    .icon(firstText(text(node, "icon"), text(node, "bannerUrl"), text(node, "pic")))
                    .shortDesc(firstText(text(node, "content"), text(node, "desc"), title))
                    .rebateDesc(firstText(text(node, "avgCommissionRate"), text(node, "commission"), text(node, "rebateDesc")))
                    .tagText("折淘客活动")
                    .jumpType("url")
                    .jumpUrl(jumpUrl)
                    .startTime(parseDateTime(firstText(text(node, "start_time"), text(node, "startTime"))))
                    .endTime(parseDateTime(firstText(text(node, "end_time"), text(node, "endTime"))))
                    .vendorMetadata(toJson(metadata))
                    .rawPayload(node.toString())
                    .supportsList(true)
                    .supportsPromotionLink(true)
                    .supportsOrders(true)
                    .supportsMiniProgram(localLife)
                    .supportsLocalLife(localLife)
                    .build());
        }
        return items;
    }

    private DouyinActivityPage fetchDouyinActivities(int pageNo, int pageSize, String keyword, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("appkey", config.getAppKey().trim());
        params.put("sid", resolveSid(config));
        params.put("page", pageNo);
        params.put("page_size", Math.min(pageSize, 20));
        JsonNode root = executeGet(resolveApiBaseUrl(DOUYIN_ACTIVITY_LIST_PATH, config) + DOUYIN_ACTIVITY_LIST_PATH, params);
        if (root == null) {
            return new DouyinActivityPage(Collections.emptyList(), false);
        }
        JsonNode data = root.path("data");
        if (data.has("data") && data.path("data").isObject()) {
            data = data.path("data");
        }
        JsonNode list = data.path("activity_list");
        if (!list.isArray()) {
            list = data.path("list");
        }
        if (!list.isArray()) {
            return new DouyinActivityPage(Collections.emptyList(), false);
        }
        List<CpsThirdPartyActivity> items = new ArrayList<>();
        for (JsonNode node : list) {
            String materialId = firstText(text(node, "material_id"), text(node, "activity_id"), text(node, "id"));
            String title = firstText(text(node, "activity_name"), text(node, "title"), text(node, "name"));
            if (!StringUtils.hasText(materialId) || !StringUtils.hasText(title)) {
                continue;
            }
            if (StringUtils.hasText(keyword) && !title.toLowerCase(Locale.ROOT).contains(keyword.toLowerCase(Locale.ROOT))) {
                continue;
            }
            Map<String, Object> metadata = new LinkedHashMap<>();
            metadata.put("vendor", SOURCE_ZHETAOKE);
            metadata.put("kind", "douyin_activity");
            metadata.put("platformCode", CpsPlatformCodeEnum.DOUYIN.getCode());
            metadata.put("materialId", materialId);
            items.add(CpsThirdPartyActivity.builder()
                    .sourceType(SOURCE_ZHETAOKE)
                    .externalActivityId(EXTERNAL_PREFIX + "dyact:" + materialId)
                    .promotionActivityId(materialId)
                    .activityName(title)
                    .activityType("official_activity")
                    .platformCode(CpsPlatformCodeEnum.DOUYIN.getCode())
                    .mainPic(firstText(text(node, "activity_preview_cover"), text(node, "cover"), text(node, "pic")))
                    .shortDesc(firstText(text(node, "activity_desc"), title))
                    .tagText("折淘客抖音活动")
                    .jumpType("url")
                    .startTime(parseDateTime(text(node, "start_time")))
                    .endTime(parseDateTime(text(node, "end_time")))
                    .vendorMetadata(toJson(metadata))
                    .rawPayload(node.toString())
                    .supportsList(true)
                    .supportsPromotionLink(true)
                    .supportsOrders(true)
                    .supportsMiniProgram(false)
                    .supportsLocalLife(false)
                    .build());
        }
        long total = data.path("total").asLong(0L);
        boolean hasMore = total > 0 ? (long) pageNo * pageSize < total : list.size() >= Math.min(pageSize, 20);
        return new DouyinActivityPage(items, hasMore);
    }

    private XianbaoPage fetchXianbaoActivities(int pageNo, int pageSize, String requestedPlatform,
                                               String keyword, CpsVendorConfig config) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("appkey", config.getAppKey().trim());
        params.put("page", pageNo);
        params.put("page_size", Math.max(1, Math.min(pageSize, 10)));
        params.put("type", firstText(getExtraConfig(config, "xianbaoGroupType"), "0"));
        params.put("msg", "1");
        String groupIds = getExtraConfig(config, "xianbaoGroupIds");
        if (StringUtils.hasText(groupIds)) {
            params.put("id", groupIds.trim());
        }
        JsonNode root = executeGet(resolveApiBaseUrl(XIANBAO_LIST_PATH, config) + XIANBAO_LIST_PATH, params);
        if (root == null) {
            return new XianbaoPage(Collections.emptyList(), false);
        }
        int status = root.path("status").asInt(-1);
        // 官方约定：301 表示最近 24 小时无新线报数据，属于合法空页
        if (status == 301) {
            return new XianbaoPage(Collections.emptyList(), false);
        }
        // 实测 api_xianbao.ashx?msg=1 返回数组在 msg 下，兼容 content 数组
        JsonNode content = root.path("msg").isArray() ? root.path("msg") : root.path("content");
        if (status != 200 || !content.isArray()) {
            return new XianbaoPage(Collections.emptyList(), false);
        }
        List<CpsThirdPartyActivity> items = new ArrayList<>();
        for (JsonNode node : content) {
            String itemId = firstText(text(node, "code"), text(node, "num_id"), text(node, "tao_id"), text(node, "id"));
            String rawContent = firstText(text(node, "title"), text(node, "tao_title"), text(node, "content"));
            String title = rawContent == null ? null : rawContent.replaceAll("<br\\s*/?>", " ").replaceAll("\\s+", " ").trim();
            if (!StringUtils.hasText(itemId) || !StringUtils.hasText(title)) {
                continue;
            }
            String platform = resolveXianbaoPlatform(node);
            if (StringUtils.hasText(requestedPlatform) && !requestedPlatform.equalsIgnoreCase(platform)) {
                continue;
            }
            if (StringUtils.hasText(keyword) && !title.toLowerCase(Locale.ROOT).contains(keyword.toLowerCase(Locale.ROOT))) {
                continue;
            }
            String groupId = firstText(text(node, "qun_id"), text(node, "group_id"), text(node, "id"), "default");
            String jumpUrl = firstText(text(node, "item_url"), text(node, "url"));
            Map<String, Object> metadata = new LinkedHashMap<>();
            metadata.put("vendor", SOURCE_ZHETAOKE);
            metadata.put("kind", "xianbao");
            metadata.put("groupId", groupId);
            metadata.put("platformCode", platform);
            metadata.put("goodsId", firstText(text(node, "num_id"), text(node, "tao_id"), itemId));

            items.add(CpsThirdPartyActivity.builder()
                    .sourceType(SOURCE_ZHETAOKE)
                    .externalActivityId(EXTERNAL_PREFIX + "xb:" + groupId + ":" + itemId)
                    .promotionActivityId(firstText(text(node, "num_id"), text(node, "tao_id"), itemId))
                    .activityName(title.length() > 120 ? title.substring(0, 120) : title)
                    .activityType("xianbao")
                    .platformCode(platform)
                    .mainPic(firstText(text(node, "pict_url"), text(node, "pic")))
                    .shortDesc(firstText(text(node, "jianjie"), title))
                    .tagText("折淘客线报")
                    .jumpType(StringUtils.hasText(jumpUrl) ? "url" : "search")
                    .jumpUrl(jumpUrl)
                    .searchKeyword(title.length() > 60 ? title.substring(0, 60) : title)
                    .startTime(parseDateTime(firstText(text(node, "add_time"), text(node, "date_time"), text(node, "create_time"))))
                    .vendorMetadata(toJson(metadata))
                    .rawPayload(node.toString())
                    .supportsList(true)
                    .supportsPromotionLink(false)
                    .supportsOrders(false)
                    .supportsMiniProgram(false)
                    .supportsLocalLife(CpsPlatformCodeEnum.MEITUAN.getCode().equals(platform)
                            || CpsPlatformCodeEnum.ELEME.getCode().equals(platform))
                    .build());
        }
        return new XianbaoPage(items, content.size() >= Math.max(1, Math.min(pageSize, 10)));
    }

    private boolean isXianbaoEnabled(CpsVendorConfig config) {
        String enabled = getExtraConfig(config, "enableXianbao");
        if ("true".equalsIgnoreCase(enabled) || "1".equals(enabled)) {
            return true;
        }
        return StringUtils.hasText(getExtraConfig(config, "xianbaoGroupIds"));
    }

    private List<String> resolveOfficialActivityPlatforms(String requestedPlatform) {
        if (StringUtils.hasText(requestedPlatform)) {
            return List.of(requestedPlatform);
        }
        return List.of(
                CpsPlatformCodeEnum.TAOBAO.getCode(),
                CpsPlatformCodeEnum.MEITUAN.getCode(),
                CpsPlatformCodeEnum.ELEME.getCode(),
                CpsPlatformCodeEnum.JD.getCode(),
                CpsPlatformCodeEnum.DOUYIN.getCode()
        );
    }

    private String resolveXianbaoPlatform(JsonNode node) {
        String plat = text(node, "plat");
        if (StringUtils.hasText(plat)) {
            switch (plat) {
                case "1" -> {
                    return CpsPlatformCodeEnum.TAOBAO.getCode();
                }
                case "2" -> {
                    return CpsPlatformCodeEnum.JD.getCode();
                }
                case "3" -> {
                    return CpsPlatformCodeEnum.PDD.getCode();
                }
                case "4" -> {
                    return CpsPlatformCodeEnum.VIP.getCode();
                }
                case "5" -> {
                    return CpsPlatformCodeEnum.MEITUAN.getCode();
                }
                case "6" -> {
                    return CpsPlatformCodeEnum.ELEME.getCode();
                }
                case "7" -> {
                    return CpsPlatformCodeEnum.DOUYIN.getCode();
                }
                default -> {
                    // fall through to heuristic
                }
            }
        }
        String platformHint = firstText(text(node, "platform"), text(node, "type_name"), text(node, "item_url"), text(node, "content"));
        if (platformHint != null) {
            String lower = platformHint.toLowerCase(Locale.ROOT);
            if (lower.contains("jd.com") || lower.contains("3.cn") || lower.contains("京东")) {
                return CpsPlatformCodeEnum.JD.getCode();
            }
            if (lower.contains("pinduoduo") || lower.contains("yangkeduo") || lower.contains("拼多多")) {
                return CpsPlatformCodeEnum.PDD.getCode();
            }
            if (lower.contains("vip.com") || lower.contains("唯品会")) {
                return CpsPlatformCodeEnum.VIP.getCode();
            }
            if (lower.contains("meituan") || lower.contains("美团")) {
                return CpsPlatformCodeEnum.MEITUAN.getCode();
            }
            if (lower.contains("ele.me") || lower.contains("饿了么") || lower.contains("闪购")) {
                return CpsPlatformCodeEnum.ELEME.getCode();
            }
            if (lower.contains("douyin") || lower.contains("抖音")) {
                return CpsPlatformCodeEnum.DOUYIN.getCode();
            }
        }
        return CpsPlatformCodeEnum.TAOBAO.getCode();
    }

    // ==================== HTTP & 工具辅助 ====================

    protected JsonNode executeGet(String baseUrl, Map<String, Object> params) {
        try {
            String fullUrl = buildUrlWithParams(baseUrl, params);
            HttpResponse response = HttpRequest.get(fullUrl).timeout(HTTP_TIMEOUT).execute();
            return objectMapper.readTree(response.body());
        } catch (Exception e) {
            log.warn("[zhetaoke:activity] GET请求异常: type={}", e.getClass().getSimpleName());
            return null;
        }
    }

    protected JsonNode executePost(String fullUrl, Map<String, Object> params) {
        try {
            HttpResponse response = HttpRequest.post(fullUrl).form(params).timeout(HTTP_TIMEOUT).execute();
            return objectMapper.readTree(response.body());
        } catch (Exception e) {
            log.warn("[zhetaoke:activity] POST请求异常: type={}", e.getClass().getSimpleName());
            return null;
        }
    }

    private String resolveApiBaseUrl(String path, CpsVendorConfig config) {
        if (config != null) {
            String actOverride = firstText(getExtraConfig(config, "activityApiBaseUrl"),
                    getExtraConfig(config, "activity_api_base_url"));
            if (StringUtils.hasText(actOverride) && (ACTIVITY_LIST_PATH.equals(path) || XIANBAO_LIST_PATH.equals(path))) {
                return trimTrailingSlash(actOverride);
            }
            if (StringUtils.hasText(config.getApiBaseUrl())) {
                String configured = trimTrailingSlash(config.getApiBaseUrl());
                if (!isOfficialZhetaokeHost(configured)) {
                    return configured;
                }
                return AbstractZtkVendorClient.DEFAULT_API_BASE_URL;
            }
        }
        return AbstractZtkVendorClient.DEFAULT_API_BASE_URL;
    }

    private boolean isOfficialZhetaokeHost(String url) {
        try {
            String host = URI.create(url).getHost();
            if (!StringUtils.hasText(host)) {
                return false;
            }
            String lower = host.toLowerCase(Locale.ROOT);
            return lower.equals("zhetaoke.com") || lower.endsWith(".zhetaoke.com")
                    || lower.equals("zhetaoke.cn") || lower.endsWith(".zhetaoke.cn");
        } catch (Exception e) {
            return false;
        }
    }

    private String buildUrlWithParams(String baseUrl, Map<String, Object> params) {
        StringBuilder sb = new StringBuilder(baseUrl);
        if (params != null && !params.isEmpty()) {
            sb.append('?');
            boolean first = true;
            for (Map.Entry<String, Object> entry : params.entrySet()) {
                if (entry.getValue() == null) {
                    continue;
                }
                if (!first) {
                    sb.append('&');
                }
                first = false;
                sb.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8))
                        .append('=')
                        .append(URLEncoder.encode(String.valueOf(entry.getValue()), StandardCharsets.UTF_8));
            }
        }
        return sb.toString();
    }

    private CpsThirdPartyPage<CpsThirdPartyActivity> emptyPage(int pageNo, int pageSize) {
        return CpsThirdPartyPage.<CpsThirdPartyActivity>builder()
                .list(Collections.emptyList())
                .total(0L)
                .pageNo(pageNo)
                .pageSize(pageSize)
                .build();
    }

    private String resolveSid(CpsVendorConfig config) {
        return config == null ? null : firstText(config.getAuthToken(), getExtraConfig(config, "sid"));
    }

    private String getExtraConfig(CpsVendorConfig config, String key) {
        return config != null && config.getExtraConfig() != null ? config.getExtraConfig().get(key) : null;
    }

    private String normalizePlatform(String platformCode) {
        if (!StringUtils.hasText(platformCode) || "all".equalsIgnoreCase(platformCode) || "hot".equalsIgnoreCase(platformCode)) {
            return null;
        }
        return platformCode.trim().toLowerCase(Locale.ROOT);
    }

    private String trimTrailingSlash(String url) {
        String trimmed = url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String text(JsonNode node, String field) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        JsonNode val = node.path(field);
        if (val.isMissingNode() || val.isNull()) {
            return null;
        }
        String str = val.asText(null);
        return StringUtils.hasText(str) ? str.trim() : null;
    }

    private String firstText(String... values) {
        if (values == null) {
            return null;
        }
        for (String v : values) {
            if (StringUtils.hasText(v)) {
                return v.trim();
            }
        }
        return null;
    }

    private String sanitizeDigits(String value, int maxLen) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String digits = value.replaceAll("\\D+", "");
        if (digits.isEmpty()) {
            return null;
        }
        return digits.length() <= maxLen ? digits : digits.substring(digits.length() - maxLen);
    }

    private String[] splitTaobaoPid(String pid) {
        if (!StringUtils.hasText(pid)) {
            return null;
        }
        String[] parts = pid.trim().split("_");
        if (parts.length == 4 && "mm".equalsIgnoreCase(parts[0])) {
            return new String[]{parts[2], parts[3]};
        }
        return null;
    }

    private JsonNode parseEmbeddedJson(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        if (node.isObject() || node.isArray()) {
            return node;
        }
        if (node.isTextual() && StringUtils.hasText(node.asText())) {
            try {
                return objectMapper.readTree(node.asText());
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }

    private LocalDateTime parseDateTime(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String trimmed = value.trim().replace('/', '-');
        try {
            if (trimmed.matches("\\d{10,13}")) {
                long epoch = Long.parseLong(trimmed);
                if (trimmed.length() == 13) {
                    epoch /= 1000L;
                }
                return LocalDateTime.ofInstant(Instant.ofEpochSecond(epoch), SHANGHAI_ZONE);
            }
            if (trimmed.length() == 10) {
                return LocalDate.parse(trimmed, DATE_FORMATTER).atStartOfDay();
            }
            return LocalDateTime.parse(trimmed, DATE_TIME_FORMATTER);
        } catch (Exception ignored) {
            return null;
        }
    }

    private String toJson(Map<String, Object> map) {
        try {
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private record DouyinActivityPage(List<CpsThirdPartyActivity> items, boolean hasMore) {
    }

    private record XianbaoPage(List<CpsThirdPartyActivity> items, boolean hasMore) {
    }

}
