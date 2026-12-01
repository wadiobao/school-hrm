package com.kltn.school_hrm.module.leave.service.implement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kltn.school_hrm.module.academic.entity.AcademicYear;
import com.kltn.school_hrm.module.academic.entity.Semester;
import com.kltn.school_hrm.module.academic.repository.AcademicYearRepository;
import com.kltn.school_hrm.module.academic.repository.SemesterRepository;
import com.kltn.school_hrm.module.leave.dto.request.LeaveCreateRequest;
import com.kltn.school_hrm.module.leave.dto.request.LeaveDecisionRequest;
import com.kltn.school_hrm.module.approval.dto.response.ApprovalActionResponse;
import com.kltn.school_hrm.module.approval.dto.response.ApprovalResult;
import com.kltn.school_hrm.module.approval.dto.response.ApprovalStepResponse;
import com.kltn.school_hrm.module.leave.dto.response.LeaveResponse;
import com.kltn.school_hrm.module.approval.entity.ApprovalAction;
import com.kltn.school_hrm.module.approval.entity.ApprovalRequest;
import com.kltn.school_hrm.module.approval.entity.ApprovalRequestStep;
import com.kltn.school_hrm.module.employee.entity.Employee;
import com.kltn.school_hrm.module.leave.entity.LeaveApproval;
import com.kltn.school_hrm.module.leave.entity.LeaveRequest;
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

        // Nghiệp vụ mới: Không có quỹ phép năm; bắt buộc phải có giáo viên dạy bù hoặc lịch dạy bù hôm khác
        LeaveCompensationType compType = resolveAndValidateCompensation(employee, request);

        Employee substituteTeacher = null;
        if (compType == LeaveCompensationType.SUBSTITUTE) {
            substituteTeacher = employeeRepository.findById(request.getSubstituteTeacherId())
                    .orElseThrow(() -> new BusinessException("Không tìm thấy giáo viên dạy thay"));
        }

        // Tạo đơn nghỉ
        LeaveRequest leaveRequest = LeaveRequest.builder()
                .employee(employee)
                .leaveType(request.getLeaveType())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .totalDays(leaveDays)
                .reason(request.getReason())
                .compensationType(compType)
                .substituteTeacher(substituteTeacher)
                .makeupDate(compType == LeaveCompensationType.MAKEUP_OTHER_DAY ? request.getMakeupDate() : null)
                .makeupNote(compType == LeaveCompensationType.MAKEUP_OTHER_DAY ? request.getMakeupNote() : null)
                .status(RequestStatus.PENDING)
                .build();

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
        LeaveCompensationType compType = resolveAndValidateCompensation(employee, request);

        leaveRequest.setEmployee(employee);
        leaveRequest.setLeaveType(request.getLeaveType());
        leaveRequest.setStartDate(request.getStartDate());
        leaveRequest.setEndDate(request.getEndDate());
        leaveRequest.setTotalDays(newLeaveDays);
        leaveRequest.setReason(request.getReason());
        leaveRequest.setCompensationType(compType);

        if (compType == LeaveCompensationType.SUBSTITUTE) {
            Employee substitute = employeeRepository.findById(request.getSubstituteTeacherId())
                    .orElseThrow(() -> new BusinessException("Không tìm thấy giáo viên dạy thay"));
            leaveRequest.setSubstituteTeacher(substitute);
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

    private LeaveCompensationType resolveAndValidateCompensation(Employee employee, LeaveCreateRequest request) {
        LeaveCompensationType compType = request.getCompensationType();
        if (compType == null) {
            if (request.getSubstituteTeacherId() != null) {
                compType = LeaveCompensationType.SUBSTITUTE;
            } else if (request.getMakeupDate() != null) {
                compType = LeaveCompensationType.MAKEUP_OTHER_DAY;
            } else {
                throw new BusinessException(
                        "Hệ thống không có quỹ nghỉ phép: khi nghỉ bắt buộc phải chọn phương án có giáo viên dạy thay (SUBSTITUTE) hoặc dạy bù hôm khác (MAKEUP_OTHER_DAY).");
            }
        }

        if (compType == LeaveCompensationType.SUBSTITUTE) {
            if (request.getSubstituteTeacherId() == null) {
                throw new BusinessException("Vui lòng chọn giáo viên dạy thay / dạy bù.");
            }
            if (request.getSubstituteTeacherId().equals(employee.getId())) {
                throw new BusinessException("Giáo viên dạy thay không được trùng với người xin nghỉ.");
            }
            Employee sub = employeeRepository.findById(request.getSubstituteTeacherId())
                    .orElseThrow(() -> new BusinessException("Không tìm thấy giáo viên dạy thay."));
            if (sub.getStatus() != EmployeeStatus.WORKING) {
                throw new BusinessException("Giáo viên dạy thay hiện không ở trạng thái đang làm việc.");
            }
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
        return compType;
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
                        .findEntriesBySemesterAndStatus(matchedSemester.getId(), null);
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


