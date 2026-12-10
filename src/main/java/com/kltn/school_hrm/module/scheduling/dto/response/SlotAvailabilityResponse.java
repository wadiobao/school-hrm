package com.kltn.school_hrm.module.scheduling.dto.response;

import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Phản hồi kiểm tra logic & lịch khả dụng cho một ô (Thứ, Tiết) khi nhập Thời khóa biểu thủ công.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SlotAvailabilityResponse {

    private Long timetableId;
    private Long schoolClassId;
    private String schoolClassName;
    private Integer classCapacity;
    private Long semesterId;
    private Integer dayOfWeek;
    private Long timeSlotId;
    private Integer periodNumber;
    private String timeSlotRange;

    private boolean classSlotOccupied;
    private String classSlotConflictDetail;

    @Builder.Default
    private List<AssignmentOption> assignments = new ArrayList<>();

    @Builder.Default
    private List<TeacherOption> teachers = new ArrayList<>();

    @Builder.Default
    private List<ClassroomOption> classrooms = new ArrayList<>();

    @Builder.Default
    private List<SubjectOption> subjects = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AssignmentOption {
        private Long assignmentId;
        private Long subjectId;
        private String subjectCode;
        private String subjectName;
        private Long teacherId;
        private String teacherCode;
        private String teacherName;
        private int scheduledPeriods;
        private Integer plannedPeriods;
        private boolean exceedsPlan;
        private boolean teacherAvailable;
        private String teacherConflictReason;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TeacherOption {
        private Long teacherId;
        private String teacherCode;
        private String teacherName;
        private String departmentName;
        private int weeklyPeriods;
        private boolean available;
        private String conflictReason;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ClassroomOption {
        private Long classroomId;
        private String code;
        private String name;
        private Integer capacity;
        private String status;
        private boolean available;
        private boolean enoughCapacity;
        private String conflictReason;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SubjectOption {
        private Long subjectId;
        private String code;
        private String name;
    }
}
