package com.qiji.cps.module.ai.controller.admin.video.vo;

import com.qiji.cps.framework.common.pojo.PageParam;
import com.qiji.cps.framework.common.validation.InEnum;
import com.qiji.cps.module.ai.enums.video.AiVideoTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * @author 芋道源码
 */
@Schema(description = "管理后台 - AI 视频【我的】分页 Request VO")
@Data
public class AiVideoMyPageReqVO extends PageParam {

    @Schema(description = "创作类型", example = "1")
    @InEnum(AiVideoTypeEnum.class)
    private Integer type;

}
