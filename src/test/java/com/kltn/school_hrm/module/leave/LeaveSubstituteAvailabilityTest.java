package com.kltn.school_hrm.module.leave;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kltn.school_hrm.module.academic.entity.SchoolClass;
import com.kltn.school_hrm.module.academic.entity.Semester;
import com.kltn.school_hrm.module.academic.repository.AcademicYearRepository;
import com.kltn.school_hrm.module.academic.repository.SemesterRepository;
import com.kltn.school_hrm.module.approval.repository.ApprovalActionRepository;
import com.kltn.school_hrm.module.approval.repository.ApprovalRequestRepository;
import com.kltn.school_hrm.module.approval.repository.ApprovalRequestStepRepository;
import com.kltn.school_hrm.module.approval.service.ApprovalEngineService;
import com.kltn.school_hrm.module.core.entity.Department;
import com.kltn.school_hrm.module.employee.entity.Employee;
import com.kltn.school_hrm.module.employee.repository.EmployeeRepository;
import com.kltn.school_hrm.module.leave.dto.request.LeaveCreateRequest;
import com.kltn.school_hrm.module.leave.dto.request.LeaveCreateRequest.SubstitutePeriodItem;
import com.kltn.school_hrm.module.leave.dto.response.LeaveResponse;
import com.kltn.school_hrm.module.leave.dto.response.SubstituteAvailabilityResponse;
import com.kltn.school_hrm.module.leave.dto.response.SubstituteAvailabilityResponse.CandidateAvailability;
import com.kltn.school_hrm.module.leave.dto.response.SubstituteAvailabilityResponse.ScheduledLessonItem;
import com.kltn.school_hrm.module.leave.entity.LeaveRequest;
import com.kltn.school_hrm.module.leave.repository.LeaveRequestRepository;
import com.kltn.school_hrm.module.leave.repository.LeaveSubstituteAssignmentRepository;
import com.kltn.school_hrm.module.payroll.dto.response.TaxPolicyResponse;
import com.kltn.school_hrm.module.payroll.entity.TaxPolicy;
import com.kltn.school_hrm.module.payroll.repository.TaxPolicyRepository;
import com.kltn.school_hrm.module.payroll.service.implement.TaxPolicyServiceImpl;
import com.kltn.school_hrm.shared.utils.EmployeeAccess;
import com.kltn.school_hrm.module.leave.service.LeaveApprovalService;
import com.kltn.school_hrm.module.leave.service.implement.LeaveRequestServiceImpl;
import com.kltn.school_hrm.module.scheduling.entity.TimeSlot;
import com.kltn.school_hrm.module.scheduling.entity.TimetableEntry;
import com.kltn.school_hrm.module.scheduling.repository.TimetableEntryRepository;
import com.kltn.school_hrm.module.teaching.entity.TeachingAssignment;
import com.kltn.school_hrm.module.teaching.repository.TeachingAssignmentRepository;
import com.kltn.school_hrm.module.teaching.repository.TeachingLogRepository;
import com.kltn.school_hrm.shared.enums.Enums.AcademicStatus;
import com.kltn.school_hrm.shared.enums.Enums.EmployeeStatus;
import com.kltn.school_hrm.shared.enums.Enums.LeaveCompensationType;
import com.kltn.school_hrm.shared.enums.Enums.LeaveType;
import com.kltn.school_hrm.shared.enums.Enums.RequestStatus;
import com.kltn.school_hrm.shared.enums.Enums.TimeSlotSession;
import com.kltn.school_hrm.shared.enums.Enums.TimetableStatus;
import com.kltn.school_hrm.shared.exception.custom.BusinessException;
import com.kltn.school_hrm.shared.utils.LeaveDayCalculator;

@ExtendWith(MockitoExtension.class)
class LeaveSubstituteAvailabilityTest {

    @Mock
    private LeaveRequestRepository leaveRequestRepository;
    @Mock
    private LeaveSubstituteAssignmentRepository leaveSubstituteAssignmentRepository;
    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private AcademicYearRepository academicYearRepository;
    @Mock
    private SemesterRepository semesterRepository;
    @Mock
    private TeachingAssignmentRepository teachingAssignmentRepository;
    @Mock
    private TeachingLogRepository teachingLogRepository;
    @Mock
    private TimetableEntryRepository timetableEntryRepository;
    @Mock
    private LeaveDayCalculator leaveDayCalculator;
    @Mock
    private LeaveApprovalService leaveApprovalService;
    @Mock
    private ApprovalEngineService approvalEngineService;
    @Mock
    private ApprovalRequestRepository approvalRequestRepository;
    @Mock
    private ApprovalRequestStepRepository approvalRequestStepRepository;
    @Mock
    private ApprovalActionRepository approvalActionRepository;

    @InjectMocks
    private LeaveRequestServiceImpl leaveRequestService;

    private Department mathDept;
    private Department itDept;
    private Employee requesterMath;
    private Employee mathFreeOnPeriod1;
    private Employee mathBusyOnPeriod1;
    private Employee itTeacher;
    private Semester activeSemester;
    private TimeSlot slot1;
    private TimeSlot slot3;

    @BeforeEach
    void setUp() {
        mathDept = Department.builder().id(10L).code("BAN-TOAN").name("Bộ môn Toán").build();
        itDept = Department.builder().id(20L).code("BAN-TIN").name("Bộ môn Tin học").build();

        requesterMath = Employee.builder()
                .id(1L).employeeCode("EMP-GV-001").fullName("Thầy Hoàng Văn Giáo Viên")
                .department(mathDept).status(EmployeeStatus.WORKING).build();

        mathFreeOnPeriod1 = Employee.builder()
                .id(2L).employeeCode("EMP-TOAN-T02").fullName("Cô Phạm Thị Đại Số")
                .department(mathDept).status(EmployeeStatus.WORKING).build();

        mathBusyOnPeriod1 = Employee.builder()
                .id(3L).employeeCode("EMP-TBT-001").fullName("ThS. Trần Thị Trưởng Ban Toán")
                .department(mathDept).status(EmployeeStatus.WORKING).build();

        itTeacher = Employee.builder()
                .id(4L).employeeCode("EMP-TIN-T01").fullName("Thầy Trương Văn Lập Trình")
                .department(itDept).status(EmployeeStatus.WORKING).build();

        activeSemester = Semester.builder()
                .id(100L).name("Học kỳ 1 (2025-2026)")
                .startDate(LocalDate.of(2025, 9, 1))
                .endDate(LocalDate.of(2026, 1, 15))
                .status(AcademicStatus.ACTIVE)
                .build();

        slot1 = TimeSlot.builder()
                .id(1L).periodNumber(1).session(TimeSlotSession.MORNING)
                .startTime(LocalTime.of(7, 0)).endTime(LocalTime.of(7, 45)).build();
        slot3 = TimeSlot.builder()
                .id(3L).periodNumber(3).session(TimeSlotSession.MORNING)
                .startTime(LocalTime.of(8, 50)).endTime(LocalTime.of(9, 35)).build();
    }

    private TimetableEntry buildEntry(Employee teacher, String className, int dayOfWeek, TimeSlot slot) {
        SchoolClass sc = SchoolClass.builder().name(className).build();
        TeachingAssignment ta = TeachingAssignment.builder()
                .teacher(teacher).schoolClass(sc).subjectName("Toán").build();
        return TimetableEntry.builder()
                .teachingAssignment(ta)
                .dayOfWeek(dayOfWeek)
                .timeSlot(slot)
                .build();
    }

    @Test
    void getSubstituteAvailability_filtersSameDepartmentAndDetectsFreeVsConflictingPeriods() {
        // Thứ 2 (2025-12-15 là Thứ 2):
        // - requesterMath dạy Tiết 1 lớp 10A1 vào Thứ 2
        // - mathFreeOnPeriod1 dạy Tiết 3 lớp 10A2 vào Thứ 2 -> Trống Tiết 1 (hợp lệ), Rảnh cả ngày T3, T4, T5, T6, T7
        // - mathBusyOnPeriod1 dạy Tiết 1 lớp 11A1 vào Thứ 2 -> Trùng Tiết 1 (bị loại)
        LocalDate monday = LocalDate.of(2025, 12, 15);

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(requesterMath));
        when(semesterRepository.findAll()).thenReturn(List.of(activeSemester));
        when(employeeRepository.findColleaguesByDepartmentAndStatus(10L, EmployeeStatus.WORKING, 1L))
                .thenReturn(List.of(mathFreeOnPeriod1, mathBusyOnPeriod1));
        when(timetableEntryRepository.findEntriesBySemesterAndStatus(100L, TimetableStatus.PUBLISHED))
                .thenReturn(List.of(
                        buildEntry(requesterMath, "10A1", 1, slot1),
                        buildEntry(mathFreeOnPeriod1, "10A2", 1, slot3),
                        buildEntry(mathBusyOnPeriod1, "11A1", 1, slot1)
                ));
        when(leaveRequestRepository.findActiveOverlappingRange(any(), eq(monday), eq(monday), eq(null)))
                .thenReturn(Collections.emptyList());

        SubstituteAvailabilityResponse resp = leaveRequestService.getSubstituteAvailability(1L, monday, monday);

        assertEquals(10L, resp.getDepartmentId());
        assertEquals("Bộ môn Toán", resp.getDepartmentName());
        assertEquals(1, resp.getRequesterLessonsInRange().size());
        assertEquals(2, resp.getCandidates().size());

        // Ứng viên hợp lệ được ưu tiên xếp đầu
        CandidateAvailability first = resp.getCandidates().get(0);
        assertEquals(2L, first.getEmployeeId());
        assertTrue(first.isEligible());
        assertEquals("AVAILABLE_NO_CONFLICT", first.getAvailabilityStatus());
        assertEquals(List.of(2, 3, 4, 5, 6), first.getFreeDaysOfWeek());

        // Ứng viên trùng tiết xếp sau và gắn eligible = false
        CandidateAvailability second = resp.getCandidates().get(1);
        assertEquals(3L, second.getEmployeeId());
        assertFalse(second.isEligible());
        assertEquals("CONFLICT_TIMETABLE", second.getAvailabilityStatus());
        assertFalse(second.getConflicts().isEmpty());
    }

    @Test
    void getSubstituteAvailability_marksCandidateIneligibleWhenOnLeave() {
        LocalDate monday = LocalDate.of(2025, 12, 15);

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(requesterMath));
        when(semesterRepository.findAll()).thenReturn(List.of(activeSemester));
        when(employeeRepository.findColleaguesByDepartmentAndStatus(10L, EmployeeStatus.WORKING, 1L))
                .thenReturn(List.of(mathFreeOnPeriod1));
        when(timetableEntryRepository.findEntriesBySemesterAndStatus(100L, TimetableStatus.PUBLISHED))
                .thenReturn(List.of(buildEntry(requesterMath, "10A1", 1, slot1)));

        LeaveRequest existingLeaveOfCandidate = LeaveRequest.builder()
                .id(99L)
                .employee(mathFreeOnPeriod1)
                .startDate(monday)
                .endDate(monday.plusDays(1))
                .status(RequestStatus.APPROVED)
                .build();
        when(leaveRequestRepository.findActiveOverlappingRange(any(), eq(monday), eq(monday), eq(null)))
                .thenReturn(List.of(existingLeaveOfCandidate));

        SubstituteAvailabilityResponse resp = leaveRequestService.getSubstituteAvailability(1L, monday, monday);

        assertEquals(1, resp.getCandidates().size());
        CandidateAvailability cand = resp.getCandidates().get(0);
        assertFalse(cand.isEligible());
        assertEquals("ON_LEAVE", cand.getAvailabilityStatus());
    }

    @Test
    void createLeaveRequest_rejectsSubstituteFromDifferentDepartment() {
        LocalDate monday = LocalDate.of(2025, 12, 15);
        LeaveCreateRequest req = new LeaveCreateRequest();
        req.setEmployeeId(1L);
        req.setLeaveType(LeaveType.PERSONAL);
        req.setStartDate(monday);
        req.setEndDate(monday);
        req.setCompensationType(LeaveCompensationType.SUBSTITUTE);
        req.setSubstituteTeacherId(4L); // Giáo viên Bộ môn Tin học (khác Bộ môn Toán)

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(requesterMath));
        when(employeeRepository.findById(4L)).thenReturn(Optional.of(itTeacher));
        when(leaveRequestRepository.existsOverlap(eq(1L), any(), eq(monday), eq(monday))).thenReturn(false);
        when(academicYearRepository.findFirstByStatus(AcademicStatus.ACTIVE)).thenReturn(Optional.empty());
        when(leaveDayCalculator.calculate(monday, monday)).thenReturn(BigDecimal.ONE);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> leaveRequestService.createLeaveRequest(req));
        assertTrue(ex.getMessage().contains("cùng Khoa / Bộ môn"));
    }

    @Test
    void createLeaveRequest_rejectsSubstituteWithTimetableConflict() {
        LocalDate monday = LocalDate.of(2025, 12, 15);
        LeaveCreateRequest req = new LeaveCreateRequest();
        req.setEmployeeId(1L);
        req.setLeaveType(LeaveType.PERSONAL);
        req.setStartDate(monday);
        req.setEndDate(monday);
        req.setCompensationType(LeaveCompensationType.SUBSTITUTE);
        req.setSubstituteTeacherId(3L); // Cùng Bộ môn Toán nhưng trùng Tiết 1 Thứ 2

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(requesterMath));
        when(employeeRepository.findById(3L)).thenReturn(Optional.of(mathBusyOnPeriod1));
        when(leaveRequestRepository.existsOverlap(eq(1L), any(), eq(monday), eq(monday))).thenReturn(false);
        when(academicYearRepository.findFirstByStatus(AcademicStatus.ACTIVE)).thenReturn(Optional.empty());
        when(leaveDayCalculator.calculate(monday, monday)).thenReturn(BigDecimal.ONE);

        when(semesterRepository.findAll()).thenReturn(List.of(activeSemester));
        when(employeeRepository.findColleaguesByDepartmentAndStatus(10L, EmployeeStatus.WORKING, 1L))
                .thenReturn(List.of(mathFreeOnPeriod1, mathBusyOnPeriod1));
        when(timetableEntryRepository.findEntriesBySemesterAndStatus(100L, TimetableStatus.PUBLISHED))
                .thenReturn(List.of(
                        buildEntry(requesterMath, "10A1", 1, slot1),
                        buildEntry(mathBusyOnPeriod1, "11A1", 1, slot1)
                ));
        when(leaveRequestRepository.findActiveOverlappingRange(any(), eq(monday), eq(monday), eq(null)))
                .thenReturn(Collections.emptyList());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> leaveRequestService.createLeaveRequest(req));
        assertTrue(ex.getMessage().contains("xung đột lịch"));
    }

    @Test
    void createLeaveRequest_allowsDifferentSubstitutesPerPeriodAndBlocksPeriodConflict() {
        LocalDate monday = LocalDate.of(2025, 12, 15);

        // Người xin nghỉ dạy Tiết 1 và Tiết 3 Thứ 2
        // GV #2 (mathFreeOnPeriod1): bận Tiết 3, rảnh Tiết 1
        // GV #3 (mathBusyOnPeriod1): bận Tiết 1, rảnh Tiết 3
        // -> Không GV nào rảnh cả 2 tiết, nhưng phân công T1=#2 và T3=#3 phải HỢP LỆ!
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(requesterMath));
        when(employeeRepository.findById(2L)).thenReturn(Optional.of(mathFreeOnPeriod1));
        when(employeeRepository.findById(3L)).thenReturn(Optional.of(mathBusyOnPeriod1));
        when(semesterRepository.findAll()).thenReturn(List.of(activeSemester));
        when(employeeRepository.findColleaguesByDepartmentAndStatus(10L, EmployeeStatus.WORKING, 1L))
                .thenReturn(List.of(mathFreeOnPeriod1, mathBusyOnPeriod1));
        when(timetableEntryRepository.findEntriesBySemesterAndStatus(100L, TimetableStatus.PUBLISHED))
                .thenReturn(List.of(
                        buildEntry(requesterMath, "10A1", 1, slot1),
                        buildEntry(requesterMath, "10A1", 1, slot3),
                        buildEntry(mathFreeOnPeriod1, "10A2", 1, slot3),
                        buildEntry(mathBusyOnPeriod1, "11A1", 1, slot1)
                ));
        when(leaveRequestRepository.existsOverlap(eq(1L), any(), eq(monday), eq(monday))).thenReturn(false);
        when(leaveRequestRepository.findActiveOverlappingRange(any(), eq(monday), eq(monday), eq(null)))
                .thenReturn(Collections.emptyList());
        when(leaveSubstituteAssignmentRepository.findActiveInDateRange(any(), eq(monday), eq(monday), eq(null)))
                .thenReturn(Collections.emptyList());
        when(academicYearRepository.findFirstByStatus(AcademicStatus.ACTIVE)).thenReturn(Optional.empty());
        when(leaveDayCalculator.calculate(monday, monday)).thenReturn(BigDecimal.ONE);
        when(leaveRequestRepository.save(any(LeaveRequest.class))).thenAnswer(inv -> {
            LeaveRequest saved = inv.getArgument(0);
            saved.setId(555L);
            return saved;
        });

        // 1. Kiểm tra API availability trả đủ candidateStatuses cho từng tiết
        SubstituteAvailabilityResponse avail = leaveRequestService.getSubstituteAvailability(1L, monday, monday);
        assertEquals(2, avail.getRequesterLessonsInRange().size());
        ScheduledLessonItem lessonP1 = avail.getRequesterLessonsInRange().get(0);
        ScheduledLessonItem lessonP3 = avail.getRequesterLessonsInRange().get(1);
        assertTrue(lessonP1.getCandidateStatuses().stream().anyMatch(s -> s.getEmployeeId().equals(2L) && s.isAvailable()));
        assertTrue(lessonP1.getCandidateStatuses().stream().anyMatch(s -> s.getEmployeeId().equals(3L) && !s.isAvailable()));
        assertTrue(lessonP3.getCandidateStatuses().stream().anyMatch(s -> s.getEmployeeId().equals(3L) && s.isAvailable()));
        assertTrue(lessonP3.getCandidateStatuses().stream().anyMatch(s -> s.getEmployeeId().equals(2L) && !s.isAvailable()));

        // 2. Tạo đơn nghỉ phân công T1 -> #2 và T3 -> #3 thành công
        LeaveCreateRequest validReq = LeaveCreateRequest.builder()
                .employeeId(1L)
                .leaveType(LeaveType.PERSONAL)
                .startDate(monday)
                .endDate(monday)
                .compensationType(LeaveCompensationType.SUBSTITUTE)
                .substituteAssignments(List.of(
                        SubstitutePeriodItem.builder().teachingDate(monday).timeSlotId(slot1.getId()).periodNumber(1).substituteTeacherId(2L).build(),
                        SubstitutePeriodItem.builder().teachingDate(monday).timeSlotId(slot3.getId()).periodNumber(3).substituteTeacherId(3L).build()
                ))
                .build();
        LeaveResponse created = leaveRequestService.createLeaveRequest(validReq);
        assertEquals(2, created.getSubstituteAssignments().size());
        assertEquals(2L, created.getSubstituteAssignments().get(0).getSubstituteTeacherId());
        assertEquals(3L, created.getSubstituteAssignments().get(1).getSubstituteTeacherId());

        // 3. Nếu chọn sai GV bận ở T1 (#3) -> phải bị chặn
        LeaveCreateRequest badReq = LeaveCreateRequest.builder()
                .employeeId(1L)
                .leaveType(LeaveType.PERSONAL)
                .startDate(monday)
                .endDate(monday)
                .compensationType(LeaveCompensationType.SUBSTITUTE)
                .substituteAssignments(List.of(
                        SubstitutePeriodItem.builder().teachingDate(monday).timeSlotId(slot1.getId()).periodNumber(1).substituteTeacherId(3L).build(),
                        SubstitutePeriodItem.builder().teachingDate(monday).timeSlotId(slot3.getId()).periodNumber(3).substituteTeacherId(3L).build()
                ))
                .build();
        BusinessException conflictEx = assertThrows(BusinessException.class,
                () -> leaveRequestService.createLeaveRequest(badReq));
        assertTrue(conflictEx.getMessage().contains("không thể dạy thay"));
    }

    @Test
    void employeeAccessIsSelfAndTaxPolicyLookupWorkSafely() {
        EmployeeAccess access = new EmployeeAccess(employeeRepository);
        when(employeeRepository.findByUserId(100L)).thenReturn(Optional.of(requesterMath));
        assertTrue(access.isSelf(1L, 100L));
        assertFalse(access.isSelf(2L, 100L));

        TaxPolicyRepository taxRepo = org.mockito.Mockito.mock(TaxPolicyRepository.class);
        TaxPolicyServiceImpl taxService = new TaxPolicyServiceImpl(taxRepo);
        TaxPolicy pNew = TaxPolicy.builder()
                .id(2L).code("TAX-VN-2026-V2").name("Thuế 2026 v2").version("v2")
                .effectiveFrom(LocalDate.of(2026, 6, 1))
                .personalDeduction(new BigDecimal("15500000"))
                .dependentDeduction(new BigDecimal("6200000"))
                .insuranceRate(new BigDecimal("0.105"))
                .isActive(true)
                .build();
        TaxPolicy pOld = TaxPolicy.builder()
                .id(1L).code("TAX-VN-2026").name("Thuế 2026").version("v1")
                .effectiveFrom(LocalDate.of(2026, 1, 1))
                .personalDeduction(new BigDecimal("15500000"))
                .dependentDeduction(new BigDecimal("6200000"))
                .insuranceRate(new BigDecimal("0.105"))
                .isActive(true)
                .build();
        when(taxRepo.findActivePoliciesForDate(any(LocalDate.class))).thenReturn(List.of(pNew, pOld));

        TaxPolicyResponse active = taxService.getCurrentPolicy(LocalDate.of(2026, 12, 1));
        assertEquals("TAX-VN-2026-V2", active.getCode());
    }
}
