package com.qiji.cps.module.cps.service.order;

import cn.hutool.core.util.StrUtil;
import com.qiji.cps.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncBatchDO;
import com.qiji.cps.module.cps.dal.dataobject.order.CpsOrderSyncFailureDO;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncBatchMapper;
import com.qiji.cps.module.cps.dal.mysql.order.CpsOrderSyncFailureMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@Validated
public class CpsOrderSyncFailureRecoveryServiceImpl implements CpsOrderSyncFailureRecoveryService {

    static final String STATUS_PENDING = "PENDING";
    static final String STATUS_RETRYING = "RETRYING";
    static final String STATUS_SUCCESS = "SUCCESS";
    static final String STATUS_DEAD = "DEAD";
    private static final int DEFAULT_MAX_RETRY = 3;
    private static final LocalDateTime MIN_SYNC_TIME = LocalDateTime.of(2000, 1, 1, 0, 0);
    private static final DateTimeFormatter REQUEST_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String UNREPLAYABLE_REQUEST_REASON = "UNREPLAYABLE_REQUEST: valid fixed query range required";
    private static final String RECOVERY_BATCH_FAILED_REASON = "RECOVERY_BATCH_FAILED";

    @Resource
    private CpsOrderSyncFailureMapper failureMapper;
    @Resource
    private CpsOrderSyncBatchService batchService;
    @Resource
    private CpsOrderSyncBatchMapper batchMapper;
    @Resource
    private TransactionTemplate transactionTemplate;

    @Override
    public void recordFailure(CpsOrderSyncFailureRecordCommand command) {
        if (command == null || StrUtil.isBlank(command.idempotencyKey())) {
            return;
        }
        if (failureMapper.selectByIdempotencyKey(command.idempotencyKey()) != null) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        CpsOrderSyncFailureDO failure = CpsOrderSyncFailureDO.builder()
                .platformCode(truncate(command.platformCode(), 32))
                .vendorCode(truncate(command.vendorCode(), 64))
                .orderScene(command.orderScene())
                .queryType(truncate(command.queryType(), 16))
                .paginationMode(truncate(command.paginationMode(), 16))
                .pageNo(command.pageNo())
                .nextCursor(truncate(command.nextCursor(), 255))
                .syncBatchNo(truncate(command.syncBatchNo(), 255))
                .failureStage(truncate(command.failureStage(), 32))
                .requestSnapshot(truncate(mask(command.requestSnapshot()), 1000))
                .rawSummary(truncate(mask(command.rawSummary()), 2000))
                .failureReason(truncate(command.failureReason(), 1000))
                .status(STATUS_PENDING)
                .retryCount(0)
                .maxRetryCount(DEFAULT_MAX_RETRY)
                .nextRetryTime(now.plusSeconds(30))
                .idempotencyKey(truncate(command.idempotencyKey(), 128))
                .version(0)
                .build();
        failureMapper.insert(failure);
    }

    @Override
    public void replayFailure(Long id, Long operatorId, String auditNote) {
        CpsOrderSyncFailureDO failure = requireFailure(id);
        int nextRetryCount = value(failure.getRetryCount()) + 1;
        boolean exhausted = nextRetryCount >= maxRetry(failure);
        CpsOrderSyncFailureDO update = CpsOrderSyncFailureDO.builder()
                .id(id)
                .status(exhausted ? STATUS_DEAD : STATUS_RETRYING)
                .retryCount(nextRetryCount)
                .nextRetryTime(exhausted ? null : LocalDateTime.now())
                .lastReplayTime(LocalDateTime.now())
                .replayOperatorId(operatorId)
                .replayAuditNote(truncate(auditNote, 500))
                .version(failure.getVersion())
                .build();
        failureMapper.updateById(update);
    }

    @Override
    public void scheduleNextRetry(Long id, String failureReason) {
        CpsOrderSyncFailureDO failure = requireFailure(id);
        int nextRetryCount = value(failure.getRetryCount()) + 1;
        boolean exhausted = nextRetryCount >= maxRetry(failure);
        CpsOrderSyncFailureDO update = CpsOrderSyncFailureDO.builder()
                .id(id)
                .status(exhausted ? STATUS_DEAD : STATUS_RETRYING)
                .retryCount(nextRetryCount)
                .failureReason(truncate(failureReason, 1000))
                .nextRetryTime(exhausted ? null : LocalDateTime.now().plusSeconds(backoffSeconds(nextRetryCount)))
                .version(failure.getVersion())
                .build();
        failureMapper.updateById(update);
    }

    @Override
    public int compensateDueFailures(Integer limit) {
        List<CpsOrderSyncFailureDO> failures = failureMapper.selectDueRetryFailures(LocalDateTime.now(), limit);
        for (CpsOrderSyncFailureDO failure : failures) {
            compensateSingleFailure(failure);
        }
        return failures.size();
    }

    private void compensateSingleFailure(CpsOrderSyncFailureDO failure) {
        if (failure == null || failure.getId() == null) {
            return;
        }
        if (failure.getRecoveryBatchId() == null) {
            Long recoveryBatchId;
            try {
                ReplayRange range = parseReplayRange(failure);
                // Execute @Transactional batchService.create outside transactionTemplate so any validation
                // failure rolls back only its own transaction instead of marking the outer tx rollback-only.
                CpsOrderSyncBatchDO createdBatch = batchService.create(
                        failure.getPlatformCode(),
                        failure.getVendorCode(),
                        "FAILURE_RECOVERY",
                        range.queryType(),
                        range.start(),
                        range.end());
                recoveryBatchId = Objects.requireNonNull(createdBatch, "recovery batch must not be null").getId();
                Objects.requireNonNull(recoveryBatchId, "recovery batch id must not be null");
            } catch (IllegalArgumentException | DateTimeParseException | NullPointerException invalid) {
                updateFailureInTransaction(failure.getId(), current -> {
                    if (current.getRecoveryBatchId() != null) {
                        syncFromRecoveryBatch(current);
                    } else {
                        current.setStatus(STATUS_DEAD);
                        current.setNextRetryTime(null);
                        current.setFailureReason(UNREPLAYABLE_REQUEST_REASON);
                    }
                });
                return;
            }
            updateFailureInTransaction(failure.getId(), current -> {
                if (current.getRecoveryBatchId() != null) {
                    syncFromRecoveryBatch(current);
                } else {
                    current.setRecoveryBatchId(recoveryBatchId);
                    current.setStatus(STATUS_RETRYING);
                    current.setNextRetryTime(LocalDateTime.now().plusMinutes(1));
                }
            });
            return;
        }
        updateFailureInTransaction(failure.getId(), current -> {
            if (current.getRecoveryBatchId() != null) {
                syncFromRecoveryBatch(current);
            }
        });
    }

    private void updateFailureInTransaction(Long failureId, java.util.function.Consumer<CpsOrderSyncFailureDO> updater) {
        transactionTemplate.executeWithoutResult(tx -> {
            CpsOrderSyncFailureDO current = failureMapper.selectOne(
                    new LambdaQueryWrapperX<CpsOrderSyncFailureDO>()
                            .eq(CpsOrderSyncFailureDO::getId, failureId)
                            .last("FOR UPDATE"));
            if (current == null || STATUS_SUCCESS.equals(current.getStatus()) || STATUS_DEAD.equals(current.getStatus())) {
                return;
            }
            updater.accept(current);
            failureMapper.updateById(current);
        });
    }

    private void syncFromRecoveryBatch(CpsOrderSyncFailureDO current) {
        CpsOrderSyncBatchDO batch = batchMapper.selectById(current.getRecoveryBatchId());
        if (batch == null || STATUS_DEAD.equals(batch.getStatus()) || "CANCELLED".equals(batch.getStatus())) {
            current.setStatus(STATUS_DEAD);
            current.setNextRetryTime(null);
            current.setFailureReason(RECOVERY_BATCH_FAILED_REASON);
        } else if (STATUS_SUCCESS.equals(batch.getStatus())) {
            current.setStatus(STATUS_SUCCESS);
            current.setNextRetryTime(null);
        } else {
            current.setNextRetryTime(LocalDateTime.now().plusMinutes(1));
        }
    }

    private ReplayRange parseReplayRange(CpsOrderSyncFailureDO failure) {
        if (StrUtil.isBlank(failure.getPlatformCode())) {
            throw new IllegalArgumentException("platformCode is required");
        }
        Map<String, String> request = new HashMap<>();
        for (String part : Objects.toString(failure.getRequestSnapshot(), "").split(",")) {
            int separator = part.indexOf('=');
            if (separator > 0) {
                request.put(part.substring(0, separator).trim(), part.substring(separator + 1).trim());
            }
        }
        LocalDateTime start = LocalDateTime.parse(request.get("startTime"), REQUEST_TIME_FORMAT);
        LocalDateTime end = LocalDateTime.parse(request.get("endTime"), REQUEST_TIME_FORMAT);
        if (!start.isBefore(end) || start.isBefore(MIN_SYNC_TIME) || end.isBefore(MIN_SYNC_TIME)) {
            throw new IllegalArgumentException("invalid replay range");
        }
        Integer queryType = Integer.valueOf(failure.getQueryType());
        return new ReplayRange(queryType, start, end);
    }

    private record ReplayRange(Integer queryType, LocalDateTime start, LocalDateTime end) {
    }

    private CpsOrderSyncFailureDO requireFailure(Long id) {
        CpsOrderSyncFailureDO failure = failureMapper.selectById(id);
        if (failure == null) {
            throw new IllegalArgumentException("order sync failure not found: " + id);
        }
        return failure;
    }

    private int maxRetry(CpsOrderSyncFailureDO failure) {
        return failure.getMaxRetryCount() == null || failure.getMaxRetryCount() <= 0
                ? DEFAULT_MAX_RETRY : failure.getMaxRetryCount();
    }

    private int value(Integer value) {
        return value == null ? 0 : value;
    }

    private long backoffSeconds(int retryCount) {
        return Math.min(3600L, 30L << Math.min(Math.max(retryCount - 1, 0), 7));
    }

    private String mask(String text) {
        if (text == null) {
            return null;
        }
        String masked = text.replaceAll("(?<!\\d)1[3-9]\\d{9}(?!\\d)", "***");
        masked = masked.replaceAll("(?i)(accessToken|token|secret|appSecret)(\\\"?\\s*[:=]\\s*\\\"?)[^,\\\"\\s}]+",
                "$1$2***");
        return masked;
    }

    private String truncate(String value, int maxLength) {
        return StrUtil.isBlank(value) ? value : StrUtil.subWithLength(value, 0, maxLength);
    }
}
