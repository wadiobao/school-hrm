package com.kltn.school_hrm.module.attendance.dto.response;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Kết quả phân ca hàng loạt theo nhân viên hoặc theo chức vụ.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BulkAssignShiftResponse {

    private int targetEmployees;
    private int createdCount;
    private int skippedCount;
    private List<String> skippedReasons;
    private List<EmployeeShiftAssignmentResponse> assignments;
}
