package com.qiji.cps.module.cps.controller.admin.goods.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Schema(description = "管理后台 - CPS商品广场选品元数据 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpsGoodsSquareMetaRespVO {

    @Schema(description = "平台编码")
    private String platformCode;

    @Schema(description = "供应商编码")
    private String vendorCode;

    @Schema(description = "元数据来源")
    private String metaSource;

    @Schema(description = "是否使用供应商真实元数据")
    private Boolean usingVendorMeta;

    @Schema(description = "是否支持淘宝选品模式")
    private Boolean taobaoSelectionSupported;

    @Schema(description = "能力说明")
    private String capabilityDesc;

    @Schema(description = "活动入口")
    private List<CpsGoodsSquareMetaItemRespVO> activities;

    @Schema(description = "推荐热词")
    private List<CpsGoodsSquareMetaItemRespVO> hotKeywords;

    @Schema(description = "热门类目")
    private List<CpsGoodsSquareMetaItemRespVO> categories;

    @Schema(description = "排序项")
    private List<CpsGoodsSquareMetaItemRespVO> sortOptions;

    @Schema(description = "筛选项")
    private List<CpsGoodsSquareMetaItemRespVO> filterOptions;

    @Schema(description = "该供应商是否支持转链能力")
    private Boolean supportsPromotionLink;

    @Schema(description = "该供应商是否支持图片搜商品")
    private Boolean supportsImageSearch;

    @Schema(description = "该供应商是否支持真实上游榜单")
    private Boolean supportsVendorRanking;

    @Schema(description = "该供应商是否支持搜索联想词")
    private Boolean supportsSuggestions;

    @Schema(description = "热词数据来源")
    private String hotKeywordsSource;

    @Schema(description = "分类数据来源")
    private String categoriesSource;

    @Schema(description = "热词是否回退到平台预设默认值")
    private Boolean usingDefaultHotKeywords;

    @Schema(description = "分类是否回退到平台预设默认值")
    private Boolean usingDefaultCategories;

    @Schema(description = "真实支持的搜索模式列表（keyword/goods_id/link_parse/dataoke_super/dataoke_image）")
    private List<String> supportedSearchModes;

    @Schema(description = "上游API真实透传生效的筛选字段白名单")
    private List<String> supportedFilterKeys;

    @Schema(description = "仅当前页轻量二次过滤的筛选字段列表")
    private List<String> pageLocalFilterKeys;

    @Schema(description = "当前平台/供应商可用的初始货源策略列表")
    private List<CpsGoodsSquareMetaItemRespVO> initialFeedStrategies;

    @Schema(description = "默认初始货源策略（AUTO/SELECTION_THEME/VENDOR_FEED/SEED_KEYWORD）")
    private String defaultInitialStrategy;

    @Schema(description = "是否支持上游热搜词接口")
    private Boolean supportsHotKeywords;

    @Schema(description = "是否支持广度超级搜索扩展模式")
    private Boolean supportsSuperSearch;

    @Schema(description = "联想词数据来源（vendor_api/local_derived/preset）")
    private String suggestionsSource;

    @Schema(description = "榜单/频道数据来源（vendor_api/none）")
    private String rankingSource;

}
