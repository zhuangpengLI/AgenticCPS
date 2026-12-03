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

/**
 * CPS 商品广场平台默认搜索与兜底配置 DO
 */
@TableName("cps_platform_search_config")
@KeySequence("cps_platform_search_config_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpsPlatformSearchConfigDO extends TenantBaseDO {

    @TableId
    private Long id;

    /**
     * 平台编码
     */
    private String platformCode;

    /**
     * 默认初始货源策略（AUTO / SELECTION_THEME / VENDOR_FEED / SEED_KEYWORD）
     */
    private String defaultInitialStrategy;

    /**
     * 默认选品库主题编码
     */
    private String defaultThemeCode;

    /**
     * 默认供应商频道或榜单编码
     */
    private String defaultVendorChannel;

    /**
     * 默认推荐种子关键词 JSON 数组
     */
    private String defaultSeedKeywordsJson;

    /**
     * 平台默认热搜词 JSON 数组
     */
    private String defaultHotKeywordsJson;

    /**
     * 平台默认类目配置 JSON 数组
     */
    private String defaultCategoriesJson;

    /**
     * 状态（0停用 1启用）
     */
    private Integer status;

}
