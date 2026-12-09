package com.kltn.school_hrm.module.attendance.service.implement;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kltn.school_hrm.module.attendance.dto.request.AttendanceCorrectionRequest;
import com.kltn.school_hrm.module.attendance.dto.request.CheckInRequest;
import com.kltn.school_hrm.module.attendance.dto.request.CheckOutRequest;
import com.kltn.school_hrm.module.attendance.dto.request.ManualAttendanceRequest;
import com.kltn.school_hrm.module.attendance.dto.response.AttendanceCalculationResult;
import com.kltn.school_hrm.module.attendance.dto.response.AttendanceResponse;
import com.kltn.school_hrm.module.attendance.entity.Attendance;
import com.kltn.school_hrm.module.attendance.entity.EmployeeShiftAssignment;
import com.kltn.school_hrm.module.attendance.entity.Shift;
import com.kltn.school_hrm.module.employee.entity.Employee;
import com.kltn.school_hrm.shared.enums.Enums.AttendanceStatus;
import com.kltn.school_hrm.shared.exception.custom.BusinessException;
import com.kltn.school_hrm.shared.exception.custom.ResourceNotFoundException;
import com.kltn.school_hrm.module.attendance.repository.AttendanceRepository;
import com.kltn.school_hrm.module.employee.repository.EmployeeRepository;
import com.kltn.school_hrm.module.attendance.repository.EmployeeShiftAssignmentRepository;
import com.kltn.school_hrm.module.attendance.service.AttendanceAggregationService;
import com.kltn.school_hrm.module.attendance.service.AttendanceCalculationService;
import com.kltn.school_hrm.module.attendance.service.AttendanceService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = Exception.class)
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeShiftAssignmentRepository assignmentRepository;
    private final AttendanceCalculationService calculationService;
    private final AttendanceAggregationService aggregationService;
    private final TimetableScheduleResolver timetableScheduleResolver;

    @Override
    public AttendanceResponse checkIn(CheckInRequest request) {
        // 1. Employee phải tồn tại
        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhân viên với ID: " + request.getEmployeeId()));

        LocalDateTime checkInTime = request.getCheckInTime() != null ? request.getCheckInTime() : LocalDateTime.now();
        LocalDate workDate = aggregationService.resolveBusinessDate(employee.getId(), checkInTime);

        // 2. Xác định khung giờ chuẩn: ưu tiên TKB PUBLISHED, fallback về ca làm việc cố định
        EmployeeShiftAssignment assignment = assignmentRepository.findApplicableAssignment(
                employee.getId(),
                workDate.getDayOfWeek(),
                workDate
        ).orElse(null);

        TimetableScheduleResolver.ResolvedSchedule resolved = timetableScheduleResolver.resolveSchedule(
                employee.getId(), workDate, assignment);

        if (resolved.effectiveShift() == null && !resolved.freeTimetableDay()) {
            throw new BusinessException("Nhân viên không có lịch phân công ca làm việc hay lịch TKB nào cho ngày " + workDate);
        }

        Shift shift = resolved.effectiveShift();
        if (shift != null && !Boolean.TRUE.equals(shift.getIsActive())) {
            throw new BusinessException("Ca làm việc " + shift.getName() + " hiện đang không hoạt động (inactive).");
        }

        // 3. Kiểm tra xem đã tồn tại Attendance trong ngày chưa
        Attendance attendance = attendanceRepository.findByEmployeeIdAndWorkDate(employee.getId(), workDate)
                .orElse(null);

        if (attendance != null && attendance.getCheckIn() != null) {
            throw new BusinessException("Nhân viên đã thực hiện check-in cho ngày " + workDate + " lúc " + attendance.getCheckIn());
        }

        if (attendance == null) {
            attendance = Attendance.builder()
                    .employee(employee)
                    .workDate(workDate)
                    .build();
        }

        // 4. Ghi nhận checkIn và deviceId
        attendance.setCheckIn(checkInTime);
        if (request.getDeviceId() != null) {
            attendance.setDeviceId(request.getDeviceId());
        }

        // 5. Tính toán sơ bộ trạng thái check-in (ví dụ xem có muộn không)
        if (shift != null) {
            AttendanceCalculationResult calcResult = calculationService.calculate(attendance, shift);
            attendance.setLateMinutes(calcResult.getLateMinutes());
            attendance.setStatus(calcResult.getStatus());
        } else {
            attendance.setLateMinutes(0);
            attendance.setStatus(AttendanceStatus.PRESENT);
        }

        attendance = attendanceRepository.save(attendance);
        return mapToResponse(attendance);
    }

    @Override
    public AttendanceResponse checkOut(CheckOutRequest request) {
        LocalDateTime checkOutTime = request.getCheckOutTime() != null ? request.getCheckOutTime() : LocalDateTime.now();
        LocalDate workDate = request.getWorkDate() != null
                ? request.getWorkDate()
                : aggregationService.resolveBusinessDate(request.getEmployeeId(), checkOutTime);

        // 1. Tìm Attendance trong ngày của nhân viên
        Attendance attendance = attendanceRepository.findByEmployeeIdAndWorkDate(request.getEmployeeId(), workDate)
                .orElseThrow(() -> new BusinessException("Không tìm thấy thông tin chấm công ngày " + workDate + " để check-out."));

        // 2. Phải có checkIn trước đó
        if (attendance.getCheckIn() == null) {
            throw new BusinessException("Nhân viên chưa thực hiện check-in cho ngày " + workDate);
        }

        // 3. Không được checkout hai lần
        if (attendance.getCheckOut() != null) {
            throw new BusinessException("Nhân viên đã thực hiện check-out trước đó lúc " + attendance.getCheckOut());
        }

        if (checkOutTime.isBefore(attendance.getCheckIn())) {
            throw new BusinessException("Thời gian check-out không thể trước thời gian check-in.");
        }

        // 4. Set checkOut & deviceId
        attendance.setCheckOut(checkOutTime);
        if (request.getDeviceId() != null) {
            attendance.setDeviceId(request.getDeviceId());
        }

        // 5. Lấy khung giờ TKB hoặc ca làm việc và tính toán kết quả chấm công tổng thể
        EmployeeShiftAssignment assignment = assignmentRepository.findApplicableAssignment(
                attendance.getEmployee().getId(),
                workDate.getDayOfWeek(),
                workDate
        ).orElse(null);

        TimetableScheduleResolver.ResolvedSchedule resolved = timetableScheduleResolver.resolveSchedule(
                attendance.getEmployee().getId(), workDate, assignment);

        if (resolved.effectiveShift() != null) {
            AttendanceCalculationResult calcResult = calculationService.calculate(attendance, resolved.effectiveShift());
            attendance.setLateMinutes(calcResult.getLateMinutes());
            attendance.setEarlyLeaveMinutes(calcResult.getEarlyLeaveMinutes());
            attendance.setStatus(calcResult.getStatus());
        } else {
            attendance.setLateMinutes(0);
            attendance.setEarlyLeaveMinutes(0);
            attendance.setStatus(AttendanceStatus.PRESENT);
        }

        attendance = attendanceRepository.save(attendance);
        return mapToResponse(attendance);
    }

    @Override
    public AttendanceResponse createManual(ManualAttendanceRequest request) {
        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhân viên với ID: " + request.getEmployeeId()));

        LocalDateTime checkIn = parseTimeString(request.getCheckIn(), request.getWorkDate());
        LocalDateTime checkOut = parseTimeString(request.getCheckOut(), request.getWorkDate());

        if (checkIn != null && checkOut != null && checkOut.isBefore(checkIn)) {
            throw new BusinessException("Thời gian check-out không thể trước thời gian check-in.");
        }

        Attendance attendance = Attendance.builder()
                .employee(employee)
                .workDate(request.getWorkDate())
                .checkIn(checkIn)
                .checkOut(checkOut)
                .status(request.getStatus() != null ? request.getStatus() : AttendanceStatus.PRESENT)
                .deviceId(request.getDeviceId() != null ? request.getDeviceId() : "WEB_MANUAL")
                .build();

        attendance = attendanceRepository.save(attendance);
        return mapToResponse(attendance);
    }

    @Override
    public AttendanceResponse updateManual(Long id, ManualAttendanceRequest request) {
        Attendance attendance = attendanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bản ghi chấm công với ID: " + id));

        if (request.getCheckIn() != null) {
            attendance.setCheckIn(parseTimeString(request.getCheckIn(), request.getWorkDate() != null ? request.getWorkDate() : attendance.getWorkDate()));
        }
        if (request.getCheckOut() != null) {
            LocalDateTime newCheckOut = parseTimeString(request.getCheckOut(), request.getWorkDate() != null ? request.getWorkDate() : attendance.getWorkDate());
            if (attendance.getCheckIn() != null && newCheckOut != null && newCheckOut.isBefore(attendance.getCheckIn())) {
                throw new BusinessException("Thời gian check-out không thể trước thời gian check-in.");
            }
            attendance.setCheckOut(newCheckOut);
        }
        if (request.getStatus() != null) {
            attendance.setStatus(request.getStatus());
        }
        if (request.getDeviceId() != null) {
            attendance.setDeviceId(request.getDeviceId());
        }

        attendance = attendanceRepository.save(attendance);
        return mapToResponse(attendance);
    }

    @Override
    public AttendanceResponse correctAttendance(Long id, AttendanceCorrectionRequest request) {
        Attendance attendance = attendanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bản ghi chấm công với ID: " + id));

        if (request.getCheckIn() != null) {
            attendance.setCheckIn(request.getCheckIn());
        }
        if (request.getCheckOut() != null) {
            if (attendance.getCheckIn() != null && request.getCheckOut().isBefore(attendance.getCheckIn())) {
                throw new BusinessException("Thời gian check-out không thể trước thời gian check-in.");
            }
            attendance.setCheckOut(request.getCheckOut());
        }
        if (request.getStatus() != null) {
            attendance.setStatus(request.getStatus());
        }
        if (request.getLateMinutes() != null) {
            attendance.setLateMinutes(request.getLateMinutes());
        }
        if (request.getEarlyLeaveMinutes() != null) {
            attendance.setEarlyLeaveMinutes(request.getEarlyLeaveMinutes());
        }

        attendance = attendanceRepository.save(attendance);
        return mapToResponse(attendance);
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceResponse getAttendanceById(Long id) {
        Attendance attendance = attendanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bản ghi chấm công với ID: " + id));
        return mapToResponse(attendance);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceResponse> getAllAttendances() {
        return attendanceRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceResponse> getAttendancesByEmployeeId(Long employeeId) {
        if (!employeeRepository.existsById(employeeId)) {
            throw new ResourceNotFoundException("Không tìm thấy nhân viên với ID: " + employeeId);
        }
        return attendanceRepository.findByEmployeeId(employeeId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceResponse> getAttendancesByDate(LocalDate workDate) {
        return attendanceRepository.findAllByWorkDateWithEmployee(workDate).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceResponse> getAttendancesByDateRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BusinessException("Ngày bắt đầu không thể sau ngày kết thúc.");
        }
        return attendanceRepository.findAllByWorkDateBetweenWithEmployee(from, to).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteAttendance(Long id) {
        if (!attendanceRepository.existsById(id)) {
            throw new ResourceNotFoundException("Không tìm thấy bản ghi chấm công với ID: " + id);
        }
        attendanceRepository.deleteById(id);
    }

    /**
     * Parse chuỗi HH:mm hoặc HH:mm:ss thành LocalDateTime bằng cách kết hợp với workDate.
     * Trả về null nếu timeStr null hoặc blank.
     */
    private LocalDateTime parseTimeString(String timeStr, LocalDate date) {
        if (timeStr == null || timeStr.isBlank() || date == null) return null;
        try {
            String[] parts = timeStr.split(":");
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);
            int second = parts.length > 2 ? Integer.parseInt(parts[2]) : 0;
            return date.atTime(hour, minute, second);
        } catch (Exception e) {
            return null;
        }
    }

    private AttendanceResponse mapToResponse(Attendance attendance) {
        Employee emp = attendance.getEmployee();
        String windowLabel = null;
        if (emp != null && attendance.getWorkDate() != null) {
            EmployeeShiftAssignment assignment = assignmentRepository.findApplicableAssignment(
                    emp.getId(), attendance.getWorkDate().getDayOfWeek(), attendance.getWorkDate()).orElse(null);
            windowLabel = timetableScheduleResolver.resolveSchedule(
                    emp.getId(), attendance.getWorkDate(), assignment).label();
        }
        return AttendanceResponse.builder()
                .id(attendance.getId())
                .employeeId(emp.getId())
                .employeeCode(emp.getEmployeeCode())
                .employeeName(emp.getFullName())
                .departmentId(emp.getDepartment() != null ? emp.getDepartment().getId() : null)
                .departmentName(emp.getDepartment() != null ? emp.getDepartment().getName() : null)
                .positionId(emp.getPosition() != null ? emp.getPosition().getId() : null)
                .positionName(emp.getPosition() != null ? emp.getPosition().getName() : null)
                .workDate(attendance.getWorkDate())
                .checkIn(attendance.getCheckIn())
                .checkOut(attendance.getCheckOut())
                .deviceId(attendance.getDeviceId())
                .status(attendance.getStatus())
                .lateMinutes(attendance.getLateMinutes())
                .earlyLeaveMinutes(attendance.getEarlyLeaveMinutes())
                .scheduleWindowLabel(windowLabel)
                .build();
    }
}
