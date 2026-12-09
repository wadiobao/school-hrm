package com.kltn.school_hrm.module.scheduling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mock.web.MockMultipartFile;

import com.kltn.school_hrm.module.academic.entity.AcademicYear;
import com.kltn.school_hrm.module.academic.entity.SchoolClass;
import com.kltn.school_hrm.module.academic.entity.Semester;
import com.kltn.school_hrm.module.academic.entity.Subject;
import com.kltn.school_hrm.module.academic.repository.AcademicYearRepository;
import com.kltn.school_hrm.module.academic.repository.ClassSubjectRepository;
import com.kltn.school_hrm.module.academic.repository.ClassroomRepository;
import com.kltn.school_hrm.module.academic.repository.SchoolClassRepository;
import com.kltn.school_hrm.module.academic.repository.SemesterRepository;
import com.kltn.school_hrm.module.academic.repository.SubjectRepository;
import com.kltn.school_hrm.module.attendance.dto.response.AttendanceCalculationResult;
import com.kltn.school_hrm.module.attendance.entity.Attendance;
import com.kltn.school_hrm.module.attendance.service.implement.AttendanceCalculationServiceImpl;
import com.kltn.school_hrm.module.attendance.service.implement.TimetableScheduleResolver;
import com.kltn.school_hrm.module.employee.entity.Employee;
import com.kltn.school_hrm.module.employee.repository.EmployeeRepository;
import com.kltn.school_hrm.module.leave.entity.LeaveRequest;
import com.kltn.school_hrm.module.leave.repository.LeaveRequestRepository;
import com.kltn.school_hrm.module.leave.service.implement.TimetableLeaveConflictListener;
import com.kltn.school_hrm.module.scheduling.dto.response.TimetableImportResultResponse;
import com.kltn.school_hrm.module.scheduling.entity.TimeSlot;
import com.kltn.school_hrm.module.scheduling.entity.Timetable;
import com.kltn.school_hrm.module.scheduling.entity.TimetableEntry;
import com.kltn.school_hrm.module.scheduling.event.TimetableChangedEvent;
import com.kltn.school_hrm.module.scheduling.repository.TimeSlotRepository;
import com.kltn.school_hrm.module.scheduling.repository.TimetableEntryRepository;
import com.kltn.school_hrm.module.scheduling.repository.TimetableRepository;
import com.kltn.school_hrm.module.scheduling.service.implement.TimetableImportServiceImpl;
import com.kltn.school_hrm.module.teaching.dto.response.TeacherWorkloadResponse;
import com.kltn.school_hrm.module.teaching.entity.TeachingAssignment;
import com.kltn.school_hrm.module.teaching.repository.TeachingAssignmentRepository;
import com.kltn.school_hrm.module.teaching.repository.TeachingNormRepository;
import com.kltn.school_hrm.module.teaching.service.implement.TeacherWorkloadServiceImpl;
import com.kltn.school_hrm.shared.enums.Enums.AcademicStatus;
import com.kltn.school_hrm.shared.enums.Enums.AttendanceStatus;
import com.kltn.school_hrm.shared.enums.Enums.RequestStatus;
import com.kltn.school_hrm.shared.enums.Enums.TimetableStatus;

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
        TimetableRepository ttRepo = mock(TimetableRepository.class);
        TimetableEntryRepository entryRepo = mock(TimetableEntryRepository.class);
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);

        TimetableImportServiceImpl importService = new TimetableImportServiceImpl(
                semRepo, classRepo, subjRepo, empRepo, tsRepo, roomRepo, taRepo, ttRepo, entryRepo, publisher);

        AcademicYear ay = AcademicYear.builder().id(1L).name("2025-2026").build();
        Semester sem = Semester.builder().id(1L).name("HK1").academicYear(ay)
                .startDate(LocalDate.of(2025, 9, 1)).endDate(LocalDate.of(2025, 12, 31)).build();
        SchoolClass sc = SchoolClass.builder().id(10L).name("10A1").gradeLevel(10).academicYear(ay).build();
        Subject subj = Subject.builder().id(20L).code("MATH").name("Toán").build();
        Employee teacher = Employee.builder().id(30L).employeeCode("EMP-GV-001").fullName("GV Toán").build();
        TimeSlot slot = TimeSlot.builder().id(1L).periodNumber(1).startTime(LocalTime.of(7, 0)).endTime(LocalTime.of(7, 45)).build();

        when(semRepo.findById(1L)).thenReturn(Optional.of(sem));
        when(classRepo.findAll()).thenReturn(List.of(sc));
        when(subjRepo.findAll()).thenReturn(List.of(subj));
        when(empRepo.findAll()).thenReturn(List.of(teacher));
        when(tsRepo.findAllByOrderBySessionAscPeriodNumberAsc()).thenReturn(List.of(slot));
        when(roomRepo.findAll()).thenReturn(List.of());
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

        String csv = "\uFEFFclassName,dayOfWeek,periodNumber,subjectCode,teacherCode,classroomCode\n10A1,2,1,MATH,EMP-GV-001,\n";
        MockMultipartFile file = new MockMultipartFile("file", "tkb.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        TimetableImportResultResponse res = importService.importTimetable(file, 1L, false, true);
        assertTrue(res.isSuccess(), () -> "Expected success but got errors: " + res.getErrors());
        assertEquals(1, res.getTotalRowsRead());
        assertEquals(1, res.getTotalPeriodsImported());
    }
}
