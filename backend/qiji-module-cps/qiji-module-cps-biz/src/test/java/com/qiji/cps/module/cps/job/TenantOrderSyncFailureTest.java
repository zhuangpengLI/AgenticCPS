package com.qiji.cps.module.cps.job;

import com.qiji.cps.framework.tenant.core.job.*;
import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.framework.tenant.core.service.TenantFrameworkService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TenantOrderSyncFailureTest {
    @Test void quartzReceivesFailureAfterOtherTenantsAreAllowedToFinish() throws Throwable {
        var service = mock(TenantFrameworkService.class);
        when(service.getTenantIds()).thenReturn(List.of(1L,2L));
        var join = mock(ProceedingJoinPoint.class);
        var secondCompleted = new AtomicBoolean();
        when(join.proceed()).thenAnswer(i -> {
            if (Long.valueOf(1).equals(TenantContextHolder.getTenantId())) throw new IllegalStateException("business sync failed");
            secondCompleted.set(true); return "ok";
        });
        var annotation = CpsOrderSyncJob.class.getMethod("execute",String.class).getAnnotation(TenantJob.class);
        assertThrows(IllegalStateException.class, () -> new TenantJobAspect(service).around(join,annotation));
        assertTrue(secondCompleted.get());
    }
}
