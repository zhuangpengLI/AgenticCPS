package com.qiji.cps.module.ai.dal.mysql.skill;

import com.qiji.cps.framework.common.pojo.PageResult;
import com.qiji.cps.framework.mybatis.core.mapper.BaseMapperX;
import com.qiji.cps.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.qiji.cps.module.ai.controller.admin.skill.vo.skill.AiSkillPackagePageReqVO;
import com.qiji.cps.module.ai.dal.dataobject.skill.AiSkillPackageDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * AI 技能 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface AiSkillPackageMapper extends BaseMapperX<AiSkillPackageDO> {

    default PageResult<AiSkillPackageDO> selectPage(AiSkillPackagePageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<AiSkillPackageDO>()
                .likeIfPresent(AiSkillPackageDO::getName, reqVO.getName())
                .eqIfPresent(AiSkillPackageDO::getStatus, reqVO.getStatus())
                .orderByDesc(AiSkillPackageDO::getId));
    }

    default AiSkillPackageDO selectByName(String name) {
        return selectOne(AiSkillPackageDO::getName, name);
    }

    default List<AiSkillPackageDO> selectListByStatus(Integer status) {
        return selectList(new LambdaQueryWrapperX<AiSkillPackageDO>()
                .eq(AiSkillPackageDO::getStatus, status)
                .orderByAsc(AiSkillPackageDO::getId));
    }

}
