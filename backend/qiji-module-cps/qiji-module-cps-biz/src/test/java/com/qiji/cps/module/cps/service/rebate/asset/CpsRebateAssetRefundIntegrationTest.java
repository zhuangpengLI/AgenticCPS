package com.qiji.cps.module.cps.service.rebate.asset;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.qiji.cps.framework.mybatis.core.util.MyBatisUtils;
import com.qiji.cps.framework.tenant.config.TenantProperties;
import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.framework.tenant.core.db.TenantDatabaseInterceptor;
import com.qiji.cps.framework.test.core.ut.BaseDbUnitTest;
import com.qiji.cps.module.cps.dal.dataobject.freeze.CpsFreezeConfigDO;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderDO;
import com.qiji.cps.module.cps.dal.dataobject.rebate.CpsRebateRecordDO;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderMapper;
import com.qiji.cps.module.cps.dal.mysql.rebate.CpsRebateAccountMapper;
import com.qiji.cps.module.cps.dal.mysql.rebate.CpsRebateRecordMapper;
import com.qiji.cps.module.cps.dal.mysql.rebate.CpsRebateAssetLedgerMapper;
import com.qiji.cps.module.cps.dal.mysql.rebate.CpsRebateDebtMapper;
import com.qiji.cps.module.cps.dal.mysql.freeze.CpsFreezeRecordMapper;
import com.qiji.cps.module.cps.service.freeze.CpsFreezeService;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Real transactional asset service and tenant-aware MyBatis mappers, on a private H2 database. */
@Import({CpsRebateAssetRefundIntegrationTest.Configuration.class,CpsRebateAssetServiceImpl.class,CpsMoneyConverter.class})
@TestPropertySource(properties={
        "spring.datasource.url=jdbc:h2:mem:cps-refund-assets-integration;MODE=MYSQL;DATABASE_TO_UPPER=false;DB_CLOSE_DELAY=-1;NON_KEYWORDS=value",
        "spring.sql.init.schema-locations=classpath:/sql/cps_refund_asset_integration.sql",
        "qiji.tenant.enable=true"})
@Sql(scripts="/sql/cps_refund_asset_integration_clean.sql",executionPhase=Sql.ExecutionPhase.AFTER_TEST_METHOD)
class CpsRebateAssetRefundIntegrationTest extends BaseDbUnitTest {
    @TestConfiguration(proxyBeanMethods=false)
    @EnableTransactionManagement
    static class Configuration {
        @Bean
        @org.springframework.context.annotation.Lazy(false)
        TenantLineInnerInterceptor tenantLineInnerInterceptor(MybatisPlusInterceptor interceptor) {
            var tenant=new TenantLineInnerInterceptor(new TenantDatabaseInterceptor(new TenantProperties()));
            MyBatisUtils.addInterceptor(interceptor,tenant,0); return tenant;
        }
    }
    // unit-test enables global lazy initialization. Request this bean explicitly:
    // an unrequested inner interceptor is never attached to MyBatis' outer plugin.
    @Resource private TenantLineInnerInterceptor tenantInterceptor;
    @Resource private MybatisPlusInterceptor mybatisInterceptor;
    @Resource private CpsRebateAssetService service;
    @Resource private CpsOrderMapper orderMapper;
    @Resource private CpsRebateRecordMapper recordMapper;
    @Resource private CpsRebateAccountMapper accountMapper;
    @Resource private CpsRebateAssetLedgerMapper ledgerMapper;
    @Resource private CpsRebateDebtMapper debtMapper;
    @Resource private CpsFreezeRecordMapper freezeMapper;
    @MockitoBean private CpsRebateAssetPolicyService policyService;
    @MockitoBean private CpsFreezeService freezeService;
    private final CpsMoneyConverter money=new CpsMoneyConverter();

    @BeforeEach
    void configureIsolatedTenantAndRule() {
        TenantContextHolder.setTenantId(1L);
        assertTrue(mybatisInterceptor.getInterceptors().contains(tenantInterceptor), "production tenant interceptor must be installed");
        assertInstanceOf(TenantDatabaseInterceptor.class,tenantInterceptor.getTenantLineHandler());
        lenient().when(freezeService.getActiveConfig(eq("jd"),anyLong())).thenReturn(
                CpsFreezeConfigDO.builder().id(900L).platformCode("jd").unfreezeDays(7).status(1).build());
    }
    @AfterEach
    void clearTenant() { TenantContextHolder.clear(); }

    @Test
    void creditedOrderHandlesRepeatedPartialRefundReplayAndCancellation() {
        CpsOrderDO order=settledOrder();
        original(order,33L,"SELF",1000L,2000L,"pending");
        service.creditOrderRebate(order.getId(),"integration-credit");
        assertNet(33L,1000L);
        service.reconcileOrderRefund(order.getId(),500L,"case-1-completed");
        assertNet(33L,750L);
        long journalCount=ledgerMapper.selectCount(null);
        long recordCount=recordMapper.selectCount(null);
        service.reconcileOrderRefund(order.getId(),500L,"case-1-completed");
        service.reconcileOrderRefund(order.getId(),500L,"same-cumulative-different-delivery");
        assertEquals(journalCount,ledgerMapper.selectCount(null));
        assertEquals(recordCount,recordMapper.selectCount(null));
        service.reconcileOrderRefund(order.getId(),1000L,"case-2-completed");
        assertNet(33L,500L);
        service.reconcileOrderRefund(order.getId(),500L,"case-2-cancelled");
        assertNet(33L,750L);
        service.reconcileOrderRefund(order.getId(),0L,"case-1-cancelled");
        assertNet(33L,1000L);
        assertEquals(4L,recordMapper.selectListByOrderId(order.getId()).stream().filter(r->"refund".equals(r.getRebateType())).count());
        assertTrue(recordMapper.selectListByOrderId(order.getId()).stream().filter(r->"refund".equals(r.getRebateType()))
                .allMatch(r->r.getSplitRole()==null && r.getPrecedingRebateId()!=null));
    }

    @Test
    void frozenOrderKeepsRefundRemainderFrozenThenReleasesOnlyItsNetAmount() {
        CpsOrderDO order=settledOrder();
        original(order,33L,"SELF",1000L,2000L,"pending");
        var freeze=service.createOrderRebateFreeze(order.getId(),"integration-freeze");
        assertNet(33L,1000L);
        service.reconcileOrderRefund(order.getId(),500L,"frozen-case-1");
        service.reconcileOrderRefund(order.getId(),1000L,"frozen-case-2");
        assertEquals(500L,freezeMapper.selectById(freeze.getId()).getAmountCent());
        assertEquals(500L,money.yuanToCent(accountMapper.selectByMemberId(33L).getFrozenBalance()));
        service.reconcileOrderRefund(order.getId(),500L,"frozen-case-2-cancelled");
        assertEquals(750L,freezeMapper.selectById(freeze.getId()).getAmountCent());
        service.releaseOrderRebate(freeze.getId(),CpsAssetOperatorContext.system("integration-release","isolated test"));
        assertEquals(750L,money.yuanToCent(accountMapper.selectByMemberId(33L).getAvailableBalance()));
        assertEquals(0L,money.yuanToCent(accountMapper.selectByMemberId(33L).getFrozenBalance()));
        assertNet(33L,750L);
        service.reconcileOrderRefund(order.getId(),0L,"frozen-case-1-cancelled-after-release");
        assertNet(33L,1000L);
    }

    @Test
    void cancellationRepaysRefundDebtBeforeRestoringAvailableFunds() {
        CpsOrderDO order=settledOrder();
        original(order,33L,"SELF",1000L,2000L,"pending");
        service.creditOrderRebate(order.getId(),"debt-credit");
        service.freezeAvailableForExchange(33L,800L,"test-exchange","test-exchange-freeze",
                CpsAssetOperatorContext.system("test-exchange-freeze","isolated reserve, no external exchange"));
        service.reconcileOrderRefund(order.getId(),1000L,"debt-refund");
        assertNet(33L,500L);
        assertEquals(300L,money.yuanToCent(accountMapper.selectByMemberId(33L).getDebtBalance()));
        service.reconcileOrderRefund(order.getId(),500L,"debt-partial-cancellation");
        assertNet(33L,750L);
        assertEquals(50L,money.yuanToCent(accountMapper.selectByMemberId(33L).getDebtBalance()));
        service.reconcileOrderRefund(order.getId(),0L,"debt-full-cancellation");
        assertNet(33L,1000L);
        assertEquals(0L,money.yuanToCent(accountMapper.selectByMemberId(33L).getDebtBalance()));
        assertEquals(0L,debtMapper.selectOutstandingForUpdateByMemberId(33L).stream()
                .mapToLong(d->d.getOutstandingDebtCent()).sum());
    }

    @Test
    void multipleAllocationsReconcileTogetherAndFailureRollsBackEarlierAccountWrites() {
        CpsOrderDO order=settledOrder();
        original(order,33L,"SELF",1000L,2000L,"pending");
        original(order,44L,"PARENT_L1",200L,1000L,"received");
        service.creditOrderRebate(order.getId(),"multi-self-credit");
        service.creditSplitRebate(44L,order.getId(),order.getPlatformOrderId(),"SPLIT_L1","parent-allocation",200L,"parent-credit");
        assertNet(33L,1000L); assertNet(44L,200L);
        long journalCount=ledgerMapper.selectCount(null), recordCount=recordMapper.selectCount(null);
        assertThrows(IllegalStateException.class,()->service.reconcileOrderRefund(order.getId(),1500L,"second-allocation-invalid"));
        assertEquals(journalCount,ledgerMapper.selectCount(null));
        assertEquals(recordCount,recordMapper.selectCount(null));
        assertNet(33L,1000L); assertNet(44L,200L);
        service.reconcileOrderRefund(order.getId(),500L,"multi-partial");
        assertNet(33L,750L); assertNet(44L,100L);
        service.reconcileOrderRefund(order.getId(),0L,"multi-cancel");
        assertNet(33L,1000L); assertNet(44L,200L);
        TenantContextHolder.setTenantId(2L);
        assertNull(accountMapper.selectByMemberId(33L));
        assertEquals(0L,ledgerMapper.selectCount(null));
        assertEquals(0L,recordMapper.selectCount(null));
    }

    private CpsOrderDO settledOrder() {
        CpsOrderDO order=CpsOrderDO.builder().platformCode("jd").vendorCode("official").platformOrderId("JD-LINE-1")
                .memberId(33L).attributionStatus("BOUND").orderStatus("settled").commissionAmount(new BigDecimal("20.00"))
                .realRebate(new BigDecimal("10.00")).settleTime(LocalDateTime.now().minusDays(10))
                .statusVersion(0).build();
        order.setTenantId(1L); assertEquals(1,orderMapper.insert(order)); return order;
    }
    private void original(CpsOrderDO order,long member,String role,long gross,long commission,String status) {
        var record=CpsRebateRecordDO.builder().orderId(order.getId()).memberId(member).platformCode("jd")
                .platformOrderId(order.getPlatformOrderId()).commissionAmount(money.centToYuan(commission))
                .rebateAmount(money.centToYuan(gross)).rebateAmountCent(gross).rebateRate(new BigDecimal("50.00"))
                .rebateType("rebate").splitRole(role).rebateStatus(status).idempotencyKey("original-"+role).build();
        record.setTenantId(1L); assertEquals(1,recordMapper.insert(record));
    }
    private void assertNet(long member,long expected) {
        var account=accountMapper.selectByMemberId(member); assertNotNull(account);
        assertEquals(TenantContextHolder.getRequiredTenantId(),account.getTenantId(),"new assets must inherit the verified tenant");
        long net=money.yuanToCent(account.getAvailableBalance())+money.yuanToCent(account.getFrozenBalance())
                -money.yuanToCent(account.getDebtBalance());
        assertEquals(expected,net,"available + frozen - debt must match net allocation");
        long recordNet=recordMapper.selectList().stream().filter(r->Long.valueOf(member).equals(r.getMemberId()))
                .mapToLong(r->money.yuanToCent(r.getRebateAmount())).sum();
        assertEquals(expected,recordNet,"immutable original + refund deltas must match account net");
        long ledgerNet=ledgerMapper.selectList().stream().filter(l->Long.valueOf(member).equals(l.getMemberId()))
                .mapToLong(l->l.getAvailableChangeCent()+l.getFrozenChangeCent()-l.getDebtChangeCent()).sum();
        assertEquals(expected,ledgerNet,"immutable ledger deltas must match account net");
    }
}
