package com.qiji.cps.module.cps.service.goods;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qiji.cps.framework.security.core.util.SecurityFrameworkUtils;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSearchHistoryRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareSearchReqVO;
import com.qiji.cps.module.cps.dal.dataobject.goods.CpsGoodsSearchHistoryDO;
import com.qiji.cps.module.cps.dal.mysql.goods.CpsGoodsSearchHistoryMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 商品广场搜索历史服务实现.
 */
@Slf4j
@Service
public class CpsGoodsSquareSearchHistoryServiceImpl implements CpsGoodsSquareSearchHistoryService {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final int MAX_KEYWORD_LENGTH = 120;

    @Autowired(required = false)
    private CpsGoodsSearchHistoryMapper searchHistoryMapper;

    @Override
    public void recordSearch(CpsGoodsSquareSearchReqVO reqVO, String actualVendorCode, int resultCount) {
        if (searchHistoryMapper == null || reqVO == null || !StringUtils.hasText(reqVO.getKeyword())) {
            return;
        }
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        if (userId == null) {
            return;
        }
        String keyword = reqVO.getKeyword().trim();
        if (keyword.length() > MAX_KEYWORD_LENGTH) {
            keyword = keyword.substring(0, MAX_KEYWORD_LENGTH);
        }
        String platformCode = StringUtils.hasText(reqVO.getPlatformCode())
                ? reqVO.getPlatformCode().trim().toLowerCase(Locale.ROOT) : "taobao";
        try {
            CpsGoodsSearchHistoryDO existing = searchHistoryMapper.selectByUserPlatformKeyword(userId, platformCode, keyword);
            String filterJson = buildFilterSnapshotJson(reqVO);
            LocalDateTime now = LocalDateTime.now();
            if (existing != null) {
                existing.setVendorCode(actualVendorCode);
                existing.setSearchMode(StringUtils.hasText(reqVO.getSearchMode()) ? reqVO.getSearchMode() : "keyword");
                existing.setSearchField(StringUtils.hasText(reqVO.getSearchField()) ? reqVO.getSearchField() : "title");
                existing.setFilterSnapshotJson(filterJson);
                existing.setResultCount(Math.max(0, resultCount));
                existing.setSearchCount((existing.getSearchCount() == null ? 0 : existing.getSearchCount()) + 1);
                existing.setLastSearchTime(now);
                searchHistoryMapper.updateById(existing);
            } else {
                CpsGoodsSearchHistoryDO record = CpsGoodsSearchHistoryDO.builder()
                        .userId(userId)
                        .platformCode(platformCode)
                        .vendorCode(actualVendorCode)
                        .keyword(keyword)
                        .searchMode(StringUtils.hasText(reqVO.getSearchMode()) ? reqVO.getSearchMode() : "keyword")
                        .searchField(StringUtils.hasText(reqVO.getSearchField()) ? reqVO.getSearchField() : "title")
                        .filterSnapshotJson(filterJson)
                        .resultCount(Math.max(0, resultCount))
                        .hasClickOrTransfer(0)
                        .searchCount(1)
                        .lastSearchTime(now)
                        .build();
                searchHistoryMapper.insert(record);
            }
        } catch (Exception e) {
            log.debug("[goods-square] 记录搜索历史失败（已忽略，不影响主搜索）: {}", e.getMessage());
        }
    }

    @Override
    public void markConverted(String platformCode, String titleOrGoodsId) {
        if (searchHistoryMapper == null || !StringUtils.hasText(titleOrGoodsId)) {
            return;
        }
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        if (userId == null) {
            return;
        }
        try {
            List<CpsGoodsSearchHistoryDO> recent = searchHistoryMapper.selectRecentByUser(userId, platformCode, 10);
            String target = titleOrGoodsId.toLowerCase(Locale.ROOT);
            for (CpsGoodsSearchHistoryDO item : recent) {
                if (item.getKeyword() != null && target.contains(item.getKeyword().toLowerCase(Locale.ROOT))) {
                    if (!Integer.valueOf(1).equals(item.getHasClickOrTransfer())) {
                        item.setHasClickOrTransfer(1);
                        searchHistoryMapper.updateById(item);
                    }
                    break;
                }
            }
        } catch (Exception e) {
            log.debug("[goods-square] 回标搜索转化失败: {}", e.getMessage());
        }
    }

    @Override
    public List<CpsGoodsSearchHistoryRespVO> listRecentHistory(String platformCode, Integer limit) {
        if (searchHistoryMapper == null) {
            return Collections.emptyList();
        }
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        if (userId == null) {
            return Collections.emptyList();
        }
        int effectiveLimit = limit == null ? 12 : Math.max(1, Math.min(limit, 30));
        try {
            List<CpsGoodsSearchHistoryDO> rows = searchHistoryMapper.selectRecentByUser(userId, platformCode, effectiveLimit);
            return rows.stream().map(row -> CpsGoodsSearchHistoryRespVO.builder()
                    .id(row.getId())
                    .platformCode(row.getPlatformCode())
                    .vendorCode(row.getVendorCode())
                    .keyword(row.getKeyword())
                    .searchMode(row.getSearchMode())
                    .searchField(row.getSearchField())
                    .resultCount(row.getResultCount())
                    .searchCount(row.getSearchCount())
                    .hasClickOrTransfer(Integer.valueOf(1).equals(row.getHasClickOrTransfer()))
                    .lastSearchTime(row.getLastSearchTime())
                    .build()).toList();
        } catch (Exception e) {
            log.debug("[goods-square] 查询搜索历史失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public void deleteHistory(Long id) {
        if (searchHistoryMapper == null || id == null) {
            return;
        }
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        if (userId == null) {
            return;
        }
        searchHistoryMapper.deleteByIdAndUserId(id, userId);
    }

    @Override
    public void clearHistory(String platformCode) {
        if (searchHistoryMapper == null) {
            return;
        }
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        if (userId == null) {
            return;
        }
        searchHistoryMapper.deleteByUserAndPlatform(userId, platformCode);
    }

    @Override
    public List<String> findPlatformTrendingKeywords(String platformCode, int days, int limit) {
        if (searchHistoryMapper == null) {
            return Collections.emptyList();
        }
        try {
            LocalDateTime since = LocalDateTime.now().minusDays(Math.max(1, days));
            List<CpsGoodsSearchHistoryDO> rows = searchHistoryMapper.selectRecentByPlatform(platformCode, since, limit * 2);
            return rows.stream()
                    .map(CpsGoodsSearchHistoryDO::getKeyword)
                    .filter(kw -> StringUtils.hasText(kw) && kw.length() <= 20 && !kw.matches("^\\d{6,}$") && !kw.contains("http"))
                    .distinct()
                    .limit(limit)
                    .toList();
        } catch (Exception e) {
            log.debug("[goods-square] 查询平台近期热词失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public List<String> matchUserHistorySuggestions(String platformCode, String keyword, int limit) {
        if (searchHistoryMapper == null || !StringUtils.hasText(keyword)) {
            return Collections.emptyList();
        }
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        if (userId == null) {
            return Collections.emptyList();
        }
        String q = keyword.trim().toLowerCase(Locale.ROOT);
        try {
            List<CpsGoodsSearchHistoryDO> recent = searchHistoryMapper.selectRecentByUser(userId, platformCode, 30);
            return recent.stream()
                    .map(CpsGoodsSearchHistoryDO::getKeyword)
                    .filter(StringUtils::hasText)
                    .filter(kw -> kw.toLowerCase(Locale.ROOT).contains(q) && !kw.equalsIgnoreCase(keyword.trim()))
                    .distinct()
                    .limit(limit)
                    .toList();
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
    }

    private String buildFilterSnapshotJson(CpsGoodsSquareSearchReqVO reqVO) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        putIfNotNull(snapshot, "priceLowerLimit", reqVO.getPriceLowerLimit());
        putIfNotNull(snapshot, "priceUpperLimit", reqVO.getPriceUpperLimit());
        putIfNotNull(snapshot, "hasCoupon", reqVO.getHasCoupon());
        putIfNotNull(snapshot, "minCommissionRate", reqVO.getMinCommissionRate());
        putIfNotNull(snapshot, "categoryId", reqVO.getCategoryId());
        putIfNotNull(snapshot, "sortType", reqVO.getSortType());
        if (Boolean.TRUE.equals(reqVO.getTmallOnly())) {
            snapshot.put("tmallOnly", true);
        }
        if (Boolean.TRUE.equals(reqVO.getBrandOnly())) {
            snapshot.put("brandOnly", true);
        }
        if (snapshot.isEmpty()) {
            return null;
        }
        try {
            String json = OBJECT_MAPPER.writeValueAsString(snapshot);
            return json.length() > 1000 ? json.substring(0, 1000) : json;
        } catch (Exception ignored) {
            return null;
        }
    }

    private void putIfNotNull(Map<String, Object> map, String key, Object value) {
        if (value != null) {
            map.put(key, value);
        }
    }

}
