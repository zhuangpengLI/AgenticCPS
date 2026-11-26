package com.qiji.cps.module.cps.service.order;

import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import jakarta.annotation.Resource;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;

/** Shared by automatic, legacy and operator sync entry points. Redis watchdog renews ownership. */
@Service
public class CpsOrderSyncLockService {
    @Resource private RedissonClient redissonClient;

    public Guard tryAcquire(String platform) {
        Long tenant = TenantContextHolder.getRequiredTenantId();
        RLock lock = redissonClient.getLock("cps:order-sync:" + tenant + ":" + platform);
        return lock.tryLock() ? new Guard(lock) : null;
    }

    public static final class Guard implements AutoCloseable {
        private final RLock lock;
        private Guard(RLock lock) { this.lock = lock; }
        public boolean isHeld() { return lock.isHeldByCurrentThread(); }
        @Override public void close() { if (isHeld()) lock.unlock(); }
    }
}
