package com.kltn.school_hrm.module.leave.dto.request;

import java.time.LocalDate;
import java.util.List;

import com.kltn.school_hrm.shared.enums.Enums.LeaveCompensationType;
import com.kltn.school_hrm.shared.enums.Enums.LeaveType;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveCreateRequest {
    @NotNull(message = "Employee ID is required")
    private Long employeeId;

    @NotNull(message = "Leave type is required")
    private LeaveType leaveType;

    @NotNull(message = "Start date is required")
    private LocalDate startDate;

    @NotNull(message = "End date is required")
    private LocalDate endDate;

    private String reason;

    private LeaveCompensationType compensationType;

    private Long substituteTeacherId;

    /** Phân công giáo viên dạy thay chi tiết theo từng tiết học cụ thể trong khoảng ngày nghỉ */
    private List<SubstitutePeriodItem> substituteAssignments;

    private LocalDate makeupDate;

    private String makeupNote;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SubstitutePeriodItem {
        private LocalDate teachingDate;
        private Long timeSlotId;
        private Integer periodNumber;
        private Long teachingAssignmentId;
        private Long substituteTeacherId;
    }
}
