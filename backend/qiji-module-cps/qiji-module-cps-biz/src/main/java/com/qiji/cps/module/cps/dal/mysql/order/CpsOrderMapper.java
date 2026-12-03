package com.qiji.cps.module.cps.dal.mysql.order;

import com.qiji.cps.framework.common.pojo.PageResult;
import com.qiji.cps.framework.mybatis.core.mapper.BaseMapperX;
import com.qiji.cps.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.qiji.cps.module.cps.controller.admin.marketing.vo.CpsMarketingFunnelReqVO;
import com.qiji.cps.module.cps.controller.admin.order.vo.CpsOrderPageReqVO;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderDO;
import com.qiji.cps.module.cps.enums.CpsFreezeStatusEnum;
import com.qiji.cps.module.cps.enums.CpsOrderStatusEnum;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * CPS订单 Mapper
 *
 * @author CPS System
 */
@Mapper
public interface CpsOrderMapper extends BaseMapperX<CpsOrderDO> {

    default PageResult<CpsOrderDO> selectPage(CpsOrderPageReqVO reqVO) {
        LambdaQueryWrapperX<CpsOrderDO> wrapper = new LambdaQueryWrapperX<CpsOrderDO>()
                .eqIfPresent(CpsOrderDO::getPlatformCode, reqVO.getPlatformCode())
                .eqIfPresent(CpsOrderDO::getMemberId, reqVO.getMemberId())
                .eqIfPresent(CpsOrderDO::getOrderStatus, reqVO.getOrderStatus())
                .likeIfPresent(CpsOrderDO::getItemTitle, reqVO.getItemTitle())
                .likeIfPresent(CpsOrderDO::getPlatformOrderId, reqVO.getPlatformOrderId())
                .betweenIfPresent(CpsOrderDO::getCreateTime, reqVO.getCreateTime());
        if ("UNATTRIBUTED".equalsIgnoreCase(reqVO.getAttributionStatus())) {
            wrapper.isNull(CpsOrderDO::getMemberId);
        } else if ("ATTRIBUTED".equalsIgnoreCase(reqVO.getAttributionStatus())) {
            wrapper.isNotNull(CpsOrderDO::getMemberId);
        }
        if (reqVO.getMemberName() != null && !reqVO.getMemberName().isBlank()) {
            wrapper.and(w -> {
                w.like(CpsOrderDO::getMemberNickname, reqVO.getMemberName());
                if (reqVO.getMemberIds() != null && !reqVO.getMemberIds().isEmpty()) {
                    w.or().in(CpsOrderDO::getMemberId, reqVO.getMemberIds());
                }
            });
        } else {
            wrapper.inIfPresent(CpsOrderDO::getMemberId, reqVO.getMemberIds());
        }
        return selectPage(reqVO, wrapper.orderByDesc(CpsOrderDO::getId));
    }

    default CpsOrderDO selectByPlatformOrderId(String platformCode, String platformOrderId) {
        return selectOne(new LambdaQueryWrapperX<CpsOrderDO>()
                .eq(CpsOrderDO::getPlatformCode, platformCode)
                .eq(CpsOrderDO::getPlatformOrderId, platformOrderId));
    }

    /**
     * 查询近期有效订单的脱敏导购偏好字段（仅用于服务端聚合价位带/佣金/热词，不对外暴露订单明细）。
     */
    default List<CpsOrderDO> selectRecentForPreference(String platformCode, LocalDateTime since, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 200));
        LambdaQueryWrapperX<CpsOrderDO> wrapper = new LambdaQueryWrapperX<>();
        wrapper.eqIfPresent(CpsOrderDO::getPlatformCode, platformCode)
                .geIfPresent(CpsOrderDO::getCreateTime, since)
                .ne(CpsOrderDO::getOrderStatus, CpsOrderStatusEnum.INVALID.getStatus());
        wrapper.select(CpsOrderDO::getPlatformCode, CpsOrderDO::getItemTitle,
                        CpsOrderDO::getFinalPrice, CpsOrderDO::getCommissionRate, CpsOrderDO::getCreateTime)
                .orderByDesc(CpsOrderDO::getId)
                .last("LIMIT " + safeLimit);
        return selectList(wrapper);
    }

    /**
     * 查询已逻辑删除的订单，用于平台订单再次同步时原地恢复。
     *
     * <p>不能直接重新插入：订单唯一键不包含 deleted，且重新插入会丢失原订单关联的
     * 状态事件、返利记录等审计关系。自定义 SQL 也避免了逻辑删除查询条件自动追加。</p>
     */
    @Select("SELECT * FROM cps_order "
            + "WHERE platform_code = #{platformCode} "
            + "AND platform_order_id = #{platformOrderId} "
            + "AND deleted = 1")
    CpsOrderDO selectDeletedByPlatformOrderId(@Param("platformCode") String platformCode,
                                              @Param("platformOrderId") String platformOrderId);

    /**
     * 恢复单条已逻辑删除订单。租户条件由租户拦截器自动追加。
     */
    @Update("UPDATE cps_order SET deleted = 0, update_time = NOW() "
            + "WHERE id = #{id} AND deleted = 1")
    int restoreDeletedById(@Param("id") Long id);

    /**
     * 在结算事务内锁定并重读当前订单，禁止使用批扫描阶段的陈旧状态做资金变更。
     */
    default CpsOrderDO selectForUpdateById(Long id) {
        return selectOne(new LambdaQueryWrapperX<CpsOrderDO>()
                .eq(CpsOrderDO::getId, id)
                .last("FOR UPDATE"));
    }

    /**
     * 仅在订单尚未归因时绑定会员，避免并发申领覆盖已确认归属。
     */
    default int bindMemberIfUnattributed(Long orderId, Long memberId, String memberNickname,
                                         String attributionSource) {
        return bindMemberIfUnattributed(orderId, memberId, memberNickname, null, attributionSource);
    }

    /**
     * 仅在订单尚未归因时绑定会员，并可同时写入按会员规则计算的预计返利。
     * 使用 member_id IS NULL 条件保证并发人工归因不会覆盖先完成的归因。
     */
    default int bindMemberIfUnattributed(Long orderId, Long memberId, String memberNickname,
                                         java.math.BigDecimal estimateRebate, String attributionSource) {
        LambdaUpdateWrapper<CpsOrderDO> wrapper = new LambdaUpdateWrapper<CpsOrderDO>()
                .eq(CpsOrderDO::getId, orderId)
                .isNull(CpsOrderDO::getMemberId)
                .set(CpsOrderDO::getMemberId, memberId)
                .set(CpsOrderDO::getMemberNickname, memberNickname)
                .set(CpsOrderDO::getAttributionSource, attributionSource);
        if (estimateRebate != null) {
            wrapper.set(CpsOrderDO::getEstimateRebate, estimateRebate);
        }
        return update(null, wrapper);
    }

    /**
     * 使用订单状态版本号做条件更新，避免退款与结算同步并发时发生最后写覆盖。
     */
    default int updateByIdAndStatusVersion(CpsOrderDO updateDO, Integer expectedStatusVersion) {
        int currentVersion = expectedStatusVersion == null ? 0 : expectedStatusVersion;
        LambdaUpdateWrapper<CpsOrderDO> wrapper = new LambdaUpdateWrapper<CpsOrderDO>()
                .eq(CpsOrderDO::getId, updateDO.getId())
                .eq(CpsOrderDO::getStatusVersion, currentVersion)
                .set(CpsOrderDO::getStatusVersion, currentVersion + 1);
        if (updateDO.getAttributionStatus() != null) {
            wrapper.set(CpsOrderDO::getAttributionStatus, updateDO.getAttributionStatus())
                    .set(CpsOrderDO::getAttributionFailureReason, updateDO.getAttributionFailureReason())
                    .set(CpsOrderDO::getAttributionNextRetryTime, updateDO.getAttributionNextRetryTime());
        }
        return update(updateDO, wrapper);
    }

    /**
     * 结算成功后以订单状态版本做 CAS，任何退款/失效并发更新都会让本事务失败回滚。
     */
    default int updateRebateFreezeByStatusVersion(CpsOrderDO updateDO, Integer expectedStatusVersion) {
        int currentVersion = expectedStatusVersion == null ? 0 : expectedStatusVersion;
        LambdaUpdateWrapper<CpsOrderDO> wrapper = new LambdaUpdateWrapper<CpsOrderDO>()
                .eq(CpsOrderDO::getId, updateDO.getId())
                .in(CpsOrderDO::getOrderStatus, CpsOrderStatusEnum.RECEIVED.getStatus(),
                        CpsOrderStatusEnum.SETTLED.getStatus())
                .eq(CpsOrderDO::getStatusVersion, currentVersion)
                .set(CpsOrderDO::getOrderStatus, CpsOrderStatusEnum.SETTLED.getStatus())
                .set(CpsOrderDO::getRealRebate, updateDO.getRealRebate())
                .set(CpsOrderDO::getRebateFreezeStatus, updateDO.getRebateFreezeStatus())
                .set(CpsOrderDO::getPlanUnfreezeTime, updateDO.getPlanUnfreezeTime())
                .set(CpsOrderDO::getRebateSettleRetryCount, 0)
                .set(CpsOrderDO::getRebateSettleNextRetryTime, null)
                .set(CpsOrderDO::getRebateSettleLastError, null)
                .set(CpsOrderDO::getStatusVersion, currentVersion + 1);
        return update(updateDO, wrapper);
    }

    /**
     * 返利解冻成功后，将订单从平台已结算同步为返利已到账。
     * 仅允许 settled 订单变更，避免退款/失效订单被回写覆盖。
     */
    default int markRebateReceived(Long orderId, LocalDateTime receivedAt) {
        return markRebateReceived(orderId, receivedAt, null);
    }

    /**
     * 返利直接入账时同时写入实际返利金额；传 null 保持旧调用行为。
     */
    default int markRebateReceived(Long orderId, LocalDateTime receivedAt, java.math.BigDecimal realRebate) {
        LambdaUpdateWrapper<CpsOrderDO> wrapper = new LambdaUpdateWrapper<CpsOrderDO>()
                .eq(CpsOrderDO::getId, orderId)
                .and(w -> w.eq(CpsOrderDO::getOrderStatus, CpsOrderStatusEnum.SETTLED.getStatus())
                        .or().eq(CpsOrderDO::getOrderStatus, CpsOrderStatusEnum.REBATE_RECEIVED.getStatus()))
                .set(CpsOrderDO::getOrderStatus, CpsOrderStatusEnum.REBATE_RECEIVED.getStatus())
                .set(CpsOrderDO::getRebateTime, receivedAt)
                .set(CpsOrderDO::getActualUnfreezeTime, receivedAt)
                .set(CpsOrderDO::getRebateFreezeStatus, CpsFreezeStatusEnum.UNFREEZED.getStatus())
                .setSql("status_version = COALESCE(status_version, 0) + 1");
        if (realRebate != null) {
            wrapper.set(CpsOrderDO::getRealRebate, realRebate);
        }
        return update(null, wrapper);
    }

    /** 直接入账订单没有冻结记录，保持冻结字段为空。 */
    default int markDirectRebateReceived(Long orderId, LocalDateTime receivedAt,
                                         java.math.BigDecimal realRebate) {
        return update(null, new LambdaUpdateWrapper<CpsOrderDO>()
                .eq(CpsOrderDO::getId, orderId)
                .in(CpsOrderDO::getOrderStatus, CpsOrderStatusEnum.RECEIVED.getStatus(),
                        CpsOrderStatusEnum.SETTLED.getStatus())
                .isNotNull(CpsOrderDO::getSettleTime)
                .set(CpsOrderDO::getOrderStatus, CpsOrderStatusEnum.REBATE_RECEIVED.getStatus())
                .set(CpsOrderDO::getRealRebate, realRebate)
                .set(CpsOrderDO::getRebateTime, receivedAt)
                .set(CpsOrderDO::getRebateFreezeStatus, null)
                .set(CpsOrderDO::getPlanUnfreezeTime, null)
                .set(CpsOrderDO::getActualUnfreezeTime, null)
                .set(CpsOrderDO::getRebateSettleRetryCount, 0)
                .set(CpsOrderDO::getRebateSettleNextRetryTime, null)
                .set(CpsOrderDO::getRebateSettleLastError, null)
                .setSql("status_version = COALESCE(status_version, 0) + 1"));
    }

    /**
     * 查询待创建返利资产的订单（平台已结算、有会员归因，且尚未创建V2冻结）。
     *
     * @param statusList 订单状态列表（received / settled）
     * @param limit      每批最大数量
     */
    default List<CpsOrderDO> selectPendingSettleOrders(List<String> statusList, int limit) {
        LocalDateTime now = LocalDateTime.now();
        return selectList(new LambdaQueryWrapperX<CpsOrderDO>()
                .in(CpsOrderDO::getOrderStatus, statusList)
                .isNotNull(CpsOrderDO::getMemberId)
                .isNull(CpsOrderDO::getRebateTime)     // 兼容V1：返利尚未到账
                .and(w -> w.isNull(CpsOrderDO::getRebateFreezeStatus)
                        .or().eq(CpsOrderDO::getRebateFreezeStatus, CpsFreezeStatusEnum.PENDING.getStatus()))
                .and(w -> w.isNull(CpsOrderDO::getRebateSettleNextRetryTime)
                        .or().le(CpsOrderDO::getRebateSettleNextRetryTime, now))
                // 新单使用创建时间、重试单使用到期时间，统一按资格时间 FIFO，避免任一队列反向饥饿。
                .last("ORDER BY COALESCE(rebate_settle_next_retry_time, create_time) ASC, id ASC LIMIT " + limit));
    }

    /**
     * 记录一次待处理/失败并延后重试；只写调度元数据，不覆盖订单业务状态。
     */
    default int markSettleRetry(Long orderId, String error, LocalDateTime nextRetryTime) {
        return update(null, new LambdaUpdateWrapper<CpsOrderDO>()
                .eq(CpsOrderDO::getId, orderId)
                .setSql("rebate_settle_retry_count = COALESCE(rebate_settle_retry_count, 0) + 1")
                .set(CpsOrderDO::getRebateSettleNextRetryTime, nextRetryTime)
                .set(CpsOrderDO::getRebateSettleLastError, error));
    }

    default int deferAttributionRetry(Long orderId, String reason, LocalDateTime retryAt) {
        return update(null, new LambdaUpdateWrapper<CpsOrderDO>()
                .eq(CpsOrderDO::getId, orderId).and(w -> w.isNull(CpsOrderDO::getMemberId).or().eq(CpsOrderDO::getAttributionStatus,"CONFLICT"))
                .setSql("attribution_retry_count = COALESCE(attribution_retry_count, 0) + 1")
                .set(CpsOrderDO::getAttributionFailureReason, reason)
                .set(CpsOrderDO::getAttributionNextRetryTime, retryAt));
    }

    /** Fair, tenant-scoped retry scan; unresolved rows move to the back of the due queue. */
    default List<CpsOrderDO> selectPendingAttribution(int limit, LocalDateTime now) {
        return selectList(new LambdaQueryWrapperX<CpsOrderDO>()
                .and(w -> w.isNull(CpsOrderDO::getMemberId).or().eq(CpsOrderDO::getAttributionStatus,"CONFLICT"))
                .and(w -> w.isNull(CpsOrderDO::getAttributionNextRetryTime)
                        .or().le(CpsOrderDO::getAttributionNextRetryTime, now))
                .last("ORDER BY COALESCE(attribution_next_retry_time, create_time), id LIMIT "
                        + Math.max(1, Math.min(limit, 500))));
    }

    /**
     * 查询指定会员的订单分页（App端「我的订单」）
     */
    default PageResult<CpsOrderDO> selectPageByMemberId(CpsOrderPageReqVO reqVO, Long memberId) {
        return selectPage(reqVO, new LambdaQueryWrapperX<CpsOrderDO>()
                .eq(CpsOrderDO::getMemberId, memberId)
                .eqIfPresent(CpsOrderDO::getPlatformCode, reqVO.getPlatformCode())
                .eqIfPresent(CpsOrderDO::getOrderStatus, reqVO.getOrderStatus())
                .orderByDesc(CpsOrderDO::getId));
    }

    /**
     * 查询可信会员在指定时间窗口内的订单，用于只读成交画像分析。
     *
     * <p>调用方必须传入从登录或签名上下文解析出的 memberId，不能接受请求体身份。</p>
     */
    default List<CpsOrderDO> selectRecentListByMemberId(Long memberId, LocalDateTime startTime,
                                                         LocalDateTime endTime, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 500));
        return selectList(new LambdaQueryWrapperX<CpsOrderDO>()
                .eq(CpsOrderDO::getMemberId, memberId)
                .betweenIfPresent(CpsOrderDO::getCreateTime, startTime, endTime)
                .orderByDesc(CpsOrderDO::getId)
                .last("LIMIT " + safeLimit));
    }

    /**
     * 按日期统计各平台订单聊合数据（给定日期、租户）
     */
    List<Map<String, Object>> selectDailyStatsByDate(@Param("statDate") LocalDate statDate,
                                                     @Param("tenantId") Long tenantId);

    /**
     * 实时看板：返回指定日期全平台汇总数据
     */
    Map<String, Object> selectRealtimeDashboard(@Param("statDate") LocalDate statDate,
                                                @Param("tenantId") Long tenantId);

    /** 有过已归因订单的去重会员数（累计口径）。 */
    Integer selectActiveMemberCount(@Param("tenantId") Long tenantId);

    /**
     * 按创建日期聚合订单趋势，直接读取订单表，避免统计汇总任务尚未覆盖历史订单时返回空数据。
     */
    List<Map<String, Object>> selectTrendStatsByDateRange(@Param("startDate") LocalDate startDate,
                                                           @Param("endDate") LocalDate endDate,
                                                           @Param("platformCode") String platformCode,
                                                           @Param("tenantId") Long tenantId);

    /**
     * 按平台聚合指定日期范围内的订单数据。
     */
    List<Map<String, Object>> selectPlatformStatsByDateRange(@Param("startDate") LocalDate startDate,
                                                              @Param("endDate") LocalDate endDate,
                                                              @Param("tenantId") Long tenantId);

    default List<CpsOrderDO> selectListForMarketingFunnel(CpsMarketingFunnelReqVO reqVO) {
        return selectList(new LambdaQueryWrapperX<CpsOrderDO>()
                .eqIfPresent(CpsOrderDO::getPlatformCode, reqVO.getPlatformCode())
                .betweenIfPresent(CpsOrderDO::getCreateTime, reqVO.getStartTime(), reqVO.getEndTime())
                .orderByDesc(CpsOrderDO::getId));
    }

}
