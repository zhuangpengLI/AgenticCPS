package com.qiji.cps.module.cps.controller.admin.goods;

import com.qiji.cps.framework.common.pojo.CommonResult;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsExternalHistoryRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSearchHistoryRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareAiRecommendRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareInitialFeedReqVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareLinkReqVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareLinkRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareMetaItemRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareMetaRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareSearchReqVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareSearchRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsPlatformSearchConfigVO;
import com.qiji.cps.module.cps.controller.admin.selection.vo.CpsGoodsPriceTrendRespVO;
import com.qiji.cps.module.cps.service.goods.CpsGoodsExternalHistoryService;
import com.qiji.cps.module.cps.service.goods.CpsGoodsSquareAiRecommendService;
import com.qiji.cps.module.cps.service.goods.CpsGoodsSquareSearchHistoryService;
import com.qiji.cps.module.cps.service.goods.CpsGoodsSquareService;
import com.qiji.cps.module.cps.service.selection.CpsSelectionThemeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.qiji.cps.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - CPS返利商品广场")
@RestController
@RequestMapping("/cps/goods-square")
@Validated
public class CpsGoodsSquareController {

    @Resource
    private CpsGoodsSquareService goodsSquareService;

    @Resource
    private CpsSelectionThemeService selectionThemeService;

    @Resource
    private CpsGoodsExternalHistoryService externalHistoryService;

    @Resource
    private CpsGoodsSquareSearchHistoryService searchHistoryService;

    @Resource
    private CpsGoodsSquareAiRecommendService aiRecommendService;

    @GetMapping("/meta")
    @Operation(summary = "获取返利商品广场选品元数据与能力矩阵")
    @PreAuthorize("@ss.hasPermission('cps:goods-square:query')")
    public CommonResult<CpsGoodsSquareMetaRespVO> getMeta(
            @RequestParam(value = "platformCode", required = false) String platformCode,
            @RequestParam(value = "vendorCode", required = false) String vendorCode) {
        return success(goodsSquareService.getMeta(platformCode, vendorCode));
    }

    @GetMapping("/initial-feed")
    @Operation(summary = "获取商品广场无关键词初始推荐流（来源明确透明）")
    @PreAuthorize("@ss.hasPermission('cps:goods-square:query')")
    public CommonResult<CpsGoodsSquareSearchRespVO> getInitialFeed(@Valid CpsGoodsSquareInitialFeedReqVO reqVO) {
        return success(goodsSquareService.getInitialFeed(reqVO));
    }

    @GetMapping("/hot-keywords")
    @Operation(summary = "获取商品广场热搜词（支持上游API与三级兜底）")
    @PreAuthorize("@ss.hasPermission('cps:goods-square:query')")
    public CommonResult<List<CpsGoodsSquareMetaItemRespVO>> getHotKeywords(
            @RequestParam(value = "platformCode", required = false, defaultValue = "taobao") String platformCode,
            @RequestParam(value = "vendorCode", required = false) String vendorCode,
            @RequestParam(value = "type", required = false, defaultValue = "1") Integer type) {
        return success(goodsSquareService.getHotKeywords(platformCode, vendorCode, type));
    }

    @GetMapping("/suggestions")
    @Operation(summary = "获取商品广场搜索联想词（无上游接口时自动降级本地匹配）")
    @PreAuthorize("@ss.hasPermission('cps:goods-square:query')")
    public CommonResult<List<CpsGoodsSquareMetaItemRespVO>> suggestKeywords(
            @RequestParam(value = "platformCode", required = false, defaultValue = "taobao") String platformCode,
            @RequestParam(value = "vendorCode", required = false) String vendorCode,
            @RequestParam("keyword") String keyword,
            @RequestParam(value = "type", required = false, defaultValue = "1") Integer type) {
        return success(goodsSquareService.suggestKeywords(platformCode, vendorCode, keyword, type));
    }

    @GetMapping("/vendor-goods")
    @Operation(summary = "获取供应商榜单商品")
    @PreAuthorize("@ss.hasPermission('cps:goods-square:query')")
    public CommonResult<CpsGoodsSquareSearchRespVO> getVendorGoods(
            @RequestParam("sourceCode") String sourceCode,
            @RequestParam(value = "platformCode", required = false, defaultValue = "taobao") String platformCode,
            @RequestParam(value = "vendorCode", required = false) String vendorCode,
            @RequestParam(value = "pageSize", required = false, defaultValue = "20") Integer pageSize) {
        return success(goodsSquareService.getVendorGoods(sourceCode, platformCode, vendorCode, pageSize));
    }

    @GetMapping("/selection-theme-goods")
    @Operation(summary = "获取选品库主题商品")
    @PreAuthorize("@ss.hasPermission('cps:goods-square:query')")
    public CommonResult<CpsGoodsSquareSearchRespVO> getSelectionThemeGoods(
            @RequestParam(value = "themeCode", required = false) String themeCode,
            CpsGoodsSquareSearchReqVO reqVO) {
        String effectiveThemeCode = StringUtils.hasText(themeCode)
                ? themeCode
                : (reqVO != null ? reqVO.getActivityTag() : null);
        return success(goodsSquareService.getSelectionThemeGoods(effectiveThemeCode, reqVO));
    }

    @GetMapping("/search")
    @Operation(summary = "主动搜索返利商品广场")
    @PreAuthorize("@ss.hasPermission('cps:goods-square:query')")
    public CommonResult<CpsGoodsSquareSearchRespVO> searchGoods(@Valid CpsGoodsSquareSearchReqVO reqVO) {
        return success(goodsSquareService.searchGoods(reqVO));
    }

    @PostMapping("/search-by-image")
    @Operation(summary = "图片搜商品")
    @PreAuthorize("@ss.hasPermission('cps:goods-square:query')")
    public CommonResult<CpsGoodsSquareSearchRespVO> searchByImage(@Valid @RequestBody CpsGoodsSquareSearchReqVO reqVO) {
        return success(goodsSquareService.searchByImage(reqVO));
    }

    @GetMapping("/search-history")
    @Operation(summary = "获取当前用户的最近搜索记录")
    @PreAuthorize("@ss.hasPermission('cps:goods-square:query')")
    public CommonResult<List<CpsGoodsSearchHistoryRespVO>> listSearchHistory(
            @RequestParam(value = "platformCode", required = false) String platformCode,
            @RequestParam(value = "limit", required = false, defaultValue = "12") Integer limit) {
        return success(searchHistoryService.listRecentHistory(platformCode, limit));
    }

    @DeleteMapping("/search-history/{id}")
    @Operation(summary = "删除单条搜索记录")
    @PreAuthorize("@ss.hasPermission('cps:goods-square:query')")
    public CommonResult<Boolean> deleteSearchHistory(@PathVariable("id") Long id) {
        searchHistoryService.deleteHistory(id);
        return success(true);
    }

    @DeleteMapping("/search-history/clear")
    @Operation(summary = "清空当前用户在指定平台的搜索记录")
    @PreAuthorize("@ss.hasPermission('cps:goods-square:query')")
    public CommonResult<Boolean> clearSearchHistory(
            @RequestParam(value = "platformCode", required = false) String platformCode) {
        searchHistoryService.clearHistory(platformCode);
        return success(true);
    }

    @GetMapping("/ai-recommendations")
    @Operation(summary = "获取 AI 个性化选品推荐词与筛选配方（纯只读导购，异步调用，支持规则降级）")
    @PreAuthorize("@ss.hasPermission('cps:goods-square:query')")
    public CommonResult<CpsGoodsSquareAiRecommendRespVO> getAiRecommendations(
            @RequestParam(value = "platformCode", required = false, defaultValue = "taobao") String platformCode,
            @RequestParam(value = "vendorCode", required = false) String vendorCode) {
        return success(aiRecommendService.getRecommendations(platformCode, vendorCode));
    }

    @GetMapping("/platform-search-config")
    @Operation(summary = "获取平台默认搜索与兜底配置")
    @PreAuthorize("@ss.hasPermission('cps:goods-square:query')")
    public CommonResult<CpsPlatformSearchConfigVO> getPlatformSearchConfig(
            @RequestParam(value = "platformCode", defaultValue = "taobao") String platformCode) {
        return success(goodsSquareService.getPlatformSearchConfig(platformCode));
    }

    @PutMapping("/platform-search-config")
    @Operation(summary = "保存平台默认搜索与兜底配置")
    @PreAuthorize("@ss.hasPermission('cps:platform:update')")
    public CommonResult<CpsPlatformSearchConfigVO> savePlatformSearchConfig(
            @Valid @RequestBody CpsPlatformSearchConfigVO reqVO) {
        return success(goodsSquareService.savePlatformSearchConfig(reqVO));
    }

    @PostMapping("/link")
    @Operation(summary = "生成商品推广链接")
    @PreAuthorize("@ss.hasPermission('cps:goods-square:link')")
    public CommonResult<CpsGoodsSquareLinkRespVO> generateLink(@Valid @RequestBody CpsGoodsSquareLinkReqVO reqVO) {
        return success(goodsSquareService.generateLink(reqVO));
    }

    @GetMapping("/price-trend")
    @Operation(summary = "获取商品价格趋势")
    @PreAuthorize("@ss.hasPermission('cps:goods-square:query')")
    public CommonResult<CpsGoodsPriceTrendRespVO> getPriceTrend(
            @RequestParam(value = "selectionItemId", required = false) Long selectionItemId,
            @RequestParam(value = "platformCode", required = false) String platformCode,
            @RequestParam(value = "goodsId", required = false) String goodsId) {
        return success(selectionThemeService.getGoodsPriceTrend(selectionItemId, platformCode, goodsId));
    }

    @GetMapping("/external-history")
    @Operation(summary = "获取商品外部历史参考（仅运营参考，带缓存与熔断降级）")
    @PreAuthorize("@ss.hasPermission('cps:goods-square:query')")
    public CommonResult<CpsGoodsExternalHistoryRespVO> getExternalHistory(
            @RequestParam("platformCode") String platformCode,
            @RequestParam("goodsId") String goodsId,
            @RequestParam(value = "forceRefresh", required = false, defaultValue = "false") Boolean forceRefresh) {
        return success(externalHistoryService.getExternalHistory(platformCode, goodsId, Boolean.TRUE.equals(forceRefresh)));
    }

}
