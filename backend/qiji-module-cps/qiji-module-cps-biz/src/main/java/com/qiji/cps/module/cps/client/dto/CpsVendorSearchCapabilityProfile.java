package com.qiji.cps.module.cps.client.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;

/**
 * 供应商搜索与筛选能力声明（驱动商品广场前端与后端参数白名单）.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpsVendorSearchCapabilityProfile {

    /**
     * 真实支持的搜索模式：keyword / goods_id / link_parse / dataoke_super / dataoke_image
     */
    @Builder.Default
    private List<String> supportedSearchModes = List.of("keyword");

    /**
     * 真实支持的排序选项
     */
    @Builder.Default
    private List<CpsGoodsSelectionOption> supportedSortOptions = List.of(
            CpsGoodsSelectionOption.of("0", "综合"));

    /**
     * 上游 API 真实透传生效的筛选字段白名单
     */
    @Builder.Default
    private List<String> supportedFilterKeys = Collections.emptyList();

    /**
     * 仅在当前返回页内做二次过滤的轻量筛选字段（需在 UI 明确标注“当前页过滤”）
     */
    @Builder.Default
    private List<String> pageLocalFilterKeys = List.of("minCommissionAmount");

    /**
     * 当前供应商原生支持的无关键词初始货源/榜单策略
     */
    @Builder.Default
    private List<CpsGoodsSelectionOption> initialFeedStrategies = Collections.emptyList();

    /**
     * 是否支持原生无关键词初始推荐流
     */
    @Builder.Default
    private boolean supportsNativeInitialFeed = false;

    /**
     * 是否支持上游真实榜单/精选频道
     */
    @Builder.Default
    private boolean supportsVendorRanking = false;

    /**
     * 是否具备上游热搜词接口
     */
    @Builder.Default
    private boolean supportsHotKeywordsApi = false;

    /**
     * 是否具备上游搜索联想词接口
     */
    @Builder.Default
    private boolean supportsSuggestionsApi = false;

    /**
     * 是否具备上游类目元数据接口
     */
    @Builder.Default
    private boolean supportsCategoriesApi = false;

    /**
     * 是否支持图片搜商品
     */
    @Builder.Default
    private boolean supportsImageSearch = false;

    /**
     * 是否支持广度超级搜索扩展模式
     */
    @Builder.Default
    private boolean supportsSuperSearch = false;

    /**
     * 能力说明文案
     */
    private String capabilityDesc;

    public static CpsVendorSearchCapabilityProfile basic() {
        return CpsVendorSearchCapabilityProfile.builder()
                .supportedSearchModes(List.of("keyword"))
                .supportedSortOptions(List.of(CpsGoodsSelectionOption.of("0", "综合")))
                .supportedFilterKeys(Collections.emptyList())
                .pageLocalFilterKeys(List.of("minCommissionAmount"))
                .capabilityDesc("当前供应商支持基础关键词搜索，其他筛选项按能力自动适配")
                .build();
    }

}
