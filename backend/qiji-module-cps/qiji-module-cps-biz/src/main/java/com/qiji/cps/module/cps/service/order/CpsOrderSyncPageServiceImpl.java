package com.qiji.cps.module.cps.service.order;

import com.qiji.cps.module.cps.client.dto.CpsOrderDTO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.List;

/**
 * Default page-level transaction boundary for order synchronization.
 */
@Service
public class CpsOrderSyncPageServiceImpl implements CpsOrderSyncPageService {

    @Resource
    private CpsOrderService orderService;
    @Resource private com.qiji.cps.module.cps.service.refund.CpsOrderRefundSyncService refundSyncService;

    @Override @Transactional(rollbackFor=Exception.class)
    public int[] persistRefundPage(List<CpsOrderDTO> orders) {
        for(CpsOrderDTO dto:orders) refundSyncService.acceptCases(dto);
        return new int[]{0,orders.size(),0};
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int[] persistPage(List<CpsOrderDTO> orders) {
        int newCount = 0;
        int updateCount = 0;
        int skipCount = 0;
        Map<String,CpsOrderDTO> latest=new LinkedHashMap<>();
        for (CpsOrderDTO order : orders) {
            if(order==null || order.getPlatformCode()==null || order.getPlatformCode().isBlank()
                    || order.getPlatformOrderId()==null || order.getPlatformOrderId().isBlank())
                throw new IllegalStateException("MISSING_ORDER_LINE_IDENTITY");
            String orderKey = order.getPlatformCode() + "\u0000" + order.getPlatformOrderId();
            CpsOrderDTO previous=latest.get(orderKey);
            if(previous!=null) {
                skipCount++;
                String before=previous.getPlatformUpdateTime(),after=order.getPlatformUpdateTime();
                if(before!=null && after!=null && !before.equals(after)) {
                    var format=java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                    if(java.time.LocalDateTime.parse(after,format).isAfter(java.time.LocalDateTime.parse(before,format))) latest.put(orderKey,order);
                    continue;
                }
                if(!sameBusinessSnapshot(previous,order)) throw new IllegalStateException("CONFLICTING_DUPLICATE_ORDER_ROWS");
            } else {
                latest.put(orderKey,order);
            }
        }
        for (CpsOrderDTO order : latest.values()) {
            int result = orderService.saveOrUpdateOrder(order);
            if (result == 1) {
                newCount++;
            } else if (result == 2) {
                updateCount++;
            } else {
                skipCount++;
            }
        }
        return new int[]{newCount, updateCount, skipCount};
    }

    private boolean sameBusinessSnapshot(CpsOrderDTO a,CpsOrderDTO b) {
        return Objects.equals(a.getItemId(),b.getItemId()) && Objects.equals(a.getParentOrderId(),b.getParentOrderId())
                && Objects.equals(a.getPlatformStatus(),b.getPlatformStatus()) && Objects.equals(a.getRefundTag(),b.getRefundTag())
                && sameMoney(a.getFinalPrice(),b.getFinalPrice()) && sameMoney(a.getCommissionAmount(),b.getCommissionAmount())
                && Objects.equals(a.getExternalId(),b.getExternalId()) && Objects.equals(a.getAdzoneId(),b.getAdzoneId())
                && Objects.equals(a.getSpecialId(),b.getSpecialId()) && Objects.equals(a.getRelationId(),b.getRelationId())
                && Objects.equals(a.getAfterSales(),b.getAfterSales()) && Objects.equals(a.getRefundCommissionCent(),b.getRefundCommissionCent());
    }
    private boolean sameMoney(java.math.BigDecimal a,java.math.BigDecimal b) { return a==null ? b==null : b!=null && a.compareTo(b)==0; }
}
