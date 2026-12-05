package com.qiji.cps.module.cps.service.activity;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qiji.cps.module.cps.client.CpsPlatformClientFactory;
import com.qiji.cps.module.cps.client.CpsVendorException;
import com.qiji.cps.module.cps.client.official.taobao.TaobaoOfficialVendorClient;
import com.qiji.cps.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.qiji.cps.module.cps.client.csj.CsjDouyinVendorClient;
import com.qiji.cps.module.cps.client.official.jd.JdOfficialVendorClient;
import com.qiji.cps.module.cps.client.official.meituan.MeituanOfficialVendorClient;
import com.qiji.cps.module.cps.client.CpsThirdPartyActivityVendorClient;
import com.qiji.cps.module.cps.client.dataoke.DtkActivityVendorClient;
import com.qiji.cps.module.cps.client.haodanku.activity.HdkActivityCategory;
import com.qiji.cps.module.cps.client.haodanku.activity.HdkActivityClient;
import com.qiji.cps.module.cps.client.haodanku.activity.HdkActivityItem;
import com.qiji.cps.module.cps.client.haodanku.activity.HdkActivityListRequest;
import com.qiji.cps.module.cps.client.haodanku.activity.HdkActivityPage;
import com.qiji.cps.module.cps.client.haodanku.activity.HdkSecondaryCategory;
import com.qiji.cps.module.cps.client.haodanku.activity.HaodankuActivityVendorClient;
import com.qiji.cps.module.cps.client.dto.CpsThirdPartyActivity;
import com.qiji.cps.module.cps.client.dto.CpsThirdPartyActivityRequest;
import com.qiji.cps.module.cps.client.dto.CpsThirdPartyPage;
import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import com.qiji.cps.module.cps.client.jutuike.JutuikeUnionVendorClient;
import com.qiji.cps.module.cps.client.zhetaoke.activity.ZtkActivityVendorClient;
import com.qiji.cps.module.cps.dal.dataobject.activity.CpsRebateActivityDO;
import com.qiji.cps.module.cps.dal.mysql.activity.CpsRebateActivityMapper;
import com.qiji.cps.module.cps.enums.CpsPlatformCodeEnum;
import com.qiji.cps.module.cps.enums.CpsVendorCodeEnum;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
public class CpsRebateActivitySyncServiceImpl {

    private static final int REBATE_DESC_MAX_LENGTH = 255;

    private static final String SOURCE_HAODANKU = "haodanku";
    private static final String HDK_EXTERNAL_PREFIX = "hdk:";
    private static final String VENDOR_ALL = "all";
    private static final int DEFAULT_MAX_SYNC_PAGES = 100;
    private static final int MAX_TAOBAO_OFFICIAL_MATERIAL_IDS = 100;
    private static final int TAOBAO_MATERIAL_ID_MAX_LENGTH = 112;
    private static final int TAOBAO_DTK_DISCOVERY_MAX_PAGES = 5;
    private static final int TAOBAO_HDK_DISCOVERY_MAX_PAGES = 2;
    private static final int TAOBAO_DISCOVERY_PAGE_SIZE = 20;
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Resource
    private HdkActivityClient hdkActivityClient;

    @Resource
    private HaodankuActivityVendorClient haodankuActivityVendorClient;

    @Resource
    private JutuikeUnionVendorClient jutuikeUnionVendorClient;

    @Resource
    private DtkActivityVendorClient dtkActivityVendorClient;

    @Resource
    private MeituanOfficialVendorClient meituanOfficialVendorClient;

    @Resource
    private CsjDouyinVendorClient csjDouyinVendorClient;

    @Resource
    private JdOfficialVendorClient jdOfficialVendorClient;

    @Resource
    private TaobaoOfficialVendorClient taobaoOfficialVendorClient;

    @Resource
    private ZtkActivityVendorClient ztkActivityVendorClient;

    @Resource
    private CpsPlatformClientFactory platformClientFactory;

    @Resource
    private CpsRebateActivityMapper activityMapper;

    public CpsRebateActivitySyncResult syncHaodankuActivities(CpsRebateActivitySyncRequest request) {
        CpsRebateActivitySyncResult result = CpsRebateActivitySyncResult.builder().build();
        List<HdkActivityCategory> categories = hdkActivityClient.fetchCategories();
        int maxPages = resolveMaxPages(request);
        for (HdkActivityCategory category : categories) {
            List<HdkSecondaryCategory> secondaryCategories = category.getSecondaryCategories();
            if (secondaryCategories == null || secondaryCategories.isEmpty()) {
                syncCategoryPage(request, result, category, null, maxPages);
                continue;
            }
            for (HdkSecondaryCategory secondaryCategory : secondaryCategories) {
                syncCategoryPage(request, result, category, secondaryCategory, maxPages);
            }
        }
        return result;
    }

    public CpsRebateActivitySyncResult syncThirdPartyActivities(CpsRebateActivitySyncRequest request) {
        if (isSyncAllVendors(request)) {
            return syncAllSupportedActivities(request);
        }
        CpsRebateActivitySyncResult result = CpsRebateActivitySyncResult.builder().build();
        CpsThirdPartyActivityVendorClient vendorClient = resolveThirdPartyActivityClient(
                request.getVendorCode(), request.getPlatformCode());
        if (vendorClient == null) {
            result.setSkippedCount(1);
            return result;
        }
        CpsVendorConfig config = resolveActivityVendorConfig(vendorClient, request.getPlatformCode());
        if (config == null && requiresVendorConfig(vendorClient)) {
            result.setSkippedCount(1);
            if (vendorClient instanceof TaobaoOfficialVendorClient) {
                result.getWarnings().add("淘宝官方未配置，请先在平台配置中心完成官方API配置");
            }
            return result;
        }
        boolean isTaobaoOfficial = vendorClient instanceof TaobaoOfficialVendorClient;
        List<String> activityMaterialIds = request.getActivityMaterialIds();
        if (isTaobaoOfficial && (activityMaterialIds == null || activityMaterialIds.isEmpty())) {
            activityMaterialIds = discoverTaobaoOfficialMaterialIds(request);
        }
        int maxPages = resolveMaxPages(request);
        int pageSize = request.getPageSize() == null || request.getPageSize() <= 0 ? 20 : request.getPageSize();
        for (int pageNo = 1; pageNo <= maxPages; pageNo++) {
            CpsThirdPartyActivityRequest activityRequest = CpsThirdPartyActivityRequest.builder()
                    .vendorCode(request.getVendorCode())
                    .platformCode(request.getPlatformCode())
                    .keyword(request.getKeyword())
                    .pageNo(pageNo)
                    .pageSize(pageSize)
                    .categoryName(request.getKeyword())
                    .activityMaterialIds(activityMaterialIds)
                    .continueOnItemFailure(isTaobaoOfficial ? Boolean.TRUE : null)
                    .build();
            CpsThirdPartyPage<CpsThirdPartyActivity> page;
            try {
                page = vendorClient.fetchActivities(activityRequest, config);
            } catch (Exception e) {
                if (isTaobaoOfficial) {
                    // The official client emits sanitized messages only. Do not log payloads or credentials.
                    result.getWarnings().add(e instanceof CpsVendorException ? e.getMessage()
                            : "淘宝官方活动同步失败，请检查配置后重试");
                    result.setSkippedCount(result.getSkippedCount() + 1);
                    break;
                }
                log.warn("[CpsRebateActivitySyncService] 第三方活动拉取失败: vendorCode={}, pageNo={}",
                        vendorClient.getVendorCode(), pageNo, e);
                result.setSkippedCount(result.getSkippedCount() + 1);
                continue;
            }
            if (page == null) {
                break;
            }
            int pageSkippedCount = mergePageDiagnostics(result, page);
            List<CpsThirdPartyActivity> pageItems = page.getList();
            if (pageItems == null || pageItems.isEmpty()) {
                if (pageSkippedCount <= 0 || isLastThirdPartyPage(page, pageNo, pageSize)) {
                    break;
                }
                continue;
            }
            for (CpsThirdPartyActivity item : pageItems) {
                if (shouldSkipThirdPartyActivity(request, item)) {
                    result.setSkippedCount(result.getSkippedCount() + 1);
                    continue;
                }
                upsertThirdPartyActivity(request, result, item);
            }
            if (isLastThirdPartyPage(page, pageNo, pageSize)) {
                break;
            }
        }
        return result;
    }

    private List<String> discoverTaobaoOfficialMaterialIds(CpsRebateActivitySyncRequest request) {
        Set<String> materialIds = new LinkedHashSet<>();
        List<CpsRebateActivityDO> existingOfficial = activityMapper.selectList(
                new LambdaQueryWrapperX<CpsRebateActivityDO>()
                        .eq(CpsRebateActivityDO::getSourceType, CpsVendorCodeEnum.OFFICIAL.getCode())
                        .eq(CpsRebateActivityDO::getPlatformCode, CpsPlatformCodeEnum.TAOBAO.getCode())
                        .isNotNull(CpsRebateActivityDO::getPromotionActivityId));
        if (existingOfficial != null) {
            for (CpsRebateActivityDO activity : existingOfficial) {
                if (!addCandidateTaobaoMaterialId(materialIds, activity.getPromotionActivityId())) {
                    break;
                }
            }
        }
        if (materialIds.size() < MAX_TAOBAO_OFFICIAL_MATERIAL_IDS) {
            discoverTaobaoMaterialIdsFromDataoke(request, materialIds);
        }
        if (materialIds.size() < MAX_TAOBAO_OFFICIAL_MATERIAL_IDS) {
            discoverTaobaoMaterialIdsFromHaodanku(request, materialIds);
        }
        return new ArrayList<>(materialIds);
    }

    private void discoverTaobaoMaterialIdsFromDataoke(CpsRebateActivitySyncRequest request, Set<String> materialIds) {
        if (dtkActivityVendorClient == null) {
            return;
        }
        CpsVendorConfig dtkConfig = platformClientFactory.getVendorConfig(
                CpsVendorCodeEnum.DATAOKE.getCode(), CpsPlatformCodeEnum.TAOBAO.getCode());
        if (dtkConfig == null) {
            return;
        }
        int maxPages = Math.min(resolveMaxPages(request), TAOBAO_DTK_DISCOVERY_MAX_PAGES);
        try {
            for (int pageNo = 1; pageNo <= maxPages && materialIds.size() < MAX_TAOBAO_OFFICIAL_MATERIAL_IDS; pageNo++) {
                CpsThirdPartyPage<CpsThirdPartyActivity> page = dtkActivityVendorClient.fetchActivities(
                        CpsThirdPartyActivityRequest.builder()
                                .vendorCode(CpsVendorCodeEnum.DATAOKE.getCode())
                                .platformCode(CpsPlatformCodeEnum.TAOBAO.getCode())
                                .keyword(request.getKeyword())
                                .pageNo(pageNo)
                                .pageSize(TAOBAO_DISCOVERY_PAGE_SIZE)
                                .build(),
                        dtkConfig);
                if (page == null || page.getList() == null || page.getList().isEmpty()) {
                    break;
                }
                for (CpsThirdPartyActivity item : page.getList()) {
                    if (isExpired(item.getEndTime())) {
                        continue;
                    }
                    if (!addCandidateTaobaoMaterialId(materialIds, item.getPromotionActivityId())) {
                        return;
                    }
                }
                if (isLastThirdPartyPage(page, pageNo, TAOBAO_DISCOVERY_PAGE_SIZE)) {
                    break;
                }
            }
        } catch (Exception e) {
            log.warn("[CpsRebateActivitySyncService] 大淘客自动发现淘宝官方会场ID失败，已跳过该来源", e);
        }
    }

    private void discoverTaobaoMaterialIdsFromHaodanku(CpsRebateActivitySyncRequest request, Set<String> materialIds) {
        if (haodankuActivityVendorClient == null) {
            return;
        }
        int maxPages = Math.min(resolveMaxPages(request), TAOBAO_HDK_DISCOVERY_MAX_PAGES);
        try {
            for (int pageNo = 1; pageNo <= maxPages && materialIds.size() < MAX_TAOBAO_OFFICIAL_MATERIAL_IDS; pageNo++) {
                CpsThirdPartyPage<CpsThirdPartyActivity> page = haodankuActivityVendorClient.fetchActivities(
                        CpsThirdPartyActivityRequest.builder()
                                .vendorCode(CpsVendorCodeEnum.HAODANKU.getCode())
                                .platformCode(CpsPlatformCodeEnum.TAOBAO.getCode())
                                .keyword(request.getKeyword())
                                .pageNo(pageNo)
                                .pageSize(TAOBAO_DISCOVERY_PAGE_SIZE)
                                .build(),
                        null);
                if (page == null || page.getList() == null || page.getList().isEmpty()) {
                    break;
                }
                for (CpsThirdPartyActivity item : page.getList()) {
                    if (isExpired(item.getEndTime())) {
                        continue;
                    }
                    if (!addCandidateTaobaoMaterialId(materialIds, item.getPromotionActivityId())) {
                        return;
                    }
                }
                if (isLastThirdPartyPage(page, pageNo, TAOBAO_DISCOVERY_PAGE_SIZE)) {
                    break;
                }
            }
        } catch (Exception e) {
            log.warn("[CpsRebateActivitySyncService] 好单库自动发现淘宝官方会场ID失败，已跳过该来源", e);
        }
    }

    private boolean addCandidateTaobaoMaterialId(Set<String> materialIds, String rawId) {
        if (materialIds.size() >= MAX_TAOBAO_OFFICIAL_MATERIAL_IDS) {
            return false;
        }
        if (isValidTaobaoMaterialId(rawId)) {
            materialIds.add(rawId.trim());
        }
        return materialIds.size() < MAX_TAOBAO_OFFICIAL_MATERIAL_IDS;
    }

    private boolean isValidTaobaoMaterialId(String rawId) {
        if (!StringUtils.hasText(rawId)) {
            return false;
        }
        String trimmed = rawId.trim();
        if (trimmed.length() > TAOBAO_MATERIAL_ID_MAX_LENGTH) {
            return false;
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return false;
        }
        return trimmed.chars().noneMatch(Character::isWhitespace);
    }

    private int mergePageDiagnostics(CpsRebateActivitySyncResult result,
                                     CpsThirdPartyPage<CpsThirdPartyActivity> page) {
        if (page == null || page.getExtraFields() == null || page.getExtraFields().isEmpty()) {
            return 0;
        }
        int skipped = 0;
        Object skippedObj = page.getExtraFields().get("skippedCount");
        if (skippedObj instanceof Number number && number.intValue() > 0) {
            skipped = number.intValue();
            result.setSkippedCount(result.getSkippedCount() + skipped);
        }
        Object warningsObj = page.getExtraFields().get("warnings");
        if (warningsObj instanceof Collection<?> warnings) {
            for (Object warning : warnings) {
                if (warning != null && StringUtils.hasText(String.valueOf(warning))) {
                    result.getWarnings().add(String.valueOf(warning));
                }
            }
        }
        return skipped;
    }

    private boolean isSyncAllVendors(CpsRebateActivitySyncRequest request) {
        return request != null && VENDOR_ALL.equalsIgnoreCase(request.getVendorCode());
    }

    private CpsRebateActivitySyncResult syncAllSupportedActivities(CpsRebateActivitySyncRequest request) {
        CpsRebateActivitySyncResult aggregate = CpsRebateActivitySyncResult.builder().build();
        String targetPlatform = request != null ? request.getPlatformCode() : null;
        if (targetPlatform == null || CpsPlatformCodeEnum.TAOBAO.getCode().equalsIgnoreCase(targetPlatform)) {
            mergeResult(aggregate, syncThirdPartyActivities(request.toBuilder()
                    .vendorCode(CpsVendorCodeEnum.OFFICIAL.getCode())
                    .platformCode(CpsPlatformCodeEnum.TAOBAO.getCode())
                    .build()));
            mergeResult(aggregate, syncThirdPartyActivities(request.toBuilder()
                    .vendorCode(CpsVendorCodeEnum.DATAOKE.getCode())
                    .platformCode(CpsPlatformCodeEnum.TAOBAO.getCode())
                    .build()));
        }
        if (targetPlatform == null || !CpsPlatformCodeEnum.TAOBAO.getCode().equalsIgnoreCase(targetPlatform)) {
            mergeResult(aggregate, syncThirdPartyActivities(request.toBuilder()
                    .vendorCode(CpsVendorCodeEnum.HAODANKU.getCode())
                    .platformCode(targetPlatform)
                    .build()));
            mergeResult(aggregate, syncThirdPartyActivities(request.toBuilder()
                    .vendorCode(CpsVendorCodeEnum.JUTUIKE.getCode())
                    .platformCode(targetPlatform)
                    .build()));
        }
        if (targetPlatform == null || CpsPlatformCodeEnum.MEITUAN.getCode().equalsIgnoreCase(targetPlatform)) {
            mergeResult(aggregate, syncThirdPartyActivities(request.toBuilder()
                    .vendorCode(CpsVendorCodeEnum.OFFICIAL.getCode())
                    .platformCode(CpsPlatformCodeEnum.MEITUAN.getCode())
                    .build()));
        }
        if (targetPlatform == null || CpsPlatformCodeEnum.JD.getCode().equalsIgnoreCase(targetPlatform)) {
            mergeResult(aggregate, syncThirdPartyActivities(request.toBuilder()
                    .vendorCode(CpsVendorCodeEnum.OFFICIAL.getCode())
                    .platformCode(CpsPlatformCodeEnum.JD.getCode())
                    .build()));
        }
        if (targetPlatform == null || CpsPlatformCodeEnum.DOUYIN.getCode().equalsIgnoreCase(targetPlatform)) {
            mergeResult(aggregate, syncThirdPartyActivities(request.toBuilder()
                    .vendorCode(CpsVendorCodeEnum.CSJ.getCode())
                    .platformCode(CpsPlatformCodeEnum.DOUYIN.getCode())
                    .build()));
        }
        if (ztkActivityVendorClient != null) {
            mergeResult(aggregate, syncThirdPartyActivities(request.toBuilder()
                    .vendorCode(CpsVendorCodeEnum.ZHETAOKE.getCode())
                    .platformCode(targetPlatform)
                    .build()));
        }
        return aggregate;
    }

    private void mergeResult(CpsRebateActivitySyncResult aggregate, CpsRebateActivitySyncResult item) {
        if (item == null) {
            return;
        }
        aggregate.setInsertedCount(aggregate.getInsertedCount() + item.getInsertedCount());
        aggregate.setUpdatedCount(aggregate.getUpdatedCount() + item.getUpdatedCount());
        aggregate.setSkippedCount(aggregate.getSkippedCount() + item.getSkippedCount());
        aggregate.getWarnings().addAll(item.getWarnings());
    }

    private void syncCategoryPage(CpsRebateActivitySyncRequest request, CpsRebateActivitySyncResult result,
                                  HdkActivityCategory category, HdkSecondaryCategory secondaryCategory, int maxPages) {
        for (int pageNo = 1; pageNo <= maxPages; pageNo++) {
            HdkActivityPage page = hdkActivityClient.fetchActivities(HdkActivityListRequest.builder()
                    .pageNo(pageNo)
                    .keyword(request.getKeyword())
                    .catId(category.getCatId())
                    .secondaryCatId(secondaryCategory == null ? null : secondaryCategory.getSecondaryCatId())
                    .order(1)
                    .build());
            if (page == null || page.getItems() == null || page.getItems().isEmpty()) {
                break;
            }
            for (HdkActivityItem item : page.getItems()) {
                upsertActivity(request, result, category, secondaryCategory, item);
            }
            if (page.getCountPage() != null && pageNo >= page.getCountPage()) {
                break;
            }
        }
    }

    private int resolveMaxPages(CpsRebateActivitySyncRequest request) {
        return request.getMaxPages() == null || request.getMaxPages() <= 0
                ? DEFAULT_MAX_SYNC_PAGES
                : request.getMaxPages();
    }

    private boolean isLastThirdPartyPage(CpsThirdPartyPage<CpsThirdPartyActivity> page, int pageNo, int pageSize) {
        if (page.getTotal() != null && page.getTotal() >= 0) {
            return (long) pageNo * pageSize >= page.getTotal();
        }
        return page.getList().size() < pageSize;
    }

    private void upsertActivity(CpsRebateActivitySyncRequest request, CpsRebateActivitySyncResult result,
                                HdkActivityCategory category, HdkSecondaryCategory secondaryCategory,
                                HdkActivityItem item) {
        if (isExpired(parseTime(item.getEndTime()))) {
            result.setSkippedCount(result.getSkippedCount() + 1);
            return;
        }
        String platformCode = HaodankuActivityVendorClient.normalizeActivityPlatformCode(item.getPlatform());
        if (!StringUtils.hasText(item.getId())
                || !HaodankuActivityVendorClient.supportsOfficialActivityPromotionLink(platformCode)
                || !matchesRequestedPlatform(request.getPlatformCode(), platformCode)
                || !StringUtils.hasText(firstText(item.getActivityId(), item.getActivityUrl()))) {
            result.setSkippedCount(result.getSkippedCount() + 1);
            return;
        }
        String externalActivityId = HDK_EXTERNAL_PREFIX + platformCode + ":" + item.getId();
        CpsRebateActivityDO activity = toActivity(request, category, secondaryCategory, item, externalActivityId);
        CpsRebateActivityDO existing = activityMapper.selectBySourceTypeAndExternalActivityId(SOURCE_HAODANKU,
                externalActivityId);
        if (existing == null && StringUtils.hasText(item.getActivityId())) {
            existing = activityMapper.selectBySourceTypeAndExternalActivityId(SOURCE_HAODANKU,
                    HDK_EXTERNAL_PREFIX + item.getActivityId());
        }
        if (existing == null) {
            activityMapper.insert(activity);
            result.setInsertedCount(result.getInsertedCount() + 1);
            return;
        }
        activity.setId(existing.getId());
        activityMapper.updateById(activity);
        result.setUpdatedCount(result.getUpdatedCount() + 1);
    }

    private void upsertThirdPartyActivity(CpsRebateActivitySyncRequest request, CpsRebateActivitySyncResult result,
                                         CpsThirdPartyActivity item) {
        String sourceType = firstText(item.getSourceType(), request.getVendorCode(),
                CpsVendorCodeEnum.HAODANKU.getCode());
        String externalActivityId = item.getExternalActivityId();
        if (!StringUtils.hasText(externalActivityId)) {
            result.setSkippedCount(result.getSkippedCount() + 1);
            return;
        }
        CpsRebateActivityDO activity = toActivity(request, item);
        CpsRebateActivityDO existing = findExistingThirdPartyActivity(sourceType, externalActivityId, item);
        if (existing == null) {
            activityMapper.insert(activity);
            result.setInsertedCount(result.getInsertedCount() + 1);
            return;
        }
        activity.setId(existing.getId());
        activityMapper.updateById(activity);
        result.setUpdatedCount(result.getUpdatedCount() + 1);
    }

    private CpsRebateActivityDO findExistingThirdPartyActivity(String sourceType, String externalActivityId,
                                                               CpsThirdPartyActivity item) {
        CpsRebateActivityDO existing = activityMapper.selectBySourceTypeAndExternalActivityId(sourceType,
                externalActivityId);
        if (existing != null) {
            return existing;
        }
        String legacyExternalActivityId = getLegacyExternalActivityId(item);
        if (!StringUtils.hasText(legacyExternalActivityId) || externalActivityId.equals(legacyExternalActivityId)) {
            return null;
        }
        return activityMapper.selectBySourceTypeAndExternalActivityId(sourceType, legacyExternalActivityId);
    }

    private String getLegacyExternalActivityId(CpsThirdPartyActivity item) {
        Map<String, Object> extraFields = item.getExtraFields();
        if (extraFields == null) {
            return null;
        }
        Object value = extraFields.get("legacyExternalActivityId");
        return value == null ? null : String.valueOf(value);
    }

    private boolean shouldSkipThirdPartyActivity(CpsRebateActivitySyncRequest request, CpsThirdPartyActivity item) {
        if (isExpired(item.getEndTime())) {
            return true;
        }
        if (!CpsVendorCodeEnum.HAODANKU.getCode().equalsIgnoreCase(request.getVendorCode())) {
            return false;
        }
        String platformCode = HaodankuActivityVendorClient.normalizeActivityPlatformCode(item.getPlatformCode());
        return !HaodankuActivityVendorClient.supportsOfficialActivityPromotionLink(platformCode)
                || !matchesRequestedPlatform(request.getPlatformCode(), platformCode)
                || !StringUtils.hasText(firstText(item.getPromotionActivityId(), item.getJumpUrl()));
    }

    private boolean isExpired(LocalDateTime endTime) {
        return endTime != null && endTime.isBefore(LocalDateTime.now(java.time.ZoneId.of("Asia/Shanghai")));
    }

    private boolean matchesRequestedPlatform(String requestedPlatformCode, String activityPlatformCode) {
        return !StringUtils.hasText(requestedPlatformCode)
                || HaodankuActivityVendorClient.normalizeActivityPlatformCode(requestedPlatformCode)
                .equals(activityPlatformCode);
    }

    private CpsRebateActivityDO toActivity(CpsRebateActivitySyncRequest request, HdkActivityCategory category,
                                           HdkSecondaryCategory secondaryCategory, HdkActivityItem item,
                                           String externalActivityId) {
        String activityType = secondaryCategory == null ? category.getName() : secondaryCategory.getName();
        String activityName = firstText(item.getActivityName(), item.getActivityLabel(), activityType);
        String shortDesc = sanitizeDescription(item.getDescribe());
        return CpsRebateActivityDO.builder()
                .activityName(activityName)
                .activityType(activityType)
                .platformCode(HaodankuActivityVendorClient.normalizeActivityPlatformCode(item.getPlatform()))
                .mainPic(item.getActivityPic())
                .shortDesc(shortDesc)
                .rebateDesc(item.getCommissionRate())
                .billingType(resolveBillingType(item.getPromotionType()))
                .promotionCount(parseInt(item.getPromotionNum()))
                .sourceType(SOURCE_HAODANKU)
                .externalActivityId(externalActivityId)
                .promotionActivityId(item.getActivityId())
                .vendorMetadata(toJson(buildHaodankuMetadata(item)))
                .tagText(firstText(item.getActivityLabel(), activityType))
                .jumpType(StringUtils.hasText(item.getActivityUrl()) ? "url" : "search")
                .jumpUrl(item.getActivityUrl())
                .searchKeyword(activityName)
                .sort(0)
                .status(1)
                .startTime(parseTime(item.getStartTime()))
                .endTime(parseTime(item.getEndTime()))
                .build();
    }

    private CpsRebateActivityDO toActivity(CpsRebateActivitySyncRequest request, CpsThirdPartyActivity item) {
        return CpsRebateActivityDO.builder()
                .activityName(item.getActivityName())
                .activityType(firstText(item.getActivityType(), item.getTagText(), "其他活动"))
                .platformCode(resolveThirdPartyPlatformCode(request, item))
                .mainPic(item.getMainPic())
                .shortDesc(item.getShortDesc())
                .rebateDesc(cleanRebateDesc(item.getRebateDesc()))
                .billingType(firstText(item.getBillingType(), "CPS"))
                .promotionCount(item.getPromotionCount() == null ? 0 : item.getPromotionCount())
                .sourceType(firstText(item.getSourceType(), request.getVendorCode(),
                        CpsVendorCodeEnum.HAODANKU.getCode()))
                .externalActivityId(item.getExternalActivityId())
                .promotionActivityId(item.getPromotionActivityId())
                .vendorMetadata(firstText(item.getVendorMetadata(), toJson(item.getExtraFields())))
                .tagText(firstText(item.getTagText(), item.getActivityType()))
                .jumpType(firstText(item.getJumpType(), StringUtils.hasText(item.getJumpUrl()) ? "url" : "search"))
                .jumpUrl(item.getJumpUrl())
                .searchKeyword(firstText(item.getSearchKeyword(), item.getActivityName()))
                .startTime(item.getStartTime())
                .endTime(item.getEndTime())
                .sort(0)
                .status(1)
                .build();
    }

    private String resolveThirdPartyPlatformCode(CpsRebateActivitySyncRequest request, CpsThirdPartyActivity item) {
        String platformCode = firstText(item.getPlatformCode(), request.getPlatformCode());
        if (StringUtils.hasText(platformCode)) {
            return platformCode;
        }
        CpsThirdPartyActivityVendorClient vendorClient = resolveThirdPartyActivityClient(
                request.getVendorCode(), request.getPlatformCode());
        return vendorClient == null ? null : vendorClient.getPlatformCode();
    }

    private Map<String, Object> buildHaodankuMetadata(HdkActivityItem item) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("row_id", item.getId());
        metadata.put("activity_id", item.getActivityId());
        metadata.put("activity_url", item.getActivityUrl());
        metadata.put("platform", item.getPlatform());
        metadata.put("is_channel", item.getIsChannel());
        String platformCode = HaodankuActivityVendorClient.normalizeActivityPlatformCode(item.getPlatform());
        metadata.put("supportsList", true);
        metadata.put("supportsPromotionLink",
                HaodankuActivityVendorClient.supportsOfficialActivityPromotionLink(platformCode));
        metadata.put("supportsOrders", "eleme".equals(platformCode));
        metadata.put("supportsMiniProgram", "eleme".equals(platformCode)
                && item.getIsChannel() != null && item.getIsChannel() == 1);
        metadata.put("supportsLocalLife", isLocalLifePlatform(platformCode));
        return metadata;
    }

    private boolean isLocalLifePlatform(String platformCode) {
        return "meituan".equals(platformCode)
                || "eleme".equals(platformCode)
                || "local_life".equals(platformCode)
                || "fliggy".equals(platformCode);
    }

    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            log.warn("[CpsRebateActivitySyncService] 活动供应商元数据序列化失败", e);
            return null;
        }
    }

    private String resolveBillingType(String promotionType) {
        if ("2".equals(promotionType)) {
            return "CPA";
        }
        if ("3".equals(promotionType)) {
            return "CPS+CPA";
        }
        return "CPS";
    }

    private String sanitizeDescription(String value) {
        if (!StringUtils.hasText(value)) {
            return value;
        }
        String normalized = value.replace("<br/>", "</br>").replace("<br>", "</br>");
        int splitIndex = normalized.lastIndexOf("</br>");
        if (splitIndex >= 0) {
            normalized = normalized.substring(splitIndex + "</br>".length());
        }
        return normalized.replaceAll("<[^>]+>", "").trim();
    }

    private String truncate(String value, int maxCodePoints) {
        if (value == null || value.codePointCount(0, value.length()) <= maxCodePoints) {
            return value;
        }
        return value.substring(0, value.offsetByCodePoints(0, maxCodePoints));
    }

    private LocalDateTime parseTime(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return LocalDateTime.parse(value, DATE_TIME_FORMATTER);
        } catch (Exception ignored) {
            return null;
        }
    }

    private Integer parseInt(String value) {
        if (!StringUtils.hasText(value)) {
            return 0;
        }
        try {
            return Integer.valueOf(value);
        } catch (Exception ignored) {
            return 0;
        }
    }

    private String firstText(String... values) {
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value;
            }
        }
        return null;
    }

    private CpsThirdPartyActivityVendorClient resolveThirdPartyActivityClient(String vendorCode) {
        return resolveThirdPartyActivityClient(vendorCode, null);
    }

    private CpsThirdPartyActivityVendorClient resolveThirdPartyActivityClient(String vendorCode, String platformCode) {
        String normalizedVendorCode = StringUtils.hasText(vendorCode)
                ? vendorCode
                : CpsVendorCodeEnum.HAODANKU.getCode();
        if (CpsVendorCodeEnum.HAODANKU.getCode().equalsIgnoreCase(normalizedVendorCode)) {
            return haodankuActivityVendorClient;
        }
        if (CpsVendorCodeEnum.DATAOKE.getCode().equalsIgnoreCase(normalizedVendorCode)) {
            return dtkActivityVendorClient;
        }
        if (CpsVendorCodeEnum.JUTUIKE.getCode().equalsIgnoreCase(normalizedVendorCode)) {
            return jutuikeUnionVendorClient;
        }
        if (CpsVendorCodeEnum.ZHETAOKE.getCode().equalsIgnoreCase(normalizedVendorCode)) {
            return ztkActivityVendorClient;
        }
        if (CpsVendorCodeEnum.OFFICIAL.getCode().equalsIgnoreCase(normalizedVendorCode)) {
            if (CpsPlatformCodeEnum.TAOBAO.getCode().equalsIgnoreCase(platformCode)) {
                return taobaoOfficialVendorClient;
            }
            if (CpsPlatformCodeEnum.JD.getCode().equalsIgnoreCase(platformCode)) {
                return jdOfficialVendorClient;
            }
            return meituanOfficialVendorClient;
        }
        if ("jd".equalsIgnoreCase(normalizedVendorCode) || "jd_official".equalsIgnoreCase(normalizedVendorCode)) {
            return jdOfficialVendorClient;
        }
        if (CpsPlatformCodeEnum.MEITUAN.getCode().equalsIgnoreCase(normalizedVendorCode)) {
            return meituanOfficialVendorClient;
        }
        if (CpsVendorCodeEnum.CSJ.getCode().equalsIgnoreCase(normalizedVendorCode)
                || CpsPlatformCodeEnum.DOUYIN.getCode().equalsIgnoreCase(normalizedVendorCode)) {
            return csjDouyinVendorClient;
        }
        return null;
    }

    private String cleanRebateDesc(String rebateDesc) {
        if (!StringUtils.hasText(rebateDesc)) {
            return null;
        }
        String cleaned = rebateDesc.replaceAll("<[^>]+>", " ")
                .replace("&nbsp;", " ")
                .replace("&quot;", "\"")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replaceAll("\\s+", " ")
                .trim();
        return truncate(cleaned, REBATE_DESC_MAX_LENGTH);
    }

    private CpsVendorConfig resolveActivityVendorConfig(CpsThirdPartyActivityVendorClient vendorClient,
                                                        String requestedPlatformCode) {
        if (vendorClient instanceof ZtkActivityVendorClient) {
            if (StringUtils.hasText(requestedPlatformCode)
                    && !"all".equalsIgnoreCase(requestedPlatformCode)
                    && !"hot".equalsIgnoreCase(requestedPlatformCode)) {
                CpsVendorConfig specific = platformClientFactory.getVendorConfig(
                        CpsVendorCodeEnum.ZHETAOKE.getCode(), requestedPlatformCode.trim().toLowerCase(Locale.ROOT));
                if (specific != null) {
                    return specific;
                }
            }
            for (String candidate : List.of(
                    CpsPlatformCodeEnum.TAOBAO.getCode(),
                    CpsPlatformCodeEnum.JD.getCode(),
                    CpsPlatformCodeEnum.MEITUAN.getCode(),
                    CpsPlatformCodeEnum.ELEME.getCode(),
                    CpsPlatformCodeEnum.DOUYIN.getCode())) {
                CpsVendorConfig found = platformClientFactory.getVendorConfig(
                        CpsVendorCodeEnum.ZHETAOKE.getCode(), candidate);
                if (found != null) {
                    return found;
                }
            }
            return null;
        }
        return platformClientFactory.getVendorConfig(vendorClient.getVendorCode(), vendorClient.getPlatformCode());
    }

    private boolean requiresVendorConfig(CpsThirdPartyActivityVendorClient vendorClient) {
        return CpsVendorCodeEnum.DATAOKE.getCode().equalsIgnoreCase(vendorClient.getVendorCode())
                || CpsVendorCodeEnum.JUTUIKE.getCode().equalsIgnoreCase(vendorClient.getVendorCode())
                || CpsVendorCodeEnum.ZHETAOKE.getCode().equalsIgnoreCase(vendorClient.getVendorCode())
                || (CpsVendorCodeEnum.OFFICIAL.getCode().equalsIgnoreCase(vendorClient.getVendorCode())
                    && (CpsPlatformCodeEnum.JD.getCode().equalsIgnoreCase(vendorClient.getPlatformCode())
                    || CpsPlatformCodeEnum.TAOBAO.getCode().equalsIgnoreCase(vendorClient.getPlatformCode())));
    }
}
