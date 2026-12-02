package com.qiji.cps.module.cps.controller.app.goods.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "用户 APP - CPS商品历史价格参考 Response VO（仅读自有快照，脱敏运营字段）")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AppCpsGoodsPriceTrendRespVO {

    @Schema(description = "商品ID", example = "690257841045")
    private String goodsId;

    @Schema(description = "平台编码", example = "taobao")
    private String platformCode;

    @Schema(description = "当前券后价（元）", example = "19.00")
    private BigDecimal currentPrice;

    @Schema(description = "历史最低券后价（元）", example = "18.50")
    private BigDecimal minPrice;

    @Schema(description = "历史最低券后价时间")
    private LocalDateTime minPriceTime;

    @Schema(description = "历史最高券后价（元）", example = "29.90")
    private BigDecimal maxPrice;

    @Schema(description = "历史最高券后价时间")
    private LocalDateTime maxPriceTime;

    @Schema(description = "历史平均券后价（元）", example = "21.50")
    private BigDecimal avgPrice;

    @Schema(description = "价格变动金额（元，负为降价，正为涨价）", example = "-5.00")
    private BigDecimal priceChange;

    @Schema(description = "最近更新时间")
    private LocalDateTime lastTrackTime;

    @Schema(description = "历史价格节点列表")
    private List<PricePoint> historyList;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PricePoint {

        @Schema(description = "快照开始时间")
        private LocalDateTime snapshotTime;

        @Schema(description = "价格维持截止时间")
        private LocalDateTime endTime;

        @Schema(description = "券后价（元）")
        private BigDecimal actualPrice;

        @Schema(description = "原价（元）")
        private BigDecimal originalPrice;

        @Schema(description = "优惠券金额（元）")
        private BigDecimal couponPrice;
    }
}
