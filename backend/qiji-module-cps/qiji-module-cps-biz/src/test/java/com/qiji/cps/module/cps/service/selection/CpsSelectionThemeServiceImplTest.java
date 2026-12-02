package com.qiji.cps.module.cps.service.selection;

import com.qiji.cps.framework.common.exception.ServiceException;
import com.qiji.cps.framework.common.pojo.PageResult;
import com.qiji.cps.module.cps.client.CpsPlatformClientFactory;
import com.qiji.cps.module.cps.client.dataoke.DtkActivityVendorClient;
import com.qiji.cps.module.cps.client.dataoke.DtkSelectionLibraryClient;
import com.qiji.cps.module.cps.client.dto.CpsThirdPartyActivity;
import com.qiji.cps.module.cps.client.dto.CpsThirdPartyPage;
import com.qiji.cps.module.cps.client.dto.CpsVendorConfig;
import com.qiji.cps.module.cps.client.haodanku.activity.HaodankuActivityVendorClient;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareGoodsRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareSearchReqVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareSearchRespVO;
import com.qiji.cps.module.cps.controller.admin.selection.vo.CpsSelectionThemeItemImportReqVO;
import com.qiji.cps.module.cps.controller.admin.selection.vo.CpsSelectionAiReviewReqVO;
import com.qiji.cps.module.cps.dal.dataobject.selection.CpsSelectionAiReviewDO;
import com.qiji.cps.module.cps.controller.admin.selection.vo.CpsSelectionThemeItemPageReqVO;
import com.qiji.cps.module.cps.controller.admin.selection.vo.CpsSelectionThemeItemSortReqVO;
import com.qiji.cps.module.cps.controller.admin.selection.vo.CpsSelectionThemePageReqVO;
import com.qiji.cps.module.cps.controller.admin.selection.vo.CpsSelectionThemeSaveReqVO;
import com.qiji.cps.module.cps.controller.admin.selection.vo.CpsSelectionThemeStatsRespVO;
import com.qiji.cps.module.cps.controller.admin.selection.vo.CpsSelectionThemeSyncReqVO;
import com.qiji.cps.module.cps.controller.admin.selection.vo.CpsSelectionThemeVendorPullReqVO;
import com.qiji.cps.module.cps.dal.dataobject.selection.CpsSelectionThemeDO;
import com.qiji.cps.module.cps.dal.dataobject.selection.CpsSelectionThemeItemDO;
import com.qiji.cps.module.cps.dal.mysql.selection.CpsSelectionThemeItemMapper;
import com.qiji.cps.module.cps.dal.mysql.selection.CpsSelectionAiReviewMapper;
import com.qiji.cps.module.cps.dal.mysql.selection.CpsSelectionThemeMapper;
import com.qiji.cps.module.cps.service.goods.CpsGoodsSquareService;
import com.qiji.cps.module.cps.dal.dataobject.goods.CpsGoodsPriceSnapshotDO;
import com.qiji.cps.module.cps.dal.mysql.goods.CpsGoodsPriceSnapshotMapper;
import com.qiji.cps.module.cps.controller.admin.selection.vo.CpsSelectionThemeItemPriceTrackReqVO;
import com.qiji.cps.module.cps.controller.admin.selection.vo.CpsSelectionThemeItemPriceTrackBatchReqVO;
import com.qiji.cps.module.cps.controller.admin.selection.vo.CpsGoodsPricePointVO;
import com.qiji.cps.module.cps.controller.admin.selection.vo.CpsGoodsPriceTrendRespVO;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CpsSelectionThemeServiceImplTest {

    @InjectMocks
    private CpsSelectionThemeServiceImpl service;

    @Mock
    private CpsSelectionThemeMapper themeMapper;

    @Mock
    private CpsSelectionThemeItemMapper itemMapper;

    @Mock
    private CpsGoodsPriceSnapshotMapper priceSnapshotMapper;

    @Mock
    private CpsSelectionAiReviewMapper aiReviewMapper;

    @Mock
    private CpsGoodsSquareService goodsSquareService;

    @Mock
    private CpsSelectionAiRecommendService aiRecommendService;

    @Mock
    private DtkActivityVendorClient dtkActivityVendorClient;

    @Mock
    private DtkSelectionLibraryClient dtkSelectionLibraryClient;

    @Mock
    private HaodankuActivityVendorClient haodankuActivityVendorClient;

    @Mock
    private CpsPlatformClientFactory platformClientFactory;

    @Test
    @DisplayName("createTheme - 主题编码租户内唯一并默认草稿")
    void createTheme_savesDraftThemeWithUniqueCode() {
        CpsSelectionThemeSaveReqVO reqVO = buildThemeReq();
        when(themeMapper.selectByThemeCode("618_PRE")).thenReturn(null);
        when(themeMapper.insert(any(CpsSelectionThemeDO.class))).thenAnswer(invocation -> {
            CpsSelectionThemeDO theme = invocation.getArgument(0);
            theme.setId(100L);
            return 1;
        });

        Long id = service.createTheme(reqVO);

        ArgumentCaptor<CpsSelectionThemeDO> captor = ArgumentCaptor.forClass(CpsSelectionThemeDO.class);
        verify(themeMapper).insert(captor.capture());
        assertEquals(100L, id);
        assertEquals("618_PRE", captor.getValue().getThemeCode());
        assertEquals(CpsSelectionConstants.ThemeStatus.DRAFT, captor.getValue().getStatus());
        assertEquals(1, captor.getValue().getGoodsSquareVisible());
        assertEquals("{\"keywords\":[\"防晒霜\"]}", captor.getValue().getRuleJson());
    }

    @Test
    @DisplayName("createTheme - 重复主题编码拒绝保存")
    void createTheme_rejectsDuplicateCode() {
        CpsSelectionThemeSaveReqVO reqVO = buildThemeReq();
        when(themeMapper.selectByThemeCode("618_PRE")).thenReturn(CpsSelectionThemeDO.builder().id(1L).build());

        assertThrows(ServiceException.class, () -> service.createTheme(reqVO));

        verify(themeMapper, never()).insert(any(CpsSelectionThemeDO.class));
    }

    @Test
    @DisplayName("getThemeStats - 按当前筛选统计全量主题状态")
    void getThemeStats_countsAllMatchingThemesByStatus() {
        CpsSelectionThemePageReqVO reqVO = new CpsSelectionThemePageReqVO();
        reqVO.setVendorCode("dataoke");
        reqVO.setStatus(CpsSelectionConstants.ThemeStatus.PUBLISHED);
        when(themeMapper.countByStatus(reqVO, null)).thenReturn(88L);
        when(themeMapper.countByStatus(reqVO, CpsSelectionConstants.ThemeStatus.PUBLISHED)).thenReturn(88L);
        when(themeMapper.countByStatus(reqVO, CpsSelectionConstants.ThemeStatus.DRAFT)).thenReturn(0L);
        when(themeMapper.countByStatus(reqVO, CpsSelectionConstants.ThemeStatus.OFFLINE)).thenReturn(0L);

        CpsSelectionThemeStatsRespVO stats = service.getThemeStats(reqVO);

        assertEquals(88L, stats.getTotal());
        assertEquals(88L, stats.getPublished());
        assertEquals(0L, stats.getDraft());
        assertEquals(0L, stats.getOffline());
    }

    @Test
    @DisplayName("deleteThemeList - 批量删除主题时逐个校验存在")
    void deleteThemeList_validatesAndDeletesEachTheme() {
        when(themeMapper.selectById(100L)).thenReturn(CpsSelectionThemeDO.builder().id(100L).build());
        when(themeMapper.selectById(200L)).thenReturn(CpsSelectionThemeDO.builder().id(200L).build());

        service.deleteThemeList(List.of(100L, 200L));

        verify(themeMapper).deleteById(100L);
        verify(themeMapper).deleteById(200L);
    }

    @Test
    @DisplayName("getItemPage - 商品快照按主题分页查询")
    void getItemPage_returnsPagedSnapshotsForTheme() {
        CpsSelectionThemeItemPageReqVO reqVO = new CpsSelectionThemeItemPageReqVO();
        reqVO.setThemeId(100L);
        reqVO.setPageNo(2);
        reqVO.setPageSize(8);
        PageResult<CpsSelectionThemeItemDO> pageResult = new PageResult<>(
                List.of(CpsSelectionThemeItemDO.builder().id(11L).themeId(100L).build()), 21L);
        when(themeMapper.selectById(100L)).thenReturn(CpsSelectionThemeDO.builder().id(100L).build());
        when(itemMapper.selectPage(reqVO)).thenReturn(pageResult);

        PageResult<CpsSelectionThemeItemDO> result = service.getItemPage(reqVO);

        assertEquals(21L, result.getTotal());
        assertEquals(11L, result.getList().get(0).getId());
        verify(itemMapper).selectPage(reqVO);
    }

    @Test
    @DisplayName("publishTheme - 只有存在启用商品快照时才允许发布")
    void publishTheme_requiresEnabledSnapshotItems() {
        when(themeMapper.selectById(100L)).thenReturn(CpsSelectionThemeDO.builder()
                .id(100L)
                .themeCode("618_PRE")
                .status(CpsSelectionConstants.ThemeStatus.DRAFT)
                .build());
        when(itemMapper.selectEnabledListByThemeId(100L)).thenReturn(List.of(
                CpsSelectionThemeItemDO.builder().id(1L).status(CpsSelectionConstants.ItemStatus.ENABLED).build()));

        service.publishTheme(100L);

        ArgumentCaptor<CpsSelectionThemeDO> captor = ArgumentCaptor.forClass(CpsSelectionThemeDO.class);
        verify(themeMapper).updateById(captor.capture());
        assertEquals(100L, captor.getValue().getId());
        assertEquals(CpsSelectionConstants.ThemeStatus.PUBLISHED, captor.getValue().getStatus());
    }

    @Test
    @DisplayName("updateTheme - 草稿编辑时可改为已发布并复用发布校验")
    void updateTheme_allowsDraftToPublishedWhenEnabledItemsExist() {
        when(themeMapper.selectById(100L)).thenReturn(CpsSelectionThemeDO.builder()
                .id(100L)
                .themeCode("618_PRE")
                .status(CpsSelectionConstants.ThemeStatus.DRAFT)
                .build());
        when(itemMapper.selectEnabledListByThemeId(100L)).thenReturn(List.of(
                CpsSelectionThemeItemDO.builder().id(1L).status(CpsSelectionConstants.ItemStatus.ENABLED).build()));
        CpsSelectionThemeSaveReqVO reqVO = buildThemeReq();
        reqVO.setId(100L);
        reqVO.setThemeName("618抢先购精选");
        reqVO.setStatus(CpsSelectionConstants.ThemeStatus.PUBLISHED);

        service.updateTheme(reqVO);

        ArgumentCaptor<CpsSelectionThemeDO> captor = ArgumentCaptor.forClass(CpsSelectionThemeDO.class);
        verify(themeMapper).updateById(captor.capture());
        assertEquals(100L, captor.getValue().getId());
        assertEquals("618抢先购精选", captor.getValue().getThemeName());
        assertEquals(CpsSelectionConstants.ThemeStatus.PUBLISHED, captor.getValue().getStatus());
    }

    @Test
    @DisplayName("updateTheme - 可关闭返利商品广场展示")
    void updateTheme_canDisableGoodsSquareVisible() {
        when(themeMapper.selectById(100L)).thenReturn(CpsSelectionThemeDO.builder()
                .id(100L)
                .themeCode("618_PRE")
                .status(CpsSelectionConstants.ThemeStatus.DRAFT)
                .goodsSquareVisible(1)
                .build());
        CpsSelectionThemeSaveReqVO reqVO = buildThemeReq();
        reqVO.setId(100L);
        reqVO.setGoodsSquareVisible(0);

        service.updateTheme(reqVO);

        ArgumentCaptor<CpsSelectionThemeDO> captor = ArgumentCaptor.forClass(CpsSelectionThemeDO.class);
        verify(themeMapper).updateById(captor.capture());
        assertEquals(100L, captor.getValue().getId());
        assertEquals(0, captor.getValue().getGoodsSquareVisible());
    }

    @Test
    @DisplayName("importItems - 以主题+平台+供应商+商品ID+goodsSign 去重更新快照")
    void importItems_upsertsByThemeAndGoodsIdentity() {
        when(themeMapper.selectById(100L)).thenReturn(CpsSelectionThemeDO.builder().id(100L).build());
        when(itemMapper.selectOneByUnique(100L, "pdd", "haodanku", "goods-1", "sign-1"))
                .thenReturn(CpsSelectionThemeItemDO.builder().id(9L).build());

        CpsSelectionThemeItemImportReqVO reqVO = new CpsSelectionThemeItemImportReqVO();
        reqVO.setThemeId(100L);
        reqVO.setSourceType(CpsSelectionConstants.SourceType.MANUAL);
        reqVO.setItems(List.of(buildImportItem("pdd", "goods-1", "sign-1")));

        int count = service.importItems(reqVO);

        assertEquals(1, count);
        ArgumentCaptor<CpsSelectionThemeItemDO> captor = ArgumentCaptor.forClass(CpsSelectionThemeItemDO.class);
        verify(itemMapper).updateById(captor.capture());
        assertEquals(9L, captor.getValue().getId());
        assertEquals("goods-1", captor.getValue().getGoodsId());
        assertEquals(CpsSelectionConstants.SourceType.MANUAL, captor.getValue().getSourceType());
    }

    @Test
    @DisplayName("vendorPull - 主题规则转换为商品广场搜索并写入供应商快照")
    void vendorPull_searchesGoodsSquareAndImportsSnapshots() {
        when(themeMapper.selectById(100L)).thenReturn(CpsSelectionThemeDO.builder()
                .id(100L)
                .themeCode("618_PRE")
                .themeName("618预售")
                .platformCodes("taobao")
                .vendorCode("dataoke")
                .ruleJson("{\"keywords\":[\"防晒霜\"],\"minCommissionRate\":20,\"pullCount\":2,\"onlyCoupon\":true}")
                .build());
        when(goodsSquareService.searchGoods(any())).thenReturn(CpsGoodsSquareSearchRespVO.builder()
                .list(List.of(buildPulledGoods("taobao", "goods-1"), buildPulledGoods("taobao", "goods-2")))
                .total(2L)
                .build());

        CpsSelectionThemeVendorPullReqVO reqVO = new CpsSelectionThemeVendorPullReqVO();
        reqVO.setThemeId(100L);
        var result = service.vendorPull(reqVO);

        assertEquals(2, result.getImportedCount());
        ArgumentCaptor<com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareSearchReqVO> searchCaptor =
                ArgumentCaptor.forClass(com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareSearchReqVO.class);
        verify(goodsSquareService).searchGoods(searchCaptor.capture());
        assertEquals("防晒霜", searchCaptor.getValue().getKeyword());
        assertEquals("taobao", searchCaptor.getValue().getPlatformCode());
        assertEquals("dataoke", searchCaptor.getValue().getVendorCode());
        assertEquals(new BigDecimal("20"), searchCaptor.getValue().getMinCommissionRate());
        assertEquals(1, searchCaptor.getValue().getHasCoupon());
        verify(itemMapper, times(2)).insert(any(CpsSelectionThemeItemDO.class));
    }

    @Test
    @DisplayName("vendorPull - 活动标题搜索为空时提炼商品词并放宽条件重试")
    void vendorPull_fallsBackToDerivedGoodsKeywordsWhenActivityTitleReturnsEmpty() {
        when(themeMapper.selectById(100L)).thenReturn(CpsSelectionThemeDO.builder()
                .id(100L)
                .themeCode("DTK_GLOBAL")
                .themeName("天猫国际自营优惠福利攻略")
                .platformCodes("taobao")
                .vendorCode("dataoke")
                .ruleJson("{\"keywords\":[\"天猫国际自营优惠福利攻略\"],\"pullCount\":2,\"onlyCoupon\":true}")
                .build());
        when(goodsSquareService.searchGoods(any()))
                .thenReturn(CpsGoodsSquareSearchRespVO.builder().list(List.of()).total(0L).build())
                .thenReturn(CpsGoodsSquareSearchRespVO.builder().list(List.of()).total(0L).build())
                .thenReturn(CpsGoodsSquareSearchRespVO.builder()
                        .list(List.of(buildPulledGoods("taobao", "import-goods-1")))
                        .total(1L)
                        .build());

        CpsSelectionThemeVendorPullReqVO reqVO = new CpsSelectionThemeVendorPullReqVO();
        reqVO.setThemeId(100L);
        var result = service.vendorPull(reqVO);

        assertEquals(1, result.getImportedCount());
        ArgumentCaptor<CpsGoodsSquareSearchReqVO> searchCaptor =
                ArgumentCaptor.forClass(CpsGoodsSquareSearchReqVO.class);
        verify(goodsSquareService, times(3)).searchGoods(searchCaptor.capture());
        assertEquals("天猫国际自营优惠福利攻略", searchCaptor.getAllValues().get(0).getKeyword());
        assertEquals(1, searchCaptor.getAllValues().get(0).getHasCoupon());
        assertEquals("天猫国际", searchCaptor.getAllValues().get(1).getKeyword());
        assertNull(searchCaptor.getAllValues().get(1).getHasCoupon());
        assertEquals("进口", searchCaptor.getAllValues().get(2).getKeyword());
        assertNull(searchCaptor.getAllValues().get(2).getActivityTag());
        verify(itemMapper).insert(any(CpsSelectionThemeItemDO.class));
    }

    @Test
    @DisplayName("syncDataokeThemes - 按选品库清单同步大淘客主题并通过主题商品接口拉快照")
    void syncDataokeThemes_upsertsThemesAndImportsGoodsSnapshots() {
        when(platformClientFactory.getVendorConfig("dataoke", "taobao")).thenReturn(CpsVendorConfig.builder()
                .vendorCode("dataoke")
                .platformCode("taobao")
                .appKey("app-key")
                .appSecret("app-secret")
                .apiBaseUrl("https://openapi.dataoke.com/api")
                .build());
        when(dtkSelectionLibraryClient.fetchThemes(any(), any(), any())).thenReturn(CpsThirdPartyPage.<CpsThirdPartyActivity>builder()
                .list(List.of(
                        CpsThirdPartyActivity.builder()
                                .sourceType("dataoke")
                                .externalActivityId("dtk:scene_pallet:2")
                                .activityName("爆品商品_淘金币玩法")
                                .activityType("爆品商品")
                                .platformCode("taobao")
                                .mainPic("https://img.example/coin.png")
                                .shortDesc("大淘客爆品商品清单")
                                .promotionCount(2)
                                .tagText("爆品商品")
                                .searchKeyword("淘金币玩法")
                                .extraFields(java.util.Map.of(
                                        "vendorThemeSource", "SCENE_PALLET",
                                        "externalThemeId", "2",
                                        "externalThemeName", "淘金币玩法",
                                        "themeListUrl", "/open-api/scene-pallet",
                                        "themeListParams", java.util.Map.of("version", "v1.0.0"),
                                        "goodsListUrl", "/open-api/goods/scene-pallet",
                                        "goodsListParams", java.util.Map.of("version", "v1.0.0", "id", 2, "sortType", 4)
                                ))
                                .build(),
                        CpsThirdPartyActivity.builder()
                                .sourceType("dataoke")
                                .externalActivityId("dtk:scene_pallet:3")
                                .activityName("爆品商品_红包签到")
                                .activityType("爆品商品")
                                .platformCode("taobao")
                                .searchKeyword("红包签到")
                                .extraFields(java.util.Map.of(
                                        "vendorThemeSource", "SCENE_PALLET",
                                        "externalThemeId", "3",
                                        "externalThemeName", "红包签到",
                                        "themeListUrl", "/open-api/scene-pallet",
                                        "themeListParams", java.util.Map.of("version", "v1.0.0"),
                                        "goodsListUrl", "/open-api/goods/scene-pallet",
                                        "goodsListParams", java.util.Map.of("version", "v1.0.0", "id", 3, "sortType", 4)
                                ))
                                .build()))
                .total(2L)
                .pageNo(1)
                .pageSize(20)
                .build());
        when(themeMapper.selectByThemeCode("DTK_SCENE_PALLET_2")).thenReturn(null);
        when(themeMapper.insert(any(CpsSelectionThemeDO.class))).thenAnswer(invocation -> {
            CpsSelectionThemeDO theme = invocation.getArgument(0);
            theme.setId(100L);
            return 1;
        });
        when(themeMapper.selectByThemeCode("DTK_SCENE_PALLET_3")).thenReturn(CpsSelectionThemeDO.builder()
                .id(200L)
                .themeCode("DTK_SCENE_PALLET_3")
                .status(CpsSelectionConstants.ThemeStatus.DRAFT)
                .goodsSquareVisible(0)
                .build());
        when(dtkSelectionLibraryClient.fetchThemeGoods(any(), eq(1), any()))
                .thenReturn(List.of(buildPulledGoods("taobao", "goods-1")))
                .thenReturn(List.of(buildPulledGoods("taobao", "goods-2")));

        CpsSelectionThemeSyncReqVO reqVO = new CpsSelectionThemeSyncReqVO();
        reqVO.setSourceCode("SCENE_PALLET");
        reqVO.setThemeNamePrefix("爆品商品");
        reqVO.setSyncGoods(true);
        reqVO.setGoodsPullCount(1);
        var result = service.syncDataokeThemes(reqVO);

        assertEquals(2, result.getPulledCount());
        assertEquals(2, result.getImportedCount());
        ArgumentCaptor<CpsSelectionThemeDO> insertCaptor = ArgumentCaptor.forClass(CpsSelectionThemeDO.class);
        verify(themeMapper).insert(insertCaptor.capture());
        assertEquals("DTK_SCENE_PALLET_2", insertCaptor.getValue().getThemeCode());
        assertEquals("爆品商品_淘金币玩法", insertCaptor.getValue().getThemeName());
        assertEquals("VENDOR_COLUMN", insertCaptor.getValue().getThemeType());
        assertEquals("dataoke", insertCaptor.getValue().getVendorCode());
        assertEquals(CpsSelectionConstants.ThemeStatus.PUBLISHED, insertCaptor.getValue().getStatus());
        assertEquals(1, insertCaptor.getValue().getGoodsSquareVisible());
        assertEquals(true, insertCaptor.getValue().getRuleJson().contains("/open-api/goods/scene-pallet"));
        assertEquals(true, insertCaptor.getValue().getRuleJson().contains("\"id\":2"));
        ArgumentCaptor<CpsSelectionThemeDO> updateCaptor = ArgumentCaptor.forClass(CpsSelectionThemeDO.class);
        verify(themeMapper, times(5)).updateById(updateCaptor.capture());
        CpsSelectionThemeDO syncedExistingTheme = updateCaptor.getAllValues().stream()
                .filter(item -> Long.valueOf(200L).equals(item.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(CpsSelectionConstants.ThemeStatus.PUBLISHED, syncedExistingTheme.getStatus());
        assertEquals(0, syncedExistingTheme.getGoodsSquareVisible());
        verify(itemMapper, times(2)).insert(any(CpsSelectionThemeItemDO.class));
        verify(dtkActivityVendorClient, never()).fetchActivities(any(), any());
        verify(goodsSquareService, never()).searchGoods(any());
    }

    @Test
    @DisplayName("syncVendorThemes - 兼容好单库特色栏目主题并按主题规则导入商品")
    void syncVendorThemes_supportsHaodankuColumnThemes() {
        when(haodankuActivityVendorClient.fetchActivities(any(), any())).thenReturn(
                CpsThirdPartyPage.<CpsThirdPartyActivity>builder()
                        .list(List.of(
                                CpsThirdPartyActivity.builder()
                                        .sourceType("haodanku")
                                        .externalActivityId("hdk:featured")
                                        .activityName("精选活动")
                                        .activityType("特色栏目")
                                        .platformCode("taobao")
                                        .mainPic("https://img.example/featured.png")
                                        .shortDesc("好单库首页人工选品专题页数据")
                                        .promotionCount(20)
                                        .tagText("人工选品")
                                        .searchKeyword("精选活动")
                                        .build()))
                        .total(1L)
                        .pageNo(1)
                        .pageSize(20)
                        .build());
        when(themeMapper.selectByThemeCode("HDK_FEATURED")).thenReturn(null);
        when(themeMapper.insert(any(CpsSelectionThemeDO.class))).thenAnswer(invocation -> {
            CpsSelectionThemeDO theme = invocation.getArgument(0);
            theme.setId(300L);
            return 1;
        });
        when(goodsSquareService.searchGoods(any())).thenReturn(CpsGoodsSquareSearchRespVO.builder()
                .list(List.of(buildPulledGoods("taobao", "hdk-goods-1")))
                .total(1L)
                .build());

        CpsSelectionThemeSyncReqVO reqVO = new CpsSelectionThemeSyncReqVO();
        reqVO.setVendorCode("haodanku");
        reqVO.setSyncGoods(true);
        reqVO.setGoodsPullCount(1);
        var result = service.syncVendorThemes(reqVO);

        assertEquals(1, result.getPulledCount());
        assertEquals(1, result.getImportedCount());
        ArgumentCaptor<CpsSelectionThemeDO> themeCaptor = ArgumentCaptor.forClass(CpsSelectionThemeDO.class);
        verify(themeMapper).insert(themeCaptor.capture());
        assertEquals("HDK_FEATURED", themeCaptor.getValue().getThemeCode());
        assertEquals("haodanku", themeCaptor.getValue().getVendorCode());
        assertEquals("VENDOR_COLUMN", themeCaptor.getValue().getThemeType());
        assertEquals(CpsSelectionConstants.ThemeStatus.PUBLISHED, themeCaptor.getValue().getStatus());
        ArgumentCaptor<CpsGoodsSquareSearchReqVO> searchCaptor =
                ArgumentCaptor.forClass(CpsGoodsSquareSearchReqVO.class);
        verify(goodsSquareService).searchGoods(searchCaptor.capture());
        assertEquals("精选活动", searchCaptor.getValue().getKeyword());
        assertEquals("taobao", searchCaptor.getValue().getPlatformCode());
        assertEquals("haodanku", searchCaptor.getValue().getVendorCode());
    }

    @Test
    @DisplayName("updateItemSort - 批量更新商品排序和置顶状态")
    void updateItemSort_updatesSortAndTopFlag() {
        when(itemMapper.selectById(8L)).thenReturn(CpsSelectionThemeItemDO.builder().id(8L).themeId(100L).build());
        CpsSelectionThemeItemSortReqVO reqVO = new CpsSelectionThemeItemSortReqVO();
        reqVO.setThemeId(100L);
        reqVO.setItems(List.of(new CpsSelectionThemeItemSortReqVO.SortItem(8L, 1, 1)));

        service.updateItemSort(reqVO);

        ArgumentCaptor<CpsSelectionThemeItemDO> captor = ArgumentCaptor.forClass(CpsSelectionThemeItemDO.class);
        verify(itemMapper).updateById(captor.capture());
        assertEquals(8L, captor.getValue().getId());
        assertEquals(1, captor.getValue().getSort());
        assertEquals(1, captor.getValue().getTopFlag());
        assertEquals(1, captor.getValue().getManualAdjusted());
    }

    @Test
    @DisplayName("refreshAiSavedFilter - 仅自然语言条件安全跳过")
    void refreshAiSavedFilter_skipsPromptOnlyRule() {
        when(themeMapper.selectById(100L)).thenReturn(CpsSelectionThemeDO.builder()
                .id(100L).themeType(CpsSelectionConstants.ThemeType.AI_SAVED_FILTER)
                .ruleJson("{\"prompt\":\"找厨房用品\",\"toolIntent\":\"SEARCH_GOODS\",\"mode\":\"SELECTION\"}")
                .build());
        when(themeMapper.claimAiSavedFilterRefresh(eq(100L), any(), any(), any())).thenReturn(1);
        when(themeMapper.finishAiSavedFilterRefresh(eq(100L), any(),
                eq(CpsSelectionConstants.ImportTaskStatus.SKIPPED), any(), any())).thenReturn(1);

        var result = service.refreshAiSavedFilter(100L);

        assertEquals(CpsSelectionConstants.ImportTaskStatus.SKIPPED, result.getStatus());
        verify(goodsSquareService, never()).searchGoods(any());
        verify(themeMapper).finishAiSavedFilterRefresh(eq(100L), any(),
                eq(CpsSelectionConstants.ImportTaskStatus.SKIPPED), any(), any());
    }

    @Test
    @DisplayName("refreshAiSavedFilter - 自动刷新使用结构化关键词并写入快照")
    void refreshAiSavedFilter_refreshesStructuredRule() {
        when(themeMapper.selectById(100L)).thenReturn(CpsSelectionThemeDO.builder()
                .id(100L).themeType(CpsSelectionConstants.ThemeType.AI_SAVED_FILTER)
                .themeName("厨房用品").platformCodes("taobao").vendorCode("dataoke")
                .ruleJson("{\"keywords\":[\"厨房用品\"],\"pullCount\":1,\"autoRefresh\":true}")
                .build());
        when(themeMapper.claimAiSavedFilterRefresh(eq(100L), any(), any(), any())).thenReturn(1);
        when(themeMapper.renewAiSavedFilterRefresh(eq(100L), any(), any())).thenReturn(1);
        when(themeMapper.finishAiSavedFilterRefresh(eq(100L), any(),
                eq(CpsSelectionConstants.ImportTaskStatus.SUCCESS), any(), any())).thenReturn(1);
        when(goodsSquareService.searchGoods(any())).thenReturn(CpsGoodsSquareSearchRespVO.builder()
                .list(List.of(buildPulledGoods("taobao", "refresh-1"))).total(1L).build());

        var result = service.refreshAiSavedFilter(100L);

        assertEquals(CpsSelectionConstants.ImportTaskStatus.SUCCESS, result.getStatus());
        assertEquals(1, result.getImportedCount());
        ArgumentCaptor<CpsGoodsSquareSearchReqVO> searchCaptor =
                ArgumentCaptor.forClass(CpsGoodsSquareSearchReqVO.class);
        verify(goodsSquareService).searchGoods(searchCaptor.capture());
        assertEquals("厨房用品", searchCaptor.getValue().getKeyword());
        verify(itemMapper).insert(any(CpsSelectionThemeItemDO.class));
    }

    @Test
    @DisplayName("refreshAiSavedFilter - 拉取完成后续租失败绝不写入商品")
    void refreshAiSavedFilter_doesNotWriteWhenLeaseRenewalFails() {
        when(themeMapper.selectById(100L)).thenReturn(CpsSelectionThemeDO.builder()
                .id(100L).themeType(CpsSelectionConstants.ThemeType.AI_SAVED_FILTER)
                .themeName("厨房用品").platformCodes("taobao").vendorCode("dataoke")
                .ruleJson("{\"keywords\":[\"厨房用品\"],\"pullCount\":1,\"autoRefresh\":true}")
                .build());
        when(themeMapper.claimAiSavedFilterRefresh(eq(100L), any(), any(), any())).thenReturn(1);
        when(themeMapper.renewAiSavedFilterRefresh(eq(100L), any(), any())).thenReturn(0);
        when(goodsSquareService.searchGoods(any())).thenReturn(CpsGoodsSquareSearchRespVO.builder()
                .list(List.of(buildPulledGoods("taobao", "refresh-1"))).total(1L).build());

        var result = service.refreshAiSavedFilter(100L);

        assertEquals(CpsSelectionConstants.ImportTaskStatus.SKIPPED, result.getStatus());
        verify(itemMapper, never()).insert(any(CpsSelectionThemeItemDO.class));
        verify(itemMapper, never()).updateById(any(CpsSelectionThemeItemDO.class));
        verify(itemMapper, never()).disableStaleAutoRefreshItems(eq(100L), any());
        verify(themeMapper, never()).finishAiSavedFilterRefresh(eq(100L), any(), any(), any(), any());
    }

    @Test
    @DisplayName("refreshAiSavedFilter - 自动刷新保留人工调整和原始来源")
    void refreshAiSavedFilter_preservesManualAdjustmentsAndSourceType() {
        when(themeMapper.selectById(100L)).thenReturn(CpsSelectionThemeDO.builder()
                .id(100L).themeType(CpsSelectionConstants.ThemeType.AI_SAVED_FILTER)
                .themeName("厨房用品").platformCodes("taobao").vendorCode("dataoke")
                .ruleJson("{\"keywords\":[\"厨房用品\"],\"pullCount\":1,\"autoRefresh\":true}")
                .build());
        when(themeMapper.claimAiSavedFilterRefresh(eq(100L), any(), any(), any())).thenReturn(1);
        when(themeMapper.renewAiSavedFilterRefresh(eq(100L), any(), any())).thenReturn(1);
        when(themeMapper.finishAiSavedFilterRefresh(eq(100L), any(),
                eq(CpsSelectionConstants.ImportTaskStatus.SUCCESS), any(), any())).thenReturn(1);
        when(goodsSquareService.searchGoods(any())).thenReturn(CpsGoodsSquareSearchRespVO.builder()
                .list(List.of(buildPulledGoods("taobao", "refresh-1"))).total(1L).build());
        when(itemMapper.selectOneByUnique(100L, "taobao", "dataoke", "refresh-1", ""))
                .thenReturn(CpsSelectionThemeItemDO.builder()
                        .id(8L)
                        .sourceType(CpsSelectionConstants.SourceType.AI_RECOMMEND)
                        .status(CpsSelectionConstants.ItemStatus.DISABLED)
                        .topFlag(1)
                        .sort(9)
                        .manualAdjusted(1)
                        .build());

        var result = service.refreshAiSavedFilter(100L);

        assertEquals(CpsSelectionConstants.ImportTaskStatus.SUCCESS, result.getStatus());
        ArgumentCaptor<CpsSelectionThemeItemDO> captor = ArgumentCaptor.forClass(CpsSelectionThemeItemDO.class);
        verify(itemMapper).updateById(captor.capture());
        assertEquals(8L, captor.getValue().getId());
        assertEquals(CpsSelectionConstants.SourceType.AI_RECOMMEND, captor.getValue().getSourceType());
        assertEquals(CpsSelectionConstants.ItemStatus.DISABLED, captor.getValue().getStatus());
        assertEquals(1, captor.getValue().getTopFlag());
        assertEquals(9, captor.getValue().getSort());
        assertEquals(1, captor.getValue().getManualAdjusted());
    }

    @Test
    @DisplayName("refreshAiSavedFilter - 未人工调整的旧自动商品再次命中后恢复启用")
    void refreshAiSavedFilter_reactivatesStaleAutomaticItem() {
        when(themeMapper.selectById(100L)).thenReturn(CpsSelectionThemeDO.builder()
                .id(100L).themeType(CpsSelectionConstants.ThemeType.AI_SAVED_FILTER)
                .themeName("厨房用品").platformCodes("taobao").vendorCode("dataoke")
                .ruleJson("{\"keywords\":[\"厨房用品\"],\"pullCount\":1,\"autoRefresh\":true}")
                .build());
        when(themeMapper.claimAiSavedFilterRefresh(eq(100L), any(), any(), any())).thenReturn(1);
        when(themeMapper.renewAiSavedFilterRefresh(eq(100L), any(), any())).thenReturn(1);
        when(themeMapper.finishAiSavedFilterRefresh(eq(100L), any(),
                eq(CpsSelectionConstants.ImportTaskStatus.SUCCESS), any(), any())).thenReturn(1);
        when(goodsSquareService.searchGoods(any())).thenReturn(CpsGoodsSquareSearchRespVO.builder()
                .list(List.of(buildPulledGoods("taobao", "refresh-1"))).total(1L).build());
        when(itemMapper.selectOneByUnique(100L, "taobao", "dataoke", "refresh-1", ""))
                .thenReturn(CpsSelectionThemeItemDO.builder()
                        .id(8L)
                        .sourceType(CpsSelectionConstants.SourceType.AUTO_REFRESH)
                        .status(CpsSelectionConstants.ItemStatus.DISABLED)
                        .topFlag(1)
                        .sort(9)
                        .manualAdjusted(0)
                        .build());

        var result = service.refreshAiSavedFilter(100L);

        assertEquals(CpsSelectionConstants.ImportTaskStatus.SUCCESS, result.getStatus());
        ArgumentCaptor<CpsSelectionThemeItemDO> captor = ArgumentCaptor.forClass(CpsSelectionThemeItemDO.class);
        verify(itemMapper).updateById(captor.capture());
        assertEquals(CpsSelectionConstants.SourceType.AUTO_REFRESH, captor.getValue().getSourceType());
        assertEquals(CpsSelectionConstants.ItemStatus.ENABLED, captor.getValue().getStatus());
        assertEquals(0, captor.getValue().getTopFlag());
        assertEquals(0, captor.getValue().getSort());
        assertEquals(0, captor.getValue().getManualAdjusted());
    }

    @Test
    @DisplayName("refreshAiSavedFilter - 未取得刷新租约时不调用供应商")
    void refreshAiSavedFilter_skipsWhenLeaseIsBusy() {
        when(themeMapper.selectById(100L)).thenReturn(CpsSelectionThemeDO.builder()
                .id(100L).themeType(CpsSelectionConstants.ThemeType.AI_SAVED_FILTER)
                .ruleJson("{\"keywords\":[\"厨房用品\"]}").build());
        when(themeMapper.claimAiSavedFilterRefresh(eq(100L), any(), any(), any())).thenReturn(0);

        var result = service.refreshAiSavedFilter(100L);

        assertEquals(CpsSelectionConstants.ImportTaskStatus.SKIPPED, result.getStatus());
        verify(goodsSquareService, never()).searchGoods(any());
        verify(itemMapper, never()).insert(any(CpsSelectionThemeItemDO.class));
    }

    @Test
    @DisplayName("refreshAiSavedFilter - 未知规则字段写入失败状态")
    void refreshAiSavedFilter_rejectsUnknownRuleField() {
        when(themeMapper.selectById(100L)).thenReturn(CpsSelectionThemeDO.builder()
                .id(100L).themeType(CpsSelectionConstants.ThemeType.AI_SAVED_FILTER)
                .ruleJson("{\"keywords\":[\"厨房用品\"],\"pullCounnt\":10}").build());
        when(themeMapper.claimAiSavedFilterRefresh(eq(100L), any(), any(), any())).thenReturn(1);
        when(themeMapper.finishAiSavedFilterRefresh(eq(100L), any(),
                eq(CpsSelectionConstants.ImportTaskStatus.FAILED), any(), any())).thenReturn(1);

        var result = service.refreshAiSavedFilter(100L);

        assertEquals(CpsSelectionConstants.ImportTaskStatus.FAILED, result.getStatus());
        verify(goodsSquareService, never()).searchGoods(any());
        verify(themeMapper).finishAiSavedFilterRefresh(eq(100L), any(),
                eq(CpsSelectionConstants.ImportTaskStatus.FAILED), any(), any());
    }

    @Test
    @DisplayName("refreshAiSavedFilter - 无效规则失败落库时丢失租约则不覆盖后续状态")
    void refreshAiSavedFilter_doesNotReportFailedAfterLeaseLoss() {
        when(themeMapper.selectById(100L)).thenReturn(CpsSelectionThemeDO.builder()
                .id(100L).themeType(CpsSelectionConstants.ThemeType.AI_SAVED_FILTER)
                .ruleJson("{\"keywords\":[\"厨房用品\"],\"pullCounnt\":10}").build());
        when(themeMapper.claimAiSavedFilterRefresh(eq(100L), any(), any(), any())).thenReturn(1);
        when(themeMapper.finishAiSavedFilterRefresh(eq(100L), any(),
                eq(CpsSelectionConstants.ImportTaskStatus.FAILED), any(), any())).thenReturn(0);

        var result = service.refreshAiSavedFilter(100L);

        assertEquals(CpsSelectionConstants.ImportTaskStatus.SKIPPED, result.getStatus());
        verify(goodsSquareService, never()).searchGoods(any());
    }

    @Test
    @DisplayName("refreshAiSavedFilter - 拒绝绝对商品列表 URL")
    void refreshAiSavedFilter_rejectsAbsoluteGoodsListUrl() {
        when(themeMapper.selectById(100L)).thenReturn(CpsSelectionThemeDO.builder()
                .id(100L).themeType(CpsSelectionConstants.ThemeType.AI_SAVED_FILTER)
                .ruleJson("{\"goodsListUrl\":\"https://example.com/items\"}").build());
        when(themeMapper.claimAiSavedFilterRefresh(eq(100L), any(), any(), any())).thenReturn(1);
        when(themeMapper.finishAiSavedFilterRefresh(eq(100L), any(),
                eq(CpsSelectionConstants.ImportTaskStatus.FAILED), any(), any())).thenReturn(1);

        var result = service.refreshAiSavedFilter(100L);

        assertEquals(CpsSelectionConstants.ImportTaskStatus.FAILED, result.getStatus());
        verify(goodsSquareService, never()).searchGoods(any());
    }

    @Test
    @DisplayName("upsertAiReview - 复核人由可信登录上下文传入并可审计")
    void upsertAiReview_recordsTrustedReviewer() {
        CpsSelectionAiReviewReqVO reqVO = new CpsSelectionAiReviewReqVO();
        reqVO.setReviewContextId("message-10:block-1");
        reqVO.setPlatformCode("taobao");
        reqVO.setVendorCode("dataoke");
        reqVO.setGoodsId("goods-1");
        reqVO.setReviewStatus(CpsSelectionConstants.AiReviewStatus.CONFIRMED);
        when(aiReviewMapper.selectOneByUnique("message-10:block-1", 88L, "taobao", "dataoke", "goods-1", ""))
                .thenReturn(null);
        when(aiReviewMapper.insert(any(CpsSelectionAiReviewDO.class))).thenAnswer(invocation -> {
            CpsSelectionAiReviewDO review = invocation.getArgument(0);
            review.setId(9L);
            return 1;
        });

        Long id = service.upsertAiReview(reqVO, 88L);

        ArgumentCaptor<CpsSelectionAiReviewDO> captor = ArgumentCaptor.forClass(CpsSelectionAiReviewDO.class);
        verify(aiReviewMapper).insert(captor.capture());
        assertEquals(9L, id);
        assertEquals(88L, captor.getValue().getReviewerId());
        assertEquals(CpsSelectionConstants.AiReviewStatus.CONFIRMED, captor.getValue().getReviewStatus());
    }

    @Test
    @DisplayName("upsertAiReview - 并发首次写入唯一键冲突后幂等更新")
    void upsertAiReview_recoversFromConcurrentInsert() {
        CpsSelectionAiReviewReqVO reqVO = new CpsSelectionAiReviewReqVO();
        reqVO.setReviewContextId("message-10:block-1");
        reqVO.setPlatformCode("taobao");
        reqVO.setVendorCode("dataoke");
        reqVO.setGoodsId("goods-1");
        reqVO.setReviewStatus(CpsSelectionConstants.AiReviewStatus.CONFIRMED);
        CpsSelectionAiReviewDO concurrent = CpsSelectionAiReviewDO.builder().id(21L).build();
        when(aiReviewMapper.selectOneByUnique("message-10:block-1", 88L, "taobao", "dataoke", "goods-1", ""))
                .thenReturn(null);
        when(aiReviewMapper.selectOneByUniqueForUpdate("message-10:block-1", 88L,
                "taobao", "dataoke", "goods-1", "")).thenReturn(concurrent);
        when(aiReviewMapper.insert(any(CpsSelectionAiReviewDO.class)))
                .thenThrow(new DuplicateKeyException("concurrent insert"));

        Long id = service.upsertAiReview(reqVO, 88L);

        assertEquals(21L, id);
        ArgumentCaptor<CpsSelectionAiReviewDO> captor = ArgumentCaptor.forClass(CpsSelectionAiReviewDO.class);
        verify(aiReviewMapper).updateById(captor.capture());
        assertEquals(21L, captor.getValue().getId());
        assertEquals(88L, captor.getValue().getReviewerId());
        assertEquals(CpsSelectionConstants.AiReviewStatus.CONFIRMED, captor.getValue().getReviewStatus());
    }

    private CpsSelectionThemeSaveReqVO buildThemeReq() {
        CpsSelectionThemeSaveReqVO reqVO = new CpsSelectionThemeSaveReqVO();
        reqVO.setThemeCode("618_PRE");
        reqVO.setThemeName("618预售");
        reqVO.setThemeType("PROMOTION");
        reqVO.setPromotionEvent("618");
        reqVO.setPlatformCodes("taobao");
        reqVO.setVendorCode("dataoke");
        reqVO.setRuleJson("{\"keywords\":[\"防晒霜\"]}");
        reqVO.setSort(10);
        return reqVO;
    }

    private CpsSelectionThemeItemImportReqVO.ImportItem buildImportItem(String platformCode, String goodsId, String goodsSign) {
        CpsSelectionThemeItemImportReqVO.ImportItem item = new CpsSelectionThemeItemImportReqVO.ImportItem();
        item.setPlatformCode(platformCode);
        item.setVendorCode("haodanku");
        item.setGoodsId(goodsId);
        item.setGoodsSign(goodsSign);
        item.setTitle("测试商品");
        item.setActualPrice(new BigDecimal("19.90"));
        item.setCommissionRate(new BigDecimal("20"));
        item.setCommissionAmount(new BigDecimal("3.98"));
        return item;
    }

    private CpsGoodsSquareGoodsRespVO buildPulledGoods(String platformCode, String goodsId) {
        CpsGoodsSquareGoodsRespVO item = new CpsGoodsSquareGoodsRespVO();
        item.setPlatformCode(platformCode);
        item.setVendorCode("dataoke");
        item.setGoodsId(goodsId);
        item.setTitle("防晒霜");
        item.setActualPrice(new BigDecimal("49.90"));
        item.setCouponPrice(new BigDecimal("10"));
        item.setCommissionRate(new BigDecimal("20"));
        item.setCommissionAmount(new BigDecimal("9.98"));
        item.setMonthSales(5000L);
        return item;
    }

    @Test
    @DisplayName("updateItemPriceTrackStatus - 开启价格跟踪且无快照时记录初始快照")
    void updateItemPriceTrackStatus_enable_createsInitialSnapshotWhenEmpty() {
        CpsSelectionThemeItemDO item = CpsSelectionThemeItemDO.builder()
                .id(100L)
                .themeId(1L)
                .platformCode("taobao")
                .vendorCode("dataoke")
                .goodsId("G100")
                .title("测试商品")
                .actualPrice(new BigDecimal("29.90"))
                .originalPrice(new BigDecimal("59.90"))
                .couponPrice(new BigDecimal("30.00"))
                .commissionRate(new BigDecimal("15"))
                .commissionAmount(new BigDecimal("4.48"))
                .monthSales(8000L)
                .status("ENABLED")
                .priceTrackStatus(0)
                .build();
        when(itemMapper.selectById(100L)).thenReturn(item);
        when(priceSnapshotMapper.selectListBySelectionItemId(100L)).thenReturn(List.of());

        service.updateItemPriceTrackStatus(CpsSelectionThemeItemPriceTrackReqVO.builder()
                .id(100L)
                .priceTrackStatus(1)
                .build());

        assertEquals(1, item.getPriceTrackStatus());
        assertNotNull(item.getPriceTrackTime());
        verify(itemMapper).updateById(item);
        ArgumentCaptor<CpsGoodsPriceSnapshotDO> snapCaptor = ArgumentCaptor.forClass(CpsGoodsPriceSnapshotDO.class);
        verify(priceSnapshotMapper).insert(snapCaptor.capture());
        CpsGoodsPriceSnapshotDO capturedSnap = snapCaptor.getValue();
        assertEquals(100L, capturedSnap.getSelectionItemId());
        assertEquals("G100", capturedSnap.getExternalGoodsId());
        assertEquals(2990, capturedSnap.getActualPrice());
    }

    @Test
    @DisplayName("updateItemPriceTrackStatus - 关闭价格跟踪时不写入快照")
    void updateItemPriceTrackStatus_disable() {
        CpsSelectionThemeItemDO item = CpsSelectionThemeItemDO.builder()
                .id(100L)
                .priceTrackStatus(1)
                .build();
        when(itemMapper.selectById(100L)).thenReturn(item);

        service.updateItemPriceTrackStatus(CpsSelectionThemeItemPriceTrackReqVO.builder()
                .id(100L)
                .priceTrackStatus(0)
                .build());

        assertEquals(0, item.getPriceTrackStatus());
        verify(itemMapper).updateById(item);
        verify(priceSnapshotMapper, never()).insert(any(CpsGoodsPriceSnapshotDO.class));
    }

    @Test
    @DisplayName("batchUpdateItemPriceTrackStatus - 批量开关价格跟踪")
    void batchUpdateItemPriceTrackStatus_success() {
        CpsSelectionThemeItemDO item1 = CpsSelectionThemeItemDO.builder().id(101L).priceTrackStatus(0).build();
        CpsSelectionThemeItemDO item2 = CpsSelectionThemeItemDO.builder().id(102L).priceTrackStatus(0).build();
        when(itemMapper.selectById(101L)).thenReturn(item1);
        when(itemMapper.selectById(102L)).thenReturn(item2);
        when(priceSnapshotMapper.selectListBySelectionItemId(any())).thenReturn(List.of(new CpsGoodsPriceSnapshotDO()));

        service.batchUpdateItemPriceTrackStatus(CpsSelectionThemeItemPriceTrackBatchReqVO.builder()
                .ids(List.of(101L, 102L))
                .priceTrackStatus(1)
                .build());

        assertEquals(1, item1.getPriceTrackStatus());
        assertEquals(1, item2.getPriceTrackStatus());
        verify(itemMapper, times(2)).updateById(any(CpsSelectionThemeItemDO.class));
    }

    @Test
    @DisplayName("pullItemPrice - 手动触发商品最新价格抓取并更新")
    void pullItemPrice_updatesSnapshotAndItem() {
        CpsSelectionThemeItemDO item = CpsSelectionThemeItemDO.builder()
                .id(200L)
                .platformCode("taobao")
                .vendorCode("dataoke")
                .goodsId("G200")
                .actualPrice(new BigDecimal("50.00"))
                .originalPrice(new BigDecimal("100.00"))
                .couponPrice(new BigDecimal("50.00"))
                .build();
        when(itemMapper.selectById(200L)).thenReturn(item);

        CpsGoodsSquareGoodsRespVO latestGoods = new CpsGoodsSquareGoodsRespVO();
        latestGoods.setGoodsId("G200");
        latestGoods.setActualPrice(new BigDecimal("39.90"));
        latestGoods.setOriginalPrice(new BigDecimal("99.90"));
        latestGoods.setCouponPrice(new BigDecimal("60.00"));
        latestGoods.setCommissionRate(new BigDecimal("20.00"));
        latestGoods.setCommissionAmount(new BigDecimal("7.98"));
        latestGoods.setMonthSales(10000L);

        when(goodsSquareService.searchGoods(any(CpsGoodsSquareSearchReqVO.class))).thenReturn(
                CpsGoodsSquareSearchRespVO.builder().list(List.of(latestGoods)).build());

        CpsGoodsPricePointVO point = service.pullItemPrice(200L);

        assertNotNull(point);
        assertEquals(new BigDecimal("39.90"), point.getActualPrice());
        assertEquals(new BigDecimal("39.90"), item.getActualPrice());
        verify(itemMapper).updateById(item);
        verify(priceSnapshotMapper).insert(any(CpsGoodsPriceSnapshotDO.class));
    }

    @Test
    @DisplayName("pullItemPrice - 价格未变动时顺延更新最近快照的维持截止时间且不新增快照")
    void pullItemPrice_priceUnchanged_updatesEndTimeWithoutInsert() {
        CpsSelectionThemeItemDO item = CpsSelectionThemeItemDO.builder()
                .id(201L)
                .platformCode("taobao")
                .vendorCode("dataoke")
                .goodsId("G201")
                .actualPrice(new BigDecimal("39.90"))
                .originalPrice(new BigDecimal("99.90"))
                .couponPrice(new BigDecimal("60.00"))
                .commissionRate(new BigDecimal("20.00"))
                .commissionAmount(new BigDecimal("7.98"))
                .monthSales(5000L)
                .build();
        when(itemMapper.selectById(201L)).thenReturn(item);

        LocalDateTime initialTime = LocalDateTime.now().minusHours(2);
        CpsGoodsPriceSnapshotDO existingSnapshot = CpsGoodsPriceSnapshotDO.builder()
                .id(888L)
                .selectionItemId(201L)
                .actualPrice(3990)
                .originalPrice(9990)
                .couponPrice(6000)
                .commissionRate(new BigDecimal("20.00"))
                .commissionAmount(798)
                .monthSales(5000L)
                .snapshotTime(initialTime)
                .endTime(initialTime)
                .build();
        when(priceSnapshotMapper.selectLatestBySelectionItemId(201L)).thenReturn(existingSnapshot);

        CpsGoodsSquareGoodsRespVO latestGoods = new CpsGoodsSquareGoodsRespVO();
        latestGoods.setGoodsId("G201");
        latestGoods.setActualPrice(new BigDecimal("39.90"));
        latestGoods.setOriginalPrice(new BigDecimal("99.90"));
        latestGoods.setCouponPrice(new BigDecimal("60.00"));
        latestGoods.setCommissionRate(new BigDecimal("20.00"));
        latestGoods.setCommissionAmount(new BigDecimal("7.98"));
        latestGoods.setMonthSales(5500L);

        when(goodsSquareService.searchGoods(any(CpsGoodsSquareSearchReqVO.class))).thenReturn(
                CpsGoodsSquareSearchRespVO.builder().list(List.of(latestGoods)).build());

        CpsGoodsPricePointVO point = service.pullItemPrice(201L);

        assertNotNull(point);
        assertEquals(888L, point.getId());
        assertEquals(initialTime, point.getSnapshotTime());
        assertNotNull(point.getEndTime());
        assertTrue(point.getEndTime().isAfter(initialTime));
        assertEquals(new BigDecimal("39.90"), point.getActualPrice());
        assertEquals(5500L, point.getMonthSales());

        verify(priceSnapshotMapper).updateById(existingSnapshot);
        verify(priceSnapshotMapper, never()).insert(any(CpsGoodsPriceSnapshotDO.class));
        verify(itemMapper).updateById(item);
    }


    @Test
    @DisplayName("getGoodsPriceTrend - 计算历史最高价、最低价、均价与涨跌差值")
    void getGoodsPriceTrend_calculatesStatsCorrectly() {
        CpsSelectionThemeItemDO item = CpsSelectionThemeItemDO.builder()
                .id(300L)
                .platformCode("taobao")
                .goodsId("G300")
                .actualPrice(new BigDecimal("30.00"))
                .priceTrackStatus(1)
                .build();
        when(itemMapper.selectById(300L)).thenReturn(item);

        LocalDateTime now = LocalDateTime.now();
        CpsGoodsPriceSnapshotDO snap1 = CpsGoodsPriceSnapshotDO.builder()
                .id(1L)
                .selectionItemId(300L)
                .actualPrice(4000) // 40.00
                .originalPrice(8000)
                .couponPrice(1000) // 10.00
                .commissionRate(new BigDecimal("18.50"))
                .monthSales(1200L)
                .snapshotTime(now.minusDays(2))
                .build();
        CpsGoodsPriceSnapshotDO snap2 = CpsGoodsPriceSnapshotDO.builder()
                .id(2L)
                .selectionItemId(300L)
                .actualPrice(3000) // 30.00
                .originalPrice(8000)
                .couponPrice(2500) // 25.00
                .commissionRate(new BigDecimal("26.00"))
                .monthSales(3500L)
                .snapshotTime(now.minusDays(1))
                .build();

        when(priceSnapshotMapper.selectListBySelectionItemId(300L)).thenReturn(List.of(snap1, snap2));

        CpsGoodsPriceTrendRespVO trend = service.getGoodsPriceTrend(300L, null, null);

        assertEquals(1, trend.getTrackStatus());
        assertEquals(2, trend.getHistoryList().size());
        assertEquals(new BigDecimal("30.00"), trend.getMinPrice());
        assertEquals(snap2.getSnapshotTime(), trend.getMinPriceTime());
        assertEquals(new BigDecimal("40.00"), trend.getMaxPrice());
        assertEquals(snap1.getSnapshotTime(), trend.getMaxPriceTime());
        assertEquals(new BigDecimal("35.00"), trend.getAvgPrice());
        assertEquals(new BigDecimal("26.00"), trend.getMaxCommissionRate());
        assertEquals(snap2.getSnapshotTime(), trend.getMaxCommissionRateTime());
        assertEquals(new BigDecimal("25.00"), trend.getMaxCouponPrice());
        assertEquals(snap2.getSnapshotTime(), trend.getMaxCouponPriceTime());
        assertEquals(3500L, trend.getMaxMonthSales());
        assertEquals(snap2.getSnapshotTime(), trend.getMaxMonthSalesTime());
        assertEquals(new BigDecimal("-10.00"), trend.getPriceChange()); // 30 - 40 = -10
    }

}
