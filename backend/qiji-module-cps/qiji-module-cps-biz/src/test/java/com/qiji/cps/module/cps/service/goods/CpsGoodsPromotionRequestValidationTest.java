package com.qiji.cps.module.cps.service.goods;

import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsBatchTransferReqVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsRebateQueryReqVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareLinkReqVO;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CpsGoodsPromotionRequestValidationTest {
    @Test void operationsPromotionNeedsNoMemberAndRejectsBodyIdentity() {
        var rebate=new CpsGoodsRebateQueryReqVO();rebate.setPlatformCode("jd");rebate.setOriginalContent("100012043978");
        var square=new CpsGoodsSquareLinkReqVO();square.setPlatformCode("jd");square.setGoodsId("100012043978");
        var batch=new CpsGoodsBatchTransferReqVO();batch.setOriginalContents(List.of("https://item.jd.com/100012043978.html"));
        try(var factory=Validation.buildDefaultValidatorFactory()) {
            var validator=factory.getValidator();
            assertTrue(validator.validate(rebate).isEmpty());
            assertTrue(validator.validate(square).isEmpty());
            assertTrue(validator.validate(batch).isEmpty());
            rebate.setMemberId(99L);square.setMemberId(99L);batch.setMemberId(99L);
            assertTrue(validator.validate(rebate).stream().anyMatch(v->v.getPropertyPath().toString().equals("memberId")));
            assertTrue(validator.validate(square).stream().anyMatch(v->v.getPropertyPath().toString().equals("memberId")));
            assertTrue(validator.validate(batch).stream().anyMatch(v->v.getPropertyPath().toString().equals("memberId")));
        }
    }
}
