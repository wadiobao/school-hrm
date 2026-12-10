package com.kltn.school_hrm.module.attendance.service.implement;

import java.time.LocalDate;
import java.util.List;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.kltn.school_hrm.module.attendance.dto.response.AttendanceCalculationResult;
import com.kltn.school_hrm.module.attendance.entity.Attendance;
import com.kltn.school_hrm.module.attendance.entity.AttendanceRecord;
import com.kltn.school_hrm.module.attendance.entity.EmployeeShiftAssignment;
import com.kltn.school_hrm.module.attendance.repository.AttendanceRecordRepository;
import com.kltn.school_hrm.module.attendance.repository.AttendanceRepository;
import com.kltn.school_hrm.module.attendance.repository.EmployeeShiftAssignmentRepository;
import com.kltn.school_hrm.module.attendance.service.AttendanceCalculationService;
import com.kltn.school_hrm.module.scheduling.event.TimetableChangedEvent;
import com.kltn.school_hrm.shared.enums.Enums.AttendanceStatus;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Lắng nghe sự kiện TKB thay đổi (TimetableChangedEvent) để tự động tính lại
 * các bản ghi chấm công (lateMinutes, earlyLeaveMinutes, status) trong học kỳ theo khung giờ TKB mới.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TimetableAttendanceSyncListener {

    private final AttendanceRepository attendanceRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final EmployeeShiftAssignmentRepository assignmentRepository;
    private final AttendanceCalculationService calculationService;
    private final TimetableScheduleResolver timetableScheduleResolver;

    @EventListener
    @Transactional(rollbackFor = Exception.class)
    public void onTimetableChanged(TimetableChangedEvent event) {
        if (event.getSemesterStartDate() == null || event.getSemesterEndDate() == null
                || event.getAffectedTeacherIds() == null || event.getAffectedTeacherIds().isEmpty()) {
            return;
        }

        LocalDate start = event.getSemesterStartDate();
        LocalDate end = event.getSemesterEndDate();
        int updatedCount = 0;

        for (Long teacherId : event.getAffectedTeacherIds()) {
            List<Attendance> attendances = attendanceRepository.findByEmployeeIdAndWorkDateBetween(
                    teacherId, start, end);
            for (Attendance att : attendances) {
                if (att.getCheckIn() == null && att.getCheckOut() == null) {
                    continue;
                }
                EmployeeShiftAssignment assignment = assignmentRepository.findApplicableAssignment(
                        teacherId, att.getWorkDate().getDayOfWeek(), att.getWorkDate()).orElse(null);
                TimetableScheduleResolver.ResolvedSchedule resolved = timetableScheduleResolver.resolveSchedule(
                        teacherId, att.getWorkDate(), assignment);

                if (resolved.effectiveShift() != null) {
                    AttendanceCalculationResult res = calculationService.calculate(att, resolved.effectiveShift());
                    att.setLateMinutes(res.getLateMinutes());
                    att.setEarlyLeaveMinutes(res.getEarlyLeaveMinutes());
                    att.setStatus(res.getStatus());
                } else {
                    att.setLateMinutes(0);
                    att.setEarlyLeaveMinutes(0);
                    att.setStatus(AttendanceStatus.OUTSIDE_SHIFT);
                }
                attendanceRepository.save(att);
                updatedCount++;
            }

            // Đồng thời tính lại AttendanceRecord (dữ liệu tổng hợp từ raw logs / chấm công khuôn mặt)
            List<AttendanceRecord> records = attendanceRecordRepository.findByEmployeeIdAndWorkDateBetween(
                    teacherId, start, end);
            for (AttendanceRecord rec : records) {
                if (rec.getFirstCheckIn() == null && rec.getLastCheckOut() == null) {
                    continue;
                }
                EmployeeShiftAssignment assignment = assignmentRepository.findApplicableAssignment(
                        teacherId, rec.getWorkDate().getDayOfWeek(), rec.getWorkDate()).orElse(null);
                TimetableScheduleResolver.ResolvedSchedule resolved = timetableScheduleResolver.resolveSchedule(
                        teacherId, rec.getWorkDate(), assignment);

                if (resolved.effectiveShift() != null) {
                    AttendanceCalculationResult res = calculationService.calculateFromRecord(rec, resolved.effectiveShift());
                    rec.setLateMinutes(res.getLateMinutes());
                    rec.setEarlyLeaveMinutes(res.getEarlyLeaveMinutes());
                    rec.setWorkedMinutes(res.getWorkedMinutes());
                    rec.setStatus(res.getStatus());
                    if (res.getStatus() == AttendanceStatus.OUTSIDE_SHIFT) {
                        rec.setNote("Chấm công ngoài khung giờ " + resolved.label());
                    } else if (rec.getNote() != null && rec.getNote().startsWith("Chấm công ngoài")) {
                        rec.setNote(null);
                    }
                } else {
                    rec.setLateMinutes(0);
                    rec.setEarlyLeaveMinutes(0);
                    rec.setStatus(AttendanceStatus.OUTSIDE_SHIFT);
                    rec.setNote(resolved.freeTimetableDay()
                            ? "Chấm công ngoài lịch TKB (ngày không có tiết dạy)"
                            : "Chấm công ngoài ca làm / ngày nghỉ");
                }
                attendanceRecordRepository.save(rec);
                updatedCount++;
            }
        }

        if (updatedCount > 0) {
            event.addRecalculatedAttendance(updatedCount);
            log.info("Đã tự động tính lại {} bản ghi chấm công theo TKB mới (học kỳ {}).",
                    updatedCount, event.getSemesterName());
        }
    }
}
