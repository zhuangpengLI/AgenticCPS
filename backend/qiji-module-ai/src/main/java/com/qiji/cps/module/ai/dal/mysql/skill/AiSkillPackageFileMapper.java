package com.qiji.cps.module.ai.dal.mysql.skill;

import com.qiji.cps.framework.mybatis.core.mapper.BaseMapperX;
import com.qiji.cps.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.qiji.cps.module.ai.dal.dataobject.skill.AiSkillPackageFileDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.List;

/**
 * AI 技能文件 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface AiSkillPackageFileMapper extends BaseMapperX<AiSkillPackageFileDO> {

    /**
     * 按目录优先、排序号、编号升序返回技能下的全部节点
     */
    default List<AiSkillPackageFileDO> selectListBySkillId(Long skillId) {
        return selectList(new LambdaQueryWrapperX<AiSkillPackageFileDO>()
                .eq(AiSkillPackageFileDO::getSkillId, skillId)
                .orderByAsc(AiSkillPackageFileDO::getType)
                .orderByAsc(AiSkillPackageFileDO::getSort)
                .orderByAsc(AiSkillPackageFileDO::getId));
    }

    default List<AiSkillPackageFileDO> selectListBySkillIds(Collection<Long> skillIds) {
        return selectList(AiSkillPackageFileDO::getSkillId, skillIds);
    }

    default List<AiSkillPackageFileDO> selectListBySkillIdAndParentId(Long skillId, Long parentId) {
        return selectList(AiSkillPackageFileDO::getSkillId, skillId, AiSkillPackageFileDO::getParentId, parentId);
    }

    default AiSkillPackageFileDO selectBySkillIdAndParentIdAndName(Long skillId, Long parentId, String name) {
        return selectOne(new LambdaQueryWrapperX<AiSkillPackageFileDO>()
                .eq(AiSkillPackageFileDO::getSkillId, skillId)
                .eq(AiSkillPackageFileDO::getParentId, parentId)
                .eq(AiSkillPackageFileDO::getName, name));
    }

    default int deleteBySkillId(Long skillId) {
        return delete(new LambdaQueryWrapperX<AiSkillPackageFileDO>().eq(AiSkillPackageFileDO::getSkillId, skillId));
    }

}
