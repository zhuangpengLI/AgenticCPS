package com.qiji.cps.module.cps.controller.admin.goods.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Schema(description = "管理后台 - CPS商品广场 AI 智能选品推荐 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpsGoodsSquareAiRecommendRespVO {

    @Schema(description = "平台编码")
    private String platformCode;

    @Schema(description = "供应商编码")
    private String vendorCode;

    @Schema(description = "推荐来源：ai / rule_fallback")
    private String source;

    @Schema(description = "降级原因（仅 rule_fallback 时提供，用于观测）")
    private String degradedReason;

    @Schema(description = "生成时间")
    private LocalDateTime generatedAt;

    @Schema(description = "推荐搜索关键词列表")
    @Builder.Default
    private List<RecommendedKeyword> recommendedKeywords = Collections.emptyList();

    @Schema(description = "推荐筛选配方列表（已按当前平台/供应商能力裁剪）")
    @Builder.Default
    private List<RecommendedFilterPreset> recommendedFilterPresets = Collections.emptyList();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RecommendedKeyword {
        @Schema(description = "推荐搜索词")
        private String keyword;

        @Schema(description = "简短依据标签（如：常搜 / 高转化类目 / 复购潜力 / 热门选品）")
        private String reasonTag;

        @Schema(description = "详细推荐理由")
        private String reasonDesc;

        @Schema(description = "推荐置信度 0~1")
        private Double confidence;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RecommendedFilterPreset {
        @Schema(description = "配方标题（如：常买价位 · ¥19-69 + 有券）")
        private String title;

        @Schema(description = "推荐依据说明")
        private String reasonDesc;

        @Schema(description = "可直接套用的筛选条件映射（已做能力白名单裁剪）")
        private Map<String, Object> filters;

        @Schema(description = "生效条件标签摘要")
        private List<String> summaryTags;
    }

}
