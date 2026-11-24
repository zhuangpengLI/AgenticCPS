package com.qiji.cps.module.ai.controller.admin.skill;

import com.qiji.cps.framework.common.pojo.CommonResult;
import com.qiji.cps.framework.test.core.ut.BaseMockitoUnitTest;
import com.qiji.cps.module.ai.controller.admin.skill.vo.skill.AiSkillPackageRespVO;
import com.qiji.cps.module.ai.dal.dataobject.model.AiChatRoleDO;
import com.qiji.cps.module.ai.dal.dataobject.skill.AiSkillPackageDO;
import com.qiji.cps.module.ai.service.model.AiChatRoleService;
import com.qiji.cps.module.ai.service.skill.AiSkillPackageFileService;
import com.qiji.cps.module.ai.service.skill.AiSkillPackageService;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.Arrays;

import static java.util.Collections.singletonList;
import static java.util.Collections.singletonMap;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * {@link AiSkillPackageController} 的单元测试类
 *
 * @author 芋道源码
 */
public class AiSkillPackageControllerTest extends BaseMockitoUnitTest {

    @InjectMocks
    private AiSkillPackageController skillController;

    @Mock
    private AiSkillPackageService skillService;
    @Mock
    private AiSkillPackageFileService skillFileService;
    @Mock
    private AiChatRoleService chatRoleService;

    @Test
    public void testGetSkill_fillFileCountAndRoleNames() {
        // mock 方法：技能 5 被角色 1、2 引用，角色 3 引用其它技能
        when(skillService.getSkill(5L)).thenReturn(new AiSkillPackageDO().setId(5L).setName("order-analysis"));
        when(skillFileService.getSkillFileCountMap(singletonList(5L))).thenReturn(singletonMap(5L, 4));
        when(chatRoleService.getChatRoleListByPackageSkillIds(singletonList(5L))).thenReturn(Arrays.asList(
                new AiChatRoleDO().setId(1L).setName("客服").setPackageSkillIds(singletonList(5L)),
                new AiChatRoleDO().setId(2L).setName("分析师").setPackageSkillIds(Arrays.asList(6L, 5L)),
                new AiChatRoleDO().setId(3L).setName("其它").setPackageSkillIds(singletonList(6L))));

        // 调用
        CommonResult<AiSkillPackageRespVO> result = skillController.getSkill(5L);
        // 断言：与分页一致，回填文件数量、引用的角色
        assertTrue(result.isSuccess());
        AiSkillPackageRespVO skill = result.getData();
        assertEquals(5L, skill.getId());
        assertEquals("order-analysis", skill.getName());
        assertEquals(4, skill.getFileCount());
        assertEquals(Arrays.asList("客服", "分析师"), skill.getRoleNames());
    }

    @Test
    public void testGetSkill_notExists() {
        // 调用
        CommonResult<AiSkillPackageRespVO> result = skillController.getSkill(5L);
        // 断言：不存在时返回空，不查询关联数据
        assertTrue(result.isSuccess());
        assertNull(result.getData());
        verifyNoInteractions(skillFileService, chatRoleService);
    }

}
