package com.qiji.cps.module.cps.controller.admin.goods.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Schema(description = "管理后台 - CPS商品广场搜索 Response VO")
@Data
@Builder
public class CpsGoodsSquareSearchRespVO {

    @Schema(description = "商品列表")
    private List<CpsGoodsSquareGoodsRespVO> list;

    @Schema(description = "总数；平台不支持时返回当前页数量")
    private Long total;

    @Schema(description = "下一页游标")
    private String nextPageId;

    @Schema(description = "页码")
    private Integer pageNo;

    @Schema(description = "每页大小")
    private Integer pageSize;

    @Schema(description = "请求的供应商编码（空表示自动路由）")
    private String requestedVendorCode;

    @Schema(description = "实际执行并返回结果的供应商编码")
    private String actualVendorCode;

    @Schema(description = "路由模式：STRICT / AUTO / LOCAL_THEME")
    private String routeMode;

    @Schema(description = "是否发生备用供应商回退")
    private Boolean fallbackUsed;

    @Schema(description = "回退或降级原因")
    private String fallbackReason;

}
