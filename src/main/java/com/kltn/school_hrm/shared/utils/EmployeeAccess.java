package com.kltn.school_hrm.shared.utils;

import org.springframework.stereotype.Component;

import com.kltn.school_hrm.module.employee.repository.EmployeeRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component("employeeAccess")
@RequiredArgsConstructor
@Slf4j
public class EmployeeAccess {

	private final EmployeeRepository employeeRepository;

	public boolean isEmployee(Long userId) {
		if (userId == null) {
			return false;
		}
		log.info("Check id người dùng: {}", userId);
		return employeeRepository.existsByUserId(userId) || employeeRepository.existsById(userId);
	}

	/**
	 * Kiểm tra userId đang đăng nhập có chính là nhân viên employeeId hay không (chống xem trộm dữ liệu cá nhân người khác).
	 */
	public boolean isSelf(Long employeeId, Long userId) {
		if (employeeId == null || userId == null) {
			return false;
		}
		return employeeRepository.findByUserId(userId)
				.map(emp -> employeeId.equals(emp.getId()))
				.orElse(false);
	}
}
