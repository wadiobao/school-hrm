package com.kltn.school_hrm.module.payroll.service.implement;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kltn.school_hrm.module.academic.entity.Semester;
import com.kltn.school_hrm.module.academic.repository.SemesterRepository;
import com.kltn.school_hrm.module.attendance.repository.AttendanceRepository;
import com.kltn.school_hrm.module.employee.entity.Contract;
import com.kltn.school_hrm.module.employee.entity.Employee;
import com.kltn.school_hrm.module.employee.repository.ContractRepository;
import com.kltn.school_hrm.module.employee.repository.EmployeeRepository;
import com.kltn.school_hrm.module.leave.repository.LeaveRequestRepository;
import com.kltn.school_hrm.module.payroll.dto.response.PayrollResponse;
import com.kltn.school_hrm.module.payroll.entity.Payroll;
import com.kltn.school_hrm.module.payroll.entity.PayrollItem;
import com.kltn.school_hrm.module.payroll.entity.PayrollPeriod;
import com.kltn.school_hrm.module.payroll.repository.PayrollItemRepository;
import com.kltn.school_hrm.module.payroll.repository.PayrollPeriodRepository;
import com.kltn.school_hrm.module.payroll.repository.PayrollRepository;
import com.kltn.school_hrm.module.payroll.service.PayrollCalculationService;
import com.kltn.school_hrm.module.scheduling.entity.TimetableEntry;
import com.kltn.school_hrm.module.scheduling.repository.TimetableEntryRepository;
import com.kltn.school_hrm.module.teaching.entity.TeachingAssignment;
import com.kltn.school_hrm.module.teaching.entity.TeachingLog;
import com.kltn.school_hrm.module.teaching.repository.TeachingAssignmentRepository;
import com.kltn.school_hrm.module.teaching.repository.TeachingLogRepository;
import com.kltn.school_hrm.shared.enums.Enums.EmployeeStatus;
import com.kltn.school_hrm.shared.enums.Enums.PayrollItemType;
import com.kltn.school_hrm.shared.enums.Enums.PayrollPeriodStatus;
import com.kltn.school_hrm.shared.enums.Enums.PayrollStatus;
import com.kltn.school_hrm.shared.enums.Enums.RequestStatus;
import com.kltn.school_hrm.shared.enums.Enums.TeachingAssignmentStatus;
import com.kltn.school_hrm.shared.enums.Enums.TeachingLogType;
import com.kltn.school_hrm.shared.enums.Enums.TimetableStatus;
import com.kltn.school_hrm.shared.exception.custom.BusinessException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Triển khai tính lương tự động theo nghiệp vụ trường học (req.md):
 * <ol>
 *   <li>Lương cơ bản là LƯƠNG CỨNG mặc định 100% theo hợp đồng ACTIVE (không khấu trừ theo số ngày chấm công).</li>
 *   <li>Phân công giảng dạy gốc được lấy từ Thời khóa biểu đã Import (TimetableEntry / TeachingAssignment).</li>
 *   <li>Nếu giáo viên dạy nhiều hơn phân công TKB (dạy thay SUBSTITUTE, dạy tăng tiết OVERTIME, hoặc tổng tiết dạy vượt phân công kỳ)
 *       sẽ được cộng khoản Thưởng dạy thêm (OVERTIME) vào Gross và Thu nhập chịu thuế.</li>
 *   <li>Cộng phụ cấp hợp đồng, tính bảo hiểm và thuế TNCN lũy tiến.</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = Exception.class)
public class PayrollCalculationServiceImpl implements PayrollCalculationService {

    private static final int DEFAULT_MONTHLY_NORM_PERIODS = 76; // 19 tiết/tuần * 4 tuần
    private static final BigDecimal OVERTIME_MULTIPLIER = new BigDecimal("1.5");

    private final PayrollPeriodRepository periodRepository;
    private final PayrollRepository payrollRepository;
    private final PayrollItemRepository payrollItemRepository;
    private final com.kltn.school_hrm.module.payroll.repository.PayrollHistoryRepository payrollHistoryRepository;
    private final EmployeeRepository employeeRepository;
    private final ContractRepository contractRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final TeachingLogRepository teachingLogRepository;
    private final TeachingAssignmentRepository teachingAssignmentRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final SemesterRepository semesterRepository;
    private final com.kltn.school_hrm.module.payroll.service.TaxPolicyService taxPolicyService;
    private final com.kltn.school_hrm.module.payroll.calculator.InsuranceCalculator insuranceCalculator;
    private final com.kltn.school_hrm.module.payroll.calculator.TaxableIncomeCalculator taxableIncomeCalculator;
    private final com.kltn.school_hrm.module.payroll.calculator.PITCalculator pitCalculator;

    @Override
    public List<PayrollResponse> calculateForPeriod(Long periodId) {
        PayrollPeriod period = getPeriodOrThrow(periodId);

        List<Employee> employees = employeeRepository.findAll().stream()
                .filter(e -> e.getStatus() == EmployeeStatus.WORKING
                        || e.getStatus() == EmployeeStatus.PROBATION)
                .collect(Collectors.toList());

        List<PayrollResponse> results = new ArrayList<>();
        for (Employee employee : employees) {
            try {
                results.add(doCalculate(period, employee));
            } catch (BusinessException ex) {
                // Bỏ qua nhân viên không đủ điều kiện (ví dụ: không có hợp đồng)
                log.warn("Skip employee {} ({}): {}", employee.getId(), employee.getFullName(), ex.getMessage());
            }
        }
        return results;
    }

    @Override
    public PayrollResponse calculateForEmployee(Long periodId, Long employeeId) {
        PayrollPeriod period = getPeriodOrThrow(periodId);
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new BusinessException("Không tìm thấy nhân viên: " + employeeId));
        return doCalculate(period, employee);
    }

    // ─── Private helpers ───────────────────────────────────────────────────────

    private PayrollPeriod getPeriodOrThrow(Long periodId) {
        PayrollPeriod period = periodRepository.findById(periodId)
                .orElseThrow(() -> new BusinessException("Không tìm thấy kỳ lương: " + periodId));
        if (period.getStatus() == PayrollPeriodStatus.LOCKED) {
            throw new BusinessException("Kỳ lương đã chốt, không thể tính lại");
        }
        return period;
    }

    /** Tính lương cho một nhân viên trong kỳ và lưu vào DB (upsert: xóa cũ nếu DRAFT/CONFIRMED) */
    private PayrollResponse doCalculate(PayrollPeriod period, Employee employee) {
        LocalDate start = period.getStartDate();
        LocalDate end = period.getEndDate();
        int standardDays = period.getStandardWorkDays();

        // 0. Upsert: kiểm tra trạng thái và dọn dẹp bản ghi cũ nếu chưa chốt/chi trả
        payrollRepository.findByPeriodIdAndEmployeeId(period.getId(), employee.getId()).ifPresent(existing -> {
            if (existing.getStatus() == PayrollStatus.LOCKED || existing.getStatus() == PayrollStatus.PAID) {
                throw new BusinessException("Bảng lương của " + employee.getFullName() + " đã chốt (LOCKED) hoặc chi trả (PAID), không thể tính lại");
            }
            if (existing.getStatus() == PayrollStatus.CALCULATING) {
                throw new BusinessException("Bảng lương của " + employee.getFullName() + " đang được tính toán bởi tiến trình khác, vui lòng chờ");
            }
            payrollItemRepository.deleteByPayrollId(existing.getId());
            payrollRepository.delete(existing);
            payrollRepository.flush(); // đảm bảo xóa trước khi insert mới
        });

        // 1. Hợp đồng active trong kỳ
        Contract contract = contractRepository
                .findActiveContractForPeriod(employee.getId(), start, end)
                .orElseThrow(() -> new BusinessException(
                        "Nhân viên " + employee.getFullName() + " không có hợp đồng hiệu lực trong kỳ"));


        BigDecimal contractSalary = contract.getGrossSalary() != null
                ? contract.getGrossSalary()
                : BigDecimal.ZERO;

        // 2. Lương cứng mặc định 100% theo hợp đồng (không trừ theo ngày chấm công)
        BigDecimal unpaidLeaveDays = BigDecimal.ZERO;
        BigDecimal paidWorkDays = BigDecimal.valueOf(standardDays);
        BigDecimal baseSalary = contractSalary.setScale(0, RoundingMode.HALF_UP);

        // 3. Tính số tiết phân công từ TKB đã import và số tiết dạy vượt phân công / dạy thay
        int assignedPeriodsInPeriod = calculateAssignedPeriodsFromImportedTimetable(employee.getId(), start, end);
        List<TeachingLog> approvedLogs = teachingLogRepository
                .findByActualTeacherIdAndTeachingDateBetweenAndStatus(
                        employee.getId(), start, end, RequestStatus.APPROVED);

        int explicitExtraPeriods = approvedLogs.stream()
                .filter(l -> l.getType() == TeachingLogType.SUBSTITUTE || l.getType() == TeachingLogType.OVERTIME)
                .mapToInt(l -> l.getPeriodsTaught() != null ? l.getPeriodsTaught() : 0)
                .sum();

        int totalLoggedPeriods = approvedLogs.stream()
                .mapToInt(l -> l.getPeriodsTaught() != null ? l.getPeriodsTaught() : 0)
                .sum();

        int excessOverAssigned = (assignedPeriodsInPeriod > 0 && totalLoggedPeriods > assignedPeriodsInPeriod)
                ? (totalLoggedPeriods - assignedPeriodsInPeriod)
                : 0;

        int extraPeriods = Math.max(explicitExtraPeriods, excessOverAssigned);
        int effectiveTeachingPeriods = Math.max(totalLoggedPeriods, assignedPeriodsInPeriod + explicitExtraPeriods);

        BigDecimal extraTeachingBonus = BigDecimal.ZERO;
        BigDecimal bonusPerPeriod = BigDecimal.ZERO;
        if (extraPeriods > 0 && contractSalary.signum() > 0) {
            int normDivisor = Math.max(assignedPeriodsInPeriod, DEFAULT_MONTHLY_NORM_PERIODS);
            bonusPerPeriod = contractSalary
                    .divide(BigDecimal.valueOf(normDivisor), 4, RoundingMode.HALF_UP)
                    .multiply(OVERTIME_MULTIPLIER)
                    .setScale(0, RoundingMode.HALF_UP);
            extraTeachingBonus = bonusPerPeriod.multiply(BigDecimal.valueOf(extraPeriods));
        }

        // 4. Phụ cấp từ hợp đồng
        BigDecimal housingAllowance = orZero(contract.getHousingAllowance());
        BigDecimal flightAllowance = orZero(contract.getFlightAllowance());
        BigDecimal relocationAllowance = orZero(contract.getRelocationAllowance());
        BigDecimal totalAllowances = housingAllowance.add(flightAllowance).add(relocationAllowance);

        // 5. Gross = lương cứng + phụ cấp + thưởng dạy vượt phân công
        BigDecimal gross = baseSalary.add(totalAllowances).add(extraTeachingBonus);

        // 6. Lấy chính sách thuế TNCN hiệu lực tại thời điểm kết thúc kỳ lương
        com.kltn.school_hrm.module.payroll.entity.TaxPolicy activeTaxPolicy = taxPolicyService.getActivePolicyEntity(end);

        // 7. Bảo hiểm (tính trên lương hợp đồng theo tỷ lệ trong TaxPolicy)
        BigDecimal insurance = insuranceCalculator.calculate(contractSalary, activeTaxPolicy);

        // 8. Thu nhập chịu thuế (Taxable Income) = Lương cứng + Thưởng dạy thêm + các khoản phụ cấp chịu thuế
        BigDecimal taxableIncome = taxableIncomeCalculator.calculate(
                baseSalary.add(extraTeachingBonus), contract, activeTaxPolicy);

        // 9. Số người phụ thuộc từ hồ sơ nhân viên
        int dependentCount = employee.getDependentCount() != null ? employee.getDependentCount() : 0;

        // 10. Thuế TNCN lũy tiến theo chính sách đang cấu hình
        com.kltn.school_hrm.module.payroll.tax.TaxCalculationResult taxResult = pitCalculator.calculate(
                taxableIncome, insurance, dependentCount, activeTaxPolicy);
        BigDecimal tax = taxResult.getPitAmount();

        BigDecimal totalDeductions = insurance.add(tax);
        BigDecimal netSalary = gross.subtract(totalDeductions).max(BigDecimal.ZERO);

        // 11. Lưu Payroll ở trạng thái CALCULATING
        Payroll payroll = Payroll.builder()
                .period(period)
                .employee(employee)
                .snapshotEmployeeName(employee.getFullName())
                .snapshotContractSalary(contractSalary)
                .snapshotStandardDays(standardDays)
                .snapshotUnpaidLeaveDays(unpaidLeaveDays)
                .snapshotTaxableIncome(taxResult.getTaxableBase())
                .policyVersion(taxResult.getPolicyVersion())
                .paidWorkDays(paidWorkDays)
                .totalTeachingHours(BigDecimal.valueOf(effectiveTeachingPeriods))
                .grossSalary(gross)
                .totalDeductions(totalDeductions)
                .netSalary(netSalary)
                .status(PayrollStatus.CALCULATING)
                .note(extraPeriods > 0
                        ? String.format("Phân công TKB: %d tiết | Dạy vượt/thay: +%d tiết", assignedPeriodsInPeriod, extraPeriods)
                        : (assignedPeriodsInPeriod > 0 ? String.format("Phân công TKB: %d tiết", assignedPeriodsInPeriod) : null))
                .build();
        payroll = payrollRepository.save(payroll);

        // 12. Lưu PayrollItems
        List<PayrollItem> items = new ArrayList<>();
        items.add(item(payroll, PayrollItemType.BASE_SALARY,
                "Lương cứng theo hợp đồng (100% mặc định)", baseSalary));
        if (extraTeachingBonus.signum() > 0) {
            items.add(item(payroll, PayrollItemType.OVERTIME,
                    String.format("Thưởng dạy vượt phân công TKB / dạy thay (%d tiết)", extraPeriods),
                    extraTeachingBonus));
        }
        if (housingAllowance.signum() > 0)
            items.add(item(payroll, PayrollItemType.ALLOWANCE, "Phụ cấp nhà ở", housingAllowance));
        if (flightAllowance.signum() > 0)
            items.add(item(payroll, PayrollItemType.ALLOWANCE, "Phụ cấp đi lại", flightAllowance));
        if (relocationAllowance.signum() > 0)
            items.add(item(payroll, PayrollItemType.ALLOWANCE, "Phụ cấp di chuyển", relocationAllowance));

        String insuranceRateText = activeTaxPolicy.getInsuranceRate() != null
                ? activeTaxPolicy.getInsuranceRate().multiply(new BigDecimal("100")).stripTrailingZeros().toPlainString() + "%"
                : "10.5%";
        items.add(item(payroll, PayrollItemType.INSURANCE,
                "Bảo hiểm NLĐ (" + insuranceRateText + " lương HĐ)", insurance));
        if (tax.signum() > 0)
            items.add(item(payroll, PayrollItemType.TAX,
                    "Thuế TNCN (" + taxResult.getPolicyVersion() + " lũy tiến)", tax));

        payrollItemRepository.saveAll(items);
        payroll.setItems(items);

        // 14. Sau khi tất cả PayrollItem tính và lưu thành công, chuyển sang REVIEW (req 6.2)
        payroll.setStatus(PayrollStatus.REVIEW);
        payroll = payrollRepository.save(payroll);

        payrollHistoryRepository.save(com.kltn.school_hrm.module.payroll.entity.PayrollHistory.of(
                payroll,
                PayrollStatus.CALCULATING,
                PayrollStatus.REVIEW,
                null,
                "SYSTEM",
                "Tính toán tự động hoàn tất cho kỳ " + period.getMonth() + "/" + period.getYear()
        ));

        return toResponse(payroll);
    }

    /**
     * Tính tổng số tiết phân công của giáo viên trong kỳ lương [start, end]
     * dựa trên Thời khóa biểu đã Import (TimetableEntry / TeachingAssignment).
     */
    private int calculateAssignedPeriodsFromImportedTimetable(Long teacherId, LocalDate start, LocalDate end) {
        List<Semester> semesters = semesterRepository.findAll();
        Semester matchedSemester = semesters.stream()
                .filter(s -> !end.isBefore(s.getStartDate()) && !start.isAfter(s.getEndDate()))
                .findFirst()
                .orElse(null);

        if (matchedSemester != null) {
            List<TimetableEntry> entries = timetableEntryRepository
                    .findEntriesBySemesterAndStatus(matchedSemester.getId(), TimetableStatus.PUBLISHED);
            if (entries.isEmpty()) {
                entries = timetableEntryRepository.findEntriesBySemesterAndStatus(matchedSemester.getId(), null);
            }

            List<TimetableEntry> teacherEntries = entries.stream()
                    .filter(te -> te.getTeachingAssignment() != null
                            && te.getTeachingAssignment().getTeacher() != null
                            && te.getTeachingAssignment().getTeacher().getId().equals(teacherId))
                    .collect(Collectors.toList());

            if (!teacherEntries.isEmpty()) {
                int total = 0;
                LocalDate effectiveStart = start.isBefore(matchedSemester.getStartDate())
                        ? matchedSemester.getStartDate() : start;
                LocalDate effectiveEnd = end.isAfter(matchedSemester.getEndDate())
                        ? matchedSemester.getEndDate() : end;

                for (LocalDate d = effectiveStart; !d.isAfter(effectiveEnd); d = d.plusDays(1)) {
                    int dow = d.getDayOfWeek().getValue(); // 1=Mon .. 7=Sun
                    for (TimetableEntry te : teacherEntries) {
                        if (te.getDayOfWeek() != null && te.getDayOfWeek().equals(dow)) {
                            total++;
                        }
                    }
                }
                return total;
            }
        }

        // Fallback: tính theo tổng weeklyContactHours của các TeachingAssignment đã đồng bộ từ TKB import * 4 tuần
        List<TeachingAssignment> activeAssignments = teachingAssignmentRepository
                .findByTeacherIdAndStatus(teacherId, TeachingAssignmentStatus.ACTIVE);
        double weeklyHours = activeAssignments.stream()
                .mapToDouble(a -> a.getWeeklyContactHours() != null ? a.getWeeklyContactHours() : 0.0)
                .sum();
        return (int) Math.round(weeklyHours * 4.0);
    }

    private PayrollItem item(Payroll payroll, PayrollItemType type, String desc, BigDecimal amount) {
        return PayrollItem.builder()
                .payroll(payroll)
                .type(type)
                .description(desc)
                .amount(amount)
                .build();
    }

    private BigDecimal orZero(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }

    private PayrollResponse toResponse(Payroll p) {
        List<PayrollResponse.PayrollItemResponse> itemResponses = p.getItems() == null
                ? List.of()
                : p.getItems().stream()
                        .map(i -> PayrollResponse.PayrollItemResponse.builder()
                                .id(i.getId())
                                .type(i.getType())
                                .description(i.getDescription())
                                .amount(i.getAmount())
                                .build())
                        .collect(Collectors.toList());

        return PayrollResponse.builder()
                .id(p.getId())
                .periodId(p.getPeriod().getId())
                .month(p.getPeriod().getMonth())
                .year(p.getPeriod().getYear())
                .employeeId(p.getEmployee().getId())
                .employeeName(p.getSnapshotEmployeeName())
                .employeeCode(p.getEmployee() != null ? p.getEmployee().getEmployeeCode() : null)
                .snapshotContractSalary(p.getSnapshotContractSalary())
                .snapshotStandardDays(p.getSnapshotStandardDays())
                .paidWorkDays(p.getPaidWorkDays())
                .totalTeachingHours(p.getTotalTeachingHours())
                .snapshotUnpaidLeaveDays(p.getSnapshotUnpaidLeaveDays())
                .snapshotTaxableIncome(p.getSnapshotTaxableIncome())
                .policyVersion(p.getPolicyVersion())
                .grossSalary(p.getGrossSalary())
                .totalDeductions(p.getTotalDeductions())
                .netSalary(p.getNetSalary())
                .status(p.getStatus())
                .note(p.getNote())
                .calculatedAt(p.getCreatedAt())
                .items(itemResponses)
                .build();
    }
}

