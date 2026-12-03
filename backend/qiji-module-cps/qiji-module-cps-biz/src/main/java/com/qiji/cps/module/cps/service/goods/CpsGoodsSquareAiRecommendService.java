package com.qiji.cps.module.cps.service.goods;

import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareAiRecommendRespVO;

/**
 * 商品广场 AI 个性化选品推荐服务（纯只读导购，支持规则降级）.
 */
public interface CpsGoodsSquareAiRecommendService {

    /**
     * 获取当前登录用户在目标平台/供应商下的推荐搜索词与推荐筛选配方.
     */
    CpsGoodsSquareAiRecommendRespVO getRecommendations(String platformCode, String vendorCode);

    /**
     * 当用户产生新搜索或转链时失效推荐缓存.
     */
    void evictUserCache(String platformCode);

}
