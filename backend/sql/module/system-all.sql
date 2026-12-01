-- 系统管理与基础设施完整初始化入口，复用已有系统基线，避免复制表结构。
-- 使用 mysql 客户端从仓库根目录执行：SOURCE backend/sql/module/system-all.sql;
-- Version: 2.0.1
-- Date: 2026-11-26 23:47:17
SOURCE backend/sql/mysql/ruoyi-vue-pro.sql;
