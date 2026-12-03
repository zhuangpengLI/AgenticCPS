package com.qiji.cps.module.cps.service.goods;

import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSearchHistoryRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareSearchReqVO;

import java.util.List;

/**
 * 商品广场搜索历史服务（严格按当前安全上下文用户隔离）.
 */
public interface CpsGoodsSquareSearchHistoryService {

    /**
     * 记录当前登录用户的主动搜索行为（空词自动忽略，异常不阻断主搜索）.
     */
    void recordSearch(CpsGoodsSquareSearchReqVO reqVO, String actualVendorCode, int resultCount);

    /**
     * 当用户转链成功时，回标近期匹配搜索词为已转化（提升后续推荐权重）.
     */
    void markConverted(String platformCode, String titleOrGoodsId);

    /**
     * 获取当前登录用户的最近搜索历史.
     */
    List<CpsGoodsSearchHistoryRespVO> listRecentHistory(String platformCode, Integer limit);

    /**
     * 删除单条搜索历史（仅允许删除当前登录用户自己的记录）.
     */
    void deleteHistory(Long id);

    /**
     * 清空当前登录用户在指定平台的搜索历史（platformCode 为空则清空全部平台）.
     */
    void clearHistory(String platformCode);

    /**
     * 查询当前租户指定平台近 N 天的高频搜索词（用于热搜词三级兜底）.
     */
    List<String> findPlatformTrendingKeywords(String platformCode, int days, int limit);

    /**
     * 按前缀匹配当前登录用户的历史搜索词（用于无上游联想接口时的本地适配）.
     */
    List<String> matchUserHistorySuggestions(String platformCode, String keyword, int limit);

}
