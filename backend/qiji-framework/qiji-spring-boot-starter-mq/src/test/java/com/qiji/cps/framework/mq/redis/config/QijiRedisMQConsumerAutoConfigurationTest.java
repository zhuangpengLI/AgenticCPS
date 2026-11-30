package com.qiji.cps.framework.mq.redis.config;

import com.qiji.cps.framework.mq.redis.core.RedisMQTemplate;
import com.qiji.cps.framework.mq.redis.core.pubsub.AbstractRedisChannelMessage;
import com.qiji.cps.framework.mq.redis.core.pubsub.AbstractRedisChannelMessageListener;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class QijiRedisMQConsumerAutoConfigurationTest {

    @Test
    void configuresSubscriptionRegistrationTimeoutForRedisMessageListenerContainer() {
        QijiRedisMQConsumerAutoConfiguration configuration = new QijiRedisMQConsumerAutoConfiguration();
        RedisConnectionFactory connectionFactory = (RedisConnectionFactory) Proxy.newProxyInstance(
                RedisConnectionFactory.class.getClassLoader(),
                new Class<?>[]{RedisConnectionFactory.class},
                (proxy, method, args) -> null);
        StringRedisTemplate redisTemplate = new StringRedisTemplate();
        redisTemplate.setConnectionFactory(connectionFactory);
        RedisMQTemplate redisMQTemplate = new RedisMQTemplate(redisTemplate);

        TestChannelMessageListener listener = new TestChannelMessageListener();
        RedisMessageListenerContainer container = configuration.redisMessageListenerContainer(
                redisMQTemplate, List.of(listener), Duration.ofSeconds(15));

        assertSame(connectionFactory, container.getConnectionFactory());
        assertEquals(15_000L, container.getMaxSubscriptionRegistrationWaitingTime());
    }

    public static class TestChannelMessage extends AbstractRedisChannelMessage {
    }

    static class TestChannelMessageListener extends AbstractRedisChannelMessageListener<TestChannelMessage> {
        @Override
        public void onMessage(TestChannelMessage message) {
        }
    }

}
