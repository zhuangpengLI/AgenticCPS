package com.qiji.cps.module.cps.service.rebate;

import com.qiji.cps.module.cps.controller.admin.rebate.vo.CpsDefaultAttributionMemberRespVO;
import com.qiji.cps.module.cps.service.rebate.asset.CpsRebateAssetPolicyService;
import com.qiji.cps.module.member.dal.dataobject.user.MemberUserDO;
import com.qiji.cps.module.member.service.user.MemberUserService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Slf4j
@Service
public class CpsDefaultAttributionMemberServiceImpl implements CpsDefaultAttributionMemberService {

    @Resource
    private CpsRebateAssetPolicyService policyService;

    @Resource
    private MemberUserService memberUserService;

    @Override
    public Long resolveDefaultAttributionMemberId() {
        Long memberId = policyService.getDefaultAttributionMemberId();
        if (memberId == null || memberId <= 0L) {
            return null;
        }
        MemberUserDO member = memberUserService.getUser(memberId);
        if (member == null) {
            log.warn("[CpsDefaultAttributionMember] 默认归因会员不存在或已失效，回退无会员运营转链: memberId={}", memberId);
            return null;
        }
        return member.getId();
    }

    @Override
    public CpsDefaultAttributionMemberRespVO getDefaultAttributionMember() {
        Long memberId = policyService.getDefaultAttributionMemberId();
        if (memberId == null || memberId <= 0L) {
            return emptyResp();
        }
        MemberUserDO member = memberUserService.getUser(memberId);
        if (member == null) {
            return emptyResp();
        }
        return toResp(member);
    }

    @Override
    public CpsDefaultAttributionMemberRespVO saveDefaultAttributionMember(Long memberId) {
        if (memberId == null) {
            policyService.updateDefaultAttributionMember(null);
            return emptyResp();
        }
        if (memberId <= 0L) {
            throw new IllegalArgumentException("默认归因会员ID无效");
        }
        MemberUserDO member = memberUserService.getUser(memberId);
        if (member == null) {
            throw new IllegalArgumentException("默认归因会员不存在");
        }
        policyService.updateDefaultAttributionMember(member.getId());
        return toResp(member);
    }

    private CpsDefaultAttributionMemberRespVO emptyResp() {
        return CpsDefaultAttributionMemberRespVO.builder()
                .configured(false)
                .build();
    }

    private CpsDefaultAttributionMemberRespVO toResp(MemberUserDO member) {
        return CpsDefaultAttributionMemberRespVO.builder()
                .configured(true)
                .memberId(member.getId())
                .nickname(StringUtils.hasText(member.getNickname()) ? member.getNickname() : ("会员#" + member.getId()))
                .mobile(maskMobile(member.getMobile()))
                .avatar(member.getAvatar())
                .build();
    }

    private String maskMobile(String mobile) {
        if (!StringUtils.hasText(mobile)) {
            return null;
        }
        String trimmed = mobile.trim();
        if (trimmed.length() < 7) {
            return trimmed;
        }
        return trimmed.substring(0, 3) + "****" + trimmed.substring(trimmed.length() - 4);
    }

}
