package com.qiji.cps.module.cps.dal.dataobject.goods;

import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.qiji.cps.framework.tenant.core.db.TenantBaseDO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * CPS 返利商品广场搜索历史 DO
 */
@TableName("cps_goods_search_history")
@KeySequence("cps_goods_search_history_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpsGoodsSearchHistoryDO extends TenantBaseDO {

    @TableId
    private Long id;

    /**
     * 登录用户ID（服务端安全上下文注入）
     */
    private Long userId;

    /**
     * 平台编码
     */
    private String platformCode;

    /**
     * 供应商编码
     */
    private String vendorCode;

    /**
     * 搜索关键词或标准化输入
     */
    private String keyword;

    /**
     * 搜索模式（keyword / dataoke_super / dataoke_image）
     */
    private String searchMode;

    /**
     * 输入识别模式（title / goods_id / link_parse）
     */
    private String searchField;

    /**
     * 生效筛选条件快照 JSON
     */
    private String filterSnapshotJson;

    /**
     * 命中结果数
     */
    private Integer resultCount;

    /**
     * 是否产生点击或转链（0否 1是）
     */
    private Integer hasClickOrTransfer;

    /**
     * 同词搜索累计次数
     */
    private Integer searchCount;

    /**
     * 最近一次搜索时间
     */
    private LocalDateTime lastSearchTime;

}
