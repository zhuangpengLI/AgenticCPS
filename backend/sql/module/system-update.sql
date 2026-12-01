-- 系统管理与基础设施增量升级。不要对已有数据库执行 system-all.sql。
SET NAMES utf8mb4;

-- 修改时间：2026-11-26 23:47:17
-- 清理演示任务和已移除的 IoT 模块任务；保留任务执行日志及其他模块任务状态。
-- 停机升级时执行。本脚本会清理 Quartz 持久化调度，禁止在调度器运行时直接执行。
-- 在线清理请先使用后台 /admin-api/infra/job/delete-list 接口，保证 Quartz 缓存同步。
-- 当前所有 profile 使用 schedulerName；若自定义调度器名称，先对应修改以下 SCHED_NAME 条件。
START TRANSACTION;
-- BEGIN RETIRED JOB CLEANUP
UPDATE `infra_job`
SET `deleted` = b'1', `status` = 2, `updater` = 'system', `update_time` = NOW()
WHERE `deleted` = b'0'
  AND `handler_name` IN ('demoJob', 'iotDeviceOfflineCheckJob', 'iotOtaUpgradeJob');

DELETE FROM `QRTZ_CRON_TRIGGERS`
WHERE `SCHED_NAME` = 'schedulerName' AND `TRIGGER_GROUP` = 'DEFAULT'
  AND `TRIGGER_NAME` IN ('demoJob', 'iotDeviceOfflineCheckJob', 'iotOtaUpgradeJob');
DELETE FROM `QRTZ_SIMPLE_TRIGGERS`
WHERE `SCHED_NAME` = 'schedulerName' AND `TRIGGER_GROUP` = 'DEFAULT'
  AND `TRIGGER_NAME` IN ('demoJob', 'iotDeviceOfflineCheckJob', 'iotOtaUpgradeJob');
DELETE FROM `QRTZ_SIMPROP_TRIGGERS`
WHERE `SCHED_NAME` = 'schedulerName' AND `TRIGGER_GROUP` = 'DEFAULT'
  AND `TRIGGER_NAME` IN ('demoJob', 'iotDeviceOfflineCheckJob', 'iotOtaUpgradeJob');
DELETE FROM `QRTZ_BLOB_TRIGGERS`
WHERE `SCHED_NAME` = 'schedulerName' AND `TRIGGER_GROUP` = 'DEFAULT'
  AND `TRIGGER_NAME` IN ('demoJob', 'iotDeviceOfflineCheckJob', 'iotOtaUpgradeJob');
DELETE FROM `QRTZ_TRIGGERS`
WHERE `SCHED_NAME` = 'schedulerName' AND `TRIGGER_GROUP` = 'DEFAULT'
  AND `TRIGGER_NAME` IN ('demoJob', 'iotDeviceOfflineCheckJob', 'iotOtaUpgradeJob');
DELETE FROM `QRTZ_JOB_DETAILS`
WHERE `SCHED_NAME` = 'schedulerName' AND `JOB_GROUP` = 'DEFAULT'
  AND `JOB_NAME` IN ('demoJob', 'iotDeviceOfflineCheckJob', 'iotOtaUpgradeJob');
-- END RETIRED JOB CLEANUP
COMMIT;

-- ============================================================
-- 修改时间：2026-11-26 23:47:17
-- 目的：清理演示任务和已移除IoT模块的定时任务及Quartz持久化调度
-- ============================================================
INSERT INTO `system_schema_version` (`module`, `version`, `schema_update_time`, `script_source`, `description`, `status`, `tenant_id`, `deleted`, `creator`, `updater`)
SELECT 'system', 'v2.0.1', '2026-11-26 23:47:17', 'system-update.sql', '清理演示任务和已移除IoT模块的定时任务及Quartz持久化调度', 'SUCCESS', 0, b'0', 'system', 'system'
WHERE NOT EXISTS (
  SELECT 1 FROM `system_schema_version` WHERE `module` = 'system' AND `version` = 'v2.0.1' AND `schema_update_time` = '2026-11-26 23:47:17'
);
