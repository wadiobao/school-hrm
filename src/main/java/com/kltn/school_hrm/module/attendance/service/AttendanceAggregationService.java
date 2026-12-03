package com.kltn.school_hrm.module.attendance.service;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.kltn.school_hrm.module.attendance.entity.AttendanceRecord;

/**
 * Gom các raw logs trong ngày thành AttendanceRecord có ý nghĩa nghiệp vụ.
 * Internal processing - không cần Controller.
 *
 * Flow: RawLog → Aggregation → AttendanceRecord → Calculation
 */
public interface AttendanceAggregationService {

    /**
     * Aggregate raw logs của một nhân viên trong một ngày thành AttendanceRecord.
     * Tìm firstCheckIn (IN đầu tiên) và lastCheckOut (OUT cuối cùng).
     * Gọi AttendanceCalculationService để tính late/early/worked minutes.
     *
     * @param employeeId ID nhân viên
     * @param workDate ngày làm việc cần aggregate
     * @return AttendanceRecord đã được tính toán và lưu
     */
    AttendanceRecord aggregate(Long employeeId, LocalDate workDate);

    /**
     * Xác định ngày nghiệp vụ (businessDate) cho một sự kiện chấm công.
     * Nếu nhân viên có ca qua đêm (overNight=true) từ hôm qua kéo dài sang rạng sáng hôm nay
     * và eventTime nằm trong khung kết thúc ca (+2 giờ buffer), trả về ngày hôm qua.
     */
    LocalDate resolveBusinessDate(Long employeeId, LocalDateTime eventTime);
}
