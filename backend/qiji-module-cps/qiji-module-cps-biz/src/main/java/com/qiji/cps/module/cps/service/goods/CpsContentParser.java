package com.qiji.cps.module.cps.service.goods;

import com.qiji.cps.module.cps.client.dto.CpsContentParseResult;
import org.springframework.util.StringUtils;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * CPS 商品链接/商品 ID 轻量解析器.
 *
 * <p>口令还原依赖平台/供应商能力，当前解析器负责稳定的 URL 和 ID 解析以及平台自动识别。</p>
 *
 * @author CPS System
 */
public final class CpsContentParser {

    private static final String COMMAND_UNSUPPORTED_MESSAGE = "暂不支持该渠道口令自动解析，请粘贴商品链接或商品ID";
    private static final Pattern URL_PATTERN = Pattern.compile("https?://[^\\s，。；；,]+");
    private static final Pattern JD_ITEM_PATH = Pattern.compile("/(\\d{5,})\\.html");
    private static final Pattern DOUYIN_PRODUCT_PATH = Pattern.compile("/(?:product|item)/(\\d{5,})");
    private static final Pattern PLAIN_ID = Pattern.compile("[A-Za-z0-9_-]{4,}");
    private static final String TAOBAO_ACCURATE_RETURN_PATH = "mos.m.taobao.com/union/accurate-return";
    private static final String TAOBAO_QUAN_DETAIL_PATH = "uland.taobao.com/quan/detail";

    private CpsContentParser() {
    }

    /**
     * 根据原始内容（链接、口令或文案）自动识别所属电商平台
     *
     * @param originalContent 原始内容
     * @return 平台编码，如 taobao, jd, pdd, meituan, vip, douyin, eleme, didi；若无法识别则返回 null
     */
    public static String detectPlatform(String originalContent) {
        if (!StringUtils.hasText(originalContent)) {
            return null;
        }
        String content = originalContent.trim();
        String url = extractUrl(content);
        if (StringUtils.hasText(url)) {
            String lowerUrl = url.toLowerCase();
            if (lowerUrl.contains("taobao.com") || lowerUrl.contains("tmall.com")
                    || lowerUrl.contains("tb.cn") || lowerUrl.contains("etao.com")
                    || lowerUrl.contains("alicdn.com")) {
                return "taobao";
            }
            if (lowerUrl.contains("jd.com") || lowerUrl.contains("3.cn")
                    || lowerUrl.contains("jingxi.com") || lowerUrl.contains("jd.hk")) {
                return "jd";
            }
            if (lowerUrl.contains("yangkeduo.com") || lowerUrl.contains("pinduoduo.com")
                    || lowerUrl.contains("pdd.net") || lowerUrl.contains("duoduo.in")) {
                return "pdd";
            }
            if (lowerUrl.contains("meituan.com") || lowerUrl.contains("dpurl.cn")
                    || lowerUrl.contains("meituan.net") || lowerUrl.contains("dianping.com")) {
                return "meituan";
            }
            if (lowerUrl.contains("vip.com") || lowerUrl.contains("vipshop.com")) {
                return "vip";
            }
            if (lowerUrl.contains("douyin.com") || lowerUrl.contains("iesdouyin.com")
                    || lowerUrl.contains("jinritemai.com")) {
                return "douyin";
            }
            if (lowerUrl.contains("ele.me")) {
                return "eleme";
            }
            if (lowerUrl.contains("didiglobal.com") || lowerUrl.contains("didi.cn")
                    || lowerUrl.contains("udache.com")) {
                return "didi";
            }
        }

        String lowerContent = content.toLowerCase();
        if (content.contains("￥") || content.contains("¥") || content.contains("《")
                || content.contains("淘口令") || lowerContent.contains("taobao")
                || lowerContent.contains("tmall") || content.contains("淘宝") || content.contains("天猫")) {
            return "taobao";
        }
        if (content.contains("京东") || content.contains("京口令") || lowerContent.contains("jd.com")
                || lowerContent.contains("3.cn")) {
            return "jd";
        }
        if (content.contains("拼多多") || content.contains("多多进宝") || content.contains("多多买菜")) {
            return "pdd";
        }
        if (content.contains("美团") || content.contains("大众点评")) {
            return "meituan";
        }
        if (content.contains("唯品会")) {
            return "vip";
        }
        if (content.contains("抖音") || content.contains("抖店")) {
            return "douyin";
        }
        if (content.contains("饿了么") || content.contains("淘宝闪购")) {
            return "eleme";
        }
        if (content.contains("滴滴")) {
            return "didi";
        }
        return null;
    }

    public static CpsContentParseResult parse(String platformCode, String originalContent) {
        if (!StringUtils.hasText(originalContent)) {
            return CpsContentParseResult.unsupported("EMPTY_CONTENT", "请输入商品链接、商品ID或口令");
        }
        String resolvedPlatform = platformCode;
        if (!StringUtils.hasText(resolvedPlatform) || "auto".equalsIgnoreCase(resolvedPlatform)) {
            resolvedPlatform = detectPlatform(originalContent);
            if (!StringUtils.hasText(resolvedPlatform)) {
                resolvedPlatform = "taobao";
            }
        }

        String content = originalContent.trim();
        String url = extractUrl(content);
        if (StringUtils.hasText(url)) {
            return parseUrl(resolvedPlatform, url, null);
        }
        if (looksLikeCommand(content)) {
            CpsContentParseResult failure = CpsContentParseResult.unsupported("COMMAND_UNSUPPORTED", COMMAND_UNSUPPORTED_MESSAGE);
            failure.setPlatformCode(resolvedPlatform);
            return failure;
        }
        if (PLAIN_ID.matcher(content).matches()) {
            return buildPlainIdResult(resolvedPlatform, content);
        }
        CpsContentParseResult failure = CpsContentParseResult.unsupported("UNRECOGNIZED_CONTENT", "无法识别商品内容，请粘贴商品链接或商品ID");
        failure.setPlatformCode(resolvedPlatform);
        return failure;
    }

    private static String extractUrl(String content) {
        Matcher matcher = URL_PATTERN.matcher(content);
        return matcher.find() ? trimTrailingPunctuation(matcher.group()) : null;
    }

    private static String trimTrailingPunctuation(String url) {
        String result = url;
        while (result.endsWith(".") || result.endsWith(")") || result.endsWith("】") || result.endsWith("]")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    private static CpsContentParseResult parseUrl(String platformCode, String url, String sourceLink) {
        Map<String, String> params = parseQueryParams(url);
        if ("taobao".equals(platformCode) && url.contains(TAOBAO_ACCURATE_RETURN_PATH)
                && StringUtils.hasText(params.get("targetUrl"))) {
            CpsContentParseResult targetResult = parseUrl(platformCode, params.get("targetUrl"), url);
            if (Boolean.TRUE.equals(targetResult.getSupported())) {
                return targetResult;
            }
        }
        String goodsId = switch (platformCode) {
            case "taobao" -> firstNonBlank(params.get("id"), params.get("itemId"), params.get("item_id"));
            case "jd" -> firstNonBlank(params.get("sku"), params.get("skuId"), params.get("sku_id"), match(url, JD_ITEM_PATH));
            case "pdd" -> firstNonBlank(params.get("goods_id"), params.get("goodsId"), params.get("goods_sign"), params.get("goodsSign"));
            case "douyin" -> firstNonBlank(params.get("id"), params.get("item_id"), params.get("product_id"), match(url, DOUYIN_PRODUCT_PATH));
            default -> firstNonBlank(params.get("id"), params.get("item_id"), params.get("goods_id"));
        };
        String couponLink = isTaobaoCouponUrl(platformCode, url) ? url : null;
        if (!StringUtils.hasText(goodsId) && !StringUtils.hasText(couponLink)) {
            CpsContentParseResult failure = CpsContentParseResult.unsupported("URL_PARSE_FAILED", "未能从商品链接中识别商品ID");
            failure.setPlatformCode(platformCode);
            return failure;
        }
        CpsContentParseResult.CpsContentParseResultBuilder builder = CpsContentParseResult.builder()
                .platformCode(platformCode)
                .supported(true)
                .goodsId(goodsId)
                .itemLink(StringUtils.hasText(goodsId) ? url : null)
                .couponLink(couponLink)
                .sourceLink(sourceLink);
        if ("pdd".equals(platformCode)) {
            builder.goodsSign(goodsId);
        }
        return builder.build();
    }

    private static boolean isTaobaoCouponUrl(String platformCode, String url) {
        return "taobao".equals(platformCode) && url.contains(TAOBAO_QUAN_DETAIL_PATH);
    }

    private static CpsContentParseResult buildPlainIdResult(String platformCode, String content) {
        CpsContentParseResult.CpsContentParseResultBuilder builder = CpsContentParseResult.builder()
                .platformCode(platformCode)
                .supported(true)
                .goodsId(content);
        if ("pdd".equals(platformCode)) {
            builder.goodsSign(content);
        }
        return builder.build();
    }

    private static Map<String, String> parseQueryParams(String url) {
        Map<String, String> params = new HashMap<>();
        int queryIndex = url.indexOf('?');
        if (queryIndex < 0 || queryIndex + 1 >= url.length()) {
            return params;
        }
        String query = url.substring(queryIndex + 1);
        int fragmentIndex = query.indexOf('#');
        if (fragmentIndex >= 0) {
            query = query.substring(0, fragmentIndex);
        }
        for (String pair : query.split("&")) {
            int separator = pair.indexOf('=');
            if (separator <= 0) {
                continue;
            }
            String key = decode(pair.substring(0, separator));
            String value = decode(pair.substring(separator + 1));
            params.put(key, value);
        }
        return params;
    }

    private static String decode(String value) {
        try {
            return URLDecoder.decode(value, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException ignored) {
            return value;
        }
    }

    private static boolean looksLikeCommand(String content) {
        return content.contains("￥") || content.contains("¥") || content.contains("复制") || content.contains("口令");
    }

    private static String match(String value, Pattern pattern) {
        Matcher matcher = pattern.matcher(value);
        return matcher.find() ? matcher.group(1) : null;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value;
            }
        }
        return null;
    }

}
