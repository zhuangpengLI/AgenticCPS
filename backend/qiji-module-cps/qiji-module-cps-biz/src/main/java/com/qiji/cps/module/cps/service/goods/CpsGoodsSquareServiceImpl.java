package com.qiji.cps.module.cps.service.goods;

import com.qiji.cps.framework.common.util.object.BeanUtils;
import com.qiji.cps.module.cps.client.CpsApiVendorClient;
import com.qiji.cps.module.cps.client.CpsPlatformClientFactory;
import com.qiji.cps.module.cps.client.CpsVendorCapability;
import com.qiji.cps.module.cps.client.CpsVendorRouteContext;
import com.qiji.cps.module.cps.client.dto.CpsGoodsItem;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSelectionMeta;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSelectionOption;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSearchResult;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkResult;
import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import com.qiji.cps.module.cps.client.dataoke.DtkSelectionLibraryClient;
import com.qiji.cps.module.cps.client.selection.CpsSearchAssistVendorClient;
import com.qiji.cps.module.cps.client.selection.CpsTaobaoSelectionVendorClient;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareGoodsRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareLinkReqVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareLinkRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareMetaItemRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareMetaRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareSearchReqVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareSearchRespVO;
import com.qiji.cps.module.cps.controller.admin.rebate.vo.CpsDefaultAttributionMemberRespVO;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Validated
public class CpsGoodsSquareServiceImpl implements CpsGoodsSquareService {

    private static final String DEFAULT_KEYWORD = "今日精选";
    private static final String PLATFORM_TAOBAO = "taobao";
    private static final String DEFAULT_VENDOR_CODE = "dataoke";
    private static final String SEARCH_MODE_IMAGE = "dataoke_image";
    private static final String LINK_STATUS_SUCCESS = "SUCCESS";
    private static final String LINK_STATUS_FAILED = "FAILED";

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

    @Override
    public CpsGoodsSquareMetaRespVO getMeta(String platformCode, String vendorCode) {
        String effectivePlatformCode = StringUtils.hasText(platformCode) ? platformCode : PLATFORM_TAOBAO;
        String effectiveVendorCode = resolveVendorCode(effectivePlatformCode, vendorCode);
        CpsApiVendorClient vendorClient = platformClientFactory.getVendorClient(effectiveVendorCode, effectivePlatformCode);
        CpsGoodsSelectionMeta meta = null;
        boolean usingVendorMeta = false;
        boolean isVipPlatform = CpsPlatformCodeEnum.VIP.getCode().equals(effectivePlatformCode);
        if (PLATFORM_TAOBAO.equals(effectivePlatformCode)) {
            try {
                if (vendorClient instanceof CpsTaobaoSelectionVendorClient selectionVendorClient) {
                    CpsVendorConfig config = platformClientFactory.getVendorConfig(effectiveVendorCode, effectivePlatformCode);
                    if (config != null) {
                        meta = selectionVendorClient.getSelectionMeta(config);
                        usingVendorMeta = hasVendorMeta(meta);
                    }
                }
            } catch (Exception ignored) {
                meta = null;
            }
        } else if (isVipPlatform) {
            meta = buildVipMeta();
            usingVendorMeta = false;
        }
        boolean hasVendorHotKeywords = usingVendorMeta && meta != null && !isEmpty(meta.getHotKeywords());
        boolean hasVendorCategories = usingVendorMeta && meta != null && !isEmpty(meta.getCategories());
        boolean supportsPromotionLink = vendorClient == null
                || vendorClient.getCapabilities() == null
                || vendorClient.getCapabilities().isEmpty()
                || vendorClient.getCapabilities().contains(CpsVendorCapability.PROMOTION_LINK);
        boolean supportsImageSearch = PLATFORM_TAOBAO.equals(effectivePlatformCode)
                && DEFAULT_VENDOR_CODE.equals(effectiveVendorCode);
        boolean supportsVendorRanking = (PLATFORM_TAOBAO.equals(effectivePlatformCode)
                && DEFAULT_VENDOR_CODE.equals(effectiveVendorCode))
                || ("jd".equals(effectivePlatformCode) && "official".equals(effectiveVendorCode));
        boolean supportsSuggestions = (vendorClient instanceof CpsSearchAssistVendorClient) || isVipPlatform;
        boolean taobaoSelectionSupported = PLATFORM_TAOBAO.equals(effectivePlatformCode)
                && (vendorClient instanceof CpsTaobaoSelectionVendorClient);

        CpsGoodsSelectionMeta mergedMeta = mergeWithDefaultMeta(meta);
        String metaSource = usingVendorMeta
                ? firstText(mergedMeta.getMetaSource(), effectiveVendorCode)
                : (isVipPlatform ? "vip-preset" : "default");
        String hotKeywordsSource = hasVendorHotKeywords
                ? firstText(mergedMeta.getMetaSource(), effectiveVendorCode)
                : (isVipPlatform ? "vip-preset" : "default");
        String categoriesSource = hasVendorCategories
                ? firstText(mergedMeta.getMetaSource(), effectiveVendorCode)
                : (isVipPlatform ? "vip-preset" : "default");
        return CpsGoodsSquareMetaRespVO.builder()
                .platformCode(effectivePlatformCode)
                .vendorCode(effectiveVendorCode)
                .metaSource(metaSource)
                .usingVendorMeta(usingVendorMeta)
                .taobaoSelectionSupported(taobaoSelectionSupported)
                .supportsPromotionLink(supportsPromotionLink)
                .supportsImageSearch(supportsImageSearch)
                .supportsVendorRanking(supportsVendorRanking)
                .supportsSuggestions(supportsSuggestions)
                .hotKeywordsSource(hotKeywordsSource)
                .categoriesSource(categoriesSource)
                .usingDefaultHotKeywords(!hasVendorHotKeywords)
                .usingDefaultCategories(!hasVendorCategories)
                .capabilityDesc(taobaoSelectionSupported
                        ? "当前淘宝供应商支持选品元数据、热词与淘系高级筛选"
                        : PLATFORM_TAOBAO.equals(effectivePlatformCode)
                        ? (supportsPromotionLink ? "当前淘宝供应商支持商品搜索与转链，使用平台通用分类与热词" : "当前淘宝供应商仅支持商品搜索，不支持直接转链")
                        : isVipPlatform
                        ? "唯品会选品支持特卖精选与高佣筛选（当前分类与热词为平台预设）"
                        : "当前平台使用通用商品搜索与转链能力（分类与热词为平台预设）")
                .activities(toMetaItemRespList(mergedMeta.getActivities()))
                .hotKeywords(toMetaItemRespList(mergedMeta.getHotKeywords()))
                .categories(toMetaItemRespList(mergedMeta.getCategories()))
                .sortOptions(toMetaItemRespList(mergedMeta.getSortOptions()))
                .filterOptions(toMetaItemRespList(mergedMeta.getFilterOptions()))
                .build();
    }

    @Override
    public CpsGoodsSquareSearchRespVO searchGoods(CpsGoodsSquareSearchReqVO reqVO) {
        CpsGoodsSearchRequest request = buildSearchRequest(reqVO);
        if (StringUtils.hasText(reqVO.getPlatformCode())) {
            CpsGoodsSearchResult result = goodsService.searchGoods(reqVO.getPlatformCode(), request, reqVO.getVendorCode());
            List<CpsGoodsItem> list = result == null || result.getList() == null
                    ? Collections.emptyList() : result.getList();
            String actualVendorCode = firstText(
                    result != null ? result.getActualVendorCode() : null,
                    reqVO.getVendorCode(),
                    platformClientFactory.resolveActiveVendorCode(reqVO.getPlatformCode()));
            String requestedVendorCode = firstText(
                    result != null ? result.getRequestedVendorCode() : null,
                    reqVO.getVendorCode());
            String routeMode = firstText(
                    result != null ? result.getRouteMode() : null,
                    StringUtils.hasText(reqVO.getVendorCode()) ? "STRICT" : "AUTO");
            return CpsGoodsSquareSearchRespVO.builder()
                    .list(toGoodsRespList(list, actualVendorCode))
                    .total(result != null && result.getTotal() != null ? result.getTotal() : (long) list.size())
                    .nextPageId(result != null ? result.getNextPageId() : null)
                    .pageNo(result != null && result.getPageNo() != null ? result.getPageNo() : request.getPageNo())
                    .pageSize(result != null && result.getPageSize() != null ? result.getPageSize() : request.getPageSize())
                    .requestedVendorCode(requestedVendorCode)
                    .actualVendorCode(actualVendorCode)
                    .routeMode(routeMode)
                    .fallbackUsed(result != null && Boolean.TRUE.equals(result.getFallbackUsed()))
                    .fallbackReason(result != null ? result.getFallbackReason() : null)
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
                .build();
    }

    @Override
    public List<CpsGoodsSquareMetaItemRespVO> getHotKeywords(String platformCode, String vendorCode, Integer type) {
        String effectivePlatformCode = StringUtils.hasText(platformCode) ? platformCode : PLATFORM_TAOBAO;
        if (CpsPlatformCodeEnum.VIP.getCode().equals(effectivePlatformCode)) {
            return toMetaItemRespList(buildVipMeta().getHotKeywords());
        }
        List<CpsGoodsSelectionOption> options = callSearchAssist(effectivePlatformCode, vendorCode,
                (client, config) -> client.getHotKeywords(type == null ? 1 : type, config));
        if (!isEmpty(options)) {
            return toMetaItemRespList(options);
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
                // Fall back to default keywords below.
            }
        }
        return toMetaItemRespList(buildDefaultMeta().getHotKeywords());
    }

    @Override
    public List<CpsGoodsSquareMetaItemRespVO> suggestKeywords(String platformCode, String vendorCode, String keyword, Integer type) {
        if (!StringUtils.hasText(keyword)) {
            return Collections.emptyList();
        }
        if (CpsPlatformCodeEnum.VIP.getCode().equals(platformCode)) {
            String kw = keyword.trim().toLowerCase();
            List<CpsGoodsSelectionOption> matched = buildVipMeta().getHotKeywords().stream()
                    .filter(opt -> opt.getLabel().toLowerCase().contains(kw) || kw.contains(opt.getLabel().toLowerCase()))
                    .toList();
            if (!matched.isEmpty()) {
                return toMetaItemRespList(matched);
            }
        }
        List<CpsGoodsSelectionOption> options = callSearchAssist(platformCode, vendorCode,
                (client, config) -> client.suggestKeywords(keyword, type == null ? 1 : type, config));
        return toMetaItemRespList(options);
    }

    @Override
    public CpsGoodsSquareSearchRespVO getVendorGoods(String sourceCode, String platformCode, String vendorCode, Integer pageSize) {
        String effectivePlatformCode = StringUtils.hasText(platformCode) ? platformCode : PLATFORM_TAOBAO;
        String effectiveVendorCode = resolveVendorCode(effectivePlatformCode, vendorCode);
        String routeMode = StringUtils.hasText(vendorCode) ? "STRICT" : "AUTO";
        int pullCount = pageSize == null ? 20 : Math.max(1, Math.min(pageSize, 100));
        if ("jd".equals(effectivePlatformCode) && "official".equals(effectiveVendorCode)) {
            CpsApiVendorClient vendorClient = platformClientFactory.getVendorClient(
                    effectiveVendorCode, effectivePlatformCode);
            CpsVendorConfig config = platformClientFactory.getVendorConfig(
                    effectiveVendorCode, effectivePlatformCode);
            if (vendorClient == null || config == null) {
                return emptySearchResult(1, pullCount);
            }
            CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
            request.setSearchMode("jingfen");
            request.setKeyword(sourceCode);
            request.setPageNo(1);
            request.setPageSize(pullCount);
            CpsGoodsSearchResult result = vendorClient.searchGoods(request, config);
            List<CpsGoodsItem> goods = result == null || result.getList() == null
                    ? Collections.emptyList() : result.getList();
            return CpsGoodsSquareSearchRespVO.builder()
                    .list(toGoodsRespList(goods, effectiveVendorCode))
                    .total(result != null && result.getTotal() != null ? result.getTotal() : (long) goods.size())
                    .pageNo(1)
                    .pageSize(pullCount)
                    .requestedVendorCode(vendorCode)
                    .actualVendorCode(effectiveVendorCode)
                    .routeMode(routeMode)
                    .fallbackUsed(false)
                    .fallbackReason(result != null ? result.getFallbackReason() : null)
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
                    .build();
        }
        CpsSelectionRule rule = buildVendorGoodsRule(sourceCode, effectiveVendorCode, effectivePlatformCode);
        List<CpsGoodsSquareGoodsRespVO> list = dtkSelectionLibraryClient.fetchThemeGoods(rule, pullCount, config);
        if (list == null) {
            list = Collections.emptyList();
        }
        return CpsGoodsSquareSearchRespVO.builder()
                .list(list)
                .total((long) list.size())
                .pageNo(1)
                .pageSize(pullCount)
                .requestedVendorCode(vendorCode)
                .actualVendorCode(effectiveVendorCode)
                .routeMode(routeMode)
                .fallbackUsed(false)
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
                    && !DEFAULT_KEYWORD.equalsIgnoreCase(keyword.trim())
                    && (theme.getThemeName() == null || !theme.getThemeName().equalsIgnoreCase(keyword.trim()))) {
                String kw = keyword.trim().toLowerCase();
                stream = stream.filter(item ->
                        (item.getTitle() != null && item.getTitle().toLowerCase().contains(kw))
                                || (item.getGoodsId() != null && item.getGoodsId().contains(kw))
                                || (item.getShopName() != null && item.getShopName().toLowerCase().contains(kw))
                                || (item.getBrandName() != null && item.getBrandName().toLowerCase().contains(kw))
                                || (item.getSellingPoint() != null && item.getSellingPoint().toLowerCase().contains(kw)));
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

    private CpsGoodsSquareSearchRespVO emptySearchResult(int pageNo, int pageSize) {
        return CpsGoodsSquareSearchRespVO.builder()
                .list(Collections.emptyList())
                .total(0L)
                .pageNo(pageNo)
                .pageSize(pageSize)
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

    @Override
    public CpsGoodsSquareLinkRespVO generateLink(CpsGoodsSquareLinkReqVO reqVO) {
        if(reqVO.getMemberId()!=null) throw new IllegalArgumentException("UNTRUSTED_IDENTITY: memberId cannot be supplied by the request");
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

    private CpsGoodsSearchRequest buildSearchRequest(CpsGoodsSquareSearchReqVO reqVO) {
        CpsGoodsSearchRequest request = new CpsGoodsSearchRequest();
        request.setKeyword(StringUtils.hasText(reqVO.getKeyword()) ? reqVO.getKeyword() : DEFAULT_KEYWORD);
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
        String normalizedSourceCode = StringUtils.hasText(sourceCode) ? sourceCode.trim().toUpperCase() : "DAILY_EXPLOSIVE";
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
        return switch (sourceCode) {
            case "FRIENDS_CIRCLE" -> "/api/goods/friends-circle-list";
            case "RANKING", "HOT_SALE_RANK", "INDUSTRY_TREND_RANK" -> "/api/goods/get-ranking-list";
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
        switch (sourceCode) {
            case "FRIENDS_CIRCLE" -> params.put("sort", 0);
            case "RANKING", "HOT_SALE_RANK" -> params.put("rankType", 1);
            case "INDUSTRY_TREND_RANK" -> params.put("rankType", 2);
            case "TIP_OFF" -> params.put("platform", 0);
            case "NINE_NINE" -> params.put("nineCid", -1);
            case "FEATURE_GOODS" -> params.put("pallet_type", 1);
            default -> params.put("PriceCid", 1);
        }
        return params;
    }

    private String vendorGoodsTitle(String sourceCode) {
        return switch (sourceCode) {
            case "FRIENDS_CIRCLE" -> "朋友圈文案";
            case "RANKING", "HOT_SALE_RANK" -> "商品热销榜";
            case "INDUSTRY_TREND_RANK" -> "行业趋势榜";
            case "TIP_OFF" -> "线报中心";
            case "NINE_NINE" -> "9.9包邮";
            case "EXPLOSIVE_RADAR" -> "爆品雷达";
            case "FEATURE_GOODS" -> "品牌优选";
            default -> "爆品清单";
        };
    }

    private String resolveVendorCode(String platformCode, String vendorCode) {
        if (StringUtils.hasText(vendorCode)) {
            return vendorCode;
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

    private CpsGoodsSelectionMeta mergeWithDefaultMeta(CpsGoodsSelectionMeta vendorMeta) {
        CpsGoodsSelectionMeta defaultMeta = buildDefaultMeta();
        if (vendorMeta == null) {
            return defaultMeta;
        }
        return CpsGoodsSelectionMeta.builder()
                .activities(isEmpty(vendorMeta.getActivities()) ? defaultMeta.getActivities() : vendorMeta.getActivities())
                .hotKeywords(isEmpty(vendorMeta.getHotKeywords()) ? defaultMeta.getHotKeywords() : vendorMeta.getHotKeywords())
                .categories(isEmpty(vendorMeta.getCategories()) ? defaultMeta.getCategories() : vendorMeta.getCategories())
                .sortOptions(isEmpty(vendorMeta.getSortOptions()) ? defaultMeta.getSortOptions() : vendorMeta.getSortOptions())
                .filterOptions(isEmpty(vendorMeta.getFilterOptions()) ? defaultMeta.getFilterOptions() : vendorMeta.getFilterOptions())
                .metaSource(firstText(vendorMeta.getMetaSource(), defaultMeta.getMetaSource()))
                .build();
    }

    private CpsGoodsSelectionMeta buildVipMeta() {
        return CpsGoodsSelectionMeta.builder()
                .activities(List.of(
                        option("sale", "唯品特卖", "热", null, "品牌特卖精选好货"),
                        option("brand", "大牌精选", "精", null, "知名品牌折扣特卖"),
                        option("commission", "高佣优选", "赚", null, "高佣金爆品推荐"),
                        option("rank", "热销爆款", "爆", null, "唯品会近期热卖热销榜")))
                .hotKeywords(List.of(
                        CpsGoodsSelectionOption.of("连衣裙", "连衣裙"),
                        CpsGoodsSelectionOption.of("护肤套装", "护肤套装"),
                        CpsGoodsSelectionOption.of("运动鞋", "运动鞋"),
                        CpsGoodsSelectionOption.of("防晒衣", "防晒衣"),
                        CpsGoodsSelectionOption.of("面膜", "面膜"),
                        CpsGoodsSelectionOption.of("口红", "口红"),
                        CpsGoodsSelectionOption.of("休闲裤", "休闲裤"),
                        CpsGoodsSelectionOption.of("T恤", "T恤")))
                .categories(List.of(
                        CpsGoodsSelectionOption.of("0", "全部"),
                        CpsGoodsSelectionOption.of("女装", "女装"),
                        CpsGoodsSelectionOption.of("美妆", "美妆"),
                        CpsGoodsSelectionOption.of("鞋包", "鞋包"),
                        CpsGoodsSelectionOption.of("男装", "男装"),
                        CpsGoodsSelectionOption.of("母婴童装", "母婴童装"),
                        CpsGoodsSelectionOption.of("运动户外", "运动户外"),
                        CpsGoodsSelectionOption.of("家居家纺", "家居家纺"),
                        CpsGoodsSelectionOption.of("数码家电", "数码家电"),
                        CpsGoodsSelectionOption.of("配饰手表", "配饰手表"),
                        CpsGoodsSelectionOption.of("食品生鲜", "食品生鲜"),
                        CpsGoodsSelectionOption.of("内衣", "内衣")))
                .sortOptions(List.of(
                        CpsGoodsSelectionOption.of("0", "综合"),
                        CpsGoodsSelectionOption.of("1", "月销量"),
                        CpsGoodsSelectionOption.of("2", "券后价升序"),
                        CpsGoodsSelectionOption.of("3", "券后价降序"),
                        CpsGoodsSelectionOption.of("4", "佣金比例"),
                        CpsGoodsSelectionOption.of("5", "折扣力度")))
                .filterOptions(List.of(
                        CpsGoodsSelectionOption.of("hasCoupon", "只看有券"),
                        CpsGoodsSelectionOption.of("brandOnly", "品牌优选"),
                        CpsGoodsSelectionOption.of("minCommissionRate", "高佣筛选")))
                .metaSource("vip")
                .build();
    }

    private CpsGoodsSelectionMeta buildDefaultMeta() {
        return CpsGoodsSelectionMeta.builder()
                .activities(List.of(
                        option("hot", "聚好券", "热", null, "高热度优惠券商品"),
                        option("brand", "品牌优选", "新", null, "品牌与天猫优选商品"),
                        option("flash", "限时补贴", "热", null, "大额券与限时活动商品"),
                        option("presale", "预告清单", null, null, "活动预告商品")))
                .hotKeywords(List.of(
                        CpsGoodsSelectionOption.of("洗衣液", "洗衣液"),
                        CpsGoodsSelectionOption.of("卫生巾", "卫生巾"),
                        CpsGoodsSelectionOption.of("蚊香液", "蚊香液"),
                        CpsGoodsSelectionOption.of("防晒霜", "防晒霜"),
                        CpsGoodsSelectionOption.of("牛奶", "牛奶"),
                        CpsGoodsSelectionOption.of("淘礼金洗品", "淘礼金洗品")))
                .categories(List.of(
                        CpsGoodsSelectionOption.of("0", "全部"),
                        CpsGoodsSelectionOption.of("10", "居家日用"),
                        CpsGoodsSelectionOption.of("11", "美食"),
                        CpsGoodsSelectionOption.of("9", "母婴"),
                        CpsGoodsSelectionOption.of("4", "美妆"),
                        CpsGoodsSelectionOption.of("1", "女装"),
                        CpsGoodsSelectionOption.of("12", "数码家电"),
                        CpsGoodsSelectionOption.of("6", "鞋品"),
                        CpsGoodsSelectionOption.of("2", "男装"),
                        CpsGoodsSelectionOption.of("7", "箱包")))
                .sortOptions(List.of(
                        CpsGoodsSelectionOption.of("0", "综合"),
                        CpsGoodsSelectionOption.of("1", "月销量"),
                        CpsGoodsSelectionOption.of("2", "券后价升序"),
                        CpsGoodsSelectionOption.of("3", "券后价降序"),
                        CpsGoodsSelectionOption.of("4", "佣金比例")))
                .filterOptions(List.of(
                        CpsGoodsSelectionOption.of("hasCoupon", "只看有券"),
                        CpsGoodsSelectionOption.of("tmallOnly", "天猫"),
                        CpsGoodsSelectionOption.of("brandOnly", "品牌库"),
                        CpsGoodsSelectionOption.of("minCommissionRate", "佣金优选")))
                .metaSource("default")
                .build();
    }

    private CpsGoodsSelectionOption option(String value, String label, String tag, String imageUrl, String description) {
        return CpsGoodsSelectionOption.builder()
                .value(value)
                .label(label)
                .tag(tag)
                .imageUrl(imageUrl)
                .description(description)
                .build();
    }

    private List<CpsGoodsSquareMetaItemRespVO> toMetaItemRespList(List<CpsGoodsSelectionOption> list) {
        return BeanUtils.toBean(list == null ? Collections.emptyList() : list, CpsGoodsSquareMetaItemRespVO.class);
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

}
