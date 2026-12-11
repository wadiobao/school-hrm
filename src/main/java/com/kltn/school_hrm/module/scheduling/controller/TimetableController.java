package com.kltn.school_hrm.module.scheduling.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.kltn.school_hrm.dto.common.ApiResponse;
import com.kltn.school_hrm.module.scheduling.constraint.ValidationResult;
import com.kltn.school_hrm.module.scheduling.dto.request.AutoScheduleSettingRequest;
import com.kltn.school_hrm.module.scheduling.dto.request.TimetableRequest;
import com.kltn.school_hrm.module.scheduling.dto.response.AutoScheduleResultResponse;
import com.kltn.school_hrm.module.scheduling.dto.response.MonthlyTimetableResponse;
import com.kltn.school_hrm.module.scheduling.dto.response.TeacherTimetableResponse;
import com.kltn.school_hrm.module.scheduling.dto.response.TimetableImportResultResponse;
import com.kltn.school_hrm.module.scheduling.dto.response.TimetableMatrixResponse;
import com.kltn.school_hrm.module.scheduling.dto.response.TimetableResponse;
import com.kltn.school_hrm.module.scheduling.service.TimetableImportService;
import com.kltn.school_hrm.module.scheduling.service.TimetableService;
import com.kltn.school_hrm.module.scheduling.service.implement.MonthlyTimetableService;
import com.kltn.school_hrm.shared.enums.Enums.TimetableStatus;
import com.kltn.school_hrm.shared.utils.SchedulingSecurity;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Controller quản lý vòng đời, import Excel/CSV và công bố thời khóa biểu.
 */
@RestController
@RequestMapping("/api/v1/timetables")
@RequiredArgsConstructor
public class TimetableController {

    private final TimetableService timetableService;
    private final TimetableImportService timetableImportService;
    private final MonthlyTimetableService monthlyTimetableService;
    private final SchedulingSecurity schedulingSecurity;

    /**
     * Trả về thông tin quyền thực tế của người dùng hiện tại trong phân hệ Thời khóa biểu & Danh mục học vụ
     * (xác thực trực tiếp từ JWT + DB, tránh lệch với dữ liệu lưu cục bộ trên trình duyệt).
     */
    @GetMapping("/permissions")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> getPermissions() {
        boolean isPrincipal = schedulingSecurity.isPrincipal();
        Map<String, Boolean> perms = Map.of(
                "isPrincipal", isPrincipal,
                "canImportTimetable", schedulingSecurity.canImportTimetable(),
                "canManageSchedule", schedulingSecurity.canManageSchedule(),
                "canManageAcademicCatalog", isPrincipal
        );
        return ResponseEntity.ok(ApiResponse.success(perms, "Lấy thông tin quyền quản lý TKB thành công"));
    }

    /**
     * Đã vô hiệu hóa chức năng tự động phân bổ TKB theo yêu cầu nghiệp vụ mới (req.md).
     * Chuyển sang sử dụng API Import Excel / CSV: POST /api/v1/timetables/import
     */
    @PostMapping("/auto-generate")
    @PreAuthorize("@schedulingSecurity.canManageSchedule()")
    public ResponseEntity<ApiResponse<AutoScheduleResultResponse>> autoGenerate(
            @RequestBody(required = false) AutoScheduleSettingRequest request) {
        return ResponseEntity.status(HttpStatus.GONE)
                .body(ApiResponse.error(410,
                        "Chức năng tự động phân bổ thời khóa biểu đã được vô hiệu hóa. Vui lòng sử dụng chức năng Import Thời khóa biểu từ file Excel (.xlsx/.xls) hoặc CSV (.csv)."));
    }

    /**
     * Import Thời khóa biểu từ file Excel (.xlsx, .xls) hoặc CSV (.csv) và tự động đồng bộ phân công giảng dạy.
     * Chỉ Hiệu trưởng (PositionCode.PRINCIPAL) mới được phép thực hiện.
     */
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@schedulingSecurity.canImportTimetable()")
    public ResponseEntity<ApiResponse<TimetableImportResultResponse>> importTimetable(
            @RequestParam("file") MultipartFile file,
            @RequestParam("semesterId") Long semesterId,
            @RequestParam(defaultValue = "true") boolean overwrite,
            @RequestParam(defaultValue = "false") boolean autoPublish) {
        TimetableImportResultResponse result = timetableImportService.importTimetable(
                file, semesterId, overwrite, autoPublish);
        if (!result.isSuccess()) {
            return ResponseEntity.badRequest().body(ApiResponse.<TimetableImportResultResponse>builder()
                    .status(400)
                    .message("File import có " + result.getErrors().size() + " lỗi dữ liệu. Vui lòng kiểm tra chi tiết.")
                    .data(result)
                    .build());
        }
        return ResponseEntity.ok(ApiResponse.success(result,
                String.format("Import thành công %d tiết cho %d lớp (đồng bộ %d phân công giảng dạy) trong %d ms",
                        result.getTotalPeriodsImported(), result.getTotalClassesImported(),
                        result.getTotalAssignmentsSynced(), result.getExecutionTimeMs())));
    }

    /**
     * Tải file mẫu Excel (.xlsx) hoặc CSV (.csv) để nhập dữ liệu Thời khóa biểu.
     * Chỉ Hiệu trưởng (PositionCode.PRINCIPAL) mới được phép tải mẫu import.
     */
    @GetMapping("/import/template")
    @PreAuthorize("@schedulingSecurity.canImportTimetable()")
    public ResponseEntity<byte[]> downloadImportTemplate(
            @RequestParam(defaultValue = "xlsx") String format) {
        boolean isCsv = "csv".equalsIgnoreCase(format);
        byte[] content = timetableImportService.generateTemplate(isCsv ? "csv" : "xlsx");
        String filename = isCsv ? "timetable_import_template.csv" : "timetable_import_template.xlsx";
        MediaType mediaType = isCsv
                ? MediaType.parseMediaType("text/csv; charset=UTF-8")
                : MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(mediaType)
                .body(content);
    }

    @PostMapping
    @PreAuthorize("@schedulingSecurity.canManageSchedule()")
    public ResponseEntity<ApiResponse<TimetableResponse>> create(@Valid @RequestBody TimetableRequest request) {
        TimetableResponse response = timetableService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Khởi tạo thời khóa biểu (Bản nháp) thành công"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TimetableResponse>> getById(@PathVariable Long id) {
        TimetableResponse response = timetableService.getById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Lấy thông tin thời khóa biểu thành công"));
    }

    @GetMapping("/{id}/matrix")
    public ResponseEntity<ApiResponse<TimetableMatrixResponse>> getMatrix(@PathVariable Long id) {
        TimetableMatrixResponse response = timetableService.getMatrix(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Lấy ma trận thời khóa biểu tuần thành công"));
    }

    @GetMapping("/teacher-matrix")
    public ResponseEntity<ApiResponse<TeacherTimetableResponse>> getTeacherMatrix(
            @RequestParam Long semesterId,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) TimetableStatus status) {
        TeacherTimetableResponse response = timetableService.getTeacherTimetable(semesterId, teacherId, departmentId, status);
        return ResponseEntity.ok(ApiResponse.success(response, "Lấy thời khóa biểu theo giáo viên thành công"));
    }

    /**
     * Lấy Thời khóa biểu hiển thị theo Lịch Tháng / Năm dương lịch (cho cả Tab 1 Giáo viên và Tab 2 Lớp học),
     * tự động đối chiếu phạm vi học kỳ và thông tin nghỉ phép / dạy thay theo từng ngày.
     */
    @GetMapping("/monthly")
    public ResponseEntity<ApiResponse<MonthlyTimetableResponse>> getMonthlyTimetable(
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam(required = false) Long semesterId,
            @RequestParam(required = false) Long timetableId,
            @RequestParam(required = false) Long schoolClassId,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) TimetableStatus status) {
        MonthlyTimetableResponse response = monthlyTimetableService.getMonthlyTimetable(
                year, month, semesterId, timetableId, schoolClassId, teacherId, departmentId, status);
        return ResponseEntity.ok(ApiResponse.success(response,
                String.format("Lấy thời khóa biểu tháng %02d/%d thành công", month, year)));
    }

    /**
     * Chốt & Công bố (PUBLISHED) toàn bộ bản Thời khóa biểu dự kiến (DRAFT) mới nhất trong học kỳ,
     * đồng thời tự động lưu các bản TKB cũ sang trạng thái ARCHIVED.
     */
    @PostMapping("/publish-semester-drafts")
    @PreAuthorize("@schedulingSecurity.canManageSchedule()")
    public ResponseEntity<ApiResponse<Integer>> publishSemesterDrafts(@RequestParam Long semesterId) {
        int count = timetableService.publishSemesterDrafts(semesterId);
        return ResponseEntity.ok(ApiResponse.success(count,
                String.format("Đã chốt và công bố %d bản Thời khóa biểu dự kiến thành TKB hiện tại (các bản cũ đã được lưu trữ).", count)));
    }

    @GetMapping("/published")
    public ResponseEntity<ApiResponse<TimetableResponse>> getPublished(
            @RequestParam Long schoolClassId,
            @RequestParam Long semesterId) {
        TimetableResponse response = timetableService.getPublishedTimetable(schoolClassId, semesterId);
        return ResponseEntity.ok(ApiResponse.success(response, "Lấy thời khóa biểu đang áp dụng thành công"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<TimetableResponse>>> getVersions(
            @RequestParam Long schoolClassId,
            @RequestParam Long semesterId) {
        List<TimetableResponse> response = timetableService.getByClassAndSemester(schoolClassId, semesterId);
        return ResponseEntity.ok(ApiResponse.success(response, "Lấy danh sách các phiên bản thời khóa biểu thành công"));
    }

    @PostMapping("/{id}/validate")
    public ResponseEntity<ApiResponse<ValidationResult>> validate(@PathVariable Long id) {
        ValidationResult result = timetableService.validateTimetable(id);
        String msg = result.isValid() ? "Kiểm tra hợp lệ thành công. Đã chuyển sang trạng thái CHỜ DUYỆT" :
                "Kiểm tra phát hiện lỗi xung đột ràng buộc";
        return ResponseEntity.ok(ApiResponse.success(result, msg));
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("@schedulingSecurity.canManageSchedule()")
    public ResponseEntity<ApiResponse<TimetableResponse>> publish(@PathVariable Long id) {
        TimetableResponse response = timetableService.publish(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Công bố thời khóa biểu thành công"));
    }

    @PostMapping("/{id}/new-version")
    @PreAuthorize("@schedulingSecurity.canManageSchedule()")
    public ResponseEntity<ApiResponse<TimetableResponse>> cloneNewVersion(@PathVariable Long id) {
        TimetableResponse response = timetableService.createNewVersionFromExisting(id);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Tạo phiên bản mới từ thời khóa biểu hiện tại thành công"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@schedulingSecurity.canManageSchedule()")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        timetableService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Xóa thời khóa biểu thành công"));
    }
}

