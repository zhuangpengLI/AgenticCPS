package com.qiji.cps.module.cps.controller.admin.goods.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "管理后台 - CPS商品广场无关键词初始推荐流 Request VO")
@Data
public class CpsGoodsSquareInitialFeedReqVO {

    @Schema(description = "平台编码", example = "taobao")
    private String platformCode = "taobao";

    @Schema(description = "供应商编码（为空表示自动路由）")
    private String vendorCode;

    @Schema(description = "初始货源策略（AUTO / SELECTION_THEME / VENDOR_FEED / SEED_KEYWORD）")
    private String feedStrategy = "AUTO";

    @Schema(description = "指定选品库主题编码（feedStrategy=SELECTION_THEME 时生效）")
    private String themeCode;

    @Schema(description = "指定供应商频道或榜单编码（feedStrategy=VENDOR_FEED 时生效）")
    private String channelCode;

    @Schema(description = "类目ID")
    private String categoryId;

    @Schema(description = "二级类目ID（如大淘客 subcid / 京东 cid2）")
    private String subCategoryId;

    @Schema(description = "已选类目或子类目名称")
    private String categoryName;

    @Schema(description = "排序方式")
    private Integer sortType;

    @Schema(description = "页码")
    @Min(value = 1, message = "页码最小值为 1")
    private Integer pageNo = 1;

    @Schema(description = "下一页游标（如好单库 min_id）")
    private String pageId;

    @Schema(description = "每页大小")
    @Min(value = 1, message = "每页大小最小值为 1")
    @Max(value = 100, message = "每页大小最大值为 100")
    private Integer pageSize = 20;

    @Schema(description = "最低券后价")
    private BigDecimal priceLowerLimit;

    @Schema(description = "最高券后价")
    private BigDecimal priceUpperLimit;

    @Schema(description = "是否只看有券（1是 0全部）")
    private Integer hasCoupon;

    @Schema(description = "最低佣金比例")
    private BigDecimal minCommissionRate;

    @Schema(description = "最低预估佣金")
    private BigDecimal minCommissionAmount;

    @Schema(description = "最低月销量")
    private Long minMonthSales;

    @Schema(description = "最低券额")
    private BigDecimal couponAmountMin;

    @Schema(description = "最高券额")
    private BigDecimal couponPriceUpperLimit;

    @Schema(description = "是否只看天猫")
    private Boolean tmallOnly;

    @Schema(description = "是否只看品牌")
    private Boolean brandOnly;

    @Schema(description = "店铺类型")
    private String shopType;

    @Schema(description = "商品表现")
    private String goodsPerformance;

}
