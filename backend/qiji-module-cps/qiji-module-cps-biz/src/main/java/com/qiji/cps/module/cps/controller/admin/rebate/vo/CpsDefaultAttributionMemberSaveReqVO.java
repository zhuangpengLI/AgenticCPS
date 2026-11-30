package com.qiji.cps.module.cps.controller.admin.rebate.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - CPS 默认归因会员配置保存 Request VO")
@Data
public class CpsDefaultAttributionMemberSaveReqVO {

    @Schema(description = "默认归因会员ID；传 null 表示清除默认归因会员")
    private Long memberId;

}
