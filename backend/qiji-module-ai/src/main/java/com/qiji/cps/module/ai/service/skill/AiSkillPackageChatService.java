package com.qiji.cps.module.ai.service.skill;

import com.qiji.cps.framework.common.util.json.JsonUtils;
import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.framework.tenant.core.util.TenantUtils;
import com.qiji.cps.module.ai.dal.dataobject.chat.AiChatConversationDO;
import com.qiji.cps.module.ai.dal.dataobject.model.AiChatRoleDO;
import com.qiji.cps.module.ai.dal.dataobject.skill.AiSkillPackageDO;
import com.qiji.cps.module.ai.service.capability.AiCapabilityAuditService;
import com.qiji.cps.module.ai.service.capability.AiCapabilitySnapshot;
import com.qiji.cps.module.ai.service.model.AiChatRoleService;
import com.qiji.cps.module.ai.tool.skill.AiSkillPackageToolCallback;
import jakarta.annotation.Resource;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Read-only package access, bounded by the conversation grant and the current role grant. */
@Service
public class AiSkillPackageChatService {
    @Resource private AiSkillPackageService packages;
    @Resource private AiChatRoleService roles;
    @Resource private AiCapabilityAuditService audit;

    List<AiSkillPackageDO> available(AiChatConversationDO conversation) {
        if (conversation.getRoleId() == null || conversation.getPackageSkillSnapshot() == null
                || "SELF_MCP_TEST".equals(conversation.getChatMode())) return List.of();
        AiChatRoleDO role = roles.getChatRole(conversation.getRoleId());
        if (role == null || !Integer.valueOf(0).equals(role.getStatus())
                || !"PUBLISHED".equals(role.getPublishStatus()) || role.getPackageSkillIds() == null) return List.of();
        List<Long> frozen;
        try { frozen = JsonUtils.parseArray(conversation.getPackageSkillSnapshot(), Long.class); }
        catch (RuntimeException invalid) { return List.of(); }
        if (frozen == null) return List.of();
        return packages.getSkillList(frozen.stream().filter(role.getPackageSkillIds()::contains).toList()).stream()
                .filter(skill -> Integer.valueOf(0).equals(skill.getStatus())).toList();
    }

    public List<ToolCallback> callbacks(AiChatConversationDO conversation) {
        List<AiSkillPackageDO> skills = available(conversation);
        if (skills.isEmpty()) return List.of();
        Long tenant = TenantContextHolder.getRequiredTenantId();
        String traceId = cn.hutool.core.util.StrUtil.blankToDefault(
                com.qiji.cps.framework.common.util.monitor.TracerUtils.getTraceId(), java.util.UUID.randomUUID().toString());
        Set<String> names = skills.stream().map(AiSkillPackageDO::getName).collect(java.util.stream.Collectors.toSet());
        return AiSkillPackageToolCallback.buildList(conversation.getRoleId(), tenant, skills, packages).stream()
                .map(delegate -> (ToolCallback) new ToolCallback() {
                    public ToolDefinition getToolDefinition() { return delegate.getToolDefinition(); }
                    public String call(String input) { return call(input, null); }
                    public String call(String input, ToolContext ignored) {
                        return TenantUtils.execute(tenant, () -> invoke(conversation, names, delegate, input, traceId));
                    }
                }).toList();
    }

    private String invoke(AiChatConversationDO conversation, Set<String> names, ToolCallback delegate, String input, String traceId) {
        AiCapabilitySnapshot snapshot = new AiCapabilitySnapshot().setRoleCode(conversation.getRolePresetCode())
                .setRoleVersion(conversation.getRoleVersion()).setRiskLevel("READ_ONLY");
        AiCapabilitySnapshot.Tool tool = new AiCapabilitySnapshot.Tool()
                .setName(delegate.getToolDefinition().name()).setRiskLevel("READ_ONLY");
        long start = System.nanoTime();
        String argumentSnapshot = summarizeArguments(input);
        try {
            Map<String, Object> args = input == null || input.length() > 16000 ? null : JsonUtils.parseMap(input);
            Set<String> keys = "read_skill".equals(tool.getName()) ? Set.of("name") : Set.of("name", "path");
            if (args == null || !keys.containsAll(args.keySet()) || !(args.get("name") instanceof String name)
                    || !names.contains(name) || args.values().stream().anyMatch(value -> !(value instanceof String))) {
                audit.record(conversation, snapshot, tool, "DENY", "UNTRUSTED_IDENTITY", 0, traceId, argumentSnapshot);
                return JsonUtils.toJsonString(Map.of("status", "DENIED", "message", "技能参数无效或未授权"));
            }
            if (available(conversation).stream().noneMatch(skill -> skill.getName().equals(args.get("name")))) {
                audit.record(conversation, snapshot, tool, "DENY", "CAPABILITY_CHANGED", 0, traceId, argumentSnapshot);
                return JsonUtils.toJsonString(Map.of("status", "DENIED", "message", "技能包已停用或解绑"));
            }
            audit.record(conversation, snapshot, tool, "ALLOW", null, 0, traceId, argumentSnapshot);
            String result = delegate.call(input);
            audit.record(conversation, snapshot, tool, "SUCCEEDED", null, elapsed(start), traceId, argumentSnapshot);
            return result;
        } catch (RuntimeException failure) {
            audit.record(conversation, snapshot, tool, "FAILED", "TOOL_UNAVAILABLE", elapsed(start), traceId, argumentSnapshot);
            return JsonUtils.toJsonString(Map.of("status", "FAILED", "message", "读取技能包失败，请稍后重试"));
        }
    }

    public String appendPrompt(AiChatConversationDO conversation, String systemMessage) {
        List<AiSkillPackageDO> skills = available(conversation);
        if (skills.isEmpty()) return systemMessage;
        // The template helper emits only the bounded name/description catalog, never file bodies.
        return AiSkillPackageToolCallback.appendSkillPrompt(systemMessage,
                AiSkillPackageToolCallback.buildList(conversation.getRoleId(), null, skills, packages));
    }

    private static String summarizeArguments(String input) {
        List<String> keys = List.of();
        try {
            Map<String, Object> args = input == null || input.length() > 16000 ? null : JsonUtils.parseMap(input);
            if (args != null) {
                Set<String> known = Set.of("name", "path", "tenantId", "userId", "memberId", "allowMutation",
                        "tenant_id", "user_id", "member_id", "authorization", "password", "toolContext");
                keys = args.keySet().stream().map(key -> known.contains(key) ? key : "[other]").distinct().sorted().toList();
            }
        } catch (RuntimeException ignored) { /* Malformed input is represented by its digest only. */ }
        return JsonUtils.toJsonString(Map.of("sha256", cn.hutool.crypto.digest.DigestUtil.sha256Hex(input == null ? "" : input),
                "length", input == null ? 0 : input.length(), "keys", keys));
    }

    private static int elapsed(long start) {
        return (int) Math.min(Integer.MAX_VALUE, (System.nanoTime() - start) / 1_000_000);
    }
}
