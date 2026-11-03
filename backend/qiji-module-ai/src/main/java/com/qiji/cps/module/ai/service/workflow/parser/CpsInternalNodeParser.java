package com.qiji.cps.module.ai.service.workflow.parser;

import com.agentsflex.core.chain.node.BaseNode;
import com.alibaba.fastjson.JSONObject;
import com.qiji.cps.module.ai.service.workflow.node.CpsInternalNode;
import dev.tinyflow.core.Tinyflow;
import dev.tinyflow.core.parser.BaseNodeParser;
import org.springframework.ai.tool.resolution.ToolCallbackResolver;

/**
 * AI 工作流 internalNode (业务工具/内部接口) 节点解析器
 *
 * @author lesan
 */
public class CpsInternalNodeParser extends BaseNodeParser {

    private final ToolCallbackResolver toolCallbackResolver;

    public CpsInternalNodeParser(ToolCallbackResolver toolCallbackResolver) {
        this.toolCallbackResolver = toolCallbackResolver;
    }

    @Override
    protected BaseNode doParse(JSONObject nodeJson, JSONObject dataJson, Tinyflow tinyflow) {
        CpsInternalNode node = new CpsInternalNode(toolCallbackResolver);
        if (dataJson != null) {
            node.setMethod(dataJson.getString("method"));
        }
        return node;
    }

}
