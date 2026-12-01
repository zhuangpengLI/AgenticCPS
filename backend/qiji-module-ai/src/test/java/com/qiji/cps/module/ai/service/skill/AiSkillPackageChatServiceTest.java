package com.qiji.cps.module.ai.service.skill;

import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.module.ai.dal.dataobject.chat.AiChatConversationDO;
import com.qiji.cps.module.ai.dal.dataobject.model.AiChatRoleDO;
import com.qiji.cps.module.ai.dal.dataobject.skill.AiSkillPackageDO;
import com.qiji.cps.module.ai.service.capability.AiCapabilityAuditService;
import com.qiji.cps.module.ai.service.model.AiChatRoleService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AiSkillPackageChatServiceTest {
    @InjectMocks private AiSkillPackageChatService service;
    @Mock private AiSkillPackageService packages;
    @Mock private AiChatRoleService roles;
    @Mock private AiCapabilityAuditService audit;
    private AiChatConversationDO conversation;
    private AiChatRoleDO role;
    private AiSkillPackageDO skill;

    @BeforeEach void init() {
        TenantContextHolder.setTenantId(7L);
        conversation = new AiChatConversationDO().setId(10L).setRoleId(3L).setPackageSkillSnapshot("[1]");
        role = new AiChatRoleDO().setId(3L).setStatus(0).setPublishStatus("PUBLISHED").setPackageSkillIds(List.of(1L, 2L));
        skill = new AiSkillPackageDO().setId(1L).setName("order-analysis").setDescription("统计口径").setStatus(0);
    }
    @AfterEach void clear() { TenantContextHolder.clear(); }

    @Test void frozenGrantDoesNotExpandWithRole() {
        when(roles.getChatRole(3L)).thenReturn(role);
        when(packages.getSkillList(List.of(1L))).thenReturn(List.of(skill));
        assertEquals(2, service.callbacks(conversation).size());
        verify(packages).getSkillList(List.of(1L));
        verify(packages, never()).getSkillList(List.of(1L, 2L));
    }

    @Test void missingSnapshotNeverUsesCurrentRoleGrant() {
        conversation.setPackageSkillSnapshot(null);
        assertTrue(service.callbacks(conversation).isEmpty());
        verifyNoInteractions(roles, packages, audit);
    }

    @Test void rejectsIdentityAndAuditsBeforeReading() {
        when(roles.getChatRole(3L)).thenReturn(role);
        when(packages.getSkillList(List.of(1L))).thenReturn(List.of(skill));
        var callback = service.callbacks(conversation).getFirst();
        assertTrue(callback.call("{\"name\":\"order-analysis\",\"tenantId\":8}").contains("DENIED"));
        var arguments = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(audit).record(eq(conversation), any(), any(), eq("DENY"), eq("UNTRUSTED_IDENTITY"), eq(0), anyString(), arguments.capture());
        assertTrue(arguments.getValue().contains("sha256"));
        assertTrue(arguments.getValue().contains("tenantId"));
        assertFalse(arguments.getValue().contains("order-analysis"));
        verify(packages, never()).readSkillFile(any(), any(), any());
    }

    @Test void revokedBindingIsDeniedAtInvocation() {
        when(roles.getChatRole(3L)).thenReturn(role);
        when(packages.getSkillList(List.of(1L))).thenReturn(List.of(skill));
        var callback = service.callbacks(conversation).getFirst();
        role.setPackageSkillIds(List.of());
        when(packages.getSkillList(List.of())).thenReturn(List.of());
        assertTrue(callback.call("{\"name\":\"order-analysis\"}").contains("DENIED"));
        verify(packages, never()).readSkillFile(any(), any(), any());
        verify(audit).record(eq(conversation), any(), any(), eq("DENY"), eq("CAPABILITY_CHANGED"), eq(0), anyString(), anyString());
    }

    @Test void readIsAuditedAndRunsUnderCapturedTenant() {
        when(roles.getChatRole(3L)).thenReturn(role);
        when(packages.getSkillList(List.of(1L))).thenReturn(List.of(skill));
        when(packages.readSkillFile(3L, "order-analysis", null)).thenAnswer(call -> {
            assertEquals(7L, TenantContextHolder.getRequiredTenantId());
            return "# 文档";
        });
        var callback = service.callbacks(conversation).getFirst();
        TenantContextHolder.setTenantId(9L);
        assertEquals("# 文档", callback.call("{\"name\":\"order-analysis\"}"));
        assertEquals(9L, TenantContextHolder.getRequiredTenantId());
        verify(audit).record(eq(conversation), any(), any(), eq("ALLOW"), isNull(), eq(0), anyString(), anyString());
        verify(audit).record(eq(conversation), any(), any(), eq("SUCCEEDED"), isNull(), anyInt(), anyString(), anyString());
    }
}
