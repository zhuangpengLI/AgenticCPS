package com.qiji.cps.module.cps.dal.mysql.transfer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CpsTransferRecordMigrationSqlTest {

    @Test
    @DisplayName("cps_transfer_record 长链接与口令字段应在全量与增量脚本中扩容为 TEXT")
    void transferRecordLongTextColumns_shouldUseTextInBaselineAndUpgradeSql() throws Exception {
        String baselineSql = compact(readSql("cps-all.sql"));
        String updateSql = compact(readSql("cps-update.sql")).replace("''", "'");

        String createTableSection = extractCreateTable(baselineSql, "cps_transfer_record");
        assertTrue(createTableSection.contains("`promotion_url` text"),
                "baseline cps_transfer_record.promotion_url must use text to support long promotion URLs");
        assertTrue(createTableSection.contains("`original_content` text"),
                "baseline cps_transfer_record.original_content must use text to support long share contents");
        assertTrue(createTableSection.contains("`tao_command` text"),
                "baseline cps_transfer_record.tao_command must use text to support long commands");

        assertIdempotentModifyToText(updateSql, "promotion_url");
        assertIdempotentModifyToText(updateSql, "original_content");
        assertIdempotentModifyToText(updateSql, "tao_command");
    }

    @Test
    @DisplayName("cps_transfer_record.member_id 应在全量与增量脚本中允许为空以支持管理端运营转链")
    void transferRecordMemberId_shouldAllowNullInBaselineAndUpgradeSql() throws Exception {
        String baselineSql = compact(readSql("cps-all.sql"));
        String updateSql = compact(readSql("cps-update.sql")).replace("''", "'");

        String createTableSection = extractCreateTable(baselineSql, "cps_transfer_record");
        assertTrue(createTableSection.contains("`member_id` bigint DEFAULT NULL"),
                "baseline cps_transfer_record.member_id must allow NULL for non-member operational links");

        String check = "table_name = 'cps_transfer_record' AND column_name = 'member_id'";
        String alter = "ALTER TABLE `cps_transfer_record` MODIFY COLUMN `member_id` bigint DEFAULT NULL";
        assertTrue(updateSql.contains(check), "cps-update.sql must check information_schema before altering member_id");
        assertTrue(updateSql.contains(alter), "cps-update.sql must alter cps_transfer_record.member_id to bigint DEFAULT NULL");
    }

    private void assertIdempotentModifyToText(String updateSql, String columnName) {
        String check = "table_name = 'cps_transfer_record' AND column_name = '" + columnName + "'";
        String alter = "ALTER TABLE `cps_transfer_record` MODIFY COLUMN `" + columnName + "` text";
        assertTrue(updateSql.contains(check),
                "cps-update.sql must check information_schema before altering " + columnName);
        assertTrue(updateSql.contains(alter),
                "cps-update.sql must alter cps_transfer_record." + columnName + " to text");
        assertTrue(updateSql.indexOf(check) < updateSql.indexOf(alter),
                "cps-update.sql must guard " + columnName + " alteration before executing it");
    }

    private String extractCreateTable(String sql, String tableName) {
        String marker = "CREATE TABLE `" + tableName + "`";
        int start = sql.indexOf(marker);
        assertTrue(start >= 0, "CREATE TABLE " + tableName + " not found");
        int end = sql.indexOf(";", start);
        assertTrue(end > start, "CREATE TABLE " + tableName + " statement terminator not found");
        return sql.substring(start, end);
    }

    private String compact(String sql) {
        return sql.replaceAll("\\s+", " ").trim();
    }

    private String readSql(String fileName) throws Exception {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            Path direct = current.resolve("sql/module/" + fileName);
            if (Files.exists(direct)) {
                return Files.readString(direct, StandardCharsets.UTF_8);
            }
            Path underBackend = current.resolve("backend/sql/module/" + fileName);
            if (Files.exists(underBackend)) {
                return Files.readString(underBackend, StandardCharsets.UTF_8);
            }
            current = current.getParent();
        }
        throw new AssertionError("Unable to locate sql/module/" + fileName);
    }

}
