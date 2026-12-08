package com.qiji.cps.module.cps.service.cpx;

import com.qiji.cps.framework.common.pojo.PageResult;
import com.qiji.cps.module.cps.client.CpsVendorConfigField;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformRuntimeEntryVO;
import com.qiji.cps.module.cps.controller.admin.onboarding.vo.CpsOnboardingVendorRespVO;
import com.qiji.cps.module.cps.controller.admin.onboarding.vo.CpsPlatformOnboardingDetailRespVO;
import com.qiji.cps.module.cps.controller.admin.onboarding.vo.CpsPlatformOnboardingPageReqVO;
import com.qiji.cps.module.cps.controller.admin.onboarding.vo.CpsPlatformOnboardingPageRespVO;
import com.qiji.cps.module.cps.controller.admin.onboarding.vo.CpsPlatformOnboardingPayloadRespVO;
import com.qiji.cps.module.cps.controller.admin.onboarding.vo.CpsVendorDescriptorRespVO;
import com.qiji.cps.module.cps.service.onboarding.CpsPlatformOnboardingLifecycleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * 只读聚合「平台配置中心」运行期状态与供应商能力描述符（严禁读取或返回任何明文密钥）
 */
@Component
public class CpxVendorRuntimeStatusReader {

    public static final String PLATFORM_ONBOARDING_ROUTE = "/cps-config/platform-onboarding";

    private static final Map<String, String> PLATFORM_LABELS = Map.of(
            "taobao", "淘宝联盟",
            "jd", "京东联盟",
            "pdd", "拼多多联盟",
            "douyin", "抖音精选联盟",
            "vip", "唯品会",
            "meituan", "美团联盟",
            "didi", "滴滴联盟",
            "eleme", "淘宝闪购",
            "taobao_flash", "淘宝闪购"
    );

    private final CpsPlatformOnboardingLifecycleService lifecycleService;

    @Autowired
    public CpxVendorRuntimeStatusReader(
            @Autowired(required = false) CpsPlatformOnboardingLifecycleService lifecycleService) {
        this.lifecycleService = lifecycleService;
    }

    public List<CpsVendorDescriptorRespVO> listVendorDescriptors() {
        if (lifecycleService == null) {
            return List.of();
        }
        try {
            List<CpsVendorDescriptorRespVO> descriptors = lifecycleService.getVendorDescriptors(null);
            return descriptors == null ? List.of() : descriptors;
        } catch (RuntimeException ignored) {
            return List.of();
        }
    }

    /**
     * 一次性加载单次请求共享的运行态快照，避免按供应商/平台维度重复查库
     */
    public RuntimeSnapshot loadSnapshot() {
        return loadSnapshot(null, PLATFORM_LABELS.keySet());
    }

    public RuntimeSnapshot loadSnapshot(
            List<CpsVendorDescriptorRespVO> descriptors, Collection<String> extraPlatformCodes) {
        List<CpsVendorDescriptorRespVO> descriptorList = descriptors != null ? descriptors : listVendorDescriptors();
        if (lifecycleService == null) {
            return RuntimeSnapshot.preloaded(descriptorList, Map.of(), Map.of());
        }
        Collection<String> codesToLoad = (extraPlatformCodes == null || extraPlatformCodes.isEmpty())
                ? PLATFORM_LABELS.keySet()
                : extraPlatformCodes;
        try {
            CpsPlatformOnboardingLifecycleService.OnboardingRuntimeSnapshot batch =
                    lifecycleService.loadRuntimeSnapshot(codesToLoad);
            if (batch != null) {
                return RuntimeSnapshot.preloaded(descriptorList, batch.pageByPlatform(), batch.detailByPlatform());
            }
        } catch (RuntimeException ignored) {
            // fallback to page + lazy cached detail lookup
        }
        return RuntimeSnapshot.lazyDetail(descriptorList, loadPageMap());
    }

    /**
     * 读取指定供应商在多个下游平台上的脱敏运行配置状态
     */
    public List<CpxPlatformRuntimeEntryVO> readRuntimeEntries(
            String vendorCode, List<String> platformCodes, List<CpsVendorDescriptorRespVO> descriptors) {
        if (platformCodes == null || platformCodes.isEmpty()) {
            return List.of();
        }
        RuntimeSnapshot snapshot = loadSnapshot(descriptors, platformCodes);
        return readRuntimeEntries(vendorCode, platformCodes, snapshot);
    }

    /**
     * 基于单次请求共享的快照读取脱敏运行配置状态（零额外查库）
     */
    public List<CpxPlatformRuntimeEntryVO> readRuntimeEntries(
            String vendorCode, List<String> platformCodes, RuntimeSnapshot snapshot) {
        if (platformCodes == null || platformCodes.isEmpty()) {
            return List.of();
        }
        RuntimeSnapshot effectiveSnapshot = snapshot != null ? snapshot : loadSnapshot(null, platformCodes);
        List<CpxPlatformRuntimeEntryVO> results = new ArrayList<>();
        for (String rawCode : platformCodes) {
            String platformCode = normalizePlatformCode(rawCode);
            if (!StringUtils.hasText(platformCode)) {
                continue;
            }
            results.add(buildRuntimeEntry(vendorCode, platformCode, effectiveSnapshot));
        }
        return results;
    }

    public static String buildOnboardingRoute(String platformCode, String vendorCode, String step) {
        StringBuilder sb = new StringBuilder(PLATFORM_ONBOARDING_ROUTE).append("?mode=edit");
        if (StringUtils.hasText(platformCode)) {
            sb.append("&platformCode=").append(normalizePlatformCode(platformCode));
        }
        if (StringUtils.hasText(vendorCode) && !"custom".equalsIgnoreCase(vendorCode)) {
            sb.append("&vendorCode=").append(vendorCode.trim().toLowerCase(Locale.ROOT));
        }
        if (StringUtils.hasText(step)) {
            sb.append("&step=").append(step.trim().toLowerCase(Locale.ROOT));
        }
        return sb.toString();
    }

    public static String getPlatformDisplayName(String platformCode) {
        if (!StringUtils.hasText(platformCode)) {
            return "";
        }
        String normalized = normalizePlatformCode(platformCode);
        return PLATFORM_LABELS.getOrDefault(normalized, platformCode);
    }

    public static String normalizePlatformCode(String platformCode) {
        if (!StringUtils.hasText(platformCode)) {
            return "";
        }
        String lower = platformCode.trim().toLowerCase(Locale.ROOT);
        if ("taobao_flash".equals(lower)) {
            return "eleme";
        }
        return lower;
    }

    private CpxPlatformRuntimeEntryVO buildRuntimeEntry(
            String vendorCode,
            String platformCode,
            RuntimeSnapshot snapshot) {
        String normalizedVendor = vendorCode == null ? "" : vendorCode.trim().toLowerCase(Locale.ROOT);
        CpsPlatformOnboardingPageRespVO pageItem = snapshot.getPageItem(platformCode);
        CpsPlatformOnboardingDetailRespVO detail = snapshot.getDetail(platformCode, this::loadDetailSafely);
        List<CpsVendorDescriptorRespVO> descriptors = snapshot.descriptors();
        CpsPlatformOnboardingPayloadRespVO payload = pickPayload(detail);

        CpsOnboardingVendorRespVO matchedVendor = null;
        if (payload != null && payload.getVendors() != null) {
            matchedVendor = payload.getVendors().stream()
                    .filter(v -> v != null && normalizedVendor.equalsIgnoreCase(v.getVendorCode()))
                    .findFirst()
                    .orElse(null);
        }

        CpsVendorDescriptorRespVO descriptor = descriptors.stream()
                .filter(d -> d != null
                        && normalizedVendor.equalsIgnoreCase(d.getVendorCode())
                        && platformCode.equalsIgnoreCase(d.getPlatformCode()))
                .findFirst()
                .orElse(null);

        List<String> missingFields = computeMissingCredentialFields(matchedVendor, descriptor);
        boolean vendorRegistered = matchedVendor != null;
        boolean credentialsConfigured = vendorRegistered && missingFields.isEmpty();

        boolean adzoneConfigured = (pageItem != null && StringUtils.hasText(pageItem.getRuntimeDefaultAdzoneId()))
                || (payload != null && (StringUtils.hasText(payload.getRuntimeDefaultAdzoneId())
                || (payload.getAdzones() != null && !payload.getAdzones().isEmpty())));

        boolean rebateConfigured = (pageItem != null && pageItem.getDefaultRebateRate() != null)
                || (payload != null && payload.getRebateRules() != null && !payload.getRebateRules().isEmpty());

        String connectionStatus = normalizeConnectionStatus(pageItem != null ? pageItem.getConnectionStatus() : null);
        boolean runtimeEnabled = pageItem != null && Integer.valueOf(1).equals(pageItem.getRuntimeStatus());
        int completionPercent = pageItem != null && pageItem.getCompletionPercent() != null
                ? pageItem.getCompletionPercent()
                : computeFallbackCompletion(credentialsConfigured, adzoneConfigured, rebateConfigured, runtimeEnabled);

        String suggestedStep = !credentialsConfigured ? "vendor"
                : !adzoneConfigured ? "adzone"
                : !rebateConfigured ? "rebate"
                : "review";

        return CpxPlatformRuntimeEntryVO.builder()
                .platformCode(platformCode)
                .platformName(getPlatformDisplayName(platformCode))
                .vendorCode(normalizedVendor)
                .vendorRegisteredInPlatform(vendorRegistered)
                .credentialsConfigured(credentialsConfigured)
                .missingCredentialFields(missingFields)
                .adzoneConfigured(adzoneConfigured)
                .rebateConfigured(rebateConfigured)
                .connectionStatus(connectionStatus)
                .runtimeEnabled(runtimeEnabled)
                .completionPercent(completionPercent)
                .onboardingRoute(buildOnboardingRoute(platformCode, normalizedVendor, suggestedStep))
                .build();
    }

    private List<String> computeMissingCredentialFields(
            CpsOnboardingVendorRespVO vendor, CpsVendorDescriptorRespVO descriptor) {
        List<String> requiredFields = new ArrayList<>();
        if (descriptor != null && descriptor.getConfigSchema() != null && descriptor.getConfigSchema().getFields() != null) {
            for (CpsVendorConfigField field : descriptor.getConfigSchema().getFields()) {
                if (field != null && field.isRequired()) {
                    requiredFields.add(field.getName());
                }
            }
        }
        if (requiredFields.isEmpty()) {
            requiredFields.add("appKey");
        }
        if (vendor == null) {
            return requiredFields;
        }
        List<String> missing = new ArrayList<>();
        for (String field : requiredFields) {
            if (!isFieldConfigured(vendor, field)) {
                missing.add(field);
            }
        }
        return missing;
    }

    private boolean isFieldConfigured(CpsOnboardingVendorRespVO vendor, String fieldName) {
        if (vendor.getConfiguredFields() != null && vendor.getConfiguredFields().contains(fieldName)) {
            return true;
        }
        return switch (fieldName) {
            case "appKey", "apiKey" -> Boolean.TRUE.equals(vendor.getAppKeyConfigured());
            case "appSecret" -> Boolean.TRUE.equals(vendor.getAppSecretConfigured());
            case "authToken" -> Boolean.TRUE.equals(vendor.getAuthTokenConfigured());
            case "apiBaseUrl" -> StringUtils.hasText(vendor.getApiBaseUrl());
            case "defaultAdzoneId" -> StringUtils.hasText(vendor.getDefaultAdzoneId());
            default -> Boolean.TRUE.equals(vendor.getExtraConfigConfigured());
        };
    }

    private Map<String, CpsPlatformOnboardingPageRespVO> loadPageMap() {
        Map<String, CpsPlatformOnboardingPageRespVO> map = new LinkedHashMap<>();
        if (lifecycleService == null) {
            return map;
        }
        try {
            CpsPlatformOnboardingPageReqVO req = new CpsPlatformOnboardingPageReqVO();
            req.setPageNo(1);
            req.setPageSize(100);
            PageResult<CpsPlatformOnboardingPageRespVO> page = lifecycleService.getPage(req);
            if (page != null && page.getList() != null) {
                for (CpsPlatformOnboardingPageRespVO item : page.getList()) {
                    if (item != null && StringUtils.hasText(item.getPlatformCode())) {
                        map.put(normalizePlatformCode(item.getPlatformCode()), item);
                    }
                }
            }
        } catch (RuntimeException ignored) {
            // graceful fallback when runtime onboarding tables are not initialized
        }
        return map;
    }

    private CpsPlatformOnboardingDetailRespVO loadDetailSafely(String platformCode) {
        if (lifecycleService == null) {
            return null;
        }
        try {
            return lifecycleService.getDetail(platformCode);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private CpsPlatformOnboardingPayloadRespVO pickPayload(CpsPlatformOnboardingDetailRespVO detail) {
        if (detail == null) {
            return null;
        }
        if (detail.getDraftPayload() != null) {
            return detail.getDraftPayload();
        }
        if (detail.getPayload() != null) {
            return detail.getPayload();
        }
        return detail.getRuntimePayload();
    }

    private String normalizeConnectionStatus(String raw) {
        if (!StringUtils.hasText(raw)) {
            return "UNTESTED";
        }
        String upper = raw.trim().toUpperCase(Locale.ROOT);
        if ("SUCCESS".equals(upper) || "CONNECTED".equals(upper) || "PASS".equals(upper) || "PASSED".equals(upper)) {
            return "CONNECTED";
        }
        if ("FAILED".equals(upper) || "FAIL".equals(upper)) {
            return "FAILED";
        }
        return "UNTESTED";
    }

    private int computeFallbackCompletion(
            boolean credentialsConfigured, boolean adzoneConfigured, boolean rebateConfigured, boolean runtimeEnabled) {
        int score = 0;
        if (credentialsConfigured) score += 40;
        if (adzoneConfigured) score += 25;
        if (rebateConfigured) score += 20;
        if (runtimeEnabled) score += 15;
        return score;
    }

    /**
     * 单次 HTTP 请求级运行态只读快照，避免在多个供应商与档案之间重复查询配置中心表。
     */
    public static final class RuntimeSnapshot {
        private final List<CpsVendorDescriptorRespVO> descriptors;
        private final Map<String, CpsPlatformOnboardingPageRespVO> pageByPlatform;
        private final Map<String, Optional<CpsPlatformOnboardingDetailRespVO>> detailCache;
        private final boolean preloaded;

        private RuntimeSnapshot(
                List<CpsVendorDescriptorRespVO> descriptors,
                Map<String, CpsPlatformOnboardingPageRespVO> pageByPlatform,
                Map<String, Optional<CpsPlatformOnboardingDetailRespVO>> detailCache,
                boolean preloaded) {
            this.descriptors = descriptors == null ? List.of() : descriptors;
            this.pageByPlatform = pageByPlatform == null ? Map.of() : pageByPlatform;
            this.detailCache = detailCache;
            this.preloaded = preloaded;
        }

        static RuntimeSnapshot preloaded(
                List<CpsVendorDescriptorRespVO> descriptors,
                Map<String, CpsPlatformOnboardingPageRespVO> pageByPlatform,
                Map<String, CpsPlatformOnboardingDetailRespVO> detailByPlatform) {
            Map<String, Optional<CpsPlatformOnboardingDetailRespVO>> cache = new LinkedHashMap<>();
            if (detailByPlatform != null) {
                detailByPlatform.forEach((k, v) -> cache.put(k, Optional.ofNullable(v)));
            }
            return new RuntimeSnapshot(descriptors, pageByPlatform, cache, true);
        }

        static RuntimeSnapshot lazyDetail(
                List<CpsVendorDescriptorRespVO> descriptors,
                Map<String, CpsPlatformOnboardingPageRespVO> pageByPlatform) {
            return new RuntimeSnapshot(descriptors, pageByPlatform, new LinkedHashMap<>(), false);
        }

        public List<CpsVendorDescriptorRespVO> descriptors() {
            return descriptors;
        }

        CpsPlatformOnboardingPageRespVO getPageItem(String platformCode) {
            return pageByPlatform.get(platformCode);
        }

        CpsPlatformOnboardingDetailRespVO getDetail(
                String platformCode,
                java.util.function.Function<String, CpsPlatformOnboardingDetailRespVO> loader) {
            Optional<CpsPlatformOnboardingDetailRespVO> cached = detailCache.get(platformCode);
            if (cached != null) {
                return cached.orElse(null);
            }
            if (preloaded) {
                return null;
            }
            CpsPlatformOnboardingDetailRespVO loaded = loader.apply(platformCode);
            detailCache.put(platformCode, Optional.ofNullable(loaded));
            return loaded;
        }
    }
}
