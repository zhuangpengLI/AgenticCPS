package com.qiji.cps.module.cps.service.activity;

import com.qiji.cps.module.cps.controller.admin.activity.CpsRebateActivityController;
import com.qiji.cps.module.cps.dal.mysql.activity.CpsRebateActivityMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.bind.annotation.DeleteMapping;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CpsRebateActivityExpiryTest {

    @Test
    void cleanupUsesShanghaiCutoffAndReturnsActualAffectedCount() {
        CpsRebateActivityMapper mapper = mock(CpsRebateActivityMapper.class);
        CpsRebateActivityServiceImpl service = new CpsRebateActivityServiceImpl();
        ReflectionTestUtils.setField(service, "activityMapper", mapper);
        when(mapper.deleteExpired(any(LocalDateTime.class))).thenReturn(7);
        LocalDateTime before = LocalDateTime.now(ZoneId.of("Asia/Shanghai"));

        assertEquals(7, service.deleteExpiredActivities());

        LocalDateTime after = LocalDateTime.now(ZoneId.of("Asia/Shanghai"));
        ArgumentCaptor<LocalDateTime> cutoff = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(mapper).deleteExpired(cutoff.capture());
        assertFalse(cutoff.getValue().isBefore(before));
        assertFalse(cutoff.getValue().isAfter(after));
    }

    @Test
    void cleanupEndpointRequiresDeletePermissionAndReturnsCount() throws Exception {
        Method method = CpsRebateActivityController.class.getMethod("deleteExpiredActivities");
        assertEquals("/delete-expired", method.getAnnotation(DeleteMapping.class).value()[0]);
        assertEquals("@ss.hasPermission('cps:rebate-activity:delete')",
                method.getAnnotation(PreAuthorize.class).value());
        CpsRebateActivityService service = mock(CpsRebateActivityService.class);
        CpsRebateActivityController controller = new CpsRebateActivityController();
        ReflectionTestUtils.setField(controller, "activityService", service);
        when(service.deleteExpiredActivities()).thenReturn(3);

        assertEquals(3, controller.deleteExpiredActivities().getData());
        verify(service).deleteExpiredActivities();
    }
}
