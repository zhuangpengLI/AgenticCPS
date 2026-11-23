package com.qiji.cps.module.member.controller.admin.user;

import cn.hutool.core.collection.CollUtil;
import com.qiji.cps.framework.common.enums.CommonStatusEnum;
import com.qiji.cps.framework.common.pojo.CommonResult;
import com.qiji.cps.framework.common.pojo.PageResult;
import com.qiji.cps.module.member.controller.admin.user.vo.*;
import com.qiji.cps.module.member.controller.admin.user.vo.MemberUserUpdatePasswordReqVO;
import com.qiji.cps.module.member.convert.user.MemberUserConvert;
import com.qiji.cps.module.member.dal.dataobject.group.MemberGroupDO;
import com.qiji.cps.module.member.dal.dataobject.level.MemberLevelDO;
import com.qiji.cps.module.member.dal.dataobject.tag.MemberTagDO;
import com.qiji.cps.module.member.dal.dataobject.user.MemberUserDO;
import com.qiji.cps.module.member.enums.point.MemberPointBizTypeEnum;
import com.qiji.cps.module.member.service.group.MemberGroupService;
import com.qiji.cps.module.member.service.level.MemberLevelService;
import com.qiji.cps.module.member.service.point.MemberPointRecordService;
import com.qiji.cps.module.member.service.tag.MemberTagService;
import com.qiji.cps.module.member.service.user.MemberUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.qiji.cps.framework.common.pojo.CommonResult.success;
import static com.qiji.cps.framework.common.util.collection.CollectionUtils.convertList;
import static com.qiji.cps.framework.common.util.collection.CollectionUtils.convertSet;
import static com.qiji.cps.framework.web.core.util.WebFrameworkUtils.getLoginUserId;

@Tag(name = "管理后台 - 会员用户")
@RestController
@RequestMapping("/member/user")
@Validated
public class MemberUserController {

    @Resource
    private MemberUserService memberUserService;
    @Resource
    private MemberTagService memberTagService;
    @Resource
    private MemberLevelService memberLevelService;
    @Resource
    private MemberGroupService memberGroupService;
    @Resource
    private MemberPointRecordService memberPointRecordService;

    @PutMapping("/update-password")
    @Operation(summary = "修改会员用户密码")
    @PreAuthorize("@ss.hasPermission('member:user:update-password')")
    public CommonResult<Boolean> updateUserPassword(@Valid @RequestBody MemberUserUpdatePasswordReqVO updateReqVO) {
        memberUserService.updateUserPassword(updateReqVO);
        return success(true);
    }

    @PutMapping("/update")
    @Operation(summary = "更新会员用户")
    @PreAuthorize("@ss.hasPermission('member:user:update')")
    public CommonResult<Boolean> updateUser(@Valid @RequestBody MemberUserUpdateReqVO updateReqVO) {
        memberUserService.updateUser(updateReqVO);
        return success(true);
    }

    @PutMapping("/update-level")
    @Operation(summary = "更新会员用户等级")
    @PreAuthorize("@ss.hasPermission('member:user:update-level')")
    public CommonResult<Boolean> updateUserLevel(@Valid @RequestBody MemberUserUpdateLevelReqVO updateReqVO) {
        memberLevelService.updateUserLevel(updateReqVO);
        return success(true);
    }

    @PutMapping("/update-point")
    @Operation(summary = "更新会员用户积分")
    @PreAuthorize("@ss.hasPermission('member:user:update-point')")
    public CommonResult<Boolean> updateUserPoint(@Valid @RequestBody MemberUserUpdatePointReqVO updateReqVO) {
        memberPointRecordService.createPointRecord(updateReqVO.getId(), updateReqVO.getPoint(),
                MemberPointBizTypeEnum.ADMIN, String.valueOf(getLoginUserId()));
        return success(true);
    }

    @GetMapping("/select-page")
    @Operation(summary = "获得可选择的会员分页")
    @PreAuthorize("@ss.hasPermission('member:user:query')")
    public CommonResult<PageResult<MemberUserRespVO>> getUserSelectPage(@Valid MemberUserPageReqVO pageReqVO) {
        pageReqVO.setStatus(CommonStatusEnum.ENABLE.getStatus());
        PageResult<MemberUserDO> pageResult = memberUserService.getUserPage(pageReqVO);
        return success(new PageResult<>(convertList(pageResult.getList(), this::convertUserSelectRespVO),
                pageResult.getTotal()));
    }

    @GetMapping("/list-by-ids")
    @Operation(summary = "获得会员用户列表")
    @Parameter(name = "ids", description = "用户编号集合", required = true, example = "1024,2048")
    @PreAuthorize("@ss.hasPermission('member:user:query')")
    public CommonResult<List<MemberUserRespVO>> getUserList(@RequestParam("ids") @Size(max = 100) Collection<Long> ids) {
        List<MemberUserDO> users = memberUserService.getUserList(ids);
        return success(convertList(users, this::convertUserSelectRespVO));
    }

    private MemberUserRespVO convertUserSelectRespVO(MemberUserDO user) {
        if (user == null) {
            return null;
        }
        MemberUserRespVO respVO = new MemberUserRespVO();
        respVO.setId(user.getId());
        respVO.setNickname(user.getNickname());
        respVO.setAvatar(user.getAvatar());
        respVO.setMobile(user.getMobile());
        return respVO;
    }

    @GetMapping("/get")
    @Operation(summary = "获得会员用户")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('member:user:query')")
    public CommonResult<MemberUserRespVO> getUser(@RequestParam("id") Long id) {
        MemberUserDO user = memberUserService.getUser(id);
        if (user == null) {
            return success(null);
        }
        MemberUserRespVO userVO = MemberUserConvert.INSTANCE.convert03(user);
        if (user.getLevelId() != null) {
            MemberLevelDO level = memberLevelService.getLevel(userVO.getLevelId());
            if (level != null) {
                userVO.setLevelName(level.getName());
            }
        }
        return success(userVO);
    }

    @GetMapping("/page")
    @Operation(summary = "获得会员用户分页")
    @PreAuthorize("@ss.hasPermission('member:user:query')")
    public CommonResult<PageResult<MemberUserRespVO>> getUserPage(@Valid MemberUserPageReqVO pageVO) {
        PageResult<MemberUserDO> pageResult = memberUserService.getUserPage(pageVO);
        if (CollUtil.isEmpty(pageResult.getList())) {
            return success(PageResult.empty());
        }

        // 处理用户标签返显
        Set<Long> tagIds = pageResult.getList().stream()
                .map(MemberUserDO::getTagIds)
                .filter(Objects::nonNull)
                .flatMap(Collection::stream)
                .collect(Collectors.toSet());
        List<MemberTagDO> tags = memberTagService.getTagList(tagIds);
        // 处理用户级别返显
        List<MemberLevelDO> levels = memberLevelService.getLevelList(
                convertSet(pageResult.getList(), MemberUserDO::getLevelId));
        // 处理用户分组返显
        List<MemberGroupDO> groups = memberGroupService.getGroupList(
                convertSet(pageResult.getList(), MemberUserDO::getGroupId));
        return success(MemberUserConvert.INSTANCE.convertPage(pageResult, tags, levels, groups));
    }

}
