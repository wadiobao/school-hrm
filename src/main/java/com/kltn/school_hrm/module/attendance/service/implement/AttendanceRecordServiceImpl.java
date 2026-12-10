package com.kltn.school_hrm.module.attendance.service.implement;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kltn.school_hrm.module.attendance.dto.response.AttendanceRecordResponse;
import com.kltn.school_hrm.module.attendance.dto.response.AttendanceSessionResponse;
import com.kltn.school_hrm.module.attendance.entity.AttendanceRecord;
import com.kltn.school_hrm.module.attendance.entity.EmployeeShiftAssignment;
import com.kltn.school_hrm.module.attendance.repository.AttendanceRecordRepository;
import com.kltn.school_hrm.module.attendance.repository.EmployeeShiftAssignmentRepository;
import com.kltn.school_hrm.module.employee.entity.Employee;
import com.kltn.school_hrm.shared.exception.custom.BusinessException;
import com.kltn.school_hrm.shared.exception.custom.ResourceNotFoundException;
import com.kltn.school_hrm.module.employee.repository.EmployeeRepository;
import com.kltn.school_hrm.module.attendance.service.AttendanceAggregationService;
import com.kltn.school_hrm.module.attendance.service.AttendanceRecordService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = Exception.class)
public class AttendanceRecordServiceImpl implements AttendanceRecordService {

    private final AttendanceRecordRepository recordRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeShiftAssignmentRepository shiftAssignmentRepository;
    private final TimetableScheduleResolver timetableScheduleResolver;
    private final AttendanceAggregationService aggregationService;

    @Override
    @Transactional(readOnly = true)
    public AttendanceRecordResponse getById(Long id) {
        return mapToResponse(recordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy attendance record ID: " + id)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceRecordResponse> getByEmployee(Long employeeId) {
        if (!employeeRepository.existsById(employeeId)) {
            throw new ResourceNotFoundException("Không tìm thấy nhân viên ID: " + employeeId);
        }
        return recordRepository.findByEmployeeId(employeeId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceRecordResponse> getByDateRange(LocalDate from, LocalDate to) {
        validateDateRange(from, to);
        return recordRepository.findByWorkDateBetween(from, to).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceRecordResponse> getByEmployeeAndDateRange(Long employeeId, LocalDate from, LocalDate to) {
        if (!employeeRepository.existsById(employeeId)) {
            throw new ResourceNotFoundException("Không tìm thấy nhân viên ID: " + employeeId);
        }
        validateDateRange(from, to);
        return recordRepository.findByEmployeeIdAndWorkDateBetween(employeeId, from, to).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public AttendanceRecordResponse reAggregate(Long employeeId, LocalDate workDate) {
        if (!employeeRepository.existsById(employeeId)) {
            throw new ResourceNotFoundException("Không tìm thấy nhân viên ID: " + employeeId);
        }
        AttendanceRecord record = aggregationService.aggregate(employeeId, workDate);
        if (record == null) {
            throw new BusinessException("Không có raw log nào để aggregate cho employee="
                    + employeeId + " ngày=" + workDate);
        }
        return mapToResponse(record);
    }

    @Override
    public Map<String, Object> reAggregateAll(LocalDate fromDate, LocalDate toDate) {
        if (fromDate == null || toDate == null) {
            throw new BusinessException("Vui lòng chọn đầy đủ ngày bắt đầu và ngày kết thúc.");
        }
        validateDateRange(fromDate, toDate);
        long totalDays = ChronoUnit.DAYS.between(fromDate, toDate) + 1;
        if (totalDays > 93) {
            throw new BusinessException("Khoảng thời gian Re-aggregate tối đa là 93 ngày (3 tháng) mỗi lần chạy.");
        }

        List<Employee> employees = employeeRepository.findAll();
        int aggregatedRecords = 0;
        Set<Long> affectedEmployeeIds = new HashSet<>();

        for (LocalDate date = fromDate; !date.isAfter(toDate); date = date.plusDays(1)) {
            for (Employee emp : employees) {
                AttendanceRecord rec = aggregationService.aggregate(emp.getId(), date);
                if (rec != null) {
                    aggregatedRecords++;
                    affectedEmployeeIds.add(emp.getId());
                }
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("fromDate", fromDate.toString());
        result.put("toDate", toDate.toString());
        result.put("totalDays", totalDays);
        result.put("totalEmployees", employees.size());
        result.put("affectedEmployees", affectedEmployeeIds.size());
        result.put("aggregatedRecords", aggregatedRecords);
        result.put("message", String.format(
                "Đã Re-aggregate %d bản ghi công của %d nhân viên từ %s đến %s.",
                aggregatedRecords, affectedEmployeeIds.size(), fromDate, toDate));
        return result;
    }

    // ─── mapper ────────────────────────────────────────────────────────────

    private AttendanceRecordResponse mapToResponse(AttendanceRecord record) {
        Employee emp = record.getEmployee();
        EmployeeShiftAssignment asg = (emp != null && record.getWorkDate() != null)
                ? shiftAssignmentRepository.findApplicableAssignment(
                        emp.getId(), record.getWorkDate().getDayOfWeek(), record.getWorkDate()).orElse(null)
                : null;

        String windowLabel = null;
        String scheduleSource = "NONE";
        if (emp != null && record.getWorkDate() != null) {
            TimetableScheduleResolver.ResolvedSchedule resolved = timetableScheduleResolver.resolveSchedule(
                    emp.getId(), record.getWorkDate(), asg);
            windowLabel = resolved.label();
            if (resolved.fromTimetable()) {
                scheduleSource = "TIMETABLE";
            } else if (resolved.effectiveShift() != null) {
                scheduleSource = "SHIFT";
            }
        }

        List<AttendanceSessionResponse> sessionResponses = null;
        if (record.getSessions() != null) {
            sessionResponses = record.getSessions().stream()
                    .map(s -> {
                        TimetableScheduleResolver.SessionSlotInfo slotInfo = (emp != null && record.getWorkDate() != null)
                                ? timetableScheduleResolver.resolveSessionSlot(
                                        emp.getId(), record.getWorkDate(), s.getCheckIn(), s.getCheckOut(), asg)
                                : new TimetableScheduleResolver.SessionSlotInfo(null, "NONE", false);
                        return AttendanceSessionResponse.builder()
                                .id(s.getId())
                                .checkIn(s.getCheckIn())
                                .checkOut(s.getCheckOut())
                                .workedMinutes(s.getWorkedMinutes())
                                .scheduleSlotLabel(slotInfo.label())
                                .scheduleSource(slotInfo.source())
                                .outsideShift(slotInfo.outsideShift())
                                .build();
                    })
                    .collect(Collectors.toList());
        }

        return AttendanceRecordResponse.builder()
                .id(record.getId())
                .employeeId(emp.getId())
                .employeeCode(emp.getEmployeeCode())
                .employeeName(emp.getFullName())
                .departmentId(emp.getDepartment() != null ? emp.getDepartment().getId() : null)
                .departmentName(emp.getDepartment() != null ? emp.getDepartment().getName() : null)
                .positionId(emp.getPosition() != null ? emp.getPosition().getId() : null)
                .positionName(emp.getPosition() != null ? emp.getPosition().getName() : null)
                .workDate(record.getWorkDate())
                .firstCheckIn(record.getFirstCheckIn())
                .lastCheckOut(record.getLastCheckOut())
                .lateMinutes(record.getLateMinutes())
                .earlyLeaveMinutes(record.getEarlyLeaveMinutes())
                .workedMinutes(record.getWorkedMinutes())
                .status(record.getStatus())
                .note(record.getNote())
                .scheduleWindowLabel(windowLabel)
                .scheduleSource(scheduleSource)
                .sessions(sessionResponses)
                .build();
    }

    private void validateDateRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BusinessException("Ngày bắt đầu không thể sau ngày kết thúc.");
        }
    }
}
