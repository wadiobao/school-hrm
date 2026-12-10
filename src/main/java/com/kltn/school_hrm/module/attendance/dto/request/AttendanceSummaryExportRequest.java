package com.kltn.school_hrm.module.attendance.dto.request;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Payload xuất báo cáo tổng hợp chấm công ra file Excel (.xlsx).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceSummaryExportRequest {

    private String fromDate;
    private String toDate;
    private List<SummaryRow> rows;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SummaryRow {
        private String employeeCode;
        private String employeeName;
        private String departmentName;
        private String positionName;
        private int workDays;
        private int onTimeDays;
        private int lateDays;
        private int totalLateMinutes;
        private int earlyDays;
        private int totalEarlyMinutes;
        private int outsideDays;
        private int incompleteDays;
        private int totalWorkedMinutes;
        private String overallLabel;
    }
}
