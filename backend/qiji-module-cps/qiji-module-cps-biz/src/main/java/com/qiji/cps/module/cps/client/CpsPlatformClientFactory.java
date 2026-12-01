package com.qiji.cps.module.cps.client;

import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import com.qiji.cps.module.cps.dal.dataobject.platform.CpsPlatformDO;
import com.qiji.cps.module.cps.dal.dataobject.vendor.CpsApiVendorDO;
import com.qiji.cps.module.cps.service.platform.CpsPlatformService;
import com.qiji.cps.module.cps.service.vendor.CpsApiVendorService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Comparator;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * CPS 平台客户端工厂（策略模式注册中心 + 双维度路由）
 *
 * <p>基于 Spring Bean 自动注入机制，所有实现了 {@link CpsPlatformClient} 的 Bean 在启动时
 * 自动注册到工厂，业务代码通过平台编码动态获取对应的适配器实例。</p>
 *
 * <p>新增供应商维度路由：通过 vendorCode + platformCode 双维度获取具体的
 * {@link CpsApiVendorClient} 实现，支持同一电商平台对接多个 API 供应商。</p>
 *
 * @author CPS System
 */
@Slf4j
@Component
public class CpsPlatformClientFactory {

    /**
     * 平台编码 → 客户端适配器映射表（面向业务层）
     */
    private final Map<String, CpsPlatformClient> clientMap = new ConcurrentHashMap<>();

    /**
     * vendorCode:platformCode → 供应商客户端映射表（面向底层实现）
     */
    private final Map<String, CpsApiVendorClient> vendorClientMap = new ConcurrentHashMap<>();

    /**
     * 当前请求临时指定的供应商编码；为空时使用平台配置的默认供应商。
     */
    private final ThreadLocal<String> vendorCodeOverride = new ThreadLocal<>();

    /**
     * 所有平台客户端适配器（Spring 自动注入所有实现 Bean）
     */
    @Resource
    private List<CpsPlatformClient> platformClients;

    /**
     * 所有供应商客户端（Spring 自动注入所有实现 Bean）
     */
    @Resource
    private List<CpsApiVendorClient> vendorClients;

    @Resource
    private CpsPlatformService platformService;

    @Resource
    private CpsApiVendorService vendorService;

    @PostConstruct
    public void init() {
        // 注册面向业务的平台客户端
        if (platformClients != null) {
            for (CpsPlatformClient client : platformClients) {
                clientMap.put(client.getPlatformCode(), client);
                log.info("[CpsPlatformClientFactory] 注册平台适配器: {}", client.getPlatformCode());
            }
        }
        log.info("[CpsPlatformClientFactory] 共注册 {} 个平台适配器", clientMap.size());

        // 注册供应商客户端（vendorCode:platformCode → client）
        if (vendorClients != null) {
            for (CpsApiVendorClient vendor : vendorClients) {
                String key = buildVendorKey(vendor.getVendorCode(), vendor.getPlatformCode());
                vendorClientMap.put(key, vendor);
                log.info("[CpsPlatformClientFactory] 注册供应商客户端: {}:{}", vendor.getVendorCode(), vendor.getPlatformCode());
            }
        }
        log.info("[CpsPlatformClientFactory] 共注册 {} 个供应商客户端", vendorClientMap.size());
    }

    // ==================== 平台维度（面向业务层，保持不变） ====================

    /**
     * 根据平台编码获取平台客户端适配器
     *
     * @param platformCode 平台编码
     * @return 平台客户端，若不存在则返回 null
     */
    public CpsPlatformClient getClient(String platformCode) {
        CpsPlatformClient client = clientMap.get(platformCode);
        if (client == null) {
            log.warn("[CpsPlatformClientFactory] 未找到平台适配器: {}", platformCode);
        }
        return client;
    }

    /**
     * 根据平台编码获取平台客户端适配器（必须存在，否则抛出异常）
     *
     * @param platformCode 平台编码
     * @return 平台客户端
     */
    public CpsPlatformClient getRequiredClient(String platformCode) {
        CpsPlatformClient client = clientMap.get(platformCode);
        if (client == null) {
            throw new IllegalArgumentException("未找到平台适配器: " + platformCode);
        }
        return client;
    }

    /**
     * 获取所有已注册的平台编码列表
     *
     * @return 平台编码列表
     */
    public Set<String> getRegisteredPlatformCodes() {
        return clientMap.keySet();
    }

    /**
     * 获取已启用的平台客户端列表（从数据库过滤状态）
     *
     * @return 已启用平台的客户端列表
     */
    public List<CpsPlatformClient> getEnabledClients() {
        List<CpsPlatformDO> enabledPlatforms = platformService.getEnabledPlatformList();
        return enabledPlatforms.stream()
                .filter(p -> clientMap.containsKey(p.getPlatformCode()))
                .map(p -> clientMap.get(p.getPlatformCode()))
                .toList();
    }

    // ==================== 供应商维度（新增，面向底层实现） ====================

    /**
     * 根据供应商编码和平台编码获取供应商客户端
     *
     * @param vendorCode   供应商编码，如 "dataoke"
     * @param platformCode 平台编码，如 "taobao"
     * @return 供应商客户端，若不存在则返回 null
     */
    public CpsApiVendorClient getVendorClient(String vendorCode, String platformCode) {
        String key = buildVendorKey(vendorCode, platformCode);
        CpsApiVendorClient client = vendorClientMap.get(key);
        if (client == null) {
            log.warn("[CpsPlatformClientFactory] 未找到供应商客户端: {}:{}", vendorCode, platformCode);
        }
        return client;
    }

    /**
     * 获取平台当前激活的供应商客户端
     *
     * <p>读取 cps_platform 表的 active_vendor_code 字段，找到对应的 VendorClient</p>
     *
     * @param platformCode 平台编码
     * @return 当前激活的供应商客户端，若不存在则返回 null
     */
    public CpsApiVendorClient getActiveVendorClient(String platformCode) {
        String vendorCode = resolveActiveVendorCode(platformCode);
        if (!StringUtils.hasText(vendorCode)) {
            return null;
        }
        return getVendorClient(vendorCode, platformCode);
    }

    /**
     * Select an enabled, tenant-scoped order source before opening checkpoints.
     * Keep the active supplier when capable; otherwise use configured priority.
     * A missing configuration is a skip, while an unusable configuration is a failure.
     */
    public String resolveOrderSyncVendorCode(String platformCode) {
        List<CpsApiVendorDO> enabled = vendorService.getEnabledVendorsByPlatform(platformCode);
        if (enabled == null || enabled.isEmpty()) {
            return null;
        }
        List<String> vendorCodes = filterOrderSyncVendorCodes(platformCode, enabled);
        if (vendorCodes.isEmpty()) {
            throw CpsVendorException.capabilityUnsupported(enabled.getFirst().getVendorCode(),
                    platformCode, CpsVendorCapability.ORDER_QUERY);
        }
        return vendorCodes.getFirst();
    }

    /**
     * 返回当前租户下某平台所有已启用且具备 ORDER_QUERY 能力的供应商列表（激活供应商优先）。
     * 用于切换默认供应商后仍保留历史供应商订单与售后追踪。
     */
    public List<String> resolveOrderSyncVendorCodes(String platformCode) {
        List<CpsApiVendorDO> enabled = vendorService.getEnabledVendorsByPlatform(platformCode);
        if (enabled == null || enabled.isEmpty()) {
            return List.of();
        }
        return filterOrderSyncVendorCodes(platformCode, enabled);
    }

    private List<String> filterOrderSyncVendorCodes(String platformCode, List<CpsApiVendorDO> enabled) {
        String active = resolveActiveVendorCode(platformCode);
        return enabled.stream()
                .sorted(Comparator.comparing(vendor -> !vendor.getVendorCode().equals(active)))
                .map(CpsApiVendorDO::getVendorCode)
                .distinct()
                .filter(vendorCode -> {
                    CpsApiVendorClient client = getVendorClient(vendorCode, platformCode);
                    return client != null && client.getCapabilities().contains(CpsVendorCapability.ORDER_QUERY);
                })
                .toList();
    }

    /**
     * 在当前线程中临时使用指定供应商执行回调。
     *
     * @param vendorCode 供应商编码；为空时不覆盖平台默认供应商
     * @param supplier   回调
     * @param <T>        返回类型
     * @return 回调结果
     */
    public <T> T withVendorCode(String vendorCode, Supplier<T> supplier) {
        if (!StringUtils.hasText(vendorCode)) {
            return supplier.get();
        }
        String previousVendorCode = vendorCodeOverride.get();
        vendorCodeOverride.set(vendorCode);
        try {
            return supplier.get();
        } finally {
            if (StringUtils.hasText(previousVendorCode)) {
                vendorCodeOverride.set(previousVendorCode);
            } else {
                vendorCodeOverride.remove();
            }
        }
    }

    /**
     * 在当前线程中以严格指定模式使用目标供应商执行回调（禁止适配器隐式回退到其他供应商）。
     */
    public <T> T withStrictVendorCode(String vendorCode, Supplier<T> supplier) {
        boolean strict = StringUtils.hasText(vendorCode);
        return CpsVendorRouteContext.runStrict(strict, () -> withVendorCode(vendorCode, supplier));
    }

    /**
     * 当前线程是否处于严格指定供应商模式。
     */
    public boolean isStrictVendorMode() {
        return CpsVendorRouteContext.isStrict();
    }

    public String resolveActiveVendorCode(String platformCode) {
        String overrideVendorCode = vendorCodeOverride.get();
        if (StringUtils.hasText(overrideVendorCode)) {
            return overrideVendorCode;
        }
        CpsPlatformDO platform = platformService.getPlatformByCode(platformCode);
        if (platform == null) {
            log.warn("[CpsPlatformClientFactory] 未找到平台配置: {}", platformCode);
            return null;
        }
        String vendorCode = platform.getActiveVendorCode();
        return StringUtils.hasText(vendorCode) ? vendorCode : null;
    }

    /**
     * 获取平台当前激活的供应商配置
     *
     * @param platformCode 平台编码
     * @return 供应商运行时配置
     */
    public CpsVendorConfig getActiveVendorConfig(String platformCode) {
        String vendorCode = resolveActiveVendorCode(platformCode);
        if (!StringUtils.hasText(vendorCode)) {
            return null;
        }
        return vendorService.getVendorConfig(vendorCode, platformCode);
    }

    public CpsVendorConfig getVendorConfig(String vendorCode, String platformCode) {
        if (!StringUtils.hasText(vendorCode)) {
            return getActiveVendorConfig(platformCode);
        }
        return vendorService.getVendorConfig(vendorCode, platformCode);
    }

    public List<CpsVendorDescriptor> getRegisteredVendorDescriptors() {
        return vendorClientMap.values().stream()
                .map(CpsApiVendorClient::describe)
                .filter(java.util.Objects::nonNull)
                .sorted(Comparator.comparing(CpsVendorDescriptor::getPlatformCode,
                                Comparator.nullsFirst(String::compareTo))
                        .thenComparing(CpsVendorDescriptor::getVendorCode,
                                Comparator.nullsFirst(String::compareTo)))
                .toList();
    }

    public CpsVendorDescriptor getVendorDescriptor(String vendorCode, String platformCode) {
        CpsApiVendorClient client = getVendorClient(vendorCode, platformCode);
        return client == null ? null : client.describe();
    }

    // ==================== 内部方法 ====================

    private String buildVendorKey(String vendorCode, String platformCode) {
        return vendorCode + ":" + platformCode;
    }

}
