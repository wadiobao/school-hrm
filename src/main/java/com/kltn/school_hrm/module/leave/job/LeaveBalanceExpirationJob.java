package com.kltn.school_hrm.module.leave.job;

import java.time.LocalDate;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.kltn.school_hrm.module.leave.service.LeaveBalanceService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Nghiệp vụ mới (req.md): Không sử dụng quỹ nghỉ phép năm (làm việc theo năm học, có nghỉ hè).
 * Các cron job cấp/hết hạn quỹ phép đã được vô hiệu hóa.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class LeaveBalanceExpirationJob {

    private final LeaveBalanceService leaveBalanceService;

    public void expirePreviousYearLeaveBalances() {
        log.debug("Bỏ qua job hết hạn quỹ phép do hệ thống không sử dụng quỹ nghỉ phép.");
    }

    public void accrueNewYearLeaveBalances() {
        log.debug("Bỏ qua job cấp quỹ phép năm mới do hệ thống không sử dụng quỹ nghỉ phép.");
    }
}

