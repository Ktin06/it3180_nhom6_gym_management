package vn.edu.hust.nhom6.gym.common.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Dữ liệu đầu vào sai định dạng, trả HTTP 400 (có thể kèm danh sách lỗi theo trường). */
public class InvalidRequestException extends RuntimeException {
    private final Map<String, String> fieldErrors;

    public InvalidRequestException(String message) {
        this(message, Map.of());
    }

    public InvalidRequestException(String message, Map<String, String> fieldErrors) {
        super(message);
        this.fieldErrors = fieldErrors == null || fieldErrors.isEmpty()
            ? Map.of()
            : Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
    }

    public static InvalidRequestException ofField(String field, String message) {
        return new InvalidRequestException(message, Map.of(field, message));
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
