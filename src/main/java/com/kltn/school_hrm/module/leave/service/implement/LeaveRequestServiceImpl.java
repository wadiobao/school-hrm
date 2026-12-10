package com.kltn.school_hrm.module.leave.service.implement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kltn.school_hrm.module.academic.entity.AcademicYear;
import com.kltn.school_hrm.module.academic.entity.Semester;
import com.kltn.school_hrm.module.academic.repository.AcademicYearRepository;
import com.kltn.school_hrm.module.academic.repository.SemesterRepository;
import com.kltn.school_hrm.module.leave.dto.request.LeaveCreateRequest;
import com.kltn.school_hrm.module.leave.dto.request.LeaveCreateRequest.SubstitutePeriodItem;
import com.kltn.school_hrm.module.leave.dto.request.LeaveDecisionRequest;
import com.kltn.school_hrm.module.approval.dto.response.ApprovalActionResponse;
import com.kltn.school_hrm.module.approval.dto.response.ApprovalResult;
import com.kltn.school_hrm.module.approval.dto.response.ApprovalStepResponse;
import com.kltn.school_hrm.module.core.entity.Department;
import com.kltn.school_hrm.module.leave.dto.response.LeaveResponse;
import com.kltn.school_hrm.module.leave.dto.response.LeaveResponse.SubstituteAssignmentResponse;
import com.kltn.school_hrm.module.leave.dto.response.SubstituteAvailabilityResponse;
import com.kltn.school_hrm.module.leave.dto.response.SubstituteAvailabilityResponse.CandidateAvailability;
import com.kltn.school_hrm.module.leave.dto.response.SubstituteAvailabilityResponse.CandidateDateStatus;
import com.kltn.school_hrm.module.leave.dto.response.SubstituteAvailabilityResponse.LessonCandidateStatus;
import com.kltn.school_hrm.module.leave.dto.response.SubstituteAvailabilityResponse.PeriodBrief;
import com.kltn.school_hrm.module.leave.dto.response.SubstituteAvailabilityResponse.ScheduledLessonItem;
import com.kltn.school_hrm.module.approval.entity.ApprovalAction;
import com.kltn.school_hrm.module.approval.entity.ApprovalRequest;
import com.kltn.school_hrm.module.approval.entity.ApprovalRequestStep;
import com.kltn.school_hrm.module.employee.entity.Employee;
import com.kltn.school_hrm.module.leave.entity.LeaveApproval;
import com.kltn.school_hrm.module.leave.entity.LeaveRequest;
import com.kltn.school_hrm.module.leave.entity.LeaveSubstituteAssignment;
import com.kltn.school_hrm.module.scheduling.entity.TimeSlot;
import com.kltn.school_hrm.module.scheduling.entity.TimetableEntry;
import com.kltn.school_hrm.module.scheduling.repository.TimetableEntryRepository;
import com.kltn.school_hrm.module.teaching.entity.TeachingAssignment;
import com.kltn.school_hrm.module.teaching.entity.TeachingLog;
import com.kltn.school_hrm.module.teaching.repository.TeachingAssignmentRepository;
import com.kltn.school_hrm.module.teaching.repository.TeachingLogRepository;
import com.kltn.school_hrm.shared.enums.Enums.AcademicStatus;
import com.kltn.school_hrm.shared.enums.Enums.ApprovalStatus;
import com.kltn.school_hrm.shared.enums.Enums.EmployeeStatus;
import com.kltn.school_hrm.shared.enums.Enums.LeaveCompensationType;
import com.kltn.school_hrm.shared.enums.Enums.RequestStatus;
import com.kltn.school_hrm.shared.enums.Enums.TeachingAssignmentStatus;
import com.kltn.school_hrm.shared.enums.Enums.TeachingLogType;
import com.kltn.school_hrm.shared.enums.Enums.TimetableStatus;
import com.kltn.school_hrm.shared.exception.custom.BusinessException;
import com.kltn.school_hrm.module.approval.repository.ApprovalActionRepository;
import com.kltn.school_hrm.module.approval.repository.ApprovalRequestRepository;
import com.kltn.school_hrm.module.approval.repository.ApprovalRequestStepRepository;
import com.kltn.school_hrm.module.employee.repository.EmployeeRepository;
import com.kltn.school_hrm.module.leave.repository.LeaveRequestRepository;
import com.kltn.school_hrm.module.leave.repository.LeaveSubstituteAssignmentRepository;
import com.kltn.school_hrm.module.leave.service.LeaveApprovalService;
import com.kltn.school_hrm.module.leave.service.LeaveRequestService;
import com.kltn.school_hrm.module.approval.service.ApprovalEngineService;
import com.kltn.school_hrm.shared.utils.LeaveDayCalculator;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = Exception.class)
public class LeaveRequestServiceImpl implements LeaveRequestService {

    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveSubstituteAssignmentRepository leaveSubstituteAssignmentRepository;
    private final EmployeeRepository employeeRepository;
    private final AcademicYearRepository academicYearRepository;
    private final SemesterRepository semesterRepository;
    private final TeachingAssignmentRepository teachingAssignmentRepository;
    private final TeachingLogRepository teachingLogRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final LeaveDayCalculator leaveDayCalculator;
    private final LeaveApprovalService leaveApprovalService;
    private final ApprovalEngineService approvalEngineService;
    private final ApprovalRequestRepository approvalRequestRepository;
    private final ApprovalRequestStepRepository approvalRequestStepRepository;
    private final ApprovalActionRepository approvalActionRepository;

    // Các trạng thái không cho phép tạo đơn nghỉ trùng lặp
    private static final List<RequestStatus> BLOCKING_STATUSES = List.of(
            RequestStatus.PENDING,
            RequestStatus.APPROVED);

    @Override
    @Transactional
    public LeaveResponse createLeaveRequest(LeaveCreateRequest request) {
        // Kiểm tra employee có tồn tại không
        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new BusinessException("Không tìm thấy nhân viên"));

        // Kiểm tra có đang working không
        if (employee.getStatus() != EmployeeStatus.WORKING) {
            throw new BusinessException("Nhân viên không đang làm việc");
        }

        // Kiểm tra ngày nghỉ có hợp lệ không
        if (request.getStartDate().isAfter(request.getEndDate())) {
            throw new BusinessException("Ngày bắt đầu không thể sau ngày kết thúc");
        }

        // Chặn không cho nghỉ qua năm
        if (request.getStartDate().getYear() != request.getEndDate().getYear()) {
            throw new BusinessException("Đơn nghỉ không thể kéo dài qua năm");
        }

        // Kiểm tra có đơn nghỉ trùng lặp không
        if (leaveRequestRepository.existsOverlap(
                request.getEmployeeId(),
                BLOCKING_STATUSES,
                request.getStartDate(),
                request.getEndDate())) {
            throw new BusinessException("Bạn đã có đơn nghỉ trùng lặp");
        }

        // Kiểm tra ngày nghỉ có rơi hoàn toàn vào kỳ nghỉ hè không
        validateNotInSummerBreak(request.getStartDate(), request.getEndDate());

        // Tính số ngày nghỉ
        BigDecimal leaveDays = leaveDayCalculator.calculate(request.getStartDate(), request.getEndDate());

        if (leaveDays == null || leaveDays.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Cần phải nghỉ ít nhất 1 ngày làm việc");
        }

        // Nghiệp vụ mới: Không có quỹ phép năm; bắt buộc phải có giáo viên dạy thay (từng tiết hoặc chung) hoặc lịch dạy bù hôm khác
        CompensationPlan plan = resolveAndValidateCompensation(employee, request, null);
        LeaveCompensationType compType = plan.compType();

        // Tạo đơn nghỉ
        LeaveRequest leaveRequest = LeaveRequest.builder()
                .employee(employee)
                .leaveType(request.getLeaveType())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .totalDays(leaveDays)
                .reason(request.getReason())
                .compensationType(compType)
                .substituteTeacher(plan.primarySubstitute())
                .makeupDate(compType == LeaveCompensationType.MAKEUP_OTHER_DAY ? request.getMakeupDate() : null)
                .makeupNote(compType == LeaveCompensationType.MAKEUP_OTHER_DAY ? request.getMakeupNote() : null)
                .status(RequestStatus.PENDING)
                .build();

        List<LeaveSubstituteAssignment> periodEntities = new ArrayList<>();
        for (LeaveSubstituteAssignment lsa : plan.periodAssignments()) {
            lsa.setLeaveRequest(leaveRequest);
            periodEntities.add(lsa);
        }
        leaveRequest.setSubstituteAssignments(periodEntities);

        leaveRequest = leaveRequestRepository.save(leaveRequest);

        // Khởi tạo quy trình phê duyệt tổng quát (Approval Engine)
        java.util.Map<String, Object> context = java.util.Map.of("totalDays", leaveDays);
        approvalEngineService.initiateRequest(
                "LEAVE_REQUEST",
                leaveRequest.getId(),
                "LR-" + leaveRequest.getId(),
                employee,
                context);

        // Giữ lại tạo dữ liệu tương thích cũ (nếu cần)
        try {
            leaveApprovalService.createApprovalSteps(leaveRequest);
        } catch (Exception e) {
            // Log nhưng không làm gián đoạn flow mới
        }

        return mapToResponse(leaveRequest);
    }


    @Override
    @Transactional
    public LeaveResponse updateLeaveRequest(Long id, LeaveCreateRequest request) {
        LeaveRequest leaveRequest = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đơn nghỉ"));

        if (leaveRequest.getStatus() != RequestStatus.PENDING) {
            throw new BusinessException("Chỉ có thể cập nhật đơn nghỉ đang ở trạng thái chờ duyệt");
        }

        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new BusinessException("Không tìm thấy nhân viên"));

        if (request.getStartDate().isAfter(request.getEndDate())) {
            throw new BusinessException("Ngày bắt đầu không thể sau ngày kết thúc");
        }

        if (request.getStartDate().getYear() != request.getEndDate().getYear()) {
            throw new BusinessException("Đơn nghỉ không thể kéo dài qua năm");
        }

        // Kiểm tra overlap ngoại trừ request hiện tại
        if (leaveRequestRepository.existsOverlapExcludingId(
                request.getEmployeeId(),
                id,
                BLOCKING_STATUSES,
                request.getStartDate(),
                request.getEndDate())) {
            throw new BusinessException("Bạn đã có đơn nghỉ trùng lặp trong khoảng thời gian này");
        }

        // Tính lại số ngày nghỉ mới
        BigDecimal newLeaveDays = leaveDayCalculator.calculate(request.getStartDate(), request.getEndDate());
        if (newLeaveDays == null || newLeaveDays.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Cần phải nghỉ ít nhất 1 ngày làm việc");
        }

        // Kiểm tra không rơi hoàn toàn vào kỳ nghỉ hè & bắt buộc phương án dạy bù
        validateNotInSummerBreak(request.getStartDate(), request.getEndDate());
        CompensationPlan plan = resolveAndValidateCompensation(employee, request, id);
        LeaveCompensationType compType = plan.compType();

        leaveRequest.setEmployee(employee);
        leaveRequest.setLeaveType(request.getLeaveType());
        leaveRequest.setStartDate(request.getStartDate());
        leaveRequest.setEndDate(request.getEndDate());
        leaveRequest.setTotalDays(newLeaveDays);
        leaveRequest.setReason(request.getReason());
        leaveRequest.setCompensationType(compType);

        if (leaveRequest.getSubstituteAssignments() == null) {
            leaveRequest.setSubstituteAssignments(new ArrayList<>());
        } else {
            leaveRequest.getSubstituteAssignments().clear();
        }

        if (compType == LeaveCompensationType.SUBSTITUTE) {
            leaveRequest.setSubstituteTeacher(plan.primarySubstitute());
            for (LeaveSubstituteAssignment lsa : plan.periodAssignments()) {
                lsa.setLeaveRequest(leaveRequest);
                leaveRequest.getSubstituteAssignments().add(lsa);
            }
            leaveRequest.setMakeupDate(null);
            leaveRequest.setMakeupNote(null);
        } else {
            leaveRequest.setSubstituteTeacher(null);
            leaveRequest.setMakeupDate(request.getMakeupDate());
            leaveRequest.setMakeupNote(request.getMakeupNote());
        }

        leaveRequest = leaveRequestRepository.save(leaveRequest);
        return mapToResponse(leaveRequest);
    }

    @Override
    public LeaveResponse getLeaveRequestById(Long id) {
        LeaveRequest leaveRequest = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đơn nghỉ"));
        return mapToResponse(leaveRequest);
    }

    @Override
    public List<LeaveResponse> getAllLeaveRequests() {
        return leaveRequestRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<LeaveResponse> getLeaveRequestsByEmployeeId(Long employeeId) {
        return leaveRequestRepository.findByEmployeeId(employeeId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public LeaveResponse approveLeaveRequest(Long id, LeaveDecisionRequest request) {
        LeaveRequest leaveRequest = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đơn nghỉ"));

        if (!RequestStatus.PENDING.equals(leaveRequest.getStatus())) {
            throw new BusinessException("Đơn nghỉ đã được xử lý hoặc không ở trạng thái chờ duyệt");
        }

        // 1. Thực hiện phê duyệt qua Generic Approval Engine
        ApprovalResult result = approvalEngineService.approve(
                "LEAVE_REQUEST",
                id,
                request.getApproverId(),
                request.getComment());

        // 2. Đồng bộ tương thích hệ thống cũ (nếu có)
        try {
            leaveApprovalService.approveCurrentStep(leaveRequest, request.getApproverId(), request.getComment());
        } catch (Exception e) {
            // Không làm gián đoạn luồng mới
        }

        // 3. Xử lý nghiệp vụ khi đơn nghỉ được phê duyệt hoàn toàn
        if (result.isFullyApproved()) {
            leaveRequest.setStatus(RequestStatus.APPROVED);
            // Tự động ghi nhận nhật ký dạy thay (SUBSTITUTE) hoặc dạy bù (MAKEUP) dựa trên TKB đã import
            recordCompensationTeachingLogs(leaveRequest);
        }

        leaveRequest = leaveRequestRepository.save(leaveRequest);
        return mapToResponse(leaveRequest);
    }

    @Override
    @Transactional
    public LeaveResponse rejectLeaveRequest(Long id, LeaveDecisionRequest request) {
        LeaveRequest leaveRequest = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đơn nghỉ"));

        // Guard: Chỉ cho phép từ chối đơn đang ở trạng thái PENDING
        if (!RequestStatus.PENDING.equals(leaveRequest.getStatus())) {
            throw new BusinessException("Đơn nghỉ đã được xử lý hoặc không ở trạng thái chờ duyệt");
        }

        // 1. Thực hiện từ chối qua Generic Approval Engine
        approvalEngineService.reject(
                "LEAVE_REQUEST",
                id,
                request.getApproverId(),
                request.getComment());

        // 2. Đồng bộ tương thích hệ thống cũ (nếu có)
        try {
            leaveApprovalService.rejectCurrentStep(leaveRequest, request.getApproverId(), request.getComment());
        } catch (Exception e) {
            // Không làm gián đoạn luồng mới
        }

        // 3. Cập nhật trạng thái từ chối (không hoàn trả quỹ phép vì đã bỏ cơ chế quỹ phép)
        leaveRequest.setStatus(RequestStatus.REJECTED);

        leaveRequest = leaveRequestRepository.save(leaveRequest);
        return mapToResponse(leaveRequest);
    }


    @Override
    public List<LeaveResponse> getOverdueLeaveRequests() {
        LocalDateTime now = LocalDateTime.now();

        return leaveRequestRepository.findByStatus(RequestStatus.PENDING).stream()
                .filter(req -> isOverdue(req, now))
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public List<LeaveResponse> processOverdueLeaveRequests() {
        LocalDateTime now = LocalDateTime.now();
        List<LeaveRequest> pendingRequests = leaveRequestRepository.findByStatus(RequestStatus.PENDING);
        List<LeaveRequest> overdueRequests = new ArrayList<>();

        for (LeaveRequest req : pendingRequests) {
            if (isOverdue(req, now)) {
                req.setStatus(RequestStatus.OVERDUE);

                // 1. Hủy trên Generic Approval Engine
                try {
                    approvalEngineService.cancel(
                            "LEAVE_REQUEST",
                            req.getId(),
                            null,
                            "Tự động hủy do quá hạn thời gian chờ phê duyệt");
                } catch (Exception e) {
                    // Log nếu đã được xử lý hoặc chưa khởi tạo approval request
                }

                // 2. Hủy các bước phê duyệt legacy (nếu có)
                if (req.getApprovals() != null) {
                    for (LeaveApproval approval : req.getApprovals()) {
                        if (approval.getStatus() == ApprovalStatus.PENDING) {
                            approval.setStatus(ApprovalStatus.REJECTED);
                            approval.setComment("Tự động từ chối do quá hạn phê duyệt");
                            approval.setApprovedAt(now);
                        }
                    }
                }

                // 3. Lưu trạng thái quá hạn (không sử dụng quỹ phép)
                overdueRequests.add(leaveRequestRepository.save(req));
            }
        }

        return overdueRequests.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private void validateNotInSummerBreak(LocalDate startDate, LocalDate endDate) {
        Optional<AcademicYear> activeYearOpt = academicYearRepository.findFirstByStatus(AcademicStatus.ACTIVE);
        if (activeYearOpt.isPresent()) {
            AcademicYear year = activeYearOpt.get();
            LocalDate summerStart = year.getEffectiveSummerBreakStart();
            LocalDate summerEnd = year.getEffectiveSummerBreakEnd();
            if (!startDate.isBefore(summerStart) && !endDate.isAfter(summerEnd)) {
                throw new BusinessException(String.format(
                        "Khoảng thời gian %s - %s nằm trong kỳ nghỉ hè (%s đến %s) của năm học %s, giáo viên không cần tạo đơn xin nghỉ dạy.",
                        startDate, endDate, summerStart, summerEnd, year.getName()));
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public SubstituteAvailabilityResponse getSubstituteAvailability(
            Long requesterId, LocalDate startDate, LocalDate endDate) {
        Employee requester = employeeRepository.findById(requesterId)
                .orElseThrow(() -> new BusinessException("Không tìm thấy nhân viên xin nghỉ"));
        return buildSubstituteAvailability(requester, startDate, endDate, null);
    }

    private static final DateTimeFormatter VI_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private String getVietnameseDayLabel(int dayOfWeek) {
        return switch (dayOfWeek) {
            case 1 -> "Thứ 2";
            case 2 -> "Thứ 3";
            case 3 -> "Thứ 4";
            case 4 -> "Thứ 5";
            case 5 -> "Thứ 6";
            case 6 -> "Thứ 7";
            case 7 -> "Chủ nhật";
            default -> "Thứ " + dayOfWeek;
        };
    }

    private Semester resolveTargetSemester(LocalDate referenceDate) {
        List<Semester> semesters = semesterRepository.findAll();
        if (semesters.isEmpty()) {
            return null;
        }
        if (referenceDate != null) {
            Optional<Semester> matchedByDate = semesters.stream()
                    .filter(s -> s.getStartDate() != null && s.getEndDate() != null
                            && !referenceDate.isBefore(s.getStartDate())
                            && !referenceDate.isAfter(s.getEndDate()))
                    .findFirst();
            if (matchedByDate.isPresent()) {
                return matchedByDate.get();
            }
        }
        return semesters.stream()
                .filter(s -> s.getStatus() == AcademicStatus.ACTIVE)
                .findFirst()
                .orElse(semesters.get(0));
    }

    private Map<Long, Map<Integer, List<PeriodBrief>>> loadWeeklyScheduleByTeacher(Semester semester) {
        Map<Long, Map<Integer, List<PeriodBrief>>> weeklyMap = new HashMap<>();
        if (semester == null) {
            return weeklyMap;
        }

        List<TimetableEntry> entries = timetableEntryRepository
                .findEntriesBySemesterAndStatus(semester.getId(), TimetableStatus.PUBLISHED);
        if (entries.isEmpty()) {
            entries = timetableEntryRepository.findEntriesBySemesterAndStatus(semester.getId(), TimetableStatus.DRAFT);
        }

        for (TimetableEntry entry : entries) {
            TeachingAssignment ta = entry.getTeachingAssignment();
            TimeSlot slot = entry.getTimeSlot();
            Integer dow = entry.getDayOfWeek();
            if (ta == null || slot == null || dow == null) {
                continue;
            }

            Employee assignedTeacher = entry.getSubstituteTeacher() != null
                    ? entry.getSubstituteTeacher()
                    : ta.getTeacher();
            if (assignedTeacher == null) {
                continue;
            }

            String slotRange = (slot.getStartTime() != null && slot.getEndTime() != null)
                    ? (slot.getStartTime() + " - " + slot.getEndTime())
                    : "";
            PeriodBrief brief = PeriodBrief.builder()
                    .timeSlotId(slot.getId())
                    .periodNumber(slot.getPeriodNumber())
                    .session(slot.getSession())
                    .timeSlotRange(slotRange)
                    .schoolClassName(ta.getSchoolClass() != null ? ta.getSchoolClass().getName() : "")
                    .subjectName(ta.getSubjectName())
                    .teachingAssignmentId(ta.getId())
                    .build();

            weeklyMap.computeIfAbsent(assignedTeacher.getId(), k -> new HashMap<>())
                    .computeIfAbsent(dow, k -> new ArrayList<>())
                    .add(brief);
        }

        // Sắp xếp các tiết trong ngày theo thứ tự tiết học tăng dần
        weeklyMap.values().forEach(dayMap ->
                dayMap.values().forEach(list ->
                        list.sort(Comparator.comparing(PeriodBrief::getPeriodNumber,
                                Comparator.nullsLast(Comparator.naturalOrder())))));
        return weeklyMap;
    }

    private SubstituteAvailabilityResponse buildSubstituteAvailability(
            Employee requester, LocalDate startDate, LocalDate endDate, Long excludeLeaveId) {

        Department dept = requester.getDepartment();
        Semester targetSemester = resolveTargetSemester(startDate);
        Map<Long, Map<Integer, List<PeriodBrief>>> weeklyMap = loadWeeklyScheduleByTeacher(targetSemester);

        List<Employee> colleagues = (dept != null)
                ? employeeRepository.findColleaguesByDepartmentAndStatus(
                        dept.getId(), EmployeeStatus.WORKING, requester.getId())
                : Collections.emptyList();

        boolean hasValidRange = startDate != null && endDate != null && !startDate.isAfter(endDate);
        LocalDate effectiveEnd = hasValidRange && startDate.plusDays(90).isBefore(endDate)
                ? startDate.plusDays(90)
                : endDate;

        Map<Integer, List<PeriodBrief>> requesterWeek = weeklyMap.getOrDefault(requester.getId(), Collections.emptyMap());
        List<ScheduledLessonItem> requesterLessonsInRange = new ArrayList<>();

        if (hasValidRange) {
            for (LocalDate d = startDate; !d.isAfter(effectiveEnd); d = d.plusDays(1)) {
                int dow = d.getDayOfWeek().getValue();
                for (PeriodBrief p : requesterWeek.getOrDefault(dow, Collections.emptyList())) {
                    requesterLessonsInRange.add(ScheduledLessonItem.builder()
                            .date(d)
                            .dayOfWeek(dow)
                            .timeSlotId(p.getTimeSlotId())
                            .periodNumber(p.getPeriodNumber())
                            .session(p.getSession())
                            .timeSlotRange(p.getTimeSlotRange())
                            .schoolClassName(p.getSchoolClassName())
                            .subjectName(p.getSubjectName())
                            .teachingAssignmentId(p.getTeachingAssignmentId())
                            .candidateStatuses(new ArrayList<>())
                            .build());
                }
            }
        }

        List<LeaveRequest> overlappingLeaves = hasValidRange
                ? leaveRequestRepository.findActiveOverlappingRange(
                        BLOCKING_STATUSES, startDate, effectiveEnd, excludeLeaveId)
                : Collections.emptyList();

        List<LeaveSubstituteAssignment> overlappingPeriodSubs = (hasValidRange && leaveSubstituteAssignmentRepository != null)
                ? leaveSubstituteAssignmentRepository.findActiveInDateRange(
                        BLOCKING_STATUSES, startDate, effectiveEnd, excludeLeaveId)
                : Collections.emptyList();
        if (overlappingPeriodSubs == null) {
            overlappingPeriodSubs = Collections.emptyList();
        }
        Set<Long> leaveIdsWithExplicitPeriodSubs = overlappingPeriodSubs.stream()
                .map(lsa -> lsa.getLeaveRequest() != null ? lsa.getLeaveRequest().getId() : null)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        // Map trạng thái rảnh/bận của từng ứng viên theo từng tiết cụ thể: key = "date|slotKey"
        Map<String, List<LessonCandidateStatus>> lessonCandidateMap = new HashMap<>();

        List<CandidateAvailability> candidateDtos = new ArrayList<>();
        for (Employee cand : colleagues) {
            Map<Integer, List<PeriodBrief>> rawCandWeek = weeklyMap.getOrDefault(cand.getId(), Collections.emptyMap());
            Map<Integer, List<PeriodBrief>> normalizedWeek = new LinkedHashMap<>();
            List<Integer> freeDays = new ArrayList<>();
            int totalWeeklyPeriods = 0;

            for (int dow = 1; dow <= 6; dow++) {
                List<PeriodBrief> dayPeriods = rawCandWeek.getOrDefault(dow, Collections.emptyList());
                normalizedWeek.put(dow, dayPeriods);
                totalWeeklyPeriods += dayPeriods.size();
                if (dayPeriods.isEmpty()) {
                    freeDays.add(dow);
                }
            }

            boolean eligible = true;
            String availabilityStatus = "WEEKLY_VIEW";
            List<String> conflicts = new ArrayList<>();
            List<CandidateDateStatus> dateStatuses = new ArrayList<>();

            if (hasValidRange) {
                boolean hasOnLeave = false;
                boolean hasTimetableConflict = false;
                boolean allTargetDaysCompletelyFree = true;

                for (LocalDate d = startDate; !d.isAfter(effectiveEnd); d = d.plusDays(1)) {
                    int dow = d.getDayOfWeek().getValue();
                    List<PeriodBrief> neededOnDate = requesterWeek.getOrDefault(dow, Collections.emptyList());
                    if (dow == 7 && neededOnDate.isEmpty()) {
                        continue;
                    }

                    final LocalDate currentDate = d;
                    Optional<LeaveRequest> candOwnLeave = overlappingLeaves.stream()
                            .filter(lr -> lr.getEmployee() != null
                                    && lr.getEmployee().getId().equals(cand.getId())
                                    && !currentDate.isBefore(lr.getStartDate())
                                    && !currentDate.isAfter(lr.getEndDate()))
                            .findFirst();

                    // Gom toàn bộ tiết bận của ứng viên trong ngày d (TKB chính khóa + tiết đã nhận dạy thay đơn khác)
                    Map<String, PeriodBrief> busyBySlotKey = new LinkedHashMap<>();
                    for (PeriodBrief pb : rawCandWeek.getOrDefault(dow, Collections.emptyList())) {
                        busyBySlotKey.put(slotKey(pb), pb);
                    }
                    // 1) Các tiết dạy thay theo bảng phân công từng tiết (LeaveSubstituteAssignment)
                    for (LeaveSubstituteAssignment lsa : overlappingPeriodSubs) {
                        if (lsa.getSubstituteTeacher() != null
                                && lsa.getSubstituteTeacher().getId().equals(cand.getId())
                                && currentDate.equals(lsa.getTeachingDate())) {
                            PeriodBrief sp = PeriodBrief.builder()
                                    .timeSlotId(lsa.getTimeSlotId())
                                    .periodNumber(lsa.getPeriodNumber())
                                    .timeSlotRange(lsa.getTimeSlotRange())
                                    .schoolClassName((lsa.getSchoolClassName() != null ? lsa.getSchoolClassName() : "") + " (đã nhận dạy thay)")
                                    .subjectName(lsa.getSubjectName())
                                    .build();
                            busyBySlotKey.putIfAbsent(slotKey(sp), sp);
                        }
                    }
                    // 2) Tương thích ngược với các đơn nghỉ cũ chỉ lưu 1 substituteTeacher toàn đơn
                    for (LeaveRequest otherLeave : overlappingLeaves) {
                        if (!leaveIdsWithExplicitPeriodSubs.contains(otherLeave.getId())
                                && otherLeave.getCompensationType() == LeaveCompensationType.SUBSTITUTE
                                && otherLeave.getSubstituteTeacher() != null
                                && otherLeave.getSubstituteTeacher().getId().equals(cand.getId())
                                && !currentDate.isBefore(otherLeave.getStartDate())
                                && !currentDate.isAfter(otherLeave.getEndDate())
                                && otherLeave.getEmployee() != null) {
                            List<PeriodBrief> subPeriods = weeklyMap
                                    .getOrDefault(otherLeave.getEmployee().getId(), Collections.emptyMap())
                                    .getOrDefault(dow, Collections.emptyList());
                            for (PeriodBrief sp : subPeriods) {
                                busyBySlotKey.putIfAbsent(slotKey(sp), PeriodBrief.builder()
                                        .timeSlotId(sp.getTimeSlotId())
                                        .periodNumber(sp.getPeriodNumber())
                                        .session(sp.getSession())
                                        .timeSlotRange(sp.getTimeSlotRange())
                                        .schoolClassName(sp.getSchoolClassName() + " (dạy thay)")
                                        .subjectName(sp.getSubjectName())
                                        .build());
                            }
                        }
                    }

                    List<Integer> busyPeriodNums = busyBySlotKey.values().stream()
                            .map(PeriodBrief::getPeriodNumber)
                            .filter(Objects::nonNull)
                            .sorted()
                            .distinct()
                            .collect(Collectors.toList());
                    List<Integer> neededPeriodNums = neededOnDate.stream()
                            .map(PeriodBrief::getPeriodNumber)
                            .filter(Objects::nonNull)
                            .sorted()
                            .distinct()
                            .collect(Collectors.toList());

                    // Ghi nhận trạng thái khả dụng chi tiết cho TỪNG TIẾT cần dạy thay trong ngày d
                    for (PeriodBrief needed : neededOnDate) {
                        String lessonKey = d + "|" + slotKey(needed);
                        boolean slotAvailable;
                        String slotReason;
                        if (candOwnLeave.isPresent()) {
                            slotAvailable = false;
                            slotReason = "Đang có đơn nghỉ phép (" + (candOwnLeave.get().getStatus() == RequestStatus.APPROVED ? "Đã duyệt" : "Chờ duyệt") + ")";
                        } else {
                            PeriodBrief matchedBusy = busyBySlotKey.get(slotKey(needed));
                            if (matchedBusy != null) {
                                slotAvailable = false;
                                slotReason = (matchedBusy.getSchoolClassName() != null && !matchedBusy.getSchoolClassName().isBlank())
                                        ? "Bận dạy lớp " + matchedBusy.getSchoolClassName()
                                        : "Trùng lịch dạy";
                            } else {
                                slotAvailable = true;
                                slotReason = busyPeriodNums.isEmpty()
                                        ? "Rảnh cả ngày"
                                        : ("Trống Tiết " + (needed.getPeriodNumber() != null ? needed.getPeriodNumber() : "?"));
                            }
                        }
                        lessonCandidateMap.computeIfAbsent(lessonKey, k -> new ArrayList<>())
                                .add(LessonCandidateStatus.builder()
                                        .employeeId(cand.getId())
                                        .employeeCode(cand.getEmployeeCode())
                                        .fullName(cand.getFullName())
                                        .positionName(cand.getPosition() != null ? cand.getPosition().getName() : "")
                                        .available(slotAvailable)
                                        .reason(slotReason)
                                        .build());
                    }

                    if (candOwnLeave.isPresent()) {
                        hasOnLeave = true;
                        conflicts.add(String.format("%s (%s): Đang có đơn nghỉ phép (%s)",
                                getVietnameseDayLabel(dow), d.format(VI_DATE_FMT),
                                candOwnLeave.get().getStatus() == RequestStatus.APPROVED ? "Đã duyệt" : "Chờ duyệt"));
                        dateStatuses.add(CandidateDateStatus.builder()
                                .date(d)
                                .dayOfWeek(dow)
                                .status("ON_LEAVE")
                                .busyPeriods(busyPeriodNums)
                                .neededPeriods(neededPeriodNums)
                                .conflictPeriods(neededPeriodNums)
                                .build());
                        continue;
                    }

                    List<Integer> conflictPeriodNums = new ArrayList<>();
                    for (PeriodBrief needed : neededOnDate) {
                        PeriodBrief matchedBusy = busyBySlotKey.get(slotKey(needed));
                        if (matchedBusy != null) {
                            hasTimetableConflict = true;
                            if (needed.getPeriodNumber() != null) {
                                conflictPeriodNums.add(needed.getPeriodNumber());
                            }
                            String classInfo = (matchedBusy.getSchoolClassName() != null && !matchedBusy.getSchoolClassName().isBlank())
                                    ? "đang dạy lớp " + matchedBusy.getSchoolClassName()
                                    : "đã có lịch dạy";
                            conflicts.add(String.format("%s (%s): Trùng Tiết %s (%s)",
                                    getVietnameseDayLabel(dow),
                                    d.format(VI_DATE_FMT),
                                    needed.getPeriodNumber() != null ? needed.getPeriodNumber() : "?",
                                    classInfo));
                        }
                    }

                    String dayStatus;
                    if (!conflictPeriodNums.isEmpty()) {
                        dayStatus = "CONFLICT";
                        allTargetDaysCompletelyFree = false;
                    } else if (neededOnDate.isEmpty()) {
                        dayStatus = busyPeriodNums.isEmpty() ? "FREE_ALL_DAY" : "NO_CLASS_NEEDED";
                    } else if (busyPeriodNums.isEmpty()) {
                        dayStatus = "FREE_ALL_DAY";
                    } else {
                        dayStatus = "FREE_NEEDED_PERIODS";
                        allTargetDaysCompletelyFree = false;
                    }

                    dateStatuses.add(CandidateDateStatus.builder()
                            .date(d)
                            .dayOfWeek(dow)
                            .status(dayStatus)
                            .busyPeriods(busyPeriodNums)
                            .neededPeriods(neededPeriodNums)
                            .conflictPeriods(conflictPeriodNums)
                            .build());
                }

                if (hasOnLeave) {
                    eligible = false;
                    availabilityStatus = "ON_LEAVE";
                } else if (hasTimetableConflict) {
                    eligible = false;
                    availabilityStatus = "CONFLICT_TIMETABLE";
                } else {
                    eligible = true;
                    availabilityStatus = allTargetDaysCompletelyFree
                            ? "FREE_ON_TARGET_DAYS"
                            : "AVAILABLE_NO_CONFLICT";
                }
            }

            // Khử trùng lặp thông báo xung đột nếu có
            Set<String> uniqueConflicts = new LinkedHashSet<>(conflicts);

            candidateDtos.add(CandidateAvailability.builder()
                    .employeeId(cand.getId())
                    .employeeCode(cand.getEmployeeCode())
                    .fullName(cand.getFullName())
                    .positionName(cand.getPosition() != null ? cand.getPosition().getName() : "")
                    .totalWeeklyPeriods(totalWeeklyPeriods)
                    .freeDaysOfWeek(freeDays)
                    .weeklySchedule(normalizedWeek)
                    .eligible(eligible)
                    .availabilityStatus(availabilityStatus)
                    .conflicts(new ArrayList<>(uniqueConflicts))
                    .dateStatuses(dateStatuses)
                    .build());
        }

        // Gắn danh sách ứng viên khả dụng cho từng tiết nghỉ (ưu tiên GV rảnh lên đầu)
        for (ScheduledLessonItem lesson : requesterLessonsInRange) {
            String lessonKey = lesson.getDate() + "|" + slotKey(lesson.getTimeSlotId(), lesson.getPeriodNumber());
            List<LessonCandidateStatus> statuses = lessonCandidateMap.getOrDefault(lessonKey, new ArrayList<>());
            statuses.sort(Comparator.comparing(LessonCandidateStatus::isAvailable).reversed()
                    .thenComparing(s -> "Rảnh cả ngày".equals(s.getReason()) ? 0 : 1)
                    .thenComparing(LessonCandidateStatus::getFullName, Comparator.nullsLast(Comparator.naturalOrder())));
            lesson.setCandidateStatuses(statuses);
        }

        // Ưu tiên giáo viên đủ điều kiện, rảnh toàn bộ ngày cần dạy và ít tiết tuần hơn lên đầu
        candidateDtos.sort(Comparator
                .comparing(CandidateAvailability::isEligible).reversed()
                .thenComparing(c -> "FREE_ON_TARGET_DAYS".equals(c.getAvailabilityStatus()) ? 0 : 1)
                .thenComparing((CandidateAvailability c) -> c.getFreeDaysOfWeek().size(), Comparator.reverseOrder())
                .thenComparingInt(CandidateAvailability::getTotalWeeklyPeriods));

        return SubstituteAvailabilityResponse.builder()
                .requesterId(requester.getId())
                .requesterName(requester.getFullName())
                .requesterCode(requester.getEmployeeCode())
                .departmentId(dept != null ? dept.getId() : null)
                .departmentName(dept != null ? dept.getName() : "Chưa phân bổ Khoa / Bộ môn")
                .semesterId(targetSemester != null ? targetSemester.getId() : null)
                .semesterName(targetSemester != null ? targetSemester.getName() : null)
                .startDate(startDate)
                .endDate(endDate)
                .requesterLessonsInRange(requesterLessonsInRange)
                .candidates(candidateDtos)
                .build();
    }

    private String slotKey(PeriodBrief brief) {
        return slotKey(brief.getTimeSlotId(), brief.getPeriodNumber());
    }

    private String slotKey(Long timeSlotId, Integer periodNumber) {
        if (timeSlotId != null) {
            return "SLOT_" + timeSlotId;
        }
        return "PERIOD_" + (periodNumber != null ? periodNumber : 0);
    }

    private record CompensationPlan(
            LeaveCompensationType compType,
            Employee primarySubstitute,
            List<LeaveSubstituteAssignment> periodAssignments) {
    }

    private CompensationPlan resolveAndValidateCompensation(
            Employee employee, LeaveCreateRequest request, Long excludeLeaveId) {
        boolean hasPerPeriodSubs = request.getSubstituteAssignments() != null
                && !request.getSubstituteAssignments().isEmpty();

        LeaveCompensationType compType = request.getCompensationType();
        if (compType == null) {
            if (request.getSubstituteTeacherId() != null || hasPerPeriodSubs) {
                compType = LeaveCompensationType.SUBSTITUTE;
            } else if (request.getMakeupDate() != null) {
                compType = LeaveCompensationType.MAKEUP_OTHER_DAY;
            } else {
                throw new BusinessException(
                        "Hệ thống không có quỹ nghỉ phép: khi nghỉ bắt buộc phải chọn phương án có giáo viên dạy thay (SUBSTITUTE) hoặc dạy bù hôm khác (MAKEUP_OTHER_DAY).");
            }
        }

        if (compType == LeaveCompensationType.SUBSTITUTE) {
            SubstituteAvailabilityResponse availability = buildSubstituteAvailability(
                    employee, request.getStartDate(), request.getEndDate(), excludeLeaveId);
            List<ScheduledLessonItem> lessonsInRange = availability.getRequesterLessonsInRange() != null
                    ? availability.getRequesterLessonsInRange()
                    : Collections.emptyList();

            // Chế độ phân công dạy thay theo TỪNG TIẾT
            if (hasPerPeriodSubs) {
                Map<String, ScheduledLessonItem> lessonByKey = new LinkedHashMap<>();
                for (ScheduledLessonItem lesson : lessonsInRange) {
                    lessonByKey.put(lesson.getDate() + "|" + slotKey(lesson.getTimeSlotId(), lesson.getPeriodNumber()), lesson);
                }

                Set<String> assignedKeys = new LinkedHashSet<>();
                List<LeaveSubstituteAssignment> resolvedEntities = new ArrayList<>();
                Employee primarySub = null;

                for (SubstitutePeriodItem item : request.getSubstituteAssignments()) {
                    if (item.getTeachingDate() == null || (item.getTimeSlotId() == null && item.getPeriodNumber() == null)) {
                        throw new BusinessException("Thiếu thông tin ngày dạy hoặc tiết học trong danh sách dạy thay theo tiết.");
                    }
                    if (item.getSubstituteTeacherId() == null) {
                        throw new BusinessException("Vui lòng chọn giáo viên dạy thay cho tất cả các tiết nghỉ (ngày "
                                + item.getTeachingDate().format(VI_DATE_FMT) + ").");
                    }
                    String key = item.getTeachingDate() + "|" + slotKey(item.getTimeSlotId(), item.getPeriodNumber());
                    if (!assignedKeys.add(key)) {
                        throw new BusinessException("Bị trùng phân công dạy thay cho cùng một tiết vào ngày "
                                + item.getTeachingDate().format(VI_DATE_FMT) + ".");
                    }

                    Employee sub = validateSameDepartmentWorkingSubstitute(employee, item.getSubstituteTeacherId());
                    ScheduledLessonItem matchedLesson = lessonByKey.get(key);
                    if (matchedLesson == null && !lessonsInRange.isEmpty()) {
                        throw new BusinessException("Tiết học ngày " + item.getTeachingDate().format(VI_DATE_FMT)
                                + " (Tiết " + item.getPeriodNumber() + ") không nằm trong thời khóa biểu giảng dạy của giáo viên xin nghỉ.");
                    }

                    // Kiểm tra xung đột lịch chính xác tại đúng tiết này
                    if (matchedLesson != null && matchedLesson.getCandidateStatuses() != null) {
                        Optional<LessonCandidateStatus> statusOpt = matchedLesson.getCandidateStatuses().stream()
                                .filter(cs -> cs.getEmployeeId().equals(sub.getId()))
                                .findFirst();
                        if (statusOpt.isPresent() && !statusOpt.get().isAvailable()) {
                            throw new BusinessException(String.format(
                                    "Giáo viên %s không thể dạy thay ngày %s Tiết %s (%s): %s.",
                                    sub.getFullName(),
                                    matchedLesson.getDate().format(VI_DATE_FMT),
                                    matchedLesson.getPeriodNumber() != null ? matchedLesson.getPeriodNumber() : "?",
                                    matchedLesson.getSchoolClassName() != null ? matchedLesson.getSchoolClassName() : "",
                                    statusOpt.get().getReason()));
                        }
                    }

                    if (primarySub == null) {
                        primarySub = sub;
                    }

                    resolvedEntities.add(LeaveSubstituteAssignment.builder()
                            .teachingDate(item.getTeachingDate())
                            .dayOfWeek(matchedLesson != null ? matchedLesson.getDayOfWeek() : item.getTeachingDate().getDayOfWeek().getValue())
                            .timeSlotId(matchedLesson != null && matchedLesson.getTimeSlotId() != null ? matchedLesson.getTimeSlotId() : item.getTimeSlotId())
                            .periodNumber(matchedLesson != null ? matchedLesson.getPeriodNumber() : item.getPeriodNumber())
                            .timeSlotRange(matchedLesson != null ? matchedLesson.getTimeSlotRange() : null)
                            .schoolClassName(matchedLesson != null ? matchedLesson.getSchoolClassName() : null)
                            .subjectName(matchedLesson != null ? matchedLesson.getSubjectName() : null)
                            .teachingAssignmentId(matchedLesson != null ? matchedLesson.getTeachingAssignmentId() : item.getTeachingAssignmentId())
                            .substituteTeacher(sub)
                            .build());
                }

                // Bắt buộc tất cả các tiết nghỉ trong TKB đều phải có người dạy thay
                for (Map.Entry<String, ScheduledLessonItem> entry : lessonByKey.entrySet()) {
                    if (!assignedKeys.contains(entry.getKey())) {
                        ScheduledLessonItem missing = entry.getValue();
                        throw new BusinessException(String.format(
                                "Chưa chọn giáo viên dạy thay cho tiết %s ngày %s (Lớp %s - %s).",
                                missing.getPeriodNumber() != null ? missing.getPeriodNumber() : "?",
                                missing.getDate().format(VI_DATE_FMT),
                                missing.getSchoolClassName() != null ? missing.getSchoolClassName() : "",
                                missing.getSubjectName() != null ? missing.getSubjectName() : ""));
                    }
                }

                return new CompensationPlan(compType, primarySub, resolvedEntities);
            }

            // Chế độ chọn 1 giáo viên dạy thay chung cho toàn bộ khoảng ngày nghỉ
            if (request.getSubstituteTeacherId() == null) {
                throw new BusinessException("Vui lòng chọn giáo viên dạy thay / dạy bù.");
            }
            Employee sub = validateSameDepartmentWorkingSubstitute(employee, request.getSubstituteTeacherId());

            Optional<CandidateAvailability> matchedCand = availability.getCandidates().stream()
                    .filter(c -> c.getEmployeeId().equals(sub.getId()))
                    .findFirst();
            if (matchedCand.isPresent() && !matchedCand.get().isEligible()) {
                String detail = matchedCand.get().getConflicts().isEmpty()
                        ? "Trùng lịch công tác"
                        : String.join("; ", matchedCand.get().getConflicts());
                throw new BusinessException(
                        "Giáo viên " + sub.getFullName() + " không thể dạy thay do xung đột lịch: " + detail);
            }

            List<LeaveSubstituteAssignment> autoPeriodSubs = new ArrayList<>();
            for (ScheduledLessonItem lesson : lessonsInRange) {
                if (lesson.getTimeSlotId() != null) {
                    autoPeriodSubs.add(LeaveSubstituteAssignment.builder()
                            .teachingDate(lesson.getDate())
                            .dayOfWeek(lesson.getDayOfWeek())
                            .timeSlotId(lesson.getTimeSlotId())
                            .periodNumber(lesson.getPeriodNumber())
                            .timeSlotRange(lesson.getTimeSlotRange())
                            .schoolClassName(lesson.getSchoolClassName())
                            .subjectName(lesson.getSubjectName())
                            .teachingAssignmentId(lesson.getTeachingAssignmentId())
                            .substituteTeacher(sub)
                            .build());
                }
            }
            return new CompensationPlan(compType, sub, autoPeriodSubs);
        } else if (compType == LeaveCompensationType.MAKEUP_OTHER_DAY) {
            if (request.getMakeupDate() == null) {
                throw new BusinessException("Vui lòng chọn ngày dạy bù khi chọn phương án dạy bù hôm khác.");
            }
            if (!request.getMakeupDate().isBefore(request.getStartDate())
                    && !request.getMakeupDate().isAfter(request.getEndDate())) {
                throw new BusinessException("Ngày dạy bù phải nằm ngoài khoảng thời gian xin nghỉ.");
            }
            Optional<AcademicYear> activeYearOpt = academicYearRepository.findFirstByStatus(AcademicStatus.ACTIVE);
            if (activeYearOpt.isPresent()) {
                AcademicYear year = activeYearOpt.get();
                if (!request.getMakeupDate().isBefore(year.getEffectiveSummerBreakStart())
                        && !request.getMakeupDate().isAfter(year.getEffectiveSummerBreakEnd())) {
                    throw new BusinessException("Ngày dạy bù không được nằm trong kỳ nghỉ hè của nhà trường.");
                }
            }
        }
        return new CompensationPlan(compType, null, Collections.emptyList());
    }

    private Employee validateSameDepartmentWorkingSubstitute(Employee requester, Long substituteTeacherId) {
        if (substituteTeacherId.equals(requester.getId())) {
            throw new BusinessException("Giáo viên dạy thay không được trùng với người xin nghỉ.");
        }
        Employee sub = employeeRepository.findById(substituteTeacherId)
                .orElseThrow(() -> new BusinessException("Không tìm thấy giáo viên dạy thay."));
        if (sub.getStatus() != EmployeeStatus.WORKING) {
            throw new BusinessException("Giáo viên dạy thay " + sub.getFullName() + " hiện không ở trạng thái đang làm việc.");
        }
        if (requester.getDepartment() == null || sub.getDepartment() == null
                || !requester.getDepartment().getId().equals(sub.getDepartment().getId())) {
            String reqDeptName = requester.getDepartment() != null ? requester.getDepartment().getName() : "N/A";
            throw new BusinessException(
                    "Giáo viên dạy thay " + sub.getFullName() + " bắt buộc phải thuộc cùng Khoa / Bộ môn (" + reqDeptName + ").");
        }
        return sub;
    }

    /**
     * Khi đơn nghỉ được duyệt: dựa vào TKB đã import (TimetableEntry) để tạo TeachingLog
     * cho giáo viên dạy thay (SUBSTITUTE -> được thưởng dạy thêm) hoặc giáo viên tự dạy bù (MAKEUP).
     */
    private void recordCompensationTeachingLogs(LeaveRequest leaveRequest) {
        if (leaveRequest.getCompensationType() == null) {
            return;
        }
        Employee requestingTeacher = leaveRequest.getEmployee();
        List<TeachingAssignment> assignments = teachingAssignmentRepository
                .findByTeacherIdAndStatus(requestingTeacher.getId(), TeachingAssignmentStatus.ACTIVE);
        if (assignments.isEmpty()) {
            return;
        }

        // Nếu đơn có phân công dạy thay chi tiết theo từng tiết -> ghi nhận TeachingLog chính xác cho từng GV dạy thay
        if (leaveRequest.getCompensationType() == LeaveCompensationType.SUBSTITUTE
                && leaveRequest.getSubstituteAssignments() != null
                && !leaveRequest.getSubstituteAssignments().isEmpty()) {
            Map<Long, TeachingAssignment> assignmentById = assignments.stream()
                    .collect(Collectors.toMap(TeachingAssignment::getId, a -> a, (a, b) -> a));
            Map<String, List<LeaveSubstituteAssignment>> grouped = new LinkedHashMap<>();
            for (LeaveSubstituteAssignment lsa : leaveRequest.getSubstituteAssignments()) {
                if (lsa.getSubstituteTeacher() == null) continue;
                Long taId = lsa.getTeachingAssignmentId() != null ? lsa.getTeachingAssignmentId() : assignments.get(0).getId();
                String key = lsa.getSubstituteTeacher().getId() + "|" + taId + "|" + lsa.getTeachingDate();
                grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(lsa);
            }
            for (List<LeaveSubstituteAssignment> group : grouped.values()) {
                LeaveSubstituteAssignment first = group.get(0);
                TeachingAssignment ta = first.getTeachingAssignmentId() != null
                        ? assignmentById.getOrDefault(first.getTeachingAssignmentId(), assignments.get(0))
                        : assignments.get(0);
                TeachingLog log = TeachingLog.builder()
                        .assignment(ta)
                        .actualTeacher(first.getSubstituteTeacher())
                        .teachingDate(first.getTeachingDate())
                        .periodsTaught(group.size())
                        .type(TeachingLogType.SUBSTITUTE)
                        .status(RequestStatus.APPROVED)
                        .build();
                teachingLogRepository.save(log);
            }
            return;
        }

        // Tìm học kỳ tương ứng với ngày bắt đầu nghỉ
        List<Semester> semesters = semesterRepository.findAll();
        Semester matchedSemester = semesters.stream()
                .filter(s -> !leaveRequest.getStartDate().isBefore(s.getStartDate())
                        && !leaveRequest.getStartDate().isAfter(s.getEndDate()))
                .findFirst()
                .orElse(semesters.isEmpty() ? null : semesters.get(0));

        // Đếm số tiết theo từng phân công trong khoảng ngày nghỉ từ TKB đã import
        Map<TeachingAssignment, Integer> periodsByAssignment = new HashMap<>();
        if (matchedSemester != null) {
            List<TimetableEntry> semesterEntries = timetableEntryRepository
                    .findEntriesBySemesterAndStatus(matchedSemester.getId(), TimetableStatus.PUBLISHED);
            if (semesterEntries.isEmpty()) {
                semesterEntries = timetableEntryRepository
                        .findEntriesBySemesterAndStatus(matchedSemester.getId(), TimetableStatus.DRAFT);
            }

            List<TimetableEntry> teacherEntries = semesterEntries.stream()
                    .filter(te -> te.getTeachingAssignment() != null
                            && te.getTeachingAssignment().getTeacher() != null
                            && te.getTeachingAssignment().getTeacher().getId().equals(requestingTeacher.getId()))
                    .collect(Collectors.toList());

            for (LocalDate d = leaveRequest.getStartDate(); !d.isAfter(leaveRequest.getEndDate()); d = d.plusDays(1)) {
                int dow = d.getDayOfWeek().getValue(); // 1=Mon .. 7=Sun
                for (TimetableEntry te : teacherEntries) {
                    if (te.getDayOfWeek() != null && te.getDayOfWeek().equals(dow)) {
                        periodsByAssignment.merge(te.getTeachingAssignment(), 1, Integer::sum);
                    }
                }
            }
        }

        // Fallback nếu chưa có tiết TKB cụ thể trong ngày nghỉ: ghi nhận theo số ngày nghỉ trên phân công chính
        if (periodsByAssignment.isEmpty()) {
            int fallbackPeriods = Math.max(1, leaveRequest.getTotalDays() != null
                    ? leaveRequest.getTotalDays().intValue() * 2 : 2);
            periodsByAssignment.put(assignments.get(0), fallbackPeriods);
        }

        boolean isSubstitute = leaveRequest.getCompensationType() == LeaveCompensationType.SUBSTITUTE
                && leaveRequest.getSubstituteTeacher() != null;

        Employee actualTeacher = isSubstitute ? leaveRequest.getSubstituteTeacher() : requestingTeacher;
        LocalDate logDate = isSubstitute
                ? leaveRequest.getStartDate()
                : (leaveRequest.getMakeupDate() != null ? leaveRequest.getMakeupDate() : leaveRequest.getEndDate().plusDays(1));
        TeachingLogType logType = isSubstitute ? TeachingLogType.SUBSTITUTE : TeachingLogType.MAKEUP;

        for (Map.Entry<TeachingAssignment, Integer> entry : periodsByAssignment.entrySet()) {
            TeachingLog log = TeachingLog.builder()
                    .assignment(entry.getKey())
                    .actualTeacher(actualTeacher)
                    .teachingDate(logDate)
                    .periodsTaught(entry.getValue())
                    .type(logType)
                    .status(RequestStatus.APPROVED)
                    .build();
            teachingLogRepository.save(log);
        }
    }

    private boolean isOverdue(LeaveRequest req, LocalDateTime now) {
        if (req.getTotalDays() == null || req.getTotalDays().compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }

        // Ngưỡng quá hạn: số ngày nghỉ / 2 (tính theo giờ: (totalDays / 2) * 24h)
        double thresholdHours = req.getTotalDays().doubleValue() / 2.0 * 24.0;

        LocalDateTime referenceTime = req.getCreatedAt() != null
                ? req.getCreatedAt()
                : (req.getStartDate() != null ? req.getStartDate().atStartOfDay() : now);

        long waitingHours = java.time.Duration.between(referenceTime, now).toHours();
        return waitingHours > thresholdHours;
    }

    private LeaveResponse mapToResponse(LeaveRequest leaveRequest) {
        List<Long> approverIds = new ArrayList<>();
        List<ApprovalStepResponse> approvalStepResponses = new ArrayList<>();
        List<ApprovalActionResponse> approvalActionResponses = new ArrayList<>();

        final Integer[] approvalMeta = new Integer[] { null, null }; // [currentLevel, totalLevels]
        final Long[] currentApproverMeta = new Long[] { null }; // [currentApproverId]
        final String[] currentApproverNameMeta = new String[] { null, null }; // [currentApproverName, currentLevelName]

        // 1. Lấy thông tin steps và actions từ Generic Approval Framework
        approvalRequestRepository.findByBusinessTypeAndBusinessId("LEAVE_REQUEST", leaveRequest.getId())
                .ifPresent(approvalReq -> {
                    approvalMeta[0] = approvalReq.getCurrentLevel();

                    List<ApprovalRequestStep> steps = approvalRequestStepRepository
                            .findByApprovalRequestIdOrderByLevelOrderAsc(approvalReq.getId());
                    approvalMeta[1] = steps.size();

                    for (ApprovalRequestStep step : steps) {
                        Long approverId = step.getAssignedApprover() != null ? step.getAssignedApprover().getId() : null;
                        String approverName = step.getAssignedApprover() != null ? step.getAssignedApprover().getFullName() : null;
                        if (approverId != null && !approverIds.contains(approverId)) {
                            approverIds.add(approverId);
                        }

                        // Nếu là step tương ứng với level hiện tại của đơn và đang PENDING
                        if (approvalReq.getCurrentLevel() != null
                                && approvalReq.getCurrentLevel().equals(step.getLevelOrder())
                                && step.getStatus() == ApprovalStatus.PENDING) {
                            currentApproverMeta[0] = approverId;
                            currentApproverNameMeta[0] = approverName;
                            currentApproverNameMeta[1] = step.getLevelName();
                        }

                        approvalStepResponses.add(ApprovalStepResponse.builder()
                                .id(step.getId())
                                .levelOrder(step.getLevelOrder())
                                .levelName(step.getLevelName())
                                .approverType(step.getApproverType())
                                .assignedApproverId(approverId)
                                .assignedApproverName(approverName)
                                .status(step.getStatus())
                                .assignedAt(step.getAssignedAt())
                                .completedAt(step.getCompletedAt())
                                .build());
                    }

                    List<ApprovalAction> actions = approvalActionRepository
                            .findByApprovalRequestIdOrderByActionAtAsc(approvalReq.getId());
                    for (ApprovalAction action : actions) {
                        Long actorId = action.getActor() != null ? action.getActor().getId() : null;
                        String actorName = action.getActor() != null ? action.getActor().getFullName() : "Hệ thống";

                        approvalActionResponses.add(ApprovalActionResponse.builder()
                                .id(action.getId())
                                .actorId(actorId)
                                .actorName(actorName)
                                .action(action.getAction())
                                .comment(action.getComment())
                                .actionAt(action.getActionAt())
                                .build());
                    }
                });

        // 2. Fallback sang legacy approvers nếu approverIds rỗng
        if (approverIds.isEmpty() && leaveRequest.getApprovals() != null) {
            List<Long> currentApproverIds = new ArrayList<>();
            currentApproverIds = leaveRequest.getApprovals().stream()
                    .map(LeaveApproval::getApprover)
                    .map(Employee::getId)
                    .collect(Collectors.toList());

            approverIds.addAll(currentApproverIds);
        }

        List<SubstituteAssignmentResponse> subAssignResponses = Collections.emptyList();
        if (leaveRequest.getSubstituteAssignments() != null && !leaveRequest.getSubstituteAssignments().isEmpty()) {
            subAssignResponses = leaveRequest.getSubstituteAssignments().stream()
                    .sorted(Comparator.comparing(LeaveSubstituteAssignment::getTeachingDate, Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(LeaveSubstituteAssignment::getPeriodNumber, Comparator.nullsLast(Comparator.naturalOrder())))
                    .map(lsa -> SubstituteAssignmentResponse.builder()
                            .teachingDate(lsa.getTeachingDate())
                            .dayOfWeek(lsa.getDayOfWeek())
                            .timeSlotId(lsa.getTimeSlotId())
                            .periodNumber(lsa.getPeriodNumber())
                            .timeSlotRange(lsa.getTimeSlotRange())
                            .schoolClassName(lsa.getSchoolClassName())
                            .subjectName(lsa.getSubjectName())
                            .substituteTeacherId(lsa.getSubstituteTeacher() != null ? lsa.getSubstituteTeacher().getId() : null)
                            .substituteTeacherName(lsa.getSubstituteTeacher() != null ? lsa.getSubstituteTeacher().getFullName() : null)
                            .substituteTeacherCode(lsa.getSubstituteTeacher() != null ? lsa.getSubstituteTeacher().getEmployeeCode() : null)
                            .build())
                    .collect(Collectors.toList());
        }

        return LeaveResponse.builder()
                .id(leaveRequest.getId())
                .employeeId(leaveRequest.getEmployee().getId())
                .employeeName(leaveRequest.getEmployee().getFullName())
                .employeeCode(leaveRequest.getEmployee().getEmployeeCode())
                .leaveType(leaveRequest.getLeaveType())
                .startDate(leaveRequest.getStartDate())
                .endDate(leaveRequest.getEndDate())
                .totalDays(leaveRequest.getTotalDays())
                .reason(leaveRequest.getReason())
                .compensationType(leaveRequest.getCompensationType())
                .substituteTeacherId(
                        leaveRequest.getSubstituteTeacher() != null ? leaveRequest.getSubstituteTeacher().getId()
                                : null)
                .substituteTeacherName(
                        leaveRequest.getSubstituteTeacher() != null ? leaveRequest.getSubstituteTeacher().getFullName()
                                : null)
                .substituteAssignments(subAssignResponses)
                .makeupDate(leaveRequest.getMakeupDate())
                .makeupNote(leaveRequest.getMakeupNote())
                .approverId(approverIds)
                .status(leaveRequest.getStatus())
                .currentLevel(approvalMeta[0])
                .totalLevels(approvalMeta[1])
                .currentApproverId(currentApproverMeta[0])
                .currentApproverName(currentApproverNameMeta[0])
                .currentLevelName(currentApproverNameMeta[1])
                .approvalSteps(approvalStepResponses)
                .approvalActions(approvalActionResponses)
                .build();
    }
}


