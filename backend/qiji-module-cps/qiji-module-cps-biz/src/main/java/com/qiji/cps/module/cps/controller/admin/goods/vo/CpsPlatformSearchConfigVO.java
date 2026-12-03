package com.qiji.cps.module.cps.controller.admin.goods.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Schema(description = "管理后台 - CPS商品广场平台默认搜索与兜底配置 VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpsPlatformSearchConfigVO {

    @Schema(description = "平台编码", requiredMode = Schema.RequiredMode.REQUIRED, example = "pdd")
    @NotBlank(message = "平台编码不能为空")
    private String platformCode;

    @Schema(description = "默认初始货源策略（AUTO/SELECTION_THEME/VENDOR_FEED/SEED_KEYWORD）")
    private String defaultInitialStrategy;

    @Schema(description = "默认选品库主题编码")
    private String defaultThemeCode;

    @Schema(description = "默认供应商频道或榜单编码")
    private String defaultVendorChannel;

    @Schema(description = "默认推荐种子关键词列表")
    private List<String> defaultSeedKeywords;

    @Schema(description = "平台默认热搜词列表")
    private List<String> defaultHotKeywords;

    @Schema(description = "平台默认类目列表")
    private List<CpsGoodsSquareMetaItemRespVO> defaultCategories;

    @Schema(description = "状态（0停用 1启用）")
    private Integer status;

}
