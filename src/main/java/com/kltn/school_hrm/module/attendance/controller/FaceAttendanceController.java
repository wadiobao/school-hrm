package com.kltn.school_hrm.module.attendance.controller;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kltn.school_hrm.dto.common.ApiResponse;
import com.kltn.school_hrm.module.attendance.dto.request.AttendanceRawLogRequest;
import com.kltn.school_hrm.module.attendance.dto.request.FaceScanRequest;
import com.kltn.school_hrm.module.attendance.dto.response.FaceScanResponse;
import com.kltn.school_hrm.module.attendance.entity.Attendance;
import com.kltn.school_hrm.module.attendance.entity.AttendanceRawLog;
import com.kltn.school_hrm.module.attendance.entity.AttendanceRecord;
import com.kltn.school_hrm.module.attendance.entity.EmployeeShiftAssignment;
import com.kltn.school_hrm.module.attendance.repository.AttendanceRawLogRepository;
import com.kltn.school_hrm.module.attendance.repository.AttendanceRecordRepository;
import com.kltn.school_hrm.module.attendance.repository.AttendanceRepository;
import com.kltn.school_hrm.module.attendance.repository.EmployeeShiftAssignmentRepository;
import com.kltn.school_hrm.module.attendance.service.AttendanceAggregationService;
import com.kltn.school_hrm.module.attendance.service.AttendanceRawLogService;
import com.kltn.school_hrm.module.attendance.service.CameraSimulationLifecycleManager;
import com.kltn.school_hrm.module.attendance.service.implement.TimetableScheduleResolver;
import com.kltn.school_hrm.module.employee.entity.Employee;
import com.kltn.school_hrm.module.employee.repository.EmployeeRepository;
import com.kltn.school_hrm.shared.enums.Enums.AttendanceEventType;
import com.kltn.school_hrm.shared.enums.Enums.AttendanceSource;
import com.kltn.school_hrm.shared.enums.Enums.AttendanceStatus;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Controller kết nối Camera AI nhận diện khuôn mặt (cam-simulation/camera_client.py & Web Camera Simulator)
 * với hệ thống Chấm công (AttendanceRawLog + AttendanceRecord + Attendance).
 */
@RestController
@RequestMapping("/api/v1/attendance")
@RequiredArgsConstructor
@Slf4j
public class FaceAttendanceController {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final long COOLDOWN_SECONDS = 30L;

    /**
     * Bảng ánh xạ mã ảnh cũ trong dataset (vd: ANH001.jpg) sang mã nhân viên chuẩn trong DB.
     */
    private static final Map<String, String> DATASET_CODE_ALIASES = Map.of(
            "ANH001", "EMP-GV-001",
            "ANH002", "EMP-TBT-001",
            "ANH003", "EMP-VAN-T01",
            "GV001", "EMP-GV-001"
    );

    private final EmployeeRepository employeeRepository;
    private final AttendanceRawLogRepository rawLogRepository;
    private final AttendanceRawLogService rawLogService;
    private final AttendanceAggregationService aggregationService;
    private final AttendanceRecordRepository recordRepository;
    private final AttendanceRepository legacyAttendanceRepository;
    private final EmployeeShiftAssignmentRepository shiftAssignmentRepository;
    private final TimetableScheduleResolver timetableScheduleResolver;
    private final CameraSimulationLifecycleManager cameraSimulationLifecycleManager;

    /**
     * Endpoint nhận kết quả quét khuôn mặt từ camera_client.py hoặc Web Simulator.
     * Tương thích trực tiếp với cấu trúc JSON của camera_client.py:
     * Request: {"employee_code": "EMP-GV-001"}
     * Response: {"status": "SUCCESS", "type": "IN", "time": "07:05:12", ...}
     */
    @PostMapping("/scan-face")
    @Transactional
    public ResponseEntity<FaceScanResponse> scanFace(@Valid @RequestBody FaceScanRequest request) {
        String rawCode = request.getEmployeeCode().trim().toUpperCase();
        String resolvedCode = DATASET_CODE_ALIASES.getOrDefault(rawCode, rawCode);

        Optional<Employee> empOpt = employeeRepository.findByEmployeeCode(resolvedCode);
        if (empOpt.isEmpty() && !rawCode.equals(resolvedCode)) {
            empOpt = employeeRepository.findByEmployeeCode(rawCode);
        }
        // Fallback tìm theo hậu tố hoặc lấy nhân viên đầu tiên nếu user đặt tên ảnh chưa khớp
        if (empOpt.isEmpty()) {
            empOpt = employeeRepository.findAll().stream()
                    .filter(e -> e.getEmployeeCode() != null
                            && (e.getEmployeeCode().equalsIgnoreCase(rawCode)
                                || e.getEmployeeCode().replace("-", "").equalsIgnoreCase(rawCode.replace("-", ""))))
                    .findFirst();
        }

        if (empOpt.isEmpty()) {
            return ResponseEntity.badRequest().body(FaceScanResponse.builder()
                    .status("ERROR")
                    .employeeCode(rawCode)
                    .message("Không tìm thấy nhân sự với mã khuôn mặt: " + rawCode)
                    .build());
        }

        Employee employee = empOpt.get();
        LocalDateTime eventTime = request.getSimulatedTime() != null
                ? request.getSimulatedTime()
                : LocalDateTime.now(VN_ZONE);
        LocalDate workDate = aggregationService.resolveBusinessDate(employee.getId(), eventTime);

        // 1. Lấy danh sách raw logs của nhân viên trong ngày workDate
        List<AttendanceRawLog> todayLogs = rawLogRepository.findByEmployeeIdAndEventTimeBetween(
                employee.getId(),
                workDate.atStartOfDay(),
                workDate.plusDays(1).atStartOfDay()
        );
        todayLogs.sort(Comparator.comparing(AttendanceRawLog::getEventTime));

        // 2. Kiểm tra Cooldown chống spam từ luồng video camera (nếu không phải test giả lập bypass)
        boolean bypassCooldown = Boolean.TRUE.equals(request.getBypassCooldown()) || request.getSimulatedTime() != null;
        if (!bypassCooldown && !todayLogs.isEmpty()) {
            AttendanceRawLog latestLog = todayLogs.get(todayLogs.size() - 1);
            long secondsSinceLast = Math.abs(Duration.between(latestLog.getEventTime(), eventTime).getSeconds());
            if (secondsSinceLast < COOLDOWN_SECONDS) {
                String lastTimeStr = latestLog.getEventTime().format(TIME_FMT);
                return ResponseEntity.ok(FaceScanResponse.builder()
                        .status("COOLDOWN")
                        .type(latestLog.getEventType().name())
                        .time(lastTimeStr)
                        .workDate(workDate.format(DATE_FMT))
                        .employeeId(employee.getId())
                        .employeeCode(employee.getEmployeeCode())
                        .employeeName(employee.getFullName())
                        .departmentName(employee.getDepartment() != null ? employee.getDepartment().getName() : "")
                        .positionName(employee.getPosition() != null ? employee.getPosition().getName() : "")
                        .deviceId(latestLog.getDeviceId())
                        .eventTime(latestLog.getEventTime())
                        .message(String.format("Đã xác nhận %s lúc %s (Chờ %ds)",
                                latestLog.getEventType().name(), lastTimeStr, COOLDOWN_SECONDS - secondsSinceLast))
                        .build());
            }
        }

        // 3. Tự động xác định EventType (IN hoặc OUT)
        AttendanceEventType eventType;
        if (request.getForceType() != null && !request.getForceType().isBlank()) {
            eventType = "OUT".equalsIgnoreCase(request.getForceType().trim())
                    ? AttendanceEventType.OUT
                    : AttendanceEventType.IN;
        } else if (todayLogs.isEmpty()) {
            eventType = AttendanceEventType.IN;
        } else {
            AttendanceRawLog latestLog = todayLogs.get(todayLogs.size() - 1);
            eventType = (latestLog.getEventType() == AttendanceEventType.IN)
                    ? AttendanceEventType.OUT
                    : AttendanceEventType.IN;
        }

        String deviceId = (request.getDeviceId() != null && !request.getDeviceId().isBlank())
                ? request.getDeviceId().trim()
                : "CAM-FACE-AI-01";
        Double confidence = (request.getConfidence() != null) ? request.getConfidence() : 98.8;

        // 4. Lưu vào AttendanceRawLog và tự động chạy Aggregation
        AttendanceRawLogRequest rawReq = new AttendanceRawLogRequest();
        rawReq.setEmployeeId(employee.getId());
        rawReq.setEventTime(eventTime);
        rawReq.setEventType(eventType);
        rawReq.setSource(AttendanceSource.FACE);
        rawReq.setDeviceId(deviceId);
        rawLogService.recordEvent(rawReq);

        // 5. Lấy AttendanceRecord vừa được tổng hợp và đồng bộ sang bảng Attendance (Legacy)
        AttendanceRecord aggregatedRecord = recordRepository
                .findByEmployeeIdAndWorkDate(employee.getId(), workDate)
                .orElse(null);

        syncLegacyAttendance(employee, workDate, eventTime, eventType, deviceId, aggregatedRecord);

        EmployeeShiftAssignment asg = shiftAssignmentRepository.findApplicableAssignment(
                employee.getId(), workDate.getDayOfWeek(), workDate).orElse(null);
        TimetableScheduleResolver.ResolvedSchedule resolvedSchedule =
                timetableScheduleResolver.resolveSchedule(employee.getId(), workDate, asg);

        String timeStr = eventTime.format(TIME_FMT);
        AttendanceStatus finalStatus = aggregatedRecord != null && aggregatedRecord.getStatus() != null
                ? aggregatedRecord.getStatus()
                : AttendanceStatus.PRESENT;
        String actionLabel = (eventType == AttendanceEventType.IN) ? "CHECK-IN (Vào ca)" : "CHECK-OUT (Tan ca)";
        if (finalStatus == AttendanceStatus.OUTSIDE_SHIFT) {
            actionLabel = (eventType == AttendanceEventType.IN) ? "CHECK-IN (Ngoài ca làm)" : "CHECK-OUT (Ngoài ca làm)";
        }

        log.info("[FACE-ID] {} - {} ({}) lúc {} ngày {} [{}] trên thiết bị {}",
                actionLabel, employee.getFullName(), employee.getEmployeeCode(), timeStr, workDate,
                resolvedSchedule.label() != null ? resolvedSchedule.label() : "Không có ca", deviceId);

        String msg = String.format("Điểm danh khuôn mặt thành công: %s - %s lúc %s (%s)",
                employee.getFullName(), actionLabel, timeStr,
                resolvedSchedule.label() != null ? resolvedSchedule.label() : "Ngoài ca làm");

        return ResponseEntity.ok(FaceScanResponse.builder()
                .status("SUCCESS")
                .type(eventType.name())
                .time(timeStr)
                .workDate(workDate.format(DATE_FMT))
                .employeeId(employee.getId())
                .employeeCode(employee.getEmployeeCode())
                .employeeName(employee.getFullName())
                .departmentName(employee.getDepartment() != null ? employee.getDepartment().getName() : "")
                .positionName(employee.getPosition() != null ? employee.getPosition().getName() : "")
                .deviceId(deviceId)
                .confidence(confidence)
                .attendanceStatus(finalStatus.name())
                .scheduleWindowLabel(resolvedSchedule.label())
                .lateMinutes(aggregatedRecord != null ? aggregatedRecord.getLateMinutes() : 0)
                .earlyLeaveMinutes(aggregatedRecord != null ? aggregatedRecord.getEarlyLeaveMinutes() : 0)
                .workedMinutes(aggregatedRecord != null ? aggregatedRecord.getWorkedMinutes() : 0)
                .eventTime(eventTime)
                .message(msg)
                .build());
    }

    /**
     * Lấy danh sách 30 lượt quét khuôn mặt gần nhất để hiển thị trên màn hình giám sát Camera AI.
     */
    @GetMapping("/recent-face-logs")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<FaceScanResponse>>> getRecentFaceLogs() {
        List<FaceScanResponse> logs = rawLogRepository.findRecentBySource(AttendanceSource.FACE).stream()
                .limit(30)
                .map(r -> {
                    Employee emp = r.getEmployee();
                    return FaceScanResponse.builder()
                            .status("SUCCESS")
                            .type(r.getEventType().name())
                            .time(r.getEventTime().format(TIME_FMT))
                            .workDate(r.getEventTime().toLocalDate().format(DATE_FMT))
                            .employeeId(emp.getId())
                            .employeeCode(emp.getEmployeeCode())
                            .employeeName(emp.getFullName())
                            .departmentName(emp.getDepartment() != null ? emp.getDepartment().getName() : "")
                            .positionName(emp.getPosition() != null ? emp.getPosition().getName() : "")
                            .deviceId(r.getDeviceId())
                            .confidence(98.9)
                            .eventTime(r.getEventTime())
                            .build();
                })
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.success(logs, "Lấy nhật ký nhận diện khuôn mặt thành công"));
    }

    /**
     * Khởi chạy trực tiếp ứng dụng Python OpenCV Camera AI (cam-simulation/camera_client.py)
     * ngay từ giao diện Web để tự động mở cửa sổ Camera nhận diện khuôn mặt và chấm công.
     */
    @PostMapping("/launch-python-cam")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> launchPythonCameraClient() {
        try {
            Map<String, Object> info = cameraSimulationLifecycleManager.startCameraProcessIfNotRunning();
            boolean alreadyRunning = Boolean.TRUE.equals(info.get("alreadyRunning"));
            String msg = alreadyRunning
                    ? "Cửa sổ Python Camera AI hiện đang chạy (PID: " + info.get("pid") + ")."
                    : "Đã mở cửa sổ Python Camera AI (Python nhúng độc lập)! Hệ thống sẽ tự động nhận diện khuôn mặt và chấm công.";
            return ResponseEntity.ok(ApiResponse.success(info, msg));
        } catch (Exception e) {
            log.error("Không thể khởi chạy camera_client.py", e);
            return ResponseEntity.internalServerError().body(
                    ApiResponse.error(500, "Lỗi khi khởi chạy Python Camera AI: " + e.getMessage()));
        }
    }

    /**
     * Nhận khung hình (Base64) từ Webcam trình duyệt Web, gọi bộ nhận diện Python OpenCV AI
     * (camera_client.py --recognize-image) để tự động nhận diện mã nhân viên và chấm công ngay.
     */
    @PostMapping("/recognize-frame")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'HR_MANAGER', 'BOARD_OF_DIRECTORS')")
    @Transactional
    public ResponseEntity<FaceScanResponse> recognizeFrameAndScan(@RequestBody Map<String, String> body) {
        String frameBase64 = body.get("frame_base64");
        if (frameBase64 == null || frameBase64.isBlank()) {
            return ResponseEntity.badRequest().body(FaceScanResponse.builder()
                    .status("ERROR")
                    .message("Không có dữ liệu khung hình")
                    .build());
        }

        Path tempFile = null;
        try {
            String cleanBase64 = frameBase64.contains(",")
                    ? frameBase64.substring(frameBase64.indexOf(',') + 1)
                    : frameBase64;
            byte[] imageBytes = Base64.getDecoder().decode(cleanBase64);
            tempFile = Files.createTempFile("hrm_webcam_frame_", ".jpg");
            Files.write(tempFile, imageBytes);

            ProcessBuilder pb = cameraSimulationLifecycleManager.buildProcessBuilder(
                    List.of("--recognize-image", tempFile.toAbsolutePath().toString()));
            Process process = pb.start();

            String lastJsonLine = null;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.startsWith("{") && line.endsWith("}")) {
                        lastJsonLine = line;
                    }
                }
            }
            process.waitFor();

            if (lastJsonLine != null && lastJsonLine.contains("\"employee_code\"")) {
                // Trích xuất employee_code từ JSON output của Python
                String empCode = extractJsonStringField(lastJsonLine, "employee_code");
                if (empCode != null && !empCode.isBlank() && !"null".equalsIgnoreCase(empCode)) {
                    FaceScanRequest scanReq = new FaceScanRequest();
                    scanReq.setEmployeeCode(empCode);
                    scanReq.setDeviceId(body.getOrDefault("device_id", "WEB-CAM-AI-AUTO"));
                    scanReq.setConfidence(98.5);
                    scanReq.setBypassCooldown(false);
                    return scanFace(scanReq);
                }
            }

            return ResponseEntity.ok(FaceScanResponse.builder()
                    .status("NO_MATCH")
                    .message("Đang quét khuôn mặt trước ống kính...")
                    .build());
        } catch (Exception e) {
            log.warn("Lỗi nhận diện khung hình webcam: {}", e.getMessage());
            return ResponseEntity.ok(FaceScanResponse.builder()
                    .status("NO_MATCH")
                    .message("Chưa nhận diện được khuôn mặt khớp với dataset")
                    .build());
        } finally {
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (Exception ignored) {
                }
            }
        }
    }

    private String resolvePythonExecutable() {
        List<String> candidates = List.of(
                "C:\\Python312\\python.exe",
                "C:\\ProgramData\\chocolatey\\bin\\python3.12.exe",
                "python"
        );
        for (String c : candidates) {
            if ("python".equals(c) || Files.exists(Paths.get(c))) {
                return c;
            }
        }
        return "python";
    }

    private String extractJsonStringField(String json, String key) {
        String pattern = "\"" + key + "\":";
        int idx = json.indexOf(pattern);
        if (idx < 0) return null;
        String rest = json.substring(idx + pattern.length()).trim();
        if (rest.startsWith("null")) return null;
        if (rest.startsWith("\"")) {
            int endIdx = rest.indexOf('"', 1);
            if (endIdx > 1) {
                return rest.substring(1, endIdx);
            }
        }
        return null;
    }

    private void syncLegacyAttendance(
            Employee employee, LocalDate workDate, LocalDateTime eventTime,
            AttendanceEventType eventType, String deviceId, AttendanceRecord aggregatedRecord) {

        Attendance legacy = legacyAttendanceRepository.findByEmployeeIdAndWorkDate(employee.getId(), workDate)
                .orElseGet(() -> Attendance.builder()
                        .employee(employee)
                        .workDate(workDate)
                        .build());

        if (eventType == AttendanceEventType.IN) {
            if (legacy.getCheckIn() == null || eventTime.isBefore(legacy.getCheckIn())) {
                legacy.setCheckIn(eventTime);
            }
        } else {
            legacy.setCheckOut(eventTime);
        }

        legacy.setDeviceId(deviceId);
        if (aggregatedRecord != null) {
            if (aggregatedRecord.getFirstCheckIn() != null) {
                legacy.setCheckIn(aggregatedRecord.getFirstCheckIn());
            }
            if (aggregatedRecord.getLastCheckOut() != null) {
                legacy.setCheckOut(aggregatedRecord.getLastCheckOut());
            }
            legacy.setLateMinutes(aggregatedRecord.getLateMinutes());
            legacy.setEarlyLeaveMinutes(aggregatedRecord.getEarlyLeaveMinutes());
            legacy.setStatus(aggregatedRecord.getStatus() != null ? aggregatedRecord.getStatus() : AttendanceStatus.PRESENT);
        } else {
            legacy.setStatus(AttendanceStatus.PRESENT);
        }

        legacyAttendanceRepository.save(legacy);
    }
}
