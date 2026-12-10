package com.kltn.school_hrm.module.leave.dto.response;

import java.time.LocalDate;
import java.util.List;

import com.kltn.school_hrm.shared.enums.Enums.LeaveCompensationType;
import com.kltn.school_hrm.shared.enums.Enums.RequestStatus;
import com.kltn.school_hrm.shared.enums.Enums.LeaveType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import com.kltn.school_hrm.module.approval.dto.response.ApprovalActionResponse;
import com.kltn.school_hrm.module.approval.dto.response.ApprovalStepResponse;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveResponse {
    private Long id;
    private Long employeeId;
    private String employeeName;
    private String employeeCode;
    private LeaveType leaveType;
    private LocalDate startDate;
    private LocalDate endDate;
    private java.math.BigDecimal totalDays;
    private String reason;
    private LeaveCompensationType compensationType;
    private Long substituteTeacherId;
    private String substituteTeacherName;
    private List<SubstituteAssignmentResponse> substituteAssignments;
    private LocalDate makeupDate;
    private String makeupNote;
    private List<Long> approverId;
    private RequestStatus status;
    private Integer currentLevel;
    private Integer totalLevels;
    private Long currentApproverId;
    private String currentApproverName;
    private String currentLevelName;
    private List<ApprovalStepResponse> approvalSteps;
    private List<ApprovalActionResponse> approvalActions;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SubstituteAssignmentResponse {
        private LocalDate teachingDate;
        private Integer dayOfWeek;
        private Long timeSlotId;
        private Integer periodNumber;
        private String timeSlotRange;
        private String schoolClassName;
        private String subjectName;
        private Long substituteTeacherId;
        private String substituteTeacherName;
        private String substituteTeacherCode;
    }
}


