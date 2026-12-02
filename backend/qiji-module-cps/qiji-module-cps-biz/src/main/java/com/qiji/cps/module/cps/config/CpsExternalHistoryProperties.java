package com.qiji.cps.module.cps.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * CPS 商品外部历史参考（如好单库历史走势/最佳/推广方案）配置项。
 *
 * <p>仅用于管理后台运营参考展示，支持随时通过 {@code enabled=false} 关闭。</p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "qiji.cps.external-history")
public class CpsExternalHistoryProperties {

    /**
     * 是否开启管理后台外部历史参考代理能力（默认开启，可配置一键关闭）。
     */
    private boolean enabled = true;

    /**
     * 当前激活的外部历史数据提供方编码（如 haodanku / dingdanxia / none）。
     */
    private String provider = "haodanku";

    /**
     * 好单库官网基础地址。
     */
    private String haodankuBaseUrl = "https://www.haodanku.com";

    /**
     * 外部 HTTP 请求超时时间（毫秒，建议 <= 2000ms）。
     */
    private int timeoutMs = 2000;

    /**
     * 有数据时 Redis 缓存有效期（秒，默认 3 小时 = 10800 秒）。
     */
    private long cacheTtlSeconds = 10800L;

    /**
     * 无数据或降级时 Redis 短缓存有效期（秒，默认 30 分钟 = 1800 秒，防穿透）。
     */
    private long emptyCacheTtlSeconds = 1800L;

    /**
     * 连续失败触发熔断的次数阈值。
     */
    private int circuitBreakerFailureThreshold = 5;

    /**
     * 熔断开启后的冷却时间（秒，默认 5 分钟 = 300 秒）。
     */
    private long circuitBreakerOpenSeconds = 300L;
}
