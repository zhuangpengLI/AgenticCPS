package com.qiji.cps.module.cps.client.pdd;

import com.qiji.cps.module.cps.client.CpsApiVendorClient;
import com.qiji.cps.module.cps.client.CpsPlatformClient;
import com.qiji.cps.module.cps.client.CpsPlatformClientFactory;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.dto.*;
import com.qiji.cps.module.cps.enums.CpsPlatformCodeEnum;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * 拼多多联盟平台适配器（委托模式）
 *
 * <p>面向业务层的顶层适配器，通过 {@link CpsPlatformClientFactory} 获取当前激活的
 * {@link CpsApiVendorClient} 实现，委托执行具体的 API 调用。</p>
 *
 * <p>支持的供应商：大淘客、好单库、拼多多联盟官方API（通过后台配置切换）</p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class PddPlatformClientAdapter implements CpsPlatformClient {

    @Resource
    private CpsPlatformClientFactory factory;

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.PDD.getCode();
    }

    @Override
    public CpsGoodsSearchResult searchGoods(CpsGoodsSearchRequest request) {
        String routeMode = (request != null && Boolean.TRUE.equals(request.getStrictVendor()))
                || factory.isStrictVendorMode() ? "STRICT" : "AUTO";
        CpsApiVendorClient vendor = factory.getActiveVendorClient(getPlatformCode());
        CpsVendorConfig config = factory.getActiveVendorConfig(getPlatformCode());
        if (vendor == null || config == null) {
            log.warn("[拼多多适配器] 未找到激活的供应商或配置");
            CpsGoodsSearchResult empty = buildEmptyResult(request);
            empty.setRouteMode(routeMode);
            empty.setFallbackUsed(false);
            empty.setFallbackReason("VENDOR_UNAVAILABLE");
            return empty;
        }
        String vendorCode = vendor.getVendorCode() != null && !vendor.getVendorCode().isBlank()
                ? vendor.getVendorCode() : config.getVendorCode();
        CpsGoodsSearchResult result = vendor.searchGoods(request, config);
        if (result != null) {
            result.setRequestedVendorCode(vendorCode);
            result.setActualVendorCode(vendorCode);
            result.setRouteMode(routeMode);
            result.setFallbackUsed(false);
            if (result.getList() != null && vendorCode != null && !vendorCode.isBlank()) {
                for (CpsGoodsItem item : result.getList()) {
                    if (item != null && (item.getVendorCode() == null || item.getVendorCode().isBlank())) {
                        item.setVendorCode(vendorCode);
                    }
                }
            }
        }
        return result;
    }

    @Override
    public CpsPromotionLinkResult generatePromotionLink(CpsPromotionLinkRequest request) {
        String routeMode = (request != null && Boolean.TRUE.equals(request.getStrictVendor()))
                || factory.isStrictVendorMode() ? "STRICT" : "AUTO";
        CpsApiVendorClient vendor = factory.getActiveVendorClient(getPlatformCode());
        CpsVendorConfig config = factory.getActiveVendorConfig(getPlatformCode());
        if (vendor == null || config == null) {
            log.warn("[拼多多适配器] 未找到激活的供应商或配置");
            return null;
        }
        String vendorCode = vendor.getVendorCode() != null && !vendor.getVendorCode().isBlank()
                ? vendor.getVendorCode() : config.getVendorCode();
        CpsPromotionLinkResult result = vendor.generatePromotionLink(request, config);
        if (result != null) {
            result.setRequestedVendorCode(vendorCode);
            result.setActualVendorCode(vendorCode);
            result.setActualAdzoneId(request == null ? null : request.getAdzoneId());
            result.setRouteMode(routeMode);
            result.setFallbackUsed(false);
        }
        return result;
    }

    @Override
    public CpsContentParseResult parseContent(CpsContentParseRequest request) {
        CpsApiVendorClient vendor = factory.getActiveVendorClient(getPlatformCode());
        CpsVendorConfig config = factory.getActiveVendorConfig(getPlatformCode());
        if (vendor == null || config == null) {
            log.warn("[拼多多适配器] 未找到激活的供应商或配置");
            return CpsContentParseResult.unsupported("PARSE_VENDOR_UNAVAILABLE", "拼多多解析供应商暂不可用");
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
            log.warn("[拼多多适配器] 未找到激活的供应商或配置");
            return Collections.emptyList();
        }
        return vendor.queryOrders(request, config);
    }

    @Override
    public boolean testConnection() {
        CpsApiVendorClient vendor = factory.getActiveVendorClient(getPlatformCode());
        CpsVendorConfig config = factory.getActiveVendorConfig(getPlatformCode());
        if (vendor == null || config == null) {
            log.warn("[拼多多适配器] 未找到激活的供应商或配置");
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
