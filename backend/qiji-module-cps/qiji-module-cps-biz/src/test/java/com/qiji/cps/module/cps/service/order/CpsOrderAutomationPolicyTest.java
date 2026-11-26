package com.qiji.cps.module.cps.service.order;

import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncPolicyDO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CpsOrderAutomationPolicyTest {
    @Test void savingConfigurationCannotOverwriteAConcurrentPlanningFrontier() {
        var mapper = org.mockito.Mockito.mock(com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncPolicyMapper.class);
        var transactions = org.mockito.Mockito.mock(org.springframework.transaction.PlatformTransactionManager.class);
        org.mockito.Mockito.when(transactions.getTransaction(org.mockito.ArgumentMatchers.any()))
                .thenReturn(new org.springframework.transaction.support.SimpleTransactionStatus());
        var service = new CpsOrderAutomationService();
        org.springframework.test.util.ReflectionTestUtils.setField(service,"policyMapper",mapper);
        org.springframework.test.util.ReflectionTestUtils.setField(service,"transactionTemplate",
                new org.springframework.transaction.support.TransactionTemplate(transactions));
        var previous = CpsOrderAutomationService.defaults("jd","official");
        previous.setId(1L); previous.setPlannedThrough(java.time.LocalDateTime.of(2026,11,26,10,0));
        var committed = CpsOrderAutomationService.defaults("jd","official");
        committed.setId(1L); committed.setPlannedThrough(java.time.LocalDateTime.of(2026,11,26,11,0));
        org.mockito.Mockito.when(mapper.find("jd","official")).thenReturn(previous);
        org.mockito.Mockito.when(mapper.lock(1L)).thenReturn(committed);
        service.savePolicy(CpsOrderAutomationService.defaults("jd","official"));
        org.mockito.Mockito.verify(mapper).updateById(org.mockito.ArgumentMatchers.argThat(
                (CpsOrderSyncPolicyDO saved) -> committed.getPlannedThrough().equals(saved.getPlannedThrough())));
    }
    @Test void platformDefaultsRespectDifferentApiContracts() {
        CpsOrderSyncPolicyDO jd = CpsOrderAutomationService.defaults("jd", "official");
        CpsOrderSyncPolicyDO csj = CpsOrderAutomationService.defaults("douyin", "csj");
        assertEquals(60, jd.getWindowMinutes());
        assertEquals(10, csj.getWindowMinutes());
        assertEquals(50, csj.getPageSize());
        assertEquals(4, jd.getQueryType());
        assertNotEquals(jd.getIntervalSeconds(), csj.getIntervalSeconds());
    }
    @Test void invalidPoliciesFailClosed() {
        CpsOrderSyncPolicyDO policy = CpsOrderAutomationService.defaults("jd", "official");
        policy.setWindowMinutes(180);
        assertThrows(IllegalArgumentException.class, () -> CpsOrderAutomationService.validate(policy));
        policy.setWindowMinutes(60);
        policy.setQueryType(2);
        assertThrows(IllegalArgumentException.class, () -> CpsOrderAutomationService.validate(policy));
    }
}
