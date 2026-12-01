package com.qiji.cps.module.cps.controller.admin.rebate.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "管理后台 - CPS 默认归因会员配置 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CpsDefaultAttributionMemberRespVO {

    @Schema(description = "是否已配置有效的默认归因会员")
    private Boolean configured;

    @Schema(description = "默认归因会员ID")
    private Long memberId;

    @Schema(description = "会员昵称")
    private String nickname;

    @Schema(description = "脱敏手机号")
    private String mobile;

    @Schema(description = "会员头像")
    private String avatar;

}
