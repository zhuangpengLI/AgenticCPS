package com.qiji.cps.module.cps.service.order;

import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderDO;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;

/** Called by deterministic tenant-aware background scheduling, never by chat tools. */
@Slf4j
@Service
public class CpsOrderAttributionRetryService {
    @Resource private CpsOrderMapper orderMapper;
    @Resource private CpsOrderService orderService;

    public int retryPending(int limit) {
        int attributed = 0;
        for (CpsOrderDO order : orderMapper.selectPendingAttribution(limit, LocalDateTime.now())) {
            try {
                if (orderService.retryAttribution(order.getId())) attributed++;
            } catch (RuntimeException failure) {
                // A failure in one tenant-scoped order must not stop the rest of the queue.
                orderMapper.deferAttributionRetry(order.getId(), "RETRY_FAILED:" + failure.getClass().getSimpleName(),
                        LocalDateTime.now().plusMinutes(15));
                log.warn("[attributionRetry] failed orderId={}, category={}", order.getId(),
                        failure.getClass().getSimpleName());
            }
        }
        return attributed;
    }
}
