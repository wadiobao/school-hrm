package com.kltn.school_hrm.module.leave.dto.response;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.kltn.school_hrm.shared.enums.Enums.TimeSlotSession;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO phản hồi danh sách giáo viên dạy thay cùng Khoa/Bộ môn và chi tiết lịch rảnh
 * theo Thời khóa biểu học kỳ cũng như trạng thái xung đột trong khoảng ngày xin nghỉ.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubstituteAvailabilityResponse {

    private Long requesterId;
    private String requesterName;
    private String requesterCode;
    private Long departmentId;
    private String departmentName;

    private Long semesterId;
    private String semesterName;

    private LocalDate startDate;
    private LocalDate endDate;

    /** Danh sách các tiết dạy của người xin nghỉ cần người dạy thay trong khoảng [startDate, endDate]. */
    private List<ScheduledLessonItem> requesterLessonsInRange;

    /** Danh sách các ứng viên giáo viên dạy thay thuộc cùng Khoa/Bộ môn. */
    private List<CandidateAvailability> candidates;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PeriodBrief {
        private Long timeSlotId;
        private Integer periodNumber;
        private TimeSlotSession session;
        private String timeSlotRange;
        private String schoolClassName;
        private String subjectName;
        private Long teachingAssignmentId;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class LessonCandidateStatus {
        private Long employeeId;
        private String employeeCode;
        private String fullName;
        private String positionName;
        private boolean available;
        private String reason;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ScheduledLessonItem {
        private LocalDate date;
        private Integer dayOfWeek;
        private Long timeSlotId;
        private Integer periodNumber;
        private TimeSlotSession session;
        private String timeSlotRange;
        private String schoolClassName;
        private String subjectName;
        private Long teachingAssignmentId;
        /** Danh sách ứng viên cùng khoa và trạng thái rảnh/bận chính xác tại tiết học này. */
        private List<LessonCandidateStatus> candidateStatuses;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CandidateDateStatus {
        private LocalDate date;
        private Integer dayOfWeek;
        /** FREE_ALL_DAY, FREE_NEEDED_PERIODS, CONFLICT, ON_LEAVE, NO_CLASS_NEEDED */
        private String status;
        private List<Integer> busyPeriods;
        private List<Integer> neededPeriods;
        private List<Integer> conflictPeriods;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CandidateAvailability {
        private Long employeeId;
        private String employeeCode;
        private String fullName;
        private String positionName;
        private int totalWeeklyPeriods;

        /** Các thứ trong tuần (1=Thứ 2 .. 6=Thứ 7) mà giáo viên rảnh hoàn toàn 0 tiết trên TKB. */
        private List<Integer> freeDaysOfWeek;

        /** Lịch dạy cố định theo từng thứ trong tuần (1..6) từ TKB học kỳ. */
        private Map<Integer, List<PeriodBrief>> weeklySchedule;

        /** Đủ điều kiện dạy thay trong khoảng ngày đã chọn hay không. */
        private boolean eligible;

        /** WEEKLY_VIEW, FREE_ON_TARGET_DAYS, AVAILABLE_NO_CONFLICT, CONFLICT_TIMETABLE, ON_LEAVE */
        private String availabilityStatus;

        /** Mô tả chi tiết các điểm trùng tiết hoặc trùng ngày nghỉ phép. */
        private List<String> conflicts;

        /** Trạng thái rảnh/bận từng ngày cụ thể trong khoảng [startDate, endDate]. */
        private List<CandidateDateStatus> dateStatuses;
    }
}
