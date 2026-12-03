package com.qiji.cps.module.cps.controller.admin.goods.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Schema(description = "管理后台 - CPS商品广场选品元数据项 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpsGoodsSquareMetaItemRespVO {

    @Schema(description = "选项值")
    private String value;

    @Schema(description = "展示名称")
    private String label;

    @Schema(description = "标签")
    private String tag;

    @Schema(description = "图片地址")
    private String imageUrl;

    @Schema(description = "描述")
    private String description;

    @Schema(description = "父级目录ID")
    private String parentId;

    @Schema(description = "类目层级（1=一级，2=二级）")
    private Integer level;

    @Schema(description = "查询语义（cid / subcid / keyword）")
    private String queryType;

    @Schema(description = "分组名称（如好单库 next_name）")
    private String groupName;

    @Schema(description = "子分类列表")
    private List<CpsGoodsSquareMetaItemRespVO> children;

}
