package com.qiji.cps.module.cps.client.douyin;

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
 * 抖音联盟平台适配器（委托模式）
 *
 * <p>面向业务层的顶层适配器，通过 {@link CpsPlatformClientFactory} 获取当前激活的
 * {@link CpsApiVendorClient} 实现，委托执行具体的 API 调用。</p>
 *
 * <p>当前暂无可用供应商实现，调用时会返回空结果/桩响应。
 * 待接入抖音联盟官方API后，配置 active_vendor_code 即可启用。</p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class DouyinPlatformClientAdapter implements CpsPlatformClient {

    @Resource
    private CpsPlatformClientFactory factory;

    public DouyinPlatformClientAdapter() {
    }

    public DouyinPlatformClientAdapter(CpsPlatformClientFactory factory) {
        this.factory = factory;
    }

    @Override
    public String getPlatformCode() {
        return CpsPlatformCodeEnum.DOUYIN.getCode();
    }

    @Override
    public CpsGoodsSearchResult searchGoods(CpsGoodsSearchRequest request) {
        String routeMode = (request != null && Boolean.TRUE.equals(request.getStrictVendor()))
                || factory.isStrictVendorMode() ? "STRICT" : "AUTO";
        CpsApiVendorClient vendor = factory.getActiveVendorClient(getPlatformCode());
        CpsVendorConfig config = factory.getActiveVendorConfig(getPlatformCode());
        if (vendor == null || config == null) {
            log.warn("[抖音适配器] 商品搜索功能暂未实现，等待接入抖音联盟 API");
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
            log.warn("[抖音适配器] 转链功能暂未实现，等待接入抖音联盟 API");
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
            log.warn("[抖音适配器] 订单查询功能暂未实现，等待接入抖音联盟 API");
            return Collections.emptyList();
        }
        return vendor.queryOrders(request, config);
    }

    @Override
    public boolean testConnection() {
        CpsApiVendorClient vendor = factory.getActiveVendorClient(getPlatformCode());
        CpsVendorConfig config = factory.getActiveVendorConfig(getPlatformCode());
        if (vendor == null || config == null) {
            log.warn("[抖音适配器] 连接测试功能暂未实现");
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
