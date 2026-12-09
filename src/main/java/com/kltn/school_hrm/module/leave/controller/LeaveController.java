package com.kltn.school_hrm.module.leave.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kltn.school_hrm.dto.common.ApiResponse;
import com.kltn.school_hrm.module.employee.repository.EmployeeRepository;
import com.kltn.school_hrm.module.leave.dto.request.LeaveCreateRequest;
import com.kltn.school_hrm.module.leave.dto.request.LeaveDecisionRequest;
import com.kltn.school_hrm.module.leave.dto.response.LeaveBalanceResponse;
import com.kltn.school_hrm.module.leave.dto.response.LeaveResponse;
import com.kltn.school_hrm.module.leave.dto.response.SubstituteAvailabilityResponse;
import com.kltn.school_hrm.module.leave.service.LeaveBalanceService;
import com.kltn.school_hrm.module.leave.service.LeaveRequestService;
import com.kltn.school_hrm.shared.configuration.dto.CustomPrincipal;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/leaves")
@RequiredArgsConstructor
public class LeaveController {

	private final LeaveRequestService leaveService;
	private final LeaveBalanceService leaveBalanceService;
	private final EmployeeRepository employeeRepository;

	@PostMapping
	@PreAuthorize("@employeeAccess.isEmployee(principal.userId())")
	public ResponseEntity<ApiResponse<LeaveResponse>> createLeaveRequest(
			@Valid @RequestBody LeaveCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.success(leaveService.createLeaveRequest(request),
						"Leave request created successfully"));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<LeaveResponse>> updateLeaveRequest(@PathVariable Long id,
			@Valid @RequestBody LeaveCreateRequest request) {
		return ResponseEntity.ok(ApiResponse.success(leaveService.updateLeaveRequest(id, request),
				"Leave request updated successfully"));
	}

	@GetMapping("/{id}")
	public ResponseEntity<ApiResponse<LeaveResponse>> getLeaveRequestById(@PathVariable Long id) {
		return ResponseEntity
				.ok(ApiResponse.success(leaveService.getLeaveRequestById(id), "Leave request retrieved successfully"));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<LeaveResponse>>> getAllLeaveRequests() {
		return ResponseEntity
				.ok(ApiResponse.success(leaveService.getAllLeaveRequests(), "Leave requests retrieved successfully"));
	}

	@GetMapping("/employee/{employeeId}")
	public ResponseEntity<ApiResponse<List<LeaveResponse>>> getLeaveRequestsByEmployeeId(
			@PathVariable Long employeeId) {
		return ResponseEntity.ok(ApiResponse.success(leaveService.getLeaveRequestsByEmployeeId(employeeId),
				"Leave requests retrieved successfully"));
	}

	@PatchMapping("/{id}/approve")
	@PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS', 'HEAD_OF_DEPARTMENT')")
	public ResponseEntity<ApiResponse<LeaveResponse>> approveLeaveRequest(
			@PathVariable Long id,
			@RequestBody LeaveDecisionRequest request,
			@AuthenticationPrincipal CustomPrincipal principal) {
		resolveApproverFromPrincipal(request, principal);
		return ResponseEntity
				.ok(ApiResponse.success(leaveService.approveLeaveRequest(id, request), "Leave request approved"));
	}

	@PatchMapping("/{id}/reject")
	@PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS', 'HEAD_OF_DEPARTMENT')")
	public ResponseEntity<ApiResponse<LeaveResponse>> rejectLeaveRequest(
			@PathVariable Long id,
			@RequestBody LeaveDecisionRequest request,
			@AuthenticationPrincipal CustomPrincipal principal) {
		resolveApproverFromPrincipal(request, principal);
		return ResponseEntity
				.ok(ApiResponse.success(leaveService.rejectLeaveRequest(id, request), "Leave request rejected"));
	}

	private void resolveApproverFromPrincipal(LeaveDecisionRequest request, CustomPrincipal principal) {
		// Derive approverId from JWT principal to prevent approver spoofing
		if (principal != null && principal.userId() != null) {
			employeeRepository.findByUserId(principal.userId())
					.ifPresent(emp -> request.setApproverId(emp.getId()));
		}
	}

	@GetMapping("/overdue")
	@PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS', 'HEAD_OF_DEPARTMENT')")
	public ResponseEntity<ApiResponse<List<LeaveResponse>>> getOverdueLeaveRequests() {
		return ResponseEntity.ok(ApiResponse.success(leaveService.getOverdueLeaveRequests(),
				"Overdue leave requests retrieved successfully"));
	}

	@PostMapping("/overdue/process")
	@PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS', 'HEAD_OF_DEPARTMENT')")
	public ResponseEntity<ApiResponse<List<LeaveResponse>>> processOverdueLeaveRequests() {
		return ResponseEntity.ok(ApiResponse.success(leaveService.processOverdueLeaveRequests(),
				"Overdue leave requests processed successfully"));
	}

	/**
	 * GET /api/v1/leaves/substitute-availability — Tra cứu danh sách giáo viên dạy thay
	 * trong cùng Khoa/Bộ môn kèm lịch rảnh Thời khóa biểu và kiểm tra xung đột tiết dạy.
	 */
	@GetMapping("/substitute-availability")
	public ResponseEntity<ApiResponse<SubstituteAvailabilityResponse>> getSubstituteAvailability(
			@RequestParam Long requesterId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
		return ResponseEntity.ok(ApiResponse.success(
				leaveService.getSubstituteAvailability(requesterId, startDate, endDate),
				"Lấy danh sách giáo viên dạy thay cùng khoa và lịch rảnh thành công"));
	}

	/**
	 * GET /api/v1/leaves/balances?year=2026 — Lấy danh sách quỹ phép toàn trường
	 */
	@GetMapping("/balances")
	public ResponseEntity<ApiResponse<List<LeaveBalanceResponse>>> getAllBalances(
			@RequestParam(required = false) Integer year) {
		int targetYear = year != null ? year : java.time.LocalDate.now().getYear();
		return ResponseEntity.ok(ApiResponse.success(leaveBalanceService.getAllBalancesByYear(targetYear),
				"Lấy danh sách quỹ phép thành công"));
	}

	/**
	 * GET /api/v1/leaves/balances/employee/{employeeId}?year=2026 — Lấy quỹ phép
	 * chi tiết của nhân viên
	 */
	@GetMapping("/balances/employee/{employeeId}")
	public ResponseEntity<ApiResponse<LeaveBalanceResponse>> getEmployeeBalance(
			@PathVariable Long employeeId,
			@RequestParam(required = false) Integer year) {
		int targetYear = year != null ? year : java.time.LocalDate.now().getYear();
		return ResponseEntity
				.ok(ApiResponse.success(leaveBalanceService.getBalanceByEmployeeAndYear(employeeId, targetYear),
						"Lấy quỹ phép nhân viên thành công"));
	}
}
