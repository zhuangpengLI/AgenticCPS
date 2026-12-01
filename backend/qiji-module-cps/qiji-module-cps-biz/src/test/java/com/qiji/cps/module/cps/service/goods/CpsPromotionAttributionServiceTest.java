package com.qiji.cps.module.cps.service.goods;

import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkResult;
import com.qiji.cps.module.cps.dal.dataobject.transfer.CpsTransferRecordDO;
import com.qiji.cps.module.cps.dal.mysql.transfer.CpsTransferRecordMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CpsPromotionAttributionServiceTest {
    @InjectMocks private CpsPromotionAttributionService service;
    @Mock private CpsTransferRecordMapper mapper;
    @AfterEach void clear() { TenantContextHolder.clear(); }
    @Test void successfulLinkRegistersExactTenantMemberVendorAndBoundedOpaqueToken() {
        TenantContextHolder.setTenantId(7L); String token=service.newToken();
        assertTrue(token.matches("[a-z0-9]{14}"));
        service.record(22L,"jd","official","sku1","pid",token,CpsPromotionLinkResult.builder().shortUrl("https://example.invalid/link").build());
        var record=ArgumentCaptor.forClass(CpsTransferRecordDO.class);verify(mapper).insert(record.capture());
        assertEquals(7L,record.getValue().getTenantId());assertEquals(22L,record.getValue().getMemberId());
        assertEquals(token,record.getValue().getAttributionToken());assertEquals("GOODS_TRACKING",record.getValue().getAttributionType());
        assertNotNull(record.getValue().getExpireTime());
    }
    @Test void failedOrUntrustedPromotionCannotCreateAUsableBinding() {
        assertThrows(IllegalArgumentException.class,()->service.record(null,"jd","official","sku","pid","c123456789abcd",null));
        service.record(22L,"jd","official","sku","pid","c123456789abcd",null);
        verifyNoInteractions(mapper);
    }
    @Test void mobileOnlyPromotionRegistersItsTokenBeforeReturningTheLink() {
        TenantContextHolder.setTenantId(7L);
        service.record(22L,"meituan","official","sku1","pid","c123456789abcd",
                CpsPromotionLinkResult.builder().mobileUrl("https://example.invalid/mobile").build());
        var record=ArgumentCaptor.forClass(CpsTransferRecordDO.class);
        verify(mapper).insert(record.capture());
        assertEquals("https://example.invalid/mobile",record.getValue().getPromotionUrl());
        assertEquals("c123456789abcd",record.getValue().getAttributionToken());
    }
    @Test void commandOnlyPromotionStillRegistersTrackingTokenWithTaoCommand() {
        TenantContextHolder.setTenantId(7L);
        service.record(22L, "douyin", "official", "sku-dy", "pid_1", "c123456789abcd",
                CpsPromotionLinkResult.builder().tpwd("8.88 复制打开抖音查看商品").build());
        var record = ArgumentCaptor.forClass(CpsTransferRecordDO.class);
        verify(mapper).insert(record.capture());
        assertNull(record.getValue().getPromotionUrl());
        assertEquals("8.88 复制打开抖音查看商品", record.getValue().getTaoCommand());
        assertEquals("c123456789abcd", record.getValue().getAttributionToken());
    }
    @Test void supportsAllDynamicTokenPlatformsWhileExcludingTaobao() {
        assertTrue(CpsPromotionAttributionService.supports("jd", "official"));
        assertTrue(CpsPromotionAttributionService.supports("jd", "haodanku"));
        assertTrue(CpsPromotionAttributionService.supports("jd", "dataoke"));
        assertTrue(CpsPromotionAttributionService.supports("jd", "dingdanxia"));
        assertTrue(CpsPromotionAttributionService.supports("douyin", "csj"));
        assertTrue(CpsPromotionAttributionService.supports("douyin", "official"));
        assertTrue(CpsPromotionAttributionService.supports("meituan", "official"));
        assertTrue(CpsPromotionAttributionService.supports("pdd", "haodanku"));
        assertTrue(CpsPromotionAttributionService.supports("pdd", "dataoke"));
        assertTrue(CpsPromotionAttributionService.supports("pdd", "dingdanxia"));
        assertTrue(CpsPromotionAttributionService.supports("vip", "official"));
        assertTrue(CpsPromotionAttributionService.supports("vip", "haodanku"));
        assertTrue(CpsPromotionAttributionService.supports("vip", "dingdanxia"));
        assertFalse(CpsPromotionAttributionService.supports("taobao", "dataoke"));
        assertFalse(CpsPromotionAttributionService.supports("taobao", "haodanku"));
        assertFalse(CpsPromotionAttributionService.supports("taobao", "dingdanxia"));
        assertFalse(CpsPromotionAttributionService.supports("taobao", "official"));
    }
}
