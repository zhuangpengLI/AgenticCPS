package com.qiji.cps.module.ai.service.workflow.node;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.agentsflex.core.chain.Chain;
import com.agentsflex.core.chain.Parameter;
import com.agentsflex.core.chain.node.BaseNode;
import com.qiji.cps.framework.common.util.json.JsonUtils;
import com.qiji.cps.framework.security.core.LoginUser;
import com.qiji.cps.framework.security.core.util.SecurityFrameworkUtils;
import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.module.ai.util.AiUtils;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.resolution.ToolCallbackResolver;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * AI 工作流内部/业务工具节点执行实现
 *
 * 支持直接执行 CPS 相关业务工具（如商品搜索、全网比价、转链、返利查询等）以及已注册的 Spring AI ToolCallback。
 *
 * @author lesan
 */
@Slf4j
@Getter
@Setter
public class CpsInternalNode extends BaseNode {

    /**
     * 绑定的工具/方法名称，例如 cps_search_goods, cps_compare_prices 等
     */
    private String method;

    /**
     * Spring AI 工具回调解析器
     */
    private final ToolCallbackResolver toolCallbackResolver;

    public CpsInternalNode(ToolCallbackResolver toolCallbackResolver) {
        this.toolCallbackResolver = toolCallbackResolver;
    }

    @Override
    protected Map<String, Object> execute(Chain chain) {
        if (StrUtil.isBlank(method)) {
            throw new IllegalStateException("内部接口节点未配置接口方法(method)");
        }
        if (toolCallbackResolver == null) {
            throw new IllegalStateException("ToolCallbackResolver 未初始化");
        }

        ToolCallback toolCallback = toolCallbackResolver.resolve(method);
        if (toolCallback == null) {
            throw new IllegalStateException("未找到工具回调: " + method);
        }

        // 1. 获取输入参数映射值
        Map<String, Object> params = chain.getParameterValues(this);
        if (params == null) {
            params = Collections.emptyMap();
        }
        String inputJson = JsonUtils.toJsonString(params);

        // 2. 构造可信工具上下文（包含租户与操作者信息）
        Long tenantId = TenantContextHolder.getTenantId();
        if (tenantId == null || tenantId <= 0) {
            tenantId = 1L;
        }
        Map<String, Object> contextMap = new HashMap<>();
        contextMap.put(AiUtils.TOOL_CONTEXT_TENANT_ID, tenantId);
        LoginUser loginUser = SecurityFrameworkUtils.getLoginUser();
        if (loginUser != null) {
            contextMap.put(AiUtils.TOOL_CONTEXT_LOGIN_USER_ID, loginUser.getId());
            contextMap.put(AiUtils.TOOL_CONTEXT_LOGIN_USER, loginUser);
        }
        ToolContext toolContext = new ToolContext(contextMap);

        log.info("[execute] 开始执行工作流业务工具节点, id={}, method={}, params={}", getId(), method, inputJson);

        // 3. 执行工具回调
        String callResult = toolCallback.call(inputJson, toolContext);

        // 4. 解析结果结构，支持下游节点按字段或按整个结果引用
        Object parsedResult = callResult;
        if (callResult != null && (callResult.stripLeading().startsWith("{") || callResult.stripLeading().startsWith("["))) {
            try {
                parsedResult = JsonUtils.parseObject(callResult, Object.class);
            } catch (Exception ex) {
                parsedResult = callResult;
            }
        }

        Map<String, Object> output = new HashMap<>();
        if (CollUtil.isNotEmpty(getOutputDefs())) {
            for (Parameter def : getOutputDefs()) {
                String outName = def.getName();
                if (parsedResult instanceof Map<?, ?> mapResult && mapResult.containsKey(outName)) {
                    output.put(outName, mapResult.get(outName));
                } else {
                    output.put(outName, parsedResult != null ? parsedResult : callResult);
                }
            }
        } else {
            output.put("result", parsedResult != null ? parsedResult : callResult);
            output.put("rawResult", callResult);
        }

        log.info("[execute] 工作流业务工具节点执行完成, id={}, method={}, outputKeys={}", getId(), method, output.keySet());
        return output;
    }

}
