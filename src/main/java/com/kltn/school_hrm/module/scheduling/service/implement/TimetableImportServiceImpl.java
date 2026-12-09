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
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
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
import com.kltn.school_hrm.module.teaching.entity.TeachingAssignment;
import com.kltn.school_hrm.module.teaching.repository.TeachingAssignmentRepository;
import com.kltn.school_hrm.shared.enums.Enums.Curriculum;
import com.kltn.school_hrm.shared.enums.Enums.TeachingAssignmentStatus;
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
            "className", "dayOfWeek", "periodNumber", "subjectCode", "teacherCode", "classroomCode"
    };

    private final SemesterRepository semesterRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final SubjectRepository subjectRepository;
    private final EmployeeRepository employeeRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final ClassroomRepository classroomRepository;
    private final TeachingAssignmentRepository teachingAssignmentRepository;
    private final TimetableRepository timetableRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final ApplicationEventPublisher eventPublisher;

    private record ParsedRow(
            int rowNumber,
            String className,
            String dayRaw,
            String periodRaw,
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

        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        List<ValidatedSlot> validatedSlots = new ArrayList<>();

        // Kiểm tra trùng trong file: (classId, day, period) và (teacherId, day, period)
        Set<String> classSlotKeys = new HashSet<>();
        Set<String> teacherSlotKeys = new HashSet<>();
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

            Integer periodNumber = parsePeriodNumber(row.periodRaw());
            TimeSlot timeSlot = periodNumber != null ? slotByPeriod.get(periodNumber) : null;
            if (timeSlot == null) {
                errors.add("Dòng " + row.rowNumber() + ": Không tìm thấy tiết học số '" + row.periodRaw() + "' trong danh mục TimeSlot.");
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

            Classroom classroom = null;
            if (row.classroomRaw() != null && !row.classroomRaw().isBlank()) {
                classroom = classroomMap.get(normalizeKey(row.classroomRaw()));
                if (classroom == null) {
                    warnings.add("Dòng " + row.rowNumber() + ": Không tìm thấy phòng học '" + row.classroomRaw() + "', hệ thống sẽ để trống phòng.");
                }
            }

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

            String csKey = sc.getId() + "_" + subject.getId();
            Employee existingTeacherForSubject = classSubjectTeacherMap.get(csKey);
            if (existingTeacherForSubject != null && !existingTeacherForSubject.getId().equals(teacher.getId())) {
                warnings.add("Dòng " + row.rowNumber() + ": Lớp " + sc.getName() + " môn " + subject.getName()
                        + " có nhiều hơn 1 giáo viên (" + existingTeacherForSubject.getEmployeeCode() + " và "
                        + teacher.getEmployeeCode() + "). Phân công chính sẽ theo giáo viên đầu tiên.");
            } else {
                classSubjectTeacherMap.put(csKey, teacher);
            }

            validatedSlots.add(new ValidatedSlot(row.rowNumber(), sc, dayOfWeek, timeSlot, subject, teacher, classroom));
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
        List<Employee> employees = employeeRepository.findAll();
        List<Classroom> classrooms = classroomRepository.findAll();

        String sampleClass = !classes.isEmpty() ? classes.get(0).getName() : "6A1";
        String sampleSub1 = !subjects.isEmpty() ? subjects.get(0).getCode() : "TOAN";
        String sampleSub2 = subjects.size() > 1 ? subjects.get(1).getCode() : "VAN";
        String sampleTeacher1 = !employees.isEmpty() ? employees.get(0).getEmployeeCode() : "EMP-GV-001";
        String sampleTeacher2 = employees.size() > 1 ? employees.get(1).getEmployeeCode() : sampleTeacher1;
        String sampleRoom = !classrooms.isEmpty() ? classrooms.get(0).getCode() : "";

        List<String[]> sampleRows = List.of(
                new String[] { sampleClass, "2", "1", sampleSub1, sampleTeacher1, sampleRoom },
                new String[] { sampleClass, "2", "2", sampleSub1, sampleTeacher1, sampleRoom },
                new String[] { sampleClass, "3", "1", sampleSub2, sampleTeacher2, sampleRoom }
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

        // Mặc định xuất file Excel .xlsx
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("ThoiKhoaBieu");
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < TEMPLATE_HEADERS.length; i++) {
                headerRow.createCell(i).setCellValue(TEMPLATE_HEADERS[i]);
            }
            for (int r = 0; r < sampleRows.size(); r++) {
                Row dataRow = sheet.createRow(r + 1);
                String[] vals = sampleRows.get(r);
                for (int c = 0; c < vals.length; c++) {
                    dataRow.createCell(c).setCellValue(vals[c]);
                }
            }
            for (int i = 0; i < TEMPLATE_HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new BusinessException("Không thể tạo file mẫu Excel: " + e.getMessage());
        }
    }

    private List<ParsedRow> parseCsv(MultipartFile file) throws IOException {
        List<ParsedRow> rows = new ArrayList<>();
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
                if (rows.isEmpty() && isHeaderRow(cols)) {
                    continue;
                }
                rows.add(new ParsedRow(
                        lineNum,
                        getCol(cols, 0),
                        getCol(cols, 1),
                        getCol(cols, 2),
                        getCol(cols, 3),
                        getCol(cols, 4),
                        getCol(cols, 5)));
            }
        }
        return rows;
    }

    private List<ParsedRow> parseExcel(MultipartFile file) throws IOException {
        List<ParsedRow> rows = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();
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
                String[] cols = new String[6];
                boolean allBlank = true;
                for (int c = 0; c < 6; c++) {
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
                if (i == 0 && isHeaderRow(cols)) {
                    continue;
                }
                rows.add(new ParsedRow(
                        i + 1,
                        cols[0], cols[1], cols[2], cols[3], cols[4], cols[5]));
            }
        }
        return rows;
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
