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

    @Test void produceDueWorkCoversBothNewActiveVendorAndHistoricalEnabledPolicy() {
        var policyMapper = org.mockito.Mockito.mock(com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncPolicyMapper.class);
        var platformService = org.mockito.Mockito.mock(com.qiji.cps.module.cps.service.platform.CpsPlatformService.class);
        var batchService = org.mockito.Mockito.mock(CpsOrderSyncBatchService.class);
        var clientFactory = org.mockito.Mockito.mock(com.qiji.cps.module.cps.client.CpsPlatformClientFactory.class);
        var transactions = org.mockito.Mockito.mock(org.springframework.transaction.PlatformTransactionManager.class);
        org.mockito.Mockito.when(transactions.getTransaction(org.mockito.ArgumentMatchers.any()))
                .thenReturn(new org.springframework.transaction.support.SimpleTransactionStatus());

        var service = new CpsOrderAutomationService();
        org.springframework.test.util.ReflectionTestUtils.setField(service, "policyMapper", policyMapper);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "platformService", platformService);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "batchService", batchService);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "clientFactory", clientFactory);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "transactionTemplate",
                new org.springframework.transaction.support.TransactionTemplate(transactions));

        var taobaoPlatform = com.qiji.cps.module.cps.dal.dataobject.platform.CpsPlatformDO.builder()
                .platformCode("taobao").activeVendorCode("haodanku").status(1).build();
        var oldDtkPolicy = CpsOrderAutomationService.defaults("taobao", "dataoke");
        oldDtkPolicy.setId(10L);
        oldDtkPolicy.setNextReconcileTime(java.time.LocalDateTime.now().plusDays(1));
        var newHdkPolicy = CpsOrderAutomationService.defaults("taobao", "haodanku");
        newHdkPolicy.setId(20L);
        newHdkPolicy.setNextReconcileTime(java.time.LocalDateTime.now().plusDays(1));

        org.mockito.Mockito.when(platformService.getEnabledPlatformList()).thenReturn(java.util.List.of(taobaoPlatform));
        org.mockito.Mockito.when(policyMapper.enabled()).thenReturn(java.util.List.of(oldDtkPolicy, newHdkPolicy));
        org.mockito.Mockito.when(policyMapper.lock(10L)).thenReturn(oldDtkPolicy);
        org.mockito.Mockito.when(policyMapper.lock(20L)).thenReturn(newHdkPolicy);

        int produced = service.produceDueWork();

        assertEquals(2, produced);
        org.mockito.Mockito.verify(batchService).create(
                org.mockito.ArgumentMatchers.eq("taobao"),
                org.mockito.ArgumentMatchers.eq("dataoke"),
                org.mockito.ArgumentMatchers.eq("AUTO_INCREMENTAL"),
                org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
        org.mockito.Mockito.verify(batchService).create(
                org.mockito.ArgumentMatchers.eq("taobao"),
                org.mockito.ArgumentMatchers.eq("haodanku"),
                org.mockito.ArgumentMatchers.eq("AUTO_INCREMENTAL"),
                org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }
}
