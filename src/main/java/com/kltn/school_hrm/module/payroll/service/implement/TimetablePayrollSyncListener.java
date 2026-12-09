package com.kltn.school_hrm.module.payroll.service.implement;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.kltn.school_hrm.module.payroll.entity.Payroll;
import com.kltn.school_hrm.module.payroll.entity.PayrollPeriod;
import com.kltn.school_hrm.module.payroll.repository.PayrollRepository;
import com.kltn.school_hrm.module.payroll.service.PayrollCalculationService;
import com.kltn.school_hrm.module.scheduling.event.TimetableChangedEvent;
import com.kltn.school_hrm.shared.enums.Enums.PayrollStatus;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Lắng nghe sự kiện TKB thay đổi (TimetableChangedEvent) để tự động tính lại
 * các bảng lương đang ở trạng thái DRAFT thuộc học kỳ có TKB vừa cập nhật.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TimetablePayrollSyncListener {

    private final PayrollRepository payrollRepository;
    private final PayrollCalculationService payrollCalculationService;

    @EventListener
    @Transactional(rollbackFor = Exception.class)
    public void onTimetableChanged(TimetableChangedEvent event) {
        if (event.getSemesterStartDate() == null || event.getSemesterEndDate() == null
                || event.getAffectedTeacherIds() == null || event.getAffectedTeacherIds().isEmpty()) {
            return;
        }

        List<Payroll> draftPayrolls = payrollRepository.findByStatus(PayrollStatus.DRAFT);
        if (draftPayrolls.isEmpty()) {
            return;
        }

        int recalculated = 0;
        for (Payroll p : draftPayrolls) {
            if (p.getEmployee() == null || p.getPeriod() == null) {
                continue;
            }
            if (!event.getAffectedTeacherIds().contains(p.getEmployee().getId())) {
                continue;
            }
            PayrollPeriod period = p.getPeriod();
            if (period.getYear() == null || period.getMonth() == null) {
                continue;
            }
            YearMonth ym = YearMonth.of(period.getYear(), period.getMonth());
            LocalDate periodStart = ym.atDay(1);
            LocalDate periodEnd = ym.atEndOfMonth();

            boolean overlapsSemester = !periodEnd.isBefore(event.getSemesterStartDate())
                    && !periodStart.isAfter(event.getSemesterEndDate());
            if (!overlapsSemester) {
                continue;
            }

            try {
                payrollCalculationService.calculateForEmployee(period.getId(), p.getEmployee().getId());
                recalculated++;
            } catch (Exception ex) {
                log.warn("Không thể tự động tính lại bảng lương DRAFT #{} khi TKB thay đổi: {}",
                        p.getId(), ex.getMessage());
            }
        }

        if (recalculated > 0) {
            event.addFlaggedPayroll(recalculated);
            log.info("Đã tự động tính lại {} bảng lương DRAFT theo TKB mới (học kỳ {}).",
                    recalculated, event.getSemesterName());
        }
    }
}
