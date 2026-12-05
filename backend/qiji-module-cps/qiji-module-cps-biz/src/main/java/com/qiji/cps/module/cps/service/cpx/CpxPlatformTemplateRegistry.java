package com.qiji.cps.module.cps.service.cpx;

import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformOnboardingGuideVO;
import com.qiji.cps.module.cps.controller.admin.cpx.vo.CpxPlatformTemplateRespVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * 平台对接中心内置接入预设模板注册表
 */
@Component
public class CpxPlatformTemplateRegistry {

    private final List<String> systemOutboundIps;
    private final String systemCallbackBaseUrl;
    private final Map<String, CpxPlatformTemplateRespVO> templates;

    @Autowired
    public CpxPlatformTemplateRegistry(
            @Value("${qiji.cps.cpx.outbound-ips:}") String outboundIpsConfig,
            @Value("${qiji.cps.cpx.callback-base-url:https://your-domain.example.com}") String callbackBaseUrl) {
        this.systemOutboundIps = parseCommaList(outboundIpsConfig);
        this.systemCallbackBaseUrl = StringUtils.hasText(callbackBaseUrl)
                ? callbackBaseUrl.trim().replaceAll("/+$", "")
                : "https://your-domain.example.com";
        this.templates = buildTemplates();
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

    public List<String> getSystemOutboundIps() {
        return new ArrayList<>(systemOutboundIps);
    }

    public String getSystemCallbackBaseUrl() {
        return systemCallbackBaseUrl;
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
                        eligibility("entity_license", "企业主体与结算账户认证", "主体资质",
                                "已完成企业营业执照认证、支付宝/对公结算账号绑定及税务信息核验。",
                                "https://pub.alimama.com/", true),
                        eligibility("media_icp", "媒体位与 ICP 备案资质", "媒体资质",
                                "已备齐已备案域名、小程序或已上架 App 媒体信息，满足渠道备案审核要求。",
                                "https://pub.alimama.com/", true),
                        eligibility("high_commission_perm", "高佣转链与订单同步权限", "API 权限",
                                "已开通物料搜索、高效转链及订单明细查询接口权限（官方或聚合供应商）。",
                                "https://open.taobao.com/", true),
                        eligibility("channel_relation_perm", "渠道管理 / 会员运营权限（可选）", "归因权限",
                                "若需按 relationId / specialId 精准归因至会员，需提前完成渠道管理权限申请。",
                                "https://pub.alimama.com/", false)
                ))
                .materialItems(List.of(
                        material("app_key_secret", "AppKey / AppSecret 或聚合 API Key",
                                "用于接口鉴权与签名，实际密钥请在「平台配置中心」加密保存，此处仅核对是否备齐。",
                                "开放平台应用详情 / 聚合商控制台 -> 应用管理", true, true),
                        material("pid_adzone", "默认推广位 PID / AdzoneId 清单",
                                "至少准备 1 个默认通用推广位（mm_xxx_xxx_xxx），如启用会员归因需附渠道专属位。",
                                "淘宝联盟后台 -> 推广管理 -> 推广位管理", true, false),
                        material("order_import_tpl", "对账与异常订单导入模板",
                                "确认订单号、商品 ID、推广位、实付金额、佣金与结算状态字段映射规则。",
                                "运营对账规范 / 平台报表导出样例", false, false)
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
                        eligibility("jd_entity", "企业/个体实名与收款账户核验", "主体资质",
                                "已完成京东联盟账号实名认证、银行收款账户及开票资质确认。",
                                "https://union.jd.com/", true),
                        eligibility("jd_media", "网站/App/小程序媒体备案通过", "媒体资质",
                                "推广载体已通过京东联盟媒体审核，ICP 备案或应用商店信息一致。",
                                "https://union.jd.com/", true),
                        eligibility("jd_api_perm", "联盟 API 授权与高频查询权限", "API 权限",
                                "已获取商品查询、推广转链与订单行查询接口授权。",
                                "https://union.jd.com/openplatform/api", true)
                ))
                .materialItems(List.of(
                        material("jd_union_id", "联盟 ID（UnionId）与站点 SiteId",
                                "用于生成推广链接和绑定订单归因主体。",
                                "京东联盟 -> 账号管理 / 推广管理 -> 媒体管理", true, false),
                        material("jd_app_credentials", "AppKey / AppSecret / 授权 Key",
                                "实际密钥统一在「平台配置中心」录入加密，此处仅核对是否获取完成。",
                                "京东联盟开放平台 -> 我的应用", true, true),
                        material("jd_position_id", "默认推广位 PositionId",
                                "至少准备 1 个默认推广位，支持按渠道拆分子位。",
                                "京东联盟 -> 推广管理 -> 推广位管理", true, false)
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
                        eligibility("pdd_account", "多多客企业主体认证", "主体资质",
                                "已完成多多进宝主体认证与打款账户配置。",
                                "https://jinbao.pinduoduo.com/", true),
                        eligibility("pdd_open_app", "开放平台应用创建与类目审核", "API 权限",
                                "已在拼多多开放平台创建多多客应用并通过权限审批。",
                                "https://open.pinduoduo.com/", true),
                        eligibility("pdd_pid_filing", "推广位 PID 备案状态确认", "归因权限",
                                "确认已了解并可调用或完成多多进宝推广位授权备案流程。",
                                "https://jinbao.pinduoduo.com/", true)
                ))
                .materialItems(List.of(
                        material("pdd_client_secret", "ClientId / ClientSecret",
                                "开放平台应用调用凭证，仅核对备齐情况，密钥在「平台配置中心」维护。",
                                "拼多多开放平台 -> 控制台 -> 应用管理", true, true),
                        material("pdd_pid", "已备案默认 PID",
                                "格式一般为 xxx_xxx，用于推广转链及归因兜底。",
                                "多多进宝 -> 推广管理 -> 推广位管理", true, false),
                        material("pdd_custom_param", "自定义参数（custom_parameters）归因约定",
                                "确认 uid/sid 透传字段格式，便于订单同步自动匹配会员。",
                                "开放平台文档 -> 多多进宝转链接口", false, false)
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
                        eligibility("dy_entity", "企业营业执照与抖客/服务商入驻", "主体资质",
                                "已完成企业主体入驻、对公结算账户与保证金/协议签署。",
                                "https://op.jinritemai.com/", true),
                        eligibility("dy_app_review", "抖店开放平台应用与接口包审核", "API 权限",
                                "已申请并获批精选联盟商品、转链及订单查询权限包。",
                                "https://op.jinritemai.com/", true),
                        eligibility("dy_domain_icp", "回调域名 HTTPS 与备案核验", "安全合规",
                                "消息推送与授权回调域名已具备有效 TLS 证书与 ICP 备案。",
                                "https://op.jinritemai.com/", true)
                ))
                .materialItems(List.of(
                        material("dy_app_key", "AppKey / AppSecret",
                                "应用鉴权凭证（敏感信息在平台配置中心加密托管）。",
                                "抖店开放平台 -> 控制台 -> 应用概览", true, true),
                        material("dy_pid", "抖客 PID / external_info 归因规范",
                                "用于识别站外推广位和会员透传参数。",
                                "精选联盟 / 抖客后台 -> 推广位管理", true, false),
                        material("dy_webhook_secret", "事件回调验签配置说明",
                                "确认推送加密方式及验签 Header。",
                                "抖店开放平台 -> 消息推送服务", false, true)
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
                        eligibility("mt_entity", "美团联盟企业主体与结算认证", "主体资质",
                                "已完成企业主体入驻与结算银行信息审核。",
                                "https://union.meituan.com/", true),
                        eligibility("mt_media", "推广渠道与媒体位审核", "媒体资质",
                                "已提交小程序/H5/社群媒体说明并通过平台审核。",
                                "https://union.meituan.com/", true),
                        eligibility("mt_api_perm", "分销转链与订单回调/拉取权限", "API 权限",
                                "已开通活动取链（支持 sid 透传）及订单查询接口。",
                                "https://union.meituan.com/", true)
                ))
                .materialItems(List.of(
                        material("mt_app_key", "AppKey / Secret 或聚合商渠道 Key",
                                "接口签名凭证，仅在此登记准备状态。",
                                "美团联盟 -> 开发配置 / 聚合商控制台", true, true),
                        material("mt_act_sid", "主推活动 ID 与 sid 命名规则",
                                "明确外卖/闪购/团购活动 ID 及会员 sid 编码规范。",
                                "美团联盟 -> 活动推广列表", true, false)
                ))
                .build());

        map.put("taobao_flash", CpxPlatformTemplateRespVO.builder()
                .templateCode("taobao_flash")
                .platformCode("taobao_flash")
                .platformName("淘宝闪购")
                .category("本地生活")
                .tagline("面向即时零售与餐饮外卖场景的活动取链、领券推广及订单结算")
                .recommendedMethods("CPS,CPA")
                .defaultApiBaseUrl("https://openapi.dataoke.com")
                .recommendedCallbackPath("/openapi/cpx/events/callback/taobao_flash")
                .defaultImportTemplate("CSV/Excel：order_id,activity_id,adzone_id,sid,pay_amount,commission_amount,status")
                .officialPortalName("淘宝联盟 / 淘宝闪购推广平台")
                .officialPortalUrl("https://pub.alimama.com/")
                .whitelistGuide("核对出口 IP 白名单及活动链接透传域名白名单，保障即时零售活动领券与归因链路稳定。")
                .defaultSignAlgorithm("HMAC_SHA256")
                .defaultSignHeader("X-Signature")
                .systemOutboundIps(systemOutboundIps)
                .systemCallbackBaseUrl(systemCallbackBaseUrl)
                .eligibilityItems(List.of(
                        eligibility("tf_entity", "推广主体与联盟账号认证", "主体资质",
                                "已具备可用的淘宝联盟或本地生活聚合渠道账号与结算认证。",
                                "https://pub.alimama.com/", true),
                        eligibility("tf_activity_perm", "淘宝闪购活动取链与订单查询权限", "API 权限",
                                "已开通本地生活/淘宝闪购官方活动取链及订单明细同步权限。",
                                "https://pub.alimama.com/", true)
                ))
                .materialItems(List.of(
                        material("tf_credentials", "联盟或聚合商调用凭证",
                                "核对 AppKey / Secret 是否就绪（敏感密钥在平台配置中心加密保存）。",
                                "开放平台或聚合商控制台", true, true),
                        material("tf_adzone", "闪购专用推广位 / 活动 ID 清单",
                                "准备默认推广位及高频活动 ID，便于活动中心一键同步。",
                                "淘宝联盟 -> 推广位与活动管理", true, false)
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
                        eligibility("custom_contract", "商务合作协议与结算账期确认", "主体资质",
                                "已完成合作协议签署、计费口径（去重窗口/有效转化定义）及结算周期确认。",
                                "", true),
                        eligibility("custom_sandbox", "测试账号与联调环境开通", "API 权限",
                                "已获取合作方测试 Offer / 联调回调触发入口及技术对接人联系渠道。",
                                "", true)
                ))
                .materialItems(List.of(
                        material("custom_api_doc", "接口文档与事件回传规范",
                                "明确点击/曝光/留资/激活/付费事件回调字段、幂等键与重试策略。",
                                "合作方技术对接文档", true, false),
                        material("custom_sign_key", "接口鉴权凭证与回调验签密钥",
                                "仅核对获取与交付渠道，真实密钥严禁明文留存于备注或日志。",
                                "合作方安全渠道发放", true, true),
                        material("custom_import_tpl", "离线对账导入模板样例",
                                "约定无实时回调时的 CSV/Excel 核对导入列定义。",
                                "合作方运营/财务提供", false, false)
                ))
                .build());

        return map;
    }

    private CpxPlatformOnboardingGuideVO.EligibilityItem eligibility(
            String key, String title, String category, String description, String officialGuideUrl, boolean required) {
        return CpxPlatformOnboardingGuideVO.EligibilityItem.builder()
                .key(key)
                .title(title)
                .category(category)
                .description(description)
                .officialGuideUrl(officialGuideUrl)
                .required(required)
                .status("PENDING")
                .custom(false)
                .build();
    }

    private CpxPlatformOnboardingGuideVO.MaterialItem material(
            String key, String title, String description, String obtainPath, boolean required, boolean sensitive) {
        return CpxPlatformOnboardingGuideVO.MaterialItem.builder()
                .key(key)
                .title(title)
                .description(description)
                .obtainPath(obtainPath)
                .required(required)
                .sensitive(sensitive)
                .status("NOT_READY")
                .custom(false)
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
                .eligibilityItems(src.getEligibilityItems().stream().map(e -> CpxPlatformOnboardingGuideVO.EligibilityItem.builder()
                        .key(e.getKey())
                        .title(e.getTitle())
                        .category(e.getCategory())
                        .description(e.getDescription())
                        .officialGuideUrl(e.getOfficialGuideUrl())
                        .required(e.getRequired())
                        .status(e.getStatus())
                        .remark(e.getRemark())
                        .custom(e.getCustom())
                        .build()).toList())
                .materialItems(src.getMaterialItems().stream().map(m -> CpxPlatformOnboardingGuideVO.MaterialItem.builder()
                        .key(m.getKey())
                        .title(m.getTitle())
                        .description(m.getDescription())
                        .obtainPath(m.getObtainPath())
                        .required(m.getRequired())
                        .sensitive(m.getSensitive())
                        .status(m.getStatus())
                        .referenceHint(m.getReferenceHint())
                        .remark(m.getRemark())
                        .custom(m.getCustom())
                        .build()).toList())
                .build();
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
}
