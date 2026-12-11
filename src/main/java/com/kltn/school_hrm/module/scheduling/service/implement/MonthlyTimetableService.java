package com.kltn.school_hrm.module.scheduling.service.implement;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kltn.school_hrm.module.academic.entity.Classroom;
import com.kltn.school_hrm.module.academic.entity.SchoolClass;
import com.kltn.school_hrm.module.academic.entity.Semester;
import com.kltn.school_hrm.module.academic.repository.SchoolClassRepository;
import com.kltn.school_hrm.module.academic.repository.SemesterRepository;
import com.kltn.school_hrm.module.employee.entity.Employee;
import com.kltn.school_hrm.module.employee.repository.EmployeeRepository;
import com.kltn.school_hrm.module.leave.entity.LeaveRequest;
import com.kltn.school_hrm.module.leave.entity.LeaveSubstituteAssignment;
import com.kltn.school_hrm.module.leave.repository.LeaveRequestRepository;
import com.kltn.school_hrm.module.leave.repository.LeaveSubstituteAssignmentRepository;
import com.kltn.school_hrm.module.scheduling.dto.response.MonthlyTimetableResponse;
import com.kltn.school_hrm.module.scheduling.dto.response.MonthlyTimetableResponse.MonthlyDayItem;
import com.kltn.school_hrm.module.scheduling.dto.response.MonthlyTimetableResponse.MonthlyPeriodItem;
import com.kltn.school_hrm.module.scheduling.entity.TimeSlot;
import com.kltn.school_hrm.module.scheduling.entity.Timetable;
import com.kltn.school_hrm.module.scheduling.entity.TimetableEntry;
import com.kltn.school_hrm.module.scheduling.repository.TimetableEntryRepository;
import com.kltn.school_hrm.module.scheduling.repository.TimetableRepository;
import com.kltn.school_hrm.module.teaching.entity.TeachingAssignment;
import com.kltn.school_hrm.shared.enums.Enums.LeaveCompensationType;
import com.kltn.school_hrm.shared.enums.Enums.RequestStatus;
import com.kltn.school_hrm.shared.enums.Enums.TimetableStatus;
import com.kltn.school_hrm.shared.exception.custom.BusinessException;
import com.kltn.school_hrm.shared.exception.custom.ResourceNotFoundException;
import com.kltn.school_hrm.shared.utils.SchedulingSecurity;

import lombok.RequiredArgsConstructor;

/**
 * Service tổng hợp Thời khóa biểu theo Lịch Tháng / Năm dương lịch,
 * tự động đối chiếu ranh giới học kỳ (startDate..endDate) và phủ thông tin nghỉ phép / giáo viên dạy thay theo ngày cụ thể.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MonthlyTimetableService {

    private static final DateTimeFormatter VN_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final SemesterRepository semesterRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final EmployeeRepository employeeRepository;
    private final TimetableRepository timetableRepository;
    private final TimetableEntryRepository entryRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveSubstituteAssignmentRepository leaveSubstituteAssignmentRepository;
    private final SchedulingSecurity schedulingSecurity;

    /**
     * Lấy dữ liệu Thời khóa biểu hiển thị theo lịch Tháng / Năm dương lịch.
     *
     * @param year          Năm dương lịch (ví dụ: 2026)
     * @param month         Tháng dương lịch (1..12)
     * @param semesterId    ID học kỳ cụ thể (tùy chọn; nếu null sẽ tự tìm mọi học kỳ giao với tháng đã chọn)
     * @param timetableId   ID phiên bản TKB cụ thể (tùy chọn, dùng cho Tab 2 khi xem phiên bản v1/v2/DRAFT/ARCHIVED)
     * @param schoolClassId ID lớp học (nếu có sẽ chạy chế độ CLASS cho Tab 2; ngược lại chạy chế độ TEACHER cho Tab 1)
     * @param teacherId     Lọc theo giáo viên cụ thể (Tab 1)
     * @param departmentId  Lọc theo bộ môn / phòng ban (Tab 1)
     * @param status        Trạng thái phiên bản TKB mong muốn (PUBLISHED / DRAFT / ARCHIVED)
     * @return Dữ liệu lịch từng ngày trong tháng kèm thống kê và thông tin nghỉ phép / dạy thay
     */
    public MonthlyTimetableResponse getMonthlyTimetable(
            int year,
            int month,
            Long semesterId,
            Long timetableId,
            Long schoolClassId,
            Long teacherId,
            Long departmentId,
            TimetableStatus status) {

        if (year < 2000 || year > 2100) {
            throw new BusinessException("Năm không hợp lệ (chỉ hỗ trợ từ 2000 đến 2100).");
        }
        if (month < 1 || month > 12) {
            throw new BusinessException("Tháng không hợp lệ (phải từ 1 đến 12).");
        }

        YearMonth ym = YearMonth.of(year, month);
        LocalDate monthStart = ym.atDay(1);
        LocalDate monthEnd = ym.atEndOfMonth();
        LocalDate today = LocalDate.now();

        boolean isClassMode = (schoolClassId != null || timetableId != null);
        String mode = isClassMode ? "CLASS" : "TEACHER";

        boolean canViewAll = schedulingSecurity.canViewAllTeacherSchedules();
        boolean isHeadOfDept = !canViewAll && schedulingSecurity.isHeadOfDepartment();
        Optional<Employee> currentEmpOpt = schedulingSecurity.getCurrentEmployee();

        String viewScope = canViewAll ? "ALL" : (isHeadOfDept ? "DEPARTMENT" : "INDIVIDUAL");
        Long myEmpId = currentEmpOpt.map(Employee::getId).orElse(null);
        Long myDeptId = currentEmpOpt.map(Employee::getDepartment).map(d -> d.getId()).orElse(null);

        // Xác thực phân quyền khi xem theo chế độ TEACHER
        Set<Long> allowedTeacherIds = null;
        if (!isClassMode) {
            allowedTeacherIds = resolveAllowedTeacherIds(
                    canViewAll, isHeadOfDept, currentEmpOpt, teacherId, departmentId);
        }

        // 1. Xác định danh sách học kỳ và các tiết học nguồn
        Timetable explicitTimetable = null;
        String schoolClassName = null;
        Long effectiveClassId = schoolClassId;

        if (timetableId != null) {
            explicitTimetable = timetableRepository.findById(timetableId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thời khóa biểu với id: " + timetableId));
            if (explicitTimetable.getSchoolClass() != null) {
                effectiveClassId = explicitTimetable.getSchoolClass().getId();
                schoolClassName = explicitTimetable.getSchoolClass().getName();
            }
            if (semesterId == null && explicitTimetable.getSemester() != null) {
                semesterId = explicitTimetable.getSemester().getId();
            }
        } else if (schoolClassId != null) {
            SchoolClass sc = schoolClassRepository.findById(schoolClassId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học với id: " + schoolClassId));
            schoolClassName = sc.getName();
        }

        List<Semester> targetSemesters = resolveTargetSemesters(semesterId, monthStart, monthEnd);

        Map<Long, List<TimetableEntry>> entriesBySemesterId = new HashMap<>();
        TimetableStatus primaryDisplayStatus = status != null ? status : TimetableStatus.PUBLISHED;

        if (explicitTimetable != null && explicitTimetable.getSemester() != null) {
            primaryDisplayStatus = explicitTimetable.getStatus() != null
                    ? explicitTimetable.getStatus()
                    : TimetableStatus.PUBLISHED;
            List<TimetableEntry> explicitEntries = entryRepository.findByTimetableId(explicitTimetable.getId());
            entriesBySemesterId.put(explicitTimetable.getSemester().getId(),
                    explicitEntries != null ? explicitEntries : List.of());
        } else {
            boolean firstResolved = false;
            for (Semester sem : targetSemesters) {
                TimetableStatus effectiveStatus = resolveEffectiveStatusForSemester(sem.getId(), status);
                if (!firstResolved) {
                    primaryDisplayStatus = effectiveStatus;
                    firstResolved = true;
                }
                List<TimetableEntry> rawEntries = entryRepository.findEntriesBySemesterAndStatus(sem.getId(), effectiveStatus);
                List<TimetableEntry> latestEntries = filterLatestVersionPerClass(rawEntries, effectiveClassId);
                entriesBySemesterId.put(sem.getId(), latestEntries);
            }
        }

        // 2. Nạp danh sách đơn nghỉ phép & phân công dạy thay đã duyệt trong tháng để phủ lên từng ngày
        List<LeaveRequest> approvedLeaves = leaveRequestRepository.findActiveOverlappingRange(
                List.of(RequestStatus.APPROVED), monthStart, monthEnd, null);
        if (approvedLeaves == null) {
            approvedLeaves = List.of();
        }
        Map<Long, List<LeaveRequest>> leavesByEmployee = new HashMap<>();
        for (LeaveRequest lr : approvedLeaves) {
            if (lr.getEmployee() != null && lr.getEmployee().getId() != null) {
                leavesByEmployee.computeIfAbsent(lr.getEmployee().getId(), k -> new ArrayList<>()).add(lr);
            }
        }

        List<LeaveSubstituteAssignment> periodSubs = leaveSubstituteAssignmentRepository.findActiveInDateRange(
                List.of(RequestStatus.APPROVED), monthStart, monthEnd, null);
        if (periodSubs == null) {
            periodSubs = List.of();
        }
        Map<String, LeaveSubstituteAssignment> subByAssignmentKey = new HashMap<>();
        Map<String, LeaveSubstituteAssignment> subByTeacherSlotKey = new HashMap<>();
        for (LeaveSubstituteAssignment lsa : periodSubs) {
            if (lsa.getTeachingDate() == null || lsa.getTimeSlotId() == null) continue;
            if (lsa.getTeachingAssignmentId() != null) {
                String k1 = lsa.getTeachingDate() + ":" + lsa.getTimeSlotId() + ":" + lsa.getTeachingAssignmentId();
                subByAssignmentKey.put(k1, lsa);
            }
            if (lsa.getLeaveRequest() != null && lsa.getLeaveRequest().getEmployee() != null) {
                String k2 = lsa.getTeachingDate() + ":" + lsa.getTimeSlotId() + ":" + lsa.getLeaveRequest().getEmployee().getId();
                subByTeacherSlotKey.put(k2, lsa);
            }
        }

        // Cache phòng ban của giáo viên khi cần che tên ở chế độ CLASS với quyền DEPARTMENT
        Map<Long, Long> teacherDeptCache = new HashMap<>();

        // 3. Xây dựng danh sách từng ngày trong tháng (1..lastDay)
        List<MonthlyDayItem> days = new ArrayList<>(ym.lengthOfMonth());
        Set<String> matchedSemesterNames = new LinkedHashSet<>();
        int totalTeachingDays = 0;
        int totalPeriods = 0;
        int totalLeaveAffected = 0;

        for (int dayOfMonth = 1; dayOfMonth <= ym.lengthOfMonth(); dayOfMonth++) {
            LocalDate currentDate = ym.atDay(dayOfMonth);
            int isoDay = currentDate.getDayOfWeek().getValue(); // 1=Mon..7=Sun
            boolean isSunday = (isoDay == 7);

            Semester activeSem = findSemesterCoveringDate(targetSemesters, currentDate);
            boolean inSemester = (activeSem != null);
            if (activeSem != null) {
                matchedSemesterNames.add(activeSem.getName());
            }

            List<MonthlyPeriodItem> dayItems = new ArrayList<>();
            if (inSemester && !isSunday) {
                List<TimetableEntry> semEntries = entriesBySemesterId.getOrDefault(activeSem.getId(), List.of());
                for (TimetableEntry entry : semEntries) {
                    if (entry.getDayOfWeek() == null || entry.getDayOfWeek() != isoDay) continue;
                    TeachingAssignment ta = entry.getTeachingAssignment();
                    if (ta == null) continue;

                    Employee mainTeacher = ta.getTeacher();
                    Employee baseSubTeacher = entry.getSubstituteTeacher();
                    TimeSlot slot = entry.getTimeSlot();

                    // Kiểm tra nghỉ phép / dạy thay cụ thể theo ngày
                    LeaveSubstituteAssignment periodSub = findPeriodSubstitute(
                            currentDate, slot, ta, mainTeacher, subByAssignmentKey, subByTeacherSlotKey);
                    LeaveRequest dayLeave = findCoveringLeave(mainTeacher, currentDate, leavesByEmployee);

                    Employee effectiveSubTeacher = baseSubTeacher;
                    boolean isOnLeave = false;
                    String leaveNote = null;

                    if (periodSub != null && periodSub.getSubstituteTeacher() != null) {
                        effectiveSubTeacher = periodSub.getSubstituteTeacher();
                        isOnLeave = true;
                        leaveNote = "GV chính nghỉ phép — Dạy thay: " + effectiveSubTeacher.getFullName();
                    } else if (dayLeave != null) {
                        isOnLeave = true;
                        if (dayLeave.getSubstituteTeacher() != null) {
                            effectiveSubTeacher = dayLeave.getSubstituteTeacher();
                            leaveNote = "GV chính nghỉ phép — Dạy thay: " + effectiveSubTeacher.getFullName();
                        } else if (dayLeave.getCompensationType() == LeaveCompensationType.MAKEUP_OTHER_DAY) {
                            String makeupDateStr = dayLeave.getMakeupDate() != null
                                    ? dayLeave.getMakeupDate().format(VN_DATE)
                                    : "chưa xác định";
                            leaveNote = "GV nghỉ phép (Dạy bù ngày " + makeupDateStr + ")";
                        } else {
                            leaveNote = "GV nghỉ phép";
                        }
                    } else if (baseSubTeacher != null) {
                        leaveNote = "Có " + baseSubTeacher.getFullName() + " dạy thay";
                    }

                    if (isClassMode) {
                        MonthlyPeriodItem item = buildClassModeItem(
                                entry, ta, mainTeacher, effectiveSubTeacher,
                                isOnLeave, leaveNote,
                                canViewAll, isHeadOfDept, myEmpId, myDeptId, teacherDeptCache);
                        dayItems.add(item);
                        if (isOnLeave || effectiveSubTeacher != null) {
                            totalLeaveAffected++;
                        }
                    } else {
                        boolean mainVisible = mainTeacher != null
                                && (allowedTeacherIds == null || allowedTeacherIds.contains(mainTeacher.getId()));
                        boolean subVisible = effectiveSubTeacher != null
                                && (allowedTeacherIds == null || allowedTeacherIds.contains(effectiveSubTeacher.getId()));

                        if (mainVisible) {
                            dayItems.add(buildTeacherModeItem(
                                    entry, ta, mainTeacher, effectiveSubTeacher,
                                    isOnLeave, false, leaveNote));
                            if (isOnLeave || effectiveSubTeacher != null) {
                                totalLeaveAffected++;
                            }
                        }
                        if (subVisible && (mainTeacher == null || !effectiveSubTeacher.getId().equals(mainTeacher.getId()))) {
                            String subNote = "Dạy thay cho " + (mainTeacher != null ? mainTeacher.getFullName() : "GV chính");
                            dayItems.add(buildTeacherModeItem(
                                    entry, ta, effectiveSubTeacher, null,
                                    false, true, subNote));
                        }
                    }
                }
            }

            dayItems.sort(Comparator
                    .comparing(MonthlyPeriodItem::getPeriodNumber, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(MonthlyPeriodItem::getSchoolClassName, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(MonthlyPeriodItem::getTeacherName, Comparator.nullsLast(Comparator.naturalOrder())));

            if (!dayItems.isEmpty()) {
                totalTeachingDays++;
                totalPeriods += dayItems.size();
            }

            days.add(MonthlyDayItem.builder()
                    .date(currentDate)
                    .dayOfMonth(dayOfMonth)
                    .dayOfWeek(isoDay)
                    .inSemester(inSemester)
                    .semesterId(activeSem != null ? activeSem.getId() : null)
                    .semesterName(activeSem != null ? activeSem.getName() : null)
                    .today(currentDate.equals(today))
                    .sunday(isSunday)
                    .entries(dayItems)
                    .build());
        }

        // Nếu lọc theo học kỳ cụ thể, vẫn trả về tên & khoảng ngày học kỳ để UI hiển thị ngữ cảnh
        LocalDate semStart = null;
        LocalDate semEnd = null;
        if (targetSemesters.size() == 1) {
            Semester single = targetSemesters.get(0);
            semStart = single.getStartDate();
            semEnd = single.getEndDate();
            matchedSemesterNames.add(single.getName());
        } else if (!targetSemesters.isEmpty()) {
            semStart = targetSemesters.stream()
                    .map(Semester::getStartDate)
                    .filter(d -> d != null)
                    .min(LocalDate::compareTo)
                    .orElse(null);
            semEnd = targetSemesters.stream()
                    .map(Semester::getEndDate)
                    .filter(d -> d != null)
                    .max(LocalDate::compareTo)
                    .orElse(null);
        }

        return MonthlyTimetableResponse.builder()
                .year(year)
                .month(month)
                .monthStart(monthStart)
                .monthEnd(monthEnd)
                .mode(mode)
                .displayStatus(primaryDisplayStatus.name())
                .viewScope(viewScope)
                .schoolClassName(schoolClassName)
                .semesterNames(new ArrayList<>(matchedSemesterNames))
                .semesterStartDate(semStart)
                .semesterEndDate(semEnd)
                .totalTeachingDays(totalTeachingDays)
                .totalPeriods(totalPeriods)
                .totalLeaveAffectedPeriods(totalLeaveAffected)
                .days(days)
                .build();
    }

    private Set<Long> resolveAllowedTeacherIds(
            boolean canViewAll,
            boolean isHeadOfDept,
            Optional<Employee> currentEmpOpt,
            Long teacherId,
            Long departmentId) {

        if (canViewAll) {
            if (teacherId != null) {
                return Set.of(teacherId);
            }
            if (departmentId != null) {
                return employeeRepository.findAll().stream()
                        .filter(e -> e.getDepartment() != null && departmentId.equals(e.getDepartment().getId()))
                        .map(Employee::getId)
                        .collect(Collectors.toSet());
            }
            return null; // Không giới hạn — xem toàn trường
        }

        if (isHeadOfDept) {
            Employee head = currentEmpOpt.orElseThrow(
                    () -> new BusinessException("Không tìm thấy thông tin Trưởng bộ môn"));
            if (head.getDepartment() == null) {
                throw new BusinessException("Trưởng bộ môn chưa được phân bổ vào phòng ban/bộ môn cụ thể");
            }
            Long headDeptId = head.getDepartment().getId();
            if (teacherId != null) {
                Employee target = employeeRepository.findById(teacherId)
                        .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giáo viên với id: " + teacherId));
                if (target.getDepartment() == null || !headDeptId.equals(target.getDepartment().getId())) {
                    throw new BusinessException("Trưởng bộ môn chỉ được xem lịch của giáo viên thuộc bộ môn mình.");
                }
                return Set.of(teacherId);
            }
            return employeeRepository.findAll().stream()
                    .filter(e -> e.getDepartment() != null && headDeptId.equals(e.getDepartment().getId()))
                    .map(Employee::getId)
                    .collect(Collectors.toSet());
        }

        Employee currentEmp = currentEmpOpt.orElseThrow(
                () -> new BusinessException("Tài khoản hiện tại chưa được liên kết với hồ sơ nhân viên/giáo viên"));
        if (teacherId != null && !teacherId.equals(currentEmp.getId())) {
            throw new BusinessException("Giáo viên chỉ có quyền xem thời khóa biểu giảng dạy của chính mình");
        }
        if (departmentId != null && (currentEmp.getDepartment() == null || !departmentId.equals(currentEmp.getDepartment().getId()))) {
            throw new BusinessException("Giáo viên chỉ có quyền xem thời khóa biểu trong phạm vi bộ môn của mình");
        }
        return Set.of(currentEmp.getId());
    }

    private List<Semester> resolveTargetSemesters(Long semesterId, LocalDate monthStart, LocalDate monthEnd) {
        if (semesterId != null) {
            Semester sem = semesterRepository.findById(semesterId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy học kỳ với id: " + semesterId));
            return List.of(sem);
        }
        List<Semester> all = semesterRepository.findAll();
        if (all == null) {
            return List.of();
        }
        return all.stream()
                .filter(s -> s.getStartDate() != null && s.getEndDate() != null)
                .filter(s -> !s.getStartDate().isAfter(monthEnd) && !s.getEndDate().isBefore(monthStart))
                .sorted(Comparator.comparing(Semester::getStartDate))
                .collect(Collectors.toList());
    }

    private Semester findSemesterCoveringDate(List<Semester> semesters, LocalDate date) {
        for (Semester s : semesters) {
            if (s.getStartDate() != null && s.getEndDate() != null
                    && !date.isBefore(s.getStartDate()) && !date.isAfter(s.getEndDate())) {
                return s;
            }
        }
        return null;
    }

    private TimetableStatus resolveEffectiveStatusForSemester(Long semesterId, TimetableStatus requestedStatus) {
        if (requestedStatus != null) {
            return requestedStatus;
        }
        if (!timetableRepository.findBySemesterIdAndStatus(semesterId, TimetableStatus.PUBLISHED).isEmpty()) {
            return TimetableStatus.PUBLISHED;
        }
        if (!timetableRepository.findBySemesterIdAndStatus(semesterId, TimetableStatus.DRAFT).isEmpty()) {
            return TimetableStatus.DRAFT;
        }
        if (!timetableRepository.findBySemesterIdAndStatus(semesterId, TimetableStatus.ARCHIVED).isEmpty()) {
            return TimetableStatus.ARCHIVED;
        }
        return TimetableStatus.PUBLISHED;
    }

    private List<TimetableEntry> filterLatestVersionPerClass(List<TimetableEntry> rawEntries, Long filterClassId) {
        if (rawEntries == null || rawEntries.isEmpty()) {
            return List.of();
        }
        Map<Long, Integer> latestVersionByClass = new HashMap<>();
        for (TimetableEntry te : rawEntries) {
            if (te.getTimetable() == null || te.getTimetable().getSchoolClass() == null) continue;
            Long cid = te.getTimetable().getSchoolClass().getId();
            if (filterClassId != null && !filterClassId.equals(cid)) continue;
            int ver = te.getTimetable().getVersion() != null ? te.getTimetable().getVersion() : 0;
            latestVersionByClass.merge(cid, ver, Math::max);
        }

        List<TimetableEntry> result = new ArrayList<>();
        for (TimetableEntry te : rawEntries) {
            if (te.getTimetable() == null || te.getTimetable().getSchoolClass() == null) continue;
            Long cid = te.getTimetable().getSchoolClass().getId();
            if (filterClassId != null && !filterClassId.equals(cid)) continue;
            int ver = te.getTimetable().getVersion() != null ? te.getTimetable().getVersion() : 0;
            if (ver == latestVersionByClass.getOrDefault(cid, ver)) {
                result.add(te);
            }
        }
        return result;
    }

    private LeaveSubstituteAssignment findPeriodSubstitute(
            LocalDate date,
            TimeSlot slot,
            TeachingAssignment ta,
            Employee mainTeacher,
            Map<String, LeaveSubstituteAssignment> byAssignmentKey,
            Map<String, LeaveSubstituteAssignment> byTeacherSlotKey) {
        if (slot == null || slot.getId() == null) {
            return null;
        }
        if (ta != null && ta.getId() != null) {
            LeaveSubstituteAssignment hit = byAssignmentKey.get(date + ":" + slot.getId() + ":" + ta.getId());
            if (hit != null) {
                return hit;
            }
        }
        if (mainTeacher != null && mainTeacher.getId() != null) {
            return byTeacherSlotKey.get(date + ":" + slot.getId() + ":" + mainTeacher.getId());
        }
        return null;
    }

    private LeaveRequest findCoveringLeave(
            Employee mainTeacher,
            LocalDate date,
            Map<Long, List<LeaveRequest>> leavesByEmployee) {
        if (mainTeacher == null || mainTeacher.getId() == null) {
            return null;
        }
        List<LeaveRequest> leaves = leavesByEmployee.get(mainTeacher.getId());
        if (leaves == null) {
            return null;
        }
        for (LeaveRequest lr : leaves) {
            if (lr.getStartDate() != null && lr.getEndDate() != null
                    && !date.isBefore(lr.getStartDate()) && !date.isAfter(lr.getEndDate())) {
                return lr;
            }
        }
        return null;
    }

    private MonthlyPeriodItem buildTeacherModeItem(
            TimetableEntry entry,
            TeachingAssignment ta,
            Employee displayTeacher,
            Employee subTeacher,
            boolean isOnLeave,
            boolean isSubstituteDuty,
            String leaveNote) {

        TimeSlot slot = entry.getTimeSlot();
        Classroom room = entry.getClassroom();
        SchoolClass sc = ta.getSchoolClass();

        return MonthlyPeriodItem.builder()
                .entryId(entry.getId())
                .periodNumber(slot != null ? slot.getPeriodNumber() : null)
                .timeSlotId(slot != null ? slot.getId() : null)
                .timeSlotRange(formatSlotRange(slot))
                .session(slot != null ? slot.getSession() : null)
                .schoolClassId(sc != null ? sc.getId() : null)
                .schoolClassName(sc != null ? sc.getName() : null)
                .subjectName(ta.getSubjectName())
                .classroomCode(room != null ? (room.getCode() != null ? room.getCode() : room.getName()) : null)
                .teacherId(displayTeacher != null ? displayTeacher.getId() : null)
                .teacherCode(displayTeacher != null ? displayTeacher.getEmployeeCode() : null)
                .teacherName(displayTeacher != null ? displayTeacher.getFullName() : null)
                .substituteTeacherId(subTeacher != null ? subTeacher.getId() : null)
                .substituteTeacherName(subTeacher != null ? subTeacher.getFullName() : null)
                .onLeave(isOnLeave)
                .substituteDuty(isSubstituteDuty)
                .leaveNote(leaveNote)
                .build();
    }

    private MonthlyPeriodItem buildClassModeItem(
            TimetableEntry entry,
            TeachingAssignment ta,
            Employee mainTeacher,
            Employee subTeacher,
            boolean isOnLeave,
            String leaveNote,
            boolean canViewAll,
            boolean isHeadOfDept,
            Long myEmpId,
            Long myDeptId,
            Map<Long, Long> teacherDeptCache) {

        String displayTeacherName = mainTeacher != null ? mainTeacher.getFullName() : "";
        String displaySubName = subTeacher != null ? subTeacher.getFullName() : null;
        String displayLeaveNote = leaveNote;

        if (!canViewAll) {
            if (isHeadOfDept && myDeptId != null) {
                Long teacherDeptId = resolveTeacherDeptId(mainTeacher, teacherDeptCache);
                if (teacherDeptId == null || !teacherDeptId.equals(myDeptId)) {
                    displayTeacherName = "Giáo viên bộ môn khác";
                    displaySubName = null;
                    displayLeaveNote = isOnLeave ? "GV nghỉ phép" : null;
                }
            } else if (myEmpId != null) {
                boolean isMyLesson = (mainTeacher != null && myEmpId.equals(mainTeacher.getId()))
                        || (subTeacher != null && myEmpId.equals(subTeacher.getId()));
                if (!isMyLesson) {
                    displayTeacherName = "Giáo viên khác";
                    displaySubName = null;
                    displayLeaveNote = isOnLeave ? "GV nghỉ phép" : null;
                }
            }
        }

        TimeSlot slot = entry.getTimeSlot();
        Classroom room = entry.getClassroom();
        SchoolClass sc = ta.getSchoolClass();

        return MonthlyPeriodItem.builder()
                .entryId(entry.getId())
                .periodNumber(slot != null ? slot.getPeriodNumber() : null)
                .timeSlotId(slot != null ? slot.getId() : null)
                .timeSlotRange(formatSlotRange(slot))
                .session(slot != null ? slot.getSession() : null)
                .schoolClassId(sc != null ? sc.getId() : null)
                .schoolClassName(sc != null ? sc.getName() : null)
                .subjectName(ta.getSubjectName())
                .classroomCode(room != null ? (room.getCode() != null ? room.getCode() : room.getName()) : null)
                .teacherId(mainTeacher != null ? mainTeacher.getId() : null)
                .teacherCode(mainTeacher != null ? mainTeacher.getEmployeeCode() : null)
                .teacherName(displayTeacherName)
                .substituteTeacherId(displaySubName != null && subTeacher != null ? subTeacher.getId() : null)
                .substituteTeacherName(displaySubName)
                .onLeave(isOnLeave)
                .substituteDuty(false)
                .leaveNote(displayLeaveNote)
                .build();
    }

    private Long resolveTeacherDeptId(Employee teacher, Map<Long, Long> cache) {
        if (teacher == null || teacher.getId() == null) return null;
        if (cache.containsKey(teacher.getId())) {
            return cache.get(teacher.getId());
        }
        Long deptId = null;
        if (teacher.getDepartment() != null) {
            deptId = teacher.getDepartment().getId();
        } else {
            Employee loaded = employeeRepository.findById(teacher.getId()).orElse(null);
            if (loaded != null && loaded.getDepartment() != null) {
                deptId = loaded.getDepartment().getId();
            }
        }
        cache.put(teacher.getId(), deptId);
        return deptId;
    }

    private String formatSlotRange(TimeSlot slot) {
        if (slot == null || slot.getStartTime() == null || slot.getEndTime() == null) {
            return "";
        }
        return slot.getStartTime().toString().substring(0, 5) + " - " + slot.getEndTime().toString().substring(0, 5);
    }
}
