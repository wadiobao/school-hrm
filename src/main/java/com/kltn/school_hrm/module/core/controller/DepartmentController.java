package com.kltn.school_hrm.module.core.controller;

import java.util.List;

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
import org.springframework.web.bind.annotation.RestController;

import com.kltn.school_hrm.dto.common.ApiResponse;
import com.kltn.school_hrm.module.core.dto.request.DepartmentCreateRequest;
import com.kltn.school_hrm.module.core.dto.request.UpdateManagerRequest;
import com.kltn.school_hrm.module.core.dto.response.DepartmentResponse;
import com.kltn.school_hrm.module.core.service.DepartmentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/departments")
@RequiredArgsConstructor
public class DepartmentController {

	private final DepartmentService departmentService;

	@PostMapping
	@PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS')")
	public ResponseEntity<ApiResponse<DepartmentResponse>> createDepartment(
			@Valid @RequestBody DepartmentCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.success(departmentService.createDepartment(request),
						"Department created successfully"));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS')")
	public ResponseEntity<ApiResponse<DepartmentResponse>> updateDepartment(@PathVariable Long id,
			@Valid @RequestBody DepartmentCreateRequest request) {
		return ResponseEntity.ok(ApiResponse.success(departmentService.updateDepartment(id, request),
				"Department updated successfully"));
	}

	@GetMapping("/{id}")
	public ResponseEntity<ApiResponse<DepartmentResponse>> getDepartmentById(@PathVariable Long id) {
		return ResponseEntity
				.ok(ApiResponse.success(departmentService.getDepartmentById(id), "Department retrieved successfully"));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<DepartmentResponse>>> getAllDepartments() {
		return ResponseEntity
				.ok(ApiResponse.success(departmentService.getAllDepartments(), "Departments retrieved successfully"));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'HR_MANAGER')")
	public ResponseEntity<ApiResponse<Void>> deleteDepartment(@PathVariable Long id) {
		departmentService.deleteDepartment(id);
		return ResponseEntity.ok(ApiResponse.success(null, "Department deleted successfully"));
	}

	@PutMapping("/manager/update")
	@PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS')")
	public ResponseEntity<ApiResponse<DepartmentResponse>> updateDepartmentManager(
			@RequestBody UpdateManagerRequest request) {
		return ResponseEntity.ok(ApiResponse.success(
				departmentService.updateDepartmentManager(request.getId(), request.getEmployeeId()),
				request.getEmployeeId() != null ? "Assigned department manager successfully"
						: "Removed department manager successfully"));
	}
}
