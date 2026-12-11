package com.kltn.school_hrm.module.employee.dto.request;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class EmployeeCreateRequest {

	@NotBlank(message = "Mã nhân viên không được để trống")
	private String employeeCode;

	@NotBlank(message = "Họ và tên không được để trống")
	private String fullName;

	private String nativeName;

	private LocalDate dateOfBirth;

	private String gender;

	@NotBlank(message = "Email không được để trống")
	@Email(message = "Email không đúng định dạng")
	private String email;

	private String phone;

	private String address;

	@NotBlank(message = "Căn cước công dân không được để trống")
	@Pattern(regexp = "^\\d{12}$", message = "Căn cước công dân (CCCD) phải gồm đúng 12 chữ số")
	private String citizenId;

	@NotNull(message = "Phòng ban/Khoa là bắt buộc")
	private Long departmentId;

	@NotNull(message = "Chức vụ là bắt buộc")
	private Long positionId;

	private LocalDate joinDate;

	// ID tài khoản User tương ứng (nếu đã tạo tài khoản đăng nhập trước đó)
	private Long userId;

	// Thông tin khởi tạo / cập nhật tài khoản đăng nhập cho nhân viên
	private String username;
	private String password;
	private String roleCode;

	// Ảnh khuôn mặt mẫu (Data URL Base64: data:image/jpeg;base64,...) dùng cho quét mặt Face ID
	private String faceImageBase64;
}
