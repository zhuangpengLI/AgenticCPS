package com.qiji.cps.module.cps.client.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

/**
 * CPS 推广链接生成结果 DTO（平台无关）
 *
 * @author CPS System
 */
@Data
@Builder
public class CpsPromotionLinkResult {

    /**
     * 推广短链接（优先返回）
     */
    private String shortUrl;

    /**
     * 推广长链接
     */
    private String longUrl;

    /**
     * 淘口令（淘宝专用）
     */
    private String tpwd;

    /**
     * 移动端链接（拼多多专用）
     */
    private String mobileUrl;

    /**
     * 券后价（元）
     */
    private BigDecimal actualPrice;

    /**
     * 佣金比例（百分比）
     */
    private BigDecimal commissionRate;

    /**
     * 预估佣金（元）
     */
    private BigDecimal commissionAmount;

    /**
     * 优惠券信息描述
     */
    private String couponInfo;

    /**
     * 供应商特有扩展字段，保留标准对象未覆盖的信息。
     */
    private Map<String, Object> extraFields;

    /**
     * 供应商原始响应片段，便于排查真实接口差异。
     */
    private String rawPayload;

    /**
     * 请求或初始解析的供应商编码
     */
    private String requestedVendorCode;

    /**
     * 实际生成链接的供应商编码
     */
    private String actualVendorCode;

    /**
     * 实际使用的推广位 ID
     */
    private String actualAdzoneId;

    /**
     * 路由执行模式：STRICT（严格指定）/ AUTO（自动路由）
     */
    private String routeMode;

    /**
     * 是否发生了备用供应商回退
     */
    private Boolean fallbackUsed;

    /**
     * 回退原因说明
     */
    private String fallbackReason;

    /**
     * 若转链服务已写入 GOODS_TRACKING 归因转链记录，则回填该记录 ID，避免上层重复落库。
     */
    private Long attributionRecordId;

    /**
     * 是否包含至少一种有效的推广物料（短链/长链/淘口令/移动链）。
     */
    public boolean hasPromotionMaterial() {
        return (shortUrl != null && !shortUrl.isBlank())
                || (longUrl != null && !longUrl.isBlank())
                || (tpwd != null && !tpwd.isBlank())
                || (mobileUrl != null && !mobileUrl.isBlank());
    }

}
