package com.qiji.cps.module.cps.dal.dataobject.order;

import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.qiji.cps.framework.tenant.core.db.TenantBaseDO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * CPS order synchronization checkpoint.
 * Update complete loaded entities: nullable continuation fields must be written as SQL NULL on completion.
 */
@TableName("cps_order_sync_checkpoint")
@KeySequence("cps_order_sync_checkpoint_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpsOrderSyncCheckpointDO extends TenantBaseDO {

    @TableId
    private Long id;
    private String platformCode;
    private String vendorCode;
    private Integer orderScene;
    private String queryType;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String paginationMode;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String nextCursor;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer nextPageNo;
    private LocalDateTime watermarkTime;
    /** Fixed lower bound of the in-flight request; independent of the last committed watermark. */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime queryStartTime;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime queryEndTime;
    private String lastSyncStatus;
    private Integer lastSuccessCount;
    private Integer lastFailureCount;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String failureSummary;
    @Version
    private Integer version;
}
