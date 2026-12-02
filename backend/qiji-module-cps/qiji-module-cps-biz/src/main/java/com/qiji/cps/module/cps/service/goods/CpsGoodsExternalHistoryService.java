package com.qiji.cps.module.cps.service.goods;

import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsExternalHistoryRespVO;

/**
 * CPS 管理后台商品外部历史参考 Service。
 */
public interface CpsGoodsExternalHistoryService {

    /**
     * 获取商品外部历史参考数据（带配置开关、Redis 缓存与熔断静默降级）。
     *
     * @param platformCode 平台编码（如 taobao）
     * @param goodsId      商品ID
     * @param forceRefresh 是否跳过缓存强制刷新
     * @return 外部历史参考结果（永远安全返回，不向前端抛 500）
     */
    CpsGoodsExternalHistoryRespVO getExternalHistory(String platformCode, String goodsId, boolean forceRefresh);
}
