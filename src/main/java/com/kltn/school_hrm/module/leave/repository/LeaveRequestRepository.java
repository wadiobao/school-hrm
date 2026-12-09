package com.kltn.school_hrm.module.leave.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.kltn.school_hrm.module.leave.entity.LeaveRequest;
import com.kltn.school_hrm.shared.enums.Enums.RequestStatus;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Repository
public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
	List<LeaveRequest> findByEmployeeId(Long employeeId);

	List<LeaveRequest> findByStatus(RequestStatus status);

	List<LeaveRequest> findByStatusIn(Collection<RequestStatus> statuses);

	@Query("""
			    SELECT COUNT(lr) > 0
			    FROM LeaveRequest lr
			    WHERE lr.employee.id = :employeeId
			      AND lr.status IN :statuses
			      AND lr.startDate <= :newEnd
			      AND lr.endDate >= :newStart
			""")
	boolean existsOverlap(
			@Param("employeeId") Long employeeId,
			@Param("statuses") Collection<RequestStatus> statuses,
			@Param("newStart") LocalDate newStart,
			@Param("newEnd") LocalDate newEnd);

	@Query("""
			    SELECT COUNT(lr) > 0
			    FROM LeaveRequest lr
			    WHERE lr.employee.id = :employeeId
			      AND lr.id <> :excludeId
			      AND lr.status IN :statuses
			      AND lr.startDate <= :newEnd
			      AND lr.endDate >= :newStart
			""")
	boolean existsOverlapExcludingId(
			@Param("employeeId") Long employeeId,
			@Param("excludeId") Long excludeId,
			@Param("statuses") Collection<RequestStatus> statuses,
			@Param("newStart") LocalDate newStart,
			@Param("newEnd") LocalDate newEnd);
	@Query("""
			    SELECT lr FROM LeaveRequest lr
			    WHERE lr.employee.id = :employeeId
			      AND lr.status = 'APPROVED'
			      AND lr.startDate <= :endDate
			      AND lr.endDate >= :startDate
			""")
	List<LeaveRequest> findApprovedByEmployeeAndDateRange(
			@Param("employeeId") Long employeeId,
			@Param("startDate") LocalDate startDate,
			@Param("endDate") LocalDate endDate);

	@Query("""
			    SELECT lr FROM LeaveRequest lr
			    JOIN FETCH lr.employee e
			    LEFT JOIN FETCH lr.substituteTeacher st
			    WHERE lr.status IN :statuses
			      AND lr.startDate <= :endDate
			      AND lr.endDate >= :startDate
			      AND (:excludeLeaveId IS NULL OR lr.id <> :excludeLeaveId)
			""")
	List<LeaveRequest> findActiveOverlappingRange(
			@Param("statuses") Collection<RequestStatus> statuses,
			@Param("startDate") LocalDate startDate,
			@Param("endDate") LocalDate endDate,
			@Param("excludeLeaveId") Long excludeLeaveId);
}

