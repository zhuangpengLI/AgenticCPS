package com.qiji.cps.module.cps.client.history;

import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsExternalHistoryRespVO;

/**
 * 商品外部历史参考数据提供方抽象。
 *
 * <p>默认实现为好单库，后续可无缝扩展订单侠、慢慢买等正式 OpenAPI 实现。</p>
 */
public interface CpsGoodsExternalHistoryProvider {

    /**
     * 提供方编码（如 haodanku / dingdanxia）。
     */
    String getProviderCode();

    /**
     * 提供方中文展示名（如 好单库 / 订单侠）。
     */
    String getProviderName();

    /**
     * 是否支持指定电商平台。
     */
    boolean supportsPlatform(String platformCode);

    /**
     * 拉取外部历史参考数据（实现类必须自行做超时控制与异常处理，必要时抛受检/运行异常触发上层熔断）。
     */
    CpsGoodsExternalHistoryRespVO fetchHistory(String platformCode, String goodsId);
}
