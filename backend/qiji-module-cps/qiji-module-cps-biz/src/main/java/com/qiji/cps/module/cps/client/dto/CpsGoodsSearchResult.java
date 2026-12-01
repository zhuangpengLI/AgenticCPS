package com.qiji.cps.module.cps.client.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * CPS 商品搜索结果 DTO（分页结果）
 *
 * @author CPS System
 */
@Data
@Builder
public class CpsGoodsSearchResult {

    /**
     * 商品列表
     */
    private List<CpsGoodsItem> list;

    /**
     * 总数量（部分平台不支持，返回-1）
     */
    private Long total;

    /**
     * 下一页标识（部分平台使用游标翻页）
     */
    private String nextPageId;

    /**
     * 当前页码
     */
    private Integer pageNo;

    /**
     * 每页大小
     */
    private Integer pageSize;

    /**
     * 请求或初始解析的供应商编码
     */
    private String requestedVendorCode;

    /**
     * 实际执行并返回结果的供应商编码
     */
    private String actualVendorCode;

    /**
     * 路由执行模式：STRICT（严格指定）/ AUTO（自动路由）
     */
    private String routeMode;

    /**
     * 是否发生了备用供应商回退
     */
    private Boolean fallbackUsed;

    /**
     * 发生回退或空结果降级的原因说明
     */
    private String fallbackReason;

}
