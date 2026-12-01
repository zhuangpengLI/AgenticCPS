package com.qiji.cps.module.cps.service.order;

import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderAttributionLogDO;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderDO;
import com.qiji.cps.module.cps.dal.dataobject.transfer.CpsTransferRecordDO;
import com.qiji.cps.module.cps.dal.mysql.adzone.CpsAdzoneMapper;
import com.qiji.cps.module.cps.dal.mysql.freeze.CpsFreezeRecordMapper;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderAttributionLogMapper;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderMapper;
import com.qiji.cps.module.cps.dal.mysql.rebate.CpsRebateRecordMapper;
import com.qiji.cps.module.cps.dal.mysql.transfer.CpsTransferRecordMapper;
import com.qiji.cps.module.member.api.user.MemberUserApi;
import com.qiji.cps.module.member.api.user.dto.MemberUserRespDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CpsOrderClaimServiceImplTest {

    @InjectMocks
    private CpsOrderClaimServiceImpl service;

    @Mock
    private CpsOrderMapper orderMapper;
    @Mock
    private CpsOrderAttributionLogMapper attributionLogMapper;
    @Mock
    private CpsTransferRecordMapper transferRecordMapper;
    @Mock
    private CpsAdzoneMapper adzoneMapper;
    @Mock
    private CpsRebateRecordMapper rebateRecordMapper;
    @Mock
    private CpsFreezeRecordMapper freezeRecordMapper;
    @Mock
    private MemberUserApi memberUserApi;
    @Mock
    private com.qiji.cps.module.cps.service.rebate.CpsRebateConfigService rebateConfigService;

    @Test
    void claimOrder_onlyOrderNumberCreatesPendingReviewWithoutBinding() {
        CpsOrderDO order = CpsOrderDO.builder().id(10L).platformCode("taobao")
                .platformOrderId("TB-CLAIM-1").build();
        when(orderMapper.selectByPlatformOrderId("taobao", "TB-CLAIM-1")).thenReturn(order);
        when(orderMapper.selectForUpdateById(10L)).thenReturn(order);
        when(memberUserApi.getUser(1001L)).thenReturn(member(1001L, "申领会员"));

        CpsOrderClaimResult result = service.claim(new CpsOrderClaimCommand(
                1001L, "taobao", "TB-CLAIM-1", null, null, null, "claim-1"));

        assertEquals("PENDING_REVIEW", result.status());
        verify(orderMapper, never()).bindMemberIfUnattributed(any(), any(), any(), any());
        verify(attributionLogMapper).insert(org.mockito.ArgumentMatchers.<CpsOrderAttributionLogDO>argThat(log ->
                "CLAIM".equals(log.getAction()) && "PENDING_REVIEW".equals(log.getReviewStatus())
                        && Long.valueOf(1001L).equals(log.getCandidateMemberId())));
    }

    @Test
    void claimOrder_uniqueTrustedElemeSidAutoApproves() {
        LocalDateTime orderTime = LocalDateTime.of(2026, 7, 6, 12, 0);
        CpsOrderDO order = CpsOrderDO.builder().id(11L).platformCode("eleme")
                .platformOrderId("ELM-CLAIM-1").externalInfo("Sid_123456789")
                .platformOrderTime(orderTime).build();
        when(orderMapper.selectByPlatformOrderId("eleme", "ELM-CLAIM-1")).thenReturn(order);
        when(orderMapper.selectForUpdateById(11L)).thenReturn(order);
        when(transferRecordMapper.selectValidAttributionTokenCandidates(
                eq("haodanku"), eq("eleme"), eq("SID"), eq("Sid_123456789"), eq(orderTime)))
                .thenReturn(List.of(transferRecord(31L, 1001L, "haodanku", "eleme",
                        orderTime.minusMinutes(5), orderTime.plusDays(1))));
        when(memberUserApi.getUser(1001L)).thenReturn(member(1001L, "闪购会员"));
        when(orderMapper.bindMemberIfUnattributed(11L, 1001L, "闪购会员", null, "sid")).thenReturn(1);

        CpsOrderClaimResult result = service.claim(new CpsOrderClaimCommand(
                1001L, "eleme", "ELM-CLAIM-1", null, null, null, "claim-2"));

        assertEquals("APPROVED", result.status());
        verify(orderMapper).bindMemberIfUnattributed(11L, 1001L, "闪购会员", null, "sid");
        verify(attributionLogMapper).insert(org.mockito.ArgumentMatchers.<CpsOrderAttributionLogDO>argThat(log ->
                "CLAIM_AUTO_APPROVED".equals(log.getAction()) && "APPROVED".equals(log.getReviewStatus())));
    }

    @Test
    void claimOrder_uniqueTrustedGoodsTrackingAndMeituanSidAutoApproves() {
        LocalDateTime orderTime = LocalDateTime.of(2026, 7, 6, 12, 0);
        CpsOrderDO jdOrder = CpsOrderDO.builder().id(16L).platformCode("jd").vendorCode("official")
                .platformOrderId("JD-CLAIM-1").externalInfo("c123456789abcd")
                .platformOrderTime(orderTime).commissionAmount(new BigDecimal("10.00")).build();
        when(orderMapper.selectByPlatformOrderId("jd", "JD-CLAIM-1")).thenReturn(jdOrder);
        when(orderMapper.selectForUpdateById(16L)).thenReturn(jdOrder);
        when(transferRecordMapper.selectValidAttributionTokenCandidates(
                eq("official"), eq("jd"), eq("GOODS_TRACKING"), eq("c123456789abcd"), eq(orderTime)))
                .thenReturn(List.of(transferRecord(41L, 1001L, "official", "jd",
                        orderTime.minusMinutes(10), orderTime.plusDays(30))));
        when(memberUserApi.getUser(1001L)).thenReturn(member(1001L, "京东会员"));
        when(rebateConfigService.matchRebateConfig(1001L, null, "jd")).thenReturn(
                com.qiji.cps.module.cps.dal.dataobject.rebate.CpsRebateConfigDO.builder()
                        .rebateRate(new BigDecimal("50")).build());
        when(orderMapper.bindMemberIfUnattributed(16L, 1001L, "京东会员", new BigDecimal("5.00"), "goodsTracking"))
                .thenReturn(1);

        CpsOrderClaimResult jdResult = service.claim(new CpsOrderClaimCommand(
                1001L, "jd", "JD-CLAIM-1", null, null, null, "claim-jd-1"));
        assertEquals("APPROVED", jdResult.status());

        CpsOrderDO mtOrder = CpsOrderDO.builder().id(17L).platformCode("meituan").vendorCode("official")
                .platformOrderId("MT-CLAIM-1").externalInfo("MtSid_123456789")
                .platformOrderTime(orderTime).build();
        when(orderMapper.selectByPlatformOrderId("meituan", "MT-CLAIM-1")).thenReturn(mtOrder);
        when(orderMapper.selectForUpdateById(17L)).thenReturn(mtOrder);
        when(transferRecordMapper.selectValidAttributionTokenCandidates(
                eq("official"), eq("meituan"), eq("GOODS_TRACKING"), eq("MtSid_123456789"), eq(orderTime)))
                .thenReturn(List.of());
        when(transferRecordMapper.selectValidAttributionTokenCandidates(
                eq("official"), eq("meituan"), eq("SID"), eq("MtSid_123456789"), eq(orderTime)))
                .thenReturn(List.of(transferRecord(42L, 1001L, "official", "meituan",
                        orderTime.minusMinutes(3), orderTime.plusDays(7))));
        when(orderMapper.bindMemberIfUnattributed(17L, 1001L, "京东会员", null, "sid")).thenReturn(1);

        CpsOrderClaimResult mtResult = service.claim(new CpsOrderClaimCommand(
                1001L, "meituan", "MT-CLAIM-1", null, null, null, "claim-mt-1"));
        assertEquals("APPROVED", mtResult.status());
    }

    @Test
    void claimOrder_missingOrderTimeOrPostOrderTokenFallsBackToPendingReview() {
        CpsOrderDO noOrderTime = CpsOrderDO.builder().id(21L).platformCode("jd").vendorCode("official")
                .platformOrderId("JD-NO-TIME").externalInfo("c123456789abcd").build();
        when(orderMapper.selectByPlatformOrderId("jd", "JD-NO-TIME")).thenReturn(noOrderTime);
        when(orderMapper.selectForUpdateById(21L)).thenReturn(noOrderTime);
        when(memberUserApi.getUser(1001L)).thenReturn(member(1001L, "申领会员"));

        CpsOrderClaimResult noTimeRes = service.claim(new CpsOrderClaimCommand(
                1001L, "jd", "JD-NO-TIME", null, null, null, "claim-no-time"));
        assertEquals("PENDING_REVIEW", noTimeRes.status());
        verify(transferRecordMapper, never()).selectValidAttributionTokenCandidates(any(), any(), any(), any(), any());

        LocalDateTime orderTime = LocalDateTime.of(2026, 7, 6, 12, 0);
        CpsOrderDO postTransfer = CpsOrderDO.builder().id(22L).platformCode("jd").vendorCode("official")
                .platformOrderId("JD-POST-TOKEN").externalInfo("c123456789abcd")
                .platformOrderTime(orderTime).build();
        when(orderMapper.selectByPlatformOrderId("jd", "JD-POST-TOKEN")).thenReturn(postTransfer);
        when(orderMapper.selectForUpdateById(22L)).thenReturn(postTransfer);
        when(transferRecordMapper.selectValidAttributionTokenCandidates(
                eq("official"), eq("jd"), eq("GOODS_TRACKING"), eq("c123456789abcd"), eq(orderTime)))
                .thenReturn(List.of(transferRecord(43L, 1001L, "official", "jd",
                        orderTime.plusMinutes(1), orderTime.plusDays(1))));

        CpsOrderClaimResult postRes = service.claim(new CpsOrderClaimCommand(
                1001L, "jd", "JD-POST-TOKEN", null, null, null, "claim-post-token"));
        assertEquals("PENDING_REVIEW", postRes.status());
    }

    @Test
    void claimOrder_conflictingCrossSourceOrDuplicateTokenEvidenceReturnsConflict() {
        LocalDateTime orderTime = LocalDateTime.of(2026, 7, 6, 12, 0);
        CpsOrderDO dupTokenOrder = CpsOrderDO.builder().id(23L).platformCode("jd").vendorCode("official")
                .platformOrderId("JD-DUP-TOKEN").externalInfo("c123456789abcd").adzoneId("pid-member-1001")
                .platformOrderTime(orderTime).build();
        when(orderMapper.selectByPlatformOrderId("jd", "JD-DUP-TOKEN")).thenReturn(dupTokenOrder);
        when(orderMapper.selectForUpdateById(23L)).thenReturn(dupTokenOrder);
        when(memberUserApi.getUser(1001L)).thenReturn(member(1001L, "申领会员"));
        when(transferRecordMapper.selectValidAttributionTokenCandidates(
                eq("official"), eq("jd"), eq("GOODS_TRACKING"), eq("c123456789abcd"), eq(orderTime)))
                .thenReturn(List.of(
                        CpsTransferRecordDO.builder().id(51L).memberId(1001L).build(),
                        CpsTransferRecordDO.builder().id(52L).memberId(2002L).build()));

        CpsOrderClaimResult dupRes = service.claim(new CpsOrderClaimCommand(
                1001L, "jd", "JD-DUP-TOKEN", null, null, null, "claim-dup-token"));
        assertEquals("CONFLICT", dupRes.status());
        verify(adzoneMapper, never()).selectActiveMemberAdzone(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString());
    }

    private CpsTransferRecordDO transferRecord(Long id, Long memberId, String vendorCode, String platformCode,
                                               LocalDateTime createTime, LocalDateTime expireTime) {
        CpsTransferRecordDO record = CpsTransferRecordDO.builder()
                .id(id)
                .memberId(memberId)
                .vendorCode(vendorCode)
                .platformCode(platformCode)
                .expireTime(expireTime)
                .build();
        record.setCreateTime(createTime);
        return record;
    }

    @Test
    void claimOrder_boundToAnotherMemberReturnsConflictWithoutIdentityLeak() {
        CpsOrderDO order = CpsOrderDO.builder().id(12L).platformCode("taobao")
                .platformOrderId("TB-CLAIM-2").memberId(2002L).build();
        when(orderMapper.selectByPlatformOrderId("taobao", "TB-CLAIM-2")).thenReturn(order);
        when(orderMapper.selectForUpdateById(12L)).thenReturn(order);
        when(memberUserApi.getUser(1001L)).thenReturn(member(1001L, "申领会员"));

        CpsOrderClaimResult result = service.claim(new CpsOrderClaimCommand(
                1001L, "taobao", "TB-CLAIM-2", null, null, null, "claim-3"));

        assertEquals("CONFLICT", result.status());
        assertEquals(false, result.message().contains("2002"));
        verify(orderMapper, never()).bindMemberIfUnattributed(any(), any(), any(), any());
    }

    @Test
    void claimOrder_sameMemberIsIdempotentSuccess() {
        CpsOrderDO order = CpsOrderDO.builder().id(13L).platformCode("taobao")
                .platformOrderId("TB-CLAIM-3").memberId(1001L).build();
        when(orderMapper.selectByPlatformOrderId("taobao", "TB-CLAIM-3")).thenReturn(order);
        when(orderMapper.selectForUpdateById(13L)).thenReturn(order);
        when(memberUserApi.getUser(1001L)).thenReturn(member(1001L, "申领会员"));

        CpsOrderClaimResult result = service.claim(new CpsOrderClaimCommand(
                1001L, "taobao", "TB-CLAIM-3", null, null, null, "claim-4"));

        assertEquals("APPROVED", result.status());
        verify(orderMapper, never()).bindMemberIfUnattributed(any(), any(), any(), any());
    }

    @Test
    void reviewPendingClaim_approvesWithConditionalBindAndAppendOnlyDecision() {
        CpsOrderAttributionLogDO claim = CpsOrderAttributionLogDO.builder().id(51L).orderId(14L)
                .platformCode("taobao").platformOrderId("TB-CLAIM-4").candidateMemberId(1001L)
                .action("CLAIM").reviewStatus("PENDING_REVIEW").build();
        CpsOrderDO order = CpsOrderDO.builder().id(14L).platformCode("taobao")
                .platformOrderId("TB-CLAIM-4").build();
        when(attributionLogMapper.selectForUpdateById(51L)).thenReturn(claim);
        when(orderMapper.selectForUpdateById(14L)).thenReturn(order);
        when(memberUserApi.getUser(1001L)).thenReturn(member(1001L, "审核会员"));
        when(orderMapper.bindMemberIfUnattributed(14L, 1001L, "审核会员", "manualClaim")).thenReturn(1);

        CpsOrderClaimResult result = service.review(new CpsOrderClaimReviewCommand(
                51L, true, 9001L, "订单截图与联盟后台一致"));

        assertEquals("APPROVED", result.status());
        verify(attributionLogMapper).updateClaimReview(51L, "APPROVED", "订单截图与联盟后台一致", 9001L);
        verify(attributionLogMapper).insert(org.mockito.ArgumentMatchers.<CpsOrderAttributionLogDO>argThat(log ->
                "APPROVED".equals(log.getAction()) && "APPROVED".equals(log.getReviewStatus())));
    }

    @Test
    void reviewPendingClaim_rejectsBindingWhenOrderHasAssetActivity() {
        CpsOrderAttributionLogDO claim = CpsOrderAttributionLogDO.builder().id(52L).orderId(15L)
                .platformCode("taobao").platformOrderId("TB-CLAIM-5").candidateMemberId(1001L)
                .action("CLAIM").reviewStatus("PENDING_REVIEW").build();
        CpsOrderDO order = CpsOrderDO.builder().id(15L).platformCode("taobao")
                .platformOrderId("TB-CLAIM-5").realRebate(BigDecimal.ONE).build();
        when(attributionLogMapper.selectForUpdateById(52L)).thenReturn(claim);
        when(orderMapper.selectForUpdateById(15L)).thenReturn(order);

        CpsOrderClaimResult result = service.review(new CpsOrderClaimReviewCommand(
                52L, true, 9001L, "尝试审核"));

        assertEquals("ASSET_LOCKED", result.status());
        verify(orderMapper, never()).bindMemberIfUnattributed(any(), any(), any(), any());
        verify(attributionLogMapper).updateClaimReview(52L, "REJECTED", "订单已有返利资产活动，禁止直接绑定", 9001L);
    }

    @Test
    void claimOrder_rejectsIdempotencyKeyOwnedByAnotherMember() {
        when(attributionLogMapper.selectByIdempotencyKey("shared-key"))
                .thenReturn(CpsOrderAttributionLogDO.builder().candidateMemberId(2002L).build());

        assertThrows(com.qiji.cps.framework.common.exception.ServiceException.class,
                () -> service.claim(new CpsOrderClaimCommand(
                        1001L, "taobao", "TB-CLAIM-6", null, null, null, "shared-key")));

        verify(orderMapper, never()).selectByPlatformOrderId(any(), any());
    }

    private MemberUserRespDTO member(Long id, String nickname) {
        MemberUserRespDTO member = new MemberUserRespDTO();
        member.setId(id);
        member.setNickname(nickname);
        return member;
    }
}
