package com.qiji.cps.module.cps.service.goods;

import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareInitialFeedReqVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareLinkReqVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareLinkRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareMetaItemRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareMetaRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareSearchReqVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareSearchRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsPlatformSearchConfigVO;
import jakarta.validation.Valid;

import java.util.List;

public interface CpsGoodsSquareService {

    CpsGoodsSquareMetaRespVO getMeta(String platformCode, String vendorCode);

    List<CpsGoodsSquareMetaItemRespVO> getHotKeywords(String platformCode, String vendorCode, Integer type);

    List<CpsGoodsSquareMetaItemRespVO> suggestKeywords(String platformCode, String vendorCode, String keyword, Integer type);

    CpsGoodsSquareSearchRespVO getInitialFeed(@Valid CpsGoodsSquareInitialFeedReqVO reqVO);

    CpsGoodsSquareSearchRespVO getVendorGoods(String sourceCode, String platformCode, String vendorCode, Integer pageSize);

    CpsGoodsSquareSearchRespVO getSelectionThemeGoods(String themeCode, Integer pageNo, Integer pageSize);

    CpsGoodsSquareSearchRespVO getSelectionThemeGoods(String themeCode, CpsGoodsSquareSearchReqVO reqVO);

    CpsGoodsSquareSearchRespVO searchGoods(@Valid CpsGoodsSquareSearchReqVO reqVO);

    CpsGoodsSquareSearchRespVO searchByImage(@Valid CpsGoodsSquareSearchReqVO reqVO);

    CpsGoodsSquareLinkRespVO generateLink(@Valid CpsGoodsSquareLinkReqVO reqVO);

    CpsPlatformSearchConfigVO getPlatformSearchConfig(String platformCode);

    CpsPlatformSearchConfigVO savePlatformSearchConfig(@Valid CpsPlatformSearchConfigVO reqVO);

}
