package com.qiji.cps.module.cps.service.goods;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.qiji.cps.framework.security.core.util.SecurityFrameworkUtils;
import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.module.ai.dal.dataobject.model.AiModelDO;
import com.qiji.cps.module.ai.enums.model.AiModelTypeEnum;
import com.qiji.cps.module.ai.service.model.AiModelService;
import com.qiji.cps.module.cps.client.CpsApiVendorClient;
import com.qiji.cps.module.cps.client.CpsPlatformClientFactory;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSelectionOption;
import com.qiji.cps.module.cps.client.dto.CpsVendorSearchCapabilityProfile;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSearchHistoryRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareAiRecommendRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareAiRecommendRespVO.RecommendedFilterPreset;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareAiRecommendRespVO.RecommendedKeyword;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderDO;
import com.qiji.cps.module.cps.dal.dataobject.transfer.CpsTransferRecordDO;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderMapper;
import com.qiji.cps.module.cps.dal.mysql.transfer.CpsTransferRecordMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 商品广场 AI 个性化选品推荐服务实现.
 *
 * <p>严格遵循 Spring AI 2.0.1 规范：
 * <ul>
 *   <li>纯只读导购推荐，严禁涉及任何返利、冻结、提现或 Token 资产变更；</li>
 *   <li>仅向模型传递服务端脱敏聚合摘要（词频、价位分位数、佣金偏好），严禁发送 PII；</li>
 *   <li>使用 ChatClient + 结构化 DTO + 校验 + 有限重试 + 超时熔断，失败静默降级规则引擎。</li>
 * </ul>
 * </p>
 */
@Slf4j
@Service
public class CpsGoodsSquareAiRecommendServiceImpl implements CpsGoodsSquareAiRecommendService {

    private static final String CACHE_KEY_PREFIX = "cps:goods-square:ai-rec:";
    private static final Duration CACHE_TTL = Duration.ofMinutes(10);
    private static final long AI_TIMEOUT_MS = 4000L;
    private static final int MAX_AI_ATTEMPTS = 2;
    private static final Pattern CJK_TERM_PATTERN = Pattern.compile("[\\u4e00-\\u9fa5]{2,6}");
    private static final Set<String> STOP_WORDS = Set.of(
            "旗舰店", "官方", "正品", "包邮", "新品", "新款", "同款", "推荐", "热卖", "爆款", "特价", "限时",
            "优惠", "活动", "套装", "礼盒", "家用", "通用", "专用", "大牌", "精选", "包邮装", "今日精选");

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().registerModule(new JavaTimeModule());

    @Autowired(required = false)
    private AiModelService aiModelService;

    @Autowired(required = false)
    private StringRedisTemplate stringRedisTemplate;

    @Autowired(required = false)
    private CpsGoodsSquareSearchHistoryService searchHistoryService;

    @Autowired(required = false)
    private CpsOrderMapper orderMapper;

    @Autowired(required = false)
    private CpsTransferRecordMapper transferRecordMapper;

    @Autowired(required = false)
    private CpsPlatformClientFactory platformClientFactory;

    @Autowired(required = false)
    private CpsGoodsSquarePlatformPresetRegistry presetRegistry;

    @Override
    public CpsGoodsSquareAiRecommendRespVO getRecommendations(String platformCode, String vendorCode) {
        String effectivePlatform = StringUtils.hasText(platformCode)
                ? platformCode.trim().toLowerCase(Locale.ROOT) : "taobao";
        String effectiveVendor = resolveVendorCode(effectivePlatform, vendorCode);
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        Long tenantId = TenantContextHolder.getTenantId();
        String cacheKey = buildCacheKey(tenantId, userId, effectivePlatform, effectiveVendor);

        CpsGoodsSquareAiRecommendRespVO cached = readCache(cacheKey);
        if (cached != null) {
            return cached;
        }

        CpsVendorSearchCapabilityProfile capability = resolveCapabilityProfile(effectivePlatform, effectiveVendor);
        Set<String> allowedFilterKeys = collectAllowedFilterKeys(capability);
        PreferenceSummary summary = aggregateDeidentifiedPreference(effectivePlatform);

        CpsGoodsSquareAiRecommendRespVO result = tryGenerateWithAi(
                effectivePlatform, effectiveVendor, capability, allowedFilterKeys, summary);
        if (result == null) {
            result = buildRuleFallback(effectivePlatform, effectiveVendor, capability, allowedFilterKeys, summary, "AI_UNAVAILABLE");
        }
        writeCache(cacheKey, result);
        return result;
    }

    @Override
    public void evictUserCache(String platformCode) {
        if (stringRedisTemplate == null) {
            return;
        }
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        Long tenantId = TenantContextHolder.getTenantId();
        if (userId == null) {
            return;
        }
        String effectivePlatform = StringUtils.hasText(platformCode)
                ? platformCode.trim().toLowerCase(Locale.ROOT) : "taobao";
        try {
            Set<String> keys = stringRedisTemplate.keys(CACHE_KEY_PREFIX
                    + (tenantId == null ? 0L : tenantId) + ":" + userId + ":" + effectivePlatform + ":*");
            if (keys != null && !keys.isEmpty()) {
                stringRedisTemplate.delete(keys);
            }
        } catch (Exception e) {
            log.debug("[goods-square-ai] 清理推荐缓存失败（已忽略）: {}", e.getMessage());
        }
    }

    /**
     * 尝试通过 Spring AI ChatClient 生成结构化推荐；包含校验、有限重试和超时控制.
     */
    protected CpsGoodsSquareAiRecommendRespVO tryGenerateWithAi(
            String platformCode,
            String vendorCode,
            CpsVendorSearchCapabilityProfile capability,
            Set<String> allowedFilterKeys,
            PreferenceSummary summary) {
        if (aiModelService == null || !summary.hasPersonalSignals()) {
            return null;
        }
        ChatModel chatModel;
        try {
            AiModelDO model = aiModelService.getRequiredDefaultModel(AiModelTypeEnum.CHAT.getType());
            if (model == null) {
                return null;
            }
            chatModel = aiModelService.getChatModel(model.getId());
            if (chatModel == null) {
                return null;
            }
        } catch (Exception e) {
            log.debug("[goods-square-ai] 未获取到可用对话模型，降级规则推荐: {}", e.getMessage());
            return buildRuleFallback(platformCode, vendorCode, capability, allowedFilterKeys, summary, "MODEL_UNAVAILABLE");
        }

        String systemPrompt = buildSystemPrompt();
        String userPrompt = buildDeidentifiedUserPrompt(platformCode, vendorCode, allowedFilterKeys, summary);
        String lastFailureReason = "AI_PARSE_ERROR";

        for (int attempt = 1; attempt <= MAX_AI_ATTEMPTS; attempt++) {
            try {
                AiRecommendStructuredOutput raw = invokeChatModelWithTimeout(chatModel, systemPrompt, userPrompt);
                CpsGoodsSquareAiRecommendRespVO validated = validateAndClipOutput(
                        raw, platformCode, vendorCode, capability, allowedFilterKeys);
                if (validated != null) {
                    return validated;
                }
                lastFailureReason = "AI_VALIDATION_FAILED";
            } catch (TimeoutException te) {
                log.warn("[goods-square-ai] AI推荐调用超时({}ms)，降级规则推荐", AI_TIMEOUT_MS);
                return buildRuleFallback(platformCode, vendorCode, capability, allowedFilterKeys, summary, "AI_TIMEOUT");
            } catch (Exception e) {
                log.debug("[goods-square-ai] AI推荐第{}次尝试失败: type={}", attempt, e.getClass().getSimpleName());
                lastFailureReason = "AI_CALL_ERROR";
            }
        }
        return buildRuleFallback(platformCode, vendorCode, capability, allowedFilterKeys, summary, lastFailureReason);
    }

    /**
     * 可在单元测试中覆写以模拟超时、异常或结构化返回.
     */
    protected AiRecommendStructuredOutput invokeChatModelWithTimeout(
            ChatModel chatModel, String systemPrompt, String userPrompt) throws Exception {
        CompletableFuture<AiRecommendStructuredOutput> future = CompletableFuture.supplyAsync(() ->
                ChatClient.builder(chatModel)
                        .defaultSystem(systemPrompt)
                        .build()
                        .prompt()
                        .user(userPrompt)
                        .call()
                        .entity(AiRecommendStructuredOutput.class));
        try {
            return future.get(AI_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            throw e;
        }
    }

    CpsGoodsSquareAiRecommendRespVO validateAndClipOutput(
            AiRecommendStructuredOutput raw,
            String platformCode,
            String vendorCode,
            CpsVendorSearchCapabilityProfile capability,
            Set<String> allowedFilterKeys) {
        if (raw == null) {
            return null;
        }
        List<RecommendedKeyword> keywords = new ArrayList<>();
        Set<String> seenKw = new LinkedHashSet<>();
        if (raw.keywords() != null) {
            for (AiKeywordItem item : raw.keywords()) {
                if (item == null || !StringUtils.hasText(item.keyword())) {
                    continue;
                }
                String kw = item.keyword().trim();
                if (kw.length() < 2 || kw.length() > 24 || "今日精选".equals(kw) || !seenKw.add(kw)) {
                    continue;
                }
                String tag = StringUtils.hasText(item.reasonTag()) ? truncate(item.reasonTag().trim(), 10) : "智能推荐";
                String desc = StringUtils.hasText(item.reasonDesc()) ? truncate(item.reasonDesc().trim(), 48) : "结合近期选品偏好生成";
                double conf = item.confidence() == null ? 0.78d : Math.max(0.1d, Math.min(0.99d, item.confidence()));
                keywords.add(RecommendedKeyword.builder()
                        .keyword(kw)
                        .reasonTag(tag)
                        .reasonDesc(desc)
                        .confidence(conf)
                        .build());
                if (keywords.size() >= 6) {
                    break;
                }
            }
        }

        List<RecommendedFilterPreset> presets = new ArrayList<>();
        if (raw.filterPresets() != null) {
            for (AiFilterPresetItem item : raw.filterPresets()) {
                if (item == null || !StringUtils.hasText(item.title())) {
                    continue;
                }
                Map<String, Object> clipped = clipAndValidateFilters(item.filters(), allowedFilterKeys, capability);
                if (clipped.isEmpty()) {
                    continue;
                }
                presets.add(RecommendedFilterPreset.builder()
                        .title(truncate(item.title().trim(), 32))
                        .reasonDesc(StringUtils.hasText(item.reasonDesc())
                                ? truncate(item.reasonDesc().trim(), 60) : "结合历史成交与选品偏好推荐")
                        .filters(clipped)
                        .summaryTags(summarizeFilters(clipped))
                        .build());
                if (presets.size() >= 3) {
                    break;
                }
            }
        }

        if (keywords.isEmpty() && presets.isEmpty()) {
            return null;
        }
        return CpsGoodsSquareAiRecommendRespVO.builder()
                .platformCode(platformCode)
                .vendorCode(vendorCode)
                .source("ai")
                .generatedAt(LocalDateTime.now())
                .recommendedKeywords(keywords)
                .recommendedFilterPresets(presets)
                .build();
    }

    /**
     * 确定性规则降级推荐引擎（无模型、无历史、AI超时或解析失败时保证零报错且有价值）.
     */
    CpsGoodsSquareAiRecommendRespVO buildRuleFallback(
            String platformCode,
            String vendorCode,
            CpsVendorSearchCapabilityProfile capability,
            Set<String> allowedFilterKeys,
            PreferenceSummary summary,
            String degradedReason) {
        List<RecommendedKeyword> keywords = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();

        // 1. 用户近期常搜与高转化搜索词
        for (SearchSignal signal : summary.topSearchSignals()) {
            if (seen.add(signal.keyword())) {
                String tag = signal.converted() ? "高转化词" : (signal.count() >= 2 ? "常搜" : "近期搜索");
                String desc = signal.converted()
                        ? "您近期搜索并完成转链，转化表现稳定"
                        : "您近期在" + platformLabel(platformCode) + "搜索过 " + signal.count() + " 次";
                keywords.add(RecommendedKeyword.builder()
                        .keyword(signal.keyword())
                        .reasonTag(tag)
                        .reasonDesc(desc)
                        .confidence(signal.converted() ? 0.92d : 0.85d)
                        .build());
            }
            if (keywords.size() >= 3) {
                break;
            }
        }

        // 2. 历史下单/转链高频品类词
        for (String term : summary.topOrderAndTransferTerms()) {
            if (seen.add(term)) {
                keywords.add(RecommendedKeyword.builder()
                        .keyword(term)
                        .reasonTag("历史热销")
                        .reasonDesc("近30天同平台下单/转链高频关联词")
                        .confidence(0.80d)
                        .build());
            }
            if (keywords.size() >= 5) {
                break;
            }
        }

        // 3. 平台热选补位（保证新用户也有推荐词）
        if (keywords.size() < 5 && presetRegistry != null) {
            for (CpsGoodsSelectionOption opt : presetRegistry.resolveHotKeywords(platformCode).items()) {
                if (StringUtils.hasText(opt.getLabel()) && seen.add(opt.getLabel().trim())) {
                    keywords.add(RecommendedKeyword.builder()
                            .keyword(opt.getLabel().trim())
                            .reasonTag("平台热选")
                            .reasonDesc(platformLabel(platformCode) + "高需求选品词")
                            .confidence(0.72d)
                            .build());
                }
                if (keywords.size() >= 5) {
                    break;
                }
            }
        }

        List<RecommendedFilterPreset> presets = new ArrayList<>();
        // 配方 1：历史常买价位带 + 有券 + 佣金
        Map<String, Object> priceBand = new LinkedHashMap<>();
        if (summary.priceP25() != null && summary.priceP75() != null
                && summary.priceP75().compareTo(summary.priceP25()) > 0) {
            priceBand.put("priceLowerLimit", summary.priceP25());
            priceBand.put("priceUpperLimit", summary.priceP75());
        } else {
            priceBand.put("priceLowerLimit", new BigDecimal("19"));
            priceBand.put("priceUpperLimit", new BigDecimal("69"));
        }
        priceBand.put("hasCoupon", 1);
        if (summary.avgCommissionRate() != null && summary.avgCommissionRate().compareTo(BigDecimal.TEN) >= 0) {
            priceBand.put("minCommissionRate", summary.avgCommissionRate().setScale(0, RoundingMode.DOWN));
        } else {
            priceBand.put("minCommissionRate", new BigDecimal("15"));
        }
        Map<String, Object> clippedPriceBand = clipAndValidateFilters(priceBand, allowedFilterKeys, capability);
        if (!clippedPriceBand.isEmpty()) {
            boolean fromHistory = summary.priceP25() != null && summary.priceP75() != null;
            String title = (fromHistory ? "历史常买价位" : "高性价比好券") + " · " + String.join(" + ", summarizeFilters(clippedPriceBand));
            presets.add(RecommendedFilterPreset.builder()
                    .title(truncate(title, 42))
                    .reasonDesc(fromHistory
                            ? "依据近30天历史成交价格 P25-P75 分位数区间生成"
                            : "大众高转化客单价与领券组合")
                    .filters(clippedPriceBand)
                    .summaryTags(summarizeFilters(clippedPriceBand))
                    .build());
        }

        // 配方 2：高佣优选
        Map<String, Object> highComm = new LinkedHashMap<>();
        highComm.put("minCommissionRate", new BigDecimal("20"));
        highComm.put("hasCoupon", 1);
        highComm.put("sortType", 4);
        Map<String, Object> clippedHighComm = clipAndValidateFilters(highComm, allowedFilterKeys, capability);
        if (!clippedHighComm.isEmpty()) {
            presets.add(RecommendedFilterPreset.builder()
                    .title("高佣优选 · " + String.join(" + ", summarizeFilters(clippedHighComm)))
                    .reasonDesc("优先筛选高佣金率且带券商品，适合高收益推广")
                    .filters(clippedHighComm)
                    .summaryTags(summarizeFilters(clippedHighComm))
                    .build());
        }

        // 配方 3：品质热销（支持天猫/月销时优先拼装）
        Map<String, Object> hotQuality = new LinkedHashMap<>();
        hotQuality.put("tmallOnly", true);
        hotQuality.put("minMonthSales", 1000L);
        hotQuality.put("sortType", 1);
        Map<String, Object> clippedHot = clipAndValidateFilters(hotQuality, allowedFilterKeys, capability);
        if (!clippedHot.isEmpty() && presets.size() < 3) {
            presets.add(RecommendedFilterPreset.builder()
                    .title("爆款热销 · " + String.join(" + ", summarizeFilters(clippedHot)))
                    .reasonDesc("聚焦高销量/品质店铺商品，提升点击与成单率")
                    .filters(clippedHot)
                    .summaryTags(summarizeFilters(clippedHot))
                    .build());
        }

        return CpsGoodsSquareAiRecommendRespVO.builder()
                .platformCode(platformCode)
                .vendorCode(vendorCode)
                .source("rule_fallback")
                .degradedReason(degradedReason)
                .generatedAt(LocalDateTime.now())
                .recommendedKeywords(keywords)
                .recommendedFilterPresets(presets)
                .build();
    }

    private PreferenceSummary aggregateDeidentifiedPreference(String platformCode) {
        List<SearchSignal> searchSignals = new ArrayList<>();
        if (searchHistoryService != null) {
            List<CpsGoodsSearchHistoryRespVO> history = searchHistoryService.listRecentHistory(platformCode, 15);
            for (CpsGoodsSearchHistoryRespVO row : history) {
                if (!StringUtils.hasText(row.getKeyword())) {
                    continue;
                }
                String kw = row.getKeyword().trim();
                if (kw.matches("^\\d{6,}$") || kw.contains("http")) {
                    continue;
                }
                searchSignals.add(new SearchSignal(
                        kw,
                        row.getSearchCount() == null ? 1 : row.getSearchCount(),
                        Boolean.TRUE.equals(row.getHasClickOrTransfer())));
            }
            searchSignals.sort(Comparator
                    .comparing(SearchSignal::converted).reversed()
                    .thenComparing(Comparator.comparingInt(SearchSignal::count).reversed()));
        }

        Map<String, Integer> termFreq = new LinkedHashMap<>();
        List<BigDecimal> prices = new ArrayList<>();
        List<BigDecimal> commRates = new ArrayList<>();
        LocalDateTime since = LocalDateTime.now().minusDays(30);

        if (orderMapper != null) {
            try {
                List<CpsOrderDO> orders = orderMapper.selectRecentForPreference(platformCode, since, 100);
                for (CpsOrderDO order : orders) {
                    collectTermsFromTitle(order.getItemTitle(), termFreq, 2);
                    if (order.getFinalPrice() != null && order.getFinalPrice().compareTo(BigDecimal.ZERO) > 0) {
                        prices.add(order.getFinalPrice());
                    }
                    if (order.getCommissionRate() != null && order.getCommissionRate().compareTo(BigDecimal.ZERO) > 0) {
                        // 兼容百分比与万分比存储
                        BigDecimal rate = order.getCommissionRate().compareTo(new BigDecimal("100")) > 0
                                ? order.getCommissionRate().divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP)
                                : order.getCommissionRate();
                        if (rate.compareTo(BigDecimal.ZERO) > 0 && rate.compareTo(new BigDecimal("90")) <= 0) {
                            commRates.add(rate);
                        }
                    }
                }
            } catch (Exception e) {
                log.debug("[goods-square-ai] 聚合订单偏好失败（已忽略）: {}", e.getMessage());
            }
        }

        if (transferRecordMapper != null) {
            try {
                List<CpsTransferRecordDO> transfers = transferRecordMapper.selectRecentForPreference(platformCode, since, 80);
                for (CpsTransferRecordDO transfer : transfers) {
                    collectTermsFromTitle(transfer.getItemTitle(), termFreq, 1);
                }
            } catch (Exception e) {
                log.debug("[goods-square-ai] 聚合转链偏好失败（已忽略）: {}", e.getMessage());
            }
        }

        List<String> topTerms = termFreq.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .map(Map.Entry::getKey)
                .limit(8)
                .toList();

        BigDecimal p25 = null;
        BigDecimal p75 = null;
        if (prices.size() >= 3) {
            Collections.sort(prices);
            p25 = prices.get((int) Math.floor((prices.size() - 1) * 0.25)).setScale(0, RoundingMode.DOWN);
            p75 = prices.get((int) Math.ceil((prices.size() - 1) * 0.75)).setScale(0, RoundingMode.UP);
            if (p25.compareTo(BigDecimal.ONE) < 0) {
                p25 = BigDecimal.ONE;
            }
            if (p75.compareTo(p25) <= 0) {
                p75 = p25.add(new BigDecimal("50"));
            }
        }

        BigDecimal avgComm = null;
        if (!commRates.isEmpty()) {
            BigDecimal sum = commRates.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            avgComm = sum.divide(BigDecimal.valueOf(commRates.size()), 1, RoundingMode.HALF_UP);
        }

        return new PreferenceSummary(searchSignals, topTerms, p25, p75, avgComm);
    }

    private void collectTermsFromTitle(String title, Map<String, Integer> freq, int weight) {
        if (!StringUtils.hasText(title)) {
            return;
        }
        Matcher matcher = CJK_TERM_PATTERN.matcher(title);
        int picked = 0;
        while (matcher.find() && picked < 3) {
            String term = matcher.group();
            if (STOP_WORDS.contains(term)) {
                continue;
            }
            freq.merge(term, weight, Integer::sum);
            picked++;
        }
    }

    private Map<String, Object> clipAndValidateFilters(
            Map<String, Object> rawFilters,
            Set<String> allowedFilterKeys,
            CpsVendorSearchCapabilityProfile capability) {
        if (rawFilters == null || rawFilters.isEmpty()) {
            return Collections.emptyMap();
        }
        Set<Integer> allowedSortValues = new LinkedHashSet<>();
        if (capability != null && capability.getSupportedSortOptions() != null) {
            for (CpsGoodsSelectionOption opt : capability.getSupportedSortOptions()) {
                try {
                    allowedSortValues.add(Integer.valueOf(opt.getValue()));
                } catch (Exception ignored) {
                    // ignore non-numeric
                }
            }
        }
        Map<String, Object> clipped = new LinkedHashMap<>();
        BigDecimal priceMin = parsePositiveDecimal(rawFilters.get("priceLowerLimit"), new BigDecimal("100000"));
        BigDecimal priceMax = parsePositiveDecimal(rawFilters.get("priceUpperLimit"), new BigDecimal("100000"));
        if (priceMin != null && allowedFilterKeys.contains("priceLowerLimit")) {
            clipped.put("priceLowerLimit", priceMin);
        }
        if (priceMax != null && allowedFilterKeys.contains("priceUpperLimit")) {
            if (priceMin == null || priceMax.compareTo(priceMin) >= 0) {
                clipped.put("priceUpperLimit", priceMax);
            }
        }
        if (allowedFilterKeys.contains("hasCoupon") && isTruthyFlag(rawFilters.get("hasCoupon"))) {
            clipped.put("hasCoupon", 1);
        }
        BigDecimal minComm = parsePositiveDecimal(rawFilters.get("minCommissionRate"), new BigDecimal("90"));
        if (minComm != null && allowedFilterKeys.contains("minCommissionRate")) {
            clipped.put("minCommissionRate", minComm);
        }
        Long minSales = parsePositiveLong(rawFilters.get("minMonthSales"), 1_000_000L);
        if (minSales != null && allowedFilterKeys.contains("minMonthSales")) {
            clipped.put("minMonthSales", minSales);
        }
        if (allowedFilterKeys.contains("tmallOnly") && isTruthyFlag(rawFilters.get("tmallOnly"))) {
            clipped.put("tmallOnly", true);
        }
        if (allowedFilterKeys.contains("brandOnly") && isTruthyFlag(rawFilters.get("brandOnly"))) {
            clipped.put("brandOnly", true);
        }
        Integer sortType = parseInteger(rawFilters.get("sortType"));
        if (sortType != null && sortType > 0 && allowedSortValues.contains(sortType)) {
            clipped.put("sortType", sortType);
        }
        return clipped;
    }

    private List<String> summarizeFilters(Map<String, Object> filters) {
        List<String> tags = new ArrayList<>();
        Object minP = filters.get("priceLowerLimit");
        Object maxP = filters.get("priceUpperLimit");
        if (minP != null && maxP != null) {
            tags.add("¥" + minP + "-" + maxP);
        } else if (minP != null) {
            tags.add("≥¥" + minP);
        } else if (maxP != null) {
            tags.add("≤¥" + maxP);
        }
        if (Integer.valueOf(1).equals(filters.get("hasCoupon"))) {
            tags.add("有券");
        }
        if (filters.get("minCommissionRate") != null) {
            tags.add("佣金≥" + filters.get("minCommissionRate") + "%");
        }
        if (filters.get("minMonthSales") != null) {
            tags.add("月销≥" + filters.get("minMonthSales"));
        }
        if (Boolean.TRUE.equals(filters.get("tmallOnly"))) {
            tags.add("仅天猫");
        }
        if (Boolean.TRUE.equals(filters.get("brandOnly"))) {
            tags.add("品牌");
        }
        Object sortType = filters.get("sortType");
        if (Integer.valueOf(1).equals(sortType)) {
            tags.add("销量优先");
        } else if (Integer.valueOf(4).equals(sortType)) {
            tags.add("佣金优先");
        }
        return tags;
    }

    private String buildSystemPrompt() {
        return """
                你是电商 CPS 选品导购助手。请根据脱敏的用户近期选品偏好摘要，生成可一键点击的推荐搜索词（最多6个）与筛选条件配方（最多3个）。
                严格要求：
                1. 只输出 JSON 结构化结果，禁止编造价格、销量、转化率数字或返利承诺；
                2. 严禁输出"今日精选"等泛化无效词，关键词应为具体商品或类目词（2-12字）；
                3. 筛选配方中的 filters 只能使用提示中声明的 allowedFilterKeys；
                4. 如果偏好信息不足，返回简洁通用的高转化选品词与基础配方即可。
                """;
    }

    private String buildDeidentifiedUserPrompt(
            String platformCode,
            String vendorCode,
            Set<String> allowedFilterKeys,
            PreferenceSummary summary) {
        StringBuilder sb = new StringBuilder();
        sb.append("目标平台: ").append(platformLabel(platformCode)).append(" (").append(platformCode).append(")\n");
        sb.append("当前供应商: ").append(vendorCode).append("\n");
        sb.append("允许的筛选键(allowedFilterKeys): ").append(String.join(", ", allowedFilterKeys)).append("\n");
        if (!summary.topSearchSignals().isEmpty()) {
            sb.append("近期脱敏搜索高频词: ")
                    .append(summary.topSearchSignals().stream().limit(8).map(SearchSignal::keyword).toList())
                    .append("\n");
        }
        if (!summary.topOrderAndTransferTerms().isEmpty()) {
            sb.append("近期脱敏下单与转链关联词: ").append(summary.topOrderAndTransferTerms()).append("\n");
        }
        if (summary.priceP25() != null && summary.priceP75() != null) {
            sb.append("历史常见券后价区间(P25-P75): ¥").append(summary.priceP25()).append(" - ¥").append(summary.priceP75()).append("\n");
        }
        if (summary.avgCommissionRate() != null) {
            sb.append("历史平均佣金率: ").append(summary.avgCommissionRate()).append("%\n");
        }
        return sb.toString();
    }

    private CpsVendorSearchCapabilityProfile resolveCapabilityProfile(String platformCode, String vendorCode) {
        if (platformClientFactory == null) {
            return CpsVendorSearchCapabilityProfile.basic();
        }
        CpsApiVendorClient client = platformClientFactory.getVendorClient(vendorCode, platformCode);
        return client != null ? client.getSearchCapabilityProfile() : CpsVendorSearchCapabilityProfile.basic();
    }

    private Set<String> collectAllowedFilterKeys(CpsVendorSearchCapabilityProfile capability) {
        Set<String> set = new LinkedHashSet<>();
        if (capability != null) {
            if (capability.getSupportedFilterKeys() != null) {
                set.addAll(capability.getSupportedFilterKeys());
            }
            if (capability.getPageLocalFilterKeys() != null) {
                set.addAll(capability.getPageLocalFilterKeys());
            }
        }
        return set;
    }

    private String resolveVendorCode(String platformCode, String vendorCode) {
        if (StringUtils.hasText(vendorCode)) {
            return vendorCode.trim();
        }
        if (platformClientFactory != null) {
            String active = platformClientFactory.resolveActiveVendorCode(platformCode);
            if (StringUtils.hasText(active)) {
                return active;
            }
        }
        return "auto";
    }

    private String buildCacheKey(Long tenantId, Long userId, String platformCode, String vendorCode) {
        return CACHE_KEY_PREFIX + (tenantId == null ? 0L : tenantId) + ":"
                + (userId == null ? 0L : userId) + ":" + platformCode + ":" + vendorCode;
    }

    private CpsGoodsSquareAiRecommendRespVO readCache(String cacheKey) {
        if (stringRedisTemplate == null) {
            return null;
        }
        try {
            String json = stringRedisTemplate.opsForValue().get(cacheKey);
            if (!StringUtils.hasText(json)) {
                return null;
            }
            return OBJECT_MAPPER.readValue(json, CpsGoodsSquareAiRecommendRespVO.class);
        } catch (Exception ignored) {
            return null;
        }
    }

    private void writeCache(String cacheKey, CpsGoodsSquareAiRecommendRespVO value) {
        if (stringRedisTemplate == null || value == null) {
            return;
        }
        try {
            stringRedisTemplate.opsForValue().set(cacheKey, OBJECT_MAPPER.writeValueAsString(value), CACHE_TTL);
        } catch (Exception ignored) {
            // cache failure must never impact read-only recommendation response
        }
    }

    private String platformLabel(String platformCode) {
        return presetRegistry != null ? presetRegistry.platformDisplayName(platformCode) : platformCode;
    }

    private BigDecimal parsePositiveDecimal(Object value, BigDecimal max) {
        if (value == null) {
            return null;
        }
        try {
            BigDecimal dec = new BigDecimal(String.valueOf(value).trim());
            if (dec.compareTo(BigDecimal.ZERO) > 0 && dec.compareTo(max) <= 0) {
                return dec.stripTrailingZeros();
            }
        } catch (Exception ignored) {
            // invalid number
        }
        return null;
    }

    private Long parsePositiveLong(Object value, long max) {
        if (value == null) {
            return null;
        }
        try {
            long val = new BigDecimal(String.valueOf(value).trim()).longValue();
            if (val > 0 && val <= max) {
                return val;
            }
        } catch (Exception ignored) {
            // invalid number
        }
        return null;
    }

    private Integer parseInteger(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return new BigDecimal(String.valueOf(value).trim()).intValue();
        } catch (Exception ignored) {
            return null;
        }
    }

    private boolean isTruthyFlag(Object value) {
        if (value instanceof Boolean b) {
            return b;
        }
        if (value == null) {
            return false;
        }
        String text = String.valueOf(value).trim().toLowerCase(Locale.ROOT);
        return "1".equals(text) || "true".equals(text);
    }

    private String truncate(String value, int maxLen) {
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }

    record SearchSignal(String keyword, int count, boolean converted) {}

    record PreferenceSummary(
            List<SearchSignal> topSearchSignals,
            List<String> topOrderAndTransferTerms,
            BigDecimal priceP25,
            BigDecimal priceP75,
            BigDecimal avgCommissionRate) {
        boolean hasPersonalSignals() {
            return !topSearchSignals.isEmpty() || !topOrderAndTransferTerms.isEmpty();
        }
    }

    public record AiRecommendStructuredOutput(
            List<AiKeywordItem> keywords,
            List<AiFilterPresetItem> filterPresets) {}

    public record AiKeywordItem(
            String keyword,
            String reasonTag,
            String reasonDesc,
            Double confidence) {}

    public record AiFilterPresetItem(
            String title,
            String reasonDesc,
            Map<String, Object> filters) {}

}
