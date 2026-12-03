package com.qiji.cps.module.cps.controller.admin.goods.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - CPS商品广场搜索历史 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpsGoodsSearchHistoryRespVO {

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "平台编码")
    private String platformCode;

    @Schema(description = "供应商编码")
    private String vendorCode;

    @Schema(description = "搜索关键词")
    private String keyword;

    @Schema(description = "搜索模式")
    private String searchMode;

    @Schema(description = "输入识别模式")
    private String searchField;

    @Schema(description = "命中结果数")
    private Integer resultCount;

    @Schema(description = "搜索累计次数")
    private Integer searchCount;

    @Schema(description = "是否产生点击或转链")
    private Boolean hasClickOrTransfer;

    @Schema(description = "最近搜索时间")
    private LocalDateTime lastSearchTime;

}
