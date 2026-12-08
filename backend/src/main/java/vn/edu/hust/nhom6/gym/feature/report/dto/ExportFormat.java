package vn.edu.hust.nhom6.gym.feature.report.dto;

import org.springframework.http.MediaType;

import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;

/**
 * Định dạng file xuất báo cáo F16 (contracts/api.md §5, BR-F16-11).
 */
public enum ExportFormat {
    XLSX("xlsx", MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")),
    PDF("pdf", MediaType.APPLICATION_PDF);

    public static final String INVALID_MESSAGE = "Định dạng file phải là xlsx hoặc pdf.";

    private final String extension;
    private final MediaType mediaType;

    ExportFormat(String extension, MediaType mediaType) {
        this.extension = extension;
        this.mediaType = mediaType;
    }

    public String extension() {
        return extension;
    }

    public MediaType mediaType() {
        return mediaType;
    }

    /** Phân tích tham số {@code format}; thiếu hoặc sai ném 400 đúng câu đặc tả (UC-F16.5 E1). */
    public static ExportFormat parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidRequestException(INVALID_MESSAGE);
        }
        String normalized = raw.trim();
        for (ExportFormat value : values()) {
            if (value.extension.equals(normalized)) {
                return value;
            }
        }
        throw new InvalidRequestException(INVALID_MESSAGE);
    }
}
