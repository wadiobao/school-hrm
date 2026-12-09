package com.kltn.school_hrm.module.leave.service.implement;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.kltn.school_hrm.module.employee.entity.Employee;
import com.kltn.school_hrm.module.leave.entity.LeaveRequest;
import com.kltn.school_hrm.module.leave.repository.LeaveRequestRepository;
import com.kltn.school_hrm.module.scheduling.entity.TimeSlot;
import com.kltn.school_hrm.module.scheduling.entity.TimetableEntry;
import com.kltn.school_hrm.module.scheduling.event.TimetableChangedEvent;
import com.kltn.school_hrm.module.scheduling.repository.TimetableEntryRepository;
import com.kltn.school_hrm.shared.enums.Enums.RequestStatus;
import com.kltn.school_hrm.shared.enums.Enums.TimetableStatus;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Lắng nghe sự kiện TKB thay đổi (TimetableChangedEvent) để phát hiện các đơn nghỉ phép
 * có giáo viên dạy thay bị xung đột với lịch TKB mới ban hành.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TimetableLeaveConflictListener {

    private final LeaveRequestRepository leaveRequestRepository;
    private final TimetableEntryRepository timetableEntryRepository;

    @EventListener
    @Transactional(readOnly = true)
    public void onTimetableChanged(TimetableChangedEvent event) {
        if (event.getSemesterId() == null || event.getSemesterStartDate() == null || event.getSemesterEndDate() == null) {
            return;
        }

        List<LeaveRequest> activeLeaves = leaveRequestRepository.findActiveOverlappingRange(
                List.of(RequestStatus.PENDING, RequestStatus.APPROVED),
                event.getSemesterStartDate(),
                event.getSemesterEndDate(),
                null);

        if (activeLeaves.isEmpty()) {
            return;
        }

        List<TimetableEntry> publishedEntries = timetableEntryRepository.findEntriesBySemesterAndStatus(
                event.getSemesterId(), TimetableStatus.PUBLISHED);
        if (publishedEntries.isEmpty()) {
            return;
        }

        // Map teacherId -> Map<dayOfWeek, Set<timeSlotId>>
        Map<Long, Map<Integer, Set<Long>>> teacherBusySlots = new HashMap<>();
        Map<Long, TimeSlot> slotById = new HashMap<>();
        for (TimetableEntry te : publishedEntries) {
            Employee effectiveTeacher = te.getSubstituteTeacher() != null
                    ? te.getSubstituteTeacher()
                    : (te.getTeachingAssignment() != null ? te.getTeachingAssignment().getTeacher() : null);
            if (effectiveTeacher == null || te.getDayOfWeek() == null || te.getTimeSlot() == null) {
                continue;
            }
            slotById.putIfAbsent(te.getTimeSlot().getId(), te.getTimeSlot());
            teacherBusySlots
                    .computeIfAbsent(effectiveTeacher.getId(), k -> new HashMap<>())
                    .computeIfAbsent(te.getDayOfWeek(), k -> new HashSet<>())
                    .add(te.getTimeSlot().getId());
        }

        for (LeaveRequest lr : activeLeaves) {
            if (lr.getSubstituteTeacher() == null || lr.getEmployee() == null) {
                continue;
            }
            Long reqId = lr.getEmployee().getId();
            Long subId = lr.getSubstituteTeacher().getId();
            Map<Integer, Set<Long>> reqSlots = teacherBusySlots.get(reqId);
            Map<Integer, Set<Long>> subSlots = teacherBusySlots.get(subId);
            if (reqSlots == null || subSlots == null) {
                continue;
            }

            LocalDate overlapStart = lr.getStartDate().isBefore(event.getSemesterStartDate())
                    ? event.getSemesterStartDate()
                    : lr.getStartDate();
            LocalDate overlapEnd = lr.getEndDate().isAfter(event.getSemesterEndDate())
                    ? event.getSemesterEndDate()
                    : lr.getEndDate();

            boolean conflictFound = false;
            for (LocalDate d = overlapStart; !d.isAfter(overlapEnd) && !conflictFound; d = d.plusDays(1)) {
                int dow = d.getDayOfWeek().getValue();
                Set<Long> needed = reqSlots.get(dow);
                Set<Long> subBusy = subSlots.get(dow);
                if (needed == null || subBusy == null) {
                    continue;
                }
                for (Long slotId : needed) {
                    if (subBusy.contains(slotId)) {
                        TimeSlot ts = slotById.get(slotId);
                        String periodLabel = ts != null ? "Tiết " + ts.getPeriodNumber() : ("Slot#" + slotId);
                        String msg = String.format(
                                "Đơn nghỉ phép #%d (%s, %s–%s): GV dạy thay %s bị trùng %s Thứ %d trên TKB mới.",
                                lr.getId(),
                                lr.getEmployee().getFullName(),
                                lr.getStartDate(),
                                lr.getEndDate(),
                                lr.getSubstituteTeacher().getFullName(),
                                periodLabel,
                                (dow == 7 ? 8 : dow + 1));
                        event.addConflictingLeaveWarning(msg);
                        log.warn(msg);
                        conflictFound = true;
                        break;
                    }
                }
            }
        }
    }
}
