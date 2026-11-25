package com.qiji.cps.module.ai.service.model;

import com.qiji.cps.framework.test.core.ut.BaseMockitoUnitTest;
import com.qiji.cps.module.ai.controller.admin.model.vo.apikey.AiApiKeySaveReqVO;
import com.qiji.cps.module.ai.dal.dataobject.model.AiApiKeyDO;
import com.qiji.cps.module.ai.dal.mysql.model.AiApiKeyMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link AiApiKeyServiceImpl} 的单元测试类
 */
class AiApiKeyServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private AiApiKeyServiceImpl apiKeyService;

    @Mock
    private AiApiKeyMapper apiKeyMapper;

    @Test
    void testMaskApiKey_handlesAllLengths() {
        assertNull(AiApiKeyServiceImpl.maskApiKey(null));
        assertEquals("", AiApiKeyServiceImpl.maskApiKey(""));
        assertEquals("****", AiApiKeyServiceImpl.maskApiKey("a"));
        assertEquals("****", AiApiKeyServiceImpl.maskApiKey("ab"));
        assertEquals("a****c", AiApiKeyServiceImpl.maskApiKey("abc"));
        assertEquals("a****f", AiApiKeyServiceImpl.maskApiKey("abcdef"));
        assertEquals("123****567", AiApiKeyServiceImpl.maskApiKey("1234567"));
        assertEquals("123****901", AiApiKeyServiceImpl.maskApiKey("12345678901"));
        assertEquals("sk-479****1234", AiApiKeyServiceImpl.maskApiKey("sk-4797fb303f3340909ccd85a52eb71234"));
        assertEquals("sk-exa****ured", AiApiKeyServiceImpl.maskApiKey("sk-example-not-configured"));
    }

    @Test
    void testUpdateApiKey_preservesExistingSecretWhenMaskedValueSubmitted() {
        String realSecret = "sk-4797fb303f3340909ccd85a52eb71234";
        AiApiKeyDO existing = new AiApiKeyDO()
                .setId(1L)
                .setName("deepseek")
                .setPlatform("DeepSeek")
                .setApiKey(realSecret)
                .setStatus(0);
        when(apiKeyMapper.selectById(1L)).thenReturn(existing);

        AiApiKeySaveReqVO reqVO = new AiApiKeySaveReqVO();
        reqVO.setId(1L);
        reqVO.setName("deepseek-renamed");
        reqVO.setPlatform("DeepSeek");
        reqVO.setApiKey("sk-479****1234");
        reqVO.setStatus(0);

        apiKeyService.updateApiKey(reqVO);

        ArgumentCaptor<AiApiKeyDO> captor = ArgumentCaptor.forClass(AiApiKeyDO.class);
        verify(apiKeyMapper).updateById(captor.capture());
        assertEquals(realSecret, captor.getValue().getApiKey());
        assertEquals("deepseek-renamed", captor.getValue().getName());
    }

    @Test
    void testUpdateApiKey_replacesSecretWhenNewKeySubmitted() {
        AiApiKeyDO existing = new AiApiKeyDO()
                .setId(1L)
                .setName("deepseek")
                .setPlatform("DeepSeek")
                .setApiKey("sk-old-secret-1234567890")
                .setStatus(0);
        when(apiKeyMapper.selectById(1L)).thenReturn(existing);

        AiApiKeySaveReqVO reqVO = new AiApiKeySaveReqVO();
        reqVO.setId(1L);
        reqVO.setName("deepseek");
        reqVO.setPlatform("DeepSeek");
        reqVO.setApiKey("sk-new-secret-9876543210");
        reqVO.setStatus(0);

        apiKeyService.updateApiKey(reqVO);

        ArgumentCaptor<AiApiKeyDO> captor = ArgumentCaptor.forClass(AiApiKeyDO.class);
        verify(apiKeyMapper).updateById(captor.capture());
        assertEquals("sk-new-secret-9876543210", captor.getValue().getApiKey());
    }

}
