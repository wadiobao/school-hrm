package com.kltn.school_hrm.module.attendance.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kltn.school_hrm.dto.common.ApiResponse;
import com.kltn.school_hrm.module.attendance.dto.request.AttendanceCorrectionRequest;
import com.kltn.school_hrm.module.attendance.dto.request.CheckInRequest;
import com.kltn.school_hrm.module.attendance.dto.request.CheckOutRequest;
import com.kltn.school_hrm.module.attendance.dto.request.ManualAttendanceRequest;
import com.kltn.school_hrm.module.attendance.dto.response.AttendanceResponse;
import com.kltn.school_hrm.module.attendance.service.AttendanceService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/attendances")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    /** POST /api/v1/attendances/check-in — Ghi nhận vào ca */
    @PostMapping("/check-in")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<AttendanceResponse>> checkIn(@Valid @RequestBody CheckInRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(attendanceService.checkIn(request), "Check-in thành công"));
    }

    /** POST /api/v1/attendances — Tạo bản ghi chấm công thủ công từ Web UI */
    @PostMapping
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS', 'HEAD_OF_DEPARTMENT')")
    public ResponseEntity<ApiResponse<AttendanceResponse>> createManual(@Valid @RequestBody ManualAttendanceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(attendanceService.createManual(request), "Tạo chấm công thủ công thành công"));
    }

    /** POST /api/v1/attendances/check-out — Ghi nhận tan ca */
    @PostMapping("/check-out")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<AttendanceResponse>> checkOut(@Valid @RequestBody CheckOutRequest request) {
        return ResponseEntity.ok(ApiResponse.success(attendanceService.checkOut(request), "Check-out thành công"));
    }

    /** PUT /api/v1/attendances/{id} — Cập nhật chấm công thủ công từ Web UI */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS', 'HEAD_OF_DEPARTMENT')")
    public ResponseEntity<ApiResponse<AttendanceResponse>> updateManual(
            @PathVariable Long id,
            @Valid @RequestBody ManualAttendanceRequest request) {
        return ResponseEntity.ok(ApiResponse.success(attendanceService.updateManual(id, request), "Cập nhật chấm công thành công"));
    }

    /** PUT /api/v1/attendances/{id}/correct — Hiệu chỉnh thông tin chấm công */
    @PutMapping("/{id}/correct")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS', 'HEAD_OF_DEPARTMENT')")
    public ResponseEntity<ApiResponse<AttendanceResponse>> correctAttendance(
            @PathVariable Long id,
            @Valid @RequestBody AttendanceCorrectionRequest request) {
        return ResponseEntity.ok(ApiResponse.success(attendanceService.correctAttendance(id, request), "Hiệu chỉnh chấm công thành công"));
    }

    /** GET /api/v1/attendances/{id} — Lấy chi tiết chấm công theo ID */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AttendanceResponse>> getAttendanceById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(attendanceService.getAttendanceById(id), "Lấy thông tin chấm công thành công"));
    }

    /** GET /api/v1/attendances — Lấy danh sách tất cả chấm công (Chỉ Admin/BGH/HR) */
    @GetMapping
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS')")
    public ResponseEntity<ApiResponse<List<AttendanceResponse>>> getAllAttendances() {
        return ResponseEntity.ok(ApiResponse.success(attendanceService.getAllAttendances(), "Lấy danh sách chấm công thành công"));
    }

    /** GET /api/v1/attendances/employee/{employeeId} — Lấy lịch sử chấm công của nhân viên */
    @GetMapping("/employee/{employeeId}")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS') or @employeeAccess.isSelf(#employeeId, principal.userId())")
    public ResponseEntity<ApiResponse<List<AttendanceResponse>>> getAttendancesByEmployeeId(@PathVariable Long employeeId) {
        return ResponseEntity.ok(ApiResponse.success(attendanceService.getAttendancesByEmployeeId(employeeId), "Lấy danh sách chấm công của nhân viên thành công"));
    }

    /** GET /api/v1/attendances/date — Lấy danh sách chấm công theo ngày hoặc khoảng ngày làm việc (Chỉ Admin/BGH/HR) */
    @GetMapping("/date")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS')")
    public ResponseEntity<ApiResponse<List<AttendanceResponse>>> getAttendancesByDate(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate workDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        if (from != null && to != null) {
            return ResponseEntity.ok(ApiResponse.success(
                    attendanceService.getAttendancesByDateRange(from, to),
                    "Lấy danh sách chấm công theo khoảng ngày thành công"));
        }
        LocalDate targetDate = workDate != null ? workDate : LocalDate.now();
        return ResponseEntity.ok(ApiResponse.success(
                attendanceService.getAttendancesByDate(targetDate),
                "Lấy danh sách chấm công theo ngày thành công"));
    }

    /** DELETE /api/v1/attendances/{id} — Xóa bản ghi chấm công */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'HR_MANAGER')")
    public ResponseEntity<ApiResponse<Void>> deleteAttendance(@PathVariable Long id) {
        attendanceService.deleteAttendance(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Xóa bản ghi chấm công thành công"));
    }
}
