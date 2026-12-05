package com.qiji.cps.module.cps.service.goods;

import com.qiji.cps.framework.common.util.object.BeanUtils;
import com.qiji.cps.module.cps.client.CpsApiVendorClient;
import com.qiji.cps.module.cps.client.CpsPlatformClientFactory;
import com.qiji.cps.module.cps.client.CpsVendorCapability;
import com.qiji.cps.module.cps.client.CpsVendorRouteContext;
import com.qiji.cps.module.cps.client.dataoke.DtkSelectionLibraryClient;
import com.qiji.cps.module.cps.client.dataoke.DtkTaobaoVendorClient;
import com.qiji.cps.module.cps.client.haodanku.HdkTaobaoVendorClient;
import com.qiji.cps.module.cps.client.dto.CpsGoodsItem;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSearchResult;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSelectionMeta;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSelectionOption;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkResult;
import com.qiji.cps.module.cps.client.dto.CpsThirdPartyPage;
import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import com.qiji.cps.module.cps.client.dto.CpsVendorSearchCapabilityProfile;
import com.qiji.cps.module.cps.client.selection.CpsSearchAssistVendorClient;
import com.qiji.cps.module.cps.client.selection.CpsTaobaoSelectionVendorClient;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareGoodsRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareInitialFeedReqVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareLinkReqVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareLinkRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareMetaItemRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareMetaRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareSearchReqVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareSearchRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsPlatformSearchConfigVO;
import com.qiji.cps.module.cps.controller.admin.rebate.vo.CpsDefaultAttributionMemberRespVO;
import com.qiji.cps.module.cps.dal.dataobject.goods.CpsPlatformSearchConfigDO;
import com.qiji.cps.module.cps.dal.dataobject.selection.CpsSelectionThemeDO;
import com.qiji.cps.module.cps.dal.dataobject.selection.CpsSelectionThemeItemDO;
import com.qiji.cps.module.cps.dal.dataobject.transfer.CpsTransferRecordDO;
import com.qiji.cps.module.cps.dal.mysql.selection.CpsSelectionThemeItemMapper;
import com.qiji.cps.module.cps.dal.mysql.selection.CpsSelectionThemeMapper;
import com.qiji.cps.module.cps.dal.mysql.transfer.CpsTransferRecordMapper;
import com.qiji.cps.module.cps.enums.CpsPlatformCodeEnum;
import com.qiji.cps.module.cps.service.rebate.CpsDefaultAttributionMemberService;
import com.qiji.cps.module.cps.service.selection.CpsSelectionRule;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@Validated
public class CpsGoodsSquareServiceImpl implements CpsGoodsSquareService {

    private static final String PLATFORM_TAOBAO = "taobao";
    private static final String DEFAULT_VENDOR_CODE = "dataoke";
    private static final String SEARCH_MODE_IMAGE = "dataoke_image";
    private static final String SEARCH_MODE_SUPER = "dataoke_super";
    private static final String LINK_STATUS_SUCCESS = "SUCCESS";
    private static final String LINK_STATUS_FAILED = "FAILED";
    private static final long SCENE_PALLET_CACHE_TTL_MS = 10 * 60 * 1000L;
    private static final long DEFAULT_SCENE_PALLET_ID = 5L;

    private static final CpsGoodsSquarePlatformPresetRegistry FALLBACK_PRESETS =
            new CpsGoodsSquarePlatformPresetRegistry();

    private final Map<String, CachedScenePallets> scenePalletOptionsCache = new ConcurrentHashMap<>();

    @Resource
    private CpsGoodsService goodsService;

    @Resource
    private CpsTransferRecordMapper transferRecordMapper;

    @Resource
    private CpsPlatformClientFactory platformClientFactory;

    @Resource
    private DtkSelectionLibraryClient dtkSelectionLibraryClient;

    @Resource
    private CpsSelectionThemeMapper selectionThemeMapper;

    @Resource
    private CpsSelectionThemeItemMapper selectionThemeItemMapper;

    @Autowired(required = false)
    private CpsDefaultAttributionMemberService defaultAttributionMemberService;

    @Autowired(required = false)
    private CpsGoodsSquarePlatformPresetRegistry presetRegistry;

    @Autowired(required = false)
    private CpsGoodsSquareSearchHistoryService searchHistoryService;

    @Autowired(required = false)
    private CpsGoodsSquareAiRecommendService aiRecommendService;

    @Autowired(required = false)
    private CpsCategoryMetaCacheService categoryMetaCacheService;

    @Override
    public CpsGoodsSquareMetaRespVO getMeta(String platformCode, String vendorCode) {
        String effectivePlatformCode = StringUtils.hasText(platformCode)
                ? platformCode.trim().toLowerCase(Locale.ROOT) : PLATFORM_TAOBAO;
        String effectiveVendorCode = resolveVendorCode(effectivePlatformCode, vendorCode);
        CpsApiVendorClient vendorClient = platformClientFactory.getVendorClient(effectiveVendorCode, effectivePlatformCode);
        CpsVendorSearchCapabilityProfile capability = resolveCapabilityProfile(
                effectivePlatformCode, effectiveVendorCode, vendorClient);
        CpsGoodsSquarePlatformPresetRegistry presets = presets();

        CpsGoodsSelectionMeta vendorMeta = null;
        List<CpsGoodsSelectionOption> vendorCategories = Collections.emptyList();
        List<CpsGoodsSelectionOption> vendorHotKeywords = Collections.emptyList();
        boolean usingVendorMeta = false;
        boolean isVipPlatform = CpsPlatformCodeEnum.VIP.getCode().equals(effectivePlatformCode);
        CpsVendorConfig vendorConfig = null;
        try {
            vendorConfig = platformClientFactory.getVendorConfig(effectiveVendorCode, effectivePlatformCode);
        } catch (Exception ignored) {
            vendorConfig = null;
        }

        // 1. 全平台统一分类加载（支持 CATEGORY_META / supportsCategoriesApi 的任意官方或聚合供应商，经两级缓存加速）
        boolean vendorDeclaresCategoryApi = vendorClient != null && (capability.isSupportsCategoriesApi()
                || (vendorClient.getCapabilities() != null
                && vendorClient.getCapabilities().contains(CpsVendorCapability.CATEGORY_META)));
        if (vendorDeclaresCategoryApi && vendorConfig != null) {
            final CpsApiVendorClient finalClient = vendorClient;
            final CpsVendorConfig finalConfig = vendorConfig;
            vendorCategories = loadVendorCategoriesCached(
                    effectivePlatformCode, effectiveVendorCode, () -> finalClient.fetchCategories(finalConfig));
        }

        // 2. 淘宝选品元数据兼容（避免对已缓存分类的 DTK/HDK 重复请求上游）
        if (PLATFORM_TAOBAO.equals(effectivePlatformCode) && vendorConfig != null) {
            try {
                if (vendorClient instanceof HdkTaobaoVendorClient hdkClient) {
                    vendorHotKeywords = safeList(hdkClient.getHotKeywords(1, vendorConfig));
                } else if (vendorClient instanceof CpsTaobaoSelectionVendorClient selectionVendorClient
                        && !(vendorClient instanceof DtkTaobaoVendorClient)) {
                    vendorMeta = selectionVendorClient.getSelectionMeta(vendorConfig);
                    if (isEmpty(vendorCategories) && vendorMeta != null && !isEmpty(vendorMeta.getCategories())) {
                        vendorCategories = vendorMeta.getCategories();
                    }
                    if (vendorMeta != null && !isEmpty(vendorMeta.getHotKeywords())) {
                        vendorHotKeywords = vendorMeta.getHotKeywords();
                    }
                }
            } catch (Exception ignored) {
                vendorMeta = null;
            }
        }

        boolean hasVendorHotKeywords = !isEmpty(vendorHotKeywords);
        boolean hasVendorCategories = !isEmpty(vendorCategories);
        boolean hasVendorActivities = vendorMeta != null && !isEmpty(vendorMeta.getActivities());
        usingVendorMeta = hasVendorMeta(vendorMeta) || hasVendorCategories || hasVendorHotKeywords;
        boolean supportsPromotionLink = vendorClient == null
                || vendorClient.getCapabilities() == null
                || vendorClient.getCapabilities().isEmpty()
                || vendorClient.getCapabilities().contains(CpsVendorCapability.PROMOTION_LINK);

        boolean supportsImageSearch = capability.isSupportsImageSearch()
                || (PLATFORM_TAOBAO.equals(effectivePlatformCode) && DEFAULT_VENDOR_CODE.equals(effectiveVendorCode));
        boolean supportsVendorRanking = capability.isSupportsVendorRanking()
                || (PLATFORM_TAOBAO.equals(effectivePlatformCode) && DEFAULT_VENDOR_CODE.equals(effectiveVendorCode))
                || ("jd".equals(effectivePlatformCode) && "official".equals(effectiveVendorCode));
        boolean supportsSuggestionsApi = capability.isSupportsSuggestionsApi()
                || (vendorClient instanceof CpsSearchAssistVendorClient && !("haodanku".equals(effectiveVendorCode)));
        boolean supportsHotKeywordsApi = capability.isSupportsHotKeywordsApi()
                || (vendorClient instanceof CpsSearchAssistVendorClient)
                || hasVendorHotKeywords;
        boolean taobaoSelectionSupported = PLATFORM_TAOBAO.equals(effectivePlatformCode)
                && (vendorClient instanceof CpsTaobaoSelectionVendorClient);

        CpsGoodsSquarePlatformPresetRegistry.ResolvedList<CpsGoodsSelectionOption> fallbackHot =
                presets.resolveHotKeywords(effectivePlatformCode);
        CpsGoodsSquarePlatformPresetRegistry.ResolvedList<CpsGoodsSelectionOption> fallbackCats =
                presets.resolveCategories(effectivePlatformCode, effectiveVendorCode);

        List<CpsGoodsSelectionOption> activities = hasVendorActivities
                ? vendorMeta.getActivities()
                : (!isEmpty(capability.getInitialFeedStrategies())
                        ? capability.getInitialFeedStrategies()
                        : presets.resolveActivities(effectivePlatformCode));
        if (PLATFORM_TAOBAO.equals(effectivePlatformCode)
                && DEFAULT_VENDOR_CODE.equals(effectiveVendorCode)
                && vendorConfig != null
                && !isEmpty(activities)) {
            activities = enrichDataokeScenePalletActivities(activities, vendorConfig);
        }
        List<CpsGoodsSelectionOption> hotKeywords = hasVendorHotKeywords
                ? vendorHotKeywords : fallbackHot.items();
        List<CpsGoodsSelectionOption> categories = hasVendorCategories
                ? vendorCategories : fallbackCats.items();
        List<CpsGoodsSelectionOption> sortOptions = !isEmpty(capability.getSupportedSortOptions())
                ? capability.getSupportedSortOptions()
                : buildDefaultSortOptions();

        String vendorSourceName = vendorMeta != null
                ? firstText(vendorMeta.getMetaSource(), effectiveVendorCode) : effectiveVendorCode;
        String metaSource = usingVendorMeta
                ? vendorSourceName
                : (isVipPlatform ? "vip-preset" : ("platform_config".equals(fallbackCats.source()) ? "platform_config" : "default"));
        String hotKeywordsSource = hasVendorHotKeywords
                ? vendorSourceName
                : fallbackHot.source();
        String categoriesSource = hasVendorCategories
                ? vendorSourceName
                : fallbackCats.source();
        String suggestionsSource = supportsSuggestionsApi ? "vendor_api" : "local_derived";
        String rankingSource = supportsVendorRanking ? "vendor_api" : "none";

        List<CpsGoodsSelectionOption> filterOptions = buildFilterOptionLabels(
                capability.getSupportedFilterKeys(), capability.getPageLocalFilterKeys());

        List<CpsGoodsSelectionOption> initialStrategies = buildInitialFeedStrategiesMeta(
                effectivePlatformCode, effectiveVendorCode, capability);

        String capabilityDesc = (vendorClient != null && StringUtils.hasText(capability.getCapabilityDesc()))
                ? capability.getCapabilityDesc()
                : (taobaoSelectionSupported
                        ? "当前淘宝供应商支持选品元数据、热词与淘系高级筛选"
                        : presets.platformDisplayName(effectivePlatformCode) + "按供应商真实能力动态适配筛选与排序（缺失项自动使用平台预设与本地兜底）");

        return CpsGoodsSquareMetaRespVO.builder()
                .platformCode(effectivePlatformCode)
                .vendorCode(effectiveVendorCode)
                .metaSource(metaSource)
                .usingVendorMeta(usingVendorMeta)
                .taobaoSelectionSupported(taobaoSelectionSupported)
                .supportsPromotionLink(supportsPromotionLink)
                .supportsImageSearch(supportsImageSearch)
                .supportsVendorRanking(supportsVendorRanking)
                .supportsSuggestions(true) // 无上游联想 API 时由后端统一平滑降级本地历史+热词+类目匹配
                .supportsHotKeywords(supportsHotKeywordsApi)
                .supportsSuperSearch(capability.isSupportsSuperSearch())
                .hotKeywordsSource(hotKeywordsSource)
                .categoriesSource(categoriesSource)
                .suggestionsSource(suggestionsSource)
                .rankingSource(rankingSource)
                .usingDefaultHotKeywords(!hasVendorHotKeywords)
                .usingDefaultCategories(!hasVendorCategories)
                .capabilityDesc(capabilityDesc)
                .supportedSearchModes(capability.getSupportedSearchModes())
                .supportedFilterKeys(capability.getSupportedFilterKeys())
                .pageLocalFilterKeys(capability.getPageLocalFilterKeys())
                .initialFeedStrategies(toMetaItemRespList(initialStrategies))
                .defaultInitialStrategy(presets.resolveDefaultInitialStrategy(effectivePlatformCode))
                .activities(toMetaItemRespList(activities))
                .hotKeywords(toMetaItemRespList(hotKeywords))
                .categories(toMetaItemRespList(categories))
                .sortOptions(toMetaItemRespList(sortOptions))
                .filterOptions(toMetaItemRespList(filterOptions))
                .build();
    }

    @Override
    public CpsGoodsSquareSearchRespVO getInitialFeed(CpsGoodsSquareInitialFeedReqVO reqVO) {
        CpsGoodsSquareInitialFeedReqVO safeReq = reqVO == null ? new CpsGoodsSquareInitialFeedReqVO() : reqVO;
        String platformCode = StringUtils.hasText(safeReq.getPlatformCode())
                ? safeReq.getPlatformCode().trim().toLowerCase(Locale.ROOT) : PLATFORM_TAOBAO;
        String requestedVendor = trimOrNull(safeReq.getVendorCode());
        String effectiveVendor = resolveVendorCode(platformCode, requestedVendor);
        int pageNo = safeReq.getPageNo() == null ? 1 : Math.max(1, safeReq.getPageNo());
        int pageSize = safeReq.getPageSize() == null ? 20 : Math.max(1, Math.min(safeReq.getPageSize(), 100));
        String requestedStrategy = StringUtils.hasText(safeReq.getFeedStrategy())
                ? safeReq.getFeedStrategy().trim().toUpperCase(Locale.ROOT) : "AUTO";

        CpsGoodsSquarePlatformPresetRegistry presets = presets();
        CpsPlatformSearchConfigDO dbConfig = presets.getEnabledDbConfig(platformCode);

        // 1. 显式指定选品库主题
        if ("SELECTION_THEME".equals(requestedStrategy)) {
            CpsGoodsSquareSearchRespVO themeResp = tryLoadSelectionThemeFeed(
                    platformCode, safeReq.getThemeCode(), dbConfig, safeReq);
            if (themeResp != null) {
                return themeResp;
            }
            return buildEmptyFeedResult(platformCode, requestedVendor, effectiveVendor, pageNo, pageSize,
                    "SELECTION_THEME", "选品库主题", "当前平台暂无可用选品库主题商品快照", "NO_MATCH");
        }

        // 2. 显式指定供应商榜单 / 官方频道
        if ("VENDOR_FEED".equals(requestedStrategy)) {
            CpsGoodsSquareSearchRespVO vendorResp = tryLoadVendorNativeFeed(
                    platformCode, requestedVendor, effectiveVendor, safeReq, dbConfig, true);
            if (vendorResp != null && !isEmpty(vendorResp.getList())) {
                return vendorResp;
            }
            if (vendorResp != null && StringUtils.hasText(vendorResp.getEmptyReasonCode())) {
                return vendorResp;
            }
            return buildEmptyFeedResult(platformCode, requestedVendor, effectiveVendor, pageNo, pageSize,
                    "VENDOR_CHANNEL", presets.platformDisplayName(platformCode) + " · 供应商榜单",
                    "当前供应商暂不支持无词榜单或未返回商品，可切换为「精选推荐」或「选品库主题」", "NO_MATCH");
        }

        // 3. 显式指定默认种子词
        if ("SEED_KEYWORD".equals(requestedStrategy)) {
            return loadSeedKeywordFeed(platformCode, requestedVendor, effectiveVendor, safeReq);
        }

        // 4. AUTO 决策链：
        // ① 若后台平台默认配置指定了非 AUTO 策略，优先执行
        String configuredStrategy = presets.resolveDefaultInitialStrategy(platformCode);
        if ("SELECTION_THEME".equals(configuredStrategy)) {
            CpsGoodsSquareSearchRespVO themeResp = tryLoadSelectionThemeFeed(
                    platformCode, safeReq.getThemeCode(), dbConfig, safeReq);
            if (themeResp != null && !isEmpty(themeResp.getList())) {
                return themeResp;
            }
        } else if ("VENDOR_FEED".equals(configuredStrategy)) {
            CpsGoodsSquareSearchRespVO vendorResp = tryLoadVendorNativeFeed(
                    platformCode, requestedVendor, effectiveVendor, safeReq, dbConfig, true);
            if (vendorResp != null && !isEmpty(vendorResp.getList())) {
                return vendorResp;
            }
        } else if ("SEED_KEYWORD".equals(configuredStrategy)) {
            CpsGoodsSquareSearchRespVO seedResp = loadSeedKeywordFeed(platformCode, requestedVendor, effectiveVendor, safeReq);
            if (seedResp != null && !isEmpty(seedResp.getList())) {
                return seedResp;
            }
        }

        // ② 若未指定类目/价格等精细筛选，优先尝试该平台已发布且有商品的「选品库主题」
        boolean hasExtraFilters = hasNonTrivialInitialFilter(safeReq);
        if (!hasExtraFilters) {
            CpsGoodsSquareSearchRespVO themeResp = tryLoadSelectionThemeFeed(
                    platformCode, safeReq.getThemeCode(), dbConfig, safeReq);
            if (themeResp != null && !isEmpty(themeResp.getList())) {
                return themeResp;
            }
        }

        // ③ 尝试当前平台×供应商原生无词精选流/频道/榜单
        CpsGoodsSquareSearchRespVO vendorResp = tryLoadVendorNativeFeed(
                platformCode, requestedVendor, effectiveVendor, safeReq, dbConfig, false);
        if (vendorResp != null && !isEmpty(vendorResp.getList())) {
            return vendorResp;
        }

        // ④ 兜底走平台配置种子词 / 内置平台 Preset 种子词（绝不静默返回空页，并清晰标明来源）
        return loadSeedKeywordFeed(platformCode, requestedVendor, effectiveVendor, safeReq);
    }

    @Override
    public CpsGoodsSquareSearchRespVO searchGoods(CpsGoodsSquareSearchReqVO reqVO) {
        if (reqVO == null) {
            return emptySearchResult(1, 20);
        }
        boolean isImageSearch = SEARCH_MODE_IMAGE.equals(reqVO.getSearchMode());
        // 彻底移除硬编码 DEFAULT_KEYWORD = "今日精选"：无关键词且非搜图时走显式初始货源决策链
        if (!isImageSearch && !StringUtils.hasText(reqVO.getKeyword())) {
            return getInitialFeed(toInitialFeedReq(reqVO));
        }

        CpsGoodsSearchRequest request = buildSearchRequest(reqVO);
        if (StringUtils.hasText(reqVO.getPlatformCode())) {
            String platformCode = reqVO.getPlatformCode().trim().toLowerCase(Locale.ROOT);
            String requestedVendor = trimOrNull(reqVO.getVendorCode());
            String effectiveVendor = resolveVendorCode(platformCode, requestedVendor);
            CpsApiVendorClient vendorClient = platformClientFactory.getVendorClient(effectiveVendor, platformCode);
            CpsVendorSearchCapabilityProfile capability = resolveCapabilityProfile(platformCode, effectiveVendor, vendorClient);
            FilterAuditResult audit = auditRequestedFilters(reqVO, capability);

            CpsGoodsSearchResult result;
            String emptyReasonCode = null;
            String fallbackReason = null;
            try {
                result = goodsService.searchGoods(platformCode, request, requestedVendor);
            } catch (Exception e) {
                log.warn("[goods-square] 主动搜索上游异常: platform={}, vendor={}, err={}",
                        platformCode, effectiveVendor, e.getMessage());
                emptyReasonCode = classifyExceptionReason(e);
                fallbackReason = e.getMessage();
                return CpsGoodsSquareSearchRespVO.builder()
                        .list(Collections.emptyList())
                        .total(0L)
                        .pageNo(request.getPageNo())
                        .pageSize(request.getPageSize())
                        .requestedVendorCode(requestedVendor)
                        .actualVendorCode(effectiveVendor)
                        .routeMode(StringUtils.hasText(requestedVendor) ? "STRICT" : "AUTO")
                        .fallbackUsed(false)
                        .fallbackReason(fallbackReason)
                        .sourceType(resolveSearchSourceType(reqVO))
                        .sourceLabel(buildSearchSourceLabel(platformCode, effectiveVendor, reqVO,
                                StringUtils.hasText(requestedVendor) ? "STRICT" : "AUTO"))
                        .sourceDetail("上游查询异常，请检查供应商凭证/权限或切换供应商重试")
                        .emptyReasonCode(emptyReasonCode)
                        .appliedFilters(audit.applied())
                        .ignoredFilters(audit.ignored())
                        .pageLocalAppliedFilters(audit.pageLocal())
                        .build();
            }

            List<CpsGoodsItem> rawList = result == null || result.getList() == null
                    ? Collections.emptyList() : result.getList();
            List<CpsGoodsItem> filteredList = applyPageLocalFilters(rawList, reqVO, audit.pageLocal());

            String actualVendorCode = firstText(
                    result != null ? result.getActualVendorCode() : null,
                    requestedVendor,
                    effectiveVendor);
            String routeMode = firstText(
                    result != null ? result.getRouteMode() : null,
                    StringUtils.hasText(requestedVendor) ? "STRICT" : "AUTO");
            fallbackReason = result != null ? result.getFallbackReason() : null;
            if (filteredList.isEmpty()) {
                emptyReasonCode = classifyEmptyReason(fallbackReason, platformCode, actualVendorCode);
            }

            // 主动关键词搜索成功后记录历史并按需刷新 AI 推荐缓存
            if (!isImageSearch && StringUtils.hasText(reqVO.getKeyword())) {
                recordSearchHistorySafe(reqVO, actualVendorCode, filteredList.size());
            }

            long total = result != null && result.getTotal() != null && result.getTotal() >= 0
                    ? result.getTotal() : filteredList.size();
            if (!audit.pageLocal().isEmpty() && filteredList.size() < rawList.size()) {
                total = filteredList.size();
            }

            return CpsGoodsSquareSearchRespVO.builder()
                    .list(toGoodsRespList(filteredList, actualVendorCode))
                    .total(total)
                    .nextPageId(result != null ? result.getNextPageId() : null)
                    .pageNo(result != null && result.getPageNo() != null ? result.getPageNo() : request.getPageNo())
                    .pageSize(result != null && result.getPageSize() != null ? result.getPageSize() : request.getPageSize())
                    .requestedVendorCode(firstText(result != null ? result.getRequestedVendorCode() : null, requestedVendor))
                    .actualVendorCode(actualVendorCode)
                    .routeMode(routeMode)
                    .fallbackUsed(result != null && Boolean.TRUE.equals(result.getFallbackUsed()))
                    .fallbackReason(fallbackReason)
                    .sourceType(resolveSearchSourceType(reqVO))
                    .sourceLabel(buildSearchSourceLabel(platformCode, actualVendorCode, reqVO, routeMode))
                    .sourceDetail(buildSearchSourceDetail(reqVO, audit.pageLocal()))
                    .emptyReasonCode(emptyReasonCode)
                    .appliedFilters(audit.applied())
                    .ignoredFilters(audit.ignored())
                    .pageLocalAppliedFilters(audit.pageLocal())
                    .build();
        }

        List<CpsGoodsItem> list = goodsService.searchGoodsAllPlatforms(request);
        if (list == null) {
            list = Collections.emptyList();
        }
        return CpsGoodsSquareSearchRespVO.builder()
                .list(toGoodsRespList(list, reqVO.getVendorCode()))
                .total((long) list.size())
                .pageNo(request.getPageNo())
                .pageSize(request.getPageSize())
                .requestedVendorCode(reqVO.getVendorCode())
                .routeMode("AUTO")
                .fallbackUsed(false)
                .sourceType("ACTIVE_SEARCH")
                .sourceLabel("全平台聚合搜索")
                .emptyReasonCode(list.isEmpty() ? "NO_MATCH" : null)
                .build();
    }

    @Override
    public List<CpsGoodsSquareMetaItemRespVO> getHotKeywords(String platformCode, String vendorCode, Integer type) {
        String effectivePlatformCode = StringUtils.hasText(platformCode)
                ? platformCode.trim().toLowerCase(Locale.ROOT) : PLATFORM_TAOBAO;
        CpsGoodsSquarePlatformPresetRegistry presets = presets();

        // 1. 优先上游真实热搜词接口
        List<CpsGoodsSelectionOption> vendorOptions = callSearchAssist(effectivePlatformCode, vendorCode,
                (client, config) -> client.getHotKeywords(type == null ? 1 : type, config));
        if (!isEmpty(vendorOptions)) {
            return toMetaItemRespList(vendorOptions);
        }
        if (PLATFORM_TAOBAO.equals(effectivePlatformCode)) {
            String effectiveVendorCode = resolveVendorCode(effectivePlatformCode, vendorCode);
            try {
                CpsApiVendorClient vendorClient = platformClientFactory.getVendorClient(effectiveVendorCode, effectivePlatformCode);
                if (vendorClient instanceof CpsTaobaoSelectionVendorClient selectionVendorClient) {
                    CpsVendorConfig config = platformClientFactory.getVendorConfig(effectiveVendorCode, effectivePlatformCode);
                    if (config != null) {
                        CpsGoodsSelectionMeta selectionMeta = selectionVendorClient.getSelectionMeta(config);
                        if (selectionMeta != null && !isEmpty(selectionMeta.getHotKeywords())) {
                            return toMetaItemRespList(selectionMeta.getHotKeywords());
                        }
                    }
                }
            } catch (Exception ignored) {
                // Fall back below.
            }
        }

        // 2. 三级兜底：后台平台配置热词 + 近30天本租户高频搜索词 + 平台标准 Preset 合并去重
        LinkedHashMap<String, CpsGoodsSelectionOption> merged = new LinkedHashMap<>();
        CpsGoodsSquarePlatformPresetRegistry.ResolvedList<CpsGoodsSelectionOption> resolved =
                presets.resolveHotKeywords(effectivePlatformCode);
        if ("platform_config".equals(resolved.source())) {
            for (CpsGoodsSelectionOption opt : resolved.items()) {
                merged.putIfAbsent(opt.getLabel(), opt);
            }
        }
        if (searchHistoryService != null) {
            for (String kw : searchHistoryService.findPlatformTrendingKeywords(effectivePlatformCode, 30, 6)) {
                merged.putIfAbsent(kw, CpsGoodsSelectionOption.builder()
                        .value(kw)
                        .label(kw)
                        .tag("热搜")
                        .description("近30天本平台高频搜索")
                        .build());
            }
        }
        for (CpsGoodsSelectionOption opt : resolved.items()) {
            merged.putIfAbsent(opt.getLabel(), opt);
        }
        return toMetaItemRespList(new ArrayList<>(merged.values()));
    }

    @Override
    public List<CpsGoodsSquareMetaItemRespVO> suggestKeywords(String platformCode, String vendorCode, String keyword, Integer type) {
        if (!StringUtils.hasText(keyword)) {
            return Collections.emptyList();
        }
        String effectivePlatformCode = StringUtils.hasText(platformCode)
                ? platformCode.trim().toLowerCase(Locale.ROOT) : PLATFORM_TAOBAO;

        // 1. 优先上游联想词 API（如大淘客 /goods/search-suggestion）
        List<CpsGoodsSelectionOption> upstream = callSearchAssist(effectivePlatformCode, vendorCode,
                (client, config) -> client.suggestKeywords(keyword, type == null ? 1 : type, config));
        if (!isEmpty(upstream)) {
            return toMetaItemRespList(upstream);
        }

        // 2. 无上游联想接口或返回空时平滑降级：用户历史搜索前缀匹配 + 平台热词/类目模糊匹配
        String kw = keyword.trim().toLowerCase(Locale.ROOT);
        LinkedHashMap<String, CpsGoodsSelectionOption> localMatches = new LinkedHashMap<>();
        if (searchHistoryService != null) {
            for (String hist : searchHistoryService.matchUserHistorySuggestions(effectivePlatformCode, keyword, 5)) {
                localMatches.putIfAbsent(hist, CpsGoodsSelectionOption.builder()
                        .value(hist)
                        .label(hist)
                        .tag("历史")
                        .description("最近搜索")
                        .build());
            }
        }
        CpsGoodsSquarePlatformPresetRegistry presets = presets();
        for (CpsGoodsSelectionOption opt : presets.resolveHotKeywords(effectivePlatformCode).items()) {
            if (opt.getLabel() != null && (opt.getLabel().toLowerCase(Locale.ROOT).contains(kw)
                    || kw.contains(opt.getLabel().toLowerCase(Locale.ROOT)))) {
                localMatches.putIfAbsent(opt.getLabel(), CpsGoodsSelectionOption.builder()
                        .value(opt.getLabel())
                        .label(opt.getLabel())
                        .tag("热词")
                        .description("平台热搜")
                        .build());
            }
        }
        for (CpsGoodsSelectionOption cat : presets.resolveCategories(effectivePlatformCode).items()) {
            if (cat.getLabel() != null && !"全部".equals(cat.getLabel())
                    && (cat.getLabel().toLowerCase(Locale.ROOT).contains(kw)
                    || kw.contains(cat.getLabel().toLowerCase(Locale.ROOT)))) {
                localMatches.putIfAbsent(cat.getLabel(), CpsGoodsSelectionOption.builder()
                        .value(cat.getLabel())
                        .label(cat.getLabel())
                        .tag("分类")
                        .description("热门类目")
                        .build());
            }
        }
        return toMetaItemRespList(localMatches.values().stream().limit(10).toList());
    }

    @Override
    public CpsGoodsSquareSearchRespVO getVendorGoods(String sourceCode, String platformCode, String vendorCode, Integer pageSize) {
        String effectivePlatformCode = StringUtils.hasText(platformCode)
                ? platformCode.trim().toLowerCase(Locale.ROOT) : PLATFORM_TAOBAO;
        String effectiveVendorCode = resolveVendorCode(effectivePlatformCode, vendorCode);
        String routeMode = StringUtils.hasText(vendorCode) ? "STRICT" : "AUTO";
        int pullCount = pageSize == null ? 20 : Math.max(1, Math.min(pageSize, 100));

        if ("jd".equals(effectivePlatformCode) && "official".equals(effectiveVendorCode)) {
            return loadJdOfficialVendorGoods(sourceCode, vendorCode, effectiveVendorCode, 1, pullCount);
        }
        if (PLATFORM_TAOBAO.equals(effectivePlatformCode) && "haodanku".equals(effectiveVendorCode)) {
            CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
            request.setSearchMode("haodanku_column");
            request.setChannelCode(firstText(sourceCode, "hot"));
            request.setPageNo(1);
            request.setPageSize(pullCount);
            CpsGoodsSearchResult result = goodsService.searchGoods(PLATFORM_TAOBAO, request, "haodanku");
            List<CpsGoodsItem> goods = result == null || result.getList() == null
                    ? Collections.emptyList() : result.getList();
            return CpsGoodsSquareSearchRespVO.builder()
                    .list(toGoodsRespList(goods, effectiveVendorCode))
                    .total(result != null && result.getTotal() != null ? result.getTotal() : (long) goods.size())
                    .nextPageId(result != null ? result.getNextPageId() : null)
                    .pageNo(1)
                    .pageSize(pullCount)
                    .requestedVendorCode(vendorCode)
                    .actualVendorCode(effectiveVendorCode)
                    .routeMode(routeMode)
                    .fallbackUsed(false)
                    .sourceType("VENDOR_CHANNEL")
                    .sourceLabel("淘宝 · 好单库精选频道")
                    .sourceDetail("频道：" + haodankuChannelTitle(sourceCode))
                    .emptyReasonCode(goods.isEmpty() ? "NO_MATCH" : null)
                    .build();
        }
        if (!PLATFORM_TAOBAO.equals(effectivePlatformCode) || !DEFAULT_VENDOR_CODE.equals(effectiveVendorCode)) {
            return CpsGoodsSquareSearchRespVO.builder()
                    .list(Collections.emptyList())
                    .total(0L)
                    .pageNo(1)
                    .pageSize(pullCount)
                    .requestedVendorCode(vendorCode)
                    .actualVendorCode(effectiveVendorCode)
                    .routeMode(routeMode)
                    .fallbackUsed(false)
                    .fallbackReason("VENDOR_RANKING_UNSUPPORTED")
                    .sourceType("VENDOR_RANKING")
                    .sourceLabel(presets().platformDisplayName(effectivePlatformCode) + " · 供应商榜单")
                    .emptyReasonCode("NO_MATCH")
                    .build();
        }
        CpsVendorConfig config = platformClientFactory.getVendorConfig(effectiveVendorCode, effectivePlatformCode);
        if (config == null) {
            return CpsGoodsSquareSearchRespVO.builder()
                    .list(Collections.emptyList())
                    .total(0L)
                    .pageNo(1)
                    .pageSize(pullCount)
                    .requestedVendorCode(vendorCode)
                    .actualVendorCode(effectiveVendorCode)
                    .routeMode(routeMode)
                    .fallbackUsed(false)
                    .fallbackReason("VENDOR_UNAVAILABLE")
                    .sourceType("VENDOR_RANKING")
                    .sourceLabel("淘宝 · 大淘客榜单")
                    .emptyReasonCode("VENDOR_NOT_CONFIGURED")
                    .build();
        }
        CpsSelectionRule rule = buildVendorGoodsRule(sourceCode, effectiveVendorCode, effectivePlatformCode);
        CpsThirdPartyPage<CpsGoodsSquareGoodsRespVO> page = dtkSelectionLibraryClient.fetchThemeGoodsPage(rule, pullCount, config);
        List<CpsGoodsSquareGoodsRespVO> list = page == null || page.getList() == null
                ? Collections.emptyList() : page.getList();
        int effectivePageSize = page != null && page.getPageSize() != null && page.getPageSize() > 0
                ? page.getPageSize() : pullCount;
        long total = page != null && page.getTotal() != null
                ? page.getTotal() : (list.isEmpty() ? 0L : -1L);
        return CpsGoodsSquareSearchRespVO.builder()
                .list(list)
                .total(total)
                .nextPageId(page != null ? page.getNextPageId() : null)
                .pageNo(1)
                .pageSize(effectivePageSize)
                .requestedVendorCode(vendorCode)
                .actualVendorCode(effectiveVendorCode)
                .routeMode(routeMode)
                .fallbackUsed(false)
                .sourceType("VENDOR_RANKING")
                .sourceLabel("淘宝 · 大淘客" + vendorGoodsTitle(rule.getVendorThemeSource()))
                .sourceDetail("大淘客官方榜单接口实时拉取")
                .emptyReasonCode(list.isEmpty() ? "NO_MATCH" : null)
                .build();
    }

    @Override
    public CpsGoodsSquareSearchRespVO getSelectionThemeGoods(String themeCode, Integer pageNo, Integer pageSize) {
        CpsGoodsSquareSearchReqVO reqVO = new CpsGoodsSquareSearchReqVO();
        reqVO.setPageNo(pageNo);
        reqVO.setPageSize(pageSize);
        return getSelectionThemeGoods(themeCode, reqVO);
    }

    @Override
    public CpsGoodsSquareSearchRespVO getSelectionThemeGoods(String themeCode, CpsGoodsSquareSearchReqVO reqVO) {
        int effectivePageNo = (reqVO != null && reqVO.getPageNo() != null) ? Math.max(reqVO.getPageNo(), 1) : 1;
        int effectivePageSize = (reqVO != null && reqVO.getPageSize() != null)
                ? Math.max(1, Math.min(reqVO.getPageSize(), 100)) : 20;
        if (!StringUtils.hasText(themeCode)) {
            return emptySearchResult(effectivePageNo, effectivePageSize);
        }
        CpsSelectionThemeDO theme = selectionThemeMapper.selectPublishedGoodsSquareByThemeCode(themeCode);
        if (theme == null) {
            return emptySearchResult(effectivePageNo, effectivePageSize);
        }
        List<CpsSelectionThemeItemDO> items = selectionThemeItemMapper.selectEnabledListByThemeId(theme.getId());
        if (items == null || items.isEmpty()) {
            return emptySearchResult(effectivePageNo, effectivePageSize);
        }

        java.util.stream.Stream<CpsSelectionThemeItemDO> stream = items.stream();
        if (reqVO != null) {
            String keyword = reqVO.getKeyword();
            if (StringUtils.hasText(keyword)
                    && (theme.getThemeName() == null || !theme.getThemeName().equalsIgnoreCase(keyword.trim()))) {
                String kw = keyword.trim().toLowerCase(Locale.ROOT);
                stream = stream.filter(item ->
                        (item.getTitle() != null && item.getTitle().toLowerCase(Locale.ROOT).contains(kw))
                                || (item.getGoodsId() != null && item.getGoodsId().contains(kw))
                                || (item.getShopName() != null && item.getShopName().toLowerCase(Locale.ROOT).contains(kw))
                                || (item.getBrandName() != null && item.getBrandName().toLowerCase(Locale.ROOT).contains(kw))
                                || (item.getSellingPoint() != null && item.getSellingPoint().toLowerCase(Locale.ROOT).contains(kw)));
            }
            if (StringUtils.hasText(reqVO.getPlatformCode())) {
                String pCode = reqVO.getPlatformCode().trim();
                stream = stream.filter(item -> pCode.equalsIgnoreCase(item.getPlatformCode()));
            }
            if (StringUtils.hasText(reqVO.getVendorCode())) {
                String targetVendor = reqVO.getVendorCode().trim();
                stream = stream.filter(item -> {
                    String itemVendor = StringUtils.hasText(item.getVendorCode())
                            ? item.getVendorCode().trim()
                            : (theme.getVendorCode() == null ? "" : theme.getVendorCode().trim());
                    return targetVendor.equalsIgnoreCase(itemVendor);
                });
            }
            if (reqVO.getPriceLowerLimit() != null) {
                stream = stream.filter(item -> item.getActualPrice() != null
                        && item.getActualPrice().compareTo(reqVO.getPriceLowerLimit()) >= 0);
            }
            if (reqVO.getPriceUpperLimit() != null) {
                stream = stream.filter(item -> item.getActualPrice() != null
                        && item.getActualPrice().compareTo(reqVO.getPriceUpperLimit()) <= 0);
            }
            if (reqVO.getMinCommissionRate() != null) {
                stream = stream.filter(item -> item.getCommissionRate() != null
                        && item.getCommissionRate().compareTo(reqVO.getMinCommissionRate()) >= 0);
            }
            if (reqVO.getMinCommissionAmount() != null) {
                stream = stream.filter(item -> item.getCommissionAmount() != null
                        && item.getCommissionAmount().compareTo(reqVO.getMinCommissionAmount()) >= 0);
            }
            if (reqVO.getMinMonthSales() != null) {
                stream = stream.filter(item -> item.getMonthSales() != null
                        && item.getMonthSales() >= reqVO.getMinMonthSales());
            }
            if (Integer.valueOf(1).equals(reqVO.getHasCoupon())) {
                stream = stream.filter(item -> item.getCouponPrice() != null
                        && item.getCouponPrice().compareTo(BigDecimal.ZERO) > 0);
            }
            if (StringUtils.hasText(reqVO.getCategoryId()) && !"0".equals(reqVO.getCategoryId())) {
                stream = stream.filter(item -> item.getCategoryName() != null
                        && item.getCategoryName().contains(reqVO.getCategoryId()));
            }
            Integer sortType = reqVO.getSortType();
            if (sortType != null) {
                stream = switch (sortType) {
                    case 1 -> stream.sorted(Comparator.comparing(CpsSelectionThemeItemDO::getMonthSales,
                            Comparator.nullsLast(Comparator.reverseOrder())));
                    case 2 -> stream.sorted(Comparator.comparing(CpsSelectionThemeItemDO::getActualPrice,
                            Comparator.nullsLast(Comparator.naturalOrder())));
                    case 3 -> stream.sorted(Comparator.comparing(CpsSelectionThemeItemDO::getActualPrice,
                            Comparator.nullsLast(Comparator.reverseOrder())));
                    case 4 -> stream.sorted(Comparator.comparing(CpsSelectionThemeItemDO::getCommissionRate,
                            Comparator.nullsLast(Comparator.reverseOrder())));
                    case 5 -> stream.sorted(Comparator.comparing(CpsSelectionThemeItemDO::getCouponPrice,
                            Comparator.nullsLast(Comparator.reverseOrder())));
                    case 6 -> stream.sorted(Comparator.comparing(CpsSelectionThemeItemDO::getId,
                            Comparator.nullsLast(Comparator.reverseOrder())));
                    default -> stream;
                };
            }
        }

        List<CpsSelectionThemeItemDO> filteredItems = stream.toList();
        long offset = (long) (effectivePageNo - 1) * effectivePageSize;
        int fromIndex = (int) Math.min(offset, filteredItems.size());
        int toIndex = Math.min(fromIndex + effectivePageSize, filteredItems.size());
        List<CpsGoodsSquareGoodsRespVO> list = filteredItems.subList(fromIndex, toIndex).stream()
                .map(item -> toSelectionThemeGoodsResp(item, theme))
                .toList();
        return CpsGoodsSquareSearchRespVO.builder()
                .list(list)
                .total((long) filteredItems.size())
                .pageNo(effectivePageNo)
                .pageSize(effectivePageSize)
                .requestedVendorCode(reqVO != null ? reqVO.getVendorCode() : null)
                .actualVendorCode(firstText(reqVO != null ? reqVO.getVendorCode() : null, theme.getVendorCode()))
                .routeMode("LOCAL_THEME")
                .fallbackUsed(false)
                .sourceType("SELECTION_THEME")
                .sourceLabel("选品库主题「" + firstText(theme.getThemeName(), theme.getThemeCode()) + "」")
                .sourceDetail("本地已发布选品主题快照（编码：" + theme.getThemeCode() + "）")
                .emptyReasonCode(list.isEmpty() ? "NO_MATCH" : null)
                .build();
    }

    @Override
    public CpsGoodsSquareSearchRespVO searchByImage(CpsGoodsSquareSearchReqVO reqVO) {
        reqVO.setPlatformCode(PLATFORM_TAOBAO);
        reqVO.setVendorCode(resolveVendorCode(PLATFORM_TAOBAO, reqVO.getVendorCode()));
        reqVO.setSearchMode(SEARCH_MODE_IMAGE);
        reqVO.setImageBase64(normalizeImageBase64(reqVO.getImageBase64()));
        return searchGoods(reqVO);
    }

    @Override
    public CpsGoodsSquareLinkRespVO generateLink(CpsGoodsSquareLinkReqVO reqVO) {
        if (reqVO.getMemberId() != null) {
            throw new IllegalArgumentException("UNTRUSTED_IDENTITY: memberId cannot be supplied by the request");
        }
        CpsDefaultAttributionMemberRespVO defaultMember = defaultAttributionMemberService == null
                ? null : defaultAttributionMemberService.getDefaultAttributionMember();
        Long attributionMemberId = defaultMember != null && Boolean.TRUE.equals(defaultMember.getConfigured())
                ? defaultMember.getMemberId() : null;
        String attributionMemberNickname = attributionMemberId != null ? defaultMember.getNickname() : null;

        boolean strict = StringUtils.hasText(reqVO.getVendorCode());
        String adzoneId = !StringUtils.hasText(reqVO.getAdzoneId()) && StringUtils.hasText(reqVO.getVendorCode())
                ? goodsService.resolvePromotionAdzoneId(
                        reqVO.getPlatformCode(), attributionMemberId, reqVO.getAdzoneId(), reqVO.getVendorCode())
                : goodsService.resolvePromotionAdzoneId(
                        reqVO.getPlatformCode(), attributionMemberId, reqVO.getAdzoneId());
        CpsPromotionLinkResult linkResult = CpsVendorRouteContext.runStrict(strict, () ->
                goodsService.generatePromotionLink(
                        reqVO.getPlatformCode(), reqVO.getGoodsId(), reqVO.getGoodsSign(), attributionMemberId,
                        adzoneId, reqVO.getVendorCode()));
        if (linkResult == null || !linkResult.hasPromotionMaterial()) {
            return CpsGoodsSquareLinkRespVO.builder()
                    .linkStatus(LINK_STATUS_FAILED)
                    .linkMessage(strict
                            ? "指定供应商未返回有效推广链接（不支持转链或暂不可用）"
                            : "平台未返回有效推广链接")
                    .adzoneId(adzoneId)
                    .requestedVendorCode(reqVO.getVendorCode())
                    .routeMode(strict ? "STRICT" : "AUTO")
                    .fallbackUsed(false)
                    .attributedMemberId(attributionMemberId)
                    .attributedMemberNickname(attributionMemberNickname)
                    .build();
        }

        String promotionUrl = firstText(linkResult.getShortUrl(), linkResult.getLongUrl(), linkResult.getMobileUrl());
        String effectiveVendorCode = firstText(
                linkResult.getActualVendorCode(),
                reqVO.getVendorCode(),
                platformClientFactory.resolveActiveVendorCode(reqVO.getPlatformCode()));
        String effectiveAdzoneId = firstText(linkResult.getActualAdzoneId(), adzoneId);
        Long transferRecordId = linkResult.getAttributionRecordId();
        if (transferRecordId == null) {
            CpsTransferRecordDO record = CpsTransferRecordDO.builder()
                    .memberId(attributionMemberId)
                    .platformCode(reqVO.getPlatformCode())
                    .vendorCode(effectiveVendorCode)
                    .originalContent(reqVO.getOriginalContent())
                    .itemId(reqVO.getGoodsId())
                    .itemTitle(reqVO.getTitle())
                    .promotionUrl(promotionUrl)
                    .taoCommand(linkResult.getTpwd())
                    .adzoneId(effectiveAdzoneId)
                    .status(1)
                    .build();
            transferRecordMapper.insert(record);
            transferRecordId = record.getId();
        }

        // 回标近期搜索转化信号并失效推荐缓存
        if (searchHistoryService != null) {
            searchHistoryService.markConverted(reqVO.getPlatformCode(), firstText(reqVO.getTitle(), reqVO.getGoodsId()));
        }
        if (aiRecommendService != null) {
            aiRecommendService.evictUserCache(reqVO.getPlatformCode());
        }

        return CpsGoodsSquareLinkRespVO.builder()
                .linkStatus(LINK_STATUS_SUCCESS)
                .linkMessage("转链成功")
                .transferRecordId(transferRecordId)
                .adzoneId(effectiveAdzoneId)
                .shortUrl(linkResult.getShortUrl())
                .longUrl(linkResult.getLongUrl())
                .tpwd(linkResult.getTpwd())
                .mobileUrl(linkResult.getMobileUrl())
                .actualPrice(linkResult.getActualPrice())
                .commissionRate(linkResult.getCommissionRate())
                .commissionAmount(linkResult.getCommissionAmount())
                .couponInfo(linkResult.getCouponInfo())
                .promotionContent(buildPromotionContent(reqVO, linkResult))
                .requestedVendorCode(firstText(linkResult.getRequestedVendorCode(), reqVO.getVendorCode()))
                .actualVendorCode(effectiveVendorCode)
                .routeMode(firstText(linkResult.getRouteMode(), strict ? "STRICT" : "AUTO"))
                .fallbackUsed(Boolean.TRUE.equals(linkResult.getFallbackUsed()))
                .fallbackReason(linkResult.getFallbackReason())
                .attributedMemberId(attributionMemberId)
                .attributedMemberNickname(attributionMemberNickname)
                .build();
    }

    @Override
    public CpsPlatformSearchConfigVO getPlatformSearchConfig(String platformCode) {
        return presets().getConfigVO(platformCode);
    }

    @Override
    public CpsPlatformSearchConfigVO savePlatformSearchConfig(CpsPlatformSearchConfigVO reqVO) {
        return presets().saveConfig(reqVO);
    }

    // ==================== 初始货源决策内部方法 ====================

    private CpsGoodsSquareSearchRespVO tryLoadSelectionThemeFeed(
            String platformCode,
            String explicitThemeCode,
            CpsPlatformSearchConfigDO dbConfig,
            CpsGoodsSquareInitialFeedReqVO reqVO) {
        String candidateCode = firstText(explicitThemeCode, dbConfig != null ? dbConfig.getDefaultThemeCode() : null);
        CpsGoodsSquareSearchReqVO filterReq = toSearchReqFromInitial(reqVO);
        if (StringUtils.hasText(candidateCode)) {
            CpsGoodsSquareSearchRespVO resp = getSelectionThemeGoods(candidateCode, filterReq);
            if (resp != null && !isEmpty(resp.getList())) {
                return resp;
            }
        }
        List<CpsSelectionThemeDO> themes = selectionThemeMapper.selectPublishedGoodsSquareThemes(platformCode);
        if (themes == null || themes.isEmpty()) {
            return null;
        }
        for (CpsSelectionThemeDO theme : themes) {
            CpsGoodsSquareSearchRespVO resp = getSelectionThemeGoods(theme.getThemeCode(), filterReq);
            if (resp != null && !isEmpty(resp.getList())) {
                return resp;
            }
        }
        return null;
    }

    private CpsGoodsSquareSearchRespVO tryLoadVendorNativeFeed(
            String platformCode,
            String requestedVendor,
            String effectiveVendor,
            CpsGoodsSquareInitialFeedReqVO reqVO,
            CpsPlatformSearchConfigDO dbConfig,
            boolean explicitVendorFeed) {
        int pageNo = reqVO.getPageNo() == null ? 1 : Math.max(1, reqVO.getPageNo());
        int pageSize = reqVO.getPageSize() == null ? 20 : Math.max(1, Math.min(reqVO.getPageSize(), 100));
        String channelCode = firstText(reqVO.getChannelCode(),
                dbConfig != null ? dbConfig.getDefaultVendorChannel() : null);
        String routeMode = StringUtils.hasText(requestedVendor) ? "STRICT" : "AUTO";

        try {
            // 淘宝 + 大淘客：
            // 1. 显式选择「官方/供应商榜单」或指定了榜单 channelCode 时走官方榜单货盘；
            // 2. 其他无词初始流/分类筛选/高级筛选场景直接调用大淘客搜索接口 /goods/get-dtk-search-goods（支持 keyWords 留空）
            if (PLATFORM_TAOBAO.equals(platformCode) && DEFAULT_VENDOR_CODE.equals(effectiveVendor)) {
                if (explicitVendorFeed || StringUtils.hasText(reqVO.getChannelCode())) {
                    String rankCode = firstText(channelCode, "DAILY_EXPLOSIVE");
                    return loadDataokeVendorRankingFeed(rankCode, platformCode, requestedVendor, effectiveVendor, reqVO);
                }
                return loadDataokeSearchFeed(platformCode, requestedVendor, effectiveVendor, reqVO);
            }
            // 淘宝 + 好单库：/column 精选频道（原生支持类目、排序、价格、销量、券额、天猫）
            if (PLATFORM_TAOBAO.equals(platformCode) && "haodanku".equals(effectiveVendor)) {
                CpsGoodsSearchRequest req = buildInitialSearchRequest(reqVO);
                req.setSearchMode("haodanku_column");
                if (StringUtils.hasText(channelCode)) {
                    req.setChannelCode(channelCode);
                }
                CpsGoodsSearchResult result = goodsService.searchGoods(platformCode, req, requestedVendor);
                List<CpsGoodsItem> items = result == null || result.getList() == null
                        ? Collections.emptyList() : result.getList();
                if (!items.isEmpty()) {
                    return CpsGoodsSquareSearchRespVO.builder()
                            .list(toGoodsRespList(items, firstText(result.getActualVendorCode(), effectiveVendor)))
                            .total(result.getTotal() != null ? result.getTotal() : (long) items.size())
                            .nextPageId(result.getNextPageId())
                            .pageNo(pageNo)
                            .pageSize(pageSize)
                            .requestedVendorCode(requestedVendor)
                            .actualVendorCode(firstText(result.getActualVendorCode(), effectiveVendor))
                            .routeMode(firstText(result.getRouteMode(), routeMode))
                            .fallbackUsed(Boolean.TRUE.equals(result.getFallbackUsed()))
                            .fallbackReason(result.getFallbackReason())
                            .sourceType("VENDOR_CHANNEL")
                            .sourceLabel("淘宝 · 好单库精选频道")
                            .sourceDetail(StringUtils.hasText(channelCode)
                                    ? "频道：" + haodankuChannelTitle(channelCode) : "好单库全类目精选频道")
                            .build();
                }
                if (explicitVendorFeed && result != null && StringUtils.hasText(result.getFallbackReason())) {
                    return buildEmptyFeedResult(platformCode, requestedVendor,
                            firstText(result.getActualVendorCode(), effectiveVendor), pageNo, pageSize,
                            "VENDOR_CHANNEL", "淘宝 · 好单库精选频道", result.getFallbackReason(),
                            classifyEmptyReason(result.getFallbackReason(), platformCode, effectiveVendor));
                }
                return null;
            }
            // 京东 + 官方联盟：未选具体类目（或显式频道模式）时走京粉精选频道；若指定了类目则交给 goods.query 按 cid1 筛选
            if ("jd".equals(platformCode) && "official".equals(effectiveVendor)) {
                boolean hasCategoryFilter = StringUtils.hasText(reqVO.getCategoryId())
                        && !"0".equals(reqVO.getCategoryId().trim());
                if (!hasCategoryFilter || explicitVendorFeed || StringUtils.hasText(reqVO.getChannelCode())) {
                    String eliteId = firstText(channelCode, "1");
                    return loadJdOfficialVendorGoods(eliteId, requestedVendor, effectiveVendor, pageNo, pageSize);
                }
                return null;
            }
            // 唯品会 + 官方联盟 / 订单侠：原生特卖推荐流
            if ("vip".equals(platformCode) && ("official".equals(effectiveVendor) || "dingdanxia".equals(effectiveVendor))) {
                CpsGoodsSearchRequest req = buildInitialSearchRequest(reqVO);
                req.setKeyword(null);
                CpsGoodsSearchResult result = goodsService.searchGoods(platformCode, req, requestedVendor);
                List<CpsGoodsItem> items = result == null || result.getList() == null
                        ? Collections.emptyList() : result.getList();
                if (!items.isEmpty()) {
                    return CpsGoodsSquareSearchRespVO.builder()
                            .list(toGoodsRespList(items, firstText(result.getActualVendorCode(), effectiveVendor)))
                            .total(result.getTotal() != null ? result.getTotal() : (long) items.size())
                            .pageNo(pageNo)
                            .pageSize(pageSize)
                            .requestedVendorCode(requestedVendor)
                            .actualVendorCode(firstText(result.getActualVendorCode(), effectiveVendor))
                            .routeMode(firstText(result.getRouteMode(), routeMode))
                            .fallbackUsed(Boolean.TRUE.equals(result.getFallbackUsed()))
                            .sourceType("VENDOR_CHANNEL")
                            .sourceLabel("唯品会 · " + presets().vendorDisplayName(effectiveVendor) + "特卖精选")
                            .sourceDetail("无关键词原生特卖精选流")
                            .build();
                }
                return null;
            }
            // 好单库多平台（拼多多/京东/唯品会）：尝试无词列表接口
            if ("haodanku".equals(effectiveVendor)
                    && ("pdd".equals(platformCode) || "jd".equals(platformCode) || "vip".equals(platformCode))) {
                CpsGoodsSearchRequest req = buildInitialSearchRequest(reqVO);
                req.setSearchMode("haodanku_list");
                req.setKeyword(null);
                CpsGoodsSearchResult result = goodsService.searchGoods(platformCode, req, requestedVendor);
                List<CpsGoodsItem> items = result == null || result.getList() == null
                        ? Collections.emptyList() : result.getList();
                if (!items.isEmpty()) {
                    return CpsGoodsSquareSearchRespVO.builder()
                            .list(toGoodsRespList(items, firstText(result.getActualVendorCode(), effectiveVendor)))
                            .total(result.getTotal() != null ? result.getTotal() : (long) items.size())
                            .nextPageId(result.getNextPageId())
                            .pageNo(pageNo)
                            .pageSize(pageSize)
                            .requestedVendorCode(requestedVendor)
                            .actualVendorCode(firstText(result.getActualVendorCode(), effectiveVendor))
                            .routeMode(firstText(result.getRouteMode(), routeMode))
                            .fallbackUsed(Boolean.TRUE.equals(result.getFallbackUsed()))
                            .sourceType("VENDOR_CHANNEL")
                            .sourceLabel(presets().platformDisplayName(platformCode) + " · 好单库精选列表")
                            .sourceDetail("好单库多平台精选列表接口")
                            .build();
                }
            }
        } catch (Exception e) {
            log.debug("[goods-square] 原生初始流拉取失败，将降级推荐配置: platform={}, vendor={}, err={}",
                    platformCode, effectiveVendor, e.getMessage());
        }
        return null;
    }

    private CpsGoodsSquareSearchRespVO loadSeedKeywordFeed(
            String platformCode,
            String requestedVendor,
            String effectiveVendor,
            CpsGoodsSquareInitialFeedReqVO reqVO) {
        int pageNo = reqVO.getPageNo() == null ? 1 : Math.max(1, reqVO.getPageNo());
        int pageSize = reqVO.getPageSize() == null ? 20 : Math.max(1, Math.min(reqVO.getPageSize(), 100));
        CpsGoodsSquarePlatformPresetRegistry presets = presets();
        CpsGoodsSquarePlatformPresetRegistry.ResolvedList<String> seeds = presets.resolveSeedKeywords(platformCode);
        String categorySeed = resolveCategorySeedKeyword(
                platformCode, effectiveVendor, reqVO.getCategoryId(), reqVO.getSubCategoryId(), reqVO.getCategoryName());
        String seedKeyword = firstText(categorySeed, seeds.items().isEmpty() ? "抽纸" : seeds.items().get(0));
        String sourceType = "platform_config".equals(seeds.source()) ? "PLATFORM_DEFAULT_CONFIG" : "PRESET_FALLBACK";
        String sourceLabel = presets.platformDisplayName(platformCode) + " · "
                + ("platform_config".equals(seeds.source()) ? "默认推荐配置" : "平台默认推荐");
        String routeMode = StringUtils.hasText(requestedVendor) ? "STRICT" : "AUTO";

        CpsGoodsSearchRequest req = buildInitialSearchRequest(reqVO);
        req.setKeyword(seedKeyword);
        try {
            CpsGoodsSearchResult result = goodsService.searchGoods(platformCode, req, requestedVendor);
            List<CpsGoodsItem> items = result == null || result.getList() == null
                    ? Collections.emptyList() : result.getList();
            String actualVendor = firstText(result != null ? result.getActualVendorCode() : null, effectiveVendor);
            String fallbackReason = result != null ? result.getFallbackReason() : null;
            return CpsGoodsSquareSearchRespVO.builder()
                    .list(toGoodsRespList(items, actualVendor))
                    .total(result != null && result.getTotal() != null ? result.getTotal() : (long) items.size())
                    .nextPageId(result != null ? result.getNextPageId() : null)
                    .pageNo(pageNo)
                    .pageSize(pageSize)
                    .requestedVendorCode(requestedVendor)
                    .actualVendorCode(actualVendor)
                    .routeMode(firstText(result != null ? result.getRouteMode() : null, routeMode))
                    .fallbackUsed(result != null && Boolean.TRUE.equals(result.getFallbackUsed()))
                    .fallbackReason(fallbackReason)
                    .sourceType(sourceType)
                    .sourceLabel(sourceLabel)
                    .sourceDetail("依据默认推荐主题「" + seedKeyword + "」加载（非用户输入关键词）")
                    .emptyReasonCode(items.isEmpty() ? classifyEmptyReason(fallbackReason, platformCode, actualVendor) : null)
                    .build();
        } catch (Exception e) {
            return buildEmptyFeedResult(platformCode, requestedVendor, effectiveVendor, pageNo, pageSize,
                    sourceType, sourceLabel, e.getMessage(), classifyExceptionReason(e));
        }
    }

    // ==================== 辅助与校验方法 ====================

    private CpsGoodsSearchRequest buildSearchRequest(CpsGoodsSquareSearchReqVO reqVO) {
        CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
        request.setKeyword(StringUtils.hasText(reqVO.getKeyword()) ? reqVO.getKeyword().trim() : null);
        request.setSearchMode(reqVO.getSearchMode());
        request.setSearchField(reqVO.getSearchField());
        request.setImageBase64(normalizeImageBase64(reqVO.getImageBase64()));
        request.setStrictVendor(StringUtils.hasText(reqVO.getVendorCode()));
        request.setPageNo(reqVO.getPageNo() == null ? 1 : reqVO.getPageNo());
        request.setPageId(reqVO.getPageId());
        request.setPageSize(reqVO.getPageSize() == null ? 20 : reqVO.getPageSize());
        request.setPriceLowerLimit(reqVO.getPriceLowerLimit());
        request.setPriceUpperLimit(reqVO.getPriceUpperLimit());
        request.setSortType(reqVO.getSortType() == null ? 0 : reqVO.getSortType());
        request.setHasCoupon(reqVO.getHasCoupon());
        request.setChannelCode(reqVO.getChannelCode());
        request.setCategoryId(reqVO.getCategoryId());
        request.setSubCategoryId(reqVO.getSubCategoryId());
        request.setCategoryName(reqVO.getCategoryName());
        request.setMinCommissionRate(reqVO.getMinCommissionRate());
        request.setMinCommissionAmount(reqVO.getMinCommissionAmount());
        request.setMinMonthSales(reqVO.getMinMonthSales());
        request.setCouponAmountMin(reqVO.getCouponAmountMin());
        request.setCouponPriceUpperLimit(reqVO.getCouponPriceUpperLimit());
        request.setBrandOnly(reqVO.getBrandOnly());
        request.setActivityTag(reqVO.getActivityTag());
        if (PLATFORM_TAOBAO.equals(reqVO.getPlatformCode())) {
            request.setHotRankMin(reqVO.getHotRankMin());
            request.setCouponExpireDays(reqVO.getCouponExpireDays());
            request.setTmallOnly(reqVO.getTmallOnly());
            request.setHaitaoOnly(reqVO.getHaitaoOnly());
            request.setGoldSellerOnly(reqVO.getGoldSellerOnly());
            request.setTchaoshiOnly(reqVO.getTchaoshiOnly());
            request.setJuhuasuanOnly(reqVO.getJuhuasuanOnly());
            request.setTaoqianggouOnly(reqVO.getTaoqianggouOnly());
            request.setInspectedGoodsOnly(reqVO.getInspectedGoodsOnly());
            request.setFreeshipRemoteDistrict(reqVO.getFreeshipRemoteDistrict());
            request.setShopType(reqVO.getShopType());
            request.setGoodsPerformance(reqVO.getGoodsPerformance());
            request.setCommercialOnly(reqVO.getCommercialOnly());
            request.setPreSaleOnly(reqVO.getPreSaleOnly());
        }
        return request;
    }

    private CpsGoodsSearchRequest buildInitialSearchRequest(CpsGoodsSquareInitialFeedReqVO reqVO) {
        CpsGoodsSearchRequest req = new CpsGoodsSearchRequest();
        req.setStrictVendor(StringUtils.hasText(reqVO.getVendorCode()));
        req.setPageNo(reqVO.getPageNo() == null ? 1 : reqVO.getPageNo());
        req.setPageId(reqVO.getPageId());
        req.setPageSize(reqVO.getPageSize() == null ? 20 : reqVO.getPageSize());
        req.setSortType(reqVO.getSortType() == null ? 0 : reqVO.getSortType());
        req.setCategoryId(reqVO.getCategoryId());
        req.setSubCategoryId(reqVO.getSubCategoryId());
        req.setCategoryName(reqVO.getCategoryName());
        req.setChannelCode(reqVO.getChannelCode());
        req.setPriceLowerLimit(reqVO.getPriceLowerLimit());
        req.setPriceUpperLimit(reqVO.getPriceUpperLimit());
        req.setHasCoupon(reqVO.getHasCoupon());
        req.setMinCommissionRate(reqVO.getMinCommissionRate());
        req.setMinCommissionAmount(reqVO.getMinCommissionAmount());
        req.setMinMonthSales(reqVO.getMinMonthSales());
        req.setCouponAmountMin(reqVO.getCouponAmountMin());
        req.setCouponPriceUpperLimit(reqVO.getCouponPriceUpperLimit());
        req.setTmallOnly(reqVO.getTmallOnly());
        req.setBrandOnly(reqVO.getBrandOnly());
        req.setShopType(reqVO.getShopType());
        req.setGoodsPerformance(reqVO.getGoodsPerformance());
        return req;
    }

    private CpsGoodsSquareInitialFeedReqVO toInitialFeedReq(CpsGoodsSquareSearchReqVO reqVO) {
        CpsGoodsSquareInitialFeedReqVO init = new CpsGoodsSquareInitialFeedReqVO();
        init.setPlatformCode(firstText(reqVO.getPlatformCode(), PLATFORM_TAOBAO));
        init.setVendorCode(reqVO.getVendorCode());
        init.setChannelCode(reqVO.getChannelCode());
        init.setCategoryId(reqVO.getCategoryId());
        init.setSubCategoryId(reqVO.getSubCategoryId());
        init.setCategoryName(reqVO.getCategoryName());
        init.setSortType(reqVO.getSortType());
        init.setPageNo(reqVO.getPageNo());
        init.setPageId(reqVO.getPageId());
        init.setPageSize(reqVO.getPageSize());
        init.setPriceLowerLimit(reqVO.getPriceLowerLimit());
        init.setPriceUpperLimit(reqVO.getPriceUpperLimit());
        init.setHasCoupon(reqVO.getHasCoupon());
        init.setMinCommissionRate(reqVO.getMinCommissionRate());
        init.setMinCommissionAmount(reqVO.getMinCommissionAmount());
        init.setMinMonthSales(reqVO.getMinMonthSales());
        init.setCouponAmountMin(reqVO.getCouponAmountMin());
        init.setCouponPriceUpperLimit(reqVO.getCouponPriceUpperLimit());
        init.setTmallOnly(reqVO.getTmallOnly());
        init.setBrandOnly(reqVO.getBrandOnly());
        init.setShopType(reqVO.getShopType());
        init.setGoodsPerformance(reqVO.getGoodsPerformance());
        return init;
    }

    private CpsGoodsSquareSearchReqVO toSearchReqFromInitial(CpsGoodsSquareInitialFeedReqVO init) {
        CpsGoodsSquareSearchReqVO req = new CpsGoodsSquareSearchReqVO();
        req.setPlatformCode(init.getPlatformCode());
        req.setVendorCode(init.getVendorCode());
        req.setCategoryId(init.getCategoryId());
        req.setSubCategoryId(init.getSubCategoryId());
        req.setCategoryName(init.getCategoryName());
        req.setSortType(init.getSortType());
        req.setPageNo(init.getPageNo());
        req.setPageSize(init.getPageSize());
        req.setPriceLowerLimit(init.getPriceLowerLimit());
        req.setPriceUpperLimit(init.getPriceUpperLimit());
        req.setHasCoupon(init.getHasCoupon());
        req.setMinCommissionRate(init.getMinCommissionRate());
        req.setMinCommissionAmount(init.getMinCommissionAmount());
        req.setMinMonthSales(init.getMinMonthSales());
        return req;
    }

    private boolean hasNonTrivialInitialFilter(CpsGoodsSquareInitialFeedReqVO req) {
        return hasExtraInitialFilters(req) || StringUtils.hasText(req.getChannelCode());
    }

    private boolean hasExtraInitialFilters(CpsGoodsSquareInitialFeedReqVO req) {
        return (StringUtils.hasText(req.getCategoryId()) && !"0".equals(req.getCategoryId().trim()))
                || (StringUtils.hasText(req.getSubCategoryId()) && !"0".equals(req.getSubCategoryId().trim()))
                || hasNonCategoryExtraInitialFilters(req);
    }

    private boolean hasNonCategoryExtraInitialFilters(CpsGoodsSquareInitialFeedReqVO req) {
        return req.getPriceLowerLimit() != null
                || req.getPriceUpperLimit() != null
                || Integer.valueOf(1).equals(req.getHasCoupon())
                || req.getMinCommissionRate() != null
                || req.getMinCommissionAmount() != null
                || req.getMinMonthSales() != null
                || req.getCouponAmountMin() != null
                || req.getCouponPriceUpperLimit() != null
                || Boolean.TRUE.equals(req.getTmallOnly())
                || Boolean.TRUE.equals(req.getBrandOnly())
                || StringUtils.hasText(req.getShopType())
                || StringUtils.hasText(req.getGoodsPerformance());
    }

    private CpsGoodsSquareSearchRespVO loadJdOfficialVendorGoods(
            String sourceCode, String requestedVendor, String effectiveVendor, int pageNo, int pageSize) {
        String routeMode = StringUtils.hasText(requestedVendor) ? "STRICT" : "AUTO";
        CpsApiVendorClient vendorClient = platformClientFactory.getVendorClient(effectiveVendor, "jd");
        CpsVendorConfig config = platformClientFactory.getVendorConfig(effectiveVendor, "jd");
        if (vendorClient == null || config == null) {
            return buildEmptyFeedResult("jd", requestedVendor, effectiveVendor, pageNo, pageSize,
                    "VENDOR_CHANNEL", "京东 · 官方京粉精选", "京东官方供应商未配置凭证", "VENDOR_NOT_CONFIGURED");
        }
        CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
        request.setSearchMode("jingfen");
        request.setChannelCode(sourceCode);
        request.setKeyword(sourceCode);
        request.setPageNo(pageNo);
        request.setPageSize(pageSize);
        CpsGoodsSearchResult result = vendorClient.searchGoods(request, config);
        List<CpsGoodsItem> goods = result == null || result.getList() == null
                ? Collections.emptyList() : result.getList();
        return CpsGoodsSquareSearchRespVO.builder()
                .list(toGoodsRespList(goods, effectiveVendor))
                .total(result != null && result.getTotal() != null ? result.getTotal() : (long) goods.size())
                .pageNo(pageNo)
                .pageSize(pageSize)
                .requestedVendorCode(requestedVendor)
                .actualVendorCode(effectiveVendor)
                .routeMode(routeMode)
                .fallbackUsed(false)
                .fallbackReason(result != null ? result.getFallbackReason() : null)
                .sourceType("VENDOR_CHANNEL")
                .sourceLabel("京东 · 官方京粉精选")
                .sourceDetail("京粉频道编码：" + firstText(sourceCode, "1"))
                .emptyReasonCode(goods.isEmpty() ? classifyEmptyReason(result != null ? result.getFallbackReason() : null,
                        "jd", effectiveVendor) : null)
                .build();
    }

    private CpsGoodsSquareSearchRespVO loadDataokeSearchFeed(
            String platformCode,
            String requestedVendor,
            String effectiveVendor,
            CpsGoodsSquareInitialFeedReqVO reqVO) {
        int pageNo = reqVO.getPageNo() == null ? 1 : Math.max(1, reqVO.getPageNo());
        int pageSize = reqVO.getPageSize() == null ? 20 : Math.max(1, Math.min(reqVO.getPageSize(), 100));
        String routeMode = StringUtils.hasText(requestedVendor) ? "STRICT" : "AUTO";

        CpsGoodsSearchRequest req = buildInitialSearchRequest(reqVO);
        req.setKeyword(null);
        CpsGoodsSearchResult result = goodsService.searchGoods(platformCode, req, requestedVendor);
        List<CpsGoodsItem> rawList = result == null || result.getList() == null
                ? Collections.emptyList() : result.getList();

        CpsGoodsSquareSearchReqVO filterReq = toSearchReqFromInitial(reqVO);
        CpsApiVendorClient vendorClient = platformClientFactory.getVendorClient(effectiveVendor, platformCode);
        CpsVendorSearchCapabilityProfile capability = resolveCapabilityProfile(platformCode, effectiveVendor, vendorClient);
        FilterAuditResult audit = auditRequestedFilters(filterReq, capability);
        List<CpsGoodsItem> filteredList = applyPageLocalFilters(rawList, filterReq, audit.pageLocal());

        String actualVendor = firstText(result != null ? result.getActualVendorCode() : null, effectiveVendor);
        String fallbackReason = result != null ? result.getFallbackReason() : null;
        if (filteredList.isEmpty()) {
            if (hasNonTrivialInitialFilter(reqVO) || StringUtils.hasText(fallbackReason)) {
                return buildEmptyFeedResult(platformCode, requestedVendor, actualVendor, pageNo, pageSize,
                        "VENDOR_CHANNEL", "淘宝 · 大淘客搜索",
                        StringUtils.hasText(fallbackReason) ? fallbackReason : "当前筛选条件下暂无匹配的大淘客商品",
                        classifyEmptyReason(fallbackReason, platformCode, actualVendor));
            }
            return null;
        }

        long total = result != null && result.getTotal() != null && result.getTotal() >= 0
                ? result.getTotal() : filteredList.size();
        if (!audit.pageLocal().isEmpty() && filteredList.size() < rawList.size()) {
            total = filteredList.size();
        }
        String categoryLabel = StringUtils.hasText(reqVO.getCategoryName()) && !"全部".equals(reqVO.getCategoryName().trim())
                ? reqVO.getCategoryName().trim() : null;
        String baseDetail = categoryLabel != null
                ? "大淘客搜索接口实时拉取（分类：" + categoryLabel + "）"
                : "大淘客搜索接口实时拉取";
        String sourceDetail = audit.pageLocal().isEmpty()
                ? baseDetail
                : baseDetail + "（已应用当前页二次过滤：" + String.join("、", audit.pageLocal()) + "）";

        return CpsGoodsSquareSearchRespVO.builder()
                .list(toGoodsRespList(filteredList, actualVendor))
                .total(total)
                .nextPageId(result != null ? result.getNextPageId() : null)
                .pageNo(pageNo)
                .pageSize(pageSize)
                .requestedVendorCode(requestedVendor)
                .actualVendorCode(actualVendor)
                .routeMode(firstText(result != null ? result.getRouteMode() : null, routeMode))
                .fallbackUsed(result != null && Boolean.TRUE.equals(result.getFallbackUsed()))
                .fallbackReason(fallbackReason)
                .sourceType("VENDOR_CHANNEL")
                .sourceLabel("淘宝 · 大淘客搜索")
                .sourceDetail(sourceDetail)
                .appliedFilters(audit.applied())
                .ignoredFilters(audit.ignored())
                .pageLocalAppliedFilters(audit.pageLocal().isEmpty() ? null : audit.pageLocal())
                .build();
    }

    private CpsGoodsSquareSearchRespVO loadDataokeVendorRankingFeed(
            String sourceCode,
            String platformCode,
            String requestedVendor,
            String effectiveVendor,
            CpsGoodsSquareInitialFeedReqVO reqVO) {
        int pageNo = reqVO.getPageNo() == null ? 1 : Math.max(1, reqVO.getPageNo());
        int pageSize = reqVO.getPageSize() == null ? 20 : Math.max(1, Math.min(reqVO.getPageSize(), 100));
        String routeMode = StringUtils.hasText(requestedVendor) ? "STRICT" : "AUTO";
        CpsVendorConfig config = platformClientFactory.getVendorConfig(effectiveVendor, platformCode);
        if (config == null) {
            return CpsGoodsSquareSearchRespVO.builder()
                    .list(Collections.emptyList())
                    .total(0L)
                    .pageNo(pageNo)
                    .pageSize(pageSize)
                    .requestedVendorCode(requestedVendor)
                    .actualVendorCode(effectiveVendor)
                    .routeMode(routeMode)
                    .fallbackUsed(false)
                    .fallbackReason("VENDOR_UNAVAILABLE")
                    .sourceType("VENDOR_RANKING")
                    .sourceLabel("淘宝 · 大淘客榜单")
                    .emptyReasonCode("VENDOR_NOT_CONFIGURED")
                    .build();
        }
        CpsSelectionRule rule = buildVendorGoodsRule(sourceCode, effectiveVendor, platformCode);
        Map<String, Object> params = rule.getGoodsListParams();
        String goodsListUrl = rule.getGoodsListUrl();
        if (isDataokePageNumberUrl(goodsListUrl)) {
            params.put("page", pageNo);
        } else if (StringUtils.hasText(reqVO.getPageId())) {
            params.put("pageId", reqVO.getPageId().trim());
        } else {
            params.put("pageId", pageNo);
        }
        boolean nativeSorted = applyDataokeRankingSortParam(rule.getVendorThemeSource(), reqVO.getSortType(), params);
        applyDataokeRankingCategoryParam(rule.getVendorThemeSource(), reqVO.getCategoryId(), params);

        List<String> localFilterKeys = collectRankingLocalFilterKeys(reqVO);
        int pullCount = localFilterKeys.isEmpty() ? pageSize : Math.min(Math.max(pageSize, 50), 100);
        CpsThirdPartyPage<CpsGoodsSquareGoodsRespVO> page = dtkSelectionLibraryClient.fetchThemeGoodsPage(rule, pullCount, config);
        List<CpsGoodsSquareGoodsRespVO> rawList = page == null || page.getList() == null
                ? Collections.emptyList() : page.getList();
        int effectivePageSize = page != null && page.getPageSize() != null && page.getPageSize() > 0
                ? page.getPageSize() : pageSize;
        List<CpsGoodsSquareGoodsRespVO> processed = applyRankingLocalFiltersAndSort(
                rawList, reqVO, localFilterKeys, !nativeSorted);
        if (!localFilterKeys.isEmpty() && processed.size() > effectivePageSize) {
            processed = processed.subList(0, effectivePageSize);
        }
        long total = resolveDataokeRankingTotal(page, rawList, processed, localFilterKeys);
        String nextPageId = rawList.isEmpty() || page == null ? null : page.getNextPageId();
        String sourceDetail = localFilterKeys.isEmpty()
                ? "大淘客官方榜单接口实时拉取"
                : "大淘客官方榜单接口实时拉取（已应用当前页二次过滤：" + String.join("、", localFilterKeys) + "）";
        return CpsGoodsSquareSearchRespVO.builder()
                .list(processed)
                .total(total)
                .nextPageId(nextPageId)
                .pageNo(pageNo)
                .pageSize(effectivePageSize)
                .requestedVendorCode(requestedVendor)
                .actualVendorCode(effectiveVendor)
                .routeMode(routeMode)
                .fallbackUsed(false)
                .sourceType("VENDOR_RANKING")
                .sourceLabel("淘宝 · 大淘客" + vendorGoodsTitle(rule.getVendorThemeSource()))
                .sourceDetail(sourceDetail)
                .pageLocalAppliedFilters(localFilterKeys.isEmpty() ? null : localFilterKeys)
                .emptyReasonCode(processed.isEmpty() ? "NO_MATCH" : null)
                .build();
    }

    private boolean isDataokePageNumberUrl(String goodsListUrl) {
        return goodsListUrl != null && (goodsListUrl.contains("get-feature-goods")
                || goodsListUrl.contains("scene-pallet")
                || goodsListUrl.contains("radar")
                || goodsListUrl.contains("group-goods"));
    }

    private long resolveDataokeRankingTotal(CpsThirdPartyPage<CpsGoodsSquareGoodsRespVO> page,
                                            List<CpsGoodsSquareGoodsRespVO> rawList,
                                            List<CpsGoodsSquareGoodsRespVO> processed,
                                            List<String> localFilterKeys) {
        if (rawList.isEmpty()) {
            return 0L;
        }
        if (page != null && page.getTotal() != null) {
            if (page.getTotal() >= 0) {
                return page.getTotal();
            }
            return -1L;
        }
        return processed.isEmpty() && localFilterKeys.isEmpty() ? 0L : -1L;
    }

    private boolean applyDataokeRankingSortParam(String sourceCode, Integer sortType, Map<String, Object> params) {
        if (!StringUtils.hasText(sourceCode)) {
            return false;
        }
        if (sourceCode.startsWith("SCENE_PALLET")) {
            int mapped = sortType == null ? 4 : switch (sortType) {
                case 1 -> 6;  // 月销量
                case 2 -> 9;  // 券后价升序
                case 3 -> 10; // 券后价降序
                case 4 -> 5;  // 佣金比例
                case 5 -> 8;  // 领券量
                case 6 -> 1;  // 最新上架
                default -> 4; // 综合排序
            };
            params.put("sortType", mapped);
            return true;
        }
        if ("FRIENDS_CIRCLE".equals(sourceCode)) {
            int mapped = sortType == null ? 0 : switch (sortType) {
                case 1 -> 2; // 销量从高到低
                case 2 -> 6; // 券后价从低到高
                case 3 -> 5; // 券后价从高到低
                case 4 -> 4; // 佣金比例从高到低
                case 5 -> 3; // 领券量从高到低
                case 6 -> 1; // 商品上架时间从高到低
                default -> 0; // 综合排序
            };
            params.put("sort", mapped);
            return true;
        }
        return false;
    }

    private void applyDataokeRankingCategoryParam(String sourceCode, String categoryId, Map<String, Object> params) {
        if (!StringUtils.hasText(categoryId) || !StringUtils.hasText(sourceCode)) {
            return;
        }
        String trimmed = categoryId.trim();
        if ("0".equals(trimmed) || !trimmed.matches("^\\d+$")) {
            return;
        }
        int cid = Integer.parseInt(trimmed);
        if (cid <= 0) {
            return;
        }
        if (isRankingSource(sourceCode)) {
            // 大淘客各大榜单官方文档：cid 仅对 1-实时榜、2-全天榜有效
            int rankType = resolveRankingType(sourceCode);
            if (rankType == 1 || rankType == 2) {
                params.put("cid", cid);
            }
            return;
        }
        switch (sourceCode) {
            case "FRIENDS_CIRCLE", "HIGH_COMMISSION" ->
                    params.put("cid", cid);
            case "DAILY_EXPLOSIVE", "HISTORY_LOW_PRICE", "SUPER_DISCOUNT" ->
                    params.put("cids", trimmed);
            default -> {
                // Other Dataoke ranking endpoints (e.g. NINE_NINE uses nineCid, SCENE_PALLET uses id) do not accept standard category cid
            }
        }
    }

    private List<String> collectRankingLocalFilterKeys(CpsGoodsSquareInitialFeedReqVO req) {
        List<String> keys = new ArrayList<>();
        if (Integer.valueOf(1).equals(req.getHasCoupon())) keys.add("hasCoupon");
        if (req.getPriceLowerLimit() != null) keys.add("priceLowerLimit");
        if (req.getPriceUpperLimit() != null) keys.add("priceUpperLimit");
        if (req.getMinCommissionRate() != null) keys.add("minCommissionRate");
        if (req.getMinCommissionAmount() != null) keys.add("minCommissionAmount");
        if (req.getMinMonthSales() != null) keys.add("minMonthSales");
        if (req.getCouponAmountMin() != null) keys.add("couponAmountMin");
        if (req.getCouponPriceUpperLimit() != null) keys.add("couponPriceUpperLimit");
        return keys;
    }

    private List<CpsGoodsSquareGoodsRespVO> applyRankingLocalFiltersAndSort(
            List<CpsGoodsSquareGoodsRespVO> list,
            CpsGoodsSquareInitialFeedReqVO req,
            List<String> localFilterKeys,
            boolean applyLocalSort) {
        if (list.isEmpty()) {
            return list;
        }
        java.util.stream.Stream<CpsGoodsSquareGoodsRespVO> stream = list.stream();
        if (!localFilterKeys.isEmpty()) {
            stream = stream.filter(item -> {
                if (Integer.valueOf(1).equals(req.getHasCoupon())) {
                    if (item.getCouponPrice() == null || item.getCouponPrice().compareTo(BigDecimal.ZERO) <= 0) {
                        return false;
                    }
                }
                if (req.getPriceLowerLimit() != null) {
                    if (item.getActualPrice() == null || item.getActualPrice().compareTo(req.getPriceLowerLimit()) < 0) {
                        return false;
                    }
                }
                if (req.getPriceUpperLimit() != null) {
                    if (item.getActualPrice() == null || item.getActualPrice().compareTo(req.getPriceUpperLimit()) > 0) {
                        return false;
                    }
                }
                if (req.getMinCommissionRate() != null) {
                    if (item.getCommissionRate() == null || item.getCommissionRate().compareTo(req.getMinCommissionRate()) < 0) {
                        return false;
                    }
                }
                if (req.getMinCommissionAmount() != null) {
                    if (item.getCommissionAmount() == null || item.getCommissionAmount().compareTo(req.getMinCommissionAmount()) < 0) {
                        return false;
                    }
                }
                if (req.getMinMonthSales() != null) {
                    if (item.getMonthSales() == null || item.getMonthSales() < req.getMinMonthSales()) {
                        return false;
                    }
                }
                if (req.getCouponAmountMin() != null) {
                    if (item.getCouponPrice() == null || item.getCouponPrice().compareTo(req.getCouponAmountMin()) < 0) {
                        return false;
                    }
                }
                if (req.getCouponPriceUpperLimit() != null) {
                    if (item.getCouponPrice() == null || item.getCouponPrice().compareTo(req.getCouponPriceUpperLimit()) > 0) {
                        return false;
                    }
                }
                return true;
            });
        }
        Integer sortType = req.getSortType();
        if (applyLocalSort && sortType != null && sortType > 0) {
            stream = switch (sortType) {
                case 1 -> stream.sorted(Comparator.comparing(CpsGoodsSquareGoodsRespVO::getMonthSales,
                        Comparator.nullsLast(Comparator.reverseOrder())));
                case 2 -> stream.sorted(Comparator.comparing(CpsGoodsSquareGoodsRespVO::getActualPrice,
                        Comparator.nullsLast(Comparator.naturalOrder())));
                case 3 -> stream.sorted(Comparator.comparing(CpsGoodsSquareGoodsRespVO::getActualPrice,
                        Comparator.nullsLast(Comparator.reverseOrder())));
                case 4 -> stream.sorted(Comparator.comparing(CpsGoodsSquareGoodsRespVO::getCommissionRate,
                        Comparator.nullsLast(Comparator.reverseOrder())));
                case 5 -> stream.sorted(Comparator.comparing(CpsGoodsSquareGoodsRespVO::getCouponPrice,
                        Comparator.nullsLast(Comparator.reverseOrder())));
                default -> stream;
            };
        }
        return stream.toList();
    }

    private FilterAuditResult auditRequestedFilters(
            CpsGoodsSquareSearchReqVO req, CpsVendorSearchCapabilityProfile capability) {
        Set<String> supported = capability != null && capability.getSupportedFilterKeys() != null
                ? new LinkedHashSet<>(capability.getSupportedFilterKeys()) : Collections.emptySet();
        Set<String> pageLocal = capability != null && capability.getPageLocalFilterKeys() != null
                ? new LinkedHashSet<>(capability.getPageLocalFilterKeys()) : Collections.emptySet();
        List<String> requested = collectRequestedFilterKeys(req);
        List<String> applied = new ArrayList<>();
        List<String> localApplied = new ArrayList<>();
        List<String> ignored = new ArrayList<>();
        for (String key : requested) {
            if (supported.contains(key)) {
                applied.add(key);
            } else if (pageLocal.contains(key)) {
                localApplied.add(key);
            } else {
                ignored.add(key);
            }
        }
        return new FilterAuditResult(applied, localApplied, ignored);
    }

    private List<String> collectRequestedFilterKeys(CpsGoodsSquareSearchReqVO req) {
        List<String> keys = new ArrayList<>();
        if (req.getPriceLowerLimit() != null) keys.add("priceLowerLimit");
        if (req.getPriceUpperLimit() != null) keys.add("priceUpperLimit");
        if (Integer.valueOf(1).equals(req.getHasCoupon())) keys.add("hasCoupon");
        if (StringUtils.hasText(req.getCategoryId()) && !"0".equals(req.getCategoryId().trim())) keys.add("categoryId");
        if (req.getMinCommissionRate() != null) keys.add("minCommissionRate");
        if (req.getMinCommissionAmount() != null) keys.add("minCommissionAmount");
        if (req.getMinMonthSales() != null) keys.add("minMonthSales");
        if (req.getCouponAmountMin() != null) keys.add("couponAmountMin");
        if (req.getCouponPriceUpperLimit() != null) keys.add("couponPriceUpperLimit");
        if (req.getHotRankMin() != null) keys.add("hotRankMin");
        if (req.getCouponExpireDays() != null) keys.add("couponExpireDays");
        if (StringUtils.hasText(req.getShopType())) keys.add("shopType");
        if (StringUtils.hasText(req.getGoodsPerformance())) keys.add("goodsPerformance");
        if (Boolean.TRUE.equals(req.getTmallOnly())) keys.add("tmallOnly");
        if (Boolean.TRUE.equals(req.getBrandOnly())) keys.add("brandOnly");
        if (Boolean.TRUE.equals(req.getHaitaoOnly())) keys.add("haitaoOnly");
        if (Boolean.TRUE.equals(req.getGoldSellerOnly())) keys.add("goldSellerOnly");
        if (Boolean.TRUE.equals(req.getTchaoshiOnly())) keys.add("tchaoshiOnly");
        if (Boolean.TRUE.equals(req.getJuhuasuanOnly())) keys.add("juhuasuanOnly");
        if (Boolean.TRUE.equals(req.getTaoqianggouOnly())) keys.add("taoqianggouOnly");
        if (Boolean.TRUE.equals(req.getInspectedGoodsOnly())) keys.add("inspectedGoodsOnly");
        if (Boolean.TRUE.equals(req.getFreeshipRemoteDistrict())) keys.add("freeshipRemoteDistrict");
        if (Boolean.TRUE.equals(req.getCommercialOnly())) keys.add("commercialOnly");
        if (Boolean.TRUE.equals(req.getPreSaleOnly())) keys.add("preSaleOnly");
        return keys;
    }

    private List<CpsGoodsItem> applyPageLocalFilters(
            List<CpsGoodsItem> list, CpsGoodsSquareSearchReqVO req, List<String> pageLocalKeys) {
        if (list.isEmpty() || pageLocalKeys == null || pageLocalKeys.isEmpty()) {
            return list;
        }
        return list.stream().filter(item -> {
            if (pageLocalKeys.contains("minCommissionAmount") && req.getMinCommissionAmount() != null) {
                if (item.getCommissionAmount() == null
                        || item.getCommissionAmount().compareTo(req.getMinCommissionAmount()) < 0) {
                    return false;
                }
            }
            if (pageLocalKeys.contains("minCommissionRate") && req.getMinCommissionRate() != null) {
                if (item.getCommissionRate() == null
                        || item.getCommissionRate().compareTo(req.getMinCommissionRate()) < 0) {
                    return false;
                }
            }
            if (pageLocalKeys.contains("priceLowerLimit") && req.getPriceLowerLimit() != null) {
                if (item.getActualPrice() == null
                        || item.getActualPrice().compareTo(req.getPriceLowerLimit()) < 0) {
                    return false;
                }
            }
            if (pageLocalKeys.contains("priceUpperLimit") && req.getPriceUpperLimit() != null) {
                if (item.getActualPrice() == null
                        || item.getActualPrice().compareTo(req.getPriceUpperLimit()) > 0) {
                    return false;
                }
            }
            return true;
        }).toList();
    }

    private CpsVendorSearchCapabilityProfile resolveCapabilityProfile(
            String platformCode, String vendorCode, CpsApiVendorClient vendorClient) {
        if (vendorClient != null) {
            return vendorClient.getSearchCapabilityProfile();
        }
        return CpsVendorSearchCapabilityProfile.basic();
    }

    private List<CpsGoodsSelectionOption> buildInitialFeedStrategiesMeta(
            String platformCode, String vendorCode, CpsVendorSearchCapabilityProfile capability) {
        List<CpsGoodsSelectionOption> list = new ArrayList<>();
        list.add(CpsGoodsSelectionOption.builder()
                .value("AUTO")
                .label("精选推荐")
                .tag("默认")
                .description("按平台配置、选品主题与供应商精选自动选择")
                .build());
        list.add(CpsGoodsSelectionOption.builder()
                .value("SELECTION_THEME")
                .label("选品库主题")
                .description("展示已发布到商品广场的运营选品主题")
                .build());
        if (capability.isSupportsVendorRanking() || capability.isSupportsNativeInitialFeed()) {
            list.add(CpsGoodsSelectionOption.builder()
                    .value("VENDOR_FEED")
                    .label(capability.isSupportsVendorRanking() ? "官方/供应商榜单" : "供应商精选频道")
                    .description("拉取 " + presets().vendorDisplayName(vendorCode) + " 实时精选货源")
                    .build());
        }
        return list;
    }

    private List<CpsGoodsSelectionOption> buildFilterOptionLabels(List<String> supported, List<String> pageLocal) {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put("hasCoupon", "只看有券");
        labels.put("priceLowerLimit", "价格区间");
        labels.put("minCommissionRate", "最低佣金率");
        labels.put("minCommissionAmount", "最低预估佣金");
        labels.put("minMonthSales", "最低月销");
        labels.put("tmallOnly", "仅天猫");
        labels.put("brandOnly", "品牌优选");
        labels.put("haitaoOnly", "海淘");
        labels.put("goldSellerOnly", "金牌卖家");
        labels.put("tchaoshiOnly", "天猫超市");
        labels.put("juhuasuanOnly", "聚划算");
        labels.put("taoqianggouOnly", "淘抢购");
        labels.put("inspectedGoodsOnly", "验货");
        labels.put("freeshipRemoteDistrict", "偏远包邮");
        List<CpsGoodsSelectionOption> options = new ArrayList<>();
        Set<String> added = new LinkedHashSet<>();
        if (supported != null) {
            for (String key : supported) {
                if (labels.containsKey(key) && added.add(key)) {
                    options.add(CpsGoodsSelectionOption.of(key, labels.get(key)));
                }
            }
        }
        if (pageLocal != null) {
            for (String key : pageLocal) {
                if (labels.containsKey(key) && added.add(key)) {
                    options.add(CpsGoodsSelectionOption.builder()
                            .value(key)
                            .label(labels.get(key))
                            .tag("当前页过滤")
                            .build());
                }
            }
        }
        return options;
    }

    private String resolveCategorySeedKeyword(
            String platformCode,
            String vendorCode,
            String categoryId,
            String subCategoryId,
            String categoryName) {
        if (StringUtils.hasText(categoryName) && !"全部".equals(categoryName.trim())) {
            return categoryName.trim();
        }
        String trimmedSub = StringUtils.hasText(subCategoryId) ? subCategoryId.trim() : null;
        if (StringUtils.hasText(trimmedSub) && !"0".equals(trimmedSub)) {
            if (!trimmedSub.matches("^\\d+$") && !"全部".equals(trimmedSub)) {
                return trimmedSub;
            }
            String cachedSubLabel = findCachedCategoryLabel(platformCode, vendorCode, trimmedSub);
            if (StringUtils.hasText(cachedSubLabel)) {
                return cachedSubLabel;
            }
        }
        if (!StringUtils.hasText(categoryId) || "0".equals(categoryId.trim())) {
            return null;
        }
        String trimmed = categoryId.trim();
        String cachedLabel = findCachedCategoryLabel(platformCode, vendorCode, trimmed);
        if (StringUtils.hasText(cachedLabel)) {
            return cachedLabel;
        }
        String presetLabel = findCategoryLabelInList(presets().resolveCategories(platformCode, vendorCode).items(), trimmed);
        if (StringUtils.hasText(presetLabel)) {
            return presetLabel;
        }
        return trimmed.matches("^\\d+$") ? null : trimmed;
    }

    private String findCachedCategoryLabel(String platformCode, String vendorCode, String targetId) {
        if (categoryMetaCacheService == null || !StringUtils.hasText(targetId)) {
            return null;
        }
        List<CpsGoodsSelectionOption> cached = categoryMetaCacheService.getCachedIfPresent(platformCode, vendorCode);
        return findCategoryLabelInList(cached, targetId);
    }

    private String findCategoryLabelInList(List<CpsGoodsSelectionOption> list, String targetId) {
        if (isEmpty(list) || !StringUtils.hasText(targetId)) {
            return null;
        }
        for (CpsGoodsSelectionOption opt : list) {
            if (opt == null) {
                continue;
            }
            if (targetId.equals(opt.getValue()) && StringUtils.hasText(opt.getLabel()) && !"全部".equals(opt.getLabel())) {
                return opt.getLabel().trim();
            }
            String childLabel = findCategoryLabelInList(opt.getChildren(), targetId);
            if (StringUtils.hasText(childLabel)) {
                return childLabel;
            }
        }
        return null;
    }

    private String resolveSearchSourceType(CpsGoodsSquareSearchReqVO reqVO) {
        if (SEARCH_MODE_IMAGE.equals(reqVO.getSearchMode())) {
            return "IMAGE_SEARCH";
        }
        if (SEARCH_MODE_SUPER.equals(reqVO.getSearchMode())) {
            return "SUPER_SEARCH";
        }
        return "ACTIVE_SEARCH";
    }

    private String buildSearchSourceLabel(
            String platformCode, String actualVendor, CpsGoodsSquareSearchReqVO reqVO, String routeMode) {
        String pName = presets().platformDisplayName(platformCode);
        String vName = presets().vendorDisplayName(actualVendor);
        if (SEARCH_MODE_IMAGE.equals(reqVO.getSearchMode())) {
            return pName + "以图搜商品 · " + vName;
        }
        if (SEARCH_MODE_SUPER.equals(reqVO.getSearchMode())) {
            return pName + "超级搜索 · " + vName;
        }
        return pName + "搜索 · " + vName + ("AUTO".equalsIgnoreCase(routeMode) ? "（自动路由）" : "（指定供应商）");
    }

    private String buildSearchSourceDetail(CpsGoodsSquareSearchReqVO reqVO, List<String> pageLocalFilters) {
        if (pageLocalFilters != null && !pageLocalFilters.isEmpty()) {
            return "已应用当前页二次过滤：" + String.join("、", pageLocalFilters);
        }
        if (SEARCH_MODE_SUPER.equals(reqVO.getSearchMode())) {
            return "已启用大淘客超级搜索（大淘客库 + 淘宝联盟全网广度召回）";
        }
        return null;
    }

    private String classifyEmptyReason(String fallbackReason, String platformCode, String actualVendor) {
        if (StringUtils.hasText(fallbackReason)) {
            String upper = fallbackReason.toUpperCase(Locale.ROOT);
            if (upper.contains("NOT_CONFIGURED") || upper.contains("UNAVAILABLE") || upper.contains("NO_VENDOR")) {
                return "VENDOR_NOT_CONFIGURED";
            }
            if (upper.contains("PERMISSION") || upper.contains("AUTH") || upper.contains("403") || upper.contains("权限")) {
                return "PERMISSION_DENIED";
            }
            if (upper.contains("TIMEOUT") || upper.contains("ERROR") || upper.contains("FAIL") || upper.contains("REJECT")
                    || upper.contains("WHITELIST") || upper.contains("白名单") || upper.contains("拦截")
                    || upper.contains("ADZONE") || upper.contains("推广位")) {
                return "UPSTREAM_ERROR";
            }
        }
        CpsVendorConfig cfg = platformClientFactory.getVendorConfig(actualVendor, platformCode);
        if (cfg == null) {
            return "VENDOR_NOT_CONFIGURED";
        }
        return "NO_MATCH";
    }

    private String classifyExceptionReason(Exception e) {
        String msg = e.getMessage() == null ? "" : e.getMessage().toLowerCase(Locale.ROOT);
        if (msg.contains("disable") || msg.contains("not_exists") || msg.contains("config")) {
            return "VENDOR_NOT_CONFIGURED";
        }
        if (msg.contains("permission") || msg.contains("auth") || msg.contains("权限")) {
            return "PERMISSION_DENIED";
        }
        return "UPSTREAM_ERROR";
    }

    private void recordSearchHistorySafe(CpsGoodsSquareSearchReqVO reqVO, String actualVendorCode, int resultCount) {
        try {
            if (searchHistoryService != null) {
                searchHistoryService.recordSearch(reqVO, actualVendorCode, resultCount);
            }
            if (aiRecommendService != null) {
                aiRecommendService.evictUserCache(reqVO.getPlatformCode());
            }
        } catch (Exception ignored) {
            // Never impact main search flow
        }
    }

    private CpsGoodsSquareSearchRespVO buildEmptyFeedResult(
            String platformCode, String requestedVendor, String actualVendor,
            int pageNo, int pageSize, String sourceType, String sourceLabel,
            String sourceDetail, String emptyReasonCode) {
        return CpsGoodsSquareSearchRespVO.builder()
                .list(Collections.emptyList())
                .total(0L)
                .pageNo(pageNo)
                .pageSize(pageSize)
                .requestedVendorCode(requestedVendor)
                .actualVendorCode(actualVendor)
                .routeMode(StringUtils.hasText(requestedVendor) ? "STRICT" : "AUTO")
                .fallbackUsed(false)
                .sourceType(sourceType)
                .sourceLabel(sourceLabel)
                .sourceDetail(sourceDetail)
                .emptyReasonCode(emptyReasonCode)
                .build();
    }

    private CpsGoodsSquareSearchRespVO emptySearchResult(int pageNo, int pageSize) {
        return CpsGoodsSquareSearchRespVO.builder()
                .list(Collections.emptyList())
                .total(0L)
                .pageNo(pageNo)
                .pageSize(pageSize)
                .emptyReasonCode("NO_MATCH")
                .build();
    }

    private CpsGoodsSquareGoodsRespVO toSelectionThemeGoodsResp(CpsSelectionThemeItemDO item,
                                                                CpsSelectionThemeDO theme) {
        CpsGoodsSquareGoodsRespVO respVO = BeanUtils.toBean(item, CpsGoodsSquareGoodsRespVO.class);
        if (!StringUtils.hasText(respVO.getVendorCode())) {
            respVO.setVendorCode(theme.getVendorCode());
        }
        respVO.setSource("selection-theme:" + theme.getThemeCode());
        return respVO;
    }

    private List<CpsGoodsSquareGoodsRespVO> toGoodsRespList(List<CpsGoodsItem> list, String vendorCode) {
        List<CpsGoodsSquareGoodsRespVO> result = BeanUtils.toBean(list, CpsGoodsSquareGoodsRespVO.class);
        result.forEach(item -> {
            if (!StringUtils.hasText(item.getVendorCode())) {
                item.setVendorCode(vendorCode);
            }
        });
        return result;
    }

    private CpsSelectionRule buildVendorGoodsRule(String sourceCode, String vendorCode, String platformCode) {
        String normalizedSourceCode = StringUtils.hasText(sourceCode) ? sourceCode.trim().toUpperCase(Locale.ROOT) : "DAILY_EXPLOSIVE";
        CpsSelectionRule rule = new CpsSelectionRule();
        rule.setPlatforms(List.of(platformCode));
        rule.setVendorCode(vendorCode);
        rule.setVendorThemeSource(normalizedSourceCode);
        rule.setExternalThemeName(vendorGoodsTitle(normalizedSourceCode));
        rule.setGoodsListParams(new LinkedHashMap<>(vendorGoodsParams(normalizedSourceCode)));
        rule.setGoodsListUrl(vendorGoodsUrl(normalizedSourceCode));
        return rule;
    }

    private String vendorGoodsUrl(String sourceCode) {
        if (isRankingSource(sourceCode)) {
            return "/api/goods/get-ranking-list";
        }
        if (isScenePalletSource(sourceCode)) {
            return "/open-api/goods/scene-pallet";
        }
        return switch (sourceCode) {
            case "FRIENDS_CIRCLE" -> "/api/goods/friends-circle-list";
            case "HIGH_COMMISSION" -> "/api/goods/singlePage/list-height-commission";
            case "HISTORY_LOW_PRICE" -> "/api/goods/get-history-low-price-list";
            case "SUPER_DISCOUNT" -> "/api/goods/super-discount-goods";
            case "TIP_OFF" -> "/api/dels/spider/list-tip-off";
            case "NINE_NINE" -> "/api/goods/nine/op-goods-list";
            case "EXPLOSIVE_RADAR" -> "/open-api/goods/radar";
            case "FEATURE_GOODS" -> "/open-api/goods/get-feature-goods";
            default -> "/api/goods/explosive-goods-list";
        };
    }

    private Map<String, Object> vendorGoodsParams(String sourceCode) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("version", "v1.0.0");
        if (isRankingSource(sourceCode)) {
            params.put("version", "v1.3.1");
            params.put("rankType", resolveRankingType(sourceCode));
            return params;
        }
        if (isScenePalletSource(sourceCode)) {
            params.put("version", "v1.0.0");
            params.put("id", resolveScenePalletId(sourceCode));
            params.put("sortType", 4);
            return params;
        }
        switch (sourceCode) {
            case "FRIENDS_CIRCLE" -> {
                params.put("version", "v1.3.0");
                params.put("sort", 0);
            }
            case "HISTORY_LOW_PRICE", "SUPER_DISCOUNT" -> params.put("sort", 0);
            case "HIGH_COMMISSION" -> params.put("sort", 3);
            case "TIP_OFF" -> params.put("platform", 0);
            case "NINE_NINE" -> {
                params.put("version", "v3.0.0");
                params.put("nineCid", -1);
            }
            case "FEATURE_GOODS" -> params.put("pallet_type", 1);
            default -> {
                // 每日爆品推荐等接口不再硬编码 PriceCid，返回全价格区间商品
            }
        }
        return params;
    }

    private String vendorGoodsTitle(String sourceCode) {
        if (isRankingSource(sourceCode)) {
            return switch (resolveRankingType(sourceCode)) {
                case 1, 8 -> "实时榜";
                case 2 -> "全天榜";
                case 3 -> "热推榜";
                case 7 -> "综合热搜榜";
                case 9 -> "必推榜";
                case 11 -> "昨日热销榜";
                case 12 -> "7日热销榜";
                case 13 -> "30日热销榜";
                case 14 -> "去年同期热销榜";
                case 15 -> "低价高佣榜";
                default -> "商品热销榜";
            };
        }
        if (isScenePalletSource(sourceCode)) {
            return "爆品商品列表";
        }
        return switch (sourceCode) {
            case "FRIENDS_CIRCLE" -> "朋友圈素材库";
            case "TIP_OFF" -> "线报中心";
            case "NINE_NINE" -> "9.9包邮专区";
            case "EXPLOSIVE_RADAR" -> "爆品雷达";
            case "FEATURE_GOODS" -> "品牌优选";
            default -> "爆品清单";
        };
    }

    private boolean isRankingSource(String sourceCode) {
        if (!StringUtils.hasText(sourceCode)) {
            return false;
        }
        return "RANKING".equals(sourceCode)
                || "HOT_SALE_RANK".equals(sourceCode)
                || "INDUSTRY_TREND_RANK".equals(sourceCode)
                || "ALL_DAY_RANK".equals(sourceCode)
                || sourceCode.startsWith("RANKING:");
    }

    private int resolveRankingType(String sourceCode) {
        if ("INDUSTRY_TREND_RANK".equals(sourceCode) || "ALL_DAY_RANK".equals(sourceCode)) {
            return 2;
        }
        if (sourceCode != null && sourceCode.startsWith("RANKING:")) {
            String raw = sourceCode.substring("RANKING:".length()).trim();
            if (raw.matches("^\\d+$")) {
                int parsed = Integer.parseInt(raw);
                if (parsed > 0) {
                    return parsed;
                }
            }
        }
        return 1;
    }

    private boolean isScenePalletSource(String sourceCode) {
        return StringUtils.hasText(sourceCode)
                && ("SCENE_PALLET".equals(sourceCode) || sourceCode.startsWith("SCENE_PALLET:"));
    }

    private long resolveScenePalletId(String sourceCode) {
        if (sourceCode != null && sourceCode.startsWith("SCENE_PALLET:")) {
            String raw = sourceCode.substring("SCENE_PALLET:".length()).trim();
            if (raw.matches("^\\d+$")) {
                long parsed = Long.parseLong(raw);
                if (parsed > 0) {
                    return parsed;
                }
            }
        }
        return DEFAULT_SCENE_PALLET_ID;
    }

    private List<CpsGoodsSelectionOption> enrichDataokeScenePalletActivities(
            List<CpsGoodsSelectionOption> activities, CpsVendorConfig vendorConfig) {
        List<CpsGoodsSelectionOption> dynamicPallets = loadDataokeScenePalletOptionsCached(vendorConfig);
        if (isEmpty(dynamicPallets)) {
            return activities;
        }
        List<CpsGoodsSelectionOption> enriched = new ArrayList<>(activities.size());
        for (CpsGoodsSelectionOption opt : activities) {
            if ("SCENE_PALLET".equals(opt.getValue())) {
                enriched.add(CpsGoodsSelectionOption.builder()
                        .value(opt.getValue())
                        .label(opt.getLabel())
                        .tag(opt.getTag())
                        .imageUrl(opt.getImageUrl())
                        .description(opt.getDescription())
                        .parentId(opt.getParentId())
                        .level(opt.getLevel())
                        .queryType(opt.getQueryType())
                        .groupName(opt.getGroupName())
                        .children(dynamicPallets)
                        .build());
            } else {
                enriched.add(opt);
            }
        }
        return enriched;
    }

    private List<CpsGoodsSelectionOption> loadDataokeScenePalletOptionsCached(CpsVendorConfig vendorConfig) {
        if (dtkSelectionLibraryClient == null || vendorConfig == null) {
            return Collections.emptyList();
        }
        String cacheKey = StringUtils.hasText(vendorConfig.getAppKey()) ? vendorConfig.getAppKey().trim() : "default";
        long now = System.currentTimeMillis();
        CachedScenePallets cached = scenePalletOptionsCache.get(cacheKey);
        if (cached != null && cached.expiresAt() > now) {
            return cached.items();
        }
        try {
            List<CpsGoodsSelectionOption> fetched = dtkSelectionLibraryClient.fetchScenePalletOptions(vendorConfig);
            if (!isEmpty(fetched)) {
                List<CpsGoodsSelectionOption> immutable = List.copyOf(fetched);
                scenePalletOptionsCache.put(cacheKey, new CachedScenePallets(immutable, now + SCENE_PALLET_CACHE_TTL_MS));
                return immutable;
            }
        } catch (Exception e) {
            log.debug("[goods-square] 拉取大淘客爆品清单失败，使用默认爆品场景兜底: err={}", e.getMessage());
        }
        return Collections.emptyList();
    }

    private record CachedScenePallets(List<CpsGoodsSelectionOption> items, long expiresAt) {
    }

    private String haodankuChannelTitle(String channelCode) {
        if (!StringUtils.hasText(channelCode)) {
            return "精选推荐";
        }
        return switch (channelCode.trim().toLowerCase(Locale.ROOT)) {
            case "hot", "today_new" -> "今日上新";
            case "nine_nine" -> "9.9包邮";
            case "brand" -> "品牌单";
            case "tmall" -> "天猫精选";
            case "flash" -> "淘抢购";
            case "juhuasuan" -> "聚划算";
            case "presale" -> "预告单";
            case "tchaoshi" -> "天猫超市";
            case "haitao" -> "天猫国际";
            default -> channelCode;
        };
    }

    private String resolveVendorCode(String platformCode, String vendorCode) {
        if (StringUtils.hasText(vendorCode)) {
            return vendorCode.trim();
        }
        String activeVendorCode = platformClientFactory.resolveActiveVendorCode(platformCode);
        return StringUtils.hasText(activeVendorCode) ? activeVendorCode : DEFAULT_VENDOR_CODE;
    }

    private boolean hasVendorMeta(CpsGoodsSelectionMeta meta) {
        return meta != null
                && ((!isEmpty(meta.getActivities()))
                || (!isEmpty(meta.getHotKeywords()))
                || (!isEmpty(meta.getCategories())));
    }

    private boolean isEmpty(List<?> list) {
        return list == null || list.isEmpty();
    }

    private List<CpsGoodsSelectionOption> callSearchAssist(
            String platformCode,
            String vendorCode,
            java.util.function.BiFunction<CpsSearchAssistVendorClient, CpsVendorConfig, List<CpsGoodsSelectionOption>> callback) {
        String effectivePlatformCode = StringUtils.hasText(platformCode) ? platformCode : PLATFORM_TAOBAO;
        String effectiveVendorCode = resolveVendorCode(effectivePlatformCode, vendorCode);
        try {
            CpsApiVendorClient vendorClient = platformClientFactory.getVendorClient(effectiveVendorCode, effectivePlatformCode);
            if (vendorClient instanceof CpsSearchAssistVendorClient searchAssistVendorClient) {
                CpsVendorConfig config = platformClientFactory.getVendorConfig(effectiveVendorCode, effectivePlatformCode);
                if (config == null) {
                    return Collections.emptyList();
                }
                List<CpsGoodsSelectionOption> result = callback.apply(searchAssistVendorClient, config);
                return result == null ? Collections.emptyList() : result;
            }
        } catch (Exception ignored) {
            // Fallback below keeps the page usable when the vendor API is unavailable.
        }
        return Collections.emptyList();
    }

    private List<CpsGoodsSelectionOption> buildDefaultSortOptions() {
        return List.of(
                CpsGoodsSelectionOption.of("0", "综合"),
                CpsGoodsSelectionOption.of("1", "月销量"),
                CpsGoodsSelectionOption.of("2", "券后价升序"),
                CpsGoodsSelectionOption.of("3", "券后价降序"),
                CpsGoodsSelectionOption.of("4", "佣金比例"));
    }

    private List<CpsGoodsSelectionOption> loadVendorCategoriesCached(
            String platformCode,
            String vendorCode,
            java.util.function.Supplier<List<CpsGoodsSelectionOption>> loader) {
        if (categoryMetaCacheService != null) {
            return categoryMetaCacheService.getOrLoad(platformCode, vendorCode, loader);
        }
        try {
            return safeList(loader.get());
        } catch (Exception e) {
            log.warn("[goods-square] 上游分类加载失败，将回退默认配置: platform={}, vendor={}, err={}",
                    platformCode, vendorCode, e.getMessage());
            return Collections.emptyList();
        }
    }

    private <T> List<T> safeList(List<T> list) {
        return list == null ? Collections.emptyList() : list;
    }

    private List<CpsGoodsSquareMetaItemRespVO> toMetaItemRespList(List<CpsGoodsSelectionOption> list) {
        if (list == null || list.isEmpty()) {
            return Collections.emptyList();
        }
        List<CpsGoodsSquareMetaItemRespVO> result = new ArrayList<>(list.size());
        for (CpsGoodsSelectionOption item : list) {
            if (item != null) {
                result.add(toMetaItemResp(item));
            }
        }
        return result;
    }

    private CpsGoodsSquareMetaItemRespVO toMetaItemResp(CpsGoodsSelectionOption item) {
        List<CpsGoodsSquareMetaItemRespVO> children = isEmpty(item.getChildren())
                ? null : toMetaItemRespList(item.getChildren());
        return CpsGoodsSquareMetaItemRespVO.builder()
                .value(item.getValue())
                .label(item.getLabel())
                .tag(item.getTag())
                .imageUrl(item.getImageUrl())
                .description(item.getDescription())
                .parentId(item.getParentId())
                .level(item.getLevel())
                .queryType(item.getQueryType())
                .groupName(item.getGroupName())
                .children(children)
                .build();
    }

    private String buildPromotionContent(CpsGoodsSquareLinkReqVO reqVO, CpsPromotionLinkResult linkResult) {
        StringBuilder builder = new StringBuilder();
        if (StringUtils.hasText(reqVO.getTitle())) {
            builder.append(reqVO.getTitle()).append('\n');
        }
        if (StringUtils.hasText(linkResult.getCouponInfo())) {
            builder.append(linkResult.getCouponInfo()).append('\n');
        }
        String url = firstText(linkResult.getShortUrl(), linkResult.getMobileUrl(), linkResult.getLongUrl());
        if (StringUtils.hasText(url)) {
            builder.append(url).append('\n');
        }
        if (StringUtils.hasText(linkResult.getTpwd())) {
            builder.append(linkResult.getTpwd());
        }
        return builder.toString().trim();
    }

    private CpsGoodsSquarePlatformPresetRegistry presets() {
        return presetRegistry != null ? presetRegistry : FALLBACK_PRESETS;
    }

    private String trimOrNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String firstText(String... values) {
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value;
            }
        }
        return null;
    }

    private String normalizeImageBase64(String imageBase64) {
        if (!StringUtils.hasText(imageBase64)) {
            return null;
        }
        int commaIndex = imageBase64.indexOf(',');
        return commaIndex >= 0 ? imageBase64.substring(commaIndex + 1) : imageBase64;
    }

    private record FilterAuditResult(List<String> applied, List<String> pageLocal, List<String> ignored) {}

}
