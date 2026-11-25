package com.qiji.cps.module.ai.service.model;

import cn.hutool.core.util.StrUtil;
import com.qiji.cps.framework.common.enums.CommonStatusEnum;
import com.qiji.cps.framework.common.pojo.PageResult;
import com.qiji.cps.framework.common.util.object.BeanUtils;
import com.qiji.cps.module.ai.controller.admin.model.vo.apikey.AiApiKeyPageReqVO;
import com.qiji.cps.module.ai.controller.admin.model.vo.apikey.AiApiKeySaveReqVO;
import com.qiji.cps.module.ai.dal.dataobject.model.AiApiKeyDO;
import com.qiji.cps.module.ai.dal.mysql.model.AiApiKeyMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Objects;

import static com.qiji.cps.framework.common.exception.util.ServiceExceptionUtil.exception;
import static com.qiji.cps.module.ai.enums.ErrorCodeConstants.API_KEY_DISABLE;
import static com.qiji.cps.module.ai.enums.ErrorCodeConstants.API_KEY_NOT_EXISTS;

/**
 * AI API 密钥 Service 实现类
 *
 * @author AgenticCPS源码
 */
@Service
@Validated
public class AiApiKeyServiceImpl implements AiApiKeyService {

    @Resource
    private AiApiKeyMapper apiKeyMapper;

    @Override
    public Long createApiKey(AiApiKeySaveReqVO createReqVO) {
        // 插入
        AiApiKeyDO apiKey = BeanUtils.toBean(createReqVO, AiApiKeyDO.class);
        apiKeyMapper.insert(apiKey);
        // 返回
        return apiKey.getId();
    }

    @Override
    public void updateApiKey(AiApiKeySaveReqVO updateReqVO) {
        // 校验存在
        AiApiKeyDO existing = validateApiKeyExists(updateReqVO.getId());
        // 更新
        AiApiKeyDO updateObj = BeanUtils.toBean(updateReqVO, AiApiKeyDO.class);
        String incomingKey = updateReqVO.getApiKey();
        if (StrUtil.isBlank(incomingKey) || Objects.equals(incomingKey.trim(), maskApiKey(existing.getApiKey()))) {
            updateObj.setApiKey(existing.getApiKey());
        }
        apiKeyMapper.updateById(updateObj);
    }

    /**
     * 对 API 密钥进行中间脱敏展示，保留前后少量字符用于识别
     */
    public static String maskApiKey(String apiKey) {
        if (StrUtil.isBlank(apiKey)) {
            return apiKey;
        }
        String value = apiKey.trim();
        int length = value.length();
        if (length >= 12) {
            return value.substring(0, 6) + "****" + value.substring(length - 4);
        }
        if (length >= 7) {
            return value.substring(0, 3) + "****" + value.substring(length - 3);
        }
        if (length >= 3) {
            return value.substring(0, 1) + "****" + value.substring(length - 1);
        }
        return "****";
    }

    @Override
    public void deleteApiKey(Long id) {
        // 校验存在
        validateApiKeyExists(id);
        // 删除
        apiKeyMapper.deleteById(id);
    }

    private AiApiKeyDO validateApiKeyExists(Long id) {
        AiApiKeyDO apiKey = apiKeyMapper.selectById(id);
        if (apiKey == null) {
            throw exception(API_KEY_NOT_EXISTS);
        }
        return apiKey;
    }

    @Override
    public AiApiKeyDO getApiKey(Long id) {
        return apiKeyMapper.selectById(id);
    }

    @Override
    public AiApiKeyDO validateApiKey(Long id) {
        AiApiKeyDO apiKey = validateApiKeyExists(id);
        if (CommonStatusEnum.isDisable(apiKey.getStatus())) {
            throw exception(API_KEY_DISABLE);
        }
        return apiKey;
    }

    @Override
    public PageResult<AiApiKeyDO> getApiKeyPage(AiApiKeyPageReqVO pageReqVO) {
        return apiKeyMapper.selectPage(pageReqVO);
    }

    @Override
    public List<AiApiKeyDO> getApiKeyList() {
        return apiKeyMapper.selectList();
    }

    @Override
    public AiApiKeyDO getRequiredDefaultApiKey(String platform, Integer status) {
        AiApiKeyDO apiKey = apiKeyMapper.selectFirstByPlatformAndStatus(platform, status);
        if (apiKey == null) {
            throw exception(API_KEY_NOT_EXISTS);
        }
        return apiKey;
    }

}