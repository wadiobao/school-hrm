package com.kltn.school_hrm.module.employee.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.kltn.school_hrm.shared.enums.Enums.ContractStatus;
import com.kltn.school_hrm.shared.enums.Enums.ContractType;
import com.kltn.school_hrm.shared.enums.Enums.Currency;
import com.kltn.school_hrm.shared.enums.Enums.LatePenaltyType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ContractRequest {

    @NotBlank(message = "Số hợp đồng không được để trống")
    @Size(max = 50, message = "Số hợp đồng không vượt quá 50 ký tự")
    private String contractNumber;

    @NotNull(message = "ID nhân viên không được để trống")
    private Long employeeId;

    @NotNull(message = "ID vị trí không được để trống")
    private Long positionId;

    @NotNull(message = "Ngày bắt đầu không được để trống")
    private LocalDate startDate;

    private LocalDate endDate; // Để null nếu loại hợp đồng là INDEFINITE_TERM

    @NotNull(message = "Loại hợp đồng không được để trống")
    private ContractType type;

    private ContractStatus status; // Có thể null khi Tạo mới (Service tự set ACTIVE), truyền giá trị khi Update

    @NotNull(message = "Lương gross không được để trống")
    @DecimalMin(value = "0.0", message = "Lương gross phải lớn hơn hoặc bằng 0")
    private BigDecimal grossSalary;

    @NotNull(message = "Đơn vị tiền tệ không được để trống")
    private Currency currency;

    @DecimalMin(value = "0.0", message = "Phụ cấp nhà ở phải lớn hơn hoặc bằng 0")
    private BigDecimal housingAllowance;

    @DecimalMin(value = "0.0", message = "Phụ cấp vé máy bay phải lớn hơn hoặc bằng 0")
    private BigDecimal flightAllowance;

    @DecimalMin(value = "0.0", message = "Phụ cấp di dời phải lớn hơn hoặc bằng 0")
    private BigDecimal relocationAllowance;

    @DecimalMin(value = "0.0", message = "Mức thưởng hợp đồng phải lớn hơn hoặc bằng 0")
    private BigDecimal bonusAmount;

    @Size(max = 200, message = "Mô tả thưởng không vượt quá 200 ký tự")
    private String bonusDescription;

    private LatePenaltyType latePenaltyType;

    @DecimalMin(value = "0.0", message = "Mức phạt đi muộn phải lớn hơn hoặc bằng 0")
    private BigDecimal latePenaltyAmount;

    /** Dữ liệu ảnh hợp đồng dạng Base64 Data URL (bắt buộc khi tạo mới / gia hạn hợp đồng) */
    private String contractImageBase64;

    private String contractImageFileName;
}
