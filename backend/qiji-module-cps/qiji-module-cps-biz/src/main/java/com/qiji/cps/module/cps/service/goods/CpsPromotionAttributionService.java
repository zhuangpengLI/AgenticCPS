package com.qiji.cps.module.cps.service.goods;

import com.qiji.cps.framework.tenant.core.context.TenantContextHolder;
import com.qiji.cps.module.cps.client.dto.CpsPromotionLinkResult;
import com.qiji.cps.module.cps.dal.dataobject.transfer.CpsTransferRecordDO;
import com.qiji.cps.module.cps.dal.mysql.transfer.CpsTransferRecordMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import java.security.SecureRandom;
import java.time.LocalDateTime;

/** Only trusted application services call this boundary with their authenticated member context. */
@Service
public class CpsPromotionAttributionService {
    @Resource private CpsTransferRecordMapper mapper;
    private static final SecureRandom RANDOM = new SecureRandom();
    public String newToken() {
        String alphabet="abcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder token=new StringBuilder("c");
        for(int i=1;i<14;i++) token.append(alphabet.charAt(RANDOM.nextInt(alphabet.length())));
        return token.toString();
    }
    public static boolean supports(String platform,String vendor) {
        if (platform == null || vendor == null) {
            return false;
        }
        return ("jd".equals(platform) && ("official".equals(vendor) || "haodanku".equals(vendor)
                || "dataoke".equals(vendor) || "dingdanxia".equals(vendor) || "zhetaoke".equals(vendor)))
                || ("vip".equals(platform) && ("official".equals(vendor) || "haodanku".equals(vendor)
                || "dingdanxia".equals(vendor) || "zhetaoke".equals(vendor)))
                || ("douyin".equals(platform) && ("csj".equals(vendor) || "official".equals(vendor)
                || "zhetaoke".equals(vendor)))
                || ("meituan".equals(platform) && ("official".equals(vendor) || "zhetaoke".equals(vendor)))
                || ("pdd".equals(platform) && ("haodanku".equals(vendor) || "dataoke".equals(vendor)
                || "dingdanxia".equals(vendor) || "zhetaoke".equals(vendor)));
    }
    public Long record(Long member,String platform,String vendor,String goods,String adzone,String token,CpsPromotionLinkResult result) {
        if(member==null || member<=0 || !supports(platform,vendor) || token==null || !token.matches("[a-z0-9]{14}"))
            throw new IllegalArgumentException("Invalid trusted promotion attribution");
        if(result==null) return null;
        String promotionUrl=java.util.stream.Stream.of(result.getLongUrl(),result.getShortUrl(),result.getMobileUrl())
                .filter(value->value!=null && !value.isBlank()).findFirst().orElse(null);
        String taoCommand = (result.getTpwd() != null && !result.getTpwd().isBlank()) ? result.getTpwd() : null;
        if(promotionUrl==null && taoCommand==null) return null;
        CpsTransferRecordDO record=CpsTransferRecordDO.builder().memberId(member).platformCode(platform).vendorCode(vendor)
                .itemId(goods).adzoneId(adzone).attributionType("GOODS_TRACKING").attributionToken(token)
                .promotionUrl(promotionUrl)
                .taoCommand(taoCommand)
                .status(1).expireTime(LocalDateTime.now().plusDays(30)).build();
        record.setTenantId(TenantContextHolder.getRequiredTenantId());
        mapper.insert(record);
        return record.getId();
    }
}
