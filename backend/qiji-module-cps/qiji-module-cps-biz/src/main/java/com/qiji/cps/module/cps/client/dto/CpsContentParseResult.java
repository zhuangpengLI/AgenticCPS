package com.qiji.cps.module.cps.client.dto;

import lombok.Builder;
import lombok.Data;

/**
 * CPS 商品内容解析结果 DTO.
 *
 * @author CPS System
 */
@Data
@Builder
public class CpsContentParseResult {

    /**
     * 识别或所属平台编码，例如 taobao/jd/pdd/meituan 等.
     */
    private String platformCode;

    /**
     * 是否解析成功或当前内容是否被支持.
     */
    private Boolean supported;

    /**
     * 平台商品 ID.
     */
    private String goodsId;

    /**
     * 平台商品 goodsSign.
     */
    private String goodsSign;

    /**
     * 商品原始链接.
     */
    private String itemLink;

    /**
     * 优惠券链接.
     */
    private String couponLink;

    /**
     * 来源长链，例如二合一外层链接.
     */
    private String sourceLink;

    /**
     * 商品标题.
     */
    private String title;

    /**
     * 失败编码.
     */
    private String failureCode;

    /**
     * 失败原因.
     */
    private String failureReason;

    public static CpsContentParseResult unsupported(String failureCode, String failureReason) {
        return CpsContentParseResult.builder()
                .supported(false)
                .failureCode(failureCode)
                .failureReason(failureReason)
                .build();
    }

}
