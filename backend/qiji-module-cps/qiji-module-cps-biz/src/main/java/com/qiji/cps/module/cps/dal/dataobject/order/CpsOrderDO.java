package com.qiji.cps.module.cps.dal.dataobject.order;

import com.qiji.cps.framework.tenant.core.db.TenantBaseDO;
import com.qiji.cps.module.cps.enums.CpsFreezeStatusEnum;
import com.qiji.cps.module.cps.enums.CpsOrderStatusEnum;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * CPS订单 DO
 *
 * @author CPS System
 */
@TableName("cps_order")
@KeySequence("cps_order_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpsOrderDO extends TenantBaseDO {

    /**
     * 主键ID
     */
    @TableId
    private Long id;
    /**
     * 平台编码
     */
    private String platformCode;
    /** 订单来源供应商；不得从供应商切换后的默认配置推断历史来源。 */
    private String vendorCode;
    /** 平台快照的业务更新时间，用于拒绝陈旧回调和拉单快照。 */
    private LocalDateTime platformUpdateTime;
    private LocalDateTime platformOrderTime;
    private String syncReviewReason;
    /** BOUND / UNATTRIBUTED / CONFLICT / REJECTED，冲突会阻断自动结算。 */
    private String attributionStatus;
    private String attributionFailureReason;
    private LocalDateTime attributionNextRetryTime;
    private Integer attributionRetryCount;
    /** 平台返回的明细累计净退款/退佣，整数分；撤销后可下降。 */
    private Long refundAmountCent;
    private Long refundCommissionCent;
    private String refundStatus;
    private LocalDateTime refundUpdateTime;
    private String refundFailureReason;
    /**
     * 平台订单号
     */
    private String platformOrderId;
    /**
     * 父订单号
     */
    private String parentOrderId;
    /**
     * 会员ID（归因后）
     */
    private Long memberId;
    /**
     * 会员昵称
     */
    private String memberNickname;
    /**
     * 商品ID
     */
    private String itemId;
    /**
     * 商品标题
     */
    private String itemTitle;
    /**
     * 商品主图
     */
    private String itemPic;
    /**
     * 商品原价
     */
    private BigDecimal itemPrice;
    /**
     * 券后价
     */
    private BigDecimal finalPrice;
    /**
     * 优惠券金额
     */
    private BigDecimal couponAmount;
    /**
     * 佣金比例（万分比）
     */
    private BigDecimal commissionRate;
    /**
     * 预估佣金金额
     */
    private BigDecimal commissionAmount;
    /**
     * 预估返利金额
     */
    private BigDecimal estimateRebate;
    /**
     * 实际返利金额
     */
    private BigDecimal realRebate;
    /**
     * 推广位ID
     */
    private String adzoneId;
    /**
     * 外部追踪参数
     */
    private String externalInfo;
    /**
     * 淘宝会员运营ID
     */
    private String specialId;
    /**
     * 淘宝渠道关系ID
     */
    private String relationId;
    /**
     * 淘宝订单场景（1-常规订单，2-渠道订单，3-会员运营订单）
     */
    private Integer orderScene;
    /**
     * 会员归因来源（specialId/relationId/externalId/adzone/transferRecord）
     */
    private String attributionSource;
    /**
     * 订单状态
     *
     * 枚举 {@link CpsOrderStatusEnum}
     */
    private String orderStatus;
    /**
     * 同步时间
     */
    private LocalDateTime syncTime;
    /**
     * 结算时间
     */
    private LocalDateTime settleTime;
    /**
     * 返利入账时间
     */
    private LocalDateTime rebateTime;
    /**
     * 退款时间
     */
    private LocalDateTime refundTime;
    /**
     * 确认收货时间
     */
    private LocalDateTime confirmReceiptTime;
    /**
     * 返利冻结状态
     *
     * 枚举 {@link CpsFreezeStatusEnum}
     */
    private String rebateFreezeStatus;
    /**
     * 计划解冻时间
     */
    private LocalDateTime planUnfreezeTime;
    /**
     * 实际解冻时间
     */
    private LocalDateTime actualUnfreezeTime;
    /**
     * 平台确认时间
     */
    private LocalDateTime platformConfirmTime;
    /**
     * 同步重试次数
     */
    private Integer retryCount;
    /**
     * 最后同步错误信息
     */
    private String lastSyncError;
    /**
     * 最后同步结果
     */
    private String lastSyncResult;
    /**
     * 最近一次平台原始状态摘要
     */
    private String rawPlatformStatusSummary;
    /**
     * 订单状态乐观锁版本号
     */
    private Integer statusVersion;
    /** 返利结算重试次数，用于公平调度永久待处理订单 */
    private Integer rebateSettleRetryCount;
    /** 下次允许尝试返利结算的时间 */
    private LocalDateTime rebateSettleNextRetryTime;
    /** 最近一次返利结算待处理或失败原因 */
    private String rebateSettleLastError;

}
