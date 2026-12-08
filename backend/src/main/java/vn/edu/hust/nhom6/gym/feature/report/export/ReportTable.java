package vn.edu.hust.nhom6.gym.feature.report.export;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Mô hình bảng báo cáo dùng chung cho cả {@link ReportExcelWriter} và {@link ReportPdfWriter}
 * (BR-F16-11, research R7), bảo đảm số liệu, cột và dòng tổng trong file xuất luôn khớp API xem.
 */
public record ReportTable(
        String title,
        String sheetName,
        Metadata meta,
        List<Column> columns,
        List<List<Object>> rows,
        List<SummaryRow> summaryRows,
        List<String> notes) {

    public static final String EMPTY_MESSAGE = "Không có số liệu trong kỳ đã chọn.";

    /** Kiểu dữ liệu của từng cột để định dạng đúng số nguyên VND, số đếm và phần trăm. */
    public enum ColumnType {
        TEXT,
        NUMBER,
        MONEY,
        PERCENT
    }

    /** Thông tin phần đầu file báo cáo theo BR-F16-11. */
    public record Metadata(
            String branchCode,
            String branchName,
            LocalDate from,
            LocalDate to,
            String exportedBy,
            OffsetDateTime exportedAt) {
    }

    /** Định nghĩa một cột dữ liệu kèm trọng số độ rộng tương đối khi dàn trang PDF. */
    public record Column(
            String label,
            ColumnType type,
            float pdfWidthWeight) {
    }

    /**
     * Một dòng tổng hợp cuối bảng (ví dụ ba dòng tổng theo loại + Tổng cộng ở báo cáo theo gói,
     * hoặc dòng "Tất cả loại gói" ở báo cáo tỷ lệ giữ chân).
     */
    public record SummaryRow(
            List<Object> cells,
            boolean emphasized) {
    }
}
