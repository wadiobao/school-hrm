package com.kltn.school_hrm.module.attendance.dto.request;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Request DTO hỗ trợ phân ca hàng loạt theo 1 nhân viên (nhiều thứ) hoặc theo toàn bộ nhân viên của 1 chức vụ.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BulkAssignShiftRequest {

    /** ID nhân viên (dùng khi phân ca theo người). */
    private Long employeeId;

    /** ID chức vụ (dùng khi phân ca hàng loạt theo chức vụ). */
    private Long positionId;

    @NotNull(message = "Ca làm việc không được để trống")
    private Long shiftId;

    @NotNull(message = "Ngày bắt đầu áp dụng không được để trống")
    private LocalDate effectiveFrom;

    private LocalDate effectiveTo;

    @NotEmpty(message = "Vui lòng chọn ít nhất một thứ trong tuần")
    private List<DayOfWeek> daysOfWeek;

    /** Nếu true: tự động đóng/vô hiệu hóa các phân ca trùng lịch trước khi tạo phân ca mới. */
    @Builder.Default
    private Boolean overwriteOverlaps = false;
}
