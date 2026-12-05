package com.qiji.cps.module.cps.service.cpx;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformOnboardingGuideVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformPreflightReqVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformPreflightRespVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformProfileRespVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformTemplateRespVO;
import com.qiji.cps.module.cps.dal.dataobject.cpx.CpxPlatformProfileDO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    @DisplayName("mergeExtraConfig - 合并向导配置时保留历史自定义 JSON 键并写入 schemaVersion")
    @SuppressWarnings("unchecked")
    void mergeExtraConfig_preservesLegacyKeysAndEmbedsOnboardingGuide() throws Exception {
        CpxPlatformOnboardingGuideVO guide = CpxPlatformOnboardingGuideVO.builder()
                .templateCode("taobao")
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

        CpxPlatformOnboardingGuideVO extracted = evaluator.parseGuide(merged, "taobao");
        assertEquals(CpxPlatformOnboardingGuideVO.CURRENT_SCHEMA_VERSION, extracted.getSchemaVersion());
        assertEquals("taobao", extracted.getTemplateCode());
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
        assertTrue(resp.getItems().stream().anyMatch(i -> "WHITELIST_OUTBOUND_IP_INVALID".equals(i.getCode()) && Integer.valueOf(3).equals(i.getStepIndex())));
        assertTrue(resp.getItems().stream().anyMatch(i -> "WHITELIST_CALLBACK_IP_INVALID".equals(i.getCode()) && Integer.valueOf(3).equals(i.getStepIndex())));
        assertTrue(resp.getItems().stream().anyMatch(i -> "WHITELIST_DOMAIN_INVALID".equals(i.getCode()) && Integer.valueOf(3).equals(i.getStepIndex())));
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
        // 1. 资格未满足
        CpxPlatformPreflightReqVO req = buildReadyRequest("jd");
        req.getOnboardingGuide().getEligibilityItems().get(0).setStatus("PENDING");
        CpxPlatformPreflightRespVO stage1 = evaluator.preflight(req);
        assertFalse(stage1.getPassed());
        assertEquals("ELIGIBILITY_CHECK", stage1.getOnboardingStage());
        assertTrue(stage1.getReadinessPercent() < 100);

        // 2. 资格满足，但材料未备齐
        req.getOnboardingGuide().getEligibilityItems().get(0).setStatus("SATISFIED");
        req.getOnboardingGuide().getMaterialItems().get(0).setStatus("NOT_READY");
        CpxPlatformPreflightRespVO stage2 = evaluator.preflight(req);
        assertFalse(stage2.getPassed());
        assertEquals("MATERIALS_PENDING", stage2.getOnboardingStage());

        // 3. 资格与材料齐全，白名单未确认且无出口 IP
        req.getOnboardingGuide().getMaterialItems().get(0).setStatus("READY");
        req.getOnboardingGuide().getWhitelistConfig().setServerOutboundIps(List.of());
        req.getOnboardingGuide().getWhitelistConfig().setWhitelistConfirmed(false);
        CpxPlatformPreflightRespVO stage3 = evaluator.preflight(req);
        assertFalse(stage3.getPassed());
        assertEquals("WHITELIST_PENDING", stage3.getOnboardingStage());

        // 4. 全部就绪（未启用）
        CpxPlatformPreflightReqVO readyReq = buildReadyRequest("jd");
        readyReq.setStatus(0);
        CpxPlatformPreflightRespVO stage4 = evaluator.preflight(readyReq);
        assertTrue(stage4.getPassed());
        assertEquals(100, stage4.getReadinessPercent());
        assertEquals("READY", stage4.getOnboardingStage());
        assertEquals(0, stage4.getBlockingCount());

        // 5. 全部就绪且已启用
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

    private CpxPlatformPreflightReqVO buildReadyRequest(String templateCode) {
        CpxPlatformTemplateRespVO template = templateRegistry.findTemplate(templateCode)
                .orElseThrow();
        List<CpxPlatformOnboardingGuideVO.EligibilityItem> eligibilityItems = template.getEligibilityItems().stream()
                .map(item -> CpxPlatformOnboardingGuideVO.EligibilityItem.builder()
                        .key(item.getKey())
                        .title(item.getTitle())
                        .category(item.getCategory())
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
