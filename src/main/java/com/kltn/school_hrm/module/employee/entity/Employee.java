package com.kltn.school_hrm.module.employee.entity;

import java.time.LocalDate;

import com.kltn.school_hrm.shared.configuration.CccdEncryptionConverter;
import com.kltn.school_hrm.shared.entity.base.BaseEntity;
import com.kltn.school_hrm.module.core.entity.Department;
import com.kltn.school_hrm.module.core.entity.Position;
import com.kltn.school_hrm.module.core.entity.User;
import com.kltn.school_hrm.shared.enums.Enums.EmployeeStatus;
import com.kltn.school_hrm.shared.enums.Enums.TeacherType;
import com.kltn.school_hrm.shared.exception.custom.BusinessException;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Entity
@Table(name = "employees")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
public class Employee extends BaseEntity {

	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id", unique = true)
	private User user;

	@Column(name = "employee_code", nullable = false, unique = true, length = 20)
	private String employeeCode;

	@Column(name = "full_name", nullable = false, length = 100)
	private String fullName;

	@Column(name = "native_name", length = 100)
	private String nativeName;

	@Column(name = "date_of_birth")
	private LocalDate dateOfBirth;

	@Column(length = 10)
	private String gender;

	@Column(nullable = false, unique = true, length = 100)
	private String email;

	@Column(length = 20, unique = true)
	private String phone;

	@Column(length = 255)
	private String address;

	@Column(unique = true, nullable = false)
	@Convert(converter = CccdEncryptionConverter.class)
	private String citizenId;

	/** Blind index (HMAC-SHA256) phục vụ kiểm tra trùng CCCD chính xác khi citizenId mã hóa AES-GCM */
	@Column(name = "citizen_id_hash", length = 64)
	private String citizenIdHash;

	@Enumerated(EnumType.STRING)
	@Column(name = "teacher_type", length = 20)
	private TeacherType teacherType;

	@Column(length = 50)
	private String nationality;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "department_id", nullable = false)
	private Department department;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "position_id", nullable = false)
	private Position position;

	@Column(name = "join_date")
	private LocalDate joinDate;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private EmployeeStatus status;

	/** Số người phụ thuộc đăng ký giảm trừ gia cảnh thuế TNCN */
	@Column(name = "dependent_count")
	private Integer dependentCount;

	/** Đường dẫn ảnh khuôn mặt mẫu dùng cho nhận diện Face ID điểm danh */
	@Column(name = "face_image_url", length = 255)
	private String faceImageUrl;

	@OneToOne(mappedBy = "employee", fetch = FetchType.LAZY)
	private WorkPermitAndVisa workPermitAndVisa;

	public void changeStatus(EmployeeStatus target) {
		if (!canTransitionTo(target)) {
			throw new BusinessException(
					"Invalid status transition: "
							+ status + " -> " + target);
		}

		this.status = target;
	}

	private boolean canTransitionTo(EmployeeStatus target) {
		return switch (status) {
		case PROBATION ->
			target == EmployeeStatus.WORKING ||
					target == EmployeeStatus.RESIGNED;

		case WORKING ->
			target == EmployeeStatus.SUSPENDED ||
					target == EmployeeStatus.RESIGNED ||
					target == EmployeeStatus.RETIRED;

		case SUSPENDED ->
			target == EmployeeStatus.WORKING ||
					target == EmployeeStatus.RESIGNED;

		case RETIRED, RESIGNED ->
			false;
		};
	}
}
