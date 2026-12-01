package com.qiji.cps.module.ai.service.skill;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.qiji.cps.framework.mybatis.core.util.MyBatisUtils;
import com.qiji.cps.framework.tenant.config.TenantProperties;
import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.framework.tenant.core.db.TenantDatabaseInterceptor;
import com.qiji.cps.framework.test.core.ut.BaseDbUnitTest;
import com.qiji.cps.module.ai.controller.admin.skill.vo.file.AiSkillPackageFileContentReqVO;
import com.qiji.cps.module.ai.controller.admin.skill.vo.skill.AiSkillPackageSaveReqVO;
import com.qiji.cps.module.ai.service.model.AiChatRoleService;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static com.qiji.cps.framework.test.core.util.AssertUtils.assertServiceException;
import static com.qiji.cps.module.ai.enums.ErrorCodeConstants.SKILL_PACKAGE_FILE_NOT_EXISTS;
import static org.junit.jupiter.api.Assertions.*;

@Import({AiSkillPackageServiceImpl.class, AiSkillPackageFileServiceImpl.class,
        AiSkillPackageTenantIsolationTest.TenantConfig.class})
class AiSkillPackageTenantIsolationTest extends BaseDbUnitTest {
    @Resource private AiSkillPackageServiceImpl packages;
    @Resource private AiSkillPackageFileServiceImpl files;
    @MockitoBean private AiChatRoleService roles;
    @Resource private TenantLineInnerInterceptor packageTenantInterceptor;

    @AfterEach void clearTenant() { TenantContextHolder.clear(); }

    @Test void packagesAndTheirFilesRemainInsideCurrentTenant() {
        TenantContextHolder.setTenantId(7L);
        Long first = packages.createSkill(request());
        var entry = files.getSkillFileListBySkillId(first).stream()
                .filter(file -> "SKILL.md".equals(file.getName())).findFirst().orElseThrow();

        TenantContextHolder.setTenantId(8L);
        assertNull(packages.getSkill(first));
        assertNull(files.getSkillFile(entry.getId()));
        assertTrue(files.getSkillFileListBySkillId(first).isEmpty());
        var update = new AiSkillPackageFileContentReqVO();
        update.setId(entry.getId());
        update.setContent("forbidden");
        assertServiceException(() -> files.updateSkillFileContent(update), SKILL_PACKAGE_FILE_NOT_EXISTS);
        Long second = packages.createSkill(request());
        assertNotEquals(first, second);

        TenantContextHolder.setTenantId(7L);
        assertNotNull(packages.getSkill(first));
        assertNull(packages.getSkill(second));
        assertEquals(entry.getContent(), files.getSkillFile(entry.getId()).getContent());
    }

    private static AiSkillPackageSaveReqVO request() {
        var request = new AiSkillPackageSaveReqVO();
        request.setName("tenant-report");
        request.setDescription("租户报表口径");
        request.setVersion("1.0.0");
        request.setStatus(0);
        return request;
    }

    @Configuration(proxyBeanMethods = false)
    static class TenantConfig {
        @Bean TenantLineInnerInterceptor packageTenantInterceptor(MybatisPlusInterceptor interceptor) {
            var tenant = new TenantLineInnerInterceptor(new TenantDatabaseInterceptor(new TenantProperties()));
            MyBatisUtils.addInterceptor(interceptor, tenant, 0);
            return tenant;
        }
    }
}
