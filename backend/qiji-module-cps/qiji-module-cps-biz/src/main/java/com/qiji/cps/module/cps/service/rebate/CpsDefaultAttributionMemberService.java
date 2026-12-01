package com.qiji.cps.module.cps.service.rebate;

import com.qiji.cps.module.cps.controller.admin.rebate.vo.CpsDefaultAttributionMemberRespVO;

/**
 * 管理端默认归因会员配置服务（按当前租户隔离）。
 *
 * <p>仅用于管理后台（选品库、返利商品广场、商品详情、返利工具箱、商品返利查询、活动中心）
 * 在服务端解析受信任的默认归因会员；会员端 App 始终严格使用登录会员上下文，不得回退此配置。</p>
 */
public interface CpsDefaultAttributionMemberService {

    /**
     * 解析当前租户已配置且仍存在的默认归因会员 ID；未配置或会员已失效时返回 null。
     */
    Long resolveDefaultAttributionMemberId();

    /**
     * 获取当前租户默认归因会员详情（用于管理端展示）。
     */
    CpsDefaultAttributionMemberRespVO getDefaultAttributionMember();

    /**
     * 更新当前租户默认归因会员（传 null 表示清除）。
     */
    CpsDefaultAttributionMemberRespVO saveDefaultAttributionMember(Long memberId);

}
