package com.qiji.cps.module.ai.controller.admin.model.vo.model;

import com.qiji.cps.framework.common.util.object.BeanUtils;
import com.qiji.cps.module.ai.dal.dataobject.model.AiModelDO;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AiModelAdminMetadataContractTest {

    @Test
    void metadataSurvivesAdminSaveRequestToPersistenceMapping() {
        AiModelSaveReqVO request = BeanUtils.toBean(Map.of(
                "description", "支持图片与文本的模型", "iconUrl", "/static/model-icon.png"), AiModelSaveReqVO.class);
        AiModelDO model = BeanUtils.toBean(request, AiModelDO.class);
        assertEquals("支持图片与文本的模型", model.getDescription());
        assertEquals("/static/model-icon.png", model.getIconUrl());
    }
}
