package com.qiji.cps.module.cps.service.goods;

import com.qiji.cps.module.cps.client.CpsPlatformClient;
import com.qiji.cps.module.cps.client.CpsPlatformClientFactory;
import com.qiji.cps.module.cps.client.CpsVendorRouteContext;
import com.qiji.cps.module.cps.client.dto.CpsContentParseRequest;
import com.qiji.cps.module.cps.client.dto.CpsContentParseResult;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkResult;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsRebateQueryReqVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsRebateQueryRespVO;
import com.qiji.cps.module.cps.controller.admin.rebate.vo.CpsDefaultAttributionMemberRespVO;
import com.qiji.cps.module.cps.dal.dataobject.transfer.CpsTransferRecordDO;
import com.qiji.cps.module.cps.dal.mysql.transfer.CpsTransferRecordMapper;
import com.qiji.cps.module.cps.service.rebate.CpsDefaultAttributionMemberService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;

/**
 * CPS 商品返利查询 Service 实现.
 *
 * @author CPS System
 */
@Slf4j
@Service
@Validated
public class CpsGoodsRebateQueryServiceImpl implements CpsGoodsRebateQueryService {

    @Resource
    private CpsGoodsService goodsService;

    @Resource
    private CpsPlatformClientFactory platformClientFactory;

    @Resource
    private CpsTransferRecordMapper transferRecordMapper;

    @Autowired(required = false)
    private CpsDefaultAttributionMemberService defaultAttributionMemberService;

    @Override
    public CpsGoodsRebateQueryRespVO queryRebate(CpsGoodsRebateQueryReqVO reqVO) {
        if(reqVO.getMemberId()!=null) throw new IllegalArgumentException("UNTRUSTED_IDENTITY: memberId cannot be supplied by the request");
        return platformClientFactory.withVendorCode(reqVO.getVendorCode(), () -> doQueryRebate(reqVO));
    }

    private CpsGoodsRebateQueryRespVO doQueryRebate(CpsGoodsRebateQueryReqVO reqVO) {
        CpsContentParseResult parseResult = parseContent(reqVO);
        if (!Boolean.TRUE.equals(parseResult.getSupported())) {
            return buildFailure("PARSE_FAILED", parseResult.getFailureReason());
        }
        if (!StringUtils.hasText(parseResult.getGoodsId()) && !StringUtils.hasText(parseResult.getGoodsSign())) {
            return buildFailure("PARSE_FAILED", "未能从商品内容中识别商品ID");
        }

        CpsDefaultAttributionMemberRespVO defaultMember = defaultAttributionMemberService == null
                ? null : defaultAttributionMemberService.getDefaultAttributionMember();
        Long attributionMemberId = defaultMember != null && Boolean.TRUE.equals(defaultMember.getConfigured())
                ? defaultMember.getMemberId() : null;
        String attributionMemberNickname = attributionMemberId != null ? defaultMember.getNickname() : null;

        boolean strict = StringUtils.hasText(reqVO.getVendorCode());
        String usedAdzoneId = goodsService.resolvePromotionAdzoneId(
                reqVO.getPlatformCode(), attributionMemberId, reqVO.getAdzoneId());
        CpsPromotionLinkResult linkResult = CpsVendorRouteContext.runStrict(strict, () ->
                goodsService.generatePromotionLink(
                        reqVO.getPlatformCode(),
                        parseResult.getGoodsId(),
                        parseResult.getGoodsSign(),
                        attributionMemberId,
                        usedAdzoneId,
                        reqVO.getVendorCode(),
                        reqVO.getOriginalContent()));
        if (linkResult == null || !linkResult.hasPromotionMaterial()) {
            return buildFailure("LINK_FAILED", strict
                    ? "指定供应商不可转链或暂不可用，请检查供应商授权或切换自动路由"
                    : "商品不可转链或供应商暂不可用，请稍后重试");
        }

        String effectiveVendorCode = firstNonBlank(
                linkResult.getActualVendorCode(),
                reqVO.getVendorCode(),
                platformClientFactory.resolveActiveVendorCode(reqVO.getPlatformCode()));
        String effectiveAdzoneId = firstNonBlank(linkResult.getActualAdzoneId(), usedAdzoneId);

        Long transferRecordId = linkResult.getAttributionRecordId();
        if (transferRecordId == null) {
            CpsTransferRecordDO record = buildTransferRecord(reqVO, parseResult, linkResult,
                    effectiveAdzoneId, effectiveVendorCode, attributionMemberId);
            transferRecordMapper.insert(record);
            transferRecordId = record.getId();
        }

        CpsGoodsRebateQueryRespVO response = new CpsGoodsRebateQueryRespVO();
        response.setParseStatus("SUCCESS");
        response.setParseMessage("解析成功");
        response.setGoods(buildGoods(reqVO.getPlatformCode(), parseResult, linkResult));
        response.setRebate(buildRebate(linkResult, effectiveAdzoneId, effectiveVendorCode,
                attributionMemberId, attributionMemberNickname));
        response.setLinks(buildLinks(linkResult));
        response.setTransferRecordId(transferRecordId);
        return response;
    }

    private CpsContentParseResult parseContent(CpsGoodsRebateQueryReqVO reqVO) {
        CpsContentParseResult result = CpsContentParser.parse(reqVO.getPlatformCode(), reqVO.getOriginalContent());
        if (Boolean.TRUE.equals(result.getSupported())) {
            return result;
        }
        try {
            CpsPlatformClient client = platformClientFactory.getRequiredClient(reqVO.getPlatformCode());
            CpsContentParseRequest parseRequest = new CpsContentParseRequest();
            parseRequest.setPlatformCode(reqVO.getPlatformCode());
            parseRequest.setOriginalContent(reqVO.getOriginalContent());
            CpsContentParseResult platformResult = client.parseContent(parseRequest);
            return platformResult == null ? result : platformResult;
        } catch (Exception e) {
            log.warn("[CpsGoodsRebateQuery] 平台 {} 解析内容失败: {}", reqVO.getPlatformCode(), e.getMessage());
            return result;
        }
    }

    private CpsGoodsRebateQueryRespVO buildFailure(String status, String message) {
        CpsGoodsRebateQueryRespVO response = new CpsGoodsRebateQueryRespVO();
        response.setParseStatus(status);
        response.setParseMessage(StringUtils.hasText(message) ? message : "处理失败，请稍后重试");
        return response;
    }

    private CpsTransferRecordDO buildTransferRecord(CpsGoodsRebateQueryReqVO reqVO,
                                                    CpsContentParseResult parseResult,
                                                    CpsPromotionLinkResult linkResult,
                                                    String usedAdzoneId,
                                                    String usedVendorCode,
                                                    Long attributionMemberId) {
        return CpsTransferRecordDO.builder()
                .memberId(attributionMemberId)
                .platformCode(reqVO.getPlatformCode())
                .vendorCode(usedVendorCode)
                .originalContent(reqVO.getOriginalContent())
                .itemId(firstNonBlank(parseResult.getGoodsId(), parseResult.getGoodsSign()))
                .itemTitle(parseResult.getTitle())
                .promotionUrl(firstNonBlank(linkResult.getShortUrl(), linkResult.getMobileUrl(), linkResult.getLongUrl()))
                .taoCommand(linkResult.getTpwd())
                .adzoneId(usedAdzoneId)
                .status(1)
                .build();
    }

    private CpsGoodsRebateQueryRespVO.Goods buildGoods(String platformCode,
                                                       CpsContentParseResult parseResult,
                                                       CpsPromotionLinkResult linkResult) {
        CpsGoodsRebateQueryRespVO.Goods goods = new CpsGoodsRebateQueryRespVO.Goods();
        goods.setPlatformCode(platformCode);
        goods.setGoodsId(parseResult.getGoodsId());
        goods.setGoodsSign(parseResult.getGoodsSign());
        goods.setItemLink(parseResult.getItemLink());
        goods.setTitle(parseResult.getTitle());
        goods.setActualPrice(linkResult.getActualPrice());
        goods.setCouponInfo(linkResult.getCouponInfo());
        return goods;
    }

    private CpsGoodsRebateQueryRespVO.Rebate buildRebate(CpsPromotionLinkResult linkResult, String usedAdzoneId,
                                                         String usedVendorCode, Long attributedMemberId,
                                                         String attributedMemberNickname) {
        CpsGoodsRebateQueryRespVO.Rebate rebate = new CpsGoodsRebateQueryRespVO.Rebate();
        rebate.setCommissionRate(linkResult.getCommissionRate());
        rebate.setCommissionAmount(defaultAmount(linkResult.getCommissionAmount()));
        rebate.setEstimateRebateAmount(defaultAmount(linkResult.getCommissionAmount()));
        rebate.setUsedAdzoneId(usedAdzoneId);
        rebate.setUsedVendorCode(usedVendorCode);
        rebate.setAttributedMemberId(attributedMemberId);
        rebate.setAttributedMemberNickname(attributedMemberNickname);
        return rebate;
    }

    private CpsGoodsRebateQueryRespVO.Links buildLinks(CpsPromotionLinkResult linkResult) {
        CpsGoodsRebateQueryRespVO.Links links = new CpsGoodsRebateQueryRespVO.Links();
        links.setShortUrl(linkResult.getShortUrl());
        links.setLongUrl(linkResult.getLongUrl());
        links.setTpwd(linkResult.getTpwd());
        links.setMobileUrl(linkResult.getMobileUrl());
        return links;
    }

    private BigDecimal defaultAmount(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value;
            }
        }
        return null;
    }

}
