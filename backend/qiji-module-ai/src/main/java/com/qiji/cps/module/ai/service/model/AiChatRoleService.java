package com.qiji.cps.module.ai.service.model;

import com.qiji.cps.framework.common.pojo.PageResult;
import com.qiji.cps.module.ai.controller.admin.model.vo.chatRole.AiChatRolePageReqVO;
import com.qiji.cps.module.ai.controller.admin.model.vo.chatRole.AiChatRoleSaveMyReqVO;
import com.qiji.cps.module.ai.controller.admin.model.vo.chatRole.AiChatRoleSaveReqVO;
import com.qiji.cps.module.ai.dal.dataobject.model.AiChatRoleDO;
import jakarta.validation.Valid;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import static com.qiji.cps.framework.common.util.collection.CollectionUtils.convertMap;

/**
 * AI 聊天角色 Service 接口
 *
 * @author fansili
 */
public interface AiChatRoleService {

    /**
     * 创建聊天角色
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createChatRole(@Valid AiChatRoleSaveReqVO createReqVO);

    /**
     * 创建【我的】聊天角色
     *
     * @param createReqVO 创建信息
     * @param userId      用户编号
     * @return 编号
     */
    Long createChatRoleMy(AiChatRoleSaveMyReqVO createReqVO, Long userId);

    /**
     * 更新聊天角色
     *
     * @param updateReqVO 更新信息
     */
    void updateChatRole(@Valid AiChatRoleSaveReqVO updateReqVO);

    /**
     * 创建【我的】聊天角色
     *
     * @param updateReqVO 更新信息
     * @param userId      用户编号
     */
    void updateChatRoleMy(AiChatRoleSaveMyReqVO updateReqVO, Long userId);

    /**
     * 删除聊天角色
     *
     * @param id 编号
     */
    void deleteChatRole(Long id);

    /**
     * 删除【我的】聊天角色
     *
     * @param id     编号
     * @param userId 用户编号
     */
    void deleteChatRoleMy(Long id, Long userId);

    /**
     * 获得聊天角色
     *
     * @param id 编号
     * @return AI 聊天角色
     */
    AiChatRoleDO getChatRole(Long id);

    /**
     * 获得聊天角色列表
     *
     * @param ids 编号数组
     * @return 聊天角色列表
     */
    List<AiChatRoleDO> getChatRoleList(Collection<Long> ids);

    default Map<Long, AiChatRoleDO> getChatRoleMap(Collection<Long> ids) {
        return convertMap(getChatRoleList(ids), AiChatRoleDO::getId);
    }

    /**
     * 校验聊天角色是否合法
     *
     * @param id 角色编号
     */
    AiChatRoleDO validateChatRole(Long id);

    /**
     * 获得会员可使用的聊天角色列表。
     *
     * @return 聊天角色列表
     */
    List<AiChatRoleDO> getMemberEnabledChatRoleList();

    /**
     * 获得会员默认聊天角色，按角色排序优先级选择。
     *
     * @return 默认聊天角色
     */
    AiChatRoleDO getDefaultMemberChatRole();

    /**
     * 校验聊天角色是否允许会员使用。
     *
     * @param id 角色编号
     * @return 聊天角色
     */
    AiChatRoleDO validateMemberEnabledChatRole(Long id);

    /**
     * 获得聊天角色分页
     *
     * @param pageReqVO 分页查询
     * @return 聊天角色分页
     */
    PageResult<AiChatRoleDO> getChatRolePage(AiChatRolePageReqVO pageReqVO);

    /**
     * 获得【我的】聊天角色分页
     *
     * @param pageReqVO 分页查询
     * @param userId    用户编号
     * @return 聊天角色分页
     */
    PageResult<AiChatRoleDO> getChatRoleMyPage(AiChatRolePageReqVO pageReqVO, Long userId);

    /**
     * 获得聊天角色的分类列表
     *
     * @return 分类列表
     */
    List<String> getChatRoleCategoryList();

    /**
     * 根据名字获得聊天角色
     *
     * @param name 名字
     * @return 聊天角色列表
     */
    List<AiChatRoleDO> getChatRoleListByName(String name);

    List<AiChatRoleDO> getChatRoleListByPackageSkillIds(Collection<Long> packageSkillIds);

    /**
     * 获得可在聊天框选择的已发布公开角色。
     *
     * <p>角色是聊天配置的唯一入口，不再区分独立的“预设”概念。</p>
     */
    List<AiChatRoleDO> getPublishedChatRoleList();

    /**
     * @deprecated 使用 {@link #getPublishedChatRoleList()}。保留旧入口以兼容已发布的客户端。
     */
    @Deprecated
    default List<AiChatRoleDO> getPresetList() {
        return getPublishedChatRoleList();
    }

    List<com.qiji.cps.module.ai.dal.dataobject.model.AiChatRoleVersionDO> getVersionHistory(Long roleId, Long userId);

}
