package com.qiji.cps.module.ai.service.capability;

import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.module.ai.dal.dataobject.chat.AiChatConversationDO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.Mockito.*;

class AiCapabilityAuditServiceTest {
    @AfterEach
    void clearTenant() {
        TenantContextHolder.clear();
    }

    @Test
    void recordsTrustedIdentityTraceAndRedactedArguments() {
        TenantContextHolder.setTenantId(7L);
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AiCapabilityAuditService service = new AiCapabilityAuditService();
        ReflectionTestUtils.setField(service, "jdbc", jdbc);
        AiChatConversationDO conversation = new AiChatConversationDO()
                .setId(11L).setUserId(21L).setOwnerUserType("ADMIN").setMemberId(31L);
        AiCapabilitySnapshot snapshot = new AiCapabilitySnapshot().setRoleCode("analyst").setRoleVersion(3);
        AiCapabilitySnapshot.Tool tool = new AiCapabilitySnapshot.Tool().setName("read_skill");
        String arguments = "{\"keys\":[\"name\"],\"sha256\":\"redacted-digest\"}";

        service.record(conversation, snapshot, tool, "SUCCEEDED", null, 19, "trusted-trace", arguments);

        verify(jdbc).update(
                "INSERT INTO cps_mcp_access_log (tenant_id, member_id, actor_user_id, actor_user_type, "
                        + "conversation_id, tool_name, invocation_source, status, duration_ms, role_code, role_version, "
                        + "skill_code, skill_version, policy_result, reject_reason, mcp_client_name, trace_id, request_params) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                7L, 31L, 21L, "ADMIN", 11L, "read_skill", "AI_CAPABILITY_V2", 1, 19,
                "analyst", 3, null, null, "SUCCEEDED", null, "local", "trusted-trace", arguments);
    }
}
