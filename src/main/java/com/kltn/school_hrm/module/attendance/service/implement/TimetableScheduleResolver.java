package com.kltn.school_hrm.module.attendance.service.implement;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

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
 * Thời khóa biểu (PUBLISHED) làm nguồn chuẩn, fallback về ca làm việc cố định nếu nhân sự không thuộc TKB.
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

    public record SessionSlotInfo(
            String label,
            String source,
            boolean outsideShift) {
    }

    /**
     * Xác định mỗi phiên check-in/out cụ thể thuộc tiết TKB nào, ca làm việc nào, hay nằm ngoài ca làm.
     */
    public SessionSlotInfo resolveSessionSlot(
            Long employeeId,
            LocalDate workDate,
            LocalDateTime checkIn,
            LocalDateTime checkOut,
            EmployeeShiftAssignment fallbackAssignment) {
        if (employeeId == null || workDate == null) {
            return new SessionSlotInfo("Không xác định", "NONE", false);
        }

        LocalTime sStart = checkIn != null ? checkIn.toLocalTime() : (checkOut != null ? checkOut.toLocalTime() : null);
        LocalTime sEnd = checkOut != null ? checkOut.toLocalTime() : sStart;

        List<TimetableEntry> publishedEntries = findBestPublishedEntries(workDate);
        if (!publishedEntries.isEmpty()) {
            int dow = workDate.getDayOfWeek().getValue();
            boolean hasAnyTimetableEntry = false;
            List<TimetableEntry> dayEntries = new ArrayList<>();

            for (TimetableEntry te : publishedEntries) {
                Employee effectiveTeacher = te.getSubstituteTeacher() != null
                        ? te.getSubstituteTeacher()
                        : (te.getTeachingAssignment() != null ? te.getTeachingAssignment().getTeacher() : null);
                if (effectiveTeacher == null || !employeeId.equals(effectiveTeacher.getId())) {
                    continue;
                }
                hasAnyTimetableEntry = true;
                if (te.getDayOfWeek() != null && te.getDayOfWeek().equals(dow) && te.getTimeSlot() != null) {
                    dayEntries.add(te);
                }
            }

            if (hasAnyTimetableEntry) {
                if (dayEntries.isEmpty()) {
                    return new SessionSlotInfo("Ngoài lịch TKB (ngày không có tiết dạy)", "TIMETABLE", true);
                }

                dayEntries.sort(Comparator.comparing(
                        te -> te.getTimeSlot().getPeriodNumber(), Comparator.nullsLast(Comparator.naturalOrder())));

                LocalTime dayMinStart = dayEntries.stream()
                        .map(te -> te.getTimeSlot().getStartTime())
                        .filter(t -> t != null).min(LocalTime::compareTo).orElse(null);
                LocalTime dayMaxEnd = dayEntries.stream()
                        .map(te -> te.getTimeSlot().getEndTime())
                        .filter(t -> t != null).max(LocalTime::compareTo).orElse(null);

                // Tìm các tiết TKB giao với khoảng [sStart, sEnd] (nới đệm 15 phút đầu/cuối để khớp quét sớm/muộn)
                List<TimetableEntry> matched = new ArrayList<>();
                if (sStart != null && sEnd != null) {
                    for (TimetableEntry te : dayEntries) {
                        LocalTime tsStart = te.getTimeSlot().getStartTime();
                        LocalTime tsEnd = te.getTimeSlot().getEndTime();
                        if (tsStart == null || tsEnd == null) continue;
                        LocalTime bufferedStart = tsStart.isAfter(LocalTime.of(0, 15)) ? tsStart.minusMinutes(15) : LocalTime.MIN;
                        LocalTime bufferedEnd = tsEnd.isBefore(LocalTime.of(23, 44)) ? tsEnd.plusMinutes(15) : LocalTime.MAX;
                        if (!sEnd.isBefore(bufferedStart) && !sStart.isAfter(bufferedEnd)) {
                            matched.add(te);
                        }
                    }
                }

                if (!matched.isEmpty()) {
                    return new SessionSlotInfo(formatTimetableEntriesLabel(matched), "TIMETABLE", false);
                }

                // Kiểm tra phiên có nằm trong khoảng chung cả ngày dạy không (vd: giữa các tiết)
                if (sStart != null && sEnd != null && dayMinStart != null && dayMaxEnd != null) {
                    LocalTime dayBufStart = dayMinStart.isAfter(LocalTime.of(0, 15)) ? dayMinStart.minusMinutes(15) : LocalTime.MIN;
                    LocalTime dayBufEnd = dayMaxEnd.isBefore(LocalTime.of(23, 44)) ? dayMaxEnd.plusMinutes(15) : LocalTime.MAX;
                    if (!sEnd.isBefore(dayBufStart) && !sStart.isAfter(dayBufEnd)) {
                        return new SessionSlotInfo(formatTimetableEntriesLabel(dayEntries), "TIMETABLE", false);
                    }
                }

                String expectedRange = (dayMinStart != null && dayMaxEnd != null)
                        ? String.format("TKB ngày: %s–%s", dayMinStart.format(TIME_FMT), dayMaxEnd.format(TIME_FMT))
                        : "Ngoài lịch TKB";
                return new SessionSlotInfo("Ngoài khung giờ " + expectedRange, "TIMETABLE", true);
            }
        }

        // Nhân sự hành chính / không có TKB -> đối chiếu theo Ca làm việc cố định
        if (fallbackAssignment != null && fallbackAssignment.getShift() != null) {
            Shift s = fallbackAssignment.getShift();
            String startStr = s.getStartTime() != null ? s.getStartTime().format(TIME_FMT) : "--";
            String endStr = s.getEndTime() != null ? s.getEndTime().format(TIME_FMT) : "--";
            String shiftDesc = String.format("%s (%s–%s)", s.getName(), startStr, endStr);

            boolean isDayShift = !Boolean.TRUE.equals(s.getOverNight());
            if (isDayShift && s.getStartTime() != null && s.getEndTime() != null) {
                LocalDateTime expStart = workDate.atTime(s.getStartTime());
                LocalDateTime expEnd = workDate.atTime(s.getEndTime());
                boolean outside = (checkIn != null && checkIn.isAfter(expEnd))
                        || (checkOut != null && checkOut.isBefore(expStart))
                        || (checkOut == null && checkIn != null && checkIn.isBefore(expStart.minusHours(2)));
                if (outside) {
                    return new SessionSlotInfo("Ngoài ca làm — " + shiftDesc, "SHIFT", true);
                }
            }
            return new SessionSlotInfo("Ca: " + shiftDesc, "SHIFT", false);
        }

        return new SessionSlotInfo("Ngoài ca làm / Ngày nghỉ", "NONE", true);
    }

    private String formatTimetableEntriesLabel(List<TimetableEntry> entries) {
        Integer minP = null;
        Integer maxP = null;
        LocalTime minStart = null;
        LocalTime maxEnd = null;
        Set<String> classSubjects = new LinkedHashSet<>();

        for (TimetableEntry te : entries) {
            TimeSlot ts = te.getTimeSlot();
            if (ts != null) {
                if (ts.getPeriodNumber() != null) {
                    minP = (minP == null) ? ts.getPeriodNumber() : Math.min(minP, ts.getPeriodNumber());
                    maxP = (maxP == null) ? ts.getPeriodNumber() : Math.max(maxP, ts.getPeriodNumber());
                }
                if (ts.getStartTime() != null && (minStart == null || ts.getStartTime().isBefore(minStart))) {
                    minStart = ts.getStartTime();
                }
                if (ts.getEndTime() != null && (maxEnd == null || ts.getEndTime().isAfter(maxEnd))) {
                    maxEnd = ts.getEndTime();
                }
            }
            if (te.getTeachingAssignment() != null) {
                String cls = te.getTeachingAssignment().getSchoolClass() != null
                        ? te.getTeachingAssignment().getSchoolClass().getName() : null;
                String subj = te.getTeachingAssignment().getSubjectName();
                if (cls != null && subj != null) {
                    classSubjects.add(cls + " - " + subj);
                } else if (cls != null) {
                    classSubjects.add(cls);
                }
            }
        }

        String periodStr = (minP != null && maxP != null)
                ? (minP.equals(maxP) ? "Tiết " + minP : "Tiết " + minP + "–" + maxP)
                : "Theo TKB";
        String timeStr = (minStart != null && maxEnd != null)
                ? String.format(" (%s–%s)", minStart.format(TIME_FMT), maxEnd.format(TIME_FMT))
                : "";
        String detailStr = !classSubjects.isEmpty() ? " • " + String.join(", ", classSubjects) : "";
        return "TKB: " + periodStr + timeStr + detailStr;
    }

    public ResolvedSchedule resolveSchedule(
            Long employeeId,
            LocalDate workDate,
            EmployeeShiftAssignment fallbackAssignment) {
        if (employeeId == null || workDate == null) {
            return fallbackOnly(fallbackAssignment);
        }

        List<TimetableEntry> publishedEntries = findBestPublishedEntries(workDate);
        if (!publishedEntries.isEmpty()) {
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

            // Giáo viên có lịch TKB trong học kỳ nhưng ngày workDate không có tiết giảng dạy:
            // Không ép dùng ca hành chính 07:00-17:00 mà ghi nhận là ngày trống lịch TKB.
            if (hasAnyTimetableEntry) {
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

    /**
     * Tìm danh sách TimetableEntry PUBLISHED phù hợp nhất cho ngày workDate:
     * 1. Ưu tiên học kỳ chứa workDate (ưu tiên ACTIVE trước) và thực sự có TKB PUBLISHED.
     * 2. Nếu workDate nằm ngoài khoảng ngày của các học kỳ trong DB (ví dụ test trên ngày hiện tại với dữ liệu năm học cũ),
     *    fallback sang học kỳ ACTIVE có TKB PUBLISHED, sau đó là học kỳ mới nhất có TKB PUBLISHED.
     */
    private List<TimetableEntry> findBestPublishedEntries(LocalDate workDate) {
        List<Semester> all = semesterRepository.findAll();
        if (all == null || all.isEmpty()) {
            return Collections.emptyList();
        }

        List<Semester> ordered = all.stream()
                .sorted(Comparator
                        .<Semester, Integer>comparing(s -> {
                            boolean inRange = s.getStartDate() != null && s.getEndDate() != null
                                    && !workDate.isBefore(s.getStartDate()) && !workDate.isAfter(s.getEndDate());
                            boolean active = s.getStatus() == AcademicStatus.ACTIVE;
                            if (inRange && active) return 0;
                            if (inRange) return 1;
                            if (active) return 2;
                            return 3;
                        })
                        .thenComparing(Semester::getStartDate, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Semester::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        for (Semester sem : ordered) {
            List<TimetableEntry> entries = timetableEntryRepository.findEntriesBySemesterAndStatus(
                    sem.getId(), TimetableStatus.PUBLISHED);
            if (entries != null && !entries.isEmpty()) {
                return entries;
            }
        }
        return Collections.emptyList();
    }
}
