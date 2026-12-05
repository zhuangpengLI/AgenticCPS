package com.qiji.cps.module.cps.client.taobao;

import com.qiji.cps.module.cps.client.CpsApiVendorClient;
import com.qiji.cps.module.cps.client.CpsPlatformClient;
import com.qiji.cps.module.cps.client.CpsPlatformClientFactory;
import com.qiji.cps.module.cps.client.CpsVendorCapability;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.CpsVendorRouteContext;
import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.enums.CpsPlatformCodeEnum;
import com.qiji.cps.module.cps.enums.CpsVendorCodeEnum;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * 淘宝联盟平台适配器（委托模式）
 *
 * <p>面向业务层的顶层适配器，通过 {@link CpsPlatformClientFactory} 获取当前激活的
 * {@link CpsApiVendorClient} 实现，委托执行具体的 API 调用。</p>
 *
 * <p>支持的供应商：大淘客、好单库、淘宝联盟官方API（自动路由模式支持已启用且具备能力的备选供应商兜底；
 * 严格指定模式禁止隐式换源）。</p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class TaobaoPlatformClientAdapter implements CpsPlatformClient {

    private static final String ROUTE_MODE_STRICT = "STRICT";
    private static final String ROUTE_MODE_AUTO = "AUTO";

    @Resource
    private CpsPlatformClientFactory factory;

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.TAOBAO.getCode();
    }

    @Override
    public CpsGoodsSearchResult searchGoods(CpsGoodsSearchRequest request) {
        boolean strict = isStrictMode(request == null ? null : request.getStrictVendor());
        String routeMode = strict ? ROUTE_MODE_STRICT : ROUTE_MODE_AUTO;
        CpsApiVendorClient vendor = factory.getActiveVendorClient(getPlatformCode());
        CpsVendorConfig config = factory.getActiveVendorConfig(getPlatformCode());
        if (vendor == null || config == null) {
            log.warn("[淘宝适配器] 未找到激活的供应商或配置");
            CpsGoodsSearchResult empty = buildEmptyResult(request);
            empty.setRouteMode(routeMode);
            empty.setFallbackUsed(false);
            empty.setFallbackReason("VENDOR_UNAVAILABLE");
            return empty;
        }

        String primaryVendorCode = firstNonBlank(vendor.getVendorCode(), config.getVendorCode());
        CpsGoodsSearchResult result = null;
        String primaryFailureReason = null;
        if (supportsCapability(vendor, CpsVendorCapability.GOODS_SEARCH)) {
            try {
                result = vendor.searchGoods(request, config);
            } catch (CpsVendorException e) {
                primaryFailureReason = resolvePrimarySearchFailureReason(primaryVendorCode, e);
                log.warn("[淘宝适配器] 主供应商 {} 搜索异常: code={}, upstreamCode={}, msg={}",
                        primaryVendorCode, e.getCode(), e.getUpstreamCode(), e.getMessage());
            } catch (Exception e) {
                primaryFailureReason = "PRIMARY_SEARCH_ERROR";
                log.warn("[淘宝适配器] 主供应商 {} 搜索异常: {}", primaryVendorCode, e.getMessage());
            }
        } else {
            primaryFailureReason = "PRIMARY_CAPABILITY_UNSUPPORTED";
            log.warn("[淘宝适配器] 主供应商 {} 未声明 GOODS_SEARCH 能力", primaryVendorCode);
        }

        if (result != null && result.getList() != null && !result.getList().isEmpty()) {
            stampSearchResult(result, primaryVendorCode, primaryVendorCode, routeMode, false, null);
            return result;
        }

        if (strict) {
            CpsGoodsSearchResult finalResult = result != null ? result : buildEmptyResult(request);
            stampSearchResult(finalResult, primaryVendorCode, primaryVendorCode, ROUTE_MODE_STRICT,
                    false, firstNonBlank(primaryFailureReason, finalResult.getFallbackReason()));
            return finalResult;
        }

        // 自动路由模式：当主供应商搜索无结果或异常时，按优先级依次尝试已启用且支持搜索能力的备选供应商召回补量
        String fallbackReason = firstNonBlank(primaryFailureReason,
                result != null ? result.getFallbackReason() : null, "PRIMARY_EMPTY_RECALL");
        for (String fallbackVendorCode : resolveFallbackVendorCodes(primaryVendorCode)) {
            CpsApiVendorClient fallbackVendor = factory.getVendorClient(fallbackVendorCode, getPlatformCode());
            CpsVendorConfig fallbackConfig = factory.getVendorConfig(fallbackVendorCode, getPlatformCode());
            if (fallbackVendor == null || fallbackConfig == null
                    || !supportsCapability(fallbackVendor, CpsVendorCapability.GOODS_SEARCH)) {
                continue;
            }
            log.info("[淘宝适配器] 主供应商 {} 搜索结果为空或异常({})，触发兜底供应商 {} 搜索补量",
                    primaryVendorCode, fallbackReason, fallbackVendorCode);
            try {
                CpsGoodsSearchResult fallbackResult = fallbackVendor.searchGoods(request, fallbackConfig);
                if (fallbackResult != null && fallbackResult.getList() != null && !fallbackResult.getList().isEmpty()) {
                    stampSearchResult(fallbackResult, primaryVendorCode, fallbackVendorCode,
                            ROUTE_MODE_AUTO, true, fallbackReason);
                    return fallbackResult;
                }
            } catch (Exception e) {
                log.warn("[淘宝适配器] 兜底供应商 {} 搜索异常: {}", fallbackVendorCode, e.getMessage());
            }
        }

        CpsGoodsSearchResult finalResult = result != null ? result : buildEmptyResult(request);
        stampSearchResult(finalResult, primaryVendorCode, primaryVendorCode, ROUTE_MODE_AUTO,
                false, firstNonBlank(primaryFailureReason, finalResult.getFallbackReason()));
        return finalResult;
    }

    @Override
    public CpsPromotionLinkResult generatePromotionLink(CpsPromotionLinkRequest request) {
        boolean strict = isStrictMode(request == null ? null : request.getStrictVendor());
        String routeMode = strict ? ROUTE_MODE_STRICT : ROUTE_MODE_AUTO;
        CpsApiVendorClient vendor = factory.getActiveVendorClient(getPlatformCode());
        CpsVendorConfig config = factory.getActiveVendorConfig(getPlatformCode());
        if (vendor == null || config == null) {
            log.warn("[淘宝适配器] 未找到激活的供应商或配置");
            return null;
        }

        String primaryVendorCode = firstNonBlank(vendor.getVendorCode(), config.getVendorCode());
        CpsVendorException primaryVendorEx = null;
        CpsPromotionLinkResult result = null;
        String primaryFailureReason = null;
        if (!supportsCapability(vendor, CpsVendorCapability.PROMOTION_LINK)) {
            primaryFailureReason = "PRIMARY_CAPABILITY_UNSUPPORTED";
            primaryVendorEx = CpsVendorException.capabilityUnsupported(
                    primaryVendorCode, getPlatformCode(), CpsVendorCapability.PROMOTION_LINK);
            log.warn("[淘宝适配器] 主供应商 {} 未声明 PROMOTION_LINK 能力", primaryVendorCode);
        } else {
            try {
                result = vendor.generatePromotionLink(request, config);
            } catch (CpsVendorException e) {
                primaryVendorEx = e;
                primaryFailureReason = "PRIMARY_LINK_VENDOR_ERROR";
                log.warn("[淘宝适配器] 主供应商 {} 转链失败: {}", primaryVendorCode, e.getMessage());
            } catch (Exception e) {
                primaryFailureReason = "PRIMARY_LINK_ERROR";
                log.warn("[淘宝适配器] 主供应商 {} 转链异常: {}", primaryVendorCode, e.getMessage());
            }
        }

        if (result != null && hasPromotionMaterial(result)) {
            stampLinkResult(result, primaryVendorCode, primaryVendorCode,
                    request == null ? null : request.getAdzoneId(), routeMode, false, null);
            return result;
        }

        if (strict) {
            if (primaryVendorEx != null && request != null && request.isPropagateVendorError()) {
                throw primaryVendorEx;
            }
            return null;
        }

        // 自动路由模式：若主供应商未返回有效推广信息，按优先级尝试已启用且具备转链能力的备用供应商兜底
        String fallbackReason = primaryFailureReason != null ? primaryFailureReason : "PRIMARY_NO_PROMOTION_MATERIAL";
        for (String fallbackVendorCode : resolveFallbackVendorCodes(primaryVendorCode)) {
            CpsApiVendorClient fallbackVendor = factory.getVendorClient(fallbackVendorCode, getPlatformCode());
            CpsVendorConfig fallbackConfig = factory.getVendorConfig(fallbackVendorCode, getPlatformCode());
            if (fallbackVendor == null || fallbackConfig == null
                    || !supportsCapability(fallbackVendor, CpsVendorCapability.PROMOTION_LINK)) {
                continue;
            }
            log.info("[淘宝适配器] 主供应商 {} 转链未返回有效信息({})，尝试备用供应商 {} 兜底",
                    primaryVendorCode, fallbackReason, fallbackVendorCode);
            try {
                CpsPromotionLinkRequest fallbackRequest = buildFallbackPromotionRequest(request, config, fallbackConfig);
                CpsPromotionLinkResult fallbackResult = fallbackVendor.generatePromotionLink(fallbackRequest, fallbackConfig);
                if (fallbackResult != null && hasPromotionMaterial(fallbackResult)) {
                    stampLinkResult(fallbackResult, primaryVendorCode, fallbackVendorCode,
                            fallbackRequest == null ? null : fallbackRequest.getAdzoneId(),
                            ROUTE_MODE_AUTO, true, fallbackReason);
                    return fallbackResult;
                }
            } catch (Exception e) {
                log.warn("[淘宝适配器] 备用供应商 {} 转链异常: {}", fallbackVendorCode, e.getMessage());
            }
        }

        if (primaryVendorEx != null && request != null && request.isPropagateVendorError()) {
            throw primaryVendorEx;
        }
        return result;
    }

    private boolean isStrictMode(Boolean requestStrict) {
        return Boolean.TRUE.equals(requestStrict)
                || CpsVendorRouteContext.isStrict()
                || factory.isStrictVendorMode();
    }

    private boolean supportsCapability(CpsApiVendorClient client, CpsVendorCapability capability) {
        Set<CpsVendorCapability> capabilities = client.getCapabilities();
        return capabilities == null || capabilities.isEmpty() || capabilities.contains(capability);
    }

    private void stampSearchResult(CpsGoodsSearchResult result, String requestedVendor, String actualVendor,
                                   String routeMode, boolean fallbackUsed, String fallbackReason) {
        if (result == null) {
            return;
        }
        result.setRequestedVendorCode(requestedVendor);
        result.setActualVendorCode(actualVendor);
        result.setRouteMode(routeMode);
        result.setFallbackUsed(fallbackUsed);
        result.setFallbackReason(fallbackReason);
        if (result.getList() != null && actualVendor != null && !actualVendor.isBlank()) {
            for (CpsGoodsItem item : result.getList()) {
                if (item != null && (item.getVendorCode() == null || item.getVendorCode().isBlank())) {
                    item.setVendorCode(actualVendor);
                }
            }
        }
    }

    private void stampLinkResult(CpsPromotionLinkResult result, String requestedVendor, String actualVendor,
                                 String actualAdzoneId, String routeMode, boolean fallbackUsed,
                                 String fallbackReason) {
        if (result == null) {
            return;
        }
        result.setRequestedVendorCode(requestedVendor);
        result.setActualVendorCode(actualVendor);
        result.setActualAdzoneId(actualAdzoneId);
        result.setRouteMode(routeMode);
        result.setFallbackUsed(fallbackUsed);
        result.setFallbackReason(fallbackReason);
    }

    private String resolvePrimarySearchFailureReason(String primaryVendorCode, CpsVendorException e) {
        if (e == null || !CpsVendorCodeEnum.OFFICIAL.getCode().equals(primaryVendorCode)) {
            return "PRIMARY_SEARCH_ERROR";
        }
        String upstreamCode = e.getUpstreamCode();
        if ("TOP_IP_WHITELIST_LIMIT".equals(upstreamCode) || "11".equals(upstreamCode) || "4".equals(upstreamCode)) {
            return firstNonBlank(e.getMessage(), "PRIMARY_SEARCH_ERROR");
        }
        return "PRIMARY_SEARCH_ERROR";
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private List<String> resolveFallbackVendorCodes(String activeVendorCode) {
        if (CpsVendorCodeEnum.DATAOKE.getCode().equals(activeVendorCode)) {
            return List.of(CpsVendorCodeEnum.HAODANKU.getCode(), CpsVendorCodeEnum.DINGDANXIA.getCode(),
                    CpsVendorCodeEnum.ZHETAOKE.getCode());
        }
        if (CpsVendorCodeEnum.HAODANKU.getCode().equals(activeVendorCode)) {
            return List.of(CpsVendorCodeEnum.DATAOKE.getCode(), CpsVendorCodeEnum.DINGDANXIA.getCode(),
                    CpsVendorCodeEnum.ZHETAOKE.getCode());
        }
        if (CpsVendorCodeEnum.DINGDANXIA.getCode().equals(activeVendorCode)) {
            return List.of(CpsVendorCodeEnum.DATAOKE.getCode(), CpsVendorCodeEnum.HAODANKU.getCode(),
                    CpsVendorCodeEnum.ZHETAOKE.getCode());
        }
        if (CpsVendorCodeEnum.ZHETAOKE.getCode().equals(activeVendorCode)) {
            return List.of(CpsVendorCodeEnum.DATAOKE.getCode(), CpsVendorCodeEnum.HAODANKU.getCode(),
                    CpsVendorCodeEnum.DINGDANXIA.getCode());
        }
        return List.of(CpsVendorCodeEnum.DATAOKE.getCode(), CpsVendorCodeEnum.HAODANKU.getCode(),
                CpsVendorCodeEnum.DINGDANXIA.getCode(), CpsVendorCodeEnum.ZHETAOKE.getCode());
    }

    private CpsPromotionLinkRequest buildFallbackPromotionRequest(CpsPromotionLinkRequest request,
                                                                  CpsVendorConfig primaryConfig,
                                                                  CpsVendorConfig fallbackConfig) {
        if (request == null || fallbackConfig == null
                || fallbackConfig.getDefaultAdzoneId() == null
                || fallbackConfig.getDefaultAdzoneId().isBlank()) {
            return request;
        }
        boolean usingPrimaryDefaultAdzone = request.isDefaultAdzone()
                || (request.getSpecialId() == null
                    && request.getRelationId() == null
                    && (request.getAdzoneId() == null || request.getAdzoneId().isBlank()
                        || (primaryConfig != null
                            && primaryConfig.getDefaultAdzoneId() != null
                            && primaryConfig.getDefaultAdzoneId().equals(request.getAdzoneId()))));
        if (!usingPrimaryDefaultAdzone || fallbackConfig.getDefaultAdzoneId().equals(request.getAdzoneId())) {
            return request;
        }
        return request.copyWithAdzoneId(fallbackConfig.getDefaultAdzoneId());
    }

    private boolean hasPromotionMaterial(CpsPromotionLinkResult result) {
        if (result == null) {
            return false;
        }
        return (result.getShortUrl() != null && !result.getShortUrl().isBlank())
                || (result.getLongUrl() != null && !result.getLongUrl().isBlank())
                || (result.getTpwd() != null && !result.getTpwd().isBlank())
                || (result.getMobileUrl() != null && !result.getMobileUrl().isBlank());
    }

    @Override
    public CpsContentParseResult parseContent(CpsContentParseRequest request) {
        CpsApiVendorClient vendor = factory.getActiveVendorClient(getPlatformCode());
        CpsVendorConfig config = factory.getActiveVendorConfig(getPlatformCode());
        if (vendor == null || config == null) {
            log.warn("[淘宝适配器] 未找到激活的供应商或配置");
            return CpsContentParseResult.unsupported("PARSE_VENDOR_UNAVAILABLE", "淘宝解析供应商暂不可用");
        }
        return vendor.parseContent(request, config);
    }

    @Override
    public CpsOrderPageResult queryOrderPage(CpsOrderQueryRequest request) {
        CpsApiVendorClient vendor = factory.getActiveVendorClient(getPlatformCode());
        CpsVendorConfig config = factory.getActiveVendorConfig(getPlatformCode());
        if (vendor == null || config == null) {
            throw CpsVendorException.unavailable(getPlatformCode());
        }
        return vendor.queryOrderPage(request, config);
    }

    @Override
    public List<CpsOrderDTO> queryOrders(CpsOrderQueryRequest request) {
        CpsApiVendorClient vendor = factory.getActiveVendorClient(getPlatformCode());
        CpsVendorConfig config = factory.getActiveVendorConfig(getPlatformCode());
        if (vendor == null || config == null) {
            log.warn("[淘宝适配器] 未找到激活的供应商或配置");
            return Collections.emptyList();
        }
        return vendor.queryOrders(request, config);
    }

    @Override
    public boolean testConnection() {
        CpsApiVendorClient vendor = factory.getActiveVendorClient(getPlatformCode());
        CpsVendorConfig config = factory.getActiveVendorConfig(getPlatformCode());
        if (vendor == null || config == null) {
            log.warn("[淘宝适配器] 未找到激活的供应商或配置");
            return false;
        }
        return vendor.testConnection(config);
    }

    private CpsGoodsSearchResult buildEmptyResult(CpsGoodsSearchRequest request) {
        return CpsGoodsSearchResult.builder()
                .list(Collections.emptyList())
                .total(0L)
                .pageNo(request.getPageNo())
                .pageSize(request.getPageSize())
                .build();
    }

}
