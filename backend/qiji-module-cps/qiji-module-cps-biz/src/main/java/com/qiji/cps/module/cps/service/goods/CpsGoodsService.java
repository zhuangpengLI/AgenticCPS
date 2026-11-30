package com.qiji.cps.module.cps.service.goods;

import com.qiji.cps.module.cps.client.dto.CpsGoodsItem;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSearchRequest;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSearchResult;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkResult;

import java.util.List;

/**
 * CPS 商品搜索与转链 Service 接口
 *
 * @author CPS System
 */
public interface CpsGoodsService {

    /**
     * 在指定平台搜索商品
     *
     * @param platformCode 平台编码
     * @param request      搜索请求
     * @return 搜索结果
     */
    CpsGoodsSearchResult searchGoods(String platformCode, CpsGoodsSearchRequest request);

    /**
     * 在指定平台搜索商品，可临时指定 API 供应商.
     *
     * @param platformCode 平台编码
     * @param request      搜索请求
     * @param vendorCode   API供应商编码；为空时使用平台默认供应商
     * @return 搜索结果
     */
    CpsGoodsSearchResult searchGoods(String platformCode, CpsGoodsSearchRequest request, String vendorCode);

    /**
     * 聚合多平台搜索（比价）
     * <p>在所有已启用平台中搜索关键词，合并结果并按券后价排序</p>
     *
     * @param request 搜索请求（keyword 必填）
     * @return 聚合商品列表（跨平台），按价格升序
     */
    List<CpsGoodsItem> searchGoodsAllPlatforms(CpsGoodsSearchRequest request);

    /**
     * 生成推广链接（转链）
     *
     * @param platformCode 平台编码
     * @param goodsId      商品ID
     * @param goodsSign    商品goodsSign（拼多多必填）
     * @param memberId     会员ID（用于订单归因）
     * @param adzoneId     推广位ID（优先使用，不传则用平台默认）
     * @return 推广链接结果
     */
    CpsPromotionLinkResult generatePromotionLink(String platformCode, String goodsId,
                                                  String goodsSign, Long memberId, String adzoneId);

    /**
     * 生成推广链接（转链），可临时指定 API 供应商.
     *
     * @param platformCode 平台编码
     * @param goodsId      商品ID
     * @param goodsSign    商品goodsSign（拼多多必填）
     * @param memberId     会员ID（用于订单归因）
     * @param adzoneId     推广位ID（优先使用，不传则用平台默认）
     * @param vendorCode   API供应商编码；为空时使用平台默认供应商
     * @return 推广链接结果
     */
    CpsPromotionLinkResult generatePromotionLink(String platformCode, String goodsId,
                                                  String goodsSign, Long memberId, String adzoneId,
                                                  String vendorCode);

    /**
     * 生成推广链接，并向支持万能转链的供应商保留用户提交的完整原文.
     */
    CpsPromotionLinkResult generatePromotionLink(String platformCode, String goodsId,
                                                  String goodsSign, Long memberId, String adzoneId,
                                                  String vendorCode, String originalContent);

    /**
     * 生成推广链接，并向内部工具调用方传播经过清理的供应商拒绝详情。
     */
    CpsPromotionLinkResult generatePromotionLinkWithFailureDetail(String platformCode, String goodsId,
                                                                  String goodsSign, Long memberId,
                                                                  String adzoneId, String vendorCode);

    /**
     * 解析最终使用的推广位 ID.
     *
     * @param platformCode 平台编码
     * @param memberId     会员ID
     * @param adzoneId     请求指定推广位ID
     * @return 实际推广位ID
     */
    String resolvePromotionAdzoneId(String platformCode, Long memberId, String adzoneId);

    /**
     * 在指定供应商上下文中解析最终使用的推广位 ID.
     *
     * @param platformCode 平台编码
     * @param memberId     会员ID
     * @param adzoneId     请求指定推广位ID
     * @param vendorCode   供应商编码；为空时使用平台激活供应商
     * @return 实际推广位ID
     */
    default String resolvePromotionAdzoneId(String platformCode, Long memberId, String adzoneId, String vendorCode) {
        return resolvePromotionAdzoneId(platformCode, memberId, adzoneId);
    }

}
