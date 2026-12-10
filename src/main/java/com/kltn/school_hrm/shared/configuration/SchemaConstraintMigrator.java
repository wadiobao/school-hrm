package com.kltn.school_hrm.shared.configuration;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Tự động cập nhật các CHECK constraint của cột enum trên PostgreSQL khi bổ sung giá trị enum mới
 * (Hibernate ddl-auto=update không tự sửa CHECK constraint đã tồn tại trên bảng).
 */
@Slf4j
@Component
@Order(0)
@RequiredArgsConstructor
public class SchemaConstraintMigrator implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        updateStatusCheckConstraint(
                "attendance_records",
                "attendance_records_status_check",
                "'PRESENT', 'LATE', 'EARLY_LEAVE', 'ABSENT', 'INCOMPLETE', 'OUTSIDE_SHIFT'");
        updateStatusCheckConstraint(
                "attendance",
                "attendance_status_check",
                "'PRESENT', 'LATE', 'EARLY_LEAVE', 'ABSENT', 'INCOMPLETE', 'OUTSIDE_SHIFT'");
    }

    private void updateStatusCheckConstraint(String tableName, String constraintName, String allowedValuesSql) {
        try {
            jdbcTemplate.execute("ALTER TABLE " + tableName + " DROP CONSTRAINT IF EXISTS " + constraintName);
            jdbcTemplate.execute("ALTER TABLE " + tableName + " ADD CONSTRAINT " + constraintName
                    + " CHECK (status IN (" + allowedValuesSql + "))");
            log.info("Đã đồng bộ CHECK constraint '{}' trên bảng '{}'.", constraintName, tableName);
        } catch (Exception e) {
            log.warn("Bỏ qua cập nhật constraint '{}' trên bảng '{}': {}", constraintName, tableName, e.getMessage());
        }
    }
}
