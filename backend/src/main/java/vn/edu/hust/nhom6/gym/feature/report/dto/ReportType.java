package vn.edu.hust.nhom6.gym.feature.report.dto;

import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;

/**
 * Bốn loại báo cáo nâng cao F16 dùng cho đường dẫn xuất file {@code /api/v1/reports/{type}/export}
 * (contracts/api.md §5, BR-F16-11).
 */
public enum ReportType {
    PACKAGES("packages", "theo-goi", "Báo cáo doanh thu theo gói"),
    TRAINERS("trainers", "theo-huan-luyen-vien", "Báo cáo theo huấn luyện viên"),
    CLASSES("classes", "theo-lop", "Báo cáo theo lớp"),
    RETENTION("retention", "giu-chan", "Báo cáo tỷ lệ giữ chân");

    public static final String INVALID_MESSAGE = "Loại báo cáo không hợp lệ.";

    private final String pathValue;
    private final String fileSlug;
    private final String title;

    ReportType(String pathValue, String fileSlug, String title) {
        this.pathValue = pathValue;
        this.fileSlug = fileSlug;
        this.title = title;
    }

    public String pathValue() {
        return pathValue;
    }

    public String fileSlug() {
        return fileSlug;
    }

    public String title() {
        return title;
    }

    /** Phân tích tham số đường dẫn {@code type}; sai hoặc rỗng ném 400 đúng câu đặc tả (UC-F16.5 E1). */
    public static ReportType parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidRequestException(INVALID_MESSAGE);
        }
        String normalized = raw.trim();
        for (ReportType value : values()) {
            if (value.pathValue.equals(normalized)) {
                return value;
            }
        }
        throw new InvalidRequestException(INVALID_MESSAGE);
    }
}
