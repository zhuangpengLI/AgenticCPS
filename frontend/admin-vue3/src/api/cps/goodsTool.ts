import request from '@/config/axios'

export interface CpsGoodsRebateQueryReqVO {
  platformCode: string
  originalContent: string
  vendorCode?: string
  adzoneId?: string
}

export interface CpsGoodsRebateQueryRespVO {
  parseStatus: string
  parseMessage: string
  goods?: {
    platformCode?: string
    goodsId?: string
    goodsSign?: string
    itemLink?: string
    title?: string
    mainPic?: string
    shopName?: string
    actualPrice?: number
    couponInfo?: string
  }
  rebate?: {
    commissionRate?: number
    commissionAmount?: number
    estimateRebateAmount?: number
    usedAdzoneId?: string
    usedVendorCode?: string
    attributedMemberId?: number
    attributedMemberNickname?: string
  }
  links?: {
    shortUrl?: string
    longUrl?: string
    tpwd?: string
    mobileUrl?: string
  }
  transferRecordId?: number
}

export const CpsGoodsToolApi = {
  queryRebate: (data: CpsGoodsRebateQueryReqVO) =>
    request.post<CpsGoodsRebateQueryRespVO>({
      url: '/cps/goods/rebate-query',
      data: {
        platformCode: data.platformCode,
        originalContent: data.originalContent,
        vendorCode: data.vendorCode,
        adzoneId: data.adzoneId
      }
    })
}
