package com.qiji.cps.module.cps.dal.dataobject.rebate;

import com.qiji.cps.framework.tenant.core.db.TenantBaseDO;
import com.qiji.cps.module.cps.enums.CpsRebateStatusEnum;
import com.qiji.cps.module.cps.enums.CpsRebateTypeEnum;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.math.BigDecimal;

/**
 * CPS返利记录 DO
 *
 * @author CPS System
 */
@TableName("cps_rebate_record")
@KeySequence("cps_rebate_record_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpsRebateRecordDO extends TenantBaseDO {

    /**
     * 主键ID
     */
    @TableId
    private Long id;
    /**
     * 会员ID
     */
    private Long memberId;
    /**
     * 会员昵称，仅用于管理端展示
     */
    @TableField(exist = false)
    private String memberNickname;
    /**
     * 订单ID
     */
    private Long orderId;
    /**
     * 平台编码
     */
    private String platformCode;
    /**
     * 平台订单号
     */
    private String platformOrderId;
    /**
     * 商品ID
     */
    private String itemId;
    /**
     * 商品标题
     */
    private String itemTitle;
    /**
     * 订单金额
     */
    private BigDecimal orderAmount;
    /**
     * 可分配佣金
     */
    private BigDecimal commissionAmount;
    /**
     * 返利比例
     */
    private BigDecimal rebateRate;
    /**
     * 返利金额
     */
    private BigDecimal rebateAmount;
    /** 结算时命中的返利配置ID快照 */
    private Long rebateConfigId;
    /** 结算时会员等级快照 */
    private Long memberLevelIdSnapshot;
    /** 结算结果整数分快照 */
    private Long rebateAmountCent;
    /** 业务幂等键 */
    private String idempotencyKey;
    /**
     * 返利类型
     *
     * 枚举 {@link CpsRebateTypeEnum}
     */
    private String rebateType;
    /**
     * 分账角色
     *
     * 枚举 {@link com.qiji.cps.module.cps.enums.CpsSplitRoleEnum}
     */
    // Refunds are event rows, not a second SELF allocation. Explicit NULL preserves
    // the original allocation unique key while allowing multiple refund deltas.
    @TableField(insertStrategy = com.baomidou.mybatisplus.annotation.FieldStrategy.ALWAYS)
    private String splitRole;
    /**
     * 产生订单的消费者/出单会员ID
     */
    private Long sourceMemberId;
    /**
     * 匹配的分账规则ID
     */
    private Long splitRuleId;
    /**
     * 分账规则与参数快照JSON
     */
    private String splitRuleSnapshot;
    /**
     * 返利状态
     *
     * 枚举 {@link CpsRebateStatusEnum}
     */
    private String rebateStatus;
    /**
     * 前序返利ID（扣回时关联）
     */
    private Long precedingRebateId;
    /**
     * 关联的冻结记录ID
     */
    private Long freezeRecordId;
    /**
     * 备注
     */
    private String remark;

}
