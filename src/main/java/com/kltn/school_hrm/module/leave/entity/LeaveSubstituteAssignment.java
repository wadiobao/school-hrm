package com.kltn.school_hrm.module.leave.entity;

import java.time.LocalDate;

import com.kltn.school_hrm.module.employee.entity.Employee;
import com.kltn.school_hrm.shared.entity.base.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Lưu phân công giáo viên dạy thay cho từng tiết học cụ thể trong đơn xin nghỉ phép.
 */
@Entity
@Table(name = "leave_substitute_assignments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class LeaveSubstituteAssignment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "leave_request_id", nullable = false)
    private LeaveRequest leaveRequest;

    @Column(name = "teaching_date", nullable = false)
    private LocalDate teachingDate;

    /** Thứ trong tuần (1=Thứ 2 .. 6=Thứ 7) */
    @Column(name = "day_of_week", nullable = false)
    private Integer dayOfWeek;

    @Column(name = "time_slot_id", nullable = false)
    private Long timeSlotId;

    @Column(name = "period_number")
    private Integer periodNumber;

    @Column(name = "time_slot_range", length = 40)
    private String timeSlotRange;

    @Column(name = "school_class_name", length = 60)
    private String schoolClassName;

    @Column(name = "subject_name", length = 120)
    private String subjectName;

    @Column(name = "teaching_assignment_id")
    private Long teachingAssignmentId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "substitute_teacher_id", nullable = false)
    private Employee substituteTeacher;
}
