package com.qiji.cps.module.cps.service.onboarding;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qiji.cps.module.cps.client.CpsApiVendorClient;
import com.qiji.cps.module.cps.client.CpsPlatformClientFactory;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import com.qiji.cps.module.cps.controller.admin.onboarding.vo.CpsPlatformOnboardingCheckRespVO;
import com.qiji.cps.module.cps.enums.onboarding.CpsPlatformOnboardingStatusEnum;
import com.qiji.cps.module.cps.service.onboarding.model.CpsOnboardingVendor;
import com.qiji.cps.module.cps.service.onboarding.model.CpsPlatformOnboardingPayload;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class CpsPlatformOnboardingConnectionTester {

    private final CpsPlatformOnboardingDraftService draftService;
    private final CpsPlatformOnboardingValidator validator;
    private final CpsPlatformClientFactory clientFactory;
    private final ObjectMapper objectMapper;
    private final CpsPlatformOnboardingFingerprint fingerprint;

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public CpsPlatformOnboardingCheckRespVO test(String platformCode, Long draftVersion) {
        CpsPlatformOnboardingDraftService.DraftSnapshot snapshot =
                draftService.getRequiredSnapshot(platformCode, draftVersion);
        draftService.markValidating(snapshot.id(), draftVersion);

        CpsPlatformOnboardingValidator.ValidationResult validation;
        try {
            validation = validator.validateNormalized(snapshot.payload());
        } catch (RuntimeException exception) {
            return markUnexpectedFailure(snapshot.id(), draftVersion);
        }
        if (!validation.response().isSuccess()) {
            draftService.markChecked(snapshot.id(), draftVersion,
                    CpsPlatformOnboardingStatusEnum.FAILED.getCode(),
                    null, summarize(validation.response()), null);
            return validation.response();
        }

        CpsPlatformOnboardingPayload payload = validation.normalizedPayload();
        String validatedFingerprint;
        try {
            validatedFingerprint = fingerprint.calculate(payload);
        } catch (RuntimeException exception) {
            return markUnexpectedFailure(snapshot.id(), draftVersion);
        }
        String normalizedPlatform = normalize(payload.getPlatform().getPlatformCode());
        String normalizedPrimaryVendor = normalize(payload.getPrimaryVendorCode());
        List<CpsPlatformOnboardingCheckRespVO.Item> items = new ArrayList<>();
        boolean anyPassed = false;
        for (CpsOnboardingVendor vendor : safeList(payload.getVendors())) {
            if (vendor == null || !Integer.valueOf(1).equals(vendor.getStatus())) {
                continue;
            }
            String vendorCode = normalize(vendor.getVendorCode());
            ConnectionCheck check = testVendor(vendor, vendorCode, normalizedPlatform);
            boolean passed = check.passed();
            anyPassed |= passed;
            items.add(CpsPlatformOnboardingCheckRespVO.Item.builder()
                    .code(passed ? "VENDOR_CONNECTION_OK" : "VENDOR_CONNECTION_FAILED")
                    .fieldPath("vendors." + vendorCode)
                    .section(describeVendor(vendor, vendorCode, normalizedPrimaryVendor))
                    .message(check.message())
                    .build());
        }

        CpsPlatformOnboardingCheckRespVO response =
                CpsPlatformOnboardingCheckRespVO.of(anyPassed, items);
        if (anyPassed) {
            draftService.markChecked(snapshot.id(), draftVersion,
                    CpsPlatformOnboardingStatusEnum.READY.getCode(),
                    validatedFingerprint, summarize(response), LocalDateTime.now());
        } else {
            draftService.markChecked(snapshot.id(), draftVersion,
                    CpsPlatformOnboardingStatusEnum.FAILED.getCode(),
                    null, summarize(response), null);
        }
        return response;
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public CpsPlatformOnboardingCheckRespVO testVendor(
            String platformCode, Long draftVersion, String requestedVendorCode) {
        CpsPlatformOnboardingDraftService.DraftSnapshot snapshot =
                draftService.getRequiredSnapshot(platformCode, draftVersion);
        CpsPlatformOnboardingPayload payload = snapshot.payload();
        String normalizedPlatform = payload == null || payload.getPlatform() == null
                ? normalize(platformCode) : normalize(payload.getPlatform().getPlatformCode());
        String vendorCode = normalize(requestedVendorCode);
        String primaryVendorCode = payload == null
                ? null : normalize(payload.getPrimaryVendorCode());
        CpsOnboardingVendor vendor = safeList(payload == null ? null : payload.getVendors()).stream()
                .filter(item -> item != null && Integer.valueOf(1).equals(item.getStatus()))
                .filter(item -> vendorCode != null && vendorCode.equals(normalize(item.getVendorCode())))
                .findFirst()
                .orElse(null);
        if (vendor == null) {
            return CpsPlatformOnboardingCheckRespVO.failed(
                    CpsPlatformOnboardingCheckRespVO.Item.builder()
                            .code("VENDOR_NOT_ENABLED")
                            .fieldPath("vendors." + vendorCode)
                            .section(vendorCode)
                            .message("供应商不存在或未启用")
                            .build());
        }
        ConnectionCheck check = testVendor(vendor, vendorCode, normalizedPlatform);
        boolean passed = check.passed();
        return CpsPlatformOnboardingCheckRespVO.of(passed, List.of(
                CpsPlatformOnboardingCheckRespVO.Item.builder()
                        .code(passed ? "VENDOR_CONNECTION_OK" : "VENDOR_CONNECTION_FAILED")
                        .fieldPath("vendors." + vendorCode)
                        .section(describeVendor(vendor, vendorCode, primaryVendorCode))
                        .message(check.message())
                        .build()));
    }

    private String connectionMessage(boolean passed, String vendorCode, String platformCode) {
        if (passed) {
            return "供应商连接检测通过";
        }
        if ("haodanku".equals(vendorCode) && "vip".equals(platformCode)) {
            return "好单库唯品会超级搜索接口检测失败：请确认 APIKEY 有效并检查网络配置";
        }
        return "供应商连接检测失败，请检查凭证和网络配置";
    }

    private String describeVendor(CpsOnboardingVendor vendor, String vendorCode,
                                  String primaryVendorCode) {
        String vendorName = StringUtils.hasText(vendor.getVendorName())
                ? vendor.getVendorName().trim() : vendorCode;
        String role = vendorCode != null && vendorCode.equals(primaryVendorCode)
                ? "主供应商" : "备用供应商";
        return vendorName + "（" + role + "，" + vendorCode + "）";
    }

    private CpsPlatformOnboardingCheckRespVO markUnexpectedFailure(Long draftId,
                                                                    Long draftVersion) {
        CpsPlatformOnboardingCheckRespVO response = CpsPlatformOnboardingCheckRespVO.failed(
                CpsPlatformOnboardingCheckRespVO.Item.builder()
                        .code("ONBOARDING_TEST_FAILED")
                        .fieldPath("platform")
                        .section("platform")
                        .message("平台连接检测异常，请稍后重试")
                        .build());
        draftService.markChecked(draftId, draftVersion,
                CpsPlatformOnboardingStatusEnum.FAILED.getCode(),
                null, summarize(response), null);
        return response;
    }

    private record ConnectionCheck(boolean passed, String message) { }

    private ConnectionCheck testVendor(CpsOnboardingVendor vendor, String vendorCode,
                               String platformCode) {
        try {
            CpsApiVendorClient client = clientFactory.getVendorClient(vendorCode, platformCode);
            if (client == null) {
                return new ConnectionCheck(false, connectionMessage(false, vendorCode, platformCode));
            }
            boolean passed = client.testConnection(toVendorConfig(vendor, platformCode));
            return new ConnectionCheck(passed, connectionMessage(passed, vendorCode, platformCode));
        } catch (CpsVendorException failure) {
            // Map only recognized codes to fixed text; upstream messages can contain submitted secrets.
            if ("official".equals(vendorCode) && "taobao".equals(platformCode)) {
                String message = switch (failure.getUpstreamCode() == null ? "" : failure.getUpstreamCode()) {
                    case "4" -> "淘宝官方推广位无效或不属于当前 AppKey，请填写该应用所属账号的 PID/adzoneId";
                    case "TOP_IP_WHITELIST_LIMIT" -> "淘宝官方接口被 IP 白名单拦截，请在淘宝联盟开放平台应用管理中将当前服务器出口 IP 加入白名单";
                    case "11" -> "淘宝官方应用缺少搜索接口权限，请在淘宝联盟开放平台申请对应权限";
                    default -> connectionMessage(false, vendorCode, platformCode);
                };
                return new ConnectionCheck(false, message);
            }
            if ("haodanku".equals(vendorCode)) {
                String message = switch (failure.getUpstreamCode() == null ? "" : failure.getUpstreamCode()) {
                    case "HDK_APIKEY_INVALID" -> "好单库 APIKEY 无效或已失效，请在好单库开放平台核对 APIKEY";
                    case "HDK_PLATFORM_UNAUTHORIZED" -> "好单库尚未开通该平台官方授权，请前往好单库后台完成账号授权";
                    case "HDK_UPSTREAM_INTERCEPTED" -> "好单库上游平台接口当前触发风控拦截，请稍后重试或改用官方授权/备用供应商";
                    default -> connectionMessage(false, vendorCode, platformCode);
                };
                return new ConnectionCheck(false, message);
            }
            if ("dingdanxia".equals(vendorCode)) {
                String message = switch (failure.getUpstreamCode() == null ? "" : failure.getUpstreamCode()) {
                    case "DDX_APIKEY_INVALID" -> "订单侠 APIKEY 未配置或无效，请在订单侠开放平台核对 APIKEY";
                    case "DDX_SIGNATURE_INVALID" -> "订单侠 signature 签名校验失败，请核对签名 Token（AppSecret）配置";
                    case "DDX_PLAN_EXPIRED" -> "订单侠服务套餐已到期，请前往订单侠后台续费";
                    case "DDX_QUOTA_EXCEEDED" -> "订单侠接口调用额度或点卡已用完，请前往订单侠后台充值或升级套餐";
                    case "DDX_NO_PERMISSION" -> "订单侠当前套餐无权调用该接口，请检查套餐权限";
                    case "DDX_IP_NOT_WHITELISTED" -> "当前服务器 IP 未加入订单侠白名单，请在订单侠后台添加 IP 白名单";
                    case "DDX_AUTH_EXPIRED" -> "订单侠对应联盟账号授权已过期，请在订单侠后台重新授权";
                    case "DDX_PID_INVALID" -> "订单侠推广位 PID 配置异常，请检查淘宝/联盟推广位配置";
                    case "DDX_ACCOUNT_RESTRICTED" -> "订单侠账号状态异常，请求被拒绝，请联系订单侠平台处理";
                    default -> connectionMessage(false, vendorCode, platformCode);
                };
                return new ConnectionCheck(false, message);
            }
            if ("zhetaoke".equals(vendorCode)) {
                String message = switch (failure.getUpstreamCode() == null ? "" : failure.getUpstreamCode()) {
                    case "ZTK_APPKEY_INVALID" -> "折淘客 appkey 未配置或无效，请在折淘客开放平台核对 appkey";
                    case "ZTK_AUTH_EXPIRED" -> "折淘客对应联盟账号授权 SID 无效或已过期，请在折淘客后台重新授权";
                    case "ZTK_PID_OR_UNION_INVALID" -> "折淘客推广位 PID 或京东 unionId 配置异常，请检查授权绑定";
                    case "ZTK_RATE_LIMITED" -> "折淘客接口调用频率超限，请稍后重试并避免高并发";
                    case "ZTK_QUOTA_EXCEEDED" -> "折淘客账号额度或服务套餐不足，请前往折淘客后台核查";
                    case "ZTK_NO_PERMISSION" -> "折淘客当前账号无权调用该接口，请检查对应平台授权状态";
                    case "ZTK_UPSTREAM_REJECTED" -> "折淘客上游接口拒绝请求，请检查 appkey、SID 与附加参数配置";
                    default -> connectionMessage(false, vendorCode, platformCode);
                };
                return new ConnectionCheck(false, message);
            }
            return new ConnectionCheck(false, connectionMessage(false, vendorCode, platformCode));
        } catch (Exception ignored) {
            // Raw vendor exception messages may contain submitted credentials.
            return new ConnectionCheck(false, connectionMessage(false, vendorCode, platformCode));
        }
    }

    private CpsVendorConfig toVendorConfig(CpsOnboardingVendor vendor, String platformCode) {
        CpsVendorConfig config = CpsPlatformOnboardingValidator.toVendorConfig(vendor, platformCode);
        config.setExtraConfig(parseExtraConfig(vendor.getExtraConfig()));
        return config;
    }

    private Map<String, String> parseExtraConfig(String extraConfig) {
        if (!StringUtils.hasText(extraConfig)) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(extraConfig, new TypeReference<Map<String, String>>() { });
        } catch (Exception ignored) {
            return Map.of();
        }
    }

    private String summarize(CpsPlatformOnboardingCheckRespVO response) {
        return response.getItems().stream()
                .map(item -> item.getCode() + ":" + item.getMessage())
                .reduce((left, right) -> left + ";" + right)
                .orElse(response.isSuccess() ? "READY" : "FAILED");
    }

    private static String normalize(String value) {
        return StringUtils.hasText(value) ? value.trim().toLowerCase(Locale.ROOT) : null;
    }

    private static <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }

}
