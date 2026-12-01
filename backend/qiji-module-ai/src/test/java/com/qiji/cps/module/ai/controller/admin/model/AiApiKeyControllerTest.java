package com.qiji.cps.module.ai.controller.admin.model;

import com.qiji.cps.framework.common.pojo.CommonResult;
import com.qiji.cps.framework.common.pojo.PageResult;
import com.qiji.cps.framework.test.core.ut.BaseMockitoUnitTest;
import com.qiji.cps.module.ai.controller.admin.model.vo.apikey.AiApiKeyPageReqVO;
import com.qiji.cps.module.ai.controller.admin.model.vo.apikey.AiApiKeyRespVO;
import com.qiji.cps.module.ai.dal.dataobject.model.AiApiKeyDO;
import com.qiji.cps.module.ai.service.model.AiApiKeyService;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * {@link AiApiKeyController} 的单元测试类
 */
class AiApiKeyControllerTest extends BaseMockitoUnitTest {

    @InjectMocks
    private AiApiKeyController apiKeyController;

    @Mock
    private AiApiKeyService apiKeyService;

    @Test
    void testGetApiKeyPage_masksMiddleOfApiKeys() {
        AiApiKeyDO deepSeek = new AiApiKeyDO()
                .setId(1L)
                .setName("deepseek")
                .setPlatform("DeepSeek")
                .setApiKey("sk-4797fb303f3340909ccd85a52eb71234")
                .setStatus(0);
        AiApiKeyDO shortKey = new AiApiKeyDO()
                .setId(2L)
                .setName("short")
                .setPlatform("OpenAI")
                .setApiKey("12345678")
                .setStatus(0);
        when(apiKeyService.getApiKeyPage(any(AiApiKeyPageReqVO.class)))
                .thenReturn(new PageResult<>(List.of(deepSeek, shortKey), 2L));

        CommonResult<PageResult<AiApiKeyRespVO>> result = apiKeyController.getApiKeyPage(new AiApiKeyPageReqVO());

        assertTrue(result.isSuccess());
        assertNotNull(result.getData());
        assertEquals(2, result.getData().getList().size());
        assertEquals("sk-479****1234", result.getData().getList().get(0).getApiKey());
        assertEquals("123****678", result.getData().getList().get(1).getApiKey());
    }

    @Test
    void testGetApiKey_masksMiddleOfApiKey() {
        AiApiKeyDO apiKey = new AiApiKeyDO()
                .setId(10L)
                .setName("OpenAI 示例")
                .setPlatform("OpenAI")
                .setApiKey("sk-example-not-configured")
                .setStatus(1);
        when(apiKeyService.getApiKey(10L)).thenReturn(apiKey);

        CommonResult<AiApiKeyRespVO> result = apiKeyController.getApiKey(10L);

        assertTrue(result.isSuccess());
        assertNotNull(result.getData());
        assertEquals("sk-exa****ured", result.getData().getApiKey());
    }

    @Test
    void testGetApiKey_notExistsReturnsNull() {
        when(apiKeyService.getApiKey(99L)).thenReturn(null);

        CommonResult<AiApiKeyRespVO> result = apiKeyController.getApiKey(99L);

        assertTrue(result.isSuccess());
        assertNull(result.getData());
    }

}
