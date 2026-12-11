package com.kltn.school_hrm.module.scheduling.dto.response;

import java.time.LocalDate;
import java.util.List;

import com.kltn.school_hrm.shared.enums.Enums.TimeSlotSession;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO phản hồi Thời khóa biểu hiển thị theo lịch Tháng / Năm dương lịch
 * cho cả góc nhìn Giáo viên (Tab 1) và Lớp học (Tab 2).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MonthlyTimetableResponse {

    private int year;
    private int month;
    private LocalDate monthStart;
    private LocalDate monthEnd;

    /** "TEACHER" hoặc "CLASS" */
    private String mode;

    /** "PUBLISHED", "DRAFT", hoặc "ARCHIVED" */
    private String displayStatus;

    /** "ALL", "DEPARTMENT", hoặc "INDIVIDUAL" */
    private String viewScope;

    private String schoolClassName;
    private List<String> semesterNames;
    private LocalDate semesterStartDate;
    private LocalDate semesterEndDate;

    private int totalTeachingDays;
    private int totalPeriods;
    private int totalLeaveAffectedPeriods;

    private List<MonthlyDayItem> days;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MonthlyDayItem {
        private LocalDate date;
        private int dayOfMonth;
        /** 1 = Thứ 2 .. 7 = Chủ nhật (ISO-8601) */
        private int dayOfWeek;
        private boolean inSemester;
        private Long semesterId;
        private String semesterName;
        private boolean today;
        private boolean sunday;
        private List<MonthlyPeriodItem> entries;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MonthlyPeriodItem {
        private Long entryId;
        private Integer periodNumber;
        private Long timeSlotId;
        private String timeSlotRange;
        private TimeSlotSession session;

        private Long schoolClassId;
        private String schoolClassName;
        private String subjectName;
        private String classroomCode;

        private Long teacherId;
        private String teacherCode;
        private String teacherName;

        private Long substituteTeacherId;
        private String substituteTeacherName;

        /** Giáo viên chính đang nghỉ phép vào ngày này */
        private boolean onLeave;
        /** Đây là tiết giáo viên đi dạy thay cho người khác */
        private boolean substituteDuty;
        private String leaveNote;
    }
}
