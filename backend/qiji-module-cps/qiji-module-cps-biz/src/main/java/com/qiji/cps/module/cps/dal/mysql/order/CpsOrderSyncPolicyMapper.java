package com.qiji.cps.module.cps.dal.mysql.order;

import com.qiji.cps.framework.mybatis.core.mapper.BaseMapperX;
import com.qiji.cps.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncPolicyDO;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface CpsOrderSyncPolicyMapper extends BaseMapperX<CpsOrderSyncPolicyDO> {
    default CpsOrderSyncPolicyDO find(String platform, String vendor) {
        return selectOne(new LambdaQueryWrapperX<CpsOrderSyncPolicyDO>()
                .eq(CpsOrderSyncPolicyDO::getPlatformCode, platform)
                .eq(CpsOrderSyncPolicyDO::getVendorCode, vendor).eq(CpsOrderSyncPolicyDO::getOrderScene, 0));
    }
    default List<CpsOrderSyncPolicyDO> enabled() {
        return selectList(new LambdaQueryWrapperX<CpsOrderSyncPolicyDO>().eq(CpsOrderSyncPolicyDO::getEnabled, true));
    }
    default CpsOrderSyncPolicyDO lock(Long id) {
        return selectOne(new LambdaQueryWrapperX<CpsOrderSyncPolicyDO>().eq(CpsOrderSyncPolicyDO::getId, id).last("FOR UPDATE"));
    }
}
