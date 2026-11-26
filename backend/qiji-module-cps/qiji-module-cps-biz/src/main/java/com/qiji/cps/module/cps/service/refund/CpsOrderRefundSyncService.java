package com.qiji.cps.module.cps.service.refund;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.qiji.cps.module.cps.client.dto.CpsOrderDTO;
import com.qiji.cps.module.cps.client.dto.CpsAfterSaleDTO;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderDO;
import com.qiji.cps.module.cps.dal.dataobject.refund.CpsOrderRefundEventDO;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderMapper;
import com.qiji.cps.module.cps.dal.mysql.refund.CpsOrderRefundEventMapper;
import com.qiji.cps.module.cps.dal.mysql.rebate.CpsRebateRecordMapper;
import com.qiji.cps.module.cps.enums.CpsRebateTypeEnum;
import com.qiji.cps.module.cps.service.rebate.asset.CpsRebateAssetService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Ingests platform results only; never submits a consumer refund or complaint. */
@Service
public class CpsOrderRefundSyncService {
    @Resource private CpsOrderMapper orderMapper;
    @Resource private CpsOrderRefundEventMapper eventMapper;
    @Resource private CpsRebateRecordMapper rebateMapper;
    @Resource private CpsRebateAssetService assetService;

    public static boolean hasEvidence(CpsOrderDTO dto) {
        return dto.getRefundCommissionCent()!=null || dto.getRefundAmountCent()!=null || dto.getRefundStatus()!=null
                || dto.getAfterSaleId()!=null || reviewRequired(dto) || (dto.getAfterSales()!=null && !dto.getAfterSales().isEmpty());
    }
    public static boolean reviewRequired(CpsOrderDTO dto) {
        return dto.getExtraFields()!=null && Boolean.TRUE.equals(dto.getExtraFields().get("refundReviewRequired"));
    }
    @Transactional(rollbackFor=Exception.class)
    public void apply(Long orderId, CpsOrderDTO dto) {
        if (!hasEvidence(dto)) return;
        CpsOrderDO order = orderMapper.selectForUpdateById(orderId);
        if (order==null || !Objects.equals(order.getPlatformCode(),dto.getPlatformCode())
                || !Objects.equals(order.getPlatformOrderId(),dto.getPlatformOrderId())
                || (order.getVendorCode()!=null && !Objects.equals(order.getVendorCode(),dto.getVendorCode())))
            throw new IllegalStateException("REFUND_ORDER_MISMATCH");
        if(dto.getAfterSales()!=null && !dto.getAfterSales().isEmpty()) { acceptCases(dto); return; }
        LocalDateTime clock = parse(dto.getRefundUpdateTime()!=null ? dto.getRefundUpdateTime() : dto.getPlatformUpdateTime());
        String key = cn.hutool.crypto.digest.DigestUtil.sha256Hex(String.join("|",dto.getPlatformCode(),
                Objects.toString(dto.getVendorCode(),""),dto.getPlatformOrderId(),Objects.toString(dto.getAfterSaleId(),""),
                Objects.toString(clock,""),Objects.toString(dto.getRefundAmountCent(),""),
                Objects.toString(dto.getRefundCommissionCent(),""),Objects.toString(dto.getRefundStatus(),""),String.valueOf(reviewRequired(dto))));
        var previousEvent=eventMapper.selectOne(new LambdaQueryWrapper<CpsOrderRefundEventDO>().eq(CpsOrderRefundEventDO::getEventKey,key));
        if(previousEvent!=null && Set.of("APPLIED","IGNORED_STALE").contains(previousEvent.getProcessingStatus())) return;
        String problem = null;
        if ("CONFLICT".equals(order.getAttributionStatus())) problem="ATTRIBUTION_CONFLICT";
        else if (reviewRequired(dto)) problem="UPSTREAM_REFUND_REQUIRES_VERIFICATION";
        else if (clock==null) problem="MISSING_REFUND_CLOCK";
        else if (dto.getRefundCommissionCent()==null) problem="MISSING_CUMULATIVE_REFUND_COMMISSION";
        else if (dto.getRefundCommissionCent()<0 || (dto.getRefundAmountCent()!=null && dto.getRefundAmountCent()<0)) problem="NEGATIVE_REFUND_AMOUNT";
        else if (!caseAggregate(dto) && order.getRefundUpdateTime()!=null && clock.equals(order.getRefundUpdateTime())
                && order.getRefundCommissionCent()!=null && (!Objects.equals(order.getRefundCommissionCent(),dto.getRefundCommissionCent())
                    || presentConflict(order.getRefundAmountCent(),dto.getRefundAmountCent()))) problem="CONFLICTING_REFUND_SNAPSHOT";
        else if(order.getCommissionAmount()!=null && dto.getRefundCommissionCent()!=null
                && dto.getRefundCommissionCent()>order.getCommissionAmount().movePointRight(2).longValueExact()
                && rebateMapper.selectByOrderIdAndType(orderId,CpsRebateTypeEnum.REBATE.getType())==null) problem="REFUND_EXCEEDS_COMMISSION";
        boolean stale = !caseAggregate(dto) && clock!=null && order.getRefundUpdateTime()!=null && clock.isBefore(order.getRefundUpdateTime());
        var event=CpsOrderRefundEventDO.builder().eventKey(key).orderId(orderId).platformCode(dto.getPlatformCode())
                .vendorCode(dto.getVendorCode()).platformOrderId(dto.getPlatformOrderId()).afterSaleId(dto.getAfterSaleId())
                .refundAmountCent(dto.getRefundAmountCent()).refundCommissionCent(dto.getRefundCommissionCent())
                .commissionBaseCent(dto.getRefundCommissionBaseCent())
                .refundStatus(dto.getRefundStatus()).platformUpdateTime(clock)
                .eventMode("CUMULATIVE")
                .processingStatus(stale ? "IGNORED_STALE" : problem!=null ? "QUARANTINED" : "APPLIED").failureReason(problem).build();
        if(previousEvent==null) eventMapper.insert(event);
        else eventMapper.updateById(CpsOrderRefundEventDO.builder().id(previousEvent.getId())
                .processingStatus(event.getProcessingStatus()).failureReason(problem).build());
        if (stale) return;
        String status=problem==null ? Objects.toString(dto.getRefundStatus(),dto.getRefundCommissionCent()>0 ? "PARTIAL" : "NONE") : "REVIEW_REQUIRED";
        var update=new LambdaUpdateWrapper<CpsOrderDO>().eq(CpsOrderDO::getId,orderId)
                .set(CpsOrderDO::getRefundStatus,status).set(CpsOrderDO::getRefundFailureReason,problem);
        if (problem==null) update.set(CpsOrderDO::getRefundAmountCent,dto.getRefundAmountCent())
                .set(CpsOrderDO::getRefundCommissionCent,dto.getRefundCommissionCent()).set(CpsOrderDO::getRefundUpdateTime,clock);
        if (problem==null && Set.of("FULL","REFUNDED").contains(status) && dto.getRefundCommissionCent()>0)
            update.set(CpsOrderDO::getOrderStatus,"refunded");
        if (problem==null && dto.getRefundCommissionCent()==0 && "refunded".equals(order.getOrderStatus())
                && order.getRefundCommissionCent()!=null && order.getRefundCommissionCent()>0
                && order.getRefundUpdateTime()!=null && clock.isAfter(order.getRefundUpdateTime()))
            update.set(CpsOrderDO::getOrderStatus,order.getRebateTime()!=null ? "rebate_received" : order.getSettleTime()!=null ? "settled" : "paid");
        if (orderMapper.update(null,update)!=1) throw new IllegalStateException("REFUND_SNAPSHOT_UPDATE_FAILED");
        if (problem==null && rebateMapper.selectByOrderIdAndType(orderId,CpsRebateTypeEnum.REBATE.getType())!=null)
            assetService.reconcileOrderRefund(orderId,dto.getRefundCommissionCent(),"refund-event:"+key);
    }

    @Transactional(rollbackFor=Exception.class)
    public void acceptCases(CpsOrderDTO dto) {
        var order=orderMapper.selectByPlatformOrderId(dto.getPlatformCode(),dto.getPlatformOrderId());
        if(order!=null) order=orderMapper.selectForUpdateById(order.getId());
        if(order!=null && order.getVendorCode()!=null && !Objects.equals(order.getVendorCode(),dto.getVendorCode()))
            throw new IllegalStateException("REFUND_VENDOR_MISMATCH");
        if(dto.getAfterSales()==null) throw new IllegalArgumentException("Missing after-sale cases");
        for(CpsAfterSaleDTO item:dto.getAfterSales()) {
            String key=cn.hutool.crypto.digest.DigestUtil.sha256Hex("CASE|"+dto.getPlatformCode()+"|"+dto.getVendorCode()+"|"+
                    dto.getPlatformOrderId()+"|"+item.getAfterSaleId()+"|"+item.getStatus()+"|"+item.getUpdateTime()+"|"+
                    item.getRefundCommissionCent()+"|"+item.getRefundAmountCent());
            if(eventMapper.selectCount(new LambdaQueryWrapper<CpsOrderRefundEventDO>().eq(CpsOrderRefundEventDO::getEventKey,key))>0) continue;
            eventMapper.insert(CpsOrderRefundEventDO.builder().eventKey(key).eventMode("CASE")
                    .orderId(order==null ? null : order.getId()).platformCode(dto.getPlatformCode()).vendorCode(dto.getVendorCode())
                    .platformOrderId(dto.getPlatformOrderId()).afterSaleId(item.getAfterSaleId()).refundStatus(item.getStatus())
                    .refundCommissionCent(item.getRefundCommissionCent()).refundAmountCent(item.getRefundAmountCent())
                    .commissionBaseCent(item.getCommissionBaseCent())
                    .platformUpdateTime(parse(item.getUpdateTime())).processingStatus(order==null ? "PENDING_ORDER" : "OBSERVED").build());
        }
        if(order!=null) reconcileStoredCases(order.getId());
    }

    @Transactional(rollbackFor=Exception.class)
    public void reconcileStoredCases(Long orderId) {
        var order=orderMapper.selectForUpdateById(orderId);
        if(order==null) return;
        List<CpsOrderRefundEventDO> events=eventMapper.selectList(new LambdaQueryWrapper<CpsOrderRefundEventDO>()
                .eq(CpsOrderRefundEventDO::getPlatformCode,order.getPlatformCode())
                .eq(CpsOrderRefundEventDO::getPlatformOrderId,order.getPlatformOrderId())
                .eq(CpsOrderRefundEventDO::getEventMode,"CASE").orderByAsc(CpsOrderRefundEventDO::getId));
        if(events.isEmpty()) return;
        // A case's clock is independent of other cases. Late delivery must not undo a newer case version.
        Map<String,CpsOrderRefundEventDO> latest=new LinkedHashMap<>();
        Map<String,LocalDateTime> unresolved=new HashMap<>();
        Set<String> missingClock=new HashSet<>();
        boolean missingCaseId=false;
        for(var event:events) {
            String caseId=event.getAfterSaleId(); var previous=latest.get(caseId);
            if(caseId==null || caseId.isBlank()) { missingCaseId=true; continue; }
            // Unknown time is incomplete evidence, not an infinite platform watermark.
            // A later delivery with this exact case identity and a verified clock may
            // replace it; actual equal-clock contradictions still require a newer clock.
            if(event.getPlatformUpdateTime()==null) { missingClock.add(caseId); continue; }
            LocalDateTime conflictClock=unresolved.get(caseId);
            if(conflictClock!=null && !event.getPlatformUpdateTime().isAfter(conflictClock)) continue;
            if(previous!=null && event.getPlatformUpdateTime().isBefore(previous.getPlatformUpdateTime())) continue;
            if(previous!=null && event.getPlatformUpdateTime().equals(previous.getPlatformUpdateTime())
                    && (!Objects.equals(event.getRefundStatus(),previous.getRefundStatus())
                        || (event.getRefundCommissionCent()!=null && previous.getRefundCommissionCent()!=null
                            && !Objects.equals(event.getRefundCommissionCent(),previous.getRefundCommissionCent())))) {
                unresolved.put(caseId,event.getPlatformUpdateTime()); continue;
            }
            if(previous!=null && event.getPlatformUpdateTime().equals(previous.getPlatformUpdateTime())
                    && (presentConflict(event.getRefundAmountCent(),previous.getRefundAmountCent())
                        || !Objects.equals(event.getVendorCode(),previous.getVendorCode()))) {
                unresolved.put(caseId,event.getPlatformUpdateTime()); continue;
            }
            if(previous!=null && event.getRefundCommissionCent()==null && Objects.equals(event.getRefundStatus(),previous.getRefundStatus()))
                event.setRefundCommissionCent(previous.getRefundCommissionCent());
            latest.put(caseId,event); unresolved.remove(caseId); missingClock.remove(caseId);
        }
        long commission=0,amount=0; boolean amountKnown=true;
        boolean pending=missingCaseId || !unresolved.isEmpty() || !missingClock.isEmpty();
        LocalDateTime clock=null; String vendor=order.getVendorCode();
        for(var event:latest.values()) {
            if(vendor!=null && !vendor.equals(event.getVendorCode())) { pending=true; continue; }
            vendor=event.getVendorCode();
            if(clock==null || event.getPlatformUpdateTime().isAfter(clock)) clock=event.getPlatformUpdateTime();
            if("CANCELLED".equals(event.getRefundStatus())) continue;
            if(!"COMPLETED".equals(event.getRefundStatus()) || event.getRefundCommissionCent()==null
                    || event.getRefundCommissionCent()<0) { pending=true; continue; }
            commission=Math.addExact(commission,event.getRefundCommissionCent());
            if(event.getRefundAmountCent()==null) amountKnown=false;
            else if(event.getRefundAmountCent()<0) pending=true;
            else amount=Math.addExact(amount,event.getRefundAmountCent());
        }
        CpsOrderDTO aggregate=CpsOrderDTO.builder().platformCode(order.getPlatformCode()).vendorCode(vendor)
                .platformOrderId(order.getPlatformOrderId()).refundCommissionCent(commission)
                .refundAmountCent(amountKnown ? amount : null).refundStatus(commission>0 ? "PARTIAL" : "NONE")
                .refundUpdateTime(clock==null ? null : clock.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))
                .extraFields(Map.of("verifiedCaseAggregate",true,"refundReviewRequired",pending)).build();
        apply(orderId,aggregate);
        eventMapper.update(null,new LambdaUpdateWrapper<CpsOrderRefundEventDO>().eq(CpsOrderRefundEventDO::getPlatformCode,order.getPlatformCode())
                .eq(CpsOrderRefundEventDO::getPlatformOrderId,order.getPlatformOrderId()).eq(CpsOrderRefundEventDO::getEventMode,"CASE")
                .isNull(CpsOrderRefundEventDO::getOrderId).set(CpsOrderRefundEventDO::getOrderId,orderId)
                .set(CpsOrderRefundEventDO::getProcessingStatus,"OBSERVED"));
    }
    private static boolean caseAggregate(CpsOrderDTO dto) {
        return dto.getExtraFields()!=null && Boolean.TRUE.equals(dto.getExtraFields().get("verifiedCaseAggregate"));
    }
    private static boolean presentConflict(Object a,Object b) { return a!=null && b!=null && !Objects.equals(a,b); }
    private static LocalDateTime parse(String value) {
        if (value==null || value.isBlank()) return null;
        try { return LocalDateTime.parse(value,DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")); }
        catch (java.time.format.DateTimeParseException invalid) { return null; }
    }
}
