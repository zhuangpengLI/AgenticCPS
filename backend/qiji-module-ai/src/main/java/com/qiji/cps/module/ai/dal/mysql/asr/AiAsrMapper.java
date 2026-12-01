package com.qiji.cps.module.ai.dal.mysql.asr;

import com.qiji.cps.framework.common.pojo.PageParam;
import com.qiji.cps.framework.common.pojo.PageResult;
import com.qiji.cps.framework.mybatis.core.mapper.BaseMapperX;
import com.qiji.cps.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.qiji.cps.module.ai.controller.admin.asr.vo.AiAsrPageReqVO;
import com.qiji.cps.module.ai.dal.dataobject.asr.AiAsrDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 语音识别 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface AiAsrMapper extends BaseMapperX<AiAsrDO> {

    default PageResult<AiAsrDO> selectPage(AiAsrPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<AiAsrDO>()
                .eqIfPresent(AiAsrDO::getUserId, reqVO.getUserId())
                .eqIfPresent(AiAsrDO::getPlatform, reqVO.getPlatform())
                .eqIfPresent(AiAsrDO::getStatus, reqVO.getStatus())
                .likeIfPresent(AiAsrDO::getFileName, reqVO.getFileName())
                .betweenIfPresent(AiAsrDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(AiAsrDO::getId));
    }

    default PageResult<AiAsrDO> selectPageByUserId(Long userId, PageParam reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<AiAsrDO>()
                .eq(AiAsrDO::getUserId, userId)
                .orderByDesc(AiAsrDO::getId));
    }

}
