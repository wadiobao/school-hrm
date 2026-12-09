package com.kltn.school_hrm.module.scheduling.dto.response;

import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Kết quả chi tiết sau khi Import Thời khóa biểu từ file Excel (.xlsx/.xls) hoặc CSV (.csv).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TimetableImportResultResponse {

    private boolean success;
    private Long semesterId;
    private String semesterName;
    private int totalRowsRead;
    private int totalPeriodsImported;
    private int totalClassesImported;
    private int totalAssignmentsSynced;
    private int totalAssignmentsTerminated;
    private int recalculatedAttendanceCount;
    private int flaggedPayrollCount;
    private long executionTimeMs;

    @Builder.Default
    private List<String> errors = new ArrayList<>();

    @Builder.Default
    private List<String> warnings = new ArrayList<>();

    @Builder.Default
    private List<String> conflictingLeaveWarnings = new ArrayList<>();
}
