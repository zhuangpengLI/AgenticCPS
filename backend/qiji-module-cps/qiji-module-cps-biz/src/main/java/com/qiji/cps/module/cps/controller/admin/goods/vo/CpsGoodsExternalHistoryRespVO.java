package com.qiji.cps.module.cps.controller.admin.goods.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Schema(description = "管理后台 - CPS商品外部历史参考 Response VO（仅运营参考，不参与结算）")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpsGoodsExternalHistoryRespVO {

    @Schema(description = "外部历史参考总开关是否开启")
    private Boolean enabled;

    @Schema(description = "当前商品平台是否支持外部历史参考")
    private Boolean supported;

    @Schema(description = "当前请求是否成功获取到有效外部历史数据")
    private Boolean available;

    @Schema(description = "提供方编码", example = "haodanku")
    private String providerCode;

    @Schema(description = "提供方展示名称", example = "好单库")
    private String providerName;

    @Schema(description = "平台编码", example = "taobao")
    private String platformCode;

    @Schema(description = "商品ID", example = "690257841045")
    private String goodsId;

    @Schema(description = "是否命中缓存")
    private Boolean fromCache;

    @Schema(description = "数据采集/缓存时间")
    private LocalDateTime cachedAt;

    @Schema(description = "不可用或降级提示信息")
    private String degradedMessage;

    @Schema(description = "历史数据走势（按日期升序）")
    @Builder.Default
    private List<TrendPoint> trendList = Collections.emptyList();

    @Schema(description = "历史推广最佳汇总")
    @Builder.Default
    private List<BestStat> bestStatList = Collections.emptyList();

    @Schema(description = "历史推广方案记录")
    @Builder.Default
    private List<PromotionRecord> promotionList = Collections.emptyList();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TrendPoint {

        @Schema(description = "日期", example = "2026-12-01")
        private String date;

        @Schema(description = "日销量", example = "1050")
        private Long dailySales;

        @Schema(description = "佣金比例（%）", example = "30.00")
        private BigDecimal commissionRate;

        @Schema(description = "券后价（元）", example = "19.00")
        private BigDecimal actualPrice;

        @Schema(description = "优惠券金额（元）", example = "48.00")
        private BigDecimal couponPrice;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BestStat {

        @Schema(description = "指标标题", example = "最低券后价")
        private String title;

        @Schema(description = "日期", example = "2026-11-30")
        private String day;

        @Schema(description = "券后价（元）", example = "19.00")
        private BigDecimal actualPrice;

        @Schema(description = "优惠券金额（元）", example = "48.00")
        private BigDecimal couponPrice;

        @Schema(description = "佣金比例（%）", example = "30.00")
        private BigDecimal commissionRate;

        @Schema(description = "当日销量（可能为 --）", example = "1050")
        private String dailySales;

        @Schema(description = "传播渠道数", example = "3")
        private Integer sourceCount;

        @Schema(description = "指标标识", example = "min_final_price")
        private String tag;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PromotionRecord {

        @Schema(description = "推广日期", example = "2026-11-30")
        private String date;

        @Schema(description = "星期", example = "星期一")
        private String week;

        @Schema(description = "券后价（元）", example = "19.00")
        private BigDecimal actualPrice;

        @Schema(description = "优惠券金额（元）", example = "48.00")
        private BigDecimal couponPrice;

        @Schema(description = "佣金比例（%）", example = "30.00")
        private BigDecimal commissionRate;

        @Schema(description = "预估佣金（元）", example = "5.70")
        private BigDecimal commissionAmount;

        @Schema(description = "日销量", example = "1050")
        private Long dailySales;

        @Schema(description = "月销量", example = "10000")
        private Long monthSales;

        @Schema(description = "推广文案")
        private String content;

        @Schema(description = "渠道传播统计（qq/wechat/hdk/dtk/sina）")
        @Builder.Default
        private Map<String, Integer> channelCounts = Collections.emptyMap();
    }
}
