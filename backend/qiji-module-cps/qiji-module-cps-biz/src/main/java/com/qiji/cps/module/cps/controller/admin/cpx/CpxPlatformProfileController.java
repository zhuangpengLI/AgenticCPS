package com.qiji.cps.module.cps.controller.admin.cpx;

import com.qiji.cps.framework.common.pojo.CommonResult;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformPreflightReqVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformPreflightRespVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformProfileRespVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformProfileSaveReqVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformTemplateRespVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxVendorGuideRespVO;
import com.qiji.cps.module.cps.service.cpx.CpxPlatformOnboardingEvaluator;
import com.qiji.cps.module.cps.service.cpx.CpxPlatformTemplateRegistry;
import com.qiji.cps.module.cps.service.cpx.CpxTaskService;
import com.qiji.cps.module.cps.service.cpx.CpxVendorRuntimeStatusReader;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.qiji.cps.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - CPX 平台对接中心")
@RestController
@RequestMapping("/cpx/platform-profile")
@Validated
public class CpxPlatformProfileController {

    @Resource
    private CpxTaskService taskService;
    @Resource
    private CpxPlatformTemplateRegistry templateRegistry;
    @Resource
    private CpxPlatformOnboardingEvaluator onboardingEvaluator;
    @Resource
    private CpxVendorRuntimeStatusReader runtimeStatusReader;

    @PostMapping("/create")
    @Operation(summary = "创建平台对接档案")
    @PreAuthorize("@ss.hasPermission('cpx:platform:create')")
    public CommonResult<Long> createPlatformProfile(@Valid @RequestBody CpxPlatformProfileSaveReqVO createReqVO) {
        return success(taskService.createPlatformProfile(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新平台对接档案")
    @PreAuthorize("@ss.hasPermission('cpx:platform:update')")
    public CommonResult<Boolean> updatePlatformProfile(@Valid @RequestBody CpxPlatformProfileSaveReqVO updateReqVO) {
        taskService.updatePlatformProfile(updateReqVO);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获取平台对接档案详情")
    @PreAuthorize("@ss.hasPermission('cpx:platform:query')")
    public CommonResult<CpxPlatformProfileRespVO> getPlatformProfile(@RequestParam("id") Long id) {
        return success(onboardingEvaluator.toProfileResp(taskService.getPlatformProfile(id)));
    }

    @GetMapping("/list")
    @Operation(summary = "查询平台对接档案")
    @PreAuthorize("@ss.hasPermission('cpx:platform:query')")
    public CommonResult<List<CpxPlatformProfileRespVO>> listPlatformProfiles() {
        return success(taskService.listPlatformProfiles().stream()
                .map(onboardingEvaluator::toProfileResp)
                .toList());
    }

    @GetMapping("/list-enabled")
    @Operation(summary = "查询可用平台对接档案")
    @PreAuthorize("@ss.hasPermission('cpx:platform:query')")
    public CommonResult<List<CpxPlatformProfileRespVO>> listEnabledPlatformProfiles() {
        return success(taskService.listEnabledPlatformProfiles().stream()
                .map(onboardingEvaluator::toProfileResp)
                .toList());
    }

    @GetMapping("/templates")
    @Operation(summary = "查询平台接入引导模板")
    @PreAuthorize("@ss.hasAnyPermissions('cpx:platform:query','cpx:platform:create','cpx:platform:update')")
    public CommonResult<List<CpxPlatformTemplateRespVO>> listPlatformTemplates() {
        return success(templateRegistry.listTemplates());
    }

    @GetMapping("/vendor-guides")
    @Operation(summary = "按 API 供应商维度查询平台接入引导与平台侧配置入口")
    @PreAuthorize("@ss.hasAnyPermissions('cpx:platform:query','cpx:platform:create','cpx:platform:update')")
    public CommonResult<List<CpxVendorGuideRespVO>> listVendorGuides() {
        List<CpxPlatformProfileRespVO> profiles = taskService.listPlatformProfiles().stream()
                .map(onboardingEvaluator::toProfileResp)
                .toList();
        return success(templateRegistry.listVendorGuides(
                runtimeStatusReader.listVendorDescriptors(),
                runtimeStatusReader,
                profiles));
    }

    @PostMapping("/preflight")
    @Operation(summary = "执行平台接入就绪度预检")
    @PreAuthorize("@ss.hasAnyPermissions('cpx:platform:query','cpx:platform:create','cpx:platform:update')")
    public CommonResult<CpxPlatformPreflightRespVO> preflightPlatformProfile(
            @Valid @RequestBody CpxPlatformPreflightReqVO reqVO) {
        return success(onboardingEvaluator.preflight(reqVO));
    }
}
