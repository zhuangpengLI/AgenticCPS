package com.qiji.cps.module.cps.client.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpsGoodsSelectionOption {

    private String value;

    private String label;

    private String tag;

    private String imageUrl;

    private String description;

    /**
     * 父级目录ID（一级类目为空）
     */
    private String parentId;

    /**
     * 类目层级（1=一级，2=二级）
     */
    private Integer level;

    /**
     * 筛选查询语义：cid / subcid / keyword
     */
    private String queryType;

    /**
     * 可选分组名（如好单库二级分组 next_name）
     */
    private String groupName;

    /**
     * 下级子分类列表
     */
    private List<CpsGoodsSelectionOption> children;

    public static CpsGoodsSelectionOption of(String value, String label) {
        return CpsGoodsSelectionOption.builder()
                .value(value)
                .label(label)
                .build();
    }

}
