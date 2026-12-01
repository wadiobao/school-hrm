package com.kltn.school_hrm.module.teaching.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.kltn.school_hrm.module.teaching.entity.TeachingLog;
import com.kltn.school_hrm.shared.enums.Enums.RequestStatus;

@Repository
public interface TeachingLogRepository extends JpaRepository<TeachingLog, Long> {

	List<TeachingLog> findByAssignmentId(Long assignmentId);
	List<TeachingLog> findByActualTeacherId(Long teacherId);
	List<TeachingLog> findByStatus(RequestStatus status);
	List<TeachingLog> findByActualTeacherIdAndTeachingDateBetweenAndStatus(
			Long teacherId, LocalDate startDate, LocalDate endDate, RequestStatus status);
}
