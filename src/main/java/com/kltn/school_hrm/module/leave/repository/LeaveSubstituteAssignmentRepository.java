package com.kltn.school_hrm.module.leave.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.kltn.school_hrm.module.leave.entity.LeaveSubstituteAssignment;
import com.kltn.school_hrm.shared.enums.Enums.RequestStatus;

@Repository
public interface LeaveSubstituteAssignmentRepository extends JpaRepository<LeaveSubstituteAssignment, Long> {

    List<LeaveSubstituteAssignment> findByLeaveRequestIdOrderByTeachingDateAscPeriodNumberAsc(Long leaveRequestId);

    @Query("""
            SELECT lsa FROM LeaveSubstituteAssignment lsa
            JOIN FETCH lsa.leaveRequest lr
            JOIN FETCH lsa.substituteTeacher sub
            WHERE lr.status IN :statuses
              AND lsa.teachingDate BETWEEN :startDate AND :endDate
              AND (:excludeLeaveId IS NULL OR lr.id <> :excludeLeaveId)
            """)
    List<LeaveSubstituteAssignment> findActiveInDateRange(
            @Param("statuses") List<RequestStatus> statuses,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("excludeLeaveId") Long excludeLeaveId);
}
