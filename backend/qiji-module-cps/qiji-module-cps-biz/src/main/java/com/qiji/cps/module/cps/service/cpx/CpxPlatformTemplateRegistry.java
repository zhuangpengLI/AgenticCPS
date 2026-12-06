package com.qiji.cps.module.cps.service.cpx;

import com.qiji.cps.module.cps.client.CpsVendorConfigField;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformOnboardingGuideVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformProfileRespVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformRuntimeEntryVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformTemplateRespVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxVendorGuideRespVO;
import com.qiji.cps.module.cps.controller.admin.onboarding.vo.CpsVendorDescriptorRespVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 平台对接中心预设模板与按 API 供应商维度的接入引导注册表
 */
@Component
public class CpxPlatformTemplateRegistry {

    public static final String SCOPE_EXTERNAL_VENDOR = "EXTERNAL_VENDOR";
    public static final String SCOPE_EXTERNAL_ALLIANCE = "EXTERNAL_ALLIANCE";
    public static final String SCOPE_PLATFORM_INTEGRATION = "PLATFORM_INTEGRATION";
    public static final String SCOPE_PLATFORM_ONBOARDING = "PLATFORM_ONBOARDING";

    private static final Map<String, String> FIELD_LABELS = Map.ofEntries(
            Map.entry("appKey", "AppKey / 应用标识"),
            Map.entry("apiKey", "API Key"),
            Map.entry("appSecret", "AppSecret / 应用密钥"),
            Map.entry("authToken", "AuthToken / 授权令牌"),
            Map.entry("apiBaseUrl", "API 接口地址"),
            Map.entry("defaultAdzoneId", "默认推广位 ID"),
            Map.entry("sid", "淘宝授权 SID"),
            Map.entry("pid", "推广位 PID"),
            Map.entry("unionId", "京东联盟 UnionId"),
            Map.entry("pubId", "聚推客 PubId"),
            Map.entry("tbname", "淘宝联盟账号名 (tbname)"),
            Map.entry("timeoutMs", "超时时间 (ms)"),
            Map.entry("rateLimitPerMinute", "每分钟限流阈值"),
            Map.entry("retryMaxAttempts", "最大重试次数")
    );

    private static final Map<String, String> CAPABILITY_LABELS = Map.ofEntries(
            Map.entry("SEARCH_GOODS", "商品搜索"),
            Map.entry("GOODS_DETAIL", "商品详情"),
            Map.entry("CONVERT_LINK", "高效转链"),
            Map.entry("SYNC_ORDERS", "订单同步"),
            Map.entry("ACTIVITY_LINK", "活动取链"),
            Map.entry("HOT_GOODS", "爆品选品"),
            Map.entry("CHANNEL_AUTH", "渠道归因")
    );

    private final List<String> systemOutboundIps;
    private final String systemCallbackBaseUrl;
    private final Map<String, CpxPlatformTemplateRespVO> templates;
    private final Map<String, VendorBlueprint> vendorBlueprints;

    @Autowired
    public CpxPlatformTemplateRegistry(
            @Value("${qiji.cps.cpx.outbound-ips:}") String outboundIpsConfig,
            @Value("${qiji.cps.cpx.callback-base-url:https://your-domain.example.com}") String callbackBaseUrl) {
        this.systemOutboundIps = parseCommaList(outboundIpsConfig);
        this.systemCallbackBaseUrl = StringUtils.hasText(callbackBaseUrl)
                ? callbackBaseUrl.trim().replaceAll("/+$", "")
                : "https://your-domain.example.com";
        this.templates = buildTemplates();
        this.vendorBlueprints = buildVendorBlueprints();
    }

    public List<CpxPlatformTemplateRespVO> listTemplates() {
        return templates.values().stream().map(this::copyTemplate).toList();
    }

    public Optional<CpxPlatformTemplateRespVO> findTemplate(String code) {
        if (!StringUtils.hasText(code)) {
            return Optional.empty();
        }
        String normalized = code.trim().toLowerCase(Locale.ROOT);
        CpxPlatformTemplateRespVO matched = templates.get(normalized);
        if (matched != null) {
            return Optional.of(copyTemplate(matched));
        }
        return templates.values().stream()
                .filter(t -> normalized.equalsIgnoreCase(t.getPlatformCode()))
                .findFirst()
                .map(this::copyTemplate);
    }

    /**
     * 按 API 供应商维度构建接入引导列表，并融合后端 CpsVendorDescriptor 与平台配置中心实时状态
     */
    public List<CpxVendorGuideRespVO> listVendorGuides(
            List<CpsVendorDescriptorRespVO> descriptors,
            CpxVendorRuntimeStatusReader runtimeReader,
            List<CpxPlatformProfileRespVO> existingProfiles) {
        List<CpsVendorDescriptorRespVO> safeDescriptors = descriptors == null ? List.of() : descriptors;
        Map<String, CpxPlatformProfileRespVO> profileByVendor = indexProfilesByVendor(existingProfiles);

        List<CpxVendorGuideRespVO> guides = new ArrayList<>();
        for (VendorBlueprint bp : vendorBlueprints.values()) {
            guides.add(materializeVendorGuide(bp, safeDescriptors, runtimeReader, profileByVendor.get(bp.vendorCode)));
        }
        return guides;
    }

    public Optional<CpxVendorGuideRespVO> findVendorGuide(
            String vendorCode,
            List<CpsVendorDescriptorRespVO> descriptors,
            CpxVendorRuntimeStatusReader runtimeReader) {
        if (!StringUtils.hasText(vendorCode)) {
            return Optional.empty();
        }
        VendorBlueprint bp = vendorBlueprints.get(vendorCode.trim().toLowerCase(Locale.ROOT));
        if (bp == null) {
            return Optional.empty();
        }
        return Optional.of(materializeVendorGuide(bp, descriptors == null ? List.of() : descriptors, runtimeReader, null));
    }

    public List<String> getSystemOutboundIps() {
        return new ArrayList<>(systemOutboundIps);
    }

    public String getSystemCallbackBaseUrl() {
        return systemCallbackBaseUrl;
    }

    public boolean requiresCallback(String vendorCode) {
        VendorBlueprint bp = lookupBlueprint(vendorCode);
        return bp != null && bp.requiresCallback();
    }

    public boolean requiresOutboundIpWhitelist(String vendorCode) {
        VendorBlueprint bp = lookupBlueprint(vendorCode);
        return bp == null || bp.requiresOutboundIpWhitelist();
    }

    public boolean requiresOauthDomain(String vendorCode) {
        VendorBlueprint bp = lookupBlueprint(vendorCode);
        return bp != null && bp.requiresOauthDomain();
    }

    private VendorBlueprint lookupBlueprint(String vendorCode) {
        if (!StringUtils.hasText(vendorCode)) {
            return null;
        }
        return vendorBlueprints.get(vendorCode.trim().toLowerCase(Locale.ROOT));
    }

    private CpxVendorGuideRespVO materializeVendorGuide(
            VendorBlueprint bp,
            List<CpsVendorDescriptorRespVO> descriptors,
            CpxVendorRuntimeStatusReader runtimeReader,
            CpxPlatformProfileRespVO existingProfile) {
        List<CpsVendorDescriptorRespVO> vendorDescriptors = descriptors.stream()
                .filter(d -> d != null && bp.vendorCode.equalsIgnoreCase(d.getVendorCode()))
                .toList();

        LinkedHashSet<String> platformCodes = new LinkedHashSet<>(bp.defaultPlatforms);
        for (CpsVendorDescriptorRespVO d : vendorDescriptors) {
            String normalized = CpxVendorRuntimeStatusReader.normalizePlatformCode(d.getPlatformCode());
            if (StringUtils.hasText(normalized)) {
                platformCodes.add(normalized);
            }
        }
        List<String> platformList = new ArrayList<>(platformCodes);

        Map<String, CpxPlatformRuntimeEntryVO> runtimeByPlatform = new LinkedHashMap<>();
        if (runtimeReader != null && !platformList.isEmpty() && !"custom".equals(bp.vendorCode)) {
            for (CpxPlatformRuntimeEntryVO entry : runtimeReader.readRuntimeEntries(bp.vendorCode, platformList, descriptors)) {
                runtimeByPlatform.put(entry.getPlatformCode(), entry);
            }
        }

        LinkedHashSet<String> allCapabilities = new LinkedHashSet<>(bp.defaultCapabilities);
        List<CpxVendorGuideRespVO.SupportedPlatform> supportedPlatforms = new ArrayList<>();
        LinkedHashMap<String, CpxVendorGuideRespVO.ConfigFieldMeta> mergedFieldMeta = new LinkedHashMap<>();

        for (String pCode : platformList) {
            CpsVendorDescriptorRespVO matchedDesc = vendorDescriptors.stream()
                    .filter(d -> pCode.equalsIgnoreCase(CpxVendorRuntimeStatusReader.normalizePlatformCode(d.getPlatformCode())))
                    .findFirst()
                    .orElse(null);

            List<String> caps = new ArrayList<>();
            if (matchedDesc != null && matchedDesc.getCapabilities() != null && !matchedDesc.getCapabilities().isEmpty()) {
                for (String cap : matchedDesc.getCapabilities()) {
                    String label = CAPABILITY_LABELS.getOrDefault(cap, cap);
                    caps.add(label);
                    allCapabilities.add(label);
                }
            } else {
                caps.addAll(bp.defaultCapabilities);
            }

            List<CpxVendorGuideRespVO.ConfigFieldMeta> fieldMetas = extractFieldMetas(matchedDesc, bp);
            fieldMetas.forEach(fm -> mergedFieldMeta.putIfAbsent(fm.getName(), fm));

            CpxPlatformRuntimeEntryVO runtimeStatus = runtimeByPlatform.getOrDefault(
                    pCode,
                    CpxPlatformRuntimeEntryVO.builder()
                            .platformCode(pCode)
                            .platformName(CpxVendorRuntimeStatusReader.getPlatformDisplayName(pCode))
                            .vendorCode(bp.vendorCode)
                            .vendorRegisteredInPlatform(false)
                            .credentialsConfigured(false)
                            .missingCredentialFields(fieldMetas.stream()
                                    .filter(f -> Boolean.TRUE.equals(f.getRequired()))
                                    .map(CpxVendorGuideRespVO.ConfigFieldMeta::getName)
                                    .toList())
                            .adzoneConfigured(false)
                            .rebateConfigured(false)
                            .connectionStatus("UNTESTED")
                            .runtimeEnabled(false)
                            .completionPercent(0)
                            .onboardingRoute(CpxVendorRuntimeStatusReader.buildOnboardingRoute(pCode, bp.vendorCode, "vendor"))
                            .build());

            supportedPlatforms.add(CpxVendorGuideRespVO.SupportedPlatform.builder()
                    .platformCode(pCode)
                    .platformName(CpxVendorRuntimeStatusReader.getPlatformDisplayName(pCode))
                    .capabilities(caps)
                    .configFields(fieldMetas)
                    .runtimeStatus(runtimeStatus)
                    .build());
        }

        List<CpxPlatformOnboardingGuideVO.EligibilityItem> eligibilityItems = buildVendorEligibilityItems(bp, platformList);
        List<CpxPlatformOnboardingGuideVO.MaterialItem> materialItems = buildVendorMaterialItems(bp, platformList, mergedFieldMeta);
        List<CpxVendorGuideRespVO.CopyTemplate> copyTemplates = buildApplicationCopyTemplates(bp, platformList);
        List<CpxVendorGuideRespVO.PidGuide> pidGuides = buildPidGuides(bp, platformList);
        List<CpxVendorGuideRespVO.CredentialFieldGuide> fieldGuides = buildCredentialFieldGuides(bp, mergedFieldMeta);
        String whitelistSubmitTemplate = buildWhitelistSubmitTemplate(bp);
        String opsIpRequestTemplate = buildOpsIpRequestTemplate(bp);

        int platformSidePending = 0;
        for (CpxVendorGuideRespVO.SupportedPlatform sp : supportedPlatforms) {
            CpxPlatformRuntimeEntryVO rt = sp.getRuntimeStatus();
            if (rt != null && (!Boolean.TRUE.equals(rt.getCredentialsConfigured()) || !Boolean.TRUE.equals(rt.getAdzoneConfigured()))) {
                platformSidePending++;
            }
        }
        int externalPending = existingProfile != null && existingProfile.getExternalPendingCount() != null
                ? existingProfile.getExternalPendingCount()
                : (int) eligibilityItems.stream().filter(e -> Boolean.TRUE.equals(e.getRequired())).count();

        List<String> defaultSelected = bp.defaultSelectedPlatforms().isEmpty()
                ? platformList
                : bp.defaultSelectedPlatforms().stream().filter(platformCodes::contains).toList();

        return CpxVendorGuideRespVO.builder()
                .vendorCode(bp.vendorCode)
                .vendorName(bp.vendorName)
                .vendorType(bp.vendorType)
                .category(bp.category)
                .tagline(bp.tagline)
                .recommendedScene(bp.recommendedScene)
                .estimatedTime(bp.estimatedTime)
                .pitfallTips(new ArrayList<>(bp.pitfallTips))
                .defaultSelectedPlatforms(new ArrayList<>(defaultSelected))
                .requiresOutboundIpWhitelist(bp.requiresOutboundIpWhitelist)
                .requiresCallback(bp.requiresCallback)
                .requiresOauthDomain(bp.requiresOauthDomain)
                .requiresImportTemplate(bp.requiresImportTemplate)
                .applicationCopyTemplates(copyTemplates)
                .pidGuides(pidGuides)
                .credentialFieldGuides(fieldGuides)
                .whitelistSubmitTemplate(whitelistSubmitTemplate)
                .opsIpRequestTemplate(opsIpRequestTemplate)
                .recommendedMethods(bp.recommendedMethods)
                .defaultApiBaseUrl(bp.defaultApiBaseUrl)
                .recommendedCallbackPath(bp.recommendedCallbackPath)
                .defaultImportTemplate(bp.defaultImportTemplate)
                .officialPortalName(bp.officialPortalName)
                .officialPortalUrl(bp.officialPortalUrl)
                .whitelistGuide(bp.whitelistGuide)
                .defaultSignAlgorithm(bp.defaultSignAlgorithm)
                .defaultSignHeader(bp.defaultSignHeader)
                .systemOutboundIps(new ArrayList<>(systemOutboundIps))
                .systemCallbackBaseUrl(systemCallbackBaseUrl)
                .capabilities(new ArrayList<>(allCapabilities))
                .supportedPlatforms(supportedPlatforms)
                .eligibilityItems(eligibilityItems)
                .materialItems(materialItems)
                .existingProfileId(existingProfile != null ? existingProfile.getId() : null)
                .existingReadinessPercent(existingProfile != null ? existingProfile.getReadinessPercent() : null)
                .existingOnboardingStage(existingProfile != null ? existingProfile.getOnboardingStage() : null)
                .existingOnboardingStageLabel(existingProfile != null ? existingProfile.getOnboardingStageLabel() : null)
                .existingStatus(existingProfile != null ? existingProfile.getStatus() : null)
                .externalPendingCount(externalPending)
                .platformSidePendingCount(platformSidePending)
                .build();
    }

    private List<CpxVendorGuideRespVO.ConfigFieldMeta> extractFieldMetas(
            CpsVendorDescriptorRespVO descriptor, VendorBlueprint bp) {
        if (descriptor != null && descriptor.getConfigSchema() != null && descriptor.getConfigSchema().getFields() != null) {
            return descriptor.getConfigSchema().getFields().stream()
                    .filter(f -> f != null && (f.isRequired() || f.isSensitive() || "defaultAdzoneId".equals(f.getName())))
                    .map(f -> CpxVendorGuideRespVO.ConfigFieldMeta.builder()
                            .name(f.getName())
                            .label(FIELD_LABELS.getOrDefault(f.getName(), f.getName()))
                            .required(f.isRequired())
                            .sensitive(f.isSensitive())
                            .build())
                    .toList();
        }
        return bp.defaultFields.stream()
                .map(name -> CpxVendorGuideRespVO.ConfigFieldMeta.builder()
                        .name(name)
                        .label(FIELD_LABELS.getOrDefault(name, name))
                        .required(true)
                        .sensitive(isSensitiveField(name))
                        .build())
                .toList();
    }

    private List<CpxPlatformOnboardingGuideVO.EligibilityItem> buildVendorEligibilityItems(
            VendorBlueprint bp, List<String> platformCodes) {
        List<CpxPlatformOnboardingGuideVO.EligibilityItem> list = new ArrayList<>();
        // 1. 供应商后台资格项
        for (CpxPlatformOnboardingGuideVO.EligibilityItem item : bp.vendorEligibilityItems) {
            list.add(copyEligibility(item));
        }
        // 2. 下游联盟官方前置资格项（按覆盖平台动态附加）
        for (String pCode : platformCodes) {
            CpxPlatformOnboardingGuideVO.EligibilityItem allianceItem = buildAllianceEligibilityForPlatform(pCode);
            if (allianceItem != null) {
                list.add(allianceItem);
            }
        }
        return list;
    }

    private List<CpxPlatformOnboardingGuideVO.MaterialItem> buildVendorMaterialItems(
            VendorBlueprint bp,
            List<String> platformCodes,
            Map<String, CpxVendorGuideRespVO.ConfigFieldMeta> mergedFields) {
        List<CpxPlatformOnboardingGuideVO.MaterialItem> list = new ArrayList<>();
        // 1. 供应商外部凭证与材料获取项
        for (CpxPlatformOnboardingGuideVO.MaterialItem item : bp.vendorMaterialItems) {
            list.add(copyMaterial(item));
        }
        // 2. 自动补充平台侧（平台配置中心）配置入口项
        if (!"custom".equals(bp.vendorCode)) {
            String primaryPlatform = platformCodes.isEmpty() ? "taobao" : platformCodes.get(0);
            String fieldSummary = mergedFields.values().stream()
                    .filter(f -> Boolean.TRUE.equals(f.getRequired()))
                    .map(CpxVendorGuideRespVO.ConfigFieldMeta::getLabel)
                    .reduce((a, b) -> a + " / " + b)
                    .orElse("AppKey / AppSecret");
            list.add(CpxPlatformOnboardingGuideVO.MaterialItem.builder()
                    .key("platform_side_credentials_" + bp.vendorCode)
                    .title("【平台侧配置】录入供应商加密凭证（" + fieldSummary + "）")
                    .configScope(SCOPE_PLATFORM_ONBOARDING)
                    .platformCode(primaryPlatform)
                    .description("密钥严禁明文留在对接档案中，请点击右侧按钮前往「平台配置中心」对应供应商表单加密保存并执行连接测试。")
                    .obtainPath("本系统 -> 联盟配置 -> 平台配置中心 -> API供应商步骤")
                    .required(true)
                    .sensitive(true)
                    .status("NOT_READY")
                    .configEntryRoute(CpxVendorRuntimeStatusReader.PLATFORM_ONBOARDING_ROUTE)
                    .configEntryStep("vendor")
                    .configEntryLabel("前往平台配置中心录入凭证")
                    .fieldKey("credentials")
                    .custom(false)
                    .build());

            list.add(CpxPlatformOnboardingGuideVO.MaterialItem.builder()
                    .key("platform_side_adzone_" + bp.vendorCode)
                    .title("【平台侧配置】配置默认推广位 / 渠道归因位（PID / AdzoneId）")
                    .configScope(SCOPE_PLATFORM_ONBOARDING)
                    .platformCode(primaryPlatform)
                    .description("在「平台配置中心」维护至少 1 个默认通用推广位，如需会员精准归因请同步绑定渠道专属位。")
                    .obtainPath("本系统 -> 联盟配置 -> 平台配置中心 -> 推广位步骤")
                    .required(true)
                    .sensitive(false)
                    .status("NOT_READY")
                    .configEntryRoute(CpxVendorRuntimeStatusReader.PLATFORM_ONBOARDING_ROUTE)
                    .configEntryStep("adzone")
                    .configEntryLabel("去配置默认推广位")
                    .fieldKey("adzone")
                    .custom(false)
                    .build());

            list.add(CpxPlatformOnboardingGuideVO.MaterialItem.builder()
                    .key("platform_side_rebate_" + bp.vendorCode)
                    .title("【平台侧配置】设置默认返利比例与分佣规则")
                    .configScope(SCOPE_PLATFORM_ONBOARDING)
                    .platformCode(primaryPlatform)
                    .description("为目标下游平台配置平台默认返利比例，确保订单同步与会员结算可正常核算。")
                    .obtainPath("本系统 -> 联盟配置 -> 平台配置中心 -> 返利配置步骤")
                    .required(false)
                    .sensitive(false)
                    .status("NOT_READY")
                    .configEntryRoute(CpxVendorRuntimeStatusReader.PLATFORM_ONBOARDING_ROUTE)
                    .configEntryStep("rebate")
                    .configEntryLabel("去配置返利规则")
                    .fieldKey("rebate")
                    .custom(false)
                    .build());
        }
        return list;
    }

    private CpxPlatformOnboardingGuideVO.EligibilityItem buildAllianceEligibilityForPlatform(String pCode) {
        return switch (pCode) {
            case "taobao" -> eligibility("alliance_taobao_auth", "淘宝联盟账号认证与高佣/渠道授权", "下游联盟授权",
                    SCOPE_EXTERNAL_ALLIANCE, "taobao",
                    "已完成淘宝联盟企业认证，并按供应商要求完成淘宝客授权（如大淘客/折淘客 sid 或渠道 relationId 权限）。",
                    "https://pub.alimama.com/", true);
            case "jd" -> eligibility("alliance_jd_auth", "京东联盟实名、媒体备案与 UnionId", "下游联盟授权",
                    SCOPE_EXTERNAL_ALLIANCE, "jd",
                    "已在京东联盟完成媒体位审核并获取有效 UnionId、授权 Key 及推广位 PositionId。",
                    "https://union.jd.com/", true);
            case "pdd" -> eligibility("alliance_pdd_auth", "拼多多多多进宝 PID 备案状态", "下游联盟授权",
                    SCOPE_EXTERNAL_ALLIANCE, "pdd",
                    "确认多多进宝账号与默认推广位 PID 已完成平台授权备案，避免转链提示未备案。",
                    "https://jinbao.pinduoduo.com/", true);
            case "douyin" -> eligibility("alliance_douyin_auth", "抖音精选联盟 / 抖客资质审核", "下游联盟授权",
                    SCOPE_EXTERNAL_ALLIANCE, "douyin",
                    "已具备抖客或抖店开放平台精选联盟推广权限，推广位 PID 有效。",
                    "https://op.jinritemai.com/", true);
            case "meituan" -> eligibility("alliance_meituan_auth", "美团联盟分销媒体与活动推广权限", "下游联盟授权",
                    SCOPE_EXTERNAL_ALLIANCE, "meituan",
                    "已完成美团联盟媒体位报备或聚合商美团分销渠道开通，支持 sid 透传归因。",
                    "https://union.meituan.com/", false);
            case "eleme" -> eligibility("alliance_taobao_flash_auth", "淘宝闪购活动取链与本地生活权限", "下游联盟授权",
                    SCOPE_EXTERNAL_ALLIANCE, "eleme",
                    "已开通淘宝闪购活动领券取链与即时零售订单明细同步权限。",
                    "https://pub.alimama.com/", false);
            case "vip" -> eligibility("alliance_vip_auth", "唯品会唯享客账号与渠道授权", "下游联盟授权",
                    SCOPE_EXTERNAL_ALLIANCE, "vip",
                    "已开通唯享客开放权限或聚合商唯品会授权渠道。",
                    "https://union.vip.com/", false);
            case "didi" -> eligibility("alliance_didi_auth", "滴滴联盟推广渠道授权", "下游联盟授权",
                    SCOPE_EXTERNAL_ALLIANCE, "didi",
                    "已开通滴滴打车/加油活动分销推广权限及推广位。",
                    "https://union.didi.cn/", false);
            default -> null;
        };
    }

    private Map<String, CpxPlatformProfileRespVO> indexProfilesByVendor(List<CpxPlatformProfileRespVO> profiles) {
        Map<String, CpxPlatformProfileRespVO> map = new LinkedHashMap<>();
        if (profiles == null) {
            return map;
        }
        for (CpxPlatformProfileRespVO p : profiles) {
            if (p == null) {
                continue;
            }
            String vCode = StringUtils.hasText(p.getVendorCode()) ? p.getVendorCode().trim().toLowerCase(Locale.ROOT) : null;
            if (vCode != null) {
                map.putIfAbsent(vCode, p);
            } else if (StringUtils.hasText(p.getPlatformCode())) {
                String pCode = p.getPlatformCode().trim().toLowerCase(Locale.ROOT);
                if (vendorBlueprints.containsKey(pCode)) {
                    map.putIfAbsent(pCode, p);
                }
            }
        }
        return map;
    }

    private List<CpxVendorGuideRespVO.CopyTemplate> buildApplicationCopyTemplates(
            VendorBlueprint bp, List<String> platformCodes) {
        List<CpxVendorGuideRespVO.CopyTemplate> list = new ArrayList<>();
        // 1. 供应商开放平台账号/应用/权限申请通用模板
        list.add(CpxVendorGuideRespVO.CopyTemplate.builder()
                .key("tpl_vendor_apply_" + bp.vendorCode)
                .title(bp.vendorName + " · 接口权限 / 开发者应用申请说明模板")
                .scene("提交供应商审核/客服开通接口时直接复制")
                .platformCode(null)
                .content(String.format(
                        "【应用/平台名称】{填写你的平台/小程序/公众号名称}\n"
                                + "【接入供应商】%s（%s）\n"
                                + "【主营推广场景】面向注册会员提供正规商品导购、优惠券领取及购物返利服务，流量来源为自有 App / 小程序 / 微信社群，无诱导点击及违规刷单行为。\n"
                                + "【申请开通接口】%s\n"
                                + "【预计日均调用量】初期 5,000 - 20,000 次/日，后续随会员规模平滑扩容。\n"
                                + "【技术联系人】{姓名} / {手机号或微信号}",
                        bp.vendorName,
                        bp.category,
                        String.join("、", bp.defaultCapabilities)))
                .build());

        // 2. 按所选下游平台附带官方联盟媒体备案/授权申请文案
        for (String pCode : platformCodes) {
            CpxVendorGuideRespVO.CopyTemplate tpl = buildPlatformCopyTemplate(pCode);
            if (tpl != null) {
                list.add(tpl);
            }
        }
        return list;
    }

    private CpxVendorGuideRespVO.CopyTemplate buildPlatformCopyTemplate(String pCode) {
        return switch (pCode) {
            case "taobao" -> CpxVendorGuideRespVO.CopyTemplate.builder()
                    .key("tpl_alliance_taobao")
                    .title("淘宝联盟 · 媒体备案 / 渠道管理权限申请说明")
                    .scene("淘宝联盟创建导购媒体或申请渠道权限时复制")
                    .platformCode("taobao")
                    .content("【推广载体】{填写自有 App / 小程序 / 公众号名称及备案号}\n"
                            + "【业务模式】为自有注册会员提供淘宝/天猫精选商品推荐、领券导购及会员积分返利，通过官方转链接口与渠道归因位（PID / relationId）准确统计订单。\n"
                            + "【合规承诺】严格遵守淘宝联盟推广规范，不劫持流量、不站外违规投放、不使用非授权口令。")
                    .build();
            case "jd" -> CpxVendorGuideRespVO.CopyTemplate.builder()
                    .key("tpl_alliance_jd")
                    .title("京东联盟 · 媒体位审核与推广说明模板")
                    .scene("京东联盟添加网站/App/小程序媒体审核时复制")
                    .platformCode("jd")
                    .content("【媒体名称】{填写你的产品名称}\n"
                            + "【推广方式】自有私域会员商城与导购工具，展示京东自营及POP精选商品优惠，引导用户跳转京东官方完成下单。\n"
                            + "【归因方式】通过京东联盟官方转链 API 绑定 PositionId 推广位，全链路可追踪。")
                    .build();
            case "pdd" -> CpxVendorGuideRespVO.CopyTemplate.builder()
                    .key("tpl_alliance_pdd")
                    .title("拼多多多多进宝 · 推广场景与 PID 备案说明")
                    .scene("多多进宝申请接口权限或媒体审核时复制")
                    .platformCode("pdd")
                    .content("【推广场景】自有导购平台/社群为会员提供拼多多百亿补贴与领券商品推荐。\n"
                            + "【备案说明】已按多多进宝规范创建默认推广位 PID 并完成授权备案，下单链路全部跳转拼多多官方页面。")
                    .build();
            case "douyin" -> CpxVendorGuideRespVO.CopyTemplate.builder()
                    .key("tpl_alliance_douyin")
                    .title("抖音精选联盟 / 抖客 · 资质与推广场景说明")
                    .scene("抖店开放平台申请抖客/精选联盟权限包时复制")
                    .platformCode("douyin")
                    .content("【主体与载体】{填写企业名称及已上架 App/小程序名称}\n"
                            + "【业务场景】围绕精选好物榜单与达人爆品，为会员提供抖音商品领券导购与口令转链服务，通过抖客 PID 与 external_info 完成合规归因。")
                    .build();
            case "meituan" -> CpxVendorGuideRespVO.CopyTemplate.builder()
                    .key("tpl_alliance_meituan")
                    .title("美团联盟 · 本地生活分销媒体说明")
                    .scene("美团联盟或聚合商开通外卖/到店分销权限时复制")
                    .platformCode("meituan")
                    .content("【推广场景】在自有会员权益中心与社群定时推送美团外卖红包、到店团购及本地生活优惠活动。\n"
                            + "【归因参数】严格按要求透传 sid 归因参数，保障订单归因与合规结算。")
                    .build();
            case "eleme" -> CpxVendorGuideRespVO.CopyTemplate.builder()
                    .key("tpl_alliance_eleme")
                    .title("淘宝闪购 · 即时零售活动推广说明")
                    .scene("开通淘宝闪购活动取链权限时复制")
                    .platformCode("eleme")
                    .content("【推广场景】面向自有会员推送淘宝闪购每日餐饮外卖与即时零售满减券活动，支持活动领券直达及订单归因同步。")
                    .build();
            default -> null;
        };
    }

    private List<CpxVendorGuideRespVO.PidGuide> buildPidGuides(VendorBlueprint bp, List<String> platformCodes) {
        List<CpxVendorGuideRespVO.PidGuide> list = new ArrayList<>();
        for (String pCode : platformCodes) {
            CpxVendorGuideRespVO.PidGuide g = switch (pCode) {
                case "taobao" -> CpxVendorGuideRespVO.PidGuide.builder()
                        .platformCode("taobao")
                        .platformName("淘宝联盟")
                        .obtainPath("淘宝联盟后台 (pub.alimama.com) -> 推广管理 -> 推广位管理 -> 新建导购推广位")
                        .formatExample("mm_12345678_23456789_34567890（后段数字即为 AdzoneId）")
                        .filingRequirement("使用聚合商高佣转链前，请先在供应商控制台完成淘宝账号授权（获取有效 sid），并确保 PID 归属同一联盟账号。")
                        .testHint("拿到 PID 后前往「平台配置中心 -> 推广位」填入并点击连接测试，能成功返回淘口令/高佣短链即表示 PID 可用。")
                        .officialPortalUrl("https://pub.alimama.com/")
                        .build();
                case "jd" -> CpxVendorGuideRespVO.PidGuide.builder()
                        .platformCode("jd")
                        .platformName("京东联盟")
                        .obtainPath("京东联盟 (union.jd.com) -> 推广管理 -> 媒体管理/推广位管理 -> 创建推广位")
                        .formatExample("PositionId 示例：3001234567（纯数字）；UnionId 示例：1001234567")
                        .filingRequirement("需先创建并通过至少 1 个媒体审核（网站/App/小程序），再在该媒体下生成推广位 PositionId。")
                        .testHint("在「平台配置中心」填入 UnionId、授权 Key 及默认 PositionId，执行连接测试能返回京东推广短链即通过。")
                        .officialPortalUrl("https://union.jd.com/")
                        .build();
                case "pdd" -> CpxVendorGuideRespVO.PidGuide.builder()
                        .platformCode("pdd")
                        .platformName("拼多多多多进宝")
                        .obtainPath("多多进宝 (jinbao.pinduoduo.com) -> 推广管理 -> 推广位管理 -> 新增推广位")
                        .formatExample("12345678_98765432（下划线分隔）")
                        .filingRequirement("【关键避坑】拼多多强制要求推广位 PID 先完成授权备案，未备案的 PID 转链会直接报错，请先通过多多进宝或供应商后台完成备案。")
                        .testHint("前往「平台配置中心」配置默认已备案 PID 并测试转链，返回拼多多短链/唤端链接且无“未备案”报错即为通过。")
                        .officialPortalUrl("https://jinbao.pinduoduo.com/")
                        .build();
                case "douyin" -> CpxVendorGuideRespVO.PidGuide.builder()
                        .platformCode("douyin")
                        .platformName("抖音精选联盟")
                        .obtainPath("抖店开放平台 / 抖客后台 -> 推广位管理 -> 新建推广位")
                        .formatExample("dy_pid_10086001（或开放平台分配的数字/字符 PID）")
                        .filingRequirement("需确保抖客/穿山甲应用已过审并开通精选联盟转链权限，归因透传使用 external_info。")
                        .testHint("在「平台配置中心」录入凭证与抖客 PID，执行连接测试成功生成抖口令/分享链即验证通过。")
                        .officialPortalUrl("https://op.jinritemai.com/")
                        .build();
                case "meituan" -> CpxVendorGuideRespVO.PidGuide.builder()
                        .platformCode("meituan")
                        .platformName("美团联盟")
                        .obtainPath("美团联盟后台 / 聚推客控制台 -> 推广位管理（或使用 sid 透传归因）")
                        .formatExample("默认推广位或渠道 sid：mt_default_001")
                        .filingRequirement("若通过聚推客/折淘客聚合接入，一般只需配置供应商 pubId/sid，无需单独在美团官方建复杂推广位。")
                        .testHint("在「平台配置中心」配置后点击测试，能正常拉取外卖红包/团购活动推广链接即可。")
                        .officialPortalUrl("https://union.meituan.com/")
                        .build();
                case "eleme" -> CpxVendorGuideRespVO.PidGuide.builder()
                        .platformCode("eleme")
                        .platformName("淘宝闪购")
                        .obtainPath("淘宝联盟 -> 推广位管理（复用意向淘宝导购 PID）或折淘客/聚推客活动位")
                        .formatExample("mm_12345678_23456789_34567890")
                        .filingRequirement("复用已授权的淘宝联盟推广位即可，确认已开通淘宝闪购/本地生活活动取链权限。")
                        .testHint("在「平台配置中心」完成淘宝闪购凭证与推广位配置并测试活动取链，返回有效领券链接即通过。")
                        .officialPortalUrl("https://pub.alimama.com/")
                        .build();
                case "vip" -> CpxVendorGuideRespVO.PidGuide.builder()
                        .platformCode("vip")
                        .platformName("唯品会")
                        .obtainPath("唯享客后台 (union.vip.com) -> 推广位管理 -> 新增渠道位")
                        .formatExample("vip_pid_10001")
                        .filingRequirement("确认唯享客账号或聚合商唯品会渠道已激活。")
                        .testHint("配置默认渠道位后在「平台配置中心」测试转链返回唯品会推广链即通过。")
                        .officialPortalUrl("https://union.vip.com/")
                        .build();
                case "didi" -> CpxVendorGuideRespVO.PidGuide.builder()
                        .platformCode("didi")
                        .platformName("滴滴联盟")
                        .obtainPath("滴滴联盟 / 聚推客控制台 -> 滴滴打车活动推广位")
                        .formatExample("didi_channel_001")
                        .filingRequirement("通过聚推客接入时直接复用聚推客 pubId 与活动 ID。")
                        .testHint("配置完成后在「平台配置中心」测试活动取链即可验证。")
                        .officialPortalUrl("https://union.didi.cn/")
                        .build();
                default -> null;
            };
            if (g != null) {
                list.add(g);
            }
        }
        return list;
    }

    private List<CpxVendorGuideRespVO.CredentialFieldGuide> buildCredentialFieldGuides(
            VendorBlueprint bp, Map<String, CpxVendorGuideRespVO.ConfigFieldMeta> mergedFields) {
        List<CpxVendorGuideRespVO.CredentialFieldGuide> list = new ArrayList<>();
        for (CpxVendorGuideRespVO.ConfigFieldMeta meta : mergedFields.values()) {
            String field = meta.getName();
            String example = switch (field) {
                case "appKey", "apiKey" -> "示例：2891xxxx 或 dtk_a1b2c3d4e5（仅演示格式）";
                case "appSecret" -> "示例：32位字母数字密钥（请直接在平台配置中心粘贴）";
                case "sid" -> "示例：6101a23b4567890cdef（折淘客/淘宝授权标识）";
                case "pid", "defaultAdzoneId" -> "示例：mm_12345678_23456789_34567890 或纯数字推广位 ID";
                case "unionId" -> "示例：1001234567（京东联盟账号 ID）";
                case "pubId" -> "示例：12345（聚推客开发者 PubId）";
                case "tbname" -> "示例：your_tb_account（已授权的淘宝联盟账号名）";
                case "authToken" -> "示例：access_token_xxxx（官方 OAuth 授权令牌）";
                case "apiBaseUrl" -> bp.defaultApiBaseUrl;
                default -> "按供应商控制台实际下发值填写";
            };
            String path = switch (field) {
                case "pid", "defaultAdzoneId" -> "联盟官方后台 -> 推广位管理（拿到后填在平台配置中心 -> 推广位）";
                case "sid" -> bp.officialPortalName + " -> 淘宝账号授权管理 -> 复制授权 SID";
                case "unionId" -> "京东联盟 -> 账号管理 -> 基本信息 -> 联盟 ID";
                case "pubId" -> "聚推客控制台 -> API 对接 -> 开发者配置 -> PubId";
                default -> bp.officialPortalName + " -> 控制台 -> 应用管理 / 接口凭证";
            };
            String note = Boolean.TRUE.equals(meta.getSensitive())
                    ? "敏感密钥：严禁写在备注或聊天记录，直接去「平台配置中心」加密录入"
                    : "可在「平台配置中心」对应步骤录入并随时测试生效";
            list.add(CpxVendorGuideRespVO.CredentialFieldGuide.builder()
                    .fieldName(field)
                    .label(meta.getLabel())
                    .obtainPath(path)
                    .exampleValue(example)
                    .required(meta.getRequired())
                    .sensitive(meta.getSensitive())
                    .note(note)
                    .build());
        }
        return list;
    }

    private String buildWhitelistSubmitTemplate(VendorBlueprint bp) {
        String ipText = systemOutboundIps.isEmpty()
                ? "{请向运维获取我方固定公网出口 IP 后替换此处}"
                : String.join("、", systemOutboundIps);
        StringBuilder sb = new StringBuilder();
        sb.append("【供应商/平台】").append(bp.vendorName).append("\n");
        sb.append("【申请事项】配置 API 接口服务器出口 IP 白名单");
        if (bp.requiresCallback) {
            sb.append("与事件回调通知地址");
        }
        sb.append("\n");
        sb.append("【我方服务端公网出口 IP】").append(ipText).append("\n");
        if (bp.requiresCallback) {
            sb.append("【我方 HTTPS 事件回调地址】").append(systemCallbackBaseUrl).append(bp.recommendedCallbackPath).append("\n");
            sb.append("【推荐回调验签方式】").append(bp.defaultSignAlgorithm)
                    .append("（签名头：").append(bp.defaultSignHeader).append("）\n");
        }
        if (bp.requiresOauthDomain) {
            sb.append("【OAuth 授权回调域名】").append(extractHostOrPlaceholder(systemCallbackBaseUrl)).append("\n");
        }
        sb.append("【操作位置】").append(bp.whitelistGuide);
        return sb.toString();
    }

    private String buildOpsIpRequestTemplate(VendorBlueprint bp) {
        return String.format(
                "【协助申请】正在对接「%s（%s）」API，需要我方服务端访问公网的固定出口 IP（IPv4 或 CIDR）用于提交至第三方接口白名单。\n"
                        + "1. 请提供生产/测试环境的固定公网出口 IP；\n"
                        + "2. 建议同步配置到后端环境变量 `qiji.cps.cpx.outbound-ips`（多个用英文逗号分隔），后续所有平台对接将自动带出，无需重复询问。",
                bp.vendorName,
                bp.vendorCode);
    }

    private String extractHostOrPlaceholder(String baseUrl) {
        try {
            String host = java.net.URI.create(baseUrl).getHost();
            return StringUtils.hasText(host) ? host : "cps.your-domain.com";
        } catch (Exception ex) {
            return "cps.your-domain.com";
        }
    }

    private Map<String, VendorBlueprint> buildVendorBlueprints() {
        Map<String, VendorBlueprint> map = new LinkedHashMap<>();

        map.put("zhetaoke", new VendorBlueprint(
                "zhetaoke", "折淘客", "aggregator", "全平台聚合 API",
                "一站式聚合淘宝、京东、拼多多、抖音、唯品会、美团与淘宝闪购，支持高佣转链、活动取链与订单同步",
                "新手全电商快速上线（首选）", "约 15-30 分钟",
                List.of(
                        "淘宝转链必须先在折淘客后台完成淘宝客授权获取 sid，并注意授权到期前续期",
                        "拼多多转链所用 PID 必须先完成多多进宝授权备案，否则转链会报错",
                        "折淘客以主动调用接口为主，无需配置复杂事件回调地址"
                ),
                List.of("taobao", "jd", "pdd", "eleme"),
                true, false, false, false,
                "CPS,CPA",
                "https://api.zhetaoke.com:10001",
                "/openapi/cpx/events/callback/zhetaoke",
                "CSV/Excel：order_id,platform_code,item_id,sid,pid,pay_amount,commission_amount,status",
                "折淘客开放平台", "https://www.zhetaoke.com/",
                "在折淘客后台「开发者中心 -> IP 白名单」配置我方服务端固定公网出口 IP，并完成淘宝/美团等子平台账号授权（获取 sid）。",
                "MD5", "X-Signature",
                List.of("taobao", "jd", "pdd", "douyin", "vip", "meituan", "eleme"),
                List.of("商品搜索", "高效转链", "订单同步", "活动取链"),
                List.of("appKey", "sid", "pid"),
                List.of(
                        eligibility("ztk_account", "注册折淘客开发者账号并开通 API 套餐", "账号与权限",
                                SCOPE_EXTERNAL_VENDOR, null,
                                "注册折淘客开放平台账号并开通所需电商/本地生活接口调用套餐。",
                                "https://www.zhetaoke.com/", true),
                        eligibility("ztk_ip_rule", "折淘客后台完成子平台账号授权（获取 sid）", "官方授权",
                                SCOPE_EXTERNAL_VENDOR, null,
                                "在折淘客控制台完成淘宝客/子平台官方授权绑定，生成可用 sid。",
                                "https://www.zhetaoke.com/", true)
                ),
                List.of(
                        material("ztk_appkey_sid", "获取折淘客 AppKey、淘宝授权 SID 与推广位 PID", SCOPE_EXTERNAL_VENDOR, null,
                                "从折淘客开放平台控制台复制 appkey 与已授权 sid，备好联盟推广位 PID 后前往「平台配置中心」录入测试。",
                                "折淘客后台 -> 开发者中心 -> 应用与授权管理", true, true)
                )
        ));

        map.put("dataoke", new VendorBlueprint(
                "dataoke", "大淘客", "aggregator", "综合电商聚合 API",
                "主打淘宝高佣转链、全网爆品选品库、超级搜索，同时覆盖京东、拼多多、抖音与唯品会",
                "高佣选品与淘宝超级搜索（推荐）", "约 20-40 分钟",
                List.of(
                        "大淘客开放平台需先创建应用并等待通过审核，建议直接复制下方应用说明模板提交",
                        "淘宝高佣授权有有效期，需留意控制台续期提醒避免转链失效",
                        "大淘客以主动调用接口为主，无需配置复杂事件回调地址"
                ),
                List.of("taobao", "jd", "pdd"),
                true, false, false, false,
                "CPS,CPA",
                "https://openapi.dataoke.com",
                "/openapi/cpx/events/callback/dataoke",
                "CSV/Excel：order_id,item_id,adzone_id,relation_id,pay_amount,commission_amount,order_status",
                "大淘客开放平台", "https://www.dataoke.com/kfpt/",
                "在大淘客开放平台「我的应用 -> 应用详情 -> IP 白名单」提交我方出口 IP，并确认淘宝联盟渠道授权处于有效期内。",
                "MD5", "X-Signature",
                List.of("taobao", "jd", "pdd", "douyin", "vip"),
                List.of("商品搜索", "爆品选品", "高效转链", "订单同步", "渠道归因"),
                List.of("appKey", "appSecret"),
                List.of(
                        eligibility("dtk_app", "大淘客开放平台认证并创建应用过审", "账号与权限",
                                SCOPE_EXTERNAL_VENDOR, null,
                                "完成大淘客开发者认证并创建应用，开通超级搜索、选品库与高效转链接口。",
                                "https://www.dataoke.com/kfpt/", true),
                        eligibility("dtk_tb_auth", "大淘客后台关联淘宝联盟高佣授权", "官方授权",
                                SCOPE_EXTERNAL_VENDOR, null,
                                "在控制台完成淘宝联盟账号授权并确认有效（注意定期续期）。",
                                "https://www.dataoke.com/kfpt/", true)
                ),
                List.of(
                        material("dtk_keys", "获取大淘客 AppKey / AppSecret 及推广位 PID", SCOPE_EXTERNAL_VENDOR, null,
                                "在大淘客开放平台应用详情页获取 AppKey 与 AppSecret，并前往「平台配置中心」加密录入测试。",
                                "大淘客开放平台 -> 我的应用 -> 应用详情", true, true)
                )
        ));

        map.put("haodanku", new VendorBlueprint(
                "haodanku", "好单库", "aggregator", "选品与高佣聚合 API",
                "提供精选爆品库、实时榜单、超级搜索与高佣转链能力，支持淘宝、京东、拼多多与抖音",
                "爆品榜单与达人选品库", "约 15-30 分钟",
                List.of(
                        "好单库控制台的 ApiKey 在本系统「平台配置中心」对应填入 AppKey 字段",
                        "使用高佣转链需确保关联的淘宝客账号名称（tbname）与 PID 一致"
                ),
                List.of("taobao", "jd", "pdd"),
                true, false, false, false,
                "CPS,CPA",
                "https://v2.api.haodanku.com",
                "/openapi/cpx/events/callback/haodanku",
                "CSV/Excel：order_id,item_id,pid,relation_id,pay_amount,commission_amount",
                "好单库开放平台", "https://www.haodanku.com/api/",
                "在好单库控制台「开放平台 -> IP 白名单」提交服务端出口 IP，并核对高佣转链所需的 tbname / pid 授权配置。",
                "HMAC_SHA256", "X-Signature",
                List.of("taobao", "jd", "pdd", "douyin"),
                List.of("爆品选品", "商品搜索", "高效转链"),
                List.of("appKey", "apiBaseUrl"),
                List.of(
                        eligibility("hdk_account", "开通好单库开放平台账号与接口套餐", "账号与权限",
                                SCOPE_EXTERNAL_VENDOR, null,
                                "已开通好单库开放平台账号及所需接口套餐（含高佣转链、爆品库与搜索接口）。",
                                "https://www.haodanku.com/api/", true)
                ),
                List.of(
                        material("hdk_apikey", "获取好单库 ApiKey 与联盟推广位 PID", SCOPE_EXTERNAL_VENDOR, null,
                                "从好单库控制台获取 apikey，并确认关联的淘宝客账号名称及推广位 PID。",
                                "好单库官网 -> 开放平台 -> 接口凭证", true, true)
                )
        ));

        map.put("dingdanxia", new VendorBlueprint(
                "dingdanxia", "订单侠", "aggregator", "联盟接口聚合 API",
                "提供淘宝、京东、拼多多、抖音等多平台转链、查券与订单同步接口服务",
                "轻量多平台转链与查券", "约 15-30 分钟",
                List.of(
                        "按需选购对应电商平台的接口包，避免未开通子平台包导致调用返回无权限",
                        "订单侠为主动调用模式，无需配置回调地址"
                ),
                List.of("taobao", "jd", "pdd"),
                true, false, false, false,
                "CPS,CPA",
                "https://api.tbk.dingdanxia.com",
                "/openapi/cpx/events/callback/dingdanxia",
                "CSV/Excel：order_id,platform_code,item_id,pid,pay_amount,commission_amount",
                "订单侠开放平台", "https://www.dingdanxia.com/",
                "在订单侠开放平台「控制台 -> IP 白名单」配置我方出口 IP，并按需完成淘宝/京东联盟授权绑定。",
                "HMAC_SHA256", "X-Signature",
                List.of("taobao", "jd", "pdd", "douyin"),
                List.of("商品搜索", "高效转链", "订单同步"),
                List.of("appKey"),
                List.of(
                        eligibility("ddx_account", "订单侠开发者实名与接口包开通", "账号与权限",
                                SCOPE_EXTERNAL_VENDOR, null,
                                "已在订单侠开放平台完成实名认证并开通对应联盟 API 接口包。",
                                "https://www.dingdanxia.com/", true)
                ),
                List.of(
                        material("ddx_apikey", "获取订单侠 ApiKey 与联盟授权信息", SCOPE_EXTERNAL_VENDOR, null,
                                "从订单侠开发者后台获取 ApiKey，并在「平台配置中心」加密录入测试。",
                                "订单侠开放平台 -> 控制台 -> 密钥管理", true, true)
                )
        ));

        map.put("jutuike", new VendorBlueprint(
                "jutuike", "聚推客联盟", "aggregator", "本地生活与泛生活聚合",
                "覆盖美团外卖/到店、滴滴打车、淘宝闪购、电影票等高频本地生活 CPS/CPA 活动取链与分佣",
                "本地生活高转化（外卖/打车/到店首选）", "约 15-30 分钟",
                List.of(
                        "聚推客无需在美团/滴滴官方单独申请繁琐资质，一个账号即可一站式取链",
                        "注意保留 pubId 与 sid 透传归因参数，便于订单精准归属到会员"
                ),
                List.of("meituan", "didi", "eleme"),
                true, true, false, false,
                "CPS,CPA",
                "https://api.jutuike.com",
                "/openapi/cpx/events/callback/jutuike",
                "CSV/Excel：order_sn,act_id,sid,pay_price,jtk_share_fee,status",
                "聚推客联盟开放平台", "https://www.jutuike.com/",
                "在聚推客后台「API 对接 -> 开发者配置」登记我方服务端公网出口 IP 白名单，如需实时订单通知可一并填写 HTTPS 回调地址。",
                "MD5", "X-Signature",
                List.of("meituan", "didi", "eleme", "taobao", "jd"),
                List.of("活动取链", "高效转链", "订单同步"),
                List.of("appKey", "pubId"),
                List.of(
                        eligibility("jtk_account", "聚推客渠道商入驻、实名与收款账户配置", "账号与权限",
                                SCOPE_EXTERNAL_VENDOR, null,
                                "完成聚推客账号实名/企业认证及结算账户配置，开通 API 取链与订单同步权限。",
                                "https://www.jutuike.com/", true)
                ),
                List.of(
                        material("jtk_apikey", "获取聚推客 ApiKey 与 PubId", SCOPE_EXTERNAL_VENDOR, null,
                                "获取 apikey、pub_id 及常用本地生活活动 ID 清单（外卖/打车/到店）。",
                                "聚推客控制台 -> API 对接 -> 开发者配置", true, true)
                )
        ));

        map.put("miaoyouquan", new VendorBlueprint(
                "miaoyouquan", "喵有卷", "aggregator", "电商返利聚合 API",
                "支持淘宝、京东、拼多多高佣查券、转链与订单同步的轻量聚合通道",
                "轻量化电商查券与备用通道", "约 15-20 分钟",
                List.of(
                        "在平台配置中心填入 Apkey 与绑定的 tbname 即可快速测试转链",
                        "主动调用模式，无需配置复杂事件回调"
                ),
                List.of("taobao", "jd", "pdd"),
                true, false, false, false,
                "CPS,CPA",
                "https://api.open.21ds.cn",
                "/openapi/cpx/events/callback/miaoyouquan",
                "CSV/Excel：order_id,item_id,pid,pay_amount,commission_amount",
                "喵有卷开放平台", "https://open.21ds.cn/",
                "在喵有卷开放平台配置固定出口 IP 白名单，并绑定有效联盟账号授权。",
                "MD5", "X-Signature",
                List.of("taobao", "jd", "pdd"),
                List.of("商品搜索", "高效转链", "订单同步"),
                List.of("appKey", "tbname"),
                List.of(
                        eligibility("myq_account", "注册喵有卷开放平台并开通接口套餐", "账号与权限",
                                SCOPE_EXTERNAL_VENDOR, null,
                                "已注册喵有卷开放平台并开通高佣转链与订单查询接口权限。",
                                "https://open.21ds.cn/", true)
                ),
                List.of(
                        material("myq_apkey", "获取喵有卷 Apkey 与已绑定 tbname", SCOPE_EXTERNAL_VENDOR, null,
                                "在喵有卷控制台获取 apkey 与已绑定的 tbname 授权信息。",
                                "喵有卷控制台 -> 应用凭证", true, true)
                )
        ));

        map.put("shihuizhu", new VendorBlueprint(
                "shihuizhu", "实惠猪", "aggregator", "电商返利聚合 API",
                "提供淘宝、京东、拼多多选品与转链通道，适合多通道容灾与比价备用",
                "多通道容灾与备用转链", "约 15-20 分钟",
                List.of("适合作为主聚合商之外的容灾备用通道，在平台配置中心可设为备用供应商"),
                List.of("taobao", "jd", "pdd"),
                true, false, false, false,
                "CPS,CPA",
                "https://api.shihuizhu.com",
                "/openapi/cpx/events/callback/shihuizhu",
                "CSV/Excel：order_id,item_id,pid,pay_amount,commission_amount",
                "实惠猪开放平台", "https://www.shihuizhu.com/",
                "在实惠猪开放平台配置我方出口 IP 白名单。",
                "MD5", "X-Signature",
                List.of("taobao", "jd", "pdd"),
                List.of("商品搜索", "高效转链"),
                List.of("appKey", "appSecret"),
                List.of(
                        eligibility("shz_account", "完成实惠猪开放平台账号审核与 API 开通", "账号与权限",
                                SCOPE_EXTERNAL_VENDOR, null,
                                "已完成实惠猪平台入驻与 API 接口调用权限开通。",
                                "https://www.shihuizhu.com/", true)
                ),
                List.of(
                        material("shz_key", "获取实惠猪 AppKey / AppSecret", SCOPE_EXTERNAL_VENDOR, null,
                                "从实惠猪后台获取接口密钥并在平台配置中心加密录入。",
                                "实惠猪控制台 -> API 配置", true, true)
                )
        ));

        map.put("csj", new VendorBlueprint(
                "csj", "穿山甲电商联盟", "aggregator", "内容电商聚合 API",
                "对接抖音精选联盟与穿山甲内容电商变现能力，支持商品选品、抖客转链与分佣回传",
                "抖音内容电商与 App 变现", "约 1-3 个工作日",
                List.of(
                        "穿山甲要求企业主体及已上架 App/小程序载体，建议提前准备好应用商店链接或软著",
                        "转链与订单同步需核对抖客 PID 与 external_info 归因规则"
                ),
                List.of("douyin"),
                true, true, false, false,
                "CPS,CPA,CPM",
                "https://open.csjplatform.com",
                "/openapi/cpx/events/callback/csj",
                "CSV/Excel：order_id,product_id,external_info,pay_amount,commission_amount",
                "穿山甲开放平台", "https://www.csjplatform.com/",
                "在穿山甲开放平台完成媒体应用审核、配置固定出口 IP 白名单与 HTTPS 回调地址。",
                "HMAC_SHA256", "X-Signature",
                List.of("douyin"),
                List.of("商品搜索", "高效转链", "订单同步"),
                List.of("appKey", "appSecret"),
                List.of(
                        eligibility("csj_media", "穿山甲企业认证与已上架媒体应用过审", "账号与权限",
                                SCOPE_EXTERNAL_VENDOR, null,
                                "已完成企业认证并在穿山甲平台创建已上架 App/小程序应用，开通电商联盟变现能力。",
                                "https://www.csjplatform.com/", true)
                ),
                List.of(
                        material("csj_keys", "获取穿山甲 AppId / AppKey / Secret 与抖客 PID", SCOPE_EXTERNAL_VENDOR, null,
                                "获取应用鉴权参数与抖客 PID 映射规则，在平台配置中心录入测试。",
                                "穿山甲控制台 -> 应用管理 -> 电商联盟", true, true)
                )
        ));

        map.put("official", new VendorBlueprint(
                "official", "官方直连 API", "official", "联盟官方直连",
                "直接对接淘宝联盟、京东联盟、拼多多、抖音精选联盟、唯品会、美团、滴滴、淘宝闪购等官方开放平台，零中间费、链路可控",
                "零中间费官方直连（规模化团队推荐）", "约 1-5 个工作日",
                List.of(
                        "官方直连普遍需要企业营业执照、对公账户及已备案推广载体，建议先勾选 1-2 个主力平台逐个打通",
                        "官方接口通常要求同时配置出口 IP 白名单、OAuth 授权域名和 HTTPS 回调地址"
                ),
                List.of("taobao", "jd", "pdd"),
                true, true, true, false,
                "CPS,CPA",
                "https://eco.taobao.com/router/rest",
                "/openapi/cpx/events/callback/official",
                "CSV/Excel：order_id,platform_code,item_id,adzone_id,pay_amount,commission_amount,status",
                "各大联盟官方开放平台", "https://open.taobao.com/",
                "在各目标联盟官方开放平台逐一提交我方固定出口 IP 白名单、OAuth 授权回调域名与 HTTPS 事件推送地址。",
                "HMAC_SHA256", "X-Signature",
                List.of("taobao", "jd", "pdd", "douyin", "vip", "meituan", "didi", "eleme"),
                List.of("商品搜索", "商品详情", "高效转链", "订单同步", "活动取链", "渠道归因"),
                List.of("appKey", "appSecret", "authToken"),
                List.of(
                        eligibility("official_entity", "企业营业执照与对公结算账户认证", "账号与资料",
                                SCOPE_EXTERNAL_VENDOR, null,
                                "已完成企业主体实名、对公打款账户及开票资质审核，满足官方开放平台准入要求。",
                                "https://open.taobao.com/", true),
                        eligibility("official_media_icp", "已备案域名 / 已上架 App 或小程序媒体载体", "账号与资料",
                                SCOPE_EXTERNAL_VENDOR, null,
                                "推广载体具备有效 ICP 备案与 HTTPS 证书，主体信息与开放平台账号一致。",
                                "", true)
                ),
                List.of(
                        material("official_app_keys", "获取官方开放平台 AppKey / AppSecret / AuthToken", SCOPE_EXTERNAL_VENDOR, null,
                                "按目标平台从官方开发者后台获取应用凭证，严禁明文留在备注中，请前往平台配置中心加密保存。",
                                "各联盟官方开放平台 -> 控制台 -> 应用管理", true, true)
                )
        ));

        map.put("custom", new VendorBlueprint(
                "custom", "自定义 CPX 任务 / 广告平台", "custom", "通用联盟 / 广告网盟",
                "适用于 CPA 拉新、CPL 留资、CPM/CPC 广告投放及 oCPA/oCPC 归因回传合作方",
                "自定义 CPA/CPL 广告与任务合作方", "视合作方商务联调进度",
                List.of(
                        "仅自定义 CPX 平台需要手工填写档案编码、API 地址和离线对账导入规范",
                        "联调前请与合作方互换公网出口 IP 并约定好事件回调签名算法"
                ),
                List.of(),
                true, true, false, true,
                "CPS,CPA,CPL,CPM,CPC,OCPA,OCPC",
                "https://openapi.partner.example.com",
                "/openapi/cpx/events/callback/custom",
                "CSV/JSON：source_event_id,tracking_id,event_type,conversion_amount,occur_time,status",
                "合作方开放平台 / 商务对接文档", "",
                "双方互换公网 IP 白名单：我方出口 IP 提交合作方加白，合作方回调出口 IP 配置到我方回调来源白名单。",
                "HMAC_SHA256", "X-Signature",
                List.of(),
                List.of("事件回传", "归因追踪", "离线对账"),
                List.of("appKey", "appSecret"),
                List.of(
                        eligibility("custom_contract", "商务合作协议与结算账期确认", "账号与资料",
                                SCOPE_EXTERNAL_VENDOR, null,
                                "已完成合作协议签署、计费口径（去重窗口/有效转化定义）及结算周期确认。",
                                "", true),
                        eligibility("custom_sandbox", "测试账号与联调环境开通", "账号与权限",
                                SCOPE_EXTERNAL_VENDOR, null,
                                "已获取合作方测试 Offer / 联调回调触发入口及技术对接人联系渠道。",
                                "", true)
                ),
                List.of(
                        material("custom_api_doc", "接口文档与事件回传规范", SCOPE_EXTERNAL_VENDOR, null,
                                "明确点击/曝光/留资/激活/付费事件回调字段、幂等键与重试策略。",
                                "合作方技术对接文档", true, false),
                        material("custom_sign_key", "接口鉴权凭证与回调验签密钥", SCOPE_PLATFORM_INTEGRATION, null,
                                "核对密钥交付渠道与回调签名算法，真实密钥仅由运维安全注入。",
                                "合作方安全渠道发放", true, true)
                )
        ));

        return map;
    }

    private Map<String, CpxPlatformTemplateRespVO> buildTemplates() {
        Map<String, CpxPlatformTemplateRespVO> map = new LinkedHashMap<>();

        map.put("taobao", CpxPlatformTemplateRespVO.builder()
                .templateCode("taobao")
                .platformCode("taobao")
                .platformName("淘宝联盟 / 聚合渠道")
                .category("综合电商")
                .tagline("支持官方淘宝联盟与大淘客/好单库/折淘客等聚合通道，适配 CPS 与高佣渠道归因")
                .recommendedMethods("CPS,CPA")
                .defaultApiBaseUrl("https://openapi.dataoke.com")
                .recommendedCallbackPath("/openapi/cpx/events/callback/taobao")
                .defaultImportTemplate("CSV/Excel：order_id,item_id,adzone_id,relation_id,pay_amount,commission_amount,order_status")
                .officialPortalName("淘宝联盟 / 阿里妈妈开放平台")
                .officialPortalUrl("https://pub.alimama.com/")
                .whitelistGuide("需将我方服务端固定公网出口 IP 提交至开放平台/聚合商后台 IP 白名单，并配置 HTTPS 授权与事件回调域名。")
                .defaultSignAlgorithm("HMAC_SHA256")
                .defaultSignHeader("X-Signature")
                .systemOutboundIps(systemOutboundIps)
                .systemCallbackBaseUrl(systemCallbackBaseUrl)
                .eligibilityItems(List.of(
                        eligibility("entity_license", "企业主体与结算账户认证", "主体资质", SCOPE_EXTERNAL_ALLIANCE, "taobao",
                                "已完成企业营业执照认证、支付宝/对公结算账号绑定及税务信息核验。",
                                "https://pub.alimama.com/", true),
                        eligibility("media_icp", "媒体位与 ICP 备案资质", "媒体资质", SCOPE_EXTERNAL_ALLIANCE, "taobao",
                                "已备齐已备案域名、小程序或已上架 App 媒体信息，满足渠道备案审核要求。",
                                "https://pub.alimama.com/", true),
                        eligibility("high_commission_perm", "高佣转链与订单同步权限", "API 权限", SCOPE_EXTERNAL_VENDOR, "taobao",
                                "已开通物料搜索、高效转链及订单明细查询接口权限（官方或聚合供应商）。",
                                "https://open.taobao.com/", true)
                ))
                .materialItems(List.of(
                        material("app_key_secret", "AppKey / AppSecret 或聚合 API Key", SCOPE_PLATFORM_ONBOARDING, "taobao",
                                "用于接口鉴权与签名，实际密钥请在「平台配置中心」加密保存，此处仅核对是否备齐。",
                                "开放平台应用详情 / 聚合商控制台 -> 应用管理", true, true),
                        material("pid_adzone", "默认推广位 PID / AdzoneId 清单", SCOPE_PLATFORM_ONBOARDING, "taobao",
                                "至少准备 1 个默认通用推广位（mm_xxx_xxx_xxx），如启用会员归因需附渠道专属位。",
                                "淘宝联盟后台 -> 推广管理 -> 推广位管理", true, false)
                ))
                .build());

        map.put("jd", CpxPlatformTemplateRespVO.builder()
                .templateCode("jd")
                .platformCode("jd")
                .platformName("京东联盟")
                .category("综合电商")
                .tagline("适用于京东商品选品、推广转链、订单归因与 CPX 任务结算")
                .recommendedMethods("CPS,CPA")
                .defaultApiBaseUrl("https://api.jd.com/routerjson")
                .recommendedCallbackPath("/openapi/cpx/events/callback/jd")
                .defaultImportTemplate("CSV/Excel：order_id,sku_id,position_id,estimate_cos_price,estimate_fee,valid_code")
                .officialPortalName("京东联盟开放平台")
                .officialPortalUrl("https://union.jd.com/")
                .whitelistGuide("在京东联盟/聚合服务商后台提交服务端出口 IP 白名单，并配置合规的回调域名与签名密钥。")
                .defaultSignAlgorithm("MD5")
                .defaultSignHeader("X-Signature")
                .systemOutboundIps(systemOutboundIps)
                .systemCallbackBaseUrl(systemCallbackBaseUrl)
                .eligibilityItems(List.of(
                        eligibility("jd_entity", "企业/个体实名与收款账户核验", "主体资质", SCOPE_EXTERNAL_ALLIANCE, "jd",
                                "已完成京东联盟账号实名认证、银行收款账户及开票资质确认。",
                                "https://union.jd.com/", true),
                        eligibility("jd_media", "网站/App/小程序媒体备案通过", "媒体资质", SCOPE_EXTERNAL_ALLIANCE, "jd",
                                "推广载体已通过京东联盟媒体审核，ICP 备案或应用商店信息一致。",
                                "https://union.jd.com/", true)
                ))
                .materialItems(List.of(
                        material("jd_union_id", "联盟 ID（UnionId）与站点 SiteId", SCOPE_EXTERNAL_ALLIANCE, "jd",
                                "用于生成推广链接和绑定订单归因主体。",
                                "京东联盟 -> 账号管理 / 推广管理 -> 媒体管理", true, false),
                        material("jd_app_credentials", "AppKey / AppSecret / 授权 Key", SCOPE_PLATFORM_ONBOARDING, "jd",
                                "实际密钥统一在「平台配置中心」录入加密，此处仅核对是否获取完成。",
                                "京东联盟开放平台 -> 我的应用", true, true)
                ))
                .build());

        map.put("pdd", CpxPlatformTemplateRespVO.builder()
                .templateCode("pdd")
                .platformCode("pdd")
                .platformName("拼多多多多进宝")
                .category("综合电商")
                .tagline("支持多多进宝商品搜索、转链、推广位备案与返利订单追踪")
                .recommendedMethods("CPS,CPA")
                .defaultApiBaseUrl("https://gw-api.pinduoduo.com/api/router")
                .recommendedCallbackPath("/openapi/cpx/events/callback/pdd")
                .defaultImportTemplate("CSV/Excel：order_sn,goods_sign,p_id,order_amount,promotion_amount,order_status")
                .officialPortalName("拼多多开放平台 / 多多进宝")
                .officialPortalUrl("https://jinbao.pinduoduo.com/")
                .whitelistGuide("拼多多开放平台需配置服务端出口 IP 白名单、OAuth 回调域名，并完成 PID 渠道备案。")
                .defaultSignAlgorithm("MD5")
                .defaultSignHeader("X-Signature")
                .systemOutboundIps(systemOutboundIps)
                .systemCallbackBaseUrl(systemCallbackBaseUrl)
                .eligibilityItems(List.of(
                        eligibility("pdd_account", "多多客企业主体认证", "主体资质", SCOPE_EXTERNAL_ALLIANCE, "pdd",
                                "已完成多多进宝主体认证与打款账户配置。",
                                "https://jinbao.pinduoduo.com/", true),
                        eligibility("pdd_pid_filing", "推广位 PID 备案状态确认", "归因权限", SCOPE_EXTERNAL_ALLIANCE, "pdd",
                                "确认已了解并可调用或完成多多进宝推广位授权备案流程。",
                                "https://jinbao.pinduoduo.com/", true)
                ))
                .materialItems(List.of(
                        material("pdd_client_secret", "ClientId / ClientSecret", SCOPE_PLATFORM_ONBOARDING, "pdd",
                                "开放平台应用调用凭证，仅核对备齐情况，密钥在「平台配置中心」维护。",
                                "拼多多开放平台 -> 控制台 -> 应用管理", true, true),
                        material("pdd_pid", "已备案默认 PID", SCOPE_PLATFORM_ONBOARDING, "pdd",
                                "格式一般为 xxx_xxx，用于推广转链及归因兜底。",
                                "多多进宝 -> 推广管理 -> 推广位管理", true, false)
                ))
                .build());

        map.put("douyin", CpxPlatformTemplateRespVO.builder()
                .templateCode("douyin")
                .platformCode("douyin")
                .platformName("抖音精选联盟")
                .category("内容电商")
                .tagline("支持抖客选品、口令/短链转链、直播间与商品 CPS 归因")
                .recommendedMethods("CPS,CPA,CPM")
                .defaultApiBaseUrl("https://openapi-fxg.jinritemai.com")
                .recommendedCallbackPath("/openapi/cpx/events/callback/douyin")
                .defaultImportTemplate("CSV/Excel：order_id,product_id,external_info,pay_goods_amount,estimated_commission,flow_point")
                .officialPortalName("抖店开放平台 / 精选联盟")
                .officialPortalUrl("https://op.jinritemai.com/")
                .whitelistGuide("需在抖店开放平台配置服务器出口 IP 白名单、消息推送 HTTPS 回调地址及应用安全域名。")
                .defaultSignAlgorithm("HMAC_SHA256")
                .defaultSignHeader("Event-Sign")
                .systemOutboundIps(systemOutboundIps)
                .systemCallbackBaseUrl(systemCallbackBaseUrl)
                .eligibilityItems(List.of(
                        eligibility("dy_entity", "企业营业执照与抖客/服务商入驻", "主体资质", SCOPE_EXTERNAL_ALLIANCE, "douyin",
                                "已完成企业主体入驻、对公结算账户与保证金/协议签署。",
                                "https://op.jinritemai.com/", true),
                        eligibility("dy_app_review", "抖店开放平台应用与接口包审核", "API 权限", SCOPE_EXTERNAL_ALLIANCE, "douyin",
                                "已申请并获批精选联盟商品、转链及订单查询权限包。",
                                "https://op.jinritemai.com/", true)
                ))
                .materialItems(List.of(
                        material("dy_app_key", "AppKey / AppSecret", SCOPE_PLATFORM_ONBOARDING, "douyin",
                                "应用鉴权凭证（敏感信息在平台配置中心加密托管）。",
                                "抖店开放平台 -> 控制台 -> 应用概览", true, true),
                        material("dy_pid", "抖客 PID / external_info 归因规范", SCOPE_PLATFORM_ONBOARDING, "douyin",
                                "用于识别站外推广位和会员透传参数。",
                                "精选联盟 / 抖客后台 -> 推广位管理", true, false)
                ))
                .build());

        map.put("meituan", CpxPlatformTemplateRespVO.builder()
                .templateCode("meituan")
                .platformCode("meituan")
                .platformName("美团联盟 / 本地生活")
                .category("本地生活")
                .tagline("适用于外卖红包、到店团购、酒旅门票等高频本地生活 CPS/CPA 推广")
                .recommendedMethods("CPS,CPA")
                .defaultApiBaseUrl("https://openapi.meituan.com")
                .recommendedCallbackPath("/openapi/cpx/events/callback/meituan")
                .defaultImportTemplate("CSV/Excel：order_id,act_id,sid,pay_price,profit,status")
                .officialPortalName("美团联盟开放平台")
                .officialPortalUrl("https://union.meituan.com/")
                .whitelistGuide("美团分销/聚合接口要求配置固定公网出口 IP 白名单，并确保活动回调链接使用 HTTPS。")
                .defaultSignAlgorithm("MD5")
                .defaultSignHeader("X-Signature")
                .systemOutboundIps(systemOutboundIps)
                .systemCallbackBaseUrl(systemCallbackBaseUrl)
                .eligibilityItems(List.of(
                        eligibility("mt_entity", "美团联盟企业主体与结算认证", "主体资质", SCOPE_EXTERNAL_ALLIANCE, "meituan",
                                "已完成企业主体入驻与结算银行信息审核。",
                                "https://union.meituan.com/", true)
                ))
                .materialItems(List.of(
                        material("mt_app_key", "AppKey / Secret 或聚合商渠道 Key", SCOPE_PLATFORM_ONBOARDING, "meituan",
                                "接口签名凭证，仅在此登记准备状态。",
                                "美团联盟 -> 开发配置 / 聚合商控制台", true, true)
                ))
                .build());

        map.put("taobao_flash", CpxPlatformTemplateRespVO.builder()
                .templateCode("taobao_flash")
                .platformCode("eleme")
                .platformName("淘宝闪购")
                .category("本地生活")
                .tagline("面向即时零售与餐饮外卖场景的活动取链、领券推广及订单结算")
                .recommendedMethods("CPS,CPA")
                .defaultApiBaseUrl("https://api.zhetaoke.com:10001")
                .recommendedCallbackPath("/openapi/cpx/events/callback/eleme")
                .defaultImportTemplate("CSV/Excel：order_id,activity_id,adzone_id,sid,pay_amount,commission_amount,status")
                .officialPortalName("淘宝联盟 / 淘宝闪购推广平台")
                .officialPortalUrl("https://pub.alimama.com/")
                .whitelistGuide("核对出口 IP 白名单及活动链接透传域名白名单，保障即时零售活动领券与归因链路稳定。")
                .defaultSignAlgorithm("HMAC_SHA256")
                .defaultSignHeader("X-Signature")
                .systemOutboundIps(systemOutboundIps)
                .systemCallbackBaseUrl(systemCallbackBaseUrl)
                .eligibilityItems(List.of(
                        eligibility("tf_activity_perm", "淘宝闪购活动取链与订单查询权限", "API 权限", SCOPE_EXTERNAL_ALLIANCE, "eleme",
                                "已开通本地生活/淘宝闪购官方活动取链及订单明细同步权限。",
                                "https://pub.alimama.com/", true)
                ))
                .materialItems(List.of(
                        material("tf_credentials", "联盟或聚合商调用凭证", SCOPE_PLATFORM_ONBOARDING, "eleme",
                                "核对 AppKey / Secret 是否就绪（敏感密钥在平台配置中心加密保存）。",
                                "开放平台或聚合商控制台", true, true)
                ))
                .build());

        map.put("custom", CpxPlatformTemplateRespVO.builder()
                .templateCode("custom")
                .platformCode("")
                .platformName("自定义 CPX 任务 / 广告平台")
                .category("通用联盟 / 广告网盟")
                .tagline("适用于 CPA 拉新、CPL 留资、CPM/CPC 广告投放及 oCPA/oCPC 归因回传平台")
                .recommendedMethods("CPS,CPA,CPL,CPM,CPC,OCPA,OCPC")
                .defaultApiBaseUrl("https://openapi.partner.example.com")
                .recommendedCallbackPath("/openapi/cpx/events/callback/custom")
                .defaultImportTemplate("CSV/JSON：source_event_id,tracking_id,event_type,conversion_amount,occur_time,status")
                .officialPortalName("合作方开放平台 / 商务对接文档")
                .officialPortalUrl("")
                .whitelistGuide("双方互换公网 IP 白名单：我方出口 IP 提交给合作方加白，合作方回调出口 IP 配置到我方回调来源白名单。")
                .defaultSignAlgorithm("HMAC_SHA256")
                .defaultSignHeader("X-Signature")
                .systemOutboundIps(systemOutboundIps)
                .systemCallbackBaseUrl(systemCallbackBaseUrl)
                .eligibilityItems(List.of(
                        eligibility("custom_contract", "商务合作协议与结算账期确认", "主体资质", SCOPE_EXTERNAL_VENDOR, null,
                                "已完成合作协议签署、计费口径（去重窗口/有效转化定义）及结算周期确认。",
                                "", true)
                ))
                .materialItems(List.of(
                        material("custom_api_doc", "接口文档与事件回传规范", SCOPE_EXTERNAL_VENDOR, null,
                                "明确点击/曝光/留资/激活/付费事件回调字段、幂等键与重试策略。",
                                "合作方技术对接文档", true, false)
                ))
                .build());

        return map;
    }

    private CpxPlatformOnboardingGuideVO.EligibilityItem eligibility(
            String key, String title, String category, String configScope, String platformCode,
            String description, String officialGuideUrl, boolean required) {
        return CpxPlatformOnboardingGuideVO.EligibilityItem.builder()
                .key(key)
                .title(title)
                .category(category)
                .configScope(configScope)
                .platformCode(platformCode)
                .description(description)
                .officialGuideUrl(officialGuideUrl)
                .required(required)
                .status("PENDING")
                .custom(false)
                .build();
    }

    private CpxPlatformOnboardingGuideVO.MaterialItem material(
            String key, String title, String configScope, String platformCode,
            String description, String obtainPath, boolean required, boolean sensitive) {
        return CpxPlatformOnboardingGuideVO.MaterialItem.builder()
                .key(key)
                .title(title)
                .configScope(configScope)
                .platformCode(platformCode)
                .description(description)
                .obtainPath(obtainPath)
                .required(required)
                .sensitive(sensitive)
                .status("NOT_READY")
                .custom(false)
                .build();
    }

    private CpxPlatformOnboardingGuideVO.EligibilityItem copyEligibility(CpxPlatformOnboardingGuideVO.EligibilityItem e) {
        return CpxPlatformOnboardingGuideVO.EligibilityItem.builder()
                .key(e.getKey())
                .title(e.getTitle())
                .category(e.getCategory())
                .configScope(e.getConfigScope())
                .platformCode(e.getPlatformCode())
                .description(e.getDescription())
                .officialGuideUrl(e.getOfficialGuideUrl())
                .required(e.getRequired())
                .status(e.getStatus())
                .remark(e.getRemark())
                .custom(e.getCustom())
                .build();
    }

    private CpxPlatformOnboardingGuideVO.MaterialItem copyMaterial(CpxPlatformOnboardingGuideVO.MaterialItem m) {
        return CpxPlatformOnboardingGuideVO.MaterialItem.builder()
                .key(m.getKey())
                .title(m.getTitle())
                .configScope(m.getConfigScope())
                .platformCode(m.getPlatformCode())
                .description(m.getDescription())
                .obtainPath(m.getObtainPath())
                .required(m.getRequired())
                .sensitive(m.getSensitive())
                .status(m.getStatus())
                .referenceHint(m.getReferenceHint())
                .remark(m.getRemark())
                .custom(m.getCustom())
                .configEntryRoute(m.getConfigEntryRoute())
                .configEntryStep(m.getConfigEntryStep())
                .configEntryLabel(m.getConfigEntryLabel())
                .fieldKey(m.getFieldKey())
                .build();
    }

    private CpxPlatformTemplateRespVO copyTemplate(CpxPlatformTemplateRespVO src) {
        return CpxPlatformTemplateRespVO.builder()
                .templateCode(src.getTemplateCode())
                .platformCode(src.getPlatformCode())
                .platformName(src.getPlatformName())
                .category(src.getCategory())
                .tagline(src.getTagline())
                .recommendedMethods(src.getRecommendedMethods())
                .defaultApiBaseUrl(src.getDefaultApiBaseUrl())
                .recommendedCallbackPath(src.getRecommendedCallbackPath())
                .defaultImportTemplate(src.getDefaultImportTemplate())
                .officialPortalName(src.getOfficialPortalName())
                .officialPortalUrl(src.getOfficialPortalUrl())
                .whitelistGuide(src.getWhitelistGuide())
                .defaultSignAlgorithm(src.getDefaultSignAlgorithm())
                .defaultSignHeader(src.getDefaultSignHeader())
                .systemOutboundIps(src.getSystemOutboundIps() == null ? List.of() : new ArrayList<>(src.getSystemOutboundIps()))
                .systemCallbackBaseUrl(src.getSystemCallbackBaseUrl())
                .eligibilityItems(src.getEligibilityItems().stream().map(this::copyEligibility).toList())
                .materialItems(src.getMaterialItems().stream().map(this::copyMaterial).toList())
                .build();
    }

    private boolean isSensitiveField(String name) {
        return Set.of("appKey", "apiKey", "appSecret", "authToken").contains(name);
    }

    private static List<String> parseCommaList(String raw) {
        if (!StringUtils.hasText(raw)) {
            return List.of();
        }
        return Arrays.stream(raw.split("[,;\\s]+"))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
    }

    private record VendorBlueprint(
            String vendorCode,
            String vendorName,
            String vendorType,
            String category,
            String tagline,
            String recommendedScene,
            String estimatedTime,
            List<String> pitfallTips,
            List<String> defaultSelectedPlatforms,
            boolean requiresOutboundIpWhitelist,
            boolean requiresCallback,
            boolean requiresOauthDomain,
            boolean requiresImportTemplate,
            String recommendedMethods,
            String defaultApiBaseUrl,
            String recommendedCallbackPath,
            String defaultImportTemplate,
            String officialPortalName,
            String officialPortalUrl,
            String whitelistGuide,
            String defaultSignAlgorithm,
            String defaultSignHeader,
            List<String> defaultPlatforms,
            List<String> defaultCapabilities,
            List<String> defaultFields,
            List<CpxPlatformOnboardingGuideVO.EligibilityItem> vendorEligibilityItems,
            List<CpxPlatformOnboardingGuideVO.MaterialItem> vendorMaterialItems
    ) {
    }
}
