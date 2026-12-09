package com.kltn.school_hrm.module.scheduling.event;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.context.ApplicationEvent;

import lombok.Getter;

/**
 * Sự kiện trung tâm được phát ra mỗi khi Thời khóa biểu (TKB) chính thức (PUBLISHED)
 * thay đổi qua Import hoặc Publish. Các module downstream (Teaching, Attendance, Leave, Payroll)
 * lắng nghe sự kiện này để tự động đồng bộ, kiểm tra xung đột và tính lại dữ liệu.
 */
@Getter
public class TimetableChangedEvent extends ApplicationEvent {

    private final Long semesterId;
    private final String semesterName;
    private final LocalDate semesterStartDate;
    private final LocalDate semesterEndDate;
    private final Set<Long> affectedClassIds;
    private final Set<Long> affectedTeacherIds;
    private final String reason;

    private final AtomicInteger recalculatedAttendanceCount = new AtomicInteger(0);
    private final AtomicInteger flaggedPayrollCount = new AtomicInteger(0);
    private final List<String> conflictingLeaveWarnings = new CopyOnWriteArrayList<>();

    public TimetableChangedEvent(
            Object source,
            Long semesterId,
            String semesterName,
            LocalDate semesterStartDate,
            LocalDate semesterEndDate,
            Set<Long> affectedClassIds,
            Set<Long> affectedTeacherIds,
            String reason) {
        super(source);
        this.semesterId = semesterId;
        this.semesterName = semesterName;
        this.semesterStartDate = semesterStartDate;
        this.semesterEndDate = semesterEndDate;
        this.affectedClassIds = affectedClassIds != null ? affectedClassIds : Collections.emptySet();
        this.affectedTeacherIds = affectedTeacherIds != null ? affectedTeacherIds : Collections.emptySet();
        this.reason = reason;
    }

    public void addRecalculatedAttendance(int delta) {
        recalculatedAttendanceCount.addAndGet(delta);
    }

    public void addFlaggedPayroll(int delta) {
        flaggedPayrollCount.addAndGet(delta);
    }

    public void addConflictingLeaveWarning(String warning) {
        if (warning != null && !warning.isBlank()) {
            conflictingLeaveWarnings.add(warning);
        }
    }
}
