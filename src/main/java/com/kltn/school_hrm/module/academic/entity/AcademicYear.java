package com.kltn.school_hrm.module.academic.entity;

import java.time.LocalDate;

import com.kltn.school_hrm.shared.entity.base.BaseEntity;
import com.kltn.school_hrm.shared.enums.Enums.AcademicStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Entity quản lý năm học trong hệ thống.
 * Chứa khung thời gian bắt đầu - kết thúc và trạng thái năm học.
 */
@Entity
@Table(name = "academic_years")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class AcademicYear extends BaseEntity {

    @Column(name = "name", length = 30, nullable = false, unique = true)
    private String name;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    /** Ngày bắt đầu kỳ nghỉ hè của năm học (mặc định 01/06 nếu chưa cấu hình) */
    @Column(name = "summer_break_start")
    private LocalDate summerBreakStart;

    /** Ngày kết thúc kỳ nghỉ hè của năm học (mặc định 31/08 nếu chưa cấu hình) */
    @Column(name = "summer_break_end")
    private LocalDate summerBreakEnd;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private AcademicStatus status;

    public LocalDate getEffectiveSummerBreakStart() {
        if (summerBreakStart != null) {
            return summerBreakStart;
        }
        int year = endDate != null ? endDate.getYear() : LocalDate.now().getYear();
        return LocalDate.of(year, 6, 1);
    }

    public LocalDate getEffectiveSummerBreakEnd() {
        if (summerBreakEnd != null) {
            return summerBreakEnd;
        }
        int year = endDate != null ? endDate.getYear() : LocalDate.now().getYear();
        return LocalDate.of(year, 8, 31);
    }
}

