package com.qiji.cps.module.cps.service.cpx;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformOnboardingGuideVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformPreflightReqVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformPreflightRespVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformProfileRespVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformTemplateRespVO;
import com.qiji.cps.module.cps.dal.dataobject.cpx.CpxPlatformProfileDO;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * CPX 平台对接就绪度评估器与预检校验器
 */
@Component
public class CpxPlatformOnboardingEvaluator {

    private static final String GUIDE_KEY = "onboardingGuide";
    private static final ZoneId SHANGHAI_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Pattern IPV4_CIDR_PATTERN = Pattern.compile(
            "^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})(?:/(\\d{1,2}))?$");
    private static final Pattern DOMAIN_PATTERN = Pattern.compile(
            "^(?:\\*\\.)?(?:[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?\\.)+[a-zA-Z]{2,63}$");
    private static final Set<String> ELIGIBILITY_STATUSES = Set.of("PENDING", "APPLYING", "SATISFIED", "NOT_APPLICABLE");
    private static final Set<String> MATERIAL_STATUSES = Set.of("NOT_READY", "READY", "VERIFIED");

    private final ObjectMapper objectMapper;
    private final CpxPlatformTemplateRegistry templateRegistry;

    public CpxPlatformOnboardingEvaluator(ObjectMapper objectMapper, CpxPlatformTemplateRegistry templateRegistry) {
        this.objectMapper = objectMapper;
        this.templateRegistry = templateRegistry;
    }

    /**
     * 将结构化引导配置安全合并至 extra_config JSON，保留历史未知键
     */
    public String mergeExtraConfig(String rawExtraConfig, CpxPlatformOnboardingGuideVO guide) {
        if (guide == null) {
            return rawExtraConfig;
        }
        Map<String, Object> root = parseExtraConfigMap(rawExtraConfig);
        CpxPlatformOnboardingGuideVO normalized = normalizeGuide(guide, guide.getTemplateCode());
        root.put(GUIDE_KEY, normalized);
        try {
            return objectMapper.writeValueAsString(root);
        } catch (Exception ex) {
            throw new IllegalArgumentException("无法序列化平台对接引导配置: " + ex.getMessage(), ex);
        }
    }

    /**
     * 从 extra_config 中解析引导配置；若为旧记录则按平台编码自动匹配默认检查清单
     */
    public CpxPlatformOnboardingGuideVO parseGuide(String rawExtraConfig, String platformCode) {
        Map<String, Object> root = parseExtraConfigMap(rawExtraConfig);
        Object node = root.get(GUIDE_KEY);
        if (node != null) {
            try {
                CpxPlatformOnboardingGuideVO parsed = objectMapper.convertValue(node, CpxPlatformOnboardingGuideVO.class);
                return normalizeGuide(parsed, platformCode);
            } catch (IllegalArgumentException ignored) {
                // fallback to default template below
            }
        }
        return buildDefaultGuide(platformCode);
    }

    public CpxPlatformProfileRespVO toProfileResp(CpxPlatformProfileDO profile) {
        if (profile == null) {
            return null;
        }
        CpxPlatformOnboardingGuideVO guide = parseGuide(profile.getExtraConfig(), profile.getPlatformCode());
        CpxPlatformPreflightReqVO req = new CpxPlatformPreflightReqVO();
        req.setId(profile.getId());
        req.setPlatformCode(profile.getPlatformCode());
        req.setPlatformName(profile.getPlatformName());
        req.setSupportedMethods(profile.getSupportedMethods());
        req.setApiBaseUrl(profile.getApiBaseUrl());
        req.setCallbackUrl(profile.getCallbackUrl());
        req.setImportTemplate(profile.getImportTemplate());
        req.setHealthStatus(profile.getHealthStatus());
        req.setStatus(profile.getStatus());
        req.setExtraConfig(profile.getExtraConfig());
        req.setOnboardingGuide(guide);

        CpxPlatformPreflightRespVO preflight = preflight(req);
        return CpxPlatformProfileRespVO.builder()
                .id(profile.getId())
                .platformCode(profile.getPlatformCode())
                .platformName(profile.getPlatformName())
                .platformLogo(profile.getPlatformLogo())
                .supportedMethods(profile.getSupportedMethods())
                .apiBaseUrl(profile.getApiBaseUrl())
                .callbackUrl(profile.getCallbackUrl())
                .importTemplate(profile.getImportTemplate())
                .healthStatus(profile.getHealthStatus())
                .status(profile.getStatus())
                .remark(profile.getRemark())
                .extraConfig(profile.getExtraConfig())
                .createTime(profile.getCreateTime())
                .updateTime(profile.getUpdateTime())
                .onboardingGuide(guide)
                .onboardingStage(preflight.getOnboardingStage())
                .onboardingStageLabel(preflight.getOnboardingStageLabel())
                .readinessPercent(preflight.getReadinessPercent())
                .blockingCount(preflight.getBlockingCount())
                .warningCount(preflight.getWarningCount())
                .eligibilityDoneCount(preflight.getEligibilityDoneCount())
                .eligibilityTotalCount(preflight.getEligibilityTotalCount())
                .materialDoneCount(preflight.getMaterialDoneCount())
                .materialTotalCount(preflight.getMaterialTotalCount())
                .whitelistConfigured(preflight.getWhitelistConfigured())
                .callbackConfigured(preflight.getCallbackConfigured())
                .preflightPassed(preflight.getPassed())
                .missingItems(preflight.getMissingItems())
                .build();
    }

    public CpxPlatformPreflightRespVO preflight(CpxPlatformPreflightReqVO req) {
        CpxPlatformOnboardingGuideVO guide = req.getOnboardingGuide() != null
                ? normalizeGuide(req.getOnboardingGuide(), req.getPlatformCode())
                : parseGuide(req.getExtraConfig(), req.getPlatformCode());

        List<CpxPlatformPreflightRespVO.CheckItem> items = new ArrayList<>();
        List<String> missingItems = new ArrayList<>();

        // Step 0: 基础档案校验
        int baseChecks = 3;
        int basePassed = 0;
        if (StringUtils.hasText(req.getPlatformCode()) && StringUtils.hasText(req.getPlatformName())) {
            basePassed++;
            items.add(check("BASE_IDENTITY", "基础档案", 0, "平台编码与名称已配置", "PASS",
                    "平台编码与展示名称有效。", null));
        } else {
            missingItems.add("完善平台编码与名称");
            items.add(check("BASE_IDENTITY", "基础档案", 0, "平台编码或名称缺失", "BLOCK",
                    "请填写唯一的平台编码和展示名称。", "去完善基础档案"));
        }

        if (StringUtils.hasText(req.getSupportedMethods())) {
            basePassed++;
            items.add(check("BASE_METHODS", "基础档案", 0, "支持计费方式已选择", "PASS",
                    "已配置计费方式：" + req.getSupportedMethods(), null));
        } else {
            missingItems.add("选择支持的计费方式");
            items.add(check("BASE_METHODS", "基础档案", 0, "未配置支持计费方式", "BLOCK",
                    "请至少选择一种计费方式（如 CPS/CPA/CPL）。", "去选择计费方式"));
        }

        boolean apiUrlValid = false;
        if (!StringUtils.hasText(req.getApiBaseUrl())) {
            missingItems.add("填写平台 API 基础地址");
            items.add(check("API_URL_MISSING", "基础档案", 0, "API 基础地址缺失", "BLOCK",
                    "请填写第三方平台开放 API 基础地址（HTTPS）。", "去填写 API 地址"));
        } else if (!isSafePublicHttpUrl(req.getApiBaseUrl())) {
            missingItems.add("修正非法的 API 基础地址");
            items.add(check("API_URL_SSRF", "基础档案", 0, "API 地址不合法或指向内网地址", "BLOCK",
                    "仅允许公网可访问的 HTTP/HTTPS 域名或公网地址，已拦截内网/回环/元数据地址。", "去修正 API 地址"));
        } else {
            apiUrlValid = true;
            basePassed++;
            if (req.getApiBaseUrl().trim().toLowerCase(Locale.ROOT).startsWith("http://")) {
                items.add(check("API_URL_HTTPS_WARN", "基础档案", 0, "建议 API 地址使用 HTTPS", "WARN",
                        "当前 API 地址为 HTTP 协议，生产环境强烈建议升级为 HTTPS。", "查看 API 地址"));
            } else {
                items.add(check("API_URL_OK", "基础档案", 0, "API 基础地址校验通过", "PASS",
                        "API 地址格式规范且符合公网 HTTPS 安全要求。", null));
            }
        }

        // Step 1: 接入资格检查
        List<CpxPlatformOnboardingGuideVO.EligibilityItem> eligibilityList = guide.getEligibilityItems();
        List<CpxPlatformOnboardingGuideVO.EligibilityItem> requiredEligibility = eligibilityList.stream()
                .filter(e -> !Boolean.FALSE.equals(e.getRequired()))
                .toList();
        int eligibilityTotal = requiredEligibility.size();
        int eligibilityDone = (int) requiredEligibility.stream()
                .filter(e -> isEligibilitySatisfied(e.getStatus()))
                .count();
        boolean eligibilityAllPassed = eligibilityTotal == 0 || eligibilityDone == eligibilityTotal;
        if (eligibilityAllPassed) {
            items.add(check("ELIGIBILITY_READY", "接入资格", 1, "必填接入资格已全部满足", "PASS",
                    String.format("已完成 %d/%d 项必填接入资格自查。", eligibilityDone, eligibilityTotal), null));
        } else {
            int remaining = eligibilityTotal - eligibilityDone;
            missingItems.add(String.format("尚有 %d 项必填接入资格未满足", remaining));
            items.add(check("ELIGIBILITY_INCOMPLETE", "接入资格", 1, "必填接入资格未全部满足", "BLOCK",
                    String.format("当前已完成 %d/%d 项必填资格自查，请完成主体资质、媒体备案或 API 权限核验。", eligibilityDone, eligibilityTotal),
                    "去完成资格检查"));
        }

        // Step 2: 接入材料准备
        List<CpxPlatformOnboardingGuideVO.MaterialItem> materialList = guide.getMaterialItems();
        List<CpxPlatformOnboardingGuideVO.MaterialItem> requiredMaterials = materialList.stream()
                .filter(m -> !Boolean.FALSE.equals(m.getRequired()))
                .toList();
        int materialTotal = requiredMaterials.size();
        int materialDone = (int) requiredMaterials.stream()
                .filter(m -> isMaterialReady(m.getStatus()))
                .count();
        boolean materialAllReady = materialTotal == 0 || materialDone == materialTotal;
        if (materialAllReady) {
            items.add(check("MATERIALS_READY", "接入材料", 2, "必填接入材料已全部备齐", "PASS",
                    String.format("已完成 %d/%d 项必填接入材料准备。", materialDone, materialTotal), null));
        } else {
            int remaining = materialTotal - materialDone;
            missingItems.add(String.format("尚有 %d 项必填接入材料未备齐", remaining));
            items.add(check("MATERIALS_INCOMPLETE", "接入材料", 2, "必填接入材料未备齐", "BLOCK",
                    String.format("当前已备齐 %d/%d 项必填材料，请按获取路径核对凭证与推广位清单。", materialDone, materialTotal),
                    "去准备接入材料"));
        }

        // Step 3: 白名单与回调配置
        CpxPlatformOnboardingGuideVO.WhitelistConfig wl = guide.getWhitelistConfig();
        List<String> invalidOutboundIps = findInvalidIpOrCidrs(wl.getServerOutboundIps());
        List<String> invalidCallbackIps = findInvalidIpOrCidrs(wl.getPlatformCallbackIps());
        List<String> invalidDomains = new ArrayList<>();
        invalidDomains.addAll(findInvalidDomains(wl.getOauthRedirectDomains()));
        invalidDomains.addAll(findInvalidDomains(wl.getSafeDomains()));

        boolean callbackUrlValid = false;
        if (!StringUtils.hasText(req.getCallbackUrl())) {
            missingItems.add("配置平台事件回调地址");
            items.add(check("CALLBACK_URL_MISSING", "白名单与回调", 3, "回调地址未配置", "BLOCK",
                    "请填写我方接收第三方平台事件/订单通知的公网 HTTPS 回调地址。", "去配置回调地址"));
        } else if (!isSafePublicHttpUrl(req.getCallbackUrl())) {
            missingItems.add("修正非法的回调地址");
            items.add(check("CALLBACK_URL_SSRF", "白名单与回调", 3, "回调地址不合法或指向内网地址", "BLOCK",
                    "回调地址必须为公网可访问的 HTTP/HTTPS 地址，禁止使用 localhost、内网 IP 或云元数据地址。", "去修正回调地址"));
        } else {
            callbackUrlValid = true;
            if (req.getCallbackUrl().trim().toLowerCase(Locale.ROOT).startsWith("http://")) {
                items.add(check("CALLBACK_URL_HTTPS_WARN", "白名单与回调", 3, "建议回调地址启用 HTTPS", "WARN",
                        "生产环境第三方平台普遍强制要求 HTTPS 回调地址，请确认证书已生效。", "检查回调地址"));
            } else {
                items.add(check("CALLBACK_URL_OK", "白名单与回调", 3, "回调地址安全校验通过", "PASS",
                        "回调地址为公网 HTTPS 地址，格式规范。", null));
            }
        }

        boolean ipFormatValid = true;
        if (!invalidOutboundIps.isEmpty()) {
            ipFormatValid = false;
            missingItems.add("修正格式错误的出口 IP 白名单");
            items.add(check("WHITELIST_OUTBOUND_IP_INVALID", "白名单与回调", 3, "我方出口 IP 白名单格式错误", "BLOCK",
                    "以下出口 IP/CIDR 格式非法：" + String.join(", ", invalidOutboundIps), "去修正出口 IP"));
        }
        if (!invalidCallbackIps.isEmpty()) {
            ipFormatValid = false;
            missingItems.add("修正格式错误的平台回调来源 IP");
            items.add(check("WHITELIST_CALLBACK_IP_INVALID", "白名单与回调", 3, "平台回调来源 IP 格式错误", "BLOCK",
                    "以下来源 IP/CIDR 格式非法：" + String.join(", ", invalidCallbackIps), "去修正来源 IP"));
        }
        if (!invalidDomains.isEmpty()) {
            ipFormatValid = false;
            missingItems.add("修正格式错误的白名单域名");
            items.add(check("WHITELIST_DOMAIN_INVALID", "白名单与回调", 3, "授权/安全域名格式错误", "BLOCK",
                    "以下域名格式非法（支持标准域名或 *.example.com）：" + String.join(", ", invalidDomains), "去修正域名白名单"));
        }

        boolean hasOutboundIps = wl.getServerOutboundIps() != null && !wl.getServerOutboundIps().isEmpty();
        boolean whitelistConfirmed = Boolean.TRUE.equals(wl.getWhitelistConfirmed());
        boolean whitelistReady = ipFormatValid && hasOutboundIps && whitelistConfirmed;

        if (!hasOutboundIps) {
            missingItems.add("录入我方服务端出口 IP 白名单");
            items.add(check("WHITELIST_OUTBOUND_MISSING", "白名单与回调", 3, "未录入服务端出口 IP 白名单", "BLOCK",
                    "请录入至少一个我方固定公网出口 IP/CIDR，并在第三方平台后台完成加白。", "去配置 IP 白名单"));
        } else if (!whitelistConfirmed) {
            missingItems.add("确认已在第三方平台后台提交白名单");
            items.add(check("WHITELIST_NOT_CONFIRMED", "白名单与回调", 3, "尚未确认平台侧白名单已生效", "BLOCK",
                    "请核对已将出口 IP 和回调域名提交至第三方平台后台，并勾选确认项。", "去确认白名单"));
        } else if (ipFormatValid) {
            items.add(check("WHITELIST_OK", "白名单与回调", 3, "IP 与域名白名单已配置确认", "PASS",
                    String.format("已配置 %d 个出口 IP/CIDR，且已确认平台侧加白。", wl.getServerOutboundIps().size()), null));
        }

        if (wl.getPlatformCallbackIps() == null || wl.getPlatformCallbackIps().isEmpty()) {
            items.add(check("CALLBACK_SOURCE_IP_WARN", "白名单与回调", 3, "建议补充平台回调来源 IP 白名单", "WARN",
                    "如合作方提供固定回调出口 IP，建议录入以便网关层加强来源校验。", "补充来源 IP"));
        }
        if (!StringUtils.hasText(wl.getCallbackSignAlgorithm()) || "NONE".equalsIgnoreCase(wl.getCallbackSignAlgorithm())) {
            items.add(check("CALLBACK_SIGN_WARN", "白名单与回调", 3, "建议明确回调验签算法", "WARN",
                    "未配置回调验签算法，正式接收转化/订单回调前建议开启签名校验。", "配置验签方式"));
        }

        // 汇总统计与权重计算（基础20 + 资格30 + 材料25 + 白名单与回调25 = 100）
        double baseScore = (basePassed * 20.0) / baseChecks;
        double eligibilityScore = eligibilityTotal == 0 ? 30.0 : (eligibilityDone * 30.0) / eligibilityTotal;
        double materialScore = materialTotal == 0 ? 25.0 : (materialDone * 25.0) / materialTotal;
        int wlSubScore = 0;
        if (callbackUrlValid) {
            wlSubScore += 10;
        }
        if (hasOutboundIps && invalidOutboundIps.isEmpty()) {
            wlSubScore += 8;
        }
        if (whitelistConfirmed && ipFormatValid) {
            wlSubScore += 7;
        }
        int readinessPercent = (int) Math.min(100, Math.round(baseScore + eligibilityScore + materialScore + wlSubScore));

        int blockingCount = (int) items.stream().filter(i -> "BLOCK".equals(i.getLevel())).count();
        int warningCount = (int) items.stream().filter(i -> "WARN".equals(i.getLevel())).count();
        int passedCount = (int) items.stream().filter(i -> "PASS".equals(i.getLevel())).count();
        boolean passed = blockingCount == 0;
        if (passed) {
            readinessPercent = 100;
        } else if (readinessPercent == 100) {
            readinessPercent = 95;
        }

        String stage = determineStage(req.getStatus(), basePassed == baseChecks && apiUrlValid,
                eligibilityAllPassed, materialAllReady, callbackUrlValid && whitelistReady, passed);

        String summary = passed
                ? (warningCount > 0
                    ? String.format("接入预检通过（含 %d 项优化建议），可启用档案并前往平台配置中心完善运行期密钥。", warningCount)
                    : "所有必填接入资格、材料与白名单校验均已通过，可立即启用。")
                : String.format("发现 %d 项阻断问题待修复，完成修复后即可通过预检并启用。", blockingCount);

        return CpxPlatformPreflightRespVO.builder()
                .passed(passed)
                .readinessPercent(readinessPercent)
                .onboardingStage(stage)
                .onboardingStageLabel(stageLabel(stage))
                .blockingCount(blockingCount)
                .warningCount(warningCount)
                .passedCount(passedCount)
                .checkedAt(LocalDateTime.now(SHANGHAI_ZONE).format(TIME_FMT))
                .summary(summary)
                .eligibilityDoneCount(eligibilityDone)
                .eligibilityTotalCount(eligibilityTotal)
                .materialDoneCount(materialDone)
                .materialTotalCount(materialTotal)
                .whitelistConfigured(whitelistReady)
                .callbackConfigured(callbackUrlValid)
                .missingItems(missingItems)
                .items(items)
                .build();
    }

    /**
     * 校验是否为公网可访问的 HTTP/HTTPS URL，内置 SSRF 常见内网/回环/元数据拦截
     */
    public boolean isSafePublicHttpUrl(String rawUrl) {
        if (!StringUtils.hasText(rawUrl)) {
            return false;
        }
        try {
            URI uri = URI.create(rawUrl.trim());
            String scheme = uri.getScheme();
            if (scheme == null || (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme))) {
                return false;
            }
            String host = uri.getHost();
            if (!StringUtils.hasText(host)) {
                return false;
            }
            String lowerHost = host.toLowerCase(Locale.ROOT);
            if ("localhost".equals(lowerHost)
                    || lowerHost.endsWith(".localhost")
                    || lowerHost.endsWith(".local")
                    || lowerHost.endsWith(".internal")
                    || lowerHost.endsWith(".lan")
                    || lowerHost.startsWith("[") && isPrivateIpv6Literal(lowerHost)) {
                return false;
            }
            if (isIpv4Literal(lowerHost)) {
                return !isPrivateOrReservedIpv4(lowerHost);
            }
            if (lowerHost.contains(":")) {
                return !isPrivateIpv6Literal(lowerHost);
            }
            return DOMAIN_PATTERN.matcher(lowerHost).matches() && !lowerHost.startsWith("*.");
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    public boolean isValidIpOrCidr(String value) {
        if (!StringUtils.hasText(value)) {
            return false;
        }
        Matcher m = IPV4_CIDR_PATTERN.matcher(value.trim());
        if (!m.matches()) {
            return false;
        }
        for (int i = 1; i <= 4; i++) {
            int octet = Integer.parseInt(m.group(i));
            if (octet < 0 || octet > 255) {
                return false;
            }
        }
        if (m.group(5) != null) {
            int prefix = Integer.parseInt(m.group(5));
            return prefix >= 0 && prefix <= 32;
        }
        return true;
    }

    public boolean isValidDomain(String value) {
        if (!StringUtils.hasText(value)) {
            return false;
        }
        return DOMAIN_PATTERN.matcher(value.trim()).matches();
    }

    private String determineStage(Integer status, boolean baseReady, boolean eligibilityReady,
                                  boolean materialReady, boolean whitelistAndCallbackReady, boolean passed) {
        if (passed && Integer.valueOf(CpxTaskConstants.STATUS_ONLINE).equals(status)) {
            return "ENABLED";
        }
        if (passed) {
            return "READY";
        }
        if (!baseReady) {
            return "DRAFT";
        }
        if (!eligibilityReady) {
            return "ELIGIBILITY_CHECK";
        }
        if (!materialReady) {
            return "MATERIALS_PENDING";
        }
        if (!whitelistAndCallbackReady) {
            return "WHITELIST_PENDING";
        }
        return "NEEDS_PREFLIGHT";
    }

    private String stageLabel(String stage) {
        return switch (stage) {
            case "ENABLED" -> "已启用";
            case "READY" -> "已就绪";
            case "NEEDS_PREFLIGHT" -> "待预检";
            case "WHITELIST_PENDING" -> "待配白名单";
            case "MATERIALS_PENDING" -> "材料准备中";
            case "ELIGIBILITY_CHECK" -> "资格核验中";
            default -> "待准备";
        };
    }

    private CpxPlatformOnboardingGuideVO buildDefaultGuide(String platformCode) {
        Optional<CpxPlatformTemplateRespVO> templateOpt = templateRegistry.findTemplate(platformCode);
        CpxPlatformTemplateRespVO template = templateOpt.orElseGet(() ->
                templateRegistry.findTemplate("custom").orElseThrow());
        return CpxPlatformOnboardingGuideVO.builder()
                .schemaVersion(CpxPlatformOnboardingGuideVO.CURRENT_SCHEMA_VERSION)
                .templateCode(templateOpt.isPresent() ? template.getTemplateCode() : "custom")
                .eligibilityItems(template.getEligibilityItems())
                .materialItems(template.getMaterialItems())
                .whitelistConfig(CpxPlatformOnboardingGuideVO.WhitelistConfig.builder()
                        .serverOutboundIps(new ArrayList<>(template.getSystemOutboundIps()))
                        .platformCallbackIps(new ArrayList<>())
                        .oauthRedirectDomains(new ArrayList<>())
                        .safeDomains(new ArrayList<>())
                        .callbackSignAlgorithm(template.getDefaultSignAlgorithm())
                        .callbackSignHeader(template.getDefaultSignHeader())
                        .whitelistConfirmed(false)
                        .build())
                .build();
    }

    private CpxPlatformOnboardingGuideVO normalizeGuide(CpxPlatformOnboardingGuideVO raw, String platformCode) {
        CpxPlatformOnboardingGuideVO fallback = buildDefaultGuide(
                StringUtils.hasText(raw.getTemplateCode()) ? raw.getTemplateCode() : platformCode);
        List<CpxPlatformOnboardingGuideVO.EligibilityItem> eligibility =
                raw.getEligibilityItems() == null ? fallback.getEligibilityItems() : raw.getEligibilityItems().stream()
                        .filter(item -> item != null && StringUtils.hasText(item.getTitle()))
                        .map(item -> CpxPlatformOnboardingGuideVO.EligibilityItem.builder()
                                .key(StringUtils.hasText(item.getKey()) ? item.getKey().trim() : "elig_" + Math.abs(item.getTitle().hashCode()))
                                .title(item.getTitle().trim())
                                .category(StringUtils.hasText(item.getCategory()) ? item.getCategory().trim() : "通用资质")
                                .description(trimOrNull(item.getDescription()))
                                .officialGuideUrl(trimOrNull(item.getOfficialGuideUrl()))
                                .required(item.getRequired() == null ? Boolean.TRUE : item.getRequired())
                                .status(normalizeStatus(item.getStatus(), ELIGIBILITY_STATUSES, "PENDING"))
                                .remark(trimOrNull(item.getRemark()))
                                .custom(Boolean.TRUE.equals(item.getCustom()))
                                .build())
                        .toList();

        List<CpxPlatformOnboardingGuideVO.MaterialItem> materials =
                raw.getMaterialItems() == null ? fallback.getMaterialItems() : raw.getMaterialItems().stream()
                        .filter(item -> item != null && StringUtils.hasText(item.getTitle()))
                        .map(item -> CpxPlatformOnboardingGuideVO.MaterialItem.builder()
                                .key(StringUtils.hasText(item.getKey()) ? item.getKey().trim() : "mat_" + Math.abs(item.getTitle().hashCode()))
                                .title(item.getTitle().trim())
                                .description(trimOrNull(item.getDescription()))
                                .obtainPath(trimOrNull(item.getObtainPath()))
                                .required(item.getRequired() == null ? Boolean.TRUE : item.getRequired())
                                .sensitive(Boolean.TRUE.equals(item.getSensitive()))
                                .status(normalizeStatus(item.getStatus(), MATERIAL_STATUSES, "NOT_READY"))
                                .referenceHint(trimOrNull(item.getReferenceHint()))
                                .remark(trimOrNull(item.getRemark()))
                                .custom(Boolean.TRUE.equals(item.getCustom()))
                                .build())
                        .toList();

        CpxPlatformOnboardingGuideVO.WhitelistConfig srcWl = raw.getWhitelistConfig() != null
                ? raw.getWhitelistConfig()
                : fallback.getWhitelistConfig();
        CpxPlatformOnboardingGuideVO.WhitelistConfig wl = CpxPlatformOnboardingGuideVO.WhitelistConfig.builder()
                .serverOutboundIps(cleanStringList(srcWl.getServerOutboundIps()))
                .platformCallbackIps(cleanStringList(srcWl.getPlatformCallbackIps()))
                .oauthRedirectDomains(cleanStringList(srcWl.getOauthRedirectDomains()))
                .safeDomains(cleanStringList(srcWl.getSafeDomains()))
                .callbackSignAlgorithm(StringUtils.hasText(srcWl.getCallbackSignAlgorithm())
                        ? srcWl.getCallbackSignAlgorithm().trim().toUpperCase(Locale.ROOT)
                        : "HMAC_SHA256")
                .callbackSignHeader(trimOrNull(srcWl.getCallbackSignHeader()))
                .whitelistConfirmed(Boolean.TRUE.equals(srcWl.getWhitelistConfirmed()))
                .remark(trimOrNull(srcWl.getRemark()))
                .build();

        return CpxPlatformOnboardingGuideVO.builder()
                .schemaVersion(CpxPlatformOnboardingGuideVO.CURRENT_SCHEMA_VERSION)
                .templateCode(StringUtils.hasText(raw.getTemplateCode()) ? raw.getTemplateCode().trim() : fallback.getTemplateCode())
                .eligibilityItems(eligibility)
                .materialItems(materials)
                .whitelistConfig(wl)
                .lastPreflight(raw.getLastPreflight())
                .build();
    }

    private Map<String, Object> parseExtraConfigMap(String rawExtraConfig) {
        if (!StringUtils.hasText(rawExtraConfig)) {
            return new LinkedHashMap<>();
        }
        try {
            Map<String, Object> map = objectMapper.readValue(rawExtraConfig, new TypeReference<>() {});
            return map != null ? new LinkedHashMap<>(map) : new LinkedHashMap<>();
        } catch (Exception ex) {
            Map<String, Object> preserved = new LinkedHashMap<>();
            preserved.put("legacyRawExtraConfig", rawExtraConfig);
            return preserved;
        }
    }

    private List<String> findInvalidIpOrCidrs(List<String> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        return values.stream()
                .filter(StringUtils::hasText)
                .filter(v -> !isValidIpOrCidr(v))
                .toList();
    }

    private List<String> findInvalidDomains(List<String> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        return values.stream()
                .filter(StringUtils::hasText)
                .filter(v -> !isValidDomain(v))
                .toList();
    }

    private boolean isEligibilitySatisfied(String status) {
        return "SATISFIED".equalsIgnoreCase(status) || "NOT_APPLICABLE".equalsIgnoreCase(status);
    }

    private boolean isMaterialReady(String status) {
        return "READY".equalsIgnoreCase(status) || "VERIFIED".equalsIgnoreCase(status);
    }

    private boolean isIpv4Literal(String host) {
        Matcher m = IPV4_CIDR_PATTERN.matcher(host);
        if (!m.matches() || m.group(5) != null) {
            return false;
        }
        for (int i = 1; i <= 4; i++) {
            int octet = Integer.parseInt(m.group(i));
            if (octet < 0 || octet > 255) {
                return false;
            }
        }
        return true;
    }

    private boolean isPrivateOrReservedIpv4(String ip) {
        String[] parts = ip.split("\\.");
        int a = Integer.parseInt(parts[0]);
        int b = Integer.parseInt(parts[1]);
        if (a == 0 || a == 10 || a == 127) {
            return true;
        }
        if (a == 100 && b >= 64 && b <= 127) {
            return true;
        }
        if (a == 169 && b == 254) {
            return true;
        }
        if (a == 172 && b >= 16 && b <= 31) {
            return true;
        }
        if (a == 192 && b == 168) {
            return true;
        }
        return a >= 224;
    }

    private boolean isPrivateIpv6Literal(String rawHost) {
        String host = rawHost.replace("[", "").replace("]", "").toLowerCase(Locale.ROOT);
        return "::1".equals(host)
                || "::".equals(host)
                || host.startsWith("fc")
                || host.startsWith("fd")
                || host.startsWith("fe8")
                || host.startsWith("fe9")
                || host.startsWith("fea")
                || host.startsWith("feb")
                || host.startsWith("::ffff:127.")
                || host.startsWith("::ffff:10.")
                || host.startsWith("::ffff:192.168.")
                || host.startsWith("::ffff:169.254.");
    }

    private List<String> cleanStringList(List<String> values) {
        if (values == null) {
            return new ArrayList<>();
        }
        Set<String> cleaned = new LinkedHashSet<>();
        for (String v : values) {
            if (StringUtils.hasText(v)) {
                cleaned.add(v.trim());
            }
        }
        return new ArrayList<>(cleaned);
    }

    private String normalizeStatus(String status, Set<String> allowed, String defaultVal) {
        if (!StringUtils.hasText(status)) {
            return defaultVal;
        }
        String upper = status.trim().toUpperCase(Locale.ROOT);
        return allowed.contains(upper) ? upper : defaultVal;
    }

    private String trimOrNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private CpxPlatformPreflightRespVO.CheckItem check(
            String code, String category, int stepIndex, String title, String level, String message, String actionLabel) {
        return CpxPlatformPreflightRespVO.CheckItem.builder()
                .code(code)
                .category(category)
                .stepIndex(stepIndex)
                .title(title)
                .level(level)
                .message(message)
                .actionLabel(actionLabel)
                .build();
    }
}
