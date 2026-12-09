package com.kltn.school_hrm.module.attendance.service.implement;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.kltn.school_hrm.module.academic.entity.Semester;
import com.kltn.school_hrm.module.academic.repository.SemesterRepository;
import com.kltn.school_hrm.module.attendance.entity.EmployeeShiftAssignment;
import com.kltn.school_hrm.module.attendance.entity.Shift;
import com.kltn.school_hrm.module.employee.entity.Employee;
import com.kltn.school_hrm.module.scheduling.entity.TimeSlot;
import com.kltn.school_hrm.module.scheduling.entity.TimetableEntry;
import com.kltn.school_hrm.module.scheduling.repository.TimetableEntryRepository;
import com.kltn.school_hrm.shared.enums.Enums.AcademicStatus;
import com.kltn.school_hrm.shared.enums.Enums.TimetableStatus;

import lombok.RequiredArgsConstructor;

/**
 * Xác định khung giờ làm việc chuẩn của giáo viên trong một ngày cụ thể dựa trên
 * Thời khóa biểu (PUBLISHED) làm nguồn chuẩn, fallback về ca làm việc cố định nếu không có TKB.
 */
@Service
@RequiredArgsConstructor
public class TimetableScheduleResolver {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final int DEFAULT_TIMETABLE_GRACE_MINUTES = 5;

    private final SemesterRepository semesterRepository;
    private final TimetableEntryRepository timetableEntryRepository;

    public record ResolvedSchedule(
            Shift effectiveShift,
            String label,
            boolean fromTimetable,
            boolean freeTimetableDay) {
    }

    public ResolvedSchedule resolveSchedule(
            Long employeeId,
            LocalDate workDate,
            EmployeeShiftAssignment fallbackAssignment) {
        if (employeeId == null || workDate == null) {
            return fallbackOnly(fallbackAssignment);
        }

        Optional<Semester> semesterOpt = findSemesterForDate(workDate);
        if (semesterOpt.isPresent()) {
            List<TimetableEntry> publishedEntries = timetableEntryRepository.findEntriesBySemesterAndStatus(
                    semesterOpt.get().getId(), TimetableStatus.PUBLISHED);

            int dow = workDate.getDayOfWeek().getValue();
            boolean hasAnyTimetableEntry = false;
            LocalTime minStart = null;
            LocalTime maxEnd = null;
            Integer minPeriod = null;
            Integer maxPeriod = null;

            for (TimetableEntry te : publishedEntries) {
                Employee effectiveTeacher = te.getSubstituteTeacher() != null
                        ? te.getSubstituteTeacher()
                        : (te.getTeachingAssignment() != null ? te.getTeachingAssignment().getTeacher() : null);
                if (effectiveTeacher == null || !employeeId.equals(effectiveTeacher.getId())) {
                    continue;
                }
                hasAnyTimetableEntry = true;

                if (te.getDayOfWeek() != null && te.getDayOfWeek().equals(dow) && te.getTimeSlot() != null) {
                    TimeSlot ts = te.getTimeSlot();
                    if (ts.getStartTime() != null && (minStart == null || ts.getStartTime().isBefore(minStart))) {
                        minStart = ts.getStartTime();
                    }
                    if (ts.getEndTime() != null && (maxEnd == null || ts.getEndTime().isAfter(maxEnd))) {
                        maxEnd = ts.getEndTime();
                    }
                    if (ts.getPeriodNumber() != null) {
                        minPeriod = (minPeriod == null) ? ts.getPeriodNumber() : Math.min(minPeriod, ts.getPeriodNumber());
                        maxPeriod = (maxPeriod == null) ? ts.getPeriodNumber() : Math.max(maxPeriod, ts.getPeriodNumber());
                    }
                }
            }

            if (minStart != null && maxEnd != null) {
                int grace = (fallbackAssignment != null
                        && fallbackAssignment.getShift() != null
                        && fallbackAssignment.getShift().getGraceMinutes() != null)
                                ? fallbackAssignment.getShift().getGraceMinutes()
                                : DEFAULT_TIMETABLE_GRACE_MINUTES;

                String periodRange = (minPeriod != null && maxPeriod != null)
                        ? (minPeriod.equals(maxPeriod) ? "Tiết " + minPeriod : "Tiết " + minPeriod + "–" + maxPeriod)
                        : "Theo TKB";
                String label = String.format("TKB: %s (%s–%s)",
                        periodRange, minStart.format(TIME_FMT), maxEnd.format(TIME_FMT));

                Shift dynamicShift = Shift.builder()
                        .name(label)
                        .startTime(minStart)
                        .endTime(maxEnd)
                        .graceMinutes(grace)
                        .breakMinutes(0)
                        .overNight(false)
                        .isActive(true)
                        .build();

                return new ResolvedSchedule(dynamicShift, label, true, false);
            }

            if (hasAnyTimetableEntry && (fallbackAssignment == null || fallbackAssignment.getShift() == null)) {
                return new ResolvedSchedule(null, "Không có tiết TKB", true, true);
            }
        }

        return fallbackOnly(fallbackAssignment);
    }

    private ResolvedSchedule fallbackOnly(EmployeeShiftAssignment fallbackAssignment) {
        if (fallbackAssignment != null && fallbackAssignment.getShift() != null) {
            Shift s = fallbackAssignment.getShift();
            String label = String.format("Ca: %s (%s–%s)",
                    s.getName(),
                    s.getStartTime() != null ? s.getStartTime().format(TIME_FMT) : "--",
                    s.getEndTime() != null ? s.getEndTime().format(TIME_FMT) : "--");
            return new ResolvedSchedule(s, label, false, false);
        }
        return new ResolvedSchedule(null, null, false, false);
    }

    private Optional<Semester> findSemesterForDate(LocalDate workDate) {
        List<Semester> all = semesterRepository.findAll();
        return all.stream()
                .filter(s -> s.getStartDate() != null && s.getEndDate() != null
                        && !workDate.isBefore(s.getStartDate()) && !workDate.isAfter(s.getEndDate()))
                .sorted((a, b) -> {
                    boolean aActive = a.getStatus() == AcademicStatus.ACTIVE;
                    boolean bActive = b.getStatus() == AcademicStatus.ACTIVE;
                    return Boolean.compare(bActive, aActive);
                })
                .findFirst();
    }
}
