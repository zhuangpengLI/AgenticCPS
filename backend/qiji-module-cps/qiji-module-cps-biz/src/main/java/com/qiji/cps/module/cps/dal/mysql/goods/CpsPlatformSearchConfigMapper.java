package com.qiji.cps.module.cps.dal.mysql.goods;

import com.qiji.cps.framework.mybatis.core.mapper.BaseMapperX;
import com.qiji.cps.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.qiji.cps.module.cps.dal.dataobject.goods.CpsPlatformSearchConfigDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * CPS 商品广场平台默认搜索与兜底配置 Mapper
 */
@Mapper
public interface CpsPlatformSearchConfigMapper extends BaseMapperX<CpsPlatformSearchConfigDO> {

    default CpsPlatformSearchConfigDO selectByPlatformCode(String platformCode) {
        return selectOne(new LambdaQueryWrapperX<CpsPlatformSearchConfigDO>()
                .eq(CpsPlatformSearchConfigDO::getPlatformCode, platformCode)
                .last("LIMIT 1"));
    }

}
