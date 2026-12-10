package com.kltn.school_hrm.module.scheduling.service.implement;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.kltn.school_hrm.module.academic.entity.Classroom;
import com.kltn.school_hrm.module.academic.entity.SchoolClass;
import com.kltn.school_hrm.module.academic.entity.Semester;
import com.kltn.school_hrm.module.academic.entity.Subject;
import com.kltn.school_hrm.module.academic.repository.ClassroomRepository;
import com.kltn.school_hrm.module.academic.repository.SchoolClassRepository;
import com.kltn.school_hrm.module.academic.repository.SemesterRepository;
import com.kltn.school_hrm.module.academic.repository.SubjectRepository;
import com.kltn.school_hrm.module.employee.entity.Employee;
import com.kltn.school_hrm.module.employee.repository.EmployeeRepository;
import com.kltn.school_hrm.module.scheduling.dto.response.TimetableImportResultResponse;
import com.kltn.school_hrm.module.scheduling.entity.TimeSlot;
import com.kltn.school_hrm.module.scheduling.entity.Timetable;
import com.kltn.school_hrm.module.scheduling.entity.TimetableEntry;
import com.kltn.school_hrm.module.scheduling.event.TimetableChangedEvent;
import com.kltn.school_hrm.module.scheduling.repository.TimeSlotRepository;
import com.kltn.school_hrm.module.scheduling.repository.TimetableEntryRepository;
import com.kltn.school_hrm.module.scheduling.repository.TimetableRepository;
import com.kltn.school_hrm.module.scheduling.service.TimetableImportService;
import com.kltn.school_hrm.module.teaching.entity.TeacherSubjectQualification;
import com.kltn.school_hrm.module.teaching.entity.TeachingAssignment;
import com.kltn.school_hrm.module.teaching.repository.TeacherSubjectQualificationRepository;
import com.kltn.school_hrm.module.teaching.repository.TeachingAssignmentRepository;
import com.kltn.school_hrm.shared.enums.Enums.Curriculum;
import com.kltn.school_hrm.shared.enums.Enums.SubjectStatus;
import com.kltn.school_hrm.shared.enums.Enums.TeachingAssignmentStatus;
import com.kltn.school_hrm.shared.enums.Enums.TimeSlotSession;
import com.kltn.school_hrm.shared.enums.Enums.TimetableStatus;
import com.kltn.school_hrm.shared.exception.custom.BusinessException;
import com.kltn.school_hrm.shared.exception.custom.ResourceNotFoundException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class TimetableImportServiceImpl implements TimetableImportService {

    private static final String[] TEMPLATE_HEADERS = {
            "className", "dayOfWeek", "startPeriod", "endPeriod", "subjectCode", "teacherCode", "classroomCode"
    };

    private final SemesterRepository semesterRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final SubjectRepository subjectRepository;
    private final EmployeeRepository employeeRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final ClassroomRepository classroomRepository;
    private final TeachingAssignmentRepository teachingAssignmentRepository;
    private final TeacherSubjectQualificationRepository teacherSubjectQualificationRepository;
    private final TimetableRepository timetableRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final ApplicationEventPublisher eventPublisher;

    private record ParsedRow(
            int rowNumber,
            String className,
            String dayRaw,
            String startPeriodRaw,
            String endPeriodRaw,
            String subjectRaw,
            String teacherCode,
            String classroomRaw) {
    }

    private record ValidatedSlot(
            int rowNumber,
            SchoolClass schoolClass,
            int dayOfWeek,
            TimeSlot timeSlot,
            Subject subject,
            Employee teacher,
            Classroom classroom) {
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TimetableImportResultResponse importTimetable(
            MultipartFile file,
            Long semesterId,
            boolean overwrite,
            boolean autoPublish) {

        long startMs = System.currentTimeMillis();
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Vui lòng chọn file Excel (.xlsx, .xls) hoặc CSV (.csv) để import.");
        }

        Semester semester = semesterRepository.findById(semesterId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy học kỳ với id: " + semesterId));

        String originalName = file.getOriginalFilename() != null
                ? file.getOriginalFilename().toLowerCase(Locale.ROOT)
                : "";

        List<ParsedRow> rawRows;
        try {
            if (originalName.endsWith(".csv")) {
                rawRows = parseCsv(file);
            } else if (originalName.endsWith(".xlsx") || originalName.endsWith(".xls")) {
                rawRows = parseExcel(file);
            } else {
                throw new BusinessException("Định dạng file không được hỗ trợ. Chỉ chấp nhận .xlsx, .xls hoặc .csv");
            }
        } catch (IOException e) {
            throw new BusinessException("Không thể đọc nội dung file import: " + e.getMessage());
        }

        if (rawRows.isEmpty()) {
            throw new BusinessException("File import không có dòng dữ liệu nào.");
        }

        // Nạp danh mục tham chiếu từ DB để kiểm tra nhanh
        Map<String, SchoolClass> classMap = new HashMap<>();
        for (SchoolClass sc : schoolClassRepository.findByAcademicYearId(semester.getAcademicYear().getId())) {
            classMap.put(normalizeKey(sc.getName()), sc);
        }
        if (classMap.isEmpty()) {
            for (SchoolClass sc : schoolClassRepository.findAll()) {
                classMap.put(normalizeKey(sc.getName()), sc);
            }
        }

        Map<String, Subject> subjectByCode = new HashMap<>();
        Map<String, Subject> subjectByName = new HashMap<>();
        for (Subject s : subjectRepository.findAll()) {
            subjectByCode.put(normalizeKey(s.getCode()), s);
            subjectByName.put(normalizeKey(s.getName()), s);
        }

        Map<String, Employee> teacherByCode = new HashMap<>();
        for (Employee emp : employeeRepository.findAll()) {
            if (emp.getEmployeeCode() != null) {
                teacherByCode.put(normalizeKey(emp.getEmployeeCode()), emp);
            }
        }

        Map<Integer, TimeSlot> slotByPeriod = new HashMap<>();
        for (TimeSlot ts : timeSlotRepository.findAllByOrderBySessionAscPeriodNumberAsc()) {
            slotByPeriod.putIfAbsent(ts.getPeriodNumber(), ts);
        }

        Map<String, Classroom> classroomMap = new HashMap<>();
        for (Classroom cr : classroomRepository.findAll()) {
            if (cr.getCode() != null) {
                classroomMap.put(normalizeKey(cr.getCode()), cr);
            }
            if (cr.getName() != null) {
                classroomMap.put(normalizeKey(cr.getName()), cr);
            }
        }

        Map<Long, Set<Long>> qualifiedSubjectIdsByTeacher = new HashMap<>();
        Map<Long, List<String>> qualifiedSubjectLabelsByTeacher = new HashMap<>();
        for (TeacherSubjectQualification q : teacherSubjectQualificationRepository.findAll()) {
            if (q.getStatus() == SubjectStatus.ACTIVE && q.getTeacher() != null && q.getSubject() != null) {
                qualifiedSubjectIdsByTeacher
                        .computeIfAbsent(q.getTeacher().getId(), k -> new HashSet<>())
                        .add(q.getSubject().getId());
                qualifiedSubjectLabelsByTeacher
                        .computeIfAbsent(q.getTeacher().getId(), k -> new ArrayList<>())
                        .add(q.getSubject().getName() + " (" + q.getSubject().getCode() + ")");
            }
        }

        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        List<ValidatedSlot> validatedSlots = new ArrayList<>();

        // Kiểm tra trùng trong file: (classId, day, period), (teacherId, day, period) và (classroomId, day, period)
        Set<String> classSlotKeys = new HashSet<>();
        Set<String> teacherSlotKeys = new HashSet<>();
        Set<String> classroomSlotKeys = new HashSet<>();
        // Mỗi (class, subject) phải nhất quán 1 giáo viên chính trong file
        Map<String, Employee> classSubjectTeacherMap = new HashMap<>();

        for (ParsedRow row : rawRows) {
            SchoolClass sc = classMap.get(normalizeKey(row.className()));
            if (sc == null) {
                errors.add("Dòng " + row.rowNumber() + ": Không tìm thấy lớp học '" + row.className() + "' trong năm học.");
                continue;
            }

            Integer dayOfWeek = parseDayOfWeek(row.dayRaw());
            if (dayOfWeek == null) {
                errors.add("Dòng " + row.rowNumber() + ": Thứ không hợp lệ '" + row.dayRaw() + "' (hợp lệ: 2..7 hoặc Thứ 2..Thứ 7).");
                continue;
            }

            Integer startPeriod = parsePeriodNumber(row.startPeriodRaw());
            if (startPeriod == null) {
                errors.add("Dòng " + row.rowNumber() + ": Tiết bắt đầu (startPeriod) không hợp lệ '" + row.startPeriodRaw() + "'.");
                continue;
            }
            Integer endPeriod = parsePeriodNumber(row.endPeriodRaw());
            if (endPeriod == null) {
                errors.add("Dòng " + row.rowNumber() + ": Tiết kết thúc (endPeriod) không hợp lệ '" + row.endPeriodRaw() + "'.");
                continue;
            }
            if (endPeriod < startPeriod) {
                errors.add("Dòng " + row.rowNumber() + ": Tiết kết thúc (endPeriod=" + endPeriod
                        + ") không được nhỏ hơn tiết bắt đầu (startPeriod=" + startPeriod + ").");
                continue;
            }

            List<TimeSlot> resolvedSlots = new ArrayList<>();
            boolean missingSlot = false;
            for (int p = startPeriod; p <= endPeriod; p++) {
                TimeSlot ts = slotByPeriod.get(p);
                if (ts == null) {
                    errors.add("Dòng " + row.rowNumber() + ": Không tìm thấy tiết học số '" + p + "' trong danh mục TimeSlot.");
                    missingSlot = true;
                } else {
                    resolvedSlots.add(ts);
                }
            }
            if (missingSlot) {
                continue;
            }

            Subject subject = subjectByCode.get(normalizeKey(row.subjectRaw()));
            if (subject == null) {
                subject = subjectByName.get(normalizeKey(row.subjectRaw()));
            }
            if (subject == null) {
                errors.add("Dòng " + row.rowNumber() + ": Không tìm thấy môn học '" + row.subjectRaw() + "'.");
                continue;
            }

            Employee teacher = teacherByCode.get(normalizeKey(row.teacherCode()));
            if (teacher == null) {
                errors.add("Dòng " + row.rowNumber() + ": Không tìm thấy giáo viên với mã '" + row.teacherCode() + "'.");
                continue;
            }

            // Kiểm tra sự phù hợp chuyên môn giữa subjectCode và teacherCode
            Set<Long> allowedSubjectIds = qualifiedSubjectIdsByTeacher.get(teacher.getId());
            if (allowedSubjectIds == null || allowedSubjectIds.isEmpty()) {
                errors.add("Dòng " + row.rowNumber() + ": Nhân sự " + teacher.getFullName()
                        + " (" + teacher.getEmployeeCode() + ") chưa có chuyên môn giảng dạy phù hợp cho môn '"
                        + subject.getName() + " (" + subject.getCode() + ")'.");
                continue;
            }
            if (!allowedSubjectIds.contains(subject.getId())) {
                String validSubs = String.join(", ", qualifiedSubjectLabelsByTeacher.getOrDefault(teacher.getId(), List.of()));
                errors.add("Dòng " + row.rowNumber() + ": Giáo viên " + teacher.getFullName()
                        + " (" + teacher.getEmployeeCode() + ") không có chuyên môn dạy môn '"
                        + subject.getName() + " (" + subject.getCode() + ")' (chuyên môn hợp lệ: " + validSubs + ").");
                continue;
            }

            Classroom classroom = null;
            if (row.classroomRaw() != null && !row.classroomRaw().isBlank()) {
                classroom = classroomMap.get(normalizeKey(row.classroomRaw()));
                if (classroom == null) {
                    warnings.add("Dòng " + row.rowNumber() + ": Không tìm thấy phòng học '" + row.classroomRaw() + "', hệ thống sẽ để trống phòng.");
                }
            }

            String csKey = sc.getId() + "_" + subject.getId();
            Employee existingTeacherForSubject = classSubjectTeacherMap.get(csKey);
            if (existingTeacherForSubject != null && !existingTeacherForSubject.getId().equals(teacher.getId())) {
                warnings.add("Dòng " + row.rowNumber() + ": Lớp " + sc.getName() + " môn " + subject.getName()
                        + " có nhiều hơn 1 giáo viên (" + existingTeacherForSubject.getEmployeeCode() + " và "
                        + teacher.getEmployeeCode() + "). Phân công chính sẽ theo giáo viên đầu tiên.");
            } else {
                classSubjectTeacherMap.put(csKey, teacher);
            }

            for (TimeSlot timeSlot : resolvedSlots) {
                Integer periodNumber = timeSlot.getPeriodNumber();
                String classSlotKey = sc.getId() + "_" + dayOfWeek + "_" + timeSlot.getId();
                if (!classSlotKeys.add(classSlotKey)) {
                    errors.add("Dòng " + row.rowNumber() + ": Trùng lịch lớp " + sc.getName() + " vào Thứ " + (dayOfWeek + 1) + " Tiết " + periodNumber + ".");
                    continue;
                }

                String teacherSlotKey = teacher.getId() + "_" + dayOfWeek + "_" + timeSlot.getId();
                if (!teacherSlotKeys.add(teacherSlotKey)) {
                    errors.add("Dòng " + row.rowNumber() + ": Trùng lịch giáo viên " + teacher.getFullName()
                            + " (" + teacher.getEmployeeCode() + ") vào Thứ " + (dayOfWeek + 1) + " Tiết " + periodNumber + ".");
                    continue;
                }

                if (classroom != null) {
                    String roomSlotKey = classroom.getId() + "_" + dayOfWeek + "_" + timeSlot.getId();
                    if (!classroomSlotKeys.add(roomSlotKey)) {
                        errors.add("Dòng " + row.rowNumber() + ": Trùng phòng học " + classroom.getCode()
                                + " vào Thứ " + (dayOfWeek + 1) + " Tiết " + periodNumber + ".");
                        continue;
                    }
                }

                validatedSlots.add(new ValidatedSlot(row.rowNumber(), sc, dayOfWeek, timeSlot, subject, teacher, classroom));
            }
        }

        if (!errors.isEmpty()) {
            return TimetableImportResultResponse.builder()
                    .success(false)
                    .semesterId(semester.getId())
                    .semesterName(semester.getName())
                    .totalRowsRead(rawRows.size())
                    .totalPeriodsImported(0)
                    .totalClassesImported(0)
                    .totalAssignmentsSynced(0)
                    .executionTimeMs(System.currentTimeMillis() - startMs)
                    .errors(errors)
                    .warnings(warnings)
                    .build();
        }

        // 1. Đếm số tiết/tuần theo từng cặp (Lớp, Môn) trong file TKB import để đồng bộ TeachingAssignment chính xác
        Map<String, Integer> weeklyPeriodsByClassSubject = new HashMap<>();
        Map<String, ValidatedSlot> representativeByClassSubject = new LinkedHashMap<>();
        for (ValidatedSlot vs : validatedSlots) {
            String csKey = vs.schoolClass().getId() + "_" + vs.subject().getId();
            weeklyPeriodsByClassSubject.merge(csKey, 1, Integer::sum);
            representativeByClassSubject.putIfAbsent(csKey, vs);
        }

        Map<String, TeachingAssignment> syncedAssignments = new HashMap<>();
        for (Map.Entry<String, ValidatedSlot> entry : representativeByClassSubject.entrySet()) {
            String csKey = entry.getKey();
            ValidatedSlot rep = entry.getValue();
            double weeklyHours = weeklyPeriodsByClassSubject.getOrDefault(csKey, 1).doubleValue();

            TeachingAssignment ta = teachingAssignmentRepository
                    .findBySchoolClassIdAndSubjectId(rep.schoolClass().getId(), rep.subject().getId())
                    .orElseGet(() -> TeachingAssignment.builder()
                            .schoolClass(rep.schoolClass())
                            .subject(rep.subject())
                            .curriculum(Curriculum.MOET)
                            .build());

            ta.setTeacher(rep.teacher());
            ta.setSubjectName(rep.subject().getName());
            ta.setGradeLevel(String.valueOf(rep.schoolClass().getGradeLevel()));
            ta.setWeeklyContactHours(weeklyHours);
            ta.setAssignedAt(LocalDateTime.now());
            ta.setStatus(TeachingAssignmentStatus.ACTIVE);

            ta = teachingAssignmentRepository.save(ta);
            syncedAssignments.put(csKey, ta);
        }

        // 2. Gom nhóm theo từng Lớp và tạo/cập nhật Timetable + TimetableEntry
        Map<Long, List<ValidatedSlot>> slotsByClass = new LinkedHashMap<>();
        Set<Long> affectedTeacherIds = new HashSet<>();
        for (ValidatedSlot vs : validatedSlots) {
            slotsByClass.computeIfAbsent(vs.schoolClass().getId(), k -> new ArrayList<>()).add(vs);
            if (vs.teacher() != null) {
                affectedTeacherIds.add(vs.teacher().getId());
            }
        }

        // Thu hồi các TeachingAssignment cũ của các lớp được import CHỈ KHI chốt áp dụng ngay (autoPublish = true)
        int totalAssignmentsTerminated = 0;
        if (overwrite && autoPublish) {
            Set<Long> activeSyncedIds = syncedAssignments.values().stream()
                    .map(TeachingAssignment::getId)
                    .collect(Collectors.toSet());
            for (Long classId : slotsByClass.keySet()) {
                List<TeachingAssignment> existingClassAssignments = teachingAssignmentRepository.findBySchoolClassId(classId);
                for (TeachingAssignment oldTa : existingClassAssignments) {
                    if (oldTa.getStatus() == TeachingAssignmentStatus.ACTIVE
                            && !activeSyncedIds.contains(oldTa.getId())) {
                        oldTa.setStatus(TeachingAssignmentStatus.TERMINATED);
                        teachingAssignmentRepository.save(oldTa);
                        totalAssignmentsTerminated++;
                        if (oldTa.getTeacher() != null) {
                            affectedTeacherIds.add(oldTa.getTeacher().getId());
                        }
                    }
                }
            }
        }

        int totalEntriesSaved = 0;
        for (Map.Entry<Long, List<ValidatedSlot>> classEntry : slotsByClass.entrySet()) {
            List<ValidatedSlot> classSlots = classEntry.getValue();
            SchoolClass sc = classSlots.get(0).schoolClass();

            Timetable timetable;
            // Chỉ lưu trữ (ARCHIVED) bản TKB đang áp dụng khi bản import mới được chốt công bố ngay (autoPublish = true)
            if (overwrite && autoPublish) {
                List<Timetable> existingList = timetableRepository
                        .findBySchoolClassIdAndSemesterIdOrderByVersionDesc(sc.getId(), semester.getId());
                for (Timetable oldTt : existingList) {
                    if (oldTt.getStatus() == TimetableStatus.PUBLISHED) {
                        for (TimetableEntry oldTe : timetableEntryRepository.findByTimetableId(oldTt.getId())) {
                            if (oldTe.getSubstituteTeacher() != null) {
                                affectedTeacherIds.add(oldTe.getSubstituteTeacher().getId());
                            } else if (oldTe.getTeachingAssignment() != null && oldTe.getTeachingAssignment().getTeacher() != null) {
                                affectedTeacherIds.add(oldTe.getTeachingAssignment().getTeacher().getId());
                            }
                        }
                        oldTt.setStatus(TimetableStatus.ARCHIVED);
                        timetableRepository.save(oldTt);
                    }
                }
            }

            Integer maxVer = timetableRepository.findMaxVersionByClassAndSemester(sc.getId(), semester.getId());
            int nextVersion = (maxVer != null ? maxVer : 0) + 1;

            timetable = Timetable.builder()
                    .schoolClass(sc)
                    .semester(semester)
                    .version(nextVersion)
                    .status(autoPublish ? TimetableStatus.PUBLISHED : TimetableStatus.DRAFT)
                    .publishedAt(autoPublish ? LocalDateTime.now() : null)
                    .validationNotes("Imported from external file: " + file.getOriginalFilename())
                    .build();
            timetable = timetableRepository.save(timetable);

            List<TimetableEntry> entriesToSave = new ArrayList<>();
            for (ValidatedSlot vs : classSlots) {
                String csKey = vs.schoolClass().getId() + "_" + vs.subject().getId();
                TeachingAssignment ta = syncedAssignments.get(csKey);
                Employee subTeacher = !ta.getTeacher().getId().equals(vs.teacher().getId()) ? vs.teacher() : null;

                TimetableEntry entry = TimetableEntry.builder()
                        .timetable(timetable)
                        .teachingAssignment(ta)
                        .substituteTeacher(subTeacher)
                        .dayOfWeek(vs.dayOfWeek())
                        .timeSlot(vs.timeSlot())
                        .classroom(vs.classroom())
                        .build();
                entriesToSave.add(entry);
            }
            timetableEntryRepository.saveAll(entriesToSave);
            totalEntriesSaved += entriesToSave.size();
        }

        int recalculatedAttendance = 0;
        int flaggedPayrolls = 0;
        List<String> leaveWarnings = new ArrayList<>();
        if (autoPublish && eventPublisher != null) {
            timetableRepository.flush();
            timetableEntryRepository.flush();
            TimetableChangedEvent event = new TimetableChangedEvent(
                    this,
                    semester.getId(),
                    semester.getName(),
                    semester.getStartDate(),
                    semester.getEndDate(),
                    slotsByClass.keySet(),
                    affectedTeacherIds,
                    "IMPORT");
            eventPublisher.publishEvent(event);
            recalculatedAttendance = event.getRecalculatedAttendanceCount().get();
            flaggedPayrolls = event.getFlaggedPayrollCount().get();
            leaveWarnings.addAll(event.getConflictingLeaveWarnings());
        }

        log.info("Đã import TKB từ '{}' cho học kỳ {}: {} lớp, {} tiết, {} phân công đồng bộ, {} phân công thu hồi.",
                file.getOriginalFilename(), semester.getName(), slotsByClass.size(),
                totalEntriesSaved, syncedAssignments.size(), totalAssignmentsTerminated);

        return TimetableImportResultResponse.builder()
                .success(true)
                .semesterId(semester.getId())
                .semesterName(semester.getName())
                .totalRowsRead(rawRows.size())
                .totalPeriodsImported(totalEntriesSaved)
                .totalClassesImported(slotsByClass.size())
                .totalAssignmentsSynced(syncedAssignments.size())
                .totalAssignmentsTerminated(totalAssignmentsTerminated)
                .recalculatedAttendanceCount(recalculatedAttendance)
                .flaggedPayrollCount(flaggedPayrolls)
                .executionTimeMs(System.currentTimeMillis() - startMs)
                .errors(errors)
                .warnings(warnings)
                .conflictingLeaveWarnings(leaveWarnings)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] generateTemplate(String format) {
        List<SchoolClass> classes = schoolClassRepository.findAll();
        List<Subject> subjects = subjectRepository.findAll();
        List<Classroom> classrooms = classroomRepository.findAll();
        List<TimeSlot> timeSlots = timeSlotRepository.findAllByOrderBySessionAscPeriodNumberAsc();
        List<TeacherSubjectQualification> activeQualifications = teacherSubjectQualificationRepository.findAll().stream()
                .filter(q -> q.getStatus() == SubjectStatus.ACTIVE && q.getTeacher() != null && q.getSubject() != null)
                .toList();

        String sampleClass = !classes.isEmpty() ? classes.get(0).getName() : "6A1";
        String sampleRoom = !classrooms.isEmpty() ? classrooms.get(0).getCode() : "";

        // Ưu tiên chọn cặp (Môn học - Giáo viên) thực sự khớp chuyên môn từ DB để file mẫu import được ngay
        String sampleSub1 = !subjects.isEmpty() ? subjects.get(0).getCode() : "MATH";
        String sampleTeacher1 = "EMP-GV-001";
        String sampleSub2 = subjects.size() > 1 ? subjects.get(1).getCode() : "LIT";
        String sampleTeacher2 = "EMP-VAN-T01";

        if (!activeQualifications.isEmpty()) {
            TeacherSubjectQualification first = activeQualifications.get(0);
            sampleSub1 = first.getSubject().getCode();
            sampleTeacher1 = first.getTeacher().getEmployeeCode();

            Optional<TeacherSubjectQualification> secondOpt = activeQualifications.stream()
                    .filter(q -> !q.getSubject().getId().equals(first.getSubject().getId()))
                    .findFirst();
            if (secondOpt.isPresent()) {
                sampleSub2 = secondOpt.get().getSubject().getCode();
                sampleTeacher2 = secondOpt.get().getTeacher().getEmployeeCode();
            } else {
                sampleSub2 = sampleSub1;
                sampleTeacher2 = sampleTeacher1;
            }
        }

        // Minh họa cả tiết ghép liên tiếp (Tiết 1 -> 2) và tiết đơn (Tiết 3 -> 3)
        List<String[]> sampleRows = List.of(
                new String[] { sampleClass, "2", "1", "2", sampleSub1, sampleTeacher1, sampleRoom },
                new String[] { sampleClass, "2", "3", "3", sampleSub2, sampleTeacher2, sampleRoom },
                new String[] { sampleClass, "3", "1", "2", sampleSub2, sampleTeacher2, sampleRoom }
        );

        if ("csv".equalsIgnoreCase(format)) {
            StringBuilder sb = new StringBuilder();
            sb.append('\uFEFF'); // UTF-8 BOM để mở trực tiếp trên Excel tiếng Việt không bị lỗi font
            sb.append(String.join(",", TEMPLATE_HEADERS)).append("\n");
            for (String[] row : sampleRows) {
                sb.append(String.join(",", row)).append("\n");
            }
            return sb.toString().getBytes(StandardCharsets.UTF_8);
        }

        // Mặc định xuất file Excel .xlsx gồm 2 sheet: ThoiKhoaBieu (dữ liệu) & HuongDan (hướng dẫn + ví dụ + tra cứu)
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle titleStyle = createTitleStyle(wb);
            CellStyle sectionStyle = createSectionStyle(wb);
            CellStyle headerStyle = createHeaderStyle(wb, IndexedColors.DARK_TEAL.getIndex());
            CellStyle guideHeaderStyle = createHeaderStyle(wb, IndexedColors.ROYAL_BLUE.getIndex());
            CellStyle cellStyle = createBorderedCellStyle(wb, false);
            CellStyle wrappedCellStyle = createBorderedCellStyle(wb, true);

            // ── Sheet 1: Dữ liệu nhập TKB ────────────────────────────────────
            Sheet dataSheet = wb.createSheet("ThoiKhoaBieu");
            dataSheet.createFreezePane(0, 1);
            Row headerRow = dataSheet.createRow(0);
            headerRow.setHeightInPoints(24);
            for (int i = 0; i < TEMPLATE_HEADERS.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(TEMPLATE_HEADERS[i]);
                cell.setCellStyle(headerStyle);
            }
            for (int r = 0; r < sampleRows.size(); r++) {
                Row dataRow = dataSheet.createRow(r + 1);
                String[] vals = sampleRows.get(r);
                for (int c = 0; c < vals.length; c++) {
                    Cell cell = dataRow.createCell(c);
                    cell.setCellValue(vals[c]);
                    cell.setCellStyle(cellStyle);
                }
            }
            for (int i = 0; i < TEMPLATE_HEADERS.length; i++) {
                dataSheet.autoSizeColumn(i);
                dataSheet.setColumnWidth(i, Math.max(dataSheet.getColumnWidth(i) + 1000, 4200));
            }

            // ── Sheet 2: Hướng dẫn điền trường, Ví dụ & Bảng tra cứu ────────
            Sheet guideSheet = wb.createSheet("HuongDan");
            int rowIdx = 0;

            Row titleRow = guideSheet.createRow(rowIdx++);
            titleRow.setHeightInPoints(28);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("HƯỚNG DẪN ĐIỀN FILE IMPORT THỜI KHÓA BIỂU (CHỈ DÀNH CHO HIỆU TRƯỞNG)");
            titleCell.setCellStyle(titleStyle);
            guideSheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 4));
            rowIdx++;

            // Bảng 1: Hướng dẫn từng cột & ví dụ
            Row sec1 = guideSheet.createRow(rowIdx++);
            Cell sec1Cell = sec1.createCell(0);
            sec1Cell.setCellValue("1. BẢNG HƯỚNG DẪN ĐIỀN CÁC TRƯỜNG TRONG SHEET 'ThoiKhoaBieu'");
            sec1Cell.setCellStyle(sectionStyle);
            guideSheet.addMergedRegion(new CellRangeAddress(sec1.getRowNum(), sec1.getRowNum(), 0, 4));

            String[] guideHeaders = { "Tên cột", "Bắt buộc", "Quy tắc / Định dạng", "Ví dụ hợp lệ", "Lưu ý kiểm tra" };
            Row gHead = guideSheet.createRow(rowIdx++);
            gHead.setHeightInPoints(22);
            for (int i = 0; i < guideHeaders.length; i++) {
                Cell c = gHead.createCell(i);
                c.setCellValue(guideHeaders[i]);
                c.setCellStyle(guideHeaderStyle);
            }

            List<String[]> fieldGuides = List.of(
                    new String[] { "className", "Bắt buộc", "Tên lớp học khớp danh mục lớp của năm học", sampleClass, "Không phân biệt hoa thường; phải tồn tại trong hệ thống" },
                    new String[] { "dayOfWeek", "Bắt buộc", "Thứ trong tuần từ 2 đến 7 (hoặc Thứ 2..Thứ 7, T2..T7)", "2 (hoặc Thứ 2)", "2 = Thứ 2, 3 = Thứ 3, ..., 7 = Thứ 7" },
                    new String[] { "startPeriod", "Bắt buộc", "Số tiết bắt đầu (số nguyên theo danh mục TimeSlot)", "1", "Dùng để tách tiết liền nhau (VD: dạy tiết 1-2 nhập startPeriod=1)" },
                    new String[] { "endPeriod", "Bắt buộc", "Số tiết kết thúc (phải >= startPeriod)", "2 (hoặc 1 nếu 1 tiết)", "Hệ thống tự trải đủ các tiết từ startPeriod đến endPeriod và check trùng từng tiết" },
                    new String[] { "subjectCode", "Bắt buộc", "Mã môn học (hoặc tên môn) có trong danh mục", sampleSub1, "Phải khớp chuyên môn giảng dạy của giáo viên ở cột teacherCode" },
                    new String[] { "teacherCode", "Bắt buộc", "Mã nhân viên của giáo viên giảng dạy", sampleTeacher1, "Bắt buộc có chuyên môn ACTIVE dạy subjectCode; không trùng lịch cùng thứ/tiết" },
                    new String[] { "classroomCode", "Tùy chọn", "Mã phòng học (hoặc tên phòng), có thể để trống", sampleRoom.isEmpty() ? "P101" : sampleRoom, "Nếu nhập phòng, hệ thống kiểm tra không trùng phòng cùng thứ/tiết" }
            );
            for (String[] fg : fieldGuides) {
                Row r = guideSheet.createRow(rowIdx++);
                for (int i = 0; i < fg.length; i++) {
                    Cell c = r.createCell(i);
                    c.setCellValue(fg[i]);
                    c.setCellStyle(wrappedCellStyle);
                }
            }
            rowIdx++;

            // Bảng 2: Quy đổi Tiết học <-> Khung giờ
            Row sec2 = guideSheet.createRow(rowIdx++);
            Cell sec2Cell = sec2.createCell(0);
            sec2Cell.setCellValue("2. BẢNG QUY ĐỔI SỐ TIẾT ↔ KHUNG GIỜ CHUẨN (TIME SLOTS)");
            sec2Cell.setCellStyle(sectionStyle);
            guideSheet.addMergedRegion(new CellRangeAddress(sec2.getRowNum(), sec2.getRowNum(), 0, 4));

            String[] slotHeaders = { "Số tiết", "Buổi", "Giờ bắt đầu", "Giờ kết thúc", "Ghi chú" };
            Row sHead = guideSheet.createRow(rowIdx++);
            sHead.setHeightInPoints(22);
            for (int i = 0; i < slotHeaders.length; i++) {
                Cell c = sHead.createCell(i);
                c.setCellValue(slotHeaders[i]);
                c.setCellStyle(guideHeaderStyle);
            }
            for (TimeSlot ts : timeSlots) {
                Row r = guideSheet.createRow(rowIdx++);
                String sessionLabel = ts.getSession() == TimeSlotSession.MORNING ? "Buổi Sáng" : "Buổi Chiều";
                String[] vals = {
                        String.valueOf(ts.getPeriodNumber()),
                        sessionLabel,
                        ts.getStartTime() != null ? ts.getStartTime().toString() : "",
                        ts.getEndTime() != null ? ts.getEndTime().toString() : "",
                        "Nhập " + ts.getPeriodNumber() + " vào startPeriod / endPeriod"
                };
                for (int i = 0; i < vals.length; i++) {
                    Cell c = r.createCell(i);
                    c.setCellValue(vals[i]);
                    c.setCellStyle(cellStyle);
                }
            }
            rowIdx++;

            // Bảng 3: Danh sách tham chiếu Môn học <-> Giáo viên hợp lệ chuyên môn
            Row sec3 = guideSheet.createRow(rowIdx++);
            Cell sec3Cell = sec3.createCell(0);
            sec3Cell.setCellValue("3. DANH SÁCH THAM CHIẾU MÔN HỌC ↔ GIÁO VIÊN ĐÚNG CHUYÊN MÔN");
            sec3Cell.setCellStyle(sectionStyle);
            guideSheet.addMergedRegion(new CellRangeAddress(sec3.getRowNum(), sec3.getRowNum(), 0, 4));

            String[] qualHeaders = { "subjectCode", "Tên môn học", "teacherCode", "Họ và tên giáo viên", "Trình độ / Chuyên môn" };
            Row qHead = guideSheet.createRow(rowIdx++);
            qHead.setHeightInPoints(22);
            for (int i = 0; i < qualHeaders.length; i++) {
                Cell c = qHead.createCell(i);
                c.setCellValue(qualHeaders[i]);
                c.setCellStyle(guideHeaderStyle);
            }
            for (TeacherSubjectQualification q : activeQualifications) {
                Row r = guideSheet.createRow(rowIdx++);
                String[] vals = {
                        q.getSubject().getCode(),
                        q.getSubject().getName(),
                        q.getTeacher().getEmployeeCode(),
                        q.getTeacher().getFullName(),
                        q.getQualificationLevel() != null ? q.getQualificationLevel() : "Đạt chuẩn"
                };
                for (int i = 0; i < vals.length; i++) {
                    Cell c = r.createCell(i);
                    c.setCellValue(vals[i]);
                    c.setCellStyle(cellStyle);
                }
            }

            guideSheet.setColumnWidth(0, 5200);
            guideSheet.setColumnWidth(1, 5200);
            guideSheet.setColumnWidth(2, 11500);
            guideSheet.setColumnWidth(3, 7200);
            guideSheet.setColumnWidth(4, 13000);

            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new BusinessException("Không thể tạo file mẫu Excel: " + e.getMessage());
        }
    }

    private CellStyle createTitleStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 13);
        font.setColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFont(font);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle createSectionStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 11);
        font.setColor(IndexedColors.DARK_TEAL.getIndex());
        style.setFont(font);
        return style;
    }

    private CellStyle createHeaderStyle(Workbook wb, short bgColorIdx) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(bgColorIdx);
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    private CellStyle createBorderedCellStyle(Workbook wb, boolean wrapText) {
        CellStyle style = wb.createCellStyle();
        style.setWrapText(wrapText);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    private List<ParsedRow> parseCsv(MultipartFile file) throws IOException {
        List<ParsedRow> rows = new ArrayList<>();
        boolean legacySinglePeriodLayout = false;
        boolean headerChecked = false;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            int lineNum = 0;
            while ((line = reader.readLine()) != null) {
                lineNum++;
                if (lineNum == 1 && line.startsWith("\uFEFF")) {
                    line = line.substring(1);
                }
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                String delimiter = trimmed.contains(";") && !trimmed.contains(",") ? ";" : ",";
                String[] cols = trimmed.split(delimiter, -1);
                if (!headerChecked && rows.isEmpty() && isHeaderRow(cols)) {
                    headerChecked = true;
                    legacySinglePeriodLayout = isLegacySinglePeriodHeader(cols);
                    continue;
                }
                headerChecked = true;
                rows.add(toParsedRow(lineNum, cols, legacySinglePeriodLayout));
            }
        }
        return rows;
    }

    private List<ParsedRow> parseExcel(MultipartFile file) throws IOException {
        List<ParsedRow> rows = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();
        boolean legacySinglePeriodLayout = false;
        boolean headerChecked = false;
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null) {
                return rows;
            }
            for (int i = 0; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }
                String[] cols = new String[7];
                boolean allBlank = true;
                for (int c = 0; c < 7; c++) {
                    Cell cell = row.getCell(c);
                    String val = cell != null ? formatter.formatCellValue(cell).trim() : "";
                    cols[c] = val;
                    if (!val.isEmpty()) {
                        allBlank = false;
                    }
                }
                if (allBlank) {
                    continue;
                }
                if (!headerChecked && rows.isEmpty() && isHeaderRow(cols)) {
                    headerChecked = true;
                    legacySinglePeriodLayout = isLegacySinglePeriodHeader(cols);
                    continue;
                }
                headerChecked = true;
                rows.add(toParsedRow(i + 1, cols, legacySinglePeriodLayout));
            }
        }
        return rows;
    }

    private ParsedRow toParsedRow(int rowNum, String[] cols, boolean legacySinglePeriodLayout) {
        if (legacySinglePeriodLayout) {
            String period = getCol(cols, 2);
            return new ParsedRow(
                    rowNum,
                    getCol(cols, 0),
                    getCol(cols, 1),
                    period,
                    period,
                    getCol(cols, 3),
                    getCol(cols, 4),
                    getCol(cols, 5));
        }
        return new ParsedRow(
                rowNum,
                getCol(cols, 0),
                getCol(cols, 1),
                getCol(cols, 2),
                getCol(cols, 3),
                getCol(cols, 4),
                getCol(cols, 5),
                getCol(cols, 6));
    }

    private boolean isLegacySinglePeriodHeader(String[] cols) {
        String col2 = getCol(cols, 2).toUpperCase(Locale.ROOT);
        String col3 = getCol(cols, 3).toUpperCase(Locale.ROOT);
        boolean col2IsSinglePeriod = col2.contains("PERIODNUMBER") || (col2.contains("PERIOD") && !col2.contains("START"));
        boolean col3IsSubject = col3.contains("SUBJECT") || col3.contains("MON") || col3.contains("MÔN");
        return col2IsSinglePeriod && col3IsSubject;
    }

    private boolean isHeaderRow(String[] cols) {
        if (cols == null || cols.length == 0) {
            return false;
        }
        String first = getCol(cols, 0).replace("\uFEFF", "").toUpperCase(Locale.ROOT);
        return first.contains("CLASS") || first.contains("LOP") || first.contains("LỚP") || first.contains("TENLOP");
    }

    private String getCol(String[] cols, int idx) {
        if (cols == null || idx >= cols.length || cols[idx] == null) {
            return "";
        }
        return cols[idx].trim().replaceAll("^\"|\"$", "");
    }

    private String normalizeKey(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * Quy đổi cột Thứ sang chuẩn TimetableEntry.dayOfWeek (1=Thứ 2, 2=Thứ 3, ..., 6=Thứ 7).
     * Chấp nhận: "2".."7", "Thứ 2".."Thứ 7", "T2".."T7", "MONDAY".."SATURDAY".
     */
    private Integer parseDayOfWeek(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String s = raw.trim().toUpperCase(Locale.ROOT)
                .replace("THỨ", "")
                .replace("THU", "")
                .replace("T", "")
                .trim();

        return switch (s) {
            case "2", "MON", "MONDAY" -> 1;
            case "3", "UE", "UES", "TUE", "TUESDAY" -> 2;
            case "4", "WED", "WEDNESDAY" -> 3;
            case "5", "HU", "HURS", "THU", "THURSDAY" -> 4;
            case "6", "FRI", "FRIDAY" -> 5;
            case "7", "SA", "SAT", "SATURDAY" -> 6;
            default -> {
                // Kiểm tra lại trường hợp chuỗi nguyên bản MONDAY..SATURDAY
                String orig = raw.trim().toUpperCase(Locale.ROOT);
                yield switch (orig) {
                    case "MONDAY", "MON" -> 1;
                    case "TUESDAY", "TUE" -> 2;
                    case "WEDNESDAY", "WED" -> 3;
                    case "THURSDAY", "THU" -> 4;
                    case "FRIDAY", "FRI" -> 5;
                    case "SATURDAY", "SAT" -> 6;
                    default -> null;
                };
            }
        };
    }

    private Integer parsePeriodNumber(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
