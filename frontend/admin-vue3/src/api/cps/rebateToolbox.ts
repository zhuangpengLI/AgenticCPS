import request from '@/config/axios'
import type { CpsGoodsRebateQueryRespVO } from './goodsTool'
import type { CpsGoodsSquareGoodsVO } from './goodsSquare'

export interface CpsGoodsParseReqVO {
  platformCode: string
  vendorCode?: string
  originalContent: string
}

export interface CpsGoodsParseRespVO {
  platformCode: string
  supported: boolean
  goodsId?: string
  goodsSign?: string
  itemLink?: string
  couponLink?: string
  sourceLink?: string
  title?: string
  parseSource?: 'local' | 'platform' | string
  failureCode?: string
  failureReason?: string
}

export interface CpsGoodsBatchTransferReqVO {
  platformCode?: string
  originalContents: string[]
  vendorCode?: string
  adzoneId?: string
}

export interface CpsGoodsBatchTransferItemVO {
  inputIndex: number
  originalContent: string
  platformCode?: string
  status: string
  message?: string
  goods?: CpsGoodsRebateQueryRespVO['goods']
  rebate?: CpsGoodsRebateQueryRespVO['rebate']
  links?: CpsGoodsRebateQueryRespVO['links']
  transferRecordId?: number
  promotionContent?: string
}

export interface CpsGoodsBatchTransferRespVO {
  items: CpsGoodsBatchTransferItemVO[]
  successCount: number
  failureCount: number
}

export interface CpsGoodsOwnershipCheckReqVO {
  platformCode: string
  originalContent: string
  memberId?: number
  adzoneId?: string
  transferRecordId?: number
}

export interface CpsGoodsOwnershipCheckRespVO {
  checkStatus: 'MATCH' | 'MISMATCH' | 'NOT_FOUND' | string
  message: string
  ownershipResult: string
  platformCode: string
  itemId?: string
  itemTitle?: string
  transferRecordId?: number
  recordMemberId?: number
  recordMemberNickname?: string
  recordMemberMobile?: string
  recordAdzoneId?: string
  pid?: string
  promotionUrl?: string
  taoCommand?: string
  mismatches?: string[]
}

export interface CpsGoodsCouponQueryReqVO {
  platformCode: string
  queryText: string
  vendorCode?: string
  couponAmountMin?: number
  pageNo?: number
  pageSize?: number
}

export interface CpsGoodsCouponQueryRespVO {
  platformCode: string
  vendorCode?: string
  keyword?: string
  list?: CpsGoodsSquareGoodsVO[]
  total?: number
  pageNo?: number
  pageSize?: number
  summary?: string
}

export interface CpsGoodsCashGiftTemplateVO {
  code: string
  name: string
  scene: string
  suggestion: string
}

export interface CpsGoodsCashGiftPlanReqVO {
  platformCode: string
  templateCode: string
  campaignName: string
  title?: string
  budgetAmount: number
  giftAmount: number
  totalQuantity: number
  startTime?: string
  endTime?: string
}

export interface CpsGoodsCashGiftPlanRespVO {
  planStatus: string
  message: string
  templateCode: string
  campaignName: string
  budgetAmount: number
  giftAmount: number
  totalQuantity: number
  budgetGap: number
  budgetEnough: boolean
  promotionContent?: string
  checklist: string[]
  warnings: string[]
  templates: CpsGoodsCashGiftTemplateVO[]
}

export const CpsRebateToolboxApi = {
  parseContent: (data: CpsGoodsParseReqVO) => {
    return request.post<CpsGoodsParseRespVO>({
      url: '/cps/goods-toolbox/parse',
      data
    })
  },

  batchTransfer: (data: CpsGoodsBatchTransferReqVO) => {
    return request.post<CpsGoodsBatchTransferRespVO>({
      url: '/cps/goods-toolbox/batch-transfer',
      data: {
        platformCode: data.platformCode,
        originalContents: data.originalContents,
        vendorCode: data.vendorCode,
        adzoneId: data.adzoneId
      }
    })
  },

  checkOwnership: (data: CpsGoodsOwnershipCheckReqVO) => {
    return request.post<CpsGoodsOwnershipCheckRespVO>({
      url: '/cps/goods-toolbox/check-ownership',
      data
    })
  },

  queryCoupons: (data: CpsGoodsCouponQueryReqVO) => {
    return request.post<CpsGoodsCouponQueryRespVO>({
      url: '/cps/goods-toolbox/coupons',
      data
    })
  },

  planCashGift: (data: CpsGoodsCashGiftPlanReqVO) => {
    return request.post<CpsGoodsCashGiftPlanRespVO>({
      url: '/cps/goods-toolbox/cash-gift-plan',
      data
    })
  }
}
