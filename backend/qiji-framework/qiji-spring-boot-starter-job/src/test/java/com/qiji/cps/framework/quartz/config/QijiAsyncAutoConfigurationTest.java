package com.qiji.cps.framework.quartz.config;

import org.junit.jupiter.api.Test;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class QijiAsyncAutoConfigurationTest {

    @Test
    void createsBoundedDefaultTaskExecutorForSpringAsync() {
        QijiAsyncAutoConfiguration configuration = new QijiAsyncAutoConfiguration();

        ThreadPoolTaskExecutor executor = configuration.taskExecutor();

        assertNotNull(executor);
        assertEquals("async-task-", executor.getThreadNamePrefix());
        assertEquals(8, executor.getCorePoolSize());
        assertEquals(32, executor.getMaxPoolSize());
        assertEquals(500, executor.getQueueCapacity());
    }

}
