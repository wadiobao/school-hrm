package com.kltn.school_hrm.module.scheduling.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kltn.school_hrm.dto.common.ApiResponse;
import com.kltn.school_hrm.module.scheduling.dto.request.TimetableEntryRequest;
import com.kltn.school_hrm.module.scheduling.dto.response.SlotAvailabilityResponse;
import com.kltn.school_hrm.module.scheduling.dto.response.TimetableEntryResponse;
import com.kltn.school_hrm.module.scheduling.service.TimetableEntryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Controller quản lý các tiết học cụ thể trên thời khóa biểu.
 */
@RestController
@RequestMapping("/api/v1/timetable-entries")
@RequiredArgsConstructor
public class TimetableEntryController {

    private final TimetableEntryService entryService;

    @PostMapping
    @PreAuthorize("@schedulingSecurity.canManageSchedule()")
    public ResponseEntity<ApiResponse<TimetableEntryResponse>> create(@Valid @RequestBody TimetableEntryRequest request) {
        return ResponseEntity.status(HttpStatus.GONE)
                .body(ApiResponse.error(410,
                        "Chức năng nhập tiết học thời khóa biểu thủ công đã được tắt. Vui lòng sử dụng chức năng Import Thời khóa biểu từ file Excel / CSV."));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@schedulingSecurity.canManageSchedule()")
    public ResponseEntity<ApiResponse<TimetableEntryResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody TimetableEntryRequest request) {
        return ResponseEntity.status(HttpStatus.GONE)
                .body(ApiResponse.error(410,
                        "Chức năng chỉnh sửa tiết học thời khóa biểu thủ công đã được tắt. Vui lòng sử dụng chức năng Import Thời khóa biểu từ file Excel / CSV."));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TimetableEntryResponse>> getById(@PathVariable Long id) {
        TimetableEntryResponse response = entryService.getById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Lấy thông tin tiết học thành công"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<TimetableEntryResponse>>> getByTimetableId(
            @RequestParam Long timetableId) {
        List<TimetableEntryResponse> response = entryService.getByTimetableId(timetableId);
        return ResponseEntity.ok(ApiResponse.success(response, "Lấy danh sách tiết học thành công"));
    }

    @GetMapping("/availability")
    public ResponseEntity<ApiResponse<SlotAvailabilityResponse>> checkSlotAvailability(
            @RequestParam Long timetableId,
            @RequestParam Integer dayOfWeek,
            @RequestParam Long timeSlotId,
            @RequestParam(required = false) Long excludeEntryId) {
        SlotAvailabilityResponse response = entryService.checkSlotAvailability(
                timetableId, dayOfWeek, timeSlotId, excludeEntryId);
        return ResponseEntity.ok(ApiResponse.success(response, "Kiểm tra lịch khả dụng thành công"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@schedulingSecurity.canManageSchedule()")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.GONE)
                .body(ApiResponse.error(410,
                        "Chức năng xóa tiết học thời khóa biểu thủ công đã được tắt. Vui lòng sử dụng chức năng Import Thời khóa biểu từ file Excel / CSV."));
    }
}

