package com.qiji.cps.module.cps.service.rebate;

import com.qiji.cps.module.cps.controller.admin.rebate.vo.CpsDefaultAttributionMemberRespVO;
import com.qiji.cps.module.cps.service.rebate.asset.CpsRebateAssetPolicyService;
import com.qiji.cps.module.member.dal.dataobject.user.MemberUserDO;
import com.qiji.cps.module.member.service.user.MemberUserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CpsDefaultAttributionMemberServiceImplTest {

    @InjectMocks
    private CpsDefaultAttributionMemberServiceImpl service;

    @Mock
    private CpsRebateAssetPolicyService policyService;

    @Mock
    private MemberUserService memberUserService;

    @Test
    @DisplayName("saveDefaultAttributionMember - 保存有效会员并脱敏返回手机号")
    void saveDefaultAttributionMember_validatesAndPersists() {
        MemberUserDO member = new MemberUserDO();
        member.setId(10086L);
        member.setNickname("默认返利号");
        member.setMobile("13812345678");
        when(memberUserService.getUser(10086L)).thenReturn(member);

        CpsDefaultAttributionMemberRespVO resp = service.saveDefaultAttributionMember(10086L);

        verify(policyService).updateDefaultAttributionMember(10086L);
        assertEquals(Boolean.TRUE, resp.getConfigured());
        assertEquals(10086L, resp.getMemberId());
        assertEquals("默认返利号", resp.getNickname());
        assertEquals("138****5678", resp.getMobile());
    }

    @Test
    @DisplayName("saveDefaultAttributionMember - 会员不存在时拒绝保存")
    void saveDefaultAttributionMember_rejectsMissingMember() {
        when(memberUserService.getUser(99999L)).thenReturn(null);

        assertThrows(IllegalArgumentException.class, () -> service.saveDefaultAttributionMember(99999L));
        verify(policyService, never()).updateDefaultAttributionMember(any());
    }

    @Test
    @DisplayName("saveDefaultAttributionMember - 传 null 清除默认归因会员")
    void saveDefaultAttributionMember_clearsWhenNull() {
        CpsDefaultAttributionMemberRespVO resp = service.saveDefaultAttributionMember(null);

        verify(policyService).updateDefaultAttributionMember(null);
        assertEquals(Boolean.FALSE, resp.getConfigured());
        assertNull(resp.getMemberId());
    }

    @Test
    @DisplayName("resolveDefaultAttributionMemberId - 会员被删除后安全回退 null")
    void resolveDefaultAttributionMemberId_returnsNullWhenMemberMissing() {
        when(policyService.getDefaultAttributionMemberId()).thenReturn(20001L);
        when(memberUserService.getUser(20001L)).thenReturn(null);

        assertNull(service.resolveDefaultAttributionMemberId());
    }

}
