package com.kltn.school_hrm.module.scheduling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.kltn.school_hrm.module.academic.entity.AcademicYear;
import com.kltn.school_hrm.module.academic.entity.Classroom;
import com.kltn.school_hrm.module.academic.entity.SchoolClass;
import com.kltn.school_hrm.module.academic.entity.Semester;
import com.kltn.school_hrm.module.academic.entity.Subject;
import com.kltn.school_hrm.module.academic.repository.AcademicYearRepository;
import com.kltn.school_hrm.module.academic.repository.ClassSubjectRepository;
import com.kltn.school_hrm.module.academic.repository.ClassroomRepository;
import com.kltn.school_hrm.module.academic.repository.SchoolClassRepository;
import com.kltn.school_hrm.module.academic.repository.SemesterRepository;
import com.kltn.school_hrm.module.academic.repository.SubjectRepository;
import com.kltn.school_hrm.module.attendance.dto.request.AttendanceSummaryExportRequest;
import com.kltn.school_hrm.module.attendance.dto.response.AttendanceCalculationResult;
import com.kltn.school_hrm.module.attendance.entity.Attendance;
import com.kltn.school_hrm.module.attendance.entity.AttendanceRecord;
import com.kltn.school_hrm.module.attendance.entity.AttendanceSession;
import com.kltn.school_hrm.module.attendance.entity.EmployeeShiftAssignment;
import com.kltn.school_hrm.module.attendance.entity.Shift;
import com.kltn.school_hrm.module.attendance.service.implement.AttendanceCalculationServiceImpl;
import com.kltn.school_hrm.module.attendance.service.implement.AttendanceExcelExportService;
import com.kltn.school_hrm.module.attendance.service.implement.TimetableScheduleResolver;
import com.kltn.school_hrm.module.core.entity.Position;
import com.kltn.school_hrm.module.employee.entity.Employee;
import com.kltn.school_hrm.module.employee.repository.EmployeeRepository;
import com.kltn.school_hrm.module.leave.entity.LeaveRequest;
import com.kltn.school_hrm.module.leave.entity.LeaveSubstituteAssignment;
import com.kltn.school_hrm.module.leave.repository.LeaveRequestRepository;
import com.kltn.school_hrm.module.leave.repository.LeaveSubstituteAssignmentRepository;
import com.kltn.school_hrm.module.leave.service.implement.TimetableLeaveConflictListener;
import com.kltn.school_hrm.module.scheduling.dto.response.MonthlyTimetableResponse;
import com.kltn.school_hrm.module.scheduling.dto.response.SlotAvailabilityResponse;
import com.kltn.school_hrm.module.scheduling.dto.response.TimetableImportResultResponse;
import com.kltn.school_hrm.module.scheduling.entity.TimeSlot;
import com.kltn.school_hrm.module.scheduling.entity.Timetable;
import com.kltn.school_hrm.module.scheduling.entity.TimetableEntry;
import com.kltn.school_hrm.module.scheduling.event.TimetableChangedEvent;
import com.kltn.school_hrm.module.scheduling.repository.TimeSlotRepository;
import com.kltn.school_hrm.module.scheduling.repository.TimetableEntryRepository;
import com.kltn.school_hrm.module.scheduling.repository.TimetableRepository;
import com.kltn.school_hrm.module.scheduling.service.implement.MonthlyTimetableService;
import com.kltn.school_hrm.module.scheduling.service.implement.TimetableEntryServiceImpl;
import com.kltn.school_hrm.module.scheduling.service.implement.TimetableImportServiceImpl;
import com.kltn.school_hrm.module.scheduling.statemachine.TimetableStateMachine;
import com.kltn.school_hrm.module.teaching.dto.response.TeacherWorkloadResponse;
import com.kltn.school_hrm.module.teaching.entity.TeacherSubjectQualification;
import com.kltn.school_hrm.module.teaching.entity.TeachingAssignment;
import com.kltn.school_hrm.module.teaching.repository.TeacherSubjectQualificationRepository;
import com.kltn.school_hrm.module.teaching.repository.TeachingAssignmentRepository;
import com.kltn.school_hrm.module.teaching.repository.TeachingNormRepository;
import com.kltn.school_hrm.module.teaching.service.implement.TeacherWorkloadServiceImpl;
import com.kltn.school_hrm.shared.configuration.dto.CustomPrincipal;
import com.kltn.school_hrm.shared.enums.Enums.AcademicStatus;
import com.kltn.school_hrm.shared.enums.Enums.AttendanceStatus;
import com.kltn.school_hrm.shared.enums.Enums.ClassroomStatus;
import com.kltn.school_hrm.shared.enums.Enums.EmployeeStatus;
import com.kltn.school_hrm.shared.enums.Enums.PositionCode;
import com.kltn.school_hrm.shared.enums.Enums.RequestStatus;
import com.kltn.school_hrm.shared.enums.Enums.SubjectStatus;
import com.kltn.school_hrm.shared.enums.Enums.TeachingAssignmentStatus;
import com.kltn.school_hrm.shared.enums.Enums.TimeSlotSession;
import com.kltn.school_hrm.shared.enums.Enums.TimetableStatus;
import com.kltn.school_hrm.shared.utils.SchedulingSecurity;

class TimetableCoreIntegrationTest {

    @Test
    void teacherWorkloadCountsDirectlyFromPublishedTimetable() {
        EmployeeRepository empRepo = mock(EmployeeRepository.class);
        SemesterRepository semRepo = mock(SemesterRepository.class);
        SchoolClassRepository classRepo = mock(SchoolClassRepository.class);
        TeachingAssignmentRepository taRepo = mock(TeachingAssignmentRepository.class);
        ClassSubjectRepository csRepo = mock(ClassSubjectRepository.class);
        TeachingNormRepository normRepo = mock(TeachingNormRepository.class);
        TimetableEntryRepository entryRepo = mock(TimetableEntryRepository.class);

        TeacherWorkloadServiceImpl service = new TeacherWorkloadServiceImpl(
                empRepo, semRepo, classRepo, taRepo, csRepo, normRepo, entryRepo);

        Employee teacher = Employee.builder().id(10L).fullName("Nguyễn Văn A").build();
        AcademicYear ay = AcademicYear.builder().id(1L).name("2025-2026").build();
        Semester sem = Semester.builder().id(2L).name("HK1").academicYear(ay).build();
        SchoolClass sc = SchoolClass.builder().id(3L).name("6A1").academicYear(ay).build();
        Subject subj = Subject.builder().id(4L).name("Toán").build();
        TeachingAssignment ta = TeachingAssignment.builder().id(5L).teacher(teacher).schoolClass(sc).subject(subj).build();
        Timetable tt = Timetable.builder().id(6L).schoolClass(sc).semester(sem).status(TimetableStatus.PUBLISHED).build();
        TimeSlot ts1 = TimeSlot.builder().id(1L).periodNumber(1).startTime(LocalTime.of(7, 0)).endTime(LocalTime.of(7, 45)).build();
        TimeSlot ts2 = TimeSlot.builder().id(2L).periodNumber(2).startTime(LocalTime.of(7, 50)).endTime(LocalTime.of(8, 35)).build();

        List<TimetableEntry> published = List.of(
                TimetableEntry.builder().id(100L).timetable(tt).teachingAssignment(ta).dayOfWeek(1).timeSlot(ts1).build(),
                TimetableEntry.builder().id(101L).timetable(tt).teachingAssignment(ta).dayOfWeek(1).timeSlot(ts2).build(),
                TimetableEntry.builder().id(102L).timetable(tt).teachingAssignment(ta).dayOfWeek(3).timeSlot(ts1).build()
        );

        when(empRepo.findById(10L)).thenReturn(Optional.of(teacher));
        when(semRepo.findById(2L)).thenReturn(Optional.of(sem));
        when(entryRepo.findEntriesBySemesterAndStatus(2L, TimetableStatus.PUBLISHED)).thenReturn(published);

        TeacherWorkloadResponse res = service.getTeacherWorkload(10L, 2L);
        assertEquals(3.0, res.getTotalAssignedPeriods());
        assertEquals("TIMETABLE_PUBLISHED", res.getDataSource());
    }

    @Test
    void dynamicAttendanceUsesTimetableStartAndEndTimes() {
        SemesterRepository semRepo = mock(SemesterRepository.class);
        TimetableEntryRepository entryRepo = mock(TimetableEntryRepository.class);
        TimetableScheduleResolver resolver = new TimetableScheduleResolver(semRepo, entryRepo);
        AttendanceCalculationServiceImpl calcService = new AttendanceCalculationServiceImpl();

        LocalDate monday = LocalDate.of(2026, 9, 7); // Monday (dow=1)
        LocalDate tuesday = LocalDate.of(2026, 9, 8); // Tuesday (dow=2) - free day
        Semester sem = Semester.builder()
                .id(1L).name("HK1").status(AcademicStatus.ACTIVE)
                .startDate(LocalDate.of(2026, 9, 1)).endDate(LocalDate.of(2026, 12, 31))
                .build();

        Employee teacher = Employee.builder().id(10L).fullName("GV B").build();
        TeachingAssignment ta = TeachingAssignment.builder().id(5L).teacher(teacher).build();
        Timetable tt = Timetable.builder().id(6L).semester(sem).status(TimetableStatus.PUBLISHED).build();
        TimeSlot period3 = TimeSlot.builder().id(3L).periodNumber(3).startTime(LocalTime.of(8, 50)).endTime(LocalTime.of(9, 35)).build();
        TimeSlot period4 = TimeSlot.builder().id(4L).periodNumber(4).startTime(LocalTime.of(9, 40)).endTime(LocalTime.of(10, 25)).build();

        when(semRepo.findAll()).thenReturn(List.of(sem));
        when(entryRepo.findEntriesBySemesterAndStatus(1L, TimetableStatus.PUBLISHED)).thenReturn(List.of(
                TimetableEntry.builder().timetable(tt).teachingAssignment(ta).dayOfWeek(1).timeSlot(period3).build(),
                TimetableEntry.builder().timetable(tt).teachingAssignment(ta).dayOfWeek(1).timeSlot(period4).build()
        ));

        TimetableScheduleResolver.ResolvedSchedule mondaySchedule = resolver.resolveSchedule(10L, monday, null);
        assertTrue(mondaySchedule.fromTimetable());
        assertFalse(mondaySchedule.freeTimetableDay());
        assertNotNull(mondaySchedule.effectiveShift());
        assertEquals(LocalTime.of(8, 50), mondaySchedule.effectiveShift().getStartTime());
        assertEquals(LocalTime.of(10, 25), mondaySchedule.effectiveShift().getEndTime());

        // Check-in lúc 08:45 (trước Tiết 3 08:50) -> ĐÚNG GIỜ, không bị tính muộn so với ca 07:00
        Attendance att = Attendance.builder()
                .employee(teacher).workDate(monday)
                .checkIn(LocalDateTime.of(2026, 9, 7, 8, 45))
                .checkOut(LocalDateTime.of(2026, 9, 7, 10, 30))
                .build();
        AttendanceCalculationResult calc = calcService.calculate(att, mondaySchedule.effectiveShift());
        assertEquals(0, calc.getLateMinutes());
        assertEquals(0, calc.getEarlyLeaveMinutes());
        assertEquals(AttendanceStatus.PRESENT, calc.getStatus());

        TimetableScheduleResolver.ResolvedSchedule tuesdaySchedule = resolver.resolveSchedule(10L, tuesday, null);
        assertTrue(tuesdaySchedule.freeTimetableDay());
        assertEquals("Không có tiết TKB", tuesdaySchedule.label());
    }

    @Test
    void leaveConflictListenerDetectsSubstituteCollisionAfterTimetableChange() {
        LeaveRequestRepository leaveRepo = mock(LeaveRequestRepository.class);
        TimetableEntryRepository entryRepo = mock(TimetableEntryRepository.class);
        TimetableLeaveConflictListener listener = new TimetableLeaveConflictListener(leaveRepo, entryRepo);

        Employee reqTeacher = Employee.builder().id(10L).fullName("GV Nghỉ").build();
        Employee subTeacher = Employee.builder().id(20L).fullName("GV Thay").build();

        LocalDate semStart = LocalDate.of(2026, 9, 1);
        LocalDate semEnd = LocalDate.of(2026, 12, 31);
        LeaveRequest lr = LeaveRequest.builder()
                .id(99L).employee(reqTeacher).substituteTeacher(subTeacher)
                .startDate(LocalDate.of(2026, 9, 7)).endDate(LocalDate.of(2026, 9, 7))
                .status(RequestStatus.APPROVED)
                .build();

        TimeSlot ts1 = TimeSlot.builder().id(1L).periodNumber(1).startTime(LocalTime.of(7, 0)).endTime(LocalTime.of(7, 45)).build();
        TeachingAssignment taReq = TeachingAssignment.builder().id(1L).teacher(reqTeacher).build();
        TeachingAssignment taSub = TeachingAssignment.builder().id(2L).teacher(subTeacher).build();
        Timetable tt = Timetable.builder().id(6L).status(TimetableStatus.PUBLISHED).build();

        when(leaveRepo.findActiveOverlappingRange(
                List.of(RequestStatus.PENDING, RequestStatus.APPROVED), semStart, semEnd, null))
                .thenReturn(List.of(lr));
        when(entryRepo.findEntriesBySemesterAndStatus(1L, TimetableStatus.PUBLISHED)).thenReturn(List.of(
                TimetableEntry.builder().timetable(tt).teachingAssignment(taReq).dayOfWeek(1).timeSlot(ts1).build(),
                TimetableEntry.builder().timetable(tt).teachingAssignment(taSub).dayOfWeek(1).timeSlot(ts1).build()
        ));

        TimetableChangedEvent event = new TimetableChangedEvent(
                this, 1L, "HK1", semStart, semEnd, Set.of(1L), Set.of(10L, 20L), "IMPORT");
        listener.onTimetableChanged(event);

        assertEquals(1, event.getConflictingLeaveWarnings().size());
        assertTrue(event.getConflictingLeaveWarnings().get(0).contains("GV Thay"));
    }

    @Test
    void csvImportSkipsHeaderRowProperly() {
        SemesterRepository semRepo = mock(SemesterRepository.class);
        SchoolClassRepository classRepo = mock(SchoolClassRepository.class);
        SubjectRepository subjRepo = mock(SubjectRepository.class);
        EmployeeRepository empRepo = mock(EmployeeRepository.class);
        TimeSlotRepository tsRepo = mock(TimeSlotRepository.class);
        ClassroomRepository roomRepo = mock(ClassroomRepository.class);
        TeachingAssignmentRepository taRepo = mock(TeachingAssignmentRepository.class);
        TeacherSubjectQualificationRepository qualRepo = mock(TeacherSubjectQualificationRepository.class);
        TimetableRepository ttRepo = mock(TimetableRepository.class);
        TimetableEntryRepository entryRepo = mock(TimetableEntryRepository.class);
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);

        TimetableImportServiceImpl importService = new TimetableImportServiceImpl(
                semRepo, classRepo, subjRepo, empRepo, tsRepo, roomRepo, taRepo, qualRepo, ttRepo, entryRepo, publisher);

        AcademicYear ay = AcademicYear.builder().id(1L).name("2025-2026").build();
        Semester sem = Semester.builder().id(1L).name("HK1").academicYear(ay)
                .startDate(LocalDate.of(2025, 9, 1)).endDate(LocalDate.of(2025, 12, 31)).build();
        SchoolClass sc = SchoolClass.builder().id(10L).name("10A1").gradeLevel(10).academicYear(ay).build();
        Subject subj = Subject.builder().id(20L).code("MATH").name("Toán").build();
        Employee teacher = Employee.builder().id(30L).employeeCode("EMP-GV-001").fullName("GV Toán").build();
        TimeSlot slot1 = TimeSlot.builder().id(1L).periodNumber(1).session(TimeSlotSession.MORNING).startTime(LocalTime.of(7, 0)).endTime(LocalTime.of(7, 45)).build();
        TimeSlot slot2 = TimeSlot.builder().id(2L).periodNumber(2).session(TimeSlotSession.MORNING).startTime(LocalTime.of(7, 50)).endTime(LocalTime.of(8, 35)).build();
        TeacherSubjectQualification qual = TeacherSubjectQualification.builder()
                .teacher(teacher).subject(subj).qualificationLevel("Cử nhân SP Toán").status(SubjectStatus.ACTIVE).build();

        when(semRepo.findById(1L)).thenReturn(Optional.of(sem));
        when(classRepo.findAll()).thenReturn(List.of(sc));
        when(subjRepo.findAll()).thenReturn(List.of(subj));
        when(empRepo.findAll()).thenReturn(List.of(teacher));
        when(tsRepo.findAllByOrderBySessionAscPeriodNumberAsc()).thenReturn(List.of(slot1, slot2));
        when(roomRepo.findAll()).thenReturn(List.of());
        when(qualRepo.findAll()).thenReturn(List.of(qual));
        when(taRepo.findBySchoolClassIdAndSubjectId(10L, 20L)).thenReturn(Optional.empty());
        when(taRepo.save(org.mockito.ArgumentMatchers.any())).thenAnswer(inv -> {
            TeachingAssignment ta = inv.getArgument(0);
            ta.setId(99L);
            return ta;
        });
        when(ttRepo.save(org.mockito.ArgumentMatchers.any())).thenAnswer(inv -> {
            Timetable tt = inv.getArgument(0);
            tt.setId(88L);
            return tt;
        });

        String csv = "\uFEFFclassName,dayOfWeek,startPeriod,endPeriod,subjectCode,teacherCode,classroomCode\n10A1,2,1,2,MATH,EMP-GV-001,\n";
        MockMultipartFile file = new MockMultipartFile("file", "tkb.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        TimetableImportResultResponse res = importService.importTimetable(file, 1L, false, true);
        assertTrue(res.isSuccess(), () -> "Expected success but got errors: " + res.getErrors());
        assertEquals(1, res.getTotalRowsRead());
        assertEquals(2, res.getTotalPeriodsImported());
    }

    @Test
    void importRejectsTeacherSubjectMismatchAndInvalidPeriodRangeAndGeneratesGuideSheet() throws Exception {
        SemesterRepository semRepo = mock(SemesterRepository.class);
        SchoolClassRepository classRepo = mock(SchoolClassRepository.class);
        SubjectRepository subjRepo = mock(SubjectRepository.class);
        EmployeeRepository empRepo = mock(EmployeeRepository.class);
        TimeSlotRepository tsRepo = mock(TimeSlotRepository.class);
        ClassroomRepository roomRepo = mock(ClassroomRepository.class);
        TeachingAssignmentRepository taRepo = mock(TeachingAssignmentRepository.class);
        TeacherSubjectQualificationRepository qualRepo = mock(TeacherSubjectQualificationRepository.class);
        TimetableRepository ttRepo = mock(TimetableRepository.class);
        TimetableEntryRepository entryRepo = mock(TimetableEntryRepository.class);
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);

        TimetableImportServiceImpl importService = new TimetableImportServiceImpl(
                semRepo, classRepo, subjRepo, empRepo, tsRepo, roomRepo, taRepo, qualRepo, ttRepo, entryRepo, publisher);

        AcademicYear ay = AcademicYear.builder().id(1L).name("2025-2026").build();
        Semester sem = Semester.builder().id(1L).name("HK1").academicYear(ay)
                .startDate(LocalDate.of(2025, 9, 1)).endDate(LocalDate.of(2025, 12, 31)).build();
        SchoolClass sc = SchoolClass.builder().id(10L).name("10A1").gradeLevel(10).academicYear(ay).build();
        Subject math = Subject.builder().id(20L).code("MATH").name("Toán").build();
        Subject lit = Subject.builder().id(21L).code("LIT").name("Ngữ văn").build();
        Employee mathTeacher = Employee.builder().id(30L).employeeCode("EMP-GV-001").fullName("GV Toán").build();
        TimeSlot slot1 = TimeSlot.builder().id(1L).periodNumber(1).session(TimeSlotSession.MORNING).startTime(LocalTime.of(7, 0)).endTime(LocalTime.of(7, 45)).build();
        TimeSlot slot2 = TimeSlot.builder().id(2L).periodNumber(2).session(TimeSlotSession.MORNING).startTime(LocalTime.of(7, 50)).endTime(LocalTime.of(8, 35)).build();
        TeacherSubjectQualification mathQual = TeacherSubjectQualification.builder()
                .teacher(mathTeacher).subject(math).qualificationLevel("Cử nhân SP Toán").status(SubjectStatus.ACTIVE).build();

        when(semRepo.findById(1L)).thenReturn(Optional.of(sem));
        when(classRepo.findAll()).thenReturn(List.of(sc));
        when(subjRepo.findAll()).thenReturn(List.of(math, lit));
        when(empRepo.findAll()).thenReturn(List.of(mathTeacher));
        when(tsRepo.findAllByOrderBySessionAscPeriodNumberAsc()).thenReturn(List.of(slot1, slot2));
        when(roomRepo.findAll()).thenReturn(List.of());
        when(qualRepo.findAll()).thenReturn(List.of(mathQual));

        // Dòng 2: GV Toán dạy môn Ngữ văn -> sai chuyên môn; Dòng 3: endPeriod < startPeriod
        String badCsv = "className,dayOfWeek,startPeriod,endPeriod,subjectCode,teacherCode,classroomCode\n"
                + "10A1,2,1,2,LIT,EMP-GV-001,\n"
                + "10A1,3,3,1,MATH,EMP-GV-001,\n";
        MockMultipartFile file = new MockMultipartFile("file", "bad.csv", "text/csv", badCsv.getBytes(StandardCharsets.UTF_8));

        TimetableImportResultResponse res = importService.importTimetable(file, 1L, false, false);
        assertFalse(res.isSuccess());
        assertEquals(2, res.getErrors().size());
        assertTrue(res.getErrors().get(0).contains("không có chuyên môn dạy môn"));
        assertTrue(res.getErrors().get(1).contains("không được nhỏ hơn tiết bắt đầu"));

        // Kiểm tra file mẫu Excel (.xlsx) có đủ 2 sheet: ThoiKhoaBieu (7 cột) & HuongDan
        byte[] xlsxBytes = importService.generateTemplate("xlsx");
        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(xlsxBytes))) {
            assertEquals(2, wb.getNumberOfSheets());
            Sheet dataSheet = wb.getSheet("ThoiKhoaBieu");
            Sheet guideSheet = wb.getSheet("HuongDan");
            assertNotNull(dataSheet);
            assertNotNull(guideSheet);
            assertEquals("startPeriod", dataSheet.getRow(0).getCell(2).getStringCellValue());
            assertEquals("endPeriod", dataSheet.getRow(0).getCell(3).getStringCellValue());
            assertTrue(guideSheet.getRow(0).getCell(0).getStringCellValue().contains("HƯỚNG DẪN"));
        }
    }

    @Test
    void onlyPrincipalCanImportTimetable() {
        EmployeeRepository empRepo = mock(EmployeeRepository.class);
        SchedulingSecurity security = new SchedulingSecurity(empRepo);

        Employee principal = Employee.builder().id(1L).position(Position.builder().code(PositionCode.PRINCIPAL).name("Hiệu trưởng").build()).build();
        Employee vicePrincipal = Employee.builder().id(2L).position(Position.builder().code(PositionCode.VICE_PRINCIPAL).name("Phó hiệu trưởng").build()).build();
        Employee hrManager = Employee.builder().id(3L).position(Position.builder().code(PositionCode.HEAD_OF_HR).name("Trưởng phòng NS").build()).build();

        when(empRepo.findByUserId(101L)).thenReturn(Optional.of(principal));
        when(empRepo.findByUserId(102L)).thenReturn(Optional.of(vicePrincipal));
        when(empRepo.findByUserId(103L)).thenReturn(Optional.of(hrManager));

        try {
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                    new CustomPrincipal(101L), null,
                    List.of(new SimpleGrantedAuthority("BOARD_OF_DIRECTORS"))));
            assertTrue(security.isPrincipal());
            assertTrue(security.canImportTimetable());

            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                    new CustomPrincipal(102L), null,
                    List.of(new SimpleGrantedAuthority("BOARD_OF_DIRECTORS"))));
            assertFalse(security.isPrincipal());
            assertFalse(security.canImportTimetable());

            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                    new CustomPrincipal(103L), null,
                    List.of(new SimpleGrantedAuthority("HR_MANAGER"))));
            assertFalse(security.isPrincipal());
            assertFalse(security.canImportTimetable());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void attendanceSummaryExportsValidXlsxWorkbook() throws Exception {
        AttendanceExcelExportService exportService = new AttendanceExcelExportService();
        AttendanceSummaryExportRequest req = AttendanceSummaryExportRequest.builder()
                .fromDate("2026-12-01")
                .toDate("2026-12-10")
                .rows(List.of(
                        AttendanceSummaryExportRequest.SummaryRow.builder()
                                .employeeCode("EMP-GV-001")
                                .employeeName("Nguyễn Văn A")
                                .departmentName("Bộ môn Toán")
                                .positionName("Giáo viên")
                                .workDays(8).onTimeDays(7).lateDays(1).totalLateMinutes(10)
                                .earlyDays(0).totalEarlyMinutes(0).outsideDays(0).incompleteDays(0)
                                .totalWorkedMinutes(3840).overallLabel("Có đi muộn (1 lần)")
                                .build()
                ))
                .build();

        byte[] xlsx = exportService.exportSummaryExcel(req);
        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(xlsx))) {
            Sheet sheet = wb.getSheet("BaoCaoChamCong");
            assertNotNull(sheet);
            assertEquals("BÁO CÁO TỔNG HỢP CHẤM CÔNG NHÂN SỰ", sheet.getRow(0).getCell(0).getStringCellValue());
            assertEquals("EMP-GV-001", sheet.getRow(4).getCell(1).getStringCellValue());
            assertEquals(8.0, sheet.getRow(4).getCell(5).getNumericCellValue());
            assertEquals("SUM(F5:F5)", sheet.getRow(5).getCell(5).getCellFormula());
        }
    }

    @Test
    void timetable9amOverrides7amShiftEvenOutsideSeededSemesterDateRange() {
        SemesterRepository semRepo = mock(SemesterRepository.class);
        TimetableEntryRepository entryRepo = mock(TimetableEntryRepository.class);
        TimetableScheduleResolver resolver = new TimetableScheduleResolver(semRepo, entryRepo);
        AttendanceCalculationServiceImpl calcService = new AttendanceCalculationServiceImpl();

        // Học kỳ ACTIVE nằm ở 2025-2026, còn ngày chấm công thực tế là 2026-12-10 (Thứ 5, dow=4)
        Semester activeSem = Semester.builder()
                .id(1L).name("HK1 (2025-2026)").status(AcademicStatus.ACTIVE)
                .startDate(LocalDate.of(2025, 9, 5)).endDate(LocalDate.of(2026, 1, 15))
                .build();

        Employee teacher = Employee.builder().id(10L).fullName("GV Toán").build();
        TeachingAssignment ta = TeachingAssignment.builder().id(5L).teacher(teacher).build();
        Timetable tt = Timetable.builder().id(6L).semester(activeSem).status(TimetableStatus.PUBLISHED).build();
        TimeSlot p3 = TimeSlot.builder().id(3L).periodNumber(3).startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(9, 45)).build();
        TimeSlot p4 = TimeSlot.builder().id(4L).periodNumber(4).startTime(LocalTime.of(9, 50)).endTime(LocalTime.of(10, 35)).build();

        // Ca cố định 07:00 - 17:00 được gán sẵn bởi DataInitializer
        Shift caHc = Shift.builder().code("CA-HC").name("Ca Hành chính")
                .startTime(LocalTime.of(7, 0)).endTime(LocalTime.of(17, 0))
                .graceMinutes(15).breakMinutes(90).overNight(false).isActive(true).build();
        EmployeeShiftAssignment asg = EmployeeShiftAssignment.builder().employee(teacher).shift(caHc).build();

        when(semRepo.findAll()).thenReturn(List.of(activeSem));
        when(entryRepo.findEntriesBySemesterAndStatus(1L, TimetableStatus.PUBLISHED)).thenReturn(List.of(
                TimetableEntry.builder().timetable(tt).teachingAssignment(ta).dayOfWeek(4).timeSlot(p3).build(),
                TimetableEntry.builder().timetable(tt).teachingAssignment(ta).dayOfWeek(4).timeSlot(p4).build()
        ));

        LocalDate testDate = LocalDate.of(2026, 12, 10); // Thursday (dow=4)
        TimetableScheduleResolver.ResolvedSchedule resolved = resolver.resolveSchedule(10L, testDate, asg);

        assertTrue(resolved.fromTimetable());
        assertFalse(resolved.freeTimetableDay());
        assertNotNull(resolved.effectiveShift());
        assertEquals(LocalTime.of(9, 0), resolved.effectiveShift().getStartTime());
        assertEquals(LocalTime.of(10, 35), resolved.effectiveShift().getEndTime());

        // Quét vào lúc 08:55, ra lúc 10:40 -> ĐÚNG GIỜ theo TKB 09:00 (không bị tính muộn 115 phút theo ca 07:00)
        AttendanceRecord rec = AttendanceRecord.builder()
                .employee(teacher).workDate(testDate)
                .firstCheckIn(LocalDateTime.of(2026, 12, 10, 8, 55))
                .lastCheckOut(LocalDateTime.of(2026, 12, 10, 10, 40))
                .sessions(List.of(AttendanceSession.builder()
                        .checkIn(LocalDateTime.of(2026, 12, 10, 8, 55))
                        .checkOut(LocalDateTime.of(2026, 12, 10, 10, 40))
                        .workedMinutes(105).build()))
                .build();
        AttendanceCalculationResult calc = calcService.calculateFromRecord(rec, resolved.effectiveShift());
        assertEquals(AttendanceStatus.PRESENT, calc.getStatus());
        assertEquals(0, calc.getLateMinutes());
        assertEquals(0, calc.getEarlyLeaveMinutes());
    }

    @Test
    void checkInOutOutsideShiftIsClassifiedAsOutsideShiftWithZeroLatePenalty() {
        AttendanceCalculationServiceImpl calcService = new AttendanceCalculationServiceImpl();
        Shift shift = Shift.builder().code("CA-HC").name("Ca Hành chính")
                .startTime(LocalTime.of(7, 0)).endTime(LocalTime.of(17, 0))
                .graceMinutes(15).breakMinutes(90).overNight(false).isActive(true).build();
        Employee emp = Employee.builder().id(10L).fullName("GV A").build();
        LocalDate d = LocalDate.of(2026, 12, 10);

        // Case 1: Quét tối ngoài giờ hành chính (19:30 -> 20:00)
        AttendanceRecord eveningRec = AttendanceRecord.builder()
                .employee(emp).workDate(d)
                .firstCheckIn(LocalDateTime.of(2026, 12, 10, 19, 30))
                .lastCheckOut(LocalDateTime.of(2026, 12, 10, 20, 0))
                .sessions(List.of(AttendanceSession.builder()
                        .checkIn(LocalDateTime.of(2026, 12, 10, 19, 30))
                        .checkOut(LocalDateTime.of(2026, 12, 10, 20, 0))
                        .workedMinutes(30).build()))
                .build();
        AttendanceCalculationResult eveningCalc = calcService.calculateFromRecord(eveningRec, shift);
        assertEquals(AttendanceStatus.OUTSIDE_SHIFT, eveningCalc.getStatus());
        assertEquals(0, eveningCalc.getLateMinutes());
        assertEquals(0, eveningCalc.getEarlyLeaveMinutes());
        assertEquals(30, eveningCalc.getWorkedMinutes());

        // Case 2: Quét sáng sớm trước giờ làm (05:30 -> 06:15)
        AttendanceRecord earlyRec = AttendanceRecord.builder()
                .employee(emp).workDate(d)
                .firstCheckIn(LocalDateTime.of(2026, 12, 10, 5, 30))
                .lastCheckOut(LocalDateTime.of(2026, 12, 10, 6, 15))
                .sessions(List.of(AttendanceSession.builder()
                        .checkIn(LocalDateTime.of(2026, 12, 10, 5, 30))
                        .checkOut(LocalDateTime.of(2026, 12, 10, 6, 15))
                        .workedMinutes(45).build()))
                .build();
        AttendanceCalculationResult earlyCalc = calcService.calculateFromRecord(earlyRec, shift);
        assertEquals(AttendanceStatus.OUTSIDE_SHIFT, earlyCalc.getStatus());
        assertEquals(0, earlyCalc.getLateMinutes());
        assertEquals(0, earlyCalc.getEarlyLeaveMinutes());
        assertEquals(45, earlyCalc.getWorkedMinutes());
    }

    @Test
    void sessionSlotResolverIdentifiesExactTimetablePeriodOrOutsideShift() {
        SemesterRepository semRepo = mock(SemesterRepository.class);
        TimetableEntryRepository entryRepo = mock(TimetableEntryRepository.class);
        TimetableScheduleResolver resolver = new TimetableScheduleResolver(semRepo, entryRepo);

        Semester sem = Semester.builder()
                .id(1L).name("HK1").status(AcademicStatus.ACTIVE)
                .startDate(LocalDate.of(2025, 9, 5)).endDate(LocalDate.of(2026, 1, 15)).build();
        Employee teacher = Employee.builder().id(10L).fullName("GV Toán").build();
        SchoolClass sc = SchoolClass.builder().id(1L).name("10A1").build();
        TeachingAssignment ta = TeachingAssignment.builder().id(5L).teacher(teacher).schoolClass(sc).subjectName("Toán").build();
        Timetable tt = Timetable.builder().id(6L).semester(sem).status(TimetableStatus.PUBLISHED).build();
        TimeSlot p3 = TimeSlot.builder().id(3L).periodNumber(3).startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(9, 45)).build();
        TimeSlot p4 = TimeSlot.builder().id(4L).periodNumber(4).startTime(LocalTime.of(9, 50)).endTime(LocalTime.of(10, 35)).build();

        when(semRepo.findAll()).thenReturn(List.of(sem));
        when(entryRepo.findEntriesBySemesterAndStatus(1L, TimetableStatus.PUBLISHED)).thenReturn(List.of(
                TimetableEntry.builder().timetable(tt).teachingAssignment(ta).dayOfWeek(4).timeSlot(p3).build(),
                TimetableEntry.builder().timetable(tt).teachingAssignment(ta).dayOfWeek(4).timeSlot(p4).build()
        ));

        LocalDate thu = LocalDate.of(2026, 12, 10); // Thursday (dow=4)
        TimetableScheduleResolver.SessionSlotInfo inSlot = resolver.resolveSessionSlot(
                10L, thu, LocalDateTime.of(2026, 12, 10, 8, 55), LocalDateTime.of(2026, 12, 10, 10, 40), null);
        assertFalse(inSlot.outsideShift());
        assertEquals("TIMETABLE", inSlot.source());
        assertTrue(inSlot.label().contains("Tiết 3–4"));
        assertTrue(inSlot.label().contains("10A1 - Toán"));

        TimetableScheduleResolver.SessionSlotInfo outSlot = resolver.resolveSessionSlot(
                10L, thu, LocalDateTime.of(2026, 12, 10, 19, 30), LocalDateTime.of(2026, 12, 10, 20, 0), null);
        assertTrue(outSlot.outsideShift());
        assertTrue(outSlot.label().contains("Ngoài khung giờ"));
    }

    @Test
    void manualSlotAvailabilityDetectsBusyTeachersAndClassroomsAndCapacity() {
        TimetableEntryRepository entryRepo = mock(TimetableEntryRepository.class);
        TimetableRepository ttRepo = mock(TimetableRepository.class);
        TeachingAssignmentRepository taRepo = mock(TeachingAssignmentRepository.class);
        TimeSlotRepository tsRepo = mock(TimeSlotRepository.class);
        ClassroomRepository roomRepo = mock(ClassroomRepository.class);
        SubjectRepository subjRepo = mock(SubjectRepository.class);
        EmployeeRepository empRepo = mock(EmployeeRepository.class);
        ClassSubjectRepository csRepo = mock(ClassSubjectRepository.class);
        TeacherSubjectQualificationRepository qualRepo = mock(TeacherSubjectQualificationRepository.class);
        TimetableStateMachine sm = mock(TimetableStateMachine.class);

        TimetableEntryServiceImpl entryService = new TimetableEntryServiceImpl(
                entryRepo, ttRepo, taRepo, tsRepo, roomRepo, subjRepo, empRepo, csRepo, qualRepo, sm);

        Semester sem = Semester.builder().id(1L).name("HK1").build();
        SchoolClass class10A1 = SchoolClass.builder().id(10L).name("10A1").capacity(45).build();
        SchoolClass class10A2 = SchoolClass.builder().id(11L).name("10A2").capacity(45).build();
        Timetable tt10A1 = Timetable.builder().id(100L).schoolClass(class10A1).semester(sem).status(TimetableStatus.DRAFT).build();
        Timetable tt10A2 = Timetable.builder().id(101L).schoolClass(class10A2).semester(sem).status(TimetableStatus.PUBLISHED).build();
        TimeSlot slot1 = TimeSlot.builder().id(1L).periodNumber(1).startTime(LocalTime.of(7, 0)).endTime(LocalTime.of(7, 45)).build();

        Employee busyTeacher = Employee.builder().id(1L).employeeCode("GV01").fullName("GV Bận").status(EmployeeStatus.WORKING).build();
        Employee freeTeacher = Employee.builder().id(2L).employeeCode("GV02").fullName("GV Rảnh").status(EmployeeStatus.WORKING).build();
        Subject math = Subject.builder().id(5L).code("MATH").name("Toán").build();
        Classroom busyRoom = Classroom.builder().id(20L).code("P101").name("Phòng 101").capacity(45).status(ClassroomStatus.AVAILABLE).build();
        Classroom smallRoom = Classroom.builder().id(21L).code("P102").name("Phòng nhỏ").capacity(30).status(ClassroomStatus.AVAILABLE).build();
        Classroom freeRoom = Classroom.builder().id(22L).code("P103").name("Phòng 103").capacity(50).status(ClassroomStatus.AVAILABLE).build();

        TeachingAssignment ta10A2 = TeachingAssignment.builder().id(50L).schoolClass(class10A2).subject(math).subjectName("Toán").teacher(busyTeacher).status(TeachingAssignmentStatus.ACTIVE).build();
        TimetableEntry entry10A2 = TimetableEntry.builder().id(500L).timetable(tt10A2).teachingAssignment(ta10A2).dayOfWeek(1).timeSlot(slot1).classroom(busyRoom).build();

        when(ttRepo.findById(100L)).thenReturn(Optional.of(tt10A1));
        when(tsRepo.findById(1L)).thenReturn(Optional.of(slot1));
        when(entryRepo.findByTimetableId(100L)).thenReturn(List.of());
        when(entryRepo.findEntriesBySemesterAndStatus(1L, null)).thenReturn(List.of(entry10A2));
        when(taRepo.findBySchoolClassId(10L)).thenReturn(List.of());
        when(empRepo.findAll()).thenReturn(List.of(busyTeacher, freeTeacher));
        when(roomRepo.findAll()).thenReturn(List.of(busyRoom, smallRoom, freeRoom));
        when(subjRepo.findAll()).thenReturn(List.of(math));

        SlotAvailabilityResponse avail = entryService.checkSlotAvailability(100L, 1, 1L, null);
        assertFalse(avail.isClassSlotOccupied());
        assertEquals(2, avail.getTeachers().size());
        // GV Rảnh được xếp lên đầu
        assertEquals(2L, avail.getTeachers().get(0).getTeacherId());
        assertTrue(avail.getTeachers().get(0).isAvailable());
        assertEquals(1L, avail.getTeachers().get(1).getTeacherId());
        assertFalse(avail.getTeachers().get(1).isAvailable());
        assertTrue(avail.getTeachers().get(1).getConflictReason().contains("10A2"));

        // Phòng trống & đủ sức chứa (P103) xếp đầu, P101 báo trùng 10A2, P102 báo thiếu chỗ
        assertEquals("P103", avail.getClassrooms().get(0).getCode());
        assertTrue(avail.getClassrooms().get(0).isAvailable());
        assertTrue(avail.getClassrooms().stream().anyMatch(c -> c.getCode().equals("P101") && !c.isAvailable() && c.getConflictReason().contains("10A2")));
        assertTrue(avail.getClassrooms().stream().anyMatch(c -> c.getCode().equals("P102") && !c.isAvailable() && !c.isEnoughCapacity()));
    }

    @Test
    void monthlyTimetableRespectsSemesterBoundariesAndOverlaysApprovedSubstitute() {
        SemesterRepository semRepo = mock(SemesterRepository.class);
        SchoolClassRepository classRepo = mock(SchoolClassRepository.class);
        EmployeeRepository empRepo = mock(EmployeeRepository.class);
        TimetableRepository ttRepo = mock(TimetableRepository.class);
        TimetableEntryRepository entryRepo = mock(TimetableEntryRepository.class);
        LeaveRequestRepository leaveRepo = mock(LeaveRequestRepository.class);
        LeaveSubstituteAssignmentRepository subRepo = mock(LeaveSubstituteAssignmentRepository.class);
        SchedulingSecurity sec = mock(SchedulingSecurity.class);

        MonthlyTimetableService monthlyService = new MonthlyTimetableService(
                semRepo, classRepo, empRepo, ttRepo, entryRepo, leaveRepo, subRepo, sec);

        // Tháng 9/2026: 01/09 là Thứ 3, 07/09 là Thứ 2, 14/09 là Thứ 2, 21/09 là Thứ 2, 28/09 là Thứ 2
        // Học kỳ bắt đầu từ 05/09/2026 -> ngày 01..04/09 nằm ngoài học kỳ
        Semester sem = Semester.builder()
                .id(1L).name("HK1 (2026-2027)")
                .startDate(LocalDate.of(2026, 9, 5))
                .endDate(LocalDate.of(2026, 12, 31))
                .build();
        SchoolClass sc = SchoolClass.builder().id(10L).name("10A1").build();
        Employee mainTeacher = Employee.builder().id(1L).employeeCode("GV01").fullName("Nguyễn Văn Chính").build();
        Employee subTeacher = Employee.builder().id(2L).employeeCode("GV02").fullName("Trần Thị Thay").build();
        Subject math = Subject.builder().id(5L).code("MATH").name("Toán").build();
        TimeSlot slot1 = TimeSlot.builder().id(1L).periodNumber(1).session(TimeSlotSession.MORNING)
                .startTime(LocalTime.of(7, 0)).endTime(LocalTime.of(7, 45)).build();
        Classroom room = Classroom.builder().id(20L).code("P101").name("Phòng 101").build();
        TeachingAssignment ta = TeachingAssignment.builder()
                .id(50L).schoolClass(sc).subject(math).subjectName("Toán").teacher(mainTeacher).build();
        Timetable tt = Timetable.builder().id(100L).schoolClass(sc).semester(sem).version(1).status(TimetableStatus.PUBLISHED).build();
        TimetableEntry mondaySlot1 = TimetableEntry.builder()
                .id(500L).timetable(tt).teachingAssignment(ta).dayOfWeek(1).timeSlot(slot1).classroom(room).build();

        // Đơn nghỉ phép + dạy thay cụ thể vào ngày Thứ 2 (14/09/2026) tiết 1
        LeaveRequest approvedLeave = LeaveRequest.builder()
                .id(80L).employee(mainTeacher)
                .startDate(LocalDate.of(2026, 9, 14))
                .endDate(LocalDate.of(2026, 9, 14))
                .status(RequestStatus.APPROVED)
                .build();
        LeaveSubstituteAssignment periodSub = LeaveSubstituteAssignment.builder()
                .id(90L).leaveRequest(approvedLeave)
                .teachingDate(LocalDate.of(2026, 9, 14))
                .dayOfWeek(1).timeSlotId(1L).periodNumber(1)
                .teachingAssignmentId(50L).substituteTeacher(subTeacher)
                .build();

        when(sec.canViewAllTeacherSchedules()).thenReturn(true);
        when(semRepo.findAll()).thenReturn(List.of(sem));
        when(ttRepo.findBySemesterIdAndStatus(1L, TimetableStatus.PUBLISHED)).thenReturn(List.of(tt));
        when(entryRepo.findEntriesBySemesterAndStatus(1L, TimetableStatus.PUBLISHED)).thenReturn(List.of(mondaySlot1));
        when(leaveRepo.findActiveOverlappingRange(List.of(RequestStatus.APPROVED),
                LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), null)).thenReturn(List.of(approvedLeave));
        when(subRepo.findActiveInDateRange(List.of(RequestStatus.APPROVED),
                LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), null)).thenReturn(List.of(periodSub));

        MonthlyTimetableResponse res = monthlyService.getMonthlyTimetable(2026, 9, null, null, null, null, null, null);

        assertEquals(30, res.getDays().size());
        assertEquals("TEACHER", res.getMode());
        // 01/09 nằm ngoài học kỳ
        assertFalse(res.getDays().get(0).isInSemester());
        assertTrue(res.getDays().get(0).getEntries().isEmpty());
        // 07/09 (Thứ 2 bình thường) có 1 tiết của GV chính
        var day07 = res.getDays().get(6);
        assertTrue(day07.isInSemester());
        assertEquals(1, day07.getEntries().size());
        assertFalse(day07.getEntries().get(0).isOnLeave());
        // 14/09 (Thứ 2 nghỉ phép có dạy thay): có 1 tiết của GV chính (onLeave=true) và 1 tiết dạy thay của GV thay (substituteDuty=true)
        var day14 = res.getDays().get(13);
        assertEquals(2, day14.getEntries().size());
        assertTrue(day14.getEntries().stream().anyMatch(e -> e.getTeacherId().equals(1L) && e.isOnLeave()
                && "Trần Thị Thay".equals(e.getSubstituteTeacherName())));
        assertTrue(day14.getEntries().stream().anyMatch(e -> e.getTeacherId().equals(2L) && e.isSubstituteDuty()));
    }

    @Test
    void monthlyTimetableClassModeMasksOtherTeachersForIndividualScope() {
        SemesterRepository semRepo = mock(SemesterRepository.class);
        SchoolClassRepository classRepo = mock(SchoolClassRepository.class);
        EmployeeRepository empRepo = mock(EmployeeRepository.class);
        TimetableRepository ttRepo = mock(TimetableRepository.class);
        TimetableEntryRepository entryRepo = mock(TimetableEntryRepository.class);
        LeaveRequestRepository leaveRepo = mock(LeaveRequestRepository.class);
        LeaveSubstituteAssignmentRepository subRepo = mock(LeaveSubstituteAssignmentRepository.class);
        SchedulingSecurity sec = mock(SchedulingSecurity.class);

        MonthlyTimetableService monthlyService = new MonthlyTimetableService(
                semRepo, classRepo, empRepo, ttRepo, entryRepo, leaveRepo, subRepo, sec);

        Semester sem = Semester.builder()
                .id(1L).name("HK1")
                .startDate(LocalDate.of(2026, 9, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .build();
        SchoolClass sc = SchoolClass.builder().id(10L).name("10A1").build();
        Employee me = Employee.builder().id(1L).employeeCode("GV01").fullName("GV Của Tôi").build();
        Employee other = Employee.builder().id(2L).employeeCode("GV02").fullName("GV Khác Tên Thật").build();
        Subject subj = Subject.builder().id(5L).code("LIT").name("Ngữ văn").build();
        TimeSlot slot1 = TimeSlot.builder().id(1L).periodNumber(1).session(TimeSlotSession.MORNING)
                .startTime(LocalTime.of(7, 0)).endTime(LocalTime.of(7, 45)).build();
        TeachingAssignment taOther = TeachingAssignment.builder()
                .id(51L).schoolClass(sc).subject(subj).subjectName("Ngữ văn").teacher(other).build();
        Timetable tt = Timetable.builder().id(100L).schoolClass(sc).semester(sem).version(1).status(TimetableStatus.PUBLISHED).build();
        TimetableEntry tueSlot1 = TimetableEntry.builder()
                .id(501L).timetable(tt).teachingAssignment(taOther).dayOfWeek(2).timeSlot(slot1).build();

        when(sec.canViewAllTeacherSchedules()).thenReturn(false);
        when(sec.isHeadOfDepartment()).thenReturn(false);
        when(sec.getCurrentEmployee()).thenReturn(Optional.of(me));
        when(ttRepo.findById(100L)).thenReturn(Optional.of(tt));
        when(semRepo.findById(1L)).thenReturn(Optional.of(sem));
        when(entryRepo.findByTimetableId(100L)).thenReturn(List.of(tueSlot1));
        when(leaveRepo.findActiveOverlappingRange(List.of(RequestStatus.APPROVED),
                LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), null)).thenReturn(List.of());
        when(subRepo.findActiveInDateRange(List.of(RequestStatus.APPROVED),
                LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), null)).thenReturn(List.of());

        MonthlyTimetableResponse res = monthlyService.getMonthlyTimetable(2026, 9, 1L, 100L, 10L, null, null, null);

        assertEquals("CLASS", res.getMode());
        assertEquals("INDIVIDUAL", res.getViewScope());
        // 01/09/2026 là Thứ 3 (dayOfWeek = 2)
        var day01 = res.getDays().get(0);
        assertEquals(1, day01.getEntries().size());
        assertEquals("Giáo viên khác", day01.getEntries().get(0).getTeacherName());
    }
}
