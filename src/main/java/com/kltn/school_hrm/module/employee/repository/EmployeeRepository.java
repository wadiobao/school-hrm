package com.kltn.school_hrm.module.employee.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.kltn.school_hrm.module.employee.entity.Employee;
import com.kltn.school_hrm.shared.enums.Enums.EmployeeStatus;
import com.kltn.school_hrm.shared.enums.Enums.RoleCode;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long> {
	Optional<Employee> findByEmployeeCode(String employeeCode);
	Optional<Employee> findByUserId(Long userId);
	boolean existsByUserId(Long userId);

	@Query("""
		SELECT e FROM Employee e
		LEFT JOIN FETCH e.department d
		LEFT JOIN FETCH e.position p
		WHERE d.id = :departmentId
		  AND e.status = :status
		  AND e.id <> :excludeEmployeeId
		ORDER BY e.fullName ASC
	""")
	List<Employee> findColleaguesByDepartmentAndStatus(
			@Param("departmentId") Long departmentId,
			@Param("status") EmployeeStatus status,
			@Param("excludeEmployeeId") Long excludeEmployeeId);

	boolean existsByEmployeeCode(String employeeCode);

	boolean existsByEmail(String email);

	// Tìm kiếm nhân viên theo phòng ban và từ khóa (tên/mã)
	@Query("SELECT e FROM Employee e WHERE " +
			"(:departmentId IS NULL OR e.department.id = :departmentId) AND " +
			"(:keyword IS NULL OR LOWER(e.fullName) LIKE LOWER(CONCAT('%', CAST(:keyword AS string), '%')) " +
			"OR LOWER(e.employeeCode) LIKE LOWER(CONCAT('%', CAST(:keyword AS string), '%')))")
	Page<Employee> searchEmployees(@Param("departmentId") Long departmentId,
			@Param("keyword") String keyword,
			Pageable pageable);

	boolean existsByCitizenId(String citizenId);

	boolean existsByCitizenIdHash(String citizenIdHash);

	boolean existsByCitizenIdHashAndIdNot(String citizenIdHash, Long id);

	List<Employee> findByCitizenIdHashIsNull();

	boolean existsByPhone(String phone);

	boolean existsByPhoneAndIdNot(String phone, Long id);

	List<Employee> findByStatusIn(List<EmployeeStatus> statuses);

	@Query("SELECT e FROM Employee e WHERE e.user.role.roleCode = :roleCode")
	List<Employee> findByRoleCode(@Param("roleCode") RoleCode roleCode);

	List<Employee> findByPositionId(Long positionId);
}
