package com.kltn.school_hrm.module.leave.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.kltn.school_hrm.shared.entity.base.BaseEntity;
import com.kltn.school_hrm.module.core.entity.User;
import com.kltn.school_hrm.module.employee.entity.Employee;
import com.kltn.school_hrm.shared.enums.Enums.LeaveCompensationType;
import com.kltn.school_hrm.shared.enums.Enums.RequestStatus;
import com.kltn.school_hrm.shared.enums.Enums.LeaveType;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Entity
@Table(name = "leave_requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class LeaveRequest extends BaseEntity {

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "employee_id", nullable = false)
	private Employee employee;

	@Enumerated(EnumType.STRING)
	@Column(name = "leave_type", length = 30)
	private LeaveType leaveType;

	@Column(name = "start_date", nullable = false)
	private LocalDate startDate;

	@Column(name = "end_date", nullable = false)
	private LocalDate endDate;

	/** Số ngày nghỉ thực tế (loại trừ cuối tuần và ngày lễ). Bước tối thiểu: 0.5 */
	@Column(name = "total_days", nullable = false, precision = 5, scale = 1)
	private BigDecimal totalDays;

	@Column(columnDefinition = "TEXT")
	private String reason;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "substitute_teacher_id")
	private Employee substituteTeacher;

	/** Phương án bù tiết bắt buộc: Có giáo viên dạy thay (SUBSTITUTE) hoặc Dạy bù hôm khác (MAKEUP_OTHER_DAY) */
	@Enumerated(EnumType.STRING)
	@Column(name = "compensation_type", length = 30)
	private LeaveCompensationType compensationType;

	/** Ngày dạy bù (bắt buộc khi chọn MAKEUP_OTHER_DAY) */
	@Column(name = "makeup_date")
	private LocalDate makeupDate;

	/** Ghi chú tiết/lớp dạy bù (ví dụ: Dạy bù Tiết 3-4 lớp 6A1) */
	@Column(name = "makeup_note", length = 255)
	private String makeupNote;

	@OneToMany(mappedBy = "leaveRequest", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = false)
	private List<LeaveApproval> approvals;

	@OneToMany(mappedBy = "leaveRequest", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
	@Builder.Default
	private List<LeaveSubstituteAssignment> substituteAssignments = new ArrayList<>();

	@Enumerated(EnumType.STRING)
	@Column(length = 20)
	private RequestStatus status;
}
