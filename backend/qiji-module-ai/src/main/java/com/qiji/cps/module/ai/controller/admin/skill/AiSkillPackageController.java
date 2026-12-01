package com.qiji.cps.module.ai.controller.admin.skill;

import cn.hutool.core.collection.CollUtil;
import com.qiji.cps.framework.common.enums.CommonStatusEnum;
import com.qiji.cps.framework.common.pojo.CommonResult;
import com.qiji.cps.framework.common.pojo.PageResult;
import com.qiji.cps.framework.common.util.object.BeanUtils;
import com.qiji.cps.module.ai.controller.admin.skill.vo.skill.AiSkillPackagePageReqVO;
import com.qiji.cps.module.ai.controller.admin.skill.vo.skill.AiSkillPackageRespVO;
import com.qiji.cps.module.ai.controller.admin.skill.vo.skill.AiSkillPackageSaveReqVO;
import com.qiji.cps.module.ai.dal.dataobject.model.AiChatRoleDO;
import com.qiji.cps.module.ai.dal.dataobject.skill.AiSkillPackageDO;
import com.qiji.cps.module.ai.service.model.AiChatRoleService;
import com.qiji.cps.module.ai.service.skill.AiSkillPackageFileService;
import com.qiji.cps.module.ai.service.skill.AiSkillPackageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

import static com.qiji.cps.framework.common.pojo.CommonResult.success;
import static com.qiji.cps.framework.common.util.collection.CollectionUtils.convertList;
import static java.util.Collections.singletonList;

@Tag(name = "管理后台 - AI 技能")
@RestController
@RequestMapping("/ai/skill-package")
@Validated
public class AiSkillPackageController {

    @Resource
    private AiSkillPackageService skillService;
    @Resource
    private AiSkillPackageFileService skillFileService;
    @Resource
    private AiChatRoleService chatRoleService;

    @PostMapping("/create")
    @Operation(summary = "创建技能", description = "自动生成固定文件 SKILL.md、scripts/、reference/")
    @PreAuthorize("@ss.hasPermission('ai:skill-package:create')")
    public CommonResult<Long> createSkill(@Valid @RequestBody AiSkillPackageSaveReqVO createReqVO) {
        return success(skillService.createSkill(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新技能", description = "名称不可修改；描述以 SKILL.md 为准")
    @PreAuthorize("@ss.hasPermission('ai:skill-package:update')")
    public CommonResult<Boolean> updateSkill(@Valid @RequestBody AiSkillPackageSaveReqVO updateReqVO) {
        skillService.updateSkill(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除技能", description = "同时删除全部文件；引用该技能的角色在对话中自动跳过")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('ai:skill-package:delete')")
    public CommonResult<Boolean> deleteSkill(@RequestParam("id") Long id) {
        skillService.deleteSkill(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得技能")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('ai:skill-package:query')")
    public CommonResult<AiSkillPackageRespVO> getSkill(@RequestParam("id") Long id) {
        AiSkillPackageDO skill = skillService.getSkill(id);
        if (skill == null) {
            return success(null);
        }
        return success(buildSkillList(singletonList(skill)).get(0));
    }

    @GetMapping("/page")
    @Operation(summary = "获得技能分页")
    @PreAuthorize("@ss.hasPermission('ai:skill-package:query')")
    public CommonResult<PageResult<AiSkillPackageRespVO>> getSkillPage(@Valid AiSkillPackagePageReqVO pageReqVO) {
        PageResult<AiSkillPackageDO> pageResult = skillService.getSkillPage(pageReqVO);
        if (CollUtil.isEmpty(pageResult.getList())) {
            return success(PageResult.empty(pageResult.getTotal()));
        }
        return success(new PageResult<>(buildSkillList(pageResult.getList()), pageResult.getTotal()));
    }

    @GetMapping("/simple-list")
    @Operation(summary = "获得技能精简列表", description = "只包含启用的技能，用于角色绑定技能的下拉选择；不返回文件内容")
    public CommonResult<List<AiSkillPackageRespVO>> getSkillSimpleList() {
        List<AiSkillPackageDO> list = skillService.getSkillListByStatus(CommonStatusEnum.ENABLE.getStatus());
        return success(convertList(list, skill -> new AiSkillPackageRespVO()
                .setId(skill.getId()).setName(skill.getName()).setDescription(skill.getDescription())));
    }

    /**
     * 拼接关联数据：文件数量、引用的角色
     */
    private List<AiSkillPackageRespVO> buildSkillList(List<AiSkillPackageDO> list) {
        List<Long> skillIds = convertList(list, AiSkillPackageDO::getId);
        Map<Long, Integer> fileCountMap = skillFileService.getSkillFileCountMap(skillIds);
        List<AiChatRoleDO> chatRoles = chatRoleService.getChatRoleListByPackageSkillIds(skillIds);
        return BeanUtils.toBean(list, AiSkillPackageRespVO.class, skill -> skill
                .setFileCount(fileCountMap.getOrDefault(skill.getId(), 0))
                .setRoleNames(convertList(chatRoles, AiChatRoleDO::getName, chatRole -> CollUtil.contains(chatRole.getPackageSkillIds(), skill.getId()))));
    }

}
