package com.kltn.school_hrm.module.attendance.service.implement;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import com.kltn.school_hrm.module.attendance.dto.request.AttendanceSummaryExportRequest;
import com.kltn.school_hrm.module.attendance.dto.request.AttendanceSummaryExportRequest.SummaryRow;
import com.kltn.school_hrm.shared.exception.custom.BusinessException;

/**
 * Service tạo file Excel (.xlsx) chuẩn cho báo cáo tổng hợp chấm công.
 */
@Service
public class AttendanceExcelExportService {

    private static final String[] HEADERS = {
            "STT", "Mã NV", "Họ và tên", "Phòng ban", "Chức vụ",
            "Ngày công", "Đúng giờ", "Đi muộn (lần)", "Tổng phút muộn",
            "Về sớm (lần)", "Tổng phút về sớm", "Ngoài ca làm", "Thiếu quẹt thẻ",
            "Tổng phút làm việc", "Trạng thái tổng hợp"
    };

    /**
     * Xuất danh sách tổng hợp chấm công ra file Excel (.xlsx) có định dạng tiêu đề, viền, số liệu và dòng tổng cộng.
     */
    public byte[] exportSummaryExcel(AttendanceSummaryExportRequest request) {
        List<SummaryRow> rows = (request != null && request.getRows() != null)
                ? request.getRows()
                : List.of();
        if (rows.isEmpty()) {
            throw new BusinessException("Không có dữ liệu chấm công để xuất Excel!");
        }

        String fromDate = request.getFromDate() != null && !request.getFromDate().isBlank() ? request.getFromDate() : "--";
        String toDate = request.getToDate() != null && !request.getToDate().isBlank() ? request.getToDate() : "--";

        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("BaoCaoChamCong");
            sheet.createFreezePane(0, 4);

            CellStyle titleStyle = createTitleStyle(wb);
            CellStyle subtitleStyle = createSubtitleStyle(wb);
            CellStyle headerStyle = createHeaderStyle(wb);
            CellStyle textStyle = createDataStyle(wb, HorizontalAlignment.LEFT, false, false);
            CellStyle textAltStyle = createDataStyle(wb, HorizontalAlignment.LEFT, true, false);
            CellStyle numStyle = createDataStyle(wb, HorizontalAlignment.CENTER, false, false);
            CellStyle numAltStyle = createDataStyle(wb, HorizontalAlignment.CENTER, true, false);
            CellStyle totalLabelStyle = createTotalStyle(wb, HorizontalAlignment.CENTER);
            CellStyle totalNumStyle = createTotalStyle(wb, HorizontalAlignment.CENTER);

            // Row 0: Tiêu đề báo cáo
            Row titleRow = sheet.createRow(0);
            titleRow.setHeightInPoints(28);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("BÁO CÁO TỔNG HỢP CHẤM CÔNG NHÂN SỰ");
            titleCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, HEADERS.length - 1));

            // Row 1: Kỳ báo cáo
            Row subRow = sheet.createRow(1);
            subRow.setHeightInPoints(20);
            Cell subCell = subRow.createCell(0);
            subCell.setCellValue("Kỳ báo cáo: Từ ngày " + fromDate + " đến ngày " + toDate + "  |  Tổng nhân sự: " + rows.size());
            subCell.setCellStyle(subtitleStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, HEADERS.length - 1));

            // Row 3: Header bảng
            Row headerRow = sheet.createRow(3);
            headerRow.setHeightInPoints(26);
            for (int i = 0; i < HEADERS.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(HEADERS[i]);
                cell.setCellStyle(headerStyle);
            }

            // Data rows (bắt đầu từ row index 4 -> dòng 5 trên Excel)
            int startExcelRow = 5;
            int rowIdx = 4;
            for (int i = 0; i < rows.size(); i++) {
                SummaryRow r = rows.get(i);
                Row excelRow = sheet.createRow(rowIdx++);
                excelRow.setHeightInPoints(20);
                boolean alt = (i % 2 == 1);
                CellStyle tStyle = alt ? textAltStyle : textStyle;
                CellStyle nStyle = alt ? numAltStyle : numStyle;

                setNum(excelRow, 0, i + 1, nStyle);
                setText(excelRow, 1, r.getEmployeeCode(), tStyle);
                setText(excelRow, 2, r.getEmployeeName(), tStyle);
                setText(excelRow, 3, r.getDepartmentName(), tStyle);
                setText(excelRow, 4, r.getPositionName(), tStyle);
                setNum(excelRow, 5, r.getWorkDays(), nStyle);
                setNum(excelRow, 6, r.getOnTimeDays(), nStyle);
                setNum(excelRow, 7, r.getLateDays(), nStyle);
                setNum(excelRow, 8, r.getTotalLateMinutes(), nStyle);
                setNum(excelRow, 9, r.getEarlyDays(), nStyle);
                setNum(excelRow, 10, r.getTotalEarlyMinutes(), nStyle);
                setNum(excelRow, 11, r.getOutsideDays(), nStyle);
                setNum(excelRow, 12, r.getIncompleteDays(), nStyle);
                setNum(excelRow, 13, r.getTotalWorkedMinutes(), nStyle);
                setText(excelRow, 14, r.getOverallLabel(), tStyle);
            }

            int endExcelRow = startExcelRow + rows.size() - 1;

            // Dòng TỔNG CỘNG với công thức SUM của Excel
            Row totalRow = sheet.createRow(rowIdx);
            totalRow.setHeightInPoints(24);
            for (int c = 0; c < HEADERS.length; c++) {
                Cell cell = totalRow.createCell(c);
                cell.setCellStyle(c < 5 || c == 14 ? totalLabelStyle : totalNumStyle);
            }
            totalRow.getCell(0).setCellValue("TỔNG CỘNG (" + rows.size() + " nhân sự)");
            sheet.addMergedRegion(new CellRangeAddress(rowIdx, rowIdx, 0, 4));

            String[] sumCols = { "F", "G", "H", "I", "J", "K", "L", "M", "N" };
            for (int idx = 0; idx < sumCols.length; idx++) {
                String colLetter = sumCols[idx];
                totalRow.getCell(5 + idx).setCellFormula("SUM(" + colLetter + startExcelRow + ":" + colLetter + endExcelRow + ")");
            }
            totalRow.getCell(14).setCellValue("");

            // Bật AutoFilter trên dòng header
            sheet.setAutoFilter(new CellRangeAddress(3, rowIdx - 1, 0, HEADERS.length - 1));

            for (int i = 0; i < HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
                int minWidth = (i == 0) ? 1800 : (i == 2 || i == 3 || i == 14) ? 5800 : 3400;
                sheet.setColumnWidth(i, Math.max(sheet.getColumnWidth(i) + 800, minWidth));
            }

            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new BusinessException("Lỗi khi tạo file Excel báo cáo chấm công: " + e.getMessage());
        }
    }

    private void setText(Row row, int col, String value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value != null ? value : "");
        cell.setCellStyle(style);
    }

    private void setNum(Row row, int col, int value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private CellStyle createTitleStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 14);
        font.setColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle createSubtitleStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setItalic(true);
        font.setFontHeightInPoints((short) 10);
        font.setColor(IndexedColors.GREY_50_PERCENT.getIndex());
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle createHeaderStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setWrapText(true);
        applyThinBorders(style);
        return style;
    }

    private CellStyle createDataStyle(Workbook wb, HorizontalAlignment align, boolean zebra, boolean bold) {
        CellStyle style = wb.createCellStyle();
        if (bold) {
            Font font = wb.createFont();
            font.setBold(true);
            style.setFont(font);
        }
        if (zebra) {
            style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        }
        style.setAlignment(align);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        applyThinBorders(style);
        return style;
    }

    private CellStyle createTotalStyle(Workbook wb, HorizontalAlignment align) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.LIGHT_CORNFLOWER_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(align);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        applyThinBorders(style);
        return style;
    }

    private void applyThinBorders(CellStyle style) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
    }
}
