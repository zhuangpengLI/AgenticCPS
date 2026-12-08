package com.qiji.cps.module.cps.service.cpx;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qiji.cps.framework.common.pojo.PageResult;
import com.qiji.cps.module.cps.client.CpsVendorConfigField;
import com.qiji.cps.module.cps.client.CpsVendorConfigSchema;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformOnboardingGuideVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformPreflightReqVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformPreflightRespVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformProfileRespVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformTemplateRespVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxVendorGuideRespVO;
import com.qiji.cps.module.cps.controller.admin.onboarding.vo.CpsOnboardingVendorRespVO;
import com.qiji.cps.module.cps.controller.admin.onboarding.vo.CpsPlatformOnboardingDetailRespVO;
import com.qiji.cps.module.cps.controller.admin.onboarding.vo.CpsPlatformOnboardingPageRespVO;
import com.qiji.cps.module.cps.controller.admin.onboarding.vo.CpsPlatformOnboardingPayloadRespVO;
import com.qiji.cps.module.cps.controller.admin.onboarding.vo.CpsVendorDescriptorRespVO;
import com.qiji.cps.module.cps.dal.dataobject.cpx.CpxPlatformProfileDO;
import com.qiji.cps.module.cps.service.onboarding.CpsPlatformOnboardingLifecycleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CpxPlatformOnboardingEvaluatorTest {

    private ObjectMapper objectMapper;
    private CpxPlatformTemplateRegistry templateRegistry;
    private CpxPlatformOnboardingEvaluator evaluator;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        templateRegistry = new CpxPlatformTemplateRegistry("203.0.113.10,203.0.113.11", "https://cps.example.com");
        evaluator = new CpxPlatformOnboardingEvaluator(objectMapper, templateRegistry);
    }

    @Test
    @DisplayName("templates - 提供主流平台接入预设且包含资格项、材料项与出口 IP 提示")
    void listTemplates_returnsStructuredPlatformPresets() {
        List<CpxPlatformTemplateRespVO> templates = templateRegistry.listTemplates();

        assertTrue(templates.size() >= 6);
        assertTrue(templates.stream().anyMatch(t -> "taobao".equals(t.getTemplateCode())));
        assertTrue(templates.stream().anyMatch(t -> "jd".equals(t.getTemplateCode())));
        assertTrue(templates.stream().anyMatch(t -> "pdd".equals(t.getTemplateCode())));
        assertTrue(templates.stream().anyMatch(t -> "douyin".equals(t.getTemplateCode())));
        assertTrue(templates.stream().anyMatch(t -> "meituan".equals(t.getTemplateCode())));
        assertTrue(templates.stream().anyMatch(t -> "taobao_flash".equals(t.getTemplateCode())));
        assertTrue(templates.stream().anyMatch(t -> "custom".equals(t.getTemplateCode())));

        for (CpxPlatformTemplateRespVO template : templates) {
            assertFalse(template.getEligibilityItems().isEmpty(), "eligibilityItems should not be empty: " + template.getTemplateCode());
            assertFalse(template.getMaterialItems().isEmpty(), "materialItems should not be empty: " + template.getTemplateCode());
            assertEquals(List.of("203.0.113.10", "203.0.113.11"), template.getSystemOutboundIps());
            assertFalse(template.getPlatformName().contains("饿了么"));
        }
    }

    @Test
    @DisplayName("vendorGuides - 按 API 供应商维度融合能力描述符、字段要求与平台侧配置入口")
    void listVendorGuides_fusesDescriptorsAndSanitizedRuntimeStatus() {
        CpsPlatformOnboardingLifecycleService lifecycleService = Mockito.mock(CpsPlatformOnboardingLifecycleService.class);
        CpsVendorDescriptorRespVO ztkTaobao = CpsVendorDescriptorRespVO.builder()
                .vendorCode("zhetaoke")
                .platformCode("taobao")
                .vendorType("aggregator")
                .capabilities(List.of("SEARCH_GOODS", "CONVERT_LINK", "SYNC_ORDERS"))
                .configSchema(new CpsVendorConfigSchema(List.of(
                        CpsVendorConfigField.required("appKey", true),
                        CpsVendorConfigField.required("sid", false)
                )))
                .build();
        when(lifecycleService.getVendorDescriptors(null)).thenReturn(List.of(ztkTaobao));
        when(lifecycleService.getPage(any())).thenReturn(new PageResult<>(List.of(
                CpsPlatformOnboardingPageRespVO.builder()
                        .platformCode("taobao")
                        .platformName("淘宝联盟")
                        .primaryVendorCode("zhetaoke")
                        .runtimeDefaultAdzoneId("mm_1_2_3")
                        .defaultRebateRate(new BigDecimal("80"))
                        .completionPercent(100)
                        .connectionStatus("SUCCESS")
                        .runtimeStatus(1)
                        .build()
        ), 1L));
        CpsPlatformOnboardingDetailRespVO detailResp = new CpsPlatformOnboardingDetailRespVO();
        detailResp.setPlatformCode("taobao");
        detailResp.setPayload(CpsPlatformOnboardingPayloadRespVO.builder()
                .vendors(List.of(CpsOnboardingVendorRespVO.builder()
                        .vendorCode("zhetaoke")
                        .appKeyConfigured(true)
                        .configuredFields(List.of("appKey", "sid"))
                        .status(1)
                        .build()))
                .runtimeDefaultAdzoneId("mm_1_2_3")
                .build());
        when(lifecycleService.getDetail("taobao")).thenReturn(detailResp);

        CpxVendorRuntimeStatusReader reader = new CpxVendorRuntimeStatusReader(lifecycleService);
        List<CpxVendorGuideRespVO> guides = templateRegistry.listVendorGuides(
                reader.listVendorDescriptors(), reader, List.of());

        assertTrue(guides.stream().anyMatch(g -> "zhetaoke".equals(g.getVendorCode()) && "aggregator".equals(g.getVendorType())));
        assertTrue(guides.stream().anyMatch(g -> "dataoke".equals(g.getVendorCode())));
        assertTrue(guides.stream().anyMatch(g -> "haodanku".equals(g.getVendorCode())));
        assertTrue(guides.stream().anyMatch(g -> "jutuike".equals(g.getVendorCode())));
        assertTrue(guides.stream().anyMatch(g -> "official".equals(g.getVendorCode()) && "official".equals(g.getVendorType())));
        assertTrue(guides.stream().anyMatch(g -> "custom".equals(g.getVendorCode())));
        assertFalse(guides.stream().anyMatch(g -> "miaoyouquan".equals(g.getVendorCode())));
        assertFalse(guides.stream().anyMatch(g -> "shihuizhu".equals(g.getVendorCode())));

        CpxVendorGuideRespVO ztk = guides.stream().filter(g -> "zhetaoke".equals(g.getVendorCode())).findFirst().orElseThrow();
        CpxVendorGuideRespVO.SupportedPlatform tbPlatform = ztk.getSupportedPlatforms().stream()
                .filter(p -> "taobao".equals(p.getPlatformCode())).findFirst().orElseThrow();
        assertTrue(Boolean.TRUE.equals(tbPlatform.getRuntimeStatus().getCredentialsConfigured()));
        assertTrue(Boolean.TRUE.equals(tbPlatform.getRuntimeStatus().getAdzoneConfigured()));
        assertEquals("CONNECTED", tbPlatform.getRuntimeStatus().getConnectionStatus());
        assertTrue(Boolean.TRUE.equals(tbPlatform.getRuntimeStatus().getRuntimeEnabled()));
        assertTrue(tbPlatform.getConfigFields().stream().anyMatch(f -> "sid".equals(f.getName())));

        // 验证新增的实操引导、模板与能力开关元数据
        assertNotNull(ztk.getRecommendedScene());
        assertNotNull(ztk.getEstimatedTime());
        assertFalse(ztk.getPitfallTips().isEmpty());
        assertFalse(ztk.getDefaultSelectedPlatforms().isEmpty());
        assertTrue(Boolean.TRUE.equals(ztk.getRequiresOutboundIpWhitelist()));
        assertFalse(Boolean.TRUE.equals(ztk.getRequiresCallback()));
        assertFalse(ztk.getApplicationCopyTemplates().isEmpty());
        assertFalse(ztk.getPidGuides().isEmpty());
        assertFalse(ztk.getCredentialFieldGuides().isEmpty());
        assertNotNull(ztk.getWhitelistSubmitTemplate());
        assertTrue(ztk.getWhitelistSubmitTemplate().contains("203.0.113.10"));
        assertNotNull(ztk.getOpsIpRequestTemplate());

        // 验证平台侧配置项带有明确的配置入口
        assertTrue(ztk.getMaterialItems().stream().anyMatch(m ->
                CpxPlatformTemplateRegistry.SCOPE_PLATFORM_ONBOARDING.equals(m.getConfigScope())
                        && "vendor".equals(m.getConfigEntryStep())
                        && "/cps-config/platform-onboarding".equals(m.getConfigEntryRoute())));

        // 确认全量模板无过时“饿了么”文案
        for (CpxVendorGuideRespVO guide : guides) {
            assertFalse(guide.getVendorName().contains("饿了么"));
            for (CpxVendorGuideRespVO.SupportedPlatform sp : guide.getSupportedPlatforms()) {
                assertFalse(sp.getPlatformName().contains("饿了么"));
            }
        }
    }

    @Test
    @DisplayName("preflight - 联动平台配置中心生成平台侧待配置检查项与直达入口路由")
    void preflight_generatesPlatformSideChecksWithDirectOnboardingRoutes() {
        CpsPlatformOnboardingLifecycleService lifecycleService = Mockito.mock(CpsPlatformOnboardingLifecycleService.class);
        when(lifecycleService.getVendorDescriptors(null)).thenReturn(List.of());
        when(lifecycleService.getPage(any())).thenReturn(new PageResult<>(List.of(), 0L));
        when(lifecycleService.getDetail("jd")).thenReturn(null);

        CpxVendorRuntimeStatusReader reader = new CpxVendorRuntimeStatusReader(lifecycleService);
        CpxPlatformOnboardingEvaluator connectedEvaluator =
                new CpxPlatformOnboardingEvaluator(objectMapper, templateRegistry, reader);

        CpxPlatformPreflightReqVO req = buildReadyRequest("jd");
        req.getOnboardingGuide().setVendorCode("dataoke");
        req.getOnboardingGuide().setVendorName("大淘客");
        req.getOnboardingGuide().setVendorType("aggregator");
        req.getOnboardingGuide().setTargetPlatformCodes(List.of("jd"));

        CpxPlatformPreflightRespVO resp = connectedEvaluator.preflight(req);

        assertTrue(resp.getPassed());
        assertEquals("dataoke", resp.getVendorCode());
        assertFalse(resp.getPlatformSideItems().isEmpty());
        assertTrue(resp.getPlatformSidePendingCount() > 0);
        assertTrue(resp.getPlatformSideItems().stream().anyMatch(item ->
                "PLATFORM_CONFIG_ROUTE".equals(item.getActionType())
                        && "jd".equals(item.getActionPlatformCode())
                        && "dataoke".equals(item.getActionVendorCode())
                        && "vendor".equals(item.getActionStep())
                        && item.getActionRoute().contains("/cps-config/platform-onboarding?mode=edit&platformCode=jd&vendorCode=dataoke&step=vendor")));
    }

    @Test
    @DisplayName("mergeExtraConfig - 合并向导配置时保留历史自定义 JSON 键并写入最新 schemaVersion")
    @SuppressWarnings("unchecked")
    void mergeExtraConfig_preservesLegacyKeysAndEmbedsOnboardingGuide() throws Exception {
        CpxPlatformOnboardingGuideVO guide = CpxPlatformOnboardingGuideVO.builder()
                .templateCode("zhetaoke")
                .vendorCode("zhetaoke")
                .vendorName("折淘客")
                .vendorType("aggregator")
                .targetPlatformCodes(List.of("taobao", "jd"))
                .whitelistConfig(CpxPlatformOnboardingGuideVO.WhitelistConfig.builder()
                        .serverOutboundIps(List.of("203.0.113.10"))
                        .callbackSignAlgorithm("HMAC_SHA256")
                        .whitelistConfirmed(true)
                        .build())
                .build();

        String merged = evaluator.mergeExtraConfig("{\"legacyFlag\":true,\"partnerId\":\"p-100\"}", guide);
        Map<String, Object> parsed = objectMapper.readValue(merged, Map.class);

        assertEquals(Boolean.TRUE, parsed.get("legacyFlag"));
        assertEquals("p-100", parsed.get("partnerId"));
        assertNotNull(parsed.get("onboardingGuide"));

        CpxPlatformOnboardingGuideVO extracted = evaluator.parseGuide(merged, "zhetaoke");
        assertEquals(CpxPlatformOnboardingGuideVO.CURRENT_SCHEMA_VERSION, extracted.getSchemaVersion());
        assertEquals("zhetaoke", extracted.getVendorCode());
        assertEquals(List.of("taobao", "jd"), extracted.getTargetPlatformCodes());
        assertEquals(List.of("203.0.113.10"), extracted.getWhitelistConfig().getServerOutboundIps());
    }

    @Test
    @DisplayName("preflight - 拦截非法 IP/CIDR 与内网 SSRF 地址")
    void preflight_blocksInvalidWhitelistAndInternalSsrfUrls() {
        CpxPlatformPreflightReqVO req = buildReadyRequest("taobao");
        req.setApiBaseUrl("http://169.254.169.254/latest/meta-data");
        req.setCallbackUrl("https://127.0.0.1:8080/callback");
        req.getOnboardingGuide().getWhitelistConfig().setServerOutboundIps(List.of("999.1.1.1", "203.0.113.1/33"));
        req.getOnboardingGuide().getWhitelistConfig().setPlatformCallbackIps(List.of("not-an-ip"));
        req.getOnboardingGuide().getWhitelistConfig().setOauthRedirectDomains(List.of("bad domain name"));

        CpxPlatformPreflightRespVO resp = evaluator.preflight(req);

        assertFalse(resp.getPassed());
        assertTrue(resp.getBlockingCount() >= 4);
        assertTrue(resp.getItems().stream().anyMatch(i -> "API_URL_SSRF".equals(i.getCode()) && "BLOCK".equals(i.getLevel())));
        assertTrue(resp.getItems().stream().anyMatch(i -> "CALLBACK_URL_SSRF".equals(i.getCode()) && "BLOCK".equals(i.getLevel())));
        assertTrue(resp.getItems().stream().anyMatch(i -> "WHITELIST_OUTBOUND_IP_INVALID".equals(i.getCode()) && Integer.valueOf(1).equals(i.getStepIndex())));
        assertTrue(resp.getItems().stream().anyMatch(i -> "WHITELIST_CALLBACK_IP_INVALID".equals(i.getCode()) && Integer.valueOf(1).equals(i.getStepIndex())));
        assertTrue(resp.getItems().stream().anyMatch(i -> "WHITELIST_DOMAIN_INVALID".equals(i.getCode()) && Integer.valueOf(1).equals(i.getStepIndex())));
    }

    @Test
    @DisplayName("preflight - 拦截更多私有网段与非 HTTP 协议")
    void preflight_blocksPrivateNetworksAndNonHttpSchemes() {
        assertFalse(evaluator.isSafePublicHttpUrl("http://localhost:48080/api"));
        assertFalse(evaluator.isSafePublicHttpUrl("https://10.0.0.8/openapi"));
        assertFalse(evaluator.isSafePublicHttpUrl("https://172.16.0.10/openapi"));
        assertFalse(evaluator.isSafePublicHttpUrl("https://192.168.1.5/openapi"));
        assertFalse(evaluator.isSafePublicHttpUrl("https://100.64.0.1/openapi"));
        assertFalse(evaluator.isSafePublicHttpUrl("file:///etc/passwd"));
        assertFalse(evaluator.isSafePublicHttpUrl("https://service.internal/cb"));
        assertTrue(evaluator.isSafePublicHttpUrl("https://openapi.dataoke.com/api"));
        assertTrue(evaluator.isSafePublicHttpUrl("https://cps.example.com/openapi/cpx/callback"));
    }

    @Test
    @DisplayName("preflight - 按阶段依次识别资格核验中、材料准备中、待配白名单与已就绪/已启用")
    void preflight_tracksStageProgressionAndReadinessPercent() {
        CpxPlatformPreflightReqVO req = buildReadyRequest("jd");
        req.getOnboardingGuide().getEligibilityItems().get(0).setStatus("PENDING");
        CpxPlatformPreflightRespVO stage1 = evaluator.preflight(req);
        assertFalse(stage1.getPassed());
        assertEquals("ELIGIBILITY_CHECK", stage1.getOnboardingStage());
        assertTrue(stage1.getReadinessPercent() < 100);

        req.getOnboardingGuide().getEligibilityItems().get(0).setStatus("SATISFIED");
        req.getOnboardingGuide().getMaterialItems().get(0).setStatus("NOT_READY");
        CpxPlatformPreflightRespVO stage2 = evaluator.preflight(req);
        assertFalse(stage2.getPassed());
        assertEquals("MATERIALS_PENDING", stage2.getOnboardingStage());

        req.getOnboardingGuide().getMaterialItems().get(0).setStatus("READY");
        req.getOnboardingGuide().getWhitelistConfig().setServerOutboundIps(List.of());
        req.getOnboardingGuide().getWhitelistConfig().setWhitelistConfirmed(false);
        CpxPlatformPreflightRespVO stage3 = evaluator.preflight(req);
        assertFalse(stage3.getPassed());
        assertEquals("WHITELIST_PENDING", stage3.getOnboardingStage());

        CpxPlatformPreflightReqVO readyReq = buildReadyRequest("jd");
        readyReq.setStatus(0);
        CpxPlatformPreflightRespVO stage4 = evaluator.preflight(readyReq);
        assertTrue(stage4.getPassed());
        assertEquals(100, stage4.getReadinessPercent());
        assertEquals("READY", stage4.getOnboardingStage());
        assertEquals(0, stage4.getBlockingCount());

        readyReq.setStatus(1);
        CpxPlatformPreflightRespVO stage5 = evaluator.preflight(readyReq);
        assertTrue(stage5.getPassed());
        assertEquals("ENABLED", stage5.getOnboardingStage());
    }

    @Test
    @DisplayName("toProfileResp - 兼容仅含旧字段的档案记录并计算摘要")
    void toProfileResp_handlesLegacyProfileWithoutGuideGracefully() {
        CpxPlatformProfileDO legacy = CpxPlatformProfileDO.builder()
                .id(7L)
                .platformCode("taobao")
                .platformName("淘宝联盟")
                .supportedMethods("CPS")
                .apiBaseUrl("https://openapi.dataoke.com")
                .callbackUrl("https://cps.example.com/openapi/cpx/callback/taobao")
                .status(0)
                .extraConfig("{\"note\":\"legacy\"}")
                .build();

        CpxPlatformProfileRespVO resp = evaluator.toProfileResp(legacy);

        assertEquals(7L, resp.getId());
        assertEquals("taobao", resp.getPlatformCode());
        assertNotNull(resp.getOnboardingGuide());
        assertTrue(resp.getEligibilityTotalCount() > 0);
        assertEquals(0, resp.getEligibilityDoneCount());
        assertFalse(resp.getPreflightPassed());
        assertFalse(resp.getMissingItems().isEmpty());
    }

    @Test
    @DisplayName("preflight - 主动拉取类聚合商不强求事件回调地址，但显式填非法 SSRF 回调仍拦截")
    void preflight_pullOnlyAggregatorSkipsCallbackBlockButStillBlocksSsrf() {
        CpxPlatformPreflightReqVO req = buildReadyRequest("taobao");
        req.setPlatformCode("dataoke");
        req.setPlatformName("大淘客");
        req.getOnboardingGuide().setVendorCode("dataoke");
        req.getOnboardingGuide().setVendorName("大淘客");
        req.getOnboardingGuide().setVendorType("aggregator");
        req.setCallbackUrl("");

        CpxPlatformPreflightRespVO resp = evaluator.preflight(req);
        assertTrue(resp.getPassed());
        assertTrue(resp.getItems().stream().anyMatch(i -> "CALLBACK_NOT_REQUIRED".equals(i.getCode()) && "PASS".equals(i.getLevel())));

        req.setCallbackUrl("http://127.0.0.1:48080/internal");
        CpxPlatformPreflightRespVO ssrfResp = evaluator.preflight(req);
        assertFalse(ssrfResp.getPassed());
        assertTrue(ssrfResp.getItems().stream().anyMatch(i -> "CALLBACK_URL_SSRF".equals(i.getCode()) && "BLOCK".equals(i.getLevel())));
    }

    @Test
    @DisplayName("preflight - 系统未预设出口 IP 时降级为运维待办告警而非硬阻断")
    void preflight_downgradesMissingOutboundIpToWarnWhenEnvNotConfigured() {
        CpxPlatformTemplateRegistry noIpRegistry = new CpxPlatformTemplateRegistry("", "https://cps.example.com");
        CpxPlatformOnboardingEvaluator noIpEvaluator = new CpxPlatformOnboardingEvaluator(objectMapper, noIpRegistry);

        CpxPlatformPreflightReqVO req = buildReadyRequest("taobao");
        req.setPlatformCode("zhetaoke");
        req.getOnboardingGuide().setVendorCode("zhetaoke");
        req.getOnboardingGuide().setVendorType("aggregator");
        req.setCallbackUrl("");
        req.getOnboardingGuide().getWhitelistConfig().setServerOutboundIps(List.of());
        req.getOnboardingGuide().getWhitelistConfig().setWhitelistConfirmed(false);

        CpxPlatformPreflightRespVO resp = noIpEvaluator.preflight(req);
        assertTrue(resp.getPassed());
        assertTrue(resp.getItems().stream().anyMatch(i -> "WHITELIST_OPS_IP_PENDING".equals(i.getCode()) && "WARN".equals(i.getLevel())));
    }

    @Test
    @DisplayName("preflight - 平台配置中心已配凭证与 PID 时自动同步材料就绪状态，无需手工二次勾选")
    void preflight_autoSyncsPlatformSideMaterialsFromRuntimeStatus() {
        CpsPlatformOnboardingLifecycleService lifecycleService = Mockito.mock(CpsPlatformOnboardingLifecycleService.class);
        when(lifecycleService.getVendorDescriptors(null)).thenReturn(List.of());
        when(lifecycleService.getPage(any())).thenReturn(new PageResult<>(List.of(
                CpsPlatformOnboardingPageRespVO.builder()
                        .platformCode("taobao")
                        .platformName("淘宝联盟")
                        .primaryVendorCode("dataoke")
                        .runtimeDefaultAdzoneId("mm_100_200_300")
                        .defaultRebateRate(new BigDecimal("80"))
                        .completionPercent(100)
                        .connectionStatus("SUCCESS")
                        .runtimeStatus(1)
                        .build()
        ), 1L));
        CpsPlatformOnboardingDetailRespVO detailResp = new CpsPlatformOnboardingDetailRespVO();
        detailResp.setPlatformCode("taobao");
        detailResp.setPayload(CpsPlatformOnboardingPayloadRespVO.builder()
                .vendors(List.of(CpsOnboardingVendorRespVO.builder()
                        .vendorCode("dataoke")
                        .appKeyConfigured(true)
                        .configuredFields(List.of("appKey", "appSecret"))
                        .status(1)
                        .build()))
                .runtimeDefaultAdzoneId("mm_100_200_300")
                .build());
        when(lifecycleService.getDetail("taobao")).thenReturn(detailResp);

        CpxVendorRuntimeStatusReader reader = new CpxVendorRuntimeStatusReader(lifecycleService);
        CpxPlatformOnboardingEvaluator connectedEvaluator =
                new CpxPlatformOnboardingEvaluator(objectMapper, templateRegistry, reader);

        CpxVendorGuideRespVO dataokeGuide = templateRegistry.findVendorGuide("dataoke", List.of(), reader).orElseThrow();
        CpxPlatformOnboardingGuideVO guide = CpxPlatformOnboardingGuideVO.builder()
                .schemaVersion(CpxPlatformOnboardingGuideVO.CURRENT_SCHEMA_VERSION)
                .templateCode("dataoke")
                .vendorCode("dataoke")
                .vendorName("大淘客")
                .vendorType("aggregator")
                .targetPlatformCodes(List.of("taobao"))
                .eligibilityItems(dataokeGuide.getEligibilityItems().stream()
                        .peek(i -> i.setStatus("SATISFIED"))
                        .toList())
                // 仅手工勾选外部获取材料，平台侧凭证与推广位保持 NOT_READY，验证后端自动联动
                .materialItems(dataokeGuide.getMaterialItems().stream()
                        .peek(m -> {
                            if (!CpxPlatformTemplateRegistry.SCOPE_PLATFORM_ONBOARDING.equals(m.getConfigScope())) {
                                m.setStatus("READY");
                            }
                        })
                        .toList())
                .whitelistConfig(CpxPlatformOnboardingGuideVO.WhitelistConfig.builder()
                        .serverOutboundIps(List.of("203.0.113.10"))
                        .whitelistConfirmed(true)
                        .build())
                .build();

        CpxPlatformPreflightReqVO req = new CpxPlatformPreflightReqVO();
        req.setPlatformCode("dataoke");
        req.setPlatformName("大淘客");
        req.setSupportedMethods("CPS,CPA");
        req.setApiBaseUrl("https://openapi.dataoke.com");
        req.setCallbackUrl("");
        req.setStatus(0);
        req.setOnboardingGuide(guide);

        CpxPlatformPreflightRespVO resp = connectedEvaluator.preflight(req);
        assertTrue(resp.getPassed());
        assertEquals(resp.getMaterialTotalCount(), resp.getMaterialDoneCount());
        assertEquals(0, resp.getPlatformSidePendingCount());
    }

    @Test
    @DisplayName("vendorGuides - 单次请求复用平台运行快照，避免按供应商与平台重复查库并兼容 PASSED 状态")
    void listVendorGuides_reusesRuntimeSnapshotAcrossVendorsAndRecognizesPassedStatus() {
        CpsPlatformOnboardingLifecycleService lifecycleService = Mockito.mock(CpsPlatformOnboardingLifecycleService.class);
        when(lifecycleService.getVendorDescriptors(null)).thenReturn(List.of());
        when(lifecycleService.getPage(any())).thenReturn(new PageResult<>(List.of(
                CpsPlatformOnboardingPageRespVO.builder()
                        .platformCode("taobao")
                        .platformName("淘宝联盟")
                        .primaryVendorCode("zhetaoke")
                        .runtimeDefaultAdzoneId("mm_1_2_3")
                        .defaultRebateRate(new BigDecimal("80"))
                        .completionPercent(100)
                        .connectionStatus("PASSED")
                        .runtimeStatus(1)
                        .build()
        ), 1L));
        CpsPlatformOnboardingDetailRespVO detailResp = new CpsPlatformOnboardingDetailRespVO();
        detailResp.setPlatformCode("taobao");
        detailResp.setPayload(CpsPlatformOnboardingPayloadRespVO.builder()
                .vendors(List.of(CpsOnboardingVendorRespVO.builder()
                        .vendorCode("zhetaoke")
                        .appKeyConfigured(true)
                        .configuredFields(List.of("appKey", "sid"))
                        .status(1)
                        .build()))
                .runtimeDefaultAdzoneId("mm_1_2_3")
                .build());
        when(lifecycleService.getDetail("taobao")).thenReturn(detailResp);

        CpxVendorRuntimeStatusReader reader = new CpxVendorRuntimeStatusReader(lifecycleService);
        List<CpxVendorGuideRespVO> guides = templateRegistry.listVendorGuides(
                reader.listVendorDescriptors(), reader, List.of());

        assertFalse(guides.isEmpty());
        verify(lifecycleService, times(1)).getPage(any());
        verify(lifecycleService, times(1)).getDetail("taobao");

        CpxVendorGuideRespVO ztk = guides.stream()
                .filter(g -> "zhetaoke".equals(g.getVendorCode()))
                .findFirst()
                .orElseThrow();
        CpxVendorGuideRespVO.SupportedPlatform tb = ztk.getSupportedPlatforms().stream()
                .filter(p -> "taobao".equals(p.getPlatformCode()))
                .findFirst()
                .orElseThrow();
        assertEquals("CONNECTED", tb.getRuntimeStatus().getConnectionStatus());
    }

    @Test
    @DisplayName("vendorGuides + toProfileRespList - 命中批量快照时零次调用单平台 getPage/getDetail")
    void loadSnapshot_usesBatchLifecycleSnapshotWithoutPerPlatformQueries() {
        CpsPlatformOnboardingLifecycleService lifecycleService = Mockito.mock(CpsPlatformOnboardingLifecycleService.class);
        when(lifecycleService.getVendorDescriptors(null)).thenReturn(List.of());
        CpsPlatformOnboardingPageRespVO taobaoPage = CpsPlatformOnboardingPageRespVO.builder()
                .platformCode("taobao")
                .platformName("淘宝联盟")
                .primaryVendorCode("dataoke")
                .runtimeDefaultAdzoneId("mm_10_20_30")
                .defaultRebateRate(new BigDecimal("75"))
                .completionPercent(100)
                .connectionStatus("PASSED")
                .runtimeStatus(1)
                .build();
        CpsPlatformOnboardingDetailRespVO taobaoDetail = new CpsPlatformOnboardingDetailRespVO();
        taobaoDetail.setPlatformCode("taobao");
        taobaoDetail.setPayload(CpsPlatformOnboardingPayloadRespVO.builder()
                .vendors(List.of(CpsOnboardingVendorRespVO.builder()
                        .vendorCode("dataoke")
                        .appKeyConfigured(true)
                        .appSecretConfigured(true)
                        .status(1)
                        .build()))
                .runtimeDefaultAdzoneId("mm_10_20_30")
                .build());
        when(lifecycleService.loadRuntimeSnapshot(any())).thenReturn(
                new CpsPlatformOnboardingLifecycleService.OnboardingRuntimeSnapshot(
                        Map.of("taobao", taobaoPage),
                        Map.of("taobao", taobaoDetail)));

        CpxVendorRuntimeStatusReader reader = new CpxVendorRuntimeStatusReader(lifecycleService);
        CpxPlatformOnboardingEvaluator connectedEvaluator =
                new CpxPlatformOnboardingEvaluator(objectMapper, templateRegistry, reader);

        CpxPlatformProfileDO profile1 = CpxPlatformProfileDO.builder()
                .id(1L).platformCode("dataoke").platformName("大淘客").supportedMethods("CPS")
                .apiBaseUrl("https://openapi.dataoke.com").status(0).build();
        CpxPlatformProfileDO profile2 = CpxPlatformProfileDO.builder()
                .id(2L).platformCode("zhetaoke").platformName("折淘客").supportedMethods("CPS")
                .apiBaseUrl("https://api.zhetaoke.com:10001").status(0).build();

        CpxVendorRuntimeStatusReader.RuntimeSnapshot snapshot = reader.loadSnapshot();
        List<CpxPlatformProfileRespVO> profileResps =
                connectedEvaluator.toProfileRespList(List.of(profile1, profile2), snapshot);
        List<CpxVendorGuideRespVO> guides = templateRegistry.listVendorGuides(
                snapshot.descriptors(), reader, snapshot, profileResps);

        assertEquals(2, profileResps.size());
        assertFalse(guides.isEmpty());
        verify(lifecycleService, times(1)).loadRuntimeSnapshot(any());
        verify(lifecycleService, times(0)).getPage(any());
        verify(lifecycleService, times(0)).getDetail(any());
    }

    private CpxPlatformPreflightReqVO buildReadyRequest(String templateCode) {
        CpxPlatformTemplateRespVO template = templateRegistry.findTemplate(templateCode)
                .orElseThrow();
        List<CpxPlatformOnboardingGuideVO.EligibilityItem> eligibilityItems = template.getEligibilityItems().stream()
                .map(item -> CpxPlatformOnboardingGuideVO.EligibilityItem.builder()
                        .key(item.getKey())
                        .title(item.getTitle())
                        .category(item.getCategory())
                        .configScope(item.getConfigScope())
                        .platformCode(item.getPlatformCode())
                        .description(item.getDescription())
                        .officialGuideUrl(item.getOfficialGuideUrl())
                        .required(item.getRequired())
                        .status("SATISFIED")
                        .build())
                .toList();
        List<CpxPlatformOnboardingGuideVO.MaterialItem> materialItems = template.getMaterialItems().stream()
                .map(item -> CpxPlatformOnboardingGuideVO.MaterialItem.builder()
                        .key(item.getKey())
                        .title(item.getTitle())
                        .configScope(item.getConfigScope())
                        .platformCode(item.getPlatformCode())
                        .description(item.getDescription())
                        .obtainPath(item.getObtainPath())
                        .required(item.getRequired())
                        .sensitive(item.getSensitive())
                        .status("VERIFIED")
                        .build())
                .toList();

        CpxPlatformOnboardingGuideVO guide = CpxPlatformOnboardingGuideVO.builder()
                .schemaVersion(CpxPlatformOnboardingGuideVO.CURRENT_SCHEMA_VERSION)
                .templateCode(template.getTemplateCode())
                .vendorCode("official")
                .vendorName("官方直连 API")
                .vendorType("official")
                .targetPlatformCodes(List.of(template.getPlatformCode()))
                .eligibilityItems(eligibilityItems)
                .materialItems(materialItems)
                .whitelistConfig(CpxPlatformOnboardingGuideVO.WhitelistConfig.builder()
                        .serverOutboundIps(List.of("203.0.113.10", "198.51.100.0/24"))
                        .platformCallbackIps(List.of("198.51.100.25"))
                        .oauthRedirectDomains(List.of("cps.example.com"))
                        .safeDomains(List.of("*.example.com"))
                        .callbackSignAlgorithm("HMAC_SHA256")
                        .callbackSignHeader("X-Signature")
                        .whitelistConfirmed(true)
                        .build())
                .build();

        CpxPlatformPreflightReqVO req = new CpxPlatformPreflightReqVO();
        req.setPlatformCode(template.getPlatformCode());
        req.setPlatformName(template.getPlatformName());
        req.setSupportedMethods(template.getRecommendedMethods());
        req.setApiBaseUrl(template.getDefaultApiBaseUrl());
        req.setCallbackUrl("https://cps.example.com" + template.getRecommendedCallbackPath());
        req.setImportTemplate(template.getDefaultImportTemplate());
        req.setHealthStatus("healthy");
        req.setStatus(0);
        req.setOnboardingGuide(guide);
        return req;
    }
}
