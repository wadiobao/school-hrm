package com.kltn.school_hrm.shared.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import lombok.Getter;

public class Enums {

	@Getter
	public enum RoleCode {
		SUPER_ADMIN("Quản trị hệ thống"),
		BOARD_OF_DIRECTORS("Ban Giám hiệu"),
		HR_MANAGER("Trưởng phòng Nhân sự"),
		HEAD_OF_DEPARTMENT("Trưởng Bộ môn / Head of Faculty"),
		TEACHER("Giáo viên"),
		STAFF("Nhân viên Hành chính");

		private final String label;

		RoleCode(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum UserStatus {
		ACTIVE("Đang hoạt động"),
		INACTIVE("Tạm khóa"),
		SUSPENDED("Đình chỉ");

		private final String label;

		UserStatus(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum TeacherType {
		EXPAT("Giáo viên Nước ngoài"),
		LOCAL("Giáo viên Việt Nam"),
		BILINGUAL("Giáo viên Song ngữ");

		private final String label;

		TeacherType(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum EmployeeStatus {
		PROBATION("Đang thử việc"),
		WORKING("Đang làm việc"),
		SUSPENDED("Tạm đình chỉ"),
		RETIRED("Đã nghỉ hưu"),
		RESIGNED("Đã nghỉ việc");

		private final String label;

		EmployeeStatus(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum WorkPermitStatus {
		NOT_STARTED("Chưa làm"),
		IN_PROGRESS("Đang xử lý"),
		ACTIVE("Còn hiệu lực"),
		EXPIRED("Hết hạn");

		private final String label;

		WorkPermitStatus(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum DegreeType {
		DEGREE("Bằng cấp chuyên môn"),
		CERTIFICATE("Chứng chỉ sư phạm / Ngoại ngữ");

		private final String label;

		DegreeType(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum Currency {
		VND("Việt Nam Đồng"),
		USD("US Dollar");

		private final String label;

		Currency(String label) {
			this.label = label;
		}

		@JsonCreator
		public static Currency fromValue(String value) {
			for (Currency currency : Currency.values()) {
				if (currency.name().equalsIgnoreCase(value)) {
					return currency;
				}
			}
			throw new IllegalArgumentException("Invalid currency: " + value);
		}

		@JsonValue
		public String getValue() {
			return name();
		}
	}

	@Getter
	public enum ContractStatus {
		ACTIVE("Còn hiệu lực"),
		EXPIRED("Hết hạn"),
		TERMINATED("Đã chấm dứt");

		private final String label;

		ContractStatus(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum ContractType {
		PROBATION("Thử việc"),
		FIXED_TERM("Xác định thời hạn"),
		INDEFINITE_TERM("Không xác định thời hạn");

		private final String label;

		ContractType(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum LatePenaltyType {
		PER_OCCURRENCE("Phạt theo mỗi lần (ngày) đi muộn"),
		PER_MINUTE("Phạt theo mỗi phút đi muộn");

		private final String label;

		LatePenaltyType(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum Curriculum {
		IB("International Baccalaureate"),
		CAMBRIDGE("Cambridge International"),
		AMERICAN_AP("American Advanced Placement"),
		MOET("Chương trình Bộ GD&ĐT");

		private final String label;

		Curriculum(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum TeachingLogType {
		REGULAR("Tiết dạy chính khóa"),
		SUBSTITUTE("Dạy thay"),
		MAKEUP("Dạy bù"),
		OVERTIME("Dạy vượt giờ");

		private final String label;

		TeachingLogType(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum AttendanceSource {
		FINGERPRINT("Máy vân tay"),
		FACE("Nhận diện khuôn mặt"),
		RFID("Thẻ RFID/NFC"),
		QR_CODE("Quét mã QR"),
		MOBILE("Mobile app"),
		WEB("Web"),
		IMPORT("Import từ hệ thống khác"),
		MANUAL("HR nhập thủ công");

		private final String label;

		AttendanceSource(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum AttendanceEventType {
		IN("Chấm công vào"),
		OUT("Chấm công ra");

		private final String label;

		AttendanceEventType(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum AttendanceStatus {
		PRESENT("Có mặt"),
		LATE("Đi trễ"),
		EARLY_LEAVE("Về sớm"),
		ABSENT("Vắng mặt"),
		INCOMPLETE("Thiếu dữ liệu chấm công"),
		OUTSIDE_SHIFT("Ngoài ca làm");

		private final String label;

		AttendanceStatus(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum LeaveType {
		ANNUAL("Nghỉ việc riêng"),
		SICK("Nghỉ ốm"),
		MATERNITY("Nghỉ thai sản"),
		UNPAID("Nghỉ không lương"),
		PERSONAL("Nghỉ việc riêng / Công tác"),
		EMERGENCY("Nghỉ đột xuất");

		private final String label;

		LeaveType(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum LeaveCompensationType {
		SUBSTITUTE("Có giáo viên dạy thay / dạy bù"),
		MAKEUP_OTHER_DAY("Giáo viên tự dạy bù hôm khác");

		private final String label;

		LeaveCompensationType(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum RequestStatus {
		PENDING("Chờ phê duyệt"),
		APPROVED("Đã phê duyệt"),
		REJECTED("Từ chối"),
		CANCELLED("Đã hủy"),
		OVERDUE("Quá hạn phê duyệt");

		private final String label;

		RequestStatus(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum ComponentType {
		ALLOWANCE("Phụ cấp / Cộng"),
		DEDUCTION("Khoản khấu trừ");

		private final String label;

		ComponentType(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum PayrollStatus {
		DRAFT("Bản nháp"),
		CALCULATING("Đang tính toán"),
		REVIEW("Chờ phê duyệt"),
		LOCKED("Đã chốt"),
		PAID("Đã chi trả");

		private final String label;

		PayrollStatus(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum PaymentMethod {
		BANK_TRANSFER("Chuyển khoản"),
		CASH("Tiền mặt");

		private final String label;

		PaymentMethod(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum PaymentStatus {
		PENDING("Chờ xử lý"),
		COMPLETED("Hoàn tất"),
		FAILED("Thất bại");

		private final String label;

		PaymentStatus(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum PayrollPeriodStatus {
		OPEN("Đang mở"),
		LOCKED("Đã chốt");

		private final String label;

		PayrollPeriodStatus(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum PayrollItemType {
		BASE_SALARY("Lương cơ bản theo công"),
		OVERTIME("Làm thêm giờ"),
		ALLOWANCE("Phụ cấp"),
		TAX("Thuế TNCN"),
		INSURANCE("Bảo hiểm"),
		OTHER_EARNING("Thu nhập khác"),
		OTHER_DEDUCTION("Khấu trừ khác");

		private final String label;

		PayrollItemType(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum SalaryChangeReason {
		ANNUAL_REVIEW("Đánh giá hàng năm"),
		PROMOTION("Thăng chức"),
		PROBATION_COMPLETED("Hoàn thành thử việc"),
		ADJUSTMENT("Điều chỉnh"),
		OTHER("Khác");

		private final String label;

		SalaryChangeReason(String label) {
			this.label = label;
		}

		@JsonCreator
		public static SalaryChangeReason fromValue(String value) {
			for (SalaryChangeReason reason : SalaryChangeReason.values()) {
				if (reason.name().equalsIgnoreCase(value)) {
					return reason;
				}
			}
			throw new IllegalArgumentException("Invalid salary change reason: " + value);
		}

		@JsonValue
		public String getValue() {
			return name();
		}
	}

	@Getter
	public enum ApprovalStatus {
		PENDING("Chờ phê duyệt"),
		APPROVED("Đã phê duyệt"),
		REJECTED("Từ chối"),
		CANCELLED("Đã hủy"),
		SKIPPED("Bỏ qua");

		private final String label;

		ApprovalStatus(String label) {
			this.label = label;
		}

		@JsonValue
		public String getValue() {
			return name();
		}
	}

	@Getter
	public enum ApproverType {
		DIRECT_MANAGER("Quản lý trực tiếp"),
		PARENT_DEPARTMENT_MANAGER("Quản lý cấp trên / Ban Giám hiệu"),
		SPECIFIC_ROLE("Theo chức vụ / Vai trò"),
		SPECIFIC_EMPLOYEE("Chỉ định nhân sự cụ thể");

		private final String label;

		ApproverType(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum ApprovalActionType {
		SUBMIT("Nộp yêu cầu"),
		APPROVE("Phê duyệt"),
		REJECT("Từ chối"),
		CANCEL("Hủy yêu cầu"),
		FORWARD("Chuyển tiếp / Ủy quyền");

		private final String label;

		ApprovalActionType(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum ApprovalConditionType {
		NONE("Không có điều kiện"),
		MIN_LEAVE_DAYS("Số ngày nghỉ tối thiểu");

		private final String label;

		ApprovalConditionType(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum LeaveBalanceTransactionType {
		ACCRUAL("Cộng phép"),
		LEAVE("Sử dụng phép"),
		ADJUSTMENT("Điều chỉnh tăng/giảm"),
		EXPIRATION("Phép hết hạn");

		private final String label;

		LeaveBalanceTransactionType(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum PositionCode {
		PRINCIPAL("Hiệu trưởng"),
		HEAD_OF_HR("Trưởng phòng hành chính nhân sự"),
		VICE_PRINCIPAL("Phó hiệu trưởng"),
		HEAD_OF_DEPARTMENT("Trưởng ban chuyên môn"),
		TEACHER("Giáo viên"),
		STAFF("Nhân viên"),
		IT_ADMIN("Quản trị hệ thống");

		private final String label;

		PositionCode(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum AcademicStatus {
		PLANNING("Đang lập kế hoạch"),
		ACTIVE("Đang hoạt động"),
		COMPLETED("Đã kết thúc"),
		ARCHIVED("Đã lưu trữ");

		private final String label;

		AcademicStatus(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum ClassStatus {
		ACTIVE("Đang hoạt động"),
		INACTIVE("Tạm ngừng"),
		GRADUATED("Đã tốt nghiệp");

		private final String label;

		ClassStatus(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum SubjectStatus {
		ACTIVE("Đang giảng dạy"),
		INACTIVE("Ngừng giảng dạy");

		private final String label;

		SubjectStatus(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum ClassroomType {
		STANDARD("Phòng học tiêu chuẩn"),
		LAB("Phòng thực hành/Thí nghiệm"),
		GYM("Nhà đa năng/Thể chất"),
		AUDITORIUM("Hội trường");

		private final String label;

		ClassroomType(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum ClassroomStatus {
		AVAILABLE("Sẵn sàng"),
		MAINTENANCE("Đang bảo trì"),
		INACTIVE("Ngừng sử dụng");

		private final String label;

		ClassroomStatus(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum TimeSlotSession {
		MORNING("Buổi sáng"),
		AFTERNOON("Buổi chiều");

		private final String label;

		TimeSlotSession(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum TimetableStatus {
		DRAFT("Bản nháp"),
		VALIDATING("Đang kiểm tra"),
		REVIEW("Chờ phê duyệt"),
		PUBLISHED("Đã công bố"),
		ARCHIVED("Đã lưu trữ");

		private final String label;

		TimetableStatus(String label) {
			this.label = label;
		}
	}

	@Getter
	public enum TeachingAssignmentStatus {
		ACTIVE("Đang phân công"),
		TERMINATED("Đã kết thúc");

		private final String label;

		TeachingAssignmentStatus(String label) {
			this.label = label;
		}
	}
}
