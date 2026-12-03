package com.qiji.cps.module.cps.dal.mysql.goods;

import com.qiji.cps.framework.mybatis.core.mapper.BaseMapperX;
import com.qiji.cps.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.qiji.cps.module.cps.dal.dataobject.goods.CpsGoodsSearchHistoryDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * CPS 返利商品广场搜索历史 Mapper
 */
@Mapper
public interface CpsGoodsSearchHistoryMapper extends BaseMapperX<CpsGoodsSearchHistoryDO> {

    default CpsGoodsSearchHistoryDO selectByUserPlatformKeyword(Long userId, String platformCode, String keyword) {
        return selectOne(new LambdaQueryWrapperX<CpsGoodsSearchHistoryDO>()
                .eq(CpsGoodsSearchHistoryDO::getUserId, userId)
                .eq(CpsGoodsSearchHistoryDO::getPlatformCode, platformCode)
                .eq(CpsGoodsSearchHistoryDO::getKeyword, keyword)
                .last("LIMIT 1"));
    }

    default List<CpsGoodsSearchHistoryDO> selectRecentByUser(Long userId, String platformCode, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 50));
        return selectList(new LambdaQueryWrapperX<CpsGoodsSearchHistoryDO>()
                .eq(CpsGoodsSearchHistoryDO::getUserId, userId)
                .eqIfPresent(CpsGoodsSearchHistoryDO::getPlatformCode, StringUtils.hasText(platformCode) ? platformCode : null)
                .orderByDesc(CpsGoodsSearchHistoryDO::getLastSearchTime)
                .orderByDesc(CpsGoodsSearchHistoryDO::getId)
                .last("LIMIT " + safeLimit));
    }

    default List<CpsGoodsSearchHistoryDO> selectRecentByPlatform(String platformCode, LocalDateTime since, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 100));
        return selectList(new LambdaQueryWrapperX<CpsGoodsSearchHistoryDO>()
                .eqIfPresent(CpsGoodsSearchHistoryDO::getPlatformCode, StringUtils.hasText(platformCode) ? platformCode : null)
                .geIfPresent(CpsGoodsSearchHistoryDO::getLastSearchTime, since)
                .orderByDesc(CpsGoodsSearchHistoryDO::getSearchCount)
                .orderByDesc(CpsGoodsSearchHistoryDO::getLastSearchTime)
                .last("LIMIT " + safeLimit));
    }

    default int deleteByIdAndUserId(Long id, Long userId) {
        return delete(new LambdaQueryWrapperX<CpsGoodsSearchHistoryDO>()
                .eq(CpsGoodsSearchHistoryDO::getId, id)
                .eq(CpsGoodsSearchHistoryDO::getUserId, userId));
    }

    default int deleteByUserAndPlatform(Long userId, String platformCode) {
        return delete(new LambdaQueryWrapperX<CpsGoodsSearchHistoryDO>()
                .eq(CpsGoodsSearchHistoryDO::getUserId, userId)
                .eqIfPresent(CpsGoodsSearchHistoryDO::getPlatformCode, StringUtils.hasText(platformCode) ? platformCode : null));
    }

}
