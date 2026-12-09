package com.kltn.school_hrm.module.payroll;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kltn.school_hrm.module.academic.repository.SemesterRepository;
import com.kltn.school_hrm.module.attendance.entity.Attendance;
import com.kltn.school_hrm.module.attendance.entity.AttendanceRecord;
import com.kltn.school_hrm.module.attendance.repository.AttendanceRecordRepository;
import com.kltn.school_hrm.module.attendance.repository.AttendanceRepository;
import com.kltn.school_hrm.module.attendance.repository.EmployeeShiftAssignmentRepository;
import com.kltn.school_hrm.module.employee.entity.Contract;
import com.kltn.school_hrm.module.employee.entity.Employee;
import com.kltn.school_hrm.module.employee.repository.ContractRepository;
import com.kltn.school_hrm.module.employee.repository.EmployeeRepository;
import com.kltn.school_hrm.module.leave.repository.LeaveRequestRepository;
import com.kltn.school_hrm.module.payroll.calculator.InsuranceCalculator;
import com.kltn.school_hrm.module.payroll.calculator.PITCalculator;
import com.kltn.school_hrm.module.payroll.calculator.TaxDeductionCalculator;
import com.kltn.school_hrm.module.payroll.calculator.TaxableIncomeCalculator;
import com.kltn.school_hrm.module.payroll.dto.response.PayrollResponse;
import com.kltn.school_hrm.module.payroll.entity.Payroll;
import com.kltn.school_hrm.module.payroll.entity.PayrollPeriod;
import com.kltn.school_hrm.module.payroll.entity.TaxPolicy;
import com.kltn.school_hrm.module.payroll.repository.PayrollHistoryRepository;
import com.kltn.school_hrm.module.payroll.repository.PayrollItemRepository;
import com.kltn.school_hrm.module.payroll.repository.PayrollPeriodRepository;
import com.kltn.school_hrm.module.payroll.repository.PayrollRepository;
import com.kltn.school_hrm.module.payroll.service.TaxPolicyService;
import com.kltn.school_hrm.module.payroll.service.implement.PayrollCalculationServiceImpl;
import com.kltn.school_hrm.module.scheduling.repository.TimetableEntryRepository;
import com.kltn.school_hrm.module.teaching.repository.TeachingAssignmentRepository;
import com.kltn.school_hrm.module.teaching.repository.TeachingLogRepository;
import com.kltn.school_hrm.shared.enums.Enums.AttendanceStatus;
import com.kltn.school_hrm.shared.enums.Enums.ContractStatus;
import com.kltn.school_hrm.shared.enums.Enums.EmployeeStatus;
import com.kltn.school_hrm.shared.enums.Enums.LatePenaltyType;
import com.kltn.school_hrm.shared.enums.Enums.PayrollItemType;
import com.kltn.school_hrm.shared.enums.Enums.PayrollPeriodStatus;
import com.kltn.school_hrm.shared.enums.Enums.RequestStatus;
import com.kltn.school_hrm.shared.enums.Enums.TeachingAssignmentStatus;

@ExtendWith(MockitoExtension.class)
class PayrollContractBonusAndLatePenaltyTest {

    @Mock
    private PayrollPeriodRepository periodRepository;
    @Mock
    private PayrollRepository payrollRepository;
    @Mock
    private PayrollItemRepository payrollItemRepository;
    @Mock
    private PayrollHistoryRepository payrollHistoryRepository;
    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private ContractRepository contractRepository;
    @Mock
    private AttendanceRepository attendanceRepository;
    @Mock
    private AttendanceRecordRepository attendanceRecordRepository;
    @Mock
    private EmployeeShiftAssignmentRepository shiftAssignmentRepository;
    @Mock
    private LeaveRequestRepository leaveRequestRepository;
    @Mock
    private TeachingLogRepository teachingLogRepository;
    @Mock
    private TeachingAssignmentRepository teachingAssignmentRepository;
    @Mock
    private TimetableEntryRepository timetableEntryRepository;
    @Mock
    private SemesterRepository semesterRepository;
    @Mock
    private TaxPolicyService taxPolicyService;

    private PayrollCalculationServiceImpl calculationService;
    private PayrollPeriod openPeriod;
    private Employee teacher;
    private TaxPolicy policy2026;

    @BeforeEach
    void setUp() {
        InsuranceCalculator insuranceCalculator = new InsuranceCalculator();
        TaxableIncomeCalculator taxableIncomeCalculator = new TaxableIncomeCalculator();
        PITCalculator pitCalculator = new PITCalculator(new TaxDeductionCalculator());

        calculationService = new PayrollCalculationServiceImpl(
                periodRepository,
                payrollRepository,
                payrollItemRepository,
                payrollHistoryRepository,
                employeeRepository,
                contractRepository,
                attendanceRepository,
                attendanceRecordRepository,
                shiftAssignmentRepository,
                leaveRequestRepository,
                teachingLogRepository,
                teachingAssignmentRepository,
                timetableEntryRepository,
                semesterRepository,
                taxPolicyService,
                insuranceCalculator,
                taxableIncomeCalculator,
                pitCalculator
        );

        openPeriod = PayrollPeriod.builder()
                .id(1L)
                .month(12)
                .year(2026)
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .standardWorkDays(22)
                .status(PayrollPeriodStatus.OPEN)
                .build();

        teacher = Employee.builder()
                .id(10L)
                .employeeCode("EMP-GV-001")
                .fullName("Thầy Hoàng Văn Giáo Viên")
                .status(EmployeeStatus.WORKING)
                .dependentCount(0)
                .build();

        policy2026 = TaxPolicy.builder()
                .code("TAX-VN-2026")
                .version("2026-v1")
                .personalDeduction(new BigDecimal("15500000"))
                .dependentDeduction(new BigDecimal("6200000"))
                .insuranceRate(new BigDecimal("0.105"))
                .brackets(new ArrayList<>(PITCalculator.createDefault2026Brackets()))
                .build();

        when(periodRepository.findById(1L)).thenReturn(Optional.of(openPeriod));
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(teacher));
        when(payrollRepository.findByPeriodIdAndEmployeeId(1L, 10L)).thenReturn(Optional.empty());
        when(semesterRepository.findAll()).thenReturn(Collections.emptyList());
        when(teachingAssignmentRepository.findByTeacherIdAndStatus(10L, TeachingAssignmentStatus.ACTIVE))
                .thenReturn(Collections.emptyList());
        when(teachingLogRepository.findByActualTeacherIdAndTeachingDateBetweenAndStatus(
                10L, openPeriod.getStartDate(), openPeriod.getEndDate(), RequestStatus.APPROVED))
                .thenReturn(Collections.emptyList());
        when(taxPolicyService.getActivePolicyEntity(openPeriod.getEndDate())).thenReturn(policy2026);
        when(payrollRepository.save(any(Payroll.class))).thenAnswer(inv -> {
            Payroll p = inv.getArgument(0);
            if (p.getId() == null) p.setId(500L);
            return p;
        });
    }

    @Test
    void calculateForEmployee_appliesContractBonusAndPerOccurrenceLatePenalty() {
        Contract contract = Contract.builder()
                .id(100L)
                .contractNumber("HD-2026-01")
                .employee(teacher)
                .grossSalary(new BigDecimal("12000000")) // dưới ngưỡng chịu thuế TNCN
                .bonusAmount(new BigDecimal("2000000"))
                .bonusDescription("Thưởng chuyên môn học kỳ")
                .latePenaltyType(LatePenaltyType.PER_OCCURRENCE)
                .latePenaltyAmount(new BigDecimal("100000"))
                .status(ContractStatus.ACTIVE)
                .build();
        when(contractRepository.findActiveContractForPeriod(10L, openPeriod.getStartDate(), openPeriod.getEndDate()))
                .thenReturn(Optional.of(contract));

        // 3 ngày đi muộn trên bảng tổng hợp công AttendanceRecord
        List<AttendanceRecord> records = List.of(
                AttendanceRecord.builder().workDate(LocalDate.of(2026, 12, 2)).lateMinutes(15).status(AttendanceStatus.LATE).build(),
                AttendanceRecord.builder().workDate(LocalDate.of(2026, 12, 5)).lateMinutes(10).status(AttendanceStatus.LATE).build(),
                AttendanceRecord.builder().workDate(LocalDate.of(2026, 12, 9)).lateMinutes(20).status(AttendanceStatus.LATE).build(),
                AttendanceRecord.builder().workDate(LocalDate.of(2026, 12, 10)).lateMinutes(0).status(AttendanceStatus.PRESENT).build()
        );
        when(attendanceRecordRepository.findByEmployeeIdAndWorkDateBetween(10L, openPeriod.getStartDate(), openPeriod.getEndDate()))
                .thenReturn(records);
        // Ngày 02/12 đồng bộ trùng sang bảng Attendance legacy -> không được tính trùng thành 4 lần
        when(attendanceRepository.findByEmployeeIdAndWorkDateBetween(10L, openPeriod.getStartDate(), openPeriod.getEndDate()))
                .thenReturn(List.of(
                        Attendance.builder().workDate(LocalDate.of(2026, 12, 2)).lateMinutes(15).status(AttendanceStatus.LATE).build()
                ));

        PayrollResponse res = calculationService.calculateForEmployee(1L, 10L);

        // Gross = 12tr + 2tr thưởng = 14.000.000
        assertEquals(new BigDecimal("14000000"), res.getGrossSalary());
        assertEquals(3, res.getSnapshotLateCount());
        assertEquals(45, res.getSnapshotLateMinutes());

        // Bảo hiểm = 12tr * 10.5% = 1.260.000; Thuế = 0 (14tr < 15.5tr + 1.26tr); Phạt đi muộn = 3 * 100k = 300.000
        // Tổng khấu trừ = 1.260.000 + 300.000 = 1.560.000
        assertEquals(new BigDecimal("1560000"), res.getTotalDeductions());
        assertEquals(new BigDecimal("12440000"), res.getNetSalary());

        assertTrue(res.getItems().stream().anyMatch(i ->
                i.getType() == PayrollItemType.OTHER_EARNING
                && i.getDescription().contains("Thưởng chuyên môn học kỳ")
                && new BigDecimal("2000000").compareTo(i.getAmount()) == 0));

        assertTrue(res.getItems().stream().anyMatch(i ->
                i.getType() == PayrollItemType.OTHER_DEDUCTION
                && i.getDescription().contains("3 lần")
                && new BigDecimal("300000").compareTo(i.getAmount()) == 0));
    }

    @Test
    void calculateForEmployee_appliesPerMinuteLatePenalty() {
        Contract contract = Contract.builder()
                .id(101L)
                .contractNumber("HD-2026-02")
                .employee(teacher)
                .grossSalary(new BigDecimal("10000000"))
                .latePenaltyType(LatePenaltyType.PER_MINUTE)
                .latePenaltyAmount(new BigDecimal("5000")) // 5.000 đ / phút muộn
                .status(ContractStatus.ACTIVE)
                .build();
        when(contractRepository.findActiveContractForPeriod(10L, openPeriod.getStartDate(), openPeriod.getEndDate()))
                .thenReturn(Optional.of(contract));

        // 2 ngày đi muộn với tổng 25 phút
        when(attendanceRecordRepository.findByEmployeeIdAndWorkDateBetween(10L, openPeriod.getStartDate(), openPeriod.getEndDate()))
                .thenReturn(List.of(
                        AttendanceRecord.builder().workDate(LocalDate.of(2026, 12, 3)).lateMinutes(12).status(AttendanceStatus.LATE).build(),
                        AttendanceRecord.builder().workDate(LocalDate.of(2026, 12, 8)).lateMinutes(13).status(AttendanceStatus.LATE).build()
                ));
        when(attendanceRepository.findByEmployeeIdAndWorkDateBetween(10L, openPeriod.getStartDate(), openPeriod.getEndDate()))
                .thenReturn(Collections.emptyList());

        PayrollResponse res = calculationService.calculateForEmployee(1L, 10L);

        // Bảo hiểm = 10tr * 10.5% = 1.050.000; Phạt = 25 phút * 5.000 = 125.000 -> Tổng khấu trừ = 1.175.000
        assertEquals(2, res.getSnapshotLateCount());
        assertEquals(25, res.getSnapshotLateMinutes());
        assertEquals(new BigDecimal("1175000"), res.getTotalDeductions());
        assertEquals(new BigDecimal("8825000"), res.getNetSalary());

        assertTrue(res.getItems().stream().anyMatch(i ->
                i.getType() == PayrollItemType.OTHER_DEDUCTION
                && i.getDescription().contains("25 phút")
                && new BigDecimal("125000").compareTo(i.getAmount()) == 0));
    }

    @Test
    void calculateForEmployee_noPenaltyItemWhenTeacherIsOnTime() {
        Contract contract = Contract.builder()
                .id(102L)
                .contractNumber("HD-2026-03")
                .employee(teacher)
                .grossSalary(new BigDecimal("10000000"))
                .latePenaltyType(LatePenaltyType.PER_OCCURRENCE)
                .latePenaltyAmount(new BigDecimal("100000"))
                .status(ContractStatus.ACTIVE)
                .build();
        when(contractRepository.findActiveContractForPeriod(10L, openPeriod.getStartDate(), openPeriod.getEndDate()))
                .thenReturn(Optional.of(contract));

        when(attendanceRecordRepository.findByEmployeeIdAndWorkDateBetween(10L, openPeriod.getStartDate(), openPeriod.getEndDate()))
                .thenReturn(List.of(
                        AttendanceRecord.builder().workDate(LocalDate.of(2026, 12, 1)).lateMinutes(0).status(AttendanceStatus.PRESENT).build()
                ));
        when(attendanceRepository.findByEmployeeIdAndWorkDateBetween(10L, openPeriod.getStartDate(), openPeriod.getEndDate()))
                .thenReturn(Collections.emptyList());

        PayrollResponse res = calculationService.calculateForEmployee(1L, 10L);

        assertEquals(0, res.getSnapshotLateCount());
        assertEquals(0, res.getSnapshotLateMinutes());
        assertEquals(new BigDecimal("1050000"), res.getTotalDeductions()); // chỉ có BHXH 10.5%
        assertFalse(res.getItems().stream().anyMatch(i -> i.getType() == PayrollItemType.OTHER_DEDUCTION));
    }
}
