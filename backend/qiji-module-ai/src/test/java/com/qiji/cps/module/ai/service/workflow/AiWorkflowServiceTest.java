package com.qiji.cps.module.ai.service.workflow;

import com.qiji.cps.framework.test.core.ut.BaseMockitoUnitTest;
import com.qiji.cps.module.ai.controller.admin.workflow.vo.AiWorkflowTestReqVO;
import com.qiji.cps.module.ai.dal.mysql.workflow.AiWorkflowMapper;
import com.qiji.cps.module.ai.service.model.AiModelService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;
import org.springframework.ai.tool.resolution.ToolCallbackResolver;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * AI 工作流执行测试（验证内部接口/业务工具节点）
 */
public class AiWorkflowServiceTest extends BaseMockitoUnitTest {

    @InjectMocks
    private AiWorkflowServiceImpl workflowService;

    @Mock
    private AiWorkflowMapper workflowMapper;

    @Mock
    private AiModelService apiModelService;

    @Mock
    private ToolCallbackResolver toolCallbackResolver;

    @Test
    @DisplayName("测试 AI 工作流执行 CPS 业务工具节点 - 成功完成参数传递与工具调用")
    public void testWorkflow_withCpsInternalNode_success() {
        // 1. 模拟 ToolCallback
        ToolCallback mockToolCallback = mock(ToolCallback.class);
        when(mockToolCallback.call(anyString(), any(ToolContext.class)))
                .thenReturn("{\"code\":0,\"data\":[{\"title\":\"测试商品\",\"price\":9900}]}");

        when(toolCallbackResolver.resolve("cps_search_goods")).thenReturn(mockToolCallback);

        // 2. 构造 Tinyflow Graph JSON: startNode -> internalNode(cps_search_goods) -> endNode
        String graphJson = """
                {
                  "nodes": [
                    {
                      "id": "node_start",
                      "type": "startNode",
                      "data": {
                        "title": "开始节点",
                        "parameters": [
                          {
                            "id": "p_1",
                            "name": "keyword",
                            "dataType": "String",
                            "required": true
                          }
                        ]
                      }
                    },
                    {
                      "id": "node_cps_search",
                      "type": "internalNode",
                      "data": {
                        "title": "商品搜索",
                        "method": "cps_search_goods",
                        "parameters": [
                          {
                            "id": "p_search_kw",
                            "name": "keyword",
                            "ref": "keyword",
                            "refType": "INPUT"
                          }
                        ],
                        "outputDefs": [
                          {
                            "id": "out_result",
                            "name": "result",
                            "dataType": "Object"
                          }
                        ]
                      }
                    },
                    {
                      "id": "node_end",
                      "type": "endNode",
                      "data": {
                        "title": "结束节点",
                        "outputDefs": [
                          {
                            "id": "out_final",
                            "name": "goodsData",
                            "ref": "node_cps_search.result",
                            "refType": "REF"
                          }
                        ]
                      }
                    }
                  ],
                  "edges": [
                    {
                      "id": "edge_1",
                      "source": "node_start",
                      "target": "node_cps_search"
                    },
                    {
                      "id": "edge_2",
                      "source": "node_cps_search",
                      "target": "node_end"
                    }
                  ]
                }
                """;

        AiWorkflowTestReqVO testReqVO = new AiWorkflowTestReqVO();
        testReqVO.setGraph(graphJson);
        testReqVO.setParams(Map.of("keyword", "小米手机"));

        // 3. 执行测试
        Object result = workflowService.testWorkflow(testReqVO);

        // 4. 断言与验证
        assertNotNull(result, "工作流执行结果不应为空");
        assertTrue(result instanceof Map<?, ?>, "结果应为 Map 类型");
        Map<?, ?> resultMap = (Map<?, ?>) result;
        assertTrue(resultMap.containsKey("goodsData"), "结果应包含 goodsData 键");

        verify(toolCallbackResolver, times(1)).resolve("cps_search_goods");
        verify(mockToolCallback, times(1)).call(contains("小米手机"), any(ToolContext.class));
    }

}
