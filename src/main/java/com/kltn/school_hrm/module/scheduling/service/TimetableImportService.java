package com.kltn.school_hrm.module.scheduling.service;

import org.springframework.web.multipart.MultipartFile;

import com.kltn.school_hrm.module.scheduling.dto.response.TimetableImportResultResponse;

/**
 * Service Import Thời khóa biểu từ file Excel (.xlsx/.xls) hoặc CSV (.csv) bên ngoài.
 * Tự động đồng bộ TeachingAssignment (phân công giảng dạy) theo đúng dữ liệu TKB import.
 */
public interface TimetableImportService {

    /**
     * Import toàn bộ thời khóa biểu cho một học kỳ từ file Excel hoặc CSV.
     *
     * @param file        File .xlsx, .xls hoặc .csv
     * @param semesterId  ID học kỳ áp dụng
     * @param overwrite   Ghi đè (tạo phiên bản mới / lưu trữ bản cũ) cho các lớp có trong file
     * @param autoPublish Tự động công bố (PUBLISHED) sau khi import hợp lệ
     * @return Kết quả import kèm danh sách lỗi theo dòng (nếu có)
     */
    TimetableImportResultResponse importTimetable(
            MultipartFile file,
            Long semesterId,
            boolean overwrite,
            boolean autoPublish);

    /**
     * Xuất file mẫu (template) định dạng .xlsx hoặc .csv để người dùng điền TKB.
     *
     * @param format "xlsx" hoặc "csv"
     * @return Nội dung file dạng byte[]
     */
    byte[] generateTemplate(String format);
}
